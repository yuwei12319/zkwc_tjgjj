package com.zhhr.service.imp;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.TaskHisMapper;
import com.zhhr.entity.CheckDiffTable;
import com.zhhr.entity.TaskHis;
import com.zhhr.service.OperationHistoryService;

@Service("operationHistoryService")
public class OperationHistoryServiceImpl implements OperationHistoryService {
	@Resource
	private TaskHisMapper taskHisMapper;
	/**
	 * 通过条件查询
	 */
	public List<TaskHis> getTaskHisByContition(TaskHis taskHis) {
		Date date = taskHis.getEndDate();
		if(null!=date){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endString = formatter.format(date);
			Date endDate = null;
			try {
				endDate = formatter.parse(endString.split(" ")[0]+" 23:59:59");
			} catch (ParseException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			taskHis.setEndDate(endDate);
		}	
		return taskHisMapper.getTaskHisByContition(taskHis);
	}
	@Override
	public List<CheckDiffTable> getTaskDiffTable(String taskId) {
		//getTaskDiffTable
		return taskHisMapper.getTaskDiffTable(taskId);
	}

}
