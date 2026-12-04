/**
 * 
 */
package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;

import com.zhhr.dao.VersionMapper;
import com.zhhr.entity.Version;
import com.zhhr.service.VersionService;
import com.zhhr.util.UUIDUtil;

/**
 * 版本信息
 * @author lgw
 * @date 2017-3-6 上午10:34:59
 */
@Service("versionService")
public class VersionServiceImpl implements VersionService {

	@Resource
	private VersionMapper versionMapper;
	/**
	 * 获取详细版本信息
	 */
	@Override
	public List<Version> getVersionMessage() {
		
		return versionMapper.selectAll();
	}
	/**
	 * lgw 添加 
	 * 保存版本信息
	 */
	@Override
	public boolean saveVersionMessage(HttpServletRequest request,String userId) {

		try {
			List<Version> list = new ArrayList<Version>();
			String name = request.getParameter("name");
			List<Version> versionList = versionMapper.selectByName(name);
			boolean flag = false;
			Date lastUpdateDate = null;
			Date creationDate = null;
			if(versionList != null && versionList.size()>0){
				lastUpdateDate = versionList.get(0).getLastUpdateDate();
				creationDate = versionList.get(0).getCreationDate();
				versionMapper.deleteByName(name);
				flag = true;
			}
			
			String[] functionals = request.getParameterValues("functional");
			String[] descriptions = request.getParameterValues("description");
			if((functionals != null && functionals.length>0) &&(descriptions!= null && descriptions.length>0) ){
				for(int i=0;i<functionals.length;i++){
					Version version = new Version();
					version.setId(UUIDUtil.getUUID());
					version.setName(name);
					version.setFunctional(functionals[i]);
					version.setDescription(descriptions[i]);
					version.setCreatedBy(userId);
					if(flag){
						version.setCreationDate(lastUpdateDate);
						version.setLastUpdateDate(creationDate);
					}else{
						version.setCreationDate(new Date());
						version.setLastUpdateDate(new Date());
					}
					list.add(version);
				}
				versionMapper.insertAll(list);
			}
			return true;
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}
	
	}
	/** 
	 * 编辑版本信息
	 */
	@Override
	public List<Version> getVersionMsgByName(String name) {

		try {
			List<Version> versionList = versionMapper.selectByName(name);
			return versionList;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	
}
