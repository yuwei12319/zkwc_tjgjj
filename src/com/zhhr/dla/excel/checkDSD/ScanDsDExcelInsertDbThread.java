package com.zhhr.dla.excel.checkDSD;

import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

public class ScanDsDExcelInsertDbThread extends Thread{

    static Logger logger = Logger.getLogger(ScanDsDExcelInsertDbThread.class);

    Connection OBCon =null;
    Connection mysqlCon =null;
    String path =null;
    int a =0;
    int all_length=0;
    String dsdCode = "";
    public ScanDsDExcelInsertDbThread(Connection OBCon, Connection mysqlCon, String path,
                                      int a, int all_length, String dsdCode){

        this.OBCon = OBCon;
        this.mysqlCon = mysqlCon;
        this.path = path;
        this.a = a;
        this.all_length = all_length;
        this.dsdCode = dsdCode;
    }


    public void run() {
//        logger.info("FROM["+a+"]START"+this.all_length +"path==:"+path+"");
        List<ColumeInfo> dsdlist = null;
        try{
            dsdlist = getColumeInfo( this.path,this.dsdCode);
        }catch(Exception e){
            logger.error(">>path==:" + this.path+e.getMessage());
            e.printStackTrace();
        }

        try {
            inserDB(this.OBCon,this.mysqlCon, dsdlist,this.path);
        } catch (Exception e) {
            e.printStackTrace();
        }

//        logger.info("FROM["+a+"]END"+this.all_length+"path==:"+path+"END!");
    }

