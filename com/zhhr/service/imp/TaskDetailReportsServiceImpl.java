package com.zhhr.service.imp;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.github.pagehelper.PageInfo;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TaskDetailReportsMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.service.TaskDetailReportsService;
import com.zhhr.util.DictUtil;

@Service("taskDetailReportsService")
public class TaskDetailReportsServiceImpl implements TaskDetailReportsService {
	
	@Resource
	private TaskDetailReportsMapper taskDetailReportsMapper;
	
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	
	@Override
	public PageInfo<Map<String,Object>> getTaskPage(String enforceStartDate,
			String enforceEndDate, String userId) {
		if(!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if(!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		List<Map<String,Object>> taskList= taskDetailReportsMapper.getTaskDetailPage(enforceStartDate,enforceEndDate);
		for(Map<String,Object> map:taskList){
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey((String)map.get("sourceId"));
			if(sourceDef!=null){
				map.put("sourceName", sourceDef.getName());
				map.put("dataBase",sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey((String)map.get("targetId"));
			if(targetDef!=null){
				map.put("targetName", targetDef.getName());
				map.put("dataBase",targetDef.getDataBase());
			}
		}
		PageInfo<Map<String,Object>> taskbeanpi = new PageInfo<Map<String,Object>>(taskList);
		taskbeanpi.setTotal(taskbeanpi.getTotal());
		return taskbeanpi;
	}
	
	
	@Override
		public ByteArrayOutputStream exportTaskDetailPdf(String[] ids) {
			ByteArrayOutputStream os = new ByteArrayOutputStream();
		try{
			//获取字典参数
			Map<String,String> statusMap = DictUtil.dicMap.get("taskStatus");
			Map<String,String> taskTypeMap = DictUtil.dicMap.get("taskType");
			//SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			List<Map<Integer, String>> headers = new ArrayList<Map<Integer,String>>();
		    //PdfFont titleFont = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H", false);
		    PdfFont cnFont = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H", false);	
		    
			Map<Integer, String> taskHeadMap = new HashMap<Integer, String>();//脱敏任务头集合
			Map<Integer, String> tableHeadMap = new HashMap<Integer, String>();//表任务头集合
			Map<Integer, String> columnHeadMap = new HashMap<Integer, String>();//列任务头集合
			taskHeadMap.put(0, "userLogin:创建用户");
			taskHeadMap.put(1, "taskName:任务名称");
			taskHeadMap.put(2, "sourceName:脱敏源");
			taskHeadMap.put(3, "targetName:目标");
			taskHeadMap.put(4, "startDate:开始时间");
			taskHeadMap.put(5, "endDate:结束时间");
			taskHeadMap.put(6, "timeDiffent:总共用时");	
			taskHeadMap.put(7, "status:任务状态");
			taskHeadMap.put(8, "taskType:类型");
			
			tableHeadMap.put(0, "tableName:表名称");
			tableHeadMap.put(1, "tableOwner:表所有者");
			tableHeadMap.put(2, "targetTableOwner:目标表所有者");
			tableHeadMap.put(3, "sourceCount:源行数");
			tableHeadMap.put(4, "targetCount:目标行数");
			tableHeadMap.put(5, "bussineType:业务类型");
			tableHeadMap.put(6, "maskWay:脱敏方式");	
			tableHeadMap.put(7, "startDate:开始时间");	
			tableHeadMap.put(8, "endDate:结束时间");	
			tableHeadMap.put(9, "timeDiffent:执行时长");	
			tableHeadMap.put(10, "status:任务状态");	
			tableHeadMap.put(11, "executeCondition:执行条件");	
		
			columnHeadMap.put(0, "seq:列序号");
			columnHeadMap.put(1, "columnName:列名");
			columnHeadMap.put(2, "dataType:值类型");
			columnHeadMap.put(3, "bussineType:业务类型");
			columnHeadMap.put(4, "pkFlag:是否主键");
			columnHeadMap.put(5, "securityRuleName:脱敏策略");
			columnHeadMap.put(6, "disableStatus:禁用状态");	
				
			headers.add(taskHeadMap);	
			headers.add(tableHeadMap);
			headers.add(columnHeadMap);
			
			//获取任务的数据
			List<Map<String,String>> taskMap = taskDetailReportsMapper.getTaskDetailByIds(ids);
			for(Map<String,String> map:taskMap){
				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(map.get("sourceId"));
				if(sourceDef!=null){
					map.put("sourceName", sourceDef.getName());
					map.put("dataBase",sourceDef.getDataBase());
				}
				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(map.get("targetId"));
				if(targetDef!=null){
					map.put("targetName", targetDef.getName());
				}
				map.put("status", statusMap.get(String.valueOf(map.get("status"))));
				map.put("taskType", taskTypeMap.get(map.get("taskType")));
			}
			PdfDocument pdfDocument = new PdfDocument(new PdfWriter(os));
			Document document = new Document(pdfDocument, PageSize.A4.rotate());
			
			//主任务列名
			List<String> headersName = new ArrayList<String>();
			List<String> headersCode = new ArrayList<String>();			
			for(String s : headers.get(0).values()){
				headersName.add(s.split(":")[1]);
				headersCode.add(s.split(":")[0]);
			}		
			//表任务列名
			List<String> headersName1 = new ArrayList<String>();
			List<String> headersCode1 = new ArrayList<String>();			
			for(String s : headers.get(1).values()){
				headersName1.add(s.split(":")[1]);
				headersCode1.add(s.split(":")[0]);
			}
			//列任务列名
			List<String> headersName2 = new ArrayList<String>();
			List<String> headersCode2 = new ArrayList<String>();			
			for(String s : headers.get(2).values()){
				headersName2.add(s.split(":")[1]);
				headersCode2.add(s.split(":")[0]);
			}
			if(taskMap!=null && taskMap.size()>0){
				Table table = new Table(headers.get(0).size());
				try {
					for(Map<String, String> task:taskMap){
						for(String headerName:headersName){//创建任务头
							table.addCell(new Cell().add(new Paragraph(headerName).setFont(cnFont)));
						}
						for(String key:headersCode){
							Object obj = task.get(key);
							String val = obj==null?"":obj.toString();
							if(key.equals("timeDiffent")){
								val = timeFormat(val);
							}							
							table.addCell(new Cell().add(new Paragraph(val).setFont(cnFont)));
						}
						Table table1 = new Table(headers.get(1).size());//表任务
						//根据任务id查询所有的表
						List<Map<String,String>> tableTasks = taskDetailReportsMapper.getTablesBytaskId(task.get("id"));
						for (Map<String, String> tableTaskMap : tableTasks) {
							if("MOVE".equals(tableTaskMap.get("bussineType"))){
								tableTaskMap.put("bussineType", "迁移");
							}else if("ZMOVE".equals(tableTaskMap.get("bussineType"))){
								tableTaskMap.put("bussineType", "子集迁移");
							}else if("ZMASK".equals(tableTaskMap.get("bussineType"))){
								tableTaskMap.put("bussineType", "子集脱敏");
							}else{
								tableTaskMap.put("bussineType", "脱敏");
							}
							tableTaskMap.put("status", statusMap.get(String.valueOf(tableTaskMap.get("status"))));
							String database = task.get("dataBase");
							if("ORACLE".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("oracle_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("DB2".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("db2_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("HIVE".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("hive_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("HIVE_XH".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("hive_xh_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("AS400".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("as400_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("GREENPLUM".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("gp_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("BM".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("bm_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("POSTGRESQL".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("postgresql_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("SQLSERVER".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("sqlServer_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("INFORMIX".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("informix_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("MYSQL".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("mysql_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("DB2DPF".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("db2dpf_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("SYBASE".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("sybase_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("GBASE".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("gbase_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else if("TERADATA".equalsIgnoreCase(database)){
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("teradata_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}else{
								tableTaskMap.put("maskWay", DictUtil.dicMap.get("file_maskWay").get(String.valueOf(tableTaskMap.get("maskWay"))));
							}
						}
						if(null != tableTasks && tableTasks.size() >0){
							for(Map<String, String> tableTask:tableTasks){
								for(String headerName:headersName1){//创建表任务头
									table1.addCell(new Cell().add(new Paragraph(headerName).setFont(cnFont)));
								}
								for(String key:headersCode1){
									Object obj =tableTask.get(key);
									String val = obj==null?"":obj.toString();
									if(key.equals("timeDiffent")){
										val = timeFormat(val);
									}							
									table1.addCell(new Cell().add(new Paragraph(val).setFont(cnFont)));
								}
								Table table2= new Table(headers.get(2).size());//列任务
								for(String headerName:headersName2){//创建列任务头
									table2.addCell(new Cell().add(new Paragraph(headerName).setFont(cnFont)));
								}
								//根据表任务id查询列任务
								List<Map<String,String>> colTasks = taskDetailReportsMapper.getColumnsByTableId(tableTask.get("tableId"));
								if(null != colTasks && colTasks.size() >0){
									for(Map<String, String> colTask:colTasks){
										for(String key:headersCode2){
											Object obj =colTask.get(key);
											String val = obj==null?"":obj.toString();
											table2.addCell(new Cell().add(new Paragraph(val).setFont(cnFont)));
										}
									}
								}
								table1.addCell(new Cell(1,headersName1.size()).add(table2));
							}
						}
						table.addCell(new Cell(1,headersName.size()).add(table1));
					}
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				document.add(table);
			}	
			PdfPTable suTtable = new PdfPTable(new float[]{100,100});
			PdfPCell subPdfCell = new PdfPCell(); 
			suTtable.addCell(subPdfCell);
			document.close();
		}catch(Exception e){
			e.printStackTrace();
		}
		return os;
	}
	
	private String timeFormat(String time){
		if(time != null && !"".equals(time)){
			long secTime = Long.parseLong(time); //秒
			long minTime = 0L; //分
			long hrTime = 0L; //小时
			if( secTime> 60) {
				minTime = (secTime/60);
				secTime = (secTime%60);
				if(minTime > 60) {
					hrTime = minTime/60;
					minTime = minTime%60;
	            }
			}
	        String result = Long.toString(secTime)+"秒";
	        if(minTime > 0) {
	        	result = Long.toString(minTime)+"分"+result;
	        }
	        if(hrTime > 0) {
	        	result = Long.toString(hrTime)+"小时"+result;
	        }
	        return result;
		}else{
			return "";
		}
	}
}
