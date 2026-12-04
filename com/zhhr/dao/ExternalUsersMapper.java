package com.zhhr.dao;

import com.zhhr.entity.ExternalUsers;

public interface ExternalUsersMapper {
    int insert(ExternalUsers record);

    int insertSelective(ExternalUsers record);
}