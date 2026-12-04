package com.zhhr.controller.task;

import com.caucho.hessian.client.HessianProxyFactory;
import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.core.pretreatment.PreTaskManager;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.RetMsg;
import com.sinohuarui.utils.DateUtil;
import com.transfer.SFTPTimedTransferThread;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.*;
import com.zhhr.rpc.IMaskRPC;
import com.zhhr.service.*;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.TimingStepContants;
import com.zhhr.util.UUIDUtil;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.*;
import java.net.MalformedURLException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Controller
@RequestMapping("/task/timing")
public class TimingFileInDatabaseRecordController extends BaseController {


    private static Logger logger = Logger.getLogger(TimingFileInDatabaseRecordController.class);

    @Resource
    private TimingFileInDatabaseRecordService timingFileInDatabaseRecordService;


    @Resource
    private FtpTaskService ftpTaskService;

    @Resource
    private TaskService taskService;

    @Resource
    private ParametersMapper parametersMapper;

    @Resource
    private UsersService usersService;

    @Resource
    private UsersGroupService usersGroupService;

    @Resource
    private ParametersService parametersService;

    @Resource
    private SourceTargetDefService sourceTargetDefService;
    @Resource
    private TableTaskService tableTaskService;
    @Resource
    private DesensitizeTaskService desensitizeTaskService;
    @Resource
    private FileImportService fileImportService;


    protected HttpServletRequest request;
    protected HttpServletResponse response;
    protected HttpSession session;

    @ModelAttribute
    public void setReqAndRes(HttpServletRequest request, HttpServletResponse response) {
        this.request = request;
        this.response = response;
        this.session = request.getSession();

    }



