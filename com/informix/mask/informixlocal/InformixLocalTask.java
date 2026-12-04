package com.informix.mask.informixlocal;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.informix.mask.hload.localdb.HloadInformixLocalThread;
import com.informix.utils.InformixUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class InformixLocalTask extends DbToDbTask {

	private static Logger logger = Logger.getLogger(InformixLocalTask.class);

	Task task = null;
	ThreadPool maskingPool = null;//脱敏线程
	ThreadPool copyTaskPool=null;//复制到临时表的线程池
	private Users users = null;// 用户信息
	String realPath=null;
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	private TableTask table;
	private boolean startFlag;
	
	public InformixLocalTask(ThreadPool localTaskpool,ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.copyTaskPool=localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.users = users;
		this.realPath=realPath;
		this.isTaskRun = true;
		this.startFlag=flag;
	}
	
	public InformixLocalTask(ThreadPool localTaskpool,ThreadPool pool, Task task,TableTask table, Users users,String realPath) {
		this.copyTaskPool=localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.users = users;
		this.realPath=realPath;
		this.isTableTaskRun = true;
		this.table = table;
	}

	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeInformixConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	@Override
	public int getThreadRowNum() {
		return 0;
	}
	
	@SuppressWarnings("unchecked")
	@Override
	public LinkedList prepareThread(String sourceOwner) {
		return null;
	}
	
	public void run() {
		//1.初始化资源
		Connection sourceConn = null;
		Helper helper=new Helper();
		List<TableTask> list= null;//表任务list
		TaskHis taskHis = null;
		
		if (isTaskRun) {
			if(startFlag){//重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			}else{//执行(只执行失败的,但是第一次执行执行所有)
				list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
				if(null==list || list.size()==0){
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.copyTaskPool.destroyPool();
					this.maskingPool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					TaskManager.taskMap.remove(this.task.getId()+ "_1");
					return;
				}
			}
		
		} else {
			list = super.getTableTaskByTableId(this.table.getTableId());
		}
		
		TaskManager.updateTaskStatus(this.task.getId(), 3);// 主任务3=执行中
		TaskManager.updateTaskStartDate(this.task.getId(), new Date());//主任务 设置开始时间
		TaskManager.updateNullTaskEndDate(this.task.getId());//主任务 结束时间先置空
		
		if(isTaskRun){
			//更新主任务的状态
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			
		}else{
			TableTaskManager.updateTableTaskStatus(table.getTableId(), 3);
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		}
		
		try {
			sourceConn = getDbConnection(this.task.getSourceId());
			
			long tabCount = 0L;
			String table_id = "" ;
			//分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
			
			tableTaskList:for (TableTask tableTask : list) {
				
				boolean tag = false;
				
				super.insertBranchHis(taskHis,tableTask);//记录表任务  
				String isSysCount = tableTask.getIsSysCount();
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				//获取原表数据量
				tabCount = InformixUtils.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTask.getTableName(), sourceConn);
				//tabCount = As400Helper.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTask.getTableName(), sourceConn);
				
				table_id = tableTask.getTableId();
				//d.更新表任务状态，开始时间,清空结束时间
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(tabCount);
				table_temp.setTargetCount(0L);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
				TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
				
				
				//获取脱敏方式1.分页2.分区3.分块4.shell工具
				String maskWay = tableTask.getMaskWay();
				// 获取表名
				String tableName = tableTask.getTableOwner() + "." + tableTask.getTableName();
				// 临时表名
				String tableTmp = "";
				
				if(!ContantsUtils.MASK_WAY_HLOAD.equalsIgnoreCase(maskWay)){
					tableTmp = StringUtils.getOtherDBTmpTableName("INFORMIX",tableTask.getTableOwner(),tableTask.getTableName(),30);
					try {
						String tableSql = tableTask.getCreateTableSql();
						logger.info("创建临时表sql=:"+tableSql);
						DBUtils.executeSql(tableSql, sourceConn);
					} catch (Exception e) {// 创建临时表失败
						logger.error("retCode=8998;retMessage=创建临时表失败:"+ e.getMessage());
						super.updateTableTaskStatusStartDateEndDate(tableTask.getTableId(), "retCode=8998;retMessage=创建临时表失败:"+ e.getMessage(), 5);
						Helper.insertTableErrorInf(task, tableTask, tableTmp, "", "", 0,"创建临时表异常:"+e.getMessage());
						continue;
					}
				}
			
				
				
				List<String> split_sql_list =null;
				// 删除分页线程记录
				super.deleteTablePagingByTableId(tableTask.getTableId());
			
			
				
				try {
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
						split_sql_list = InformixUtils.getColNameByPagingSQL(logger,isSysCount,tableTask.getTableOwner(), tableTask.getTableName(), super.getColumns(tableTask
								.getTableId()), tableTask.getSplitNumber(), sourceConn,tabCount);
					}else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
						//分块
					}else if (ContantsUtils.MASK_WAY_HLOAD.equalsIgnoreCase(maskWay)) { // HLOAD
						
						tag = true;
						TablePaging copy_tablePaging = new TablePaging();
						copy_tablePaging.setId(UUIDUtil.getUUID());
						copy_tablePaging.setSeq(1);
						copy_tablePaging.setTableId(tableTask.getTableId());
						copy_tablePaging.setTaskId(task.getId());
						copy_tablePaging.setPagingType(4);//1=复制到分页表sql
						copy_tablePaging.setQuerysql(" ");
						copy_tablePaging.setCreatedBy(this.users.getUserId());
						copy_tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
						copy_tablePaging.setCreationDate(new Date());
						copy_tablePaging.setLastUpdateDate(new Date());
						tpm.insert(copy_tablePaging);
					}
				} catch (SQLException e) {
					e.printStackTrace();
					TableTask table_failure = new TableTask();
					table_failure.setTableId(tableTask.getTableId());
					table_failure.setEndDate(new Date());
					table_failure.setLastUpdatedBy(users.getUserId());
					table_failure.setLastUpdateDate(new Date());
					table_failure.setRetmessage("获取线程分割sql失败："+e.getMessage());
					table_failure.setStatus(5);// 5失败
					TableTaskManager.updateTableTask(table_failure);
					Helper.insertTableErrorInf(task, tableTask, tableTmp, "", "", 0,"获取线程分割sql异常:"+e.getMessage());
					continue;
				}
			
				
				if(null==split_sql_list && tag==false){
					logger.error("表用户:"+tableTask.getTableOwner()+"||表名:"+tableTask.getTableName()+
							"||脱敏方式:"+tableTask.getMaskWay()+"||"+tableTask.getStoreSize()/1024+"M");
					continue;
				}

				
				if(null!=split_sql_list && split_sql_list.size()>=1){
					for(int i=0;i<split_sql_list.size();i++){
						if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
							break tableTaskList;
						}
						if(i==0){
							logger.info(">>size>>>"+split_sql_list.size());
//							System.out.println(">>sql0>>>"+split_sql_list.get(0));
						}
						//获取脱敏的分页sql
						String mask_split_sql=split_sql_list.get(i).replace(tableName, tableTmp);
						//插入复制到临时表的分页语句
						TablePaging copy_tablePaging = new TablePaging();
						copy_tablePaging.setId(UUIDUtil.getUUID());
						copy_tablePaging.setSeq(i+1);
						copy_tablePaging.setTableId(tableTask.getTableId());
						copy_tablePaging.setTaskId(task.getId());
						copy_tablePaging.setPagingType(1);//1=复制到分页表sql
						copy_tablePaging.setQuerysql(split_sql_list.get(i));
						copy_tablePaging.setCreatedBy(this.users.getUserId());
						copy_tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
						copy_tablePaging.setCreationDate(new Date());
						copy_tablePaging.setLastUpdateDate(new Date());
						tpm.insert(copy_tablePaging);
						//插入本地脱敏的分页语句
						TablePaging mask_tablePaging = new TablePaging();
						mask_tablePaging.setId(UUIDUtil.getUUID());
						mask_tablePaging.setSeq(i+1);
						mask_tablePaging.setTableId(tableTask.getTableId());
						mask_tablePaging.setTaskId(task.getId());
						mask_tablePaging.setPagingType(2);//2=脱敏sql
						mask_tablePaging.setQuerysql(mask_split_sql);
						mask_tablePaging.setCreatedBy(this.users.getUserId());
						mask_tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
						mask_tablePaging.setCreationDate(new Date());
						mask_tablePaging.setLastUpdateDate(new Date());
						tpm.insert(mask_tablePaging);
					}   
				}  
				//执行主体
				
				this.run_table_task(tableTask,tableTmp,tableName,helper,sourceTargetDef.getFileCharset());
			} 		
			
			// 4.检查线程池状态(及完成后修改状态)
			super.checkLocalMaskingTaskState(copyTaskPool, maskingPool, isTaskRun, task, isTableTaskRun, table);
			
			super.updateHis(this.task,list);//结束时更新
			
		}catch (Exception e) {
			e.printStackTrace();
		}finally{
				try {
					if(sourceConn!=null && !sourceConn.isClosed()){
						
						sourceConn.close();
						logger.info("数据库连接关闭!!!");
						sourceConn=null;
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
		}
		// 释放资源
		this.copyTaskPool.destroyPool();
		this.maskingPool.destroyPool();
	}
	
	/**执行主体
	 * @param tableTask 表任务
	 * @param tableTmp 临时表名
	 * @param tableName 原表名
	 * @param helper 
	 */
	private void run_table_task(TableTask tableTask, String tableTmp, String tableName, Helper helper,String fileCharset) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	   // List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),1);
		 Integer[] types = {1,4};
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingTypes(tableTask.getTableId(),types);
	    addTask:for (int i = 0; i < list.size(); i++) {
				TablePaging tablePaging =list.get(i);
				
				
				logger.debug("进入队列:::"+i);
				
				while(true){
					if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
						logger.info("任务终止，添加线程终止...");
						break addTask;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if(this.copyTaskPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
						
						if(tablePaging.getPagingType()==4){
							HloadInformixLocalThread hloadInformixLocalThread = new HloadInformixLocalThread(0,copyTaskPool,task,
									tableTask, task.getSourceId(), tableTask.getTableOwner(),
									tableTask.getTableName(),task.getTargetId(),
									tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
									null,
									null, isTaskRun,this.realPath,fileCharset,maskingPool);
							this.copyTaskPool.addExecuteTask(hloadInformixLocalThread);
						}else{
							// 分页方式向临时表复制数据线程
							InformixLocalInsertTmpThread InsertTmpThread = new InformixLocalInsertTmpThread(task,
									maskingPool,tableTmp, tablePaging.getQuerysql(),tableTask,tablePaging.getId()
									,this.users,tableName,helper,realPath,i);
							
							this.copyTaskPool.addExecuteTask(InsertTmpThread);
						}
						
						
						
						logger.info("第"+tablePaging.getSeq()+"分页复制任务，加入线程池");
						break;
					}

				}
				
				//this.copyTaskPool.addExecuteTask(InsertTmpThread);
		}
	}
}