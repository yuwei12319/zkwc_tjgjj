package com.greenplum.utils;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

import org.apache.log4j.Logger;

import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.zhhr.entity.ScanTaskTables;
import com.zhhr.entity.SourceTargetDef;

public class GPUtils {

	public static Logger logger = Logger.getLogger(GPUtils.class);
	

	/**
	 * @param args
	 */
	public static List<ScanTaskTables> getMainTables(SourceTargetDef sourceDef,List<ScanTaskTables> scanTaskTables) {
		List<ScanTaskTables> result = new ArrayList<ScanTaskTables>();
		
		//创建源
		PostgreSQLDatabase source = new PostgreSQLDatabase(
				sourceDef.getIpAddress(), sourceDef.getPortNumber()+"", sourceDef.getDatabaseName(), 
				sourceDef.getDatabaseUser(), sourceDef.getDatabasePassword());
		Connection sourceConn = source.getConnection();
		
		for(ScanTaskTables st :scanTaskTables){
			boolean isParentTable = PartitionHelper.isPartitionParentTable(sourceConn,st.getTabowner(),st.getTablename());
			st.setAttribute1(st.getTablename());
			if(!isParentTable){
				String parentTable = PartitionHelper.getParentNameByChildName(sourceConn,st.getTabowner(),st.getTablename());
				if(null!=parentTable){
					logger.info("分区表的主表为   : "+parentTable);
					if(parentTable.contains(".")){
						//分区子表
						String[] complete_table = parentTable.split("\\.");
						st.setTablename(complete_table[1].toString());
						logger.info("分区表的主表:"+complete_table[1].toString()+"入库");
					}else{
						st.setTablename(parentTable);
					}
				}
		    }
			result.add(st);
		}
		return result;

	}
	
	/**
	 * 判断是否分区子表
	 * @param conn 链接
	 * @param owner 用户名
	 * @param tabName 表名
	 * @return 返回true,是分区子表;返回false,不是分区子表
	 */
	public static boolean isPartTable(Connection conn,String owner,String tabName){
		Statement statement = null;
	    ResultSet rstSrc = null;
		try {
			String partSql = "select pp.parrelid::regclass tablename from pg_partition pp, pg_partition_rule pr1 " +
			"where pp.paristemplate = false and pr1.paroid= pp.oid and " +
			"pr1.parchildrelid ='\""+owner+"\".\""+tabName+"\"'::regclass";
			statement = conn.createStatement();
			rstSrc = statement.executeQuery(partSql);
			if(null!=rstSrc && rstSrc.next()){
				return true;
			}else{
				return false;
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error(owner+"."+tabName+"判断是否分区表失败!"+e.getMessage());
			return false;
		}finally{
			try {
				if(null!=statement){
					statement.close();
					statement=null;
				}
				if(null!=rstSrc){
					rstSrc.close();
					rstSrc=null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}
	


    /**
     * 获取主机名称
     * 
     * @return
     * @throws UnknownHostException
     */
    public static String getHostName() throws UnknownHostException {
        return InetAddress.getLocalHost().getHostName();
    }

    /**
     * 获取系统首选IP
     * 
     * @return
     * @throws UnknownHostException
     */
    public static String getLocalIP() throws UnknownHostException {
        return InetAddress.getLocalHost().getHostAddress();
    }

    /**
     * 获取所有网卡IP，排除回文地址、虚拟地址
     * 
     * @return
     * @throws SocketException
     */
    public static String[] getLocalIPs() throws SocketException {
        List<String> list = new ArrayList<String>();
        Enumeration<NetworkInterface> enumeration = NetworkInterface.getNetworkInterfaces();
        while (enumeration.hasMoreElements()) {
            NetworkInterface intf = enumeration.nextElement();
            if (intf.isLoopback() || intf.isVirtual()) { //
                continue;
            }
            Enumeration<InetAddress> inets = intf.getInetAddresses();
            while (inets.hasMoreElements()) {
                InetAddress addr = inets.nextElement();
                if (addr.isLoopbackAddress() || !addr.isSiteLocalAddress() || addr.isAnyLocalAddress()) {
                    continue;
                }
                list.add(addr.getHostAddress());
            }
        }
        return list.toArray(new String[0]);
    }



}
