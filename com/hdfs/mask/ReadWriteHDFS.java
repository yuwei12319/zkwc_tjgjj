package com.hdfs.mask;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;

public class ReadWriteHDFS {
	public static boolean getStringByTXT(String sourceTxtFilePath, Configuration sourceConf,
			Configuration targetConf,String targetTxtFilePath)
	{

		//StringBuffer buffer = new StringBuffer();
		FSDataInputStream in = null;
		FSDataOutputStream out = null;
		BufferedReader bufferedReader = null;
		String lineTxt = null;
		try
		{
			

			FileSystem sourceFileSystem = FileSystem.get(URI.create(sourceTxtFilePath),sourceConf);
			FileSystem targetFileSystem = FileSystem.get(URI.create(targetTxtFilePath),targetConf);
			
			//读文件的过程中把编码设置一致，例如读编码设置成UTF-8的，写文件也写成UTF-8
			in = sourceFileSystem.open(new Path(sourceTxtFilePath));
			out = targetFileSystem.create(new Path(targetTxtFilePath));
			 
			bufferedReader = new BufferedReader(new InputStreamReader(in));	
			int rows=0;
			while ((lineTxt = bufferedReader.readLine()) != null)
			{
                ++rows;  
				String[] columns = lineTxt.split(",");
				for(int i=0;i<columns.length;i++){
					//System.out.println(columns[i]);
				}
                
               String temp=new String(lineTxt.getBytes(),"GBK");
					System.out.println(temp);
					//masking
					
					
					out.writeUTF(temp);
					if(rows>5){
						return true;
					}

				
			}
		} catch (Exception e)
		{
			e.printStackTrace();
		} finally
		{
			if (bufferedReader != null)
			{
				try
				{
					bufferedReader.close();
				} catch (IOException e)
				{
					e.printStackTrace();
				}
			}
		}

		return true;
	}
	public static void main(String[] args) {
		Configuration sourceConf = new Configuration();
		Configuration targetConf = new Configuration();
		String txtFilePath = "hdfs://192.168.20.20:9000/test/Table1.txt";
		String targetTxtFilePath = "hdfs://192.168.20.20:9000/test/Table2.txt";
		boolean mbline = getStringByTXT(txtFilePath, sourceConf,targetConf,targetTxtFilePath);
		System.out.println(mbline);

	}

}
