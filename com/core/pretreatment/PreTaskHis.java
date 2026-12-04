package com.core.pretreatment;

import java.util.List;

import org.apache.log4j.Logger;

import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.ScanTaskTables;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public class PreTaskHis {
	public static Logger logger = Logger.getLogger(PreTaskHis.class);
	
	
	//插入预处理历史记录
	public static void insertPreHis(Task task){
		PreTaskHis preTaskHis = new PreTaskHis();
		preTaskHis.insertPre(task);
	}
	public void insertPre(Task task){
		
		TaskHis taskHis = null;
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			Task task1 = tm.selectByPrimaryKey(task.getId());
			taskHis = TaskHisUtil.taskTotaskHis(task1);
			taskHis.setTaskType("PRETREATMENT");
			//taskHis.setSumTotal(list.size());
			TaskHisUtil.insert(taskHis);
			task1.setTaskHisId(taskHis.getId());
			tm.updateByPrimaryKey(task1);
		} catch (Exception e) {
			logger.info("<"+task.getTaskName()+"> 记录任务操作日志失败");
		}
		
	}
	
	//编辑预处理历史记录
	public static void updatePreHis(Task task){
		PreTaskHis preTaskHis = new PreTaskHis();
		preTaskHis.updatePre(task);
		//更新导数单子集：
		updatePreCondtion(task);
	}
	
	
	public static void updatePreCondtion(Task task){
		logger.info("更新导数单子集开始。。。");
		String scanTaskId = task.getScanTaskId();
		String taskId = task.getId();
		
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");	
		ScanTaskTablesMapper sttm = (ScanTaskTablesMapper)SpringUtil.getBean("scanTaskTablesMapper");
		
		List<ScanTaskTables> scanTaskTables = sttm.queryScanTables(scanTaskId);//扫描按表导入的表信息

		if(null!=scanTaskTables && scanTaskTables.size()>=1){
			
			String type ="N";//是否清除目标表数据，Y清除，N不清除。
			for(ScanTaskTables scanTaskTable:scanTaskTables){
				logger.info("Tabowner=:"+scanTaskTable.getTabowner()+"|Tablename=:"+scanTaskTable.getTablename()+"|Description=:"+scanTaskTable.getDescription());
				//北京银行不区分大小20211111
				//ttm.updateTableTaskMessage(taskId, scanTaskTable.getTabowner(), scanTaskTable.getTablename(), type, scanTaskTable.getDescription());	
				ttm.updateTableTaskUpperMessage(taskId, scanTaskTable.getTabowner(), scanTaskTable.getTablename(), type, scanTaskTable.getDescription());
			}
			
		}
		
	}
	
	
	public void updatePre(Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			Task ts = tm.selectByPrimaryKey(task.getId());
			TaskHis th = TaskHisUtil.taskTotaskHis(ts);
			if(th!=null){
				th.setTaskType("PRETREATMENT");
				th.setId(ts.getTaskHisId());
			}
			List<TableTask> ls = ttm.getTableTaskByTaskId(task.getId());
			Long sumcount=0L;
			Long compcount=0L;
			for(TableTask tt : ls){//更新表任务
				sumcount++;
				if(tt.getStatus()==2)
					compcount++;
				
			}
			th.setSumTotal(sumcount.intValue());
			th.setCompleteTotal(compcount.intValue());
			TaskHisUtil.update(th);
			
		} catch (Exception e1) {
			logger.error("<"+task.getTaskName()+"> 更新操作日志失败",e1);
		}
	}
}
