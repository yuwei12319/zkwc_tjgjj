package com.zhhr.dao;

import java.util.HashMap;
import java.util.List;

import com.zhhr.entity.FileParseEntity;

public interface FileParseEntityMapper {
    int deleteByPrimaryKey(String id);

    int insert(FileParseEntity record);

    int insertSelective(FileParseEntity record);

    FileParseEntity selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(FileParseEntity record);

    int updateByPrimaryKey(FileParseEntity record);
    
    List<FileParseEntity> queryFileParseEntityByCondition(HashMap<String, Object> paramMap);
    
    int deleteByBathId(String batchId); 
}