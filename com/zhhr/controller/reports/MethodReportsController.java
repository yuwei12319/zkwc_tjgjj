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

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.service.MethodReportsService;
@Controller 
@RequestMapping("/reports/method")

/**
 * 用户登录情况统计
 */
public class MethodReportsController extends BaseController {
	Logger logger = Logger.getLogger(MethodReportsController.class);
	@Resource
	private MethodReportsService methodReportsService;
	/**
	 * 模版使用占比
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getTemplateProportion")
	public void getTemplateProportion(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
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
		List<Map<String,Object>> list = methodReportsService.getTemplateProportion(params);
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
	 * 算法使用情况
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getMethodStatistics")
	public void getMethodStatistics(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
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
			params.put("startDate", endDate);
		}
		List<Map<String,Object>> list = methodReportsService.getMethodStatistics(params);
		List<String> lenged = new ArrayList<String>();
		List<String> count = new ArrayList<String>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				Map<String,Object> map = list.get(i);
				lenged.add(map.get("name").toString());
				count.add(map.get("cnt").toString());
			}
			returnVal.put("lenged", lenged);
			returnVal.put("count", count);
		}else{
			returnVal.put("status", false);
		}
		
		this.outJson(returnVal);
	}
	
	/**
	 * 算法使用情况统计
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getMethodUsedStatistics")
	public void getMethodUsedStatistics(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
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
		
		PageHelper.startPage(page, rows);
		PageInfo<Map<String,Object>> list = methodReportsService.getMethodUsedStatistics(params);
		//List<Map<String,Object>> list = loginReportsService.getTaskDetailByUserId(params);
		
		this.easyui_outPageJsonByMsg(list.getList(),list.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}

	/**
	 * 算法使用情况
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getMinGanStatistics")
	public void getMinGanStatistics(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
		Map<String,Object> params = new HashMap<String,Object>();
		Map<String,Object> returnVal = new HashMap<String,Object>();
		Calendar calendar = Calendar.getInstance();
logger.info("startDate=:"+startDate+"|endDate=:"+endDate);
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
		List<Map<String,Object>> list = methodReportsService.getMinGanStatistics(params);
		List<String> lenged = new ArrayList<String>();
		List<String> count = new ArrayList<String>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				Map<String,Object> map = list.get(i);
				lenged.add(map.get("name").toString());
				count.add(map.get("cnt").toString());
				logger.info(map.get("name").toString()+"=:"+map.get("cnt").toString());
			}
			returnVal.put("lenged", lenged);
			returnVal.put("count", count);
		}else{
			returnVal.put("status", false);
		}

		this.outJson(returnVal);
	}
	
}
