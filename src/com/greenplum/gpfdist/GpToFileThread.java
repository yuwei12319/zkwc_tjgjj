package com.greenplum.gpfdist;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.log4j.Logger;
import org.postgresql.copy.CopyManager;
import org.postgresql.copy.CopyOut;
import org.postgresql.core.BaseConnection;
import org.postgresql.core.Encoding;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.utils.GreenPlumHelper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

/**
 * gp脱敏线程
 * 
 * @author tzl
 */
public class GpToFileThread extends DbToDbThread implements Runnable {

	private static Logger logger = Logger.getLogger(GpToFileThread.class);

	private PostgreSQLProfile profile;// 脱敏所需的信息
	private PostgreSQLDatabase psqldb_source;// 源库信息
	private PostgreSQLDatabase psqldb_target;// 目标库信息
	private TableTask tableTask;// 表任务
	// private String databasecharacter;//数据库字符集
	private Task task;
	private TablePaging paging;
	private String gp_source_file_path;
	// private ThreadPool copy_pool = null;
	private ThreadPool mask_pool = null;
	private Users users = null;
	private String interfaceUrl = null;
	private static Encoding encoding = null;
	private String gp_external_path = null;
	private String gp_gpfdist_ip = null;
	private String gp_file_server_ip = null;
	private String gp_file_server_user_password = null;
	private String gp_file_server_user_name = null;
	private Integer gp_file_server_sftp_port = null;
	private Integer gp_gpfdist_port = null;

	public GpToFileThread(ThreadPool copy_pool, ThreadPool mask_pool,
			Users users, PostgreSQLProfile profile,
			PostgreSQLDatabase psqldb_source, PostgreSQLDatabase psqldb_target,
			TableTask tableTask, String databasecharacter, Task task,
			TablePaging paging, String gp_source_file_path,
			String interfaceUrl, String gp_external_path, String gp_gpfdist_ip,String gp_file_server_ip,
			String gp_file_server_user_password,
			String gp_file_server_user_name, Integer gp_file_server_sftp_port,
			Integer gp_gpfdist_port) {
		// this.copy_pool=copy_pool;
		this.mask_pool = mask_pool;
		this.users = users;
		this.profile = profile;//
		this.psqldb_source = psqldb_source;
		this.psqldb_target = psqldb_target;
		this.tableTask = tableTask;
		this.task = task;
		this.paging = paging;
		this.gp_source_file_path = gp_source_file_path;
		this.interfaceUrl = interfaceUrl;
		this.gp_external_path = gp_external_path;
		this.gp_file_server_ip=gp_file_server_ip;
		this.gp_gpfdist_ip = gp_gpfdist_ip;
		this.gp_file_server_user_password = gp_file_server_user_password;
		this.gp_file_server_user_name = gp_file_server_user_name;
		this.gp_file_server_sftp_port = gp_file_server_sftp_port;
		this.gp_gpfdist_port = gp_gpfdist_port;
	}

	/**
	 * 脱敏copy
	 * 
	 * @param gp_escape
	 * @return
	 */
	private String getMaskCopyCommand(String gp_escape) {
		StringBuilder contents = new StringBuilder();
		contents.append("COPY ");
		contents.append("(");
		contents.append(profile.getLoadTableSql());
		contents.append(")");
		contents.append(" TO STDOUT WITH DELIMITER '");
		contents.append(profile.getDelimiter());
		// contents.append("'");
		contents.append("' ESCAPE '");
		contents.append(gp_escape);
		contents.append("'");
		return contents.toString();
	}

	/***
	 * 迁移copy
	 * 
	 * @param gp_escape
	 * @return
	 */
	private String getTransferCopyCommand() {
		StringBuilder contents = new StringBuilder();
		contents.append("COPY ");
		contents.append("(");
		contents.append(profile.getLoadTableSql());
		contents.append(")");
		contents.append(" TO STDOUT WITH DELIMITER '");
		contents.append(profile.getDelimiter());
		contents.append("'");
		return contents.toString();
	}

