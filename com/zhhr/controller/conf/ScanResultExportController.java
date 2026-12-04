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
import java.text.NumberFormat;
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

import com.zhhr.entity.CompareScanMetaResult;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.DVConstraint;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFDataValidation;
import org.apache.poi.hssf.usermodel.HSSFFont;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.hssf.util.HSSFColor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFDataValidation;
import org.apache.poi.xssf.usermodel.XSSFDataValidationConstraint;
import org.apache.poi.xssf.usermodel.XSSFDataValidationHelper;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.zhhr.controller.BaseController;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.ElementSearchDetailsService;
import com.zhhr.service.ScanService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ExcelUtil;
import com.zhhr.vo.ScanResultsBean;


/**
 * @author ibelieve
 * @date 2017-1-3 下午11:39:54
 */
@Controller
@RequestMapping("/task/scan")
public class ScanResultExportController extends BaseController{
	
	private Logger logger = Logger.getLogger(ScanResultExportController.class);

	@Resource
	private ScanService scanService;
	
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	
	@Resource
	private ElementSearchDetailsService elementSearchDetailsService;
	
	private String cdString;
	private String newfile;
	private String newname;
	@RequestMapping("/exportExcel")
	public void exportExcel(@RequestParam(required=true)String scanTaskId,
			HttpServletRequest request, HttpServletResponse response){
		
		List<ScanResultsBean> listResult = null;
		SourceTargetDef std = null;
		List<ElementSearchDetails> elementName = null;
		List<ElementSearchDetails> scanElementName = null;
		String sensitive = request.getParameter("sensitive");
		
		sensitive = (sensitive==null || sensitive.trim().equals(""))?"ALL":sensitive;
		
		try {
			try {
				//获得导出的数据集
				listResult = getScanResultsData(scanTaskId,sensitive);
				//获取数据源与目标表中的数据
				std = getSourceTargetDefData(scanTaskId);
				//获取当前模板下的所有敏感信息名称
				elementName = getElementName(scanTaskId);
				
				scanElementName = queryElementNameByScanTaskId(scanTaskId);
				
			} catch (Exception e) {
				e.printStackTrace();
				this.easyui_outJsonByErrorMsg("导出失败!");
				return;
			}
			logger.info("[ScanResultExportController.java]  Excel开始导出!!!");
			//调用writeToExcel写入到excel中
			writeToExcel(listResult,elementName,scanElementName,std,request,response);
			//writeBigDataToExcel(listResult,elementName,std,request,response);
			logger.info("[ScanResultExportController.java]  Excel导出结束!!!");
			//this.easyui_outJsonByMsg("导出成功!");
		} catch (Exception e) {
			//this.easyui_outJsonByErrorMsg("导出失败!");
			e.printStackTrace();
		}
		
	}
	
	//根据scanTaskId查询扫描结果数据
	public List<ScanResultsBean> getScanResultsData(String scanTaskId,String sensitive) {

		List<ScanResultsBean> lists = scanService.getScanConfResultAll(scanTaskId,sensitive);
		return lists;
	}
	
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
	
	//根据扫描任务id查询所有的敏感信息
	public List<ElementSearchDetails> queryElementNameByScanTaskId(String scanTaskId){
		
		return elementSearchDetailsService.queryElementNameByScanTaskId(scanTaskId);
	}
	
	//根据scanTaskId获取模板ID
	public String getTemplateIdByTaskId(String scanTaskId){
	
		return scanService.getTemplateIdByTaskId(scanTaskId);
	}
	
