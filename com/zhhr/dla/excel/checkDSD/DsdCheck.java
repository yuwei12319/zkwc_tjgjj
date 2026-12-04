package com.zhhr.dla.excel.checkDSD;


import com.core.utils.FileUtils;
import com.core.utils.StringEncrypter;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dla.vo.DlaVo;
import com.zhhr.dla.vo.FieldVo;
import com.zhhr.entity.ScanSyncTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.service.imp.SyncScanServiceImpl;
import com.zhhr.util.SpringUtil;
import org.apache.log4j.Logger;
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

public class DsdCheck {
    static Logger logger = Logger.getLogger(DsdCheck.class);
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
        String source_filesPath="F://1027//";

   // String name1 = "F:\\2023//1018\\2023101805\\导数单-管会-第四组基金补录手续费-1018（LL）V1.0.xlsx";
        //F:\2023\1016\2023101605\脱敏单01.xlsx

        String fileName ="F:\\DSDcompare\\2024tongji\\dsd.txt";

        BufferedInputStream bis = null;
        BufferedReader reader   = null;
        InputStreamReader inputStreamReader = null;
        bis = new BufferedInputStream(new FileInputStream(new File(fileName)));
        try {
            inputStreamReader =  new InputStreamReader(bis, "GBK");
            reader  = new BufferedReader(inputStreamReader, 10 * 1024 * 1024);//200M缓存
        }catch (Exception e) {
            e.printStackTrace();
        }
        String line = "";
        Map map = new HashMap();

        while((line = reader.readLine()) != null){
            map.put(line,line);

        }


        String fileName1 ="F:\\DSDcompare\\2024tongji\\2023生产数据销毁记录.csv";

        BufferedInputStream bis1 = null;
        BufferedReader reader1   = null;
        InputStreamReader inputStreamReader1 = null;
        bis1 = new BufferedInputStream(new FileInputStream(new File(fileName1)));
        try {
            inputStreamReader1 =  new InputStreamReader(bis1, "GBK");
            reader1  = new BufferedReader(inputStreamReader1, 10 * 1024 * 1024);//200M缓存
        }catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println(map.toString());
        String line1 =null;
        while((line1= reader1.readLine()) != null){
          //  System.out.println(line1);
            String dsd = line1.split(",",-1)[0];
          //  System.out.println(dsd);
            if(null!=map.get(dsd)) {
            System.out.println(line1);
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
