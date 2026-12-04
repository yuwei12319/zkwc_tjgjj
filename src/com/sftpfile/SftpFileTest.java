package com.sftpfile;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Map;

import com.core.utils.FileUtils;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpException;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;

public class SftpFileTest {

	/**
	 * @param args
	 * @throws Exception 
	 * @throws SftpException 
	 * @throws JSchException 
	 */
	public static void main(String[] args) throws JSchException, SftpException, Exception {
		// TODO Auto-generated method stub
		SftpFileUtil SftpFileUtil = new SftpFileUtil();
		
		SftpFile sftpFile1 = new SftpFile();
		
		SftpFile sftpFile = new SftpFile("root","huarui901","172.16.1.201",22);
		
		String remotePath_fileName = "/root/yuw/03.txt";
		String strFileCharacter ="GBK";
		String splitTag=",";
		String fileHeader="N"; // Y有头    T 无头无列   N 无头有列 
		String fileSuffix="";
		
		long fileFrontLength=2;


		List<Map> list = SftpFileUtil.getSftpFileScanData( sftpFile, strFileCharacter, splitTag,
				fileHeader, fileSuffix,remotePath_fileName,fileFrontLength);
		
		for(Map<String,String> map:list){
			
			  for (Map.Entry<String,String> entry : map.entrySet()) {  
				     
			       System.out.println("Key = " + entry.getKey() + ", Value = " + entry.getValue());  
			     
			   }  
		}
		

		
		
	}

}
