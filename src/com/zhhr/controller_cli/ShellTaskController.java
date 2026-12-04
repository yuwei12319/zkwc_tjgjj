package com.zhhr.controller_cli;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.jcraft.jsch.Logger;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TableTaskService;
import com.zhhr.service.TaskService;
import com.zhhr.util.ParamUtil;

public class ShellTaskController extends Thread {

	
	ApplicationContext context = null;
	
	private String taskName;
	
	private List<TableTask> rel_tables = null;//关联的表，shell 输入参数的表
	
	
	public List<TableTask> getRel_tables() {
		return rel_tables;
	}
	public void setRel_tables(List<TableTask> rel_tables) {
		this.rel_tables = rel_tables;
	}

	
	
	public String getTaskName() {
		return taskName;
	}
	public void setTaskName(String taskName) {
		this.taskName = taskName;
	}

	public ApplicationContext getContext() {
		return context;
	}
	public void setContext(ApplicationContext context) {
		this.context = context;
	}
	
	
	public ShellTaskController(String taskName,List<TableTask> rel_tables,ApplicationContext context){
		this.taskName = taskName;
		this.rel_tables = rel_tables;
		this.context = context;
	}
	/**
	 * bash启动任务
	 * @param args
	 * startTask  
	 */
	public void startTask(String taskName,List<TableTask> tableTasks,String realPath) {
		
				
		ShellUsersController usersController = new ShellUsersController();		
		Users user = usersController.login();
		
		if(null == user){
			
			System.out.println("登陆失败请重新登陆!");
			
			return;
		}
		
		
		TaskService taskService = (TaskService) context.getBean("taskService");	
		Task task = taskService.selectByTaskName(taskName);
		
//		String realPath = request.getSession().getServletContext().getRealPath("");	
//		String realPath = "/home/hdpsit/hdmsweb/webapps/hdm";
		//TODO 真实路径地址
		
		SourceTargetDef sourceDef = null;// 源信息
		SourceTargetDef targetDef = null;// 目标信息


		
		SourceTargetDefService sourceTargetDefService = (SourceTargetDefService) context.getBean("hdSourceTargetDefService");
		sourceDef = sourceTargetDefService.selectByPrimaryKey(task.getSourceId());

		targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());

		// TASK_TYPE
		// 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；
		if (null != task) {
			
			//shell输入参数的表
			if(null != tableTasks && tableTasks.size()>0){
				
				for(TableTask tableTask:tableTasks){
					System.out.println("=tableTask.getTableName()："+tableTask.getTableName());
				}
				
				task.setTableTasks(tableTasks);
				task.setBusinessChannel("Shell_tables");
			}else{
				task.setBusinessChannel("Shell");
				System.out.println("=tableTasks为空!");
			}
	
			
			TaskMsg taskMsg = taskService.checkExecuted(task, sourceDef,
					targetDef);
			if (!("0000".equals(taskMsg.getRetCode()))	&& !("0001".equalsIgnoreCase(taskMsg.getRetCode()))) {
				// 失败状态,返回错误码和错误信息
				System.out.println(taskMsg.getRetCode() + "--" + taskMsg.getRetMessage());
				return;
			}
			TaskManager taskManager = new TaskManager();
			taskManager.is_commandline_masking=true;
			TaskMsg msg = taskManager.startTask(task, user, sourceDef,targetDef, realPath, false);
			
			
			if (msg.isSuccess()) {
				System.out.println("====返回结果："+msg.getMsg());
			} else {
				System.out.println("====返回结果："+msg.getMsg());
			}

		}
	
	
	}
    public void run() {
		
		URL realUrl = ShellTaskController.class.getResource("");
		String realPath = realUrl.getPath();
		String [] real_path = realPath.split("/WEB-INF");
		System.out.println("绝对路径="+real_path[0]);
		this.startTask(this.taskName,this.rel_tables,real_path[0]);
    }
	
	public static void main(String[] args){
		
		//TODO 校验参数
		if (null==args || (args.length < 1 || args.length > 2) || "".equalsIgnoreCase(args[0])) {
			System.out.println("参数格式不正确，正确格式: sh EDMS.sh EXCUTE_MASKING 任务名称");
			return;
		}
		
		
		
		String task_name = args[0].toString();
		ApplicationContext context = new ClassPathXmlApplicationContext(new String[]{"spring-mybatis.xml"});
		
		TaskService taskService = (TaskService) context.getBean("taskService");	
		Task task = taskService.selectByTaskName(task_name);
		
		if(null == task){
			System.out.println("未找到脱敏任务!");
			return;
		}
		
		
		
		List<TableTask> tableTasks = null;
		
		if(args.length ==2 && null != args[1] && !"".equals(args[1])){
			
			tableTasks = new ArrayList<TableTask>();
			
			TableTaskService tableTaskService = (TableTaskService) context.getBean("tableTaskService");	
			//涉及的表
			String tables = args[1].toString();
			String[] table = tables.split(",");
			
			for(int i=0;i<table.length;i++){
				
				String tab = table[i].toString();
				
				System.out.println("tab:"+tab);
				//需要执行的表
				List<String> TABLE_IDs = tableTaskService.getTableIdsByTaskIdAndTableName(task.getId(),tab);
				
				if(null== TABLE_IDs || TABLE_IDs.size()<=0){
					System.out.println("该任务下未找到表"+tab);
					return;
				}
				
				for(String TABLE_ID:TABLE_IDs){
					TableTask tt = tableTaskService.selectByPrimaryKey(TABLE_ID);
					if(null!= tt.getDisableStatus()&& 1 == tt.getDisableStatus()){
						//禁用状态：0启用1禁用
						System.out.println("该任务下表"+tab+"被禁用！");
						return;
					}
					tableTasks.add(tt);
				}
				
				
			}
		}
		
		
		//String task_name= "hive_resource";
		ShellTaskController tc = new ShellTaskController(task_name,tableTasks,context);
		tc.start();

	}


	

	

}
