package com.zhhr.controller.task;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.net.MalformedURLException;
import java.net.URLEncoder;
import java.sql.Connection;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

import java.util.Set;

import javax.annotation.Resource;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.alibaba.fastjson.JSON;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.*;
import com.zhhr.service.*;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.quartz.SchedulerException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import plugin.util.JsonUtil;
import plugin.util.Messages;
import plugin.util.SocketUtil;

import com.caucho.hessian.client.HessianProxyFactory;
import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.core.pretreatment.PreTaskManager;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.quartz.QuartzManager;
import com.zhhr.quartz.QuartzTask;
import com.zhhr.rpc.IMaskRPC;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.util.WebservicePostUtil;
import com.zhhr.vo.EasyTreeData;
import com.zhhr.vo.TableTaskErrorinfoBean;
import com.zhhr.vo.TaskBean;
import com.zhhr.vo.TaskStatusPro;
import com.zhhr.vo.TimedTaskBean;

/**
 * @author Administrator
 */
@Controller
@RequestMapping("/task/task")
public class TaskController extends BaseController {

    private static Logger logger = Logger.getLogger(TaskController.class);

    private static final long serialVersionUID = -1865136073382067029L;

    @SuppressWarnings("unused")
    private ServletContext context;

    @Resource
    private TaskService taskService;

    @Resource
    private ColumnPermissionService columnPermissionService;


    @SuppressWarnings("unused")
    @Resource
    private ScanResultsService scanResultsService;

    @Resource
    private SourceTargetDefService sourceTargetDefService;

    @Resource
    private TableTaskService tableTaskService;

    @Resource
    private BaseInfoService baseInfoService;

    @Resource
    private DesensitizeTaskService desensitizeTaskService;
    @Resource
    private TaskMapper taskMapper;

    @Resource
    private FtpTaskService ftpTaskService;

    @Resource
    private FileImportService fileImportService;


    @Resource
    private ParametersMapper parametersMapper;

    @Resource
    private UsersService usersService;

    @Resource
    private UsersGroupService usersGroupService;

    @Resource
    private com.zhhr.service.ApplySourceUserService applySourceUserService;




