package com.zhhr.dla.excel;


import com.zhhr.controller.task.TableTaskController;
import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.log4j.Logger;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.util.List;

public class WriterExcelNewXml {

    private static Logger logger = Logger.getLogger(WriterExcelNewXml.class);
    public static void exportData(String path, List<DlaVo> dlaVos,String fileSuffix,String createFilePath,String fileSeparator,String tabPath) {
        logger.info("读取excel地址"+path);
        File file = new File(path);
        FileOutputStream fileOutputStream = null;

        try {
            XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(file));
            XSSFSheet sheet = wb.getSheetAt(1);
            fileOutputStream = new FileOutputStream(file);

            System.out.println("dlaVos.size()==:"+dlaVos.size());
            for (DlaVo dlaVo : dlaVos) {
                int size = dlaVo.getFieldVoList().size();
                if(size>1){
                    System.out.println("脱敏表==："+dlaVo.getTableName()+"|"+size);
                    createFile(createFilePath,size,fileSeparator,fileSuffix,dlaVo.getTableName(),tabPath);
                }else{
                    createFile(createFilePath,1,fileSeparator,fileSuffix,dlaVo.getTableName(),tabPath);
                   // System.out.println("非脱敏表==："+dlaVo.getTableName()+"|"+size);
                }
                for (FieldVo fieldVo : dlaVo.getFieldVoList()) {
                    if (!fieldVo.getTuominType().isEmpty() && !fieldVo.getTuominType().equals("null")) {
                        XSSFRow row = sheet.createRow(sheet.getLastRowNum() + 1);
                        //用户
                        row.createCell(0).setCellValue(tabPath);
                        row.createCell(1).setCellValue(tabPath + dlaVo.getTableName() + fileSuffix);
                        row.createCell(2).setCellValue("NAME" + fieldVo.getFieldSortNum());
                        row.createCell(3).setCellValue(fieldVo.getTuominType());
                        row.createCell(4).setCellValue("一级");
                        row.createCell(5).setCellValue("订单数据");
                        row.createCell(6).setCellValue("2021-07-30 10:32:57");
                        row.createCell(7).setCellValue("敏感");
                        row.createCell(8).setCellValue("全量");
                        row.createCell(9).setCellValue("100.00%");
                        row.createCell(10).setCellValue("未审核");
                    }else{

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
       // String readPath = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\220622DLA.xls";
      //  String writerPath = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\220712\\exportxml220712.xlsx";
       /* String readPath = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\220802\\DLA_0729.xls";
        String writerPath = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\220802\\masking_tab220802.xlsx";

        String tabPath = "/data1/183data/fileS/";

        String createFilePath ="E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\220802\\";
        String sheetName = "DLA-ODS";
        List<DlaVo> dlaVoList = ReadExcelNewDLA.getDlaVoList(readPath,sheetName);
        String fileSuffix = ".dat";
        String fileSeparator = new String(new char[] {0x01});
        exportData(writerPath, dlaVoList,fileSuffix,createFilePath,fileSeparator,tabPath);*/
    }

    public static void createFile(String writerPath,int colLength,String fileSeparator,String fileSuffix,String tableNmae,String tabPath){
        BufferedWriter bw = null;
        String tablePath = writerPath+"/"+tableNmae+fileSuffix;

        BufferedWriter bw2 = null;
        String tablePath2 = writerPath+"/"+tableNmae+".csv";
        //System.out.println(">>tablePath=:"+tablePath);
        //1,/data/shujuhu/,/data/shujuhu/O_TIS_IMAB_MASTER.dat,1=1
        String csv = "1,"+tabPath+","+tabPath+tableNmae+fileSuffix+",1=1";
        try {
            bw = new BufferedWriter(new FileWriter(tablePath));
            logger.info("创建"+tablePath);
            bw2 = new BufferedWriter(new FileWriter(tablePath2));
            logger.info("创建"+tablePath2);
            StringBuffer str = new StringBuffer("");
            for(int i=1;i<=colLength;i++){
                str.append("COL"+i).append(fileSeparator);
            }
            String newStr = str.toString().substring(0,str.length()-1);
          //  System.out.println("newStr=:"+newStr);
            bw.write(newStr);
            bw.flush();
            bw.close();
            bw2.write(csv);
            bw2.flush();
            bw2.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
