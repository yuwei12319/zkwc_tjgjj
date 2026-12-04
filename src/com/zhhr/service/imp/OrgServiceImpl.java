package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import com.zhhr.entity.Users;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import com.core.utils.StringUtils;
import com.zhhr.dao.OrganizationMapper;
import com.zhhr.entity.Organization;
import com.zhhr.entity.Organization_bj;
import com.zhhr.service.OrgService;
import com.zhhr.service.UsersService;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.RetMessage;


@Service("orgService")
public class OrgServiceImpl implements OrgService{

	private static Logger logger = Logger.getLogger(OrgServiceImpl.class);
	@Resource
	public OrganizationMapper orgMapper;
	
	@Resource
	public UsersService usersService;
	//分页展示数据
	public List<Organization> getOrgPage(String type,String search) {
		search = search.toUpperCase(); 		
		return orgMapper.getOrgPage(type,search);
	}
	
	
	/**
	 * 北京银行接收安全认证组织机构更新方法
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 * 
		{
			"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
			"bimRemoteUser": "BIMadmin",
		"bimRemotePwd": "password",
		"bimOrgId": "0000011",
			"orgName": "集团信息中心-改",
		"dept_code": "000002", 
		......
		}
		2)启用，禁用报文示例：
		{
		"__ENABLE__":false,
		"bimOrgId":"001012010001",
		"bimRemotePwd":"abcd1234",
		"bimRemoteUser":"sdicoa",
		"bimRequestId":"9ce945f1a713476bacb75f015f4fafa9",
		"signature":"fc6ad6a5948886586357cef025220825"
		}
		
		成功:
		{
			"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "0",
			"message": "success"
		}
		失败：
		{
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "500",
			"message": "报错信息自定义"
		}
	 */
	public Organization OrgUpdateService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org){
		RetMessage retMessage = usersService.checkUser(bimRemotePwd,bimRemoteUser);
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			org.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			org.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return org;
		}
		try{
		int i = orgMapper.updateByPrimaryKeySelective(org);
		if(i>=1){
			logger.info("更新组织机构成功！");
			org.setResultCode("0");
			org.setMessage("success");
			return org;
		}else{
			logger.error("更新组织机构失败！");
			org.setResultCode("500");
			org.setMessage("更新组织机构失败！");
			return org;
		}
		}catch(Exception e){
			logger.error("更新组织机构失败！"+e.getMessage());
			org.setResultCode("501");
			org.setMessage("更新组织机构失败！"+e.getMessage());
			return org;
		}
	}
	
	/**
	 * 北京银行接收安全认证组织机构删除方法
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 * "bimOrgId ": "000011", 
		}
		成功:
		{
			"bimRequestId": "33928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "0",
			"message": "success"
		}
		失败：
		{	"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "500",
			"message": "报错信息自定义"
		}
	 */
	public Organization OrgDeleteService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org){
		RetMessage retMessage = usersService.checkUser(bimRemotePwd,bimRemoteUser);
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			org.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			org.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return org;
		}
		try{
			String orgId = org.getOrgId();
		int i = orgMapper.deleteByPrimaryKey(orgId);
		if(i>=1){
			logger.info("删除组织机构成功！");
			org.setResultCode("0");
			org.setMessage("success");
			return org;
		}else{
			logger.error("删除组织机构失败，组织机构不存在！");
			org.setResultCode("500");
			org.setMessage("删除组织机构失败，组织机构不存在！");
			return org;
		}
		}catch(Exception e){
			logger.error("删除组织机构失败！"+e.getMessage());
			org.setResultCode("501");
			org.setMessage("删除组织机构失败！"+e.getMessage());
			return org;
		}
	}
	
	/**
	 * 北京银行接收安全认证通过ID查询组织机构方法
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 * "bimOrgId": "000012", 
		}
		成功：
		{
			"organization": {
				"orgName": "信息中心应用处",
				"dept_code": "000001",
				"orgId": "000012"
			},
		"resultCode": "0",
			"message": "success",
			"bimRequestId": "55528d12ec8a4c1bb75283b8df71308d "
		}
		失败：
		{
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "500",
			"message": "报错信息自定义"
		}
	 */
	public Organization OrgSelectByIdService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org){
		RetMessage retMessage = usersService.checkUser(bimRemotePwd,bimRemoteUser);
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			org.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			org.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return org;
		}
		try{
			String orgId = org.getOrgId();
			Organization orgNew = orgMapper.selectByPrimaryKey(orgId);
		if(null != orgNew){
			logger.info("查询组织机构成功！");
			Organization_bj org_bj = new Organization_bj();
			org_bj.setDept_code(orgNew.getDeptCode());
			org_bj.setOrgId(orgNew.getOrgId());
			org_bj.setOrgName(orgNew.getOrgName());
			org_bj.setDESCRIPTION(orgNew.getDescription());
			org_bj.setATTRIBUTE1(orgNew.getAttribute1());
			org_bj.setATTRIBUTE2(orgNew.getAttribute2());
			org.setOrganization_bj(org_bj);
			org.setResultCode("0");
			org.setMessage("success");
			return org;
		}else{
			logger.error("查询组织机构失败！");
			org.setResultCode("500");
			org.setMessage("查询组织机构失败！");
			return org;
		}
		}catch(Exception e){
			logger.error("查询组织机构失败！"+e.getMessage());
			org.setResultCode("501");
			org.setMessage("查询组织机构失败！"+e.getMessage());
			return org;
		}
	}
	/**
	 * 北京银行接收安全认证组织机构查询所有方法
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 * 成功：
		{
			"resultCode": "0",
			"message": "success",
			"orgIdList": ["0000011", "0000012", "0000013"],
			"bimRequestId": "47f591ceca2c410a9fe092af05987f40"
		}
		失败：
		{
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "500",
			"message": "报错信息自定义"
		}
	 */
	public Organization OrgSelectAllService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org){
		RetMessage retMessage = usersService.checkUser(bimRemotePwd,bimRemoteUser);
		String UUID = UUIDUtil.getUUID();
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			org.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			org.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return org;
		}
		org.setOrgId(UUID);
		try{
		List<String> orgs = orgMapper.selectAllIds();
		if(null != orgs){
			logger.info("查询所有组织机构成功！");
			
			String[] strs = StringUtils.list2Srings(orgs);
			
			org.setOrgIdss(strs);
			org.setResultCode("0");
			org.setMessage("success");
			return org;
		}else{
			logger.error("查询所有组织机构失败！");
			org.setResultCode("500");
			org.setMessage("查询所有组织机构失败！");
			return org;
		}
		}catch(Exception e){
			logger.error("查询所有组织机构失败！"+e.getMessage());
			org.setResultCode("501");
			org.setMessage("查询所有组织机构失败！"+e.getMessage());
			return org;
		}
	}

	public Organization selectOrgByUser(Users user) {
		Organization org = orgMapper.selectByPrimaryKey(user.getCustomerName());
		if (org == null || org.getOrgName() ==null) {
			org.setResultCode("500");
			org.setMessage("该组织机构不存在！");
			return org;
		}
		return org;
	}

	/**
	 * 通过传入的orgId得到顶级父类
	 */
	public Organization selectParentOrgByUserId(String userId) {
		Organization organization = new Organization();
		Users users = usersService.selectByPrimaryKey(userId);
		if (users == null) {
			organization.setResultCode("500");
			organization.setMessage("该用户不存在！");
			return organization;
		}
		if (users.getCustomerName() == null) {
			organization.setResultCode("500");
			organization.setMessage("该组织机构不存在！");
			return organization;
		}
		organization = childOrganization(users.getCustomerName());
		return organization;
	}

	public Organization childOrganization(String orgId) {
		Organization org = orgMapper.selectByPrimaryKey(orgId);
		if (org == null) {
			Organization organization = new Organization();
			organization.setResultCode("500");
			organization.setMessage("该组织机构不存在！");
			return organization;
		}
		String deptCode = org.getDeptCode();
		List<Organization> organizationList = orgMapper.selectAllByOrgName();
		for (Organization organization : organizationList) {
			if (deptCode.equalsIgnoreCase(organization.getOrgId()) || orgId.equalsIgnoreCase(organization.getOrgId())) {
				return organization;
			}
		}
		return childOrganization(deptCode);
	}
	/**
	 * 接受总行传来的组织结构信息
	 * @param organizationList
	 * @return
	 */
	public int AcceptList(List<Organization> organizationList){
		List<Organization>  insterOrgList = new ArrayList();
		List<Organization>  updateOrgList = new ArrayList();
		// 查询全部组织机构信息
		List<Organization> orgList = orgMapper.selectAll();
		List<String> orgIdString = new ArrayList<>();
		for (Organization organization: orgList) {
			orgIdString.add(organization.getOrgId());
		}
		for (Organization organization: organizationList) {
			if(orgIdString.contains(organization.getOrgId())) {
				// 包含就更新
				organization.setLastUpdateDate(new Date());
				updateOrgList.add(organization);
			}  else {
				// 不包含就新增
				organization.setCreationDate(new Date());
				organization.setLastUpdateDate(new Date());
				insterOrgList.add(organization);
			}
		}
		logger.info("开始入库.................");
		if (!insterOrgList.isEmpty()) {
			orgMapper.insertBatch(insterOrgList);
		}
		if (!updateOrgList.isEmpty()) {
			orgMapper.updateBatchByOrgId(updateOrgList);
		}
		logger.info("入库完成.................");
		return 1;

	}
	
}
