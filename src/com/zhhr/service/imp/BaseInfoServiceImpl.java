package com.zhhr.service.imp;


import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.core.utils.Helper;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.core.utils.ConnectionBroker;
import com.github.pagehelper.PageInfo;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.MsTableColumnsTaskMapper;
import com.zhhr.dao.MsTableTaskMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.SourceUserMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ApplyCol;
import com.zhhr.entity.ApplyTable;
import com.zhhr.entity.BaseInfo;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.MsLog;
import com.zhhr.entity.MsTableColumnsTask;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceUser;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.service.BaseInfoService;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ApplyColBean;
import com.zhhr.vo.ApplyTableBean;
import com.zhhr.vo.BaseInfoBean;
import com.zhhr.vo.MsTableColumnTaskBean;
import com.zhhr.vo.MsTableTaskBean;

@Service("baseInfoService")
public class BaseInfoServiceImpl implements BaseInfoService {
	
	private static Logger logger = Logger.getLogger(BaseInfoServiceImpl.class); 
	@Resource
	private BaseInfoMapper baseInfoMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	@Resource
	private ScanTaskMapper scanTaskMapper;
	@Resource
	private TaskMapper taskMapper;
	@Resource
	private ScanTemplateMapper scanTemplateMapper;
	@Resource
	private SourceUserMapper sourceUserMapper;
	@Resource
	private ScanResultsMapper scanResultsMapper;
	@Resource
	private TemplateRelationMapper templateRelationMapper;
	@Resource
	private TableColumnsTaskMapper tableColumnsTaskMapper;
	@Resource
	private TableTaskMapper tableTaskMapper;
//	@Resource
//	private TaskService taskService;
//	@Resource
//	private TaskTabownerRelationMapper taskTabownerRelationMapper;
	@Resource
	private ElementSearchDetailsMapper elementSearchDetailsMapper;
	@Resource
	private MsTableTaskMapper msTableTaskMapper;
	@Resource
	private MsTableColumnsTaskMapper msTableColumnsTaskMapper;
	@Resource
	private ScanTaskTablesMapper scanTaskTablesMapper;
	//基本信息
	private  static String[] ms_b = { 
		"申请工单号",
		"申请工单发起日期",
		"数据下载操作日期",
		"申请原因",
		"数据申请人",
		"数据申请人联系方式",
		"数据申请人所属部门",
		"数据使用人",
		"数据使用人联系方式",
		"数据使用人所属部门",
		"数据使用期限",
		"到期后数据销毁方式",
		"数据所属系统",
		"数据所属系统运维负责人",
		"数据所属系统运维负责人联系方式",
		"数据所属系统运维负责人所属部门",
		"数据所在源服务器地址",
		"数据所在源服务器端口",
		"数据所在源数据库用户",
		"数据所在源数据库类型",
		"数据所在源数据库名称",
		"数据所在源数据库字符集",
		"数据所在源数据库数据分隔符",
		"后处理脚本",
		"下载后数据存放目的完整路径",
		"唯一单号"
	};
	//基本信息
	private  static String[] ms_b_t = { 
			"数据源名称",
			"数据所在源服务器地址",
			"数据所在源服务器端口",
			"数据所在源数据库用户",
			"数据所在源数据库类型",
			"数据所在源数据库名称"
	};
	//表信息
	private  static String[] ms_t = { "完整表名","数据下载范围","数据下载数量","字段名"};
	//表信息
	private  static String[] ms_t_t = { "完整表名","数据下载范围","字段名"};
	//字段信息
	
