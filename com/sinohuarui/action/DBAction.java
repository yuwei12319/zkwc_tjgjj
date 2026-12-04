package com.sinohuarui.action;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import com.sinohuarui.dao.DBTaskDao;
import com.sinohuarui.model.DBTask;
import com.sinohuarui.utils.DateUtil;
import com.sinohuarui.utils.MD5Util;
import com.zhhr.entity.UsersGroup;

/**
 * 数据操作任务处理Action
 * @author miaofei
 *
 */
public class DBAction extends HttpServlet {
	
	private static final long serialVersionUID = 1L;
	private static Properties systemProps = new Properties();
	// 保存文件的目录
	private static String PATH_DMP_EXP = "/";
	// 存放临时文件的目录
	private static String PATH_LOG_EXP = "/";
	private static String PATH_DMP_IMP = "/";
	private static String PATH_LOG_IMP = "/";
	private HttpSession session ;
	private static final Logger logger = Logger.getLogger(DBAction.class);  
	public void init(ServletConfig config) throws ServletException {
		logger.info("servlet初始化");
		try {
			logger.info("正在加载配置文件：system.properties");
			systemProps.load(this.getClass().getResourceAsStream("/system.properties"));
			logger.info("加载配置文件（system.properties）成功");
			//serverurl=systemProps.getProperty("serverurl");
//			PATH_FOLDER = config.getServletContext().getRealPath("/upload");
			// 存放临时文件的目录,存放xxx.tmp文件的目录
//			TEMP_FOLDER = config.getServletContext().getRealPath("/uploadTemp");
		} catch (IOException e) {
			logger.error("加载配置文件（system.properties）失败");
			e.printStackTrace();
		}
		super.init(config);
	}
	/**
	 * 获取12位随机字符
	 * @param length
	 * @return
	 */
	public static String getRandomString(int length) { //length表示生成字符串的长度
	    String base = "abcdefghijklmnopqrstuvwxyz0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";   
	    Random random = new Random();   
	    StringBuffer sb = new StringBuffer();   
	    for (int i = 0; i < length; i++) {   
	        int number = random.nextInt(base.length());   
	        sb.append(base.charAt(number));   
	    }   
	    return sb.toString();   
	}  
	protected void doPost(HttpServletRequest request,HttpServletResponse response){
		session = request.getSession();
		doGet(request,response);
	}

	public void doGet(HttpServletRequest request, HttpServletResponse response){
		response.setCharacterEncoding("UTF-8");  
	    response.setContentType("text/json; charset=utf-8");  
	    response.setHeader("Cache-Control", "no-cache");
		String methodName = request.getParameter("method");
		UsersGroup  usersGroup = (UsersGroup)session.getAttribute("usersGroup");
		if(usersGroup!=null){
			//导出DMP路径
			PATH_DMP_EXP = usersGroup.getAttribute1();
			PATH_LOG_EXP = usersGroup.getAttribute2();
			PATH_DMP_IMP = usersGroup.getAttribute3();
			PATH_LOG_IMP = usersGroup.getAttribute4();
		}
		if(methodName != null && methodName.equals("logContentShow")){
			logContentShow(request,response);
		}else{
			PrintWriter out = null;
			JSONObject jsonObject=new JSONObject();
			JSONArray jsonArray=null;
			
			if(methodName != null && methodName.equals("import")){//数据导入
				jsonObject=importData(request,response);
			}else if(methodName != null && methodName.equals("export")){//数据导出
				jsonObject=exportData(request,response);
			}else if(methodName != null && methodName.equals("dbTaskPage")){//数据操作任务分页数据
				jsonObject=getListByPage(request,response);
			}else if(methodName != null && methodName.equals("deleteTask")){//删除数据操作任务
				jsonObject=deleteTask(request,response);
			}else if(methodName != null && methodName.equals("verifyFile")){//校验数据库导出文件操
				jsonObject=verifyFile(request,response);
			}else if(methodName != null && methodName.equals("fileTree")){//文件树型结构
				jsonArray=fileTree(request,response);
			}else if(methodName != null && methodName.equals("getPathDmpExp")){//获取目录
				jsonObject.put("pathdmpexp", PATH_DMP_EXP);
			}else if(methodName != null && methodName.equals("getPathLogExp")){//获取目录
				jsonObject.put("pathlogexp", PATH_LOG_EXP);
			}
			
			
			try {
				out = response.getWriter();
				if(jsonObject!=null&&!(jsonObject.isNullObject()||jsonObject.isEmpty())){
					out.write(jsonObject.toString());
				}else if(jsonArray!=null&&!(jsonArray.isEmpty())){
					out.write(jsonArray.toString());
				}
			} catch (Exception e) {
				e.printStackTrace();
				logger.error("信息写入json返回到页面失败"+e);
			}finally{
				if(out!=null){
					out.close();
				}
			}
		}
	}

