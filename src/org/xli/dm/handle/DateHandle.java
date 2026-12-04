package org.xli.dm.handle;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.xli.dm.Constant;
import org.xli.dm.model.Column;
import org.xli.dm.service.IDataService;
import org.xli.dm.service.impl.Db2DataServiceImpl;
import org.xli.dm.service.impl.GBaseDataServiceImpl;
import org.xli.dm.service.impl.HiveDataServiceImpl;
import org.xli.dm.factory.DataServiceFactory;

public class DateHandle {
	
	public static List<String> getAllTableNameByUser(String dbtype,Connection con,String tableOwner){
		List<String>list = new ArrayList<String>();
		IDataService dataService = DataServiceFactory.getIDataService(dbtype);
		if(dataService != null){
			list = dataService.getAllTableNameByUser(tableOwner, con);
		}
		return list;
	}
	
	public static List<Column> getTableColumnsByTable(String dbtype,String user,Connection conn,String tableName){
		List<Column>list = new ArrayList<Column>();
		IDataService dataService = DataServiceFactory.getIDataService(dbtype);
		if(dataService != null){
			list = dataService.getTableColumnsByTable(user, conn, tableName);
		}
		return list;
	}
	
	public static List<String> getSonTableName(String dbtype,String user,Connection conn,String tableName){
		List<String>list = new ArrayList<String>();
		IDataService dataService = DataServiceFactory.getIDataService(dbtype);
		if(dataService != null){
			list = dataService.getSonTableName(user, conn, tableName);
		}
		return list;
	}

}
