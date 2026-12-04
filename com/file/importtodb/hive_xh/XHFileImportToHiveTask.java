package com.file.importtodb.hive_xh;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.FileUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.file.importtodb.FileImportToDbTask;
import com.file.importtodb.hive_xh.bean.XhHiveTableBean;
import com.file.importtodb.hive_xh.util.XhHiveBroker;
import com.file.importtodb.hive_xh.util.XhHiveHelper;
import com.file.importtodb.hive_xh.util.XhPartitionsUtil;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.FileImportBean;

/**
 * 
 * @author Tzl 文件到库任务
 * 
 */
public class XHFileImportToHiveTask extends FileImportToDbTask {
	Logger logger = Logger.getLogger(XHFileImportToHiveTask.class);

	private ThreadPool pool = null;
	private SourceTargetDef sourceDef = null;
	private SourceTargetDef targetDef = null;
	private FileImportBean fileImportBean = null;
	private Task task;
	private boolean isTaskRun,startFlag;
	//boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	
	public XHFileImportToHiveTask(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, FileImportBean fileImportBean,
			ThreadPool pool) {
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.fileImportBean = fileImportBean;
	}
	
	public XHFileImportToHiveTask(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, Task task,
			ThreadPool pool,boolean isTaskRun,boolean startFlag) {
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.task = task;
		this.isTaskRun = isTaskRun;
		this.startFlag = startFlag;
	}

