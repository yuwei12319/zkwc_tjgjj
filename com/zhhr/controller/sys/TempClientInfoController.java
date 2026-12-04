package com.zhhr.controller.sys;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import plugin.util.ConnectionBuilder;

import com.core.utils.ConnectionBroker;
import com.zhhr.controller.BaseController;
import com.zhhr.util.ParamUtil;


@Controller
@RequestMapping("/sys/tempClientInfo")
public class TempClientInfoController extends BaseController {

	/**
	 * 
	 */
	private static final long serialVersionUID = -7026877311513508424L;
	//@Resource
	//private TempClientInfoMapper tempClientInfo;
	
	Logger logger= Logger.getLogger(TempClientInfoController.class);
	

	@RequestMapping("/getDescTable")
	public void getDescTable(
			@RequestParam(required = false,defaultValue="") String tableName)
			throws Exception {		
		List<String> list = new ArrayList<String>();	
		ConnectionBuilder builder = new ConnectionBuilder();		
		Connection  conn = builder.makeMysqlConnection();		
		Statement st = conn.createStatement();	
		ResultSet rs = st.executeQuery("desc temp_client_info");		
		while(rs.next()){
			String field = rs.getString("field");
			list.add(field);
		}
		this.outJsonArray(list);
	}
	@RequestMapping("/insertTemp")
	public void insertTemp(
			@RequestParam(required = false,defaultValue="") String datasourceIdAndName,
			@RequestParam(required = false,defaultValue="") String sql,
			@RequestParam(required = false,defaultValue="") String tableName,
			@RequestParam(required = false,defaultValue="") String fieldName){	
		ConnectionBroker cb = new ConnectionBroker();		
		try {
		Connection conn = cb.makeConnection(datasourceIdAndName, "");
		
		Statement st = conn.createStatement();	
		//String exe_sql =StringEscapeUtils.escapeSql(sql);
		String exe_sql = sql;
		ResultSet rs = st.executeQuery(exe_sql);
		
		
		
		
		
		long submit_num = Long.parseLong(ParamUtil.getParamValue("MYSQL_DEFAULT_SUBMIT_NUM")); // 批量提交数
		
		ConnectionBuilder builder = new ConnectionBuilder();
		Connection  mysql = builder.makeMysqlConnection();		
		//Statement st_mysql = mysql.createStatement();	
		
		
		String target_sql="insert into "+tableName+"("+fieldName+") VALUES(?)";
		PreparedStatement target_mysql = mysql.prepareStatement(target_sql);
		mysql.setAutoCommit(false);
		int i= 1;
		int j=1;
		while(rs.next()){
			String fieldvalue = null;
			if(null!=rs.getObject(1)){
				fieldvalue = rs.getObject(1).toString();
			}
			
//			if(null!=fieldvalue)
//			   st_mysql.execute("insert into "+tableName+"("+fieldName+") VALUES('"+fieldvalue+"')");
//			else
//			   st_mysql.execute("insert into "+tableName+"("+fieldName+") VALUES(NULL)");
			
			target_mysql.setString(1, fieldvalue);
			
			target_mysql.addBatch();
			
			
			if (i%submit_num==0) {
				target_mysql.executeBatch();
				mysql.commit();
				logger.info("提交"+(j++)+":提交了"+submit_num+"行");
			}
			i++;
		}
		target_mysql.executeBatch();
		mysql.commit();
		logger.info("导入到mysql数据库成功");
		
		if(null!=conn && !conn.isClosed()){
			conn.close();
		}
		if(null!=mysql && !mysql.isClosed()){
			mysql.close();
		}
		this.outJsonByMsg("导入成功");
		} catch (Exception e) {
			this.outJsonByMsg("失败:"+e.getMessage());
			e.printStackTrace();
		}	
		
	}
	@RequestMapping("/truncateTable")
	public void truncateTable(
			@RequestParam(required = false,defaultValue="") String tableName,
			@RequestParam(required = false,defaultValue="") String fieldName){			
		try {
		ConnectionBuilder builder = new ConnectionBuilder();
		Connection  mysql = builder.makeMysqlConnection();		
		Statement st_mysql = mysql.createStatement();	
		//st_mysql.execute("truncate table temp_client_info");
		st_mysql.execute("update temp_client_info set "+fieldName+"=null");
		this.outJsonByMsg("清空列成功");
		} catch (Exception e) {
			this.outJsonByMsg("失败:"+e.getMessage());
			e.printStackTrace();
		}	
		
	}
}
