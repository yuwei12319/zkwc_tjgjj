package com.cirrodata.mask.db2file;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;


public class HdfsdownloadLocalFile {

	/**
	 * @param args
	 * @throws IOException 
	 */
	public static void main(String[] args) throws IOException {
		// TODO Auto-generated method stub

		/*String dest = "hdfs://10.160.120.35:9000/zh_test1.csv ";
		String local = "D://xcloudFiles//zh_test1.csv";
		Configuration conf = new Configuration();
		FileSystem fs = FileSystem.get(URI.create(dest),conf);
		FSDataInputStream fsdi = fs.open(new Path(dest));
		OutputStream output = new FileOutputStream(local);
		IOUtils.copyBytes(fsdi,output,4096,true);*/
		
//		connectHDFS();
	//	String hdfsURL = "hdfs://10.160.110.188:9000";
	//	String hdfsPath = "/tuomin/PDM_BAK/TEST1";
		//String hdfsPath = "/tuomin/TEST1";
		String LocalPath = "C:/TEST2";
		//String CIRRODATA_HDFS_USER = "hadoop";
		
		String CIRRODATA_HDFS_USER = args[0];
		
		String hdfsURL = args[1];
		
		String hdfsPath = args[2];
		
		/*try {
			download(hdfsURL,hdfsPath,LocalPath);
		} catch (URISyntaxException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}*/
		String hdfsName ="fs.defaultFS";
		deleteTmpHDFS(hdfsName,CIRRODATA_HDFS_USER,hdfsURL,hdfsPath);
		
	}
	
	
	public static void connectHDFS(){
		Configuration conf = new Configuration();
		conf.set("fs.defaultFS","hdfs://10.160.110.188:9000");
		try{
			FileSystem fileSystem = FileSystem.get(conf);
			FileStatus fileStatus = fileSystem.getFileLinkStatus(new Path("/tuomin"));
			System.out.println(fileStatus.isDirectory());
			System.out.println("----------登录完成！----");
		}catch(IOException e){
			e.printStackTrace();
		}
		
	}

	public static void download(String hdfsURL, String hdfsPath, String LocalPath) throws IOException, URISyntaxException {
		long start = System.currentTimeMillis();
		System.out.println("开始下载HDFS文件{" + hdfsPath + "}");
		String CIRRODATA_HDFS_USER = "hdfs";
		FileSystem fs;
		try {
			fs = FileSystem.get(new URI(hdfsURL), new Configuration(),CIRRODATA_HDFS_USER);
			InputStream in = fs.open(new Path(hdfsPath));
			OutputStream out = new FileOutputStream(LocalPath);
			IOUtils.copyBytes(in, out, 4096, true);
			System.out.println("下载HDFS文件{" + hdfsPath + "},耗时：" + (System.currentTimeMillis() - start) / 1000.0 + "秒");
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			System.out.println("开始下载HDFS文件{" + hdfsPath + "}异常"+e.getMessage());
		}
		
	}

	public static void deleteTmpHDFS(String hdfsName,String CIRRODATA_HDFS_USER,String hdfsURL, String hdfsPath) {
		FileSystem fs = null;
		
		Configuration	conf = new Configuration();
		conf.set(hdfsName, hdfsURL);
		try {
			
			fs = FileSystem.get(new URI(hdfsURL), conf,CIRRODATA_HDFS_USER);
			boolean b=fs.deleteOnExit(new Path(hdfsPath));
			
			
			
			//boolean d=fs.delete(new Path(hdfsPath), true);
			//boolean d=fs.delete(new Path(hdfsPath));
			//System.out.println("删除HDFS文件{" + hdfsPath + "}：返回值d="+d);
			
			System.out.println("删除HDFS文件{" + hdfsPath + "}：返回值b="+b);
			
			boolean p=fs.exists(new Path(hdfsPath));
			
			System.out.println("判断HDFS文件{" + hdfsPath + "}：返回值p="+p);
		} catch (Exception e) {
			e.printStackTrace();
			System.out.println("删除HDFS文件{" + hdfsPath + "}异常"+e.getMessage());
		}
		
	}
	
}

