/**
 * 
 */
package com.zhhr.controller.conf;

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
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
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

import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.DVConstraint;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFDataValidation;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFDataValidation;
import org.apache.poi.xssf.usermodel.XSSFDataValidationConstraint;
import org.apache.poi.xssf.usermodel.XSSFDataValidationHelper;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.as400.utils.As400Broker;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.ElementSearchDetailsService;
import com.zhhr.service.ScanService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.WhiteListService;
import com.zhhr.util.ExcelUtil;
import com.zhhr.vo.ScanResultsBean;


/**
 * @author ibelieve
 * @date 2017-1-3 下午11:39:54
 */
@Controller
@RequestMapping("/whiteListExp")
public class WhiteListExportController extends BaseController{
	
	private Logger logger = Logger.getLogger(WhiteListExportController.class);

	@Resource
	private ScanService scanService;
	
	@Resource
	private WhiteListService whiteListService;
	
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	
	@Resource
	private ElementSearchDetailsService elementSearchDetailsService;
	
	private String cdString;
	private String newfile;
	private String newname;
	@RequestMapping("/exportExcel")
	public void exportExcel(@ModelAttribute("scanResultsBean")ScanResultsBean scanResultsBean,
			HttpServletRequest request, HttpServletResponse response){
		
		List<ScanResultsBean> listResult = null;
		SourceTargetDef std = null;
		List<ElementSearchDetails> elementName = null;
		String scanTaskId = null;
		ScanTask scanTask = null;
		try {
			try {
				//获得导出的数据集
				listResult = whiteListService.getScanConfResult(scanResultsBean);
				if(null==listResult||listResult.size()==0){
					this.easyui_outJsonByErrorMsg("没有找到匹配数据!");
					return ;
				}
				ScanResultsBean sr= listResult.get(0);
				scanTaskId = sr.getScanTaskId();
				scanTask= scanService.selectByPrimaryKey(scanTaskId);
				//获取数据源与目标表中的数据
				std = getSourceTargetDefData(scanTaskId);
				//获取当前模板下的所有敏感信息名称
				elementName = getElementName(scanTaskId);
			} catch (Exception e) {
				e.printStackTrace();
				this.easyui_outJsonByErrorMsg("导出失败!");
				return;
			}
			logger.info("[ScanResultExportController.java]  Excel开始导出!!!");
			//调用writeToExcel写入到excel中
			writeToExcel(listResult,elementName,std,request,response,scanTask.getScanNo());
			logger.info("[ScanResultExportController.java]  Excel导出结束!!!");
			//this.easyui_outJsonByMsg("导出成功!");
		} catch (Exception e) {
			//this.easyui_outJsonByErrorMsg("导出失败!");
			e.printStackTrace();
		}
		
	}
	
	//根据scanTaskId查询扫描结果数据
//	public List<ScanResultsBean> getScanResultsData(String scanTaskId) {
//
//		List<ScanResultsBean> lists = scanService.getScanConfResultAll(scanTaskId);
//		return lists;
//	}
	
	//根据scanTaskId查询数据源与目标定义表中的相关数据
	public SourceTargetDef getSourceTargetDefData(String scanTaskId){
		
		SourceTargetDef sourceTargetDef= sourceTargetDefService.getSourceTargetDefData(scanTaskId);
		return sourceTargetDef;
	}
	
	//查询所有的敏感信息
	public List<ElementSearchDetails> getElementName(String scanTaskId){
		
		String templateId = getTemplateIdByTaskId(scanTaskId);
		return elementSearchDetailsService.getElementName(templateId);
	}
	
	//根据scanTaskId获取模板ID
	public String getTemplateIdByTaskId(String scanTaskId){
	
		return scanService.getTemplateIdByTaskId(scanTaskId);
	}
	
