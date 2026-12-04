package com.zhhr.service.imp;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

import javax.annotation.Resource;
import javax.jdo.annotations.Transactional;

import com.sinohuarui.utils.DateUtil;
import com.transfer.FTPTimedTransferManager;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.FtpTimedTask;
import com.zhhr.service.TaskService;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TimedTaskBean;
import org.apache.log4j.Logger;
import org.apache.tools.ant.util.DateUtils;
import org.springframework.stereotype.Service;

import com.core.utils.RetMsg;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sinohuarui.utils.DateUtil;
import com.transfer.FTPTimedTransferManager;
import com.transfer.FTPTransferManager;
import com.zhhr.dao.FtpTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.FtpTask;
import com.zhhr.entity.FtpTimedTask;
import com.zhhr.entity.Task;
import com.zhhr.service.FtpTaskService;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TimedTaskBean;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.jdo.annotations.Transactional;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Service("ftpTaskService")
public class FtpTaskServiceImpl implements FtpTaskService {

    Logger logger = Logger.getLogger(FtpTaskServiceImpl.class);

    @Resource
    private FtpTaskMapper ftpTaskMapper;

    @Resource
    private TaskMapper taskMapper;

    @Resource
    private ParametersMapper parametersMapper;

    @Override
    public PageInfo<FtpTask> queryListByPage(Integer page, Integer rows, FtpTask task) {
        PageHelper.startPage(page, rows);
        List<FtpTask> list = ftpTaskMapper.queryListByPage(task);
        PageInfo<FtpTask> pi = new PageInfo<FtpTask>(list);
        return pi;
    }

    //ftp文件下载任务状态校验如果是等於2表示完成
    public boolean queryFtpTaskStatus(String taskName, String executeDate) {
        logger.info("ftp文件下载任务状态校验如果是等於2表示完成taskName=:"+taskName+"|executeDate=:"+executeDate);
        boolean f = false;
        //判断是否要根据下划线截取
        if (taskName.contains("-")) {
            taskName = taskName.substring(0, taskName.lastIndexOf("-"));
        }
        taskName += "_" + executeDate;
        FtpTask task = ftpTaskMapper.selectByName(taskName);
        //跑完成之后位置
        if (task != null && task.getStatus() == 2) {
            f = true;
        } else {
            logger.info("任务不是完成状态，请查找原因！");
        }
        return f;
    }

    @Override
    @Transactional
    public Task getNewTask(String taskName, String dateStr) {
        logger.info("taskName=:"+taskName+"|dateStr=:"+dateStr);
        Task task = taskMapper.selectByTaskName(taskName);
        if (task != null && task.getStatus() != 0) {
            //判断是否要根据下划线截取
            if (taskName.contains("-")) {
                taskName = taskName.substring(0, taskName.lastIndexOf("-"));
            }
        }
        taskName += "_" + dateStr;
        Task task2 = taskMapper.selectByTaskName(taskName);
        if (task2 == null) {
            task.setTaskName(taskName);
            task.setId(UUIDUtil.getUUID());
            task.setTaskNo(UUIDUtil.getUUID());
            task.setStatus(0);
            task.setAttribute1(dateStr);
            taskMapper.insert(task);
        } else {
            task = task2;
        }
        return task;
    }


    /**
     * 定时上传下载
     *
     * @param page
     * @param rows
     * @param task
     * @return
     */
    @Transactional
    @Override
    public PageInfo<FtpTimedTask> queryListByFtpPage(Integer page, Integer rows, FtpTask task) {
        PageHelper.startPage(page, rows);
        List<FtpTimedTask> list = ftpTaskMapper.queryListByFtpPage(task);
        PageInfo<FtpTimedTask> pi = new PageInfo(list);
        return pi;
    }

    @Override
    @Transactional
    public int add(FtpTask task) {
        task.setStatus(0);
        task.setCreationDate(new Date());
        task.setCompletedAmount(0L);
        task.setAmount(0L);
        return ftpTaskMapper.insert(task);
    }

