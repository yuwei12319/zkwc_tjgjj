package com.zhhr.dla.excel.checkDSD;


import com.alibaba.fastjson.JSONObject;
import com.core.utils.FileUtils;
import com.core.utils.StringEncrypter;
import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 通过
 * 敏感信息质量报告清单-20240402.xls
 * 获取真实的元数据涉敏类型
 */
public class AutoGetMetaMingan240409 {
    static Logger logger = Logger.getLogger(AutoGetMetaMingan240409.class);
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


    /**
     * 1.获取导数单对应的附件信息：
     * select DSDCODE,max(savefile) savefile,sourcefile from (
     * select d.DSDCODE,f.FLOWPOINT,a.savefile,sourcefile,w.NODEID,w.NODENAME,a.id,a.donetime
     * from eform_attach a,eform_data f,wf_done w,a_daoshudan d
     * where f.id = a.fid and
     *  w.instanceid=d.instanceid and f.instanceid =  w.instanceid and w.nodename='完善导数单(技术经理)'
     *   and d.DSDCODE >='20231028'
     * ) aa
     * GROUP BY sourcefile,DSDCODE  order by DSDCODE
     *
     * 2.获取导数对应的人员信息
     * yuw#zhhr@select aa.dsdcode,aa.createname,IFNULL(s.shiname,'null') shiname,xm_sss,aa.actorname from (
     * select a.dsdcode,xm_sss,createname,createtime,b.actorname from a_daoshudan a,
     * (select instanceid,max(actorname) actorame,max(assigner) from wf_done where nodename='完善导数单(技术经理)' group by instanceid) b
     * where a.instanceid=b.instanceid  and  a.dsdcode>='20231028'
     * ) aa left join a_bas_shiinfo s on aa.xm_sss = s.shicode order by aa.dsdcode desc
     * @param args
     * @throws Exception
     */
    public static void main(String[] args) throws Exception {
        Connection mysqlCon =ConnectionBroker.getMysqlConnection();
        Connection OBCon =getOBOracleConnection();
        List<ColumeInfo> dsdlist = null;
        String path = "F:\\DSDcompare\\240416\\敏感信息质量报告清单-20240409.xlsx";
        String dsdCode = "";
        try{
            dsdlist = getColumeInfo( path,dsdCode);
            logger.info("dsdlist.size()=:"+dsdlist.size());
            for(ColumeInfo col:dsdlist){
            //   logger.info(col.getSysName()+"|"+col.getOwnerName()+"|"+col.getTableName()+"|"+col.getColName()+"|"+col.getTuominType());
                //O_ATM_MACHINE_APPLY
                String tableName = col.getTableName().substring(6);
                //System.out.println(">tableName=:"+tableName);
               // List<LinkedHashMap<String, String>>  metaColList = getYuanCon(OBCon,col.getSysName(),null,tableName,col.getColName());
               //List<LinkedHashMap<String, String>>  metaColList = getYuanCon(OBCon,"DLA",col.getOwnerName(),col.getTableName(),col.getColName());
                List<LinkedHashMap<String, String>>  metaColList = getYuanCon(OBCon,"DLA","ODS",col.getTableName(),col.getColName());

                if(null == metaColList || metaColList.size()<=0){
                    System.out.println(col.getTableName()+","+col.getColName()+","+"NULL");
                }else{
                    /*ownername,mingan_type,sys_name,table_name,columname*/
                    LinkedHashMap<String, String> metaColMap = metaColList.get(0);
                 //   System.out.println("-->"+col.getTableName()+","+col.getColName()+","+metaColMap.get("MINGAN_TYPE"));
                    System.out.println(metaColMap.get("MINGAN_TYPE"));

                }

            }
        }catch(Exception e){
            logger.error(">>path==:" + path+e.getMessage());
            e.printStackTrace();
        }
        String dsdDate = "240407";
      //---------------------------------------------------start-------------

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
                System.out.println("filePath1==:"+filePath1);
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
    public static List<DlaVo> getDlaVoListXls(String path) {
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //???map.get???key?????????????????У????????
        Map<String, List<FieldVo>> fieldMap = new LinkedHashMap<>();
        try {
            //xls   HSSFWorkbook;
            //xlsx XSSFWorkbook;

            // HSSFWorkbook wb = new HSSFWorkbook(new FileInputStream(file));
            HSSFWorkbook wb = null;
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
    private static void getFieldVo(HSSFSheet sheetAt, int row, List<FieldVo> fieldVos) {
        FieldVo fieldVo = new FieldVo();
        String fileldName = sheetAt.getRow(row).getCell(6).toString();
        fieldVo.setFieldName(fileldName);



        String ownerName = sheetAt.getRow(row).getCell(0).toString();
        String sysCode = sheetAt.getRow(row).getCell(2).toString();
        String tableName = sheetAt.getRow(row).getCell(4).toString();
        String tuominType = sheetAt.getRow(row).getCell(9).toString();


        fieldVo.setTuominType(tuominType);
        fieldVo.setOwnerName(ownerName);
        fieldVo.setSysName(sysCode);
        fieldVo.setTableName(tableName);
        fieldVos.add(fieldVo);
    }
    public static void exportDsdComPare(String source_filesPath) throws Exception {
        List<String> writeToDiskList = new ArrayList<String>();
        // String source_filesPath="F://2023//";
        FileUtils.deleteFile(source_filesPath);
        StringBuffer wirteFileSql = new StringBuffer("");
        //元数据涉敏类型	导数单涉敏类型	  扫描确认涉敏类型
        wirteFileSql.append("select distinct dsd_code A ,'不同' B,xm_name C ,d.createname D,d.jishuname,c.tm_sys_code E,c.tm_schema F,c.tm_tablename G,c.tm_colname H,c.meta_colname,c.meta_mingan_type I,c.tm_mingan_type J,c.scam_ming_type K   \n" +
                "\n" +
                "from hd_table_columns_dsd_all_task c, onlinedsd d where c.dsd_code=d.dsdcode  and c.meta_colname = c.tm_colname " +
                "and c.tm_mingan_type != c.scam_ming_type ");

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
                    writeToDiskList = new ArrayList<String>();
                }

            }

            writeStringListToDisk(writeToDiskList,"GBK", file);

        }

        writeToDiskList = new ArrayList<String>();
        String allCountSql = " select all_count from hd_scan_compare_all";
        long allCount = DBUtils.queryCount(allCountSql,mysqlCon);
        writeToDiskList.add("总字段数："+allCount+"");

        String minganCountSql = "select min_count from hd_scan_compare_all";

        long minganCount =DBUtils.queryCount(minganCountSql,mysqlCon);
        writeToDiskList.add("总涉敏字段数："+minganCount+"");

        String butongCountSql = " select count(1) from (select distinct * from hd_table_columns_dsd_all_task where   tm_mingan_type !=  scam_ming_type ) aa ";

        long butongCount =DBUtils.queryCount(butongCountSql,mysqlCon);
        writeToDiskList.add("不同敏字段数："+butongCount+"");

        writeStringListToDisk(writeToDiskList,"GBK", file);
        logger.info("finish！");
    }

