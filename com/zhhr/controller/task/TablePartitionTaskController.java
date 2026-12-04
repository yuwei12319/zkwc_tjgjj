package com.zhhr.controller.task;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;


import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.core.tablePartition.TablePartitionUtil;
import com.core.utils.RetMsg;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.service.TablePartitionTaskService;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TablePartitionTaskBean;
@Controller 
@RequestMapping("/task/tablePartition/")
public class TablePartitionTaskController  extends BaseController{	
	private static Logger logger = Logger.getLogger(TablePartitionTaskController.class);  
	private static final long serialVersionUID = 4149452695755565898L;
	@Resource
	private TablePartitionTaskService tablePartitionTaskService;
	
	/**
	 * 获取二元库中指定任务下的分区表的分区信息
	 * @param page
	 * @param rows
	 * @param taskId
	 * @param tableOwner
	 * @param tableName
	 */
	@RequestMapping("getTablePartitionTaskList")
	public void getTablePartitionTaskByList(@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,@RequestParam(required=true,defaultValue="")String tableId){
	  List<TablePartitionTask> tlist = null;
	  PageHelper.startPage(page, rows);
	  if(!"".equals(tableId.trim())) {
		  tlist=tablePartitionTaskService.getTablePartitionTaskListByTableId(tableId);
	  }
	  PageInfo<TablePartitionTask> pi = new PageInfo<TablePartitionTask>(tlist);
      this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");	
	  //this.easyui_outJsonList(tlist);
	}
		
	/**
	 * 存储用户选择保存的分区信息
	 * @param rows 
	 * @param taskId 任务id
	 * @param tableName  表名
	 * @param tableOwner  表所属的数据库用户
	 */
	@RequestMapping("saveTablePartitionTaskList")
	//@Transactional
	public void saveTablePartitionTaskList(@RequestParam(required=true,defaultValue="")String rows,@RequestParam(required=true,defaultValue="")String taskId,@RequestParam(required=true,defaultValue="")String tableOwner,@RequestParam(required=true,defaultValue="")String tableName){
		 //Gson gson = new Gson(); 
		 Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm:ss").create();//由于不同系统,防止json时间转换报错
		 //System.out.println(rows);
 
		 List<TablePartitionTask> list = gson.fromJson(rows, new TypeToken<List<TablePartitionTask>>(){}.getType());
		 RetMsg msg = new RetMsg();
		 int result = -1;
		 if(list.size()>0) {
			 Date creationDate = new Date();
			 for(int i=0;i<list.size();i++){
				 TablePartitionTask tpt = list.get(i);
				 tpt.setCreationDate(creationDate);
				 tablePartitionTaskService.updateTablePartitionTask(tpt);
			 }
		 }
		 result = tablePartitionTaskService.getTablePartitionTaskCustomCount(taskId, tableOwner, tableName, "Y");
		 if(result>0){
			 String attribute5 = "Y";
			tablePartitionTaskService.updateTableTaskPartitionInfo(taskId, tableName, attribute5); 
		 }else{
			 String attribute5 = "N";
			 tablePartitionTaskService.updateTableTaskPartitionInfo(taskId, tableName, attribute5); 
		 }
		 //System.out.println(result);
		 if(result>=0) {
			 msg.setRetMessage("保存数据成功!");
			 msg.setRetCode("true");
		 }else {
			 msg.setRetMessage("保存数据失败!");
			 msg.setRetCode("false");
		 }
		 this.outJson(msg);
	}
	
	
	/*
	 * 修改
	 */
	@RequestMapping("alterTablePartitionTask")
	public void alterTablePartitionTask(@RequestParam(required=true,defaultValue="") String row){
		 //Gson gson = new Gson(); 
		Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm:ss").create();//由于不同系统,防止json时间转换报错
		 //System.out.println(row);
		 TablePartitionTask tpt = gson.fromJson(row, new TypeToken<TablePartitionTask>(){}.getType());
		 //System.out.println(tpt);
		int flag = tablePartitionTaskService.updateTablePartitionTask(tpt);
		if(flag>0){
			this.easyui_outJsonByMsg("成功");
		}else{
			this.easyui_outJsonByErrorMsg("失败");
		}
	}	
	
	
	@RequestMapping("getTablePartitionTaskListBak")
	public void getTablePartitionTaskList(@RequestParam(required=true,defaultValue="")String taskId,String sourceId,String tableOwner,String tableName){
		List<TablePartitionTaskBean> tlist = new ArrayList<TablePartitionTaskBean>();
		// RetMsg msg = new RetMsg();
		Map<String,String> map =	tablePartitionTaskService.getTablePartitionNameMap(taskId, tableOwner, tableName);
		if(!"".equals(taskId.trim())&&!"".equals(sourceId.trim())&&!"".equals(tableOwner.trim())&&!"".equals(tableName.trim())) {
			TablePartitionUtil tpUtil = new TablePartitionUtil(sourceId.trim(),tableOwner.trim(),tableName.trim());
			tlist = tpUtil.getTablePartitionList();
			if(tlist.size()>0) {
				//this.easyui_outJsonByErrorMsg("获取分区信息出错！");
				for(int i=0;i<tlist.size();i++) {
					TablePartitionTaskBean tpk = tlist.get(i);
					String partitionName = tpk.getPartitionName();
					if(map.get(partitionName)!=null) {
						tpk.setStatus(1);
					}
				}  
			} 
		}
		this.easyui_outJsonList(tlist);
	}

	/**
	 * 存储用户选择保存的分区信息
	 * @param rows 
	 * @param taskId 任务id
	 * @param tableName  表名
	 * @param tableOwner  表所属的数据库用户
	 */
	@RequestMapping("insertTablePartitionTaskList")

	public void insertTablePartitionTaskListBAK(@RequestParam(required=true,defaultValue="")String rows,String taskId,String tableOwner,String tableName){
		 int dResult =  tablePartitionTaskService.deleteTablePartitionTaskByTableName(taskId, tableOwner, tableName);
		 if(dResult<0) {
			 logger.error("删除分区信息失败！---taskId: "+taskId+"--用户："+tableOwner+"--表名："+tableName);
		 }
		 //Gson gson = new Gson(); 
		 Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm:ss").create();//由于不同系统,防止json时间转换报错
		 List<TablePartitionTask> list = null ;
		 list = gson.fromJson(rows, new TypeToken<List<TablePartitionTask>>(){}.getType());
		 RetMsg msg = new RetMsg();
		 int result = -1;
		 if(list.size()>0) {
			 Date creationDate = new Date();
			 for(int i=0;i<list.size();i++){
				 TablePartitionTask tpk = list.get(i);
				 tpk.setTaskId(taskId);
				 tpk.setTableName(tableName);
				 tpk.setTableOwner(tableOwner);
			     tpk.setPartitionId(UUIDUtil.getUUID());
				 tpk.setCreationDate(creationDate);
				 tpk.setStatus("Y");
				 //tpk.setSqlStatement(sqlStatement);
				 //tpk.setSeq(i+1);
			 }
			result = tablePartitionTaskService.insertTablePartitionTaskByList(list);
		 }else if(list.size()==0) {
			result = 0; 
		 }
		 if(result>0){
			 String attribute5 = "Y";
			tablePartitionTaskService.updateTableTaskPartitionInfo(taskId, tableName, attribute5); 
		 }
		 //System.out.println(result);
		 if(result>=0) {
			 msg.setRetMessage("保存数据成功!");
			 msg.setRetCode("true");
		 }else {
			 msg.setRetMessage("保存数据失败!");
			 msg.setRetCode("false");
		 }
		 this.outJson(msg);
	}
}
