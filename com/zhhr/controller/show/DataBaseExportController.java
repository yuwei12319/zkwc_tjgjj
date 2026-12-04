package com.zhhr.controller.show;

import com.zhhr.controller.BaseController;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.vo.DataBaseExportResultsBean;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.service.*;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ExcelUtil;
import com.zhhr.vo.ScanResultsBean;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.*;
import org.apache.poi.hssf.util.HSSFColor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.*;

@Controller
@RequestMapping("/show/export")
public class DataBaseExportController extends BaseController{

    private Logger logger = Logger.getLogger(DataBaseExportController.class);

    @Resource
    private DatabaseExportService databaseExportService;

    private String cdString;
    private String newfile;
    private String newname;
    @RequestMapping("/exportExcel")
    public void exportExcel(@RequestParam(required=true, defaultValue = "1")String checkStatus,
                            HttpServletRequest request, HttpServletResponse response){

        List<DataBaseExportResultsBean> listResult = null;
        List<ElementSearchDetails> elementName = null;
        try {
            try {
                //获得导出的数据集
                if(checkStatus.equals("All")) {
                    listResult = getDatabaseExportAll();
                }else{
                    String[] cs = checkStatus.split(",");
                    listResult = getDatabaseExport(cs);
                }

            } catch (Exception e) {
                e.printStackTrace();
                this.easyui_outJsonByErrorMsg("导出失败!");
                return;
            }
            logger.info("[DataBaseExportController.java]  Excel开始导出!!!");
            //调用writeToExcel写入到excel中
            if(checkStatus.equals("All")) {
                writeBigDataToExcel(listResult,request,response);
            }else {
                writeToExcel(listResult, request, response);
            }
            //writeBigDataToExcel(listResult,elementName,std,request,response);
            logger.info("[DataBaseExportController.java]  Excel导出结束!!!");
            //this.easyui_outJsonByMsg("导出成功!");
        } catch (Exception e) {
            //this.easyui_outJsonByErrorMsg("导出失败!");
            e.printStackTrace();
        }

    }

    //根据表Id数组查询扫描结果数据
    public List<DataBaseExportResultsBean> getDatabaseExport(String[] cs) {

        List<DataBaseExportResultsBean> lists = databaseExportService.getDatabaseExport(cs);
        return lists;
    }

    //查询全部扫描结果数据
    public List<DataBaseExportResultsBean> getDatabaseExportAll() {

        List<DataBaseExportResultsBean> lists = databaseExportService.getDatabaseExportAll();
        return lists;
    }

