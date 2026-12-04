package com.zhhr.service.imp;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;


import org.springframework.stereotype.Service;

import com.github.pagehelper.PageInfo;
import com.zhhr.service.DesensReportsService;
import com.zhhr.service.ExportReportService;
import com.zhhr.service.LoginReportsService;
import com.zhhr.service.MethodReportsService;
import com.zhhr.service.TaskReportsService;

@Service("exportReportService")
public class ExportReportServiceImpl implements ExportReportService {
	@Resource
	private MethodReportsService methodReportsService;	
	@Resource
	private LoginReportsService loginReportsService;
	@Resource
	private TaskReportsService taskReportsService;	
	@Resource
	private DesensReportsService desensReportsService;	
	/**
	 * 导出报表
	 */
	public PageInfo<Map<String, Object>> exportsExcel(StringBuffer title,
			Map<Integer, String> headers, Map<String, Object> param, String type) {
		// TODO Auto-generated method stub
		
		if(type.equals("userInfo")){
			title.append("用户信息统计");
			PageInfo<Map<String, Object>> pageInfo = loginReportsService.getTaskDetailByUserId(param);
			headers.put(0, "USER_LOGIN:用户");
			headers.put(1, "TASK_NAME:任务名称");
			headers.put(2, "TASK_TYPE:任务类型");
			headers.put(3, "START_DATE:开始时间");
			headers.put(4, "END_DATE:结束时间");
			headers.put(5, "CONSUMING:耗时");
			headers.put(6, "STATUS:状态");	
			return pageInfo;
		}
		
		if(type.equals("taskDetail")){
			title.append("任务详细信息统计");
			PageInfo<Map<String, Object>> pageInfo = loginReportsService.getTaskDetailByUserId(param);
			headers.put(0, "USER_LOGIN:用户");
			headers.put(1, "TASK_NAME:任务名称");
			headers.put(2, "TASK_TYPE:任务类型");
			headers.put(3, "PRETREATMENT_COUNT:预处理次数");
			headers.put(4, "START_DATE:开始时间");
			headers.put(5, "END_DATE:结束时间");
			headers.put(6, "CONSUMING:耗时");
			headers.put(7, "STATUS:状态");
			return pageInfo;
		}
		if(type.equals("methodDetail")){
			title.append("算法模板信息统计");
			
			PageInfo<Map<String, Object>> pageInfo = methodReportsService.getMethodUsedStatistics(param);
	
			
			headers.put(0, "NAME:任务名称");
			headers.put(1, "db_name:数据库");
			headers.put(2, "db_user:所属用户");
			headers.put(3, "tbl_name:表名");
			headers.put(4, "col_name:列名");
			headers.put(5, "meth_name:算法名");
			return pageInfo;
		}
		if(type.equals("taskInfo")){
			title.append("执行任务信息统计");
			
			List<Map<String,Object>> list = taskReportsService.getTaskExecDetail(param);
			PageInfo<Map<String,Object>> pageInfo = new PageInfo<Map<String,Object>>(list);

			headers.put(0, "username:用户");
			headers.put(1, "name:任务类型");
			headers.put(2, "value:执行次数");
			headers.put(3, "total:总任务数");
			headers.put(4, "prop:占比");
			return pageInfo;
		}	
		if(type.equals("desensDetail")){
			title.append("表任务信息统计");
			
			List<Map<String,Object>> list = desensReportsService.getTableTaskDetailByUserId(param);
			PageInfo<Map<String,Object>> pageInfo = new PageInfo<Map<String,Object>>(list);
			
			headers.put(0, "TASK_NAME:任务名称");
			headers.put(1, "TASK_TYPE:任务类型");
			headers.put(2, "TABLE_OWNER:表所有者");
			headers.put(3, "TABLE_NAME:表名");
			headers.put(4, "STATUS:状态");
			headers.put(5, "START_DATE:开始时间");
			headers.put(6, "END_DATE:结束时间");
			headers.put(7, "CONSUMING:耗时");
			return pageInfo;
		}		
		return null;
	}
	
	//导出pdf
	public PageInfo<Map<String, Object>> exportsPdf(StringBuffer title,
			Map<Integer, String> headers, Map<String, Object> param, String type) {
		// TODO Auto-generated method stub
		
		if(type.equals("userInfo")){
			title.append("用户信息统计");
			PageInfo<Map<String, Object>> pageInfo = loginReportsService.getTaskDetailByUserId(param);
			headers.put(0, "USER_LOGIN:用户");
			headers.put(1, "TASK_NAME:任务名称");
			headers.put(2, "TASK_TYPE:任务类型");
			headers.put(3, "START_DATE:开始时间");
			headers.put(4, "END_DATE:结束时间");
			headers.put(5, "CONSUMING:耗时");
			headers.put(6, "STATUS:状态");	
			return pageInfo;
		}
		
		if(type.equals("taskDetail")){
			title.append("任务详细信息统计");
			PageInfo<Map<String, Object>> pageInfo = loginReportsService.getTaskDetailByUserId(param);
			headers.put(0, "USER_LOGIN:用户");
			headers.put(1, "TASK_NAME:任务名称");
			headers.put(2, "TASK_TYPE:任务类型");
			//headers.put(3, "PRETREATMENT_COUNT:预处理次数");
			headers.put(4, "START_DATE:开始时间");
			headers.put(5, "END_DATE:结束时间");
			headers.put(6, "CONSUMING:耗时");
			headers.put(7, "STATUS:状态");
			return pageInfo;
		}
		if(type.equals("methodDetail")){
			title.append("算法模板信息统计");
			
			PageInfo<Map<String, Object>> pageInfo = methodReportsService.getMethodUsedStatistics(param);
	
			
			headers.put(0, "NAME:任务名称");
			headers.put(1, "db_name:数据库");
			headers.put(2, "db_user:所属用户");
			headers.put(3, "tbl_name:表名");
			headers.put(4, "col_name:列名");
			headers.put(5, "meth_name:算法名");
			return pageInfo;
		}
		if(type.equals("taskInfo")){
			title.append("执行任务信息统计");
			
			List<Map<String,Object>> list = taskReportsService.getTaskExecDetail(param);
			PageInfo<Map<String,Object>> pageInfo = new PageInfo<Map<String,Object>>(list);

			headers.put(0, "username:用户");
			headers.put(1, "name:任务类型");
			headers.put(2, "value:执行次数");
			headers.put(3, "total:总任务数");
			headers.put(4, "prop:占比");
			return pageInfo;
		}	
		if(type.equals("desensDetail")){
			title.append("表任务信息统计");
			
			List<Map<String,Object>> list = desensReportsService.getTableTaskDetailByUserId(param);
			PageInfo<Map<String,Object>> pageInfo = new PageInfo<Map<String,Object>>(list);
			
			headers.put(0, "TASK_NAME:任务名称");
			headers.put(1, "TASK_TYPE:任务类型");
			headers.put(2, "TABLE_OWNER:表所有者");
			headers.put(3, "TABLE_NAME:表名");
			headers.put(4, "STATUS:状态");
			headers.put(5, "START_DATE:开始时间");
			headers.put(6, "END_DATE:结束时间");
			headers.put(7, "CONSUMING:耗时");
			return pageInfo;
		}		
		return null;
	}

}
