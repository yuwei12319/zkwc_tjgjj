package com.zhhr.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.log4j.Logger;


import com.core.scan.ScanUtil;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.huarui.scanrule.JavaScanInterface;
//import com.jcraft.jsch.Logger;

public class LoginSecurityValiUtil {
	
	private static Logger logger = Logger.getLogger(LoginSecurityValiUtil.class);
	
	public static void main(String[] args) {
		
		//^[1-9]([0-9]+)?(\.[0-9]{1,2})?$)|(^(0){1}$)|(^[0-9]\.[0-9]([0-9])?$
		//视图字段列表
		
		String srchStrParam1="(^[1-9]([0-9]+)?(\\.[0-9]{1,2})?$)|(^(0){1}$)|(^[0-9]\\.[0-9]([0-9])?$)";//正则表达式
		String objectName1="视图字段列表"; //内容
		//String objectName1="10.23"; //内容
		
		try{
			Pattern patt1 = null;
		    Matcher matcher1 = null;
			patt1 = Pattern.compile(srchStrParam1, 2);
			matcher1 = patt1.matcher(objectName1.trim());
			
			boolean tag = matcher1.matches();
			System.out.println(">>tag==:"+tag);
			//return tag;
		}catch(Exception e){
			logger.error("错误内容："+objectName1+"|错误正则:"+srchStrParam1);
			e.printStackTrace();
		}
		
		
	//	System.out.println("dddddd");
	//	boolean loginSecurityVali = isLoginSecurityVali();
	//	System.out.println(loginSecurityVali);
	}

	// 大小写字母、数字及特殊符号中的三种正则
	String ssString = "/^[A-Za-z0-9`~!@#$%^&*\\_+<>?:\",./;'/[/]/{/}]{6,18}$/";
	// 1,加载驱动连接数据库
	private static Properties properties = new Properties();
	static {
		InputStream inputStream = JdbcUtil.class.getClassLoader()
				.getResourceAsStream("jdbc.properties");
		try {
			properties.load(inputStream);
			Class.forName(properties.getProperty("jdbc.driverClassName"));
			inputStream.close();
			// System.out.println("驱动加载成功！！");
		} catch (IOException e) {
			e.printStackTrace();
		} catch (ClassNotFoundException e) {
			e.printStackTrace();
		}
	}