	public String getServletInfo() {
		return "这是前段代理所生成代理方法，用来转发前段请求到后台服务器中，避免直接调用产生的跨域问题.";
	}
	
	/**
	 * 删除数据操作任务
	 * @param request
	 * @param response
	 * @return
	 */
	public JSONObject deleteTask(HttpServletRequest request,HttpServletResponse response){
		JSONObject jsonObject=new JSONObject();
		DBTaskDao dbTaskDao=new DBTaskDao();
		String id=request.getParameter("id");
		dbTaskDao.deleteDBTask(id);  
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
		DBTaskDao dbTaskDao=new DBTaskDao();
		String rows=request.getParameter("rows");//每页显示的记录数
		String page=request.getParameter("page");//当前页码
		String taskName=request.getParameter("taskName");//任务名称
		String taskType=request.getParameter("taskType");//类型
		String taskState=request.getParameter("taskState");//状态
		String startTime=request.getParameter("startTime");//开始时间
		String endTime=request.getParameter("endTime");//结束时间

		long total =dbTaskDao.getDBTaskTotal(taskName,taskType,taskState,startTime,endTime);  
        List<DBTask> items =dbTaskDao.getDBTaskListByPage(page, rows,taskName,taskType,taskState,startTime,endTime);  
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
	public JSONObject exportData(HttpServletRequest request,HttpServletResponse response){
		JSONObject jsonObject=new JSONObject();
		String dbUser = request.getParameter("dbUser");
		String dbPassword = request.getParameter("dbPassword");
		String appUser = request.getParameter("appUser");
		String taskName = request.getParameter("taskName");
		
		String ip = request.getParameter("ip");
		String port = request.getParameter("port");
		String serviceName = request.getParameter("serviceName");
		
		String client = request.getParameter("client");
//		String serviceNameE = request.getParameter("serviceNameE");
//		String path_dmp_exp = PATH_DMP_EXP;
//		String path_log_exp = PATH_LOG_EXP;
		
		String autoRadomCode = getRandomString(12);//12位随机码
		
		String cmd = null;
		String linux_cmd00 = null;
		String win_cmd = null;
		String linux_cmd = null;
		String filename = null;
		String oracle_home_exp_select = null;
		
		oracle_home_exp_select = systemProps.getProperty(client+"_home");
		//1、该表的当前实际占用空间尺寸。2、或者该表曾经的最大占用空间尺寸，且高水位标记没有降下来。
//		String compress = StringUtils.defaultIfEmpty(request.getParameter("compress"),"n");//压缩
		//表示直接路径导出， 比普通路径导出速度快很多，可能会报错
//		String direct = StringUtils.defaultIfEmpty(request.getParameter("direct"),"n");//兼容
		//CONSTRAINTS=y则导出约束条件，为n则不导出。约束类型包括K，F，C等
//		String constraints = StringUtils.defaultIfEmpty(request.getParameter("constraints"),"n");//约束
		//GRANTS 是权限的意思，在你导出的目标数据库中可能会有一些表的如select 权限等赋给了别的用户【GRANTS=Y】的意思是：导出的时候将这些权限导出，导入的时候将这些权限导入。
//		String grants = StringUtils.defaultIfEmpty(request.getParameter("grants"),"n");//授权
		//
//		String indexes = StringUtils.defaultIfEmpty(request.getParameter("indexes"),"n");//索引
		//
//		String rows = StringUtils.defaultIfEmpty(request.getParameter("rows"),"n");//行数
		//
//		String triggers = StringUtils.defaultIfEmpty(request.getParameter("triggers"),"n");//触发器
		
//		if(client.equals("ORACLE10")){//exp格式导出--oracle10

//		}else {//expdp格式导出--oracle11
//			cmd="expdp "+dbUser+"/"+dbPassword+"@"+ip+":"+port+"/"+serviceName+" dumpfile=shiti.dmp full=y";
//		}
		
		cmd="exp "+dbUser+"/"+dbPassword+"@"+ip+":"+port+"/"+serviceName+" file=FILE_PATH owner="+appUser+" log=LOG_FILE ";
//		+ "compress="+compress+" direct="+direct+" constraints="+constraints+" grants="+grants
//		+" indexes="+indexes+" rows="+rows+" triggers="+triggers;//systemProps.getProperty("export_cmd");
		filename=DateUtil.getCurrenDateTime2()+"_"+ip.replace(".","_")+"_"+appUser;
		//改变可执行的oracle客户端环境
		
		if(System.getProperty("os.name").toLowerCase().startsWith("win")){  
			win_cmd = cmd.replace("FILE_PATH", PATH_DMP_EXP+filename+".dmp").replace("LOG_FILE", PATH_LOG_EXP+filename+".log");//替换源文件目录与日志文件目录
//			linux_cmd00 = "export ORACLE_HOME="+oracle_home_exp_select;
//			linux_cmd = cmd.replace("FILE_PATH", PATH_DMP_EXP+filename+".dmp").replace("LOG_FILE", PATH_LOG_EXP+filename+".log");//替换源文件目录与日志文件目录
//			if(oracle_home_exp_select!=null&&!"".equals(oracle_home_exp_select)){
//				linux_cmd = oracle_home_exp_select+"/bin/"+linux_cmd;
//			}
		}else{
			linux_cmd00 = "export ORACLE_HOME="+oracle_home_exp_select;
			linux_cmd = cmd.replace("FILE_PATH", PATH_DMP_EXP+filename+".dmp").replace("LOG_FILE", PATH_LOG_EXP+filename+".log");//替换源文件目录与日志文件目录
			if(oracle_home_exp_select!=null&&!"".equals(oracle_home_exp_select)){
				linux_cmd = oracle_home_exp_select+"/bin/"+linux_cmd;
			}
			
		}
		
//		cmd=cmd.replace("FILE_PATH", PATH_DMP_EXP+path_dmp_exp+File.separator+"export"+File.separator+filename+".dmp").replace("LOG_FILE", PATH_LOG_EXP+path_log_exp+File.separator+"log"+File.separator+filename+".log");//替换源文件目录与日志文件目录
		
		//定义变量导出路径
		
		logger.info("linux_cmd00:====="+linux_cmd00);
		logger.info("linux_cmd:====="+linux_cmd);
		logger.info("win_cmd:====="+win_cmd);
		DBTask dbTask=new DBTask();
		dbTask.setTaskId(filename);
		dbTask.setTaskName(taskName);
		dbTask.setAppUser(appUser);
		dbTask.setDbUser(dbUser);
		dbTask.setDbPassword(dbPassword);
       
		dbTask.setIp(ip);
		dbTask.setPort(port);
		dbTask.setServiceName(serviceName);
       
		dbTask.setCreateTime(DateUtil.getCurrenDateTime());
		dbTask.setAutoRadomCode(autoRadomCode);
		String ss = MD5Util.md5(autoRadomCode+"_"+ip+"_"+appUser+"_"+dbTask.getCreateTime());
		dbTask.setVerifyCode(ss);
       
		dbTask.setFilePath(PATH_DMP_EXP+filename+".dmp");
		dbTask.setLogPath(PATH_LOG_EXP+filename+".log");
		dbTask.setState(3);
		dbTask.setType(0);
		dbTask.setCmd(cmd);
		DBTaskDao dbTaskDao=new DBTaskDao();
       //保存任务到数据库
	    try {
	    	dbTaskDao.saveDBTask(dbTask);
	    	
		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
			logger.error(e1);
			jsonObject.put("message","任务信息保存失败!");
			return jsonObject;
		}
	    
	    try {
    	   
    	   dbTask.setStartTime(DateUtil.getCurrenDateTime());
    	   dbTask.setState(2);
    	   dbTaskDao.updateDBTask(dbTask);
    	   
    	   Runtime run = Runtime.getRuntime();
           Process process = null;
//           InputStream in = null; 
           BufferedReader read = null;
           String result = null;
         //判断操作类型
    	   if(System.getProperty("os.name").toLowerCase().startsWith("win")){  
    		   try{
    			   process = run.exec("cmd.exe /k start " + win_cmd);
    			   String[] cmdA= { "/bin/sh", "-c", linux_cmd00+";"+linux_cmd };  
	    		   logger.info(cmdA[2]);
	    		   InputStream in = process.getErrorStream();
    			   InputStreamReader inr = new InputStreamReader(in);
    			   read = new BufferedReader(inr);
    			   String line = null;
    			   while((line = read.readLine())!=null){
    				   logger.info(line);
    			   }
    			   int exitVal = process.waitFor();
    		   }catch(Exception e){
    			   e.printStackTrace();
    			   
    			   logger.error(dbTask.getDbUser()+"-"+dbTask.getCreateTime()+"-"+dbTask.getIp()+"-"+dbTask.getFilePath()+"-"+dbTask.getAppUser()+"-导出失败");
    			   logger.error(e);
    			   process.getOutputStream().close();
    			   process.getInputStream().close();
    			   process.getErrorStream().close();
    			   
    			   dbTask.setEndTime(DateUtil.getCurrenDateTime());
    	           dbTask.setState(0);
    	           dbTask.setMessage("用户["+appUser+"]数据导出失败!");
    	           try{
    	        	   dbTaskDao.updateDBTask(dbTask);
    	           }catch(Exception e1){
    	        	   e1.printStackTrace();
    	        	   logger.error(e1);
    	           }
    			   jsonObject.put("message","用户["+appUser+"]数据导出命令执行失败!");
    	           jsonObject.put("message","导出任务信息更新失败!");
    	           
    			   return jsonObject;
    		   }
    		 
    	   }else{
    		   try{
    			   String[] cmdA= { "/bin/sh", "-c", linux_cmd00+";"+linux_cmd };  
        		   process =Runtime.getRuntime().exec(cmdA);
        		   InputStream in = process.getErrorStream();
    			   InputStreamReader inr = new InputStreamReader(in);
    			   read = new BufferedReader(inr,4096);
    			   String line = null;
    			   while((line = read.readLine())!=null){
    				   logger.info(line);
    			   }
    			   int exitVal = process.waitFor();
    		   }catch(Exception e){
    			   e.printStackTrace();
    			   
    			   logger.error(dbTask.getDbUser()+"-"+dbTask.getCreateTime()+"-"+dbTask.getIp()+"-"+dbTask.getFilePath()+"-"+dbTask.getAppUser()+"-导出失败");
    			   logger.error(e);
    			   process.getOutputStream().close();
    			   process.getInputStream().close();
    			   process.getErrorStream().close();
    			   
    			   dbTask.setEndTime(DateUtil.getCurrenDateTime());
    	           dbTask.setState(0);
    	           dbTask.setMessage("用户["+appUser+"]数据导出失败!");
    	           try{
    	        	   dbTaskDao.updateDBTask(dbTask);
    	           }catch(Exception e1){
    	        	   e1.printStackTrace();
    	        	   logger.error(e1);
    	           }
    			   jsonObject.put("message","用户["+appUser+"]数据导出命令执行失败!");
    	           jsonObject.put("message","导出任务信息更新失败!");
    	           
    			   return jsonObject;
    		   } 
    		   
    	   }
           dbTask.setEndTime(DateUtil.getCurrenDateTime());
           dbTask.setState(1);
           dbTask.setMessage("用户["+appUser+"]数据导出完成!");
           dbTaskDao.updateDBTask(dbTask);
           
           if(process != null){
        	   process = null;
           }
           
           jsonObject.put("message","用户["+appUser+"]数据导出完成!");
           jsonObject.put("filepath", PATH_DMP_EXP+filename+".dmp");
           jsonObject.put("logpath", PATH_LOG_EXP+filename+".log");
           //用户名(登陆用户)+时间+ip+导出文件名+成功/失败
           logger.info(dbTask.getDbUser()+"-"+dbTask.getCreateTime()+"-"+dbTask.getIp()+"-"+dbTask.getFilePath()+"-"+dbTask.getAppUser()+"-导出完成");
       } catch (Exception e) {
           e.printStackTrace();
           logger.error(e);
           dbTask.setEndTime(DateUtil.getCurrenDateTime());
           dbTask.setState(0);
           dbTask.setMessage("用户["+appUser+"]数据导出失败!");
           try{
        	   dbTaskDao.updateDBTask(dbTask);
           }catch(Exception e1){
        	   e1.printStackTrace();
        	   logger.error(e1);
           }
		   jsonObject.put("message","用户["+appUser+"]数据导出命令执行失败!");
           jsonObject.put("message","导出任务信息更新失败!");
           logger.error(dbTask.getDbUser()+"-"+dbTask.getCreateTime()+"-"+dbTask.getIp()+"-"+dbTask.getFilePath()+"-"+dbTask.getAppUser()+"-导出失败");
       }
	   return jsonObject;
   }
	
    /**
     * 数据导入
     * @param request
     * @param response
     * @param dbuser
     * @param dbpassword
     * @param appuser
     * @return
     * @throws Exception
     */
	public JSONObject importData(HttpServletRequest request,HttpServletResponse response){
		try {
			request.setCharacterEncoding("utf-8");
		} catch (UnsupportedEncodingException e2) {
			// TODO Auto-generated catch block
			e2.printStackTrace();
			logger.error(e2);
		} // 设置编码
		response.setCharacterEncoding("utf-8");
		response.setContentType("text/html;charset=UTF-8");
		
		JSONObject jsonObject=new JSONObject();
		String dbUser = request.getParameter("dbUser");
		String dbPassword = request.getParameter("dbPassword");
		String fromUser = request.getParameter("fromUser");
		String toUser = request.getParameter("toUser");
		String taskName=request.getParameter("taskName");
		String ip = request.getParameter("ip");
		String port = request.getParameter("port");
		String serviceName = request.getParameter("serviceName");

		String client = request.getParameter("client");
		String oracle_home_imp_select = systemProps.getProperty(client+"_home");
		
		String path_dmp_imp = request.getParameter("path");
		String linux_cmd00 = null;
		String cmd = null;
		String linux_cmd = null;
		String win_cmd = null;
		String logName = null;
		String fileName = null;
//		String compile = StringUtils.defaultIfEmpty(request.getParameter("compile"),"n");//编译
//		String ignore = StringUtils.defaultIfEmpty(request.getParameter("ignore"),"n");//忽略
//		String commit = StringUtils.defaultIfEmpty(request.getParameter("commit"),"n");//提交
//		String constraints = StringUtils.defaultIfEmpty(request.getParameter("constraints"),"n");//约束
//		String indexes = StringUtils.defaultIfEmpty(request.getParameter("indexes"),"n");//索引
//		String rows = StringUtils.defaultIfEmpty(request.getParameter("rows"),"n");//行数
//		String show = StringUtils.defaultIfEmpty(request.getParameter("show"),"n");//显示
		
		
		File file=new File(path_dmp_imp.replace("|", File.separator));
		
		if(file.isDirectory()){
			 jsonObject.put("message","请选择导入文件!");
		}else{
			
//			if(client.equals("ORACLE10")){//exp格式导出--oracle10
				
//			} else {//expdp格式导出--oracle11
				
//			}
			
			cmd="imp "+dbUser+"/"+dbPassword+"@"+ip+":"+port+"/"+serviceName;
			if(StringUtils.isNotEmpty(fromUser)){
				cmd+=" fromuser="+fromUser;
			}
			cmd+=" touser="+toUser+" file=FILE_PATH log=LOG_PATH ignore=y ";
//					+" compile="+compile+" ignore="+ignore+" commit="+commit+" constraints="+constraints+" indexes="+indexes
//					+" rows="+rows+" show="+show;//systemProps.getProperty("import_cmd");
			
			logName=DateUtil.getCurrenDateTime2()+"_"+ip.replace(".","_")+"_"+toUser;
			fileName=file.getName();
			cmd=cmd.replace("FILE_PATH", PATH_DMP_IMP+fileName).replace("LOG_PATH", PATH_LOG_IMP+logName+".log");//替换源文件目录与日志文件目录;
			
			if(System.getProperty("os.name").toLowerCase().startsWith("win")){ 
				win_cmd = cmd;
			}else{
				linux_cmd00 = "export ORACLE_HOME="+oracle_home_imp_select;
				if(oracle_home_imp_select!=null&&!"".equals(oracle_home_imp_select)){
					linux_cmd = oracle_home_imp_select+"/bin/"+cmd;
				}else{
					linux_cmd = cmd;
				}
			}
			
//			if(System.getProperty("os.name").toLowerCase().startsWith("win")){  
//				win_cmd = cmd.replace("FILE_PATH", PATH_DMP_EXP+path_dmp_exp+filename+".dmp").replace("LOG_FILE", PATH_LOG_EXP+path_log_exp+filename+".log");//替换源文件目录与日志文件目录
//			}else{
//				linux_cmd00 = "export ORACLE_HOME="+oracle_home;
//				linux_cmd = cmd.replace("FILE_PATH", PATH_DMP_EXP+path_dmp_exp+filename+".dmp").replace("LOG_FILE", PATH_LOG_EXP+path_log_exp+filename+".log");//替换源文件目录与日志文件目录
//				linux_cmd = oracle_home+"/bin/"+linux_cmd;
//			}
			
			DBTask dbTask=new DBTask();
			dbTask.setTaskId(file.getName());
			dbTask.setTaskName(taskName);
			dbTask.setAppUser(fromUser+"-"+toUser);
			dbTask.setDbUser(dbUser);
			dbTask.setDbPassword(dbPassword);
			
			dbTask.setIp(ip);
			dbTask.setPort(port);
			dbTask.setServiceName(serviceName);
			
			dbTask.setCreateTime(DateUtil.getCurrenDateTime());
			
			dbTask.setFilePath((PATH_DMP_IMP+fileName+".dmp").replace("|", "/"));
		    dbTask.setLogPath(PATH_LOG_IMP+logName+".log");
			dbTask.setState(3);
			dbTask.setType(1);
			dbTask.setCmd(cmd);
			DBTaskDao dbTaskDao=new DBTaskDao();
	       //保存任务到数据库
		    try {
		    	dbTaskDao.saveDBTask(dbTask);
			} catch (SQLException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
				logger.error(e1);
			}
		   Runtime run = Runtime.getRuntime();
	       try {
	    	   dbTask.setStartTime(DateUtil.getCurrenDateTime());
	    	   dbTask.setState(2);
	    	   dbTaskDao.updateDBTask(dbTask);
	    	   Process process = null;
//	           InputStream in = null; 
//	           BufferedReader read = null;
	           String result = null;
	    	   //判断操作类型
	           logger.info("linux_cmd00:======"+linux_cmd00);
	           logger.info("linux_cmd:======"+linux_cmd);
	           logger.info("win_cmd:======"+win_cmd);
	    	   if(System.getProperty("os.name").toLowerCase().startsWith("win")){  
	    		   try{
	    			   process = run.exec("cmd.exe /k start " + win_cmd); 
//方案1
//	    			   process.waitFor();
//	        		   in = process.getInputStream();  
//	        		   read = new BufferedReader(new InputStreamReader(in));  
//	        		   result = read.readLine();  
//	        		   System.out.println("INFO:"+result); 
//方案2：可实现，长时间等待
	    			   InputStream in = process.getErrorStream();
	    			   InputStreamReader inr = new InputStreamReader(in);
	    			   BufferedReader read = new BufferedReader(inr,4096);
	    			   String line = null;
	    			   while((line = read.readLine())!=null)
	    			   logger.info(read);
	    			   int exitVal = process.waitFor();
//方案3，建立监听线程
//	    			   WatchThread wt = new WatchThread(process); 
//	    			   wt.start(); 
//	    			   process.waitFor();
//	    			   ArrayList<String> commandStream = wt.getStream(); 
//	    			   wt.setOver(true);
	    			   
	    		   }catch(Exception e){
	    			   e.printStackTrace();
	    			   logger.error(e);
	    			   process.getOutputStream().close();
	    			   process.getInputStream().close();
	    			   process.getErrorStream().close();
	    			   dbTask.setEndTime(DateUtil.getCurrenDateTime());
	    	           dbTask.setState(0);
	    	           dbTask.setMessage("数据导入到用户["+toUser+"]失败!");
	    	           try{
	    	        	   dbTaskDao.updateDBTask(dbTask);
	    	           }catch(Exception e1){
	    	        	   e1.printStackTrace();
	    	        	   logger.error(e1);
	    	           }
	    	           
	    	           jsonObject.put("message","数据导入到用户["+toUser+"]失败!");
	    	           logger.error(dbTask.getDbUser()+"-"+dbTask.getCreateTime()+"-"+dbTask.getIp()+"-"+dbTask.getFilePath()+"-"+dbTask.getAppUser()+"-导入完成");
	    	           return jsonObject;
	    		   }
	    		   
	    		   
	    	   }else{
	    		   try{
	    			   String[] cmdA= { "/bin/sh", "-c", linux_cmd00+";"+linux_cmd };  
		    		   logger.info(cmdA[2]);
		    		   process =Runtime.getRuntime().exec(cmdA);
		    		   InputStream in = process.getErrorStream();
	    			   InputStreamReader inr = new InputStreamReader(in);
	    			   BufferedReader read = new BufferedReader(inr,4096);
	    			   String line = null;
	    			   while((line = read.readLine())!=null){
	    				   logger.info(line);
	    			   }
	    			   int exitVal = process.waitFor();
	    		   }catch(Exception e){
	    			   e.printStackTrace();
	    			   logger.error(e);
	    			   process.getOutputStream().close();
	    			   process.getInputStream().close();
	    			   process.getErrorStream().close();
	    			   dbTask.setEndTime(DateUtil.getCurrenDateTime());
	    	           dbTask.setState(0);
	    	           dbTask.setMessage("数据导入到用户["+toUser+"]失败!");
	    	           try{
	    	        	   dbTaskDao.updateDBTask(dbTask);
	    	           }catch(Exception e1){
	    	        	   e1.printStackTrace();
	    	        	   logger.error(e1);
	    	           }
	    	           
	    	           jsonObject.put("message","数据导入到用户["+toUser+"]失败!");
	    	           logger.error(dbTask.getDbUser()+"-"+dbTask.getCreateTime()+"-"+dbTask.getIp()+"-"+dbTask.getFilePath()+"-"+dbTask.getAppUser()+"-导入完成");
	    	           return jsonObject;
	    		   }
	    		   
	    	   } 
	           
	           dbTask.setEndTime(DateUtil.getCurrenDateTime());
	           dbTask.setState(1);
	           dbTask.setMessage("数据导入到用户["+toUser+"]成功!");
	           dbTaskDao.updateDBTask(dbTask);
	           
	           if(process != null){
	        	   process = null;
	           }
	           
	           jsonObject.put("message","数据导入到用户["+toUser+"]成功!");
	           jsonObject.put("filepath", PATH_DMP_EXP+fileName);
	           jsonObject.put("logpath", PATH_LOG_EXP+logName+".log");
	           logger.info(dbTask.getDbUser()+"-"+dbTask.getCreateTime()+"-"+dbTask.getIp()+"-"+dbTask.getFilePath()+"-"+dbTask.getAppUser()+"-导入完成");
	       } catch (Exception e) {
	           e.printStackTrace();
	           logger.error(e);
	           dbTask.setEndTime(DateUtil.getCurrenDateTime());
	           dbTask.setState(0);
	           dbTask.setMessage("数据导入到用户["+toUser+"]失败!");
	           try{
	        	   dbTaskDao.updateDBTask(dbTask);
	           }catch(Exception e1){
	        	   e1.printStackTrace();
	        	   logger.error(e1);
	           }
	           
	           jsonObject.put("message","数据导入到用户["+toUser+"]失败!");
	           logger.error(dbTask.getDbUser()+"-"+dbTask.getCreateTime()+"-"+dbTask.getIp()+"-"+dbTask.getFilePath()+"-"+dbTask.getAppUser()+"-导入完成");
	           return jsonObject;
	       }
		}
		return jsonObject;
	}
	
	
	public JSONObject verifyFile(HttpServletRequest request,HttpServletResponse response){
		JSONObject jsonObject=new JSONObject();
		String fileName=request.getParameter("fileName");
		String lastModifyTime=request.getParameter("lastModifyTime");
		String taskId=fileName.substring(0,fileName.indexOf("."));
		DBTaskDao dbTaskDao=new DBTaskDao();
		DBTask t = dbTaskDao.getDBTaskByTaskId(taskId);
		if(t==null){
			jsonObject.put("message","源文件不存在，请查看!");
			jsonObject.put("state", "0");
		}else{
			logger.info(DateUtil.dateTimeFormatter(new Date(Long.parseLong(lastModifyTime))));
			String code=MD5Util.md5(t.getAutoRadomCode()+"_"+t.getIp()+"_"+t.getAppUser()+"_"+t.getCreateTime());
			if(t.getVerifyCode().equals(code)){
				jsonObject.put("message","文件校验成功!");
				jsonObject.put("task", t);
				jsonObject.put("state", "1");
			}else{
				jsonObject.put("message","源文件可能发生改变，请查看!");
				jsonObject.put("state", "0");
			}
		}
        return jsonObject;
	}
	
	public void logContentShow(HttpServletRequest request,HttpServletResponse response){
		try{
			String logpath = (String)request.getParameter("path");
			FileInputStream in=new FileInputStream(logpath);
			BufferedReader inn = new BufferedReader(new InputStreamReader(in,"UTF-8"));
			StringBuffer theText = new StringBuffer("");
			String temp;
			while ((temp = inn.readLine()) != null){
				theText.append(temp+"<br>");
			}
			in.close();
			request.setAttribute("logView", theText.toString());
			request.getRequestDispatcher("/jsp/newwork/logShow.jsp").forward(request, response);
		}catch(Exception e){
			e.printStackTrace();
			logger.error(e);
		}finally{
			
		}
	}
	
	public JSONArray fileTree(HttpServletRequest request,HttpServletResponse response){
//		String path = systemProps.getProperty("dmp_path");
		String path_dmp_imp = PATH_DMP_IMP;
		File file = new File(path_dmp_imp);
		JSONArray array=new JSONArray();
  	   	if (!file.isDirectory()) {
	  	   	array.add("{'id':'|','text':'"+file.getName()+"'}");
  	   	} else{
			String[] filelist1 = file.list();
			JSONArray array1=new JSONArray();
			for (int i = 0; i < filelist1.length; i++) {
				File file1 = new File(path_dmp_imp +File.separator + filelist1[i]);
				if(!file1.isDirectory()){
					array1.add("{'id':'|" + filelist1[i]+"','text':'"+file1.getName()+"'}");
				}else{
					String[] filelist2 = file1.list();
					JSONArray array2=new JSONArray();
					for (int j = 0; j < filelist2.length; j++) {
						File file2 = new File(path_dmp_imp + File.separator + filelist1[i] + File.separator + filelist2[j]);
						array2.add("{'id':'|"+filelist1[i] + "|" + filelist2[j]+"','text':'"+file2.getName()+"'}");
					}
					array1.add("{'id':'|" + filelist1[i]+"','text':'"+file1.getName()+"','children':"+array2+"}");
				}
			}
			array.add("{'id':'|','text':'"+file.getName()+"','children':"+array1+"}");	
 		}
        return array;
	}

}
