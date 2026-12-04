package com.core.mask;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.log4j.Logger;
import com.core.utils.DBUtils;
import com.db2.utils.Db2Broker;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.dao.CompareTabStructureTaskMapper;
import com.zhhr.dao.ComparTableInfoMapper;
import com.zhhr.dao.DataManagerMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.CompareTabStructureTask;
import com.zhhr.entity.ComparTableInfo;

public class DbToDbCompareTabInfoThread implements Runnable {
	Logger logger = Logger.getLogger(DbToDbCompareTabInfoThread.class);
	
	private CompareTabStructureTaskMapper ctstm = (CompareTabStructureTaskMapper) SpringUtil.getBean("compareTabStructureTaskMapper");
	
	private TaskTabownerRelationMapper  tableOwnerTM = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
	
	private DataManagerMapper dataManagerMapper=(DataManagerMapper) SpringUtil.getBean("dataManagerMapper");
	
	
	//表结构对比表信息表
	private ComparTableInfoMapper ctim = (ComparTableInfoMapper) SpringUtil.getBean("comparTableInfoMapper");
	
	private Task task;
	private SourceTargetDef	sourceDef;
	private SourceTargetDef	targetDef;
	private Users user;
	private String dataBase;
	
	public  DbToDbCompareTabInfoThread(Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users user){
		this.task = task;	
		this.sourceDef = sourceDef;	
		this.targetDef = targetDef;	
		this.user = user;
		this.dataBase = sourceDef.getDataBase();
	}
	
