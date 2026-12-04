package com.zhhr.service_cli.imp;

import java.io.FileInputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import Edms.CheckIp;

import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.SourceUserMapper;
import com.zhhr.dao.UserGroupRelationalMapper;
import com.zhhr.dao.UsersMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.SourceUser;
import com.zhhr.entity.UserGroupRelational;
import com.zhhr.entity.Users;
import com.zhhr.service_cli.ShellUsersService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.RetMessage;
import com.zhhr.vo.UserAndGroup;
@Service("shellUsersService")
public class ShellUsersServiceImpl implements ShellUsersService {
	
	private Logger logger = Logger.getLogger(ShellUsersServiceImpl.class);
	@Resource
	private UsersMapper usersMapper;
	@Resource
	private UserGroupRelationalMapper userGroupRelationalMapper;
	@Resource
	private SourceUserMapper sourceUserMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	
	public int[] deleteByPrimaryKey(String[] userId) {
		//要添加删除用户的同时删除用户和源与目标的关系表
		int[] userAndSourceCount = new int[2];
		userAndSourceCount[0] = sourceUserMapper.batchDeleteByUserId(userId);
		userAndSourceCount[1] =usersMapper.deleteByPrimaryKey(userId);
		return userAndSourceCount;
	}

	public Users getUser(String userName, String pwd) {

		 
		return usersMapper.getUser(userName, pwd);
	}

	public int insert(Users record) {
		 
		return 0;
	}

	public int insertSelective(Users record) {
		 
		return usersMapper.insertSelective(record);
	}

