package com.hdfs.mask;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.log4j.Logger;
import beans.JavaClassReaderInterface;

import com.core.mask.TableTaskManager;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.HDFSUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * @author zcy hdfs脱敏线程 Jan 2, 2017 3:44:59 PM
 */
public class HdfsToHdfsThread implements Runnable {

	private static Logger logger = Logger.getLogger(HdfsToHdfsThread.class);

	private Task task = null;

	// 源信息
	private SourceTargetDef sourceDef = null;
	// 目标信息
	private SourceTargetDef targetDef = null;
	// 文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
	//private String fileHeader = null;
	// 文件分隔符
	//private String sourceFileSeparator = null;
	// 线程数
	private int thread_num = 0;
	// 源文件全路径
	//private String sourceFilePath = null;
	// 目标ID
//	private String targetId = null;
	//private String strFileCharacter = null;
//	private String fileName = null;
	// 列信息
	//private String cols = null;
	// 清空目标标识[清除目标：1清除；2不清除]
	//private int truncateTag;
	// 算法路径
	private String rulesPath = null;
	// 接口类路径
	private String interfaceUrl = null;
	// 目标文件分隔符
	//private String targetFileSeparator = null;

	//private String fileSuffix = null;// 源文件后缀
	// 目标文件后缀
	//private String target_fileSuffix = null;

	private TableTask tableTask = null;

	/**
	 * 
	 * @param thread_num            线程数
	 * @param sourceFilePath源文件全路径
	 * @param targetId目标ID
	 * @param selectSql查询sql
	 * @param insertSql插入sql
	 * @param                       fileHeader文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSeparator文件分隔符
	 * @param strFileCharacter文件字符集
	 * @param fileName文件名称
	 * @param rulesPath             算法目录
	 * @param rulesMap              敏感信息-算法<敏感信息id,算法名称>
	 * @param maskColsList脱敏列list
	 */

	public HdfsToHdfsThread(int thread_num, SourceTargetDef sourceDef, SourceTargetDef targetDef, Task task,
			String rulesPath, String interfaceUrl, TableTask tableTask) {

		this.thread_num = thread_num;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.task = task;
		this.rulesPath = rulesPath;
		this.interfaceUrl = interfaceUrl;
		this.tableTask = tableTask;
	}

	@Override
	public void run() {
		// 返回信息
		RetMsg retMsg = new RetMsg();
		// 帮助类
		Helper helper = new Helper();
		// 是否跳过脏数据
		//String skipDirtyData = this.tableTask.getSkipDirtyData();

		// 获取源分隔符,特殊处理下.
		String sourceFileSeparator = FileUtils.getFileSeparator(sourceDef.getFileSeparator());
		// 获取目标分割符,特殊处理下
		String targetFileSeparator = FileUtils.getFileSeparator(targetDef.getFileSeparator());

		String table_id = tableTask.getTableId();
		Long submitNumber = tableTask.getSubmitNumber();

		TableTaskManager.updateNullTableTaskEndDate(table_id);
		// 表任务状态设置称3执行中
		TableTaskManager.updateTableTaskStatus(table_id, 3);
		TableTaskManager.updateTableTaskStartDate(table_id, new Date());
		// 算法信息
		MaskingInfo maskingInfo = null;

		try {
			// 获取脱敏信息:算法及脱敏列
			maskingInfo = helper.getRuleAssigns(this.rulesPath, this.interfaceUrl, table_id);
		} catch (IOException e) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
			logger.error("retCode=9972;retMessage" + "获取算法信息异常:" + e.getMessage());
			updateTableTaskStatus(retMsg, tableTask);// 更新表任务状态
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取算法信息异常:" + e.getMessage());
			e.printStackTrace();
			return;
		}
		// 返回脱敏列
		List colList = (List) maskingInfo.getMaskCols();
		// 获取所有的算法
		JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();

		// 读取hdfs文件
		String sourceHDFSPath = "hdfs://" + sourceDef.getIpAddress() + ":" + sourceDef.getPortNumber()
				+ tableTask.getTableOwner() + tableTask.getTableName();
		// 目标地址
		String targetHDFSPath = "hdfs://" + targetDef.getIpAddress() + ":" + targetDef.getPortNumber()
				+ tableTask.getTargetTableOwner() + tableTask.getTargetTableName();

