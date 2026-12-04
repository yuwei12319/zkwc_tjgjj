package com.core.scan;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import org.xli.dm.Constant;
import org.xli.dm.handle.ColumnCompareHandle;
import org.xli.dm.handle.DateHandle;
import org.xli.dm.handle.FsTableInfoHandle;
import org.xli.dm.handle.ScanTableHandle;
import org.xli.dm.handle.TableNameAnalyzHandle;
import org.xli.dm.model.FatherSonTable;
import org.xli.dm.model.Parameter;
import org.xli.dm.handle.CheckTableHandle;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.entity.ScanTable;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * 云南移动扫描工具
 * @author Administrator
 *
 */
public class YunnanMobileUtil {
	
	private static Logger logger = Logger.getLogger(YunnanMobileUtil.class);  
	
	/**
	 * 返回扫描表
	 * @param con  数据库连接DB2,GBASE,HIVE
	 * @param task_id  任务id
	 * @param tableOwner  表用户
	 * @return  List<ScanTable[主表表名,子表表名]一对一>
	 */
	public List<ScanTable> getScanTables(Parameter parameter,String scanTaskName,String dbtype,Connection con,String task_id,String tableOwner){
		
		
		//设置系统参数
		Constant.setSystemParameter(parameter);
		long startTime = getStartTime();
		String key = "扫描任务["+scanTaskName+"]返回扫描表 :"+dbtype+"_"+task_id+"_"+tableOwner+"   ";
		//获取表名
		List<String> dataList = DateHandle.getAllTableNameByUser(dbtype, con, tableOwner);
		//System.out.println("dataList = "+dataList);
		startTime = printTimeAndGetStartTime(key+"getScanTables.DateHandle.getAllTableNameByUser = ",startTime);
		//根据表名和规则分析父子表
		List<FatherSonTable> tnaList1 = TableNameAnalyzHandle.analyzTableName(dbtype,dataList,con,tableOwner);
		//System.out.println("tnaList = "+tnaList1);
		List<FatherSonTable> tnaList = new  ArrayList<FatherSonTable>();
		
		
		String SCAN_SKIP_RESULT_TAB =  ParamUtil.getParamValue("SCAN_SKIP_RESULT_TAB");
		
			
		if(null!=SCAN_SKIP_RESULT_TAB && SCAN_SKIP_RESULT_TAB.equalsIgnoreCase("Y")){
			
			logger.info(key+"::进入跳过之前扫描出敏感项的表的扫描!");
			
			
			ScanResultsMapper scanResultsMapper = (ScanResultsMapper)SpringUtil.getBean("scanResultsMapper");
			
			List<String> scanResultsList = scanResultsMapper.getAllTableNamesByScanTaskIdAndTableOwner(task_id, tableOwner);
			

			Map<String,String> fstableInfoMap = new HashMap<String,String>();
			
			if(null!=scanResultsList && scanResultsList.size()>=1){
				for(String tableName:scanResultsList){
					fstableInfoMap.put(tableName,tableName);
				}
			}
			
			
			
			if(null!=tnaList1 && tnaList1.size()>=1){
				
				
				for(FatherSonTable fatherSonTable:tnaList1){
					
					if(fstableInfoMap.get(null == fatherSonTable.getFatherTableLab() ? fatherSonTable.getFatherTableName():fatherSonTable.getFatherTableLab()) == null){
						
						logger.info(key+"::父表["+(null == fatherSonTable.getFatherTableLab() ? fatherSonTable.getFatherTableName():fatherSonTable.getFatherTableLab())+"]进入本次扫描!");
						tnaList.add(fatherSonTable);
					}else{
						logger.info(key+"::父表["+(null == fatherSonTable.getFatherTableLab() ? fatherSonTable.getFatherTableName():fatherSonTable.getFatherTableLab())+"]跳过本次扫描!");
					}
					
				}
				
			}
			
		}else{
			tnaList = tnaList1;
		}
		
		
		startTime = printTimeAndGetStartTime(key+"getScanTables.DateHandle.TableNameAnalyzHandle.analyzTableName = ",startTime);
		//根据分析出来的父子表信息比对列信息
//		List<FatherSonTable> fstList = ColumnCompareHandle.columnCompare(dbtype, con, tableOwner, tnaList);
		List<FatherSonTable> fstList = CheckTableHandle.checkTable(dbtype,tnaList,con,tableOwner);
//		System.out.println("tnaList = "+tnaList);
//		System.out.println("fstList = "+fstList);
		startTime = printTimeAndGetStartTime(key+"getScanTables.DateHandle.CheckTableHandle.checkTable = ",startTime);
		//根据比对出来的列信息 生成返回值
		List<ScanTable> stList = ScanTableHandle.convertScanTable(fstList);
//		System.out.println("stList = "+stList);
		startTime = printTimeAndGetStartTime(key+"getScanTables.DateHandle.ScanTableHandle.convertScanTable = ",startTime);
		//根据比对列信息 更新系统信息表
		FsTableInfoHandle.checkDataInsertFsTable(task_id, tableOwner,tnaList);
		startTime = printTimeAndGetStartTime(key+"getScanTables.DateHandle.FsTableInfoHandle.checkDataInsertFsTable = ",startTime);
		return stList;
	}
	
	

	
	
