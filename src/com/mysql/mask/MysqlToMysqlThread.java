package com.mysql.mask;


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
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.mysql.utils.TianjinCryptoClient;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
@SuppressWarnings("unchecked")
public class MysqlToMysqlThread extends DbToDbThread implements Runnable {


	Logger logger = Logger.getLogger(MysqlToMysqlThread.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	String databasecharacter=null;

	int pagingNumber=0;
	int logFlag=0;
	Logger task_logger = null;

	// ===== 天津公积金定制：脱敏前解密 =====
	/** 批量解密客户端（单例，复用 LRU 缓存与批量 HTTP 能力）。 */
	private final TianjinCryptoClient cryptoClient = TianjinCryptoClient.getInstance();
	/** 当前行号，用于流量日志采样。 */
	private long tjRowNo = 0L;
	/** 记录本行源数据，供"源数据->解密后->脱敏后"日志使用。 */
	private String tjSourceValue = null;

	public MysqlToMysqlThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
							  String sourceOwner, String sourceTable, String targetId,
							  String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
							  String realPath,String databasecharacter) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter=databasecharacter;
		task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}

	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker  ob = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = ob.makeMysqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	public String getPretreatSql(String targetOwner,String targetTable,List<TableColumnsTask> list){

		String pre_sql="insert into `" + targetOwner + "`.`" + targetTable+"`";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();

		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			target_insert_coulumn.append("`").append(column.getColumnName()).append("`").append(",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;
	}
	public void run() {



		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);

		//-----------------------------------------------------------------------------------
		boolean exceedAutoCheckNumber = false;//未脱敏数据量超过未脱敏阈值。
		boolean autoCheck = false;//是否开启自动复核。
		long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
		autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
		//------------------------------------------------------------------------------------

		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		boolean no_skip_dirty_data = true; //不过过脏数据
		boolean skip_dirty_data = false; //跳过脏数据
		//1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Connection targetConn = getDbConnection(this.targetId);



		if(null == sourceConn || null == targetConn){
			examineSqlException(9999,task.getId(), this.pool);
		}



		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		try {
			source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
		} catch (SQLException e2) {
			logger.error(">>>>>>>>>>>>>前提条件出错:",e2);
			task_logger.error(">>>>>>>>>>>>>前提条件出错:",e2);
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "前提条件异常:"+e2.getMessage());
			return;
		}

		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");


		String MYSQL_TEXT_XML_ENABLE = ParamUtil.getParamValue("MYSQL_TEXT_XML_ENABLE");
		//3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();

		// ===== 天津公积金定制：批量预取脱敏列密文，避免逐行请求加解密服务 =====
		try {
			List<String> maskCols = new ArrayList<String>();
			for (Object col : colNames) {
				if (col != null) maskCols.add(col.toString().toLowerCase());
			}
			cryptoClient.warmup(sourceConn, this.thread_sql, maskCols);
		} catch (Exception we) {
			logger.warn("天津公积金批量预取异常,降级为逐条解密:" + we.getMessage());
			task_logger.warn("天津公积金批量预取异常,降级为逐条解密:" + we.getMessage());
		}

		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());

		String target_insert_sql = this.getPretreatSql(targetOwner,targetTable,list);

		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"插入sql=:"+target_insert_sql);
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"插入sql=:"+target_insert_sql);

		try {
			target_pst= targetConn.prepareStatement(target_insert_sql);
			targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			logger.error(">>>>>>>>>>>预处理sql出现错误",e2);
			task_logger.error(">>>>>>>>>>>预处理sql出现错误",e2);
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, 0, "预处理sql异常:"+e2.getMessage());
			return;
		}
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long targetCount = 0L;
		long sourceCount = 0L;
		BigDecimal lValue = null;
		String retMessage = "";//返回信息
		try {
			long data_length = 1L;
			int noOfColumns = rsmd.getColumnCount();//列的数量
			String column ="";
			int dataType=0;
			OK:
			while ((source_rs != null) && (source_rs.next())) {
				data_length++;
				++sourceCount;
				++targetCount;
				++tjRowNo; // 天津公积金：行号用于日志采样
				if(pool.IS_POOL_STOP){
					break;
				}
				int index=-1;

				for (int count=1;count<=noOfColumns;count++) {
					column = rsmd.getColumnName(count);
					dataType = rsmd.getColumnType(count);
					//	logger.info("column===>"+column);
					column = column.toLowerCase();
					index=colNames.indexOf(column);
					//	logger.info("toLowerCasecolumn===>"+column+"|index==:"+index);
					try {
						if ((dataType == 12) || (dataType == 1)
								|| (dataType == -15)
								|| (dataType == -16)
								|| (dataType == -9)
								|| (dataType == -1)) {
							String strValue = "";

							if(dataType == -1){
								try{
									strValue = source_rs.getString(count);
								}catch(Exception e){
									logFlag++;
									if(20>=logFlag){
										logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:",e);
										task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:",e);
									}
									strValue ="";

								}
								//TODO 类型为text,内容为xml的则进行脱敏(dataType == -1)
								if(null!=MYSQL_TEXT_XML_ENABLE && "Y".equalsIgnoreCase(MYSQL_TEXT_XML_ENABLE)){
									String xmlStr = strValue;
									//判断为xml文件
									if(null!=xmlStr && xmlStr.indexOf("<?xml")!=-1){
										try {
											Document document = DocumentHelper.parseText(xmlStr);
											modifyXML(document);
											strValue = document.asXML();

										} catch (DocumentException e) {
											e.printStackTrace();
										}
									}



								}




							}else{
								strValue = source_rs.getString(count);
							}

							if(null==strValue){
								target_pst.setNull(count, 12);
								continue;
							}
							String strValue2 = "";
							if (index >= 0) {
								if ("".equals(strValue.trim())) {
									//strValue = " ";
									strValue2 = " ";
								}else{
									if("WE8ISO8859P1".equals(this.databasecharacter)){
										strValue = new String(strValue.getBytes("ISO-8859-1"),"GBK");
									}
									// ===== 天津公积金：脱敏前先解密 =====
									long tjDecStart = System.currentTimeMillis();
									String tjPlain = cryptoClient.decrypt(strValue);
									long tjDecMs = System.currentTimeMillis() - tjDecStart;
									long tjMaskStart = System.currentTimeMillis();
									strValue2 = clReader[index].encrypt(tjPlain);
									cryptoClient.logFlow(tableTask.getTableName(), pagingNumber, tjRowNo, column,
											strValue, tjPlain, strValue2, tjDecMs,
											System.currentTimeMillis() - tjMaskStart);
								}

								long notMaskingCount =
										Helper.autoStringCheckMasking(autoCheck, strValue, strValue2, column, this.task.getTaskName(),
												tableTask, clReader[index]);

								if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
									sourceCount = sourceCount-1;
									targetCount = targetCount-1;
									continue OK;
								}

								if(notMaskingCount>=noMaskingCount){
									sourceCount = sourceCount-1;
									targetCount = targetCount-1;
									exceedAutoCheckNumber = true;
									continue OK;
								}else{
									target_pst.setString(count, strValue2);
								}

								//	target_pst.setString(count,strValue2);
							}else{
								target_pst.setString(count,strValue);
							}
						}else if ((dataType == 2) || (dataType == 3)
								|| (dataType == 4) || (dataType == 5)
								|| (dataType == -5) || (dataType == -6)
								|| (dataType == 7) || (dataType == 6)
								|| (dataType == -7) || (dataType == 8)
								|| (dataType == 100) || (dataType == 101)) {

							//BigDecimal tempLV = source_rs.getBigDecimal(count);
							lValue = source_rs.getBigDecimal(count);
							if (lValue == null) {
								target_pst.setNull(count, -5);
							} else {
								try {
									if (index >= 0) {
										// ===== 天津公积金：脱敏前先解密 =====
										long tjDecStart = System.currentTimeMillis();
										String tjPlain = cryptoClient.decrypt(lValue.toString());
										long tjDecMs = System.currentTimeMillis() - tjDecStart;
										long tjMaskStart = System.currentTimeMillis();
										String tempLV = clReader[index].encrypt(tjPlain);
										BigDecimal lValue2 = new BigDecimal(tempLV);
										cryptoClient.logFlow(tableTask.getTableName(), pagingNumber, tjRowNo, column,
												lValue.toString(), tjPlain, tempLV, tjDecMs,
												System.currentTimeMillis() - tjMaskStart);

										long notMaskingCount =
												Helper.autoBigDecimalCheckMasking(autoCheck, lValue, lValue2, column, this.task.getTaskName(),
														tableTask, clReader[index]);

										if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;
										}

										if(notMaskingCount>=noMaskingCount){
											exceedAutoCheckNumber = true;
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;
										}
										target_pst.setBigDecimal(count,lValue2);
									}else{
										target_pst.setBigDecimal(count,lValue);
									}
								} catch (Exception e) {
									//if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
									//	target_pst.setNull(count, -5);
									//} else {
									throw new Exception(e.toString());
									//	}
								}

							}
						} else if ((dataType == 93) || (dataType == 91)){
							if(dataType == 93){
								Object ob = source_rs.getObject(count);
								if (ob == null) {
									target_pst.setNull(count, 93);
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
										//	target_pst.setTimestamp(count,_ts_value);

										long notMaskingCount =
												Helper.autoDateCheckMasking(autoCheck, ob, _ts_value, column, this.task.getTaskName(),
														tableTask, clReader[index]);

										if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;
										}

										if(notMaskingCount>=noMaskingCount){
											exceedAutoCheckNumber = true;
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;
										}else{
											target_pst.setTimestamp(count, _ts_value);
										}
									}else{
										target_pst.setObject(count, ob);
									}
								}
							}else{
								String type= rsmd.getColumnTypeName(count);
								if("YEAR".equalsIgnoreCase(type)){
									java.sql.Date dateValue = source_rs.getDate(count);
									if (source_rs.wasNull()) {
										target_pst.setNull(count, 91);
									} else {
										if (index >= 0) {
											try {
												dateValue = clReader[index]
														.encrypt(dateValue);
											} catch (Exception e) {
											}
										}
										SimpleDateFormat sdf = new SimpleDateFormat("yyyy");
										String dateVal= sdf.format(dateValue);
										target_pst.setString(count, dateVal);
									}
								}else{
									java.sql.Date dateValue = source_rs.getDate(count);
									if (source_rs.wasNull()) {
										target_pst.setNull(count, 91);
									} else {
										if (index >= 0) {
											try {
												dateValue = clReader[index]
														.encrypt(dateValue);
											} catch (Exception e) {
											}
										}
										target_pst.setDate(count, dateValue);
									}
								}
							}
						}else{
							if ((dataType == 2004) || (dataType == -4) || (dataType == -2)){
								Blob blob = source_rs.getBlob(count);
								if(null!=blob){
									InputStream inputStrm = blob.getBinaryStream();
									target_pst.setBinaryStream(count, inputStrm,(int) blob.length());
								}else{
									target_pst.setNull(count, 2004);
								}

							}else if (dataType == 2005) {
								Clob clob = source_rs.getClob(count);
								if(null!=clob){
									Reader reader = clob.getCharacterStream();
									target_pst.setCharacterStream(count, reader,(int) clob.length());
								}else{
									target_pst.setNull(count, 2005);
								}

							}else if (dataType == -3) {
								InputStream inputStream = source_rs.getBinaryStream(count);

								if(null!=inputStream){
									target_pst.setBinaryStream(count, inputStream,inputStream.available());
								}else{
									target_pst.setNull(count, -3);
								}

							}else if( dataType == -102 ){
								Timestamp ts = source_rs.getTimestamp(count);
								if(null!=ts){
									target_pst.setTimestamp(count, ts);
								}else{
									target_pst.setNull(count, -102);
								}

							}else{
								String strValue = source_rs.getString(count);
								String strValue2 = "";
								if (index >= 0) {
									if ("".equals(strValue.trim())) {
										target_pst.setString(count, strValue);
									} else {
										// ===== 天津公积金：脱敏前先解密 =====
										long tjDecStart = System.currentTimeMillis();
										String tjPlain = cryptoClient.decrypt(strValue);
										long tjDecMs = System.currentTimeMillis() - tjDecStart;
										long tjMaskStart = System.currentTimeMillis();
										strValue2 = clReader[index].encrypt(tjPlain);
										cryptoClient.logFlow(tableTask.getTableName(), pagingNumber, tjRowNo, column,
												strValue, tjPlain, strValue2, tjDecMs,
												System.currentTimeMillis() - tjMaskStart);

										long notMaskingCount =
												Helper.autoStringCheckMasking(autoCheck, strValue, strValue2, column, this.task.getTaskName(),
														tableTask, clReader[index]);

										if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;
										}

										if(notMaskingCount>=noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											exceedAutoCheckNumber = true;
											continue OK;
										}else{
											target_pst.setString(count, strValue2);
										}
									}
								}else{
									target_pst.setString(count, strValue);
								}

							}
						}
					}catch (Exception e) {
						retMessage = e.getMessage();
						logFlag++;
						if(20>=logFlag){
							logger.error("第"+count+"列"+column+";"+dataType+"类型异常:",e);
							task_logger.error("第"+count+"列"+column+";"+dataType+"类型异常:",e);
							e.printStackTrace();
						}
					}
				}

				try{
					target_pst.addBatch();

					if (data_length == (submit_num * submit_batch)) {
						submit_batch++;
						target_pst.executeBatch();
						targetConn.commit();
						logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+submit_num+"成功!");
						task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+submit_num+"成功!");
					}
					skip_dirty_data = true;

				}catch(SQLException e2){
					retMessage = e2.getMessage();
					e2.printStackTrace();
					no_skip_dirty_data =false;
					Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e2.getMessage());
					try {
						targetConn.rollback();
					} catch (SQLException e1) {
						e1.printStackTrace();
						Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
					}
					sourceCount = sourceCount-submit_num;


					examineSqlException(e2.getErrorCode(),task.getId(), this.pool);

					if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){
						throw new RuntimeException("不能跳过脏数据:"+e2.getMessage());
					}

				}

			}

			try{
				target_pst.executeBatch();
				targetConn.commit();
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+(data_length%submit_num)+"成功!");
				task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+(data_length%submit_num)+"成功!");
				skip_dirty_data = true;
			}catch(Exception e2){
				e2.printStackTrace();
				retMessage = e2.getMessage();
				no_skip_dirty_data =false;
				Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e2.getMessage());
				try {
					targetConn.rollback();
				} catch (SQLException e1) {
					Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
					e1.printStackTrace();
				}
				if(submit_num==1){
					sourceCount = sourceCount-1;
				}else{
					sourceCount = sourceCount-(data_length%submit_num);
				}
				if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){
					throw new RuntimeException("不能跳过脏数据:"+e2.getMessage());
				}

			}
		} catch (SQLException e) {
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
				e.printStackTrace();
				logger.error(this.targetOwner+this.targetTable,e);
				task_logger.error(this.targetOwner+this.targetTable,e);
			}
			//4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);

			try {
				targetConn.rollback();
			} catch (SQLException e1) {
				e1.printStackTrace();
			}
			examineSqlException(e.getErrorCode(),task.getId(), this.pool);
		} finally {
			//线程结束后处理


			if("Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){


				if(autoCheck){//开启自动复核   可能所有数据都复核不通过，都丢失，但是阈值未到 也算成功
					//跳过脏数据
					if(skip_dirty_data){   //true 有一个提交批次成功！！！skip_dirty_data =true
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						if(exceedAutoCheckNumber){  //false 复核不通过
							super.updateTablePagingStatus(tablePaging_id, 3);
							super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
						}else{
							super.updateTablePagingStatus(tablePaging_id, 2);
							updateRepeatValue( list, targetConn,target_pst);
						}


					}else{  //false
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}

				}else{

					//跳过脏数据
					if(skip_dirty_data){   //true 有一个提交批次成功！！！skip_dirty_data =true
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(tablePaging_id, 2);
						updateRepeatValue( list, targetConn,target_pst);
					}else{  //false
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}

				}






			}else{//不跳过脏数据


				if(autoCheck){//开启自动复核   可能所有数据都复核不通过，都丢失，但是阈值未到 也算成功


					if(exceedAutoCheckNumber){  //false   //有一个提交批次失败！！！pulled_data_flag =false
						super.updateTablePagingStatus(tablePaging_id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
					}else{
						if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
							//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
							super.updateTablePagingStatus(tablePaging_id, 3);
							super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
						}else{  //true
							//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
							super.updateTablePagingStatus(tablePaging_id, 2);
							updateRepeatValue( list, targetConn,target_pst);
						}
					}



				}else{
					if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}else{  //true
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(tablePaging_id, 2);
						updateRepeatValue( list, targetConn,target_pst);
					}
				}

			}


			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			task_logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");

			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
			logger.debug(onThreadFinished);
			task_logger.debug(onThreadFinished);

			//6.释放资源
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
				}
				if (null != source_rs) {
					source_rs.close();
				}
				if (null != source_st) {
					source_st.close();
				}
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
				}
				if(null != target_pst){
					target_pst.close();
					target_pst = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		// ===== 天津公积金：输出解密链路汇总统计 =====
		cryptoClient.logSummary(this.tableTask.getTableName(), this.pagingNumber);
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}



	/**
	 * @param
	 */

	public Document modifyXML(Document document) {
		/** 先用xpath查找对象 */
		//List list = document.selectNodes("/books/book/@show");

		List<String> xpaths = getExcelData();
		for(Iterator it= xpaths.iterator();it.hasNext();){

			String xpath = (String) it.next();

			List list = document.selectNodes(xpath);
			Iterator iter = list.iterator();
			while (iter.hasNext()) {
				Element element = (Element) iter.next();
				//System.out.println(element.getName()+";"+element.getText());
				element.setText("");//现在逻辑是将xpath得到的值置为空
			}

		}


		return document;
	}
	public List<String> getExcelData(){
		//从excel中得到xml脱敏的xpath
		List<String> list = new ArrayList<String>();
		List<String[]> rows;
		try {
			rows = ExcelUtil.readExcel2007Onesheet("/usr/tmp/xml.xlsx","Sheet1", 1);
			for(Iterator it = rows.iterator();it.hasNext();){
				String[] s = (String[]) it.next();
				String value = s[0];
				list.add(value);

			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return list;
	}
	/**
	 * 重复值屏蔽算法
	 */
	private void  updateRepeatValue(List<TableColumnsTask> columnsTasks,Connection targetConn,PreparedStatement target_pst) {
		//通过表任务id获取脱敏列和算法名称
		// List<Map<String,String>> list =tctm.getMaskColsAndRuleName(tableTask.getTableId());
		String uniqueKey="";
		boolean flag=false;
		int index=0;
		if(columnsTasks!=null&&columnsTasks.size()>0) {
			//获取主键
			for(TableColumnsTask columnsTask:columnsTasks) {
				if("Y".equals(columnsTask.getPkFlag())) {
					uniqueKey=columnsTask.getColumnName();
					index++;
				}
			}
			if(index>1||index==0) {
				logger.error("重复值屏蔽算法,暂时不支持无主键与多主键！");
				task_logger.error("重复值屏蔽算法,暂时不支持无主键与多主键！");

				return;
			}
			SecurityRulesMapper securityRulesMapper = (SecurityRulesMapper) SpringUtil.getBean("securityRulesMapper");
			for(TableColumnsTask columnsTask:columnsTasks) {
				if("MASKING".equals(columnsTask.getBussineType())) {
					SecurityRules	securityRule=securityRulesMapper.selectByPrimaryKey(columnsTask.getSecurityRuleId());
					if(securityRule.getSecurityRuleName().contains("重复值屏蔽")
							||(securityRule.getDescription()!=null&&securityRule.getDescription().contains("重复值屏蔽"))
					) {
						StringBuffer sql=new StringBuffer();
						try {

							sql.append("UPDATE `")
									.append(tableTask.getTargetTableOwner())
									.append("`.`")
									.append(tableTask.getTargetTableName())
									.append("` SET`")
									.append(columnsTask.getColumnName())
									.append("` = NULL WHERE `")
									.append(uniqueKey)
									.append("` NOT IN ( SELECT `")
									.append(uniqueKey)
									.append("` FROM ( SELECT min(`")
									.append(uniqueKey)
									.append("`) AS ")
									.append(uniqueKey)
									.append(" FROM `")
									.append(tableTask.getTargetTableOwner())
									.append("`.`")
									.append(tableTask.getTargetTableName())
									.append("` GROUP BY `")
									.append(columnsTask.getColumnName())
									.append("`) AS T)");
							int resInt=	target_pst.executeUpdate(sql.toString());
							targetConn.commit();
							logger.info("重复值屏蔽,执行sql:"+sql+"。成功:"+resInt);
							task_logger.info("重复值屏蔽,执行sql:"+sql+"。成功:"+resInt);
						} catch (SQLException e) {
							logger.error("重复值屏蔽算法,异常"+sql,e);
							task_logger.error("重复值屏蔽算法,异常"+sql,e);
							e.printStackTrace();
						}
					}
				}
			}
		}

	}

	public static void main(String[] arg){
		System.out.println("1");
	}
}
