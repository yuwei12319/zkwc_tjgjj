package com.transfer;

import com.core.utils.StringUtils;
import com.jcraft.jsch.*;
import com.jcraft.jsch.ChannelSftp.LsEntry;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.FtpTaskMapper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.TimingFileInDatabaseRecordMapper;
import com.zhhr.entity.FtpTask;
import com.zhhr.entity.TimingFileInDatabaseRecord;
import com.zhhr.util.SpringUtil;
import org.apache.log4j.Logger;

import javax.annotation.Resource;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.*;

public class SFTPTimedTransferThread extends Thread {

    Logger logger = Logger.getLogger(FTPTransferThread.class);
    private FtpTask task;
    private File localPath;
    private ChannelSftp sftp = null;
    private int total = 0, success = 0;


    public SFTPTimedTransferThread() {
        super();
    }

    public SFTPTimedTransferThread(FtpTask task) {
        this.task = task;
    }


    @Override
    public void run() {
        logger.info(task.getTaskName() + "进入SFTP传输线程...");
        //0初始化;1执行中;2完成;3失败;4成功
        FtpTaskMapper ftpTaskMapper = (FtpTaskMapper) SpringUtil.getBean("ftpTaskMapper");
        ftpTaskMapper.updateNullEndDateByPrimaryKey(this.task.getId());
        ftpTaskMapper.updateMessageByPrimaryKey("", this.task.getId());
        ftpTaskMapper.updateStatusAndDateByPrimaryKey(1, new Date(), null, this.task.getId());
        TimingFileInDatabaseRecordMapper timingFileInDatabaseRecordMapper = (TimingFileInDatabaseRecordMapper) SpringUtil.getBean("timingFileInDatabaseRecordMapper");
        TimingFileInDatabaseRecord record = timingFileInDatabaseRecordMapper.selectByPrimaryKey(this.task.getTimingId());
        String serverPath = task.getServerPath();
        boolean flag = false;
        try {
            logger.info(task.getTaskName() + "正在获取SFTP连接...");
            flag = connect(task.getServerPath(), task.getIp(), Integer.parseInt(task.getPort()), task.getUsername(), task.getPassword());
        } catch (Exception e) {
            ftpTaskMapper.updateStatusAndDateByPrimaryKey(3, null, new Date(), this.task.getId());
            ftpTaskMapper.updateMessageByPrimaryKey(StringUtils.getRetMessage(e.getMessage(), 300), this.task.getId());
            e.printStackTrace();
            logger.error(task.getTaskName() + "获取SFTP连接失败...");
            return;
        }
        logger.info(task.getTaskName() + "flag=:" + flag);
        if (!flag) {
            ftpTaskMapper.updateStatusAndDateByPrimaryKey(3, null, new Date(), this.task.getId());
            logger.error(task.getTaskName() + "获取SFTP连接失败...");
            return;
        }

        if (flag) {
            this.localPath = new File(task.getLocalPath());
            try {
                if ("UPLOAD".equals(this.task.getBusinessType())) {
                    if (this.localPath.isDirectory()) {//文件夹
                        logger.info(task.getTaskName() + "正在上传" + localPath.getAbsolutePath());
                        String endPath = getEndPath(task.getLocalPath());
                        SftpATTRS attrs = null;
                        String serverPathNew = (serverPath + "/" + endPath + "/");
                        try {
                            attrs = sftp.stat(serverPathNew);
                        } catch (Exception e) {
                            // TODO: handle exception
                        }
                        if (attrs == null) {
                            logger.info(task.getTaskName() + "远程文件夹" + serverPathNew + "不存在！去创建！");
                            sftp.mkdir(serverPathNew);
                        } else {
                            logger.info(task.getTaskName() + "远程文件夹" + serverPathNew + "已经存在！");
                        }
                        logger.info(task.getTaskName() + "serverPath=:" + serverPath + "|localPath=:" + localPath +
                                "|task.getLocalPath()=:" + task.getLocalPath() + "|endPath=:" + endPath
                                + "serverPathNew=:" + serverPathNew);
                        upload(serverPathNew, localPath, task.getLocalPath());
                    } else {//文件
                        total = 1;
                        uploadFile(serverPath, localPath, task.getLocalPath());
                    }

                } else if ("DOWNLOAD".equals(this.task.getBusinessType())) {
                    String newDate = record.getExecuteDate().replace("-","");
                    logger.info(task.getTaskName() + "正在下载" + this.task.getServerPath());
                    String localPath = task.getLocalPath() + "/" + newDate;
                    File localFile = new File(localPath);
                    if (!localFile.exists()) {
                        localFile.mkdir();
                    }
                    task.setLocalPath(localPath);
                    download(this.task.getServerPath(), this.task.getLocalPath(), newDate);
                }
            } catch (Exception e) {
                e.printStackTrace();
                ftpTaskMapper.updateMessageByPrimaryKey(e.getMessage(), this.task.getId());
                logger.error(task.getTaskName() + "操作失败");
                updateTimingFileInDatabaseRecord("0",null,null, null,
                        DateUtil.dateTimeFormatter(new Date()),null,"",e.getMessage());
            } finally {
                ftpTaskMapper.updateFileCount(total, success, this.task.getId());
                if (success < total) {
                    ftpTaskMapper.updateStatusAndDateByPrimaryKey(3, null, new Date(), this.task.getId());
                    updateTimingFileInDatabaseRecord("0",null,null, null,
                            DateUtil.dateTimeFormatter(new Date()),null,"3","执行中 总数："+total+"成功数："+success+"任务id"+this.task.getId());
                } else if (success == total && total > 0) {
                    ftpTaskMapper.updateStatusAndDateByPrimaryKey(2, null, new Date(), this.task.getId());
                    updateTimingFileInDatabaseRecord("0",0,1, null,
                            DateUtil.dateTimeFormatter(new Date()),null,"4","成功");
                } else {
                    ftpTaskMapper.updateStatusAndDateByPrimaryKey(2, null, new Date(), this.task.getId());
                    updateTimingFileInDatabaseRecord("0",0,1, null,
                            DateUtil.dateTimeFormatter(new Date()),null,"4","成功");
                }
            }

            try {
                logger.info(task.getTaskName() + "正在尝试断开连接...");
                if (sftp != null) {
                    sftp.disconnect();
                    logger.info(task.getTaskName() + "断开连接成功...");
                }
            } catch (Exception e) {
                e.printStackTrace();
                logger.error(task.getTaskName() + "断开连接失败...");
            }

            logger.info("success=:" + success + "|total=:" + total);

        }


    }

