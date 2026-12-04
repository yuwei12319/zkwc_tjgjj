package com.core.mask;

import java.sql.Connection;
import java.util.Date;

import org.apache.log4j.Logger;
import com.core.pool.ThreadPool;
import com.core.utils.RetMsg;
import com.core.utils.ShellUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.entity.Dictionary;
import com.zhhr.entity.FtpTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.entity_http.AutoDsdDownLoadTask;
import com.zhhr.service.FtpTaskService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * 脱敏文件打tar.gz包后自动下发
 * @author yuw
 */
public class AutoBjDownLoadTask extends AutoDownLoadTask {
	Logger logger = Logger.getLogger(AutoBjDownLoadTask.class);
	Logger task_logger = null;
	ThreadPool pool = null;
	Task task = null;
	Users users = null;
	String realPath = null;
	AutoDsdDownLoadTask autoTasks = null;
	
	boolean isTaskRun = false; // 任务线程池
	boolean flag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	
	boolean isTableTaskRun = false; // 表任务线程池
	TableTask tableTask  = null;
	
	FtpTaskService ftpTaskService = (FtpTaskService)SpringUtil.getBean("ftpTaskService");
	/**
	 * 主任务用到的构造函数
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public  AutoBjDownLoadTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag,AutoDsdDownLoadTask autoTasks){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.flag = flag;
		this.isTaskRun = true;
		this.autoTasks = autoTasks;
		//task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}
	
	/**
	 * get  oracle connection
	 */
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	public  void run (){
		logger.info(" 自动sftp下载到197 ");
		String downloadPath = this.autoTasks.getDownloadPath();

		//downloadPath：/data/2022060103/csteam/

		String downloadPathTarGz = getTarGzName(downloadPath);

		//-------如文件下载任务---------start------
		FtpTask ftpTask= new FtpTask();
		String tarShell = "tar zcvf "+downloadPathTarGz+"  "+downloadPath;
		logger.info("1.1tarShell=:"+tarShell);
		//downloadPath = "E:/gp_files/test1.txt";
		downloadPath = downloadPathTarGz;
		logger.info("2.创建sftp任务!");
		String dsdCode = autoTasks.getDsdCode();
		//String downloadPath = autoTasks.getDownloadPath();
		String xmSSS = autoTasks.getXmSSS();//所属室
		Dictionary dic = DictUtil.getDictValueByCode("TMSJPWD", xmSSS);
		String tmSJPWD="";//
		String localPath="";
		if(null != dic && (null!=dic.getValue()&& !dic.getValue().trim().equals(""))){
			tmSJPWD = dic.getValue() ;//密码
			localPath= dic.getDescription();//地址
		}else{
			logger.error(dsdCode+xmSSS+"项目所属室密码为空！");
			return ;
		}
		String IP197 = ParamUtil.getParamValue("197IP");
		String PORT197 = ParamUtil.getParamValue("197PORT");
		logger.info("dic.getCode=:"+dic.getCode()+"|tmSJPWD=:"+tmSJPWD+"|xmSSS=:"+xmSSS+"|localPath=:"+localPath+"|downloadPath=:"+downloadPath);
		String businessType = "UPLOAD";
		String way = "SFTP";
		logger.info("3.执行sftp任务!");
		ftpTask.setBusinessType(businessType);ftpTask.setWay(way);ftpTask.setIp(IP197);ftpTask.setPort(PORT197);
		ftpTask.setTaskName("sftp_"+dsdCode);ftpTask.setId(dsdCode);ftpTask.setCreationDate(new Date());
		ftpTask.setCreatedBy(autoTasks.getExecuteUserId());ftpTask.setUsername(xmSSS);
		ftpTask.setPassword(tmSJPWD);ftpTask.setLocalPath(downloadPathTarGz);ftpTask.setServerPath(localPath);
		FtpTask ftpTask1 = null;
		FtpTask executeFtpTask = null;
		try{
			ftpTask1 = ftpTaskService.selectByPrimaryKey(dsdCode);
			if(null == ftpTask1){
				ftpTaskService.add(ftpTask);
				executeFtpTask = ftpTask;
			}else{
				ftpTaskService.update(ftpTask);
				executeFtpTask = ftpTask;
			}
		}catch(Exception e){
			e.printStackTrace();
			//0初始化;1执行中;2完成;3失败;4成功
			ftpTask1 = ftpTaskService.selectByPrimaryKey(dsdCode);
			if(null != ftpTask1){

				if(null != ftpTask1.getStatus()){
					switch (ftpTask1.getStatus()){
						case 0:logger.error(dsdCode+"上传下载任务初始化！");
						case 1:logger.error(dsdCode+"上传下载任务执行中！");
						case 2:logger.error(dsdCode+"上传下载任务完成！");
						case 3:logger.error(dsdCode+"上传下载任务失败！");
						case 4:logger.error(dsdCode+"上传下载任务成功！");
					}
				}else{
					logger.error(dsdCode+"上传下载任务状态异常"+ftpTask1.getStatus());
				}

			}else{
				logger.error(dsdCode+"上传下载任务创建异常："+e.getMessage());
			}

			return ;
		}
		//-------如文件下载任务---------end------
		if(executeFtpTask == null){
			logger.error("获取任务失败");
			return;
		}
		//1.对脱敏文件路径进行tar.gz 压缩
		logger.info("1.对脱敏文件路径进行tar.gz 压缩!");
		ShellUtils.callShellStr(tarShell);
		/** ShellUtils.callShellStr(chown);
				tar zcvf aa.tar.gz  /aa/  */
		RetMsg retMsg = ftpTaskService.start(executeFtpTask);
		//--------------------------end-----------------
		this.pool.destroyPool();
		logger.info("自动sftp下载到197完成！");
	}
	/**
	 * 通过地址获取.tar.gz
	 * @param downLoadPath
	 * @return
	 */
	private String getTarGzName(String downLoadPath){
		String endStr = downLoadPath.substring(downLoadPath.length()-1,downLoadPath.length());
		if("/".equals(endStr) || "\\".equals(endStr)){
			return downLoadPath.substring(0,downLoadPath.length()-1)+".tar.gz";	
		}else{
			return downLoadPath+".tar.gz";	
		}
	}
	
	private FtpTask  getSftpTask(AutoDsdDownLoadTask autoTasks){
		
		FtpTask ftpTask = new FtpTask();
		
		String dsdCode = autoTasks.getDsdCode();
		String xmSSS = autoTasks.getXmSSS();
		//1.任务名称: 2.IP地址: 3.用户名: 4.密码: 5.端口: 6.服务端路径: 7.本地端路径: 8.上传方式:SFTP 9.业务类型:上传
		//business_type =UPLOAD   way = SFTP
		
		Dictionary dictionary = DictUtil.getDictValueByCode("TMSJPATH", xmSSS);
		dictionary.getValue();//含义:密码value
		dictionary.getDescription();//描述:文件路径地址description
		dictionary.getName();//字典值类型: 用户名name
		String IP197 = ParamUtil.getParamValue("197IP");
		int Port197 = Integer.getInteger(ParamUtil.getParamValue("197PORT"));
	//	ftpTask.setIp(ip)
		
		
		
		
		
		return null;
	}
	
	public static void main(String[] arg){
		//filePath.lastIndexOf("/")
		String aa = "aa/sdf/asdf\\";
		
		
		String endStr = aa.substring(aa.length()-1,aa.length());
		
		
		System.out.println(endStr);
		
		System.out.println("/".equals(endStr));
		
		System.out.println("\\".equals(endStr));
		
		System.out.println("aaa/".lastIndexOf("/"));
		
	}
	
	
}
