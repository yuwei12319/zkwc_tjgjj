package com.hive_xh.utils;

import java.io.UnsupportedEncodingException;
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

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;

public class HiveXhDBUtil extends DBUtils {

	private static Logger logger = Logger.getLogger(HiveXhDBUtil.class);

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

		boolean isPartition = HiveXhHelper.isPartition(objConnection, tableOwner,
				tableName);

		if (isPartition) {

			List<String> part_list = HiveXhHelper.getShowPartitions(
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

	}
}
