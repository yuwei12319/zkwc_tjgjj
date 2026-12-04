package com.hive.filetodb.mask.hdpthread;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.hive.ql.exec.vector.VectorizedRowBatch;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.io.SequenceFile.CompressionType;
import org.apache.log4j.Logger;
import org.apache.orc.CompressionKind;
import org.apache.orc.OrcFile;
import org.apache.orc.TypeDescription;
import org.apache.orc.Writer;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.FileToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive.mask.out.HdfsOuter;
import com.hive.mask.out.OrcOuter;
import com.hive.mask.out.SeqfileOuter;
import com.hive.utils.HiveBroker;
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
@SuppressWarnings("unchecked")
public class HiveFileToHdfsThread extends FileToDbThread implements Runnable {

	Logger logger = Logger.getLogger(HiveFileToHdfsThread.class);
	
	String sourceId;
	String sourceOwner;
	String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	boolean isTaskRun = false; // 任务线程池
	String realPath = null;
	String databasecharacter = null;
	String attribute1 = null;// 冗余字段设置为目标临时文件目录
	int pagingNumber = 0;
	
	String hiveTargetHdfsPath;

	String file_dir_path;
	String file_name;
	String typeDescription;

	TablePaging tablePaging;
	String query_columns;//查询的列
	
	// hive 表字段分隔符
    String hiveTableFieldsTerminated;
	// 文件分隔符
	String fileSeparator;
	Connection targetConn;

	public HiveFileToHdfsThread(int pagingNumber, Task task,
			TableTask tableTask, String sourceId, String sourceOwner,
			String sourceTable, String targetId, String targetOwner,
			String targetTable, String thread_sql,
			boolean isTaskRun, String realPath, String databasecharacter,
			 String attribute1, String tablePagingId,
			String hiveTargetHdfsPath, String file_dir_path, String file_name,
			String typeDescription, TablePaging tablePaging,String tableColumns) {
		this.pagingNumber = pagingNumber;
		
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
		this.hiveTargetHdfsPath = hiveTargetHdfsPath;

		this.file_dir_path = file_dir_path;
		this.file_name = file_name;
		this.typeDescription = typeDescription;
		this.tablePaging = tablePaging;
		this.query_columns = tableColumns;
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
	@SuppressWarnings("deprecation")
	public void run() {

		logger.info(this.tableTask.getTableOwner() + "."+ this.tableTask.getTableName() + "线程" + this.pagingNumber+ "启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

		String retMessage = "";// 返回信息
	
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		Configuration targetConf = new Configuration();
		//Connection targetConn = getDbConnection(this.targetId);
		
		String inputFile = file_dir_path + "/" + file_name;
		try {

			String HIVE_TARGET_HDFS_USER = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");
			
			int bath=Integer.valueOf(ParamUtil.getParamValue("HIVE_BATH_FLUSH"));
		
		
			// HDFS 上传路径
			String targetFilePath = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH_PRE") +tablePaging.getAttribute4()+"/";
			// start
			
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(new File(inputFile)));
			
			BufferedReader reader = new BufferedReader(new InputStreamReader(bis, "UTF-8"), 2 * 1024 * 1024);// 2M缓存
	

			// HDFS 上传文件路径: 加上时间戳避免在不重建表，不清空表是，文件名相同报错
			Path path = new Path(targetFilePath + tablePaging.getQuerysql()+"_"+System.currentTimeMillis());
			logger.info( "线程 " + this.pagingNumber+" 开始上传压缩文件："+path.toString());

			FileSystem fs = FileSystem.get(URI.create(targetFilePath),targetConf, HIVE_TARGET_HDFS_USER);
			String HIVE_STORE_FORMAT = ParamUtil.getParamValue("HIVE_STORE_FORMAT");
			HdfsOuter hdfsOuter = null;
			long row = 0L;
			String line = "";
			//Hive 默认字符分隔符  orc 格式数据导出是用默认分隔符，sequencefile 格式使用自定义的字段分隔符
			//String filesTerminated = "\001";
			if ("ORC".equalsIgnoreCase(HIVE_STORE_FORMAT)) {
				
				logger.info( "线程 " + this.pagingNumber+"  : "+this.targetOwner+"."+this.targetTable+" 表结构信息："+typeDescription);
				TypeDescription schema = TypeDescription
						.fromString(typeDescription);
				//stripeSize 不能设置过小，数据量特别大，表字段特别多的时候 如果stripeSize 设置过小。会使hiveserver2服务断开连接
				Writer writer = OrcFile.createWriter(path, OrcFile
						.writerOptions(targetConf).setSchema(schema)
						.stripeSize(64*1024*1024).bufferSize(262144).blockSize(
								256*1024*1024).compress(CompressionKind.ZLIB)
						.version(OrcFile.Version.CURRENT).fileSystem(fs));
				VectorizedRowBatch batch = schema.createRowBatch(bath);
				hdfsOuter = new OrcOuter(writer,schema, batch);
			} else if ("sequencefile".equalsIgnoreCase(HIVE_STORE_FORMAT)) {

				LongWritable key = new LongWritable();
				Text value = new Text();
				org.apache.hadoop.io.SequenceFile.Writer writer = SequenceFile
						.createWriter(fs, targetConf, path, LongWritable.class,
								Text.class, CompressionType.BLOCK);
				hdfsOuter = new SeqfileOuter(writer, key, value);
				//获取自定义字段分隔符
				//filesTerminated = HiveHelper.getHiveFieldsTerminated(this.tableTask);
			}

			long start=System.currentTimeMillis();
			 StringBuffer line_buffer = new StringBuffer();
			while ((line = reader.readLine()) != null) {
				if(line.indexOf("\000\001")>=0){
					line=line.replace("\000\001", "");	
				}
				line=line.replace(hiveTableFieldsTerminated, fileSeparator);
				long rowIndex=hdfsOuter.writer(line, row++);
				//清空 line_buffer
				line_buffer.setLength(0);
				if(rowIndex==bath-1){
					hdfsOuter.flush();
				}
			}
			hdfsOuter.flush();
			hdfsOuter.close();
			reader.close();
			bis.close();
			long end=System.currentTimeMillis();
			logger.info( "线程 " + this.pagingNumber+" : "+path.toString() + " 已经写入HDFS,共耗时："+(end-start)/1000.0+" 秒 !");

			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", tablePaging.getId());
			// 用于查看还有多少文件没有上传到HDFS中
			if(HiveHelper.checkUploadStateState(tableTask,task, tpMapper)){
				// 更新目标表数量
				HiveHelper.updateTargetTableCount(targetConn, tableTask);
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
		
	}
}