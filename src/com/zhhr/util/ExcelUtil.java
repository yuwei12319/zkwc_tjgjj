/**
 * 
 */
package com.zhhr.util;
import java.awt.image.BufferedImage;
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
import java.io.UnsupportedEncodingException;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFClientAnchor;
import org.apache.poi.hssf.usermodel.HSSFDataFormat;
import org.apache.poi.hssf.usermodel.HSSFDateUtil;
import org.apache.poi.hssf.usermodel.HSSFFont;
import org.apache.poi.hssf.usermodel.HSSFPatriarch;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.hssf.util.HSSFColor;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.web.multipart.MultipartFile;
import com.core.utils.FileUtils;
import com.github.pagehelper.StringUtil;

/**
 * @author lgw
 * @date 2017-1-2 下午10:11:58
 */
public class ExcelUtil {
	private static Logger logger = Logger.getLogger(ExcelUtil.class);
	private static int count = 500;
	   /**
     * 根据传进来的文件后缀名创建不同版本的Excel Workbook
     * 
     * @param title
     * @param headers
     * @param list
     * @param
     */
    public static Workbook createWorkbook(String title,
            Map<Object, String> headers, List<Map<String, Object>> list,
            String filename) {
        // 判断是03之前还是03之后的版本创建不同的工作簿
        Workbook workbook = null;
        if (filename.endsWith(".xls")) {
            workbook = new HSSFWorkbook();
        } else if (filename.endsWith(".xlsx")) {
            workbook = new XSSFWorkbook();
        }
 
        // 创建一个sheet页
        Sheet sheet = workbook.createSheet(title);
        // 设置表格默认列宽度为15个字节
        sheet.setDefaultColumnWidth(15);
 
        // 生成一个样式
        CellStyle style = workbook.createCellStyle();
        // 设置标题行样式

        style.setFillBackgroundColor(HSSFColor.SKY_BLUE.index); // 填充的背景颜色
        style.setFillPattern(HSSFCellStyle.SOLID_FOREGROUND);// 填充图案
        style.setBorderBottom(HSSFCellStyle.BORDER_THIN);// 设置边框样式
        style.setBorderLeft(HSSFCellStyle.BORDER_THIN);// 左边框
        style.setBorderRight(HSSFCellStyle.BORDER_THIN);// 右边框
        style.setBorderTop(HSSFCellStyle.BORDER_THIN);// 顶边框
        style.setAlignment(HSSFCellStyle.ALIGN_CENTER);// 左右居中
 
        // 生成标题行字体
        Font font = workbook.createFont();
        // 设置字体属性
        font.setColor(HSSFColor.VIOLET.index);// 字体颜色
        font.setFontHeightInPoints((short) 12);// 字号
        font.setBoldweight(HSSFFont.BOLDWEIGHT_BOLD);// 加粗
        // 把字体应用到当前样式中
        style.setFont(font);
 
        // 生成并设置数据行样式
        CellStyle style2 = workbook.createCellStyle();
        // 设置这些样式
        //style2.setFillForegroundColor(HSSFColor.LIGHT_YELLOW.index);
        style2.setFillPattern(HSSFCellStyle.SOLID_FOREGROUND);
        style2.setBorderBottom(HSSFCellStyle.BORDER_THIN);
        style2.setBorderLeft(HSSFCellStyle.BORDER_THIN);
        style2.setBorderRight(HSSFCellStyle.BORDER_THIN);
        style2.setBorderTop(HSSFCellStyle.BORDER_THIN);
        style2.setAlignment(HSSFCellStyle.ALIGN_CENTER);
        style2.setVerticalAlignment(HSSFCellStyle.VERTICAL_CENTER);
 
        // 生成数据行字体
        Font font2 = workbook.createFont();
        font2.setBoldweight(HSSFFont.BOLDWEIGHT_NORMAL);
        // 把字体应用到当前的样式
        style2.setFont(font2);
        // 存储键
        List<String> listKey = new ArrayList<String>();
        // 获取键
        Set<Map.Entry<String, Object>> entryset = list.get(0).entrySet();
        for (Map.Entry<String, Object> entry : entryset) {
            listKey.add(entry.getKey());
        }
        // 创建标题行
        Row row = sheet.createRow(0);
        for (int i = 0; i < listKey.size(); i++) {
            // 创建单元格把表头写进去
            Cell cell = row.createCell(i);
            cell.setCellStyle(style);
            cell.setCellValue(headers.get(listKey.get(i)));
        }
        // 填充数据
        for (int i = 0; i < list.size(); i++) {
            // 有多少数据生成多少行
            Row nextRow = sheet.createRow(i + 1);
            // 写入数据
            for (int j = 0; j < listKey.size(); j++) {
                Cell cell = nextRow.createCell(j);
                // 设置数据行样式
                cell.setCellStyle(style2);
                cell.setCellValue(list.get(i).get(listKey.get(j)).toString());
            }
        }
        return workbook;
    }
 
