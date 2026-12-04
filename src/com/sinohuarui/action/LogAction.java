package com.sinohuarui.action;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.log4j.Logger;
import net.sf.json.JSONObject;

import com.sinohuarui.dao.LogTaskDao;
import com.sinohuarui.model.LogTask;
import com.sinohuarui.utils.DateUtil;
import com.sinohuarui.utils.FileUtil;

/**
 * 数据操作任务处理Action
 * @author miaofei
 *
 */
public class LogAction extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static Properties systemProps = new Properties();
	private HttpSession session = null;
	// 保存文件的目录
	private static String PATH_FOLDER = "/";
	//日志管理
	private static final Logger logger = Logger.getLogger(LogAction.class);  
	public void init(ServletConfig config) throws ServletException {
		logger.info("servlet初始化");
		try {
			logger.info("正在加载配置文件：system.properties");
			logger.info("正在加载配置文件：system.properties");
			systemProps.load(this.getClass().getResourceAsStream("/system.properties"));
			logger.info("加载配置文件（system.properties）成功");
			logger.info("加载配置文件（system.properties）成功");
//			serverurl=systemProps.getProperty("serverurl");
//			PATH_FOLDER =systemProps.getProperty("log_path");
			// 存放临时文件的目录,存放xxx.tmp文件的目录
		} catch (IOException e) {
			e.printStackTrace();
			logger.error("加载配置文件（system.properties）失败"+e);
			
		}
		super.init(config);
	}
	
	protected void doPost(HttpServletRequest request,HttpServletResponse response){
//		logActionDoGet(request,response);
		session = request.getSession();
		doGet(request,response);
	}
