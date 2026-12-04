package com.informix.mask.hload.dbtofile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Date;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.ShellUtils;
import com.core.vo.DBRetMessage;
import com.informix.utils.InformixHloadUtils;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

public class HloadInformixtoFileThread  extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(HloadInformixtoFileThread.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	//String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	private String tableName;//原表名
	private long threadNumber;
	
	private String fileCharset;
	private String fileSeparator;
	private String fileSuffix;
	
	private String header;
	
	int logFlag=0;
	public HloadInformixtoFileThread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String fileCharset,String fileSeparator,String fileSuffix,String header) {
		this.threadNumber = i;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.tableName = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.fileCharset = fileCharset;
		this.fileSeparator = fileSeparator;
		this.fileSuffix = fileSuffix;
		this.header = header;
	}

	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeInformixHloadConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings({"unchecked","unused"})
	public void run() {
		
		String mkFilePath="";//文件路径
		String mkLogPath="";//生成日志路径
		
		//zxs add 2017-2-3
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		int count = 1;
		int colDataType = 0;
		int noOfColumns=0;
		ResultSetMetaData rsmd = null;
		String columnName = null;
		String strHANDLE_DIRTY_DATA = this.tableTask.getSkipDirtyData();
		String strValue = null;
		boolean b_mask_not_null = true;//脱敏的字段不能为空！
		String srcStrValue = " ";
		long sourceCount = 0L;
		
		Blob blob = null;
		Clob clob = null;
		BigDecimal lValue = null;
		InputStream inputStrm = null;
		InputStream isReader = null;
		Reader reader = null;
		//zxs add end 2017-2-3
		
	   boolean no_skip_dirty_data = true; //不过过脏数据
	   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		//Connection targetConn = getDbConnection(this.targetId);
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		 mkFilePath=System.getProperty("user.dir");
		 
		 FileUtils.mkDir(mkFilePath+"/HLOAD_LOG/");
		 
		 mkLogPath=mkFilePath+"/HLOAD_LOG/"+"HLOAD_"+this.tableTask.getTableOwner()+"_"+this.tableTask.getTableName()+".log";
		
		//2.正在执行中的线程设置表状态(不包含等待队列中的)
		//TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3);//3执行中
		
		//3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");

		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		
		int status=0;
		String retMessage="";
		long sucImpTotal = 0L;
		long sucExpTotal = 0L;
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			//super.updateTablePagingStatus(tablePaging_id, 3);
			
			status=TaskStatusContants.TABLE_TASK_STATUS_FAILURE;
			retMessage="获取算法信息异常:"+e.getMessage();
			this.tableTask.setRetmessage(retMessage);
			this.tableTask.setStatus(status);
			this.tableTask.setEndDate(new Date());
			TableTaskManager.updateTableTask(this.tableTask);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		List<TableColumnsTask> colslist = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		DBRetMessage impDBRetMessage = new DBRetMessage();
		DBRetMessage expDBRetMessage = new DBRetMessage();
		long kLength = 0L;
		try {
			long data_length = 1L; 
		
			if (pool.IS_POOL_STOP) {
				return;
			}
			//库到文件
			expDBRetMessage = InformixHloadUtils.dbToFile( sourceConn, tableTask, mkFilePath, mkLogPath);
			
			if (pool.IS_POOL_STOP) {
				return;
			}
			
			// 文件到文件脱敏
			 kLength = InformixHloadUtils.fileToMaskingFile( tableTask,  colslist, LOG_FILE_PATH, interfaceUrl, mkFilePath, mkLogPath,
					 this.fileCharset,this.fileSeparator,this.targetOwner,this.fileSuffix,this.header);
			
			//删除源csv文件
			FileUtils.deleteFile(mkFilePath+"/"+tableName+".csv");
			//删除源xml文件
			FileUtils.deleteFile(mkFilePath+"/"+tableName+".xml");
			
			if (pool.IS_POOL_STOP) {
				return;
			}
			
			//删除目标csv文件
			FileUtils.deleteFile(mkFilePath+"/"+tableName+"-_-out.csv");
			//删除目标xml文件
			FileUtils.deleteFile(mkFilePath+"/"+tableName+"-_-out.xml");
			
			
			//文件合并   FILE_MERGE
			String FILE_MERGE = ParamUtil.getParamValue("FILE_MERGE");
			
			String user_dir = System.getProperty("user.dir");
			
			//   /root/yuw/hdmsweb/bin
			//   /root/yuw/hdmsweb/webapps/hdm/WEB-INF/classes/shell/
			
			//String FILE_MERGE_SH_PATH = ParamUtil.getParamValue("FILE_MERGE_SH_PATH");
			String FILE_MERGE_SH_PATH = user_dir.replace("hdmsweb/bin", "hdmsweb/webapps/hdm/WEB-INF/classes/shell/");
			
			
			logger.info("文件合并   FILE_MERGE=:"+FILE_MERGE);
			
			logger.info("文件合并 SH  FILE_MERGE_SH_PATH=:"+FILE_MERGE_SH_PATH);
			
			if(null!=FILE_MERGE && "Y".equals(FILE_MERGE)){
				File file = new File(tableTask.getTargetTableOwner() + tableTask.getTableOwner() +"/"+tableTask.getTableName()+"/"+tableTask.getTableName());
				logger.info("合并后文件路径："+tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner() +"/"+tableTask.getTableName()+"/"+tableTask.getTableName());
				if(file.exists()){
					file.delete();
					logger.info("合并后文件删除成功");
				}
			// 源文件的目录    源文件的名字   目标文件的目录   目标文件名 
				String sh = "sh "+FILE_MERGE_SH_PATH+"/FILE_MERGE2.sh " +
		    		(tableTask.getTargetTableOwner()+"/"+tableTask.getTableOwner()
		    				+"/"+tableTask.getTableName() + "/ " +tableTask.getTableName()+ " "+ tableTask.getTargetTableOwner()+"/"+tableTask.getTableOwner()
		    				+"/"+tableTask.getTableName())+
		    		"/ "+tableTask.getTableName();
				
				logger.info("文件合并 SH  命令=:"+sh+"::开始!");
				
				String[] str2=new String[]{sh};
				
				ShellUtils.exec(str2);
				
				logger.info("文件合并 SH  命令=:"+sh+"::结束!");
				
			}
			
			status=TaskStatusContants.TABLE_TASK_STATUS_SUCCEED;
			retMessage="成功!";
			
		} catch (Exception e) {
			
			status=TaskStatusContants.TABLE_TASK_STATUS_FAILURE;
			retMessage="脱敏异常:"+e.getMessage();
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, e.getMessage());
			e.printStackTrace();
		} finally {
		//	super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
            //线程结束后处理
		//	boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
		//	logger.debug(onThreadFinished);
			
			//删除源csv文件
			try {
				FileUtils.deleteFile(mkFilePath+"/"+tableName+".csv");
				//删除源xml文件
				FileUtils.deleteFile(mkFilePath+"/"+tableName+".xml");
				
				//删除目标csv文件
				FileUtils.deleteFile(mkFilePath+"/"+tableName+"-_-out.csv");
				//删除目标xml文件
				FileUtils.deleteFile(mkFilePath+"/"+tableName+"-_-out.xml");
			} catch (Exception e1) {
				logger.error("删掉文件异常::::"+e1);
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}
			
			//6.释放资源
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
				/*if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
					targetConn = null;
				}*/
				if (null != source_rs) {
					source_rs.close();
					source_rs = null;
				}
				if(null != source_st){
					source_st.close();
					source_st = null;
				}
				if(null != target_pst){
					target_pst.close();
					target_pst = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		
		this.tableTask.setRetmessage(retMessage);
		this.tableTask.setStatus(status);
		this.tableTask.setEndDate(new Date());
		this.tableTask.setTargetCount(kLength);
		
		TableTaskManager.updateTableTask(this.tableTask);
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+"结束!");
	}

}
