package com.postgresql.mask.copy.output;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PipedInputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.log4j.Logger;

import com.core.utils.Helper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

public class CopyInFile implements Runnable {

	Logger logger = Logger.getLogger(CopyInFile.class);
	
	// 数据库连接信息
	private final SourceTargetDef targetDef;

	// 数据库输入管道
	private final PipedInputStream pipedInputStream;

	private AtomicLong resultCount;

	private Task task;
	//文件路径
	private String path;
	
	private TableTask tableTask;

	private String databaseCharacter;
	
	public String getDatabaseCharacter() {
		return databaseCharacter;
	}

	public void setDatabaseCharacter(String databaseCharacter) {
		this.databaseCharacter = databaseCharacter;
	}

	public Task getTask() {
		return task;
	}
	
	public String getPath() {
		return path;
	}

	public void setPath(String path) {
		this.path = path;
	}

	public void setTask(Task task) {
		this.task = task;
	}

	public TableTask getTableTask() {
		return tableTask;
	}

	public void setTableTask(TableTask tableTask) {
		this.tableTask = tableTask;
	}
	
	/**
	 * 构造函数
	 * 
	 * @param targetDef
	 *            目标文件信息
	 * @param pipedInputStream
	 *            导入管道流
	 * @param resultCount
	 *            返回导入条数, 成功为导入条数, 失败为－1。
	 */
	public CopyInFile(SourceTargetDef targetDef,
			PipedInputStream pipedInputStream, AtomicLong resultCount) {
		this.targetDef = targetDef;
		this.pipedInputStream = pipedInputStream;
		this.resultCount = resultCount;
	}

	/**
	 * 导入线程。
	 */
	@Override
	public void run() {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss.SSS");
		logger.info(">>>>>>>>>>>>>>>>开始写入到文件 : " + sdf.format(new Date()));
		BufferedReader bufferedReader = null;
		BufferedWriter bw = null;
		try {
			long count = 0l;
			bufferedReader = new BufferedReader(new InputStreamReader(pipedInputStream,this.databaseCharacter));
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(path+File.separator+tableTask.getTableName()+targetDef.getFileSuffix(),true),this.databaseCharacter));
			String line = null;
			while ((line = bufferedReader.readLine()) != null) {
				count++;
				bw.write(line);
				bw.newLine();
			}
			resultCount.set(count);
			logger.info(">>>>>>>>>>>>导入结束 :" + sdf.format(new Date())
					+ ">>>>>>导入总量 :" + count);
		} catch (Exception e) {
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e
					.getMessage());
			resultCount.set(-1l);
			e.printStackTrace();
		} finally {
			try {
				if (null != bw) {
					bw.close();
				}
				if (null != bufferedReader) {
					bufferedReader.close();
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
}
