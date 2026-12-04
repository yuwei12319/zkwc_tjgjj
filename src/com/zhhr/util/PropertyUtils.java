package com.zhhr.util;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
/**
 * 配置文件读取工具
 * @author yuw
 *
 */
public class PropertyUtils {
	
	public Map  readResult(String[] arg)throws Exception{
		
		Map retMap = new HashMap();
		
		if(arg!=null && arg.length>=1){
			
			 Properties localProperties = null;
			 //String userInfoPro = "D:\\yuw_work\\Workspaces3\\CLI10\\src\\properties\\UserInfo.properties";
			
			 int j=0;
			 
			for(String fileUrl :arg){
				++j;
				 try{
					 localProperties = new Properties();
					 localProperties.load(new FileInputStream(fileUrl));
					 if(j==1){//用户信息
						 retMap.put("username", localProperties.getProperty("username"));
						 retMap.put("password", localProperties.getProperty("password"));
					 }else if(j==2){//扫描信息
						 /** ##数据源名称SOURCE_NAME=
							##模板名称TEMPLATE_NAME=
							##扫描类型  1:全量；2:增量SCAN_WAYE=
							----------------------------------------------------------------
							##匹配类型0全表  1数据量
							SCANNAMEWF=1
							##匹配方式:0匹配数  1匹配率
							MATENAMEWF=1
							----------------------------------------------------------------
							##匹配方式数据   SCAN_NUMBER 扫描匹配数 SCAN_RATE扫描匹配率
							SCAN_COUNT_RATE_DATA=
							##并行线程数THREAD_COUNT=
							#扫描的文件路径FILE_URL=*/
						 retMap.put("SOURCE_NAME", localProperties.getProperty("SOURCE_NAME"));
						 retMap.put("TEMPLATE_NAME", localProperties.getProperty("TEMPLATE_NAME"));
						 retMap.put("SCAN_WAY", localProperties.getProperty("SCAN_WAY"));
						 retMap.put("SCANNAMEWF", localProperties.getProperty("SCANNAMEWF"));
						 retMap.put("MATENAMEWF", localProperties.getProperty("MATENAMEWF"));
						 retMap.put("SCAN_COUNT_RATE_DATA", localProperties.getProperty("SCAN_COUNT_RATE_DATA"));
						 retMap.put("THREAD_COUNT", localProperties.getProperty("THREAD_COUNT"));
						 retMap.put("SCAN_MODE", localProperties.getProperty("SCAN_MODE"));
						 retMap.put("TABOWNERS", localProperties.getProperty("TABOWNERS"));
						 retMap.put("FILE_URL", localProperties.getProperty("FILE_URL"));
					 }
						
					 }catch(Exception e){
						 e.printStackTrace();
						 throw new Exception("读取配置文件异常:"+e.getMessage());
					 }
				
			}
			
			
		}
		
		return retMap;
	}

	
	public static void main(String[] arg){
		
	//	String[][] property = new String[2][4];
		PropertyUtils PropertyUtils = new PropertyUtils();
		try {
			PropertyUtils.get();
		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		String[] property = new String[3];
		//property[0][0]="./properties/UserInfo.properties";
		property[0]="D:/yuw_work/Workspaces3/CLI10/src/properties/UserInfo.properties";
		property[1]="username";
		property[2]="password";
	//	property[0][3]="password";
		//property[1][0]="./properties/scanInfo.properties";
	/*	property[1][0]="D:/yuw_work/Workspaces3/CLI10/src/properties/scanInfo.properties";
		property[1][1]="SOURCE_NAME";
		property[1][2]="TEMPLATE_NAME";
		property[1][3]="SCAN_WAY";*/
		
		
		System.out.println(">>property.length==:"+property.length);
		
		Map<String, String> retMap = null;
		try {
			retMap = PropertyUtils.readResults(property);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		System.out.println("username==:"+retMap.get("username"));
		System.out.println("SOURCE_NAME==:"+retMap.get("SOURCE_NAME"));
		
	}
	
	
	
	public Map  readResultss(String[][] arg)throws Exception{
		
		Map retMap = new HashMap();
		
		if(arg!=null && arg.length>=1){
			
			 Properties localProperties = null;
			 //String userInfoPro = "D:\\yuw_work\\Workspaces3\\CLI10\\src\\properties\\UserInfo.properties";
			 int j=0;
			 InputStream is = null;
			 BufferedReader bf = null;
			for(String[] fileUrl :arg){
				++j;
				 try{
					 localProperties = new Properties();
					// localProperties.load(new FileInputStream(fileUrl[0]));
					 
					  is = new BufferedInputStream(new FileInputStream(fileUrl[0]));
					  bf = new BufferedReader(new  InputStreamReader(is,"UTF-8"));//解决读取properties文件中产生中文乱码的问题
					 localProperties.load(bf);
					 
					 for(String values:fileUrl){
						 
						 if(null == values){
							 continue;
						 }
						 
						 retMap.put(values, localProperties.getProperty(values));
					 }

					 }catch(Exception e){
						 e.printStackTrace();
						 throw new Exception("读取配置文件异常:"+e.getMessage());
					 }finally{
						 is.close();
						 bf.close();
					 }
				
			}
			
		}
		
		return retMap;
	}
	
	
	public Map  readResults(String[] arg)throws Exception{
		
		Map retMap = new HashMap();
		
		if(arg!=null && arg.length>=1){
			
			 Properties localProperties = null;
			 //String userInfoPro = "D:\\yuw_work\\Workspaces3\\CLI10\\src\\properties\\UserInfo.properties";
			 int j=0;
			 localProperties = new Properties();
			 InputStream is = null;
			 BufferedReader bf = null;
			for(String fileUrl :arg){
			//	 System.out.println(">>fileUrl==:"+fileUrl);
				++j;
				 try{
						 if(j==1){
							// localProperties.load(new FileInputStream(fileUrl));
							// localProperties.load(
							//		 new InputStreamReader(
							//				 Object.class.getClassLoader().getResourceAsStream(fileUrl), "UTF-8"));
							 is = new BufferedInputStream(new FileInputStream(fileUrl));
							 bf = new BufferedReader(new  InputStreamReader(is,"UTF-8"));//解决读取properties文件中产生中文乱码的问题
							localProperties.load(bf);
						 }else{
						// System.out.println(">>"+fileUrl+"==:"+localProperties.getProperty(fileUrl));
							 retMap.put(fileUrl, localProperties.getProperty(fileUrl));
						//	 retMap.put(fileUrl, localProperties.get(fileUrl));
						 }
					 }catch(Exception e){
						 e.printStackTrace();
						 throw new Exception("读取配置文件异常:"+e.getMessage());
					 }finally{
						 is.close();
						 bf.close();
					 }
			}
			
		}
		
		return retMap;
	}
	
	
	
	public void get() throws Exception{
		PropertyUtils PropertyUtils = new PropertyUtils();
		
		String[] properyies = {"D:/yuw_work/Workspaces3/hdm_20170321/WebRoot/WEB-INF/classes/properties/scanInfo.properties",
				 // String[] properyies = {"./properties/scanInfo.properties",
						  "SOURCE_NAME","TEMPLATE_NAME","SCAN_WAY","SCANNAMEWF",
						  "MATENAMEWF","SCAN_COUNT_RATE_DATA",
						  "THREAD_COUNT","SCAN_MODE","TABOWNERS","FILE_URL"};
		
		Map<String,String> map = PropertyUtils.readResults(properyies);
		System.out.println(">>>>>:"+map.get("TEMPLATE_NAME"));
		
	}
	
}
