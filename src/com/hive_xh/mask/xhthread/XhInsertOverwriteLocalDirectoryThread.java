package com.hive_xh.mask.xhthread;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URI;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.FileUtil;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.permission.FsAction;
import org.apache.hadoop.fs.permission.FsPermission;
import org.apache.hadoop.io.IOUtils;
import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive.utils.HiveDBUtil;
import com.hive_xh.utils.HiveXhBroker;
import com.hive_xh.utils.HiveXhHelper;
import com.hive_xh.utils.XhHelper;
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
public class XhInsertOverwriteLocalDirectoryThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(XhInsertOverwriteLocalDirectoryThread.class);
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
	String localPath;

	public XhInsertOverwriteLocalDirectoryThread(int pagingNumber, ThreadPool copy_pool, ThreadPool mask_pool,Task task,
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
			String tableColumns,String localPath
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
		this.localPath=localPath;
	}

	public Connection getDbConnection(String sourceTargetId) {
		HiveXhBroker hb = new HiveXhBroker();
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
		Statement source_st = sourceConn.createStatement();
		String compress_set_sql="set hive.exec.compress.output = false";
		source_st.execute(compress_set_sql);//不使用压缩格式落
		logger.info("compress_set_sql="+compress_set_sql);
		source_st.execute(sql);
		return true;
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
			logger.info("落文件线程"+pagingNumber+"比较耗时,请耐心等候......");
			boolean flag=false;
			//是否使用hiveserver2插件
			if("N".equals(ParamUtil.getParamValue("HIVE_XH_HIVESERVE2_PLUG"))){
				//创建hdfs 文件目录
				Configuration SourceConf = HiveDBUtil.getConfiguration();
				String    HIVE_SOURCE_HDFS_PATH= ParamUtil.getParamValue("HIVE_SOURCE_HDFS_PATH");
				FileSystem  hdfs= FileSystem.get(URI.create(HIVE_SOURCE_HDFS_PATH), SourceConf,"hive");
			//	hdfs.deleteOnExit(new Path(localPath));
				Path  path=new Path(localPath);
				if(!hdfs.exists(path)) {
					hdfs.mkdirs(path,new FsPermission(FsAction.ALL,FsAction.ALL,FsAction.ALL));
					logger.info("HDFS 创建临时文件夹："+localPath);
				}
				 flag = this.localDirectory(sourceConn, thread_sql);
				 download(hdfs,path, localPath);
				 hdfs.deleteOnExit(path);
				 logger.info("删除HDFS临时文件夹："+localPath);
				 
			}else {
				 flag = this.localDirectory(sourceConn, thread_sql);
			}
			
			
			long sql_end = System.currentTimeMillis();
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", tablePaging.getId());
			logger.info("落文件线程"+pagingNumber+ ";耗时=" + ((sql_end - sql_start) / 1000) + "s");
			//sudo赋权
			String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_XH_SOURCE_FILE_PATH");
			//XhHelper.chmodLocalFilesByPath(HIVE_SOURCE_FILE_PATH);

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
					
					
					XhFileToHdfsThread thread = new XhFileToHdfsThread(i+pagingNumber, mask_pool, task,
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
							paging,
							tableColumns);
					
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
		} catch (Exception e) {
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

	private  void downloadFolder(FileSystem  hdfs ,Path srcPath, String dstPath) throws FileNotFoundException, IOException  {

		File dstDir = new File(dstPath);
		if (!dstDir.exists()) {
			dstDir.mkdirs();
		}
		FileStatus[] srcFileStatus = hdfs.listStatus(srcPath);
		Path[] srcFilePath = FileUtil.stat2Paths(srcFileStatus);
		for (int i = 0; i < srcFilePath.length; i++) {
			String srcFile = srcFilePath[i].toString();
			int fileNamePosi = srcFile.lastIndexOf('/');
			String fileName = srcFile.substring(fileNamePosi + 1);
			download(hdfs,new Path( srcPath.toString()+ '/' + fileName), dstPath + '/' + fileName);
		}
	}

	private  void download(FileSystem  hdfs ,Path srcPath, String dstPath)throws FileNotFoundException,IOException  {
		if (hdfs.isFile(srcPath)) {
			downloadFile(hdfs,srcPath, dstPath);
		} else {
			downloadFolder(hdfs,srcPath, dstPath);
		}
	}
	
	private  void downloadFile(FileSystem  hdfs ,Path srcPath, String dstPath) throws IOException {
		FSDataInputStream in = null;
		FileOutputStream out = null;
		try {
			in = hdfs.open(srcPath);
			out = new FileOutputStream(dstPath);
			IOUtils.copyBytes(in, out, 4096, false);
			logger.info(srcPath.getName()+  " 下载完成！下载位置："+dstPath);
		} finally {
			IOUtils.closeStream(in);
			IOUtils.closeStream(out);
		}
	}
}