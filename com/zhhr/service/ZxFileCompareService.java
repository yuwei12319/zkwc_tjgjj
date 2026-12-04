package com.zhhr.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.zhhr.entity.TableTask;

public interface ZxFileCompareService {
	//中信银行获取文件任务
	public List<Map<String,String>> fileTask();	
	//中信银行获取脱敏文件名
	public List<TableTask> fileName(String taskId);	
	//中信银行文件比较
	public List<Map<String, List<LinkedHashMap <String, String>>>> zxFileCompare(String taskId,String fileName);
	//获取脱敏列最多的前5个文件
	public List<Map<String,String>> fileNameMax5(String taskId);
}