	public static Connection getConnection() {
		try {
			String url = properties.getProperty("jdbc.url");
			// System.out.println(url+"******************");
			return DriverManager.getConnection(url,
					properties.getProperty("jdbc.username"),
					properties.getProperty("jdbc.password"));
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return null;
	}

	// 2,判断是否启动安全登录验证 Y 是 N 否
	public static boolean isLoginSecurityVali() {
		boolean flag = false;
		Connection connection = null;
		PreparedStatement pStatement = null;
		ResultSet rSet = null;
		String value = "N";
		// SELECT VALUE FROM hd_parameters WHERE CODE='LOGIN_SECURITY_CHECK'
		StringBuffer sql = new StringBuffer()
				.append("SELECT VALUE FROM hd_parameters WHERE CODE='LOGIN_SECURITY_CHECK'");
		try {
			connection = getConnection();
			pStatement = connection.prepareStatement(sql.toString());
			rSet = pStatement.executeQuery(sql.toString());
			while (rSet != null && rSet.next()) {
				value = rSet.getString(1);
			}
			if (value.equals("Y")) {
				flag = true;
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return flag;
	}

	// 3,conn pre,rs close
	public static void close(
			Connection conn,
				PreparedStatement pst,
				ResultSet rs) {
		if (rs != null) {
			try {
				rs.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
			rs = null;
		}
		if (pst != null) {
			try {
				pst.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
			pst = null;
		}
		if (conn != null) {
			try {
				conn.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
			conn = null;
		}
	}

	// 4,判断是否首次登陆
	public static boolean isFirstLogin(String user, String pwd) {
		boolean flag = false;
		Connection conn = null;
		PreparedStatement pst = null;
		ResultSet rs = null;
		//String id = getDecrypt(pwd);
		String value = "";
		int a = 0;
		// String decrypt=pwd
		// SELECT a.* FROM(
		// SELECT t1.*,
		// (SELECT COUNT(*)+1 FROM hd_user_changepassword_history WHERE
		// user_login=t1.user_login AND CREATION_DATE<t1.CREATION_DATE) AS
		// group_id
		// FROM hd_user_changepassword_history t1
		// ) a
		// WHERE a.group_id<=1 AND a.user_login='7777' ORDER BY a.CREATION_DATE

		// SELECT * FROM hd_user_changepassword_history WHERE USER_LOGIN='user'
		// AND USER_PASSWORD='pwd'
		StringBuffer sql = new StringBuffer()
				.append("SELECT  user_password FROM hd_user_changepassword_history WHERE USER_LOGIN='")
				.append(user).append("' ORDER BY creation_date ");
		try {
			conn = getConnection();
			pst = conn.prepareStatement(sql.toString());
			rs = pst.executeQuery(sql.toString());
			while (rs != null && rs.next()) {
				if (a == 0) {
					value = rs.getString(1);
					a++;
				}
				//
				// pwd.equals(id)
			}
		//	System.out.println(getDecrypt(value));
			if (pwd.equals(getDecrypt(value))) {
				flag = true;
			}else if( value.equals("")){
			flag = false;
					};
			close(conn, pst, rs);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return flag;
	}

	// 5,获取参数期限 7天
	public static String getLoginCycleDay() {
		Connection connection = null;
		PreparedStatement pStatement = null;
		ResultSet rSet = null;
		String value = "";
		// SELECT VALUE FROM hd_parameters WHERE CODE='LOGIN_SECURITY_CHECK'
		StringBuffer sql = new StringBuffer()
				.append("SELECT VALUE FROM hd_parameters WHERE CODE='PASSWORD_CYCLE'");
		try {
			connection = getConnection();
			pStatement = connection.prepareStatement(sql.toString());
			rSet = pStatement.executeQuery(sql.toString());
			while (rSet != null && rSet.next()) {
				value = rSet.getString(1);
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
		return value;
	}

	static SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

	// 6,判断 是否超期限
	public static boolean isCycleDay(String user) {
		boolean flag = false;
		Connection conn = null;
		PreparedStatement pst = null;
		ResultSet rs = null;
		long systime = System.currentTimeMillis();
		long usertime = 0l;
		String day = getLoginCycleDay();
		int a = 0;
		if (!"^[0-9]*$".matches(day)) {
			System.out.println(day + "不是数字");
		}
		StringBuffer sql = new StringBuffer()
				.append("SELECT  creation_date FROM hd_user_changepassword_history WHERE USER_LOGIN='")
				.append(user).append("'  ORDER BY creation_date ");
		try {
			conn = getConnection();
			pst = conn.prepareStatement(sql.toString());
			rs = pst.executeQuery(sql.toString());
			while (rs != null && rs.next()) {
				if (a == 0) {
					usertime = sdf.parse(rs.getString("creation_date"))
							.getTime();
					a++;
				}
			}
			int tmp = Integer.valueOf(day);
			if ((systime - usertime) >= tmp * 1000 * 3600 * 24) {
				flag = true;
			}
			close(conn, pst, rs);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return flag;
	}

	// 7,重复密码：修改后的密码不应与最近三次是用的密码相同
	public static boolean isLatelyThree(String user, String pwd) {
		boolean flag = false;
		Connection conn = null;
		PreparedStatement pst = null;
		ResultSet rs = null;
		String id = getDecrypt(pwd);
		String value = "";
		int a = 0;
		// String decrypt=pwd
		// SELECT * FROM hd_user_changepassword_history WHERE USER_LOGIN='user'
		// AND USER_PASSWORD='pwd'
		StringBuffer sql = new StringBuffer()
				.append("SELECT  * FROM hd_user_changepassword_history WHERE USER_LOGIN='")
				.append(user).append("' ORDER BY creation_date ");
		try {
			conn = getConnection();
			pst = conn.prepareStatement(sql.toString());
			rs = pst.executeQuery(sql.toString());
			while (rs != null && rs.next()) {
				if (a == 0) {
					value = rs.getString(1);
					a++;
				}
				//
				// pwd.equals(id)
			}
			if (id.equals(value)) {
				flag = true;
			}
			close(conn, pst, rs);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return flag;
	}

	// 8,密码 的解密，加密
	public static String getEncrypt(String pwd) {
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		try {
			pwd = stringEncrypter.encrypt(pwd);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		return pwd;
	}

	public static String getDecrypt(String pwd) {
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e1) {
			e1.printStackTrace();
		}
		try {
			pwd = stringEncrypter.decrypt(pwd);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		return pwd;
	}

	// 9.根据name 查 id
	public static String getParentId(String name) {
		Connection conn = null;
		PreparedStatement pst = null;
		ResultSet rs = null;
		String id = "";
		// StringBuffer sql=new
		// StringBuffer("select id from hd_dictionary where name like '").append(name.toLowerCase()).append("%脱敏方式'");
		StringBuffer sql = new StringBuffer(
				"select code from hd_dictionary where code like '%_maskWay'");

		try {
			conn = getConnection();
			pst = conn.prepareStatement(sql.toString());
			rs = pst.executeQuery(sql.toString());
			while (rs.next()) {
				if (name.equalsIgnoreCase(rs.getString(1).replace("_maskWay",
						""))) {
					id = rs.getString(1);
				}
			}
			close(conn, pst, rs);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return id;
	}

	// 10 核对task字段名称
	public static String getXmlName(String name) {
		if (name.equals("taskName")) {
			name = "TASK_NAME";
		} else if (name.equals("sourceName")) {
			name = "SOURCE_ID";
		} else if (name.equals("targetName")) {
			name = "TARGET_ID";
		} else if (name.equals("startDate")) {
			name = "START_DATE";
		} else if (name.equals("endDate")) {
			name = "END_DATE";
		} else if (name.equals("timeDiffent")) {
			name = "timeDiffent";
		} else if (name.equals("status")) {
			name = "STATUS";
		} else if (name.equals("taskType")) {
			name = "TASK_TYPE";
		} else if (name.equals("executeCondition")) {
			name = "EXECUTE_CONDITION";
		}

		return name;
	}

	// 11 核对table字段名称
	public static String getXmlTableName(String name) {
		if (name.equals("tableName")) {
			name = "TABLE_NAME";
		} else if (name.equals("tableOwner")) {
			name = "TABLE_OWNER";
		} else if (name.equals("targetTableOwner")) {
			name = "TARGET_TABLE_OWNER";
		} else if (name.equals("seqLevel")) {
			name = "SEQ_LEVEL";
		} else if (name.equals("sourceCount")) {
			name = "SOURCE_COUNT";
		} else if (name.equals("targetCount")) {
			name = "TARGET_COUNT";
		} else if (name.equals("partitionTable")) {
			name = "PARTITION_TABLE";
		} else if (name.equals("lastAnalyzed")) {
			name = "LAST_ANALYZED";
		} else if (name.equals("storeSize")) {
			name = "STORE_SIZE";
		} else if (name.equals("bussineType")) {
			name = "BUSSINE_TYPE";
		} else if (name.equals("maskWay")) {
			name = "MASK_WAY";
		} else if (name.equals("splitNumber")) {
			name = "SPLIT_NUMBER";
		} else if (name.equals("threadCount")) {
			name = "THREAD_COUNT";
		} else if (name.equals("submitNumber")) {
			name = "SUBMIT_NUMBER";
		} else if (name.equals("rebuildTarget")) {
			name = "REBUILD_TARGET";
		} else if (name.equals("startDate")) {
			name = "START_DATE";
		} else if (name.equals("endDate")) {
			name = "END_DATE";
		} else if (name.equals("timeDiffent")) {
			name = "timeDiffent";
		} else if (name.equals("status")) {
			name = "STATUS";
		} else if (name.equals("disableStatus")) {
			name = "DISABLE_STATUS";
		}

		return name;
	}

	// 12 核对scan字段名称
	public static String getXmlScanName(String name) {
		if (name.equals("scanTaskName")) {
			name = "scan_task_name";
		} else if (name.equals("sourceName")) {
			name = "NAME";
		} else if (name.equals("templateName")) {
			name = "TEMPLATE_NAME";
		} else if (name.equals("threadCount")) {
			name = "THREAD_COUNT";
		} else if (name.equals("scanNo")) {
			name = "SCAN_NO";
		} else if (name.equals("tabowners")) {
			name = "TABOWNERS";
		} else if (name.equals("createName")) {
			name = "USER_NAME";
		} else if (name.equals("status")) {
			name = "STATUS";
		} else if (name.equals("scanWay")) {
			name = "SCAN_WAY";
		} else if (name.equals("startDate")) {
			name = "START_DATE";
		} else if (name.equals("endDate")) {
			name = "END_DATE";
		} else if (name.equals("execuProgress")) {
			name = "progress";
		}
		return name;
	}

	// 13 核对scan result字段名称
	public static String getXmlScanResultName(String name) {
		if (name.equals("tableOwner")) {
			name = "TABLE_OWNER";
		} else if (name.equals("tableName")) {
			name = "TABLE_NAME";
		} else if (name.equals("columnName")) {
			name = "COLUMN_NAME";
		} else if (name.equals("elementName")) {
			name = "ELEMENT_NAME";
		} else if (name.equals("securityRuleName")) {
			name = "SECURITY_RULE_NAME";
		} else if (name.equals("scanDate")) {
			name = "SCAN_DATE";
		} else if (name.equals("status")) {
			name = "STATUS";
		} else if (name.equals("scanWay")) {
			name = "SCAN_WAY";
		}
		return name;
	}

	// 14,根据tableid查出rows
	public static Integer getInteger(String tableId) {
		int num = 0;
		Connection connection = null;
		PreparedStatement pStatement = null;
		ResultSet rSet = null;
		StringBuffer sql = new StringBuffer()
				.append("SELECT count(*) FROM hd_table_task_error_inf  WHERE TABLE_ID='")
				.append(tableId).append("'");
		try {
			connection = getConnection();
			pStatement = connection.prepareStatement(sql.toString());
			rSet = pStatement.executeQuery(sql.toString());
			while (rSet != null && rSet.next()) {
				num = rSet.getInt(1);
			}
            rSet.close();
            pStatement.close();
            connection.close();
		} catch (Exception e) {
			e.printStackTrace();
		}
		return num;
	}
//15 获取任务ID集合
	public static List<String> getTableId(String taskId) {
		List<String> list = new ArrayList<String>();
		Connection connection = null;
		PreparedStatement pStatement = null;
		ResultSet rSet = null;
		// SELECT TABLE_ID FROM hd_table_task WHERE
		// TASK_ID='20cb5dc46db84ca6b4f3b4456983397f';
		StringBuffer sql = new StringBuffer()
				.append("SELECT TABLE_ID FROM hd_table_task WHERE TASK_ID='")
				.append(taskId).append("'");
		try {
			connection = getConnection();
			pStatement = connection.prepareStatement(sql.toString());
			rSet = pStatement.executeQuery(sql.toString());
			while (rSet != null && rSet.next()) {
				list.add(rSet.getString(1));
			}
			if (list.size() > 0) {
				return list;
			}
			rSet.close();
			pStatement.close();
			connection.close();
		} catch (Exception e) {
			e.printStackTrace();
		}
		return null;
	}

	// 16 核对字段
	public static String getTableTaskErrorInfoMapperXml(String name) {
		if (name.equals("tablename")) {
			name = "TABLENAME";
		} else if (name.equals("tableowner")) {
			name = "TABLEOWNER";
		}else
		if (name.equals("tmptablename")) {
			name = "TMPTABLENAME";
		}else
		if (name.equals("insertsql")) {
			name = "INSERTSQL";
		}else
		if (name.equals("querysql")) {
			name = "QUERYSQL";
		}else
		if (name.equals("threadcount")) {
			name = "THREADCOUNT";
		}else
		if (name.equals("submitcount")) {
			name = "SUBMITCOUNT";
		}else
		if (name.equals("submitbatch")) {
			name = "SUBMITBATCH";
		}else
		if (name.equals("exceptioninf")) {
			name = "EXCEPTIONINF";
		}else
		if (name.equals("businessType")) {
			name = "BUSINESS_TYPE";
		}else
		if (name.equals("creationDate")) {
			name = "CREATION_DATE";
		}
		return name;
	}
	//17核对字段
	public static String getElementSearchDetailsMapperXml(String name) {
		if (name.equals("elementName")) {
			name = "ELEMENT_NAME";
		} else if (name.equals("dataSearchPatternValue")) {
			name = "DATA_SEARCH_PATTERN_VALUE";
		}else
		if (name.equals("description")) {
			name = "DESCRIPTION";
		}else
		if (name.equals("lastUpdateDate")) {
			name = "LAST_UPDATE_DATE";
		}else
			if (name.equals("searchType")) {
				name = "SEARCH_TYPE";
			}
		return name;
	}
	//18  正则判断 objectName1 内容   srchStrParam1 正则
	public static boolean matching(String objectName1,String srchStrParam1){
		
	    
		//黑名单模糊
		String black_like_list = ParamUtil.getParamValue("BLACK_LIKE_LIST");
		if(null != black_like_list && !"".equals(black_like_list.trim())){
			String[] black_like_lists = black_like_list.split(";");
			if(null != black_like_lists && black_like_lists.length>=1){
				for(String blackName: black_like_lists){
					if(objectName1.indexOf(blackName)>=0){
						return false;
					}
				}
			}
		}
		
		//黑名单精准
		String black_equal_list = ParamUtil.getParamValue("BLACK_EQUAL_LIST");
		if(null != black_equal_list && !"".equals(black_equal_list.trim())){
			String[] black_equal_lists = black_equal_list.split(";");
			if(null != black_equal_lists && black_equal_lists.length>=1){
				for(String blackName: black_equal_lists){
					if(objectName1.equals(blackName)){
						return false;
					}
				}
			}
		}
			
			try{
				Pattern patt1 = null;
			    Matcher matcher1 = null;
				patt1 = Pattern.compile(srchStrParam1, 2);
				matcher1 = patt1.matcher(objectName1.trim());
				
				boolean tag = matcher1.matches();
				return tag;
			}catch(Exception e){
				logger.error("错误内容："+objectName1+"|错误正则:"+srchStrParam1);
				e.printStackTrace();
			}
			return false;
	  
	
		//logger.debug(">>objectName1==:"+objectName1+"|||srchStrParam1==:"+srchStrParam1+">>tag>>"+tag);
		
		/*if(tag){
			logger.debug(">>objectName1==:"+objectName1+"|||srchStrParam1==:"+srchStrParam1+">>tag>>"+tag);
		}*/
		
		
	}

	public static boolean matching(String value, final String SearchRuleClassNname, final byte[] classBytes
			,String realPath,String white_list) throws Exception {
		
		//黑名单模糊
		String black_like_list = ParamUtil.getParamValue("BLACK_LIKE_LIST");
		if(null != black_like_list && !"".equals(black_like_list.trim())){
			String[] black_like_lists = black_like_list.split(";");
			if(null != black_like_lists && black_like_lists.length>=1){
				for(String blackName: black_like_lists){
					if(value.indexOf(blackName)>=0){
						return false;
					}
				}
			}
		}
		
		//黑名单精准
		String black_equal_list = ParamUtil.getParamValue("BLACK_EQUAL_LIST");
		if(null != black_equal_list && !"".equals(black_equal_list.trim())){
			String[] black_equal_lists = black_equal_list.split(";");
			if(null != black_equal_lists && black_equal_lists.length>=1){
				for(String blackName: black_equal_lists){
					if(value.equals(blackName)){
						return false;
					}
				}
			}
		}
		//String rulesPath =  ParamUtil.getParamValue("LOG_FILE_PATH");;// 算法目录
		
		//String interfaceUrl = realPath+"/WEB-INF/classes/com/huarui/scanrule/";//算法接口路径
		
		ScanUtil ScanUtil= new ScanUtil();
		
	//	ScanUtil.createJavaScanInterface(rulesPath,interfaceUrl);
	//	System.out.println(">>SearchRuleClassNname=:"+SearchRuleClassNname);
		
		String SearchRuleClassNname1 =realPath+"/WEB-INF/classes/"+SearchRuleClassNname.replace(".", "/")+".class";
		System.out.println(">>SearchRuleClassNname1=:"+SearchRuleClassNname1);
		ScanUtil.createScanRules( null, classBytes, SearchRuleClassNname1);
		//PathFounder.addFile(rulesPath);

		
		// 自定义类加载器，动态加载扫描算法
	/*	ClassLoader classLoader = new ClassLoader() {
			@Override
			public Class<?> findClass(String name) throws ClassNotFoundException {
				System.out.println("name==:"+name);
				System.out.println("classBytes==:"+classBytes);
				System.out.println("classBytes.length==:"+classBytes.length);
				Class<?> clazz = defineClass(name, classBytes, 0, classBytes.length);
				return clazz;
			}

		};*/
		
/*		ruleClass = ruleNameClass.split("\\.")[0];
		//logger.debug(">>>ruleClass===:"+ruleClass);
		obj = Class.forName(ruleClass).newInstance();
		
		clReader[i] = (JavaClassReaderInterface)obj;*/
		
		
		Boolean b = false;
		try {
			Object obj = Class.forName(SearchRuleClassNname).newInstance();
		//	Class<?> algorithmClass = classLoader.loadClass(SearchRuleClassNname);
		//	Object algorithmObject = algorithmClass.newInstance();
			//Method algorithmMethod = algorithmClass.getMethod("matching", String.class);
			JavaScanInterface clReader = (JavaScanInterface)obj;
			Map objectMap = new HashMap();
			objectMap.put("WHITELIST",white_list);
			clReader.setParam(objectMap);
			//algorithmClass.getMethod(name, parameterTypes);
			//setParam(Object paramObject)
			//	obj = (HashMap)paramObject;
			//if(obj.get("SECRETKEY16")!=null){
			//	obj = Class.forName(ruleClass).newInstance();
			

			value = value.replaceAll("\n|\r", "");
			value = (null == value?value:value.trim());
			b = (Boolean) clReader.matching(value);
			
		//	System.out.println(">>>>>>>bbbbb====:"+b);
			
		//	b = (Boolean) algorithmMethod.invoke(algorithmObject, value,null);
			
		} catch (Exception e) {
			throw new Exception(e);
			//e.printStackTrace();
		}
		return b;
	}
	
	

	 
	//19 baseinfo表名称置换
	public static String getXmlNameMs(String name) {
		if (name.equals("applyName")) {
			name = "APPLY_NAME";
		} else if (name.equals("applyNo")) {
			name = "APPLY_NO";
		} else if (name.equals("applyId")) {
			name = "APPLY_ID";
		} else if (name.equals("applyDate")) {
			name = "APPLY_DATE";
		} else if (name.equals("applyType")) {
			name = "APPLY_TYPE";
		} else if (name.equals("applyUser")) {
			name = "APPLY_USER";
		} else if (name.equals("applyDept")) {
			name = "APPLY_DEPT";
		} else if (name.equals("insertTime")) {
			name = "INSERT_TIME";
		} else if (name.equals("dataSys")) {
			name = "DATA_SYS";
		} else if (name.equals("dataSysUser")) {
			name = "DATA_SYS_USER";
		} else if (name.equals("dataSysIp")) {
			name = "DATA_SYS_IP";
		} else if (name.equals("dbSid")) {
			name = "DB_SID";
		} else if (name.equals("dbVendor")) {
			name = "DB_VENDOR";
		} else if (name.equals("status")) {
			name = "STATUS";
		}   

		return name;
	}
}
