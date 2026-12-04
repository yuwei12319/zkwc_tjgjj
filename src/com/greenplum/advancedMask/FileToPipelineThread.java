package com.greenplum.advancedMask;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PipedWriter;
import java.util.List;

import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.utils.GreenPlumHelper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

/**
 * 文件到管道流
 * 
 * @author tzl
 */
public class FileToPipelineThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(FileToPipelineThread.class);

	private PostgreSQLProfile profile;// 脱敏所需的信息
	private TableTask tableTask;// 表任务
	private Task task;
	private TablePaging paging;
	private String[] tableColums = null;
	private String interfaceUrl = null;
	private PipedWriter pipedWriter = null;
	
	public PipedWriter getPipedWriter() {
		pipedWriter = new PipedWriter();
		return pipedWriter;
	}

	public FileToPipelineThread(PostgreSQLProfile profile,
		    TableTask tableTask, Task task,
			TablePaging paging, String[] tableColums,
			String interfaceUrl) {
		this.profile = profile;//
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
		long start=System.currentTimeMillis();
		String line = null;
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
					pipedWriter.write(line_buffer.toString() + "\n");
					line_buffer.setLength(0);
					if (++row % 1000000 == 0) {
						long end = System.currentTimeMillis();
						logger.info(Thread.currentThread().getName() + " . "+ tableTask.getTargetTableName()+ " 脱敏 100万条记录的时间:"	+ (end - start) / 1000.0 + " s");
					}
				}
			}else{
				//迁移
				while ((line = reader.readLine()) != null) {
					// 需要转义\
					if (line.indexOf(replaceEscape) >= 0||line.contains("\\")) {
						line = line.replace(replaceEscape, "").replace("\\", "\\\\").replace("\\\\N", "\\N");
					}
					pipedWriter.write(line + "\n");
					if (++row % 1000000 == 0) {
						long end = System.currentTimeMillis();
						logger.info(Thread.currentThread().getName() + " . "+ tableTask.getTargetTableName()+ " 迁移 100万条记录的时间:"	+ (end - start) / 1000.0 + " s");
					}
				}
			}
		} catch (Exception e) {
			super.updateTablePagingStatus(paging.getId(), 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
			e.printStackTrace();
		} finally {
			try {
				reader.close();
				pipedWriter.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
			// 删除本地 落下来的文件
			GreenPlumHelper.deleteLocalFileByPath(paging.getQuerysql());
		}
	}

}