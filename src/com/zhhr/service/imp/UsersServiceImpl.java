package com.zhhr.service.imp;

import java.io.*;
import java.net.InetAddress;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

import javax.annotation.Resource;

import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.entity.Dictionary;
import com.zhhr.service.OrgService;
import net.sf.json.JSONObject;

import org.apache.commons.lang.ObjectUtils;
import org.apache.http.HttpResponse;
import org.apache.http.HttpStatus;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.log4j.Logger;
import org.codehaus.jackson.map.ObjectMapper;
import org.json.JSONArray;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import Edms.CheckIp;

import com.core.utils.ContantsUtils;
import com.core.utils.StringEncrypter;
import com.core.utils.StringUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.service.UsersService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.util.WebserviceGetUtil;
import com.zhhr.util.WebservicePostUtil;
import com.zhhr.vo.RetMessage;
import com.zhhr.vo.UserAndGroup;
@Service("usersService")
public class UsersServiceImpl implements UsersService {
	
	private static Logger logger = Logger.getLogger(UsersServiceImpl.class);
	@Resource
	private UsersMapper usersMapper;
	@Resource
	private UserGroupRelationalMapper userGroupRelationalMapper;
	@Resource
	private SourceUserMapper sourceUserMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	
	@Resource
	private ColumnPermissionMapper columnPermissionMapper;
	
	@Resource
	private OrganizationMapper organizationMapper;
	
	@Resource
	private NotifyMapper notifyMapper;
	
	@Resource
	private AttachmentMapper attachmentMapper;

	@Resource
	private UsersSyncMapper usersSyncMapper;

	@Resource
	private OrgService orgService;

