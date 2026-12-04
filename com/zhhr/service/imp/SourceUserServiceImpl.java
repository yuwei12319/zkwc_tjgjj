package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.SourceUserMapper;
import com.zhhr.entity.SourceUser;
import com.zhhr.service.SourceUserService;
import com.zhhr.util.UUIDUtil;
@Service("sourceUserService")
public class SourceUserServiceImpl implements SourceUserService {
	@Resource
	private SourceUserMapper sourceUserMapper;
	@Override
	/**
	 * 循环插入 
	 * 这个方法不好
	 */
	public int insertSelective(String[] sourceOrTargetIds,String userId) {
		if(sourceOrTargetIds.length>0){
			for(int i=0;i<sourceOrTargetIds.length;i++){
				SourceUser su = new SourceUser();
				su.setSourceUserId(UUIDUtil.getUUID().toString());
				su.setUserId(userId);
				su.setSourceTargetId(sourceOrTargetIds[i]);
				su.setCopy("N");
				su.setCreationDate(new Date());
				su.setCreatedBy("1");
				sourceUserMapper.insertSelective(su);
			}
			return sourceOrTargetIds.length;
		}else{
			return 0;
		}
		
		
	}
	/**
	 * 批量插入
	 * 
	 */
	public int batchInsertSelective(String[] sourceOrTargetIds,String userId,String message){
		int t= 0;
		sourceUserMapper.batchDeleteRecoders(userId);
		if(sourceOrTargetIds==null){
			return t;
		}
		List<SourceUser> sourceUserList = new ArrayList<SourceUser>();
		
		for(int i=0;i<sourceOrTargetIds.length;i++){
			
				SourceUser su = new SourceUser();
				su.setSourceUserId(UUIDUtil.getUUID().toString());
				su.setUserId(userId);
				su.setSourceTargetId(sourceOrTargetIds[i]);
				su.setCopy("N");
				su.setCreationDate(new Date());
				su.setCreatedBy("1");
				su.setDescription(message);
				sourceUserList.add(su);
				
				su =null;
			}
		
		if(sourceUserList.size()<1){
			return t;
		}else{
		    t = sourceUserMapper.batchInsertSelective(sourceUserList);
			
			return t;
		}
		
	}
	@Override
	public List<String> queryUserIdAndSourceOrTargetId(String userId) {
		
		return sourceUserMapper.queryUserIdAndSourceOrTargetId(userId);
	}

	
}
