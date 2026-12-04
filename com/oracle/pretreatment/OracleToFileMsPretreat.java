package com.oracle.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.DbPretreatThread;
import com.core.pretreatment.DbToFilePretreat;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.MsTableColumnsTaskMapper;
import com.zhhr.dao.MsTableTaskMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ApplyCol;
import com.zhhr.entity.ApplyTable;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
/**
 * oracle 库到文件预处理
 * 
 * @author zhangxiaoshan
 *
 */
public class OracleToFileMsPretreat extends DbToFilePretreat{
	
	Logger logger = Logger.getLogger(OracleToFileMsPretreat.class);
	Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;
	Users users = null;//操作用户
	Helper helper = new Helper();
	boolean flag = false;//是否表任务
	
	public OracleToFileMsPretreat(){
		
	}
	
	/**
	 * 第一版使用的构造函数
	 * @param task
	 * @param pool
	 * @param sourceDef
	 * @param users
	 */
	public OracleToFileMsPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.task = task; 
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.users = users;
		this.targetDef = targetDef;
	}
	/**
	 * 表任务构造
	 * @param task
	 * @param pool
	 * @param sourceDef
	 * @param users
	 */
//	public OracleToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,TableTask tableTask){
//		this.task = task; 
//		this.pool = pool;
//		this.sourceDef = sourceDef;
//		this.users = users;
//		this.targetDef = targetDef;
//		this.tableTask = tableTask;
//		this.flag = true;
//	}
	
	/**
	 * 与oracle建立连接
	 * 返回Connection 类型实例
	 */
	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		if(null == sourceTargetId || "".equals(sourceTargetId)){
			logger.info("源Id不存在");
			return null;
		}else{
			OracleBroker oracleBroker =  new OracleBroker(); 
			conn = oracleBroker.getOracleConnById(sourceTargetId);
			return conn;
		}
	}

	/**
	 * 获得一个线程解决的记录数
	 */
	public int getThreadRowNum() {
		logger.info("获得线程写入文件记录数");
		return 100000;
	}
	
	/**
	 * 清除之前的预处理
	 * 根据task 的id 删除掉二元库中
	 * hd_table_task和hd_table_columns_task
	 * @param taskId
	 * @return
	 */
	public boolean delHistoryPre(String taskId){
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
		return true;
		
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
	
	/**
	 * 得到表拥有者的关系
	 * @param taskId
	 * @return
	 */
	public List<TaskTabownerRelation> getOwnerList(String taskId) {
		TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
		List<TaskTabownerRelation> list = ttrm.getTaskTabownerRelationByTaskId(taskId);
		return list;
	}
	
	public void run(){
		logger.info("预处理准备");
		String taskId = null;
		String taskName = null;
		String sourceTargetId = null;
		if(null!=this.task&&null!=this.sourceDef){
			taskId = this.task.getId();
			taskName = this.task.getTaskName();
			sourceTargetId = this.sourceDef.getSourceTargetId();
			if(null!= taskId&&!"".equals(taskId)&&null!= sourceTargetId&&!"".equals(sourceTargetId)){
				logger.info("预处理开始");
				List<String> list = null;//所有表用户
				List<SourceTargetDef> targetDefList = null;//所有相同名称的目标用户
				SourceTargetDef std = null;
				
				BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
				SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
				TemplateRelationMapper templateRelationMapper = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");
				Map<String,String> trMaps = new HashMap<String,String>();
				Map<String,String> trMapss = new HashMap<String,String>();
				Map<String,String> trMap = null;
				try{
					delHistoryPre(taskId);
					updateStatus(taskId);
					//任务的开始时间结束时间置空
					TaskManager.updateNullTaskEndDate(this.task.getId());
					TaskManager.updateNullTaskStartDate(this.task.getId());
					
					TaskManager.updateTaskStartDate(this.task.getId(), new Date());
					PreTaskHis.insertPreHis(this.task);//插入操作历史记录
					
					
					
					list = baseInfoMapper.getApplyTableOwnerByNo(taskName);//所有表用户
					targetDefList = sourceTargetDefMapper.selectTargetByName(taskName);//目标用户
					std = targetDefList.get(0);//目标用户
					
					//获取模板、算法和敏感信息关系表---敏感信息ID和NAME
					List<Map<String,String>> trList = templateRelationMapper.getElementsByTemplateIdA(this.task.getTemplateId());
					
					for(Iterator it= trList.iterator();it.hasNext();){
						trMap =(Map)it.next();
						trMaps.put(trMap.get("elementName"), trMap.get("elementId"));
						trMapss.put(trMap.get("elementName"), trMap.get("securityRuleId"));
					}
				}catch(Exception e){
					logger.error(e);
				}
				
				//获取所有表
//				ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
				
				int i=0;
				for(Iterator it = list.iterator();it.hasNext();){
					Statement st_table = null;
					ResultSet rs_table = null;
					String ttr = (String) it.next();
					try{
//						List<?> tableNameList = baseInfoMapper.getApplyTableNameByNoAndSource(this.task.getTaskName(),ttr.getSourceTabowner());// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
						//excle导入的用户下所有表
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
						
						String sourceDataBase = sourceDef.getDataBase();
						String sourceTabowner = ttr;
						String targetTabowner = std.getFilePath();
						logger.debug("sourceTabowner="+sourceTabowner);
						logger.debug("targetTabowner="+targetTabowner);
						
						//获取分析表SQL
						String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
						sql = sql.replace("$OWNER", sourceTabowner);
						
						String tableSql = StringUtils.getSqlByList(tableListStr, 900,"table_name");
						// 是否抓全表
						if("N".equalsIgnoreCase(this.task.getAllTab())){
							sql += " AND (table_name  "+tableSql +")";
						}
						
						logger.info("获取脱敏表数据信息sql==:"+sql);
						tableSql = StringUtils.getSqlByList(tableListStr, 900,"segment_name");
						Map<String,Long> tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDataBase,tableSql);
						
						st_table = sourceConn.createStatement();
						//用户下表的相关信息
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
										long bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
										table.setTableId(UUIDUtil.getUUID());
										table.setStoreSize(bytes);// 存储大小(字节)
										table.setTableName(sourceTable);// 表名
										table.setTableOwner(tableOwner);// 表OWNER
										table.setSourceCount(num_rows);// 行数
										table.setLastAnalyzed(last_analyzed);// 分析日期
										if(executeCondition!=null&&!"".equals(executeCondition.trim())){
											table.setBussineType("ZMASK");//脱敏类型
											table.setExecuteCondition(executeCondition);//子集脱敏
										}
										table.setAttribute6(at1.getId());
										if(sameName.get(at1TableName)==null){
											sameName.put(at1TableName, at1TableName);
											//MS
											OracleToFileMssPretreatThread thread = new OracleToFileMssPretreatThread(i,this.task,sourceTabowner,targetTabowner,
													this.sourceDef,this.targetDef,table,this.users,colList,trMaps,trMapss);
											this.pool.addExecuteTask(thread);
										}else{
											OracleToFileMsPretreatThread thread = new OracleToFileMsPretreatThread(i,this.task,sourceTabowner,targetTabowner,
													this.sourceDef,this.targetDef,table,this.users,colList,trMaps,trMapss);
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
							TaskManager.updateTaskStatus(this.task.getId(),2);//2=预处理完成
							TaskManager.updateTaskEndDate(this.task.getId(), new Date());
							logger.info("<"+this.task.getTaskName()+">预处理任务完成");
							UbLogUtils.insertUbLog(users,String.format("OracleToFileMs[%s],结果 预处理任务完成",task.getTaskName()));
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
				PreTaskHis.updatePreHis(this.task);//修改历史记录
				this.pool.destroyPool();
			}else{
				logger.info("taskid 为空或者 源id 为空");
				//跳出线程不在继续执行
			}
		}else{
			logger.info("task 为空");
			//跳出线程不在继续执行
			
		}
		logger.info("预处理结束");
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
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String databaseType,String tableSql) throws SQLException {
	
			String sql_table_bytes = helper.getSqlByActivityKey(databaseType.toUpperCase(),"GET_TABLE_BYTES_BY_OWNER");
			sql_table_bytes = sql_table_bytes.replace("$OWNER", tableOwner);
			sql_table_bytes = sql_table_bytes +" AND ( segment_name  " +tableSql+")"; 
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
