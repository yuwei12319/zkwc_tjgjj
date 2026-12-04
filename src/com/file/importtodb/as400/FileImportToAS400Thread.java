package com.file.importtodb.as400;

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
import com.core.utils.StringUtils;
import com.core.utils.TypeChange;
import com.db2.utils.Db2Broker;
import com.file.importtodb.FileImportToDbThread;
import com.file.importtodb.utils.FileImportUtils;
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

public class FileImportToAS400Thread extends FileImportToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(FileImportToAS400Thread.class);
	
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
	
	public FileImportToAS400Thread(String fileSeparator, String strFileCharacter,String tableName,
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
	
	public FileImportToAS400Thread(String fileSeparator, String strFileCharacter,String tableName,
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
		Db2Broker ob = new Db2Broker();
		Connection conn = ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	
	@Override
	public void run() {
		//System.out.println(":"+fileSeparator+":");
		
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
			colsMap = super.getColsNewMap(targetConn,this.task.getAttribute4(),"DB2",tableName);
		} catch (SQLException e) {
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage("获取目标列名错误! "+e.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error("获取目标列名错误! "+e.getMessage());
			e.printStackTrace();
			return;
		}
		
		if(null==colsMap || colsMap.size()==0){
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage("目标表"+tableName+"不存在");
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error(tableName+"目标表不存在!");
			return;
		}
		
		//获取文件的所有列名
		List<String> cols=super.getColStr(tableFile,fileHeader,fileSeparator,strFileCharacter,fileSuffix);
		
		if(cols.size()!=colsMap.size()){
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage("表"+tableName+"的列数量和头文件的列数量不一致");
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error("表"+tableName+"的列数量和头文件的列数量不一致文件=："+cols.size()+"|表=："+colsMap.size());
			return;
		}
		//针对无头文件无列名处理
		List<String> no_header_column_cols = null;
		String pretreatSql = null;
		List<String> cols_1 = null;//去除自增列的列
		if("T".equalsIgnoreCase(fileHeader)){//T无头文件无列名
			try {
				no_header_column_cols=super.getTargetColStr(targetConn,this.task.getAttribute4(),"AS400",tableName);
			} catch (SQLException e) {
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				table.setRetmessage("获取目标表"+tableName+"列名错误");
				TableTaskManager.updateTableTaskByTableTask(table);
				logger.error(tableName+"获取目标表列名错误!"+e.getMessage());
				return;
			}
			try {
				cols_1 = FileImportUtils.removeIncrementColumnsList("AS400", targetConn, no_header_column_cols, tableName,this.task.getAttribute4());
			} catch (SQLException e) {
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				table.setRetmessage("表"+tableName+"移除自增列失败");
				TableTaskManager.updateTableTaskByTableTask(table);
				logger.error(tableName+"移除自增列失败!");
				return;
			}
			pretreatSql = super.getPretreatSql(this.task.getAttribute4(), tableName, cols_1);
			logger.info("文件到库的预处理sql :"+pretreatSql);
		}else{
			try {
				cols_1 = FileImportUtils.removeIncrementColumnsList("AS400", targetConn, cols, tableName,this.task.getAttribute4());
			} catch (SQLException e) {
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				table.setRetmessage("表"+tableName+"移除自增列失败");
				TableTaskManager.updateTableTaskByTableTask(table);
				logger.error(tableName+"移除自增列失败!");
				return;
			}
			//获取预处理sql
			pretreatSql = super.getPretreatSql(this.task.getAttribute4(), tableName, cols_1);
			logger.info("文件到库的预处理sql :"+pretreatSql);
		}
		
		try {
			target_pst= targetConn.prepareStatement(pretreatSql);
		//	targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage(tableName+"预处理sql出现错误"+e2.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error(tableName+"预处理sql出现错误"+e2.getMessage());
			return;
		}
		
		long submit_num = Long.parseLong(ParamUtil.getParamValue("DB2_DEFAULT_SUBMIT_NUM")); // 批量提交数
		long submit_batch = 1; // 提交批次
		long commitCount = 0;//用于判断的数量
		long totalCount = 0;//记录总数量
		try {
			fi = new FileInputStream(tableFile);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);
			String tempString = null;
			boolean flag = true;
			OK:
			while((tempString = bufReader.readLine()) != null){
				if(flag){
					if("N".equalsIgnoreCase(fileHeader)){//N无头文件有列名
						flag =false;
						continue;
					}
				}
				++totalCount;
				++commitCount;

				fileSeparator=fileSeparator+"(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)";//包在“”中的分割符不再切割
				String[] fields = tempString.split(""+fileSeparator+"",-1);
				
				if(fields.length!=colsMap.size()){
					logger.error(tableName+"文件内容长度:"+fields.length+"数据库列长:"+colsMap.size()+"文件内容为:"+tempString);
					continue;
				}
				
				int colSetNum = 0;
				for (int i = 0; i <fields.length ; i++) {//遍历每列
					column=cols.get(i);//当前列名
					colSetNum++;
					if("T".equalsIgnoreCase(fileHeader)){//无头文件无列名
						if(!cols_1.contains(no_header_column_cols.get(i))){
							colSetNum--;
							continue;//不向自增列添加数据
						}
						dataType=colsMap.get(no_header_column_cols.get(i));//数据类型
					}else{
						if(!cols_1.contains(column)){
							colSetNum--;
							continue;//不向自增列添加数据
						}
						dataType=colsMap.get(column);//数据类型
					}
					if(null == dataType){
						logger.error(tableName+"文件列信息与数据库列信息不匹配!");
						return;
					}
					if(fields.length != colsMap.size()){
						logger.error(tableName+"文件内容与数据库列信息不匹配!");
						return;
					}
					data=fields[i];
					//data = StringUtils.subFristAndEndChar(data, "\"");
					
					try {
					 if(null!=data && !"".equals(data)){
						 data =StringUtils.subFristAndEndChar(data, "\"");
						 
						// data = ("".equals(data)?"":data.trim());
						 
						 data = StringUtils.ascii(data);
						 
						  if("VARCHAR2".equals(dataType)||"CHAR".equals(dataType)||"NCHAR".equals(dataType)||
								  "NVARCHAR2".equals(dataType)||"CHARACTER".equals(dataType)
								  || "VARGRAPHIC".equals(dataType) || "VARCHAR".equals(dataType)
								  || "LONG VARCHAR".equals(dataType) || "XML".equals(dataType)
								  || "GRAPHIC".equals(dataType) || "LONG VARGRAPHIC".equals(dataType)){
							  String strValue = TypeChange.tranStr(data);
							  target_pst.setString(colSetNum, strValue);
						  }else if("INT".equals(dataType)||"INTEGER".equals(dataType)||"SMALLINT".equals(dataType)
								   || "FLOAT".equals(dataType) || "DECFLOAT".equals(dataType) || "REAL".equals(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("DOUBLE".equals(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("BIGDECIMAL".equals(dataType) || "DECIMAL".equals(dataType) || "NUMBER".equals(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("LONG".equals(dataType)||"BIGINT".equals(dataType)){
							   Long lValue = Long.valueOf(data);
 							   target_pst.setLong(colSetNum, lValue);
						  }else if("TIME".equals(dataType)){
							  SimpleDateFormat sdf = new SimpleDateFormat("hh:mm:ss"); 
							  Time btime=new Time(sdf.parse(data).getTime());   
							  target_pst.setTime(colSetNum, btime);
						  }else if("DATE".equals(dataType)){
						  	 if(data.length()>=10){
						  		  SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");                
								  Date date = sdf.parse(data);     
								  java.sql.Date sqlDate = new java.sql.Date(date.getTime());
								  target_pst.setDate(colSetNum,sqlDate);
						  	 }else{
						  		  target_pst.setDate(colSetNum,null);
						  	 }
						  }else if("CLOB".equals(dataType) || "DBCLOB".equals(dataType)){
							  target_pst.setString(colSetNum, TypeChange.tranStr(data));
						  }else if("BLOB".equals(dataType)){
							  ByteArrayInputStream bais1= new ByteArrayInputStream(TypeChange.tranStr(data).getBytes(this.targetDef.getFileCharset()));
						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes(this.targetDef.getFileCharset()).length);
						  }else if(dataType != null &&dataType.indexOf("TIMESTAMP")>=0){
							  Timestamp tValue = TypeChange.stringToTimestamp(data);
							  target_pst.setObject(colSetNum, tValue);
						  }else if("LONG RAW".equals(dataType)){
						  	  ByteArrayInputStream bais1 = new ByteArrayInputStream(TypeChange.tranStr(data).getBytes());
						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes().length);
						  }else if("CHAR FOR BIT DATA".equals(dataType) || "VARCHAR FOR BIT DATA".equals(dataType) || "LONG VARCHAR FOR BIT DATA".equals(dataType)){
						  	  target_pst.setBytes(colSetNum, TypeChange.tranStr(data).getBytes());
						  }else if("NUMERIC".equals(dataType)){
							  BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							  target_pst.setBigDecimal(colSetNum, lValue);
						  }else{
							 logger.info("此字段类型["+dataType+"]暂不支持");
							 continue;
						  }
					  }else{
						  
						  if("BIGDECIMAL".equals(dataType) || "DECIMAL".equals(dataType)||"NUMBER".equals(dataType)){
						  	  target_pst.setNull(colSetNum, Types.DECIMAL);
						  }else if("INTEGER".equals(dataType)||"INT".equals(dataType)||"LONG".equals(dataType)||"BIGINT".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.INTEGER);
						  }else if("NUMERIC".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.NUMERIC);
						  }else if("VARCHAR2".equals(dataType)||
								  "NVARCHAR2".equals(dataType)||
								  "VARGRAPHIC".equals(dataType) || "VARCHAR".equals(dataType)){
							  //target_pst.setNull(colSetNum,Types.VARCHAR);
							  target_pst.setString(colSetNum,"");
						  }else if("GRAPHIC".equals(dataType)||"CHARACTER".equals(dataType)||"CHAR".equals(dataType)||"NCHAR".equals(dataType)){
							  //target_pst.setNull(colSetNum,Types.CHAR);
							  target_pst.setString(colSetNum,"");
						  }else if("N/A".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.BIT);
						  }else if("BLOB".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.BLOB);
						  }else if("BIGINT".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.BIGINT);
						  }else if("FLOAT".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.FLOAT);
						  }else if("DOUBLE".equals(dataType)){
						  	  target_pst.setNull(colSetNum, Types.DOUBLE);
						  }else if("LONG VARCHAR".equals(dataType)|| "LONG VARGRAPHIC".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.LONGVARCHAR);
						  }else if("CLOB".equals(dataType)|| "DBCLOB".equals(dataType)){
							//  target_pst.setNull(colSetNum, Types.CLOB);
							  target_pst.setString(colSetNum, TypeChange.tranStr(""));
						  }else if("DATE".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.DATE);
						  }else if("JAVA_OBJECT".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.JAVA_OBJECT);
						  }else if("OTHER".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.OTHER);
						  }else if("REAL".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.REAL);
						  }else if("SMALLINT".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.SMALLINT);
						  }else if("TIME".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.TIME);
						  }else if("TIMESTAMP".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.TIMESTAMP);
						  }else if("SMALLINT".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.SMALLINT);
						  }else if("VARCHAR FOR BIT DATA".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.VARBINARY);
						  }else if("LONG VARCHAR FOR BIT DATA".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.LONGVARBINARY);
						  }else if("CHAR FOR BIT DATA".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.BINARY);
						  }else{
							  target_pst.setNull(colSetNum,Types.VARCHAR);
						  }
						
					  }
					} catch (Exception e) {
						e.printStackTrace();
						continue OK;
					}	
				  }
					
				
					/*try{
						target_pst.addBatch();	
					}catch(SQLException e){
						throw new RuntimeException("添加数据异常:"+e.getMessage());
					}*/
				
				
					try {
					//	if (commitCount == (submit_num * submit_batch)) {
							submit_batch++;
						//	target_pst.executeBatch();
							target_pst.execute();
							
							//if (commitCount == (submit_num * submit_batch)) {
								//logger.info(tableName+"提交第"+submit_batch+"行，成功!");
						//	logger.info(tableName+"提交第"+commitCount+"行，成功!");
							
							//}
					//		targetConn.commit();
	//						logger.info(tableName+"提交"+1+"成功!");
						//}
					} catch (SQLException e) {
						totalCount=totalCount-1;
						e.printStackTrace();
						logger.error("报错内容==：["+tableName+"]"+e.getMessage()+"---"+tempString);
						try{
							e.getNextException().printStackTrace();	
						}catch(Exception e1){
							e1.printStackTrace();
						}
						
						table.setEndDate(new Date());
						table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
						//table.setRetmessage(tableName+"提交异常:"+e.getNextException().getMessage());
					//	TableTaskManager.updateTableTaskByTableTask(table);
						//logger.error(tableName+"提交异常:"+e.getNextException().getMessage());
						logger.error("报错内容==：["+tableName+"]"+e.getMessage()+"---"+tempString);
						/*try {
							targetConn.rollback();
						} catch (SQLException e1) {
							e1.printStackTrace();
						}*/
						//return;
						//continue;
						continue OK;
					}
				}
			
				//将剩余数量提交
			 	/*try {
					target_pst.executeBatch();
				//	targetConn.commit();
					logger.info(tableName+"提交"+(commitCount%submit_num)+"成功!");
				} catch (SQLException e) {
					totalCount = totalCount-(commitCount%submit_num);
					e.printStackTrace();
					e.getNextException().printStackTrace();
					table.setEndDate(new Date());
					table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
					table.setRetmessage(tableName+"提交异常:"+e.getNextException().getMessage());
					TableTaskManager.updateTableTaskByTableTask(table);
					logger.error(tableName+"异常:"+e.getNextException().getMessage());
					logger.error("报错内容==：["+tableName+"]"+e.getMessage()+"---"+tempString);
					try {
						targetConn.rollback();
					} catch (SQLException e1) {
						e1.printStackTrace();
					}
					return;
					//continue OK;
				}*/
				
			//	super.writeSuccessFlag(tableFile);
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
				TableTaskManager.updateTableTaskByTableTask(table);
		}catch (Exception e) {
			e.printStackTrace();
//			e.getNextException().printStackTrace();
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage(tableName+"线程异常:"+e.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			return;
		}
		/*}catch (Exception e) {
			logger.error(tableName+"线程异常:"+e.getMessage());
			e.printStackTrace();
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage(tableName+"线程异常:"+e.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			return;
		}*/finally{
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

	public static void main(String[] arg){
		System.out.println("|"+" a b c".trim());

		String fileSeparator =new String(new char[] {0x01});

		String aa = "\"11"+fileSeparator+"1\""+fileSeparator+"asasa"+fileSeparator+"dddd";
		System.out.println(aa);
		String newfileSeparator = fileSeparator+"(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)";
		String[] aas = aa.split(newfileSeparator,-1);
		String[] aas2 = aa.split(fileSeparator,-1);

		System.out.println(aas.length);

		System.out.println(aas2.length);

	}
}