    public static void inserDB(Connection OBCon, Connection mysqlCon, List<ColumeInfo> dsdlist,String dsdPath) throws Exception {

        int tuominCount = 0;

        if(null!=dsdlist){
            DBUtils.executeSql("update hd_scan_compare_all set all_count=all_count+"+dsdlist.size(),mysqlCon);
            String sysName, ownerName, tableName, colName;
            for(ColumeInfo DSDcolumeInfo:dsdlist){
                String tuominType = DSDcolumeInfo.getTuominType();
                if(null!=tuominType && !"NULL".equals(tuominType.toUpperCase())){
                    tuominCount = tuominCount+1;
                }
//                logger.info(columeInfo.getDsdCode()+"|"+columeInfo.getSysName()+"|"+columeInfo.getOwnerName()+
//                        "|"+columeInfo.getTableName()+"|"+columeInfo.getColName()+"|"+columeInfo.getTuominType());
                sysName=DSDcolumeInfo.getSysName();ownerName=DSDcolumeInfo.getOwnerName();tableName=DSDcolumeInfo.getTableName();colName=DSDcolumeInfo.getColName();

                List<LinkedHashMap<String, String>> scanColList = getScanTabCon(mysqlCon,sysName, ownerName, tableName, colName);

                //select sys_code,tab_name,col_name,scan_name,meta_name from error_tab where
                StringBuffer insertSql = new StringBuffer("");
                insertSql.append("insert into hd_table_columns_dsd_all_task values(");
                insertSql.append("'").append(DSDcolumeInfo.getDsdCode()).append("',");// '导数单编号'
                insertSql.append("'").append(sysName).append("',");//'脱敏系统三位简称'
                insertSql.append("'").append(sysName).append("',");//'元系统三位简称',
                insertSql.append("'").append(ownerName).append("',");// '脱敏库名'
                insertSql.append("'").append(ownerName).append("',");//'元库名'
                insertSql.append("'").append(tableName).append("',");//'脱敏英文名'
                insertSql.append("'").append(tableName).append("',");//'meta_tablename元英文名'
                insertSql.append("'").append(tableName).append("',");//meta_tablename_zh` '元中文名'

                if(null!=scanColList && scanColList.size()>=1){    //扫描结果数据里不为空！
                    for(LinkedHashMap<String, String> scanColMap1:scanColList){
                        //                     logger.info("表名"+tableName+"|列名:"+colName+"|表名"+scanColMap1.get("tab_name")+"|列名"+scanColMap1.get("col_name"));
                        String scanColName = scanColMap1.get("col_name");
                        List<LinkedHashMap<String, String>> metaColList = getYuanCon(OBCon,sysName, ownerName, tableName, scanColName);
                        String metaMingan = "";
                    if(null == metaColList || metaColList.size()<=0){

                    }else{
                        /*ownername,mingan_type,sys_name,table_name,columname*/
                        LinkedHashMap<String, String> metaColMap = metaColList.get(0);
                        metaMingan = metaColMap.get("MINGAN_TYPE");

                    }

                        //   logger.info("colMap1==:"+colMap1.toString());
//sys_code,tab_name,col_name,scan_name
                        StringBuffer insertSql1 = new StringBuffer("");
                        insertSql1.append(insertSql);
                        //   insertSql.setLength(0);
                        //  logger.info("insertSql=:"+insertSql1.toString());
                        //   String tm_TuominType=
                        //           (null==columeInfo.getTuominType() || "????????".equals(columeInfo.getTuominType()))?"NULL":columeInfo.getTuominType();
                        //   String meta_MINGAN_TYPE= (null==colMap.get("MINGAN_TYPE"))?"null":colMap.get("MINGAN_TYPE");



                        if(null!=scanColMap1.get("scan_name")
                                && !"null".equals("scan_name") && scanColName.equals(colName)){
                            insertSql1.append("'").append(scanColName).append("',");//tm_colname'????????????'/??????
                            insertSql1.append("'").append(colName).append("',");//`meta_colname`   '?????????'
                            insertSql1.append("'").append(DSDcolumeInfo.getTuominType()).append("',");//`tm_mingan_type`   'J????_????????'
                            insertSql1.append("'").append(metaMingan).append("',");//`meta_mingan_type`   'I?_????????'
                            //System.out.println("---->metaMingan===:"+metaMingan+"|DSDMinGan==:"+DSDcolumeInfo.getTuominType()+"|scan_name==:"+scanColMap1.get("scan_name"));
                            logger.info(dsdPath+"|表名"+tableName+"|导数单列名:"+colName+"|扫描字段scanColName=:"+scanColName+"|---->metaMingan===:"+metaMingan+"|DSDMinGan==:"+DSDcolumeInfo.getTuominType()+"|scan_name==:"+scanColMap1.get("scan_name"));
                        }else if("非涉敏表".equals(DSDcolumeInfo.getTuominType())){
                            insertSql1.append("'").append(scanColName).append("',");//tm_colname'????????????'/??????
                            insertSql1.append("'").append(colName).append("',");//`meta_colname`   '?????????'

                            insertSql1.append("'").append(DSDcolumeInfo.getTuominType()).append("',");//`tm_mingan_type`   'J????_????????'
                            insertSql1.append("'").append(metaMingan).append("',");//`meta_mingan_type`   'I?_????????'
                            logger.info(dsdPath+"|表名"+tableName+"|导数单列名:"+colName+"|扫描字段scanColName=:"+scanColName+"|---->metaMingan===:"+metaMingan+"|DSDMinGan==:"+DSDcolumeInfo.getTuominType()+"|scan_name==:"+scanColMap1.get("scan_name"));
                        }else{
                            insertSql1.append("'").append(scanColName).append("',");//tm_colname'????????????'/??????
                            insertSql1.append("'").append(colName).append("',");//`meta_colname`   '?????????'
                            insertSql1.append("'").append(DSDcolumeInfo.getTuominType()).append("',");//`tm_mingan_type`   'J????_????????'
                            insertSql1.append("'").append(metaMingan).append("',");//`meta_mingan_type`   'I?_????????'
                           // logger.info(dsdPath+"|表名"+tableName+"|导数单列名:"+colName+"|扫描字段scanColName=:"+scanColName+"|---->metaMingan===:"+metaMingan+"|DSDMinGan==:"+DSDcolumeInfo.getTuominType()+"|scan_name==:"+scanColMap1.get("scan_name"));
                        }


                        insertSql1.append("'").append(scanColMap1.get("scan_name")).append("')");//`scan_mingan_type`   'K???_????????'


                        String  insertAllSql = insertSql1.toString().replace("hd_table_columns_dsd_check_task","hd_table_columns_dsd_all_task");
                        try {
//                               logger.info("---->"+colMap1.get("meta_name")+"|"+colMap1.get("scan_name"));

                            if(null!=scanColMap1.get("scan_name")
                                    && !"null".equals("scan_name") && scanColName.equals(colName)){
                                DBUtils.executeSql(insertAllSql, mysqlCon);
                            }else if("非涉敏表".equals(DSDcolumeInfo.getTuominType())){
                                DBUtils.executeSql(insertAllSql, mysqlCon);
                            }else{

                                //  DBUtils.executeSql(insertAllSql, mysqlCon);
                            }


                            //    DBUtils.executeSql(insertAllSql, mysqlCon);
                        }catch(Exception e){
                            logger.error(insertSql1.toString()+e.getMessage());
                        }
                        insertSql1.setLength(0);
                    }
                }else{
//                    logger.info("sysName=:"+sysName+"|ownerName=:"+ownerName+"|tableName=:"+tableName+"|colName=:"+colName);
                }
            }
            DBUtils.executeSql("update hd_scan_compare_all set min_count=min_count+"+tuominCount,mysqlCon);
        }
  //      logger.info("check_inserDB_end!");
    }

