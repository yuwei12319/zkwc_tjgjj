package com.hbase.mask;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.hadoop.hbase.Cell;
import org.apache.hadoop.hbase.HTableDescriptor;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Admin;
import org.apache.hadoop.hbase.client.Result;
import org.apache.hadoop.hbase.client.ResultScanner;
import org.apache.hadoop.hbase.client.Scan;
import org.apache.hadoop.hbase.client.Table;
import org.apache.hadoop.hbase.client.coprocessor.AggregationClient;
import org.apache.hadoop.hbase.client.coprocessor.LongColumnInterpreter;
import org.apache.hadoop.hbase.filter.Filter;
import org.apache.hadoop.hbase.filter.FilterList;
import org.apache.hadoop.hbase.filter.PageFilter;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;
import org.springframework.util.StopWatch;


import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.hbase.utils.HbaseConnection;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class HbaseToHbaseTask extends DbToDbTask {

	Logger logger = Logger.getLogger(HbaseToHbaseTask.class);
	
	Logger task_logger = null;
	
	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	String sourceDefId = null;
	String targetDefId = null;
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public HbaseToHbaseTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
		this.sourceDefId =  task.getSourceId();
		this.targetDefId = task.getTargetId();
		task_logger =	Log4jUtil.getLogger("TASK_"+this.task.getId());
	}

	public HbaseToHbaseTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;
		this.sourceDefId =  task.getSourceId();
		this.targetDefId = task.getTargetId();
		task_logger =	Log4jUtil.getLogger("TASK_"+this.task.getId());
	}

	public int getThreadRowNum() {
		int threadRowNum = 500000;
		return threadRowNum;
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = cb.makeHbaseConnection(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return conn;
	}
	
	public LinkedList<?> prepareThread(String source_Owner) {
		return null;
	}

	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public boolean createTargetTableByPara(HbaseConnection targetConn,
			TableTask tableTask,HTableDescriptor hTableDescriptor) {
		try {
			TableName tableName = TableName.valueOf( tableTask.getTargetTableOwner()+":"+tableTask.getTargetTableName());
			Admin admin= targetConn.getHbaseConnection().getAdmin();
			boolean bExist=admin.tableExists(tableName);
			
			if(bExist) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					deleteTable( admin, tableName);
					admin.createTable(hTableDescriptor);
				}else {
					logger.info(tableTask.getTargetTableOwner()+":"+tableTask.getTargetTableName()+"目标表已存在无需创建!!");
				}
			}else {
				// 没有目标表的情况下直接创建
				logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"创建目标表成功!");
				admin.createTable(hTableDescriptor);
			}
			
			return true;
		} catch (Exception e) {
			logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:",e);
			task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:",e);
			e.printStackTrace();
			return false;
		}finally{
//			if(targetConn!=null) {
//				targetConn.close();
//			}
		}
	}
	// 删除表
		public  void deleteTable(Admin admin,TableName tablename) throws IOException {
			logger.info("开始删除表[" + tablename + "]......");
				admin.disableTable(tablename);
				admin.deleteTable(tablename);
		}
		
