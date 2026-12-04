package com.hive.mask;

import java.io.IOException;
import java.net.URI;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive.bean.ArrayForm;
import com.hive.bean.HiveSqlBean;
import com.hive.bean.MapForm;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveDBUtil;
import com.hive.utils.HiveHelper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * Hive脱敏线程
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class HiveToHiveLandHdfsThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(HiveToHiveLandHdfsThread.class);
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

	int pagingNumber = 0;
	int logFlag = 0;

	long sourceCount = 0;

	
	public HiveToHiveLandHdfsThread(int pagingNumber, ThreadPool pool,
			Task task, TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,
			String tablePaging_id, boolean isTaskRun, String realPath,
			String databasecharacter, long sourceCount) {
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
		
		logger.info(this.tableTask.getTableOwner() + "."+ this.tableTask.getTableName() + "线程" + this.pagingNumber+ "启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		
		boolean thread_commit_result = true;// 变量执行结果(判断执行过程是否有错误发生)
		String retMessage = "";// 返回信息
		
		String HIVE_TARGET_HDFS_PATH = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH");
		String HIVE_TARGET_HDFS_USER = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");
		String  filesTerminated=HiveHelper.getHiveFieldsTerminated(this.tableTask);
		logger.info(this.tableTask.getTableOwner() + "."+ this.tableTask.getTableName()+"分隔符号:"+filesTerminated);

		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Connection targetConn = getDbConnection(this.targetId);

		boolean isPartitionTable = HiveHelper.isPartition(sourceConn, tableTask.getTableOwner(), tableTask.getTableName());// 判断是否分区表

		// 源表数据循环落目标hdfs

		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		//Configuration targetConf = new Configuration();
		Configuration targetConf = HiveDBUtil.getConfiguration();
		Set<String> maskPartition_set =null;
		boolean isExternal=false;
		try {
			//2.删除hdfs中的临时文件和临时表（系统异常退出。需要此操作）
			HiveHelper.dropTemporaryTargetTable(targetConn,tableTask);
			HiveHelper.deleteHDFSTempFiles(targetConn, HIVE_TARGET_HDFS_PATH+ tableTask.getTargetTableOwner() + "/"+ tableTask.getTargetTableName());
			//3.写数据到HDFS文件系统中
			maskPartition_set=this.wirteTableToTargetHdfs(sourceConn,sourceOwner, sourceTable, targetConf, HIVE_TARGET_HDFS_PATH,
					list, HIVE_TARGET_HDFS_USER, isPartitionTable,filesTerminated);
			
			//4.创建外部表 // 根据参数创建目标表
			HiveHelper.dropTargetTableByPara(targetConn, tableTask);
            isExternal= HiveHelper.createExternalTargetTable(sourceConn,targetConn, task, tableTask,isPartitionTable,HIVE_TARGET_HDFS_PATH,maskPartition_set);
         
            //5.从临时外部表insetinto 到目标表
            HiveHelper.createTargetTable( sourceConn, targetConn, tableTask,  isPartitionTable,maskPartition_set);	
              
            //6.获取并跟新目标表数量
            HiveHelper.updateTargetTableCount(targetConn,tableTask);
            
		}  catch (Exception e) {
			retMessage=e.getMessage();
			thread_commit_result=false;
			e.printStackTrace();
		}
		finally{
			//7. 删除临时表 发生异常是必须删除临时表.
			 try {

				     HiveHelper.dropTemporaryTargetTable(targetConn,tableTask); 
					 HiveHelper.deleteHDFSTempFiles(targetConn, HIVE_TARGET_HDFS_PATH+ tableTask.getTargetTableOwner() + "/"+ tableTask.getTargetTableName());

				
			} catch (SQLException e1) {
				e1.printStackTrace();
			}
			//关闭连接
			if(null!=sourceConn){
				try {
					sourceConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
				
			}
			if(null!=targetConn){
				try {
					targetConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
				
			}
		}


		// 更新分页信息状态
		if (thread_commit_result) {
			super.updateTablePagingStatus(tablePaging_id, 2);
		} else {
			super.updateTablePagingStatus(tablePaging_id, 3);
			super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(),retMessage, 3);
		}
		// 更新表任务状态
		boolean onThreadFinished = super.onThreadFinished(tableTask, task,targetConn, sourceConn);
		logger.debug(onThreadFinished);
		logger.info(this.tableTask.getTableOwner() + "."+ this.tableTask.getTableName() + "线程" + this.pagingNumber+ "结束!");

		

	}

	/**
	 * 源表数据循环落目标hdfs
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @param targetConf
	 * @param targetTxtFilePath
	 * @return
	 * @throws SQLException 
	 * @throws InterruptedException 
	 * @throws Exception 
	 */
	public Set<String> wirteTableToTargetHdfs(Connection sourceConn,
			String sourceOwner, String sourceTable, Configuration targetConf,
			String HIVE_TARGET_HDFS_PATH, List<TableColumnsTask> list,
			String HIVE_TARGET_HDFS_USER, boolean isPartitionTable,String filesTerminated) throws SQLException, Exception {
		
		    Set<String> maskPartition_set  = null;//用于存放分区数据
		  // 获取所有的脱敏列
		   String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		   String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
			MaskingInfo maskingInfo = null;
			Helper helper = new Helper();
			try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,
						interfaceUrl, tableTask.getTableId());
			} catch (IOException e) {
				logger.error(this.tableTask.getTableOwner() + "."+ this.tableTask.getTableName() + "线程"+ this.pagingNumber + ">>前提条件出错:" + e.getMessage());
				e.printStackTrace();
				RetMsg retMsg = new RetMsg();
				retMsg.setRetCode("9972");
				retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
				super.updateTablePagingStatus(tablePaging_id, 3);
				return maskPartition_set;
			}
			List colNames = (List) maskingInfo.getMaskCols();// 返回脱敏列
			// 获取所有的算法
			JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();
			// TODO 得到源表数据 (落hdfs分页sql)
			List split_sql_list = null;
			if (isPartitionTable) {
				split_sql_list = HiveHelper.getHiveSqlBeanPartitionsPagingTableSQL("N", tableTask.getTableOwner(), tableTask.getTableName(),
								null, tableTask.getSplitNumber(), sourceConn,
								this.sourceCount,colNames,clReader);
				maskPartition_set=new HashSet<String>();//如果分区字段创建分区字段信息
			} else {
				// 分页
				split_sql_list = HiveHelper.getPagingTableSQL("N", tableTask.getTableOwner(), tableTask.getTableName(), null,
						tableTask.getSplitNumber(), sourceConn,
						this.sourceCount);
			}

			Statement source_st = null;
			source_st = sourceConn.createStatement();

			for (int partNum = 0; split_sql_list!=null && partNum < split_sql_list.size(); partNum++) {
				String sql = null;
				ResultSet source_rs = null;

				FSDataOutputStream out = null;
				String targetTxtFilePath = HIVE_TARGET_HDFS_PATH
						+ tableTask.getTargetTableOwner() + "/"
						+ tableTask.getTargetTableName();
				if (isPartitionTable) {
					HiveSqlBean bean = (HiveSqlBean) split_sql_list.get(partNum);
					sql= bean.getSql();
					source_rs = source_st.executeQuery(sql);
					// 分区
					
					String part_path="/";
					List<String> part = bean.getPartitionList();
					for(String temp :part){
						part_path +=temp+"/";
					}
		
					targetTxtFilePath = targetTxtFilePath + part_path  + partNum;
					maskPartition_set.add(bean.getMaskPartition());//分区字段信息
				} else {
					sql = (String) split_sql_list.get(partNum);
					source_rs = source_st.executeQuery(sql);
					// 分页
					targetTxtFilePath = targetTxtFilePath + "/" + partNum;

				}
				logger.info("sql=" + sql);
				logger.info("上传到目标文件=" + targetTxtFilePath);
				FileSystem targetFileSystem = FileSystem.get(URI.create(targetTxtFilePath), targetConf,HIVE_TARGET_HDFS_USER);
				// 读文件的过程中把编码设置一致，例如读编码设置成UTF-8的，写文件也写成UTF-8
				out = targetFileSystem.create(new Path(targetTxtFilePath));
				while (source_rs.next()) {
					String line_temp = "";
					StringBuffer sb = new StringBuffer();
					int index = -1;
					// 循环列
					for (int i = 0; i < list.size(); i++) {
						TableColumnsTask column = (TableColumnsTask) list.get(i);
						if ("partition_key".equalsIgnoreCase(column.getDescription())) {
							continue;// 分区列跳过
						}
						String strValue = source_rs.getString(column.getColumnName());
						index = colNames.indexOf(column.getColumnName());// 检查是否脱敏列
						String column_type = column.getDataType();
						if("array".equalsIgnoreCase(column_type)){
							if (index >= 0) {
								strValue = clReader[index].encrypt(strValue);
							}
							if(null!=strValue){
								strValue = StringEscapeUtils.unescapeJava(strValue);//转义字符
								ArrayForm form = new ArrayForm();
								strValue = ArrayForm.evaluate(strValue,HiveHelper.getHiveArrayFieldsTerminated(tableTask));
							}
						}
						else if("map".equalsIgnoreCase(column_type)){
							if(null!=strValue){
								strValue = StringEscapeUtils.unescapeJava(strValue);//转义字符
								MapForm form = new MapForm();
								strValue = form.evaluate(strValue);
							}
							if (index >= 0) {
								strValue = clReader[index].encrypt(strValue);
							}
							
						}
						else if("struct".equalsIgnoreCase(column_type)){
							
						}
						else{
							
							if (index >= 0) {
								strValue = clReader[index].encrypt(strValue);
							}
							
						}
						sb.append(strValue);
						
						
						sb.append(filesTerminated);//分隔符
					}
					line_temp = sb.toString();
					line_temp = line_temp.substring(0, line_temp.lastIndexOf(filesTerminated));

					line_temp = line_temp+ "\n";
					//logger.info(line_temp);
					out.write(line_temp.getBytes("UTF-8"));
				}
				out.flush();
				out.close();
			}

		return maskPartition_set;
	}

}