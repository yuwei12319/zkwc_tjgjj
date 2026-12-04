package com.core.pretreatment;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.FileUtils;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class FileToDbPretreatThread implements Runnable {

	Logger logger = Logger.getLogger(FileToDbPretreatThread.class);
	private String source_filesPath;
	private String filePath;
	private boolean flag = false;//是否表任务
	private Map getTableScanResultsMap;
	private Task task;
	private TableTask tableTask;
	private SourceTargetDef sourceDef;
	private SourceTargetDef targetDef;
	private String targetTabowner;
	private String sourceTabowner;
	private Users users;
	private Map<String,String> ddlList;
	private Map scanResultsColsMap;
	public FileToDbPretreatThread(String source_filesPath,String filePath,SourceTargetDef sourceDef,SourceTargetDef targetDef,Map getTableScanResultsMap,Task task,TableTask tableTask,String targetTabowner,
			String sourceTabowner,Users users,Map<String,String> ddlList,Map scanResultsColsMap,boolean flag) {
		this.source_filesPath = source_filesPath;
		this.filePath = filePath;
		this.getTableScanResultsMap = getTableScanResultsMap;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.targetTabowner = targetTabowner;
		this.sourceTabowner = sourceTabowner;
		this.users = users;
		this.ddlList = ddlList;
		this.scanResultsColsMap = scanResultsColsMap;
		this.flag = flag;//是否表任务(如果是主任务,传入false)
	}


	/**
	 * 从扫描结果得到表业务（脱敏还是迁移）
	 * 
	 * @return
	 */
	public String getBussineTypeTable(ScanResultsMapper srm, String scanTaskId,
			String tableOwner, String tableName) {
		String bussineType = "MOVE";
		List<ScanResults> list = srm.getScanResultsByTableName(scanTaskId,
				tableOwner, tableName);
		if (list.size() > 0) {
			bussineType = "MASKING";
		}
		return bussineType;
	}

	/**
	 * 从扫描结果得到列业务（得到扫描elementid）
	 * 
	 * @return
	 */
	public String getBussineTypeColumn(ScanResultsMapper srm,
			String scanTaskId, String tableOwner, String tableName,
			String columnName) {
		String elementId = null;
		List<ScanResults> list = srm.getScanResultsByColumnName(scanTaskId,
				tableOwner, tableName, columnName);
		if (list.size() > 0) {
			ScanResults sr = list.get(0);
			elementId = sr.getElementId();
		}
		return elementId;
	}
	
	
	
	@SuppressWarnings("unchecked")
	@Override
	public void run() {
	 	try {	
	 			TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
	 			TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil
	 			.getBean("templateRelationMapper");
	 			
	 			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		 		tableTask.setStartDate(new Date());
		 		tableTask.setTargetCount(0l);
	 			String source_fileCharset = this.sourceDef.getFileCharset();// 字符集
				String source_fileHeader = this.sourceDef.getFileHeader();// 文件头
				String source_fileSeparator = this.sourceDef.getFileSeparator();// 文件分割符
				String source_fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀
				//分隔符转义
				source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
				
				String fileName = FileUtils.getFileName(source_filesPath, filePath,
						source_fileSuffix);// 文件名去掉后缀
				long fileSize = FileUtils.getFileSize(filePath);
				Date date = new Date();
				
				String scanRus = source_filesPath+"^"+filePath;
				String elementId =  (String)getTableScanResultsMap.get(scanRus);
				if("N".equalsIgnoreCase(task.getAllTab())){//不抓取全部表
					if(null==elementId){
						return;
					}
				}
				tableTask.setTaskId(this.task.getId());
				tableTask.setTargetId(targetDef.getSourceTargetId());
				tableTask.setSourceId(this.sourceDef.getSourceTargetId());
				tableTask.setTableName(filePath);
				tableTask.setTableOwner(source_filesPath);
				tableTask.setTargetTableOwner(targetTabowner);
				if(fileName.contains(".")){
					fileName=fileName.substring(0,fileName.lastIndexOf("."));
				}
				if(fileName.contains("-_-")){
					fileName=fileName.substring(0,fileName.length()-4);
				}
				tableTask.setTargetTableName(fileName);// 目标表和源表名称一样
				tableTask.setSeqLevel(5);
				tableTask.setStatus(2);// 0初始化
				tableTask.setCreatedBy(users.getUserId());
				tableTask.setCreationDate(date);
				tableTask.setStoreSize(fileSize);
				String targetDataBaseType = this.targetDef.getDataBase();
				if("ORACLE".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("ORACLE_DEFAULT_SUBMIT_NUM")));
				}else if("DB2".equalsIgnoreCase(targetDataBaseType)){//DB2
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("DB2_DEFAULT_SUBMIT_NUM")));
				}else if("INFORMIX".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("INFORMIX_DEFAULT_SUBMIT_NUM")));
				}else if("MYSQL".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("MYSQL_DEFAULT_SUBMIT_NUM")));
				}else if("GBASE".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("GBASE_DEFAULT_SUBMIT_NUM")));
				}else if("SQLSERVER".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("SQLSERVER_DEFAULT_SUBMIT_NUM")));
				}else if("TERADATA".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("TERADATA_DEFAULT_SUBMIT_NUM")));
				}else if("MongoDB".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("MONGODB_DEFAULT_SUBMIT_NUM")));
				}else if("SYBASE".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("SYBASE_DEFAULT_SUBMIT_NUM")));
				}else if("DB2DPF".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("DB2DPF_DEFAULT_SUBMIT_NUM")));
				}else if("AS400".equalsIgnoreCase(targetDataBaseType)){
					tableTask.setSubmitNumber(Long.parseLong(ParamUtil.getParamValue("AS400_DEFAULT_SUBMIT_NUM")));
				}
				tableTask.setMaskWay("7");//文件脱敏
				tableTask.setBussineType(elementId ==null?"MOVE":"MASKING");
				tableTask.setThreadCount(this.task.getThreadCount());
				//zxs add 2017-07-26
				tableTask.setRebuildTarget(this.task.getRebuildTarget());
				tableTask.setDropTmp(this.task.getDropTmp());
				tableTask.setSubcategory(task.getTruncatetgtdata()==1?"Y":"N");
				
				//zxs add 2017-07-04
				
				String createTableSql =null;
				if(null!=ddlList){
					logger.info("SQL语句fileName"+fileName);
					String ddl = ddlList.get(fileName);
					if(null!= ddl){
						createTableSql = ddl.replace("$SCHEMA", tableTask.getTargetTableOwner());
					}
				}else{
					logger.info("ddlList is null!");
				}
				if(null==createTableSql){
					logger.info("没有"+fileName+"建表语句");
				}else{
					tableTask.setCreateTableSql(createTableSql);
				}
				//zxs add end 2017-07-04
				String cols = "";// 列信息
				String[] colss = null;// 列信息
				//0启用1禁用
				if("Y".equals(task.getAllTab())&& task.getExecuteType() == 1){
					tableTask.setDisableStatus(elementId ==null?1:0);
				}else{
					tableTask.setDisableStatus(0);
				}

				//有列名   按文件中的列信息获取
				  try {
					  //json文件处理逻辑
					if("J".equals(source_fileHeader)) {
						 //json文件处理逻辑
						colss = FileUtils.getJSONfileColsByPath(filePath,source_fileCharset);
				} else {
					if (".xls".equalsIgnoreCase(source_fileSuffix) || ".XLS".equalsIgnoreCase(source_fileSuffix)
							|| ".xlsx".equalsIgnoreCase(source_fileSuffix)
							|| ".XLSX".equalsIgnoreCase(source_fileSuffix)) {
						cols = ExcelUtil.getFristMapByFileExcelToName(source_fileHeader, filePath, source_fileCharset,
								source_fileSeparator, source_fileSuffix);
					} else {
						cols = FileUtils.getfileColsByPath(filePath, source_fileHeader, source_fileSuffix,
								source_fileCharset, source_fileSeparator);
					}

					if (null == cols || cols.trim().equals("")) {
						logger.error("列信息为空!!");
						return;
					}
					colss = cols.split(source_fileSeparator);
				}
					
					for(int j=0;colss!=null&&j<colss.length;j++){
						
						scanRus = tableTask.getTableName()+"^"+colss[j];
						
						logger.debug(">>scanRus==:"+scanRus);
						
						elementId =  (String)scanResultsColsMap.get(scanRus);
						
						TableColumnsTask column  = new TableColumnsTask();
						column.setColumnId(UUIDUtil.getUUID());
						column.setSeq(j);
						column.setTableId(tableTask.getTableId());
						column.setColumnName(colss[j]);
						column.setDataType("");
						column.setPkFlag("");//是否为主键
						column.setDataLength(0);
						column.setNullable("");
						column.setElementId(elementId);
						column.setCreatedBy(users.getUserId());
						column.setCreationDate(date);
						column.setSynTag("N");
						column.setDisableStatus(0);
						column.setBussineType(elementId ==null?"MOVE":"MASKING");
						
						if (null != elementId) {
							Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), elementId);
							column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
						}
						
						tctm.insertSelective(column);   
					}
					logger.info(filePath+">>cols>>::"+cols+"预处理完成!");
				  } catch (Exception e) {
					 logger.error("retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
					 return;
				}
		    tableTask.setEndDate(new Date());
			if(flag){
					ttm.updateByPrimaryKeySelective(tableTask);
			}else{
					ttm.insertSelective(tableTask);
			}
		} catch (Exception e) {
			logger.error("retCode=9982;retMessage=获取列信息异常:" + e.getMessage());
			return;
		}
		logger.info(filePath + "预处理完成!!");
	}
}