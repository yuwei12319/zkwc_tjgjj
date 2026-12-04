package com.hive.scan;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.xli.dm.model.Parameter;

import com.core.scan.YunnanMobileUtil;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.hive.bean.TableVo;
import com.zhhr.dao.HdFstableInfoMapper;
import com.zhhr.entity.HdFstableInfo;
import com.zhhr.entity.ScanTable;
import com.zhhr.entity.ScanTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class HiveScanUtil {
	
	private static Logger logger = Logger.getLogger(HiveScanUtil.class);
	
	
	public TableVo getHiveTabs(String owner, Connection sourceConn, 
			 ScanTask scanTask) throws SQLException{
		
		TableVo tableVo= new TableVo();
		
		 List<String> tables = new ArrayList<String>();
		 Map<String,String> parentTableMap = new HashMap();//子表/父表
		 
		 String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
		 
		 String querySql = null;
		 
		 if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
			 
			 YunnanMobileUtil YunnanMobileUtil = new YunnanMobileUtil();
				
				String EXAMINECOUNT =  ParamUtil.getParamValue("EXAMINECOUNT");
				Parameter parameter = new Parameter();
				if(null!=EXAMINECOUNT && !EXAMINECOUNT.equals("")){
					parameter.setExamineCount(EXAMINECOUNT.trim().equalsIgnoreCase("Y")?true:false);
				}else{
					parameter.setExamineCount(true);
				}
				//获取父子表
				List<ScanTable> scanTableList = YunnanMobileUtil.getScanTables(parameter,scanTask.getScanTaskName(),"HIVE", sourceConn, scanTask.getScanTaskId(), owner);
				HdFstableInfoMapper hdFstableInfoMapper = (HdFstableInfoMapper)SpringUtil.getBean("hdFstableInfoMapper");
				hdFstableInfoMapper.deleteHdFstableInfo(scanTask.getScanTaskId(), owner);//根据用户清除掉父子对应关系
				
				for(ScanTable scanTable:scanTableList){
					logger.info(scanTask.getScanTaskName()+"__["+owner+"]>scanTable.getMainTableName()==:"+scanTable.getMainTableName()+"||"+
																		">scanTable.getSubTableName()==:"+scanTable.getSubTableName()+"||"+">scanTable.getTableType()==:"+scanTable.getTableType());
						HdFstableInfo hdFstableInfo = new HdFstableInfo();
						hdFstableInfo.setId(UUIDUtil.getUUID());
						hdFstableInfo.setTableowner(owner);
						hdFstableInfo.setTaskid(scanTask.getScanTaskId());
						hdFstableInfo.setFtable(scanTable.getMainTableName());
						if(ContantsUtils.YUNNAN_MOBILE_TABLETYPE_COMMON.equals(scanTable.getTableType())){
							hdFstableInfo.setStable(scanTable.getMainTableName());
							parentTableMap.put(scanTable.getMainTableName(), scanTable.getMainTableName());
						}else{
							hdFstableInfo.setStable(scanTable.getSubTableName());
							parentTableMap.put(scanTable.getSubTableName(), scanTable.getMainTableName());
						}
						hdFstableInfoMapper.insertSelective(hdFstableInfo);//记录父子表关系
						tables.add(
								ContantsUtils.YUNNAN_MOBILE_TABLETYPE_COMMON.equals(scanTable.getTableType())?scanTable.getMainTableName():scanTable.getSubTableName()
										);
						
				}
				
				 tableVo.setTableNames(tables);
				 tableVo.setParentTableMap(parentTableMap);
		 }else{
			 
			 
			 querySql = "use "+owner;
			 
			 DBUtils.executeSql(querySql, sourceConn);
			
			  //查询用户下的所有表
			  querySql = "show tables";
			  
			  tables = DBUtils.queryListString(querySql, sourceConn);
			  tableVo.setTableNames(tables);
		 }
		 
		 return tableVo;
	}
	
	
	 /**
	 * @param owner 库名
	 * @param sourceConn 链接
	 * @param businessType 2为列名完全匹配,3位列名模糊匹配
	 * @param likeStr 匹配的str
	 * @return
	 * @throws SQLException 
	 */
	public List<LinkedHashMap<String,String>> matchColumnHive(TableVo tableVo,String owner, 
			Integer businessType, String likeStr,ScanTask scanTask,String sourceTargetId,Connection newSourceConn) throws SQLException{
		
		 String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
		 
		 List<String> tables = tableVo.getTableNames();
		 Map<String,String> parentTableMap = tableVo.getParentTableMap();//子表/父表
		
		    Statement statement = null;
		    ResultSet rstSrc = null;
		    List<LinkedHashMap<String,String>> list = new ArrayList<LinkedHashMap<String,String>>();
		    LinkedHashMap<String,String> map =null;
		    ConnectionBroker conBro = new ConnectionBroker();
		   
		   String querySql = null;
		    
		    try
		    {
		    
			  for (String table_name : tables) {
				  logger.info(scanTask.getScanTaskName()+"_"+owner+"."+table_name+"_扫描匹配开始!");
				  try{

					  //查询表的列名
					  querySql = "desc "+owner+"."+table_name;
					  statement = newSourceConn.createStatement();
					  rstSrc = statement.executeQuery(querySql);
					 
					  String colname = null;
					  String dataType = null;
					  while ((rstSrc != null) && (rstSrc.next())) {
						  map = new LinkedHashMap<String,String>();
						  colname = rstSrc.getString("col_name");
						  if(null == colname || "".equalsIgnoreCase(colname) || colname.startsWith("#")){
							  continue;
						  }
						  dataType = rstSrc.getString("data_type");
						  if(2==businessType){//完全匹配
							  if(likeStr.equalsIgnoreCase(colname)){
								  map.put("OWNER", owner);
								  
								  if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){
									  map.put("TABLE_NAME", parentTableMap.get(table_name));
								  }else{
									 map.put("TABLE_NAME", table_name);
								  }
								  
								  map.put("COLUMN_NAME", colname);
								  map.put("DATA_TYPE", dataType);
								  list.add(map);
							  }
						  }else{//模糊匹配
							  if(colname.toUpperCase().contains(likeStr.toUpperCase())){
								  map.put("OWNER", owner);
								  if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){
									  map.put("TABLE_NAME", parentTableMap.get(table_name));
								  }else{
									  map.put("TABLE_NAME", table_name);
								  }
								  
								  map.put("COLUMN_NAME", colname);
								  map.put("DATA_TYPE", dataType);
								  list.add(map);
							  }
						  }
					  }
				  
				  }catch(SQLException e){
					  logger.error("异常信息："+e.getMessage()+"执行sql=："+querySql);
					  continue;
				  }finally{
					  if (rstSrc != null) {
				        	rstSrc.close();
				        }
				        rstSrc = null;
				        if (statement != null) {
				          statement.close();
				        }
				        statement = null;
				  }
				  
				  logger.info(scanTask.getScanTaskName()+"_"+owner+"."+table_name+"_扫描匹配结束!");  
			  }
			  return list;
		    }catch (Exception e) {
		    	logger.error("异常信息："+e.getMessage()+"执行sql=："+querySql);
		    	//throw new Exception(e);
		    	return null;
		    }
		    
	    }

}
