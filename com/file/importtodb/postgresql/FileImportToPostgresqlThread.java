package com.file.importtodb.postgresql;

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
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.apache.thrift.protocol.TProtocol;
import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;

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
 * @author zxs
 * 文件到库线程
 *
 */

public class FileImportToPostgresqlThread extends FileImportToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(FileImportToPostgresqlThread.class);
	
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
	
	public FileImportToPostgresqlThread(String fileSeparator, String strFileCharacter,String tableName,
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

	public FileImportToPostgresqlThread(String fileSeparator, String strFileCharacter,String tableName,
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

		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = cb.makePostgresqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	
	}
	
	public  void removeQuotes(String shStr) {
        try {
        	Long start=System.currentTimeMillis();
            Process process = Runtime.getRuntime().exec(new String[]{"/bin/sh","-c","sed -i 's/\\\"//g'  "+shStr},null,null);
            InputStreamReader ir = new InputStreamReader(process.getErrorStream());
            LineNumberReader input = new LineNumberReader(ir);
            String line;
            logger.info(shStr+",去除双引号耗时："+(System.currentTimeMillis()-start)/1000.0);
            process.waitFor();
            while ((line = input.readLine()) != null){
            	logger.error(shStr+":"+line);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
	   /**
     * 将文件中的数据导入到数据库中
     *
     * @param connection 连接
     * @param filePath   文件路径
     * @param tableName  表名
     * @throws SQLException SQLException
     * @throws IOException  IOException
     * @return long  导入的行数
     */
    public  long copyFromFile(Connection connection, String filePath,  String delimiter,String tableName)
            throws SQLException, IOException {
		String GP_NULL = ParamUtil.getParamValue("GP_NULL");
        FileInputStream fileInputStream = null;
        try {
        	removeQuotes(filePath);
            CopyManager copyManager = new CopyManager((BaseConnection) connection);
            fileInputStream = new FileInputStream(filePath);
            String copyIn = "COPY " + tableName + " FROM STDIN DELIMITER AS '"+  delimiter+"'  NULL '"+GP_NULL+"'  ";
            logger.info(filePath+"copy 入库："+copyIn);
            return copyManager.copyIn(copyIn, fileInputStream);
        } finally {
            if (fileInputStream != null) {
                try {
                    fileInputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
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
			colsMap = super.getColsNewMap(targetConn,this.task.getAttribute4(),"POSTGRESQL",tableName);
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
				cols =getTargetColStr(targetConn,this.task.getAttribute4(),"POSTGRESQL",tableName.toLowerCase());
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		if(cols.size()!=colsMap.size()){
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage("表"+tableName+"的列数量和头文件的列数量不一致,文件列：["+cols.size()+"],数据库列："+colsMap.size());
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error("表"+tableName+"的列数量和头文件的列数量不一致,文件列：["+cols.size()+"],数据库列："+colsMap.size());
			return;
		}
		if (true) {
			// copy
			long totalCount = 0L;
			try {
				totalCount = copyFromFile(targetConn, tableFile.getAbsolutePath(), fileSeparator,
						this.task.getAttribute4() + "." + tableName);

				super.writeSuccessFlag(tableFile);
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
				TableTaskManager.updateTableTaskByTableTask(table);
			} catch (Exception e) {
				e.printStackTrace();
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				table.setRetmessage(tableName + "线程异常:" + e.getMessage());
				TableTaskManager.updateTableTaskByTableTask(table);
			} finally {
				TableTaskManager.updateTableTargetCount(table.getTableId(), totalCount);
				try {
					targetConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}else {
			
		
		//获得插入语句
		String pretreatSql = null;
		//占位符
		StringBuilder placeholder =new StringBuilder();
		for(int i=0;i<colsMap.size();i++){
			placeholder.append("?,");
		}
		String placeholderStr = placeholder.toString().substring(0, placeholder.toString().lastIndexOf(","));
		if("GREENPLUM".equals(targetDef.getDataBase())) {
			pretreatSql =" insert into "+this.task.getAttribute4()+ "."+tableName+" values("+placeholderStr+")";

		}else {
			//POSTGRESQL
			pretreatSql =" insert into \""+this.task.getAttribute4()+ "\".\""+tableName+"\" values("+placeholderStr+")";

		}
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
		
		long submit_num = Long.parseLong(ParamUtil.getParamValue("POSTGRESQL_DEFAULT_SUBMIT_NUM")); // 批量提交数
		long submit_batch = 1; // 提交批次
		long commitCount = 0;//用于判断的数量
		long totalCount = 0;//记录总数量
		try {
			fi = new FileInputStream(tableFile);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);
			String tempString = null;
			boolean flag = true;
			while((tempString = bufReader.readLine()) != null){
				if(flag){
					if("N".equalsIgnoreCase(fileHeader)){//N无头文件有列名
						flag =false;
						continue;
					}
				}
				++totalCount;
				++commitCount;
				String[] fields = tempString.split(""+fileSeparator+"",-1);
				
				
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
							  ||"longtext".equalsIgnoreCase(dataType)
							  ||"bpchar".equalsIgnoreCase(dataType)){
							  String strValue = TypeChange.tranStr(data);
							  target_pst.setString(colSetNum, strValue);
						  }else if("int".equalsIgnoreCase(dataType)
							  ||"smallint".equalsIgnoreCase(dataType)
							  ||"tinyint".equalsIgnoreCase(dataType) 
							  ||"mediumint".equalsIgnoreCase(dataType) 
							  ||"bit".equalsIgnoreCase(dataType) 
							  ||"integer".equalsIgnoreCase(dataType)
							  ||"int2".equalsIgnoreCase(dataType)
							  || "int4".equalsIgnoreCase(dataType)){
							   Integer lValue = TypeChange.stringToInt(data);
							   target_pst.setInt(colSetNum,lValue);
						  }else if("bigint".equalsIgnoreCase(dataType)
								  || "int8".equalsIgnoreCase(dataType)
								  || dataType.indexOf("int")>=0
								  ||"INTEGER UNSIGNED".equalsIgnoreCase(dataType)
								  ||"BIGINT UNSIGNED".equalsIgnoreCase(dataType)
								  ||"INT UNSIGNED".equalsIgnoreCase(dataType)){
							   Long lValue = Long.valueOf(data);
 							   target_pst.setLong(colSetNum, lValue);
						  }else if(dataType.indexOf("float")>=0){
							   Float strValue = TypeChange.stringToFloat(data);
							   target_pst.setDouble(colSetNum, strValue);
						  }else if("double".equalsIgnoreCase(dataType)){
							   Double strValue = TypeChange.stringToDouble(data);
							   target_pst.setDouble(colSetNum, strValue);
						  }else if("decimal".equalsIgnoreCase(dataType)
							   ||"numeric".equalsIgnoreCase(dataType)){
							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							   target_pst.setBigDecimal(colSetNum,lValue);
						  }else if("time".equalsIgnoreCase(dataType)
								  ||"timetz".equalsIgnoreCase(dataType)){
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
								  ||"timestamp".equalsIgnoreCase(dataType)
								  ||"timez".equalsIgnoreCase(dataType)){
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
						  }else{
							  // enum set linestring point polygon geometry multipoint	 multilinestring multipolygon geometrycollection
							 logger.info("此字段类型["+dataType+"]暂不支持");
							 continue;
						  }
					  }else{
						  if("BIGDECIMAL".equalsIgnoreCase(dataType) || "DECIMAL".equalsIgnoreCase(dataType)||"NUMBER".equalsIgnoreCase(dataType)){
						  	  target_pst.setNull(colSetNum, Types.DECIMAL);
						  }else if(dataType.indexOf("int")>=0 || "INTEGER".equalsIgnoreCase(dataType)||"INT".equalsIgnoreCase(dataType)||"LONG".equalsIgnoreCase(dataType)||"BIGINT".equalsIgnoreCase(dataType)){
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
						  }else if(dataType.indexOf("FLOAT")>=0 ||dataType.indexOf("float")>=0){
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
						  }else if("TIME".equalsIgnoreCase(dataType) || "TIMETZ".equalsIgnoreCase(dataType)
								  ||"TIMEZ".equalsIgnoreCase(dataType)){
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
							//logger.info(Thread.currentThread().getId()+":"+tableName+",提交批次:"+submit_batch);
							submit_batch++;
							target_pst.executeBatch();
							targetConn.commit();
							logger.info(tableFile+":>"+Thread.currentThread().getId()+":"+tableName+"提交"+submit_num * submit_batch+"成功!");
						}
					} catch (SQLException e) {
						totalCount=totalCount-submit_num;
						e.getNextException().printStackTrace();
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
					target_pst.executeBatch();
					targetConn.commit();
					logger.info(tableFile+":>"+tableName+"提交"+(commitCount%submit_num)+"成功!");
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
			//TableTaskManager.updateTableTargetCount(table.getTableId(),totalCount);
			try {
				countTableData( targetConn, targetDef.getDataBase(), table.getTableName());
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
	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void countTableData(Connection targetConn,String datatype,String tableName)throws SQLException {
		

		// 清除目标：1清除；2不清除
			Statement target_create = targetConn.createStatement();
			//查询表是否存在，存在则执行清除，否则跳过
			java.sql.ResultSet rs =null;
			    
			if("GREENPLUM".equals(datatype)) {
				String sql = "SELECT count(*) NUM FROM "+this.task.getAttribute4()+"."+tableName.toLowerCase();
				logger.info("统计数据入库数据量:" + sql);
				rs = target_create.executeQuery(sql);
				if(rs!=null&&rs.next()){
					Long totalCount = rs.getLong(1);
					TableTaskManager.updateTableTargetCountByTableId(table.getTableId(),totalCount);	
					logger.info(tableFile+":>"+tableName+",入库数据量:" + totalCount);
				}
			}else {
				//Postgresq
				String sql = "SELECT count(*) NUM FROM \""+this.task.getAttribute4()+"\""+tableName+"\"";
				logger.info("统计数据入库数据量:" + sql);

				rs = target_create.executeQuery(sql);
				if(rs!=null&&rs.next()){
					Long totalCount = rs.getLong(1);
					TableTaskManager.updateTableTargetCountByTableId(table.getTableId(),totalCount);	
					logger.info(tableFile+":>"+tableName+",入库数据量:" + totalCount);
				}
			}
			
			rs.close();
			target_create.close();
	
	}	
}
