package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.LoginSaveChangeMapper;
import com.zhhr.dao.UsersMapper;
import com.zhhr.entity.LoginSaveChange;
import com.zhhr.entity.Users;
import com.zhhr.service.LoginSaveChangeService;
import com.zhhr.util.UUIDUtil;

@Service("LoginSaveChangeService")
public class LoginSaveChangeServiceImpl implements  LoginSaveChangeService{
		
	private Logger logger = Logger.getLogger(LoginSaveChangeServiceImpl.class);
	@Resource
	private UsersMapper usersMapper;
	
	@Resource
	private   LoginSaveChangeMapper loginSaveChangeMapper;

	@Override
	public int insertSelective(LoginSaveChange record) {
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
	  String userName =   record.getChangeUserLogin();
	  String passwd= record.getChangeUserPassword();
		try {
			passwd = stringEncrypter.encrypt(passwd);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		if(record.getChangeUserId()==null){
		Users user=usersMapper.getUser(userName, passwd);
		record.setChangeUserId(user.getUserId());
		record.setChangeId(UUIDUtil.getUUID().toString());
		record.setChangeCreationDate(new Date());
		//user.setStatus("1");
		}
		
	
		record.setChangeId(UUIDUtil.getUUID().toString());
		record.setChangeCreationDate(new Date());
		  String pwd = null;
		try {
			pwd = stringEncrypter.encrypt(record.getChangeUserPassword());
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		record.setChangeUserPassword(pwd);
		int count =loginSaveChangeMapper.insertSelective(record);
	
		return count;
	}

	


	
	
}
