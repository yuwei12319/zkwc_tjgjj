/**
 * 
 */
package com.zhhr.controller.conf;

import java.io.IOException;
import java.io.InputStream;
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

import jxl.read.biff.File;

import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.as400.utils.As400Broker;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.WhiteListMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.ElementSearchDetailsService;
import com.zhhr.service.ScanResultsService;
import com.zhhr.service.ScanService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TemplateRelationService;
import com.zhhr.service.WhiteListService;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

/**
 * @author ibelieve
 * @date 2017-1-3 上午10:31:18
 */
@Controller
@RequestMapping("/whiteListImp")
public class WhiteListImportController extends BaseController {
	private static final long serialVersionUID = 2451824539100673659L;
	@Resource
	private ScanResultsService scanResultsService;
	
	@Resource
	private ScanService scanService;
	
	@Resource
	private ElementSearchDetailsService elementSearchDetailsService;
	
	@Resource
	private TemplateRelationService templateRelationService;
	
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	
	@Resource
	private WhiteListMapper whiteListMapper;
	
	@Resource
	private WhiteListService whiteListService;
	
	
	private Logger logger = Logger.getLogger(WhiteListImportController.class);
	
	private int insertNum = 1000;
	//导入主方法
	@RequestMapping("/importExcel")
	public void importExcel(@RequestParam(defaultValue = "") MultipartFile uploadfile) {
		  
		try {
			//获取文件名称
			String filename = uploadfile.getOriginalFilename();
			//获取文件扩展名
			String exName = ExcelUtil.getExtensionName(filename);
			//获取读取excel文件的输入流
			InputStream ins = uploadfile.getInputStream();
			//读取Excel中的数据
			getExcelData(uploadfile,exName,ins);
			
		} catch (IOException e) {
			e.printStackTrace();
			//this.easyui_outJsonByErrorMsg("导入失败!");
		} 
	}

	//读取Excel数据
	@SuppressWarnings("unused")
	public void getExcelData(MultipartFile uploadfile,String exName,InputStream ins) {
		
        Object[] objs = null;
        Object[] objs1 = null;
        String cdString = "";
        
        boolean isAS400 = false;
        SourceTargetDef std = null;
		//封装数据库基本信息数据
		Map<String, String> mapt = new HashMap<String,String>();
		// excel 97-2003格式为xls 
		if ("XLS".equalsIgnoreCase(exName)) {
			
			try {
				
				Workbook wb = null;
				try {
					wb = new HSSFWorkbook(ins);
				} catch (Exception e) {
					e.printStackTrace();
					this.easyui_outJsonByErrorMsg("导入失败!");
					return;
					
				}
				// 获取当前Excel表中所有的sheet
				int sheetNum = wb.getNumberOfSheets();
				if (sheetNum < 3) {
					this.easyui_outJsonByErrorMsg("模板至少3个sheet");
					return;
				}
				// 获取第一个sheet页
				HSSFSheet sheet = (HSSFSheet) wb.getSheetAt(0);
				HSSFCell cell0 = sheet.getRow(0).getCell(1);// 任务编号
				HSSFCell cell1 = sheet.getRow(1).getCell(1);// 扫描用户
				HSSFCell cell2 = sheet.getRow(2).getCell(1);// 扫描时间
				HSSFCell cell3 = sheet.getRow(3).getCell(1);// 校对人
				HSSFCell cell4 = sheet.getRow(4).getCell(1);// 校对人所属部门
				HSSFCell cell5= sheet.getRow(5).getCell(1);// 扫描数据库IP地址
				HSSFCell cell6 = sheet.getRow(6).getCell(1);// 扫描数据库实例(或文件路径)

				String ss0 = "";
				int type = cell0.getCellType();
				if (type == HSSFCell.CELL_TYPE_STRING) {
					ss0 = cell0.getStringCellValue();// 0,任务编号
					if (ss0 == null || "".equals(ss0)) {
						this.easyui_outJsonByErrorMsg("基本信息任务编号不能为空!");
						return;
					}
					ScanTask scanTask = scanService.getScanTaskIdByScanNo(ss0);
		 			if(scanTask == null || "".equals(scanTask)){
		 				logger.info("[ScanResultImportController.java] importExcelToDB() 未找到与任务编号关联的任务!");
		 				this.easyui_outJsonByErrorMsg("未找到与任务编号关联的任务,请不要随意修改任务编号!");
						return;
		 			}
		 			std = getSourceTargetDefData(scanTask.getScanTaskId());
		 			if("AS400".equalsIgnoreCase(std.getDataBase())){
		 				isAS400 = true ;
		 			}
		 			
				} else if (type == HSSFCell.CELL_TYPE_BLANK) {
					this.easyui_outJsonByErrorMsg("基本信息任务编号请输入文本格式的数字不能为空");
					return;
				} else {
					this.easyui_outJsonByErrorMsg("基本信息任务编号请输入文本格式的数字");
					return;
				}
		
				String ss1 = cell1.getStringCellValue();// 2,扫描用户
				if (ss1 == null || "".equals(ss1)) {
					this.easyui_outJsonByErrorMsg("基本信息用户不能为空!");
					return;
				}
				String ss2 = cell2.getStringCellValue();// 3,扫描时间
				if (ss2 == null || "".equals(ss2)) {
					this.easyui_outJsonByErrorMsg("基本信息时间不能为空!");
					return;
				}
				String ss3 = cell3.getStringCellValue();// 4,校对人
				if (ss3 == null || "".equals(ss3)) {
					this.easyui_outJsonByErrorMsg("基本信息校对人不能为空!");
					return;
				}
				String ss4 = cell4.getStringCellValue();// 5,校对人所属部门
				if (ss4 == null || "".equals(ss4)) {
					this.easyui_outJsonByErrorMsg("基本信息部门不能为空!");
					return;
				}
				String ss5 = cell5.getStringCellValue();// 6,扫描数据库Ip地址
				if (ss5 == null || "".equals(ss5)) {
					this.easyui_outJsonByErrorMsg("基本信息IP不能为空!");
					return;
				}
				String ss6 = cell6.getStringCellValue();// 7,扫描数据库数据库实例
				if (ss6 == null || "".equals(ss6)) {
					this.easyui_outJsonByErrorMsg("基本信息数据库实例(或文件路径)不能为空!");
					return;
				}
				cdString = ss0.trim() + "," + ss1.trim() + ","
						+ ss2.trim() + "," + ss3.trim() + "," + ss4.trim()
						+ "," + ss5.trim() + "," + ss6.trim();
				logger.info(cdString);
				
				int rows = sheet.getLastRowNum()+1;
				if (rows > 8) {
					for (int i = 9; i < rows; i++) {
						String key = sheet.getRow(i - 1).getCell(0)
								.getStringCellValue();
						String value = sheet.getRow(i - 1).getCell(1)
								.getStringCellValue();
						if (!("".equals(key) || key == null
								|| "".equals(value) || value == null)) {
							mapt.put(key, value);
						}
					}
				}
				
				// 获取第二个sheet页
				HSSFSheet sheet2 = (HSSFSheet) wb.getSheetAt(1);
				// 获取最后一行行数
				int rowNum = sheet2.getLastRowNum()+1;
				String sumString = null;
				List<String> listSheet = new ArrayList<String>();
				if (rowNum > 1) {
					
					int cellTypeSheet2 = 0;
					// 遍历行
					for (int i = 1; i < rowNum; i++) {
						// excel表中第一列有为空的行,停止读取excel文件
						logger.info(sheet2.getRow(i).getCell(1).getStringCellValue());
						
						if(sheet2.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){
							
						}else if (sheet2.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet2.getRow(i).getCell(0).getStringCellValue().equals("")) {
							//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
							break;
						}

						String s0 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s0 = sheet2.getRow(i).getCell(0).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (i+1)+ "请输入文本格式的数字不能为空");
							s0 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (i+1)+ "请输入文本格式的数字");
							s0 = "";
							return;
						}
						
						String s1 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(1).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s1 = sheet2.getRow(i).getCell(1).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 B" + (i+1)+ "请输入文本格式的数字不能为空");
							s1 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 B" + (i+1)+ "请输入文本格式的数字");
							s1 = "";
							return;
						}

						String s2 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(2).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s2 = sheet2.getRow(i).getCell(2).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 C" + (i+1)+ "请输入文本格式的数字不能为空");
							s2 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 C" + (i+1)+ "请输入文本格式的数字");
							s2 = "";
							return;
						}

