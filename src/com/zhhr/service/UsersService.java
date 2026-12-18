package com.zhhr.service;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import net.sf.json.JSONObject;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.Attachment;
import com.zhhr.entity.BjSchemaUsers;
import com.zhhr.entity.Notify;
import com.zhhr.entity.Organization;
import com.zhhr.entity.Users;
import com.zhhr.vo.RetMessage;
import com.zhhr.vo.UserAndGroup;

public interface UsersService {
    public int[] deleteByPrimaryKey(String[] userId);

    public int insert(Users record);

    public int insertSelective(Users record, String groupName);

    public Users selectByPrimaryKey(String userId);

    public int updateByPrimaryKeySelective(Users record, String userGroupName);

    public int updateByPrimaryKey(Users record);

    /**
     * 根据登录名获取用户信息
     */
    public Users selectByUserLogin(String userlogin);

    /**
     * 根据用户名和密码查询
     */
    public Users getUser(String userName, String pwd);

    public List<Users> queryAllUsers();

    /**
     * 模糊查询
     *
     * @param keyword
     * @return
     */
    public PageInfo<UserAndGroup> queryByLike(Integer page, Integer rows, String keyword);

    public List<Users> selectByPrimaryKeys(String[] userIds);

    /**
     * assoication query
     *
     * @return
     */
    public PageInfo<UserAndGroup> selectAllInfo(Integer page, Integer rows);

    public String sendUsersList(String name, String url,String userLogin, String createdBy, Boolean flag);

    public int AcceptList(List<Users> usersList);

    public Users selectAuthority(String userName, String pwd);

    /**
     * 根据用户id查询出对应的 源库
     *
     * @param userId
     * @return
     */
    public List getSourceName(String userId, String type);

    /**
     * 获得未授权的源库或着 目标库
     */
    public List<Map<String, String>> getUnauthorizedSourceName(String userId, String type);

    /**
     * @param userId
     * @return
     * @author zhangxiaoshan
     * 根据查询出的结果组装数据
     */
    public JSONObject querySourceAndTargetByUserId(String userId);

    /**
     * 保存复制授权
     *
     * @param userIds
     * @param currentUserId
     * @param createBy
     * @return
     */

    public boolean saveAuthorityUser(String userIds, String currentUserId, String createBy);

    /**
     * 获得源，目标库的id和name
     *
     * @param userId
     * @return
     */
    public JSONObject getDataBaseIdAndName(String userId);

    /**
     * 校验用户名称是否存在
     *
     * @param userName
     * @return
     */
    public JSONObject checkUserName(String userName);

    /**
     * IP地址校验
     *
     * @return
     */
    public String verifyIpAddress();

    public void addLoginRecord(Users user);

    public String selectByUserName(String string);

    /**
     * 通过外部用户获取内部用户信息
     *
     * @param external_username
     * @return
     */
    public Users getUserByExternalUserName(String external_username);

    public Users selectAuthority(String userName);

    public List selectGroupByName(String userName);

    /**
     * 通过code获取安全认证用户信息
     *
     * @param code
     * @return
     */
    public Users getBjUser(String code);

    /**
     * 清除token
     *
     * @param token
     * @return
     */
    public boolean clearToken(String token);

    /**
     * 向统一认证添加用户
     * token	认证token	获取token接口返回的data值
     * systemCode	应用系统标示	应用系统三位简称标识（统一认证提供）
     * userId	员工号	需要绑定的统一平台员工的员工号
     * fullname	姓名	人员姓名
     * username	账号名	应用系统登录名
     *
     * @param token
     * @return
     */
    public boolean addBjUser(String token, String systemCode, String userId, String fullname, String username, Users user);

    /**
     * 向统一认证删除用户
     * token	认证token	获取token接口返回的data值
     * systemCode	应用系统标示	应用系统三位简称标识（统一认证提供）
     * username	账号名	应用系统登录名
     *
     * @param token
     * @return
     */
    public boolean deleteBjByUsername(String token, String systemCode, String username, Users user);

    /**
     * 北京银行接收安全认证用户及组织机构定义属性
     *
     * @param bimRequestId
     * @param bimRemotePwd
     * @param bimRemoteUser
     * @return
     */
    public BjSchemaUsers SchemaService(String bimRequestId, String bimRemotePwd, String bimRemoteUser);


    /**
     * 北京银行接收安全认证用户信息方法
     *
     * @param bimRequestId
     * @param bimRemotePwd
     * @param bimRemoteUser
     * @return
     */
    public Users UserCreateService(String bimRequestId, String bimRemotePwd, String bimRemoteUser, Users user);

    /**
     * 北京银行接收安全认证组织机构信息方法
     *
     * @param bimRequestId
     * @param bimRemotePwd
     * @param bimRemoteUser
     * @return
     */
    public Organization OrgCreateService(String bimRequestId, String bimRemotePwd, String bimRemoteUser, Organization org);

    public RetMessage checkUser(String bimRemotePwd, String bimRemoteUser);

    /**
     * 北京银行接收安全认证更新用户
     *
     * @param bimRequestId
     * @param bimRemotePwd
     * @param bimRemoteUser
     * @param user
     * @return
     */
    public Users UserUpdateService(String bimRequestId, String bimRemotePwd, String bimRemoteUser, Users user);

    /**
     * 北京银行接收安全认证删除用户
     *
     * @param bimRequestId
     * @param bimRemotePwd
     * @param bimRemoteUser
     * @param user
     * @return
     */
    public Users UserDeleteService(String bimRequestId, String bimRemotePwd, String bimRemoteUser, Users user);

    /**
     * 北京银行接收安全认证按id查询用户
     *
     * @param bimRequestId
     * @param bimRemotePwd
     * @param bimRemoteUser
     * @param user
     * @return
     */
    public Users UserSelectByIdService(String bimRequestId, String bimRemotePwd, String bimRemoteUser, Users user);

    /**
     * 北京银行接收安全认证查询所有用户
     *
     * @param bimRequestId
     * @param bimRemotePwd
     * @param bimRemoteUser
     * @param user
     * @return
     */
    public Users UserSelectAllService(String bimRequestId, String bimRemotePwd, String bimRemoteUser, Users user);


    public Notify getNotify(Users user, Notify notify, Map<Object, Object> map);

    public Attachment selectByNotifyId(Integer id);

    /**
     * 按用户组名称查询该组下用户（脱敏申请选择审批人）
     */
    public List<Users> queryUsersByGroupName(String userGroupName);

}
