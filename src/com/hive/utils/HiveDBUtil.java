package com.hive.utils;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLDecoder;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.LocatedFileStatus;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.RemoteIterator;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.log4j.Logger;

import com.core.utils.DBUtils;
import com.zhhr.entity.Parameters;
import com.zhhr.util.ParamUtil;

public class HiveDBUtil extends DBUtils {

	private static Logger logger = Logger.getLogger(HiveDBUtil.class);

	/**
	 * 获取数据list<map<列（建议标题）名，列内容>>
	 * 
	 * @param strQuery
	 * @param objConnection
	 * @return
	 * @throws SQLException
	 * @throws UnsupportedEncodingException 
	 */
	public static List<LinkedHashMap<String, String>> queryListMap(
			String tableOwner, String tableName, String strQuery,
			long scanCount, Connection objConnection) throws SQLException, UnsupportedEncodingException {

		boolean isPartition = HiveHelper.isPartition(objConnection, tableOwner,
				tableName);

		if (isPartition) {

			List<String> part_list = HiveHelper.getShowPartitions(
					objConnection, tableOwner, tableName);
			String sql = "";
			Statement statement = null;
			ResultSet rstSrc = null;
			ResultSetMetaData rsmd = null;

			List list = new ArrayList<LinkedHashMap>();
			Map map = null;

			try {
				statement = objConnection.createStatement();

			   String partitions = part_list.get(part_list.size()==0?0:part_list.size()-1);
					String partition_where = "";

					if (null != partitions && partitions.indexOf("/") != -1) {
						String[] part = partitions.split("/");
						for (String pt : part) {
							partition_where += pt.split("=")[0] + "='"
									+ pt.split("=")[1] + "' and ";
						}
						partition_where += " 1=1 ";

					} else {
						partition_where = partitions.split("=")[0] + "='"
								+ partitions.split("=")[1] + "'";
					}
					// select * from table where partion='' limit 100;
					sql = "select * from " + tableOwner + "." + tableName
							+ " where " + URLDecoder.decode(partition_where,"utf-8") + " limit "
							+ scanCount;

					logger.info("获取最新分区sql：" + sql);

					// strQuery = "select * from SYSIBM.SYSTABLES";
					rstSrc = statement.executeQuery(sql);
					rsmd = rstSrc.getMetaData();
					int noOfColumns = rsmd.getColumnCount();


					while ((rstSrc != null) && (rstSrc.next())) {

						map = new LinkedHashMap();
						for (int i = 1; i <= noOfColumns; i++) {
							// System.out.println(rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));

							map.put(rsmd.getColumnLabel(i).split("\\.")[1],
									rstSrc.getString(i));
						}
						list.add(map);
						if (list.size() == scanCount) {
							break;
						}
					}
			
					//查询所有的分区，若果有许多小表的话，会严重影响到扫描的效率。取最新的一个分区表的数量 -20200518 wangmin
//					for (String partitions : part_list) {
//						String partition_where = "";
//
//						if (null != partitions && partitions.indexOf("/") != -1) {
//							String[] part = partitions.split("/");
//							for (String pt : part) {
//								partition_where += pt.split("=")[0] + "='"
//										+ pt.split("=")[1] + "' and ";
//							}
//							partition_where += " 1=1 ";
//
//						} else {
//							partition_where = partitions.split("=")[0] + "='"
//									+ partitions.split("=")[1] + "'";
//						}
//						// select * from table where partion='' limit 100;
//						sql = "select * from " + tableOwner + "." + tableName
//								+ " where " + URLDecoder.decode(partition_where,"utf-8") + " limit "
//								+ scanCount;
//
//						logger.info(">>分区sql=" + sql);
//
//						// strQuery = "select * from SYSIBM.SYSTABLES";
//						rstSrc = statement.executeQuery(sql);
//						rsmd = rstSrc.getMetaData();
//						int noOfColumns = rsmd.getColumnCount();
//
//
//						while ((rstSrc != null) && (rstSrc.next())) {
//
//							map = new LinkedHashMap();
//							for (int i = 1; i <= noOfColumns; i++) {
//								// System.out.println(rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));
//
//								map.put(rsmd.getColumnLabel(i).split("\\.")[1],
//										rstSrc.getString(i));
//							}
//							list.add(map);
//							if (list.size() == scanCount) {
//								break;
//							}
//						}
//
//						if (list.size() == scanCount) {
//							break;
//
//						}
//
//					}	
				
				return list;
			} catch (SQLException e) {
				logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
				throw new SQLException(e);
			} finally {
				try {
					if (rstSrc != null) {
						rstSrc.close();
					}
					rstSrc = null;
					if (rsmd != null) {
						rsmd = null;
					}
					if (statement != null) {
						statement.close();
					}
					statement = null;
				} catch (Exception e) {
					logger.error(e.getMessage());
				}
			}

		} else {

			//logger.info(">>strQuery==:" + strQuery);
			Statement statement = null;
			ResultSet rstSrc = null;
			ResultSetMetaData rsmd = null;
			List list = new ArrayList<LinkedHashMap>();
			Map map = null;
			try {
				statement = objConnection.createStatement();
				// strQuery = "select * from SYSIBM.SYSTABLES";
				rstSrc = statement.executeQuery(strQuery);
				rsmd = rstSrc.getMetaData();
				int noOfColumns = rsmd.getColumnCount();
				while ((rstSrc != null) && (rstSrc.next())) {

					map = new LinkedHashMap();
					for (int i = 1; i <= noOfColumns; i++) {
						// System.out.println(rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));
						map.put(rsmd.getColumnLabel(i).split("\\.")[1], rstSrc
								.getString(i));
					}
					list.add(map);
				}
				return list;
			} catch (SQLException e) {
				logger.error("执行sql,出现异常：" + strQuery);
				e.printStackTrace();
				throw new SQLException(e);
			} finally {
				try {
					if (rstSrc != null) {
						rstSrc.close();
					}
					rstSrc = null;
					if (rsmd != null) {
						rsmd = null;
					}
					if (statement != null) {
						statement.close();
					}
					statement = null;
				} catch (Exception e) {
					logger.error("关闭数据库连接出现异常:");
					e.printStackTrace();
				}
			}
		}

	}
	
	
	
	
	/**
	 * 获取数据list<map<列（建议标题）名，列内容>>
	 * 
	 * @param strQuery
	 * @param objConnection
	 * @return
	 * @throws SQLException
	 * @throws UnsupportedEncodingException 
	 */
	public static List<LinkedHashMap<String, String>> queryListMapByYunNanMobile(
			String tableOwner, String tableName, String strQuery,
			long scanCount, Connection objConnection) throws SQLException, UnsupportedEncodingException {

		logger.info(">>strQuery==:" + strQuery);
		Statement statement = null;
		ResultSet rstSrc = null;
		ResultSetMetaData rsmd = null;
		List list = new ArrayList<LinkedHashMap>();
		Map map = null;
		try {
			statement = objConnection.createStatement();
			// strQuery = "select * from SYSIBM.SYSTABLES";
			rstSrc = statement.executeQuery(strQuery);
			rsmd = rstSrc.getMetaData();
			int noOfColumns = rsmd.getColumnCount();
			while ((rstSrc != null) && (rstSrc.next())) {

				map = new LinkedHashMap();
				for (int i = 1; i <= noOfColumns; i++) {
					// System.out.println(rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));
					map.put(rsmd.getColumnLabel(i).split("\\.")[1], rstSrc
							.getString(i));
				}
				list.add(map);
			}
			return list;
		} catch (SQLException e) {
			logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
			throw new SQLException(e);
		} finally {
			try {
				if (rstSrc != null) {
					rstSrc.close();
				}
				rstSrc = null;
				if (rsmd != null) {
					rsmd = null;
				}
				if (statement != null) {
					statement.close();
				}
				statement = null;
			} catch (Exception e) {
				logger.error(e.getMessage());
			}
		}
	

	}
	public static Configuration getHDFSConfiguration(String sourceOrTarget ) {
		Configuration conf = new Configuration();
		//配置高可用性
		Parameters para=null;
		if("source".equals(sourceOrTarget)) {
			//源
			para=ParamUtil.getParam("HDFS_SOURCE_HA");
		}else {
			//目标
			para=	ParamUtil.getParam("HDFS_TARGET_HA");
		}
		if (para!=null&&"Y".equalsIgnoreCase(para.getValue())) {
			logger.info(sourceOrTarget+" HA 配置："+para.getDescription());
			String description=para.getDescription();
		/*	for(String path: description.split(",")) {
				logger.info(sourceOrTarget+" HA 配置文件地址："+path);
				conf.addResource(path);
			}*/
			for(String desc: description.split("\r\n")) {
				String[] descs =desc.split("=");
				logger.info(descs[0]+" HA 配置文件地址："+descs[1]);
				conf.set(descs[0],descs[1]);
			}
			
		}else {
	      // conf.set("fs.defaultFS", para.getDescription());
			 conf.set("fs.defaultFS",ParamUtil.getParam("HIVE_TARGET_HDFS_PATH").getValue());
		}
		//配置kerberos
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HDFS_TARGET_KERBEROS"))) {
			conf.set("hadoop.security.authentication", "kerberos");
			String krb5Conf=null;
			String loginUser=null;
			String keytab=null;
			String namenodePrincipal =null;
			if("source".equals(sourceOrTarget)) {
				 krb5Conf = ParamUtil.getParamValue("HIVE_SOURCE_HDFS_KERBEROS_KRB");
				 loginUser = ParamUtil.getParamValue("HIVE_SOURCE_HDFS_KERBEROS_USER");	
				 keytab = ParamUtil.getParamValue("HIVE_SOURCE_HDFS_KERBEROS_KEYTAB");
			      namenodePrincipal =ParamUtil.getParamValue("HDFS_SOURCE_NAMENODE_KERBEROS_PRINCIPAL");
			}else {
				 krb5Conf = ParamUtil.getParamValue("HDFS_TARGET_KERBEROS_KRB5_PATH");
				 loginUser = ParamUtil.getParamValue("HDFS_TARGET_KERBEROS_LOGINUSER");
				 keytab = ParamUtil.getParamValue("HDFS_TARGET_KERBEROS_KEYTAB_PATH");
			     namenodePrincipal =ParamUtil.getParamValue("HDFS_TARGET_NAMENODE_KERBEROS_PRINCIPAL");

			}
			System.setProperty("java.security.krb5.conf", krb5Conf);
			conf.set("dfs.namenode.kerberos.principal", namenodePrincipal);
			conf.set("dfs.datanode.kerberos.principal", namenodePrincipal);
			UserGroupInformation.setConfiguration(conf);
			try {
				UserGroupInformation.loginUserFromKeytab(loginUser,keytab);
				logger.info(sourceOrTarget+" HDFS身份认证成功： "+loginUser+",krb5Conf="+krb5Conf+",keytab="+keytab+",namenodePrincipal="+namenodePrincipal);
			} catch (IOException e) {
				logger.error(sourceOrTarget+" HDFS身份认证失败： "+loginUser+",krb5Conf="+krb5Conf+",keytab="+keytab+",namenodePrincipal="+namenodePrincipal);
				e.printStackTrace();
			}
		}
		return conf;
	}
	
	public static Configuration getConfiguration( ) {
		Configuration conf = new Configuration();
		
		//配置高可用性
		Parameters para=null;
//		if("source".equals(sourceOrTarget)) {
//			//源
//			para=ParamUtil.getParam("HDFS_SOURCE_HA");
//		}else {
			//目标
			para=	ParamUtil.getParam("HDFS_TARGET_HA");
		//}
		if (para!=null&&"Y".equalsIgnoreCase(para.getValue())) {
			logger.info(" HA 配置："+para.getDescription());
			String description=para.getDescription();
		/*	for(String path: description.split(",")) {
				logger.info(sourceOrTarget+" HA 配置文件地址："+path);
				conf.addResource(path);
			}*/
			for(String desc: description.split("\r\n")) {
				String[] descs =desc.split("=");
				logger.info(descs[0]+" HA 配置文件地址："+descs[1]);
				conf.set(descs[0],descs[1]);
			}
		}	
		//配置高可用性
//		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HDFS_HA"))) {
//	/*		Configuration conf = new Configuration();
//			//设置配置相关的信息，分别对应hdfs-site.xml core-site.xml
//			//Advanced core-site 
//	        conf.set("fs.defaultFS", "hdfs://mycluster");
//	        //Custom hdfs-site 
//	        conf.set("dfs.nameservices", "mycluster");
//	        conf.set("dfs.ha.namenodes.mycluster", "nn1,nn2");
//	        conf.set("dfs.namenode.rpc-address.mycluster.nn1", "master.hdp:8020");
//	        conf.set("dfs.namenode.rpc-address.mycluster.nn2", "slave1.hdp:8021");
//	        conf.set("dfs.client.failover.proxy.provider.mycluster", "org.apache.hadoop.hdfs.server.namenode.ha.ConfiguredFailoverProxyProvider");
//			//FileSystem	fs = FileSystem.get(conf);
//	        FileSystem	fs = FileSystem.get(new URI("hdfs://mycluster"), conf,"hadoop");*/
//	        
//			String defaultFS = ParamUtil.getParamValue("HDFS_HA_DEFAULTFS_VALUE");
//			String nameservices_value = ParamUtil.getParamValue("HDFS_HA_NAMESERVICES_VALUE");
//			String namenodes_key = ParamUtil.getParamValue("HDFS_HA_NAMENODES_KEY");
//			String namenodes_value = ParamUtil.getParamValue("HDFS_HA_NAMENODES_VALUE");
//			String rpcaddress_key_1 = ParamUtil.getParamValue("HDFS_HA_RPC_ADDRESS_KEY_1");
//			String rpcaddress_value_1 = ParamUtil.getParamValue("HDFS_HA_RPC_ADDRESS_VALUE_1");
//			String rpcaddress_key_2 = ParamUtil.getParamValue("HDFS_HA_RPC_ADDRESS_KEY_2");
//			String rpcaddress_value_2 = ParamUtil.getParamValue("HDFS_HA_RPC_ADDRESS_VALUE_2");
//			String cfproxy_key = ParamUtil.getParamValue("HDFS_HA_CLIENT_FAILOVER_PROXY_KEY");
//			String cfproxy_value = ParamUtil.getParamValue("HDFS_HA_CLIENT_FAILOVER_PROXY_VALUE");
//
//			conf.set("fs.defaultFS", defaultFS);
//			conf.set("dfs.nameservices", nameservices_value);
//			conf.set(namenodes_key, namenodes_value);
//			conf.set(rpcaddress_key_1, rpcaddress_value_1);
//			conf.set(rpcaddress_key_2, rpcaddress_value_2);
//			conf.set(cfproxy_key, cfproxy_value);
//		}
		//配置kerberos
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HDFS_TARGET_KERBEROS"))) {
			
			   String krb5File = ParamUtil.getParamValue("HDFS_TARGET_KERBEROS_KRB5_PATH");
			    /** kerberos principal*/
		        String kerUser =ParamUtil.getParamValue("HDFS_TARGET_KERBEROS_LOGINUSER");
		        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
		        String keyPath =ParamUtil.getParamValue("HDFS_TARGET_KERBEROS_KEYTAB_PATH");
		        String namenodePrincipal =ParamUtil.getParamValue("HDFS_TARGET_NAMENODE_KERBEROS_PRINCIPAL");
			/** 设置安全认证方式为kerberos */
			conf.set("hadoop.security.authentication", "kerberos");
			conf.set("dfs.namenode.kerberos.principal", namenodePrincipal);
			conf.set("dfs.datanode.kerberos.principal", namenodePrincipal);
			 /** 设置krb5.conf到环境变量*/
			System.setProperty("java.security.krb5.conf",krb5File);
			UserGroupInformation.setConfiguration(conf);
			try {
				UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
				logger.info("HDFS 身份验证成功：kerUser="+kerUser+",keyPath="+keyPath+",krb5File="+krb5File+",namenodePrincipal="+namenodePrincipal);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return conf;
	}
	/***
	 *  获取目标hdfs的ip
	 * @return
	 */
//	public static String getTargetHdfsAddress() {
//		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HDFS_HA"))) {
//			return ParamUtil.getParamValue("HDFS_HA_DEFAULTFS_VALUE")+File.separator;
//		}else{
//			//return  ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH_PRE");
//			return  ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH");
//		}
//	}
	public static List<String>  getHdfsFiles(FileSystem fileSystem,String pathString){
		List<String> list=new ArrayList<String>();
		Path path=new Path(pathString);
		try {
			RemoteIterator<LocatedFileStatus> iterator=	fileSystem.listFiles(path, true);
			while (iterator.hasNext()) {  
				LocatedFileStatus fileStatus =iterator.next();  
			    list.add(fileStatus.getPath().toString());
			}
		} catch (IOException e) {
			e.printStackTrace();
		}  
		return  list;
	}
}
