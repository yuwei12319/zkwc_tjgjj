package com.greenplum.gpfdist;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.log4j.Logger;
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.utils.JSchUtils;
import com.jcraft.jsch.JSchException;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * GP 文件到数据库管理线程
 * 
 * @author tzl
 */
public class FileToGpManageThread extends DbToDbThread implements Runnable {

	private static Logger logger = Logger.getLogger(FileToGpManageThread.class);

	private PostgreSQLProfile profile;// 脱敏所需的信息
	private PostgreSQLDatabase psqldb_target;// 目标库信息
	private TableTask tableTask;// 表任务
	private Task task;
	private TablePaging paging;
	private String[] tableColums = null;
	private String interfaceUrl = null;
	private String gp_external_path = null;
	private String gp_gpfdist_ip = null;
	private String gp_file_server_ip=null;
	private String gp_file_server_user_password = null;
	private String gp_file_server_user_name = null;
	private Integer gp_file_server_sftp_port = null;
	private Integer gp_gpfdist_port = null;
	private AtomicInteger count=null; //剩余文件上传个数
	private static final String EXTERNAL_TABLE_PREFIX = "external_";
	//private  AtomicBoolean bCheckFlag = new AtomicBoolean(true);
	public FileToGpManageThread(PostgreSQLProfile profile,
			PostgreSQLDatabase psqldb_target, TableTask tableTask, Task task,
			TablePaging paging, String[] tableColums, String interfaceUrl,
			String gp_external_path, String gp_gpfdist_ip,String gp_file_server_ip,
			String gp_file_server_user_password,
			String gp_file_server_user_name, Integer gp_file_server_sftp_port,
			Integer gp_gpfdist_port,AtomicInteger count) {
		this.profile = profile;
		this.psqldb_target = psqldb_target;
		this.tableTask = tableTask;
		this.task = task;
		this.paging = paging;
		this.tableColums = tableColums;
		this.interfaceUrl = interfaceUrl;
		this.gp_external_path = gp_external_path;
		this.gp_gpfdist_ip = gp_gpfdist_ip;
		this.gp_file_server_ip=gp_file_server_ip;
		this.gp_file_server_user_password = gp_file_server_user_password;
		this.gp_file_server_user_name = gp_file_server_user_name;
		this.gp_file_server_sftp_port = gp_file_server_sftp_port;
		this.gp_gpfdist_port = gp_gpfdist_port;
		this.count=count;
	}
	/**
	 * 创建外部表
	 * 
	 * @param targetConn
	 * @param sql_create
	 * @throws SQLException
	 */
	private void createExternalTable(Connection targetConn, String sql_create)
			throws SQLException {
		Statement st_target_create = targetConn.createStatement();
		logger.info("创建外部表SQL:" + sql_create);
		st_target_create.execute(sql_create);
		st_target_create.close();
	}

	/**
	 * insert into 到目标表
	 * 
	 * @param targetConn
	 * @param sql_insert
	 * @throws SQLException
	 */
	private void insertTargetTable(Connection targetConn) throws SQLException {
		Statement st_target_create = targetConn.createStatement();
		StringBuilder sql_insert = new StringBuilder();
		sql_insert.append("Insert INTO \"")
				  .append(tableTask.getTargetTableOwner())
				  .append("\".\"")
				  .append(paging.getAttribute1())
				  .append("\" SELECT * FROM \"")
				  .append(tableTask.getTargetTableOwner())
				  .append("\".\"").append(EXTERNAL_TABLE_PREFIX)
				  .append(paging.getAttribute1())
				  .append("\"");
		logger.info("外部表 insert into 到目标表 SQL:" + sql_insert);
		st_target_create.execute(sql_insert.toString());
		st_target_create.close();
	}

	/**
	 * 删除目标表
	 * 
	 * @param targetConn
	 * @param sql_drop
	 */
	private void dropExternalTable(Connection targetConn) throws SQLException {
		StringBuilder sql_ext_drop = new StringBuilder();
		sql_ext_drop.append("DROP EXTERNAL TABLE  IF EXISTS\"")
		    		.append(tableTask.getTargetTableOwner())
		    		.append("\".\"")
		    		.append(EXTERNAL_TABLE_PREFIX)
		    		.append(paging.getAttribute1())// 目标库表名（分区表表名）
		    		.append("\"");
		Statement st_target_create = targetConn.createStatement();
		logger.info("删除外部表SQL:" + sql_ext_drop);
		st_target_create.execute(sql_ext_drop.toString());
		st_target_create.close();
	}

