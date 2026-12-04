package com.zhhr.controller;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.entity.ApplySourceUser;
import com.zhhr.entity.DesensitizeTask;
import com.zhhr.entity.Users;
import com.zhhr.entity.UsersGroup;
import com.zhhr.enums.TaskStatus;
import com.zhhr.service.ApplySourceUserService;
import com.zhhr.service.DesensitizeTaskService;
import com.zhhr.service.SourceUserService;
import com.zhhr.vo.ScanTaskBean;

@Controller
@RequestMapping(value="/desensitize/task/")
public class DesensitizeTaskController extends BaseController{
	
	private Logger logger = Logger.getLogger(getClass());

	@Value("#{commonConfig.rootPath}")
	private String rootPath;
	@Value("#{commonConfig.baseUrl}")
	private String baseUrl;

	@Autowired
	private DesensitizeTaskService desensitizeTaskServiceImpl;
	
	
	@Autowired
	private ApplySourceUserService applySourceUserServiceImpl;
	@Autowired
	private SourceUserService sourceUserService;
	
	
	private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
	
	
	@RequestMapping(value="add")
	public String add(){
		return "addTask";
	}
	
	
	@RequestMapping(value="doAdd")
	public void doAdd(HttpServletRequest request,String taskName,String status){
		try {
			//String filePath = createFolderForCurrDay(rootPath);
			//String fileName = System.currentTimeMillis()+file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf("."));
			//OutputStream out = new FileOutputStream(filePath+File.separator+fileName);
			//out.write(file.getBytes());
		//	out.close();			
			DesensitizeTask task = new DesensitizeTask();
			task.setName(taskName==null?sdf.format(new Date()):taskName);
			task.setFilePath("ddd");
			task.setStatus(TaskStatus.NEW.getValue());
			if("submit".equals(status)){
				task.setStatus(TaskStatus.SUBMIT.getValue());
			}
			task.setApplyUserId(getLoginUser().getUserId());
			task.setApplyName(getLoginUser().getUserName());
			task.setFileUrl("ee");
			//task.setFileUrl(baseUrl+(filePath.substring(rootPath.length()+1)).replaceAll("\\\\", "/")+"/"+fileName);
			Date now = new Date();
			task.setCreationDt(now);
			task.setLastUpdateDt(now);
			int num = desensitizeTaskServiceImpl.addTask(task);		
			if (num > 0) {
				this.easyui_outJsonByMsg("保存成功");
			} else {
				this.easyui_outJsonByErrorMsg("保存失败");
			}
		} catch (Exception e) {
		
			this.easyui_outJsonByErrorMsg("保存失败");
		} 	
	}
	
	
	
	@RequestMapping(value="doStatusAdd")
	public void doStatusAdd(HttpServletRequest request,String taskName,String applayId,String taskId){
		
		
		DesensitizeTask task = new DesensitizeTask();
		
		//task.setApplyUserId(user_id);
		//task.setOpUserId(user.getUserId());
		task.setFilePath(taskId);
		
		
		List<DesensitizeTask> list = desensitizeTaskServiceImpl.getTaskListByTask(task);
		
		if(null != list && list.size()>=1){
			this.easyui_outJsonByMsg("审核任务已经存在!无法创建!");
			return;
		}
		
		
		try {
			
			task.setName("审核任务");
			task.setFilePath(taskId);
			task.setStatus(TaskStatus.SUBMIT.getValue());
			
			task.setApplyUserId(getLoginUser().getUserId());
			task.setApplyName(getLoginUser().getUserName());
			task.setOpUserId(applayId);
			task.setFileUrl("aa");
			//task.setFileUrl(baseUrl+(filePath.substring(rootPath.length()+1)).replaceAll("\\\\", "/")+"/"+fileName);
			Date now = new Date();
			task.setCreationDt(now);
			task.setLastUpdateDt(now);
			int num = desensitizeTaskServiceImpl.addTask(task);		
			if (num > 0) {
				this.easyui_outJsonByMsg("提交成功");
			} else {
				this.easyui_outJsonByErrorMsg("提交失败");
			}
		} catch (Exception e) {
		
			this.easyui_outJsonByErrorMsg("保存失败");
		} 	
	}
	
