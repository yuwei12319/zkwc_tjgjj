package com.zhhr.controller.conf;


import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;


import java.util.List;
import java.util.Map;
import java.util.Properties;

import javax.annotation.Resource;
import javax.servlet.ServletConfig;
import javax.servlet.ServletException;



import net.sf.json.JSONObject;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;

import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sinohuarui.dao.LogTaskDao;
import com.sinohuarui.model.LogTask;
import com.sinohuarui.utils.DateUtil;
import com.sinohuarui.utils.FileUtil;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ScanResults;

import com.zhhr.entity.ScanTask;

import com.zhhr.entity.Users;
import com.zhhr.service.ScanService;

import com.zhhr.util.ExcelUtil;
import com.zhhr.vo.ScanTaskBean;
/**
 * 手工配置的增删改查controller
 * @author zhangxiaoshan
 *
 */

@Controller
@RequestMapping("/sinohuarui/controller")
public class LogDbController extends BaseController {

	/**
	 * 
	 */
	private static final long serialVersionUID = -5238230517568612572L;
	private static Properties systemProps = new Properties();
	@Resource
	private ScanService scanService;
	// 保存文件的目录
	private static String PATH_FOLDER = "/";
	private static List list = null;
	/**
	 * 
	 * 查询路径下所有log文件
	 * 
	 */
	@RequestMapping("queryAllFiles")
	public  void queryAllFiles(){
		
//		PATH_FOLDER = session.getAttribute("groupattribute3").toString();
//		String path = PATH_FOLDER+request.getParameter("path");
		String path1 = request.getParameter("path1");
		String filename = "";
		list = new ArrayList();
		try {
			File file = new File(path1);
			if (file.exists()&&!file.isDirectory()) {
				//String path = readfile.getPath();//文件路径
				if(FileUtil.canWrite(file)&&file.getName().toLowerCase().indexOf(".log")>-1){
					
				}
			} else if (file.isDirectory()){
   				String[] filelist = file.list();
   				for (int i = 0; i < filelist.length; i++) {
   					File readfile = new File(path1 + File.separator + filelist[i]);
   					if(readfile.exists()&&FileUtil.canWrite(readfile)&&readfile.getName().toLowerCase().indexOf(".log")>-1){
	   					filename = readfile.getName();
	   					list.add(filename);
   					}
   				}
   				System.out.println("---------- 所有文件名获取完毕 ----------");

			}
           
		} catch (Exception e) {
			e.printStackTrace();
		}
		
		this.easyui_outJsonList(list);
	}
	/**
	 * 
	 * 查询所有符合要求的字符串
	 * 
	 */
	@RequestMapping("queryAllContents")
	public  void queryAllContents(){
		
//		PATH_FOLDER = session.getAttribute("groupattribute3").toString();
		String path1 = request.getParameter("path1");
		String[] files = request.getParameterValues("files[]"); 
		String keyCheckValues = request.getParameter("keyCheckValues");
		list = new ArrayList();
		try {
			File file = new File(path1);
			if (file.exists()&&!file.isDirectory()) {
				//String path = readfile.getPath();//文件路径
				if(FileUtil.canWrite(file)&&file.getName().toLowerCase().indexOf(".log")>-1){
					String absolutepath = file.getAbsolutePath();//文件的绝对路径
					//////// 开始挨个的读取文件  ////////
					BufferedReader bufReader = new BufferedReader(new InputStreamReader(new FileInputStream(absolutepath)));//数据流读取文件
//					StringBuffer strBuffer = new StringBuffer();
					for (String temp = null; (temp = bufReader.readLine()) != null; temp = null) {
						addReplaceStr(temp,keyCheckValues);
					}
					bufReader.close();
				}
			} else if (file.isDirectory()){
   				String[] filelist = file.list();
   				for (int i = 0; i < filelist.length; i++) {
   					for(int j=0;j < files.length; j++){
   						if(filelist[i].equals(files[j])){
   							File readfile = new File(path1 +  filelist[i]);
   		   					if(readfile.exists()&&FileUtil.canWrite(readfile)&&readfile.getName().toLowerCase().indexOf(".log")>-1){
   			   					//String path = readfile.getPath();//文件路径
   			   					String absolutepath = readfile.getAbsolutePath();//文件的绝对路径
   			   					//////// 开始挨个的读取文件  ////////
   			   					BufferedReader bufReader = new BufferedReader(new InputStreamReader(new FileInputStream(absolutepath)));//数据流读取文件
   			   					for (String temp = null; (temp = bufReader.readLine()) != null; temp = null) {
   			   						addReplaceStr(temp,keyCheckValues);
   			   						
   			   					}
   			   					bufReader.close();
   		   					}
   						}
   					}
   					
   				}
   				System.out.println("---------- 所有文件读取完毕 ----------");

			}
           
		} catch (Exception e) {
			e.printStackTrace();
		}
		
		this.easyui_outJsonList(list);
	}
	public void addReplaceStr(String sourceStr,String keyCheckValues){
		String oldChar="";
		int start=0;
		//查询格式数组
		String[] array=keyCheckValues.split("#&#");
		for(int i=0;i<array.length;i++){
			//每个查询格式分为名称和分隔符
			String[] keyvalue=array[i].split("#!#",-1);
			if(sourceStr.indexOf(keyvalue[0])>-1){
				if(keyvalue[1]==null||"".equals(keyvalue[1])){
					//每行数据按分隔符分组
					String sourceStrs = sourceStr;
					if(!sourceStrs.equals("")&&sourceStrs.indexOf(keyvalue[0])>-1){
						start = sourceStrs.indexOf(keyvalue[0])+keyvalue[0].length();
						if(start<sourceStrs.length()){
							oldChar=sourceStrs.substring(start);
							list.add(keyvalue[0]+oldChar);
						}else{
							list.add(keyvalue[0]+"NULL");
						}
					}
				}else{
					//每行数据按分隔符分组
					String[] sourceStrs = sourceStr.split(keyvalue[1],-1);
					for(int j=0;j<sourceStrs.length-1;j++){
						if(!sourceStrs[j].equals("")&&sourceStrs[j].indexOf(keyvalue[0])>-1){
							start = sourceStrs[j].indexOf(keyvalue[0])+keyvalue[0].length();
							if(start<sourceStrs[j].length()){
								oldChar=sourceStrs[j].substring(start);
								list.add(keyvalue[0]+oldChar);
							}else{
								list.add(keyvalue[0]+"NULL");
							}
						}
					}
				}
			}
		}
	}
	/**
	 * 
	 */
	@RequestMapping("querySelectOption")
	public void querySelectOption(){
		System.out.println("servlet初始化");
		try {
			System.out.println("正在加载配置文件：system.properties");
			systemProps.load(this.getClass().getResourceAsStream("/system.properties"));
			System.out.println("加载配置文件（system.properties）成功");
			list = new ArrayList();
			if(systemProps.getProperty("oracle9i_home")!=null&&!"".equals(systemProps.getProperty("oracle9i_home"))){
				list.add(systemProps.getProperty("oracle9i_home"));
			}
			if(systemProps.getProperty("oracle10g_home")!=null&&!"".equals(systemProps.getProperty("oracle10g_home"))){
				list.add(systemProps.getProperty("oracle10g_home"));
			}
			if(systemProps.getProperty("oracle11g_home")!=null&&!"".equals(systemProps.getProperty("oracle11g_home"))){
				list.add(systemProps.getProperty("oracle11g_home"));
			}
			if(systemProps.getProperty("oracle12c_home")!=null&&!"".equals(systemProps.getProperty("oracle12c_home"))){
				list.add(systemProps.getProperty("oracle12c_home"));
			}
			this.easyui_outJsonList(list);
		} catch (IOException e) {
			System.out.println("加载配置文件（system.properties）失败");
			e.printStackTrace();
		}
	}
}