	/**
	 * copy 多个文件 1G分割
	 * 
	 * @param copyManager
	 * @param sql
	 * @param to
	 * @param filePath
	 * @param block
	 * @return
	 * @throws SQLException
	 * @throws IOException
	 */
	private static long copyOut(CopyManager copyManager, final String sql,
			String filePath, Long block) throws SQLException, IOException {

		byte[] buf;
		CopyOut cp = copyManager.copyOut(sql);
		int i = 0;
		Long size = 0L;
		File file = new File(filePath);
		if (!file.exists()) {
			file.mkdirs();
		}
		Writer writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filePath + "tmp_" + (i++)), "UTF-8"));
		try {
			// 写一个文件
			if (block == null) {
				while ((buf = cp.readFromCopy()) != null) {
					writer.write(encoding.decode(buf));
				}
			} else {
				// 按文件的大小写入多个文件
				while ((buf = cp.readFromCopy()) != null) {
					size += buf.length;
					if (size >= block) {
						writer.flush();
						writer = new BufferedWriter(
								new OutputStreamWriter(new FileOutputStream(
										filePath + "tmp_" + (i++)), "UTF-8"));
						size = 0L;
					}
					writer.write(encoding.decode(buf));
				}
			}
			writer.flush();
			return cp.getHandledRowCount();
		} catch (IOException ioEX) {
			// if not handled this way the close call will hang, at least in 8.2
			logger.error(String.format(" [ %s ] 执行落文件时错误！", sql));
			ioEX.printStackTrace();
			if (cp.isActive()) {
				cp.cancelCopy();
			}
			try { // read until excausted or operation cancelled SQLException
				while ((buf = cp.readFromCopy()) != null) {
				}
			} catch (SQLException sqlEx) {
				logger.error(String.format(" [ %s ]执行落文件时错误！", sql));
				sqlEx.printStackTrace();
			} // typically after several kB
			throw ioEX;
		} finally { // see to it that we do not leave the connection locked
			if (cp.isActive()) {
				cp.cancelCopy();
			}
			writer.close();
		}
	}

	private void copyToLocal(Connection connection, TablePagingMapper tpm) {
		String copySql = null;
		Long file_sise = null;
		try {
			// 建立数据库连接
			CopyManager copyManager = new CopyManager((BaseConnection) connection);
			encoding = ((BaseConnection) connection).getEncoding();
			// 脱敏
			if ("MASKING".equals(tableTask.getBussineType())||"ZMASK".equals(tableTask.getBussineType())) {
				file_sise = Long.valueOf(ParamUtil.getParamValue("GP_SOURCE_SPLIT_FILE_SIZE")) * 1024 * 1024 * 1024;
				copySql = getMaskCopyCommand(StringEscapeUtils.unescapeJava(ParamUtil.getParamValue("GP_ESCAPE")));
			} else {
				// 迁移
				copySql = getTransferCopyCommand();
			}
			copyOut(copyManager, copySql, gp_source_file_path, file_sise);
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpm.updateUploadStatebyId("Y", paging.getId());
		} catch (SQLException e) {
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", copySql, 0, e.getMessage());
			tpm.updateUploadStatebyId("N", paging.getId());

		} catch (IOException e) {
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", copySql, 0, e.getMessage());
			tpm.updateUploadStatebyId("N", paging.getId());
		} finally {
			try {
				connection.close();
			} catch (SQLException e) {
				logger.error("关闭源连接异常！");
				e.printStackTrace();
			}
		}
	}

	private List<String> readDirectory(String dirPath) {
		List<String> list = new ArrayList<String>();

		File file = new File(dirPath);
		if (file.isDirectory()) {
			String[] filelist = file.list();
			for (int i = 0; i < filelist.length; i++) {
				String fileName = filelist[i].toString();
				File readfile = new File(dirPath + "/" + fileName);
				if (!readfile.isDirectory()) {
					list.add(fileName);
				}
			}

		}

		return list;

	}

	private String[] getTableColums(Connection connection,String tableOwner, String table) {
		
		String[] columns = null;
		String  sql="SELECT * FROM " +profile.getLoadTable()+ " ORDER BY random() LIMIT 1";
	//	String  sql="SELECT * FROM " + tableOwner+"."+table+ " ORDER BY random() LIMIT 1";
		try {
			PreparedStatement stat = connection.prepareStatement(sql);
			//PreparedStatement stat = connection.prepareStatement("SELECT * FROM " +table+ " ORDER BY random() LIMIT 1");
			ResultSet rs = stat.executeQuery();
			ResultSetMetaData rsmd = rs.getMetaData();
			int count = rsmd.getColumnCount();
			columns = new String[count];
			for (int i = 0; i < count; i++) {
				columns[i] = rsmd.getColumnName(i + 1);
			}
		} catch (SQLException e) {
			logger.error(String.format("执行sql[ %s ]异常,获取字段信息失败!", sql));
			Helper.insertTableErrorInf(task, tableTask, table, "", sql, 0,"获取字段信息异常:" + e.getMessage());
			e.printStackTrace();
			return null;
		} finally {
			try {
				connection.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		return columns;
	}
	private   boolean checkTableState(TableTask tableTask, Task task) {
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		// N 失败状态
		int num = tpMapper.getUploadStateByTableId(tableTask.getTaskId(),tableTask.getTableId());
		if (num == 0) {
			return true;
		} else {
			return false;
		}
	}
	public void run() {
		// 执行落文件前要再次检查空间
		GreenPlumHelper gpHelper = new GreenPlumHelper();
		gpHelper.checkDirectoryFreeSize();
		
		// 更新表状态为执行中
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		// 获取表的列
		String[] tableColums=null;
		try{
			
			 tableColums = getTableColums(psqldb_source.getGreenplumConnection(),tableTask.getTableOwner(),paging.getAttribute1());
			//获取表的列失败
			if(tableColums==null){
				tpm.updateUploadStatebyId("N", paging.getId());
			}else{
				logger.info(tableTask.getTableOwner() + "." + paging.getAttribute1()+ "开始落文件,落文件比较耗时...");
				long sql_start = System.currentTimeMillis();
				// 落文件到本地
				copyToLocal(psqldb_source.getGreenplumConnection(), tpm);
				long sql_end = System.currentTimeMillis();
				logger.info(tableTask.getTableOwner() + "." + paging.getAttribute1()+ " 落文件耗时:" + ((sql_end - sql_start) / 1000.0) + "s");
			}
			
		}catch(SQLException e){
			logger.error("Greenplum JDBC 获取连接,连接Greenplum数据仓库失败");
			e.printStackTrace();
			tpm.updateUploadStatebyId("N", paging.getId());
		}
		
		String external_file_path = gp_external_path + task.getTaskNo()+ File.separator + tableTask.getTableOwner() + File.separator+ paging.getAttribute1();
		List<String> list = this.readDirectory(gp_source_file_path);
		//落文件个数 
		AtomicInteger count=new AtomicInteger(list.size());
		logger.info("表 " + tableTask.getTableOwner() + "."+ paging.getAttribute1() + " 临时文件总共：" +count.get()+ " 个!");

		// 1.添加到分页表
		for (int i = 0; i < list.size(); i++) {

			String file_name = gp_source_file_path + list.get(i).toString();

			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(UUIDUtil.getUUID());
			tablePaging.setSeq(i + 1);
			tablePaging.setTableId(tableTask.getTableId());
			tablePaging.setTaskId(task.getId());
			tablePaging.setPagingType(2); // 2=读取源文件
			tablePaging.setQuerysql(file_name);
			tablePaging.setCreatedBy(users.getCreatedBy());
			tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
			tablePaging.setCreationDate(new Date());
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setAttribute1(paging.getAttribute1());// copy源表
			tablePaging.setAttribute2(paging.getAttribute2());// copy目标表
			tablePaging.setAttribute3(external_file_path);// 外部表文件路径
			tablePaging.setAttribute4(list.get(i).toString());//外部表文件名称
			tpm.insert(tablePaging);
		}
		//若list=0 可能落文件发生异常。例如该表无权限，就需要去修改表的状态
		if(list.size()==0){
			//所有的分区都落文件失败修改状态为失败
				if (checkTableState(tableTask, task)) {
					TableTask tableTask_end = new TableTask();
					tableTask_end.setTableId(tableTask.getTableId());
					tableTask_end.setStatus(5);
					tableTask_end.setEndDate(new Date());
					TableTaskManager.updateTableTask(tableTask_end);
				} 
		}
		// 脱敏 加入线程池
		List<TablePaging> paging_list = tpm.getTablePagingListById(tableTask.getTaskId(), tableTask.getTableId(), paging.getAttribute1(), 2);
		addTask: for (int j = 0; j < paging_list.size(); j++) {
			FileToGpManageThread fileToGPManageThread = new FileToGpManageThread(
					profile, psqldb_target, tableTask, task,
					paging_list.get(j), tableColums, interfaceUrl,
					gp_external_path, gp_gpfdist_ip,gp_file_server_ip,
					gp_file_server_user_password, gp_file_server_user_name,
					gp_file_server_sftp_port, gp_gpfdist_port,count);
			while (true) {
				if (this.mask_pool.IS_POOL_STOP) {
					logger.info("脱敏任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.mask_pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.mask_pool.addExecuteTask(fileToGPManageThread);
					logger.info("GP:" + tableTask.getTableOwner() + "."+ tableTask.getTableName() + "脱敏管理线程" + j+ "加入线程池..");
					break;
				}

			}
		}

	}

}