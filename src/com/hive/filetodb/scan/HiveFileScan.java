package com.hive.filetodb.scan;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import com.core.pool.ThreadPool;
import com.core.scan.AbstractScanTask;
import com.core.scan.ScanTaskManager;
import com.core.scan.ScanUtil;
import com.core.utils.FileUtils;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.file.scan.FileScanThread;
import com.hive.filetodb.pretreatment.HdpFileToHivePreThread;
import com.hive.utils.HiveFileUtils;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

/**
 * @author lh
 * 
 *         2017-8-10
 */

public class HiveFileScan extends AbstractScanTask {

	private static Logger logger = Logger.getLogger(HiveFileScan.class);

	private ThreadPool scanThreadPool = null;

	private ScanTask scanTask;

	private Users users;

	private SourceTargetDef sourceTargetDef;

	private ScanTaskMapper scanTaskDm = (ScanTaskMapper) SpringUtil
			.getBean("scanTaskMapper");
	private ScanUtil scanUtil = new ScanUtil();

	// ScanThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class

	public HiveFileScan(ThreadPool pool, ScanTask task, Users user,
			SourceTargetDef sourceTargetDef) {

		logger.debug(">>sourceTargetDef.getFileSeparator()::::"
				+ sourceTargetDef.getFileSeparator());

		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}

	public void run() {
		logger.info("文件扫描开始！！");

		RetMsg retMsg = gotoScan(this.scanTask, this.users,
				this.sourceTargetDef, "FILE", this.scanThreadPool);

		// String retCode = (String) retMap.get("retCode");
		// String retMessage = (String) retMap.get("retMessage");

		logger.info("文件扫描结束！！结果：" + retMsg.getRetCode() + ";"
				+ retMsg.getRetMessage());
		 UbLogUtils.insertUbLog(users,String.format("HIVETOFILE[%s],结果[%s];[%s]",scanTask.getScanTaskName(),retMsg.getRetCode(), retMsg.getRetMessage()));

	}

