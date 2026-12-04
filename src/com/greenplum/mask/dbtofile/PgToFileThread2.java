package com.greenplum.mask.dbtofile;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.log4j.Logger;
import org.postgresql.copy.CopyManager;
import org.postgresql.copy.CopyOut;
import org.postgresql.core.BaseConnection;
import org.postgresql.core.Encoding;
import com.core.mask.DbtoFileThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.greenplum.utils.GreenPlumHelper;
import com.postgresql.mask.copy.PostgreSQLDatabase;
import com.postgresql.mask.copy.PostgreSQLProfile;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

import beans.JavaClassReaderInterface;

/**
 * gp脱敏线程
 * @author tzl
 */
public class PgToFileThread2 extends DbtoFileThread implements Runnable {

	private static	Logger logger = Logger.getLogger(PgToFileThread2.class);
	Logger noMaskingLog = Logger.getLogger("noMaskingLog");
	
	private PostgreSQLProfile profile;//脱敏所需的信息
	private PostgreSQLDatabase psqldb_source;//源库信息
	private SourceTargetDef targetDef;//目标文件信息
	private TableTask tableTask;//表任务
	private Task task;
	private String targetCharacter;//目标文件字符集
	private static Encoding encoding = null;
	private static final String POSTFIX="_mask";
	private AtomicInteger targetCout=new AtomicInteger(0);
	private ThreadPool pool;
	public PgToFileThread2(PostgreSQLProfile profile, PostgreSQLDatabase psqldb_source,
			SourceTargetDef targetDef,TableTask tableTask,Task task,String targetCharacter,ThreadPool pool) {
		this.profile=profile;
		this.psqldb_source = psqldb_source;
		this.targetDef = targetDef;
		this.tableTask=tableTask;
		this.task = task;
		this.targetCharacter=targetCharacter;
		this.pool = pool;
	}
	private void copyToLocal(Connection connection,String sourceFile) throws Exception {
		String copySql = null;
		Long file_sise = null;
		try {
			// 建立数据库连接
			CopyManager copyManager = new CopyManager((BaseConnection) connection);
			encoding = ((BaseConnection) connection).getEncoding();
			
			String GP_ESCAPE = ParamUtil.getParamValue("GP_ESCAPE");
			String GP_NULL = ParamUtil.getParamValue("GP_NULL");
			
			// 脱敏
			if ("MASKING".equals(tableTask.getBussineType())||"ZMASK".equals(tableTask.getBussineType())) {
				file_sise = Long.valueOf(ParamUtil.getParamValue("GP_SOURCE_SPLIT_FILE_SIZE")) * 1000 * 1000 ;
				copySql = getMaskCopyCommand(StringEscapeUtils.unescapeJava(GP_ESCAPE),StringEscapeUtils.unescapeJava(GP_NULL));
			} else {
				// 迁移
				copySql = getTransferCopyCommand(StringEscapeUtils.unescapeJava(GP_ESCAPE),StringEscapeUtils.unescapeJava(GP_NULL));
			}
			
			copyOut(copyManager, copySql, sourceFile,tableTask.getTableName(), file_sise);
		} catch (Exception e) {
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", copySql, 0, e.getMessage());
			throw new Exception(e);
		} finally {
			try {
				if(connection!=null)
				connection.close();
			} catch (SQLException e) {
				logger.error("关闭源连接异常！");
				e.printStackTrace();
			}
		}
	}
	/**
	 * copy 多个文件 1G分割
	 * 
	 * @param copyManager
	 * @param sql
	 * @param to
	 * @param filePath
	 * @param block
	 * @return
	 * @throws SQLException
	 * @throws IOException
	 */
	private static long copyOut(CopyManager copyManager, final String sql,
			String filePath,String fileName, Long block) throws SQLException, IOException {
		logger.info("copy out导出文件:"+sql);
		byte[] buf;
		CopyOut cp = copyManager.copyOut(sql);
		int i = 0;
		Long size = 0L;
		File file = new File(filePath);
		if (!file.exists()) {
			file.mkdirs();
		}
		Writer writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filePath + fileName +"-_-"+ (i++)), "UTF-8"));
		try {
			// 写一个文件
			if (block == null) {
				while ((buf = cp.readFromCopy()) != null) {
					writer.write(encoding.decode(buf));
				}
			} else {
				// 按文件的大小写入多个文件
				while ((buf = cp.readFromCopy()) != null) {
					size += buf.length;
					if (size >= block) {
						writer.flush();
						writer = new BufferedWriter(
								new OutputStreamWriter(new FileOutputStream(
										filePath + fileName +"-_-" + (i++)), "UTF-8"));
						size = 0L;
					}
					writer.write(encoding.decode(buf));
				}
			}
			writer.flush();
			return cp.getHandledRowCount();
		} catch (IOException ioEX) {
			// if not handled this way the close call will hang, at least in 8.2
			logger.error(String.format(" [ %s ] 执行落文件时错误！", sql));
			ioEX.printStackTrace();
			if (cp.isActive()) {
				cp.cancelCopy();
			}
			try { // read until excausted or operation cancelled SQLException
				while ((buf = cp.readFromCopy()) != null) {
				}
			} catch (SQLException sqlEx) {
				logger.error(String.format(" [ %s ]执行落文件时错误！", sql));
				sqlEx.printStackTrace();
			} // typically after several kB
			throw ioEX;
		} finally { // see to it that we do not leave the connection locked
			if (cp.isActive()) {
				cp.cancelCopy();
			}
			writer.close();
		}
	}
	/**
	 * 脱敏copy
	 * 
	 * @param gp_escape
	 * @return
	 */
	private String getMaskCopyCommand(String gp_escape,String GP_NULL) {
		StringBuilder contents = new StringBuilder();
		/**
		 * COPY (select * from "fdm"."test_hr2" WHERE 1 = 1 ) TO '/data/tm/hr_test2.txt' 
		 *  WITH DELIMITER '\001' NULL '' ESCAPE 'OFF'
		 */
		contents.append("COPY ");
		contents.append("(");
		contents.append(profile.getLoadTableSql());
		contents.append(")");
		contents.append(" TO STDOUT WITH DELIMITER '");
		contents.append(profile.getDelimiter());
		// contents.append("'");
		contents.append("' NULL '"+GP_NULL+"'");
		contents.append(" ESCAPE '"+gp_escape+"'");
		//contents.append(" ESCAPE '");
		//contents.append(gp_escape);
		//contents.append("'");
		return contents.toString();
	}
	/***
	 * 迁移copy
	 * 
	 * @param gp_escape
	 * @return
	 */
	private String getTransferCopyCommand(String GP_ESCAPE,String GP_NULL) {
		StringBuilder contents = new StringBuilder();
		/**
		 * COPY (select * from "fdm"."test_hr2" WHERE 1 = 1 ) TO '/data/tm/hr_test2.txt' 
		 *  WITH DELIMITER '\001' NULL '' ESCAPE 'OFF'
		 */
		contents.append("COPY ");
		contents.append("(");
		contents.append(profile.getLoadTableSql());
		contents.append(")");
		contents.append(" TO STDOUT WITH DELIMITER '");
		contents.append(profile.getDelimiter());
		contents.append("'");
		contents.append(" NULL '"+GP_NULL+"' ");
		contents.append(" ESCAPE '"+GP_ESCAPE+"'");
		
		
		return contents.toString();
	}
	private List<String> readDirectory(String dirPath) {
		List<String> list = new ArrayList<String>();

		File file = new File(dirPath);
		if (file.isDirectory()) {
			String[] filelist = file.list();
			for (int i = 0; i < filelist.length; i++) {
				String fileName = filelist[i].toString();
				File readfile = new File(dirPath + "/" + fileName);
				if (!readfile.isDirectory()) {
					list.add(fileName);
				}
			}

		}

		return list;

	}
	private String[] getTableColums(Connection connection,String tableOwner, String table)throws Exception {
		
	
		String[] columns = null;
		String  sql="SELECT * FROM " +profile.getLoadTable()+ " ORDER BY random() LIMIT 1";
	//	String  sql="SELECT * FROM " + tableOwner+"."+table+ " ORDER BY random() LIMIT 1";
		logger.info(">getTableColums>sql==:"+sql);
		try {
			PreparedStatement stat = connection.prepareStatement(sql);
			//PreparedStatement stat = connection.prepareStatement("SELECT * FROM " +table+ " ORDER BY random() LIMIT 1");
			ResultSet rs = stat.executeQuery();
			ResultSetMetaData rsmd = rs.getMetaData();
			int count = rsmd.getColumnCount();
			columns = new String[count];
			for (int i = 0; i < count; i++) {
				columns[i] = rsmd.getColumnName(i + 1);
			}
		} catch (SQLException e) {
			
			try{
				String tableTaskExcuteCondition = this.tableTask.getExecuteCondition();
				sql="SELECT * FROM " +profile.getLoadTable()+ " where "+tableTaskExcuteCondition+" ORDER BY random() LIMIT 1";
				
				logger.info(">getTableColums>sql==:"+sql);
				PreparedStatement stat = connection.prepareStatement(sql);
				//PreparedStatement stat = connection.prepareStatement("SELECT * FROM " +table+ " ORDER BY random() LIMIT 1");
				ResultSet rs = stat.executeQuery();
				ResultSetMetaData rsmd = rs.getMetaData();
				int count = rsmd.getColumnCount();
				columns = new String[count];
				for (int i = 0; i < count; i++) {
					columns[i] = rsmd.getColumnName(i + 1);
				}
			}catch(SQLException e1){
				logger.error(String.format("执行sql[ %s ]异常,获取字段信息失败!", sql));
				Helper.insertTableErrorInf(task, tableTask, table, "", sql, 0,"获取字段信息异常:" + e.getMessage());
				e.printStackTrace();
				throw new Exception (e);
			}
		
			
			
			
			
		} finally {
			try {
				if(connection!=null)
				connection.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		return columns;
	}
	public void run() {
		//更新表状态为执行中
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		TableTaskManager.updateTableTaskStartDate(this.tableTask.getTableId(),new Date());
		final String fileSeparator000 = new String(new char[] { 0x00 });//^@乱码导致文件导入不进去。
		
		//-----------------------------------------------------------------------------------
				final boolean exceedAutoCheckNumber = false;//未脱敏数据量超过未脱敏阈值。
				//boolean autoCheck = false;//是否开启自动复核。
				boolean autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
		//---- --------------------------------------------------------------------------------
				
        try {
		//1.导出
		// 落文件到本地
		String sourceFile=targetDef.getFilePath()+tableTask.getTableOwner()+File.separator+tableTask.getTableName()+File.separator;
		long start=System.currentTimeMillis();	
		logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+" copy out ...");
		copyToLocal(psqldb_source.getConnection(), sourceFile);
		logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"copy out 耗时："+(System.currentTimeMillis()-start)/1000.0+"秒");
		
		List<String> list = this.readDirectory(sourceFile);
		//落文件个数 
		logger.info("表 " + tableTask.getTableOwner() + "."+ tableTask.getTableName() + " 临时文件"+sourceFile+"总共：" +list.size()+ " 个!");
		//2。脱敏
         String maskThreadNum = ParamUtil.getParamValue("GP_MASK_THREADNUM");
         int maskNum=10;
		if(null == maskThreadNum || "".equals(maskThreadNum.trim())){
			maskNum = 10;
		}else{
			maskNum = Integer.parseInt(maskThreadNum.trim());
		}
		Helper helper = new Helper();
		MaskingInfo maskingInfo = helper.getRuleAssigns(profile.getLogFilePath(),profile.getInterfaceUrl(), tableTask.getTableId());
		final List colNames = (List) maskingInfo.getMaskCols();// 返回脱敏列
		final JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();// 获取所有的算法
		final String[] tableColums = getTableColums(psqldb_source.getConnection(),tableTask.getTableOwner(),tableTask.getTableName());
		final String filetargetCharacter=targetCharacter;
		//分隔符
		final String fileSeparator= FileUtils.getControlCharacterFileSeparator(targetDef.getFileSeparator()); 
		//获取表的列失败
		if(tableColums==null){
			throw new SQLException(tableTask.getTableOwner()+"."+tableTask.getTableName()+"获取表的列失败。");
		}
		
		final boolean IS_POOL_STOP =this.pool.IS_POOL_STOP;
		
		ExecutorService pool = Executors.newFixedThreadPool(maskNum);
		for(int i=0;i<list.size();i++){
			final String path=sourceFile+File.separator+list.get(i);
			pool.execute(new Runnable() {  
		        public void run() {
		       logger.info(path+",加入脱敏池中");  
		       
		   	boolean autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
		       
		   	long notMaskingTotal = 0L;
		        	 BufferedWriter bw = null;
		        	 BufferedReader	reader =null;
		        	 
		        	try {
				    bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(new File(path+POSTFIX)),filetargetCharacter));
		    		reader = new BufferedReader(new InputStreamReader(new BufferedInputStream(new FileInputStream(new File(path))), "UTF-8"), 2 * 1024 * 1024);// 2M缓存
					StringBuffer line_buffer = new StringBuffer();
					
					int index = -1;
					String line=null;
					int row=0;
					// 脱敏
					long start = System.currentTimeMillis();
					String retMessage="";
					OK:
					while ((line = reader.readLine()) != null) {
						if(IS_POOL_STOP){
							break;
						}
						line_buffer.setLength(0);
						
						//line=line.replace(oldChar, newChar);
						
						String[] columns = line.split(profile.getDelimiter(), -1);
						
						if(columns.length!=tableColums.length){
							logger.error("数据库字段列数与文件切割字段个数不一致：文件列数=："+columns.length+"|数据库字段列数=："+tableColums.length+"|内容=："+line);
							continue;
						}
						
						for (int i = 0; i < columns.length; i++) {
							String column_value = columns[i];
							//if (column_value.contains("\\")) {
							//	column_value = column_value.replace("\\", "\\\\").replace("\\\\N", "\\N");
							//}
							// 脱敏
							String column_name = tableColums[i];
							index = colNames.indexOf(column_name);// 检查是否脱敏列
							if (index >= 0 && null != column_value) {
								//String beforeStr =  StringUtils.subFristAndEndChar(column_value,"\"");//脱敏前数据
								String beforeStr =  column_value;//脱敏前数据
								String maskingStr="";
								try{
									maskingStr = clReader[index].encrypt(beforeStr);//脱敏后数据
									column_value = clReader[index].encrypt(column_value);//脱敏后数据
								}catch(Exception e){
									logger.error("lValue=:"+beforeStr+"脱敏异常！设置成0！");
									maskingStr="0";
									column_value="0";
								}
								
								if(beforeStr.indexOf(fileSeparator000)>=0){//脱敏前包含000^@
									
									logger.error("脱敏前任务名："+task.getTaskName()+"表名："+tableTask.getTableName()+"列名："+column_name+"脱敏算法："+clReader[index].getClass()+"脱敏前:"+beforeStr+"|脱敏后："+maskingStr);
								}
								
								if(maskingStr.indexOf(fileSeparator000)>=0){//脱敏后包含000^@
									logger.error("脱敏后任务名："+task.getTaskName()+"表名："+tableTask.getTableName()+"列名："+column_name+"脱敏算法："+clReader[index].getClass()+"脱敏前:"+beforeStr+"|脱敏后："+maskingStr);
								}else{
								//	logger.info("脱敏后任务名："+task.getTaskName()+"表名："+tableTask.getTableName()+"列名："+column_name+"脱敏算法："+clReader[index].getClass()+"脱敏前:"+beforeStr+"|脱敏后："+maskingStr);
								}
								if( !"".equals(beforeStr.trim()) && beforeStr.equals(maskingStr) && autoCheck){//自动复核
									if(!Helper.checkMasking(beforeStr,maskingStr)){
										
										noMaskingLog.info("任务名："+task.getTaskName()+"表名："+tableTask.getTableName()+"列名："+column_name+"脱敏算法："+clReader[index].getClass()+"脱敏前:"+beforeStr+"|脱敏后："+maskingStr);	
										notMaskingTotal = notMaskingTotal+1;
											Helper.getExecuteCount(tableTask.getTableId(), 1);
											retMessage = "脱敏["+tableTask.getTableName()+"."+column_name+"]出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" ;
											//line_buffer.setLength(0);
											continue OK;
									}
								}
							}
							if (i < columns.length - 1) {
								line_buffer.append(column_value+ fileSeparator);
							} else {
								line_buffer.append(column_value);
							}
						}
						line_buffer.append("\n");
						//line_buffer.toString().replace(fileSeparator000, "");
						bw.write(line_buffer.toString().replace(fileSeparator000, ""));//替换掉特殊字符000  ^@
						if (++row % 1000000 == 0) {
							long end = System.currentTimeMillis();
							bw.flush();
							logger.info(Thread.currentThread().getName() + " . "+ tableTask.getTargetTableName()+ " 脱敏 "+row+"条记录的时间:"	+ (end - start) / 1000.0 + " s");
						}
					}
					targetCout.addAndGet(row);
					bw.flush();
					long end = System.currentTimeMillis();
					logger.info(path + " 文件脱敏耗时：" + (end - start)/ 1000.0 + " s");
					// 删除文件
					GreenPlumHelper.deleteLocalFileByPath(path);
		        
		        } catch (Exception e) {
					e.printStackTrace();
					logger.error(tableTask.getTableName()+"失败！");
					TableTask table=new TableTask();
					table.setTableId(tableTask.getTableId());
					table.setStatus(5);//失败
					table.setEndDate(new Date());
					table.setRetmessage(StringUtils.getRetMessage(e.getMessage(),300));
					tableTask.setStatus(5);
					TableTaskManager.updateTableTask(table);
		    	}finally {
		    		if(reader!=null)
						try {
							reader.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
		    		if(bw!=null)
						try {
							bw.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
		    	}
		        }
		    });
		}
		pool.shutdown();
		while (true) {  
            if (pool.isTerminated()) {  
                logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+",脱敏完成");  
                break;  
            }  
            try {
				Thread.sleep(200);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}  
        }  
		//更新表任务状态(任务成功)
		TableTask table=new TableTask();
		table.setTableId(tableTask.getTableId());
		tableTask.setStatus(4);
		table.setStatus(4);//成功
		table.setTargetCount(Long.valueOf(String.valueOf(targetCout.get())));
		table.setEndDate(new Date());
		TableTaskManager.updateTableTask(table);
	
    	} catch (Exception e) {
    		logger.error(tableTask.getTableName()+"失败！");
			e.printStackTrace();
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setStatus(5);//失败
			table.setEndDate(new Date());
			table.setRetmessage(StringUtils.getRetMessage(e.getMessage(),300));
			tableTask.setStatus(5);
			TableTaskManager.updateTableTask(table);
    	} finally {
    		
			boolean onThreadFinished = super.onThreadFinished(tableTask,task,psqldb_source.getConnection());
    		
    	}

	}

}