    public static List<ColumeInfo> getColumeInfo(String name1,String dsdCode){
        //    String dsdCode = "";
/**
 * EDM	ODM	EAST_O_MBS_MB_TRANSATION_INFO	VIRTUALBRNO	null	DATA_DATE BETWEEN '20230925' AND '20230930'
 * EDM	EAST5	EIE_50701_SXXXB	KHZJHM	???????????????????????	CJRQ='20230930'
 */
        List<ColumeInfo> ColumeInfoList = new ArrayList<ColumeInfo>();
        List<String> files = new ArrayList<>();
        int i=0;
        Map map = new HashMap<String,String>();
        String filePath ="";
        try{
//            logger.info("name1=:"+name1);
            if(name1.indexOf(".xls")>=0 || name1.indexOf(".xlsx")>=0){
                files.add(name1);
            }
            StringBuffer content = new StringBuffer("");
//            logger.info("=================");
            int a = 0;
            int all_length = files.size();
            for(String filePath1 :files){
                a ++;
//                logger.info("filePath=:"+filePath1);
                //dsdCode =filePath1.split("\\\\")[4];
                List<DlaVo> dlaVoList = null;
                if(filePath1.endsWith(".xlsx")){
                    dlaVoList  = getDlaVoList230419(filePath1);
                }else{//.xls
                    dlaVoList = getDlaVoListXls(filePath1);
                }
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
//        logger.info("????");
        return ColumeInfoList;
    }


    //Dla????洢??list?С?
    public static List<DlaVo> getDlaVoList230419(String path) {
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //???map.get???key?????????????????У????????
        Map<String, List<FieldVo>> fieldMap = new HashMap<>();
        try {
            //xls   HSSFWorkbook;
            //xlsx XSSFWorkbook;

            // HSSFWorkbook wb = new HSSFWorkbook(new FileInputStream(file));
            XSSFWorkbook wb = null;
            try{
                wb = new XSSFWorkbook(new FileInputStream(file));
            }catch(Exception e){
                logger.error("Exception path=??"+path);
            }

            int sheetSize = wb.getNumberOfSheets();

            for(int i=0;i<sheetSize;i++){
                //  HSSFSheet sheetAt = wb.getSheetAt(0);
                XSSFSheet sheetAt = wb.getSheetAt(i);
                int lastRowNum = sheetAt.getLastRowNum();
                String sheetName = sheetAt.getSheetName();
//                logger.info("lastRowNum=:"+lastRowNum);
                //              logger.info("sheetAt.getSheetName()=:"+sheetName);
                for (int row = 1; row < lastRowNum; row++) {

                    if(null == sheetAt.getRow(row)){
                        //                      logger.info("--break--:");
                        break;
                    }
                    if(null == sheetAt.getRow(row).getCell(0) ||null == sheetAt.getRow(row).getCell(2)){
//                        logger.info("--break--:");
                        break;
                    }
                    String key = sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(1).toString();
                    XSSFRow XSSFRow= sheetAt.getRow(row);

                    String str = XSSFRow.getCell(0).toString() + "[]" + XSSFRow.getCell(1).toString() + "[]" + XSSFRow.getCell(2).toString()+ "[]" + XSSFRow.getCell(3).toString()+ "[]" + XSSFRow.getCell(4).toString();

//                  logger.info("-->str==:"+sheetName+str);

                    if(null == XSSFRow.getCell(0) || "".equals(XSSFRow.getCell(0).toString().trim())){
                        //                      logger.info("--break--:");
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


        } catch (Exception e) {
            logger.error("????"+path);
            e.printStackTrace();
        }
        //?????????List<DlaVo> dlaVos ??????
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


    //Dla????洢??list?С?
    public static List<DlaVo> getDlaVoListXls(String path) {
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //???map.get???key?????????????????У????????
        Map<String, List<FieldVo>> fieldMap = new HashMap<>();
        try {
            //xls   HSSFWorkbook;
            //xlsx XSSFWorkbook;

            // HSSFWorkbook wb = new HSSFWorkbook(new FileInputStream(file));
            HSSFWorkbook  wb = null;
            try{
                wb = new HSSFWorkbook(new FileInputStream(file));
            }catch(Exception e){
                logger.error("Exception path=??"+path);
            }

            int sheetSize = wb.getNumberOfSheets();

            for(int i=0;i<sheetSize;i++){
                //  HSSFSheet sheetAt = wb.getSheetAt(0);
                HSSFSheet sheetAt = wb.getSheetAt(i);
                int lastRowNum = sheetAt.getLastRowNum();
                String sheetName = sheetAt.getSheetName();
//                logger.info("lastRowNum=:"+lastRowNum);
                //              logger.info("sheetAt.getSheetName()=:"+sheetName);
                for (int row = 1; row < lastRowNum; row++) {

                    if(null == sheetAt.getRow(row)){
                        //                      logger.info("--break--:");
                        break;
                    }
                    if(null == sheetAt.getRow(row).getCell(0) ||null == sheetAt.getRow(row).getCell(2)){
//                        logger.info("--break--:");
                        break;
                    }
                    String key = sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(2).toString() + "[]" + sheetAt.getRow(row).getCell(1).toString();
                    HSSFRow XSSFRow= sheetAt.getRow(row);

                    String str = XSSFRow.getCell(0).toString() + "[]" + XSSFRow.getCell(1).toString() + "[]" + XSSFRow.getCell(2).toString()+ "[]" + XSSFRow.getCell(3).toString()+ "[]" + XSSFRow.getCell(4).toString();

//                  logger.info("-->str==:"+sheetName+str);

                    if(null == XSSFRow.getCell(0) || "".equals(XSSFRow.getCell(0).toString().trim())){
                        //                      logger.info("--breakScanResultExportController--:");
                        break;
                    }else{

                    }
                    List<FieldVo> fieldVos = fieldMap.get(key);
                    if (fieldVos != null) {
                        //getFieldVo230419(sheetAt, row, fieldVos);
                        getFieldVo(sheetAt, row, fieldVos);
                    } else {
                        fieldVos = new ArrayList<>();
                        //getFieldVo230419(sheetAt, row, fieldVos);
                        getFieldVo(sheetAt, row, fieldVos);
                    }
                    fieldMap.put(key, fieldVos);
                }
            }


        } catch (Exception e) {
            logger.error("????"+path);
            e.printStackTrace();
        }
        //?????????List<DlaVo> dlaVos ??????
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

    //??????vo???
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
        //系统英文名	库名	表名	字段名		涉敏类型	数据日期
        String tuominType = sheetAt.getRow(row).getCell(4).toString();
       /* if(null!=tuominType && !"null".equals(tuominType)){
            System.out.println("--189--fileldName=:"+fileldName+"|tuominType=:"+tuominType);
            //????????-->??????????;???????????-->???????;????-->??????????
            if("????????".equals(tuominType) || "????".equals(tuominType)){
                tuominType="??????????";
            }else if("???????????".equals(tuominType)){
                tuominType="???????";
            }else if("?????????".equals(tuominType)){
                tuominType="???????";
            }
        }*/
        // EDM	EAST5	EIE_50701_SXXXB	KHZJHM	???????????????????????	CJRQ='20230930'

        String ownerName = sheetAt.getRow(row).getCell(1).toString();
        String sysCode = sheetAt.getRow(row).getCell(0).toString();
        String tableName = sheetAt.getRow(row).getCell(2).toString();
        fieldVo.setTuominType(tuominType);
        fieldVo.setOwnerName(ownerName);
        fieldVo.setSysName(sysCode);
        fieldVo.setTableName(tableName);
        fieldVos.add(fieldVo);
    }



    //??????vo???
    private static void getFieldVo(HSSFSheet sheetAt, int row, List<FieldVo> fieldVos) {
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
     //   系统英文名	库名	表名	字段名	涉敏类型	数据日期

        String tuominType = sheetAt.getRow(row).getCell(4).toString();
       /* if(null!=tuominType && !"null".equals(tuominType)){
            System.out.println("--189--fileldName=:"+fileldName+"|tuominType=:"+tuominType);
            //????????-->??????????;???????????-->???????;????-->??????????
            if("????????".equals(tuominType) || "????".equals(tuominType)){
                tuominType="??????????";
            }else if("???????????".equals(tuominType)){
                tuominType="???????";
            }else if("?????????".equals(tuominType)){
                tuominType="???????";
            }
        }*/
        // EDM	EAST5	EIE_50701_SXXXB	KHZJHM	???????????????????????	CJRQ='20230930'

        String ownerName = sheetAt.getRow(row).getCell(1).toString();
        String sysCode = sheetAt.getRow(row).getCell(0).toString();
        String tableName = sheetAt.getRow(row).getCell(2).toString();
        fieldVo.setTuominType(tuominType);
        fieldVo.setOwnerName(ownerName);
        fieldVo.setSysName(sysCode);
        fieldVo.setTableName(tableName);
        fieldVos.add(fieldVo);
    }


    private static   List<LinkedHashMap<String, String>> getYuanCon(Connection con,String sysName,String ownerName,String tableName,String colName){
        StringBuffer querySql = new StringBuffer();
        querySql.append("SELECT SCH.INSTANCE_CODE ownername,COL.string_12 mingan_type,SYS.INSTANCE_CODE sys_name," +
                "TAB.INSTANCE_CODE table_name,COL.INSTANCE_CODE columname  FROM ");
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
    private static   List<LinkedHashMap<String, String>> getScanTabCon(Connection con,String sysName,String ownerName,String tableName,String colName){
        StringBuffer querySql = new StringBuffer();


        querySql.append("select sys_code,tab_name,col_name,scan_name,meta_name from error_tab where ");

        querySql.append(" sys_code = '"+sysName+"' ");

        querySql.append(" and tab_name = '"+tableName+"' ");
        //  querySql.append(" and col_name = '"+colName+"' ");


        List<LinkedHashMap<String, String>> queryListMap=null;
        try {
            queryListMap = DBUtils.queryListMap(querySql.toString(),con);
        } catch (SQLException throwables) {
            throwables.printStackTrace();
        }

//        logger.info("query=:"+queryListMap.toString());

        return queryListMap;
    }



    public static void main(String[] arg){
        //'MAX_QUOTA' and table_view_code='O_NPL_NL_RISK_RP_INFO';
//F:\DSDcompare\240407\202404\20240402210237.xlsx
        String path = "F:\\DSDcompare\\240407\\202404\\20240402210237.xlsx";
        List<ColumeInfo> dsdlist = null;
        String dsdCode = "123";
        try{
            dsdlist = getColumeInfo( path,dsdCode);
            for(ColumeInfo col:dsdlist){
                logger.info(col.getSysName()+"|"+col.getTableName()+"|"+col.getColName()+"|"+col.getTuominType());
            }

        }catch(Exception e){
            logger.error(">>path==:" + path+e.getMessage());
            e.printStackTrace();
        }

       String sysName = "DLA",ownerName="ODS",tableName="O_OBP_BUSINESS_DUEBILL",colName="ATTRIBUTE2";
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
        System.out.println("=:"+append);

    }
}
