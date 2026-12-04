package com.zhhr.controller.sys;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.CheckDiffTable;
import com.zhhr.entity.TaskHis;
import com.zhhr.service.OperationHistoryService;
import com.zhhr.util.ExcelUtil;
@Controller
@RequestMapping("sys/operation")
public class OperationHistoryController extends BaseController {
	@Resource
	private OperationHistoryService operationHistoryService;
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * 条件查询
	 * @param page
	 * @param rows
	 * @param tableTask
	 */
	@RequestMapping("getTaskHistoryByContition")
	public void getTaskHistoryByContition(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,			
			@ModelAttribute("taskHis")TaskHis taskHis){

		PageHelper.startPage(page, rows);
		List<TaskHis> list = operationHistoryService.getTaskHisByContition(taskHis);	
		PageInfo<TaskHis> pi = new PageInfo<TaskHis>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}	
	@RequestMapping("getTaskDiffTable")
	public void getTaskDiff(
		@RequestParam(required=true,defaultValue="1") Integer page,
		@RequestParam(required=true,defaultValue="10") Integer rows,			
		@ModelAttribute("taskId")String taskId){
		PageHelper.startPage(page, rows);
	List<CheckDiffTable>list=operationHistoryService.getTaskDiffTable(taskId);
	//	List<CheckDiffTable>list=operationHistoryService.getTaskDiffTable("b66289338fdb4ff483af7d681932f3ab");
		PageInfo<CheckDiffTable>pi=new PageInfo<CheckDiffTable>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	@RequestMapping("/checkExport")
	public void checkExport( @RequestParam(required=true,defaultValue="")String taskId){
       List<CheckDiffTable>lists=operationHistoryService.getTaskDiffTable(taskId);
        if(lists.size()>0){
        	this.easyui_outJsonByMsg(" 成功  ! ");
        }else {
			this.easyui_outJsonByErrorMsg("  没有数据  !  ");
		}
	}
	@RequestMapping("exportTaskDiffTable")
	public void exportTaskDiffTable(@RequestParam(required=true,defaultValue="")String taskId){
		List<CheckDiffTable>lists=operationHistoryService.getTaskDiffTable(taskId);
		List<Map<String,Object>> list =changeType(lists);
		Map<Object,String> headers = new LinkedHashMap<Object,String>();
		headers.put("user", "表用户");
		headers.put("ftable", "父表");
		headers.put("stable", "子表");
		headers.put("remark", "说明");
		try {
//			ExcelUtil.exportExcel("差异表记录", headers, list, UUID.randomUUID().toString()+".xlsx", response);
			ExcelUtil.exportExcel("差异表记录", headers, list, "different_table"+org.joda.time.DateTime.now().toString("yyyy-MM-dd-HH-mm-ss")+".xlsx", response);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	private List<Map<String, Object>> changeType(List<CheckDiffTable> lists) {
		//表用户 父表 子表 说明
		Map<String, Object>map=new LinkedHashMap<String,Object>();
		List<Map<String, Object>>list=new ArrayList<Map<String, Object>>();
		for (CheckDiffTable row : lists) {
			map.put("user", null == row.getUser()?"":row.getUser());
			map.put("ftable", null == row.getFtable()?"":row.getFtable());
			map.put("stable", null == row.getStable()?"":row.getStable());
			map.put("remark", null == row.getRemark()?"":row.getRemark());
			list.add(map);
			map=new HashMap<String,Object>();
		}
		return list;
	}
}
