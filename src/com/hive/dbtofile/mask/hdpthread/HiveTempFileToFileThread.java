package com.hive.dbtofile.mask.hdpthread;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;


import beans.JavaClassReaderInterface;

import com.core.mask.DbtoFileThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter.EncryptionException;

import com.hive.utils.HiveBroker;
import com.hive.utils.HiveHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * hdp多线程落地压缩脱敏
 * 
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class HiveTempFileToFileThread extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(HiveTempFileToFileThread.class);
	ThreadPool pool = null;
	String sourceId;
	String sourceOwner;
	String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; // 任务线程池
	String realPath = null;
	String databasecharacter = null;
	String attribute1 = null;// 冗余字段设置为目标临时文件目录
	int pagingNumber = 0;
	int logFlag = 0;
	
	String tablePagingId;// 分页主键
	String hiveTargetHdfsPath;

	String file_dir_path;
	String file_name;
	String typeDescription;

	TablePaging tablePaging;
	String query_columns;//查询的列
	List<String> writeToDiskList = new ArrayList<String>();
	String fileSeparator ;//分隔字符
	File file;
	boolean whetherCreateColumnName = false;
	
	public HiveTempFileToFileThread(int pagingNumber, ThreadPool pool, Task task,
			TableTask tableTask, String sourceId, String sourceOwner,
			String sourceTable, String targetId, String targetOwner,
			String targetTable, String thread_sql, String tablePaging_id,
			boolean isTaskRun, String realPath, String databasecharacter, String attribute1, String tablePagingId,
			 String file_dir_path, String file_name,
			String typeDescription, TablePaging tablePaging,String tableColumns,File file,String fileSeparator) {
		this.pagingNumber = pagingNumber;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
		
		this.attribute1 = attribute1;
		this.tablePagingId = tablePagingId;
	
		this.file_dir_path = file_dir_path;
		this.file_name = file_name;
		this.typeDescription = typeDescription;
		this.tablePaging = tablePaging;
		this.query_columns = tableColumns;
		this.file=file;
		this.fileSeparator=fileSeparator;
	}

	public Connection getDbConnection(String sourceTargetId) {
		HiveBroker hb = new HiveBroker();
		Connection conn = null;
		try {
			conn = hb.getConnectionBySourceTargetId(sourceTargetId);
		} catch (ClassNotFoundException e) {
			e.printStackTrace();
		} catch (EncryptionException e) {
			e.printStackTrace();
		} catch (SQLException e) {
			e.printStackTrace();
		}

		return conn;
	}


	/* (non-Javadoc)
	 * @see java.lang.Runnable#run()
	 */
	//@SuppressWarnings("deprecation")
	public void run() {
		//如果是无头文件有列名则在第一个文件中写入列明
		//this.delimiter = this.delimiter.replace("\\|","|");	
		
		logger.info(this.tableTask.getTableOwner() + "."
				+ this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

		String retMessage = "";// 返回信息

		// 源表数据循环落目标hdfs
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> column_list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		
		
		String inputFile = file_dir_path + "/" + file_name;
		try {
			// 获取所有的脱敏列
			String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
			String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
			
			MaskingInfo maskingInfo = null;
			Helper helper = new Helper();
			try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl, tableTask.getTableId());
			} catch (IOException e) {
				logger.error(this.tableTask.getTableOwner() + "."
						+ this.tableTask.getTableName() + "线程"
						+ this.pagingNumber + ">>前提条件出错:" + e.getMessage());
				e.printStackTrace();
				RetMsg retMsg = new RetMsg();
				retMsg.setRetCode("9972");
				retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
				super.updateTablePagingStatus(tablePaging_id, 3);
			}
			List colNames = (List) maskingInfo.getMaskCols();// 返回脱敏列
			// 获取所有的算法
			JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo
					.getClReaders();

			//得到落地文件对应的列名称
			Map<Integer,String> query_columns_map = new HashMap<Integer,String>();
			String[] colummns_array = query_columns.split(",",-1);
			for(int i=0;i<colummns_array.length;i++){
				query_columns_map.put(i, colummns_array[i]);
			}
			//得到列属性
			Map<String,TableColumnsTask> coulumn_map = new HashMap<String,TableColumnsTask>();
			for(int i=0;i<column_list.size();i++){
				TableColumnsTask column = column_list.get(i);
				coulumn_map.put(column.getColumnName(), column);
			}
		
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(new File(inputFile)));
			
			BufferedReader reader = new BufferedReader(new InputStreamReader(bis, "UTF-8"), 2 * 1024 * 1024);// 2M缓存
	
			//logger.info( "线程 " + this.pagingNumber+" 开始上传压缩文件："+path.toString());
			
			long submit_num = tableTask.getSubmitNumber(); // 批量提交数
			long submit_batch = 1; // 提交批次
			long data_length = 0L;
			
			String line = "";
			
			String HIVE_STORE_FORMAT = ParamUtil.getParamValue("HIVE_STORE_FORMAT");
			//Hive 默认字符分隔符  orc 格式数据导出是用默认分隔符，sequencefile 格式使用自定义的字段分隔符
			String filesTerminated = "\001";
			if(null==fileSeparator||"".equals(fileSeparator)) {
				fileSeparator=filesTerminated;
			}
			
						
			long start=System.currentTimeMillis();
			long count=0;
			while ((line = reader.readLine()) != null) {
				data_length++;
                StringBuffer line_buffer = new StringBuffer();
				String[] columns = line.split(filesTerminated,-1);
				int index = -1;
				for(int i=0;i<columns.length;i++){
					
					String column_value =columns[i];
					String column_name = query_columns_map.get(i);
					index = colNames.indexOf(column_name);// 检查是否脱敏列
					if (index >= 0) {
						column_value = clReader[index].encrypt(column_value);
					}
					if(i<columns.length-1){
						line_buffer.append(column_value+fileSeparator);
					}else{
						line_buffer.append(column_value);
					}
				}
				String maskedString = line_buffer.toString();
				
				//结果集中一行数据拼接的字符串添加到数组
				//maskedString = maskedString.replace("\n", "").replace("\r", "");
				//maskedString = maskedString.substring(0, maskedString.lastIndexOf(delimiter));
				
				writeToDiskList.add(maskedString);
				maskedString = null;
				if (data_length == (submit_num * submit_batch)) {
					submit_batch++;
					writeStringListToDisk(writeToDiskList,databasecharacter,this.file);
					super.superupdateTableTaskCount(this.tableTask.getTableId(),writeToDiskList.size());
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程提交了:"+writeToDiskList.size());
					writeToDiskList.clear();
				}
				count++;
			}
			
			if(writeToDiskList.size()>0&&writeToDiskList.size()<submit_num){
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"开始写入:"+writeToDiskList.size());
				writeStringListToDisk(writeToDiskList,databasecharacter,this.file);
				writeToDiskList.clear();
				writeToDiskList = null;
			}
			
			reader.close();
			bis.close();
			long end=System.currentTimeMillis();
			logger.info( "线程 " + this.pagingNumber+" : "+inputFile + " 已经脱敏后写入,共耗时："+(end-start)/1000.0+" 秒 !");

			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", tablePaging.getId());
			// 用于查看还有多少文件没有上传到HDFS中
			if(HiveHelper.checkUploadStateState(tableTask,task, tpMapper)){
				// 更新目标表数量
				TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
				TableTask tt=	ttm.selectByPrimaryKey(tableTask.getTableId());
				if(tt!=null) {
					long targetCout=tt.getSourceCount();
					ttm.updateTableTargetCount(tableTask.getTableId(), targetCout);	
				}
				// 跟新表状态
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(tableTask.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
			}

			
		} catch (Exception e) {
			e.printStackTrace();
			TableTask tableTask_err = new TableTask();
			tableTask_err.setTableId(tableTask.getTableId());
			tableTask_err.setStatus(5);// 5=失败
			tableTask_err.setEndDate(new Date());
			retMessage = e.getMessage();
			if (null != retMessage && retMessage.length() > 500) {
				retMessage = retMessage.substring(0, 500);
			}
			tableTask_err.setRetmessage(retMessage);
			TableTaskManager.updateTableTask(tableTask_err);

		}
		finally{
			//TODO 删除本地 落下来的文件
			//logger.info("开始删除本地文件 >>"+inputFile);
			HiveHelper.deleteLocalFileByPath(inputFile);
		}
	}
	
	/**
	 * 根据tableTask 创建文件
	 * @param tableTask
	 * @return
	 */
	public File createMaskFile(TableTask tableTask){
		String maskFilePath  = tableTask.getTargetTableOwner()+tableTask.getTableOwner();
		String maskFileName = tableTask.getTargetTableName();//文件名称
		String targetId = tableTask.getTargetId();
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();
		
		File dirFile=new File(maskFilePath);
		File file  =null;
		if(null!=suffix){
			if(maskFileName.contains(".")){
				file  = new File(maskFilePath+File.separator+maskFileName);
			}else{
				file  = new File(maskFilePath+File.separator+maskFileName+suffix);
			}
			
		}else{
			file  = new File(maskFilePath+File.separator+maskFileName);
		}
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		boolean isExists = file.exists();
		if(isExists){//文件存在,删除
			file.delete();
		}
		try {
			file.createNewFile();//创建文件
		} catch (IOException e) {
			e.printStackTrace();
		}
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef targetDef = source.selectByPrimaryKey(tableTask.getTargetId());
		if("Y".equalsIgnoreCase(targetDef.getFileHeader())){
			String maskHeaderName = maskFileName+targetDef.getFileSuffix()+".header";
			File headerFile = new File(maskFilePath+File.separator+maskHeaderName);
			if(headerFile.exists()){//头文件存在,删除
				headerFile.delete();
			}
			try {
				//创建头文件
				headerFile.createNewFile();
			} catch (IOException e1) {
				e1.printStackTrace();
			}
		}
		return file;
	}
}