    @Transactional
    @Override
    public TimedTaskBean addTimed(FtpTimedTask ftpTimedTask) {
        FtpTask task = new FtpTask();
        task.setId(UUIDUtil.getUUID());
        task.setTaskName(ftpTimedTask.getTaskName());
        task.setIp(ftpTimedTask.getIp());
        task.setUsername(ftpTimedTask.getUsername());
        task.setPassword(ftpTimedTask.getPassword());
        task.setPort(ftpTimedTask.getPort());
        task.setServerPath(ftpTimedTask.getServerPath());
        task.setLocalPath(ftpTimedTask.getLocalPath());
//        task.setStartDate(DateUtils.parseIso8601Date(ftpTimedTask.getStart_time()));
//        task.setEndDate(DateUtils.parseIso8601Date(ftpTimedTask.getEnd_time()));
        task.setStartDate(null);
        task.setEndDate(null);
        task.setBusinessType(ftpTimedTask.getBusinessType());
        task.setWay(ftpTimedTask.getWay());
        task.setCompletedAmount(ftpTimedTask.getCompletedAmount());
        task.setStatus(0);
        task.setAttribute2("2");
        task.setCreationDate(new Date());
        task.setCompletedAmount(0L);
        task.setAmount(0L);
        task.setCreatedBy(ftpTimedTask.getCreatedBy());
        int number = ftpTaskMapper.insert(task);

        TimedTaskBean timedTaskBean = new TimedTaskBean();
        //定时任务部分
        timedTaskBean.setTimed_id(UUIDUtil.getUUID());
        timedTaskBean.setId(task.getId());
        timedTaskBean.setExec_mode(ftpTimedTask.getExec_mode());
        timedTaskBean.setExec_type(ftpTimedTask.getExec_type());
        timedTaskBean.setStart_time(ftpTimedTask.getStart_time());
        timedTaskBean.setEnd_time(ftpTimedTask.getEnd_time());
        timedTaskBean.setTimeDiffent("");
        if (ftpTimedTask.getExec_type() == 2) {
            timedTaskBean.setExec_time1(ftpTimedTask.getWorkDays());
        } else {
            timedTaskBean.setExec_time1(ftpTimedTask.getExec_time1());
        }
        timedTaskBean.setExec_time2(ftpTimedTask.getExec_time2());
        String cron_ex = null;
        try {
            cron_ex = getcron_ex(ftpTimedTask);
        } catch (ParseException e) {
            e.printStackTrace();
        }
        timedTaskBean.setCron_expression(cron_ex);
        timedTaskBean.setAllTab(ftpTimedTask.getAllTab());
        timedTaskBean.setRunMode(ftpTimedTask.getRunMode());
        number = number + taskMapper.addTimedTask(timedTaskBean);
        return timedTaskBean;
    }

    private String getcron_ex(FtpTimedTask ftpTimedTask) throws ParseException {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        Date startTime = sdf.parse(ftpTimedTask.getStart_time());
        Date endTime = sdf.parse(ftpTimedTask.getEnd_time());
        Calendar firstCal = Calendar.getInstance();
        firstCal.setTime(startTime);

        Calendar lastCal = Calendar.getInstance();
        lastCal.setTime(endTime);
        String years = String.valueOf(firstCal.get(Calendar.YEAR)) + "-" + String.valueOf(lastCal.get(Calendar.YEAR));
        String months = String.valueOf((firstCal.get(Calendar.MONTH) + 1)) + "-" + String.valueOf((lastCal.get(Calendar.MONTH) + 1));
        String time1 = ftpTimedTask.getExec_time1();
        String time2 = ftpTimedTask.getExec_time2();
        String arr[] = time2.split(":");
        String cron_ex = "";
        if (ftpTimedTask.getExec_type() == 1) {// 月日时
            // 0 30 1 10 * ? 2016-2017
            cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " " + time1 + " " + months + " ? " + years;
        } else if (ftpTimedTask.getExec_type() == 2) {// 月周时
            // 0 15 10 ? * MON-FRI 2017-2017
            cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? " + months + " " + time1 + " " + years;
        } else if (ftpTimedTask.getExec_type() == 3) {// 时间段
            // 0 30 1 * * ? *
            cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " * " + months + " ? " + years;
        }
        return cron_ex;
    }


