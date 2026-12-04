package com.zhhr.dla.excel;


import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.commons.lang3.StringUtils;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class WriterTxtSql {
    public static void exportSql(String writerPath, List<DlaVo> dlaVos) {

        List<String> createsqlList = new ArrayList<>();
        for (DlaVo dlaVo : dlaVos) {
            //创建表前段语句放入最前
            String createSql = "CREATE TABLE " + dlaVo.getDataBase() + "." + dlaVo.getTableName() + " COMMENT '" + dlaVo.getTabelRemark() + "' (";
            List<String> fieldStrArrayList = new ArrayList<>();
            //主键拼接sql最后
            String priKeyStr = "";
            for (FieldVo fieldVo : dlaVo.getFieldVoList()) {
                String isNullStr = " ";
                if (fieldVo.getIsNull().equals("NO")) {
                    isNullStr = " NOT NULL ";
                }
                if (fieldVo.getIsKey().equals("YES")) {
                    priKeyStr = "PARTITIONED BY (" + fieldVo.getFieldName() + ")";
                }
                String fieldStr = fieldVo.getFieldName() + " " + fieldVo.getFieldType() + isNullStr + " COMMENT '" + fieldVo.getFieldRemark() + "'";
                fieldStrArrayList.add(fieldStr);
            }
            String fieldJoinStr = StringUtils.join(fieldStrArrayList, ",");

            createSql = createSql + fieldJoinStr + ")" + priKeyStr+";";
            createsqlList.add(createSql);
            System.out.println(createSql);
        }
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(writerPath));
            for (String createSqlStr : createsqlList) {
                bw.write(createSqlStr);
                bw.newLine();
                bw.flush();
            }
            bw.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
       /* String readPath = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\DLA.xls";
        String writerPath = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\createSql.txt";
        List<DlaVo> dlaVoList = ReadExcelDLA.getDlaVoList(readPath);
        exportSql(writerPath, dlaVoList);*/
    }
}
