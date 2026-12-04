package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.github.pagehelper.PageInfo;

public interface ExportReportService {
	//导出Excel
	public PageInfo<Map<String, Object>> exportsExcel(StringBuffer title,Map<Integer, String> headers,
			Map<String,Object> param,String type);
	
	//导出pdf
	public PageInfo<Map<String, Object>> exportsPdf(StringBuffer title,Map<Integer, String> headers,
			Map<String,Object> param,String type);
}