		Configuration sourceconf = HDFSUtils.getConfiguration(sourceDef.getUrl());
		Configuration targetConf = HDFSUtils.getConfiguration(targetDef.getUrl());
		FileSystem souceFs = null;
		FileSystem targetFs = null;
		FSDataInputStream hdfsInStream = null;
		InputStreamReader isr = null;
		BufferedReader reader = null;
		// 脱敏数量
		long num = 0L;
		// FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileHeader = sourceDef.getFileHeader();
		FSDataOutputStream hdfsOutStream = null;
		try {
			souceFs = FileSystem.get(URI.create(sourceHDFSPath), sourceconf, sourceDef.getDatabaseUser());
			targetFs = FileSystem.get(URI.create(targetHDFSPath), targetConf, targetDef.getDatabaseUser());
			hdfsInStream = souceFs.open(new Path(sourceHDFSPath));
			// 覆盖
			hdfsOutStream = targetFs.create(new Path(targetHDFSPath), true);
			String targetFileCharset = targetDef.getFileCharset();
			isr = new InputStreamReader(hdfsInStream, sourceDef.getFileCharset());
			reader = new BufferedReader(isr);
			String line = null;
			long start = System.currentTimeMillis();
			long rowIndex = 0L;

			if ("MASKING".equals(tableTask.getBussineType()) || "ZMASK".equals(tableTask.getBussineType())) {
				// 脱敏
				StringBuffer line_buffer = new StringBuffer();
				// 存放列名
				HashMap<Integer, String> filedMap = new HashMap<Integer, String>();
				
				while ((line = reader.readLine()) != null) {
					/*
					 * if(line.indexOf("\000\001")>=0){ line=line.replace("\000\001", ""); }
					 */
					num++;
					String[] columns = line.split(sourceFileSeparator, -1);
					// 判断是否有列表
					if (num == 1L) {
						if ("N".equals(fileHeader)) {
							for (int i = 0; i < columns.length; i++) {
								filedMap.put(i, columns[i]);
							}
							line_buffer.append(line+"\n");
							continue;
						} else if ("T".equals(fileHeader)) {
							for (int i = 0; i < columns.length; i++) {
								filedMap.put(i, "NAME" + (i + 1));
							}
						}
					}
					//脱敏列下标
					int index = -1;
					//脱敏
						for (int i = 0; i < columns.length; i++) {
							String column_value = columns[i];
							String column_name = filedMap.get(i);
							// 检查是否脱敏列
							index = colList.indexOf(column_name);
							if (index >= 0 && null != column_value && !"\\N".equals(column_value)) {
								column_value = clReader[index].encrypt(column_value);
							}
							if (i < columns.length - 1) {
								line_buffer.append(column_value + targetFileSeparator);
							} else {
								line_buffer.append(column_value);
							}
						}	
					
					line_buffer.append("\n");

					hdfsOutStream.write((line_buffer.toString()).getBytes(targetFileCharset));
					
					// 清空 line_buffer
					line_buffer.setLength(0);
					if (rowIndex++ == submitNumber) {
						rowIndex = 0;
						hdfsOutStream.flush();
					}
				}
			} else {
				// 迁移
				while ((line = reader.readLine()) != null) {

					hdfsOutStream.write((line + "\n").getBytes(targetFileCharset));
					if (rowIndex++ == submitNumber) {
						rowIndex = 0;
						hdfsOutStream.flush();
					}
					num++;
				}
			}
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("HDFS脱敏成功");
			logger.info(String.format("[%s]脱敏、迁移完成，耗时[%f]秒", sourceHDFSPath,
					(System.currentTimeMillis() - start) / 1000.0));
		} catch (Exception e) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("HDFS脱敏，异常" + e.getMessage());
			logger.error("retCode=9972;retMessage" + "HDFS脱敏，异常" + e.getMessage());
			e.printStackTrace();
		} finally {
			try {
				if (reader != null)
					reader.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
			try {
				if (isr != null)
					isr.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
			try {
				if (hdfsInStream != null)
					hdfsInStream.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
			try {
				if (hdfsOutStream != null)
					hdfsOutStream.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
			try {
				if (souceFs != null)
					souceFs.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
			try {
				if (targetFs != null)
					targetFs.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		tableTask.setTargetCount("T".equals(fileHeader)?num:(num-1));
		// 更新表任务状态
		updateTableTaskStatus(retMsg, tableTask);

	}

	/**
	 * 更新表任务状态
	 * 
	 * @param retMsg
	 */
	private void updateTableTaskStatus(RetMsg retMsg, TableTask tableTask) {
		Helper helper = new Helper();
		String retCode = retMsg.getRetCode();
		String retMessage = retMsg.getRetMessage();

		if ("0000".equals(retCode) || "0001".equals(retCode)) {
			tableTask.setStatus(4);
		} else {
			tableTask.setStatus(5);
		}

		tableTask.setRetmessage(retCode + ";" + retMessage);
		tableTask.setEndDate(new Date());

		helper.updateTableTask(tableTask);// 更新表状态
	}

}
