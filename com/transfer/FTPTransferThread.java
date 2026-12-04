package com.transfer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Date;

import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.apache.commons.net.ftp.FTPReply;
import org.apache.hadoop.hive.serde2.dynamic_type.thrift_grammar;
import org.apache.log4j.Logger;

import com.zhhr.dao.FtpTaskMapper;
import com.zhhr.entity.FtpTask;
import com.zhhr.util.SpringUtil;

public class FTPTransferThread extends Thread {
	Logger logger= Logger.getLogger(FTPTransferThread.class);
	private FtpTask task;
	private File localPath;
	private int total = 0,success = 0;
	
	public FTPTransferThread() {
		super();
	}

	public FTPTransferThread(FtpTask task) {
		super();
		this.task = task;
	}

	@Override
	public void run() {
		logger.info("进入FTP传输线程...");
		
		FtpTaskMapper ftpTaskMapper = (FtpTaskMapper)SpringUtil.getBean("ftpTaskMapper");
		ftpTaskMapper.updateNullEndDateByPrimaryKey(this.task.getId());
		ftpTaskMapper.updateStatusAndDateByPrimaryKey(1,new Date(),null,this.task.getId());
		
		boolean flag = false;
		try {
			logger.info("正在获取FTP连接...");
			flag = connect(task.getServerPath(),task.getIp(),Integer.parseInt(task.getPort()),task.getUsername(),task.getPassword());
		} catch (Exception e) {
			ftpTaskMapper.updateStatusAndDateByPrimaryKey(3,null,new Date(),this.task.getId());
			e.printStackTrace();
			logger.error("获取FTP连接失败...");
		}
		
		if(flag){
			this.localPath = new File(task.getLocalPath());
			try {
				if("UPLOAD".equals(this.task.getBusinessType())){
					logger.info("正在上传"+localPath.getAbsolutePath());
					upload(localPath);
				}else if("DOWNLOAD".equals(this.task.getBusinessType())){
					logger.info("正在下载"+this.task.getServerPath());
					download(this.task.getServerPath(),this.task.getLocalPath());
				}
			} catch (Exception e) {
				e.printStackTrace();
				ftpTaskMapper.updateMessageByPrimaryKey(e.getMessage(), this.task.getId());
				logger.error("操作失败");
			} finally{
				ftpTaskMapper.updateFileCount(total,success,this.task.getId());
				if(success < total){
					ftpTaskMapper.updateStatusAndDateByPrimaryKey(3,null,new Date(),this.task.getId());
				}else if(success == total && total > 0){
					ftpTaskMapper.updateStatusAndDateByPrimaryKey(2,null,new Date(),this.task.getId());
				}else{
					ftpTaskMapper.updateStatusAndDateByPrimaryKey(4,null,new Date(),this.task.getId());
				}
			}
		}
		
		try{
			logger.info("正在尝试断开连接...");
			if(ftp != null){
				ftp.disconnect();
				logger.info("断开连接成功...");
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("断开连接失败...");
		}
		
		if(success < total){
			ftpTaskMapper.updateStatusAndDateByPrimaryKey(3,null,new Date(),this.task.getId());
		}else if(success == total && total > 0){
			ftpTaskMapper.updateStatusAndDateByPrimaryKey(2,null,new Date(),this.task.getId());
		}else{
			ftpTaskMapper.updateStatusAndDateByPrimaryKey(4,null,new Date(),this.task.getId());
		}
	}
	
	private FTPClient ftp;

	/**
	 * 
	 * @param path 上传到ftp服务器哪个路径下
	 * @param addr 地址
	 * @param port 端口号
	 * @param username 用户名
	 * @param password 密码
	 * @return
	 * @throws Exception
	 */
	private boolean connect(String path, String addr, int port,
			String username, String password) throws Exception {
		boolean result = false;
		ftp = new FTPClient();
		int reply;
		ftp.connect(addr, port);
		ftp.login(username, password);
		ftp.setFileType(FTPClient.BINARY_FILE_TYPE);
		reply = ftp.getReplyCode();
		if (!FTPReply.isPositiveCompletion(reply)) {
			ftp.disconnect();
			return result;
		}
		ftp.changeWorkingDirectory(path);
		result = true;
		return result;
	}

	/**
	 * 上传
	 * @param file 上传的文件或文件夹
	 * @throws Exception
	 */
	private void upload(File file) throws Exception {
		FtpTaskMapper ftpTaskMapper = (FtpTaskMapper)SpringUtil.getBean("ftpTaskMapper");
		boolean flag;
		if (file.isDirectory()) {
			ftp.makeDirectory(file.getName());
			ftp.changeWorkingDirectory(file.getName());
			String[] files = file.list();
			for (int i = 0; i < files.length; i++) {
				File file1 = new File(file.getPath() + "/" + files[i]);
				if (file1.isDirectory()) {
					upload(file1);
					ftp.changeToParentDirectory();
				} else {
					total++;
					File file2 = new File(file.getPath() + "/" + files[i]);
					FileInputStream input = new FileInputStream(file2);
					flag = ftp.storeFile(file2.getName(), input);
					input.close();
					if(!flag){
						logger.error("创建文件失败，请检查配置是否正确或是否有权限操作！");
						throw new Exception(ftp.getStatus());
					}
					success++;
				}
			}
		} else {
			File file2 = new File(file.getPath());
			FileInputStream input = new FileInputStream(file2);
			flag = ftp.storeFile(file2.getName(), input);
			input.close();
			if(!flag){
				logger.error("创建文件失败，请检查配置是否正确或是否有权限操作！");
				throw new Exception(ftp.getStatus());
			}else{
				success++;
			}
		}
	}
	
	/**
	 * 下载
	 * @param remotePath
	 * @param localPath
	 * @throws IOException 
	 */
	private void download(String remotePath,String localPath) throws IOException{
		FTPFile[] files = ftp.listFiles(remotePath);
		for(int i = 0;i < files.length;i++){
			FTPFile remoteFile = files[i];
			if(remoteFile.isDirectory()){
				File localDir = new File(localPath + "/" + remoteFile.getName());
				if(!localDir.exists()){
					localDir.mkdirs();
				}
				download(remotePath + "/" + remoteFile.getName(),localPath+"/"+remoteFile.getName());
			}else{
				File localfile = new File(localPath + File.separator + remoteFile.getName());
				FileOutputStream fos = null;
				total++;
				if (!localfile.exists()) {
					fos = new FileOutputStream(localfile);
					ftp.retrieveFile(remoteFile.getName(), fos);
				} else {
					logger.info("开始删除文件");
					localfile.delete();
					logger.info("文件已经删除");
					fos = new FileOutputStream(localfile);
					ftp.retrieveFile(remoteFile.getName(), fos);
				}
				success++;
			}
		}
	}
}
