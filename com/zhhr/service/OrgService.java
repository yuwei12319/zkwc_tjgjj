package com.zhhr.service;

import java.util.List;
import com.zhhr.entity.Organization;
import com.zhhr.entity.Users;

public interface OrgService {
	//展示数据
	public List<Organization> getOrgPage(String type,String search);
	/**
	 *安全认证组织机构更新
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @param org
	 * @return
	 */
	public Organization OrgUpdateService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org);
	
	public Organization OrgDeleteService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org);
	
	public Organization OrgSelectByIdService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org);
	
	public Organization OrgSelectAllService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org);

	/**
	 * 通过传入的userId得到顶级分行父类
	 * @param userId
	 * @return
	 */
	public Organization selectParentOrgByUserId(String userId);

	/**
	 * 通过传入的user得到组织机构
	 * @param user
	 * @return
	 */
	public Organization selectOrgByUser(Users user);

	/**
	 * 接受总行传来的组织结构信息
	 * @param organizationList
	 * @return
	 */
	public int AcceptList(List<Organization> organizationList);


}
