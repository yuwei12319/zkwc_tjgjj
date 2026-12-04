package com.file.utils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.utils.FileUtils;
import com.zhhr.entity.TableTask;
import com.zhhr.util.ParamUtil;

/**
 * 文件切割工具类
 * @author yuw
 *
 */
public class FileSplitUtils {
	
	private static Logger logger = Logger.getLogger(FileSplitUtils.class);  
	
	
	public static void main(String[] arg){
		
		String aa ="/root/yuw/big_files/YUWEI_TEST3/YUWEI_TEST3.txt.hr.spl_0011";
		
		
		System.out.println(aa.lastIndexOf("/"));
		
		
		System.out.println(aa.substring(0,aa.lastIndexOf("/")+1));
		
		
	}
	
	/**
	 * 截取掉最后的文件名
	 * @param fileName
	 * @return
	 */
	public static String subStringLastFileName(String fileName){
	
		
		return fileName.substring(0,fileName.lastIndexOf("/")+1);
		
	}
	
	
	public static boolean split(String spiltSourcePath,String fileName ,TableTask tableTask,String shellUrl) {
		/*sh /root/yuw/hdmsweb/webapps/hdm/zxshell//split.sh 
		/root/yuw/big_files/YUWEI_TEST.txt.hr 100000 YUWEI_TEST.txt.hr.spl 
		/root/yuw/big_files/YUWEI_TEST/*/
		logger.info("==============shellUrl============"+shellUrl);
		int splitFileNumber = 100000;
		String splitNum = ParamUtil.paramMap.get("FILE_SPLIT_NUM");
		if(null!=splitNum){
			splitFileNumber = Integer.parseInt(splitNum);
		}
		// 获取表名
		String tableName =  tableTask.getTableName() ;
		
		logger.info(">>fileName==:"+fileName);
		
		fileName = FileUtils.getFileNameByPath(fileName);
		
	   	String[] str=new String[]{"sh "+shellUrl+"/split.sh " +
	     		(tableName)+
	     		" "+splitFileNumber+" "+fileName+".spl "+spiltSourcePath};
	   	logger.info( "执行分割命令:"+str[0]);
	   	
	   	List<String> retMessageList = list_exec(str);
	   	
	   	if(null != retMessageList && retMessageList.size()>=1){
	   		for(String rsg:retMessageList){
	   			logger.info("切割rsg=:"+rsg);
	   		}
	   	}else{
	   		logger.info("切割返回信息为空！");
	   	}
	   	return true;
	   //	3拆分完成，4拆分失败
	 /*   if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	*/
	}
	
	
	
	 /**
	    * 执行分割任务
	    * @param args
	    */
	   public static List<String> list_exec(String args[]) {  

		 //  System.out.println("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return null;
			}
			
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       BufferedReader input = null;
		       try {  
		           process = Runtime.getRuntime().exec(execStr);  
		           input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
		           String line = "";  
		           while ((line = input.readLine()) != null) {  
		               processList.add(line);  
		           }  
		           
		           return processList;
		          
		       } catch (IOException e) {  
		           e.printStackTrace();  
		           return null;
		       }finally{
		    	   try {
					input.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}  
		       }  
	   }  
	
	   public static boolean  merge(String realPath,String fileName,String spiltTargetPath,String targetFile) {
			StringBuffer mergeShell = getMergeShell(spiltTargetPath,targetFile);
			logger.info("========mergeShell=====" + mergeShell);
			String fi = getShellUrl(realPath) + fileName +"_merge.sh" ;
			logger.info("========mergeShell file name=====" + fi);
			writeFile(mergeShell, fi);
			
			String[] str=new String[]{"sh "+fi+" 1" };
		     
		   	logger.info( "执行合并命令:"+str[0]);
		     
		    if(exec(str)){
		    	return true;
		    }else{
		    	return false;
		    }	
			
		}
	   
	   
	   public  static StringBuffer getMergeShell(String spiltTargetPath,String targetFile) {
			
			String strLineSp = " \n";
					
			StringBuffer mergeSb = new StringBuffer();
			mergeSb.append("#!/bin/sh").append(strLineSp);
			mergeSb.append("cd "+spiltTargetPath).append(strLineSp);
			mergeSb.append("cat *.enc >> "+targetFile).append(strLineSp);
			mergeSb.append("rm -rf *.enc ").append(strLineSp);
			
			return mergeSb;
		}
	   
	   public static void writeFile(StringBuffer fileSb,String fileName){
			try {
				OutputStream os = new FileOutputStream(new File(fileName));
				os.write(fileSb.toString().getBytes());
				os.flush();
				os.close();
			} catch (FileNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
	   
	   /**
	    * 执行分割任务
	    * @param args
	    */
	   public static boolean exec(String args[]) {  

		   System.out.println("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return false;
			}
			
		       Process process = null;  
		       List<String> processList = new ArrayList<String>();  
		       try {  
		           process = Runtime.getRuntime().exec(execStr);  
		           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
		           String line = "";  
		           while ((line = input.readLine()) != null) {  
		               processList.add(line);  
		           }  
		           input.close();  
		       } catch (IOException e) {  
		           e.printStackTrace();  
		           return false;
		       }  
		 
		      /* for (String line : processList) {  
		           System.out.println(line);  
		       }  */
		       System.out.println("exec() end...");
		       return true;
		   
	   }  
	   
	   
		/**
		 * shell脚本生成路径
		 */
		public static String getShellUrl(String realPath){
			
			String url = realPath + "/zxshell/";
			File dirFile=new File(url);
			if(!dirFile.isDirectory()){
				dirFile.mkdirs();
			}
			return url ;
		}
	   

}
