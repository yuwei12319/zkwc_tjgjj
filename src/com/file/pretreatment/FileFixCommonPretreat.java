package com.file.pretreatment; 

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.AbstractFileToFilePretreat;
import com.core.pretreatment.PreTaskHis;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.PubMethod;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

public class FileFixCommonPretreat extends AbstractFileToFilePretreat {
	
	Logger logger = Logger.getLogger(FileFixCommonPretreat.class);
	Task task = null;
	ThreadPool pool = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	List<ScanResultsBean> scanResList = null;
	
	public FileFixCommonPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.scanResList = scanResList;
	}
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unchecked")
	public void run(){

		
		Long startTime = System.currentTimeMillis();
		
		logger.info(this.task.getTaskName()+"预处理开始!");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		SecurityRulesMapper srm = (SecurityRulesMapper)SpringUtil.getBean("securityRulesMapper");
		
		
		String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
		
		//Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
		
		  /*this.task.setStartDate(new Date());
		  this.task.setEndDate(null);
		  tm.updateByPrimaryKeySelective(this.task);*/
		  
		  TaskManager.updateNullTaskEndDate(this.task.getId());
		  TaskManager.updateNullTaskStartDate(this.task.getId());
		//记录预处理开始时间
	    TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		  
		String source_fileCharset = this.sourceDef.getFileCharset();//字符集
		String source_fileHeader = "Y";//this.sourceDef.getFileHeader();//文件头
		String source_filesPath =  StringUtils.getNewFilePath(this.sourceDef.getFilePath());//文件路径
		String source_fileSeparator = this.sourceDef.getFileSeparator();//文件分割符
		String source_fileSuffix = this.sourceDef.getFileSuffix();//文件后缀
		
		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
		
	//	String target_fileCharset = this.targetDef.getFileCharset();//字符集
	//	String target_fileHeader = this.targetDef.getFileHeader();//文件头
		String target_filesPath = this.targetDef.getFilePath();//文件路径
	//	String target_fileSeparator = this.targetDef.getFileSeparator();//文件分割符
	//	String target_fileSuffix = this.targetDef.getFileSuffix();//文件后缀
		
		String ruleFileName = ParamUtil.getParamValue("FL_RULE_NAME");
		
		List tempList = null;
		
		try{
			 tempList = FileUtils.getfileNameListByPath(source_filesPath,source_fileHeader,source_fileSuffix);	
		}catch(Exception e){
			 this.task.setRetmessage(StringUtils.getRetMessage(e.getMessage(), 50));
			 this.task.setStatus(10);
			  this.task.setEndDate(new Date());
			  tm.updateByPrimaryKeySelective(this.task);
			  return ;
		}
		
		
		
		
		if("".equals(source_fileSuffix)){
			if(null!=tempList && tempList.size()>0){
				List tpList = new ArrayList();
				for(int i=0;i<tempList.size();i++){
					String fi = tempList.get(i)+"";
					if(!fi.endsWith(ruleFileName))
						tpList.add(fi);
				}
				tempList = tpList;
			}
		}
		
		if(null==tempList || tempList.size()<1){
			 this.task.setRetmessage("获取到的文件空,请检查源路径文件!");
			 this.task.setStatus(10);
			  this.task.setEndDate(new Date());
			  tm.updateByPrimaryKeySelective(this.task);
			  return ;
		}
		
		logger.info(">>tempList.size()==:"+tempList.size());
		
		String filePath = "";//文件全路径
		String fileName = "";//文件名
		long fileSize=0L;
		 String cols= "";//列信息
		 String cols_len= "";//列长度信息
		 String[] colss= null;//列信息
		 String table_id=null;
		 
		 Helper helper = new Helper();
		 
		 delHistoryPre(this.task.getId());//清除预处理.
		 
		 PreTaskHis.insertPreHis(this.task);//插入操作历史记录
		 	Map scanResultsColsMap = null;//扫描结果Map
		 	Map getTableScanResultsMap = null;//扫描表用户结果
		 	
		//	logger.debug(">>>querySql==:"+querySql);
			try {
				scanResultsColsMap =  helper.getScanResults(this.task.getScanTaskId(), "FILE");
				
				getTableScanResultsMap = helper.getTableScanResults(this.task.getScanTaskId(), "FILE");
			} catch (SQLException e1) {
				// TODO Auto-generated catch block
					 this.task.setRetmessage("获取到的文件空!");
					 this.task.setStatus(10);
					  this.task.setEndDate(new Date());
					  tm.updateByPrimaryKeySelective(this.task);
					  return ;
			}
			
			logger.debug(">>扫描结果>scanResultsColsMap==:"+scanResultsColsMap);
			
			HashMap<String,HashMap<String,String>> hm = null;
			
			String scanRus = "";
			String elementId = "";
			  for (int i = 0; i < tempList.size(); i++) {
				  filePath = (String)tempList.get(i);//文件全路径
				  fileName = FileUtils.getFileName(source_filesPath,filePath,source_fileSuffix);//文件名去掉后缀
				  fileSize = FileUtils.getFileSize(filePath);
				  Date date = new Date();
				  
				  if(i==0){
					  List<String> ls = null;
					try {
//						String ruleFileName = ParamUtil.getParamValue("FL_RULE_NAME");
						ruleFileName = source_filesPath + ruleFileName;
						boolean isFile = FileUtils.isFile(ruleFileName);
						if(!isFile){
							logger.error("按位脱敏规则文件不存在::"+ruleFileName);
							return;
						}
						ls = ExcelUtil.readExcel2007_HT(ruleFileName);
					} catch (IOException e) {
						e.printStackTrace();
					} //读取excel文件脱敏策略
					hm = getRuleMap(ls);
				  }
				  
				  String fileN = fileName;
					 if(PubMethod.isEmpty(source_fileSuffix)){
						 
						 fileN = fileName ;
					 }else{
						 fileN = fileName + filePath.substring(filePath.lastIndexOf(46));
					 }
					HashMap<String,String> subHm = hm.get(fileN);
					
				  scanRus = source_filesPath+"^"+filePath;
				  logger.debug(">>scanRus==:"+scanRus);
				  
				  elementId =  (String)getTableScanResultsMap.get(scanRus);
				  TableTask table = new TableTask();
				  table.setTableId(UUIDUtil.getUUID());
					table.setTableNo(i+1+"");
					table.setTaskId(this.task.getId());
					table.setSourceId(this.sourceDef.getSourceTargetId());
					table.setTableName(filePath);
					table.setTableOwner(source_filesPath);
					table.setTargetTableOwner(target_filesPath);
					table.setTargetTableName(fileName);//目标表和源表名称一样
					table.setSourceId(this.task.getSourceId());
					table.setTargetId(this.task.getTargetId());
					table.setSubmitNumber(Long.parseLong(file_default_submit_num));
					table.setSkipDirtyData(this.task.getSkipDirtyData());
					table.setMaskWay("7");//文件脱敏
					
					table.setBussineType(subHm==null?"MOVE":"MASKING");
					//0启用1禁用
					table.setDisableStatus(0);
					
				//	table.setSourceCount(num_rows);//num_rows
					table.setSeqLevel(5);
					table.setStatus(2);//0初始化
					table.setCreatedBy(users.getUserId());
					table.setCreationDate(date);
					table.setThreadCount(this.task.getThreadCount());
					table.setThreadCount(1);
					table.setStoreSize(fileSize);
					ttm.insertSelective(table);
					
//					HashMap<String,Integer> hm1 = new HashMap<String,Integer>();
					//有列名   按文件中的列信息获取
						  try {
							if(".xls".equalsIgnoreCase(source_fileSuffix)||".XLS".equalsIgnoreCase(source_fileSuffix)||
									".xlsx".equalsIgnoreCase(source_fileSuffix)||".XLSX".equalsIgnoreCase(source_fileSuffix)){
								cols = ExcelUtil.getFristMapByFileExcelToName(source_fileHeader,filePath,source_fileCharset,
										source_fileSeparator,source_fileSuffix);
							}else{
								cols =  FileUtils.getfileColsByPath(filePath,source_fileHeader, source_fileSuffix, source_fileCharset, source_fileSeparator);
								cols_len =  FileUtils.getfileColsLengthByPath(filePath,source_fileHeader, source_fileSuffix, source_fileCharset, source_fileSeparator);
								
							}
							
							if(null == cols || cols.trim().equals("")){
								logger.debug("列信息为空!!");
								continue;
							}
							colss = cols.split(source_fileSeparator);
							String col_len[] = cols_len.split(source_fileSeparator);
							if(colss.length!=col_len.length){
								logger.debug("列信息异常，长度不一致！！");
								continue;
							}
							
							for(int j=0;j<colss.length;j++){
								
								scanRus = table.getTableName()+"^"+colss[j];
								
								logger.debug(">>scanRus==:"+scanRus);
								
								elementId =  (String)scanResultsColsMap.get(scanRus);
								
								TableColumnsTask column  = new TableColumnsTask();
								column.setColumnId(UUIDUtil.getUUID());
								column.setSeq(j);
								column.setTableId(table.getTableId());
								column.setColumnName(colss[j]);
								column.setDataType("");
								column.setPkFlag("");//是否为主键
								column.setDataLength(Integer.parseInt(col_len[j]));
								column.setNullable("");
								column.setElementId(elementId);
								column.setCreatedBy(users.getUserId());
								column.setCreationDate(date);
								column.setSynTag("N");
								column.setDisableStatus(0);
								if(subHm!=null){
									String ruleName = subHm.get(colss[j]);
									if(null != ruleName){
										
										List<SecurityRules> srList = srm.querySecurityRules(ruleName);
//									    SecurityRules sr = srList.get(0);
										if(srList!=null&&srList.size()>0){
											
											column.setSecurityRuleId(srList.get(0).getSecurityRuleId());
										}else{
											  logger.info(filePath+">>col>>::"+colss[j]+" 算法："+ruleName +"不存在！");
										}
									}
								}
								
								column.setBussineType(column.getSecurityRuleId() ==null?"MOVE":"MASKING");
								tctm.insertSelective(column);   
							}
							logger.info(filePath+">>cols>>::"+cols+"预处理完成!");
						  } catch (Exception e) {
							 logger.error("retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
							 //  updateResultDetails(retMsg,id,"9999",repConn,"0");
							//retMap.put("retCode","9982");
						//	retMap.put("retMessage", "获取列信息异常:"+e.getMessage());
							return;
						}
					
			  }
			  
			 TaskManager.updateTaskStatus(this.task.getId(), 2);
			  
			  Long endTime = System.currentTimeMillis();
			  //预处理结束时间
			  TaskManager.updateTaskEndDate(this.task.getId(), new Date());
			  PreTaskHis.updatePreHis(this.task);//修改历史记录
			  logger.info(this.task.getTaskName()+"预处理完成!用时:"+(endTime-startTime)/1000+"秒!");
		
	
	}
	private HashMap<String, HashMap<String, String>> getRuleMap(List<String> ls) {
		
		HashMap<String, HashMap<String, String>> hm = new HashMap<String, HashMap<String, String>>();
		
		String split= "~huarui~";
		for(String s : ls){
			String[] a = s.split(split);
			if(hm.get(a[0])==null){
				HashMap<String, String> subHm = new HashMap<String, String>();
				subHm.put(a[1], a[2]);
				hm.put(a[0], subHm);
			}else{
				HashMap<String, String> subHm = hm.get(a[0]);
				subHm.put(a[1], a[2]);
				hm.put(a[0], subHm);
			}
		}
		
		return hm;
	}
	/* (non-Javadoc)
	 * @see com.core.pretreatment.AbstractFileToFilePretreat#getThreadRowNum()
	 */
	@Override
	public int getThreadRowNum() {
		// TODO Auto-generated method stub
		return 0;
	}

	
	

	
	public static void main(String[] arg){
		
		String filePath = "H:/file/YUWEI_TEST";
		String source_fileHeader = "T";
		String source_fileCharset = "GBK";
		String source_fileSeparator = ",";
		
		try {
			String cols =  FileUtils.getfileColsByPath(filePath,source_fileHeader, null, source_fileCharset, source_fileSeparator);

		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}


}
