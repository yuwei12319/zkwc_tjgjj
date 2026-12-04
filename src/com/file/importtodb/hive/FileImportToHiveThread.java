package com.file.importtodb.hive;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.sql.Connection;
import java.util.Date;

import org.apache.commons.lang.StringUtils;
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

import com.core.mask.TableTaskManager;
import com.file.importtodb.FileImportToDbTask;
import com.hive.mask.out.HdfsOuter;
import com.hive.mask.out.OrcOuter;
import com.hive.mask.out.SeqfileOuter;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.TaskStatusContants;

/**
 * hdp多线程落地压缩脱敏
 * 
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class FileImportToHiveThread extends FileImportToDbTask  {

	Logger logger = Logger.getLogger(FileImportToHiveThread.class);
	
	int pagingNumber = 0;
	Task task;
	TableTask tableTask;
	
	File tableFile;
	String targetTableHdfsPath;
	String typeDescription;
	// hive 表字段分隔符
	String hiveTableFieldsTerminated;
	// 文件分隔符
	String fileSeparator;
	// 文件字符集
	String strFileCharacter; 
	//Connection targetConn;

	public FileImportToHiveThread(int pagingNumber, Task task,TableTask tableTask, File tableFile,String targetTableHdfsPath,String typeDescription,String hiveTableFieldsTerminated,String fileSeparator) {
		this.pagingNumber = pagingNumber;
		this.task = task;
		this.tableTask = tableTask;
		this.tableFile = tableFile;
		this.targetTableHdfsPath = targetTableHdfsPath;
		this.typeDescription = typeDescription;
		this.hiveTableFieldsTerminated = hiveTableFieldsTerminated;
		this.fileSeparator = fileSeparator;
		
	}

	/* (non-Javadoc)
	 * @see java.lang.Runnable#run()
	 */
	@SuppressWarnings("deprecation")
	public void run() {

		logger.info(this.tableTask.getTableOwner() + "."
				+ this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!");
	

		String retMessage = "";// 返回信息
		long  totalCount=0;
		Configuration targetConf = new Configuration();
		//String inputFile =filePath;
		try {

			String HIVE_TARGET_HDFS_USER = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");
		
			int bath=Integer.valueOf(ParamUtil.getParamValue("HIVE_BATH_FLUSH"));
	
			// HDFS 上传路径
			//String targetFilePath = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH_PRE") +tablePaging.getAttribute4()+"/";
			// start
			String targetFilePath = targetTableHdfsPath;

			
			
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(tableFile));
			
			if(null==strFileCharacter||"".equals(strFileCharacter)){
				strFileCharacter = "UTF-8";
			}
			BufferedReader reader = new BufferedReader(new InputStreamReader(bis, strFileCharacter), 2 * 1024 * 1024);// 2M缓存
	

			// HDFS 上传文件路径: 加上时间戳避免在不重建表，不清空表是，文件名相同报错
			//Path path = new Path(targetFilePath + "000000_0"+"_"+System.currentTimeMillis());
			Path path = new Path(targetFilePath + "000000_0"+"_"+pagingNumber);

			logger.info( "线程 " + this.pagingNumber+" 开始上传压缩文件："+path.toString());

			FileSystem fs = FileSystem.get(URI.create(targetFilePath),targetConf, HIVE_TARGET_HDFS_USER);
			String HIVE_STORE_FORMAT = ParamUtil.getParamValue("HIVE_STORE_FORMAT");
			HdfsOuter hdfsOuter = null;
			long row = 0L;
			String line = "";
			//Hive 默认字符分隔符  orc 格式数据导出是用默认分隔符，sequencefile 格式使用自定义的字段分隔符
			String filesTerminated = "\001";
			if ("ORC".equalsIgnoreCase(HIVE_STORE_FORMAT)) {
				
				logger.info( "线程 " + this.pagingNumber+"  : "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+" 表结构信息："+typeDescription);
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
				//获取自定义字段分隔符
				filesTerminated = hiveTableFieldsTerminated;
			} else if ("sequencefile".equalsIgnoreCase(HIVE_STORE_FORMAT)) {

				LongWritable key = new LongWritable();
				Text value = new Text();
				org.apache.hadoop.io.SequenceFile.Writer writer = SequenceFile
						.createWriter(fs, targetConf, path, LongWritable.class,
								Text.class, CompressionType.BLOCK);
				hdfsOuter = new SeqfileOuter(writer, key, value);
				//获取自定义字段分隔符
				filesTerminated = hiveTableFieldsTerminated;
			}
			
			long start=System.currentTimeMillis();
			 StringBuffer line_buffer = new StringBuffer();
    logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+" 文件：["+tableFile+"],文件字符集：["+strFileCharacter+"],文件分隔符["+fileSeparator+"],hive 文件分割符：["+filesTerminated+"]");
			
			while ((line = reader.readLine()) != null) {
				totalCount++;
				if(line.indexOf("\000\001")>=0){
					line=line.replace("\000\001", "");	
				}
				String[] columns = line.split(fileSeparator,-1);
				
				for(int i=0;i<columns.length;i++){
					String column_value =columns[i];
					
					//根据需求 去掉字段两端双引号
					if(column_value.startsWith("\"")&&column_value.endsWith("\"")) {
						column_value = StringUtils.stripStart(column_value, "\"");
						column_value = StringUtils.stripEnd(column_value, "\"");
					}	
					if(i<columns.length-1){
						line_buffer.append(column_value+filesTerminated);
					}else{
						line_buffer.append(column_value);
					}
				}
				
				String out_line = line_buffer.toString();
				long rowIndex=hdfsOuter.writer(out_line, row++);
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

		 
		     /*	// 用于查看还有多少文件没有上传到HDFS中
			if(HiveHelper.checkUploadStateState(tableTask,task, tpMapper)){
				// 更新目标表数量
				HiveHelper.updateTargetTableCount(targetConn, tableTask);
				// 跟新表状态
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(tableTask.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
			}*/	
			tableTask.setEndDate(new Date());
			tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
			TableTaskManager.updateTableTaskByTableTask(tableTask);
		} catch (Exception e) {
			e.printStackTrace();	
			tableTask.setStatus(5);// 5=失败
			tableTask.setEndDate(new Date());
			retMessage = e.getMessage();
			if (null != retMessage && retMessage.length() > 500) {
				retMessage = retMessage.substring(0, 500);
			}
			tableTask.setRetmessage(retMessage);
			TableTaskManager.updateTableTaskByTableTask(tableTask);
		}finally {
			TableTaskManager.updateTableTargetCount(tableTask.getTableId(),totalCount);
		}
		
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		// TODO Auto-generated method stub
		return null;
	}
}