	/**
	 * 分页查询baseinfo（基本信息）
	 */
	//分页查询排序
	public PageInfo<BaseInfoBean> getImportBaseInfoPage(String condition2,String sort,String order) {
//		if(!enforceStartDate.equals(""))
//			enforceStartDate += " 00:00:00";
//		if(!enforceEndDate.equals(""))
//			enforceEndDate += " 23:59:59";
			
		List<BaseInfo> baseInfoList = baseInfoMapper.getImportBaseInfoPageSort(condition2,sort,order);
		PageInfo<BaseInfo> pi = new PageInfo<BaseInfo>(baseInfoList);
		List<BaseInfoBean> BaseInfoBeanList = new ArrayList<BaseInfoBean>();
		for(BaseInfo baseInfo:baseInfoList){
			BaseInfoBean msBaseInfo = new BaseInfoBean();
			msBaseInfo.setApplyId(baseInfo.getApplyId());
			msBaseInfo.setApplyNo(baseInfo.getApplyNo());
			msBaseInfo.setApplyName(baseInfo.getApplyName());
			msBaseInfo.setApplyDate(baseInfo.getApplyDate());
			msBaseInfo.setReason(baseInfo.getReason());
			msBaseInfo.setApplyUser(baseInfo.getApplyUser());
			msBaseInfo.setApplyTel(baseInfo.getApplyTel());
			msBaseInfo.setApplyDept(baseInfo.getApplyDept());
			msBaseInfo.setDataSys(baseInfo.getDataSys());
			msBaseInfo.setDataSysUser(baseInfo.getDataSysUser());
			msBaseInfo.setDataSysTel(baseInfo.getDataSysTel());
			msBaseInfo.setDataSysDept(baseInfo.getDataSysDept());
			msBaseInfo.setDataSysIp(baseInfo.getDataSysIp());
			msBaseInfo.setDbSid(baseInfo.getDbSid());
			msBaseInfo.setDbVendor(baseInfo.getDbVendor());
			msBaseInfo.setDbUser(baseInfo.getDbUser());
//			msBaseInfo.setDbPass(baseInfo.getDbPass());
			msBaseInfo.setInsertTime(baseInfo.getInsertTime());
			msBaseInfo.setUpdateTime(baseInfo.getUpdateTime());
			msBaseInfo.setKbId(baseInfo.getKbId());
			msBaseInfo.setOptUser(baseInfo.getOptUser());
			msBaseInfo.setApplyType(baseInfo.getApplyType());
			msBaseInfo.setDownloadDate(baseInfo.getDownloadDate());
			msBaseInfo.setUsedMan(baseInfo.getUsedMan());
			msBaseInfo.setUsedTel(baseInfo.getUsedTel());
			msBaseInfo.setUsedDept(baseInfo.getUsedDept());
			msBaseInfo.setUsedTime(baseInfo.getUsedTime());
			msBaseInfo.setDestroyType(baseInfo.getDestroyType());
			msBaseInfo.setDownloadUrl(baseInfo.getDownloadUrl());
			msBaseInfo.setBuildConf(baseInfo.getBuildConf());
			msBaseInfo.setDbPort(baseInfo.getDbPort());
			msBaseInfo.setMaskSecurity(baseInfo.getMaskSecurity());
			msBaseInfo.setTargetIp(baseInfo.getTargetIp());
			msBaseInfo.setTargetPort(baseInfo.getTargetPort());
			msBaseInfo.setSeparator(baseInfo.getSeparator());
			msBaseInfo.setCharacter(baseInfo.getCharacter());
			msBaseInfo.setFrequency(baseInfo.getFrequency());
			msBaseInfo.setSourceUrl(baseInfo.getSourceUrl());
			msBaseInfo.setApplyNo2(baseInfo.getApplyNo2());
			msBaseInfo.setStatus(baseInfo.getStatus());
			msBaseInfo.setTargetUser(baseInfo.getTargetUser());
//				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
//				if(sourceDef!=null){
//					taskBean.setSourceName(sourceDef.getName());
//					taskBean.setDataBase(sourceDef.getDataBase());
//				}
//				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
//				if(targetDef!=null){
//					taskBean.setTargetName(targetDef.getName());
//				}
			BaseInfoBeanList.add(msBaseInfo);
		}
		PageInfo<BaseInfoBean> taskbeanpi = new PageInfo<BaseInfoBean>(BaseInfoBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	
	public PageInfo<MsTableTaskBean> getImportMsTableTaskInfoPage(String sourceName,String tableOwner,String tableName) {
//		if(!enforceStartDate.equals(""))
//			enforceStartDate += " 00:00:00";
//		if(!enforceEndDate.equals(""))
//			enforceEndDate += " 23:59:59";
			
		List<MsTableTask> msTableTaskInfoList = msTableTaskMapper.getImportMsTableTaskInfoPageSort(sourceName,tableOwner,tableName);
		PageInfo<MsTableTask> pi = new PageInfo<MsTableTask>(msTableTaskInfoList);
		List<MsTableTaskBean> msTableTaskBeanList = new ArrayList<MsTableTaskBean>();
		for(MsTableTask msTableTask:msTableTaskInfoList){
			MsTableTaskBean msTableTaskInfo = new MsTableTaskBean();
			msTableTaskInfo.setTableId(msTableTask.getTableId());
			msTableTaskInfo.setTableName(msTableTask.getTableName());
			msTableTaskInfo.setTableOwner(msTableTask.getTableOwner());
			msTableTaskInfo.setAttribute1(msTableTask.getAttribute1());
			msTableTaskInfo.setAttribute2(msTableTask.getAttribute2());
			msTableTaskInfo.setExecuteCondition(msTableTask.getExecuteCondition());
			msTableTaskBeanList.add(msTableTaskInfo);
		}
		PageInfo<MsTableTaskBean> taskbeanpi = new PageInfo<MsTableTaskBean>(msTableTaskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	/**
	 * 按ID查找baseinfo（基本信息）
	 */
	public PageInfo<BaseInfoBean> getImportBaseInfo(String applyNo) {
			
			
//			if(!enforceStartDate.equals(""))
//				enforceStartDate += " 00:00:00";
//			if(!enforceEndDate.equals(""))
//				enforceEndDate += " 23:59:59";
//			taskName = taskName.trim();
//			sourceOrTargetName = sourceOrTargetName.trim();
		
		List<BaseInfo> baseInfoList = baseInfoMapper.getImportBaseInfoSort(applyNo);
		PageInfo<BaseInfo> pi = new PageInfo<BaseInfo>(baseInfoList);
		List<BaseInfoBean> BaseInfoBeanList = new ArrayList<BaseInfoBean>();
		for(BaseInfo baseInfo:baseInfoList){
			BaseInfoBean msBaseInfo = new BaseInfoBean();
			msBaseInfo.setApplyId(baseInfo.getApplyId());
			msBaseInfo.setApplyNo(baseInfo.getApplyNo());
			msBaseInfo.setApplyName(baseInfo.getApplyName());
			msBaseInfo.setApplyDate(baseInfo.getApplyDate());
			msBaseInfo.setReason(baseInfo.getReason());
			msBaseInfo.setApplyUser(baseInfo.getApplyUser());
			msBaseInfo.setApplyTel(baseInfo.getApplyTel());
			msBaseInfo.setApplyDept(baseInfo.getApplyDept());
			msBaseInfo.setDataSys(baseInfo.getDataSys());
			msBaseInfo.setDataSysUser(baseInfo.getDataSysUser());
			msBaseInfo.setDataSysTel(baseInfo.getDataSysTel());
			msBaseInfo.setDataSysDept(baseInfo.getDataSysDept());
			msBaseInfo.setDataSysIp(baseInfo.getDataSysIp());
			msBaseInfo.setDbSid(baseInfo.getDbSid());
			msBaseInfo.setDbVendor(baseInfo.getDbVendor());
			msBaseInfo.setDbUser(baseInfo.getDbUser());
//			msBaseInfo.setDbPass(baseInfo.getDbPass());
			msBaseInfo.setInsertTime(baseInfo.getInsertTime());
			msBaseInfo.setUpdateTime(baseInfo.getUpdateTime());
			msBaseInfo.setKbId(baseInfo.getKbId());
			msBaseInfo.setOptUser(baseInfo.getOptUser());
			msBaseInfo.setApplyType(baseInfo.getApplyType());
			msBaseInfo.setDownloadDate(baseInfo.getDownloadDate());
			msBaseInfo.setUsedMan(baseInfo.getUsedMan());
			msBaseInfo.setUsedTel(baseInfo.getUsedTel());
			msBaseInfo.setUsedDept(baseInfo.getUsedDept());
			msBaseInfo.setUsedTime(baseInfo.getUsedTime());
			msBaseInfo.setDestroyType(baseInfo.getDestroyType());
			msBaseInfo.setDownloadUrl(baseInfo.getDownloadUrl());
			msBaseInfo.setBuildConf(baseInfo.getBuildConf());
			msBaseInfo.setDbPort(baseInfo.getDbPort());
			msBaseInfo.setMaskSecurity(baseInfo.getMaskSecurity());
			msBaseInfo.setTargetIp(baseInfo.getTargetIp());
			msBaseInfo.setTargetPort(baseInfo.getTargetPort());
			msBaseInfo.setSeparator(baseInfo.getSeparator());
			msBaseInfo.setCharacter(baseInfo.getCharacter());
			msBaseInfo.setFrequency(baseInfo.getFrequency());
			msBaseInfo.setSourceUrl(baseInfo.getSourceUrl());
			msBaseInfo.setApplyNo2(baseInfo.getApplyNo2());
			msBaseInfo.setStatus(baseInfo.getStatus());
			msBaseInfo.setTargetUser(baseInfo.getTargetUser());
			msBaseInfo.setAbsolutepath(baseInfo.getAbsolutepath());
//				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
//				if(sourceDef!=null){
//					taskBean.setSourceName(sourceDef.getName());
//					taskBean.setDataBase(sourceDef.getDataBase());
//				}
//				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
//				if(targetDef!=null){
//					taskBean.setTargetName(targetDef.getName());
//				}
			BaseInfoBeanList.add(msBaseInfo);
		}
		PageInfo<BaseInfoBean> taskbeanpi = new PageInfo<BaseInfoBean>(BaseInfoBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}		
	
	/**
	 * 按ID查找MsTableTask（基本信息）
	 */
	public PageInfo<MsTableTaskBean> getImportMsTableTask(String tableId) {
			
			
//			if(!enforceStartDate.equals(""))
//				enforceStartDate += " 00:00:00";
//			if(!enforceEndDate.equals(""))
//				enforceEndDate += " 23:59:59";
//			taskName = taskName.trim();
//			sourceOrTargetName = sourceOrTargetName.trim();
		
		List<MsTableTask> msTableTaskList = msTableTaskMapper.getTableTaskByTableId(tableId);
		PageInfo<MsTableTask> pi = new PageInfo<MsTableTask>(msTableTaskList);
		List<MsTableTaskBean> MsTableTaskBeanList = new ArrayList<MsTableTaskBean>();
		for(MsTableTask msTableTask:msTableTaskList){
			MsTableTaskBean msTableTaskInfo = new MsTableTaskBean();
			msTableTaskInfo.setTableId(msTableTask.getTableId());
			msTableTaskInfo.setTableName(msTableTask.getTableName());
			msTableTaskInfo.setTableOwner(msTableTask.getTableOwner());
			msTableTaskInfo.setAttribute1(msTableTask.getAttribute1());
			msTableTaskInfo.setExecuteCondition(msTableTask.getExecuteCondition());
//				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
//				if(sourceDef!=null){
//					taskBean.setSourceName(sourceDef.getName());
//					taskBean.setDataBase(sourceDef.getDataBase());
//				}
//				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
//				if(targetDef!=null){
//					taskBean.setTargetName(targetDef.getName());
//				}
			MsTableTaskBeanList.add(msTableTaskInfo);
		}
		PageInfo<MsTableTaskBean> taskbeanpi = new PageInfo<MsTableTaskBean>(MsTableTaskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}	
	
	/**
	 * 按ID查找MsTableColumnsTask（基本信息）
	 */
	public PageInfo<MsTableColumnTaskBean> getImportMsTableColumnsTask(String tableId) {
			
			
//			if(!enforceStartDate.equals(""))
//				enforceStartDate += " 00:00:00";
//			if(!enforceEndDate.equals(""))
//				enforceEndDate += " 23:59:59";
//			taskName = taskName.trim();
//			sourceOrTargetName = sourceOrTargetName.trim();
		
		List<MsTableColumnsTask> msTableColumnsTaskList = msTableColumnsTaskMapper.getColumnTask(tableId);
		PageInfo<MsTableColumnsTask> pi = new PageInfo<MsTableColumnsTask>(msTableColumnsTaskList);
		List<MsTableColumnTaskBean> MsTableColumnTaskBeanList = new ArrayList<MsTableColumnTaskBean>();
		for(MsTableColumnsTask msTableColumnsTask:msTableColumnsTaskList){
			MsTableColumnTaskBean msTableColumnTaskInfo = new MsTableColumnTaskBean();
			msTableColumnTaskInfo.setColumnId(msTableColumnsTask.getColumnId());
			msTableColumnTaskInfo.setColumnName(msTableColumnsTask.getColumnName());
			msTableColumnTaskInfo.setAttribute1(msTableColumnsTask.getAttribute1());
//				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
//				if(sourceDef!=null){
//					taskBean.setSourceName(sourceDef.getName());
//					taskBean.setDataBase(sourceDef.getDataBase());
//				}
//				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
//				if(targetDef!=null){
//					taskBean.setTargetName(targetDef.getName());
//				}
			MsTableColumnTaskBeanList.add(msTableColumnTaskInfo);
		}
		PageInfo<MsTableColumnTaskBean> taskbeanpi = new PageInfo<MsTableColumnTaskBean>(MsTableColumnTaskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}	
	/**
	 * 分页查询baseinfo（基本信息）
	 */
	public PageInfo<ApplyTableBean> getImportApplyTablePage(String applyNo){
		
		List<ApplyTable> applyTableList = baseInfoMapper.getImportApplyTablePageSort(applyNo);
		PageInfo<ApplyTable> pi = new PageInfo<ApplyTable>(applyTableList);
		List<ApplyTableBean> ApplyTableBeanList = new ArrayList<ApplyTableBean>();
		for(ApplyTable applyTable:applyTableList){
			ApplyTableBean applyTableBean = new ApplyTableBean();
			applyTableBean.setApplyTableId(applyTable.getId());
			applyTableBean.setTableName(applyTable.getTableName());
			applyTableBean.setTableOwner(applyTable.getTableOwner());
//				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
//				if(sourceDef!=null){
//					taskBean.setSourceName(sourceDef.getName());
//					taskBean.setDataBase(sourceDef.getDataBase());
//				}
//				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
//				if(targetDef!=null){
//					taskBean.setTargetName(targetDef.getName());
//				}
			ApplyTableBeanList.add(applyTableBean);
		}
		PageInfo<ApplyTableBean> taskbeanpi = new PageInfo<ApplyTableBean>(ApplyTableBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	/**
	 * 
	 */
	public PageInfo<ApplyTableBean> getImportApplyTable(String applyNo,String applyTableId){
		
		List<ApplyTable> applyTableList = baseInfoMapper.getImportApplyTableSort(applyNo,applyTableId);
		PageInfo<ApplyTable> pi = new PageInfo<ApplyTable>(applyTableList);
		List<ApplyTableBean> applyTableBeanList = new ArrayList<ApplyTableBean>();
		for(ApplyTable applyTable:applyTableList){
			ApplyTableBean applyTableBean = new ApplyTableBean();
			applyTableBean.setApplyTableId(applyTable.getId());
			applyTableBean.setTableName(applyTable.getTableName());
			applyTableBean.setTableOwner(applyTable.getTableOwner());
			applyTableBean.setApplyId(applyTable.getApplyId());
			applyTableBean.setSaveTime(applyTable.getSaveTime());
			applyTableBean.setDestroyType(applyTable.getDestroyType());
			applyTableBean.setDownloadRange(applyTable.getDownloadRange());
			applyTableBean.setDownloadNum(applyTable.getDownloadNum());
			applyTableBean.setTableRules(applyTable.getTableRules());
			applyTableBean.setColType(applyTable.getColType());
			applyTableBean.setConfigId(applyTable.getConfigId());
//				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
//				if(sourceDef!=null){
//					taskBean.setSourceName(sourceDef.getName());
//					taskBean.setDataBase(sourceDef.getDataBase());
//				}
//				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
//				if(targetDef!=null){
//					taskBean.setTargetName(targetDef.getName());
//				}
			applyTableBeanList.add(applyTableBean);
		}
		PageInfo<ApplyTableBean> taskbeanpi = new PageInfo<ApplyTableBean>(applyTableBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	/**
	 * 需要多次导入表查询
	 */
	public List<ApplyTable> getImportApplyTableByNo(String applyNo){
		
		return baseInfoMapper.getImportApplyTablePageSort(applyNo);
	}
	/**
	 * 
	 */
	public PageInfo<ApplyColBean> getImportApplyColAll(String applyNo,String applyTableId){
		
		List<ApplyCol> applyColList = baseInfoMapper.getImportApplyColAllSort(applyNo,applyTableId);
		PageInfo<ApplyCol> pi = new PageInfo<ApplyCol>(applyColList);
		List<ApplyColBean> applyColBeanList = new ArrayList<ApplyColBean>();
		for(ApplyCol applyCol:applyColList){
			ApplyColBean applyColBean = new ApplyColBean();
			applyColBean.setApplyColId(applyCol.getId());
			applyColBean.setCode(applyCol.getCode());
			applyColBean.setDbCode(applyCol.getDbCode());
			applyColBean.setDisName(applyCol.getDisName());
			applyColBean.setDataType(applyCol.getDataType());
			applyColBean.setIsMask(applyCol.getIsMask());
			applyColBean.setMaskRule(applyCol.getMaskRule());
			applyColBean.setApplyId(applyCol.getApplyId());
			applyColBean.setDataRule(applyCol.getDataRule());
			applyColBean.setTableId(applyCol.getTableId());
//				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
//				if(sourceDef!=null){
//					taskBean.setSourceName(sourceDef.getName());
//					taskBean.setDataBase(sourceDef.getDataBase());
//				}
//				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
//				if(targetDef!=null){
//					taskBean.setTargetName(targetDef.getName());
//				}
			applyColBeanList.add(applyColBean);
		}
		PageInfo<ApplyColBean> taskbeanpi = new PageInfo<ApplyColBean>(applyColBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	
	/**
	 * 检查并导入数据
	 */
	public String[] checkAndImpExcel(MultipartFile uploadfile,Users user){
		String[] elementName = new String[]{"","","","",""};
		elementName[1] = "5";
		String name = uploadfile.getOriginalFilename();
		if(!name.endsWith(".xls") && !name.endsWith(".xlsx")){
			 elementName[1] = "2";
			 return elementName;
		}
		
		Date date = new Date();
		//1)删除7天前记录
		delMsLog(date);
		
		Map<String, List<String[]>> sheetMap = ExcelUtil.readExcelBaseInfo(uploadfile);
		if(sheetMap==null){
			elementName[1] = "2";
			elementName[4] = "请检查参数UPLOAD_FILE_NEWPATH,文件上传服务器位置是否正确！";
		 	return elementName;
		}
		//2)查看是否已经三次失败,如果已经三次,直接返回  	申请工单号: ms_test ,连续3次申请未合规,停止申请一周！
		//3)如果小于三次,ms_log表中记录失败,生成错误日志并下载
		List<Object> returnList = checkExcelInformation(sheetMap,user);
		String[] checkinfo = (String[])returnList.get(0);
		Map<String,Map<String,String>> tableColumn = (Map<String,Map<String,String>>)returnList.get(1);
		elementName[0] = checkinfo[0];
		elementName[1] = checkinfo[1];
		elementName[2] = checkinfo[2];
		elementName[3] = checkinfo[3];
		if("3".equals(checkinfo[1])){//校验通过
			MsLog log = new MsLog();
			log.setId(UUIDUtil.getUUID());
			log.setApplyNo(checkinfo[0]);
			log.setApplyType("2");//2：脱敏
			log.setDelFlag("1");//1：使用 0：删除
			log.setOptDate(date);
			log.setOptUser(user.getUserId());
			try{
				String[] impflags = impExcelInformation(sheetMap,user,tableColumn);
				String impflag =  impflags[0];
				if("false".equals(impflag)){
					elementName[4] = "申请工单号："+checkinfo[0]+",Excel导入失败！"+impflags[1];//5;
					log.setOptFlag("0");//失败
					
				}else{
					elementName[4] = "申请工单号："+checkinfo[0]+",Excel导入成功！"+impflags[1];//5;
					log.setOptFlag("1");//成功
				}
				
			}catch(Exception e){
				e.printStackTrace();
//				logger.error(e);
				elementName[4] = "申请工单号："+checkinfo[0]+",Excel导入失败！";//6;
				log.setOptFlag("0");//失败
			}
			baseInfoMapper.insertMsLog(log);
		}else if("7".equals(checkinfo[1])){//7天内未合规次数超过3次,不处理
			elementName[4] = "申请工单号："+checkinfo[0]+" ,连续3次申请未合规,停止申请一周！";
		}else if("8".equals(checkinfo[1])){//请检查参数MS_LOGFILE_PATH,服务器检查EXCEL内容log日志位置是否正确                     
			elementName[4] = "请检查参数MS_LOGFILE_PATH,服务器检查EXCEL内容log日志位置是否正确！";
		}else{//校验未通过
//			elementName="EXCEL文档中有问题元素个数"+checkinfo[2];
			elementName[4] = "申请工单号："+checkinfo[0]+",Excel校验不通过！";//6;
			MsLog log = new MsLog();
			log.setId(UUIDUtil.getUUID());
			log.setApplyNo(checkinfo[0]);
			log.setApplyType("2");//2：脱敏
			log.setDelFlag("1");//1：使用 0：删除
			log.setOptDate(date);
			log.setOptUser(user.getUserId());
			log.setOptFlag("0");//失败
			baseInfoMapper.insertMsLog(log);
		}
		return elementName;
	}
	/**
	 * 检查并导入数据
	 * String[] checkinfo 校验返回值 
	 * 	checkinfo[1]=3 校验通过；
	 *  checkinfo[1]=4 导入的字段信息有错误；
	 * 	checkinfo[1]=7 导入信息未合规次数过多；
	 * 	checkinfo[1]=8 脱敏导出文件存放路径问题；
	 * 	checkinfo[1]=9 
	 *  checkinfo[1]=10 没有包含所有敏感信息的模板； 
	 *  checkinfo[1]=11 数据源已建立但没有连接成功；
	 *  其他 导入报错
	 * String[] elementName 页面返回值及提示 
	 */
	public String[] checkAndImpMsTableTaskExcel(MultipartFile uploadfile,Users user){
		String[] elementName = new String[]{"","","","",""};
		elementName[1] = "5";
		String name = uploadfile.getOriginalFilename();
		if(!name.endsWith(".xls") && !name.endsWith(".xlsx")){
			 elementName[1] = "2";
			 return elementName;
		}
		
		Date date = new Date();
		//1)删除7天前记录
//		delMsLog(date);
		Map<String, List<String[]>> sheetMap = ExcelUtil.readExcelBaseInfo(uploadfile);
		if(sheetMap==null){
			elementName[1] = "2";
			elementName[4] = "请检查参数UPLOAD_FILE_NEWPATH,文件上传服务器位置是否正确！";
		 	return elementName;
		}
		//2)ms_log表中记录失败,生成错误日志并下载
		List<Object> returnList = checkMsTableTaskExcelInformation(sheetMap,user);
		String[] checkinfo = (String[])returnList.get(0);
		Map<String,Map<String,String>> tableColumn = (Map<String,Map<String,String>>)returnList.get(1);
		elementName[0] = checkinfo[0];
		elementName[1] = checkinfo[1];
		elementName[2] = checkinfo[2];
		elementName[3] = checkinfo[3];
		if("3".equals(checkinfo[1])){//校验通过
//			MsLog log = new MsLog();
//			log.setId(UUIDUtil.getUUID());
//			log.setApplyNo(checkinfo[0]);
//			log.setApplyType("2");//2：脱敏
//			log.setDelFlag("1");//1：使用 0：删除
//			log.setOptDate(date);
//			log.setOptUser(user.getUserId());
			try{
				String[] impflags = impExcelMsTableTaskInformation(sheetMap,user,tableColumn,(String)returnList.get(2),(ScanTemplate)returnList.get(3));
				//false/true成功/失败标识 
				String impflag =  impflags[0];
				if("false".equals(impflag)){
					elementName[4] = "源数据名称："+checkinfo[0]+",Excel导入失败！"+impflags[1];//5;
//					log.setOptFlag("0");//失败
					
				}else{
					elementName[4] = "源数据名称："+checkinfo[0]+",Excel导入成功！"+impflags[1];//5;
//					log.setOptFlag("1");//成功
				}
				
			}catch(Exception e){
				e.printStackTrace();
//				logger.error(e);
				elementName[4] = "源数据名称："+checkinfo[0]+",Excel导入失败！";//6;
//				log.setOptFlag("0");//失败
			}
//			baseInfoMapper.insertMsLog(log);
		}else if("7".equals(checkinfo[1])){//7天内未合规次数超过3次,不处理
			elementName[4] = "源数据名称："+checkinfo[0]+" ,连续3次申请未合规,停止申请一周！";
		}else if("8".equals(checkinfo[1])){//请检查参数MS_LOGFILE_PATH,服务器检查EXCEL内容log日志位置是否正确                     
			elementName[4] = "请检查参数MS_LOGFILE_PATH,服务器检查EXCEL内容log日志位置是否正确！";
		}else if("10".equals(checkinfo[1])){
			elementName[4] = "没有包含所有导入所需敏感信息的模板";
		}else if("11".equals(checkinfo[1])){
			elementName[4] = "数据源已建立但没有连接成功";
		}else{//校验未通过
//			elementName="EXCEL文档中有问题元素个数"+checkinfo[2];
			elementName[4] = "源数据名称："+checkinfo[0]+",Excel校验不通过！";//6;
//			MsLog log = new MsLog();
//			log.setId(UUIDUtil.getUUID());
//			log.setApplyNo(checkinfo[0]);
//			log.setApplyType("2");//2：脱敏
//			log.setDelFlag("1");//1：使用 0：删除
//			log.setOptDate(date);
//			log.setOptUser(user.getUserId());
//			log.setOptFlag("0");//失败
//			baseInfoMapper.insertMsLog(log);
		}
		return elementName;
	}
	/**
	 * 校验EXCEL信息并生成日志文件
	 * 导入前删除7天前所有日志,失败3次不允许执行导入操作
	 * @param sheetMap
	 * @return
	 */
	private List<Object> checkExcelInformation(Map<String, List<String[]>> sheetMap,Users user){
		
		List<Object> returnList = new ArrayList<Object>();
		Map<String,Map<String,String>> tableColumn = new HashMap<String,Map<String,String>>();
		//无错误为0,有一处错误加1；
		int flagint = 0;
		//源和目标
	 	List<SourceTargetDef> sourceTargetDefList = null;
	 	//扫描模板
	 	List<ScanTemplate> stlist = null;
	 	//返回信息,预先定义,防止中途失败
	 	String[] checkinfo = new String[]{"","4","0",""};
	 	//写入错误日志文件信息
	 	StringBuilder message = new StringBuilder();
	 	//写入错误日志文件信息1
	 	StringBuilder message1 = new StringBuilder();
	 	//写入错误日志文件信息2
	 	StringBuilder message2 = null;
	 	//错误日志文件路径
	 	String logPath = ParamUtil.paramMap.get("MS_LOGFILE_PATH");
	 	//日期格式校验
	 	SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
		format.setLenient(false);
		
	 	if(logPath==null){
	 		checkinfo[1] = "8";
	 		returnList.add(checkinfo);
	 		returnList.add(tableColumn);
		 	return returnList;
	 	}
	 	//路径校验
	 	if(logPath.endsWith("/")){
	 		logPath = logPath+ UUID.randomUUID()+".log";
	 	}else{
	 		logPath = logPath+"/" + UUID.randomUUID()+".log";
	 	}
		try {
			//获取sheet页 (一个sheet页对应一个同一个源的数据)
			Set<String> keySet = sheetMap.keySet();
			Map<String,String> keyMap = new HashMap<String,String>();
			List<String> keyList = new ArrayList<String>();
			for(Iterator<String> iterator = keySet.iterator();iterator.hasNext();){  
				String its = iterator.next();
				keyList.add(its);
			}
			//对sheet页的名字进行排序
//			Set<String> newKeySet = new TreeSet(keySet); 
			//一个excel最少有一个可视工作簿
			//获取sheet页数据
			List<String[]> listStr = null;
			//循环遍历list获取每一行数据
			String templateIp = "";//IP
			String templateSid = "";//SID
			String templatePort = "";//PORT
			String templateUser = "";//USER
			String DBKind = "";//数据库类型
//			int index = 0;
			String[] str = null;
			List<String> msblist = new ArrayList<String>();
			//基本信息跳转map
			Map<String,String> msbMap = new HashMap<String,String>();
			List<String> mstlist = new ArrayList<String>();
			//其他表信息跳转map
			Map<String,String> mstMap = new HashMap<String,String>();
			
			//判断是否有“基本信息工作簿”,如果有,取工作簿信息,如果没有,取第一个工作簿信息
			//每个excel至少有一个可以打开的工作簿
			if(keyList.contains("基本信息")){
				//如果list中包含元素,则删除
				listStr = sheetMap.get("基本信息");
				//日志小标题
				message.append("基本信息："+"\r\n");
				keyMap.put("基本信息","基本信息");
				
			}else{
				//如果list中包含元素,则删除
				listStr = sheetMap.get(keyList.get(0));
				//日志小标题
				message.append(keyList.get(0)+"：\r\n");
				keyMap.put(keyList.get(0),keyList.get(0));
			}
			//基本信息属性数组转list
			for(String s:ms_b){
				msblist.add(s);
			}
			//校验工作簿信息---基本信息
			for(int i=0;i<listStr.size();i++){
//			for(int i=0;i<26;i++){
				str = (String[])listStr.get(i);
				if(str==null||str.length<2){
					continue;
				}
				String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
				String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
				//已通过测试
				msbMap.put(str0, str0);
				if("申请工单号".equals(str0)){
//				if(i==0){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("申请工单号为空！");
						flagint++;
					}else if(!str1.matches("^[\u4E00-\u9FA5A-Za-z0-9_\\.-]+$")){
						message1.append("第 "+(i+1)+"行,第 2 列 ,内容不合规,申请工单号包含特殊字符！"+"\r\n");
						logger.error("申请工单号包含特殊字符！");
						flagint++;
					}else{
						checkinfo[0] = str1;
					}
					continue;
				}else if("申请工单发起日期".equals(str0)){
//				}else if(i==1){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("申请工单发起日期为空！");
						flagint++;
					}else{
						try{
							Date date = format.parse(str1);
						}catch(Exception e){
							message1.append("第 "+(i+1)+"行,第 2 列 ,日期格式不正确！"+"\r\n");
							logger.error("申请工单发起日期为空！");
							flagint++;
						}
					}
//					msBaseInfo.setApplyDate(new Date(str1));
					continue;
				}else if("数据下载操作日期".equals(str0)){
//				}else if(i==2){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据下载操作日期为空！");
						flagint++;
					}else{
						try{
							Date date = format.parse(str1);
						}catch(Exception e){
							message1.append("第 "+(i+1)+"行,第 2 列 ,日期格式不正确！"+"\r\n");
							logger.error("数据下载操作日期为空！");
							flagint++;
						}
					}
//					msBaseInfo.setReason(str1);
					continue;
				}else if("申请原因".equals(str0)){
//				}else if(i==3){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("申请原因为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setApplyUser(str1);
					continue;
				}else if("数据申请人".equals(str0)){
//				}else if(i==4){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据申请人为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setApplyTel(str1);
					continue;
				}else if("数据申请人联系方式".equals(str0)){
//				}else if(i==5){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据申请人联系方式为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setApplyDept(str1);
					continue;
				}else if("数据申请人所属部门".equals(str0)){
//				}else if(i==6){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据申请人所属部门为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDataSys(str1);
					continue;
				}else if("数据使用人".equals(str0)){
//				}else if(i==7){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据使用人为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDataSysUser(str1);
					continue;
				}else if("数据使用人联系方式".equals(str0)){
//				}else if(i==8){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据使用人联系方式为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDataSysTel(str1);
					continue;
				}else if("数据使用人所属部门".equals(str0)){
//				}else if(i==9){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据使用人所属部门为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDataSysDept(str1);
					continue;
				}else if("数据使用期限".equals(str0)){
//				}else if(i==10){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据使用期限为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDataSysIp(str1);
					continue;
				}else if("到期后数据销毁方式".equals(str0)){
//				}else if(i==11){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("到期后数据销毁方式为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDbSid(str1);
					continue;
				}else if("数据所属系统".equals(str0)){
//				}else if(i==12){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所属系统为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDbSid(str1);
					continue;
				}else if("数据所属系统运维负责人".equals(str0)){
//				}else if(i==13){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所属系统运维负责人为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDbVendor(str1);
					continue;
				}else if("数据所属系统运维负责人联系方式".equals(str0)){
//				}else if(i==14){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所属系统运维负责人联系方式为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDbUser(str1);
					continue;
				}else if("数据所属系统运维负责人所属部门".equals(str0)){
//				}else if(i==15){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所属系统运维负责人所属部门为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDownloadDate(new Date(str1));
					continue;
				}else if("数据所在源服务器地址".equals(str0)){
//				}else if(i==16){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源服务器地址为空！");
						flagint++;
					}else{
						templateIp = str1;
					}
//					msBaseInfo.setUsedMan(str1);
					continue;
				}else if("数据所在源服务器端口".equals(str0)){
//				}else if(i==17){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源服务器端口为空！");
						flagint++;
					}else{
						templatePort = str1;
					}
//					msBaseInfo.setUsedTel(str1);
					continue;
				}else if("数据所在源数据库用户".equals(str0)){
//				}else if(i==18){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源数据库用户为空！");
						flagint++;
					}else{
						templateUser = str1;
					}
//					msBaseInfo.setUsedDept(str1);
					continue;
				}else if("数据所在源数据库类型".equals(str0)){
//				}else if(i==19){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源数据库类型为空！");
						flagint++;
					}else if(!"ORACLE".equals(str1)&&!"MYSQL".equals(str1)&&!"DB2".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,内容不合规,数据库类型不正确！"+"\r\n");
						logger.error("数据所在源数据库类型内容不合规！");
						flagint++;
					}else{
						DBKind = str1;
					}
//					msBaseInfo.setUsedTime(str1);
					continue;
				}else if("数据所在源数据库名称".equals(str0)){
//				}else if(i==20){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源数据库名称为空！");
						flagint++;
					}else{
						templateSid = str1;
					}
//					msBaseInfo.setDestroyType(str1);
					continue;
				}else if("数据所在源数据库字符集".equals(str0)){
//				}else if(i==21){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源数据库字符集为空！");
						flagint++;
					}else{
						if(!"utf8".equals(str1)&&!"GBK".equals(str1)&&!"UTF8".equals(str1)&&!"gbk".equals(str1)){
							message1.append("第 "+(i+1)+"行,第 2 列 ,数据所在源数据库字符集不正确！！"+"\r\n");
							logger.error("数据所在源数据库字符集不正确！");
							flagint++;
						}
					}
//					msBaseInfo.setDownloadUrl(str1);
					continue;
				}else if("数据所在源数据库数据分隔符".equals(str0)){
//				}else if(i==22){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源数据库数据分隔符为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setDbPort(str1);
					continue;
				}else if("后处理脚本".equals(str0)){
//				}else if(i==23){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("后处理脚本为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setSeparator(str1);
					continue;
				}else if("下载后数据存放目的完整路径".equals(str0)){
//				}else if(i==24){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("下载后数据存放目的完整路径为空！");
						flagint++;
					}else{
						str1.replace("\\", "/");
						if(!str1.endsWith("/")){
							str1 = str1 + "/";
						}
						File file = new File(str1.toString());//校验路径是否存在
				        if (!file.exists()) {  
				        	try {    
				        		file.mkdirs();   
				        		if(!file.exists()){
				        			message1.append("第 "+(i+1)+"行,第 2 列 ,路径不存在且创建失败！"+"\r\n");
						        	logger.error("下载路径不存在且无法创建！");
						        	flagint++;
				        		}
				        		str[1] = str1;
				            } catch (Exception e) {    
				        		// TODO Auto-generated catch block    
				            	message1.append("第 "+(i+1)+"行,第 2 列 ,路径不存在且创建失败！"+"\r\n");
					        	logger.error("下载路径不存在且无法创建！");
					        	flagint++;
				            } 				        	
				        }else{
				        	str[1] = str1;
				        }
					}
//					msBaseInfo.setCharacter(str1);
					continue;
				}else if("唯一单号".equals(str0)){
//				}else if(i==25){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("唯一单号为空！");
						flagint++;
					}else{
						
					}
//					msBaseInfo.setApplyNo2(str1);
					continue;
				}
			}
			//EXCEL中是否缺少元素
			for(int j=0;j<msblist.size();j++){
				if(msbMap.get(msblist.get(j))==null){
					message.append("excel列名  ["+msblist.get(j)+"]不存在"+"\r\n");
					logger.error("EXCEL中缺少此元素"+msblist.get(j));
					flagint++;
				}
			}
			//汇总字段为空信息
			message.append(message1.toString());
			//判断是否存在数据源信息
			sourceTargetDefList = 
						sourceTargetDefMapper.selectByIpDatabasePortUser(templateIp,templateSid,
								templatePort,templateUser,user.getUserId());
			SourceTargetDef sourceDef = null;
			Connection sourceConn = null;
			Helper helper = new Helper();
			Statement stmt = null;
			String sql = null;//获取分析表SQL
			String runsql = null;//获取分析表SQL
			String sql_column = null;
			String runsql_column = null;
			ResultSet rs_table = null;
			ResultSet rs_column = null;
			String tableOwner = null;
			String tableName = null;
			Map<String,String> columnMap = null;
			
			boolean connectflag = false;//数据库连接是否正常,默认为不正常
			if(sourceTargetDefList.size()==0){
				message.append("没有找到该申请单对应的用户名、密码 ！"+"\r\n");
				logger.error("无此数据源信息");
				flagint++;
				message.append("不能连接数据库,请检查数据所在源服务器地址、数据所在源数据库实例、数据所在源数据库、用户名、密码是否正确 ！"+"\r\n");
			}else{//多个满足条件的源库连接配置,如果有一个能建立连接,则成功！
				for(int i=0;i<sourceTargetDefList.size();i++){
					try{
						sourceDef = sourceTargetDefList.get(i);
						sourceConn = getDbConnection(sourceDef.getSourceTargetId());
						stmt = sourceConn.createStatement();
						logger.info("数据源["+(sourceTargetDefList.get(i)).getName()+"]已建立并且连接成功");
						
						if("ORACLE".equals(DBKind)){
							//获取分析表SQL
							sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
							sql = sql + " AND TABLE_NAME = '$TABLENAME' ";
							sql_column = "select a.column_id,a.column_name,a.data_type,a.data_length,a.nullable,b.column_name pk_column from  ( select  COLUMN_ID,COLUMN_NAME,DATA_TYPE,DATA_LENGTH,NULLABLE from all_tab_columns where OWNER='$OWNER' and TABLE_NAME='$TABLENAME'order by COLUMN_ID asc ) a left join( select column_name from all_cons_columns where OWNER='$OWNER' and TABLE_NAME='$TABLENAME' and constraint_name in( select constraint_name from all_constraints where OWNER='$OWNER'  and TABLE_NAME='$TABLENAME' and constraint_type ='P') ) b on a.COLUMN_NAME=b.column_name ";
							
						}else if("MYSQL".equals(DBKind)){
							//获取分析表SQL
							sql = helper.getSqlByActivityKey((sourceDef.getDataBase()).toUpperCase(),"GET_TABLES_ANALYZED");
							sql = sql + " AND TABLE_NAME = '$TABLENAME' ";
							sql_column = helper.getSqlByActivityKey((sourceDef.getDataBase()).toUpperCase(),"GET_TABLE_COLUMNS_MSG");
						}else if("DB2".equals(DBKind)){
							//获取分析表SQL
							sql = helper.getSqlByActivityKey((sourceDef.getDataBase()).toUpperCase(),"GET_TABLES_ANALYZED");
							sql = sql + " AND tabname = '$TABLENAME' ";
							sql_column = helper.getSqlByActivityKey((sourceDef.getDataBase()).toUpperCase(),"GET_TABLE_COLUMNS_MSG");
						}
						connectflag = true;
						break;
					}catch(Exception e1){
						logger.error("数据源["+(sourceTargetDefList.get(i)).getName()+"]已建立但无法连接成功");
						//判断是否能连接源数据库
						message.append("不能连接数据库,请检查数据所在源服务器地址、数据所在源数据库实例、数据所在源数据库、用户名、密码是否正确 ！"+"\r\n");
					}finally{
						if(null!=stmt){
							stmt.close();
						}
						if(null!=sourceConn){
							sourceConn.close();
						}
					}
				}
				if(!connectflag){
					//判断是否能连接源数据库
					message.append("不能连接数据库,请检查数据所在源服务器地址、数据所在源数据库实例、数据所在源数据库、用户名、密码是否正确 ！"+"\r\n");
				}
			}
//			else if(stlist.size()>1){
//				logger.error("可选择模板过多！");
//				flagint++;
//			}
			//除基本信息工作簿外,是否还有表信息工作簿
			if(keyList.size()==0&&keyMap.get("基本信息")!=null){
				message.append("EXCEL内容不合规,无表信息工作簿"+"\r\n");
			}else{
				//数据库连接正常
				if(connectflag){
					//敏感信息map
					Map<String,String> esdbMap = new LinkedHashMap<String,String>();
					
//					List<ElementSearchDetails> esdbList = elementSearchDetailsMapper.getRegexparaPage();
					//1）获取所有算法类型map
					esdbMap = getvalueMapByParentCode();
//					List<Map<String,String>> esdbList = getlistByParentCode("mathtype");
//					for(int m=0;m<esdbList.size();m++){
//						Map<String,String> esdbone = esdbList.get(m);
//						esdbMap.put(esdbone.getElementName(), esdbone.getElementId());
//					}
					//表信息属性数组转list
					for(String s:ms_t){
						mstlist.add(s);
					}
					//2）验证每张导入表信息中敏感字段信息是否合规
					for(int i=0;i<keyList.size();i++){
						//查询到的表个数
						int rs_table_num = 0;
						
						int keysize = 0;
						//如果Map中包含元素,则跳过
						if(keyMap.get(keyList.get(i))!=null){
							continue;
						}
						listStr = sheetMap.get(keyList.get(i));
						
						//日志小标题
						message.append(keyList.get(i)+"：\r\n");
						keyMap.put(keyList.get(i),keyList.get(i));
						//写入错误日志文件信息2
					 	message2 = new StringBuilder();
					 	//空工作簿处理
						if(listStr==null||listStr.size()==0){
							message2.append("工作簿"+keyList.get(i)+"不能为空！"+"\r\n");
							logger.error("工作簿"+keyList.get(i)+"为空！");
							flagint++;
						}
						//校验工作簿信息---表信息
						for(int j=0;j<listStr.size();j++){
							
							//表工作簿所有数据
							str = (String[])listStr.get(j);
							if(str==null||str.length<2){
								continue;
							}
							String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
							String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
							
							//数组中去除完整表名字段名
							mstMap.put(str0,str0);
							if("完整表名".equals(str0)){
								//保留其中靠下的字段行数
								if(keysize<j){
									keysize=j;
								}
								if(str1==null||"".equals(str1)){
									message2.append("第 "+(j+1)+"行,第 2 列 ,不能为空！"+"\r\n");
									logger.error("完整表名为空！");
									flagint++;
								}else{
									String[] ns = str1.split("\\.");
									if(ns==null||ns.length!=2){
										message2.append("第 "+(j+1)+"行,第 2 列 ,内容不合规,完整表名非【用户】.【表名】格式！"+"\r\n");
										logger.error("完整表名非【用户】.【表名】格式！");
										flagint++;
									}else{
										tableOwner = ns[0];
										tableName = ns[1];
										
										try{
											sourceConn = getDbConnection(sourceDef.getSourceTargetId());
											stmt = sourceConn.createStatement();
											runsql = sql.replace("$OWNER", tableOwner);
											runsql = runsql.replace("$TABLENAME", tableName);
											rs_table = stmt.executeQuery(runsql);
											
											//判断是否存在表
											rs_table_num = 0;
											while (rs_table.next()) {
												rs_table_num++;
												runsql_column = sql_column.replace("$OWNER", tableOwner).replace("$TABLENAME", tableName);
											}
											//获取所有字段
//											columnMap.clear();
											columnMap = new HashMap<String,String>();
											//判断是否存在表，表名是否正确
											if(rs_table_num==0){
												message2.append("第 "+(j+1)+"行,第 2 列 ,内容不合规,用户或表不存在！"+"\r\n");
												logger.error("用户名或表名不合规！");
												flagint++;
											}else{
												rs_column = stmt.executeQuery(runsql_column);
												
												while(rs_column.next()){
													columnMap.put(rs_column.getString("COLUMN_NAME"), (rs_column.getString("COLUMN_NAME")).toUpperCase());
												}
												//表中字段
												tableColumn.put(tableOwner+"."+tableName, columnMap);
											}
										}catch(Exception e){
											message2.append("第 "+(j+1)+"行,第 2 列 ,内容不合规,用户或表不存在！"+"\r\n");
											logger.error("用户名或表名不合规！");
											logger.error(e);
											flagint++;
										}finally{
											if(null!=rs_table){
												rs_table.close();   
											}
											if(null!=rs_column){
												rs_column.close();
											}
											if(null!=stmt){
												stmt.close();
											}
											if(null!=sourceConn){
												sourceConn.close();
											}
										}
									}
								}
								continue;
							}else if("数据下载范围".equals(str0)){
								//保留其中靠下的字段行数
								if(keysize<j){
									keysize=j;
								}
								if(str1==null||"".equals(str1)){
									message2.append("第 "+(j+1)+"行,第 2 列 ,不能为空！"+"\r\n");
									logger.error("数据下载范围为空！");
									flagint++;
								}else{
									
								}
//								msBaseInfo.setApplyDate(new Date(str1));
								continue;
							}else if("数据下载数量".equals(str0)){
								
								//保留其中靠下的字段行数
								if(keysize<j){
									keysize=j;
								}
								if(str1==null||"".equals(str1)){
									message2.append("第 "+(j+1)+"行,第 2 列 ,不能为空！"+"\r\n");
									logger.error("数据下载数量为空！");
									flagint++;
								}else{
									
								}
//								msBaseInfo.setReason(str1);
								continue;
							}else if("字段名".equals(str0)){
								//保留其中靠下的字段行数
								if(keysize<j){
									keysize=j;
								}
								mstMap.put(str0,str0);
								continue;
							}else{
							}
						}
						//EXCEL中是否缺少元素
						for(int j=0;j<mstlist.size();j++){
							if(mstMap.get(mstlist.get(j))==null){
								message.append("第 "+(j+1)+"行,第 1 列 ,不能为空！"+"\r\n");
								logger.error("EXCEL中缺少此元素"+mstlist.get(j));
								flagint++;
							}
						}
						if(message2!=null){
							message.append(message2.toString());
						}
						//表存在
						if(rs_table_num!=0){
							//单表敏感类型数
							int maskNum = 0;
							//校验表的字段信息
							for(keysize++;keysize<listStr.size();keysize++){
								//表工作簿所有数据
								str = (String[])listStr.get(keysize);
								//敏感类型
								String str3 = null;
								if(str==null||str.length==0){
									continue;
								}else if(str.length>0&&str.length<3){
									message.append("第 "+(keysize+1)+"行,字段相关信息过少,请补充缺失信息！"+"\r\n");
									logger.error("第 "+(keysize+1)+"行,字段信相关息过少,请补充缺失信息！");
									flagint++;
									continue;
								}else if(str.length>3){
									str3 = (str[3] == null || "".equals(str[3].trim())) ? str[3] : str[3].trim();
								}
								//字段名
								String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
								//字段中文名
								String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
								//字段类型
								String str2 = (str[2] == null || "".equals(str[2].trim())) ? str[2] : str[2].trim();
								
								//字段名重复----不校验
//								if(((str0==null||"".equals(str0.trim()))&&(str0==null||"".equals(str0.trim())))||mstMap.get(str0)!=null){
//									continue;
//								}
								//整行为空
								if((str0==null||"".equals(str0.trim()))&&(str1==null||"".equals(str1.trim()))&&(str2==null||"".equals(str2.trim()))&&(str3==null||"".equals(str3.trim()))){
									continue;
								}else{//非空行
									//第1列为空,并且2、3列不为空
									if(str0==null||"".equals(str0.trim())){
										message.append("第 "+(keysize+1)+"行,第 1 列 ,不能为空！"+"\r\n");
										logger.error("第 "+(keysize+1)+"行,第 1 列 ,不能为空！");
										flagint++;
									}else{
//										String key = "";  
										String value = (str0.trim()).toUpperCase();
										int samenum = 0;
										for (Map.Entry<String, String> entry : columnMap.entrySet()) {  
											if(value.equals(entry.getValue())){  
//												key=entry.getKey();  
												samenum++;
											}  
										} 
										if(samenum==0){
											message.append("第 "+(keysize+1)+"行,第 1 列 ,数据表中无此列名！"+"\r\n");
											logger.error("第 "+(keysize+1)+"行,第 1 列 ,数据表中无此列名！");
											flagint++;
										}else if(samenum>1){
											message.append("第 "+(keysize+1)+"行,第 1 列 ,数据表中有相同字母,不同大小写的列名！"+"\r\n");
											logger.error("第 "+(keysize+1)+"行,第 1 列 ,数据表中有相同字母,不同大小写的列名！");
											flagint++;
										}
									}
									//第2列为空,并且1、3列不为空
									if(str1==null||"".equals(str1.trim())){
										message.append("第 "+(keysize+1)+"行,第 2 列 ,不能为空！"+"\r\n");
										logger.error("第 "+(keysize+1)+"行,第 2列 ,不能为空！");
										flagint++;
									}
									//第3列为空,并且2、1列不为空
									if(str2==null||"".equals(str2.trim())){
										message.append("第 "+(keysize+1)+"行,第 3 列 ,不能为空！"+"\r\n");
										logger.error("第 "+(keysize+1)+"行,第 3列 ,不能为空！");
										flagint++;
									}
									//第1、2、3列不为空,第4列不合规
									if(str3!=null&&!"".equals(str3.trim())){
										if(esdbMap.get(str3)==null){
											message.append("第 "+(keysize+1)+"行,第 4 列 ,内容不合规,系统中无此敏感信息名称！"+"\r\n");
											logger.error("第 "+(keysize+1)+"行,第 4 列 ,内容不合规,系统中无此敏感信息名称！");
											flagint++;
										}else{//内容合规
											maskNum++;
										}
									}
								}
							}
							//统计是否有脱敏字段
//							if(maskNum==0){
//								message.append("内容不合规,第4列全为空,没有脱敏字段！"+"\r\n");
//								logger.error("内容不合规,第4列全为空,没有脱敏字段！");
//								flagint++;
//							}
							
						}
					}
				}
			}
			
		} catch(Exception e){
			e.printStackTrace();
			logger.error(e);
			checkinfo[1] = "9";
			flagint++;
		} finally {
			try{
				//7天内未合规次数
				int il = getLogList(checkinfo[0]);
				if(il>2){
					checkinfo[1] = "7";
					returnList.add(checkinfo);
			 		returnList.add(tableColumn);
					return returnList;
				}else{
					if(flagint>0){
						checkinfo[1] = "4";
						checkinfo[2] = String.valueOf(flagint);
						checkinfo[3] = logPath;
						writeTxtFile(message,logPath);
						returnList.add(checkinfo);
				 		returnList.add(tableColumn);
						return returnList;
					}else{
						if("9".equals(checkinfo[1])){
							returnList.add(checkinfo);
					 		returnList.add(tableColumn);
							return returnList;
						}else{
							checkinfo[1] = "3";
							checkinfo[2] = "0";
							returnList.add(checkinfo);
					 		returnList.add(tableColumn);
							return returnList;
						}
						
					}
				}
			}catch(Exception e){
				logger.error(e);
			}
		}
		return returnList;
	}
	/**
	 * 校验EXCEL信息并生成日志文件
	 * @param sheetMap
	 * @param user
	 * @return
	 */
	private List<Object> checkMsTableTaskExcelInformation(Map<String, List<String[]>> sheetMap,Users user){
		List<Object> returnList = new ArrayList<Object>();
		Map<String,Map<String,String>> tableColumn = new HashMap<String,Map<String,String>>();
		//无错误为0,有一处错误加1；
		int flagint = 0;
		//源和目标
	 	List<SourceTargetDef> sourceTargetDefList = null;
	 	//源
	 	SourceTargetDef sourceDef = null;
	 	//扫描模板
//	 	List<ScanTemplate> stlist = null;
	 	//返回信息,预先定义,防止中途失败
	 	String[] checkinfo = new String[]{"","4","0","",""};
	 	//写入错误日志文件信息
	 	StringBuilder message = new StringBuilder();
	 	//写入错误日志文件信息1
	 	StringBuilder message1 = new StringBuilder();
	 	//写入错误日志文件信息2
	 	StringBuilder message2 = null;
	 	//错误日志文件路径
	 	String logPath = ParamUtil.paramMap.get("MS_LOGFILE_PATH");
	 	//日期格式校验
	 	SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
	 	//模板实例
	 	ScanTemplate stl = null;
		format.setLenient(false);
		
	 	if(logPath==null){
	 		checkinfo[1] = "8";
	 		returnList.add(checkinfo);
	 		returnList.add(tableColumn);
		 	return returnList;
	 	}
	 	//路径校验
	 	if(logPath.endsWith("/")){
	 		logPath = logPath+ UUID.randomUUID()+".log";
	 	}else{
	 		logPath = logPath+"/" + UUID.randomUUID()+".log";
	 	}
		try {
			//获取sheet页 (一个sheet页对应一个同一个源的数据)
			Set<String> keySet = sheetMap.keySet();
			Map<String,String> keyMap = new HashMap<String,String>();
			List<String> keyList = new ArrayList<String>();
			for(Iterator<String> iterator = keySet.iterator();iterator.hasNext();){  
				String its = iterator.next();
				keyList.add(its);
			}
			//对sheet页的名字进行排序
//			Set<String> newKeySet = new TreeSet(keySet); 
			//一个excel最少有一个可视工作簿
			//获取sheet页数据
			List<String[]> listStr = null;
			//循环遍历list获取每一行数据
			String templateIp = "";//IP
			String templateSid = "";//SID
			String templatePort = "";//PORT
			String templateUser = "";//USER
//			String templateEncryptUser = "";//USER
			String DBKind = "";//数据库类型
//			int index = 0;
			String[] str = null;
			List<String> msblist = new ArrayList<String>();
			//基本信息跳转map
			Map<String,String> msbMap = new HashMap<String,String>();
			List<String> mstlist = new ArrayList<String>();
			//其他表信息跳转map
			Map<String,String> mstMap = new HashMap<String,String>();
			
			//判断是否有“基本信息工作簿”,如果有,取工作簿信息,如果没有,取第一个工作簿信息
			//每个excel至少有一个可以打开的工作簿
			if(keyList.contains("基本信息")){
				//如果list中包含元素,则删除
				listStr = sheetMap.get("基本信息");
				//日志小标题
				message.append("基本信息："+"\r\n");
				keyMap.put("基本信息","基本信息");
				
			}else{
				//如果list中包含元素,则删除
				listStr = sheetMap.get(keyList.get(0));
				//日志小标题
				message.append(keyList.get(0)+"：\r\n");
				keyMap.put(keyList.get(0),keyList.get(0));
			}
			//基本信息属性数组转list
			for(String s:ms_b_t){
				msblist.add(s);
			}
			//校验工作簿信息---基本信息
			for(int i=0;i<listStr.size();i++){
//			for(int i=0;i<26;i++){
				str = (String[])listStr.get(i);
				if(str==null||str.length<2){
					continue;
				}
				String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
				String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
				//已通过测试
				msbMap.put(str0, str0);
				if("数据源名称".equals(str0)){
//				if(i==0){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据源名称为空！");
						flagint++;
					}else if(!str1.matches("^[\u4E00-\u9FA5A-Za-z0-9_\\.-]+$")){
						message1.append("第 "+(i+1)+"行,第 2 列 ,内容不合规,数据源名称包含特殊字符！"+"\r\n");
						logger.error("数据源名称包含特殊字符！");
						flagint++;
					}else{
						checkinfo[0] = str1;
					}
					continue;
				}else if("数据所在源服务器地址".equals(str0)){
//				}else if(i==16){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源服务器地址为空！");
						flagint++;
					}else{
						templateIp = str1;
					}
//					msBaseInfo.setUsedMan(str1);
					continue;
				}else if("数据所在源服务器端口".equals(str0)){
//				}else if(i==17){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源服务器端口为空！");
						flagint++;
					}else{
						templatePort = str1;
					}
//					msBaseInfo.setUsedTel(str1);
					continue;
				}else if("数据所在源数据库用户".equals(str0)){
//				}else if(i==18){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源数据库连接用户为空！");
						flagint++;
					}else{
						templateUser = str1;
					}
//					msBaseInfo.setUsedDept(str1);
					continue;
				}else if("数据所在源数据库类型".equals(str0)){
//				}else if(i==19){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源数据库类型为空！");
						flagint++;
					}else if(!"ORACLE".equals(str1)&&!"MYSQL".equals(str1)&&!"DB2".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,内容不合规,数据库类型不正确！"+"\r\n");
						logger.error("数据所在源数据库类型内容不合规！");
						flagint++;
					}else{
						DBKind = str1;
					}
//					msBaseInfo.setUsedTime(str1);
					continue;
				}else if("数据所在源数据库名称".equals(str0)){
//				}else if(i==20){
					if(str1==null||"".equals(str1)){
						message1.append("第 "+(i+1)+"行,第 2 列 ,不能为空！"+"\r\n");
						logger.error("数据所在源数据库名称为空！");
						flagint++;
					}else{
						templateSid = str1;
					}
//					msBaseInfo.setDestroyType(str1);
					continue;
				}
			}
			//EXCEL中是否缺少元素
			for(int j=0;j<msblist.size();j++){
				if(msbMap.get(msblist.get(j))==null){
					message.append("excel列名  ["+msblist.get(j)+"]不存在"+"\r\n");
					logger.error("EXCEL中缺少此元素"+msblist.get(j));
					flagint++;
				}
			}
			//汇总字段为空信息
			message.append(message1.toString());
			//判断是否存在数据源信息
			sourceTargetDefList = 
						sourceTargetDefMapper.selectByNameIpDatabasePortUser(checkinfo[0],templateIp,templateSid,
								templatePort,templateUser,user.getUserId());
			Connection sourceConn = null;
			Helper helper = new Helper();
			Statement stmt = null;
			String sql = null;//获取分析表SQL
			String runsql = null;//获取分析表SQL
			String sql_column = null;
			String runsql_column = null;
			ResultSet rs_table = null;
			ResultSet rs_column = null;
			String tableOwner = null;
			String tableName = null;
			Map<String,String> columnMap = null;
			
			boolean connectflag = false;//数据库连接是否正常,默认为不正常
			if(sourceTargetDefList.size()==0){
				message.append("没有找到对应的数据源 ！"+"\r\n");
				logger.error("无此数据源信息");
				flagint++;
				message.append("不能连接数据库,请检查数据源名称、数据所在源服务器地址、数据所在源数据库实例、数据所在源数据库、用户名、密码是否正确 ！"+"\r\n");
			}else{//多个满足条件的源库连接配置,如果有一个能建立连接,则成功！
				
				for(int i=0;i<sourceTargetDefList.size();i++){
					try{
						sourceDef = sourceTargetDefList.get(i);
						sourceConn = getDbConnection(sourceDef.getSourceTargetId());
						stmt = sourceConn.createStatement();
						logger.info("数据源["+(sourceTargetDefList.get(i)).getName()+"]已建立并且连接成功");
						
						if("ORACLE".equals(DBKind)){
							//获取分析表SQL
							sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
							sql = sql + " AND TABLE_NAME = '$TABLENAME' ";
							sql_column = "select a.column_id,a.column_name,a.data_type,a.data_length,a.nullable,b.column_name pk_column from  ( select  COLUMN_ID,COLUMN_NAME,DATA_TYPE,DATA_LENGTH,NULLABLE from all_tab_columns where OWNER='$OWNER' and TABLE_NAME='$TABLENAME'order by COLUMN_ID asc ) a left join( select column_name from all_cons_columns where OWNER='$OWNER' and TABLE_NAME='$TABLENAME' and constraint_name in( select constraint_name from all_constraints where OWNER='$OWNER'  and TABLE_NAME='$TABLENAME' and constraint_type ='P') ) b on a.COLUMN_NAME=b.column_name ";
							
						}else if("MYSQL".equals(DBKind)){
							//获取分析表SQL
							sql = helper.getSqlByActivityKey((sourceDef.getDataBase()).toUpperCase(),"GET_TABLES_ANALYZED");
							sql = sql + " AND TABLE_NAME = '$TABLENAME' ";
							sql_column = helper.getSqlByActivityKey((sourceDef.getDataBase()).toUpperCase(),"GET_TABLE_COLUMNS_MSG");
						}else if("DB2".equals(DBKind)){
							//获取分析表SQL
							sql = helper.getSqlByActivityKey((sourceDef.getDataBase()).toUpperCase(),"GET_TABLES_ANALYZED");
							sql = sql + " AND tabname = '$TABLENAME' ";
							sql_column = helper.getSqlByActivityKey((sourceDef.getDataBase()).toUpperCase(),"GET_TABLE_COLUMNS_MSG");
						}
						connectflag = true;
						break;
					}catch(Exception e1){
						logger.error("数据源["+(sourceTargetDefList.get(i)).getName()+"]已建立但无法连接成功");
						//判断是否能连接源数据库
						message.append("不能连接数据库,请检查数据源名称、数据所在源服务器地址、数据所在源数据库实例、数据所在源数据库、用户名、密码是否正确 ！"+"\r\n");
					}finally{
						if(null!=stmt){
							stmt.close();
						}
						if(null!=sourceConn){
							sourceConn.close();
						}
					}
				}
				if(!connectflag){
					//判断是否能连接源数据库
					message.append("不能连接数据库,请检查数据源名称、数据所在源服务器地址、数据所在源数据库实例、数据所在源数据库、用户名、密码是否正确 ！"+"\r\n");
					checkinfo[1] = "11";
				}
			}
