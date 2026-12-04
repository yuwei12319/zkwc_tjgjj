package com.zhhr.dla.excel.checkDSD;


import com.alibaba.fastjson.JSONObject;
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
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
//结项未删除导数单统计(脱敏了，但是删除时间为空)

public class AutoEndXMCompare240125 {
    static Logger logger = Logger.getLogger(AutoEndXMCompare240125.class);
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
     /*   Connection mysqlCon =ConnectionBroker.getMysqlConnection();
        String DsdFilesName = "F:\\DSDcompare\\231126/dsdfiles.txt";//2.准备好导数单附件信息
        DBUtils.executeSql("delete from dsd_file",mysqlCon);
        logger.info("insertRenYuan_end!");
        insertDsdFiles(DsdFilesName);
        logger.info("insertDsdFiles_end!");*/
        String fileName ="F:\\DSDcompare\\240227\\xm.txt";

        String dsdFileName ="F:\\DSDcompare\\240227\\dsds.txt";

        BufferedInputStream bis = null;
        BufferedReader reader   = null;
        InputStreamReader inputStreamReader = null;
        bis = new BufferedInputStream(new FileInputStream(new File(fileName)));
        BufferedInputStream dsd_bis = null;
        BufferedReader dsd_reader   = null;
        InputStreamReader dsd_inputStreamReader = null;
        bis = new BufferedInputStream(new FileInputStream(new File(fileName)));
        dsd_bis = new BufferedInputStream(new FileInputStream(new File(dsdFileName)));
        try {
            inputStreamReader =  new InputStreamReader(bis, "GBK");
            reader  = new BufferedReader(inputStreamReader, 10 * 1024 * 1024);//200M缓存

            dsd_inputStreamReader =  new InputStreamReader(dsd_bis, "GBK");
            dsd_reader  = new BufferedReader(dsd_inputStreamReader, 10 * 1024 * 1024);//200M缓存
        }catch (Exception e) {
            e.printStackTrace();
        }
        String line = "";
        StringBuffer StrBufer = new StringBuffer();
        Set set = new HashSet();
        set.add("123");
        set.toString();
        System.out.println(set.toString().replace("[","").replace("]",""));
        set = new HashSet();
        set.add("2023010301");
        System.out.println(set.toString());
        StringBuffer sb = new StringBuffer();
        String dsdcode="",xmcode="",time="",node="";
        StringBuffer xmBuffer = new StringBuffer();
        xmBuffer.append("'");
        while((line = reader.readLine()) != null){
            //导数单编号	办理环节	办理人	办理时间	办理环节	办理人	办理时间	办理环节	办理人	办理时间
            xmcode= line.split(",",-1)[0];
            xmBuffer.append(xmcode).append("','");
            set.add(xmcode);
        }
        System.out.println(">>xmBuffer=:"+xmBuffer);
        line = "";
       /* while((line = dsd_reader.readLine()) != null){
            //导数单编号	办理环节	办理人	办理时间	办理环节	办理人	办理时间	办理环节	办理人	办理时间
            xmcode= line.split(",",-1)[4];
            if(set.contains(xmcode)){
                //System.out.println(xmcode);
                System.out.println(line);
            }else{
              //  System.out.println(line);
            }
        }*/
        System.out.println("项目名称,数据预删除日期,用途,数据接收时间,项目编号,脱敏执行时间,数据接收人,提出人,数据删除时间,团队,导数单编号,当前状态,技术经理");
        while((line = dsd_reader.readLine()) != null){
            //导数单编号	办理环节	办理人	办理时间	办理环节	办理人	办理时间	办理环节	办理人	办理时间
//{"项目名称":"成本分摊项目系统升级","数据预删除日期":"2022-07-20","用途":"用于成本分摊系统数据测试","数据接收时间":"NULL","项目编号":"P2018083016603",
// "脱敏执行时间":"2022-04-25 13:50:31","数据接收人":"NULL","提出人":"邢敬唯","数据删除时间":"NULL","团队":"数据应用室","导数单编号":"2022042001",
// "当前状态":"数据接收(技术经理)","技术经理":"冯峻"},

            String str = line;
         /*   str = str.replace("{\"项目名称\":\"","").replace("\"数据预删除日期\":\"","").replace("\"用途\":\"","");
            str = str.replace("\"数据接收时间\":\"","").replace("\"项目编号\":\"","").replace("\"脱敏执行时间\":\"","");
            str = str.replace("\"数据接收人\":\"","").replace("\"提出人\":\"","").replace("\"数据删除时间\":\"","");
            str = str.replace("\"团队\":\"","").replace("\"导数单编号\":\"","").replace("\"当前状态\":\"","");
            str = str.replace("\"技术经理\":\"","").replace("\"","").replace("},","");*/

            xmcode= str.split(",",-1)[4];
            if(set.contains(xmcode)){
                //System.out.println(xmcode);
                System.out.println(str);
            }else{
                //  System.out.println(line);
            }


        }

