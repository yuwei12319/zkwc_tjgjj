package com.hive_client.dbtofile.mask.hdpthread;


import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbtoFileThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveHelper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

/**
 * hdp多线程落地压缩脱敏
 * 
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class HiveClientFileInsertOverwriteLocalDirectoryThread extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(HiveClientFileInsertOverwriteLocalDirectoryThread.class);
	ThreadPool copy_pool = null;
	ThreadPool mask_pool = null;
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
	
	String tablePagingId;// 分页主键
	//String hiveTargetHdfsPath;
	
	String sourceFileDirPath;
	String userId;
	String typeDescription;
	TablePaging tablePaging;
	String tableColumns;
	boolean whetherCreateColumnName;
	File file;
	String fileSeparator;
	
	public HiveClientFileInsertOverwriteLocalDirectoryThread(int pagingNumber, ThreadPool copy_pool, ThreadPool mask_pool,Task task,
			TableTask tableTask, String sourceId, String sourceOwner,
			String sourceTable, String targetId, String targetOwner,
			String targetTable, String thread_sql, String tablePaging_id,
			boolean isTaskRun, String realPath, String databasecharacter,
			 String attribute1, String tablePagingId,
			String sourceFileDirPath,
			String userId,
			String typeDescription,
			TablePaging tablePaging,
			String tableColumns,boolean whetherCreateColumnName,File file,String fileSeparator
			) {
		this.pagingNumber = pagingNumber;
		this.copy_pool = copy_pool;
		this.mask_pool = mask_pool;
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
		
		this.attribute1 = attribute1;
		this.tablePagingId = tablePagingId;
		this.sourceFileDirPath = sourceFileDirPath;
		this.userId = userId;
		this.typeDescription = typeDescription ;
		this.tablePaging = tablePaging;
		this.tableColumns =tableColumns;
		this.whetherCreateColumnName=whetherCreateColumnName;
		this.file=file;
		this.fileSeparator=fileSeparator;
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

	/**
	 * insert overwrite local directory
	 * @param sourceConn
	 * @param sql
	 * @return
	 * @throws SQLException
	 */
	public boolean localDirectory(Connection sourceConn, String sql)
			throws SQLException {
		//测试 /usr/hdp/2.4.0.0-169/hive/bin/hive   /usr/hdp/2.6.0.3-8/hive/bin/hive
		String HIVE_KERBEROS =  ParamUtil.getParamValue("HIVE_KERBEROS");
		String hive_client_kint =  ParamUtil.getParamValue("hive_client_kint");
		String hive_client_ext_path =  ParamUtil.getParamValue("hive_client_ext_path");
		
		String compress_set_sql="set hive.exec.compress.output = false;";
		String kint = hive_client_kint;
		String[] cmd1 = new String[] { "/bin/sh", "-c", kint }; 
		String esql= hive_client_ext_path + " \""+compress_set_sql+ sql+" \";";
		String[] cmd2 = new String[] { "/bin/sh", "-c", esql };
		try {
			 if(null!=HIVE_KERBEROS && "Y".equalsIgnoreCase(HIVE_KERBEROS)){
				 logger.info("kint="+kint);
				 Runtime.getRuntime().exec(cmd1).waitFor();
			 }
			 logger.info("esql="+esql);
			 Process  p = Runtime.getRuntime().exec(cmd2);
			 int exitValue = p.waitFor();  
			 System.out.println("落地执行结果exitValue："+exitValue);
			 return true;
		} catch (IOException e) {
			 e.printStackTrace();
			 return false;
		} catch (InterruptedException e) {
			e.printStackTrace();
			return false;
		}
	}
	
	public List<String> readDirectory(String dirPath){
		List<String> list = new ArrayList<String>();
		
		File file = new File(dirPath);
        if (file.isDirectory()) {
                String[] filelist = file.list();
                for (int i = 0; i < filelist.length; i++) {
                	    String fileName = filelist[i].toString();
                        File readfile = new File(dirPath+"/" + fileName);
                        if(fileName.indexOf(".crc")!=-1){
                        	//跳过.crc校验文件
                        	continue;
                        }
                        if (!readfile.isDirectory()) {
                           list.add(fileName);
                        } 
                }

        }
        
		return list;
		
	}
	

	/*
	 * (non-Javadoc)
	 * @see java.lang.Runnable#run()
	 */
	public void run() {

		logger.info("落文件线程"+pagingNumber+":" + thread_sql);
		long sql_start = System.currentTimeMillis();
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		String retMessage = ""; //返回信息
		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		
		try {
			logger.info("落文件线程"+pagingNumber+ "开始，比较耗时，请等待！");
			boolean flag = this.localDirectory(sourceConn, thread_sql);
			long sql_end = System.currentTimeMillis();
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", tablePaging.getId());
			logger.info("落文件线程"+pagingNumber+ ";耗时=" + ((sql_end - sql_start) / 1000) + "s");
			//sudo赋权
			String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_SOURCE_FILE_PATH");
			HiveHelper.chmodLocalFilesByPath(HIVE_SOURCE_FILE_PATH);
			
			if(whetherCreateColumnName){
				super.writeHeaderColumnNameToFile(fileSeparator,this.tableTask,databasecharacter,file);
			}
			if(flag){
				
				List list = this.readDirectory(sourceFileDirPath);
				TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
				
				logger.info("sourceFileDirPath="+sourceFileDirPath);
				logger.info("线程 "+pagingNumber+" 临时文件总共："+list.size()+" 个!");
				
				//1.添加到分页表
				for (int i = 0; i < list.size(); i++) {
					if (this.copy_pool.IS_POOL_STOP) {
//						break tableTaskList;
					}
					
					TablePaging paging = new TablePaging();
					paging.setId(UUIDUtil.getUUID());
					paging.setSeq(i + 1);
					paging.setTableId(tableTask.getTableId());
					paging.setTaskId(task.getId());
					paging.setPagingType(2); //2=读取源文件
					//HiveSqlBean bean = split_sql_list.get(i);
					paging.setQuerysql(list.get(i).toString());
//					// 分区字段
					//源文件路径
					paging.setAttribute2(tablePaging.getAttribute2());
					paging.setAttribute3(sourceFileDirPath);
					paging.setAttribute4(tablePaging.getAttribute4());
					paging.setCreatedBy(userId);
					paging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					paging.setCreationDate(new Date());
					paging.setLastUpdateDate(new Date());
					tpm.insert(paging);
					
					
					
					String file_dir_path = sourceFileDirPath;
					String file_name = list.get(i).toString();
					
					
					HiveClientTempFileToFileThread thread = new HiveClientTempFileToFileThread(i+pagingNumber, mask_pool, task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(),
							tableTask.getTableName(), tableTask.getTargetId(), tableTask
									.getTargetTableOwner(), tableTask
									.getTargetTableName(), tablePaging.getQuerysql(),
							tablePaging.getId(), isTaskRun, this.realPath,
							databasecharacter, 
							tablePaging.getAttribute1(), tablePaging.getId(),
							file_dir_path,
							file_name,
							typeDescription,
							paging,
							tableColumns,file,fileSeparator);
					
					while (true) {
						if (this.mask_pool.IS_POOL_STOP) {
							logger.info("任务终止，添加线程终止...");
						}
						try {
							Thread.sleep(1000);

						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if (this.mask_pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
							this.mask_pool.addExecuteTask(thread);
							logger.info("HIVE:" + tableTask.getTableOwner() + "."
											+ tableTask.getTableName() + "脱敏线程" + i
											+ "加入线程池..");
							break;
						}

					}
				}
				//
				if(list.size()==0){
					// 更新表状态
					TableTask tableTask_end = new TableTask();
					tableTask_end.setTableId(tableTask.getTableId());
					tableTask_end.setStatus(4);// 4=成功
					tableTask_end.setEndDate(new Date());
					TableTaskManager.updateTableTask(tableTask_end);
				}
			}
		} catch (SQLException e) {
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
			e.printStackTrace();
		}
		
	}


}