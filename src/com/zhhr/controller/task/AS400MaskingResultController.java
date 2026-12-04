package com.zhhr.controller.task;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.zhhr.controller.BaseController;
import com.zhhr.service.AS400MaskingResultService;

@Controller
@RequestMapping("/task/as400")
public class AS400MaskingResultController extends BaseController{
	private static final long serialVersionUID = 1L;
	@Resource
	private AS400MaskingResultService as400MaskingResultService;
	
	/**
	 * 分页查询
	 */
	@RequestMapping("/getAs400MaskingResults")
	public void getAs400MaskingResults(
			@RequestParam(required=true) String id,
			@RequestParam(required=false) String fileName,
			@RequestParam(required=false) String dbName,
			@RequestParam(required=false) String startDate,
			@RequestParam(required=false) String endDate){
		
		Map<String,String> params = new HashMap<String,String>();
		if(id != null && !"".equals(id.trim())){
			params.put("id", id.trim());
		}
		if(fileName != null && !"".equals(fileName.trim())){
			params.put("fileName", fileName.trim());
		}
		if(dbName != null && !"".equals(dbName.trim())){
			params.put("dbName", dbName.trim());
		}
		if(startDate != null && !"".equals(startDate.trim())){
			params.put("startDate", startDate.trim());
		}
		if(endDate != null && !"".equals(endDate.trim())){
			params.put("endDate", endDate.trim());
		}
				
		List<Map<String,String>> results = as400MaskingResultService.getResults(params);
		this.easyui_outPageJsonByMsg(results, results.size(),"","yyyy-MM-dd HH:mm:ss");	
	}
	
}
