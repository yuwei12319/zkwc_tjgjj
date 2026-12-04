package com.zhhr.controller.plugin;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.zhhr.controller.BaseController;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.service.ParameterPluginService;
import com.zhhr.util.LoginSecurityValiUtil;



@Controller
@RequestMapping("/parameterplugin")
public class ParameterPluginController extends BaseController{
/** serialVersionUID*/
	private static final long serialVersionUID = 1L;
  //  private Logger logger=Logger.getLogger(ParameterPluginController.class);
	@Resource
	private TaskMapper taskMapper;
    @Resource
	private ParameterPluginService parameterPluginService;
@RequestMapping("/getSubTaskPage")
public void getSubTaskPage(
		@RequestParam(required = true, defaultValue = "1") Integer page,
		@RequestParam(required = true, defaultValue = "10") Integer rows,
		@RequestParam(required = true, defaultValue = "") String taskName,
		@RequestParam(required = true, defaultValue = "") String sOrtName,
		@RequestParam(required = true, defaultValue = "") String status,
		@RequestParam(required = true, defaultValue = "") String enforceStartDate,
		@RequestParam(required = true, defaultValue = "") String enforceEndDate,
		@RequestParam(required = true, defaultValue = "") String taskType,
		@RequestParam(required = true, defaultValue = "") String sOrt,
		@RequestParam(required = true, defaultValue = "") String para,
		@RequestParam(required = true, defaultValue = "") String taskId
		
		) {
	String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE": request.getParameter("sort");
	sort = LoginSecurityValiUtil.getXmlName(sort);
	String order = (request.getParameter("order") == null) ? "DESC": request.getParameter("order");
	Users user = super.getLoginUser();
	//拆分
	//查询此任务有父任务则不分组
	boolean flag=parameterPluginService.isParentTaskid(taskId);
	Task task = taskMapper.selectByPrimaryKey(taskId);
	if(task.getStatus()==3){
		this.easyui_outJsonByMsg("任务正在执行中");
	}else
	if(flag){
		this.easyui_outJsonByMsg("此任务已分过组");
	}else
	if(!para.trim().matches("^[1-9]\\d*$")&&!para.trim().equals("1")){
		this.easyui_outJsonByMsg("分组参数为正整数");		
	}else
	if("0".equals(para.trim())||"1".equals(para.trim())){
		this.easyui_outJsonByMsg("分组参数不小于1");
	}else {
		//170915   按大小排序不分blob
		int sum=parameterPluginService._addOrUpdate(taskName, sOrtName,status, enforceStartDate, enforceEndDate, sOrt, taskType,user.getUserId(), sort, order,para,taskId);	
///		int sum=parameterPluginService.addOrUpdate(taskName, sOrtName,status, enforceStartDate, enforceEndDate, sOrt, taskType,user.getUserId(), sort, order,para,taskId);	
		if(sum==11){
			this.easyui_outJsonByMsg("每组一个表,任务分组完毕!");
		} else if(sum==1){
				this.easyui_outJsonByMsg("任务分组完毕!");
		}else if(sum==2){
			this.easyui_outJsonByErrorMsg("只有一个表不分组！");
		}else if(sum==3){
			this.easyui_outJsonByErrorMsg("任务中表不存在！");			
		}		
		else {
			this.easyui_outJsonByErrorMsg("任务分组失败！");
		}
	}
	
//	PageHelper.startPage(page, rows);
	//查询
	//PageInfo<TaskBean> pi = parameterPluginService.getSubTaskPage(taskName, sOrtName,status, enforceStartDate, enforceEndDate, sOrt, taskType,user.getUserId(), sort, order);
//	this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "","yyyy-MM-dd HH:mm:ss");
}
@RequestMapping("/getTabledataByid")
public void  getTabledataByid(@RequestParam(required = true, defaultValue = "") String id){
	int byid = parameterPluginService.getTabledataByid(id);
	this.easyui_outJsonList(byid);
}
	@RequestMapping("/getCombinTaskPageBysubsetid")
	public void getCombinTaskPageBysubsetid(@RequestParam(required = true, defaultValue = "") String taskId){
		Users user = super.getLoginUser();
		//是否分过组 
		boolean flag=parameterPluginService.isSubsetTaskid(taskId);
		if(!flag){
			this.easyui_outJsonByMsg("此任务未分组");
		}else {		
		//先获取父id，在获取所有子id
		String parentid=parameterPluginService.getParentId(taskId);
		if(parentid==null){
			this.easyui_outJsonByMsg("子任务查询失败");
		}else {
			//查询状态--执行中-status  3
			int status=parameterPluginService.isRunningBytaskid(parentid);
			if(status>0){
				this.easyui_outJsonByMsg("子任务存在--执行中");
			}else{
				//查询状态 只有一个则是  非则预处理完成
				int sta=2;
				List<Integer>statusList=parameterPluginService.checkBytaskid(parentid);
				if(statusList.size()==1){
					sta=statusList.get(0);
				}else if(statusList.size()>1){
					if(statusList.contains(9)){
						sta=9;
					}else{
						sta=2;						
					}
				}else {
					this.easyui_outJsonByMsg("子任务状态显示错误");
				}
				//开始合并,收集taskid
				Task task=parameterPluginService.selectByPrimaryKey(taskId);
				String name=task.getTaskName();
				task.setId(parentid);
				task.setAttribute8(null);
				task.setTaskNo(parentid);
				task.setTaskName(name.substring(0,name.lastIndexOf("_")));
				task.setLastUpdatedBy(user.getUserId());
				task.setStatus(sta);
				//还原task
				int i=parameterPluginService.insertTask(task);
				if(i<0){
					this.easyui_outJsonByMsg("任务合并失败");
				}
				//获取子id
				List<String>subsetTaskid=parameterPluginService.getSubsetTaskid(parentid);
				//删除子task
				for (int i1 = 0; i1 < subsetTaskid.size(); i1++) {
					 parameterPluginService.deleteTaskById(subsetTaskid.get(i1));
				}
				//获取hd_table_task  taskid
				List<String>tableTaskid=parameterPluginService.getTableTaskid(parentid);
				//update  taskid---oldtaskid
				if(tableTaskid.size()>0){
					parameterPluginService.updateTabletaskidByTaskid(parentid,tableTaskid,user.getUserId());					
				}else {
					this.easyui_outJsonByMsg("任务合并失败");
				}
	             //还原关系表
	             List<TaskTabownerRelation> taskTabownerRelationByTaskId=new ArrayList<TaskTabownerRelation>();
	             taskTabownerRelationByTaskId=parameterPluginService.getTaskTabownerRelationByTaskIds(taskId);
	             int sum=0;
				if(taskTabownerRelationByTaskId.size()>0){
					for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {						
							TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
							int del=parameterPluginService.deletetasktabownerrealation(taskTabownerRelation.getId());
							if(del!=1){							
							}
							sum++;
					}
				}else {
					this.easyui_outJsonByMsg("子任务关系删除失败");
				}
				if(sum>0){
					this.easyui_outJsonByMsg("子任务合并完毕!");
				}
			}
		}
	 }
  }
}
