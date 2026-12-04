package com.zhhr.service;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.UsersSync;

import java.util.List;

public interface UsersSyncService {
    public PageInfo<UsersSync> selectAllInfo(Integer page, Integer rows);
}
