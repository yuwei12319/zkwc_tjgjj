package com.greenplum.advancedMask;

import java.io.IOException;
import java.io.PipedReader;
import java.io.PipedWriter;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * GP 文件到数据库管理线程
 * 
 * @author tzl
 */
public class FileToGpManageThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(FileToGpManageThread.class);

	private PostgreSQLProfile profile;// 脱敏所需的信息
	private PostgreSQLDatabase psqldb_target;// 目标库信息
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

	public FileToGpManageThread(PostgreSQLProfile profile,
			PostgreSQLDatabase psqldb_target, TableTask tableTask, Task task,
			TablePaging paging, String[] tableColums, String interfaceUrl) {
		this.profile = profile;//
		this.psqldb_target = psqldb_target;
		this.tableTask = tableTask;
		this.task = task;
		this.paging = paging;
		this.tableColums = tableColums;
		this.interfaceUrl = interfaceUrl;
	}

	public void run() {
		//连接管道流
		FileToPipelineThread fileToPipelineThread = new FileToPipelineThread(
				profile, tableTask, task, paging, tableColums,
				interfaceUrl);
		PipedWriter pos = fileToPipelineThread.getPipedWriter();
		PipelineToGpThread pipelineToGpThread = new PipelineToGpThread(profile,
				psqldb_target, tableTask, task, paging);
		PipedReader pis = pipelineToGpThread.getPipedReader();
		try {
			pos.connect(pis);
			Thread fileToPipethread = new Thread(fileToPipelineThread);
			fileToPipethread.start();
			Thread pipeToGPthread = new Thread(pipelineToGpThread);
			pipeToGPthread.start();
			fileToPipethread.join();
			pipeToGPthread.join();
		} catch (IOException e1) {
			e1.printStackTrace();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}

}