	public Users selectByPrimaryKey(String userId) {
		 Users u = usersMapper.selectByPrimaryKey(userId);
		 StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		  String pwd = null;
		try {
			pwd = stringEncrypter.decrypt(u.getUserPassword());
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		u.setUserPassword(pwd);
		 Map<String,String> map = userGroupRelationalMapper.queryUserGroupIdByUserId(userId);
		 if(null==map){
			 u.setAttribute1("free");
			 
		 }else{
			 u.setAttribute1(map.get("userGroupId")); 
			//String a =  u.getAttribute1(); 
		 }
		
		return  u;
	}

	public int updateByPrimaryKey(Users record) {
		StringEncrypter stringEncrypter = null;
		String pwd = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		
		try {
			pwd = stringEncrypter.encrypt(record.getUserPassword());
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		record.setUserPassword(pwd);
		 int num = usersMapper.updateByPrimaryKeySelective(record);
		return num;
	}
	/**
	 * 用户的更新，操作两张表，更新hd_users ,根据前端传递的不同用户组，对
	 *	hd_user_group_relational有三种不同的操作，
	 *1，如果选择不分配到组则执行删除关系表中的记录，
	 *2，如果是其它的，则分为两种情况，（1）如果存在则更新，（2）如果不存在则插入
	 */
	@Transactional
	public int updateByPrimaryKeySelective(Users record,String userGroupName) {
		record.setStartDate(new Date());
		if(record.getChangetemplate().equals("no")){
			record.setChangetemplate("N");
		}else{
			record.setChangetemplate("Y");
		}
		record.setCreationDate(new Date());
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		  String pwd = null;
		try {
			pwd = stringEncrypter.encrypt(record.getUserPassword());
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		if(userGroupName!=null){
		  record.setUserPassword(pwd);
		  UserGroupRelational userGroupRelational = new UserGroupRelational();
		  userGroupRelational.setUserGroupId(userGroupName);
		  userGroupRelational.setUserId(record.getUserId());
		  Map<String,String> map =userGroupRelationalMapper.queryUserGroupIdByUserId(record.getUserId());
		  if("free".equals(userGroupName)){
			  userGroupRelationalMapper.deleteByUserID(record.getUserId());
		  }else{
			  if(map==null){
				  userGroupRelational.setUserRelationalId(UUIDUtil.getUUID().toString());
				  userGroupRelational.setStatus("0");
				  userGroupRelationalMapper.insertSelective(userGroupRelational);
			  }else {
				  userGroupRelationalMapper.updateByUserIdSelective(userGroupRelational);
			  }
		  }
		}else{
			record.setUserPassword(pwd);
		}
		return usersMapper.updateByPrimaryKeySelective(record);
	}

	@Override
	public List<Users> queryAllUsers() {
		
		return usersMapper.queryAllUsers();
	}
	public PageInfo<UserAndGroup> queryByLike(Integer page,Integer rows,String keyword){

		PageHelper.startPage(page, rows);
		List<UserAndGroup> list =  usersMapper.queryByLike(keyword);
		
		PageInfo<UserAndGroup> pi = new PageInfo<UserAndGroup>(list);
		List<UserAndGroup> list1 = new ArrayList<UserAndGroup> ();
		
		for(UserAndGroup u:list){
			
			if("".equals(u.getUserGroupName())||null==u.getUserGroupName()){
				u.setUserGroupName("Not assigned group");
			}
			list1.add(u);
		}
		pi.setList(list1);
		return pi;
		
		//return  usersMapper.queryByLike(keyword);
	}

	@Override
	public List<Users> selectByPrimaryKeys(String[] userIds) {
		
		return usersMapper.selectByPrimaryKeys(userIds);
	}

	@Override
	public int insertSelective(Users user, String groupName) {
		//查询登陆户名称是否存在
		List<Users> users = usersMapper.queryAllUsers();
		List<String> usersName =new ArrayList<String> ();
		for(Users u : users){
			usersName.add(u.getUserLogin());
		}
		if(usersName.contains(user.getUserLogin())){
			return -1;
		}
		user.setUserId(UUIDUtil.getUUID().toString());
		user.setStartDate(new Date());
		
		user.setCreationDate(new Date());
		//0对否，1对是,缺省0
		if("".equals(user.getChangetemplate())||null==user.getChangetemplate()){
			user.setChangetemplate("N");
		}else{
			if(user.getChangetemplate().equals("no")){
				user.setChangetemplate("N");
			}else{
				user.setChangetemplate("Y");
			}
		}
		
		//user.setStatus("1");
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		  String pwd = null;
		try {
			pwd = stringEncrypter.encrypt(user.getUserPassword());
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		user.setUserPassword(pwd);
		int count = insertSelective(user);
		if(!"free".equals(groupName)&&!"".equals(groupName)){
			//临时用new
			UserGroupRelational ug = new UserGroupRelational();
			ug.setUserRelationalId(UUIDUtil.getUUID().toString());
			ug.setUserId(user.getUserId());
			ug.setUserGroupId(groupName);
			userGroupRelationalMapper.insertSelective(ug);
			
		}
		return count;
	}

	@Override
	public PageInfo<UserAndGroup> selectAllInfo(Integer page,Integer rows) {
		
		PageHelper.startPage(page, rows);
		List<UserAndGroup> list =  usersMapper.selectAllInfo();
		
		PageInfo<UserAndGroup> pi = new PageInfo<UserAndGroup>(list);
		List<UserAndGroup> list1 = new ArrayList<UserAndGroup> ();
		
		for(UserAndGroup u:list){
			
			if("".equals(u.getUserGroupName())||null==u.getUserGroupName()){
				u.setUserGroupName("Not assigned group");
			}
			
			list1.add(u);
		}
		pi.setList(list1);
		return pi;
		}

	@Override
	public Users selectAuthority(String userName,String pwd) {
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		 
		try {
			pwd = stringEncrypter.encrypt(pwd);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		  
			
		UsersMapper  usersMapper = (UsersMapper) SpringUtil.getBean("usersMapper");
		
		
	//	System.out.println("用户名:"+userName+"||密码:"+pwd);
		
		 Users user = usersMapper.getUser(userName, pwd);
		 
		List<UserAndGroup> list =usersMapper.selectAuthority(userName, pwd);
		Map<String,String> map = new HashMap<String,String>(); 
		int count =1;
		for(int i =0;i<list.size();i++){
			
			if(list.get(i).getMenuUrl()!=null&&!" ".equals(list.get(i).getMenuUrl())){
				
				map.put(list.get(i).getMenuUrl(), count+"");
				count++;
			}
		
		}
		if(user!=null){
			user.setMap(map);
		}
		
		return user;
	}
	
	String getDescrption(String userId,String type){
		String descrption = null;
		List<Users> sourceIdAndNameList = usersMapper.getSourceName(userId,type);
		if(sourceIdAndNameList.size()>0){
			descrption = sourceIdAndNameList.get(0).getDescription();
		}
		return descrption;
	}
	/**
	 * 根据用户id 查询在当前用户下的数据源 ，type是SOURCE 则查询未分配到
	 * 当前用户的源的id和名字，type是TARGET亦然
	 */

	@Override
	public List<Map<String,String>> getSourceName(String userId,String type) {
		List<Map<String,String>> idAndNameList  = new ArrayList<Map<String,String>>();
		List<Users> sourceIdAndNameList = usersMapper.getSourceName(userId,type);
		if(sourceIdAndNameList.size()>0){
			
			Map<String,String> map = new HashMap<String,String>();
			for(Users u :sourceIdAndNameList){
				map.put(u.getSourceTargetId(), u.getSourceOrTargetName());
			}
		    idAndNameList = DictUtil.mapToList(map);
		}
		
		return  idAndNameList  ;
	}
	/**
	 * 根据用户id 查询不在当前用户下的数据源 ，type是SOURCE 则查询未分配到
	 * 当前用户的源的id和名字，type是TARGET亦然
	 */
	@Override
	public List<Map<String, String>> getUnauthorizedSourceName(String userId, String type) {
		List<Map<String,String>> idAndNameList  = new ArrayList<Map<String,String>>();
		List<Users> sourceIdAndNameList =usersMapper.getUnauthorizedSourceName(userId, type);
		if(sourceIdAndNameList.size()>0){
			Map<String,String> map = new HashMap<String,String>();
			for(Users u :sourceIdAndNameList){
				map.put(u.getSourceTargetId(), u.getSourceOrTargetName());
			}
		    idAndNameList = DictUtil.mapToList(map);
		}
		
		return  idAndNameList  ;
		
	}

	/**
	 * @author zhangxiaoshan
	 * 2017-1-5
	 * 根据dao 层的查询结果组装数据返回给controller
	 * 复制授权页面初始化用的数据
	 */
	public JSONObject querySourceAndTargetByUserId(String userId) {
		JSONObject json = new JSONObject();
		List<SourceTargetDef> list =  sourceTargetDefMapper.querySourceAndTargetByUserId(userId);
		List<SourceTargetDef> sourceList = new LinkedList<SourceTargetDef>();
		List<SourceTargetDef> targetList = new LinkedList<SourceTargetDef>();
		for(SourceTargetDef s : list){
			//防止关系表中没有删除，但源和目标中的的记录已经删除，造成空实体，然后报空指针异常
			//前提要求删除目标和源的同事必须解除关系表。
			if(null==s){
				continue;
			}
			if(s.getBusinessType().equals("SOURCE")){
				sourceList.add(s);
			}else if(s.getBusinessType().equals("TARGET")){
				targetList.add(s);
			}else{
				logger.debug("新定义的BUSINESSTYPE");
			}
		}
		List<Map<String,String>> map = usersMapper.getUnAuthorityUser();
		Iterator<Map<String, String>> it = map.iterator();  
	    while(it.hasNext()){  
	        Map<String,String> m = (Map<String,String>)it.next();  
	        if(m.get("USER_ID").equals(userId)){
	        	it.remove();
			} 
	    }
		json.put("SOURCE", sourceList);
		json.put("targetList", targetList);
		json.put("map", map);
		sourceList = null;
		targetList = null;
		map = null;
		//	valueField:'USER_ID', 
		//	textField:'USER_LOGIN',
		return json ;
	}
	/**
	 * 用户授权源和目标的批量插入
	 * @param userIds
	 * @param currentUserId
	 * @return
	 */
	@Transactional
	public boolean saveAuthorityUser(String userIds,String currentUserId,String createBy){
		boolean isSuccess =false;
		if("".equals(userIds)||null==userIds){
			isSuccess = true;
		}else{
			List<Map<String, String>> map = usersMapper.querySourceAndTargetIdByUserId(currentUserId);
			if(map==null||map.size()<=0){
				isSuccess =true;
				return isSuccess;
			}
			userIds.substring(0, userIds.lastIndexOf(","));
			String [] userIdArray = userIds.split(",");
			List<SourceUser> list = sourceUserMapper.querySourceUserByUserId(userIdArray);
			
			sourceUserMapper.batchDeleteByUserId(userIdArray);
			for(int i=0;i<userIdArray.length;i++){
				l:
				for(int j =0;j<map.size();j++){
					for(int k=0;k<list.size();k++){
						if(list.get(k).getUserId().equals(userIdArray[i])&&list.get(k).getSourceTargetId().equals(map.get(j).get("sourceTargetId"))){
							continue l;
						}else{
							continue;
						}
					}
					SourceUser s = new SourceUser();
					s.setSourceUserId(UUIDUtil.getUUID().toString());
					s.setCreationDate(new Date());
					s.setCopy("Y");
					s.setCreatedBy(createBy);
					s.setCopySourceUserId(currentUserId);
					s.setDescription("复制"+currentUserId+"权限");
					s.setUserId(userIdArray[i]);
					s.setSourceTargetId(map.get(j).get("sourceTargetId"));
					list.add(s);
					s = null;
				}
			}
			sourceUserMapper.batchInsertSourceUser(list);
			
			isSuccess=true;
		}
		
		
		
		return isSuccess;
	}
	/**
	 * UsersService 的实现方法，获得源和目标库的id和name
	 */
	@Override
	
	public JSONObject getDataBaseIdAndName(String userId) {
		JSONObject json= new JSONObject();
		json.put("authSourceIdAndName", getSourceName(userId,"SOURCE"));
		json.put("authTargeteIdAndName", getSourceName(userId,"TARGET"));
		json.put("unAuthSourceIdAndName", getUnauthorizedSourceName(userId,"SOURCE"));
		json.put("unAuthTargetIdAndName", getUnauthorizedSourceName(userId,"TARGET"));
		json.put("getDescrption",getDescrption(userId,""));
		return json;
	}
	/**
	 * 校验用户名是否存在
	 * @param userName
	 * @return
	 */
	public JSONObject checkUserName(String userName){
		JSONObject json= new JSONObject();
		List<String> list =usersMapper.queryUserLoginName(userName);
		if(list==null||list.size()<=0){
			json.put("isExist", "NO");
		}else{
			json.put("isExist", "YES");
		}
		return json;
	}
	
	
	  public String verifyIpAddress()
	  {
	    String response = null;
	    String decrResponse = null;
	    String resultSet = null;
	    resultSet = "N";
	    try
	    {

	   // 	System.out.println("aa,aa".split(",")[4]);
	    	
	      String errStep = " while getting the HostIP";
	      String errCode = "SE-5689";

	      CheckIp checkIp = new CheckIp();
	      String licenseType = checkIp.getLicenseType();
	      String hostIp = null;

	      if ("IP".equals(licenseType)) {
	        hostIp = InetAddress.getLocalHost().getHostAddress();
	      } else {
	        InetAddress ip = InetAddress.getByName(InetAddress.getLocalHost().getHostName());
	        hostIp = ip.toString();
	        hostIp = hostIp.substring(hostIp.lastIndexOf("/") + 1);
	      }

	      SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd");

	      Date curdate = new Date();
	      String curdt = dateFormat.format(curdate);
	      StringEncrypter strEncrypt = new StringEncrypter("DES");

	      errStep = " while encrypting the Date and HostIP";
	      errCode = "SE-5690";

	      String enIpAddrDt = strEncrypt.encrypt(new StringBuilder().append(hostIp).append("`").append(curdt).toString());

	      response = checkIp.canWeConnect(enIpAddrDt);
	      decrResponse = strEncrypt.decrypt(response);

	      errStep = " while verifying IP address connectivity";
	      errCode = "SE-5691";

	      if (decrResponse.equalsIgnoreCase("Connect"))
	        resultSet = "Y";
	      else {
	        resultSet = "N";
	      }

	     // EDMSUtils.logMessages(this.uLogger, "UserActivitiesBean.java:verifyIpAddress()  Loading the Details Sucessfully", 2);
	    }
	    catch (Exception e)
	    {
	    //  EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("UserActivitiesBean.java:verifyIpAddress()  Exception while Validating the Server ... : ").append(e.toString()).toString(), e);
	        
	      e.printStackTrace();
	    }

	    return resultSet;
	  }

	@Override
	public void addLoginRecord(Users user) {
		try {
			Map<String,Object> parameters = new HashMap<String,Object>();
			String ipaddress = InetAddress.getLocalHost().getHostAddress();
			parameters.put("id", UUIDUtil.getUUID());
			parameters.put("userId", user.getUserId());
			parameters.put("ipAddress", ipaddress);
			parameters.put("time", new Date());
			usersMapper.addLoginRecord(parameters);
		} catch (UnknownHostException e) {
			e.printStackTrace();
		}
	}
/**
 * 根据登录名获取 用户的信息 
 * 
 */
	@Override
	public Users selectByUserLogin(String userLogin) {
		Users users = usersMapper.selectByUserLogin(userLogin);
		// TODO Auto-generated method stub
		StringEncrypter stringEncrypter = null;
		String pwd = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		
		try {
			
			pwd = stringEncrypter.decrypt(users.getUserPassword());
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		users.setUserPassword(pwd);
		return users;
	}

@Override
public String selectByUserName(String name) {
	return usersMapper.selectByUserName(name);
}


public RetMessage verifyUsers(String username,String password) {
	 RetMessage retMessage = new RetMessage();
	// Properties localProperties = null;
	// String username=null;
	// String password=null;
	 ShellUsersService usersService = null;
		Users user = null;
	 //String userInfoPro = "D:\\yuw_work\\Workspaces3\\CLI10\\src\\properties\\UserInfo.properties";
	// String userInfoPro = "./properties/UserInfo.properties";
	try{
	//	  localProperties = new Properties();
	//	localProperties.load(new FileInputStream(userInfoPro));
	//	username = localProperties.getProperty("username");
	//	password = localProperties.getProperty("password");
	//	System.out.println("用户名:"+username);
	//	System.out.println("登陆密码:"+password);
		usersService = new ShellUsersServiceImpl();
	
		try{
			String verifyIpAddress = usersService.verifyIpAddress();
			
			if("N".equals(verifyIpAddress)){
				retMessage.setRetCode("9999");
				retMessage.setRetMessage(" 检验失败: 超过试用期！");
				return retMessage;
			}
			
		}catch(Exception e){
			e.printStackTrace();
			retMessage.setRetCode("9999");
			retMessage.setRetMessage("登陆异常:"+e.getMessage());
			return retMessage;
		}
		
		
		password = LoginSecurityValiUtil.getDecrypt(password);
		
		
		
		 user = usersService.selectAuthority(username, password);
			
		if(null == user){
			retMessage.setRetCode("9999");
			retMessage.setRetMessage("登陆异常:用户名或者密码不存在!");
			return retMessage;
		}
		
		
	}catch(Exception e){
		e.printStackTrace();
		retMessage.setRetCode("9999");
		retMessage.setRetMessage("登陆异常:"+e.getMessage());
		return retMessage;
	}
	
	retMessage.setRetCode("0000");
	retMessage.setRetMessage("登陆成功!");
	retMessage.setUsers(user);
	
	return retMessage;
}



}
