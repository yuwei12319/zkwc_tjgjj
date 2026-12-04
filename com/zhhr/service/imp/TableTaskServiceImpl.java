package com.zhhr.service.imp;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;

import org.apache.commons.beanutils.BeanComparator;
import org.apache.commons.collections.comparators.ComparatorChain;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import com.core.mask.bean.TableTaskMsg;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.zhhr.dao.MsTableTaskMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableStatusMapper;
import com.zhhr.dao.TableTaskErrorInfoMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableStatus;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.service.TableTaskService;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TableTaskBean;
import com.zhhr.vo.TableTaskErrorinfoBean;

@Service("tableTaskService")
public class TableTaskServiceImpl implements TableTaskService {
	@Resource
	private TableTaskMapper tableTaskMapper;
	@Resource
	private MsTableTaskMapper msTableTaskMapper;
	@Resource
	private TableStatusMapper tableStatusMapper;
	@Resource
	private ScanResultsMapper scanResultsMapper;
	@Resource
	private  TableTaskErrorInfoMapper tableTaskErrorInfoMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	@Resource
	private TaskMapper taskMapper;
	@Resource
	private TableColumnsTaskMapper  columnsTaskMapper;
	private Logger logger = Logger.getLogger(TableTaskServiceImpl.class);
	/**
	 * ID查询
	 * @param taskId
	 * @return
	 */
	public List<TableTask> getTableTaskByTaskId(String taskId){
		return tableTaskMapper.getTableTaskByTaskId(taskId);
	};
	
