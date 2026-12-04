package org.xli.dm.handle;

import java.util.ArrayList;
import java.util.List;

import org.xli.dm.Constant;
import org.xli.dm.model.FatherSonTable;

import com.zhhr.entity.ScanTable;

public class ScanTableHandle {

	public static List<ScanTable> convertScanTable(List<FatherSonTable> dataList){
		List<ScanTable> list = new ArrayList<ScanTable>();
		if(dataList != null){
			for(FatherSonTable fatherSonTable :dataList){
				ScanTable scanTable = new ScanTable();
				scanTable.setSubTableName(fatherSonTable.getDefaultTableName());
				scanTable.setTableSame(fatherSonTable.getColumnInfos() == null || fatherSonTable.getColumnInfos().size() == 0);
					/**
					 * 表类型:
					 * 有主表MAIN,  有子，有父
					 * 无主表SUB, 有子 无父
					 * 普通表COMMON 无子
					 */
				if(fatherSonTable.getFatherTableName() != null && fatherSonTable.getSonTableName() != null ){
					scanTable.setMainTableName(fatherSonTable.getFatherTableName());
					scanTable.setTableType(Constant.TABLETYPE_MAIN);
				}else if(fatherSonTable.getFatherTableName() == null && fatherSonTable.getSonTableName() != null){
					scanTable.setMainTableName(fatherSonTable.getFatherTableLab());
					scanTable.setTableType(Constant.TABLETYPE_SUB);
				}else if(fatherSonTable.getSonTableName() == null){
					scanTable.setMainTableName(fatherSonTable.getFatherTableName());
					scanTable.setTableType(Constant.TABLETYPE_COMMON);
				}
				list.add(scanTable);
			}
		}else{
			 list = null;
		}
		return list;
	}
}
