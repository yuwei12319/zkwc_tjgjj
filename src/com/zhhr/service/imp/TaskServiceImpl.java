package com.zhhr.service.imp;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.URLEncoder;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.zhhr.entity.*;
import com.zhhr.util.*;
import com.zhhr.vo.*;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.comet4j.core.util.BeanUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.core.mask.DbToDbCompareTabInfoThread;
import com.core.mask.bean.TaskMsg;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.github.pagehelper.PageInfo;
import com.hbase.utils.HbaseConnection;
import com.hbase.utils.HbaseUtils;
import com.hive.utils.HiveBroker;
import com.mongodb.utils.MongoDBUtils;
import com.mongodb.utils.MongoDbConnection;
import com.zhhr.dao.ComparTableInfoMapper;
import com.zhhr.dao.DataManagerMapper;
import com.zhhr.dao.DbStructureMapper;
import com.zhhr.dao.ImpTaskTablesMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskHisMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTableSpaceReleationMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.dao.UsersGroupMapper;
import com.zhhr.dao.CompareTabStructureTaskMapper;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TaskService;

@Service("taskService")
public class TaskServiceImpl implements TaskService {
	@Resource
	private TaskMapper taskMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetMapper;
	@Resource
	private ScanTaskMapper scanTaskMapper;
	@Resource
	private ScanTemplateMapper scanTemplateMapper;
	@Resource
	private SourceTargetDefService sourceTargetService;
	@Resource
	private DataManagerMapper dataManagerMapper;	
	@Resource
	private TaskTabownerRelationMapper taskTabownerRelationMapper;
	@Resource
	private TableColumnsTaskMapper tableColumnTaskMapper;
	@Resource
	private TableTaskMapper tableTaskMapper;
	@Resource
	private TemplateRelationMapper templateReleationMapper;
	@Resource
	private DbStructureMapper dbStructureMapper;
	@Resource
	private TaskTableSpaceReleationMapper taskTableSpaceRelMapper;
	@Resource
	private	TaskHisMapper taskHisMapper;
	@Resource
	private TablePagingMapper tablePagingMapper;
	@Resource
	private TablePartitionTaskMapper tablePartitionTaskMapper;
	@Resource
	private ImpTaskTablesMapper impTaskTablesMapper;
	@Resource
	private UsersGroupMapper usersGroupMapper;
	@Resource
	private ComparTableInfoMapper comparTableInfoMapper;
	
	@Resource
	private CompareTabStructureTaskMapper compareTabStructureTaskMapper;
	
