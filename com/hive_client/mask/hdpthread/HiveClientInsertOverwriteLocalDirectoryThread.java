package com.hive_client.mask.hdpthread;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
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
 * hdp hive client落数据
 * 
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class HiveClientInsertOverwriteLocalDirectoryThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(HiveClientInsertOverwriteLocalDirectoryThread.class);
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
	long sourceCount = 0;
	String tablePagingId;// 分页主键
	String hiveTargetHdfsPath;
	
	String sourceFileDirPath;
	String userId;
	String typeDescription;
	TablePaging tablePaging;
	String tableColumns;
	
	Connection sourceConn = null;//源连接

	public HiveClientInsertOverwriteLocalDirectoryThread(int pagingNumber, ThreadPool copy_pool, ThreadPool mask_pool,Task task,
			TableTask tableTask, String sourceId, String sourceOwner,
			String sourceTable, String targetId, String targetOwner,
			String targetTable, String thread_sql, String tablePaging_id,
			boolean isTaskRun, String realPath, String databasecharacter,
			long sourceCount, String attribute1, String tablePagingId,
			String hiveTargetHdfsPath,
			String sourceFileDirPath,
			String userId,
			String typeDescription,
			TablePaging tablePaging,
			String tableColumns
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
		this.sourceCount = sourceCount;
		this.attribute1 = attribute1;
		this.tablePagingId = tablePagingId;
		this.hiveTargetHdfsPath = hiveTargetHdfsPath;
		this.sourceFileDirPath = sourceFileDirPath;
		this.userId = userId;
		this.typeDescription = typeDescription ;
		this.tablePaging = tablePaging;
		this.tableColumns =tableColumns;
	}

	public Connection getDbConnection(String sourceTargetId) throws ClassNotFoundException, EncryptionException, SQLException {
		HiveBroker hb = new HiveBroker();
		Connection conn =  hb.getConnectionBySourceTargetId(sourceTargetId);		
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
//		Statement source_st = sourceConn.createStatement();
//		String compress_set_sql="set hive.exec.compress.output = false";
//		source_st.execute(compress_set_sql);//不使用压缩格式落
//		logger.info("compress_set_sql="+compress_set_sql);
//		source_st.execute(sql);
		
		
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
		//0.落文件前再检查文件夹剩余空间
		HiveHelper helper=new HiveHelper();
        helper.checkDirectoryFreeSize();//
		logger.info("落文件线程"+pagingNumber+":" + thread_sql);
		long sql_start = System.currentTimeMillis();
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		//String retMessage = ""; //返回信息
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		try {
			// 1.获取连接,定义变量,提取本次执行的前提条件
			sourceConn = getDbConnection(this.sourceId);
			
			logger.info("落文件线程"+pagingNumber+"比较耗时,请耐心等候......");
			boolean flag = this.localDirectory(sourceConn, thread_sql);
			long sql_end = System.currentTimeMillis();
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", tablePaging.getId());
			logger.info("落文件线程"+pagingNumber+ ";耗时=" + ((sql_end - sql_start) / 1000) + "s");
			//sudo赋权
			String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_SOURCE_FILE_PATH");
			HiveHelper.chmodLocalFilesByPath(HIVE_SOURCE_FILE_PATH);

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
					// logger.info(task.getTaskName() + " HDFS临时目录路径为:"+
					// bean.getTargetTempLocation() + i);
					// HDFS临时目录路径
//					tablePaging.setAttribute1(bean.getTargetTempLocation() + i);
//					// 分区字段
					//源文件路径
					paging.setAttribute1(tablePaging.getAttribute4());
					paging.setAttribute2(tablePaging.getAttribute2());
					paging.setAttribute3(sourceFileDirPath);
					paging.setAttribute4(tablePaging.getAttribute4());
					paging.setCreatedBy(userId);
					paging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					paging.setCreationDate(new Date());
					paging.setLastUpdateDate(new Date());
					tpm.insert(paging);
				}
				// 脱敏 加入线程池
				List<TablePaging> paging_list = tpm.getTablePagingListById(tableTask.getTaskId(),tableTask.getTableId(), tablePaging.getAttribute4(),2);	
				addTask:  for (int j = 0; j < paging_list.size(); j++) {	
					String file_dir_path = sourceFileDirPath;
					String file_name = paging_list.get(j).getQuerysql();
					com.hive.mask.hdpthread.FileToHdfsThread thread = new com.hive.mask.hdpthread.FileToHdfsThread(j+pagingNumber, mask_pool, task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(),
							tableTask.getTableName(), task.getTargetId(), tableTask
									.getTargetTableOwner(), tableTask
									.getTargetTableName(), tablePaging.getQuerysql(),
							tablePaging.getId(), isTaskRun, this.realPath,
							databasecharacter, sourceCount,
							tablePaging.getAttribute1(), tablePaging.getId(),
							hiveTargetHdfsPath,
							file_dir_path,
							file_name,
							typeDescription,
							paging_list.get(j),
							tableColumns, null, file_name);
					
					while (true) {
						if (this.mask_pool.IS_POOL_STOP) {
							logger.info("任务终止，添加线程终止...");
							break addTask;
						}
						try {
							Thread.sleep(1000);

						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if (this.mask_pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
							this.mask_pool.addExecuteTask(thread);
							logger.info("HIVE:" + tableTask.getTableOwner() + "."
											+ tableTask.getTableName() + "脱敏线程" + j
											+ "加入线程池..");
							break;
						}

					}
				}
		
			}
		} catch (Exception e) {
			logger.error("落文件错误："+thread_sql+":"+e.getMessage());
			e.printStackTrace();
			super.updateTablePagingStatus(tablePaging.getId(), 3);
			tpMapper.updateUploadStatebyId("N", tablePaging.getId());
			Helper.insertTableErrorInf(task, tableTask, "",thread_sql, "", 0, e.getMessage());
			//如果只有一个分区或者非分区表落文件失败的时候需要修改任务状态
			if(HiveHelper.checkUploadStateState(tableTask,task, tpMapper)){
				// 更新目标表数量 
				//HiveHelper.updateTargetTableCount(getDbConnection(this.targetId), tableTask);
				// 跟新表状态
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(tableTask.getTableId());
				tableTask_end.setStatus(5);
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
			}
		}
		finally{
			//关闭连接
			new HiveBroker().closeConnection(sourceConn);
		}
	}


}