package com.postgresql;


import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.apache.commons.lang3.StringUtils;
import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;


/**
* gp数据导入导出工具类
* 
* Date: 2017年6月2日 <br>
* Copyright (c) 2017 xxx.com <br>
* 
* @author panyl
*/
public class GpDataUtils {
   private static Logger logger = LoggerFactory.getLogger(GpDataUtils.class);
   public static void main(String[] args) throws Exception {
	   //sed -i 's/"//g' /home/lxh/dump_t/file/BJBANK/F_COR_SA8MXFH.csv
		String shell=" sed -i 's/\"//g'   ";
		System.out.println("--->"+shell);
	  // importData(DataSource dataSource, String table, String delimiter, String file)
	   
   }

	    /**
	     * 将表中的数据导出到本地文件
	     *
	     * @param connection   连接
	     * @param filePath     文件路径
	     * @param tableOrQuery 表名 或者查询语句
	     * @throws SQLException SQLException
	     * @throws IOException  IOException
	     */
	    public static void copyToFile(Connection connection, String filePath, String tableOrQuery)
	            throws SQLException, IOException {
	        FileOutputStream fileOutputStream = null;
	        try {
	            CopyManager copyManager = new CopyManager((BaseConnection) connection);
	            fileOutputStream = new FileOutputStream(filePath);
	            String copyOut = "COPY " + tableOrQuery + " TO STDOUT DELIMITER AS ','";
	            final long line = copyManager.copyOut(copyOut, fileOutputStream);
	            System.out.println(line);
	        } finally {
	            if (fileOutputStream != null) {
	                try {
	                    fileOutputStream.close();
	                } catch (IOException e) {
	                    e.printStackTrace();
	                }
	            }
	        }
	    }

	    /**
	     * 将文件中的数据导入到数据库中
	     *
	     * @param connection 连接
	     * @param filePath   文件路径
	     * @param tableName  表名
	     * @throws SQLException SQLException
	     * @throws IOException  IOException
	     * @return long  导入的行数
	     */
	    public static long copyFromFile(Connection connection, String filePath,  String delimiter,String tableName)
	            throws SQLException, IOException {
	        FileInputStream fileInputStream = null;
	        try {
	            CopyManager copyManager = new CopyManager((BaseConnection) connection);
	            fileInputStream = new FileInputStream(filePath);
	            String copyIn = "COPY " + tableName + " FROM STDIN DELIMITER AS '"+  delimiter+"'";
	            return copyManager.copyIn(copyIn, fileInputStream);
	        } finally {
	            if (fileInputStream != null) {
	                try {
	                    fileInputStream.close();
	                } catch (IOException e) {
	                    e.printStackTrace();
	                }
	            }
	        }
	    }
}