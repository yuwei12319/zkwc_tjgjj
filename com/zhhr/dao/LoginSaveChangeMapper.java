package com.zhhr.dao;

import java.util.Map;

import com.zhhr.entity.LoginSaveChange;

public interface LoginSaveChangeMapper {
     int insertSelective(LoginSaveChange record);

	LoginSaveChange selectByName(String name);

	int updateByName(Map<String,Object> parameters);

	void deleteByName(String name);
}
