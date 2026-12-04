package com.core.mask;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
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
import java.util.List;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.core.utils.FileUtils;
import com.core.utils.ShellUtils;
import com.core.utils.StringUtils;
import com.db2.mask.db2tofile.FileImportToDB2ByShellThread;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.service.ScanService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public abstract class DbtoFileThread {

	
	private Logger logger = Logger.getLogger(DbtoFileThread.class);
	
	
	@Resource
	private ScanService scanService;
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
	public boolean isTaskPagingExecuted(String taskId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		int executed = tpm.getExecutedCountByTaskId(taskId);
		int all = tpm.getAllByTaskId(taskId);
		if(executed==all){
			return true;
		}
		else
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
	public boolean onThreadFinished(TableTask tableTask, Task task ,Connection sourceConn){
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		String tableId = tableTask.getTableId();
		
		String bussineType = tableTask.getBussineType();
		String maskWay = tableTask.getMaskWay();
		SourceTargetDef SourceDef = stdm.selectByPrimaryKey(task.getSourceId());
		
		String dataBase = SourceDef.getDataBase();
		
		boolean autoCheck = false;//是否开启自动复核。
		long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
		autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
		
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableId)){
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			TableTask table = new TableTask();
			table.setTableId(tableId);
			table.setEndDate(new Date());
			//分页表状态：1执行中；2成功；3失败；
			int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
			logger.info(tableTask.getTableName()+"的status =:"+tableTask.getStatus());
			
			
			TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
			
			TableTask tableTask1 = ttm.selectByPrimaryKey(tableId);
			logger.info(tableTask.getTableName()+"|Status()=:"+tableTask1.getStatus()+"|MaskWay()=:"+tableTask.getMaskWay()+"|SourceCount()=:"+tableTask1.getSourceCount()+"|TargetCount()=:"+tableTask1.getTargetCount()
			+"|oracel_status=:"+("ORACLE".equalsIgnoreCase(dataBase) && "6".equals(tableTask.getMaskWay())
					&&		(tableTask1.getSourceCount()>tableTask1.getTargetCount()))	+"S>T"+(tableTask1.getSourceCount()>tableTask1.getTargetCount())	
			);
			
			if("ORACLE".equalsIgnoreCase(dataBase) && "6".equals(tableTask.getMaskWay())
			&&		(tableTask1.getSourceCount() > tableTask1.getTargetCount())
			){
				table.setStatus(5);
				TableTaskManager.updateTableTask(table);
				logger.info("<"+tableTask.getTableName()+">脱敏失败");
			}else{
				if(fail_executed>=1 || tableTask1.getStatus()==5){//有一条失败就算失败！！！
					table.setStatus(5);
					TableTaskManager.updateTableTask(table);
					logger.info("<"+tableTask.getTableName()+">脱敏失败");
				}else{
					//文件合并   FILE_MERGE
					String FILE_MERGE = task.getAttribute6();
					String user_dir = System.getProperty("user.dir");
					logger.info("user_dir==:"+user_dir);
					
					int hdmswebLength = user_dir.indexOf("hdmsweb");
					
					user_dir = user_dir.substring(0,hdmswebLength+7);
					
					//String FILE_MERGE_SH_PATH = ParamUtil.getParamValue("FILE_MERGE_SH_PATH");
					String FILE_MERGE_SH_PATH = user_dir.replace("hdmsweb", "hdmsweb/webapps/hdm/WEB-INF/classes/shell/");
					FILE_MERGE_SH_PATH = FILE_MERGE_SH_PATH.replace("/bin", "");
					logger.info("文件合并   FILE_MERGE=:"+FILE_MERGE);
					
					
				//	if(("MOVE".equals(bussineType) || "ZMOVE".equals(bussineType)) && "ORACLE".equals(dataBase))
				//	String dataBase = task.getDataBase();
					
					if(  (null!=FILE_MERGE && "Y".equals(FILE_MERGE))
					){
						
						
						//if( (("MOVE".equals(bussineType) || "ZMOVE".equals(bussineType)) && "6".equals(maskWay) && "ORACLE".equals(dataBase))){//oracle的迁移
						if( false){//oracle的迁移
						logger.info("oracle客户端迁移"+tableTask.getTargetTableOwner()+tableTask.getTableOwner()+"."+tableTask.getTableName());
						}else {
							 logger.info("文件合并 SH  FILE_MERGE_SH_PATH=:"+FILE_MERGE_SH_PATH);
								String isMergeFile = task.getAttribute6();
								String path = tableTask.getTargetTableOwner()+tableTask.getTableOwner();
								if(isMergeFile == null || "N".equals(isMergeFile)){
									path += File.separator+tableTask.getTableName();
								}
								File file = new File(path + File.separator + tableTask.getTableName());
								logger.info("合并后文件路径："+file.getAbsolutePath());
								if(file.exists()){
									file.delete();
									logger.info("合并后文件删除成功");
								}
								
								
								String targetId = task.getTargetId();
								SourceTargetDef sourceDef = stdm.selectByPrimaryKey(targetId);
								String fileSuffix = sourceDef.getFileSuffix();
								
								logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件后缀==:"+fileSuffix);
								
							    // 源文件的目录
								String sourcePath = tableTask.getTargetTableOwner()+"/"+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/";
								// 源文件的名字
								String sourceName = tableTask.getTableName();
								// 目标文件的目录
								String targetPath = tableTask.getTargetTableOwner()+"/"+tableTask.getTableOwner()+"/";
								// 目标文件名
								String targetTmpName = tableTask.getTableName()+"_COPY_"+fileSuffix;
								String targetName = tableTask.getTableName()+fileSuffix;
								String sh = "sh "+FILE_MERGE_SH_PATH+"/FILE_MERGE2.sh " + sourcePath + " " + sourceName + " " + targetPath + " " + targetTmpName; 
								
								logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::开始!");
								
								String[] str2=new String[]{sh};
								
								ShellUtils.exec(str2);
								
								//合并完成删除表目录
								File sourcePathFile = new File(sourcePath);
								if(sourcePathFile.exists() && sourcePathFile.isDirectory()){
									
									//if(!sourceDef.getDataBase().equals("AS400")){
										sourcePathFile.delete();	
									//}
									
								}
								
								File targetTmpFile = new File(targetPath+targetTmpName);
								File targetFile = new File(targetPath+targetName);
								targetTmpFile.renameTo(targetFile);
								
								logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::结束!");
						}
					}
					
					if(task.getAttribute2() != null && "Y".equals(task.getAttribute2())){
						//再入库
						String targetId = task.getAttribute3();
						
						SourceTargetDef targetDef = stdm.selectByPrimaryKey(targetId);
						String sourceId = task.getTargetId();
						SourceTargetDef sourceDef = stdm.selectByPrimaryKey(sourceId);
						String separator = sourceDef.getFileSeparator();
						String rebuildTarget = task.getRebuildTarget();
						int truncateData = task.getTruncatetgtdata();
						String path = sourceDef.getFilePath() + tableTask.getTableOwner() + File.separator;
						if(task.getAttribute6() == null || "N".equals(task.getAttribute6())){
							path = path + tableTask.getTableName();
						}
						String tableOwner = tableTask.getTargetTableOwner();
						String tableName = tableTask.getTableName();
						
						String sql = tableTask.getCreateTableSql().replace("$SCHEMA", task.getAttribute4());
						logger.info(path + "/" + tableName + ".sql");
						logger.info(sql);
						File sqlfile = new File(path + "/" + tableName + ".sql");
						if(sqlfile.exists()){
							sqlfile.delete();
						}
						//生成SQL文件
						if(task.getAttribute7() != null && "Y".equals(task.getAttribute7())){
							FileUtils.saveFile(path + "/" + tableName + ".sql", sql);
						}
						
						FileImportToDB2ByShellThread fidt = new FileImportToDB2ByShellThread(sourceDef,targetDef,separator,task,path,tableTask,rebuildTarget,truncateData);
						boolean b = fidt.importDB();
						if(!b){
							return false;
						}
					}
					
					table.setStatus(4);
					table.setEndDate(new Date());
					TableTaskManager.updateTableTask(table);
					
					logger.info("<"+tableTask.getTableName()+">脱敏成功");
					}
			}
			
			
			if(autoCheck){//自动复核
				TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
				TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(tableTask.getTableId());
				long notMaskingTotal = _tableTask.getExecuteCount();//未脱敏的数据量
				if(notMaskingTotal >= noMaskingCount){
					table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
					table.setStatus(5);//失败
					TableTaskManager.updateTableTask(table);
				}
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
	public boolean onThreadFinished2(TableTask tableTask, Task task ,Connection sourceConn){
		
		String tableId = tableTask.getTableId();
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
			}else{
				if(task.getAttribute2() != null && "Y".equals(task.getAttribute2())){
					//再入库
					String targetId = task.getAttribute3();
					SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
					SourceTargetDef targetDef = stdm.selectByPrimaryKey(targetId);
					String sourceId = task.getTargetId();
					SourceTargetDef sourceDef = stdm.selectByPrimaryKey(sourceId);
					String separator = sourceDef.getFileSeparator();
					String rebuildTarget = task.getRebuildTarget();
					int truncateData = task.getTruncatetgtdata();
					String path = sourceDef.getFilePath() + tableTask.getTableOwner() + File.separator;
					if(task.getAttribute6() == null || "N".equals(task.getAttribute6())){
						path = path + tableTask.getTableName();
					}
					String tableOwner = tableTask.getTargetTableOwner();
					String tableName = tableTask.getTableName();
					
					String sql = tableTask.getCreateTableSql().replace("$SCHEMA", task.getAttribute4());
					logger.info(path + "/" + tableName + ".sql");
					logger.info(sql);
					File sqlfile = new File(path + "/" + tableName + ".sql");
					if(sqlfile.exists()){
						sqlfile.delete();
					}
					//生成SQL文件
					if(task.getAttribute7() != null && "Y".equals(task.getAttribute7())){
						FileUtils.saveFile(path + "/" + tableName + ".sql", sql);
					}
					
					FileImportToDB2ByShellThread fidt = new FileImportToDB2ByShellThread(sourceDef,targetDef,separator,task,path,tableTask,rebuildTarget,truncateData);
					boolean b = fidt.importDB();
					if(!b){
						return false;
					}
				}
				
				table.setStatus(4);
				table.setEndDate(new Date());
				TableTaskManager.updateTableTask(table);
				
				logger.info("<"+tableTask.getTableName()+">脱敏成功");
				}
			//更新表历史任务状态
			updateTaleHis(tableTask, task);
			
		}
		return true;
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
	public boolean onSftpFileThreadFinished(SourceTargetDef targetDef1,TableTask tableTask, Task task ,Connection sourceConn){
		
		String tableId = tableTask.getTableId();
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
			}else{
				 
				//文件合并   FILE_MERGE
				String FILE_MERGE = task.getAttribute6();
				logger.info("文件合并   FILE_MERGE=:"+FILE_MERGE);
				if(null!=FILE_MERGE && "Y".equals(FILE_MERGE)){
					
					SftpFile targetSftpFile = SftpFileUtil.setSftpFile(targetDef1);
					Session session = null;
					
					 try {
						targetSftpFile = SftpFileUtil.getSftpFile(targetSftpFile);
						session = targetSftpFile.getSession();
					} catch (JSchException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
						logger.error("获取sftp连接异常："+e.getMessage());
						table.setStatus(5);
						table.setRetmessage(StringUtils.getRetMessage("获取sftp连接异常："+e.getMessage(),300));
						TableTaskManager.updateTableTask(table);
						logger.info("<"+tableTask.getTableName()+">脱敏失败");
						return false;
					}
					
					 //mergeSb.append("cat /root/"+fileUrl+"*.enc >> aaa.del").append(strLineSp);
					 
					String sourceFile= targetDef1.getFilePath()+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/*.enc";
					 
					String targetFile= targetDef1.getFilePath()+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/"+tableTask.getTableName()+".zhhr";
					 
					String command = "cat "+sourceFile+" >> "+targetFile;
					logger.info("合并命令=："+command);
					//合并命令=：cat /root/yuw/file/yuw_sftp/TEST/cust/*.enc >> /root/yuw/file/yuw_sftp/TEST/cust/cust
					 SftpFileUtil.exec(session,command);//合并切割文件
					 
					 command = "mv "+targetFile +" "+targetDef1.getFilePath()+tableTask.getTableOwner()+"/";
					 logger.info("移动文件命令=："+command);
					 SftpFileUtil.exec(session,command);//移动文件
					 
					 command = "rm -rf "+targetFile +" "+targetDef1.getFilePath()+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/";
					 logger.info("删除文件夹目录命令=："+command);
					 SftpFileUtil.exec(session,command);//删除文件夹目录
					 command = "mv  "+targetDef1.getFilePath()+tableTask.getTableOwner()+"/"+tableTask.getTableName()+".zhhr";
					 command = command +  " "+targetDef1.getFilePath()+tableTask.getTableOwner()+"/"+tableTask.getTableName()+targetDef1.getFileSuffix();
					 logger.info("删除文件夹目录命令=："+command);
					 SftpFileUtil.exec(session,command);//文件重命名
					
					/*String isMergeFile = task.getAttribute6();
					String path = tableTask.getTargetTableOwner()+tableTask.getTableOwner();
					if(isMergeFile == null || "N".equals(isMergeFile)){
						path += File.separator+tableTask.getTableName();
					}
					File file = new File(path + File.separator + tableTask.getTableName());
					logger.info("合并后文件路径："+file.getAbsolutePath());
					if(file.exists()){
						file.delete();
						logger.info("合并后文件删除成功");
					}
					
					String fileSuffix = targetDef1.getFileSuffix();
					
					logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件后缀==:"+fileSuffix);
					
				    // 源文件的目录
					String sourcePath = tableTask.getTargetTableOwner()+"/"+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/";
					// 源文件的名字
					String sourceName = tableTask.getTableName();
					// 目标文件的目录
					String targetPath = tableTask.getTargetTableOwner()+"/"+tableTask.getTableOwner()+"/";
					// 目标文件名
					String targetTmpName = tableTask.getTableName()+"_COPY_"+fileSuffix;
					String targetName = tableTask.getTableName()+fileSuffix;
					String sh = "sh "+FILE_MERGE_SH_PATH+"/FILE_MERGE2.sh " + sourcePath + " " + sourceName + " " + targetPath + " " + targetTmpName; 
					
					logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::开始!");
					
					String[] str2=new String[]{sh};
					
					ShellUtils.exec(str2);
					
					//合并完成删除表目录
					File sourcePathFile = new File(sourcePath);
					if(sourcePathFile.exists() && sourcePathFile.isDirectory()){
						sourcePathFile.delete();
					}
					
					File targetTmpFile = new File(targetPath+targetTmpName);
					File targetFile = new File(targetPath+targetName);
					targetTmpFile.renameTo(targetFile);*/
					
					logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令::结束!");
				}
				
				
				//--------------------------------库到文件--再入库---START------------------------------------------
				
				if(task.getAttribute2() != null && "Y".equals(task.getAttribute2())){
					//再入库
					String targetId = task.getAttribute3();
					SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
					SourceTargetDef targetDef = stdm.selectByPrimaryKey(targetId);
					String sourceId = task.getTargetId();
					SourceTargetDef sourceDef = stdm.selectByPrimaryKey(sourceId);
					String separator = sourceDef.getFileSeparator();
					String rebuildTarget = task.getRebuildTarget();
					int truncateData = task.getTruncatetgtdata();
					String path = sourceDef.getFilePath() + tableTask.getTableOwner() + File.separator;
					if(task.getAttribute6() == null || "N".equals(task.getAttribute6())){
						path = path + tableTask.getTableName();
					}
					String tableOwner = tableTask.getTargetTableOwner();
					String tableName = tableTask.getTableName();
					
					String sql = tableTask.getCreateTableSql().replace("$SCHEMA", task.getAttribute4());
					logger.info(path + "/" + tableName + ".sql");
					logger.info(sql);
					File sqlfile = new File(path + "/" + tableName + ".sql");
					if(sqlfile.exists()){
						sqlfile.delete();
					}
					//生成SQL文件
					if(task.getAttribute7() != null && "Y".equals(task.getAttribute7())){
						FileUtils.saveFile(path + "/" + tableName + ".sql", sql);
					}
					
					FileImportToDB2ByShellThread fidt = new FileImportToDB2ByShellThread(sourceDef,targetDef,separator,task,path,tableTask,rebuildTarget,truncateData);
					boolean b = fidt.importDB();
					if(!b){
						return false;
					}
				}
				
				//--------------------------------库到文件--再入库---END------------------------------------------
				table.setStatus(4);
				table.setEndDate(new Date());
				TableTaskManager.updateTableTask(table);
				
				logger.info("<"+tableTask.getTableName()+">脱敏成功");
				}
			
			
			logger.info("=getTableOwner==:"+tableTask.getTableOwner());
			logger.info("=getTargetTableOwner==:"+tableTask.getTargetTableOwner());
			logger.info("=getTableName==:"+tableTask.getTableName());
			
			logger.info("=getTableName=文件=:"+tableTask.getTableName()+"-_-" +"0");
			
			
			//更新表历史任务状态
			updateTaleHis(tableTask, task);
			
		}
		return true;
	}
	
	/**
	 * 线程结束（设置表状态）--MS脱敏方法使用(保留)
	 * @param targetTable 
	 * @param targetOwner 
	 * @param targetConn 
	 * @param sourceTable 
	 * @param sourceOwner 
	 * @return
	 */
	public boolean onThreadFinishedMs(TableTask tableTask, Task task ,Connection sourceConn){
		
		String tableId = tableTask.getTableId();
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
					String path = tableTask.getTargetTableOwner()+task.getTaskName()+"_"+File.separator+tableTask.getTableOwner()+File.separator+tableTask.getTableName();
					String patha = tableTask.getTargetTableOwner()+task.getTaskName();
//							+File.separator+tableTask.getTableOwner()+File.separator+tableTask.getTableName();
					if(isMergeFile == null || "N".equals(isMergeFile)){
						path += File.separator+tableTask.getTableName();
					}
					File file = new File(patha);
					logger.info("合并后文件路径："+file.getAbsolutePath());
					if(file.exists()){
						file.delete();
						logger.info("合并后文件删除成功");
					}
					
					SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
					String targetId = task.getTargetId();
					SourceTargetDef sourceDef = stdm.selectByPrimaryKey(targetId);
					String fileSuffix = sourceDef.getFileSuffix();
					
					logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件后缀==:"+fileSuffix);
					
				    // 源文件的目录
//					String sourcePath = tableTask.getTargetTableOwner()+"/"+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/";
					String sourcePath = path+"/";
					// 源文件的名字
					String sourceName = tableTask.getTableName();
					// 目标文件的目录
//					String targetPath = tableTask.getTargetTableOwner()+"/"+tableTask.getTableOwner()+"/";
					String targetPath = patha+"/";
					// 目标文件名
					String targetTmpName = tableTask.getTableOwner()+"."+tableTask.getTableName();
//					String targetName = tableTask.getTableName()+fileSuffix;
					String sh = "sh "+FILE_MERGE_SH_PATH+"/FILE_MERGE2.sh " + sourcePath + " " + sourceName + " " + targetPath + " " + targetTmpName; 
					
					logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::开始!");
					
					String[] str2=new String[]{sh};
					
					ShellUtils.exec(str2); 
					
					//合并完成删除表目录
					File sourcePathFile = new File(sourcePath);
					if(sourcePathFile.exists() && sourcePathFile.isDirectory()){
						sourcePathFile.delete();
					}
					
//					File targetTmpFile = new File(targetPath+targetTmpName);
//					File targetFile = new File(targetPath+targetName);
//					targetTmpFile.renameTo(targetFile);
					
					logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::结束!");
				}
				
				if(task.getAttribute2() != null && "Y".equals(task.getAttribute2())){
					//再入库
					String targetId = task.getAttribute3();
					SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
					SourceTargetDef targetDef = stdm.selectByPrimaryKey(targetId);
					String sourceId = task.getTargetId();
					SourceTargetDef sourceDef = stdm.selectByPrimaryKey(sourceId);
					String separator = sourceDef.getFileSeparator();
					String rebuildTarget = task.getRebuildTarget();
					int truncateData = task.getTruncatetgtdata();
					String path = sourceDef.getFilePath() + tableTask.getTableOwner() + File.separator;
					if(task.getAttribute6() == null || "N".equals(task.getAttribute6())){
						path = path + tableTask.getTableName();
					}
					String tableOwner = tableTask.getTargetTableOwner();
					String tableName = tableTask.getTableName();
					
					String sql = tableTask.getCreateTableSql().replace("$SCHEMA", task.getAttribute4());
					logger.info(path + "/" + tableName + ".sql");
					logger.info(sql);
					File sqlfile = new File(path + "/" + tableName + ".sql");
					if(sqlfile.exists()){
						sqlfile.delete();
					}
					//生成SQL文件
					if(task.getAttribute7() != null && "Y".equals(task.getAttribute7())){
						FileUtils.saveFile(path + "/" + tableName + ".sql", sql);
					}
					
					FileImportToDB2ByShellThread fidt = new FileImportToDB2ByShellThread(sourceDef,targetDef,separator,task,path,tableTask,rebuildTarget,truncateData);
					boolean b = fidt.importDB();
					if(!b){
						return false;
					}
				}
				
				table.setStatus(4);
				TableTaskManager.updateTableTask(table);
				
				logger.info("<"+tableTask.getTableName()+">脱敏成功");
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
	public void superupdateTableTaskCount(String  tableId,long sourceCount){
		
		TableTaskManager.updateTableTaskCount(tableId,sourceCount);
		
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
		
		logger.info("写入文件的字符集characterSet=："+characterSet);
		boolean isSuccess = false;

		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(file.getAbsolutePath(),true);
			osw = new OutputStreamWriter(fos,characterSet);
			bw = new BufferedWriter(osw);
			for(int i =0;i<list.size();i++){
			//\r是回车 \n是换行
			//	bw.write(list.get(i)+"\r\n");
			//	bw.write(list.get(i)+"\r");
				bw.write(list.get(i)+"\n");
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
	 * 根据字符串的数组和字符集，写入文件的对象
	 * 向指定文件写数据
	 */
	public boolean writeStringListToSftpDisk(TableTask tableTask,SftpFile targetSftpFile,List<String> list,String characterSet,File file,
			SourceTargetDef targetDef,String fileName){
		
		logger.info("写入文件的字符集characterSet=："+characterSet);
		boolean isSuccess = false;

		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			/*targetSftpFile.setHost(targetDef.getIpAddress());
			 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			 targetSftpFile.setPasswd(stringEncrypter.decrypt(targetDef.getDatabasePassword()));
			 targetSftpFile.setPort(targetDef.getPortNumber());
			 targetSftpFile.setUser(targetDef.getDatabaseUser());
			 targetSftpFile = SftpFileUtil.getSftpFile(targetSftpFile);//获取channel
*/			 
			 targetSftpFile = SftpFileUtil.setSftpFile(targetDef);
			 
			 targetSftpFile = SftpFileUtil.getSftpFile(targetSftpFile);
			 
			StringBuffer strNew = new StringBuffer();
			for(int i =0;i<list.size();i++){
				strNew.append(list.get(i)+"\r\n");
			}
			
			InputStream inputStream = null;
			try{
				inputStream = new ByteArrayInputStream(strNew.toString().getBytes(targetDef.getFileCharset()));
				
//				logger.info("strNew==:"+strNew);
				logger.info("filePathSuffix==:"+targetDef.getFilePath()+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/"+fileName+".enc");
				strNew.setLength(0);

				logger.info("targetSftpFile=:"+targetSftpFile);
				logger.info("targetSftpFile.getChannel()=:"+targetSftpFile.getChannel());
				logger.info("inputStream=:"+inputStream);
				targetSftpFile.getChannel().put(inputStream,targetDef.getFilePath()+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/"+fileName+".enc",2);
				
				
				//targetSftpFile.getChannel().put(inputStream,targetDef.getFilePath()+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/"+fileName,2);
				
			}catch(Exception e){
				e.printStackTrace();
			}finally{
				inputStream.close();
			}
			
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
	 * 更新表状态不更新启动结束时间
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskRetMessage(String  tableId,String retMessage){
		
		TableTask table = new TableTask();
		table.setTableId(tableId);
	//	table.setEndDate(new Date());
		table.setRetmessage(retMessage);
		TableTaskManager.updateTableTask(table);
		
	}
	
	//2.1logger.info("开始导入excel到手工配置！");
public void autoImpExcel(Users user,String  dsdCode,String excePath,String sysCode){
	
	File file = new File(excePath);
	InputStream ins = null;
	try {
		ins = new FileInputStream(file);
	} catch (FileNotFoundException e) {
		// TODO Auto-generated catch block
		e.printStackTrace();
	}
	MultipartFile uploadfile =null;
	try {
		uploadfile = new MockMultipartFile(file.getName(),ins);
	} catch (IOException e) {
		// TODO Auto-generated catch block
		e.printStackTrace();
	}
	
	scanService.importExceldsd(user, uploadfile);
	
	//POS_202201171606  配置名称
		
	}
	//2.2后台自动创建文件目标，自动新建目标路径
public void autoMkdirTargetPath(String  tableId,String retMessage){
	TableTask table = new TableTask();
	table.setTableId(tableId);
	table.setRetmessage(retMessage);
	TableTaskManager.updateTableTask(table);
	
}
	
	//2.3创建脱敏任务
public void autoCreateTask(String  tableId,String retMessage){
	TableTask table = new TableTask();
	table.setTableId(tableId);
	table.setRetmessage(retMessage);
	TableTaskManager.updateTableTask(table);
	
}	
	//2.4任务预处理
public void autoPreTask(String  tableId,String retMessage){
	TableTask table = new TableTask();
	table.setTableId(tableId);
	table.setRetmessage(retMessage);
	TableTaskManager.updateTableTask(table);
	
}	
	//2.5执行任务
public void autoExecuteTask(String  tableId,String retMessage){
	TableTask table = new TableTask();
	table.setTableId(tableId);
	table.setRetmessage(retMessage);
	TableTaskManager.updateTableTask(table);
	
}

	public boolean onOcenbaseOracleThreadFinished(TableTask tableTask, Task task ,Connection sourceConn){
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		String tableId = tableTask.getTableId();

		String bussineType = tableTask.getBussineType();
		String maskWay = tableTask.getMaskWay();
		SourceTargetDef SourceDef = stdm.selectByPrimaryKey(task.getSourceId());

		String dataBase = SourceDef.getDataBase();

		boolean autoCheck = false;//是否开启自动复核。
		long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
		autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;

		// 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableId)){
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");

			TableTask table = new TableTask();
			table.setTableId(tableId);
			table.setEndDate(new Date());
			//分页表状态：1执行中；2成功；3失败；
			int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
			logger.info(tableTask.getTableName()+"的status =:"+tableTask.getStatus());


			TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");

			TableTask tableTask1 = ttm.selectByPrimaryKey(tableId);
			logger.info(tableTask.getTableName()+"|Status()=:"+tableTask1.getStatus()+"|MaskWay()=:"+tableTask.getMaskWay()+"|SourceCount()=:"+tableTask1.getSourceCount()+"|TargetCount()=:"+tableTask1.getTargetCount()
					+"|oracel_status=:"+("ORACLE".equalsIgnoreCase(dataBase) && "6".equals(tableTask.getMaskWay())
					&&		(tableTask1.getSourceCount()>tableTask1.getTargetCount()))	+"S>T"+(tableTask1.getSourceCount()>tableTask1.getTargetCount())
			);

			if("ORACLE".equalsIgnoreCase(dataBase) && "6".equals(tableTask.getMaskWay())
					&&		(tableTask1.getSourceCount() > tableTask1.getTargetCount())
			){
				table.setStatus(5);
				TableTaskManager.updateTableTask(table);
				logger.info("<"+tableTask.getTableName()+">脱敏失败");
			}else{
				if(fail_executed>=1 || tableTask1.getStatus()==5){//有一条失败就算失败！！！
					table.setStatus(5);
					TableTaskManager.updateTableTask(table);
					logger.info("<"+tableTask.getTableName()+">脱敏失败");
				}else{
					//文件合并   FILE_MERGE
					String FILE_MERGE = task.getAttribute6();
					String user_dir = System.getProperty("user.dir");
					logger.info("user_dir==:"+user_dir);

					int hdmswebLength = user_dir.indexOf("hdmsweb");

					user_dir = user_dir.substring(0,hdmswebLength+7);

					//String FILE_MERGE_SH_PATH = ParamUtil.getParamValue("FILE_MERGE_SH_PATH");
					String FILE_MERGE_SH_PATH = user_dir.replace("hdmsweb", "hdmsweb/webapps/hdm/WEB-INF/classes/shell/");
					FILE_MERGE_SH_PATH = FILE_MERGE_SH_PATH.replace("/bin", "");
					logger.info("文件合并   FILE_MERGE=:"+FILE_MERGE);


					//	if(("MOVE".equals(bussineType) || "ZMOVE".equals(bussineType)) && "ORACLE".equals(dataBase))
					//	String dataBase = task.getDataBase();


					if(task.getAttribute2() != null && "Y".equals(task.getAttribute2())){
						//再入库
						String targetId = task.getAttribute3();

						SourceTargetDef targetDef = stdm.selectByPrimaryKey(targetId);
						String sourceId = task.getTargetId();
						SourceTargetDef sourceDef = stdm.selectByPrimaryKey(sourceId);
						String separator = sourceDef.getFileSeparator();
						String rebuildTarget = task.getRebuildTarget();
						int truncateData = task.getTruncatetgtdata();
						String path = sourceDef.getFilePath() + tableTask.getTableOwner() + File.separator;
						if(task.getAttribute6() == null || "N".equals(task.getAttribute6())){
							path = path + tableTask.getTableName();
						}
						String tableOwner = tableTask.getTargetTableOwner();
						String tableName = tableTask.getTableName();

						String sql = tableTask.getCreateTableSql().replace("$SCHEMA", task.getAttribute4());
						logger.info(path + "/" + tableName + ".sql");
						logger.info(sql);
						File sqlfile = new File(path + "/" + tableName + ".sql");
						if(sqlfile.exists()){
							sqlfile.delete();
						}
						//生成SQL文件
						if(task.getAttribute7() != null && "Y".equals(task.getAttribute7())){
							FileUtils.saveFile(path + "/" + tableName + ".sql", sql);
						}

						FileImportToDB2ByShellThread fidt = new FileImportToDB2ByShellThread(sourceDef,targetDef,separator,task,path,tableTask,rebuildTarget,truncateData);
						boolean b = fidt.importDB();
						if(!b){
							return false;
						}
					}

					table.setStatus(4);
					table.setEndDate(new Date());
					TableTaskManager.updateTableTask(table);

					logger.info("<"+tableTask.getTableName()+">脱敏成功");
				}
			}


			if(autoCheck){//自动复核
				TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
				TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(tableTask.getTableId());
				long notMaskingTotal = _tableTask.getExecuteCount();//未脱敏的数据量
				if(notMaskingTotal >= noMaskingCount){
					table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
					table.setStatus(5);//失败
					TableTaskManager.updateTableTask(table);
				}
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
	 * 更新表状态不更新启动结束时间
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskTargetCount(String  tableId,long targetCount){

		TableTask table = new TableTask();
		table.setTableId(tableId);
		//	table.setEndDate(new Date());
		table.setTargetCount(targetCount);
		TableTaskManager.updateTableTask(table);

	}
	
}