    /**
     * 生成本地文件
     */
    public static void createLocalExcel(String title,
            Map<Object, String> headers, List<Map<String, Object>> list,
            String filename) {
        // 生成文件
        String path = "E://";
        File file = new File(path + filename);
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(file);
            createWorkbook(title, headers, list, filename).write(fos);
        } catch (FileNotFoundException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }
        }
    }
 
    /**
     * 以流形式下载Excel文件
     * 
     * @param title
     * @param headers
     * @param list
     * @param filename
     * @param response
     * @return
     * @return
     * @throws Exception
     */
    public static void exportExcel(String title, Map<Object, String> headers,
            List<Map<String, Object>> list, String filename,
            HttpServletResponse response) throws Exception {
        // 以流形式下载文件
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        // 把创建好的workbook以字节流的形式写进缓冲中
        createWorkbook(title, headers, list, filename).write(os);
        // 读取os字节数组
        InputStream is = new ByteArrayInputStream(os.toByteArray());
        // 设置response弹出下载框
        // 清空response
        response.reset();
        response.setContentType("application/vnd.ms-excel;charset=utf-8");
        response.setHeader("Content-Disposition", "attachment;fileName="
                + new String(filename.getBytes(), "iso-8859-1"));
        OutputStream toClient = new BufferedOutputStream(
                response.getOutputStream());
        BufferedInputStream bis = new BufferedInputStream(is);
        // 获取缓冲数据
        byte[] buffer = new byte[bis.available()];
        int bytesRead;
        while (-1 != (bytesRead = bis.read(buffer, 0, buffer.length))) {
            toClient.write(buffer, 0, bytesRead);
        }
        toClient.flush();
        bis.close();
        toClient.close();
    }

    /**
     * 解析excel文件
     * @param fileName
     * @param file
     * @return
     * @throws Exception
     * @List<Map>
     */
    public static List<Map> readExcel(String fileName,MultipartFile file) throws Exception{  
        //准备返回值列表  
        List<Map> valueList=new ArrayList<Map>();  
//      String tempSavePath="tmp";//缓存文件目录的文件夹名称（struts用）  
        String filepathtemp="/mnt/b2b/tmp";//缓存文件目录  
        String tmpFileName= System.currentTimeMillis()+"."+getExtensionName(fileName);  
        String ExtensionName=getExtensionName(fileName);  
//      String filepathtemp= ServletActionContext.getServletContext().getRealPath(tempSavePath);//strut获取项目路径  
        File filelist = new File(filepathtemp);  
        if  (!filelist .exists()  && !filelist .isDirectory())        
        {         
            filelist .mkdir();      
        }   
        String filePath = filepathtemp+System.getProperty("file.separator")+tmpFileName;  
        File tmpfile = new File(filePath);  
        //拷贝文件到服务器缓存目录（在项目下）  
//        copy(file,tmpfile);//stuts用的方法  
        copy(file, filepathtemp,tmpFileName);//spring mvc用的方法  
  
          
        if(ExtensionName.equalsIgnoreCase("xls")){  
            valueList=readExcel2003(filePath);  
        }else if(ExtensionName.equalsIgnoreCase("xlsx")) {  
            valueList=readExcel2007(filePath);  
        }  
        //删除缓存文件  
        tmpfile.delete();  
        return valueList;  
                  
    } 
    
    /**
     * 解析excel文件 多个sheet页 有标题行
     * @param uploadfile
     * @return
     * @List<Map>
     */
    public static Map<String,List<Map>> readExcel(MultipartFile uploadfile){
        //准备返回值列表  
    	Map<String,List<Map>> valueMap = new HashMap<String,List<Map>>();
        try {
        	//获取文件名称
    		String filename = uploadfile.getOriginalFilename();
    		//获取文件扩展名
    		String ExtensionName = ExcelUtil.getExtensionName(filename);
    		//获取读取excel文件的输入流
    		InputStream ins = uploadfile.getInputStream();
    		if(ExtensionName.equalsIgnoreCase("xls")){  
    			valueMap=readExcel2003(ins);  
	        }else if(ExtensionName.equalsIgnoreCase("xlsx")) {  
	        	valueMap=readExcel2007(ins);  
	        }
    		return valueMap;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
      
    }
    /**
     * 文件流方式读取，避免2007文件太大内存溢出
     * @param uploadfile
     * @return
     */
    public static Map<String,List<String[]>> readExcelBaseInfo(MultipartFile uploadfile){
    	//准备返回值列表  
    	String uploadfilenewpath = null;
    	//获取文件扩展名
		String ExtensionName = null;
    	Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
        try {
        	//获取文件名称
    		String filename = uploadfile.getOriginalFilename();
    		//获取文件扩展名
    		ExtensionName = ExcelUtil.getExtensionName(filename);

    		if(ExtensionName.equalsIgnoreCase("xls")){  
    			//获取读取excel文件的输入流
        		InputStream ins = uploadfile.getInputStream();
    			valueMap=readExcel2003MapMs(ins);  
	        }else if(ExtensionName.equalsIgnoreCase("xlsx")) {//EXCEL大文件解析方式需要将文件先上传到服务器  
	        	uploadfilenewpath = ParamUtil.paramMap.get("UPLOAD_FILE_NEWPATH");
	        	if(uploadfilenewpath.endsWith("/")||uploadfilenewpath.endsWith("\\")){
	        		uploadfilenewpath = uploadfilenewpath+filename;
	        	}else{
	        		uploadfilenewpath = uploadfilenewpath+"/"+filename;
	        	}
	        	//判断文件是否已存在，如果已存在，先删除再上传；如果不存在，直接上传
	        	File file = new File(uploadfilenewpath);
	        	if(file.exists()){
	        		file.delete();
	        		uploadfile.transferTo(file);
	        	}else{
	        		uploadfile.transferTo(file);
	        	}
	        	OPCPackage p = OPCPackage.open(uploadfilenewpath, PackageAccess.READ);
	        	ExcelXlsxCovertCSVReaderUtil xlsxu = new ExcelXlsxCovertCSVReaderUtil(p, System.out,
	        			"", 5);  
	        	valueMap = xlsxu.processAll();
	            p.close();  
	        }
    		return valueMap;
		} catch (Exception e) {
			
			try{
				if(ExtensionName.equalsIgnoreCase("xls")){
					//获取读取excel文件的输入流
	    			valueMap=readExcel2003MapMs(uploadfilenewpath);  
				}else{
					//获取读取excel文件的输入流
//	        		InputStream ins = uploadfile.getInputStream();
	    			valueMap=readExcel2007MapMs(uploadfilenewpath);  
				}
				return valueMap;
			}catch(Exception e1){
				e1.printStackTrace();
				return null;
			}
			
		}
    }
    
    /**
     * 解析2007Excel多个sheet页,文件过大内存溢出
	 * @param ins
	 * @return
	 * @List<Map>
	 */
	public static Map<String,List<Map>> readExcel2007(InputStream ins) {

		Map<String,List<Map>> valueMap = new HashMap<String,List<Map>>();
		XSSFWorkbook xwb = null;
		try {
			xwb = new XSSFWorkbook(ins);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<Map> valueList = new ArrayList<Map>();
			//获取sheet页
			XSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			Map<Integer,String> keys = new HashMap<Integer, String>();
			String sheetName = sheet.getSheetName();
			int cells=0;
			XSSFRow row;
			// 遍历行­（第1行  标题行) 
            XSSFRow firstRow = sheet.getRow(0);
            if(firstRow != null){
            	//获取所有列数
            	cells = firstRow.getPhysicalNumberOfCells();
                // 遍历列  
                for (int j = 0; j < cells; j++) {  
                    // 获取到列的值­  
                    try {  
                        XSSFCell cell = firstRow.getCell(j);  
                        String cellValue = cell.getStringCellValue();  
                        keys.put(j,cellValue);                        
                    } catch (Exception e) {  
                        e.printStackTrace();      
                    }  
                } 
            }
            //获取其他行数据
            for (int k = 1; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    Map<String, Object> val = new HashMap<String, Object>();  
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {  
                        XSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            } 
                            
                            val.put(keys.get(j), cellValue);  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            valueMap.put(sheetName, valueList);
		}
		return valueMap;
	}

	/**
	 * 解析2003Excel多个sheet页
	 * @param ins
	 * @return
	 * @List<Map>
	 */
	public static Map<String,List<Map>> readExcel2003(InputStream ins) {


		Map<String,List<Map>> valueMap = new HashMap<String,List<Map>>();
		HSSFWorkbook xwb = null;
		try {
			xwb = new HSSFWorkbook(ins);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<Map> valueList = new ArrayList<Map>();
			//获取sheet页
			HSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			Map<Integer,String> keys = new HashMap<Integer, String>();
			String sheetName = sheet.getSheetName();
			int cells=0;
			HSSFRow row;
			// 遍历行­（第1行  标题行) 
            HSSFRow firstRow = sheet.getRow(0);
            if(firstRow != null){
            	//获取所有列数
            	cells = firstRow.getPhysicalNumberOfCells();
                // 遍历列  
                for (int j = 0; j < cells; j++) {  
                    // 获取到列的值­  
                    try {  
                        HSSFCell cell = firstRow.getCell(j);  
                        String cellValue = cell.getStringCellValue();  
                        keys.put(j,cellValue);                        
                    } catch (Exception e) {  
                        e.printStackTrace();      
                    }  
                } 
            }
            //获取其他行数据
            for (int k = 1; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    Map<String, Object> val = new HashMap<String, Object>();  
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {  
                        HSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            }  
                            val.put(keys.get(j), cellValue);  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            valueMap.put(sheetName, valueList);
		}
		logger.info(valueMap);
		return valueMap;
	}
	/**
	 * Map格式读取
	 * @param ins
	 * @return
	 */
	public static Map<String,List<String[]>> readExcel2003MapMs(InputStream ins) {


		Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
		HSSFWorkbook xwb = null;
		try {
			xwb = new HSSFWorkbook(ins);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<String[]> valueList = new ArrayList<String[]>();
			//获取sheet页
			HSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			String[] keys = null;
			String sheetName = sheet.getSheetName();
			int cells=0;
			HSSFRow row;
			// 遍历行­（第1行  标题行) 
//            HSSFRow firstRow = sheet.getRow(0);
//            if(firstRow != null){
//            	//获取所有列数
//            	cells = firstRow.getPhysicalNumberOfCells();
//            	keys = new String[cells];
//                // 遍历列  
//                for (int j = 0; j < cells; j++) {  
//                    // 获取到列的值­  
//                    try {  
//                        HSSFCell cell = firstRow.getCell(j);  
//                        String cellValue = cell.getStringCellValue();  
//                        keys[cells] = cellValue;                        
//                    } catch (Exception e) {  
//                        e.printStackTrace();      
//                    }  
//                } 
//            }
			String[] val = null;
            //获取其他行数据
            for (int k = 0; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    if(row.getLastCellNum()>10){
                    	val = new String[row.getLastCellNum()];
                    }else{
                    	val = new String[10];
                    }
                      
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) { 
                        HSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            }  
                            val[j] = cellValue;  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            valueMap.put(sheetName, valueList);
		}
		return valueMap;
	}
	/**
	 * Map格式读取
	 * @param ins
	 * @return
	 */
	public static Map<String,List<String[]>> readExcel2003Map(InputStream ins) {


		Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
		HSSFWorkbook xwb = null;
		try {
			xwb = new HSSFWorkbook(ins);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<String[]> valueList = new ArrayList<String[]>();
			//获取sheet页
			HSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			String[] keys = null;
			String sheetName = sheet.getSheetName();
			int cells=0;
			HSSFRow row;
			// 遍历行­（第1行  标题行) 
//            HSSFRow firstRow = sheet.getRow(0);
//            if(firstRow != null){
//            	//获取所有列数
//            	cells = firstRow.getPhysicalNumberOfCells();
//            	keys = new String[cells];
//                // 遍历列  
//                for (int j = 0; j < cells; j++) {  
//                    // 获取到列的值­  
//                    try {  
//                        HSSFCell cell = firstRow.getCell(j);  
//                        String cellValue = cell.getStringCellValue();  
//                        keys[cells] = cellValue;                        
//                    } catch (Exception e) {  
//                        e.printStackTrace();      
//                    }  
//                } 
//            }
            //获取其他行数据
            for (int k = 0; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    String[] val = new String[row.getLastCellNum()];  
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) { 
                        HSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            }  
                            val[j] = cellValue;  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            valueMap.put(sheetName, valueList);
		}
		System.out.println(valueMap);
		return valueMap;
	}
	/**
	 * Map格式读取
	 * @param ins
	 * @return
	 */
	public static Map<String,List<String[]>> readExcel2003MapMs(String uploadfilenewpath) {


		Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
		FileInputStream fis =null;
		HSSFWorkbook xwb = null;
		System.out.println(uploadfilenewpath);
		try {
			fis = new FileInputStream(uploadfilenewpath);
			xwb = new HSSFWorkbook(fis);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<String[]> valueList = new ArrayList<String[]>();
			//获取sheet页
			HSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			String[] keys = null;
			String sheetName = sheet.getSheetName();
			int cells=0;
			HSSFRow row;
			// 遍历行­（第1行  标题行) 
//            HSSFRow firstRow = sheet.getRow(0);
//            if(firstRow != null){
//            	//获取所有列数
//            	cells = firstRow.getPhysicalNumberOfCells();
//            	keys = new String[cells];
//                // 遍历列  
//                for (int j = 0; j < cells; j++) {  
//                    // 获取到列的值­  
//                    try {  
//                        HSSFCell cell = firstRow.getCell(j);  
//                        String cellValue = cell.getStringCellValue();  
//                        keys[cells] = cellValue;                        
//                    } catch (Exception e) {  
//                        e.printStackTrace();      
//                    }  
//                } 
//            }
			String[] val = null;
            //获取其他行数据
            for (int k = 0; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    if(row.getLastCellNum()>10){
                    	val = new String[row.getLastCellNum()];
                    }else{
                    	val = new String[10];
                    }
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) { 
                        HSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            }  
                            val[j] = cellValue;  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            valueMap.put(sheetName, valueList);
		}
		System.out.println(valueMap);
		return valueMap;
	}
	/**
	 * Map格式读取
	 * @param ins
	 * @return
	 */
	public static Map<String,List<String[]>> readExcel2003Map(String uploadfilenewpath) {


		Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
		FileInputStream fis =null;
		HSSFWorkbook xwb = null;
		try {
			fis =new FileInputStream(uploadfilenewpath);
			xwb = new HSSFWorkbook(fis);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<String[]> valueList = new ArrayList<String[]>();
			//获取sheet页
			HSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			String[] keys = null;
			String sheetName = sheet.getSheetName();
			int cells=0;
			HSSFRow row;
			// 遍历行­（第1行  标题行) 
//            HSSFRow firstRow = sheet.getRow(0);
//            if(firstRow != null){
//            	//获取所有列数
//            	cells = firstRow.getPhysicalNumberOfCells();
//            	keys = new String[cells];
//                // 遍历列  
//                for (int j = 0; j < cells; j++) {  
//                    // 获取到列的值­  
//                    try {  
//                        HSSFCell cell = firstRow.getCell(j);  
//                        String cellValue = cell.getStringCellValue();  
//                        keys[cells] = cellValue;                        
//                    } catch (Exception e) {  
//                        e.printStackTrace();      
//                    }  
//                } 
//            }
            //获取其他行数据
            for (int k = 0; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    String[] val = new String[row.getLastCellNum()];  
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) { 
                        HSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            }  
                            val[j] = cellValue;  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            valueMap.put(sheetName, valueList);
		}
		System.out.println(valueMap);
		return valueMap;
	}
	/**
	 * 
	 * @param ins
	 * @return
	 */
	public static Map<String,List<String[]>> readExcel2007MapMs(String uploadfilenewpath) {

		Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
		FileInputStream fis =null;  
		XSSFWorkbook xwb = null;
		
		try {
			fis =new FileInputStream(uploadfilenewpath);
			xwb = new XSSFWorkbook(fis);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<String[]> valueList = new ArrayList<String[]>();
			//获取sheet页
			XSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			Map<Integer,String> keys = new HashMap<Integer, String>();
			String sheetName = sheet.getSheetName();
			int cells=0;
			XSSFRow row;
			// 遍历行­（第1行  标题行) 
            XSSFRow firstRow = sheet.getRow(0);
//            if(firstRow != null){
//            	//获取所有列数
//            	cells = firstRow.getPhysicalNumberOfCells();
//                // 遍历列  
//                for (int j = 0; j < cells; j++) {  
//                    // 获取到列的值­  
//                    try {  
//                        XSSFCell cell = firstRow.getCell(j);  
//                        String cellValue = cell.getStringCellValue();  
//                        keys.put(j,cellValue);                        
//                    } catch (Exception e) {  
//                        e.printStackTrace();      
//                    }  
//                } 
//            }
            String[] val = null;
            //获取其他行数据
            for (int k = 0; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    if(row.getLastCellNum()>10){
                    	val = new String[row.getLastCellNum()];
                    }else{
                    	val = new String[10];
                    }
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {  
                        XSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            } 
                            
                            val[j] = cellValue;  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            valueMap.put(sheetName, valueList);
		}
		return valueMap;
	}
	/**
	 * 
	 * @param ins
	 * @return
	 */
	public static Map<String,List<String[]>> readExcel2007Map(String uploadfilenewpath) {

		Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
		FileInputStream fis =null;  
		XSSFWorkbook xwb = null;
		
		try {
			fis =new FileInputStream(uploadfilenewpath);
			xwb = new XSSFWorkbook(fis);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<String[]> valueList = new ArrayList<String[]>();
			//获取sheet页
			XSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			Map<Integer,String> keys = new HashMap<Integer, String>();
			String sheetName = sheet.getSheetName();
			int cells=0;
			XSSFRow row;
			// 遍历行­（第1行  标题行) 
            XSSFRow firstRow = sheet.getRow(0);
//            if(firstRow != null){
//            	//获取所有列数
//            	cells = firstRow.getPhysicalNumberOfCells();
//                // 遍历列  
//                for (int j = 0; j < cells; j++) {  
//                    // 获取到列的值­  
//                    try {  
//                        XSSFCell cell = firstRow.getCell(j);  
//                        String cellValue = cell.getStringCellValue();  
//                        keys.put(j,cellValue);                        
//                    } catch (Exception e) {  
//                        e.printStackTrace();      
//                    }  
//                } 
//            }
            //获取其他行数据
            for (int k = 0; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    String[] val = new String[row.getLastCellNum()];  
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {  
                        XSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            } 
                            
                            val[j] = cellValue;  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            valueMap.put(sheetName, valueList);
		}
		return valueMap;
	}
	/** 
     * 读取97-2003格式 
     * @param filePath 文件路径 
     * @throws java.io.IOException 
     */    
    public static List<Map> readExcel2003(String filePath) throws IOException{  
        //返回结果集  
        List<Map> valueList=new ArrayList<Map>();  
        FileInputStream fis=null;  
        try {  
            fis=new FileInputStream(filePath);  
            HSSFWorkbook wookbook = new HSSFWorkbook(fis);  // 创建对Excel工作簿文件的引用  
            HSSFSheet sheet = wookbook.getSheetAt(0);   // 在Excel文档中，第一张工作表的缺省索引是0  
            int rows = sheet.getPhysicalNumberOfRows(); // 获取到Excel文件中的所有行数­  
            Map<Integer,String> keys=new HashMap<Integer, String>();  
            int cells=0; 
            
            // 遍历行­（第1行  表头） 准备Map里的key  
            HSSFRow firstRow = sheet.getRow(0);  
            if (firstRow != null) {  
                // 获取到Excel文件中的所有的列  
                cells = firstRow.getPhysicalNumberOfCells();  
                // 遍历列  
                for (int j = 0; j < cells; j++) {  
                    // 获取到列的值­  
                    try {  
                        HSSFCell cell = firstRow.getCell(j);  
                        String cellValue = getCellValue(cell);  
                        keys.put(j,cellValue);                        
                    } catch (Exception e) {  
                        e.printStackTrace();      
                    }  
                }  
            }  
            // 遍历行­（从第二行开始）  
            for (int i = 0; i < rows; i++) {  
                // 读取左上端单元格(从第二行开始)  
                HSSFRow row = sheet.getRow(i);  
                // 行不为空  
                if (row != null) {  
                    //准备当前行 所储存值的map  
                    Map<String, Object> val=new HashMap<String, Object>();  
                      
                    boolean isValidRow = false;  
                      
                    // 遍历列  
                    for (int j = 0; j < cells; j++) {  
                        // 获取到列的值­  
                        try {  
                            HSSFCell cell = row.getCell(j);  
                            String cellValue = getCellValue(cell);  
                            val.put(keys.get(j),cellValue);   
                            if(!isValidRow && cellValue!=null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        } catch (Exception e) {  
                            e.printStackTrace();          
                        }  
                    }  
                    //第I行所有的列数据读取完毕，放入valuelist  
                    if(isValidRow){  
                        valueList.add(val);  
                    }  
                }  
            }  
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
        return valueList;  
    }
	
    /** 
     * 读取2007-2013格式 
     * @param filePath 文件路径 
     * @return 
     * @throws java.io.IOException 
     */   
    public static List<Map> readExcel2007(String filePath) throws IOException{  
        List<Map> valueList=new ArrayList<Map>();  
        FileInputStream fis =null;  
        try {  
            fis =new FileInputStream(filePath);  
            XSSFWorkbook xwb = new XSSFWorkbook(fis);   // 构造 XSSFWorkbook 对象，strPath 传入文件路径  
            XSSFSheet sheet = xwb.getSheetAt(0);            // 读取第一张表格内容  
            // 定义 row、cell  
            XSSFRow row;  
            // 循环输出表格中的第一行内容   表头  
            Map<Integer, String> keys=new HashMap<Integer, String>();  
            row = sheet.getRow(0);  
            if(row !=null){  
            	for (int j = row.getFirstCellNum(); j <=row.getLastCellNum(); j++) {
                    // 通过 row.getCell(j).toString() 获取单元格内容，  
                    if(row.getCell(j)!=null){  
                        if(!row.getCell(j).toString().isEmpty()){  
                            keys.put(j, row.getCell(j).toString());  
                        }  
                    }else{  
                        keys.put(j, "K-R1C"+j+"E");  
                    }  
                }  
            }  
            // 循环输出表格中的从第二行开始内容  
            for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                row = sheet.getRow(i);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    Map<String, Object> val = new HashMap<String, Object>();  
                    for (int j = row.getFirstCellNum(); j <= row.getLastCellNum(); j++) {  
                        XSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            }  
                            val.put(keys.get(j), cellValue);  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val);  
                    }  
                }  
            }  
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
  
        return valueList;  
    }
    
    /** 
     * 文件操作 获取文件扩展名 
     *  
     * @Author: sunny 
     * @param filename 
     *            文件名称包含扩展名 
     * @return 
     */  
    public static String getExtensionName(String filename) {  
        if ((filename != null) && (filename.length() > 0)) {  
            int dot = filename.lastIndexOf('.');  
            if ((dot > -1) && (dot < (filename.length() - 1))) {  
                return filename.substring(dot + 1);  
            }  
        }  
        return filename;  
    }
    
    /** -----------上传文件,工具方法--------- */  
    private static final int BUFFER_SIZE = 2 * 1024;  
  
    /** 
     *  
     * @param src 
     *            源文件 
     * @param dst 
     *            目标位置 
     */  
    private static void copy(File src, File dst) {  
        InputStream in = null;  
        OutputStream out = null;  
        try {  
            in = new BufferedInputStream(new FileInputStream(src), BUFFER_SIZE);  
            out = new BufferedOutputStream(new FileOutputStream(dst),  
                    BUFFER_SIZE);  
            byte[] buffer = new byte[BUFFER_SIZE];  
            int len = 0;  
            while ((len = in.read(buffer)) > 0) {  
                out.write(buffer, 0, len);  
            }  
        } catch (Exception e) {  
            e.printStackTrace();  
        } finally {  
            if (null != in) {  
                try {  
                    in.close();  
                } catch (IOException e) {  
                    e.printStackTrace();  
                }  
            }  
            if (null != out) {  
                try {  
                    out.close();  
                } catch (IOException e) {  
                    e.printStackTrace();  
                }  
            }  
        }  
    }
    
    /** 
     * 上传copy文件方法(for MultipartFile) 
     * @param savePath 在linux上要保存完整路径 
     * @param newname 新的文件名称， 采用系统时间做文件名防止中文报错的问题 
     * @throws Exception 
     */  
    public static void copy(MultipartFile file,String savePath,String newname) throws Exception {  
        try {  
            File targetFile = new File(savePath,newname);  
            if (!targetFile.exists()) {  
                //判断文件夹是否存在，不存在就创建  
                targetFile.mkdirs();  
            }  
  
            file.transferTo(targetFile);  
        } catch (Exception e) {  
            e.printStackTrace();  
        }  
  
    }  
      
    private static String getCellValue(HSSFCell cell) {  
        String cellValue=null;  
        if (cell == null)  
            return null;  
        switch (cell.getCellType()) {  
            case HSSFCell.CELL_TYPE_NUMERIC:  
                if(HSSFDateUtil.isCellDateFormatted(cell)){  
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");  
                    cellValue=sdf.format(HSSFDateUtil.getJavaDate(cell.getNumericCellValue()));  
                    break;  
                }  
                cellValue=String.valueOf(cell.getNumericCellValue()); 
                break;  
            case HSSFCell.CELL_TYPE_STRING:           
                cellValue=String.valueOf(cell.getStringCellValue());  
                break;  
            case HSSFCell.CELL_TYPE_FORMULA:  
                cellValue=String.valueOf(cell.getCellFormula());  
                break;  
            case HSSFCell.CELL_TYPE_BLANK:  
                cellValue=null;  
                break;  
            case HSSFCell.CELL_TYPE_BOOLEAN:  
                cellValue=String.valueOf(cell.getBooleanCellValue());  
                break;  
            case HSSFCell.CELL_TYPE_ERROR:  
                cellValue=String.valueOf(cell.getErrorCellValue());  
                break;  
        }  
        if(cellValue!=null&&cellValue.trim().length()<=0){  
            cellValue=null;  
        }  
        return cellValue;  
    }  
    
    /**
     * liyang
     * @param cell
     * @return
     */
    private static String getCellValueB(HSSFCell cell) {  
    	String form = "#.0";
        DecimalFormat df = new DecimalFormat("#.000000");  
        DecimalFormat dfd = null;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");  
        String cellValue=null;  
        if (cell == null)  
            return null;  
        switch (cell.getCellType()) {  
            case HSSFCell.CELL_TYPE_NUMERIC:  
                if(HSSFDateUtil.isCellDateFormatted(cell)){  
                    cellValue=sdf.format(HSSFDateUtil.getJavaDate(cell.getNumericCellValue()));  
                    break;  
                }  
                cellValue=String.valueOf(cell.getNumericCellValue()); 
                if(cellValue.indexOf("E")>0){
                	cellValue = df.format(cell.getNumericCellValue()).replaceAll("0+?$", "");//去掉后面无用的零
                }
                if(StringUtils.isNotEmpty(cellValue)&&(cellValue.endsWith(".")||cellValue.endsWith(".0")||cellValue.endsWith(".00")||cellValue.endsWith(".000")||cellValue.endsWith(".0000")||cellValue.endsWith(".00000")||cellValue.endsWith(".000000"))){
                	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                }
                if(cellValue.indexOf(".")>0&&!cellValue.endsWith(".0")&&!cellValue.endsWith(".00")&&!cellValue.endsWith(".000")&&!cellValue.endsWith(".0000")&&!cellValue.endsWith(".00000")&&!cellValue.endsWith(".000000")){
                	int position = cellValue.length() - cellValue.indexOf(".") - 1;
                	for(int i=1;i<position;i++){
                		form = form + "0";
                	}
                	dfd = new DecimalFormat(form);
            		cellValue = dfd.format(cell.getNumericCellValue());
                }
                break;  
            case HSSFCell.CELL_TYPE_STRING:
                cellValue=String.valueOf(cell.getStringCellValue());  
                break;  
            case HSSFCell.CELL_TYPE_FORMULA:  
                cellValue=String.valueOf(cell.getCellFormula());  
                break;  
            case HSSFCell.CELL_TYPE_BLANK:  
                cellValue=null;  
                break;  
            case HSSFCell.CELL_TYPE_BOOLEAN:  
                cellValue=String.valueOf(cell.getBooleanCellValue());  
                break;  
            case HSSFCell.CELL_TYPE_ERROR:  
                cellValue=String.valueOf(cell.getErrorCellValue());  
                break;  
        }  
//        if(cellValue!=null&&cellValue.trim().length()<=0){  
//            cellValue=null;  
//        }  
        return cellValue;  
    }  
    /**
     * liyang
     * @param cell
     * @return
     */
    private static String getCellValueB(XSSFCell cell) { 
    	String form = "#.0";
        DecimalFormat df = new DecimalFormat("#.000000");  
        DecimalFormat dfd = null;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String cellValue=null;  
        if (cell == null)  
            return null;  
        switch (cell.getCellType()) {  
            case XSSFCell.CELL_TYPE_NUMERIC:  
                if(HSSFDateUtil.isCellDateFormatted(cell)){ 
                    cellValue=sdf.format(HSSFDateUtil.getJavaDate(cell.getNumericCellValue()));  
                    break;  
                }
                cellValue=String.valueOf(cell.getNumericCellValue()); 
                if(cellValue.indexOf("E")>0){
                	cellValue = df.format(cell.getNumericCellValue()).replaceAll("0+?$", "");//去掉后面无用的零
                }
                if(StringUtils.isNotEmpty(cellValue)&&(cellValue.endsWith(".")||cellValue.endsWith(".0")||cellValue.endsWith(".00")||cellValue.endsWith(".000")||cellValue.endsWith(".0000")||cellValue.endsWith(".00000")||cellValue.endsWith(".000000"))){
                	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                }
                if(cellValue.indexOf(".")>0&&!cellValue.endsWith(".0")&&!cellValue.endsWith(".00")&&!cellValue.endsWith(".000")&&!cellValue.endsWith(".0000")&&!cellValue.endsWith(".00000")&&!cellValue.endsWith(".000000")){
                	int position = cellValue.length() - cellValue.indexOf(".") - 1;
                	for(int i=1;i<position;i++){
                		form = form + "0";
                	}
                	dfd = new DecimalFormat(form);
            		cellValue = dfd.format(cell.getNumericCellValue());
                }
                break;  
            case XSSFCell.CELL_TYPE_STRING:           
                cellValue=String.valueOf(cell.getStringCellValue());  
                break;  
            case XSSFCell.CELL_TYPE_FORMULA:  
                cellValue=String.valueOf(cell.getCellFormula());  
                break;  
            case XSSFCell.CELL_TYPE_BLANK:  
                cellValue=null;  
                break;  
            case XSSFCell.CELL_TYPE_BOOLEAN:  
                cellValue=String.valueOf(cell.getBooleanCellValue());  
                break;  
            case XSSFCell.CELL_TYPE_ERROR:  
                cellValue=String.valueOf(cell.getErrorCellValue());  
                break;  
        }  
        return cellValue;  
    }
    
    /** 
     * 读取97-2003格式 
     * @param filePath 文件路径 
     * @param sheetSize sheet页数
     * @throws java.io.IOException 
     */  
    @SuppressWarnings("rawtypes")  
    public static List<Map> readExcel2003(String filePath,int sheetSize) throws IOException{  
        //返回结果集  
        List<Map> valueList=new ArrayList<Map>();  
        FileInputStream fis=null;  
        try {  
            fis=new FileInputStream(filePath);  
            HSSFWorkbook wookbook = new HSSFWorkbook(fis);  // 创建对Excel工作簿文件的引用  
            HSSFSheet sheet = wookbook.getSheetAt(sheetSize);   // 在Excel文档中，第一张工作表的缺省索引是0  
            int rows = sheet.getPhysicalNumberOfRows(); // 获取到Excel文件中的所有行数­  
            Map<Integer,String> keys=new HashMap<Integer, String>();  
            int cells=0;  
            // 遍历行­（第1行  表头） 准备Map里的key  
            HSSFRow firstRow = sheet.getRow(0);  
            if (firstRow != null) {  
                // 获取到Excel文件中的所有的列  
                cells = firstRow.getPhysicalNumberOfCells();  //获取第一行不为空的列个数
                // 遍历列  
                for (int j = 0; j < cells; j++) {  
                    // 获取到列的值­  
                    try {  
                        HSSFCell cell = firstRow.getCell(j);  
                        String cellValue = getCellValue(cell);  
                        keys.put(j,cellValue);                        
                    } catch (Exception e) {  
                        e.printStackTrace();      
                    }  
                }  
            }  
            // 遍历行­（从第二行开始）  
            for (int i = 0; i < rows; i++) {  
                // 读取左上端单元格(从第二行开始)  
                HSSFRow row = sheet.getRow(i);  
                // 行不为空  
                if (row != null) {  
                    //准备当前行 所储存值的map  
                	Map<String, Object> val=new HashMap<String, Object>();  
                      
                    boolean isValidRow = false;  
                      
                    // 遍历列  
                    for (int j = 0; j < cells; j++) {  
                        // 获取到列的值­  
                        try {  
                            HSSFCell cell = row.getCell(j);  
                            String cellValue = getCellValue(cell);  
                            val.put(keys.get(j),cellValue);   
                            if(!isValidRow && cellValue!=null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        } catch (Exception e) {  
                            e.printStackTrace();          
                        }  
                    }  
                    //第I行所有的列数据读取完毕，放入valuelist  
                    if(isValidRow){  
                        valueList.add(val);  
                    }  
                }  
            }  
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
        return valueList;  
    }  
    /** 
     * 读取97-2003格式 
     * 获取列数
     * @param filePath 文件路径 
     * @param sheetSize sheet页数
     * @throws java.io.IOException 
     */  
 
    public static String readExcel2003NumS(String filePath,String fileName,int sheetSize,String DATAEXPORT_DELIMITER) throws IOException{  
        //返回结果集  
        StringBuilder value = new StringBuilder();
        String values = null;
        FileInputStream fis=null;  
        try {  
            fis=new FileInputStream(filePath+fileName);  
            HSSFWorkbook wookbook = new HSSFWorkbook(fis);  // 创建对Excel工作簿文件的引用  
            HSSFSheet sheet = wookbook.getSheetAt(sheetSize);   // 在Excel文档中，第一张工作表的缺省索引是0  
//            value = sheet.getPhysicalNumberOfRows(); // 获取到Excel文件中的所有行数­  
            int valuel = sheet.getRow(0).getLastCellNum();  // 获取到Excel文件中第一行的最后一个不为空的列数­  
            if(valuel>0){
            	for(int i=0;i<valuel;i++){
            		value.append("Numer").append(i).append(DATAEXPORT_DELIMITER);
            	}
            }else{
            	return values;
            }
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
        if(value.length()>=1){
        	values = value.toString().substring(0, value.length()-DATAEXPORT_DELIMITER.length());
        }
        return values;  
    } 
    /** 
     * liyang
     * 读取97-2003格式 
     * @param filePath 文件路径 
     * @param sheetSize sheet页数
     * @param columnsList 列名String集合
     * @throws java.io.IOException 
     */   
    public static Iterator readExcel2003it(String filePath,int sheetSize,String[] columnsList) throws IOException{  
        //返回结果集  
        List<Map> valueList=new ArrayList<Map>();  
        FileInputStream fis=null;  
        try {  
            fis=new FileInputStream(filePath);  
            HSSFWorkbook wookbook = new HSSFWorkbook(fis);  // 创建对Excel工作簿文件的引用  
            HSSFSheet sheet = wookbook.getSheetAt(sheetSize);   // 在Excel文档中，第一张工作表的缺省索引是0  
            int rows = sheet.getPhysicalNumberOfRows(); // 获取到Excel文件中的所有行数­  
            Map<Integer,String> keys=new HashMap<Integer, String>();  
            int cells=0;  

            if(columnsList.length>0){
            	cells = columnsList.length;
            }
            for(int j=0;j<cells;j++){
            	try {  
            		keys.put(j,(String)columnsList[j]);                        
            	} catch (Exception e) {  
            		e.printStackTrace();      
            	} 
            }
            for (int i = 0; i < rows; i++) {  
                // 读取左上端单元格(从第二行开始)  
                HSSFRow row = sheet.getRow(i);  
                // 行不为空  
                if (row != null) {  
                    //准备当前行 所储存值的map  
                	Map<String, Object> val=new HashMap<String, Object>();  
                      
                    boolean isValidRow = false;  
                      
                    // 遍历列  
                    for (int j = 0; j < cells; j++) {  
                        // 获取到列的值­  
                        try {  
                            HSSFCell cell = row.getCell(j);  
                            String cellValue = getCellValueB(cell);  
                            val.put(keys.get(j),cellValue);   
                            if(!isValidRow && cellValue!=null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        } catch (Exception e) {  
                            e.printStackTrace();          
                        }  
                    }  
                    //第I行所有的列数据读取完毕，放入valuelist  
                    if(isValidRow){  
                        valueList.add(val);  
                    }  
                }  
            }  
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
        return valueList.iterator();  
    }  
    /** 
     * liyang
     * 读取97-2003格式 
     * @param filePath 文件路径 
     * @param sheetSize sheet页数
     * @param columnsList 列名List
     * @throws java.io.IOException 
     */   
    public static Iterator readExcel2003it(String filePath,int sheetSize,List columnsList) throws IOException{  
        //返回结果集  
        List<Map> valueList=new ArrayList<Map>();  
        FileInputStream fis=null;  
        try {  
            fis=new FileInputStream(filePath);  
            HSSFWorkbook wookbook = new HSSFWorkbook(fis);  // 创建对Excel工作簿文件的引用  
            HSSFSheet sheet = wookbook.getSheetAt(sheetSize);   // 在Excel文档中，第一张工作表的缺省索引是0  
            int rows = sheet.getPhysicalNumberOfRows(); // 获取到Excel文件中的所有行数­  
            Map<Integer,String> keys=new HashMap<Integer, String>();  
            int cells=0;  
            
            if(columnsList.size()>0){
            	cells = columnsList.size();
            }
            for(int j=0;j<cells;j++){
            	try {  
            		keys.put(j,(String)columnsList.get(j));                        
            	} catch (Exception e) {  
            		e.printStackTrace();      
            	} 
            }
            for (int i = 0; i < rows; i++) {  
                // 读取左上端单元格(从第二行开始)  
                HSSFRow row = sheet.getRow(i);  
                // 行不为空  
                if (row != null) {  
                    //准备当前行 所储存值的map  
                	Map<String, Object> val=new HashMap<String, Object>();  
                      
                    boolean isValidRow = false;  
                      
                    // 遍历列  
                    for (int j = 0; j < cells; j++) {  
                        // 获取到列的值­  
                        try {  
                            HSSFCell cell = row.getCell(j);  
                            String cellValue = getCellValueB(cell);  
                            val.put(keys.get(j),cellValue);   
                            if(!isValidRow && cellValue!=null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        } catch (Exception e) {  
                            e.printStackTrace();          
                        }  
                    }  
                    //第I行所有的列数据读取完毕，放入valuelist  
                    if(isValidRow){  
                        valueList.add(val);  
                    }  
                }  
            }  
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
        return valueList.iterator();  
    }  
    /** 
     * 读取2007-2013格式 
     * @param filePath 文件路径 
     * @param sheetSize sheet页数
     * @return 
     * @throws java.io.IOException 
     */  
    @SuppressWarnings("rawtypes")  
    public static List<Map> readExcel2007(String filePath,int sheetSize) throws IOException{  
        List<Map> valueList=new ArrayList<Map>();  
        FileInputStream fis =null;  
        try {  
            fis =new FileInputStream(filePath);  
            XSSFWorkbook xwb = new XSSFWorkbook(fis);   // 构造 XSSFWorkbook 对象，strPath 传入文件路径  
            XSSFSheet sheet = xwb.getSheetAt(sheetSize);            // 读取第一章表格内容  
            // 定义 row、cell  
            XSSFRow row;  
            // 循环输出表格中的第一行内容   表头  
            Map<Integer, String> keys=new HashMap<Integer, String>();  
            row = sheet.getRow(0);  
            if(row !=null){  

            	for (int j = row.getFirstCellNum(); j <=row.getLastCellNum(); j++) {
                    // 通过 row.getCell(j).toString() 获取单元格内容，  
                    if(row.getCell(j)!=null){  
                        if(!row.getCell(j).toString().isEmpty()){  
                            keys.put(j, row.getCell(j).toString());  
                        }  
                    }else{  
                        keys.put(j, "K-R1C"+j+"E");  
                    }  
                }  
            }  
            // 循环输出表格中的从第二行开始内容  
//            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getPhysicalNumberOfRows(); i++) {  
            for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                row = sheet.getRow(i);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    Map<String, Object> val = new HashMap<String, Object>();  
                    for (int j = row.getFirstCellNum(); j <= row.getLastCellNum(); j++) {  
                        XSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
//                            if(cellValue!=null&&cellValue.trim().length()<=0){  
//                                cellValue=null;  
//                            }  
                            val.put(keys.get(j), cellValue);  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val);  
                    }  
                }  
            }  
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
  
        return valueList;  
    }  
    /** 
     * 读取2007-2013格式
     * 获取列数 
     * @param filePath 文件路径 
     * @param sheetSize sheet页数
     * @return valuel
     * @throws java.io.IOException 
     */   
    public static String readExcel2007NumS(String filePath,String fileName,int sheetSize,String DATAEXPORT_DELIMITER) throws IOException{  
    	StringBuilder value=new StringBuilder(); 
    	String values = null;
    	int valuel = 0;
        FileInputStream fis =null;  
        try {  
            fis =new FileInputStream(filePath+fileName);  
            XSSFWorkbook xwb = new XSSFWorkbook(fis);   // 构造 XSSFWorkbook 对象，strPath 传入文件路径  
            XSSFSheet sheet = xwb.getSheetAt(sheetSize);            // 读取第一章表格内容  
            // 定义 row、cell  
            XSSFRow row; 
            valuel = sheet.getRow(0).getLastCellNum();//获取第一行最后一个不为空的列数
//            valuel = sheet.getRow(0).getPhysicalNumberOfCells();
            if(valuel>0){
            	for(int i=0;i<valuel;i++){
            		value.append("Numer").append(i).append(DATAEXPORT_DELIMITER);
            	}
            }else{
            	return values;
            }
              
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
        if(value.length()>=1){
        	values = value.toString().substring(0, value.length()-DATAEXPORT_DELIMITER.length());
        }
        return values;  
    } 
    /** 
     * liyang
     * 读取2007-2013格式 
     * @param filePath 文件路径 
     * @param sheetSize sheet页数
     * @param columnsList 列名String集合
     * @return 
     * @throws java.io.IOException 
     */   
    public static Iterator readExcel2007it(String filePath,int sheetSize,String[] columnsList) throws IOException{  
        List<Map> valueList=new ArrayList<Map>();
        FileInputStream fis =null;  
        try {  
            fis =new FileInputStream(filePath);  
            XSSFWorkbook xwb = new XSSFWorkbook(fis);   // 构造 XSSFWorkbook 对象，strPath 传入文件路径  
            XSSFSheet sheet = xwb.getSheetAt(sheetSize);            // 读取第一章表格内容  
            // 定义 row、cell  
            XSSFRow row;  
            // 循环输出表格中的第一行内容   表头  
            Map<Integer, String> keys=new HashMap<Integer, String>();  
            int cells = 0;
            if(columnsList.length>0){
            	cells = columnsList.length;
            }
            for(int j=0;j<cells;j++){
            	keys.put(j, columnsList[j]);  
            }
            for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                row = sheet.getRow(i);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    Map<String, Object> val = new HashMap<String, Object>();  
                    for (int j = 0; j < cells; j++) {
                        XSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            cellValue = getCellValueB(cell);  
                             
                            val.put(keys.get(j), cellValue);  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val);  
                    }  
                }  
            }  
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
  
        return valueList.iterator();  
    }  
    /** 
     * liyang
     * 读取2007-2013格式 
     * @param filePath 文件路径 
     * @param sheetSize sheet页数
     * @param columnsList 列名List
     * @return 
     * @throws java.io.IOException 
     */   
    public static Iterator readExcel2007it(String filePath,int sheetSize,List columnsList) throws IOException{  
        List<Map> valueList=new ArrayList<Map>();
        FileInputStream fis =null;  
        try {  
            fis =new FileInputStream(filePath);  
            XSSFWorkbook xwb = new XSSFWorkbook(fis);   // 构造 XSSFWorkbook 对象，strPath 传入文件路径  
            XSSFSheet sheet = xwb.getSheetAt(sheetSize);            // 读取第一章表格内容  
            // 定义 row、cell  
            XSSFRow row;  
            // 循环输出表格中的第一行内容   表头  
            Map<Integer, String> keys=new HashMap<Integer, String>();  
//            row = sheet.getRow(0); 
            int cells = 0;  
            if(columnsList.size()>0){
            	cells = columnsList.size();
            }
            for(int j=0;j<cells;j++){
            	keys.put(j, (String)columnsList.get(j));  
            }
            // 循环输出表格中的从第二行开始内容  
//            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getPhysicalNumberOfRows(); i++) {  
//            DecimalFormat formatter = new DecimalFormat("########");
            for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                row = sheet.getRow(i);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    Map<String, Object> val = new HashMap<String, Object>();  
                    for (int j = 0; j < cells; j++) {
                        XSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            cellValue = getCellValueB(cell);  
                            val.put(keys.get(j), cellValue);  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val);  
                    }  
                }  
            }  
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
  
        return valueList.iterator();  
    }  
    /**
     * 获取列名
     * @param fileHeader
     * @param sourceFilePath
     * @param strFileCharacter
     * @param fileSeparator
     * @param fileSuffix
     * @return
     * @throws Exception
     */
    public static String getFristMapByFileExcelToName(String fileHeader,String sourceFilePath,String strFileCharacter,
    		String fileSeparator,String fileSuffix)throws Exception{
    	Map<String,String> fristMap = null;
		StringBuffer colss = new StringBuffer();
		if(fileHeader.equalsIgnoreCase("Y")){//Y:有头文件 N:无头文件有列名 T:无头文件无列名
			fristMap = FileUtils.getFristMapByFile(sourceFilePath+".header",strFileCharacter,fileSeparator);
			for (Map.Entry<String,String> entry : fristMap.entrySet()) {  
				colss.append(entry.getValue()).append(fileSeparator);
			}
		}else if(fileHeader.equalsIgnoreCase("N")){
			if(".xls".equalsIgnoreCase(fileSuffix)||".XLS".equalsIgnoreCase(fileSuffix)){
				fristMap = getFristMapByFileExcelToName2003(sourceFilePath,strFileCharacter,fileSeparator,fileSuffix);
				for (Map.Entry<String,String> entry : fristMap.entrySet()) {     
					colss.append(entry.getValue()).append(fileSeparator); 
				}
			}else if(".xlsx".equalsIgnoreCase(fileSuffix)||".XLSX".equalsIgnoreCase(fileSuffix)){
				fristMap = getFristMapByFileExcelToName2007A(sourceFilePath,strFileCharacter,fileSeparator,fileSuffix);
				for (Map.Entry<String,String> entry : fristMap.entrySet()) {     
					colss.append(entry.getValue()).append(fileSeparator);
				}
			}else {
				fristMap = FileUtils.getFristMapByFile(sourceFilePath,strFileCharacter,fileSeparator);
				for (Map.Entry<String,String> entry : fristMap.entrySet()) {  
					//	 logger.info(">>>entry.getKey()>>>"+entry.getKey());
					colss.append(entry.getValue()).append(fileSeparator);
				}  
			}
		}else{
			if(".xls".equalsIgnoreCase(fileSuffix)||".XLS".equalsIgnoreCase(fileSuffix)){
				fristMap = getFristMapByFileExcelToName2003(sourceFilePath,strFileCharacter,fileSeparator,fileSuffix);
				for (Map.Entry<String,String> entry : fristMap.entrySet()) {     
					colss.append(entry.getKey()).append(fileSeparator); 
				}
			}else if(".xlsx".equalsIgnoreCase(fileSuffix)||".XLSX".equalsIgnoreCase(fileSuffix)){
				fristMap = getFristMapByFileExcelToName2007B(sourceFilePath,strFileCharacter,fileSeparator,fileSuffix);
				for (Map.Entry<String,String> entry : fristMap.entrySet()) {     
					colss.append(entry.getKey()).append(fileSeparator);
				}
			}else {
				fristMap = FileUtils.getFristMapByFile(sourceFilePath,strFileCharacter,fileSeparator);
				for (Map.Entry<String,String> entry : fristMap.entrySet()) {  
					//	 logger.info(">>>entry.getKey()>>>"+entry.getKey());
					colss.append(entry.getKey()).append(fileSeparator);
				}  
			}
		}
		if(null !=colss && colss.length()>=1){
			colss.setLength(colss.length()-1);
		}
		return colss.toString();
    }
    
    public static String getFristSheetName(String sourceFilePath,String fileSuffix)throws Exception{
    	String sheetName = null;
    	if(".xls".equalsIgnoreCase(fileSuffix)||".XLS".equalsIgnoreCase(fileSuffix)){
    		FileInputStream fi=null;
    		fi = new FileInputStream(sourceFilePath);
    		HSSFWorkbook wookbook = new HSSFWorkbook(fi);  // 创建对Excel工作簿文件的引用  
    		HSSFSheet sheet = wookbook.getSheetAt(0);   // 在Excel文档中，第一张工作表的缺省索引是0  
    		
    		sheetName = sheet.getSheetName();
		}else if(".xlsx".equalsIgnoreCase(fileSuffix)||".XLSX".equalsIgnoreCase(fileSuffix)){
			Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
	    	OPCPackage p = OPCPackage.open(sourceFilePath, PackageAccess.READ);
        	ExcelXlsxCovertCSVReaderUtil xlsxu = new ExcelXlsxCovertCSVReaderUtil(p, System.out,
        			"", 0);  
        	valueMap = xlsxu.processAll();
            p.close();  
            Set<String> keySet = valueMap.keySet();
            if(keySet.toArray()!=null){
            	sheetName = (String)(keySet.toArray())[0];
            }else{
            	sheetName = "Sheet1";
            }
            
		}else {
			
		}
		return sheetName;
    }
    
	/**
	 * 获取EXCEL第一行数据转为列名2003
	 * @param filePath 文件路径
	 * @param strFileCharacter字符集
	 * @param splitTag分割符号
	 * @return
	 * @throws Exception
	 */
	public static Map<String,String> getFristMapByFileExcelToName2003(String filePath,String strFileCharacter
			,String splitTag,String fileSuffix)throws Exception{
//		InputStreamReader is =null;
		FileInputStream fi=null;
//		Map<Integer,String> keys=new HashMap<Integer, String>(); 
		Map colsMap = new LinkedHashMap();
		try {
			fi = new FileInputStream(filePath);
//			is = new InputStreamReader(fi,strFileCharacter);
			
			HSSFWorkbook wookbook = new HSSFWorkbook(fi);  // 创建对Excel工作簿文件的引用  
		    HSSFSheet sheet = wookbook.getSheetAt(0);   // 在Excel文档中，第一张工作表的缺省索引是0  
		    int cells=0;  
		    // 遍历行­（第1行  表头） 准备Map里的key  
		    HSSFRow firstRow = sheet.getRow(0);  
		    if (firstRow != null) {  
		    	// 获取到Excel文件中的所有的列  
		        cells = firstRow.getPhysicalNumberOfCells();  
		        // 遍历列  
		        for (int j = 0; j < cells; j++) {  
			        // 获取到列的值­  
				    HSSFCell cell = firstRow.getCell(j);  
				    String cellValue = getCellValue(cell);  
				    colsMap.put("NAME"+(j+1),cellValue); 
		        }
		    }
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new FileNotFoundException();
		}catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new UnsupportedEncodingException();
		}catch (IOException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new IOException();
		}finally{
			fi.close();
			fi = null;
		}
			   
		return colsMap;
	}
	/**
	 * 获取EXCEL第一行数据转为列名2007
	 * @param filePath 文件路径
	 * @param strFileCharacter字符集
	 * @param splitTag分割符号
	 * @return
	 * @throws Exception
	 */
	public static Map<String,String> getFristMapByFileExcelToName2007(String filePath,String strFileCharacter
			,String splitTag,String fileSuffix)throws Exception{
		FileInputStream fi=null;
		Map<Integer,String> keys=new HashMap<Integer, String>(); 
		Map colsMap = new LinkedHashMap();
		try {
			fi = new FileInputStream(filePath);
	        XSSFWorkbook xwb = new XSSFWorkbook(fi);   // 构造 XSSFWorkbook 对象，strPath 传入文件路径  
	        XSSFSheet sheet = xwb.getSheetAt(0);            // 读取第一张表格内容  
	        // 定义 row、cell  
	        XSSFRow row;  
	        row = sheet.getRow(0);  
	        if(row !=null){  
	            for (int j = row.getFirstCellNum(); j <=row.getLastCellNum(); j++) {
	            	// 通过 row.getCell(j).toString() 获取单元格内容，  
	            	if(row.getCell(j)!=null){  
	            		if(!row.getCell(j).toString().isEmpty()){  
	            			colsMap.put("NAME"+(j+1), row.getCell(j).toString());  
	                    }  
	                }
//	            	else{  
//	                	colsMap.put("NAME"+j, "K-R1C"+j+"E");  
//	                }  
	            }  
	        }
			
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new FileNotFoundException();
		}catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new UnsupportedEncodingException();
		}catch (IOException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new IOException();
		}finally{
			fi.close();
			fi = null;
		}
			   
		return colsMap;
	}
	/**
	 * 获取EXCEL第一行数据转为列名2007
	 * @param filePath 文件路径
	 * @param strFileCharacter字符集
	 * @param splitTag分割符号
	 * @return
	 * @throws Exception
	 */
	public static Map<String,String> getFristMapByFileExcelToName2007A(String filePath,String strFileCharacter
			,String splitTag,String fileSuffix)throws Exception{
		
		Map colsMap = new LinkedHashMap();
		int sheetrown = 0;
		try {
	        ExcelXlsxReaderUtil reader = new ExcelXlsxReaderUtil();
	    	sheetrown = reader.process(filePath, 1);//首行非空列的列数
	    	if(sheetrown<=0){
	    		String error = "首行获取列名信息为null";
    			logger.error("ExcelUtils.getFristMapByFileExcelToName2007A方法读取EXCEL文件首行列数异常信息==："+error);
    			return null;
	    	}
	    	List<String[]> stringList = null;
			String[]  colStringFirst = null;//EXCEL首行数据 即列名数据
			
	    	stringList = readExcel2007FirstSheet(filePath,sheetrown);  //读取EXCEL所有行数据
			int firstColumnIndex = 0;//开始列数
			int lastColumnIndex = sheetrown;//结束列数
	    	if(stringList!=null){
	    		colStringFirst = stringList.get(0);
	    		if(colStringFirst!=null&&!"".equals(colStringFirst)){
		    		String firstvalue;//首行列名的值
		    		for (int m = firstColumnIndex; m < lastColumnIndex; m++) {
						firstvalue = colStringFirst[m];//获取表头的值
						try {
							colsMap.put("NAME"+(m+1), firstvalue);
						} catch (Exception e) {//如果出错.放入空值
							colsMap.put("NAME"+(m+1), "");
							logger.error("ExcelUtil.readExcel2007N方法读取EXCEL文件单元格异常信息==："+e);
						}
					}
	    		}else{
	    			String error = "首行获取列名信息为null";
	    			logger.error("ExcelUtil.readExcel2007N方法读取EXCEL文件异常信息==："+error);
	    		}
	    	}
			
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new FileNotFoundException();
		}catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new UnsupportedEncodingException();
		}catch (IOException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new IOException();
		}  
		return colsMap;
	}
	/**
	 * 获取EXCEL第一行数据列数转为列名
	 * @param filePath 文件路径
	 * @param strFileCharacter字符集
	 * @param splitTag分割符号
	 * @return
	 * @throws Exception
	 */
	public static Map<String,String> getFristMapByFileExcelToName2007B(String filePath,String strFileCharacter
			,String splitTag,String fileSuffix)throws Exception{
		
		Map colsMap = new LinkedHashMap();
		int sheetrown = 0;
		try {
	        ExcelXlsxReaderUtil reader = new ExcelXlsxReaderUtil();
	    	sheetrown = reader.process(filePath, 1);//首行非空列的列数
	    	if(sheetrown<=0){
	    		String error = "首行获取列名信息为null";
    			logger.error("ExcelUtils.getFristMapByFileExcelToName2007A方法读取EXCEL文件首行列数异常信息==："+error);
    			return null;
	    	}
	    	
			int firstColumnIndex = 0;//开始列数
			int lastColumnIndex = sheetrown;//结束列数
	    	
			for (int m = firstColumnIndex; m < lastColumnIndex; m++) {
				colsMap.put("name"+(m+1), "name"+(m+1));
			}
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new FileNotFoundException();
		}catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new UnsupportedEncodingException();
		}catch (IOException e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：："+e.getMessage());
			throw new IOException();
		}  
		return colsMap;
	}
	/**
	 * 有头文件读取.xls后缀文件
	 * @param filePath
	 * @param fileFrontLength
	 * @param strFileCharacter
	 * @param fileHeader
	 * @param fileSuffix
	 * @param splitTag
	 * @return
	 */
	//
	public static List<Map> readExcel2003Y(String filePath, long fileFrontLength,
			String strFileCharacter, String fileHeader,String fileSuffix,String splitTag) {
		InputStream is=null;
		try { 
			List<Map> list=new ArrayList<Map>();//定义一个装载数据的集合
			is = new FileInputStream(filePath);
			
			//获取文件头信息
			Map colMap = FileUtils.getFristMapByFile(filePath+".header",strFileCharacter,splitTag);
			if(colMap==null){
	    		String error = "读取头文件列名信息错误，请检查头文件首行数据";
    			logger.error("ExcelUtil.readExcel2003Y方法异常信息==："+error);
    			return null;
	    	}
			
			HSSFWorkbook workbook = new HSSFWorkbook(is);
			
			//读取excel文件信息
			Sheet sheet=workbook.getSheetAt(0);
			//获取第一行和最后一行的索引
			int firstRowIndex=sheet.getFirstRowNum();
			int lastRowIndex=sheet.getLastRowNum();
			if(lastRowIndex<fileFrontLength){//表的行数量小于要读取的数量
				fileFrontLength=lastRowIndex;
			}
			//读取数据行
			Map map = null;
			Row row = null;
			int firstColumnIndex;
			int lastColumnIndex;
			String value = null;
			for(int i=firstRowIndex;i<fileFrontLength;i++){
				map=new LinkedHashMap();
				row=sheet.getRow(i);//当前行
				if(row==null){
					continue;
				}
				firstColumnIndex = row.getFirstCellNum();//首列
				lastColumnIndex = row.getLastCellNum();//尾列
				for (int j = firstColumnIndex; j < lastColumnIndex; j++) {
					try {
						value=getCellValue(row.getCell(j),true);//当前单元格的值
						if(colMap.get("NAME"+(j+1))==null){//获取表头的值
							break;
						}
						map.put(colMap.get("NAME"+(j+1)), value);
					} catch (Exception e) {//如果出错.放入空值
						map.put(colMap.get("NAME"+(j+1)), "");
					}
				}
				list.add(map);
			}
			return list;
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("ExcelUtil.readExcel2003Y方法读取EXCEL文件异常信息==："+e.toString());
		}finally{
			try {
				is.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return null;
	}
	/**
	 * 无头文件有列名读取.xls后缀文件
	 * @param filePath
	 * @param fileFrontLength
	 * @param strFileCharacter
	 * @param fileHeader
	 * @param fileSuffix
	 * @param splitTag
	 * @return
	 */
	public static List<Map> readExcel2003N(String filePath, long fileFrontLength,
			String strFileCharacter, String fileHeader,String fileSuffix,String splitTag) {
		InputStream is = null;
		try { 
			List<Map> list=new ArrayList<Map>();//定义一个装载数据的集合
			is = new FileInputStream(filePath);
			HSSFWorkbook workbook = new HSSFWorkbook(is);
			
			//读取excel文件信息
			Sheet sheet = workbook.getSheetAt(0);
			//获取第一行和最后一行的索引
			int firstRowIndex=sheet.getFirstRowNum();
			int lastRowIndex=sheet.getLastRowNum();
			// 读取首行 即,表头
			Map firstMap=new LinkedHashMap();
            Row firstRow = sheet.getRow(firstRowIndex);
            for (int i = firstRow.getFirstCellNum(); i < firstRow.getLastCellNum(); i++) {
                Cell cell = firstRow.getCell(i);
                String cellValue = getCellValue(cell, true);
                firstMap.put("NAME"+i, cellValue);//将表头放到一个map中
            }
			if(lastRowIndex<fileFrontLength){//表的行数量小于要读取的数量
				fileFrontLength=lastRowIndex;
			}
			//读取数据行
			Map map = null;
			Row row = null;
			int firstColumnIndex;
			int lastColumnIndex;
			String value = null;
			for(int i=firstRowIndex;i<=fileFrontLength;i++){
				map=new LinkedHashMap();
			//	logger.info(">>>i==:"+i);
				row=sheet.getRow(i);//当前行
				
				if(row==null || i==0){
					continue;
				}
				firstColumnIndex = row.getFirstCellNum();//首列
				lastColumnIndex = row.getLastCellNum();//尾列
				for (int j = firstColumnIndex; j < lastColumnIndex; j++) {
					try {
						value=getCellValue(row.getCell(j),true);//当前单元格的值
						
					//	value=value.replace("&","&amp;").replace(">","&gt;").replace("<","&lt;").replace("'","&apos;").replace("\"","&quot;");
					//	logger.info("NAME"+j+"==:"+value);
						map.put(firstMap.get("NAME"+j),value );
					} catch (Exception e) {
						map.put(firstMap.get("NAME"+j), "");
					}
				}
				list.add(map);
			}
			return list;
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("ExcelUtil.readExcel2003N方法读取EXCEL文件异常信息==："+e.toString());
		}finally{
			try {
				is.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return null;
	}
	/**
	 * 无头文件无列名读取.xls后缀文件
	 * @param filePath
	 * @param fileFrontLength
	 * @param strFileCharacter
	 * @param fileHeader
	 * @param fileSuffix
	 * @param splitTag
	 * @return
	 */
	public static List<Map> readExcel2003T(String filePath, long fileFrontLength,
			String strFileCharacter, String fileHeader,String fileSuffix,String splitTag) {
		InputStream is = null;
		try { 
			List<Map> list=new ArrayList<Map>();//定义一个装载数据的集合
			is = new FileInputStream(filePath);
			Sheet sheet=null;
			HSSFWorkbook workbook = new HSSFWorkbook(is);
			
			//读取excel文件信息
			sheet=workbook.getSheetAt(0);
			//获取第一行和最后一行的索引
			int firstRowIndex=sheet.getFirstRowNum();
			int lastRowIndex=sheet.getLastRowNum();
			if(lastRowIndex<fileFrontLength){//表的行数量小于要读取的数量
				fileFrontLength=lastRowIndex;
			}
			Row row=sheet.getRow(firstRowIndex);//第一行
			int firstColumnIndex = row.getFirstCellNum();//第一行的首列
			int lastColumnIndex = row.getLastCellNum();//第一行的尾列
			//读取数据行
			Map map = null;
			Row currentRow = null;
			String value = null;
			for(int i=firstRowIndex;i<fileFrontLength;i++){
				map=new LinkedHashMap();
				currentRow=sheet.getRow(i);//当前行
				if(currentRow==null){
					continue;
				}
				for (int j = firstColumnIndex; j < lastColumnIndex; j++) {
					try {
						String currentValue=getCellValue(currentRow.getCell(j),true);//当前单元格的值
						map.put("NAME"+(j+1), currentValue);
					} catch (Exception e) {//如果报错,放入空值
						map.put("NAME"+(j+1), "");
					}
				}
				list.add(map);
			}
			return list;
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("ExcelUtil.readExcel2003T方法读取EXCEL文件异常信息==："+e.toString());
		}finally{
			try {
				is.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return null;
	}
	
	/**
	 * 有头文件读取.xlsx后缀文件
	 * @param filePath
	 * @param fileFrontLength
	 * @param strFileCharacter
	 * @param fileHeader
	 * @param fileSuffix
	 * @param splitTag
	 * @return
	 */
	public static List<Map> readExcel2007Y(String filePath, long fileFrontLength,
			String strFileCharacter, String fileHeader,String fileSuffix,String splitTag) {
		//获取文件头信息
		List<Map> mapList=new ArrayList<Map>();//定义一个装载数据的集合
		try{
			Map  colMap = FileUtils.getExcelColNamMapByFile(filePath+".header",strFileCharacter,splitTag);
			if(colMap==null){
	    		String error = "读取头文件列名信息错误，请检查头文件首行数据";
    			logger.error("ExcelUtil.readExcel2007Y方法异常信息==："+error);
    			return null;
	    	}
			int colMapl = colMap.size();
			List<String[]> stringList = stringList = readExcel2007FirstSheet(filePath,colMapl);
			if(stringList!=null){
				int lastRowIndex=stringList.size();
				if(lastRowIndex<fileFrontLength){//表的行数量小于要读取的数量
					fileFrontLength=lastRowIndex;
				}
				//读取数据行
				Map map = null;
				String[] rowStr = null;
//				int firstColumnIndex;
//				int lastColumnIndex;
				String value = null;
				for(int i=0;i<fileFrontLength;i++){
					map=new LinkedHashMap();
					rowStr=stringList.get(i);//当前行
					if(rowStr==null){
						continue;
					}
//					firstColumnIndex = 0;//首列
//					lastColumnIndex = colMapl;//尾列
					for (int j = 0; j < colMapl; j++) {
						try {
//							value=getCellValue(row.getCell(j),true);//当前单元格的值
							value = rowStr[j];
							if(colMap.get("NAME"+(j+1))==null){//获取表头的值
								break;
							}
							map.put(colMap.get("NAME"+(j+1)), value);
						} catch (Exception e) {//如果出错.放入空值
							map.put(colMap.get("NAME"+(j+1)), "");
							logger.error("ExcelUtil.readExcel2007Y方法读取EXCEL文件单元格异常信息==："+e);
						}
					}
					mapList.add(map);
				}
			}else{
    			String error = "首行获取列名信息为null";
    			logger.error("ExcelUtils.readExcel2007N方法读取EXCEL文件异常信息==："+error);
    			return null;
    		}
			
		}catch(Exception e){
			e.printStackTrace();
			logger.error("ExcelUtil.readExcel2007Y方法读取EXCEL文件异常信息==："+e.toString());
			return null;
		}
		return mapList;
	}
	
	
	/**
	 * 无头文件有列名读取.xlsx后缀文件
	 * 根据首行非空列数确定读取列数
	 * @param filePath
	 * @param fileFrontLength
	 * @param strFileCharacter
	 * @param fileHeader
	 * @param fileSuffix
	 * @param splitTag
	 * @return
	 */
	public static List<Map> readExcel2007N(String filePath, long fileFrontLength,
			String strFileCharacter, String fileHeader,String fileSuffix,String splitTag) {
		
		int sheetrown = 0;
		try{
			ExcelXlsxReaderUtil reader = new ExcelXlsxReaderUtil();
	    	sheetrown = reader.process(filePath, 1);//首行非空列的列数
	    	if(sheetrown<=0){
	    		String error = "首行获取列名信息为null";
    			logger.error("ExcelUtil.readExcel2007N方法读取EXCEL文件首行列数异常信息==："+error);
    			return null;
	    	}
	    	List<Map> mapList=new ArrayList<Map>();//定义一个装载数据的集合
	    	List<String[]> stringList = null;
			String[]  colStringFirst = null;//EXCEL首行数据 即列名数据
			String[]  colString = null;//EXCEL其他行
	    	
	    	
//	    	stringList = readerExcelXlsx(filePath,"Shee", sheetrown);  //读取EXCEL所有行数据
	    	
            stringList = readExcel2007FirstSheet(filePath,sheetrown);
//	    	int firstRowIndex = 1;//开始行数
			
//			int firstColumnIndex;//开始列数
//			int lastColumnIndex;//结束列数
	    	if(stringList!=null ){
	    		colStringFirst = stringList.get(0);
	    		int lastRowIndex = stringList.size();//结束行数=EXCEL所有行数
	    		if(colStringFirst!=null&&!"".equals(colStringFirst)){
	    			//读取数据行
					Map map = null;
		    		if(lastRowIndex<fileFrontLength){//表的行数量小于要读取的数量
						fileFrontLength=lastRowIndex;
					}
		    		
//		    		int colStringl = colStringFirst.length;
		    		String value;//单元格的值
		    		String firstvalue;//首行列名的值
		    		for(int j=1;j<fileFrontLength;j++){
//		    			firstColumnIndex = 0;//首列
//						lastColumnIndex = sheetrown;//尾列
						colString = stringList.get(j);
						map=new LinkedHashMap();
						for (int m = 0; m < sheetrown; m++) {
							firstvalue = colStringFirst[m];//获取表头的值
							if(firstvalue==null||"".equals(firstvalue)||"".equals(firstvalue.trim())){
								String error = "首行获取列名信息中包含空或空格";
								logger.error("ExcelUtils.readExcel2007T方法读取EXCEL文件首行列数异常信息==："+error);
								return null;
							}
							try {
//								value=getCellValue(row.getCell(j),true);//当前单元格的值
								value = colString[m];
								map.put(firstvalue, value);
							} catch (Exception e) {//如果出错.放入空值
								map.put(firstvalue, "");
								logger.error("ExcelUtils.readExcel2007N方法读取EXCEL文件单元格异常信息==："+e);
							}
						}
						mapList.add(map);
		    		}
	    		}else{
	    			String error = "首行获取列名信息为null";
	    			logger.error("ExcelUtils.readExcel2007N方法读取EXCEL文件异常信息==："+error);
	    			return null;
	    		}
	    	}else{
	    		logger.error("ExcelUtil.readExcel2007N方法读取EXCEL文件内容为空");
				return null;
	    	}
			return mapList;
		}catch(Exception e){
			e.printStackTrace();
			logger.error("ExcelUtils.readExcel2007N方法读取EXCEL文件异常信息==："+e.toString());
			return null;
		}
	}
	
	/**
	 * 无头文件无列名读取.xlsx后缀文件
	 * @param filePath
	 * @param fileFrontLength
	 * @param strFileCharacter
	 * @param fileHeader
	 * @param fileSuffix
	 * @param splitTag
	 * @return
	 */
	public static List<Map> readExcel2007T(String filePath, long fileFrontLength,
			String strFileCharacter, String fileHeader,String fileSuffix,String splitTag) {
		
		int sheetrown = 0;
		try{
			ExcelXlsxReaderUtil reader = new ExcelXlsxReaderUtil();
	    	sheetrown = reader.process(filePath, 1);//首行非空列的列数
	    	if(sheetrown<=0){
	    		String error = "首行获取列名信息为null";
				logger.error("ExcelUtil.readExcel2007T方法读取EXCEL文件首行列数异常信息==："+error);
				return null;
	    	}
	    	List<Map> mapList=new ArrayList<Map>();//定义一个装载数据的集合
	    	List<String[]> stringList = null;
			String[]  colString = null;//EXCEL其他行
			stringList = readExcel2007FirstSheet(filePath,sheetrown);//读取EXCEL所有行数据
	    	if(stringList!=null ){
	    		int lastRowIndex = stringList.size();//EXCEL所有行数
	    		//读取数据行
				Map map = null;
				
	    		if(lastRowIndex<fileFrontLength){//1.表的行数量小于要读取的数量；
					fileFrontLength=lastRowIndex;
				}
	    		String value;//当前单元格的值
	    		for(int j=0;j<fileFrontLength;j++){
//	    			firstColumnIndex = 0;//首列
//					lastColumnIndex = sheetrown;//尾列
					colString = stringList.get(j);
					map=new LinkedHashMap();
					for (int m = 0; m < sheetrown; m++) {
						try {
//							value=getCellValue(row.getCell(j),true);//当前单元格的值
							value = colString[m];
							//列名随机设置
							map.put("name"+(m+1), value);
						} catch (Exception e) {//如果出错.放入空值
							map.put("name"+(m+1), "");
							logger.error("ExcelUtil.readExcel2007T方法读取EXCEL文件单元格异常信息==："+e);
						}
					}
					mapList.add(map);
	    		}
	    	}else{
	    		logger.error("ExcelUtil.readExcel2007T方法读取EXCEL文件内容为空");
				return null;
	    	}
			return mapList;
		}catch(Exception e){
			e.printStackTrace();
			logger.error("ExcelUtil.readExcel2007T方法读取EXCEL文件异常信息==："+e.toString());
			return null;
		}
	}
	
	/**
	 * 读取.xlsx后缀文件所有数据
	 * @param filePath
	 * @param fileFrontLength
	 * @param strFileCharacter
	 * @param fileHeader
	 * @param fileSuffix
	 * @param splitTag
	 * @return
	 */
	public static List<String[]> readExcel2007FirstSheet(String filePath,int sheetrown) {
		
		try{
	    	List<String[]> stringList = null;
	    	
	    	Map<String,List<String[]>> valueMap = new HashMap<String,List<String[]>>();
	    	OPCPackage p = OPCPackage.open(filePath, PackageAccess.READ);
        	ExcelXlsxCovertCSVReaderUtil xlsxu = new ExcelXlsxCovertCSVReaderUtil(p, System.out,
        			"", sheetrown);  
        	valueMap = xlsxu.processAll();
            p.close();  
            
            Set<String> keySet = valueMap.keySet();
            stringList = valueMap.get((String)(keySet.toArray())[0]);
            return stringList;
		}catch(Exception e){
			e.printStackTrace();
			logger.error("ExcelUtil.readExcel2007All方法读取EXCEL文件异常信息==："+e.toString());
			return null;
		}
	}
	
	
	/**
	 * 读取.xlsx后缀文件一个sheet数据
	 * @author liujj
	 * @param filePath
	 * @param fileFrontLength
	 * @param strFileCharacter
	 * @param fileHeader
	 * @param fileSuffix
	 * @param splitTag
	 * @return
	 * @date 2017-6-21 下午10:11:58
	 */
	public static List<String[]> readExcel2007Onesheet(String filePath,String sheetName,int sheetColn) {
		try{
			ExcelXlsxReaderUtil reader = new ExcelXlsxReaderUtil();
	    	List<String[]> stringList = new ArrayList();
	    	OPCPackage p = OPCPackage.open(filePath, PackageAccess.READ);  
	        ExcelXlsxCovertCSVReaderUtil xlsx2csv = new ExcelXlsxCovertCSVReaderUtil(p, System.out,  
	                sheetName, sheetColn);  
	        List<String[]> list = xlsx2csv.process();  
	        p.close();  
	    	return stringList;
		}catch(Exception e){
			e.printStackTrace();
			logger.error("ExcelUtil.readExcel2007Onesheet方法读取EXCEL文件异常信息==："+e.toString());
			return null;
		}
	}
	
	/**
     * 取单元格的值
     * @param cell 单元格对象
     * @param treatAsStr 为true时，当做文本来取值 (取到的是文本，不会把“1”取成“1.0”)
     * @return
     */
    private static String getCellValue(Cell cell, boolean treatAsStr) {
        if (cell == null) {
            return "";
        }

        if (treatAsStr) {
            // 虽然excel中设置的都是文本，但是数字文本还被读错，如“1”取成“1.0”
            // 加上下面这句，临时把它当做文本来读取
            //cell.setCellType(Cell.CELL_TYPE_STRING);
        }

        if (cell.getCellType() == Cell.CELL_TYPE_BOOLEAN) {
            return String.valueOf(cell.getBooleanCellValue());
        } else if (cell.getCellType() == Cell.CELL_TYPE_NUMERIC) {
        	if(HSSFDateUtil.isCellDateFormatted(cell)){//处理日期时间格式
        		SimpleDateFormat sdf=null;
        		if (cell.getCellStyle().getDataFormat() == HSSFDataFormat  
                        .getBuiltinFormat("h:mm")) {  
                    sdf = new SimpleDateFormat("HH:mm");  
                } else {// 日期  
                    sdf = new SimpleDateFormat("yyyy-MM-dd");  
                }  
                Date date = cell.getDateCellValue();  
                return sdf.format(date);  
            } else if (cell.getCellStyle().getDataFormat() == 58) {  
                // 处理自定义日期格式：m月d日(通过判断单元格的格式id解决，id的值是58)  
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");  
                double value = cell.getNumericCellValue();  
                Date date = DateUtil.getJavaDate(value);  
                return sdf.format(date); 
        	}else{
        		double value = cell.getNumericCellValue();  
                CellStyle style = cell.getCellStyle();  
                DecimalFormat format = new DecimalFormat();  
                String temp = style.getDataFormatString();  
                // 单元格设置成常规  
                if (temp.equals("General")) {  
                    format.applyPattern("#");  
                }  
                return format.format(value);  
        	}
        }else {
            return String.valueOf(cell.getStringCellValue());
        }
    }

	
    /**
	 * 创建表格表头
	 * 
	 * @param tags
	 * @param s
	 */
	private static void createTag(String[] tags, HSSFSheet s) {
		HSSFRow row = s.createRow(0);
		HSSFCell cell = null;
		for (int i = 0; i < tags.length; i++) {
			cell = row.createCell(i);
			cell.setCellValue(tags[i]);
		}
	} 
	/**
	 * 设置表格内容
	 * 
	 * @param res
	 * @param s
	 */
	private static void createValue(java.sql.ResultSet res, HSSFSheet s) {
		try {
			int flag = 1;
			int count = res.getMetaData().getColumnCount();
			HSSFRow row = null;
			HSSFCell cell = null;
			while (res.next()) {
				row = s.createRow(flag);
				for (int i = 1; i <= count; i++) {
					cell = row.createCell(i - 1);
					Object obj = res.getObject(i);
					cell.setCellValue(obj + "");
				}
				flag++;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}

	}
	
	public static List<String> readExcel2003_HT(String filePath) throws IOException{  
	    List<String> rowList=new ArrayList<String>();  
	    FileInputStream fis =null;  
	    try {  
	    	DecimalFormat df = new DecimalFormat("0");
	        fis =new FileInputStream(filePath);  
	        HSSFWorkbook wookbook = new HSSFWorkbook(fis);  // 创建对Excel工作簿文件的引用  
	        for(int s =0;s<wookbook.getNumberOfSheets();s++){
	        	HSSFSheet sheet = wookbook.getSheetAt(s);            // 读取第一章表格内容  
	             // 定义 row、cell  
	        	HSSFRow row;  

	             int cellNo = 3;
	             // 循环输出表格中的从第二行开始内容  
	             String split= "~huarui~";
	             boolean flag = false;
	             for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
	            	 if(flag){
	            		 break;
	            	 }
	                 row = sheet.getRow(i);  
	                 if (row != null) {  
	                     String val = "";  
	                     for (int j = 0; j < cellNo; j++) {  
	                    	 if(flag){
	                    		 break;
	                    	 }
	                    	 HSSFCell cell = row.getCell(j);  
	                         if (cell != null) {  
	                             String cellValue = null;  
	                             if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){  
	                                 if(DateUtil.isCellDateFormatted(cell)){  
	                                     cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
	                                 }  
	                                 else{  
	                                    // cellValue = String.valueOf(cell.getNumericCellValue());
	                                	 cellValue = df.format(cell.getNumericCellValue());  
	                                 }  
	                             }  
	                             else{  
	                                 cellValue = cell.toString();  
	                             }  
	                             if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
	                             	cellValue = cellValue.substring(0,cellValue.indexOf("."));
	                             }
	                             if(j==0&&PubMethod.isEmpty(cellValue)){
	                            	 flag = true;
	                        		 break;
	                             }
	                             if(PubMethod.isEmpty(cellValue))
	                            	 cellValue = "null";
	                             if(j==0)
	                             	val = cellValue;
	                             else
	                             	val +=  split + cellValue;
	                         } else
	                         {
	                        	 val +=  split + "null";
	                         }
	                     }  
	   
	                     // 第I行所有的列数据读取完毕，放入rowList  
	                     if(!flag){
	                    	//System.out.println(val);
	                         rowList.add(val);  
	                     }
	                     
	                 }  
	             }  
	             //System.out.println("sheetSplit :"+s+":"+wookbook.getSheetName(s));
	             //rowList.add("sheetSplit :"+s+":"+wookbook.getSheetName(s));
	        }
	       
	    } catch (IOException e) {  
	        e.printStackTrace();  
	    }finally {  
	        fis.close();  
	    }  

	    return rowList;  
	}  
	
	public static List<String> readExcel2007_HT(String filePath) throws IOException{  
    	
    	String ex = getExtensionName(filePath);
    	if("xls".equalsIgnoreCase(ex)){
    		return readExcel2003_HT(filePath);
    	}
    		
        List<String> rowList=new ArrayList<String>();  
        FileInputStream fis =null;  
        try {  
        	DecimalFormat df = new DecimalFormat("0"); 
            fis =new FileInputStream(filePath);  
            XSSFWorkbook xwb = new XSSFWorkbook(fis);   // 构造 XSSFWorkbook 对象，strPath 传入文件路径  
           
            for(int s =0;s<xwb.getNumberOfSheets();s++){
            	//System.out.println(xwb.getNumberOfSheets());
            	 XSSFSheet sheet = xwb.getSheetAt(s);            // 读取第一章表格内容  
                 // 定义 row、cell  
                 XSSFRow row;  

                 int cellNo = 3;
                 // 循环输出表格中的从第二行开始内容  
                 String split= "~huarui~";
                 boolean flag = false;
                 for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                	// System.out.println( sheet.getFirstRowNum());
                	 if(flag){
                		 break;
                	 }
                     row = sheet.getRow(i);  
                     if (row != null) {  
                         String val = "";  
                         for (int j = 0; j < cellNo; j++) {  
                        	 if(flag){
                        		 break;
                        	 }
                             XSSFCell cell = row.getCell(j); 
                         // System.out.println(cell.getStringCellValue());   
                             if (cell != null) {  
                                 String cellValue = null;  
                                 if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){  
                                     if(DateUtil.isCellDateFormatted(cell)){  
                                         cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                     }  
                                     else{
                                    	  
                                    	 cellValue = df.format(cell.getNumericCellValue());  
                                     }  
                                 }  
                                 else{  
                                     cellValue = cell.toString();  
                                 }  
                                 if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                                 	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                                 }
                                 if(j==0&&PubMethod.isEmpty(cellValue)){
                                	 flag = true;
                            		 break;
                                 }
                                 if(PubMethod.isEmpty(cellValue))
                                	 cellValue = "null";
                                 if(j==0)
                                 	val = cellValue;
                                 else
                                 	val +=  split + cellValue;
                             } else
                             {
                            	 if(j==0){
                            		 
                            		 flag = true;
                            		 break;
                            	 }
                            	 val +=  split + "null";
                             }
                         }  
       
                         // 第I行所有的列数据读取完毕，放入rowList  
                        if(!flag){
                        	//System.out.println(val);
                        	
                        	rowList.add(val);  
                        }
                     }  
                 }  
                 //System.out.println("sheetSplit :"+s+":"+xwb.getSheetName(s));
                 //rowList.add("sheetSplit :"+s+":"+xwb.getSheetName(s));
            }
           
        } catch (IOException e) {  
            e.printStackTrace();  
        }finally {  
            fis.close();  
        }  
  
        return rowList;  
    }

	/**
	 * 以流形式下载Excel文件
	 * 
	 * @param title
	 * @param headers
	 * @param list
	 * @param filename
	 * @param response
	 * @return
	 * @return
	 * @throws Exception
	 */
	public static void exportImage2Excel(String title, Map<Integer, String> headers,List<Map<String, Object>> list, File[] f, String filename,
	        HttpServletResponse response) throws Exception {
	    // 以流形式下载文件
	    ByteArrayOutputStream os = new ByteArrayOutputStream();
	    // 把创建好的workbook以字节流的形式写进缓冲中
	    createImageWorkbook(title, headers, list, f, filename).write(os);
	    // 读取os字节数组
	    InputStream is = new ByteArrayInputStream(os.toByteArray());
	    // 设置response弹出下载框
	    // 清空response
	    response.reset();
	    response.setContentType("application/vnd.ms-excel;charset=utf-8");
	    response.setHeader("Content-Disposition", "attachment;fileName="
	            + new String(filename.getBytes(), "iso-8859-1"));
	    OutputStream toClient = new BufferedOutputStream(
	            response.getOutputStream());
	    BufferedInputStream bis = new BufferedInputStream(is);
	    // 获取缓冲数据
	    byte[] buffer = new byte[bis.available()];
	    int bytesRead;
	    while (-1 != (bytesRead = bis.read(buffer, 0, buffer.length))) {
	        toClient.write(buffer, 0, bytesRead);
	    }
	    toClient.flush();
	    bis.close();
	    toClient.close();
	}
	
	   /**
	 * 根据传进来的文件后缀名创建不同版本的Excel Workbook
	 * 
	 * @param title
	 * @param header
	 * @param list
	 * @param out
	 */
	public static Workbook createImageWorkbook(String title,
	        Map<Integer, String> headers, List<Map<String, Object>> list, File[] f,
	        String filename) {
	    // 判断是03之前还是03之后的版本创建不同的工作簿
	    Workbook workbook = null;
	    if (filename.endsWith(".xls")) {
	        workbook = new HSSFWorkbook();
	    } else if (filename.endsWith(".xlsx")) {
	        workbook = new XSSFWorkbook();
	    }
	
	    // 创建一个sheet页
	    Sheet sheet = workbook.createSheet(title);
	    // 设置表格默认列宽度为15个字节
	    sheet.setDefaultColumnWidth(14);
	
	    // 生成一个样式
	    CellStyle style = workbook.createCellStyle();
	    // 设置标题行样式
	    style.setFillBackgroundColor(HSSFColor.SKY_BLUE.index); // 填充的背景颜色
	    style.setFillPattern(HSSFCellStyle.SOLID_FOREGROUND);// 填充图案
	    style.setBorderBottom(HSSFCellStyle.BORDER_THIN);// 设置边框样式
	    style.setBorderLeft(HSSFCellStyle.BORDER_THIN);// 左边框
	    style.setBorderRight(HSSFCellStyle.BORDER_THIN);// 右边框
	    style.setBorderTop(HSSFCellStyle.BORDER_THIN);// 顶边框
	    style.setAlignment(HSSFCellStyle.ALIGN_CENTER);// 左右居中
	
	    // 生成标题行字体
	    Font font = workbook.createFont();
	    // 设置字体属性
	    font.setColor(HSSFColor.VIOLET.index);// 字体颜色
	    font.setFontHeightInPoints((short) 12);// 字号
	    font.setBoldweight(HSSFFont.BOLDWEIGHT_BOLD);// 加粗
	    // 把字体应用到当前样式中
	    style.setFont(font);
	
	    // 生成并设置数据行样式
	    CellStyle style2 = workbook.createCellStyle();
	    // 设置这些样式
	    style2.setFillForegroundColor(HSSFColor.LIGHT_YELLOW.index);
	    style2.setFillPattern(HSSFCellStyle.SOLID_FOREGROUND);
	    style2.setBorderBottom(HSSFCellStyle.BORDER_THIN);
	    style2.setBorderLeft(HSSFCellStyle.BORDER_THIN);
	    style2.setBorderRight(HSSFCellStyle.BORDER_THIN);
	    style2.setBorderTop(HSSFCellStyle.BORDER_THIN);
	    style2.setAlignment(HSSFCellStyle.ALIGN_CENTER);
	    style2.setVerticalAlignment(HSSFCellStyle.VERTICAL_CENTER);
	
	    // 生成数据行字体
	    Font font2 = workbook.createFont();
	    font2.setBoldweight(HSSFFont.BOLDWEIGHT_NORMAL);
	    // 把字体应用到当前的样式
	    style2.setFont(font2);
	    // 存储键
	    List<String> listKey = new ArrayList<String>();
	    List<String> titleKey = new ArrayList<String>();
	    // 获取键
	    Set<Integer> entryset = headers.keySet();
	    
	    for (Integer entry : entryset) {
	    	titleKey.add(headers.get(entry).split(":")[0]);
	        listKey.add(headers.get(entry).split(":")[1]);
	    }
	    // 填充数据
	    for (int i = 0; i < 20; i++) {
	        // 有多少数据生成多少行
	        Row nextRow = sheet.createRow(i + 1);
	        // 写入数据
	        for (int j = 0; j < listKey.size(); j++) {
	            Cell cell = nextRow.createCell(j);
	            // 设置数据行样式
	            cell.setCellValue(" ");
	        }
	    }
	    try {
			ByteArrayOutputStream bao1 = new ByteArrayOutputStream();   
			ByteArrayOutputStream bao2 = new ByteArrayOutputStream();     
			BufferedImage bi1 = ImageIO.read(f[0]);     
			BufferedImage bi2 = ImageIO.read(f[1]);  
			
			ImageIO.write(bi1, "png", bao1);  
			ImageIO.write(bi2, "png", bao2);  
			  
			//画图的顶级管理器，一个sheet只能获取一个（一定要注意这点）  
			HSSFPatriarch patriarch1 = (HSSFPatriarch) sheet.createDrawingPatriarch();  
			HSSFPatriarch patriarch2 = (HSSFPatriarch) sheet.createDrawingPatriarch();   
			//anchor主要用于设置图片的属性  
			HSSFClientAnchor anchor1 = new HSSFClientAnchor(0, 0, 1023, 100,(short) 0, 0, (short) 5, 8); 
			HSSFClientAnchor anchor2 = new HSSFClientAnchor(0, 0, 1023, 100,(short) 6, 0, (short) 5, 8); 
			anchor1.setAnchorType(3);   
			anchor2.setAnchorType(3);    
			//插入图片    
			patriarch1.createPicture(anchor1, workbook.addPicture(bao1.toByteArray(), HSSFWorkbook.PICTURE_TYPE_PNG)).resize(1);
			patriarch2.createPicture(anchor2, workbook.addPicture(bao2.toByteArray(), HSSFWorkbook.PICTURE_TYPE_PNG)).resize(1);
		} catch (IOException e) {
			e.printStackTrace();
		}  
	    // 创建标题行
	    Row row = sheet.createRow(18);
	    for (int i = 0; i < listKey.size(); i++) {
	        // 创建单元格把表头写进去
	        Cell cell = row.createCell(i);
	        cell.setCellStyle(style);
	        for (Integer entry : entryset) {
				if(entry == i){
					cell.setCellValue(listKey.get(i));
				}
			}
	    }
	    for (int i = 0; i < list.size(); i++) {
	        // 有多少数据生成多少行
	        Row nextRow = sheet.createRow(i + 19);
	        // 写入数据
	        for (int j = 0; j < listKey.size(); j++) {
	        	for (Integer entry : entryset) {
					if(entry == j){
		                Cell cell = nextRow.createCell(j);
		                // 设置数据行样式
		                cell.setCellStyle(style2);
		                cell.setCellValue(list.get(i).get(titleKey.get(j)) == null ? "-" : list.get(i).get(titleKey.get(j)).toString());
					}
				}
	        }
	    }
	    return workbook;
	}
	
    /**
     * 中信解析Excel 2003
     * @param filePath
     * @return
     * @throws IOException
     */
    public static List<String> readExcel2003_ZX(String filePath) throws Exception{  
        List<String> rowList=new ArrayList<String>();  
        FileInputStream fis =null;  
        try {  
        	DecimalFormat df = new DecimalFormat("0");
            fis =new FileInputStream(filePath);  
            HSSFWorkbook wookbook = new HSSFWorkbook(fis);  // 创建对Excel工作簿文件的引用  
            for(int s =0;s<wookbook.getNumberOfSheets();s++){
            	HSSFSheet sheet = wookbook.getSheetAt(s);            // 读取第一章表格内容  
                 // 定义 row、cell  
            	HSSFRow row;  
            	
                int maxCellNo = 0;//sheet列
                for(int m = 0; m <= sheet.getLastRowNum()-1; m++){
                	if(sheet.getRow(m)!=null){
		               	 if(maxCellNo<sheet.getRow(m).getPhysicalNumberOfCells()){
		               		 maxCellNo = sheet.getRow(m).getPhysicalNumberOfCells();
		               	 }
                	}
                }
//                 int cellNo = 2;
//                 if(s!=0)
//                	 cellNo = 7;
                 // 循环输出表格中的从第二行开始内容  
                 String split= "~huarui~";
                 boolean flage = false;
                 for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                	 if(flage){
                		 	break;
                	 }
                     row = sheet.getRow(i);  
                     if (row != null) {  
                         String val = "";  
                         for (int j = 0; j < maxCellNo; j++) { 
                           	 if(flage){
                     		 	break;
                           	 }
                        	 HSSFCell cell = row.getCell(j);  
                             if (cell != null) {  
                                 String cellValue = null;  
                                 if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){  
                                     if(DateUtil.isCellDateFormatted(cell)){  
                                         cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                     }  
                                     else{  
                                        // cellValue = String.valueOf(cell.getNumericCellValue());
                                    	 cellValue = df.format(cell.getNumericCellValue());  
                                     }  
                                 }  
                                 else{  
                                     cellValue = cell.toString();  
                                 }  
                                 if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                                 	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                                 }
                                 if(j==0&&cellValue.contains("说明")&&s>1)
                                	 flage = true;                                 
                                 if(StringUtil.isEmpty(cellValue))
                                	 cellValue = "null";
                                 if(j==0)
                                 	val = cellValue;
                                 else
                                 	val +=  split + cellValue;
                             } else
                             {
                            	 val +=  split + "null";
                             }
                         }  
       
                         // 第I行所有的列数据读取完毕，放入rowList  
                        //System.out.println(val);
                        if(flage==false)
                        rowList.add(val);  
                     }  
                 }  
                 //System.out.println("sheetSplit :"+s+":"+wookbook.getSheetName(s));
                 rowList.add("sheetSplit :"+s+":"+wookbook.getSheetName(s));
            }
           
        } catch (Exception e) {  
            throw e;  
        }finally {  
            fis.close();  
        }  
  
        return rowList;  
    }	
    /**
     * 中信解析Excel 2007
     * @param filePath
     * @return
     * @throws IOException
     */
    public static List<String> readExcel2007_ZX(String filePath) throws Exception{  
    	
    	String ex = getExtensionName(filePath);
    	if("xls".equalsIgnoreCase(ex)){
    		return readExcel2003_ZX(filePath);
    	}
    		
        List<String> rowList=new ArrayList<String>();  
        FileInputStream fis =null;  
        try {  
        	DecimalFormat df = new DecimalFormat("0"); 
            fis =new FileInputStream(filePath);  
            XSSFWorkbook xwb = new XSSFWorkbook(fis);   // 构造 XSSFWorkbook 对象，strPath 传入文件路径  
           
            for(int s =0;s<xwb.getNumberOfSheets();s++){
            	 XSSFSheet sheet = xwb.getSheetAt(s);            // 读取第一章表格内容  
                 // 定义 row、cell  
                 XSSFRow row;  
                 int maxCellNo = 0;//sheet列
                 for(int m = 0; m <= sheet.getLastRowNum()-1; m++){
                 	if(sheet.getRow(m)!=null){
 		               	 if(maxCellNo<sheet.getRow(m).getPhysicalNumberOfCells()){
 		               		 maxCellNo = sheet.getRow(m).getPhysicalNumberOfCells();
 		               	 }
                 	}
                 }
//                 int cellNo = 2;
//                 if(s!=0){
//                	 cellNo = 7;
//                 }
                 // 循环输出表格中的从第二行开始内容  
                 String split= "~huarui~";
                 boolean flage = false;
                 for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                	// System.out.println( sheet.getFirstRowNum());
                	 if(flage){
                		 break;
                	 }
                     row = sheet.getRow(i);  
                     if (row != null) {  
                         String val = "";  
                         for (int j = 0; j < maxCellNo; j++) {  
                        	 if(flage){
                        		 break;
                        	 }
                             XSSFCell cell = row.getCell(j); 
                          //System.out.println(cell.getStringCellValue());   
                             if (cell != null) {  
                                 String cellValue = null;  
                                 if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){  
                                     if(DateUtil.isCellDateFormatted(cell)){  
                                         cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                     }  
                                     else{
                                    	  
                                    	 cellValue = df.format(cell.getNumericCellValue());  
                                     }  
                                 }  
                                 else{  
                                     cellValue = cell.toString();  
                                 }  
                                 if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                                 	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                                 }
                                 if(j==0&&cellValue.contains("说明")&&s>1)
                                	 flage = true;
                                 if(StringUtil.isEmpty(cellValue))
                                	 cellValue = "null";
                                 if(j==0)
                                 	val = cellValue;
                                 else
                                 	val +=  split + cellValue;
                             } else
                             {
                            	 val +=  split + "null";
                             }
                         }  
       
                         // 第I行所有的列数据读取完毕，放入rowList  
                        //System.out.println(val);
                         if(flage==false)
                        rowList.add(val);  
                     }  
                 }  
                 //System.out.println("sheetSplit :"+s+":"+xwb.getSheetName(s));
                 rowList.add("sheetSplit :"+s+":"+xwb.getSheetName(s));
            }
           
        } catch (Exception e) {  
            throw e; 
        }finally {  
            fis.close();  
        }  
  
        return rowList;  
    }  	
    
    
    /**
	 * 解析2003Excel多个sheet页
	 * @param ins
	 * @return
	 * @List<Map>
	 */
	public static Map<String,List<Map>> readExcel2003dsd(InputStream ins) {


		Map<String,List<Map>> valueMap = new LinkedHashMap<String,List<Map>>();
		HSSFWorkbook xwb = null;
		try {
			xwb = new HSSFWorkbook(ins);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<Map> valueList = new ArrayList<Map>();
			//获取sheet页
			HSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			Map<Integer,String> keys = new HashMap<Integer, String>();
			String sheetName = sheet.getSheetName();
			logger.info("sheetName=:"+sheetName);
			
			int cells=0;
			HSSFRow row;
			// 遍历行­（第1行  标题行) 
            HSSFRow firstRow = sheet.getRow(0);
            if(firstRow != null){
            	//获取所有列数
            	cells = firstRow.getPhysicalNumberOfCells();
                // 遍历列  
                for (int j = 0; j < cells; j++) {  
                    // 获取到列的值­  
                    try {  
                        HSSFCell cell = firstRow.getCell(j);  
                        String cellValue = cell.getStringCellValue();  
                        keys.put(j,cellValue);                        
                    } catch (Exception e) {  
                        e.printStackTrace();      
                    }  
                } 
            }
            //获取其他行数据
            for (int k = 1; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    Map<String, Object> val = new HashMap<String, Object>();  
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {  
                        HSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            }  
                            val.put(keys.get(j), cellValue);  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            if(sheetName.indexOf("-")>=1){//导数单sheet页改为  ABC-脱敏平台
                sheetName = sheetName.indexOf("-")>=1?sheetName.split("-")[0]:sheetName;
                valueMap.put(sheetName, valueList);
            }else{
                valueMap.put(sheetName, valueList);
            }


		}
		logger.info(valueMap);
		return valueMap;
	}
    
	 /**
     * 解析excel文件 多个sheet页 有标题行
     * @param uploadfile
     * @return
     * @List<Map>
     */
    public static Map<String,List<Map>> readExceldsd(MultipartFile uploadfile){
        //准备返回值列表  
    	Map<String,List<Map>> valueMap = new HashMap<String,List<Map>>();
        try {
        	//获取文件名称
    		String filename = uploadfile.getOriginalFilename();
    		//获取文件扩展名
    		String ExtensionName = ExcelUtil.getExtensionName(filename);
    		//获取读取excel文件的输入流
    		InputStream ins = uploadfile.getInputStream();
    		if(ExtensionName.equalsIgnoreCase("xls")){  
    			valueMap=readExcel2003dsd(ins);  
	        }else if(ExtensionName.equalsIgnoreCase("xlsx")) {  
	        	valueMap=readExcel2007dsd(ins);  
	        }
    		return valueMap;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
      
    }
    
    /**
     * 解析2007Excel多个sheet页,文件过大内存溢出
	 * @param ins
	 * @return
	 * @List<Map>
	 */
	public static Map<String,List<Map>> readExcel2007dsd(InputStream ins) {

		Map<String,List<Map>> valueMap = new LinkedHashMap<String,List<Map>>();
		XSSFWorkbook xwb = null;
		try {
			xwb = new XSSFWorkbook(ins);
		} catch (Exception e) {
			e.printStackTrace();
		}
		// 获取当前Excel表中所有的sheet
		int sheetNum = xwb.getNumberOfSheets();
		// 循环获取sheet页
		for(int i = 0;i < sheetNum;i++){
			List<Map> valueList = new ArrayList<Map>();
			//获取sheet页
			XSSFSheet sheet = xwb.getSheetAt(i);
			//获取该sheet页的行数
			int rows = sheet.getPhysicalNumberOfRows();
			//封装表头
			Map<Integer,String> keys = new HashMap<Integer, String>();
			String sheetName = sheet.getSheetName();
			logger.info("sheetName=:"+sheetName);
			int cells=0;
			XSSFRow row;
			// 遍历行­（第1行  标题行) 
            XSSFRow firstRow = sheet.getRow(0);
            if(firstRow != null){
            	//获取所有列数
            	cells = firstRow.getPhysicalNumberOfCells();
                // 遍历列  
                for (int j = 0; j < cells; j++) {  
                    // 获取到列的值­  
                    try {  
                        XSSFCell cell = firstRow.getCell(j);  
                        String cellValue = cell.getStringCellValue();  
                        keys.put(j,cellValue);                        
                    } catch (Exception e) {  
                        e.printStackTrace();      
                    }  
                } 
            }
            //获取其他行数据
            for (int k = 1; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);  
                if (row != null) {  
                    boolean isValidRow = false;  
                    Map<String, Object> val = new HashMap<String, Object>();  
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {  
                        XSSFCell cell = row.getCell(j);  
                        if (cell != null) {  
                            String cellValue = null;  
                            if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){  
                                if(DateUtil.isCellDateFormatted(cell)){  
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");  
                                }  
                                else{  
                                    cellValue = String.valueOf(cell.getNumericCellValue());  
                                }  
                            }  
                            else{  
                                cellValue = cell.toString();  
                            }  
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                            	cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){  
                                cellValue=null;  
                            } 
                            
                            val.put(keys.get(j), cellValue);  
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){  
                                isValidRow = true;  
                            }  
                        }  
                    }  
  
                    // 第I行所有的列数据读取完毕，放入valuelist  
                    if (isValidRow) {  
                        valueList.add(val); 
                    }  
                }  
            }
            if(sheetName.indexOf("-")>=1){//导数单sheet页改为  ABC-脱敏平台
                sheetName = sheetName.indexOf("-")>=1?sheetName.split("-")[0]:sheetName;
                valueMap.put(sheetName, valueList);
            }else{
                valueMap.put(sheetName, valueList);
            }

		}
		return valueMap;
	}
	 /**
     * 解析excel文件 多个sheet页 有标题行
     * @param uploadfile
     * @return
     * @List<Map>
     */
    public static Map<String,List<Map>> readAutoExceldsd(MultipartFile uploadfile){
        //准备返回值列表  
    	Map<String,List<Map>> valueMap = new HashMap<String,List<Map>>();
        try {
        	//获取文件名称
    		//String filename = uploadfile.getOriginalFilename();
        	String filename = uploadfile.getName();
    		//获取文件扩展名
    		String ExtensionName = ExcelUtil.getExtensionName(filename);
    		//获取读取excel文件的输入流
    		InputStream ins = uploadfile.getInputStream();
    		if(ExtensionName.equalsIgnoreCase("xls")){  
    			valueMap=readExcel2003dsd(ins);  
	        }else if(ExtensionName.equalsIgnoreCase("xlsx")) {  
	        	valueMap=readExcel2007dsd(ins);  
	        }
    		return valueMap;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
      
    }


    /**
     * 解析excel文件 多个sheet页 有标题行
     * @param uploadfile
     * @return
     * @List<Map>
     */
    public static Map<String,List<Map>> readExceldsdSheet(MultipartFile uploadfile){
        //准备返回值列表
        Map<String,List<Map>> valueMap = new HashMap<String,List<Map>>();
        try {
            //获取文件名称
            String filename = uploadfile.getOriginalFilename();
            //获取文件扩展名
            String ExtensionName = ExcelUtil.getExtensionName(filename);
            //获取读取excel文件的输入流
            InputStream ins = uploadfile.getInputStream();
            if(ExtensionName.equalsIgnoreCase("xls")){
                valueMap=readExcel2003dsdSheet(ins);
            }else if(ExtensionName.equalsIgnoreCase("xlsx")) {
                valueMap=readExcel2007dsdSheet(ins);
            }
            return valueMap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }

    }


    /**
     * 解析2003Excel多个sheet页
     * @param ins
     * @return
     * @List<Map>
     */
    public static Map<String,List<Map>> readExcel2003dsdSheet(InputStream ins) {


        Map<String,List<Map>> valueMap = new LinkedHashMap<String,List<Map>>();
        HSSFWorkbook xwb = null;
        try {
            xwb = new HSSFWorkbook(ins);
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 获取当前Excel表中所有的sheet
        int sheetNum = xwb.getNumberOfSheets();
        // 循环获取sheet页
        for(int i = 0;i < sheetNum;i++){
            List<Map> valueList = new ArrayList<Map>();
            //获取sheet页
            HSSFSheet sheet = xwb.getSheetAt(i);
            //获取该sheet页的行数
            int rows = sheet.getPhysicalNumberOfRows();
            //封装表头
            Map<Integer,String> keys = new HashMap<Integer, String>();
            String sheetName = sheet.getSheetName();
            logger.info("sheetName=:"+sheetName);

            int cells=0;
            HSSFRow row;
            // 遍历行­（第1行  标题行)
            HSSFRow firstRow = sheet.getRow(0);
            if(firstRow != null){
                //获取所有列数
                cells = firstRow.getPhysicalNumberOfCells();
                // 遍历列
                for (int j = 0; j < cells; j++) {
                    // 获取到列的值­
                    try {
                        HSSFCell cell = firstRow.getCell(j);
                        String cellValue = cell.getStringCellValue();
                        keys.put(j,cellValue);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
            //获取其他行数据
            for (int k = 1; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);
                if (row != null) {
                    boolean isValidRow = false;
                    Map<String, Object> val = new HashMap<String, Object>();
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {
                        HSSFCell cell = row.getCell(j);
                        if (cell != null) {
                            String cellValue = null;
                            if(cell.getCellType()==HSSFCell.CELL_TYPE_NUMERIC){
                                if(DateUtil.isCellDateFormatted(cell)){
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");
                                }
                                else{
                                    cellValue = String.valueOf(cell.getNumericCellValue());
                                }
                            }
                            else{
                                cellValue = cell.toString();
                            }
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                                cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){
                                cellValue=null;
                            }
                            val.put(keys.get(j), cellValue);
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){
                                isValidRow = true;
                            }
                        }
                    }

                    // 第I行所有的列数据读取完毕，放入valuelist
                    if (isValidRow) {
                        valueList.add(val);
                    }
                }
            }
                valueMap.put(sheetName, valueList);
        }
        logger.info(valueMap);
        return valueMap;
    }

    /**
     * 解析2007Excel多个sheet页,文件过大内存溢出
     * @param ins
     * @return
     * @List<Map>
     */
    public static Map<String,List<Map>> readExcel2007dsdSheet(InputStream ins) {

        Map<String,List<Map>> valueMap = new LinkedHashMap<String,List<Map>>();
        XSSFWorkbook xwb = null;
        try {
            xwb = new XSSFWorkbook(ins);
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 获取当前Excel表中所有的sheet
        int sheetNum = xwb.getNumberOfSheets();
        // 循环获取sheet页
        for(int i = 0;i < sheetNum;i++){
            List<Map> valueList = new ArrayList<Map>();
            //获取sheet页
            XSSFSheet sheet = xwb.getSheetAt(i);
            //获取该sheet页的行数
            int rows = sheet.getPhysicalNumberOfRows();
            //封装表头
            Map<Integer,String> keys = new HashMap<Integer, String>();
            String sheetName = sheet.getSheetName();
            logger.info("sheetName=:"+sheetName);
            int cells=0;
            XSSFRow row;
            // 遍历行­（第1行  标题行)
            XSSFRow firstRow = sheet.getRow(0);
            if(firstRow != null){
                //获取所有列数
                cells = firstRow.getPhysicalNumberOfCells();
                // 遍历列
                for (int j = 0; j < cells; j++) {
                    // 获取到列的值­
                    try {
                        XSSFCell cell = firstRow.getCell(j);
                        String cellValue = cell.getStringCellValue();
                        keys.put(j,cellValue);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
            //获取其他行数据
            for (int k = 1; k <= sheet.getLastRowNum(); k++) {
                row = sheet.getRow(k);
                if (row != null) {
                    boolean isValidRow = false;
                    Map<String, Object> val = new HashMap<String, Object>();
                    for (int j = row.getFirstCellNum(); j < row.getLastCellNum(); j++) {
                        XSSFCell cell = row.getCell(j);
                        if (cell != null) {
                            String cellValue = null;
                            if(cell.getCellType()==XSSFCell.CELL_TYPE_NUMERIC){
                                if(DateUtil.isCellDateFormatted(cell)){
                                    cellValue = new DataFormatter().formatRawCellContents(cell.getNumericCellValue(), 0, "yyyy-MM-dd HH:mm:ss");
                                }
                                else{
                                    cellValue = String.valueOf(cell.getNumericCellValue());
                                }
                            }
                            else{
                                cellValue = cell.toString();
                            }
                            if(StringUtils.isNotEmpty(cellValue)&&cellValue.endsWith(".0")){
                                cellValue = cellValue.substring(0,cellValue.indexOf("."));
                            }
                            if(cellValue!=null&&cellValue.trim().length()<=0){
                                cellValue=null;
                            }

                            val.put(keys.get(j), cellValue);
                            if(!isValidRow && cellValue!= null && cellValue.trim().length()>0){
                                isValidRow = true;
                            }
                        }
                    }

                    // 第I行所有的列数据读取完毕，放入valuelist
                    if (isValidRow) {
                        valueList.add(val);
                    }
                }
            }
                valueMap.put(sheetName, valueList);

        }
        return valueMap;
    }

}
