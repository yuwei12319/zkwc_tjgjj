package com.hive.mask;

import java.io.IOException;
import java.net.URI;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.lang.StringEscapeUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive.bean.ArrayForm;
import com.hive.bean.MapForm;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveDBUtil;
import com.hive.utils.HiveHelper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * Hive多线程脱敏
 * 
 * @author wm
 */
@SuppressWarnings("unchecked")
public class HiveToHiveLandHdfsMultiThread extends DbToDbThread implements
		Runnable {

	Logger logger = Logger.getLogger(HiveToHiveLandHdfsMultiThread.class);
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
	long sourceCount = 0;
	String tablePagingId;// 分页主键
	String hiveTargetHdfsPath;

	public HiveToHiveLandHdfsMultiThread(int pagingNumber, ThreadPool pool,
			Task task, TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,
			String tablePaging_id, boolean isTaskRun, String realPath,
			String databasecharacter, long sourceCount, String attribute1,
			String tablePagingId, String hiveTargetHdfsPath) {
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
		this.sourceCount = sourceCount;
		this.attribute1 = attribute1;
		this.tablePagingId = tablePagingId;
		this.hiveTargetHdfsPath = hiveTargetHdfsPath;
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

	public void run() {

		logger.info(this.tableTask.getTableOwner() + "."
				+ this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

		String retMessage = "";// 返回信息
		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Connection targetConn = getDbConnection(this.targetId);
		// 源表数据循环落目标hdfs
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil
				.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list = tctm
				.getTableColumnsTaskListByTableId(tableTask.getTableId());

		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil
				.getBean("tablePagingMapper");

		//Configuration targetConf = new Configuration();
		Configuration targetConf = HiveDBUtil.getConfiguration();
		try {

			String HIVE_TARGET_HDFS_USER = ParamUtil
					.getParamValue("HIVE_TARGET_HDFS_USER");

			String filesTerminated = HiveHelper
					.getHiveFieldsTerminated(this.tableTask);
			logger
					.info(this.tableTask.getTableOwner() + "."
							+ this.tableTask.getTableName() + "分隔符号:"
							+ filesTerminated);

			// 获取所有的脱敏列
			String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
			String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
			MaskingInfo maskingInfo = null;
			Helper helper = new Helper();
			try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,
						interfaceUrl, tableTask.getTableId());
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

			// TODO 得到源表数据 (落hdfs分页sql)
			Statement source_st = null;
			source_st = sourceConn.createStatement();
			String sql = this.thread_sql;
			ResultSet source_rs = null;
			FSDataOutputStream out = null;
			// HDFS 上次路径
			String targetTxtFilePath = this.attribute1;
			logger.info("查询sql=" + sql );
			long sql_start = System.currentTimeMillis();
			source_rs = source_st.executeQuery(sql);
			long sql_end = System.currentTimeMillis();
			logger.info("查询sql=" + sql +";耗时=" + ((sql_end-sql_start)/1000)+ "s");
			
			FileSystem targetFileSystem = FileSystem.get(URI
					.create(targetTxtFilePath), targetConf,
					HIVE_TARGET_HDFS_USER);
			logger.info("开始上传文件=" + targetTxtFilePath);
			// 读文件的过程中把编码设置一致，例如读编码设置成UTF-8的，写文件也写成UTF-8
			out = targetFileSystem.create(new Path(targetTxtFilePath));
			
			long upload_start = System.currentTimeMillis();
			long rows =0;
			while (source_rs.next()) {
				rows = rows+1;
				String line_temp = "";
				StringBuffer sb = new StringBuffer();
				int index = -1;
				// 循环列
				for (int i = 0; i < list.size(); i++) {
					TableColumnsTask column = (TableColumnsTask) list.get(i);
					if ("partition_key".equalsIgnoreCase(column
							.getDescription())) {
						continue;// 分区列跳过
					}
					String strValue = source_rs.getString(column
							.getColumnName());
					index = colNames.indexOf(column.getColumnName());// 检查是否脱敏列
					String column_type = column.getDataType();
					if ("array".equalsIgnoreCase(column_type)) {
						if (index >= 0) {
							strValue = clReader[index].encrypt(strValue);
						}
						if (null != strValue) {
							strValue = StringEscapeUtils.unescapeJava(strValue);// 转义字符
							//ArrayForm form = new ArrayForm();
							strValue = ArrayForm.evaluate(strValue,HiveHelper.getHiveArrayFieldsTerminated(tableTask));
						}
					} else if ("map".equalsIgnoreCase(column_type)) {
						if (null != strValue) {
							strValue = StringEscapeUtils.unescapeJava(strValue);// 转义字符
							MapForm form = new MapForm();
							strValue = form.evaluate(strValue);
						}
						if (index >= 0) {
							strValue = clReader[index].encrypt(strValue);
						}

					} else if ("struct".equalsIgnoreCase(column_type)) {

					} else {
						if (index >= 0) {
							strValue = clReader[index].encrypt(strValue);
						}

					}
					sb.append(strValue);
					sb.append(filesTerminated);// 分隔符
				}
				line_temp = sb.toString();
				line_temp = line_temp.substring(0, line_temp
						.lastIndexOf(filesTerminated));
				line_temp = line_temp + "\n";
				out.write(line_temp.getBytes("UTF-8"));
				if(rows % 10000==0){
					out.flush();
				}
			}
			out.flush();
			out.close();
			long upload_end = System.currentTimeMillis();
			logger.info("上传文件=" + targetTxtFilePath+";耗时=" + ((upload_end-upload_start)/1000)+ "s");
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", tablePagingId);

		} catch (Exception e) {
			// 上传文件失败 N
			tpMapper.updateUploadStatebyId("N", tablePagingId);
			retMessage = e.getMessage();
			e.printStackTrace();
		}

		if (HiveHelper.checkUploadStateState(tableTask,task, tpMapper)) {//TODO: 文件上传成功后执行
			try {
				// 删除临时表
				HiveHelper.dropTemporaryTargetTable(targetConn, tableTask);

				// 判断是否分区表
				boolean isPartitionTable = HiveHelper.isPartition(sourceConn,
						tableTask.getTableOwner(), tableTask.getTableName());
				
				// 向set中添加数据为了使用公共createExternalTargetTable
				// ，createTargetTable，方法。
				Set<String> maskPartition_set = new HashSet<String>();
				List<TablePaging> tp_list = tpMapper
						.getTablePagingListByTableIdAndPagingType(tableTask
								.getTableId(), 2);
				
				for (TablePaging tp : tp_list) {
					// 分区值
					String partition = tp.getAttribute2();
					maskPartition_set.add(partition);
				}
				// 创建临时表
				HiveHelper.createExternalTargetTable(sourceConn, targetConn,
						task, tableTask, isPartitionTable, hiveTargetHdfsPath,
						maskPartition_set);

				//临时表数据insert到目标表
				HiveHelper.insertOverwriteTargetTable(sourceConn, targetConn, tableTask,isPartitionTable, maskPartition_set);

				// 更新目标表数量
				HiveHelper.updateTargetTableCount(targetConn, tableTask);

				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(tableTask.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);

			} catch (Exception e) {
				
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(tableTask.getTableId());
				tableTask_end.setStatus(5);// 5=失败
				tableTask_end.setEndDate(new Date());
				retMessage = e.getMessage();
				if(null!=retMessage && retMessage.length()>500){
					retMessage = retMessage.substring(0, 500);
				}
				tableTask_end.setRetmessage(retMessage);
				TableTaskManager.updateTableTask(tableTask_end);

				
				e.printStackTrace();
			} finally {

				try {
					// 删除临时表
					HiveHelper.dropTemporaryTargetTable(targetConn, tableTask);
				} catch (SQLException e) {
					e.printStackTrace();
				}
				// 删除临时HDFS目标
				HiveHelper.deleteHDFSTempFiles(targetConn, hiveTargetHdfsPath
						+ tableTask.getTargetTableOwner() + "/"
						+ tableTask.getTargetTableName());
			}
		}
	}

}