	/*@RequestMapping(value="doAdd")
	public void doAdd(HttpServletRequest request,@RequestParam(value = "file", required = true) MultipartFile file,String taskName,String status){
		try {
			String filePath = createFolderForCurrDay(rootPath);
			String fileName = System.currentTimeMillis()+file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf("."));
			OutputStream out = new FileOutputStream(filePath+File.separator+fileName);
			out.write(file.getBytes());
			out.close();			
			DesensitizeTask task = new DesensitizeTask();
			task.setName(taskName==null?sdf.format(new Date()):taskName);
			task.setFilePath(filePath+File.separator+fileName);
			task.setStatus(TaskStatus.NEW.getValue());
			if("submit".equals(status)){
				task.setStatus(TaskStatus.SUBMIT.getValue());
			}
			task.setApplyUserId(getLoginUser().getUserId());
			task.setApplyName(getLoginUser().getUserName());
			//task.setFileUrl(baseUrl+(filePath.substring(rootPath.length()+1)).replaceAll("\\\\", "/")+"/"+fileName);
			Date now = new Date();
			task.setCreationDt(now);
			task.setLastUpdateDt(now);
			int num = desensitizeTaskServiceImpl.addTask(task);		
			if (num > 0) {
				this.easyui_outJsonByMsg("保存成功");
			} else {
				this.easyui_outJsonByErrorMsg("保存失败");
			}
		} catch (FileNotFoundException e) {
			logger.error("文件上传失败.",e);
			this.easyui_outJsonByErrorMsg("保存失败");
		} catch (IOException e) {
			logger.error("文件上传失败.",e);
			this.easyui_outJsonByErrorMsg("保存失败");
		}		
	}*/
	
	@RequestMapping(value="getTaskById")
	public void getTaskById(@RequestParam(required=true)String taskId){
		DesensitizeTask task = desensitizeTaskServiceImpl.getTaskById(taskId);
		this.easyui_outJson(task);
	}
	
	@RequestMapping(value="delTaskByIds")
	public void delTaskByIds(@RequestParam(required=true)String ids){
		desensitizeTaskServiceImpl.batchDeleteByTaskId(ids);
		this.easyui_outJsonByMsg("删除成功");
	}
	
	
	@RequestMapping(value="doEdit")
	public void doEdit(HttpServletRequest request,String taskName,String desensitizeTaskId,String status){
		DesensitizeTask task = desensitizeTaskServiceImpl.getTaskById(desensitizeTaskId);
		if(task==null){
			this.easyui_outJson("编辑失败，不存在的任务。");
			return;
		}
		try {
	
			task.setName(taskName==null?sdf.format(new Date()):taskName);
			task.setFilePath("ddd");

			task.setStatus(TaskStatus.NEW.getValue());
			if("submit".equals(status)){
				task.setStatus(TaskStatus.SUBMIT.getValue());
			}
			task.setApplyUserId(getLoginUser().getUserId());
			task.setApplyName(getLoginUser().getUserName());
			task.setFileUrl("ddd");
			Date now = new Date();
			task.setLastUpdateDt(now);
			int num = desensitizeTaskServiceImpl.editTask(task);	
			if (num > 0) {
				this.easyui_outJsonByMsg("保存成功");
			} else {
				this.easyui_outJsonByErrorMsg("保存失败");
			}
		} catch (Exception e) {
			logger.error("保存失败.",e);
			this.easyui_outJsonByErrorMsg("保存失败");
		} 		
		
	}
	
	
	
