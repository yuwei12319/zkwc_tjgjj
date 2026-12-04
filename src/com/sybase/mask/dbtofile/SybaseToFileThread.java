package com.sybase.mask.dbtofile;

import java.util.List;

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import com.core.mask.DbtoFileThread;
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

public class SybaseToFileThread extends DbtoFileThread implements Runnable{
	Logger logger = Logger.getLogger(SybaseToFileThread.class);
	
	private SourceTargetDef targetDef;
	private SourceTargetDef sourceDef;
	private TableTask table;
	private String realPath;
	private Task task;
	private long sourceCount;
	
	public SybaseToFileThread(SourceTargetDef targetDef,
			SourceTargetDef sourceDef, TableTask table, String realPath,Task task,long sourceCount) {
		this.targetDef = targetDef;
		this.sourceDef = sourceDef;
		this.table = table;
		this.realPath = realPath.replace("\\", "/");
		this.task = task;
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
			logger.error(table.getTableOwner()+"."+table.getTableName()+">>解密密码失败 :"+e1.getMessage());
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+">>解密密码失败 :"+e1.getMessage());
			e1.printStackTrace();
			super.updateTableTaskStatus(table.getTableId(), "数据库链接密码解密失败!"+e1.getMessage(), 5);//失败
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "数据库链接密码解密异常:"+e1.getMessage());
			return;
		}
		mytrans.setsrcPassword(pass);
		//分页数
		mytrans.setpageRow(Integer.parseInt(ParamUtil.getParamValue("SYBASE_DEFAULT_PAGING_NUM")));
		//线程数
		mytrans.setthreadNum(1);
		mytrans.setfilePath(table.getTargetTableOwner()+table.getTableOwner()+"/");//目标文件路径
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
		mytrans.setdelimiter(targetDef.getFileSeparator());
		//文件后缀名
		mytrans.setsuffix(targetDef.getFileSuffix().replaceFirst("\\.", ""));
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
			logger.error(table.getTableOwner()+"."+table.getTableName()+">>数据脱敏到文件失败 :"+e.getMessage());
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+">>数据脱敏到文件失败 :"+e.getMessage());
			e.printStackTrace();
			super.updateTableTaskStatus(table.getTableId(), "数据脱敏到文件失败 : "+e.getMessage(), 5);//失败
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "数据脱敏到文件异常:"+e.getMessage());
			return;
		} 
		//删除.ktr文件
		/*File ktrFile=new File(table.getTargetTableOwner()+table.getTableOwner()+"/"+table.getTableName()+".ktr");
		if(ktrFile.exists()){
			ktrFile.delete();
		}*/
		//更新目标表数量
		super.superupdateTableTaskCount(table.getTableId(), sourceCount);
		//执行完毕,更新表任务状态
		super.updateTableTaskStatus(table.getTableId(), "", 4);//成功
		//更新表任务历史记录
		super.updateTaleHis(table, task);
	}
	
}
