package com.zhhr.service;

import java.util.List;

import com.zhhr.entity.UserbehaviorConfig;
import com.zhhr.entity.UserbehaviorLog;

public interface UserbehaviorService {
	public UserbehaviorConfig getUserbehConfByUrl(String pageUrl);
	public  List<UserbehaviorLog> selectByPage( String startOperationTime,String endOperationTime,String loginUser,String ipAddr,String pageParentname,String pageName,String operation);
    public int insertUserbehaviorLog(UserbehaviorLog  ublog);
}
