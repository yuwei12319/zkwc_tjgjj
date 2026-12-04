package com.hive_xh.mask;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;


import com.core.mask.DbToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ContantsUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive_xh.bean.HiveSqlBean;
import com.hive_xh.utils.HiveXhBroker;
import com.hive_xh.utils.HiveXhHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class HiveXhToFileTask extends DbToFileTask {

	Logger logger = Logger.getLogger(HiveXhToFileTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;

	boolean startFlag = false;// 启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的,区别是否二次执行

	/**
	 * 主任务用到的构造函数
	 * 
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public HiveXhToFileTask(ThreadPool pool, Task task, Users users,
			String realPath, Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag = flag;
		this.isTaskRun = true;
	}

	/**
	 * 单表执行脱敏任务用到的构造函数
	 * 
	 * @param pool
	 * @param task
	 * @param tableTask
	 * @param users
	 * @param realPath
	 */
	public HiveXhToFileTask(ThreadPool pool, Task task, TableTask tableTask,
			Users users, String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		HiveXhBroker hb = new HiveXhBroker();
		Connection conn = null;
		try {
			conn = hb.getConnectionBySourceTargetId(sourceTargetId);
		} catch (ClassNotFoundException e) {
			e.printStackTrace();
		} catch (EncryptionException e) {
			e.printStackTrace();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return conn;
	}

	public void run() {
		//1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());

		//2.得到脱敏或迁移表
		List<TableTask> list = null;
		if (isTaskRun&&startFlag){
			list = super.getDisableTableTaskByTaskId(this.task.getId());
			}
		if(isTaskRun&&!startFlag){
			list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
			}
		if(isTableTaskRun){
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}
		if(null==list || list.size()==0){
			logger.info("全部任务已经执行成功!不再执行!");
			TaskManager.updateTaskStatus(this.task.getId(), 4);
			this.pool.destroyPool();
			TaskManager.taskMap.remove(this.task.getId());
			return;
		}

		// 2.设置状态及开始时间,结束时间
		TaskHis taskHis = null;
		TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
		if (isTaskRun) {
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
		} else if(isTableTaskRun)  {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),3); // 3=执行中
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());//清空结束时间
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
		}
		
		String table_id = "";
		tableTaskList: for (TableTask table : list) {
			super.insertBranchHis(taskHis, table);// 插入表任务
			table_id = table.getTableId();
			// d.更新表任务状态，开始时间,清空结束时间
			TableTaskManager.updateNullTableTaskStartDate(table_id);// 清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);// 清空结束时间

			// c.选择具体业务方法
			String maskWay = table.getMaskWay();

			String isSysCount = table.getIsSysCount();

			// e.执行主体
			List<HiveSqlBean> split_sql_list = null;
 
			long sourceCount = 0l;
			try {
								
				// 获取表的数据总数
				sourceCount = HiveXhHelper.getXhTableCount(isSysCount, table, sourceConn);
				//sourceCount = table.getSourceCount();
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(sourceCount);
				table_temp.setTargetCount(0L);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);

				logger.debug(table.getTableOwner() + "." + table.getTableName()+ "分页类型:" + maskWay + "获取分页开始....");
				Long startTime = System.currentTimeMillis();
			
				
				if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) {
					  split_sql_list = HiveXhHelper.getXhHiveSqlBeanByPartitionPaging(table,sourceCount,sourceConn);	    	
				} else if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { 
					  split_sql_list = HiveXhHelper.getXhHiveSqlBeanByPaging(table, sourceCount, sourceConn);
				}
			   	
				Long endTime = System.currentTimeMillis();
				logger.debug(table.getTableOwner() + "." + table.getTableName()+ "分页类型:" + maskWay + "获取分页结束!用时:"+ (endTime - startTime) / 1000 + "秒");

			} catch (SQLException e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("获取线程分割sql失败：" + e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				//Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取线程分割sql失败:" + e.getMessage());
				continue;
			} catch (Exception e) {
				//Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取线程分割sql失败:" + e.getMessage());
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

			// 删除分页线程记录
			super.deleteTablePagingByTableId(table.getTableId());
			// 判断行数是否为零，如果为零则跳过执行
			// if(table.getSourceCount()<=0){//行数
			logger.info(">>脱敏>>::"+ (null == split_sql_list || split_sql_list.size() <= 0));
			if (null == split_sql_list || split_sql_list.size() <= 0) {// 行数
				SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
				SourceTargetDef t = source.selectByPrimaryKey(this.task.getTargetId());
				writeHeaderFileRw(t,table);
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(table.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}

			// 分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			for (int i = 0; i < split_sql_list.size(); i++) {
				if (this.pool.IS_POOL_STOP) {
					break tableTaskList;
				}
				TablePaging tablePaging = new TablePaging();
				tablePaging.setId(UUIDUtil.getUUID());
				tablePaging.setSeq(i + 1);
				tablePaging.setTableId(table.getTableId());
				tablePaging.setTaskId(task.getId());
				tablePaging.setPagingType(2);// 2=脱敏sql
				if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)){
					
					HiveSqlBean bean =split_sql_list.get(i);
					tablePaging.setQuerysql(bean.getSql());
					// 分区字段
					tablePaging.setAttribute2(bean.getMaskPartition());
				}else{
					HiveSqlBean bean =split_sql_list.get(i);
					tablePaging.setQuerysql(bean.getSql());
				}
				tablePaging.setCreatedBy(this.users.getUserId());
				tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				tablePaging.setCreationDate(new Date());
				tablePaging.setLastUpdateDate(new Date());
				tpm.insert(tablePaging);
			}

			this.run_table_task(table);
		}

		// 4.检查线程池状态(及任务结束修改状态)
		super.checkTaskState(this.pool, isTaskRun, this.task, isTableTaskRun,
				this.tableTask);
		
		//更新脱敏到文件的数量
		//super.updateTableTaskTargetCount(amountOfWritedToFile);
				
		super.updateHis(this.task,list);//结束时更新
		// 5.回收资源
		try {
			if (null != sourceConn && !sourceConn.isClosed()) {
				sourceConn.close();
				sourceConn = null;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} 
			this.pool.destroyPool();
	}

	/**
	 * 执行表任务
	 * 
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask) {

		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 2);
		// 查询数据库字符集
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef t = source.selectByPrimaryKey(this.task.getTargetId());
		String fileSeparator = FileUtils.getFileSeparator(t.getFileSeparator());
		String fileCharset = t.getFileCharset();

		// 是否创建头文件
		String header = t.getFileHeader();
		// 2 根据任务的Attribute7获得是否生成建表语句的文件
		String isGenSql = this.task.getAttribute7();
	
		//是否生成sql文件
		if(isGenSql != null && "Y".equals(isGenSql)){
			String sql = tableTask.getCreateTableSql();
			String sqlabsolutePath =tableTask.getTargetTableOwner()+this.task.getTaskNo() + File.separator+tableTask.getTableOwner()+File.separator+tableTask.getTableName()+
					File.separator+tableTask.getTableName()+".sql";
			FileUtils.saveFile(sqlabsolutePath, sql);
		}
		// 无头文件有列名
		boolean whetherCreateColumnName = false;
		if ("N".equalsIgnoreCase(header)) {
			whetherCreateColumnName = true;
		} else {
			this.writeHeaderFileRw(t, tableTask);
		}

		addTask: for (int i = 0; i < list.size(); i++) {
			File file = null;
			TablePaging tablePaging = (TablePaging) list.get(i);
			try {
				file = this.createPathAndFile(tableTask,tablePaging.getAttribute2(), i);
			} catch (Exception e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(tableTask.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("创建目标文件异常 ：" + e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				//Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "创建目标文件异常:" + e.getMessage());
				
				return;
			}
			

			HiveXhToFileThread thread = new HiveXhToFileThread(i, pool, task,
					tableTask, task.getSourceId(), tableTask.getTableOwner(),
					tableTask.getTableName(), task.getTargetId(),
					tableTask.getTargetTableOwner(),
					tableTask.getTargetTableName(), tablePaging.getQuerysql(),
					tablePaging.getId(), isTaskRun, this.realPath, fileCharset,
					file, fileSeparator, whetherCreateColumnName);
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
				if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.pool.addExecuteTask(thread);
					logger.info("HIVE:" + tableTask.getTableOwner() + "."
							+ tableTask.getTableName() + "库到文件线程" + i
							+ "加入线程池..");
					break;
				}

			}
		}
	}

	public File createPathAndFile(TableTask tableTask, String parititons,int orderNumber)
			throws Exception {
			
		String maskFilePath = tableTask.getTargetTableOwner()
				+ this.task.getTaskNo() + File.separator
				+ tableTask.getTableOwner() + File.separator
				+ tableTask.getTableName()+(parititons==null?"":(File.separator+parititons));
		logger.info("文件存储路径----》"+maskFilePath);
		String maskFileName = tableTask.getTargetTableName();// 文件名称
		String targetId = tableTask.getTargetId();
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();

		File dirFile = new File(maskFilePath);
		File file = null;
		if (null != suffix) {
			if (maskFileName.contains(".")) {
				maskFileName = maskFileName.substring(0,
						maskFileName.lastIndexOf("."));
				file = new File(maskFilePath + File.separator + maskFileName
						+ "-_-" + orderNumber + suffix);
			} else {
				file = new File(maskFilePath + File.separator + maskFileName
						+ "-_-" + orderNumber + suffix);
			}

		} else {
			file = new File(maskFilePath + File.separator + maskFileName
					+ "-_-" + orderNumber);
		}
		boolean isDirExists = dirFile.exists();
		if (isDirExists) {
			dirFile.delete();
		}
		if (!dirFile.isDirectory()) {
			dirFile.mkdirs();
		}
		boolean isExists = file.exists();
		if (isExists) {// 文件存在,删除
			file.delete();
		}
		file.createNewFile();// 创建文件
		return file;
	}
	
	public void writeHeaderFileRw(SourceTargetDef targetDef, TableTask tableTask) {
		//查询所有列名
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<String> cols = tableColumnsTaskDm.getColsListByTableId(tableTask.getTableId());
		String fileName="";
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef t = source.selectByPrimaryKey(tableTask.getTargetId());
		if("Y".equalsIgnoreCase(targetDef.getFileHeader())){//有头文件
			if(tableTask.getTargetTableName().contains(".")){
				String name = tableTask.getTargetTableName().substring(0,tableTask.getTargetTableName().lastIndexOf("."));
				fileName=tableTask.getTargetTableOwner()+ this.task.getTaskNo() + File.separator+tableTask.getTableOwner()+File.separator+name+
				File.separator+tableTask.getTargetTableName()+".header";
			}else{
				fileName=tableTask.getTargetTableOwner()+this.task.getTaskNo() + File.separator+tableTask.getTableOwner()+File.separator+tableTask.getTargetTableName()+
				File.separator+tableTask.getTargetTableName()+".header";
			}
				
			
		}else if("N".equalsIgnoreCase(targetDef.getFileHeader())){//无头文件有列名
			if(tableTask.getTargetTableName().contains(".")){
				String name = tableTask.getTargetTableName().substring(0,tableTask.getTargetTableName().lastIndexOf("."));
				fileName=tableTask.getTargetTableOwner()+ this.task.getTaskNo() + File.separator+tableTask.getTableOwner()+File.separator+name+
				File.separator+tableTask.getTargetTableName();
			}else{
				fileName=tableTask.getTargetTableOwner()+ this.task.getTaskNo() + File.separator+tableTask.getTableOwner()+File.separator+tableTask.getTargetTableName()+
				File.separator+tableTask.getTargetTableName()+t.getFileSuffix();
			}
			
		}else{//无头文件无列名
			return;
		}
		File dirFile = null;
		if(tableTask.getTargetTableName().contains(".")){
			dirFile = new File(tableTask.getTargetTableOwner()+ this.task.getTaskNo() + File.separator+tableTask.getTableOwner()+File.separator+ tableTask.getTargetTableName().substring(0,tableTask.getTargetTableName().lastIndexOf(".")));

		}else{
			dirFile = new File(tableTask.getTargetTableOwner()+ this.task.getTaskNo() + File.separator+tableTask.getTableOwner()+File.separator+ tableTask.getTargetTableName());
		}
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		File file = new File(fileName);
		if(file.exists()){
			file.delete();
			try {
				file.createNewFile();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}else{
			try {
				file.createNewFile();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(fileName);
			osw = new OutputStreamWriter(fos,targetDef.getFileCharset());
			bw = new BufferedWriter(osw);
			String header="";
			String fileSeparator = FileUtils.getFileSeparator(targetDef.getFileSeparator());
			for(int i =0;i<cols.size();i++){
				header +=cols.get(i)+fileSeparator;
			}
			header = header.substring(0,header.lastIndexOf(fileSeparator));
			bw.write(header);
			bw.newLine();
			bw.flush();
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(null!=fos){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				fos = null;
			}
			if(null!=osw){
				try {
					osw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				osw = null;
			}
			if(null!=bw){
				try {
					bw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				bw = null;
			}
		}
	}

}