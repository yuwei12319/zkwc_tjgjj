package com.greenplum.mask.dbtofile;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.ShellUtils;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.utils.GreenPlumHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class GpToFileTask extends DbToDbTask {

	Logger logger = Logger.getLogger(GpToFileTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的

	public GpToFileTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public GpToFileTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}
	
/*	@Override
	public int getThreadRowNum() {
		return 0;
	}*/
	
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		return null;
	}
	
	public SourceTargetDef getConnectionInfo(String sourceTargetId){
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		return std;
	}
	
	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {
		return null;
	}
	
	
	public void run() {
		
		TaskHis taskHis = null;
		//获取源和目标的连接
		SourceTargetDef sourceDef = this.getConnectionInfo(task.getSourceId());
		//创建源对象
		PostgreSQLDatabase psqldb_source = new PostgreSQLDatabase(
				sourceDef.getIpAddress(), sourceDef.getPortNumber()+"", sourceDef.getDatabaseName(), 
				sourceDef.getDatabaseUser(), sourceDef.getDatabasePassword());
		
		// 1.得到脱敏或迁移表
		List<TableTask> list = null;
		if (isTaskRun) {
			list = super.getDisableTableTaskByTaskId(this.task.getId());
		} else if(isTableTaskRun){
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		// 2.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空

			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		} else if(isTableTaskRun) {
			//TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
		}
		
		//获取执行线程数
		Integer threadCount = 1;
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String log_file_path =  ParamUtil.getParamValue("LOG_FILE_PATH");
		int i=0;
		
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");

		try {
			// 执行表任务
			runTask(taskHis, psqldb_source, null, sourceDef, null, tpm,
					null, threadCount, log_file_path, interfaceUrl,
					null,  0,  null,
					null,  null, null,
					null,  null,
					 0
					);
		
			// 检查线程池状态
			// super.checkTaskState(this.pool, isTaskRun, this.task,
			// isTableTaskRun,this.tableTask);
			// 2个线程池
			super.checkPoolState(this.pool);
			//用户行为日志记录
			//UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
			
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				String local_temp_path = null;
				CometEngine cometEngine= CometContext.getInstance().getEngine();
				// 更新状态
				if (isTaskRun) {
					TaskManager.taskMap.remove(task.getId());
					TaskManager.updateTaskEndDate(task.getId(), new Date());
					//判断是否是在web下执行
					
				}
				if (isTableTaskRun) {
					TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
					
				}

			}
		
		
		super.updateHis(this.task,list);//结束时更新
		
		// 回收资源
		super.updateTaskStatus(task);// 更新任务状态
				
		//回收资源
		this.pool.destroyPool("线程池资源回收完成!");
		String targetId = task.getTargetId();
		
		SourceTargetDefMapper sourceTargetDm=(SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = sourceTargetDm.selectByPrimaryKey(targetId);
		String filePath = sourceTargetDef.getFilePath();
		String BJ_BANK_CHOWN = ParamUtil.getParamValue("BJ_BANK_CHOWN");
		String chown = BJ_BANK_CHOWN+" "+filePath;
		/*try {
			logger.info("授权命令=："+chown);
			ShellUtils.execLocalCmd(chown);
		} catch (JSchException e) {
			logger.error("授权命令=："+chown+"异常："+e.getMessage());
			e.printStackTrace();
		}*/
		
			logger.info("授权命令=："+chown);
			ShellUtils.callShellStr(chown);
	}

	@Override
	public int getThreadRowNum() {
		// TODO Auto-generated method stub
		return 0;
	}
	
	private void runTask(TaskHis taskHis, PostgreSQLDatabase psqldb_source, PostgreSQLDatabase psqldb_target, SourceTargetDef sourceDef,
			SourceTargetDef targetDef, TablePagingMapper tpm,TablePartitionTaskMapper tptm,
		int threadCount,String log_file_path,String interfaceUrl,
			String gp_gpfdist_ip, int gp_gpfdist_port,final String gp_check_table_structure,
			String gp_source_file_path, String gp_external_path,String gp_file_server_ip,
			String	gp_file_server_user_password, String gp_file_server_user_name,
			Integer gp_file_server_sftp_port	
			) throws SQLException {

		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();
		//int table_length = 0;
		int i=0;
		TableTask tableTask = null;
		if (isTaskRun) {
			// 执行，首先执行有IP 地址的表任务
			List<TableTask> failtableTasks = null;
			// 重新执行
			if (startFlag) {
				// ip 制默认值
				tableTaskMapper.updateBathIPByTaskId(this.task.getId(), TEMPIPSTATE);
				logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
				//task_logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
			} else {
				// 执行
				failtableTasks = tableTaskMapper.getFailTableTaskByTaskId(this.task.getId(), localIP, null);
			}

			if (failtableTasks != null && failtableTasks.size() > 0) {

				failTableQueue = new ConcurrentLinkedQueue<TableTask>();
				for (TableTask failtableTask : failtableTasks) {
					failTableQueue.offer(failtableTask);
				}

			}
			Double cpuusage = Double.valueOf(ParamUtil.getParamValue("CPUUSAGE"));
			Double memoryusage = Double.valueOf(ParamUtil.getParamValue("MEMORYUSAGE"));

			String taskId = this.task.getId();
			String tableId = this.tableTask == null ? null : this.tableTask.getTableId();
			while (true) {
				tableTask = getTableTask(tableTaskMapper, localIP, cpuusage, memoryusage, taskId, tableId, isTaskRun,
						startFlag);
				if (tableTask == null) {
					break;
				}
				//boolean label = runTableTask(tableTask, taskHis,  psqldb_source,  psqldb_target, sourceDef, targetDef, tpm);
				boolean label =	runTableTask( i++,tableTask, taskHis,  psqldb_source,  psqldb_target,
						 sourceDef,  targetDef,  tpm, tptm, threadCount, log_file_path, interfaceUrl,
						 gp_gpfdist_ip,  gp_gpfdist_port,  gp_check_table_structure,
						 gp_source_file_path,  gp_external_path, gp_file_server_ip,
							gp_file_server_user_password,  gp_file_server_user_name,
						 gp_file_server_sftp_port);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.tableTask.getAttribute7()) || this.tableTask.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.tableTask.getTableId(), localIP);
			}
			runTableTask( i,this.tableTask, taskHis,  psqldb_source,  psqldb_target,
					 sourceDef,  targetDef,  tpm, tptm, threadCount, log_file_path, interfaceUrl,
					 gp_gpfdist_ip,  gp_gpfdist_port,  gp_check_table_structure,
					 gp_source_file_path,  gp_external_path, gp_file_server_ip,
						gp_file_server_user_password,  gp_file_server_user_name,
					 gp_file_server_sftp_port
					);
			//runTableTask(this.tableTask, taskHis, sourceConn, targetConn, sourceDef, targetDef, tpm);
		}

	}
	
	
	private boolean runTableTask(int i,TableTask table, TaskHis taskHis, PostgreSQLDatabase psqldb_source, PostgreSQLDatabase psqldb_target,
			SourceTargetDef sourceDef, SourceTargetDef targetDef, TablePagingMapper tpm,TablePartitionTaskMapper tptm,int threadCount,String log_file_path,String interfaceUrl,
			String gp_gpfdist_ip, int gp_gpfdist_port,final String gp_check_table_structure,
			String gp_source_file_path, String gp_external_path,String gp_file_server_ip,
			String	gp_file_server_user_password, String gp_file_server_user_name,
			Integer gp_file_server_sftp_port
			) {
		boolean label = false;

		
		//获取源连接
		Connection source_conn=null;
		try {
			source_conn = psqldb_source.getGreenplumConnection();
		} catch (SQLException e) {
			psqldb_source.closeConnection(source_conn);
			TableTask table_tem = new TableTask();
			table_tem.setTableId(table.getTableId());
			table_tem.setStartDate(new Date());
			table_tem.setEndDate(new Date());
			table_tem.setRetmessage("获取数据源连接异常:" + e.getMessage());
			table_tem.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table_tem);
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取数据源连接异常：" + e.getMessage());
			logger.error("获取数据源连接异常:" + e.getMessage());
			e.printStackTrace();
			label = true;
			return label;
		}
		
		++i;
		super.insertBranchHis(taskHis, table);// 记录表任务
		// 更新表任务状态，开始时间,清空结束时间
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table.getTableId());
		// table_temp.setStartDate(new Date());
		table_temp.setStatus(8);// 8等待
		table_temp.setTargetCount(0L);// 目标数量设置为0
		TableTaskManager.updateTableTask(table_temp);
		TableTaskManager.updateNullTableTaskStartDate(table.getTableId());// 清空开始时间
		TableTaskManager.updateNullTableTaskEndDate(table.getTableId());// 清空结束时间
		TableTaskManager.updateNullTableTaskRetMessage(table.getTableId());// 清空返回信息
		//Connection target_conn=psqldb_target.getConnection();
		
		// 统计行数
		try {
			if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("GP_COUNT_SOURCE_NUM"))) {// 统计源表数量
				String sql_count = "select count(1) from " + "\""
						+ table.getTableOwner() + "\".\""
						+ table.getTableName() + "\"";
				long sourceNum = 0l;
				TableTask tableCount = new TableTask();
				tableCount.setTableId(table.getTableId());
				// 查询源表数据量
				long start=System.currentTimeMillis();
				sourceNum = DBUtils.queryCount(sql_count, source_conn);
				logger.info(table.getTableOwner()+"."+table.getTableName()+" 统计源表数量："+sourceNum+" , 统计用时："+(System.currentTimeMillis()-start)/1000.0+" 秒");
				tableCount.setSourceCount(sourceNum);
				TableTaskManager.updateTableTask(tableCount);
			}
		} catch (SQLException e) {
			logger.error(table.getTableOwner()+"."+table.getTableName()+" 获取源表数据量异常！");
			e.printStackTrace();
		}finally{
			psqldb_source.closeConnection(source_conn);
		}
		

		// 删除分页线程记录
		super.deleteTablePagingByTableId(table.getTableId());
		// 分页入库 -- on start --
		if ("Y".equals(table.getPartitionTable())) {
			// 分区表
			List<TablePartitionTask> checked_partition_list = tptm
					.getCheckedTablePartitionTaskListByTableId(table
							.getTableId());
			if (checked_partition_list.size() > 0) {
				// 分区子表
				for (TablePartitionTask checked_partition : checked_partition_list) {
					TablePaging tablePaging = new TablePaging();
					tablePaging.setId(UUIDUtil.getUUID());
					tablePaging.setSeq(i + 1);
					tablePaging.setTableId(table.getTableId());
					tablePaging.setTaskId(task.getId());
					tablePaging.setPagingType(1);// 1=sql
					// 分区子表名
					String loadName = "\"" + table.getTableOwner()
							+ "\".\""
							+ checked_partition.getPartitionName() + "\"";
					
					String query_sql = "SELECT * FROM " + loadName;

					String childStatement = null;
					if (null != checked_partition.getChildStatement()) {
						childStatement = checked_partition
								.getChildStatement();
						childStatement = childStatement.trim();
						if (!"".equals(childStatement)) {
							query_sql = "SELECT * FROM " + loadName
									+ " where " + childStatement; // 分区带where子条件
						}

					}
					tablePaging.setQuerysql(query_sql);
					tablePaging.setCreatedBy(this.users.getUserId());
					tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					tablePaging.setCreationDate(new Date());
					tablePaging.setLastUpdateDate(new Date());
					tablePaging.setAttribute1(checked_partition
							.getPartitionName());// copy源表
					tablePaging.setAttribute2(checked_partition
							.getPartitionName());// copy目标表
					// tablePaging.setUploadState("Y");
					tpm.insert(tablePaging);
				}
				//psqldb_target.closeConnection(target_conn);
			} else {
				// 分区主表
				TablePaging tablePaging = new TablePaging();
				tablePaging.setId(UUIDUtil.getUUID());
				tablePaging.setSeq(i + 1);
				tablePaging.setTableId(table.getTableId());
				tablePaging.setTaskId(task.getId());
				tablePaging.setPagingType(1);// 1=sql
				String loadName = "\"" + table.getTableOwner() + "\".\""
						+ table.getTableName() + "\"";
				String query_sql = "SELECT * FROM " + loadName;
				if (null != table.getExecuteCondition()
						&& !"".equalsIgnoreCase(table.getExecuteCondition()
								.trim())) {
					query_sql = "SELECT * FROM " + loadName + " where "
							+ table.getExecuteCondition();
				}
				tablePaging.setQuerysql(query_sql);
				tablePaging.setCreatedBy(this.users.getUserId());
				tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				tablePaging.setCreationDate(new Date());
				tablePaging.setLastUpdateDate(new Date());
				tablePaging.setAttribute1(table.getTableName());// copy源表
				tablePaging.setAttribute2(table.getTargetTableName());// copy目标表
				// tablePaging.setUploadState("Y");
				tpm.insert(tablePaging);
			}

		} else {
			// 非分区表
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(UUIDUtil.getUUID());
			tablePaging.setSeq(i + 1);
			tablePaging.setTableId(table.getTableId());
			tablePaging.setTaskId(task.getId());
			tablePaging.setPagingType(1);// 1=sql
			String loadName = "\"" + table.getTableOwner() + "\".\""
					+ table.getTableName() + "\"";
			String query_sql = "SELECT * FROM " + loadName;
			if (null != table.getExecuteCondition()
					&& !"".equalsIgnoreCase(table.getExecuteCondition()
							.trim())) {
				query_sql = "SELECT * FROM " + loadName + " where "
						+ table.getExecuteCondition();
			}
			tablePaging.setQuerysql(query_sql);
			tablePaging.setCreatedBy(this.users.getUserId());
			tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
			tablePaging.setCreationDate(new Date());
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setAttribute1(table.getTableName());// copy源表
			tablePaging.setAttribute2(table.getTargetTableName());// copy目标表
			// tablePaging.setUploadState("Y");
			tpm.insert(tablePaging);
		}
	
		
		// 分页入库 -- on end --

		// 脱敏 加入线程池
		List<TablePaging> paging_list = tpm.getTablePagingListByTableIdAndPagingType(table.getTableId(), 1);

		// TODO 加入线程池
		List<PostgreSQLProfile> profiles = new ArrayList<PostgreSQLProfile>();
		for (TablePaging paging : paging_list) {
			// 设置参数
			PostgreSQLProfile profile = new PostgreSQLProfile();
			profile.setThreadNumber(threadCount);// 线程数
			// profile.setSectionLineCount(10000);
			// 分区表名
			String loadName = "\"" + table.getTableOwner() + "\".\""
					+ paging.getAttribute1() + "\"";
			// 目标表名
			String targetName = "\"" + table.getTargetTableOwner()
					+ "\".\"" + paging.getAttribute2() + "\"";

			profile.setLoadTable(loadName);
			// profile.setPartitionExecuted(true);//分区执行
			profile.setLoadTableSql(paging.getQuerysql());

			if ("Y".equalsIgnoreCase(table.getSkipDirtyData())) {
				String dirtyCount = ParamUtil.getParamValue("GP_SKIP_DIRTY_COUNT");
				profile.setSkipRowCount(Integer.parseInt(dirtyCount));
			} else {
				profile.setSkipRowCount(2);
			}
			profile.setTargetTable(targetName);
			profile.setErrorTable("product_error");
			Helper helper = new Helper();
			// 获取列名和算法名称的map
			Map<String, String> maskInfo = null;
			Map<String, JavaClassReaderInterface[]> ruleAssignsMap = null;
			try {
				maskInfo = helper.getMaskInfo(table.getTableId());
				ruleAssignsMap = helper.getRuleAssignsMap(log_file_path,
						interfaceUrl, table.getTableId(), threadCount);
			} catch (Exception e) {
				TableTask table_tem = new TableTask();
				table_tem.setTableId(table.getTableId());
				table_tem.setStartDate(new Date());
				table_tem.setEndDate(new Date());
				table_tem.setRetmessage("获取列名或算法名称异常:" + e.getMessage());
				table_tem.setStatus(5);// 失败
				TableTaskManager.updateTableTask(table_tem);
				logger.error("获取列名或算法名称异常");
				Helper.insertTableErrorInf(task, table, "", "", "", 0,
						"获取列名或算法名称异常:" + e.getMessage());
				label = true;
				return label;
			}

			profile.setMaskMethodPairs(maskInfo);
			profile.setMethodPool(ruleAssignsMap);
			profiles.add(profile);
			// 将任务添加进线程池
		}
		// 将任务添加进线程池
		this.addTableLocal(profiles, psqldb_source, psqldb_target, table,
				sourceDef.getFileCharset(), task, paging_list, gp_source_file_path,
				interfaceUrl, gp_external_path, gp_gpfdist_ip,gp_file_server_ip,
				gp_file_server_user_password, gp_file_server_user_name,
				gp_file_server_sftp_port, gp_gpfdist_port);
		// }
		return label;
	
		
	}
	
	
	public void addTableLocal(List<PostgreSQLProfile> profiles,
			PostgreSQLDatabase psqldb_source, PostgreSQLDatabase psqldb_target,
			TableTask tableTask, String databasecharacter, Task task,
			List<TablePaging> paging_list, String gp_source_file_path,
			String interfaceUrl, String gp_external_path, String gp_gpfdist_ip,String gp_file_server_ip,
			String gp_file_server_user_password,
			String gp_file_server_user_name, Integer gp_file_server_sftp_port,
			Integer gp_gpfdist_port) {
		GreenPlumHelper gpHelper = new GreenPlumHelper();
		addTask: for (int i = 0; i < paging_list.size(); i++) {
			String path = gp_source_file_path + this.task.getTaskNo() + "/"
					+ tableTask.getTableOwner() + "/"
					+ paging_list.get(i).getAttribute1() + "/";
			// 删除
		//	GreenPlumHelper.deleteLocalFileByPath(path);
			
			
			GpToFileThread gpToFileThread=new GpToFileThread( profiles.get(i), psqldb_source, tableTask);
			
			/*GpToFileThread gpToFileThread = new GpToFileThread(null,
					pool, users, profiles.get(i), psqldb_source,
					psqldb_target, tableTask, databasecharacter, task,
					paging_list.get(i), path, interfaceUrl, gp_external_path,
					gp_gpfdist_ip,gp_file_server_ip, gp_file_server_user_password,
					gp_file_server_user_name, gp_file_server_sftp_port,
					gp_gpfdist_port);*/
			while (true) {
				if (this.pool.IS_POOL_STOP) {
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);

				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				//if (this.copy_pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
				//由于落文件线程线程数比较小。ContantsUtils.QUEUE_SIZE 默认为50,会造成表任务执行时间比较长
				if (this.pool.taskQueue.size() <= this.pool.getMAX_POOL_SIZE()*2) {
					// 0.检查任务要求和执行的条件
					logger.info("检查落地文件空间要求");
					gpHelper.checkDirectoryFreeSize();// 落文件前检查文件夹剩余空间
					this.pool.addExecuteTask(gpToFileThread);
					logger.debug("GP:" + tableTask.getTableOwner() + "."
							+ tableTask.getTableName() + "<>"
							+ paging_list.get(0).getAttribute1() + "落地线程" + i
							+ "加入线程池..");
					break;
				}
			}
		}
	}

}