    public static void check(String source_filesPath) throws Exception {
        // String source_filesPath="F://2023//";
        // String name1 = "F:\\2023//1018\\2023101805\\导数单-管会-第四组基金补录手续费-1018（LL）V1.0.xlsx";
        //F:\2023\1016\2023101605\脱敏单01.xlsx
        String[]    str =   batchImpDatas(source_filesPath);
        logger.info(">>str.length==:"+str.length);

        Connection OBCon =getOBOracleConnection();
        Connection mysqlCon =ConnectionBroker.getMysqlConnection();
        String dsdfileSql = "select file_path,dsd_code from dsd_file";
        List<LinkedHashMap<String, String>> dsdFileList =   DBUtils.queryListMap(dsdfileSql,mysqlCon);
        Map dsdFileMap = new HashMap();
        Map fileMap = new HashMap();
        for(LinkedHashMap map: dsdFileList){
            String file_path =  (String)map.get("file_path");
            String dsd_code =  (String)map.get("dsd_code");
            //  System.out.println(file_path+"|"+dsd_code+file_path.split("/")[1]);
            dsdFileMap.put(file_path.split("/")[1],dsd_code);
            fileMap.put(file_path.split("/")[1],file_path.split("/")[1]);
            //202310/20231031085215.xls|2023103003
            //202311/20231101101119.xlsx|2023103004
        }


        //------------多线程并发扫描加同步-------start------------------------------------------
        ExecutorService service = Executors.newFixedThreadPool(10);

        int a = 0;
        int all_length = str.length;
        for(String path:str) {
            a++;
//            logger.info("path=:"+path);
            String fileName = path.split("\\\\")[4];
            if(fileMap.get(fileName)!=null){
//                   logger.info("path!=null=:"+fileName+"|dsdCode=:"+dsdFileMap.get(fileName));
                ScanDsDExcelInsertDbThread fs = new ScanDsDExcelInsertDbThread(OBCon,mysqlCon,path,a,all_length,(String)dsdFileMap.get(fileName));
                service.execute(fs);
            }else{
                //  logger.info("path==null=:"+fileName);
            }


        }
logger.info("service.execute_end!");
        service.shutdown();
        while (true) {
            if (service.isTerminated()) {
                break;
            }
            try {
                Thread.sleep(20000);
                logger.info("----------------------");
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        logger.info(">>check_end!");
        //-----------多线程并发扫描加同步-------end--------------------------------------------------
    }

    public static void insertRenYuan(String fileName) throws Exception {

        BufferedInputStream bis = null;
        BufferedReader reader   = null;
        InputStreamReader inputStreamReader = null;
        bis = new BufferedInputStream(new FileInputStream(new File(fileName)));
        try {

            inputStreamReader =  new InputStreamReader(bis, "GBK");

            //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
            reader  = new BufferedReader(inputStreamReader, 10 * 1024 * 1024);//200M缓存
        }catch (Exception e) {
            e.printStackTrace();
        }
        String line = "";
        StringBuffer StrBufer = new StringBuffer();

      /*  dsdcode                   dsdcode
                xm_sss              xm_sss
        xm_name                   shiname
                createname          createname
        jishuname                 actorname
                aa1
        aa2*/
        Connection mysqlCon =ConnectionBroker.getMysqlConnection();



        while((line = reader.readLine()) != null){
            StrBufer.append("insert into onlinedsd values(");
            // System.out.println(line);
            if(line.endsWith(",")){
                JSONObject jsonObject = JSONObject.parseObject(line.substring(0,line.length()-1));
                String dsdcode = (String)jsonObject.get("dsdcode"),xm_sss=(String)jsonObject.get("xm_sss"),xm_name=(String)jsonObject.get("shiname")
                        ,createname=(String)jsonObject.get("createname") ,jishuname=(String)jsonObject.get("actorname");
                xm_name=(String)jsonObject.get("shiname");
                StrBufer.append("'"+dsdcode+"','").append(xm_sss+"','").append(xm_name+"','").append(createname+"','").append(jishuname+"','','');");

            //    System.out.println(StrBufer);

                DBUtils.executeSql(StrBufer.toString(), mysqlCon);
                StrBufer.setLength(0);
            }else{
                JSONObject jsonObject = JSONObject.parseObject(line);
                String dsdcode = (String)jsonObject.get("dsdcode"),xm_sss=(String)jsonObject.get("xm_sss"),xm_name=(String)jsonObject.get("shiname")
                        ,createname=(String)jsonObject.get("createname") ,jishuname=(String)jsonObject.get("actorname");
                xm_name=(String)jsonObject.get("shiname");
                StrBufer.append("'"+dsdcode+"','").append(xm_sss+"','").append(xm_name+"','").append(createname+"','").append(jishuname+"','','');");
           //     System.out.println(StrBufer);
                DBUtils.executeSql(StrBufer.toString(), mysqlCon);
                StrBufer.setLength(0);
            }
        }
    }
    public static void insertDsdFiles(String fileName) throws Exception {
        BufferedInputStream bis = null;
        BufferedReader reader   = null;
        InputStreamReader inputStreamReader = null;
        bis = new BufferedInputStream(new FileInputStream(new File(fileName)));
        try {

            inputStreamReader =  new InputStreamReader(bis, "GBK");

            //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
            reader  = new BufferedReader(inputStreamReader, 10 * 1024 * 1024);//200M缓存
        }catch (Exception e) {
            e.printStackTrace();
        }
        String line = "";
        StringBuffer StrBufer = new StringBuffer();

        Connection mysqlCon =ConnectionBroker.getMysqlConnection();



        while((line = reader.readLine()) != null){
            StrBufer.append("insert into dsd_file values(");
            // System.out.println(line);
            if(line.endsWith(",")){
                JSONObject jsonObject = JSONObject.parseObject(line.substring(0,line.length()-1));
                String dsdcode = (String)jsonObject.get("DSDCODE"),savefile=(String)jsonObject.get("savefile"),sourcefile=(String)jsonObject.get("sourcefile");
                StrBufer.append("'"+dsdcode+"','").append(savefile+"','").append(sourcefile+"');");

           //     System.out.println(StrBufer);
                DBUtils.executeSql(StrBufer.toString(), mysqlCon);
                StrBufer.setLength(0);
            }else{
                JSONObject jsonObject = JSONObject.parseObject(line);
                String dsdcode = (String)jsonObject.get("DSDCODE"),savefile=(String)jsonObject.get("savefile"),sourcefile=(String)jsonObject.get("sourcefile");
                StrBufer.append("'"+dsdcode+"','").append(savefile+"','").append(sourcefile+"');");
          //      System.out.println(StrBufer);
                DBUtils.executeSql(StrBufer.toString(), mysqlCon);
                StrBufer.setLength(0);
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


    public static void insertScan(String fileName) throws Exception {

        BufferedInputStream bis = null;
        BufferedReader reader   = null;
        InputStreamReader inputStreamReader = null;
        bis = new BufferedInputStream(new FileInputStream(new File(fileName)));

        Connection mysqlCon =ConnectionBroker.getMysqlConnection();

        try {

            inputStreamReader =  new InputStreamReader(bis, "GBK");

            //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
            reader  = new BufferedReader(inputStreamReader, 10 * 1024 * 1024);//200M缓存
        }catch (Exception e) {
            e.printStackTrace();
        }
        String line = "";
        StringBuffer StrBufer = new StringBuffer();

        while((line = reader.readLine()) != null){
            // System.out.println("line=:"+line);
            String sysCode = line.split(",")[0].replace("'","").trim();
            String dlaTabCode = line.split(",")[1].trim();
            String tabCode = dlaTabCode.substring(6);
            String colCode = line.split(",")[2].trim();
            String scanMin = line.split(",")[3].trim();
            String metaMin = line.split(",")[4].trim();
            //  System.out.println("sysCode=:"+sysCode+"|dlaTabCode=:"+dlaTabCode+"|tabCode=:"+tabCode);

            if("DLA".equals(sysCode)){
                StrBufer.append("insert into error_tab values('");
                StrBufer.append(sysCode+"','"+dlaTabCode+"','"+colCode+"','"+scanMin+"','"+metaMin+"');");
            }else{
                StrBufer.append("insert into error_tab values('");
                StrBufer.append(sysCode+"','"+tabCode+"','"+colCode+"','"+scanMin+"','"+metaMin+"');");
            }

      //      System.out.println(StrBufer.toString());

            DBUtils.executeSql(StrBufer.toString(), mysqlCon);
            StrBufer.setLength(0);

        }





        while((line = reader.readLine()) != null){
            StrBufer.append("insert into onlinedsd values(");
            // System.out.println(line);
            if(line.endsWith(",")){
                JSONObject jsonObject = JSONObject.parseObject(line.substring(0,line.length()-1));
                String dsdcode = (String)jsonObject.get("dsdcode"),xm_sss=(String)jsonObject.get("xm_sss"),xm_name=(String)jsonObject.get("shiname")
                        ,createname=(String)jsonObject.get("createname") ,jishuname=(String)jsonObject.get("actorname");
                xm_name=(String)jsonObject.get("shiname");
                StrBufer.append("'"+dsdcode+"','").append(xm_sss+"','").append(xm_name+"','").append(createname+"','").append(jishuname+"','','');");

                //    System.out.println(StrBufer);

                DBUtils.executeSql(StrBufer.toString(), mysqlCon);
                StrBufer.setLength(0);
            }else{
                JSONObject jsonObject = JSONObject.parseObject(line);
                String dsdcode = (String)jsonObject.get("dsdcode"),xm_sss=(String)jsonObject.get("xm_sss"),xm_name=(String)jsonObject.get("shiname")
                        ,createname=(String)jsonObject.get("createname") ,jishuname=(String)jsonObject.get("actorname");
                xm_name=(String)jsonObject.get("shiname");
                StrBufer.append("'"+dsdcode+"','").append(xm_sss+"','").append(xm_name+"','").append(createname+"','").append(jishuname+"','','');");
                //     System.out.println(StrBufer);
                DBUtils.executeSql(StrBufer.toString(), mysqlCon);
                StrBufer.setLength(0);
            }
        }
    }



    private static   List<LinkedHashMap<String, String>> getYuanCon(Connection con,String sysName,String ownerName,String tableName,String colName){
        StringBuffer querySql = new StringBuffer();
        querySql.append("SELECT SCH.INSTANCE_CODE ownername,COL.string_12 mingan_type,SYS.INSTANCE_CODE sys_name," +
                "TAB.INSTANCE_CODE table_name,COL.INSTANCE_CODE columname  FROM ");
        querySql.append("T_MD_INSTANCE SYS,T_MD_INSTANCE SCH,T_MD_INSTANCE TAB,T_MD_INSTANCE COL ");
        querySql.append("WHERE SYS.INSTANCE_CODE = '"+sysName+"' ");

        if(null!=ownerName && !"".equals(ownerName)){
            querySql.append("AND SCH.INSTANCE_CODE = '"+ownerName+"' ");
        }

        querySql.append("AND TAB.INSTANCE_CODE = '"+tableName+"' ");
        if(null!=colName && !"".equals(colName)){
            querySql.append(" AND COL.INSTANCE_CODE = '"+colName+"' ");
        }

        querySql.append("AND SCH.PARENT_ID = SYS.INSTANCE_ID ");
        querySql.append("AND TAB.PARENT_ID = SCH.INSTANCE_ID ");
        querySql.append(" AND COL.PARENT_ID = TAB.INSTANCE_ID ");
        StringBuffer append = querySql.append(" and substr(SYS.namespace, 1, 33) = '/j041a1529061459788f25c3e05e2f05a' ");
//       logger.info("querySql=:"+querySql);

        List<LinkedHashMap<String, String>> queryListMap=null;
        try {
            queryListMap = DBUtils.queryListMap(querySql.toString(),con);
        } catch (SQLException throwables) {
            throwables.printStackTrace();
        }

//        logger.info("query=:"+queryListMap.toString());

        return queryListMap;
    }

    //Dla????洢??list?С?
    public static List<DlaVo> getDlaVoList230419(String path) {
        File file = new File(path);
        List<DlaVo> dlaVos = new ArrayList<>();
        //???map.get???key?????????????????У????????
        Map<String, List<FieldVo>> fieldMap = new LinkedHashMap<>();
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
                 //   System.out.println("key==:"+key);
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

    //??????vo???
    private static void getFieldVo2007(XSSFSheet sheetAt, int row, List<FieldVo> fieldVos) {
        FieldVo fieldVo = new FieldVo();
        String fileldName = sheetAt.getRow(row).getCell(6).toString();
        fieldVo.setFieldName(fileldName);//字段名称


       /* 扫描用户	归属团队	系统三位简称	系统中文名	表名	表中文名	列名	列中文名	样本（脱敏后）	敏感信息（扫描）	敏感信息（元数据）	对比结果	当前是否已完成整改	整改负责人	整改结果校验（通过/未通过）	备注
        ODS	风险管理研发团队	ANM	授信后管理系统	O_ANM_ANM_RAW_PLEDGE_INFO	RWA房地产抵押情况下发数据表	PLEDGENAME	押品名称	(脱敏)西湖区窦公晖120谱坚荤侠瓦获刨3#仗	地址	null	不同				该字段非“地址”类型，可归至“其他”
*/

        String ownerName = sheetAt.getRow(row).getCell(0).toString();
        String sysCode = sheetAt.getRow(row).getCell(2).toString();
        String tableName = sheetAt.getRow(row).getCell(4).toString();
        String tuominType = sheetAt.getRow(row).getCell(9).toString();
        fieldVo.setTuominType(tuominType);
        fieldVo.setOwnerName(ownerName);
        fieldVo.setSysName(sysCode);
        fieldVo.setTableName(tableName);
        fieldVos.add(fieldVo);
    }
}