	/**
	 * 获取创建外部表的SQL语句
	 * 
	 * @param gpfdistAddr
	 * @param gp_escape
	 * @return
	 */
	private String getCreateExternalTableSql(String gpfdistAddr,
			String gp_escape) {
		StringBuilder sql_ext_create = new StringBuilder();
		String sql = tableTask.getCreateTableSql();
		int endIndex = sql.indexOf("with(") != -1 ? sql.indexOf("with(") : sql.indexOf("Distributed");
		sql = sql.substring(sql.indexOf("("), endIndex);
		sql_ext_create.append("CREATE EXTERNAL TABLE \"")
					  .append(tableTask.getTargetTableOwner())
					  .append("\".\"")
					  .append(EXTERNAL_TABLE_PREFIX)// 外部表前缀
					  .append(paging.getAttribute1())// 目标库表名（分区表表名）
					  .append("\" ")
					  .append(sql)
					  .append(" Location('gpfdist://")
					  .append(gpfdistAddr)
					  .append("') ");
		if ("MASKING".equals(tableTask.getBussineType())||"ZMASK".equals(tableTask.getBussineType())) {
			sql_ext_create.append("FORMAT 'TEXT'(DELIMITER AS E'\\001' NULL as E'\\\\N' ESCAPE E'")
						  .append(gp_escape)
					      .append("')");
		} else {
			sql_ext_create.append("FORMAT 'TEXT'(DELIMITER AS E'\\001'  NULL as E'\\\\N')");
		}
		sql_ext_create.append(" Encoding 'UTF-8'")
					  .append(" LOG ERRORS INTO  public.external_mask_err SEGMENT REJECT LIMIT ")
					  .append(10)
					  .append(" rows;");
		return sql_ext_create.toString();
	}

	/**
	 * 获取fdist地址
	 * 
	 * @param port
	 * @return
	 * @throws UnknownHostException
	 */
	private String gpfdistLocation(String gp_gpfdist_ip, int gp_gpfdist_port,
			String gp_external_path) throws UnknownHostException {
		// Attribute3脱敏后文件的路径
		String path = paging.getAttribute3().substring(gp_external_path.length());
		String gpfdistLocation = gp_gpfdist_ip + ":" + gp_gpfdist_port + "/"+ path;
		return gpfdistLocation;
	}

	private   boolean checkUploadStateState(TableTask tableTask, Task task,
			TablePagingMapper tpm) {
		int num = tpm.getUploadState(tableTask.getTaskId(), tableTask.getTableId());
		//logger.info("<" + tableTask.getTableName() + "> 剩余" + num+ " 个文件没有上传!");
		if (num == 0) {
			TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
			logger.info("<" + task.getTaskName() + " : "+ tableTask.getTargetTableOwner() + "."+ tableTask.getTargetTableName() + ">已经上传到GP!");
			return true;
		} else {
			return false;
		}
	}

	private void updateTargetTableNum() {
		long targetNum = 0L;
		long start=System.currentTimeMillis();
		String query = "select count(1) from \""
				+ tableTask.getTargetTableOwner() + "\".\""
				+ tableTask.getTargetTableName() + "\"";
		Connection target_conn=null;
		try {
			target_conn=psqldb_target.getGreenplumConnection();
			targetNum = DBUtils.queryCount(query,target_conn );
		} catch (SQLException e) {
			logger.error(tableTask.getTableOwner() + "." + tableTask.getTableName()+ " 跟新目标表数量失败！ ");
			e.printStackTrace();
		}finally{
			psqldb_target.closeConnection(target_conn);
		}
		logger.info(tableTask.getTableOwner() + "." + tableTask.getTableName()+ " 脱敏入库： " + targetNum +"，  统计目标库数量耗时："+(System.currentTimeMillis()-start)/1000.0+" 秒 ");
		TableTaskManager.updateTableTargetCountByTableId(tableTask.getTableId(),targetNum);
	}

