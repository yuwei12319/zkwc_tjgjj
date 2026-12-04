package org.xli.dm.handle;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

import org.xli.dm.Constant;
import org.xli.dm.factory.DataServiceFactory;
import org.xli.dm.model.Column;
import org.xli.dm.model.FatherSonTable;
import org.xli.dm.service.CheckTableService;

public class CheckTableHandle {
	
	public static List<FatherSonTable> checkTable(String dbType,List<FatherSonTable> dataList,Connection conn,String user){
		List<FatherSonTable> list = new ArrayList<FatherSonTable>(dataList);
		if(dataList == null){
			return null;
		}
		for(FatherSonTable fatherSonTable:dataList){
			try{
				if(fatherSonTable.getSonTableName() != null && fatherSonTable.getSonTableName().size()>0){//判断是否存在子表
					fatherSonTable = CheckTableService.sort4Son(fatherSonTable);//子表排序
					List<Column> fcList = null;
					if(fatherSonTable.getFatherTableName() == null){//无父有子
						if(Constant.getSystemParameter().isExamineCount()){//是否需要校验数据
							int count = DataServiceFactory.getIDataService(dbType).queryTableDataCount(conn,user, fatherSonTable.getSonTableName().get(0));
							if(count > 0){//最新子表有数据，continue
								fatherSonTable.setDefaultTableName(fatherSonTable.getSonTableName().get(0));
								continue;
							}else{//最新子表没有数据，获取最新子表的表结构
								fcList = DateHandle.getTableColumnsByTable(dbType, user, conn, fatherSonTable.getSonTableName().get(0));
							}
						}else{
							fatherSonTable.setDefaultTableName(fatherSonTable.getSonTableName().get(0));
							continue;
						}
					}else{//有父有子 获取父表表结构
						fcList = DateHandle.getTableColumnsByTable(dbType, user, conn, fatherSonTable.getFatherTableName());
					}
					for(int i=0;i<fatherSonTable.getSonTableName().size();i++){
						//检查列信息，记录异常信息
						boolean checkColumnFlag = ColumnCompareHandle.checkColumn(dbType,conn,user,fatherSonTable,fcList,i);
						if(checkColumnFlag){//无列信息异常
							if(Constant.getSystemParameter().isExamineCount()){//是否需要校验数据
								int count = DataServiceFactory.getIDataService(dbType).queryTableDataCount(conn,user, fatherSonTable.getSonTableName().get(i));
								//如果有数据，则break
								if(count > 0){
									fatherSonTable.setDefaultTableName(fatherSonTable.getSonTableName().get(i));
									break;
								}
							}else{
								fatherSonTable.setDefaultTableName(fatherSonTable.getSonTableName().get(i));
								break;
							}
						}else{//有列信息异常，则break 返回值时 去掉此套父子表
							list.remove(fatherSonTable);
							break;
						}
					}
				}
			}catch(Exception e){
				e.printStackTrace();
			}
		}
		return list;
	}

}
