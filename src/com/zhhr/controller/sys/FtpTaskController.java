package com.zhhr.controller.sys;

import com.core.pretreatment.PreTaskManager;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.github.pagehelper.PageInfo;
import com.sinohuarui.utils.DateUtil;
import com.transfer.FTPTransferThread;
import com.transfer.SFTPTimedTransferThread;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.*;
import com.zhhr.quartz.FileQuartzManager;
import com.zhhr.quartz.FileQuartzTask;
import com.zhhr.service.*;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TimedTaskBean;
import org.quartz.SchedulerException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Controller
@RequestMapping("/sys/ftp")
public class FtpTaskController extends BaseController {

    /**
     * serialVersionUID
     */
    private static final long serialVersionUID = -6200756509061297564L;

    @Resource
    private FtpTaskService FtpTaskService;
    @Resource
    private SourceTargetDefService sourceTargetDefService;

    @Resource
    private FileImportService fileImportService;

    @Resource
    private TaskService taskService;

    private static final List<String> formarts = new ArrayList<String>(4);

    static {
        formarts.add("yyyy-MM");
        formarts.add("yyyy-MM-dd");
        formarts.add("yyyy-MM-dd hh:mm");
        formarts.add("yyyy-MM-dd hh:mm:ss");
    }

    /**
     * 分页查询
     *
     * @param page
     * @param rows
     */
    @RequestMapping("/queryListByPage")
    public void queryListByPage(@RequestParam(required = true, defaultValue = "1") Integer page,
                                @RequestParam(required = true, defaultValue = "10") Integer rows,
                                String taskName, Integer status, String startDate, String endDate
    ) {
        FtpTask task = new FtpTask();
        Users user = super.getLoginUser();

        UsersGroup usersGroup = getUsersGroup();

        if (!usersGroup.getUserGroupName().equals("超级用户组")) {
            task.setCreatedBy(user.getUserId());
        }

        if (taskName != null && !"".equals(taskName)) {
            task.setTaskName(taskName.replace("_", "\\_"));
        }
        if (status != null) {
            task.setStatus(status);
        }
        if (startDate != null && !"".equals(startDate)) {
            startDate += " 00:00:00";
            Date sdate = null;
            if (startDate.matches("^\\d{4}-\\d{1,2}$")) {
                sdate = parseDate(startDate, formarts.get(0));
            } else if (startDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2}$")) {
                sdate = parseDate(startDate, formarts.get(1));
            } else if (startDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2} {1}\\d{1,2}:\\d{1,2}$")) {
                sdate = parseDate(startDate, formarts.get(2));
            } else if (startDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2} {1}\\d{1,2}:\\d{1,2}:\\d{1,2}$")) {
                sdate = parseDate(startDate, formarts.get(3));
            } else {
                throw new IllegalArgumentException("Invalid startDate value '" + startDate + "'");
            }
            task.setStartDate(sdate);
        }
        if (endDate != null && !"".equals(endDate)) {
            endDate += " 23:59:59";
            Date edate = null;
            if (endDate.matches("^\\d{4}-\\d{1,2}$")) {
                edate = parseDate(endDate, formarts.get(0));
            } else if (endDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2}$")) {
                edate = parseDate(endDate, formarts.get(1));
            } else if (endDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2} {1}\\d{1,2}:\\d{1,2}$")) {
                edate = parseDate(endDate, formarts.get(2));
            } else if (endDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2} {1}\\d{1,2}:\\d{1,2}:\\d{1,2}$")) {
                edate = parseDate(endDate, formarts.get(3));
            } else {
                throw new IllegalArgumentException("Invalid endDate value '" + endDate + "'");
            }
            task.setStartDate(edate);
        }
        PageInfo<FtpTask> pi = FtpTaskService.queryListByPage(page, rows, task);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 添加
     */
    @RequestMapping("/add")
    public void add(FtpTask task) {
        Users user = (Users) this.session.getAttribute("user");
        if (task == null) {
            this.easyui_outJsonByErrorMsg("FTP任务为空!");
            return;
        }
        String id = UUIDUtil.getUUID();
        task.setId(id);
        try {
            task.setCreatedBy(user.getUserId());
            int row = FtpTaskService.add(task);
            if (row > 0) {
                this.easyui_outJsonByMsg("增加成功");
            } else {
                this.easyui_outJsonByErrorMsg("增加失败!");
            }
        } catch (Exception e) {
            this.easyui_outJsonByErrorMsg(StringUtils.getRetMessage(e.getMessage(), 100));
        }

    }

    @RequestMapping("/fileQuartzTask")
    public void fileQuartzTask(String taskName) {
        FtpTask task = FtpTaskService.selectByName(taskName);//查询任务
        if (task != null&&task.getStatus()!=0) {
            //判断是否要根据下划线截取
            if (taskName.contains("-")) {
                taskName = taskName.substring(0, taskName.lastIndexOf("-")+1);
            }
            taskName += "_" + DateUtil.dateFormatter(new Date());
            FtpTask ftpTask = FtpTaskService.selectByName(taskName);
            if (ftpTask == null) {
                addSessionUserInfo();
                String oldTaskId=task.getId();
                String taskId=UUIDUtil.getUUID();
                task.setId(taskId);
                task.setTaskName(taskName);
                FtpTaskService.add(task);
                TimedTaskBean timedTaskBean = taskService.getTimedTaskByTaskId(oldTaskId);
                timedTaskBean.setTimed_id(UUIDUtil.getUUID());
                timedTaskBean.setId(taskId);
                taskService.addTimedTask(timedTaskBean);
            }else {
                return;
            }
        }

        RetMsg msg = new RetMsg();
        msg.setRetCode("0000");
        msg.setRetMessage("FTP传输启动成功！");
        if ("FTP".equals(task.getWay())) {
            FTPTransferThread transfer = new FTPTransferThread(task);
            transfer.start();
        } else if ("SFTP".equals(task.getWay())) {
            SFTPTimedTransferThread transfer = new SFTPTimedTransferThread(task);
            transfer.start();
        }
    }


    @Resource
    private ParametersMapper parametersMapper;

    @Resource
    private UsersService usersService;

    @Resource
    private UsersGroupService usersGroupService;
    private void addSessionUserInfo() {
        String custom_user_id = parametersMapper.getValueByCode("CUSTOM_USER_ID");
        Users users = usersService.selectByPrimaryKey(custom_user_id);
        UsersGroup usersGroup = usersGroupService.getUserGroupByUsersId(users.getUserId());
        session.setAttribute("user",users);
        session.setAttribute("usersGroup",usersGroup);
    }


    /**
     * 删除
     */
    @RequestMapping("/delete")
    public void delete(String id) {
        Users user = (Users) this.session.getAttribute("user");
        if (id == null || "".equals(id)) {
            this.easyui_outJsonByErrorMsg("任务ID为空!");
            return;
        }
        int row = FtpTaskService.delete(id);
        if (row > 0) {
            this.easyui_outJsonByMsg("删除成功");
        } else {
            this.easyui_outJsonByErrorMsg("删除失败!");
        }
    }

    /**
     * 查询
     */
    @RequestMapping("/getTaskById")
    public void getTaskById(String id) {
        Users user = (Users) this.session.getAttribute("user");
        if (id == null || "".equals(id)) {
            this.easyui_outJsonByErrorMsg("任务ID为空!");
            return;
        }
        FtpTask task = FtpTaskService.selectByPrimaryKey(id);
        if (task != null) {
            this.easyui_outJson(task);
        } else {
            this.easyui_outJsonByErrorMsg("查询失败!");
        }
    }


    /**
     * 查询
     */
    @RequestMapping("/getFtpTaskById")
    public void getFtpTaskById(String id) {
        Users user = (Users) this.session.getAttribute("user");
        if (id == null || "".equals(id)) {
            this.easyui_outJsonByErrorMsg("任务ID为空!");
            return;
        }
        FtpTimedTask task = FtpTaskService.selectFtpByPrimaryKey(id);
        if (task != null) {
            this.easyui_outJson(task);
        } else {
            this.easyui_outJsonByErrorMsg("查询失败!");
        }
    }

    /**
     * 修改
     */
    @RequestMapping("/update")
    public void update(FtpTask task) {
        Users user = (Users) this.session.getAttribute("user");
        try {
            int row = 0;
            if (task != null && task.getId() != null && !"".equals(task.getId())) {
                task.setLastUpdatedBy(user.getUserId());
                row = FtpTaskService.update(task);
            }
            if (row > 0) {
                this.easyui_outJsonByMsg("保存成功");
            } else {
                this.easyui_outJsonByErrorMsg("保存失败!");
            }
        } catch (Exception e) {
            this.easyui_outJsonByErrorMsg(StringUtils.getRetMessage(e.getMessage(), 100));
        }
    }


    /**
     * 执行
     */
    @RequestMapping("/start")
    public void start(String id) {
        Users user = (Users) this.session.getAttribute("user");
        if (id == null || "".equals(id)) {
            this.easyui_outJsonByErrorMsg("任务ID为空!");
            return;
        }

        FtpTask task = FtpTaskService.selectByPrimaryKey(id);
        if (task == null) {
            this.easyui_outJsonByMsg("获取任务失败");
            return;
        }
        RetMsg retMsg = FtpTaskService.start(task);
        this.outJsonByMsg(retMsg);
    }


    /**
     * 执行
     */
    @RequestMapping("/startTimed")
    public void startTimed(String id) {
        Users user = (Users) this.session.getAttribute("user");
        if (id == null || "".equals(id)) {
            this.easyui_outJsonByErrorMsg("任务ID为空!");
            return;
        }

        FtpTask task = FtpTaskService.selectByPrimaryKey(id);
        if (task == null) {
            this.easyui_outJsonByMsg("获取任务失败");
            return;
        }
        RetMsg retMsg = FtpTaskService.startTimed(task);
        this.outJsonByMsg(retMsg);
    }

    /**
     * 功能描述：格式化日期
     *
     * @param dateStr String 字符型日期
     * @param format  String 格式
     * @return Date 日期
     */
    public Date parseDate(String dateStr, String format) {
        Date date = null;
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat(format);
            date = (Date) dateFormat.parse(dateStr);
        } catch (Exception e) {
        }
        return date;
    }


    /**
     * 定时上传下载分页查询
     *
     * @param page
     * @param rows
     */
    @RequestMapping(value = "/queryListByFtpPage", method = RequestMethod.POST)
    public void queryListByFtpPage(@RequestParam(required = true, defaultValue = "1") Integer page,
                                   @RequestParam(required = true, defaultValue = "10") Integer rows,
                                   String taskName, Integer status, String startDate, String endDate
    ) {
        FtpTask task = new FtpTask();
        Users user = super.getLoginUser();

        UsersGroup usersGroup = getUsersGroup();

        if (!usersGroup.getUserGroupName().equals("超级用户组")) {
            task.setCreatedBy(user.getUserId());
        }

        if (taskName != null && !"".equals(taskName)) {
            task.setTaskName(taskName.replace("_", "\\_"));
        }
        if (status != null) {
            task.setStatus(status);
        }
        if (startDate != null && !"".equals(startDate)) {
            startDate += " 00:00:00";
            Date sdate = null;
            if (startDate.matches("^\\d{4}-\\d{1,2}$")) {
                sdate = parseDate(startDate, formarts.get(0));
            } else if (startDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2}$")) {
                sdate = parseDate(startDate, formarts.get(1));
            } else if (startDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2} {1}\\d{1,2}:\\d{1,2}$")) {
                sdate = parseDate(startDate, formarts.get(2));
            } else if (startDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2} {1}\\d{1,2}:\\d{1,2}:\\d{1,2}$")) {
                sdate = parseDate(startDate, formarts.get(3));
            } else {
                throw new IllegalArgumentException("Invalid startDate value '" + startDate + "'");
            }
            task.setStartDate(sdate);
        }
        if (endDate != null && !"".equals(endDate)) {
            endDate += " 23:59:59";
            Date edate = null;
            if (endDate.matches("^\\d{4}-\\d{1,2}$")) {
                edate = parseDate(endDate, formarts.get(0));
            } else if (endDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2}$")) {
                edate = parseDate(endDate, formarts.get(1));
            } else if (endDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2} {1}\\d{1,2}:\\d{1,2}$")) {
                edate = parseDate(endDate, formarts.get(2));
            } else if (endDate.matches("^\\d{4}-\\d{1,2}-\\d{1,2} {1}\\d{1,2}:\\d{1,2}:\\d{1,2}$")) {
                edate = parseDate(endDate, formarts.get(3));
            } else {
                throw new IllegalArgumentException("Invalid endDate value '" + endDate + "'");
            }
            task.setStartDate(edate);
        }
        PageInfo<FtpTimedTask> pi = FtpTaskService.queryListByFtpPage(page, rows, task);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }


    /**
     * 添加定时上传下载
     */
    @RequestMapping(value = "/addTimed", method = RequestMethod.POST)
    public void addTimed(FtpTimedTask task) {
        Users user = (Users) this.session.getAttribute("user");
        TimedTaskBean taskvo = null;
        if (task == null) {
            this.easyui_outJsonByErrorMsg("FTP任务为空!");
            return;
        }
        task.setCreatedBy(user.getUserId());
        try {
            taskvo = FtpTaskService.addTimed(task);
            String path = request.getSession().getServletContext().getRealPath("");
            FileQuartzTask job = new FileQuartzTask();
            FileQuartzManager.addJob(task.getId() + "&" + task.getTaskName(), job, taskvo, FtpTaskService, sourceTargetDefService, user, path);
            Task task2 = vo2object(taskvo);
            PreMsg ps = PreTaskManager.startPretreatment(task2, super.getLoginUser());

        } catch (ParseException e) {
            e.printStackTrace();
        } catch (SchedulerException e) {
            e.printStackTrace();
        }
        if (taskvo != null) {
            this.easyui_outJsonByMsg("增加成功");
        } else {
            this.easyui_outJsonByErrorMsg("增加失败!");
        }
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
        return task;
    }

    /**
     * 修改
     */
    @RequestMapping(value = "/updateTimedTask", method = RequestMethod.POST)
    public void updateTimedTask(FtpTimedTask task) {
        Users user = (Users) this.session.getAttribute("user");
        TimedTaskBean taskvo = null;
        if (task != null && task.getId() != null && !"".equals(task.getId())) {
            task.setLastUpdatedBy(user.getUserId());
            try {
                taskvo = FtpTaskService.updateTimed(task);
                String path = request.getSession().getServletContext().getRealPath("");
                FileQuartzTask job = new FileQuartzTask();
                FileQuartzManager.modifyJobTime(task.getId() + "&" + task.getTaskName(), job, taskvo, FtpTaskService, sourceTargetDefService, user, path);
            } catch (ParseException e) {
                e.printStackTrace();
            } catch (SchedulerException e) {
                e.printStackTrace();
            }
        }
        if (taskvo != null) {
            this.easyui_outJsonByMsg("保存成功");
        } else {
            this.easyui_outJsonByErrorMsg("保存失败!");
        }
    }

}
