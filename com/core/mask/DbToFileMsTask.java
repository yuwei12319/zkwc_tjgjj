package com.core.mask;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.core.utils.ShellUtils;
import com.zhhr.dao.MsTableColumnsTaskMapper;
import com.zhhr.dao.MsTableTaskMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.MsTableColumnsTask;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public abstract class DbToFileMsTask  extends Thread {
	public Logger logger = Logger.getLogger(DbToDbTask.class);
	//获取一次线程解决的行数
//	public abstract int getThreadRowNum();
	
	 //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	
	//监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	
	//获取表任务
	public List<TableTask> getTableTask(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getTableTaskByTaskId(taskId);
		return list;
	}
	//获取表任务
	public List<MsTableTask> getMsTableTask(String taskId) {
		MsTableTaskMapper mttm = (MsTableTaskMapper)SpringUtil.getBean("msTableTaskMapper");
		List<MsTableTask> mlist = mttm.getMsTableTaskByTaskId(taskId);
		return mlist;
	}
	//TableTask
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
	public List<MsTableTask> getMsTableTaskByTaskAndTable(String taskId,String sourceId,String targetTableOwner,String tableOwner,String tableName) {
		MsTableTaskMapper mttm = (MsTableTaskMapper)SpringUtil.getBean("msTableTaskMapper");
		List<MsTableTask> mlist = mttm.getMsTableTaskByTaskAndTable(taskId,sourceId,targetTableOwner,tableOwner,tableName);
		return mlist;
	}
	public String getColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			stringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
		}	
		String columns = stringBuffer.toString();
		if(columns!=null&&!"".equals(columns)){
			columns=columns.substring(0,columns.length()-1);
		}
		return columns;
	}
	
	public String getMysqlColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableIdOnlyDisable(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			stringBuffer.append("`"+tableColumnsTask.getColumnName()+"`,");
		}	
		String columns = stringBuffer.toString();
		if(columns!=null&&!"".equals(columns)){
			columns=columns.substring(0,columns.length()-1);
		}
		return columns;
	}
	
	public String getMsColumns(String mstableId){
		MsTableColumnsTaskMapper msTableColumnsTaskDm=(MsTableColumnsTaskMapper) SpringUtil.getBean("msTableColumnsTaskMapper");
		List<MsTableColumnsTask> msTableColumnsTasks = msTableColumnsTaskDm.getTableColumnsTaskListByTableId(mstableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (MsTableColumnsTask msTableColumnsTask : msTableColumnsTasks) {
			stringBuffer.append("\""+msTableColumnsTask.getColumnName()+"\",");
		}	
		String columns = stringBuffer.toString();
		if(columns!=null&&!"".equals(columns)){
			columns=columns.substring(0,columns.length()-1);
		}
		return columns;
	}
	
	
	public String getMsMysqlColumns(String mstableId){
		MsTableColumnsTaskMapper msTableColumnsTaskDm=(MsTableColumnsTaskMapper) SpringUtil.getBean("msTableColumnsTaskMapper");
		List<MsTableColumnsTask> msTableColumnsTasks = msTableColumnsTaskDm.getTableColumnsTaskListByTableIdOnlyDisable(mstableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (MsTableColumnsTask msTableColumnsTask : msTableColumnsTasks) {
			stringBuffer.append("`"+msTableColumnsTask.getColumnName()+"`,");
		}	
		String columns = stringBuffer.toString();
		if(columns!=null&&!"".equals(columns)){
			columns=columns.substring(0,columns.length()-1);
		}
		return columns;
	}
	public String getColumnsDisable(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableIdOnlyDisable(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			stringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
		}	
		String columns = stringBuffer.toString();
		if(columns!=null&&!"".equals(columns)){
			columns=columns.substring(0,columns.length()-1);
		}
		return columns;
	}
	public String getMsColumnsDisable(String mstableId){
		MsTableColumnsTaskMapper tableColumnsTaskDm=(MsTableColumnsTaskMapper) SpringUtil.getBean("msTableColumnsTaskMapper");
		List<MsTableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableIdOnlyDisable(mstableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (MsTableColumnsTask tableColumnsTask : tableColumnsTasks) {
			stringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
		}	
		String columns = stringBuffer.toString();
		if(columns!=null&&!"".equals(columns)){
			columns=columns.substring(0,columns.length()-1);
		}
		return columns;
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
	/**
	 * MS模块使用
	 * @param path
	 * @param tableTask
	 * @param orderNumber
	 * @return
	 * @throws Exception
	 */
	public File createPathAndFileMss(String path,TableTask tableTask,int orderNumber) throws Exception{
		String maskFilePath  = path;
		String maskFileName = tableTask.getTableOwner()+"."+tableTask.getTableName();//文件名称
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
//				maskFileName= maskFileName.substring(0,maskFileName.lastIndexOf(".") );
				file  = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber+suffix);
			}else{
				file  = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber+suffix);
			}
			
		}else{
			file = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber);
		}
		
		boolean isExists = file.exists();
		if(isExists){//文件存在,删除
			file.delete();
			logger.info(file.getPath()+"已存在并删除!");
		}
		file.createNewFile();//创建文件
		logger.info(file.getPath()+"文件创建成功！");
		return file;
	}
	/**
	 * MS模块使用
	 * @param path
	 * @param msTableTask
	 * @param orderNumber
	 * @return
	 * @throws Exception
	 */
	public File createPathAndFileMs(String path,MsTableTask msTableTask,int orderNumber) throws Exception{
		String maskFilePath  = path;
		String maskFileName = msTableTask.getTableOwner()+"."+msTableTask.getTableName();//文件名称
		logger.info("生成文件目录："+maskFilePath+"/"+maskFileName);
		String targetId = msTableTask.getTargetId();
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();
		
		File dirFile=new File(maskFilePath);
		if(!dirFile.exists()){
			dirFile.mkdirs();
		}
		File file  =null;
		if(null!=suffix){
			if(maskFileName.contains(".")){
//				maskFileName= maskFileName.substring(0,maskFileName.lastIndexOf(".") );
				file  = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber+suffix);
			}else{
				file  = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber+suffix);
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
	/**
	 * 
	 * @param path
	 * @param TableTask
	 * @param orderNumber
	 * @return
	 * @throws Exception
	 */
	public File createPathAndFile(String path,TableTask tableTask,int orderNumber) throws Exception{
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
		
		File dirFile = new File(maskFilePath);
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
					
					//-----合并文件--start-
					
					
					//合并文件
					
					 List<TableTask> tableTaskList = TaskManager.getMsAllTableTaskByTaskId(task.getId());
						
					 String user_dir = System.getProperty("user.dir");
					
						String FILE_MERGE_SH_PATH = user_dir.replace("hdmsweb/bin", "hdmsweb/webapps/hdm/WEB-INF/classes/shell/");
						
					//	/opt/yuw/ms//mysql_ylj1HDMS/ylj-source/all2/ ylj-source.all2 /opt/yuw/ms//mysql_ylj1/ ylj-source.all2
					 
						String taskName = task.getTaskName();//mysql_ylj1
						
					 for(TableTask tableTasks :tableTaskList){
						String tablename= tableTasks.getTableName();//all2
						String tableOwner = tableTasks.getTableOwner();//ylj-source
						String targetTableOwner = tableTasks.getTargetTableOwner();// /opt/yuw/ms/
							String sh = "sh "+FILE_MERGE_SH_PATH+"/FILE_MERGE2.sh " + 
							targetTableOwner+taskName + "HDMS/" + tableOwner + "/" +tablename+"/ "+
							tableOwner+"."+tablename+" "+targetTableOwner+taskName+"/ "+tableOwner+"."+tablename;
							logger.info("文件合并 SH  命令=:"+sh+"::开始!");
							String[] str2=new String[]{sh};
							ShellUtils.exec(str2);
							//合并完成删除表目录
						//	sourcePathFile = new File(sourcePath);
							logger.info("文件合并 SH  命令=:"+sh+"::结束!");
					 }
					
					
					
					//-----合并文件--end----
					
					
					
					this.updateTaskStatus(task);
				
					logger.info("<" + task.getTaskName()+ ">任务完成!");
					logger.info("共计执行线程="+pool.pausableThreadPool.getCompletedTaskCount());
					if (isTaskRun) {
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
						engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
					} catch (Exception e) {
						//e.printStackTrace();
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
	//插入表任务历史记录
	public void insertBranchHis(TaskHis taskHis,MsTableTask msTableTask){
		MsTableTaskMapper mttm = (MsTableTaskMapper)SpringUtil.getBean("msTableTaskMapper");		
		try {
			TaskHis tableTaskHis = TaskHisUtil.msTableTaskTotaskHis(mttm.selectByPrimaryKey(msTableTask.getTableId()),taskHis);
			TaskHisUtil.insert(tableTaskHis);
			MsTableTask mstable =  mttm.selectByPrimaryKey(msTableTask.getTableId());
			mstable.setTableHisId(tableTaskHis.getId());
			mttm.updateByPrimaryKey(mstable);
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
	/**
	 * 
	 * @param msTableTask
	 * @param separator
	 * @return
	 */
	public String getHeader(MsTableTask msTableTask,String separator ){
		MsTableColumnsTaskMapper msTableColumnsTaskDm=(MsTableColumnsTaskMapper) SpringUtil.getBean("msTableColumnsTaskMapper");
		List<String> cols = msTableColumnsTaskDm.getColsListByTableId(msTableTask.getTableId());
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
		     logger.info(parentDir.getName()+"历史文件已删除!");
		} else {  
		     logger.info("没有"+parentDir.getName()+"历史文件!");  
		}  
		return path;
	}
	//文件夹中包含文件map
	private static Map<String,String> pathmap = null;
	/**
	 * 删除空文件夹
	 * @param parentDir
	 * @return
	 */
	public static boolean deleteHistoryPath(File parentDir){
//		boolean delflag = true;
		pathmap = new HashMap<String,String>();
		String[] path = new String [1];
		path[0] = parentDir.getAbsolutePath();
		//获得用户在文件目标配置的路径
		if (parentDir.exists()) {//判断文件是否存在 
			getAllFiles(parentDir,0);
			if(pathmap.size()>0){
//				logger.info(parentDir.getName()+"临时文件夹中包含未合并文件文件夹未删除!");
				return false;
			}else{
				parentDir.delete();//删除文件夹 ;
//				logger.info(parentDir.getName()+"临时文件夹中所有文件已合并文件夹已删除!");
				return true;
			}
		}else{
//			logger.info("没有"+parentDir.getName()+"临时文件夹!");
			return false;
		}		
	}
	/**
	 * 获取层级的方法  
	 * @param level
	 * @return
	 */
	public static String getLevel(int level)  
	{  
		//A mutable sequence of characters.  
		StringBuilder sb=new StringBuilder();  
		for(int l=0;l<level;l++)  
		{  
			sb.append("|--");  
		}  
		return sb.toString();  
	}  
	
	/**
	 * 获取路径下所有文件放入map
	 * @param dir
	 * @param level
	 */
	
	public static void getAllFiles(File dir,int level)  
	{   
		level++;  
		File[] files=dir.listFiles();  
		for(int i=0;i<files.length;i++)  
		{  
			if(files[i].isDirectory())  
			{  
				//这里面用了递归的算法  
				getAllFiles(files[i],level);  
			} else {  
				pathmap.put(files[i].getName(),getLevel(level));
			}     
		}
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
}
