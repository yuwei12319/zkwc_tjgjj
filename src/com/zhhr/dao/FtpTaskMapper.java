package com.zhhr.dao;

import java.util.Date;
import java.util.List;

import com.zhhr.entity.FtpTimedTask;
import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.FtpTask;
import com.zhhr.vo.ScanTaskBean;

public interface FtpTaskMapper {
    int deleteByPrimaryKey(String id);

    int deleteTimedByPrimaryKey(String id);

    int insert(FtpTask record);

    int insertSelective(FtpTask record);

    FtpTask selectByPrimaryKey(String id);

    FtpTimedTask selectFtpByPrimaryKey(String id);

    int updateByPrimaryKeySelective(FtpTask record);

    int updateByPrimaryKey(FtpTask record);

	List<FtpTask> queryListByPage(FtpTask task);

	List<FtpTimedTask> queryListByFtpPage(FtpTask task);

	void updateStatusAndDateByPrimaryKey(@Param("status") int status,@Param("startDate") Date startDate
			,@Param("endDate") Date endDate,@Param("id") String id);

	void updateFileCount(@Param("total") int total,@Param("success") int success,@Param("id") String id);
	
	void updateNullStartDateByPrimaryKey(@Param("id") String id);
	
	void updateNullEndDateByPrimaryKey(@Param("id") String id);
	
	void updateMessageByPrimaryKey(@Param("message") String message,@Param("id") String id);
	
	
	FtpTask selectByName(@Param("name") String name);
}