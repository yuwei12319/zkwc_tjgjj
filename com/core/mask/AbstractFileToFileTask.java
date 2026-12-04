package com.core.mask;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.dao.ZxTmDetailMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.TemplateRelation;
import com.zhhr.entity.ZxBaseInfo;
import com.zhhr.entity.ZxTmDetail;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public abstract class AbstractFileToFileTask extends Thread {
	
	public static Logger logger = Logger.getLogger(AbstractFileToFileTask.class);
	
	// 监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	/***
	 * 注册监听器用于页面异步刷新
	 */
	public void asynRefreshPage(){
		CometEngine engine = CometContext.getInstance().getEngine();
		if(engine!=null){
			engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
		}
	}
	
	//获取一个线程解决的行数
	public abstract int getThreadRowNum();
	
	//获得任务共计使用的线程数总和
	@SuppressWarnings("unchecked")
	public abstract LinkedList prepareThread(String source_Owner);

	
	//获取表任务
	public List<TableTask> getTableTaskByTaskId(String taskId) {
		
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getTableTaskByTaskId(taskId);
		return list;
	}
	
	//获取表任务
	public List<TableTask> getTableTaskByTableId(String taskId) {
		
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getTableTaskByTableId(taskId);
		return list;
	}

	
	//判断是否已经导入成功
	protected boolean isMaskingSucess(String sourceFilePath){
		 File file = new File(sourceFilePath+".MOK");
		 if (file.exists()){
				logger.info(sourceFilePath+"已经脱敏成功无需导入！！");
				return true;
		 }
		return false;
	}

	
	//更新任务
	public int updateTask(Task task) {
		
		TaskMapper ttm = (TaskMapper)SpringUtil.getBean("taskMapper");
		
		return ttm.updateByPrimaryKeySelective(task);
	}
	/**根据taskId和状态数组查询数量
	 * @param taskId
	 * @param status
	 * @return
	 */
	public int getStatusCount(String taskId,Integer[] status){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int statusCount = ttm.getStatusCount(taskId, status);
		return statusCount;
	}


	/**根据taskId修改任务
	 * @param task
	 */
	public void updateTaskStatus(Task task) {
		//大任务状态 0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成有失败
		Integer[] playStatus = { 3, 6 }; // 任务下表是否有执行的
		int playCount = getStatusCount(task.getId(), playStatus);
		if (playCount == 0) {
			Integer[] status = { 5};
			int statusCount = getStatusCount(task.getId(), status);
			if (statusCount > 0) {// 有失败的
				// 任务完成
				TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
			} else {// 成功
				TaskManager.updateTaskStatus(task.getId(), 4);
			}
			TaskManager.updateTaskEndDate(task.getId(), new Date());
		}
		
	}
	
	//通过taskid得到没有禁用任务表list
	public List<TableTask> getDisableTableTaskByTaskId(String taskId) {
		
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableTableTaskByTaskId(taskId);
		return list;
	}
	
	//通过taskid得到没有禁用且不是成功状态的任务表list
	public List<TableTask> getDisableAndFailTableTaskByTaskId(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableAndFailTableTaskByTaskId(taskId);
		return list;
	}
	
	/**
	 * 检测task 线程池全部结束 将tableTask 状态执行中更新为执行失败
	 * zxs 
	 * 2017-02-21
	 * @param task
	 */
	public boolean  updateTableTaskStatus(Task task){
		String taskId = task.getId();
		boolean isSuccess = changeTableTaskStatus(taskId);
		return isSuccess;
	}
	
	public boolean changeTableTaskStatus(String taskId){
		boolean isSuccess = false;
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int count = ttm.updateStatusByTaskIdAndStatusAndStatus(taskId,5, 3,"请查看错误日志");
		if(count>=0){
			isSuccess = true;
		}
		return isSuccess;
	}
	//插入主历史记录
	public TaskHis insertMainHis(Task task){
		
		TaskHis taskHis = null;
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			Task task1 = tm.selectByPrimaryKey(task.getId());
			taskHis = TaskHisUtil.taskTotaskHis(task1);
			//taskHis.setSumTotal(list.size());
			TaskHisUtil.insert(taskHis);
			task1.setTaskHisId(taskHis.getId());
			tm.updateByPrimaryKey(task1);
		} catch (Exception e) {
			logger.info("<"+task.getTaskName()+"> 记录主任务操作日志失败");
		}
		
		return taskHis;
	}
	//插入表任务历史记录
	public void insertBranchHis(TaskHis taskHis,TableTask tableTask){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			TaskHis tableTaskHis = TaskHisUtil.tableTaskTotaskHis(ttm.selectByPrimaryKey(tableTask.getTableId()),taskHis);
			TaskHisUtil.insert(tableTaskHis);
			TableTask table =  ttm.selectByPrimaryKey(tableTask.getTableId());
			table.setTableHisId(tableTaskHis.getId());
			ttm.updateByPrimaryKey(table);
		} catch (Exception e) {
			logger.info("<"+taskHis.getTaskName()+"> 插入表任务操作日志失败");
		}		
	}	
	//编辑历史记录
	public void updateHis(Task task,List<TableTask> list){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			Task ts = tm.selectByPrimaryKey(task.getId());
			TaskHis th = TaskHisUtil.taskTotaskHis(ts);
			if(th!=null){
				th.setId(ts.getTaskHisId());
			}
			Long sumcount=0L;
			Long compcount=0L;
			for(TableTask tt : list){//更新表任务
				tt = ttm.selectByPrimaryKey(tt.getTableId());
				if(tt.getSourceCount()!=null){
					Long sourcecount = tt.getSourceCount();
					sumcount+=sourcecount;//总数
				}
				if(tt.getTargetCount()!=null){
					Long targetcount = tt.getTargetCount();
					compcount+=targetcount;//完成数
				}
				//表任务记录的更新移到每张表结束的时候更新
				TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
				sth.setId(tt.getTableHisId());
				TaskHisUtil.update(sth);
			}
			th.setSumTotal(sumcount.intValue());
			th.setCompleteTotal(compcount.intValue());
			TaskHisUtil.update(th);
			
		} catch (Exception e1) {
			logger.info("<"+task.getTaskName()+"> 更新操作日志失败");
		}
	}	
	
	//中信银行添加脱敏详细报表展现报表
	public void insertZxTmDetail(String taskId){
		try{
			TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
			TaskTabownerRelationMapper taskTabOwnRelationMapper = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
			ScanTaskMapper scanTaskMapper = (ScanTaskMapper)SpringUtil.getBean("scanTaskMapper");
			TemplateRelationMapper templateRelationMapper = (TemplateRelationMapper)SpringUtil.getBean("templateRelationMapper");
			TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			ScanResultsMapper scanResultsMapper = (ScanResultsMapper)SpringUtil.getBean("scanResultsMapper");
			ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper)SpringUtil.getBean("zxBaseInfoMapper");
			ZxTmDetailMapper zxTmDetailMapper = (ZxTmDetailMapper)SpringUtil.getBean("zxTmDetailMapper");
			SimpleDateFormat sdf = null;
			//任务
			Task task = tm.selectByPrimaryKey(taskId);
	
			String templateId = scanTaskMapper.selectByPrimaryKey(task.getScanTaskId()).getTemplateId();
			List<TemplateRelation> templateRelationList =  templateRelationMapper.getElementAndRuleById(templateId);
			//文件
			List<TaskTabownerRelation> list = taskTabOwnRelationMapper.getTaskTabownerRelationByTaskId(taskId);
			ZxTmDetail zxTmDetail = new ZxTmDetail();
			Date date = task.getEndDate();
			sdf = new SimpleDateFormat("yyyy-MM-dd");
			String month = sdf.format(date).split("-")[1];
			if(month.equals("01") || month.equals("02") || month.equals("03")){
				zxTmDetail.setDatabase("第一季度 ");
			}else if(month.equals("04") || month.equals("05") || month.equals("06")){
				zxTmDetail.setDatabase("第二季度 ");
			}else if(month.equals("07") || month.equals("08") || month.equals("09")){
				zxTmDetail.setDatabase("第三季度 ");
			}else if(month.equals("10") || month.equals("11") || month.equals("12")){
				zxTmDetail.setDatabase("第四季度 ");
			}
			zxTmDetail.setSensitiveType(templateRelationList.size());//敏感字段类别数量
			List<ScanResults> scanResultList = scanResultsMapper.queryScanResultsInfo(task.getScanTaskId());
			zxTmDetail.setSensitiveField(scanResultList.size());//敏感字段数量
//			if(Constant.zxTmFileCount.get(taskId)!=null){
//				zxTmDetail.setTmTable(Constant.zxTmFileCount.get(taskId));//脱敏文件数量
//			}else{
//				zxTmDetail.setTmTable(0);//脱敏文件数量
//			}
			String attribute1 =  scanResultList.get(0).getAttribute1();
			String arr[] =attribute1.split(",");
			String zxBaseInfoId = arr[1];
			ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(zxBaseInfoId); 
			if(zxBaseInfo==null){
				return;
			}
			if(zxBaseInfo.getResourceIndex().equals("D")){
				zxTmDetail.setDatabase("文件");//文件
			}
			zxTmDetail.setAppno(zxBaseInfo.getTaskNo());//任务单号
			zxTmDetail.setTmType("A");//脱敏类型
			
			zxTmDetail.setTmStartdate(task.getStartDate());//开始时间
			zxTmDetail.setTmEnddate(task.getEndDate());//结束时间	
			zxTmDetail.setTmResourceIndex(zxBaseInfo.getResourceIndex());
			zxTmDetailMapper.insert(zxTmDetail);
		}catch(Exception e){ 
			logger.error("中信银行添加脱敏详细报表展现报表  失败!");
			e.printStackTrace();
		}
	}		
	
	//通过taskid得到没有禁用且不是成功状态的任务表list
	public Task getTaskByTaskId(String taskId) {
		TaskMapper ttm = (TaskMapper)SpringUtil.getBean("taskMapper");
		Task task = ttm.selectByPrimaryKey(taskId);
		return task;
	}
}