	//写入到Excel中
	public void writeToExcel(List<ScanResultsBean> list,List<ElementSearchDetails> elementName,List<ElementSearchDetails> scanElementName,SourceTargetDef sourceTargetDef,HttpServletRequest request,HttpServletResponse response){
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
		if(null==list || list.size()<=0){
			this.easyui_outJsonByErrorMsg("导出失败!数据为空！");
			return;	
		}else{
			logger.info("导出数据量【list.size()】=:"+list.size());
		}
		for(int i=0;i<list.size();i++){
			Map<String,Object> map1 = new HashMap<String,Object>();
			//map1.put("SCAN_TASK_ID", list.get(i).getScanTaskId());
			//map1.put("SCAN_RESULTS_ID", list.get(i).getScanResultsId());
			//map1.put("ELEMENT_ID", list.get(i).getElementId());
			//map1.put("SELECTED_ALGORITHM", list.get(i).getSelectedAlgorithm());
			//map1.put("SECURITY_RULE_NAME", list.get(i).getSecurityRuleName());
			map1.put("SCAN_NO", list.get(i).getScanNo()); //任务标号
			map1.put("TABLE_OWNER", list.get(i).getTableOwner()); //用户
			map1.put("TABLE_NAME", list.get(i).getTableName()); //表名
			// COL10（XML字段，其中Name节点）  xml☆☆COL10☆☆Name
			if(list.get(i).getColumnName()!= null && list.get(i).getColumnName().indexOf("xml☆☆")>=0){
				String colName = list.get(i).getColumnName().replace("xml☆☆","");
				colName = colName.replace("☆☆","(XML字段，其中").replace("☆","节点)").replace("=","");
				map1.put("COLUMN_NAME", colName); //列名
			}else{
				map1.put("COLUMN_NAME", list.get(i).getColumnName()); //列名	
			}
			
			map1.put("ELEMENT_NAME",list.get(i).getElementName()); //敏感信息
			map1.put("ELEMENT_LEVEL", list.get(i).getAttribute3());//敏感级别
			map1.put("ELEMENT_CATEGORY", list.get(i).getAttribute4());//敏感类别
			map1.put("AUDIT_STATES", list.get(i).getAttribute5());//审核状态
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
			map1.put("ATTRIBUTE1", list.get(i).getAttribute1()); //百分比
			listm.add(map1);
		}

		if(null!= listm && listm.size()>0){
			
			logger.info("listm.size()==:"+listm.size());
			//遍历listm
			Map<String, String> categorys = DictUtil.dicMap.get("ELEMENT_CATEGORY");
			for(int i=0;i<listm.size();i++){
				Map<String, Object> map = listm.get(i);
				try {
					//String s0 = (String) map.get("SCAN_TASK_ID");//扫描任务号
					String s0 = (String) map.get("SCAN_NO");//任务编号
					
					s0 = (null == s0 || "".equals(s0.trim()))?" ":s0;
					String s1 = (String) map.get("TABLE_OWNER"); //用户
					String s2 = (String) map.get("TABLE_NAME"); //表名
					String s3 = (String) map.get("COLUMN_NAME"); //列名
					String s4 = (String) map.get("ELEMENT_NAME"); //敏感信息


					s4 = (null==s4 ||"".equals(s4.trim()))?" ":s4;
					
					String level = (String) map.get("ELEMENT_LEVEL");
					String s5 = "";//敏感级别
					if("one".equalsIgnoreCase(level)){
						s5 = "一级";
					}else if("two".equalsIgnoreCase(level)){
						s5 = "二级";
					}else if("three".equalsIgnoreCase(level)){
						s5 = "三级";
					}else if("four".equalsIgnoreCase(level)){
						s5 = "四级";
					}else{
						s5 = " ";
					}
					String category = (String) map.get("ELEMENT_CATEGORY");
					String s6 = "";//敏感类别
					if(categorys.containsKey(category)){
						s6 = categorys.get(category);
					}else{
						s6 = " ";
					}
					//String s5 = (String) map.get("SECURITY_RULE_NAME"); //脱敏算法
					String s7 = (String) map.get("SCAN_DATE"); //扫描日期
					Object object1 = map.get("STATUS"); //状态
					int status = Integer.parseInt(String.valueOf(object1));
					String s8 = "";
					if(status==1){
						s8 = "初始";
					}else if(status==2){
						s8 = "已配置脱敏";
					}else if(status==3){
						s8 = "敏感";
					}else if(status==4){
						s8 = "误扫";
					}else if(status==5){
						s8 = "非敏感";
					}
					Object object2 =  map.get("SCAN_WAY"); //扫描方式
					int scanWay = Integer.parseInt(String.valueOf(object2));
					String s9 = "";
					if(scanWay==1){
						s9 = "全量";
					}else if(scanWay==2){
						s9 = "增量";
					}
					String s10 = (String) map.get("ATTRIBUTE1");//百分比
					String object3 = (String)map.get("AUDIT_STATES");//审核状态
					String s11 = "";
					if("UNAUDITED".equals(object3)){
						s11 = "未审核";
					}else if("PASS".equals(object3)){
						s11 = "通过";
					}else if("NOPASS".equals(object3)){
						s11 = "不通过";
					}else{
						s11 = "未审核";
					}
					//String s9 = (String) map.get("ELEMENT_ID"); //敏感信息ID
					//String s10 = (String) map.get("SELECTED_ALGORITHM"); //脱敏算法ID
					if (
						s0 != null && !("".equals(s0)) &&
						s1 != null && !("".equals(s1)) &&
					    s2 != null && !("".equals(s2)) &&
					    s3 != null && !("".equals(s3)) &&
					    s4 != null && !("".equals(s4)) &&
					    s7 != null && !("".equals(s7)) &&
					    s8 != null && !("".equals(s8)) &&
					    s11 != null && !("".equals(s11))
						) {
						cdString = s0+","+s1 + "," + s2 + "," + s3 + "," + s4 + ","+s5+","
								+ s6 + "," + s7 + "," + s8+ "," + s9 +"," +s10+","+s11;
						list1.add(cdString);
					}else{
						logger.info("有数据为空："+s0+","+s1 + "," + s2 + "," + s3 + "," + s4 + ","+s5+","
								+ s6 + "," + s7 + "," + s8+ "," + s9 +"," +s10+","+s11);
					}
					
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}
		// copy---模板到新路径
		File newFile = createNewFile();
		newfile = newFile.getPath();
		newname = newFile.getName();
		ByteArrayOutputStream excelOs = new ByteArrayOutputStream();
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
				logger.error("[ScanResultExportController.java] writeToExcel() 创建XSSFWorkbook失败!");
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
					if(null!= list1 && list1.size()>0){
						
						logger.info("开始写入数据list1.size()=:"+list1.size());
						 Object[] arr = list1.toArray();
						 for(int i = 0;i<arr.length;i++){
							 String ss = (String) arr[i];
							 String[] split = ss.split(",");
							 runid.add(split[0]);
							 user.add(split[1]);
							 date.add(split[7]);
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
							
							if(date.size()>0){
								Object[] arr1 = date.toArray();
								SimpleDateFormat sdf1=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
								//Date temp= sdf1.parse((String) arr1[0]);
								int index=0;
//								for (int i = 1; i < arr1.length; i++) {
//									Date dd = sdf1.parse((String) arr1[i]);
//									if(dd.getTime()>temp.getTime()){
//										temp=dd;
//										index=i;
//									}
//								}
								
								sheet.getRow(2).getCell(1).setCellValue(arr1[index].toString());
							}
							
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
							}else if("SFTP".equalsIgnoreCase(mediaType)){
								sheet.getRow(5).getCell(1).setCellValue(Ip);// Ip
								sheet.getRow(6).getCell(1).setCellValue(filePath);// 文件路径
							}
							
							String[] datas ={"敏感","误扫","非敏感"};
							XSSFDataValidationHelper dvHelper = new XSSFDataValidationHelper(sheet2);
							XSSFDataValidationConstraint dvConstraint = (XSSFDataValidationConstraint) dvHelper
									.createExplicitListConstraint(datas);
							CellRangeAddressList  addressList = new CellRangeAddressList(0,arr.length, 7, 7);
							XSSFDataValidation  validation = (XSSFDataValidation) dvHelper.createValidation(dvConstraint, addressList);
							sheet2.addValidationData(validation);
							
							String[] datas2 ={"未审核","通过","不通过"};
							XSSFDataValidationConstraint dvConstraint2 = (XSSFDataValidationConstraint) dvHelper
									.createExplicitListConstraint(datas2);
							CellRangeAddressList  addressList2 = new CellRangeAddressList(0,arr.length, 10, 10);
							XSSFDataValidation  validation2 = (XSSFDataValidation) dvHelper.createValidation(dvConstraint2, addressList2);
							sheet2.addValidationData(validation2);
							
						//	String[] datas3 ={"未审核","通过","不通过"};
							
						//	String[] datas3 = elementName.toArray(new String[0]);
							//----------------------------------------------------------------------------
							List<String> elementNames = new ArrayList<String>();
							for(ElementSearchDetails ElementSearchDetails :elementName){
								
								String elementName1 = ElementSearchDetails.getElementName();
								if(null != elementName1 && !"".equals(elementName1.trim())){
									elementNames.add(elementName1);
								}
								
							}
							
							String[] datas3 = elementNames.toArray(new String[0]);
							
						//	list.get(i).getElementName()
							
							XSSFDataValidationConstraint dvConstraint3 = (XSSFDataValidationConstraint) dvHelper
									.createExplicitListConstraint(datas3);
							CellRangeAddressList  addressList3 = new CellRangeAddressList(0,arr.length, 3,3);
							XSSFDataValidation  validation3 = (XSSFDataValidation) dvHelper.createValidation(dvConstraint3, addressList3);
							sheet2.addValidationData(validation3);
							//--------------------------------------------------------------------------------------------------------------
							
							int arr_length = arr.length;
							
							
							int rate10 = arr_length/10;//总量分成10份
							int rate =0;//百分比
							Long startTime = System.currentTimeMillis();
							long endTime = System.currentTimeMillis();
								
							for (int j = 0; j < arr_length; j++) {
								
								String string2 = (String) arr[j];

								String[] sp = string2.split(",");

								String ss1 = sp[1].trim()+","+sp[2].trim();
								set2.add(ss1);
								
								if (sheet2.getRow(j + 1) == null) {
									XSSFRow row = sheet2.createRow(j + 1);
									XSSFCell cell0 = row.createCell(0);
									cell0.setCellStyle(borderStyle);
									cell0.setCellValue(sp[1]);
									XSSFCell cell1 = row.createCell(1);
									cell1.setCellStyle(borderStyle);
									cell1.setCellValue(sp[2]);
									XSSFCell cell2 = row.createCell(2);
									cell2.setCellStyle(borderStyle);
									cell2.setCellValue(sp[3]);
									XSSFCell cell3 = row.createCell(3);
									cell3.setCellStyle(borderStyle);
									cell3.setCellValue(sp[4]);
									XSSFCell cell4 = row.createCell(4);
									cell4.setCellStyle(borderStyle);
									cell4.setCellValue(sp[5]);
									XSSFCell cell5 = row.createCell(5);
									cell5.setCellStyle(borderStyle);
									cell5.setCellValue(sp[6]);
									XSSFCell cell6 = row.createCell(6);
									cell6.setCellStyle(borderStyle);
									cell6.setCellValue(sp[7]);
									Cell cell7 = row.createCell(7);
									cell7.setCellStyle(borderStyle);
									cell7.setCellValue(sp[8]);
									Cell cell8 = row.createCell(8);
									cell8.setCellStyle(borderStyle);
									cell8.setCellValue(sp[9]);
									Cell cell9 = row.createCell(9);
									cell9.setCellStyle(borderStyle);
									cell9.setCellValue(sp[10]);
									Cell cell10 = row.createCell(10);
									cell10.setCellStyle(borderStyle);
									cell10.setCellValue(sp[11]);
								}else {
									sheet2.getRow(j + 1).getCell(0).setCellValue(sp[1]);
									sheet2.getRow(j + 1).getCell(1).setCellValue(sp[2]);
									sheet2.getRow(j + 1).getCell(2).setCellValue(sp[3]);
									sheet2.getRow(j + 1).getCell(3).setCellValue(sp[4]);
									sheet2.getRow(j + 1).getCell(4).setCellValue(sp[5]);
									sheet2.getRow(j + 1).getCell(5).setCellValue(sp[6]);
									sheet2.getRow(j + 1).getCell(6).setCellValue(sp[7]);
									sheet2.getRow(j + 1).getCell(7).setCellValue(sp[8]);
									sheet2.getRow(j + 1).getCell(8).setCellValue(sp[9]);
									sheet2.getRow(j + 1).getCell(9).setCellValue(sp[10]);
									sheet2.getRow(j + 1).getCell(10).setCellValue(sp[11]);
								}
								
								
								if(rate10>=1 && j%rate10==0){
									rate = rate+10;
									if(rate<=100){
										//endTime  startTime
										endTime = System.currentTimeMillis();
										logger.info("导出百分比"+rate+"%用时："+(endTime-startTime)/1000+"秒！");	
										
										startTime = System.currentTimeMillis();
									}else{
										logger.info("................................");	
									}
									
								}else{
									
								}
								
								
						}
							
							logger.info("arr完成！");	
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
						logger.info("set2完成！");	
						/*****************************敏感信息备注*****************************/
						int i=0;
						for(int j=0;j<elementName.size();j++){
							
							String new_elementName = elementName.get(j).getElementName();
							
							if(null == new_elementName || "".equals(new_elementName.trim())){
								continue;
							}
							
							if (sheet3.getRow(i + 1) == null || sheet3.getRow(i + 1).getCell(0)==null){
								XSSFRow row = sheet3.createRow(i + 1);
								XSSFCell cell9 = row.createCell(0);
								cell9.setCellStyle(borderStyle);
								cell9.setCellValue(new_elementName);
								XSSFCell cell10 = row.createCell(2);
								cell10.setCellStyle(borderStyle);
								cell10.setCellValue("");
							}else{
								sheet3.getRow(i + 1).getCell(0).setCellValue(new_elementName);
							}
							i++;
						}
						logger.info("elementName完成！");
						for(int j=0;j<scanElementName.size();j++){
							if (sheet3.getRow(j + 1) == null || sheet3.getRow(j + 1).getCell(2)==null){
								XSSFRow row = sheet3.createRow(j + 1);
								XSSFCell cell9 = row.createCell(2);
								cell9.setCellStyle(borderStyle);
								cell9.setCellValue(scanElementName.get(j).getElementName());
							}else{
								String scanElemnetname = scanElementName.get(j).getElementName();
								
								sheet3.getRow(j + 1).getCell(2).setCellValue(scanElemnetname);
							}
						}
						logger.info("scanElementName完成！");
						/**********************************************************************/
					}
					//ByteArrayOutputStream os = new ByteArrayOutputStream();
					try {
						logger.info("开始写入！");
						long startTime = System.currentTimeMillis();
						workbook.write(excelOs);
						long endTime = System.currentTimeMillis();
						logger.info("写入完成！用时："+(endTime-startTime)/1000+"秒！");
					} catch (Exception e) {
						e.printStackTrace();
					}finally{
						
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
				logger.error("[ScanResultExportController.java] writeToExcel() 解析XLSX格式文件失败!");
				e.printStackTrace();
			}
		}else if("XLS".equals(extName)){
			
			InputStream is = null;
			HSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				logger.error("[ScanResultExportController.java] writeToExcel() 读取模板文件失败!");
				this.easyui_outJsonByErrorMsg("导出失败!");
				e1.printStackTrace();
				return;
			}
			
			try {
				workbook = new HSSFWorkbook(is);
			} catch (IOException e1) {
				logger.error("[ScanResultExportController.java] writeToExcel() 创建HSSFWorkbook失败!");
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
							 date.add(split[7]);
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
							
							if(date.size()>0){
								Object[] arr1 = date.toArray();
								SimpleDateFormat sdf1=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
								Date temp= sdf1.parse((String) arr1[0]);
								int index=0;
								for (int i = 1; i < arr1.length; i++) {
									Date dd = sdf1.parse((String) arr1[i]);
									if(dd.getTime()>temp.getTime()){
										temp=dd;
										index=i;
									}
								}
								
								sheet.getRow(2).getCell(1).setCellValue(arr1[index].toString());
							}
							
							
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
							
							String[] datas ={"敏感","误扫","非敏感"};
							DVConstraint dvConstraint = DVConstraint.createExplicitListConstraint(datas);
							CellRangeAddressList  addressList = new CellRangeAddressList(0, arr.length, 7, 7);
							HSSFDataValidation  validation = new HSSFDataValidation(addressList, dvConstraint);
							sheet2.addValidationData(validation);
							
							String[] datas2 ={"未审核","通过","不通过"};
							DVConstraint dvConstraint2 = DVConstraint.createExplicitListConstraint(datas2);
							CellRangeAddressList  addressList2 = new CellRangeAddressList(0, arr.length, 10, 10);
							HSSFDataValidation  validation2 = new HSSFDataValidation(addressList2, dvConstraint2);
							sheet2.addValidationData(validation2);
							for (int j = 0; j < arr.length; j++) {
								
								String string2 = (String) arr[j];

								String[] sp = string2.split(",");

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
									HSSFCell cell6 = row.createCell(6);
									cell6.setCellStyle(cellStyle);
									cell6.setCellValue(sp[7]);
									HSSFCell cell7 = row.createCell(7);
									cell7.setCellStyle(cellStyle);
									cell7.setCellValue(sp[8]);
									HSSFCell cell8 = row.createCell(8);
									cell8.setCellStyle(cellStyle);
									cell8.setCellValue(sp[9]);
									HSSFCell cell9 = row.createCell(9);
									cell9.setCellStyle(cellStyle);
									cell9.setCellValue(sp[10]);
									HSSFCell cell10 = row.createCell(10);
									cell10.setCellStyle(cellStyle);
									cell10.setCellValue(sp[11]);
						
								}else {
									sheet2.getRow(j + 1).getCell(0).setCellValue(sp[1]);
									sheet2.getRow(j + 1).getCell(1).setCellValue(sp[2]);
									sheet2.getRow(j + 1).getCell(2).setCellValue(sp[3]);
									sheet2.getRow(j + 1).getCell(3).setCellValue(sp[4]);
									sheet2.getRow(j + 1).getCell(4).setCellValue(sp[5]);
									sheet2.getRow(j + 1).getCell(5).setCellValue(sp[6]);
									sheet2.getRow(j + 1).getCell(6).setCellValue(sp[7]);
									sheet2.getRow(j + 1).getCell(7).setCellValue(sp[8]);
									sheet2.getRow(j + 1).getCell(8).setCellValue(sp[9]);
									sheet2.getRow(j + 1).getCell(9).setCellValue(sp[10]);
									sheet2.getRow(j + 1).getCell(10).setCellValue(sp[11]);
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
						workbook.write(excelOs);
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
			   
			   logger.info("开始下载！");
			   long startTime = System.currentTimeMillis();
			    byte[] content = excelOs.toByteArray();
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
		        	 logger.info("下载读取开始！");
		            bis = new BufferedInputStream(ins);
		            bos = new BufferedOutputStream(out);
	
		            byte[] buff = new byte[2048];
		            int bytesRead;
	
		            // Simple read/write loop.
		            while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
		                bos.write(buff, 0, bytesRead);
		            }
		            long endTime = System.currentTimeMillis();
		            logger.info("下载完成！用时："+(endTime-startTime)/1000+"秒！");
		        } catch (final IOException e) {
		            throw e;
		        } finally {
		            if (bis != null)
		                bis.close();
		            if (bos != null)
		                bos.close();
		           
		        }
		} catch (Exception e) {
			logger.info("[ScanResultExportController.java] writeToExcel() 下载文件时异常!");
			e.printStackTrace();
		}finally{
			 if (excelOs != null){
				 try {
					excelOs.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			 }
	            	
		}
		// 删除创建的新文件
		deleteFile(newFile);
	}
	//
	/**
	 * @author liujj
	 *将大数据量内容写入到Excel中
	 *2017-6-18
	 */
	public void writeBigDataToExcel(List<ScanResultsBean> list,List<ElementSearchDetails> elementName,SourceTargetDef sourceTargetDef,HttpServletRequest request,HttpServletResponse response) throws IOException{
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
		
		for(int i=0;i<list.size();i++){
			Map<String,Object> map1 = new HashMap<String,Object>();
			map1.put("SCAN_NO", list.get(i).getScanNo()); //任务标号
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
			map1.put("ATTRIBUTE1", list.get(i).getAttribute1()); //百分比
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
					String s6 = (String) map.get("SCAN_DATE"); //扫描日期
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
					}else if(status==5){
						s7 = "非敏感";
					}
					Object object2 =  map.get("SCAN_WAY"); //扫描方式
					int scanWay = Integer.parseInt(String.valueOf(object2));
					String s8 = "";
					if(scanWay==1){
						s8 = "全量";
					}else if(scanWay==2){
						s8 = "增量";
					}
					//String s9 = (String) map.get("ELEMENT_ID"); //敏感信息ID
					//String s10 = (String) map.get("SELECTED_ALGORITHM"); //脱敏算法ID
					String s9 = (String) map.get("ATTRIBUTE1");//百分比
					
					if (
						s0 != null && !("".equals(s0)) &&
						s1 != null && !("".equals(s1)) &&
					    s2 != null && !("".equals(s2)) &&
					    s3 != null && !("".equals(s3)) &&
					    s4 != null && !("".equals(s4)) &&
					    s6 != null && !("".equals(s6)) &&
					    s7 != null && !("".equals(s7)) &&
					    s8 != null && !("".equals(s8)) 
						) {
						cdString = s0+","+s1 + "," + s2 + "," + s3 + "," + s4 + ","
								+ s6 + "," + s7 + "," + s8 + "," + s9;
						list1.add(cdString);
					}
					
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}
            
            try {
            	 //大数据量写法
    		    SXSSFWorkbook wb = new SXSSFWorkbook(100); // 这里100是在内存中的数量，如果大于此数量时，会写到硬盘，以避免在内存导致内存溢出
                // header 标题  
                Font titleFont = wb.createFont();  
                titleFont.setBoldweight(HSSFFont.BOLDWEIGHT_BOLD);  
                titleFont.setFontName("微软雅黑");
                CellStyle titleCellStyle = wb.createCellStyle();  
                titleCellStyle.setAlignment(HSSFCellStyle.ALIGN_LEFT);  
                titleCellStyle.setFont(titleFont);
                titleCellStyle.setFillBackgroundColor(new HSSFColor.LIGHT_ORANGE().getIndex());
                titleCellStyle.setBorderBottom(HSSFCellStyle.BORDER_THIN);   
                titleCellStyle.setBorderTop(HSSFCellStyle.BORDER_THIN);   
                titleCellStyle.setBorderLeft(HSSFCellStyle.BORDER_THIN);   
                titleCellStyle.setBorderRight(HSSFCellStyle.BORDER_THIN);  
                
                CellStyle sh2titleCellStyle = wb.createCellStyle();  
                sh2titleCellStyle.setAlignment(HSSFCellStyle.ALIGN_CENTER);  
                sh2titleCellStyle.setFont(titleFont);
                sh2titleCellStyle.setFillBackgroundColor(new HSSFColor.LIGHT_ORANGE().getIndex());
                sh2titleCellStyle.setBorderBottom(HSSFCellStyle.BORDER_THIN);   
                sh2titleCellStyle.setBorderTop(HSSFCellStyle.BORDER_THIN);   
                sh2titleCellStyle.setBorderLeft(HSSFCellStyle.BORDER_THIN);   
                sh2titleCellStyle.setBorderRight(HSSFCellStyle.BORDER_THIN);  
                
                CellStyle wbborderStyle = wb.createCellStyle(); 
                wbborderStyle.setBorderBottom(HSSFCellStyle.BORDER_THIN);   
                wbborderStyle.setBorderTop(HSSFCellStyle.BORDER_THIN);   
                wbborderStyle.setBorderLeft(HSSFCellStyle.BORDER_THIN);   
                wbborderStyle.setBorderRight(HSSFCellStyle.BORDER_THIN);  
                
    			Sheet sh1 = wb.createSheet("数据库基本信息");
    			Sheet sh2 = wb.createSheet("敏感信息");
    			Sheet sh3 = wb.createSheet("敏感信息备注");
    		   
    			
                Set<String> runid = new HashSet<String>();
                Set<String> date = new HashSet<String>();
                Set<String> user = new HashSet<String>();
					// 写数据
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
								//大数据写法
								Row sh1row0 = sh1.createRow(0);
								//任务编号
								Cell sh1r0c0 = sh1row0.createCell(0);
								sh1r0c0.setCellStyle(titleCellStyle);
								sh1r0c0.setCellValue("任务编号");
								
								Cell sh1r0c1 = sh1row0.createCell(1);
								sh1r0c1.setCellStyle(wbborderStyle);
								sh1r0c1.setCellValue(runid1);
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
								//大数据写法
								//扫描用户
								Row sh1row1 = sh1.createRow(1);
								
								Cell sh1r1c0 = sh1row1.createCell(0);
								sh1r1c0.setCellStyle(titleCellStyle);
								sh1r1c0.setCellValue("扫描用户");
								
								Cell sh1r1c1 = sh1row1.createCell(1);
								sh1r1c1.setCellStyle(wbborderStyle);
								sh1r1c1.setCellValue(user1);
							}
							
							if(date.size()>0){
								Object[] arr1 = date.toArray();
								SimpleDateFormat sdf1=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
								Date temp= sdf1.parse((String) arr1[0]);
								int index=0;
								for (int i = 1; i < arr1.length; i++) {
									Date dd = sdf1.parse((String) arr1[i]);
									if(dd.getTime()>temp.getTime()){
										temp=dd;
										index=i;
									}
								}
								//大数据写法
								Row sh1row2 = sh1.createRow(2);
								//扫描时间
								Cell sh1r2c0 = sh1row2.createCell(0);
								sh1r2c0.setCellStyle(titleCellStyle);
								sh1r2c0.setCellValue("扫描时间");
								
								Cell sh1r2c1 = sh1row2.createCell(1);
								sh1r2c1.setCellStyle(wbborderStyle);
								sh1r2c1.setCellValue(arr1[index].toString());
							}
							
							Users user2 = (Users) this.session.getAttribute("user");
							String username= user2.getUserName(); //用户
							String department = user2.getCustomerName(); //部门
							//大数据写法
							// 校对人
							Row sh1row3 = sh1.createRow(3);
							
							Cell sh1r3c0 = sh1row3.createCell(0);
							sh1r3c0.setCellStyle(titleCellStyle);
							sh1r3c0.setCellValue("校对人");
							
							Cell sh1r3c1 = sh1row3.createCell(1);
							sh1r3c1.setCellStyle(wbborderStyle);
							sh1r3c1.setCellValue(username);
							
							// 校对人所属部门
							Row sh1row4 = sh1.createRow(4);
							
							Cell sh1r4c0 = sh1row4.createCell(0);
							sh1r4c0.setCellStyle(titleCellStyle);
							sh1r4c0.setCellValue("校对人所属部门");
							
							Cell sh1r4c1 = sh1row4.createCell(1);
							sh1r4c1.setCellStyle(wbborderStyle);
							sh1r4c1.setCellValue(department);
							
							//大数据写法
							//扫描数据库IP地址
							Row sh1row5 = sh1.createRow(5);
							
							Cell sh1r5c0 = sh1row5.createCell(0);
							sh1r5c0.setCellStyle(titleCellStyle);
							sh1r5c0.setCellValue("扫描数据库IP地址");
							
							Cell sh1r5c1 = sh1row5.createCell(1);
							sh1r5c1.setCellStyle(wbborderStyle);
							
							
							Row sh1row6 = sh1.createRow(6);
							
							Cell sh1r6c0 = sh1row6.createCell(0);
							sh1r6c0.setCellStyle(titleCellStyle);
							sh1r6c0.setCellValue("扫描数据库实例(或文件路径)");
							
							Cell sh1r6c1 = sh1row6.createCell(1);
							sh1r6c1.setCellStyle(wbborderStyle);
							
							
							if("DB".equalsIgnoreCase(mediaType)){
								//大数据写法
								sh1r5c1.setCellValue(Ip);
								sh1r6c1.setCellValue(dataBaseName);
							}else if("FILE".equalsIgnoreCase(mediaType)){
								//大数据写法
								sh1r5c1.setCellValue("127.0.0.1");
								sh1r6c1.setCellValue(filePath);
							}
							
							Row sh1row7 = sh1.createRow(7);
							
							Cell sh1r7c0 = sh1row7.createCell(0);
							sh1r7c0.setCellStyle(titleCellStyle);
							sh1r7c0.setCellValue("本次扫描的用户");
							
							Cell sh1r7c1 = sh1row7.createCell(1);
							sh1r7c1.setCellStyle(titleCellStyle);
							sh1r7c1.setCellValue("本次扫描的表");
							
//							String[] datas ={"敏感","误扫"};
//							XSSFDataValidationHelper dvHelper = new XSSFDataValidationHelper(sheet2);
//							XSSFDataValidationConstraint dvConstraint = (XSSFDataValidationConstraint) dvHelper
//									.createExplicitListConstraint(datas);
//							CellRangeAddressList  addressList = new CellRangeAddressList(0,arr.length, 5, 5);
//							XSSFDataValidation  validation = (XSSFDataValidation) dvHelper.createValidation(dvConstraint, addressList);
//							sheet2.addValidationData(validation);
							
							//sh2标题
							Row sh2row0 = sh2.createRow(0);
							
							Cell sh2r0c0 = sh2row0.createCell(0);
							sh2r0c0.setCellStyle(sh2titleCellStyle);
							sh2r0c0.setCellValue("用户");
							
							Cell sh2r0c1 = sh2row0.createCell(1);
							sh2r0c1.setCellStyle(sh2titleCellStyle);
							sh2r0c1.setCellValue("表名");
							
							Cell sh2r0c2 = sh2row0.createCell(2);
							sh2r0c2.setCellStyle(sh2titleCellStyle);
							sh2r0c2.setCellValue("列名");
							
							Cell sh2r0c3 = sh2row0.createCell(3);
							sh2r0c3.setCellStyle(sh2titleCellStyle);
							sh2r0c3.setCellValue("敏感信息");
							
							Cell sh2r0c4 = sh2row0.createCell(4);
							sh2r0c4.setCellStyle(sh2titleCellStyle);
							sh2r0c4.setCellValue("扫描日期");
							
							Cell sh2r0c5 = sh2row0.createCell(5);
							sh2r0c5.setCellStyle(sh2titleCellStyle);
							sh2r0c5.setCellValue("状态");
							
							Cell sh2r0c6 = sh2row0.createCell(6);
							sh2r0c6.setCellStyle(sh2titleCellStyle);
							sh2r0c6.setCellValue("扫描方式");
							
							Cell sh2r0c7 = sh2row0.createCell(7);
							sh2r0c7.setCellStyle(sh2titleCellStyle);
							sh2r0c7.setCellValue("匹配率");
							
							for (int j = 0; j < arr.length; j++) {
								
								String string2 = (String) arr[j];

								String[] sp = string2.split(",");

								String ss1 = sp[1].trim()+","+sp[2].trim();
								set2.add(ss1);
								
								//大数据量写法
								Row wbrow2 = sh2.createRow(j + 1);
								Cell wbcell0 = wbrow2.createCell(0);
								wbcell0.setCellStyle(wbborderStyle);
								wbcell0.setCellValue(sp[1]);
								Cell wbcell1 = wbrow2.createCell(1);
								wbcell1.setCellStyle(wbborderStyle);
								wbcell1.setCellValue(sp[2]);
								Cell wbcell2 = wbrow2.createCell(2);
								wbcell2.setCellStyle(wbborderStyle);
								wbcell2.setCellValue(sp[3]);
								Cell wbcell3 = wbrow2.createCell(3);
								wbcell3.setCellStyle(wbborderStyle);
								wbcell3.setCellValue(sp[4]);
								Cell wbcell4 = wbrow2.createCell(4);
								wbcell4.setCellStyle(wbborderStyle);
								wbcell4.setCellValue(sp[5]);
								Cell wbcell5 = wbrow2.createCell(5);
								wbcell5.setCellStyle(wbborderStyle);
								wbcell5.setCellValue(sp[6]);
								Cell wbcell6 = wbrow2.createCell(6);
								wbcell6.setCellStyle(wbborderStyle);
								wbcell6.setCellValue(sp[7]);
								Cell wbcell7 = wbrow2.createCell(7);
								wbcell7.setCellStyle(wbborderStyle);
								wbcell7.setCellValue(sp[8]);
								
						}
						if(set2.size()>0){
							Object[] array = set2.toArray();
							for (int i = 0; i < array.length; i++) {
								String string=(String) array[i];
								String[] sp1 = string.split(",");
								//大数据量写法
								Row sh1row = sh1.createRow(i + 8);
								Cell sh1cell7 = sh1row.createCell(0);
								sh1cell7.setCellStyle(wbborderStyle);
								sh1cell7.setCellValue(sp1[0]);
								Cell sh1cell8 = sh1row.createCell(1);
								sh1cell8.setCellStyle(wbborderStyle);
								sh1cell8.setCellValue(sp1[1]);
						   }
					    }
						/*****************************敏感信息备注*****************************/
						//sh2标题
						Row sh3row0 = sh3.createRow(0);
						
						Cell sh3r0c0 = sh3row0.createCell(0);
						sh3r0c0.setCellStyle(sh2titleCellStyle);
						sh3r0c0.setCellValue("敏感信息");
						
						for(int i=0;i<elementName.size();i++){
							//大数据量写法
							Row sh3row = sh3.createRow(i + 1);
							Cell sh3cell9 = sh3row.createCell(0);
							sh3cell9.setCellStyle(wbborderStyle);
							sh3cell9.setCellValue(elementName.get(i).getElementName());
						}
						/**********************************************************************/
					}
				//大数据量写法
				// 新的文件名
				String excelName = "temp" + System.currentTimeMillis() + ".xlsx";
				response.setContentType("application/msexcel;charset=UTF-8");  
			        response.setHeader("Content-Disposition", "attachment;filename="  
			            + new String(excelName.getBytes("UTF-8"),  
			                "ISO-8859-1"));  
			        OutputStream out = response.getOutputStream();  
			        wb.write(out);  
			        out.close();  
//				}
			} catch (Exception e) {
				logger.info("[ScanResultExportController.java] writeToExcel() 下载文件时异常!");
				e.printStackTrace();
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
		String string = ScanResultExportController.class.getResource("").getFile().toString().replace("file:/", "").replace("%20", " ");
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//template4.xlsx");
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
	 * 读取excel模板，并复制到新文件中供写入和下载
	 *
	 * @return
	 */
	public File createCompareNewFile() {
		// 读取模板，并赋值到新文件
		// 文件模板路径
		String string = ScanResultExportController.class.getResource("").getFile().toString().replace("file:/", "").replace("%20", " ");
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//scanmetacomparetemplate.xlsx");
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


	@RequestMapping("/exportCompareExcel")
	public void exportCompareExcel(@RequestParam(required=true)String scanTaskId,
							HttpServletRequest request, HttpServletResponse response){
		logger.info("导出对比结果！");
		List<CompareScanMetaResult> listResult = null;
		//SourceTargetDef std = null;
		//List<ElementSearchDetails> elementName = null;
		//List<ElementSearchDetails> scanElementName = null;
	//	String sensitive = request.getParameter("sensitive");
		//sensitive = (sensitive==null || sensitive.trim().equals(""))?"ALL":sensitive;
		try {
			try {
				//获得导出的数据集
				//getCompareScanConfResult
				listResult = getScanResultsData(scanTaskId);
				//获取数据源与目标表中的数据
			//	std = getSourceTargetDefData(scanTaskId);
				//获取当前模板下的所有敏感信息名称
			//	elementName = getElementName(scanTaskId);
			//	scanElementName = queryElementNameByScanTaskId(scanTaskId);
			} catch (Exception e) {
				e.printStackTrace();
				this.easyui_outJsonByErrorMsg("导出对比结果失败!");
				return;
			}
			logger.info("[ScanResultExportController.java]  Excel对比结果开始导出!!!");
			//调用writeToExcel写入到excel中
			writeCompareToExcel(listResult,null,null,null,request,response);
			//writeBigDataToExcel(listResult,elementName,std,request,response);
			logger.info("[ScanResultExportController.java]  Excel对比结果导出结束!!!");
			//this.easyui_outJsonByMsg("导出成功!");
		} catch (Exception e) {
			//this.easyui_outJsonByErrorMsg("导出失败!");
			e.printStackTrace();
		}
	}


	//根据scanTaskId查询扫描结果数据
	public List<CompareScanMetaResult> getScanResultsData(String scanTaskId) {

		List<CompareScanMetaResult> lists = scanService.getCompareScanConfResult(scanTaskId,null,null,null);
		return lists;
	}


	//写入到Excel中
	public void writeCompareToExcel(List<CompareScanMetaResult> list,List<ElementSearchDetails> elementName,List<ElementSearchDetails> scanElementName,SourceTargetDef sourceTargetDef,HttpServletRequest request,HttpServletResponse response){
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		List<Map<String,Object>> listm = new ArrayList<Map<String,Object>>();
		List<String> list1 = new ArrayList<String>();
		Set<String> set2 = new HashSet<String>();
		if(null==list || list.size()<=0){
			this.easyui_outJsonByErrorMsg("导出失败!数据为空！");
			return;
		}else{
			logger.info("导出数据量【list.size()】=:"+list.size());
		}
		for(int i=0;i<list.size();i++){
			Map<String,Object> map1 = new HashMap<String,Object>();
			/*TABLE_OWNER，SYS_TEAM，SYS_CODE，SYS_NAME，TABLE_NAME，TABLE_CN_NAME，COLUMN_NAME
			，COLUMN_CN_NAME，ELEMENT_NAME，SCAN_DATE，
			STATUS，MATCHING_RATIO，META_ELEMENT_NAME，COMPARE_RESULT，MASKING_RESULT*/
//扫描用户,归属团队,系统三位简称,系统中文名,表名,表中文名,列名,列中文名,敏感信息（扫描）,
// 扫描日期,状态,匹配率,敏感信息（元数据）,对比结果,脱敏结果
			map1.put("TABLE_OWNER", list.get(i).getTableOwner()); //扫描用户
			map1.put("SYS_TEAM", list.get(i).getSysTeam()); //归属团队
			map1.put("SYS_CODE", list.get(i).getSysCode()); //系统三位简称
			map1.put("SYS_NAME",list.get(i).getSysName()); //系统中文名
			map1.put("TABLE_NAME", list.get(i).getTableName());//表名
			map1.put("TABLE_CN_NAME", list.get(i).getTableCnName());//表中文名
			map1.put("COLUMN_NAME", list.get(i).getColumnName());//列名
			map1.put("COLUMN_CN_NAME", list.get(i).getColumnCnName());//列中文名,
			map1.put("ELEMENT_NAME", list.get(i).getElementName());//敏感信息（扫描）
			map1.put("SCAN_DATE", list.get(i).getScanDate());//扫描日期
			map1.put("STATUS", list.get(i).getStatus());//状态
			map1.put("MATCHING_RATIO", list.get(i).getMatchingRatio());//匹配率
			map1.put("META_ELEMENT_NAME", list.get(i).getMetaElementName());//敏感信息（元数据）
			map1.put("COMPARE_RESULT", list.get(i).getCompareResult());//对比结果
			map1.put("MASKING_RESULT", list.get(i).getMaskingResult());//脱敏结果
			listm.add(map1);
		}
		SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		if(null!= listm && listm.size()>0){
			logger.info("listm.size()==:"+listm.size());
			//遍历listm
			StringBuffer line = new StringBuffer("");
			Map<String, String> categorys = DictUtil.dicMap.get("ELEMENT_CATEGORY");
			for(int i=0;i<listm.size();i++){
				Map<String, Object> map = listm.get(i);
				try {
				/*	扫描用户	归属团队	系统三位简称	系统中文名	表名	表中文名	列名	列中文名	样本	扫描日期	匹配率
				敏感信息（扫描）	敏感信息（元数据）	对比结果*/
					String s1 = (String) map.get("TABLE_OWNER"); //扫描用户
					String s2 = (String) map.get("SYS_TEAM"); //归属团队
					String s3 = (String) map.get("SYS_CODE"); //系统三位简称
					String s4 = (String) map.get("SYS_NAME"); //系统中文名
					String s5 = (String) map.get("TABLE_NAME"); //表名
					String s6 = (String) map.get("TABLE_CN_NAME"); //表中文名
					String s7 = (String) map.get("COLUMN_NAME"); //列名
					String s8 = (String) map.get("COLUMN_CN_NAME"); //列中文名
					String s9 = (String) map.get("MASKING_RESULT"); //样本  脱敏结果
					String s10  = sdf1.format(map.get("SCAN_DATE"));; //扫描日期
					String s11 = (String) map.get("MATCHING_RATIO"); //匹配率
					String s12 = (String) map.get("ELEMENT_NAME"); //敏感信息（扫描）
					String s13 = (String) map.get("META_ELEMENT_NAME"); //敏感信息（元数据）
					String s14 = (String) map.get("COMPARE_RESULT"); //对比结果
					line.append(s1).append("^A").append(s2).append("^A").append(s3).append("^A").append(s4).append("^A");
					line.append(s5).append("^A").append(s6).append("^A").append(s7).append("^A").append(s8).append("^A");
					line.append(s9).append("^A").append(s10).append("^A").append(s11).append("^A").append(s12).append("^A");
					line.append(s13).append("^A").append(s14);
					list1.add(line.toString());
					line.setLength(0);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}
		// copy---模板到新路径
		File newFile = createCompareNewFile();
		newfile = newFile.getPath();
		newname = newFile.getName();
		ByteArrayOutputStream excelOs = new ByteArrayOutputStream();
		// 1----写入excel模板 -------newFile
		// 新文件写入数据，并下载
		String extName = ExcelUtil.getExtensionName(newfile).toUpperCase();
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
				logger.error("[ScanResultExportController.java] writeToExcel() 创建XSSFWorkbook失败!");
				this.easyui_outJsonByErrorMsg("导出失败!");
				e1.printStackTrace();
				return;
			}
			//XSSFSheet sheet = null;
			XSSFSheet sheet2 = null;
			// 创建单元格样式对象
			XSSFCellStyle borderStyle = (XSSFCellStyle)workbook.createCellStyle();
			borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
			borderStyle.setBorderTop(CellStyle.BORDER_THIN);
			borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
			borderStyle.setBorderRight(CellStyle.BORDER_THIN);
			//sheet =  workbook.getSheetAt(0);
			sheet2= workbook.getSheetAt(0);
			Set<String> runid = new HashSet<String>();
			Set<String> date = new HashSet<String>();
			Set<String> user = new HashSet<String>();
			try {
				logger.info("--------------------------------->"+(sheet2 != null));
				if(sheet2 != null){
					// 写数据
					//FileOutputStream fos = new FileOutputStream(newFile);
					if(null!= list1 && list1.size()>0){

						logger.info("开始写入数据list1.size()=:"+list1.size());
						Object[] arr = list1.toArray();
						XSSFDataValidationHelper dvHelper = new XSSFDataValidationHelper(sheet2);
						String[] datas ={"敏感","误扫"};
						XSSFDataValidationConstraint dvConstraint = (XSSFDataValidationConstraint) dvHelper
								.createExplicitListConstraint(datas);
						CellRangeAddressList  addressList = new CellRangeAddressList(0,arr.length, 7, 7);
						XSSFDataValidation  validation = (XSSFDataValidation) dvHelper.createValidation(dvConstraint, addressList);
						sheet2.addValidationData(validation);
						int arr_length = arr.length;
						int rate10 = arr_length/10;//总量分成10份
						int rate =0;//百分比
						Long startTime = System.currentTimeMillis();
						long endTime = System.currentTimeMillis();
						for (int j = 0; j < arr_length; j++) {
							String string2 = (String) arr[j];
							string2 = "^A"+string2;
//							logger.info("string2=:"+string2);
							String[] sp = string2.split("\\^A",-1);
							if (sheet2.getRow(j + 1) == null) {
								XSSFRow row = sheet2.createRow(j + 1);
								XSSFCell cell0 = row.createCell(0);
								cell0.setCellStyle(borderStyle);
								cell0.setCellValue(sp[1]);
								XSSFCell cell1 = row.createCell(1);
								cell1.setCellStyle(borderStyle);
								cell1.setCellValue(sp[2]);
								XSSFCell cell2 = row.createCell(2);
								cell2.setCellStyle(borderStyle);
								cell2.setCellValue(sp[3]);
								XSSFCell cell3 = row.createCell(3);
								cell3.setCellStyle(borderStyle);
								cell3.setCellValue(sp[4]);
								XSSFCell cell4 = row.createCell(4);
								cell4.setCellStyle(borderStyle);
								cell4.setCellValue(sp[5]);
								XSSFCell cell5 = row.createCell(5);
								cell5.setCellStyle(borderStyle);
								cell5.setCellValue(sp[6]);
								XSSFCell cell6 = row.createCell(6);
								cell6.setCellStyle(borderStyle);
								cell6.setCellValue(sp[7]);
								Cell cell7 = row.createCell(7);
								cell7.setCellStyle(borderStyle);
								cell7.setCellValue(sp[8]);
								Cell cell8 = row.createCell(8);
								cell8.setCellStyle(borderStyle);
								cell8.setCellValue(sp[9]);
								Cell cell9 = row.createCell(9);
								cell9.setCellStyle(borderStyle);
								cell9.setCellValue(sp[10]);
								Cell cell10 = row.createCell(10);
								cell10.setCellStyle(borderStyle);
								cell10.setCellValue(sp[11]);
								Cell cell11 = row.createCell(11);
								cell11.setCellStyle(borderStyle);
								cell11.setCellValue(sp[12]);
								Cell cell12 = row.createCell(12);
								cell12.setCellStyle(borderStyle);
								cell12.setCellValue(sp[13]);
								Cell cell13 = row.createCell(13);
								cell13.setCellStyle(borderStyle);
								cell13.setCellValue(sp[14]);
							}else {
								sheet2.getRow(j + 1).getCell(0).setCellValue(sp[1]);
								sheet2.getRow(j + 1).getCell(1).setCellValue(sp[2]);
								sheet2.getRow(j + 1).getCell(2).setCellValue(sp[3]);
								sheet2.getRow(j + 1).getCell(3).setCellValue(sp[4]);
								sheet2.getRow(j + 1).getCell(4).setCellValue(sp[5]);
								sheet2.getRow(j + 1).getCell(5).setCellValue(sp[6]);
								sheet2.getRow(j + 1).getCell(6).setCellValue(sp[7]);
								sheet2.getRow(j + 1).getCell(7).setCellValue(sp[8]);
								sheet2.getRow(j + 1).getCell(8).setCellValue(sp[9]);
								sheet2.getRow(j + 1).getCell(9).setCellValue(sp[10]);
								sheet2.getRow(j + 1).getCell(10).setCellValue(sp[11]);
								sheet2.getRow(j + 1).getCell(11).setCellValue(sp[12]);
								sheet2.getRow(j + 1).getCell(12).setCellValue(sp[13]);
								sheet2.getRow(j + 1).getCell(13).setCellValue(sp[14]);
							}


							if(rate10>=1 && j%rate10==0){
								rate = rate+10;
								if(rate<=100){
									//endTime  startTime
									endTime = System.currentTimeMillis();
									logger.info("导出百分比"+rate+"%用时："+(endTime-startTime)/1000+"秒！");

									startTime = System.currentTimeMillis();
								}else{
									logger.info("................................");
								}

							}else{

							}
						}

						logger.info("arr完成！");

						logger.info("set2完成！");

					}
					//ByteArrayOutputStream os = new ByteArrayOutputStream();
					try {
						logger.info("开始写入！");
						long startTime = System.currentTimeMillis();
						workbook.write(excelOs);
						long endTime = System.currentTimeMillis();
						logger.info("写入完成！用时："+(endTime-startTime)/1000+"秒！");
					} catch (Exception e) {
						e.printStackTrace();
					}finally{

					}
				}
			} catch (Exception e) {
				logger.error("[ScanResultExportController.java] writeToExcel() 解析XLSX格式文件失败!");
				e.printStackTrace();
			}

		try {

			logger.info("开始下载！");
			long startTime = System.currentTimeMillis();
			byte[] content = excelOs.toByteArray();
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
				logger.info("下载读取开始！");
				bis = new BufferedInputStream(ins);
				bos = new BufferedOutputStream(out);

				byte[] buff = new byte[2048];
				int bytesRead;

				// Simple read/write loop.
				while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
					bos.write(buff, 0, bytesRead);
				}
				long endTime = System.currentTimeMillis();
				logger.info("下载完成！用时："+(endTime-startTime)/1000+"秒！");
			} catch (final IOException e) {
				throw e;
			} finally {
				if (bis != null)
					bis.close();
				if (bos != null)
					bos.close();

			}
		} catch (Exception e) {
			logger.info("[ScanResultExportController.java] writeToExcel() 下载文件时异常!");
			e.printStackTrace();
		}finally{
			if (excelOs != null){
				try {
					excelOs.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}

		}
		// 删除创建的新文件
		deleteFile(newFile);
	}

}
