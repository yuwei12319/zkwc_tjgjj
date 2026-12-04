package com.cirrodata.mask.db2file;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.URI;
import java.net.URISyntaxException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.ShellUtils;
import com.oracle.mask.oracle2file.OracleToFileThread;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * hive,insert脱敏线程
 * 
 * @author lihuan
 */
public class CirroDataExportHDFSToFileThread extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(OracleToFileThread.class);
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
	File file;
	String delimiter = null;// 分隔字符
	List<String> writeToDeskList = new ArrayList<String>();
	private String[] tableColums = null;
	boolean whetherCreateColumnName = false;
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");

	String DBCharset;
	// 导出的文件默认是以0x01分割的
	private static final String FILESTERMINATED = "\001";

	// 同表多次脱敏区别标识
	String configIdMs = null;

	public CirroDataExportHDFSToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask,
			String sourceId, String sourceOwner, String sourceTable, String targetId, String targetOwner,
			String targetTable, String thread_sql, String tablePaging_id, boolean isTaskRun, String realPath,
			String databasecharacter, File file, String delimiter, boolean whetherCreateColumnName, String DBCharset,String[] tableColums) {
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
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		this.DBCharset = DBCharset;
		this.tableColums = tableColums;

	}
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}

	@SuppressWarnings("unused")
	public void run() {
		Logger task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
		this.delimiter = this.delimiter.replace("\\|","|");
		
		logger.info("数据库字符集==："+this.DBCharset);
		
		//如果是无头文件有列名则在第一个文件中写入列明
		//if(this.pagingNumber == 0&&this.whetherCreateColumnName){
		if(this.whetherCreateColumnName){
			super.writeHeaderColumnNameToFile(this.delimiter,this.tableTask,this.databasecharacter,this.file);
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Statement source_st = null;
		ResultSet source_rs = null;
		//String hdfsURL="hdfs://172.16.1.100:9000";
		String hdfsURL=ParamUtil.getParamValue("CIRRODATA_HDFS_URL");
		String hdfs_prefix=ParamUtil.getParamValue("CIRRODATA_TMP_HDFS_PREFIX");
		String hdfsPath=(hdfs_prefix==null?"/tmp/":hdfs_prefix)+tableTask.getTableOwner()+"/"+tableTask.getTableName();
		String LocalTmpPath=this.file.getName()+"_tmp";
		String CIRRODATA_HDFS_USER = ParamUtil.getParamValue("CIRRODATA_HDFS_USER");

		/*Configuration	conf = new Configuration();
		String hdfsName ="fs.defaultFS";
		conf.set(hdfsName, hdfsURL);*/
		
		try {
			//1、 CirroData Export HDFS
			logger.info("删除文件CIRRODATA_HDFS_USER=:"+CIRRODATA_HDFS_USER+"|hdfsURL=:"+hdfsURL+"|hdfsPath=:"+hdfsPath);
			deleteTmpHDFS(null,CIRRODATA_HDFS_USER,hdfsURL,hdfsPath);
			long start=System.currentTimeMillis();
			source_st = sourceConn.createStatement();
			logger.info("执行导出:"+this.thread_sql);
			source_rs = source_st.executeQuery(this.thread_sql);
			logger.info("{"+this.thread_sql+"},耗时："+(System.currentTimeMillis()-start)/1000.0+"秒");
			//2.从HDFS下载到本地
			start=System.currentTimeMillis();
			logger.info("下载文件hdfsURL=:"+hdfsURL+"|hdfsPath=:"+hdfsPath+"|LocalTmpPath=:"+LocalTmpPath);
			download(hdfsURL,hdfsPath,LocalTmpPath);
			logger.info("{"+this.thread_sql+"},耗时："+(System.currentTimeMillis()-start)/1000.0+"秒");
	
		} catch (Exception e2) {
			logger.error(">>>>>>>>>>>>>前提条件出错:",e2);
			task_logger.error(">>>>>>>>>>>>>前提条件出错:",e2);
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "前提条件异常:"+e2.getMessage());
			return;
		}
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		//3.脱敏执行
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
			
			if(!"0000".equals(maskingInfo.getRetCode())){
				Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, maskingInfo.getRetMessage());
				return;
			}
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		//List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		
		BufferedInputStream bis = null;
		BufferedReader reader = null;
		StringBuffer line_buffer = new StringBuffer();
		int index = -1;
		long start = System.currentTimeMillis();
		String line = null;
		BufferedWriter bw = null;
		Long sourceCount=0L;
		String retMessage = "";//返回信息
		try {
			bis = new BufferedInputStream(new FileInputStream(new File(LocalTmpPath)));
			reader = new BufferedReader(new InputStreamReader(bis, "UTF-8"),  4* 1024 * 1024);// 4M缓存
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(this.file), databasecharacter));
		// 脱敏
		 start=System.currentTimeMillis();
	 logger.info("开始脱敏{"+LocalTmpPath+"}");

		while ((line = reader.readLine()) != null) {
			if(pool.IS_POOL_STOP){
				break;
			}
			String[] columns = line.split(FILESTERMINATED, -1);
			for (int i = 0; i < columns.length; i++) {
				String column_value = columns[i];
//				if (column_value.contains("\\")) {
//					column_value = column_value.replace("\\", "\\\\").replace("\\\\N", "\\N");
//				}
				// 脱敏
				String column_name = tableColums[i];
				index = colNames.indexOf(column_name);// 检查是否脱敏列
				if (index >= 0 && null != column_value&& !"\\N".equals(column_value)) {
					column_value = clReader[index].encrypt(column_value);
				}
				if (i < columns.length - 1) {
					line_buffer.append(column_value+delimiter);
				} else {
					line_buffer.append(column_value);
				}
			}
			line_buffer.append("\n");
			bw.write(line_buffer.toString());
			//bw.write(line_buffer.toString().getBytes("UTF-8"));
			line_buffer.setLength(0);
			if(sourceCount++%10000==0) {
				bw.flush();
			}
		}
		bw.flush();
		bw.close();
		super.updateTablePagingStatus(tablePaging_id, 2);
		logger.info("开始脱敏{"+LocalTmpPath+"},耗时："+(System.currentTimeMillis()-start)/1000.0+"秒");

		}catch (Exception e) {
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, e.getMessage());
				e.printStackTrace();
				logger.error(this.targetOwner+this.targetTable,e);
				task_logger.error(this.targetOwner+this.targetTable,e);
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			
		} finally {
			logger.info("删除hdfs临时文件CIRRODATA_HDFS_USER=:"+CIRRODATA_HDFS_USER+"|hdfsURL=:"+hdfsURL+"|hdfsPath=:"+hdfsPath);
			deleteTmpHDFS(null,CIRRODATA_HDFS_USER,hdfsURL,hdfsPath);
			logger.info("删除本地临时文件LocalTmpPath=:"+LocalTmpPath);
			deleteTmpLocalPath(LocalTmpPath);
            //线程结束后处理
			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			task_logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			boolean onThreadFinished = false;
				onThreadFinished = super.onThreadFinished(tableTask,task,sourceConn);
			logger.info(onThreadFinished);
			task_logger.info(onThreadFinished);
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
				if (null != source_rs) {
					source_rs.close();
					source_rs = null;
				}
				if (null != source_st) {
					source_st.close();
					source_st = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}

	public void download(String hdfsURL, String hdfsPath, String LocalPath) throws IOException, URISyntaxException {
		long start = System.currentTimeMillis();
		logger.info("开始下载HDFS文件{" + hdfsPath + "}");
		String CIRRODATA_HDFS_USER = ParamUtil.getParamValue("CIRRODATA_HDFS_USER");
		FileSystem fs;
		try {
			fs = FileSystem.get(new URI(hdfsURL), new Configuration(),CIRRODATA_HDFS_USER);
			InputStream in = fs.open(new Path(hdfsPath));
			OutputStream out = new FileOutputStream(LocalPath);
			IOUtils.copyBytes(in, out, 4096, true);
			logger.info("下载HDFS文件{" + hdfsPath + "},耗时：" + (System.currentTimeMillis() - start) / 1000.0 + "秒");
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			logger.error("开始下载HDFS文件{" + hdfsPath + "}异常"+e.getMessage());
		}
		
	}

	public void deleteTmpHDFS( Configuration config,String CIRRODATA_HDFS_USER,String hdfsURL, String hdfsPath) {
		FileSystem fs = null;
		
		Configuration	conf = new Configuration();
		String hdfsName ="fs.defaultFS";
		conf.set(hdfsName, hdfsURL);
		
		try {
			fs = FileSystem.get(new URI(hdfsURL), conf,CIRRODATA_HDFS_USER);
			boolean b=fs.deleteOnExit(new Path(hdfsPath));
			logger.info("删除hdfsURL=:"+hdfsURL+"|HDFS文件{" + hdfsPath + "}：返回值"+b);
			
			boolean bb=fs.delete(new Path(hdfsPath),true);
			
			String deleteHdfs = "hdfs dfs -rm -r "+hdfsPath;
			
			//ShellUtils.execLocalCmd(deleteHdfs); 
			ShellUtils.exec(deleteHdfs.split(","));
			
			boolean p=fs.exists(new Path(hdfsPath));
			
			logger.info("判断HDFS文件{" + hdfsPath + "}：返回值p="+p);
			
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("删除HDFS文件{" + hdfsPath + "}异常"+e.getMessage());
		}
		
	}

	public void deleteTmpLocalPath(String LocalPath) {
		File file = new File(LocalPath);
		file.deleteOnExit();
		logger.info("删除文件{" + LocalPath + "}");
	}
}