	//写入到Excel中
	public void writeToExcel(List<ScanResultsBean> list,List<ElementSearchDetails> elementName,SourceTargetDef sourceTargetDef,
			HttpServletRequest request,HttpServletResponse response,String scanNo){
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		List<Map<String,Object>> listm = new ArrayList<Map<String,Object>>();
		List<String> list1 = new ArrayList<String>();
		Set<String> set2 = new HashSet<String>();
		
		/*************************从数据源与目标定义表中获取的数据***********************************/
		String Ip  = sourceTargetDef.getIpAddress(); // IP地址
		String dataBaseName = sourceTargetDef.getDatabaseName(); //数据库实例
		String mediaType = sourceTargetDef.getMediaType(); //介质类型：DB: 数据库,FILE: 文件 
		String filePath = sourceTargetDef.getFilePath(); //文件路径
		/********************************************************************************************/
		boolean isAS400 = false ;
		HashMap<String, String> shortNmMap = new HashMap<String, String>();
		HashMap<String, String> descMap = new HashMap<String, String>();
//		sourceTargetDef.setDataBase("AS400");
		if("AS400".equalsIgnoreCase(sourceTargetDef.getDataBase())){
			isAS400 = true ;
			getShortName(list,shortNmMap,sourceTargetDef.getSourceTargetId());
			get400ColumnDesc(list,descMap,sourceTargetDef.getSourceTargetId());
			
		}
		
		
		for(int i=0;i<list.size();i++){
			Map<String,Object> map1 = new HashMap<String,Object>();
			map1.put("SCAN_NO", scanNo); //任务标号
			map1.put("TABLE_OWNER", list.get(i).getTableOwner()); //用户
			map1.put("TABLE_NAME", list.get(i).getTableName()); //表名
			map1.put("COLUMN_NAME", list.get(i).getColumnName()); //列名
			map1.put("ELEMENT_NAME",list.get(i).getElementName()); //敏感信息
			if(list.get(i).getScanDate()==null){
				Date date1 = new Date();
				String format = sdf.format(date1);
				map1.put("SCAN_DATE",format);// 扫描日期
			}else {
				Date date = list.get(i).getScanDate();
				String format = sdf.format(date);
				map1.put("SCAN_DATE",format);// 扫描日期
				
			}
			map1.put("STATUS",  list.get(i).getStatus()); //状态
			map1.put("SCAN_WAY", list.get(i).getScanWay()); //扫描方式
			
			if(isAS400){
				
				//map1.put("DESCRIPTION", list.get(i).getDescription()); //描述
				
				String key = map1.get("TABLE_OWNER") +"." + map1.get("TABLE_NAME") +"."+ map1.get("COLUMN_NAME");
				map1.put("SHORTNAME", shortNmMap.get(key)); //400系统短名
//				String desc = descMap.get(key);
//				if(null ==desc || "".equals(desc))desc = "无";
				map1.put("DESCRIPTION", descMap.get(key)); //描述
			}
			listm.add(map1);
		}

		if(listm.size()>0){
			//遍历listm
		
			for(int i=0;i<listm.size();i++){
				Map<String, Object> map = listm.get(i);
				try {
					//String s0 = (String) map.get("SCAN_TASK_ID");//扫描任务号
					String s0 = (String) map.get("SCAN_NO");//任务编号
					String s1 = (String) map.get("TABLE_OWNER"); //用户
					String s2 = (String) map.get("TABLE_NAME"); //表名
					String s3 = (String) map.get("COLUMN_NAME"); //列名
					String s4 = (String) map.get("ELEMENT_NAME"); //敏感信息
					//String s5 = (String) map.get("SECURITY_RULE_NAME"); //脱敏算法
					//String s6 = (String) map.get("SCAN_DATE"); //扫描日期
					Object object1 = map.get("STATUS"); //状态
					int status = Integer.parseInt(String.valueOf(object1));
					String s7 = "";
					if(status==1){
						s7 = "初始";
					}else if(status==2){
						s7 = "已配置脱敏";
					}else if(status==3){
						s7 = "敏感";
					}else if(status==4){
						s7 = "误扫";
					}
//					Object object2 =  map.get("SCAN_WAY"); //扫描方式
//					int scanWay = Integer.parseInt(String.valueOf(object2));
					String s8 = "否";
//					if(scanWay==1){
//						s8 = "全量";
//					}else if(scanWay==2){
//						s8 = "增量";
//					}
					String s9 = "",s10 = "";
					if(isAS400){
						
						s9 = (String) map.get("DESCRIPTION"); //描述
						if("null".equals(s9) || s9 == null)
							s9 = "无";
						
						s10 = (String) map.get("SHORTNAME"); 
					}
					//String s9 = (String) map.get("ELEMENT_ID"); //敏感信息ID
					//String s10 = (String) map.get("SELECTED_ALGORITHM"); //脱敏算法ID
					if (
						s0 != null && !("".equals(s0)) &&
						s1 != null && !("".equals(s1)) &&
					    s2 != null && !("".equals(s2)) &&
					    s3 != null && !("".equals(s3)) &&
					    s4 != null && !("".equals(s4)) &&
//					    s6 != null && !("".equals(s6)) &&
					    s7 != null && !("".equals(s7)) &&
					    s8 != null && !("".equals(s8)) 
						) {
						cdString = s0+","+s1 + "," + s2 + "," + s3 + "," + s4 + ","
								 + s7 +"," + s8 ;
						
						if(isAS400){
							cdString = cdString + "," + s9 + "," + s10 ;
						}
						list1.add(cdString);
					}
					
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}
		// copy---模板到新路径
		File newFile = null ;
		if(isAS400){
			newFile = createNew400File();
		}else{
			newFile = createNewFile();
		}
		newfile = newFile.getPath();
		newname = newFile.getName();
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		// 1----写入excel模板 -------newFile
		// 新文件写入数据，并下载
		String extName = ExcelUtil.getExtensionName(newfile).toUpperCase();
		if ("XLSX".equals(extName)){
			InputStream is = null;
			XSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				logger.info("[ScanResultExportController.java] writeToExcel() 读取模板文件失败!");
				this.easyui_outJsonByErrorMsg("导出失败!");
				e1.printStackTrace();
				return;
			}
			
			try {
				workbook = new XSSFWorkbook(is);
			} catch (IOException e1) {
				logger.info("[ScanResultExportController.java] writeToExcel() 创建XSSFWorkbook失败!");
				this.easyui_outJsonByErrorMsg("导出失败!");
				e1.printStackTrace();
				return;
			}
			XSSFSheet sheet = null;
			XSSFSheet sheet2 = null;
			XSSFSheet sheet3 = null;
			// 创建单元格样式对象   
            XSSFCellStyle borderStyle = (XSSFCellStyle)workbook.createCellStyle(); 
            borderStyle.setBorderBottom(CellStyle.BORDER_THIN);   
            borderStyle.setBorderTop(CellStyle.BORDER_THIN);   
            borderStyle.setBorderLeft(CellStyle.BORDER_THIN);   
            borderStyle.setBorderRight(CellStyle.BORDER_THIN);  
		    sheet =  workbook.getSheetAt(0);
			sheet2 = workbook.getSheetAt(1);
			sheet3 = workbook.getSheetAt(2);
			
            Set<String> runid = new HashSet<String>();
            Set<String> date = new HashSet<String>();
            Set<String> user = new HashSet<String>();
            try {
				if(sheet != null){
					// 写数据
					//FileOutputStream fos = new FileOutputStream(newFile);
					if(list1.size()>0){
						 Object[] arr = list1.toArray();
						 for(int i = 0;i<arr.length;i++){
							 String ss = (String) arr[i];
							 String[] split = ss.split(",");
							 runid.add(split[0]);
							 user.add(split[1]);
							 date.add(split[5]);
						 }
						 	String runid1="";
							if(runid.size()>0){
								Object[] arr1 = runid.toArray();
								for (int i = 0; i < arr1.length; i++) {
									if(i==arr1.length-1){
										runid1+=arr1[i].toString().trim();
									}else {
										runid1+=arr1[i].toString().trim()+", ";
									}
								}
								sheet.getRow(0).getCell(1).setCellValue(runid1);
							}
							
							String user1="";
							if(user.size()>0){
								Object[] arr1 = user.toArray();
								for (int i = 0; i < arr1.length; i++) {
									if(i==arr1.length-1){
										user1+=arr1[i].toString().trim();
									}else {
										user1+=arr1[i].toString().trim()+", ";
									}
								}
								sheet.getRow(1).getCell(1).setCellValue(user1);
							}
							
//							if(date.size()>0){
//								Object[] arr1 = date.toArray();
//								SimpleDateFormat sdf1=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//								Date temp= sdf1.parse((String) arr1[0]);
//								int index=0;
//								for (int i = 1; i < arr1.length; i++) {
//									Date dd = sdf1.parse((String) arr1[i]);
//									if(dd.getTime()>temp.getTime()){
//										temp=dd;
//										index=i;
//									}
//								}
//								
//								sheet.getRow(2).getCell(1).setCellValue(arr1[index].toString());
//							}
							
							Users user2 = (Users) this.session.getAttribute("user");
							String username= user2.getUserName(); //用户
							String department = user2.getCustomerName(); //部门
							sheet.getRow(3).getCell(1).setCellValue(username);// 校对人
							sheet.getRow(4).getCell(1).setCellValue(department);// 校对人部门
							if("DB".equalsIgnoreCase(mediaType)){
								sheet.getRow(5).getCell(1).setCellValue(Ip);// Ip
								sheet.getRow(6).getCell(1).setCellValue(dataBaseName);// 数据库实例
							}else if("FILE".equalsIgnoreCase(mediaType)){
								sheet.getRow(5).getCell(1).setCellValue("127.0.0.1");// Ip
								sheet.getRow(6).getCell(1).setCellValue(filePath);// 文件路径
							}
							
							String[] datas ={"敏感","误扫"};
							XSSFDataValidationHelper dvHelper = new XSSFDataValidationHelper(sheet2);
							XSSFDataValidationConstraint dvConstraint = (XSSFDataValidationConstraint) dvHelper
									.createExplicitListConstraint(datas);
							CellRangeAddressList  addressList = new CellRangeAddressList(0,arr.length, 4, 4);
							XSSFDataValidation  validation = (XSSFDataValidation) dvHelper.createValidation(dvConstraint, addressList);
							sheet2.addValidationData(validation);
							String[] datas2 ={"是","否"};
							dvConstraint = (XSSFDataValidationConstraint) dvHelper
							.createExplicitListConstraint(datas2);
							addressList = new CellRangeAddressList(0,arr.length, 5, 5);
							validation = (XSSFDataValidation) dvHelper.createValidation(dvConstraint, addressList);
							sheet2.addValidationData(validation);
							for (int j = 0; j < arr.length; j++) {
								
								String string2 = (String) arr[j];

								String[] sp = string2.split(",",-1);

								String ss1 = sp[1].trim()+","+sp[2].trim();
								set2.add(ss1);
								
								if (sheet2.getRow(j + 1) == null) {
									XSSFRow row = sheet2.createRow(j + 1);
									for(int i=0;i<6;i++){
										
										setCreateCell(borderStyle, sp, row,i);
									}
									
									if(isAS400){
										for(int i=6;i<8;i++){
											
											setCreateCell(borderStyle, sp, row,i);
										}
									}
								}else {
									for(int i=0;i<6;i++){
										
										getCellAndSetVal(sheet2, j, sp,i);
									}
									
									if(isAS400){
										for(int i=6;i<8;i++){
											
											getCellAndSetVal(sheet2, j, sp,i);
										}
									}
									
									
								}
								
						}
						if(set2.size()>0){
							Object[] array = set2.toArray();
							for (int i = 0; i < array.length; i++) {
								String string=(String) array[i];
								String[] sp1 = string.split(",");
								if (sheet.getRow(i + 8) == null) {
									XSSFRow row1 = sheet.createRow(i + 8);
									XSSFCell cell7 = row1.createCell(0);
									cell7.setCellStyle(borderStyle);
									cell7.setCellValue(sp1[0]);
									XSSFCell cell8 = row1.createCell(1);
									cell8.setCellStyle(borderStyle);
									cell8.setCellValue(sp1[1]);
								} else {
									sheet.getRow(i + 8).getCell(0).setCellValue(sp1[0]);// 用户
									sheet.getRow(i + 8).getCell(1).setCellValue(sp1[1]);// 表
								}
						   }
					    }
						/*****************************敏感信息备注*****************************/
						for(int i=0;i<elementName.size();i++){
							if (sheet3.getRow(i + 1) == null){
								XSSFRow row = sheet3.createRow(i + 1);
								XSSFCell cell9 = row.createCell(0);
								cell9.setCellStyle(borderStyle);
								cell9.setCellValue(elementName.get(i).getElementName());
							}else{
								sheet3.getRow(i + 1).getCell(0).setCellValue(elementName.get(i).getElementName());
							}
						}
						/**********************************************************************/
					}
					//ByteArrayOutputStream os = new ByteArrayOutputStream();
					try {
						workbook.write(os);
					} catch (Exception e) {
						e.printStackTrace();
					}
//					workbook.write(fos);
//					workbook.cloneSheet(0);
//					workbook.cloneSheet(1);
//					fos.flush();
//					if(null!=fos){
//					fos.close();
//					}
				}
			} catch (Exception e) {
				logger.info("[ScanResultExportController.java] writeToExcel() 解析XLSX格式文件失败!");
				e.printStackTrace();
			}
		}else if("XLS".equals(extName)){
			
			InputStream is = null;
			HSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				logger.info("[ScanResultExportController.java] writeToExcel() 读取模板文件失败!");
				this.easyui_outJsonByErrorMsg("导出失败!");
				e1.printStackTrace();
				return;
			}
			
			try {
				workbook = new HSSFWorkbook(is);
			} catch (IOException e1) {
				logger.info("[ScanResultExportController.java] writeToExcel() 创建HSSFWorkbook失败!");
				this.easyui_outJsonByErrorMsg("导出失败!");
				e1.printStackTrace();
				return;
			}
			HSSFSheet sheet = null;
			HSSFSheet sheet2 = null;
			HSSFSheet sheet3 = null;
		    sheet = workbook.getSheetAt(0);
			sheet2= workbook.getSheetAt(1);
			sheet3= workbook.getSheetAt(2);
			HSSFCellStyle cellStyle = workbook.createCellStyle(); 
			cellStyle.setBorderBottom(CellStyle.BORDER_THIN);   
			cellStyle.setBorderTop(CellStyle.BORDER_THIN);   
			cellStyle.setBorderLeft(CellStyle.BORDER_THIN);   
			cellStyle.setBorderRight(CellStyle.BORDER_THIN); 
            Set<String> runid = new HashSet<String>();
            Set<String> date = new HashSet<String>();
            Set<String> user = new HashSet<String>();
            try {
				if(sheet != null){
					// 写数据
					//FileOutputStream fos = new FileOutputStream(newFile);
					if(list1.size()>0){
						 Object[] arr = list1.toArray();
						 for(int i = 0;i<arr.length;i++){
							 String ss = (String) arr[i];
							 String[] split = ss.split(",");
							 runid.add(split[0]);
							 user.add(split[1]);
							 date.add(split[5]);
						 }
						 	String runid1="";
							if(runid.size()>0){
								Object[] arr1 = runid.toArray();
								for (int i = 0; i < arr1.length; i++) {
									if(i==arr1.length-1){
										runid1+=arr1[i].toString().trim();
									}else {
										runid1+=arr1[i].toString().trim()+", ";
									}
								}
								sheet.getRow(0).getCell(1).setCellValue(runid1);
							}
							
							String user1="";
							if(user.size()>0){
								Object[] arr1 = user.toArray();
								for (int i = 0; i < arr1.length; i++) {
									if(i==arr1.length-1){
										user1+=arr1[i].toString().trim();
									}else {
										user1+=arr1[i].toString().trim()+", ";
									}
								}
								sheet.getRow(1).getCell(1).setCellValue(user1);
							}
							
//							if(date.size()>0){
//								Object[] arr1 = date.toArray();
//								SimpleDateFormat sdf1=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//								Date temp= sdf1.parse((String) arr1[0]);
//								int index=0;
//								for (int i = 1; i < arr1.length; i++) {
//									Date dd = sdf1.parse((String) arr1[i]);
//									if(dd.getTime()>temp.getTime()){
//										temp=dd;
//										index=i;
//									}
//								}
//								
//								sheet.getRow(2).getCell(1).setCellValue(arr1[index].toString());
//							}
							
							
							Users user2 = (Users) this.session.getAttribute("user");
							String username= user2.getUserName(); //用户
							String department = user2.getCustomerName(); //部门
							sheet.getRow(3).getCell(1).setCellValue(username);// 校对人
							sheet.getRow(4).getCell(1).setCellValue(department);// 校对人部门
							if("DB".equalsIgnoreCase(mediaType)){
								sheet.getRow(5).getCell(1).setCellValue(Ip);// Ip
								sheet.getRow(6).getCell(1).setCellValue(dataBaseName);// 数据库实例
							}else if("FILE".equalsIgnoreCase(mediaType)){
								sheet.getRow(5).getCell(1).setCellValue("127.0.0.1");// Ip
								sheet.getRow(6).getCell(1).setCellValue(filePath);// 文件路径
							}
							
							String[] datas ={"敏感","误扫"};
							DVConstraint dvConstraint = DVConstraint.createExplicitListConstraint(datas);
							CellRangeAddressList  addressList = new CellRangeAddressList(0, arr.length, 4, 4);
							HSSFDataValidation  validation = new HSSFDataValidation(addressList, dvConstraint);
							sheet2.addValidationData(validation);
							
							String[] datas2 ={"是","否"};
							dvConstraint = DVConstraint.createExplicitListConstraint(datas2);
							addressList = new CellRangeAddressList(0, arr.length, 5, 5);
							validation = new HSSFDataValidation(addressList, dvConstraint);
							sheet2.addValidationData(validation);
							
							for (int j = 0; j < arr.length; j++) {
								
								String string2 = (String) arr[j];

								String[] sp = string2.split(",",-1);

								String ss1 = sp[1].trim()+","+sp[2].trim();
								set2.add(ss1);
								
								if (sheet2.getRow(j + 1) == null) {
									HSSFRow row = sheet2.createRow(j + 1);
									HSSFCell cell0 = row.createCell(0);
									cell0.setCellStyle(cellStyle);
									cell0.setCellValue(sp[1]);
									HSSFCell cell1 = row.createCell(1);
									cell1.setCellStyle(cellStyle);
									cell1.setCellValue(sp[2]);
									HSSFCell cell2 = row.createCell(2);
									cell2.setCellStyle(cellStyle);
									cell2.setCellValue(sp[3]);
									HSSFCell cell3 = row.createCell(3);
									cell3.setCellStyle(cellStyle);
									cell3.setCellValue(sp[4]);
									HSSFCell cell4 = row.createCell(4);
									cell4.setCellStyle(cellStyle);
									cell4.setCellValue(sp[5]);
									HSSFCell cell5 = row.createCell(5);
									cell5.setCellStyle(cellStyle);
									cell5.setCellValue(sp[6]);
									
									if(isAS400){
										HSSFCell cell6 = row.createCell(6);
										cell6.setCellStyle(cellStyle);
										cell6.setCellValue(sp[7]);
										
										HSSFCell cell7 = row.createCell(7);
										cell7.setCellStyle(cellStyle);
										cell7.setCellValue(sp[8]);
									}
						
								}else {
									
									sheet2.getRow(j + 1).getCell(0).setCellValue(sp[1]);
									sheet2.getRow(j + 1).getCell(1).setCellValue(sp[2]);
									sheet2.getRow(j + 1).getCell(2).setCellValue(sp[3]);
									sheet2.getRow(j + 1).getCell(3).setCellValue(sp[4]);
									sheet2.getRow(j + 1).getCell(4).setCellValue(sp[5]);
									sheet2.getRow(j + 1).getCell(5).setCellValue(sp[6]);
									if(isAS400){
										sheet2.getRow(j + 1).getCell(6).setCellValue(sp[7]);
										sheet2.getRow(j + 1).getCell(7).setCellValue(sp[8]);
									}
									
								}
								
							}
						}
						if(set2.size()>0){
							Object[] array = set2.toArray();
							for (int i = 0; i < array.length; i++) {
								String string=(String) array[i];
								String[] sp1 = string.split(",");
								if (sheet.getRow(i + 8) == null) {
									HSSFRow row1 = sheet.createRow(i + 8);
									HSSFCell cell7 = row1.createCell(0);
									cell7.setCellStyle(cellStyle);
									cell7.setCellValue(sp1[0]);
									HSSFCell cell8 = row1.createCell(1);
									cell8.setCellStyle(cellStyle);
									cell8.setCellValue(sp1[1]);
								} else {
									sheet.getRow(i + 8).getCell(0).setCellValue(sp1[0]);// 用户
									sheet.getRow(i + 8).getCell(1).setCellValue(sp1[1]);// 表
	
								}
						}
						/*****************************敏感信息备注*****************************/
						for(int i=0;i<elementName.size();i++){
							if (sheet3.getRow(i + 1) == null){
								HSSFRow row = sheet3.createRow(i + 1);
								HSSFCell cell9 = row.createCell(0);
								cell9.setCellStyle(cellStyle);
								cell9.setCellValue(elementName.get(i).getElementName());
							}else{
								sheet3.getRow(i + 1).getCell(0).setCellValue(elementName.get(i).getElementName());
							}
						}
						/**********************************************************************/
					}
					//ByteArrayOutputStream os = new ByteArrayOutputStream();
					try {
						workbook.write(os);
					} catch (Exception e) {
						e.printStackTrace();
					}
//					workbook.write(fos);
//					workbook.cloneSheet(0);
//					workbook.cloneSheet(1);
//					fos.flush();
//					if(null!=fos){
//					fos.close();
//					}
				}
			} catch (Exception e) {
				logger.info("[ScanResultExportController.java] writeToExcel() 解析XLS格式文件失败!");
				e.printStackTrace();
			}
			 
		}
		   try {
			    byte[] content = os.toByteArray();
		        InputStream ins = new ByteArrayInputStream(content);
	
		        // 设置response参数，可以打开下载页面
		        response.reset();
		        response.setContentType("application/vnd.ms-excel;charset=utf-8");
		        String newName = URLEncoder.encode(
						"exportxml" + System.currentTimeMillis() + ".xlsx",
						"UTF-8");
		        response.setHeader("Content-Disposition", "attachment;filename=\"" + newName + "\"");
		        ServletOutputStream out = response.getOutputStream();
	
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
	
		        } catch (final IOException e) {
		            throw e;
		        } finally {
		            if (bis != null)
		                bis.close();
		            if (bos != null)
		                bos.close();
		            if (os != null)
	            	    os.close();
		        }
		} catch (Exception e) {
			logger.info("[ScanResultExportController.java] writeToExcel() 下载文件时异常!");
			e.printStackTrace();
		}
		// 删除创建的新文件
		deleteFile(newFile);
	}

	private void getCellAndSetVal(XSSFSheet sheet2, int j, String[] sp ,int index) {
		sheet2.getRow(j + 1).getCell(index).setCellValue(sp[index+1]);
	}

	private void setCreateCell(XSSFCellStyle borderStyle, String[] sp, XSSFRow row,int index) {
		XSSFCell cell0 = row.createCell(index);
		cell0.setCellStyle(borderStyle);
		cell0.setCellValue(sp[index + 1]);
	}
	
	private void getShortName(List<ScanResultsBean> list,
			HashMap<String, String> shortNmMap,String sourceId) {
		
		Set<String> set = new HashSet<String>();
		for(int i=0;i<list.size();i++){
			String tableOwner = list.get(i).getTableOwner();
			String tableNm = list.get(i).getTableName().trim();
			String colNm = list.get(i).getColumnName();
			set.add(tableOwner);
			String key = tableOwner +"." + tableNm +"."+ colNm;
			shortNmMap.put(key, colNm);
		}
		String sqlIn = " table_schema in (";
		for(String schema : set){
			sqlIn += "'"+schema+"',";
		}
		sqlIn += "'1') ";
		  //获取源的连接
		  As400Broker ob=new As400Broker();
		  Connection conn=null;
		  Statement st=null;
		  ResultSet rs=null;
		  try {
			  conn = ob.getAs400ConnById(sourceId);
			  st=conn.createStatement();

			  String sql = "select table_schema ,system_table_name,column_name colNm,system_column_name shortNm from qsys2.syscolumns where " + sqlIn ;
			 
			  logger.info("AS400获取列对应关系SQL:"+sql);
			  
			  rs = st.executeQuery(sql);
			  //将列名和系统列名放入map
			  while(rs.next()){
				  String key = rs.getString("table_schema") +"."+rs.getString("system_table_name").trim()+"."+rs.getString("colNm");
				  if(shortNmMap.get(key)!=null){
					  shortNmMap.put(key, rs.getString("shortNm"));
				  }
			  }
		  
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			try {
				if(null!=conn){
					conn.close();
					conn=null;
				}
				if(null!=rs){
					rs.close();
					rs=null;
				}
				if(null!=st){
					st.close();
					st=null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	  
		
	}

	/**
	 * 读取excel模板，并复制到新文件中供写入和下载
	 * 
	 * @return
	 */
	public File createNewFile() {
		// 读取模板，并赋值到新文件
		// 文件模板路径
		String string = WhiteListExportController.class.getResource("").getFile();
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//whiteList.xlsx");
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
	public File createNew400File() {
		// 读取模板，并赋值到新文件
		// 文件模板路径
		String string = WhiteListExportController.class.getResource("").getFile();
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//whiteList.xlsx");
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

	/**
	 * 复制文件
	 * 
	 * @param s
	 *            源文件
	 * @param t
	 *            复制到的新文件
	 */

	public void fileChannelCopy(File s, File t) {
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

	/**
	 * 下载成功后删除
	 * 
	 * @param files
	 */
	public void deleteFile(File... files) {
		for (File file : files) {
			if (file.exists()) {
				file.delete();
			}
		}
	}
	
	private void get400ColumnDesc(List<ScanResultsBean> list,
			HashMap<String, String> descMap,String sourceId) {
		
		Set<String> set = new HashSet<String>();
		for(int i=0;i<list.size();i++){
			String tableOwner = list.get(i).getTableOwner();
			String tableNm = list.get(i).getTableName().trim();
			String colNm = list.get(i).getColumnName();
			set.add(tableOwner);
			String key = tableOwner +"." + tableNm +"."+ colNm;
			descMap.put(key, "");
		}
		String sqlIn = " SYSTEM_TABLE_SCHEMA in (";
		for(String schema : set){
			sqlIn += "'"+schema+"',";
		}
		sqlIn += "'1') ";
		  //获取源的连接
		  As400Broker ob=new As400Broker();
		  Connection conn=null;
		  Statement st=null;
		  ResultSet rs=null;
		  try {
			  conn = ob.getAs400ConnById(sourceId);
			  st=conn.createStatement();

			  String sql = "SELECT SYSTEM_TABLE_NAME,SYSTEM_TABLE_SCHEMA,SYSTEM_COLUMN_NAME,COALESCE(TRIM(CHAR(COLUMN_TEXT)),'') AS TEXT FROM QSYS2.SYSCOLUMNS WHERE " + sqlIn ;
			 
			  logger.info("AS400获取列对应描述SQL:"+sql);
			  
			  rs = st.executeQuery(sql);
			  //将列名和系统列名放入map
			  while(rs.next()){
				  String key = rs.getString("SYSTEM_TABLE_SCHEMA") +"."+rs.getString("SYSTEM_TABLE_NAME").trim()+"."+rs.getString("SYSTEM_COLUMN_NAME");
				  if(descMap.get(key)!=null){
					  descMap.put(key, rs.getString("TEXT"));
				  }
			  }
		  
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			try {
				if(null!=conn){
					conn.close();
					conn=null;
				}
				if(null!=rs){
					rs.close();
					rs=null;
				}
				if(null!=st){
					st.close();
					st=null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	  
		
	}

}
