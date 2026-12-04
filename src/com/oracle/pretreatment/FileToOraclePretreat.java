package com.oracle.pretreatment;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.pool.ThreadPool;
import com.core.pretreatment.AbstractFileToFilePretreat;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

@SuppressWarnings({"unchecked","unused"})
public class FileToOraclePretreat extends AbstractFileToFilePretreat {
	
	Logger logger = Logger.getLogger(FileToOraclePretreat.class);
	Task task = null;
	ThreadPool pool = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	List<ScanResultsBean> scanResList = null;
	
	
	
	public FileToOraclePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.scanResList = scanResList;
	}
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	
	


	public void run() {
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");

		// Connection sourceConn =
		// getDbConnection(sourceDef.getSourceTargetId());

		String source_fileCharset = this.sourceDef.getFileCharset();// 字符集
		String source_fileHeader = this.sourceDef.getFileHeader();// 文件头
		String source_filesPath = this.sourceDef.getFilePath();// 文件路径
		String source_fileSeparator = this.sourceDef.getFileSeparator();// 文件分割符
		String source_fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀

		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);

		String target_fileCharset = this.targetDef.getFileCharset();// 字符集
		String target_fileHeader = this.targetDef.getFileHeader();// 文件头
		String target_filesPath = this.targetDef.getFilePath();// 文件路径
		String target_fileSeparator = this.targetDef.getFileSeparator();// 文件分割符
		String target_fileSuffix = this.targetDef.getFileSuffix();// 文件后缀

		List tempList = null;
		try{
			tempList = FileUtils.getfileNameListByPath(source_filesPath,source_fileHeader,source_fileSuffix);	
		}catch(Exception e){
			 logger.error("预处理失败!:"+e.getMessage());
			  return ;
		}
		

		logger.info(">>tempList.size()==:" + tempList.size());

		String filePath = "";// 文件全路径
		String fileName = "";// 文件名
		String cols = "";// 列信息
		String[] colss = null;// 列信息
		String table_id = null;

		Helper helper = new Helper();

		delHistoryPre(this.task.getId());// 清除预处理.

		Map map = null;
		try {
			map = helper.getScanResults(this.task.getScanTaskId(), "FILE");
		} catch (SQLException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}

		logger.debug(">>>map==:" + map);

		for (int i = 0; i < tempList.size(); i++) {
			filePath = (String) tempList.get(i);// 文件全路径
			fileName = FileUtils.getFileName(source_filesPath, filePath,source_fileSuffix);// 文件名去掉后缀
			Date date = new Date();
			TableTask table = new TableTask();
			table.setTableId(UUIDUtil.getUUID());
			table.setTableNo((i++) + "");
			table.setTaskId(this.task.getId());
			table.setSourceId(this.sourceDef.getSourceTargetId());
			table.setTableName(filePath);
			table.setTableOwner(source_filesPath);
			table.setTargetTableOwner(target_filesPath);
			table.setTargetTableName(fileName);// 目标表和源表名称一样
			// table.setSourceCount(num_rows);//num_rows
			table.setSeqLevel(5);
			table.setStatus(2);// 0初始化
			table.setCreatedBy(users.getUserId());
			table.setCreationDate(date);
			ttm.insertSelective(table);

			// 有列名 按文件中的列信息获取
			try {
				cols = FileUtils.getfileColsByPath(filePath, source_fileHeader,
						null, source_fileCharset, source_fileSeparator);
				logger.info(">>cols>>::" + cols);

				colss = cols.split(source_fileSeparator);

				String elementId = "";
				String scanRus = "";

				for (int j = 0; j < colss.length; j++) {

					scanRus = table.getTableName() + "^" + colss[j];

					logger.debug(">>scanRus==:" + scanRus);

					elementId = (String) map.get(scanRus);

					TableColumnsTask column = new TableColumnsTask();
					column.setColumnId(UUIDUtil.getUUID());
					column.setSeq(j);
					column.setTableId(table.getTableId());
					column.setColumnName(colss[j]);
					column.setDataType("");
					column.setPkFlag("");// 是否为主键
					column.setDataLength(0);
					column.setNullable("");
					column.setElementId(elementId == null ? "-1" : elementId);
					column.setCreatedBy(users.getUserId());
					column.setCreationDate(date);
					column.setSynTag("N");
					column.setDisableStatus(0);
					column.setBussineType(elementId == null ? "MOVE"
							: "MASKING");
					tctm.insertSelective(column);
				}
			} catch (Exception e) {
				logger.error("retCode=9982;retMessage=获取列信息异常:" + e.getMessage());
				asynRefreshPage();
				return;
			}

		}
		// 注册监听器用于页面异步刷新
		asynRefreshPage();
	}
	
	@Override
	public int getThreadRowNum() {
		return 0;
	}

	
	

	
	public static void main(String[] arg){
		
		String filePath = "H:/file/YUWEI_TEST";
		String source_fileHeader = "T";
		String source_fileCharset = "GBK";
		String source_fileSeparator = ",";
		
		try {
			String cols =  FileUtils.getfileColsByPath(filePath,source_fileHeader, null, source_fileCharset, source_fileSeparator);

		} catch (Exception e) {

			e.printStackTrace();
		}
		
	}


}
