package com.zhhr.service.imp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.github.pagehelper.PageInfo;
import com.zhhr.dao.MethodReportsMapper;
import com.zhhr.service.MethodReportsService;

@Service("methodReportsService")
public class MethodReportsServiceImpl implements MethodReportsService {
	
	@Resource
	private MethodReportsMapper methodReportsMapper;

	@Override
	public List<Map<String,Object>> getTemplateProportion(Map<String,Object> params) {
		return methodReportsMapper.getTemplateProportion(params);
	}
	
	@Override
	public List<Map<String,Object>> getMethodStatistics(Map<String,Object> params) {
		return methodReportsMapper.getMethodStatistics(params);
	}
	
	@Override
	public PageInfo<Map<String,Object>> getMethodUsedStatistics(Map<String,Object> params) {
		List<Map<String,Object>> list = methodReportsMapper.getMethodUsedStatistics(params);
		PageInfo<Map<String,Object>> pageinfo = new PageInfo<Map<String,Object>>(list);
		return pageinfo;
	}

	@Override
	public List<Map<String,Object>> getMinGanStatistics(Map<String,Object> params) {
		System.out.println("startDate==:"+params.get("startDate"));
		System.out.println("endDate==:"+params.get("endDate"));

	//	=:2023-09-04|=:2023-09-12
		return methodReportsMapper.getMinGanStatistics(params);
	}


}
