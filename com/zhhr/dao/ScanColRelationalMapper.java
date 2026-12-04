package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.ScanColRelational;
import com.zhhr.entity.ScanResults;

public interface ScanColRelationalMapper {
    int deleteByPrimaryKey(String id);

    int insert(ScanColRelational record);

    int insertSelective(ScanColRelational record);

    ScanColRelational selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(ScanColRelational record);

    int updateByPrimaryKey(ScanColRelational record);
    List<Map<String,String>> getScanedColumnAndElementId(String scanTaskId);

	/**
	 * 根据scan_task_id删除
	 * @author LGW
	 * @date 2017-3-2 上午11:55:17
	 * @param scanTaskId
	 * @void
	 */
	void deleteByTaskId(String scanTaskId);
}