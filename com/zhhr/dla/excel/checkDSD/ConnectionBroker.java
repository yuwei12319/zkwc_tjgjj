package com.zhhr.dla.excel.checkDSD;

import com.core.utils.StringEncrypter;
import com.hbase.utils.HbaseConnection;
import com.hive.utils.HiveBroker;
import com.hive_xh.utils.HiveXhBroker;
import com.ibm.as400.access.AS400JDBCDriver;
import com.mongodb.utils.MongoDbConnection;
import com.zhhr.dao.SequencesMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.Sequences;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.SpringUtil;
import org.apache.log4j.Logger;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * 数据库获取连接
 * @author yuwei
 *
 *2016-12-9 下午3:42:35
 */
public class ConnectionBroker {	
	
	private static Logger logger = Logger.getLogger(ConnectionBroker.class);  

	 public static String sys_driName = "com.mysql.jdbc.Driver";  
	
	 public static String source_driName = "oracle.jdbc.OracleDriver";  
	 
	 public static String source_dbType = "ORACLE";
	 
	 public static String source_url = "";

	public Connection makeConnection(String sourceTargetId, String repository) throws Exception{
		
		DBUtils dbUtils = new DBUtils();
		
		SourceTargetDef sourceTargetDef = dbUtils.getsourceTargeDefById(sourceTargetId);
		source_dbType = sourceTargetDef.getDataBase();
		
		if("ORACLE".equals(source_dbType)){
			return makeOracleConnection(sourceTargetId);
		}else if("DB2".equals(source_dbType)){
			return makeDB2Connection(sourceTargetId);
		}else if("DB2DPF".equals(source_dbType)){
			return makeDB2Connection(sourceTargetId);
		}else if("GREENPLUM".equals(source_dbType)){
			return makeGPConnection(sourceTargetId);
		}else if("AS400".equals(source_dbType)){
			return makeAs400Connection(sourceTargetId);
		}else if("SYBASE".equals(source_dbType)){
			return makeSybaseConnection(sourceTargetId);
		}else if("SQLSERVER".equals(source_dbType)){
			return makeSqlserverConnection(sourceTargetId);
		}else if("INFORMIX".equals(source_dbType)){
			return makeInformixConnection(sourceTargetId);
		}else if("MYSQL".equals(source_dbType)){
			return makeMysqlConnection(sourceTargetId);
		}else if("TiDB".equals(source_dbType)){
			return makeTiDBConnection(sourceTargetId);
		}else if("POSTGRESQL".equals(source_dbType)){
			return makePostgresqlConnection(sourceTargetId);
		}else if("BM".equals(source_dbType)){
			return makeBMConnection(sourceTargetId);
		}else if("HIVE".equals(source_dbType)){
			//return makeBMConnection(sourceTargetId);
			HiveBroker hiveBroker = new HiveBroker();
			return hiveBroker.getConnectionBySourceTargetId(sourceTargetId);
			
		}else if("HIVE_XH".equals(source_dbType)){
			//return makeBMConnection(sourceTargetId);
			HiveXhBroker hiveXhBroker = new HiveXhBroker();
			return hiveXhBroker.getConnectionBySourceTargetId(sourceTargetId);
			
		}else if("GBASE".equals(source_dbType)){
			return makeGbaseConnection(sourceTargetId);
			
		}else if("TERADATA".equals(source_dbType)){
			return makeTeradataConnection(sourceTargetId);
		}else if("DM".equals(source_dbType)){
			return makeDMConnection(sourceTargetId);
		}else if("UXDB".equals(source_dbType)){
			return makeUxDBConnection(sourceTargetId);
		}else if("MongoDB".equals(source_dbType)){
			return makeMongoDBConnection(sourceTargetId);
		}else if("HBASE".equals(source_dbType)){
			return makeHbaseConnection(sourceTargetId);
		}else if("KINGBASE".equals(source_dbType)){//人大金仓
			return makeKingBaseConnection(sourceTargetId);
		}else if("CIRRODATA".equals(source_dbType)){//行云数据库
			return makeCirroDataConnection(sourceTargetId);
		}else if("OBORACLE".equals(source_dbType)){//行云数据库
			return makeOBOracleConnection(sourceTargetId);
		}else if("OBMYSQL".equals(source_dbType)){//行云数据库
			return makeOBMysqlConnection(sourceTargetId);
		}else{
			logger.error("目前暂不支持该["+source_dbType+"]数据库!");
			return null;
		}
	}
	
	/**
	 * 获取td链接
	 * @param sourceTargetId
	 * @return
	 * @throws Exception
	 */
	public Connection makeTeradataConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		String pass ="";
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		
		
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 //CLIENT_CHARSET=EUC_CN,TMODE=TERA,CHARSET=ASCII,
		
		 
		/* srcTrgtConn = DriverManager
			.getConnection(
					"jdbc:teradata://"
							+ ipAddress
							+ "/"
							+ "database="
							+ instanceName
							+ ",CLIENT_CHARSET=EUC_CN,TMODE=TERA,charset=ASCII,TYPE=FASTLOAD",
					username, password);*/
		 