	/**
	 * 通过条件查询
	 * @param tableTask
	 * @return
	 */
	public List<TableTask> getTabTaskPageByContition(TableTaskBean tableTask){
		Date date = tableTask.getEndDate();
		if(null!=date){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endString = formatter.format(date);
			Date endDate = null;
			try {
				endDate = formatter.parse(endString.split(" ")[0]+" 23:59:59");
			} catch (ParseException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			tableTask.setEndDate(endDate);
		}
		if(tableTask.getTableName()!=null){
			tableTask.setTableName(tableTask.getTableName().trim());
		}
		
		return tableTaskMapper.getTabTaskPageByContition(tableTask);
	}
	/**
	 * 通过条件查询
	 * @param tableTask
	 * @return
	 */
	public List<TableTask> getTabTaskPageByContition(TableTaskBean tableTask,String onSortColumn,String onOrderColumn){
		Date date = tableTask.getEndDate();
		if(null!=date){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endString = formatter.format(date);
			Date endDate = null;
			try {
				endDate = formatter.parse(endString.split(" ")[0]+" 23:59:59");
			} catch (ParseException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			tableTask.setEndDate(endDate);
		}
		if(tableTask.getTableName()!=null){
			tableTask.setTableName(tableTask.getTableName().trim());
		}
		
		return tableTaskMapper.getTabTaskPageByContitionSort(tableTask,onSortColumn,onOrderColumn);
	}
	/**
	 * 通过条件查询
	 * @param tableTask
	 * @return
	 */
	public List<TableTask> getTabTaskPageByContitionMs(TableTaskBean tableTask,String onSortColumn,String onOrderColumn){
		List<TableTask> tableTaskList = new ArrayList();
		List<MsTableTask> tableTaskMsList = new ArrayList();
		Date date = tableTask.getEndDate();
		if(null!=date){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endString = formatter.format(date);
			Date endDate = null;
			try {
				endDate = formatter.parse(endString.split(" ")[0]+" 23:59:59");
			} catch (ParseException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			tableTask.setEndDate(endDate);
		}
		if(tableTask.getTableName()!=null){
			tableTask.setTableName(tableTask.getTableName().trim());
		}
		tableTaskMsList = msTableTaskMapper.getTabTaskPageByContitionSort(tableTask, onSortColumn, onOrderColumn);
		tableTaskList = tableTaskMapper.getTabTaskPageByContitionSort(tableTask,onSortColumn,onOrderColumn);
		MsTableTask mtt = null;
		for(Iterator ti = tableTaskMsList.iterator();ti.hasNext();){
			mtt = (MsTableTask)ti.next();
			TableTask tt = new TableTask();
			tt.setAttribute1(mtt.getAttribute1());
			tt.setAttribute2(mtt.getAttribute2());
			tt.setAttribute3(mtt.getAttribute3());
			tt.setAttribute4(mtt.getAttribute4());
			tt.setAttribute5(mtt.getAttribute5());
			tt.setAttribute6(mtt.getAttribute6());
			tt.setAttribute7(mtt.getAttribute7());
			tt.setAttribute8(mtt.getAttribute8());
			tt.setAttribute9(mtt.getAttribute9());
			tt.setAttribute10(mtt.getAttribute10());
			tt.setBussineType(mtt.getBussineType());
			tt.setCategory(mtt.getCategory());
			tt.setChunkCount(mtt.getChunkCount());
			tt.setCreatedBy(mtt.getCreatedBy());
			tt.setCreateTableSql(mtt.getCreateTableSql());
			tt.setCreateTargetTab(mtt.getCreateTargetTab());
			tt.setCreationDate(mtt.getCreationDate());
			tt.setDescription(mtt.getDescription());
			tt.setDisableStatus(mtt.getDisableStatus());
			tt.setDropTmp(mtt.getDropTmp());
			tt.setEndDate(mtt.getEndDate());
			tt.setExceptioninf(mtt.getExceptioninf());
			tt.setExecuteCondition(mtt.getExecuteCondition());
			tt.setExecuteCount(mtt.getExecuteCount());
			tt.setIdentityInsertKey(mtt.getIdentityInsertKey());
			tt.setIsResume(mtt.getIsResume());
			tt.setIsSysCount(mtt.getIsSysCount());
			tt.setLastAnalyzed(mtt.getLastAnalyzed());
			tt.setLastUpdateDate(mtt.getLastUpdateDate());
			tt.setLastUpdatedBy(mtt.getLastUpdatedBy());
			tt.setMainSubKey(mtt.getMainSubKey());
			tt.setMaskWay(mtt.getMaskWay());
			tt.setPartition(mtt.getPartition());
			tt.setPartitionTable(mtt.getPartitionTable());
			tt.setRebuildTarget(mtt.getRebuildTarget());
			tt.setRetmessage(mtt.getRetmessage());
			tt.setSeqLevel(mtt.getSeqLevel());
			tt.setSkipDirtyData(mtt.getSkipDirtyData());
			tt.setSkipTmptab(mtt.getSkipTmptab());
			tt.setSourceCount(mtt.getSourceCount());
			tt.setSourceId(mtt.getSourceId());
			tt.setSplitNumber(mtt.getSplitNumber());
			tt.setStartDate(mtt.getStartDate());
			tt.setStatus(mtt.getStatus());
			tt.setStoreSize(mtt.getStoreSize());
			tt.setSubcategory(mtt.getSubcategory());
			tt.setSubmitNumber(mtt.getSubmitNumber());
			tt.setSynTag(mtt.getSynTag());
			tt.setTableHisId(mtt.getTableHisId());
			tt.setTableId(mtt.getTableId());
			tt.setTableName(mtt.getTableName());
			tt.setTableNo(mtt.getTableNo());
			tt.setTableOwner(mtt.getTableOwner());
			tt.setTablespace(mtt.getTablespace());
			tt.setTargetCount(mtt.getTargetCount());
			tt.setTargetId(mtt.getTargetId());
			tt.setTargetTableName(mtt.getTargetTableName());
			tt.setTargetTableOwner(mtt.getTargetTableOwner());
			tt.setTaskId(mtt.getTaskId());
			tt.setTgtTmpTableSpace(mtt.getTgtTmpTableSpace());
			tt.setThreadCount(mtt.getThreadCount());
			tt.setTimeDiffent(mtt.getTimeDiffent());
			tt.setUniqueKey(mtt.getUniqueKey());
			tableTaskList.add(tt);
		}
		return sortByWhat(tableTaskList);
	}
	
	public List<TableTask> sortByWhat(List<TableTask> list){  
		try{                 
			ComparatorChain moInfoComparator = new ComparatorChain();    
			  
			moInfoComparator.addComparator(new BeanComparator("tableOwner"));
			moInfoComparator.addComparator(new BeanComparator("tableName"));
			Collections.sort(list, moInfoComparator);  
		} catch (Exception e) { 
			e.printStackTrace();
			logger.error(e);
		}         
		return list;
	}  

	@Override
	public TableTask selectByPrimaryKey(String tableId) {
		return tableTaskMapper.selectByPrimaryKey(tableId);
	}
	
	public TableTask selectMsByPrimaryKey(String tableId) {
		TableTask tt = tableTaskMapper.selectByPrimaryKey(tableId);
		if(tt==null){
			MsTableTask mtt = msTableTaskMapper.selectByPrimaryKey(tableId);
			tt = new TableTask();
			tt.setAttribute1(mtt.getAttribute1());
			tt.setAttribute2(mtt.getAttribute2());
			tt.setAttribute3(mtt.getAttribute3());
			tt.setAttribute4(mtt.getAttribute4());
			tt.setAttribute5(mtt.getAttribute5());
			tt.setAttribute6(mtt.getAttribute6());
			tt.setAttribute7(mtt.getAttribute7());
			tt.setAttribute8(mtt.getAttribute8());
			tt.setAttribute9(mtt.getAttribute9());
			tt.setAttribute10(mtt.getAttribute10());
			tt.setBussineType(mtt.getBussineType());
			tt.setCategory(mtt.getCategory());
			tt.setChunkCount(mtt.getChunkCount());
			tt.setCreatedBy(mtt.getCreatedBy());
			tt.setCreateTableSql(mtt.getCreateTableSql());
			tt.setCreateTargetTab(mtt.getCreateTargetTab());
			tt.setCreationDate(mtt.getCreationDate());
			tt.setDescription(mtt.getDescription());
			tt.setDisableStatus(mtt.getDisableStatus());
			tt.setDropTmp(mtt.getDropTmp());
			tt.setEndDate(mtt.getEndDate());
			tt.setExceptioninf(mtt.getExceptioninf());
			tt.setExecuteCondition(mtt.getExecuteCondition());
			tt.setExecuteCount(mtt.getExecuteCount());
			tt.setIdentityInsertKey(mtt.getIdentityInsertKey());
			tt.setIsResume(mtt.getIsResume());
			tt.setIsSysCount(mtt.getIsSysCount());
			tt.setLastAnalyzed(mtt.getLastAnalyzed());
			tt.setLastUpdateDate(mtt.getLastUpdateDate());
			tt.setLastUpdatedBy(mtt.getLastUpdatedBy());
			tt.setMainSubKey(mtt.getMainSubKey());
			tt.setMaskWay(mtt.getMaskWay());
			tt.setPartition(mtt.getPartition());
			tt.setPartitionTable(mtt.getPartitionTable());
			tt.setRebuildTarget(mtt.getRebuildTarget());
			tt.setRetmessage(mtt.getRetmessage());
			tt.setSeqLevel(mtt.getSeqLevel());
			tt.setSkipDirtyData(mtt.getSkipDirtyData());
			tt.setSkipTmptab(mtt.getSkipTmptab());
			tt.setSourceCount(mtt.getSourceCount());
			tt.setSourceId(mtt.getSourceId());
			tt.setSplitNumber(mtt.getSplitNumber());
			tt.setStartDate(mtt.getStartDate());
			tt.setStatus(mtt.getStatus());
			tt.setStoreSize(mtt.getStoreSize());
			tt.setSubcategory(mtt.getSubcategory());
			tt.setSubmitNumber(mtt.getSubmitNumber());
			tt.setSynTag(mtt.getSynTag());
			tt.setTableHisId(mtt.getTableHisId());
			tt.setTableId(mtt.getTableId());
			tt.setTableName(mtt.getTableName());
			tt.setTableNo(mtt.getTableNo());
			tt.setTableOwner(mtt.getTableOwner());
			tt.setTablespace(mtt.getTablespace());
			tt.setTargetCount(mtt.getTargetCount());
			tt.setTargetId(mtt.getTargetId());
			tt.setTargetTableName(mtt.getTargetTableName());
			tt.setTargetTableOwner(mtt.getTargetTableOwner());
			tt.setTaskId(mtt.getTaskId());
			tt.setTgtTmpTableSpace(mtt.getTgtTmpTableSpace());
			tt.setThreadCount(mtt.getThreadCount());
			tt.setTimeDiffent(mtt.getTimeDiffent());
			tt.setUniqueKey(mtt.getUniqueKey());
		}
		return tt;
	}
	
	/**
	 * 修改表任务
	 * @param tableId
	 * @return
	 */
	public int modTableTask(String tableId,String seqLevel,String maskWay,String splitNumber,String submitNumber,
			String rebuildTarget,String disableStatus,int threadCount,int tableTaskStatus,String delTable){
		return tableTaskMapper.modTableTask(tableId,seqLevel,maskWay,splitNumber,submitNumber,
				rebuildTarget,disableStatus,threadCount,tableTaskStatus,delTable);
	};
	/**
	 * 状态置返
	 * @param taskId
	 * @return
	 */
	public int statusReset(String taskId){
		return tableTaskMapper.statusReset(taskId);
	};
	/**
	 * 设置状态
	 * @param taskId
	 * @param disableStatus
	 * @return
	 */
	public int setStatus(String taskId,String disableStatus){
		return tableTaskMapper.setStatus(taskId,disableStatus);
	}

	/* 
	 * 启用禁用外键
	 */
	@Override
	public boolean setForeignkey(String taskId, String taskType,
			String dataBase, String status,String userId,String rebuildTarget,Map<String,String> msgMap) {
		Statement stat = null;
		ResultSet rst = null;
		Statement state = null;
		Map<String,List<String>> sourceMap = new HashMap<String,List<String>>();
		Map<String,List<String>> targetMap = new HashMap<String,List<String>>();
		List<String> sourceTabList = null;
		List<String> targetTabList = null;
		String sourceTabOwner = "";
		String targetTabOwner = "";
		String sourceTabName = "";
		String targetTabName = "";
		String sourceId = "";
		String targetId = "";
		Connection conn = null;
		int index = 0;
		try {
			ConnectionBroker connectionBroker =new ConnectionBroker();
			List<TableTask> list = tableTaskMapper.getTableTaskByTaskId(taskId);
			try {
				//根据taskId查询表外键状态
				List<TableStatus> list3 = tableStatusMapper.selectByTaskId(taskId);
				if(list3 != null && list3.size()>0){
					//清空任务下设置的表外键状态
					tableStatusMapper.deleteByTaskId(taskId);
				}
			} catch (Exception e) {
				logger.info("[TableTaskServiceImpl.java] setForeignkey() 清空当前任务下tableStatus表数据异常"+e.getMessage());
				return false;
			}
			for (TableTask tableTask : list) {
				if(index==0){
					sourceId = tableTask.getSourceId();
					targetId = tableTask.getTargetId();
				}
				int disableStatus = tableTask.getDisableStatus();
				sourceTabOwner = tableTask.getTableOwner();
				targetTabOwner = tableTask.getTargetTableOwner();
				sourceTabName = tableTask.getTableName();
				targetTabName = tableTask.getTargetTableName();
				if(sourceMap.containsKey(sourceTabOwner) && disableStatus==0){
					if(!sourceTabList.contains(sourceTabName)){
						sourceTabList.add(sourceTabName);
						sourceMap.put(sourceTabOwner, sourceTabList);
					}
				}else if(disableStatus==0){
					sourceTabList = new ArrayList<String>();
					sourceTabList.add(sourceTabName);
					sourceMap.put(sourceTabOwner, sourceTabList);
				}
				if(targetMap.containsKey(targetTabOwner)){
					if(!targetTabList.contains(targetTabName)){
						targetTabList.add(targetTabName);
						targetMap.put(targetTabOwner, targetTabList);
					}
				}else{
					targetTabList = new ArrayList<String>();
					targetTabList.add(targetTabName);
					targetMap.put(targetTabOwner, targetTabList);
				}
				index++;
			}
			
			
			if(taskType.equals("DB_TO_DB") && rebuildTarget.equals("N")){
				try {
					conn = connectionBroker.makeConnection(targetId, "");
					stat = conn.createStatement();
					state= conn.createStatement();
					List<TableStatus> list2 = null;
					try {
						list2 = statusHandler(targetMap,stat,state,rst,userId,taskId,targetId,dataBase,taskType,status);
					} catch (Exception e) {
						logger.info("[TableTaskServiceImpl.java] statusHandler() 处理表启用禁用外键异常!"+e.getMessage());
						msgMap.put("error", e.getMessage());
						return false;
					}
					try {
						if(list2 == null || list2.size()<=0){
							msgMap.put("error","未在目标库中找到带外键的表!");
							return false;
						}
						//批量插入数据
						tableStatusMapper.insertAll(list2);
					} catch (Exception e) {
						logger.info("[TableTaskServiceImpl.java] setForeignkey() 向TableStatus表批量插入启用禁用表数据异常!"+e.getMessage());
						msgMap.put("error","插入记录表外键信息异常!");
						return false;
					}
					return true;
				} catch (Exception e) {
					logger.info("[TableTaskServiceImpl.java] setForeignkey() DB_TO_DB 启用禁用外键异常!"+e.getMessage());
				}
				
			}else if(taskType.equals("LOCALDB")){
				try {
					conn = connectionBroker.makeConnection(sourceId, "");
					stat = conn.createStatement();
					state = conn.createStatement();
					List<TableStatus> list2 = null;
					try {
						list2 = statusHandler(sourceMap,stat,state,rst,userId,taskId,sourceId,dataBase,taskType,status);
					} catch (Exception e) {
						logger.info("[TableTaskServiceImpl.java] statusHandler() 处理表启用禁用外键异常!"+e.getMessage());
						msgMap.put("error", e.getMessage());
						return false;
					}
					try {
						if(list2 == null || list2.size()<=0){
							msgMap.put("error","未在源库中找到带外键的表!");
							return false;
						}
						//批量插入数据
						tableStatusMapper.insertAll(list2);
					} catch (Exception e) {
						logger.info("[TableTaskServiceImpl.java] setForeignkey() 向TableStatus表批量插入启用禁用表数据异常!"+e.getMessage());
						msgMap.put("error","插入记录表外键信息异常!");
						return false;
					}
					return true;
				} catch (Exception e) {
					logger.info("[TableTaskServiceImpl.java] setForeignkey() LOCALDB 启用禁用外键异常!"+e.getMessage());
				}
			}else if(taskType.equals("FILE_TO_DB") && rebuildTarget.equals("N")){
				try {
					conn = connectionBroker.makeConnection(targetId, "");
					stat = conn.createStatement();
					state= conn.createStatement();
					dataBase = sourceTargetDefMapper.selectByPrimaryKey(targetId).getDataBase();
					List<TableStatus> list2 = null;
					try {
						list2 = statusHandler(targetMap,stat,state,rst,userId,taskId,targetId,dataBase,taskType,status);
					} catch (Exception e) {
						logger.info("[TableTaskServiceImpl.java] statusHandler() 处理表启用禁用外键异常!"+e.getMessage());
						msgMap.put("error", e.getMessage());
						return false;
					}
					try {
						if(list2 == null || list2.size()<=0){
							msgMap.put("error","未在目标库中找到带外键的表!");
							return false;
						}
						//批量插入数据
						tableStatusMapper.insertAll(list2);
					} catch (Exception e) {
						logger.info("[TableTaskServiceImpl.java] setForeignkey() 向TableStatus表批量插入启用禁用表数据异常!"+e.getMessage());
						msgMap.put("error","插入记录表外键信息异常!");
						return false;
					}
					return true;
				} catch (Exception e) {
					logger.info("[TableTaskServiceImpl.java] setForeignkey() FILE_TO_DB 启用禁用外键异常!"+e.getMessage());
				}
			}else if(taskType.equals("DB_TO_DB") && rebuildTarget.equals("Y")){
				msgMap.put("error", "未在目标库中找到带外键的表!");
				return false;
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			try {
				 if(conn != null)
					conn.close();
				 if(stat != null)
					stat.close();
				 if(rst != null)
					rst.close();
				 if(state != null)
					state.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
		return false;
	};
	
	/**
	 * 处理外键启用禁用公用方法
	 */
	public List<TableStatus> statusHandler(Map<String,List<String>> map,Statement stat,Statement state,ResultSet rst,
			String userId,String taskId,String sourceTargetId,String dataBase,String taskType,String status) throws Exception{
			
			String sql = "";
			List<TableStatus> list1 = new ArrayList<TableStatus>();
			Set<String> keySet = map.keySet();
			for (String key : keySet) {
				List<String> list = map.get(key);
				List<String> tabList = new ArrayList<String>();
				if(dataBase.equals("ORACLE")){
					sql = "select distinct table_name from dba_constraints  where constraint_type='R' and owner = '"+key+"'";
				}else if(dataBase.equals("DB2")){
					sql = "select distinct tbname from SYSIBM.SYSTABCONST where tbcreator='"+key+"' and  CONSTRAINTYP= 'F'";
				}else if(dataBase.equals("SQLSERVER")){
					sql ="SELECT distinct table_name FROM (SELECT object_name(f.parent_object_id) " +
					"AS table_name FROM sys.foreign_keys f INNER JOIN sys.foreign_key_columns k " +
					"on f.object_id = k.constraint_object_id and " +
					"f.referenced_object_id = k.referenced_object_id) t";
				}
				
				try{
					logger.info("通过用户"+key+"获取外建表SQL=["+sql+"]");
					rst = stat.executeQuery(sql);
				}catch(SQLException e){
					throw new Exception("通过用户"+key+"获取外建表异常SQL=["+sql+"]"+e.getMessage());
				}
				
				String tableName = "";
				while(rst != null && rst.next()){
					if(dataBase.equals("ORACLE")||dataBase.equals("SQLSERVER")){
						tableName = rst.getString("TABLE_NAME");
					}else if(dataBase.equals("DB2")){
						tableName = rst.getString("TBNAME");
					}
					tabList.add(tableName);
				}
				// 创建集合
				//Collection realA = new ArrayList<String>(tabList);
				//Collection realB = new ArrayList<String>(list);
				// 求交集
				//realA.retainAll(realB);
				if(tabList != null && tabList.size()>0){
					for (Object obj : tabList) {
						String tabName = (String) obj;
						if(dataBase.equals("ORACLE")){
							sql = "select CONSTRAINT_NAME from dba_constraints where owner='"+key+"' and table_name='"+tabName+"' and constraint_type='R'";
						}else if(dataBase.equals("DB2")){
							sql = "select name from SYSIBM.SYSTABCONST where tbname='"+tabName+"' and tbcreator='"+key+"' and  CONSTRAINTYP= 'F'";
						}else if(dataBase.equals("SQLSERVER")){
							sql = "select a.name from sysobjects a ,sysobjects b,sysusers c where a.xtype ='f' and " +
									"a.parent_obj = b.id and a.uid=c.uid and b.name='"+tabName+"' and c.name='"+key+"'";
						}
						
						try{
							logger.info("通过表名"+tabName+"获取外建表SQL=["+sql+"]");
							rst = stat.executeQuery(sql);
						}catch(SQLException e){
							throw new Exception("通过表名"+tabName+"获取外建表异常SQL=["+sql+"]"+e.getMessage());
						}
						
						//rst = stat.executeQuery(sql);
						String constraintName = "";
						while(rst != null && rst.next()){
							TableStatus tableStatus = new TableStatus();
							tableStatus.setId(UUIDUtil.getUUID());
							tableStatus.setCreatedBy(userId);
							tableStatus.setCreationDate(new Date());
							tableStatus.setTaskid(taskId);
							tableStatus.setSourceTargetId(sourceTargetId);
							tableStatus.setDataBase(dataBase);
							tableStatus.setTaskType(taskType);
							tableStatus.setTablename(tabName);
							if(dataBase.equals("ORACLE")){
								constraintName = rst.getString("CONSTRAINT_NAME");
								sql = "alter session set current_schema = "+key;
								state.execute(sql);
								if(status.equals("Y")){
									tableStatus.setStatus("ENABLED");
									sql = "alter table \""+key+"\".\""+tabName+"\" enable constraint \""+constraintName+"\"";
									state.execute(sql);
								}else if(status.equals("N")){
									tableStatus.setStatus("DISABLED");
									sql = "alter table \""+key+"\".\""+tabName+"\" disable constraint \""+constraintName+"\"";
									state.execute(sql);
								}
							}else if(dataBase.equals("DB2")){
								constraintName = rst.getString("NAME");
								sql = "set current schema = "+key;
								try{
									state.execute(sql);
								}catch(SQLException e){
									throw new Exception("启禁用外键SQL=["+sql+"]"+e.getMessage());
								}
								
								if(status.equals("Y")){
									tableStatus.setStatus("ENABLED");
									sql = "ALTER TABLE \""+key+"\".\""+tabName+"\" ALTER FOREIGN KEY \""+constraintName+"\" ENFORCED";
									try{
										state.execute(sql);
									}catch(SQLException e){
										throw new Exception("启禁用外键Status=ENABLED|SQL=["+sql+"]"+e.getMessage());
									}
								}else if(status.equals("N")){
									tableStatus.setStatus("DISABLED");
									sql = "ALTER TABLE \""+key+"\".\""+tabName+"\" ALTER FOREIGN KEY \""+constraintName+"\" NOT ENFORCED";
									try{
										state.execute(sql);
									}catch(SQLException e){
										throw new Exception("启禁用外键Status=DISABLED|SQL=["+sql+"]"+e.getMessage());
									}
								}
							}else if(dataBase.equals("SQLSERVER")){
								constraintName = rst.getString("NAME");
								//sql = "set current schema = "+key;
								state.execute(sql);
								if(status.equals("Y")){
									tableStatus.setStatus("ENABLED");
									//ALTER TABLE readers CHECK CONSTRAINT book_id;
									sql = "ALTER TABLE "+key+"."+tabName+" CHECK CONSTRAINT "+constraintName;
								
									try{
										logger.info("启用外键SQL=["+sql+"]");
										state.execute(sql);
									}catch(SQLException e){
										throw new Exception("启禁用外键SQL=["+sql+"]"+e.getMessage());
									}
									
								}else if(status.equals("N")){
									tableStatus.setStatus("DISABLED");
									//ALTER TABLE readers NOCHECK CONSTRAINT book_id;
									sql = "ALTER TABLE "+key+"."+tabName+" NOCHECK CONSTRAINT "+constraintName;
									logger.info("禁用外键SQL=["+sql+"]");
									state.execute(sql);
								}
							}
							list1.add(tableStatus);	
						}
					}
				}
			}
			return list1;
	}
	
	/** 
	 * 查询表
	 */
	@Override
	public List<Map<String,String>> getTables(String tableOwner, String scanTaskId,String sourceId,String dataBase) {
		
		Connection conn = null;
		Statement stat = null;
		ResultSet rst = null;
		Map<String,String> tableMap = new HashMap<String,String>();
		List<Map<String,String>> tabList = new ArrayList<Map<String,String>>();
		try {
			try {
				ConnectionBroker connectionBroker =new ConnectionBroker();
				conn = connectionBroker.makeConnection(sourceId, "");
			} catch (Exception e) {
				logger.info("数据库连接异常!");
				e.printStackTrace();
			}
			
			if(dataBase.equals("DB2")){
				stat = conn.createStatement();
				int count = 0;
				String sql = "";
				List<Map<String,String>> list = scanResultsMapper.selectMaskTable(tableOwner,scanTaskId);
				if(list != null && list.size()>0){
					for (Map<String, String> map : list) {
						if(count >= 5){
							break;
						}
						boolean flag = false;
						String tableName = map.get("tableName");
						//BD2查询主键
						sql = "select A.TABNAME, B.COLNAME  from syscat.tabconst A ,SYSCAT.KEYCOLUSE B "+
						      "WHERE A.CONSTNAME = B.CONSTNAME AND  A.TYPE='P' AND A.TABNAME= '"+tableName+"'";
						rst = stat.executeQuery(sql);
						while(rst.next()){
							String primaryKey = rst.getString("COLNAME");
							if(flag){
								tableMap.remove(tableName);
								count--;
								break;
							}else{
								tableMap.put(tableName, primaryKey);
								flag = true;
								count++;
							}
						}
					}
				}
				tabList.add(tableMap);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			try {
				if(conn != null)
					conn.close();
				if(stat != null)
					stat.close();
				if(rst != null)
					rst.close();
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		return tabList;
	}
	
	@Override
	public List<Map<String, List<LinkedHashMap<String, String>>>> getCompareData(String taskId,
			String tableOwner, String tableName, String sourceId) {
		
		Connection conn = null;
		Statement stat = null;
		ResultSet rst = null;
		List<Map<String, List<LinkedHashMap<String, String>>>> list = new ArrayList<Map<String, List<LinkedHashMap<String, String>>>>();
		Map<String, List<LinkedHashMap<String, String>>> map = new HashMap<String, List<LinkedHashMap<String, String>>>();
		List<LinkedHashMap<String, String>>  beforeList = null;
		List<LinkedHashMap<String, String>>  afterList = null;
		String sql = "";
		try {
			try {
				ConnectionBroker connectionBroker =new ConnectionBroker();
				conn = connectionBroker.makeConnection(sourceId, "");
			} catch (Exception e) {
				logger.info("数据库连接异常!");
				e.printStackTrace();
			}
			stat = conn.createStatement();
			
			//查询主键
			sql = "select A.TABNAME, B.COLNAME  from syscat.tabconst A ,SYSCAT.KEYCOLUSE B "+
				   "WHERE A.CONSTNAME = B.CONSTNAME AND  A.TYPE='P' AND A.TABNAME= '"+tableName+"'";
			rst = stat.executeQuery(sql);
			String primaryKey = "";
			while(rst.next()){
				primaryKey = rst.getString("COLNAME");
			}
			sql = "SELECT "+primaryKey+" FROM \""+tableOwner+"\".\""+tableName+"_"+taskId+"\" ORDER BY "+primaryKey;
			rst = stat.executeQuery(sql);
			StringBuffer sbuf = new StringBuffer();
			while(rst.next()){
				String tmp = rst.getString(primaryKey);
				sbuf.append(tmp+",");
			}
			String temp = sbuf.toString().substring(0, sbuf.toString().lastIndexOf(","));
			sql = "SELECT * FROM \""+tableOwner+"\".\""+tableName+"\"  WHERE "+primaryKey+" IN ("+temp+") ORDER BY "+primaryKey+" FETCH FIRST 100 ROWS ONLY";
			afterList = DBUtils.queryListMap(sql, conn); //脱敏后的数据
			sql = "SELECT * FROM \""+tableOwner+"\".\""+tableName+"_"+taskId+"\" ORDER BY "+primaryKey;
			beforeList = DBUtils.queryListMap(sql, conn); //脱敏前的数据
			map.put("before", beforeList);
			map.put("after", afterList);
			list.add(map);
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			try {
				if(conn != null)
					conn.close();
				if(stat != null)
					stat.close();
				if(rst != null)
					rst.close();
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		return list;
	}

	@Override
	public int updateByTableid(String tableid) {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public int updateByPrimaryKeySelective(TableTask record) {
		
		return tableTaskMapper.updateByPrimaryKeySelective(record);
	}

	@Override
	public int updateMaskWayByTaskId(String beforemaskWay,String taskId,String aftermaskWay) {
		return tableTaskMapper.updateMaskWayByTaskId(beforemaskWay,taskId,aftermaskWay);
	}

	@Override
	public int updateStatusTaskId(String beforeStatus,String taskId,String afterStatus) {
		return tableTaskMapper.updateStatusTaskId(beforeStatus,taskId,afterStatus);
	}

	@Override
	public List<TableTaskErrorinfoBean> getTabTaskErrorInfByTableId(
			String tableId,
				String sort,
				String order) {
		
		return tableTaskErrorInfoMapper.getTabTaskErrorInfByTableId(tableId,sort,order);
	}

	@Override
	public List<TableTaskErrorinfoBean> getTabTaskErrorInfByTaskId(
			String taskId,String sort,String order) {
		List<String>tableIdList=LoginSecurityValiUtil.getTableId(taskId);
		return  tableTaskErrorInfoMapper.getTabTaskErrorInfByTaskId(tableIdList, sort, order);
	}

	@Override
	public int modTableTaskBack(
			String tableId,
				String seqLevel,
				String maskWay,
				String splitNumber,
				String submitNumber,
				String rebuildTarget,
				String disableStatus,
				int threadCount,
				int tableTaskStatus,
				String dropTmp,
				String isSysCount,
				String skipDirtyData,
				String subcategory) {
		return tableTaskMapper.modTableTaskBack(tableId,seqLevel,maskWay,splitNumber,submitNumber,
				rebuildTarget,disableStatus,threadCount,tableTaskStatus,dropTmp,isSysCount,skipDirtyData,subcategory);
		
	}

	@Override
	public List<Map<String, Object>> exportTaskTmp(String taskID) {
		return tableTaskMapper.exportTaskTmp(taskID);
	}

	@Override
	public List<Map<String, Object>> exportTableTmp(String tableID) {
		return tableTaskMapper.exportTableTmp(tableID);
	}

	@Override
	public String getTableIdByTaskIdAndTableName(String taskId, String tableName) {
		return tableTaskMapper.getTableIdByTaskIdAndTableName(taskId,tableName);
	}
	
	@Override
	public List<String> getTableIdsByTaskIdAndTableName(String taskId, String tableName) {
		return tableTaskMapper.getTableIdsByTaskIdAndTableName(taskId,tableName);
	}

	@Override
	public int setStatusByCondition(String taskIddisableStatus, TableTaskBean tableTask) {
		String taskId=taskIddisableStatus.split(",")[0];
		String disableStatus=taskIddisableStatus.split(",")[1];
		String tableName=tableTask.getTableName().trim();
		String status=tableTask.getStatus().trim();
		String seqLevel=tableTask.getSeqLevel().trim();
		String subdisableStatus=tableTask.getDisableStatus().trim();
		String partitionTable=tableTask.getPartitionTable().trim();
		String bussineType=tableTask.getBussineType().trim();
		String maskWay=tableTask.getMaskWay().trim();
		Timestamp startDate=tableTask.getStartDate()==null?null:new Timestamp(tableTask.getStartDate().getTime());
		Timestamp endDate=tableTask.getEndDate()==null?null:new Timestamp(tableTask.getEndDate().getTime());
		return tableTaskMapper.setStatusByCondition(taskId,disableStatus,tableName,status,seqLevel,subdisableStatus,partitionTable,bussineType,maskWay,startDate,endDate);
	}
	
	@Override
	public String getTableIdByTaskIdAndTableOwnerAndTableName(String taskId,String tableOwner,String tableName,String disableStatus,String runType){
		
		if(null==runType || "Restart".equalsIgnoreCase(runType)){
			return tableTaskMapper.getTableIdByTaskIdAndTableOwnerAndTableName(taskId,tableOwner,tableName,disableStatus,null);	
		}else if("start".equalsIgnoreCase(runType)){
			return tableTaskMapper.getTableIdByTaskIdAndTableOwnerAndTableName(taskId,tableOwner,tableName,disableStatus,"4");
		}
		return null;
		
	}
	
	
	/**
	 * ID查询
	 * @param taskId
	 * @return
	 */
	public List<TableTask> getTableTaskByTaskIdAndTableOwner(String taskId,String tableOwner,String disableStatus,String runType){
		if(null==runType || "Restart".equalsIgnoreCase(runType)){
			return tableTaskMapper.getTableTaskByTaskIdAndTableOwner(taskId,tableOwner,disableStatus,null);
		}else if("start".equalsIgnoreCase(runType)){
			return tableTaskMapper.getTableTaskByTaskIdAndTableOwner(taskId,tableOwner,disableStatus,"4");
		}
		return null;
	}
	
	
	/**
	 * 重新执行tableTask
	 * @param taskId
	 * @return
	 */
	public List<TableTask> getDisableTableTaskByTaskId(String taskId){
		return tableTaskMapper.getDisableTableTaskByTaskId(taskId);
	};
	
	//执行(只执行失败的,但是第一次执行执行所有)
	public List<TableTask> getDisableAndFailTableTaskByTaskId(String taskId){
		return tableTaskMapper.getDisableAndFailTableTaskByTaskId(taskId);
	}

	@Override
	public int setStatusBySelect(String tableId, String disableStatus) {
		String[] Ids = tableId.split(",");
		List<String> tableIds = Arrays.asList(Ids);
		return tableTaskMapper.setStatusBySelect(tableIds,disableStatus);
	};
	
	@Override
	public TableTaskMsg checkTableSpace(TableTask tableTask) {
		Task task = taskMapper.selectByPrimaryKey(tableTask.getTaskId());
		TableTaskMsg msg = new TableTaskMsg();
		String checkTableSpace = ParamUtil.getParamValue("CHECKTABLESPACE");
		checkTableSpace = (null == checkTableSpace || "".equals(checkTableSpace.trim()))?"Y":checkTableSpace;
		if("N".equalsIgnoreCase(checkTableSpace)){
			msg.setSuccess(true);
			msg.setMsg("不需进行表空间检验!");
			return msg;
		}
		
		
		if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType()) && 
				!ContantsUtils.MASKING_TYPE_DB_TO_DB.equalsIgnoreCase(task.getTaskType())){
			//既不是本地,又不是库到库不需要校验
			msg.setSuccess(true);
			msg.setMsg("不需进行表空间检验!");
			return msg;
		}
		SourceTargetDef targetDef = null;
		ConnectionBroker connectionBroker =new ConnectionBroker();
		Connection conn = null;
		Helper helper = new Helper();
		String targetOwner = "";
		if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){
			targetOwner = tableTask.getTableOwner();
			targetDef = sourceTargetDefMapper.selectByPrimaryKey(tableTask.getSourceId());
		}else{
			targetOwner = tableTask.getTargetTableOwner();
			targetDef = sourceTargetDefMapper.selectByPrimaryKey(tableTask.getTargetId());
		}
		try{
			conn = connectionBroker.makeConnection(targetDef, "");
			if(null == task.getTgtTmpTableSpace() || "".equals(task.getTgtTmpTableSpace())){//未指定表空间
				//获取原表大小所占空间
				long tableSize = (null==tableTask.getStoreSize()?0:tableTask.getStoreSize())/(1024*1024);
				//获取目标用户所剩空间
				String sql = helper.getSqlByActivityKey(targetDef.getDataBase(), "GET_TABLESPACE_BY_USER");
				if(null==sql){
					msg.setSuccess(true);
					msg.setMsg("没有对应的sql,跳过表空间大小检测!");
					logger.error("没有对应的sql,跳过表空间大小检测!");
					return msg;
				}else{
					sql = sql.replace("$OWNER",targetOwner);
				}
				long targetFreeSize = DBUtils.queryCount(sql, conn);
				if(targetFreeSize>tableSize){
					msg.setSuccess(true);
					msg.setMsg("表空间足够");
					return msg;
				}else{
					msg.setSuccess(false);
					msg.setMsg(targetOwner+"用户下的的表空间不足;");
					return msg;
				}
			}else{//指定表空间
				//获取原数据的空间
				long tableSize = (null==tableTask.getStoreSize()?0:tableTask.getStoreSize())/(1024*1024);
				//获取表空间剩余容量
				String sql = helper.getSqlByActivityKey(targetDef.getDataBase(), "GET_TABLESPACE_BY_SPACENAME");
				if(null==sql){
					msg.setSuccess(true);
					msg.setMsg("没有对应的sql,跳过表空间大小检测!");
					logger.error("没有对应的sql,跳过表空间大小检测!");
					return msg;
				}else{
					sql = sql.replace("$SPACENAME", task.getTgtTmpTableSpace());
				}
				long targetFreeSize = DBUtils.queryCount(sql, conn);
				if(targetFreeSize>tableSize){
					msg.setSuccess(true);
					msg.setMsg("表空间足够");
					return msg;
				}else{
					msg.setSuccess(false);
					msg.setMsg(task.getTgtTmpTableSpace()+"表空间不足!");
					return msg;
				}
			}
		}catch(Exception e){
			msg.setSuccess(false);
			msg.setMsg(task.getTgtTmpTableSpace()+"表空间不足!"+e.getMessage());
			return msg;
		}finally{
			if(null!=conn){
				try {
					conn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
				conn = null;
			}
		}
	}
	@Override
	public List<Map<String, Object>> getTableExamine(Integer page, Integer rows, String dataBase,String taskType, TableTask tableTask) {

		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		Connection conn = null;
		Statement st = null;
		ResultSet rs = null;
		try {
			conn = getConnection(taskType,tableTask);
			st = conn.createStatement();
			String pageSQL=getPagingStatement( page,  rows,  dataBase,  tableTask);
			rs = st.executeQuery(pageSQL);
			ResultSetMetaData md = rs.getMetaData(); 
			int columnCount = md.getColumnCount(); 
		/*	Map<String, Object> titleMap = new HashMap<String, Object>();
			//列名
			String titles="";
			for (int i = 1; i <= columnCount; i++) {
				titles+=md.getColumnName(i)+",";
			}
			titleMap.put("colNames",titles.substring(0,titles.length()-1));
			list.add(titleMap);*/
			boolean b="ORACLE".equals(dataBase)?true:false;
			while (rs.next()) {
				Map<String, Object> rowData = new HashMap<String, Object>();
				for (int i = 1; i <= columnCount; i++) {
					if(b&&i==1)
						continue;
					rowData.put(md.getColumnName(i), rs.getObject(i));
				}
				list.add(rowData);
			}
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			if (rs != null) {
				try {
					rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (st != null) {
				try {
					st.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (conn != null) {
				try {
					conn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		return list;
	}
	
	@Override
	public Map<String, String>  getTableExamineTitle(String dataBase,String taskType,TableTask tableTask) {
		Map<String, String> titleMap = new LinkedHashMap<String, String>();
		Connection conn = null;
		Statement st = null;
		ResultSet rs = null;
		//列名
		String titles="";
		try {
			List<String> maskColumns=getMaskColumns(tableTask.getTableId());
			conn = getConnection(taskType,tableTask);
			//cb.makeInformixConnection(tableTask.getSourceId());
			st = conn.createStatement();
			String pageSQL=getPagingStatement( 1,  2,  dataBase,  tableTask);
			logger.info(">pageSQL=:"+pageSQL);
			rs = st.executeQuery(pageSQL);
			ResultSetMetaData md = rs.getMetaData(); 
			int columnCount = md.getColumnCount(); 
			//待优化，第一列为rownum 去掉
			boolean b="ORACLE".equals(dataBase)?true:false;
			for (int i = 1; i <= columnCount; i++) {
				if(b&&i==1)
					continue;
				if(maskColumns.indexOf(md.getColumnName(i))>-1) {
					titleMap.put(md.getColumnName(i),"MASK");
				}else {
				    titleMap.put(md.getColumnName(i),"MOVE");
				}
				
			}
			
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			if (rs != null) {
				try {
					rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (st != null) {
				try {
					st.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (conn != null) {
				try {
					conn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		return titleMap;
	}
	private List<String> getMaskColumns(String tableId) {

		List<TableColumnsTask> tableColumnsTaskList = columnsTaskMapper.getTableColumnsTaskListByTableId(tableId);

		List<String> list = new ArrayList<String>();

		if (null != tableColumnsTaskList && tableColumnsTaskList.size() > 0) {
			for (TableColumnsTask tableColumnsTask : tableColumnsTaskList) {
				if (tableColumnsTask.getBussineType().equals("MASKING")) {
					list.add(tableColumnsTask.getColumnName());
				}
			}
		}

		return list;

	}
	
	private Connection  getConnection (String taskType,TableTask tableTask) throws Exception {
		ConnectionBroker cb = new ConnectionBroker();
		String sourceTargetId="LOCALDB".equals(taskType)?tableTask.getSourceId():tableTask.getTargetId();
		Connection 	conn = cb.makeConnection(sourceTargetId, null);
		
		return conn;
	}
	private String getPagingStatement(Integer page, Integer rows, String dataBase, TableTask tableTask) {
		StringBuffer sql = new StringBuffer();
		String tableOwer=tableTask.getTargetTableOwner()==null?tableTask.getTableOwner():tableTask.getTargetTableOwner();
		if ("INFORMIX".equals(dataBase)) {
			sql.append(" SELECT SKIP ").append((page - 1) * rows).append(" FIRST ").append(rows).append(" * FROM ")
					.append(tableOwer).append(".").append(tableTask.getTableName());
		} else if ("ORACLE".equals(dataBase)) {
			sql.append(" SELECT * FROM ( SELECT ROWNUM AS ROWNO, T.*  FROM ").append(tableOwer)
					.append(".").append(tableTask.getTableName()).append(" T WHERE ROWNUM <= ").append(page * rows)
					.append(" ) TABLE_ALIAS WHERE TABLE_ALIAS.ROWNO >= ").append((page - 1) * rows);
		}
		return sql.toString();
	}

	public int deleteByTableid(String tableid){
		columnsTaskMapper.deleteByTableId(tableid);
		 int i = tableTaskMapper.deleteByPrimaryKey(tableid);
		return i;
	}
}
