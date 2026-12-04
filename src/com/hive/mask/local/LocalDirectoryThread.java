package com.hive.mask.local;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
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
import com.core.utils.Helper;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveDBUtil;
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
public class LocalDirectoryThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(LocalDirectoryThread.class);
	ThreadPool copy_pool = null;
	ThreadPool mask_pool = null;
	String sourceId;
	String sourceOwner;
	String sourceTable;
	// String targetId;
	// String targetOwner;
//	String targetTable;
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

	Connection sourceConn = null;// 源连接

	public LocalDirectoryThread(int pagingNumber, ThreadPool copy_pool, ThreadPool mask_pool, Task task,
			TableTask tableTask, String sourceId, String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql, String tablePaging_id, boolean isTaskRun,
			String realPath, String databasecharacter, long sourceCount, String attribute1, String tablePagingId,
			String hiveTargetHdfsPath, String sourceFileDirPath, String userId, String typeDescription,
			TablePaging tablePaging, String tableColumns) {
		this.pagingNumber = pagingNumber;
		this.copy_pool = copy_pool;
		this.mask_pool = mask_pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		// this.targetId = targetId;
		// this.targetOwner = targetOwner;
		// this.targetTable = targetTable;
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
		this.typeDescription = typeDescription;
		this.tablePaging = tablePaging;
		this.tableColumns = tableColumns;
	}

	public Connection getDbConnection(String sourceTargetId)
			throws ClassNotFoundException, EncryptionException, SQLException {
		HiveBroker hb = new HiveBroker();
		Connection conn = hb.getConnectionBySourceTargetId(sourceTargetId);
		return conn;
	}

	/**
	 * insert overwrite local directory
	 * 
	 * @param sourceConn
	 * @param sql
	 * @return
	 * @throws SQLException
	 * @throws EncryptionException
	 * @throws ClassNotFoundException
	 */
	public boolean localDirectory(String sql) throws SQLException, ClassNotFoundException, EncryptionException {
		// String hive_exec_output_sql =
		// ParamUtil.getParamValue("hive_exec_output_sql");
		Connection sourceConn = getDbConnection(this.sourceId);
		Statement source_st = sourceConn.createStatement();
		String compress_set_sql = "set hive.exec.compress.output = false";
		source_st.execute(compress_set_sql);// 不使用压缩格式落
		// logger.info("compress_set_sql="+hive_exec_output_sql);
		source_st.execute(sql);
		new HiveBroker().closeConnection(sourceConn);
		return true;
	}

	public List<String> readDirectory(String dirPath) {
		List<String> list = new ArrayList<String>();

		File file = new File(dirPath);
		if (file.isDirectory()) {
			String[] filelist = file.list();
			for (int i = 0; i < filelist.length; i++) {
				String fileName = filelist[i].toString();
				File readfile = new File(dirPath + "/" + fileName);
				if (fileName.indexOf(".crc") != -1) {
					// 跳过.crc校验文件
					continue;
				}
				if (!readfile.isDirectory()) {
					list.add(fileName);
				}
			}

		}

		return list;

	}

	public void run() {
		// 0.落文件前再检查文件夹剩余空间
		HiveHelper helper = new HiveHelper();
		helper.checkDirectoryFreeSize();//
		logger.info("落文件线程" + pagingNumber + ":" + thread_sql);
		long sql_start = System.currentTimeMillis();
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		// String retMessage = ""; //返回信息
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		int size = 0;
		try {
			// 1.获取连接,定义变量,提取本次执行的前提条件
			boolean flag = false;

			logger.info("落文件线程" + pagingNumber + "比较耗时,请耐心等候......");
			// 是否使用hiveserver2插件
			if ("N".equals(ParamUtil.getParamValue("HIVE_HIVESERVE2_PLUG"))) {
				// 创建hdfs 文件目录
				Configuration SourceConf = HiveDBUtil.getHDFSConfiguration("source");
				// 通过这种方式设置java客户端身份
				// System.setProperty("HADOOP_USER_NAME", "testt");
				// String HIVE_SOURCE_HDFS_PATH=
				// ParamUtil.getParamValue("HIVE_SOURCE_HDFS_PATH");
				// FileSystem hdfs= FileSystem.get(URI.create(HIVE_SOURCE_HDFS_PATH),
				// SourceConf,"hive");
				FileSystem hdfs = FileSystem.get(SourceConf);
				// hdfs.deleteOnExit(new Path(localPath));
				String localPath = tablePaging.getAttribute1();
				Path path = new Path(localPath);
				if (!hdfs.exists(path)) {
					hdfs.mkdirs(path, new FsPermission(FsAction.ALL, FsAction.ALL, FsAction.ALL));
					logger.info("源 HDFS 创建临时文件夹：" + localPath);
				}
				flag = this.localDirectory(thread_sql);
				download(hdfs, path, localPath);
				hdfs.deleteOnExit(path);
				logger.info("源 删除HDFS临时文件夹：" + localPath);
			} else {
				flag = this.localDirectory(thread_sql);
			}

			long sql_end = System.currentTimeMillis();
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", tablePaging.getId());
			logger.info("落文件线程" + thread_sql + ";耗时=" + ((sql_end - sql_start) / 1000) + "s");
			// sudo赋权
			String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_SOURCE_FILE_PATH");
			HiveHelper.chmodLocalFilesByPath(HIVE_SOURCE_FILE_PATH);

			if (flag) {

				List list = this.readDirectory(sourceFileDirPath);
				TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
				size = list.size();
			//	logger.info("sourceFileDirPath=" + sourceFileDirPath);
				logger.info("线程 " + thread_sql + " 临时文件总共：" + list.size() + " 个!");

				// 1.添加到分页表
				for (int i = 0; i < list.size(); i++) {
					if (this.copy_pool.IS_POOL_STOP) {
//						break tableTaskList;
					}
					TablePaging paging = new TablePaging();
					paging.setId(UUIDUtil.getUUID());
					paging.setSeq(i + 1);
					paging.setTableId(tableTask.getTableId());
					paging.setTaskId(task.getId());
					paging.setPagingType(2); // 2=读取源文件
					// HiveSqlBean bean = split_sql_list.get(i);
					// paging.setQuerysql(list.get(i).toString());
					// 临时
					paging.setQuerysql(tablePaging.getQuerysql().split("&")[1]);
					// logger.info(task.getTaskName() + " HDFS临时目录路径为:"+
					// bean.getTargetTempLocation() + i);
					// HDFS临时目录路径
//					tablePaging.setAttribute1(bean.getTargetTempLocation() + i);
//					// 分区字段
					// 源文件路径
					paging.setAttribute1(tablePaging.getAttribute4());
					paging.setAttribute2(tablePaging.getAttribute2());
					paging.setAttribute3(sourceFileDirPath);
					paging.setAttribute4(tablePaging.getAttribute4());
					paging.setAttribute5(list.get(i).toString());
					// tablePaging.setAttribute6(tablePaging.getAttribute6());
					paging.setCreatedBy(userId);
					paging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					paging.setCreationDate(new Date());
					paging.setLastUpdateDate(new Date());
					tpm.insert(paging);
				}
				// 脱敏 加入线程池
				List<TablePaging> paging_list = tpm.getTablePagingListById(tableTask.getTaskId(),
						tableTask.getTableId(), tablePaging.getAttribute4(), 2);
				addTask: for (int j = 0; j < paging_list.size(); j++) {
					String file_dir_path = sourceFileDirPath;
					String file_name = paging_list.get(j).getAttribute5();
					LocalFileToHiveThread thread = new LocalFileToHiveThread(j + pagingNumber, mask_pool, task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
							task.getTargetId(), tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
							tablePaging.getQuerysql(), tablePaging.getId(), isTaskRun, this.realPath, databasecharacter,
							sourceCount, tablePaging.getAttribute1(), tablePaging.getId(), hiveTargetHdfsPath,
							file_dir_path, file_name, typeDescription, paging_list.get(j), tableColumns);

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
							logger.info("HIVE:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "脱敏线程"
									+ j + "加入线程池..");
							break;
						}

					}
				}

			}
		} catch (Exception e) {
			logger.error("落文件错误：" + thread_sql + ":" + e.getMessage());
			e.printStackTrace();
			super.updateTablePagingStatus(tablePaging.getId(), 3);
			tpMapper.updateUploadStatebyId("N", tablePaging.getId());
			Helper.insertTableErrorInf(task, tableTask, "", thread_sql, "", 0, e.getMessage());
			// 如果只有一个分区或者非分区表落文件失败的时候需要修改任务状态
		} finally {
			if (size == 0) {
				// 用于查看还有多少文件没有上传到HDFS中
				if (HiveHelper.checkUploadStateState(tableTask, task, tpMapper)) {
					// 更新目标表数量
					if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_COUNT_TARGET_ROWS"))) {
						try {
							Connection souceConn = getDbConnection(this.sourceId);
							HiveHelper.updateTargetTableCount(souceConn, tableTask);
							// 关闭连接
							new HiveBroker().closeConnection(souceConn);
						} catch (Exception e) {
							logger.error("更新目标表数量错误！");
							e.printStackTrace();
						}

					}
					// 跟新表状态
					TableTask tableTask_end = new TableTask();
					tableTask_end.setTableId(tableTask.getTableId());
					// tableTask_end.setStatus(4);// 4=成功
					if (checkTableState(tableTask, task, tpMapper)) {
						tableTask_end.setStatus(4);
					} else {
						tableTask_end.setStatus(5);
					}
					tableTask_end.setEndDate(new Date());
					TableTaskManager.updateTableTask(tableTask_end);
				}
			}
			// 关闭连接
			sourceConn = null;
		}
	}

	private boolean checkTableState(TableTask tableTask, Task task, TablePagingMapper tpm) {
		// N 失败状态
		int num = tpm.getUploadStateByuploadSate(tableTask.getTaskId(), tableTask.getTableId(), "N");
		if (num == 0) {
			return true;
		} else {
			return false;
		}
	}

	private void downloadFolder(FileSystem hdfs, Path srcPath, String dstPath)
			throws FileNotFoundException, IOException {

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
			download(hdfs, new Path(srcPath.toString() + '/' + fileName), dstPath + '/' + fileName);
		}
	}

	private void download(FileSystem hdfs, Path srcPath, String dstPath) throws FileNotFoundException, IOException {
		if (hdfs.isFile(srcPath)) {
			downloadFile(hdfs, srcPath, dstPath);
		} else {
			downloadFolder(hdfs, srcPath, dstPath);
		}
	}

	private void downloadFile(FileSystem hdfs, Path srcPath, String dstPath) throws IOException {
		FSDataInputStream in = null;
		FileOutputStream out = null;
		try {
			in = hdfs.open(srcPath);
			out = new FileOutputStream(dstPath);
			IOUtils.copyBytes(in, out, 4096, false);
			logger.info(srcPath.getName() + " 下载完成！下载位置：" + dstPath);
		} finally {
			IOUtils.closeStream(in);
			IOUtils.closeStream(out);
		}
	}
}