		 String url = "jdbc:teradata://"+ip+"/DATABASE="+dataBaseName+",CLIENT_CHARSET=EUC_CN," +
		 		"LOB_SUPPORT=off,TMODE=TERA,CHARSET=ASCII,TYPE=FASTLOAD";
		 String source_url = std.getUrl();
		 String driName = "com.teradata.jdbc.TeraDriver";  

			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
		         logger.info("获取Teradata数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取Teradata数据库连接成功！！");
			 }
		return conn;
	}
	

	
	/**
	 * 获取td链接
	 * @param sourceTargetId
	 * @return
	 * @throws Exception
	 */
	public Connection makeTeradataSourceConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		String pass ="";
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		
		
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 //CLIENT_CHARSET=EUC_CN,TMODE=TERA,CHARSET=ASCII,
		
		 
		/* srcTrgtConn = DriverManager
			.getConnection(
					"jdbc:teradata://"
							+ ipAddress
							+ "/"
							+ "database="
							+ instanceName
							+ ",CLIENT_CHARSET=EUC_CN,TMODE=TERA,charset=ASCII,TYPE=FASTLOAD",
					username, password);*/
		 
		 String url = "jdbc:teradata://"+ip+"/database="+dataBaseName+",CLIENT_CHARSET=EUC_CN," +
		 		"LOB_SUPPORT=off,TMODE=TERA,charset=ASCII";
		 String source_url = std.getUrl();
		 String driName = "com.teradata.jdbc.TeraDriver";  

			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
		         logger.info("获取Teradata数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取Teradata数据库连接成功！！");
			 }
		return conn;
	}








	public Connection makeBMConnection(String sourceTargetId) throws Exception {


		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String url = "jdbc:db2://" + ip + ":" + port + "/" + dataBaseName;
		 String source_url = std.getUrl();
		 String driName = "com.ibm.db2.jcc.DB2Driver";
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取BM数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取BM数据库连接成功！！");
		 }
		return conn;
	
	
	}




	/**
	* 通过SourceTargetDef 获取数据库连接
	* @param sourceTargetDef
	* @param repository
	* @return
	* @throws Exception
	*/
	public Connection makeConnection(SourceTargetDef sourceTargetDef, String repository) throws Exception{
		
		Connection conn = null;
		String url = "";
		String source_password = "";
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		
		String source_dbIp = sourceTargetDef.getIpAddress();
		int source_dbPort = sourceTargetDef.getPortNumber();
		String source_dbName = sourceTargetDef.getDatabaseName();
		String source_userName = sourceTargetDef.getDatabaseUser();
		source_password = sourceTargetDef.getDatabasePassword();
		source_password = stringEncrypter.decrypt(source_password);
		
		String source_dbType = sourceTargetDef.getDataBase();
		String source_url = sourceTargetDef.getUrl();
		String businessType=sourceTargetDef.getBusinessType();
try{
			
			
		if("ORACLE".equals(source_dbType)){
			String driName =  "oracle.jdbc.OracleDriver"; 
			url = "jdbc:oracle:thin:@"+source_dbIp+":"+source_dbPort+":"+source_dbName;
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
		         logger.info("获取ORACLE数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.info("获取ORACLE数据库连接成功！！");
			 }			
		}else if("DB2".equals(source_dbType)){
			System.setProperty("db2.jcc.charsetDecoderEncoder", "3");
			String driName = "com.ibm.db2.jcc.DB2Driver";
			url = "jdbc:db2://"+source_dbIp+":"+source_dbPort+"/"+source_dbName;
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
		         logger.debug("获取DB2数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.debug("获取DB2数据库连接成功！！");
			 }				
		}else if("DB2DPF".equals(source_dbType)){
			String driName = "com.ibm.db2.jcc.DB2Driver";
			url = "jdbc:db2://"+source_dbIp+":"+source_dbPort+"/"+source_dbName;
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
		         logger.debug("获取DB2分区数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.debug("获取DB2分区数据库连接成功！！");
			 }				
		}else if("GREENPLUM".equals(source_dbType)){
			 url = "jdbc:postgresql://"+source_dbIp+":"+source_dbPort+"/"+source_dbName;
			 String driName = "org.postgresql.Driver";
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
				 logger.info("获取GP数据库连接成功！！");
			 }else{	
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.info("获取GP数据库连接成功！！");
			 }				
		}else if("MYSQL".equals(source_dbType)){
			 url = "jdbc:mysql://"+source_dbIp+":"+source_dbPort+"/"+source_dbName+"?characterEncoding=utf-8&zeroDateTimeBehavior=convertToNull";

			 String driName = "com.mysql.jdbc.Driver";
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
				 logger.info("获取MYSQL数据库连接成功！！");
			 }else{	
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.info("获取MYSQL数据库连接成功！！");
			 }		
		}else if("TiDB".equals(source_dbType)){
			 url = "jdbc:mysql://"+source_dbIp+":"+source_dbPort+"/"+source_dbName+"?characterEncoding=utf-8&zeroDateTimeBehavior=convertToNull";

			 String driName = "com.mysql.jdbc.Driver";
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
				 logger.info("获取TiDB数据库连接成功！！");
			 }else{	
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.info("获取TiDB数据库连接成功！！");
			 }		
		}else if("AS400".equals(source_dbType)){
			url = "jdbc:as400://"+source_dbIp+":"+source_dbPort+"/"+source_dbName;
			DriverManager.registerDriver(new AS400JDBCDriver());
			String driName = "com.ibm.as400.access.AS400JDBCConnection";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
				 logger.info("获取AS400数据库连接成功！！");
			 }else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.info("获取AS400数据库连接成功！！");
			 }	
		}else if("SYBASE".equals(source_dbType)){
			url = "jdbc:jtds:sybase://"+source_dbIp+":"+source_dbPort+"/"+source_dbName;
			String driName = "net.sourceforge.jtds.jdbc.Driver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
				 logger.info("获取SYBASE数据库连接成功！！");
			 }else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.info("获取SYBASE数据库连接成功！！");
			 }	
		}else if("SQLSERVER".equals(source_dbType)){
			
			url = "jdbc:sqlserver://" + source_dbIp + ":" + source_dbPort+ ";DatabaseName=" + source_dbName;
			String driName = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
				 logger.info("获取SQLSERVER数据库连接成功！！");
			 }else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取SQLSERVER数据库连接成功！！");
			 }	
		}else if("INFORMIX".equals(source_dbType)){
			String machineName = sourceTargetDef.getMachineName();
			url = "jdbc:informix-sqli://" + source_dbIp + ":" + source_dbPort+ "/" + source_dbName + ":INFORMIXSERVER="+ machineName+";NEWCODESET=GB2312,8859-1,819;ifx_use_strenc=true;";
			String driName ="com.informix.jdbc.IfxDriver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取INFORMIX数据库连接成功！！");
			}else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取INFORMIX数据库连接成功！！");
			 }	
		}else if("POSTGRESQL".equals(source_dbType)){
			url = "jdbc:postgresql://" + source_dbIp + ":" + source_dbPort + "/" + source_dbName;
			String driName ="org.postgresql.Driver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取POSTGRESQL数据库连接成功！！");
			}else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取POSTGRESQL数据库连接成功！！");
			 }	
		}else if("BM".equals(source_dbType)){
			url = "jdbc:db2://" + source_dbIp + ":" + source_dbPort + "/" + source_dbName;
			String driName ="com.ibm.db2.jcc.DB2Driver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取BM数据库连接成功！！");
			}else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取BM数据库连接成功！！");
			 }	
		}else if("HIVE".equals(source_dbType)){
			
			HiveBroker hiveBroker = new HiveBroker();
			
			boolean hiveFlag = hiveBroker.test2Connection(source_dbIp, String.valueOf(source_dbPort), source_dbName, source_userName, source_password,businessType);
			
		//	testConnection(String ip,String port,String instanceName,String userName,String passWord)
			if(hiveFlag){
				conn = hiveBroker.getConnection(source_dbIp, String.valueOf(source_dbPort), source_dbName, source_userName, source_password,businessType);
				logger.info("获取HIVE数据库连接成功！！");
			}else{	
				 logger.debug(url);
				 conn = hiveBroker.getConnection(source_dbIp, String.valueOf(source_dbPort), source_dbName, source_userName, source_password,businessType);
		         logger.info("获取HIVE数据库连接成功！！");
			 }	
		} else if("HIVE_XH".equals(source_dbType)){
			
			HiveXhBroker hiveXhBroker = new HiveXhBroker();
			
			boolean hiveFlag = hiveXhBroker.test2Connection(source_dbIp, String.valueOf(source_dbPort), source_dbName, source_userName, source_password);
			
		//	testConnection(String ip,String port,String instanceName,String userName,String passWord)
			if(hiveFlag){
				conn = hiveXhBroker.getConnection(source_dbIp, String.valueOf(source_dbPort), source_dbName, source_userName, source_password);
				logger.info("获取HIVE_星环数据库连接成功！！");
			}else{	
				 logger.debug(url);
				 conn = hiveXhBroker.getConnection(source_dbIp, String.valueOf(source_dbPort), source_dbName, source_userName, source_password);
		         logger.info("获取HIVE_星环数据库连接成功！！");
			 }	
		}else if("gbase".equalsIgnoreCase(source_dbType)){
			url = "jdbc:gbase://" + source_dbIp + ":" + source_dbPort + "?useServerPrepStmts=false&rewriteBatchedStatements=true" ;
			String driName ="com.gbase.jdbc.Driver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取GBASE数据库连接成功！！");
			}else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取GBASE数据库连接成功！！");
			 }	
		
		}else if("teradata".equalsIgnoreCase(source_dbType)){//td数据库
			url ="jdbc:teradata://"+source_dbIp+"/CLIENT_CHARSET=EUC_CN,TMODE=TERA,CHARSET=ASCII,TYPE=FASTLOAD,DATABASE="+source_dbName;
			String driName="com.teradata.jdbc.TeraDriver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取Teradata数据库连接成功！！");
			}else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取Teradata数据库连接成功！！");
			 }	
		}else if("DM".equalsIgnoreCase(source_dbType)){//达梦数据库
			//jdbc:dm://localhost:12345/dbname
			url ="jdbc:dm://"+source_dbIp+":"+source_dbPort;
			String driName="dm.jdbc.driver.DmDriver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取Teradata数据库连接成功！！");
			}else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取Teradata数据库连接成功！！");
			 }	
		}else if("UXDB".equals(source_dbType)){//优炫数据库
			String driName = "com.uxsino.uxdb.Driver";
			url = "jdbc:uxdb://"+source_dbIp+":"+source_dbPort+"/"+source_dbName;
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,source_userName,source_password);
		         logger.debug("获取优炫数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, source_userName, source_password);//获取连接  
		         logger.debug("获取优炫数据库连接成功！！");
			 }				
		}else if("MongoDB".equals(source_dbType)){
			conn=makeMongoDBConnection(source_userName,source_password,source_dbIp,source_dbPort,source_dbName);		
		}else if("KINGBASE".equals(source_dbType)){
			url = "jdbc:kingbase://" + source_dbIp + ":" + source_dbPort +"/"+source_dbName ;
			String driName ="com.kingbase.Driver";
			Class.forName(driName);
			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取KINGBASE数据库连接成功！！");
			}else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取KINGBASE数据库连接成功！！");
			 }			
		}
		else if("HBASE".equals(source_dbType)){
			
			conn=makeHbaseConnection(source_dbIp,String.valueOf(source_dbPort),sourceTargetDef.getDescription(),sourceTargetDef.getDescription());	
			logger.debug("获取HBASE数据库连接成功！！");
		}else if("CIRRODATA".equals(source_dbType)){
			url = "jdbc:xcloud:@"+source_dbIp+":"+source_dbPort+"/"+source_dbName;
			String driName ="com.bonc.xcloud.jdbc.XCloudDriver";
			Class.forName(driName);
			
			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取CIRRODATA数据库连接成功！！");
			}else{	
				 logger.debug(url);
		         conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接  
		         logger.info("获取CIRRODATA数据库连接成功！！");
			 }			
		}else if("OBMYSQL".equals(source_dbType)){
			 url = "jdbc:oceanbase://"+source_dbIp+":"+source_dbPort+"/"+source_dbName+"?pool=false";
			//url = "jdbc:xcloud:@"+source_dbIp+":"+source_dbPort+"/"+source_dbName;
			String driName ="com.oceanbase.jdbc.Driver";
			Class.forName(driName);

			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取OBMYSQL数据库连接成功！！");
			}else{
				logger.debug(url);
				conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接
				logger.info("获取OBMYSQL数据库连接成功！！");
			}
		}else if("OBORACLE".equals(source_dbType)){
			url = "jdbc:oceanbase://"+source_dbIp+":"+source_dbPort+"/"+source_dbName+"?pool=false";
			String driName ="com.oceanbase.jdbc.Driver";
			Class.forName(driName);

			if(source_url!=null && !source_url.equals("")){
				conn = DriverManager.getConnection(source_url, source_userName, source_password);
				logger.info("获取OBORACLE数据库连接成功！！");
			}else{
				logger.debug(url);
				conn = DriverManager.getConnection(url,source_userName,source_password);//获取连接
				logger.info("获取OBORACLE数据库连接成功！！");
			}
		}
		
}catch(Exception e){
	throw new Exception (e);
}	
		return conn;
	}
	
	public Connection makeGbaseConnection(String sourceTargetId) throws Exception {
		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 DriverManager.registerDriver(new AS400JDBCDriver());
		 String url = "jdbc:gbase://" + ip + ":" + port + "?useServerPrepStmts=false&rewriteBatchedStatements=true" ;

		 String source_url = std.getUrl();
		 String driName = "com.gbase.jdbc.Driver";
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取GBASE数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取GBASE数据库连接成功！！");
		 }
		return conn;
	
	
	}
	
	public Connection makePostgresqlConnection(String sourceTargetId) throws Exception {


		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 DriverManager.registerDriver(new AS400JDBCDriver());
		 String url = "jdbc:postgresql://" + ip + ":" + port + "/" + dataBaseName;
		 String source_url = std.getUrl();
		 String driName = "org.postgresql.Driver";
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取POSTGRESQL数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取POSTGRESQL数据库连接成功！！");
		 }
		return conn;
	
	
	}
	public Connection makeAs400Connection(String sourceTargetId) throws Exception {


		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 DriverManager.registerDriver(new AS400JDBCDriver());
		 String url = "jdbc:as400://"+ip+":"+port+"/"+dataBaseName;
		 String source_url = std.getUrl();
		 String driName = "com.ibm.as400.access.AS400JDBCConnection";
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取AS400数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取AS400数据库连接成功！！");
		 }
		return conn;
	
	
	}


	public Connection makeMysqlConnection(String sourceTargetId)throws Exception {

		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 
		 String FILE_CHARSET = std.getFileCharset();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		// String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET+"&amp;zeroDateTimeBehavior=convertToNull";
		 
		 //String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET;
		 
		 String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?characterEncoding="+FILE_CHARSET+"&zeroDateTimeBehavior=convertToNull";
		 
		 String source_url = std.getUrl();
		 String driName = "com.mysql.jdbc.Driver";
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取MYSQL数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取MYSQL数据库连接成功！！");
		 }
		return conn;
	
	}

	
	public Connection makeTiDBConnection(String sourceTargetId)throws Exception {

		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 
		 String FILE_CHARSET = std.getFileCharset();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		// String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET+"&amp;zeroDateTimeBehavior=convertToNull";
		 
		 //String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET;
		 
		 String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?characterEncoding="+FILE_CHARSET+"&zeroDateTimeBehavior=convertToNull";
		 
		 String source_url = std.getUrl();
		 String driName = "com.mysql.jdbc.Driver";
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取TiDB数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取TiDB数据库连接成功！！");
		 }
		return conn;
	
	}
	public Connection makeSqlserverConnection(String sourceTargetId)throws  Exception  {
		
		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String url = "jdbc:jtds:sqlserver://" + ip + ":" + port+ "/"+ dataBaseName;
		 String source_url = std.getUrl();
		 String driName = "net.sourceforge.jtds.jdbc.Driver";  
		 if(source_url!=null && !source_url.equals("")){
			 
			 
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取SQLSERVER数据库连接成功！！");				 
		 }else{
			 //Class.forName( "net.sourceforge.jtds.jdbc.Driver");  
			// conn = DriverManager.getConnection( "jdbc:jtds:sqlserver://" + ip + ":" + port+ "/"+ dataBaseName, user, pass);
			 logger.debug(url);
	        Class.forName(driName);//指定连接类型  
	        conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取SQLSERVER数据库连接成功！！");
		 }
		return conn;
	}
	public Connection makeInformixConnection(String sourceTargetId)throws  Exception  {
		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String serverName = std.getMachineName();
		 //暂时使用，页面加上后去掉
		 serverName =std.getMachineName();
		 //去掉
		 String url = "jdbc:informix-sqli://" + ip + ":" + port+ "/" + dataBaseName + ":INFORMIXSERVER="+ serverName+";NEWCODESET=GB2312,8859-1,819;ifx_use_strenc=true;";
		 String driName ="com.informix.jdbc.IfxDriver";
		 String source_url = std.getUrl();
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取INFORMIX数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取INFORMIX数据库连接成功！！");
		 }
		return conn;
	}
	public Connection makeSybaseConnection(String sourceTargetId)throws  Exception  {
		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String url = "jdbc:jtds:sybase://"+ip+":"+port+"/"+dataBaseName;
		 String source_url = std.getUrl();
		 String driName =  "net.sourceforge.jtds.jdbc.Driver";  
		
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName).newInstance();//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
		         logger.info("获取SYBASE数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName).newInstance();//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取SYBASE数据库连接成功！！");
			 }
		return conn;
	}


	public Connection makeOracleConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		String pass ="";
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String url = "jdbc:oracle:thin:@"+ip+":"+port+":"+dataBaseName;
		 String source_url = std.getUrl();
		 String driName =  "oracle.jdbc.OracleDriver";  

			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
		         logger.info("获取ORACLE数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取ORACLE数据库连接成功！！");
			 }
		return conn;
	}

	
	
	public Connection makeUxDBConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		String pass ="";
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		
		
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 
	//	 Class.forName("com.uxsino.uxdb.Driver");
       //  String url = "jdbc:uxdb://172.16.1.249:5432/uxdb";
         
		 String url = "jdbc:uxdb://"+ip+":"+port+"/"+dataBaseName;
		 String source_url = std.getUrl();
		 String driName =  "com.uxsino.uxdb.Driver";  

			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
		         logger.info("获取优炫数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取优炫数据库连接成功！！");
			 }
		return conn;
	}


	public Connection makeDB2Connection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		String pass ="";
		
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String url = "jdbc:db2://"+ip+":"+port+"/"+dataBaseName;
		 String source_url = std.getUrl();
		 String driName = "com.ibm.db2.jcc.DB2Driver";
		 System.setProperty("db2.jcc.charsetDecoderEncoder", "3");
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
				 logger.info("获取DB2数据库连接成功！！");
			 }else{	
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取DB2数据库连接成功！！");
			 }
		return conn;
	}

	/**
	 * oceanbaseOracle
	 * @param sourceTargetId
	 * @return
	 * @throws Exception
	 */
	public Connection makeOBOracleConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		String pass ="";

		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		String ip = std.getIpAddress();
		int port = std.getPortNumber();
		String dataBaseName = std.getDatabaseName();
		String user = std.getDatabaseUser();
		pass = std.getDatabasePassword();
		pass = stringEncrypter.decrypt(pass);
		String url = "jdbc:oceanbase://"+ip+":"+port+"/"+dataBaseName+"?pool=false";
		String source_url = std.getUrl();
		String driName = "com.oceanbase.jdbc.Driver";
		if(source_url!=null && !source_url.equals("")){
			Class.forName(driName);//指定连接类型
			conn = DriverManager.getConnection(source_url,user,pass);
			logger.info("获取OBOracle数据库连接成功！！");
		}else{
			logger.debug(url);
			Class.forName(driName);//指定连接类型
			conn = DriverManager.getConnection(url, user, pass);//获取连接
			logger.info("获取OBOracle数据库连接成功！！");
		}
		return conn;
	}

	/**
	 * oceanbaseMysql
	 * @param sourceTargetId
	 * @return
	 * @throws Exception
	 */
	public Connection makeOBMysqlConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		String pass ="";

		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		String ip = std.getIpAddress();
		int port = std.getPortNumber();
		String dataBaseName = std.getDatabaseName();
		String user = std.getDatabaseUser();
		pass = std.getDatabasePassword();
		pass = stringEncrypter.decrypt(pass);
		String url = "jdbc:oceanbase://"+ip+":"+port+"/"+dataBaseName+"?pool=false";
		String source_url = std.getUrl();
		String driName = "com.oceanbase.jdbc.Driver";
		if(source_url!=null && !source_url.equals("")){
			Class.forName(driName);//指定连接类型
			conn = DriverManager.getConnection(source_url,user,pass);
			logger.info("获取OBMysql数据库连接成功！！");
		}else{
			logger.debug(url);
			Class.forName(driName);//指定连接类型
			conn = DriverManager.getConnection(url, user, pass);//获取连接
			logger.info("获取OBMysql数据库连接成功！！");
		}
		return conn;
	}

	/**
	 * GP数据库连接
	 * @param sourceTargetId
	 * @return
	 * @throws Exception
	 */
	public Connection makeGPConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");		
		String pass = "";
		
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 
		 //jdbc:postgresql://50.50.50.233:5432/test
		 String url = "jdbc:postgresql://"+ip+":"+port+"/"+dataBaseName;
		 String source_url = std.getUrl();
		 String driName = "org.postgresql.Driver";
		
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
				 logger.info("获取GP数据库连接成功！！");
			 }else{	
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取GP数据库连接成功！！");
			 }
		return conn;
	}
	
	public Connection makeGPConnection(String source_url,String user,String pass) throws  Exception {
		Connection conn = null;

		 String driName = "org.postgresql.Driver";
		
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
				 logger.info("获取GP数据库连接成功！！");
		return conn;
	}

	public static void dropConnection(Connection conection) {
		try {
			if (conection != null)
				conection.close(); 
		} catch (Exception e) {
			logger.error("关闭连接错误信息："+e.getMessage());
			// Trace.print("Exception while closing the connection");
		}
	}
	
	/**
	 * 获取系统库中的序列
	 * @param paramString1
	 * @param paramString2
	 * @param paramLong
	 * @return
	 */
	 public long getSequence(String paramString1,long paramLong)
	  {
	    long l1 = 0L;
	    long l2 = 0L;
	    long l3 = -1L;
	    long currVal = 0L;
	    SequencesMapper sequenceMapper = (SequencesMapper) SpringUtil.getBean("sequencesMapper"); 
	    try
	    {
	      synchronized (this)
	      {
	    	Sequences sequences =  sequenceMapper.selectByPrimaryKey(paramString1);
	       
	          l1 = sequences.getSeqIncrementVal();
	          l2 = sequences.getSeqCurrVal();
	          l3 = sequences.getSeqNextVal();
	          if (sequences==null)
	            l3 = -1L;
	         

	          currVal = l2 + l1;
	        if ((l3 != -1L) && (currVal > l3))
	        {
	          l2 += l1;
	          currVal = l2;
	        }
	        sequenceMapper.updateCurrvalByTable(paramString1,Long.toString(currVal));
	      }
	    }
	    catch (Exception localException1)
	    {
	    logger.error("[ConnectionBroker.java]  getSequence() error occured " + localException1);
	      
	    currVal = -1L;
	    }
	    return currVal;
	  }	
	 
	 
	 public Connection makeInformixHloadConnection(String sourceTargetId)throws  Exception  {
		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String serverName = std.getMachineName();
		 //暂时使用，页面加上后去掉
		 serverName =std.getMachineName();
		 //去掉
		 
		 
		 
		 /*  Class.forName("com.ddtek.jdbc.informix.InformixDriver");
	         // Establish the Connection
	         String url ="jdbc:datadirect:informix://172.16.1.202:6065;InformixServer=lo_demo_on;DatabaseName=source";

	         conn = DriverManager.getConnection(url, "informix", "informix");*/
	         
	         
		 String url = "jdbc:datadirect:informix://" + ip + ":" + port+ ";InformixServer=" + serverName + ";DatabaseName="+ dataBaseName;//NEWCODESET=GB2312,8859-1,819;ifx_use_strenc=true;";
		 String driName ="com.ddtek.jdbc.informix.InformixDriver";
		 String source_url = std.getUrl();
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取Hload方式INFORMIX数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取Hload方式INFORMIX数据库连接成功！！");
		 }
		return conn;
	}
	 
	 
	 public Connection makeSqlserverHloadConnection(String sourceTargetId)throws  Exception  {
		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String serverName = std.getMachineName();
		 //暂时使用，页面加上后去掉
		 serverName =std.getMachineName();
		 //去掉
		 
		 String driName = "com.ddtek.jdbc.sqlserver.SQLServerDriver";
         String url ="jdbc:datadirect:sqlserver://"+ip+":"+ port+";DatabaseName="+dataBaseName;
		 
		// String url = "jdbc:datadirect:informix://" + ip + ":" + port+ ";InformixServer=" + serverName + ";DatabaseName="+ dataBaseName;//NEWCODESET=GB2312,8859-1,819;ifx_use_strenc=true;";
		// String driName ="com.ddtek.jdbc.informix.InformixDriver";
		 String source_url = std.getUrl();
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取Hload方式SQLSERVER数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取Hload方式INFORMIX数据库连接成功！！");
		 }
		return conn;
	}
	 
	 
	 public Connection makeMysqlHloadConnection(String sourceTargetId)throws Exception {

		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 
		 String strFileCharacter = std.getFileCharset();
		 if(strFileCharacter.equals("database")){
				strFileCharacter="GBK";
			}
		 
		 
		 String url = "jdbc:datadirect:mysql://"+ip+":"+port+";DatabaseName="+dataBaseName+";characterEncoding="+strFileCharacter;
		 //String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?characterEncoding=utf-8&zeroDateTimeBehavior=convertToNull";
		 String source_url = std.getUrl();
		 String driName = "com.ddtek.jdbc.mysql.MySQLDriver";
		 if(source_url!=null && !source_url.equals("")){
			 Class.forName(driName);//指定连接类型  
			 conn = DriverManager.getConnection(source_url,user,pass);
	         logger.info("获取MYSQL数据库连接成功！！");				 
		 }else{
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取MYSQL数据库连接成功！！");
		 }
		return conn;
	
	}
	 public Connection makeSybaseImportFileConnection(String sourceTargetId)throws  Exception  {
		 Connection conn = null;
		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String url = "jdbc:sybase:Tds:"+ip+":"+port+"/"+dataBaseName;
		 String source_url = std.getUrl();
		 String driName =  "com.sybase.jdbc4.jdbc.SybDriver";  
		
			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName).newInstance();//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
		         logger.info("获取SYBASE数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName).newInstance();//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取SYBASE数据库连接成功！！");
			 }
		return conn;
	}
	 
	 
	public Connection makeDMConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		String pass ="";
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String url = "jdbc:dm://"+ip+":"+port;
		 String source_url = std.getUrl();
		 String driName =  "dm.jdbc.driver.DmDriver";  

			 if(source_url!=null && !source_url.equals("")){
				 Class.forName(driName);//指定连接类型  
				 conn = DriverManager.getConnection(source_url,user,pass);
		         logger.info("获取DM数据库连接成功！！");				 
			 }else{
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取DM数据库连接成功！！");
			 }
		return conn;
	}
	 
	 /**
	  * 获取源,目标库信息
	  * @param sourceTargetId
	  * @return
	  * @throws Exception
	  */
	 public SourceTargetDef getSourceTargetDef(String sourceTargetId) throws Exception {

		 String pass ="";
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		 SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 std.setDatabasePassword(pass);
		return std;
	
	
	}
	 
	  public Connection makeMongoDBConnection(String sourceTargetId)
			    throws Exception
			  {
			    String pass = "";
			    StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			    

			    SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			    SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
			    String ip = std.getIpAddress();
			    int port = std.getPortNumber().intValue();
			    String dataBaseName = std.getDatabaseName();
			    String user = std.getDatabaseUser();
			    pass = std.getDatabasePassword();
			    pass = stringEncrypter.decrypt(pass);
			    


			    String url = "mongodb://" + user + ":" + pass + "@" + ip + ":" + port + "/?authSource=" + dataBaseName;
			    
			    return new MongoDbConnection(url);
			  }	 
	  public Connection makeMongoDBConnection(String user, String pass ,String ip ,int  port ,String dataBaseName)
	    throws Exception {


	    String url = "mongodb://" + user + ":" + pass + "@" + ip + ":" + port + "/?authSource=" + dataBaseName;
	    
	    return new MongoDbConnection(url);
	  }	 
	  
	  
	  public Connection makeKingBaseBConnection(String user, String pass ,String ip ,int  port ,String dataBaseName)
	    throws Exception {

	    String url = "jdbc:kingbase://" + ip + ":" + port +  "/" + dataBaseName;
	    
	    return new MongoDbConnection(url);
	  }	 
	  
	  public Connection makeHbaseConnection(String sourceTargetId)
			    throws Exception
			  {
			    String pass = "";
			    StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			    

			    SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			    SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
			    String ip = std.getIpAddress();
			    String port = std.getPortNumber()==null?null:String.valueOf(std.getPortNumber());
			    String dataBaseName = std.getDatabaseName();
			    String user = std.getDatabaseUser();
			    pass = std.getDatabasePassword();
			    pass = stringEncrypter.decrypt(pass);
			    HbaseConnection con=new HbaseConnection(ip,port,std.getDescription(),std.getBusinessType());
			    return con;
			  } 
	  
	  public Connection makeHbaseConnection(String quorum, String clientPort ,String znodeParent,String businessType) throws Exception {
		  HbaseConnection con= new HbaseConnection(quorum,clientPort,znodeParent,businessType);
			    return con;
			  }	 
	  
	  
	  public Connection makeKingBaseConnection(String sourceTargetId) throws  Exception {
			Connection conn = null;
			String pass ="";
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			
			
			SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
			 String ip = std.getIpAddress();
			 int port = std.getPortNumber();
			 String dataBaseName = std.getDatabaseName();
			 String user = std.getDatabaseUser();
			 pass = std.getDatabasePassword();
			 pass = stringEncrypter.decrypt(pass);
			 //jdbc:kingbase://172.16.1.234:54321/source
			 String url = "jdbc:kingbase://"+ip+":"+port+"/"+dataBaseName;
			 String source_url = std.getUrl();
			 String driName =  "com.kingbase.Driver";  

				 if(source_url!=null && !source_url.equals("")){
					 Class.forName(driName);//指定连接类型  
					 conn = DriverManager.getConnection(source_url,user,pass);
			         logger.info("获取KingBase数据库连接成功！！");				 
				 }else{
					 logger.debug(url);
			         Class.forName(driName);//指定连接类型  
			         conn = DriverManager.getConnection(url, user, pass);//获取连接  
			         logger.info("获取KingBase数据库连接成功！！");
				 }
			return conn;
		}

	  
	  public Connection makeCirroDataConnection(String sourceTargetId) throws  Exception {
			Connection conn = null;
			String pass ="";
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			
			SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
			 String ip = std.getIpAddress();
			 int port = std.getPortNumber();
			 String dataBaseName = std.getDatabaseName();
			 String user = std.getDatabaseUser();
			 pass = std.getDatabasePassword();
			 pass = stringEncrypter.decrypt(pass);
			 //jdbc:kingbase://172.16.1.234:54321/source
		   //  conn = DriverManager.getConnection("jdbc:xcloud:@172.16.1.102:1805/cirro_db", "cirro_user","cirro_user");  
		     
			 String url = "jdbc:xcloud:@"+ip+":"+port+"/"+dataBaseName;
			 String source_url = std.getUrl();
			 String driName =  "com.bonc.xcloud.jdbc.XCloudDriver";  

				 if(source_url!=null && !source_url.equals("")){
					 Class.forName(driName);//指定连接类型  
					 conn = DriverManager.getConnection(source_url,user,pass);
			         logger.info("获取CirooData数据库连接成功！！");				 
				 }else{
					 logger.debug(url);
			         Class.forName(driName);//指定连接类型  
			         conn = DriverManager.getConnection(url, user, pass);//获取连接  
			         logger.info("获取CirooData数据库连接成功！！");
				 }
			return conn;
		}

	  
	  
	 public static void main(String[] arg) throws ClassNotFoundException, SQLException {

		if(true){
			try {
				getMysqlConnection();
			} catch (Exception e) {
				e.printStackTrace();
			}
			return ;
		}



		 ConnectionBroker conBro = new ConnectionBroker();
		 String ip = "10.51.252.72";
		 int port = 1806;
		 String dataBaseName = "DB_DLA";
		 String user = "mds";
		 String pass = "mdsadmin1##";

		 String url = "jdbc:xcloud:@"+ip+":"+port+"/"+dataBaseName;
		 String driName =  "com.bonc.xcloud.jdbc.XCloudDriver";
		Connection conn =null;
			 logger.debug(url);
			 Class.forName(driName);//指定连接类型
			 conn = DriverManager.getConnection(url, user, pass);//获取连接
			 logger.info("获取CirooData数据库连接成功！！");

		 String sql = "select unload_senten from (select unload_senten from  dlaetl.dla_unload_conf where nctable='ODS.O_CUP_IND_ACOMA_NC' and  DONESYS='DDP' order by TO_NUMBER(build_date) desc ) limit 1";

		String str = DBUtils.getColStr(sql,conn);

		System.out.println("str=:"+str);
		//select AB20CU,AB20STDB,AB20STDE,AB20USES,AB20EGRT,ETL_DATE from ods.O_COR_ABPF20

		 String[] aa1 = str.split(" ");
		 String strNew = "";
		 for(int i=0;i<aa1.length;i++){
			String bb =  aa1[i];
		 	//System.out.println("str["+i+"]=:"+bb);
		 	if(bb.indexOf(",")>=0){
		 		strNew = bb;
			}
		 }

		 System.out.println("strNew==:"+strNew);


		String[] strs = strNew.split(",");

		 for(int i=0;i<strs.length;i++){
			 String bb =  strs[i];
			 System.out.println("--->str["+i+"]=:"+bb);
		 }

		 /* String pass = "";
		    String ip = "10.160.120.34";
		    String port = "2181";
		    String dataBaseName = "bonc";
		    String user = "bonc";
		    pass = "bonc";
		    try {
				HbaseConnection con=new HbaseConnection(ip,port,"/hbase","SOURCE");
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}*/
		 
	 }




	public static Connection getMysqlConnection()throws Exception {

		Connection conn = null;
		String pass ="";

		String ip = "10.51.236.10";
		int port = 3306;

		String FILE_CHARSET = "UTF-8";
		//String dataBaseName = "tuomin220325";
		String dataBaseName = "tuomin220426";
		String user = "root";
		pass = "1234567";
		// String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET+"&amp;zeroDateTimeBehavior=convertToNull";

		//String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET;

		String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?characterEncoding="+FILE_CHARSET+"&zeroDateTimeBehavior=convertToNull";

		String driName = "com.mysql.jdbc.Driver";
		if(source_url!=null && !source_url.equals("")){
			Class.forName(driName);//指定连接类型
			conn = DriverManager.getConnection(source_url,user,pass);
			logger.info("获取MYSQL数据库连接成功！！");
		}else{
			logger.debug(url);
			Class.forName(driName);//指定连接类型
			conn = DriverManager.getConnection(url, user, pass);//获取连接
			logger.info("获取MYSQL数据库连接成功！！");
		}
		return conn;

	}
	 
	 
	 
}