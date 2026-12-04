package com.zhhr.controller.reports;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sun.org.apache.bcel.internal.generic.NEW;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.service.LoginReportsService;
import com.zhhr.service.TaskReportsService;
@Controller 
@RequestMapping("/reports/tasks")

/**
 * 用户登录情况统计
 */
public class TaskReportsController extends BaseController {
	
	@Resource
	private TaskReportsService taskReportsService;
	
	/**
	 * 用户月度操作统计
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getTaskExecProportion")
	public void getTaskExecProportion(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
		Map<String,Object> params = new HashMap<String,Object>();
		Map<String,Object> returnVal = new HashMap<String,Object>();
		Calendar calendar = Calendar.getInstance();    
		//startDate="2017-08-01";
		params.put("userId", user.getUserId());
		//如果没有时间则默认取当前月
		if(startDate == null || "".equals(startDate)){
			calendar.set(Calendar.DAY_OF_MONTH, 1);  
			params.put("startDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", startDate);
		}
		//如果没有时间则默认取当前月
		if(endDate == null || "".equals(endDate)){
			calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));  
			params.put("endDate", sdf.format(calendar.getTime()));
		}else{
			params.put("endDate", endDate);
		}
		List<Map<String,Object>> list = taskReportsService.getTaskExecProportion(params);
		List<String> lenged = new ArrayList<String>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				Map<String,Object> map = list.get(i);
				lenged.add(map.get("name").toString());
			}
			returnVal.put("lenged", lenged);
			returnVal.put("data", list);
		}else{
			returnVal.put("status", false);
		}
		this.outJson(returnVal);
	}
	
	/**
	 * 用户月度操作统计
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getMonthlyTasks")
	public void getMonthlyTasks(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
		Map<String,Object> params = new HashMap<String,Object>();
		Map<String,Object> returnVal = new HashMap<String,Object>();
		Calendar calendar = Calendar.getInstance();    
		
		params.put("userId", user.getUserId());
		//如果没有时间则默认取当前月
		if(startDate == null || "".equals(startDate)){
			calendar.add(Calendar.MONTH, -6);
			calendar.set(Calendar.DAY_OF_MONTH, 1);  
			params.put("startDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", startDate);
		}
		//如果没有时间则默认取当前月
		if(endDate == null || "".equals(endDate)){
			calendar.setTime(new Date());
			calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));  
			params.put("endDate", sdf.format(calendar.getTime()));
		}else{
			params.put("endDate", endDate);
		}
		List<Map<String,Object>> list = taskReportsService.getMonthlyTasks(params);
		List<String> taskCnt = new ArrayList<String>();
		List<String> scanCnt = new ArrayList<String>();
		List<String> dates = new ArrayList<String>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				Map<String,Object> map = list.get(i);
				taskCnt.add(map.get("taskCnt").toString());
				scanCnt.add(map.get("scanCnt").toString());
				dates.add(map.get("dates").toString());
			}
			returnVal.put("taskCnt", taskCnt);
			returnVal.put("scanCnt", scanCnt);
			returnVal.put("dates", dates);
			if(returnVal.get("taskCnt").toString().equals("[0]")&&returnVal.get("scanCnt").toString().equals("[0]")){
				returnVal.put("status", false);
			}
		}else{
			Date date = new Date();
			SimpleDateFormat simpleDateFormate =new SimpleDateFormat("YYYY-MM");
			taskCnt.add("0");
			scanCnt.add("0");
			dates.add(simpleDateFormate.format(date));	
			returnVal.put("taskCnt", taskCnt);
			returnVal.put("scanCnt", scanCnt);
			returnVal.put("dates", dates);			
			returnVal.put("status", true);
		}
		this.outJson(returnVal);
	}
	
	/**
	 * 任务执行详细情况
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getTaskExecDetail")
	public void getTaskExecDetail(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
		Map<String,Object> params = new HashMap<String,Object>();
		Map<String,Object> returnVal = new HashMap<String,Object>();
		Calendar calendar = Calendar.getInstance();    
		
		params.put("userId", user.getUserId());
		//如果没有时间则默认取当前月
		if(startDate == null || "".equals(startDate)){
			calendar.set(Calendar.DAY_OF_MONTH, 1);  
			params.put("startDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", startDate);
		}
		//如果没有时间则默认取当前月
		if(endDate == null || "".equals(endDate)){
			calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));  
			params.put("endDate", sdf.format(calendar.getTime()));
		}else{
			params.put("endDate", endDate);
		}
		List<Map<String,Object>> list = taskReportsService.getTaskExecDetail(params);
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				list.get(i).put("username", user.getUserLogin());
			}
		}else{
			returnVal.put("status", false);
			this.outJsonByErrorMsg("获取数据失败！");
		}
		this.outJsonArray(list);
		//this.outJson(returnVal);
	}
	
	/**
	 * 任务详细脱敏量占比
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getDesensQuantityDetail")
	public void getDesensQuantityDetail(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
		Map<String,Object> params = new HashMap<String,Object>();
		Map<String,Object> returnVal = new HashMap<String,Object>();
		Calendar calendar = Calendar.getInstance();    
		
		params.put("userId", user.getUserId());
		//如果没有时间则默认取当前月
		if(startDate == null || "".equals(startDate)){
			calendar.set(Calendar.DAY_OF_MONTH, 1);  
			params.put("startDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", startDate);
		}
		//如果没有时间则默认取当前月
		if(endDate == null || "".equals(endDate)){
			calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));  
			params.put("endDate", sdf.format(calendar.getTime()));
		}else{
			params.put("endDate", endDate);
		}
		List<Map<String,Object>> list = taskReportsService.getDesensQuantityDetail(params);
		List<String> lenged = new ArrayList<String>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				lenged.add(list.get(i).get("name").toString());
			}
			returnVal.put("lenged", lenged);
			returnVal.put("data", list);
		}else{
			returnVal.put("status", false);
			this.outJsonByErrorMsg("获取数据失败！");
		}
		this.outJson(returnVal);
	}
	
	/**
	 * 任务详细脱敏量占比
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getSuccessAndFailure")
	public void getSuccessAndFailure(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
		Map<String,Object> params = new HashMap<String,Object>();
		Map<String,Object> returnVal = new HashMap<String,Object>();
		Calendar calendar = Calendar.getInstance();    
		
		params.put("userId", user.getUserId());
		//如果没有时间则默认取当前月
		if(startDate == null || "".equals(startDate)){
			calendar.set(Calendar.DAY_OF_MONTH, 1);  
			params.put("startDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", startDate);
		}
		//如果没有时间则默认取当前月
		if(endDate == null || "".equals(endDate)){
			calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));  
			params.put("endDate", sdf.format(calendar.getTime()));
		}else{
			params.put("endDate", endDate);
		}
		List<Map<String,Object>> list = taskReportsService.getSuccessAndFailure(params);
		List<String> lenged = new ArrayList<String>();
		List<String> successCnt = new ArrayList<String>();
		List<String> errorCnt = new ArrayList<String>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				Object name = list.get(i).get("name");
				if(null!=name){
					lenged.add(list.get(i).get("name").toString());
				}else{
					lenged.add("");
				}
				successCnt.add(list.get(i).get("successCnt").toString());
				errorCnt.add(list.get(i).get("errorCnt").toString());
			}
			returnVal.put("lenged", lenged);
			returnVal.put("successCnt", successCnt);
			returnVal.put("errorCnt", errorCnt);
		}else{
			returnVal.put("status", false);
			this.outJsonByErrorMsg("获取数据失败！");
		}
		this.outJson(returnVal);
	}
	@RequestMapping("/getTaskChooseDate")
	public void getTaskChooseDate(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
        boolean flag=true;  
        String str="";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
      //  Calendar calendar = Calendar.getInstance(); 
        try {
        	if((startDate == null || "".equals(startDate.trim()))&&endDate.trim().length()>0){
        		str="起始日期必选!结束日期空则默认当天!";
        		flag=false;		
        	}
        	if(startDate.trim().length()>0&&(sdf.parse(startDate).getTime()>=sdf.parse(sdf.format(new Date())).getTime())){
        		str+="起始日期需小于当前日期";
    			flag=false;
        	}else if(startDate.trim().length()>0&&endDate.trim().length()>0&&(sdf.parse(startDate).getTime()>=sdf.parse(endDate).getTime())){
        		flag=false;
        		str+="起始日期需小于结束日期!";	
        	}
        	if(!(endDate == null || "".equals(endDate))){
        		if(endDate!=null&&sdf.parse(endDate).getTime()>sdf.parse(sdf.format(new Date())).getTime()){
        			str+="结束日期勿过当前日期";
        			flag=false;
        		} 		
        	}
        	if(flag){
        		this.easyui_outJsonByMsg("日期选择正确!");		
        	}else {
        		this.easyui_outJsonByErrorMsg(str);			
        	}			
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
