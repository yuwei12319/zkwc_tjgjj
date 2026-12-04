package com.file.mask;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Iterator;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;

import beans.JavaClassReaderInterface;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.core.utils.FileUtils;
import com.core.utils.XmlUtils;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ExcelXlsxWriterUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

/**
 * @author LIYANG
 *excle文件脱敏线程
 *Jan 2, 2017 3:44:59 PM
 */
public class FileExcelToFileExcelXmlThread implements Runnable{

	private static Logger logger = Logger.getLogger(FileExcelToFileExcelXmlThread.class);  
	
	private Task task = null;
	
	private ThreadPool pool =null;
	
	private Users users = null;//用户信息
	
	private SourceTargetDef sourceDef = null;//源信息
	
	private SourceTargetDef targetDef = null;//目标信息
	
	
	String fileHeader;//文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
	String fileSuffix;//文件后缀
	String fileSeparator;//文件分隔符
	int thread_num;//线程数
	String sourceFilePath;//源文件全路径
	String targetId;//目标ID
//	String selectSql;//查询sql
//	String insertSql;//插入sql
	String strFileCharacter;
	String fileName;
	String cols;//列信息
	
	long submitRate = 10000L;//提交数
	
	int truncateTag;//清空目标标识[清除目标：1清除；2不清除]
	
	String rulesPath = null;//算法路径
	String interfaceUrl = null;//接口类路径
	
	String table_id = null;//表id
	
	/**
	 * 
	 * @param thread_num 线程数
	 * @param sourceFilePath源文件全路径
	 * @param targetId目标ID
	 * @param selectSql查询sql
	 * @param insertSql插入sql
	 * @param fileHeader文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSeparator文件分隔符
	 * @param strFileCharacter文件字符集
	 * @param fileName文件名称
	 * @param rulesPath 算法目录
	 * @param rulesMap  敏感信息-算法<敏感信息id,算法名称>
	 * @param maskColsList脱敏列list
	 */	
	
	public FileExcelToFileExcelXmlThread(int thread_num,String sourceFilePath,
			String fileName,String cols,String fileSuffix,SourceTargetDef sourceDef,
			SourceTargetDef targetDef,Users users,Task task,
			String rulesPath,String interfaceUrl,
			String table_id,ThreadPool pool
			){
		
		this.thread_num = thread_num;
		this.sourceFilePath  = sourceFilePath;
		this.targetId = task.getTargetId();
	//	this.selectSql = selectSql;
	//	this.insertSql = insertSql;
		this.fileHeader = sourceDef.getFileHeader();
		this.fileSeparator = sourceDef.getFileSeparator();
		this.strFileCharacter = sourceDef.getFileCharset();
		this.fileName = fileName;
		this.truncateTag = task.getTruncatetgtdata();
		this.cols = cols;
		this.fileSuffix = fileSuffix;
		
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.task = task;
		
		this.rulesPath = rulesPath;
		this.interfaceUrl = interfaceUrl;
		this.table_id = table_id;
		this.pool =  pool ;
	}
	
	
	