	@RequestMapping(value="doStatusEdit")
	public void doStatusEdit(HttpServletRequest request,String taskName,String id,String status){
	//	DesensitizeTask task = desensitizeTaskServiceImpl.getTaskById(desensitizeTaskId);
		
		DesensitizeTask desensitizeTask = null;
		
		DesensitizeTask task = new DesensitizeTask();
		
		Users user = (Users) this.session.getAttribute("user");
		
		task.setFilePath(id);
		task.setOpUserId(user.getUserId());
		
		List<DesensitizeTask> list = desensitizeTaskServiceImpl.getTaskListByTask(task);
		
		if(null != list && list.size()>=1){
			desensitizeTask = list.get(0);
		}
		
		if(null == desensitizeTask){
		//	this.easyui_outJson("提交失败，不存在的任务。");
			this.easyui_outJsonByErrorMsg("提交失败，不存在的任务。");
			return;
		}
		
		if(desensitizeTask.getStatus()==4 || desensitizeTask.getStatus()==3 ){
		//	this.easyui_outJson("该状态无法修改!");
			this.easyui_outJsonByErrorMsg("该状态无法修改!");
			return;
		}
		
		
		try {
	
			desensitizeTask.setStatus(Integer.parseInt(status));
			
		/*	task.setName(taskName==null?sdf.format(new Date()):taskName);
			task.setFilePath("ddd");
			task.setStatus(Integer.getInteger(status));
			task.setApplyUserId(getLoginUser().getUserId());
			task.setApplyName(getLoginUser().getUserName());
			task.setFileUrl("ddd");
			Date now = new Date();
			task.setLastUpdateDt(now);*/
			//int num = desensitizeTaskServiceImpl.editTask(task);	
			
			int num = desensitizeTaskServiceImpl.editTask(desensitizeTask);
			if (num > 0) {
				this.easyui_outJsonByMsg("提交成功");
			} else {
				this.easyui_outJsonByErrorMsg("提交失败");
			}
		} catch (Exception e) {
			logger.error("提交失败.",e);
			this.easyui_outJsonByErrorMsg("提交失败");
		} 		
		
	}
	
	
	
/*	@RequestMapping(value="doEdit")
	public void doEdit(HttpServletRequest request,@RequestParam(value = "file", required = true) MultipartFile file,String taskName,String desensitizeTaskId,String status){
		DesensitizeTask task = desensitizeTaskServiceImpl.getTaskById(desensitizeTaskId);
		if(task==null){
			this.easyui_outJson("编辑失败，不存在的任务。");
			return;
		}
		try {
			String filePath = createFolderForCurrDay(rootPath);
			String fileName = System.currentTimeMillis()+file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf("."));
			OutputStream out = new FileOutputStream(filePath+File.separator+fileName);
			out.write(file.getBytes());
			out.close();
			task.setName(taskName==null?sdf.format(new Date()):taskName);
			task.setFilePath(filePath+File.separator+fileName);

			task.setStatus(TaskStatus.NEW.getValue());
			if("submit".equals(status)){
				task.setStatus(TaskStatus.SUBMIT.getValue());
			}
			task.setApplyUserId(getLoginUser().getUserId());
			task.setApplyName(getLoginUser().getUserName());
			task.setFileUrl(baseUrl+(filePath.substring(rootPath.length()+1)).replaceAll("\\\\", "/")+"/"+fileName);
			Date now = new Date();
			task.setLastUpdateDt(now);
			int num = desensitizeTaskServiceImpl.editTask(task);	
			if (num > 0) {
				this.easyui_outJsonByMsg("保存成功");
			} else {
				this.easyui_outJsonByErrorMsg("保存失败");
			}
		} catch (FileNotFoundException e) {
			logger.error("文件上传失败.",e);
			this.easyui_outJsonByErrorMsg("保存失败");
		} catch (IOException e) {
			logger.error("文件上传失败.",e);
			this.easyui_outJsonByErrorMsg("保存失败");
		}		
		
	}*/
	
	/**
	 * 创建当天的文件夹
	 * @param rootPath
	 * @return
	 */
	private String createFolderForCurrDay(String rootPath){
		Calendar date = Calendar.getInstance();
		File file = new File(rootPath + File.separator + date.get(Calendar.YEAR)
				+ File.separator + (date.get(Calendar.MONTH)+1) + File.separator
				+ date.get(Calendar.DAY_OF_MONTH));
		if(!file.exists()){//目录不存在则直接创建
			file.mkdirs();
		}
		return file.getAbsolutePath();
	}
	
