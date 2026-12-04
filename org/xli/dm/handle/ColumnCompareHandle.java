package org.xli.dm.handle;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

import org.xli.dm.model.Column;
import org.xli.dm.model.FatherSonTable;
import org.xli.dm.model.FatherSonTable.ColumnInfo;

public class ColumnCompareHandle {
	
	/**
	 * 如果列信息由不一致的情况则返回空，但是不会讲dataList置空
	 * @param dbtype
	 * @param con
	 * @param tableOwner
	 * @param dataList 
	 * @return
	 */
	public static List<FatherSonTable> columnCompare(String dbtype,Connection con,String tableOwner,List<FatherSonTable> dataList){
		List<FatherSonTable> list = new ArrayList<FatherSonTable>(dataList);
		if(dataList == null){
			return null;
		}
		for(FatherSonTable fatherSonTable:dataList){//遍历源数据
			if(fatherSonTable.getSonTableName() != null && fatherSonTable.getSonTableName().size()>0){//有子表信息
				List<Column> fcList = null;
				if(fatherSonTable.getFatherTableName() != null){//有父取父
					fcList = DateHandle.getTableColumnsByTable(dbtype, tableOwner, con, fatherSonTable.getFatherTableName());
				}else{//无父取默认
					fcList = DateHandle.getTableColumnsByTable(dbtype, tableOwner, con, fatherSonTable.getDefaultTableName());
				}
				for(String sonTable:fatherSonTable.getSonTableName()){
					ColumnInfo columnInfo = checkColumn(dbtype, con, tableOwner, fcList, sonTable);
					if(columnInfo.getLackColumn().size() > 0 || columnInfo.getUnnecessaryColumn().size() >0|| columnInfo.getDiffColumn().size() >0){
						fatherSonTable.addColumnInfo(columnInfo);
						list .remove(fatherSonTable);//如果有列信息不一致的情况，则返回结果中去掉此父类集合
						break;
					}
				}
			}
		}
		return list;
	}
	
	private static ColumnInfo checkColumn(String dbtype,Connection con,String tableOwner,List<Column> fcList,String sonTable){
		ColumnInfo columnInfo = new ColumnInfo();
		//遍历某子类
		List<Column> fcListTemp  = new ArrayList<Column>(fcList);
		List<Column> scList = DateHandle.getTableColumnsByTable(dbtype, tableOwner, con, sonTable);
		for(int csCount=0;csCount<scList.size();csCount++){//对比列信息 遍历子表列信息
			Column sc = scList.get(csCount);
			if(fcListTemp.contains(sc)){
				fcListTemp.remove(sc);
				scList.remove(sc);
				csCount--;
			}
			if(csCount == scList.size()-1){//子表列已经循环完毕
				columnInfo.setTableName(sonTable);
				if(fcListTemp.size()>0){//相比于父表少列
					for(Column column:fcListTemp){
						columnInfo.addLackColumn(column.getName());
					}
				}
				List<String> addLackColumn = columnInfo.getLackColumn();
				if(scList.size()>0){//相比于父表多列
					for(Column column:scList){
						if(addLackColumn.contains(column.getName())){//如果列名在两个地方都存在，则证明数据类型不一致
							addLackColumn.remove(column.getName());
							columnInfo.addDiffColumn(column.getName());
						}else{
							columnInfo.addUnnecessaryColumn(column.getName());
						}
					}
				}
				
			}
		}
		return columnInfo;
	} 

	/**
	 * true 无列信息异常 false有列信息异常
	 * @param dbtype
	 * @param con
	 * @param tableOwner
	 * @param data
	 * @param num
	 * @return
	 */
	public static boolean checkColumn(String dbtype,Connection con,String tableOwner,FatherSonTable data,List<Column> fcList,int num){
		//普通表和虚拟主表则默认列信息无异常
		if(data.getSonTableName() != null && data.getSonTableName().size()>0 ){//有子表 
			ColumnInfo columnInfo = checkColumn(dbtype, con, tableOwner, fcList, data.getSonTableName().get(num));
			if(columnInfo.getLackColumn().size() > 0 || columnInfo.getUnnecessaryColumn().size() >0|| columnInfo.getDiffColumn().size() >0){
				data.addColumnInfo(columnInfo);
				return false;//如果有列信息不一致的情况，则返回false
			}
		}
		return true;
	}
	
}
