package com.file.importtodb.teradata;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.StringUtils;
import com.core.utils.TypeChange;
import com.file.importtodb.FileImportToDbThread;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.vo.FileImportBean;
/**
 *
 * @author Tzl
 * 文件到库线程
 *
 */

public class FileImportToTeradataThread extends FileImportToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(FileImportToTeradataThread.class);
	
	private String fileSeparator;//分隔符
	private String fileHeader;//有无头文件
	private String strFileCharacter;//字符集
	private String tableName;//表名
	private SourceTargetDef targetDef;//目标实体
	private File tableFile;//文件
	private FileImportBean fileImportBean;
	private String fileSuffix;//文件后缀
	private Task task;
	private TableTask table;
	
	public FileImportToTeradataThread(String fileSeparator, String strFileCharacter,String tableName,
			SourceTargetDef targetDef, String fileHeader,FileImportBean fileImportBean,File tableFile,String fileSuffix) {
		if(fileSeparator.contains(" | ")){
			this.fileSeparator =fileSeparator;
		}else if(fileSeparator.contains("|")){
			this.fileSeparator="|";
		}else{
			this.fileSeparator = fileSeparator;
		}
		this.fileHeader = fileHeader;
		this.strFileCharacter = strFileCharacter;
		this.tableName = tableName;
		this.targetDef = targetDef;
		this.tableFile = tableFile;
		this.fileImportBean = fileImportBean;
		this.fileSuffix=fileSuffix;
	}

	public FileImportToTeradataThread(String fileSeparator, String strFileCharacter,String tableName,
			SourceTargetDef targetDef, String fileHeader,Task task,File tableFile,String fileSuffix,TableTask table) {
		if(fileSeparator.contains(" | ")){
			this.fileSeparator =fileSeparator;
		}else if(fileSeparator.contains("|")){
			this.fileSeparator="|";
		}else{
			this.fileSeparator = fileSeparator;
		}
		this.fileHeader = fileHeader;
		this.strFileCharacter = strFileCharacter;
		this.tableName = tableName;
		this.targetDef = targetDef;
		this.tableFile = tableFile;
		this.task = task;
		this.fileSuffix=fileSuffix;
		this.table = table;
	}

	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeTeradataConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	@Override
	public void run() {
		//1.获取连接,定义变量,提取本次执行的前提条件
		Connection targetConn = getDbConnection(targetDef.getSourceTargetId());
		PreparedStatement target_pst = null;
		InputStreamReader is =null;
		FileInputStream fi=null;
	    LineNumberReader bufReader =null;
	    String column="";
		String dataType="";
		String data="";
		Map<String,String> colsMap = null;
		table.setStartDate(null);
		//2.获取目标表的所有列名及类型
		try {
			colsMap = super.getColsNewMap(targetConn,this.task.getAttribute4(),"TERADATA",tableName);
		} catch (SQLException e) {
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage("获取目标列名错误! "+e.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error("获取目标列名错误! "+e.getMessage());
			e.printStackTrace();
			return;
		}
		
		
		//获取文件的所有列名
		List<String> cols=super.getColStr(tableFile,fileHeader,fileSeparator,strFileCharacter,fileSuffix);
		if("T".equalsIgnoreCase(fileHeader)){
			try {
				cols =getTargetColStr(targetConn,this.task.getAttribute4(),"TERADATA",tableName);
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		if(cols.size()!=colsMap.size()){
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage("表"+tableName+"的列数量和头文件的列数量不一致");
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error("表"+tableName+"的列数量和头文件的列数量不一致");
			return;
		}
		
		//获得插入语句
		String pretreatSql = null;
		//占位符
		StringBuilder placeholder =new StringBuilder();
		for(int i=0;i<colsMap.size();i++){
			placeholder.append("?,");
		}
		String placeholderStr = placeholder.toString().substring(0, placeholder.toString().lastIndexOf(","));
		pretreatSql =" insert into "+this.task.getAttribute4()+ "."+tableName+" values("+placeholderStr+")";
		try {
			target_pst= targetConn.prepareStatement(pretreatSql);
			targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage(tableName+"预处理sql出现错误"+e2.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error(tableName+"预处理sql出现错误"+e2.getMessage());
			return;
		}
		
		long submit_num = Long.parseLong(ParamUtil.getParamValue("TERADATA_DEFAULT_SUBMIT_NUM")); // 批量提交数
		long submit_batch = 1; // 提交批次
		
		long submit_batch_cout = 0; // 提交批次
		
		long commitCount = 0;//用于判断的数量
		long totalCount = 0;//记录总数量
		long targetCount = 0;
		try {
			fi = new FileInputStream(tableFile);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);
			String tempString = null;
			boolean flag = true;
			while((tempString = bufReader.readLine()) != null){
				submit_batch_cout++;
				if(flag){
					if("N".equalsIgnoreCase(fileHeader)){//N无头文件有列名
						flag =false;
						continue;
					}
				}
				++totalCount;
				++commitCount;
				String[] fields = tempString.split("\\"+fileSeparator+"",-1);
				
				
				if(fields.length!=colsMap.size()){
					logger.error(tableName+"文件内容长度:"+fields.length+"数据库列长:"+colsMap.size()+"文件内容为:"+tempString);
					continue;
				}
				
				int colSetNum = 0;
				for (int i = 0; i <fields.length ; i++) {//遍历每列
					column=cols.get(i);//当前列名
					colSetNum++;
					dataType = colsMap.get(column);
					if(null == dataType){
						table.setEndDate(new Date());
						table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
						table.setRetmessage(tableName+"文件列信息与数据库列信息不匹配!");
						TableTaskManager.updateTableTaskByTableTask(table);
						logger.error(tableName+"文件列信息与数据库列信息不匹配!");
						return;
					}
					if(fields.length != colsMap.size()){
						table.setEndDate(new Date());
						table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
						table.setRetmessage(tableName+"文件列信息与数据库列信息不匹配!");
						TableTaskManager.updateTableTaskByTableTask(table);
						logger.error(tableName+"文件内容与数据库列信息不匹配!");
						return;
					}
					data=fields[i];
					
					 if(null!=data && !"".equals(data)){
						 data =StringUtils.subFristAndEndChar(data, "\"");
						  if("tinytext".equalsIgnoreCase(dataType)
							  ||"char".equalsIgnoreCase(dataType)
							  ||"varchar".equalsIgnoreCase(dataType)
							  ||"text".equalsIgnoreCase(dataType)
							  ||"longtext".equalsIgnoreCase(dataType)){
							  String strValue = TypeChange.tranStr(data);
							  target_pst.setString(colSetNum, strValue);
						  }else if("int".equalsIgnoreCase(dataType)
							  ||"smallint".equalsIgnoreCase(dataType)
							  ||"tinyint".equalsIgnoreCase(dataType) 
							  ||"mediumint".equalsIgnoreCase(dataType) 
							  ||"bit".equalsIgnoreCase(dataType) 
							  ||"integer".equalsIgnoreCase(dataType)){
							   Integer lValue = TypeChange.stringToInt(data);
							   target_pst.setInt(colSetNum,lValue);
						  }else if("bigint".equalsIgnoreCase(dataType)
								  ||"INTEGER UNSIGNED".equalsIgnoreCase(dataType)
								  ||"BIGINT UNSIGNED".equalsIgnoreCase(dataType)
								  ||"INT UNSIGNED".equalsIgnoreCase(dataType)){
							   Long lValue = Long.valueOf(data);
 							   target_pst.setLong(colSetNum, lValue);
						  }else if("float".equalsIgnoreCase(dataType)){
							   Float strValue = TypeChange.stringToFloat(data);
							   target_pst.setDouble(colSetNum, strValue);
						  }else if("double".equalsIgnoreCase(dataType)){
							   Double strValue = TypeChange.stringToDouble(data);
							   target_pst.setDouble(colSetNum, strValue);
						  }else if("decimal".equalsIgnoreCase(dataType)
							   ||"numeric".equalsIgnoreCase(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("time".equalsIgnoreCase(dataType)){
							  SimpleDateFormat sdf = new SimpleDateFormat("hh:mm:ss"); 
							  Time btime=new Time(sdf.parse(data).getTime());   
							  target_pst.setTime(colSetNum, btime);
						  }else if("date".equalsIgnoreCase(dataType)){
							  if(data!= null && !"".equals(data) && data.contains(" ")){
								  data = data.split(" ")[0];
							  }
							  java.sql.Date sqlDate =TypeChange.stringToDate(data);
						  	  target_pst.setDate(colSetNum,sqlDate);
						  }else if("datetime".equalsIgnoreCase(dataType)
								  ||"timestamp".equalsIgnoreCase(dataType)){
							  Timestamp tdata = TypeChange.stringToTimestamp(data);
							  target_pst.setTimestamp(colSetNum, tdata);
						  }else if("year".equalsIgnoreCase(data)){
							  int year = TypeChange.stringToInt(data);
							  target_pst.setInt(colSetNum, year);
						  }else if("binary".equals(dataType)
								  ||"varbinary".equalsIgnoreCase(dataType)
								  ||"tinyblob".equalsIgnoreCase(dataType)
								  ||"blob".equalsIgnoreCase(dataType)
								  ||"mediumblob".equalsIgnoreCase(dataType)
								  ||"longblob".equalsIgnoreCase(dataType)
								  ){
							  ByteArrayInputStream bais1= new ByteArrayInputStream(TypeChange.tranStr(data).getBytes(this.targetDef.getFileCharset()));
						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes(this.targetDef.getFileCharset()).length);
						  }else if("json".equalsIgnoreCase(dataType)){
							  String strValue = TypeChange.tranStr(data);
							  target_pst.setString(colSetNum, strValue);
						  }else{
							  // enum set linestring point polygon geometry multipoint	 multilinestring multipolygon geometrycollection
							 logger.info("此字段类型["+dataType+"]暂不支持");
							 continue;
						  }
					  }else{
						  if("BIGDECIMAL".equalsIgnoreCase(dataType) || "DECIMAL".equalsIgnoreCase(dataType)||"NUMBER".equalsIgnoreCase(dataType)){
						  	  target_pst.setNull(colSetNum, Types.DECIMAL);
						  }else if("INTEGER".equalsIgnoreCase(dataType)||"INT".equalsIgnoreCase(dataType)||"LONG".equalsIgnoreCase(dataType)||"BIGINT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.INTEGER);
						  }else if("NUMERIC".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.NUMERIC);
						  }else if("VARCHAR2".equalsIgnoreCase(dataType)||
								  "NVARCHAR2".equalsIgnoreCase(dataType)||
								  "VARGRAPHIC".equalsIgnoreCase(dataType) || "VARCHAR".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.VARCHAR);
						  }else if("GRAPHIC".equalsIgnoreCase(dataType)||"CHARACTER".equalsIgnoreCase(dataType)||"CHAR".equalsIgnoreCase(dataType)||"NCHAR".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.CHAR);
						  }else if("BLOB".equalsIgnoreCase(dataType) || "tinyblob".equalsIgnoreCase(dataType)
								   || "mediumblob".equalsIgnoreCase(dataType)||"longblob".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.BLOB);
						  }else if("BIGINT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.BIGINT);
						  }else if("FLOAT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.FLOAT);
						  }else if("DOUBLE".equalsIgnoreCase(dataType)){
						  	  target_pst.setNull(colSetNum, Types.DOUBLE);
						  }else if("LONG VARCHAR FOR BIT DATA".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.LONGVARBINARY);
						  }else if("LONG VARCHAR".equalsIgnoreCase(dataType)|| "LONG VARGRAPHIC".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.LONGNVARCHAR);
						  }else if("CLOB".equalsIgnoreCase(dataType)|| "DBCLOB".equalsIgnoreCase(dataType) || "NCLOB".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.CLOB);
						  }else if("DATE".equalsIgnoreCase(dataType)||"datetime".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.DATE);
						  }else if("JAVA_OBJECT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.JAVA_OBJECT);
						  }else if("OTHER".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.OTHER);
						  }else if("REAL".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.REAL);
						  }else if("SMALLINT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.SMALLINT);
						  }else if("TIME".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.TIME);
						  }else if("TIMESTAMP".equalsIgnoreCase(dataType)
								  ||"datatime".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.TIMESTAMP);
						  }else if("SMALLINT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.SMALLINT);
						  }else if("INTEGER UNSIGNED".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.INTEGER);
						  }else{
							  target_pst.setNull(colSetNum,Types.VARCHAR);
						  }}
				  }
				
					try{
						target_pst.addBatch();	
					}catch(SQLException e){
						throw new RuntimeException("添加数据异常:"+e.getMessage());
					}
						
					try {
						
						if (commitCount == (submit_num * submit_batch)) {
							logger.info("submit_batch:"+submit_batch);
							submit_batch++;
							
							target_pst.executeBatch();
							submit_batch_cout = 0;
						//	targetConn.commit();
							logger.info(tableName+"提交"+submit_num+"成功!");
						}
						
					} catch (SQLException e) {
						totalCount=totalCount-submit_num;
						e.printStackTrace();
						table.setEndDate(new Date());
						table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
						table.setRetmessage(tableName+"提交异常:"+e.getMessage());
						TableTaskManager.updateTableTaskByTableTask(table);
						logger.error(tableName+"提交异常:"+e.getMessage());
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							e1.printStackTrace();
						}
						return;
					}
				}
			
				//将剩余数量提交
			 	try {
			 		logger.info("submit_batch_cout==:"+submit_batch_cout);
			 		if(submit_batch_cout>=1){
			 			target_pst.executeBatch();
			 		}
			 		
					targetConn.commit();
					logger.info(tableName+"提交"+(commitCount%submit_num)+"成功!");
				} catch (SQLException e) {
					totalCount = totalCount-(commitCount%submit_num);
					e.printStackTrace();
					table.setEndDate(new Date());
					table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
					table.setRetmessage(tableName+"提交异常:"+e.getMessage());
					TableTaskManager.updateTableTaskByTableTask(table);
					logger.error(tableName+"异常:"+e.getMessage());
					try {
						targetConn.rollback();
					} catch (SQLException e1) {
						e1.printStackTrace();
					}
					return;
				}
				
				super.writeSuccessFlag(tableFile);
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
				TableTaskManager.updateTableTaskByTableTask(table);
		}catch (SQLException e) {
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage(tableName+"线程异常:"+e.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			e.getNextException().printStackTrace();
			return;
		}catch (Exception e) {
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage(tableName+"线程异常:"+e.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error(tableName+"线程异常:"+e.getMessage());
			e.printStackTrace();
			return;
		}finally{
			TableTaskManager.updateTableTargetCount(table.getTableId(),totalCount);
			try {
				if(null != targetConn && !targetConn.isClosed()){
					targetConn.setAutoCommit(true);
					targetConn.close();
				}
				if(null != target_pst){
					target_pst.close();
				}
				if(null!=is){
					is.close();
				}
				if(null!=fi){
					fi.close();
				}
				if(null != bufReader){
					bufReader.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
}
