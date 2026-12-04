package com.zhhr.dao;

import com.zhhr.entity.Attachment;

public interface AttachmentMapper {
    int deleteByPrimaryKey(Integer sno);

    int insert(Attachment record);

    int insertSelective(Attachment record);

    Attachment selectByPrimaryKey(Integer sno);
    
    Attachment selectByNotifyId(Integer id);
    

    int updateByPrimaryKeySelective(Attachment record);

    int updateByPrimaryKey(Attachment record);
}