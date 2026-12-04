package plugin.engines;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.mail.search.RecipientStringTerm;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.utils.ConnectionBroker;
import com.core.utils.StringUtils;
import com.ibm.db2.jcc.am.co;
import com.ibm.db2.jcc.am.up;
import com.zhhr.dao.DictionaryMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.Dictionary;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

public class As400ResultCheckThread extends Thread {
	
	private Logger logger = Logger.getLogger(As400ResultCheckThread.class);
	
	private String sql;
	private String sourceID;
	private String updatesql;
	private String columns;
	private String realpath;
	private Map<String, String> methodMap;
	private String schema;
	private String tblName;
	private String rownum;
	private int threadcount;
	private int batchSize;
	
	public As400ResultCheckThread() {
		super();
	}

	/**
	 * V1.0构造函数，2.0后不再使用
	 * @param sql
	 * @param updatesql
	 * @param sourceID
	 * @param columns
	 * @param realpath
	 * @param methodMap
	 * @param schema
	 * @param tblName
	 * @param rownum
	 */
	public As400ResultCheckThread(String sql, String updatesql, String sourceID, String columns, String realpath, Map<String, String> methodMap, String schema, String tblName, String rownum) {
		super();
		this.sql = sql;
		this.updatesql = updatesql;
		this.sourceID = sourceID;
		this.columns = columns;
		this.realpath = realpath;
		this.methodMap = methodMap;
		this.schema = schema;
		this.tblName = tblName;
		this.rownum = rownum;
	}
	
	/**
	 * V2.0构造函数，最新版
	 * @param sql
	 * @param updatesql
	 * @param sourceID
	 * @param columns
	 * @param realpath
	 * @param methodMap
	 * @param schema
	 * @param tblName
	 * @param threadcount
	 */
	public As400ResultCheckThread(String sql, String updatesql, String sourceID, String columns, String realpath, Map<String, String> methodMap, String schema, String tblName, int threadcount,int batchSize) {
		super();
		this.sql = sql;
		this.updatesql = updatesql;
		this.sourceID = sourceID;
		this.columns = columns;
		this.realpath = realpath;
		this.methodMap = methodMap;
		this.schema = schema;
		this.tblName = tblName;
		this.threadcount = threadcount;
		this.batchSize = batchSize;
	}

