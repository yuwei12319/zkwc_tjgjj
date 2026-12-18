package com.zhhr.controller;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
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
import com.zhhr.service.UsersService;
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

	@Autowired
	private UsersService usersService;

	private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

	/** 脱敏申请审批人默认所属用户组 */
	private static final String AUDITOR_GROUP_NAME = "超级用户组";
	/** 审批人默认登录名 */
	private static final String DEFAULT_AUDITOR_LOGIN = "ADMIN";

	/**
	 * 加载审批人下拉数据（超级用户组下的用户），供脱敏申请表单选择审批人。
	 */
	@RequestMapping(value = "getAuditorList")
	public void getAuditorList() {
		List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
		List<Users> users = usersService.queryUsersByGroupName(AUDITOR_GROUP_NAME);
		if (users != null) {
			for (Users u : users) {
				Map<String, Object> item = new HashMap<String, Object>();
				item.put("userId", u.getUserId());
				item.put("userLogin", u.getUserLogin());
				String name = StringUtils.isEmpty(u.getUserName()) ? u.getUserLogin() : u.getUserName();
				item.put("userName", name);
				result.add(item);
			}
		}
		this.easyui_outJsonList(result);
	}
	
	/**
	 * 设置脱敏申请的审批人。前端已按"超级用户组"选择，这里做服务端补全与兜底：
	 * 有 userId 时按 userId 查回姓名；未选择时默认 ADMIN。
	 */
	private void applyAuditor(DesensitizeTask task, String auditUserId, String auditName) {
		String userId = auditUserId;
		String userName = auditName;
		if (!StringUtils.isEmpty(userId)) {
			Users u = usersService.selectByPrimaryKey(userId);
			if (u != null) {
				userName = u.getUserName();
			}
		}
		if (StringUtils.isEmpty(userId)) {
			Users admin = usersService.selectByUserLogin(DEFAULT_AUDITOR_LOGIN);
			if (admin != null) {
				userId = admin.getUserId();
				userName = admin.getUserName();
			}
		}
		if (StringUtils.isEmpty(userName)) {
			userName = DEFAULT_AUDITOR_LOGIN;
		}
		task.setAuditUserId(userId);
		task.setAuditName(userName);
	}


	@RequestMapping(value="add")
	public String add(){
		return "addTask";
	}
	
	
	@RequestMapping(value="doAdd")
	public void doAdd(HttpServletRequest request,String taskName,String status,String auditUserId,String auditName){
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
			//新建任务统一为 NEW(1)；提交申请时为 SUBMIT(2)
			//申请时选定的审批人；未选择时默认 ADMIN
			applyAuditor(task, auditUserId, auditName);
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
			task.setAuditStage(1);// 待审批人
			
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
	public void doEdit(HttpServletRequest request,String taskName,String desensitizeTaskId,String status,String auditUserId,String auditName){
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
			//申请时选定的审批人；未选择时默认 ADMIN
			applyAuditor(task, auditUserId, auditName);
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
	public void update(HttpServletRequest request,String id,int status,String remark){
		logger.info("id="+id+",status="+status+",remark="+remark);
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
			// 普通用户、超级用户组均可提交申请（新建状态）
			boolean canSubmit = "普通用户".equals(usersGroup.getUserGroupName()) || isAdmin();
			if(!canSubmit){
				this.easyui_outJsonByErrorMsg("当前用户无此操作权限。");
				return;
			}
			if(task.getStatus()!=TaskStatus.NEW.getValue()){
				this.easyui_outJsonByErrorMsg("当前任务不是新建状态。");
				return;
			}
		}
		
		
		if(status==3 || status==4){//目标状态是驳回或者审核通过
			//申请时已选定审批人时，只有该审批人（或ADMIN）可以审核
			String appointedAuditor = task.getAuditUserId();
			boolean isAppointedAuditor = !StringUtils.isEmpty(appointedAuditor)
					&& appointedAuditor.equals(userId);
			boolean canAudit = isAdmin() || isAppointedAuditor
					|| (null != usersGroup.getUserGroupName()
							&& ("审核用户".equals(usersGroup.getUserGroupName())
									|| usersGroup.getUserGroupName().contains("审核")));
			if(!canAudit){
				this.easyui_outJsonByErrorMsg("当前用户不是该申请指定的审批人，无权审核。");
				return;
			}
			if(task.getStatus()!=TaskStatus.SUBMIT.getValue()){
				this.easyui_outJsonByErrorMsg("当前任务不是已申请状态。");
				return;
			}
			//保留申请时选定的审批人；仅对历史未指定审批人的申请用当前审核人补齐
			if(StringUtils.isEmpty(task.getAuditUserId())){
				task.setAuditUserId(userId);
				task.setAuditName(userName);
			}
		}
		if(status==5 || status==6){
			boolean canExecute = isAdmin()
					|| (null != usersGroup.getUserGroupName()
							&& ("操作用户".equals(usersGroup.getUserGroupName())
									|| usersGroup.getUserGroupName().contains("操作")));
			if(!canExecute){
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
		
		// 提交申请、审核驳回时把备注写入任务表 AUDIT_REMARK（不依赖授权记录是否存在）
		if((status==2 || status==3) && !StringUtils.isEmpty(remark)){
			task.setAuditRemark(remark.trim());
		}

		desensitizeTaskServiceImpl.editTask(task);
		//-------------------------

		map.put("flag", true);
		this.easyui_outJsonByMsg("操作成功。");
	}

	/**
	 * 任务中心审批信息查询（按任务中心ID）
	 */
	@RequestMapping("getAuditFlowInfo")
	public void getAuditFlowInfo(String taskId){
		DesensitizeTask query = new DesensitizeTask();
		query.setFilePath(taskId);
		List<DesensitizeTask> list = desensitizeTaskServiceImpl.getTaskListByTask(query);
		if(list == null || list.isEmpty()){
			this.easyui_outJsonByErrorMsg("该任务尚未提交审批申请。");
			return;
		}
		this.easyui_outJson(list.get(0));
	}

	/**
	 * 任务中心二次审批流转
	 * action: 1=审批人通过 2=审批人驳回 3=操作用户通过 4=操作用户驳回
	 * auditStage: 0未提交 1待审批人 2待操作用户 3可执行 4驳回
	 */
	@RequestMapping("auditFlow")
	public void auditFlow(String taskId, int action, String remark){
		logger.info("auditFlow taskId="+taskId+",action="+action);
		// 任务中心ID -> 脱敏审批任务（FILE_PATH 关联）
		DesensitizeTask query = new DesensitizeTask();
		query.setFilePath(taskId);
		List<DesensitizeTask> list = desensitizeTaskServiceImpl.getTaskListByTask(query);
		if(list == null || list.isEmpty()){
			this.easyui_outJsonByErrorMsg("该任务尚未提交审批申请。");
			return;
		}
		DesensitizeTask task = list.get(0);
		Users user = getLoginUser();
		UsersGroup group = getUsersGroup();
		String groupName = group == null ? "" : group.getUserGroupName();
		int stage = task.getAuditStage() == null ? 0 : task.getAuditStage();

		// 权限与阶段校验
		if(action == 1 || action == 2){// 审批人
			boolean canAudit = isAdmin() || groupName.contains("审核");
			if(!canAudit){
				this.easyui_outJsonByErrorMsg("当前用户无审批人权限。");
				return;
			}
			if(stage != 1){
				this.easyui_outJsonByErrorMsg("当前任务不在待审批人阶段。");
				return;
			}
		} else if(action == 3 || action == 4){// 操作用户
			boolean canOp = isAdmin() || groupName.contains("操作");
			if(!canOp){
				this.easyui_outJsonByErrorMsg("当前用户无操作用户权限。");
				return;
			}
			if(stage != 2){
				this.easyui_outJsonByErrorMsg("当前任务不在待操作用户阶段。");
				return;
			}
		} else {
			this.easyui_outJsonByErrorMsg("非法审批操作。");
			return;
		}

		if((action == 2 || action == 4) && StringUtils.isEmpty(remark)){
			this.easyui_outJsonByErrorMsg("驳回必须填写备注信息。");
			return;
		}

		// 阶段推进
		if(action == 1){// 审批人通过 -> 待操作用户
			task.setAuditStage(2);
			task.setAuditUserId(user.getUserId());
			task.setAuditName(user.getUserName());
		} else if(action == 2){// 审批人驳回
			task.setAuditStage(4);
			task.setStatus(TaskStatus.AUDIT_NOT_PASS.getValue());
			task.setAuditUserId(user.getUserId());
			task.setAuditName(user.getUserName());
		} else if(action == 3){// 操作用户通过 -> 可执行
			task.setAuditStage(3);
			task.setStatus(TaskStatus.AUDIT_PASS.getValue());
			task.setOpId(user.getUserId());
			task.setOpName(user.getUserName());
		} else {// 操作用户驳回
			task.setAuditStage(4);
			task.setStatus(TaskStatus.AUDIT_NOT_PASS.getValue());
			task.setOpId(user.getUserId());
			task.setOpName(user.getUserName());
		}
		if(!StringUtils.isEmpty(remark)){
			task.setAuditRemark(remark.trim());
		}
		task.setLastUpdateDt(new Date());
		desensitizeTaskServiceImpl.editTask(task);
		this.easyui_outJsonByMsg("操作成功。");
	}

	public static void main(String[] args) {
		String str = "C:\\Program Files\\Apache Software Foundation\\Tomcat 6.0\\webapps\\sm\\2017\\4\\24";
	}
	
}
