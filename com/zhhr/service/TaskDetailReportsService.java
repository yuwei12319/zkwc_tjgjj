package com.zhhr.service;

import java.io.ByteArrayOutputStream;
import java.util.Map;

import com.github.pagehelper.PageInfo;


public interface TaskDetailReportsService {
	
	//获取任务列表
	PageInfo<Map<String,Object>> getTaskPage(String enforceStartDate,
			String enforceEndDate, String userId);

	/**
	 * PDF
	 * @param ids
	 * @return
	 */
	ByteArrayOutputStream exportTaskDetailPdf(String[] ids);
	
}
