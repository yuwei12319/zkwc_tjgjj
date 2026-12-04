package com.hive.mask.hdpthread;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.URI;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.hadoop.conf.Configuration;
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
 * hdp多线程落地压缩脱敏
 * 
 * @author zcy
 */
public class FileToHdfsThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(FileToHdfsThread.class);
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
	String  convertSql=null;
	String file_dir_path;
	String file_name;
	String typeDescription;
	TablePaging tablePaging;
	String query_columns;//查询的列
	private static final String SUFFIX="_txt";
	private static final String FILESTERMINATED = "\001";
	FileSystem fileSystem = null;
	private AtomicInteger atomicInteger=null;
	public FileToHdfsThread(int pagingNumber, ThreadPool pool, Task task,
			TableTask tableTask, String sourceId, String sourceOwner,
			String sourceTable, String targetId, String targetOwner,
			String targetTable, String thread_sql, String tablePaging_id,
			boolean isTaskRun, String realPath, String databasecharacter,
			long sourceCount, String attribute1, String tablePagingId,
			String hiveTargetHdfsPath, String file_dir_path, String file_name,
			String typeDescription, TablePaging tablePaging,String tableColumns,AtomicInteger atomicInteger,String  convertSql) {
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

		this.file_dir_path = file_dir_path;
		this.file_name = file_name;
		this.typeDescription = typeDescription;
		this.tablePaging = tablePaging;
		this.query_columns = tableColumns;
		this.atomicInteger=atomicInteger;
		this.convertSql=convertSql;
	}

	public Connection getDbConnection(String sourceTargetId) throws ClassNotFoundException, EncryptionException, SQLException {
		HiveBroker hb = new HiveBroker();
		Connection conn  = hb.getConnectionBySourceTargetId(sourceTargetId);
		return conn;
	}
	/**
	 *  检查表的状态
	 * @param tableTask
	 * @param task
	 * @param tpm
	 * @return
	 */
	private boolean checkTableState(TableTask tableTask, Task task,
			TablePagingMapper tpm) {
		// N 失败状态
		int num = tpm.getUploadStateByuploadSate(tableTask.getTaskId(), tableTask.getTableId(),"N");
		if (num == 0) {
			return true;
		} else {
			return false;
		}
	}
	private void convertTempTable() throws ClassNotFoundException, EncryptionException, SQLException {
		Connection targetConn = getDbConnection(this.targetId);
		Statement source_st=null;
		try {
			 source_st = targetConn.createStatement();
			logger.info("convert:sql:"+convertSql);
			source_st.execute(convertSql);
		}finally {
			String dropSql="drop table IF  EXISTS "+ tablePaging.getAttribute10();
			logger.info("dropSql:"+dropSql);
			source_st.execute(dropSql);
			new HiveBroker().closeConnection(targetConn);
		}
	}
	
	/* (non-Javadoc)
	 * @see java.lang.Runnable#run()
	 */
	public void run() {

		logger.info(this.tableTask.getTableOwner() + "."
				+ this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

		//String retMessage = "";// 返回信息

		// 源表数据循环落目标hdfs
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> column_list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		//Configuration targetConf = new Configuration();
		Configuration targetConf = HiveDBUtil.getHDFSConfiguration("target");
		Connection targetConn = null;
		
		String inputFile = file_dir_path + "/" + file_name;
		try {
			
			String HIVE_TARGET_HDFS_USER = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");
			// 获取所有的脱敏列
			String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
			String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
			int bath=Integer.valueOf(ParamUtil.getParamValue("HIVE_BATH_FLUSH"));
			//logger.info("批量提交的批次数数量："+bath);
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

			// HDFS 上传路径
			//在 conf中设
			//String targetFilePath = targetConf.get("fs.defaultFS")==null?"":(targetConf.get("fs.defaultFS")+"/")+tablePaging.getAttribute4()+"/";
			String targetTempFilePath = targetConf.get("fs.defaultFS")==null?"":(targetConf.get("fs.defaultFS")+"/")+tablePaging.getAttribute4().split(tableTask.getTableName())[0]+tablePaging.getAttribute10().split("\\.")[1]+"/";

			// start
			
			File sen_file = new File(inputFile);
			File mask_file = new File(inputFile+SUFFIX);
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(sen_file));
			
			BufferedReader reader = new BufferedReader(new InputStreamReader(bis, "UTF-8"), 2 * 1024 * 1024);// 2M缓存
			BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(mask_file), databasecharacter));


			// HDFS 上传文件路径: 加上时间戳避免在不重建表，不清空表是，文件名相同报错
			//Path path = new Path(targetFilePath + tablePaging.getQuerysql()+"_"+System.currentTimeMillis());
			//Path path = new Path(targetFilePath + tablePaging.getQuerysql());
			logger.info(targetConf.get("fs.defaultFS")+ "线程 " + this.pagingNumber+" 开始上传压缩文件："+targetTempFilePath.toString());

			if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HDFS_TARGET_KERBEROS"))) {
			fileSystem = FileSystem.get(URI.create(targetTempFilePath),targetConf);
			}else {
			fileSystem = FileSystem.get(URI.create(targetTempFilePath),targetConf, HIVE_TARGET_HDFS_USER);
			}
			//String HIVE_STORE_FORMAT = ParamUtil.getParamValue("HIVE_STORE_FORMAT");
			//HdfsOuter hdfsOuter = null;
		//	long row = 0L;
			String line = "";
			//Hive 默认字符分隔符  orc 格式数据导出是用默认分隔符，sequencefile 格式使用自定义的字段分隔符
			//String filesTerminated = "\001";