	@Resource
	private DictionaryMapper dictionaryMapper;
	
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
		//密码留空表示不修改密码：仅当填写了新密码时才加密更新，
		//避免 encrypt(空) 抛 IllegalArgumentException 且把原密码覆盖为空
		if(record.getUserPassword()!=null && !"".equals(record.getUserPassword().trim())){
			try {
				pwd = stringEncrypter.encrypt(record.getUserPassword());
			} catch (EncryptionException e) {
				e.printStackTrace();
			}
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
	public String sendUsersList(String name, String url, String userId, String createdBy, Boolean flag) {
		logger.info("进入service。。。。。。。。。。。。。。。。。。。。");
		ExecutorService executor = Executors.newFixedThreadPool(10);
		List<Future<String>> futureList = new ArrayList();
		List<Dictionary> dictionaryList =new ArrayList<>();
		String result ="";
			// 根据org_id查询该分行下所有用户
			if (flag) {
				logger.info("进入service1。。。。。。。。。。。。。。。。。。。。");
				// 根据分行名称递归遍历该分行下所有ORG_ID
				if (name == null || name == "" || name.equalsIgnoreCase("--请选择--")) {
					// 查询字典配置的所有分行
					dictionaryList = dictionaryMapper.getdictByParentValue("branchAddress");

				} else {
					// 指定分行
					Dictionary d = new Dictionary();
					d.setCode(url);
					d.setName(name);
					dictionaryList.add(d);
				}
				// 一个分行一个线程去发送
				List<Organization> organizationList = organizationMapper.selectAll();
				logger.info("进入service2。。。。。。。。。。。。。。。。。。。。");
				for (Dictionary dictionary: dictionaryList) {
					String u ="http://" + dictionary.getCode() + "/hdm/sys/users/accept.do";
					List<Organization> parentsOrganization = organizationMapper.selectByOrgName(dictionary.getName());
					logger.info("进入service3。。。。。。。。。。。。。。。。。。。。");
					String finalName = dictionary.getName();
					String finalUrl = u;
					Future<String> future = executor.submit(new Callable<String>() {
						@Override
						public String call() throws Exception {
							logger.info("进入service4。。。。。。。。。。。。。。。。。。。。");
							List<Organization> resultList = new ArrayList<>();
							List<Users> list = new ArrayList<>();
							List<Users> updateList = new ArrayList<>();
							List<Organization> res = new ArrayList<>();
							for (Organization parentOrganization : parentsOrganization) {
								// 该分行所有的组织结构id
								res.add(parentOrganization);
								res.addAll(getChild(parentOrganization.getOrgId(), organizationList, resultList));
								// 得到对应组织结构id对应的全部用户
								List<String> organizationIdList = new ArrayList<>();
								for (Organization organization: res) {
									organizationIdList.add(organization.getOrgId());
								}
								list =  usersMapper.queryByCustomerName(organizationIdList);
								// 更新user增加组织机构信息
								Dictionary orgCode = dictionaryMapper.getDictByCode("orgCode");
								Dictionary dict = dictionaryMapper.getDictByNameAndParentID(orgCode.getId(),parentOrganization.getOrgName());
								for (Users user:list) {
									if (user.getAttribute3() == null || user.getAttribute4()== null || user.getAttribute4() == null) {
										if (dict!= null && dict.getCode() != null) {
											user.setAttribute3(dict.getCode());
										}
										user.setAttribute4(parentOrganization.getOrgName());
										user.setAttribute5(parentOrganization.getOrgId());
										user.setLastUpdateDate(new Date());
										updateList.add(user);
									}

								}
								if (updateList.size()>0) {
									usersMapper.updateBatchByUserLogin(updateList);
								}

							}
							// 向分行发送用户&&入库
							String re = postBranch(finalUrl, list, res, finalName, createdBy);
							return re;

						}
					});
					//futureList.add(future);

				}
				/*for (Future<String> future: futureList) {
					try {
						result = result+future.get()+"<br/>";
					} catch (InterruptedException | ExecutionException e) {
						e.printStackTrace();
						logger.error("同步分行失败:",e);
					}
				}*/
				result = "开始同步用户";
				return result;

			}
			if (!flag){
				List<Users> list = new ArrayList<>();
				List<Organization> organizationList = new ArrayList<>();
				// 根据userid查询用户
				Users users =  usersMapper.selectByPrimaryKey(userId);
				// 通过userid查询组织机构
				Organization organization = orgService.selectParentOrgByUserId(userId);

				// 总行的机构
				List<Dictionary> headOffice = dictionaryMapper.getdictByParentValue("headOffice");
				List<String> headOfficeList = new ArrayList<>();
				for (Dictionary dictionary : headOffice) {
					headOfficeList.add(dictionary.getName());
				}

				if (users.getAttribute4() != null) {
					name = users.getAttribute4();
					if (!headOfficeList.contains(name)) {
						// 通过分行名称查询字典中分行的url
						Dictionary branchAddress = dictionaryMapper.getDictByCode("branchAddress");
						Dictionary dictionary = dictionaryMapper.getDictByNameAndParentID(branchAddress.getId(), name);
						url = "http://" + dictionary.getCode()+ "/hdm/sys/users/accept.do";;
					} else {
						result = name +"属于总行！";
						return result;
					}


				} else {
					name = organization.getOrgName();
					if (!headOfficeList.contains(name)) {
						if (name == null ) {
							result = "该用户对应的组织机构不属于北京银行！";
							return result;
						}
						// 通过分行名称查询字典中分行的url
						Dictionary branchAddress = dictionaryMapper.getDictByCode("branchAddress");
						Dictionary dictionary = dictionaryMapper.getDictByNameAndParentID(branchAddress.getId(), name);
						if (dictionary == null ) {
							result = "字典中无"+ name +"信息！";
							return result;
						}
						url ="http://" +  dictionary.getCode()+ "/hdm/sys/users/accept.do";
					} else {
						result = name +"属于总行！";
						return result;
					}


				}
				list.add(users);
				organizationList.add(organization);
				// 向分行发送用户&&入库
				result = postBranch(url, list, organizationList, name, createdBy);
			}



		return result;
	}

	// 向分行发送用户
	public String postBranch(String url ,List<Users> list, List<Organization> res, String name, String createdBy) {
		String result = "";
		UsersSync usersSync = new UsersSync();
		try {
			HttpClient client = new DefaultHttpClient();
			HttpPost post = new HttpPost(url);
			post.addHeader("Content-type","application/json; charset=utf-8");
			post.setHeader("Accept", "application/json");
			UserAndOrganization userAndOrganization = new UserAndOrganization();
			userAndOrganization.setUsers(list);
			userAndOrganization.setOrganizations(res);
			ObjectMapper objectMapper = new ObjectMapper();
			String jsonStr = objectMapper.writeValueAsString(userAndOrganization);
			/*logger.info("开始发送信息" + jsonStr);*/
			StringEntity s = new StringEntity(jsonStr, Charset.forName("UTF-8"));
			post.setEntity(s);
			HttpResponse response = client.execute(post);
			InputStream in = response.getEntity().getContent();
			BufferedReader br = new BufferedReader(new InputStreamReader(in , "UTF-8"));
			StringBuilder strber = new StringBuilder();
			String line = null;
			while ((line=br.readLine()) != null) {
				strber.append(line);
			}
			in.close();
			// 返回消息
			String message = strber.toString();
			logger.info("message=" + message);
			// 增加用户同步表
			//int statusCode = response.getStatusLine().getStatusCode();
			org.json.JSONObject jsonObject = new org.json.JSONObject(message);
			String success = jsonObject.getString("success");

			if (success.equalsIgnoreCase("false")) {
				result = name+":服务器异常";

				usersSync.setUserSyncName(name);
				usersSync.setUserSyncUrl(url);
				usersSync.setSyncCount(0);
				usersSync.setStatus("2");
				if(message.length()>1024) {
					usersSync.setMessage(message.substring(0, 1024));
				} else {

					usersSync.setMessage(message);
				}
				usersSync.setCreatedBy(createdBy);
				usersSync.setCreationDate(new Date());
			} else {
				result = name+":发送用户成功";
				usersSync.setUserSyncName(name);
				usersSync.setUserSyncUrl(url);
				usersSync.setSyncCount(list.size());
				usersSync.setStatus("1");
				usersSync.setMessage(message);
				usersSync.setCreatedBy(createdBy);
				usersSync.setCreationDate(new Date());
			}
		} catch (Exception e) {
			e.printStackTrace();
			result = name+":发送用户失败";
			String m = e.getMessage();
			usersSync.setUserSyncName(name);
			usersSync.setUserSyncUrl(url);
			usersSync.setSyncCount(0);
			usersSync.setStatus("2");
			if(m.length()>1024) {
				usersSync.setMessage(m.substring(0, 1024));
			} else {
				usersSync.setMessage(m);
			}

			usersSync.setCreatedBy(createdBy);
			usersSync.setCreationDate(new Date());
		}
		usersSyncMapper.insert(usersSync);
		logger.info("更新历史记录成功：" + usersSync.toString());
		return result;
	}

	public List<Organization> getChild(String deptCode, List<Organization> rootList, List<Organization> resultList) {
		List<Organization> childList = new ArrayList<>();
		for (Organization organization : rootList) {
			if (organization.getDeptCode().equalsIgnoreCase(deptCode)) {
				childList.add(organization);
				resultList.add(organization);
			}

		}

 		for (Organization organization : childList) {
			getChild(organization.getOrgId(), rootList, resultList);

		}
		if(childList.size() == 0) {
			return resultList;
		}
		return resultList;
	}

	@Transactional
	public int AcceptList(List<Users> usersList) {
		List<Users> insterUsersList = new ArrayList();
		List<Users> updateUsersList = new ArrayList();
		//查询登陆户名称是否存在
		List<Users> users = usersMapper.queryAllUsers();
		List<String> UserLoginList =new ArrayList<String> ();
		for(Users u : users){
			UserLoginList.add(u.getUserLogin());
		}
		for (Users user : usersList) {
			if(UserLoginList.contains(user.getUserLogin())){
				// 包含就更新
				//user.setStartDate(new Date());
				user.setLastUpdateDate(new Date());
				updateUsersList.add(user);
			} else {
				// 不包含就新增
				user.setCreationDate(new Date());
				user.setLastUpdateDate(new Date());
				insterUsersList.add(user);
			}
		}
		logger.info("开始入库.................");
		if (!insterUsersList.isEmpty()) {
			usersMapper.insertBatch(insterUsersList);
		}
		if (!updateUsersList.isEmpty()) {
			usersMapper.updateBatchByUserLogin(updateUsersList);
		}
		logger.info("入库完成.................");
		return 1;
	}

	@Override
	public Users selectAuthority(String userName,String pwd) {
		StringEncrypter stringEncrypter = null;
		try {
			logger.info("userName:"+userName+"pwd:"+pwd);
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		 
		try {
			pwd = stringEncrypter.encrypt(pwd);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		  

		
		 Users user = usersMapper.getUser(userName, pwd);
		 
		List<UserAndGroup> list =usersMapper.selectAuthority(userName, pwd);
		Map<String,String> map = new HashMap<String,String>(); 
		int count =1;
		for(int i =0;i<list.size();i++){
			
			if(list.get(i).getMenuUrl()!=null&&!" ".equals(list.get(i).getMenuUrl())){
				
				map.put(list.get(i).getMenuUrl(), count+"");
//				logger.info(">>list.get("+i+").getMenuUrl()==:"+list.get(i).getMenuUrl());
				count++;
			}
		
		}
		if(user!=null){
			user.setMap(map);
		}else{
			return null;
		}
		
		
		

		
		Map taskColMap = new HashMap();//主任务列表MAP
		Map tableColMap = new HashMap();//表任务列表MAP
		
		
		ColumnPermission ColumnPermission = new ColumnPermission();
		ColumnPermission.setUserId(user.getUserId());
		ColumnPermission.setPermissionType("TASK");
		List<ColumnPermission> taskColumPermissionList = columnPermissionMapper.selectListByColumnPermission(ColumnPermission);
		
		
		ColumnPermission.setPermissionType("TABLE");
		List<ColumnPermission> tableColumPermissionList = columnPermissionMapper.selectListByColumnPermission(ColumnPermission);
		
		
		if(null != taskColumPermissionList && taskColumPermissionList.size()>=1){
			for(ColumnPermission columnPermission:taskColumPermissionList){
				taskColMap.put(columnPermission.getColumnCode(),columnPermission.getColumnCode());
			}
		}else{
			System.out.println("null == taskColumPermissionList");
			
			String[] userTaskCols = ContantsUtils.userTaskCols;
			for(String cols:userTaskCols){
				taskColMap.put(cols, cols);	
			}
			
			
		}
		
		if(null != tableColumPermissionList && tableColumPermissionList.size()>=1){
			for(ColumnPermission columnPermission:tableColumPermissionList){
				tableColMap.put(columnPermission.getColumnCode(),columnPermission.getColumnCode());
			}
		}else{
			System.out.println("null == tableColumPermissionList");
			String[] userTableCols = ContantsUtils.userTableCols;
			for(String cols:userTableCols){
				tableColMap.put(cols, cols);	
			}
			
		}
		
		
		user.setTaskColMap(taskColMap);
		user.setTableTaskColMap(tableColMap);
		
		return user;
	}
	
	@Override
	public Users selectAuthority(String userName) {
		
		 Users user = usersMapper.getUserByName(userName);
		 
		List<UserAndGroup> list =usersMapper.selectAuthorityByName(userName);
		Map<String,String> map = new HashMap<String,String>(); 
		int count =1;
		for(int i =0;i<list.size();i++){
			
			if(list.get(i).getMenuUrl()!=null&&!" ".equals(list.get(i).getMenuUrl())){
				
				map.put(list.get(i).getMenuUrl(), count+"");
				//logger.info(">>list.get("+i+").getMenuUrl()==:"+list.get(i).getMenuUrl());
				count++;
			}
		
		}
		if(user!=null){
			user.setMap(map);
		}else{
			return user;
		}
		
				Map taskColMap = new HashMap();//主任务列表MAP
				Map tableColMap = new HashMap();//表任务列表MAP
				
				ColumnPermission ColumnPermission = new ColumnPermission();
				ColumnPermission.setUserId(user.getUserId());
				ColumnPermission.setPermissionType("TASK");
				List<ColumnPermission> taskColumPermissionList = columnPermissionMapper.selectListByColumnPermission(ColumnPermission);
				
				ColumnPermission.setPermissionType("TABLE");
				List<ColumnPermission> tableColumPermissionList = columnPermissionMapper.selectListByColumnPermission(ColumnPermission);
				
				if(null != taskColumPermissionList && taskColumPermissionList.size()>=1){
					for(ColumnPermission columnPermission:taskColumPermissionList){
						taskColMap.put(columnPermission.getColumnCode(),columnPermission.getColumnCode());
					}
				}else{
					logger.info("null == taskColumPermissionList");
					
					String[] userTaskCols = ContantsUtils.userTaskCols;
					for(String cols:userTaskCols){
						taskColMap.put(cols, cols);	
					}
					
				}
				
				if(null != tableColumPermissionList && tableColumPermissionList.size()>=1){
					for(ColumnPermission columnPermission:tableColumPermissionList){
						tableColMap.put(columnPermission.getColumnCode(),columnPermission.getColumnCode());
					}
				}else{
					logger.info("null == tableColumPermissionList");
					String[] userTableCols = ContantsUtils.userTableCols;
					for(String cols:userTableCols){
						tableColMap.put(cols, cols);	
					}
					
				}
				
				user.setTaskColMap(taskColMap);
				user.setTableTaskColMap(tableColMap);
		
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
			//e.printStackTrace();
			pwd = users.getUserPassword();
		}
		users.setUserPassword(pwd);
		return users;
	}

	@Override
	public String selectByUserName(String name) {
		return usersMapper.selectByUserName(name);
	}
	
	public Users getUserByExternalUserName(String external_username){
		Users users = usersMapper.getUserByExternalUserName(external_username);
		return users;
	}
	@Override
	//LDAP
	public List<UserAndGroup> selectGroupByName(String userName){
		List<UserAndGroup> list =usersMapper.selectGroupByName(userName);
		return list;
	}
	
	/**
	 * 通过code获取安全认证用户信息
	 * @param code   页面跳转返回的
	 * @return
	 */
	public Users getBjUser(String code){
		
	//	String client_id="DMS";
	//	String client_secret ="c3665b045de94e2bb6bf94385213d4ae";
		
		//String client_id=ParamUtil.getParamValue("client_id");
		//String client_secret = ParamUtil.getParamValue("client_secret");
		String client_id=ParamUtil.getParamValue("client_id");
		String client_secret = ParamUtil.getParamValue("client_secret");
		//String client_id="oauthdemo";
		//String client_secret ="474efcb35eae46eea85d5b09f006a2ec";

    	String getBjuser = ParamUtil.getParamValue("getBjuser");
    
    	String gettokenLogin = ParamUtil.getParamValue("gettokenLogin");
		
		StringBuffer apiURL = new StringBuffer();
		apiURL.append(gettokenLogin);
		apiURL.append("?client_id="+client_id+"&");
    	apiURL.append("client_secret="+client_secret+"&code="+code+"&grant_type=authorization_code");
		
    	com.alibaba.fastjson.JSONObject json = WebservicePostUtil.sendWebService(apiURL.toString());
    	/*"access_token":"skiew234i3i4o6uy77b4k3b3v2j1vv53j"
		"expires_in":"1500",
	"refresh_token":"iewoer233422i34o2i34uio55iojhg6g"
	"uid":"xxxx"*/
   // 	System.out.println("errcode=:"+json.getString("errcode"));
    	
    	logger.info("errcode=:"+json.getString("errcode")+"|msg=:"+json.getString("msg"));
    	String access_token = json.getString("access_token");
    	
    	if(null == access_token || "".equals(access_token.trim())){//token获取失败！
    		logger.error("获取access_token失败errcode=:"+json.getString("errcode")+"|msg=:"+json.getString("msg"));
    		return null;
    	}

    	
    		
    		apiURL.setLength(0);
    		apiURL.append(getBjuser);
    		apiURL.append("?client_id="+client_id+"&access_token="+access_token);
    		
    		com.alibaba.fastjson.JSONObject	json2 = WebserviceGetUtil.sendWebService(apiURL.toString());
    		
    		logger.info("json2.toString()用户信息："+json2.toString());
    		
    		String loginName = json2.getString("loginName");
    		String displayName = json2.getString("displayName");
    		String mobile = json2.getString("mobile");
    		
    		String mail = json2.getString("mail");
    		
    		String uid = json2.getString("uid");
    		String orgNamePath = json2.getString("orgNamePath");
    		String birthDay = json2.getString("birthDay");
    		String updateDate = json2.getString("updateDate");
    		
    		String spRoleList = json2.getString("spRoleList");
    		
    		List<String> roles = StringUtils.getRoleList(spRoleList);
    		
    		logger.info("spRoleList=:"+spRoleList+"displayName=:"+displayName+"|loginName=:"+loginName+"|uid=:"+uid);
    		
    	//	if(null == loginName || "".equals(loginName)){
    		if(null == roles || roles.size()<=0){
    			logger.error("获取用户信息为null！");
    			return null;
    		}
    		
    		Users  Users = new Users();
    		
    		Users.setUserLogin(loginName);
    		Users.setUserName(displayName);
    		Users.setUserEmail(mail);
    		Users.setCustomerName(orgNamePath);
    		Users.setAttribute10(access_token);//
    		Users.setBj_roles(roles);
    		return Users;
        	
    		/**
    		 	{"uid":"000018","orgNamePath":"/北京银行（BOB）/北京银行/行领导/",
"orgCodePath":"/1/753674/24310/","loginInterceptFlagFour":0,"passwordModifyRequired":1,
"isPassRemind":0,"title":"true","loginInterceptFlagFive":0,"loginName":"000018",
"spNameList":["RAD","VDX","STP","NHR","CIS","NET","DPS","EDP","MDC","JZC","EYE","WPS",
"NKP","IMS","BMS","FMS","ACS","TNY","RPA","PRM","OBS","AML","DFA","DAM","RMM","CRE","SDE",
"oauthdemo","ADJ","ORZ","NPL","JDJ","NMS","PLO","TLC","OA","WMS",
"FSI","AFS","geteway","SMS","ICK"],"mail":"duzhihong@bankofbeijing.com.cn","loginInterceptFlagOne":0,
"orgNumber":"24310","birthDay":"2020-09-25 16:27:33","loginInterceptFlagTwo":0,
"spRoleList":[],"secAccValid":1,"updateDate":"2020-10-26 17:00:44","changePwdAt":"2020-09-25 16:52:37",
"pwdPolicy":"30","loginInterceptFlagThree":0,"displayName":"杜志红","mobile":"15278125544"}
    		 */
	}
	
	
	
	public boolean clearToken(String token){
		
		
		String client_id="DMS";
		String client_secret ="c3665b045de94e2bb6bf94385213d4ae";
		
		//http://10.160.42.96:8083/bim-server/api/rest/management/ExtApiMgmtAuthService/logout?
		//	token=53887CF2-854F-4634-9969-2643412103E6
		
		
		StringBuffer apiURL = new StringBuffer();
		apiURL.append("http://10.160.42.96:8083/bim-server/api/rest/management/ExtApiMgmtAuthService/logout?");
    	apiURL.append("token="+token);
		
    	com.alibaba.fastjson.JSONObject json = WebservicePostUtil.sendWebService(apiURL.toString());
    	
    	/*data	删除结果	是否删除成功，true删除成功，false删除失败
    	Success	结果	接口返回情况
    	message	提示信息	*/
    	
    	String data = json.getString("data");
    	String Success = json.getString("Success");
    	String message = json.getString("message");
    	
    	if(null!= data && "true".equals(data.trim())){
    		logger.info("清除token成功！");
    		return true;
    	}else{
    		logger.error("清除token失败！message=："+message);
    		return false;
    	}
		
	}
	
	/**
	 * 获取token用于添加删除用户权限
	 * @param
	 * @return
	 */
	public String getToken(){
		
		
		//String client_id="DMS";
		//String client_secret ="c3665b045de94e2bb6bf94385213d4ae";
		
	//	String loginId="bim";
	//	String secretKey ="P@ssw0rd";
		
		String secretKeyAddUser=ParamUtil.getParamValue("secretKeyAddUser");
		String loginIdAddUser = ParamUtil.getParamValue("loginIdAddUser");
		
		
		
		
		
		//
		
		/**
		 * loginId	用户名	
			secretKey	秘钥	
			
			data	认证token	十分钟时效
			message	提示信息	
		 */
		StringBuffer apiURL = new StringBuffer();
		
		
		String gettokenAddUser = ParamUtil.getParamValue("gettokenAddUser");
		
		
		
		apiURL.append(gettokenAddUser);
    	apiURL.append("?loginId="+loginIdAddUser+"&secretKey="+secretKeyAddUser);
		
    	com.alibaba.fastjson.JSONObject json = WebservicePostUtil.sendWebService(apiURL.toString());
    	
    	/*data	删除结果	是否删除成功，true删除成功，false删除失败
    	Success	结果	接口返回情况
    	message	提示信息	*/
    	
    	String data = json.getString("data");
    	
    	if(null!=data && !"".equals(data.trim())){
    		logger.info("获取token成功！");
    		return data;	
    	}else{
    		logger.info("获取token失败！");
    		return null;
    	}
    	
    	
		
	}
	
	/**
	 * 向统一认证添加用户
	 * token	认证token	获取token接口返回的data值
		systemCode	应用系统标示	应用系统三位简称标识（统一认证提供）
		userId	员工号	需要绑定的统一平台员工的员工号
		fullname	姓名	人员姓名
		username	账号名	应用系统登录名
	 * @param token
	 * @return
	 */
	public boolean addBjUser(String token,String systemCode,String userId,String fullname,String username,Users user){
		
		
/*		http://10.160.42.96:8083/bim-server/api/rest/management/ExtApiMgmtTargetAccountService/add?
			token=518C9665-3ADF-4C91-8B46-62276E15D98B&systemCode=TDB&
			entity={"fullname":"****","username":"014878","userId":"014878"}*/
		//String client_id="DMS";
		//String client_secret ="c3665b045de94e2bb6bf94385213d4ae";
		String client_id=ParamUtil.getParamValue("client_id");
		String client_secret = ParamUtil.getParamValue("client_secret");
		
		String addUser=ParamUtil.getParamValue("addUser");
		
		token = getToken();//获取token
		
		if(null==token || "".equals(token.trim())){
			logger.info("创建用户失败！获取token失败！");
    		return false;
		}
		
		
		String entity="{\"fullname\":\""+fullname+"\",\"username\":\""+username+"\",\"userId\":\""+userId+"\"}"; 
		StringBuffer apiURL = new StringBuffer();
		apiURL.append(addUser);
    	apiURL.append("?token="+token+"&systemCode="+client_id);
    	apiURL.append("&entity=");
    //	apiURL.append("&entity="+JSONObject.fromObject(entity));
    //	apiURL.append("&entity={fullname:"+fullname+",username:"+username+",userId:"+userId+"}");
    	
    //	apiURL.append("&entity={\"fullname\":\""+fullname+"\",\"username\":\""+username+"\",\"userId\":\""+userId+"\"}");
    	
    	try {
			String param1 = URLEncoder.encode("{\"fullname\":\""+fullname+"\",\"username\":\""+username+"\",\"userId\":\""+userId+"\"}","UTF-8");
			apiURL.append(param1);

    	} catch (UnsupportedEncodingException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
    	
    	Map map = new HashMap();
    	map.put("fullname",fullname);
    	map.put("username",username);
    	map.put("userId",userId);
    	
    	com.alibaba.fastjson.JSONObject json=null;
		try {
			json = WebservicePostUtil.sendWebService(apiURL.toString(),map);
		 	String data = json.getString("data");
	    	
	    	String Success = json.getString("Success");
	    	clearToken(token);//清除token
	    	if(null!=Success && "true".equals(Success.trim())){
	    		logger.info("创建用户成功！");
	    		return true;	
	    	}else{
	    		logger.error("创建用户失败！");
	    		return false;
	    	}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			clearToken(token);//清除token
	    
	    	logger.error("创建用户失败！");
	    	return false;
	    	
			
		}
    	
   
    	
       	
    	
			
		/**
		 * data	用户注册信息	用户信息
			Success	结果	接口返回情况
			message	提示信息	
		 */
	}
	
	/**
	 * 向统一认证删除用户
	 * token	认证token	获取token接口返回的data值
		systemCode	应用系统标示	应用系统三位简称标识（统一认证提供）
		username	账号名	应用系统登录名
	 * @param token
	 * @return
	 */
	public boolean deleteBjByUsername(String token,String systemCode,String username,Users user){
		
		/*http://10.160.42.96:8083/bim-server/api/rest/management/ExtApiMgmtTargetAccountService/deleteByUsername?
			token=17A29267-17E1-4F85-A731-44E7597A508D&systemCode=TDB&username=014878*/
		/**
		 * data	删除结果	是否删除成功，true删除成功，false删除失败
			Success	结果	接口返回情况
			message	提示信息	
		 */
		
		//String client_id="DMS";
		//String client_secret ="c3665b045de94e2bb6bf94385213d4ae";
		
		String client_id=ParamUtil.getParamValue("client_id");
		
		String deleteByUsername=ParamUtil.getParamValue("deleteByUsername");
		
		
		token = getToken();//获取token
		
		if(null==token || "".equals(token.trim())){
			logger.error("删除用户失败！获取token失败！");
    		return false;
		}
		
		StringBuffer apiURL = new StringBuffer();
		apiURL.append(deleteByUsername);
    	apiURL.append("?token="+token+"&systemCode="+client_id);
    	apiURL.append("&username="+username);
		
    	
    	com.alibaba.fastjson.JSONObject json = WebservicePostUtil.sendWebService(apiURL.toString());
    	
    	
    	String data = json.getString("data");
    	
    	String Success = json.getString("Success");
    	
    	clearToken(token);//清除token
    	
    	if(null!=data && "true".equals(data.trim())){
    		logger.info("删除用户成功！");
    		return true;	
    	}else{
    		logger.error("删除用户失败！");
    		return false;
    	}
		
	}
	
	
	
	
	
	/**
	 * 北京银行接收安全认证用户及组织机构定义属性
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 */
	public BjSchemaUsers SchemaService(String bimRequestId,String bimRemotePwd,String bimRemoteUser){
	//-------------校验用户名密码----start-------
		BjSchemaUsers bjSchemaUsers = new BjSchemaUsers();
		bjSchemaUsers.setBimRequestId(bimRequestId);
		
		RetMessage retMessage = checkUser(bimRemotePwd,bimRemoteUser);
		
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			
		}else{
			
			bjSchemaUsers.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			bjSchemaUsers.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return bjSchemaUsers;
		}
		//-------------校验用户名密码----end-------	
		
		
//------------------组织机构信息---start-----    	
		List<BjOrgs> BjOrgss = new ArrayList<BjOrgs>();
		BjOrgs  BjOrgs = new BjOrgs();
		BjOrgs.setMultivalued(false);BjOrgs.setName("orgName");BjOrgs.setRequired(true);BjOrgs.setType("String");
    	BjOrgss.add(BjOrgs);BjOrgs = new BjOrgs();
    	BjOrgs.setMultivalued(false);BjOrgs.setName("orgId");BjOrgs.setRequired(true);BjOrgs.setType("String");
    	BjOrgss.add(BjOrgs);BjOrgs = new BjOrgs();
    	BjOrgs.setMultivalued(false);BjOrgs.setName("dept_code");BjOrgs.setRequired(true);BjOrgs.setType("String");
    	BjOrgss.add(BjOrgs);BjOrgs = new BjOrgs();
    	BjOrgs.setMultivalued(false);BjOrgs.setName("DESCRIPTION");BjOrgs.setRequired(false);BjOrgs.setType("String");
    	BjOrgss.add(BjOrgs);BjOrgs = new BjOrgs();
    	BjOrgs.setMultivalued(false);BjOrgs.setName("ATTRIBUTE1");BjOrgs.setRequired(false);BjOrgs.setType("String");
    	BjOrgss.add(BjOrgs);BjOrgs = new BjOrgs();
    	BjOrgs.setMultivalued(false);BjOrgs.setName("ATTRIBUTE2");BjOrgs.setRequired(false);BjOrgs.setType("String");
    	BjOrgss.add(BjOrgs);
    	bjSchemaUsers.setOrganization(BjOrgss);
//------------------组织机构信息---end-----    	
    	
//------------------用户信息---start-----    	
    	List<BjUsers> BjUserss = new ArrayList<BjUsers>();
    	BjUsers BjUsers = new BjUsers();
    	BjUsers.setMultivalued(false);BjUsers.setName("loginName");BjUsers.setRequired(true);BjUsers.setType("String");
    	BjUserss.add(BjUsers);BjUsers = new BjUsers();
    	BjUsers.setMultivalued(false);BjUsers.setName("orgId");BjUsers.setRequired(true);BjUsers.setType("String");
    	BjUserss.add(BjUsers);BjUsers = new BjUsers();
    	BjUsers.setMultivalued(false);BjUsers.setName("fullName");BjUsers.setRequired(true);BjUsers.setType("String");
    	BjUserss.add(BjUsers);BjUsers = new BjUsers();
    	BjUsers.setMultivalued(false);BjUsers.setName("USER_PHONE");BjUsers.setRequired(false);BjUsers.setType("String");
    	BjUserss.add(BjUsers);BjUsers = new BjUsers();
    	BjUsers.setMultivalued(false);BjUsers.setName("USER_EMAIL");BjUsers.setRequired(false);BjUsers.setType("String");
    	BjUserss.add(BjUsers);BjUsers = new BjUsers();
    	BjUsers.setMultivalued(false);BjUsers.setName("DESCRIPTION");BjUsers.setRequired(false);BjUsers.setType("String");
    	BjUserss.add(BjUsers);BjUsers = new BjUsers();
    	BjUsers.setMultivalued(false);BjUsers.setName("ATTRIBUTE1");BjUsers.setRequired(false);BjUsers.setType("String");
    	BjUserss.add(BjUsers);BjUsers = new BjUsers();
    	BjUsers.setMultivalued(false);BjUsers.setName("ATTRIBUTE2");BjUsers.setRequired(false);BjUsers.setType("String");
    	BjUserss.add(BjUsers);
    	bjSchemaUsers.setAccount(BjUserss);
    	
    	bjSchemaUsers.setMessage("success");
    	bjSchemaUsers.setResultCode("0");
//------------------用户信息---END-----
    	logger.info("安全认证属性信息：" +
    			""+JSONObject.fromObject(bjSchemaUsers).toString());
   // 	System.out.println();
		return bjSchemaUsers;
	}
	
	
	/**
	 * 北京银行接收安全认证用户信息方法
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 */
	public Users UserCreateService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Users user){
		
	//	Users users = new Users();
		RetMessage retMessage = checkUser(bimRemotePwd,bimRemoteUser);
		
		String UUID = UUIDUtil.getUUID();
		
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			user.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			user.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return user;
		}
		
		String orgId = user.getCustomerName();
		
		Organization org = organizationMapper.selectByPrimaryKey(orgId);
		
		if(null == org){
			logger.error("创建用户失败！");
			user.setResultCode("500");
			user.setMessage("创建用户失败！orgId"+orgId+"不存在！");
			return user;
		}
		
		user.setUserId(UUID);
		try{
			int i = usersMapper.insertSelective(user);
			
			if(i>=1){
				logger.info("创建用户成功！");
				user.setResultCode("0");
				user.setMessage("success");
				return user;
			}else{
				logger.error("创建用户失败！");
				user.setResultCode("500");
				user.setMessage("创建用户失败！");
				return user;
			}	
		}catch(Exception e){
			logger.error("创建用户失败！"+e.getMessage());
			user.setResultCode("501");
			user.setMessage("创建用户失败！"+e.getMessage());
			return user;
		}
		
		
	}
	