public  HTableDescriptor  getTargetHTableDescriptor(HbaseConnection sourceConn,TableTask tableTask)  {
	TableName tableName = TableName.valueOf( tableTask.getTableOwner()+":"+tableTask.getTableName());
	HTableDescriptor htable=null;
	Admin admin=null;
	try {
		admin = sourceConn.getHbaseConnection().getAdmin();
		 htable=	admin.getTableDescriptor(tableName);
		htable.setName(TableName.valueOf( tableTask.getTargetTableOwner()+":"+tableTask.getTargetTableName()));
	} catch (IOException e) {
		// TODO Auto-generated catch block
		e.printStackTrace();
	}
	return  htable;
}		
	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException 
	 * @throws IOException 
	 */
	public void truncateTableData(HbaseConnection targetConn, Task task,
			TableTask tableTask) throws  IOException {
		// 清除目标：1清除；2不清除
	//	if (null != task.getTruncatetgtdata() && 1 == task.getTruncatetgtdata()) {

		if ((null != tableTask.getSubcategory() && "Y".equals(tableTask.getSubcategory()) && tableTask.getRebuildTarget().equals("N"))) {
			
			Admin admin= targetConn.getHbaseConnection().getAdmin();
			TableName tableName = TableName.valueOf( tableTask.getTableOwner()+":"+tableTask.getTableName());
			boolean bExists= admin.tableExists(tableName);
			if(bExists) {
				admin.disableTable(tableName);
				admin.truncateTable(tableName, true);
				logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"清空目标表成功!");
			}
			logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"无需清空目标表!");
		}else{
			logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"无需清空目标表!");
		}

	}
	
	  public  Long rowCountByCoprocessor(HbaseConnection sourceConn,String tablename){
		  long num=0L;
	        try {
	            //提前创建connection和conf
	            Admin admin = sourceConn.getHbaseConnection().getAdmin();
	            TableName name=TableName.valueOf(tablename);
	            //先disable表，添加协处理器后再enable表
	            admin.disableTable(name);
	            HTableDescriptor descriptor = admin.getTableDescriptor(name);
	            String coprocessorClass = "org.apache.hadoop.hbase.coprocessor.AggregateImplementation";
	            if (! descriptor.hasCoprocessor(coprocessorClass)) {
	                descriptor.addCoprocessor(coprocessorClass);
	            }
	            admin.modifyTable(name, descriptor);
	            admin.enableTable(name);

	            //计时
	            StopWatch stopWatch = new StopWatch();
	            stopWatch.start();
	            Scan scan = new Scan();
	            AggregationClient aggregationClient = new AggregationClient(admin.getConfiguration());
	              num=aggregationClient.rowCount(name, new LongColumnInterpreter(), scan);
	            System.out.println("RowCount--RowCount: " + num);
	            stopWatch.stop();
	            System.out.println("统计耗时：" +stopWatch.getTotalTimeMillis());
	        } catch (Throwable e) {
	            e.printStackTrace();
	        }
			return num;
	    }

		/**
		 * 获取分页执行sql
		 * 
		 * @param tableOwner
		 * @param tableName
		 * @param columns
		 * @param splitNumber
		 * @param sourceConn
		 * @return
		 * @throws SQLException
		 */
		public  List<Long> getPagingTableSQL(
				String tableOwner, String tableName, 
				long splitNumber, long total){
			List<Long> list = new ArrayList<Long>();
			if (total <= 0) {
			 logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
					list.add(1L);
			}else if(splitNumber >= total){//分页数量>=表的总量
				list.add(1L);
				return list;
			}
			// 表需线程数
			long tableThreadNum = 0l;
			if ((total % splitNumber) == 0) {// 整除
				tableThreadNum = total / splitNumber;
			} else {// 有余+1
				tableThreadNum = (total / splitNumber) + 1;
			}
			for (long i = 1; i <= tableThreadNum; i++) {
				list.add(i);
	}

			return list;
		}
	/**
	 * 分页
	 * 
	 * @param con
	 * @param tableName
	 * @param pageSize
	 * @return
	 */
	public  List<LinkedHashMap<String, String>> getHbaseDataByPageSize(HbaseConnection con, String tableName,
			int pageSize) {
		List<LinkedHashMap<String, String>> list = new ArrayList<LinkedHashMap<String, String>>();
		Filter filter = new PageFilter(pageSize);
		FilterList filterList = new FilterList();
		filterList.addFilter(filter);
		Table table = null;
		try {
			table = con.getHbaseConnection().getTable(TableName.valueOf(tableName));
			Scan scan = new Scan();
			scan.setFilter(filterList);
			// scan..withStartRow(Bytes.toBytes(NEXTROWKEY)).setFilter(filter);
			// scan= new Scan(Bytes.toBytes(NEXTROWKEY),filter);
			ResultScanner results = table.getScanner(scan);
			for (Result result : results) {
				LinkedHashMap<String, String> rowMap = new LinkedHashMap<String, String>();
				for (Cell cell : result.rawCells()) {
					// String row = Bytes.toString(cell.getRowArray(), cell.getRowOffset(),
					// cell.getRowLength());
					String family = Bytes.toString(cell.getFamilyArray(), cell.getFamilyOffset(),
							cell.getFamilyLength());
					String colName = Bytes.toString(cell.getQualifierArray(), cell.getQualifierOffset(),
							cell.getQualifierLength());
					String value = Bytes.toString(cell.getValueArray(), cell.getValueOffset(), cell.getValueLength());
					rowMap.put(family + ":" + colName, value);
				}
				list.add(rowMap);
			}
		} catch (IOException e) {
			logger.error("获取HBAE数据异常！");
			e.printStackTrace();
		}

		return list;
	}
	public void run() {

		logger.info("任务["+this.task.getTaskName()+"]开始启动!");
		task_logger.info("任务["+this.task.getTaskName()+"]开始启动!");
		
		// 1.初始化资源
		Connection sourceConn = null;
		sourceConn = getDbConnection(this.task.getSourceId());
		
		logger.info("任务["+this.task.getTaskName()+"]获取源库链接完成!");
		task_logger.info("任务["+this.task.getTaskName()+"]获取源库链接完成!");
		Connection targetConn = null;
		targetConn = getDbConnection(this.task.getTargetId());
		logger.info("任务["+this.task.getTaskName()+"]获取目标库链接完成!");
		task_logger.info("任务["+this.task.getTaskName()+"]获取目标库链接完成!");
		TaskHis taskHis = null;
		// 2.得到脱敏或迁移表
		/*List<TableTask> list = null;
	
		if (isTaskRun) {
			logger.info("执行主任务["+this.task.getTaskName()+"]开始获取子任务们!");
			
			if(null!=this.task.getBusinessChannel() && !this.task.getBusinessChannel().trim().equals("")){
				list = this.task.getTableTasks();
				if(null==list || list.size()==0){
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			}else{
				if(startFlag){//重新执行
					list = super.getDisableTableTaskByTaskId(this.task.getId());
				}else{//执行(只执行失败的,但是第一次执行执行所有)
					list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
					if(null==list || list.size()==0){
						logger.info("全部任务已经执行成功!不再执行!");
						TaskManager.updateTaskStatus(this.task.getId(), 4);
						this.pool.destroyPool();
						TaskManager.taskMap.remove(this.task.getId());
						return;
					}
				}
			}
			
			
		} else if(isTableTaskRun){
			logger.info("执行表任务["+this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"]开始!");
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		logger.info("任务["+this.task.getTaskName()+"]获取子任务们完成,设置任务状态及开始结束时间!");*/
		
		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			
			if(null==sourceConn || null==targetConn){
				
				logger.error(this.task.getTaskName()+"源或目标连接为空!!!");
				task_logger.error(this.task.getTaskName()+"源或目标连接为空!!!");
				TaskManager.updateTaskStatus(this.task.getId(), 5);
				this.pool.destroyPool();
				TaskManager.taskMap.remove(this.task.getId());
				return;
			}
			
			
		//	TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskMessage(this.task.getId()," ", 3);
			logger.info("<"+this.task.getTaskName()+"> 开始执行");
			task_logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录

		} else if(isTableTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			
		/*	if(null!=list && list.size()>=1){
				TableTask table_temp = new TableTask();
				table_temp.setTableId(list.get(0).getTableId());
				table_temp.setStatus(3);//3执行中
				TableTaskManager.updateTableTask(table_temp);
			}*/
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
			task_logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
		}
		//String table_id = "" ;
		//int status =0;
		//脱敏
		//tableTaskList:for (TableTask table : list) {}
		runTask( (HbaseConnection) sourceConn, (HbaseConnection)targetConn,taskHis);
		
		// 4.检查线程池状态(及任务结束修改状态)
		logger.info("任务["+this.task.getTaskName()+"]检查线程池开始...");
		task_logger.info("任务["+this.task.getTaskName()+"]检查线程池开始...");
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		logger.info("任务["+this.task.getTaskName()+"]检查线程池结束!");
		task_logger.info("任务["+this.task.getTaskName()+"]检查线程池结束!");
		
		//super.updateHis(this.task,list);//结束时更新
		// 5.回收资源
		try {
			if (null != sourceConn && !sourceConn.isClosed()) {
				sourceConn.close();
				sourceConn = null;
			}
			
		} catch (SQLException e) {
			logger.error(this.task.getTaskName()+"任务完成!关闭资源异常::",e);
			task_logger.error(this.task.getTaskName()+"任务完成!关闭资源异常::",e);
			e.printStackTrace();
		}
		finally{
			this.pool.destroyPool();
		}
	}
	private void runTask( HbaseConnection sourceConn,HbaseConnection targetConn,TaskHis taskHis) {

		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();

		TableTask tableTask = null;
		if (isTaskRun) {
			// 执行，首先执行有IP 地址的表任务
			List<TableTask> failtableTasks = null;
			// 重新执行
			if (startFlag) {
				// ip 制默认值
				tableTaskMapper.updateBathIPByTaskId(this.task.getId(), TEMPIPSTATE);
				logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
				task_logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
			} else {
				// 执行
				
			//	if(this.task.getRunMode().trim().equals("N")){//单机
			//		failtableTasks = tableTaskMapper.getFailTableTaskByTaskId(this.task.getId(),null, null);	
			//	}else{
					failtableTasks = tableTaskMapper.getFailTableTaskByTaskId(this.task.getId(), localIP, null);
			//	}
				
				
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
				boolean label = runTableTask(tableTask, taskHis, sourceConn,targetConn);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.tableTask.getAttribute7()) || this.tableTask.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.tableTask.getTableId(), localIP);
			}

			runTableTask(this.tableTask, taskHis, sourceConn,targetConn);
		}

	}	
	
