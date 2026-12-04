package com.zhhr.controller.reports;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.service.DesensReportsService;
@Controller 
@RequestMapping("/reports/desens")

/**
 * 用户登录情况统计
 */
public class DesensReportsController extends BaseController {
	
	/** serialVersionUID*/
	private static final long serialVersionUID = -9175580980423422422L;
	@Resource
	private DesensReportsService desensReportsService;
	
	Logger logger = Logger.getLogger(DesensReportsController.class);
	
	/**
	 * 表任务脱敏占比
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getDesensTableProp")
	public void getDesensTableProp(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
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
		List<Map<String,Object>> list = desensReportsService.getDesensTableProp(params);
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
	 * 表详细脱敏统计
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getSuccessAndFailureDesensTable")
	public void getSuccessAndFailureDesensTable(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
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
		List<Map<String,Object>> list = desensReportsService.getSuccessAndFailureDesensTable(params);
		List<String> lenged = new ArrayList<String>();
		List<String> successCnt = new ArrayList<String>();
		List<String> errorCnt = new ArrayList<String>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				Map<String,Object> map = list.get(i);
				lenged.add(map.get("name").toString());
				successCnt.add(map.get("successCnt").toString());
				errorCnt.add(map.get("errorCnt").toString());
			}
			returnVal.put("lenged", lenged);
			returnVal.put("successCnt", successCnt);
			returnVal.put("errorCnt", errorCnt);
		}else{
			returnVal.put("status", false);
		}
		
		this.outJson(returnVal);
	}
	
	/**
	 * 表任务执行详细情况
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getTableTaskDetailByUserId")
	public void getTableTaskDetailByUserId(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
		Map<String,Object> params = new HashMap<String,Object>();
		//Map<String,Object> returnVal = new HashMap<String,Object>();
		Calendar calendar = Calendar.getInstance();    
		
		params.put("userId", user.getUserId());
		
		String dateString = "";
		//如果没有时间则默认取当前月
		if(startDate == null || "".equals(startDate)){
			calendar.set(Calendar.DAY_OF_MONTH, 1);  
			params.put("startDate", sdf.format(calendar.getTime()));
			dateString =  sdf.format(calendar.getTime());
		}else{
			params.put("startDate", startDate);
			
		}
		//如果没有时间则默认取当前月
		if(endDate == null || "".equals(endDate)){
			calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));  
			params.put("endDate", sdf.format(calendar.getTime()));
			dateString = dateString+ sdf.format(calendar.getTime());
		}else{
			params.put("endDate", endDate);
		}

		long startTime = System.currentTimeMillis();
		logger.info(">>dateString==:"+dateString);
		
		List<Map<String,Object>> list = desensReportsService.getTableTaskDetailByUserId(params);
		
		long endTime = System.currentTimeMillis();
		
		logger.info(">查询用时："+(endTime-startTime)/1000+"秒！");
		//this.outJsonArray(list);
		if(null!= list && list.size()>=1){
			this.easyui_outPageJsonByMsg(list,list.size(),"","yyyy-MM-dd HH:mm:ss");
		}else{
			this.easyui_outPageJsonByMsg(list,0,"","yyyy-MM-dd HH:mm:ss");
		}
		
	}
}
