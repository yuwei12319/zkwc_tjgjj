package com.core.mask;

import java.io.File;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public abstract class AbstractHdfsToHdfsTask extends Thread{
	
	public static Logger logger = Logger.getLogger(AbstractHdfsToHdfsTask.class);
	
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
}
