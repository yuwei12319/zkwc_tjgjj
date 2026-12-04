package com.file.importtodb;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.swing.JPopupMenu.Separator;

import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;

public  abstract class FileImportToDbThread{
	
	private Logger logger = Logger.getLogger(FileImportToDbThread.class);
	
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getPretreatSql(String targetOwner,String targetTable,List<String> cols){
		
		String pre_sql="insert into \"" + targetOwner + "\".\"" + targetTable +"\" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = cols.iterator(); it.hasNext();) {
			String column = (String) it.next();
			target_insert_coulumn.append("\""+column+ "\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	/**
	 * 更新表数据量
	 * @param tableId
	 * @param status
	 */
	public void superupdateTableTaskCount(String  tableId,long sourceCount){
		
		TableTaskManager.updateTableTaskCount(tableId,sourceCount);
		
	}
	/**
	 * 查询
	 * @param targetConn
	 * @param string
	 * @param tarTableName
	 * @param sourceDataBaseType 
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,String> getColsNewMap(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException{
		
		String sql = "select * from \""+tableOwner+"\".\""+tarTableName+"\" where 1=2";
		if(sourceDataBaseType.equalsIgnoreCase("MYSQL")){
			sql = "select * from `"+tableOwner+"`.`"+tarTableName+"`  where 1=2";
		}else if(sourceDataBaseType.equalsIgnoreCase("INFORMIX")||sourceDataBaseType.equalsIgnoreCase("POSTGRESQL")||sourceDataBaseType.equalsIgnoreCase("CIRRODATA")){
			sql = "select * from "+tableOwner+"."+tarTableName+"  where 1=2";
		}
		logger.info(sql);
		
		return	DBUtils.queryColMap(sql, targetConn);
	
	}
	
	
	/**
	 * 查询
	 * @param targetConn
	 * @param string
	 * @param tarTableName
	 * @param sourceDataBaseType 
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,String> getColsMap(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException{
		Map<String,String> map = new HashMap<String, String>();
		Helper helper=new Helper();
		String get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_COL_MAP");
		get_col_map=get_col_map.replace("$OWNER", tableOwner);
		get_col_map=get_col_map.replace("$TABLENAME", tarTableName);
		
		Statement st = targetConn.createStatement();
		ResultSet rs = st.executeQuery(get_col_map);
		
		while(rs.next()){
			map.put(rs.getString(1), rs.getString(2));
		}
		
		if(null!=st){
			st.close();
		}
		if(null!=rs){
			rs.close();
		}
		return map;
	}

	/**
	 * 获取列名
	 * @param tableFile 目标文件
	 * @param fileSeparator 分隔符
	 * @param fileHeader 是否有头文件
	 * @param strFileCharacter 文件字符集
	 * @return 
	 */
	public List<String> getColStr(File tableFile, String fileHeader, String fileSeparator, String strFileCharacter,String fileSuffix) {
		if(fileSeparator.contains(" | ")){
			fileSeparator =fileSeparator;
		}else if(fileSeparator.contains("|")){
			fileSeparator="|";
		}else{
			fileSeparator = fileSeparator;
		}

		//fileSeparator = new String(new char[] {0x01});
		InputStreamReader is =null;
		FileInputStream fi=null;
	    LineNumberReader bufReader =null;
		List<String> cols=new ArrayList<String>();
		try {
			String tempString = null;
			if("T".equalsIgnoreCase(fileHeader)){//T无头文件无列名
				fi = new FileInputStream(tableFile);
				is = new InputStreamReader(fi,strFileCharacter);
				bufReader = new LineNumberReader(is);
				while((tempString = bufReader.readLine()) != null){
				//	logger.info("fileSeparator=:"+fileSeparator.replace("\r","").replace("\n","")+"|tempString=:"+tempString);
					String[] fields = tempString.split("\\"+fileSeparator,-1);
					for (int i= 0;i<fields.length;i++) {

//						logger.info("NAME_"+i);

						cols.add("NAME_"+i);
					}
					break;
				}
			}else if("N".equalsIgnoreCase(fileHeader)){//N无头文件有列名
				fi = new FileInputStream(tableFile);
				is = new InputStreamReader(fi,strFileCharacter);
				bufReader = new LineNumberReader(is);
				while((tempString = bufReader.readLine()) != null){
					String[] fields = tempString.split("\\"+fileSeparator,-1);
					for (String column: fields) {
						cols.add(column);
					}
					break;
				}
			}else{//有头文件
				String headerFileName = tableFile.getAbsolutePath();
				if(headerFileName.lastIndexOf("-_-") != -1){
					headerFileName = headerFileName.substring(0, headerFileName.lastIndexOf("-_-"))+fileSuffix+".header";
				}else {
					headerFileName = headerFileName+".header";
				}
				File file =new File(headerFileName);
				fi = new FileInputStream(file);
				is = new InputStreamReader(fi,strFileCharacter);
				bufReader = new LineNumberReader(is);
				while((tempString = bufReader.readLine()) != null){
					String[] fields = tempString.split("\\"+fileSeparator+"",-1);
					for (String column: fields) {
						cols.add(column);
					}
					break;
				}
				
			}
		} catch (Exception e) {
			e.printStackTrace();
			cols = null;
		}finally{
			try {
				if(null!=is){
					is.close();
				}
				if(null!=fi){
					fi.close();
				}
				if(null != bufReader){
					bufReader.close();
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		
		return cols;
	}

	/**
	 * 对于无头文件无列名的情况,查询目标表的列
	 * @param targetConn
	 * @param targetTableOwner
	 * @param string
	 * @param tarTableName
	 * @return
	 * @throws SQLException 
	 */
	public List<String> getTargetColStr(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException {
		List<String> list = new ArrayList<String>();
		Helper helper=new Helper();
		String get_col_map ="";
		if(sourceDataBaseType.equalsIgnoreCase("ORACLE")){
			get_col_map="SELECT a.column_name,a.data_type FROM(SELECT COLUMN_ID,COLUMN_NAME,DATA_TYPE,DATA_LENGTH,NULLABLE FROM all_tab_columns WHERE OWNER   ='$OWNER' AND TABLE_NAME='$TABLENAME' ORDER BY COLUMN_ID ASC) a LEFT JOIN (SELECT column_name FROM all_cons_columns WHERE OWNER ='$OWNER' AND TABLE_NAME ='$TABLENAME'  AND constraint_name IN (SELECT constraint_name FROM all_constraints WHERE OWNER ='$OWNER' AND TABLE_NAME ='$TABLENAME' AND constraint_type ='P')) b ON a.COLUMN_NAME=b.column_name ";
		}else{
			
			get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_COL_MAP");
		}
		get_col_map=get_col_map.replace("$OWNER", tableOwner);
		get_col_map=get_col_map.replace("$TABLENAME", tarTableName);

		Statement st = targetConn.createStatement();
		ResultSet rs = st.executeQuery(get_col_map);
		
		while(rs.next()){
			list.add(rs.getString(1));
		}
		
		if(null!=st){
			st.close();
		}
		if(null!=rs){
			rs.close();
		}
		return list;
	}
	
	
	/**
	 * 写出一个.EOK文件,来说明该任务成功
	 * @param tableFile 
	 */
	public void writeSuccessFlag(File tableFile){
		File file = new File(tableFile+".EOK");
		if(!file.exists()){
			try {
				file.createNewFile();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
}
