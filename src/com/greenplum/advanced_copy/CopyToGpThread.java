package com.greenplum.advanced_copy;

import java.io.IOException;
import java.io.PipedReader;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;

import org.apache.log4j.Logger;
import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.utils.GreenPlumHelper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * gp脱敏线程
 * 
 * @author tzl
 */
public class CopyToGpThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(FileToGpThread.class);

	private PostgreSQLProfile profile;// 脱敏所需的信息
	private PostgreSQLDatabase psqldb_target;// 目标库信息
	private TableTask tableTask;// 表任务
	// private String databasecharacter;//数据库字符集
	private Task task;
	private TablePaging paging;
	private PipedReader pipedReader = null;

	public PipedReader getPipedReader() {
		pipedReader = new PipedReader();
		return pipedReader;
	}

	public CopyToGpThread(PostgreSQLProfile profile,
			PostgreSQLDatabase psqldb_target, TableTask tableTask, Task task,
			TablePaging paging, String[] tableColums,
			String interfaceUrl) {
		this.profile = profile;//
		this.psqldb_target = psqldb_target;
		this.tableTask = tableTask;
		this.task = task;
		this.paging = paging;
	}

	private String getCopyCommand() {
		StringBuilder contents = new StringBuilder(500);
		contents.append("COPY ");
		contents.append(profile.getTargetTable());
		contents.append(" FROM STDIN WITH DELIMITER '");
		contents.append(profile.getDelimiter());
		contents.append("'");
		//记录错误行数到表，记录的不是表数据，是行数。需要自己创建
		if (null!= profile.getErrorTable()&& !"".equals(profile.getErrorTable())) {
			contents.append(" LOG ERRORS INTO ");
			contents.append(profile.getErrorTable());
		}
		contents.append(" SEGMENT REJECT LIMIT ");
		contents.append(profile.getSkipRowCount());
		contents.append(" ROWS");
		logger.info(">>>>>>>>>导入sql : "+contents.toString());
		return contents.toString();
	}

	private boolean checkUploadStateState(TableTask tableTask, Task task,
			TablePagingMapper tpm) {

		int num = tpm.getUploadState(tableTask.getTaskId(), tableTask
				.getTableId());

		logger.info("<" + tableTask.getTableName() + "> 剩余" + num+ " 个文件没有上传!");
		if (num == 0) {
			TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
			logger.info("<" + task.getTaskName() + " : "
					+ tableTask.getTargetTableOwner() + "."
					+ tableTask.getTargetTableName() + ">已经上传到GP!");
			return true;
		} else {
			return false;
		}
	}

	private boolean checkTableState(TableTask tableTask, Task task,
			TablePagingMapper tpm) {
		// N 失败状态
		int num = tpm.getUploadStateByuploadSate(tableTask.getTaskId(), tableTask.getTableId(),"N");
		if (num == 0) {
			return true;
		} else {
			return false;
		}
	}
	private void updateTargetTableNum() {
		long targetNum = 0L;
		String query = "select count(1) from \""
				+ tableTask.getTargetTableOwner() + "\".\""
				+ tableTask.getTargetTableName() + "\"";
		try {
			targetNum = DBUtils
					.queryCount(query, psqldb_target.getConnection());
		} catch (SQLException e) {
			e.printStackTrace();
		}
		logger.info(tableTask.getTableOwner() + "." + tableTask.getTableName()
				+ " 脱敏入库： " + targetNum);
		TableTaskManager.updateTableTargetCount(tableTask.getTableId(),
				targetNum);
	}
	/***
	 *  设置客户端编码格式为UTF-8
	 * @param con
	 * @throws SQLException
	 */
	private  void setClientEncoding(Connection target_conn) throws SQLException {
		Statement target_st = target_conn.createStatement();
		String sql = "set client_encoding=UTF8";
		target_st.execute(sql);
	}
	
	public void run() {
		long start = System.currentTimeMillis();
		Connection connection = psqldb_target.getConnection();
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		try {
			CopyManager copyManager = new CopyManager((BaseConnection) connection);
			//logger.info( tableTask.getTableOwner()+ "." + tableTask.getTableName()+"目标客户端编码格式为："+((BaseConnection) connection).getEncoding());
			copyManager.copyIn(getCopyCommand(), pipedReader, 2 * 1024 * 1024);
			long end = System.currentTimeMillis();
			logger.info(paging.getQuerysql() + "文件写入" + tableTask.getTableOwner()
					+ "." + tableTask.getTableName() + "共耗时：" + (end - start)
					/ 1000.0 + " 秒 !");
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", paging.getId());
		}catch (Exception e) {
			tpMapper.updateUploadStatebyId("N", paging.getId());
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
			e.printStackTrace();
		} finally {
			
			// 用于查看还有多少文件没有上传到HDFS中
			if (checkUploadStateState(tableTask, task, tpMapper)) {
				// 更新目标表数量
				if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("GP_COUNT_TARGET_NUM"))) {
					updateTargetTableNum();
				}
				// 跟新表状态
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(tableTask.getTableId());
				if(checkTableState(tableTask, task, tpMapper)){
					tableTask_end.setStatus(4);
				}else{
					tableTask_end.setStatus(5);
				}
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
			}
			
			psqldb_target.closeConnection(connection);
			try {
				pipedReader.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
			// 删除本地 落下来的文件
			 GreenPlumHelper.deleteLocalFileByPath(paging.getQuerysql());
		}

	}

}