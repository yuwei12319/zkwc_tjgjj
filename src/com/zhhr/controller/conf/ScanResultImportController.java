/**
 * 
 */
package com.zhhr.controller.conf;

import java.io.File;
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
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import javax.annotation.Resource;

import org.apache.ibatis.annotations.Param;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.as400.utils.As400Broker;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.ElementSearchDetailsService;
import com.zhhr.service.ScanResultsService;
import com.zhhr.service.ScanService;
import com.zhhr.service.TemplateRelationService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

/**
 * @author ibelieve
 * @date 2017-1-3 上午10:31:18
 */
@Controller
@RequestMapping("/task/scan")
public class ScanResultImportController extends BaseController {


	private static final long serialVersionUID = 4885844497908891311L;

	@Resource
	private ScanResultsService scanResultsService;
	
	@Resource
	private ScanService scanService;
	
	@Resource
	private ElementSearchDetailsService elementSearchDetailsService;
	
	@Resource
	private TemplateRelationService templateRelationService;
	
	private Logger logger = Logger.getLogger(ScanResultImportController.class);
	
	private int insertNum = 1000;
	//导入主方法
	@RequestMapping("/importExcel")
	public void importExcel(@RequestParam(defaultValue = "") MultipartFile uploadfile,
			@RequestParam(required=true)String scanTaskId) {
		
		try {
			logger.info("  import scanTable file="+uploadfile.getName());
			//原始写法
			//获取文件名称
			String filename = uploadfile.getOriginalFilename();
			//获取文件扩展名
			String exName = ExcelUtil.getExtensionName(filename);
			//获取读取excel文件的输入流
			InputStream ins = uploadfile.getInputStream();
			//读取Excel中的数据
			getExcelData(uploadfile,exName,ins,scanTaskId);
			
			/*//大数据量写法开始
			String string = ScanResultExportController.class.getResource("").getFile().toString().replace("file:/", "").replace("%20", " ");
			int i = string.indexOf("WEB-INF");
			string = string.substring(0, i);
			String realPath = string + "temp";
			// 判断路径是否存在
			File dir = new File(realPath);
			if (!dir.exists()) {
				dir.mkdirs();
			}
			String filePath = null;
			if ("XLS".equalsIgnoreCase(exName)){
				filePath = realPath+ "/temp" + System.currentTimeMillis() + ".xls";
			}else if("XLSX".equalsIgnoreCase(exName)){
				filePath = realPath+ "/temp" + System.currentTimeMillis() + ".xlsx";
				FileCopyUtils.copy(uploadfile.getInputStream(),new FileOutputStream(filePath));
			}
            
            String os = System.getProperty("os.name");  
            if(os.toLowerCase().startsWith("win")){  
            	filePath=filePath.substring(1); 
            }  
			//读取Excel中的数据
			getBigExcelData(uploadfile,exName,ins,filePath);
			 // 删除文件之前调用一下垃圾回收器，否则无法删除模板文件  夹 
	        System.gc();  
	        // 删除临时模板文件夹  
			if (dir.exists()) {
				deleteDir(dir);
			}
			//大数据量写法结束
*/			
		} catch (IOException e) {
			e.printStackTrace();
			//this.easyui_outJsonByErrorMsg("导入失败!");
		} 
	}
	
