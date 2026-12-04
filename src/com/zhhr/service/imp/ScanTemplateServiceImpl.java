/**
 * 
 */
package com.zhhr.service.imp;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TemplateElementGroupRelationMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.Task;
import com.zhhr.entity.TemplateElementGroupRelation;
import com.zhhr.entity.TemplateRelation;
import com.zhhr.entity.Users;
import com.zhhr.service.ScanTemplateService;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TemplateManagement;

/**
 * @author ibelieve
 * @date 2016-12-23 上午11:53:48
 */
@Service("ScanTemplateService")
public class ScanTemplateServiceImpl implements ScanTemplateService {

	
	@Resource
	private TemplateElementGroupRelationMapper templateElementGroupRelationMapper;  
	
	
	@Resource
	private ScanTemplateMapper scanTemplateMapper;  
	
	@Resource
	private TemplateRelationMapper templateRelationMapper;
	
	@Resource
	private SecurityRulesMapper  securityRulesMapper;
	
	@Resource
	private ElementSearchDetailsMapper elementSearchDetailsMapper;
	
	@Resource
	private TaskMapper taskMapper;
	
	@Resource
	private ScanTaskMapper scanTaskMapper;


	
	@Override
	public List<ScanTemplate> getTemplatePage(String templateName) {
		return scanTemplateMapper.getTemplatePage(templateName);
	}
	/**
	 * 添加模板
	 */
	@Transactional
	@Override
	public int saveTemplate(ScanTemplate scanTemplate, String elementIds,
			String securityRuleIds) {
		try {
			int num = scanTemplateMapper.insertSelective(scanTemplate);
			try {
				TemplateRelation templateRelation = new TemplateRelation();
				String[] eleArrIds = elementIds.split(",");
				String[] ruleArrIds = securityRuleIds.split(",");
				for (int i = 0; i < eleArrIds.length; ++i)
				{
					templateRelation.setId(UUIDUtil.getUUID());
					templateRelation.setCreatedBy(scanTemplate.getCreatedBy());
					templateRelation.setCreationDate(scanTemplate.getCreationDate());
					templateRelation.setDescription(scanTemplate.getDescription());
					templateRelation.setStatus(0);
					templateRelation.setTemplateId(scanTemplate.getTemplateId());
					templateRelation.setElementId(eleArrIds[i]);
					templateRelation.setSecurityRuleId(ruleArrIds[i]);
					templateRelation.setAttribute1(String.valueOf(i));
					templateRelationMapper.insertSelective(templateRelation);
				}
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}
			return num;
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}
		
	}

	/**
	 * 删除
	 */
	@Transactional
	@Override
	public int deleteByPrimaryKey(String ids) {
		
		/**
		 * HD_SCAN_TASK    HD_TASK   删除模板的时候要判断这两张表是否用到,要是用到就禁止删除
		 */
		String[] arrIds = ids.split(",");
		try {
			//先查询两张表中是否用到
			for(String templateId:arrIds){
				List<Task> taskList = taskMapper.selectByTemplateId(templateId);
				List<ScanTask> scanTaskList = scanTaskMapper.selectByTemplate(templateId);
				if((taskList != null && taskList.size()>0)|| (scanTaskList != null && scanTaskList.size()>0)){
					return -1;
				}
			}
			int count = templateRelationMapper.deleteByTemId(arrIds);
			
			templateElementGroupRelationMapper.deleteBytemplateIds(arrIds);
			if(count>0){
				return scanTemplateMapper.deleteByPrimaryKey(arrIds);
			}else{
				return 0;
			}
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}
		
	}
	/**
	 * 根据主键ID查询
	 */
	@Override
	public ScanTemplate getSecurityRuleByPrimaryKey(String templateId) {

		return scanTemplateMapper.selectByPrimaryKey(templateId);
	}
	
	/**
	 * 获取TemplateManagement包装类型
	 */
	public TemplateManagement getElementAndRuleById(String templateId){
		
		TemplateManagement templateManagement = new TemplateManagement();
		ScanTemplate scanTemplate = scanTemplateMapper.selectByPrimaryKey(templateId);
		templateManagement.setTemplateId(scanTemplate.getTemplateId());
		templateManagement.setTemplateName(scanTemplate.getTemplateName());
		templateManagement.setDescription(scanTemplate.getDescription());
		List<TemplateRelation> relationList = templateRelationMapper.getElementAndRuleById(templateId);
		for (TemplateRelation templateRelation : relationList) {
			String securityRuleId  = templateRelation.getSecurityRuleId();
			String elementId  = templateRelation.getElementId();
			SecurityRules  securityRules = securityRulesMapper.selectByPrimaryKey(securityRuleId);
			if(securityRules != null){
				templateManagement.getRuleList().add(securityRules);
			}
			ElementSearchDetails elementSearchDetails = elementSearchDetailsMapper.selectByPrimaryKey(elementId);
			templateManagement.getElementList().add(elementSearchDetails);
		}
		return templateManagement;
	}
	
	/**
	 * 根据主键Id查询ScanTemplate
	 */
	@Override
	public ScanTemplate getScanTemplateByPrimaryKey(String templateId) {
		return scanTemplateMapper.selectByPrimaryKey(templateId);
	}
	/**
	 * 根据id更新模板
	 */
	@Transactional
	@Override
	public int updateByPrimaryKeySelective(ScanTemplate template,
			String elementIds, String securityRuleIds) {
		
			List<Task> taskList = taskMapper.selectByTemplateId(template.getTemplateId());
			List<ScanTask> scanTaskList = scanTaskMapper.selectByTemplate(template.getTemplateId());
			String[] eleArrIds = elementIds.split(",");
			String[] ruleArrIds = securityRuleIds.split(",");
			if((taskList != null && taskList.size()>0)||(scanTaskList != null && scanTaskList.size()>0)){
				List<TemplateRelation> temps = templateRelationMapper.getElementAndRuleById(template.getTemplateId());
				if(eleArrIds.length < temps.size()){
					return -1;
				}
				List<String> eles = Arrays.asList(eleArrIds);
				List<String> rules = Arrays.asList(ruleArrIds);
				for (TemplateRelation temp : temps) {
					if(!eles.contains(temp.getElementId()) || !rules.contains(temp.getSecurityRuleId())){
						return -1;
					}
				}
			}
			int num = scanTemplateMapper.updateByPrimaryKeySelective(template);
			try {
				String [] arr = new String[1];
				arr[0] = template.getTemplateId();
				templateRelationMapper.deleteByTemId(arr);
				TemplateRelation templateRelation = new TemplateRelation();
				for (int i = 0; i < eleArrIds.length; ++i)
				{
					templateRelation.setId(UUIDUtil.getUUID());
					templateRelation.setCreatedBy(template.getTemplateId());
					templateRelation.setCreationDate(template.getLastUpdatedDate());
					templateRelation.setDescription(template.getDescription());
					templateRelation.setStatus(0);
					templateRelation.setTemplateId(template.getTemplateId());
					templateRelation.setElementId(eleArrIds[i]);
					templateRelation.setSecurityRuleId(ruleArrIds[i]);
					templateRelation.setAttribute1(String.valueOf(i));
					templateRelationMapper.insertSelective(templateRelation);
				}
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}
			return num;
		} 
	
