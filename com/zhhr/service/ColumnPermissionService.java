package com.zhhr.service;

import java.util.LinkedHashMap;
import java.util.List;

import com.zhhr.entity.ColumnPermission;


/**
 * 用户列名权限表:
主任务,表任务 列名显示列权限
 * @author Administrator
 *
 */
public interface ColumnPermissionService {
	
	//通过用户id 及权限类型获取列信息
	public List<ColumnPermission> getColumnPermissionsByUserIdAndPermissType(String userId,String permissType);

	public int saveColumnPermission(String ColumPersions,ColumnPermission columnPermission);
	
	public int deleteColumnPermission(ColumnPermission columnPermission);
	
	
}
