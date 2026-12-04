package com.oracle.mask.filetooracle;

import java.io.ByteArrayInputStream;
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

import org.apache.log4j.Log4jUtil;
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
import com.oracle.utils.OracleHelper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

/**
 *
 * @author Tzl
 * 文件到库线程
 */
public class FileToOracleThread extends FileToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(FileToOracleThread.class);
	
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
	
	public FileToOracleThread(Integer i, ThreadPool pool, Task task,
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
		 Logger task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
		logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"启动!");
		task_logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"启动!");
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
			colsMap = super.getColsMap(targetConn,tableTask.getTargetTableOwner(), "ORACLE" ,tarTableName);
		} catch (SQLException e) {
			logger.error("获取目标列名错误! ",e);
			task_logger.error("获取目标列名错误! ",e);
			e.printStackTrace();
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage(StringUtils.getRetMessage("获取目标列名错误!"+e.getMessage(),100));
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取目标列名异常:"+e.getMessage());
			return;
		}
		
		if(null==colsMap || colsMap.size()==0){
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"目标表不存在!");
			task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"目标表不存在!");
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
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取脱敏列",e);
			task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取脱敏列",e);
			e.printStackTrace();
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage(StringUtils.getRetMessage("获取脱敏列失败!"+e.getMessage(),100));
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取脱敏列异常:"+e.getMessage());
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		//获取文件的所有列名
		List<String> cols=super.getColStr(tableTask.getTableId());
		
		if(cols.size()!=colsMap.size()){
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"表的列数量和头文件的列数量不一致");
			task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"表的列数量和头文件的列数量不一致");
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
		List<String> cols_1 = null;//去除虚拟列的list
		if("T".equalsIgnoreCase(fileHeader)){//T无头文件无列名
			try {
				no_header_column_cols=super.getTargetColStr(targetConn,tableTask.getTargetTableOwner(),"ORACLE",tarTableName);
			} catch (SQLException e) {
				logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取目标表列名错误!",e);
				task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取目标表列名错误!",e);
				TableTask table=new TableTask();
				table.setTableId(tableTask.getTableId());
				table.setRetmessage(StringUtils.getRetMessage("获取目标表列名错误!"+e.getMessage(),100));
				table.setStatus(5);//失败
				TableTaskManager.updateTableTask(table);
				Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取目标列名异常:"+e.getMessage());
				return;
			}
			try {
				cols_1 = OracleHelper.removeVirtualColumnsList("ORACLE", targetConn, no_header_column_cols, tableTask);
			} catch (SQLException e) {
				logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"移除虚拟列失败!",e);
				task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"移除虚拟列失败!",e);
				TableTask table=new TableTask();
				table.setTableId(tableTask.getTableId());
				table.setRetmessage(StringUtils.getRetMessage("移除虚拟列失败!"+e.getMessage(),100));
				table.setStatus(5);//失败
				TableTaskManager.updateTableTask(table);
				Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "移除虚拟列异常:"+e.getMessage());
				return;
			}
			pretreatSql = super.getPretreatSql(tableTask.getTargetTableOwner(), tarTableName, cols_1);
		}else{
			try {
				cols_1 = OracleHelper.removeVirtualColumnsList("ORACLE", targetConn, cols, tableTask);
			} catch (SQLException e) {
				logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"移除虚拟列失败!",e);
				task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"移除虚拟列失败!",e);
				TableTask table=new TableTask();
				table.setTableId(tableTask.getTableId());
				table.setRetmessage(StringUtils.getRetMessage("移除虚拟列失败!"+e.getMessage(),100));
				table.setStatus(5);//失败
				TableTaskManager.updateTableTask(table);
				Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "移除虚拟列异常:"+e.getMessage());
				return;
			}
			//获取预处理sql
			pretreatSql = super.getPretreatSql(tableTask.getTargetTableOwner(), tarTableName, cols_1);
		}
		
		
		
		logger.info("cols_1=:"+cols_1);
		task_logger.info("cols_1=:"+cols_1);
		logger.info("pretreatSql=:"+pretreatSql);
		task_logger.info("pretreatSql=:"+pretreatSql);
		
		try {
			target_pst= targetConn.prepareStatement(pretreatSql);
			targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"预处理sql出现错误",e2);
			task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"预处理sql出现错误",e2);
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage(StringUtils.getRetMessage("预处理sql出现错误!"+e2.getMessage(),100));
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", 0, "预处理sql异常:"+e2.getMessage());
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
			
			logger.info("分割符为==::"+fileSeparator);
			task_logger.info("分割符为==::"+fileSeparator);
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
				String[] fields = tempString.split(fileSeparator,-1);
				
				if(fields.length!=colsMap.size()){
					logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件内容长度:"+fields.length+"数据库列长:"+colsMap.size()+"文件内容为:"+tempString);
					task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件内容长度:"+fields.length+"数据库列长:"+colsMap.size()+"文件内容为:"+tempString);
					continue;
				}
				
				int colSetNum = 0;
				for (int i = 0; i <fields.length ; i++) {//遍历每列
					colSetNum++;
					column=cols.get(i);//当前列名
					if("T".equalsIgnoreCase(fileHeader)){//无头文件无列名
						if(!cols_1.contains(no_header_column_cols.get(i))){
							colSetNum--;
							continue;//不向虚拟列添加数据
						}
						dataType=colsMap.get(no_header_column_cols.get(i));//数据类型
					}else{
						if(!cols_1.contains(column)){
							colSetNum--;
							continue;//不向虚拟列添加数据
						}
						dataType=colsMap.get(column);//数据类型
					}
					if(null == dataType){
						logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件列信息与数据库列信息不匹配!");
						task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件列信息与数据库列信息不匹配!");
						TableTask table=new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setRetmessage("文件列信息与数据库列信息不匹配!");
						table.setStatus(5);//失败
						TableTaskManager.updateTableTask(table);
						return;
					}
					if(fields.length != colsMap.size()){
						logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件内容与数据库列信息不匹配!");
						task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"文件内容与数据库列信息不匹配!");
						TableTask table=new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setRetmessage("文件内容与数据库列信息不匹配!文件列数: "+fields.length + "数据库列数量: "+colsMap.size());
						table.setStatus(5);//失败
						TableTaskManager.updateTableTask(table);
						return;
					}
					data=fields[i];
					index = colNames.indexOf(column);
					data = StringUtils.subFristAndEndChar(data, "\"");
					data = StringUtils.subFristAndEndChar(data, "'");
					
					//logger.info("data=:"+data+"|column=:"+column+"|dataType=:"+dataType);
					
					 if(null!=data && !"".equals(data)){
						  if("VARCHAR2".equals(dataType)||"CHAR".equals(dataType)||"NCHAR".equals(dataType)||
								  "NVARCHAR2".equals(dataType)||"CHARACTER".equals(dataType)
								  || "VARGRAPHIC".equals(dataType) || "VARCHAR".equals(dataType)||"LONG".equals(dataType)){
							  String strValue = TypeChange.tranStr(data);
							  
							//  logger.info("脱敏前："+strValue);
							  if(index>=0){
								  strValue = clReader[index].encrypt(strValue);
							  }
							  
							//  logger.info("脱敏后："+strValue);
							  
							  target_pst.setString(colSetNum, strValue);
						  }else if("INT".equals(dataType)||"INTEGER".equals(dataType)||"SMALLINT".equals(dataType) || "FLOAT".equals(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   if(index>=0){
								  long tempLV = clReader[index].encrypt(lValue.longValue());
								  lValue = BigDecimal.valueOf(tempLV);
							   }
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("DOUBLE".equals(dataType)|| "BINARY_DOUBLE".equals(dataType)
								   || "BINARY_FLOAT".equals(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   if(index>=0){
								  long tempLV = clReader[index].encrypt(lValue.longValue());
								  lValue = BigDecimal.valueOf(tempLV);
							   }
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("BIGDECIMAL".equals(dataType) || "DECIMAL".equals(dataType) || "NUMBER".equals(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   if(index>=0){
								  String tempLV = clReader[index].encrypt(lValue.toString());
								  lValue = new BigDecimal(tempLV);
							   }
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("BIGINT".equals(dataType)){
							   Long lValue = Long.valueOf(data);
							   if(index>=0){
								   lValue = clReader[index].encrypt(lValue);
							   }
 							   target_pst.setLong(colSetNum, lValue);
						  }else if("TIME".equals(dataType)){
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
						  }else if("DATE".equals(dataType)){
						  	 if(data.length()>=10){
						  		  SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");                
								  Date date = sdf.parse(data);     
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
						  }else if("CLOB".equals(dataType) || "NCLOB".equals(dataType)){
							  target_pst.setString(colSetNum, TypeChange.tranStr(data));
						  }else if("BLOB".equals(dataType)){
							  ByteArrayInputStream bais1= new ByteArrayInputStream(TypeChange.tranStr(data).getBytes(this.tarCharset));
						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes(this.tarCharset).length);
						  }else if(dataType.indexOf("TIMESTAMP")>=0){
							  Timestamp tValue = TypeChange.stringToTimestamp(data);
							  if(index>=0){
								  Date date = new Date(tValue.getTime());
								  java.sql.Date sqlDate = new java.sql.Date(date.getTime());
								  Timestamp _ts_value = new Timestamp(clReader[index].encrypt(sqlDate).getTime());
								  target_pst.setTimestamp(colSetNum,_ts_value);
							  }else{
								  target_pst.setObject(colSetNum, tValue);
							  }
						  }else if("LONG RAW".equals(dataType)){
						  	  ByteArrayInputStream bais1 = new ByteArrayInputStream(TypeChange.tranStr(data).getBytes());
						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes().length);
						 //zxs add 2017-04-07
						  }else if(dataType.contains("INTERVAL") || "BFILE".equals(dataType)){
							  target_pst.setObject(colSetNum, data);
						//zxs add end  2017-04-07  
						  }else{
							 logger.info("此字段类型["+dataType+"]暂不支持");
							 task_logger.info("此字段类型["+dataType+"]暂不支持");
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
							  target_pst.setNull(colSetNum,Types.VARCHAR);
						  }else if("GRAPHIC".equals(dataType)||"CHARACTER".equals(dataType)||"CHAR".equals(dataType)||"NCHAR".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.CHAR);
						  }else if("N/A".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.BIT);
						  }else if("CHAR FOR BIT DATA".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.BINARY);
						  }else if("BLOB".equals(dataType) || "BINARY_DOUBLE".equals(dataType)
								   || "BINARY_FLOAT".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.BLOB);
						  }else if("BIGINT".equals(dataType)){
							  target_pst.setNull(colSetNum,Types.BIGINT);
						  }else if("FLOAT".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.FLOAT);
						  }else if("DOUBLE".equals(dataType)){
						  	  target_pst.setNull(colSetNum, Types.DOUBLE);
						  }else if("LONG VARCHAR FOR BIT DATA".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.LONGVARBINARY);
						  }else if("LONG VARCHAR".equals(dataType)|| "LONG VARGRAPHIC".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.LONGNVARCHAR);
						  }else if("CLOB".equals(dataType)|| "DBCLOB".equals(dataType) || "NCLOB".equals(dataType)){
							  target_pst.setNull(colSetNum, Types.CLOB);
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
						  }else{
							  target_pst.setNull(colSetNum,Types.VARCHAR);
						  }
						
					  }
				  }
				
					try{
						target_pst.addBatch();	
					}catch(SQLException e){
						throw new RuntimeException("添加数据异常:"+e.getMessage());
					}
						
					try {
						if (commitCount == (submit_num * submit_batch)) {
							submit_batch++;
							target_pst.executeBatch();
							targetConn.commit();
							isCommit=true;
							logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+submit_num+"成功!");
							task_logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+submit_num+"成功!");
						}
					} catch (SQLException e) {
						totalCount=totalCount-submit_num;
						e.printStackTrace();
						logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:",e);
						task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:",e);
						Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "批量提交数据异常:"+e.getMessage());
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"回滚异常:",e1);
							task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"回滚异常:",e1);
							Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "回滚事务异常:"+e1.getMessage());
							e1.printStackTrace();
						}
						if(!"Y".equalsIgnoreCase(this.task.getSkipDirtyData())){//不跳过脏数据
							//更新表任务
							TableTask table=new TableTask();
							table.setTableId(tableTask.getTableId());
							table.setRetmessage("提交数据失败!"+e.getMessage());
							table.setStatus(5);//失败
							TableTaskManager.updateTableTask(table);
							return;
						}
						
						examineSqlException(e.getErrorCode(),task.getId(), this.pool);
					}
				}
			
				//将剩余数量提交
			 	try {
					target_pst.executeBatch();
					targetConn.commit();
					isCommit=true;
					logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+(commitCount%submit_num)+"成功!");
					task_logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+(commitCount%submit_num)+"成功!");
				} catch (SQLException e) {
					totalCount = totalCount-(commitCount%submit_num);
					e.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "批量提交数据异常:"+e.getMessage());
					logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:",e);
					task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:",e);
					try {
						targetConn.rollback();
					} catch (SQLException e1) {
						logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"回滚异常:",e1);
						task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"回滚异常:",e1);
						Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "回滚事务异常:"+e1.getMessage());
						e1.printStackTrace();
					}
					if(!"Y".equalsIgnoreCase(this.task.getSkipDirtyData())){//不跳过脏数据
						//更新表任务
						TableTask table=new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setRetmessage("提交数据失败!"+e.getMessage());
						table.setStatus(5);//失败
						TableTaskManager.updateTableTask(table);
						return;
					}
					
					examineSqlException(e.getErrorCode(),task.getId(), this.pool);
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
			Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, e.getMessage());
			examineSqlException(e.getErrorCode(),task.getId(), this.pool);
			return;
		}catch (Exception e) {
			e.printStackTrace();
			logger.error(this.tableTask.getTableName()+"线程异常:",e);
			task_logger.error(this.tableTask.getTableName()+"线程异常:",e);
			Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, e.getMessage());
			//更新表任务
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage(StringUtils.getRetMessage(tarTableName+"脱敏异常,详情请查看日志!"+e.getMessage(),100));
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			return;
		}finally{
			//更新目标数据量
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
