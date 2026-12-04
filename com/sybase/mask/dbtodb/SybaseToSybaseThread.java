package com.sybase.mask.dbtodb;

import java.io.File;
import java.util.List;

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.sybase.maskcore.dbtrans;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

public class SybaseToSybaseThread extends DbToDbThread implements Runnable{
	Logger logger = Logger.getLogger(SybaseToSybaseThread.class);
	
	private SourceTargetDef targetDef;
	private SourceTargetDef sourceDef;
	private TableTask table;
	private String realPath;
	private Task task;
	private long sourceCount;
	
	public SybaseToSybaseThread(SourceTargetDef targetDef,
			SourceTargetDef sourceDef, TableTask table, String realPath,Task task,long sourceCount) {
		this.targetDef = targetDef;
		this.sourceDef = sourceDef;
		this.table = table;
		this.task = task;
		this.realPath = realPath.replace("\\", "/");
		this.sourceCount = sourceCount;
	}
	

	@Override
	public void run() {
		
		Logger task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
		logger.info(table.getTableOwner()+"."+table.getTableName()+"脱敏启动!");
		task_logger.info(table.getTableOwner()+"."+table.getTableName()+"脱敏启动!");
		//更新表任务执行状态
		super.updateTableTaskStatus(this.table.getTableId(), 8, 3);//更改任务状态为执行中
		//执行库到文件脱敏
		dbtrans mytrans = new dbtrans();
		//源的链接信息
		mytrans.setsrcServer(sourceDef.getIpAddress());
		mytrans.setsrcPort(sourceDef.getPortNumber()+"");
		mytrans.setsrcDB(sourceDef.getDatabaseName());
		mytrans.setsrcUser(sourceDef.getDatabaseUser());
		String pass = sourceDef.getDatabasePassword();
		try {//解密密码
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			pass=stringEncrypter.decrypt(pass);
		} catch (EncryptionException e1) {
			logger.error(table.getTableOwner()+"."+table.getTableName()+">>源数据库解密密码失败 :"+e1.getMessage());
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+">>源数据库解密密码失败 :"+e1.getMessage());
			e1.printStackTrace();
			super.updateTableTaskStatus(table.getTableId(), "源数据库密码解密失败!"+e1.getMessage(), 5);//失败
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "源数据库密码解密异常:"+e1.getMessage());
			return;
		}
		mytrans.setsrcPassword(pass);
		//分页数
		mytrans.setpageRow(Integer.parseInt(ParamUtil.getParamValue("SYBASE_DEFAULT_PAGING_NUM")));
		//线程数
		mytrans.setthreadNum(1);
		//目标文件路径
		String filePath = ParamUtil.getParamValue("SYBASE_TMPFILE_PATH");
		File file = null;
		try {
			file = new File(filePath);
			if(!file.exists() || !file.isDirectory()){
				file.mkdirs();//文件夹若不存在,创建
			}
		} catch (Exception e) {
			logger.error(table.getTableOwner()+"."+table.getTableName()+">>创建临时文件夹失败 :"+e.getMessage());
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+">>创建临时文件夹失败 :"+e.getMessage());
			e.printStackTrace();
			super.updateTableTaskStatus(table.getTableId(), "创建临时文件夹失败 : "+e.getMessage(), 5);//失败
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "创建临时文件夹异常:"+e.getMessage());
			return;
		}
		mytrans.setfilePath(filePath);//目标文件路径
		//获取要脱敏的列
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		
		List<String> maskCols = tableColumnsTaskDm.getMaskColsByTableId(table.getTableId());
		String maskColStr = "";
		if(null!=maskCols && maskCols.size()!=0){
			for (String maskCol : maskCols) {
				maskColStr += maskCol+";";
			}
			maskColStr = maskColStr.substring(0, maskColStr.lastIndexOf(";"));
		}
		mytrans.setsensitive(maskColStr);
		//文件分隔符
		mytrans.setdelimiter(",");
		//文件后缀名
		mytrans.setsuffix("dat");
		//文件字符集
		mytrans.setencoding(targetDef.getFileCharset());
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		mytrans.setrulesPath(LOG_FILE_PATH);	
		mytrans.setinterfaceUrl(interfaceUrl);	
		mytrans.settable_id(table.getTableId());	
		mytrans.setfilterTable(table.getTableName());
		mytrans.setfuncName("dbtofile");
		try {
			mytrans.dbtran();
		} catch (Exception e) {
			logger.error(table.getTableOwner()+"."+table.getTableName()+">>数据脱敏到临时文件失败 :"+e.getMessage());
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+">>数据脱敏到临时文件失败 :"+e.getMessage());
			e.printStackTrace();
			super.updateTableTaskStatus(table.getTableId(), "数据脱敏到临时文件失败 : "+e.getMessage(), 5);//失败
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "数据脱敏到临时文件异常:"+e.getMessage());
			return;
		} 
		/*//删除.ktr文件
		File ktrFile=new File(filePath+"/"+table.getTableName()+".ktr");
		if(ktrFile.exists()){
			ktrFile.delete();
		}*/
		//脱敏到文件完成,导入到数据库
		dbtrans fileToDb = new dbtrans();
		fileToDb.setdestServer(targetDef.getMachineName());//服务名
		fileToDb.setdestPort(targetDef.getPortNumber()+"");//端口
		fileToDb.setdestDB(targetDef.getDatabaseName());//数据库实例
		fileToDb.setdestUser(targetDef.getDatabaseUser());//用户名
		String targetPass = targetDef.getDatabasePassword();
		try {//解密密码
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			targetPass=stringEncrypter.decrypt(targetPass);
		} catch (EncryptionException e1) {
			logger.error(table.getTableOwner()+"."+table.getTableName()+">>目标数据库解密密码失败 :"+e1.getMessage());
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+">>目标数据库解密密码失败 :"+e1.getMessage());
			e1.printStackTrace();
			super.updateTableTaskStatus(table.getTableId(), "目标数据库密码解密失败!"+e1.getMessage(), 5);//失败
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "目标数据库密码解密异常:"+e1.getMessage());
			return;
		}
		fileToDb.setdestPassword(targetPass);//密码
		fileToDb.setdelimiter(",");
		//读取文件后缀名
		fileToDb.setsuffix("dat");
		fileToDb.setfilterTable(table.getTableName()+";");//导入的表(可以传入多张表)
		fileToDb.setthreadNum(1);
		fileToDb.setfilePath(filePath);//文件路径
		//拼接bcp命令
		StringBuffer bcpCmd = new StringBuffer();
		//export SYBASE=/home/sytest/apache-tomcat-6.0.48/webapps/sybase;
		//export PATH=#PATH:/home/sytest/apache-tomcat-6.0.48/webapps/sybase/OCS-15_0/bin;bcp64 
		//获取sybase客户端路径
		String clientPath = ParamUtil.getParamValue("SYBASE_CLIENT_PATH");
		bcpCmd.append("export LANG="+ParamUtil.getParamValue("SYBASE_CHARSET")+";");
		bcpCmd.append("export SYBASE=").append(clientPath)
		.append("sybase;export PATH=#PATH:").append(clientPath).append("sybase/OCS-15_0/bin;").
		append(clientPath).append("sybase/OCS-15_0/bin/bcp64 ");
		logger.info("执行的bcp命令>>>>>>>>"+bcpCmd.toString());
		task_logger.info("执行的bcp命令>>>>>>>>"+bcpCmd.toString());
		fileToDb.setbcpCmd(bcpCmd.toString());
		fileToDb.setfuncName("filetodb");
		try {
			fileToDb.dbtran();
		} catch (Exception e) {
			logger.error(table.getTableOwner()+"."+table.getTableName()+">>数据导入到目标库失败 :"+e.getMessage());
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+">>数据导入到目标库失败 :"+e.getMessage());
			e.printStackTrace();
			super.updateTableTaskStatus(table.getTableId(), "数据导入到目标库失败: "+e.getMessage(), 5);//失败
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "数据导入到目标库异常:"+e.getMessage());
			return;
		}
		
		//导入完成,删除中间文件
		File fileTmp=new File(filePath+"/"+table.getTableName()+".dat");
		if(fileTmp.exists()){
			fileTmp.delete();
		}
		//修改完成数量
		super.superupdateTableTaskCount(table.getTableId(), sourceCount);
		//执行完毕,更新表任务状态
		super.updateTableTaskStatus(table.getTableId(), "", 4);//成功
		//表任务历史记录
		super.updateTaleHis(table, task);
	}
	
}
