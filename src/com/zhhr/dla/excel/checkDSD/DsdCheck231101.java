package com.zhhr.dla.excel.checkDSD;


import com.core.utils.StringEncrypter;
import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import org.apache.log4j.Logger;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DsdCheck231101 {
    static Logger logger = Logger.getLogger(DsdCheck231101.class);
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









    public static void main(String[] args) throws Exception {
       // String source_filesPath="F://2023//";
        String source_filesPath="F:\\DSDcompare\\231104";

   // String name1 = "F:\\2023//1018\\2023101805\\导数单-管会-第四组基金补录手续费-1018（LL）V1.0.xlsx";
        //F:\2023\1016\2023101605\脱敏单01.xlsx
        String name1 = "导数单-管会-第四组基金补录手续费-1018";
    String[]    str =   batchImpDatas(source_filesPath);
            logger.info(">>str.length==:"+str.length);


        Connection con =getOBOracleConnection();

        Connection mysqlCon =ConnectionBroker.getMysqlConnection();
        String dsdfileSql = "select file_path,dsd_code from dsd_file";
        List<LinkedHashMap<String, String>> dsdFileList =   DBUtils.queryListMap(dsdfileSql,mysqlCon);
        Map dsdFileMap = new HashMap();
        Map fileMap = new HashMap();

      //  fileMap.put("20231031085215.xls","20231031085215.xls");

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
            String fileName = path.split("\\\\")[4];
            logger.info("path=:"+path+"|"+fileName);


               if(fileMap.get(fileName)!=null){
//                   logger.info("path!=null=:"+fileName+"|dsdCode=:"+dsdFileMap.get(fileName));
                   ReadDsDExcelInsertDbThread fs = new ReadDsDExcelInsertDbThread(con,mysqlCon,path,a,all_length,(String)dsdFileMap.get(fileName));
                   service.execute(fs);
               }else{
                 //  logger.info("path==null=:"+fileName);
               }


            //path=:F:\fileS\202310\20231016170925.xlsx
               // logger.info("完成第【"+a+"个文件总计"+all_length+"个文件！完成"+a/all_length*100+"%"+path);


                //     break;
              //  }
            }

        service.shutdown();
        //-----------多线程并发扫描加同步-------end--------------------------------------------------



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