//			else if(stlist.size()>1){
//				logger.error("可选择模板过多！");
//				flagint++;
//			}
			//除基本信息工作簿外,是否还有表信息工作簿
			if(keyList.size()==0&&keyMap.get("基本信息")!=null){
				message.append("EXCEL内容不合规,无表信息工作簿"+"\r\n");
			}else{
				//数据库连接正常
				if(connectflag){
					//敏感信息map
					Map<String,String> esdbMap = new LinkedHashMap<String,String>();
					//所有信息表中调用的敏感信息
					Map<String, String> maskRuleMap = new HashMap<String, String>();
//					List<ElementSearchDetails> esdbList = elementSearchDetailsMapper.getRegexparaPage();
					//1）获取所有算法类型map
					esdbMap = getvalueMapByParentCode();
//					List<Map<String,String>> esdbList = getlistByParentCode("mathtype");
//					for(int m=0;m<esdbList.size();m++){
//						Map<String,String> esdbone = esdbList.get(m);
//						esdbMap.put(esdbone.getElementName(), esdbone.getElementId());
//					}
					//表信息属性数组转list
					for(String s:ms_t_t){
						mstlist.add(s);
					}
					//2）验证每张导入表信息中敏感字段信息是否合规
					for(int i=0;i<keyList.size();i++){
						//查询到的表个数
						int rs_table_num = 0;
						
						int keysize = 0;
						//如果Map中包含元素,则跳过
						if(keyMap.get(keyList.get(i))!=null){
							continue;
						}
						listStr = sheetMap.get(keyList.get(i));
						
						//日志小标题
						message.append(keyList.get(i)+"：\r\n");
						keyMap.put(keyList.get(i),keyList.get(i));
						//写入错误日志文件信息2
					 	message2 = new StringBuilder();
					 	//空工作簿处理
						if(listStr==null||listStr.size()==0){
							message2.append("工作簿"+keyList.get(i)+"不能为空！"+"\r\n");
							logger.error("工作簿"+keyList.get(i)+"为空！");
							flagint++;
						}
						//校验工作簿信息---表信息
						for(int j=0;j<listStr.size();j++){
							
							//表工作簿所有数据
							str = (String[])listStr.get(j);
							if(str==null||str.length<2){
								continue;
							}
							String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
							String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
							
							//数组中去除完整表名字段名
							mstMap.put(str0,str0);
							if("完整表名".equals(str0)){
								//保留其中靠下的字段行数
								if(keysize<j){
									keysize=j;
								}
								if(str1==null||"".equals(str1)){
									message2.append("第 "+(j+1)+"行,第 2 列 ,不能为空！"+"\r\n");
									logger.error("完整表名为空！");
									flagint++;
								}else{
									String[] ns = str1.split("\\.");
									if(ns==null||ns.length!=2){
										message2.append("第 "+(j+1)+"行,第 2 列 ,内容不合规,完整表名非【用户】.【表名】格式！"+"\r\n");
										logger.error("完整表名非【用户】.【表名】格式！");
										flagint++;
									}else{
										tableOwner = ns[0];
										tableName = ns[1];
										
										try{
											sourceConn = getDbConnection(sourceDef.getSourceTargetId());
											stmt = sourceConn.createStatement();
											runsql = sql.replace("$OWNER", tableOwner);
											runsql = runsql.replace("$TABLENAME", tableName);
											rs_table = stmt.executeQuery(runsql);
											
											//判断是否存在表
											rs_table_num = 0;
											while (rs_table.next()) {
												rs_table_num++;
												runsql_column = sql_column.replace("$OWNER", tableOwner).replace("$TABLENAME", tableName);
											}
											//获取所有字段
//											columnMap.clear();
											columnMap = new HashMap<String,String>();
											//判断是否存在表，表名是否正确
											if(rs_table_num==0){
												message2.append("第 "+(j+1)+"行,第 2 列 ,内容不合规,用户或表不存在！"+"\r\n");
												logger.error("用户名或表名不合规！");
												flagint++;
											}else{
												rs_column = stmt.executeQuery(runsql_column);
												
												while(rs_column.next()){
													columnMap.put(rs_column.getString("COLUMN_NAME"), (rs_column.getString("COLUMN_NAME")).toUpperCase());
												}
												//表中字段
												tableColumn.put(tableOwner+"."+tableName, columnMap);
											}
										}catch(Exception e){
											message2.append("第 "+(j+1)+"行,第 2 列 ,内容不合规,用户或表不存在！"+"\r\n");
											logger.error("用户名或表名不合规！");
											logger.error(e);
											flagint++;
										}finally{
											if(null!=rs_table){
												rs_table.close();   
											}
											if(null!=rs_column){
												rs_column.close();
											}
											if(null!=stmt){
												stmt.close();
											}
											if(null!=sourceConn){
												sourceConn.close();
											}
										}
									}
								}
								continue;
							}else if("数据下载范围".equals(str0)){
								//保留其中靠下的字段行数
								if(keysize<j){
									keysize=j;
								}
								if(str1==null||"".equals(str1)){
									message2.append("第 "+(j+1)+"行,第 2 列 ,不能为空！"+"\r\n");
									logger.error("数据下载范围为空！");
									flagint++;
								}else{
									
								}
//								msBaseInfo.setApplyDate(new Date(str1));
								continue;
							}else if("字段名".equals(str0)){
								//保留其中靠下的字段行数
								if(keysize<j){
									keysize=j;
								}
								mstMap.put(str0,str0);
								continue;
							}else{
							}
						}
						//EXCEL中是否缺少元素
						for(int j=0;j<mstlist.size();j++){
							if(mstMap.get(mstlist.get(j))==null){
								message.append("第 "+(j+1)+"行,第 1 列 ,不能为空！"+"\r\n");
								logger.error("EXCEL中缺少此元素"+mstlist.get(j));
								flagint++;
							}
						}
						if(message2!=null){
							message.append(message2.toString());
						}
						//表存在
						if(rs_table_num!=0){
							//单表敏感类型数
							int maskNum = 0;
							//校验表的字段信息
							for(keysize++;keysize<listStr.size();keysize++){
								//表工作簿所有数据
								str = (String[])listStr.get(keysize);
								//敏感类型
								String str1 = null;
								if(str==null||str.length==0){
									continue;
								}
//								else if(str.length>0&&str.length<3){
//									message.append("第 "+(keysize+1)+"行,字段相关信息过少,请补充缺失信息！"+"\r\n");
//									logger.error("第 "+(keysize+1)+"行,字段信相关息过少,请补充缺失信息！");
//									flagint++;
//									continue;
//								}
								else if(str.length>1){
									str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
								}
								//字段名
								String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
								//字段中文名
//								String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
								//字段类型
//								String str2 = (str[2] == null || "".equals(str[2].trim())) ? str[2] : str[2].trim();
								
								//字段名重复----不校验
//								if(((str0==null||"".equals(str0.trim()))&&(str0==null||"".equals(str0.trim())))||mstMap.get(str0)!=null){
//									continue;
//								}
								//整行为空
								if((str0==null||"".equals(str0.trim()))&&(str1==null||"".equals(str1.trim()))){
									continue;
								}else{//非空行
									//第1列为空,并且2列不为空
									if(str0==null||"".equals(str0.trim())){
										message.append("第 "+(keysize+1)+"行,第 1 列 ,不能为空！"+"\r\n");
										logger.error("第 "+(keysize+1)+"行,第 1 列 ,不能为空！");
										flagint++;
									}else{
//										String key = "";  
										String value = (str0.trim()).toUpperCase();
										int samenum = 0;
										for (Map.Entry<String, String> entry : columnMap.entrySet()) {  
											if(value.equals(entry.getValue())){  
//												key=entry.getKey();  
												samenum++;
											}  
										} 
										if(samenum==0){
											message.append("第 "+(keysize+1)+"行,第 1 列 ,数据表中无此列名！"+"\r\n");
											logger.error("第 "+(keysize+1)+"行,第 1 列 ,数据表中无此列名！");
											flagint++;
										}else if(samenum>1){
											message.append("第 "+(keysize+1)+"行,第 1 列 ,数据表中有相同字母,不同大小写的列名！"+"\r\n");
											logger.error("第 "+(keysize+1)+"行,第 1 列 ,数据表中有相同字母,不同大小写的列名！");
											flagint++;
										}
									}
									//第2列为空,并且1、3列不为空
//									if(str1==null||"".equals(str1.trim())){
//										message.append("第 "+(keysize+1)+"行,第 2 列 ,不能为空！"+"\r\n");
//										logger.error("第 "+(keysize+1)+"行,第 2列 ,不能为空！");
//										flagint++;
//									}
									//第3列为空,并且2、1列不为空
//									if(str2==null||"".equals(str2.trim())){
//										message.append("第 "+(keysize+1)+"行,第 3 列 ,不能为空！"+"\r\n");
//										logger.error("第 "+(keysize+1)+"行,第 3列 ,不能为空！");
//										flagint++;
//									}
									//第1列不为空,第2列不合规
									if(str1!=null&&!"".equals(str1.trim())){
										if(esdbMap.get(str1)==null){
											message.append("第 "+(keysize+1)+"行,第 2 列 ,系统中无此敏感信息名称！"+"\r\n");
											logger.error("第 "+(keysize+1)+"行,第 42列 ,系统中无此敏感信息名称！");
											flagint++;
										}else{//内容合规
											if(maskRuleMap.get(str1)==null){
												maskRuleMap.put(str1, str1);
											}
											maskNum++;
										}
									}
								}
							}
							//统计是否有脱敏字段
//							if(maskNum==0){
//								message.append("内容不合规,第4列全为空,没有脱敏字段！"+"\r\n");
//								logger.error("内容不合规,第4列全为空,没有脱敏字段！");
//								flagint++;
//							}
							
						}
					}
					//获取满足条件模板
					List<ScanTemplate> stList = scanTemplateMapper.getAllTemplate();
					
					
					boolean scanflag = true;//模板是否满足所有敏感信息标识
					if(stList!=null&&stList.size()>0){
						for(int i=0;i<stList.size();i++){
							scanflag = true;//每个模板要重定义
							List<Map<String,String>> valuemap = baseInfoMapper.getElementNameFromTemplateRelation((stList.get(i)).getTemplateId());
							Map<String, String> valuemapnew = new HashMap<String, String>();
							for(int j=0;j<valuemap.size();j++){
								Map<String,String> oneMap = valuemap.get(j);
								valuemapnew.put(oneMap.get("ELEMENT_NAME"), oneMap.get("ELEMENT_NAME"));
							}
							Set<String> maskRuleMapSet = maskRuleMap.keySet();
							for(String s:maskRuleMapSet){
								if(valuemapnew.get(s)==null){
									logger.error("模板["+(stList.get(i)).getTemplateName()+"]包含敏感字段类型不满足导入数据中算法类型需求！");
									scanflag = false;
									break;
								}
							}
							//满足需求的模板既是所需模板
							if(scanflag==true){
								stl = stList.get(i);//满足条件模板
								logger.info("模板["+stl.getTemplateName()+"]包含敏感字段类型满足导入数据中算法类型需求！");
								break;
							}
							//Map newvaluemap = 
						}
						if(scanflag==false){
							logger.error("系统中没有包含所需所有的模板！");
							checkinfo[1] = "10";
//							impflags[1] = "系统中没有包含所需所有的模板！";
							
//							return impflags;
						}
					}else{
						logger.error("没有包含所需所有的模板！");
						checkinfo[1] = "10";
//						impflags[1] = "没有包含所需所有的模板！";
						
//						return impflags;
					}
				}
			}
			
		} catch(Exception e){
			e.printStackTrace();
			logger.error(e);
			checkinfo[1] = "9";
			flagint++;
		} finally {
			try{
				//7天内未合规次数
//				int il = getLogList(checkinfo[0]);
				int il = 0;
				if(il>2){
					checkinfo[1] = "7";
					returnList.add(checkinfo);
			 		returnList.add(tableColumn);
			 		if(sourceDef!=null){
			 			returnList.add(sourceDef.getSourceTargetId());
			 		}
					return returnList;
				}else{
					if(flagint>0){
						checkinfo[1] = "4";
						checkinfo[2] = String.valueOf(flagint);
						checkinfo[3] = logPath;
						writeTxtFile(message,logPath);
						returnList.add(checkinfo);
				 		returnList.add(tableColumn);
				 		if(sourceDef!=null){
				 			returnList.add(sourceDef.getSourceTargetId());
				 		}
						return returnList;
					}else{
						if("11".equals(checkinfo[1])){
							returnList.add(checkinfo);
					 		returnList.add(tableColumn);
					 		if(sourceDef!=null){
					 			returnList.add(sourceDef.getSourceTargetId());
					 		}
							return returnList;
						}else if("10".equals(checkinfo[1])){
							returnList.add(checkinfo);
					 		returnList.add(tableColumn);
					 		if(sourceDef!=null){
					 			returnList.add(sourceDef.getSourceTargetId());
					 		}
							return returnList;
						}else if("9".equals(checkinfo[1])){
							returnList.add(checkinfo);
					 		returnList.add(tableColumn);
					 		if(sourceDef!=null){
					 			returnList.add(sourceDef.getSourceTargetId());
					 		}
							return returnList;
						}else{
							checkinfo[1] = "3";
							checkinfo[2] = "0";
							returnList.add(checkinfo);
					 		returnList.add(tableColumn);
					 		if(sourceDef!=null){
					 			returnList.add(sourceDef.getSourceTargetId());
					 		}
					 		returnList.add(stl);
							return returnList;
						}
						
					}
				}
			}catch(Exception e){
				logger.error(e);
			}
		}
		return returnList;
	}
	/**
	 * Excel数据导入
	 * @param sheetStrMap
	 * @param user
	 */
	private String[] impExcelInformation(Map<String, List<String[]>> sheetStrMap,Users user,Map<String,Map<String,String>> tableColumn){
		String[] impflags = new String[2];
		boolean impflag = false;
		boolean delflag = false;
		String workSheetNo = null;
		BaseInfo msBaseInfo = null;
		Date date = new Date();
		SimpleDateFormat dateFormater = new SimpleDateFormat("yyyy-MM-dd");
		String userid = user.getUserId();
		
		//默认线程数
//	 	String threadCount = ParamUtil.paramMap.get("MS_THREAD_COUNT");
		//获取sheet页 (一个sheet页对应一个同一个源的数据)
		Set<String> keySet = sheetStrMap.keySet();
		//获取sheet页数据
		List<String[]> sheetStrList = null;
		//错误日志,1）删除7天前日志 2）有3次失败不允许导入
//		List<MsLog> errorLogList = null;
		//日志生成
		
		//baseInfoMapper.getImportBaseInfoSort(applyNo);
		Map<String,String> tableMap = new HashMap<String,String>();
		//基本信息工作簿的所有行
		sheetStrList = sheetStrMap.get("基本信息");
		//基本信息数组
		String[] str = null;
		//导入前删除所有历史记录
		for(Iterator it = sheetStrList.iterator();it.hasNext();){
			str = (String[])it.next();
			if(str==null||str.length<2){
				continue;
			}
			String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
			String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
			if("申请工单号".equals(str0)){
				delflag = delinfomation(str1);
				workSheetNo = str1;
				break;
			}
		}
		if(delflag){
			msBaseInfo = new BaseInfo();
			msBaseInfo.setApplyId(UUIDUtil.getUUID());
			msBaseInfo.setInsertTime(date);
			msBaseInfo.setUpdateTime(date);
			msBaseInfo.setKbId(userid);
			msBaseInfo.setOptUser(user.getUserLogin());
			msBaseInfo.setApplyType("2");//脱敏
			msBaseInfo.setStatus(Integer.valueOf("0"));
			for(int i=0;i<sheetStrList.size();i++){
				str = (String[])sheetStrList.get(i);
				if(str==null||str.length<2){
					continue;
				}
				String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
				String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
				if("申请工单号".equals(str0)){
					msBaseInfo.setApplyNo(str1);
					msBaseInfo.setApplyName(str1);
	//				errorLogList = getLogList(str1);
					continue;
				}else if("申请工单发起日期".equals(str0)){
					msBaseInfo.setApplyDate(str1);
					continue;
				}else if("申请原因".equals(str0)){
					msBaseInfo.setReason(str1);
					continue;
				}else if("数据申请人".equals(str0)){
					msBaseInfo.setApplyUser(str1);
					continue;
				}else if("数据申请人联系方式".equals(str0)){
					msBaseInfo.setApplyTel(str1);
					continue;
				}else if("数据申请人所属部门".equals(str0)){
					msBaseInfo.setApplyDept(str1);
					continue;
				}else if("数据所属系统".equals(str0)){
					msBaseInfo.setDataSys(str1);
					continue;
				}else if("数据所属系统运维负责人".equals(str0)){
					msBaseInfo.setDataSysUser(str1);
					continue;
				}else if("数据所属系统运维负责人联系方式".equals(str0)){
					msBaseInfo.setDataSysTel(str1);
					continue;
				}else if("数据所属系统运维负责人所属部门".equals(str0)){
					msBaseInfo.setDataSysDept(str1);
					continue;
				}else if("数据所在源服务器地址".equals(str0)){
					msBaseInfo.setDataSysIp(str1);
					continue;
				}else if("数据所在源数据库类型".equals(str0)){
					msBaseInfo.setDbVendor(str1);//数据库类型
					continue;
				}else if("数据所在源数据库名称".equals(str0)){
					msBaseInfo.setDbSid(str1);
					continue;
				}else if("数据所在源数据库用户".equals(str0)){
					msBaseInfo.setDbUser(str1);
					continue;
				}else if("数据下载操作日期".equals(str0)){
					msBaseInfo.setDownloadDate(str1);
					continue;
				}else if("数据使用人".equals(str0)){
					msBaseInfo.setUsedMan(str1);
					continue;
				}else if("数据使用人联系方式".equals(str0)){
					msBaseInfo.setUsedTel(str1);
					continue;
				}else if("数据使用人所属部门".equals(str0)){
					msBaseInfo.setUsedDept(str1);
					continue;
				}else if("数据使用期限".equals(str0)){
					msBaseInfo.setUsedTime(str1);
					continue;
				}else if("到期后数据销毁方式".equals(str0)){
					msBaseInfo.setDestroyType(str1);
					continue;
				}else if("下载后数据存放目的完整路径".equals(str0)){
					msBaseInfo.setDownloadUrl(str1);
					continue;
				}else if("数据所在源服务器端口".equals(str0)){
					msBaseInfo.setDbPort(str1);
					continue;
				}else if("数据所在源数据库数据分隔符".equals(str0)){
					msBaseInfo.setSeparator(str1);
					continue;
				}else if("数据所在源数据库字符集".equals(str0)){
					msBaseInfo.setCharacter(str1);
					continue;
				}else if("后处理脚本".equals(str0)){
					msBaseInfo.setAbsolutepath(str1);
					continue;
				}else if("唯一单号".equals(str0)){
					msBaseInfo.setApplyNo2(str1);
					continue;
				}else {
					continue;
				}
	//			msBaseInfo.setTargetUser(str1);
	//			msBaseInfo.setSourceUrl(str1);
	//			msBaseInfo.setFrequency(str1);
	//			msBaseInfo.setTargetIp(str1);
	//			msBaseInfo.setTargetPort(str1);
	//			msBaseInfo.setMaskSecurity(str1);
	//			msBaseInfo.setBuildConf(str1);
	//			msBaseInfo.setDbPass(baseInfo.getDbPass());
			}	
			baseInfoMapper.insertSelective(msBaseInfo);
			logger.info("基本信息成功导入！");
			//工单ID--全局使用
			String applyId = msBaseInfo.getApplyId();
			//工单号--全局使用
			String applyNo = msBaseInfo.getApplyNo();
			//新建或更新目标
			List<SourceTargetDef> targetDefList = sourceTargetDefMapper.selectTargetByName(applyNo);
			//用户下的目标
			List<SourceTargetDef> targetDefList1 = sourceTargetDefMapper.selectTargetByNameAndUserId(applyNo,userid);
			SourceTargetDef std = null;//目标文件夹
			if(targetDefList.size()==0){
				//没有目标路径,新建目标
				std = new SourceTargetDef();
		
				std.setSourceTargetId(UUIDUtil.getUUID());
				std.setName(msBaseInfo.getApplyNo());
				std.setBusinessType("TARGET");
				std.setMediaType("FILE");
				std.setIsEncrypt("N");
				std.setFilePath(msBaseInfo.getDownloadUrl());
				if("utf8".equals(msBaseInfo.getCharacter())||"utf-8".equals(msBaseInfo.getCharacter())||
						"UTF8".equals(msBaseInfo.getCharacter())){
					std.setFileCharset("UTF-8");
				}else{
					std.setFileCharset(msBaseInfo.getCharacter());
				}
				std.setFileSeparator(msBaseInfo.getSeparator());
				std.setCreatedBy(userid);
				std.setCreationDate(date);
				std.setLastUpdatedBy(userid);
				std.setLastUpdateDate(date);
				std.setFileHeader("T");
	//			std.setFileSuffix(".txt");
				std.setFileSuffix("");
				sourceTargetDefMapper.insertSelective(std);
				SourceUser su = new SourceUser();
				su.setSourceUserId(UUIDUtil.getUUID());
				su.setSourceTargetId(std.getSourceTargetId());
				su.setUserId(userid);
				su.setStatus("0");
				su.setCreatedBy(userid);
				su.setCreationDate(date);
				su.setCopy("N");
				sourceUserMapper.insertSelective(su);
				logger.info("建立文件目标成功！");
			}else if(targetDefList.size()==1&&targetDefList1.size()==0){
				logger.error("相同名称的文件路径目标已由其他用户建立，请在用户管理页面授权目标！");
				impflags[0] = "false";
				impflags[1] = "相同名称的文件路径目标已由其他用户建立，请在用户管理页面授权目标！";
				return impflags;
			}else if(targetDefList.size()==1&&targetDefList1.size()==1){//已建立目标,更新目标
				//需要检查是否更新内容SourceUser\SourceTargetDef
				std = targetDefList.get(0);
				std.setName(msBaseInfo.getApplyNo());
				std.setBusinessType("TARGET");
				std.setMediaType("FILE");
				std.setIsEncrypt("N");
				std.setFilePath(msBaseInfo.getDownloadUrl());
				if("utf8".equals(msBaseInfo.getCharacter())||"utf-8".equals(msBaseInfo.getCharacter())||
						"UTF8".equals(msBaseInfo.getCharacter())){
					std.setFileCharset("UTF-8");
				}else{
					std.setFileCharset(msBaseInfo.getCharacter());
				}
				std.setFileSeparator(msBaseInfo.getSeparator());
				std.setCreatedBy(userid);
				std.setCreationDate(date);
				std.setLastUpdatedBy(userid);
				std.setLastUpdateDate(date);
				std.setFileHeader("T");
				std.setFileSuffix("");
				sourceTargetDefMapper.updateByPrimaryKey(std);
				
				
				List<SourceUser> suList = sourceUserMapper.querySourceUserBySourceTargetIdAndUserId(std.getSourceTargetId(),userid);
				if(suList==null||"".equals(suList)||suList.size()==0){
					SourceUser su = new SourceUser();
					su.setSourceUserId(UUIDUtil.getUUID());
					su.setSourceTargetId(std.getSourceTargetId());
					su.setUserId(userid);
					su.setStatus("0");
					su.setCreatedBy(userid);
					su.setCreationDate(date);
					su.setCopy("N");
					sourceUserMapper.insertSelective(su);
				}else if(suList.size()==1){
					SourceUser su = suList.get(0);
					su.setSourceUserId(UUIDUtil.getUUID());
					su.setSourceTargetId(std.getSourceTargetId());
					su.setUserId(userid);
					su.setStatus("0");
					su.setCreatedBy(userid);
					su.setCreationDate(date);
					su.setCopy("N");
					sourceUserMapper.updateByPrimaryKey(su);
					logger.info("更新文件目标成功！");
				}else {
					logger.error("文件目标相关souceuser表数据过多,无法自动配置,请清除多余目标！");
					impflags[0] = "false";
					impflags[1] = "文件目标相关souceuser表数据过多,无法自动配置,请清除多余目标！";
					boolean delflag2 = delinfomation(workSheetNo);
					if(!delflag2){
						logger.error("删除工单"+workSheetNo+"已导入数据信息失败！");
					}
					return impflags;
				}
			}else{
				logger.error("有重复的文件目标！");
				impflags[0] = "false";
				impflags[1] = "有重复的文件目标！";
				boolean delflag2 = delinfomation(workSheetNo);
				if(!delflag2){
					logger.error("删除工单"+workSheetNo+"已导入数据信息失败！");
				}
				return impflags;
			}
			
			
			//获取数据源,能连接数据库的,找出来,并记录
			List<SourceTargetDef> sourceDefList = 
					sourceTargetDefMapper.selectByIpDatabasePortUser(msBaseInfo.getDataSysIp(),msBaseInfo.getDbSid(),
							msBaseInfo.getDbPort(),msBaseInfo.getDbUser(),userid);
			SourceTargetDef stdn = null;//源库
			Connection sourceConn = null;
			Statement stmt = null;
			for(int i=0;i<sourceDefList.size();i++){
				try{
					sourceConn = getDbConnection((sourceDefList.get(i)).getSourceTargetId());
					stmt = sourceConn.createStatement();
					//获得链接
					stdn = sourceDefList.get(i);
					logger.info("源["+(sourceDefList.get(i)).getName()+"]满足条件并且连接成功！");
					break;
				}catch(Exception e1){
					stdn = null;
					logger.error("源["+(sourceDefList.get(i)).getName()+"]满足条件但无法连接成功,请检查源配置！");
					//判断是否能连接源数据库
	//				message.append("不能连接数据库,请检查数据所在源服务器地址、数据所在源数据库实例、数据所在源数据库、用户名、密码是否正确 ！"+"\n");
				}finally{
					try{
						if(null!=stmt){
							stmt.close();
						}
						if(null!=sourceConn){
							sourceConn.close();
						}
					}catch(Exception e1){
						logger.error(e1);
					}
					
				}
			}
			
			if(null==stdn){
				impflag = false;
				logger.error("无法连接数据源，请检查网络或数据源配置！");
				impflags[0] = "false";
				impflags[1] = "无法连接数据源，请检查网络或数据源配置！";
				return impflags;
			}
			
			//新建脱敏表和字段
			ApplyTable at = null;
			//导入成功表信息
//			List<Map<String, String>> applytableList = null;
			ApplyCol ac = null;
			//导入成功字段信息
//			List<Map<String, String>> applycolList = null;
			ScanResults sr = null;//扫描结果
			//表用户关系
			TaskTabownerRelation ttr = null;//表用户关系
	//		TableColumnsTask tct = null;
	//		TableTask ttone;
			//基本信息表中
			Map<String, String> maskRuleMap = new HashMap<String, String>();
			//表字段MAP
			Map<String,String> tableColumnMap = null;
			//表字段MAP中key值
			String keyTableColumn = "";
			for (String key : keySet) {
				if(!"基本信息".equals(key)){
					sheetStrList = sheetStrMap.get(key);
					//表信息导入
					at = new ApplyTable();
					at.setId(UUIDUtil.getUUID());
					at.setApplyId(msBaseInfo.getApplyId());
					at.setSaveTime(dateFormater.format(date));
					if(sheetStrList!=null&&sheetStrList.size()>0){
						//同表字段顺序
						int colnum = 1;
						for(int j=0;j<sheetStrList.size();j++){
							str = (String[])sheetStrList.get(j);
							//敏感类型
							String str3 = null;
							if(str==null||str.length==0){
								continue;
							}else if(str.length>0&&str.length<3){
								continue;
							}else if(str.length>3){
								str3 = (str[3] == null || "".equals(str[3].trim())) ? str[3] : str[3].trim();
							}
							
							String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
							String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
							String str2 = (str[2] == null || "".equals(str[2].trim())) ? str[2] : str[2].trim();
							if((str0==null||"".equals(str0.trim()))&&(str1==null||"".equals(str1.trim()))&&(str2==null||"".equals(str2.trim()))&&(str3==null||"".equals(str3.trim()))){
								continue;
							}
							if("完整表名".equals(str0)){
								String[] str11 = str1.split("\\.");
								at.setTableOwner(str11[0]);
								at.setTableName(str11[1]);
								if(tableMap.get(str1)==null){//非重复表
									tableMap.put(str1, str1);
									at.setConfigId("0");
								}else{//重复表
									at.setConfigId("1");
								}
								tableColumnMap = tableColumn.get(str1);
							}else if("数据下载范围".equals(str0)){
								at.setDownloadRange(str1);
							}else if("数据下载数量".equals(str0)){
								at.setDownloadNum(str1);
							}else if(!"字段名".equals(str0)){
								if(tableColumnMap!=null){
									String value = (str0.trim()).toUpperCase();
									for (Map.Entry<String, String> entry : tableColumnMap.entrySet()) {  
										if(value.equals(entry.getValue())){  
											keyTableColumn=entry.getKey();  
											break;
										}  
									} 
									//字段信息导入
									ac = new ApplyCol();
									
									ac.setId(UUIDUtil.getUUID());
									ac.setCode(keyTableColumn);//str0
									ac.setDbCode(str0);
									ac.setDisName(str1);
									ac.setDataType(str2);
									ac.setMaskRule(str3);
									if(str3!=null&&!"".equals(str3)){//脱敏字段
										if(maskRuleMap.get(str3)==null){
											maskRuleMap.put(str3, str3);
										}
										ac.setIsMask("1");
									}else{//非脱敏字段
										ac.setIsMask("0");
									}
									ac.setApplyId(applyId);
									ac.setDataRule(String.valueOf(colnum));
									ac.setTableId(at.getId());
									baseInfoMapper.insertSelectiveCol(ac);
									colnum++;
								}else{
									
								}
								
							}
						}
					}
					baseInfoMapper.insertSelectiveTable(at);
					logger.info("导入表信息成功！");
					logger.info("导入字段信息成功！");
				}
			}	
			
			//获取满足条件模板
			List<ScanTemplate> stList = scanTemplateMapper.getAllTemplate();
			
			ScanTemplate stl = null;//模板实例
			boolean scanflag = true;//模板是否满足所有敏感信息标识
			if(stList!=null&&stList.size()>0){
				for(int i=0;i<stList.size();i++){
					scanflag = true;//每个模板要重定义
					List<Map<String,String>> valuemap = baseInfoMapper.getElementNameFromTemplateRelation((stList.get(i)).getTemplateId());
					Map<String, String> valuemapnew = new HashMap<String, String>();
					for(int j=0;j<valuemap.size();j++){
						Map<String,String> oneMap = valuemap.get(j);
						valuemapnew.put(oneMap.get("ELEMENT_NAME"), oneMap.get("ELEMENT_NAME"));
					}
					Set<String> maskRuleMapSet = maskRuleMap.keySet();
					for(String s:maskRuleMapSet){
						if(valuemapnew.get(s)==null){
							logger.error("模板["+(stList.get(i)).getTemplateName()+"]包含敏感字段类型不满足导入数据中算法类型需求！");
							scanflag = false;
							break;
						}
					}
					//满足需求的模板既是所需模板
					if(scanflag==true){
						stl = stList.get(i);//满足条件模板
						logger.info("模板["+stl.getTemplateName()+"]包含敏感字段类型满足导入数据中算法类型需求！");
						break;
					}
					//Map newvaluemap = 
				}
				if(scanflag==false){
					logger.error("系统中没有包含所需所有的模板！");
					impflags[0] = "false";
					impflags[1] = "系统中没有包含所需所有的模板！";
					boolean delflag2 = delinfomation(workSheetNo);
					if(!delflag2){
						logger.error("删除工单"+workSheetNo+"已导入数据信息失败！");
					}
					return impflags;
				}
			}else{
				logger.error("没有包含所需所有的模板！");
				impflags[0] = "false";
				impflags[1] = "没有包含所需所有的模板！";
				boolean delflag2 = delinfomation(workSheetNo);
				if(!delflag2){
					logger.error("删除工单"+workSheetNo+"已导入数据信息失败！");
				}
				return impflags;
			}
			String templateId = stl.getTemplateId();//模板id
			//获取模板、算法和敏感信息关系表---敏感信息ID和NAME
			List<Map<String,String>> trList = templateRelationMapper.getElementsByTemplateIdA(templateId);
			Map<String,String> trMaps = new HashMap<String,String>();
			Map<String,String> trMapss = new HashMap<String,String>();
			Map<String,String> trMap = null;
			for(Iterator it= trList.iterator();it.hasNext();){
				trMap =(Map)it.next();
				trMaps.put(trMap.get("elementName"), trMap.get("elementId"));
				trMapss.put(trMap.get("elementName"), trMap.get("securityRuleId"));
			}
			//新建扫描任务
			ScanTask st = new ScanTask();
			st.setScanTaskId(UUIDUtil.getUUID());
			st.setScanTaskName(msBaseInfo.getApplyNo());
			st.setCreatedBy(userid);
			st.setCreationDate(date);
			st.setSourceTargetId(stdn.getSourceTargetId());
			st.setTemplateId(templateId);
			st.setStatus(3);//扫描成功
			st.setConfigWay(2);//手工配置
			st.setStartDate(date);
			st.setEndDate(date);
			st.setLastUpdateDate(date);
			ConnectionBroker cbst = new ConnectionBroker();
			st.setScanNo(cbst.getSequence("HD_SCAN_TASK", 0)+"");
			scanTaskMapper.insertSelective(st);
			logger.info("建立扫描任务成功！");
			
			//新建任务完成预处理
//			Task tk = new Task();
//			tk.setId(UUIDUtil.getUUID());
//			tk.setCreatedBy(userid);
//			tk.setCreationDate(date);
//			ConnectionBroker cbt = new ConnectionBroker();
//			tk.setTaskNo(Long.toString(cbt.getSequence("HD_TASK", 1L)));
//			tk.setTaskName(msBaseInfo.getApplyNo());
//			tk.setTaskType("DB_TO_FILE");
//			tk.setSourceId(stdn.getSourceTargetId());//源
//			tk.setTargetId(std.getSourceTargetId());//目标文件夹
//			tk.setScanTaskId(st.getScanTaskId());//扫描任务id
//			tk.setTemplateId(templateId);
//			tk.setAttribute2("N");//是否入库
//			tk.setAttribute6("Y");//是否合并目标文件
//			tk.setAttribute7("N");//是否生成建表语句
//			tk.setIsSysCount("N");//表数据是否取自系统表
//			tk.setTruncatetgtdata(2);//是否清除目标表数据,是1否2；
//			tk.setExecuteType(2);//只执行脱敏,是1否2；
//			tk.setExecuteWay(2);//手工执行；
//			tk.setSkipDirtyData("N");//是否跳过脏数据
//			tk.setDropTmp("N");//只执行脱敏
//			//是否重建目标表；是否跳过脏数据；表数据量是否取自系统表；线程数量；
//			tk.setLastUpdatedBy(userid);
//			tk.setLastUpdateDate(date);
//			tk.setStatus(0);//预处理完成
//			tk.setThreadCount(Integer.valueOf(threadCount));//线程数
//			tk.setAllTab("N");//是否全部表
//			taskMapper.insertSelective(tk);
//			logger.info("建立脱敏任务成功！");
			
			//表用户
//			List<Map<String,String>> stoList = baseInfoMapper.getApplyTableOwner(applyId);
			//excel录入信息--表
			List<Map<String,String>> saList = baseInfoMapper.getApplyTable1(applyId);
			//excel录入信息--字段
			List<Map<String,String>> srList = new ArrayList<Map<String,String>>();
			if(srList==null||saList==null){
				logger.error("MS_APPLY_TABLE和MS_APPLY_COL表中未查到相关信息！");
				impflags[0] = "false";
				impflags[1] = "MS_APPLY_TABLE和MS_APPLY_COL表中未查到相关信息！";
				boolean delflag2 = delinfomation(workSheetNo);
				if(!delflag2){
					logger.error("删除工单"+workSheetNo+"已导入数据信息失败！");
				}
				return impflags;
			}else{
//				Map<String,String> stoMap = null;//表用户信息
				Map<String,String> saMap = null;//表信息
				Map<String,String> srMap = null;//字段信息
				String srMapName = null;
				//脱敏任务--表用户
//				for(int m=0;m<stoList.size();m++){
//					stoMap = stoList.get(m);
//					if(stoMap!=null){
//						ttr = new TaskTabownerRelation();
//						ttr.setId(UUIDUtil.getUUID());
//						ttr.setTaskId(tk.getId());
//						ttr.setSourceTabowner(stoMap.get("TABLE_OWNER"));
//						ttr.setTargetTabowner(std.getFilePath());
//						ttr.setCreatedBy(userid);
//						ttr.setCreationDate(date);
//						taskTabownerRelationMapper.insert(ttr);
//					}
//					logger.info("脱敏任务表用户["+stoMap.get("TABLE_OWNER")+"]信息导入成功！");
//				}
//				logger.info("脱敏任务所有表用户信息导入成功！");
				//脱敏任务--表信息
				for(int j=0;j<saList.size();j++){
					saMap = saList.get(j);
					//任务结果导入--表信息
	//				ttone = new TableTask();
	//				ttone.setTableId(UUIDUtil.getUUID());
	//				ttone.setTableNo("1");
	//				ttone.setTaskId(tk.getId());
	//				ttone.setSourceId(stdn.getSourceTargetId());
	//				ttone.setTargetId(std.getSourceTargetId());
	//				ttone.setTableName(saMap.get("TABLE_NAME"));
	//				ttone.setTableOwner(saMap.get("TABLE_OWNER"));
	////				ttone.setTargetTableOwner(targetTableOwner);
	//				ttone.setTargetTableName(saMap.get("TABLE_NAME"));
	////				ttone.setCreateTargetTab(createTargetTab);
	//				ttone.setIsResume("N");
	//				ttone.setSkipDirtyData("Y");
	//				ttone.setSkipTmptab("Y");
	////				ttone.setUniqueKey(uniqueKey);
	////				ttone.setSourceCount(sourceCount);
	////				ttone.setTargetCount(targetCount);
	//				ttone.setIsSysCount("N");
	////				ttone.setTgtTmpTableSpace(tgtTmpTableSpace);
	//				ttone.setDropTmp("Y");
	////				ttone.setStoreSize(storeSize);
	//				ttone.setSeqLevel(5);
	//				ttone.setStartDate(date);
	//				Date date1 = new Date();
	//				ttone.setEndDate(date1);
	//				ttone.setStatus(2);
	//				ttone.setDisableStatus(0);
	////				ttone.setMainSubKey(mainSubKey);
	////				ttone.setIdentityInsertKey(identityInsertKey);
	////				ttone.setPartitionTable(partitionTable);
	////				ttone.setCreateTableSql(createTableSql);
	////				ttone.setRetmessage(retmessage);
	////				ttone.setTablespace(tablespace);
	////				ttone.setMaskWay(maskWay);
	//				ttone.setSynTag("N");
	//				ttone.setExecuteCount(0);
	//				String saMapStr = saMap.get("DOWNLOAD_RANGE");
	//				if(saMapStr!=null&&!"".equals(saMapStr.trim())){
	//					saMapStr = getDropWhere(saMapStr);
	//					ttone.setExecuteCondition(saMapStr);
	//					ttone.setBussineType("ZMASK");//子集脱敏
	//				}
	////				ttone.setSplitNumber(splitNumber);
	////				ttone.setSubmitNumber(submitNumber);
	////				ttone.setLastAnalyzed(lastAnalyzed);
	//				ttone.setRebuildTarget("N");
	////				ttone.setChunkCount(chunkCount);
	////				ttone.setDisableStatus(disableStatus);
	//				
	////				ttone.setThreadCount(threadCount);
	////				ttone.setLastUpdatedBy(lastUpdatedBy);
	//				ttone.setCreationDate(date);
	////				ttone.setLastUpdateDate(lastUpdateDate)
	//				ttone.setCreatedBy(userid);
	//				tableTaskMapper.insert(ttone);
	//				logger.info("脱敏任务表["+saMap.get("TABLE_NAME")+"]用户信息导入成功！");
	//				String taskTableId = ttone.getTableId();
					//脱敏任务--字段信息--根据工单号和表名
					String applyTableId = saMap.get("ID");//导入到ms_apply_table表id
					srList = baseInfoMapper.getApplyColTable(applyId,applyTableId);
					for(int i=0;i<srList.size();i++){
						srMap = srList.get(i);
						//excel信息导入
						srMapName = srMap.get("MASK_RULE"); 
						if(srMapName!=null){
							sr = new ScanResults();
							sr.setScanResultsId(UUIDUtil.getUUID());
							sr.setScanTaskId(st.getScanTaskId());
							sr.setTableOwner(srMap.get("TABLE_OWNER"));
							sr.setTableName(srMap.get("TABLE_NAME"));
							sr.setColumnName(srMap.get("CODE"));
							sr.setElementName(srMapName);
							sr.setElementId(trMaps.get(srMapName));//扫描类型,数据类型,可以相同
							sr.setStatus(3);
							sr.setScanWay("1");
							sr.setMatchingType(1);
							sr.setScanDate(date);
							sr.setSelectedAlgorithm(trMapss.get(srMapName));
							sr.setCreatedBy(userid);
							sr.setCreationDate(date);
							scanResultsMapper.insert(sr);
	//						tct = new TableColumnsTask();
	//						tct.setColumnId(UUIDUtil.getUUID());
	//						tct.setTableId(taskTableId);
	//						tct.setColumnName(srMap.get("CODE"));
	//						tct.setDataType(srMap.get("DATA_TYPE"));
	////						tct.setPkFlag("Y");//是否主键
	//						tct.setSecurityRuleId(trMapss.get(srMapName));
	////						tct.setDataLength(dataLength);
	////						tct.setNullable(nullable);
	////						tct.setFkTag("N");
	//						tct.setBussineType("MASKING");
	//						tct.setSynTag("N");
	//						tct.setDisableStatus(0);
	//						tct.setSeq(0);
	//						tct.setCreationDate(date);
	//						tct.setCreatedBy(userid);
	//						tableColumnsTaskMapper.insert(tct);
						}
					}
					
				}
				logger.info("脱敏任务新建成功！");
				logger.info("扫描结果信息全部导入成功！");
	//			logger.info("任务字段信息全部导入成功！");
	//			logger.info("扫描、脱敏任务所有字段信息导入成功！");
	//			TaskController taskController = new TaskController();
	//			taskController.preTask(tk.getId().trim());
	//			Task task=taskService.selectByPrimaryKey(tk.getId().trim());
				//目标路径；
//				if(null!=tk){
//					PreMsg ps = PreTaskManager.startPretreatment(tk,user);
//					if(ps.isSuccess()){
//					}else{
//					}
	//				if(ps.isSuccess()){
	//					this.easyui_outJsonByMsg(ps.getMsg());
	//				}
	//				else{
	//					this.easyui_outJsonByErrorMsg(ps.getMsg());
	//				}
//				}
//				logger.info("脱敏任务["+tk.getTaskName()+"]预处理完成！");
			}
			impflag = true;
		}else{
			impflag = false;
			logger.error("重复提交,删除原有信息失败！");
			impflags[0] = "false";
			impflags[1] = "重复提交,删除原有信息失败！";
			return impflags;
		}
		if(impflag&&delflag){
			impflags[0] = "true";
			impflags[1] = "导入信息成功！";
			return impflags;
		}else{
			impflags[0] = "false";
			impflags[1] = "导入信息失败,具体信息请查看日志！";
			return impflags;
		}
	}
	
	private String[] impExcelMsTableTaskInformation(Map<String, List<String[]>> sheetStrMap,Users user,Map<String,Map<String,String>> tableColumn,String sourceId,ScanTemplate stl){
		String[] impflags = new String[2];
		boolean impflag = false;
		boolean delflag = false;
		String workSheetNo = null;
		//新建脱敏表和字段
		MsTableTask mtt = null;
		MsTableColumnsTask mtct = null;
		
		Date date = new Date();
		SimpleDateFormat dateFormater = new SimpleDateFormat("yyyy-MM-dd");
		String userid = user.getUserId();
		//数据源名称
		String sourceName = null;
		//默认线程数
//	 	String threadCount = ParamUtil.paramMap.get("MS_THREAD_COUNT");
		//获取sheet页 (一个sheet页对应一个同一个源的数据)
		Set<String> keySet = sheetStrMap.keySet();
		//获取sheet页数据
		List<String[]> sheetStrList = null;
		//错误日志,1）删除7天前日志 2）有3次失败不允许导入
//		List<MsLog> errorLogList = null;
		//日志生成
		
		//baseInfoMapper.getImportBaseInfoSort(applyNo);
		Map<String,String> tableMap = new HashMap<String,String>();
		//基本信息工作簿的所有行
		sheetStrList = sheetStrMap.get("基本信息");
		//基本信息数组
		String[] str = null;
		//导入前删除所有历史记录
		for(Iterator it = sheetStrList.iterator();it.hasNext();){
			str = (String[])it.next();
			if(str==null||str.length<2){
				continue;
			}
			String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
			String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
			if("数据源名称".equals(str0)){
				delflag = delmstabletaskinfomation(sourceId);
				workSheetNo = str1;
				break;
			}
		}
		if(delflag){
			
			for(int i=0;i<sheetStrList.size();i++){
				str = (String[])sheetStrList.get(i);
				if(str==null||str.length<2){
					continue;
				}
				String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
				String str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
				if("数据源名称".equals(str0)){
//					msTableTaskInfo.setSourceId(sourceId);
					sourceName = str1;
					continue;
				}else {
					continue;
				}
			}	
			//获取数据源,能连接数据库的,找出来,并记录
			SourceTargetDef stdn = 
					sourceTargetDefMapper.selectByPrimaryKey(sourceId);
			Connection sourceConn = null;
			Statement stmt = null;
			try{
				sourceConn = getDbConnection(stdn.getSourceTargetId());
				stmt = sourceConn.createStatement();
				//获得链接
				logger.info("源["+(stdn).getName()+"]满足条件并且连接成功！");
			}catch(Exception e1){
				stdn = null;
				logger.error("源["+(stdn).getName()+"]满足条件但无法连接成功,请检查源配置！");
				//判断是否能连接源数据库
//				message.append("不能连接数据库,请检查数据所在源服务器地址、数据所在源数据库实例、数据所在源数据库、用户名、密码是否正确 ！"+"\n");
			}finally{
				try{
					if(null!=stmt){
						stmt.close();
					}
					if(null!=sourceConn){
						sourceConn.close();
					}
				}catch(Exception e1){
					logger.error(e1);
				}
				
			}
			
			if(null==stdn){
				impflag = false;
				logger.error("无法连接数据源，请检查网络或数据源配置！");
				impflags[0] = "false";
				impflags[1] = "无法连接数据源，请检查网络或数据源配置！";
				return impflags;
			}
			//模板定义
			String templateId = stl.getTemplateId();
			//获取模板、算法和敏感信息关系表---敏感信息ID和NAME
			List<Map<String,String>> trList = templateRelationMapper.getElementsByTemplateIdA(templateId);
			Map<String,String> trMaps = new HashMap<String,String>();
			Map<String,String> trMapss = new HashMap<String,String>();
			Map<String,String> trMap = null;
			for(Iterator it= trList.iterator();it.hasNext();){
				trMap =(Map)it.next();
				trMaps.put(trMap.get("elementName"), trMap.get("elementId"));
				trMapss.put(trMap.get("elementName"), trMap.get("securityRuleId"));
			}
			
			//所有信息表中调用的敏感信息
			Map<String, String> maskRuleMap = new HashMap<String, String>();
			//表字段MAP
			Map<String,String> tableColumnMap = null;
			//表字段MAP中key值
			String keyTableColumn = "";
			//敏感信息名称
			String srMapName = null;
			for (String key : keySet) {
				if(!"基本信息".equals(key)){
					sheetStrList = sheetStrMap.get(key);
					//表信息导入
					mtt = new MsTableTask();
					mtt.setTableId(UUIDUtil.getUUID());
					mtt.setSourceId(sourceId);
					mtt.setAttribute1(sourceName);
					mtt.setAttribute2(stl.getTemplateName());//模板名称
					mtt.setAttribute3(stl.getTemplateId());//模板ID
					mtt.setCreationDate(date);
					mtt.setCreatedBy(userid);
					mtt.setTableNo("1");
					mtt.setStatus(4);
					if(sheetStrList!=null&&sheetStrList.size()>0){
						//同表字段顺序
						int colnum = 1;
						for(int j=0;j<sheetStrList.size();j++){
							str = (String[])sheetStrList.get(j);
							//敏感类型
							String str1 = null;
							if(str==null||str.length==0){
								continue;
							}else if(str.length>0&&str.length<3){
								continue;
							}else if(str.length>1){
								str1 = (str[1] == null || "".equals(str[1].trim())) ? str[1] : str[1].trim();
							}
							
							String str0 = (str[0] == null || "".equals(str[0].trim())) ? str[0] : str[0].trim();
							if((str0==null||"".equals(str0.trim()))&&(str1==null||"".equals(str1.trim()))){
								continue;
							}
							if("完整表名".equals(str0)){
								String[] str11 = str1.split("\\.");
								mtt.setTableOwner(str11[0]);
								mtt.setTableName(str11[1]);
								if(tableMap.get(str1)==null){//非重复表
									tableMap.put(str1, str1);
//									at.setConfigId("0");
								}else{//重复表
//									at.setConfigId("1");
								}
								tableColumnMap = tableColumn.get(str1);
							}else if("数据下载范围".equals(str0)){
								mtt.setExecuteCondition(str1);
							}else if(!"字段名".equals(str0)){
								if(tableColumnMap!=null){
									String value = (str0.trim()).toUpperCase();
									for (Map.Entry<String, String> entry : tableColumnMap.entrySet()) {  
										if(value.equals(entry.getValue())){  
											keyTableColumn=entry.getKey();  
											break;
										}  
									} 
									//字段信息导入
									mtct = new MsTableColumnsTask();
									
									mtct.setColumnId(UUIDUtil.getUUID());
									mtct.setTableId(mtt.getTableId());//table_id
									mtct.setColumnName(str0);//column_name
									mtct.setSynTag("N");
									if(str1!=null&&!"".equals(str1)){//脱敏字段
										if(maskRuleMap.get(str1)==null){
											maskRuleMap.put(str1, str1);
										}
										srMapName = str1;
										mtct.setSecurityRuleId(trMapss.get(srMapName));
										mtct.setElementId(trMaps.get(srMapName));
										mtct.setAttribute1(srMapName);//敏感信息
										mtct.setBussineType("MASKING");
										mtct.setDisableStatus(0);
//										ac.setIsMask("1");
									}else{//非脱敏字段
										mtct.setBussineType("MOVE");
//										ac.setIsMask("0");
									}
									mtct.setTableId(mtt.getTableId());
									mtct.setCreationDate(date);
									mtct.setCreatedBy(userid);
									mtct.setSeq(colnum);
									msTableColumnsTaskMapper.insertSelective(mtct);
									logger.info("导入字段"+mtct.getColumnName()+"信息成功！");
									colnum++;
								}else{
									
								}
								
							}
						}
					}
					msTableTaskMapper.insertSelective(mtt);
					logger.info("导入表"+mtt.getTableName()+"信息成功！");
					
				}
			}	
			impflag = true;
		}else{
			impflag = false;
			logger.error("重复提交,删除原有信息失败！");
			impflags[0] = "false";
			impflags[1] = "重复提交,删除原有信息失败！";
			return impflags;
		}
		if(impflag&&delflag){
			impflags[0] = "true";
			impflags[1] = "导入信息成功！";
			return impflags;
		}else{
			impflags[0] = "false";
			impflags[1] = "导入信息失败,具体信息请查看日志！";
			return impflags;
		}
	}
	/**
	 * 连接数据库方法
	 * @param sourceTargetId
	 * @return
	 */
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker connectionBroker = new ConnectionBroker();
		try {
			return  connectionBroker.makeConnection(sourceTargetId,null);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			logger.error("数据库连接获取异常::"+e.getMessage());
		}
		return null;
	}
	
	/**
	 * 获取7天内失败未合规次数
	 */
	public int getLogList(String applyNo){
		return baseInfoMapper.getMsLog(applyNo);
	}
	/**
	 * 获取所有敏感数据类型
	 * @return
	 */
	public Map<String,String> getvalueMapByParentCode(){
		//所有敏感数据名称
		List<ElementSearchDetails> esdList = elementSearchDetailsMapper.getRegexparaPage();
		Map<String, String> mapnew = new HashMap<String, String>();
		ElementSearchDetails esdone = null;
		for(int i=0;i<esdList.size();i++){
			esdone = esdList.get(i);
			mapnew.put(esdone.getElementName(), esdone.getElementId());
		}
		return mapnew;
	}
	/**
	 * 错误信息生成日志文件
	 * @param sb
	 * @param errFile
	 */
	private void writeTxtFile(StringBuilder sb,String errFile){

		File file = new File(errFile);
		try{
			inputstream2File(string2InputStream(sb.toString()),file);
		}catch(Exception e){
//			logger.error("BaseInfoServiceImpl.java writeTxtFile()  Exception is: " + e.getMessage());
			String reason = e.toString();
			reason = reason.replaceAll("\n", "");
			reason = reason.replaceAll("'", "");
			reason = reason.replaceAll("\"", "");
			logger.info("BaseInfoServiceImpl.java:writeTxtFile() Exception:"+reason);

		}
	}
	/**
	 * 更新7天前日志信息状态
	 * @param holdDate
	 */
	private void delMsLog(Date holdDate){
		Calendar calendar =new GregorianCalendar();  
		calendar.setTime(holdDate);  
		calendar.add(calendar.DATE, -7);  
		// calendar的time转成java.util.Date格式日期  
		java.util.Date utilDate = (java.util.Date)calendar.getTime();
		utilDate = (java.util.Date)calendar.getTime();  
		//java.util.Date日期转换成转成java.sql.Date格式  
		java.sql.Date sqlDate=new java.sql.Date(utilDate.getTime());        
		baseInfoMapper.updateAtMsLogDate(sqlDate);
	}
	/**
	 * 
	 * @param ins
	 * @param file
	 */
	public static void inputstream2File(InputStream ins, File file) {
		OutputStream os = null;
		try {
			os = new FileOutputStream(file);
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		int bytesRead = 0;
		byte[] buffer = new byte[8192];
		try {
			while ((bytesRead = ins.read(buffer, 0, 8192)) != -1) {
				os.write(buffer, 0, bytesRead);
			}
			os.close();
			ins.close();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

	}
	
	/**
	 * 删除已导入数据信息
	 * EXCEL信息记录、扫描结果记录、任务记录
	 * @param applyname
	 * @return
	 */
	public boolean delinfomation(String applyname){
		boolean delflag = false;
		try{
			//判断是首次导入还是再次导入,如果是再次导入
			List<BaseInfo> baseinfoList = baseInfoMapper.getImportBaseInfoSort(applyname);//导入EXCEL信息记录
			List<ScanTask> scantaskList = scanTaskMapper.getScannListByName(applyname);//扫描结果记录
			List<Task> taskList = taskMapper.getTaskListByName(applyname);//任务记录
			//如果已经导入,则删除原记录后重新导入
			//3)如果已有导入信息,并确认重新执行,那么先删除原数据,再重新导入,目标文件夹更新信息即可
			//4)删除顺序：1.tasktablecolumn 2.tasktable 3.task 4.hd_scan_result 5.hd_scan_task 
			// 6.MS_APPLY_COL 7.MS_APPLY_TABLE 8.MS_BASE_INFO
			for(Iterator iti=baseinfoList.iterator();iti.hasNext();){
				BaseInfo bi = (BaseInfo)iti.next();
				delHisSupper(bi);
			}
			for(Iterator itj=scantaskList.iterator();itj.hasNext();){
				ScanTask sk = (ScanTask)itj.next();
				delHistoryScan(sk);
			}
			for(Iterator itk=taskList.iterator();itk.hasNext();){
				Task tk = (Task)itk.next();
				delHistoryPre(tk.getId());
			}
			delflag = true;
		}catch(Exception e){
			logger.error(e);
			delflag = false;
		}
		return delflag;
	}
	
	public boolean delmstabletaskinfomation(String sourceId){
		boolean delflag = false;
		try{
			//判断是首次导入还是再次导入,如果是再次导入
			List<MsTableTask> msTableTaskList = msTableTaskMapper.getMsTableTaskByTaskName(sourceId);//导入EXCEL信息记录
//			List<ScanTask> scantaskList = scanTaskMapper.getScannListByName(applyname);//扫描结果记录
//			List<Task> taskList = taskMapper.getTaskListByName(applyname);//任务记录
			//如果已经导入,则删除原记录后重新导入
			//3)如果已有导入信息,并确认重新执行,那么先删除原数据,再重新导入,目标文件夹更新信息即可
			//4)删除顺序：1.tasktablecolumn 2.tasktable 3.task 4.hd_scan_result 5.hd_scan_task 
			// 6.MS_APPLY_COL 7.MS_APPLY_TABLE 8.MS_BASE_INFO
			for(Iterator iti=msTableTaskList.iterator();iti.hasNext();){
				MsTableTask bi = (MsTableTask)iti.next();
				msTableColumnsTaskMapper.deleteByTableId(bi.getTableId());
				msTableTaskMapper.deleteByPrimaryKey(bi.getTableId());
			}
			delflag = true;
		}catch(Exception e){
			logger.error(e);
			delflag = false;
		}
		return delflag;
	}
	/**
	 * 删除导入信息历史记录
	 * @param baseInfo
	 */
	public void delHisSupper(BaseInfo baseInfo){
		String applyId = baseInfo.getApplyId();
		baseInfoMapper.delTableColumn(applyId);
		baseInfoMapper.delTable(applyId);
		baseInfoMapper.delTask(applyId);
	}
	/**
	 * 删除导入信息历史记录mstabletask,mstablecolumntask
	 * @param baseInfo
	 */
//	public void delHisMsTT(MsTableTask msTableTask){
//		String msTableTaskId = msTableTask.getTableId();
//		List<MsTableColumnsTask> msTableColumnTaskList = msTableColumnsTaskMapper.getTableColumnsTaskListByTableId(msTableTaskId);//导入EXCEL信息记录
//		for(Iterator iti=msTableColumnTaskList.iterator();iti.hasNext();){
//			MsTableColumnsTask mc = (MsTableColumnsTask)iti.next();
//		}
//	}
	
	/**
	 * 删除扫描历史记录
	 * @param scanTask
	 */
	public void delHistoryScan(ScanTask scanTask){
//		ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
//		if("2".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描,删除scanTaskId对应的所有表
//		}
		scanTaskTablesMapper.deleteByScanTaskId(scanTask.getScanTaskId());
		scanResultsMapper.deleteByTaskId(scanTask.getScanTaskId());
		scanTaskMapper.deleteByPrimaryKey(scanTask.getScanTaskId());
		
	}
	/**
	 * 删除任务历史记录
	 * @param taskId
	 */
	public void delHistoryPre(String taskId){
		List<TableTask>  list = tableTaskMapper.getTableTaskByTaskId(taskId);
		for(Iterator<TableTask> it= list.iterator();it.hasNext();){
			TableTask table = (TableTask) it.next();
			tableColumnsTaskMapper.deleteByTableId(table.getTableId());
			tableTaskMapper.deleteByPrimaryKey(table.getTableId());
		}
		List<MsTableTask> mlist = msTableTaskMapper.getMsTableTaskByTaskId(taskId);
		for(Iterator<MsTableTask> mit= mlist.iterator();mit.hasNext();){
			MsTableTask mtable = (MsTableTask) mit.next();
			msTableColumnsTaskMapper.deleteByTableId(mtable.getTableId());
			msTableTaskMapper.deleteByPrimaryKey(mtable.getTableId());
		}
		taskMapper.deleteByPrimaryKey(taskId);
	}
	/**
	 * 
	 * @param str
	 * @return
	 */
	public static InputStream string2InputStream(String str) {
		ByteArrayInputStream stream = new ByteArrayInputStream(str.getBytes());
		return stream;
	}
}