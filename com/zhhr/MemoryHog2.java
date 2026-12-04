package com.zhhr;

import javax.net.ssl.SSLContext;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class MemoryHog2 {

    private static final AtomicLong sequence = new AtomicLong(0);

    public static long getNextNumber() {
        return sequence.incrementAndGet(); // 每次调用都会生成一个新的唯一数字
    }

    public static void main(String[] args) throws NoSuchAlgorithmException {

        System.out.println("开始-----------start-----" );
        ExecutorService executor = Executors.newFixedThreadPool(5); // 创建固定大小的线程池
        for (int i = 0; i < 50; i++) {
            executor.execute(new MyTask()); // 提交任务到线程池
        }
        executor.shutdown(); // 关闭线程池，不再接受新任务，等待已提交的任务完成后再关闭线程池中的所有线程。


        UUID uuid = UUID.randomUUID();
        long uniqueNumber = uuid.getLeastSignificantBits(); // 获取其中一个长整型唯一值
       // System.out.println("Unique Number: " + uniqueNumber);

       // System.out.println("**".length());
       // System.out.println("---".length());


        Date now = new Date(); // 获取当前日期和时间
        long timestamp = now.getTime(); // 获取当前时间的毫秒表示
       // System.out.println("当前时间的毫秒表示: " + timestamp);

        int n = 10000;  // 上限值
        int randomNumber = (int) (Math.random() * n);


       // int j = Integer.parseInt(args[0]);
        int j =100;
        List<byte[]> list = new ArrayList<>();
        int i=0;
        /* while(true){
             i++;
             byte[] b = new byte[1048576*100];//??η???100MB???
             list.add(b);
             try {
                 Thread.sleep(1*1000);
             } catch (InterruptedException e) {
                 e.printStackTrace();
             }
             System.out.println("--------i------"+i);
             if(i==j){
                 break;
             }
         }*/

         //System.out.println("--------adfadsf------");
    }

    static class MyTask implements Runnable {
        public void run() {
            // 在这里写你的线程任务
          //  System.out.println("Thread is running: " + Thread.currentThread().getName());
          //  http://47.92.195.98/yuwtest/
          //  root/ root1987@
            // 获取指定范围内的随机整数
            String ip = "47.92.195.98";
            int port = 3306;
            String FILE_CHARSET = "UTF8";
            String dataBaseName = "yuwtest";
            String user = "root";
           String  pass = "root1987@";
            // String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET+"&amp;zeroDateTimeBehavior=convertToNull";
            //String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET;
            //String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?characterEncoding="+FILE_CHARSET+"&zeroDateTimeBehavior=convertToNull&serverTimezone=GMT%2b8";

            String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName;
            String driName = "com.mysql.cj.jdbc.Driver";
            Connection conn = null;
            try {
                Class.forName(driName);//指定连接类型
               // System.out.println("驱动加载成功！");
               // System.out.println("url=："+url);
                conn = DriverManager.getConnection(url, user, pass);//获取连接
               // System.out.println("连接成功！");
            } catch (ClassNotFoundException | SQLException e) {
                e.printStackTrace();
            }

            Statement statement = null;
            ResultSet rstSrc = null;
            String strQuery ="SELECT nextval('wftodo_seq') aa  FROM DUAL";
            try {
                statement = conn.createStatement();
                rstSrc = statement.executeQuery(strQuery);
            } catch (SQLException throwables) {
                throwables.printStackTrace();
            }
            try {
            while (rstSrc != null && rstSrc.next()) {
                       System.out.println(
                               System.currentTimeMillis()+"|"+
                               rstSrc.getString("aa"));
            }

            } catch (SQLException e) {
               e.printStackTrace();
            }

        }
    }
}
