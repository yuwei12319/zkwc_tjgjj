package com.zhhr.service.imp;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.DesensReportsMapper;
import com.zhhr.service.DesensReportsService;

@Service("desensReportsService")
public class DesensReportsServiceImpl implements DesensReportsService {
	
	@Resource
	private DesensReportsMapper desensReportsMapper;

	@Override
	public List<Map<String,Object>> getDesensTableProp(Map<String,Object> params) {
		return desensReportsMapper.getDesensTableProp(params);
	}
	
	@Override
	public List<Map<String,Object>> getSuccessAndFailureDesensTable(Map<String,Object> params) {
		return desensReportsMapper.getSuccessAndFailureDesensTable(params);
	}
	
	@Override
	public List<Map<String,Object>> getTableTaskDetailByUserId(Map<String,Object> params) {
		return desensReportsMapper.getTableTaskDetailByUserId(params);
	}

}
