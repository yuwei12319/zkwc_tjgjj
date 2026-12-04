package com.zhhr.dao;

import java.util.Map;

import org.apache.ibatis.annotations.Param;
import org.xli.mapper.FstableInfo;

public interface FstableinfoMapper {
	
	FstableInfo findbyid(@Param("id")String id);
	int delete(Map map);
	
	int insert(FstableInfo fstableInfo);
	
	int getCount(@Param("taskId")String taskId);
	
}