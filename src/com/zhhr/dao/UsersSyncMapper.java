package com.zhhr.dao;

import com.zhhr.entity.UsersSync;

import java.util.List;

public interface UsersSyncMapper {
    List<UsersSync> selectAllInfo();
    int insert(UsersSync usersSync);
}
