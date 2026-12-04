package com.zhhr.controller.task;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.zhhr.controller.BaseController;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TableTaskService;
import com.zhhr.service.TaskService;
import com.zhhr.util.ExcelUtil;

/**
 * @author 王俊南
 * 导出任务的敏感校验模版
 *
 */
@SuppressWarnings("serial")
@Controller 
@RequestMapping("/task/export")
public class ExportTaskInfoController extends BaseController {
	private static Logger logger = Logger.getLogger(ExportTaskInfoController.class);
	
	@Resource
	private TaskService taskService;
	
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	
	@Resource
	private TableTaskService tableTaskService;
	
	/**
	 * 下载模版
	 * 
	 * @param id
	 */
	@RequestMapping("/exportDT")
	public void exportDT(@RequestParam(required = true, defaultValue = "") String taskID) {
		if(taskID == null || "".equals(taskID)){
			this.easyui_outJsonByErrorMsg("参数错误！");
			return;
		}
		
		List<Map<String,Object>> list = tableTaskService.exportTaskTmp(taskID);
		Map<Object,String> headers = new LinkedHashMap<Object,String>();
		headers.put("SOURCE_OWNER", "源用户");
		headers.put("TABLE_NAME", "源表名");
		headers.put("MASKING_COL_NAME", "源列名");
		headers.put("UNIQUE_COL_NAME", "表唯一约束字段");
		headers.put("TARGET_OWNER", "目标用户");
		headers.put("DATA_COUNT_CHECKOUT", "数据量校验");
		headers.put("DATA_DISTINCT_CHECKOUT", "去重数据量校验");
		headers.put("DATA_CONTENT", "数据内容校验");
		try {
			ExcelUtil.exportExcel("数据脱敏校验", headers, list, UUID.randomUUID().toString()+".xlsx", response);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	
	/**
	 * 下载模版
	 * 
	 * @param id
	 */
	@RequestMapping("/exportDTByTableId")
	public void exportDTByTableId(@RequestParam(required = true, defaultValue = "") String tableID) {
		if(tableID == null || "".equals(tableID)){
			this.easyui_outJsonByErrorMsg("参数错误！");
			return;
		}
		
		List<Map<String,Object>> list = tableTaskService.exportTableTmp(tableID);
		Map<Object,String> headers = new LinkedHashMap<Object,String>();
		headers.put("SOURCE_OWNER", "源用户");
		headers.put("TABLE_NAME", "源表名");
		headers.put("MASKING_COL_NAME", "源列名");
		headers.put("UNIQUE_COL_NAME", "表唯一约束字段");
		headers.put("TARGET_OWNER", "目标用户");
		headers.put("DATA_COUNT_CHECKOUT", "数据量校验");
		headers.put("DATA_DISTINCT_CHECKOUT", "去重数据量校验");
		headers.put("DATA_CONTENT", "数据内容校验");
		try {
			ExcelUtil.exportExcel("数据脱敏校验", headers, list, UUID.randomUUID().toString()+".xlsx", response);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	
}