//	@RequestMapping("logAction")
	public void doGet(HttpServletRequest request, HttpServletResponse response){
		response.setCharacterEncoding("UTF-8");  
	    response.setContentType("text/json; charset=utf-8");  
	    response.setHeader("Cache-Control", "no-cache");
	    //处理日志路径
	    PATH_FOLDER = session.getAttribute("groupattribute3").toString();
		String methodName = request.getParameter("method");
		PrintWriter out = null;
		JSONObject jsonObject=new JSONObject();
		if(methodName != null && methodName.equals("doReplace")){//处理日志文件
			jsonObject=doReplace(request,response);
		}else if(methodName != null && methodName.equals("logTaskPage")){//日志文件处理任务分页数据
			jsonObject=getListByPage(request,response);
		}else if(methodName != null && methodName.equals("deleteLogTask")){//删除处理日志文件任务
			jsonObject=deleteTask(request,response);
		}else if(methodName != null && methodName.equals("getPath")){//获取目录
			jsonObject.put("path", PATH_FOLDER);
		}
		
		try {
			out = response.getWriter();
			if(!(jsonObject.isNullObject()||jsonObject.isEmpty())){
				out.write(jsonObject.toString());
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(out!=null){
				out.close();
			}
		}
	}

	public String getServletInfo() {
		return "这是前段代理所生成代理方法，用来转发前段请求到后台服务器中，避免直接调用产生的跨域问题.";
	}

	public void destory() {
	}
	
	/**
	 * 删除数据操作任务
	 * @param request
	 * @param response
	 * @return
	 */
	public JSONObject deleteTask(HttpServletRequest request,HttpServletResponse response){
		JSONObject jsonObject=new JSONObject();
		LogTaskDao logTaskDao=new LogTaskDao();
		String id=request.getParameter("id");
		logTaskDao.deleteLogTask(id);  
        return jsonObject;
	}
	
	/**
	 * 根据列表分页查询
	 * @param request
	 * @param response
	 * @return
	 */
	public JSONObject getListByPage(HttpServletRequest request,HttpServletResponse response){
		JSONObject jsonObject=new JSONObject();
		LogTaskDao logTaskDao=new LogTaskDao();
		String rows=request.getParameter("rows");//每页显示的记录数
		String page=request.getParameter("page");//当前页码
		String taskName=request.getParameter("taskName");//任务名称
		String taskState=request.getParameter("taskState");//状态
		String startTime=request.getParameter("startTime");//开始时间
		String endTime=request.getParameter("endTime");//结束时间

		long total =logTaskDao.getLogTaskTotal(taskName,taskState,startTime,endTime);  
        List<LogTask> items =logTaskDao.getLogTaskListByPage(page, rows,taskName,taskState,startTime,endTime);  
        jsonObject.put("total", total);  
        jsonObject.put("rows", items);  
        return jsonObject;
	}
	
   /**
    * 数据导出
    * @param dbauser
    * @param dbapassword
    * @param appuser
    * @return 文件目录
    */
	public JSONObject doReplace(HttpServletRequest request,HttpServletResponse response){
		JSONObject jsonObject=new JSONObject();
		jsonObject.put("state", 0);
		String taskName = request.getParameter("taskName");
		String userName = request.getParameter("userName");
		String path1 = request.getParameter("path1");
		String keyValues = request.getParameter("keyValues");
		String[] files = request.getParameterValues("files[]");
		String filesn = "";
		for(int i=0;i<files.length;i++){
			filesn = filesn+files[i]+";";
		}
		
		LogTask logTask=new LogTask();
		logTask.setTaskId(DateUtil.getCurrenDateTime2());
		logTask.setTaskName(taskName);
		logTask.setUserName(userName);
		logTask.setPath(path1);
		logTask.setFilesName(filesn);
		logTask.setKeyValues(keyValues);
		logTask.setCreateTime(DateUtil.getCurrenDateTime());
		logTask.setState(3);
		LogTaskDao logTaskDao=new LogTaskDao();
       //保存任务到数据库
	    try {
	    	logTaskDao.saveLogTask(logTask);
		} catch (SQLException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
			logger.error(e1);
		}
       try {
    	   logTask.setStartTime(DateUtil.getCurrenDateTime());
    	   logTask.setState(2);
    	   logTaskDao.updateLogTask(logTask);
    	   File file = new File(path1);
    	   if (file.exists()&&!file.isDirectory()) {
				//String path = readfile.getPath();//文件路径
    		   if(FileUtil.canWrite(file)&&file.getName().toLowerCase().indexOf(".log")>-1){
					String absolutepath = file.getAbsolutePath();//文件的绝对路径
					//////// 开始挨个的读取文件  ////////
					BufferedReader bufReader = new BufferedReader(new InputStreamReader(new FileInputStream(absolutepath)));//数据流读取文件
					StringBuffer strBuffer = new StringBuffer();
					for (String temp = null; (temp = bufReader.readLine()) != null; temp = null) {
						temp=replaceStr(temp,keyValues);
						strBuffer.append(temp);
						strBuffer.append(System.getProperty("line.separator"));//行与行之间的分割
					}
					bufReader.close();
					PrintWriter printWriter = new PrintWriter(file.getPath());//替换后输出的文件位置（切记这里的E:/ttt 在你的本地必须有这个文件夹）
					printWriter.write(strBuffer.toString().toCharArray());
					printWriter.flush();
					printWriter.close();
    		   }
    	   } else if (file.isDirectory()){
    		   String[] filelist = file.list();
   				for (int i = 0; i < filelist.length; i++) {
   					for(int j = 0; j < files.length; j++){
   						if(filelist[i].equals(files[j])){
   							File readfile = new File(path1 + File.separator + filelist[i]);
   		   					if(readfile.exists()&&FileUtil.canWrite(readfile)&&readfile.getName().toLowerCase().indexOf(".log")>-1){
   			   					//String path = readfile.getPath();//文件路径
   			   					String absolutepath = readfile.getAbsolutePath();//文件的绝对路径
   			   					//////// 开始挨个的读取文件  ////////
   			   					BufferedReader bufReader = new BufferedReader(new InputStreamReader(new FileInputStream(absolutepath),"GBK"));//数据流读取文件
   			   					
   			   					StringBuffer strBuffer = new StringBuffer();
   			   					for (String temp = null; (temp = bufReader.readLine()) != null; temp = null) {
   			   						temp=replaceStr(temp,keyValues);
   			   						strBuffer.append(temp);
   			   						strBuffer.append(System.getProperty("line.separator"));//行与行之间的分割
   			   					}
   			   					bufReader.close();
   			   					PrintWriter printWriter = new PrintWriter(readfile.getPath());//替换后输出的文件位置（切记这里的E:/ttt 在你的本地必须有这个文件夹）
   			   					printWriter.write(strBuffer.toString().toCharArray());
   			   					printWriter.flush();
   			   					printWriter.close();
   		   					}
   						}
   					}
   					
   				}
   				logger.info("---------- 所有文件操作完毕 ----------");

    	   }
           
    	   logTask.setEndTime(DateUtil.getCurrenDateTime());
    	   logTask.setState(1);
    	   logTaskDao.updateLogTask(logTask);
           
    	   jsonObject.put("message","按照日志文件处理格式处理成功!");
           jsonObject.put("state", 1);
           logger.info(logTask.getUserName()+"-"+logTask.getCreateTime()+"-"+logTask.getFilesName()+"-"+logTask.getKeyValues()+"-完成");
       } catch (Exception e) {
           e.printStackTrace();
           logTask.setStartTime(DateUtil.getCurrenDateTime());
    	   logTask.setState(0);
    	   logger.error(e);
    	   //用户+时间+文件名+处理格式+成功/失败
    	   logger.error(logTask.getUserName()+"-"+logTask.getCreateTime()+"-"+logTask.getFilesName()+"-"+logTask.getKeyValues()+"-失败");
    	   try {
    		   logTaskDao.updateLogTask(logTask);
    	   } catch (SQLException e1) {
   			// TODO Auto-generated catch block
    		   e1.printStackTrace();
    		   logger.error(e1);
    	   }
    	   //用户+时间+替换文件+替换字段
    	   
       }
	   return jsonObject;
   }

	public String replaceStr(String sourceStr,String keyvalues){
//		String oldChar="";
		String newChar="";
		StringBuilder returnChar=new StringBuilder();
		int start=0;
		String[] array=keyvalues.split("#&#");
		for(int i=0;i<array.length;i++){
			//每个查询格式分为名称和分隔符
			if(i!=0){
				sourceStr = returnChar.toString();
				returnChar = new StringBuilder();
			}
			String[] keyvalue=array[i].split("#!#",-1);
			if(sourceStr.indexOf(keyvalue[0])>-1){
				if(keyvalue[1]==null||"".equals(keyvalue[1])){
					//每行数据按分隔符分组
					String sourceStrs = sourceStr;
					if(sourceStrs.indexOf(keyvalue[0])>-1){
						start = sourceStrs.indexOf(keyvalue[0])+keyvalue[0].length();
						if(start<sourceStrs.length()){
//							oldChar=sourceStrs[j].substring(start);
							newChar = sourceStrs.substring(0,start)+makeNewChar((sourceStrs.substring(start)).length())+keyvalue[1];
//							sourceStrs[j]=sourceStrs[j].replace(oldChar, newChar);
							returnChar.append(newChar);
						}
					}else{
						returnChar.append(sourceStrs+keyvalue[1]);
					}
				}else{
					//每行数据按分隔符分组
					String[] sourceStrs = sourceStr.split(keyvalue[1],-1);
					for(int j=0;j<sourceStrs.length-1;j++){
						if(sourceStrs[j].indexOf(keyvalue[0])>-1){
							start = sourceStrs[j].indexOf(keyvalue[0])+keyvalue[0].length();
							if(start<sourceStrs[j].length()){
//								oldChar=sourceStrs[j].substring(start);
								newChar = sourceStrs[j].substring(0,start)+makeNewChar((sourceStrs[j].substring(start)).length())+keyvalue[1];
//								sourceStrs[j]=sourceStrs[j].replace(oldChar, newChar);
								returnChar.append(newChar);
							}
						}else{
							returnChar.append(sourceStrs[j]+keyvalue[1]);
						}
					}
					returnChar.append(sourceStrs[sourceStrs.length-1]);
				}
				
			}else{
				returnChar.append(sourceStr);
			}
		}
		return returnChar.toString();
	}
	
	public String makeNewChar(int length){
		String newChar="";
		for(int i=0;i<length;i++){
			newChar+="*";
		}
		return newChar;
	}
}
