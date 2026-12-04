/**
 * 
 */
package com.zhhr.service.imp;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Resource;

import oracle.sql.ARRAY;
import oracle.sql.Datum;
import oracle.sql.STRUCT;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import com.core.utils.ConnectionBroker;
import com.core.utils.FileUtils;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.service.ExportFileService;
import com.zhhr.util.ZipStrUtil;
import com.zhhr.vo.ExportFIleBean;

/**
 * @author lgw
 * @date 2017-3-1 下午02:18:34
 */
@Service("exportFileService")
public class ExportFileServiceImpl implements ExportFileService {

	private Logger logger = Logger.getLogger(ExportFileServiceImpl.class);
	private long commitFreq= 50000L;
	@Resource
	private ParametersMapper parameterMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	@Resource
	private ScanResultsMapper scanResultsMapper;
	/** 
	 * 文件导出
	 */
	@Override
	public int exportFile(ExportFIleBean exportFileBean) {
		Connection conn = null;
		int tablesLength = 0; //记录多少个表
		String filePath = exportFileBean.getFilePath().trim();
		File file = new File(filePath);
		if( !file.exists()){
			return -1; // 文件路径不存在
		}else{
			String endfile = filePath.substring(filePath.length() - 1,
					filePath.length());

			if (!("/".equals(endfile))) {
				filePath = filePath+"/";
			} 
		}
		String issecret = exportFileBean.getIssecret();//是否加密
		String ispaic = exportFileBean.getIspaic(); //是否排除已配置的脱敏表
		String ownerName = exportFileBean.getUserNames(); //获取表用户
		String sourceTargetId = exportFileBean.getSourceTargetId(); //获取当前源id
		String tabs = exportFileBean.getTabs(); //获取需要导出的表
		String fileSeparator = exportFileBean.getFileSeparator(); //获取字段分隔符
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);
		//获取系统参数
		List<Map<String,String>> parameterList = parameterMapper.selectParameter();
		String ZIP_CSV_DELIMITER = ""; //加密分隔符
		String FILE_CHARACTER = ""; //字符编码
		String ARRAY_DELIMITER = ""; //用户定义的集合分割符
		String STRUCT_DELIMITER = ""; //用户定义的对象分隔符
		String PARTITON_SPLIT_COUNT = ""; //Gbase数据库分页数
		String CRLF = "";//回车换行符
		String BLOBCHARSETNAME = "";//blob字符集
		for (Map<String, String> map2 : parameterList) {
			if(map2.get("code").equals("ZIP_CSV_DELIMITER")){
				ZIP_CSV_DELIMITER = map2.get("value");
			}else if(map2.get("code").equals("FILE_CHARACTER")){
				FILE_CHARACTER = map2.get("value");
			}else if(map2.get("code").equals("ARRAY_DELIMITER")){
				ARRAY_DELIMITER = map2.get("value");
			}else if(map2.get("code").equals("STRUCT_DELIMITER")){
				STRUCT_DELIMITER = map2.get("value");
			}else if(map2.get("code").equals("PARTITON_SPLIT_COUNT")){
				PARTITON_SPLIT_COUNT = map2.get("value");
			}else if(map2.get("code").equals("CRLF")){
				CRLF = map2.get("value");
			}else if(map2.get("code").equals("BLOBCHARSETNAME")){
				BLOBCHARSETNAME = map2.get("value");
			}
		}
		//获取数据库类型
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
		String dataBase = sourceTargetDef.getDataBase();
		//获取已配置的脱敏表
		List<Map<String,String>> tableList = scanResultsMapper.selectScanedTable(sourceTargetId);
		Map<String,String> tableMap = new HashMap<String,String>();
		if(tableList != null && tableList.size()>0){
			for(Map<String,String> tabmap :tableList){
				tableMap.put(tabmap.get("tableName"), tabmap.get("tableName"));
			}
		}
		ConnectionBroker ConnectionBroker = new ConnectionBroker();
		try {
			conn = ConnectionBroker.makeConnection(sourceTargetId, "");
			String[] tableNames =tabs.split(","); 
			boolean flag = false;
			String errorLog = "导出失败的表: ";
			String msg = "";
			for (String tableName : tableNames) {
				if("Y".equals(ispaic) && tableList != null && tableList.size()>0){ //Y 排除已配置的脱敏表 N 不排除已配置的脱敏表
					if(tableMap != null && tableMap.get(tableName) != null && !(tableMap.get(tableName).trim().equals(""))){
						logger.info("ExportFileServiceImpl.java: exportFile() 表名[" +tableName+"]已经配置脱敏无需导出");
					}else{
						tablesLength++;
						File file1 = new File(filePath+tableName+".hr.EOK");
						if(file1.exists()){
							logger.info("ExportFileServiceImpl.java: exportFile()第"+tablesLength+"个表"+tableName+"已经导出成功无需导出！！");
							continue;
						}else{

						 	Map  resMap = null;
						 	logger.info("[ExportFileServiceImpl.java]: exportFile()["+tableName+"]开始导出文件！！");
							if("GBASE".equals(dataBase)){
								resMap = handleGeneralDataTypesGbase(conn,filePath,dataBase,PARTITON_SPLIT_COUNT,ownerName,tableName,issecret,fileSeparator,ZIP_CSV_DELIMITER,FILE_CHARACTER,ARRAY_DELIMITER,STRUCT_DELIMITER,CRLF,BLOBCHARSETNAME);
								msg = (String) resMap.get("retMsg");
							}else{
								resMap = handleGeneralDataTypes(conn,filePath,dataBase,ownerName,tableName,issecret,fileSeparator,ZIP_CSV_DELIMITER,FILE_CHARACTER,ARRAY_DELIMITER,STRUCT_DELIMITER,CRLF,BLOBCHARSETNAME);	
								msg = (String) resMap.get("retMsg");
							}
							logger.info("[ExportFileServiceImpl.java]: exportFile()["+tableName+"]导出文件结束！！");
						}
					}
				}else{
					tablesLength++;
					File file1 = new File(filePath+tableName+".hr.EOK");
					if(file1.exists()){
						logger.info("ExportFileServiceImpl.java: exportFile()第"+tablesLength+"个表"+tableName+"已经导出成功无需导出！！");
						continue;
					}else{

					 	Map  resMap = null;
					 	logger.info("[ExportFileServiceImpl.java]: exportFile()["+tableName+"]开始导出文件！！");
						if("GBASE".equals(dataBase)){
							resMap = handleGeneralDataTypesGbase(conn,filePath,dataBase,PARTITON_SPLIT_COUNT,ownerName,tableName,issecret,fileSeparator,ZIP_CSV_DELIMITER,FILE_CHARACTER,ARRAY_DELIMITER,STRUCT_DELIMITER,CRLF,BLOBCHARSETNAME);
							msg = (String) resMap.get("retMsg");
						}else{
							resMap = handleGeneralDataTypes(conn,filePath,dataBase,ownerName,tableName,issecret,fileSeparator,ZIP_CSV_DELIMITER,FILE_CHARACTER,ARRAY_DELIMITER,STRUCT_DELIMITER,CRLF,BLOBCHARSETNAME);	
							msg = (String) resMap.get("retMsg");
						}
						logger.info("[ExportFileServiceImpl.java]: exportFile()["+tableName+"]导出文件结束！！");
					}
				}
				if(msg.equals("error")){
					errorLog += "[ "+tableName+" ]";
					flag = true;
				}
			}
			if(flag){
				logger.info("[ExportFileServiceImpl.java]: exportFile() 导出文件失败！！! "+errorLog);
				return 0;
			}else{
				logger.info("[ExportFileServiceImpl.java]: exportFile()>>>>>>>>>>>>>>>>>>导出文件成功！！! ");
				return 1;
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.info("[ExportFileServiceImpl.java]: exportFile()导出文件异常！！!"+e.getMessage());
			return 0;
		} finally{
				try {
					if(conn != null){
					   conn.close();
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
		}
	}
	/**
	 * 查询数据库生成文件
	 * @author lgw
	 * @date 2017-3-2 上午09:14:14
	 * @param conn 源库连接
	 * @param filePath 文件目录
	 * @param dataBase 数据库类型
	 * @param ownerName 表用户
	 * @param tableName 表名
	 * @param issecret  N不加密;Y加密
	 * @param fileSeparator  文件分隔符
	 * @param ZIP_CSV_DELIMITER  加密行分隔符
	 * @param FILE_CHARACTER   文件字符集
	 * @param ARRAY_DELIMITER  用户定义的集合分隔符
	 * @param STRUCT_DELIMITER  用户定义的对象分隔符
	 * @param CRLF  回车换行符
	 * @param BLOBCHARSETNAME  blob字符集
	 * @return
	 * @Map
	 */
	private Map handleGeneralDataTypes(Connection conn, String filePath,String dataBase,String ownerName,String tableName,
			String issecret, String fileSeparator, String ZIP_CSV_DELIMITER,
			String FILE_CHARACTER, String ARRAY_DELIMITER,
			String STRUCT_DELIMITER, String CRLF, String BLOBCHARSETNAME) {
		    Map<String,String> resMap = new HashMap<String,String>();
			Statement stmt = null;
			ResultSet rst = null;
			ResultSetMetaData rsmd = null;
			Blob blob = null;
			Clob clob = null;
			BigDecimal lValue = null;
			Timestamp _ts_value = null;
			String strValue = null;
			Double DValue = null;
			Long LValue = null;
			InputStream inputStrm = null;
			InputStream isReader = null;
			Reader reader = null;
			Matcher matcher = null;
			Pattern patrn = null;
			String columnName = null;
			String typeName = null;
			String error = null;
			int counter = 0;
			int colDataType = 0;
			long totalCounter = 0L;
			long statsChkingCountr = 0L;
			OutputStreamWriter outStream = null;
			String sql = "";
			FileOutputStream fos = null;
			String cols = "";
			try {
				String filepath = filePath+tableName+".hr";
				String filepath1 = filePath+tableName+".hr.EOK";
				if("ORACLE".equals(dataBase)){
					cols = getColumnsByTabName(ownerName,tableName,conn);
				}
				if("ORACLE".equals(dataBase) || "DB2".equals(dataBase)){
					ownerName = "\""+ownerName+"\"";
					tableName = "\""+tableName+"\"";
				}
				if("ORACLE".equals(dataBase)){
					sql = "select "+cols+" from "+ownerName+"."+tableName;
				}else{
					sql = "select * from "+ownerName+"."+tableName;
				}
				stmt = conn.createStatement();
				rst = stmt.executeQuery(sql);
				rsmd = rst.getMetaData();
				int columnCount = rsmd.getColumnCount();
				
				String strValues ="";
				fos = new  FileOutputStream (filepath);
			    outStream = new OutputStreamWriter(fos,FILE_CHARACTER);
			    Long startTime = System.currentTimeMillis();
			    String tLineStr="";
			    
				StringBuffer textBuf = new StringBuffer();//写入数据
				for (int count = 1; count <= columnCount; count++) {
					columnName = rsmd.getColumnName(count);
					if(columnCount==count){//如果是最后一行就不加 fileSeparator 文件分隔符
						textBuf.append(columnName);
					}else{
						textBuf.append(columnName).append( fileSeparator);
					}
				}
				 if("N".equals(issecret)){//N不加密
					     textBuf.append(System.getProperty("line.separator"));
						 outStream.write(textBuf.toString());
						 outStream.flush();//释放IO写入硬盘
						 textBuf.setLength(0);
				 } else if("Y".equals(issecret)){ //Y加密
					 outStream.write(ZipStrUtil.zip(textBuf.toString())+System.getProperty("line.separator")+ZIP_CSV_DELIMITER+System.getProperty("line.separator"));
					 outStream.flush();//释放IO写入硬盘
					 textBuf.setLength(0);
				 }
				 if("N".equals(issecret)){//N不加密
					 while ((rst != null) && (rst.next())) {
							++counter;//50000条一提交
						//	++commitCount;//总条数
							tLineStr = "";
							for (int m=1; m <= columnCount; m++) {
								colDataType = rsmd.getColumnType(m);//获取指定列的 SQL 类型。
								columnName = rsmd.getColumnName(m); //获取指定列的名称。
								typeName = rsmd.getColumnTypeName(m);
								if ((colDataType == 2) || (colDataType == 3)
										|| (colDataType == 4) || (colDataType == 5)
										|| (colDataType == -5) || (colDataType == -6)
										|| (colDataType == 7) || (colDataType == 6)
										|| (colDataType == -7) || (colDataType == 8)
										|| (colDataType == 100) || (colDataType == 101)
										|| (colDataType == 1111 && typeName.equals("DECFLOAT"))) {
									 if ("SQL".equals(dataBase))
						              {
						                  if (rst.wasNull()){
						                	  tLineStr = tLineStr + fileSeparator;
						                  }else if(colDataType == -5){
						                	  LValue = rst.getLong(m);
						                	  tLineStr = tLineStr + LValue + fileSeparator;
						                  }
						                  else {
						                	  DValue = Double.valueOf(rst.getDouble(m));
						                	  tLineStr = tLineStr + DValue.doubleValue() + fileSeparator;
						                  }
						              }else{
											if ((("ORACLE".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 100)) || (("MYSQL".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 7)) || (("SQL".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 8)))
						              	   {
						              	           double doubleVal = rst.getDouble(m);
						              	            if (rst.wasNull())
						              	            {
						              	            	 tLineStr = tLineStr + fileSeparator;
						              	            }
						              	              else
						              	              {
						              	            	tLineStr = tLineStr +doubleVal + fileSeparator;
						              	              }
						              	     }else if (("SYBASE_ASA".equals(dataBase)) && (colDataType == -7)) {
						              	             lValue = rst.getBigDecimal(m);
						              	            if (rst.wasNull())
						              	            	tLineStr = tLineStr + fileSeparator;
						              	             else {
						              	            	tLineStr = tLineStr +lValue.intValue() + fileSeparator; 
						              	             }
						              	     }else{
						              	             lValue = rst.getBigDecimal(m);
						              	            if (rst.wasNull())
						              	            	tLineStr = tLineStr + fileSeparator;
						              	             else
						              	            	tLineStr = tLineStr +lValue + fileSeparator; 
						              	            
						              	     }
						             }
								} else if ((colDataType == 93) || (colDataType == 91) || (colDataType == -101) || (colDataType == -102)) {
									if (("ORACLE".equals(dataBase)) && (colDataType == -102) && ("TIMESTAMPLTZ".equalsIgnoreCase(typeName))) {
										//TIMESTPLTZ 类型在取日期类型的值时需要设置Time Zone
										((oracle.jdbc.OracleConnection) conn).setSessionTimeZone(TimeZone.getDefault().getID());  
										_ts_value = rst.getTimestamp(m);
										if (rst.wasNull()){
											tLineStr = tLineStr + fileSeparator;
										}else{
											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//定义格式，不显示毫秒
											    String str = df.format(_ts_value);
											tLineStr = tLineStr +str + fileSeparator; 
										}
									} else if ("DATE".equalsIgnoreCase(rsmd.getColumnTypeName(m))){
										_ts_value = rst.getTimestamp(m);
										if (rst.wasNull()){
											tLineStr = tLineStr + fileSeparator;
										}else{
											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");//定义格式，不显示毫秒
											 String str = df.format(_ts_value);
											tLineStr = tLineStr +str + fileSeparator; 
										}
									}else {
										_ts_value = rst.getTimestamp(m);
										if (rst.wasNull()){
											tLineStr = tLineStr + fileSeparator;
										}
										else{
											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//定义格式，不显示毫秒
											    String str = df.format(_ts_value);
											tLineStr = tLineStr +str + fileSeparator;
										}
									}
								} else {
									byte[] b;
									if ((colDataType == 12) || (colDataType == 1)
											|| (colDataType == -15) || (colDataType == -16)
											|| (colDataType == -9) || (colDataType == -1)) {
										if (("SQL".equals(dataBase)) && ("ORACLE".equals(dataBase)) && (rsmd.getPrecision(m) > 2000) && (colDataType == -9)) {
											b = rst.getBytes(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else {
												tLineStr = tLineStr +b + fileSeparator; 
											}
										} 
										else if (("SQL".equals(dataBase))&& ("ORACLE".equals(dataBase))&& (rsmd.getPrecision(m) > 4000)&& (colDataType == 12)) {
											isReader = rst.getAsciiStream(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else {
												tLineStr = tLineStr + "" + fileSeparator; 
											}
										} else if ("TERADATA".equals(dataBase)) {
											strValue = rst.getString(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else
												tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
										} else {
											strValue = rst.getString(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else
												tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
										}
									} else if (colDataType == 2002) {
										STRUCT array1 = (STRUCT)rst.getObject(m);//用户定义的对象
										if (null!=array1) {
											StringBuffer strBuf = new StringBuffer();
											   if(null!=array1){
												   Object obj[] = array1.getAttributes();
												   int objLength = obj.length;
												    if(objLength>=1){
												    	for(int j=0;j<objLength;j++){
												    		strBuf.append(obj[j].toString()).append(STRUCT_DELIMITER);
												    	}
												    	}
											   }
											   tLineStr = tLineStr + strBuf.substring(0,strBuf.length()-STRUCT_DELIMITER.length())+fileSeparator;
										} else {
											tLineStr = tLineStr + fileSeparator;
										}
										
									} else if (colDataType == 2003) {
										 ARRAY array1 = (ARRAY)rst.getObject(m);//用户定义的集合
											if (null!=array1) {
												StringBuffer arrayBuf = new StringBuffer();
												StringBuffer structBuf = new StringBuffer();
												
												   if(null!=array1){
													   Datum[] dtm = array1.getOracleArray();
													   for (int i = 0; i < dtm.length; i++) {
													    STRUCT st = (STRUCT) dtm[i];//用户定义的对象
													    Object obj[] = st.getAttributes();
													    int objLength = obj.length;
													    if(objLength>=1){
													    	for(int j=0;j<objLength;j++){
													    		structBuf.append(obj[j].toString()).append(STRUCT_DELIMITER);
													    	}
													    	}
													    		arrayBuf.append(structBuf.substring(0,structBuf.length()-1)).append(ARRAY_DELIMITER);
													    		structBuf.setLength(0);
													    }
													   }   
												   tLineStr = tLineStr + arrayBuf.substring(0,arrayBuf.length()-ARRAY_DELIMITER.length()	)+fileSeparator;
											} else {
												tLineStr = tLineStr + fileSeparator;
											}
										}else if (colDataType == 2004) {
											blob = rst.getBlob(m);
											if (rst.wasNull()) {
												tLineStr = tLineStr + fileSeparator;
											} else {
												tLineStr = tLineStr + new String(blob.getBytes((long)1,(int)blob.length()),BLOBCHARSETNAME).replaceAll("\r|\n",CRLF) + fileSeparator; 
											}
											
									}else if (colDataType == 2005) {
										clob = rst.getClob(m);
										if (rst.wasNull()) {
											tLineStr = tLineStr + fileSeparator;
										} else {
											if(null!=clob && clob.length()>=1){
												tLineStr = tLineStr + getStringByClob(clob).replaceAll("\r|\n",CRLF) + fileSeparator;	
											}else{
												tLineStr = tLineStr +" "+ fileSeparator;
											}
											 
										}
									} else if ((colDataType == -4) || (colDataType == -2)) {
										if (("SQL".equals(dataBase)) || ("DB2".equals(dataBase)) || ("SYBASE".equals(dataBase)) || ("MYSQL".equals(dataBase))) {
											b = rst.getBytes(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else
												tLineStr = tLineStr +new String( b ,"UTF-8").replaceAll("\r|\n",CRLF) + fileSeparator; 
									 	} else if(("ORACLE".equals(dataBase))){
												inputStrm = rst.getBinaryStream(m);
												if (rst.wasNull()) {
													tLineStr = tLineStr + fileSeparator;
												} else {
													tLineStr = tLineStr + getStringByIs(inputStrm) + fileSeparator; 
												}
										}else {
											blob = rst.getBlob(m);

											if (rst.wasNull()) {
												tLineStr = tLineStr + fileSeparator;
											} else {
												tLineStr = tLineStr +"" + fileSeparator; 
											}
										}
									} else if (colDataType == -3) {
										InputStream inputStream = rst
												.getBinaryStream(m);
										if (rst.wasNull())
											tLineStr = tLineStr + fileSeparator;
										else {
											tLineStr = tLineStr +"" + fileSeparator; 
										}
									} else if (colDataType == -1) {
										if ("SQL".equals(dataBase)) {
											clob = rst.getClob(m);
											if (rst.wasNull()) {
												tLineStr = tLineStr + fileSeparator;
											} else {
												tLineStr = tLineStr +clob + fileSeparator; 
											}
										} else {
											isReader = rst.getAsciiStream(m);

											if (rst.wasNull()) {
												tLineStr = tLineStr + fileSeparator;
											} else {
												if ((isReader != null)
														&& (isReader.available() < 1000)) {
													StringBuffer strBuffer = new StringBuffer();
													int characterRead = isReader.read();

													while (characterRead != -1) {
														strBuffer
																.append((char) characterRead);
														characterRead = isReader.read();
													}
													tLineStr = tLineStr +strBuffer.toString() + fileSeparator; 
													
												} else {
													tLineStr = tLineStr +"" + fileSeparator; 
												}
											}
											if (reader != null) {
												reader.close();
											}
											reader = null;
										}
									} else if (("DB2".equals(dataBase))
											&& (colDataType == 1111)) {
										b = rst.getBytes(m);
										if (rst.wasNull())
											tLineStr = tLineStr + fileSeparator;
										else
											tLineStr = tLineStr +b + fileSeparator; 
									} else {
										strValue = rst.getString(m);
										if (rst.wasNull())
											tLineStr = tLineStr + fileSeparator;
										else {
											tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
										}
									}
								}
							}
							if(tLineStr.length()>=1){
								tLineStr = tLineStr.substring(0, tLineStr.length()-fileSeparator.length());
							}
							textBuf.append(tLineStr.toString()).append(System.getProperty("line.separator"));
							if (counter == this.commitFreq) {//每50000条写入一次
								outStream.write(textBuf.toString());
								textBuf.setLength(0);
								 outStream.flush();//释放IO写入硬盘
								counter = 0;
							}
							totalCounter += 1L;
						}
				 }else{//Y加密
					 while ((rst != null) && (rst.next())) {
							++counter;//50000条一提交
						//	++commitCount;//总条数
							tLineStr = "";
							for (int m=1; m <= columnCount; m++) {
								colDataType = rsmd.getColumnType(m);//获取指定列的 SQL 类型。
								columnName = rsmd.getColumnName(m); //获取指定列的名称。
								typeName = rsmd.getColumnTypeName(m);
								if ((colDataType == 2) || (colDataType == 3)
										|| (colDataType == 4) || (colDataType == 5)
										|| (colDataType == -5) || (colDataType == -6)
										|| (colDataType == 7) || (colDataType == 6)
										|| (colDataType == -7) || (colDataType == 8)
										|| (colDataType == 100) || (colDataType == 101)
										|| (colDataType == 1111 && typeName.equals("DECFLOAT"))) {
									 if ("SQL".equals(dataBase))
						              {
						                  if (rst.wasNull()){
						                	  tLineStr = tLineStr + fileSeparator;
						                  }else if(colDataType == -5){
						                	  LValue = rst.getLong(m);
						                	  tLineStr = tLineStr + LValue + fileSeparator;
						                  }
						                  else {
						                	  DValue = Double.valueOf(rst.getDouble(m));
						                	  tLineStr = tLineStr + DValue.doubleValue() + fileSeparator;
						                  }
						              }else{
											if ((("ORACLE".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 100)) || (("MYSQL".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 7)) || (("SQL".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 8)))
						              	   {
						              	           double doubleVal = rst.getDouble(m);
						              	            if (rst.wasNull())
						              	            {
						              	            	 tLineStr = tLineStr + fileSeparator;
						              	            }
						              	              else
						              	              {
						              	            	tLineStr = tLineStr +doubleVal + fileSeparator;
						              	              }
						              	     }else if (("SYBASE_ASA".equals(dataBase)) && (colDataType == -7)) {
						              	             lValue = rst.getBigDecimal(m);
						              	            if (rst.wasNull())
						              	            	tLineStr = tLineStr + fileSeparator;
						              	             else {
						              	            	tLineStr = tLineStr +lValue.intValue() + fileSeparator; 
						              	             }
						              	     }else{
						              	             lValue = rst.getBigDecimal(m);
						              	            if (rst.wasNull())
						              	            	tLineStr = tLineStr + fileSeparator;
						              	             else
						              	            	tLineStr = tLineStr +lValue + fileSeparator; 
						              	            
						              	     }
						             }
								} else if ((colDataType == 93) || (colDataType == 91) || (colDataType == -101) || (colDataType == -102)) {
									if (("ORACLE".equals(dataBase)) && (colDataType == -102) && ("TIMESTAMPLTZ".equalsIgnoreCase(typeName))) {
										//TIMESTPLTZ 类型在取日期类型的值时需要设置Time Zone
										((oracle.jdbc.OracleConnection) conn).setSessionTimeZone(TimeZone.getDefault().getID());  
										_ts_value = rst.getTimestamp(m);
										if (rst.wasNull()){
											tLineStr = tLineStr + fileSeparator;
										}else{
											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//定义格式，不显示毫秒
											    String str = df.format(_ts_value);
											tLineStr = tLineStr +str + fileSeparator; 
										}
									} else if ("DATE".equalsIgnoreCase(rsmd.getColumnTypeName(m))){
										_ts_value = rst.getTimestamp(m);
										if (rst.wasNull()){
											tLineStr = tLineStr + fileSeparator;
										}else{
											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");//定义格式，不显示毫秒
											 String str = df.format(_ts_value);
											tLineStr = tLineStr +str + fileSeparator; 
										}
									}else {
										_ts_value = rst.getTimestamp(m);
										if (rst.wasNull()){
											tLineStr = tLineStr + fileSeparator;
										}
										else{
											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//定义格式，不显示毫秒
											    String str = df.format(_ts_value);
											tLineStr = tLineStr +str + fileSeparator;
										}
									}
								} else {
									byte[] b;
									if ((colDataType == 12) || (colDataType == 1)
											|| (colDataType == -15) || (colDataType == -16)
											|| (colDataType == -9) || (colDataType == -1)) {
										if (("SQL".equals(dataBase)) && ("ORACLE".equals(dataBase)) && (rsmd.getPrecision(m) > 2000) && (colDataType == -9)) {
											b = rst.getBytes(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else {
												tLineStr = tLineStr +b + fileSeparator; 
											}
										} 
										else if (("SQL".equals(dataBase))&& ("ORACLE".equals(dataBase))&& (rsmd.getPrecision(m) > 4000)&& (colDataType == 12)) {
											isReader = rst.getAsciiStream(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else {
												tLineStr = tLineStr + "" + fileSeparator; 
											}
										} else if ("TERADATA".equals(dataBase)) {
											strValue = rst.getString(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else
												tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
										} else {
											strValue = rst.getString(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else
												tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
										}
									} else if (colDataType == 2002) {
										STRUCT array1 = (STRUCT)rst.getObject(m);//用户定义的对象
										if (null!=array1) {
											StringBuffer strBuf = new StringBuffer();
											   if(null!=array1){
												   Object obj[] = array1.getAttributes();
												   int objLength = obj.length;
												    if(objLength>=1){
												    	for(int j=0;j<objLength;j++){
												    		strBuf.append(obj[j].toString()).append(STRUCT_DELIMITER);
												    	}
												    	}
											   }
											   tLineStr = tLineStr + strBuf.substring(0,strBuf.length()-STRUCT_DELIMITER.length())+fileSeparator;
										} else {
											tLineStr = tLineStr + fileSeparator;
										}
										
									} else if (colDataType == 2003) {
										 ARRAY array1 = (ARRAY)rst.getObject(m);//用户定义的集合
											if (null!=array1) {
												StringBuffer arrayBuf = new StringBuffer();
												StringBuffer structBuf = new StringBuffer();
												
												   if(null!=array1){
													   Datum[] dtm = array1.getOracleArray();
													   for (int i = 0; i < dtm.length; i++) {
													    STRUCT st = (STRUCT) dtm[i];//用户定义的对象
													    Object obj[] = st.getAttributes();
													    int objLength = obj.length;
													    if(objLength>=1){
													    	for(int j=0;j<objLength;j++){
													    		structBuf.append(obj[j].toString()).append(STRUCT_DELIMITER);
													    	}
													    	}
													    		arrayBuf.append(structBuf.substring(0,structBuf.length()-1)).append(ARRAY_DELIMITER);
													    		structBuf.setLength(0);
													    }
													   }   
												   tLineStr = tLineStr + arrayBuf.substring(0,arrayBuf.length()-ARRAY_DELIMITER.length()	)+fileSeparator;
											} else {
												tLineStr = tLineStr + fileSeparator;
											}
										}else if (colDataType == 2004) {
											blob = rst.getBlob(m);
											if (rst.wasNull()) {
												tLineStr = tLineStr + fileSeparator;
											} else {
												tLineStr = tLineStr + new String(blob.getBytes((long)1,(int)blob.length()),BLOBCHARSETNAME).replaceAll("\r|\n",CRLF) + fileSeparator; 
											}
											
									}else if (colDataType == 2005) {
										clob = rst.getClob(m);
										if (rst.wasNull()) {
											tLineStr = tLineStr + fileSeparator;
										} else {
											if(null!=clob && clob.length()>=1){
												tLineStr = tLineStr + getStringByClob(clob).replaceAll("\r|\n",CRLF) + fileSeparator;	
											}else{
												tLineStr = tLineStr +" "+ fileSeparator;
											}
											 
										}
									} else if ((colDataType == -4) || (colDataType == -2)) {
										if (("SQL".equals(dataBase)) || ("DB2".equals(dataBase)) || ("SYBASE".equals(dataBase))  || ("MYSQL".equals(dataBase))) {
											b = rst.getBytes(m);
											if (rst.wasNull())
												tLineStr = tLineStr + fileSeparator;
											else
												tLineStr = tLineStr +new String( b ,"UTF-8").replaceAll("\r|\n",CRLF) + fileSeparator; 
										} else if(("ORACLE".equals(dataBase))){
												inputStrm = rst.getBinaryStream(m);
												if (rst.wasNull()) {
													tLineStr = tLineStr + fileSeparator;
												} else {
													tLineStr = tLineStr + getStringByIs(inputStrm) + fileSeparator; 
												}
										}else {
											blob = rst.getBlob(m);

											if (rst.wasNull()) {
												tLineStr = tLineStr + fileSeparator;
											} else {
												tLineStr = tLineStr +"" + fileSeparator; 
											}
										}
									} else if (colDataType == -3) {
										InputStream inputStream = rst
												.getBinaryStream(m);
										if (rst.wasNull())
											tLineStr = tLineStr + fileSeparator;
										else {
											tLineStr = tLineStr +"" + fileSeparator; 
										}
									} else if (colDataType == -1) {
										if ("SQL".equals(dataBase)) {
											clob = rst.getClob(m);
											if (rst.wasNull()) {
												tLineStr = tLineStr + fileSeparator;
											} else {
												tLineStr = tLineStr +clob + fileSeparator; 
											}
										} else {
											isReader = rst.getAsciiStream(m);

											if (rst.wasNull()) {
												tLineStr = tLineStr + fileSeparator;
											} else {
												if ((isReader != null)
														&& (isReader.available() < 1000)) {
													StringBuffer strBuffer = new StringBuffer();
													int characterRead = isReader.read();

													while (characterRead != -1) {
														strBuffer
																.append((char) characterRead);
														characterRead = isReader.read();
													}
													tLineStr = tLineStr +strBuffer.toString() + fileSeparator; 
													
												} else {
													tLineStr = tLineStr +"" + fileSeparator; 
												}
											}
											if (reader != null) {
												reader.close();
											}
											reader = null;
										}
									} else if (("DB2".equals(dataBase))
											&& (colDataType == 1111)) {
										b = rst.getBytes(m);
										if (rst.wasNull())
											tLineStr = tLineStr + fileSeparator;
										else
											tLineStr = tLineStr +b + fileSeparator; 
									} else {
										strValue = rst.getString(m);
										if (rst.wasNull())
											tLineStr = tLineStr + fileSeparator;
										else {
											tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
										}
									}
								}
							}
							if(tLineStr.length()>=1){
								tLineStr = tLineStr.substring(0, tLineStr.length()-fileSeparator.length());
							}
							textBuf.append(ZipStrUtil.zip(tLineStr.toString())).append(ZIP_CSV_DELIMITER).append(System.getProperty("line.separator"));
							
							if (counter == this.commitFreq) {//每50000条写入一次
								outStream.write(textBuf.toString());
								textBuf.setLength(0);
								 outStream.flush();//释放IO写入硬盘
								counter = 0;
							} 
							totalCounter += 1L;
						}
				 
					 
				 }
				 if (counter >=1) {//50000条取模的条数
	  			     outStream.write(textBuf.toString());
	  			     textBuf.setLength(0);
	  				 outStream.flush();//清除IO
	  			}
					if (outStream != null) {
				          outStream.flush();
				          outStream.close();
				    }
				 resMap.put("retCode","0000");
				 resMap.put("retMsg","success");
				 resMap.put("totalCounter",String.valueOf(totalCounter));
				 Long endTime = System.currentTimeMillis();
				 fos = new  FileOutputStream (filepath1);
			} catch (Exception e) {
				logger.info("ExportFileServiceImpl.java: handleGeneralDataTypes()生成文件异常! ! !"+e.getMessage());
				resMap.put("totalCounter",String.valueOf(totalCounter));
				totalCounter = -1;
				resMap.put("retCode","9999");
				resMap.put("retMsg","error");
				return resMap;
			}finally {
				matcher = null;
				patrn = null;
				rsmd = null;
				blob = null;
				clob = null;
				inputStrm = null;
				lValue = null;
				isReader = null;
				reader = null;
				strValue = null;
				error = null;
				columnName = null;
				try {
					if (null !=outStream)
				        outStream.close();
					if (null !=fos)
						fos.close();
					if(null != stmt)
					   stmt.close();
					if(null != rst)
					   rst.close();
				} catch (Exception e2) {
					e2.printStackTrace();
				}
			}
		return resMap;
	}
	/**
	 * @author lgw
	 * @date 2017-3-2 上午09:14:11
	 * @param conn  源库连接
	 * @param filePath 文件目录
	 * @param dataBase 数据库类型
	 * @param PARTITON_SPLIT_COUNT  分页数
	 * @param ownerName  表用户
	 * @param tableName  表名
	 * @param issecret   N不加密;Y加密
	 * @param fileSeparator   文件分隔符
	 * @param ZIP_CSV_DELIMITER  加密行分隔符
	 * @param FILE_CHARACTER   文件字符集
	 * @param ARRAY_DELIMITER  用户定义的集合分隔符
	 * @param STRUCT_DELIMITER  用户定义的对象分隔符
	 * @param CRLF  回车换行符
	 * @param BLOBCHARSETNAME  blob字符集
	 * @return
	 * @Map
	 */
	private Map handleGeneralDataTypesGbase(Connection conn,String filePath,String dataBase,
			String PARTITON_SPLIT_COUNT, String ownerName, String tableName,
			String issecret, String fileSeparator, String ZIP_CSV_DELIMITER,
			String FILE_CHARACTER, String ARRAY_DELIMITER,
			String STRUCT_DELIMITER, String CRLF, String BLOBCHARSETNAME) {
		
		Map<String,String> resMap = new HashMap<String,String>();
		Statement stmt = null;
		ResultSet rst = null;
		ResultSetMetaData rsmd = null;
		Blob blob = null;
		Clob clob = null;
		BigDecimal lValue = null;
		Timestamp _ts_value = null;
		String strValue = null;
		Double DValue = null;
		InputStream inputStrm = null;
		InputStream isReader = null;
		Reader reader = null;
		Matcher matcher = null;
		Pattern patrn = null;
		String columnName = null;
		String typeName = null;
		String error = null;
		int counter = 0;
		int colDataType = 0;
		long totalCounter = 0L;
		long statsChkingCountr = 0L;
		 OutputStreamWriter outStream = null;
		 FileOutputStream fos = null;
		try {
			String sql = "select * from "+ownerName+"."+tableName;
			stmt = conn.createStatement();
			rst = stmt.executeQuery(sql);
			rsmd = rst.getMetaData();
			int columnCount = rsmd.getColumnCount();
			String strValues ="";
			fos = new  FileOutputStream (filePath+tableName+".hr");
		    outStream = new OutputStreamWriter(fos,FILE_CHARACTER);
		    Long startTime = System.currentTimeMillis();
		    String tLineStr="";
		    
			StringBuffer textBuf = new StringBuffer();//写入数据
			/*	
			 * gbase不要列名
			 * 	for (int count = 1; count <= columnCount; count++) {
					columnName = rsmd.getColumnName(count);
					if(columnCount==count){//如果是最后一行就不加 fileSeparator 文件分隔符
						textBuf.append(columnName);
					}else{
						textBuf.append(columnName).append( fileSeparator);
					}
				}
				if("N".equals(issecret)){//N不加密
				     textBuf.append(System.getProperty("line.separator"));
					 outStream.write(textBuf.toString());
					 outStream.flush();//释放IO写入硬盘
					 textBuf.setLength(0);
				 } else if("Y".equals(issecret)){ //Y加密
					 outStream.write(ZipStrUtil.zip(textBuf.toString())+System.getProperty("line.separator")+ZIP_CSV_DELIMITER+System.getProperty("line.separator"));
					 outStream.flush();//释放IO写入硬盘
					 textBuf.setLength(0);
				 }
				*/
				 //-----------------------------------------------------
				 long pagingNumber = 100000;//分页数
				 if(null == PARTITON_SPLIT_COUNT || PARTITON_SPLIT_COUNT.equals("")){
					 pagingNumber = 100000;
				 }else{
					 pagingNumber = Long.parseLong(PARTITON_SPLIT_COUNT);
				 }
				 
				
			     long rowCount = 0L; //总数量
	                String rowCountSQL = "SELECT count(*) FROM " + ownerName + "." + tableName;
	                rst = stmt.executeQuery(rowCountSQL);
	                while(rst != null && rst.next()){
	                	rowCount = rst.getLong(1);
	                }

	               long GbasesplitCount = rowCount/pagingNumber;
	               String gbaseQuery= "select * from "+ownerName+"."+tableName;
				 
				 //-----------------------------------------------------
	               for(int y=0;y<=GbasesplitCount;y++) {
	            	   
	            	   //****************************************************************
	            	   gbaseQuery = gbaseQuery +" limit "+pagingNumber+" offset "+y*pagingNumber;    
	            	   
	            	   rst = stmt.executeQuery(gbaseQuery);
	            	   
	  				 if("N".equals(issecret)){//N不加密
	  					 while ((rst != null) && (rst.next())) {
	  							++counter;//50000条一提交
	  						//	++commitCount;//总条数
	  							tLineStr = "";
	  							for (int count=1; count <= columnCount; ++count) {
	  								colDataType = rsmd.getColumnType(count);
	  								columnName = rsmd.getColumnName(count);
	  								typeName = rsmd.getColumnTypeName(count);
	  								if ((colDataType == 2) || (colDataType == 3)
	  										|| (colDataType == 4) || (colDataType == 5)
	  										|| (colDataType == -5) || (colDataType == -6)
	  										|| (colDataType == 7) || (colDataType == 6)
	  										|| (colDataType == -7) || (colDataType == 8)
	  										|| (colDataType == 100) || (colDataType == 101)
	  										|| (colDataType == 1111 && typeName.equals("DECFLOAT"))) {
	  									 if ("SQL".equals(dataBase))
	  						              {
	  						              	DValue = Double.valueOf(rst.getDouble(count));
	  						                  if (rst.wasNull()){
	  						                	  tLineStr = tLineStr + fileSeparator;
	  						                  }
	  						                  else {
	  						                	  tLineStr = tLineStr + DValue.doubleValue() + fileSeparator;
	  						                  }
	  						              }else{
	  											if ((("ORACLE".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 100)) || (("MYSQL".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 7)) || (("SQL".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 8)))
	  						              	   {
	  						              	           double doubleVal = rst.getDouble(count);
	  						              	            if (rst.wasNull())
	  						              	            {
	  						              	            	 tLineStr = tLineStr + fileSeparator;
	  						              	            }
	  						              	              else
	  						              	              {
	  						              	            	tLineStr = tLineStr +doubleVal + fileSeparator;
	  						              	              }
	  						              	     }else if (("SYBASE_ASA".equals(dataBase)) && (colDataType == -7)) {
	  						              	             lValue = rst.getBigDecimal(count);
	  						              	            if (rst.wasNull())
	  						              	            	tLineStr = tLineStr + fileSeparator;
	  						              	             else {
	  						              	            	tLineStr = tLineStr +lValue.intValue() + fileSeparator; 
	  						              	             }
	  						              	     }else{
	  						              	             lValue = rst.getBigDecimal(count);
	  						              	            if (rst.wasNull())
	  						              	            	tLineStr = tLineStr + fileSeparator;
	  						              	             else
	  						              	            	tLineStr = tLineStr +lValue + fileSeparator; 
	  						              	            
	  						              	     }
	  						             }
	  								} else if ((colDataType == 93) || (colDataType == 91) || (colDataType == -101) || (colDataType == -102)) {
	  									if (("ORACLE".equals(dataBase)) && (colDataType == -102) && ("TIMESTAMPLTZ".equalsIgnoreCase(typeName))) {
											//TIMESTPLTZ 类型在取日期类型的值时需要设置Time Zone
											((oracle.jdbc.OracleConnection) conn).setSessionTimeZone(TimeZone.getDefault().getID());  
											_ts_value = rst.getTimestamp(count);
	  										if (rst.wasNull()){
	  											tLineStr = tLineStr + fileSeparator;
	  										}else{
	  											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//定义格式，不显示毫秒
	  											    String str = df.format(_ts_value);
	  											tLineStr = tLineStr +str + fileSeparator; 
	  										}
	  									} else {
	  										_ts_value = rst.getTimestamp(count);
	  										if (rst.wasNull()){
	  											tLineStr = tLineStr + fileSeparator;
	  										}
	  										else{
	  											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//定义格式，不显示毫秒
	  											    String str = df.format(_ts_value);
	  											tLineStr = tLineStr +str + fileSeparator;
	  										}
	  									}
	  								} else {
	  									byte[] b;
	  									if ((colDataType == 12) || (colDataType == 1)
	  											|| (colDataType == -15) || (colDataType == -16)
	  											|| (colDataType == -9) || (colDataType == -1)) {
	  										if (("SQL".equals(dataBase)) && ("ORACLE".equals(dataBase)) && (rsmd.getPrecision(count) > 2000) && (colDataType == -9)) {
	  											b = rst.getBytes(count);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else {
	  												tLineStr = tLineStr +b + fileSeparator; 
	  											}
	  										} 
	  										else if (("SQL".equals(dataBase))&& ("ORACLE".equals(dataBase))&& (rsmd.getPrecision(count) > 4000)&& (colDataType == 12)) {
	  											isReader = rst.getAsciiStream(count);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else {
	  												tLineStr = tLineStr + "" + fileSeparator; 
	  											}
	  										} else if ("TERADATA".equals(dataBase)) {
	  											strValue = rst.getString(count);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else
	  												tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
	  										} else {
	  											strValue = rst.getString(count);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else
	  												tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
	  										}
	  									} else if (colDataType == 2002) {
	  										STRUCT array1 = (STRUCT)rst.getObject(count);//用户定义的对象
	  										if (null!=array1) {
	  											StringBuffer strBuf = new StringBuffer();
	  											   if(null!=array1){
	  												   Object obj[] = array1.getAttributes();
	  												   int objLength = obj.length;
	  												    if(objLength>=1){
	  												    	for(int j=0;j<objLength;j++){
	  												    		strBuf.append(obj[j].toString()).append(STRUCT_DELIMITER);
	  												    	}
	  												    	}
	  											   }
	  											   tLineStr = tLineStr + strBuf.substring(0,strBuf.length()-STRUCT_DELIMITER.length())+fileSeparator;
	  										} else {
	  											tLineStr = tLineStr + fileSeparator;
	  										}
	  										
	  									} else if (colDataType == 2003) {
	  										 ARRAY array1 = (ARRAY)rst.getObject(count);//用户定义的集合
	  											if (null!=array1) {
	  												StringBuffer arrayBuf = new StringBuffer();
	  												StringBuffer structBuf = new StringBuffer();
	  												
	  												   if(null!=array1){
	  													   Datum[] dtm = array1.getOracleArray();
	  													   for (int i = 0; i < dtm.length; i++) {
	  													    STRUCT st = (STRUCT) dtm[i];//用户定义的对象
	  													    Object obj[] = st.getAttributes();
	  													    int objLength = obj.length;
	  													    if(objLength>=1){
	  													    	for(int j=0;j<objLength;j++){
	  													    		structBuf.append(obj[j].toString()).append(STRUCT_DELIMITER);
	  													    	}
	  													    	}
	  													    		arrayBuf.append(structBuf.substring(0,structBuf.length()-1)).append(ARRAY_DELIMITER);
	  													    		structBuf.setLength(0);
	  													    }
	  													   }   
	  												   tLineStr = tLineStr + arrayBuf.substring(0,arrayBuf.length()-ARRAY_DELIMITER.length()	)+fileSeparator;
	  											} else {
	  												tLineStr = tLineStr + fileSeparator;
	  											}
	  										}else if (colDataType == 2004) {
  											blob = rst.getBlob(count);
  											//content = new String(blob.getBytes((long)1,(int)blob.length()),"iso8859-1");
  											if (rst.wasNull()) {
  												tLineStr = tLineStr + fileSeparator;
  											} else {
  												tLineStr = tLineStr + new String(blob.getBytes((long)1,(int)blob.length()),BLOBCHARSETNAME).replaceAll("\r|\n",CRLF) + fileSeparator; 
  											}
	  											
	  									}else if (colDataType == 2005) {
	  										clob = rst.getClob(count);
	  										if (rst.wasNull()) {
	  											tLineStr = tLineStr + fileSeparator;
	  										} else {
	  											if(null!=clob && clob.length()>=1){
	  												tLineStr = tLineStr + getStringByClob(clob).replaceAll("\r|\n",CRLF) + fileSeparator;	
	  											}else{
	  												tLineStr = tLineStr +" "+ fileSeparator;
	  											}
	  											 
	  										}
	  									} else if ((colDataType == -4) || (colDataType == -2)) {
	  										if (("SQL".equals(dataBase)) || ("DB2".equals(dataBase)) || ("SYBASE".equals(dataBase)) || ("MYSQL".equals(dataBase))) {
	  											b = rst.getBytes(count);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else
	  												tLineStr = tLineStr +new String( b ,"UTF-8").replaceAll("\r|\n",CRLF)  + fileSeparator; 
	  										} else if(("ORACLE".equals(dataBase))){
	  												inputStrm = rst.getBinaryStream(count);
	  												if (rst.wasNull()) {
	  													tLineStr = tLineStr + fileSeparator;
	  												} else {
	  													tLineStr = tLineStr + getStringByIs(inputStrm) + fileSeparator; 
	  												}
	  										}else {
	  											blob = rst.getBlob(count);

	  											if (rst.wasNull()) {
	  												tLineStr = tLineStr + fileSeparator;
	  											} else {
	  												tLineStr = tLineStr +"" + fileSeparator; 
	  											}
	  										}
	  									} else if (colDataType == -3) {
	  										InputStream inputStream = rst
	  												.getBinaryStream(count);
	  										if (rst.wasNull())
	  											tLineStr = tLineStr + fileSeparator;
	  										else {
	  											tLineStr = tLineStr +"" + fileSeparator; 
	  										}
	  									} else if (colDataType == -1) {
	  										if ("SQL".equals(dataBase)) {
	  											clob = rst.getClob(count);
	  											if (rst.wasNull()) {
	  												tLineStr = tLineStr + fileSeparator;
	  											} else {
	  												tLineStr = tLineStr +clob + fileSeparator; 
	  											}
	  										} else {
	  											isReader = rst.getAsciiStream(count);

	  											if (rst.wasNull()) {
	  												tLineStr = tLineStr + fileSeparator;
	  											} else {
	  												if ((isReader != null)
	  														&& (isReader.available() < 1000)) {
	  													StringBuffer strBuffer = new StringBuffer();
	  													int characterRead = isReader.read();

	  													while (characterRead != -1) {
	  														strBuffer
	  																.append((char) characterRead);
	  														characterRead = isReader.read();
	  													}
	  													tLineStr = tLineStr +strBuffer.toString() + fileSeparator; 
	  													
	  												} else {
	  													tLineStr = tLineStr +"" + fileSeparator; 
	  												}
	  											}
	  											if (reader != null) {
	  												reader.close();
	  											}
	  											reader = null;
	  										}
	  									} else if (("DB2".equals(dataBase))
	  											&& (colDataType == 1111)) {
	  										b = rst.getBytes(count);
	  										if (rst.wasNull()){
	  											tLineStr = tLineStr + fileSeparator;
	  										}else{
	  											tLineStr = tLineStr +b + fileSeparator;
	  										}
	  									} else {
	  										strValue = rst.getString(count);
	  										if (rst.wasNull())
	  											tLineStr = tLineStr + fileSeparator;
	  										else {
	  											tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
	  										}
	  									}
	  								}
	  							}
	  							if(tLineStr.length()>=1){
	  								tLineStr = tLineStr.substring(0, tLineStr.length()-fileSeparator.length());
	  							}
	  								textBuf.append(tLineStr.toString()).append(System.getProperty("line.separator"));
	  							
	  							if (counter == this.commitFreq) {//每50000条写入一次
	  								outStream.write(textBuf.toString());
	  								textBuf.setLength(0);
	  								outStream.flush();//释放IO写入硬盘
	  								counter = 0;
	  							}
	  							totalCounter += 1L;
	  						}
	  				 }else{
	  					 while ((rst != null) && (rst.next())) {
	  							++counter;//50000条一提交
	  							//++commitCount;//总条数
	  							tLineStr = "";
	  							for (int m=0; m <= columnCount; m++) {
	  								colDataType = rsmd.getColumnType(m);
	  								columnName = rsmd.getColumnName(m);
	  								typeName = rsmd.getColumnTypeName(m);
	  								if ((colDataType == 2) || (colDataType == 3)
	  										|| (colDataType == 4) || (colDataType == 5)
	  										|| (colDataType == -5) || (colDataType == -6)
	  										|| (colDataType == 7) || (colDataType == 6)
	  										|| (colDataType == -7) || (colDataType == 8)
	  										|| (colDataType == 100) || (colDataType == 101)
	  										|| (colDataType == 1111 && typeName.equals("DECFLOAT"))) {
	  									 if ("SQL".equals(dataBase))
	  										 
	  						              {
	  						              	DValue = Double.valueOf(rst.getDouble(m));
	  						                  if (rst.wasNull()){
	  						                	  tLineStr = tLineStr + fileSeparator;
	  						                  }
	  						                  else {
	  						                	  tLineStr = tLineStr + DValue.doubleValue() + fileSeparator;
	  						                  }
	  						              }else{
	  											if ((("ORACLE".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 100)) || (("MYSQL".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 7)) || (("SQL".equals(dataBase)) && ("SYBASE_ASA".equals(dataBase)) && (colDataType == 8)))
	  						              	   {
	  						              	           double doubleVal = rst.getDouble(m);
	  						              	            if (rst.wasNull())
	  						              	            {
	  						              	            	 tLineStr = tLineStr + fileSeparator;
	  						              	            }
	  						              	              else
	  						              	              {
	  						              	            	tLineStr = tLineStr +doubleVal + fileSeparator;
	  						              	              }
	  						              	     }else if (("SYBASE_ASA".equals(dataBase)) && (colDataType == -7)) {
	  						              	             lValue = rst.getBigDecimal(m);
	  						              	            if (rst.wasNull())
	  						              	            	tLineStr = tLineStr + fileSeparator;
	  						              	             else {
	  						              	            	tLineStr = tLineStr +lValue.intValue() + fileSeparator; 
	  						              	             }
	  						              	     }else{
	  						              	             lValue = rst.getBigDecimal(m);
	  						              	            if (rst.wasNull())
	  						              	            	tLineStr = tLineStr + fileSeparator;
	  						              	             else
	  						              	            	tLineStr = tLineStr +lValue + fileSeparator; 
	  						              	            
	  						              	     }
	  						             }
	  								} else if ((colDataType == 93) || (colDataType == 91) || (colDataType == -101) || (colDataType == -102)) {
	  									if (("ORACLE".equals(dataBase)) && (colDataType == -102) && ("TIMESTAMPLTZ".equalsIgnoreCase(typeName))) {
											//TIMESTPLTZ 类型在取日期类型的值时需要设置Time Zone
											((oracle.jdbc.OracleConnection) conn).setSessionTimeZone(TimeZone.getDefault().getID());  
											_ts_value = rst.getTimestamp(m);
	  										if (rst.wasNull()){
	  											tLineStr = tLineStr + fileSeparator;
	  										}else{
	  											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//定义格式，不显示毫秒
	  											    String str = df.format(_ts_value);
	  											tLineStr = tLineStr +str + fileSeparator; 
	  										}
	  									} else {
	  										_ts_value = rst.getTimestamp(m);
	  										if (rst.wasNull()){
	  											tLineStr = tLineStr + fileSeparator;
	  										}
	  										else{
	  											 SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//定义格式，不显示毫秒
	  											    String str = df.format(_ts_value);
	  											tLineStr = tLineStr +str + fileSeparator;
	  										}
	  									}
	  								} else {
	  									byte[] b;
	  									if ((colDataType == 12) || (colDataType == 1)
	  											|| (colDataType == -15) || (colDataType == -16)
	  											|| (colDataType == -9) || (colDataType == -1)) {
	  										if (("SQL".equals(dataBase)) && ("ORACLE".equals(dataBase)) && (rsmd.getPrecision(m) > 2000) && (colDataType == -9)) {
	  											b = rst.getBytes(m);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else {
	  												tLineStr = tLineStr +b + fileSeparator; 
	  											}
	  										} 
	  										else if (("SQL".equals(dataBase))&& ("ORACLE".equals(dataBase))&& (rsmd.getPrecision(m) > 4000)&& (colDataType == 12)) {
	  											isReader = rst.getAsciiStream(m);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else {
	  												tLineStr = tLineStr + "" + fileSeparator; 
	  											}
	  										} else if ("TERADATA".equals(dataBase)) {
	  											strValue = rst.getString(m);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else
	  												tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
	  										} else {
	  											strValue = rst.getString(m);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else
	  												tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
	  										}
	  									} else if (colDataType == 2002) {
	  										STRUCT array1 = (STRUCT)rst.getObject(m);//用户定义的对象
	  										if (null!=array1) {
	  											StringBuffer strBuf = new StringBuffer();
	  											   if(null!=array1){
	  												   Object obj[] = array1.getAttributes();
	  												   int objLength = obj.length;
	  												    if(objLength>=1){
	  												    	for(int j=0;j<objLength;j++){
	  												    		strBuf.append(obj[j].toString()).append(STRUCT_DELIMITER);
	  												    	}
	  												    	}
	  											   }
	  											   tLineStr = tLineStr + strBuf.substring(0,strBuf.length()-STRUCT_DELIMITER.length())+fileSeparator;
	  										} else {
	  											tLineStr = tLineStr + fileSeparator;
	  										}
	  										
	  									} else if (colDataType == 2003) {
	  										 ARRAY array1 = (ARRAY)rst.getObject(m);//用户定义的集合
	  											if (null!=array1) {
	  												StringBuffer arrayBuf = new StringBuffer();
	  												StringBuffer structBuf = new StringBuffer();
	  												
	  												   if(null!=array1){
	  													   Datum[] dtm = array1.getOracleArray();
	  													   for (int i = 0; i < dtm.length; i++) {
	  													    STRUCT st = (STRUCT) dtm[i];//用户定义的对象
	  													    Object obj[] = st.getAttributes();
	  													    int objLength = obj.length;
	  													    if(objLength>=1){
	  													    	for(int j=0;j<objLength;j++){
	  													    		structBuf.append(obj[j].toString()).append(STRUCT_DELIMITER);
	  													    	}
	  													    	}
	  													    		arrayBuf.append(structBuf.substring(0,structBuf.length()-1)).append(ARRAY_DELIMITER);
	  													    		structBuf.setLength(0);
	  													    }
	  													   }   
	  												   tLineStr = tLineStr + arrayBuf.substring(0,arrayBuf.length()-ARRAY_DELIMITER.length()	)+fileSeparator;
	  											} else {
	  												tLineStr = tLineStr + fileSeparator;
	  											}
	  										}else if (colDataType == 2004) {
  											blob = rst.getBlob(m);
  											//content = new String(blob.getBytes((long)1,(int)blob.length()),"iso8859-1");
  											if (rst.wasNull()) {
  												tLineStr = tLineStr + fileSeparator;
  											} else {
  												tLineStr = tLineStr + new String(blob.getBytes((long)1,(int)blob.length()),BLOBCHARSETNAME).replaceAll("\r|\n",CRLF) + fileSeparator; 
  											}
	  									}else if (colDataType == 2005) {
	  										clob = rst.getClob(m);
	  										if (rst.wasNull()) {
	  											tLineStr = tLineStr + fileSeparator;
	  										} else {
	  											if(null!=clob && clob.length()>=1){
	  												tLineStr = tLineStr + getStringByClob(clob).replaceAll("\r|\n",CRLF) + fileSeparator;	
	  											}else{
	  												tLineStr = tLineStr +" "+ fileSeparator;
	  											}
	  										}
	  									} else if ((colDataType == -4) || (colDataType == -2)) {
	  										if (("SQL".equals(dataBase)) || ("DB2".equals(dataBase)) || ("SYBASE".equals(dataBase)) || ("MYSQL".equals(dataBase))) {
	  											b = rst.getBytes(m);
	  											if (rst.wasNull())
	  												tLineStr = tLineStr + fileSeparator;
	  											else
	  												tLineStr = tLineStr +new String( b ,"UTF-8").replaceAll("\r|\n",CRLF)  + fileSeparator; 
	  										} else if(("ORACLE".equals(dataBase))){
	  												inputStrm = rst.getBinaryStream(m);
	  												if (rst.wasNull()) {
	  													tLineStr = tLineStr + fileSeparator;
	  												} else {
	  													tLineStr = tLineStr + getStringByIs(inputStrm) + fileSeparator; 
	  												}
	  										}else {
	  											blob = rst.getBlob(m);

	  											if (rst.wasNull()) {
	  												tLineStr = tLineStr + fileSeparator;
	  											} else {
	  												tLineStr = tLineStr +"" + fileSeparator; 
	  											}
	  										}
	  									} else if (colDataType == -3) {
	  										InputStream inputStream = rst
	  												.getBinaryStream(m);
	  										if (rst.wasNull())
	  											tLineStr = tLineStr + fileSeparator;
	  										else {
	  											tLineStr = tLineStr +"" + fileSeparator; 
	  										}
	  									} else if (colDataType == -1) {
	  										if ("SQL".equals(dataBase)) {
	  											clob = rst.getClob(m);
	  											if (rst.wasNull()) {
	  												tLineStr = tLineStr + fileSeparator;
	  											} else {
	  												tLineStr = tLineStr +clob + fileSeparator; 
	  											}
	  										} else {
	  											isReader = rst.getAsciiStream(m);

	  											if (rst.wasNull()) {
	  												tLineStr = tLineStr + fileSeparator;
	  											} else {
	  												if ((isReader != null)
	  														&& (isReader.available() < 1000)) {
	  													StringBuffer strBuffer = new StringBuffer();
	  													int characterRead = isReader.read();

	  													while (characterRead != -1) {
	  														strBuffer
	  																.append((char) characterRead);
	  														characterRead = isReader.read();
	  													}
	  													tLineStr = tLineStr +strBuffer.toString() + fileSeparator; 
	  													
	  												} else {
	  													tLineStr = tLineStr +"" + fileSeparator; 
	  												}
	  											}
	  											if (reader != null) {
	  												reader.close();
	  											}
	  											reader = null;
	  										}
	  									} else if (("DB2".equals(dataBase))
	  											&& (colDataType == 1111)) {
	  										b = rst.getBytes(m);
	  										if (rst.wasNull())
	  											tLineStr = tLineStr + fileSeparator;
	  										else
	  											tLineStr = tLineStr +b + fileSeparator; 
	  									} else {
	  										strValue = rst.getString(m);
	  										if (rst.wasNull())
	  											tLineStr = tLineStr + fileSeparator;
	  										else {
	  											tLineStr = tLineStr +strValue.replaceAll("\r|\n",CRLF) + fileSeparator; 
	  										}
	  									}
	  								}
	  							}
	  							if(tLineStr.length()>=1){
	  								tLineStr = tLineStr.substring(0, tLineStr.length()-fileSeparator.length());
	  							}
	  								textBuf.append(ZipStrUtil.zip(tLineStr.toString())).append(ZIP_CSV_DELIMITER).append(System.getProperty("line.separator"));
	  							if (counter == this.commitFreq) {//每50000条写入一次
	  								outStream.write(textBuf.toString());
	  								textBuf.setLength(0);
	  								outStream.flush();//释放IO写入硬盘
	  								counter = 0;
	  							}
	  							totalCounter += 1L;
	  						}
	  				 }
	  			
	  				 if (counter >=1) {//50000条取模的条数
		  			     outStream.write(textBuf.toString());
		  			     textBuf.setLength(0);
		  				 outStream.flush();//清除IO
		  			 }
						if (outStream != null) {
					          outStream.flush();
					          outStream.close();
					    }
					 resMap.put("retCode","0000");
					 resMap.put("retMsg","success");
					 resMap.put("totalCounter",String.valueOf(totalCounter));
					 Long endTime = System.currentTimeMillis();
					 fos = new  FileOutputStream (filePath+tableName+".hr.EOK");
	          }
			
		} catch (SQLException localSQLException) {
			logger.info("ExportFileServiceImpl.java: handleGeneralDataTypesGbase()生成文件异常! ! !"+localSQLException.getMessage());
			resMap.put("totalCounter",String.valueOf(totalCounter));
			resMap.put("retCode","9999");
			resMap.put("retMsg","error");
	    	return resMap;
		} catch (Exception localException) {
			logger.info("ExportFileServiceImpl.java: handleGeneralDataTypesGbase()生成文件异常! ! !"+localException.getMessage());
			resMap.put("totalCounter",String.valueOf(totalCounter));
			totalCounter = -1;
			resMap.put("retCode","9999");
			resMap.put("retMsg","error");
			return resMap;
		} finally {
			matcher = null;
			patrn = null;
			rsmd = null;
			blob = null;
			clob = null;
			inputStrm = null;
			lValue = null;
			isReader = null;
			reader = null;
			strValue = null;
			error = null;
			columnName = null;
			try {
				if(null !=outStream)
			       outStream.close();
				if(null !=fos)
				   fos.close();
				if(null != stmt)
				   stmt.close();
				if(null != rst)
				   rst.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
		return resMap;
	}

	/**
	 * Clob 转String
	 * @param uLogger
	 * @param is
	 * @return
	 */
	public String getStringByClob(Clob clob){
		 Reader inputStrm = null;
		 char[] c =null;
		 try {
			  inputStrm = clob.getCharacterStream();
			  c=new char[(int)clob.length()];
			  inputStrm.read(c);
		} catch (SQLException e) {
			logger.info("[ExportFileServiceImpl.java]: getStringByClob() Clob 转String异常"+e.toString());
		} catch (IOException e) {
			logger.info("[ExportFileServiceImpl.java]: getStringByClob() Clob 转String异常"+e.toString());
		}finally{
			try {
				inputStrm.close();
				inputStrm=null;
			} catch (IOException e) {
				logger.info("[ExportFileServiceImpl.java]: getStringByClob() Clob 转String异常"+e.toString());
			}
		}
		return new String(c);
		
	}
	
	/**
	 * InputStream 转String
	 * @param uLogger
	 * @param is
	 * @return
	 */
	public String getStringByIs(InputStream is){
		 String line ="";
		 BufferedReader reader1 = new BufferedReader(new InputStreamReader(is));
	  	 StringBuffer sbs = new StringBuffer("");
	  	 
	  	 try {
			while((line=reader1.readLine())!=null){
				sbs.append(line);
			 }
		} catch (IOException e) {
			logger.info("[ExportFileServiceImpl.java]: getStringByIs() InputStream 转String异常"+e.toString());
			return "";
		}
		return "".equals(sbs.toString())?" ":sbs.toString();
		
	}
	
	/**
	 * 根据表名查询列名,解决oracle LONG RAW 类型 流关闭的问题
	 * @throws SQLException 
	 */
	public String getColumnsByTabName(String tableOwner,String tableName,Connection conn) throws SQLException{
		
		Statement stat;
        ResultSet rst;
        LinkedList<String> list = new LinkedList<String>();
		String sql = "SELECT A.OWNER,A.TABLE_NAME,A.COLUMN_NAME,A.DATA_TYPE FROM ALL_TAB_COLUMNS A WHERE A.OWNER = '"+tableOwner+"'  AND A.TABLE_NAME = '"+tableName+"'";
		stat = conn.createStatement();
		rst = stat.executeQuery(sql);
		while(rst.next()){
			String columnName = rst.getString("COLUMN_NAME");
			columnName = "\""+columnName+"\"";
			String dataType = rst.getString("DATA_TYPE");
			if(dataType.equals("LONG RAW")){
				list.addFirst(columnName);
			}else{
				list.add(columnName);
			}
		}
		String str = list.toString().substring(1,list.toString().indexOf("]"));
		return str;
	}
}