	private static final String REVIEW_USER="审核用户";
	private Logger logger = Logger.getLogger(TaskServiceImpl.class);
	/**
	 * 分页查询
	 */
	public PageInfo<TaskBean> getTaskPage(String taskName,String sourceOrTargetName,
			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId) {
		
			if(sOrt.equals("source")){
				sOrt = "SOURCE_ID";//源
			}
			if(sOrt.equals("target")){
				sOrt = "TARGET_ID";//目标
			}
			if(!enforceStartDate.equals(""))
				enforceStartDate += " 00:00:00";
			if(!enforceEndDate.equals(""))
				enforceEndDate += " 23:59:59";
			taskName = taskName.trim();
			sourceOrTargetName = sourceOrTargetName.trim();
			
		 List<Task> taskList = taskMapper.getTaskPage(taskName,sourceOrTargetName,status,enforceStartDate,
				 enforceEndDate,sOrt,taskType,userId);
		 PageInfo<Task> pi = new PageInfo<Task>(taskList);
		 List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		 for(Task task:taskList){
			 TaskBean taskBean = new TaskBean();
			 taskBean.setId(task.getId());
			 taskBean.setTaskNo(task.getTaskNo());
			 taskBean.setTaskName(task.getTaskName());
			 taskBean.setCreationDate(task.getCreationDate());
			 taskBean.setScanTaskId(task.getScanTaskId());
			 taskBean.setTemplateId(task.getTemplateId());
			 SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			 if(sourceDef!=null){
				 taskBean.setSourceName(sourceDef.getName());
				 taskBean.setDataBase(sourceDef.getDataBase());
			 }
			 SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			 if(targetDef!=null){
				 taskBean.setTargetName(targetDef.getName());
				 taskBean.setDataBase(targetDef.getDataBase());
			 }
			 taskBean.setSourceId(task.getSourceId());
			 taskBean.setRebuildTarget(task.getRebuildTarget());
			 taskBean.setTargetId(task.getTargetId());
			 taskBean.setStartDate(task.getStartDate());
			 taskBean.setEndDate(task.getEndDate());
			 taskBean.setTimeDiffent(task.getTimeDiffent());
			 taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			 taskBean.setStatus(task.getStatus());
			 taskBean.setTaskType(task.getTaskType());
			 taskBean.setExecuteType(task.getExecuteType().toString());
			 taskBean.setExecuteWay(task.getExecuteWay().toString());
			 taskBean.setThreadCount(task.getThreadCount().toString());
			 taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			 taskBean.setPretreatmentLock(task.getPretreatmentLock());
			 
			 taskBean.setIsSysCount(task.getIsSysCount());
			 taskBean.setSkipDirtyData(task.getSkipDirtyData());
			 taskBean.setSkipTmptab(task.getSkipTmptab());
			 taskBean.setDropTmp(task.getDropTmp());
			 taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			 taskBean.setDescription(task.getDescription());
			 taskBean.setAttribute1(task.getAttribute1());
			 taskBean.setAttribute2(task.getAttribute2());
			 taskBean.setAttribute3(task.getAttribute3());
			 taskBean.setAttribute4(task.getAttribute4());
			 taskBean.setAttribute5(task.getAttribute5());
			 taskBean.setAttribute6(task.getAttribute6());
			 taskBean.setAttribute7(task.getAttribute7());
			 taskBean.setAttribute8(task.getAttribute8());
			 taskBean.setAttribute9(task.getAttribute9());
			 taskBean.setAttribute10(task.getAttribute10());
			 taskBean.setExecuteCondition(task.getExecuteCondition());
			 taskBeanList.add(taskBean);
		 }
		 PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		 taskbeanpi.setTotal(pi.getTotal());
		 
		 return taskbeanpi;
	}
	//分页查询排序
	public PageInfo<TaskBean> getTaskPage(String taskName,String sourceOrTargetName,
			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId,String onSortColumn,String onOrderColumn) {
		
		if(sOrt.equals("source")){
			sOrt = "SOURCE_ID";//源
		}
		if(sOrt.equals("target")){
			sOrt = "TARGET_ID";//目标
		}
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();
		
		List<Task> taskList = taskMapper.getTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
				enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		PageInfo<Task> pi = new PageInfo<Task>(taskList);
		List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		for(Task task:taskList){
			TaskBean taskBean = new TaskBean();
			taskBean.setId(task.getId());
			taskBean.setTaskNo(task.getTaskNo());
			taskBean.setTaskName(task.getTaskName());
			taskBean.setCreationDate(task.getCreationDate());
			taskBean.setScanTaskId(task.getScanTaskId());
			taskBean.setTemplateId(task.getTemplateId());
			//taskBean.setscan
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(task.getScanTaskId());
			if(null!=scanTask){
				taskBean.setScanTaskName(scanTask.getScanTaskName());
			}
			if(sourceDef!=null){
				taskBean.setSourceName(sourceDef.getName());
				taskBean.setDataBase(sourceDef.getDataBase());
				taskBean.setSourceType(sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			if(targetDef!=null){
				taskBean.setTargetName(targetDef.getName());
				taskBean.setTargetType(targetDef.getDataBase());
			}
			taskBean.setSourceId(task.getSourceId());
			taskBean.setRebuildTarget(task.getRebuildTarget());
			taskBean.setTargetId(task.getTargetId());
			taskBean.setStartDate(task.getStartDate());
			taskBean.setEndDate(task.getEndDate());
			taskBean.setTimeDiffent(task.getTimeDiffent());
			taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			taskBean.setStatus(task.getStatus());
			taskBean.setTaskType(task.getTaskType());
			taskBean.setExecuteType(task.getExecuteType().toString());
			taskBean.setExecuteWay(task.getExecuteWay().toString());
			taskBean.setThreadCount(task.getThreadCount().toString());
			taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			taskBean.setPretreatmentLock(task.getPretreatmentLock());
			//taskBean.setDataBase(sourceDef.getDataBase());
			taskBean.setIsSysCount(task.getIsSysCount());
			taskBean.setSkipDirtyData(task.getSkipDirtyData());
			taskBean.setSkipTmptab(task.getSkipTmptab());
			taskBean.setDropTmp(task.getDropTmp());
			taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			taskBean.setDescription(task.getDescription());
			taskBean.setAttribute1(task.getAttribute1());
			taskBean.setAttribute2(task.getAttribute2());
			taskBean.setAttribute3(task.getAttribute3());
			taskBean.setAttribute4(task.getAttribute4());
			taskBean.setAttribute5(task.getAttribute5());
			taskBean.setAttribute6(task.getAttribute6());
			taskBean.setAttribute7(task.getAttribute7());
			taskBean.setAttribute8(task.getAttribute8());
			taskBean.setAttribute9(task.getAttribute9());
			taskBean.setAttribute10(task.getAttribute10());
			taskBean.setExecuteCondition(task.getExecuteCondition());
			taskBean.setShenheStatus(task.getShenheStatus());
			taskBeanList.add(taskBean);
		}
		PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
		
		return taskbeanpi;
	}
	
	
	
	//分页查询排序
	public PageInfo<TaskBean> getShenheTaskPage(String taskName,String sourceOrTargetName,
			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId,String onSortColumn,String onOrderColumn) {
		
		if(sOrt.equals("source")){
			sOrt = "SOURCE_ID";//源
		}
		if(sOrt.equals("target")){
			sOrt = "TARGET_ID";//目标
		}
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();
		
	//	List<Task> taskList = taskMapper.getTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
	//			enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		
		List<Task> taskList = taskMapper.getShenheTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
				enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		
		PageInfo<Task> pi = new PageInfo<Task>(taskList);
		List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		for(Task task:taskList){
			TaskBean taskBean = new TaskBean();
			taskBean.setId(task.getId());
			taskBean.setTaskNo(task.getTaskNo());
			taskBean.setTaskName(task.getTaskName());
			taskBean.setCreationDate(task.getCreationDate());
			taskBean.setScanTaskId(task.getScanTaskId());
			taskBean.setTemplateId(task.getTemplateId());
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			if(sourceDef!=null){
				taskBean.setSourceName(sourceDef.getName());
				taskBean.setDataBase(sourceDef.getDataBase());
				taskBean.setSourceType(sourceDef.getDataBase());
				
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			if(targetDef!=null){
				taskBean.setTargetName(targetDef.getName());
				taskBean.setTargetType(targetDef.getDataBase());
				
			}
			taskBean.setSourceId(task.getSourceId());
			taskBean.setRebuildTarget(task.getRebuildTarget());
			taskBean.setTargetId(task.getTargetId());
			taskBean.setStartDate(task.getStartDate());
			taskBean.setEndDate(task.getEndDate());
			taskBean.setTimeDiffent(task.getTimeDiffent());
			taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			taskBean.setStatus(task.getStatus());
			taskBean.setTaskType(task.getTaskType());
			taskBean.setExecuteType(task.getExecuteType().toString());
			taskBean.setExecuteWay(task.getExecuteWay().toString());
			taskBean.setThreadCount(task.getThreadCount().toString());
			taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			taskBean.setPretreatmentLock(task.getPretreatmentLock());
			//taskBean.setDataBase(sourceDef.getDataBase());
			taskBean.setIsSysCount(task.getIsSysCount());
			taskBean.setSkipDirtyData(task.getSkipDirtyData());
			taskBean.setSkipTmptab(task.getSkipTmptab());
			taskBean.setDropTmp(task.getDropTmp());
			taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			taskBean.setDescription(task.getDescription());
			taskBean.setAttribute1(task.getAttribute1());
			taskBean.setAttribute2(task.getAttribute2());
			taskBean.setAttribute3(task.getAttribute3());
			taskBean.setAttribute4(task.getAttribute4());
			taskBean.setAttribute5(task.getAttribute5());
			taskBean.setAttribute6(task.getAttribute6());
			taskBean.setAttribute7(task.getAttribute7());
			taskBean.setAttribute8(task.getAttribute8());
			taskBean.setAttribute9(task.getAttribute9());
			taskBean.setAttribute10(task.getAttribute10());
			taskBean.setShenheStatus(task.getShenheStatus());
			taskBean.setExecuteCondition(task.getExecuteCondition());
			taskBeanList.add(taskBean);
		}
		PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
		
		return taskbeanpi;
	}
	
	//分页查询排序
	public PageInfo<TaskBean> getImportTaskPage(String taskName,String sourceOrTargetName,
			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId,String onSortColumn,String onOrderColumn) {
		
		if(sOrt.equals("source")){
			sOrt = "SOURCE_ID";//源
		}
		if(sOrt.equals("target")){
			sOrt = "TARGET_ID";//目标
		}
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();
		
		List<Task> taskList = taskMapper.getImportTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
				enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		PageInfo<Task> pi = new PageInfo<Task>(taskList);
		List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		for(Task task:taskList){
			TaskBean taskBean = new TaskBean();
			taskBean.setId(task.getId());
			taskBean.setTaskNo(task.getTaskNo());
			taskBean.setTaskName(task.getTaskName());
			taskBean.setCreationDate(task.getCreationDate());
			taskBean.setScanTaskId(task.getScanTaskId());
			taskBean.setTemplateId(task.getTemplateId());
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			if(sourceDef!=null){
				taskBean.setSourceName(sourceDef.getName());
				taskBean.setDataBase(sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			if(targetDef!=null){
				taskBean.setTargetName(targetDef.getName());
			}
			taskBean.setSourceId(task.getSourceId());
			taskBean.setRebuildTarget(task.getRebuildTarget());
			taskBean.setTargetId(task.getTargetId());
			taskBean.setStartDate(task.getStartDate());
			taskBean.setEndDate(task.getEndDate());
			taskBean.setTimeDiffent(task.getTimeDiffent());
			taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			taskBean.setStatus(task.getStatus());
			taskBean.setTaskType(task.getTaskType());
			taskBean.setExecuteType(task.getExecuteType().toString());
			taskBean.setExecuteWay(task.getExecuteWay().toString());
			taskBean.setThreadCount(task.getThreadCount().toString());
			taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			taskBean.setPretreatmentLock(task.getPretreatmentLock());
			taskBean.setDataBase(sourceDef.getDataBase());
			taskBean.setIsSysCount(task.getIsSysCount());
			taskBean.setSkipDirtyData(task.getSkipDirtyData());
			taskBean.setSkipTmptab(task.getSkipTmptab());
			taskBean.setDropTmp(task.getDropTmp());
			taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			taskBean.setDescription(task.getDescription());
			taskBean.setAttribute1(task.getAttribute1());
			taskBean.setAttribute2(task.getAttribute2());
			taskBean.setAttribute3(task.getAttribute3());
			taskBean.setAttribute4(task.getAttribute4());
			taskBean.setAttribute5(task.getAttribute5());
			taskBean.setAttribute6(task.getAttribute6());
			taskBean.setAttribute7(task.getAttribute7());
			taskBean.setAttribute8(task.getAttribute8());
			taskBean.setAttribute9(task.getAttribute9());
			taskBean.setAttribute10(task.getAttribute10());
			taskBeanList.add(taskBean);
		}
		PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
		
		return taskbeanpi;
	}
	/**
	 * 通过ID查询
	 */
	public Task selectByPrimaryKey(String id) {
		
		return taskMapper.selectByPrimaryKey(id);
	}
	
	@Override
	public Task selectByTaskName(String taskName) {
		return taskMapper.selectByTaskName(taskName);
	}
	/**
	 * 删除
	 */
	@SuppressWarnings("unused")
	@Transactional
	public int delTask(String id) {
		
		//删除列
		String idArr [] = id.split(",");
		int columnCount = taskMapper.delTableColumn(idArr);
		//删除表
		int tableCount = taskMapper.delTable(idArr);
		//删关系
		int releationCount = taskTabownerRelationMapper.deleteByTaskId(idArr);
		//删关系
		int relCount = taskTableSpaceRelMapper.deleteByTaskId(id);		
		//删除库结构迁移
		int strucCount = dbStructureMapper.deleteByPrimaryKey(id);
		//删除任务历史
		int taskhisCount = taskHisMapper.deleteByTaskId(id);
		//删除表任务分页
		int tablePaging = tablePagingMapper.deleteByTaskId(id);
		//删除导入文件
		impTaskTablesMapper.deleteByTaskId(id);
		//删除任务
		return taskMapper.delTask(idArr);
	}
	/**
	 * 获取源
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public List<Map<String,String>> getSource(String mediaType,String userId) {
		
		 List<SourceTargetDef> sourceTargetList = null;
		 if(mediaType.equals("DIFFERENCE_DB_TO_DB") || mediaType.equals("DB_TO_DB") || mediaType.equals("DB_TO_FILE") || mediaType.equals("LOCALDB")){
			 sourceTargetList = sourceTargetMapper.getSourceTargetDefList("SOURCE","DB",userId,"");
		 }else if(mediaType.equals("FILE_TO_DB") || mediaType.equals("FILE_TO_FILE")){
			// sourceTargetList = sourceTargetMapper.getSourceTargetDefList("SOURCE","FILE",userId,"");
			 
			 sourceTargetList = sourceTargetMapper.getSftpFileSourceTargetDefList("SOURCE","FILE",userId,"");
			 
		 }else if(mediaType.equals("HDFS_TO_HDFS") || mediaType.equals("HDFS_TO_FILE")){
			 sourceTargetList = sourceTargetMapper.getSourceTargetDefList("SOURCE","HDFS",userId,"");
		 }
		 if(mediaType.equals("AS400LOCAL")){
			 sourceTargetList = sourceTargetMapper.getSourceTargetDefList("SOURCE","DB",userId,"AS400");
		 }
		 List<Map<String,String>> SourceMap = new ArrayList<Map<String,String>>();
		 for(int i=0;i<sourceTargetList.size();i++){
			  Map map = new HashMap(); 
			  map.put("sourceTargetId", sourceTargetList.get(i).getSourceTargetId());
			  map.put("name", sourceTargetList.get(i).getName());
			  SourceMap.add(map);
		 }
		 return SourceMap;
	}
	
	/**
	 * 获取目标
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public List<Map<String,String>> getTarget(String mediaType,String userId,String sourceId) {
		
		 List<SourceTargetDef> sourceTargetList = null;
		 if(sourceId.isEmpty()){
			 return null;
		 }
		 SourceTargetDef sourceTargetDef = sourceTargetMapper.selectByPrimaryKey(sourceId);
		 if( mediaType.equals("DB_TO_DB") || mediaType.equals("FILE_TO_DB") || mediaType.equals("LOCALDB")){
			 sourceTargetList = sourceTargetMapper.getSourceTargetDefList("TARGET","DB",userId,sourceTargetDef.getDataBase());
		
		 
		 
		 }else if(mediaType.equals("DB_TO_FILE") || mediaType.equals("FILE_TO_FILE") || mediaType.equals("HDFS_TO_FILE")){
			// sourceTargetList = sourceTargetMapper.getSourceTargetDefList("TARGET","FILE",userId,"");
			 sourceTargetList = sourceTargetMapper.getSftpFileSourceTargetDefList("TARGET","FILE",userId,"");
			 
			 
		 }else if(mediaType.equals("HDFS_TO_HDFS")){
			 sourceTargetList = sourceTargetMapper.getSourceTargetDefList("TARGET","HDFS",userId,"");
		 }else if(mediaType.equals("AS400LOCAL")){
			 sourceTargetList = new ArrayList<SourceTargetDef>();
		 }else if(mediaType.equals("DIFFERENCE_DB_TO_DB") ){
			 sourceTargetList = sourceTargetMapper.getSourceTargetDefList("TARGET","DB",userId,"");
				
		 }
		 
		 List<Map<String,String>> TargetMap = new ArrayList<Map<String,String>>();
		 for(int i=0;i<sourceTargetList.size();i++){
			  Map map = new HashMap(); 
			  map.put("sourceTargetId", sourceTargetList.get(i).getSourceTargetId());
			  map.put("name", sourceTargetList.get(i).getName());
			  TargetMap.add(map);
		 }
		 return TargetMap;
	}
	/**
	 * 获取目标
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public List<Map<String,String>> getTargets(String mediaType,String userId) {

		List<SourceTargetDef> sourceTargetList = null;
		if( mediaType.equals("DB_TO_DB") || mediaType.equals("FILE_TO_DB") || mediaType.equals("LOCALDB")){
			sourceTargetList = sourceTargetMapper.getSourceTargetDefList("TARGET","DB",userId,null);


		}else if(mediaType.equals("DB_TO_FILE") || mediaType.equals("FILE_TO_FILE") || mediaType.equals("HDFS_TO_FILE")){
			// sourceTargetList = sourceTargetMapper.getSourceTargetDefList("TARGET","FILE",userId,"");
			sourceTargetList = sourceTargetMapper.getSftpFileSourceTargetDefList("TARGET","FILE",userId,"");


		}else if(mediaType.equals("HDFS_TO_HDFS")){
			sourceTargetList = sourceTargetMapper.getSourceTargetDefList("TARGET","HDFS",userId,"");
		}else if(mediaType.equals("AS400LOCAL")){
			sourceTargetList = new ArrayList<SourceTargetDef>();
		}else if(mediaType.equals("DIFFERENCE_DB_TO_DB") ){
			sourceTargetList = sourceTargetMapper.getSourceTargetDefList("TARGET","DB",userId,"");

		}

		List<Map<String,String>> TargetMap = new ArrayList<Map<String,String>>();
		for(int i=0;i<sourceTargetList.size();i++){
			Map map = new HashMap();
			map.put("sourceTargetId", sourceTargetList.get(i).getSourceTargetId());
			map.put("name", sourceTargetList.get(i).getName());
			TargetMap.add(map);
		}
		return TargetMap;
	}
	/**
	 * 获取扫描
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public List<Map<String, String>> getScann(String sourceTargetId) {
		
		List<ScanTask> scanTaskList = scanTaskMapper.getScann(sourceTargetId);
		List<Map<String,String>> scanTaskMap = new ArrayList<Map<String,String>>();
		for(int i=0;i<scanTaskList.size();i++){
			Map map = new HashMap();
			map.put("scanTaskId", scanTaskList.get(i).getScanTaskId());
			map.put("scanTaskName", scanTaskList.get(i).getScanTaskName());
			scanTaskMap.add(map);
		}
		return scanTaskMap;
	}
	/**
	 * 获取算法模板
	 */
	public List<ScanTemplate> getDbScanTemplate() {
		
		return scanTemplateMapper.getTemplatePage("");
	}
	/**
	 * 获取DB用户
	 */
	public EasyTreeData getDbUser(String sourceTargetId,String type) {
			EasyTreeData easyUiTreeData = new EasyTreeData();
			ConnectionBroker cb =new ConnectionBroker();
			Statement st =null;
			ResultSet rs = null;
			Connection conn =null;
		try{
				easyUiTreeData.setId("1");
				if(type.equals("SOURCE")){
					easyUiTreeData.setWhetherRoot(true);
					easyUiTreeData.setText("库名");
				}else{
					easyUiTreeData.setWhetherRoot(true);
					easyUiTreeData.setText("目标");
				}
				SourceTargetDef sourceTargetDef= sourceTargetService.selectByPrimaryKey(sourceTargetId);
			
				conn = cb.makeConnection(sourceTargetId, "");
				st = conn.createStatement();
				List<EasyTreeData> chirldList = new ArrayList<EasyTreeData>();
				if("MongoDB".equals(sourceTargetDef.getDataBase())) {
					List<String> list=	MongoDBUtils.getMongoDbs((MongoDbConnection) conn);
					for(String db:list) {
						EasyTreeData easyUiData = new EasyTreeData();
						easyUiTreeData.setWhetherRoot(false);
						easyUiData.setId(db);
						easyUiData.setText(db);
						chirldList.add(easyUiData);
					}
				}else if("HBASE".equals(sourceTargetDef.getDataBase())) {
					List<String> list=	HbaseUtils.getNamespaces((HbaseConnection)conn);
					for(String db:list) {
						EasyTreeData easyUiData = new EasyTreeData();
						easyUiTreeData.setWhetherRoot(false);
						easyUiData.setId(db);
						easyUiData.setText(db);
						chirldList.add(easyUiData);
					}
				} else {
					String tableSpaceSql = dataManagerMapper.getDataBaseActivity("GET_ALL_OWNER", sourceTargetDef.getDataBase().toUpperCase());
					rs = st.executeQuery(tableSpaceSql);
					while(rs.next()){
						EasyTreeData easyUiData = new EasyTreeData();
						easyUiTreeData.setWhetherRoot(false);
						easyUiData.setId(rs.getString(1));
						easyUiData.setText(rs.getString(1));
						chirldList.add(easyUiData);
					}	
				}
					
					easyUiTreeData.setChildren(chirldList);
				
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			ConnectionBroker.dropConnection(conn);
		}
		return easyUiTreeData;
	}
	
	/**
	 * 获取DB用户
	 */
	public List<Map<String,String>> getDbUserList(String sourceTargetId,String type) {
		ConnectionBroker cb = new ConnectionBroker();
		Statement st = null;
		ResultSet rs = null;
		Connection conn = null;
		List<Map<String, String>> chirldList = new ArrayList<Map<String,String>>();
		try{
			SourceTargetDef sourceTargetDef = sourceTargetService
					.selectByPrimaryKey(sourceTargetId);

			conn = cb.makeConnection(sourceTargetId, "");
			st = conn.createStatement();
			String tableSpaceSql = dataManagerMapper.getDataBaseActivity(
					"GET_ALL_OWNER", sourceTargetDef.getDataBase());// ORACLE获取
			rs = st.executeQuery(tableSpaceSql);
			while (rs.next()) {
				Map<String,String> map = new HashMap<String,String>();
				map.put("textField", rs.getString(1));
				map.put("valueField",rs.getString(1));
				chirldList.add(map);
			}
			return chirldList;
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			ConnectionBroker.dropConnection(conn);
		}
		return chirldList;
	}
	/**
	 * 获取任务源
	 * @param sourceId
	 */
	public EasyTreeData getSourceUser(String taskId,String type){
			EasyTreeData easyUiTreeData = new EasyTreeData();
		try{
				easyUiTreeData.setId("1");
				if(type.equals("SOURCE")){
					easyUiTreeData.setWhetherRoot(true);
					easyUiTreeData.setText("源");
				}else{
					easyUiTreeData.setWhetherRoot(true);
					easyUiTreeData.setText("目标");
				}
				List<TaskTabownerRelation> taskTabownerReleationList = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(taskId);
			
				List<EasyTreeData> chirldList = new ArrayList<EasyTreeData>();
				for(int i=0;i<taskTabownerReleationList.size();i++){
					EasyTreeData easyUiData = new EasyTreeData();
					easyUiData.setId(taskTabownerReleationList.get(i).getSourceTabowner());
					easyUiData.setWhetherRoot(false);
					easyUiData.setText(taskTabownerReleationList.get(i).getSourceTabowner());
					chirldList.add(easyUiData);					
				}
				easyUiTreeData.setChildren(chirldList);
		}catch(Exception e){
			e.printStackTrace();
		}
			return easyUiTreeData;
	};
	/**
	 * 获取文件源URL
	 * @param sourceId
	 */
	public EasyTreeData getFileUrl(String sourceTargetId,String type,String taskType){
			EasyTreeData easyUiTreeData = new EasyTreeData();
		try{
			easyUiTreeData.setId("1");
			if(type.equals("SOURCE")){
				easyUiTreeData.setWhetherRoot(true);
				easyUiTreeData.setText("源");
			}else if(type.equals("TARGET")){
				easyUiTreeData.setWhetherRoot(true);
				easyUiTreeData.setText("目标");
			}
			
			SourceTargetDef sourceTargetDef= sourceTargetService.selectByPrimaryKey(sourceTargetId);
			List<EasyTreeData> chirldList = new ArrayList<EasyTreeData>();
			EasyTreeData easyUiData = new EasyTreeData();
			easyUiData.setWhetherRoot(false);
			easyUiData.setId(sourceTargetDef.getFilePath());
			easyUiData.setText(sourceTargetDef.getFilePath());
		/*	if(taskType.equals("FILE_TO_DB")){
				easyUiData.setWhetherRoot(true);
				List<EasyTreeData> children1 = new ArrayList<EasyTreeData>();
				File file = new File(sourceTargetDef.getFilePath());
				File file1[]= file.listFiles();
				for(int i=0;i<file1.length;i++){
					if(file1[i].isDirectory()){
						EasyTreeData easyTreeData1 = new EasyTreeData();
						String fileName = file1[i].getName();
						easyTreeData1.setId(fileName);
						easyTreeData1.setText(fileName);
						easyTreeData1.setHighCatalog(sourceTargetDef.getFilePath());
						children1.add(easyTreeData1);
					}
				}
				easyUiData.setChildren(children1);
			}*/
			chirldList.add(easyUiData);
			easyUiTreeData.setChildren(chirldList);
		}catch(Exception e){
			e.printStackTrace();
		}
		return easyUiTreeData;	
	}
	/**
	 * 添加任务
	 */
	@Transactional
	public int addTask(String id,String sourceTableOwner,String targetTableOwner,Task task,String userId) {
		try{
			
			Date date= new Date();
			String[] sourceTableOwnerArr  = sourceTableOwner.split(",");
			
			String[] targetTableOwnerArr  = null;
			
			if(!ContantsUtils.MASKING_TYPE_LOCALDB.equals(task.getTaskType())){
				targetTableOwnerArr  = targetTableOwner.split(",");
			}
		
			for(int i=0;i<sourceTableOwnerArr.length;i++){
				String releationId = UUIDUtil.getUUID();
				TaskTabownerRelation taskTabownerRelation = new TaskTabownerRelation();
				taskTabownerRelation.setId(releationId);
				taskTabownerRelation.setTaskId(id);
				if(sourceTableOwnerArr[i].equals("")){
					continue;
				}
				taskTabownerRelation.setSourceTabowner(sourceTableOwnerArr[i]);
				if(null !=targetTableOwner && !targetTableOwner.isEmpty()){
					taskTabownerRelation.setTargetTabowner(targetTableOwnerArr[i]);
				}
				taskTabownerRelation.setCreatedBy(userId);
				taskTabownerRelation.setCreationDate(date);
				taskTabownerRelationMapper.insertSelective(taskTabownerRelation);
			}
			//如果为本地脱敏，则自动判定为只脱敏，不抓取全表
			if(ContantsUtils.MASKING_TYPE_LOCALDB.equals(task.getTaskType())){
				task.setExecuteType(1);
				task.setRunMode("N");
			}
			task.setStatus(0);
			task.setId(id);
			task.setCreatedBy(userId);
			task.setLastUpdatedBy(userId);
			task.setCreationDate(date);
			task.setLastUpdateDate(date);
			ConnectionBroker cb = new ConnectionBroker();
			task.setTaskNo(Long.toString(cb.getSequence("HD_TASK", 1L)));
		}catch(Exception e){
			e.printStackTrace();
		}
		return taskMapper.insertSelective(task);
	}
	/**
	 * 用户权限
	 */
	public int IsAuthorized(String sourceId, String userId) {
		
		return taskMapper.IsAuthorized(sourceId,userId);
	}
	
	/**
	 * 校验任务名称
	 */
	public Task checkTaskName(String taskId, String taskName, String userId) {
		
		return taskMapper.checkTaskName(taskId,taskName,userId);
	}
	/**
	 * 获取当前模板
	 */
	public List<ScanTemplate> getCurrentTemplate(String scanTaskId) {
		
		return scanTemplateMapper.getCurrentTemplate(scanTaskId);
	}
	/**
	 * 获取列任务
	 */
	public List<TableColumnsTask> getColumnTask(String tableId){
		return tableColumnTaskMapper.getColumnTask(tableId);
	};	
	/**
	 * 获取算法模板
	 * @param user
	 * @param scanTaskId
	 * @param sourceId
	 * @return
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public List<ScanTemplate> getAlgorithmTemplate(Users user,String scanTaskId,String sourceId){
		//获取当前模板
		String userId = user.getUserId();
		if(scanTaskId.isEmpty()){
			return null;
		}
		List<ScanTemplate> scanCurrentTemplateList = this.getCurrentTemplate(scanTaskId);//当前模板
		List<TemplateRelation> currentReleation = templateReleationMapper.getElementAndRuleById(scanCurrentTemplateList.get(0).getTemplateId());
		//判断登录ID是否授权
		int isAuthorized = this.IsAuthorized(sourceId,userId);
		if(isAuthorized>0){//用户可更改模板
			//获取用户下所有
			List<ScanTemplate> scanTemplateList = new ArrayList<ScanTemplate>();
			if(scanCurrentTemplateList.size()==0){
				return null;
			}
			scanTemplateList = this.getCurrentTemplate("");
			String delIndex="";//找到要删掉(算法小于当前)模板的下标
			for(int i=0;i<scanTemplateList.size();i++){
				List<TemplateRelation> templateReleations = templateReleationMapper.getElementAndRuleById(scanTemplateList.get(i).getTemplateId());
				Map map = new HashMap();
				for(TemplateRelation templateReleation:templateReleations){
					map.put(templateReleation.getElementId(), templateReleation.getSecurityRuleId());
				}
				for(TemplateRelation templateReleation:currentReleation){
					if(delIndex.contains(String.valueOf(i))){
						break;
					}
					if(!map.containsKey(templateReleation.getElementId())){
						delIndex+=i+",";//要删除的下标
					}
				}
			}
			String delArr[] = delIndex.split(",");
			if(!delIndex.isEmpty()){
				for(int i=0;i<delArr.length;i++){
					int index=Integer.parseInt(delArr[i])-i;
					scanTemplateList.remove(index);
				}
			}
			
			for(int i=0;i<scanTemplateList.size();i++){
				if(scanTemplateList.get(i).getTemplateId().equals(scanCurrentTemplateList.get(0).getTemplateId())){
					scanTemplateList.remove(i);
				}
			}
			scanTemplateList.add(0,scanCurrentTemplateList.get(0));	
			return scanTemplateList;
		}else{
			return scanCurrentTemplateList;
		}
		
	}
	/**
	 * 修改
	 */
	@SuppressWarnings("unused")
	@Transactional
	public int updateByPrimaryKeySelective(Task record,String releation,String userId) {
		try{
			
			String taskIdArr []= {record.getId()};
			int flag = taskTabownerRelationMapper.deleteByTaskId(taskIdArr);
			Date date = new Date();
			record.setLastUpdateDate(date);
			record.setLastUpdatedBy(userId);
			String sourceTableOwnerArr [] =releation.split(",");
			for(int i=0;i<sourceTableOwnerArr.length;i++){
				String releationId = UUIDUtil.getUUID();
				TaskTabownerRelation taskTabownerRelation = new TaskTabownerRelation();
				taskTabownerRelation.setId(releationId);
				taskTabownerRelation.setTaskId(record.getId());
				if(sourceTableOwnerArr[i].contains("+") && sourceTableOwnerArr[i].contains("+")){
					taskTabownerRelation.setSourceTabowner(sourceTableOwnerArr[i].split("\\+")[0]);
					taskTabownerRelation.setTargetTabowner(sourceTableOwnerArr[i].split("\\+")[1]);
				}else{
					taskTabownerRelation.setSourceTabowner(sourceTableOwnerArr[i]);
					taskTabownerRelation.setTargetTabowner(sourceTableOwnerArr[i]);
				}
				taskTabownerRelation.setCreatedBy(userId);
				taskTabownerRelation.setCreationDate(date);
				taskTabownerRelationMapper.insertSelective(taskTabownerRelation);
			}
		}catch(Exception e){
			e.printStackTrace();
		}
		return taskMapper.updateByPrimaryKeySelective(record);
	}
	
	/**
	 * 脱敏扫描
	 * @return
	 */
	@SuppressWarnings("rawtypes")
	public List<Map> getScanTask(String scanTaskId){
		 List<Map> list = new ArrayList<Map>();
		 ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
		 Map<String,String> map = new HashMap<String,String>();
		 map.put("scanTaskId", scanTask.getScanTaskId());
		 map.put("scanTaskName", scanTask.getScanTaskName());
		 list.add(map);
		 return list;
	};
	
	/**
	 * 算法模板
	 */
	@SuppressWarnings("rawtypes")
	public List<Map> getTemplate(String templateId){
		ScanTemplate scanTemplate = scanTemplateMapper.selectByPrimaryKey(templateId);
		Map<String,String> map = new HashMap<String,String>();
		map.put("templateId", scanTemplate.getTemplateId());
		map.put("templateName", scanTemplate.getTemplateName());
		List<Map> list = new ArrayList<Map>();
		list.add(map);
		return list;
	};	
	/**
	 * 通过任务ID获取关系
	 */
	public  List<TaskTabownerRelation> getTaskTabOwnerReltion(String taskId){
		return taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(taskId);
	}
	/**
	 * 查看状态
	 */
	public TaskStatusPro lookTaskStatus(String taskId) {
		TaskStatusPro taskStatusPro = new TaskStatusPro();
		Task task = taskMapper.selectByPrimaryKey(taskId);
		
		
		List<Map<String,Long>> taskCountList = tableTaskMapper.getTaskCount(taskId);
		String totalnum = Long.toString(taskCountList.get(0).get("totalnum"));
		String comnum = Long.toString(taskCountList.get(0).get("comnum"));
		String failnum = Long.toString(taskCountList.get(0).get("failnum"));
		taskStatusPro.setTotalCount(totalnum);
		taskStatusPro.setCompleteCount(comnum);
		taskStatusPro.setFilareCount(failnum);
		
		if(totalnum=="0")totalnum="1";
		taskStatusPro.setTaskName(task.getTaskName());
		taskStatusPro.setStatus(task.getStatus().toString());
		double taskProing=((double) Integer.parseInt(comnum)/Integer.parseInt(totalnum))*100;
		taskStatusPro.setTaskProing(String.valueOf(Math.round(taskProing)));
		taskStatusPro.setExeceptionError(task.getRetmessage());
		return taskStatusPro;
	};
	
	/**
	 * 修改状态
	 * @return
	 */
	public int modStatus(String taskId,String status){
		return taskMapper.modStatus(taskId,status);
	}
	/**
	 * 通过任务ID获取源目标
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public List<Map> getSourceTargetById(String Id, String mediaType,String userId) {
		SourceTargetDef sourceTargetDef = sourceTargetService.selectByPrimaryKey(Id);
		if(sourceTargetDef==null){
			return null;
		}
		List<Map> list = new ArrayList<Map>();
		if(sourceTargetDef.getBusinessType().equals("TARGET")){//目标
			if(mediaType.equals("DB_TO_DB") || mediaType.equals("FILE_TO_DB")){
				mediaType ="DB";
			}
			if(mediaType.equals("DB_TO_FILE") || mediaType.equals("FILE_TO_FILE")){
				mediaType ="FILE";
			}			
			//增加审核用户查询条件 2018-06-25 wm
			List<SourceTargetDef> targetList =null;
			
			UsersGroup usersGroup=usersGroupMapper.getUserGroupByUsersId(userId);
			
			String userGroupName=usersGroup.getUserGroupName();
			if(REVIEW_USER.equals(userGroupName)){
				if("FILE".equals(mediaType)){
					targetList = sourceTargetMapper.getSourceTargetDefFileList("TARGET", mediaType, "","");
				}else{
					targetList = sourceTargetMapper.getSourceTargetDefList("TARGET", mediaType, "","");	
				}
				
				
			}else{
				if("FILE".equals(mediaType)){
					targetList = sourceTargetMapper.getSourceTargetDefFileList("TARGET", mediaType, "","");
				}else{
				 targetList = sourceTargetMapper.getSourceTargetDefList("TARGET", mediaType, userId,"");
				}
			}
			for(int i=0;i<targetList.size();i++){
				Map map = new HashMap();
				if(targetList.get(i).getSourceTargetId().equals(sourceTargetDef.getSourceTargetId())){
					map.put("name", targetList.get(i).getName());
					map.put("sourceTargetId", targetList.get(i).getSourceTargetId());
					list.add(0, map);//添加时目标放首位
					continue;
				}
				map.put("name", targetList.get(i).getName());
				map.put("sourceTargetId", targetList.get(i).getSourceTargetId());
				list.add(map);
			}
		}else{
			Map<String,String> map=new HashMap<String,String>();
			map.put("name", sourceTargetDef.getName());
			map.put("sourceTargetId", sourceTargetDef.getSourceTargetId());
			list.add(map);
		}
		return list;
	};	
	
	/* 校验是否可以执行
	 * @see com.zhhr.service.TaskService#checkExecuted()
	 */
	@Override
	public TaskMsg checkExecuted(Task task,SourceTargetDef sourceDef, SourceTargetDef targetDef) {
		TaskMsg taskMsg=new TaskMsg();
		if(sourceDef==null){
			taskMsg.setRetCode("8987");
			taskMsg.setRetMessage("找不到对应的源");
			return taskMsg;
		}else{
			
			
			try {
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				
				String databasePassword = sourceDef.getDatabasePassword();
				if(null!=databasePassword && !databasePassword.trim().equals("")){
					sourceDef.setDatabasePassword(stringEncrypter.encrypt(databasePassword));
				}
				
				
			} catch (EncryptionException e) {
				
				logger.error(e.getMessage());
				e.printStackTrace();
			}
			
		}
		
		
		if(null!=targetDef){
			try {
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				
				
				String databasePassword = targetDef.getDatabasePassword();
				if(null!=databasePassword && !databasePassword.trim().equals("")){
					targetDef.setDatabasePassword(stringEncrypter.encrypt(databasePassword));
				}
				
				
				
				
			} catch (EncryptionException e) {

				logger.error(e.getMessage());
				e.printStackTrace();
			}
		}
		
		
		
		//库到库
		if (ContantsUtils.MASKING_TYPE_DB_TO_DB.equalsIgnoreCase(task.getTaskType())){
			if(targetDef==null){
				taskMsg.setRetCode("8986");
				taskMsg.setRetMessage("找不到对应的目标");
				return taskMsg;
			}
			//校验源
			TaskMsg checkSource = checkDbConn(sourceDef, 1);
			if(!("0000".equals(checkSource.getRetCode())) && !("0001".equalsIgnoreCase(checkSource.getRetCode()))){
				//失败
				return checkSource;
			}
			//校验目标
			TaskMsg checkTarget = checkDbConn(targetDef, 2);
			if(!("0000".equals(checkTarget.getRetCode())) && !("0001".equalsIgnoreCase(checkTarget.getRetCode()))){
				//失败
				return checkTarget;
			}
			
			//校验目标表空间是否满足
			TaskMsg checkSpace = checkTablespace(task,targetDef);
			if(!("0000".equals(checkSpace.getRetCode())) && !("0001".equalsIgnoreCase(checkSpace.getRetCode()))){
				return checkSpace;
			}
			
			
		}else if(ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task.getTaskType())){
			//库到文件
			if(targetDef==null){
				taskMsg.setRetCode("8986");
				taskMsg.setRetMessage("找不到对应的目标");
				return taskMsg;
			}
			//校验源
			TaskMsg checkSource = checkDbConn(sourceDef, 1);
			if(!("0000".equals(checkSource.getRetCode())) && !("0001".equalsIgnoreCase(checkSource.getRetCode()))){
				//失败
				return checkSource;
			}
			//校验目标
			TaskMsg checkTarget=checkFileExist(targetDef, 2);
			if(!("0000".equals(checkTarget.getRetCode())) && !("0001".equalsIgnoreCase(checkTarget.getRetCode()))){
				//失败
				return checkTarget;
			}
		}else if(ContantsUtils.MASKING_TYPE_FILE_TO_DB.equalsIgnoreCase(task.getTaskType())){
			//文件到库
			if(targetDef==null){
				taskMsg.setRetCode("8986");
				taskMsg.setRetMessage("找不到对应的目标");
				return taskMsg;
			}
			//校验源
			TaskMsg checkSource=checkFileExist(sourceDef, 1);
			if(!("0000".equals(checkSource.getRetCode())) && !("0001".equalsIgnoreCase(checkSource.getRetCode()))){
				//失败
				return checkSource;
			}
			//校验目标
			TaskMsg checkTarget = checkDbConn(targetDef, 2);
			if(!("0000".equals(checkTarget.getRetCode())) && !("0001".equalsIgnoreCase(checkTarget.getRetCode()))){
				//失败
				return checkTarget;
			}
		}else if(ContantsUtils.MASKING_TYPE_FILE_TO_FILE.equalsIgnoreCase(task.getTaskType())){
			//文件到文件
			if(targetDef==null){
				taskMsg.setRetCode("8986");
				taskMsg.setRetMessage("找不到对应的目标");
				return taskMsg;
			}
			//校验源
			TaskMsg checkSource=checkFileExist(targetDef, 1);
			if(!("0000".equals(checkSource.getRetCode())) && !("0001".equalsIgnoreCase(checkSource.getRetCode()))){
				//失败
				return checkSource;
			}
			//校验目标
			TaskMsg checkTarget=checkFileExist(targetDef, 2);
			if(!("0000".equals(checkTarget.getRetCode())) && !("0001".equalsIgnoreCase(checkTarget.getRetCode()))){
				//失败
				return checkTarget;
			}
		}else if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){
			//本地脱敏
			//校验源
			TaskMsg checkSource = checkDbConn(sourceDef, 1);
			if(!("0000".equals(checkSource.getRetCode())) && !("0001".equalsIgnoreCase(checkSource.getRetCode()))){
				//失败
				return checkSource;
			}
			
			//校验目标表空间是否满足
			TaskMsg checkSpace = checkTablespace(task,sourceDef);
			if(!("0000".equals(checkSpace.getRetCode())) && !("0001".equalsIgnoreCase(checkSpace.getRetCode()))){
				return checkSpace;
			}
		}
		taskMsg.setRetCode("0000");
		return taskMsg;
	}
	
	
	/**
	 * 校验表空间是否足够
	 * @param task
	 * @param targetDef
	 * @return
	 */
	private TaskMsg checkTablespace(Task task,SourceTargetDef targetDef) {
		
		TaskMsg taskMsg=new TaskMsg();
		
		String checkTableSpace = ParamUtil.getParamValue("CHECKTABLESPACE");
		
		checkTableSpace = (null == checkTableSpace || "".equals(checkTableSpace.trim()))?"Y":checkTableSpace;
		if("N".equalsIgnoreCase(checkTableSpace)){
			taskMsg.setRetCode("0000");
			taskMsg.setRetMessage("不校验表空间直接执行!");
			return taskMsg;	
		}
		
		
		
		
		ConnectionBroker connectionBroker =new ConnectionBroker();
		Connection conn = null;
		Helper helper = new Helper();
		try{
			conn = connectionBroker.makeConnection(targetDef, "");
			if(null == task.getTgtTmpTableSpace() || "".equals(task.getTgtTmpTableSpace())){//未指定表空间
				//获取任务中的所有用户
				List<TaskTabownerRelation> relation = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(task.getId());
				String str = "";
				for (TaskTabownerRelation taskTabownerRelation : relation) {
					//获取原表大小所占空间
					Long tableSize = tableTaskMapper.getSizeByTaskIdAndOwner(task.getId(),taskTabownerRelation.getSourceTabowner());
					//获取目标用户所剩空间
					String sql = helper.getSqlByActivityKey(targetDef.getDataBase(), "GET_TABLESPACE_BY_USER");
					if(null==sql){
						taskMsg.setRetCode("0000");
						taskMsg.setRetMessage("没有对应的sql,跳过表空间大小检测!");
						logger.error("没有对应的sql,跳过表空间大小检测!");
						return taskMsg;
					}else{
						if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){
							sql = sql.replace("$OWNER", taskTabownerRelation.getSourceTabowner());
						}else{
							sql = sql.replace("$OWNER", taskTabownerRelation.getTargetTabowner());
						}
					}
					long targetFreeSize = DBUtils.queryCount(sql, conn);
					
					logger.info("tableSize=:"+tableSize+"||targetFreeSize=:"+targetFreeSize);
					
					if(targetFreeSize>(null==tableSize?0:tableSize)){
						continue;
					}else{
						str+=taskTabownerRelation.getTargetTabowner()+"用户下的的表空间不足;";
					}
				}
				if(!"".equals(str)){
					taskMsg.setRetCode("7999");
					taskMsg.setRetMessage(str);	
					return taskMsg;
				}else{
					taskMsg.setRetCode("0000");
					taskMsg.setRetMessage("表空间足够!");
					return taskMsg;
				}
			}else{//指定表空间
				//获取原数据的空间
				Long tableSize = tableTaskMapper.getSizeByTaskId(task.getId());
				//获取表空间剩余容量
				String sql = helper.getSqlByActivityKey(targetDef.getDataBase(), "GET_TABLESPACE_BY_SPACENAME");
				if(null==sql){
					taskMsg.setRetCode("0000");
					taskMsg.setRetMessage("没有对应的sql,跳过表空间大小检测!");
					logger.error("没有对应的sql,跳过表空间大小检测!");
					return taskMsg;
				}else{
					sql = sql.replace("$SPACENAME", task.getTgtTmpTableSpace());
				}
				long targetFreeSize = DBUtils.queryCount(sql, conn);
				
				logger.info("targetFreeSize=:"+targetFreeSize+"|tableSize==:"+tableSize);
				
				if(targetFreeSize>(null==tableSize?0:tableSize)){
					taskMsg.setRetCode("0000");
					taskMsg.setRetMessage("表空间足够!");
					return taskMsg;
				}else{
					taskMsg.setRetCode("7999");
					taskMsg.setRetMessage(task.getTgtTmpTableSpace()+"表空间不足!");	
					return taskMsg;
				}
			}
		}catch(Exception e){
			taskMsg.setRetCode("7999");
			taskMsg.setRetMessage("目标表空间不足!"+e.getMessage());	
			return taskMsg;
		}finally{
			if(null!=conn){
				try {
					conn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
				conn = null;
			}
		}
	}
	/**检查数据库是否可以链接上
	 * @param sourceTargetDef
	 * @param flag  1是源,2是目标
	 * @return
	 */
	@SuppressWarnings("unused")
	public TaskMsg checkDbConn(SourceTargetDef sourceTargetDef,Integer flag){
		TaskMsg taskMsg=new TaskMsg();
		ConnectionBroker connectionBroker =new ConnectionBroker();
		try{
			Connection conn = connectionBroker.makeConnection(sourceTargetDef, "");
			taskMsg.setRetCode("0000");
			taskMsg.setRetMessage("连接成功");
			return taskMsg;
		}catch(Exception e){
			if(1==flag){//源
				taskMsg.setRetCode("8989");
				taskMsg.setRetMessage("源连接失败:"+e.getMessage());	
				return taskMsg;
			}else{
				taskMsg.setRetCode("8988");
				taskMsg.setRetMessage("目标连接失败:"+e.getMessage());	
				return taskMsg;
			}
		}
	}
	
	/**检查文件路径是否存在
	 * @param sourceTargetDef
	 * @param flag 1是源,2是目标
	 * @return
	 */
	public TaskMsg checkFileExist(SourceTargetDef sourceTargetDef,Integer flag){
		TaskMsg taskMsg=new TaskMsg();
		
		if(null !=sourceTargetDef.getMediaType() && "SFTP".equals(sourceTargetDef.getMediaType())){
			taskMsg.setRetCode("0000");
	    	taskMsg.setRetMessage("文件检验成功");
	    	return taskMsg;
		}
		
		
		
		try{
            File file = new File(sourceTargetDef.getFilePath());
            if(!file.exists()){//不存在
            	if(1==flag){
            		taskMsg.setRetCode("8985");
            		taskMsg.setRetMessage("源文件不存在!");
            		return taskMsg;
            	}else{
            		taskMsg.setRetCode("8984");
            		taskMsg.setRetMessage("目标文件不存在");
            		return taskMsg;
            	}
            }else{
            	taskMsg.setRetCode("0000");
            	taskMsg.setRetMessage("文件检验成功");
            	return taskMsg;
            }
		}catch(Exception e){
			if(1==flag){
        		taskMsg.setRetCode("8985");
        		taskMsg.setRetMessage("源文件不存在!");
        		return taskMsg;
			}else{
        		taskMsg.setRetCode("8984");
        		taskMsg.setRetMessage("目标文件不存在");
        		return taskMsg;
			}	
		}
	}
	
	/**
	 * 查询预处理关系
	 */
	public int getPrepareRel(String taskId,String releation){
		Task task = taskMapper.selectByPrimaryKey(taskId);
		int retNum = 1;//用户关系不变
		List<TaskTabownerRelation> taskTabownRel = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(taskId);
		Map<String,String> map = new HashMap<String, String>();
		
		
		for(TaskTabownerRelation taskownerRel:taskTabownRel){
			if(!task.getTaskType().equals("LOCALDB")){
				String taskReleation = taskownerRel.getSourceTabowner()+"+"+taskownerRel.getTargetTabowner();
				map.put(taskReleation, taskReleation);
			}else{
				String taskReleation = taskownerRel.getSourceTabowner();
				map.put(taskReleation, taskReleation);				
			}
		}
		String releationArr [] = releation.split(",");
		if(taskTabownRel.size()!=releationArr.length){
			retNum =0;
		};
		
		for(int i=0;i<releationArr.length;i++){
			if(!map.containsKey(releationArr[i])){
				retNum =0;
			}			
		}
		return retNum;
	};
	
	/**
	 * 更新表任务
	 */
	public int updateTableTask(Task task){
		TableTask tableTask = new TableTask();
		tableTask.setTaskId(task.getId());
		tableTask.setIsSysCount(task.getIsSysCount());//表数据量是否取系统	
		tableTask.setSkipDirtyData(task.getSkipDirtyData());//是否跳过脏数据
		//tableTask.setSkipTmptab(task.getSkipTmptab());//是否跳过临时表
		tableTask.setDropTmp(task.getDropTmp());//删除临时表
		tableTask.setThreadCount(task.getThreadCount());//线程数
		tableTask.setRebuildTarget(task.getRebuildTarget());//重建目标表
		return tableTaskMapper.updateTableTaskByTaskId(tableTask);
	}
	@Override
	public int addTimedTask(TimedTaskBean vo) {
		return taskMapper.addTimedTask(vo);
	}
	@SuppressWarnings("rawtypes")
	@Override
	public List<Map> getTimedTasks(String date) {
		return null;
	}
	@Override
	public int delTimedTask(String id) {
		return taskMapper.delTimedTask(id);
	}
	@Override
	public TimedTaskBean getTimedTaskByTaskId(String id) {
		return taskMapper.getTimedTaskByTaskId(id);
	}
	@Override
	public int updateTimedTask(TimedTaskBean taskvo) {
		TimedTaskBean ttb = taskMapper.getTimedTaskByTaskId(taskvo.getId()); 
		if(ttb != null){
			return taskMapper.updateTimedTask(taskvo); 
		}else{
			taskvo.setTimed_id(UUIDUtil.getUUID());
			return taskMapper.addTimedTask(taskvo); 
		}
	};	
	
	//获取表空间
	@SuppressWarnings({ "unused", "rawtypes", "unchecked" })
	public  EasyTreeData getTablespaceByTaskId(String taskId,String type){
		EasyTreeData easyTreeData = new EasyTreeData();
		Connection conn =null;
		Statement state = null;
		ResultSet rs = null;
		try {
			Task task = taskMapper.selectByPrimaryKey(taskId);
			List<TaskTabownerRelation> list = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(taskId);
			if(list.size()==0){//编辑时传dbstructureID
				 DbStructure dbStrucTure = dbStructureMapper.selectByPrimaryKey(taskId);
				 task = taskMapper.selectByPrimaryKey(dbStrucTure.getTaskId());
				 list = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(task.getId());
			}
			if(type.equals("SOURCE")){
				String sourceId = task.getSourceId();
				ConnectionBroker cb = new ConnectionBroker();
				conn  = cb.makeConnection(sourceId, "");
				String sql = dataManagerMapper.getDataBaseActivity("GET_DATA_USER1", "ORACLE");
				state = conn.createStatement();
				rs = state.executeQuery(sql);
			}else{
				String targetId = task.getTargetId();
				ConnectionBroker cb = new ConnectionBroker();
				conn  = cb.makeConnection(targetId, "");
				String sql = dataManagerMapper.getDataBaseActivity("GET_DATA_USER1", "ORACLE");
				state = conn.createStatement();
				rs = state.executeQuery(sql);				
			}
			Map<String,String> map = new HashMap();
			List<EasyTreeData> childList = new ArrayList<EasyTreeData>();
			while(rs.next()){
//				map.put(rs.getString(1), rs.getString(3)+"-yangjl-"+rs.getString(4));
				
				EasyTreeData defaultSpaceData = new EasyTreeData();
				EasyTreeData templateSpaceData = new EasyTreeData();
				if(type.equals("SOURCE")){
					easyTreeData.setText("源表空间");
					easyTreeData.setWhetherRoot(true);
//					String sourceowner = rel.getSourceTabowner();
//					String tableSpace = map.get(sourceowner);
//					if(tableSpace==null){
//						continue;
//					}
					if(rs.getString(1)==null){
						continue;
					}
//					defaultSpaceData.setText(rs.getString(1));
//					defaultSpaceData.setId(rs.getString(1));
					templateSpaceData.setText(rs.getString(1));
					templateSpaceData.setId(rs.getString(1));
//					childList.add(defaultSpaceData);
					childList.add(templateSpaceData);
				}
				if(type.equals("TARGET")){
					easyTreeData.setText("目标表空间");
					easyTreeData.setWhetherRoot(true);
//					String targetown = rel.getTargetTabowner();
//					String tableSpace = map.get(targetown);
//					if(tableSpace==null){
//						continue;
//					}
					if(rs.getString(1)==null){
						continue;
					}
//					defaultSpaceData.setText(rs.getString(1));
//					defaultSpaceData.setId(rs.getString(1));
					templateSpaceData.setText(rs.getString(1));
					templateSpaceData.setId(rs.getString(1));
//					childList.add(defaultSpaceData);
					childList.add(templateSpaceData);					
				}	
			}
			
			easyTreeData.setChildren(childList);
		} catch (Exception e) {
			
			e.printStackTrace();
		}
		return easyTreeData;
	}
	
	/**
	 * 获取表空间
	 * DB2数据库
	 */
	@SuppressWarnings("unused")
	public  EasyTreeData getDB2TablespaceByTaskId(String taskId,String type){
		EasyTreeData easyTreeData = new EasyTreeData();
		Connection conn =null;
		Statement state = null;
		ResultSet rs = null;
		try {
			Task task = taskMapper.selectByPrimaryKey(taskId);
			List<TaskTabownerRelation> list = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(taskId);
			if(list.size()==0){//编辑时传dbstructureID
				 DbStructure dbStrucTure = dbStructureMapper.selectByPrimaryKey(taskId);
				 task = taskMapper.selectByPrimaryKey(dbStrucTure.getTaskId());
				 list = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(task.getId());
			}
			if(type.equals("SOURCE")){
				String sourceId = task.getSourceId();
				ConnectionBroker cb = new ConnectionBroker();
				conn  = cb.makeConnection(sourceId, "");
				String sql = dataManagerMapper.getDataBaseActivity("GET_DATA_USER", "DB2");
				state = conn.createStatement();
				rs = state.executeQuery(sql);
			}else{
				String sourceId = task.getTargetId();
				ConnectionBroker cb = new ConnectionBroker();
				conn  = cb.makeConnection(sourceId, "");
				String sql = dataManagerMapper.getDataBaseActivity("GET_DATA_USER", "DB2");
				state = conn.createStatement();
				rs = state.executeQuery(sql);				
			}
			
			List<EasyTreeData> childList = new ArrayList<EasyTreeData>();
			for(TaskTabownerRelation rel: list){
				EasyTreeData defaultSpaceData = new EasyTreeData();
				if(type.equals("SOURCE")){
					easyTreeData.setText("源表空间");
					easyTreeData.setWhetherRoot(true);
					String sourceowner = rel.getSourceTabowner();
					if(sourceowner==null){
						continue;
					}
					defaultSpaceData.setText(sourceowner);
					defaultSpaceData.setId(sourceowner);
					childList.add(defaultSpaceData);
				}
				if(type.equals("TARGET")){
					easyTreeData.setText("目标表空间");
					easyTreeData.setWhetherRoot(true);
					String targetownr = rel.getTargetTabowner();
					if(targetownr==null){
						continue;
					}
					defaultSpaceData.setText(targetownr);
					defaultSpaceData.setId(targetownr);
					childList.add(defaultSpaceData);
				}				
			}
			easyTreeData.setChildren(childList);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return easyTreeData;
	}
	
	/**
	 * 添加库结构迁移
	 */
	@Transactional
	public int addDbStructureTask(String sourceTableOwner,
			String targetTableOwner, DbStructure dbStructure,Users user) {

		Task task1 = taskMapper.selectByPrimaryKey(dbStructure.getTaskId());
		// 插入任务
		String taskId = UUIDUtil.getUUID();
		Task task = new Task();
		task.setId(taskId);
		Date date = new Date();
		SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");
		task.setTaskName("DBMIGRATE_"+dateFormat.format(date));
		task.setStatus(2);
		task.setTaskType("DB_STRUCTRUE_MIGRATE");
		task.setLastUpdatedBy(user.getUserId());
		task.setCreationDate(date);
		task.setLastUpdateDate(date);
		ConnectionBroker cb = new ConnectionBroker();
		task.setSourceId(task1.getSourceId());
		task.setTargetId(task1.getTargetId());
		task.setScanTaskId(task1.getScanTaskId());
		task.setTemplateId(task1.getTemplateId());
		task.setTruncatetgtdata(task1.getTruncatetgtdata());
		task.setExecuteWay(task1.getExecuteWay());
		task.setExecuteType(task1.getExecuteType());
		task.setCreatedBy(user.getUserId());
		task.setCreationDate(new Date());
		task.setLastUpdatedBy(user.getUserId());
		task.setLastUpdateDate(new Date());
		task.setThreadCount(1);
		task.setTaskNo(Long.toString(cb.getSequence("HD_TASK", 1L)));
		task.setAttribute1(task1.getId());
		taskMapper.insertSelective(task);

		// 插入关系
		String [] sourceArr = sourceTableOwner.split(",");
		String [] targetArr = targetTableOwner.split(",");		
		for(int i=0;i<sourceArr.length;i++){
			TaskTableSpaceReleation record = new TaskTableSpaceReleation();
			record.setId(UUIDUtil.getUUID());
			record.setTaskId(taskId);
			record.setSourceTabspace(sourceArr[i]);
			record.setTargetTabspace(targetArr[i]);
			record.setCreatedBy(user.getUserId());
			record.setLastUpdatedBy(user.getUserId());
			record.setCreationDate(new Date());
			record.setLastUpdateDate(new Date());
			taskTableSpaceRelMapper.insertSelective(record);
		}
		
		// 插入dbStructrue
		dbStructure.setId(taskId);
		dbStructure.setCreatedBy(user.getUserId());
		dbStructure.setCreationDate(new Date());
		dbStructure.setLastUpdatedBy(user.getUserId());
		dbStructure.setLastUpdateDate(new Date());
		
		return dbStructureMapper.insertSelective(dbStructure);
	}
	
	//获取版本
	public List<Map<String,String>>getVer(String taskId,String type,String database){
		DbStructure dbStructure = dbStructureMapper.selectByPrimaryKey(taskId);
		String Ver ="";
		if(type.equals("srcVer")){
			Ver = dbStructure.getSrcVer();
		}else{
			Ver = dbStructure.getTgtVer();
		}
		Map<String, String> map = null;
		if("ORACLE".equals(database)){
			map = DictUtil.dicMap.get("databaseVersion");
		}else if("DB2".equals(database)){
			map = DictUtil.dicMap.get("db2databaseVersion");
		}
		List<Map<String, String>> list = DictUtil.mapToList(map);
		for(int i=0;i<list.size();i++){
			Map<String,String> map1 = list.get(i);
			for(String key:map1.keySet()){
				String value= map1.get(key);
				if(value.equals(Ver)){
					list.remove(map1);
					list.add(0, map1);
				}
			}
		}
		return list;
	};
	//获取类型
	public List<Map<String,String>> getOptType(String taskId){
		List <Map<String,String>> list = new ArrayList<Map<String,String>>();
		DbStructure dbStructure = dbStructureMapper.selectByPrimaryKey(taskId);
		Map<String,String> map3 = new HashMap<String,String>();
		map3.put("code", "DB_TO_DMP");
		map3.put("value", "库到dmp文件");
		list.add(map3);
		Map<String,String> map4 = new HashMap<String,String>();
		map4.put("code", "DMP_TO_DB");
		map4.put("value", "dmp文件到库");
		list.add(map4);
		Map<String,String> map = new HashMap<String,String>();
		map.put("code", "DB_TO_DB");
		map.put("value", "库到库");
		list.add(map);
		Map<String,String> map1 = new HashMap<String,String>();
		map1.put("code", "DB_TO_FILE");
		map1.put("value", "库到文件");
		list.add(map1);
		Map<String,String> map2 = new HashMap<String,String>();
		map2.put("code", "FILE_TO_DB");
		map2.put("value", "文件到库");	
		list.add(map2);	
		for(int i=0;i<list.size();i++){
			Map<String,String> map5 = list.get(i);
			for(String key:map5.keySet()){
				if(dbStructure.getOptType().equals(map5.get(key))){
					list.remove(map5);
					list.add(0, map5);					
				}
			}
		}
		return list;
	};
	public DbStructure getFileMes(String taskId){
		return  dbStructureMapper.selectByPrimaryKey(taskId);
	}
	//库结构迁移表空间关系
	public List<TaskTableSpaceReleation> getSourceTableSpaceRel(String taskId){
		return taskTableSpaceRelMapper.getTableSpaceByTaskId(taskId);
		
	};	
	//编辑库结构迁移
	public int modDbStructureTask(String sourceTableOwner,String targetTableOwner,DbStructure dbStructure,Users user){
		String id=dbStructure.getId();
		taskTableSpaceRelMapper.deleteByTaskId(id);
		// 插入关系
		String [] sourceArr = sourceTableOwner.split(",");
		String [] targetArr = targetTableOwner.split(",");		
		for(int i=0;i<sourceArr.length;i++){
			TaskTableSpaceReleation record = new TaskTableSpaceReleation();
			record.setId(UUIDUtil.getUUID());
			record.setTaskId(id);
			record.setSourceTabspace(sourceArr[i]);
			record.setTargetTabspace(targetArr[i]);
			record.setCreatedBy(user.getUserId());
			record.setLastUpdatedBy(user.getUserId());
			record.setCreationDate(new Date());
			record.setLastUpdateDate(new Date());
			taskTableSpaceRelMapper.insertSelective(record);
		}
		// 编辑dbStructrue
		dbStructure.setLastUpdatedBy(user.getUserId());
		dbStructure.setLastUpdateDate(new Date());
		
		return dbStructureMapper.updateByPrimaryKeySelective(dbStructure);
	};	
	//获取scanResult attribute1
	public List<Map<String,String>> getScanResAttrByTaskId(String taskId){
		return taskMapper.getScanResAttrByTaskId(taskId);
	};	
	/**
	 * 李果文 添加 查询本地脱敏成功或成功有失败的任务
	 */
	@Override
	public List<Map<String, String>> getTaskName() {
		
		return taskMapper.getTaskName();
	};	
	
	//Hive 用于查询文件是否上传成功
	@Override
	public int getUploadState(String taskId, String tableId){
		
		return tablePagingMapper.getUploadState(taskId,tableId);
	}
	
	//Hive 用于上传文件成功后更新状态，成功Y 不成功为N,默认为空
	@Override
	public int updateUploadStatebyId( String uploadState,String id){
		
		return tablePagingMapper.updateUploadStatebyId(uploadState,id);
	}
	
	//修改所有表任务
	@Override
	public void updateTableTasks(Task task, Task task1) {
		if(task1.getExecuteType() == 2 && task.getExecuteType() == 1
		   && "Y".equalsIgnoreCase(task.getAllTab())){//迁移的全部变为禁用
			
			tableTaskMapper.updateDisableStatus(1,task.getId());
		}else if(task.getExecuteType() == 1
				   && "N".equalsIgnoreCase(task.getAllTab())){//删除所有迁移的任务
			
			tableTaskMapper.deleteMoveTableTask(task.getId());
		}else if(task1.getExecuteType() == 1 && "Y".equalsIgnoreCase(task1.getAllTab())
				  && task.getExecuteType() == 2){//将迁移的禁用全部改为启用
		
			tableTaskMapper.updateDisableStatus(0,task.getId());
		}
	}
	
	//更新表任务是否跳过脏数据,是否取自系统表
	@Override
	public void updateSkipDirtyDataOrIsSysCount(Task task, Task task1) {
		if(!task.getSkipDirtyData().equals(task1.getSkipDirtyData())){//是否跳过脏数据被修改了
			tableTaskMapper.updateSkipDirtyData(task.getSkipDirtyData(),task.getId());
		}
		if(!task.getIsSysCount().equals(task1.getIsSysCount())){//是否取自系统表被修改了
			tableTaskMapper.updateIsSysCount(task.getIsSysCount(),task.getId());
		}
		if(task.getThreadCount() != task1.getThreadCount()){//线程数被修改了
			tableTaskMapper.updateThreadCount(task.getThreadCount(),task.getId());
		}
		if(task.getTruncatetgtdata() != task1.getTruncatetgtdata()){//是否清除目标表被修改了
			//1清除；2不清除
			tableTaskMapper.updateTruncateTgtData(task.getTruncatetgtdata()==1?"Y":"N",task.getId());
		}
		
	}
	/**
	 * 查看状态--完成条数 170614 qsf
	 */
	public TaskStatusPro lookTaskStatus1(String taskId) {
		TaskStatusPro taskStatusPro = new TaskStatusPro();
		Task task = taskMapper.selectByPrimaryKey(taskId);
		long start=task.getStartDate()==null?System.currentTimeMillis():task.getStartDate().getTime();
		long end=System.currentTimeMillis();
		if(task.getEndDate()!=null){
			end=task.getEndDate().getTime();
		}
	//	taskStatusPro.setTmptime("<span>"+"运行时间 :"+"&nbsp</span>");
		taskStatusPro.setRuntime(""+(end-start)/1000+"秒");
//		if(task.getEndDate()!=null){
//			taskStatusPro.setTmptime("<span>"+"运行时间 :"+"&nbsp</span>");
//			taskStatusPro.setRuntime(""+(end-start)/1000+"秒");
//		}else {
//			taskStatusPro.setTmptime("<span>"+"当前时间 :"+"&nbsp</span>");
//			System.out.println(task.getStartDate());
//			String format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(task.getStartDate());
//			taskStatusPro.setRuntime(format);
//		}
		List<Map<String,Long>> taskCountList = tableTaskMapper.getTaskCount1(taskId);
		String totalnum = Long.toString(taskCountList.get(0).get("totalnum"));
		String comnum = Long.toString(taskCountList.get(0).get("comnum"));
		String failnum = Long.toString(taskCountList.get(0).get("failnum"));
		taskStatusPro.setTotalCount(totalnum);
		taskStatusPro.setCompleteCount(comnum);
		taskStatusPro.setFilareCount(failnum);
		if(totalnum=="0")totalnum="1";
		System.out.println(task.getTaskName());
		taskStatusPro.setTaskName(task.getTaskName());
		taskStatusPro.setStatus(task.getStatus().toString());
		double taskProing=((double) Integer.parseInt(comnum)/Integer.parseInt(totalnum))*100;
		taskStatusPro.setTaskProing(String.valueOf(Math.round(taskProing)));
		taskStatusPro.setExeceptionError(task.getRetmessage());
		String countnum="0";
		if(taskCountList.get(0).containsKey("countnum")){
			countnum=String.valueOf( taskCountList.get(0).get("countnum"));				
		}
		taskStatusPro.setCountNum(countnum);
		return taskStatusPro;
	};
	
	
	/**
	 * 文件导入脱敏信息
	 */
	@Override
	@Transactional
	public String uploadFile(MultipartFile uploadfile, String taskId) {
		//获取主任务
		Task task = taskMapper.selectByPrimaryKey(taskId);
		//判断类型
		if(ContantsUtils.MASKING_TYPE_FILE_TO_DB.equalsIgnoreCase(task.getTaskType())
				||ContantsUtils.MASKING_TYPE_FILE_TO_FILE.equalsIgnoreCase(task.getTaskType())){
			return "不支持该脱敏类型!";
		}
		//判断主任务状态(只有预处理完成状态才会插入表)
		if(2 != task.getStatus()){
			return "请先进行预处理!";
		}
		//清空抽取数据量
		taskMapper.updateAttribute9ByTaskId(taskId);
		//将当前任务的状态全部转为禁用并取消分区表被选中的信息
		tableTaskMapper.setStatusAndAttribute5(taskId, "1");
		//将对应的分区表的全部取消勾选
		tablePartitionTaskMapper.updateStatusByTaskId(taskId);
		SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
		List<String> tables = new ArrayList<String>();
		InputStream is = null;
		Reader reader = null;
		BufferedReader bufReader = null;
		try {
			is = uploadfile.getInputStream();
			reader = new UnicodeReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
			bufReader = new BufferedReader(reader);
			String line ="";
			String separator = "\\|";
			int lineNum = 0;//记录行数
			while((line = bufReader.readLine())!=null){
				lineNum++;
				if(null != line && !"".equalsIgnoreCase(line)){
					String[] datas = line.split(separator,-1);
					String type = datas[0];//1 覆盖; 2 追加
					if("".equals(type.trim())||null==type){
						type=task.getTruncatetgtdata()+"";
					}
					if("1".equalsIgnoreCase(type)){
						type="Y";//覆盖
					}else{
						type="N";//追加
					}
					String owner = datas[1];//用户
					if("".equals(owner)){
						return "第"+lineNum+"行,用户为空!";
					}
					if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
						owner = owner.replace("\"", "");
					}
					if(!"N".equalsIgnoreCase(task.getAllTab())){
						int count = tableTaskMapper.checkOwner(taskId,owner);
						if(count<=0){
							return "第"+lineNum+"行,任务下无该用户 :"+owner;
						}
					}
					String table = datas[2];
					if("".equals(table)){
						return "第"+lineNum+"行,表名为空!";
					}
					if(table.startsWith("\"") && table.endsWith("\"")){
						table = table.replace("\"", "");
					}
					TablePartitionTask partTable = null;
					//查询用户下的所有表
					TableTask tableTask = tableTaskMapper.getTableByTaskIdAndOwner(taskId,owner,table);
					if(null == tableTask && "GREENPLUM".equalsIgnoreCase(sourceDef.getDataBase())){
						partTable = tablePartitionTaskMapper.getPartitionByTaskIdAndOwner(taskId,owner,table);
					}
					if(!"N".equalsIgnoreCase(task.getAllTab())){//不抓全部表则不校验
						if(null == tableTask && null == partTable){//分区任务和表任务都不包含该表
							return "任务下无该表:"+table;
						}
					}
					if(tables.contains(owner+"."+table)){//已经存在该表
						return owner+"."+table+"表重复!";
					}
					tables.add(owner+"."+table);
					//校验条件
					String exeCondition = datas[3];
					if(exeCondition.startsWith("\"") && exeCondition.endsWith("\"")){
						exeCondition = exeCondition.replace("\"", "");
					}
					if("".equalsIgnoreCase(exeCondition.trim())
						||",".equalsIgnoreCase(exeCondition.trim())){
						exeCondition=null;
					}
					if(null !=exeCondition && exeCondition.toLowerCase().startsWith("where")){
						return table+"对应的子句不应该包含where!";
					}
					if(null!=partTable){//分区子表(针对greenplum)
						partTable.setType(type);
						partTable.setStatus("Y");
						partTable.setChildStatement(exeCondition);
						tablePartitionTaskMapper.updateByPrimaryKeySelective(partTable);
						//修改表任务为启用,且修改为分区表被选中
						tableTaskMapper.updateTableTaskPartInfoAndDisableStatus(taskId, partTable.getTableName(),"Y");
					} else {
						if ("HIVE".equalsIgnoreCase(sourceDef.getDataBase())) {// 针对hive的处理
							// 根据表名查询是否分区表
							List<TablePartitionTask> tablePartitionTasks = tablePartitionTaskMapper.getTablePartitionTaskList(taskId,owner,table);
							if (null == tablePartitionTasks || tablePartitionTasks.size() == 0) {// 非分区表
								// 更新表任务
								tableTaskMapper.updateTableTaskMessage(taskId,owner, table, type, exeCondition);
							} else {// HIVE分区表
								// 得到连接
								HiveBroker hb = new HiveBroker();
								Connection conn = null;
								Statement st = null;
								ResultSet rs = null;

								conn = hb.getConnectionBySourceTargetId(sourceDef.getSourceTargetId());
								st = conn.createStatement();
								if (null == exeCondition) {// 条件为空
									//return table + "是分区表,不应没有对应的分区字段查询!";
								}
								for (TablePartitionTask tablePartitionTask : tablePartitionTasks) {
									// 将分区字段名称转为sql
									String partSql = this.getPartitionSql(tablePartitionTask.getPartitionName());
									// 拼接sql查询数据
									String sql = "select * from " + owner + "."+ table + " where (" + exeCondition + ") and " + partSql + " limit 1";
									if (null == exeCondition) {// 条件为空
										sql = "select * from " + owner + "."+ table + " where " + partSql + " limit 1";
									}
									logger.info("sql="+sql);
									try {
										rs = st.executeQuery(sql);
										// 数据不为空,插入
										if (null != rs && rs.next()) {// 对应的分区表,插入条件
											tablePartitionTask.setType(type);
											tablePartitionTask.setStatus("Y");
											tablePartitionTask.setChildStatement(exeCondition);
											tablePartitionTaskMapper.updateByPrimaryKeySelective(tablePartitionTask);
											tableTaskMapper.updateTableTaskPartInfoAndDisableStatus(taskId,tablePartitionTask.getTableName(),"Y");
										}
									} catch (Exception e) {
										tablePartitionTask.setType(type);
										tablePartitionTask.setStatus("N");
										String message = e.getMessage();
										if(message.length()>100){
											message = message.substring(0,100);
										}
										tablePartitionTask.setDescription("源分区查询错误,请检查! "+message);
										tablePartitionTaskMapper.updateByPrimaryKeySelective(tablePartitionTask);
										logger.error( owner + "."+ table +" 源分区表有问题，造成查询错误:sql="+sql,e.fillInStackTrace());
										//e.printStackTrace();
									}
								}

								if (null != rs) {
									rs.close();
									rs = null;
								}
								if (null != st) {
									st.close();
									st = null;
								}
								if (null != conn) {
									conn.close();
									conn = null;
								}
							}
						} else {
							//更新表任务(会将表任务改为启用)
							tableTaskMapper.updateTableTaskMessage(taskId,
									owner, table, type, exeCondition);
						}
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			return "解析文件失败!";
		}finally{
			try {
				if(null != is){
					is.close();
					is = null;
				}
				if(null != reader){
					reader.close();
					reader = null;
				}
				if(null != bufReader){
					bufReader.close();
					bufReader = null;
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return "解析文件成功!";
	}
	
	/**将分区字段名称转换为分区sql
	 * @param partitionName
	 */
	private String getPartitionSql(String partitionName) {
		String partSql="";
		String[] partitionNames = partitionName.split("/");
		for (String parts : partitionNames) {
			parts=parts.replace("=", "='");
			partSql +=parts+"' and ";
		}
		partSql = partSql.substring(0, partSql.lastIndexOf(" and"));
		return partSql;
	}
	@Override
	public void deleteTimedTask(String id) {
		taskMapper.deleteTimedTaskByTaskId(id);
	}
	
	@Override
	public String addCountData(String taskId,String countData) {
		try {
			Task task = taskMapper.selectByPrimaryKey(taskId);
			task.setAttribute9(countData);
			taskMapper.updateByPrimaryKeySelective(task);
			//查询数据库类型
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			if("ORACLE".equalsIgnoreCase(sourceDef.getDataBase())){
				String condition = "ROWNUM <="+countData;
				//更新到表任务中
				tableTaskMapper.updateExeConditionByTaskId(condition,taskId);
				return "导入脱敏信息成功!";
			}else if("DB2".equalsIgnoreCase(sourceDef.getDataBase())){
				String condition = "1=1 FETCH FIRST "+countData+" ROW ONLY";
				//更新到表任务中
				tableTaskMapper.updateExeConditionByTaskId(condition,taskId);
				return "导入脱敏信息成功!";
			}
		} catch (Exception e) {
			e.printStackTrace();
			return "导入脱敏信息失败!";
		}
		return "导入脱敏信息失败!";
	}
	
	@Override
	public List<String> getFileData(String taskId) {
		StringBuffer sb= new StringBuffer();
		List<TableTask> tables = tableTaskMapper.getDisableTableTaskByTaskId(taskId);
		List<String> list = new ArrayList<String>();
		//获取源库信息
		Task task = taskMapper.selectByPrimaryKey(taskId);
		//获取源库信息
		SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
		for (TableTask tableTask : tables) {
			sb.append((tableTask.getSubcategory()=="Y")?"1":"2");//1覆盖2追加
			sb.append("|");
			sb.append((null==tableTask.getTableOwner())?"":tableTask.getTableOwner());
			sb.append("|");
			sb.append((null==tableTask.getTableName())?"":tableTask.getTableName());
			sb.append("|");
			sb.append((null==tableTask.getExecuteCondition())?"":tableTask.getExecuteCondition());
			list.add(sb.toString());
			sb.setLength(0);
		}
		if("GREENPLUM".equalsIgnoreCase(sourceDef.getDatabaseName())){
			List<TablePartitionTask> tableParts = tablePartitionTaskMapper.getPartInfoByTaskId(taskId);
			for (TablePartitionTask tablePartitionTask : tableParts) {
				sb.append((tablePartitionTask.getType()=="Y")?"1":"2");//1覆盖2追加
				sb.append("|");
				sb.append((null==tablePartitionTask.getTableOwner())?"":tablePartitionTask.getTableOwner());
				sb.append("|");
				sb.append((null==tablePartitionTask.getPartitionName())?"":tablePartitionTask.getPartitionName());
				sb.append("|");
				sb.append((null==tablePartitionTask.getChildStatement())?"":tablePartitionTask.getChildStatement());
				list.add(sb.toString());
				sb.setLength(0);
			}
		}
		return list;
	}
	/**
	 * 返回json格式的任务
	 * @return
	 */
	public String returnTaskJson(){
		return null;
	}
	@Override
	@Transactional
	public String addTaskFile(String id, String sourceTableOwner,
			String targetTableOwner, Task task, String userId,
			MultipartFile file) {
		InputStream is = null;
		Reader isr = null;
		BufferedReader reader = null;
		try{

			String taskType = task.getTaskType();

			if(!file.isEmpty()){
				if("FILE_TO_FILE".equals(taskType)){
					is=file.getInputStream();
					isr = new InputStreamReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
					reader = new BufferedReader(isr);
					String line = null;
					String separator = ",";
					Helper helper = new Helper();
					//List<String> rOwners = helper.checkOwners(task.getSourceId());//获取当前源下的所有用户
					List<String> tables = new ArrayList<String>();//校验使用
					List<ImpTaskTables> impTaskTables = new ArrayList<ImpTaskTables>();
					while((line = reader.readLine())!=null){
						if(null != line && !"".equalsIgnoreCase(line)){
							logger.info("导入信息："+line);
							String[] datas = line.split(separator,-1);
							String owner = datas[1];
							if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
								owner = owner.replace("\"", "");
							}
							if("".equals(owner)){
								return "用户不能为空!";
							}

							String table = datas[2];
							if(table.startsWith("\"") && table.endsWith("\"")){
								table = table.replace("\"", "");
							}
							if("".equals(table)){
								return "表名不能为空!";
							}
							//判断用户下是否存在该表
							//List<String> tabs = helper.getTabsByOwner(task.getSourceId(),owner);

							if(tables.contains(owner+"."+table)){
								return owner+"."+table+"表重复!";
							}
							tables.add(owner+"."+table);
							//要扫描的表用户
							ImpTaskTables impTaskTable = new ImpTaskTables();
							impTaskTable.setId(UUIDUtil.getUUID());
							impTaskTable.setTaskId(task.getId());
							impTaskTable.setTabowner(owner);
							impTaskTable.setTablename(table);
							impTaskTables.add(impTaskTable);
						}
					}
					//插入表
					impTaskTablesMapper.insertImpTaskTables(impTaskTables);
				}else{
					is=file.getInputStream();
					isr = new InputStreamReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
					reader = new BufferedReader(isr);
					String line = null;
					String separator = "\\|";
					Helper helper = new Helper();
					List<String> rOwners = helper.checkOwners(task.getSourceId());//获取当前源下的所有用户
					List<String> tables = new ArrayList<String>();//校验使用
					List<ImpTaskTables> impTaskTables = new ArrayList<ImpTaskTables>();
					while((line = reader.readLine())!=null){
						if(null != line && !"".equalsIgnoreCase(line)){
							String[] datas = line.split(separator,-1);
							String owner = datas[1];
							if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
								owner = owner.replace("\"", "");
							}
							if("".equals(owner)){
								return "用户不能为空!";
							}
							if(!rOwners.contains(owner)){
								return "源下无该用户 :"+owner;
							}
							String table = datas[2];
							if(table.startsWith("\"") && table.endsWith("\"")){
								table = table.replace("\"", "");
							}
							if("".equals(table)){
								return "表名不能为空!";
							}
							//判断用户下是否存在该表
							List<String> tabs = helper.getTabsByOwner(task.getSourceId(),owner);
							if(!tabs.contains(table)){
								return "用户下无该表:"+table;
							}
							if(tables.contains(owner+"."+table)){
								return owner+"."+table+"表重复!";
							}
							tables.add(owner+"."+table);
							//要扫描的表用户
							ImpTaskTables impTaskTable = new ImpTaskTables();
							impTaskTable.setId(UUIDUtil.getUUID());
							impTaskTable.setTaskId(task.getId());
							impTaskTable.setTabowner(owner);
							impTaskTable.setTablename(table);
							impTaskTables.add(impTaskTable);
						}
					}
					//插入表
					impTaskTablesMapper.insertImpTaskTables(impTaskTables);
				}


			}
			
			Date date= new Date();
			String[] sourceTableOwnerArr  = sourceTableOwner.split(",");
			String[] targetTableOwnerArr  = targetTableOwner.split(",");
			for(int i=0;i<sourceTableOwnerArr.length;i++){
				String releationId = UUIDUtil.getUUID();
				TaskTabownerRelation taskTabownerRelation = new TaskTabownerRelation();
				taskTabownerRelation.setId(releationId);
				taskTabownerRelation.setTaskId(id);
				if(sourceTableOwnerArr[i].equals("")){
					continue;
				}
				taskTabownerRelation.setSourceTabowner(sourceTableOwnerArr[i]);
				if(!targetTableOwner.isEmpty()){
					taskTabownerRelation.setTargetTabowner(targetTableOwnerArr[i]);
				}
				taskTabownerRelation.setCreatedBy(userId);
				taskTabownerRelation.setCreationDate(date);
				taskTabownerRelationMapper.insertSelective(taskTabownerRelation);
			}
			//如果为本地脱敏，则自动判定为只脱敏，不抓取全表
			if(ContantsUtils.MASKING_TYPE_LOCALDB.equals(task.getTaskType())){
				task.setExecuteType(1);
			//	task.setRunMode("N");
			}
			task.setStatus(0);
			task.setId(id);
			task.setCreatedBy(userId);
			task.setLastUpdatedBy(userId);
			task.setCreationDate(date);
			task.setLastUpdateDate(date);
			ConnectionBroker cb = new ConnectionBroker();
			task.setTaskNo(Long.toString(cb.getSequence("HD_TASK", 1L)));
			taskMapper.insertSelective(task);
		}catch(Exception e){
			e.printStackTrace();
			return e.getMessage();
		}finally{
			try {
				if(null != reader){
					reader.close();
					reader = null;
				}
				if(null != is){
					is.close();
					is = null;
				}
				if(null != isr){
					isr.close();
					isr = null;
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		
		}
		return "success";
	}
	
	@SuppressWarnings("unused")
	@Override
	@Transactional
	public String updateFile(Task record, String releation, String userId,
			MultipartFile file) {
		InputStream is = null;
		Reader isr = null;
		BufferedReader reader = null;
		String taskType = record.getTaskType();
		try{
			if(!file.isEmpty()){
				if("FILE_TO_FILE".equals(taskType)){
					//删除以前的记录
					impTaskTablesMapper.deleteByTaskId(record.getId());
					//插入新的记录
					is=file.getInputStream();
					isr = new InputStreamReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
					reader = new BufferedReader(isr);
					String line = null;
					String separator = ",";
					Helper helper = new Helper();
					//List<String> rOwners = helper.checkOwners(record.getSourceId());//获取当前源下的所有用户
					List<String> tables = new ArrayList<String>();//校验使用
					List<ImpTaskTables> impTaskTables = new ArrayList<ImpTaskTables>();
					while((line = reader.readLine())!=null){
						if(null != line && !"".equalsIgnoreCase(line)){
							String[] datas = line.split(separator,-1);
							String owner = datas[1];
							if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
								owner = owner.replace("\"", "");
							}
							if("".equals(owner)){
								return "用户不能为空!";
							}
						//	if(!rOwners.contains(owner)){
						//		return "源下无该用户 :"+owner;
						//	}
							String table = datas[2];
							if(table.startsWith("\"") && table.endsWith("\"")){
								table = table.replace("\"", "");
							}
							if("".equals(table)){
								return "表名不能为空!";
							}
							//判断用户下是否存在该表
						//	List<String> tabs = helper.getTabsByOwner(record.getSourceId(),owner);
						//	if(!tabs.contains(table)){
						//		return "用户下无该表:"+table;
						//	}
							if(tables.contains(owner+"."+table)){
								return owner+"."+table+"表重复!";
							}
							tables.add(owner+"."+table);
							//要扫描的表用户
							ImpTaskTables impTaskTable = new ImpTaskTables();
							impTaskTable.setId(UUIDUtil.getUUID());
							impTaskTable.setTaskId(record.getId());
							impTaskTable.setTabowner(owner);
							impTaskTable.setTablename(table);
							impTaskTables.add(impTaskTable);
						}
					}
					//插入表
					impTaskTablesMapper.insertImpTaskTables(impTaskTables);
				}else{
					//删除以前的记录
					impTaskTablesMapper.deleteByTaskId(record.getId());
					//插入新的记录
					is=file.getInputStream();
					isr = new InputStreamReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
					reader = new BufferedReader(isr);
					String line = null;
					String separator = "\\|";
					Helper helper = new Helper();
					List<String> rOwners = helper.checkOwners(record.getSourceId());//获取当前源下的所有用户
					List<String> tables = new ArrayList<String>();//校验使用
					List<ImpTaskTables> impTaskTables = new ArrayList<ImpTaskTables>();
					while((line = reader.readLine())!=null){
						if(null != line && !"".equalsIgnoreCase(line)){
							String[] datas = line.split(separator,-1);
							String owner = datas[1];
							if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
								owner = owner.replace("\"", "");
							}
							if("".equals(owner)){
								return "用户不能为空!";
							}
							if(!rOwners.contains(owner)){
								return "源下无该用户 :"+owner;
							}
							String table = datas[2];
							if(table.startsWith("\"") && table.endsWith("\"")){
								table = table.replace("\"", "");
							}
							if("".equals(table)){
								return "表名不能为空!";
							}
							//判断用户下是否存在该表
							List<String> tabs = helper.getTabsByOwner(record.getSourceId(),owner);
							if(!tabs.contains(table)){
								return "用户下无该表:"+table;
							}
							if(tables.contains(owner+"."+table)){
								return owner+"."+table+"表重复!";
							}
							tables.add(owner+"."+table);
							//要扫描的表用户
							ImpTaskTables impTaskTable = new ImpTaskTables();
							impTaskTable.setId(UUIDUtil.getUUID());
							impTaskTable.setTaskId(record.getId());
							impTaskTable.setTabowner(owner);
							impTaskTable.setTablename(table);
							impTaskTables.add(impTaskTable);
						}
					}
					//插入表
					impTaskTablesMapper.insertImpTaskTables(impTaskTables);
				}



			}
			
			String taskIdArr []= {record.getId()};
			int flag = taskTabownerRelationMapper.deleteByTaskId(taskIdArr);
			Date date = new Date();
			record.setLastUpdateDate(date);
			record.setLastUpdatedBy(userId);
			String sourceTableOwnerArr [] =releation.split(",");
			for(int i=0;i<sourceTableOwnerArr.length;i++){
				String releationId = UUIDUtil.getUUID();
				TaskTabownerRelation taskTabownerRelation = new TaskTabownerRelation();
				taskTabownerRelation.setId(releationId);
				taskTabownerRelation.setTaskId(record.getId());
				if(sourceTableOwnerArr[i].contains("+") && sourceTableOwnerArr[i].contains("+")){
					taskTabownerRelation.setSourceTabowner(sourceTableOwnerArr[i].split("\\+")[0]);
					taskTabownerRelation.setTargetTabowner(sourceTableOwnerArr[i].split("\\+")[1]);
				}else{
					taskTabownerRelation.setSourceTabowner(sourceTableOwnerArr[i]);
					taskTabownerRelation.setTargetTabowner(sourceTableOwnerArr[i]);
				}
				taskTabownerRelation.setCreatedBy(userId);
				taskTabownerRelation.setCreationDate(date);
				taskTabownerRelationMapper.insertSelective(taskTabownerRelation);
			}
			taskMapper.updateByPrimaryKeySelective(record);
		}catch(Exception e){
			e.printStackTrace();
			return e.getMessage();
		}
		return "success";
	}
	
	
	public Task selectByIDAndCreatedBy(String id,String created_by){
		return taskMapper.selectByIDAndCreatedBy(id, created_by);
	}
	
	
	/*
	 * maskingTaskId	String	非必填	任务id，可查看一个或者多个任务，用逗号分隔
	 * databasetype	String	非必填	Oracle，db2，INFORMIX等数据库类型，可写多个，用逗号分隔
	tasktype	String	非必填	任务类型DB_TO_DB：库到库脱敏
	taskstatus	String	非必填	任务状态0：初始化，1：预处理中，2：预处理完成，3：执行中，4：成功，5：失败，6：暂停，7：停止，9：完成有失败，10：预处理失败
	startTime	String	非必填	开始时间
	endTime	String	非必填	结束时间*/

	
	public List<Task> selectTasksByConditions(String created_by,String maskingTaskId,String taskName,String databasetype,
			String tasktype,String taskstatus,String startTime,String endTime){
		
		
		if(!startTime.equals(""))
			startTime += " 00:00:00";
		if(!endTime.equals(""))
			endTime += " 23:59:59";
		
		return taskMapper.selectByConditions(created_by,maskingTaskId,databasetype,tasktype,taskstatus,startTime,endTime,taskName);
	}
	@Override
	public List<String> getFileDataTxt(String taskId) {
		StringBuffer sb= new StringBuffer();
		//List<TableTask> tables = tableTaskMapper.getDisableTableTaskByTaskId(taskId);
		List<TableTask> tables = tableTaskMapper.getAllTableTaskByTaskId(taskId);
		List<String> list = new LinkedList<String>();
		//获取源库信息
		Task task = taskMapper.selectByPrimaryKey(taskId);
		list.add(task.getId()+","+task.getTaskName());
		//获取源库信息
		SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
		for (TableTask tableTask : tables) {
			sb.append((tableTask.getSubcategory()=="Y")?"1":"2");//1覆盖2追加
			sb.append("|");
			sb.append((null==tableTask.getTableOwner())?"":tableTask.getTableOwner());
			sb.append("|");
			sb.append((null==tableTask.getTableName())?"":tableTask.getTableName());
			sb.append("|");//add
			sb.append(tableTask.getDisableStatus()==0?0:1);
			sb.append("|");
			sb.append((null==tableTask.getExecuteCondition())?"":tableTask.getExecuteCondition());
			list.add(sb.toString());
			sb.setLength(0);
		}
		if("GREENPLUM".equalsIgnoreCase(sourceDef.getDatabaseName())){
			List<TablePartitionTask> tableParts = tablePartitionTaskMapper.getPartInfoByTaskId(taskId);
			for (TablePartitionTask tablePartitionTask : tableParts) {
				sb.append((tablePartitionTask.getType()=="Y")?"1":"2");//1覆盖2追加
				sb.append("|");
				sb.append((null==tablePartitionTask.getTableOwner())?"":tablePartitionTask.getTableOwner());
				sb.append("|");
				sb.append((null==tablePartitionTask.getPartitionName())?"":tablePartitionTask.getPartitionName());
				sb.append("|");
				sb.append((null==tablePartitionTask.getChildStatement())?"":tablePartitionTask.getChildStatement());
				list.add(sb.toString());
				sb.setLength(0);
			}
		}
		return list;
	}
	@Override
	public String uploadFileTxt(MultipartFile uploadfile, String taskId) {
		//获取主任务
		Task task = taskMapper.selectByPrimaryKey(taskId);
		//判断类型
		if(ContantsUtils.MASKING_TYPE_FILE_TO_DB.equalsIgnoreCase(task.getTaskType())
				||ContantsUtils.MASKING_TYPE_FILE_TO_FILE.equalsIgnoreCase(task.getTaskType())){
			return "不支持该脱敏类型!";
		}
		//判断主任务状态(只有预处理完成状态才会插入表)
		if(2 != task.getStatus()){
			return "请先进行预处理!";
		}
		//清空抽取数据量
		taskMapper.updateAttribute9ByTaskId(taskId);
		//将当前任务的状态全部转为禁用并取消分区表被选中的信息
		//tableTaskMapper.setStatusAndAttribute5(taskId, "1");//禁用状态关闭取消
		//将对应的分区表的全部取消勾选
		tablePartitionTaskMapper.updateStatusByTaskId(taskId);
		SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
		List<String> tables = new ArrayList<String>();
		InputStream is = null;
		Reader reader = null;
		BufferedReader bufReader = null;
		//存放返回信息
		StringBuilder info=new StringBuilder();
		//存放owner
		HashSet<String> ownerSet=new HashSet<String>();
		//获取任务下的所有的表
		HashMap<String,Boolean> tableMap=getTableTaskByTaskId(taskId);
		try {
			is = uploadfile.getInputStream();
			reader = new UnicodeReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
			bufReader = new BufferedReader(reader);
			String line ="";
			String separator = "\\|";
			int lineNum = 0;//记录行数
			while((line = bufReader.readLine())!=null){
				lineNum++;
				if(lineNum==1){
					String[] split = line.split("\\,");
					if(!split[0].trim().equals(taskId.trim())){
						//return "脱敏任务是否一致:\n"+taskId+"\n<=>"+split[0];
						return info.append("脱敏任务是否一致:\n"+taskId+"\n<=>"+split[0]+"\n").toString();
					}
				}else {

				if(null != line && !"".equalsIgnoreCase(line)){
					String[] datas = line.split(separator,-1);
					String type = datas[0];//1 覆盖; 2 追加
					if("".equals(type.trim())||null==type){
						type=task.getTruncatetgtdata()+"";
					}
					if("1".equalsIgnoreCase(type)){
						type="Y";//覆盖
					}else{
						type="N";//追加
					}
					String owner = datas[1];//用户
					if("".equals(owner)){
						//return "第"+lineNum+"行,用户为空!";
						return info.append( "第"+lineNum+"行,用户为空! \n").toString();
					}
					if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
						owner = owner.replace("\"", "");
					}
					if(!"N".equalsIgnoreCase(task.getAllTab())){
						if(!ownerSet.contains(owner)) {
							int count = tableTaskMapper.checkOwner(taskId,owner);
							if(count<=0){
							//	return "第"+lineNum+"行,任务下无该用户 :"+owner;
								return	info.append(  "第"+lineNum+"行,任务下无该用户 :"+owner+"\n").toString();
							}else {
								ownerSet.add(owner);
							}
						}
						
					}
					String table = datas[2];
					if("".equals(table)){
						//return "第"+lineNum+"行,表名为空!";
						return info.append("第"+lineNum+"行,表名为空! \n").toString();
					}
					if(table.startsWith("\"") && table.endsWith("\"")){
						table = table.replace("\"", "");
					}
					TablePartitionTask partTable = null;
					//查询用户下的所有表
					//TableTask tableTask = tableTaskMapper.getTableByTaskIdAndOwner(taskId,owner,table);
					boolean  inexistTable=tableMap.get(owner+table);
					if(inexistTable && "GREENPLUM".equalsIgnoreCase(sourceDef.getDataBase())){
						partTable = tablePartitionTaskMapper.getPartitionByTaskIdAndOwner(taskId,owner,table);
					}
					if(!"N".equalsIgnoreCase(task.getAllTab())){//不抓全部表则不校验
						if(inexistTable && null == partTable){//分区任务和表任务都不包含该表
							//return "任务下无该表:"+table;
							return info.append("任务下无该表:"+table+"\n").toString();
						}
					}
					if(tables.contains(owner+"."+table)){//已经存在该表
						//return owner+"."+table+"表重复!";
						return info.append( owner+"."+table+"表重复! \n").toString();
					}
					tables.add(owner+"."+table);
					String disableStatus=datas[3];
					if(!(disableStatus.trim().equals("0")||disableStatus.trim().equals("1")))
						//return table+"禁用状态错误";
						return info.append(table+"禁用状态错误").toString();
					//校验条件
					String exeCondition = datas[4];
					if(exeCondition.startsWith("\"") && exeCondition.endsWith("\"")){
						exeCondition = exeCondition.replace("\"", "");
					}
					if("".equalsIgnoreCase(exeCondition.trim())
						||",".equalsIgnoreCase(exeCondition.trim())){
						exeCondition=null;
					}
					if(null !=exeCondition && exeCondition.toLowerCase().startsWith("where")){
						//return table+"对应的子句不应该包含where!";
						
						return info.append(table+"对应的子句不应该包含where!\n").toString();
					}
					//
					if(null!=partTable){//分区子表(针对greenplum)
						partTable.setType(type);
						partTable.setStatus("Y");
						partTable.setChildStatement(exeCondition);
						tablePartitionTaskMapper.updateByPrimaryKeySelective(partTable);
						//修改表任务为启用,且修改为分区表被选中
						tableTaskMapper.updateTableTaskPartInfoAndDisableStatus(taskId, partTable.getTableName(),"Y");
					} else {
						if ("HIVE".equalsIgnoreCase(sourceDef.getDataBase())) {// 针对hive的处理
							// 根据表名查询是否分区表
							List<TablePartitionTask> tablePartitionTasks = tablePartitionTaskMapper.getTablePartitionTaskList(taskId,owner,table);
							if (null == tablePartitionTasks || tablePartitionTasks.size() == 0) {// 非分区表
								// 更新表任务
								tableTaskMapper.updateTableTaskMessage(taskId,owner, table, type, exeCondition);
							} else {// HIVE分区表
								// 得到连接
								HiveBroker hb = new HiveBroker();
								Connection conn = null;
								Statement st = null;
								ResultSet rs = null;

								conn = hb.getConnectionBySourceTargetId(sourceDef.getSourceTargetId());
								st = conn.createStatement();
								if (null == exeCondition) {// 条件为空
									//return table + "是分区表,不应没有对应的分区字段查询!";
								}
								for (TablePartitionTask tablePartitionTask : tablePartitionTasks) {
									// 将分区字段名称转为sql
									String partSql = this.getPartitionSql(tablePartitionTask.getPartitionName());
									// 拼接sql查询数据
									String sql = "select * from " + owner + "."+ table + " where (" + exeCondition + ") and " + partSql + " limit 1";
									if (null == exeCondition) {// 条件为空
										sql = "select * from " + owner + "."+ table + " where " + partSql + " limit 1";
									}
									logger.info("sql="+sql);
									try {
										rs = st.executeQuery(sql);
										// 数据不为空,插入
										if (null != rs && rs.next()) {// 对应的分区表,插入条件
											tablePartitionTask.setType(type);
											tablePartitionTask.setStatus("Y");
											tablePartitionTask.setChildStatement(exeCondition);
											tablePartitionTaskMapper.updateByPrimaryKeySelective(tablePartitionTask);
											tableTaskMapper.updateTableTaskPartInfoAndDisableStatus(taskId,tablePartitionTask.getTableName(),"Y");
										}
									} catch (Exception e) {
										tablePartitionTask.setType(type);
										tablePartitionTask.setStatus("N");
										String message = e.getMessage();
										if(message.length()>100){
											message = message.substring(0,100);
										}
										tablePartitionTask.setDescription("源分区查询错误,请检查! "+message);
										tablePartitionTaskMapper.updateByPrimaryKeySelective(tablePartitionTask);
										logger.error( owner + "."+ table +" 源分区表有问题，造成查询错误:sql="+sql,e.fillInStackTrace());
										//e.printStackTrace();
									}
								}

								if (null != rs) {
									rs.close();
									rs = null;
								}
								if (null != st) {
									st.close();
									st = null;
								}
								if (null != conn) {
									conn.close();
									conn = null;
								}
							}
						} else {
							//更新表任务(会将表任务改为启用) 
							//tableTaskMapper.updateTableTaskMessage(taskId,owner, table, type, exeCondition);
							tableTaskMapper.updateTableTaskMessageaddStatus(taskId,owner, table, type, exeCondition,disableStatus);
						}
					}
				}
			}
		}
		} catch (Exception e) {
			e.printStackTrace();
			return "解析文件失败!";
		}finally{
			try {
				if(null != is){
					is.close();
					is = null;
				}
				if(null != reader){
					reader.close();
					reader = null;
				}
				if(null != bufReader){
					bufReader.close();
					bufReader = null;
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return "解析文件成功!";
	}
	@Override
	public String writetoexcel(List<String> maskingInfo, HttpServletRequest request, HttpServletResponse response) {
		String msg=null;
		File newFile = createNewFile();
		String newfile = newFile.getPath();
		//851ffc8f09e44bf0bb9b4cb46dd184c5,uxdb2uxdb
		//2|001|tt|0|
//		String taskId="";
//		String taskName="";
//		String subcategory;//1覆盖2追加
//		String tableOwner;
//		String tableName;
//		String disableStatus;//1启动2禁用
//		String executeCondition;
		String[] split=null;
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		// 1----写入excel模板 -------newFile
		String extName = ExcelUtil.getExtensionName(newfile).toUpperCase();
		if ("XLSX".equals(extName)) {
			InputStream is = null;
			XSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				msg="读取模板文件导出失败!"+e1.toString();
				//e1.printStackTrace();
				return msg;
			}
			try {
				workbook = new XSSFWorkbook(is);
			} catch (IOException e1) {
				msg="创建XSSFWorkbook失败!"+e1.toString();
				//e1.printStackTrace();
				return msg;
			}
			XSSFSheet sheet =workbook.getSheetAt(0);
			XSSFCellStyle borderStyle = (XSSFCellStyle) workbook.createCellStyle();
			borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
			borderStyle.setBorderTop(CellStyle.BORDER_THIN);
			borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
			borderStyle.setBorderRight(CellStyle.BORDER_THIN);
			borderStyle.setFillPattern(XSSFCellStyle.SOLID_FOREGROUND);
		//	borderStyle.setFillForegroundColor(IndexedColors.BRIGHT_GREEN.getIndex());
			borderStyle.setFillForegroundColor(IndexedColors.CORNFLOWER_BLUE.getIndex());
			try {
				for (int i = 0; i < maskingInfo.size(); i++) {
					if(i==0){
						split=maskingInfo.get(i).split("\\,");
						if(sheet!=null){
							sheet.getRow(0).getCell(1).setCellValue(split[0]);
							sheet.getRow(0).getCell(4).setCellValue(split[1]);							
						}
						split=null;
					}else {
						split = maskingInfo.get(i).split("\\|");
						if (sheet != null) {
							if(sheet.getRow(i+1)==null){
										XSSFRow row = sheet.createRow(i + 1);
										XSSFCell cell0 = row.createCell(0);
										XSSFCell cell1 = row.createCell(1);
										XSSFCell cell2 = row.createCell(2);
										XSSFCell cell3 = row.createCell(3);
										XSSFCell cell4 = row.createCell(4);
										cell0.setCellStyle(borderStyle);
										cell1.setCellStyle(borderStyle);
										cell2.setCellStyle(borderStyle);
										cell3.setCellStyle(borderStyle);
										cell4.setCellStyle(borderStyle);
										cell0.setCellValue(split[0]);																								
										cell1.setCellValue(split[1]);																								
										cell2.setCellValue(split[2]);																								
										cell3.setCellValue(split[3]);																								
										cell4.setCellValue(split.length==4?"":split[4]);																								
									}else {
										sheet.getRow(i+1).getCell(0).setCellValue(split[0]);																
										sheet.getRow(i+1).getCell(1).setCellValue(split[1]);																
										sheet.getRow(i+1).getCell(2).setCellValue(split[2]);																
										sheet.getRow(i+1).getCell(3).setCellValue(split[3]);																
										sheet.getRow(i+1).getCell(4).setCellValue(split.length==4?"":split[4]);																
									}
								}
						split=null;
					}				
				}
				try {
					workbook.write(os);
				} catch (Exception e) {
					msg="Workbook写入失败!"+e.toString();
					//e.printStackTrace();
					return msg;
				}
			} catch (Exception e) {
				msg="解析XLSX格式文件失败!"+e.toString();
				//e.printStackTrace();
				return msg;
			}
		} else if ("XLS".equals(extName)) {
			InputStream is = null;
			HSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				msg="读取模板文件失败!"+e1.toString();
				//e1.printStackTrace();
				return msg;
			}
			try {
				workbook = new HSSFWorkbook(is);
			} catch (IOException e1) {
				msg="创建HSSFWorkbook失败!"+e1.toString();
				//e1.printStackTrace();
				return msg;
			}
			HSSFSheet sheet  = workbook.getSheetAt(0);
			HSSFCellStyle cellStyle = workbook.createCellStyle();
			cellStyle.setBorderBottom(CellStyle.BORDER_THIN);
			cellStyle.setBorderTop(CellStyle.BORDER_THIN);
			cellStyle.setBorderLeft(CellStyle.BORDER_THIN);
			cellStyle.setBorderRight(CellStyle.BORDER_THIN);
			cellStyle.setFillPattern(HSSFCellStyle.SOLID_FOREGROUND);
		//	borderStyle.setFillForegroundColor(IndexedColors.BRIGHT_GREEN.getIndex());
			cellStyle.setFillForegroundColor(IndexedColors.CORNFLOWER_BLUE.getIndex());
			try {
				for (int i = 0; i < maskingInfo.size(); i++) {
					if(i==0){
						split=maskingInfo.get(i).split("\\,");
						if(sheet!=null){
							sheet.getRow(0).getCell(1).setCellValue(split[0]);
							sheet.getRow(0).getCell(4).setCellValue(split[1]);							
						}
						split=null;
					}else {
						split = maskingInfo.get(i).split("\\|");
						if (sheet != null) {
							if(sheet.getRow(i+1)==null){
								        HSSFRow row = sheet.createRow(i + 1);
								        HSSFCell cell0 = row.createCell(0);
								        HSSFCell cell1 = row.createCell(1);
								        HSSFCell cell2 = row.createCell(2);
								        HSSFCell cell3 = row.createCell(3);
								        HSSFCell cell4 = row.createCell(4);
								        cell0.setCellStyle(cellStyle);
								        cell1.setCellStyle(cellStyle);
								        cell2.setCellStyle(cellStyle);
								        cell3.setCellStyle(cellStyle);
								        cell4.setCellStyle(cellStyle);
										cell0.setCellValue(split[0]);																								
										cell1.setCellValue(split[1]);																								
										cell2.setCellValue(split[2]);																								
										cell3.setCellValue(split[3]);																								
										cell4.setCellValue(split.length==4?"":split[4]);																								
									}else {
										sheet.getRow(i+1).getCell(0).setCellValue(split[0]);																
										sheet.getRow(i+1).getCell(1).setCellValue(split[1]);																
										sheet.getRow(i+1).getCell(2).setCellValue(split[2]);																
										sheet.getRow(i+1).getCell(3).setCellValue(split[3]);																
										sheet.getRow(i+1).getCell(4).setCellValue(split.length==4?"":split[4]);																
									}
								}
						split=null;
					}				
				}
					try {
						workbook.write(os);
					} catch (Exception e) {
						msg="workbook 写入失败!"+e.toString();
						//e.printStackTrace();
						return msg;
				  }
			} catch (Exception e) {
				msg="解析XLS格式文件失败!"+e.toString();
				//e.printStackTrace();
				return msg;
			}
		}
		try {
			byte[] content = os.toByteArray();
			InputStream ins = new ByteArrayInputStream(content);
			// 设置response参数，可以打开下载页面
			response.reset();
			response.setContentType("application/vnd.ms-excel;charset=utf-8");
			String newName = URLEncoder.encode("taskInfo" + System.currentTimeMillis() + ".xlsx", "UTF-8");
			response.setHeader("Content-Disposition", "attachment;filename=\"" + newName + "\"");
			ServletOutputStream out = response.getOutputStream();
			response.flushBuffer();
			BufferedInputStream bis = null;
			BufferedOutputStream bos = null;
			try {
				bis = new BufferedInputStream(ins);
				bos = new BufferedOutputStream(out);
				byte[] buff = new byte[2048];
				int bytesRead;
				while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
					bos.write(buff, 0, bytesRead);
				}
				out.flush();
			} catch (Exception e) {
				msg=e.toString();
				//e.printStackTrace();
				return msg;
			} finally {
				if (bis != null)bis.close();
				if (bos != null)bos.close();
				if (os != null)os.close();
			}
		} catch (Exception e) {
		    msg="下载文件时异常!"+e.toString();
			//e.printStackTrace();
			return msg;
		}
		deleteFile(newFile);	
		return msg;
	}
	private File createNewFile() {
		// 读取模板，并赋值到新文件
		// 文件模板路径
		String string = TaskServiceImpl.class.getResource("").getFile();
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//maskingInfoTemplate.xlsx");
		String realPath = string + "//moban";
		// 新的文件名
		String newFileName = "taskInfo" + System.currentTimeMillis() + ".xlsx";
		// 判断路径是否存在
		File dir = new File(realPath);
		if (!dir.exists()) {
			dir.mkdirs();
		}
		// 写入到新的excel
		File newFile = new File(realPath, newFileName);
		try {
			newFile.createNewFile();
			// 复制模板到新文件
			fileChannelCopy(file2, newFile);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return newFile;
	}
	private void fileChannelCopy(File s, File t) {
		try {
			InputStream in = null;
			OutputStream out = null;
			try {
				in = new BufferedInputStream(new FileInputStream(s), 1024);
				out = new BufferedOutputStream(new FileOutputStream(t), 1024);
				byte[] buffer = new byte[1024];
				int len;
				while ((len = in.read(buffer)) != -1) {
					out.write(buffer, 0, len);
				}
			} finally {
				if (null != in) {
					in.close();
				}
				if (null != out) {
					out.close();
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	private void deleteFile(File... files) {
		for (File file : files) {
			if (file.exists()) {
				file.delete();
			}
		}
	}
	@Override
	public String getExcelData(String exName, MultipartFile uploadfile, Users user,String reTaskId) {
		String msg="";
		InputStream ins = null;
		XSSFWorkbook xwb =null;
	    Workbook wb = null;
	    String taskId="";
	    Set<String>setSheet=new LinkedHashSet<String>();
	    Task task = taskMapper.selectByPrimaryKey(reTaskId);
		//判断类型
		if(ContantsUtils.MASKING_TYPE_FILE_TO_DB.equalsIgnoreCase(task.getTaskType())||ContantsUtils.MASKING_TYPE_FILE_TO_FILE.equalsIgnoreCase(task.getTaskType())){
			return "不支持该脱敏类型!";
		}
		//判断主任务状态(只有预处理完成状态才会插入表)
		if(2 != task.getStatus()){
			return "请先进行预处理!";
		}
		////////////preupdate是否成功///////////////////
		try {
				 ins = uploadfile.getInputStream();
				 if ("XLSX".equalsIgnoreCase(exName)) {
					 xwb = new XSSFWorkbook(ins); 					 
				 }else if("XLS".equalsIgnoreCase(exName)){
					 wb = new HSSFWorkbook(ins);
				 }
			//	 String ms=preImport(exName, uploadfile, user, names);

		if ("XLSX".equalsIgnoreCase(exName)) {
				try {					
					// 获取第一个sheet页
					XSSFSheet sheet = xwb.getSheetAt(0);	
					//获取taskId taskName  并 验证
					XSSFCell cell0 = sheet.getRow(0).getCell(1);					
					XSSFCell cell1 = sheet.getRow(0).getCell(4);				
					int type0 = cell0.getCellType();
					int type1 = cell1.getCellType();
					if (type0 == XSSFCell.CELL_TYPE_STRING&&type1==XSSFCell.CELL_TYPE_STRING) {
						 taskId = cell0.getStringCellValue();
						String taskName = cell1.getStringCellValue();
						if (taskId == null || "".equals(taskId)||taskName == null || "".equals(taskName)) {
							msg="任务名称|ID不能为空!";
							return msg;
						}
						if(!taskId.trim().equals(reTaskId.trim())){
							return "脱敏任务是否一致:\n"+taskId+"\n<=>"+reTaskId;
						}
						// taskID taskName 一致
						// task = taskMapper.selectByPrimaryKey(taskId);
						if(task==null||!task.getTaskName().trim().equals(taskName.trim())){
							return taskId+" "+taskName+"是否一致";
						}
					} else if (type0 == XSSFCell.CELL_TYPE_BLANK||type1 == XSSFCell.CELL_TYPE_BLANK) {
						msg="首行第2|5列输入模板信息不能为空";
						return msg;
					} else {
						msg="请输入EXCEL格式的基本信息";
						return msg;
					}
					// 获取最后一行行数
					int rowNum = sheet.getLastRowNum()+1;
					if (rowNum > 2) {						
						int cellTypeSheet2 = 0;
						// 遍历行
						for (int i = 2; i <rowNum; i++) {
							// excel表中第一列有为空的行,停止读取excel文件							
							if(sheet.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(0).setCellType(XSSFCell.CELL_TYPE_STRING);
							}else if (sheet.getRow(i).getCell(0).getStringCellValue() == null|| sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {
								logger.info("excel文件中" + i+ "行的第一列为空停止导入数据");
								break;
							}
							//////////////////////////////////////////////////
							String s0 = null;//1覆盖或2追加
							cellTypeSheet2 = sheet.getRow(i).getCell(0).getCellType();
							if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
								s0 = sheet.getRow(i).getCell(0).getStringCellValue();
								if(!(s0.trim().equals("1")||s0.trim().equals("2")))return "敏感信息sheet页 A  " + (i)+ "行第1列请输入1|2";
							} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
								msg="敏感信息sheet页 A" + (i)+ "请输入文本格式不能为空";
								s0 = "";
								return msg;
							} else {
								msg="敏感信息sheet页 A" + (i)+ "请输入文本格式";
								s0 = "";
								return msg;
							}
							///////////////////////////////////////////////////
							String s1 = null;
							cellTypeSheet2 = sheet.getRow(i).getCell(1).getCellType();
							if(sheet.getRow(i).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
							}
							if (sheet.getRow(i).getCell(1).getCellType() == XSSFCell.CELL_TYPE_STRING) {
								s1 = sheet.getRow(i).getCell(1).getStringCellValue();
								if(s1.startsWith("\"") && s1.endsWith("\"")){//如果存在双引,去除用户前后的双引
									s1 = s1.replace("\"", "");
								}
								if(!"N".equalsIgnoreCase(task.getAllTab())){//Y抓全表
									int count = tableTaskMapper.checkOwner(taskId,s1);
									if(count<=0){
										return "第"+i+"行,任务下无该用户 :"+s1;
									}
								}
							} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
								msg="敏感信息sheet页 A" + (i)+ "请输入文本格式不能为空";
								s1 = "";
								return msg;
							} else {
								msg="敏感信息sheet页 A" + (i)+ "请输入文本格式";
								s1 = "";
								return msg;
							}
							///////////////////////////////////////////////////
							String s2 = null;
							cellTypeSheet2 = sheet.getRow(i).getCell(2).getCellType();
							if(sheet.getRow(i).getCell(2).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(2).setCellType(XSSFCell.CELL_TYPE_STRING);
							}
							if (sheet.getRow(i).getCell(2).getCellType() == XSSFCell.CELL_TYPE_STRING) {
								s2 = sheet.getRow(i).getCell(2).getStringCellValue();
								TableTask tableTask = tableTaskMapper.getTableByTaskIdAndOwner(taskId,s1,s2.trim());
								if(tableTask==null){
									return "任务下无该表:"+s2;
								}
							} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
								msg="敏感信息sheet页 A   " + (i)+ "请输入文本格式不能为空";
								s2 = "";
								return msg;
							} else {
								msg="敏感信息sheet页 A" + (i)+ "请输入文本格式";
								s2 = "";
								return msg;
							}
							///////////////////////////////////////////////////
							String s3 = null;
							cellTypeSheet2 = sheet.getRow(i).getCell(3).getCellType();
							if(sheet.getRow(i).getCell(3).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(3).setCellType(XSSFCell.CELL_TYPE_STRING);
							}
							if (sheet.getRow(i).getCell(3).getCellType() == XSSFCell.CELL_TYPE_STRING) {
								s3 = sheet.getRow(i).getCell(3).getStringCellValue();
								if(!(s3.trim().equals("0")||s3.trim().equals("1")))return "敏感信息sheet页 A  " + (i)+ "行第4列请输入0|1";
							} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
								msg="敏感信息sheet页 A" + (i)+ "请输入文本格式不能为空";
								s3 = "";
								return msg;
							} else {
								msg="敏感信息sheet页 A" + (i)+ "请输入文本格式";
								s3 = "";
								return msg;
							}
							///////////////////////////////////////////////////
							String s4 = null;
							cellTypeSheet2 = sheet.getRow(i).getCell(4).getCellType();
							if(sheet.getRow(i).getCell(4).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(4).setCellType(XSSFCell.CELL_TYPE_STRING);
							}
							if (sheet.getRow(i).getCell(4).getCellType() == XSSFCell.CELL_TYPE_STRING) {
								s4 = sheet.getRow(i).getCell(4).getStringCellValue();
							} else {
								s4 = "";
							}
							if(s4.startsWith("\"") && s4.endsWith("\""))s4 = s4.replace("\"", "");						
							if(null !=s4 && s4.toLowerCase().startsWith("where")){
								return s2+"对应的子句不应该包含where!";
							}
							if (s0 != null && !s0.equals("") && s1 != null && !s1.equals("") && s2 != null && !s2.equals("") && s3 != null && !s3.equals("")) {
								//so 1|2 s1 owner exist s2 tablename exist owner-tabename s3 0|1 s4 "" vali sql		
								  String str=s0.trim()+"&,&"+s1.trim()+"&,&"+s2.trim()+"&,&"+s3.trim()+"&,&"+s4.trim();
								    if(setSheet.contains(str)){
								    	return "信息重叠"+str;
								    }
								    setSheet.add(str);								
						   }else {
							   return "敏感信息sheet页 A   " + (i)+ "除子集条件外,请输入文本格式不能为空";
						   }
						}
					}
				} catch (Exception e) {
					//e.printStackTrace();
					msg="导入失败!"+e.toString();
					return msg;
				}finally{
					try {
						if (ins != null) ins.close();
					} catch (Exception e2) {
						return e2.toString();
					}
				}
			}else if("XLS".equalsIgnoreCase(exName)){
				// 获取第一个sheet页
				HSSFSheet sheet = (HSSFSheet) wb.getSheetAt(0);
				HSSFCell cell0 = sheet.getRow(0).getCell(1);// 模板名称					
				HSSFCell cell1 = sheet.getRow(0).getCell(4);// 模板名称					
				int type0 = cell0.getCellType();
				int type1 = cell1.getCellType();
				if (type0 == HSSFCell.CELL_TYPE_STRING&&type1 == HSSFCell.CELL_TYPE_STRING) {
					 taskId = cell0.getStringCellValue();
						String taskName = cell1.getStringCellValue();
						if (taskId == null || "".equals(taskId)||taskName == null || "".equals(taskName)) {
							msg="任务名称|ID不能为空!";
							return msg;
						}
						if(!taskId.trim().equals(reTaskId.trim())){
							return "脱敏任务是否一致:\n"+taskId+"\n<=>"+reTaskId;
						}
						// taskID taskName 一致
						// task = taskMapper.selectByPrimaryKey(taskId);
						if(task==null||!task.getTaskName().trim().equals(taskName.trim())){
							return taskId+" "+taskName+"是否一致";
						}
				} else if (type0 == HSSFCell.CELL_TYPE_BLANK||type1 == HSSFCell.CELL_TYPE_BLANK) {
					msg="首行第2|5列输入模板信息不能为空";
					return msg;
				} else {
					msg="请输入EXCEL格式的基本信息";
					return msg;
				}
////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
				// 获取最后一行行数
				int rowNum = sheet.getLastRowNum()+1;
				if (rowNum > 2) {						
					int cellTypeSheet2 = 0;
					// 遍历行
					for (int i = 2; i <rowNum; i++) {
						// excel表中第一列有为空的行,停止读取excel文件							
						if(sheet.getRow(i).getCell(0).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
							sheet.getRow(i).getCell(0).setCellType(HSSFCell.CELL_TYPE_STRING);
						}else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {
							logger.info("excel文件中" + i+ "行的第一列为空停止导入数据");
							break;
						}
						String s0 = null;//1覆盖或2追加
						cellTypeSheet2 = sheet.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s0 = sheet.getRow(i).getCell(0).getStringCellValue();
							if(!(s0.trim().equals("1")||s0.trim().equals("2")))return "敏感信息sheet页 A" + (i)+ "行第1列请输入1|2";
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							msg="敏感信息sheet页 A" + (i)+ "请输入文本格式不能为空";
							s0 = "";
							return msg;
						} else {
							msg="敏感信息sheet页 A" + (i)+ "请输入文本格式";
							s0 = "";
							return msg;
						}	
						String s1 = null;
						cellTypeSheet2 = sheet.getRow(i).getCell(1).getCellType();
						if(sheet.getRow(i).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
							sheet.getRow(i).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
						}
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s1 = sheet.getRow(i).getCell(1).getStringCellValue();
							if(s1.startsWith("\"") && s1.endsWith("\"")){//如果存在双引,去除用户前后的双引
								s1 = s1.replace("\"", "");
							}
							if(!"N".equalsIgnoreCase(task.getAllTab())){
								int count = tableTaskMapper.checkOwner(taskId,s1);
								if(count<=0){
									return "第"+i+"行,任务下无该用户 :"+s1;
								}
							}
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							msg="敏感信息sheet页 A" + (i)+ "请输入文本格式不能为空";
							s1 = "";
							return msg;
						} else {
							msg="敏感信息sheet页 A" + (i)+ "请输入文本格式";
							s1 = "";
							return msg;
						}
						///////////////////////////////////////////////////
						String s2 = null;
						cellTypeSheet2 = sheet.getRow(i).getCell(2).getCellType();
						if(sheet.getRow(i).getCell(2).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
							sheet.getRow(i).getCell(2).setCellType(HSSFCell.CELL_TYPE_STRING);
						}
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s2 = sheet.getRow(i).getCell(2).getStringCellValue();
							TableTask tableTask = tableTaskMapper.getTableByTaskIdAndOwner(taskId,s1,s2.trim());
							if(tableTask==null){
								return "任务下无该表:"+s2;
							}
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							msg="敏感信息sheet页 A" + (i)+ "请输入文本格式不能为空";
							s2 = "";
							return msg;
						} else {
							msg="敏感信息sheet页 A" + (i)+ "请输入文本格式";
							s2 = "";
							return msg;
						}
						///////////////////////////////////////////////////
						String s3 = null;
						cellTypeSheet2 = sheet.getRow(i).getCell(3).getCellType();
						if(sheet.getRow(i).getCell(3).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
							sheet.getRow(i).getCell(3).setCellType(HSSFCell.CELL_TYPE_STRING);
						}
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s3 = sheet.getRow(i).getCell(3).getStringCellValue();
							if(!(s3.trim().equals("0")||s3.trim().equals("1")))return "敏感信息sheet页 A" + (i)+ "行第4列请输入0|1";
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							msg="敏感信息sheet页 A" + (i)+ "请输入文本格式不能为空";
							s3 = "";
							return msg;
						} else {
							msg="敏感信息sheet页 A" + (i)+ "请输入文本格式";
							s3 = "";
							return msg;
						}
						///////////////////////////////////////////////////
						String s4 = null;
						cellTypeSheet2 = sheet.getRow(i).getCell(4).getCellType();
						if(sheet.getRow(i).getCell(4).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
							sheet.getRow(i).getCell(4).setCellType(HSSFCell.CELL_TYPE_STRING);
						}
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s4 = sheet.getRow(i).getCell(4).getStringCellValue();
						} else {
							s4 = "";
						}
						if(s4.startsWith("\"") && s4.endsWith("\""))s4 = s4.replace("\"", "");						
						if(null !=s4 && s4.toLowerCase().startsWith("where")){
							return s2+"对应的子句不应该包含where!";
						}
						if (s0 != null && !s0.equals("") && s1 != null && !s1.equals("") && s2 != null && !s2.equals("") && s3 != null && !s3.equals("")) {
							//so 1|2 s1 owner exist s2 tablename exist owner-tabename s3 0|1 s4 "" vali sql		
							    String str=s0.trim()+"&,&"+s1.trim()+"&,&"+s2.trim()+"&,&"+s3.trim()+"&,&"+s4.trim();
							    if(setSheet.contains(str)){
							    	return "信息重叠"+str;
							    }
							    setSheet.add(str);								
					   }else {
						   return "除子集条件外,请输入文本格式不能为空";
					   }						
					}
				}
			}		

		
		//清空抽取数据量
		taskMapper.updateAttribute9ByTaskId(taskId);
		//将对应的分区表的全部取消勾选
		tablePartitionTaskMapper.updateStatusByTaskId(taskId);
		//SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
/////////xlsx xls///////////////////////////////////////////////////////////////	
			//开始import 
		String type,owner,tab,status,condition;
		for (String str:setSheet) {
			String[] split = str.split("&,&");
			type=(split[0].trim().equals("1"))?"Y":"N";
			owner=split[1];
			tab=split[2];
			status=split[3];
			if(split.length==4){
				condition=null;
			}else {
				condition=split[4];
			}
			//根据导入文件更新表任务
			msg+=tableTaskMapper.updateTableTaskMessageaddStatus(taskId,owner, tab, type, condition,status);
		}
        ///////////////////////////////////////
		////////////////////////////////////////
			} catch (Exception e) {
				//e.printStackTrace();
				msg="导入失败!"+e.toString();
				return msg;
			}finally{
				try {
					if (ins != null) ins.close();
				} catch (Exception e2) {
					//e2.printStackTrace();
					return e2.toString();
				}
			}
		logger.info("导入脱敏信息："+msg);
		return msg;
	}
	
	/**
	 *  存放任务下的表，key =owner+taskName value=false;
	 * @param taskId
	 * @return
	 */
	private HashMap<String, Boolean> getTableTaskByTaskId(String taskId) {

		HashMap<String, Boolean> map = new HashMap<String, Boolean>();
		List<TableTask> tableTasks = tableTaskMapper.getTableTaskByTaskId(taskId);

		for (TableTask tableTask : tableTasks) {

			map.put(tableTask.getTableOwner() + tableTask.getTableName(), false);
		}
		return map;
	}
	
	
	//分页查询排序
	public PageInfo<TaskBean> getSuperTaskPage(String taskName,String sourceOrTargetName,
			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId,String onSortColumn,String onOrderColumn) {
		
		if(sOrt.equals("source")){
			sOrt = "SOURCE_ID";//源
		}
		if(sOrt.equals("target")){
			sOrt = "TARGET_ID";//目标
		}
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();
		
	//	List<Task> taskList = taskMapper.getTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
	//			enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		
		List<Task> taskList = taskMapper.getSuperTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
				enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		
		PageInfo<Task> pi = new PageInfo<Task>(taskList);
		List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		for(Task task:taskList){
			TaskBean taskBean = new TaskBean();
			taskBean.setId(task.getId());
			taskBean.setTaskNo(task.getTaskNo());
			taskBean.setTaskName(task.getTaskName());
			taskBean.setCreationDate(task.getCreationDate());
			taskBean.setScanTaskId(task.getScanTaskId());
			taskBean.setTemplateId(task.getTemplateId());
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			if(sourceDef!=null){
				taskBean.setSourceName(sourceDef.getName());
				taskBean.setDataBase(sourceDef.getDataBase());
				taskBean.setSourceType(sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			if(targetDef!=null){
				taskBean.setTargetName(targetDef.getName());
				taskBean.setTargetType(targetDef.getDataBase());
			}
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(task.getScanTaskId());
			if(null!=scanTask){
				taskBean.setScanTaskName(scanTask.getScanTaskName());
			}
			taskBean.setSourceId(task.getSourceId());
			taskBean.setRebuildTarget(task.getRebuildTarget());
			taskBean.setTargetId(task.getTargetId());
			taskBean.setStartDate(task.getStartDate());
			taskBean.setEndDate(task.getEndDate());
			taskBean.setTimeDiffent(task.getTimeDiffent());
			taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			taskBean.setStatus(task.getStatus());
			taskBean.setTaskType(task.getTaskType());
			taskBean.setExecuteType(task.getExecuteType().toString());
			taskBean.setExecuteWay(task.getExecuteWay().toString());
			taskBean.setThreadCount(task.getThreadCount().toString());
			taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			taskBean.setPretreatmentLock(task.getPretreatmentLock());
			//taskBean.setDataBase(sourceDef.getDataBase());
			taskBean.setIsSysCount(task.getIsSysCount());
			taskBean.setSkipDirtyData(task.getSkipDirtyData());
			taskBean.setSkipTmptab(task.getSkipTmptab());
			taskBean.setDropTmp(task.getDropTmp());
			taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			taskBean.setDescription(task.getDescription());
			taskBean.setAttribute1(task.getAttribute1());
			taskBean.setAttribute2(task.getAttribute2());
			taskBean.setAttribute3(task.getAttribute3());
			taskBean.setAttribute4(task.getAttribute4());
			taskBean.setAttribute5(task.getAttribute5());
			taskBean.setAttribute6(task.getAttribute6());
			taskBean.setAttribute7(task.getAttribute7());
			taskBean.setAttribute8(task.getAttribute8());
			taskBean.setAttribute9(task.getAttribute9());
			taskBean.setAttribute10(task.getAttribute10());
			taskBean.setShenheStatus(task.getShenheStatus());
			taskBean.setExecuteCondition(task.getExecuteCondition());
			taskBeanList.add(taskBean);
		}
		PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
		
		return taskbeanpi;
	}
	
	
	//分页查询排序
	public PageInfo<TaskBean> getSuperImportTaskPage(String taskName,String sourceOrTargetName,
			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId,String onSortColumn,String onOrderColumn) {
		
		if(sOrt.equals("source")){
			sOrt = "SOURCE_ID";//源
		}
		if(sOrt.equals("target")){
			sOrt = "TARGET_ID";//目标
		}
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();
		
		List<Task> taskList = taskMapper.getSuperImportTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
				enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		PageInfo<Task> pi = new PageInfo<Task>(taskList);
		List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		for(Task task:taskList){
			TaskBean taskBean = new TaskBean();
			taskBean.setId(task.getId());
			taskBean.setTaskNo(task.getTaskNo());
			taskBean.setTaskName(task.getTaskName());
			taskBean.setCreationDate(task.getCreationDate());
			taskBean.setScanTaskId(task.getScanTaskId());
			taskBean.setTemplateId(task.getTemplateId());
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			if(sourceDef!=null){
				taskBean.setSourceName(sourceDef.getName());
				taskBean.setDataBase(sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			if(targetDef!=null){
				taskBean.setTargetName(targetDef.getName());
			}
			taskBean.setSourceId(task.getSourceId());
			taskBean.setRebuildTarget(task.getRebuildTarget());
			taskBean.setTargetId(task.getTargetId());
			taskBean.setStartDate(task.getStartDate());
			taskBean.setEndDate(task.getEndDate());
			taskBean.setTimeDiffent(task.getTimeDiffent());
			taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			taskBean.setStatus(task.getStatus());
			taskBean.setTaskType(task.getTaskType());
			taskBean.setExecuteType(task.getExecuteType().toString());
			taskBean.setExecuteWay(task.getExecuteWay().toString());
			taskBean.setThreadCount(task.getThreadCount().toString());
			taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			taskBean.setPretreatmentLock(task.getPretreatmentLock());
			taskBean.setDataBase(sourceDef.getDataBase());
			taskBean.setIsSysCount(task.getIsSysCount());
			taskBean.setSkipDirtyData(task.getSkipDirtyData());
			taskBean.setSkipTmptab(task.getSkipTmptab());
			taskBean.setDropTmp(task.getDropTmp());
			taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			taskBean.setDescription(task.getDescription());
			taskBean.setAttribute1(task.getAttribute1());
			taskBean.setAttribute2(task.getAttribute2());
			taskBean.setAttribute3(task.getAttribute3());
			taskBean.setAttribute4(task.getAttribute4());
			taskBean.setAttribute5(task.getAttribute5());
			taskBean.setAttribute6(task.getAttribute6());
			taskBean.setAttribute7(task.getAttribute7());
			taskBean.setAttribute8(task.getAttribute8());
			taskBean.setAttribute9(task.getAttribute9());
			taskBean.setAttribute10(task.getAttribute10());
			taskBeanList.add(taskBean);
		}
		PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
		
		return taskbeanpi;
	}
	
	
	//表结构对比
	public void compareTabStructure(Task task,SourceTargetDef	sourceDef,SourceTargetDef	targetDef,Users user){
	//	Db2ToDb2CompareTabInfoThread comparThread= new Db2ToDb2CompareTabInfoThread(task,sourceDef,targetDef,user);
		
	//	new Thread(new Db2ToDb2CompareTabInfoThread(task,sourceDef,targetDef,user)).start();
		new Thread(new DbToDbCompareTabInfoThread(task,sourceDef,targetDef,user)).start();
	//	comparThread.run();
	}
	
	
	
	public List<ComparTableInfo> getDifferenceTabStructure(Task task)
	 {
		 
		ComparTableInfo comparTableInfo = new ComparTableInfo();
		comparTableInfo.setTaskId(task.getId());
		
		return comparTableInfoMapper.getDifferenceTabStructure(comparTableInfo);
		
		}
	
	public CompareTabStructureTask getDifferenceInfo(String task_id)
	 {
		 
		return compareTabStructureTaskMapper.selectByTaskId(task_id);
		}
	 
	public List<TimedTaskBean> getTimedTasksByTaskId(String id){
		return taskMapper.getTimedTasksByTaskId(id);
	}
	
	public List<TimedTaskBean> getTimedTaskss(String id){
	return taskMapper.getTimedTaskss(id);	
	}
	
	
	/**
	 * 删除 
	 * 20210223 目前删除太慢改成只删除任务
	 */
	@SuppressWarnings("unused")
	public int delBjbankTask(String id) {
		
		//删除列
		String idArr [] = id.split(",");
		/*int columnCount = taskMapper.delTableColumn(idArr);
		//删除表
		int tableCount = taskMapper.delTable(idArr);
		//删关系
		int releationCount = taskTabownerRelationMapper.deleteByTaskId(idArr);
		//删关系
		int relCount = taskTableSpaceRelMapper.deleteByTaskId(id);		
		//删除库结构迁移
		int strucCount = dbStructureMapper.deleteByPrimaryKey(id);
		//删除任务历史
		int taskhisCount = taskHisMapper.deleteByTaskId(id);
		//删除表任务分页
		int tablePaging = tablePagingMapper.deleteByTaskId(id);
		//删除导入文件
		impTaskTablesMapper.deleteByTaskId(id);*/
		//删除任务
		return taskMapper.delTask(idArr);
	}
	
	
	//分页查询排序
	public PageInfo<TaskBean> getReviewTaskPage(String taskName,String sourceOrTargetName,
			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId,String onSortColumn,String onOrderColumn) {
		
		if(sOrt.equals("source")){
			sOrt = "SOURCE_ID";//源
		}
		if(sOrt.equals("target")){
			sOrt = "TARGET_ID";//目标
		}
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();
		
	//	List<Task> taskList = taskMapper.getTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
	//			enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		
		List<Task> taskList = taskMapper.getReviewTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
				enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
		
		PageInfo<Task> pi = new PageInfo<Task>(taskList);
		List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		for(Task task:taskList){
			TaskBean taskBean = new TaskBean();
			taskBean.setId(task.getId());
			taskBean.setTaskNo(task.getTaskNo());
			taskBean.setTaskName(task.getTaskName());
			taskBean.setCreationDate(task.getCreationDate());
			taskBean.setScanTaskId(task.getScanTaskId());
			taskBean.setTemplateId(task.getTemplateId());
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			if(sourceDef!=null){
				taskBean.setSourceName(sourceDef.getName());
				taskBean.setDataBase(sourceDef.getDataBase());
				taskBean.setSourceType(sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			if(targetDef!=null){
				taskBean.setTargetName(targetDef.getName());
				taskBean.setTargetType(targetDef.getDataBase());
			}
			taskBean.setSourceId(task.getSourceId());
			taskBean.setRebuildTarget(task.getRebuildTarget());
			taskBean.setTargetId(task.getTargetId());
			taskBean.setStartDate(task.getStartDate());
			taskBean.setEndDate(task.getEndDate());
			taskBean.setTimeDiffent(task.getTimeDiffent());
			taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			taskBean.setStatus(task.getStatus());
			taskBean.setTaskType(task.getTaskType());
			taskBean.setExecuteType(task.getExecuteType().toString());
			taskBean.setExecuteWay(task.getExecuteWay().toString());
			taskBean.setThreadCount(task.getThreadCount().toString());
			taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			taskBean.setPretreatmentLock(task.getPretreatmentLock());
			//taskBean.setDataBase(sourceDef.getDataBase());
			taskBean.setIsSysCount(task.getIsSysCount());
			taskBean.setSkipDirtyData(task.getSkipDirtyData());
			taskBean.setSkipTmptab(task.getSkipTmptab());
			taskBean.setDropTmp(task.getDropTmp());
			taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			taskBean.setDescription(task.getDescription());
			taskBean.setAttribute1(task.getAttribute1());
			taskBean.setAttribute2(task.getAttribute2());
			taskBean.setAttribute3(task.getAttribute3());
			taskBean.setAttribute4(task.getAttribute4());
			taskBean.setAttribute5(task.getAttribute5());
			taskBean.setAttribute6(task.getAttribute6());
			taskBean.setAttribute7(task.getAttribute7());
			taskBean.setAttribute8(task.getAttribute8());
			taskBean.setAttribute9(task.getAttribute9());
			taskBean.setAttribute10(task.getAttribute10());
			taskBean.setShenheStatus(task.getShenheStatus());
			taskBean.setExecuteCondition(task.getExecuteCondition());
			taskBeanList.add(taskBean);
		}
		PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
		
		return taskbeanpi;
	}
	
	public int updateTaskByPrimaryKeySelective(Task record) {
	return taskMapper.updateByPrimaryKey(record);
	
	}
	
	
	public List<Task> getTaskByScanTaskId(String scanTaskId) {
		return taskMapper.getTaskByScanTaskId(scanTaskId);
		
		}
	/*
	 * 添加任务
	 */
	@Transactional
	public Task autoAddTask(String id,String sourceTableOwner,String targetTableOwner,Task task,String userId) {
		try{
			
			Date date= new Date();
			String[] sourceTableOwnerArr  = sourceTableOwner.split(",");
			
			String[] targetTableOwnerArr  = null;
			
			if(!ContantsUtils.MASKING_TYPE_LOCALDB.equals(task.getTaskType())){
				targetTableOwnerArr  = targetTableOwner.split(",");
			}
		
			for(int i=0;i<sourceTableOwnerArr.length;i++){
				String releationId = UUIDUtil.getUUID();
				TaskTabownerRelation taskTabownerRelation = new TaskTabownerRelation();
				taskTabownerRelation.setId(releationId);
				taskTabownerRelation.setTaskId(id);
				if(sourceTableOwnerArr[i].equals("")){
					continue;
				}
				taskTabownerRelation.setSourceTabowner(sourceTableOwnerArr[i]);
				if(null !=targetTableOwner && !targetTableOwner.isEmpty()){
					//taskTabownerRelation.setTargetTabowner(targetTableOwnerArr[i]);
					taskTabownerRelation.setTargetTabowner(targetTableOwnerArr[0]);
				}
				taskTabownerRelation.setCreatedBy(userId);
				taskTabownerRelation.setCreationDate(date);
				taskTabownerRelationMapper.insertSelective(taskTabownerRelation);
			}
			//如果为本地脱敏，则自动判定为只脱敏，不抓取全表
			if(ContantsUtils.MASKING_TYPE_LOCALDB.equals(task.getTaskType())){
				task.setExecuteType(1);
				task.setRunMode("N");
			}
			task.setStatus(0);
			task.setId(id);
			task.setCreatedBy(userId);
			task.setLastUpdatedBy(userId);
			task.setCreationDate(date);
			task.setLastUpdateDate(date);
			ConnectionBroker cb = new ConnectionBroker();
			task.setTaskNo(Long.toString(cb.getSequence("HD_TASK", 1L)));
		}catch(Exception e){
			e.printStackTrace();
			return null;
		}
		 int i = taskMapper.insertSelective(task);
		if(i>=1){
			return task;
		}else{
			return null;	
		}
		
	}
	@Override
	//ftp文件下载任务状态校验如果是等於4表示完成
	public boolean queryTaskStatus(String taskName, String executeDate) {
		boolean f = false;
		//判断是否要根据下划线截取
		if (taskName.contains("-")) {
			taskName = taskName.substring(0, taskName.lastIndexOf("-"));
		}
		taskName += "_" + executeDate;
		Task task = taskMapper.selectByTaskName(taskName);
		//跑完成之后位置
		if (task.getStatus() == 4) {
			f = true;
		} else {
			logger.info("任务不是完成状态，请查找原因！");
		}
		return f;
	}



	/**
	 * 获取源
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public List<Map<String,String>> getTarget(String mediaType,String userId) {

		List<SourceTargetDef> sourceTargetList = null;
		if(mediaType.equals("DIFFERENCE_DB_TO_DB") || mediaType.equals("DB_TO_DB") || mediaType.equals("DB_TO_FILE") || mediaType.equals("LOCALDB")){
			sourceTargetList = sourceTargetMapper.getSourceTargetDefList("SOURCE","DB",userId,"");
		}else if(mediaType.equals("FILE_TO_DB") || mediaType.equals("FILE_TO_FILE")){
			// sourceTargetList = sourceTargetMapper.getSourceTargetDefList("SOURCE","FILE",userId,"");

			sourceTargetList = sourceTargetMapper.getSftpFileSourceTargetDefList("SOURCE","FILE",userId,"");

		}else if(mediaType.equals("HDFS_TO_HDFS") || mediaType.equals("HDFS_TO_FILE")){
			sourceTargetList = sourceTargetMapper.getSourceTargetDefList("SOURCE","HDFS",userId,"");
		}
		if(mediaType.equals("AS400LOCAL")){
			sourceTargetList = sourceTargetMapper.getSourceTargetDefList("SOURCE","DB",userId,"AS400");
		}
		List<Map<String,String>> SourceMap = new ArrayList<Map<String,String>>();
		for(int i=0;i<sourceTargetList.size();i++){
			Map map = new HashMap();
			map.put("sourceTargetId", sourceTargetList.get(i).getSourceTargetId());
			map.put("name", sourceTargetList.get(i).getName());
			SourceMap.add(map);
		}
		return SourceMap;
	}

	public static void main(String[] arg){
		String aa = "/data/2023042609/ODS_2_1";
		String[] aas = aa.split(",");
		System.out.println(aas[0]);

	}
	/**
	 * 分行查询当天任务数据
	 * @return
	 */
	public  List<TaskBranch> queryTask() {
		List<TaskBranch> taskBranchList = taskMapper.queryTask();

		for (TaskBranch taskBranch : taskBranchList) {
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(taskBranch.getScanTaskId());
			if(null!=scanTask){
				taskBranch.setScanTaskName(scanTask.getScanTaskName());
			}
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(taskBranch.getSourceId());
			if(sourceDef!=null){
				taskBranch.setSourceName(sourceDef.getName());
				taskBranch.setDataBase(sourceDef.getDataBase());
				//taskBranch.setSourceType(sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(taskBranch.getTargetId());
			if(targetDef!=null){
				taskBranch.setTargetName(targetDef.getName());
				//taskBranch.setTargetType(targetDef.getDataBase());
			}
		}

		return taskBranchList;
	}

	/**
	 * 总行接收分行的当天任务数据
	 * @param urlValue
	 */
	public String getBranchTask(String urlValue, String name) {

		List<TaskBranch> taskNameAndOrgNameList = taskMapper.queryBranchTaskAll();
		List<String> taskNameAndOrgNameStringList = new ArrayList<>();
		for (TaskBranch taskNameAndOrgName : taskNameAndOrgNameList) {
			taskNameAndOrgNameStringList.add(taskNameAndOrgName.getTaskName() + "_"+ taskNameAndOrgName.getOrgName());
		}
		//根据请求地址获取html内容
		HttpUtils httpUtils = new HttpUtils();
		String context = httpUtils.sendGet(urlValue, new HashMap<String, String>());
		logger.info("【接收】参数======>：" + context);
		com.alibaba.fastjson.JSONObject jsonObject = com.alibaba.fastjson.JSONObject.parseObject(context);
		String success = jsonObject.getString("success");
		logger.info("success=" + success);
		if (success.equalsIgnoreCase("false")) {
			return success;
		} else {
			String list = jsonObject.getString("list");
			JSONArray jsonArray = JSON.parseArray(list);
			List<TaskBranch> insterTaskBranchList = new ArrayList<>();
			List<TaskBranch> updateTaskBranchList = new ArrayList<>();
			for (int i = 0; i < jsonArray.size(); i++) {
				TaskBranch task = new TaskBranch();
				com.alibaba.fastjson.JSONObject object = jsonArray.getJSONObject(i);
				String id=UUIDUtil.getUUID();
				task.setId(id);
				task.setTaskNo(object.getString("taskNo"));
				task.setTaskName(object.getString("taskName"));
				task.setTaskType(object.getString("taskType"));
				task.setSourceId(object.getString("sourceId"));
				task.setSourceName(object.getString("sourceName"));
				task.setTargetId(object.getString("targetId"));
				task.setTargetName(object.getString("targetName"));
				task.setScanTaskId(object.getString("scanTaskId"));
				task.setScanTaskName(object.getString("scanTaskName"));
				task.setTemplateId(object.getString("templateId"));

				task.setThreadCount(object.getInteger("threadCount"));
				task.setTruncatetgtdata(object.getInteger("truncatetgtdata"));
				task.setExecuteType(object.getInteger("executeType"));
				task.setExecuteWay(object.getInteger("executeWay"));
				task.setStartDate(object.getDate("startDate"));
				task.setEndDate(object.getDate("endDate"));
				task.setNextTimeExecuteDate(object.getDate("nextTimeExecuteDate"));
				task.setStatus(object.getInteger("status"));
				task.setSumTotal(object.getInteger("sumTotal"));
				task.setCompleteTotal(object.getInteger("completeTotal"));
				task.setDescription(object.getString("description"));
				task.setLastUpdateDate(object.getDate("lastUpdateDate"));
				task.setLastUpdatedBy(object.getString("lastUpdatedBy"));
				task.setCreationDate(object.getDate("creationDate"));
				task.setCreatedBy(object.getString("createdBy"));
				task.setAttribute1(object.getString("attribute1"));
				task.setAttribute2(object.getString("attribute2"));
				task.setAttribute3(object.getString("attribute3"));
				task.setAttribute4(object.getString("attribute4"));
				task.setAttribute5(object.getString("attribute5"));
				task.setAttribute6(object.getString("attribute6"));
				task.setAttribute7(object.getString("attribute7"));
				task.setAttribute8(object.getString("attribute8"));
				task.setAttribute9(object.getString("attribute9"));
				task.setAttribute10(object.getString("attribute10"));
				task.setDropTmp(object.getString("dropTmp"));
				task.setExecuteCount(object.getInteger("executeCount"));
				task.setRebuildTarget(object.getString("rebuildTarget"));
				task.setSynTag(object.getString("synTag"));
				task.setSplitNumber(object.getLong("splitNumber"));
				task.setSubmitNumber(object.getLong("submitNumber"));
				task.setExecuteCondition(object.getString("executeCondition"));
				task.setSkipSucceed(object.getString("skipSucceed"));
				task.setPretreatmentCount(object.getInteger("pretreatmentCount"));
				task.setRetmessage(object.getString("retmessage"));
				task.setPretreatmentLock(object.getString("pretreatmentLock"));
				task.setIsResume(object.getString("isResume"));
				task.setSkipDirtyData(object.getString("skipDirtyData"));
				task.setSkipTmptab(object.getString("skipTmptab"));
				task.setIsSysCount(object.getString("isSysCount"));
				task.setTgtTmpTableSpace(object.getString("tgtTmpTableSpace"));
				task.setRunMode(object.getString("runMode"));
				task.setAllTab(object.getString("allTab"));
				task.setTaskHisId(object.getString("taskHisId"));
				task.setRulesPath(object.getString("rulesPath"));
				task.setInterfaceUrl(object.getString("interfaceUrl"));
				//表任务列表tableTasks
				task.setBusinessChannel(object.getString("businessChannel"));
				task.setShenheStatus(object.getString("shenheStatus"));
				task.setTimingId(object.getString("timingId"));
				task.setDataBase(object.getString("dataBase"));
				task.setOrgName(name);

				if (taskNameAndOrgNameStringList.contains(task.getTaskName()+ "_" + task.getOrgName())) {
					updateTaskBranchList.add(task);
				} else {
					insterTaskBranchList.add(task);
				}


				if (taskNameAndOrgNameList.size() == 0) {
					insterTaskBranchList.add(task);
				}


			}
			if (!insterTaskBranchList.isEmpty()) {
				taskMapper.insertBatchTaskBranch(insterTaskBranchList);
			}
			if (!updateTaskBranchList.isEmpty()) {
				taskMapper.updateBatchByTaskNameAndOrgName(updateTaskBranchList);
			}

			return success;
		}
	}

	/**
	 * 总行查询分行的任务信息返回到页面
	 * @param taskName
	 * @param sourceOrTargetName
	 * @param status
	 * @param enforceStartDate
	 * @param enforceEndDate
	 * @param taskType
	 * @param onSortColumn
	 * @param onOrderColumn
	 * @return
	 */

	public PageInfo<TaskBranch> getTaskBranchPageSort(String taskName, String sourceOrTargetName,String status, String enforceStartDate,
													  String enforceEndDate, String sOrt, String taskType, String onSortColumn, String onOrderColumn, String orgName) {
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();

		List<TaskBranch> taskBranchList = taskMapper.getTaskBranchPageSort(taskName,sourceOrTargetName,status,enforceStartDate,
				enforceEndDate,sOrt, taskType,onSortColumn,onOrderColumn, orgName);
		PageInfo<TaskBranch> taskBranchpi = new PageInfo<TaskBranch>(taskBranchList);

		return taskBranchpi;

	}

	/**
	 *查询各分行任务信息
	 * @param taskName
	 * @param sourceOrTargetName
	 * @param status
	 * @param enforceStartDate
	 * @param enforceEndDate
	 * @param sOrt
	 * @param taskType
	 * @param onSortColumn
	 * @param onOrderColumn
	 * @return
	 */
	public PageInfo<TaskBean> getTaskPageSortByBranch(String taskName,String sourceOrTargetName,
										  String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String onSortColumn,String onOrderColumn) {

		if(sOrt.equals("source")){
			sOrt = "SOURCE_ID";//源
		}
		if(sOrt.equals("target")){
			sOrt = "TARGET_ID";//目标
		}
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();

		List<Task> taskList = taskMapper.getTaskPageSortByBranch(taskName,sourceOrTargetName,status,enforceStartDate,
				enforceEndDate,sOrt,taskType,onSortColumn,onOrderColumn);
		PageInfo<Task> pi = new PageInfo<Task>(taskList);
		List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		for(Task task:taskList){
			TaskBean taskBean = new TaskBean();
			taskBean.setId(task.getId());
			taskBean.setTaskNo(task.getTaskNo());
			taskBean.setTaskName(task.getTaskName());
			taskBean.setCreationDate(task.getCreationDate());
			taskBean.setScanTaskId(task.getScanTaskId());
			taskBean.setTemplateId(task.getTemplateId());
			//taskBean.setscan
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(task.getScanTaskId());
			if(null!=scanTask){
				taskBean.setScanTaskName(scanTask.getScanTaskName());
			}
			if(sourceDef!=null){
				taskBean.setSourceName(sourceDef.getName());
				taskBean.setDataBase(sourceDef.getDataBase());
				taskBean.setSourceType(sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			if(targetDef!=null){
				taskBean.setTargetName(targetDef.getName());
				taskBean.setTargetType(targetDef.getDataBase());
			}
			taskBean.setSourceId(task.getSourceId());
			taskBean.setRebuildTarget(task.getRebuildTarget());
			taskBean.setTargetId(task.getTargetId());
			taskBean.setStartDate(task.getStartDate());
			taskBean.setEndDate(task.getEndDate());
			taskBean.setTimeDiffent(task.getTimeDiffent());
			taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			Map<String, String> statusMap = DictUtil.dicMap.get("taskStatus");
			if (statusMap.containsKey(task.getStatus().toString())) {
				taskBean.setStatusBranch(statusMap.get(task.getStatus().toString()));
			}
			taskBean.setStatus(task.getStatus());
			Map<String, String> typeMap = DictUtil.dicMap.get("taskType");
			if (typeMap.containsKey(task.getTaskType())) {
				taskBean.setTaskTypeBranch(typeMap.get(task.getTaskType()));
			}else {
				taskBean.setTaskTypeBranch(task.getTaskType());
			}
			taskBean.setTaskType(task.getTaskType());
			taskBean.setExecuteType(task.getExecuteType().toString());
			taskBean.setExecuteWay(task.getExecuteWay().toString());
			taskBean.setThreadCount(task.getThreadCount().toString());
			taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			taskBean.setPretreatmentLock(task.getPretreatmentLock());
			//taskBean.setDataBase(sourceDef.getDataBase());
			taskBean.setIsSysCount(task.getIsSysCount());
			taskBean.setSkipDirtyData(task.getSkipDirtyData());
			taskBean.setSkipTmptab(task.getSkipTmptab());
			taskBean.setDropTmp(task.getDropTmp());
			taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			taskBean.setDescription(task.getDescription());
			taskBean.setAttribute1(task.getAttribute1());
			taskBean.setAttribute2(task.getAttribute2());
			taskBean.setAttribute3(task.getAttribute3());
			taskBean.setAttribute4(task.getAttribute4());
			taskBean.setAttribute5(task.getAttribute5());
			taskBean.setAttribute6(task.getAttribute6());
			taskBean.setAttribute7(task.getAttribute7());
			taskBean.setAttribute8(task.getAttribute8());
			taskBean.setAttribute9(task.getAttribute9());
			taskBean.setAttribute10(task.getAttribute10());
			taskBean.setExecuteCondition(task.getExecuteCondition());
			taskBean.setShenheStatus(task.getShenheStatus());
			taskBeanList.add(taskBean);
		}
		PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		taskbeanpi.setTotal(pi.getTotal());

		return taskbeanpi;
	}



}