	/**
	 * 通过主表获取子表
	 * @param con  数据库连接DB2,GBASE,HIVE
	 * @param task_id  任务id
	 * @param tableOwner         表用户
	 * @param MainTableName      主表名称
	 * @return
	 */
	public List<ScanTable> getSubTables(String dbtype,String scanTaskName,Connection con,String task_id,String tableOwner,String mainTableName){
		long startTime = getStartTime();
		String key = "扫描任务["+scanTaskName+"]通过主表获取子表 :"+dbtype+"_"+task_id+"_"+tableOwner+"_"+mainTableName+"   ";
		//根据规则推测出父表名称，
		String tableNameKey =  TableNameAnalyzHandle.getFatherTableNameKey(mainTableName,dbtype);
//		System.out.println("tableNameKey = "+tableNameKey);
		startTime = printTimeAndGetStartTime(key+"getSubTables.TableNameAnalyzHandle.getFatherTableNameKey = ",startTime);
		//并根据前缀获取类似表名，
		List<String> dataList = DateHandle.getSonTableName(dbtype, tableOwner, con, tableNameKey);
//		System.out.println("dataList = "+dataList);
		startTime = printTimeAndGetStartTime(key+"getSubTables.DateHandle.getSonTableName = ",startTime);
		//根据表名和规则分析父子表
		List<FatherSonTable> tnaList = TableNameAnalyzHandle.analyzTableNameByFather(dbtype, dataList, mainTableName);
//		System.out.println("tnaList = "+tnaList);
		startTime = printTimeAndGetStartTime(key+"getSubTables.TableNameAnalyzHandle.analyzTableNameByFather = ",startTime);
		//根据分析出来的父子表信息比对列信息
		List<FatherSonTable> fstList = ColumnCompareHandle.columnCompare(dbtype, con, tableOwner, tnaList);
//		System.out.println("tnaList = "+tnaList);
//		System.out.println("fstList = "+fstList);
		startTime = printTimeAndGetStartTime(key+"getSubTables.ColumnCompareHandle.columnCompare = ",startTime);
		//根据比对出来的列信息 生成返回值
		List<ScanTable> stList = ScanTableHandle.convertScanTable(fstList);
//		System.out.println("stList = "+stList);
		startTime = printTimeAndGetStartTime(key+"getSubTables.ScanTableHandle.convertScanTable = ",startTime);
		//根据比对列信息 更新系统信息表
		FsTableInfoHandle.checkFatherDataInsertFsTable(task_id,tableOwner,mainTableName, tnaList);
		startTime = printTimeAndGetStartTime(key+"getSubTables.FsTableInfoHandle.checkFatherDataInsertFsTable = ",startTime);
		return stList;
	}
	
	/**
	 * 通过子表获取主表
	 * @param con  数据库连接DB2,GBASE,HIVE
	 * @param task_id  任务id
	 * @param tableOwner         表用户
	 * @param subTableName      子表名称
	 * @return
	 */
	public ScanTable getMianTable(String scanTaskName,String dbtype,Connection con,String task_id,String tableOwner,String subTableName){
		long startTime = getStartTime();
		String key = "扫描任务["+scanTaskName+"]通过子表获取主表 :"+dbtype+"_"+task_id+"_"+tableOwner+"_"+subTableName+"   ";
		ScanTable scanTable = null;
		//根据规则推测出父表名称，并判断是否存在
		FatherSonTable fst =  TableNameAnalyzHandle.analyzTableName(tableOwner, subTableName,con, dbtype);
//		System.out.println("fst = "+fst);
		startTime = printTimeAndGetStartTime(key+"getMianTable.TableNameAnalyzHandle.analyzTableName = ",startTime);
		//如果存在则判断列规则
		List<FatherSonTable> tnaList = new ArrayList<FatherSonTable>();
		tnaList.add(fst);
		List<FatherSonTable> fstList = ColumnCompareHandle.columnCompare(dbtype, con, tableOwner, tnaList);
//		System.out.println("tnaList = "+tnaList);
//		System.out.println("fstList = "+fstList);
		startTime = printTimeAndGetStartTime(key+"getMianTable.ColumnCompareHandle.columnCompare = ",startTime);
		//根据比对出来的列信息 生成返回值
		List<ScanTable> stList = ScanTableHandle.convertScanTable(fstList);
//		System.out.println("stList = "+stList);
		startTime = printTimeAndGetStartTime(key+"getMianTable.ScanTableHandle.convertScanTable = ",startTime);
		//根据比对列信息 更新系统信息表
		FsTableInfoHandle.checkSonDataInsertFsTable(task_id, tableOwner,subTableName, tnaList);
		startTime = printTimeAndGetStartTime(key+"getMianTable.FsTableInfoHandle.checkSonDataInsertFsTable = ",startTime);
		//如果返回值为空，则返回空
		if(stList == null  ||  stList.size() <= 0){
			scanTable = null;
		}else{
			scanTable = stList.get(0);
		}
		return scanTable;
	}
	
	
	private long getStartTime(){
		return System.currentTimeMillis();
	}
	
	private long printTimeAndGetStartTime(String key ,long startTime){
		logger.info(key+(System.currentTimeMillis()-startTime));
		return getStartTime();
	}
	
}
