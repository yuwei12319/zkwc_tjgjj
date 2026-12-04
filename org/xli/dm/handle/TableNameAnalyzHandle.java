package org.xli.dm.handle;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.xli.dm.Constant;
import org.xli.dm.model.FatherSonTable;
import org.xli.dm.service.ATableNameAnalyzService;
import org.xli.dm.service.impl.TableNameAnalyz4Yyyy;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyExternal;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMm;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMmDd;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMmDdExternal;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMmDdHh;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMmDdHhExternal;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMmDdHhMm;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMmDdHhMmExternal;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMmExternal;


public class TableNameAnalyzHandle {
	
	private static final Map<String,List<Class<? extends ATableNameAnalyzService>>> tableNameAnalyzMap = new HashMap<String,List<Class<? extends ATableNameAnalyzService>>>();
	static{
		List<Class<? extends ATableNameAnalyzService>> db2List = new ArrayList<Class<? extends ATableNameAnalyzService>>();
		tableNameAnalyzMap.put(Constant.DBTYPE_DB2, db2List);
		List<Class<? extends ATableNameAnalyzService>> hiveList = new ArrayList<Class<? extends ATableNameAnalyzService>>();
		tableNameAnalyzMap.put(Constant.DBTYPE_HIVE, hiveList);
		List<Class<? extends ATableNameAnalyzService>> gbaseList = new ArrayList<Class<? extends ATableNameAnalyzService>>();
		tableNameAnalyzMap.put(Constant.DBTYPE_GBASE, gbaseList);
		//db2
		db2List.add(TableNameAnalyz4Yyyy.class);
		db2List.add(TableNameAnalyz4YyyyMm.class);
		db2List.add(TableNameAnalyz4YyyyMmDd.class);
		db2List.add(TableNameAnalyz4YyyyMmDdHh.class);
		db2List.add(TableNameAnalyz4YyyyMmDdHhMm.class);
		//gbase
		gbaseList.add(TableNameAnalyz4Yyyy.class);
		gbaseList.add(TableNameAnalyz4YyyyMm.class);
		gbaseList.add(TableNameAnalyz4YyyyMmDd.class);
		gbaseList.add(TableNameAnalyz4YyyyMmDdHh.class);
		gbaseList.add(TableNameAnalyz4YyyyMmDdHhMm.class);
		//hive
		hiveList.add(TableNameAnalyz4Yyyy.class);
		hiveList.add(TableNameAnalyz4YyyyMm.class);
		hiveList.add(TableNameAnalyz4YyyyMmDd.class);
		hiveList.add(TableNameAnalyz4YyyyMmDdHh.class);
		hiveList.add(TableNameAnalyz4YyyyMmDdHhMm.class);
		hiveList.add(TableNameAnalyz4YyyyExternal.class);
		hiveList.add(TableNameAnalyz4YyyyMmExternal.class);
		hiveList.add(TableNameAnalyz4YyyyMmDdExternal.class);
		hiveList.add(TableNameAnalyz4YyyyMmDdHhExternal.class);
		hiveList.add(TableNameAnalyz4YyyyMmDdHhMmExternal.class);
	}
	
	public static List<FatherSonTable> analyzTableName(String dbType,List<String> dataList,Connection conn,String user)  {
		List<Class<? extends ATableNameAnalyzService>> tableNameAnalyzList = tableNameAnalyzMap.get(dbType);
		List<FatherSonTable> list = new ArrayList<FatherSonTable>();
		List<String> data = new ArrayList<String>(dataList);
		for(int i=0;i<tableNameAnalyzList.size();i++){
				try {
					ATableNameAnalyzService tnas = tableNameAnalyzList.get(i).newInstance();
					tnas.execute(data,conn,user,dbType);
					if(i == tableNameAnalyzList.size()-1){
						list.addAll(tnas.getFatherSonTableName());
					}else{
						data = tnas.getNoSonTable();
						list.addAll(tnas.getSonTableInfo());
					}
				} catch ( Exception e) {
					e.printStackTrace();
				}
		}
		return list;
	}
	
	public static FatherSonTable analyzTableName(String user,String sonTableName,Connection conn,String dbType)  {
		List<Class<? extends ATableNameAnalyzService>> tableNameAnalyzList = tableNameAnalyzMap.get(dbType);
		FatherSonTable fatherSonTable = null;
		for(int i=0;i<tableNameAnalyzList.size();i++){
				try {
					ATableNameAnalyzService tnas = tableNameAnalyzList.get(i).newInstance();
					fatherSonTable = tnas.getFatherTableName(user, sonTableName, conn, dbType);
					if(null != fatherSonTable){
						break;
					}
					if(i == tableNameAnalyzList.size()-1){//如果最后一次还没有break 则证明这个不符合规则，因此作为普通类处理
						fatherSonTable = new FatherSonTable();
						fatherSonTable.setFatherTableName(sonTableName);
					}
				} catch ( Exception e) {
					e.printStackTrace();
				}
		}
		return fatherSonTable;
	}
	
	public static String getFatherTableNameKey(String tableName,String dbType)  {
		List<Class<? extends ATableNameAnalyzService>> tableNameAnalyzList = tableNameAnalyzMap.get(dbType);
		String fatherTableNameKey = null;
		for(int i=0;i<tableNameAnalyzList.size();i++){
				try {
					ATableNameAnalyzService tnas = tableNameAnalyzList.get(i).newInstance();
					fatherTableNameKey = tnas.getFatherTableNamePrefix(tableName);
					if(null != fatherTableNameKey){
						break;
					}
					if(i == tableNameAnalyzList.size()-1){//如果最后一次还没有break 则证明这个不符合规则，因此作为普通类处理
						fatherTableNameKey = tableName;
					}
				} catch (Exception e) {
					e.printStackTrace();
				}
		}
		return fatherTableNameKey;
	}
	
	public static List<FatherSonTable> analyzTableNameByFather(String dbType,List<String> dataList,String tableName)  {
		List<Class<? extends ATableNameAnalyzService>> tableNameAnalyzList = tableNameAnalyzMap.get(dbType);
		List<FatherSonTable> list = null;
		for(int i=0;i<tableNameAnalyzList.size();i++){
				try {
					ATableNameAnalyzService tnas = tableNameAnalyzList.get(i).newInstance();
					list = tnas.analyzTableNameByFather(tableName, dataList);
					if(null != list){
						break;
					}
					if(i == tableNameAnalyzList.size()-1){//如果最后一次还没有break 则证明这个不符合规则，因此作为普通类处理
						list = new ArrayList<FatherSonTable>();
						FatherSonTable fatherSonTable = new FatherSonTable();
						fatherSonTable.setFatherTableName(tableName);
						list.add(fatherSonTable);
					}
				} catch (Exception e) {
					e.printStackTrace();
				}
		}
		return list;
	}
	
	public static void main(String[] args) throws Exception{
		List list = new ArrayList();
		list.add("A24003_BI_INT_ITEM_20171211");
		list.add("A24003_BI_INT_ITEM_20171212");
		String url = "jdbc:db2://localhost:50000/xli";
		String driver = "com.ibm.db2.jcc.DB2Driver";
		String user ="DB2ADMIN";
		String passwd = "qwe123";
		//Connection conn =	SqlConnBuilder.getConnection(url, driver, user, passwd);
		//TableNameAnalyzHandle.analyzTableName("DB2", list,conn,user);
	}
}
