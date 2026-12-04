package com.zhhr.service.imp;

import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.UserbehaviorConfigMapper;
import com.zhhr.dao.UserbehaviorLogMapper;
import com.zhhr.entity.UserbehaviorConfig;
import com.zhhr.entity.UserbehaviorLog;
import com.zhhr.service.UserbehaviorService;

@Service("userbehaviorService")
public class UserbehaviorServiceImpl implements UserbehaviorService{
	@Resource
	private UserbehaviorLogMapper logMapper;
	@Resource
	private UserbehaviorConfigMapper configMapper;
	@Override
	public UserbehaviorConfig getUserbehConfByUrl(String pageUrl) {
		return configMapper.selectByPrimaryKey(pageUrl);
	}

	@Override
	public List<UserbehaviorLog> selectByPage(
			String startOperationTime, String endOperationTime,String loginUser,String ipAddr,String pageParentname,String pageName,String operation) {
		// TODO Auto-generated method stub
		return logMapper.selectByPage(startOperationTime,endOperationTime,loginUser,ipAddr,pageParentname,pageName,operation);
	}

	@Override
	public int insertUserbehaviorLog(UserbehaviorLog ublog) {
		// TODO Auto-generated method stub
		return logMapper.insert(ublog);
	}


}
