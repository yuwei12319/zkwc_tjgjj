package com.zhhr.util;

import com.core.utils.StringEncrypter;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import org.apache.calcite.rel.core.SetOp;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class OceanBaseUtil {

   // 10.51.241.100：2883
   // shuju_group               oracle    DDP1 DDp@123456!
   // shuju_group_mysql    mysql    ddp2  DDp@123456!
    //com.oceanbase.jdbc.Driver

    public static void main(String[] args) {

        //  logger.info("获取ORACLE数据库连接成功！！");

     Connection conn =  oracleConn();

        try {

            for(int i=200001;i<=2000000;i++){
                String insertSql = "insert into hr_test2 values("+i+",'张三"+i+"','北京市"+i+"','13222222222',sysdate)";
                executeSql(insertSql,conn);
            }




        } catch (SQLException throwables) {
            throwables.printStackTrace();
        }finally{
            try{
                conn.close();
            }catch(Exception e){
                e.printStackTrace();
            }

        }

        //mysqlConn();
        System.out.println("入库完成！");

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
            System.out.println("异常信息：" + e.getMessage() + "执行sql=：" + strInsert);
            throw new SQLException(e);

        } finally {
            try {

                if (statement != null) {
                    statement.close();
                }
                statement = null;
            } catch (Exception e) {
                System.out.println("执行SQL==：" + strInsert + "|异常信息：：" + e.getMessage());
            }
        }

    }



    public static Connection oracleConn(){
     //   int port = 1521;
        int port = 2883;
        String ip ="10.51.241.100";
        String dataBaseName = "DDP1";
        //String dataBaseName = "shuju_group";
        //String user = "DDP1";

        String user = "DDP1@shuju_group#Development_ENV";

        String pass = "DDp@123456!";
        String url = "jdbc:oceanbase://"+ip+":"+port+"/"+dataBaseName+"?pool=false";
        System.out.println("oracle_url=:"+url);
        String driName =  "com.oceanbase.jdbc.Driver";

        //  logger.debug(url);
        try {
            Class.forName(driName);//指定连接类型
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
        try {
            Connection  conn = DriverManager.getConnection(url, user, pass);//获取连接
            System.out.println("oracle连接成功！");
            return conn;
        } catch (SQLException throwables) {
            System.out.println("oracle连接异常！");
            throwables.printStackTrace();
        }
        return null;
    }

    public static Connection mysqlConn(){
        int port = 2883;
       String ip ="10.51.241.100";
      //  String ip ="10.51.254.90";
     //   String dataBaseName = "shuju_group_mysql";
        String dataBaseName = "ddp2";

        //String user = "ddp2";
        String user = "ddp2@shuju_group_mysql#Development_ENV";

        String pass = "DDp@123456!";
        String url = "jdbc:oceanbase://"+ip+":"+port+"/"+dataBaseName+"?pool=false";

        System.out.println("url==:"+url);
        String driName =  "com.oceanbase.jdbc.Driver";

        //  logger.debug(url);
        try {
            Class.forName(driName);//指定连接类型
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
        try {
            Connection  conn = DriverManager.getConnection(url, user, pass);//获取连接
            System.out.println("mysql连接成功！");
            return conn;
        } catch (SQLException throwables) {
            System.out.println("mysql连接异常！");
            throwables.printStackTrace();
        }
        return null;
    }


    public Connection makeOracleConnection(String sourceTargetId) throws  Exception {
        Connection conn = null;
        String pass ="";
        StringEncrypter stringEncrypter = new StringEncrypter("DESede");

        SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
        SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
        String ip = std.getIpAddress();
        int port = std.getPortNumber();
        String dataBaseName = std.getDatabaseName();
        String user = std.getDatabaseUser();
        pass = std.getDatabasePassword();
        pass = stringEncrypter.decrypt(pass);
        String url = "jdbc:oracle:thin:@"+ip+":"+port+":"+dataBaseName;
        String source_url = std.getUrl();
        String driName =  "oracle.jdbc.OracleDriver";

        if(source_url!=null && !source_url.equals("")){
            Class.forName(driName);//指定连接类型
            conn = DriverManager.getConnection(source_url,user,pass);
          //  logger.info("获取ORACLE数据库连接成功！！");
        }else{
          //  logger.debug(url);
            Class.forName(driName);//指定连接类型
            conn = DriverManager.getConnection(url, user, pass);//获取连接
          //  logger.info("获取ORACLE数据库连接成功！！");
        }
        return conn;
    }
}