    /**
     * 新增沙箱定时文件数据入库记录
     */
    @RequestMapping("readWriterFile")
    public void readWriterFile() {
        String readPath = "/data/file/DLA_F_COR_CFC010PF.txt";
        String writerPath = "/data/fileT/";
        String fileName = "DLA_F_COR_CFC010PF";
        File readFile = new File(readPath);
        for (int i = 0; i < 5; i++) {
            File writerFile = new File(writerPath + fileName + "_" + (i + 1) + ".txt");
            if (!writerFile.exists()) {
                try {
                    writerFile.createNewFile();
                    System.out.println("文件" + writerFile.getName() + "不存在以为您创建");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            } else {
                System.out.println("文件" + writerFile.getName() + "已存在");
            }
            BufferedReader br = null;
            String str = null;
            FileOutputStream fos = null;
            PrintStream ps = null;
            try {
                br = new BufferedReader(new FileReader(readFile));
                fos = new FileOutputStream(writerFile, true);
                ps = new PrintStream(fos);
                while ((str = br.readLine()) != null) {
                    for (int j = 0; j < 10; j++) {
                        ps.println(str);
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                try {
                    ps.close();
                    fos.close();
                    br.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

    }

    /**
     * 新增沙箱定时文件数据入库记录
     */
    @RequestMapping("taskExecuteTask")
    public void taskExecuteTask(String fileDownloadPprefixName, String desensitizationPrefixName, String inDatabaseName) {
        String fixName=fileDownloadPprefixName+"_"+desensitizationPrefixName+"_"+inDatabaseName;
        logger.info("fixName=:"+fixName);
        timingFileInDatabaseRecordService.addTimingFileInDatabaseRecord(fixName);
        List<TimingFileInDatabaseRecord> timingFileInDatabaseRecords = timingFileInDatabaseRecordService.selectExecuteTask();
        for (TimingFileInDatabaseRecord timingFileInDatabaseRecord : timingFileInDatabaseRecords) {
            addSessionUserInfo();
            if (timingFileInDatabaseRecord.getStep().equals(TimingStepContants.TASK_STATUS_INI)) {//单线程线程池执行避免并发
                fileUploadTask(fileDownloadPprefixName, timingFileInDatabaseRecord.getExecuteDate(), timingFileInDatabaseRecord.getId());
            } else if (timingFileInDatabaseRecord.getStep().equals(TimingStepContants.FILE_DOWNLOAD_STATUS_SUCCESS)) {//只能一個一個執行
                desensitizationPreTask(fileDownloadPprefixName, desensitizationPrefixName, timingFileInDatabaseRecord.getExecuteDate(), timingFileInDatabaseRecord.getId());
            } else if (timingFileInDatabaseRecord.getStep().equals(TimingStepContants.DESENSITIZATION_PRE_STATUS_SUCCESS)) {//只能一個一個執行
                desensitizationTask(timingFileInDatabaseRecord.getDesensitizationPreTaskId(), timingFileInDatabaseRecord.getId());
            } else if (timingFileInDatabaseRecord.getStep().equals(TimingStepContants.DESENSITIZATION_STATUS_SUCCESS)) {//只能一個一個執行
                inDatabasePreTask(desensitizationPrefixName, inDatabaseName, timingFileInDatabaseRecord.getExecuteDate(), timingFileInDatabaseRecord.getId());
            } else if (timingFileInDatabaseRecord.getStep().equals(TimingStepContants.IN_DATABASE_PRE_STATUS_SUCCESS)) {//只能一個一個執行
                inDatabaseTask(timingFileInDatabaseRecord);
            }
        }
    }


    public void inDatabaseTask(TimingFileInDatabaseRecord timingFileInDatabaseRecord) {
        Task task = taskService.selectByPrimaryKey(timingFileInDatabaseRecord.getInDatabasePreTaskId());
        if (task.getStatus() == 2) {
            timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecordByInDatabase(timingFileInDatabaseRecord.getId(), "1", timingFileInDatabaseRecord.getNumber() + 1,
                    null, task.getId(), DateUtil.getCurrenDateTime(), null, null, null);
            task.setTimingId(timingFileInDatabaseRecord.getId());
            TaskMsg msg = fileImportService.startTask(task, true, true);
            this.easyui_outJsonByMsg(msg.getMsg());
        }
    }

    /**
     * 文件任务下载
     *
     * @param taskName
     */
    public synchronized void fileUploadTask(String taskName, String executeDate, String id) {
        FtpTask task = ftpTaskService.selectByName(taskName);//查询任务
        if (task != null) {
            //判断是否要根据下划线截取
            if (taskName.contains("-")) {
                taskName = taskName.substring(0, taskName.lastIndexOf("-") + 1);
            }
            taskName += "_" + executeDate;
            FtpTask ftpTask = ftpTaskService.selectByName(taskName);
            if (ftpTask == null) {
                String taskId = UUIDUtil.getUUID();
                task.setId(taskId);
                task.setTaskName(taskName);
                ftpTaskService.add(task);
            } else {
                task = ftpTask;
            }
        }
        task.setTimingId(id);
        RetMsg msg = new RetMsg();
        msg.setRetCode("0000");
        msg.setRetMessage("FTP传输启动成功！");
        if ("SFTP".equals(task.getWay())) {
            timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecordFileDownload(task.getTimingId(), "1", 1, null, DateUtil.getCurrenDateTime(),
                    null, task.getId(), null, null);
            SFTPTimedTransferThread transfer = new SFTPTimedTransferThread(task);
            ExecutorService fileUploadTaskSingleThreadExecutor = Executors.newSingleThreadExecutor();
            fileUploadTaskSingleThreadExecutor.execute(transfer);
            fileUploadTaskSingleThreadExecutor.shutdown();
        }
    }


    public void inDatabasePreTask(String taskName, String taskName2, String executeDate, String id) {
        //脱敏预处理
        boolean f = taskService.queryTaskStatus(taskName, executeDate);
        Task task = ftpTaskService.getNewTask(taskName2, executeDate);
        task.setTimingId(id);
        TimingFileInDatabaseRecord record = timingFileInDatabaseRecordService.selectByPrimaryKey(id);

        if ((task.getStatus() == 0 || task.getStatus() == 10) && f) {
            if (null != task) {
                timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecordByinDatabasePre(record.getId(), "1", record.getNumber() + 1,
                        null, task.getId(), DateUtil.getCurrenDateTime(), null, null, null);
                Users user = (Users) this.session.getAttribute("user");
                fileImportService.pretreatment(task, user);
                this.easyui_outJsonByMsg("成功启动预处理程序");

            }
        }
    }

    /**
     * 脱敏预处理
     * @param taskName
     * @param taskName2
     * @param executeDate
     * @param id
     */
    public void desensitizationPreTask(String taskName, String taskName2, String executeDate, String id) {
        //脱敏预处理
        logger.info("脱敏预处理=taskName=:"+taskName+"|taskName2=:"+taskName2+"|executeDate=:"+executeDate+"|id=:"+id);
        boolean f = ftpTaskService.queryFtpTaskStatus(taskName, executeDate);
        Task task = ftpTaskService.getNewTask(taskName2, executeDate);
        task.setTimingId(id);
        TimingFileInDatabaseRecord record = timingFileInDatabaseRecordService.selectByPrimaryKey(id);
        if (task.getStatus() == 0 || task.getStatus() == 10) {
            if (null != task) {
                timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecord(record.getId(), "1", record.getNumber() + 1,
                        null, task.getId(), DateUtil.getCurrenDateTime(), null, null, null);
                Users user = (Users) (session.getAttribute("user"));
                PreMsg ps = PreTaskManager.startPretreatment(task, user);
                if (!ps.isSuccess()) {
                    timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecord(record.getId(), "0", null,
                            null, null, null, DateUtil.getCurrenDateTime(), "10", ps.getMsg());
                    this.easyui_outJsonByErrorMsg(ps.getMsg());
                }
            }
        }
    }


    //数据脱敏任务
    public void desensitizationTask(String desensitizationPreTaskId, String id) {
        TimingFileInDatabaseRecord record = timingFileInDatabaseRecordService.selectByPrimaryKey(id);
        //ftp文件下载任务状态校验
        Task task = taskService.selectByPrimaryKey(desensitizationPreTaskId);
        if (task.getStatus() == 2) {
            if (null != task) {
                String localIP = HttpUtils.getLocalIP();
                task.setExecuteCondition(localIP);//执行条件字段  放ip
                logger.info("taskID=:" + task.getId() + "|localIP=:" + localIP);
                taskService.updateTaskByPrimaryKeySelective(task);
                task.setTimingId(id);
                timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecordBydesensitizationTaskId(task.getTimingId(), "1", record.getNumber() + 1,
                        null, desensitizationPreTaskId, DateUtil.getCurrenDateTime(), null,
                        null, null);
                this.startTask(task.getId(), id, false);
            }
        }
    }


    /**
     * 重新执行和执行的公用方法
     *
     * @param id
     * @param flag
     */
    private void startTask(String id, String timingId, boolean flag) {
        Task task = taskService.selectByPrimaryKey(id);
        task.setTimingId(timingId);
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


    private void addSessionUserInfo() {
        String custom_user_id = parametersMapper.getValueByCode("CUSTOM_USER_ID");
        Users users = usersService.selectByPrimaryKey(custom_user_id);
        UsersGroup usersGroup = usersGroupService.getUserGroupByUsersId(users.getUserId());
        session.setAttribute("user", users);
        session.setAttribute("usersGroup", usersGroup);
    }
}