	private   boolean checkTableState(TableTask tableTask, Task task,
			TablePagingMapper tpm) {
		// N 失败状态
		int num = tpm.getUploadStateByuploadSate(tableTask.getTaskId(),tableTask.getTableId(), "N");
		if (num == 0) {
			return true;
		} else {
			return false;
		}
	}
	public void run() {
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		//脱敏、子集脱敏
		if ("MASKING".equals(tableTask.getBussineType())||"ZMASK".equals(tableTask.getBussineType())) {
		// 连接管道流
			PipedOutputStream pos =null;
			PipedInputStream pis =null;
		try {
			//文件脱敏到管道流
			FileToPipelineMaskThread posTarget = new FileToPipelineMaskThread(profile, tableTask, task, paging, tableColums,interfaceUrl);
			//管道流中文件写入到文件服务器
			PipelineToExtTableMaskThread pisTarget = new PipelineToExtTableMaskThread(
					tableTask, task, paging,tpMapper, gp_file_server_ip,
					gp_file_server_user_password, gp_file_server_user_name,
					gp_file_server_sftp_port);
			
			pos = posTarget.getPipedOutputStream();
			pis = pisTarget.getPipedInputStream();
			pos.connect(pis);
			Thread posThread = new Thread(posTarget);
			posThread.start();
			Thread pisThread = new Thread(pisTarget);
			pisThread.start();
			posThread.join();
			pisThread.join();
		} catch (Exception e) {
			super.updateTablePagingStatus(paging.getId(), 3);// 3 状态失败
			tpMapper.updateUploadStatebyId("N", paging.getId());
			Helper.insertTableErrorInf(task, tableTask, tableTask.getTableName(), "", "", 0, e.getMessage());
			e.printStackTrace();
		} finally {
			try {
				pos.close();
				pis.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}else{
		//迁移
		FileToExtTableTransferTask transferTask = new FileToExtTableTransferTask(
				 tableTask, task, paging, tpMapper,gp_file_server_ip,
				gp_file_server_user_password, gp_file_server_user_name,
				gp_file_server_sftp_port);
		transferTask.transfertoExtTable();
	}
		
	//	int remNum = tpMapper.getRemainingMaskFilesNum(tableTask.getTaskId(),tableTask.getTableId(), paging.getAttribute1());
		int remNum=count.decrementAndGet();
		logger.info(tableTask.getTargetTableOwner()+"."+paging.getAttribute1()+" 剩余"+remNum +"没有上传到文件服务器!");
		//0代表：表的分区所有的文件都上传到文件服务器
		if (remNum == 0) {
			// 获取创建外部表sql语句
			String GP_ESCAPE = ParamUtil.getParamValue("GP_ESCAPE");
			Connection target_conn=null;
			try {
				target_conn= psqldb_target.getGreenplumConnection();
				String gpfdistLocation = gpfdistLocation(gp_gpfdist_ip,gp_gpfdist_port, gp_external_path);
				// 获取外部表语句
				String sql_create = getCreateExternalTableSql(gpfdistLocation,GP_ESCAPE);
				// 删除外部表
				dropExternalTable(target_conn);
				// 创建外部表
				createExternalTable(target_conn, sql_create);
				long start = System.currentTimeMillis();
				// insert into 到正式表
				insertTargetTable(target_conn);
				logger.info(tableTask.getTargetTableOwner() + "."+ paging.getAttribute1() + " INSERT INTO "+ (System.currentTimeMillis() - start) / 1000.0+ " 秒 ");
				// 删除外部表
				dropExternalTable(target_conn);
				// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
				//此操作，在多线程下容易造成死锁。
				//tpMapper.updateUploadStatebyTableId("Y", tableTask.getTaskId(),tableTask.getTableId(), paging.getAttribute1());

			} catch (Exception e) {
				e.printStackTrace();
				//此操作，在多线程下容易造成死锁。
				//tpMapper.updateUploadStatebyTableId("N", tableTask.getTaskId(),tableTask.getTableId(), paging.getAttribute1());
				tpMapper.updateUploadStatebyId("N", paging.getId());
				Helper.insertTableErrorInf(task, tableTask, paging.getAttribute1(), "", "", 0, e.getMessage());
			} finally {
				// 删除文件服务器的文件
				if(null!=target_conn){
					psqldb_target.closeConnection(target_conn);
				}
				try {
					JSchUtils jSchUtils = new JSchUtils(gp_file_server_user_name,gp_file_server_user_password, gp_file_server_ip,gp_file_server_sftp_port);
					jSchUtils.rm(paging.getAttribute3());
					logger.info(paging.getAttribute3()+" 删除文件服务器文件成功！");
					jSchUtils.close();
				} catch (JSchException e) {
					e.printStackTrace();
				} 
				// 判断表是否脱敏完成 统计目标表，修改表任务状态
				// 用于查看还有多少文件没有上传到gpfdist中
				if (checkUploadStateState(tableTask, task, tpMapper)) {
					//bCheckFlag.getAndSet(false);
					// 更新目标表数量
					if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("GP_COUNT_TARGET_NUM"))) {
						updateTargetTableNum();
					}
					// 跟新表状态
					TableTask tableTask_end = new TableTask();
					tableTask_end.setTableId(tableTask.getTableId());
					if (checkTableState(tableTask, task, tpMapper)) {
						tableTask_end.setStatus(4);
					} else {
						tableTask_end.setStatus(5);
					}
					tableTask_end.setEndDate(new Date());
					TableTaskManager.updateTableTask(tableTask_end);
				}
			}
		}
	}
}