	@Override
	public void run() {
		logger.info(this.schema + "."+this.tblName+"第"+this.threadcount+"个线程开始执行检查！");
		Connection conn = null;
		Statement statement = null;
		ResultSet rst = null;
		PreparedStatement target_pst = null;
		Statement stat = null;
		try {
			SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef sourceDef = stdm.selectByPrimaryKey(this.sourceID);
			ConnectionBroker cb = new ConnectionBroker();
			conn = cb.makeAs400Connection(sourceDef.getSourceTargetId());
			statement = conn.createStatement();
			stat = conn.createStatement();
			logger.info("执行的查询SQL为："+this.sql);
			rst = statement.executeQuery(this.sql);
			ResultSetMetaData metaData = rst.getMetaData();
			int colcount = metaData.getColumnCount();
			
			String rulesPath =  ParamUtil.paramMap.get("LOG_FILE_PATH");;// 算法目录
			String interfaceUrl = this.realpath+"/WEB-INF/classes/beans/";//算法接口路径
			
			plugin.util.Helper helper2 = new plugin.util.Helper();//帮助类
			Map<String, JavaClassReaderInterface> jcm = null;
			try {
				jcm = helper2.getAS400RuleAssigns(rulesPath, interfaceUrl);
			} catch (IOException e1) {
				logger.error("检查结果线程获取算法信息异常:" + e1.getMessage());
				return;
			}
			
			BigDecimal lValue = null;
			Blob blob = null;
			Clob clob = null;
			InputStream inputStrm = null;
			InputStream isReader = null;
			Reader reader = null;
			
			logger.info("执行的更新SQL为："+this.updatesql);
			
			target_pst = conn.prepareStatement(this.updatesql);
			//计数器
			int counter = 0;
			int submit = this.batchSize;
			//List<Integer> rownums = new ArrayList<Integer>();
			List<String> updateSqlList = new ArrayList<String>();
			
			int faildnum = 0;
			//获取业务字典
			DictionaryMapper dictManager = (DictionaryMapper)SpringUtil.getBean("dictionaryMapper");
			Dictionary dict = dictManager.getDictByCode("methodRules");
			int row = -1;
			while(rst.next()){
				Iterator<String> it = methodMap.keySet().iterator();
				counter++;
				row = rst.getInt("ROWNUM");
				logger.info("row"+row);
				for(int j = 1;j <= colcount;j++){
					String columnName = metaData.getColumnName(j);
					if("ROWNUM".equals(columnName)){
						target_pst.setInt(j, row);
						//rownums.add(rownum);
						continue;
					}
					int colDataType = metaData.getColumnType(j);
					String methodName = methodMap.get(columnName);
					Dictionary methodDictionary = dictManager.getDictByCodeAndParentID(dict.getId(),methodName.trim());
					
					logger.info("schemaName:"+this.schema+",tableName:"+this.tblName+",columnName:"+columnName + ",colDataType:"+colDataType+",methodName:"+methodName);
					SecurityRulesMapper srm = (SecurityRulesMapper)SpringUtil.getBean("securityRulesMapper");
					SecurityRules srule = srm.queryBySecurityRuleName(methodDictionary.getValue()).get(0);
					logger.info("算法名称："+srule.getSecurityRuleActualName()+",算法class："+srule.getJavaClass());
					
					JavaClassReaderInterface clReader = jcm.get(srule.getSecurityRuleActualName().substring(0, srule.getSecurityRuleActualName().lastIndexOf(".")));
					
					if ((colDataType == 2) || (colDataType == 3)
							|| (colDataType == 4) || (colDataType == 5)
							|| (colDataType == -5) || (colDataType == -6)
							|| (colDataType == 7) || (colDataType == 6)
							|| (colDataType == -7) || (colDataType == 8)
							|| (colDataType == 100) || (colDataType == 101)) {
						lValue = rst.getBigDecimal(j);
						if (rst.wasNull()) {
							target_pst.setNull(j, -5);
						} else {
							if (lValue == null) {
								target_pst.setNull(j, -5);
							} else {
								logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，原值："+lValue);
								long tempLV = clReader.encrypt(lValue.longValue());
								lValue = BigDecimal.valueOf(tempLV);
								logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，脱敏后值："+lValue);
								target_pst.setBigDecimal(j,lValue);
							}
						}
					} else if ((colDataType == 93) || (colDataType == 91)) {
						if(colDataType == 93){
							Object ob = rst.getObject(j);
							try {
								if (ob == null) {
									target_pst.setNull(j, 93);
								}else{
									logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，原值："+rst.getDate(j));
									Timestamp _ts_value = new Timestamp(clReader.encrypt((Date)rst.getDate(j)).getTime());
									logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，脱敏后值："+_ts_value);
									target_pst.setTimestamp(j,_ts_value);
								}
							} catch (Exception e) {
								e.printStackTrace();
								try {
									throw new Exception(e.toString());
								} catch (Exception e1) {
									e1.printStackTrace();
								}
							}
						}else{
							java.sql.Date dateValue = rst.getDate(j);
							if (rst.wasNull()) {
								target_pst.setNull(j, 91);
							} else {
								String strValue = dateValue.toString();
								logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，原值："+strValue);
								dateValue = clReader.encrypt(dateValue);
								logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，脱敏后值："+dateValue);
								target_pst.setDate(j, dateValue);
							}
						}
					} else {
						byte[] b;
						if ((colDataType == 12) || (colDataType == 1)
							|| (colDataType == -15) || (colDataType == -16)
							|| (colDataType == -9)) {
							String strValue = rst.getString(j);
							if (rst.wasNull()) {
								target_pst.setNull(j, colDataType);
							} else {
								if ("".equals(strValue.trim())) {
									strValue = " ";
								} else {
									logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，原值："+strValue);
									strValue = clReader.encrypt(strValue);
									logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，脱敏后值："+strValue);
								}
								target_pst.setString(j, strValue);
							}
						}else if (colDataType == -1) {///long varchar
							String strValue = rst.getString(j);
							if (rst.wasNull()) {
								target_pst.setNull(j, colDataType);
							}else{
								if ("".equals(strValue.trim())) {
									strValue = " ";
								} else {
									logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，原值："+strValue);
									strValue = clReader.encrypt(strValue);
									logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，脱敏后值："+strValue);
								}
								target_pst.setString(j, strValue);
							}
							
						}else if (colDataType == 2004) {
							blob = rst.getBlob(j);
							if (rst.wasNull()) {
								target_pst.setNull(j, -4);
							} else {
								inputStrm = blob.getBinaryStream();
								target_pst.setBinaryStream(j, inputStrm,
										(int) blob.length());
							}
						} else if (colDataType == 2005) {
							clob = rst.getClob(j);
							if (rst.wasNull()) {
								target_pst.setNull(j, 2005);
							} else {
								reader = clob.getCharacterStream();
								target_pst.setCharacterStream(j, reader,
										(int) clob.length());
							}
						} else if ((colDataType == -4)
								|| (colDataType == -2)) {
								b = rst.getBytes(j);
								if (rst.wasNull())
									target_pst.setNull(j, -4);
								else
									target_pst.setBytes(j, b);
						} else if (colDataType == -3) {
							InputStream inputStream = rst
									.getBinaryStream(j);
							if (rst.wasNull())
								target_pst.setNull(j, -4);
							else {
								try {
									target_pst.setBinaryStream(j, inputStream,
											inputStream.available());
								} catch (IOException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							}
						} else if (colDataType == -1) {
							isReader = rst.getAsciiStream(j);
							if (rst.wasNull()) {
								target_pst.setNull(j, -1);
							} else {
								try {
									if ((isReader != null)
											&& (isReader.available() < 1000)) {
										StringBuffer strBuffer = new StringBuffer();
										int characterRead = isReader.read();
										while (characterRead != -1) {
											strBuffer
													.append((char) characterRead);
											characterRead = isReader.read();
										}
										target_pst.setString(j,
												strBuffer.toString());
									} else {
										target_pst.setAsciiStream(j,
												isReader,
												isReader.available());
									}
								} catch (IOException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							}
							if (reader != null) {
								try {
									reader.close();
								} catch (IOException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
								}
							}
							reader = null;
						} else if (colDataType == 1111) {
							b = rst.getBytes(j);
							if (rst.wasNull())
								target_pst.setNull(j, -4);
							else
								target_pst.setBytes(j, b);
						} else {
							String strValue = rst.getString(j);
							if (rst.wasNull()) {
								target_pst.setNull(j, 12);
							} else {
								if ("".equals(strValue.trim())) {
									strValue = " ";
								} else {
									try {
										logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，原值："+strValue);
										strValue = clReader.encrypt(strValue);
										logger.info("脱敏表列："+tblName+"."+columnName+",行号："+row+"，脱敏后值："+strValue);
									} catch (Exception e) {
										e.printStackTrace();
										try {
											throw new Exception(e.toString());
										} catch (Exception e1) {
											e1.printStackTrace();
										}
									}
								}
								target_pst.setString(j, strValue);
							}
						}
					}
				}
				
				target_pst.addBatch();

				if(counter == submit){
					try {
						target_pst.executeBatch();
						logger.info(this.schema + "." + this.tblName + "第" + this.threadcount + "个线程提交"+counter+"条成功！");
						//String updatecondition = StringUtils.getSqlByList(rownums, 900, "YCRRN");
						String updateSql = "UPDATE  \"LIBTM\".\"TMYCJLF\" SET YCBZ='Y' WHERE YCLNAME = '"+schema+"' AND YCFNAME = '"+tblName+"' AND YCRRN = " + row;
						logger.info(updateSql);
						updateSqlList.add(updateSql);
						stat.executeUpdate(updateSql);
					} catch (Exception e) {
						faildnum++;
						logger.error(this.schema + "." + this.tblName + "第" + this.threadcount + "个线程提交"+counter+"条失败！"+e.getMessage());
					}
					counter = 0;
				}
			}
			
			if(counter > 0){
				try {
					target_pst.executeBatch();
					logger.info(this.schema + "." + this.tblName + "第" + this.threadcount + "个线程提交剩余的"+counter+"条成功！");
					//String updatecondition = StringUtils.getSqlByList(rownums, 900, "YCRRN");
					String updateSql = "UPDATE  \"LIBTM\".\"TMYCJLF\" SET YCBZ='Y' WHERE YCLNAME = '"+schema+"' AND YCFNAME = '"+tblName+"' AND YCRRN =" + row;
					logger.info(updateSql);
					updateSqlList.add(updateSql);
					stat.executeUpdate(updateSql);
				} catch (Exception e) {
					faildnum++;
					logger.error(this.schema + "." + this.tblName + "第" + this.threadcount + "个线程提交剩余的"+counter+"条失败！"+e.getMessage());
				}
				counter = 0;
			}
			
//			String deletesql = "DELETE FROM \"LIBTM\".\"TMYCJLF\" WHERE YCLNAME = '"+schema+"' AND YCFNAME = '"+tblName+"' AND YCRRN = " + this.rownum;
		} catch (Exception e) {
			logger.error("执行失败，错误原因："+e.getMessage());
			e.printStackTrace();
		}finally{
			try{
				if(rst != null){
					rst.close();
				}
				if(target_pst != null){
					target_pst.close();
				}
				if(statement != null){
					statement.close();
				}
				if(stat != null){
					stat.close();
				}
				if(conn != null){
					conn.close();
				}
			}catch(Exception e){
				e.printStackTrace();
			}
		}
	}
	
}
