package com.zhhr.dla.excel.checkDSD;


import com.core.utils.FileUtils;
import com.core.utils.StringEncrypter;
import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.log4j.Logger;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.*;

public class DsdWriteFile {
    static Logger logger = Logger.getLogger(DsdWriteFile.class);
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

    /**
     * 路径递归方式获取文件名
     */
    public static String[] batchImpDatas(String pathString) {
      //  logger.info(" 路径获取文件名"+pathString);
        File file = new File(pathString);// 获取某个目录下的所有文件名

        List<String> files = new ArrayList();

        files = getFile(files,file,pathString);

        String[] toBeStored = new String[files.size()];
        files.toArray(toBeStored);


        return toBeStored;
    }
    public static List<String> getFile(List<String> files,File file,String pathString){
        File[] listFiles = file.listFiles();
        for (File fa : listFiles) {
            if(fa.isFile()){
              //  logger.info("fa.getAbsolutePath()=:"+fa.getAbsolutePath());
               // files.add(fa.getAbsolutePath().substring(pathString.length()));
                files.add(fa.getAbsolutePath());
            }else{
                getFile(files,fa,pathString);

            }
        }
        return files;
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
       /* if(null!=tuominType && !"null".equals(tuominType)){
            System.out.println("--189--fileldName=:"+fileldName+"|tuominType=:"+tuominType);
            //个人姓名-->个人客户姓名;个人证件号码-->证件号码;姓名-->个人客户姓名
            if("个人姓名".equals(tuominType) || "姓名".equals(tuominType)){
                tuominType="个人客户姓名";
            }else if("个人证件号码".equals(tuominType)){
                tuominType="证件号码";
            }else if("个人证件号".equals(tuominType)){
                tuominType="证件号码";
            }
        }*/
       // EDM	EAST5	EIE_50701_SXXXB	KHZJHM	个人证件号码或组织机构代码	CJRQ='20230930'

        String ownerName = sheetAt.getRow(row).getCell(1).toString();
        String sysCode = sheetAt.getRow(row).getCell(0).toString();
        String tableName = sheetAt.getRow(row).getCell(2).toString();
        fieldVo.setTuominType(tuominType);
        fieldVo.setOwnerName(ownerName);
        fieldVo.setSysName(sysCode);
        fieldVo.setTableName(tableName);
        fieldVos.add(fieldVo);
    }