    private void updateTimingFileInDatabaseRecord(String executeStatus,Integer number,Integer step,String fileDownloadStartTime,String fileDownloadEndTime,String fileDownloadTaskId,String fileDownloadStatus,String fileDownloadInfo) {
        TimingFileInDatabaseRecordMapper timingFileInDatabaseRecordMapper = (TimingFileInDatabaseRecordMapper) SpringUtil.getBean("timingFileInDatabaseRecordMapper");
        TimingFileInDatabaseRecord record = timingFileInDatabaseRecordMapper.selectByPrimaryKey(this.task.getTimingId());
        if(number!=0) {
          number=  record.getNumber() + 1;
        }
        TimingFileInDatabaseRecord timingFileInDatabaseRecord=new TimingFileInDatabaseRecord();
        timingFileInDatabaseRecord.setId(record.getId());
        timingFileInDatabaseRecord.setNumber(number);
        timingFileInDatabaseRecord.setFileDownloadStartTime(fileDownloadStartTime);
        timingFileInDatabaseRecord.setFileDownloadEndTime(fileDownloadEndTime);
        timingFileInDatabaseRecord.setFileDownloadStatus(fileDownloadStatus);
        timingFileInDatabaseRecord.setFileDownloadInfo(fileDownloadInfo);
        timingFileInDatabaseRecord.setFileDownloadTaskId(fileDownloadTaskId);
        timingFileInDatabaseRecord.setModifyDate(new Date());
        timingFileInDatabaseRecord.setExecuteStatus(executeStatus);
        timingFileInDatabaseRecord.setStep(step);
        timingFileInDatabaseRecordMapper.updateByPrimaryKey(timingFileInDatabaseRecord);
    }

    public static Date dateAddOne(Date date, int amount) {
        Calendar calendar = new GregorianCalendar();
        calendar.setTime(date);
        calendar.add(calendar.DATE, amount);
        Date newTime = calendar.getTime();
        return newTime;

    }


    /**
     * 截取目前的最后一级
     *
     * @param serverPath
     * @return
     */
    public String getEndPath(String serverPath) {

        if (null == serverPath || "".equals(serverPath.trim())) {
            return "";
        }
        serverPath = serverPath.replace("//", "/");
        serverPath = serverPath.trim();
        String[] serverPaths = serverPath.split("/");
        int sps = serverPaths.length;

        System.out.println(serverPath);
        if (sps >= 1) {
            logger.info(serverPaths[sps - 1]);

            //if(serverPath.endsWith("/")){
            return serverPaths[sps - 1];
            //}else{
            //	return serverPaths[sps];
            //}

        } else {
            logger.info(serverPath);
            return serverPath;
        }
    }

    public boolean connect(String path, String addr, int port, String username,
                           String password) throws JSchException {
        try {
            JSch jsch = new JSch();
            jsch.getSession(username, addr, port);
            Session sshSession = jsch.getSession(username, addr, port);
            sshSession.setPassword(password);
            Properties sshConfig = new Properties();
            sshConfig.put("StrictHostKeyChecking", "no");
            sshSession.setConfig(sshConfig);
            sshSession.connect();
            Channel channel = sshSession.openChannel("sftp");
            channel.connect();
            sftp = (ChannelSftp) channel;
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            FtpTaskMapper ftpTaskMapper = (FtpTaskMapper) SpringUtil.getBean("ftpTaskMapper");
            ftpTaskMapper.updateMessageByPrimaryKey(StringUtils.getRetMessage(e.getMessage(), 300), this.task.getId());

            return false;
        }
    }

