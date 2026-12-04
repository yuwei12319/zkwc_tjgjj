package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.SourceUser;

public interface SourceUserService {

	public  List<String> queryUserIdAndSourceOrTargetId(String userId);
	public  int insertSelective(String[] sourceOrTargetIds,String userId);
	public int batchInsertSelective(String[] sourceOrTargetIds,String userId,String message);
}