    //Dla数据存储在list中。
    public static List<DlaVo> getDlaVoList230419(String path) {
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //使用map.get获取key是表名和表备注拼接。避免校验嵌套循环
        Map<String, List<FieldVo>> fieldMap = new HashMap<>();
        try {
            //xls   HSSFWorkbook;
            //xlsx XSSFWorkbook;

            // HSSFWorkbook wb = new HSSFWorkbook(new FileInputStream(file));
            XSSFWorkbook wb = new XSSFWorkbook(new FileInputStream(file));

           int sheetSize = wb.getNumberOfSheets();


            for(int i=0;i<sheetSize;i++){
                //  HSSFSheet sheetAt = wb.getSheetAt(0);
                XSSFSheet sheetAt = wb.getSheetAt(i);
                int lastRowNum = sheetAt.getLastRowNum();
                String sheetName = sheetAt.getSheetName();
                logger.info("lastRowNum=:"+lastRowNum);
                logger.info("sheetAt.getSheetName()=:"+sheetName);
                for (int row = 1; row < lastRowNum; row++) {

                    if(null == sheetAt.getRow(row)){
                        logger.info("--break--:");
                        break;
                    }
                    if(null == sheetAt.getRow(row).getCell(0) ||null == sheetAt.getRow(row).getCell(2)){
                        logger.info("--break--:");
                        break;
                    }
                    String key = sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(1).toString();
                    XSSFRow  XSSFRow= sheetAt.getRow(row);

                    String str = XSSFRow.getCell(0).toString() + "[]" + XSSFRow.getCell(1).toString() + "[]" + XSSFRow.getCell(2).toString()+ "[]" + XSSFRow.getCell(3).toString()+ "[]" + XSSFRow.getCell(4).toString();

//                  logger.info("-->str==:"+sheetName+str);

                  if(null == XSSFRow.getCell(0) || "".equals(XSSFRow.getCell(0).toString().trim())){
                      logger.info("--break--:");
                      break;
                  }else{

                  }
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

    private static   List<LinkedHashMap<String, String>> getYuanCon(Connection con,String sysName,String ownerName,String tableName,String colName){
        StringBuffer querySql = new StringBuffer();
        querySql.append("SELECT SCH.INSTANCE_CODE ownername,COL.string_12 mingan_type,SYS.INSTANCE_CODE sys_name,TAB.INSTANCE_CODE table_name,COL.INSTANCE_CODE columname  FROM ");
        querySql.append("T_MD_INSTANCE SYS,T_MD_INSTANCE SCH,T_MD_INSTANCE TAB,T_MD_INSTANCE COL ");
        querySql.append("WHERE SYS.INSTANCE_CODE = '"+sysName+"' ");
        querySql.append("AND SCH.INSTANCE_CODE = '"+ownerName+"' ");
        querySql.append("AND TAB.INSTANCE_CODE = '"+tableName+"' ");
        if(null!=colName && !"".equals(colName)){
            querySql.append(" AND COL.INSTANCE_CODE = '"+colName+"' ");
        }

        querySql.append("AND SCH.PARENT_ID = SYS.INSTANCE_ID ");
        querySql.append("AND TAB.PARENT_ID = SCH.INSTANCE_ID ");
        querySql.append(" AND COL.PARENT_ID = TAB.INSTANCE_ID ");
        StringBuffer append = querySql.append(" and substr(SYS.namespace, 1, 33) = '/j041a1529061459788f25c3e05e2f05a' ");
//        logger.info("querySql=:"+querySql);

        List<LinkedHashMap<String, String>> queryListMap=null;
        try {
            queryListMap = DBUtils.queryListMap(querySql.toString(),con);
        } catch (SQLException throwables) {
            throwables.printStackTrace();
        }

//        logger.info("query=:"+queryListMap.toString());

        return queryListMap;
    }

    public static List<ColumeInfo> getColumeInfo(String name1){
        String dsdCode = "";
/**
 * EDM	ODM	EAST_O_MBS_MB_TRANSATION_INFO	VIRTUALBRNO	null	DATA_DATE BETWEEN '20230925' AND '20230930'
 * EDM	EAST5	EIE_50701_SXXXB	KHZJHM	个人证件号码或组织机构代码	CJRQ='20230930'
 */
        List<ColumeInfo> ColumeInfoList = new ArrayList<ColumeInfo>();
        List<String> files = new ArrayList<>();
        int i=0;
        Map map = new HashMap<String,String>();
        String filePath ="";
        try{
            logger.info("name1=:"+name1);
                if(name1.indexOf(".xls")>=0 || name1.indexOf(".xlsx")>=0){
                    files.add(name1);
                }
            StringBuffer content = new StringBuffer("");
            for(String filePath1 :files){
                logger.info("filePath=:"+filePath1);
            }
            logger.info("=================");
            int a = 0;
            for(String filePath1 :files){
                a ++;
                logger.info("filePath=:"+filePath1);
                dsdCode =filePath1.split("\\\\")[4];
                List<DlaVo> dlaVoList = getDlaVoList230419(filePath1);
                for(int j=0;j<dlaVoList.size();j++){
                    List<FieldVo> FieldVoList = dlaVoList.get(j).getFieldVoList();
                    for(int n=0;n<FieldVoList.size();n++){
                        FieldVo FieldVo = FieldVoList.get(n);
                        content.append(dsdCode+","+FieldVo.getSysName()+","+FieldVo.getOwnerName()+","+FieldVo.getTableName()+","+FieldVo.getFieldName()+","+FieldVo.getTuominType()+"\n");
//                        logger.info(dsdCode+FieldVo.getOwnerName()+"|"+FieldVo.getTableName()+"|"+FieldVo.getFieldName()+"|"+FieldVo.getTuominType());
                        ColumeInfo columeInfo = new ColumeInfo();
                        columeInfo.setDsdCode(dsdCode);
                        columeInfo.setSysName(FieldVo.getSysName());
                        columeInfo.setOwnerName(FieldVo.getOwnerName());
                        columeInfo.setTableName(FieldVo.getTableName());
                        columeInfo.setTuominType(FieldVo.getTuominType());
                        columeInfo.setColName(FieldVo.getFieldName());
                        ColumeInfoList.add(columeInfo);
                    }
                }
            }
        }catch(Exception e){
            e.printStackTrace();
        }
        logger.info("完成！");
        return ColumeInfoList;
    }

    public static void main(String[] args) throws Exception {
        List<String> writeToDiskList = new ArrayList<String>();
       // String source_filesPath="F://2023//";
        String source_filesPath="F://DSDcompare//231104//231028-231104_bt_out.csv";


        FileUtils.deleteFile(source_filesPath);
        StringBuffer wirteFileSql = new StringBuffer("");

      //  wirteFileSql.append("select c.dsd_code A,'不同' B,d.xm_name C,d.createname D,c.tm_sys_code E,c.tm_schema F,c.tm_tablename G,c.tm_colname H,c.meta_mingan_type I,c.tm_mingan_type J ");
        //wirteFileSql.append("from hd_table_columns_dsd_check_task_9and10bak1 c,onlinedsd d where c.dsd_code= d.dsdcode and dsdcode like '202310%'  ");

      //  wirteFileSql.append("select dsdcode,'相同',xm_name,createname,jishuname from onlinedsd where dsdcode not in ");
      //  wirteFileSql.append(" ( ");
      //  wirteFileSql.append("        select DISTINCT A from ( ");


        wirteFileSql.append(" select c.dsd_code A,'不同' B,d.xm_name C,d.createname D,d.jishuname,c.tm_sys_code E,c.tm_schema F,c.tm_tablename G,c.tm_colname H,c.meta_colname,c.meta_mingan_type I,c.tm_mingan_type J ");
     //   wirteFileSql.append(" from hd_table_columns_dsd_check_task_7and8bak1 c,onlinedsd d where c.dsd_code= d.dsdcode and dsdcode like '202307%' ");
        wirteFileSql.append(" from hd_table_columns_dsd_check_task c,onlinedsd d where c.dsd_code= d.dsdcode ");
        wirteFileSql.append(" and (c.meta_mingan_type!='null' and (c.tm_mingan_type!='null' or c.tm_mingan_type!='非涉敏表')) ");
         // wirteFileSql.append(" union all ");
         //wirteFileSql.append(" select c.dsd_code A,'不同' B,d.xm_name C,d.createname D,c.tm_sys_code E,c.tm_schema F,c.tm_tablename G,c.tm_colname H,c.meta_colname,c.meta_mingan_type I,c.tm_mingan_type J ");
          //wirteFileSql.append(" from hd_table_columns_dsd_check_task_7and8bak1 c,onlinedsd d where c.dsd_code= d.dsdcode and dsdcode like '202307%' ");
           //wirteFileSql.append(" and c.meta_colname ='null' ");


      //  wirteFileSql.append("    ) aa  ");
       // wirteFileSql.append(")  ");

        logger.info(wirteFileSql.toString());


        Connection mysqlCon =ConnectionBroker.getMysqlConnection();

        List<LinkedHashMap<String, String>> list = DBUtils.queryListMap(wirteFileSql.toString(),mysqlCon);
        File file = new File(source_filesPath);
        logger.info(source_filesPath);
        if(null!=list && list.size()>=1){
            int i=0;

            for(LinkedHashMap<String, String> map :list){
                String maskedString = "";
                i++;
                for(Map.Entry<String,String> enty:map.entrySet()){
                    maskedString =  maskedString + enty.getValue()+",";
                }
                maskedString = maskedString.substring(0,maskedString.length()-1);
                writeToDiskList.add(maskedString);

                if(i%10000==0){
                    writeStringListToDisk(writeToDiskList,"GBK", file);
                }

            }


                writeStringListToDisk(writeToDiskList,"GBK", file);



        }

        logger.info("完成！");


    }



    /**
     * 根据字符串的数组和字符集，写入文件的对象
     * 向指定文件写数据
     */
    public static boolean writeStringListToDisk(List<String> list,String characterSet,File file){

        logger.info("写入文件的字符集characterSet=："+characterSet);
        boolean isSuccess = false;

        FileOutputStream fos = null;
        OutputStreamWriter osw = null;
        BufferedWriter bw = null;
        try {
            fos = new FileOutputStream(file.getAbsolutePath(),true);
            osw = new OutputStreamWriter(fos,characterSet);
            bw = new BufferedWriter(osw);
            for(int i =0;i<list.size();i++){
                //\r是回车 \n是换行
                //	bw.write(list.get(i)+"\r\n");
                //	bw.write(list.get(i)+"\r");
                bw.write(list.get(i)+"\n");
            }

            bw.flush();
            isSuccess = true;
        } catch (Exception e) {
            e.printStackTrace();
        }finally{
            if(null!=fos){
                try {
                    fos.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                fos = null;
            }
            if(null!=osw){
                try {
                    osw.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                osw = null;
            }
            if(null!=bw){
                try {
                    bw.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                bw = null;
            }
        }


        return isSuccess;
    }


    public static void inserDB(Connection con,Connection mysqlCon,List<ColumeInfo> list) throws Exception {

        if(null!=list){
            String sysName, ownerName, tableName, colName;
            for(ColumeInfo columeInfo:list){
//                logger.info(columeInfo.getDsdCode()+"|"+columeInfo.getSysName()+"|"+columeInfo.getOwnerName()+
//                        "|"+columeInfo.getTableName()+"|"+columeInfo.getColName()+"|"+columeInfo.getTuominType());
                sysName=columeInfo.getSysName();ownerName=columeInfo.getOwnerName();tableName=columeInfo.getTableName();colName=columeInfo.getColName();


                List<LinkedHashMap<String, String>> colList = getYuanCon(con,sysName, ownerName, tableName, colName);
                StringBuffer insertSql = new StringBuffer("");
                insertSql.append("insert into hd_table_columns_dsd_check_task values(");
                insertSql.append("'").append(columeInfo.getDsdCode()).append("',");// '导数单编号'
                insertSql.append("'").append(sysName).append("',");//'脱敏系统三位简称'
                insertSql.append("'").append(sysName).append("',");//'元系统三位简称',
                insertSql.append("'").append(ownerName).append("',");// '脱敏库名'
                insertSql.append("'").append(ownerName).append("',");//'元库名'
                insertSql.append("'").append(tableName).append("',");//'脱敏英文名'
                insertSql.append("'").append(tableName).append("',");//'meta_tablename元英文名'
                insertSql.append("'").append(tableName).append("',");//meta_tablename_zh`   '元中文名'

                if(null!=colList && colList.size()>=1){
                    for(LinkedHashMap<String, String> colMap:colList){
                        //{OWNERNAME=EDAODS, MINGAN_TYPE=null, SYS_NAME=EDA, TABLE_NAME=C_BD_YWFX_ACCTG_SUBJ, COLUMNAME=SUPER_ACCTG_SUBJ_NO}
                        //colMap.get("OWNERNAME"),colMap.get("MINGAN_TYPE"),colMap.get("SYS_NAME");
                        //       colMap.get("TABLE_NAME"),colMap.get("COLUMNAME"),colMap.get("SYS_NAME");
                        //logger.info();
/*DSD_CODE '导数单编号',`tm_SYS_CODE`   '脱敏系统三位简称',`meta_SYS_CODE`   '元系统三位简称',
  `tm_schema`   '脱敏库名',`meta_schema`   '元库名',`tm_tablename`  '脱敏英文名',
  `meta_tablename`   '元英文名',`meta_tablename_zh`   '元中文名',`tm_colname`  '脱敏字段英文名',
  `meta_colname`   '元字段英文名',`tm_mingan_type`   '脱敏_敏感类型',`meta_mingan_type`   '元_敏感类型'*/

                        if("NULL".equalsIgnoreCase(colName)){
                            colName = colMap.get("COLUMNAME");
                        }

                        insertSql.append("'").append(colName).append("',");//tm_colname'脱敏字段英文名'
                        StringBuffer insertSql1 = new StringBuffer("");
                        insertSql1.append(insertSql);
                      //  logger.info("insertSql=:"+insertSql1.toString());

                        String tm_TuominType= (null==columeInfo.getTuominType() || "非涉敏表".equals(columeInfo.getTuominType()))?"null":columeInfo.getTuominType();
                        String meta_MINGAN_TYPE= (null==colMap.get("MINGAN_TYPE"))?"null":colMap.get("MINGAN_TYPE");

                        insertSql1.append("'").append(colMap.get("COLUMNAME")).append("',");//`meta_colname`   '元字段英文名'
                        insertSql1.append("'").append(tm_TuominType).append("',");//`tm_mingan_type`   '脱敏_敏感类型'
                        insertSql1.append("'").append(meta_MINGAN_TYPE).append("')");//`meta_mingan_type`   '元_敏感类型'

                        if(!tm_TuominType.equals(meta_MINGAN_TYPE)){
            //                logger.info("tm_TuominType=:"+tm_TuominType+"|meta_MINGAN_TYPE="+meta_MINGAN_TYPE+ (!tm_TuominType.equals(meta_MINGAN_TYPE))+ "insertSql=:"+insertSql1.toString());
                            try {
                                DBUtils.executeSql(insertSql1.toString(), mysqlCon);
                            }catch(Exception e){
                            logger.error(insertSql1.toString()+e.getMessage());
                            }
                        }

                        insertSql1.setLength(0);
                    }
                }else{
                    insertSql.append("'").append(colName).append("',");//tm_colname'脱敏字段英文名'
                    StringBuffer insertSql1 = new StringBuffer("");
                    insertSql1.append(insertSql);
                    insertSql1.append("'null',");//`meta_colname`   '元字段英文名'
                    insertSql1.append("'").append(columeInfo.getTuominType()).append("',");//`tm_mingan_type`   '脱敏_敏感类型'
                    insertSql1.append("'null')");//`meta_mingan_type`   '元_敏感类型'
       //             logger.info("insertSql=:"+insertSql1.toString());
                            try{
                    DBUtils.executeSql(insertSql1.toString(),mysqlCon);
                            }catch(Exception e){
                                logger.error(insertSql1.toString()+e.getMessage());
                            }
                    insertSql1.setLength(0);
                }


            }
        }
    }

public static Connection getOBOracleConnection(){
    String ip="10.51.254.197", dataBaseName="BMT66", user="BMT66@bmt_pre19#SHUJU_GROUP", pass="BMT_dev@123!";
    int port=2883;
    Connection con=null;
    try {
        con = makeOBOracleConnection(ip,port,dataBaseName,user,pass);
    } catch (Exception e) {
        e.printStackTrace();
    }

    if(null!=con){
        logger.info("con is not null!");
    }else{
        logger.info("con is  null!");
    }

    return con;

}

    
    /**
     * oceanbaseOracle
     * @param sourceTargetId
     * @return
     * @throws Exception
     */
    public static Connection makeOBOracleConnection(String ip, int port,String dataBaseName, String user, String pass) throws  Exception {
        Connection conn = null;
        StringEncrypter stringEncrypter = new StringEncrypter("DESede");

        String url = "jdbc:oceanbase://"+ip+":"+port+"/"+dataBaseName+"?pool=false";

        String driName = "com.oceanbase.jdbc.Driver";

            logger.debug(url);
            Class.forName(driName);//指定连接类型
            conn = DriverManager.getConnection(url, user, pass);//获取连接
            logger.info("获取OBOracle数据库连接成功！！");

        return conn;
    }


}
