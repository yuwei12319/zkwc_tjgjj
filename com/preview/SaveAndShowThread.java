package com.preview;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import javax.servlet.ServletContext;

import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import beans.JavaClassReaderInterface;
import beans.PathFounder;

import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SecurityRulesParameterMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.MaskPreview;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.SecurityRulesInf;

public class SaveAndShowThread {
    private static Logger logger = Logger.getLogger(SaveAndShowThread.class);
    String columnNameAndAlgorithmId;
    String sourceId;
    String schemas;
    String tableName;
    String maskResult = "";
    List<Object> dataList = new LinkedList<Object>();
    String[] titles =null;

    public SaveAndShowThread(String columnNameAndAlgorithmId,String sourceId,String schemas,String tableName){
        this.columnNameAndAlgorithmId =columnNameAndAlgorithmId ;
        this.sourceId = sourceId;
        this.schemas =schemas;
        this.tableName =tableName ;
    }
    public void mask(){

        MaskPreview maskPreview = new MaskPreview();

//        logger.info(">>>columnNameAndAlgorithmId=:"+columnNameAndAlgorithmId);

        if(null == columnNameAndAlgorithmId || columnNameAndAlgorithmId.length()<3){
   //         logger.error("输入脱敏内容为空！");
            titles = new String[]{"2"};
            return;
        }

        String [] cnaai = columnNameAndAlgorithmId.substring(0, columnNameAndAlgorithmId.length()-3).split("\\^;\\^");

//        logger.info(">>>cnaai.length=:"+cnaai.length);
        maskPreview.setColumnNameAndAlgorithmId(cnaai);
        maskPreview.setSchemas(schemas.trim());
        maskPreview.setSourceId(sourceId);
        maskPreview.setTableName(tableName);
        if(maskPreview!=null){
//            logger.info("加载算法接口开始");
            //1加载算法接口 生成算法接口文件（.class)
            WebApplicationContext webApplicationContext = ContextLoader.getCurrentWebApplicationContext();
            ServletContext servletContext = webApplicationContext.getServletContext();
            String realPath=servletContext.getRealPath("/").replace("\\", "/");
            System.out.println(realPath);
            //hdm系统中算法接口的路径
            String interfaceUrl = realPath+"/WEB-INF/classes/beans/";
            //指定在宿主机中生成算法的路径
            String interfaceHostUrl =  ParamUtil.getParamValue("LOG_FILE_PATH")+"beans/";
            File temp = new File(interfaceHostUrl);
            temp.mkdirs();
            String sourcePath = new StringBuilder().append(interfaceUrl).append("JavaClassReaderInterface.class").toString();
            String targetPath = new StringBuilder().append(interfaceHostUrl).append("JavaClassReaderInterface.class").toString();
            //生成JavaClassReaderInterface.class文件
            copyFile(sourcePath,targetPath);

            sourcePath = new StringBuilder().append(interfaceUrl).append("JavaClassReaderArrayInterface.class").toString();
            targetPath = new StringBuilder().append(interfaceHostUrl).append("JavaClassReaderArrayInterface.class").toString();
            //生成JavaClassReaderArrayInterface.class文件
            copyFile(sourcePath,targetPath);
            try {
                PathFounder.addFile(ParamUtil.getParamValue("LOG_FILE_PATH"));
                File f = new File(ParamUtil.getParamValue("LOG_FILE_PATH")+"desens-1.0.0-SNAPSHOT.jar");
                PathFounder.addJarFile(f);
                 f = new File(ParamUtil.getParamValue("LOG_FILE_PATH")+"bcprov-jdk15on-1.55.jar");
                PathFounder.addJarFile(f);
            } catch (IOException e1) {
                e1.printStackTrace();
            }
//            logger.info("加载算法接口成功");
 //           logger.info("加载算法开始");

            String[] columnNameAndAlgorithmIdArray = maskPreview.getColumnNameAndAlgorithmId();
            JavaClassReaderInterface[] clReader= new JavaClassReaderInterface[columnNameAndAlgorithmIdArray.length];
            //密钥脱敏偏移量
            ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");
            Parameters parameters = parametersMapper.selectParameterByCode("secretkey");
            //(算法参数)
            SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper

            if(columnNameAndAlgorithmIdArray.length>0){
                StringBuilder columnNameOrValue  = new StringBuilder();
                String algorithmName =null;
                String algorithmId = null;
                for(int i =0;i<columnNameAndAlgorithmIdArray.length;i++){
                    String [] columnNameOrValueAndAlgorithmId = columnNameAndAlgorithmIdArray[i].split("<>");
                    //获得算法id
                    algorithmId = columnNameOrValueAndAlgorithmId[1];
                    //2 根据用户配置的算法 id  在指定的路径下生成算法文件(.class)
                    algorithmName = getAlgorithmEntityAndCreateFileByAlgorithmId(algorithmId);
                    List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(algorithmId);
                    if(null!=algorithmName&&!"".equalsIgnoreCase(algorithmName)){
                        algorithmName = algorithmName.substring(0,algorithmName.lastIndexOf("."));

                        Helper h = new Helper();
                        clReader[i] = h.getObject(algorithmName);

                        Map<String,String> objectMap = new HashMap<String,String>();

                        objectMap.put("SECRETKEY16", parameters.getAttribute1());

                        if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
                            for(int c=0;c<securityRulesParameterList.size();c++){
                                SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
                                String type = SecurityRulesParameter.getType();//1下拉；2文本

                                if("2".equals(type)||"1".equals(type)){
                                    objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
                                }

                            }
                        }

                        clReader[i].setParam(objectMap);
//                        logger.info("加载"+algorithmName+"算法成功");
                        columnNameOrValue.append(columnNameOrValueAndAlgorithmId[0]).append("^;^");
                    }else{
      //                  logger.info("加载"+algorithmName+"算法失败");
                    }
                }

                if(null == columnNameOrValue || columnNameOrValue.length()<3){
                    logger.error("输入脱敏内容为空！");
                    titles = new String[]{"2"};
                    return;
                }


                String columnNameOrValueStr  = columnNameOrValue.toString().substring(0,columnNameOrValue.length()-3);
                //maskPreview.getViewRadio()不用验证非空 前端检测
                execute(maskPreview,columnNameOrValueStr,clReader);

            }else{
                logger.info("未选择脱敏预览内容");
            }


        }


    }


    /**
     * 数据库
     * @param maskPreview
     * @param columnNameOrValueStr
     * @param clReader
     */
    public void execute(MaskPreview maskPreview,String columnNameOrValueStr,JavaClassReaderInterface[] clReader){

//        logger.info("脱敏开始执行");

        //列明
        //titles = columnNameOrValueStr.split(",");

        titles = columnNameOrValueStr.split("\\^;\\^");

        //拼装查询sql

        //根据maskPreview查库类型
        String sourceId = maskPreview.getSourceId();
        SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
        SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceId);
        String databaseName = sourceTargetDef.getDataBase();

        String DATA_CHARACTER = sourceTargetDef.getFileCharset();
        String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");

        String querySql = (new Helper()).getSqlByActivityKey(databaseName, "GET_TOP2_RECODERS_BY_OWNER_AND_TABLE_IS_NOT_NULL");
        querySql= querySql.replace("$COLUMNS", columnNameOrValueStr).replace("$OWNER",maskPreview.getSchemas()).replace("$TABLE_NAME", maskPreview.getTableName());

        querySql = querySql.replace("^;^", ",");
        //建立连接
        ConnectionBroker cb = new ConnectionBroker();
        java.sql.Connection conn = null;
        java.sql.Statement stat = null;
        java.sql.ResultSet result = null;
        java.sql.ResultSetMetaData resultMetaData = null;
        try {
            conn = cb.makeConnection(maskPreview.getSourceId(), "");
            stat = conn.createStatement();
//            logger.info("querySql==:"+querySql);
            result = stat.executeQuery(querySql);
            resultMetaData = result.getMetaData();
            int serialNumber = resultMetaData.getColumnCount();
            int  columnType = 0;
            String columnName = "";
            String columnTypeName = "";

            while(result!=null&&result.next()){
                String str1 = "";
                for(int i=0;i<serialNumber;i++){
                    columnType = resultMetaData.getColumnType(i+1);
                    columnName = resultMetaData.getColumnName(i+1);
                    columnTypeName = resultMetaData.getColumnTypeName(i+1);
                    if(columnType==12||columnType==1||columnType==-15||columnType==-16||columnType==-1){
                        String value = result.getString(i+1);
                        if(value!=null&&!"".equals(value.trim())){

                            if(DATA_CHARACTER.equalsIgnoreCase("ISO8859-1")
                                    ||	DATA_CHARACTER.equalsIgnoreCase("WE8ISO8859P1")
                                    ||	DATA_CHARACTER.equalsIgnoreCase("US7ASCII")
                            ){

                                str1 = new String(value.getBytes("iso8859-1"),DB_CHARACTER);

                                //map.put(rsmd.getColumnLabel(i), new String((rstSrc.getString(i)!=null?rstSrc.getString(i):"").getBytes("iso8859-1"),DB_CHARACTER));
                            }else{
                                str1 =(clReader[i].encrypt(value));
                            }


                        }else{
                            str1 = "--";
                        }
                    }else if((columnType == 2) || (columnType == 3)|| (columnType == 4) || (columnType == 5)|| (columnType == -5) || (columnType == -6)|| (columnType == 7) || (columnType == 6)|| (columnType == -7) || (columnType == 8)|| (columnType == 100) || (columnType == 101)){
                        BigDecimal value = result.getBigDecimal(i+1);
                        BigDecimal maskedValue = null;
                        if(value!=null){
                            long maskedValued = clReader[i].encrypt(value.longValue());
                            maskedValue = BigDecimal.valueOf(maskedValued);
                            str1 = maskedValue+"";
                        }else{
                            str1 = "--";
                        }


                    }else if (columnType == 93){
                        Timestamp ob = result.getTimestamp(i+1);
                        if (ob == null) {
                            str1 = "--";
                        }else{
                            str1 = new Timestamp(clReader[i].encrypt((Date)result.getDate(i+1)).getTime()).toString();

                        }

                    }else if(columnType == 91){
                        java.sql.Date dateValue = result.getDate(i+1);
                        if (result.wasNull()) {
                            str1 = "--";
                        } else {
                            str1 = clReader[i].encrypt(dateValue).toString();

                        }
                    }else if(columnType == -101){
                        Timestamp ob = result.getTimestamp(i+1,Calendar.getInstance(TimeZone.getTimeZone("GMT")));
                        if (ob == null) {
                            str1 = "--";
                        }else{
                            Timestamp _ts_value = new Timestamp(clReader[i].encrypt((Date)result.getDate(i+1)).getTime());
                            str1 = _ts_value.toString();
                        }
                    }else if(columnType == -102){
                        Timestamp ob = result.getTimestamp(i+1,Calendar.getInstance(TimeZone.getDefault()));
                        if (ob == null) {
                            str1 = "--";
                        }else{
                            Timestamp _ts_value = new Timestamp(clReader[i].encrypt((Date)result.getDate(i+1)).getTime());
                            str1 = "--";_ts_value.toString();
                        }
                    }
                    else{
                        logger.info(columnTypeName +" 类型不支持脱敏预览");
                        continue;
                    }
                }
                if(str1.length()>249){
                    str1 = str1.substring(0,248);
                }
                maskResult += (str1 + ";" );

            }

            if(null != maskResult){
//                logger.info("maskResult长度=："+maskResult.length());
            }

        } catch (Exception e) {
            logger.info("与源库连接失败");
            e.printStackTrace();
        }finally{
            if(null!=conn){
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if(null!=stat){
                try {
                    stat.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if(null!=result){
                try {
                    result.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }

//        logger.info("脱敏执行结束");
    }
    /**
     * 自定义字段
     * @param maskPreview
     * @param columnNameOrValueStr
     * @param clReader
     */
    public void executeRW(MaskPreview maskPreview,String columnNameOrValueStr,JavaClassReaderInterface[] clReader){
        logger.info("脱敏开始执行");
        //列名
        titles = new String[]{"1"};//columnNameOrValueStr.split(",");
        String[] value = columnNameOrValueStr.split("\\^;\\^");
        for(int i=0;i<value.length;i++){
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            try {
                logger.info("Before=="+ value[i]);
                map.put("Before", value[i]);
                String After =  clReader[i].encrypt(value[i]);
                logger.info("After=="+ After);
                map.put("After", After);
            } catch (Exception e) {
                e.printStackTrace();
            }
            dataList.add(map);
        }
        if(null != dataList ){
            logger.info("dataList的长度："+dataList.size());
        }
        logger.info("脱敏执行结束");
    }
    /**
     * 根据参数（绝对路径名）创建算法接口文件（.class）
     * @param absolutePath
     * @throws IOException
     */
    public void copyFile(String sourceAbsolutePath,String targetAbsolutePath) {
        FileInputStream  fis =null;
        FileOutputStream fos = null;
        File f= null;

        try{
            f=new File(sourceAbsolutePath);
            fis = new FileInputStream(f);
            byte[] b = new byte[fis.available()];
            fis.read(b);
            f=new File(targetAbsolutePath);
            if(f.exists()){
                f.delete();
            }
            f.createNewFile();
            fos = new FileOutputStream(f);
            fos.write(b, 0, b.length);
        }catch(IOException e){
            //e.printStackTrace();
        }finally{
            if(fis!=null){
                try {
                    fis.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if(fos!=null){
                try {
                    fos.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }


    }
    /**
     * 生成算法文件
     * @param algorithmId
     */
    public String  getAlgorithmEntityAndCreateFileByAlgorithmId(String algorithmId){
        SecurityRulesMapper securityRulesMapper = (SecurityRulesMapper) SpringUtil.getBean("securityRulesMapper");
        SecurityRulesInf securityRules = securityRulesMapper.getSecurityRuleEntity(algorithmId);
        //host path 宿主机路径
        String algorithmHostPath = ParamUtil.getParamValue("LOG_FILE_PATH");
        // algorithm name 算法名称
        algorithmHostPath += securityRules.getSecurityRuleActualName();
        //create  file  创建文件
        File file = new File (algorithmHostPath);
        FileOutputStream fos =null;
        if(file.exists()){
            file.delete();
        }
        try {
            file.createNewFile();
            //写算法到文件
            fos = new FileOutputStream(file);
            byte [] b = securityRules.getJavaClass();
            fos.write(b, 0, b.length);
            fos.flush();
        } catch (IOException e) {

            e.printStackTrace();
        }finally{
            if(fos!=null){
                try {
                    fos.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return securityRules.getSecurityRuleActualName();


    }
    public int getFlag(){
        int a = 0;
        if(titles[0].equalsIgnoreCase("1")){
            a =1;

        }
        return a;
    }
    public List<?> getList(){
        return this.dataList;
    }
    public String getMaskResult(){ return this.maskResult; }
    public JSONObject getJson(){
        JSONObject json =  new JSONObject();
        json.put("titles", titles);
        json.put("dataList", dataList);
        return json;
    }


}