    @Transactional
    @Override
    public TimedTaskBean updateTimed(FtpTimedTask ftpTimedTask) throws ParseException {
        FtpTask task = ftpTaskMapper.selectByPrimaryKey(ftpTimedTask.getId());
        task.setId(ftpTimedTask.getId());
        task.setTaskName(ftpTimedTask.getTaskName());
        task.setIp(ftpTimedTask.getIp());
        task.setUsername(ftpTimedTask.getUsername());
        task.setPassword(ftpTimedTask.getPassword());
        task.setPort(ftpTimedTask.getPort());
        task.setServerPath(ftpTimedTask.getServerPath());
        task.setLocalPath(ftpTimedTask.getLocalPath());
//        task.setStartDate(DateUtils.parseIso8601Date(ftpTimedTask.getStart_time()));
//        task.setEndDate(DateUtils.parseIso8601Date(ftpTimedTask.getEnd_time()));
        task.setStartDate(null);
        task.setEndDate(null);
        task.setBusinessType(ftpTimedTask.getBusinessType());
        task.setWay(ftpTimedTask.getWay());
        task.setStatus(0);
        task.setCompletedAmount(ftpTimedTask.getCompletedAmount());
        int number = ftpTaskMapper.updateByPrimaryKey(task);
        TimedTaskBean timedTaskBean = taskMapper.getTimedTaskByTaskId(ftpTimedTask.getId());
        //定时任务部分
        timedTaskBean.setTimed_id(ftpTimedTask.getTimed_id());
        timedTaskBean.setId(ftpTimedTask.getId());
        timedTaskBean.setExec_mode(ftpTimedTask.getExec_mode());
        timedTaskBean.setExec_type(ftpTimedTask.getExec_type());
        timedTaskBean.setStart_time(ftpTimedTask.getStart_time());
        timedTaskBean.setEnd_time(ftpTimedTask.getEnd_time());

        if (ftpTimedTask.getExec_type() == 2) {
            timedTaskBean.setExec_time1(ftpTimedTask.getWorkDays());
        } else {
            timedTaskBean.setExec_time1(ftpTimedTask.getExec_time1());
        }
        timedTaskBean.setExec_time2(ftpTimedTask.getExec_time2());
        String cron_ex = getcron_ex(ftpTimedTask);
        timedTaskBean.setCron_expression(cron_ex);
        timedTaskBean.setAllTab(ftpTimedTask.getAllTab());
        timedTaskBean.setRunMode(ftpTimedTask.getRunMode());
        number = number + taskMapper.updateTimedTask(timedTaskBean);
        return timedTaskBean;
    }


    @Transactional
    @Override
    public int delete(String id) {
        ftpTaskMapper.deleteTimedByPrimaryKey(id);
        return ftpTaskMapper.deleteByPrimaryKey(id);
    }

    @Override
    public FtpTask selectByPrimaryKey(String id) {
        return ftpTaskMapper.selectByPrimaryKey(id);
    }

    @Override
    public FtpTimedTask selectFtpByPrimaryKey(String id) {
        return ftpTaskMapper.selectFtpByPrimaryKey(id);
    }

    @Override
    public RetMsg start(FtpTask task) {
        FTPTransferManager manager = new FTPTransferManager();
        RetMsg retMsg = manager.startTask(task);
        return retMsg;
    }


    @Override
    public RetMsg startTimed(FtpTask task) {
        FTPTimedTransferManager manager = new FTPTimedTransferManager();
        RetMsg retMsg = manager.startTask(task);
        return retMsg;
    }

    @Override
    public int update(FtpTask task) {
        task.setStatus(0);
        task.setLastUpdateDate(new Date());
        ftpTaskMapper.updateNullStartDateByPrimaryKey(task.getId());
        ftpTaskMapper.updateNullEndDateByPrimaryKey(task.getId());
        return ftpTaskMapper.updateByPrimaryKeySelective(task);

    }

    @Override
    public FtpTask selectByName(String name) {
        return ftpTaskMapper.selectByName(name);
    }

    @Override
    public List<Map> getTaskMaps() {

        String successAutoTaskSQL = "";
        List<Map> successAutoTaskMaps = null;
        List<Map> reultMaps = new ArrayList<>();
        //-- 0初始化;1执行中;2完成;3失败;4成功
        successAutoTaskSQL = "select distinct u.user_login executeUserId,ftp.id dsdCode from hd_auto_task_dsd dsd,hd_ftp_task ftp,hd_users u  where dsd.dsd_code = ftp.id and u.user_id = ftp.created_by and ftp.ATTRIBUTE4 is null and ftp.status=2";
        logger.info("成功导数单的=SQL=：" + successAutoTaskSQL);
        successAutoTaskMaps = parametersMapper.querySQL(successAutoTaskSQL);
        StringBuffer querySQL = new StringBuffer();
        if (null != successAutoTaskMaps) {
            reultMaps.addAll(successAutoTaskMaps);
        }

        logger.info(">reultMaps=:" + reultMaps.toString());
        return reultMaps;
    }

}
