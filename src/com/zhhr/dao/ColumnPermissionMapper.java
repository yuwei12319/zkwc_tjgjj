package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ColumnPermission;

public interface ColumnPermissionMapper {
    int deleteByPrimaryKey(String permissionId);

    int insert(ColumnPermission record);

    int insertSelective(ColumnPermission record);

    ColumnPermission selectByPrimaryKey(String permissionId);

    int updateByPrimaryKeySelective(ColumnPermission record);

    int updateByPrimaryKey(ColumnPermission record);
    
    List<ColumnPermission> selectListByColumnPermission(ColumnPermission ColumnPermission);
    
    int updateNullEndDate(@Param("checkoutTaskId")String checkoutTaskId);
    
    int deleteByUseridAndType(@Param("userId")String userId,@Param("permissionType")String permissionType);
    
}