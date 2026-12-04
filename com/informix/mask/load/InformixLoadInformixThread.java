package com.informix.mask.load;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.OutputStreamWriter;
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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * informix  库到文件脱敏 然后再导入到目标库
 * 生成无头文件无列名 然后导入到数据库
 * @author zhangxiaoshan
 *
 */
public class InformixLoadInformixThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(InformixLoadInformixThread.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	private String tableName;//原表名
	private long pagingNumber;
	//需要修改
	//static final String delimiter =FileUtils.getFileSeparator("0x01");
	static final String delimiter ="|";
	String databasecharacter=null;
	String transferFilePath =null;
	File file = null;
	List<String> writeToDeskList = new ArrayList<String>();
	//需要修改 
	int logFlag=0;
	public InformixLoadInformixThread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String transferFilePath,String databasecharacter) {
		this.pagingNumber = i;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.tableName = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
		this.transferFilePath = transferFilePath;
	}

	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeInformixConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings({"unchecked","unused"})
	public void run() {

			
		   logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		   
		   boolean no_skip_dirty_data = true; //不过过脏数据
		   boolean skip_dirty_data = false; //跳过脏数据
		   
		   SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef std = stdm.selectByPrimaryKey(targetId);
			StringEncrypter stringEncrypter = null;
			try {
				stringEncrypter = new StringEncrypter("DESede");
			} catch (EncryptionException e3) {
				e3.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,e3.getMessage());
			}
			String pwd = std.getDatabasePassword();
			try {
				pwd = stringEncrypter.decrypt(pwd);
			} catch (EncryptionException e3) {
				e3.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"解密数据库密码异常:"+e3.getMessage());
			}
			String serverName = std.getMachineName();
			String userName = std.getDatabaseUser();
			String databaseInformix = std.getDatabaseName();
		   //文件路径和文件名称
		   String loadFile = this.transferFilePath+databaseInformix+tableName+pagingNumber+".unl";
		   
		   file = new File(loadFile);
		   if(file.exists()){
			   file.delete();
		   }
		   try {
			file.createNewFile();
		   } catch (IOException e1) {
			   logger.info("this.transferFilePath 无操作权限");
				e1.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"无操作权限:"+e1.getMessage());
		   }
		   FileInputStream is = null;
		   InputStreamReader isr = null;
		   LineNumberReader bufReader = null;
	        //1.获取连接,定义变量,提取本次执行的前提条件
			Connection sourceConn = getDbConnection(this.sourceId);
			Connection targetConn = getDbConnection(this.targetId);
			Statement source_st = null;
			PreparedStatement target_pst = null;
			ResultSet source_rs = null;
			ResultSetMetaData rsmd = null;
			try {
				source_st = sourceConn.createStatement();
				source_rs = source_st.executeQuery(this.thread_sql);
				rsmd = source_rs.getMetaData();
			} catch (SQLException e2) {
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e2.getMessage());
				super.updateTablePagingStatus(tablePaging_id, 3);
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"前提条件异常:"+e2.getMessage());
				return;
			}
			
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
			String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			MaskingInfo maskingInfo = null;
			Helper helper = new Helper();
			try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
			} catch (IOException e) {
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e.getMessage());
				e.printStackTrace();
				RetMsg retMsg = new RetMsg();
				retMsg.setRetCode("9972");
				retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
				super.updateTablePagingStatus(tablePaging_id, 3);
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取算法信息异常:"+e.getMessage());
				return;
			}
			List colNames = (List)maskingInfo.getMaskCols();
			JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
			long submit_num = tableTask.getSubmitNumber(); // 批量提交数
			long submit_batch = 1; // 提交批次
			long targetCount = 0L;
			String retMessage = "";//返回信息
			try {
				long data_length = 0L;
				int noOfColumns = rsmd.getColumnCount();//列的数量
				String column ="";
				int dataType=0;
				String ColumnTypeName="";
				
				long new_data_length=0L;
				while ((source_rs != null) && (source_rs.next())) {
					data_length++;
					targetCount++;
					if(pool.IS_POOL_STOP){
						break;
					}
					int index=-1;
					String maskedString = "";// 脱敏后的字符串
					for (int count=1;count<=noOfColumns;count++) {
						 column = rsmd.getColumnName(count);
						 dataType = rsmd.getColumnType(count);
						
						index=colNames.indexOf(column);
						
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
											logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:"+e.getMessage());
										}
										strValue ="";
										
									}
									 
								}else{
									 strValue = source_rs.getString(count);
								}
								
									if(null==strValue){
										maskedString += delimiter;
										continue;
									}
									
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											strValue = " ";
										}else{
											if("WE8ISO8859P1".equals(this.databasecharacter)){
												strValue = new String(strValue.getBytes("ISO-8859-1"),"GBK");
											}
											strValue = clReader[index].encrypt(strValue);
										}
										maskedString += strValue+delimiter;
									}else{
										maskedString += strValue+delimiter;
									}
							}else if ((dataType == 2) || (dataType == 3)
									|| (dataType == 4) || (dataType == 5)
									|| (dataType == -5) || (dataType == -6)
									|| (dataType == 7) || (dataType == 6)
									|| (dataType == -7) || (dataType == 8)
									|| (dataType == 100) || (dataType == 101)) {
								
								BigDecimal tempLV = source_rs.getBigDecimal(count);
								if (tempLV == null) {
									maskedString += delimiter;
								} else {
										if (index >= 0) {
											long temp = clReader[index].encrypt(tempLV.longValue());
											tempLV = BigDecimal.valueOf(temp);
										}
										maskedString += tempLV+delimiter;
								}
							}else if ((dataType == 93) || (dataType == 91) || (dataType == -101) || (dataType == -102)){
								if(dataType == 93){
									Timestamp ob = source_rs.getTimestamp(count);
									if (ob == null) {
										maskedString += delimiter;
									}else{
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
											maskedString += _ts_value+delimiter;
										}else{
											maskedString += ob+delimiter;
										}
										
									}
								}else if(dataType == 91){
									java.sql.Date dateValue = source_rs.getDate(count);
									if (source_rs.wasNull()) {
										maskedString += delimiter;
									} else {
										if (index >= 0) {
											try {
												dateValue = clReader[index]
												                     .encrypt(dateValue);
												maskedString += dateValue+delimiter;
											} catch (Exception e) {
											}
										}else{
											maskedString += dateValue+delimiter;
										}
									}
								}else if(dataType == -101){
									Timestamp ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getTimeZone("GMT")));
									if (ob == null) {
										maskedString += delimiter;
									}else{
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
											maskedString += _ts_value+delimiter;
										}else{
											maskedString += ob+delimiter;
										}
									}
								}else if(dataType == -102){
									Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getDefault()));
									if (ob == null) {
										maskedString += delimiter;
									}else{
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
											maskedString += _ts_value+delimiter;
										}else{
											maskedString += ob+delimiter;
										}
									}
								}
									
							}else{
								 if ((dataType == 2004) || (dataType == -2)){
									
									Blob blob = source_rs.getBlob(count);
									if(null!=blob){
										String t = new String(blob.getBytes(1L, (int) blob.length()),"utf-8");
										maskedString += t+delimiter;
									}else{
										maskedString += delimiter;
									} 
								}else if (dataType == 2005 || (dataType == -4)) {
									InputStream inputStream = null;
									try {
										inputStream = source_rs.getBinaryStream(count);
										if (null != inputStream) {
											String t = OracleHelper.getStringByIs(inputStream);
											maskedString += t+delimiter;
										} else {
											maskedString += delimiter;
										}
									} catch (Exception e) {
										e.printStackTrace();
									}
								}else if (dataType == -3) {
									InputStream inputStream = source_rs.getBinaryStream(count);
									
									if(null!=inputStream){
										maskedString += "" +delimiter;
									}else{
										maskedString += delimiter;
									}
									
								}
								else{
									String strValue = source_rs.getString(count);
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											strValue = " ";
										} else {
											strValue = clReader[index].encrypt(strValue);
										}
										if (strValue.length() < 1) {
											strValue = " ";
										}
									}
									maskedString += strValue +delimiter;
								}
							}
						}catch (Exception e) {
							retMessage = e.getMessage();
							logFlag++;
							if(20>=logFlag){
								logger.error("第"+count+"列"+column+";"+dataType+"类型异常:"+e.getMessage());
								e.printStackTrace();
							}
							
						}
					}
					//结果集中一行数据拼接的字符串添加到数组
					maskedString = maskedString.replace("\n", "").replace("\r", "");
					//maskedString = maskedString.substring(0, maskedString.lastIndexOf(delimiter));
					
					writeToDeskList.add(maskedString);
					maskedString = null;
					if (data_length == (submit_num * submit_batch)) {
						submit_batch++;
						writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
						logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程写入文件:"+writeToDeskList.size());
						writeToDeskList.clear();
					}
				}
				if(writeToDeskList.size()>0&&writeToDeskList.size()<submit_num){
					writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程写入文件:"+writeToDeskList.size());
					writeToDeskList.clear();
					writeToDeskList = null;
				}
				System.out.println(this.file.getAbsolutePath());
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程写入文件完成");
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程开始创建脚本");
				//文件写入结束
				//开始写脚本
				
				File[] files = createShell(this.file,this.transferFilePath,databaseInformix+tableName+pagingNumber,databaseInformix, tableName,serverName,userName,pwd);
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程创建脚本成功");
				//启动脚本命令
				
				
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程load命令执行开始");
				//执行脚本本
				
				String chmod = "chmod 777 "+this.file.getAbsolutePath().substring(0,this.file.getAbsolutePath().lastIndexOf("."))+"*";
				Process proc=null;
				proc = Runtime.getRuntime().exec(chmod);
				//等待脚本执行结束
				proc.waitFor();
				String  startShell = "sh "+files[1].getAbsolutePath();
				proc = Runtime.getRuntime().exec(startShell);
				//等待脚本执行结束
				proc.waitFor();
				
				//将创建的脚本删除
				for(int i=0;i<files.length;i++){
					if(files[i].exists()){
						System.out.println(files[i].getAbsolutePath());
						files[i].delete();
						logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"删除脚本成功");
					}
				}
				//执行脚本结束
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程load命令执行结束");
				
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程导入:"+data_length);
				super.updateTablePagingStatus(tablePaging_id, 2);
				
				
				
			} catch (Exception e) {
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, e.getMessage());
				super.updateTablePagingStatus(tablePaging_id, 3);
			} finally {
				super.superupdateTableTaskCount(this.tableTask.getTableId(),targetCount);
				
				
				boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
				//6.释放资源
				try {
					if (null != sourceConn && !sourceConn.isClosed()) {
						sourceConn.close();
						sourceConn =null;
					}
					if (null != source_rs) {
						source_rs.close();
						source_rs = null;
					}
					if (null != source_st) {
						source_st.close();
						source_st = null;
					}
					if(null != target_pst){
						target_pst.close();
						target_pst = null;
					}
					if (null != targetConn && !targetConn.isClosed()) {
						targetConn.close();
						targetConn = null;
					}
					if(is!=null){
						try {
							is.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
						is = null;
					}
					if(isr!=null){
						try {
							isr.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
						isr = null;
					}
					if(bufReader!=null){
						try {
							bufReader.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
						bufReader = null;
					}
				} catch (SQLException e) {
					logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e.getMessage());
					e.printStackTrace();
				}
			}
			
			if(this.file!=null&&this.file.exists()){
				this.file.delete();
				logger.info(this.file.getAbsolutePath()+"删除成功");
			}
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
		
	}	
	
	
	
	public  String getStringByClob(Clob clob){
		 Reader inputStrm = null;
		 char[] c =null;
		 try {
			inputStrm = clob.getCharacterStream();
			  c=new char[(int)clob.length()];
			  inputStrm.read(c);
			  
		} catch (SQLException e) {
			logger.info(" Clob 转String异常"+e.toString());
		} catch (IOException e) {
			logger.info(" Clob 转String异常"+e.toString());
		}finally{
			try {
				inputStrm.close();
				inputStrm=null;
			} catch (IOException e) {
				logger.info(" Clob 转String异常"+e.toString());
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
	public  String getStringByIs(InputStream is){
		String line ="";
		
		 BufferedReader reader1 = new BufferedReader(new InputStreamReader(is));
	  	 StringBuffer sbs = new StringBuffer("");
	  	 
	  	 try {
			while((line=reader1.readLine())!=null){
				sbs.append(line);
			 }
		} catch (IOException e) {
			return "";
		}
		return "".equals(sbs.toString())?" ":sbs.toString();
		
	}
	
	/**
	 * 根据字符串的数组和字符集，写入文件的对象
	 * 向指定文件写数据
	 */
	public boolean writeStringListToDisk(List<String> list,String characterSet,File file){
		
		boolean isSuccess = false;

		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(file.getAbsolutePath(),true);
			osw = new OutputStreamWriter(fos,characterSet);
			bw = new BufferedWriter(osw);
			for(int i =0;i<list.size();i++){
				bw.write(list.get(i)+"\r\n");
			}
			
			bw.flush();
			isSuccess = true;
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(null!=fos){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				fos = null;
			}
			if(null!=osw){
				try {
					osw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				osw = null;
			}
			if(null!=bw){
				try {
					bw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				bw = null;
			}
		}

		
		return isSuccess;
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
		logger.info(sql);
		
		return	DBUtils.queryColMap(sql, targetConn);
		
	
	}
	/**
	 * 获取列名
	 * @param tableFile 目标文件
	 * @param fileSeparator 分隔符
	 * @param fileHeader 是否有头文件
	 * @param strFileCharacter 文件字符集
	 * @return 
	 */
	public List<String> getColStr(File tableFile, String fileSeparator, String strFileCharacter) {
		InputStreamReader is =null;
		FileInputStream fi=null;
	    LineNumberReader bufReader =null;
		List<String> cols=new ArrayList<String>();
		try {
			String tempString = null;
			
				fi = new FileInputStream(tableFile);
				is = new InputStreamReader(fi,strFileCharacter);
				bufReader = new LineNumberReader(is);
				while((tempString = bufReader.readLine()) != null){
					String[] fields = tempString.split("\\"+fileSeparator+"",-1);
					for (String column: fields) {
						cols.add(column);
					}
					break;
				}
			
		} catch (Exception e) {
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
	 * 创建load的脚本文件
	 * @param path
	 * @param shellName
	 * @param databaseName
	 * @param tableName
	 * @param columnAmount
	 * @return
	 * @throws IOException 
	 */
	public File[] createShell(File file ,String path,String shellName,String databaseName,String tableName,String serverName,String userName,String pwd) throws IOException{
		File[] files  = new File[2];
		//创建文件
		File f = new File(path+shellName+".sql");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容
		String shellc ="connect to '"+databaseName+"@"+"lo_demo_on"+"' user '"+userName+"' using '"+pwd+"' ;";
		String shellContent = "load from "+file.getAbsolutePath()+" insert into "+tableName+";";
		FileOutputStream  fos = new FileOutputStream(f);
		OutputStreamWriter  osw  = new OutputStreamWriter(fos);
		osw.write(shellc, 0, shellc.length());
		osw.write("\t\n");
		osw.write(shellContent, 0, shellContent.length());
		osw.flush();
		files[0]= f;
		String fName = f.getAbsolutePath();
		
		
		//创建启动脚本
		f = new File(path+shellName+".sh");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容
		
		
		String shellContent0 ="#/bin/sh";
		String shellContent1 = "su - informix <<EOF";
		String shellContent2 ="dbaccess - "+fName+";";
		String shellContent3="EOF";
		fos = new FileOutputStream(f);
		osw  = new OutputStreamWriter(fos);
		
		osw.write(shellContent0, 0, shellContent0.length());
		osw.write("\t\n");
		osw.write(shellContent1, 0, shellContent1.length());
		osw.write("\t\n");
		osw.write(shellContent2, 0, shellContent2.length());
		osw.write("\t\n");
		osw.write(shellContent3, 0, shellContent3.length());
	
		osw.flush();
		files[1]= f;
		
		//写入完成，释放资源
		if(fos!=null){
			fos.close();
		}
		if(osw!=null){
			osw.close();
		}
		
		return files;
	}
	
}
