package com.zhhr.service;

import java.util.LinkedHashMap;
import java.util.List;

import com.zhhr.entity.SourceTargetDef;
import com.zhhr.vo.DataManager;
import com.zhhr.vo.DataUserManager;
import com.zhhr.vo.TableStructure;
import com.zhhr.vo.TableUserManager;

public interface DataManagerService {
	
	public List<SourceTargetDef>getDabaseSourceTarget(String userId);
	
	public List<DataManager>getDataManager(List<SourceTargetDef> stdList,String conditions);
	
	public List<DataUserManager>getDataUser(String sourceTargetId);
	
	public List<TableUserManager> getDataTable(String sourceTargetId,String userName); 
	
	public List<TableStructure> getTableStructure(String sourceTargetId,String tableName,String tableUser);
	
	public List<LinkedHashMap<String, String>> getTableSample(String sourceTargetId,String tableName,String tableUser);
}
