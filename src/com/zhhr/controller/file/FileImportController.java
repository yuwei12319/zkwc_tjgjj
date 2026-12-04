package com.zhhr.controller.file;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.core.mask.bean.TaskMsg;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service.FileImportService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TaskService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.FileImportBean;
@Controller
@RequestMapping("file/import")
public class FileImportController extends BaseController {
	@Resource
	private SourceTargetDefService hdSourceTargetDefService;
	@Resource
	private FileImportService fileImportService;
	
	@Resource
	private TaskService taskService;
	
	private static final long serialVersionUID = 1L;
	/**
	 * 获取数据库用户
	 */
	@RequestMapping("getUser")
	public void getUser(@RequestParam(required=false,defaultValue="") String targetId){
		Helper helper=new Helper();
		List<String> owners = new ArrayList<String>();
		List<Map<String,String>> list = new ArrayList<Map<String,String>>();
		Connection conn = null;
		try {
			ConnectionBroker connectionBroker = new ConnectionBroker();
			conn = connectionBroker.makeConnection(targetId, "");
			owners = helper.getOwners(targetId);
			for(int i=0;i<owners.size();i++){
				Map map= new HashMap<String,String>();
				map.put("userId", owners.get(i));
				map.put("userName", owners.get(i));
				list.add(map);
			}
	} catch (Exception e) {
		System.out.println("getScanedUsers2(String dataSourceId)>>>>>连接数据库异常! ！！");
		e.printStackTrace();
	} finally{
		try {
			if(conn != null)
			   conn.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	this.easyui_outJsonList(list);			
	}
	/**
	 * 获取目标数据库
	 */
	@RequestMapping("getTargetDataBase")
	public void getTargetDataBase(){
		Users user = super.getLoginUser();
		List<SourceTargetDef> sourceTargetList = hdSourceTargetDefService.getTargetDbPage("", user.getUserId());
		List<Map<String,String>> list = new ArrayList<Map<String,String>>();
		for(SourceTargetDef target:sourceTargetList){
			Map<String,String> map = new HashMap<String,String>();
			map.put("targetId", target.getSourceTargetId());
			map.put("targetName", target.getName());
			list.add(map);
		}
		this.easyui_outJsonList(list);
	}	
	
	/**
	 * 获取文件源
	 */
	@RequestMapping("getSourceFile")
	public void getSourceFile(){
		Users user = super.getLoginUser();
		List<SourceTargetDef> sourceTargetList = hdSourceTargetDefService.getFileSource(user.getUserId());
		List<Map<String,String>> list = new ArrayList<Map<String,String>>();
		for(SourceTargetDef target:sourceTargetList){
			Map<String,String> map = new HashMap<String,String>();
			map.put("sourceId", target.getSourceTargetId());
			map.put("sourceName", target.getName());
			list.add(map);
		}
		this.easyui_outJsonList(list);
	}	
	
	/**
	 * 添加
	 * @param task
	 */
	@RequestMapping("addFileImport")
	public void addFileImport(Task task){
		Users user = (Users) this.session.getAttribute("user");
		//检验路径是否存在
		String filePath = fileImportService.checkFilePath(task.getSourceId());
		if(filePath.endsWith("_failre")){
			this.easyui_outJsonByErrorMsg("路径不存在 !");
			return;
		}
		
		String id = UUIDUtil.getUUID();
		task.setId(id);
		task.setScanTaskId("");
		task.setTemplateId("");
		task.setExecuteWay(1);
		if(task.getExecuteType() == null){
			task.setExecuteType(3);//默认insert
		}
		
		Task task1 = taskService.checkTaskName(id, task.getTaskName(),user.getUserId());
		if(task1!=null){
			this.easyui_outJsonByErrorMsg("任务名称重复!");
			return;			
		}
		
		int flag = taskService.addTask(id,"","",task,user.getUserId());
		
		if(flag > 0){
			fileImportService.pretreatment(task,user);
			this.easyui_outJsonByMsg("增加成功");
		}else{
			this.easyui_outJsonByMsg("增加失败");
		}
	}
	
	/**
	 * 预处理
	 * @throws Exception
	 */
	@RequestMapping("pretreatment")
	public void pretreatment(@RequestParam(required=false,defaultValue="") String taskID) throws Exception{
		Users user = (Users) this.session.getAttribute("user");
		Task task = taskService.selectByPrimaryKey(taskID);
		fileImportService.pretreatment(task,user);
		this.easyui_outJsonByMsg("成功启动预处理程序");
	}
	
	/**
	 * 预处理
	 * @throws Exception
	 */
	@RequestMapping("startTask")
	public void startTask(@RequestParam(required=false,defaultValue="") String taskID,boolean isTaskRun,boolean startFlag) throws Exception{
		Users user = (Users) this.session.getAttribute("user");
		Task task = taskService.selectByPrimaryKey(taskID);
		TaskMsg msg = fileImportService.startTask(task,isTaskRun,startFlag);
		this.easyui_outJsonByMsg(msg.getMsg());
	}
	
	/**
	 * 修改任务
	 */
	@RequestMapping("modFileImport")
	public void modFileImport(Task task) throws Exception{
		Users user = (Users) session.getAttribute("user");
		int flag = taskService.updateByPrimaryKeySelective(task,"",user.getUserId());
		if(flag>0){
			this.easyui_outJsonByMsg("保存成功");
		}else{
			this.easyui_outJsonByErrorMsg("保存失败");
		}
	}
	
	/**
	 * 文件导入
	 */
	@RequestMapping("fileImport")
	public void fileImport(FileImportBean fileImportBean){
		//检验路径是否存在
		String filePath = fileImportService.checkFilePath(fileImportBean.getFileSourceId());
		if(filePath.endsWith("_failre")){
			this.easyui_outJsonByErrorMsg("路径不存在 !");
			return;
		}
		
		TaskMsg msg = fileImportService.importFileToDB(fileImportBean);
		
		if(msg.isSuccess()){
			this.easyui_outJsonByMsg(msg.getMsg());
		}else{
			this.easyui_outJsonByErrorMsg(msg.getMsg());
		}
	}
	
	//获取文件导入方式
	@RequestMapping("/getFileImpmethod")
	public void getFileImpmethod(@RequestParam(required=true,defaultValue="") String targetId){
		//获取数据库类型
		SourceTargetDef targetDef = hdSourceTargetDefService.selectByPrimaryKey(targetId);
		if(!"AS400".equalsIgnoreCase(targetDef.getDataBase())&&!"DB2".equalsIgnoreCase(targetDef.getDataBase())&&!"ORACLE".equalsIgnoreCase(targetDef.getDataBase())){
			this.easyui_outJsonByMsg("noMethod");
			return;
		}
		//根据父节点code查询子节点数据
		Map<String, String> map = DictUtil.dicMap.get("fileImpType");
		List<Map<String, String>> list = DictUtil.mapToList(map);
		//响应到客户端
		this.easyui_outJsonList(list);
	}
}
