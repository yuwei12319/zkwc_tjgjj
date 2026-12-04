package com.zhhr.dao;

import com.zhhr.entity.ABasProinfo;
import com.zhhr.entity.TimingFileInDatabaseRecord;

import java.util.List;

public interface TimingFileInDatabaseRecordMapper {


	int insert(TimingFileInDatabaseRecord record);


	TimingFileInDatabaseRecord selectByPrimaryKey(String id);

	TimingFileInDatabaseRecord selectByExecuteDate(String executeDate);

	List<TimingFileInDatabaseRecord> selectExecuteTask(Integer number);


	int updateByPrimaryKey(TimingFileInDatabaseRecord record);


	
	

}