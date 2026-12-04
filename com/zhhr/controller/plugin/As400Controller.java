package com.zhhr.controller.plugin;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.annotation.Resource;
import javax.mail.search.RecipientStringTerm;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import plugin.engines.As400ResultCheckThread;
import sun.util.logging.resources.logging;

import com.as400.utils.As400Broker;
import com.core.utils.ConnectionBroker;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.ibm.db2.jcc.am.co;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.Task;
import com.zhhr.service.ParametersService;
import com.zhhr.service.TaskService;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.As400Failre;
import com.zhhr.vo.PageingList;

@Controller
@RequestMapping("/zx/As400")
public class As400Controller extends BaseController {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	
	private Logger logger = Logger.getLogger(As400Controller.class);
	
	@Resource
	private ParametersService paramterService;
	
	@Resource
	private TaskService taskService;
	
	@RequestMapping("/filareAs400")
	public void filareAs400(@RequestParam(required=false,defaultValue="1") Integer page,@RequestParam(required=false,defaultValue="") Integer rows,
			@RequestParam(required=false,defaultValue="") String sourceId,@RequestParam(required=false,defaultValue="") String search,@RequestParam(required=false,defaultValue="") String startDate,
			@RequestParam(required=false,defaultValue="") String endDate){
		Connection conn =null;
		Statement st = null;
		ResultSet rs = null;
		try {
			startDate = startDate+" 00:00:00";
			endDate = endDate+" 23:59:59";
			List list = new ArrayList();
			PageingList pageingList = new PageingList();
			ConnectionBroker cb = new ConnectionBroker();
			conn = cb.makeAs400Connection(sourceId);
			Parameters paramters = paramterService.selectParameterByName("AS400表用户");
			String schema = paramters.getValue();			
			
			String searchContent = " ";
			if(!searchContent.equals("")){
				searchContent = " and tminfo like '%"+ search +"%' ";
			}
			if(!startDate.equals("")){
				searchContent = searchContent+" and tmtz>'"+ startDate +"' ";
			}
			if(!endDate.equals("")){
				searchContent = searchContent+" and tmtz<'"+ endDate +"' ";
			}			
			String countSql = "select count(1) from " +schema+".tmlog where tminfo like '%faile%' " + searchContent;
			st=conn.createStatement();
			rs=st.executeQuery(countSql);
			int count =0;
			while(rs.next()){
				count = rs.getInt(1);
			}
			int startIndex = (page.intValue()-1)*rows.intValue()+1;
			int endIndex = (page.intValue()-1)*rows.intValue()+rows.intValue();
			
			StringBuffer stringBuffer = new StringBuffer();
			stringBuffer.append("select a.tmtz,a.tminfo from (");
			String sql ="select ROW_NUMBER() OVER(order by TMTZ desc) as ROWNUM,TMTZ as tmtz, TMINFO as tminfo from "+schema+".tmlog where tminfo like '%faile%' ";
			sql = sql+searchContent;
			stringBuffer.append(sql);
			stringBuffer.append(" )a where ROWNUM>=").append(startIndex).append(" and ROWNUM<=").append(endIndex);
			rs = st.executeQuery(stringBuffer.toString());
			int i=0;
			while(rs.next()){
				As400Failre as400Failre = new As400Failre();
				String tmtz = rs.getString("TMTZ");
				String tminfo = rs.getString("TMINFO");
				as400Failre.setTmtz(tmtz);
				as400Failre.setTminfo(tminfo);
				list.add(as400Failre);
				i++;
			}
			pageingList.setRows(list);
			pageingList.setTotal(String.valueOf(count));
			easyui_outJson(pageingList);
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			 try {
				if(conn!=null){
						conn.close();
				 }
				 if(st!=null){
					 st.close();
				 }
				 if(rs!=null){
					 rs.close();
				 }
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
	}	
	
	@RequestMapping("/doCheck")
	public void doCheck(@RequestParam(required=true) String id){
		if(id == null || "".equals(id)){
			this.outJsonByErrorMsg("参数错误");
			return;
		}
		String realpath = request.getSession().getServletContext().getRealPath("");
		Task task = taskService.selectByPrimaryKey(id);
		String sourceId = task.getSourceId();
		As400Broker ob = new As400Broker();
		Connection conn = ob.getAs400ConnById(sourceId);
		
		int threadcount = (task.getThreadCount() == null || task.getThreadCount() == 0) ? 10 : task.getThreadCount();
		int pageSize = Integer.parseInt(ParamUtil.getParamValue("AS400PAGESIZE"));
		String schemaName = ParamUtil.getParamValue("AS400SCHEMANAME");
		String sql = "SELECT YCLNAME,YCFNAME FROM "+schemaName+".TMYCJLF A WHERE A.YCBZ = 'N' GROUP BY A.YCLNAME,A.YCFNAME";
		Statement st = null;
	    ResultSet rs = null;
	    
	    logger.info("检查任务启动成功!");
	    try{
	    	x:for(int x = 0;x < 3;x++){
	    		int submit = Integer.parseInt(ParamUtil.getParamValue("AS400FAILDSUBMIT"));//1000   500   1
	    		int batchSize = 1;
	    		logger.info("第"+x+"次循环,提交数:"+batchSize);
		    	st = conn.createStatement();
		    	logger.info("正在分析所有失败表，执行SQL为："+sql);
				rs = st.executeQuery(sql);
				List<String> tableList = new ArrayList<String>();
				//组装所有失败的表
				while(rs.next()){
					String schema = rs.getString("YCLNAME").trim();
					String tblName = rs.getString("YCFNAME").trim();
					tableList.add(schema + "&&&" + tblName);
				}
				if (tableList.size() <= 0) {
					logger.info("失败表个数为0，退出执行！");
					this.outJsonByErrorMsg("失败表个数为0，退出执行！");
					return;
				}
				
				//获取失败表的所有失败记录行号
				Map<String, List<String>> map = new HashMap<String,List<String>>();
				logger.info("检查线程正在执行！");
				ExecutorService service = Executors.newFixedThreadPool(threadcount);
				for (int i = 0; i < tableList.size(); i++) {
					String schematbl = tableList.get(i);
					String[] splits = schematbl.split("&&&");
					String schema = splits[0];
					String tblName = splits[1];
					String querysql = "SELECT T.YCRRN FROM "+schemaName+".TMYCJLF T WHERE YCLNAME = '"+schema+"' AND YCFNAME = '"+tblName+"' AND YCBZ = 'N'";
					logger.info("获取"+schema+"."+tblName+"表的所有失败记录行号");
					ResultSet rst = st.executeQuery(querysql);
					List<Integer> rows = new ArrayList<Integer>();
					while (rst.next()) {
						int rownum = rst.getInt("YCRRN");
						rows.add(rownum);
					}
					rst.close();
					
					logger.info("获取"+schema+"."+tblName+"表的所有失败记录列名和算法");
					String colsql = "SELECT FCLNAME,FCFNAME,FCCNAME,FCALGID FROM " + schemaName + ".TMFLDCA T WHERE FCLNAME = '"+schema+"' AND FCFNAME = '"+tblName+"'";
					ResultSet colrst = st.executeQuery(colsql);
					StringBuffer columns = new StringBuffer();
					while(colrst.next()){
						String colname = colrst.getString("FCCNAME");
						String metname = colrst.getString("FCALGID");
						columns.append(colname+",");
					}
					
					colrst.close();
					
					int totalSize = rows.size();
					if(totalSize <= 0){
						continue;
					}
					int page = (totalSize % pageSize) == 0 ? (totalSize / pageSize) : ((totalSize / pageSize)+1);
					String colNames = columns.toString();
					colNames = colNames.substring(0,colNames.length()-1);
					List<String> pageSqlList = getPageSqlList(schema,tblName,colNames,page,rows,pageSize);
					String tableName = "\"" + schema + "\".\"" + tblName + "\"";
					String udpatesql = getUpdateSql(colNames.split(","),tableName,"");
					Map<String,String> methodMap = getMethodMap(colsql,conn);
					logger.info(schema+"."+tblName+"表共失败："+rows.size()+"条，每"+pageSize+"条分页，共分"+page+"页。");
					for (int j = 0; j < pageSqlList.size(); j++) {
						logger.info(schema+"."+tblName+"第"+j+"个线程加入线程池");
						As400ResultCheckThread thread = new As400ResultCheckThread(pageSqlList.get(j),udpatesql,sourceId,columns.toString(),realpath,methodMap,schema,tblName,(j+1),batchSize);
						service.execute(thread);
					}
				}
				
			    service.shutdown();
			    // 每三分钟检查一次线程池是否执行关闭，如果关闭，则执行下一次扫描
			    while(!service.awaitTermination(3, TimeUnit.MINUTES)){
			    	System.out.println("第"+x+"次检查线程池正在运行...");
			    }
			    continue x;
	    	}
	    	logger.info("检查任务执行结束!");
	    	this.outJsonByMsg("检查任务执行结束!");
	    }catch(Exception e){
	    	e.printStackTrace();
	    }finally{
	    	try{
				if(rs != null){ 
					rs.close();
				}
				if(st != null){
					st.close();
				}
				if(conn != null){
					conn.close();
				}
			}catch(Exception e){
				e.printStackTrace();
			}
	    }
	}
	private List<String> getPageSqlList(String schema, String tblName,String columns,
			int page, List<Integer> rows, int pageSize) {
		List<String> sqlList = new ArrayList<String>();
		for(int i = 0;i < page;i++){
			int count = (i + 1) * pageSize;
			String sql = "SELECT "+columns+",RRN("+schema+"."+tblName+") ROWNUM FROM "+ schema + "." + tblName + " WHERE RRN("+schema+"."+tblName+") ";
			List<Integer> sb = new ArrayList<Integer>();
			for(int j = (i * pageSize);j < count;j++){
				if (j >= rows.size()) {
					break;
				}
				sb.add(rows.get(j));
			}
			String sqlByList = StringUtils.getSqlByList(sb, 900, "RRN("+schema+"."+tblName+")");
			sql = sql+sqlByList;
			sqlList.add(sql);
		}
		return sqlList;
	}

	@RequestMapping("/check")
	public void check(@RequestParam(required=true) String id){
		if(id == null || "".equals(id)){
			this.outJsonByErrorMsg("参数错误");
			return;
		}
		String realpath = request.getSession().getServletContext().getRealPath("");
		Task task = taskService.selectByPrimaryKey(id);
		String sourceId = task.getSourceId();
		As400Broker ob = new As400Broker();
		Connection conn = ob.getAs400ConnById(sourceId);
		
		String schemaName = ParamUtil.getParamValue("AS400SCHEMANAME");
		String sql = "SELECT B.YCLNAME,B.YCFNAME,A.FCALGID,A.FCCNAME,B.YCRRN FROM "+schemaName+".TMYCJLF B,"+schemaName+".TMFLDCA A WHERE TRIM(A.FCLNAME) = TRIM(B.YCLNAME) AND TRIM(A.FCFNAME) = TRIM(B.YCFNAME) AND B.YCBZ='N'";
		Statement st = null;
	    ResultSet rs = null;
	    
		try {
			st = conn.createStatement();
			rs = st.executeQuery(sql);
			Map<String, String> map = new HashMap<String,String>();
			while(rs.next()){
				String schema = rs.getString("YCLNAME").trim();
				String tblName = rs.getString("YCFNAME").trim();
				String column = rs.getString("FCCNAME").trim();
				String method = rs.getString("FCALGID").trim();
				int rownum = rs.getInt("YCRRN");
				
				String oldString = map.get(schema + "&&&" + tblName + "&&&" + rownum) == null ? "" : map.get(schema + "&&&" + tblName + "&&&" + rownum);
				map.put(schema + "&&&" + tblName + "&&&" + rownum, oldString + "&&&" + column);
			}
			
			System.out.println("map"+map);
			Iterator<String> it = map.keySet().iterator();
			List<String> sqlList = new ArrayList<String>();
			ExecutorService service = Executors.newFixedThreadPool(1);
			while (it.hasNext()) {
				String key = it.next();
				String value = map.get(key);
				String[] colmns = value.split("&&&");
				String cols = getCols(colmns);
				String schema = key.split("&&&")[0];
				String tblName = key.split("&&&")[1];
				String rownum = key.split("&&&")[2];
				String tableName = "\"" + schema + "\".\"" + tblName + "\"";
				
				String querysql = "SELECT " + cols + " FROM " + tableName + " WHERE RRN("+tableName+") = " + rownum;
				String udpatesql = getUpdateSql(colmns,tableName,rownum);
				String methodsql = "SELECT FCLNAME,FCFNAME,FCCNAME,FCALGID FROM \""+schemaName+"\".\"TMFLDCA\" WHERE FCFNAME = '"+tblName+"' AND FCLNAME = '"+schema+"'";
				
				Map<String,String> methodMap = getMethodMap(methodsql,conn);
				As400ResultCheckThread thread = new As400ResultCheckThread(querysql,udpatesql,sourceId,cols,realpath,methodMap,schema,tblName,rownum);
				service.execute(thread);
			}
			
			service.shutdown();
	        // 等待子线程结束，再继续执行下面的代码
			service.awaitTermination(Long.MAX_VALUE, TimeUnit.DAYS);
			
		} catch (SQLException e) {
			e.printStackTrace();
		} catch (InterruptedException e) {
			e.printStackTrace();
		} finally{
			try{
				if(rs != null){
					rs.close();
				}
				if(st != null){
					st.close();
				}
				if(conn != null){
					conn.close();
				}
			}catch(Exception e){
				e.printStackTrace();
			}
		}
	    
		this.outJsonByMsg("成功");
	}

	private Map<String, String> getMethodMap(String methodsql, Connection conn) {
		Statement statement = null;
		ResultSet resultSet = null;
		
		Map<String, String> map = new HashMap<String, String>();
		try {
			statement = conn.createStatement();
			resultSet = statement.executeQuery(methodsql);
			while(resultSet.next()){
				String colName = resultSet.getString("FCCNAME").trim();
				String methodName = resultSet.getString("FCALGID").trim();
				map.put(colName, methodName);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally{
			try{
				if(resultSet != null){
					resultSet.close();
				}
				if(statement != null){
					statement.close();
				}
			}catch(Exception e){
				e.printStackTrace();
			}
		}
		
		return map;
	}

	private String getUpdateSql(String[] colmns, String tableName, String rownum) {
		String colstr = "UPDATE " + tableName + " SET ";
		for(int i= 0;i < colmns.length;i++){
			String col = colmns[i];
			if(col == null || "".equals(col)){
				continue;
			}
			colstr += "\"" + col.trim() + "\" = ?,";
		}
		
		colstr = colstr.substring(0,colstr.length()-1);
		colstr = colstr + " WHERE RRN("+tableName+") = ?";
		return colstr;
	}

	private String getCols(String[] colmns) {
		String colstr = "";
		for(int i= 0;i < colmns.length;i++){
			String col = colmns[i];
			if(col == null || "".equals(col)){
				continue;
			}
			colstr += "\"" + col + "\",";
		}
		return colstr.substring(0, colstr.length() - 1);
	}
}
