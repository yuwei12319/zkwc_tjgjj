package com.informix.mask.file2informix;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.FileToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.TypeChange;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 *
 * @author Tzl
 * 文件到库线程
 */
public class FileToInformixThread extends FileToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(FileToInformixThread.class);
	
	private Integer threadNum;//当前线程数
	private ThreadPool pool;//线程池
	private Task task;//当前任务
	private TableTask tableTask;//当前表任务
	private String fileSeparator;//分隔符
	private String strFileCharacter;//文件字符集
	private String realPath;//算法路径
	@SuppressWarnings("unused")
	private boolean isTaskRun;//是否主任务
	private String tarTableName;//目标表名
	private String tarCharset;//数据库字符集
	private String fileHeader;//有无头文件
	
	public FileToInformixThread(Integer i, ThreadPool pool, Task task,
			TableTask tableTask, String fileSeparator, String strFileCharacter,
			boolean isTaskRun, String realPath,String tarTableName,String tarCharset,String fileHeader) {
		this.threadNum = i;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.fileSeparator = fileSeparator;
		this.strFileCharacter = strFileCharacter;
		this.realPath = realPath;
		this.isTaskRun = isTaskRun;
		this.tarTableName = tarTableName;
		this.tarCharset = tarCharset;
		this.fileHeader = fileHeader;
	}

	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@Override
	public void run() {
		boolean isCommit = false;//跳过脏数据
		logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);//更改任务状态
		
		//1.获取连接,定义变量,提取本次执行的前提条件
		Connection targetConn = getDbConnection(this.tableTask.getTargetId());
		PreparedStatement target_pst = null;
		InputStreamReader is =null;
		FileInputStream fi=null;
	    LineNumberReader bufReader =null;
	    String column="";
		String dataType="";
		String data="";
		Map<String,String> colsMap = null;
		
		//2.获取目标表的所有列名及类型
		try {
			colsMap = getColsMap(targetConn,tableTask.getTargetTableOwner(), "INFORMIX" ,tarTableName);
		} catch (SQLException e) {
			logger.error("获取目标列名错误! "+e.getMessage());
			e.printStackTrace();
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("获取目标列名错误!"+e.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取目标列名异常:"+e.getMessage());
			return;
		}
		
		if(null==colsMap || colsMap.size()==0){
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"目标表不存在!");
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("目标表不存在!");
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			return;
		}
		//获取所有的脱敏列
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取脱敏列"+e.getMessage());
			e.printStackTrace();
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("获取脱敏列失败!"+e.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取脱敏列异常:"+e.getMessage());
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		//获取文件的所有列名
		List<String> cols=super.getColStr(tableTask.getTableId());
		
		if(cols.size()!=colsMap.size()){
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"表的列数量和头文件的列数量不一致");
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("表的列数量和头文件的列数量不一致!文件列数量:"+cols.size()+"数据库列数量:"+colsMap.size());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			return;
		}
		
		//针对无头文件无列名处理
		List<String> no_header_column_cols = null;
		String pretreatSql = null;
		
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		if("T".equalsIgnoreCase(fileHeader)){//T无头文件无列名
			try {
				no_header_column_cols=super.getTargetColStr(targetConn,tableTask.getTargetTableOwner(),"INFORMIX",tarTableName);
			} catch (SQLException e) {
				logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取目标表列名错误!");
				TableTask table=new TableTask();
				table.setTableId(tableTask.getTableId());
				table.setRetmessage("获取目标表列名错误!");
				table.setStatus(5);//失败
				TableTaskManager.updateTableTask(table);
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取目标表列名异常:"+e.getMessage());
				return;
			}
			pretreatSql = super.getPretreatSqlNothing(tableTask.getTargetTableOwner(),tarTableName, no_header_column_cols);
		}else{
			//获取预处理sql
		//	pretreatSql = super.getPretreatSqlMysql("`"+tableTask.getTargetTableOwner()+"`", "`"+tarTableName+"`", cols);
			
			pretreatSql = getInformixPretreatSql(tableTask.getTargetTableOwner(),tarTableName,list);
		}
		
		
		logger.info(">文件入库SQL>pretreatSql==:"+pretreatSql);
		try {
			target_pst= targetConn.prepareStatement(pretreatSql);
			//targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"预处理sql出现错误"+e2.getMessage());
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("预处理sql出现错误!"+e2.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask, "", pretreatSql, "", 0, "预处理sql出现异常:"+e2.getMessage());
			return;
		}
		
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long commitCount = 0;//用于判断的数量
		long totalCount = 0;//记录总数量
		try {
			fi = new FileInputStream(tableTask.getTableName());
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);
			String tempString = null;
			boolean flag = true;
			while((tempString = bufReader.readLine()) != null){
				if(pool.IS_POOL_STOP){
					break;
				}
				if(flag){
					if("N".equalsIgnoreCase(fileHeader)){//N无头文件有列名
						flag =false;
						continue;
					}
				}
				int index=-1;
				++totalCount;
				++commitCount;
				//String[] fields = tempString.split("\\"+fileSeparator+"",-1);
				
				String[] fields = tempString.split(fileSeparator,-1);
				
				if(fields.length!=colsMap.size()){
					logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件内容长度:"+fields.length+"数据库列长:"+colsMap.size()+"文件内容为:"+tempString);
					continue;
				}
				
				int colSetNum = 0;
				for (int i = 0; i <fields.length ; i++) {//遍历每列
					colSetNum++;
					
					if("T".equalsIgnoreCase(fileHeader)){//无头文件无列名
						column = no_header_column_cols.get(i);
					}else{
						column=cols.get(i);//当前列名
					}
					
					String maskColName = list.get(i).getColumnName();
					dataType=colsMap.get(column);//数据类型
					if(null == dataType){
						logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"fileHeader=:" +
								fileHeader);
						logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件列信息与数据库列信息不匹配!" +
								"column="+column+"|colsMap=:"+colsMap.toString()+"|no_header_column_cols=:"+
								no_header_column_cols.toString());
						TableTask table=new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setRetmessage("文件列信息与数据库列信息不匹配!");
						table.setStatus(5);//失败
						TableTaskManager.updateTableTask(table);
						return;
					}
					if(fields.length != colsMap.size()){
						logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件内容与数据库列信息不匹配!");
						TableTask table=new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setRetmessage("文件内容与数据库列信息不匹配!文件列数: "+fields.length + "数据库列数量: "+colsMap.size());
						table.setStatus(5);//失败
						TableTaskManager.updateTableTask(table);
						return;
					}
					data=fields[i];
					index = colNames.indexOf(maskColName);
					//logger.info("column=:"+column+"|data=:"+data+"|dataType=:"+dataType+"|index=:"+index+"|maskColName=:"+maskColName);
					
					data = StringUtils.subFristAndEndChar(data, "\"");
					 if(null!=data && !"".equals(data)){
						 data = StringUtils.subFristAndEndChar(data, "\"");
						  if("VARCHAR2".equalsIgnoreCase(dataType)||"CHAR".equalsIgnoreCase(dataType)||"NCHAR".equalsIgnoreCase(dataType)||
								  "NVARCHAR2".equalsIgnoreCase(dataType)||"CHARACTER".equalsIgnoreCase(dataType)
								  || "VARGRAPHIC".equalsIgnoreCase(dataType) || "VARCHAR".equalsIgnoreCase(dataType)
								  || "LONG VARCHAR".equalsIgnoreCase(dataType) || "XML".equalsIgnoreCase(dataType)
								  || "GRAPHIC".equalsIgnoreCase(dataType) || "LONG VARGRAPHIC".equalsIgnoreCase(dataType)){
							  String strValue = TypeChange.tranStr(data);
							  
							  if (index >= 0) {
								strValue = clReader[index].encrypt(strValue);
							  }
							  target_pst.setString(colSetNum, strValue);
						  }else if("INT".equalsIgnoreCase(dataType)||"INTEGER".equalsIgnoreCase(dataType)||"SMALLINT".equalsIgnoreCase(dataType)
								   || "FLOAT".equalsIgnoreCase(dataType) || "DECFLOAT".equalsIgnoreCase(dataType) || "REAL".equalsIgnoreCase(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   if (index >= 0) {
									long tempLV = clReader[index]
											.encrypt(lValue.longValue());
									lValue = BigDecimal.valueOf(tempLV);
								}
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("DOUBLE".equalsIgnoreCase(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("BIGDECIMAL".equalsIgnoreCase(dataType) || "DECIMAL".equalsIgnoreCase(dataType) || "NUMBER".equalsIgnoreCase(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("LONG".equalsIgnoreCase(dataType)||"BIGINT".equalsIgnoreCase(dataType)){
							   Long lValue = Long.valueOf(data);
							   if (index >= 0) {
									long tempLV = clReader[index]
											.encrypt(lValue.longValue());
									lValue = tempLV;
								}
								   target_pst.setLong(colSetNum, lValue);
						  }else if("TIME".equalsIgnoreCase(dataType)){
							  SimpleDateFormat sdf = new SimpleDateFormat("hh:mm:ss"); 
							  Time btime=new Time(sdf.parse(data).getTime());   
							  
							  if(index>=0){
								  Date date = sdf.parse(data);
								  java.sql.Date sqlDate = new java.sql.Date(date.getTime());
								  Time time= new Time(clReader[index].encrypt(sqlDate).getTime());
								  target_pst.setTime(colSetNum,time);
							  }else{
								  target_pst.setTime(colSetNum, btime);
							  }
							  
						  }else if("DATE".equalsIgnoreCase(dataType)){
							  
							  
						  	 if(data.length()>=10){
						  		  SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");                
						  		  Date date = (Date) sdf.parse(data);     
								  java.sql.Date sqlDate = new java.sql.Date(date.getTime());
								  if(index>=0){
									  try {
										sqlDate = clReader[index].encrypt(sqlDate);
									  } catch (Exception e) {
									  }
								  }
								  target_pst.setDate(colSetNum,sqlDate);
						  	 }else{
						  		  target_pst.setDate(colSetNum,null);
						  	 }
						  }else if("CLOB".equalsIgnoreCase(dataType) || "DBCLOB".equalsIgnoreCase(dataType)){
							  target_pst.setString(colSetNum, TypeChange.tranStr(data));
						  }else if("BLOB".equalsIgnoreCase(dataType)){
							  ByteArrayInputStream bais1= new ByteArrayInputStream(TypeChange.tranStr(data).getBytes(this.tarCharset));
						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes(this.tarCharset).length);
						  }else if(dataType != null &&dataType.indexOf("TIMESTAMP")>=0){
							  Timestamp tValue = TypeChange.stringToTimestamp(data);
							  target_pst.setObject(colSetNum, tValue);
						  }else if("LONG RAW".equalsIgnoreCase(dataType)){
						  	  ByteArrayInputStream bais1 = new ByteArrayInputStream(TypeChange.tranStr(data).getBytes());
						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes().length);
						  }else if("CHAR FOR BIT DATA".equalsIgnoreCase(dataType) || "VARCHAR FOR BIT DATA".equalsIgnoreCase(dataType) || "LONG VARCHAR FOR BIT DATA".equalsIgnoreCase(dataType)){
						  	  target_pst.setBytes(colSetNum, TypeChange.tranStr(data).getBytes());
						  }else if("serial".equalsIgnoreCase(dataType)){
							  target_pst.setInt(colSetNum, Integer.valueOf(data));
						  }else if("datetime year to fraction(3)".equalsIgnoreCase(dataType)){
							  java.sql.Timestamp timestamp = java.sql.Timestamp.valueOf(data); 
							  target_pst.setTimestamp(colSetNum, timestamp);
						  }else{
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
						  }else if("N/A".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.BIT);
						  }else if("BLOB".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.BLOB);
						  }else if("BIGINT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.BIGINT);
						  }else if("FLOAT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.FLOAT);
						  }else if("DOUBLE".equalsIgnoreCase(dataType)){
						  	  target_pst.setNull(colSetNum, Types.DOUBLE);
						  }else if("LONG VARCHAR".equalsIgnoreCase(dataType)|| "LONG VARGRAPHIC".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.LONGVARCHAR);
						  }else if("CLOB".equalsIgnoreCase(dataType)|| "DBCLOB".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.CLOB);
						  }else if("DATE".equalsIgnoreCase(dataType)){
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
						  }else if("TIMESTAMP".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.TIMESTAMP);
						  }else if("SMALLINT".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.SMALLINT);
						  }else if("VARCHAR FOR BIT DATA".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.VARBINARY);
						  }else if("LONG VARCHAR FOR BIT DATA".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum, Types.LONGVARBINARY);
						  }else if("CHAR FOR BIT DATA".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.BINARY);
						  }else if("serial".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.INTEGER);
						  }else if("datetime year to fraction(3)".equalsIgnoreCase(dataType)){
							  target_pst.setNull(colSetNum,Types.TIMESTAMP);
						  }else{
							  target_pst.setNull(colSetNum,Types.VARCHAR);
						  }
						
					  }
				  }
				
					try{
						target_pst.addBatch();	
					//	target_pst.execute();	
					}catch(SQLException e){
						e.printStackTrace();
						throw new RuntimeException("添加数据异常:"+e.getMessage());
					}
						
					try {
						if (commitCount == (submit_num * submit_batch)) {
							submit_batch++;
							target_pst.executeBatch();
//							targetConn.commit();
							isCommit=true;
							logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+submit_num+"成功!");
						}
					} catch (SQLException e) {
						totalCount=totalCount-submit_num;
						e.printStackTrace();
						logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:"+e.getMessage());
						Helper.insertTableErrorInf(task, tableTask, "", pretreatSql, "", (int)submit_batch, "提交数据异常:"+e.getMessage());
						
						if(!"Y".equalsIgnoreCase(this.task.getSkipDirtyData())){//不跳过脏数据
							//更新表任务
							TableTask table=new TableTask();
							table.setTableId(tableTask.getTableId());
							table.setRetmessage("提交数据失败!"+e.getMessage());
							table.setStatus(5);//失败
							TableTaskManager.updateTableTask(table);
							return;
						}
					}
				}
			
				//将剩余数量提交
			 	try {
					target_pst.executeBatch();
					//targetConn.commit();
					isCommit=true;
					logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+(commitCount%submit_num)+"成功!");
				} catch (SQLException e) {
					totalCount = totalCount-(commitCount%submit_num);
					e.printStackTrace();
					logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:"+e.getMessage());
					Helper.insertTableErrorInf(task, tableTask, "", pretreatSql, "", (int)submit_batch, "提交数据异常:"+e.getMessage());
					
					if(!"Y".equalsIgnoreCase(this.task.getSkipDirtyData())){//不跳过脏数据
						//更新表任务
						TableTask table=new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setRetmessage("提交数据失败!"+e.getMessage());
						table.setStatus(5);//失败
						TableTaskManager.updateTableTask(table);
						return;
					}
				}
				
				//更新表任务状态
			    if(isCommit){//只要提交过,就是成功
			    	super.updateTableTaskStatus(tableTask.getTableId(),4,totalCount);
			    }else{//没有提交过
			    	TableTask table=new TableTask();
					table.setTableId(tableTask.getTableId());
					table.setRetmessage(tarTableName+"脱敏异常,详情请查看日志!");
					table.setStatus(5);//失败
					TableTaskManager.updateTableTask(table);
			    }
		}catch (SQLException e) {
			e.printStackTrace();
			//更新表任务
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage(tarTableName+"脱敏异常,详情请查看日志!"+e.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask, "", pretreatSql, "", (int)submit_batch, e.getMessage());
			return;
		}catch (Exception e) {
			e.printStackTrace();
			logger.error(this.tableTask.getTableName()+"线程异常:"+e.getMessage());
			//更新表任务
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage(tarTableName+"脱敏异常,详情请查看日志!"+e.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask, "", pretreatSql, "", (int)submit_batch, e.getMessage());
			return;
		}finally{
			//更新目标数据量
			try {
				if(null != targetConn && !targetConn.isClosed()){
				//	targetConn.setAutoCommit(true);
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
	
	
	public String getInformixPretreatSql(String targetOwner,String targetTable,List<TableColumnsTask> list){
		String pre_sql="insert into " + targetOwner + "." + targetTable +" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			target_insert_coulumn.append(column.getColumnName() + ",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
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
		
		
		//StringBuffer sql = new StringBuffer("select a.tabname,b.colname,b.coltype,b.collength,");
		StringBuffer sql = new StringBuffer("select b.colname,");
		sql.append("case b.coltype ");
		sql.append("when '0' then 'CHAR'");
		sql.append("when '1' then 'SMALLINT'");
		sql.append("when '2' then 'INTEGER'");
		sql.append("when '3' then 'FLOAT'");
		sql.append("when '4' then 'SMALLFLOAT'");
		sql.append("when '5' then 'DECIMAL'");
		sql.append("when '6' then 'SERIAL'");
		sql.append("when '7' then 'DATE'");
		sql.append("when '8' then 'MONEY'");
		sql.append("when '9' then 'NULL'");
		sql.append("when '10' then 'DATETIME'");
		sql.append("when '11' then 'BYTE'");
		sql.append("when '12' then 'TEXT'");
		sql.append("when '13' then 'VARCHAR'");
		sql.append("when '14' then 'INTERVAL'");
		sql.append("when '15' then 'NCHAR'");
		sql.append("when '16' then 'NVARCHAR'");
		sql.append("when '17' then 'INT8'");
		sql.append("when '18' then 'SERIAL8'");
		sql.append("when '19' then 'SET'");
		sql.append("when '20' then 'MULTISET'");
		sql.append("when '21' then 'LIST'");
		sql.append("when '22' then 'Unnamed ROW'");
		sql.append("when '40' then 'LVARCHAR'");
		sql.append("when '41' then 'CLOB'");
		sql.append("when '43' then 'BLOB'");
		sql.append("when '44' then 'BOOLEAN'");
		sql.append("when '52' then 'BIGINT'");
		sql.append("when '256' then 'CHAR'");
		sql.append("when '257' then 'SMALLINT'");
		sql.append("when '258' then 'INTEGER'");
		sql.append("when '259' then 'FLOAT'");
		sql.append("when '260' then 'REAL'");
		sql.append("when '261' then 'DECIMAL'");
		sql.append("when '262' then 'SERIAL'");
		sql.append("when '263' then 'DATE'");
		sql.append("when '264' then 'MONEY'");
		sql.append("when '266' then 'DATETIME'");
		sql.append("when '267' then 'BYTE'");
		sql.append("when '268' then 'TEXT'");
		sql.append("when '269' then 'VARCHAR'");
		sql.append("when '270' then 'INTERVAL'");
		sql.append("when '271' then 'NCHAR'");
		sql.append("when '272' then 'NVARCHAR'");
		sql.append("when '273' then 'INT8'");
		sql.append("when '274' then 'SERIAL8'");
		sql.append("when '275' then 'SET'");
		sql.append("when '276' then 'MULTISET'");
		sql.append("when '277' then 'LIST'");
		sql.append("when '278' then 'Unnamed ROW'");
		sql.append("when '296' then 'LVARCHAR'");
		sql.append("when '297' then 'CLOB'");
		sql.append("when '298' then 'BLOB'");
		sql.append("when '299' then 'BOOLEAN'");
		sql.append("when '4118' then 'Named ROW'");
		sql.append("end as coltypename, b.colno from systables a left join syscolumns b on a.tabid=b.tabid where a.owner = '"+tableOwner+"' and a.tabname = '"+tarTableName+"' and a.tabtype='T' order by a.tabname,b.colno");
		
		
		
		Statement st = targetConn.createStatement();
		
		logger.info("typeSql=:"+sql.toString());
		ResultSet rs = st.executeQuery(sql.toString());
		
		while(rs.next()){
			map.put(null!=rs.getString(1)?rs.getString(1).trim():rs.getString(1),null!= rs.getString(2)?rs.getString(2).trim():rs.getString(2));
		}
		
		if(null!=st){
			st.close();
		}
		if(null!=rs){
			rs.close();
		}
		return map;
	}
	
	
	
}