    private void download(String remotePath, String localPath, String newDate) throws Exception {
        logger.info("远程文件==：" + remotePath);
        Vector files = sftp.ls(remotePath);
        for (int i = 0; i < files.size(); i++) {
            LsEntry entry = (LsEntry) files.get(i);
            String filename = entry.getFilename();
            SftpATTRS attrs = entry.getAttrs();
            if (!filename.contains(newDate) || filename == null || "..".equals(filename) || ".".equals(filename)) {
                continue;
            }
            String localFilename = filename.replace(filename.substring(filename.lastIndexOf("_"), filename.lastIndexOf(".")), "");
            if (attrs.isDir()) {
                File localDir = new File(localPath + "/" + filename);
                if (!localDir.exists()) {
                    localDir.mkdirs();
                }
                logger.info("远程文件夹：" + remotePath + "/" + filename + "|下载到本地文件夹" + localPath + "/" + localFilename);
                download(remotePath + "/" + filename, localPath + "/" + localFilename, newDate);
            } else {
                logger.info("远程文件=：" + remotePath + "/" + filename + "|下载到本地文件=：" + localPath + File.separator + localFilename);
                File localfile = new File(localPath + File.separator + localFilename);
                FileOutputStream fos = null;
                total++;
                if (!localfile.exists()) {
                    fos = new FileOutputStream(localfile);
                    sftp.get(remotePath + "/" + filename, fos);
                } else {
                    logger.debug("开始删除文件");
                    localfile.delete();
                    logger.debug("文件已经删除");
                    localfile = new File(localPath + File.separator + localFilename);
                    fos = new FileOutputStream(localfile);
                    sftp.get(remotePath + "/" + filename, fos);

                }
            }
            ++success;
        }
    }

    /**
     * 上传
     *
     * @throws Exception
     */
    public void upload(String serverPath, File file, String localPath) throws Exception {


        logger.info("本地文件路径=：" + file.getPath() + "|本地文件跟目录=：" + localPath);

        if ((file.getPath() + "/").equals(localPath)) {
            logger.info("本地路径与本地跟路径相同直接跳过！");
            //	upload( serverPath, file, localPath);
        }

        String localPathNew = (file.getPath() + "/").replace(localPath, "");

        logger.info("截取后路径=：" + localPathNew);

        if (file.isDirectory()) {//文件夹
            logger.info("远程文件夹===：" + serverPath + "/" + localPathNew);
            SftpATTRS attrs = null;
            try {
                attrs = sftp.stat(serverPath + "/" + localPathNew);
            } catch (Exception e) {
                // TODO: handle exception
            }
            if (attrs == null) {
                logger.info("远程文件夹" + serverPath + "/" + localPathNew + "不存在！去创建！");
                sftp.mkdir(serverPath + "/" + localPathNew);
            } else {
                logger.info("远程文件夹" + serverPath + "/" + localPathNew + "已经存在！");
            }
            sftp.cd(serverPath + "/" + localPathNew);
            String[] files = file.list();
            for (int i = 0; i < files.length; i++) {

                File file1 = new File(file.getPath() + "/" + files[i]);
                if (file1.isDirectory()) {
                    upload(serverPath, file1, localPath);
                    sftp.cd("../");
                } else {
                    total++;
                    logger.info("本地文件==：" + file.getPath() + "/" + files[i] + "|上传到远程文件==：" + serverPath + "/" + file.getName() + "/" + files[i]);
                    File file2 = new File(file.getPath() + "/" + files[i]);
                    sftp.put(new FileInputStream(file2), file2.getName());
                    success++;
                }
            }
        } else {//文件
            logger.info(">file.getPath()=:" + file.getPath());
            total++;
            File file2 = new File(serverPath + "/" + file.getPath());
            logger.info(">:" + serverPath + "/" + file.getPath());
            sftp.put(new FileInputStream(file2), file2.getName());
            success++;
        }
    }


    /**
     * 上传
     *
     * @throws Exception
     */
    public void uploadFile(String serverPath, File localFile, String localPath) throws Exception {
        logger.info("本地文件路径=：" + localFile.getPath() + "|本地文件跟目录=：" + localPath);
        if ((localFile.getPath() + "/").equals(localPath)) {
            logger.info("本地路径与本地跟路径相同直接跳过！");
            //	upload( serverPath, file, localPath);
        }
        //logger.info(">fileName=:"+getEndPath(file.getPath()));
        //File file2 = new File(serverPath+"/"+getEndPath(localFile.getPath()));
        //logger.info(">=:"+serverPath+"/"+getEndPath(localFile.getPath()));
        try {
            logger.info("serverPath=:" + serverPath + "|localFile.getName()=:" + localFile.getName());
            sftp.cd(serverPath);
            sftp.put(new FileInputStream(localFile), localFile.getName());
            success++;
        } catch (Exception e) {
            FtpTaskMapper ftpTaskMapper = (FtpTaskMapper) SpringUtil.getBean("ftpTaskMapper");
            ftpTaskMapper.updateMessageByPrimaryKey(e.getMessage(), this.task.getId());
            logger.error("操作失败");
        }

    }


}
