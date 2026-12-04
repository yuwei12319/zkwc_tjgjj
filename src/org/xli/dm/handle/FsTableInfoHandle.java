package org.xli.dm.handle;

import java.util.ArrayList;
import java.util.List;

import org.xli.dm.model.FatherSonTable;
import org.xli.dm.model.FatherSonTable.ColumnInfo;
import org.xli.dm.service.FsTableInfoService;
import org.xli.mapper.FstableInfo;

public class FsTableInfoHandle {
	
	public static void checkDataInsertFsTable(String task_id,String user,List<FatherSonTable> dataList){
		if(dataList != null){
			List<FstableInfo> fstableInfos = checkDataList(task_id,user, dataList);
			FsTableInfoService.insertAll(task_id,user, fstableInfos);
		}
	}
	
	public static void checkFatherDataInsertFsTable(String task_id,String user,String fatherTableName,List<FatherSonTable> dataList){
		if(dataList != null){
			List<FstableInfo> fstableInfos = checkDataList(task_id, user,dataList);
			FsTableInfoService.insertByFatherTable(task_id, user, fatherTableName, fstableInfos);
		}
	}
	
	public static void checkSonDataInsertFsTable(String task_id,String user,String sonTableName,List<FatherSonTable> dataList){
		if(dataList != null){
			List<FstableInfo> fstableInfos = checkDataList(task_id,user, dataList);
			FsTableInfoService.insertBySonTable(task_id, user, sonTableName, fstableInfos);
		}
	}
	
	private static List<FstableInfo> checkDataList(String task_id,String user,List<FatherSonTable> dataList){
		List<FstableInfo> fstableInfos = new ArrayList<FstableInfo>();
		for(FatherSonTable fst:dataList){
			if(fst.getColumnInfos() !=null && fst.getColumnInfos().size()>0){//判断是否有不一致情况
				for(ColumnInfo columnInfo:fst.getColumnInfos()){
					if(columnInfo.getLackColumn() != null && columnInfo.getLackColumn().size() > 0){
						for(String cloumnName:columnInfo.getLackColumn()){
							FstableInfo fi = new FstableInfo();
							fi.setTaskId(task_id);
							fi.setUser(user);
							if(fst.getFatherTableName() != null){
								fi.setFtable(fst.getFatherTableName());
							}else if(fst.getFatherTableLab() != null){
								fi.setFtable(fst.getFatherTableLab());
							}else{
								fi.setFtable("检查时无父表");
							}
							fi.setRemark(columnInfo.getTableName()+"缺少"+cloumnName+"字段");
							fi.setStable(columnInfo.getTableName());
							fstableInfos.add(fi);
						}
					}
					if(columnInfo.getUnnecessaryColumn() != null && columnInfo.getUnnecessaryColumn().size() > 0){
						for(String cloumnName:columnInfo.getUnnecessaryColumn()){
							FstableInfo fi = new FstableInfo();
							fi.setTaskId(task_id);
							fi.setUser(user);
							if(fst.getFatherTableName() != null){
								fi.setFtable(fst.getFatherTableName());
							}else if(fst.getFatherTableLab() != null){
								fi.setFtable(fst.getFatherTableLab());
							}else{
								fi.setFtable("检查时无父表");
							}
							fi.setRemark(columnInfo.getTableName()+"多出"+cloumnName+"字段");
							fi.setStable(columnInfo.getTableName());
							fstableInfos.add(fi);
						}
					}
					if(columnInfo.getDiffColumn() != null && columnInfo.getDiffColumn().size() > 0){
						for(String cloumnName:columnInfo.getDiffColumn()){
							FstableInfo fi = new FstableInfo();
							fi.setTaskId(task_id);
							fi.setUser(user);
							if(fst.getFatherTableName() != null){
								fi.setFtable(fst.getFatherTableName());
							}else if(fst.getFatherTableLab() != null){
								fi.setFtable(fst.getFatherTableLab());
							}else{
								fi.setFtable("检查时无父表");
							}
							fi.setRemark(columnInfo.getTableName()+"的"+cloumnName+"字段与父表中相对字段数据类型不一致");
							fi.setStable(columnInfo.getTableName());
							fstableInfos.add(fi);
						}
					}
				}
			}
		}
		return fstableInfos;
	}

}