	public Connection getDbConnection(String sourceTargetId) {
		XhHiveBroker hive = new XhHiveBroker();
		Connection conn = null;
		try {
			conn = hive.getConnectionBySourceTargetId(sourceTargetId);
		} catch (ClassNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return conn;
	}
	
	/**
	 * 删除表分页线程记录
	 * @return
	 */
	public int deleteTablePagingByTableId(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		return tpm.deleteByTableId(tableId);
	}
	
	public List<String> readDirectory(String dirPath,String fileSuffix){
		List<String> list = new ArrayList<String>();		
		File file = new File(dirPath);
		boolean isFileSuffix = false;
		if(null!=fileSuffix&&!"".equals(fileSuffix)) {
			isFileSuffix=true;
		}
        if (file.isDirectory()) {
                String[] filelist = file.list();
                for (int i = 0; i < filelist.length; i++) {
                	    String fileName = filelist[i].toString();
                        File readfile = new File(dirPath+"/" + fileName);
                        if(fileName.indexOf(".crc")!=-1){
                        	//跳过.crc校验文件
                        	continue;
                        }
                        if(fileName.indexOf(".header")!=-1){
                        	//跳过.crc校验文件
                        	continue;
                        }
                        if(fileName.indexOf(".sql")!=-1){
                        	//跳过.crc校验文件
                        	continue;
                        }
                        if(isFileSuffix) {
                        	if(fileName.indexOf(fileSuffix)<=0) {
                        		continue;
                        	}
                        }
                        if (!readfile.isDirectory()) {
                           list.add(fileName);
                        } 
                }
        }  
		return list;
	}

	public void run() {
		// 1.初始化资源
		Connection targetConn = getDbConnection(this.targetDef.getSourceTargetId());
		
		Configuration targetHdfsConf = new Configuration();
		FileSystem fs =null;
        String HIVE_XH_KERBEROS = ParamUtil.getParamValue("HIVE_XH_KERBEROS");
        String HIVE_STORE_FORMAT = ParamUtil.getParamValue("HIVE_STORE_FORMAT");
        String targetHDFSFilePath = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH_PRE");
		if("enable".equalsIgnoreCase(HIVE_XH_KERBEROS)){
			String HIVE_XH_KERBEROS_LOGINUSER = ParamUtil.getParamValue("HIVE_XH_KERBEROS_LOGINUSER");
			String HIVE_XH_KERBEROS_KEYTABPATH = ParamUtil.getParamValue("HIVE_XH_KERBEROS_KEYTABPATH");
			//认证 on start
			//targetConf.addResource("hdfs-site.xml");
			//targetConf.addResource("core-site.xml");
			//targetConf.set("hadoop.security.authentication", "Kerberos");
			//targetConf.set("dfs.namenode.kerberos.principal", "desensitize/daincep13@TDH");
			 UserGroupInformation.setConfiguration(targetHdfsConf);
			 try {
				//UserGroupInformation.loginUserFromKeytab("desensitize@TDH", "/home/desen/desensitize.keytab");
				UserGroupInformation.loginUserFromKeytab(HIVE_XH_KERBEROS_LOGINUSER, HIVE_XH_KERBEROS_KEYTABPATH);
			} catch (IOException e1) {
				e1.printStackTrace();
			}
			// 认证 on end		 
			try {
				fs = FileSystem.get(URI.create(targetHDFSFilePath),targetHdfsConf);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}else {
		    String HIVE_TARGET_HDFS_USER = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");
			try {
				fs = FileSystem.get(URI.create(targetHDFSFilePath),targetHdfsConf, HIVE_TARGET_HDFS_USER);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		
		String fileSeparator = sourceDef.getFileSeparator();// 文件分隔符
		//转义分隔符
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);
		String fileSuffix = sourceDef.getFileSuffix();//文件后缀
		//String isMergeFile = this.task.getAttribute6(); //是否合并文件
		String strFileCharacter = sourceDef.getFileCharset();// 文件字符集
		
		List<TableTask> list = null;
		if (isTaskRun) {
			if (startFlag) {// 重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			} else {// 执行(只执行失败的,但是第一次执行执行所有)
				list = super.getDisableAndFailTableTaskByTaskId(this.task
						.getId());
				if (null == list || list.size() == 0) {
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			}
		}

		TaskHis taskHis = null;
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");

		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<" + this.task.getTaskName() + "> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空

			// 记录操作日志===主任务====begin=========
			try {
				taskHis = TaskHisUtil.taskTotaskHis(tm.selectByPrimaryKey(this.task.getId()));
				TaskHisUtil.insert(taskHis);
			} catch (Exception e) {
				logger.error("<" + this.task.getTaskName() + "> 记录主任务操作日志失败");
			}
			// ==============end===================
		}

		TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		
		String targetTableOwner;
		String targetTableName;
		// 目标表路径
		String targetTableHdfsPath ;
		// 表文件在hdfs的存储路径
		String targetHdfsFilePath = null;
		// hive 表字段分隔符
		String hiveTableField_delim = null;
		//目标表 存储格式  orc,textFile,seq
		String hiveTableFormatted;
		//源表文件目录 路径
		String sourceTableDirectory;
		//源表文件路径  1:表分区目录下的文件路径 2:表文件目录下的文件路径
		String sourceTableFilePath = null;
		// 表结构文件 orc 表写文件
		String typeDescription = "";
		tableTaskList: for (TableTask table : list) {					
			String table_id = table.getTableId();
			targetTableOwner = table.getTargetTableOwner();
			if("Y".equals(table.getCreateTargetTab())) {
				// d.创建目标表(根据设置参数创建)
				try {
					XhHiveHelper.createTableBySql(targetConn, table);
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}		
			targetTableName = table.getTargetTableName();
			XhHiveTableBean xhHiveTableBean = XhHiveHelper.getXhHiveTableBean(targetConn, targetTableOwner, targetTableName);
			// 目标表路径
			targetTableHdfsPath = xhHiveTableBean.getTable_location();
			hiveTableFormatted = xhHiveTableBean.getTable_format(); 
			
			if(this.task.getTruncatetgtdata() == 1) {
				// e.清空表数据(根据设置参数清空)
				logger.info("清空XH_hive目标表数据：--->"+targetTableOwner+"."+targetTableName);
				try {	
					XhHiveHelper.deleteHDFSTempFiles(fs,targetTableHdfsPath);
				} catch (Exception e) {	
					table.setTableId(table.getTableId());
					table.setEndDate(new Date());
					// table_temp.setStatus(3);//3执行中
					// table_temp.setSourceCount(sourceCount);
					table.setStatus(5);// 失败
					table.setRetmessage("清空Hive目标表："+targetTableOwner+"."+targetTableName +" 失败！   "+e.getMessage());
					TableTaskManager.updateTableTaskByTableTask(table);
					logger.error("清除Hive目标表异常:" + e.getMessage());
					continue;
				}
			}	
			
			if(null!=hiveTableFormatted&&hiveTableFormatted.toLowerCase().indexOf("orc")>-1) {
				// 获取orc表 表结构
				typeDescription = XhHiveHelper.getTypeDescription(targetConn, targetTableOwner,targetTableName);
				if(null==typeDescription||"".equals(typeDescription)) {
					logger.error("---->获取Hive目标表："+targetTableOwner+"."+targetTableName +" 的表结构失败！");
					//获取目标表路径 失败 
					table.setEndDate(new Date());
					table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
					table.setRetmessage("获取Hive目标表："+targetTableOwner+"."+targetTableName +" 的表结构失败！");
					TableTaskManager.updateTableTaskByTableTask(table);
					continue;
				}
			}
							
			try {
				table.setTableId(table.getTableId());
				table.setStartDate(new Date());	
				table.setStatus(3);// 执行中
				TableTaskManager.updateTableTaskByTableTask(table);				
				// =====记录操作日志 表任务 begin======
				try {
					TaskHis tableTaskHis = TaskHisUtil.tableTaskTotaskHis(ttm.selectByPrimaryKey(table_id), taskHis);
					TaskHisUtil.insert(tableTaskHis);
				} catch (Exception e) {
					logger.info("<" + this.task.getTaskName()+ "> 插入表任务操作日志失败");
					e.printStackTrace();
				}
				// =========end============
			
				// 删除分页线程记录
				this.deleteTablePagingByTableId(table.getTableId());
						
				sourceTableDirectory = table.getTableOwner()+table.getTableName();			
				if("Y".equals(table.getPartitionTable())) {
					List<TablePartitionTask> tablePartitionList = tptm.getTablePartitionTaskListByTableId(table_id);
					if(tablePartitionList.size()==0) {
						table.setTableId(table.getTableId());
						table.setEndDate(new Date());
						table.setStatus(5);// 失败
						table.setRetmessage("获取XH_Hive表："+targetTableOwner+"."+targetTableName +" 分区信息失败！  ");
						TableTaskManager.updateTableTaskByTableTask(table);
						logger.error("获取XH_Hive表："+targetTableOwner+"."+targetTableName +" 分区信息失败！  ");
						continue;
					}
					XhPartitionsUtil xhPartUtil = new XhPartitionsUtil();
					String sourceTablePartitionDir;
					for(int i=0;i<tablePartitionList.size();i++) {
						TablePartitionTask tpt = tablePartitionList.get(i);
						String tablePartitionName = tpt.getPartitionName();
						String partitionParameters =xhPartUtil.getPartitionParameters(tablePartitionName);
						String tablePartitionHdfsPath = targetTableHdfsPath+"/"+tablePartitionName;
						XhHiveHelper.addPartitions(targetConn, table,partitionParameters,tablePartitionHdfsPath);
						
						sourceTablePartitionDir = sourceTableDirectory+File.separator+tablePartitionName;
						
						List<String> fileList = this.readDirectory(sourceTablePartitionDir,fileSuffix);
						
						for (int j = 0; j < fileList.size(); j++) {
							TablePaging tablePaging = new TablePaging();
							tablePaging.setId(UUIDUtil.getUUID());
							tablePaging.setSeq(i+j+1);
							tablePaging.setTableId(table.getTableId());
							tablePaging.setTaskId(task.getId());
							tablePaging.setPagingType(2);// 2=读取源文件
							// 文件所在路径
							sourceTableFilePath = sourceTablePartitionDir+File.separator+fileList.get(j);
							tablePaging.setAttribute3(sourceTableFilePath);
							// 目标hdfs 路径
							tablePaging.setAttribute4(tablePartitionHdfsPath);
							//tablePaging.setCreatedBy(this.users.getUserId());
							tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
							tablePaging.setCreationDate(new Date());
							tablePaging.setLastUpdateDate(new Date());
							tpm.insert(tablePaging);
							
							XHFileImportToHiveThread fileImportToXhHiveThread = new XHFileImportToHiveThread(i+j, task, table, sourceTableFilePath, fileSeparator, strFileCharacter, targetHdfsConf, fs, targetHdfsFilePath, hiveTableField_delim, hiveTableFormatted, typeDescription);
							while (true) {
								try {
									Thread.sleep(1000);
								} catch (InterruptedException e) {
									e.printStackTrace();
								}
								if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
									this.pool.addExecuteTask(fileImportToXhHiveThread);
									logger.info("导入文件到XH_HIVE: " + targetTableOwner+"."+targetTableName+ "加入线程池..");
									break;
								}
							}
						}
					}
				}else {
					List<String> fileList = this.readDirectory(sourceTableDirectory,fileSuffix);
					for (int k = 0; k < fileList.size(); k++) {
						TablePaging tablePaging = new TablePaging();
						tablePaging.setId(UUIDUtil.getUUID());
						tablePaging.setSeq(k+1);
						tablePaging.setTableId(table.getTableId());
						tablePaging.setTaskId(task.getId());
						tablePaging.setPagingType(2);// 2=读取源文件
						// 文件所在路径
						tablePaging.setAttribute3(sourceTableDirectory+File.separator+fileList.get(k));
						// 目标hdfs 路径
						tablePaging.setAttribute4(targetTableHdfsPath);
						//tablePaging.setCreatedBy(this.users.getUserId());
						tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
						tablePaging.setCreationDate(new Date());
						tablePaging.setLastUpdateDate(new Date());
						tpm.insert(tablePaging);
						XHFileImportToHiveThread fileImportToXhHiveThread = new XHFileImportToHiveThread(k+1, task, table, sourceTableFilePath, fileSeparator, strFileCharacter, targetHdfsConf, fs, targetHdfsFilePath, hiveTableField_delim, hiveTableFormatted, typeDescription);
						while (true) {
							try {
								Thread.sleep(1000);
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
							if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
								this.pool.addExecuteTask(fileImportToXhHiveThread);
								logger.info("导入文件到XH_HIVE: " + targetTableOwner+"."+targetTableName+ "加入线程池..");
								break;
							}
						}
					}
				}	
			} catch (SQLException e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				//table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage(e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				continue;
			} catch (Exception e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				//table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage(e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				continue;
			}
		}

		// 检查线程池状态
		super.checkTaskState(this.pool, this.sourceDef.getSourceTargetId(),this.task.getId());
				
		// 回收资源
		try {
			if (null != targetConn && !targetConn.isClosed()) {
				targetConn.close();
				targetConn = null;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		try {
			if (fs != null) {
				fs.close();
			}
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		this.pool.destroyPool();
	}

}
