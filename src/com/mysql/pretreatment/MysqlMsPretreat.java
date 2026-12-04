package com.mysql.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.informix.pretreatment.InformixPretreatThread;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.MsTableColumnsTaskMapper;
import com.zhhr.dao.MsTableTaskMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ApplyCol;
import com.zhhr.entity.ApplyTable;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

/**
 * mysql 预处理线程根据配置脱敏任务的数据库用户数启动
 * 线程，每个用户一个线程
 * 1.删除历史预处理的结果 ，
 *    删除tableTask 系统表的数据
 *    删除columnTask  系统表的数据
 *    
 * 2.更显页面显示的开始结束时间，状态
 * 3.启动线程    ,加入线程池
 * 4.检测线程是否执行结束，销毁线程池，更显状态
 * @author zhangxiaoshan
 *
 */
public class MysqlMsPretreat implements Runnable{
	
	Logger logger = Logger.getLogger(MysqlMsPretreat.class);
	ThreadPool pool;
	Task task;
	SourceTargetDef sourceDef;
	SourceTargetDef targetDef;
	Users users;
	String sourceDataBaseType;
	Helper helper = new Helper();
	boolean flag = false;//是否表任务
	/**
	 * 无参构造函数
	 */
	public MysqlMsPretreat(){
		
	}
	/**
	 * 第一版用的构造函数
	 * @param pool
	 * @param task
	 * @param sourceDef
	 * @param targetDef
	 * @param users
	 */
	public MysqlMsPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.flag = false;
	}
	
	/**
	 * 与mysql建立连接
	 * 返回Connection
	 * @param sourceTargetId
	 * @return conn
	 */
	public Connection getDbConnection(String sourceTargetId){
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeMysqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	/**
	 * 删除历史预处理的结果
	 * isSuccess
	 * @param taskId
	 * @return type boolean
	 */
	public boolean  deleteHistoryRecords(String  taskId){
		boolean isSuccess = false;
		if(null==taskId||taskId.isEmpty()){
			return isSuccess;
		}
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		MsTableTaskMapper mttm = (MsTableTaskMapper)SpringUtil.getBean("msTableTaskMapper");
		MsTableColumnsTaskMapper mtctm = (MsTableColumnsTaskMapper)SpringUtil.getBean("msTableColumnsTaskMapper");
		List<TableTask>  list = ttm.getTableTaskByTaskId(taskId);
		for(Iterator<TableTask> it= list.iterator();it.hasNext();){
			TableTask table = (TableTask) it.next();
			tctm.deleteByTableId(table.getTableId());
		    ttm.deleteByPrimaryKey(table.getTableId());
		}
		List<MsTableTask> mlist = mttm.getMsTableTaskByTaskId(taskId);
		for(Iterator<MsTableTask> mit= mlist.iterator();mit.hasNext();){
			MsTableTask mtable = (MsTableTask) mit.next();
			mtctm.deleteByTableId(mtable.getTableId());
		    mttm.deleteByPrimaryKey(mtable.getTableId());
		}
		isSuccess = true;
		return isSuccess;
	}
	/**
	 * 获得任务配置的源和目标的组合
	 * @param taskId
	 * @return
	 */
	public List<TaskTabownerRelation> getTaskSourceAndTargetRelation(String  taskId){
		if(null==taskId||taskId.isEmpty()){
			return null;
		}
		TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
		List<TaskTabownerRelation> list = ttrm.getTaskTabownerRelationByTaskId(taskId);
		return list;
	}
	
	/**
	 * 更改任务状态为预处理中
	 * 开始时间和结束时间设置为空
	 * @return
	 */
	public boolean updateStatus(String taskId){
		TaskManager.updateTaskStatus(taskId,1); 
		TaskManager.updateNullTaskEndDate(taskId);
		TaskManager.updateNullTaskStartDate(taskId);
		return true;
	}
	
	
	public void run() {
		
		logger.info("预处理开始");
		String taskId = null;
		String taskName = null;
		String sourceTargetId = null;
		if(null!=this.task&&null!=this.sourceDef){
			taskId= this.task.getId();
			taskName = this.task.getTaskName();
			sourceTargetId = this.sourceDef.getSourceTargetId();
			if(null!= taskId&&!"".equals(taskId)&&null!= sourceTargetId&&!"".equals(sourceTargetId)){
				deleteHistoryRecords(taskId);
				updateStatus(taskId);
				PreTaskHis.insertPreHis(this.task);//插入操作历史记录
				
				//任务的开始时间结束时间置空
				TaskManager.updateNullTaskEndDate(this.task.getId());
				TaskManager.updateNullTaskStartDate(this.task.getId());
				
				TaskManager.updateTaskStartDate(this.task.getId(), new Date());
				
				BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
				SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
				TemplateRelationMapper templateRelationMapper = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");
				
				List<String> list = baseInfoMapper.getApplyTableOwnerByNo(taskName);//所有表用户
				List<SourceTargetDef> targetDefList = sourceTargetDefMapper.selectTargetByName(taskName);//目标用户
				SourceTargetDef std = targetDefList.get(0);//目标用户
				
				//获取模板、算法和敏感信息关系表---敏感信息ID和NAME
				List<Map<String,String>> trList = templateRelationMapper.getElementsByTemplateIdA(this.task.getTemplateId());
				Map<String,String> trMaps = new HashMap<String,String>();
				Map<String,String> trMapss = new HashMap<String,String>();
				Map<String,String> trMap = null;
				for(Iterator it= trList.iterator();it.hasNext();){
					trMap =(Map)it.next();
					trMaps.put(trMap.get("elementName"), trMap.get("elementId"));
					trMapss.put(trMap.get("elementName"), trMap.get("securityRuleId"));
				}
//				List<TaskTabownerRelation> list = getTaskSourceAndTargetRelation(taskId);
				//获取所有表
//				ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
//				ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
				//记录预处理表线程执行的状态
				Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
				
				
				int i=0;
				for(Iterator it = list.iterator();it.hasNext();){
					Statement st_table = null;
					ResultSet rs_table = null;
//					TaskTabownerRelation ttr = (TaskTabownerRelation) it.next();
					String ttr = (String) it.next();
					try{
						//excle导入的用户下所有表
						
						//System.out.println(">>>>>>>>>>>this.task.getTaskName()==:"+this.task.getTaskName());
						//System.out.println(">>>>>>>>>>>ttr==:"+ttr);
						
						List<ApplyTable> tableList = baseInfoMapper.getApplyTableByNoAndSource(this.task.getTaskName(),ttr);
						//excle导入的用户下某个表的所有字段
						List<ApplyCol> colList = null;
						//获取所有用户下脱敏的表名
						List<String> tableListStr = new ArrayList<String>();
						if(tableList!=null&&!"".equals(tableList)){
							for(Iterator itt = tableList.iterator();itt.hasNext();){
								ApplyTable at = (ApplyTable)itt.next();
								tableListStr.add(at.getTableName());
							}
						}
						Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
						String tableSql = StringUtils.getSqlByList(tableListStr, 900,"t.tabname");
						
						String sourceDataBase = sourceDef.getDataBase();
						String sourceTabowner = ttr;
//						String tableOwner = ttr;
						String targetTabowner = std.getFilePath();
						
						logger.info("sourceTabowner="+sourceTabowner);
						logger.info("targetTabowner="+targetTabowner);
						
						//获取分析表SQL
						String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
						sql = sql.replace("$OWNER", sourceTabowner);
					    sql = sql.replace("$DATABASE", this.sourceDef.getDatabaseName());
					    // 是否抓全表
					    if("N".equals(this.task.getAllTab())){
				    		sql = sql +" AND (TABLE_NAME " +tableSql+")"; 
				    	}
						
						logger.info("获取脱敏表数据信息sql==:"+sql);
						
						st_table = sourceConn.createStatement();
						rs_table = st_table.executeQuery(sql);
						//同表名信息
						Map<String,String> sameName = new HashMap<String,String>();
						while (rs_table.next()) {
							//导入的用户下的表
							if(tableList!=null&&!"".equals(tableList)&&tableList.size()>0){
								for(Iterator itt = tableList.iterator();itt.hasNext();){
									ApplyTable at1 = (ApplyTable)itt.next();
									colList = baseInfoMapper.getImportApplyColAllSort(this.task.getTaskName(),at1.getId());
									String at1TableName = at1.getTableName();
									//表名相同
									if(at1TableName.equals(rs_table.getString("TABLE_NAME"))){
										i++;
										TableTask table = new TableTask();
										String tableOwner = rs_table.getString("OWNER");
										String sourceTable = rs_table.getString("TABLE_NAME");
										String executeCondition = getDropWhere(at1.getDownloadRange());
										Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
										long num_rows = rs_table.getLong("NUM_ROWS");
										Map<String,Long> tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDef.getDataBase(),tableSql);
										long bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
										table.setTableId(UUIDUtil.getUUID());
										table.setStoreSize(bytes);// 存储大小(字节)
										table.setTableName(sourceTable);// 表名
										table.setTableOwner(tableOwner);// 表OWNER
										table.setSourceCount(num_rows);// 行数
										table.setLastAnalyzed(last_analyzed);// 分析日期
										table.setTableNo((i) + "");
										if(executeCondition!=null&&!"".equals(executeCondition.trim())){
											table.setBussineType("ZMASK");//脱敏类型
											table.setExecuteCondition(executeCondition);//子集脱敏
										}
										table.setAttribute6(at1.getId());
										if(sameName.get(at1TableName)==null){
											sameName.put(at1TableName, at1TableName);
											MysqlMssPretreatThread thread = new MysqlMssPretreatThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,
													this.targetDef,table,this.users,registerThreadStatusMap,sourceDataBase,colList,trMaps,trMapss,false);
											this.pool.addExecuteTask(thread);
										}else{
											MysqlMsPretreatThread thread = new MysqlMsPretreatThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,
													this.targetDef,table,this.users,registerThreadStatusMap,sourceDataBase,colList,trMaps,trMapss,false);
											this.pool.addExecuteTask(thread);
										}
									}
								
								}
							}
						}
					}catch(Exception e){
						e.printStackTrace();
					}finally{
						if (null != rs_table) {
							try {
								rs_table.close();
								rs_table = null;
							} catch (SQLException e) {
								e.printStackTrace();
							}
						}
					}
								
				}
				//4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
				while(true){
					logger.debug("<"+this.task.getTaskName()+"> 检查预处理任务状态 ");
					if(this.pool.taskQueue.isEmpty()|| this.pool.IS_POOL_STOP){
						this.pool.pausableThreadPool.shutdown();
						if(this.pool.pausableThreadPool.isTerminated()){
							if(registerThreadStatusMap.containsValue("failed")){
								TaskManager.updateTaskStatus(this.task.getId(),10);//10=预处理完成有失败
							}else{
								TaskManager.updateTaskStatus(this.task.getId(),2);//2=预处理完成
							}
							logger.info("<"+this.task.getTaskName()+">预处理任务完成");
							UbLogUtils.insertUbLog(users,String.format("MysqlMs[%s],结果 预处理任务完成",task.getTaskName()));
							PreTaskManager.pretreatMap.remove(this.task.getId());
							break;
						}
					}
					try {
						Thread.sleep(2000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
				this.pool.destroyPool();
			}else{
				logger.info("taskid 为空或者 源id 为空");
				//跳出线程不在继续执行
			}
		}else{
			logger.info("task 为空");
			//跳出线程不在继续执行
			
		}
		TaskManager.updateTaskEndDate(this.task.getId(), new Date());
		PreTaskHis.updatePreHis(this.task);//修改历史记录
		logger.info("预处理结束");
	
	}
	
	/**
	 * 通过表字节大小获取默认脱敏方式
	 * 
	 * @param m
	 * @return
	 */
	public String getDefaultMaskWayRW(long bytes) {
		long megabyte = bytes / 1024 / 1024;
		String mask_value = "";
		
		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE"); //MYSQL_SMALL_SIZE
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");//MYSQL_MID_SIZE
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");//MYSQL_LARGE_SIZE
		
		String mysql_path = ParamUtil.getParamValue("MYSQL_PATH");
		
		if (megabyte < Long.parseLong(SMALL_SIZE)*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else if (megabyte >= Long.parseLong(BIG_SIZE.split(",")[0].replace("[",""))*1024 && megabyte < Long.parseLong(BIG_SIZE.split(",")[1].replace(")", ""))*1024) {
			//mask_value = "1"; // 大表  [1,10)  export_load
			if(FileUtils.isDirectory(mysql_path)){
				mask_value = "11";
			}else{
				mask_value = "1";
			}
		} else if (megabyte >= Long.parseLong(HUGE_SIZE)*1024) {
			//mask_value = "3";// 超级大表  >=10  export_load
			if(FileUtils.isDirectory(mysql_path)){
				mask_value = "11";
			}else{
				mask_value = "1";
			}
		} 
		return mask_value;
	}

	/**
	 * 根据 逻辑用户和表名称 查询mysql系统表
	 * 判断表是否为分区表
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public boolean isPartition(Connection sourceConn, String sourceOwner,String sourceTable){
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String isPartitionSql = helper.getSqlByActivityKey(this.sourceDataBaseType, "CHK_PARTITION_TABLE");
			//String isPartitionSql =" select count(*) num from INFORMATION_SCHEMA.PARTITIONS where TABLE_SCHEMA='$OWNER' and TABLE_NAME ='$TABLENAME' ";

			isPartitionSql = isPartitionSql.replace("$OWNER", sourceOwner).replace("$TABLENAME", sourceTable);
			// 结果集中大于1 则 说明该表为分区表
			ResultSet rs = st.executeQuery(isPartitionSql);
			if(null!=rs&&rs.next()){
				int partitionAmount = rs.getInt(1);
				if(partitionAmount>1){
					flag = true;
				}
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return flag;
	}
	
	/**
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String sourceDataBase,String tableSql) throws SQLException {
		String sql_table_bytes = helper.getSqlByActivityKey(sourceDataBase,"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", tableOwner);
	    sql_table_bytes = sql_table_bytes +" AND ( TABLE_NAME " +tableSql+")";  
		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
		return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
	}
	/**
	 * 去掉where字符
	 * @param saMapStr
	 * @return
	 */
	public String getDropWhere(String saMapStr){
		saMapStr = " "+saMapStr+" ";
		String wordReg = " (?i)where ";//用(?i)来忽略大小写  
		StringBuffer sb = new StringBuffer();  
		Matcher matcher = Pattern.compile(wordReg).matcher(saMapStr);  
		while(matcher.find()){  
			 matcher.appendReplacement(sb, " ");//保证原文的大小写没有发生变化  
			 matcher.appendTail(sb);  
			 saMapStr = sb.toString();  
		}
		return saMapStr;
	}
}
