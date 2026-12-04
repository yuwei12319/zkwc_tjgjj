package com.zhhr.service.imp;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.oracle.mask.OracleToOracleTask;
import com.zhhr.dao.DataManagerMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.service.DataManagerService;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.DataManager;
import com.zhhr.vo.DataUserManager;
import com.zhhr.vo.TableStructure;
import com.zhhr.vo.TableUserManager;
@Service("dataManagerService")
public class DataManagerServiceImpl implements DataManagerService {
	Logger logger = Logger.getLogger(DataManagerServiceImpl.class);
	@Resource
	private DataManagerMapper dataManagerMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetMapper;
	public List<SourceTargetDef> getDabaseSourceTarget(String userId) {
		// TODO Auto-generated method stub
		return dataManagerMapper.getDabaseSourceTarget(userId);
	}
	/**
	 * 数据查看 
	 */
	@SuppressWarnings("finally")
	public List<DataManager>getDataManager(List<SourceTargetDef> stdList,String conditions){
			List<DataManager> dataManagerList = new ArrayList<DataManager>(); 
			ConnectionBroker cb = new ConnectionBroker();
			Connection conn=null;
			Statement stmt =null;
			ResultSet rs = null;
		try{
			
			for(SourceTargetDef std:stdList){
				DataManager dataManager = new DataManager();
				dataManager.setSourceTargetId(std.getSourceTargetId());
				dataManager.setName(std.getName());
				dataManager.setDataSourceIp(std.getIpAddress());
				dataManager.setDataType(std.getDataBase());
				
				try{
					conn = (Connection) cb.makeConnection(std,"");
					stmt = conn.createStatement();
					//获取用户数
					dataManager.setConnStatus("正常");
					String userCountSql = null;
					String dataCharsetSql = null;
				//if(std.getDataBase()){
					
				//}
					userCountSql = dataManagerMapper.getDataBaseActivity("GET_USER_COUNT",std.getDataBase());
					dataCharsetSql = dataManagerMapper.getDataBaseActivity("GET_DATA_CHARSET",std.getDataBase());
					if(userCountSql!=null&&!"".equals(userCountSql)){
						rs = stmt.executeQuery(userCountSql);
						while(rs.next()){
							dataManager.setUserCount(rs.getString(1));//用户数
						}
					}
					if(dataCharsetSql!=null&&!"".equals(dataCharsetSql)){
						rs = stmt.executeQuery(dataCharsetSql);
						while(rs.next()){
							dataManager.setCharSet(rs.getString(1));//字符集
						}					
			
					}	
				}catch(Exception e){
					dataManager.setConnStatus("异常");
					e.printStackTrace();
				}
				boolean flag=false;
				//过滤查询条件
				if(dataManager.getDataSourceIp()!=null && !conditions.equals("")
						&&(dataManager.getDataSourceIp().contains(conditions.trim()))){
					flag = true;
				}
				if(dataManager.getName()!=null && !conditions.equals("")
						&&(dataManager.getName().contains(conditions.trim()))){
					flag = true;
				}
				if(dataManager.getDataType()!=null && !conditions.equals("")
						&&(dataManager.getDataType().contains(conditions.trim()))){
					flag = true;
				}	
				if(dataManager.getCharSet()!=null && !conditions.equals("")
						&&(dataManager.getCharSet().contains(conditions.trim()))){
					flag = true;
				}	
				if(!conditions.equals("")&&!flag)
					{continue;}
				cb.dropConnection(conn);
				dataManagerList.add(dataManager);
			}
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			cb.dropConnection(conn);
			return dataManagerList;
		}
	}
	/**
	 * 数据用户
	 */
	public List<DataUserManager> getDataUser(String sourceTargetId) {
			List<DataUserManager>dataUserManagerList = new ArrayList();
			Connection conn=null;
			Statement stmt =null;
			ResultSet rs = null;			
			ConnectionBroker connectBroker = new ConnectionBroker();			
		try{
			
			SourceTargetDef sourceTargetDef = sourceTargetMapper.selectByPrimaryKey(sourceTargetId);
			conn = connectBroker.makeConnection(sourceTargetId, "");
			stmt = conn.createStatement();
			String tableSpaceSql = dataManagerMapper.getDataBaseActivity("GET_DATA_USER", sourceTargetDef.getDataBase());//获取表空间
			String tableSpaceSizeSql = dataManagerMapper.getDataBaseActivity("GET_TABLESPACE_SIZE",sourceTargetDef.getDataBase());//获取表空间大小
			
			if(sourceTargetDef.getDataBase().equals("DB2")){
				String db2TableSpaceSql = dataManagerMapper.getDataBaseActivity("GET_DATA_USER", sourceTargetDef.getDataBase());
				rs = stmt.executeQuery(db2TableSpaceSql);
				while(rs.next()){
					DataUserManager dataUserManager = new DataUserManager();
					dataUserManager.setSourceTargetId(sourceTargetDef.getSourceTargetId());
					dataUserManager.setDataUserName(rs.getString(1));
					dataUserManagerList.add(dataUserManager);
				}				
			}
			
			if(!sourceTargetDef.getDataBase().equals("DB2")&&null!=tableSpaceSql&&!"".equals(tableSpaceSql)){
				rs = stmt.executeQuery(tableSpaceSql);
				while(rs.next()){
					DataUserManager dataUserManager = new DataUserManager();
					//用户名状态默认表空间临时表空间
					dataUserManager.setSourceTargetId(sourceTargetDef.getSourceTargetId());
					dataUserManager.setDataUserName(rs.getString(1));
					dataUserManager.setDataUserState(rs.getString(2));
					dataUserManager.setUserTableSpace(rs.getString(3));
					dataUserManager.setUserTempTableSpace(rs.getString(4));
					dataUserManagerList.add(dataUserManager);
				}
			}
			if(!sourceTargetDef.getDataBase().equals("DB2")&&null!=tableSpaceSizeSql&&!"".equals(tableSpaceSizeSql)){
				rs = stmt.executeQuery(tableSpaceSizeSql);
				while(rs.next()){
				for(DataUserManager dataUserManager:dataUserManagerList){
						if(rs.getString(1).equals(dataUserManager.getDataUserName())){
							dataUserManager.setTableSpaceSize(rs.getString(3));
						}
					}
				}
			}
			
		
						
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			connectBroker.dropConnection(conn);			
		}
		return dataUserManagerList;
	}
	/**
	 * 获取数据表格
	 */
	public List<TableUserManager> getDataTable(String sourceTargetId,String userName) {
		
			List<TableUserManager> tableUserList = new ArrayList<TableUserManager>();
			Connection conn=null;
			Statement stmt =null;
			ResultSet rs = null;
			ConnectionBroker connectionBroker = new ConnectionBroker();			
		try{
			SourceTargetDef std = sourceTargetMapper.selectByPrimaryKey(sourceTargetId);
			if(std.getDataBase().equals("ORACLE")){
				String getTableByUserSql = dataManagerMapper.getDataBaseActivity("GET_TABLE_BY_USER", "ORACLE");
				getTableByUserSql = getTableByUserSql.replace("$OWNER", userName);
				conn = connectionBroker.makeConnection(std, "");
				stmt = conn.createStatement();
				rs = stmt.executeQuery(getTableByUserSql);
				while(rs.next()){
					TableUserManager tableUserManager = new TableUserManager();
					tableUserManager.setSourceTargetId(std.getSourceTargetId());
					tableUserManager.setTableUser(userName);
					tableUserManager.setTableName(rs.getString(1));
					tableUserList.add(tableUserManager);
				}
			}
			if(std.getDataBase().equals("DB2")){
				String getTableByUserSql = dataManagerMapper.getDataBaseActivity("GET_TABLE_BY_USER", "DB2");
				getTableByUserSql = getTableByUserSql.replace("$TABSCHEMA", userName);
				conn = connectionBroker.makeConnection(std, "");
				stmt = conn.createStatement();
				rs = stmt.executeQuery(getTableByUserSql);
				while(rs.next()){
					TableUserManager tableUserManager = new TableUserManager();
					tableUserManager.setSourceTargetId(std.getSourceTargetId());
					tableUserManager.setTableUser(userName);
					tableUserManager.setTableName(rs.getString(1));
					tableUserList.add(tableUserManager);
				}
			}
			if(std.getDataBase().equals("GREENPLUM")){
				String getTableByUserSql = dataManagerMapper.getDataBaseActivity("GET_TABLES_ANALYZED", "GREENPLUM");
				getTableByUserSql = getTableByUserSql.replace("$OWNER", userName);
				conn = connectionBroker.makeConnection(std, "");
				stmt = conn.createStatement();
				rs = stmt.executeQuery(getTableByUserSql);
				while(rs.next()){
					TableUserManager tableUserManager = new TableUserManager();
					tableUserManager.setSourceTargetId(std.getSourceTargetId());
					tableUserManager.setTableUser(userName);
					tableUserManager.setTableName(rs.getString(2));
					tableUserList.add(tableUserManager);
				}
			}			
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			connectionBroker.dropConnection(conn);			
		}
		return tableUserList;
	}
	/**
	 * 表结构
	 */
	public List<TableStructure> getTableStructure(String sourceTargetId,
			String tableName, String tableUser) {
		
			List<TableStructure> tableUserList = new ArrayList<TableStructure>();
			Connection conn=null;
			Statement stmt =null;
			ResultSet rs = null;
			ConnectionBroker connectionBroker = new ConnectionBroker();			
		try{
			SourceTargetDef std = sourceTargetMapper.selectByPrimaryKey(sourceTargetId);
			if(std.getDataBase().equals("ORACLE")){
				String getTableStructureSql = dataManagerMapper.getDataBaseActivity("GET_TABLE_STRUCTURE", "ORACLE");
				getTableStructureSql = getTableStructureSql.replace("$OWNER", tableUser);
				getTableStructureSql = getTableStructureSql.replace("$TABLE_NAME", tableName);
				conn = connectionBroker.makeConnection(std, "");
				stmt = conn.createStatement();
				rs = stmt.executeQuery(getTableStructureSql);
				while(rs.next()){
					TableStructure tableStructure = new TableStructure();
					tableStructure.setColumnName(rs.getString(1));
					tableStructure.setColumnType(rs.getString(2));
					tableUserList.add(tableStructure);
				}
			}
			if(std.getDataBase().equals("DB2")){
				String getTableStructureSql = dataManagerMapper.getDataBaseActivity("GET_TABLE_STRUCTURE", "DB2");
				getTableStructureSql = getTableStructureSql.replace("$OWNER", tableUser);
				getTableStructureSql = getTableStructureSql.replace("$TABLE_NAME", tableName);
				conn = connectionBroker.makeConnection(std, "");
				stmt = conn.createStatement();
				rs = stmt.executeQuery(getTableStructureSql);
				while(rs.next()){
					TableStructure tableStructure = new TableStructure();
					tableStructure.setColumnName(rs.getString(1));
					tableStructure.setColumnType(rs.getString(2));
					tableUserList.add(tableStructure);
				}
			}			
			if(std.getDataBase().equals("GREENPLUM")){
				String getTableStructureSql = dataManagerMapper.getDataBaseActivity("GET_TABLE_COLUMNS_MSG", "GREENPLUM");
				getTableStructureSql = getTableStructureSql.replace("$OWNER", tableUser);
				getTableStructureSql = getTableStructureSql.replace("$TABLENAME", tableName);
				conn = connectionBroker.makeConnection(std, "");
				stmt = conn.createStatement();
				rs = stmt.executeQuery(getTableStructureSql);
				while(rs.next()){
					TableStructure tableStructure = new TableStructure();
					tableStructure.setColumnName(rs.getString(2));
					tableStructure.setColumnType(rs.getString(3));
					tableUserList.add(tableStructure);
				}
			}
			
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			connectionBroker.dropConnection(conn);
		}
		return tableUserList;
	};
	/**
	 * 表样本
	 */
	public List<LinkedHashMap<String, String>> getTableSample(String sourceTargetId,String tableName,String tableUser){
			List<LinkedHashMap<String, String>>  tableSampleList = null;
			Connection conn=null;
			Statement stmt =null;
			ResultSet rs = null;
			ConnectionBroker connectionBroker = new ConnectionBroker();		
		try{
				SourceTargetDef std = sourceTargetMapper.selectByPrimaryKey(sourceTargetId);
				if(std.getDataBase().equals("ORACLE")){
					LinkedHashMap columnMap =new LinkedHashMap();
					conn = connectionBroker.makeConnection(std, "");
					String querySql = "SELECT * FROM " +tableUser +"."+tableName +" where 1=1 and rownum<=100";
					String columnStr= DBUtils.queryCols(querySql, conn);
					columnMap.put("COLUMN", columnStr);
					tableSampleList = DBUtils.queryListMap(querySql, conn);
				}
				if(std.getDataBase().equals("DB2")){
					LinkedHashMap columnMap =new LinkedHashMap();
					conn = connectionBroker.makeConnection(std, "");
					String querySql = "SELECT * FROM " +tableUser +"."+tableName +" where 1=1";
					String columnStr= DBUtils.queryCols(querySql, conn);
					columnMap.put("COLUMN", columnStr);
					String queryDataSql = "SELECT * FROM " +tableUser +"."+tableName +" fetch first 100 rows only ";
					
					
					if(null!=std.getFileCharset() && std.getFileCharset().equalsIgnoreCase("ISO8859-1")){
					
						String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
						
						
						tableSampleList = DBUtils.queryListMapByCharacter(queryDataSql, conn,DB_CHARACTER);
					}else{
						tableSampleList = DBUtils.queryListMap(queryDataSql, conn);	
					}
					
				}
				if(std.getDataBase().equals("GREENPLUM")){
					LinkedHashMap columnMap =new LinkedHashMap();
					conn = connectionBroker.makeConnection(std, "");
					String querySql = "SELECT * FROM " +tableUser +"."+tableName +" where 1=1";
					String columnStr= DBUtils.queryCols(querySql, conn);
					columnMap.put("COLUMN", columnStr);
					String queryDataSql = "SELECT * FROM " +tableUser +"."+tableName +" LIMIT 100";
					tableSampleList = DBUtils.queryListMap(queryDataSql, conn);
				}				
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			connectionBroker.dropConnection(conn);
		}
		return tableSampleList;
	};
}