private boolean runTableTask(TableTask table,TaskHis taskHis,HbaseConnection sourceConn,HbaseConnection targetConn) {
	
	String isPreCount= ParamUtil.getParamValue("ISPRECOUNT");//是否在预处理时获取表count
	
	boolean label = false;
	int status = table.getStatus();
	super.insertBranchHis(taskHis, table);//插入表任务
	String table_id = table.getTableId();
	//d.更新表任务状态，开始时间,清空结束时间
	TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
	TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
	
	TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
	
	TableTaskManager.updatNullTableTaskExecuteCount(table_id);//清空复核数量
	TableTaskManager.updateTableTargetCountByTableId(table_id, 0L);//将目标数据量设置为0
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>更新表状态结束,检查创建目标表开始..");
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>更新表状态结束,检查创建目标表开始..");
	// a.创建目标表(根据设置参数创建)
	HTableDescriptor hTableDescriptor= getTargetHTableDescriptor(sourceConn, table);
	boolean createTable = this.createTargetTableByPara(targetConn, table,hTableDescriptor);
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>检查创建目标表["+table.getTargetTableOwner()+"."+table.getTargetTableName()+"]结束,结果:"+createTable);
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>检查创建目标表["+table.getTargetTableOwner()+"."+table.getTargetTableName()+"]结束,结果:"+createTable);
	if(createTable!=true){
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table_id);
		table_temp.setStartDate(new Date());
		table_temp.setEndDate(new Date());
		table_temp.setRetmessage("创建目标表异常!");
		table_temp.setStatus(5);//失败
		TableTaskManager.updateTableTask(table_temp);
		logger.error(table.getTableOwner()+"."+table.getTableName()+"创建目标表异常!");
		task_logger.error(table.getTableOwner()+"."+table.getTableName()+"创建目标表异常!");
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "创建目标表异常");
		//label = true;
		return label;
	}
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>检查清除目标表["+table.getTargetTableOwner()+"."+table.getTargetTableName()+"]开始..");
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>检查清除目标表["+table.getTargetTableOwner()+"."+table.getTargetTableName()+"]开始..");

	// b.清空表数据(根据设置参数清空)
	try{
		this.truncateTableData(targetConn, this.task, table);
	}catch(Exception e){
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table_id);
		table_temp.setStartDate(new Date());
		table_temp.setEndDate(new Date());
		table_temp.setRetmessage(StringUtils.getRetMessage("清除目标表异常:"+e.getMessage(), 100));
		table_temp.setStatus(5);//失败
		TableTaskManager.updateTableTask(table_temp);
		logger.error("清除目标表异常:",e);
		task_logger.error("清除目标表异常:",e);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "清除目标表异常"+e.getMessage());
		label = true;
		return label;
	}
	TableTask table_temp = new TableTask();
	table_temp.setTableId(table_id);
	table_temp.setStatus(8);//8等待
	TableTaskManager.updateTableTask(table_temp);
	
	// c.选择具体业务方法
	String maskWay = table.getMaskWay();
	
	String isSysCount = table.getIsSysCount();
	
	// 获取表名
	String tableName = "\"" + table.getTableOwner() + "\".\"" + table.getTableName() + "\"";
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+tableName+"]开始!");
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+tableName+"]开始!");
	
	boolean isTableNull = false;
	try{
		// isTableNull = isNull(sourceConn,tableName);	
	}catch(Exception e){
		logger.error(table.getTableOwner()+"."+table.getTableName()+"判断源表是否为空异常::",e);
		task_logger.error(table.getTableOwner()+"."+table.getTableName()+"判断源表是否为空异常::",e);
		
		TableTask table_failure = new TableTask();
		table_failure.setTableId(table_id);
		table_failure.setStartDate(new Date());
		table_failure.setEndDate(new Date());
		table_failure.setLastUpdatedBy(users.getUserId());
		table_failure.setLastUpdateDate(new Date());
		table_failure.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
		table_failure.setStatus(5);// 5失败
		TableTaskManager.updateTableTask(table_failure);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "判断源表是否为空异常"+e.getMessage());
		return label;
	}
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+tableName+"]结束!结果[false为空!]:"+isTableNull);
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+tableName+"]结束!结果[false为空!]:"+isTableNull);
	//if中为空表
