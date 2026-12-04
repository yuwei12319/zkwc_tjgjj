package com.zhhr.quartz;

import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.core.utils.RetMsg;
import com.transfer.FTPTransferThread;
import com.transfer.SFTPTimedTransferThread;
import com.transfer.SFTPTransferThread;
import com.zhhr.entity.FtpTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service.FtpTaskService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TaskService;
import com.zhhr.vo.TimedTaskBean;
import org.apache.log4j.Logger;
import org.quartz.*;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 定时任务
 *
 * @author sinohuarui
 */
public class FileQuartzTask implements StatefulJob {

    Logger logger = Logger.getLogger(FileQuartzTask.class);

    @Override
    public void execute(JobExecutionContext context)
            throws JobExecutionException {
        Date currentDate = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        logger.info("进入定时任务，当前时间：" + sdf.format(currentDate) + "!!!");
        // 获取map里面的值
        JobDetail jobDetail = context.getJobDetail();
        JobDataMap dataMap = jobDetail.getJobDataMap();
        TimedTaskBean taskvo = (TimedTaskBean) dataMap.get("task");
        FtpTaskService taskService = (FtpTaskService) dataMap.get("ftpTaskService");
        FtpTask task = taskService.selectByPrimaryKey(taskvo.getId());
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
}