	/**
	 * 北京银行接收安全认证组织机构信息方法
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 */
	public Organization OrgCreateService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Organization org){
	
		RetMessage retMessage = checkUser(bimRemotePwd,bimRemoteUser);
		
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
		
		int i = organizationMapper.insertSelective(org);
		
		if(i>=1){
			logger.info("创建组织机构成功！");
			org.setResultCode("0");
			org.setMessage("success");
			return org;
		}else{
			logger.error("创建组织机构失败！");
			org.setResultCode("500");
			org.setMessage("创建组织机构失败！");
			return org;
		}
		}catch(Exception e){
			logger.error("创建组织机构失败！"+e.getMessage());
			org.setResultCode("501");
			org.setMessage("创建组织机构失败！"+e.getMessage());
			return org;
		}
		
	}
	
	/**
	 * 校验用户信息
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 */
	public RetMessage  checkUser(String bimRemotePwd,String bimRemoteUser){
		String sys_bimRemoteUser = ParamUtil.getParamValue("bimRemoteUser");
		String sys_bimRemotePwd = ParamUtil.getParamValue("bimRemotePwd");
		RetMessage RetMessage = new RetMessage();
		if(null != bimRemotePwd && null !=bimRemoteUser  ){
			if(null != sys_bimRemotePwd && null !=sys_bimRemoteUser){
				if(sys_bimRemotePwd.equals(bimRemotePwd) && sys_bimRemoteUser.equals(bimRemoteUser)){
					logger.info("用户名密码校验成功！");
					RetMessage.setRetCode("0000");
					RetMessage.setRetMessage("校验成功！");
					return RetMessage;
				}else{
					logger.error("校验失败！用户名或密码不匹配！");
					RetMessage.setRetCode("9997");
					RetMessage.setRetMessage("校验失败！用户名或密码不匹配！");
				}
			} else{
				logger.error("校验失败！bimRemotePwd，bimRemoteUser系统参数不存在！");
				RetMessage.setRetCode("9998");
				RetMessage.setRetMessage("校验失败！bimRemotePwd，bimRemoteUser系统参数不存在！");
			}
		}else{
			logger.error("校验失败！bimRemotePwd，bimRemoteUser参数异常！");
			RetMessage.setRetCode("9999");
			RetMessage.setRetMessage("校验失败！bimRemotePwd，bimRemoteUser参数异常！");
		}
		return RetMessage;
	}
	
	
	/**
	 * 北京银行接收安全认证用户更新
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 * "bimUid": "89746776",
	"loginName": "lisi",
	"fullName": "李四",
	2)启用，禁用报文示例：
{
	"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
	"bimRemoteUser": "BIMadmin",
"bimRemotePwd": "password",
"bimUid": "89746776",
	" __ENABLE__": false, 
}
__ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	 * 成功：
		{
			"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "0",
			"message": "success"
		}
		失败：
		{
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "500",
			"message": "账号更新失败，报错信息自定义"
		}
	 */
	public Users UserUpdateService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Users user){
		RetMessage retMessage = checkUser(bimRemotePwd,bimRemoteUser);
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			user.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			user.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return user;
		}
		try{
			int i = usersMapper.updateByPrimaryKeySelective(user);
			if(i>=1){
				logger.info("更新用户成功！");
				user.setResultCode("0");
				user.setMessage("success");
				return user;
			}else{
				logger.error("更新用户失败！");
				user.setResultCode("500");
				user.setMessage("更新用户失败！");
				return user;
			}	
		}catch(Exception e){
			logger.error("更新用户失败！"+e.getMessage());
			user.setResultCode("501");
			user.setMessage("更新用户失败！"+e.getMessage());
			return user;
		}
	}
	
	/**
	 * 北京银行接收安全认证用户删除
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 * 
		成功：
		{
			"bimRequestId": "33928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "0",
			"message": "success"
		}
		失败：
		{
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "500",
			"message": "账号删除失败，报错信息自定义"
		}
	 */
	public Users UserDeleteService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Users user){
		RetMessage retMessage = checkUser(bimRemotePwd,bimRemoteUser);
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			user.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			user.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return user;
		}
		try{
			String userid = user.getUserId();
			String[] userids = userid.split(",");
			int i = usersMapper.deleteByPrimaryKey(userids);
			if(i>=1){
				logger.info("删除用户成功！");
				user.setResultCode("0");
				user.setMessage("success");
				return user;
			}else{
				logger.error("删除用户失败，用户不存在！");
				user.setResultCode("500");
				user.setMessage("删除用户失败，用户不存在！");
				return user;
			}	
		}catch(Exception e){
			logger.error("删除用户失败！"+e.getMessage());
			user.setResultCode("501");
			user.setMessage("删除用户失败！"+e.getMessage());
			return user;
		}
	}
	
	
	/**
	 * 北京银行接收安全认证通过ID查询用户
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 * 成功：
		{
			"account": {
				"orgId": "1000-10001-10000011",
				"loginName": "zhangsan",
				"fullName": "zhangsanFull",
				"uid": "D00001"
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
	public Users UserSelectByIdService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Users user){
		RetMessage retMessage = checkUser(bimRemotePwd,bimRemoteUser);
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			user.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			user.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return user;
		}
		try{
			String userId = user.getUserId();
			Users userNew = usersMapper.selectByPrimaryKey(userId);
			if(null != userNew){
				logger.info("查询用户成功！");
				Account account = new Account();
				account.setFullName(userNew.getUserName());
				account.setLoginName(userNew.getUserLogin());
				account.setOrgId(userNew.getCustomerName());
				account.setUid(userNew.getUserId());
				account.setDESCRIPTION(userNew.getDescription());
				account.setATTRIBUTE1(userNew.getAttribute1());
				account.setATTRIBUTE2(userNew.getAttribute2());
				account.setUSER_EMAIL(userNew.getUserEmail());
				account.setUSER_PHONE(userNew.getUserPhone());
				user.setAccount(account);
				user.setResultCode("0");
				user.setMessage("success");
				return user;
			}else{
				logger.error("查询用户失败！");
				user.setResultCode("500");
				user.setMessage("查询用户失败！");
				return user;
			}	
		}catch(Exception e){
			logger.error("查询用户失败！"+e.getMessage());
			user.setResultCode("501");
			user.setMessage("查询用户失败！"+e.getMessage());
			return user;
		}
	}
	
	/**
	 * 北京银行接收安全认证查询所有用户
	 * @param bimRequestId
	 * @param bimRemotePwd
	 * @param bimRemoteUser
	 * @return
	 * 成功：
		{
			"resultCode": "0",
			"message": "success",
			"userIdList": ["ID00001", "ID00002", "ID00003"],
			"bimRequestId": "47f591ceca2c410a9fe092af05987f40"
		}
		失败：
		{
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"resultCode": "500",
			"message": "账号删除失败，报错信息自定义"
		}
	 */
	public Users UserSelectAllService(String bimRequestId,String bimRemotePwd,String bimRemoteUser,Users user){
		RetMessage retMessage = checkUser(bimRemotePwd,bimRemoteUser);
		if(null!=retMessage && "0000".equals(retMessage.getRetCode())){
			logger.info("校验用户密码成功！");
		}else{
			logger.error("校验用户密码失败！");
			user.setResultCode((null!=retMessage)?retMessage.getRetCode():"9999");
			user.setMessage((null!=retMessage)?retMessage.getRetMessage():"校验用户密码失败！");
			return user;
		}
		try{
			List<String>  users = usersMapper.queryAllUserIDs();
			if(null != users){
				logger.info("查询所有用户成功！");
				//String  userIds = StringUtils.list2Str(users);
				
				String[] strs = StringUtils.list2Srings(users);
				
				user.setUserIdss(strs);
				user.setResultCode("0");
				user.setMessage("success");
				return user;
			}else{
				logger.error("查询所有用户失败！");
				user.setResultCode("500");
				user.setMessage("查询所有用户失败！");
				return user;
			}	
		}catch(Exception e){
			logger.error("查询所有用户失败！"+e.getMessage());
			user.setResultCode("501");
			user.setMessage("查询所有用户失败！"+e.getMessage());
			return user;
		}
	}
	
	public static void main(String[] arg){

String pwd="ADMIN";
		StringEncrypter stringEncrypter = null;
		try {
			logger.info("userName:+pwd:"+pwd);
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}

		try {
			pwd = stringEncrypter.encrypt(pwd);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		System.out.println("==pwd=:"+pwd);


	//	UsersServiceImpl UsersServiceImpl = new UsersServiceImpl();
		
	//	System.out.println(UsersServiceImpl.getToken());
		
		List<String> lists = new ArrayList<String>();
		
	//	lists.add("\"11\"");
	//	lists.add("12");
		
		String[] strs = new String[lists.size()];
		
		lists.toArray(strs);
		
		System.out.println("==:"+strs);
		System.out.println("==:"+Arrays.toString(strs));
	//	UsersServiceImpl.clearToken("1597000B-4E08-44CB-9483-A24EC55B431A");
	}
	
	
	public Notify  getNotify(Users user,Notify notify,Map<Object,Object> map){
		
		Notify notifys = notifyMapper.selectByUser(notify);
		return notifys;
	}
	
	public Attachment selectByNotifyId(Integer id){
		return attachmentMapper.selectByNotifyId(id);
	}

	@Override
	public List<Users> queryUsersByGroupName(String userGroupName) {
		return usersMapper.queryUsersByGroupName(userGroupName);
	}

}
