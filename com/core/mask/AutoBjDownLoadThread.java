package com.core.mask;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.apache.log4j.Logger;
import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.SpringUtil;
/**
 * oracle to file execute thread
 * @author zhangxiaoshan
 *
 */
public class AutoBjDownLoadThread extends DbtoFileThread implements Runnable{

	Logger logger = Logger.getLogger(AutoBjDownLoadThread.class);
	ThreadPool pool=null;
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
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	String databasecharacter=null;
	
	int pagingNumber=0;
	int logFlag=0;
	File file;
	String delimiter = null;//分隔字符
	List<String> writeToDeskList = new ArrayList<String>();
	
	boolean whetherCreateColumnName = false;
	//获取MS脱敏方式参数
	String dealModel = null;//脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	
	String DBCharset;
	
	
	//同表多次脱敏区别标识
	String configIdMs = null;
	
	public AutoBjDownLoadThread(String dsdcode) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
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
		this.databasecharacter=databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		this.dealModel = dealModel;
		this.configIdMs = configIdMs;
	}
	@SuppressWarnings("unused")
	public void run() {
		//1.导入excel导数单
		logger.info("开始导入导数单！");
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		//1.1.创建手工配置(多个)
		logger.info("开始创建手工配置！");
		try {
			/**
			 * 用户ID
			 * excels
			 * 
			 */
			
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		//1.2.导入excel到手工配置
		logger.info("开始导入excel到手工配置！");
		//2.脱敏任务执行
		
		//2.1后台自动创建文件目标，自动新建目标路径
		logger.info("开始脱敏任务执行！");
		//2.2创建脱敏任务
		logger.info("开始创建脱敏任务！");
		//2.3任务预处理
		logger.info("开始任务预处理！");
		//2.4执行任务
		logger.info("开始执行任务！");
		//2.5实时响应脱敏进度。
		logger.info("实时响应脱敏进度！");
		//2.6任务脱敏完成，自动跳转到复核节点
		logger.info("任务脱敏完成，自动跳转到复核节点！");
		
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	
	}
	
}
