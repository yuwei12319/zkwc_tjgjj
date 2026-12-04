package com.core.utils;


import java.io.UnsupportedEncodingException;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.log4j.Logger;

import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * 数据处理工具类
 *
 * @author yuwei
 * <p>
 * 2016-12-9 下午5:15:29
 */
public class DBUtils {
    private static Logger logger = Logger.getLogger(DBUtils.class);


    public static void main(String[] arg) throws Exception {

        Connection objConnection = null;

       // String url = "jdbc:xcloud:@10.51.203.211:1805/DB_TUOMIN@10.51.203.210:1805/DB_TUOMIN?connectRetry=3&socketTimeOut=43200000&connectDirect=false";

        String url ="jdbc:xcloud:@10.51.252.82:8899/bj_dsf01";

        String driName =  "com.bonc.xcloud.jdbc.XCloudDriver";

        Class.forName(driName);//指定连接类型
       // objConnection = DriverManager.getConnection(url,"DB_TUOMIN","bonc123");//获取连接
        objConnection = DriverManager.getConnection(url,"bj_dsf01","bj_dsf01");//获取连接
        logger.info("获取CirooData数据库连接成功！！");
        System.out.println("获取CirooData数据库连接成功！！");

        truncateTabs(objConnection);
    }

    public static void createTabs(Connection con){
        StringBuffer createSql = new StringBuffer("");
        createSql.append("CREATE TABLE  BJ_DSF01.$tablename(");
        createSql.append("AA20ACID NUMBER(9,0) ,AA20DPID NUMBER(5,0 ) ,AA20CU VARCHAR(6) , AA20ACNO VARCHAR(72) , AA20ACNA VARCHAR(600) ,AA20SJNO VARCHAR(15) ,");
        createSql.append("AA20ACSTS VARCHAR(3) , AA20TGCO VARCHAR(30) ,AA20BLF VARCHAR(3) ,AA20BLDR VARCHAR(3) ,AA20ACBLI NUMBER(16 ,2) , AA20BLDRT VARCHAR(3) ,");
        createSql.append("AA20ACBLT NUMBER( 16 ,2),AA20BLDRY VARCHAR(3) ,AA20ACBLY NUMBER(16 ,2 ) ,AA20PGNO NUMBER(5 , 0) ,AA20NFPG NUMBER(2 , 0) ,");
        createSql.append("AA20CUSNO NUMBER(9 , 0), AA20TEL VARCHAR(60) ,AA20NA VARCHAR(30) ,AA20ACBLX NUMBER( 16 , 2) , AA20ACBLD NUMBER( 16 ,  2) ,");
        createSql.append("AA20AMRZ NUMBER(19 ,2), AA20AMRT NUMBER(19 , 2) , AA20AMRX NUMBER( 19 ,2 ) ,AA20ITRZ NUMBER( 7 ,5) ,AA20ITRA NUMBER(7 , 5 ) ,");
        createSql.append("AA20ITRF NUMBER( 7,5),AA20ITRX NUMBER( 7 , 5) ,AA20OCAM NUMBER( 12 , 2 ) , AA20INCLS VARCHAR(6) , AA20INMOD VARCHAR(3) ,");
        createSql.append("AA20DATEF NUMBER(8,0),AA20DATET NUMBER( 8 , 0) , AA20ACIDK NUMBER(9 , 0) , AA20MOCO VARCHAR(6) , AA20CASHS VARCHAR(3) ,");
        createSql.append("AA20CHECKS VARCHAR(3),AA20PIN VARCHAR(18) , AA20RMK VARCHAR(156) , AA20OWCC VARCHAR(6) , AA20ADDR VARCHAR(156) , AA20SBF2 VARCHAR(3) ,");
        createSql.append("AA20SBF3 VARCHAR(3),AA20PRF1 VARCHAR(3) , AA20SQA9 VARCHAR(27) , AA20MDATE NUMBER(8 , 0) , AA20MTLNO VARCHAR(36) ,AA20MTMSP VARCHAR(78) ,");
        createSql.append("AA20DPIDK NUMBER(5,0), AA20TYPE VARCHAR(3) , AA20FLAG VARCHAR(3) , AA20HNGF VARCHAR(3) ,AA20MNLF VARCHAR(3) , AA20FLD1 VARCHAR(60) ,");
        createSql.append("AA20FLD2 VARCHAR(150) , AA20FLD3 NUMBER( 16 ,2) , AA20FLD4 NUMBER(16,2), AA20FLD5 NUMBER(8,0),AA20FLD6 NUMBER(8,0)");
        createSql.append(")");
        //System.out.println("createSql==:"+createSql);
        for(int i=670;i<=1000;i++){
            try{
                executeSql(createSql.toString().replace("$tablename","zhhr_TEST"+i),con);
            }catch(Exception e){
                e.printStackTrace();
            }


            System.out.println("zhhr_TEST"+i+"完成！");

        }

        System.out.println("createTable完成！");
    }

