package com.core.mask;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.utils.FileUtils;
import com.core.utils.ShellUtils;
import com.db2.mask.db2tofile.FileImportToDB2ByShellThread;
import com.zhhr.dao.MsTableColumnsTaskMapper;
import com.zhhr.dao.MsTableTaskMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public abstract class DbtoFileMsThread {

	
	private Logger logger = Logger.getLogger(DbtoFileMsThread.class);
	/**
	 * 判断是否表任务分页线程全部执行完成
	 * @return
	 */
	public boolean isTablePagingExecuted(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		int executed = tpm.getExecutedCountByTableId(tableId);
		int all = tpm.getAllByTableId(tableId);
		if(executed==all){
			return true;
		}
		else{
			return false;
		}
	}
	/**
	 * 判断是否任务分页线程全部执行完成
	 * @return
	 */
	public boolean isTaskPagingExecuted(String taskId,String sourceOwner ,String sourceTableName){
		
		   return false;
	}
	/**
	 * 判断是否表分页线程全部执行成功
	 * @return
	 */
	public boolean isSucessTablePagingExecuted(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		int executed = tpm.getCountByStatus(tableId, 2);
		int all = tpm.getAllByTableId(tableId);
		if(executed==all){
			return true;
		}
		else
		   return false;
	}
	
	/**
	 * 更新的表分页线程状态
	 * @return
	 */
	public int updateTablePagingStatus(String id,int status){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		TablePaging tp = new TablePaging();
		tp.setId(id);
		tp.setStatus(status);
		return tpm.updateByPrimaryKeySelective(tp);
	}
	
	/**
	 * 删除表分页线程记录
	 * @return
	 */
	public int deleteTablePagingByTableId(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		return tpm.deleteByTableId(tableId);
	}
	/**
	 * 删除任务分页线程记录
	 * @return
	 */
	public int deleteTablePagingByTaskId(String taskId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		return tpm.deleteByTaskId(taskId);
	}
	
	
	
	/**
	 * 线程结束（设置表状态）
	 * @param targetTable 
	 * @param targetOwner 
	 * @param targetConn 
	 * @param sourceTable 
	 * @param sourceOwner 
	 * @return
	 */
	public boolean onThreadFinished(TableTask tableTask, Task task ,Connection sourceConn,String mergePath,String mergeName){
		
		String tableId = tableTask.getTableId();
		//合并完成删除表目录
		File sourcePathFile = null;
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableId)){
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			TableTask table = new TableTask();
			table.setTableId(tableId);
			table.setEndDate(new Date());
			//分页表状态：1执行中；2成功；3失败；
			int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
			if(fail_executed>=1){//有一条失败就算失败！！！
				table.setStatus(5);
				TableTaskManager.updateTableTask(table);
				logger.info("<"+tableTask.getTableName()+">脱敏失败");
				TableTaskManager.updateTableTask(table);
			}else{
				//文件合并   FILE_MERGE
				String FILE_MERGE = task.getAttribute6();
				String user_dir = System.getProperty("user.dir");
				//String FILE_MERGE_SH_PATH = ParamUtil.getParamValue("FILE_MERGE_SH_PATH");
				String FILE_MERGE_SH_PATH = user_dir.replace("hdmsweb/bin", "hdmsweb/webapps/hdm/WEB-INF/classes/shell/");
				logger.info("文件合并   FILE_MERGE=:"+FILE_MERGE);
				logger.info("文件合并 SH  FILE_MERGE_SH_PATH=:"+FILE_MERGE_SH_PATH);
				if(null!=FILE_MERGE && "Y".equals(FILE_MERGE)){
					String isMergeFile = task.getAttribute6();
					String path = tableTask.getTargetTableOwner()+task.getTaskName();
					if(isMergeFile == null || "N".equals(isMergeFile)){
						path += File.separator+tableTask.getTableOwner()+"."+tableTask.getTableName();
					}
					File file = new File(path);
					logger.info("合并后文件路径："+file.getAbsolutePath());
					if(file.exists()){
						file.delete();
						logger.info("合并后文件删除成功");
					}
					
					SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
					String targetId = task.getTargetId();
					SourceTargetDef sourceDef = stdm.selectByPrimaryKey(targetId);
					String fileSuffix = sourceDef.getFileSuffix();
					
					logger.info("合并前文件路径"+tableTask.getTargetTableOwner() + "/" + task.getTaskName() + "/" +
							tableTask.getTableOwner() +"/"+ tableTask.getTableName() +"/"+
							tableTask.getTableOwner() +"."+ tableTask.getTableName() +"文件后缀==:"+fileSuffix);
					
					// 源文件的目录
					String sourcePath = tableTask.getTargetTableOwner()+"/"+task.getTaskName()+"HDMS"+"/"+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/";
					// 源文件的名字
					String sourceName = tableTask.getTableOwner()+"."+tableTask.getTableName();
					// 目标文件的目录
					String targetPath = mergePath;
					// 目标文件名
					String targetTmpName = mergeName;
//					String targetName = mergeName;
					String sh = "sh "+FILE_MERGE_SH_PATH+"/FILE_MERGE2.sh " + sourcePath + " " + sourceName + " " + targetPath + " " + targetTmpName; 
					
				/*	logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::开始!");
					
					String[] str2=new String[]{sh};
					
					ShellUtils.exec(str2);
					
					//合并完成删除表目录
					sourcePathFile = new File(sourcePath);
					
//					if(sourcePathFile.exists() && sourcePathFile.isDirectory()){
//						sourcePathFile.delete();
//					}
					
//					File targetTmpFile = new File(targetPath+targetTmpName);
//					File targetFile = new File(targetPath+targetName);
//					targetTmpFile.renameTo(targetFile);
					
					logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::结束!");*/
				}
				
//				if(task.getAttribute2() != null && "Y".equals(task.getAttribute2())){
//					//再入库
//					String targetId = task.getAttribute3();
//					SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
//					SourceTargetDef targetDef = stdm.selectByPrimaryKey(targetId);
//					String sourceId = task.getTargetId();
//					SourceTargetDef sourceDef = stdm.selectByPrimaryKey(sourceId);
//					String separator = sourceDef.getFileSeparator();
//					String rebuildTarget = task.getRebuildTarget();
//					int truncateData = task.getTruncatetgtdata();
//					String path = sourceDef.getFilePath() + tableTask.getTableOwner() + File.separator;
//					if(task.getAttribute6() == null || "N".equals(task.getAttribute6())){
//						path = path + tableTask.getTableName();
//					}
//					String tableOwner = tableTask.getTargetTableOwner();
//					String tableName = tableTask.getTableName();
//					
//					String sql = tableTask.getCreateTableSql().replace("$SCHEMA", task.getAttribute4());
//					logger.info(path + "/" + tableName + ".sql");
//					logger.info(sql);
//					File sqlfile = new File(path + "/" + tableName + ".sql");
//					if(sqlfile.exists()){
//						sqlfile.delete();
//					}
//					//生成SQL文件
//					if(task.getAttribute7() != null && "Y".equals(task.getAttribute7())){
//						FileUtils.saveFile(path + "/" + tableName + ".sql", sql);
//					}
//					
//					FileImportToDB2ByShellThread fidt = new FileImportToDB2ByShellThread(sourceDef,targetDef,separator,task,path,tableTask,rebuildTarget,truncateData);
//					boolean b = fidt.importDB();
//					if(!b){
//						return false;
//					}
//				}
				
			/*	boolean delflag = DbToFileMsTask.deleteHistoryPath(sourcePathFile);
				if(delflag){
					table.setStatus(4);
					logger.info("<"+tableTask.getTableName()+">--子集--脱敏成功！");
					logger.info("<"+tableTask.getTableName()+">--子集--合并成功！");
				}else{
					table.setStatus(5);
					table.setRetmessage(sourcePathFile.getName()+"临时文件夹中包含未合并文件文件夹未删除!");
					table.setExceptioninf("--子集--脱敏导出数据文件合并失败");
					logger.info("<"+tableTask.getTableName()+">--子集--脱敏成功！");
					logger.info("<"+tableTask.getTableName()+">--子集--合并失败！");
				}*/
				table.setStatus(4);
				TableTaskManager.updateTableTask(table);
			}
			
			
			logger.info("=getTableOwner==:"+tableTask.getTableOwner());
			logger.info("=getTargetTableOwner==:"+tableTask.getTargetTableOwner());
			logger.info("=getTableName==:"+tableTask.getTableName());
			
			logger.info("=getTableName=文件=:"+tableTask.getTableName()+"-_-" +"0");
			
			
		/**
		 * getTableOwner==:DB2INST1
		 * getTargetTableOwner==:D:/FILE/v20/no_cols_tat/
		 * getTableName==:YUW_TEST_FILE
		 * getTableName=文件=:YUW_TEST_FILE-_-0
		 * 
		 * 
		 *  sh cc.sh  /root/yuw/file/v20/DB2INST1/YUW_TEST_FILE   /root/yuw/file/v20/DB2INST1/ y.txt 
			sh  cc       源路径     目标路径   目标文件名  
		 * 
		 * 
		 */
			
			//更新表历史任务状态
			updateTaleHis(tableTask, task);
			
		}
		return true;
	}
	
	/**
	 * MS模块使用
	 * @param msTableTask
	 * @param task
	 * @param sourceConn
	 * @return
	 */
	public boolean onThreadFinished(MsTableTask msTableTask, Task task ,Connection sourceConn,String mergePath,String mergeName){
		
		String tableId = msTableTask.getTableId();
	
		boolean isTaskPagingExecuted =false;
		//合并完成删除表目录
		File sourcePathFile = null;
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableId)){
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			MsTableTask mstable = new MsTableTask();
			mstable.setTableId(tableId);
			mstable.setEndDate(new Date());
			//分页表状态：1执行中；2成功；3失败；
			int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
			
			logger.info(">>>>>>>>fail_executed===========:"+fail_executed);
			
			if(fail_executed>=1){//有一条失败就算失败！！！
				mstable.setStatus(5);
				MsTableTaskManager.updateTableTask(mstable);
				logger.info("<"+msTableTask.getTableName()+">--子集--脱敏失败");
			}else{
				//文件合并   FILE_MERGE
				String FILE_MERGE = task.getAttribute6();
				String user_dir = System.getProperty("user.dir");
				//String FILE_MERGE_SH_PATH = ParamUtil.getParamValue("FILE_MERGE_SH_PATH");
				String FILE_MERGE_SH_PATH = user_dir.replace("hdmsweb/bin", "hdmsweb/webapps/hdm/WEB-INF/classes/shell/");
				logger.info("文件合并   FILE_MERGE=:"+FILE_MERGE);
				logger.info("文件合并 SH  FILE_MERGE_SH_PATH=:"+FILE_MERGE_SH_PATH);
				if(null!=FILE_MERGE && "Y".equals(FILE_MERGE)){
					
					SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
					String targetId = task.getTargetId();
					SourceTargetDef sourceDef = stdm.selectByPrimaryKey(targetId);
					String fileSuffix = sourceDef.getFileSuffix();
					
					logger.info("合并前文件路径"+msTableTask.getTargetTableOwner() + "/" + task.getTaskName() + "/" +
							msTableTask.getTableOwner() +"/"+ msTableTask.getTableName() +"/"+
							msTableTask.getTableOwner() +"."+ msTableTask.getTableName() +"文件后缀==:"+fileSuffix);					
					
					// 源文件的目录
					String sourcePath = msTableTask.getTargetTableOwner()+"/"+task.getTaskName()+"HDMS"+"/"+msTableTask.getTableOwner()+"/"+msTableTask.getTableName()+"/";
					// 源文件的名字
					String sourceName = msTableTask.getTableOwner()+"."+msTableTask.getTableName();
					// 目标文件的目录
//					String targetPath = msTableTask.getTargetTableOwner()+"/"+task.getTaskName()+"/";
					String targetPath = mergePath;
					// 目标文件名
					String targetTmpName = mergeName;
//					String targetName = mergeName;
					
					
					//----------------合并文件开始-----------------------------------------
					
				//	 isTaskPagingExecuted = isTaskPagingExecuted(task.getId(),msTableTask.getTableOwner() ,msTableTask.getTableName());
					
					if(false){
						
						String sh = "sh "+FILE_MERGE_SH_PATH+"/FILE_MERGE2.sh " + sourcePath + " " + sourceName + " " + targetPath + " " + targetTmpName;  
						
						logger.info(msTableTask.getTargetTableOwner() + "/" + msTableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::开始!");
						
						String[] str2=new String[]{sh};
						
						ShellUtils.exec(str2);
						
						//合并完成删除表目录
						sourcePathFile = new File(sourcePath);
//						if(sourcePathFile.exists() && sourcePathFile.isDirectory()){
//							sourcePathFile.delete();
//						}
						//重命名
//						File targetTmpFile = new File(targetPath+targetTmpName);
//						File targetFile = new File(targetPath+targetName);
//						targetTmpFile.renameTo(targetFile);
						
						logger.info(msTableTask.getTargetTableOwner() + "/" + msTableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::结束!");
						
					}
					
					
					
					//---------------------合并文件结束------------------------------------------------------
				}
				
//				if(task.getAttribute2() != null && "Y".equals(task.getAttribute2())){
////					//再入库
//					String targetId = task.getAttribute3();
//					SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
//					SourceTargetDef targetDef = stdm.selectByPrimaryKey(targetId);
//					String sourceId = task.getTargetId();
//					SourceTargetDef sourceDef = stdm.selectByPrimaryKey(sourceId);
//					String separator = sourceDef.getFileSeparator();
//					String rebuildTarget = task.getRebuildTarget();
//					int truncateData = task.getTruncatetgtdata();
//					String path = sourceDef.getFilePath() + msTableTask.getTableOwner() + File.separator;
//					if(task.getAttribute6() == null || "N".equals(task.getAttribute6())){
//						path = path + msTableTask.getTableName();
//					}
//					String tableOwner = msTableTask.getTargetTableOwner();
//					String tableName = msTableTask.getTableName();
//					
//					String sql = msTableTask.getCreateTableSql().replace("$SCHEMA", task.getAttribute4());
//					logger.info(path + "/" + tableName + ".sql");
//					logger.info(sql);
//					File sqlfile = new File(path + "/" + tableName + ".sql");
//					if(sqlfile.exists()){
//						sqlfile.delete();
//					}
//					//生成SQL文件
//					if(task.getAttribute7() != null && "Y".equals(task.getAttribute7())){
//						FileUtils.saveFile(path + "/" + tableName + ".sql", sql);
//					}
////					//------------------再入库暂时不做--------------------------
////					FileImportToDB2ByShellThread fidt = new FileImportToDB2ByShellThread(sourceDef,targetDef,separator,task,path,msTableTask,rebuildTarget,truncateData);
////					boolean b = fidt.importDB();
//					boolean b = false;
//					if(!b){
//						return false;
//					}
//				}
				
				
			//	if(false){
					
			//		boolean delflag = DbToFileMsTask.deleteHistoryPath(sourcePathFile);
				/*	if(true){
						mstable.setStatus(4);
						logger.info("<"+msTableTask.getTableName()+">--子集--脱敏成功！");
						logger.info("<"+msTableTask.getTableName()+">--子集--合并成功！");
					}else{
						mstable.setStatus(5);
						mstable.setRetmessage(sourcePathFile.getName()+"临时文件夹中包含未合并文件文件夹未删除!");
						logger.info("<"+msTableTask.getTableName()+">--子集--脱敏失败！");
						logger.info("<"+msTableTask.getTableName()+">--子集--合并失败！");
					}*/
					mstable.setStatus(4);
					MsTableTaskManager.updateTableTask(mstable);
			//	}
				
				
				
			}
			logger.info("=getTableOwner==:"+msTableTask.getTableOwner());
			logger.info("=getTargetTableOwner==:"+msTableTask.getTargetTableOwner());
			logger.info("=getTableName==:"+msTableTask.getTableName());
			
			logger.info("=getTableName=文件=:"+msTableTask.getTableName()+"-_-" +"0");
			/**
			 * getTableOwner==:DB2INST1
			 * getTargetTableOwner==:D:/FILE/v20/no_cols_tat/
			 * getTableName==:YUW_TEST_FILE
			 * getTableName=文件=:YUW_TEST_FILE-_-0
			 * 
			 * 
			 *  sh cc.sh  /root/yuw/file/v20/DB2INST1/YUW_TEST_FILE   /root/yuw/file/v20/DB2INST1/ y.txt 
				sh  cc       源路径     目标路径   目标文件名  
			 * 
			 * 
			 */	
			//更新表历史任务状态
			updateTaleHis(msTableTask, task);
		}
		return true;
	}
	
	public boolean onThreadFinished(TableTask tableTask, Task task ,int flag){
		
		String tableId = tableTask.getTableId();
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
			TableTask table = new TableTask();
			table.setTableId(tableId);
			table.setEndDate(new Date());
				table.setStatus(flag);
				TableTaskManager.updateTableTask(table);
				logger.info("<"+tableTask.getTableName()+">脱敏成功");
		return true;
	}
	/**
	 * 更新表状态
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatus(String  tableId,String retMessage,int status){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
		table.setEndDate(new Date());
		
		table.setStatus(status);
		table.setRetmessage(retMessage.replace("\"","＂"));
		TableTaskManager.updateTableTask(table);
		
	}
	
	/**
	 * 更新表状态
	 * @param tableId
	 * @param retMessage
	 * @param old_status
	 * @param new_status
	 */
	public void updateTableTaskStatus(String  tableId,int old_status,int new_status){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
		table.setStartDate(new Date());
		table.setStatus(new_status);
		
		TableTaskManager.updateStatusTableTask(table,old_status);
		
	}
	
	
	/**将跳过脏数据的脱敏任务信息写入到文件
	 * @param tableTask 表任务
	 * @param tableTotal 目标表数量
	 * @param sourceTotal 源表数量
	 */
	public void writeDirtyInfo(Task task,TableTask tableTask, long sourceTotal, long tableTotal){
		String logFilePath = ParamUtil.getParamValue("LOG_FILE_PATH")+"dirtyData";
		FileUtils.mkDir(logFilePath);
		Date date=new Date();
    	SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMdd");
    	String format = formatter.format(date);
		String fileName=logFilePath+"/"+task.getTaskName()+"_"+format;
		try {
			FileUtils.mkFile(fileName);
		} catch (IOException e) {
			logger.error("创建跳过脏数据文件出错!");
			e.printStackTrace();
		}
		//写入文件
		BufferedWriter writer=null;
		try {
			writer=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(fileName,true)));
			writer.write("表名: "+tableTask.getTableOwner()+"."+tableTask.getTableName()+"   跳过数量 : "+(sourceTotal-tableTotal));
			writer.newLine();
			writer.flush();
		} catch (Exception e) {
			logger.error("跳过脏数据信息写入到文件错误!");
		}finally{
			if(null!=writer){
				try {
					writer.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				writer=null;
			}
		}
	}
	
	
	/**
	 * 更新表数据量
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void superupdateMssTableTaskCount(String  tableId,long sourceCount){
		
		TableTaskManager.updateTableTaskCount(tableId,sourceCount);
		
	}
	public void superupdateMsTableTaskCount(String  msTableId,long sourceCount){
		
		MsTableTaskManager.updateTableTaskCount(msTableId,sourceCount);
		TableTaskManager.updateTableTaskCount(msTableId,sourceCount);
		
	}
	
	
	/**
	 * 更新表状态不更新启动结束时间
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatusRetMessage(String  tableId,String retMessage,int status){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
	//	table.setEndDate(new Date());
		
		table.setStatus(status);
		table.setRetmessage(retMessage);
		TableTaskManager.updateTableTask(table);
		
	}
	
	public  String getStringByClob(Clob clob){
		 Reader inputStrm = null;
		 char[] c =null;
		 try {
			inputStrm = clob.getCharacterStream();
			  c=new char[(int)clob.length()];
			  inputStrm.read(c);
			  
		} catch (SQLException e) {
			logger.info(" Clob 转String异常"+e.toString());
		} catch (IOException e) {
			logger.info(" Clob 转String异常"+e.toString());
		}finally{
			try {
				inputStrm.close();
				inputStrm=null;
			} catch (IOException e) {
				logger.info(" Clob 转String异常"+e.toString());
			}
		}
		return new String(c);
		
	}
	/**
	 * 根据字符串的数组和字符集，写入文件的对象
	 * 向指定文件写数据
	 */
	public boolean writeStringListToDisk(List<String> list,String characterSet,File file){
		
		boolean isSuccess = false;

		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(file.getAbsolutePath(),true);
			osw = new OutputStreamWriter(fos,characterSet);
			bw = new BufferedWriter(osw);
			for(int i =0;i<list.size();i++){
				bw.write(list.get(i)+"\r\n");
			}
			
			bw.flush();
			isSuccess = true;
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

		
		return isSuccess;
	}
	/**
	 * InputStream 转String
	 * @param uLogger
	 * @param is
	 * @return
	 */
	public  String getStringByIs(InputStream is){
		String line ="";
		
		 BufferedReader reader1 = new BufferedReader(new InputStreamReader(is));
	  	 StringBuffer sbs = new StringBuffer("");
	  	 
	  	 try {
			while((line=reader1.readLine())!=null){
				sbs.append(line);
			 }
		} catch (IOException e) {
			return "";
		}
		return "".equals(sbs.toString())?" ":sbs.toString();
		
	}
	/**
	 * 
	 * @param fileSeparator
	 * @param tableTask
	 * @param databasecharacter
	 * @param file
	 */
	public  void writeHeaderColumnNameToFile(String fileSeparator,TableTask tableTask,String databasecharacter,File file){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<String> cols = tableColumnsTaskDm.getColsListByTableId(tableTask.getTableId());
		String header="";
		for(int i =0;i<cols.size();i++){
			header +=cols.get(i)+fileSeparator;
		}
		header = header.substring(0,header.lastIndexOf(fileSeparator));
		List<String> writeToDiskList = new ArrayList<String>();
		writeToDiskList.add(header);
		writeStringListToDisk(writeToDiskList,databasecharacter,file);
		writeToDiskList.clear();
		writeToDiskList = null;
	}
	/**
	 * 
	 * @param fileSeparator
	 * @param msTableTask
	 * @param databasecharacter
	 * @param file
	 */
	public  void writeHeaderColumnNameToFile(String fileSeparator,MsTableTask msTableTask,String databasecharacter,File file){
		MsTableColumnsTaskMapper msTableColumnsTaskDm=(MsTableColumnsTaskMapper) SpringUtil.getBean("msTableColumnsTaskMapper");
		List<String> cols = msTableColumnsTaskDm.getColsListByTableId(msTableTask.getTableId());
		String header="";
		for(int i =0;i<cols.size();i++){
			header +=cols.get(i)+fileSeparator;
		}
		header = header.substring(0,header.lastIndexOf(fileSeparator));
		List<String> writeToDiskList = new ArrayList<String>();
		writeToDiskList.add(header);
		writeStringListToDisk(writeToDiskList,databasecharacter,file);
		writeToDiskList.clear();
		writeToDiskList = null;
	}
	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(TableTask tableTask, Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
		TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(MsTableTask msTableTask, Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		MsTableTaskMapper mttm = (MsTableTaskMapper)SpringUtil.getBean("msTableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		MsTableTask tt = mttm.selectByPrimaryKey(msTableTask.getTableId());
		TaskHis sth = TaskHisUtil.msTableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
}