	@Override
	public void run() {
		RetMsg  retMsg = new RetMsg();
		//sysConn = conBro.makeSysConnection();//系统连接
		Helper helper = new Helper();
		
		TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
		TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
		TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		//脱敏列配置信息
	//	 public Map getRuleAssigns(String rulesPath,String interfaceUrl,String table_id,Connection con) throws SQLException, IOException {
		MaskingInfo maskingInfo = null;
		try {
			maskingInfo = helper.getRuleAssigns(this.rulesPath,this.interfaceUrl,this.table_id);
		} catch (IOException e2) {
			
			retMsg.setRetCode("7972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			return;
		}
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		
		if(!"0000".equals(retCode)){
			
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			
			logger.error("获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		/**
		 * 准备工作:
		 */
		String cols= "";//列信息
		String sheetName = "";//工作簿名称
		//有列名   按文件中的列信息获取
		
		//3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(this.table_id);
		
		try {
		//	==========================
			
			cols = ExcelUtil.getFristMapByFileExcelToName(this.fileHeader,this.sourceFilePath,this.strFileCharacter,this.fileSeparator,this.fileSuffix);
			sheetName = ExcelUtil.getFristSheetName(this.sourceFilePath,this.fileSuffix);
		//========================
//			 Map colMap = getFristMapByFile(filePath,strFileCharacter,splitTag);
			logger.info(">>cols>>::"+cols);
		
			if(null==cols || cols.trim().length()<=0){
				logger.info("retCode=0001;retMessage=导入完成,文件内容为空!");
					 //  updateResultDetails(retMsg,id,"9999",repConn,"0");
				retMsg.setRetCode("0001");
				retMsg.setRetMessage("导入完成,文件内容为空!");
				return;
			}
			String[]  colnames=cols.split(this.fileSeparator);//替换掉每行的回车符及分割字段
			
			Map<String,List<TableColumnsTask>> xmlColNameMap = new HashMap<String,List<TableColumnsTask>>();
			
			for(TableColumnsTask tableColumnsTask:list){
				String colName = tableColumnsTask.getColumnName();
				
				if(colName.indexOf("xml☆☆")==0){
					continue;
				}else{
					List<TableColumnsTask> xmlColList = tctm.getLikeXmlTableColumnsTaskListByTableId(this.table_id,colName);
					if(null!=xmlColList && xmlColList.size()>=1){
							xmlColNameMap.put(colName, xmlColList);
					}
				}
				
			}	
			
			
			Map<String,Integer> xml_class_map = new HashMap<String,Integer>();
			if(null!=colNames && colNames.size()>=1){
				for(int i=0;i<colNames.size();i++){
						xml_class_map.put((String) colNames.get(i),i);
				}
			}
			
			
			//=-=======================获取文件数据中的全部数据（包括第一行）===========start===========
			if(".xls".equalsIgnoreCase(this.fileSuffix.toLowerCase())){
				encryptExcel2003(retMsg,colnames,colNames,clReader,retCode,retMessage,helper,sheetName,xmlColNameMap,xml_class_map);
			}else{
				encryptExcel2007A(retMsg,colnames,colNames,clReader,retCode,retMessage,helper,sheetName,xmlColNameMap,xml_class_map);
			}
			logger.info(this.fileName+";retCode=0000;retMessage=文件脱敏完成!");
			if(fileHeader.equalsIgnoreCase("Y")){
				FileUtils.copyFile(this.sourceFilePath+".header",this.targetDef.getFilePath()+this.fileName+this.fileSuffix+".header");
			}
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("EXCEL文件脱敏完成!");
		}catch(Exception e){
			logger.error("retCode=9999;retMessage=EXCEL文件"+this.sourceFilePath+"脱敏错误异常:"+e.getMessage());
			retMsg.setRetCode("9999");
			retMsg.setRetMessage("EXCEL文件脱敏异常:"+e.getMessage());
			
//			TableTask tableTask1 = new TableTask();
//			tableTask1.setTableId(this.table_id);
//			tableTask1.setEndDate(new Date());
//			tableTask1.setStatus(5);
//			helper.updateTableTask(tableTask1);
			
		}finally{
			retMessage = retMsg.getRetMessage();
			retCode = retMsg.getRetCode();
			
			TableTask tableTask = new TableTask();
			tableTask.setTableId(this.table_id);
			if(retCode.equals("0000") || retCode.equals("0001")){
				tableTask.setStatus(4);
			}else{
				tableTask.setStatus(5);
			}
			logger.debug(tableTask.getTableName()+"|||tableTask.getStartDate()==:"+tableTask.getStartDate());
		  	tableTask.setRetmessage(retCode+";"+retMessage);
		  	tableTask.setEndDate(new Date());
			
			helper.updateTableTask(tableTask);//更新表状态
			//更新历史记录
			updateTaleHis(tableTask, task);
		}
	}
	/**
	 * .xls格式EXCEL文件脱敏
	 * @param retMsg
	 * @param colnames
	 * @param colNames
	 * @param clReader
	 * @param retCode
	 * @param retMessage
	 * @param tableTask
	 * @param helper
	 */
	protected void encryptExcel2003(RetMsg retMsg,String[] colnames,List colNames,JavaClassReaderInterface[] clReader,String retCode,
			String retMessage,Helper helper,String sheetName,Map<String,List<TableColumnsTask>> xmlColNameMap
			,Map<String,Integer> xml_class_map)throws Exception{
		
		Iterator readExcel2003 = null;
		OutputStream outputStream = null;
		try{
			readExcel2003 = ExcelUtil.readExcel2003it(this.sourceFilePath, 0, colnames);
			
			logger.debug(">>>this.targetDef.getFilePath()+==:"+StringUtils.getNewFilePath(this.targetDef.getFilePath()));
			logger.debug(">>>this.targetDef.getFileCharset()+==:"+StringUtils.getNewFilePath(this.targetDef.getFilePath()));
			
			HSSFWorkbook wb = new HSSFWorkbook();
	    	HSSFSheet st = wb.createSheet(sheetName);

	    	int rowCount = -1;
	    	int index = -1;
	    	
			OK://将下面的while (sb != null) {	循环定义成OK  这样在嵌套循环中使用break OK 就可以跳出整个循环
		    if (readExcel2003 != null) {
		    	 
		    	rowCount = 0;
		    	String colName = "";
		    	Map itt = null;
		    	HSSFRow row = null;
		    	String str = null;
		    	HSSFCell cell = null;
		    	int i = 0;
		    	while(readExcel2003.hasNext()){
		    		if(this.pool.IS_POOL_STOP){
			    		logger.info("线程手动执行结束!");
			    		break;
					}
		    		itt = (Map)readExcel2003.next();
		    		row = st.createRow(rowCount); 
		    		
		    		if(rowCount==0&&fileHeader.equalsIgnoreCase("N")){//Y:有头文件 N:无头文件有列名 T:无头文件无列名
		    			if (itt.size()>0){   
		    				i = 0;
			    			   
		    				for (; (colnames != null) && (i < colnames.length); i++)
		    				{
		    					cell = row.createCell(i);
		    					str=(String)itt.get(((String)colnames[i]));
		    					
		    					if(null!=str){
	    							str=str.replace("&","-");
	    						}
//		    					if(itt.get(((String)colnames[i]))!=null&&!"".equals(itt.get(((String)colnames[i])))){
//		    						str=(String)itt.get(((String)colnames[i]));
//		    					}
		    					cell.setCellValue(str);
//		    					if(colnames[i]!=null&&!"".equals(colnames[i])&&str!=null&&!"".equals(str)){
//		    						cell.setCellValue(str);
//		    					}
		    				}
		    			}
		    		}else{
		    			if (itt.size()>0){   
		    				i = 0;
			    			   
		    				for (; (colnames != null) && (i < colnames.length); i++)
		    				{
		    					colName = colnames[i].replaceAll("\r|\n", "");		  
		    					index = colNames.indexOf(colName);
			   		    			
		    					cell = row.createCell(i);
		    					
		    					str=(String)itt.get(((String)colnames[i]));
		    					
		    					
		    					
		    					
		    					
		    					
		    					//++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
		    					
		    					if(str.indexOf("<?xml ")>=0 ){
									
									String startStr = StringUtils.getStartString(str, "<?xml ");
									String endStr = StringUtils.getEndString(str, ">");
									
									str = StringUtils.getXmlString(str);
									
									if(XmlUtils.examineXml(str)){
										
										Document document = null;
										try{
											document = DocumentHelper.parseText(str);
											List<TableColumnsTask>	xmlcols = xmlColNameMap.get(colName);
											if(null!=xmlcols && xmlcols.size()>=1){
											//	System.out.println(">>xmlcols.size()==:"+xmlcols.size());
												for(TableColumnsTask   colTask:xmlcols ){
												//	System.out.println(">TableColumnsTask>>>==:"+colTask.getColumnName());
													String xml_node =colTask.getColumnName().split("☆☆")[2];
													//System.out.println(">>>>xml_node==:"+xml_node);
													String node = "//"+xml_node.split("☆")[0];
													String node_node = xml_node.split("☆",-1)[1];
												//	System.out.println(column+">>>>node==:"+node);
													List<Element> listUserNam = document.selectNodes(node);
													for(Element element:listUserNam){
													//	System.out.println(column+">>>>colTask.getColumnName()==:"+colTask.getColumnName()+"[][]=:"+element.getText());
												//		System.out.println(">>>>IIIIIIIIIIIIII==:"+xml_class_map.get(colTask.getColumnName()));
														String text = element.getText();
														
														String maskingText = text;
														if(null!=node_node && !node_node.trim().equals("") && null!=text && text.toLowerCase().indexOf(node_node.toLowerCase())>=0){
												//			System.out.println("%%%%%%%"+column+">>>>text==:"+text);
												//			System.out.println("%%%%%%%"+column+">>>>node_node==:"+node_node);
															String node_text = StringUtils.getValueByElement(text,node_node);
															
															String masking_node_text = clReader[xml_class_map.get(colTask.getColumnName())].encrypt(node_text);
												//			System.out.println(colTask.getColumnName()+"||node_text==:"+node_text+"||||masking_node_text=:"+masking_node_text);
															maskingText =	maskingText.replace(node_text, masking_node_text);
															
														}else{
															maskingText = clReader[xml_class_map.get(colTask.getColumnName())].encrypt(element.getText());
														}
														element.setText(maskingText);
														//element.setText(clReader[2].encrypt(element.getText()));
													}
												}
											}
											String asXML = document.asXML();
										//	System.out.println(asXML);
											
											cell.setCellValue((startStr+asXML+endStr));
											//target_pst.setString(count,startStr+asXML+endStr);
										}catch(Exception e){
											e.printStackTrace();
											
											cell.setCellValue(str);
											//target_pst.setString(count,strValue);
										}finally{
											document = null;
										}
										
									}else{
										//target_pst.setString(count,startStr+str+endStr);
										cell.setCellValue(startStr+str+endStr);
									}
		    					}else{
		    						
		    						
		    						if(colnames[i]!=null&&!"".equals(colnames[i])&&str!=null&&!"".equals(str)){
			    						if (index >=0 ){
			    							
			    							String newStr = clReader[index].encrypt(str);
			    							//newStr = newStr.replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");
			    							
			    							cell.setCellValue(newStr);
			    							//System.out.println(itt[i]);
			    							//itt[i]=clReader[index].encrypt(new String(str.getBytes("ISO-8859-1"),"UTF-8"));
			    							//itt[i]=new String(clReader[index].encrypt(str).getBytes("ISO-8859-1"),"GBK");
			    						}else{
			    							cell.setCellValue(str);
			    						}
			    					}
		    						
		    					}
		    					
		    					//++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
		    					
		    					/*if(null!=str){
	    							str=str.replace("&","-");
	    						}*/
//		    					if(itt.get(((String)colnames[i]))!=null&&!"".equals(itt.get(((String)colnames[i])))){
//		    						str=(String)itt.get(((String)colnames[i]));
//		    					}
				    				
		    					/*if(colnames[i]!=null&&!"".equals(colnames[i])&&str!=null&&!"".equals(str)){
		    						if (index >=0 ){
		    							cell.setCellValue(clReader[index].encrypt(str));
		    						}else {
		    							cell.setCellValue(str);
		    						}
		    					}else{
		    						cell.setCellValue(str);
		    					}*/
		    				}
		    			}
		    		}
	    		   	++rowCount;
		    	}
		    	outputStream = new FileOutputStream(StringUtils.getNewFilePath(this.targetDef.getFilePath())+this.fileName+this.fileSuffix);
				wb.write(outputStream);
				outputStream.close();
		    } 
	    	logger.info("retCode=0000;retMessage=文件脱敏完成!");
		    retMsg.setRetCode("0000");
		    retMsg.setRetMessage("脱敏完成");
			  
		} catch (Exception e) {
				// TODO Auto-generated catch block
			logger.info("retCode=0000;retMessage=文件脱敏异常!");
			retMsg.setRetCode("7999");
			retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  
		}finally{
			try{ 
				if(null!=outputStream ){
					outputStream.close();
				}
			}catch(Exception e){
				retMsg.setRetCode("7999");
				retMsg.setRetMessage("文件流未正常关闭"+e.getMessage());
			}
				
//			retCode = retMsg.getRetCode();
//			retMessage = retMsg.getRetMessage();
//			if(retCode.equals("0000") || retCode.equals("0001")){
//				tableTask.setStatus(4);
//			}else{
//				tableTask.setStatus(5);
//			}
//				
//			tableTask.setRetmessage(retCode+";"+retMessage);
//			tableTask.setEndDate(new Date());
//				
//			helper.updateTableTask(tableTask);//更新表状态
		}
	}
	/**
	 * .xlsx格式EXCEL文件脱敏(整体读取，小文件适用，大文件内存溢出)
	 * @param retMsg
	 * @param colnames
	 * @param colNames
	 * @param clReader
	 * @param retCode
	 * @param retMessage
	 * @param tableTask
	 * @param helper
	 */
	protected void encryptExcel2007(RetMsg retMsg,String[] colnames,List colNames,JavaClassReaderInterface[] clReader,String retCode,
			String retMessage,TableTask tableTask,Helper helper){
		Iterator readExcel2007 = null;
		try{
			readExcel2007 = ExcelUtil.readExcel2007it(this.sourceFilePath, 0, colnames);
		} catch (Exception e1) {
			logger.error("retCode=9978;retMessage=获取文件数据异常:"+e1.getMessage());
			//  updateResultDetails(retMsg,id,"9999",repConn,"0");
			retMsg.setRetCode("7978");
			retMsg.setRetMessage("获取文件数据异常:"+e1.getMessage());
			 
			return;
		}
		OutputStream outputStream = null;
		try {
			logger.debug(">>>this.targetDef.getFilePath()+==:"+StringUtils.getNewFilePath(this.targetDef.getFilePath()));
			logger.debug(">>>this.targetDef.getFileCharset()+==:"+StringUtils.getNewFilePath(this.targetDef.getFilePath()));
	    	XSSFWorkbook wb = new XSSFWorkbook();
	    	XSSFSheet st = wb.createSheet("Sheet1");

	    	int rowCount = -1;
	    	int index = -1;
		    
			OK://将下面的while (sb != null) {	循环定义成OK  这样在嵌套循环中使用break OK 就可以跳出整个循环
		    if (readExcel2007 != null) {
		    	rowCount = 0;
		    	String colName = "";
		    	Map itt = null;
		    	XSSFRow row = null;
		    	String str = null;
		    	XSSFCell cell = null;
		    	int i=0;
		    	while(readExcel2007.hasNext()){
		    		if(this.pool.IS_POOL_STOP){
			    		logger.info("线程手动执行结束!");
			    		break;
					} 
		    		itt = (Map)readExcel2007.next();
		    		row = st.createRow(rowCount); 
		    		if(rowCount==0&&fileHeader.equalsIgnoreCase("N")){//Y:有头文件 N:无头文件有列名 T:无头文件无列名
		    			if (itt.size()>0){   
		    				i = 0;
		    				for (; (colnames != null) && (i < colnames.length); i++)
		    				{	
		    					cell = row.createCell(i);
				    				
		    					if(itt.get(((String)colnames[i]))!=null&&!"".equals(itt.get(((String)colnames[i])))){
		    						str=(String)itt.get(((String)colnames[i]));
		    					}
				    				
		    					if(colnames[i]!=null&&!"".equals(colnames[i])&&str!=null&&!"".equals(str)){
		    						cell.setCellValue(str);
		    					}
		    				}
		    			}
		    		}else {
		    			if (itt.size()>0){   
		    				i = 0;
			    			   
		    				for (; (colnames != null) && (i < colnames.length); i++)
		    				{
		    					colName = colnames[i].replaceAll("\r|\n", "");		  
		    					index = colNames.indexOf(colName);
			   		    			
		    					cell = row.createCell(i);
				    				
		    					if(itt.get(((String)colnames[i]))!=null&&!"".equals(itt.get(((String)colnames[i])))){
		    						str=(String)itt.get(((String)colnames[i]));
		    					}
				    				
		    					if(colnames[i]!=null&&!"".equals(colnames[i])&&str!=null&&!"".equals(str)){
		    						if (index >=0 ){
		    							cell.setCellValue(clReader[index].encrypt(str));
		    						}else {
		    							cell.setCellValue(str);
		    						}
		    					}
		    				}
		    			}
		    		}
	    		    
	    		   ++rowCount;
		    	}
		    	outputStream = new FileOutputStream(StringUtils.getNewFilePath(this.targetDef.getFilePath())+this.fileName+this.fileSuffix);
				wb.write(outputStream);
				outputStream.close();
		    }
		    retMsg.setRetCode("0000");
		    retMsg.setRetMessage("脱敏完成");
			  
		} catch (Exception e) {
				// TODO Auto-generated catch block
			retMsg.setRetCode("7977");
			retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  
		}finally{
			try{	 
				if(null!=outputStream ){
					outputStream.close();
				}
			}catch(Exception e){
				retMsg.setRetCode("7999");
				retMsg.setRetMessage("文件流未正常关闭"+e.getMessage());
			}
				
			retCode = retMsg.getRetCode();
			retMessage = retMsg.getRetMessage();
			if(retCode.equals("0000") || retCode.equals("0001")){
				tableTask.setStatus(4);
			}else{
				tableTask.setStatus(5);
			}
				
			tableTask.setRetmessage(retCode+";"+retMessage);
			tableTask.setEndDate(new Date());
				
			helper.updateTableTask(tableTask);//更新表状态
		}
	}
	/**
	 * .xlsx格式EXCEL文件脱敏(按行读取，解决文件内存溢出)
	 * @param retMsg
	 * @param colnames
	 * @param colNames
	 * @param clReader
	 * @param retCode
	 * @param retMessage
	 * @param tableTask
	 * @param helper
	 */
	protected void encryptExcel2007A(RetMsg retMsg,String[] colnames,List<String> colNames,JavaClassReaderInterface[] clReader,String retCode,
			String retMessage,Helper helper,String sheetName,Map<String,List<TableColumnsTask>> xmlColNameMap
			,Map<String,Integer> xml_class_map)throws Exception{
//		try{
			int colnamesl = colnames.length;
			List<String[]> stringList = ExcelUtil.readExcel2007FirstSheet(this.sourceFilePath,colnamesl);
			Iterator stringIter = stringList.iterator();
			
			List<String[]> stringListNext = new ArrayList();
			int rowCount = -1;
	    	int index = -1;
			OK://将下面的while (sb != null) {	循环定义成OK  这样在嵌套循环中使用break OK 就可以跳出整个循环
				if (stringIter != null) {
			    	rowCount = 0;
			    	String colName = "";
			    	String[] itt = new String[]{};
//			    	XSSFRow row = null;
			    	String str = null;
//			    	XSSFCell cell = null;
			    	int i=0;
			    	while(stringIter.hasNext()){
			    		if(this.pool.IS_POOL_STOP){
				    		logger.info("线程手动执行结束!");
				    		break;
						} 
			    		itt = (String[])stringIter.next();
			    		int ittl = itt.length;
			    		if(rowCount>0){
			    			if (ittl>0){ 
			    				i = 0;
			    				for (; (colnames != null) && (i < colnamesl); i++)
			    				{
			    					colName = colnames[i].replaceAll("\r|\n", "");		  
			    					
			    					index = colNames.indexOf(colName);
			    					logger.info("index=:"+index+"|colName=:"+colName+"|colNames=:"+colNames);
					    			
			    					if(itt[i]!=null&&!"".equals(itt[i])){
			    						str=(String)itt[i];
			    					//	logger.info(colName+"["+i+"]"+str);
			    						if(null!=str){
			    /*&lt; <  小于号 | &gt;   >  大于号  | &amp;  &  和  | &apos; '  单引号  | &quot; "  双引号*/			    							
			    						}
			    					}	
			    					//++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
			    					if(str.indexOf("<?xml ")>=0 ){/*
			    						
			    						logger.info("str=:"+str);
										String startStr = StringUtils.getStartString(str, "<?xml ");
										String endStr = StringUtils.getEndString(str, ">");
										
										str = StringUtils.getXmlString(str);
										
										if(XmlUtils.examineXml(str)){
											
											Document document = null;
											try{
												document = DocumentHelper.parseText(str);
												List<TableColumnsTask>	xmlcols = xmlColNameMap.get(colName);
												if(null!=xmlcols && xmlcols.size()>=1){
												//	System.out.println(">>xmlcols.size()==:"+xmlcols.size());
													for(TableColumnsTask   colTask:xmlcols ){
													//	System.out.println(">TableColumnsTask>>>==:"+colTask.getColumnName());
														String xml_node =colTask.getColumnName().split("☆☆")[2];
														//System.out.println(">>>>xml_node==:"+xml_node);
														String node = "//"+xml_node.split("☆")[0];
														String node_node = xml_node.split("☆",-1)[1];
													//	System.out.println(column+">>>>node==:"+node);
														List<Element> listUserNam = document.selectNodes(node);
														for(Element element:listUserNam){
														//	System.out.println(column+">>>>colTask.getColumnName()==:"+colTask.getColumnName()+"[][]=:"+element.getText());
													//		System.out.println(">>>>IIIIIIIIIIIIII==:"+xml_class_map.get(colTask.getColumnName()));
															String text = element.getText();
															
															String maskingText = text;
															if(null!=node_node && !node_node.trim().equals("") && null!=text && text.toLowerCase().indexOf(node_node.toLowerCase())>=0){
													//			System.out.println("%%%%%%%"+column+">>>>text==:"+text);
													//			System.out.println("%%%%%%%"+column+">>>>node_node==:"+node_node);
																String node_text = StringUtils.getValueByElement(text,node_node);
																
																String masking_node_text = clReader[xml_class_map.get(colTask.getColumnName())].encrypt(node_text);
																logger.info("masking_node_text==:"+masking_node_text);
													//			System.out.println(colTask.getColumnName()+"||node_text==:"+node_text+"||||masking_node_text=:"+masking_node_text);
																maskingText =	maskingText.replace(node_text, masking_node_text);
																
																logger.info("maskingText==:"+maskingText);
																
															}else{
																
																logger.info("colTask.getColumnName()==:"+colTask.getColumnName());
																logger.info("element.getText()==:"+element.getText());
																
																maskingText = clReader[xml_class_map.get(colTask.getColumnName())].encrypt(element.getText());
																
																logger.info("maskingText==:"+maskingText);
																
															}
															
															logger.info("maskingText==:"+maskingText);
															element.setText(maskingText);
															//element.setText(clReader[2].encrypt(element.getText()));
														}
													}
												}
												String asXML = document.asXML();
												logger.info(asXML);
												
												itt[i]=(startStr+asXML+endStr).replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");;;
												//target_pst.setString(count,startStr+asXML+endStr);
											}catch(Exception e){
												e.printStackTrace();
												
												itt[i] = str.replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");;;
												//target_pst.setString(count,strValue);
											}finally{
												document = null;
											}
											
										}else{
											//target_pst.setString(count,startStr+str+endStr);
											itt[i] = (startStr+str+endStr).replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");;
										}
			    					*/
			    						str =	str.replace("DZ=城厢镇东港街14号1幢106室","DZ=城厢镇东港街14号1幢****");
			    						str =	str.replace("GMSFZH=320585197604113493","GMSFZH=32058519760411****");
			    						str =	str.replace("周卓浩","***");
			    						str =  str.replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");
			    						itt[i] = str;
			    					
			    					}else{
			    						logger.info("非xml str=:"+str+"|index =:"+index );
			    						if(colnames[i]!=null&&!"".equals(colnames[i])&&str!=null&&!"".equals(str)){
			    							
			    							int ii=0;
			    							for(String colStr:colNames){
			    								ii++;
			    								if(getColName(colStr).equals(colnames[i])){
			    									index = ii;
			    									break;
			    								}
			    							}
				    						if (index >=0 ){
				    							//String newStr = clReader[index].encrypt(str);
				    							String newStr = replaceStr(str);
				    							newStr = newStr.replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");
				    							itt[i]=newStr;
				    						}else{
				    							itt[i]=str.replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");
				    						}
				    					
			    							if(null!= str && str.indexOf("320585198006119523")>=0){
			    								itt[i]=str.replace("320585198006119523","32058519800611****");	
			    							}
			    							
			    						
			    						
			    						}
			    					}
			    					//++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
			    					//_________________________________________________________________________________________
			    				}
			    			}
		    				stringListNext.add(itt);
			    		}else{
			    			if(fileHeader.equalsIgnoreCase("N")){//Y:有头文件 N:无头文件有列名 T:无头文件无列名
			    				stringListNext.add(itt);
				    		}else {
				    			if (ittl>0){ 
				    				i = 0;
				    				for (; (colnames != null) && (i < colnamesl); i++)
				    				{
				    					colName = colnames[i].replaceAll("\r|\n", "");		  
				    					index = colNames.indexOf(colName);
						    				
				    					if(itt[i]!=null&&!"".equals(itt[i])){
				    						str=(String)itt[i];
				    						/*if(null!=str){
				    							str=str.replace("&","-");
				    						}*/
				    					}	
				    					if(colnames[i]!=null&&!"".equals(colnames[i])&&str!=null&&!"".equals(str)){
				    						if (index >=0 ){
				    							//itt[i]=clReader[index].encrypt(str);
				    						String newStr = clReader[index].encrypt(str);
			    							newStr = newStr.replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");
			    							
			    							itt[i]=newStr;
				    						}else{
			    							itt[i]=str.replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");
				    						}
				    						
				    					}
				    				}
				    			}
				    			stringListNext.add(itt);
				    		}
			    		}
		    		    rowCount++;
			    	}
			    	ExcelXlsxWriterUtil eu = new ExcelXlsxWriterUtil();
			    	eu.process(StringUtils.getNewFilePath(this.targetDef.getFilePath())+this.fileName+this.fileSuffix, colnamesl, stringListNext.iterator(),this.strFileCharacter,sheetName);
			    }
	    		
	    		logger.info("retCode=0000;retMessage=文件脱敏完成!");
			    retMsg.setRetCode("0000");
			    retMsg.setRetMessage("脱敏完成");
//		}catch(Exception e){
//			logger.info("retCode=7977;retMessage=文件脱敏完成!");
//			retMsg.setRetCode("7977");
//			retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
//		}
	}
	
	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(TableTask tableTask, Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
		TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
	
	
	 /**
	   * 获取列名
	   * @param colName
	   * @return
	   */
	  private static String getColName(String colName){
		  if(colName.indexOf("xml☆☆")>=0){
			  
			  colName = colName.split("☆☆")[1];
			  
			  return colName;
		  }else{
			  return colName;
		  }
	  }
	  
	  private static String replaceStr(String content){
		  if(null==content){
			  return null;
		  }
		  if(content.length()>=4){
			  content = content.substring(0, content.length()-4)+"****";
		  }else{
			  StringBuffer newContent = new StringBuffer();
			  for(int i=0;i<content.length();i++){
				  newContent.append("*");
			  }
			  return newContent.toString();
		  }
		  return content;
	  }
	  
	  
	  public static void main(String[] arg){
		  
		  String content =" ";
		  
		  /*if(content.length()>=4){
			  content = content.substring(0, content.length()-4)+"****";
		  }else{
			  System.out.println("****");
		  }
		  */
		  System.out.println("content=:"+replaceStr(content));
		  
		  
		  
	  }
	  
	  
	  
	  
	  
	  
}
