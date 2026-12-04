package com.zhhr.dla.excel;


import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.*;

public class ReadExcelNewDLA {
    private static Logger logger = Logger.getLogger(ReadExcelNewDLA.class);
    public static void main(String[] args) {
        //String path = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\220718newTemplate\\shujuhu_tab.xls";

       // String path = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\220718newTemplate\\ExportForm_20220712155155.xls";
     //   List<DlaVo> dlaVoList = getDlaVoList(path,"DLA-ODS");
       // List<DlaVo> dlaVoList = getDlaVoList(path,"Sheet1");

        //System.out.println("dlaVoList.size()=:"+dlaVoList.size());

    }

    //Dla数据存储在list中。
    public static List<DlaVo> getDlaVoList(String path,String sheetName) {
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //使用map.get获取key是表名和表备注拼接。避免校验嵌套循环
        Map<String, List<FieldVo>> fieldMap = new LinkedHashMap<>();
        try {
            HSSFWorkbook wb = new HSSFWorkbook(new FileInputStream(file));
            HSSFSheet sheetAt = wb.getSheet(sheetName);
        //    HSSFSheet sheetAt = wb.getSheetAt(0);
            int lastRowNum = sheetAt.getLastRowNum();
            System.out.println(">>lastRowNum=:"+lastRowNum);
            int j=1;
            int l =0;
            for (int row = 0; row <=lastRowNum; row++) {
                l=j++;
                //2表名，1库名
                HSSFRow HSSFRow = sheetAt.getRow(row);
            //    logger.info(row+"|"+HSSFRow.getCell(1)+"|"+HSSFRow.getCell(2)+"|"+HSSFRow.getCell(3));
                String key = sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(1).toString() ;
                List<FieldVo> fieldVos = fieldMap.get(key);
                if (fieldVos != null) {
                    getFieldVo(sheetAt, row, fieldVos);
                  //  System.out.println(l+key+"|!=null");
                } else {
                   // System.out.println("DLA_key==:"+key);
                    fieldVos = new ArrayList<>();
                    System.out.println(l+key+"|==null");
                    getFieldVo(sheetAt, row, fieldVos);
                }
                fieldMap.put(key, fieldVos);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        //重新组装到List<DlaVo> dlaVos 集合中
        for (Map.Entry<String, List<FieldVo>> stringListEntry : fieldMap.entrySet()) {
            DlaVo dlaVo = new DlaVo();
            String[] keys = stringListEntry.getKey().split("\\[\\]");
            dlaVo.setTableName(keys[0]);
            dlaVo.setTabelRemark(keys[1]);

            List<FieldVo> list = stringListEntry.getValue();
            if(null != list && list.size()>=1){
                List<FieldVo> list2 = new ArrayList<>();
                int i=1;
                for(FieldVo fieldVo: list){
                    fieldVo.setFieldSortNum((i++)+"");
                    list2.add(fieldVo);
                }
                dlaVo.setFieldVoList(list2);
            }
            dlaVos.add(dlaVo);
        }
        return dlaVos;
    }


    //Dla数据存储在list中。
    public static List<DlaVo> getDlaVoList230419(String path,String sheetName) {
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //使用map.get获取key是表名和表备注拼接。避免校验嵌套循环
        Map<String, List<FieldVo>> fieldMap = new LinkedHashMap<>();
        try {
            HSSFWorkbook wb = new HSSFWorkbook(new FileInputStream(file));
            HSSFSheet sheetAt = wb.getSheet(sheetName);
            //    HSSFSheet sheetAt = wb.getSheetAt(0);
            int lastRowNum = sheetAt.getLastRowNum();
            System.out.println(">>lastRowNum=:"+lastRowNum);
            int j=1;
            int l =0;
            for (int row = 0; row <=lastRowNum; row++) {
                l=j++;
                //2表名，1库名
                HSSFRow HSSFRow = sheetAt.getRow(row);
                //    logger.info(row+"|"+HSSFRow.getCell(1)+"|"+HSSFRow.getCell(2)+"|"+HSSFRow.getCell(3));
                String key = sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(1).toString() ;
                List<FieldVo> fieldVos = fieldMap.get(key);
                if (fieldVos != null) {
                    getFieldVo(sheetAt, row, fieldVos);
                    //  System.out.println(l+key+"|!=null");
                } else {
                    // System.out.println("DLA_key==:"+key);
                    fieldVos = new ArrayList<>();
                    System.out.println(l+key+"|==null");
                    getFieldVo(sheetAt, row, fieldVos);
                }
                fieldMap.put(key, fieldVos);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        //重新组装到List<DlaVo> dlaVos 集合中
        for (Map.Entry<String, List<FieldVo>> stringListEntry : fieldMap.entrySet()) {
            DlaVo dlaVo = new DlaVo();
            String[] keys = stringListEntry.getKey().split("\\[\\]");
            dlaVo.setTableName(keys[0]);
            dlaVo.setTabelRemark(keys[1]);

            List<FieldVo> list = stringListEntry.getValue();
            if(null != list && list.size()>=1){
                List<FieldVo> list2 = new ArrayList<>();
                int i=1;
                for(FieldVo fieldVo: list){
                    fieldVo.setFieldSortNum((i++)+"");
                    list2.add(fieldVo);
                }
                dlaVo.setFieldVoList(list2);
            }
            dlaVos.add(dlaVo);
        }
        return dlaVos;
    }

    //获取字段vo信息
    private static void getFieldVo(HSSFSheet sheetAt, int row, List<FieldVo> fieldVos) {
        FieldVo fieldVo = new FieldVo();
        fieldVo.setFieldName(sheetAt.getRow(row).getCell(2).toString());
        fieldVo.setFieldRemark(sheetAt.getRow(row).getCell(2).toString());
        fieldVo.setFieldSortNum(sheetAt.getRow(row).getCell(3).toString());
        String fieldType = sheetAt.getRow(row).getCell(2).toString();

        String maskingType = sheetAt.getRow(row).getCell(4).toString();
        fieldVo.setTuominType(maskingType);
        fieldVo.setFieldSortNum("0");
        fieldVos.add(fieldVo);
    }
}
