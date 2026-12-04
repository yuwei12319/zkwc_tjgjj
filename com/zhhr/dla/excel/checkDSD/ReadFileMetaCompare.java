package com.zhhr.dla.excel.checkDSD;


import com.alibaba.fastjson.JSONObject;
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
/**
 *敏感信息质量报告清单-20240319.xls
 * 扫描用户	归属团队	系统三位简称	系统中文名	表名	表中文名	列名	列中文名	样本（脱敏后）	敏感信息（扫描）	敏感信息（元数据）	对比结果	当前是否已完成整改	整改负责人	整改结果校验（通过/未通过）	备注
 * ODS	数据平台研发团队	BDP	大数据平台	O_BDP_F_DZH_02_TCR0001_V2	公司基本资料	CR0001_028	行业子类	（脱敏）垒泰乐乐安督管理局	组织机构名称	组织机构名称	相同	是	魏庆龙
 * ODS	数据平台研发团队	BDP	大数据平台	O_BDP_ZSZH_EXCEPTIONLIST	中数智汇-企业异常名录	YC_REGORG	移出机关名称	（脱敏）东元政管理局	组织机构名称	组织机构名称	相同	是	魏庆龙
 */

public class ReadFileMetaCompare {
    static Logger logger = Logger.getLogger(ReadFileMetaCompare.class);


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

        String fileName = "F:/DSDcompare/240326.csv";
        String metaFileName = "F:/DSDcompare/240326.csv";
        BufferedInputStream bis = null;
        BufferedInputStream metaBis = null;
        BufferedReader reader   = null;

        BufferedReader metaReader   = null;

        InputStreamReader inputStreamReader = null;

        InputStreamReader metaInputStreamReader = null;

        bis = new BufferedInputStream(new FileInputStream(new File(fileName)));

        metaBis = new BufferedInputStream(new FileInputStream(new File(metaFileName)));
        try {
            inputStreamReader =  new InputStreamReader(bis, "GBK");

            metaInputStreamReader =  new InputStreamReader(metaBis, "GBK");

            //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
            reader  = new BufferedReader(inputStreamReader, 10 * 1024 * 1024);//200M缓存

            metaReader = new BufferedReader(metaInputStreamReader, 10 * 1024 * 1024);//200M缓存
        }catch (Exception e) {
            e.printStackTrace();
        }
        String line = "";
        String metaLine = "";
        StringBuffer StrBufer = new StringBuffer();
        String sysCode = "",tabCode,col,metaMin,scanMin;
        String[] cols= null;
        Map metaMap = new HashMap();
        while((metaLine = metaReader.readLine()) != null){
            cols = metaLine.split(",");

           // sysCode = cols[0].split("_")[1];

            tabCode = cols[1];col = cols[2];metaMin= cols[3];
          //  System.out.println(line);
            metaMap.put(sysCode+"^"+tabCode+"^"+col,metaMin);
        }
        Connection con = getOBOracleConnection();
        while((line = reader.readLine()) != null){
            cols = line.split(",");sysCode = cols[0];tabCode = cols[1];col = cols[2];scanMin=cols[3];
            metaMin = (String)metaMap.get(sysCode+"^"+tabCode+"^"+col);

            List<LinkedHashMap<String, String>> colList = getYuanCon(con,"DLA","ODS",tabCode, col);
            if(null!=colList && colList.size()>=1){
                metaMin = colList.get(0).get("MINGAN_TYPE");//mingan_type
            }else{
                metaMin ="NULL";
            }

            if(null!=metaMin && metaMin.equals(scanMin)){
                System.out.println(tabCode+","+col+","+scanMin+","+metaMin+",相同");
            }else{
                System.out.println(tabCode+","+col+","+scanMin+","+metaMin+",不同");
            }

        }

    }


    private static   List<LinkedHashMap<String, String>> getYuanCon(Connection con, String sysName, String ownerName, String tableName, String colName){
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
