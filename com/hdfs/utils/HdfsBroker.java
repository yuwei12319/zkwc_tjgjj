package com.hdfs.utils;


import java.io.*;
import java.net.URI;
import java.util.zip.ZipOutputStream;

import com.zhhr.util.ParamUtil;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;

import static org.apache.hadoop.io.IOUtils.*;


public class HdfsBroker {

    public Logger logger = Logger.getLogger(HdfsBroker.class);
    private static FileSystem fileSystem = null;


    private String ipAddress;
    private String port;

    public HdfsBroker() {
    }

    public HdfsBroker(String ipAddress, String port) {
        this.ipAddress = ipAddress;
        this.port = port;
    }

    /**
     * 测试HDFS是否可以连接
     *
     * @param ip
     * @param port
     * @param path
     * @return boolean
     */
    public String testConnection(String ip, String port, String path) {
        String flag = "";
        Configuration conf = new Configuration();
        //String txtFilePath = "hdfs://192.168.20.20:9000/test";
        String txtFilePath = "hdfs://" + ip + ":" + port + path;
        FileSystem fileSystem;
        try {
            fileSystem = FileSystem.get(java.net.URI.create(txtFilePath), conf);
            if (fileSystem.isDirectory(new Path(txtFilePath)) || fileSystem.isFile(new Path(txtFilePath))) {
                //	flag = true;
                logger.info("HDFS:" + txtFilePath + "连接成功!");
            } else {
                flag = "HDFS:" + txtFilePath + "连接错误!";
                logger.info("HDFS:" + txtFilePath + "连接错误!");
            }
        } catch (IOException e) {
            flag = e.toString();
            logger.info("HDFS:" + txtFilePath + "连接异常!   " + flag);
            e.printStackTrace();
        }

        return flag;
    }

    public static void download(String file, Configuration conf){

        FileSystem fs = null;
        try {
            fs = FileSystem.get(URI.create(file),conf);
        } catch (IOException e) {
            e.printStackTrace();
        }
        InputStream is = null;
        try {
            is = fs.open(new Path(file));
        } catch (IOException e) {
            e.printStackTrace();
        }
        try {
            copyBytes(is,new FileOutputStream(new File("c:\\220622.txt")),2048,true);
        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    //
    public static void main(String[] arg) throws IllegalArgumentException, IOException {
        String localFile = "C:\\DLA_F_COR_CFC010PF.txt", createHDFSPath = "/tuomin2/";
        //HdfsBroker hdfsBroker=new HdfsBroker("10.51.203.210","9000");
        //HdfsBroker hdfsBroker=new HdfsBroker("10.51.203.209","9000");

       // HdfsBroker hdfsBroker=new HdfsBroker("10.51.252.44","9000");//沙箱
        HdfsBroker hdfsBroker=new HdfsBroker("10.51.252.42","9000");//数据湖  东方通/dla/etl_data/  共享文件  /dla/Share/
        Configuration conf =   hdfsBroker.connectHDFS2();

        String file ="hdfs://10.51.252.42:9000/dla/Share/20220601/ATM_DEV_BASE_INFO_U_20220601_A.dat";
        download(file,conf);
//
 //       mkdirHDFSPath("/tuomin2/");
//        hdfsBroker.deleteHDFSPath("/tuomin2/DLA_F_COR_CFC010PF_1.txt");

 //       hdfsBroker.deleteHDFSPath("/tuomin2/DLA_F_COR_CFC010PF_2.txt");
 //       hdfsBroker.deleteHDFSPath("/tuomin2/DLA_F_COR_CFC010PF_3.txt");
 //       hdfsBroker.deleteHDFSPath("/tuomin2/DLA_F_COR_CFC010PF_4.txt");
 //       hdfsBroker.deleteHDFSPath("/tuomin2/DLA_F_COR_CFC010PF_5.txt");
//
//        long startTime = System.currentTimeMillis();
 //      fileSystem.copyFromLocalFile(new Path(localFile), new Path(createHDFSPath));
//
//        long endTime = System.currentTimeMillis();
//
//        System.out.println((endTime - startTime) / 10000 + "秒！");

//		try {
//			uploadHDFS(localFile,createHDFSPath);
//		} catch (IllegalArgumentException e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		} catch (IOException e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
    }


    public void connectHDFS() {
        Configuration conf = new Configuration();
        String hadoop_user_name = ParamUtil.getParamValue("TASK_HDFS_HADOOP_USER_NAME");
        System.setProperty("HADOOP_USER_NAME",hadoop_user_name);
        conf.set("fs.defaultFS", "hdfs://" + ipAddress + ":" + port);
        try {
            fileSystem = FileSystem.get(conf);
            FileStatus fileStatus = fileSystem.getFileLinkStatus(new Path("/"));
            System.out.println(fileStatus.isDirectory());
            System.out.println("----------登录完成！----");
        } catch (IOException e) {
            System.out.println("----------登录异常！----"+e.getMessage());
            e.printStackTrace();
        }

    }

    public Configuration connectHDFS2() {
        Configuration conf = new Configuration();
        String hadoop_user_name = "hadoop";
        System.setProperty("HADOOP_USER_NAME",hadoop_user_name);
        conf.set("fs.defaultFS", "hdfs://" + ipAddress + ":" + port);
        try {
            fileSystem = FileSystem.get(conf);
            FileStatus fileStatus = fileSystem.getFileLinkStatus(new Path("/"));
            System.out.println(fileStatus.isDirectory());
            System.out.println("----------登录完成！----");
        } catch (IOException e) {
            System.out.println("----------登录异常！----"+e.getMessage());
            e.printStackTrace();
        }
        return conf;

    }

    public static void mkdirHDFSPath(String createHDFSPath){
        Path str = new Path(createHDFSPath);
        try {
            fileSystem.mkdirs(str);
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println("创建成功！" + createHDFSPath);
    }

    public  void deleteHDFSPath(String createHDFSPath){
        Path str = new Path(createHDFSPath);
        try {
            fileSystem.delete(str,true);
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println("删除成功！" + createHDFSPath);
    }

    public void uploadHDFS(File tableFile, String createHDFSPath) {
        FileInputStream in = null;
        try {
            in = new FileInputStream(tableFile.getAbsolutePath());
            FSDataOutputStream out = null;
            out = fileSystem.create(new Path(createHDFSPath+tableFile.getName()),true);
            byte[] b = new byte[1024 * 1024];
            int read = 0;
            while ((read = in.read(b)) > 0) {
                out.write(b, 0, read);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println("上传成功！");
    }




    public void uploadHDFS2(File tableFile, String createHDFSPath) {
        logger.info("上传hdfs！AbsolutePath=:"+tableFile.getAbsolutePath());
        logger.info("上传hdfs！getPath=:"+tableFile.getPath());
        logger.info("上传hdfs！createHDFSPath=:"+createHDFSPath);
        try {
            fileSystem.copyFromLocalFile(new Path(tableFile.getAbsolutePath()), new Path(createHDFSPath));
        } catch (IOException e) {
            logger.info("上传失败！"+e.getMessage());
            e.printStackTrace();
            return;
        }

        logger.info("上传成功！");

    }



}