    @RequestMapping("/getTaskPage")
    public void getTaskPage(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String taskName,
            @RequestParam(required = true, defaultValue = "") String sOrtName,
            @RequestParam(required = true, defaultValue = "") String status,
            @RequestParam(required = true, defaultValue = "") String enforceStartDate,
            @RequestParam(required = true, defaultValue = "") String enforceEndDate,
            @RequestParam(required = true, defaultValue = "") String taskType,
            @RequestParam(required = true, defaultValue = "") String sOrt) {
        // 17-05-25 qsf 后台排序
        // //////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE"
                : request.getParameter("sort");
        sort = LoginSecurityValiUtil.getXmlName(sort);
        String order = (request.getParameter("order") == null) ? "DESC"
                : request.getParameter("order");
        // /////////////////////////////////////////////////
        PageHelper.startPage(page, rows);
        Users user = super.getLoginUser();

        taskName = taskName == null ? taskName : taskName.replace("_", "\\_");

        sOrtName = sOrtName == null ? sOrtName : sOrtName.replace("_", "\\_");

        PageInfo<TaskBean> pi = null;

        UsersGroup usersGroup = getUsersGroup();

        if (usersGroup.getUserGroupName().equals("审核用户")) {
            pi = taskService.getShenheTaskPage(taskName, sOrtName,
                    status, enforceStartDate, enforceEndDate, sOrt, taskType,
                    user.getUserId(), sort, order);
        } else if (usersGroup.getUserGroupName().equals("超级用户组")) {
            pi = taskService.getSuperTaskPage(taskName, sOrtName,
                    status, enforceStartDate, enforceEndDate, sOrt, taskType,
                    user.getUserId(), sort, order);
        } else if (usersGroup.getUserGroupName().equals("脱敏复核组")
                || usersGroup.getUserGroupName().equals("复核操作组")
        ) {
            pi = taskService.getReviewTaskPage(taskName, sOrtName,
                    status, enforceStartDate, enforceEndDate, sOrt, taskType,
                    user.getUserId(), sort, order);
        } else {
            pi = taskService.getTaskPage(taskName, sOrtName,
                    status, enforceStartDate, enforceEndDate, sOrt, taskType,
                    user.getUserId(), sort, order);
        }
		
	/*	Map colMap = new HashMap();
		
		List<ColumnPermission> columPermissionList = columnPermissionService.getColumnPermissionsByUserIdAndPermissType(user.getUserId(), "TASK");
		
		if(null != columPermissionList){
			for(ColumnPermission columnPermission:columPermissionList){
				colMap.put(columnPermission.getColumnCode(),columnPermission.getColumnCode());
				
			//	System.out.println(">>columnPermission.getColumnCode()=:"+columnPermission.getColumnCode());
			}
			
		}else{
			System.out.println("null == columPermissionList");
		}*/


        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
                "yyyy-MM-dd HH:mm:ss");

    }

    @RequestMapping("/getImportTaskPage")
    public void getImportTaskPage(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String taskName,
            @RequestParam(required = true, defaultValue = "") String sOrtName,
            @RequestParam(required = true, defaultValue = "") String status,
            @RequestParam(required = true, defaultValue = "") String enforceStartDate,
            @RequestParam(required = true, defaultValue = "") String enforceEndDate,
            @RequestParam(required = true, defaultValue = "") String taskType,
            @RequestParam(required = true, defaultValue = "") String sOrt) {
        // 17-05-25 qsf 后台排序
        // //////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE"
                : request.getParameter("sort");
        sort = LoginSecurityValiUtil.getXmlName(sort);
        String order = (request.getParameter("order") == null) ? "DESC"
                : request.getParameter("order");
        // /////////////////////////////////////////////////

        PageHelper.startPage(page, rows);
        Users user = super.getLoginUser();

        taskName = taskName == null ? taskName : taskName.replace("_", "\\_");

        sOrtName = sOrtName == null ? sOrtName : sOrtName.replace("_", "\\_");

        UsersGroup usersGroup = getUsersGroup();


        PageInfo<TaskBean> pi = null;

        if (usersGroup.getUserGroupName().equals("超级用户组")) {
            pi = taskService.getSuperImportTaskPage(taskName, sOrtName,
                    status, enforceStartDate, enforceEndDate, sOrt, taskType,
                    user.getUserId(), sort, order);
        } else {
            pi = taskService.getImportTaskPage(taskName, sOrtName,
                    status, enforceStartDate, enforceEndDate, sOrt, taskType,
                    user.getUserId(), sort, order);
        }

        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
                "yyyy-MM-dd HH:mm:ss");

    }

    /**
     * 删除TASK
     *
     * @param ids
     */
    @RequestMapping("delTask")
    public void delTask(
            @RequestParam(required = true, defaultValue = "") String ids) {
        String[] idss = ids.split(",");

        boolean flag1 = false;
        StringBuffer retMesssage = new StringBuffer("");
        for (String id : idss) {
            logger.info("==id==:"+id);
            Task task = taskService.selectByPrimaryKey(id);
            //int flag = taskService.delTask(id);
            int flag = taskService.delBjbankTask(id);
            if (flag >= 1) {
                retMesssage.append(task.getTaskName()).append(";");
                flag1 = true;
            }
            taskService.delTimedTask(id);
            try {
                try {
                    QuartzManager.removeJob(task.getId() + "&" + task.getTaskName());
                } catch (SchedulerException e) {
                    e.printStackTrace();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        //int num=scanResultsMapper.delScanResults(scanResultsIds);
        if (flag1) {
            this.easyui_outJsonByMsg(retMesssage + "删除成功!");
        } else {
            this.easyui_outJsonByMsg(retMesssage + "删除失败!");
        }
    }


    /**
     * 启动任务
     *
     * @param id
     */
    @RequestMapping("/startTask")
    public void startTask(@RequestParam(required = true, defaultValue = "") String id) {

        String localIP = HttpUtils.getLocalIP();

        Task task = taskService.selectByPrimaryKey(id);
        task.setExecuteCondition(localIP);//执行条件字段  放ip
        logger.info("taskID=:" + id + "|localIP=:" + localIP);

        taskService.updateTaskByPrimaryKeySelective(task);
        this.startTask(id, false);
    }

    /**
     * 停止任务
     *
     * @param id
     */
    @RequestMapping("/stopTask")
    public void stopTask(@RequestParam(required = true, defaultValue = "") String id) {

        Task task = taskService.selectByPrimaryKey(id);
        logger.info(task.getTaskName() + " 停止任务！");
        if (null != task) {
            // TaskMsg msg = TaskManager.stopTask(task);
            TaskMsg msg = stoporPauseaTaskRPC(task, "stop");
            if (msg.isSuccess()) {
                this.easyui_outJsonByMsg(msg.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(msg.getMsg());
            }

        }

    }

    /**
     * 停止任务
     *
     * @param id
     */
    @RequestMapping("/stopTaskMessage")
    public void stopTaskMessage(@RequestParam(required = true, defaultValue = "") String id) {

        Task task = taskService.selectByPrimaryKey(id);
        logger.info(task.getTaskName() + " 停止任务！");

        Map<String, String> map = new HashMap<String, String>();
        if (null != task) {
            // TaskMsg msg = TaskManager.stopTask(task);
            TaskMsg msg = stoporPauseaTaskRPC(task, "stop");
            if (msg.isSuccess()) {

                map.put("resultCode", "0000");
                map.put("message", "任务停止成功！");
                logger.info("任务停止成功！：" +
                        "" + JSONObject.fromObject(map).toString());
                this.easyui_outJson(map);

                //this.easyui_outJsonByMsg(msg.getMsg());
            } else {

                map.put("resultCode", "9999");
                map.put("message", "任务停止失败！");
                logger.info("任务停止失败！：" +
                        "" + JSONObject.fromObject(map).toString());
                this.easyui_outJson(map);

                //this.easyui_outJsonByErrorMsg(msg.getMsg());
            }

        }


    }

    /**
     * 停止任务
     *
     * @param id
     */
    @RequestMapping("/stopTask2")
    public void stopTask2(@RequestParam(required = true, defaultValue = "") String id) {

        /**
         * /task/task/stopTask
         */

        StringBuffer apiURL = new StringBuffer();

        Task task = taskService.selectByPrimaryKey(id);

        String IP = task.getExecuteCondition();

        apiURL.append("http://").append(IP).append(":8080/hdm/task/task/stopTaskMessage.do?id=").append(id);

        logger.info("任务停止URL=：" + apiURL);

        com.alibaba.fastjson.JSONObject json = null;
        try {
            json = WebservicePostUtil.sendWebService(apiURL.toString());
            String resultCode = json.getString("resultCode");
            String message = json.getString("message");

            if (null != resultCode && resultCode.equals("0000")) {
                this.easyui_outJsonByMsg("任务停止成功！");
            } else {
                this.easyui_outJsonByMsg("任务停止失败！" + message);
            }

        } catch (Exception e) {
            e.printStackTrace();
            logger.error("任务停止失败！" + e.getMessage());
            this.easyui_outJsonByMsg("任务停止失败！" + e.getMessage());


        }	
		
	/*	sourceTargetDefService.getSourceTargetDefData(scanTaskId)
		
		
    	apiURL.append("?token="+token+"&systemCode="+client_id);
    	apiURL.append("&entity=");
    	try {
			String param1 = URLEncoder.encode("{\"fullname\":\""+fullname+"\",\"username\":\""+username+"\",\"userId\":\""+userId+"\"}","UTF-8");
			apiURL.append(param1);
    	} catch (UnsupportedEncodingException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
    	Map map = new HashMap();
    	map.put("fullname",fullname);
    	map.put("username",username);
    	map.put("userId",userId);
    	com.alibaba.fastjson.JSONObject json=null;
		try {
			json = WebservicePostUtil.sendWebService(apiURL.toString(),map);
		 	String data = json.getString("data");
	    	String Success = json.getString("Success");
	    	clearToken(token);//清除token
	    	if(null!=Success && "true".equals(Success.trim())){
	    		logger.info("创建用户成功！");
	    		return true;	
	    	}else{
	    		logger.error("创建用户失败！");
	    		return false;
	    	}
		} catch (Exception e) {
			e.printStackTrace();
			clearToken(token);//清除token
	    	logger.error("创建用户失败！");
	    	return false;
	    	
			
		}*/

			/* Task task=taskService.selectByPrimaryKey(id);
			 logger.info(task.getTaskName()+" 停止任务！");
			 if(null!=task){
				// TaskMsg msg = TaskManager.stopTask(task);
				 TaskMsg msg = stoporPauseaTaskRPC(task,"stop");
				 if(msg.isSuccess()){
					 this.easyui_outJsonByMsg(msg.getMsg());
				 }
				 else{
					 this.easyui_outJsonByErrorMsg(msg.getMsg());
				 }

			 }*/

    }

    private TaskMsg stoporPauseaTaskRPC(final Task task, final String flag) {
        final TaskMsg msg = new TaskMsg();
        //脱敏服务器ip和端口号
        String ipports = ParamUtil.getParamValue("DISTRIBUTED_IP_PORT");
        //本机ip
        final String localIP = HttpUtils.getLocalIP();
        //如果是重新脱敏清空表任务中的ip

        if ("Y".equals(task.getRunMode()) && ipports != null) {
            // 获取脱敏服务器IP

            String[] urls = ipports.split(",");
            logger.info("任务名：" + task.getTaskName() + " 使用脱敏服务器脱敏：" + ipports);
            final HessianProxyFactory factory = new HessianProxyFactory();
            factory.setOverloadEnabled(true);// 开启方法重载
            for (final String ipport : urls) {
                final String ip = ipport.split(":")[0];
                if (localIP.equals(ip)) {
                    continue;
                }
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String url = "http://" + ipport + "/hdm/maskRPC/maskingRPC.do";
                        try {
                            IMaskRPC maskRPC = (IMaskRPC) factory.create(IMaskRPC.class, url);
                            if ("stop".equals(flag)) {
                                maskRPC.stopTaskRPC(task);
                            } else {
                                maskRPC.pauseTaskRPC(task);
                            }

                            //msg.setSuccess(true);
                            logger.error("分布式调用" + flag + "脱敏任务" + task.getTaskName() + "成功，脱敏服务ip地址为" + ip);
                        } catch (MalformedURLException e) {
                            //msg.setSuccess(false);
                            msg.setMsg("调用" + flag + "脱敏服务" + ip + " 失败！");
                            logger.error("分布式调用" + flag + "脱敏任务" + task.getTaskName() + "失败，脱敏服务ip地址为" + ip);
                            e.printStackTrace();
                        }

                    }
                }).start();
            }
        } else {
            logger.info("任务名：" + task.getTaskName() + " 使用单机脱敏。");

        }
        TaskManager taskManager = new TaskManager();
        TaskMsg tmsg = "stop".equals(flag) ? taskManager.stopTask(task) : taskManager.pauseTask(task);
        return tmsg;

    }

    /**
     * 暂停任务
     *
     * @param id
     */
    @RequestMapping("/pauseTask")
    public void pauseTask(@RequestParam(required = true, defaultValue = "") String id) {

        Task task = taskService.selectByPrimaryKey(id);
        if (null != task) {
            //TaskMsg msg = TaskManager.pauseTask(task);
            TaskMsg msg = stoporPauseaTaskRPC(task, "pause");
            if (msg.isSuccess()) {
                this.easyui_outJsonByMsg(msg.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(msg.getMsg());
            }

        }

    }


    /**
     * 重新执行
     *
     * @param id
     */
    @RequestMapping("/restartTask")
    public void restartTask(@RequestParam(required = true, defaultValue = "") String id) {

        Task task = taskService.selectByPrimaryKey(id);


        if (null != task) {
            String localIP = HttpUtils.getLocalIP();
            task.setExecuteCondition(localIP);//执行条件字段  放ip
            logger.info("taskID=:" + id + "|localIP=:" + localIP);
            taskService.updateTaskByPrimaryKeySelective(task);
            TaskManager.stopTask(task);
            this.startTask(id, true);
        }

    }

    /**
     * 重新执行和执行的公用方法
     *
     * @param id
     */
    private void startTask(String id, boolean flag) {
        Task task = taskService.selectByPrimaryKey(id);

        List<TableTask> table_list = tableTaskService.getTableTaskByTaskId(id);

        if ("DB_STRUCTRUE_MIGRATE".equals(task.getTaskType())) {

        } else if (null != table_list && table_list.size() >= 1) {

            int l = 0;

            for (TableTask table : table_list) {
                //禁用状态：0启用1禁用
                if (table.getDisableStatus() == 0) {
                    l++;
                }
            }

            if (l == 0) {
                this.easyui_outJsonByErrorMsg("启用的表任务为空!");
                return;
            }


        } else {
            this.easyui_outJsonByErrorMsg("表任务为空!");
            return;
        }


        String realPath = request.getSession().getServletContext().getRealPath(
                "");
        SourceTargetDef sourceDef = null;// 源信息
        SourceTargetDef targetDef = null;// 目标信息
        Users user = (Users) session.getAttribute("user");

        UsersGroup usersGroup = (UsersGroup) session.getAttribute("usersGroup");
        //审核用户             普通用户

        logger.info(">>usersGroup.getUserGroupName()=:" + usersGroup.getUserGroupName() + "||id=:" + id);

        if (usersGroup.getUserGroupName().equals("普通用户")) {

            DesensitizeTask desensitizeTask = new DesensitizeTask();

            boolean bl_tag = false;

            desensitizeTask.setFilePath(id);

            List<DesensitizeTask> desensitizeTasks = desensitizeTaskService.getTaskListByMap(desensitizeTask);

            if (null != desensitizeTasks && desensitizeTasks.size() >= 1) {

                for (DesensitizeTask desensitizeTask_new : desensitizeTasks) {

                    /**
                     *1新建  2已申请   3不通过   4通过   5已处理   6已完成 
                     */

                    if (desensitizeTask_new.getStatus() == 4) {
                        bl_tag = true;
                        break;
                    }
                }

            }


            if (bl_tag) {

            } else {
                this.easyui_outJsonByErrorMsg("未审核通过无法执行脱敏!");
                return;
            }

        } else {

            if (usersGroup.getUserGroupName().equals("审核用户")) {
                this.easyui_outJsonByErrorMsg("审核用户无法执行脱敏!");
                return;
            }

        }


        sourceDef = sourceTargetDefService.selectByPrimaryKey(task
                .getSourceId());

        targetDef = sourceTargetDefService.selectByPrimaryKey(task
                .getTargetId());

        // TASK_TYPE
        // 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；
        if (null != task) {
            TaskMsg taskMsg = taskService.checkExecuted(task, sourceDef,
                    targetDef);

            if ("SFTP".equals(sourceDef.getMediaType())) {

            } else {
                if (!("0000".equals(taskMsg.getRetCode()))
                        && !("0001".equalsIgnoreCase(taskMsg.getRetCode()))) {
                    // 失败状态,返回错误码和错误信息
                    this.easyui_outJsonByErrorMsg(taskMsg.getRetCode() + "--"
                            + taskMsg.getRetMessage());
                    return;
                }
            }

            //	TaskManager taskManager=new TaskManager();
            //	TaskMsg msg = taskManager.startTask(task, user, sourceDef,targetDef, realPath, flag);
            //分布式脱敏调用接口
            TaskMsg msg = startTaskByRPC(task, user, sourceDef, targetDef, realPath, flag);
            if (msg.isSuccess()) {
                this.easyui_outJsonByMsg(msg.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(msg.getMsg());
            }

        }
    }



    /**
     * 分布式调用线程池
     *
     * @param task
     * @param user
     * @param sourceDef
     * @param targetDef
     * @param realPath
     * @param flag
     */
    private TaskMsg startTaskByRPC(final Task task, final Users user, final SourceTargetDef sourceDef, final SourceTargetDef targetDef,
                                   final String realPath, final boolean flag) {
        //final TaskMsg msg = new TaskMsg();
        //脱敏服务器ip和端口号
        String ipports = ParamUtil.getParamValue("DISTRIBUTED_IP_PORT");
        //本机ip
        final String localIP = HttpUtils.getLocalIP();
        //如果是重新脱敏清空表任务中的ip

        if ("Y".equals(task.getRunMode()) && ipports != null) {
            // 获取脱敏服务器IP

            String[] urls = ipports.split(",");
            logger.info("任务名：" + task.getTaskName() + " 使用脱敏服务器脱敏：" + ipports);
            final HessianProxyFactory factory = new HessianProxyFactory();
            //factory.setOverloadEnabled(true);// 开启方法重载
            for (final String ipport : urls) {
                final String ip = ipport.split(":")[0];
                if (localIP.equals(ip)) {
                    continue;
                }
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String url = "http://" + ipport + "/hdm/maskRPC/maskingRPC.do";
                        try {
                            IMaskRPC maskRPC = (IMaskRPC) factory.create(IMaskRPC.class, url);
                            maskRPC.startTaskRPC(task, user, sourceDef, targetDef, realPath, flag);
                            //msg.setSuccess(true);
                            logger.info("分布式调用脱敏任务" + task.getTaskName() + "成功，脱敏服务ip地址为" + ip);
                        } catch (MalformedURLException e) {
                            //msg.setSuccess(false);
                            //msg.setMsg("调用脱敏服务" + ip + " 失败！");
                            logger.error("分布式调用脱敏任务" + task.getTaskName() + "失败，脱敏服务ip地址为" + ip);
                            e.printStackTrace();
                        }

                    }
                }).start();
            }
        } else {
            logger.info("任务名：" + task.getTaskName() + " 使用单机脱敏。");

        }
        TaskManager taskManager = new TaskManager();
        TaskMsg tmsg = taskManager.startTask(task, user, sourceDef, targetDef, realPath, flag);
        return tmsg;
    }

    /**
     * 预处理任务
     *
     * @param id
     */
    @RequestMapping("/preTask")
    public void preTask(@RequestParam(required = true, defaultValue = "") String id) {

        Task task = taskService.selectByPrimaryKey(id);
        if (null != task) {
            PreMsg ps = PreTaskManager.startPretreatment(task, super.getLoginUser());
            if (ps.isSuccess()) {
                this.easyui_outJsonByMsg(ps.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(ps.getMsg());
            }

        }

    }

    /**
     * 获取源
     */
    @RequestMapping("getSource")
    public void getSource(@RequestParam(required = true, defaultValue = "") String mediaType) {
        Users user = (Users) session.getAttribute("user");
        List<Map<String, String>> dbSourceMapp = taskService.getSource(mediaType, user.getUserId());
        this.outJsonArray(dbSourceMapp);
    }

    @RequestMapping("getTarget")
    public void getTarget(@RequestParam(required = true, defaultValue = "") String mediaType)
    {
        Users user = (Users) session.getAttribute("user");
        List<Map<String, String>> dbTargetMap = taskService.getTargets(mediaType, user.getUserId());
        this.outJsonArray(dbTargetMap);
    }
    /**
     * 获取目标
     */


    @RequestMapping("getTargets")
    public void getTargets(@RequestParam(required = true, defaultValue = "") String mediaType)
            {
        Users user = (Users) session.getAttribute("user");
        List<Map<String, String>> dbTargetMap = taskService.getTargets(mediaType, user.getUserId());
        this.outJsonArray(dbTargetMap);
    }

    /**
     * 获取扫描
     */
    @RequestMapping("getScann")
    public void getScann(HttpServletResponse resp, @RequestParam(required = true, defaultValue = "") String sourceTargetId) {
        List<Map<String, String>> scanning = null;
        try {
            scanning = taskService.getScann(sourceTargetId);
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.easyui_outJsonList(scanning);
    }

    /**
     * 获取用户
     */
    @RequestMapping("getDbUser")
    public void getDbUser(@RequestParam(required = true, defaultValue = "") String sourceTargetId,
                          @RequestParam(required = true, defaultValue = "") String type,
                          HttpServletResponse resp) {
        try {
            resp.setContentType("textml;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache");
            resp.setHeader("Cache-Control", "no-store");
            resp.setDateHeader("Expires", 0L);
            resp.setHeader("Pragma", "no-cache");
            EasyTreeData dbSourceUserEasyUiData = taskService.getDbUser(sourceTargetId, type);
            String str = JSONArray.fromObject(dbSourceUserEasyUiData).toString();
            PrintWriter out = resp.getWriter();
            out.write(str);
            resp.flushBuffer();
            //this.easyui_outJsonList(dbSourceUserEasyUiData);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 获取用户
     */
    @RequestMapping("getDbUserList")
    public void getDbUserList(@RequestParam(required = true, defaultValue = "") String sourceTargetId,
                              @RequestParam(required = true, defaultValue = "") String type,
                              HttpServletResponse resp) {
        try {
            resp.setContentType("textml;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache");
            resp.setHeader("Cache-Control", "no-store");
            resp.setDateHeader("Expires", 0L);
            resp.setHeader("Pragma", "no-cache");
            List<Map<String, String>> list = taskService.getDbUserList(sourceTargetId, type);
            String str = JSONArray.fromObject(list).toString();
            PrintWriter out = resp.getWriter();
            out.write(str);
            resp.flushBuffer();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * MS脱敏方式模块使用
     * 获取库到文件扫描结果中源用户和目标的对应关系
     */
    @SuppressWarnings("rawtypes")
    @RequestMapping("getDbToFileList")
    public void getDbToFileList(@RequestParam(required = true, defaultValue = "") String taskName,
                                @RequestParam(required = true, defaultValue = "") String targetId,
                                HttpServletResponse resp) {
        try {
            resp.setContentType("textml;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache");
            resp.setHeader("Cache-Control", "no-store");
            resp.setDateHeader("Expires", 0L);
            resp.setHeader("Pragma", "no-cache");
            //源用户和目标路径对应信息
            Map<String, String> userMap = null;
            //重复源用户检测
            Map<String, String> sameUserMap = new HashMap<String, String>();
            //源用户和目标路径对应信息
            List<Map<String, String>> userList = new ArrayList<Map<String, String>>();
            //扫描结果
//			List<ScanResults> list = scanResultsService.queryScanResult(taskName);
            List<ApplyTable> list = baseInfoService.getImportApplyTableByNo(taskName);
            //目标文件夹
            SourceTargetDef targetDef = sourceTargetDefService.selectByPrimaryKey(targetId);
//			ScanResults scanResults = null;
            ApplyTable applyTable = null;
            String tableOwner = null;
            if (list != null && !"".equals(list)) {
                for (Iterator it = list.iterator(); it.hasNext(); ) {
                    applyTable = (ApplyTable) it.next();
                    tableOwner = applyTable.getTableOwner();
                    if (sameUserMap.get(tableOwner) == null) {
                        sameUserMap.put(tableOwner, tableOwner);
                        if (targetDef.getFilePath() != null && !"".equals(targetDef.getFilePath())) {
                            userMap = new HashMap<String, String>();
                            userMap.put("tableOwner", tableOwner);
                            userMap.put("targetOwner", targetDef.getFilePath());
                            userList.add(userMap);
                        }
                    }
                }
            }
//			List<Map<String,String>> list = taskService.getSourceTargetDbUserList(scanTaskId);
            String str = JSONArray.fromObject(userList).toString();
            PrintWriter out = resp.getWriter();
            out.write(str);
            resp.flushBuffer();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 获取源用户
     */
    @RequestMapping("getmodSourceUser")
    public void getmodSourceUser(@RequestParam(required = true, defaultValue = "") String taskId,
                                 @RequestParam(required = true, defaultValue = "") String type,
                                 HttpServletResponse resp) {
        try {
            resp.setContentType("textml;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache");
            resp.setHeader("Cache-Control", "no-store");
            resp.setDateHeader("Expires", 0L);
            resp.setHeader("Pragma", "no-cache");
            EasyTreeData dbSourceUserEasyUiData = taskService.getSourceUser(taskId, type);
            String str = JSONArray.fromObject(dbSourceUserEasyUiData).toString();
            PrintWriter out = resp.getWriter();
            out.write(str);
            resp.flushBuffer();
            //this.easyui_outJsonList(dbSourceUserEasyUiData);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 获取URL
     */
    @RequestMapping("getFileUrl")
    public void getFileUrl(@RequestParam(required = true, defaultValue = "") String sourceTargetId,
                           @RequestParam(required = true, defaultValue = "") String type,
                           @RequestParam(required = true, defaultValue = "") String taskType,
                           HttpServletResponse resp) {
        try {
            resp.setContentType("textml;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache");
            resp.setHeader("Cache-Control", "no-store");
            resp.setDateHeader("Expires", 0L);
            resp.setHeader("Pragma", "no-cache");
            EasyTreeData dbSourceUserEasyUiData = taskService.getFileUrl(sourceTargetId, type, taskType);
            String str = JSONArray.fromObject(dbSourceUserEasyUiData).toString();
            PrintWriter out = resp.getWriter();
            out.write(str);
            resp.flushBuffer();
            //this.easyui_outJsonList(dbSourceUserEasyUiData);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 添加任务
     */
    @SuppressWarnings("unused")
    @RequestMapping("addTask")
    public void addTask(@RequestParam(required = true, defaultValue = "") String sourceTableOwner,
                        @RequestParam(required = true, defaultValue = "") String targetTableOwner
            , TimedTaskBean taskvo, @RequestParam(value = "uploadFile", required = false) MultipartFile file) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        Users user = (Users) this.session.getAttribute("user");

        //校验：所选数据源必须有审核通过的脱敏申请（ADMIN/超级用户组免校验）
        if (!isAdmin()) {
            boolean passed = applySourceUserService.hasPassedApply(user.getUserId(), taskvo.getSourceId());
            if (!passed) {
                this.easyui_outJsonByErrorMsg("该数据源尚无审核通过的脱敏申请，不能创建脱敏执行任务。");
                return;
            }
        }

        String id = UUIDUtil.getUUID();
        taskvo.setId(id);
        taskvo.setTimed_id(UUIDUtil.getUUID());

        Task task1 = taskService.checkTaskName(id, taskvo.getTaskName(), user.getUserId());
        if (task1 != null) {
            this.easyui_outJsonByErrorMsg("任务名称重复!");
            return;
        }

        Task task = vo2object(taskvo);

        String flag = taskService.addTaskFile(id, sourceTableOwner, targetTableOwner, task, user.getUserId(), file);
        int rows = 0;
        if (taskvo.getExecuteWay() == 1) {
            Date startTime = sdf.parse(taskvo.getStart_time());
            Date endTime = sdf.parse(taskvo.getEnd_time());
            Calendar firstCal = Calendar.getInstance();
            firstCal.setTime(startTime);

            Calendar lastCal = Calendar.getInstance();
            lastCal.setTime(endTime);

            String years = String.valueOf(firstCal.get(Calendar.YEAR)) + "-" + String.valueOf(lastCal.get(Calendar.YEAR));
            String months = String.valueOf((firstCal.get(Calendar.MONTH) + 1)) + "-" + String.valueOf((lastCal.get(Calendar.MONTH) + 1));
            String time1 = taskvo.getExec_time1();
            String time2 = taskvo.getExec_time2();
            String arr[] = time2.split(":");

            String cron_ex = "";
            if (taskvo.getExec_type() == 1) {//月日时
                //0 30 1 10 * ? 2016-2017
                cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " " + time1 + " " + months + " ? " + years;


                taskvo.setCron_expression(cron_ex);
                rows = taskService.addTimedTask(taskvo);
            } else if (taskvo.getExec_type() == 2) {//月周时
                //0 15 10 ? * MON-FRI 2017-2017

                String workDays = taskvo.getWorkDays();

                StringBuffer weeks = new StringBuffer();

                if (null != workDays && !"".equals(workDays.trim())) {
                    String[] workDays2 = workDays.split(";");
                    for (String workDay : workDays2) {

                        logger.info(workDays);

                        String time11 = workDay;

                        weeks.append(time11).append(",");

                        logger.info("cron_ex==:" + cron_ex);


                        //String id2 = UUIDUtil.getUUID();
                        //	String time_id2 = UUIDUtil.getUUID();
                        //taskvo.setId(id2);

                        //taskvo.setTimed_id(time_id2);

                    }

                    //	taskvo.setExec_time1(time11);
                    //	taskvo.setExec_time2(time22);
                    //	0 0 1 ? * MON 2020-2020
                    cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? * " + time1 + " " + years;
                    if (null != weeks && weeks.length() >= 1) {

                        //	0 0 1 ? * MON,TUE,WED 2020-2020
                        String new_weeks = weeks.substring(0, weeks.length() - 1);
                        cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? * " + new_weeks + " " + years;
                        taskvo.setExec_time1(new_weeks.replace(",", ";"));
                    }

                    taskvo.setCron_expression(cron_ex);

                    rows = taskService.addTimedTask(taskvo);

                    try {
                        String path = request.getSession().getServletContext().getRealPath("");
                        QuartzTask job = new QuartzTask();

                        logger.info(task.getId() + "&" + taskvo.getTaskName());
                        QuartzManager.addJob(task.getId() + "&" + taskvo.getTaskName(), job, taskvo, taskService, sourceTargetDefService, user, path);
                    } catch (SchedulerException e) {
                        e.printStackTrace();
                    } catch (ParseException e) {
                        e.printStackTrace();
                    }

                } else {

                    cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? * " + time1 + " " + years;
                    //cron_ex = "0 "+Integer.parseInt(arr[1])+" "+Integer.parseInt(arr[0])+" * "+months+" ? "+years;

                    taskvo.setCron_expression(cron_ex);
                    rows = taskService.addTimedTask(taskvo);
                }


            } else if (taskvo.getExec_type() == 3) {//时间段
                //0 30 1 * * ? *
                cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " * " + months + " ? " + years;

                taskvo.setCron_expression(cron_ex);
                rows = taskService.addTimedTask(taskvo);
            }

        }


        if ("success".equals(flag)) {
            if (taskvo.getExecuteWay() == 1) {


                if (taskvo.getExec_type() == 2) {//月周时
                    //0 15 10 ? * MON-FRI 2017-2017

                    String workDays = taskvo.getWorkDays();


                    if (null != workDays && !"".equals(workDays.trim())) {

                    } else {

                        try {
                            String path = request.getSession().getServletContext().getRealPath("");
                            QuartzTask job = new QuartzTask();
                            QuartzManager.addJob(task.getId() + "&" + taskvo.getTaskName(), job, taskvo, taskService, sourceTargetDefService, user, path);
                        } catch (SchedulerException e) {
                            e.printStackTrace();
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                } else {

                    try {
                        String path = request.getSession().getServletContext().getRealPath("");
                        QuartzTask job = new QuartzTask();
                        QuartzManager.addJob(task.getId() + "&" + taskvo.getTaskName(), job, taskvo, taskService, sourceTargetDefService, user, path);
                    } catch (SchedulerException e) {
                        e.printStackTrace();
                    } catch (ParseException e) {
                        e.printStackTrace();
                    }
                }

            }
            this.easyui_outJsonByMsg("增加成功");
            PreMsg ps = PreTaskManager.startPretreatment(task, super.getLoginUser());
            return;
        } else {
            this.easyui_outJsonByErrorMsg("创建失败:" + flag);
        }
    }

    /**
     * 获取URL
     */
    @RequestMapping("getTimedTaskByTaskId")
    public void getTimedTaskByTaskId(@RequestParam(required = true, defaultValue = "") String Id,
                                     HttpServletResponse resp) {
        try {
            resp.setContentType("textml;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache");
            resp.setHeader("Cache-Control", "no-store");
            resp.setDateHeader("Expires", 0L);
            resp.setHeader("Pragma", "no-cache");
            TimedTaskBean taskvo = taskService.getTimedTaskByTaskId(Id);
            String str = JSONArray.fromObject(taskvo).toString();
            PrintWriter out = resp.getWriter();
            out.write(str);
            resp.flushBuffer();
            //this.easyui_outJsonList(dbSourceUserEasyUiData);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 根据开始时间和结束时间返回时间段内的时间集合
     *
     * @param beginDate
     * @param endDate
     * @return List
     */
    public static String getDatesBetweenTwoDate(Date beginDate, Date endDate) {
        StringBuffer sb = new StringBuffer();
        sb.append(beginDate);// 把开始时间加入集合  
        Calendar cal = Calendar.getInstance();
        // 使用给定的 Date 设置此 Calendar 的时间  
        cal.setTime(beginDate);
        boolean bContinue = true;
        while (bContinue) {
            // 根据日历的规则，为给定的日历字段添加或减去指定的时间量  
            cal.add(Calendar.DAY_OF_MONTH, 1);
            // 测试此日期是否在指定日期之后  
            if (endDate.after(cal.getTime())) {
                sb.append(cal.getTime());
            } else {
                break;
            }
        }
        return sb.toString();
    }

    private Task vo2object(TimedTaskBean taskvo) {
        if (taskvo == null) {
            return null;
        }
        Task task = new Task();
        task.setId(taskvo.getId());
        task.setTaskNo(taskvo.getTaskNo());
        task.setTaskName(taskvo.getTaskName());
        task.setTaskType(taskvo.getTaskType());
        task.setSourceId(taskvo.getSourceId());
        task.setTargetId(taskvo.getTargetId());
        task.setScanTaskId(taskvo.getScanTaskId());
        task.setTemplateId(taskvo.getTemplateId());
        task.setThreadCount(taskvo.getThreadCount());
        task.setTruncatetgtdata(taskvo.getTruncatetgtdata());
        task.setExecuteType(taskvo.getExecuteType());
        task.setExecuteWay(taskvo.getExecuteWay());
        task.setStartDate(taskvo.getStartDate());
        task.setEndDate(taskvo.getEndDate());
        task.setNextTimeExecuteDate(taskvo.getNextTimeExecuteDate());
        task.setStatus(taskvo.getStatus());
        task.setSumTotal(taskvo.getSumTotal());
        task.setCompleteTotal(taskvo.getCompleteTotal());
        task.setDescription(taskvo.getDescription());
        task.setLastUpdateDate(taskvo.getLastUpdateDate());
        task.setLastUpdatedBy(taskvo.getLastUpdatedBy());
        task.setCreationDate(taskvo.getCreationDate());
        task.setCreatedBy(taskvo.getCreatedBy());
        task.setAttribute1(taskvo.getAttribute1());
        task.setAttribute2(taskvo.getAttribute2());
        task.setAttribute3(taskvo.getAttribute3());
        task.setAttribute4(taskvo.getAttribute4());
        task.setAttribute5(taskvo.getAttribute5());
        task.setAttribute6(taskvo.getAttribute6());
        task.setAttribute7(taskvo.getAttribute7());
        task.setAttribute8(taskvo.getAttribute8());
        task.setAttribute9(taskvo.getAttribute9());
        task.setAttribute10(taskvo.getAttribute10());
        task.setDropTmp(taskvo.getDropTmp());
        task.setExecuteCount(taskvo.getExecuteCount());
        task.setRebuildTarget(taskvo.getRebuildTarget());
        task.setSynTag(taskvo.getSynTag());
        task.setSplitNumber(taskvo.getSplitNumber());
        task.setSubmitNumber(taskvo.getSubmitNumber());
        task.setExecuteCondition(taskvo.getExecuteCondition());
        task.setSkipSucceed(taskvo.getSkipSucceed());
        task.setPretreatmentCount(taskvo.getPretreatmentCount());
        task.setRetmessage(taskvo.getRetmessage());
        task.setPretreatmentLock(taskvo.getPretreatmentLock());
        task.setIsResume(taskvo.getIsResume());
        task.setSkipDirtyData(taskvo.getSkipDirtyData());
        task.setSkipTmptab(taskvo.getSkipTmptab());
        task.setIsSysCount(taskvo.getIsSysCount());
        if (taskvo.getTgtTmpTableSpace() != null && !",".equals(taskvo.getTgtTmpTableSpace())) {
            task.setTgtTmpTableSpace(taskvo.getTgtTmpTableSpace());
        }
        task.setRulesPath(taskvo.getRulesPath());
        task.setInterfaceUrl(taskvo.getInterfaceUrl());
        task.setTimeDiffent(taskvo.getTimeDiffent());
        task.setDataBase(taskvo.getDataBase());
        task.setAllTab(taskvo.getAllTab());
        task.setRunMode(taskvo.getRunMode());
        return task;
    }

    /**
     * 算法模板
     */
    @RequestMapping("getAlgorithmTemplate")
    public void getAlgorithmTemplate(@RequestParam(required = true, defaultValue = "") String scanTaskId,
                                     @RequestParam(required = true, defaultValue = "") String sourceId) {

        Users users = (Users) session.getAttribute("user");

        List<ScanTemplate> scanCurrentTemplateList = taskService.getAlgorithmTemplate(users, scanTaskId, sourceId);
        this.easyui_outJsonList(scanCurrentTemplateList);
    }

    /**
     * 获取列任务
     */
    @RequestMapping("getColumnTask")
    public void getColumnTask(@RequestParam(required = true, defaultValue = "") String tableId) {
        List<TableColumnsTask> columnList = taskService.getColumnTask(tableId);
        PageInfo<TableColumnsTask> pi = new PageInfo<TableColumnsTask>(columnList);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 获取任务
     */
    @RequestMapping("getTaskByTaskId")
    public void getTaskByTaskId(@RequestParam(required = true, defaultValue = "") String taskId) {
        Task task = taskService.selectByPrimaryKey(taskId);
        this.easyui_outJson(task);
    }

    /**
     * 修改任务
     */
    @RequestMapping("updateByPrimaryKeySelective")
    public void updateByPrimaryKeySelective(TimedTaskBean taskvo, String releation,
                                            @RequestParam(value = "uploadFile", required = false) MultipartFile file) throws Exception {


        UsersGroup usersGroup = getUsersGroup();

        if (usersGroup.getUserGroupName().equals("审核用户")) {

            this.easyui_outJsonByMsg("审核用户,无权修改!");
            return;
        }


        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        Users user = (Users) session.getAttribute("user");
        Task task = vo2object(taskvo);
        int retNum = taskService.getPrepareRel(task.getId(), releation);
        Task task1 = taskService.selectByPrimaryKey(task.getId());
        String msg = taskService.updateFile(task, releation, user.getUserId(), file);
        if (taskvo.getExecuteWay() == 1) {
            Date startTime = sdf.parse(taskvo.getStart_time());
            Date endTime = sdf.parse(taskvo.getEnd_time());
            Calendar firstCal = Calendar.getInstance();
            firstCal.setTime(startTime);

            Calendar lastCal = Calendar.getInstance();
            lastCal.setTime(endTime);

            String years = String.valueOf(firstCal.get(Calendar.YEAR)) + "-" + String.valueOf(lastCal.get(Calendar.YEAR));
            String months = String.valueOf((firstCal.get(Calendar.MONTH) + 1)) + "-" + String.valueOf((lastCal.get(Calendar.MONTH) + 1));
            String time1 = taskvo.getExec_time1();
            String time2 = taskvo.getExec_time2();
            String arr[] = time2.split(":");
            int rows = 0;
            String cron_ex = "";
            if (taskvo.getExec_type() == 1) {//月日时
                //0 30 1 10 * ? 2016-2017
                cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " " + time1 + " " + months + " ? " + years;
                taskvo.setCron_expression(cron_ex);
                rows = taskService.updateTimedTask(taskvo);

            } else if (taskvo.getExec_type() == 2) {//月周时
                String workDays = taskvo.getWorkDays();
                StringBuffer weeks = new StringBuffer();
                if (null != workDays && !"".equals(workDays.trim())) {
                    String[] workDays2 = workDays.split(";");
                    for (String workDay : workDays2) {
                        logger.info(workDays);
                        String time11 = workDay;

                        weeks.append(time11).append(",");
                    }

                    cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? * " + time1 + " " + years;
                    if (null != weeks && weeks.length() >= 1) {

                        //	0 0 1 ? * MON,TUE,WED 2020-2020
                        String new_weeks = weeks.substring(0, weeks.length() - 1);
                        cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? * " + new_weeks + " " + years;
                        taskvo.setExec_time1(new_weeks.replace(",", ";"));
                    }
                    taskvo.setCron_expression(cron_ex);
                    rows = taskService.updateTimedTask(taskvo);

                } else {
                    cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? * " + time1 + " " + years;

                    taskvo.setCron_expression(cron_ex);
                    rows = taskService.updateTimedTask(taskvo);
                }

            } else if (taskvo.getExec_type() == 3) {//时间段
                //0 30 1 * * ? *
                cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " * " + months + " ? " + years;
                taskvo.setCron_expression(cron_ex);
                rows = taskService.updateTimedTask(taskvo);

            }

            if (rows > 0) {
                try {
                    String path = request.getSession().getServletContext().getRealPath("");
                    QuartzTask job = new QuartzTask();
                    QuartzManager.modifyJobTime(task.getId() + "&" + taskvo.getTaskName(), job, taskvo, taskService, sourceTargetDefService, user, path);
                } catch (SchedulerException e) {
                    e.printStackTrace();
                } catch (ParseException e) {
                    e.printStackTrace();
                }
            }
        } else {
            taskService.deleteTimedTask(task.getId());
         //   QuartzManager.removeJob(task.getId() + "&" + taskvo.getTaskName());
        }
        if ("success".equalsIgnoreCase(msg)) {
            this.easyui_outJsonByMsg("保存成功");
            //编辑只要执行脱敏,是否抓全部表 
            if (!task.getExecuteType().equals(task1.getExecuteType())
                    || !task.getAllTab().equals(task1.getAllTab())) {
                //PreMsg ps = PreTaskManager.startPretreatment(task,super.getLoginUser());
                taskService.updateTableTasks(task, task1);
            }
            //编辑是否跳过脏数据,是否取自系统表直接更新表任务的数据
            if (!task.getSkipDirtyData().equals(task1.getSkipDirtyData())
                    || !task.getIsSysCount().equals(task1.getIsSysCount())
                    || (task.getThreadCount() != task1.getThreadCount())
                    || (task.getTruncatetgtdata() != task1.getTruncatetgtdata())) {
                taskService.updateSkipDirtyDataOrIsSysCount(task, task1);
            }
            //修改用户关系重新预处理
            if (retNum == 0) {
                //PreMsg ps = PreTaskManager.startPretreatment(task,super.getLoginUser());
            } else {//更新表任务
                taskService.updateTableTask(task);
            }
        } else {
            this.easyui_outJsonByErrorMsg("保存失败:" + msg);
        }
    }

    /**
     * 获取任务源目标
     */
    @SuppressWarnings("rawtypes")
    @RequestMapping("getSourceTargetById")
    public void getSourceTargetById(@RequestParam(required = true, defaultValue = "") String Id,
                                    @RequestParam(required = true, defaultValue = "") String mediaType) {

        String userId = ((Users) (session.getAttribute("user"))).getUserId();
        List<Map> list = taskService.getSourceTargetById(Id, mediaType, userId);
        this.easyui_outJsonList(list);
    }

    /**
     * 脱敏配置扫描
     */
    @SuppressWarnings("rawtypes")
    @RequestMapping("getScanTask")
    public void getScanTask(@RequestParam(required = true, defaultValue = "") String scanTaskId) {
        List<Map> list = taskService.getScanTask(scanTaskId);
        this.easyui_outJsonList(list);
    }

    /**
     * 算法模板
     *
     * @param templateId
     */
    @SuppressWarnings("rawtypes")
    @RequestMapping("getTemplate")
    public void getTemplate(@RequestParam(required = true, defaultValue = "") String templateId) {
        List<Map> list = taskService.getTemplate(templateId);
        this.easyui_outJsonList(list);
    }

    /**
     * 获取关系
     *
     */
    @RequestMapping("getTaskTabOwnerReltion")
    public void getTaskTabOwnerReltion(@RequestParam(required = true, defaultValue = "") String taskId) {
        List<TaskTabownerRelation> list = taskService.getTaskTabOwnerReltion(taskId);
        this.easyui_outJsonList(list);
    }

    /**
     * 查看状态
     */
    @RequestMapping("lookTaskStatus")
    public void lookTaskStatus(@RequestParam(required = true, defaultValue = "") String taskId) {
        TaskStatusPro taskStatusPro = taskService.lookTaskStatus(taskId);
        this.easyui_outJson(taskStatusPro);
    }

    /**
     * 修改状态
     */
    @RequestMapping("modStatus")
    public void modStatus(@RequestParam(required = true, defaultValue = "") String taskId,
                          @RequestParam(required = true, defaultValue = "") String status) {
        int flag = taskService.modStatus(taskId, status);
        if (flag > 0) {
            this.easyui_outJsonByMsg("状态修改成功!");
        } else {
            this.easyui_outJsonByErrorMsg("状态修改失败!");
        }
    }

    /**
     * 获取表空间
     */
    @SuppressWarnings("unused")
    @RequestMapping("getTablespaceByTaskId")
    public void getTablespaceByTaskId(@RequestParam(required = true, defaultValue = "") String taskId,
                                      @RequestParam(required = true, defaultValue = "") String type,
                                      HttpServletResponse resp) {
        try {
            resp.setContentType("textml;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache");
            resp.setHeader("Cache-Control", "no-store");
            resp.setDateHeader("Expires", 0L);
            resp.setHeader("Pragma", "no-cache");
            Users user = (Users) session.getAttribute("user");
            Task task = taskService.selectByPrimaryKey(taskId);
            String stid = "";
            if ("SOURCE".equals(type)) {
                stid = task.getSourceId();
            } else if ("TARGET".equals(type)) {
                stid = task.getTargetId();
            }
            SourceTargetDef sourceTargetDef = sourceTargetDefService.selectByPrimaryKey(stid);
            EasyTreeData dbSourceUserEasyUiData = null;
            if ("ORACLE".equals(sourceTargetDef.getDataBase())) {
                dbSourceUserEasyUiData = taskService.getTablespaceByTaskId(taskId, type);
            } else {
                dbSourceUserEasyUiData = taskService.getDB2TablespaceByTaskId(taskId, type);
            }
            String str = JSONArray.fromObject(dbSourceUserEasyUiData).toString();
            PrintWriter out = resp.getWriter();
            out.write(str);
            resp.flushBuffer();
        } catch (IOException e) {

            e.printStackTrace();
        }

    }

    /**
     * 添加库结构迁移
     */
    @RequestMapping("addDbStructureTask")
    public void addDbStructureTask(@RequestParam(required = true, defaultValue = "") String sourceTableOwner,
                                   @RequestParam(required = true, defaultValue = "") String targetTableOwner
            , DbStructure dbStructure) {
        Users user = super.getLoginUser();
        int flag = taskService.addDbStructureTask(sourceTableOwner, targetTableOwner, dbStructure, user);
        if (flag > 0) {
            this.easyui_outJsonByMsg("添加成功!");
        } else {
            this.easyui_outJsonByErrorMsg("添加失败!");
        }
    }

    /**
     * 获取版本
     */
    @RequestMapping("getVer")
    public void getVer(@RequestParam(required = true, defaultValue = "") String taskId,
                       @RequestParam(required = true, defaultValue = "") String type,
                       @RequestParam(required = true, defaultValue = "") String database) {
        List<Map<String, String>> list = taskService.getVer(taskId, type, database);
        this.easyui_outJsonList(list);
    }

    /**
     * 获取类型
     */
    @RequestMapping("getOptType")
    public void getOptType(@RequestParam(required = true, defaultValue = "") String taskId) {
        List<Map<String, String>> list = taskService.getOptType(taskId);
        this.easyui_outJsonList(list);
    }

    /**
     * 查询DbStructure
     *
     * @param taskId
     */
    @RequestMapping("getFileMes")
    public void getFileMes(@RequestParam(required = true, defaultValue = "") String taskId) {
        DbStructure dbStructure = taskService.getFileMes(taskId);
        this.easyui_outJson(dbStructure);
    }

    /*
     * 获取表空间关系
     */
    @RequestMapping("getSourceTableSpaceRel")
    public void getSourceTableSpaceRel(@RequestParam(required = true, defaultValue = "") String taskId) {
        List<TaskTableSpaceReleation> list = taskService.getSourceTableSpaceRel(taskId);
        this.easyui_outJsonList(list);
    }

    /**
     * 编辑
     */
    @SuppressWarnings("unused")
    @RequestMapping("modDbStructureTask")
    public void modDbStructureTask(@RequestParam(required = true, defaultValue = "") String sourceTableOwner,
                                   @RequestParam(required = true, defaultValue = "") String targetTableOwner
            , DbStructure dbStructure) {
        Users user = super.getLoginUser();
        int flag = taskService.modDbStructureTask(sourceTableOwner, targetTableOwner, dbStructure, user);
        this.easyui_outJsonByMsg("成功");
    }

    /**
     * 发送成功SOCKET
     */
    @RequestMapping("callSockSucc")
    public void callSockSucc(@RequestParam(required = true, defaultValue = "") String taskId) {
        Task task = taskService.selectByPrimaryKey(taskId);
        List<Map<String, String>> scanResAttri1 = taskService.getScanResAttrByTaskId(taskId);

        ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
        //发送短信
        String smsContact = Messages.getString("sms.mobile");

        //任务单号[taskNo]的脱敏任务结束，时间：endTime，耗时processTime。
        String messageString = Messages.getString("sms.ZxFileToFileEnd");

        String taskId1 = scanResAttri1.get(0).get("ATTRIBUTE1").split(",")[1];
        ZxBaseInfo zxbaseInfo = zxBaseInfoMapper.selectByPrimaryKey(taskId1);

        messageString = messageString.replace("taskNo", zxbaseInfo.getTaskNo());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        messageString = messageString.replace("endTime", sdf.format(task.getEndDate()));

        long startDate = task.getStartDate().getTime();
        long endDate = task.getEndDate().getTime();
        long time = endDate - startDate;

        String dateStr = formatTime(time);

        messageString = messageString.replaceAll("processTime", dateStr);

        try {
            if (smsContact.contains(",")) {
                String smsContactArr[] = smsContact.split(",");
                for (int i = 0; i < smsContactArr.length; i++) {
                    System.out.println("手机号：" + smsContactArr[i]);
                    SocketUtil.sendSms(smsContactArr[i], messageString);
                }
            } else {
                SocketUtil.sendSms(smsContact, messageString);
            }
        } catch (Exception e) {
            logger.error("发送短信失败!");
        }
        SocketUtil.callSocketServer(Messages.getString("sms.SocketServerIp"), Integer.parseInt(Messages.getString("sms.SocketServerPort")), "*#huarui#*|" + zxbaseInfo.getTaskNo() + "|1");
    }

    public static String formatTime(Long ms) {
        Integer ss = 1000;
        Integer mi = ss * 60;
        Integer hh = mi * 60;
        Integer dd = hh * 24;

        Long day = ms / dd;
        Long hour = (ms - day * dd) / hh;
        Long minute = (ms - day * dd - hour * hh) / mi;
        Long second = (ms - day * dd - hour * hh - minute * mi) / ss;
        Long milliSecond = ms - day * dd - hour * hh - minute * mi - second * ss;

        StringBuffer sb = new StringBuffer();
        if (day > 0) {
            sb.append(day + "天");
        }
        if (hour > 0) {
            sb.append(hour + "小时");
        }
        if (minute > 0) {
            sb.append(minute + "分");
        }
        if (second > 0) {
            sb.append(second + "秒");
        }
        if (milliSecond > 0) {
            sb.append(milliSecond + "毫秒");
        }
        return sb.toString();
    }

    /**
     * 编辑
     *
     * @throws Exception
     */
    @RequestMapping("getTemTableSpace")
    public void getTemTableSpace(@RequestParam(required = true, defaultValue = "") String targetId) throws Exception {
        SourceTargetDef sourceTargetDef = sourceTargetDefService.selectByPrimaryKey(targetId);
        List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();
        if (sourceTargetDef.getDataBase().equals("ORACLE") || sourceTargetDef.getDataBase().equals("DB2")
                || sourceTargetDef.getDataBase().equals("DB2DPF")
        ) {
            ConnectionBroker cb = new ConnectionBroker();
            Connection connection = cb.makeConnection(targetId, null);
            List<Map<String, Object>> list = DBUtils.getTargetTableSpaces(connection, sourceTargetDef.getDataBase());
            if (list.size() <= 0) {
                Map<String, String> map = new HashMap<String, String>();
                map.put("code", "");
                map.put("value", "--请选择--");
                list1.add(map);
                this.easyui_outJsonList(list1);
            } else {
                Map<String, String> select = new HashMap<String, String>();
                select.put("code", "");
                select.put("value", "--请选择--");
                list1.add(select);
                for (Map<String, Object> map : list) {
                    String tbsName = (String) map.get("TBSNAME");
                    String tbsSize = (String) map.get("TBSSIZE");
                    Map<String, String> map1 = new HashMap<String, String>();
                    map1.put("code", tbsName);
                    map1.put("value", "表空间:" + tbsName + " 可用大小:" + tbsSize + "MB");
                    list1.add(map1);
                }
                this.easyui_outJsonList(list1);
            }
        } else if (sourceTargetDef.getDataBase().equals("DB2DPF")) {
            this.easyui_outJsonByMsg("DB2DPF");
        } else {
            this.easyui_outJsonByMsg("otherDataBase");
        }
    }

    /*************************************李果文添加查询本地脱敏成功的任务*************************************/
    @SuppressWarnings({"unchecked", "rawtypes"})
    @RequestMapping("getTaskName")
    public void getTaskName() {

        List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();

        List<Map<String, String>> list = taskService.getTaskName();

        for (Map<String, String> map : list) {
            String taskName = map.get("taskName");
            String id = map.get("id");
            Map map1 = new HashMap();
            map1.put("code", id);
            map1.put("value", taskName);
            list1.add(map1);
        }
        this.easyui_outJsonList(list1);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @RequestMapping("getOwners")
    public void getOwners(String taskId) {

        List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();
        if (!"".equals(taskId)) {
            List<TableTask> list = tableTaskService.getTableTaskByTaskId(taskId);
            String tableOwner = "";
            Map<String, String> map = new HashMap<String, String>();
            for (TableTask tableTask : list) {
                tableOwner = tableTask.getTableOwner();
                if (!map.containsKey(tableOwner)) {
                    Map map1 = new HashMap();
                    map1.put("code", tableOwner);
                    map1.put("value", tableOwner);
                    list1.add(map1);
                    map.put(tableOwner, tableOwner);
                }
            }
        }
        this.easyui_outJsonList(list1);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @RequestMapping("getTables")
    public void getTables(String tableOwner, String taskId) {

        List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();
        if (!"".equals(taskId) && !"".equals(tableOwner)) {
            Task task = taskService.selectByPrimaryKey(taskId);
            String sourceId = task.getSourceId();
            SourceTargetDef sourceTargetDef = sourceTargetDefService.selectByPrimaryKey(sourceId);
            String dataBase = sourceTargetDef.getDataBase();
            String scanTaskId = task.getScanTaskId();
            List<Map<String, String>> list = tableTaskService.getTables(tableOwner, scanTaskId, sourceId, dataBase);
            for (Map<String, String> map : list) {
                Set<String> keySet = map.keySet();
                for (String key : keySet) {
                    Map map1 = new HashMap();
                    map1.put("code", key);
                    map1.put("value", key);
                    list1.add(map1);
                }
            }
        }
        this.easyui_outJsonList(list1);
    }

    @RequestMapping("getCompareData")
    public void getCompareData(String taskId, String tableOwner, String tableName, HttpServletResponse resp) throws IOException {

        List<Map<String, List<LinkedHashMap<String, String>>>> list = null;
        if (!"".equals(taskId) && !"".equals(tableOwner) && !"".equals(tableName)) {
            Task task = taskService.selectByPrimaryKey(taskId);
            String sourceId = task.getSourceId();
            list = tableTaskService.getCompareData(taskId, tableOwner, tableName, sourceId);
        }
        String str = JsonUtil.toJson(list);
        //this.easyui_outJsonList(list);
        resp.getWriter().write(str);
    }

    //task/task/getTaskErrorinfoByTaskId.do'  根据taskid获取此任务整体错误信息
    @RequestMapping("getTaskErrorinfoByTaskId")
    public void getTaskErrorinfoByTaskId(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            String taskId) {
        String sort = (request.getParameter("sort") == null) ? "CREATION_DATE" : request.getParameter("sort");
        sort = LoginSecurityValiUtil.getTableTaskErrorInfoMapperXml(sort);
        String order = (request.getParameter("order") == null) ? "DESC" : request.getParameter("order");
        PageHelper.startPage(page, rows);
        List<TableTaskErrorinfoBean> tabTaskErrorInfByTaskId = tableTaskService.getTabTaskErrorInfByTaskId(taskId, sort, order);
        PageInfo<TableTaskErrorinfoBean> pi = new PageInfo<TableTaskErrorinfoBean>(tabTaskErrorInfByTaskId);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }

    @RequestMapping("uploadFile")
    public void uploadFile(@RequestParam(value = "uploadFile", required = false) MultipartFile uploadfile,
                           @RequestParam(required = true) String taskId,
                           @RequestParam(required = false) String countData) {
        String msg = "";
        if (!"".equalsIgnoreCase(countData.trim()) && null != countData) {//抽取数据
            msg = taskService.addCountData(taskId, countData);
        } else {//文件导入
            //180703 qsf 加子集
//			msg = taskService.uploadFile(uploadfile,taskId);
            logger.info(" start import tuomin info file=" + uploadfile.getName());
            String filename = uploadfile.getOriginalFilename();
            String exName = ExcelUtil.getExtensionName(filename);
            if (exName.equalsIgnoreCase("XLS") || exName.equalsIgnoreCase("XLSX")) {
                Users user = (Users) this.session.getAttribute("user");
                msg = taskService.getExcelData(exName, uploadfile, user, taskId);
                if (msg == null || "".equals(msg.trim()) || msg.matches("^[1]+")) {
                    msg = "导入脱敏信息成功!";
                }
            } else if (exName.equalsIgnoreCase("TXT")) {
                msg = taskService.uploadFileTxt(uploadfile, taskId);
            } else {
                logger.error(" import tuomin info error='导入非TXT/XLS/XLSX文件'");
                this.easyui_outJsonByErrorMsg("导入非TXT/XLS/XLSX文件");
            }
        }
        if ("解析文件成功!".equalsIgnoreCase(msg)) {
            this.easyui_outJsonByMsg("文件解析成功!");
        } else if ("导入脱敏信息成功!".equalsIgnoreCase(msg)) {
            logger.info(" end import tuomin info ");
            this.easyui_outJsonByMsg(msg);
        } else {
            logger.error(" error=" + msg);
            this.easyui_outJsonByErrorMsg(msg);
        }
    }

    /**
     * 查看状态--完成条数
     */
    @RequestMapping("lookTaskStatus1")
    public void lookTaskStatus1(@RequestParam(required = true, defaultValue = "") String taskId) {
        TaskStatusPro taskStatusPro = taskService.lookTaskStatus1(taskId);
        this.easyui_outJson(taskStatusPro);
    }

    @RequestMapping("exportCsv")
    public void exportCsv(@RequestParam(required = true) String taskId,
                          HttpServletRequest request, HttpServletResponse response) {
        try {
            //180703 qsf 加子集
//			List<String> maskingInfo = taskService.getFileData(taskId);
            List<String> maskingInfo = taskService.getFileDataTxt(taskId);
            String excelName = "taskInfo" + System.currentTimeMillis() + ".txt";
//			String excelName = "temp" + System.currentTimeMillis() + ".csv";
            response.setContentType("multipart/form-data");
            response.setHeader("Content-Disposition", "attachment;filename="
                    + new String(excelName.getBytes("UTF-8"), "ISO-8859-1"));
            OutputStream out = response.getOutputStream();
            for (String data : maskingInfo) {
                out.write(data.getBytes());
                out.write("\r\n".getBytes());
            }
            out.close();
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @RequestMapping("tuominApplay")
    public void tuominApplay(@RequestParam(required = true, defaultValue = "") String taskId) {
        try {
            Task task = taskService.selectByPrimaryKey(taskId);
            if (2 == task.getStatus()) {
                this.easyui_outJsonByMsg("正常");
            } else {
                this.easyui_outJsonByErrorMsg("是否预处理完成!");
            }
        } catch (Exception e) {
            this.easyui_outJsonByErrorMsg(e.toString());
            //e.printStackTrace();
        }
    }

    @RequestMapping("submitApplay")
    public void submitApplay(@RequestParam(required = true, defaultValue = "") String taskId, @RequestParam(required = true, defaultValue = "") String applayId) {
        //taskid  任务id  appalyId  审核员id
        try {
            Task task = taskService.selectByPrimaryKey(taskId);
            if (2 == task.getStatus()) {
                Users user = (Users) session.getAttribute("user");
                System.out.println(user.getUserId());
                this.easyui_outJsonByMsg("正常");
            } else {
                this.easyui_outJsonByErrorMsg("");
            }
        } catch (Exception e) {
            this.easyui_outJsonByErrorMsg(e.toString());
            //e.printStackTrace();
        }
    }

    @SuppressWarnings("rawtypes")
    @RequestMapping("getShenheUser")
    public void getShenheUser(@RequestParam(required = true, defaultValue = "") String taskId, HttpServletResponse resp) {
        try {
            resp.setContentType("textml;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache");
            resp.setHeader("Cache-Control", "no-store");
            resp.setDateHeader("Expires", 0L);
            resp.setHeader("Pragma", "no-cache");
            EasyTreeData easyUiTreeData = new EasyTreeData();
            easyUiTreeData.setId("1");
            easyUiTreeData.setWhetherRoot(true);
            easyUiTreeData.setText("审核员");
            List<Map> userMaps = taskMapper.approvalUser();
            List<EasyTreeData> chirldList = new ArrayList<EasyTreeData>();
            for (int i = 0; i < userMaps.size(); i++) {
                Map map = userMaps.get(i);
                EasyTreeData easyUiData = new EasyTreeData();
                easyUiTreeData.setWhetherRoot(false);
                easyUiData.setId(map.get("USER_ID") + "");
                easyUiData.setText(map.get("USER_LOGIN") + "");
                chirldList.add(easyUiData);
            }
            easyUiTreeData.setChildren(chirldList);
            String str = JSONArray.fromObject(easyUiTreeData).toString();
            PrintWriter out = resp.getWriter();
            out.write(str);
            resp.flushBuffer();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @RequestMapping("/exportExcel")
    public void exportExcel(@RequestParam(required = true, defaultValue = "1") String taskId, HttpServletRequest request, HttpServletResponse response) {
        Logger logger = Logger.getLogger(TaskController.class);
        try {
            List<String> maskingInfo = taskService.getFileDataTxt(taskId);
            String msg = taskService.writetoexcel(maskingInfo, request, response);
            if (msg == null) {
                logger.info("导出成功!");
            } else {
                logger.info(msg);
            }
        } catch (Exception e) {
            logger.debug(e.toString());
            logger.error(e.toString());
            //e.printStackTrace();
            //return;
        }
    }


    /**
     * 启动任务

     */
    @RequestMapping("/saveColumPersion")
    public void saveColumPersion(@RequestParam(required = true, defaultValue = "") String ColumPersions, @RequestParam(required = true, defaultValue = "") String type) {

        //	System.out.println("ColumPersion==:"+ColumPersions);

        if (null == ColumPersions || ColumPersions.trim().equals("")) {
            this.easyui_outJsonByErrorMsg("选择列不能为空!");
        }


        Users user = super.getLoginUser();

        ColumnPermission columnPermission = new ColumnPermission();
        columnPermission.setUserId(user.getUserId());
        columnPermission.setPermissionType(type);
        try {
            columnPermissionService.saveColumnPermission(ColumPersions, columnPermission);


            Map colMap = new HashMap();

            List<ColumnPermission> columPermissionList = columnPermissionService.getColumnPermissionsByUserIdAndPermissType(user.getUserId(), type);

            if (null != columPermissionList) {
                for (ColumnPermission columnPermission1 : columPermissionList) {
                    colMap.put(columnPermission1.getColumnCode(), columnPermission1.getColumnCode());
                    //	System.out.println(">>columnPermission1.getColumnCode()=:"+columnPermission1.getColumnCode());
                }

            } else {
                System.out.println("null == columPermissionList");
            }

            Users user1 = (Users) (this.session.getAttribute("user"));

            //	user1.setTableTaskColMap(tableTaskColMap)
            if ("TASK".equals(type)) {
                user1.setTaskColMap(colMap);
            } else if ("TABLE".equals(type)) {
                user1.setTableTaskColMap(colMap);
            }


            logger.info(">>user1.getTableTaskColMap()=:" + user1.getTableTaskColMap());

            logger.info(">>user1.getTaskColMap()=:" + user1.getTaskColMap());


            request.getSession().setAttribute("user", user1);

            this.easyui_outJsonByMsg("成功!");
        } catch (Exception e) {
            e.printStackTrace();
            this.easyui_outJsonByErrorMsg("失败!");

        }

    }


    /**
     * 源目标表结构对比
     *
     * @param id
     */
    @RequestMapping("compareTabStructure")
    public void compareTabStructure(
            @RequestParam(required = true, defaultValue = "") String id) {
        Task task = taskService.selectByPrimaryKey(id);
        SourceTargetDef sourceDef = sourceTargetDefService.selectByPrimaryKey(task.getSourceId());
        SourceTargetDef targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());
        if (!"DB_TO_DB".equals(task.getTaskType())) {
            this.easyui_outJsonByErrorMsg("对比失败!只支持库到库！");
            return;
        }
        if (!"DB2".equals(sourceDef.getDataBase()) && !"ORACLE".equals(sourceDef.getDataBase())
                && !"MYSQL".equals(sourceDef.getDataBase())
                && !"SQLSERVER".equals(sourceDef.getDataBase())
                && !"DB2DPF".equals(sourceDef.getDataBase())
                && !"POSTGRESQL".equals(sourceDef.getDataBase())
                && !"GREENPLUM".equals(sourceDef.getDataBase())
        ) {
            this.easyui_outJsonByErrorMsg("对比失败!只支持DB2,ORACLE,MYSQL,SQLSERVER,DB2DPF,POSTGRESQL,GREENPLUM数据库！");
            return;
        }

        Users user1 = (Users) (this.session.getAttribute("user"));

        taskService.compareTabStructure(task, sourceDef, targetDef, user1);
        this.easyui_outJsonByMsg("对比开始!");
		/*try {
			QuartzManager.removeJob(task.getId() + "&" + task.getTaskName());
		} catch (SchedulerException e) {
			e.printStackTrace();
		}*/
		
		/*if (flag > 0) {
			this.easyui_outJsonByMsg("删除成功!");
		}*/
    }

    /**
     * 条件查询
     *
     * @param page
     * @param rows

     */
    @RequestMapping("getDifferenceTabInfo")
    public void getDifferenceTabInfo(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String taskId) {

        PageHelper.startPage(page, rows);

        Task task = new Task();
        task.setId(taskId);

        List<ComparTableInfo> list = taskService.getDifferenceTabStructure(task);
        PageInfo<ComparTableInfo> pi = new PageInfo<ComparTableInfo>(list);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 获取任务
     */
    @RequestMapping("getDifferenceInfoByTaskId")
    public void getDifferenceInfoByTaskId(@RequestParam(required = true, defaultValue = "") String taskId) {
        CompareTabStructureTask task = taskService.getDifferenceInfo(taskId);
        this.easyui_outJson(task);
    }

    @RequestMapping("autoRestartTask")
    public void autoRestartTask(String taskName1, String taskName2) {
        Task task1 = taskService.selectByTaskName(taskName1);
        if (null != task1) {
            String newDay = DateUtil.format1(new Date());
            if ((task1.getStatus()==4 || task1.getStatus()==9) && !newDay.equals(task1.getAttribute9())) {
                task1.setAttribute9(newDay);
                taskService.updateTaskByPrimaryKeySelective(task1);
                Task task2 = taskService.selectByTaskName(taskName2);
                if (null != task2) {
                    TaskMsg taskMsg = fileImportService.startTask(task2, true, true);
                    this.easyui_outJsonByMsg(taskMsg.getMsg());
                }
            }
        }
    }

    /**
     * 总行接收分行的任务信息
     */
    @RequestMapping("getBranchTask")
    public void getBranchTask(@RequestParam("url")String url, @RequestParam("name")String name) {
        String urlValue = "http://" + url + "/hdm/task/task/queryTask.do";
        String message =  taskService.getBranchTask(urlValue, name);
        this.easyui_outJsonByMsg(message);
    }

    /**
     * 分行查询任务信息
     */
    @RequestMapping("queryTask")
    public void queryTask() {
        try {
            List<TaskBranch> taskBranchList = taskService.queryTask();
            logger.info("【响应】参数======>：" + JSON.toJSONString(taskBranchList));
            this.outJsonByMsg(taskBranchList,"","yyyy-MM-dd HH:mm:ss");
        } catch (Exception e) {
            e.printStackTrace();
            this.outJsonByErrorMsg(null,e,e.getMessage());
        }
    }

    /**
     *  总行查询分行的任务信息返回到页面
     * @param page
     * @param rows
     * @param taskName
     * @param sOrtName
     * @param status
     * @param enforceStartDate
     * @param enforceEndDate
     * @param taskType
     */

    @RequestMapping("/getTaskBranchPageSort")
    public void getTaskBranchPageSort(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String taskName,
            @RequestParam(required = true, defaultValue = "") String sOrtName,
            @RequestParam(required = true, defaultValue = "") String status,
            @RequestParam(required = true, defaultValue = "") String enforceStartDate,
            @RequestParam(required = true, defaultValue = "") String enforceEndDate,
            @RequestParam(required = true, defaultValue = "") String taskType,
            @RequestParam(required = true, defaultValue = "") String sOrt,
            @RequestParam(required = true, defaultValue = "") String orgName) {
        String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE"
                : request.getParameter("sort");
        sort = LoginSecurityValiUtil.getXmlName(sort);
        String order = (request.getParameter("order") == null) ? "DESC"
                : request.getParameter("order");
        PageHelper.startPage(page, rows);

        taskName = taskName == null ? taskName : taskName.replace("_", "\\_");

        sOrtName = sOrtName == null ? sOrtName : sOrtName.replace("_", "\\_");

        PageInfo<TaskBranch> pi = taskService.getTaskBranchPageSort(taskName, sOrtName,
                    status, enforceStartDate, enforceEndDate, sOrt, taskType, sort, order, orgName);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
                "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 查询各分行任务信息
     * @param page
     * @param rows
     * @param taskName
     * @param sOrtName
     * @param status
     * @param enforceStartDate
     * @param enforceEndDate
     * @param taskType
     * @param sOrt
     */
    @RequestMapping("/getTaskPageByBranch")
    public void getTaskPageByBranch(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String taskName,
            @RequestParam(required = true, defaultValue = "") String sOrtName,
            @RequestParam(required = true, defaultValue = "") String status,
            @RequestParam(required = true, defaultValue = "") String enforceStartDate,
            @RequestParam(required = true, defaultValue = "") String enforceEndDate,
            @RequestParam(required = true, defaultValue = "") String taskType,
            @RequestParam(required = true, defaultValue = "") String sOrt) {
        // 17-05-25 qsf 后台排序
        // //////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE"
                : request.getParameter("sort");
        sort = LoginSecurityValiUtil.getXmlName(sort);
        String order = (request.getParameter("order") == null) ? "DESC"
                : request.getParameter("order");
        if (sort.equalsIgnoreCase("statusBranch")) {
            sort = "STATUS";
        }
        // /////////////////////////////////////////////////
        PageHelper.startPage(page, rows);

        taskName = taskName == null ? taskName : taskName.replace("_", "\\_");

        sOrtName = sOrtName == null ? sOrtName : sOrtName.replace("_", "\\_");

        PageInfo<TaskBean> pi = null;


        pi = taskService.getTaskPageSortByBranch(taskName, sOrtName, status, enforceStartDate, enforceEndDate, sOrt, taskType, sort, order);


        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
                "yyyy-MM-dd HH:mm:ss");

    }


    public static void main(String[] arg){
        System.out.println("1");
    }
}
