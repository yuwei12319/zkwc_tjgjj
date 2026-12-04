package com.zhhr.service.imp;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.dao.UsersSyncMapper;
import com.zhhr.entity.UsersSync;
import com.zhhr.service.UsersSyncService;
import com.zhhr.vo.UserAndGroup;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
@Service("UsersSyncService")
public class UsersSyncServiceImpl implements UsersSyncService {
    private static Logger logger = Logger.getLogger(UsersSyncServiceImpl.class);
    @Resource
    private UsersSyncMapper usersSyncMapper;

    @Override
    public PageInfo<UsersSync> selectAllInfo(Integer page, Integer rows) {
        PageHelper.startPage(page, rows);
        List<UsersSync> list =  usersSyncMapper.selectAllInfo();

        PageInfo<UsersSync> pi = new PageInfo<UsersSync>(list);
        return pi;
    }
}