//			if ("ORC".equalsIgnoreCase(HIVE_STORE_FORMAT)) {
//				
//				//logger.info( "线程 " + this.pagingNumber+"  : "+this.targetOwner+"."+this.targetTable+" 表结构信息："+typeDescription);
//				TypeDescription schema = TypeDescription
//						.fromString(typeDescription);
//				//stripeSize 不能设置过小，数据量特别大，表字段特别多的时候 如果stripeSize 设置过小。会使hiveserver2服务断开连接
//				Writer writer = OrcFile.createWriter(path, OrcFile
//						.writerOptions(targetConf).setSchema(schema)
//						.stripeSize(64*1024*1024).bufferSize(262144).blockSize(
//								256*1024*1024).compress(CompressionKind.ZLIB)
//						.version(OrcFile.Version.CURRENT).fileSystem(fileSystem));
//				VectorizedRowBatch batch = schema.createRowBatch(bath);
//				hdfsOuter = new OrcOuter(writer,schema, batch);
//			} else if ("sequencefile".equalsIgnoreCase(HIVE_STORE_FORMAT)) {
//
//				LongWritable key = new LongWritable();
//				Text value = new Text();
//				org.apache.hadoop.io.SequenceFile.Writer writer = SequenceFile
//						.createWriter(fileSystem, targetConf, path, LongWritable.class,
//								Text.class, CompressionType.BLOCK);
//				hdfsOuter = new SeqfileOuter(writer, key, value);
//				//获取自定义字段分隔符
//				filesTerminated = HiveHelper.getHiveFieldsTerminated(this.tableTask);
//			}else if("textfile".equalsIgnoreCase(HIVE_STORE_FORMAT)) {
//				
//				FSDataOutputStream  writer = fileSystem.create(path);
//				hdfsOuter = new TextOuter(writer);
//			}

			long start=System.currentTimeMillis();
			long rowIndex=0;
			 if ("MASKING".equals(tableTask.getBussineType())||"ZMASK".equals(tableTask.getBussineType())) {
				 //脱敏
				 StringBuffer line_buffer = new StringBuffer();
					while ((line = reader.readLine()) != null) {
						if(line.indexOf("\000\001")>=0){
							line=line.replace("\000\001", "");	
						}
						String[] columns = line.split(FILESTERMINATED,-1);
						int index = -1;
						for(int i=0;i<columns.length;i++){
							String column_value =columns[i];
							String column_name = query_columns_map.get(i);
							index = colNames.indexOf(column_name);// 检查是否脱敏列
							if (index >= 0&&null!=column_value&&!"\\N".equals(column_value)) {
								column_value = clReader[index].encrypt(column_value);
							}
							if(i<columns.length-1){
								line_buffer.append(column_value+FILESTERMINATED);
							}else{
								line_buffer.append(column_value);
							}
						}
						//String out_line = line_buffer.toString();
						//out_line = StringUtils.strip(out_line,filesTerminated);
						rowIndex++;
						bw.write(line_buffer.toString()+"\n");
						//清空 line_buffer
						line_buffer.setLength(0);
						if(rowIndex==bath-1){
							bw.flush();
						}
					}	 
			 }else{
				 //迁移
					while ((line = reader.readLine()) != null) {
						if(line.indexOf("\000\001")>=0){
							line=line.replace("\000\001", "");	
						}
						rowIndex++;
						bw.write(line+"\n");
						if(rowIndex==bath-1){
							bw.flush();
						}
					} 
			 }
			 bw.flush();
			 bw.close();
			reader.close();
			bis.close();
			long end=System.currentTimeMillis();
			logger.info(rowIndex+String.format("-线程[%d],路径[%s],文件大小[%f]M,脱敏耗时[%f]秒 " , this.pagingNumber,inputFile ,(sen_file.length()/1024/1024.0),(end-start)/1000.0));
			 start=System.currentTimeMillis();
			//上传到HDFS
			fileSystem.copyFromLocalFile(true, new Path(mask_file.getAbsolutePath()), new Path(targetTempFilePath));
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", tablePaging.getId());
			int decrement=	atomicInteger.decrementAndGet();
			logger.info(decrement+String.format("-线程[%d],路径[%s],文件大小[%f]M,已经写入HDFS集群，耗时[%f]秒 " , this.pagingNumber,targetTempFilePath.toString() ,(sen_file.length()/1024/1024.0),(System.currentTimeMillis()-start)/1000.0));
			if(decrement==0) {
				 start=System.currentTimeMillis();
				//txt格式转换为orc、parquet等格式。
				//INSERT OVERWRITE 转换
				//删除临时表
				convertTempTable();
				logger.info(String.format("路径[%s]，耗时[%f]秒 " ,mask_file.getAbsolutePath(), (sen_file.length()/1024/1024.0),(System.currentTimeMillis()-start)/1000.0));
			}
			//targetConn = getDbConnection(this.targetId);
		} catch (Exception e) {
			e.printStackTrace();
			tpMapper.updateUploadStatebyId("N", tablePaging.getId());
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
		/*	TableTask tableTask_err = new TableTask();
			tableTask_err.setTableId(tableTask.getTableId());
			tableTask_err.setStatus(5);// 5=失败
			tableTask_err.setEndDate(new Date());
			retMessage = e.getMessage();
			if (null != retMessage && retMessage.length() > 500) {
				retMessage = retMessage.substring(0, 500);
			}
			tableTask_err.setRetmessage(retMessage);
			TableTaskManager.updateTableTask(tableTask_err);*/

		}
		finally{
			// 用于查看还有多少文件没有上传到HDFS中
			if(HiveHelper.checkUploadStateState(tableTask,task, tpMapper)){
				
				// 更新目标表数量
				if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_COUNT_TARGET_ROWS"))) {
					try {
						targetConn = getDbConnection(this.targetId);
						HiveHelper.updateTargetTableCount(targetConn, tableTask);
						//关闭连接
						new HiveBroker().closeConnection(targetConn);
					} catch (Exception e) {
						logger.error("更新目标表数量错误！");
						e.printStackTrace();
					}
					
				}
				// 跟新表状态
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(tableTask.getTableId());
				//tableTask_end.setStatus(4);// 4=成功
				if(checkTableState(tableTask, task, tpMapper)){
					tableTask_end.setStatus(4);
				}else{
					tableTask_end.setStatus(5);
				}
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
			}
	//	FileSyste.get机制，查看源码可知，首先会根据fs.hdfs.impl.disable.cache，是否去缓存cache中找连接，默认是去缓存中找连接的
//			if(null!=fileSystem){
//				try {
//					fileSystem.close();
//					//logger.info("hdfs 连接正常关闭！");
//				} catch (IOException e) {
//					logger.error("hdfs 连接关闭异常！");
//					e.printStackTrace();
//				}
//			}
			
			//logger.info("开始删除本地文件 >>"+inputFile);
			HiveHelper.deleteLocalFileByPath(inputFile);
		}
	}
}