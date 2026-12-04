package com.zhhr.controller.reports;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.service.LoginReportsService;
@Controller 
@RequestMapping("/reports/users")

/**
 * 用户登录情况统计
 */
public class LoginReportsController extends BaseController {
	
	/** serialVersionUID*/
	private static final long serialVersionUID = -8584106829931432791L;
	@Resource
	private LoginReportsService loginReportsService;
	
	/**
	 * 用户月度操作统计
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getUserOperation")
	public void getUserOperation(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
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
		List<Map<String,Object>> list = loginReportsService.getUserOperation(params);
		List<String> dates = new ArrayList<String>();
		List<Integer> taskCnt = new ArrayList<Integer>();
		List<Integer> scanCnt = new ArrayList<Integer>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				Map<String,Object> map = list.get(i);
				dates.add(map.get("date").toString());
				taskCnt.add(Integer.parseInt(map.get("cnt").toString()));
				scanCnt.add(Integer.parseInt(map.get("cnt1").toString()));
			}
			returnVal.put("dates", dates);
			returnVal.put("taskCnt", taskCnt);
			returnVal.put("scanCnt", scanCnt);
		}else{
			returnVal.put("status", false);
		}
		
		this.outJson(returnVal);
	}
	
	/**
	 * 用户登录次数占比图
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getloginProportion")
	public void getloginProportion(@RequestParam(required=false) String startDate,@RequestParam(required=false) String endDate) {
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
		List<Map<String,Object>> list = loginReportsService.getloginProportion(params);
		List<String> lenged = new ArrayList<String>();
		if(list != null && list.size() > 0){
			returnVal.put("status", true);
			for(int i = 0;i < list.size();i++){
				lenged.add(list.get(i).get("name").toString());
			}
			returnVal.put("data", list);
			returnVal.put("lenged", lenged);
		}else{
			returnVal.put("status", false);
		}
		
		this.outJson(returnVal);
	}
	
	/**
	 * 任务执行详细情况
	 * @param startDate
	 * @param endDate
	 */
	@RequestMapping("/getTaskDetailByUserId")
	public void getTaskDetailByUserId(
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
		PageInfo<Map<String,Object>> list = loginReportsService.getTaskDetailByUserId(params);
		//List<Map<String,Object>> list = loginReportsService.getTaskDetailByUserId(params);
		
		this.easyui_outPageJsonByMsg(list.getList(),list.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
}
