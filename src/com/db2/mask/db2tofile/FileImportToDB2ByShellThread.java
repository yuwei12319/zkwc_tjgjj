package com.db2.mask.db2tofile;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.ShellUtils;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.file.importtodb.FileImportToDbTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.vo.FileImportBean;
import com.zhhr.vo.RetMessage;

/**
 * 
 * @author 文件到库任务
 * 
 */
public class FileImportToDB2ByShellThread extends FileImportToDbTask {
	Logger logger = Logger.getLogger(FileImportToDB2ByShellThread.class);

	private SourceTargetDef sourceDef = null;
	private SourceTargetDef targetDef = null;
	private Task task;
	private TableTask table;
	private String schema;
	private String path;
	private String separator;
	private String rebuildTarget;
	private int truncateData;

	public FileImportToDB2ByShellThread(SourceTargetDef sourceDef,
			SourceTargetDef targetDef,String separator,Task task,String path, TableTask table,String rebuildTarget,int truncateData) {
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.separator = separator;
		this.path = path;
		this.task = task;
		this.schema = task.getAttribute4();
		this.table = table;
		this.rebuildTarget = rebuildTarget;
		this.truncateData = truncateData;
	}

	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob = new Db2Broker();
		Connection conn = ob.getDb2ConnById(sourceTargetId);
		return conn;
	}

	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void truncateTableData(Connection targetConn, String tableName,
			FileImportBean fileImportBean) throws SQLException {
		// 清除目标：1清除；2不清除
		if (null != fileImportBean.getTruncatetgtdata()
				&& "Y".equals(fileImportBean.getTruncatetgtdata())) {
			Statement target_create = targetConn.createStatement();

			String trucate_table = "ALTER TABLE \"" + fileImportBean.getDataBaseUser() + "\".\"" + tableName + "\"  ACTIVATE NOT LOGGED INITIALLY WITH EMPTY TABLE";

			logger.info("trucate_table:" + trucate_table);
			boolean flag = false;
			flag = target_create.execute(trucate_table);

			logger.debug(flag + ":" + flag);
			target_create.close();
		}
	}

	public boolean importDB() {
		logger.info("》》》》》》》》》》》》》》》》进入导入线程");
		String tableOwner = this.schema;
		//String tableName = table.getTargetTableName();
		String tableName = table.getTableName();
		// 1.初始化资源
		Connection targetConn = getDbConnection(this.targetDef.getSourceTargetId());
		// 2.获取源文件对象
		String fileHeader = sourceDef.getFileHeader();// 文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileSeparator = sourceDef.getFileSeparator();// 文件分隔符
		String fileSuffix = sourceDef.getFileSuffix();// 文件后缀
		// 转义分隔符
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);
		
		try{
			String querytab = "select count(*) CNT from syscat.tables where tabname='"+tableName+"' and tabschema = '"+tableOwner+"'";
			Statement statement = targetConn.createStatement();
			ResultSet rst = statement.executeQuery(querytab);
			int cnt = 0;
			while(rst.next()){
				cnt = rst.getInt("CNT");
			}
			//如果不存在表，则创建
			if(cnt == 0){
				if(this.task.getAttribute7() != null && "Y".equals(this.task.getAttribute7())){
					logger.info("表["+tableOwner+"."+tableName+"]不存在!建表语句文件路径："+path+"/"+tableName+".sql");
					String creatSql = FileUtils.getFileContent(path+"/"+tableName+".sql");
					logger.info("建表语句==:" + creatSql);
					if (null != creatSql && creatSql.length() >= 1) {
						String[] sql_creates = creatSql.split(";");
						for (int i = 0; i < sql_creates.length; i++) {
							logger.info("重建目标表sql==:" + sql_creates[i]);
							String createtablesql = sql_creates[i].replace("$SCHEMA", tableOwner);
							DBUtils.executeSql(createtablesql, targetConn);
						}
					} else {
						logger.error("建表语句错误，建表失败");
						TableTask tabletask = new TableTask();
						tabletask.setTableId(table.getTableId());
						tabletask.setEndDate(new Date());
						tabletask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
						tabletask.setRetmessage("建表语句错误，建表失败");
						TableTaskManager.updateTableTask(tabletask);
						return false;
					}
				}else{
					logger.info("目标不存在表["+tableOwner+"."+tableName+"]，但任务选择为不生成建表语句！");
					TableTask tabletask = new TableTask();
					tabletask.setTableId(table.getTableId());
					tabletask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
					tabletask.setEndDate(new Date());
					tabletask.setRetmessage("目标不存在表["+tableOwner+"."+tableName+"]，但任务选择为不生成建表语句！");
					TableTaskManager.updateTableTask(tabletask);
					//TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE)
					return false;
				}
			}else{
				logger.info("表["+tableOwner+"."+tableName+"]存在!建表语句文件路径："+path+"/"+tableName+".sql");
				//重建目标表
				if(rebuildTarget != null && "Y".equals(rebuildTarget)){
					try{
						String droptable = "drop table \"" + tableOwner + "\".\"" + tableName + "\"";
						DBUtils.executeSql(droptable, targetConn);
						logger.info("删除目标表成功");
					} catch (Exception e3) {
						e3.printStackTrace();
						logger.error("删除目标表失败！");
					}
					
					logger.info("建表语句文件路径："+path+"/"+tableName+".sql");
					String creatSql = FileUtils.getFileContent(path+"/"+tableName+".sql");
					logger.info("建表语句==:" + creatSql);
					if (null != creatSql && creatSql.length() >= 1) {
						String[] sql_creates = creatSql.split(";");
						for (int i = 0; i < sql_creates.length; i++) {
							logger.info("重建目标表sql==:" + sql_creates[i]);
							String createtablesql = sql_creates[i].replace("$SCHEMA", tableOwner);
							DBUtils.executeSql(createtablesql, targetConn);
						}
					} else {
						TableTask tabletask = new TableTask();
						tabletask.setTableId(table.getTableId());
						tabletask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
						tabletask.setEndDate(new Date());
						tabletask.setRetmessage("建表语句错误，建表失败");
						TableTaskManager.updateTableTask(tabletask);
						logger.error("建表语句错误，建表失败");
						return false;
					}
				}
			}
		} catch (Exception e3) {
			e3.printStackTrace();
			logger.error("创建目标表失败！");
		}
		logger.info("建表完成!!!!!!!!!!==:");
		
		//清除目标表数据
		if(this.truncateData == 1){
			try {
				String truncatesql = "truncate table \"" + tableOwner + "\".\"" + tableName + "\" IMMEDIATE";
				DBUtils.executeSql(truncatesql, targetConn);
				logger.info("删除目标表数据成功");
			} catch (SQLException e) {
				e.printStackTrace();
				TableTask tabletask = new TableTask();
				tabletask.setTableId(table.getTableId());
				tabletask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				tabletask.setEndDate(new Date());
				tabletask.setRetmessage("删除目标表数据失败");
				TableTaskManager.updateTableTask(tabletask);
				logger.error("删除目标表数据失败");
				return false;
			}
		}

		String database = targetDef.getDatabaseName();
		logger.info("database!!!!!!!!!!==:" + database);
		String user = targetDef.getDatabaseUser();
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e2) {
			e2.printStackTrace();
		}
		String pwd = targetDef.getDatabasePassword();

		try {
			pwd = stringEncrypter.decrypt(pwd);
		} catch (EncryptionException e2) {
			e2.printStackTrace();
		}

		String mkFilePath = ParamUtil.getParamValue("LOG_FILE_PATH");

		String filePath = this.path + "/" + tableName + fileSuffix;
		// 遍历路径下所有文件夹
		logger.info(">database=:" + database + "|user=:" + user + "|pwd=:"
				+ pwd + "|filePath=:" + filePath + "|tableOwner=:"
				+ tableOwner);

		String str = getShStr(database, user, pwd, filePath, tableOwner, tableName,this.separator,targetConn,targetDef.getAttribute1(),targetDef.getFileCharset());

		logger.info("mkFilePath=:" + mkFilePath);
		logger.info("load内容==:" + str);

		mkShFile(str, mkFilePath, tableOwner + "_" + tableName + ".sh");
		String sh = "sh " + mkFilePath + "/" + tableOwner + "_" + tableName	+ ".sh";

		logger.info("文件LOAD  命令=:" + sh + "::开始!");
		
		/*try {
			Thread.sleep(60*1000);
		} catch (InterruptedException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}*/

		String[] str2 = new String[] { sh };

	//	ShellUtils.exec(str2);
		
		 List<String> result= 	ShellUtils.list_exec(str2);
		 
		 logger.info("文件LOAD  命令=:" + sh + "::结束!");
			
			try {
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
					targetConn = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		 
		 //-----------------
		 if(null == result){
		   		
				TableTask tabletask = new TableTask();
				tabletask.setTableId(table.getTableId());
				tabletask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				tabletask.setEndDate(new Date());
				tabletask.setRetmessage("load文件到数据库失败！返回信息为空！");
				TableTaskManager.updateTableTask(tabletask);
				logger.error("load文件到数据库失败！返回信息为空！");
				return false;
		   	}else{
		   		/*:Number of rows read         = 10
		   		:Number of rows skipped      = 0
		   		:Number of rows loaded       = 10
		   		:Number of rows rejected     = 0
		   		:Number of rows deleted      = 0
		   		:Number of rows committed    = 10*/
		   		int i =0;
		   		
		   		StringBuffer retMessages = new StringBuffer(""); 
		   		
		   		long rL = result.size();
		   		logger.info("总行数=："+rL);
		   		
		   		for(String line:result){
		   			i++;
		   			
		   			if(rL>=200){
		   				if(i>rL-100){
		   					logger.info(">line=:"+line);
		   					retMessages.append(line).append("</br>");
		   				}
		   			}else{
		   				//if(i>rL-100){
		   					logger.info(">line=:"+line);
		   					retMessages.append(line).append("</br>");
		   				//}
		   			}
		   			
		   		}
		   		
		   		RetMessage RetMessage = Db2Helper.loadResultMessage(result);
		   		String retLoadMsg = RetMessage.getRetMessage();
		   		
		   		logger.info("retLoadMsg=:"+retLoadMsg);
		   		
		   		if(null != RetMessage && null != RetMessage.getRetCode() && RetMessage.getRetCode().equals("0000")){//load成功！
		   			return true;
		   		}else{//load失败！
		   		
			   		TableTask tabletask = new TableTask();
					tabletask.setTableId(table.getTableId());
					tabletask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
					tabletask.setEndDate(new Date());
					tabletask.setRetmessage(retMessages.length()>=300?retLoadMsg+retMessages.substring(retMessages.length()-300,retMessages.length()):retLoadMsg+retMessages.toString());
					TableTaskManager.updateTableTask(tabletask);
					logger.error(retMessages.length()>=300?retLoadMsg+retMessages.substring(retMessages.length()-300,retMessages.length()):retLoadMsg+retMessages.toString());
					return false;
		   		}
		   	}
		 //-----------------
		

		
	}

	/**
	 * 
	 * @param database
	 * @param user
	 * @param pwd
	 * @param fileName
	 * @param tableOwner
	 * @param tableName
	 * @return
	 */
	public  String getShStr(String database, String user, String pwd,
			String fileName, String tableOwner, String tableName,String separator,Connection targetConn,String targetDefNode,String fileCharset) {

		String codepage = "codepage=1208";
		if("GBK".equalsIgnoreCase(fileCharset)){
			codepage = "codepage=1386";
		}
		
StringBuffer sqlStr = new StringBuffer("");
		
		sqlStr.append("select count(1) from  SYSCAT.COLUMNS where LOWER(tabschema)=LOWER('");
		sqlStr.append(tableOwner);
		sqlStr.append("') and LOWER(TABNAME) = (LOWER('");
		sqlStr.append(tableName);
		sqlStr.append("')) and IDENTITY='Y'");
		long count = 0L;
		
		try {
			logger.info(tableOwner+"."+tableName+"取自增列个数sql==:"+sqlStr);
		
			 count = DBUtils.queryCount(sqlStr.toString(), targetConn);
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		String strLineSp = "\n";
		StringBuffer sb = new StringBuffer();
		sb.append("#!/bin/sh").append(strLineSp);
		//sb.append("su - db2inst1<<eof").append(strLineSp);
		
		String db2_client_name = ParamUtil.getParamValue("db2_client_name");
		
		sb.append("source "+db2_client_name).append(strLineSp);
		sb.append("db2 'connect to "+targetDefNode+" user "+user+" using "+pwd+"'").append(strLineSp);
		
		
		if(count>=1){//带有自增列
			sb.append(
					"db2 \"load client from "+fileName+" of del modified by identityoverride "+codepage+" coldel"+separator+" replace into \\\"" +
					tableOwner + "\\\".\\\"" + tableName + "\\\" nonrecoverable\"").append(strLineSp);
		}else{
			sb.append(
					"db2 \"load client from "+fileName+" of del modified by "+codepage+" coldel"+separator+" replace into \\\"" +
					tableOwner + "\\\".\\\"" + tableName + "\\\" nonrecoverable\"").append(strLineSp);
		}
		
		
		
		
	//	sb.append("db2 'load client from "+fileName+" of del modified by coldel"+separator+" insert into \"" +
	//			tableOwner + "\".\"" + tableName + "\" nonrecoverable'").append(strLineSp);
		sb.append("db2 'connect reset'").append(strLineSp);
		//sb.append("eof").append(strLineSp);

		return sb.toString();

	}

	/**
	 * 
	 * @param str
	 * @param filePath
	 * @param shName
	 * @return
	 */
	public static boolean mkShFile(String str, String filePath, String shName) {
		Boolean bool = false;
		String filenameTemp = filePath + shName;// 文件路径+名称+文件类型
		File file = new File(filenameTemp);
		try {
			// 如果文件不存在，则创建新的文件
			if(!file.exists()){
				file.createNewFile();
				bool = true;
				System.out.println("success create file,the file is " + filenameTemp);
			}else{
				file.delete();
				file.createNewFile();
			}
			// 创建文件成功后，写入内容到文件里
			writeFileContent(filenameTemp, str);
		} catch (Exception e) {
			e.printStackTrace();
		}

		return bool;

	}

	/**
	 * 向文件中写入内容
	 * 
	 * @param filepath
	 *            文件路径与名称
	 * @param newstr
	 *            写入的内容
	 * @return
	 * @throws IOException
	 */
	public static boolean writeFileContent(String filepath, String newstr)
			throws IOException {
		Boolean bool = false;
		String filein = newstr + "\r\n";// 新写入的行，换行
		String temp = "";

		FileInputStream fis = null;
		InputStreamReader isr = null;
		BufferedReader br = null;
		FileOutputStream fos = null;
		PrintWriter pw = null;
		try {
			File file = new File(filepath);// 文件路径(包括文件名称)
			// 将文件读入输入流
			fis = new FileInputStream(file);
			isr = new InputStreamReader(fis);
			br = new BufferedReader(isr);
			StringBuffer buffer = new StringBuffer();

			// 文件原有内容
			for (int i = 0; (temp = br.readLine()) != null; i++) {
				buffer.append(temp);
				// 行与行之间的分隔符 相当于“\n”
				buffer = buffer.append(System.getProperty("line.separator"));
			}
			buffer.append(filein);

			fos = new FileOutputStream(file);
			pw = new PrintWriter(fos);
			pw.write(buffer.toString().toCharArray());
			pw.flush();
			bool = true;
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		} finally {
			// 不要忘记关闭
			if (pw != null) {
				pw.close();
			}
			if (fos != null) {
				fos.close();
			}
			if (br != null) {
				br.close();
			}
			if (isr != null) {
				isr.close();
			}
			if (fis != null) {
				fis.close();
			}
		}
		return bool;
	}

}