						String s3 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(3).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s3 = sheet2.getRow(i).getCell(3).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 D" + (i+1)+ "请输入文本格式的数字不能为空");
							s3 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 D" + (i+1)+ "请输入文本格式的数字");
							s3 = "";
							return;
						}

						String s4 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(4).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s4 = sheet2.getRow(i).getCell(4).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 E" + (i+1)+ "请输入文本格式的数字不能为空");
							s4 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 E" + (i+1)+ "请输入文本格式的数字");
							s4 = "";
							return;
						}

						String s5 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(5).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s5 = sheet2.getRow(i).getCell(5).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 F" + (i+1)+ "请输入文本格式的数字不能为空");
							s5 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 F" + (i+1)+ "请输入文本格式的数字");
							s5 = "";
							return;
						}

						String s6 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(6).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s6 = sheet2.getRow(i).getCell(6).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 G" + (i+1)+ "请输入文本格式的数字不能为空");
							s6 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 G" + (i+1)+ "请输入文本格式的数字");
							s6 = "";
							return;
						}
						String s7 = null;
						if(isAS400){
							
							cellTypeSheet2 = sheet2.getRow(i).getCell(7).getCellType();
							if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
								s6 = sheet2.getRow(i).getCell(7).getStringCellValue();
							} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
								//this.easyui_outJsonByErrorMsg("敏感信息sheet页 H" + (i+1)+ "请输入文本格式的数字不能为空");
								s7 = "";
								//return;
							} else {
								//this.easyui_outJsonByErrorMsg("敏感信息sheet页 H" + (i+1)+ "请输入文本格式的数字");
								s7 = "";
								//return;
							}
						}

						if (s0 != null && !s0.equals("") && 
							s1 != null && !s1.equals("") && 
							s2 != null && !s2.equals("") && 
							s3 != null && !s3.equals("") && 
							s4 != null && !s4.equals("") && 
							s5 != null && !s5.equals("") && 
							s6 != null && !s6.equals("")  
						) {
							sumString = s0.trim() + "," + s1.trim() + ","
									+ s2.trim() + "," + s3.trim() + ","
									+ s4.trim() + "," + s5.trim() + ","
									+ s6.trim() ;
							if(isAS400){
								sumString = sumString  + "," + s7;
							}
							listSheet.add(sumString);
						}
					}
					//将读取到set集合中的数据转成数组
					if(listSheet.size()>0){
						objs = listSheet.toArray();
					}
				}
				
				//获取第三个sheet页
				HSSFSheet sheet3 = (HSSFSheet) wb.getSheetAt(2);
				int rowNum3 = sheet3.getLastRowNum()+1; //获取最后一行行数
				List<String> listSheet1 = new ArrayList<String>();
				if(rowNum3 > 0){
					XSSFCell cell8 = null;
					for(int i=1;i<rowNum3;i++){
						if(sheet3.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){
							
						}else if (sheet3.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet3.getRow(i).getCell(0).getStringCellValue().equals("")) {
							//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
							break;
						}
						String s7 = null;
						int cellTypeSheet3 = sheet3.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet3 == HSSFCell.CELL_TYPE_STRING) {
							s7 = sheet3.getRow(i).getCell(0).getStringCellValue();
						} else if (cellTypeSheet3 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息备注sheet页 A" + (i+1)+ "请输入文本格式的数字不能为空");
							s7 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息备注sheet页 A" + (i+1)+ "请输入文本格式的数字");
							s7 = "";
							return;
						}
						if(s7 != null && !s7.equals("")){
							listSheet1.add(s7);
						}
					}
					//将读取到set集合中的数据转成数组
					if(listSheet1.size()>0){
						objs1 = listSheet1.toArray();
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				this.easyui_outJsonByErrorMsg("导入失败!");
				return;
			}finally{
				try {
					if (ins != null) {
						ins.close();
					}
				} catch (Exception e2) {
					e2.printStackTrace();
				}
			}

			// excel 2007-2013格式为xlsx
		} else if ("XLSX".equalsIgnoreCase(exName)) {
			try {
				
				XSSFWorkbook xwb = null;
				try {
					xwb = new XSSFWorkbook(ins);
				} catch (Exception e) {
					e.printStackTrace();
				}
				// 获取当前Excel表中所有的sheet
				int sheetNum = xwb.getNumberOfSheets();
				if (sheetNum < 3) {
					this.easyui_outJsonByErrorMsg("模板至少3个sheet");
					return;
				}
				// 获取第一个sheet页
				XSSFSheet sheet = xwb.getSheetAt(0);
				XSSFCell cell0 = sheet.getRow(0).getCell(1);// 任务编号
				XSSFCell cell1 = sheet.getRow(1).getCell(1);// 扫描用户
				XSSFCell cell2 = sheet.getRow(2).getCell(1);// 扫描时间
				XSSFCell cell3 = sheet.getRow(3).getCell(1);// 校对人
				XSSFCell cell4 = sheet.getRow(4).getCell(1);// 校对人所属部门
				XSSFCell cell5 = sheet.getRow(5).getCell(1);// 扫描数据库IP地址
				XSSFCell cell6 = sheet.getRow(6).getCell(1);// 扫描数据库实例(或文件路径)
				
				String ss0 = "";
				int type = cell0.getCellType();
				if (type == XSSFCell.CELL_TYPE_STRING) {
					ss0 = cell0.getStringCellValue();// 0,任务编号
					if (ss0 == null || "".equals(ss0)) {
						this.easyui_outJsonByErrorMsg("基本信息任务编号不能为空!");
						return;
					}
					ScanTask scanTask = scanService.getScanTaskIdByScanNo(ss0);
		 			if(scanTask == null || "".equals(scanTask)){
		 				logger.info("[ScanResultImportController.java] importExcelToDB() 未找到与任务编号关联的任务!");
		 				this.easyui_outJsonByErrorMsg("未找到与任务编号关联的任务,请不要随意修改任务编号!");
						return;
		 			}
		 			std = getSourceTargetDefData(scanTask.getScanTaskId());
		 			if("AS400".equalsIgnoreCase(std.getDataBase())){
		 				isAS400 = true ;
		 			}
				} else if (type == XSSFCell.CELL_TYPE_BLANK) {
					this.easyui_outJsonByErrorMsg("基本信息任务编号请输入文本格式的数字不能为空");
					return;
				} else {
					this.easyui_outJsonByErrorMsg("基本信息任务编号请输入文本格式的数字");
					return;
				}
				
				String ss1 = cell1.getStringCellValue();// 2,扫描用户
				if (ss1 == null || "".equals(ss1)) {
					this.easyui_outJsonByErrorMsg("基本信息用户不能为空!");
					return;
				}
				String ss2 = cell2.getStringCellValue();// 3,扫描时间
				if (ss2 == null || "".equals(ss2)) {
//					this.easyui_outJsonByErrorMsg("基本信息时间不能为空!");
//					return;
				}
				String ss3 = cell3.getStringCellValue();// 4,校对人
				if (ss3 == null || "".equals(ss3)) {
					this.easyui_outJsonByErrorMsg("基本信息校对人不能为空!");
					return;
				}
				String ss4 = cell4.getStringCellValue();// 5,校对人所属部门
				if (ss4 == null || "".equals(ss4)) {
					this.easyui_outJsonByErrorMsg("基本信息部门不能为空!");
					return;
				}
				String ss5 = cell5.getStringCellValue();// 6,扫描数据库Ip地址
				if (ss5 == null || "".equals(ss5)) {
					this.easyui_outJsonByErrorMsg("基本信息IP不能为空!");
					return;
				}
				String ss6 = cell6.getStringCellValue();// 7,扫描数据库数据库实例
				if (ss6 == null || "".equals(ss6)) {
					this.easyui_outJsonByErrorMsg("基本信息数据库实例(或文件路径)不能为空!");
					return;
				}
				cdString = ss0.trim() + "," + ss1.trim() + ","
						+ ss2.trim() + "," + ss3.trim() + "," + ss4.trim()
						+ "," + ss5.trim() + "," + ss6.trim();

				
				int rows = sheet.getLastRowNum()+1;
				if (rows > 8) {
					for (int i = 9; i < rows; i++) {
						String key = sheet.getRow(i - 1).getCell(0)
								.getStringCellValue();
						String value = sheet.getRow(i - 1).getCell(1)
								.getStringCellValue();
						if (!("".equals(key) || key == null
								|| "".equals(value) || value == null)) {
							mapt.put(key, value);
						}
					}
				}
				
				// 获取第二个sheet页
				XSSFSheet sheet2 = xwb.getSheetAt(1);
				// 获取最后一行行数
				int rowNum = sheet2.getLastRowNum()+1;
				String sumString = null;
				List<String> listSheet = new ArrayList<String>();
				if (rowNum > 1) {
					
					int cellTypeSheet2 = 0;
					// 遍历行
					for (int i = 1; i <rowNum; i++) {
						// excel表中第一列有为空的行,停止读取excel文件
						
						if(sheet2.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){
							
						}else if (sheet2.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet2.getRow(i).getCell(0).getStringCellValue().equals("")) {
							//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
							break;
						}

						String s0 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s0 = sheet2.getRow(i).getCell(0).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (i+1)+ "请输入文本格式的数字不能为空");
							s0 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (i+1)+ "请输入文本格式的数字");
							s0 = "";
							return;
						}
						
						String s1 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(1).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s1 = sheet2.getRow(i).getCell(1).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 B" + (i+1)+ "请输入文本格式的数字不能为空");
							s1 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 B" + (i+1)+ "请输入文本格式的数字");
							s1 = "";
							return;
						}

						String s2 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(2).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s2 = sheet2.getRow(i).getCell(2).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 C" + (i+1)+ "请输入文本格式的数字不能为空");
							s2 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 C" + (i+1)+ "请输入文本格式的数字");
							s2 = "";
							return;
						}

						String s3 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(3).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s3 = sheet2.getRow(i).getCell(3).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 D" + (i+1)+ "请输入文本格式的数字不能为空");
							s3 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 D" + (i+1)+ "请输入文本格式的数字");
							s3 = "";
							return;
						}

						String s4 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(4).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s4 = sheet2.getRow(i).getCell(4).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 E" + (i+1)+ "请输入文本格式的数字不能为空");
							s4 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 E" + (i+1)+ "请输入文本格式的数字");
							s4 = "";
							return;
						}

						String s5 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(5).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s5 = sheet2.getRow(i).getCell(5).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 F" + (i+1)+ "请输入文本格式的数字不能为空");
							s5 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 F" + (i+1)+ "请输入文本格式的数字");
							s5 = "";
							return;
						}

						if (s0 != null && !s0.equals("") && 
							s1 != null && !s1.equals("") && 
							s2 != null && !s2.equals("") && 
							s3 != null && !s3.equals("") && 
							s4 != null && !s4.equals("") && 
							s5 != null && !s5.equals("") ) {
							sumString = s0.trim() + "," + s1.trim() + ","
									+ s2.trim() + "," + s3.trim() + ","
									+ s4.trim() + "," + s5.trim() ;
							
							
							listSheet.add(sumString);
						}
					}
					//将读取到set集合中的数据转成数组
					if(listSheet.size()>0){
						objs = listSheet.toArray();
					}
				}
				//获取第三个sheet页
				XSSFSheet sheet3 = (XSSFSheet) xwb.getSheetAt(2);
				int rowNum3 = sheet3.getLastRowNum()+1; //获取最后一行行数
				List<String> listSheet1 = new ArrayList<String>();
				if(rowNum3 > 0){
					XSSFCell cell8 = null;
					for(int i=1;i<rowNum3;i++){
						
						if(sheet3.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){
					 		
						}else if (sheet3.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet3.getRow(i).getCell(0).getStringCellValue().equals("")) {
							//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
							break;
						}
						String s7 = null;
						int cellTypeSheet3 = sheet3.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet3 == XSSFCell.CELL_TYPE_STRING) {
							s7 = sheet3.getRow(i).getCell(0).getStringCellValue();
						} else if (cellTypeSheet3 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息备注sheet页 A" + (i+1)+ "请输入文本格式的数字不能为空");
							s7 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息备注sheet页 A" + (i+1)+ "请输入文本格式的数字");
							s7 = "";
							return;
						}
						if(s7 != null && !s7.equals("")){
							listSheet1.add(s7);
						}
					}
					//将读取到set集合中的数据转成数组
					if(listSheet1.size()>0){
						objs1 = listSheet1.toArray();
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				this.easyui_outJsonByErrorMsg("导入失败!");
				return;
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
		//导入excel数据到数据库中
		importExcelToDB(cdString,mapt,objs,objs1,isAS400);
		
	}

		
	/**
	 * 导入数据到数据库
	 * @author lgw
	 * @date 2017-1-7 上午10:51:48
	 * @param cdString2
	 * @param mapt
	 * @param objs2
	 * @return
	 * @boolean
	 */
	@SuppressWarnings({ "unused", "unchecked", "rawtypes" })
	private void importExcelToDB(String cdString2, Map<String, String> mapt,
			Object[] objs2,Object[] objs3,boolean isAS400) {

		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		//封装ScanResults批量插入到数据库中
		List<ScanResults> list = new ArrayList<ScanResults>();
 		try {
 			//获取扫描任务ID
 			String[] sp = cdString2.split(",");
 			String scanNo = sp[0].trim();
 			//根据任务编号查询ScanTask
 			ScanTask scanTask = scanService.getScanTaskIdByScanNo(scanNo);
 			if(scanTask == null || "".equals(scanTask)){
 				logger.info("[ScanResultImportController.java] importExcelToDB() 未找到与任务编号关联的任务!");
 				this.easyui_outJsonByErrorMsg("未找到与任务编号关联的任务,请不要随意修改任务编号!");
				return;
 			}
 			String scanTaskId  = scanTask.getScanTaskId();
 			String templateId  = scanTask.getTemplateId();
 			SourceTargetDef std = getSourceTargetDefData(scanTaskId);
// 			//根据scanTaskId查询扫描结果
// 			List<ScanResults> scanResult = scanResultsService.queryScanResult(scanTaskId);
 			//从session中获取用户
 			Users user = (Users) this.session.getAttribute("user");
 			String userId = user.getUserId();
 			Date date = new Date();
 			
 			Set<String> userSet = new HashSet<String>();
 			
 			//向数据库中插入数据
 			for(int i=0;i<objs2.length;i++){
 				//获取到一行的记录组成的字符串
 				String sumString = (String) objs2[i];
 				//遍历获取每一个单元格的内容
 				String[] split = sumString.split(",");
 				String ss0  = split[0]; //用户
 				String ss1  = split[1]; //表名
 				String ss2  = split[2]; //列名
 				String ss3  = split[3]; //敏感信息
 				String ss4  = split[4]; //状态
 				String ss5  = split[5]; //是否删除
 				Date scandate = new Date();
 				
 				int status = 0;
 				if(ss4.equals("初始")){
					status = 1;
				}else if(ss4.equals("已配置脱敏")){
					status = 2;
				}else if(ss4.equals("敏感")){
					status = 3;
				}else if(ss4.equals("误扫")){
					status = 4;
				}
 				String scanway = "1";
 				//根据敏感信息名称查询敏感信息ID
 				String elementId = elementSearchDetailsService.getElementIdByName(ss3);
 				if(elementId == null || "".equals(elementId)){
 					logger.info("[ScanResultImportController.java] importExcelToDB() 敏感信息sheet页 G"+(i+2)+"请输入合法的敏感信息!");
 					this.easyui_outJsonByErrorMsg("敏感信息sheet页 D" + (i+2)+ "请输入合法的敏感信息!");
 					return;
 				}
 				//根据敏感信息ID和模板ID,查询算法ID
 				Map<String, String> map = templateRelationService.getSecurityRuleId(elementId,templateId);
 				String securityRuleId = map.get("securityRuleId");
 				String id = UUIDUtil.getUUID();
 				ScanResults scanResults = new ScanResults();
 				scanResults.setScanResultsId(id); //扫描结果ID
 				scanResults.setScanTaskId(scanTaskId); //扫描任务ID
 				scanResults.setTableOwner(ss0); //用户
 				userSet.add(ss0);
 				scanResults.setTableName(ss1); //表名
 				scanResults.setColumnName(ss2); //列名
 				scanResults.setElementName(ss3); //敏感信息
 				scanResults.setElementId(elementId); //敏感信息ID
 				scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
 				scanResults.setScanDate(scandate); //扫描日期
 				scanResults.setStatus(status); // 状态
 				scanResults.setScanWay(scanway); //扫描方式
 				scanResults.setCreatedBy(userId); //创建的用户
 				scanResults.setCreationDate(date); //创建时间
 				scanResults.setMatchingType(1);
 				scanResults.setAttribute5(std.getDatabaseName());
 				scanResults.setAttribute6(ss5);//是否删除
 				
 				list.add(scanResults);
 			}
 			try {
 				
 				//删除白名单中与导入相同的项
 				delSameWL(list, std, userSet);
 				
 				//批量插入数据到数据库
 				List temList = new ArrayList();
 				if(list.size()>insertNum){
 					for(int i=0;i<list.size();i+=1000){
 						if(i+1000>list.size()){
 							temList = list.subList(i, list.size());
 						}else{
 							temList = list.subList(i, i+1000);
 						}
 						StringBuffer message = whiteListService.insertAllData(temList);
 					}
 				}else{
 					StringBuffer message = whiteListService.insertAllData(list);
 				}
 	 			
 				//删除“删除状态为是”的数据
 				whiteListMapper.delWLByFlag();
 	 		
			} catch (Exception e) {
				logger.info("[ScanResultImportController.java] importExcelToDB() ScanResults批量插入数据异常!");
				e.printStackTrace();
				this.easyui_outJsonByErrorMsg("导入失败!");
				return;
			}
 			this.easyui_outJsonByMsg("导入成功!");
		} catch (Exception e) {
			logger.info("[ScanResultImportController.java] importExcelToDB() 导入失败!");
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("导入失败!");
		}
	}

	@SuppressWarnings("unused")
	private void delSameWL(List<ScanResults> list, SourceTargetDef std,
			Set<String> userSet) {
		List<String> sameIds = new ArrayList<String>(); //需要删除的主键列表
		
		//根据库名，schema 查出白名单
		int k=0;
		for(String u : userSet){
			k++;
		}
		String []schemas = new String[k];
		schemas = userSet.toArray(schemas);
		List<ScanResultsBean> listWhiteList=whiteListMapper.queryScanConfResult(std.getDatabaseName(), schemas);
		
		HashMap<String,String> hm = new HashMap<String,String>();
		HashMap<String,String> hm2 = new HashMap<String,String>();
		if(listWhiteList!=null && listWhiteList.size()>0){
			for(ScanResults sr : list){
				String key = sr.getTableOwner()+"."+sr.getTableName()+"."+sr.getColumnName();
				hm.put(key, sr.getScanResultsId());
				
			}
			for(ScanResultsBean sr : listWhiteList){
				String key = sr.getTableOwner()+"."+sr.getTableName()+"."+sr.getColumnName();
				hm2.put(key, sr.getScanResultsId());
			}
			
			for (String key : hm.keySet()) {  
				  
			    if(hm2.get(key)!=null){
			    	sameIds.add(hm2.get(key));
			    }
			  
			}  
			
			if(sameIds.size()>0){//删除
				List<String> subList = null;
				String [] ids = new String[100];
				for(int i=0;i<sameIds.size();i+=100){
					if(i+100>sameIds.size()){
						subList = sameIds.subList(i, sameIds.size());
					}else{
						subList = sameIds.subList(i, i+100);
					}
					int num1=whiteListMapper.delScanResults(subList.toArray(ids));
		       }   
			}
			
		}
	}
	
	// 校验excel表模板
	@SuppressWarnings("unused")
	private boolean valiExcelTemp(
			String cdString,
				Map<String, String> mapt,
				Object[] llList) {
		StringBuilder sbd = new StringBuilder();
		String[] split = cdString.split(",");
		if (split[0] == null || "".equals(split[0])) {
			sbd.append("扫描任务号不能为空" + "\n");
		}
		String[] split2 = split[0].trim().split("-");
		for (int i = 0; i < split2.length; i++) {
			String string = split2[i];
			if (!string.matches("[0-9]*$")) {
				sbd.append("扫描任务号必须是数字且存在的" + "\n");
			}
			
		}
		if (split[1] == null || "".equals(split[1])) {
			sbd.append("扫描用户不能为空" + "\n");
		}
		if (split[2] == null || "".equals(split[2])) {
			sbd.append("扫描日期不能为空" + "\n");
		}
		if (split[3] == null || "".equals(split[3])) {
			sbd.append("校对人不能为空" + "\n");
		}
		if (split[4] == null || "".equals(split[4])) {
			sbd.append("校对部门不能为空" + "\n");
		}
		if (split[5] == null || "".equals(split[2])) {
			sbd.append("IP地址不能为空" + "\n");
		}
		if (split[6] == null || "".equals(split[2])) {
			sbd.append("数据库实例不能为空" + "\n");
		}

		// 10001,XQY,2016-03-01,11,1,192.168.1.131,db2
		if (mapt.size() < 1) {
			sbd.append("扫描用户或表名为空且用户和表明需一一对应" + "\n");
		}
		// XQY----------CUSTOMER
		// XQY----------CATALOG
		// XQY----------APIRLIMIT
		// XQY----------CUSADDR
		if (llList.length < 1) {
			sbd.append("用户|表名|列名|敏感信息|状态为空或缺少列，若用户存在则必须齐全" + "\n");
		}
		if (llList.length > 0) {
			for (int i = 0; i < llList.length; i++) {
				String string = (String) llList[i];
				String[] sp = string.split(",");
				if (sp[0] == null || sp[0].equals("")) {
					int j = i + 2;
					sbd.append("第" + j + "行,第1列扫描号为空或者非文本格式" + "\n");
				}
				if (sp[1] == null || sp[1].equals("")) {
					int j = i + 2;
					sbd.append("第" + j + "行,第2列任务号为空或者非文本格式" + "\n");
				}
				if (sp[2] == null || sp[2].equals("")) {
					int j = i + 2;
					sbd.append("第" + j + "行,第3列用户为空或者非文本格式" + "\n");
				}
				if (sp[3] == null || sp[3].equals("")) {
					int j = i + 2;
					sbd.append("第" + j + "行,第4列表名为空或者非文本格式" + "\n");
				}
				if (sp[4] == null || sp[4].equals("")) {
					int j = i + 2;
					sbd.append("第" + j + "行,第5列列名为空或者非文本格式" + "\n");
				}
				if (sp[5] == null || sp[5].equals("")) {
					int j = i + 2;
					sbd.append("第" + j + "行,第6列敏感信息为空或者非文本格式" + "\n");
				}
				if (sp[6] == null || sp[6].equals("")) {
					int j = i + 2;
					sbd.append("第" + j + "行,第7列状态为空或者非文本格式" + "\n");
				}
				if (sp[7] == null || sp[7].equals("")) {
					int j = i + 2;
					sbd.append("第" + j + "行,第8列扫描日期为空或者非文本格式" + "\n");
				}
				
			}

		}
		// XQY,CUSADDR,BIN_NAME,姓名,确认
		// XQY,NEWTBL,DIZHI,地址,新增
		// XQY,CUSADDR,BIN_ADDR,地址,误扫
		// 1，校验 任务号是否存在

		if (sbd.toString().length() > 0) {
			this.easyui_outJsonByMsg(sbd.toString());
			try {
				throw new Exception("excel表错误");
			} catch (Exception e) {
				e.printStackTrace();
			}
		} else {
			this.easyui_outJsonByMsg("success" + "校验通过");
			return true;

		}
		return false;

	}
	
	//根据scanTaskId查询数据源与目标定义表中的相关数据
	public SourceTargetDef getSourceTargetDefData(String scanTaskId){
		
		SourceTargetDef sourceTargetDef= sourceTargetDefService.getSourceTargetDefData(scanTaskId);
		return sourceTargetDef;
	}
	
	@SuppressWarnings("unused")
	private HashMap<String, String> getAS400Column(List<ScanResults> list,
			String sourceId) {
		HashMap<String, String> as400Column = new HashMap<String, String>();
		Set<String> set = new HashSet<String>();
		Set<String> tabSet = new HashSet<String>();
		Set<String> colSet = new HashSet<String>();
		for(int i=0;i<list.size();i++){
			String tableOwner = list.get(i).getTableOwner();
			String tableName = list.get(i).getTableName().trim();
			String columnName = list.get(i).getColumnName();
			set.add(tableOwner);
			tabSet.add(tableName);
			colSet.add(columnName);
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
				  if(set.contains(rs.getString("table_schema")) 
						  && tabSet.contains(rs.getString("system_table_name").trim()) 
						  && colSet.contains(rs.getString("colNm")) 
						  ){
					  
					  String key = rs.getString("table_schema") +"."+rs.getString("system_table_name")+"."+rs.getString("colNm");
					  as400Column.put(key, key);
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
		
		return as400Column ;
	  
		
	}
	//180315  文件白名单 
	@RequestMapping("/readWhiteFile")
	public void readWhiteFile(@RequestParam(defaultValue = "") MultipartFile uploadfile,String id) {
		try {
			//111获取  scantask result
			List<ScanResults> scanList = scanResultsService.queryScanResult(id);
			//222获取 文件白名单  文件名  列名	
			//获取文件名称
			String filename = uploadfile.getOriginalFilename();
			//获取文件扩展名
			String exName = ExcelUtil.getExtensionName(filename);
			//获取读取excel文件的输入流
			InputStream ins = uploadfile.getInputStream();
			//读取Excel中的数据
			//getExcelData(uploadfile,exName,ins);
			List<String>list=getWhiteFile(exName,ins);
			//获取 scanresultid
			List<String>listId=new ArrayList<String>();
			for (int i = 0; i < scanList.size(); i++) {
				String tablename=scanList.get(i).getTableName();
				String tableowner=scanList.get(i).getTableOwner();
				String name=tablename.substring(tableowner.length());
                if(name.contains("/")){
                	name=name.substring(name.lastIndexOf("/")+1);
                }
				String tmp=name.trim()+","+scanList.get(i).getColumnName().trim();
				if(list.contains(tmp)){
					listId.add(scanList.get(i).getScanResultsId());
				}
			}
			//删除  敏感3改为误扫4     3----4
			if(listId.size()>0){
				for (int i = 0; i < listId.size(); i++) {
				//	scanResultsService.deleteByPrimaryKey(listId.get(i));
					scanResultsService.updateStatus(listId.get(i),4);
				}
			}
			this.easyui_outJsonByMsg("读取成功!");
		} catch (IOException e) {
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("读取失败!");
		} 
	}
	public  List<String> getWhiteFile(String exName,InputStream ins) {
		List<String> listSheet = new ArrayList<String>();
		// excel 97-2003格式为xls 
		if ("XLS".equalsIgnoreCase(exName)) {			
			try {				
				Workbook wb = null;
				try {
					wb = new HSSFWorkbook(ins);
				} catch (Exception e) {
					this.easyui_outJsonByErrorMsg("读取失败!");
					return null;					
				}
				// 获取当前Excel表中所有的sheet
				//int sheetNum = wb.getNumberOfSheets();
				//if (sheetNum < 3) {this.easyui_outJsonByErrorMsg("模板至少3个sheet");return;}				
				// 获取第一个sheet页
				HSSFSheet sheet2 = (HSSFSheet) wb.getSheetAt(0);
				// 获取最后一行行数
				int rowNum = sheet2.getLastRowNum()+1;
				String sumString = null;
				if (rowNum > 1) {					
					int cellTypeSheet2 = 0;
					// 遍历行
					for (int i = 1; i < rowNum; i++) {
						// excel表中第一列有为空的行,停止读取excel文件
						//logger.info(sheet2.getRow(i).getCell(1).getStringCellValue());						
						if(sheet2.getRow(i).getCell(0)!=null&&sheet2.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){							
						}else if (sheet2.getRow(i).getCell(0)==null||sheet2.getRow(i).getCell(0).getStringCellValue() == null|| sheet2.getRow(i).getCell(0).getStringCellValue().equals("")) {
							break;
						}

						String s0 = null;
						//cellTypeSheet2 = sheet2.getRow(i).getCell(0).getCellType();
						HSSFRow row = sheet2.getRow(i);
						HSSFCell cell = row.getCell(0);
						cell.setCellType(HSSFCell.CELL_TYPE_STRING);
						cellTypeSheet2=cell.getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s0 = sheet2.getRow(i).getCell(0).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (i+1)+ "请输入文本格式的数字不能为空");
							s0 = "";
							return null;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (i+1)+ "请输入文本格式的数字");
							s0 = "";
							return null;
						}
						
						String s1 = null;
						//cellTypeSheet2 = sheet2.getRow(i).getCell(1).getCellType();
						cell = row.getCell(1);
						cell.setCellType(HSSFCell.CELL_TYPE_STRING);
						cell.getStringCellValue();
						cellTypeSheet2=cell.getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s1 = sheet2.getRow(i).getCell(1).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 B" + (i+1)+ "请输入文本格式的数字不能为空");
							s1 = "";
							return null;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 B" + (i+1)+ "请输入文本格式的数字");
							s1 = "";
							return null;
						}

						if (s0 != null && !s0.equals("") && s1 != null && !s1.equals("")) {
							sumString = s0.trim() + "," + s1.trim() ;
							listSheet.add(sumString);
						}
					}
				}
			} catch (Exception e) {
				this.easyui_outJsonByErrorMsg("读取失败!");
				return null;
			}finally{
				try {
					if (ins != null) {
						ins.close();
					}
				} catch (Exception e2) {
					e2.printStackTrace();
				}
			}
			// excel 2007-2013格式为xlsx
		} else if ("XLSX".equalsIgnoreCase(exName)) {
			try {
				
				XSSFWorkbook xwb = null;
				try {
					xwb = new XSSFWorkbook(ins);
				} catch (Exception e) {
					this.easyui_outJsonByErrorMsg("读取失败!");
					return null;
				}
				// 获取当前Excel表中所有的sheet
				//int sheetNum = xwb.getNumberOfSheets();
				//if (sheetNum < 3) {this.easyui_outJsonByErrorMsg("模板至少3个sheet");return;}
				// 获取第一个sheet				
				XSSFSheet sheet2 = xwb.getSheetAt(0);
				// 获取最后一行行数
				int rowNum = sheet2.getLastRowNum()+1;
				String sumString = null;
				if (rowNum > 1) {					
					int cellTypeSheet2 = 0;
					// 遍历行
					for (int i = 1; i <rowNum; i++) {
						// excel表中第一列有为空的行,停止读取excel文件		
						if(sheet2.getRow(i).getCell(0)!=null&&sheet2.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){							
						}else if (sheet2.getRow(i).getCell(0)==null||sheet2.getRow(i).getCell(0).getStringCellValue() == null|| sheet2.getRow(i).getCell(0).getStringCellValue().equals("")) {
							break;
						}

						String s0 = null;
						//cellTypeSheet2 = sheet2.getRow(i).getCell(0).getCellType();
						XSSFRow row = sheet2.getRow(i);
						XSSFCell cell = row.getCell(0);
						cell.setCellType(XSSFCell.CELL_TYPE_STRING);
						cellTypeSheet2=cell.getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s0 = sheet2.getRow(i).getCell(0).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (i+1)+ "请输入文本格式的数字不能为空");
							s0 = "";
							return null;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (i+1)+ "请输入文本格式的数字");
							s0 = "";
							return null;
						}						
						String s1 = null;
						//cellTypeSheet2 = sheet2.getRow(i).getCell(1).getCellType();
						cell = row.getCell(1);
						cell.setCellType(XSSFCell.CELL_TYPE_STRING);
						cellTypeSheet2=cell.getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s1 = sheet2.getRow(i).getCell(1).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 B" + (i+1)+ "请输入文本格式的数字不能为空");
							s1 = "";
							return null;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 B" + (i+1)+ "请输入文本格式的数字");
							s1 = "";
							return null;
						}
						if (s0 != null && !s0.equals("") && s1 != null && !s1.equals("")) {
							sumString = s0.trim() + "," + s1.trim();														
							listSheet.add(sumString);
						}
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				this.easyui_outJsonByErrorMsg("导入失败!");
				return null;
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
		//去除重复
		//List<String>llList=new ArrayList<String>(new HashSet<String>(listSheet));
		Set<String>set=new HashSet<String>();
		for (int j = 0; j < listSheet.size(); j++) {
			if(set.contains(listSheet.get(j))){				
				logger.info("重复"+listSheet.get(j));		
			}
			set.add(listSheet.get(j));
		}
		//System.out.println(listSheet);
		return new ArrayList<String>(set);
	}
}