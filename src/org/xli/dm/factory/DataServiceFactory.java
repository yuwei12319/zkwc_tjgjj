package org.xli.dm.factory;

import java.util.HashMap;
import java.util.Map;

import org.xli.dm.Constant;
import org.xli.dm.service.IDataService;
import org.xli.dm.service.impl.Db2DataServiceImpl;
import org.xli.dm.service.impl.GBaseDataServiceImpl;
import org.xli.dm.service.impl.HiveDataServiceImpl;

public class DataServiceFactory {
	
	private static Map<String,IDataService> dataServiceMap = new HashMap<String,IDataService>();
	static{
		dataServiceMap.put(Constant.DBTYPE_DB2, new Db2DataServiceImpl());
		dataServiceMap.put(Constant.DBTYPE_GBASE, new GBaseDataServiceImpl());
		dataServiceMap.put(Constant.DBTYPE_HIVE, new HiveDataServiceImpl());
	}
	
	public static IDataService getIDataService(String dbtype){
		return dataServiceMap.get(dbtype);
	}

}
