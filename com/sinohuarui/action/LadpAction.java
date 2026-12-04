package com.sinohuarui.action;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Properties;

import javax.naming.AuthenticationException;
import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.BasicAttribute;
import javax.naming.directory.BasicAttributes;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import javax.naming.ldap.Control;
import javax.naming.ldap.InitialLdapContext;
import javax.naming.ldap.LdapContext;

import org.apache.log4j.Logger;
  
public class LadpAction {
   
    private LdapContext ctx = null;
    private Control[] connCtls = null;
    private Properties systemProps = new Properties();
    private String url = null;
    private String basedn = null;
    private String factory = null;
    private String root = null;
    private String password = null;
    private String userDN = null;
    private static final Logger logger = Logger.getLogger(LadpAction.class);
    /**
     * 获取配置文件ladp相关信息
     */
    private void GetXmlMessage(){   
    	try {
			systemProps.load(this.getClass().getResourceAsStream("/system.properties"));
			logger.info("加载配置文件（system.properties）成功");
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			logger.error(e);
		}
    }   
	
    /**
     * 创建连接
     */
    private void LDAP_connect() {
    	GetXmlMessage();
    	url = systemProps.getProperty("ladp_url");
    	basedn = systemProps.getProperty("ladp_basedn");
    	factory = systemProps.getProperty("ladp_factory");
    	root = systemProps.getProperty("ladp_root");
    	password = systemProps.getProperty("ladp_password");
    	
        Hashtable<String, String> env = new Hashtable<String, String>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, factory);
        env.put(Context.PROVIDER_URL, url + basedn);
//        env.put(Context.SECURITY_AUTHENTICATION, "simple");
         
        env.put(Context.SECURITY_PRINCIPAL, root);   // 管理员 
        env.put(Context.SECURITY_CREDENTIALS, password);  // 管理员密码
         
        try {
            ctx = new InitialLdapContext(env, connCtls);
            logger.info( "连接成功" ); 
             
        } catch (javax.naming.AuthenticationException e) {
            logger.error("连接失败："+e);
            e.printStackTrace();
        } catch (Exception e) {
            logger.error("连接出错："+e);
            e.printStackTrace();
        }
         
    }
    /**
     * 结束连接
     */
  private void closeContext(){
    if (ctx != null) {
	    try {
	        ctx.close();
	    }
	    catch (NamingException e) {
	        e.printStackTrace();
	        logger.error(e);
	    }
    }
  }
  /**
   * 验证用户名
   * @param uid
   * @return
   */
    public String getUserDN(String uid) {
        String userDN = "";
        LDAP_connect();
        try {
            SearchControls constraints = new SearchControls();
            constraints.setSearchScope(SearchControls.SUBTREE_SCOPE);
            
            NamingEnumeration<SearchResult> en = ctx.search("", "uid=" + uid, constraints);
            if (en == null || !en.hasMoreElements()) {
                logger.info("未找到该用户");
            }
            // maybe more than one element
            while (en != null && en.hasMoreElements()) {
                Object obj = en.nextElement();
                if (obj instanceof SearchResult) {
                    SearchResult si = (SearchResult) obj;
                    userDN += si.getName();
                    userDN += "," + basedn;
                } else {
                    logger.info(obj);
                }
            }
        } catch (Exception e) {
            logger.error("查找用户时产生异常。"+e);
            e.printStackTrace();
        }
        return userDN;
    }
    /**
     * 获取用户所在组的cn
     * @param uid
     * @return
     */
    public List<String> getGroupDN(String UID) {
        List <String> groupDNs = new ArrayList();
//        LDAP_connect();
        String userDN = getUserDN(UID);
        try {
            SearchControls constraints = new SearchControls();
            constraints.setSearchScope(SearchControls.SUBTREE_SCOPE);
            
            NamingEnumeration<SearchResult> enn = ctx.search("", "member="+userDN,constraints);
            
            if (enn == null || !enn.hasMoreElements()) {
                logger.info("未找到该用户");
            }
            // maybe more than one element
            while (enn != null && enn.hasMoreElements()) {
                Object obj = enn.nextElement();
                if (obj instanceof SearchResult) {
                    SearchResult si = (SearchResult) obj;
                    String groupDN = (String)(si.getAttributes().get("cn")).get(0);
                    groupDNs.add(groupDN);
//                    groupDN += "," + basedn;
                } else {
                    logger.info("obj::::"+obj);
                }
            }
        } catch (Exception e) {
            logger.error("查找用户时产生异常。"+e);
            e.printStackTrace();
        } finally{
        	closeContext();
        }
        return groupDNs;
    }
    /**
     * 验证用户
     * @param UID
     * @param password
     * @return
     */
    public boolean authenricate(String UID, String password) {
        boolean valide = false;
        String userDN = getUserDN(UID);
//        String groupDN = getGroupDN(userDN);
        try {
            ctx.addToEnvironment(Context.SECURITY_PRINCIPAL, userDN);
            ctx.addToEnvironment(Context.SECURITY_CREDENTIALS, password);
            ctx.reconnect(connCtls);
            logger.info(userDN + " 验证通过");
            valide = true;
        } catch (AuthenticationException e) {
            logger.error(userDN + " 验证失败");
            logger.error(e.toString());
            valide = false;
        } catch (NamingException e) {
            logger.error(userDN + " 验证失败");
            valide = false;
        } finally{
        	closeContext();
            return valide;
        }
        
    }
    /**
     * 增加节点用户
     * @param usr
     * @param pwd
     * @return
     */
    private  boolean addUser(String usr, String pwd) {
      
        try {
        	LDAP_connect();
            BasicAttributes attrsbu = new BasicAttributes();
            BasicAttribute objclassSet = new BasicAttribute("objectclass");
            objclassSet.add("inetOrgPerson");
            attrsbu.put(objclassSet);
            attrsbu.put("sn", usr);
            attrsbu.put("cn", usr);
            attrsbu.put("uid", usr);
            attrsbu.put("userPassword", pwd);
            ctx.createSubcontext("uid=yorker", attrsbu);

            return true;
        } catch (NamingException ex) {
           ex.printStackTrace();
           logger.error(ex);
        }
        closeContext();
        return false;
    } 
    public static void main(String[] args) {
        LadpAction ldap = new LadpAction();
        
        //ldap.LDAP_connect();
 
        if(ldap.authenricate("cslcadmin", "Passw0rd") == true){
 
            logger.info( "该用户认证成功" );
 
        }
        //ldap.addUser("yorker","secret");
        
    }
}
