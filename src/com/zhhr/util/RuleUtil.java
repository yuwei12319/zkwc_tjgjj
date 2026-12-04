package com.zhhr.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.utils.FileUtils;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.vo.SecurityRulesInf;

public class RuleUtil {
	
	public static Map<String, Class> classObjects = new HashMap();
	
	private SecurityRulesMapper securityRulesMapper=(SecurityRulesMapper) SpringUtil.getBean("securityRulesMapper");
	
	static Logger logger = Logger.getLogger(DictUtil.class);
	
	//初始化系统算法
	public static void initRules(){
		RuleUtil ruleUtil=new RuleUtil();
		
		//查询算法
		List<SecurityRulesInf> srList= ruleUtil.getIntiRules();
		
		//生成文件
//		Properties p = null;
		String realPath = "";
		 try {
			 	realPath = getProperty("deploy.url");
			    logger.debug("项目部署路径::"+realPath);
			 } catch (Exception e) {
				   logger.debug("获取项目部署路径失败::"+e.getMessage());
				   realPath = "/";
			 }
//		realPath = p.getProperty("deploy.url");//"D:/apache-tomcat-6.0.48_utf-8/apache-tomcat-6.0.48/webapps/hdm";
		String path = realPath+"/WEB-INF/classes/";//set算法接口的路径
		
		boolean isDir = FileUtils.isDirectory(path);
		if(!isDir){
			logger.debug("项目部署路径错误::"+path);
			return;
		}
		try {
			RuleUtil.createRules(path, srList);
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}
	
	public static String getProperty(String key){
		Properties p = null;
		String val = "";
		 try {
			    InputStream in = RuleUtil.class.getClassLoader().getResourceAsStream("deploy.properties");
			    p = new Properties();
			    p.load(in);
			    val = p.getProperty(key);
			 } catch (Exception e) {
				   logger.error("获取项目部署路径失败::"+e.getMessage());
			 }
		return val;
	}
	
	private List<SecurityRulesInf> getIntiRules(){
		List<SecurityRulesInf> ls =securityRulesMapper.queryInitSecurityRules();
		return ls;
	}
	
	
	/**
	 * 生成单个算法文件，新建，编辑算法时调用此方法
	 * @author zhanglq
	 * @date 2017-2-12
	 */
	public static void createRuleOne(SecurityRulesInf sri){

		List<SecurityRulesInf> srList= new ArrayList<SecurityRulesInf>();
		srList.add(sri);
		//生成文件
		String realPath = getProperty("deploy.url");
		String path = realPath+"/WEB-INF/classes/";//set算法接口的路径
		boolean isDir = FileUtils.isDirectory(path);
		if(!isDir){
			logger.debug("项目部署路径错误::"+path);
			return;
		}
		try {
			RuleUtil.createRules(path, srList);
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	/**
	 * 创建算法s
	 * @param rulePath 算法地址
	 * @param list  算法信息s
	 * @throws SQLException
	 * @throws IOException
	 */
	private static void createRules(String rulePath,List<SecurityRulesInf> list) throws SQLException, IOException 
	  {
		File temp = new File(rulePath);
		logger.debug("算法实体生成路径::"+rulePath);
		temp.mkdirs();

    	byte[] buffer = null;  
    	
    	if(null!=list && list.size()>=1){
    		
    		try{
    			for(int i=0;i<list.size();i++){
		    		SecurityRulesInf SecurityRulesInf = list.get(i);
		    		String ruleName = SecurityRulesInf.getSecurityRuleActualName();
		    		if(!ruleName.endsWith(".class"))
		    			continue;
		    		String filePath = rulePath+ruleName;
		    		
		    		logger.debug("算法实体生成::"+filePath);
		    		
		    		//FileOutputStream fo = new  FileOutputStream (filePath);
		    		
		    		File file = new File(filePath);
		    		 
		    		FileOutputStream fos = new FileOutputStream(file);
		    		 
		    		byte[] b = SecurityRulesInf.getJavaClass();
		    		 
		    		fos.write(b);
		    		 
		    		fos.close();  
			      //  fo.close();
		    	}
    		}catch(Exception e){
    			e.printStackTrace();
    		}
    		
    		
    		
    	}

	  }
	
	/**
	 * 加载算法
	 * @return JavaClassReaderInterface  
	 * @author zhanglq
	 * @date 2017-2-12
	 */
	public JavaClassReaderInterface loadClassByName(String ruleClass)
	{
		JavaClassReaderInterface bean = null;
		try
		{
			Class classToLoad;
			if (classObjects.containsKey(ruleClass)) {
				classToLoad = (Class)classObjects.get(ruleClass);
			} else {
				classToLoad = Class.forName(ruleClass);
				classObjects.put(ruleClass, classToLoad);
			}
			
			bean = (JavaClassReaderInterface)classToLoad.newInstance();
		} catch (Exception e) {
			e.printStackTrace();
		}
		
		return bean;
	}
	

}