//	if(!isTableNull){   //true 为空    非true为有值
//		super.updateTableTaskStatusStartDateEndDate(table_id,"retCode=9064;retMessage="+tableName+"数据量为空",4);
//		//修改源数据量
//		super.updateSourceCount(table_id);
//		return label;
//	}
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取执行条件开始..");
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取执行条件开始..");
	// e.执行主体
	List<Long> dataPageList= null;
	
	//子集抽取，获取条件
	String condition = " WHERE 1 = 1 ";
	
	String in_condition = null; // 例子:id IN ($CONDITIONS)
	
	if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
//	if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition()) && (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
		
		if(table.getExecuteCondition().trim().indexOf("RUN_IN_HDM")>=0){
			in_condition = table.getExecuteCondition().split("RUN_IN_HDM")[1];
		}else{
			condition += "AND " + table.getExecuteCondition();
		}
		
		
	}
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取执行条件结束..条件为:"+condition);
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取执行条件结束..条件为:"+condition);
	//String cols ="";
	//List<String> tempClientList =  null;//银华基金白名单字段
	//String columnName = null;//银华基金白名单列名
//	List<String> sqlList = null;//银华基金白名单IN条件
	try {
		long sourceCount =0L;
		try{
			sourceCount=rowCountByCoprocessor( sourceConn,table.getTableOwner()+":"+table.getTableName());
		//sourceCount = OracleHelper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);	 
		logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]原表数量为>>>>"+sourceCount);
		task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]原表数量为>>>>"+sourceCount);
		
		}catch(Exception e){
			logger.error(table.getTableOwner()+"."+table.getTableName()+"获取源表数据量异常::",e);
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+"获取源表数据量异常::",e);
			TableTask table_failure = new TableTask();
			table_failure.setTableId(table_id);
			table_failure.setStartDate(new Date());
			table_failure.setEndDate(new Date());
			table_failure.setLastUpdatedBy(users.getUserId());
			table_failure.setLastUpdateDate(new Date());
			table_failure.setRetmessage(StringUtils.getRetMessage("获取源表数据量异常::"+e.getMessage(), 300));
			table_failure.setStatus(5);// 5失败
			TableTaskManager.updateTableTask(table_failure);
			Helper.insertTableErrorInf(task, table,"", "", "", 0, "获取源表数据量异常"+e.getMessage());
			return label;
			
		}
		
		TableTask table_temp1 = new TableTask();
		table_temp1.setTableId(table_id);
		table_temp1.setRetmessage(" ");
		table_temp1.setSourceCount(sourceCount);
		table_temp1.setTargetCount(0L);
		TableTaskManager.updateTableTask(table_temp1);
		
		logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
		task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
		Long startTime = System.currentTimeMillis();
		