	@RequestMapping("query")	
	public void query( @RequestParam(required=true,defaultValue="1") Integer page,
			  @RequestParam(required=true,defaultValue="10") Integer rows,
			String taskName,String status  
			) {
		Users user = (Users) this.session.getAttribute("user");
		Map<String, Object> paramMap = new HashMap<String, Object>();
		if("普通用户".equals(getUsersGroup().getUserGroupName())){//普通用户组只能查询自己提交的申请 ，审核组及操作组不受限制
			paramMap.put("applyUserId", user.getUserId());
		}		
		if(!StringUtils.isEmpty(taskName)){
			paramMap.put("taskName", "%"+taskName+"%");
		}
		if(!StringUtils.isEmpty(status)){
			paramMap.put("status", status);
		}		
		PageHelper.startPage(page, rows);
		List<DesensitizeTask> list = desensitizeTaskServiceImpl.getTaskList(paramMap);
		PageInfo<DesensitizeTask> pi = new PageInfo<DesensitizeTask>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	
	@RequestMapping("update")
	public void update(HttpServletRequest request,String id,int status){
		logger.info("id="+id+",status="+status);
		Map<String, Object> map  = new HashMap<String, Object>();
		DesensitizeTask task = desensitizeTaskServiceImpl.getTaskById(id);
		if(task==null){
			this.easyui_outJsonByErrorMsg("不存在的任务或非法请求");
			return;
		}
		Users user = getLoginUser();
		UsersGroup usersGroup = getUsersGroup();
		String userName = user.getUserName();
		String userId = user.getUserId();
		if(status==2){
			if(!"普通用户".equals(usersGroup.getUserGroupName())){
				this.easyui_outJsonByErrorMsg("当前用户无此操作权限。");
				return;
			}
			if(task.getStatus()!=TaskStatus.NEW.getValue()){
				this.easyui_outJsonByErrorMsg("当前任务不是新建状态。");
				return;
			}
		}
		
		
		if(status==3 || status==4){//目标状态是驳回或者审核通过，则要看角色是不是审核用户，并且要看原来状态是不是已申请
			if(!"审核用户".equals(usersGroup.getUserGroupName())){
				this.easyui_outJsonByErrorMsg("当前用户无此操作权限。");
				return;
			}
			if(task.getStatus()!=TaskStatus.SUBMIT.getValue()){
				this.easyui_outJsonByErrorMsg("当前任务不是已申请状态。");
				return;
			}
			task.setAuditUserId(userId);
			task.setAuditName(userName);
		}
		if(status==5 || status==6){
			if(!"操作用户".equals(usersGroup.getUserGroupName())){
				this.easyui_outJsonByErrorMsg("当前用户无此操作权限。");
				return;
			}
			if(status==5 && task.getStatus()!=TaskStatus.AUDIT_PASS.getValue()){
				this.easyui_outJsonByErrorMsg("当前任务不是已审核状态。");
				return;
			}
			if(status==6 && task.getStatus()!=TaskStatus.PROCESSING.getValue()){
				this.easyui_outJsonByErrorMsg("当前任务不是处理中状态。");
				return;
			}
			task.setOpId(userId);
			task.setOpName(userName);
		}
		task.setStatus(status);
		task.setLastUpdateDt(new Date());
		
		
		
		//-------审核通过----------------
		if(status==4){
			
			List<ApplySourceUser> list = applySourceUserServiceImpl.querySourceOrTargetIdsByTaskId(task.getDesensitizeTaskId());
			
			if(null != list && list.size()>=0){
				
				//用户id与源表id获取数据
				
				int lllll =0;
				for(ApplySourceUser applySourceUser:list){
					
					int l = applySourceUserServiceImpl.queryCountIDByUserIdAndstID(applySourceUser.getUserId(),applySourceUser.getSourceTargetId());
					
					if(l<=0){
						String[] stids = new String[1];
						
						stids[0]=applySourceUser.getSourceTargetId();
						
						sourceUserService.insertSelective(stids,((ApplySourceUser)list.get(0)).getUserId());
					}
					
				}
				
			}
			
			
		}
		
		desensitizeTaskServiceImpl.editTask(task);
		//-------------------------
		
		
		map.put("flag", true);
		this.easyui_outJsonByMsg("操作成功。");
	}
	
	public static void main(String[] args) {
		String str = "C:\\Program Files\\Apache Software Foundation\\Tomcat 6.0\\webapps\\sm\\2017\\4\\24";
	}
	
}