        //System.out.println(dsdcode+sb.toString());

    }

    public static void exportDsdComPare(String source_filesPath) throws Exception {
        List<String> writeToDiskList = new ArrayList<String>();
        // String source_filesPath="F://2023//";
        FileUtils.deleteFile(source_filesPath);
        StringBuffer wirteFileSql = new StringBuffer("");
        wirteFileSql.append("select c.dsd_code A,'不同' B,d.xm_name C,d.createname D,d.jishuname,c.tm_sys_code E,c.tm_schema F,c.tm_tablename G,c.tm_colname H,c.meta_colname,c.meta_mingan_type I,c.tm_mingan_type J ");
        wirteFileSql.append(" from hd_table_columns_dsd_check_task c,onlinedsd d where c.dsd_code= d.dsdcode ");
        wirteFileSql.append(" and (c.meta_mingan_type!='null' and (c.tm_mingan_type!='null' or c.tm_mingan_type!='非涉敏表'))");
        wirteFileSql.append(" union all  ");
        wirteFileSql.append("select dsdcode,'相同' B,xm_name C ,createname D,jishuname,'' E,'' F,'' G,'' H,'' meta_colname,'' I,'' J from onlinedsd where dsdcode not in ");
        wirteFileSql.append(" ( select DISTINCT A from (");
        wirteFileSql.append(" select c.dsd_code A,'不同' B,d.xm_name C,d.createname D,d.jishuname,c.tm_sys_code E,c.tm_schema F,c.tm_tablename G,c.tm_colname H,c.meta_colname,c.meta_mingan_type I,c.tm_mingan_type J ");
        wirteFileSql.append(" from hd_table_columns_dsd_check_task c,onlinedsd d where c.dsd_code= d.dsdcode ");
        wirteFileSql.append(" and (c.meta_mingan_type!='null' and (c.tm_mingan_type!='null' or c.tm_mingan_type!='非涉敏表'))) aa) ");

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
        String allCountSql = " select count(1) from hd_table_columns_dsd_all_task";
        long allCount = DBUtils.queryCount(allCountSql,mysqlCon);
        writeToDiskList.add("总字段数："+allCount+"");

        String minganCountSql = " select count(1) from hd_table_columns_dsd_all_task where meta_mingan_type!='null' and (tm_mingan_type!='null' or tm_mingan_type!='非涉敏表')";

        long minganCount =DBUtils.queryCount(minganCountSql,mysqlCon);
        writeToDiskList.add("总涉敏字段数："+minganCount+"");
        writeStringListToDisk(writeToDiskList,"GBK", file);
        logger.info("finish！");
    }

    public static void check(String source_filesPath) throws Exception {
        // String source_filesPath="F://2023//";
        // String name1 = "F:\\2023//1018\\2023101805\\导数单-管会-第四组基金补录手续费-1018（LL）V1.0.xlsx";
        //F:\2023\1016\2023101605\脱敏单01.xlsx
        String[]    str =   batchImpDatas(source_filesPath);
        logger.info(">>str.length==:"+str.length);

        Connection con =getOBOracleConnection();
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
                   logger.info("path!=null=:"+fileName+"|dsdCode=:"+dsdFileMap.get(fileName));
                ReadDsDExcelInsertDbThread fs = new ReadDsDExcelInsertDbThread(con,mysqlCon,path,a,all_length,(String)dsdFileMap.get(fileName));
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


}
