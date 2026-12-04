package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ZxFile;

public interface ZxFileMapper {
    int insert(ZxFile record);

    int insertSelective(ZxFile record);
    
    int deleteByTaskId(@Param("taskId") String taskId);

	/**
	 * @author lgw
	 * @date 2017-4-10 下午03:56:03
	 * @param taskId
	 * @return
	 * @List<ZxFile>
	 */
	List<ZxFile> selectByTaskId(String taskId);
    
	ZxFile selectByFileId(String fileId);	
}