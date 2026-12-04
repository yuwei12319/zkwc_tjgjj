package com.zhhr.dla.excel;


import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;


import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReadExcelDLA {
    public static void main(String[] args) {
        String path = "E:\\data\\DLA.xls";
        List<DlaVo> dlaVoList = getDlaVoList(path);
        System.out.println(dlaVoList);

    }

    //Dla数据存储在list中。
    public static List<DlaVo> getDlaVoList(String path) {
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //使用map.get获取key是表名和表备注拼接。避免校验嵌套循环
        Map<String, List<FieldVo>> fieldMap = new HashMap<>();
        try {
            HSSFWorkbook wb = new HSSFWorkbook(new FileInputStream(file));
            HSSFSheet sheetAt = wb.getSheetAt(3);
            int lastRowNum = sheetAt.getLastRowNum();
            for (int row = 1; row < lastRowNum; row++) {

                //HSSFRow XSSFRow= sheetAt.getRow(row);

                String key = sheetAt.getRow(row).getCell(4).toString() + "[]" + sheetAt.getRow(row).getCell(5).toString() + "[]" + sheetAt.getRow(row).getCell(3).toString();
                List<FieldVo> fieldVos = fieldMap.get(key);
                if (fieldVos != null) {
                    getFieldVo(sheetAt, row, fieldVos);
                } else {
                    fieldVos = new ArrayList<>();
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
            dlaVo.setDataBase(keys[2]);
            dlaVo.setFieldVoList(stringListEntry.getValue());
            dlaVos.add(dlaVo);
        }
        return dlaVos;
    }

    //Dla数据存储在list中。
    public static List<DlaVo> getDlaVoList230419(String path) {
        System.out.println("path=:"+path);
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //使用map.get获取key是表名和表备注拼接。避免校验嵌套循环
        Map<String, List<FieldVo>> fieldMap = new HashMap<>();
        try {
            //xls   HSSFWorkbook;
            //xlsx XSSFWorkbook;

           // HSSFWorkbook wb = new HSSFWorkbook(new FileInputStream(file));
            System.out.println("file=:"+file);
            XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(file));
          //  HSSFSheet sheetAt = wb.getSheetAt(0);
            XSSFSheet sheetAt = wb.getSheetAt(0);
            int lastRowNum = sheetAt.getLastRowNum();
            for (int row = 1; row < lastRowNum; row++) {
                String key = sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(1).toString();
              //  System.out.println("-->key==:"+key);
                List<FieldVo> fieldVos = fieldMap.get(key);
                if (fieldVos != null) {
                    //getFieldVo230419(sheetAt, row, fieldVos);
                    getFieldVo2007(sheetAt, row, fieldVos);
                } else {
                    fieldVos = new ArrayList<>();
                    //getFieldVo230419(sheetAt, row, fieldVos);
                    getFieldVo2007(sheetAt, row, fieldVos);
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
            dlaVo.setDataBase(keys[2]);
            dlaVo.setFieldVoList(stringListEntry.getValue());
            dlaVos.add(dlaVo);
        }
        return dlaVos;
    }

    //获取字段vo信息
    private static void getFieldVo(HSSFSheet sheetAt, int row, List<FieldVo> fieldVos) {
        FieldVo fieldVo = new FieldVo();
        fieldVo.setFieldName(sheetAt.getRow(row).getCell(9).toString());
        fieldVo.setFieldRemark(sheetAt.getRow(row).getCell(10).toString());
        fieldVo.setFieldSortNum(sheetAt.getRow(row).getCell(11).toString());
        String fieldType = sheetAt.getRow(row).getCell(13).toString();
        if(fieldType.equals("NUMBER(NUMBER)")){
            fieldType="NUMBER";
        }
        if (fieldType.equals("VARCHAR") ) {
            String fieldLenght = sheetAt.getRow(row).getCell(14).toString();
            if (!StringUtils.isEmpty(fieldLenght)) {
                fieldType = sheetAt.getRow(row).getCell(12).toString();
            } else {
                System.out.println("fieldName:" + fieldVo.getFieldName() + "  fieldType:" + sheetAt.getRow(row).getCell(13).toString() + "  fieldTypeOldStr:" + sheetAt.getRow(row).getCell(12).toString() + "   fieldLenght:" + fieldLenght);
            }
        }
        fieldVo.setFieldType(fieldType);
        fieldVo.setIsKey(sheetAt.getRow(row).getCell(16).toString());
        fieldVo.setIsNull(sheetAt.getRow(row).getCell(17).toString());
        fieldVo.setTuominType(sheetAt.getRow(row).getCell(23).toString());
        fieldVos.add(fieldVo);
    }



    //获取字段vo信息
    private static void getFieldVo230419(HSSFSheet sheetAt, int row, List<FieldVo> fieldVos) {
        FieldVo fieldVo = new FieldVo();
        fieldVo.setFieldName(sheetAt.getRow(row).getCell(3).toString());
      //  System.out.println("row==:"+sheetAt.getRow(row).getCell(3).toString());
       // fieldVo.setFieldRemark(sheetAt.getRow(row).getCell(10).toString());
      //  fieldVo.setFieldSortNum(sheetAt.getRow(row).getCell(11).toString());
     //   String fieldType = sheetAt.getRow(row).getCell(13).toString();
       /* if(fieldType.equals("NUMBER(NUMBER)")){
            fieldType="NUMBER";
        }
        if (fieldType.equals("VARCHAR") ) {
            String fieldLenght = sheetAt.getRow(row).getCell(14).toString();
            if (!StringUtils.isEmpty(fieldLenght)) {
                fieldType = sheetAt.getRow(row).getCell(12).toString();
            } else {
                System.out.println("fieldName:" + fieldVo.getFieldName() + "  fieldType:" + sheetAt.getRow(row).getCell(13).toString() + "  fieldTypeOldStr:" + sheetAt.getRow(row).getCell(12).toString() + "   fieldLenght:" + fieldLenght);
            }
        }*/
     //   fieldVo.setFieldType(fieldType);
      //  fieldVo.setIsKey(sheetAt.getRow(row).getCell(16).toString());
      //  fieldVo.setIsNull(sheetAt.getRow(row).getCell(17).toString());
        fieldVo.setTuominType(sheetAt.getRow(row).getCell(4).toString());
        fieldVos.add(fieldVo);
    }


    //获取字段vo信息
    private static void getFieldVo2007(XSSFSheet sheetAt, int row, List<FieldVo> fieldVos) {
        FieldVo fieldVo = new FieldVo();
        String fileldName = sheetAt.getRow(row).getCell(3).toString();
        fieldVo.setFieldName(fileldName);
        //  System.out.println("row==:"+sheetAt.getRow(row).getCell(3).toString());
        // fieldVo.setFieldRemark(sheetAt.getRow(row).getCell(10).toString());
        //  fieldVo.setFieldSortNum(sheetAt.getRow(row).getCell(11).toString());
        //   String fieldType = sheetAt.getRow(row).getCell(13).toString();
       /* if(fieldType.equals("NUMBER(NUMBER)")){
            fieldType="NUMBER";
        }
        if (fieldType.equals("VARCHAR") ) {
            String fieldLenght = sheetAt.getRow(row).getCell(14).toString();
            if (!StringUtils.isEmpty(fieldLenght)) {
                fieldType = sheetAt.getRow(row).getCell(12).toString();
            } else {
                System.out.println("fieldName:" + fieldVo.getFieldName() + "  fieldType:" + sheetAt.getRow(row).getCell(13).toString() + "  fieldTypeOldStr:" + sheetAt.getRow(row).getCell(12).toString() + "   fieldLenght:" + fieldLenght);
            }
        }*/
        //   fieldVo.setFieldType(fieldType);
        //  fieldVo.setIsKey(sheetAt.getRow(row).getCell(16).toString());
        //  fieldVo.setIsNull(sheetAt.getRow(row).getCell(17).toString());
        String tuominType = sheetAt.getRow(row).getCell(4).toString();
        if(null!=tuominType && !"null".equals(tuominType)){
            System.out.println("--189--fileldName=:"+fileldName+"|tuominType=:"+tuominType);
            //个人姓名-->个人客户姓名;个人证件号码-->证件号码;姓名-->个人客户姓名
            if("个人姓名".equals(tuominType) || "姓名".equals(tuominType)){
                tuominType="个人客户姓名";
            }else if("个人证件号码".equals(tuominType)){
                tuominType="证件号码";
            }else if("个人证件号".equals(tuominType)){
                tuominType="证件号码";
            }
        }

        fieldVo.setTuominType(tuominType);
        fieldVos.add(fieldVo);
    }
}