	/**
	 * 根据模板名称查询模板
	 */
	@Override
	public List<ScanTemplate> queryByTemplateName(String templateName) {
		
		return scanTemplateMapper.queryByTemplateName(templateName);
	}
	@Override
	public List<Map<String, String>> getSecurityNameAll() {		
		return securityRulesMapper.getSecurityNameAll();
	}
	@Override
	public String writetoexcel(Map<String, List<String>>idNameWrite, HttpServletRequest request, HttpServletResponse response,List<String>nameList) {
//		public String writetoexcel(String modeId, String templateName, List<String> id_nameList, HttpServletRequest request, HttpServletResponse response) {
		String msg=null;
		File newFile = createNewFile();
		String newfile = newFile.getPath();
		String modeId="";String templateName="";List<String> id_nameList=new ArrayList<String>();
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		// 1----写入excel模板 -------newFile
		String extName = ExcelUtil.getExtensionName(newfile).toUpperCase();
		if ("XLSX".equals(extName)) {
			InputStream is = null;
			XSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				msg="读取模板文件导出失败!";
				e1.printStackTrace();
				return msg;
			}
			try {
				workbook = new XSSFWorkbook(is);
				if(nameList.size()==1){
					workbook.setSheetName(0, nameList.get(0));
				}else {
					for (int i = 0; i < nameList.size(); i++) {
						if(i==(nameList.size()-1)){
							copySheet(workbook, nameList.get(i),true);														
						}else {
							copySheet(workbook, nameList.get(i),false);							
						}
					}
				}
			} catch (IOException e1) {
				msg="创建XSSFWorkbook失败!";
				e1.printStackTrace();
				return msg;
			}
			XSSFSheet sheet = null;
			// 创建单元格样式对象
			XSSFCellStyle borderStyle = (XSSFCellStyle) workbook.createCellStyle();
			borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
			borderStyle.setBorderTop(CellStyle.BORDER_THIN);
			borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
			borderStyle.setBorderRight(CellStyle.BORDER_THIN);
			
			//elementId+"&"+elementName+"&"+securityRuleId+"&"+securityRuleName;
		//	String elementId ;
			String elementName;
		//	String securityRuleId;
			String securityRuleName;
			try {
				for (Map.Entry<String, List<String>>entry:idNameWrite.entrySet()) {
					//System.out.println("key="+entry.getKey()+"value="+entry.getValue());
					String[] idName = entry.getKey().split("#,#");
					templateName=idName[1];
					modeId=idName[0];
					id_nameList=entry.getValue();
					sheet = workbook.getSheet(templateName);   				
				if (sheet != null) {
					sheet.getRow(0).getCell(1).setCellValue(templateName);
					sheet.getRow(0).getCell(3).setCellValue(modeId);
					//sheet.getRow(0).getCell(4).setCellValue(modeId);
					if (id_nameList.size() > 0) {
						Object[] arr = id_nameList.toArray();
						for (int i = 0; i < arr.length; i++) {
							String ss = (String) arr[i];
							String[] split = ss.split("&");
							//elementId=split[0];
							elementName=split[1];
							//securityRuleId=split[2];
							securityRuleName=split[3];
							if(sheet.getRow(i+2)==null){
								XSSFRow row = sheet.createRow(i + 2);
								//XSSFCell cell = row.createCell(0);
								XSSFCell cell1 = row.createCell(0);
							//	XSSFCell cell2 = row.createCell(2);
								XSSFCell cell3 = row.createCell(1);
							//	cell.setCellValue(elementId);
								cell1.setCellValue(elementName);								
							//	cell2.setCellValue(securityRuleId);								
								cell3.setCellValue(securityRuleName);								
							}else {
							//	sheet.getRow(i+2).getCell(0).setCellValue(elementId);
								sheet.getRow(i+2).getCell(0).setCellValue(elementName);								
							//	sheet.getRow(i+2).getCell(2).setCellValue(securityRuleId);								
								sheet.getRow(i+2).getCell(1).setCellValue(securityRuleName);								
							}
						}
					}
				}
				}
				try {
					workbook.write(os);
				} catch (Exception e) {
					msg="Workbook写入失败!";
					e.printStackTrace();
					return msg;
				}
			} catch (Exception e) {
				msg="解析XLSX格式文件失败!";
				e.printStackTrace();
				return msg;
			}
		} else if ("XLS".equals(extName)) {
			InputStream is = null;
			HSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				msg="读取模板文件失败!";
				e1.printStackTrace();
				return msg;
			}
			try {
				workbook = new HSSFWorkbook(is);
			} catch (IOException e1) {
				msg="创建HSSFWorkbook失败!";
				e1.printStackTrace();
				return msg;
			}
			HSSFSheet sheet = null;
			sheet = workbook.getSheetAt(0);
			HSSFCellStyle cellStyle = workbook.createCellStyle();
			cellStyle.setBorderBottom(CellStyle.BORDER_THIN);
			cellStyle.setBorderTop(CellStyle.BORDER_THIN);
			cellStyle.setBorderLeft(CellStyle.BORDER_THIN);
			cellStyle.setBorderRight(CellStyle.BORDER_THIN);
			//elementId+"&"+elementName+"&"+securityRuleId+"&"+securityRuleName;
		//	String elementId ;
			String elementName;
		//	String securityRuleId;
			String securityRuleName;
			try {
				if (sheet != null) {
					sheet.getRow(0).getCell(1).setCellValue(templateName);
					sheet.getRow(0).getCell(3).setCellValue(modeId);
					//sheet.getRow(0).getCell(4).setCellValue(modeId);
					if (id_nameList.size() > 0) {
						Object[] arr = id_nameList.toArray();
						for (int i = 0; i < arr.length; i++) {
							String ss = (String) arr[i];
							String[] split = ss.split("&");
						//	elementId=split[0];
							elementName=split[1];
							//securityRuleId=split[2];
							securityRuleName=split[3];
							if(sheet.getRow(i+2)==null){
								HSSFRow row = sheet.createRow(i + 2);
								//HSSFCell cell = row.createCell(0);
								HSSFCell cell1 = row.createCell(0);
								//HSSFCell cell2 = row.createCell(2);
								HSSFCell cell3 = row.createCell(1);
								//cell.setCellValue(elementId);
								cell1.setCellValue(elementName);								
								//cell2.setCellValue(securityRuleId);								
								cell3.setCellValue(securityRuleName);								
							}else {
								//sheet.getRow(i+2).getCell(0).setCellValue(elementId);
								sheet.getRow(i+2).getCell(0).setCellValue(elementName);								
								//sheet.getRow(i+2).getCell(2).setCellValue(securityRuleId);								
								sheet.getRow(i+2).getCell(1).setCellValue(securityRuleName);								
							}
						}
					}
					try {
						workbook.write(os);
					} catch (Exception e) {
						msg="workbook 写入失败!";
						e.printStackTrace();
						return msg;
					}
				}
			} catch (Exception e) {
				msg="解析XLS格式文件失败!";
				e.printStackTrace();
				return msg;
			}

		}
		try {
			byte[] content = os.toByteArray();
			InputStream ins = new ByteArrayInputStream(content);
			// 设置response参数，可以打开下载页面
			response.reset();
			response.setContentType("application/vnd.ms-excel;charset=utf-8");
		//	String newName = URLEncoder.encode("exportxml" + System.currentTimeMillis() + ".xlsx", "UTF-8");
			String newName = URLEncoder.encode("templateExport" + System.currentTimeMillis() + ".xlsx", "UTF-8");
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
				// Simple read/write loop.
				while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
					bos.write(buff, 0, bytesRead);
				}
				out.flush();
			} catch (Exception e) {
				msg=e.toString();
				e.printStackTrace();
				return msg;
			} finally {
				if (bis != null)
					bis.close();
				if (bos != null)
					bos.close();
				if (os != null)
					os.close();
			}
		} catch (Exception e) {
		    msg="下载文件时异常!";
			e.printStackTrace();
			System.out.println(msg);
			return msg;
		}
		deleteFile(newFile);	
		return msg;
	}
	@Override
	public String getExcelData(String exName, MultipartFile uploadfile,Users user) {
		String msg="";
		String templateName="";
		String templateId=null;
		List<String>dataEleRule=new ArrayList<String>();
		List<String>importEleRule=new ArrayList<String>();
		boolean isUsing=false;
		boolean nameExist=false;
		Set<String> listSheet = new HashSet<String>();
		ScanTemplate scanTemplate=new ScanTemplate();
		String sheetName = getSheet(exName, uploadfile,user);
		if(!sheetName.endsWith("&,&")){
			return sheetName;
		}else {
			InputStream ins = null;
			 XSSFWorkbook xwb =null;
			 Workbook wb = null;
			try {
				 ins = uploadfile.getInputStream();
		   if ("XLSX".equalsIgnoreCase(exName)) {
			   xwb = new XSSFWorkbook(ins); 					 
			}else if("XLS".equalsIgnoreCase(exName)){
                   wb = new HSSFWorkbook(ins);
			}
		   sheetName=sheetName.substring(0,sheetName.length()-3);
		   String[] sheetNames = sheetName.split("&,&");
			for (int inum = 0; inum < sheetNames.length; inum++) {
 if ("XLSX".equalsIgnoreCase(exName)) {
				try {					
					// 获取第一个sheet页
					//XSSFSheet sheet = xwb.getSheetAt(inum);
					XSSFSheet sheet = xwb.getSheet(sheetNames[inum]);				
					XSSFCell cell0 = sheet.getRow(0).getCell(1);// 模板名称					
					int type = cell0.getCellType();
					if (type == XSSFCell.CELL_TYPE_STRING) {
						templateName = cell0.getStringCellValue();//模板名称
						if (templateName == null || "".equals(templateName)) {
							msg="模板名称不能为空!";
							return msg;
						}
						//1,如果没有被引用随便改    2，如果有引用，与之前的敏感信息做校验，只能多不能少
						List<ScanTemplate> allTemplate = scanTemplateMapper.getAllTemplate();					
						//是否存在
						for (int i = 0; i < allTemplate.size(); i++) {
							if(allTemplate.get(i).getTemplateName().trim().equals(templateName.trim())){
								nameExist=true;
								templateId=allTemplate.get(i).getTemplateId();
								scanTemplate=allTemplate.get(i);
							}
						}
						//是否引用
                         List<ScanTemplate> scanlist = scanTemplateMapper.getScanTaskHd_db_scan_template();
                         for (int i = 0; i < scanlist.size(); i++) {
							if(scanlist.get(i).getTemplateName().trim().equals(templateName.trim())){
								isUsing=true;
								dataEleRule=getElementRule(templateId);
							}
						}
					} else if (type == XSSFCell.CELL_TYPE_BLANK) {
						msg="首行第2列输入模板名称不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					templateName = templateName.trim();
					// 获取最后一行行数
					int rowNum = sheet.getLastRowNum()+1;
					String sumString = null;
					if (rowNum > 2) {						
						int cellTypeSheet2 = 0;
						// 遍历行
						for (int i = 2; i <rowNum; i++) {
							// excel表中第一列有为空的行,停止读取excel文件							
							if(sheet.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(0).setCellType(XSSFCell.CELL_TYPE_STRING);
							}else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
									|| sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {
								//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
								break;
							}
							String s0 = null;
							cellTypeSheet2 = sheet.getRow(i).getCell(0).getCellType();
							if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
								s0 = sheet.getRow(i).getCell(0).getStringCellValue();
							} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
								msg="模板信息sheet页 A" + (i)+ "请输入文本格式不能为空";
								s0 = "";
								return msg;
							} else {
								msg="模板信息sheet页 A" + (i)+ "请输入文本格式";
								s0 = "";
								return msg;
							}
							
							String s1 = null;
							cellTypeSheet2 = sheet.getRow(i).getCell(1).getCellType();
							if(sheet.getRow(i).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
							}
							if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
								s1 = sheet.getRow(i).getCell(1).getStringCellValue();
							} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
								msg="模板信息sheet页 A" + (i)+ "请输入文本格式不能为空";
								s1 = "";
								return msg;
							} else {
								msg="模板信息sheet页 A" + (i)+ "请输入文本格式";
								s1 = "";
								return msg;
							}
							if (s0 != null && !s0.equals("") && s1 != null && !s1.equals("")) {
								//敏感信息 及算法数据库是否存在 
								// String id_name=elementId+"&"+elementName+"&"+securityRuleId+"&"+securityRuleName;
								String securityRulesId = securityRulesMapper.getSecurityRuleIdByName(s1);
								if(securityRulesId==null){
									return s1+"算法不存在";
								}
								String elementId = elementSearchDetailsMapper.getElementIdByName(s0);
								if(elementId==null){
									return s0+"敏感信息不存在";
								}
								if(true){
									sumString = elementId.trim()+","+s0.trim() + "," +securityRulesId.trim()+","+ s1.trim();							
									listSheet.add(sumString);									
								}
						   }
						}
					}
				} catch (Exception e) {
					e.printStackTrace();
					msg="导入失败!";
					return msg;
				}finally{
					try {
						if (ins != null) {
							ins.close();
						}
					} catch (Exception e2) {
						e2.printStackTrace();
					}
				}
			}else if("XLS".equalsIgnoreCase(exName)){
				// 获取第一个sheet页
//				HSSFSheet sheet = (HSSFSheet) wb.getSheetAt(inum);
				HSSFSheet sheet = (HSSFSheet) wb.getSheet(sheetNames[inum]);
				HSSFCell cell0 = sheet.getRow(0).getCell(1);// 模板名称					
				int type = cell0.getCellType();
				if (type == HSSFCell.CELL_TYPE_STRING) {
					templateName = cell0.getStringCellValue();//模板名称
					if (templateName == null || "".equals(templateName)) {
						msg="模板名称不能为空!";
						return msg;
					}
					//1,如果没有被引用随便改    2，如果有引用，与之前的敏感信息做校验，只能多不能少
					List<ScanTemplate> allTemplate = scanTemplateMapper.getAllTemplate();									
				
					//是否存在
					for (int i = 0; i < allTemplate.size(); i++) {
						if(allTemplate.get(i).getTemplateName().trim().equals(templateName.trim())){
							nameExist=true;
							templateId=allTemplate.get(i).getTemplateId();
							scanTemplate=allTemplate.get(i);
						}
					}
					//是否引用
                     List<ScanTemplate> scanlist = scanTemplateMapper.getScanTaskHd_db_scan_template();
                     for (int i = 0; i < scanlist.size(); i++) {
						if(scanlist.get(i).getTemplateName().trim().equals(templateName.trim())){
							isUsing=true;
							dataEleRule=getElementRule(templateId);
						}
					}
				} else if (type == HSSFCell.CELL_TYPE_BLANK) {
					msg="首行第2列输入模板名称不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				templateName = templateName.trim();
				// 获取最后一行行数
				int rowNum = sheet.getLastRowNum()+1;
				String sumString = null;
				if (rowNum > 2) {						
					int cellTypeSheet2 = 0;
					// 遍历行
					for (int i = 2; i <rowNum; i++) {
						// excel表中第一列有为空的行,停止读取excel文件							
						if(sheet.getRow(i).getCell(0).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
							sheet.getRow(i).getCell(0).setCellType(HSSFCell.CELL_TYPE_STRING);
						}else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {
							//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
							break;
						}
						String s0 = null;
						cellTypeSheet2 = sheet.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s0 = sheet.getRow(i).getCell(0).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							msg="模板信息sheet页 A" + (i)+ "请输入文本格式不能为空";
							s0 = "";
							return msg;
						} else {
							msg="模板信息sheet页 A" + (i)+ "请输入文本格式";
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
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							msg="模板信息sheet页 A" + (i)+ "请输入文本格式不能为空";
							s1 = "";
							return msg;
						} else {
							msg="模板信息sheet页 A" + (i)+ "请输入文本格式";
							s1 = "";
							return msg;
						}
						if (s0 != null && !s0.equals("") && s1 != null && !s1.equals("")) {
							//敏感信息 及算法数据库是否存在 
							// String id_name=elementId+"&"+elementName+"&"+securityRuleId+"&"+securityRuleName;
							String securityRulesId = securityRulesMapper.getSecurityRuleIdByName(s1);
							if(securityRulesId==null){
								return s1+"算法不存在";
							}
							String elementId = elementSearchDetailsMapper.getElementIdByName(s0);
							if(elementId==null){
								return s0+"敏感信息不存在";
							}
							if(true){
								sumString = elementId.trim()+","+s0.trim() + "," +securityRulesId+","+ s1.trim();							
								listSheet.add(sumString);									
							}
						}
					}

				}
			}
		///////////////////////////////////////////////////////	
			//敏感信息存在不能重复添加  以去除重叠
			Set<String>set=new HashSet<String>();
			for(String value:listSheet){
				String elementName=value.split(",")[1].trim();
				if(set.contains(elementName)){
					return "敏感信息重复"+elementName;
				}else{
					set.add(elementName);
				}
			}
			//存在 引用 存在 不引用
			if(nameExist){
				if(isUsing){
					//存在的敏感信息
					Set<String>contain=new HashSet<String>();
					Set<String>newName=new HashSet<String>();
					for (int i0 = 0; i0 <dataEleRule.size(); i0++) {
						newName.add(dataEleRule.get(i0));
                          String elementName=dataEleRule.get(i0).split(",")[1].trim();
                          contain.add(elementName);
                          String ruleName=dataEleRule.get(i0).split(",")[3].trim();
                        //  exist.add(elementName);
                          for (String v:listSheet) {
                        	  String ele=v.split(",")[1].trim();
                              String rule=v.split(",")[3].trim();
                              if(ele.equals(elementName)&&!(rule.equals(ruleName))){
                            	  return elementName+"敏感信息存在"+rule;
                              }
                          }
					}
					//应该导入的
					for(String value:listSheet){
						newName.add(value);				
					}
					for (String v:newName) {
						importEleRule.add(v);
					}
				}else {
					//删除原来
					if(templateId!=null){
						int num =deleteByPrimaryKey(templateId);
						nameExist=false;
                       if(num!=1){
							return "已绑定要删除的模板!";
						}
					}
					for (String v:listSheet) {
						importEleRule.add(v);
					}
				}
			}else {
				for (String v:listSheet) {
					importEleRule.add(v);
				}
			}	
			//将读取到数据转成数组
			if(importEleRule.size()==0){
				msg="import信息为空或已存在重复";
				return msg;
			}		
		///////////////////////////////////////////////////////////////	
			//开始import 
			msg+=importExcelToDB(templateName,importEleRule,nameExist,user,scanTemplate);
			importEleRule=new ArrayList<String>();
			nameExist=false;
			listSheet=new HashSet<String>();
			scanTemplate=new ScanTemplate();
			isUsing=false;
			dataEleRule=new ArrayList<String>();
		}
	 ////批量导底部			
			} catch (Exception e) {
				e.printStackTrace();
				msg="导入失败!";
				return msg;
			}finally{
				try {
					if (ins != null) {
						ins.close();
					}
				} catch (Exception e2) {
					e2.printStackTrace();
				}
			}
	}
		return msg;
	}
	@Override
	public List<String> getwritetoexcel(String modeId) {
		//1,第一行：模板名称，模板id  2,第二行：开始，敏感信息，算法信息
		List<String>id_nameList=new ArrayList<String>();
		List<TemplateRelation> relationList = templateRelationMapper.getElementAndRuleById(modeId);
		for (TemplateRelation templateRelation : relationList) {
			String securityRuleId  = templateRelation.getSecurityRuleId();
			String elementId  = templateRelation.getElementId();
			SecurityRules  securityRules = securityRulesMapper.selectByPrimaryKey(securityRuleId);
            String securityRuleName = securityRules.getSecurityRuleName();
			ElementSearchDetails elementSearchDetails = elementSearchDetailsMapper.selectByPrimaryKey(elementId);
            String elementName = elementSearchDetails.getElementName();
            String id_name=elementId+"&"+elementName+"&"+securityRuleId+"&"+securityRuleName;
            id_nameList.add(id_name);
		}
		return id_nameList;
	}
	@Override
	public String getTemplateName(String modeId) {
		return scanTemplateMapper.selectByPrimaryKey(modeId).getTemplateName();
	}
	/////////////////////////	
	private List<String> getElementRule(String templateId){
		List<String>id_nameList=new ArrayList<String>();
		List<TemplateRelation> relationList = templateRelationMapper.getElementAndRuleById(templateId);
		for (TemplateRelation templateRelation : relationList) {
			String securityRuleId  = templateRelation.getSecurityRuleId();
			String elementId  = templateRelation.getElementId();
			SecurityRules  securityRules = securityRulesMapper.selectByPrimaryKey(securityRuleId);
            String securityRuleName = securityRules.getSecurityRuleName();
			ElementSearchDetails elementSearchDetails = elementSearchDetailsMapper.selectByPrimaryKey(elementId);
            String elementName = elementSearchDetails.getElementName();
            String id_name=elementId.trim()+","+elementName.trim()+","+securityRuleId.trim()+","+securityRuleName.trim();
            id_nameList.add(id_name);
		}
		return id_nameList;
	}
	private String importExcelToDB(String templateName, List<String> importEleRule,boolean nameExist,Users user,ScanTemplate scanTemplate) {
		 //nameexist true update  false add
		String elementIds="";
		String securityRuleIds="";
		for (int i = 0; i < importEleRule.size(); i++) {
			String[] split = importEleRule.get(i).split(",");
			elementIds+=split[0]+",";
			securityRuleIds+=split[2]+",";
		}
		if(elementIds.length()>0&&securityRuleIds.length()>0){
			elementIds=elementIds.substring(0,elementIds.length()-1);
			securityRuleIds=securityRuleIds.substring(0,securityRuleIds.length()-1);
		}else {
			return "添加异常";
		}
		if(nameExist){
			//update
			        scanTemplate.setLastUpdatedDate(new Date());
			        scanTemplate.setLastUpdatedBy(user.getUserId());
				int num = updateByPrimaryKeySelective(scanTemplate,elementIds,securityRuleIds);
				if(num==1){
				return "";//"修改成功";
			}else if(num==-1){
					return "禁止删除已存在的敏感信息!请检查模板是否被任务占用!";
				}else{
					return "修改失败";
				}
		}else {
			//add
			try {
				scanTemplate.setTemplateId(UUIDUtil.getUUID());
				scanTemplate.setCreationDate(new Date());
				scanTemplate.setLastUpdatedDate(new Date());
				scanTemplate.setCreatedBy(user.getUserId());
				scanTemplate.setProperty(1);
				scanTemplate.setTemplateName(templateName);
				int num = saveTemplate(scanTemplate,elementIds,securityRuleIds);
				if(num==1){
					return "";//"添加成功";
				}else{
					return "添加失败";
				}
			} catch (Exception e) {
				e.printStackTrace();
			 return "添加失败";
			}
		}
	}
	private File createNewFile() {
		// 读取模板，并赋值到新文件
		// 文件模板路径
		String string = ScanTemplateServiceImpl.class.getResource("").getFile();
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//templateExport.xlsx");
		String realPath = string + "//moban";
		// 新的文件名
		String newFileName = "temp" + System.currentTimeMillis() + ".xlsx";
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
	private void copySheet( Workbook workbook,String templateName,boolean flag) {
		
		  //单元格合并  
      CellRangeAddress region = null;  
      Sheet sheet1 = workbook.getSheetAt(0);  
      Sheet sheet2 = workbook.createSheet(templateName);  
      for (int i = 0; i < sheet1.getNumMergedRegions(); i++) {  
          region = sheet1.getMergedRegion(i);  
          if ((region.getFirstColumn() >= sheet1.getFirstRowNum())  
                  && (region.getLastRow() <= sheet1.getLastRowNum())) {  
              sheet2.addMergedRegion(region);  
          }  
      }  

      //复制内容  
      Row rowFrom = null;  
      Row rowTo = null;  
      Cell cellFrom = null;  
      Cell cellTo = null;  
      for (int i = sheet1.getFirstRowNum(); i <=sheet1.getLastRowNum(); i++) {  
          rowFrom = sheet1.getRow(i);  
          if (null == rowFrom){  continue;  }                    
          rowTo = sheet2.createRow(i);  
          rowTo.setHeight(rowFrom.getHeight());  
          for (int j = 0; j < rowFrom.getLastCellNum(); j++) {  
              sheet2.setColumnWidth(j, sheet1.getColumnWidth(j)); 
              if(null != sheet1.getColumnStyle(j)){  
                  sheet2.setDefaultColumnStyle(j, sheet1.getColumnStyle(j));  
              }                       
              cellFrom = rowFrom.getCell(j);  
              if (null == cellFrom){   continue;   }                        
              cellTo = rowTo.createCell(j);  
              cellTo.setCellStyle(cellFrom.getCellStyle());  
              cellTo.setCellType(cellFrom.getCellType());                        
              if(Cell.CELL_TYPE_STRING == cellFrom.getCellType()){  
                  cellTo.setCellValue(cellFrom.getStringCellValue());  
              }else if(Cell.CELL_TYPE_NUMERIC == cellFrom.getCellType()){  
                  cellTo.setCellValue(cellFrom.getNumericCellValue());  
              }  
          }  
      }  

      sheet2.setDisplayGridlines(true);// 
      if(flag){
    	  workbook.removeSheetAt(0);
      }
	}
	private String getSheet(String exName, MultipartFile uploadfile,Users user){
		int sheetNum=0;
		String msg="";
		String names="";
		//sheetname与模板名称一致
		try {
			InputStream ins = uploadfile.getInputStream();
			if ("XLSX".equalsIgnoreCase(exName)) {
				XSSFWorkbook xwb = new XSSFWorkbook(ins);
				String sheetName = "";
				String temName = "";
				sheetNum=xwb.getNumberOfSheets();	
				for (int i = 0; i <sheetNum; i++) {
					sheetName = xwb.getSheetName(i);
					temName=xwb.getSheetAt(i).getRow(0).getCell(1).getStringCellValue();
					if(sheetName.trim().equals(temName.trim())){
					    names+=sheetName.trim()+"&,&";
					}else {
						msg+="sheet名称:"+sheetName+" 与模板名称:"+temName+"不一致";						
					}
				}
				ins.close();
			}else if ("XLS".equalsIgnoreCase(exName)) {				
			    Workbook xwb = new HSSFWorkbook(ins);
				sheetNum = xwb.getNumberOfSheets();
				String sheetName = "";
				String temName = "";
				sheetNum=xwb.getNumberOfSheets();	
				for (int i = 0; i <sheetNum; i++) {
					sheetName = xwb.getSheetName(i);
					temName=xwb.getSheetAt(i).getRow(0).getCell(1).getStringCellValue();
					if(sheetName.trim().equals(temName.trim())){
					    names+=sheetName.trim()+"&,&";
					}else {
						msg+="sheet名称:"+sheetName+" 与模板名称:"+temName+"不一致";						
					}
				}
				ins.close();
			}			
		} catch (Exception e) {
			return msg+=exName.toString();
		}
       if("".equals(msg)||msg.length()<1){
    	   //预处理
    	   String ms=preImport(exName, uploadfile, user, names);
    	   if("".equals(ms.trim())||ms.trim().length()<1){
    		   return names;    		   
    	   }else {
			return ms;
		}
       }else {
    	   return msg;		
	}
	}
	private String preImport(String exName, MultipartFile uploadfile,Users user,String sheetName) {
		String msg="";
		String templateName="";
		String templateId=null;
		List<String>dataEleRule=new ArrayList<String>();
		List<String>importEleRule=new ArrayList<String>();
		boolean isUsing=false;
		boolean nameExist=false;
		Set<String> listSheet = new HashSet<String>();
			InputStream ins = null;
			 XSSFWorkbook xwb =null;
			 Workbook wb = null;
			try {
				 ins = uploadfile.getInputStream();
		   if ("XLSX".equalsIgnoreCase(exName)) {
			   xwb = new XSSFWorkbook(ins); 					 
			}else if("XLS".equalsIgnoreCase(exName)){
                   wb = new HSSFWorkbook(ins);
			}
		   sheetName=sheetName.substring(0,sheetName.length()-3);
		   String[] sheetNames = sheetName.split("&,&");
			for (int inum = 0; inum < sheetNames.length; inum++) {
 if ("XLSX".equalsIgnoreCase(exName)) {				
					// 获取第一个sheet页
					//XSSFSheet sheet = xwb.getSheetAt(inum);
					XSSFSheet sheet = xwb.getSheet(sheetNames[inum]);				
					XSSFCell cell0 = sheet.getRow(0).getCell(1);// 模板名称					
					int type = cell0.getCellType();
					if (type == XSSFCell.CELL_TYPE_STRING) {
						templateName = cell0.getStringCellValue();//模板名称
						if (templateName == null || "".equals(templateName)) {
							msg="模板名称不能为空!";
							return msg;
						}
						//1,如果没有被引用随便改    2，如果有引用，与之前的敏感信息做校验，只能多不能少
						List<ScanTemplate> allTemplate = scanTemplateMapper.getAllTemplate();					
						//是否存在
						for (int i = 0; i < allTemplate.size(); i++) {
							if(allTemplate.get(i).getTemplateName().trim().equals(templateName.trim())){
								nameExist=true;
								templateId=allTemplate.get(i).getTemplateId();
							}
						}
						//是否引用
                         List<ScanTemplate> scanlist = scanTemplateMapper.getScanTaskHd_db_scan_template();
                         for (int i = 0; i < scanlist.size(); i++) {
							if(scanlist.get(i).getTemplateName().trim().equals(templateName.trim())){
								isUsing=true;
								dataEleRule=getElementRule(templateId);
							}
						}
					} else if (type == XSSFCell.CELL_TYPE_BLANK) {
						msg="首行第2列输入模板名称不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					templateName = templateName.trim();
					// 获取最后一行行数
					int rowNum = sheet.getLastRowNum()+1;
					String sumString = null;
					if (rowNum > 2) {						
						int cellTypeSheet2 = 0;
						// 遍历行
						for (int i = 2; i <rowNum; i++) {
							// excel表中第一列有为空的行,停止读取excel文件							
							if(sheet.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(0).setCellType(XSSFCell.CELL_TYPE_STRING);
							}else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
									|| sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {
								//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
								break;
							}
							String s0 = null;
							cellTypeSheet2 = sheet.getRow(i).getCell(0).getCellType();
							if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
								s0 = sheet.getRow(i).getCell(0).getStringCellValue();
							} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
								msg="模板信息sheet页 A" + (i)+ "请输入文本格式不能为空";
								s0 = "";
								return msg;
							} else {
								msg="模板信息sheet页 A" + (i)+ "请输入文本格式";
								s0 = "";
								return msg;
							}
							
							String s1 = null;
							cellTypeSheet2 = sheet.getRow(i).getCell(1).getCellType();
							if(sheet.getRow(i).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
								sheet.getRow(i).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
							}
							if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
								s1 = sheet.getRow(i).getCell(1).getStringCellValue();
							} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
								msg="模板信息sheet页 A" + (i)+ "请输入文本格式不能为空";
								s1 = "";
								return msg;
							} else {
								msg="模板信息sheet页 A" + (i)+ "请输入文本格式";
								s1 = "";
								return msg;
							}
							if (s0 != null && !s0.equals("") && s1 != null && !s1.equals("")) {
								//敏感信息 及算法数据库是否存在 
								// String id_name=elementId+"&"+elementName+"&"+securityRuleId+"&"+securityRuleName;
								String securityRulesId = securityRulesMapper.getSecurityRuleIdByName(s1);
								if(securityRulesId==null){
									return s1+"算法不存在";
								}
								String elementId = elementSearchDetailsMapper.getElementIdByName(s0);
								if(elementId==null){
									return s0+"敏感信息不存在";
								}
								if(true){
									sumString = elementId.trim()+","+s0.trim() + "," +securityRulesId.trim()+","+ s1.trim();							
									//敏感信息重复
									if(listSheet.contains(sumString)){
										return "敏感信息重复:"+s0.trim();
									}else {
										listSheet.add(sumString);																		
									}
								}
						   }
						}
					}
			}else if("XLS".equalsIgnoreCase(exName)){
				// 获取第一个sheet页
//				HSSFSheet sheet = (HSSFSheet) wb.getSheetAt(inum);
				HSSFSheet sheet = (HSSFSheet) wb.getSheet(sheetNames[inum]);
				HSSFCell cell0 = sheet.getRow(0).getCell(1);// 模板名称					
				int type = cell0.getCellType();
				if (type == HSSFCell.CELL_TYPE_STRING) {
					templateName = cell0.getStringCellValue();//模板名称
					if (templateName == null || "".equals(templateName)) {
						msg="模板名称不能为空!";
						return msg;
					}
					//1,如果没有被引用随便改    2，如果有引用，与之前的敏感信息做校验，只能多不能少
					List<ScanTemplate> allTemplate = scanTemplateMapper.getAllTemplate();									
				
					//是否存在
					for (int i = 0; i < allTemplate.size(); i++) {
						if(allTemplate.get(i).getTemplateName().trim().equals(templateName.trim())){
							nameExist=true;
							templateId=allTemplate.get(i).getTemplateId();
						}
					}
					//是否引用
                     List<ScanTemplate> scanlist = scanTemplateMapper.getScanTaskHd_db_scan_template();
                     for (int i = 0; i < scanlist.size(); i++) {
						if(scanlist.get(i).getTemplateName().trim().equals(templateName.trim())){
							isUsing=true;
							dataEleRule=getElementRule(templateId);
						}
					}
				} else if (type == HSSFCell.CELL_TYPE_BLANK) {
					msg="首行第2列输入模板名称不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				templateName = templateName.trim();
				// 获取最后一行行数
				int rowNum = sheet.getLastRowNum()+1;
				String sumString = null;
				if (rowNum > 2) {						
					int cellTypeSheet2 = 0;
					// 遍历行
					for (int i = 2; i <rowNum; i++) {
						// excel表中第一列有为空的行,停止读取excel文件							
						if(sheet.getRow(i).getCell(0).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
							sheet.getRow(i).getCell(0).setCellType(HSSFCell.CELL_TYPE_STRING);
						}else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {
							//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
							break;
						}
						String s0 = null;
						cellTypeSheet2 = sheet.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s0 = sheet.getRow(i).getCell(0).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							msg="模板信息sheet页 A" + (i)+ "请输入文本格式不能为空";
							s0 = "";
							return msg;
						} else {
							msg="模板信息sheet页 A" + (i)+ "请输入文本格式";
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
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							msg="模板信息sheet页 A" + (i)+ "请输入文本格式不能为空";
							s1 = "";
							return msg;
						} else {
							msg="模板信息sheet页 A" + (i)+ "请输入文本格式";
							s1 = "";
							return msg;
						}
						if (s0 != null && !s0.equals("") && s1 != null && !s1.equals("")) {
							//敏感信息 及算法数据库是否存在 
							// String id_name=elementId+"&"+elementName+"&"+securityRuleId+"&"+securityRuleName;
							String securityRulesId = securityRulesMapper.getSecurityRuleIdByName(s1);
							if(securityRulesId==null){
								return s1+"算法不存在";
							}
							String elementId = elementSearchDetailsMapper.getElementIdByName(s0);
							if(elementId==null){
								return s0+"敏感信息不存在";
							}
							if(true){
								sumString = elementId.trim()+","+s0.trim() + "," +securityRulesId+","+ s1.trim();	
								//敏感信息重复
								if(listSheet.contains(sumString)){
									return "敏感信息重复:"+s0.trim();
								}else {
									listSheet.add(sumString);																		
								}
							}
						}
					}

				}
			}
		///////////////////////////////////////////////////////	
			//敏感信息存在不能重复添加  以去除重叠
			Set<String>set=new HashSet<String>();
			for(String value:listSheet){
				String elementName=value.split(",")[1].trim();
				if(set.contains(elementName)){
					return "敏感信息重复"+elementName;
				}else{
					set.add(elementName);
				}
			}
			//存在 引用 存在 不引用
			if(nameExist){
				if(isUsing){
					//被引用模板只能多不能少
					if(listSheet.size()<=dataEleRule.size()){
						return "引用模板组合策略(只能多不能少):"+templateName;
					}else{
						//存在的敏感信息  set导入信息name
						Set<String>newName=new HashSet<String>();
						for (int i0 = 0; i0 <dataEleRule.size(); i0++) {
							newName.add(dataEleRule.get(i0));
							String elementName=dataEleRule.get(i0).split(",")[1].trim();
							String ruleName=dataEleRule.get(i0).split(",")[3].trim();
                            if(!set.contains(elementName.trim())){
                            	return "敏感信息缺少:"+elementName;
                            } 
                            //敏感信息相同但算法名称不同
                            for (String v:listSheet) {
                          	  String ele=v.split(",")[1].trim();
                                String rule=v.split(",")[3].trim();
                                if(ele.equals(elementName)&&!(rule.equals(ruleName))){
                              	  return elementName+"算法名称异常:"+rule+"-"+ruleName;
                                }
                            }
						}
						//应该导入的
						for(String value:listSheet){
							newName.add(value);				
						}
						for (String v:newName) {
							importEleRule.add(v);
						}						
					}
				}else {
					//删除原来
					if(templateId!=null){
						int num =deleteByPrimaryKey(templateId);
						nameExist=false;
                       if(num!=1){
							return "已绑定要删除的模板!";
						}
					}
					for (String v:listSheet) {
						importEleRule.add(v);
					}
				}
			}else {
				for (String v:listSheet) {
					importEleRule.add(v);
				}
			}	
			//将读取到数据转成数组
			if(importEleRule.size()==0){
				msg="import信息为空或已存在重复";
				return msg;
			}		
		///////////////////////////////////////////////////////////////	
			importEleRule=new ArrayList<String>();
			nameExist=false;
			listSheet=new HashSet<String>();
			isUsing=false;
			dataEleRule=new ArrayList<String>();
		}
	 ////批量导底部			
			} catch (Exception e) {
				e.printStackTrace();
				msg="导入失败:空行或读取异常!";
				return msg;
			}finally{
				try {
					if (ins != null) {
						ins.close();
					}
				} catch (Exception e2) {
					e2.printStackTrace();
				}
			}
		return msg;
	}
	
	/**
	 * 添加模板
	 */
	@Transactional
	@Override
	public int saveTemplate(ScanTemplate scanTemplate, String elementIds,
			String securityRuleIds,String elementGroupIds) {
		try {
			String[] eleArrIds = elementIds.split(",");
			
			Map<String,String> eleMap = new HashMap<String,String>();
			for (int i = 0; i < eleArrIds.length; ++i)
			{
				eleMap.put(eleArrIds[i],eleArrIds[i]);
			}
			String[] elementGroupIdss = null;
			if(null != elementGroupIds && elementGroupIds.indexOf(",")>0){
				 elementGroupIdss = elementGroupIds.split(",");
				 
				 List<String> elementIds1 = elementSearchDetailsMapper.getElementIds(elementGroupIdss);
					
					if(null != elementIds1 && elementIds1.size()>=1){
						for(String elementIdNew:elementIds1){
							if(null == eleMap.get(elementIdNew)){
								return -2;
							}
						}
						
					}
				 
			}
			
			
			
			int num = scanTemplateMapper.insertSelective(scanTemplate);
			try {
				TemplateRelation templateRelation = new TemplateRelation();
				
				TemplateElementGroupRelation  templateElementGroupRelation = new TemplateElementGroupRelation();
				
				
			
				String[] ruleArrIds = securityRuleIds.split(",");
				
				
				
				if(null != elementGroupIdss){
					
					for (int i = 0; i < elementGroupIdss.length; ++i)
					{
						templateElementGroupRelation.setId(UUIDUtil.getUUID());
						templateElementGroupRelation.setCreatedBy(scanTemplate.getCreatedBy());
						templateElementGroupRelation.setCreationDate(scanTemplate.getCreationDate());
						templateElementGroupRelation.setTemplateId(scanTemplate.getTemplateId());
						templateElementGroupRelation.setElementGroupId(elementGroupIdss[i]);
						
						templateElementGroupRelationMapper.insertSelective(templateElementGroupRelation);
					}
				}
				
				for (int i = 0; i < eleArrIds.length; ++i)
				{
					templateRelation.setId(UUIDUtil.getUUID());
					templateRelation.setCreatedBy(scanTemplate.getCreatedBy());
					templateRelation.setCreationDate(scanTemplate.getCreationDate());
					templateRelation.setDescription(scanTemplate.getDescription());
					templateRelation.setStatus(0);
					templateRelation.setTemplateId(scanTemplate.getTemplateId());
					templateRelation.setElementId(eleArrIds[i]);
					templateRelation.setSecurityRuleId(ruleArrIds[i]);
					templateRelation.setAttribute1(String.valueOf(i));
					templateRelationMapper.insertSelective(templateRelation);
				}
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}
			return num;
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}
		
	}
	
	
	
	/**
	 * 根据id更新模板
	 */
	@Transactional
	@Override
	public int updateByPrimaryKeySelective(ScanTemplate template,
			String elementIds, String securityRuleIds,String elementGroupIds) {
		
			List<Task> taskList = taskMapper.selectByTemplateId(template.getTemplateId());
			List<ScanTask> scanTaskList = scanTaskMapper.selectByTemplate(template.getTemplateId());
			String[] eleArrIds = elementIds.split(",");
			
			Map<String,String> eleMap = new HashMap<String,String>();
			
			for (int i = 0; i < eleArrIds.length; ++i)
			{
				eleMap.put(eleArrIds[i],eleArrIds[i]);
			}
			
			String[] ruleArrIds = securityRuleIds.split(",");
			
			String[] elementGroupIdss = null;
			
			
			if(null != elementGroupIds && elementGroupIds.length()>=1){
				elementGroupIdss = elementGroupIds.split(",");
				
				List<String> elementIds1 = elementSearchDetailsMapper.getElementIds(elementGroupIdss);
				
				if(null != elementIds1 && elementIds1.size()>=1){
					for(String elementIdNew:elementIds1){
						if(null == eleMap.get(elementIdNew)){
							return -2;
						}
					}
					
				}
				
			}
			
			if((taskList != null && taskList.size()>0)||(scanTaskList != null && scanTaskList.size()>0)){
				List<TemplateRelation> temps = templateRelationMapper.getElementAndRuleById(template.getTemplateId());
				if(eleArrIds.length < temps.size()){
					return -1;
				}
				List<String> eles = Arrays.asList(eleArrIds);
				List<String> rules = Arrays.asList(ruleArrIds);
				for (TemplateRelation temp : temps) {
					if(!eles.contains(temp.getElementId()) || !rules.contains(temp.getSecurityRuleId())){
						return -1;
					}
				}
			}
			int num = scanTemplateMapper.updateByPrimaryKeySelective(template);
			try {
				String [] arr = new String[1];
				arr[0] = template.getTemplateId();
				templateRelationMapper.deleteByTemId(arr);
				TemplateRelation templateRelation = new TemplateRelation();
				
				TemplateElementGroupRelation  templateElementGroupRelation = new TemplateElementGroupRelation();
				
				templateElementGroupRelationMapper.deleteBytemplateId(template.getTemplateId());
				
				if(null != elementGroupIdss ){
					
					
					for (int i = 0; i < elementGroupIdss.length; ++i)
					{
						templateElementGroupRelation.setId(UUIDUtil.getUUID());
						templateElementGroupRelation.setCreatedBy(template.getTemplateId()); 
						templateElementGroupRelation.setCreationDate(template.getLastUpdatedDate());
						templateElementGroupRelation.setTemplateId(template.getTemplateId());
						templateElementGroupRelation.setElementGroupId(elementGroupIdss[i]);
						
						templateElementGroupRelationMapper.insertSelective(templateElementGroupRelation);
					}
				}
				
				for (int i = 0; i < eleArrIds.length; ++i)
				{
					templateRelation.setId(UUIDUtil.getUUID());
					templateRelation.setCreatedBy(template.getTemplateId());
					templateRelation.setCreationDate(template.getLastUpdatedDate());
					templateRelation.setDescription(template.getDescription());
					templateRelation.setStatus(0);
					templateRelation.setTemplateId(template.getTemplateId());
					templateRelation.setElementId(eleArrIds[i]);
					templateRelation.setSecurityRuleId(ruleArrIds[i]);
					templateRelation.setAttribute1(String.valueOf(i));
					templateRelationMapper.insertSelective(templateRelation);
				}
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}
			return num;
		} 
///////////////////////////////////////////////////////////
}