    //写入到Excel中
    public void writeToExcel(List<DataBaseExportResultsBean> list,HttpServletRequest request,HttpServletResponse response){
        SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        List<Map<String,Object>> listm = new ArrayList<Map<String,Object>>();
        List<String> list1 = new ArrayList<String>();

        if(null==list || list.size()<=0){
            this.easyui_outJsonByErrorMsg("导出失败!数据为空！");
            return;
        }else{
            logger.info("导出数据量【list.size()】=:"+list.size());
        }



        for(int i=0;i<list.size();i++){
            Map<String,Object> map1 = new HashMap<String,Object>();
            map1.put("SYSTEM_CODE", list.get(i).getSystemCode()); //系统英文名
            map1.put("DATABASE_CODE", list.get(i).getDatabaseCode()); //库名
            map1.put("TABLE_VIEW_CODE", list.get(i).getTableviewCode()); //表名
            map1.put("COLUMN_CODE", list.get(i).getColumnCode()); //列名
            map1.put("DESEN_TYPE",list.get(i).getDesenType()); //涉敏类型
            listm.add(map1);
        }

        if(null!= listm && listm.size()>0){

            logger.info("listm.size()==:"+listm.size());
            //遍历listm
            for(int i=0;i<listm.size();i++){
                Map<String, Object> map = listm.get(i);
                try {
                    String s0 = (String) map.get("SYSTEM_CODE");//系统英文名
                    String s1 = (String) map.get("DATABASE_CODE"); //库名
                    String s2 = (String) map.get("TABLE_VIEW_CODE"); //表名
                    String s3 = (String) map.get("COLUMN_CODE"); //列名
                    String s4 = (String) map.get("DESEN_TYPE"); //涉敏类型

                    if (
                            s0 != null && !("".equals(s0)) &&
                                    s1 != null && !("".equals(s1)) &&
                                    s2 != null && !("".equals(s2)) &&
                                    s3 != null && !("".equals(s3))
                    ) {
                        if(s4 != null) {
                            cdString = s0 + "," + s1 + "," + s2 + "," + s3 + "," + s4;
                        }else{
                            cdString = s0 + "," + s1 + "," + s2 + "," + s3 + "," + "";
                        }
                        list1.add(cdString);
                    }else{
                        logger.info("有数据为空："+s0+","+s1 + "," + s2 + "," + s3 + "," + s4);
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
                logger.info("[DataBaseExportController.java] writeToExcel() 读取模板文件失败!");
                this.easyui_outJsonByErrorMsg("导出失败!");
                e1.printStackTrace();
                return;
            }

            try {
                workbook = new XSSFWorkbook(is);
            } catch (IOException e1) {
                logger.error("[DataBaseExportController.java] writeToExcel() 创建XSSFWorkbook失败!");
                this.easyui_outJsonByErrorMsg("导出失败!");
                e1.printStackTrace();
                return;
            }
            XSSFSheet sheet = null;
            // 创建单元格样式对象
            XSSFCellStyle borderStyle = (XSSFCellStyle)workbook.createCellStyle();
            borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
            borderStyle.setBorderTop(CellStyle.BORDER_THIN);
            borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
            borderStyle.setBorderRight(CellStyle.BORDER_THIN);
            sheet =  workbook.getSheetAt(0);

            try {
                if(sheet != null){
                    // 写数据
                    //FileOutputStream fos = new FileOutputStream(newFile);
                    if(null!= list1 && list1.size()>0){

                        logger.info("开始写入数据list1.size()=:"+list1.size());
                        Object[] arr = list1.toArray();

                        int arr_length = arr.length;


                        int rate10 = arr_length/10;//总量分成10份
                        int rate =0;//百分比
                        Long startTime = System.currentTimeMillis();
                        long endTime = System.currentTimeMillis();

                        for (int j = 0; j < arr_length; j++) {

                            String string2 = (String) arr[j];

                            String[] sp = string2.split(",");

                            if (sheet.getRow(j + 1) == null) {
                                XSSFRow row = sheet.createRow(j + 1);
                                XSSFCell cell0 = row.createCell(0);
                                cell0.setCellStyle(borderStyle);
                                cell0.setCellValue(sp[0]);
                                XSSFCell cell1 = row.createCell(1);
                                cell1.setCellStyle(borderStyle);
                                cell1.setCellValue(sp[1]);
                                XSSFCell cell2 = row.createCell(2);
                                cell2.setCellStyle(borderStyle);
                                cell2.setCellValue(sp[2]);
                                XSSFCell cell3 = row.createCell(3);
                                cell3.setCellStyle(borderStyle);
                                cell3.setCellValue(sp[3]);
                                XSSFCell cell4 = row.createCell(4);
                                cell4.setCellStyle(borderStyle);
                                if(sp.length > 4){
                                    cell4.setCellValue(sp[4]);
                                }else {
                                    cell4.setCellValue("");
                                }
                                XSSFCell cell5 = row.createCell(5);
                                cell5.setCellStyle(borderStyle);
                                cell5.setCellValue("");
                            }else {
                                sheet.getRow(j + 1).getCell(0).setCellValue(sp[0]);
                                sheet.getRow(j + 1).getCell(1).setCellValue(sp[1]);
                                sheet.getRow(j + 1).getCell(2).setCellValue(sp[2]);
                                sheet.getRow(j + 1).getCell(3).setCellValue(sp[3]);
                                sheet.getRow(j + 1).getCell(4).setCellValue(sp[4]);
                                sheet.getRow(j + 1).getCell(5).setCellValue(sp[5]);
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
                logger.error("[DataBaseExportController.java] writeToExcel() 解析XLSX格式文件失败!");
                e.printStackTrace();
            }
        }else if("XLS".equals(extName)){

            InputStream is = null;
            HSSFWorkbook workbook = null;
            try {
                is = new FileInputStream(newFile);
            } catch (FileNotFoundException e1) {
                logger.error("[DataBaseExportController.java] writeToExcel() 读取模板文件失败!");
                this.easyui_outJsonByErrorMsg("导出失败!");
                e1.printStackTrace();
                return;
            }

            try {
                workbook = new HSSFWorkbook(is);
            } catch (IOException e1) {
                logger.error("[DataBaseExportController.java] writeToExcel() 创建HSSFWorkbook失败!");
                this.easyui_outJsonByErrorMsg("导出失败!");
                e1.printStackTrace();
                return;
            }
            HSSFSheet sheet = null;
            sheet = workbook.getSheetAt(0);
            HSSFCellStyle cellStyle = workbook.createCellStyle();
            cellStyle.setBorderBottom(CellStyle.BORDER_THIN);
            cellStyle.setBorderTop(CellStyle.BORDER_THIN);
            cellStyle.setBorderLeft(CellStyle.BORDER_THIN);
            cellStyle.setBorderRight(CellStyle.BORDER_THIN);
            try {
                if(sheet != null){
                    // 写数据
                    //FileOutputStream fos = new FileOutputStream(newFile);
                    if(list1.size()>0){
                        Object[] arr = list1.toArray();

                        for (int j = 0; j < arr.length; j++) {

                            String string2 = (String) arr[j];

                            String[] sp = string2.split(",");

                            if (sheet.getRow(j + 1) == null) {
                                HSSFRow row = sheet.createRow(j + 1);
                                HSSFCell cell0 = row.createCell(0);
                                cell0.setCellStyle(cellStyle);
                                cell0.setCellValue(sp[0]);
                                HSSFCell cell1 = row.createCell(1);
                                cell1.setCellStyle(cellStyle);
                                cell1.setCellValue(sp[1]);
                                HSSFCell cell2 = row.createCell(2);
                                cell2.setCellStyle(cellStyle);
                                cell2.setCellValue(sp[2]);
                                HSSFCell cell3 = row.createCell(3);
                                cell3.setCellStyle(cellStyle);
                                cell3.setCellValue(sp[3]);
                                HSSFCell cell4 = row.createCell(4);
                                cell4.setCellStyle(cellStyle);
                                if(sp.length > 4){
                                    cell4.setCellValue(sp[4]);
                                }else {
                                    cell4.setCellValue("");
                                }
                                HSSFCell cell5 = row.createCell(5);
                                cell5.setCellStyle(cellStyle);
                                cell5.setCellValue("");


                            }else {
                                sheet.getRow(j + 1).getCell(0).setCellValue(sp[0]);
                                sheet.getRow(j + 1).getCell(1).setCellValue(sp[1]);
                                sheet.getRow(j + 1).getCell(2).setCellValue(sp[2]);
                                sheet.getRow(j + 1).getCell(3).setCellValue(sp[3]);
                                sheet.getRow(j + 1).getCell(4).setCellValue(sp[4]);
                                sheet.getRow(j + 1).getCell(5).setCellValue(sp[5]);
                            }

                        }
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
                logger.info("[DataBaseExportController.java] writeToExcel() 解析XLS格式文件失败!");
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
            logger.info("[DataBaseExportController.java] writeToExcel() 下载文件时异常!");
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
    public void writeBigDataToExcel(List<DataBaseExportResultsBean> list, HttpServletRequest request, HttpServletResponse response) throws IOException{
        List<Map<String,Object>> listm = new ArrayList<Map<String,Object>>();
        List<String> list1 = new ArrayList<String>();
        Set<String> set2 = new HashSet<String>();

        for(int i=0;i<list.size();i++){
            Map<String,Object> map1 = new HashMap<String,Object>();
            map1.put("SYSTEM_CODE", list.get(i).getSystemCode()); //系统英文名
            map1.put("DATABASE_CODE", list.get(i).getDatabaseCode()); //库名
            map1.put("TABLE_VIEW_CODE", list.get(i).getTableviewCode()); //表名
            map1.put("COLUMN_CODE", list.get(i).getColumnCode()); //列名
            map1.put("DESEN_TYPE",list.get(i).getDesenType()); //涉敏类型
            listm.add(map1);
        }

        if(listm.size()>0){
            //遍历listm

            for(int i=0;i<listm.size();i++){
                Map<String, Object> map = listm.get(i);
                try {
                    String s0 = (String) map.get("SYSTEM_CODE");//系统英文名
                    String s1 = (String) map.get("DATABASE_CODE"); //库名
                    String s2 = (String) map.get("TABLE_VIEW_CODE"); //表名
                    String s3 = (String) map.get("COLUMN_CODE"); //列名
                    String s4 = (String) map.get("DESEN_TYPE"); //涉敏类型

                    if (
                            s0 != null && !("".equals(s0)) &&
                                    s1 != null && !("".equals(s1)) &&
                                    s2 != null && !("".equals(s2)) &&
                                    s3 != null && !("".equals(s3))
                    ) {
                        if(s4 != null) {
                            cdString = s0 + "," + s1 + "," + s2 + "," + s3 + "," + s4;
                        }else{
                            cdString = s0 + "," + s1 + "," + s2 + "," + s3 + "," + "";
                        }
                        list1.add(cdString);
                    }else{
                        logger.info("有数据为空："+s0+","+s1 + "," + s2 + "," + s3 + "," + s4);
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

            Sheet sh1 = wb.createSheet("所有数据");

            // 写数据
            if(list1.size()>0){
                Object[] arr = list1.toArray();

                //sh1标题
                Row sh1row0 = sh1.createRow(0);

                Cell sh1r0c0 = sh1row0.createCell(0);
                sh1r0c0.setCellStyle(sh2titleCellStyle);
                sh1r0c0.setCellValue("系统英文名");

                Cell sh1r0c1 = sh1row0.createCell(1);
                sh1r0c1.setCellStyle(sh2titleCellStyle);
                sh1r0c1.setCellValue("库名");

                Cell sh1r0c2 = sh1row0.createCell(2);
                sh1r0c2.setCellStyle(sh2titleCellStyle);
                sh1r0c2.setCellValue("表名");

                Cell sh1r0c3 = sh1row0.createCell(3);
                sh1r0c3.setCellStyle(sh2titleCellStyle);
                sh1r0c3.setCellValue("字段名");

                Cell sh1r0c4 = sh1row0.createCell(4);
                sh1r0c4.setCellStyle(sh2titleCellStyle);
                sh1r0c4.setCellValue("涉敏类型");

                Cell sh1r0c5 = sh1row0.createCell(5);
                sh1r0c5.setCellStyle(sh2titleCellStyle);
                sh1r0c5.setCellValue("数据日期");


                for (int j = 0; j < arr.length; j++) {

                    String string2 = (String) arr[j];

                    String[] sp = string2.split(",");

                    String ss1 = sp[1].trim()+","+sp[2].trim();
                    set2.add(ss1);

                    //大数据量写法
                    Row wbrow1 = sh1.createRow(j + 1);
                    Cell wbcell0 = wbrow1.createCell(0);
                    wbcell0.setCellStyle(wbborderStyle);
                    wbcell0.setCellValue(sp[0]);
                    Cell wbcell1 = wbrow1.createCell(1);
                    wbcell1.setCellStyle(wbborderStyle);
                    wbcell1.setCellValue(sp[1]);
                    Cell wbcell2 = wbrow1.createCell(2);
                    wbcell2.setCellStyle(wbborderStyle);
                    wbcell2.setCellValue(sp[2]);
                    Cell wbcell3 = wbrow1.createCell(3);
                    wbcell3.setCellStyle(wbborderStyle);
                    wbcell3.setCellValue(sp[3]);
                    Cell wbcell4 = wbrow1.createCell(4);
                    wbcell4.setCellStyle(wbborderStyle);
                    if(sp.length > 4){
                        wbcell4.setCellValue(sp[4]);
                    }else {
                        wbcell4.setCellValue("");
                    }
                    wbcell4.setCellValue(sp[4]);
                    Cell wbcell5 = wbrow1.createCell(5);
                    wbcell5.setCellStyle(wbborderStyle);
                    wbcell5.setCellValue("");
                }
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
        String string = DataBaseExportController.class.getResource("").getFile().toString().replace("file:/", "").replace("%20", " ");
        int i = string.indexOf("WEB-INF");
        string = string.substring(0, i);
        File file2 = new File(string + "//moban//databaseexport.xlsx");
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
}
