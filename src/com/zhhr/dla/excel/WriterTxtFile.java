package com.zhhr.dla.excel;


import com.core.utils.FileUtils;
import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.commons.lang3.StringUtils;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class WriterTxtFile {
    public static void exportFile(String writerPath, List<DlaVo> dlaVos,String fileSeparator,String fileSuffix) {

        List<String> createsqlList = new ArrayList<>();
        for (DlaVo dlaVo : dlaVos) {
            //创建表前段语句放入最前
            String createSql = "CREATE TABLE " + dlaVo.getDataBase() + "." + dlaVo.getTableName() + " COMMENT '" + dlaVo.getTabelRemark() + "' (";
            List<String> fieldStrArrayList = new ArrayList<>();
            //主键拼接sql最后
            String priKeyStr = "";
            for (FieldVo fieldVo : dlaVo.getFieldVoList()) {

                String fieldStr = fieldVo.getFieldName() ;
                fieldStrArrayList.add(fieldStr);
            }
            String fieldJoinStr = StringUtils.join(fieldStrArrayList, fileSeparator);

            //createsqlList.add(createSql);
            System.out.println(">>fieldJoinStr=:"+fieldJoinStr);
            //-------------------------------------------------------------------------------------------------------------------start---------------------
            BufferedWriter bw = null;
            String tablePath = writerPath+"/"+dlaVo.getTableName()+fileSuffix;
            System.out.println(">>tablePath=:"+tablePath);
            try {
                bw = new BufferedWriter(new FileWriter(tablePath));
                    bw.write(fieldJoinStr);
                    bw.flush();
                bw.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            //-----------------------------------------------------------------------------------------------------------------end----------------------------

        }

    }


    public static void createFile(String writerPath,int colLength,String fileSeparator,String fileSuffix,String tableNmae){
        BufferedWriter bw = null;
        String tablePath = writerPath+"/"+tableNmae+fileSuffix;
        System.out.println(">>tablePath=:"+tablePath);
        try {
            bw = new BufferedWriter(new FileWriter(tablePath));

            StringBuffer str = new StringBuffer("");
            for(int i=1;i<=colLength;i++){
                str.append("COL"+i).append(fileSeparator);
            }
            String newStr = str.toString().substring(0,str.length()-1);
            System.out.println("newStr=:"+newStr);
            bw.write(newStr);
            bw.flush();
            bw.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    //生成header文件
   static void createHeader(){
       /* String readPath = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\DLA.xls";
        // String writerPath = "E:\\文档\\svndemo\\开发信息\\数据湖沙箱\\杨晓祥交接\\fileS2\\";
        String writerPath = "F:\\svndemo\\开发信息\\数据湖沙箱\\64号元管理系统表结构\\20230414\\fileS\\";

        List<DlaVo> dlaVoList = ReadExcelDLA.getDlaVoList(readPath);

        String fileSeparator = new String(new char[] {0x01});
        String fileSuffix= ".dat";
        // exportFile(writerPath, dlaVoList,fileSeparator,fileSuffix);
        String[] tables = {"O_COR_YYKK30PF","O_COR_SG10PF","O_COR_WKZF10PF","O_FDX_TBPRODUCT","O_CCS_ACCT","O_COR_SCD10PF","O_COR_SD1KXH",
                "O_COR_PAM10PF","O_PLO_BUSINESS_CONTRACT","O_PLO_LOAN_BALANCE","O_COR_CFCD20PF","O_COR_SPD10PF","O_COR_SYS20PF","O_COR_SA6FHZSNW",
                "O_COR_DPD020PF","O_COR_CFP030PF","O_COR_CFP010PF","O_COR_DRD20PF","O_COR_PRD10PF","O_COR_AQPF30"};

        for(String tableName:tables){
            createFile(writerPath,1,fileSeparator,fileSuffix,tableName);
            createFile(writerPath,1,fileSeparator,fileSuffix+".header",tableName);
        }*/
    }

    public static void main(String[] args) {
//delete from hd_table_task  where table_name like '%20230420%'   删掉任务
       // createHeader();
/*        String sourcefilepath="F:\\svndemo\\开发信息\\数据湖沙箱\\64号元管理系统表结构\\verf\\",newstr="",targetfilePath="";
        FileUtils FileUtils = new FileUtils();
        String newDate = "0230423";
        try {
            String[]  paths= FileUtils.batchImpData2(sourcefilepath);
            for(String path :paths){
                System.out.println(">path=:"+sourcefilepath+path);
                String content =  FileUtils.getFileContent(sourcefilepath+path);
                System.out.println(">content=:"+content);
                String date = content.split(" ")[3];
                String fileDate = path.split("_2")[1];
                System.out.println(">fileDate=:"+fileDate);
                String targetFileName = path.replace(fileDate,newDate+".verf");
                String targetFile = sourcefilepath.replace("verf","new")+targetFileName;
                FileUtils.createNewFile(targetFile);
                FileUtils.writeFileContent(targetFile,  content.replace(date,"2"+newDate));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }*/


       /* String content="DLA_DDP_O_COR_YYKK30PF_20230216.dat 35055 37 20230216";
        String date = content.split(" ")[3];
        System.out.println(date);
        String targetFile = sourcefilepath.replace("verf","new")+"aa.verf";
        FileUtils.createNewFile(targetFile);
        try {
            FileUtils.writeFileContent(sourcefilepath.replace("verf","new")+"aa.verf",  content.replace(date,"20230420"));
        } catch (IOException e) {
            e.printStackTrace();
        }*/
    }
}
