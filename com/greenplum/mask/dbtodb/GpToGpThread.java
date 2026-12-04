package com.greenplum.mask.dbtodb;

import java.sql.SQLException;
import java.util.Date;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.utils.DBUtils;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

/**
 * gp脱敏线程
 * @author tzl
 */
public class GpToGpThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(GpToGpThread.class);
	
	private PostgreSQLProfile profile;//脱敏所需的信息
	private PostgreSQLDatabase psqldb_source;//源库信息
	private PostgreSQLDatabase psqldb_target;//目标库信息
	private TableTask tableTask;//表任务
	private String databasecharacter;//数据库字符集
	private Task task;
	private TablePaging paging;
	
	public GpToGpThread(PostgreSQLProfile profile, PostgreSQLDatabase psqldb_source,
			PostgreSQLDatabase psqldb_target,TableTask tableTask,String databasecharacter,Task task,TablePaging paging) {
		this.profile=profile;
		this.psqldb_source = psqldb_source;
		this.psqldb_target = psqldb_target;
		this.tableTask=tableTask;
		this.databasecharacter=databasecharacter;
		this.task = task;
		this.paging = paging;
	}

	public void run() {
		//更新表状态为执行中
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
	
		//执行脱敏
		PostgreSQLMasking psqlMasking = new PostgreSQLMasking(profile, psqldb_source,psqldb_target,databasecharacter,tableTask,task);
		long retNumber= psqlMasking.mask();
		if(-1l==retNumber){//脱敏失败
			super.updateTablePagingStatus(paging.getId(),3);//2成功；3失败；
			TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),5);//5=失败
		}else{//更新表任务状态(任务成功)
			super.updateTablePagingStatus(paging.getId(),2);//2成功；3失败；		
		}
		
		// 表线程是否全部执行完 统计目标数据行
         if(super.isTablePagingExecuted(this.tableTask)){
        	 long targetNum = 0l;
 			if("Y".equalsIgnoreCase(ParamUtil.getParamValue("GP_COUNT_TARGET_NUM"))){//统计源表数量
				String query = "select count(1) from \""+tableTask.getTargetTableOwner()+"\".\""+tableTask.getTargetTableName()+"\"";
				logger.info("统计目标行数sql >> "+query);
				//查询源表数据量
				try {
					targetNum = DBUtils.queryCount(query, psqldb_target.getConnection());
				} catch (SQLException e) {
					e.printStackTrace();
				}
			
			}
			TableTaskManager.updateTableTargetCount(tableTask.getTableId(),targetNum);
			TableTaskManager.updateTableTaskEndDate(tableTask.getTableId(), new Date());
         }
         //全部执行成功
         if(super.isSucessTablePagingExecuted(tableTask.getTableId())){
			TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),4);//4=成功
         }

		super.updateTaleHis(tableTask, task);
	}

}