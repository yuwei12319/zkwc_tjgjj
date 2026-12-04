package com.zhhr.dla.excel;


import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class WriterExcelXml231009 {
    public static void exportData(String path, List<DlaVo> dlaVos,String fileSuffix,String sourcePath) {
        File file = new File(path);
        FileOutputStream fileOutputStream = null;

        try {
            XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(file));
            XSSFSheet sheet = wb.getSheetAt(1);
            fileOutputStream = new FileOutputStream(file);
            for (DlaVo dlaVo : dlaVos) {
                for (FieldVo fieldVo : dlaVo.getFieldVoList()) {
                    if (!fieldVo.getTuominType().isEmpty() && !fieldVo.getTuominType().equals("null")) {
                        XSSFRow row = sheet.createRow(sheet.getLastRowNum() + 1);
                        //用户
                        row.createCell(0).setCellValue(sourcePath);
                        row.createCell(1).setCellValue(sourcePath + dlaVo.getTableName() + fileSuffix);
                        //row.createCell(2).setCellValue("NAME" + fieldVo.getFieldSortNum());
                        row.createCell(2).setCellValue(fieldVo.getFieldName());
                        row.createCell(3).setCellValue(fieldVo.getTuominType());
                        row.createCell(4).setCellValue("一级");
                        row.createCell(5).setCellValue("订单数据");
                        row.createCell(6).setCellValue("2021-07-30 10:32:57");
                        row.createCell(7).setCellValue("敏感");
                        row.createCell(8).setCellValue("全量");
                        row.createCell(9).setCellValue("100.00%");
                        row.createCell(10).setCellValue("未审核");
                    }else{
                        XSSFRow row = sheet.createRow(sheet.getLastRowNum() + 1);
                        //用户
                        row.createCell(0).setCellValue(sourcePath);
                        row.createCell(1).setCellValue(sourcePath + dlaVo.getTableName() + fileSuffix);
                        //row.createCell(2).setCellValue("NAME" + fieldVo.getFieldSortNum());
                        row.createCell(2).setCellValue(fieldVo.getFieldName());
                        row.createCell(3).setCellValue(fieldVo.getTuominType());
                        row.createCell(4).setCellValue("一级");
                        row.createCell(5).setCellValue("订单数据");
                        row.createCell(6).setCellValue("2021-07-30 10:32:57");
                        row.createCell(7).setCellValue("非敏感");
                        row.createCell(8).setCellValue("全量");
                        row.createCell(9).setCellValue("100.00%");
                        row.createCell(10).setCellValue("未审核");
                    }
                }
            }
            fileOutputStream.flush();
            wb.write(fileOutputStream);
            try {
                fileOutputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    public static void main(String[] args) {
       // String readPath = "F:\\svndemo\\开发信息\\数据湖沙箱\\64号元管理系统表结构\\20230414\\220622DLA.xls";
        //String writerPath = "F:\\svndemo\\开发信息\\数据湖沙箱\\64号元管理系统表结构\\20230414\\exportxml230414.xlsx";

       // String readPath = "F:\\svndemo\\上线\\2023\\0417\\DLA.xls";
       // String writerPath = "F:\\svndemo\\上线\\2023\\0417\\exportxml230419.xlsx";

       // String readPath = "F:\\svndemo\\开发信息\\数据底座\\EDA导数单_20230401-20230430.xls";
       //  String writerPath = "F:\\svndemo\\上线\\2023\\0417\\exportxml230524.xlsx";

       //  String readPath = "F:\\svndemo\\开发信息\\数据湖沙箱\\230712\\DLA230712.xls";
        //  String writerPath = "F:\\svndemo\\开发信息\\数据湖沙箱\\230712\\exportxml230712.xlsx";

        //String readPath = "F:\\svndemo\\开发信息\\数据湖沙箱\\230815\\DLA230815.xls";



       // String readPath = "F:\\svndemo\\上线\\2023\\1024\\AIP.xlsx";
        //  String writerPath = "F:\\svndemo\\上线\\2023\\1024\\exportxml231024-AIP.xlsx";

      //  String readPath = args[0];
      //  String writerPath = args[1];
        String readPath = "";
        String writerPath = "";
       // readPath="E://202408010958000017.xlsx";


        readPath="E://导数单导出任务-159.xlsx";
        writerPath="E://导数单导出任务-159.xlsx";


      //  readPath="E://导数单导出任务-159 - 副本.xlsx";
      //  writerPath="E://导数单导出任务-159 - 副本.xlsx";



        System.out.println("readPath=:"+readPath+"|writerPath=:"+writerPath);
        List<DlaVo> dlaVoList = ReadExcelDLA.getDlaVoList230419(readPath);
        String fileSuffix = ".dat";
        String sourcePath = "/data/shujuhu/";
        exportData(writerPath, dlaVoList,fileSuffix,sourcePath);
        System.out.println("完成！");
    }
}
