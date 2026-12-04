package com.transfer;

import com.core.utils.RetMsg;
import com.zhhr.entity.FtpTask;

public class FTPTransferManager {
	
	public RetMsg startTask(FtpTask task){
		RetMsg msg = new RetMsg();
		msg.setRetCode("0000");
		msg.setRetMessage("FTP传输启动成功！");
		if("FTP".equals(task.getWay())){
			FTPTransferThread transfer = new FTPTransferThread(task);
			transfer.start();
		}else if("SFTP".equals(task.getWay())){
			SFTPTransferThread transfer = new SFTPTransferThread(task);
			transfer.start();
		}
		return msg;
	}
	
}
