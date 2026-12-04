package com.greenplum.advancedMask;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PipedWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;

import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.log4j.Logger;
import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.scan.MaskingInfo;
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
 * 文件到管道流
 * 
 * @author tzl
 */
public class FileToGpThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(FileToPipelineThread.class);

	private PostgreSQLProfile profile;// 脱敏所需的信息
	private TableTask tableTask;// 表任务
	private Task task;
	private TablePaging paging;
	private String[] tableColums = null;
	private String interfaceUrl = null;
	private static final String TAB="_mask";
	private PostgreSQLDatabase psqldb_target;//目标库信息
	//private PipedWriter pipedWriter = null;
	
//	public PipedWriter getPipedWriter() {
//		pipedWriter = new PipedWriter();
//		return pipedWriter;
//	}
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
	public FileToGpThread(PostgreSQLProfile profile,PostgreSQLDatabase psqldb_target,
		    TableTask tableTask, Task task,
			TablePaging paging, String[] tableColums,
			String interfaceUrl) {
		this.profile = profile;//
		this.psqldb_target=psqldb_target;
		this.tableTask = tableTask;
		this.task = task;
		this.paging = paging;
		this.tableColums = tableColums;
		this.interfaceUrl = interfaceUrl;
	}


	@SuppressWarnings("unchecked")
	public void run() {
		BufferedInputStream bis = null;
		BufferedReader reader = null;
		BufferedWriter bw = null;
		FileInputStream fileInputStream = null;
		Connection connection =null;
		String maskFile=paging.getQuerysql()+TAB;
		long start=System.currentTimeMillis();
		String line = null;
		TablePagingMapper tpMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		try {
			// 获取所有的脱敏列
			Helper helper = new Helper();
			String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
			//获取转义字符
			String  GP_ESCAPE=StringEscapeUtils.unescapeJava(ParamUtil.getParamValue("GP_ESCAPE"));
			String replaceEscape=GP_ESCAPE+"\001";
			MaskingInfo maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl, tableTask.getTableId());
			
			List colNames = (List) maskingInfo.getMaskCols();// 返回脱敏列
			// 获取所有的算法
			JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();
			bis = new BufferedInputStream(new FileInputStream(new File(paging.getQuerysql())));
			bw=new BufferedWriter(new FileWriter(new File(maskFile)));
			reader = new BufferedReader(new InputStreamReader(bis, "UTF-8"),2 * 1024 * 1024);// 2M缓存
			StringBuffer line_buffer = new StringBuffer();
			int index = -1;
			int row=0;
			if ("MASKING".equals(tableTask.getBussineType())) {
				// 脱敏
				while ((line = reader.readLine()) != null) {
					if (line.indexOf(replaceEscape) >= 0) {
						line = line.replace(replaceEscape, "");
					}
					String[] columns = line.split(profile.getDelimiter(), -1);
					for (int i = 0; i < columns.length; i++) {
						String column_value = columns[i];
						if (column_value.contains("\\")) {
							column_value = column_value.replace("\\", "\\\\").replace("\\\\N", "\\N");
						}
						// 脱敏
						String column_name = tableColums[i];
						index = colNames.indexOf(column_name);// 检查是否脱敏列
						if (index >= 0 && null != column_value&& !"\\N".equals(column_value)) {
							column_value = clReader[index].encrypt(column_value);
						}
						if (i < columns.length - 1) {
							line_buffer.append(column_value	+ profile.getDelimiter());
						} else {
							line_buffer.append(column_value);
						}
					}
					bw.write(line_buffer.toString() + "\n");
					line_buffer.setLength(0);
					if (++row % 1000000 == 0) {
						long end = System.currentTimeMillis();
						bw.flush();
						logger.info(Thread.currentThread().getName() + " . "+ tableTask.getTargetTableName()+ " 脱敏 "+row+"万条记录的时间:"	+ (end - start) / 1000.0 + " s");
					}
				}
			}else{
				//迁移
				while ((line = reader.readLine()) != null) {
					// 需要转义\
					if (line.indexOf(replaceEscape) >= 0||line.contains("\\")) {
						line = line.replace(replaceEscape, "").replace("\\", "\\\\").replace("\\\\N", "\\N");
					}
					bw.write(line + "\n");
					if (++row % 1000000 == 0) {
						long end = System.currentTimeMillis();
						bw.flush();
						logger.info(Thread.currentThread().getName() + " . "+ tableTask.getTargetTableName()+ " 迁移 "+row+"万条记录的时间:"	+ (end - start) / 1000.0 + " s");
					}
				}
			}
			bw.flush();
			if (bw != null)
				bw.close();
			//文件开始上传
			logger.info(maskFile + "文件写入" + tableTask.getTableOwner()
			+ "." + tableTask.getTableName() );
			start=System.currentTimeMillis();
			long end=System.currentTimeMillis();
			connection = psqldb_target.getConnection();
			CopyManager copyManager = new CopyManager((BaseConnection) connection);
			fileInputStream = new FileInputStream(maskFile);
			copyManager.copyIn(getCopyCommand(), fileInputStream, 2 * 1024 * 1024);
			logger.info(maskFile + "文件写入完成：" + tableTask.getTableOwner()
					+ "." + tableTask.getTableName() + "共耗时：" + (end - start)
					/ 1000.0 + " 秒 !");
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpMapper.updateUploadStatebyId("Y", paging.getId());
		} catch (Exception e) {
			tpMapper.updateUploadStatebyId("N", paging.getId());
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
			e.printStackTrace();
		} finally {
			try {
				if (reader != null)
					reader.close();
				if (bw != null)
					bw.close();
				if (fileInputStream != null)
					fileInputStream.close();
				psqldb_target.closeConnection(connection);
			} catch (IOException e) {
				e.printStackTrace();
			}
			// 用于查看还有多少文件没有上传到GP中
			if (checkUploadStateState(tableTask, task, tpMapper)) {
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
			// 删除本地 落下来的文件
			GreenPlumHelper.deleteLocalFileByPath(paging.getQuerysql());
			// 删除本地 落下来的文件
			GreenPlumHelper.deleteLocalFileByPath(maskFile);
		}
	}

}