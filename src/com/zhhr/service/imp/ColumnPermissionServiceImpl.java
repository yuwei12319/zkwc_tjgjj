package com.zhhr.service.imp;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zhhr.dao.ColumnPermissionMapper;
import com.zhhr.entity.ColumnPermission;
import com.zhhr.service.ColumnPermissionService;
@Service("columnPermissionService")
public class ColumnPermissionServiceImpl implements ColumnPermissionService {
	Logger logger = Logger.getLogger(ColumnPermissionServiceImpl.class);
	@Resource
	private ColumnPermissionMapper columnPermissionMapper;
	@Override
	public List<ColumnPermission> getColumnPermissionsByUserIdAndPermissType(
			String userId, String permissType) {
		// TODO Auto-generated method stub
		
		ColumnPermission ColumnPermission = new ColumnPermission();
		ColumnPermission.setUserId(userId);
		ColumnPermission.setPermissionType(permissType);
		return columnPermissionMapper.selectListByColumnPermission(ColumnPermission);
	}
	
	@Override
	@Transactional
	public int saveColumnPermission(String ColumPersions,
			ColumnPermission columnPermission) {
		// TODO Auto-generated method stub
		
		logger.info("columnPermission.getUserId()==:"+columnPermission.getUserId()+"||columnPermission.getPermissionType()=:"+columnPermission.getPermissionType());
		
		columnPermissionMapper.deleteByUseridAndType(columnPermission.getUserId(), columnPermission.getPermissionType());
		
		if(null!=ColumPersions){
			
			String[] cols = ColumPersions.split(";");
			
			int l =0;
			
			for(String col:cols){
				
				if(null != col && !col.trim().equals("")){
					columnPermission.setPermissionId(UUID.randomUUID().toString());
					columnPermission.setCreationDate(new Date());
					columnPermission.setCreatedBy(columnPermission.getUserId());
					columnPermission.setColumnCode(col);
					l = l +columnPermissionMapper.insertSelective(columnPermission);	
				}
				
			}
			return l;
		}
		
		return 0;
	}
	
	
	@Override
	public int deleteColumnPermission(
			ColumnPermission columnPermission) {
		// TODO Auto-generated method stub
		
		return columnPermissionMapper.deleteByUseridAndType(columnPermission.getUserId(),columnPermission.getPermissionType());
	}
	
	
}
