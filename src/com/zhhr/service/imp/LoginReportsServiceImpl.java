package com.zhhr.service.imp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.github.pagehelper.PageInfo;
import com.zhhr.dao.LoginReportsMapper;
import com.zhhr.service.LoginReportsService;
import com.zhhr.vo.TaskBean;

@Service("loginReportsService")
public class LoginReportsServiceImpl implements LoginReportsService {
	
	@Resource
	private LoginReportsMapper loginReportsMapper;

	@Override
	public List<Map<String,Object>> getUserOperation(Map<String,Object> params) {
		return loginReportsMapper.getUserOperation(params);
	}

	@Override
	public List<Map<String, Object>> getloginProportion(
			Map<String, Object> params) {
		return loginReportsMapper.getloginProportion(params);
	}

	@Override
	public PageInfo<Map<String,Object>> getTaskDetailByUserId(
			Map<String, Object> params) {
		List<Map<String,Object>> list = loginReportsMapper.getTaskDetailByUserId(params);
		PageInfo<Map<String,Object>> pageinfo = new PageInfo<Map<String,Object>>(list);
		//pageinfo.setTotal(loginReportsMapper.getTaskDetailTotal(params));
		return pageinfo;
	}

}
