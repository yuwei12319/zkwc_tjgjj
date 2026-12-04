package com.cirrodata.utils;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;

public class CirroDataDBUtil extends DBUtils {

	private static Logger logger = Logger.getLogger(CirroDataDBUtil.class);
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
		return null;
		
		/*

		boolean isPartition = CirroDataHelper.isPartition(objConnection, tableOwner,
				tableName);

		if (isPartition) {

			List<String> part_list = CirroDataHelper.getShowPartitions(
					objConnection, tableOwner, tableName);
			String sql = "";
			Statement statement = null;
			ResultSet rstSrc = null;
			ResultSetMetaData rsmd = null;

			List list = new ArrayList<LinkedHashMap>();
			Map map = null;

			try {
				statement = objConnection.createStatement();



				for (String partitions : part_list) {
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

					logger.info(">>分区sql=" + sql);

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

					if (list.size() == scanCount) {
						break;

					}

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

		} else {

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

	*/}


	public static void main(String[] args) {

		for(int i=122;i<=998;i++){
			System.out.println("cp /data/fileT/zhhr_test122.txt  /data/fileT/zhhr_test"+i+".txt;");
		}
	}

	private static void   createTable() throws ClassNotFoundException, SQLException {
		{
			Connection objConnection = null;

			String url = "jdbc:xcloud:@10.51.203.211:1805/DB_TUOMIN@10.51.203.210:1805/DB_TUOMIN?connectRetry=3&socketTimeOut=43200000&connectDirect=false";
			String driName =  "com.bonc.xcloud.jdbc.XCloudDriver";

			Class.forName(driName);//指定连接类型
			objConnection = DriverManager.getConnection(url,"DB_TUOMIN","bonc123");//获取连接
			logger.info("获取CirooData数据库连接成功！！");
			System.out.println("获取CirooData数据库连接成功！！");
			StringBuffer createSql = new StringBuffer("");
			createSql.append("CREATE TABLE  DB_TUOMIN.$tablename(");
			createSql.append("AA20ACID NUMBER(9,0) ,AA20DPID NUMBER(5,0 ) ,AA20CU VARCHAR(6) , AA20ACNO VARCHAR(72) , AA20ACNA VARCHAR(600) ,AA20SJNO VARCHAR(15) ,");
			createSql.append("AA20ACSTS VARCHAR(3) , AA20TGCO VARCHAR(30) ,AA20BLF VARCHAR(3) ,AA20BLDR VARCHAR(3) ,AA20ACBLI NUMBER(16 ,2) , AA20BLDRT VARCHAR(3) ,");
			createSql.append("AA20ACBLT NUMBER( 16 ,2),AA20BLDRY VARCHAR(3) ,AA20ACBLY NUMBER(16 ,2 ) ,AA20PGNO NUMBER(5 , 0) ,AA20NFPG NUMBER(2 , 0) ,");
			createSql.append("AA20CUSNO NUMBER(9 , 0), AA20TEL VARCHAR(60) ,AA20NA VARCHAR(30) ,AA20ACBLX NUMBER( 16 , 2) , AA20ACBLD NUMBER( 16 ,  2) ,");
			createSql.append("AA20AMRZ NUMBER(19 ,2), AA20AMRT NUMBER(19 , 2) , AA20AMRX NUMBER( 19 ,2 ) ,AA20ITRZ NUMBER( 7 ,5) ,AA20ITRA NUMBER(7 , 5 ) ,");
			createSql.append("AA20ITRF NUMBER( 7,5),AA20ITRX NUMBER( 7 , 5) ,AA20OCAM NUMBER( 12 , 2 ) , AA20INCLS VARCHAR(6) , AA20INMOD VARCHAR(3) ,");
			createSql.append("AA20DATEF NUMBER(8,0),AA20DATET NUMBER( 8 , 0) , AA20ACIDK NUMBER(9 , 0) , AA20MOCO VARCHAR(6) , AA20CASHS VARCHAR(3) ,");
			createSql.append("AA20CHECKS VARCHAR(3),AA20PIN VARCHAR(18) , AA20RMK VARCHAR(156) , AA20OWCC VARCHAR(6) , AA20ADDR VARCHAR(156) , AA20SBF2 VARCHAR(3) ,");
			createSql.append("AA20SBF3 VARCHAR(3),AA20PRF1 VARCHAR(3) , AA20SQA9 VARCHAR(27) , AA20MDATE NUMBER(8 , 0) , AA20MTLNO VARCHAR(36) ,AA20MTMSP VARCHAR(78) ,");
			createSql.append("AA20DPIDK NUMBER(5,0), AA20TYPE VARCHAR(3) , AA20FLAG VARCHAR(3) , AA20HNGF VARCHAR(3) ,AA20MNLF VARCHAR(3) , AA20FLD1 VARCHAR(60) ,");
			createSql.append("AA20FLD2 VARCHAR(150) , AA20FLD3 NUMBER( 16 ,2) , AA20FLD4 NUMBER(16,2), AA20FLD5 NUMBER(8,0),AA20FLD6 NUMBER(8,0)");
			createSql.append(")");
			//System.out.println("createSql==:"+createSql);
			DBUtils DBUtils = new DBUtils();
			for(int i=25;i<=1000;i++){
				try {
					DBUtils.executeSql(createSql.toString().replace("$tablename","zhhr_TEST"+i),objConnection);
				} catch (SQLException throwables) {
					throwables.printStackTrace();
				}

				System.out.println("zhhr_TEST"+i+"完成！");

			}

			System.out.println("createTable完成！");

		}
	}
}