	/**
	 * 
     * 递归删除目录下的所有文件及子目录下所有文件
     * @param dir 将要删除的文件目录
     * @return boolean Returns "true" if all deletions were successful.
     *                 If a deletion fails, the method stops attempting to
     *                 delete and returns "false".
	 * @author liujj
     * @date 2017-6-23 上午10:31:18
     */
    private boolean deleteDir(File dir) {
        if (dir.isDirectory()) {
            String[] children = dir.list();
           //递归删除目录中的子目录下
            for (int i=0; i<children.length; i++) {
                boolean success = deleteDir(new File(dir, children[i]));
                if (!success) {
                    return false;
                }
            }
        }
        // 目录此时为空，可以删除
        return dir.delete();
    }
    /**
     * 读取大数据Excel数据
     * @author liujj
     * @date 2017-6-23 上午10:31:18
     */
	@SuppressWarnings({ "unchecked", "unused" })
	public void getBigExcelData(MultipartFile uploadfile,String exName,InputStream ins,String filePath) {
		
        Object[] objs = null;
        Object[] objs1 = null;
        String cdString = "";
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
									+ s6.trim();
							listSheet.add(sumString);
						}
					}
					//将读取到set集合中的数据转成数组
					if(listSheet.size()>0){
						objs = listSheet.toArray();
					}else{
						this.easyui_outJsonByErrorMsg("敏感信息sheet页不能为空");
		    			return;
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
					}else{
						this.easyui_outJsonByErrorMsg("敏感信息备注sheet页不能为空");
		    			return;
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
				List<String[]> sheet1List = ExcelUtil.readExcel2007Onesheet(filePath, "数据库基本信息", 2);
				Iterator sheet1list = sheet1List.iterator();
				List<String[]> sheet2List = ExcelUtil.readExcel2007Onesheet(filePath, "敏感信息", 7);
				Iterator sheet2list = sheet2List.iterator();
				List<String[]> sheet3List = ExcelUtil.readExcel2007Onesheet(filePath, "敏感信息备注", 1);
				Iterator sheet3list = sheet3List.iterator();
				// 获取当前Excel表中所有的sheet
				if ((null == sheet1list)&&(null == sheet2list)&&(null == sheet3list)) {
					this.easyui_outJsonByErrorMsg("模板至少3个sheet");
					return;
				}
				
				List<String> listSheet2 = new ArrayList<String>();
				List<String> listSheet3 = new ArrayList<String>();
				
				int rowCount = -1;
		    	int index = -1;
		    	String ss0 = "";
		    	String ss1 = "";
		    	String ss2 = "";
		    	String ss3 = "";
		    	String ss4 = "";
		    	String ss5 = "";
		    	String ss6 = "";
				OK://将下面的while (sb != null) {	循环定义成OK  这样在嵌套循环中使用break OK 就可以跳出整个循环
			    if (sheet1list != null) {
			    	rowCount = 0;
			    	String[] itt = new String[]{};
			    	while(sheet1list.hasNext()){
			    		if(rowCount>6) break;
			    		itt = (String[])sheet1list.next();
			    		if(rowCount==0){
			    			ss0=itt[1];
			    			if (ss0 == null || "".equals(ss0.trim())) {
								this.easyui_outJsonByErrorMsg("基本信息任务编号不能为空!");
								return;
							}
			    		}else if(rowCount==1){
			    			ss1=itt[1];
			    			if (ss1 == null || "".equals(ss1.trim())) {
								this.easyui_outJsonByErrorMsg("基本信息用户不能为空!");
								return;
							}
			    		}else if(rowCount==2){
			    			ss2=itt[1];
			    			if (ss2 == null || "".equals(ss2.trim())) {
								this.easyui_outJsonByErrorMsg("基本信息时间不能为空!");
								return;
							}
			    		}else if(rowCount==3){
			    			ss3=itt[1];
			    			if (ss3 == null || "".equals(ss3.trim())) {
								this.easyui_outJsonByErrorMsg("基本信息校对人不能为空!");
								return;
							}
			    		}else if(rowCount==4){
			    			ss4=itt[1];
			    			if (ss4 == null || "".equals(ss4.trim())) {
								this.easyui_outJsonByErrorMsg("基本信息部门不能为空!");
								return;
							}
			    		}else if(rowCount==5){
			    			ss5=itt[1];
			    			if (ss5 == null || "".equals(ss5.trim())) {
								this.easyui_outJsonByErrorMsg("基本信息IP不能为空!");
								return;
							}
			    		}else if(rowCount==6){
			    			ss6=itt[1];
			    			if (ss6 == null || "".equals(ss6.trim())) {
								this.easyui_outJsonByErrorMsg("基本信息数据库实例(或文件路径)不能为空!");
								return;
							}
			    		}
			    		rowCount++;	
			    	}
					cdString = ss0.trim() + "," + ss1.trim() + ","
					+ ss2.trim() + "," + ss3.trim() + "," + ss4.trim()
					+ "," + ss5.trim() + "," + ss6.trim();	
			    }
				
		    	if (sheet2list != null) {
		    		rowCount = 0;
			    	String[] itt2 = new String[]{};
			    	while(sheet2list.hasNext()){
			    		itt2 = (String[])sheet2list.next();
			    		if(rowCount>0){
				    		String s0 = itt2[0];
				    		String s1 = itt2[1];
				    		String s2 = itt2[2];
				    		String s3 = itt2[3];
				    		String s4 = itt2[4];
				    		String s5 = itt2[5];
				    		String s6 = itt2[6];
				    		if (null == s0||s0.equals("")) {
				    			//this.easyui_outJsonByMsg("excel文件中" + i+ "行的第一列为空停止导入数据");
				    			break;
							}
				    		
				    		if (null == s0||s0.equals("")) {
				    			this.easyui_outJsonByErrorMsg("敏感信息sheet页 A" + (rowCount+1)+ "不能为空");
				    			return;
							}
				    		
				    		if (null == s1||s1.equals("")) {
				    			this.easyui_outJsonByErrorMsg("敏感信息sheet页B" + (rowCount+1)+ "不能为空");
				    			return;
							}
				    		
				    		if (null == s2||s2.equals("")) {
				    			this.easyui_outJsonByErrorMsg("敏感信息sheet页C" + (rowCount+1)+ "不能为空");
				    			return;
							}
				    		
				    		if (null == s3||s3.equals("")) {
				    			this.easyui_outJsonByErrorMsg("敏感信息sheet页D" + (rowCount+1)+ "不能为空");
				    			return;
							}
				    		
				    		if (null == s4||s4.equals("")) {
				    			this.easyui_outJsonByErrorMsg("敏感信息sheet页E" + (rowCount+1)+ "不能为空");
				    			return;
							}
				    		
				    		if (null == s5||s5.equals("")) {
				    			this.easyui_outJsonByErrorMsg("敏感信息sheet页F" + (rowCount+1)+ "不能为空");
				    			return;
							}
				    		
				    		if (null == s6||s6.equals("")) {
				    			this.easyui_outJsonByErrorMsg("敏感信息sheet页G" + (rowCount+1)+ "不能为空");
				    			return;
							}
				    		
				    		if (s0 != null && !s0.equals("") && 
									s1 != null && !s1.equals("") && 
									s2 != null && !s2.equals("") && 
									s3 != null && !s3.equals("") && 
									s4 != null && !s4.equals("") && 
									s5 != null && !s5.equals("") && 
									s6 != null && !s6.equals("")) {
									String sumString = s0.trim() + "," + s1.trim() + ","
											+ s2.trim() + "," + s3.trim() + ","
											+ s4.trim() + "," + s5.trim() + ","
											+ s6.trim();
									listSheet2.add(sumString);
								}
			    		}
			    		rowCount++;	
			    	}
			    	//将读取到set集合中的数据转成数组
					if(listSheet2.size()>0){
						objs = listSheet2.toArray();
					}else{
						this.easyui_outJsonByErrorMsg("敏感信息sheet页不能为空");
		    			return;
					}
		    	}
		    	
		    	if (sheet3list != null) {
		    		rowCount = 0;
		    		String[] itt3 = new String[]{};
			    	while(sheet3list.hasNext()){
			    		itt3 = (String[])sheet3list.next();
			    		if(rowCount>0){
			    		    String s7 = itt3[0];
			    		    if(s7 != null && !s7.equals("")){
								listSheet3.add(s7);
							}
			    		}
			    		rowCount++;
			    	}
			    	//将读取到set集合中的数据转成数组
					if(listSheet3.size()>0){
						objs1 = listSheet3.toArray();
					}else{
						this.easyui_outJsonByErrorMsg("敏感信息备注sheet页不能为空");
		    			return;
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
		try {
			importExcelToDB(cdString,mapt,objs,objs1);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("导入失败!");
			return;
		}
		
	}
	
	//读取Excel数据
	public void getExcelData(MultipartFile uploadfile,String exName,InputStream ins,String scanTaskId) {
		
        Object[] objs = null;
        Object[] objs1 = null;
        String cdString = "";
		//封装数据库基本信息数据
		Map<String, String> mapt = new HashMap<String,String>();
		// excel 97-2003格式为xls 
		if ("XLS".equalsIgnoreCase(exName)) {
			logger.info("开始导入XLS!");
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
				} else if (type == HSSFCell.CELL_TYPE_BLANK) {
					this.easyui_outJsonByErrorMsg("基本信息任务编号请输入文本格式的数字不能为空");
					return;
				} else {
					this.easyui_outJsonByErrorMsg("基本信息任务编号请输入文本格式的数字");
					return;
				}
				ScanTask scanTask = scanService.getScanTaskIdByScanNo(ss0);
				if(!scanTaskId.equals(scanTask.getScanTaskId())){
					this.easyui_outJsonByErrorMsg("请导入当前任务的扫描结果!");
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
						cellTypeSheet2 = sheet2.getRow(i).getCell(7).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s7 = sheet2.getRow(i).getCell(7).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 H" + (i+1)+ "请输入文本格式的数字不能为空");
							s7 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 H" + (i+1)+ "请输入文本格式的数字");
							s7 = "";
							return;
						}
						String s8 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(8).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s8 = sheet2.getRow(i).getCell(8).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 I" + (i+1)+ "请输入文本格式的数字不能为空");
							s8 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 I" + (i+1)+ "请输入文本格式的数字");
							s8 = "";
							return;
						}
						String s9 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(9).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s9 = sheet2.getRow(i).getCell(9).getStringCellValue();
							if("null".equalsIgnoreCase(s9)){
								s9="";
							}
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 J" + (i+1)+ "请输入文本格式的数字不能为空");
							s9 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 J" + (i+1)+ "请输入文本格式的数字");
							s9 = "";
							return;
						}
						
						String s10 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(10).getCellType();
						if (cellTypeSheet2 == HSSFCell.CELL_TYPE_STRING) {
							s10 = sheet2.getRow(i).getCell(10).getStringCellValue();
						} else if (cellTypeSheet2 == HSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 K" + (i+1)+ "请输入文本格式的数字不能为空");
							s10 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 K" + (i+1)+ "请输入文本格式的数字");
							s10 = "";
							return;
						}
						if (s0 != null && !s0.equals("") && 
							s1 != null && !s1.equals("") && 
							s2 != null && !s2.equals("") && 
							s3 != null && !s3.equals("") && 
							s6 != null && !s6.equals("") && 
							s7 != null && !s7.equals("") &&
							s8 != null && !s8.equals("") &&
							s9 != null && 
							s10 != null && !s10.equals("")) {
							sumString = s0.trim() + "," + s1.trim() + ","
									+ s2.trim() + "," + s3.trim() + ","
									+ s4.trim() + "," + s5.trim() + ","
									+ s6.trim() + "," + s7.trim()+","+s8.trim()+","+s9.trim()+","+s10.trim();
							listSheet.add(sumString);
						}
					}
					//将读取到set集合中的数据转成数组
					if(listSheet.size()>0){
						objs = listSheet.toArray();
					}
				}else{
					this.easyui_outJsonByErrorMsg("敏感信息sheet页不能为空");
	    			return;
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
					}else{
						this.easyui_outJsonByErrorMsg("敏感信息备注sheet页不能为空");
		    			return;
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
			logger.info("开始导入XLSX!");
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
				} else if (type == XSSFCell.CELL_TYPE_BLANK) {
					this.easyui_outJsonByErrorMsg("基本信息任务编号请输入文本格式的数字不能为空");
					return;
				} else {
					this.easyui_outJsonByErrorMsg("基本信息任务编号请输入文本格式的数字");
					return;
				}
				
				ScanTask scanTask = scanService.getScanTaskIdByScanNo(ss0);
				if(!scanTaskId.equals(scanTask.getScanTaskId())){
					this.easyui_outJsonByErrorMsg("请导入当前任务的扫描结果!");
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
					
					
					int rate10 = rowNum/10;//总量分成10份
					int rate =0;//百分比
					Long startTime = System.currentTimeMillis();
					long endTime = System.currentTimeMillis();
					
					// 遍历行
					for (int i = 1; i <rowNum; i++) {
						
						
						// excel表中第一列有为空的行,停止读取excel文件
						
						if(null == sheet2){
							logger.error("sheet2为null!");
							break;
						}
							
						if(null == sheet2.getRow(i)){
							logger.error("sheet2的getRow("+i+")为null!");
							break;
						}
						
						
						if(null == sheet2.getRow(i).getCell(0)){
							logger.error("sheet2的getRow("+i+").getCell(0)为null!");
							break;
						}
						
						
						if(0==sheet2.getRow(i).getCell(0).getCellType()){
							logger.error("sheet2的getRow("+i+").getCell(0).getCellType()为0!");
							break;
						}
						
						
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
							//System.out.println(">>s2==:"+s2);
						//	COL10(XML字段，其中Name节点)   xml☆☆COL10☆☆Name
							//COL6(XML字段，其中fileloc节点)
							//COL6(XML字段，其中fileloc节点)IDNUM
							
							if(s2.indexOf("(XML字段，其中")>0){
								//COL10（XML字段，其中Name节点）   xml☆☆COL10☆☆Name
								s2 = s2.replace("(XML字段，其中", "☆☆");
								
								
							//	System.out.println(">>s2==:"+s2);
								
							//	System.out.println(">>s2.split(\"节点)\",-1)[1]==:"+s2.split("节点\\)",-1)[1]);
								
								if(s2.split("节点\\)",-1)[1] !=null && !s2.split("节点\\)",-1)[1].equals("")){
									s2 = s2.replace("节点)","☆");
									s2 = "xml☆☆"+s2+"=";	
								}else{
									s2 = s2.replace("节点)","☆");
									s2 = "xml☆☆"+s2;
								}
								
								
							}
							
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

						String s6 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(6).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s6 = sheet2.getRow(i).getCell(6).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 G" + (i+1)+ "请输入文本格式的数字不能为空");
							s6 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 G" + (i+1)+ "请输入文本格式的数字");
							s6 = "";
							return;
						}
						String s7 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(7).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s7 = sheet2.getRow(i).getCell(7).getStringCellValue();
							
							if("敏感".equals(s7)){
								if(null == s3 || "".equals(s3.trim())){
									
									this.easyui_outJsonByErrorMsg("敏感信息sheet页 D" + (i+1)+ "请输入文本格式的敏感信息不能为空");
									return;
								}
							}
							
							
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 H" + (i+1)+ "请输入文本格式的数字不能为空");
							s7 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 H" + (i+1)+ "请输入文本格式的数字");
							s7 = "";
							return;
						}
						String s8 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(8).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s8 = sheet2.getRow(i).getCell(8).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 I" + (i+1)+ "请输入文本格式的数字不能为空");
							s8 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 I" + (i+1)+ "请输入文本格式的数字");
							s8 = "";
							return;
						}
						String s9 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(9).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s9 = sheet2.getRow(i).getCell(9).getStringCellValue();
							if("null".equalsIgnoreCase(s9)){
								s9="";
							}
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 J" + (i+1)+ "请输入文本格式的数字不能为空");
							s9 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 J" + (i+1)+ "请输入文本格式的数字");
							s9 = "";
							return;
						}
						String s10 = null;
						cellTypeSheet2 = sheet2.getRow(i).getCell(10).getCellType();
						if (cellTypeSheet2 == XSSFCell.CELL_TYPE_STRING) {
							s10 = sheet2.getRow(i).getCell(10).getStringCellValue();
						} else if (cellTypeSheet2 == XSSFCell.CELL_TYPE_BLANK) {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 K" + (i+1)+ "请输入文本格式的数字不能为空");
							s10 = "";
							return;
						} else {
							this.easyui_outJsonByErrorMsg("敏感信息sheet页 K" + (i+1)+ "请输入文本格式的数字");
							s10 = "";
							return;
						}
						if (s0 != null && !s0.equals("") && 
							s1 != null && !s1.equals("") && 
							s2 != null && !s2.equals("") && 
							s3 != null && !s3.equals("") && 
							s6 != null && !s6.equals("") && 
							s7 != null && !s7.equals("") &&
							s8 != null && !s8.equals("") &&
							s9 != null &&
							s10 != null && !s10.equals("")) {
							sumString = s0.trim() + "," + s1.trim() + ","
									+ s2.trim() + "," + s3.trim() + ","
									+ s4.trim() + "," + s5.trim() + ","
									+ s6.trim() + "," + s7.trim()+","+s8.trim()+","+s9.trim()+","+s10.trim();
							listSheet.add(sumString);
						}
						
						if(rate10>=1 && i%rate10==0){
							rate = rate+10;
							if(rate<=100){
								//endTime  startTime
								endTime = System.currentTimeMillis();
								logger.info("写入百分比"+rate+"%用时："+(endTime-startTime)/1000+"秒！");	
								
								startTime = System.currentTimeMillis();
							}else{
								logger.info("................................");	
							}
							
						}else{
							
						}
					}
					//将读取到set集合中的数据转成数组
					if(listSheet.size()>0){
						objs = listSheet.toArray();
					}
				}else{
					this.easyui_outJsonByErrorMsg("敏感信息sheet页不能为空");
	    			return;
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
					}else{
						this.easyui_outJsonByErrorMsg("敏感信息备注sheet页不能为空");
		    			return;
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
		try {
			logger.info("开始入库!");
			importExcelToDB(cdString,mapt,objs,objs1);
		} catch (Exception e) {
			// TODO Auto-generated catch block
		//	e.printStackTrace();
			this.easyui_outJsonByErrorMsg("导入失败!");
			return;
		}
		logger.info("开始结束!");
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
	private void importExcelToDB(String cdString2, Map<String, String> mapt,
			Object[] objs2,Object[] objs3) throws Exception {
		long startTime = System.currentTimeMillis();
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
// 			//根据scanTaskId查询扫描结果
// 			List<ScanResults> scanResult = scanResultsService.queryScanResult(scanTaskId);
 			//从session中获取用户
 			Users user = (Users) this.session.getAttribute("user");
 			String userId = user.getUserId();
 			Date date = new Date();
 			Map<String, String> categorys = DictUtil.dicMap.get("ELEMENT_CATEGORY");
 			//向数据库中插入数据

 			int objs2Length = objs2.length;
 			
			
 			for(int i=0;i<objs2Length;i++){
 				//获取到一行的记录组成的字符串
 				String sumString = (String) objs2[i];
 				//遍历获取每一个单元格的内容
 				String[] split = sumString.split(",",-1);
 				String ss0  = split[0]; //用户
 				String ss1  = split[1]; //表名
 				String ss2  = split[2]; //列名
 				String ss3  = split[3]; //敏感信息
 				String ss4  = split[4]; //敏感级别
 				String ss5  = split[5]; //敏感类别
 				String category ="";
 				if(categorys.containsValue(ss5)){
 					for (Entry<String, String> entry : categorys.entrySet()) {
						if(ss5.equals(entry.getValue())){
							category = entry.getKey();
						}
					}
 				}
 				String eleLevel="";
 				if("一级".equals(ss4)){
 					eleLevel = "one";
 				}else if("二级".equals(ss4)){
 					eleLevel = "two";
 				}else if("三级".equals(ss4)){
 					eleLevel = "three";
 				}else if("四级".equals(ss4)){
 					eleLevel = "four";
 				}
 				String ss6  = split[6]; //扫描日期
 				Date scandate = sdf.parse(ss6);
 				String ss7  = split[7]; //状态
 				int status = 0;
 				if(ss7.equals("初始")){
					status = 1;
				}else if(ss7.equals("已配置脱敏")){
					status = 2;
				}else if(ss7.equals("敏感")){
					status = 3;
				}else if(ss7.equals("误扫")){
					status = 4;
				}else if(ss7.equals("非敏感")){
					status = 5;
				}
 				String scanway = "";
 				String ss8  = split[8]; //扫描方式
 				if(ss8.equals("全量")){
 					scanway = "1";
 				}else if(ss8.equals("增量")){
 					scanway = "2";
 				}else{
 					logger.info("[ScanResultImportController.java] importExcelToDB() 敏感信息sheet页 I"+(i+2)+"不是全量或者增量!");
 					this.easyui_outJsonByErrorMsg("敏感信息sheet页 G" + (i+2)+ "不是全量或者增量!");
 					return;
 				}
 				
 				String ss9  = split[9]; //匹配率
 				
 				String auditStates = "";
 				String ss10 = split[10];//审核状态
 				if("未审核".equals(ss10)){
 					auditStates = "UNAUDITED";
 				}else if("通过".equals(ss10)){
 					auditStates = "PASS";
 				}else if("不通过".equals(ss10)){
 					auditStates = "NOPASS";
 				}
 				
 				//根据敏感信息名称查询敏感信息ID
 				String elementId = null;
 				if("".equals(ss3)){
 					elementId = "-1";
 				}else{
 					elementId = elementSearchDetailsService.getElementIdByName(ss3);	
 				}
 				 
 				
 				if(elementId == null || "".equals(elementId)){
 					logger.info("[ScanResultImportController.java] importExcelToDB() 敏感信息sheet页 D"+(i+2)+"请输入合法的敏感信息!");
 					this.easyui_outJsonByErrorMsg("敏感信息sheet页 D" + (i+2)+ "请输入合法的敏感信息!");
 					return;
 				}
 				//根据敏感信息ID和模板ID,查询算法ID
 				
 				Map<String, String> map = null;
 				if(elementId.equals("-1")){
 					map = new HashMap<String,String>();
 					map.put("securityRuleId"," ");
 				}else{
 					map = templateRelationService.getSecurityRuleId(elementId,templateId);
 				}
 				
 				if(null==map){
 					logger.error("该模板中敏感项["+ss3+"]不存在!");
 					this.easyui_outJsonByErrorMsg("该模板中敏感项["+ss3+"]不存在!");
 					return;
 				}
 				String securityRuleId = map.get("securityRuleId");
 				String id = UUIDUtil.getUUID();
 				ScanResults scanResults = new ScanResults();
 				scanResults.setScanResultsId(id); //扫描结果ID
 				scanResults.setScanTaskId(scanTaskId); //扫描任务ID
 				scanResults.setTableOwner(ss0); //用户
 				scanResults.setTableName(ss1); //表名
 				scanResults.setColumnName(ss2); //列名
 				scanResults.setElementName(ss3); //敏感信息
 				scanResults.setAttribute3(eleLevel);//敏感级别
 				scanResults.setAttribute4(category);//敏感类别
 				scanResults.setElementId(elementId); //敏感信息ID
 				scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
 				scanResults.setScanDate(scandate); //扫描日期
 				scanResults.setStatus(status); // 状态
 				scanResults.setScanWay(scanway); //扫描方式
 				scanResults.setCreatedBy(userId); //创建的用户
 				scanResults.setCreationDate(date); //创建时间
 				scanResults.setMatchingType(1);
 				scanResults.setAttribute1(ss9);
 				scanResults.setAttribute5(auditStates);//审核状态
 				list.add(scanResults);
 			}
 			try {
 				//清除以前的扫描结果
 				scanResultsService.clearScanResults(scanTaskId);
 				//批量插入数据到数据库
 				List temList = new ArrayList();
 				int list_size = list.size();
 				if(list.size()>insertNum){
 					
 					int rate10 = list_size/10;//总量分成10份
 					int rate =0;//百分比
 					
 					long endTime = System.currentTimeMillis();
 					int j=0;
 					for(int i=0;i<list.size();i+=1000){
 						j=j+1000;
 						if(i+1000>list.size()){
 							temList = list.subList(i, list.size());
 						}else{
 							temList = list.subList(i, i+1000);
 						}
 						
 						//logger.info(j+"|rate10=:"+rate10+"导入百分比"+rate+"%用时："+(endTime-startTime)/1000+"秒！");	
 						scanResultsService.insertAllData(temList);
 						if(j%20000==0){

								logger.info("入库20000成功！");	
						
 						}else{
 							
 						}
 					}
 				}else{
 					try{
 						scanResultsService.insertAllData(list);
 					}catch(Exception e){
 						
 						throw new Exception(e);
 					}
 					
 				
 				}
 	 			
 	 			//AS400插入临时表
 	 			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
 				SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(scanTask.getSourceTargetId());
 	 			if("AS400".equalsIgnoreCase(sourceTargetDef.getDataBase())){//扫描成功,将扫描结果插入数据
	 	 			  //判断是否入400 TMFLDCA表 [Y入,其他不入]
	 	 			  if("Y".equalsIgnoreCase(ParamUtil.getParamValue("INSERTTMFLDCAMASK"))){//插入TMFLDCA表
	 	 				  ScanResultsMapper scanResdm = (ScanResultsMapper)SpringUtil.getBean("scanResultsMapper");
	 	 				  //获取扫描结果中的用户名,表名
	 	 				  List<ScanResults> scanResults = scanResdm.getScanResultOwnerAndNameByScanTaskId(scanTask.getScanTaskId());
	 	 				  if(null==scanResults || scanResults.size()==0){
	 	 					  logger.info("该任务无扫描结果!");
	 	 					  return;
	 	 				  }
	 	 				  //获取源的连接
	 	 				  As400Broker ob=new As400Broker();
	 	 				  Connection conn=null;
	 	 				  Statement st=null;
	 	 				  ResultSet rs=null;
	 	 				  try {
	 	 					  conn = ob.getAs400ConnById(sourceTargetDef.getSourceTargetId());
	 	 					  st=conn.createStatement();
	 	 					  String strTableName="";
	 	 					  String strTableOwner="";
	 	 					  //获取源表的schema
	 	 					  String schemaName=ParamUtil.getParamValue("AS400SCHEMANAME");
	 	 					  //删除原临时表记录
							  String del_sql="delete from "+schemaName+".TMFLDCA";
							  
							  logger.info("AS400清除临时表sql:"+del_sql);
							  st.execute(del_sql);
							  logger.info("AS400清除临时表成功!!");
	 	 					  for (ScanResults scanResult : scanResults) {
	 	 						  Map<String,String> map=new HashMap<String, String>();
	 	 						  Map<String,String> charMap=new HashMap<String, String>();
	 	 						  strTableOwner=scanResult.getTableOwner();
	 	 						  strTableName=scanResult.getTableName();
	 	 						  String sql = "select column_name resultValue1,system_column_name resultValue2,data_type dtype from qsys2.syscolumns where system_table_name='"+strTableName.toUpperCase().trim()+"' and table_schema='"+strTableOwner.toUpperCase().trim()+"'";

	 	 						  logger.info("AS400获取列对应关系SQL:"+sql);
	 	 						  
	 	 						  rs = st.executeQuery(sql);
	 	 						  //将列名和系统列名放入map
	 	 						  while(rs.next()){
	 	 							  map.put(rs.getString("resultValue1"), rs.getString("resultValue2"));
	 	 							  charMap.put(rs.getString("resultValue1"), rs.getString("dtype"));
	 	 						  }
	 	 						  //查询扫描结果中所有敏感的信息
	 	 						  List<ScanResultsBean> scanResultBeans = scanResdm.getAS400_TMFLDCA_ScanConfResult(scanTask.getScanTaskId(),strTableOwner,strTableName);
	 	 						  for (ScanResultsBean scanResultsBean : scanResultBeans) {
	 	 							  String columnName=scanResultsBean.getColumnName();
	 	 							  String elementName=scanResultsBean.getElementName();
	 	 							  //获取系统列名
	 	 							  String column = map.get(columnName);
	 	 							  if("CHAR".equalsIgnoreCase(charMap.get(columnName))||"VARCHAR".equalsIgnoreCase(charMap.get(columnName))){
	 	 							  //只插入 CHAR ,VARCHAR类型
	 	 								  logger.error("strTableOwner=:"+strTableOwner+"|strTableName=:"+strTableName+"|columnName=:"+columnName+"|dtype=:"+charMap.get(columnName)+"该字段排除掉!");
		 	 						  }else{
		 	 							  continue;
		 	 						  }
	 	 							  //获取对应算法名称
	 	 							  String ruleActualName = DictUtil.dicMap.get("AS400_ELEMENT_ALGORITHM").get(elementName);
	 	 							  if(null==ruleActualName){//没有对应算法,跳过本次循环
	 	 								logger.error("strTableOwner=:"+strTableOwner+"|strTableName=:"+strTableName+"|columnName=:"+columnName+"|elementName=:"+elementName+"敏感信息对应算法不存在,排除掉!");
	 	 								  continue;
	 	 							  }
	 	 							  /**
	 	 							   * LABEL ON COLUMN LIBTM0706.TMFLDCA
	 	 												( FCFNAME IS '文件名' ,
	 	 												FCLNAME IS '库名' ,
	 	 												FCCNAME IS '字段名' ,
	 	 												FCALGID IS '脱敏算法名' ,
	 	 												FCBZ IS '备注' ) ;
	 	 							   * */
	 	 							  String sqlInsert ="insert into "+schemaName+".TMFLDCA (FCFNAME,FCLNAME,FCCNAME,FCALGID,FCBZ) values ('"+strTableName+"','"+strTableOwner+"','"+column+"', '"+ruleActualName+"','')";
	 	 							  
	 	 							  logger.info("AS400插入临时表SQL:"+sqlInsert);
	 	 							  try{
	 	 								st.execute(sqlInsert);
		 	 							 logger.info("AS400插入临时表SQL:"+sqlInsert+"执行成功!");  
	 	 							  }catch(Exception e){
	 	 								logger.error("AS400插入临时表SQL:"+sqlInsert+"异常:"+e.getMessage()); 
	 	 							  }
	 	 							  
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
			} catch (Exception e) {
				logger.error("[ScanResultImportController.java] importExcelToDB() ScanResults批量插入数据异常!");
			//	e.printStackTrace();
			//	this.easyui_outJsonByErrorMsg("导入失败!");
				e.printStackTrace();
				throw new Exception(e);
			//	return;
			}
			//更新任务状态
 			scanTask.setStatus(3);
 			scanService.updateStatusByPrimaryKey(scanTask);//成功
 			this.easyui_outJsonByMsg("导入成功!");
		} catch (Exception e) {
			logger.error("[ScanResultImportController.java] importExcelToDB() 导入失败!");
			//e.printStackTrace();
			throw new Exception(e);
			
			//this.easyui_outJsonByErrorMsg("导入失败!");
		}
	}
	
	// 校验excel表模板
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
}