	public void run() {
		String dataBase = sourceDef.getDataBase(); 
		logger.info(dataBase+"库到库任务"+this.task.getTaskName()+"表结构对比START!");
		// 1.初始化资源
		Connection sourceConn = null;
		Connection targetConn = null;
		try{
		ctstm.deleteByTaskId(this.task.getId());//根据任务id清除对比任务
		ctim.deleteByTaskId(this.task.getId());//根据任务id清除差异表结构信息
		addCompareTask();
		CompareTabStructureTask compareTask = new CompareTabStructureTask();
		compareTask.setStatus(3);
		updateByTaskId(compareTask);
		//----------------------执行对比---Start--------------------------
		sourceConn = getDbConnection(this.task.getSourceId());
		targetConn = getDbConnection(this.task.getTargetId());
		List<TaskTabownerRelation> taskTabOwners = tableOwnerTM.getTaskTabownerRelationByTaskId(this.task.getId());
		StringBuffer sourceTabOwners = new StringBuffer();
		StringBuffer targetTabOwners = new StringBuffer();
		if(null !=taskTabOwners && taskTabOwners.size()>=1){
			for(TaskTabownerRelation obj: taskTabOwners){
				sourceTabOwners.append("'").append(obj.getSourceTabowner()).append("',");
				targetTabOwners.append("'").append(obj.getTargetTabowner()).append("',");
			} 
			logger.info("sourceTabOwners=:"+sourceTabOwners);
			logger.info("targetTabOwners=:"+targetTabOwners);
		}
		//1.----查源,目标的表数量start----------------------------------------
		// select   tabname,TABSCHEMA   from   syscat.tables   where   TABSCHEMA in ('QSF_S','TEST_S')
		String querySql = dataManagerMapper.getDataBaseActivity("COMPARE_TABS_COUNT", this.dataBase);
	//	String sourceTabCountSql = "select count(tabname) from syscat.tables where TABSCHEMA in ("+sourceTabOwners.substring(0, sourceTabOwners.length()-1)+")";
		String sourceTabCountSql = querySql.replace("$OWNERS", sourceTabOwners.substring(0, sourceTabOwners.length()-1));
		logger.info("sourceTabCountSql=:"+sourceTabCountSql);
		long sourceTabCount = 0L;
		try {
			sourceTabCount = DBUtils.queryCount(sourceTabCountSql, sourceConn);
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	//	String targetTabCountSql = "select count(tabname) from syscat.tables where TABSCHEMA in ("+targetTabOwners.substring(0, targetTabOwners.length()-1)+")";
		
		String targetTabCountSql = querySql.replace("$OWNERS", targetTabOwners.substring(0, targetTabOwners.length()-1));
		logger.info("targetTabCountSql=:"+targetTabCountSql);
	
		long targetTabCount = 0L;
		try {
			targetTabCount = DBUtils.queryCount(targetTabCountSql, targetConn);
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		compareTask.setSourceTabTotal((int)sourceTabCount);
		compareTask.setTargetTabTotal((int)targetTabCount);
		updateByTaskId(compareTask);
		
		//1.----查源，目标的表数量end----------------------------------------
		
		//2.----以源为主对比start----------------------------------------
		if(null !=taskTabOwners && taskTabOwners.size()>=1){
			for(TaskTabownerRelation obj: taskTabOwners){
				String sourceTabOwner = obj.getSourceTabowner();
				String targetTabOwner = obj.getTargetTabowner();
				//对比表
				logger.info("源："+sourceTabOwner+"|目标："+ targetTabOwner+"》》表名对比TAB_START");
				List<List<String>> list = compareTabByOwner(sourceTabOwner, targetTabOwner, sourceConn, targetConn);
				logger.info("源："+sourceTabOwner+"|目标："+ targetTabOwner+"》》表名对比TAB_END");
				List<String> sourceTables = list.get(0);//源表名无差异的
				List<String> targetTables = list.get(1);//目标表名无差异的
				//对比列  列多列少  ；列类型 ；列长度 
				
				if(null != list && null !=sourceTables && sourceTables.size()>=1){
					
					for(String tableName:sourceTables){
						
						logger.info("源："+sourceTabOwner+"|目标："+ targetTabOwner+"|表名："+tableName+"》》列名对比COL_START");
						List<List<String>> cols =	compareColByOwnerAndTableName(sourceTabOwner, targetTabOwner, tableName, tableName, sourceConn, targetConn);	
						logger.info("源："+sourceTabOwner+"|目标："+ targetTabOwner+"|表名："+tableName+"》》列名对比COL_END");
						List<String> sourceCols = cols.get(0);//源表名无差异的
						
						if(null !=sourceCols && sourceCols.size()>=1){
						
							logger.info("源："+sourceTabOwner+"|目标："+ targetTabOwner+"|表名："+tableName+"》》列信息对比COL_INF_END");
								for(String col:sourceCols){//字段类型对比
									compareColTypeLengthByOwnerAndTableName(sourceTabOwner, targetTabOwner, tableName, tableName, col, col, sourceConn, targetConn);
								}
							logger.info("源："+sourceTabOwner+"|目标："+ targetTabOwner+"|表名："+tableName+"》》列信息对比COL_INF_END");	
						}
					}
				}
			} 
		}
		 updateEndDateByTaskId(4);
		 logger.info(dataBase+"库到库任务"+this.task.getTaskName()+"表结构对比END!");
		
		//2.----以源为主对比end----------------------------------------
		}catch(Exception e){
			e.printStackTrace();
			 updateEndDateByTaskId(5);
			// logger.info("db2库到库任务"+this.task.getTaskName()+"表结构对比END!");
			logger.error(dataBase+"库到库任务"+this.task.getTaskName()+"表结构对比异常!",e);
		}finally{
			try {
				sourceConn.close();
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			try {
				targetConn.close();
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		//----------------------执行对比---End--------------------------
	//ctstm
	}
	
	
	
	/**
	 * 对比表名
	 * @param Sowner
	 * @param Towner
	 * @param sourceConn
	 * @param targetCon
	 * @return
	 */
	private List<List<String>> compareTabByOwner(String Sowner,String Towner,Connection sourceConn,Connection targetCon){
		List<List<String>> list = new ArrayList<List<String>>();
		List<String> sourceTables = new ArrayList<String>();//源表名无差异的
		List<String> targetTables = new ArrayList<String>();//目标表名无差异的
		//List<String> STtables = new ArrayList<String>();//源目标一致的表名
		
		
		String querySql = dataManagerMapper.getDataBaseActivity("COMPARE_TABNAME", this.dataBase);
		
		//String sourceQuery = "select   tabname   from   syscat.tables  where  TABSCHEMA ='"+Sowner+"'";
		
		String sourceQuery = querySql.replace("$OWNER", Sowner);
		
		logger.info("获取源表名=："+sourceQuery);
		Set<String> sourceTabs =null;
		try {
			sourceTabs = DBUtils.querySet(sourceQuery, sourceConn);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		//String targetQuery = "select   tabname   from   syscat.tables   where   TABSCHEMA ='"+Towner+"'";
		
		String targetQuery = querySql.replace("$OWNER", Towner);
		
		logger.info("获取目标表名=："+sourceQuery);		
		Set<String> targetTabs =null;
		try {
			targetTabs = DBUtils.querySet(targetQuery, targetCon);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		logger.info("sourceTabs=:"+sourceTabs);
		logger.info("targetTabs=:"+targetTabs);
		if(null !=sourceTabs){
			for (String sourceTab : sourceTabs) {
				if(targetTabs.contains(sourceTab)){//包含
					sourceTables.add(sourceTab);
				}else{//不包含 目标中没有 原名有值，目标名为空
				//	addDifferenceTableInfoTask(SOwner, TOwner, Stable, Ttable, Scolname, Tcolname, StypeName, TtypeName, Slength, Tlength)
					addDifferenceTableInfoTask(Sowner, Towner, sourceTab, null, null, null, null, null, -1, -1);
				}
			}	
		}
		//---------------以源为主结束--以目标为主开始-----------------------------------
		if(null !=targetTabs){
			for (String targetTab : targetTabs) {
				if(sourceTabs.contains(targetTab)){//包含
					targetTables.add(targetTab);
				}else{//不包含 源中没有 目标名有值，源名为空
				//	addDifferenceTableInfoTask(SOwner, TOwner, Stable, Ttable, Scolname, Tcolname, StypeName, TtypeName, Slength, Tlength)
					addDifferenceTableInfoTask(Sowner, Towner, null, targetTab, null, null, null, null, -1, -1);
				}
			}	
		}
		//-----------------------------------------------------------------------------
		list.add(sourceTables);
		list.add(targetTables);
		return list;
	}
	
	/**
	 * 添加表结构对比
	 */
	private void addCompareTask(){
		
		CompareTabStructureTask compareTask = new CompareTabStructureTask();
		
		compareTask.setId(UUIDUtil.getUUID().toString());
		compareTask.setCreatedBy(this.user.getUserId());
		compareTask.setCreationDate(new Date());
		compareTask.setStartDate(new Date());
		compareTask.setTaskId(this.task.getId());
		compareTask.setTaskType("DB_TO_DB");
		//状态：0初始化；3执行中；4成功；5失败；6暂停；7停止；9完成有失败;',
		compareTask.setStatus(0);
		
		ctstm.insertSelective(compareTask);
		
	}
	/**
	 * 更新表结构对比
	 */
	private void updateByTaskId(CompareTabStructureTask compareTask ){
		//表结构对比任务
		compareTask.setTaskId(this.task.getId());
		ctstm.updateByTaskId(compareTask);
	}
	
	/**
	 * 更新结束时间跟状态
	 * @param status
	 */
	private void updateEndDateByTaskId(int status){
		CompareTabStructureTask record = new CompareTabStructureTask();
		record.setEndDate(new Date());
		record.setTaskId(this.task.getId());
		record.setStatus(status);
		ctstm.updateByTaskId(record);
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob = new Db2Broker();
		Connection conn = ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	
	
	/**
	 * 添加表结构对比
	 */
	private void addDifferenceTableInfoTask(String SOwner,String TOwner,String Stable,String Ttable,
			String Scolname,String Tcolname,String StypeName,String TtypeName,
			int Slength,int Tlength){
		
		ComparTableInfo tableInfo = new ComparTableInfo();
		
		tableInfo.setId(UUIDUtil.getUUID().toString());
		tableInfo.setCreatedBy(this.user.getUserId());
		tableInfo.setCreationDate(new Date());
		tableInfo.setStartDate(new Date());
		tableInfo.setTaskId(this.task.getId());
		tableInfo.setStatus(0);
		
		tableInfo.setSourceTableOwner(SOwner);
		tableInfo.setTargetTableOwner(TOwner);
		tableInfo.setTableName(Stable);
		tableInfo.setTargetTableName(Ttable);
		tableInfo.setColumnName(Scolname);
		tableInfo.setTargetColumnName(Tcolname);
		tableInfo.setTargetDataType(TtypeName);
		if(-1 != Tlength){
			tableInfo.setTargetDataLength(Tlength);	
		}
		if(-1 != Slength){
			tableInfo.setDataLength(Slength);	
		}
		
		ctim.insertSelective(tableInfo);
		
	}
	
	/**
	 * 对比列名
	 * @param Sowner
	 * @param Towner
	 * @param sourceConn
	 * @param targetCon
	 * @return
	 */
	private List<List<String>> compareColByOwnerAndTableName(String Sowner,String Towner,
			String StableName,String TtableName,
			Connection sourceConn,Connection targetCon){
		List<List<String>> list = new ArrayList<List<String>>();
		List<String> sourceCols = new ArrayList<String>();//源表名无差异的
		List<String> targetCols = new ArrayList<String>();//目标表名无差异的
		//List<String> STtables = new ArrayList<String>();//源目标一致的表名
		
		String querySql = dataManagerMapper.getDataBaseActivity("COMPARE_COLNAME", this.dataBase);
		
		
		
		//String sourceQuery = "SELECT colname FROM SYSCAT.COLUMNS where TABNAME='"+StableName+"' and tabschema='"+Sowner+"'";
		
		String sourceQuery = querySql.replace("$TABLENAME", StableName).replace("$OWNER", Sowner);
		
		//String sourceQuery = "select   tabname   from   syscat.tables  where  TABSCHEMA ='"+Sowner+"'";
		Set<String> sourceColNames =null;
		try {
			sourceColNames = DBUtils.querySet(sourceQuery, sourceConn);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		//String targetQuery = "SELECT colname FROM SYSCAT.COLUMNS where TABNAME='"+TtableName+"' and tabschema='"+Towner+"'";
		String targetQuery = querySql.replace("$TABLENAME", TtableName).replace("$OWNER", Towner);
		Set<String> targetColNames =null;
		try {
			targetColNames = DBUtils.querySet(targetQuery, targetCon);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		logger.info("sourceColNames=:"+sourceColNames);
		logger.info("targetColNames=:"+targetColNames);
		if(null !=sourceColNames){
			for (String sourceCol : sourceColNames) {
				if(targetColNames.contains(sourceCol)){//包含
					sourceCols.add(sourceCol);
				}else{//不包含 目标中没有 原名有值，目标名为空
				//	addDifferenceTableInfoTask(SOwner, TOwner, Stable, Ttable, Scolname, Tcolname, StypeName, TtypeName, Slength, Tlength)
					addDifferenceTableInfoTask(Sowner, Towner, StableName, TtableName, sourceCol, null, null, null, -1, -1);
				}
			}	
		}
		//---------------以源为主结束--以目标为主开始-----------------------------------
		if(null !=targetColNames){
			for (String targetCol : targetColNames) {
				if(sourceColNames.contains(targetCol)){//包含
					targetCols.add(targetCol);
				}else{//不包含 源中没有 目标名有值，源名为空
				//	addDifferenceTableInfoTask(SOwner, TOwner, Stable, Ttable, Scolname, Tcolname, StypeName, TtypeName, Slength, Tlength)
					addDifferenceTableInfoTask(Sowner, Towner, StableName, TtableName, null, targetCol, null, null, -1, -1);
				}
			}	
		}
		//-----------------------------------------------------------------------------
		list.add(sourceCols);
		list.add(targetCols);
		return list;
	}
	
	
	
	/**
	 * 对比列类型跟长度
	 * @param Sowner
	 * @param Towner
	 * @param sourceConn
	 * @param targetCon
	 * @return
	 */
	private void compareColTypeLengthByOwnerAndTableName(String Sowner,String Towner,
			String StableName,String TtableName,String ScolName,String TcolName,
			Connection sourceConn,Connection targetCon){
		List<List<String>> list = new ArrayList<List<String>>();
		List<String> sourceCols = new ArrayList<String>();//源表名无差异的
		List<String> targetCols = new ArrayList<String>();//目标表名无差异的
		//List<String> STtables = new ArrayList<String>();//源目标一致的表名
		
		
		String querySql = dataManagerMapper.getDataBaseActivity("COMPARE_COLINFO", this.dataBase);
		
		
		//String sourceQuery = "SELECT typename,length FROM SYSCAT.COLUMNS where TABNAME='"+StableName+"' and tabschema='"+Sowner+"' and colname='"+ScolName+"'";
		
		String sourceQuery = querySql.replace("$TABLENAME", StableName).replace("$OWNER", Sowner).replace("$COLNAME", ScolName);
		
		//String sourceQuery = "select   tabname   from   syscat.tables  where  TABSCHEMA ='"+Sowner+"'";
		Map<String,String> sourceColMap =null;
		try {
			sourceColMap = DBUtils.queryColValueMap(sourceQuery, sourceConn);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		//String targetQuery = "SELECT typename,length FROM SYSCAT.COLUMNS where TABNAME='"+TtableName+"' and tabschema='"+Towner+"' and colname='"+TcolName+"'";
		
		String targetQuery = querySql.replace("$TABLENAME", TtableName).replace("$OWNER", Towner).replace("$COLNAME", TcolName);
		Map<String,String> targetColMap =null;
		try {
			targetColMap = DBUtils.queryColValueMap(targetQuery, targetCon);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		logger.info(">sourceQuery=:"+sourceQuery+"|"+TcolName+"|sourceColMap=:"+sourceColMap);
		logger.info(">targetQuery=:"+targetQuery+"|targetColMap=:"+targetColMap);
		
		if(null !=sourceColMap && null !=targetColMap){
			String sourceType = sourceColMap.get("TYPENAME");
			String targetType = targetColMap.get("TYPENAME");
			
			String sourceLength = sourceColMap.get("LENGTH");
			String targetLength = targetColMap.get("LENGTH");
			
			String StypeName=null;
			String TtypeName=null;
			int Slength= -1;
			int Tlength= -1;
			boolean tag = false;
			
			if(!sourceType.equals(targetType)){
				tag = true;
				logger.error(Sowner+"."+StableName+"列"+ScolName+"类型不一致！源："+StypeName+"|目标："+TtypeName);
				StypeName= sourceType;
				TtypeName= targetType;
			}
			
			if(!sourceLength.equals(targetLength)){
				logger.error(Sowner+"."+StableName+"列"+ScolName+"长度不一致！源："+sourceLength+"|目标："+targetLength);
				tag = true;
				try{
					Slength= Integer.parseInt(sourceLength);
				}catch(Exception e){
					Slength= -1;
				}
				
				try{
					Tlength= Integer.parseInt(targetLength);
				}catch(Exception e){
					Tlength = -1;
				}
				
			}
			
				//	addDifferenceTableInfoTask(SOwner, TOwner, Stable, Ttable, Scolname, Tcolname, StypeName, TtypeName, Slength, Tlength)
			
			if(tag){
				addDifferenceTableInfoTask(Sowner, Towner, StableName, TtableName, ScolName, TcolName, StypeName, TtypeName,Slength,Tlength);
			}
					
		}
		
	}
	

}
