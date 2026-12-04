package com.core.mask;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.sql.Connection;
import java.util.AbstractQueue;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import com.core.utils.DbHelper;
import com.zhhr.entity.*;
import com.zhhr.util.DictUtil;
import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import Edms.StringEncrypter;

import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.core.utils.OSUtils;
import com.core.utils.ShellUtils;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public abstract class DbToFileTask  extends Thread {
	public Logger logger = Logger.getLogger(DbToDbTask.class);
	//获取一次线程解决的行数
	//public abstract int getThreadRowNum();



	//失败的任务
		protected  AbstractQueue<TableTask> failTableQueue =null;
		
		//IP地址初始值
		protected  static final String TEMPIPSTATE="未分配";
	 //获得连接
	public abstract Connection getDbConnection(String sourceTargetId) throws Exception;
	
	//监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	
	//获取表任务
	public List<TableTask> getTableTask(String taskId) {
		
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getTableTaskByTaskId(taskId);
		return list;
	}
		
	public List<TableTask> getDisableTableTaskByTaskId(String taskId) {
			
			TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			List<TableTask> list = ttm.getDisableTableTaskByTaskId(taskId);
			return list;
		}
	public List<TableTask> getDisableAndFailTableTaskByTaskId(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableAndFailTableTaskByTaskId(taskId);
		return list;
	}
	public List<TableTask> getTableTaskByTableId(String tableId) {
		List<TableTask> list = new ArrayList<TableTask>();
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableTask tableTask = ttm.selectByPrimaryKey(tableId);
		list.add(tableTask);
		return list;
	}
	public String getMysqlColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			if("datetime".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
				//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
			}else{
				stringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");	
			}
		}
		String columns = stringBuffer.toString();
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}

	public String getDsdMysqlColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		StringBuffer dsdStringBuffer=new StringBuffer();
		boolean dsdTag = false;
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			//是否按导数单列导数： attribute8  Y是，N否
			String isDsdTag = tableColumnsTask.getAttribute1();
			logger.info(isDsdTag+"|"+tableColumnsTask.getColumnName()+"|"+(null!=isDsdTag && "DSD".equals(isDsdTag)));
			if(null!=isDsdTag && "DSD".equals(isDsdTag)){
				dsdTag = true;
				//dsdStringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
				if("datetime".equals(tableColumnsTask.getDataType())){
					dsdStringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
					//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
				}else{
					dsdStringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");
				}
			}
			if("datetime".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
				//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
			}else{
				stringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");
			}
		}
		String columns = "";
		if(dsdTag){
			columns=dsdStringBuffer.toString();
		}else{
			columns=stringBuffer.toString();
		}
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}

	public String getDsdTiDBColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		StringBuffer dsdStringBuffer=new StringBuffer();
		boolean dsdTag = false;
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			//是否按导数单列导数： attribute8  Y是，N否
			String isDsdTag = tableColumnsTask.getAttribute1();
			logger.info(isDsdTag+"|"+tableColumnsTask.getColumnName()+"|"+(null!=isDsdTag && "DSD".equals(isDsdTag)));
			if(null!=isDsdTag && "DSD".equals(isDsdTag)){
				dsdTag = true;
				//dsdStringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
				if("datetime".equals(tableColumnsTask.getDataType())){
					dsdStringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
					//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
				}else{
					dsdStringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");
				}
			}
			if("datetime".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
				//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
			}else{
				stringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");
			}
		}
		String columns = "";
		if(dsdTag){
			columns=dsdStringBuffer.toString();
		}else{
			columns=stringBuffer.toString();
		}
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}


	public String getTiDBColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			if("datetime".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
				//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
			}else{
				stringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");	
			}
		}
		String columns = stringBuffer.toString();
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}

	public String getOBMysqlColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			if("datetime".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
				//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
			}else{
				stringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");
			}
		}
		String columns = stringBuffer.toString();
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}

	public String getDsdOBMysqlColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		StringBuffer dsdStringBuffer=new StringBuffer();
		boolean dsdTag = false;
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			//是否按导数单列导数： attribute8  Y是，N否
			String isDsdTag = tableColumnsTask.getAttribute1();
			logger.info(isDsdTag+"|"+tableColumnsTask.getColumnName()+"|"+(null!=isDsdTag && "DSD".equals(isDsdTag)));
			if(null!=isDsdTag && "DSD".equals(isDsdTag)){
				dsdTag = true;
				//dsdStringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
				if("datetime".equals(tableColumnsTask.getDataType())){
					dsdStringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
					//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
				}else{
					dsdStringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");
				}
			}
			if("datetime".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("date_format(`"+tableColumnsTask.getColumnName()+"`,'%Y-%m-%d %H:%i:%S') `"+tableColumnsTask.getColumnName()+"`,");
				//date_format(`update_time`,'%Y-%m-%d %H:%i:%S')  `update_time`
			}else{
				stringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");
			}
		}
		String columns = "";
		if(dsdTag){
			columns=dsdStringBuffer.toString();
		}else{
			columns=stringBuffer.toString();
		}
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}
	
	public String getColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			stringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
		}	
		String columns = stringBuffer.toString();
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}

	public String getDsdColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getDsdTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		StringBuffer dsdStringBuffer=new StringBuffer();
		boolean dsdTag = false;
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
		//是否按导数单列导数： attribute8  Y是，N否
			String isDsdTag = tableColumnsTask.getAttribute1();
			logger.info(isDsdTag+"|"+tableColumnsTask.getColumnName()+"|"+(null!=isDsdTag && "DSD".equals(isDsdTag)));
			if(null!=isDsdTag && "DSD".equals(isDsdTag)){
				dsdTag = true;
				dsdStringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
			}
			stringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
		}
		String columns = "";
		if(dsdTag){
			columns=dsdStringBuffer.toString();
		}else{
			columns=stringBuffer.toString();
		}
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}
	public String getCirroDataColumns(String tableId){

		List<Dictionary> listDict = DictUtil.getdictDetailByParentCode(DbHelper.DB_CIRRO_KEY_WORD);
		Map<String, String> dbKeyWordMap = listDict.stream().collect(Collectors.toMap(k -> k.getCode().toUpperCase(), Dictionary::getValue));

		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			if("TIMESTAMP(6)".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("to_char("+tableColumnsTask.getColumnName()+"),");
			}else if("DATE".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("to_char("+tableColumnsTask.getColumnName()+",'yyyy-mm-dd HH24:MI:SS'),");
			}else if("DOUBLE".equals(tableColumnsTask.getDataType())){
				stringBuffer.append("to_char("+tableColumnsTask.getColumnName()+"),");
			}else{

		 	String newColName = DbHelper.sqlKeyWordsReplace(dbKeyWordMap, tableColumnsTask.getColumnName());

			//	logger.info("old_colName=:"+tableColumnsTask.getColumnName()+"|newColName=:"+newColName);

				stringBuffer.append(newColName+",");
				//DbHelper.sqlKeyWordsReplace(DbHelper.DB_CIRRO_KEY_WORD, tableColumnsTask.getColumnName())
			}
		}
		String columns = stringBuffer.toString();
		columns=columns.substring(0,columns.length()-1);
		logger.info("columns=:"+columns);
		return columns;
	}

	public String getDsdCirroDataColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getDsdTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		List<Dictionary> listDict = DictUtil.getdictDetailByParentCode(DbHelper.DB_CIRRO_KEY_WORD);
		Map<String, String> dbKeyWordMap = listDict.stream().collect(Collectors.toMap(k -> k.getCode().toUpperCase(), Dictionary::getValue));

		boolean dsdTag = false;
		StringBuffer dsdStringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			String isDsdTag = tableColumnsTask.getAttribute1();
			logger.info(isDsdTag+"|"+tableColumnsTask.getColumnName()+"|"+(null!=isDsdTag && "DSD".equals(isDsdTag)));
			if(null!=isDsdTag && "DSD".equals(isDsdTag)){
				dsdTag = true;
				//dsdStringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
				if("TIMESTAMP(6)".equals(tableColumnsTask.getDataType())){
					dsdStringBuffer.append("to_char("+tableColumnsTask.getColumnName()+"),");
				}else if("DATE".equals(tableColumnsTask.getDataType())){
					dsdStringBuffer.append("to_char("+tableColumnsTask.getColumnName()+",'yyyy-mm-dd HH24:MI:SS'),");
				}else if("DOUBLE".equals(tableColumnsTask.getDataType())){
					dsdStringBuffer.append("to_char("+tableColumnsTask.getColumnName()+"),");
				}else{
					dsdStringBuffer.append(DbHelper.sqlKeyWordsReplace(dbKeyWordMap, tableColumnsTask.getColumnName())+",");

				}
			}

				if("TIMESTAMP(6)".equals(tableColumnsTask.getDataType())){
					stringBuffer.append("to_char("+tableColumnsTask.getColumnName()+"),");
				}else if("DATE".equals(tableColumnsTask.getDataType())){
					stringBuffer.append("to_char("+tableColumnsTask.getColumnName()+",'yyyy-mm-dd HH24:MI:SS'),");
				}else if("DOUBLE".equals(tableColumnsTask.getDataType())){
					stringBuffer.append("to_char("+tableColumnsTask.getColumnName()+"),");
				}else{
					stringBuffer.append(DbHelper.sqlKeyWordsReplace(dbKeyWordMap, tableColumnsTask.getColumnName())+",");
				}
		}
		String columns = "";
		if(dsdTag){
			columns=dsdStringBuffer.toString();
		}else{
			columns=stringBuffer.toString();
		}
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}
	public String getColumnsMs(String taskName,String tableOwner,String tableName){
		//获取所有导入表
		BaseInfoMapper bim = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
		List<ApplyCol> tableColumns = bim.getApplyColByTable(taskName,tableName,tableOwner);
		StringBuffer stringBuffer=new StringBuffer();
		for (ApplyCol applyCol : tableColumns) {
			stringBuffer.append("\""+applyCol.getCode()+"\",");
		}	
		String columns = stringBuffer.toString();
		
		if(null!=columns && columns.length()>=1){
			columns=columns.substring(0,columns.length()-1);
			
			logger.info("任务["+taskName+"]表:"+tableOwner+"."+ tableName+"::columns==:"+columns);
			
			return columns;
		}else{
			logger.error("任务["+taskName+"]表:"+tableOwner+"."+ tableName+"获取列信息为空!");
			columns=columns.substring(0,columns.length()-1);
			return null;
		}
		
		
	}
	public int deleteTablePagingByTableId(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		return tpm.deleteByTableId(tableId);
	}
	
	//获取任务下表的个数
	public int getTableTaskCount(String taskId){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int count = ttm.getTableTaskCount(taskId);
		return count;
	}
	/**根据taskId修改任务
	 * @param task
	 */
	public void updateTaskStatus(Task task) {
		//大任务状态 0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成有失败
		Integer[] playStatus = { 3, 6 }; // 任务下表是否有执行的
		int playCount = getStatusCount(task.getId(), playStatus);
		if (playCount == 0) {
			Integer[] status = { 5};
			int statusCount = getStatusCount(task.getId(), status);
			//该任务下的所有表任务个数
			int tableTaskCount = getTableTaskCount(task.getId());
			
			if (statusCount > 0 && statusCount == tableTaskCount) {// 全部表失败
				TaskManager.updateTaskStatus(task.getId(), 5);// 5：失败
			} else if(statusCount > 0 && statusCount < tableTaskCount){
				TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
			} else {// 成功
				TaskManager.updateTaskStatus(task.getId(), 4);
			}
			//zxs add 2017-2-20 解决表任务异常 库任务状态为执行中
		}else{
			
			Integer[] playTaskStatus = { 3,8 };
			int playCount1 = getStatusCount(task.getId(), playTaskStatus);
			
			if(playCount1 > 0){
				updateTableTaskStatus(task);
				TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
			}
		}

	}
	/**
	 * 检测task 线程池全部结束 将tableTask 状态执行中更新为执行失败
	 * zxs 
	 * 2017-02-21
	 * @param task
	 */
	public boolean  updateTableTaskStatus(Task task){
		String taskId = task.getId();
		boolean isSuccess = changeTableTaskStatus(taskId);
		return isSuccess;
	}
	
	public boolean changeTableTaskStatus(String taskId){
		boolean isSuccess = false;
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int count = ttm.updateStatusByTaskIdAndStatusAndStatus(taskId,5, 3,"请查看错误日志");
		if(count>=0){
			isSuccess = true;
		}
		return isSuccess;
	}
	
	/**根据taskId和状态数组查询数量
	 * @param taskId
	 * @param status
	 * @return
	 */
	public int getStatusCount(String taskId,Integer[] status){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int statusCount = ttm.getStatusCount(taskId, status);
		return statusCount;
	}
	
	public File createPathAndFile(String path,TableTask tableTask,int orderNumber) throws Exception{
		
		
		
		try{
			String maskFilePath  = path;
			String maskFileName = tableTask.getTargetTableName().trim();//文件名称
			logger.info("生成文件目录："+maskFilePath+"/"+maskFileName);
			String targetId = tableTask.getTargetId();
			SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();
			
			File dirFile=new File(maskFilePath);
			if(!dirFile.exists()){
				logger.info(maskFilePath+"不存在，直接创建！");
				dirFile.mkdirs();
			}else{
				logger.info(maskFilePath+"存在，删除重新创建！");
				dirFile.delete();
				dirFile.mkdirs();
				
				
			}
			
			dirFile=new File(maskFilePath);
			
			if(!dirFile.exists()){
				logger.error(maskFilePath+"不存在，直接创建！还不存在！");
				//dirFile.mkdirs();
				throw new Exception(maskFilePath+"不存在，直接创建！还不存在！");
			}else{
				logger.error(maskFilePath+"存在，删除重新创建！还不存在！");
				//dirFile.delete();
				//dirFile.mkdirs();
				//throw new Exception(maskFilePath+"存在，删除重新创建！还不存在！");
				
			}
			
			
			
			File file  =null;
			if(null!=suffix){
				if(maskFileName.contains(".")){
					maskFileName= maskFileName.substring(0,maskFileName.lastIndexOf(".") );
					file  = new File(maskFilePath+File.separator+tableTask.getTableName().trim()+"-_-"+orderNumber+suffix);
				}else{
					file  = new File(maskFilePath+File.separator+tableTask.getTableName().trim()+"-_-"+orderNumber+suffix);
				}
				
			}else{
				file = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber);
			}
			
			boolean isExists = file.exists();
			if(isExists){//文件存在,删除
				logger.info(file+"已存在");
				file.delete();
			}
			file.createNewFile();//创建文件
			return file;
		}catch(Exception e){
			e.printStackTrace();
			return null;
		}
	}
	
	
	public boolean createSftpPathAndFile(SourceTargetDef targetDef,String path,TableTask tableTask,int orderNumber) throws Exception{
		
		 SftpFile targetSftpFile = new SftpFile();//目标sftp
		 
		try{
			targetSftpFile.setHost(targetDef.getIpAddress());
			 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			 targetSftpFile.setPasswd(stringEncrypter.decrypt(targetDef.getDatabasePassword()));
			 targetSftpFile.setPort(targetDef.getPortNumber());
			 targetSftpFile.setUser(targetDef.getDatabaseUser());
			 targetSftpFile = SftpFileUtil.getSftpFile(targetSftpFile);//获取channel
			 
			 String sourcePath = targetDef.getFilePath();
			 String tableOwner = tableTask.getTableOwner();
			 String tableName = tableTask.getTableName();
			 
			 logger.info("创建文件夹：mkdir "+sourcePath+"/"+tableOwner);
			 logger.info("创建文件夹：mkdir "+sourcePath+"/"+tableOwner+"/"+tableName);
			 SftpFileUtil.exec(targetSftpFile.getSession(),"mkdir "+sourcePath+"/"+tableOwner);
			 SftpFileUtil.exec(targetSftpFile.getSession(),"mkdir "+sourcePath+"/"+tableOwner+"/"+tableName);
			
			return true;
		}catch(Exception e){
			e.printStackTrace();
			return false;
		}
	}
	
	/**
	 * MS脱敏方式使用--保留
	 * @param path
	 * @param tableTask
	 * @param orderNumber
	 * @return
	 * @throws Exception
	 */
	public File createPathAndFileMs(String path,TableTask tableTask,int orderNumber) throws Exception{
		String maskFilePath  = path;
		String maskFileName = tableTask.getTargetTableName();//文件名称
		logger.info("生成文件目录："+maskFilePath+"/"+maskFileName);
		String targetId = tableTask.getTargetId();
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();
		
		File dirFile=new File(maskFilePath);
		if(!dirFile.exists()){
			dirFile.mkdirs();
		}
		File file  =null;
		if(null!=suffix){
			if(maskFileName.contains(".")){
				maskFileName= maskFileName.substring(0,maskFileName.lastIndexOf(".") );
				file  = new File(maskFilePath+File.separator+tableTask.getTableName()+"-_-"+orderNumber+suffix);
			}else{
				file  = new File(maskFilePath+File.separator+tableTask.getTableName()+"-_-"+orderNumber+suffix);
			}
			
		}else{
			file = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber);
		}
		
		boolean isExists = file.exists();
		if(isExists){//文件存在,删除
			logger.info(file+"已存在");
			file.delete();
		}
		file.createNewFile();//创建文件
		return file;
	}
	
	public File createPathAndFileRW(String path,TableTask tableTask,int orderNumber) throws Exception{
		String maskFilePath  = path;
		String maskFileName = tableTask.getTargetTableName();//文件名称
		logger.info("生成文件目录："+maskFilePath+"/"+maskFileName);
		String targetId = tableTask.getTargetId();
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();
		
		File dirFile=new File(maskFilePath);
		File file  =null;
		if(null!=suffix){
			if(maskFileName.contains(".")){
				maskFileName= maskFileName.substring(0,maskFileName.lastIndexOf(".") );
				file  = new File(maskFilePath+File.separator+maskFileName+suffix);
			}else{
				file  = new File(maskFilePath+File.separator+maskFileName+suffix);
			}
			
		}else{
			file = new File(maskFilePath+File.separator+maskFileName);
		}
		boolean isDirExists = dirFile.exists();
		if(!isDirExists){
			dirFile.mkdirs();
		}
		boolean isExists = file.exists();
		if(isExists){//文件存在,删除
			logger.info(file+"已存在");
			file.delete();
		}
		file.createNewFile();//创建文件
		return file;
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
	/**
	 * 检查任务状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	public void checkTaskState(ThreadPool pool,boolean isTaskRun,Task task,boolean isTableTaskRun,TableTask tableTask){
		//TODO 检查任务状态(任务结束后修改状态)
		while (true) {
			logger.debug("检查任务状态");
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					//this.updateTableTaskStatus(task);
					//this.updateTaskStatus(task);
				
					logger.info("<" + task.getTaskName()+ ">任务完成!");
					logger.info("共计执行线程="+pool.pausableThreadPool.getCompletedTaskCount());
					if (isTaskRun) {
						this.updateTaskStatus(task);
						if(pool.IS_POOL_STOP){
							TaskManager.updateTaskStatus(task.getId(), 7);
						}
						TaskManager.taskMap.remove(task.getId());
						TaskManager.updateTaskEndDate(task.getId(), new Date());//主任务执行完，增加结束时间
					} else if(isTableTaskRun) {
						if(pool.IS_POOL_STOP){
							TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),7);
						}
						TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
					}
					//注册监听器
					try {
						CometEngine engine = CometContext.getInstance().getEngine();
						if(engine!=null){
							engine.sendToAll(ASYN_REFRESH_CHANNEL, true);	
						}
					
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					break;
				}
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		
		//授权
		
		String targetId = task.getTargetId();
		
		SourceTargetDefMapper sourceTargetDm=(SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = sourceTargetDm.selectByPrimaryKey(targetId);
		String filePath = sourceTargetDef.getFilePath();
		String BJ_BANK_CHOWN = ParamUtil.getParamValue("BJ_BANK_CHOWN");
		String chown = BJ_BANK_CHOWN+" "+filePath;
		/*try {
			logger.info("授权命令=："+chown);
			ShellUtils.execLocalCmd(chown);
		} catch (JSchException e) {
			logger.error("授权命令=："+chown+"异常："+e.getMessage());
			e.printStackTrace();
		}*/
		
			logger.info("授权命令=："+chown);
			ShellUtils.callShellStr(chown);
		
	}
	
	/**
	 * 用于库到文件 将成功写入到文件行数
	 * 根据tabletask id  保存到二元库中
	 * @param tableTask
	 * @param amount
	 */
	public void updateTableTaskTargetCount(Map<String, Long> amountOfWritedToFile){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int length = amountOfWritedToFile.size();
		if(null!=amountOfWritedToFile&&length>0){
			 for (Entry<String, Long> entry : amountOfWritedToFile.entrySet()) {
				 	TableTask tt = new TableTask();
					tt.setTableId(entry.getKey());
					tt.setTargetCount(entry.getValue());
					ttm.updateByPrimaryKeySelective(tt);
				  }
		}
	}
	
	public void writeHeaderFileRw(String path,SourceTargetDef targetDef, TableTask tableTask) {
		//查询所有列名
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<String> cols = tableColumnsTaskDm.getColsListByTableId(tableTask.getTableId());
		String dirName = path;
		String fileName="";
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef t = source.selectByPrimaryKey(tableTask.getTargetId());
		if("Y".equalsIgnoreCase(targetDef.getFileHeader())){//有头文件
			fileName = path + File.separator + tableTask.getTableName()+targetDef.getFileSuffix() +".header";
		}else if("N".equalsIgnoreCase(targetDef.getFileHeader())){//无头文件有列名
			if(tableTask.getTargetTableName().contains(".")){
				String name = tableTask.getTargetTableName().substring(0,tableTask.getTargetTableName().lastIndexOf("."));
				fileName=dirName+File.separator+tableTask.getTargetTableName();
			}else{
				fileName=dirName+File.separator+tableTask.getTargetTableName()+t.getFileSuffix();
			}
		}else{//无头文件无列名
			return;
		}
		File dirFile = new File(dirName);
		
		if(!dirFile.isDirectory() || !dirFile.exists()){
			dirFile.mkdirs();
		}
		File file = new File(fileName);
		if(file.exists()){
			file.delete();
			try {
				file.createNewFile();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}else{
			try {
				file.createNewFile();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(fileName);
			osw = new OutputStreamWriter(fos,targetDef.getFileCharset());
			bw = new BufferedWriter(osw);
			String header="";
			String fileSeparator = FileUtils.getFileSeparator(targetDef.getFileSeparator());
			for(int i =0;i<cols.size();i++){
				header +=cols.get(i)+fileSeparator;
			}
			header = header.substring(0,header.lastIndexOf(fileSeparator));
			bw.write(header);
			bw.newLine();
			bw.flush();
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(null!=fos){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				fos = null;
			}
			if(null!=osw){
				try {
					osw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				osw = null;
			}
			if(null!=bw){
				try {
					bw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				bw = null;
			}
		}
	}

	/**
	 * 生成头文件
	 * @param targetDef
	 * @param tableTask
	 * @param sourceConn
	 */
	public void writeHeaderFile(SourceTargetDef targetDef, TableTask tableTask) {
		//查询所有列名
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<String> cols = tableColumnsTaskDm.getColsListByTableId(tableTask.getTableId());
		String fileName="";
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef t = source.selectByPrimaryKey(tableTask.getTargetId());
		if("Y".equalsIgnoreCase(targetDef.getFileHeader())){//有头文件
				fileName=tableTask.getTargetTableOwner()+tableTask.getTableOwner()+
				File.separator+tableTask.getTargetTableName()+targetDef.getFileSuffix()+".header";
		}else if("N".equalsIgnoreCase(targetDef.getFileHeader())){//无头文件有列名
			if(tableTask.getTargetTableName().contains(".")){
				fileName=tableTask.getTargetTableOwner()+tableTask.getTableOwner()+
				File.separator+tableTask.getTargetTableName();
			}else{
				fileName=tableTask.getTargetTableOwner()+tableTask.getTableOwner()+
				File.separator+tableTask.getTargetTableName()+t.getFileSuffix();
			}
		}else{//无头文件无列名
			return;
		}
		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(fileName);
			osw = new OutputStreamWriter(fos,targetDef.getFileCharset());
			bw = new BufferedWriter(osw);
			String header="";
			String fileSeparator = FileUtils.getFileSeparator(targetDef.getFileSeparator());
			for(int i =0;i<cols.size();i++){
				header +=cols.get(i)+fileSeparator;
			}
			header = header.substring(0,header.lastIndexOf(fileSeparator));
			bw.write(header);
			bw.newLine();
			bw.flush();
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(null!=fos){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				fos = null;
			}
			if(null!=osw){
				try {
					osw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				osw = null;
			}
			if(null!=bw){
				try {
					bw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				bw = null;
			}
		}
	}
	//插入主历史记录
	public TaskHis insertMainHis(Task task){
		
		TaskHis taskHis = null;
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		try {
			Task task1 = tm.selectByPrimaryKey(task.getId());
			taskHis = TaskHisUtil.taskTotaskHis(task1);
			//taskHis.setSumTotal(list.size());
			TaskHisUtil.insert(taskHis);
			task1.setTaskHisId(taskHis.getId());
			tm.updateByPrimaryKey(task1);
		} catch (Exception e) {
			logger.info("<"+task.getTaskName()+"> 记录主任务操作日志失败");
		}
		
		return taskHis;
	}
	//插入表任务历史记录
	public void insertBranchHis(TaskHis taskHis,TableTask tableTask){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			TaskHis tableTaskHis = TaskHisUtil.tableTaskTotaskHis(ttm.selectByPrimaryKey(tableTask.getTableId()),taskHis);
			TaskHisUtil.insert(tableTaskHis);
			TableTask table =  ttm.selectByPrimaryKey(tableTask.getTableId());
			table.setTableHisId(tableTaskHis.getId());
			ttm.updateByPrimaryKey(table);
		} catch (Exception e) {
			logger.info("<"+taskHis.getTaskName()+"> 插入表任务操作日志失败");
		}		
	}	
	//编辑历史记录
	public void updateHis(Task task,List<TableTask> list){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			Task ts = tm.selectByPrimaryKey(task.getId());
			TaskHis th = TaskHisUtil.taskTotaskHis(ts);
			if(th!=null){
				
				th.setId(ts.getTaskHisId());
			}
			Long sumcount=0L;
			Long compcount=0L;
			for(TableTask tt : list){//更新表任务
				tt = ttm.selectByPrimaryKey(tt.getTableId());
				if(tt.getSourceCount()!=null){
					Long sourcecount = tt.getSourceCount();
					sumcount+=sourcecount;//总数
				}
				if(tt.getTargetCount()!=null){
					Long targetcount = tt.getTargetCount();
					compcount+=targetcount;//完成数
				}
				//表任务记录的更新移到每张表结束的时候更新
				TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
				sth.setId(tt.getTableHisId());
				TaskHisUtil.update(sth);
			}
			th.setSumTotal(sumcount.intValue());
			th.setCompleteTotal(compcount.intValue());
			TaskHisUtil.update(th);
			
		} catch (Exception e1) {
			logger.info("<"+task.getTaskName()+"> 更新操作日志失败");
		}
	}
	/**
	 * 创建建表语句的文件
	 * @param i
	 * @param tableTask
	 * @throws IOException
	 */
	public void createSqlFile(int i, TableTask tableTask,String path) throws IOException {
		if(i==0){
			String fileName = tableTask.getTargetTableName();
			if(fileName.contains(".")){
				fileName = fileName.substring(0,fileName.lastIndexOf("."));
			}
			String maskFilePath  = path;
			String sql = tableTask.getCreateTableSql();
			File f = new File(maskFilePath);
			String dir = f.getParent();
			if(f.exists()){
				f.delete();
			}
			//if(f.)
			File fd = new File(dir);
			if(!fd.exists()){
				fd.mkdirs();
			}
			f.createNewFile();
			OutputStream out = new FileOutputStream(f);
			Writer writer = new OutputStreamWriter(out);
			BufferedWriter bufferedWriter = new BufferedWriter(writer);
			bufferedWriter.write(sql);
			bufferedWriter.flush();
			bufferedWriter.close();
		}
		
	}
	
	
	/**
	 * zxs  2017-07-29
	 * 获得头文件的字符串
	 * @param tableTask
	 * @param separator
	 * @return
	 */
	public String getHeader(TableTask tableTask,String separator ){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<String> cols = tableColumnsTaskDm.getColsListByTableId(tableTask.getTableId());
		StringBuilder sb = new StringBuilder();
		for(int i =0;i<cols.size();i++){
			if(i>=1){
				sb.append(separator);
			}
			sb.append(cols.get(i));
		}
		return sb.toString();
	}
	public File getFile(Task task){
		String[] path = new String [2];
		//获得用户在文件目标配置的路径
		String targetId= task.getTargetId();
		
		String targetPath = getSourceOrTargetDef(targetId).getFilePath();
		path[0] = targetPath;
		
		//获得本次任务的源库名称
		String  sourceId = task.getSourceId();
		String databaseName = getSourceOrTargetDef(sourceId).getDatabaseName();
		
		//拼接targetPath + databaseName 为本次所有脱敏文件存放目录
		String parentTargetPath = targetPath+File.separator+databaseName;
		path[1] = parentTargetPath;
		File parentDir = new  File(parentTargetPath);
		return parentDir;
	}
	/**
	 * zxs  2017-07-29
	 * 删除历史文件
	 * @param task
	 */
	public String [] deleteHistoryFile(File parentDir){
		String[] path = new String [1];
		path[0] = parentDir.getAbsolutePath();
		//获得用户在文件目标配置的路径
		if (parentDir.exists()) {//判断文件是否存在  
		     if (parentDir.isFile()) {//判断是否是文件  
		    	 parentDir.delete();//删除文件   
		     } else if (parentDir.isDirectory()) {//否则如果它是一个目录  
		      File[] files = parentDir.listFiles();//声明目录下所有的文件 files[];  
		      for (int i = 0;i < files.length;i ++) {//遍历目录下所有的文件  
		    	  deleteHistoryFile(files[i]);//把每个文件用这个方法进行迭代  
		      }  
		      parentDir.delete();//删除文件夹  
		     }  
		    } else {  
		     System.out.println("所删除的文件不存在");  
		    }  
		return path;
	}
	/**
	 * 
	 * zxs  2017-07-29
	 *根据id 获得源或者目标的对象
	 * @param sourceOrTargetID
	 * @return
	 */
	public SourceTargetDef  getSourceOrTargetDef(String sourceOrTargetID){
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef  =  sourceTargetDefMapper.selectByPrimaryKey(sourceOrTargetID);
		return sourceTargetDef;
	}
	
	public void deleteHistoryFile(TableTask tableTask){
		TaskMapper taskmapper = (TaskMapper)SpringUtil.getBean("taskMapper");
		Task task = taskmapper.selectByPrimaryKey(tableTask.getTaskId());
		String isMergeFile = task.getAttribute6();
		String parentPath = "";
		if(isMergeFile == null || "N".equals(isMergeFile)){
			parentPath = tableTask.getTargetTableOwner()+tableTask.getTableOwner()+File.separator+tableTask.getTableName();
		}else{
			parentPath = tableTask.getTargetTableOwner()+tableTask.getTableOwner();
		}
		
		File file = new File(parentPath);
		if(file.exists()){
			File[] files = file.listFiles();
			if(files.length>0){
				for(File f : files){
					f.delete();
				}
			}
		}
		
	}
	
	public void handleNullTable(Task task,TableTask table,String isMergeFile){
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef t = source.selectByPrimaryKey(task.getTargetId());
		String path = table.getTargetTableOwner()+table.getTableOwner();
		if(isMergeFile == null || "N".equals(isMergeFile)){
			path += File.separator+table.getTableName();
		}
		try {
			createPathAndFileRW(path,table,0);
		} catch (Exception e) {
			e.printStackTrace();
		}
		writeHeaderFileRw(path,t,table);
		TableTask tableTask_end = new TableTask();
		tableTask_end.setTableId(table.getTableId());
		tableTask_end.setStatus(4);// 4=成功
		tableTask_end.setStartDate(new Date());
		tableTask_end.setEndDate(new Date());
		TableTaskManager.updateTableTask(tableTask_end);
	}
	
	public static void main(String [] args){
		File file = new File("C:\\usr\\guest\\test_info2");
		File[] files = file.listFiles();
		if(files.length>0){
			for(File f : files){
				f.delete();
			}
		}
	}
	
	/**
	 * 分布式脱敏，采用从数据库取单个表放入到线程池中 1、判断cpu、mem 使用状况、若>80% ,(默认、系统参数可配置)休眠5分钟，再查询
	 * ，若<=80%(默认、系统参数可配置) 执行以下步骤 2、修改表任务的ip。 3、取出该ip表任务。 4、加入线程池 5、若任务下无表任务，就跳出循环
	 */
			
	protected TableTask getTableTask(TableTaskMapper tableTaskMapper, String localIP,Double cpuUsage,Double memoryUsage,String taskId,String tableId,boolean isTaskRun,boolean startFlag) {
		// 1、判断cpu、mem 使用状况、若>80% ,(默认、系统参数可配置)休眠5分钟，再查询 ，若<=80%(默认、系统参数可配置) 执行以下步骤
		TableTask tableTask = null;
		while (true) {
			 Double currentcpuUsage = OSUtils.cpuUsage();
			 Double currentmemoryUsage = OSUtils.memoryUsage();
		   logger.info("CPU 使用率："+currentcpuUsage+"% ， 内存使用率："+currentmemoryUsage+"%");
			if (currentcpuUsage <= cpuUsage && currentmemoryUsage <= memoryUsage) {
				// 首先从队列里取表任务：
				int rowCountResult = 0;
				// 任务
				if (isTaskRun) {
					if (failTableQueue == null || failTableQueue.isEmpty()) {
						//重新执行
						if (startFlag) {
							// 获取一个表任务
							tableId=tableTaskMapper.getlimitOneTableByTaskId(taskId,null);
						} else {
						  // 执行，执行所有未禁用的表、状态不是成功的。失败的表未考虑。
							tableId=tableTaskMapper.getlimitOneTableByTaskId(taskId,TEMPIPSTATE);
						}
						
						if (tableId!=null) {
							rowCountResult = tableTaskMapper.updateIPByTableId(tableId, localIP);
						}
						if (rowCountResult == 1) {
							tableTask = tableTaskMapper.selectByPrimaryKey(tableId);
						}else {
							//说明，发生了并发获取、获取任务下IP地址为未分配、状态为预处理的表任务个数。在重新获取一次
							int preNum=tableTaskMapper.getPreStateTableNumByTaskId(taskId);
						  if(preNum>1) {
						     logger.info("获取表任务失败，从新获取，剩余 "+preNum+" 表任务未加入线程池中！ ");
							  continue;
						  }else{
							  break;
						  }
						}

					} else {
						tableTask = failTableQueue.poll();
					}
				} else {
					// 表任务 ，在本机上执行
					// 先判断表任务是否有ip，若没有ip，重新分配ip，若有ip，直接在所在机器上执行脱敏

					tableTask = tableTaskMapper.selectByPrimaryKey(tableId);
					// 未分配 IP
					if (TEMPIPSTATE.equals(tableTask.getAttribute7()) || tableTask.getAttribute7() == null) {
						// 修改ip
						rowCountResult = tableTaskMapper.updateIPByTableId(tableId, localIP);
				} else {
						// 已经分配过ip
						if (!localIP.equals(tableTask.getAttribute7())) {
							tableTask = null;
						}
					}
				}
				
				logger.info("获取表名==：IP=:"+localIP+"_"+tableTask.getTableOwner()+""+tableTask.getTableName());
				break;
			} else {
				logger.info(String.format("CPU[%f],MEM[%f] 、使用率过大，休眠5分钟再加入线程池！", currentcpuUsage, currentmemoryUsage));
				// 休眠5分钟
				try {
					Thread.sleep(300000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		}
		if(tableTask==null) {
			logger.info("任务已全部加入脱敏服务器线程池上！");
	
		}else {
			logger.info(String.format("表[%s.%s],加入脱敏服务器[%s]线程池上脱敏！",tableTask==null?null: tableTask.getTableOwner(),tableTask==null?null:tableTask.getTableName(), localIP));
		}
		return tableTask;
	}			
	
	/**
	 * 检查线程池完成状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	public void checkPoolState(ThreadPool pool){
		while (true) {
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					break;
				}
			}
			try {
				Thread.sleep(500);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}
}