	/**
	 * 去扫描
	 * 
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @param mediaType
	 *            DB数据库 FILE文件
	 * @return
	 */
	protected RetMsg gotoScan(ScanTask scanTask, Users users,
			SourceTargetDef sourceTargetDef, String mediaType,
			ThreadPool scanThreadPool) {

		scanTaskDm.updateNullScanTaskEndDate(scanTask.getScanTaskId());

		RetMsg retMsg = new RetMsg();

		int businessType = scanTask.getBusinessType();// 扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描;4全表扫描;5全表匹配;6部分数据匹配率

		if (mediaType.equals("FILE")
				&& (businessType == 2 || businessType == 3)) {// 文件
			retMsg.setRetCode("9999");
			retMsg.setRetMessage("不支持文件列名扫描");

			// return retMsg;
		} else if (mediaType.equals("FILE")
				&& (businessType == 4 || businessType == 5)) {// 文件
			retMsg.setRetCode("9999");
			retMsg.setRetMessage("不支持文件全表扫描");

			// return retMsg;
		} else if (mediaType.equals("FILE") && businessType != 2
				&& businessType != 3) {

			retMsg = this.goFileScan(scanTask, users, sourceTargetDef,
					scanThreadPool);
		}/*
		 * else if(mediaType.equals("DB")){//数据库 retMsg =
		 * goDBScan(scanTask,users,sourceTargetDef,scanThreadPool); }
		 */
		String retCode = retMsg.getRetCode();
		String retMessage = retMsg.getRetMessage();
		// 状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用,9完成
		if (retCode.equals("0000") || retCode.equals("0001")) {
			scanTask.setStatus(3);
		} else {
			scanTask.setStatus(2);
		}
		scanTask.setEndDate(new Date());
		scanTask.setLastUpdateDate(new Date());
		scanTask.setLastUpdatedBy(users.getUserId());
		scanTask.setRetmessage(retMessage);
		scanTask.setCompleteTotal(1);

		scanTaskDm.updateByPrimaryKeySelective(scanTask);

		ScanTaskMapper tm = (ScanTaskMapper) SpringUtil
				.getBean("scanTaskMapper");
		// ====更新操作日志============
		try {
			ScanTask ts = tm.selectByPrimaryKey(scanTask.getScanTaskId());
			TaskHis th = TaskHisUtil.scanTaskTotaskHis(ts);
			th.setId(ts.getScanTaskHisId());
			th.setStatus(scanTask.getStatus());
			th.setSumTotal(scanTask.getSumTotal());
			th.setCompleteTotal(scanTask.getCompleteTotal());
			TaskHisUtil.update(th);

		} catch (Exception e) {
			e.printStackTrace();
			logger.info("<" + scanTask.getScanTaskName() + "> 插入表任务操作日志失败");
		}
		// =========end============

		try {// 排出不脱敏列
			if (mediaType.equals("DB")) {

				plugin.util.Helper helper = new plugin.util.Helper();
				helper.updateScanstatus(scanTask);
			}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return retMsg;
	}

	/**
	 * 去扫描文件
	 * 
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @return
	 */
	@SuppressWarnings("null")
	protected RetMsg goFileScan(ScanTask scanTask, Users users,SourceTargetDef sourceTargetDef, ThreadPool scanThreadPool) {
		RetMsg retMsg = new RetMsg();

		String templateId = scanTask.getTemplateId();// 模版id
		long scanCount = scanTask.getScanCount();// 扫描数量
		int scanNumber = scanTask.getScanNumber();// 匹配数
		int scanRate = scanTask.getScanRate();// 匹配率
		String scanTaskId = scanTask.getScanTaskId();// 扫描任务ID
		int scanWay = scanTask.getScanWay();// 扫描任务ID
		// -------------------------------------------------------------
		String filePath = StringUtils.getNewFilePath(sourceTargetDef
				.getFilePath());// 文件目录
		String strFileCharacter = sourceTargetDef.getFileCharset();// 文件字符集
		String splitTag = sourceTargetDef.getFileSeparator();// 文件分隔符

		logger.debug(">>splitTag==:" + splitTag);
		String fileHeader = sourceTargetDef.getFileHeader();// FILE_HEADER
															// Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileSuffix = sourceTargetDef.getFileSuffix();// FILE_SUFFIX 文件后缀

		// int scan_way = 1;//'扫描方式 1:全量；2:增量。',
		// int scan_type = 1;//'扫描类型：1:数据库；2:文件',

		Map<String, String> comMap = new HashMap<String, String>();

		logger.info("FILE文件扫描任务开始：：");
		String userId = null;
		try {
			userId = users.getUserId();
			comMap.put("scanTaskId", scanTaskId);
			comMap.put("create_by", userId);
			
			List eleList = null;
			// 扫描准备工作：获取正则list于判断是否全量清除结果表
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId,scanTask.getScanWay(), retMsg, "FILE");
			if ("0000".equals(retMsg.getRetCode())) {
				eleList = retMsg.getEleList();
			} else {
				logger.error("FILE_retCode=" + retMsg.getRetCode()+ ";retMessage=" + retMsg.getRetMessage());
				scanUtil.insertScanErrorInf(scanTaskId, "扫描准备异常",retMsg.getRetMessage(), "FILE", userId);
				return retMsg;
			}

			String owner = filePath;
			// -------------------------------------------------------
			Map<String,Map<String,String>> tableMap = HiveFileUtils.getScanfilePartitionNameMapByPath(filePath, fileHeader, fileSuffix);

			if (null == tableMap || tableMap.size() <= 0) {
				logger.info("FILE_retCode=0000;retMessage=文件数量为0"); 
				retMsg.setRetCode("0001");
				retMsg.setRetMessage("文件数量为0");
				return retMsg;
			}
			
			int tab_size = tableMap.size();

			long error_sourceData_size = 0;// 获取文件数据异常的文件数
			long error_scan_size = 0;// 扫描异常的文件数列数
			long error_result_size = 0;// 扫描结果记录异常的文件数
			long success_result_size = 0;// 扫描结果记录成功的文件数
			
			int threadNum = 0;
			boolean isPartitionTableFile = false;
			if(tableMap.size()>0){
				for (String tableName : tableMap.keySet()) {
					Map<String, String> partitionMap = tableMap.get(tableName);
					String tablePath  = filePath+tableName+"/";
					String partitionPath = "";
					if(partitionMap==null&&partitionMap.size()>0){
						isPartitionTableFile = true;
						for(String partitionName:partitionMap.keySet()) {
							partitionPath = partitionMap.get(partitionName);
							if(partitionPath!=null&&!"".equals(partitionPath)) {
								break;
							}
						}
					}
					HiveFileScanThread fileScanThread = new HiveFileScanThread(threadNum,
							tableName,tablePath, partitionPath,isPartitionTableFile,scanCount, strFileCharacter, splitTag,
							fileHeader, fileSuffix, eleList, scanTaskId, owner,
							scanNumber, scanRate, userId, scanWay, scanThreadPool,
							scanTask.getBusinessType());
					threadNum++;
					scanThreadPool.addExecuteTask(fileScanThread);
				}

			}
			

			while (true) {
				logger.debug("<" + scanTask.getScanTaskName()
						+ "> check is over ");

				if (scanThreadPool.taskQueue.isEmpty()
						|| scanThreadPool.IS_POOL_STOP) {
					scanThreadPool.pausableThreadPool.shutdown();
					if (scanThreadPool.pausableThreadPool.isTerminated()) {
						ScanTaskManager.scanTaskMap.remove(scanTask
								.getScanTaskId());// 清除掉当前扫描任务的线程池
						break;
					}
				}

				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}

			logger.info("文件总数=：" + tab_size
					+ "|获取文件数据异常的文件数error_sourceData_size=:"
					+ error_sourceData_size + "|扫描异常的文件数error_scan_size=:"
					+ error_scan_size + "|扫描结果记录异常的文件数error_result_size=:"
					+ error_result_size + "|扫描结果记录成功的文件数success_result_size=:"
					+ success_result_size);

			if (error_sourceData_size == tab_size) {// 如果获取文件数据异常的文件数==全部的文件数
													// 算扫描失败；否则算扫描成功！
				logger.error("FILE_retCode=9985;retMessage=FILE所有的文件均获取文件数据异常");

				retMsg.setRetCode("9985");
				retMsg.setRetMessage("所有的文件均获取文件数据异常");

				return retMsg;
			}

		} catch (Exception e) {
			logger.error("FILE_retCode=9999;retMessage=" + e.getMessage());
			scanUtil.insertScanErrorInf(scanTaskId, "FILE文件扫描异常",
					e.getMessage(), "FILE", userId);

			retMsg.setRetCode("9999");
			retMsg.setRetMessage("FILE文件扫描异常:" + e.getMessage());

			return retMsg;

		} finally {
			scanThreadPool.destroyPool();
		}

		logger.info("FILE_retCode=0000;retMessage=文件扫描成功");

		retMsg.setRetCode("0000");
		retMsg.setRetMessage("文件扫描成功");

		return retMsg;
	}

}
