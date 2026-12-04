package com.hdfs.utils;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;

public class HdfsUtils {
	private static FileSystem fileSystem = null;


	public static void connectHDFS(String localFile,String createHDFSPath){
		System.setProperty("HADOOP_USER_NAME","hadoop");
		Configuration conf = new Configuration();

		conf.set("fs.defaultFS","hdfs://10.51.203.209:9000");
		try{
			 fileSystem = FileSystem.get(conf);
		//	FileStatus fileStatus = fileSystem.getFileLinkStatus(new Path("/"));
		//	System.out.println(fileStatus.isDirectory());
			System.out.println("----------登录完成！----");
		//	fileSystem.copyFromLocalFile(new Path(localFile), new Path(createHDFSPath));
		//	System.out.println("上传成功！");
		//	fileSystem.close();
		}catch(IOException e){
			e.printStackTrace();
		}
		
	}
	
	public static void mkdirHDFSPath(String createHDFSPath) throws IllegalArgumentException, IOException{
		Path str = new Path(createHDFSPath);
		fileSystem.mkdirs(str);
		System.out.println("创建成功！"+createHDFSPath);
	}
	
	public static void deleteHDFSPath(String createHDFSPath) throws IllegalArgumentException, IOException{
		Path str = new Path(createHDFSPath);
		fileSystem.delete(str);
		System.out.println("删除成功！"+createHDFSPath);
	}
	
	public static void uploadHDFS(String localFile,String createHDFSPath) throws IllegalArgumentException, IOException{
		FileInputStream in = new FileInputStream(localFile);
		FSDataOutputStream out = fileSystem.create(new Path(createHDFSPath));
		byte[] b = new byte[1024*1024];
		int read =0;
		while((read = in.read(b))>0){
			out.write(b,0,read);
		}
		System.out.println("上传成功！");
		
	}
	
	public static void main(String[] arg) throws IllegalArgumentException, IOException{
		String localFile="C:/I_COR_AAPF20.txt",createHDFSPath="/tuomin2/";
		connectHDFS(localFile,createHDFSPath);


		mkdirHDFSPath("/tuomin2/20220530/");
		//deleteHDFSPath("/hd_organization.sql");


		
		long startTime = System.currentTimeMillis();
		//fileSystem.copyFromLocalFile(new Path(localFile), new Path(createHDFSPath));
		
		long endTime = System.currentTimeMillis();
		
		System.out.println((endTime-startTime)/10000+"秒！");
		
		
		/*try {
			uploadHDFS(localFile,createHDFSPath);
		} catch (IllegalArgumentException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}*/
	}

}