    public static void truncateTabs(Connection con){
        String createSql = "truncate table BJ_DSF01.$tablename";
        for(int i=1;i<=1000;i++){
            try{
                executeSql(createSql.toString().replace("$tablename","zhhr_TEST"+i),con);
            }catch(Exception e){
                e.printStackTrace();
            }
            System.out.println("truncate table BJ_DSF01.zhhr_TEST"+i+"完成！");
        }
        try{
        executeSql("truncate table BJ_DSF01.DLA_F_COR_CFC010PF_1",con);
        executeSql("truncate table BJ_DSF01.DLA_F_COR_CFC010PF_2",con);
        executeSql("truncate table BJ_DSF01.DLA_F_COR_CFC010PF_3",con);
        }catch(Exception e){
            e.printStackTrace();
        }
        System.out.println("truncate完成！");
    }

    /**
     * 获取字符串
     *
     * @param strQuery
     * @param objConnection
     * @return
     */
    public static String queryString(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            // logger.debug(">>noOfColumns==:"+noOfColumns);
            while ((rstSrc != null) && (rstSrc.next())) {
                for (int i = 1; i <= noOfColumns; i++) {
                    logger.debug(rstSrc.getString(i));
                }
            }
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
        return null;
    }


    /**
     * 获取列
     *
     * @param strQuery
     * @param objConnection
     * @return
     */
    public static String queryCols(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        StringBuffer cols = new StringBuffer();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery + " and 1=2");
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            logger.debug(">>noOfColumns==:" + noOfColumns);
            for (int i = 1; i <= noOfColumns; i++) {
                if (rsmd.isAutoIncrement(i)) {
                    continue;
                }
                cols.append(rsmd.getColumnName(i)).append("&");
            }
            if (cols.length() >= 1) {
                return cols.substring(0, cols.length() - 1);
            }

        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
        return null;
    }


    /**
     * 获取数据list<map<列（建议标题）名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<LinkedHashMap<String, String>> queryListMap(String strQuery, Connection objConnection) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            statement = objConnection.createStatement();
            // strQuery = "select * from SYSIBM.SYSTABLES";
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {

                map = new LinkedHashMap();
                for (int i = 1; i <= noOfColumns; i++) {
                    logger.info(rsmd.getColumnLabel(i) + "::" + rstSrc.getString(i));
                    map.put(rsmd.getColumnLabel(i), rstSrc.getString(i));
                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }


    }


    /**
     * 获取数据list<map<列（建议标题）名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<LinkedHashMap<String, String>> queryXmlListMap(String strQuery, Connection objConnection, String colname) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            statement = objConnection.createStatement();
            // strQuery = "select * from SYSIBM.SYSTABLES";
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {

                map = new LinkedHashMap();
                for (int i = 1; i <= noOfColumns; i++) {
                    //System.out.println(rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));
                    map.put(colname, rstSrc.getString(i));
                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }


    }

    /**
     * 获取数据list<map<列（建议标题）名，列内容>>
     * 过滤<>特殊符号  .replace("<","&lt;").replace(">","&gt;")
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static List<LinkedHashMap<String, String>> queryltgtListMap(String strQuery, Connection objConnection, String sourceTargetLabel) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            statement = objConnection.createStatement();
            // strQuery = "select * from SYSIBM.SYSTABLES";
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {

                map = new LinkedHashMap();
                if ("source".equals(sourceTargetLabel)) {
                    map.put("源/目标表", "源表");
                } else if ("target".equals(sourceTargetLabel)) {
                    map.put("源/目标表", "目标表");
                }
                for (int i = 1; i <= noOfColumns; i++) {
                    //若为xml格式化;
                    String column = XmlUtils.format(rstSrc.getString(i));
                    map.put(rsmd.getColumnLabel(i), null != column ? column.replace("<", "&lt;").replace(">", "&gt;") : "");
                    //System.out.println(rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));
                    //map.put(rsmd.getColumnLabel(i), null!=rstSrc.getString(i)?rstSrc.getString(i).replace("<","&lt;").replace(">","&gt;"):"");
                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }


    }


    /**
     * 获取数据list<map<列（建议标题）名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<LinkedHashMap<String, String>> queryListMapMs(String strQuery, Connection objConnection) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            statement = objConnection.createStatement();
            // strQuery = "select * from SYSIBM.SYSTABLES";
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {

                map = new LinkedHashMap();
                for (int i = 1; i <= noOfColumns; i++) {
//                    logger.info(rsmd.getColumnLabel(i) + "::" + rstSrc.getString(i));
                    map.put(rsmd.getColumnLabel(i), rstSrc.getString(i));
                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }


    }

    /**
     * 获取数据list<map<列（建议标题）名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<LinkedHashMap<String, String>> queryListMapByCharacter(String strQuery, Connection objConnection, String character) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            statement = objConnection.createStatement();
            // strQuery = "select * from SYSIBM.SYSTABLES";
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {

                map = new LinkedHashMap();
                for (int i = 1; i <= noOfColumns; i++) {
                    //System.out.println(rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));
                    map.put(rsmd.getColumnLabel(i), new String((rstSrc.getString(i) != null ? rstSrc.getString(i) : "").getBytes("ISO-8859-1"), character));
                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } catch (UnsupportedEncodingException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }


    }

    /**
     * 获取数据list<map<列名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<LinkedHashMap<String, String>> queryListMap(String strQuery, Connection objConnection, String[] parameters) throws SQLException {

        logger.info(">>strQuery==:" + strQuery);
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        PreparedStatement pst = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            pst = objConnection.prepareStatement(strQuery);

            if (null != parameters && parameters.length >= 1) {

                for (int i = 0; i < parameters.length; i++) {
                    pst.setString(i + 1, parameters[i]);
                }

            }

            rstSrc = pst.executeQuery();

            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {
                map = new LinkedHashMap();
                for (int i = 1; i <= noOfColumns; i++) {
                    //logger.debug(rsmd.getColumnName(i)+"||||"+rstSrc.getString(i));
                    map.put(rsmd.getColumnName(i), rstSrc.getString(i));
                    //	logger.debug(rstSrc.getString(i));
                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (pst != null) {
                    pst.close();
                }
                pst = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }


    }

    /**
     * 获取数据list<String列内容&列内容>
     *
     * @param strQuery
     * @param objConnection
     * @return
     */
    public static List<String> queryListString(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<String>();
        StringBuffer str = new StringBuffer();
        try {
            statement = objConnection.createStatement();
            logger.debug(strQuery);
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {
                for (int i = 1; i <= noOfColumns; i++) {

                    str.append(rstSrc.getString(i)).append("&");
                    //logger.debug(str);
                }

                if (!str.equals("") && str.length() >= 1) {

                    list.add(str.substring(0, str.length() - 1));
                    str.setLength(0);

                    //str = ;
                }


            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
    }


    /**
     * 获取数据list<String列内容&列内容>
     *
     * @param strQuery
     * @param objConnection
     * @param
     * @return
     * @throws SQLException
     */
    public static List<String> queryListString(String strQuery, Connection objConnection, String[] parameters) throws SQLException {
        // Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<String>();
        StringBuffer str = new StringBuffer();

        PreparedStatement pst = null;

        try {
            pst = objConnection.prepareStatement(strQuery);
            // statement = objConnection.createStatement();
            logger.debug(strQuery);


            if (null != parameters && parameters.length >= 1) {

                for (int i = 0; i < parameters.length; i++) {
                    pst.setString(i + 1, parameters[i]);
                }

            }


            rstSrc = pst.executeQuery();
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {
                for (int i = 1; i <= noOfColumns; i++) {

                    str.append(rstSrc.getString(i)).append("&");
                    //logger.debug(str);
                }

                if (!str.equals("") && str.length() >= 1) {

                    list.add(str.substring(0, str.length() - 1));
                    str.setLength(0);

                    //str = ;
                }


            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (pst != null) {
                    pst.close();
                }
                pst = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
    }

    /**
     * @param strInsert
     * @param objConnection
     * @return
     * @throws SQLException
     * @className:DBUtils.java
     * @Description:通过sql入库或更新
     * @author yuw
     * @date 2015-11-17 下午05:58:20
     */
    public static boolean executeSql(String strInsert, Connection objConnection) throws SQLException {
        Statement statement = null;
        try {

            statement = objConnection.createStatement();
            statement.execute(strInsert);
            statement.close();

            return true;

        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strInsert);
            throw new SQLException(e);

        } finally {
            try {

                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error("执行SQL==：" + strInsert + "|异常信息：：" + e.getMessage());
            }
        }

    }


    /**
     * 获取Map<String,String>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static Map<String, String> queryMap(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        Map map = new LinkedHashMap();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            while ((rstSrc != null) && (rstSrc.next())) {
                map.put(rstSrc.getString(1), rstSrc.getString(2));
            }
            return map;
        } catch (SQLException e) {

            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }

    }


    /**
     * 获取Map<String,Long>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static Map<String, Long> queryLongMap(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        Map map = new LinkedHashMap();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            while ((rstSrc != null) && (rstSrc.next())) {
                map.put(rstSrc.getString(1), rstSrc.getLong(2));
            }
            return map;
        } catch (SQLException e) {

            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }

    }


    /**
     * 获取源目标库信息
     *
     * @param sourceTargetId
     * @param
     * @return
     * @throws SQLException
     */
    public static SourceTargetDef getsourceTargeDefById(String sourceTargetId) {//通过模版id获取正则及脱敏算法集合

        SourceTargetDefMapper dm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");

        return dm.selectByPrimaryKey(sourceTargetId);

    }


    /**
     * 获取数据count
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static long queryCount(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        Map map = new LinkedHashMap();
        try {
            statement = objConnection.createStatement();
            logger.info("开始统计表的数量：执行sql=：" + strQuery);
            rstSrc = statement.executeQuery(strQuery);
            while ((rstSrc != null) && (rstSrc.next())) {
                return rstSrc.getLong(1);
            }
        } catch (SQLException e) {

            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
        return 0;

    }

    /**
     * 获取数据count
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static long queryCountMs(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        Map map = new LinkedHashMap();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            while ((rstSrc != null) && (rstSrc.next())) {
                return rstSrc.getLong(1);
            }
        } catch (SQLException e) {

            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
        return 0;

    }


    /**
     * 获取Map<String,String>
     *
     * @param dataType
     * @param sysCon
     * @return
     * @throws SQLException
     */
    public static Map<String, String> getSysSqlMap(String dataType, Connection sysCon) throws SQLException {

        StringBuffer querySql = new StringBuffer();
        querySql.append("SELECT ACTIVITY,SQL_STATEMENT FROM HD_DATABASE_ACTIVITIES ");
        querySql.append(" where DATA_BASE = '" + dataType + "'");

        return queryMap(querySql.toString(), sysCon);

    }


    /**
     * 获取数据去空格的内容list<map<列名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<LinkedHashMap<String, String>> queryListTrimMap(String strQuery, Connection objConnection) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {
                map = new LinkedHashMap();
                for (int i = 1; i <= noOfColumns; i++) {
                    //logger.debug(rsmd.getColumnName(i)+"||||"+rstSrc.getString(i));
                    map.put(rsmd.getColumnName(i),
                            null == rstSrc.getString(i) ? null : rstSrc.getString(i).trim()
                    );
                    //	logger.debug(rstSrc.getString(i));
                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }


    }


    /**
     * 获取数据list<String列名>
     *
     * @param strQuery
     * @param objConnection
     * @return
     */
    public static List<String> queryListColName(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<String>();
        StringBuffer str = new StringBuffer();
        try {
            statement = objConnection.createStatement();
            logger.debug(strQuery);
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            //  int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {
                //for(int i=1;i<=noOfColumns;i++){
                if (!("".equals(rstSrc.getString(1))) && (!rstSrc.getString(1).startsWith("#"))) {
                    str.append(rstSrc.getString(1)).append("&");
                }
                //logger.debug(str);
                //	}

                if (!str.equals("") && str.length() >= 1) {

                    list.add(str.substring(0, str.length() - 1));
                    str.setLength(0);

                    //str = ;
                }


            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
    }


    /**
     * 获取列Map<String,String>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static Map<String, String> queryColMap(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        Map map = new LinkedHashMap();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);

            rsmd = rstSrc.getMetaData();

            int noOfColumns = rsmd.getColumnCount();
            int count = 1;
            String columnName = null;
            String colDataTypeName = null;
            int colDataType = 0;

            for (; count <= noOfColumns; ++count) {
                columnName = rsmd.getColumnName(count);
                colDataType = rsmd.getColumnType(count);
                colDataTypeName = rsmd.getColumnTypeName(count);
                int size = rsmd.getColumnDisplaySize(count);

                map.put(columnName, colDataTypeName);
                //	System.out.println("columnName=:"+columnName +">>>>colDataType=:"+colDataType+">>>>>colDataTypeName="+colDataTypeName+">>>>getColumnDisplaySize="+size);
                //	System.out.println("===========================================================================================");
            }
            return map;
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }

    }

    /**
     * 获取数据库表空间
     *
     * @param conn
     * @return
     */
    public static List<Map<String, Object>> getTargetTableSpaces(Connection conn, String dbType) {
        StringBuffer sb = new StringBuffer();
        if ("ORACLE".equals(dbType)) {//ORACLE数据库
            sb.append("select a.tablespace_name TBSNAME,a.bytes/1024/1024 TOTALSIZE,");
            sb.append("(a.bytes-b.bytes)/1024/1024 USEDSIZE,b.bytes/1024/1024 FREESIZE from ");
            sb.append("(select tablespace_name,sum(bytes) bytes from dba_data_files group by tablespace_name) a,");
            sb.append("(select tablespace_name,sum(bytes) bytes,max (bytes) largest from dba_free_space group by tablespace_name)b ");
            sb.append("where a.tablespace_name=b.tablespace_name and a.tablespace_name in (select TABLESPACE_NAME from dba_tablespaces   where contents !='TEMPORARY' and status='ONLINE' and contents !='UNDO') ");
            sb.append("order by ((a.bytes-b.bytes)/a.bytes) desc");
        } else if ("DB2".equals(dbType)) {//DB2数据库
            sb.append("select substr(tbsp_name,1,20) as TBSNAME,sum(tbsp_total_size_kb)/1024 as TOTALSIZE,");
            sb.append("sum(tbsp_used_size_kb)/1024 as USEDSIZE,sum(tbsp_free_size_kb)/1024 as FREESIZE ");
            sb.append("from SYSIBMADM.TBSP_UTILIZATION group by tbsp_name,tbsp_content_type,tbsp_page_size");
        } else if ("DB2DPF".equals(dbType)) {//DB2分区库数据库
            sb.append("select substr(tbsp_name,1,20) as TBSNAME,sum(tbsp_total_size_kb)/1024 as TOTALSIZE,");
            sb.append("sum(tbsp_used_size_kb)/1024 as USEDSIZE,sum(tbsp_free_size_kb)/1024 as FREESIZE ");
            sb.append("from SYSIBMADM.TBSP_UTILIZATION group by tbsp_name,tbsp_content_type,tbsp_page_size");
        }
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        Statement statement = null;
        ResultSet rst = null;
        try {
            statement = conn.createStatement();
            rst = statement.executeQuery(sb.toString());
            while (rst.next()) {
                Map<String, Object> map = new HashMap<String, Object>();
                map.put("TBSNAME", rst.getString("TBSNAME"));//表空间名字
                map.put("TBSSIZE", rst.getString("FREESIZE"));//表空间大小MB为单位
                list.add(map);
            }
        } catch (Exception e) {
            logger.error("retCode=9067;retMessage=获取数据库表空间异常，请检查当前数据库用户是否有权限访问系统表" + e.getMessage());
            //e.printStackTrace();
            return list;
        } finally {
            try {
                if (statement != null) {
                    statement.close();
                }
                if (rst != null) {
                    rst.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return list;
    }


    /**
     * 获取数据list<map<列（建议标题）名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<LinkedHashMap<String, String>> queryListMapByScan(String strQuery, Connection objConnection, String getFileCharset) throws SQLException {
        long startTime = System.currentTimeMillis();
        logger.info(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
            statement = objConnection.createStatement();
            // strQuery = "select * from SYSIBM.SYSTABLES";
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {

                map = new LinkedHashMap();
                for (int i = 1; i <= noOfColumns; i++) {
                    //2007 SYS.ANYDATA   2003 用户定义的集合

                    int dataType = rsmd.getColumnType(i);
                    try {
                        if (rsmd.isAutoIncrement(i)) {//如果为自增列,跳过
                            continue;
                        }
                    } catch (Exception e) {

                    }
                    if (dataType == 2004 || dataType == -2 || dataType == 2005 || dataType == -4
                            || dataType == 2007 || dataType == 2003 || dataType == -3 || dataType == -13
                    ) {
                        continue;
                    }
                    //	System.out.println("dataType=:"+dataType+"::"+rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));

                    if (getFileCharset.equalsIgnoreCase("ISO8859-1")
                            || getFileCharset.equalsIgnoreCase("WE8ISO8859P1")
                            || getFileCharset.equalsIgnoreCase("US7ASCII")
                    ) {
                        try {
                            //	logger.info(rsmd.getColumnLabel(i)+"||"+new String((rstSrc.getString(i)!=null?rstSrc.getString(i):"").getBytes("iso8859-1"),DB_CHARACTER));
                            map.put(rsmd.getColumnLabel(i), new String((rstSrc.getString(i) != null ? rstSrc.getString(i) : "").getBytes("iso8859-1"), DB_CHARACTER));

                        } catch (UnsupportedEncodingException e) {
                            // TODO Auto-generated catch block
                            map.put(rsmd.getColumnLabel(i), rstSrc.getString(i));
                            e.printStackTrace();
                        }
                    } else {

                        map.put(rsmd.getColumnLabel(i), rstSrc.getString(i));
                    }


                }
                list.add(map);
            }

            long endTime = System.currentTimeMillis();
            logger.info(strQuery + "执行取数据用时：" + (endTime - startTime) + "毫秒！");
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            e.printStackTrace();
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
    }


    /**
     * 获取数据list<map<列（建议标题）名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<LinkedHashMap<String, String>> queryTDListMapByScan(String strQuery, Connection objConnection, String getFileCharset) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<LinkedHashMap>();
        Map map = null;
        try {
            String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
            statement = objConnection.createStatement();
            // strQuery = "select * from SYSIBM.SYSTABLES";
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {

                map = new LinkedHashMap();
                for (int i = 1; i <= noOfColumns; i++) {
                    //2007 SYS.ANYDATA   2003 用户定义的集合

                    int dataType = rsmd.getColumnType(i);
                    if (rsmd.isAutoIncrement(i)) {//如果为自增列,跳过
                        continue;
                    }

                    if (dataType == 2004 || dataType == -2 || dataType == 2005 || dataType == -4
                            || dataType == 2007 || dataType == 2003 || dataType == -3 || dataType == -13
                    ) {
                        continue;
                    }
                    //	System.out.println("dataType=:"+dataType+"::"+rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));

                    if (getFileCharset.equalsIgnoreCase("ISO8859-1")) {
                        try {
                            map.put(rsmd.getColumnName(i), new String((rstSrc.getString(i) != null ? rstSrc.getString(i) : "").getBytes("iso8859-1"), DB_CHARACTER));

                        } catch (UnsupportedEncodingException e) {
                            // TODO Auto-generated catch block
                            e.printStackTrace();
                        }
                    } else {

                        //logger.info("rsmd.getColumnLabel(i)=:"+rsmd.getColumnLabel(i));
                        //logger.info("rsmd.getColumnName(count)=:"+rsmd.getColumnName(i));

                        map.put(rsmd.getColumnName(i), rstSrc.getString(i));
                    }


                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            e.printStackTrace();
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
    }

    /**
     * 获取数据去空格的内容list<map<列名，列内容>>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static List<HashMap<String, String>> getListMap(String strQuery, Connection objConnection) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List list = new ArrayList<HashMap>();
        Map map = null;
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            while ((rstSrc != null) && (rstSrc.next())) {
                map = new HashMap();
                for (int i = 1; i <= noOfColumns; i++) {
                    if (rsmd.getColumnTypeName(i).equalsIgnoreCase("DATE")) {
                        map.put(rsmd.getColumnName(i), rstSrc.getDate(i).toString());
                    } else {
                        map.put(rsmd.getColumnName(i),
                                null == rstSrc.getString(i) ? null : rstSrc.getString(i));
                    }
                }
                list.add(map);
            }
            return list;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
    }


    /**
     * 获取一个数据
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static String getColStr(String strQuery, Connection objConnection) throws SQLException {

        logger.debug(">>strQuery==:" + strQuery);
        Statement statement = null;
        ResultSet rstSrc = null;
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            String value = null;
            if ((rstSrc != null) && (rstSrc.next())) {
                value = rstSrc.getString(1);
            }
            return value;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }

    }

    /**
     * 获取类型,Map<列名和时间类型>
     *
     * @param querySql
     * @param sourceConn
     * @return
     * @throws SQLException
     */
    public static Map<String, String> getDateMap(String querySql,
                                                 Connection sourceConn) {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        Map<String, String> map = new HashMap<String, String>();
        try {
            statement = sourceConn.createStatement();
            rstSrc = statement.executeQuery(querySql);
            rsmd = rstSrc.getMetaData();

            int noOfColumns = rsmd.getColumnCount();
            int count = 1;
            String columnName = null;
            String colDataTypeName = null;
            int colDataType = 0;

            for (; count <= noOfColumns; ++count) {
                columnName = rsmd.getColumnName(count);
                colDataType = rsmd.getColumnType(count);
                colDataTypeName = rsmd.getColumnTypeName(count);
                int size = rsmd.getColumnDisplaySize(count);
                if ("DATE".equalsIgnoreCase(colDataTypeName)) {
                    map.put(columnName, colDataTypeName);
                }
            }
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + querySql);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
        return map;
    }

    /**
     * 获取列
     *
     * @param strQuery
     * @param objConnection
     * @return
     */
    public static List<String> queryAutoCols(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        List<String> cols = new ArrayList<String>();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            rsmd = rstSrc.getMetaData();
            int noOfColumns = rsmd.getColumnCount();
            logger.debug(">>noOfColumns==:" + noOfColumns);
            for (int i = 1; i <= noOfColumns; i++) {
                if (rsmd.isAutoIncrement(i)) {//如果自增
                    cols.add(rsmd.getColumnName(i));
                }
            }
            if (cols.size() >= 1) {
                return cols;
            } else {
                return null;
            }

        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }
    }

    public static long getSourceCount(long sourceCount, String database, Connection con, String tableOwner, String tableName) throws SQLException {

        String isPreCount = ParamUtil.getParamValue("ISPRECOUNT");//是否在预处理时获取表count

        isPreCount = (null == isPreCount || isPreCount.trim().equals("")) ? "N" : isPreCount;

        if ("Y".equalsIgnoreCase(isPreCount)) {
            if (database.equalsIgnoreCase("ORACLE")) {

                long startTime = System.currentTimeMillis();
                String strQuery = "select count(1) from \"" + tableOwner + "\"." + "\"" + tableName + "\"";
                //String strQuery = "select max(rownum) from \""+tableOwner+"\"."+"\""+tableName+"\"";

                long sourceCount1 = DBUtils.queryCount(strQuery, con);

                long endTime = System.currentTimeMillis();
                logger.info("获取表" + tableOwner + "." + tableName + "count用时：" + (endTime - startTime) / 1000 + "秒！");

                return sourceCount1;
            }
        } else {
            return sourceCount;
        }

        return sourceCount;

    }


    /**
     * 获取列Map<String,String>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static Map<String, String> queryColMap2(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        Map map = new LinkedHashMap();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            String columnName = null;
            while ((rstSrc != null) && (rstSrc.next())) {
                columnName = rstSrc.getString(1);
                //hive 分区表 # Partition Information  # col_name
                if (columnName.indexOf("#") == -1) {
                    map.put(columnName, columnName);
                }
            }

            return map;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            e.printStackTrace();
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;

                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }

    }


    /**
     * 获取列Map<String,String>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static Map<String, String> queryColMap3(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        Map map = new LinkedHashMap();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            String columnName = null;
            while ((rstSrc != null) && (rstSrc.next())) {
                columnName = rstSrc.getString(1);

                map.put(columnName, columnName);
            }

            return map;
        } catch (SQLException e) {
            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            e.printStackTrace();
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;

                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }

    }

    /**
     * 获取Map<String,String>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static Set<String> querySet(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        Set<String> map = new HashSet<String>();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);
            while ((rstSrc != null) && (rstSrc.next())) {
                map.add(rstSrc.getString(1));
            }
            return map;
        } catch (SQLException e) {

            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }

    }


    /**
     * 获取列Map<String,String>
     *
     * @param strQuery
     * @param objConnection
     * @return
     * @throws SQLException
     */
    public static Map<String, String> queryColValueMap(String strQuery, Connection objConnection) throws SQLException {
        Statement statement = null;
        ResultSet rstSrc = null;
        ResultSetMetaData rsmd = null;
        Map map = new LinkedHashMap();
        try {
            statement = objConnection.createStatement();
            rstSrc = statement.executeQuery(strQuery);

            rsmd = rstSrc.getMetaData();

            int noOfColumns = rsmd.getColumnCount();
            int count = 1;
            String columnName = null;
            String colDataTypeName = null;
            String columnLabelName = null;
            int colDataType = 0;


            while ((rstSrc != null) && (rstSrc.next())) {

                for (; count <= noOfColumns; ++count) {
                    columnLabelName = rsmd.getColumnLabel(count);
                    //  	columnName = rsmd.getColumnName(count);
                    colDataType = rsmd.getColumnType(count);
                    colDataTypeName = rsmd.getColumnTypeName(count);
                    int size = rsmd.getColumnDisplaySize(count);
                    map.put(columnLabelName, rstSrc.getString(count));
                    //	System.out.println("columnName=:"+columnName +">>>>colDataType=:"+colDataType+">>>>>colDataTypeName="+colDataTypeName+">>>>getColumnDisplaySize="+size);
                    //	System.out.println("===========================================================================================");
                }
            }


            return map;
        } catch (SQLException e) {

            logger.error("异常信息：" + e.getMessage() + "执行sql=：" + strQuery);
            throw new SQLException(e);
        } finally {
            try {
                if (rstSrc != null) {
                    rstSrc.close();
                }
                rstSrc = null;
                if (rsmd != null) {
                    rsmd = null;
                }
                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                logger.error(e.getMessage());
            }
        }

    }

}