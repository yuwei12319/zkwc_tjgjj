package plugin.mask;


import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import org.apache.log4j.Logger;

import plugin.util.FileUtil;
import plugin.util.JavaShellUtil;
import beans.JavaClassReaderInterface;

import com.core.mask.DbtoFileThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.PubMethod;
import com.zhhr.util.SpringUtil;

public class Db2ToFileThread extends DbtoFileThread implements Runnable {


	Logger logger = Logger.getLogger(Db2ToFileThread.class);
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
	File file;
	String delimiter = null;//分隔字符
	List<String> writeToDiskList = new ArrayList<String>();
	String retMessage = null;
	boolean whetherCreateColumnName = false;
	
	public Db2ToFileThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter,File file,String delimiter, boolean whetherCreateColumnName) {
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
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName= whetherCreateColumnName;
	}

	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}

	public void run() {
		//如果是无头文件有列名则在第一个文件中写入列明
		//if(this.pagingNumber == 0&&this.whetherCreateColumnName){
		if(this.whetherCreateColumnName){
			super.writeHeaderColumnNameToFile(this.delimiter,this.tableTask,this.databasecharacter,this.file);
		}
	   logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
	   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Statement source_st = null; 
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		try {
			source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
		} catch (SQLException e2) {
			logger.error(">>>>>>>>>>>>>前提条件出错:"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			return;
		}
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.paramMap.get("LOG_FILE_PATH");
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
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long sourceCount = 0L;
		retMessage = "";
		String doubleQuote = "\"";
		try {
			long data_length = 0L;
			int noOfColumns = rsmd.getColumnCount();//列的数量
			String column ="";
			int dataType=0;
			//Long  currentAmount = 0l;
			while ((source_rs != null) && (source_rs.next())) {

				data_length++;
				++sourceCount;
				if (pool.IS_POOL_STOP) {
					break ;
				}
				int index = -1;
				String maskedString = "";// 脱敏后的字符串
				for (int count = 1; count <= noOfColumns; count++) {

					dataType = rsmd.getColumnType(count);
					column = rsmd.getColumnName(count);
					index = colNames.indexOf(column);

					if ((dataType == 2) || (dataType == 3)
							|| (dataType == 4) || (dataType == 5)
							|| (dataType == -5) || (dataType == -6)
							|| (dataType == 7) || (dataType == 6)
							|| (dataType == -7) || (dataType == 8)
							|| (dataType == 100) || (dataType == 101)) {
						BigDecimal lValue = source_rs.getBigDecimal(count);
						if (source_rs.wasNull()) {
							maskedString += delimiter;
						} else {
							if (lValue == null) {
								maskedString += delimiter;
							} else {
								try {
									if (index >= 0) {
										long tempLV = clReader[index]
												.encrypt(lValue.longValue());
										lValue = BigDecimal.valueOf(tempLV);
									}
									maskedString += lValue + delimiter;
								} catch (Exception e) {
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							}
						}

					} else if ((dataType == 93) || (dataType == 91)) {
						if (dataType == 93) {
							Object ob = source_rs.getObject(count);
							try {
								if (ob == null) {
									maskedString += delimiter;
								} else {
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(
												clReader[index]
														.encrypt(
																(Date) source_rs
																		.getDate(count))
														.getTime());
										maskedString += _ts_value
												+ delimiter;
									} else {
										maskedString += ob.toString()
												+ delimiter;
									}
								}
							} catch (Exception e) {
								e.printStackTrace();
								try {
									throw new Exception(e.toString());
								} catch (Exception e1) {
									e1.printStackTrace();
								}
							}
						} else {
							java.sql.Date dateValue = source_rs
									.getDate(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								if (index >= 0) {
									String strValue = dateValue.toString();
									if ("".equals(strValue.trim())) {
										maskedString += delimiter;
									} else {
										try {
											dateValue = clReader[index]
													.encrypt(dateValue);

											maskedString += dateValue
													.toString()
													+ delimiter;
										} catch (Exception e) {
											e.printStackTrace();
											try {
												throw new Exception(e
														.toString());
											} catch (Exception e1) {
												e1.printStackTrace();
											}
										}
									}
								} else {
									maskedString += dateValue.toString()
											+ delimiter;
								}
							}
						}
					} else {
						if ((dataType == 12) || (dataType == 1)
								|| (dataType == -15) || (dataType == -16)
								|| (dataType == -9)) {
							String strValue = source_rs.getString(count);

							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								try {
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											maskedString += doubleQuote + doubleQuote + delimiter;
										} else {
											strValue = clReader[index]
													.encrypt(strValue);
											maskedString += doubleQuote + strValue + doubleQuote
													+ delimiter;
										}
									} else {
										maskedString += doubleQuote + strValue + doubleQuote
												+ delimiter;
									}
								} catch (Exception e) {
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							}

						} else if (dataType == -1) {
							String strValue = source_rs.getString(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								try {
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											maskedString += doubleQuote + doubleQuote + delimiter;
										} else {
											strValue = clReader[index]
													.encrypt(strValue);
											maskedString += doubleQuote +strValue + doubleQuote
													+ delimiter;
										}
									} else {
										maskedString += doubleQuote +strValue + doubleQuote
												+ delimiter;
									}
								} catch (Exception e) {
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							}

						} else if (dataType == 2004) {
							Blob blob = source_rs.getBlob(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								String t = "";
								try {
									t = new String(blob.getBytes(1L,
											(int) blob.length()), databasecharacter);
								} catch (UnsupportedEncodingException e) {
									e.printStackTrace();
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
								maskedString += t + delimiter;
							}
						} else if (dataType == 2005) {
							Clob clob = source_rs.getClob(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								maskedString += getStringByClob(clob)
										+ delimiter;
							}
						} else if (dataType == -4 || dataType == -2 || dataType == -3) {
							InputStream is = source_rs.getBinaryStream(count);
							if (source_rs.wasNull())
								maskedString += delimiter;
							else
								maskedString += getStringByIs(is) + delimiter;
						}  else if (dataType == -1) {
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								maskedString += "" + delimiter;
							}
						} else if (dataType == 1111) {
							String bb = source_rs.getString(count);
							if (source_rs.wasNull())
								maskedString += delimiter;
							else
								maskedString += bb + delimiter;
						} else {
							String strValue = source_rs.getString(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								if (index >= 0) {
									if ("".equals(strValue.trim())) {
										maskedString += delimiter;
									} else {
										try {
											strValue = clReader[index]
													.encrypt(strValue);
											maskedString += strValue
													+ delimiter;
										} catch (Exception e) {
											e.printStackTrace();
											try {
												throw new Exception(e
														.toString());
											} catch (Exception e1) {
												e1.printStackTrace();
											}
										}
									}
								} else {
									maskedString += strValue + delimiter;
								}
							}
						}
					}

				}
				// 结果集中一行数据拼接的字符串添加到数组
				// 回车 换行
				maskedString = maskedString.replace("\n", "").replace("\r",
						"");
				maskedString = maskedString.substring(0, maskedString
						.lastIndexOf(delimiter));

				writeToDiskList.add(maskedString);
				maskedString = null;
				if (data_length == (submit_num * submit_batch)) {
					submit_batch++;
					writeStringListToDisk(writeToDiskList,
							databasecharacter, this.file);
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程提交了:"+writeToDiskList.size());
					writeToDiskList.clear();
				}

			}
			if(writeToDiskList.size()>0&&writeToDiskList.size()<submit_num){
				writeStringListToDisk(writeToDiskList,databasecharacter,this.file);
				writeToDiskList.clear();
				writeToDiskList = null;
			}
			super.updateTablePagingStatus(tablePaging_id, 2);
		} catch (Exception e) {
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				e.printStackTrace();
				logger.error(this.targetOwner+this.targetTable+e.getMessage());
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
		} finally {
            //线程结束后处理
			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			boolean onThreadFinished = onThreadFinished(tableTask,task,sourceConn);
			logger.debug(onThreadFinished);
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			if (null != source_rs) {
				try {
					source_rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (null != source_st) {
				try {
					source_st.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			
			
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}
	

	/**
	 * 线程结束（设置表状态）
	 * @param targetTable 
	 * @param targetOwner 
	 * @param targetConn 
	 * @param sourceTable 
	 * @param sourceOwner 
	 * @return
	 */
	@Override
	public boolean onThreadFinished(TableTask tableTask, Task task ,Connection sourceConn){
		
		String tableId = tableTask.getTableId();
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableId)){
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			TableTask table = new TableTask();
			table.setTableId(tableId);
			table.setEndDate(new java.util.Date());
			//分页表状态：1执行中；2成功；3失败；
			int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
			if(fail_executed>=1){//有一条失败就算失败！！！
				table.setStatus(5);
				TableTaskManager.updateTableTask(table);
				logger.info("<"+tableTask.getTableName()+">脱敏失败");
			}else{
				table.setStatus(4);
				TableTaskManager.updateTableTask(table);
				logger.info("<"+tableTask.getTableName()+">脱敏成功");
				
				try {//生成load脚本，并执行
					loadFileToDb2();
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				}
		}
		return true;
	}
	
	/**
	 * 脫敏到文件后，通过load脚本导入到数据库
	 * @author zhanglq
	 * @throws Exception 
	 * @date 2017-3-24
	 * 	syscat.columns	GENERATED	IDENTITY	ROWCHANGETIMESTAMP		
		tabname	列名		
		表1	1	A	N	N	modified by generatedoverride
		表2	2	A	N	Y	modified by  ROWCHANGETIMESTAMPOVERRIDE
		表3	3	A	Y	N	modified by  identityoverride
		表4		A	N	N	modified by  generatedoverride identityoverride
				A	Y	N		
		表5		D	Y	N	modified by  identityoverride
		表6		D	N	N	modified by  generatedoverride
		
		#!/bin/sh  
		. ~/.bash_profile
		db2 "connect to sample  user db2inst1 using 123456" > /dev/null
		db2 "load client  from  employees1.del of del   modified by ROWCHANGETIMESTAMPOVERRIDE insert  into DB2INST1.employees1 nonrecoverable"
		# db2 "set integrity for DB2INST1.employees1  IMMEDIATE CHECKED "
		db2 "connect reset" > /dev/null
		~ 
	 */
	private void loadFileToDb2() throws Exception {
		
		String user = "db2inst1";
		String pwd = "123456";
		String database = "sample";
		Connection con = null;
		// 获取源与目标IP地址,用户名，密码
		String[] modifyTypes = new String[]{"generatedoverride","ROWCHANGETIMESTAMPOVERRIDE",
				"identityoverride","generatedoverride identityoverride"};
		
		String modifyType = modifyTypes[0];
		
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.sourceId);
		//=================判断modified by类型======================
		 String querySql = "select GENERATED,IDENTITY,ROWCHANGETIMESTAMP from SYSCAT.COLUMNS where LOWER(tabschema)=LOWER('"+this.sourceOwner+"') and  LOWER(TABNAME)=LOWER('"+this.sourceTable+"') and GENERATED in('A','D')";
		 try {
			 ConnectionBroker connectionBroker = new ConnectionBroker();
			 con = connectionBroker.makeConnection(sourceTargetDef.getSourceTargetId(), null);
			 List<LinkedHashMap<String,String>> genList = DBUtils.queryListMap(querySql, con);
			 
			 if(null!=genList && genList.size()>0){//包含GENERATED
				 String all2 = "";
				 for(int i=0;i<genList.size();i++){
					 LinkedHashMap<String, String> m = genList.get(i);
					 String gen = m.get("GENERATED");
					 String iden = m.get("IDENTITY");
					 String rowch = m.get("ROWCHANGETIMESTAMP");
					 String all = gen + iden + rowch;
					 System.out.println(">>>all>>:"+all);
					 all2 +=all;
					 if("ANN".equals(all) || "DNN".equals(all)){
						 modifyType = modifyTypes[0];
					 }else if("AYN".equals(all) || "DYN".equals(all)){
						 modifyType = modifyTypes[2];
					 }else if("ANY".equals(all) ){
						 modifyType = modifyTypes[1];
					 }
					 
				 }
				 if(genList.size()>1){
					 System.out.println(">>>all2>>:"+all2);
					 if("ANNAYN".equals(all2)||"AYNANN".equals(all2)){
						 modifyType = modifyTypes[3];
					 }
				 }
			 }
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			 con.close();
		}

		//============查询库名，用户名，密码==================
		 
		 user = sourceTargetDef.getDatabaseUser();
		 String srcPasswd = "";
		 StringEncrypter encrDecr = null;
		 encrDecr = new StringEncrypter("DESede");
		 srcPasswd = sourceTargetDef.getDatabasePassword();
		 pwd = encrDecr.decrypt(srcPasswd);
		 database = sourceTargetDef.getDatabaseName();
		 //合并文件。。。。

		
		String maskFilePath  = this.targetOwner + this.tableTask.getTableOwner()+File.separator+this.tableTask.getTableName();
//		String scPath  = this.tableTask.getTargetTableOwner()+this.tableTask.getTableOwner()+File.separator+this.tableTask.getTableName();
		File file = new File(maskFilePath);
		
		List<String> fs = new ArrayList<String>();
		for(File f: file.listFiles()){
			if(f.isFile())
				fs.add(f.getCanonicalPath()) ;
		}
		String[] fl = new String[fs.size()];
		for(int i = 0; i<fs.size(); i++){
			fl[i] = fs.get(i);
		}
		
		String maskFileName = this.tableTask.getTargetTableName();
		String fileName = maskFilePath+"/Merge/"+maskFileName;//this.targetFilePath + this.targetTableName;
		File dirFile=new File(maskFilePath+"/Merge/");
		File file1=new File(fileName);
		boolean isDirExists = dirFile.exists();
//		if(isDirExists){
//			dirFile.delete();
//		}
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		boolean isExists = file1.exists();
		if(isExists){//文件存在,删除
			file1.delete();
		}
		file1.createNewFile();//创建文件
		FileUtil.mergeFiles(fileName,fl);
		
		
		if("BP_CHCSTINF".equals(this.sourceTable)){
			modifyType = "generatedignore";
		}
		
		String codepage = ParamUtil.paramMap.get("DB2_CODEPAGE");
		logger.info("====codepage====" +codepage);
		if(PubMethod.isEmpty(codepage)){
			codepage = "";
		}
		
		String strLineSp = " \n";
		StringBuffer sb = new StringBuffer();
		sb.append("#!/bin/sh").append(strLineSp);
		sb.append(". ~/.bash_profile").append(strLineSp);
//		sb.append("su - appmon <<EOF").append(strLineSp);
		sb.append("db2 \"connect to "+database+"  user "+user+" using "+pwd+"\" > /dev/null").append(strLineSp);
//		sb.append("db2 \"truncate table "+this.sourceOwner+"."+this.sourceTable+" immediate\"").append(strLineSp);
		sb.append("db2 \"load from  /dev/null of del terminate into "+this.sourceOwner+"."+this.sourceTable+" \"").append(strLineSp);
		sb.append("db2 \"reorg table "+this.sourceOwner+"."+this.sourceTable+" \"").append(strLineSp);
		sb.append("db2 \"load client  from  "+fileName+" of del   modified by "+codepage+"  "+modifyType+"  insert  into "+this.sourceOwner+"."+this.sourceTable+" nonrecoverable\"").append(strLineSp);
//		sb.append("db2 \"load client  from  "+fileName+" of del   modified by "+modifyType+" messages "+fileName+".msg  insert  into "+this.sourceOwner+"."+this.sourceTable+" nonrecoverable\"").append(strLineSp);
		sb.append("# db2 \"set integrity for "+this.sourceOwner+"."+this.sourceTable+"  IMMEDIATE CHECKED \"").append(strLineSp);
		sb.append("db2 \"connect reset\" > /dev/null").append(strLineSp);
		sb.append("~").append(strLineSp);
//		sb.append("EOF").append(strLineSp);
		//EBANK5.BP_CHCSTINF
		
		FileUtil.mkdirFolder(maskFilePath+"/Merge/");
		String shellFileName = maskFilePath+"/Merge/script_"+maskFileName;
		try {
			OutputStream os = new FileOutputStream(new File(shellFileName+".sh"));
			os.write(sb.toString().getBytes());
			os.flush();
			os.close();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		JavaShellUtil javaShellUtil = new JavaShellUtil();
		try {
			javaShellUtil.setLogFile(shellFileName+"_");//.setBasePath(this.targetFilePath +"/shell/");
			int success = javaShellUtil.executeShell("sh "+shellFileName+".sh");
			System.out.println("load脚本已执行");
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
}
