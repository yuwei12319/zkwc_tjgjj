package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.UserbehaviorLog;

public interface UserbehaviorLogMapper {

	public  int insert(UserbehaviorLog record);
	public  List<UserbehaviorLog> selectByPage(@Param("startOperationTime")String startOperationTime,@Param("endOperationTime") String endOperationTime,@Param("loginUser")String loginUser,@Param("ipAddr")String ipAddr,@Param("pageParentname")String pageParentname,@Param("pageName")String pageName,@Param("operation")String operation);
}