//		if(null != in_condition){
//			//in...
//			if(null != ParamUtil.getParamValue("NUM_COUNT_PER_MARK")
//					&& !"NULL".equalsIgnoreCase(ParamUtil.getParamValue("NUM_COUNT_PER_MARK"))){
//			split_sql_list =  OracleHelper.getPagingTableSQLByInConditionAndPer(table.getTableOwner(), table.getTableName(), cols, 
//					sqlList);
//			}else{
//				split_sql_list =  OracleHelper.getPagingTableSQLByInCondition(table.getTableOwner(), table.getTableName(), cols, 
//						sqlList);
//			}
//			}else
			{
				
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
					//正常脱敏分页

			//	 dataPageList=getHbaseDataByPageSize(sourceConn , table.getTableOwner()+":"+ table.getTableName(),10) ;
				
					dataPageList=	  getPagingTableSQL(
							  table.getTableOwner(), table.getTableName(), 
							  table.getSplitNumber(), sourceCount);
				} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) {
					 // 分区
				} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) {
					 // 分块
				} else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { 
					// shell工具
				}
			}
		
			Long endTime = System.currentTimeMillis();
			logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
			task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
			
	} catch (Exception e) {
		logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"获取线程分割sql失败：",e);
		task_logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"获取线程分割sql失败：",e);
		e.printStackTrace();
		TableTask table_failure = new TableTask();
		table_failure.setTableId(table.getTableId());
		table_failure.setEndDate(new Date());
		table_failure.setLastUpdatedBy(users.getUserId());
		table_failure.setLastUpdateDate(new Date());
		table_failure.setRetmessage(StringUtils.getRetMessage("获取线程分割sql失败："+e.getMessage(),100));
		table_failure.setStatus(5);// 5失败
		TableTaskManager.updateTableTask(table_failure);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "获取线程分割sql异常:"+e.getMessage());
		return label;
	}
	
	// 删除分页线程记录
	super.deleteTablePagingByTableId(table.getTableId());
	//判断行数是否为零，如果为零则跳过执行
	//if(table.getSourceCount()<=0){//行数
	logger.info(">>脱敏分页SQL为空>::"+(null==dataPageList || dataPageList.size()<=0));
	task_logger.info(">>脱敏分页SQL为空>::"+(null==dataPageList || dataPageList.size()<=0));
	if(null==dataPageList || dataPageList.size()<=0){//行数
		TableTask tableTask_end = new TableTask();
		tableTask_end.setTableId(table.getTableId());
		tableTask_end.setStatus(4);// 4=成功
		tableTask_end.setStartDate(new Date());
		tableTask_end.setEndDate(new Date());
		TableTaskManager.updateTableTask(tableTask_end);
		return label;
	}
	//分页sql插入分页表
	
	logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表开始...");
	task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表开始...");
	
	TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	try{
		for(int i=0;i<dataPageList.size();i++){
			if(this.pool.IS_POOL_STOP){
				label = true;
				return label;
			}
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(UUIDUtil.getUUID());
			tablePaging.setSeq(i+1);
			tablePaging.setTableId(table.getTableId());
			tablePaging.setTaskId(task.getId());
			tablePaging.setPagingType(2);//2=脱敏sql
			tablePaging.setQuerysql(dataPageList.get(i).toString());
			tablePaging.setCreatedBy(this.users.getUserId());
			tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
			tablePaging.setCreationDate(new Date());
			tablePaging.setLastUpdateDate(new Date());
			tpm.insert(tablePaging);
		}
		
		logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表结束...");
		task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表结束...");
	}catch(Exception e){
		logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表异常::",e);
		task_logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表异常::",e);
		e.printStackTrace();
		TableTask table_failure = new TableTask();
		table_failure.setTableId(table.getTableId()); 
		table_failure.setEndDate(new Date());
		table_failure.setLastUpdatedBy(users.getUserId());
		table_failure.setLastUpdateDate(new Date());
		table_failure.setRetmessage("分页sql入库异常："+StringUtils.getRetMessage(e.getMessage(), 300));
		table_failure.setStatus(5);// 5失败
		TableTaskManager.updateTableTask(table_failure);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "分页sql入库异常:"+e.getMessage());
		return label;
	}
	//正常脱敏
  this.run_table_task(table);

	return label;


}
	

		/**
	 * 执行表任务
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask) {
		logger.info("任务["+this.task.getTaskName()+"]"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"执行表任务..");
		task_logger.info("任务["+this.task.getTaskName()+"]"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"执行表任务..");
		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		    //查询数据库字符集
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
			String databasecharacter=sourceTargetDef.getFileCharset();
			
		addTask:for (int i = 0; i < list.size(); i++) {
					//TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
						TablePaging tablePaging =(TablePaging)list.get(i);
						
						HbaseToHbaseThread thread = new HbaseToHbaseThread(i,pool,task,
								tableTask, tablePaging.getQuerysql(),
								tablePaging.getId(), isTaskRun,this.realPath,databasecharacter);
						
						while(true){
							if(this.pool.IS_POOL_STOP){
								logger.info("任务终止，添加线程终止...");
								task_logger.info("任务终止，添加线程终止...");
								break addTask;
							}
							try {
								Thread.sleep(10000);
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
							if(this.pool.taskQueue.size()<=this.pool.getMAX_POOL_SIZE()){
								this.pool.addExecuteTask(thread);
								logger.info("HBASE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
								task_logger.info("HBASE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
								break;
							}

							
						}
						

				}

	}
	

	
	}