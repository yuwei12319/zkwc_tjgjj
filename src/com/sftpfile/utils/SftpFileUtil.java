package com.sftpfile.utils;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Vector;
import javax.transaction.SystemException;
import org.apache.log4j.Logger;
import Edms.StringEncrypter;
import Edms.StringEncrypter.EncryptionException;
import com.core.utils.FileUtils;
import com.core.utils.StringUtils;
import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.ChannelShell;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpATTRS;
import com.jcraft.jsch.SftpException;
import com.jcraft.jsch.ChannelSftp.LsEntry;
import com.sftpfile.entity.SftpFile;
import com.zhhr.dao.SftpPackageFileMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SftpPackageFile;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.RetMessage;
public class SftpFileUtil {
	
	private static Logger logger = Logger.getLogger(SftpFileUtil.class);  
	
	//private static SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
	
	
	/**
	 * 获取sftp对象
	 * @param sftpFile
	 * @return
	 * @throws JSchException
	 */
	public static SftpFile getSftpFile(SftpFile sftpFile) throws JSchException{
		SftpFile  SftpFileNew = new SftpFile();
		JSch jsch = new JSch();// 创建JSch对象
		Session session = jsch.getSession(sftpFile.getUser(),sftpFile.getHost(),sftpFile.getPort());// 根据用户名、主机ip、端口号获取一个Session对象
		session.setPassword(sftpFile.getPasswd());// 设置密码
		Properties config = new Properties();
		config.put("StrictHostKeyChecking", "no");
		session.setConfig(config);// 为Session对象设置properties
		session.setTimeout(60*60*1000);// 1个小时，设置超时
		session.connect();// 通过Session建立连接
		ChannelSftp	channel = (ChannelSftp) session.openChannel("sftp");
		channel.connect();
		SftpFileNew.setSession(session);
		SftpFileNew.setChannel(channel);
		logger.info(sftpFile.getHost()+"SFTP登陆成功！");
		return SftpFileNew;
	}
	
	/**
	 * 关闭sftp连接
	 * @param sftpFile
	 * @throws JSchException
	 */
	public static void closeChannel(SftpFile sftpFile) throws JSchException{
		// 关闭
		if(null != sftpFile && sftpFile.getChannel()!=null) {
			sftpFile.getChannel().disconnect();
		}
		if(null != sftpFile && sftpFile.getSession()!=null) {
			sftpFile.getSession().disconnect();
		}
		
	}
	
	
	
	/**
	 * 读取sftp远程文件
	 * @param sftpFile
	 * @param remotePath_fileName
	 * @throws JSchException
	 * @throws SftpException
	 * @throws IOException
	 */
	public  void readFile(SftpFile sftpFile,String remotePath_fileName) throws JSchException, SftpException, IOException{
		InputStream is = sftpFile.getChannel().get(remotePath_fileName);
		BufferedReader reader = new BufferedReader(new InputStreamReader(is));
		char[] buffer = new char[1024];
		int a;
		while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
			String s = new String(buffer, 0, a);
		//	System.out.println(s);
		}
	}
	
	
	/**
	 * 读取sftp远程文件
	 * @param sftpFile
	 * @param remotePath_fileName
	 * @throws Exception 
	 */
	public static List<String> getListReadFile(SftpFile sftpFile,String remotePath_fileName,int l) throws Exception{
		
		
		if(remotePath_fileName.endsWith(".")){
			//logger.error(">Exception>remotePath_fileName==:"+remotePath_fileName,e);
			throw new Exception ("非正常目录!");
		}
		InputStream is = null;
		BufferedReader reader = null;
		List<String> list = null;
		try{
			logger.info(">>remotePath_fileName==:"+remotePath_fileName);
			is = sftpFile.getChannel().get(remotePath_fileName);
			reader = new BufferedReader(new InputStreamReader(is,sftpFile.getFileCharacter()));//,sftpFile.getFileCharacter()
			//char[] buffer = new char[1024];
			int a;
			int b=0;
			list = new ArrayList<String>();
		//	while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
			
			
			if(null != reader){
				String s =reader.readLine();
				while (s  != null) {
				//	String s = new String(buffer, 0, a);
					
					++b;
					list.add(s);
					s =reader.readLine();
					if(b==l){
						break;
					}
				}
			}
			
			
		}catch(Exception e){
		//	e.printStackTrace();
			logger.error(">Exception>remotePath_fileName==:"+remotePath_fileName+"|sftpFile.getFileCharacter()=:"+sftpFile.getFileCharacter(),e);
			throw new Exception (e);
		}finally{
			
			if(null!=is)
			is.close();
			if(null!=reader)
			reader.close();
			
		}
		
		return list;
	}
	
	
	public  InputStream getIsByReadFile(SftpFile sftpFile,String remotePath_fileName) throws JSchException, SftpException, IOException{
		
		try{
			InputStream is = sftpFile.getChannel().get(remotePath_fileName);
			return is;
		}catch(SftpException e){
			e.printStackTrace();
			logger.error("远程文件异常remotePath_fileName："+remotePath_fileName+e.getMessage());
			throw new SftpException (0, remotePath_fileName);
		}
		
	}
	
	
	public  InputStreamReader getIsrByReadFile(SftpFile sftpFile,String remotePath_fileName) throws JSchException, SftpException, IOException{
		
		logger.info("[[remotePath_fileName===:"+remotePath_fileName);
		
		InputStream is = sftpFile.getChannel().get(remotePath_fileName);
		
		InputStreamReader isr = new InputStreamReader(is,sftpFile.getFileCharacter());
		
		/*BufferedReader reader = new BufferedReader(isr);
		char[] buffer = new char[1024];
		int a;
		while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
			String s = new String(buffer, 0, a);
			System.out.println(s);
		}*/
		
		return isr;
	}
	
	
/*	public static InputStream getIsByReadFile(SftpFile sftpFile,String remotePath_fileName) throws JSchException, SftpException, IOException{
		
		logger.info("[[remotePath_fileName===:"+remotePath_fileName);
		
		InputStream is = sftpFile.getChannel().get(remotePath_fileName);
		
	//	InputStreamReader isr = new InputStreamReader(is);
		
		BufferedReader reader = new BufferedReader(isr);
		char[] buffer = new char[1024];
		int a;
		while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
			String s = new String(buffer, 0, a);
			System.out.println(s);
		}
		
		return is;
	}*/
	
	/**
	 * 写入sftp远程文件
	 * @param sftpFile
	 * @param remotePath
	 * @param fileName
	 * @param str
	 * @throws JSchException
	 * @throws SftpException
	 */
	public  void writeFile(SftpFile sftpFile,String remotePath,String fileName,String str) throws JSchException, SftpException{
		logger.info("获取 channel---->remotePath+:"+remotePath+"|fileName=:"+fileName);
		// 读取远程文件
		
		InputStream inputStream = new ByteArrayInputStream(str.getBytes());
		sftpFile.getChannel().cd(remotePath);
		sftpFile.getChannel().put(inputStream, fileName,2);
		
		logger.info("写入完成~!");
	//	sftpFile.getChannel()._put(arg0, arg1, arg2, arg3)
	}
	
	
	/**
	 * 删除文件
	 * @param sftpFile
	 * @param remotePath
	 * @param fileName
	 * @throws JSchException
	 * @throws SftpException
	 */
	public  void deleteFile(SftpFile sftpFile,String remotePath,String fileName) throws JSchException, SftpException{
		
		logger.info(fileName+"删除开始~!");
		// 读取远程文件
		//sftpFile.getChannel().cd(remotePath);
		
		if(isDirExist(fileName,sftpFile)){
			sftpFile.getChannel().rm(fileName);	
			logger.info(fileName+"删除完成~!");
		}else{
			logger.info(fileName+"不存在，删除完成~!");
		}
		
		
		
	//	sftpFile.getChannel()._put(arg0, arg1, arg2, arg3)
	}
	
	public  void createFile() throws JSchException, SftpException{
		SftpFile sftpFile = new SftpFile();
		sftpFile.setHost("172.16.1.201");
		sftpFile.setPasswd("huarui901");
		sftpFile.setPort(22);
		sftpFile.setUser("root");
		
		 sftpFile = getSftpFile(sftpFile);//获取channel
		String remotePath_fileName="/root/yuw/file_target/";
		writeFile(sftpFile, remotePath_fileName, "aa.txt", "3");
		
	}
	
	public static void main(String[] args) throws JSchException, SftpException, IOException {
		
		System.out.println("-------------------start!--");
		/*SftpFile sftpFile = new SftpFile();  sftpFile.setHost("172.16.1.201");
		sftpFile.setPasswd("huarui901");sftpFile.setPort(22);sftpFile.setUser("root");
		 sftpFile = getSftpFile(sftpFile);//获取channel
		 */
		 
		 
		 SftpFile sftpTargetFile = new SftpFile(); 
		// sftpTargetFile.setHost("172.16.1.120");
		 sftpTargetFile.setHost("172.16.1.201");
		 sftpTargetFile.setPasswd("huarui901");sftpTargetFile.setPort(22);sftpTargetFile.setUser("root");
		 sftpTargetFile = getSftpFile(sftpTargetFile);//获取channel
		Session  session = sftpTargetFile.getSession();
		
		/*String filePath = "/root/yuw/sftp_t/T-s90000_0402//BILING/ADD/20200102/CARD_873000_20130522_ADD/CARD_873000_20130522_ADD.tar.Z/";
		///root/yuw/sftp_t/T-s90000_0402//BILING/ADD/20200102/CARD_873000_20130522_ADD/CARD_873000_20130522_ADD.tar.Z/CARD_CDSXFLS_20130522_ADD_873.del
		
		System.out.println("=target=:"+isDirExist(filePath,sftpTargetFile));
		
		System.out.println("=source=:"+isDirExist(filePath,sftpFile));*/
		
		
		try {
			//exec2(session,"uncompress -c /home/zhouyy/files/S-999000//CORE/ADD/20200101/CORE_CDSXFLS_20200101_ADD_873.del.Z > /home/zhouyy/files/S-999000//CORE/ADD/20200101/CORE_CDSXFLS_20200101_ADD_873/CORE_CDSXFLS_20200101_ADD_873.del.Z/CORE_CDSXFLS_20200101_ADD_873.del");
			
			exec2(session,"uncompress -c /root/yuw/sftp_s/S-999000_0402/CORE/ADD/2020010/CORE_CDSXFLS_20200101_ADD_873.del.Z > /root/yuw/sftp_s/S-999000_0402/CORE/ADD/20200101/CORE_CDSXFLS_20200101_ADD_873.del");
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		
	//	exec(session,"rm -rf /root/yuw/sftp_t/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz/DBHTXX_DZYXX");
		
	//	exec(session,"cd /root/yuw/sftp_t/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz \n tar -cvf  /root/yuw/sftp_t/NFCP/ADD/20200311/file_add.tar DBHTXX_DZYXX.tgz");
		 
		
		//exec(session,"tar zcvf /root/yuw/sftp_t/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz/DBHTXX_DZYXX.tgz DBHTXX_DZYXX/*");
		
		
		 
//解包：tar -xf all.tar|||打包：tar -cf all.tar ./all|||解压: tar zxvf FileName.tar.gz ||| 压缩: tar zcvf FileName.tar.gz DirName              
	//	/root/yuw/sftp_s/S-999000/NFCP/ADD/20200311
	//	file_add.tar
		
		/**
		 * 把根目录下的bbs.tar.zip解压到/zzz/bbs下
tar zxvf /bbs.tar.zip -C /zzz/bbs  
tar -xvf filename.tar  //解压tar 包

tar -xzvf filename.tar.gz  //解压 tar.gz 包
		 */
		
		/* exec(session,"mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add");

	
	
		 exec(session,"tar  -xvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add.tar -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
		 
		 
		 exec(session,"mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/DBHTXX_DZYXX");
		 
		 exec(session,"mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz");
		 
	//	 exec(session,"tar  -xvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add.tar -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
		 
		 exec(session,"mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/LAAGENT");
		 
		 
		 exec(session,"mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz");
		 
		 exec(session,"tar  -xzvf /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/LAAGENT.tar.gz -C /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/");*/
		 
		// exec(session,"mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add");
		 


		

/*		mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/DBHTXX_DZYXX
		mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz
		tar  -xzvf /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/DBHTXX_DZYXX.tgz -C /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz
		mkdir /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz
		tar  -xzvf /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/LAAGENT.tar.gz -C /root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/
		*/
		
		
	/*	//---------------------------解压过程----start---------------------------------------
		//创建目录存放tar中的gz
		 exec(session,"mkdir /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
		 //解压tar到上面的目录
		 exec(session,"tar  -xvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add.tar -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
		 //创建目录存放gz解压出来的文件
		 exec(session,"mkdir /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/file_add.tar");
		 //解压gz
		 exec(session,"tar  -xzvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/LAAGENT.tar.gz -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/file_add.tar");
		 //解压tgz	
		 exec(session,"tar  -xzvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX.tgz -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/file_add.tar");
			
		//---------------------------解压过程----end---------------------------------------
		 
		 
	//	 tar zcvf FileName.tar.gz DirName 
		 
		 exec(session,"mkdir /root/yuw/sftp_t/T-999000/NFCP/");
		 
		 exec(session,"mkdir /root/yuw/sftp_t/T-999000/NFCP/ADD/");
		 
		 exec(session,"mkdir /root/yuw/sftp_t/T-999000/NFCP/ADD/20200311/");
		 
		 exec(session,"mkdir /root/yuw/sftp_t/T-999000/NFCP/ADD/20200311/file_add/");
		 
		 exec(session,"mkdir /root/yuw/sftp_t/T-999000/NFCP/ADD/20200311/file_add/file_add.tar/");
		 
		 
		 exec(session,"tar zcvf /root/yuw/sftp_t/T-999000/NFCP/ADD/20200311/file_add/file_add.tar/DBHTXX_DZYXX.tgz /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/file_add.tar/DBHTXX_DZYXX");
		 
		 exec(session,"tar zcvf /root/yuw/sftp_t/T-999000/NFCP/ADD/20200311/file_add/file_add.tar/LAAGENT.tar.gz /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/file_add.tar/LAAGENT");
		 */
		 //exec(session,"mkdir /root/yuw/file/yuw_sftp/TEST2/");
		 
		// exec(session,"mkdir /root/yuw/file/yuw_sftp/TEST2/");
		 
		 /*
		 writeFile(sftpFile, "/root/yuw/file/yuw_sftp/DB2INST1/", "AAA.sql", "AAA");
		 
		 
		 System.out.println("写入文件结束！");
		 
		 Session session = sftpFile.getSession();
		 
		 
		 InputStream inputStream = null;
		 
		 StringBuffer strNew = new StringBuffer();
		 strNew.append("11111111111111111111\r\n");
		 strNew.append("2222222222222222222\r\n");
		 strNew.append("3333333333333333333\r\n");
		 
		 
			try{
				inputStream = new ByteArrayInputStream(strNew.toString().getBytes("UTF-8"));
				
				logger.info("strNew==:"+strNew);
				logger.info("filePathSuffix==:/root/yuw/file/yuw_sftp/cust_0");
				strNew.setLength(0);
				sftpFile.getChannel().put(inputStream,"/root/yuw/file/yuw_sftp/cust_0",2);	
				
				System.out.println("上传完成！");
			}catch(Exception e){
				
			}finally{
				inputStream.close();
			}
			
			 exec(session,"mkdir /root/yuw/file/yuw_sftp/TEST/");
		 
		 System.out.println("remotePath==:"+sftpFile.getRemotePath());
		 System.out.println("getHost==:"+session.getHost());
			String strLineSp = " \n";
			
		 StringBuffer mergeSb = new StringBuffer();
		 
		 String fileUrl = "merge001/";
		 
		//	mergeSb.append("#!/bin/sh").append(strLineSp);
		//	mergeSb.append(". ~/.bash_profile").append(strLineSp);
		//	mergeSb.append("cd /"+fileUrl).append(strLineSp);
			mergeSb.append("cat /root/"+fileUrl+"*.enc >> aaa.del").append(strLineSp);
		//	mergeSb.append("rm -rf "+fileUrl+"*.enc ").append(strLineSp);
			
		 String command ="rm -r aaaa.txt"; 
		 
		  command =mergeSb.toString(); 
		  
		  System.out.println("command=:"+command);
	//	 exec(session,command);
		 */
		// closeChannel(sftpFile);
		 closeChannel(sftpTargetFile);
		 
		 System.out.println("------------结束！-----------");
		 //--------------------------------------------------------------
		//String remotePath_fileName="/root/yuw/file_target/";
		/*String remotePath_fileName="/root/yuw/file_source/YUWEI_TEST7.txt";
		
		  InputStream is1 = null;
			BufferedReader reader = null;
		try{
			
		
		System.out.println("==========11111111======");
		is1 = sftpFile.getChannel().get( remotePath_fileName);
		System.out.println("==========222222222======");
		
		reader = new BufferedReader(new InputStreamReader(is1,"GBK"));
		
		System.out.println("==========333333333======");
		
	//	char[] buffer = new char[1024];
		char[] buffer = new char[100];
		int a;
		
		 String colName = "";
		 int index = -1;
		
		 
		 
 String line="";
		 
		 int j=0;
	//	while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
		String s = reader.readLine() ;
			while (s  != null) {
			j++;
			String ss =new String(s.getBytes("GBK"),"GBK");
			
			String ss1 =new String(s.getBytes("UTF-8"),"UTF-8");
			String ss2 =new String(s.getBytes("ISO8859-1"),"GBK");
			String ss3 =new String(s.getBytes("ISO8859-1"),"UTF-8");
			//String ss =new String(s.getBytes("GBK"),"GBK");
			
			//System.out.println("s.indexOf(\r\n)==:"+(s.indexOf("\r\n")));
			
			if(j%10000==0){
				System.out.println("s.indexOf(\r\n)==:"+s);
			
				break;
			}
			
			if(j==1000000){
				System.out.println(s);
				System.out.println("========================");
				break;
			}
		}
		
			while((line = reader.readLine()) != null){
				j++;
				System.out.println(line);
				
				if(j==1000){
					break;
				}
				
			}
		//	getSftpFileScanData(sftpFile, "GBK", ",", "T", ".txt", remotePath_fileName,10);
			
			System.out.println("====结束!!=======");
		}catch(Exception e){
			e.printStackTrace();
		}
		*/

	}
	
	
	
	
	
	
	
	/**
	 * 通过目录获取文件们
	 * @param filePath 目录
	 * @param fileHeader Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSuffix 文件后缀
	 * @return
	 * @throws IOException 
	 * @throws JSchException 
	 */
	public static List<String> getSftpFileNameListByPath(SftpFile sftpFile,String filePath,String fileSuffix,String fileHeader) throws JSchException, IOException{
		
		String str[] = null;
			
		//	System.out.println(">>filePath==:"+filePath);
		//	Vector<LsEntry>  ftpFiles =	sftpFile.getChannel().ls(filePath);
			
			int jj =0 ;
			
			 List<String> sftpList =new ArrayList<String>();
			 logger.info(">>filePath==:"+filePath);
			  sftpList = getFile( sftpFile, filePath,sftpList,jj,fileHeader);
			
		//	Vector<String>  vector =	sftpFile.getChannel()
			
		//	System.out.println("ftpFiles=:"+ftpFiles);
			
			  if (sftpList != null && sftpList.size() > 0){
				  
				   str = new String[sftpList.size()];
				  int i = 0;
				  
		            for (String ftpFile : sftpList){
		            	
		            	str[i]=ftpFile;
		            	logger.info(">>ftpFile.getFilename()=:"+str[i]);
		            	++i;
		            }
		        }

		//String pathString = "H:\\file\\";
	//	String str[] = batchImpData(filePath);
		
		List fileNameList = new ArrayList();
		if (null == str || str.length <= 0) {
			return null;
		}
		if(null!=fileSuffix && !fileSuffix.trim().equals("")){
			
			for (int i = 0; i < str.length; i++) {
				
				if(str[i] == null){
					continue;
				}
			//	if(FileUtils.isFile(filePath+str[i])){
					if(str[i].endsWith(fileSuffix)){
					//	logger.debug("str[i]>>"+str[i]);
					//	fileNameList.add(filePath+str[i]);
						fileNameList.add(str[i]);
					}
			//	}
			}
			return fileNameList;
		}
		
		if(null!=fileHeader && fileHeader.equals("Y")){

			for (int i = 0; i < str.length; i++) {
				if(str[i] == null){
					continue;
				}
				
				if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
					continue;
				}
				
				if(!StringUtils.contains(str[i], ".header") ){
				//	fileNameList.add(filePath+str[i]);
					fileNameList.add(str[i]);
				}
				
				//if(FileUtils.isFile(filePath+str[i])){
				/*	File file= new File(filePath+str[i]+".header");
					if(!StringUtils.contains(str[i], ".header") && file.exists()){
						fileNameList.add(filePath+str[i]);
					}*/
				//}
			}
			
		}else{
			for (int i = 0; i < str.length; i++) {
				
				if(str[i] == null){
					continue;
				}
				
			//	if(FileUtils.isFile(filePath+str[i])){
					
					if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
						continue;
					}
					
					if(str[i].endsWith(".tar") || str[i].endsWith(".Z") || str[i].endsWith(".tar.Z")){
						continue;
					}
					
					//fileNameList.add(filePath+str[i]);
					fileNameList.add(str[i]);
			//	}

			}
			
		}
		
		return fileNameList;
		
	}
	
	
	/**
	 * 通过目录获取文件们
	 * @param filePath 目录
	 * @param fileHeader Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSuffix 文件后缀
	 * @return
	 * @throws IOException 
	 * @throws JSchException 
	 */
	public static List<String> getSftpFileAndDirNameListByPath(SftpFile sftpFile,String filePath,String fileSuffix,String fileHeader) throws JSchException, IOException{
		
		String str[] = null;
			
		//	System.out.println(">>filePath==:"+filePath);
		//	Vector<LsEntry>  ftpFiles =	sftpFile.getChannel().ls(filePath);
			
			int jj =0 ;
			
			 List<String> sftpList =new ArrayList<String>();
			 logger.info(">>filePath==:"+filePath);
			  sftpList = getFileAndDir( sftpFile, filePath,sftpList,jj,fileHeader);
			
		//	Vector<String>  vector =	sftpFile.getChannel()
			
		//	System.out.println("ftpFiles=:"+ftpFiles);
			
			  if (sftpList != null && sftpList.size() > 0){
				  
				   str = new String[sftpList.size()];
				  int i = 0;
				  
		            for (String ftpFile : sftpList){
		            	
		            	str[i]=ftpFile;
		            	logger.info(">>ftpFile.getFilename()=:"+str[i]);
		            	++i;
		            }
		        }

		//String pathString = "H:\\file\\";
	//	String str[] = batchImpData(filePath);
		
		List fileNameList = new ArrayList();
		if (null == str || str.length <= 0) {
			return null;
		}
		if(null!=fileSuffix && !fileSuffix.trim().equals("")){
			
			for (int i = 0; i < str.length; i++) {
				
				if(str[i] == null){
					continue;
				}
			//	if(FileUtils.isFile(filePath+str[i])){
					if(str[i].endsWith(fileSuffix)){
					//	logger.debug("str[i]>>"+str[i]);
					//	fileNameList.add(filePath+str[i]);
						fileNameList.add(str[i]);
					}
			//	}
			}
			return fileNameList;
		}
		
		if(null!=fileHeader && fileHeader.equals("Y")){

			for (int i = 0; i < str.length; i++) {
				if(str[i] == null){
					continue;
				}
				
				if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
					continue;
				}
				
				if(!StringUtils.contains(str[i], ".header") ){
				//	fileNameList.add(filePath+str[i]);
					fileNameList.add(str[i]);
				}
				
				//if(FileUtils.isFile(filePath+str[i])){
				/*	File file= new File(filePath+str[i]+".header");
					if(!StringUtils.contains(str[i], ".header") && file.exists()){
						fileNameList.add(filePath+str[i]);
					}*/
				//}
			}
			
		}else{
			for (int i = 0; i < str.length; i++) {
				
				if(str[i] == null){
					continue;
				}
				
			//	if(FileUtils.isFile(filePath+str[i])){
					
					if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
						continue;
					}
					
					if(str[i].endsWith(".tar") || str[i].endsWith(".Z") || str[i].endsWith(".tar.Z")){
						continue;
					}
					
					//fileNameList.add(filePath+str[i]);
					fileNameList.add(str[i]);
			//	}

			}
			
		}
		
		return fileNameList;
		
	}
	
	public  static List<String> getFileAndDir(SftpFile sftpFile,String filePath, List<String> sftpList,int i,String fileHeader){
		
		
		logger.info("sftp远程连接地址：："+filePath+"/");
		Vector<LsEntry> ftpFiles = null;
		String str[] = null;
		try {
			ftpFiles = sftpFile.getChannel().ls(filePath+"/");
		} catch (SftpException e) {
			// TODO Auto-generated catch block
			logger.error("获取"+filePath+"文件异常：", e);
		//	e.printStackTrace();
		}
		
		 if (ftpFiles == null || ftpFiles.size() <= 0){
			 logger.info("sftp远程连接地址：："+filePath+"/路径下文件为空！");
			 
			 return null;
		 }else{
			 logger.info("sftp远程连接地址：："+filePath+"/路径下文件不为空！ftpFiles.size()=："+ftpFiles.size());
		 }
		 
		 
		  for (LsEntry ftpFile : ftpFiles){
				List<String> list = null;
            
				String fielPathNew = filePath+"/"+ftpFile.getFilename();
            		try{
	            	//	logger.info(">>"+i+">>:"+fielPathNew);
	            		list = getListReadFile(sftpFile,fielPathNew,1);	
	            		sftpList.add(filePath+"/"+ftpFile.getFilename());
	            	}catch(Exception e){
	            		
	            		if(fielPathNew.endsWith(".")){
	            		//	logger.info("文件夹中末尾是个.直接跳过！");
	            			continue;
	            		}
	            		logger.info(">>ftpFile.getFilename()=:"+fielPathNew+"是文件夹！|"+e.getMessage());
	            		
	            		if(null!=fileHeader && "C".equals(fileHeader)){
	            			sftpList.add(fielPathNew);
	            		}
	            		
	            		getFileAndDir(sftpFile,fielPathNew,sftpList,i,fileHeader);
	            		//System.out.println(">>ftpFile.getFilename()=:"+ftpFile.getFilename()+"e:"+e.getMessage());
	            	//	e.printStackTrace();
	            	//	continue;
	            	}
	            	
            	i++;
			  }
		  return sftpList;
	}
	
	
	public  static List<String> getFile(SftpFile sftpFile,String filePath, List<String> sftpList,int i,String fileHeader){
		
		
		logger.info("sftp远程连接地址：："+filePath+"/");
		Vector<LsEntry> ftpFiles = null;
		String str[] = null;
		try {
			ftpFiles = sftpFile.getChannel().ls(filePath+"/");
		} catch (SftpException e) {
			// TODO Auto-generated catch block
			logger.error("获取"+filePath+"文件异常：", e);
		//	e.printStackTrace();
		}
		
		 if (ftpFiles == null || ftpFiles.size() <= 0){
			 logger.info("sftp远程连接地址：："+filePath+"/路径下文件为空！");
			 
			 return null;
		 }else{
			 logger.info("sftp远程连接地址：："+filePath+"/路径下文件不为空！ftpFiles.size()=："+ftpFiles.size());
		 }
		 
		 
		  for (LsEntry ftpFile : ftpFiles){
				List<String> list = null;
            
				String fielPathNew = filePath+"/"+ftpFile.getFilename();
            		try{
	            	//	logger.info(">>"+i+">>:"+fielPathNew);
	            		list = getListReadFile(sftpFile,fielPathNew,1);	
	            		sftpList.add(filePath+"/"+ftpFile.getFilename());
	            	}catch(Exception e){
	            		
	            		if(fielPathNew.endsWith(".")){
	            		//	logger.info("文件夹中末尾是个.直接跳过！");
	            			continue;
	            		}
	            		logger.info(">>ftpFile.getFilename()=:"+fielPathNew+"是文件夹！|"+e.getMessage());
	            		
	            		getFile(sftpFile,fielPathNew,sftpList,i,fileHeader);
	            		//System.out.println(">>ftpFile.getFilename()=:"+ftpFile.getFilename()+"e:"+e.getMessage());
	            	//	e.printStackTrace();
	            	//	continue;
	            	}
	            	
            	i++;
			  }
		  return sftpList;
	}
	
	/**
	 * 获取文件的前n条数据放到list里
	 * @param filePath 文件路径
	 * @param fileFrontLength 前n条
	 * @param strFileCharacter 字符集
	 * @param splitTag 分隔符
	 * @param fileHeader  是否有头文件
	 * @param fileSuffix  文件后缀
	 * @return
	 * @throws Exception
	 */
public  List<Map> getListMapBySftpFile(Map colMap,InputStreamReader is,long fileFrontLength,String strFileCharacter
		,String splitTag,String fileHeader,String fileSuffix
		)throws Exception{
	
//	LineNumberReader   bufReader =null;
	List fileList = new ArrayList();
	BufferedReader bufReader =null;
	String sb = "";
	try {
	//	BufferedReader reader = new BufferedReader(new InputStreamReader(is));
		  
		sb = bufReader.readLine();	 
		char[] buffer = new char[1024];
		int a;
		
	
		
	    int sbLength =0;
	      
	    String[] str = null;
		Map colsMap = null;
		  
		  //fileHeader  是否有头文件    Y:有头文件，N无头文件有列名，T无头文件无列名
		  
		if(fileHeader.equals("Y")){// Y:有头文件
			logger.debug(">>colMap==:"+colMap);

			while (sb != null) {
		//	while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
		    	++sbLength;
		    	str = sb.split(splitTag);
		    	 
		    	if(null!=str && str.length>=1){
		    		colsMap = new LinkedHashMap();
		    		for(int j=0;j<str.length;j++){
		    			colsMap.put(colMap.get("NAME"+(j+1)), str[j]);
		    		}
		    	}
		    	fileList.add(colsMap);
		    	  
		    	sb = bufReader.readLine();	  
			    if(sbLength==fileFrontLength){
			    	break;
			    }
		     }
		  }else if(fileHeader.equals("N")){//N无头文件有列名，
			  
			  int sbLengths=0;
			// N:无头文件有列名
			//   colMap = getFristMapBySftpFile(is,strFileCharacter,splitTag);

			  while (sb != null) {	
		    	  ++sbLength;
		    	 
		    	//  System.out.println(sbLength+"end!!>>sb==:"+sb);
		    	  
		    	  if(sbLengths>=1){
		    		  str = sb.split(splitTag);
			    	  if(null!=str && str.length>=1){
			    		  colsMap = new LinkedHashMap();
			    		  for(int j=0;j<str.length;j++){
			    			  colsMap.put(colMap.get("NAME"+(j+1)), str[j]);
			    		  }
			    	  }
			    	  fileList.add(colsMap);
		    	  }
		    	  
		    	  sb = bufReader.readLine();	
		    	  sbLengths++;
			      if(sbLength==fileFrontLength+1){
			    	  break;
			      }
		      }
		  }else if(fileHeader.equals("T")){//T无头文件无列名
			  while (sb != null) {	
		    	  ++sbLength;
		    	  str = sb.split(splitTag);
		    	  if(null!=str && str.length>=1){
		    		  colsMap = new LinkedHashMap();
		    		  for(int j=0;j<str.length;j++){
		    			  colsMap.put("NAME"+(j+1), str[j]);
		    		  }
		    	  }
		    	//  logger.debug(">>colsMap::"+colsMap);
		    	  fileList.add(colsMap);
		    	  
		    	  sb = bufReader.readLine();	  
			      if(sbLength==fileFrontLength){
			    	  break;
			      }
		      }
		  }
	} catch (FileNotFoundException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		throw new FileNotFoundException(e.getMessage());
	}catch (UnsupportedEncodingException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		throw new UnsupportedEncodingException(e.getMessage());
	}catch (IOException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		e.printStackTrace();
		
		throw new IOException(e.getMessage());
	}finally{
		
		if(null!=is){
			is.close();
			is = null;
		}
		if(null!=bufReader){
			bufReader.close();
			bufReader = null;
		}
	}
		   
	return fileList;
}



/**
 * 获取文件的前n条数据放到list里
 * @param filePath 文件路径
 * @param fileFrontLength 前n条
 * @param strFileCharacter 字符集
 * @param splitTag 分隔符
 * @param fileHeader  是否有头文件
 * @param fileSuffix  文件后缀
 * @return
 * @throws Exception
 */
public  List<Map> getListMapByISAndSftpFile(Map colMap,InputStream is,long fileFrontLength,String strFileCharacter
	,String splitTag,String fileHeader,String fileSuffix
	)throws FileNotFoundException,UnsupportedEncodingException,IOException{

//LineNumberReader   bufReader =null;
List fileList = new ArrayList();
BufferedReader bufReader =null;
try {
	bufReader = new BufferedReader(new InputStreamReader(is,strFileCharacter));
	  
	char[] buffer = new char[1024];
	int a;
	
	
    int sbLength =0;
      
    String[] str = null;
	Map colsMap = null;
	  
	String sb = "";
	  //fileHeader  是否有头文件    Y:有头文件，N无头文件有列名，T无头文件无列名
	  
	if(fileHeader.equals("Y")){// Y:有头文件
		logger.debug(">>colMap==:"+colMap);

	//	while (sb != null) {
	//	while ((a = bufReader.read(buffer, 0, buffer.length)) != -1) {
		 sb =bufReader.readLine();
		while (sb  != null) {
		//sb = new String(buffer, 0, a);
			
			
	    	++sbLength;
	    	str = sb.split(splitTag);
	    	 
	    	if(null!=str && str.length>=1){
	    		colsMap = new LinkedHashMap();
	    		for(int j=0;j<str.length;j++){
	    			colsMap.put(colMap.get("NAME"+(j+1)), str[j]);
	    		}
	    	}
	    	fileList.add(colsMap);
	    	sb =bufReader.readLine();
	    	//sb = bufReader.readLine();	  
		    if(sbLength==fileFrontLength){
		    	break;
		    }
	     }
	  }else if(fileHeader.equals("N")){//N无头文件有列名，
		  
		  int sbLengths=0;
		// N:无头文件有列名
		//   colMap = getFristMapBySftpFile(is,strFileCharacter,splitTag);

			//while ((a = bufReader.read(buffer, 0, buffer.length)) != -1) {
		   sb =bufReader.readLine();
		  while (sb != null) {
			
			//	sb = new String(buffer, 0, a);
	    	  ++sbLength;
	    	 
	    	//  System.out.println(sbLength+"end!!>>sb==:"+sb);
	    	  
	    	  if(sbLengths>=1){
	    		  str = sb.split(splitTag);
		    	  if(null!=str && str.length>=1){
		    		  colsMap = new LinkedHashMap();
		    		  for(int j=0;j<str.length;j++){
		    			  colsMap.put(colMap.get("NAME"+(j+1)), str[j]);
		    		  }
		    	  }
		    	  fileList.add(colsMap);
	    	  }
	    	  
	    	//  sb = bufReader.readLine();	
	    	   sb =bufReader.readLine();
	    	  sbLengths++;
		      if(sbLength==fileFrontLength+1){
		    	  break;
		      }
	      }
	  }else if(fileHeader.equals("T") || fileHeader.equals("C")){//T无头文件无列名
			//while ((a = bufReader.read(buffer, 0, buffer.length)) != -1) {
		  sb =bufReader.readLine();
		  while (sb  != null) {
			  
			  
			//	sb = new String(buffer, 0, a);
				
				
	    	  ++sbLength;
	    	  str = sb.split(splitTag);
	    	  if(null!=str && str.length>=1){
	    		  colsMap = new LinkedHashMap();
	    		  for(int j=0;j<str.length;j++){
	    			  colsMap.put("NAME"+(j+1), str[j]);
	    		  }
	    	  }
	    	//  logger.debug(">>colsMap::"+colsMap);
	    	  fileList.add(colsMap);
	    	  
	    	//  sb = bufReader.readLine();	  
	    	  sb =bufReader.readLine();
		      if(sbLength==fileFrontLength){
		    	  break;
		      }
	      }
	  }
} catch (FileNotFoundException e) {
	// TODO Auto-generated catch block
	logger.error("异常信息：："+e.getMessage());
	throw new FileNotFoundException(e.getMessage());
}catch (UnsupportedEncodingException e) {
	// TODO Auto-generated catch block
	logger.error("异常信息：："+e.getMessage());
	throw new UnsupportedEncodingException(e.getMessage());
}catch (IOException e) {
	// TODO Auto-generated catch block
	logger.error("异常信息：："+e.getMessage());
	e.printStackTrace();
	
	throw new IOException(e.getMessage());
}finally{
	
	if(null!=is){
		is.close();
		is = null;
	}
	if(null!=bufReader){
		bufReader.close();
		bufReader = null;
	}
}
	   
return fileList;
}

/**
 * 获取sftp远程文件前N条记录
 * @param sftpFile
 * @param strFileCharacter
 * @param splitTag
 * @param fileHeader
 * @param fileSuffix
 * @param remotePath_fileName
 * @param fileFrontLength
 * @return
 * @throws Exception 
 */
public  static List<Map> getSftpFileScanData(SftpFile sftpFile,String strFileCharacter,
		String splitTag,String fileHeader,String fileSuffix,String remotePath_fileName,long fileFrontLength) throws JSchException,SftpException,IOException{

	// TODO Auto-generated method stub
	SftpFileUtil SftpFileUtil = new SftpFileUtil();
	
	SftpFile sftpFile1 = new SftpFile();
	
	SftpFile sftpFileNew = null;
	Map<String,String> colMap = null;
	InputStream header_is = null;
	InputStream is = null;
	try {
		sftpFileNew = SftpFileUtil.getSftpFile(sftpFile);
		
		if(fileHeader.equals("Y")){
			logger.info( ">>remotePath_fileName==:"+remotePath_fileName+".header");
			
			 header_is = SftpFileUtil.getIsByReadFile(sftpFileNew, remotePath_fileName+".header");
			colMap = SftpFileUtil.getFristMapByIsAndSftpFile(header_is,strFileCharacter,splitTag);		
		}else if(fileHeader.equals("T") || fileHeader.equals("C") ){//T无头文件无列名  C tar包，已经被解压成文件了
			
			//colMap = SftpFileUtils.getFristMapBySftpFile(is,strFileCharacter,splitTag);	
			 is = SftpFileUtil.getIsByReadFile(sftpFileNew, remotePath_fileName);
			colMap = SftpFileUtil.getFristMapByIsAndSftpFile(is,strFileCharacter,splitTag);	
		}else if(fileHeader.equals("N")){
			 is = SftpFileUtil.getIsByReadFile(sftpFileNew, remotePath_fileName);
			colMap = SftpFileUtil.getFristMapByIsAndSftpFile(is,strFileCharacter,splitTag);	
		}
		
		//logger.info(remotePath_fileName+">>colMap==:"+colMap);
		// is = SftpFileUtil.getIsrByReadFile(sftpFileNew, remotePath_fileName);
		 is = SftpFileUtil.getIsByReadFile(sftpFileNew, remotePath_fileName);
		
		//List<Map> list = SftpFileUtil.getListMapBySftpFile(colMap, is, fileFrontLength, strFileCharacter, splitTag, fileHeader, fileSuffix);
		 
		 List<Map> list = SftpFileUtil.getListMapByISAndSftpFile(colMap, is, fileFrontLength, strFileCharacter, splitTag, fileHeader, fileSuffix);
		
		return list;
		
		
	} catch (JSchException e) {
		// TODO Auto-generated catch block
		  try  
          {  
              Thread.sleep(3000);  
          }  
          catch (InterruptedException e2)  
          {  
          }  
		try{
			sftpFileNew = SftpFileUtil.getSftpFile(sftpFile);
			
			if(fileHeader.equals("Y")){
				logger.info( ">>remotePath_fileName==:"+remotePath_fileName+".header");
				
				 header_is = SftpFileUtil.getIsByReadFile(sftpFileNew, remotePath_fileName+".header");
				colMap = SftpFileUtil.getFristMapByIsAndSftpFile(header_is,strFileCharacter,splitTag);		
			}else if(fileHeader.equals("T") || fileHeader.equals("C") ){//T无头文件无列名  C tar包，已经被解压成文件了
				
				//colMap = SftpFileUtils.getFristMapBySftpFile(is,strFileCharacter,splitTag);	
				 is = SftpFileUtil.getIsByReadFile(sftpFileNew, remotePath_fileName);
				colMap = SftpFileUtil.getFristMapByIsAndSftpFile(is,strFileCharacter,splitTag);	
			}else if(fileHeader.equals("N")){
				 is = SftpFileUtil.getIsByReadFile(sftpFileNew, remotePath_fileName);
				colMap = SftpFileUtil.getFristMapByIsAndSftpFile(is,strFileCharacter,splitTag);	
			}
			
		//	logger.info(remotePath_fileName+">>colMap==:"+colMap);
			// is = SftpFileUtil.getIsrByReadFile(sftpFileNew, remotePath_fileName);
			 is = SftpFileUtil.getIsByReadFile(sftpFileNew, remotePath_fileName);
			 List<Map> list = SftpFileUtil.getListMapByISAndSftpFile(colMap, is, fileFrontLength, strFileCharacter, splitTag, fileHeader, fileSuffix);
				
				return list;
		}catch (JSchException e1) {
			logger.error("异常:",e1);
			throw new JSchException(e1.getMessage());
		}
		
		//e.printStackTrace();
	} catch (SftpException e) {
		// TODO Auto-generated catch block
		logger.error("异常:",e);
		throw new SftpException(-1,e.getMessage());
	} catch (IOException e) {
		// TODO Auto-generated catch block
		logger.error("异常:",e);
		throw new IOException(e);
	} finally{
		
		
		 try {
			 if(null!=is){
				 is.close();	 
			 }
			
		} catch (IOException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		 is = null;
		 
		try {
			SftpFileUtil.closeChannel(sftpFileNew);
		} catch (JSchException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}

}



/**
 * 获取列名s
 * @param filePath   文件路径
 * @param fileHeader 文件头文件 Y:有头文件，N无头文件有列名，T无头文件无列名
 * @param fileSuffix 文件后缀
 * @param strFileCharacter 文件字符集
 * @param splitTag   分割符
 * @return
 * @throws Exception
 */
public  String getfileColsByPath(SftpFile sftpFile,InputStream header_is,InputStream is ,String fileHeader,String fileSuffix,String strFileCharacter,String splitTag) throws Exception{
	
	try{
		Map<String,String> fristMap = null;
		StringBuffer cols = new StringBuffer();
		
		if(fileHeader.equalsIgnoreCase("Y")){//Y:有头文件
			
			 fristMap = getFristMapByIsAndSftpFile(header_is,strFileCharacter,splitTag);
			
		}else{
			 fristMap = getFristMapByIsAndSftpFile(is,strFileCharacter,splitTag);
			
		}
		
		splitTag = splitTag.replace("\\|","|");
		
		if(fileHeader.equalsIgnoreCase("T") || fileHeader.equalsIgnoreCase("C")){//T无头文件无列名   C tar包
		
			 for (Map.Entry<String,String> entry : fristMap.entrySet()) {  
				 
			//	 logger.info(">>>entry.getKey()>>>"+entry.getKey());
			     
					cols.append(entry.getKey()).append(splitTag);
				     
				   }  
		}else{
			 for (Map.Entry<String,String> entry : fristMap.entrySet()) {  
			     
					cols.append(entry.getValue()).append(splitTag);
				     
				   }  
		}
		
		
		if(null !=cols && cols.length()>=1 && splitTag != null){
			cols.setLength(cols.length()-splitTag.length());
		}
		
		return cols.toString();
	
	}catch(Exception e){
		e.printStackTrace();
		logger.error("获取列信息异常："+e.getMessage());
		throw new Exception(e);
	}
		
}

/*
*//**
 * 获取第一行数据
 * @param filePath 文件路径
 * @param strFileCharacter字符集
 * @param splitTag分割符号
 * @return
 * @throws Exception
 *//*
public static Map<String,String> getFristMapBySftpFile(InputStreamReader is,String strFileCharacter
		,String splitTag)throws Exception{
	long fileFrontLength =1;
	  LineNumberReader   bufReader =null;
	  Map colsMap = new LinkedHashMap();
	  BufferedReader reader = null;
	  try {
		  
		  reader  = new BufferedReader(new InputStreamReader(is));
			char[] buffer = new char[1024];
			int a;
			
		  bufReader = new LineNumberReader(is);
		  
		  System.out.println("---------111111111-----");
		  
		  
		String sb = "";
		
		System.out.println("---------22222222222-----");
		
	      int sbLength =0;
	      
	      String[] str = null;
		
	      while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
				String s = new String(buffer, 0, a);
		    	  ++sbLength;
		    	  str = sb.split(splitTag,-1);
		    	  if(null!=str && str.length>=1){
		    		  for(int j=0;j<str.length;j++){
		    			  colsMap.put("NAME"+(j+1), str[j]);
		    		  }
		    	  }
		    	  sb = bufReader.readLine();	  
			      if(sbLength==fileFrontLength){
			    	  break;
			      }
		      
		      }
		
	} catch (FileNotFoundException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		throw new FileNotFoundException();
	}catch (UnsupportedEncodingException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		throw new UnsupportedEncodingException();
	}catch (IOException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		throw new IOException();
	}finally{
		is.close();
		bufReader.close();
		is = null;
		bufReader = null;
	}
		   
	return colsMap;
}

*/
/**
 * 获取第一行数据
 * @param filePath 文件路径
 * @param strFileCharacter字符集
 * @param splitTag分割符号
 * @return
 * @throws Exception
 */
public  Map<String,String> getFristMapByIsAndSftpFile(InputStream is,String strFileCharacter
		,String splitTag)throws FileNotFoundException,UnsupportedEncodingException,IOException{
	long fileFrontLength =1;
	//  LineNumberReader   bufReader =null;
	  Map colsMap = new LinkedHashMap();
	  BufferedReader reader = null;
	  try {
		  
		  reader  = new BufferedReader(new InputStreamReader(is,strFileCharacter));
			//char[] buffer = new char[1024];
			//int a;
			
		String sb = "";
		
	      int sbLength =0;
	      
	      String[] str = null;
		
	     // while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
	      sb =  reader.readLine();
	      while ( sb !=null) {
				  ++sbLength;
				// logger.info(">>>sb===:"+sb);
		    	 
		    	  str = sb.split(splitTag,-1);
		    	  if(null!=str && str.length>=1){											
		    		  for(int j=0;j<str.length;j++){
		    			  colsMap.put("NAME"+(j+1), str[j]);
		    		  }
		    	  }
		    	//  sb = bufReader.readLine();	  
		    	  logger.info(">>sbLength=:"+sbLength+"|fileFrontLength=:"+fileFrontLength);
			      if(sbLength==fileFrontLength){
			    	  break;
			      }
			      sb =  reader.readLine();
		      }
		
	} catch (FileNotFoundException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		throw new FileNotFoundException(e.getMessage());
	}catch (UnsupportedEncodingException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		throw new UnsupportedEncodingException(e.getMessage());
	}catch (IOException e) {
		// TODO Auto-generated catch block
		logger.error("异常信息：："+e.getMessage());
		throw new IOException(e);
	}finally{
		if(null != is){
			is.close();
			//bufReader.close();
			is = null;	
		}
		//bufReader = null;
	}
		   
	return colsMap;
}


	public static SftpFile setSftpFile(SourceTargetDef sourceTargetDef){
		 
		SftpFile sftpFile = new SftpFile();
		sftpFile.setHost(sourceTargetDef.getIpAddress());
		StringEncrypter stringEncrypter;
		try {
			stringEncrypter = new StringEncrypter("DESede");
			sftpFile.setPasswd(stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword()));
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	
		sftpFile.setPort(sourceTargetDef.getPortNumber());
		sftpFile.setUser(sourceTargetDef.getDatabaseUser());
		sftpFile.setFileCharacter(sourceTargetDef.getFileCharset());
		 
		return sftpFile;
	}

	public static RetMessage exec(Session session,String command) {
        ChannelExec channelExec = null;
        List<String> retMsgList = new ArrayList<String>();
        BufferedReader reader = null;
        InputStream in = null;
        RetMessage retMessage = new RetMessage();
        try {
        //  logger.info("SFTP执行命令=："+command+"开始！");
            Channel channel = session.openChannel("exec");
            channelExec = (ChannelExec) channel;
            channelExec.setCommand(command);
            channelExec.connect();
          //加入以下代码，将ssh命令登陆的结果返回到控制台
            channelExec.setInputStream(null);
             in = channelExec.getInputStream();
             reader = new BufferedReader(new InputStreamReader(in));
            String buf = null;
//            logger.info(reader.readLine());
            while ((buf = reader.readLine()) != null)
            {
            	retMsgList.add(buf);
            }
      //      logger.info("SFTP执行命令=："+command+"结束！");
            
            retMessage.setRetCode("0000");
            retMessage.setRetMessage("执行完成！");
            retMessage.setRetMsgList(retMsgList);
            return retMessage;
           
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("SFTP执行命令=："+command+"异常！"+e.getMessage());
            retMessage.setRetCode("0000");
            retMessage.setRetMessage("执行异常！"+e.getMessage());
            retMessage.setRetMsgList(retMsgList);
            return retMessage;
            
        }finally {
        	  channelExec.disconnect();
        	channelExec = null;
        	try {
				reader.close();
				in.close();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
          
        }
    }
	
	
	
	
	public static void exec3(Session session,String command) throws JSchException, IOException{
		ChannelShell channel = (ChannelShell) session.openChannel("shell");
		channel.connect();
		
		//从远程端到达的所有数据都能从这个流中读取到
		InputStream in = channel.getInputStream();
		//写入该流的所有数据都将发送到远程端。
		OutputStream outputStream = channel.getOutputStream();
		byte[] tmp=new byte[1024];
		while(true){
		  while(in.available()>0){
		    int i=in.read(tmp, 0, 1024);
		    if(i<0)break;
		    System.out.print(new String(tmp, 0, i));
		  }
		  if(channel.isClosed()){
		    if(in.available()>0) continue;
		    System.out.println("exit-status: "+channel.getExitStatus());
		    break;
		  }
		}
	}
	public static void exec2(Session session,String command) throws Exception {
        ChannelExec channelExec = null;
        BufferedReader reader = null;
        InputStream in = null;
        RetMessage retMessage = new RetMessage();
        try {
        //  logger.info("SFTP执行命令=："+command+"开始！");
            Channel channel = session.openChannel("exec");
            channelExec = (ChannelExec) channel;
            channelExec.setCommand(command);
            channelExec.setErrStream(System.err);
            channelExec.connect();
            
          //加入以下代码，将ssh命令登陆的结果返回到控制台
          //  channelExec.setInputStream(null);
          //  in = channelExec.getErrStream();
           // logger.info(channelExec.getErrStream().toString());
            
             in = channelExec.getErrStream();
          
            reader = new BufferedReader(new InputStreamReader(in,"UTF-8"));
            String buf = null;
//            logger.info(reader.readLine());
            while ((buf = reader.readLine()) != null)
            {
            	  logger.info("----:"+buf);
            //	retMsgList.add(buf);
            	 logger.error("SFTP执行命令=："+command+"异常！"+buf);
                 throw new Exception(buf);
            }
           logger.info("SFTP执行命令=："+command+"结束！");
            
            retMessage.setRetCode("0000");
            retMessage.setRetMessage("执行完成！");
          //  retMessage.setRetMsgList(retMsgList);
           
        } catch (Exception e) {
         
            logger.error("SFTP执行命令=："+command+"异常！",e);
            throw new Exception(e);
            
        }finally {
        	  channelExec.disconnect();
        	channelExec = null;
        	try {
				reader.close();
				in.close();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
          
        }
    }
	
	

	public static Boolean execBoolean(Session session,String command) {
        ChannelExec channelExec = null;
        List<String> retMsgList = new ArrayList<String>();
        BufferedReader reader = null;
        InputStream in = null;
        RetMessage retMessage = new RetMessage();
        try {
        //  logger.info("SFTP执行命令=："+command+"开始！");
            Channel channel = session.openChannel("exec");
            channelExec = (ChannelExec) channel;
            channelExec.setCommand(command);
            channelExec.connect();
          //加入以下代码，将ssh命令登陆的结果返回到控制台
            channelExec.setInputStream(null);
             in = channelExec.getInputStream();
             reader = new BufferedReader(new InputStreamReader(in));
            String buf = null;
//            logger.info(reader.readLine());
            while ((buf = reader.readLine()) != null)
            {
            	retMsgList.add(buf);
            }
      //      logger.info("SFTP执行命令=："+command+"结束！");
            
            retMessage.setRetCode("0000");
            retMessage.setRetMessage("执行完成！");
            retMessage.setRetMsgList(retMsgList);
            return true;
           
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("SFTP执行命令=："+command+"异常！"+e.getMessage());
            retMessage.setRetCode("0000");
            retMessage.setRetMessage("执行异常！"+e.getMessage());
            retMessage.setRetMsgList(retMsgList);
            return false;
            
        }finally {
        	  channelExec.disconnect();
        	channelExec = null;
        	try {
				reader.close();
				in.close();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
          
        }
    }
	
	
	/**
	  * 创建一个文件目录
	 * @throws SystemException 
	  */
	 public static void createDir(String createpath, SftpFile sftpFile) throws SystemException {
		//
		 if(createpath.indexOf("/")>=0){
				
				int endWithNumber = createpath.lastIndexOf("/");
			//	System.out.println(createpath.endsWith("/"));
				
				String newFileName = createpath.substring(0,endWithNumber);
				
				createpath = newFileName+"/";
				//System.out.println(newFileName);
			}
		 
		 
		 ChannelSftp sftp = sftpFile.getChannel();
	  try {
	   if (isDirExist(createpath, sftpFile)) {
	    sftp.cd(createpath); 
	    return;
	   }
	   String pathArry[] = createpath.split("/");
	   StringBuffer filePath = new StringBuffer("/");
	   for (String path : pathArry) {
	    if (path.equals("")) {
	     continue;
	    }
	    filePath.append(path + "/");
	    if (isDirExist(filePath.toString(),  sftpFile)) {
	     sftp.cd(filePath.toString());
	    } else {
	     // 建立目录
	    	try{
	    		if(!isDirExist(filePath.toString(), sftpFile)){
	    			logger.info(filePath.toString()+"不存在，创建！");
	    			sftp.mkdir(filePath.toString());	
	    		}else{
	    			logger.info(filePath.toString()+"存在，不创建！");
	    		}
	    			
	    	}catch(Exception e){
	    		 logger.error(filePath,e);
	    		 throw new SystemException("创建路径错误：" + filePath);
	    	}
	     
	     // 进入并设置为当前目录
	     sftp.cd(filePath.toString());
	    }
	   }
	   sftp.cd(createpath);
	  } catch (SftpException e) {
		//  e.printStackTrace();
		  logger.error("创建路径错误：" + createpath,e);
	   throw new SystemException("创建路径错误：" + createpath);
	  }
	 }
		
	 /**
	  * 判断目录是否存在
	  */
	 public static boolean isDirExist(String directory, SftpFile sftpFile) {
		 ChannelSftp sftp = sftpFile.getChannel();
	  boolean isDirExistFlag = false;
	  try {
	   SftpATTRS sftpATTRS = sftp.lstat(directory);
	   isDirExistFlag = true;
	   return sftpATTRS.isDir();
	  } catch (Exception e) {
		  String message = e.getMessage();
	   if (
			   //e.getMessage().toLowerCase().equals("no such file")
			   message.toLowerCase().indexOf("no such file") >=0
	   ) {
	    isDirExistFlag = false;
	   }
	  }
	  return isDirExistFlag;
	 }
	 
	 
	 
	 /**
		 * 通过目录获取文件们 解压 .tar   .tar.Z   .del.Z   
		 * @param filePath 目录
		 * @param fileHeader 无头文件无列名
		 * @param fileSuffix 文件后缀  .del 
		 * @return
		 * @throws IOException 
		 * @throws JSchException 
		 */
		public static List<String> unTarZSftpFileNameListByPath(SftpFile sftpFile,String filePath,String fileSuffix,String fileHeader
		,ScanTask scanTask,Task task,Users users,String uuid,SourceTargetDef sourceTargetDef
		) throws JSchException, IOException,Exception{
			String str[] = null;
				int jj =0 ;
				String scantaskId =  (null == scanTask?"-1":scanTask.getScanTaskId());
				String taskId =  (null == task?"-1":task.getId());
				 List<String> sftpList =new ArrayList<String>();
				 logger.info(">>filePath==:"+filePath);
				  sftpList = getFile( sftpFile, filePath,sftpList,jj,fileHeader);
				  if (sftpList != null && sftpList.size() > 0){
					   str = new String[sftpList.size()];
					  int i = 0;
			            for (String ftpFile : sftpList){
			            	str[i]=ftpFile;
			            	logger.info(">>ftpFile.getFilename()=:"+str[i]);
			            	++i;
			            }
			        }
			List fileNameList = new ArrayList();
			if (null == str || str.length <= 0) {
				return null;
			}
			if(null!=fileSuffix && !fileSuffix.trim().equals("")){
				for (int i = 0; i < str.length; i++) {
					if(str[i] == null){
						continue;
					}
					//ODS_873000_20130807_ALL.tar   >> IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z  >> IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
						if(str[i].endsWith(".tar")){
							if(isDir(sftpFile,str[i])){//目录
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark, "");
								
								//-----------------------目录记录---End-----------------------------------------------
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid2,sourceTargetDef);	
								 continue;
							}
							
							
							//--------.tar包--Start-------------------------------------------------------------
							String uuid2 = UUIDUtil.getUUID();
							String fileMark = "";
							if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark, ".tar");
							
							//--------.tar包--End-------------------------------------------------------------
							
							
							String tarDir = str[i].substring(0,str[i].length()-4)+"/";
							logger.info("  创建目录"+tarDir+">>将"+str[i]+"解压到 "+tarDir+"目录");
							
							//---------------------------解压过程----start---------------------------------------
							 //exec(sftpFile.getSession(),"mkdir /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							//exec2(sftpFile.getSession(),"mkdir "+tarDir);
							
							createDir(tarDir,  sftpFile);
							
							//--------.tar包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, tarDir, "DIR", "NEW", "");
							
							String tarDir2 = tarDir+"/"+FileUtils.getEndFileName(str[i], str[i], "")+"/";
							
							//exec2(sftpFile.getSession(),"mkdir "+tarDir2);
							createDir(tarDir2,  sftpFile);
							
							addSftpFile(UUIDUtil.getUUID(),sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, tarDir2, "DIR", "NEW","");
							
							//--------.tar包目录--End-------------------------------------------------------------
							
							 //解压tar到上面的目录
							// exec(session,"tar  -xvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add.tar -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							exec2(sftpFile.getSession(),"tar  -xvf "+str[i]+" -C "+tarDir2+"/");
							 
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
							List<String> fileList= getSftpFileNameListByPath( sftpFile, tarDir2, fileSuffix, fileHeader);
							
							if(null != fileList && fileList.size()>=1){
							
								for(String fileName:fileList){
									String uuid3 = UUIDUtil.getUUID();
									String fileType ="";
									//目录
									if(isDir(sftpFile,fileName)){fileType = "DIR";}else{fileType = "FIL";}

									addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, fileName, fileType, "NEW", FileUtils.fileSuffix(fileName));
									
								}
								
							}
							 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							
							//---------------------------解压过程----end---------------------------------------
							 
							 unTarZSftpFileNameListByPath( sftpFile,tarDir2, fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);
							
						}else if(str[i].endsWith(".tar.Z")){  //直接解压del
							
							if(isDir(sftpFile,str[i])){//目录
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark, "");
								
								//-----------------------目录记录---End-----------------------------------------------
								
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);	
								 continue;
							}
							//CARD_873000_20130522_ADD.tar.Z  >>  CARD_CDTYSHZL_20130522_ADD_873.del
							//uncompress -c CARD_873000_20130522_ADD.tar.Z >/root/yuw/sftp_s/S-999000_0409/BILING/ADD/20200101/aa/CARD_873000_20130522_ADD.tar
							
							//--------.tar.z包--Start-------------------------------------------------------------
							String uuid2 = UUIDUtil.getUUID();
							String fileMark = "";
							if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
							
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark,".tar.Z");
							
							
							//--------.tar.z包--End-------------------------------------------------------------
							
							String tarGzDir = str[i].substring(0,str[i].length()-6)+"/";
							//exec2(sftpFile.getSession(),"mkdir "+tarGzDir);
							createDir(tarGzDir,  sftpFile);
							//--------.tar.z包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, tarGzDir, "DIR", "NEW","");
							
							//--------.tar.z包目录--End-------------------------------------------------------------
						
							
							String targz = FileUtils.getDirectoryByFilePath(str[i],".tar.Z")+"/";
							//logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
						//	exec2(sftpFile.getSession(),"mkdir "+targz);
							createDir(targz,  sftpFile);
							//--------.tar.z包目录--Start-------------------------------------------------------------
							String uuid3 = UUIDUtil.getUUID();
							
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, targz, "DIR", "NEW","");
							
							//--------.tar.z包目录--End-------------------------------------------------------------
							
							 //解压tgz
							// exec(sftpFile.getSession(),"uncompress  "+str[i]+" > "+targz.substring(0,targz.length()-2));
							 logger.info(".tar.Z tar  -xzvf "+str[i]+" -C "+targz+"/");
							 exec2(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 
							 
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								List<String> fileList= getSftpFileNameListByPath( sftpFile, targz, fileSuffix, fileHeader);
								
								if(null != fileList && fileList.size()>=1){
								
									for(String fileName:fileList){
										String uuid4 = UUIDUtil.getUUID();
										String fileType ="";
										//目录
										if(isDir(sftpFile,fileName)){fileType = "DIR";}else{fileType = "FIL";}
										
										addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3, fileName, fileType, "NEW",FileUtils.fileSuffix(fileName));
										
									}
									
								}
	 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							 
							
						//	 unTarZSftpFileNameListByPath( sftpFile,tarGzDir, fileSuffix, fileHeader);
						}else if(str[i].endsWith(fileSuffix+".Z")){//可能是.del.Z 也可能是.csv.Z  也可能是.Z   直接解压
							if(isDir(sftpFile,str[i])){//目录
							//	 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader);	
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark,"");
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid2,sourceTargetDef);	
								//-----------------------目录记录---End-----------------------------------------------
								 continue;
							}
							//uncompress -c IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z >/root/yuw/sftp_s/S-999000_0409/BILING/ADD/20200101/bb/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
							
							//--------.Z包--Start-------------------------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark,".Z");
														
							//--------.Z包--End-------------------------------------------------------------
														
							String suffix = FileUtils.fileSuffix(str[i]);
							String tarGzDir = str[i].substring(0,str[i].length()-suffix.length())+"/";
							//exec2(sftpFile.getSession(),"mkdir "+tarGzDir);
							createDir(tarGzDir,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, tarGzDir, "DIR", "NEW","");
							
							//--------.tar包目录--End-------------------------------------------------------------
							String targz = FileUtils.getDirectoryByFilePath(str[i],fileSuffix+".Z")+"/";
							//logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							//exec2(sftpFile.getSession(),"mkdir "+targz);
							createDir(targz,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							String uuid3 = UUIDUtil.getUUID();
							
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, targz, "DIR", "NEW","");
							//--------.tar包目录--End-------------------------------------------------------------
							 //解压.del.Z
							String fileName = FileUtils.getTarGzName2(str[i]);
							
							String fileDelname = fileName.substring(0,fileName.length()-2);
							 logger.info(fileSuffix+"  .del.Z uncompress -c "+str[i]+" > "+targz+"/"+fileDelname);
							// logger.info(fileSuffix+".Z   tar  -xzvf "+str[i]+" -C "+targz+"/");
							//exec(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 exec2(sftpFile.getSession(),"uncompress -c "+str[i]+" > "+targz+"/"+fileDelname);
							 
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								
								String uuid4 = UUIDUtil.getUUID();
								
								String fileType ="";
								//目录
								if(isDir(sftpFile,targz+"/"+fileDelname)){fileType = "DIR";}else{fileType = "FIL";}

								addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3, targz+"/"+fileDelname, fileType, "NEW",FileUtils.fileSuffix(targz+"/"+fileDelname));
							
	 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							 
							// unTarZSftpFileNameListByPath( sftpFile,targz, fileSuffix, fileHeader);
						}else{
							logger.error(str[i]+"该类型文件暂不支持解压！");
						}
				}
				return fileNameList;
			}
			
			
			//-------------------------------文件没配置后缀-------------------------------------------------------------
			
			
			else{//---文件没配置后缀

				for (int i = 0; i < str.length; i++) {
					if(str[i] == null){
						continue;
					}
					//ODS_873000_20130807_ALL.tar   >> IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z  >> IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
						if(str[i].endsWith(".tar")){
							if(isDir(sftpFile,str[i])){//目录
								//-----------------------目录记录---Start-----------------------------------------------
								String fileMark = ""; if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								addSftpFile(UUIDUtil.getUUID(),sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark,"");
								//-----------------------目录记录---End-----------------------------------------------
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);	
								 continue;
							}
							//--------.tar包--Start-------------------------------------------------------------
							String fileMark = ""; if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
							addSftpFile(UUIDUtil.getUUID(),sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark,".tar");
							//--------.tar包--End-------------------------------------------------------------
							String tarDir = str[i].substring(0,str[i].length()-4)+"/";
							logger.info("  创建目录"+tarDir+">>将"+str[i]+"解压到 "+tarDir+"目录");
							//---------------------------解压过程----start---------------------------------------
							 //exec(sftpFile.getSession(),"mkdir /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							//exec2(sftpFile.getSession(),"mkdir "+tarDir);
							createDir(tarDir,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							String  uuid2 = UUIDUtil.getUUID();
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, tarDir, "DIR", "NEW","");
							String tarDir2 = tarDir+"/"+FileUtils.getEndFileName(str[i], str[i], "")+"/";
							//exec2(sftpFile.getSession(),"mkdir "+tarDir2);
							createDir(tarDir2,  sftpFile);
							String  uuid3 = UUIDUtil.getUUID();
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, tarDir2, "DIR", "NEW","");
							//--------.tar包目录--End-------------------------------------------------------------
							//解压tar到上面的目录
							// exec(session,"tar  -xvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add.tar -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							 exec2(sftpFile.getSession(),"tar  -xvf "+str[i]+" -C "+tarDir2+"/");
							
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								List<String> fileList= getSftpFileNameListByPath( sftpFile, tarDir2, fileSuffix, fileHeader);
								if(null != fileList && fileList.size()>=1){
									for(String fileName:fileList){
										String uuid4 = UUIDUtil.getUUID();
										String fileType =""; if(isDir(sftpFile,fileName)){fileType = "DIR";}else{fileType = "FIL";}
										addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3, fileName, fileType, "NEW",FileUtils.fileSuffix(fileName));
									}
								}
								 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							//---------------------------解压过程----end---------------------------------------
							 unTarZSftpFileNameListByPath( sftpFile,tarDir2, fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);
						}else if(str[i].endsWith(".tar.Z")){  //直接解压del
							
							
							if(isDir(sftpFile,str[i])){//目录
								
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark,"");
								//-----------------------目录记录---End-----------------------------------------------
								
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);	
								 continue;
							}
							//CARD_873000_20130522_ADD.tar.Z  >>  CARD_CDTYSHZL_20130522_ADD_873.del
							//uncompress -c CARD_873000_20130522_ADD.tar.Z >/root/yuw/sftp_s/S-999000_0409/BILING/ADD/20200101/aa/CARD_873000_20130522_ADD.tar
							
							//--------.tar.z包--Start-------------------------------------------------------------
							String uuid2 = UUIDUtil.getUUID();
							
							String fileMark = "";
							if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark,".tar.Z");
							
							//--------.tar.z包--End-------------------------------------------------------------
							
							String tarGzDir = str[i].substring(0,str[i].length()-6)+"/";
							//exec2(sftpFile.getSession(),"mkdir "+tarGzDir);
							createDir(tarGzDir,  sftpFile);
							//--------.tar.z包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid,tarGzDir, "DIR", "NEW","");
							
							//--------.tar.z包目录--End-------------------------------------------------------------
						
							String targz = FileUtils.getDirectoryByFilePath(str[i],".tar.Z")+"/";
							//logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							//exec2(sftpFile.getSession(),"mkdir "+targz);
							createDir(targz,  sftpFile);
							
							//--------.tar.z包目录--Start-------------------------------------------------------------
							String uuid3 = UUIDUtil.getUUID();
							
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2,targz, "DIR", "NEW","");
							
							//--------.tar.z包目录--End-------------------------------------------------------------
							
							
							//解压tgz
							// exec(sftpFile.getSession(),"uncompress  "+str[i]+" > "+targz.substring(0,targz.length()-2));
							 logger.info(".tar.Z tar  -xzvf "+str[i]+" -C "+targz+"/");
							 exec2(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							
							 
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								List<String> fileList= getSftpFileNameListByPath( sftpFile, targz, fileSuffix, fileHeader);
								
								if(null != fileList && fileList.size()>=1){
								
									for(String fileName:fileList){
										String uuid4 = UUIDUtil.getUUID();
										String fileType ="";
										//目录
										if(isDir(sftpFile,fileName)){fileType = "DIR";}else{fileType = "FIL";}
										addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3,fileName, fileType, "NEW",FileUtils.fileSuffix(fileName));
									}
									
								}
								//-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							 
								
						//	 unTarZSftpFileNameListByPath( sftpFile,tarGzDir, fileSuffix, fileHeader);
						}else if(str[i].endsWith(".Z")){//可能是.del.Z 也可能是.csv.Z  也可能是.Z   直接解压
							if(isDir(sftpFile,str[i])){//目录
							//	 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader);	
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = ""; if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid,str[i], "DIR", fileMark,"");								
								
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid2,sourceTargetDef);	
								//-----------------------目录记录---End-----------------------------------------------
								continue;
							}
							//uncompress -c IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z >/root/yuw/sftp_s/S-999000_0409/BILING/ADD/20200101/bb/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
						
							//--------.Z包--Start-------------------------------------------------------------
							String uuid2 = UUIDUtil.getUUID();
							String fileMark = ""; if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid,str[i], "PAC", fileMark,".Z");		
							
							//--------.Z包--End-------------------------------------------------------------
							String suffix = FileUtils.fileSuffix(str[i]);
							
							String tarGzDir = str[i].substring(0,str[i].length()-suffix.length())+"/";
							
							//exec2(sftpFile.getSession(),"mkdir "+tarGzDir);
							createDir(tarGzDir,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid,tarGzDir, "DIR", "NEW","");	
							
							//--------.tar包目录--End-------------------------------------------------------------
							
							String targz = FileUtils.getDirectoryByFilePath2(str[i],fileSuffix+".Z")+"/";
							//logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							//exec2(sftpFile.getSession(),"mkdir "+targz);
							createDir(targz,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							String uuid3 = UUIDUtil.getUUID();
							
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2,targz, "DIR", "NEW","");	
							
							//--------.tar包目录--End-------------------------------------------------------------
							
							//解压.del.Z
							String fileName = FileUtils.getTarGzName2(str[i]);
							
							String fileDelname = fileName.substring(0,fileName.length()-2);
							 logger.info(fileSuffix+"  .del.Z uncompress -c "+str[i]+" > "+targz+"/"+fileDelname);
							 
							// logger.info(fileSuffix+".Z   tar  -xzvf "+str[i]+" -C "+targz+"/");
							//exec(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 exec2(sftpFile.getSession(),"uncompress -c "+str[i]+" > "+targz+"/"+fileDelname);
					
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								String uuid4 = UUIDUtil.getUUID();
								String fileType ="";
								//目录
								if(isDir(sftpFile,targz+"/"+fileDelname)){fileType = "DIR";}else{fileType = "FIL";}
								
								addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3,targz+"/"+fileDelname, fileType, "NEW",FileUtils.fileSuffix(targz+"/"+fileDelname));	
							
	 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							 
							 //	 unTarZSftpFileNameListByPath( sftpFile,targz, fileSuffix, fileHeader);
						}else{
							logger.error(str[i]+"该类型文件暂不支持解压！");
						}
				}
				return fileNameList;
			
			}
			
			/*for (int i = 0; i < str.length; i++) {
				
				if(str[i] == null){
					continue;
				}
					fileNameList.add(str[i]);
			}*/
		
		//return fileNameList;
			
		}
	 
	 /**
		 * 通过目录获取文件们 解压 .tar   .tgz   .tar.gz   
		 * @param filePath 目录
		 * @param fileHeader 无头文件无列名
		 * @param fileSuffix 文件后缀  .del 
		 * @return
		 * @throws IOException 
		 * @throws JSchException 
		 */
		public static List<String> unTarGzSftpFileNameListByPath(SftpFile sftpFile,String filePath,String fileSuffix,String fileHeader) throws JSchException, IOException{
			String str[] = null;
				int jj =0 ;
				 List<String> sftpList =new ArrayList<String>();
				 logger.info(">>filePath==:"+filePath);
				  sftpList = getFile( sftpFile, filePath,sftpList,jj,fileHeader);

				  if (sftpList != null && sftpList.size() > 0){
					  
					   str = new String[sftpList.size()];
					  int i = 0;
					  
			            for (String ftpFile : sftpList){
			            	
			            	str[i]=ftpFile;
			            	logger.info(">>ftpFile.getFilename()=:"+str[i]);
			            	++i;
			            }
			        }
			List fileNameList = new ArrayList();
			if (null == str || str.length <= 0) {
				return null;
			}
			if(null!=fileSuffix && !fileSuffix.trim().equals("")){
				
				for (int i = 0; i < str.length; i++) {
					
					if(str[i] == null){
						continue;
					}
					
					 //1.现将第一层  name1.tar    创建目录 name1 
					 //2.将name1.tar解压到 name1目录。
					 //3.在name1目录下    name2.tgz  name3.tar.gz 创建name2目录,name3目录
					 //4.在name2目录下 创建name2.tgz目录   name3目录下创建name3.tar.gz目录
					 //5.解压 name2.tgz  name3.tar.gz  到  name2.tgz目录   name3.tar.gz目录
					
						if(str[i].endsWith(".tar")){
							String tarDir = str[i].substring(0,str[i].length()-4);
							logger.info("  创建目录"+tarDir+">>将"+str[i]+"解压到 "+tarDir+"目录");
							
							//---------------------------解压过程----start---------------------------------------
							 //exec(sftpFile.getSession(),"mkdir /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							exec(sftpFile.getSession(),"mkdir "+tarDir);
							 //解压tar到上面的目录
							// exec(session,"tar  -xvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add.tar -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							 exec(sftpFile.getSession(),"tar  -xvf "+str[i]+" -C "+tarDir+"/");
							
							//---------------------------解压过程----end---------------------------------------
							 
							 unTarGzSftpFileNameListByPath( sftpFile,tarDir, fileSuffix, fileHeader);
							
						}else if(str[i].endsWith(".tgz")){
							String tgzDir = str[i].substring(0,str[i].length()-4);
							exec(sftpFile.getSession(),"mkdir "+tgzDir);
							String tgz = FileUtils.getDirectoryByFilePath(str[i],".tgz");
							logger.info("创建"+tgzDir+"目录>>" +
									"在"+tgzDir+"目录下 创建"+tgz+"目录   >>" +
									"解压"+str[i]+" 到  "+tgz+"目录 ");
							logger.info(">>>tgz==:"+tgz);
							exec(sftpFile.getSession(),"mkdir "+tgz);
							 //解压tgz
							 exec(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+tgz+"/");
							 unTarGzSftpFileNameListByPath( sftpFile,tgz, fileSuffix, fileHeader);
							 //解压tgz	
						//	 exec(session,"tar  -xzvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX.tgz -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add/file_add.tar");
						}else if(str[i].endsWith(".tar.gz")){
							String tarGzDir = str[i].substring(0,str[i].length()-7);
							exec(sftpFile.getSession(),"mkdir "+tarGzDir);
							String targz = FileUtils.getDirectoryByFilePath(str[i],".tar.gz");
							logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							exec(sftpFile.getSession(),"mkdir "+targz);
							 //解压tgz
							 exec(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 unTarGzSftpFileNameListByPath( sftpFile,targz, fileSuffix, fileHeader);
						}/*else if(str[i].endsWith(".tar.Z")){
							String tarGzDir = str[i].substring(0,str[i].length()-6);
							exec(sftpFile.getSession(),"mkdir "+tarGzDir);
							String targz = FileUtils.getDirectoryByFilePath(str[i],".tar.Z");
							logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							exec(sftpFile.getSession(),"mkdir "+targz);
							 //解压tgz
							 exec(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 unTarGzSftpFileNameListByPath( sftpFile,targz, fileSuffix, fileHeader);
						}else if(str[i].endsWith(".del.Z")){
							String tarGzDir = str[i].substring(0,str[i].length()-6);
							exec(sftpFile.getSession(),"mkdir "+tarGzDir);
							String targz = FileUtils.getDirectoryByFilePath(str[i],".del.Z");
							logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							exec(sftpFile.getSession(),"mkdir "+targz);
							 //解压tgz
							 exec(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 unTarGzSftpFileNameListByPath( sftpFile,targz, fileSuffix, fileHeader);
						}*/else{
							logger.error(str[i]+"该类型文件暂不支持解压！");
						}
				}
				return fileNameList;
			}
			
			/*for (int i = 0; i < str.length; i++) {
				
				if(str[i] == null){
					continue;
				}
					fileNameList.add(str[i]);
			}*/
		
			return fileNameList;
			
		}
	

	 /**
		 * 通过目录获取文件们 .tar   .tgz   .tar.gz   
		 * @param filePath 目录
		 * @param fileHeader 无头文件无列名
		 * @param fileSuffix 文件后缀  .del 
		 * @return
		 * @throws IOException 
		 * @throws JSchException 
		 */
		public static List<String> getTarGzSftpFileNameListByPath(SftpFile sftpFile,String filePath,String fileSuffix,String fileHeader) throws JSchException, IOException{
			String str[] = null;
				int jj =0 ;
				 List<String> sftpList =new ArrayList<String>();
				 logger.info(">>filePath==:"+filePath);
				  sftpList = getFile( sftpFile, filePath,sftpList,jj,fileHeader);

				  if (sftpList != null && sftpList.size() > 0){
					  
					   str = new String[sftpList.size()];
					  int i = 0;
					  
			            for (String ftpFile : sftpList){
			            	
			            	str[i]=ftpFile;
			            	logger.info(">>ftpFile.getFilename()=:"+str[i]);
			            	++i;
			            }
			        }
			List fileNameList = new ArrayList();
			if (null == str || str.length <= 0) {
				return null;
			}
			if(null!=fileSuffix && !fileSuffix.trim().equals("")){
				
				for (int i = 0; i < str.length; i++) {
					
					if(str[i] == null){
						continue;
					}
						if(str[i].endsWith(fileSuffix)){
							fileNameList.add(str[i]);
						}
				}
				return fileNameList;
			}
			
			for (int i = 0; i < str.length; i++) {
				
				if(str[i] == null  || str[i].endsWith(".tar") || 
						str[i].endsWith(".del.Z") || str[i].endsWith(".tar.Z")
						|| str[i].endsWith(".Z") ){
					continue;
				}
					fileNameList.add(str[i]);
			}
		
			return fileNameList;
			
		}
		
		
		
		
		
		/**
		 * 判断是否是文件夹  是true 否 false		
		 * @param sftpFile
		 * @param fielPathNew
		 * @return
		 */
		public static boolean isDir(SftpFile sftpFile,String fielPathNew){
			try{
			//	logger.info(">>"+i+">>:"+fielPathNew);
				getListReadFile(sftpFile,fielPathNew,1);
				return false;
				//sftpList.add(filePath+"/"+ftpFile.getFilename());
			}catch(Exception e){
				
				if(fielPathNew.endsWith(".")){
				//	logger.info("文件夹中末尾是个.直接跳过！");
					return true;
				}
				logger.info(">>ftpFile.getFilename()=:"+fielPathNew+"是文件夹！|"+e.getMessage());
				return true;
			//	getFile(sftpFile,fielPathNew,sftpList,i);
				//System.out.println(">>ftpFile.getFilename()=:"+ftpFile.getFilename()+"e:"+e.getMessage());
			//	e.printStackTrace();
			//	continue;
			}
		}		
		/**
		 * 
		 * @param sourceId
		 * @param scanTaskId
		 * @param taskId
		 * @param userId
		 * @param parentId
		 * @param fileName
		 * @param fileType
		 * @param fileMark
		 * @param fileSuffix
		 */
		private static void addSftpFile(String uuid,String sourceId,String scanTaskId,String taskId,String userId,String parentId,String fileName,
				String fileType,String fileMark,String fileSuffix){
			
			SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
			
			
			SftpPackageFile sftpPackageFile = new SftpPackageFile();
			
			
			sftpPackageFile.setSourceId(sourceId);
			sftpPackageFile.setFileFullName(fileName);
			
			List<SftpPackageFile> lists = fileMapper.selectBysftpPackageFile(sftpPackageFile);
			
			if(null !=lists && lists.size()>=1){
				return;
			}
			
			
			if(null !=uuid){
				sftpPackageFile.setFileId(uuid);
			}else{
				String uuid2 = UUIDUtil.getUUID();
				sftpPackageFile.setFileId(uuid2);	
			}
			
			sftpPackageFile.setScanTaskId(scanTaskId);
			sftpPackageFile.setMaskingTaskId(taskId);
			sftpPackageFile.setFileParentId(parentId);
			sftpPackageFile.setCreatedBy(userId);
			sftpPackageFile.setCreationDate(new Date());
		//	sftpPackageFile.setFileFullName(fileName);
			sftpPackageFile.setFileType(fileType);
		//	sftpPackageFile.setSourceId(sourceId);
			sftpPackageFile.setFileMark(fileMark);	
			sftpPackageFile.setFileSuffix(fileSuffix);
			fileMapper.insertSelective(sftpPackageFile);
		}
		
		
		/**
		 * 
		 * @param sourceId
		 * @param scanTaskId
		 * @param taskId
		 * @param userId
		 * @param parentId
		 * @param fileName
		 * @param fileType
		 * @param fileMark
		 * @param fileSuffix
		 */
		public static void addEmptySftpFile(String uuid,String sourceId,String scanTaskId,String taskId,String userId,String parentId,String fileName,
				String fileType,String fileMark,String fileSuffix){
			SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
			SftpPackageFile sftpPackageFile = new SftpPackageFile();
			if(null !=uuid){
				sftpPackageFile.setFileId(uuid);
			}else{
				String uuid2 = UUIDUtil.getUUID();
				sftpPackageFile.setFileId(uuid2);	
			}
			
			sftpPackageFile.setScanTaskId(scanTaskId);
			sftpPackageFile.setMaskingTaskId(taskId);
			sftpPackageFile.setFileParentId(parentId);
			sftpPackageFile.setCreatedBy(userId);
			sftpPackageFile.setCreationDate(new Date());
			sftpPackageFile.setFileFullName(fileName);
			sftpPackageFile.setFileType(fileType);
			sftpPackageFile.setSourceId(sourceId);
			sftpPackageFile.setFileMark(fileMark);	
			sftpPackageFile.setFileSuffix(fileSuffix);
			sftpPackageFile.setCreationDate(new Date());
			sftpPackageFile.setAttribute1("EMPTY");
			fileMapper.insertSelective(sftpPackageFile);
		}
	
		
		/**
		 * 通过目录获取文件们包括文件及文件夹
		 * @param filePath 目录
		 * @param fileHeader Y:有头文件，N无头文件有列名，T无头文件无列名
		 * @param fileSuffix 文件后缀
		 * @return
		 * @throws IOException 
		 * @throws JSchException 
		 */
		public static List<String> getSftpFileAndDirNameListByPath2(SftpFile sftpFile,String filePath,String fileSuffix,String fileHeader) throws JSchException, IOException{
			
			String str[] = null;
				
			//	System.out.println(">>filePath==:"+filePath);
			//	Vector<LsEntry>  ftpFiles =	sftpFile.getChannel().ls(filePath);
				
				int jj =0 ;
				
				 List<String> sftpList =new ArrayList<String>();
				 logger.info(">>filePath==:"+filePath);
				  sftpList = getFileAndDir( sftpFile, filePath,sftpList,jj,fileHeader);
				
			//	Vector<String>  vector =	sftpFile.getChannel()
				
			//	System.out.println("ftpFiles=:"+ftpFiles);
				
				  if (sftpList != null && sftpList.size() > 0){
					  
					   str = new String[sftpList.size()];
					  int i = 0;
					  
			            for (String ftpFile : sftpList){
			            	
			            	str[i]=ftpFile;
			            	logger.info(">>ftpFile.getFilename()=:"+str[i]);
			            	++i;
			            }
			        }

			//String pathString = "H:\\file\\";
		//	String str[] = batchImpData(filePath);
			
			List fileNameList = new ArrayList();
			if (null == str || str.length <= 0) {
				return null;
			}
			if(null!=fileSuffix && !fileSuffix.trim().equals("")){
				
				for (int i = 0; i < str.length; i++) {
					
					if(str[i] == null){
						continue;
					}
				//	if(FileUtils.isFile(filePath+str[i])){
						if(str[i].endsWith(fileSuffix)){
						//	logger.debug("str[i]>>"+str[i]);
						//	fileNameList.add(filePath+str[i]);
							fileNameList.add(str[i]);
						}
				//	}
				}
				return fileNameList;
			}
			
			if(null!=fileHeader && fileHeader.equals("Y")){

				for (int i = 0; i < str.length; i++) {
					if(str[i] == null){
						continue;
					}
					
					if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
						continue;
					}
					
					if(!StringUtils.contains(str[i], ".header") ){
					//	fileNameList.add(filePath+str[i]);
						fileNameList.add(str[i]);
					}
					
					//if(FileUtils.isFile(filePath+str[i])){
					/*	File file= new File(filePath+str[i]+".header");
						if(!StringUtils.contains(str[i], ".header") && file.exists()){
							fileNameList.add(filePath+str[i]);
						}*/
					//}
				}
				
			}else{
				for (int i = 0; i < str.length; i++) {
					
					if(str[i] == null){
						continue;
					}
					
				//	if(FileUtils.isFile(filePath+str[i])){
						
						if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
							continue;
						}
						
						if(str[i].endsWith(".tar") || str[i].endsWith(".Z") || str[i].endsWith(".tar.Z")){
							continue;
						}
						
						//fileNameList.add(filePath+str[i]);
						fileNameList.add(str[i]);
				//	}

				}
				
			}
			
			return fileNameList;
			
		}
		
		
		
		
		/**
		 * sftp判断文件夹下是否有文件
		 * @param filePath 目录
		 * @param fileHeader Y:有头文件，N无头文件有列名，T无头文件无列名
		 * @param fileSuffix 文件后缀
		 * @return
		 * @throws IOException 
		 * @throws JSchException 
		 */
		public static Boolean isEmptySftpFileByPath(SftpFile sftpFile,String filePath,String fileSuffix,String fileHeader) throws JSchException, IOException{
			String str[] = null;
				int jj =0 ;
				 List<String> sftpList =new ArrayList<String>();
				 logger.info(">>filePath==:"+filePath);
				  sftpList = getFile( sftpFile, filePath,sftpList,jj,fileHeader);
				  if (sftpList != null && sftpList.size() > 0){
					   str = new String[sftpList.size()];
					  int i = 0;
			            for (String ftpFile : sftpList){
			            	str[i]=ftpFile;
			            	logger.info(">>filePath==:"+filePath+"文件个数："+sftpList.size()+">>ftpFile.getFilename()=:"+str[i]);
			            	++i;
			            }
			            return false;
			        }else{
			        	return true;
			        }
			
		}
		
		
		 /**
		 * 通过目录获取文件们 解压 .tar   .tar.Z   .del.Z   
		 * 添加判断如果解压就不再解压
		 * @param filePath 目录
		 * @param fileHeader 无头文件无列名
		 * @param fileSuffix 文件后缀  .del 
		 * @return
		 * @throws IOException 
		 * @throws JSchException 
		 */
		public static List<String> unTarZSftpFileNameListByPathAndCheckPAC(SftpFile sftpFile,String filePath,String fileSuffix,String fileHeader
		,ScanTask scanTask,Task task,Users users,String uuid,SourceTargetDef sourceTargetDef
		) throws JSchException, IOException,Exception{
			String str[] = null;
				int jj =0 ;
				String scantaskId =  (null == scanTask?"-1":scanTask.getScanTaskId());
				String taskId =  (null == task?"-1":task.getId());
				 List<String> sftpList =new ArrayList<String>();
				 logger.info(">>filePath==:"+filePath);
				  sftpList = getFile( sftpFile, filePath,sftpList,jj,fileHeader);
				  if (sftpList != null && sftpList.size() > 0){
					   str = new String[sftpList.size()];
					  int i = 0;
			            for (String ftpFile : sftpList){
			            	str[i]=ftpFile;
			            	logger.info(">>ftpFile.getFilename()=:"+str[i]);
			            	++i;
			            }
			        }
			List fileNameList = new ArrayList();
			if (null == str || str.length <= 0) {
				return null;
			}
			if(null!=fileSuffix && !fileSuffix.trim().equals("")){
				for (int i = 0; i < str.length; i++) {
					if(str[i] == null){
						continue;
					}
					//ODS_873000_20130807_ALL.tar   >> IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z  >> IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
						if(str[i].endsWith(".tar")){
							if(isDir(sftpFile,str[i])){//目录
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark, "");
								
								//-----------------------目录记录---End-----------------------------------------------
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid2,sourceTargetDef);	
								 continue;
							}
							
							
							String tar_directory = FileUtils.getDirectoryMoveSuffixByFilePath(str[i],  ".tar");
							//tar_directory= 
							if(isDirExist(tar_directory, sftpFile)){
								logger.info(str[i]+"已经解压跳过！");
								 continue;
							}
							
							//--------.tar包--Start-------------------------------------------------------------
							String uuid2 = UUIDUtil.getUUID();
							String fileMark = "";
							if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark, ".tar");
							
							//--------.tar包--End-------------------------------------------------------------
							
							
							String tarDir = str[i].substring(0,str[i].length()-4)+"/";
							logger.info("  创建目录"+tarDir+">>将"+str[i]+"解压到 "+tarDir+"目录");
							
							//---------------------------解压过程----start---------------------------------------
							 //exec(sftpFile.getSession(),"mkdir /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							//exec2(sftpFile.getSession(),"mkdir "+tarDir);
							
							createDir(tarDir,  sftpFile);
							
							//--------.tar包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, tarDir, "DIR", "NEW", "");
							
							String tarDir2 = tarDir+"/"+FileUtils.getEndFileName(str[i], str[i], "")+"/";
							
							//exec2(sftpFile.getSession(),"mkdir "+tarDir2);
							createDir(tarDir2,  sftpFile);
							
							addSftpFile(UUIDUtil.getUUID(),sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, tarDir2, "DIR", "NEW","");
							
							//--------.tar包目录--End-------------------------------------------------------------
							
							 //解压tar到上面的目录
							// exec(session,"tar  -xvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add.tar -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							exec2(sftpFile.getSession(),"tar  -xvf "+str[i]+" -C "+tarDir2+"/");
							 
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
							List<String> fileList= getSftpFileNameListByPath( sftpFile, tarDir2, fileSuffix, fileHeader);
							
							if(null != fileList && fileList.size()>=1){
							
								for(String fileName:fileList){
									String uuid3 = UUIDUtil.getUUID();
									String fileType ="";
									//目录
									if(isDir(sftpFile,fileName)){fileType = "DIR";}else{fileType = "FIL";}

									addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, fileName, fileType, "NEW", FileUtils.fileSuffix(fileName));
									
								}
								
							}
							 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							
							//---------------------------解压过程----end---------------------------------------
							 
							 unTarZSftpFileNameListByPath( sftpFile,tarDir2, fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);
							
						}else if(str[i].endsWith(".tar.Z")){  //直接解压del
							
							if(isDir(sftpFile,str[i])){//目录
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark, "");
								
								//-----------------------目录记录---End-----------------------------------------------
								
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);	
								 continue;
							}
							
							

							String tar_directory = FileUtils.getDirectoryMoveSuffixByFilePath(str[i],  ".tar.Z");
							//tar_directory= 
							if(isDirExist(tar_directory, sftpFile)){
								logger.info(str[i]+"已经解压跳过！");
								 continue;
							}
							//CARD_873000_20130522_ADD.tar.Z  >>  CARD_CDTYSHZL_20130522_ADD_873.del
							//uncompress -c CARD_873000_20130522_ADD.tar.Z >/root/yuw/sftp_s/S-999000_0409/BILING/ADD/20200101/aa/CARD_873000_20130522_ADD.tar
							
							//--------.tar.z包--Start-------------------------------------------------------------
							String uuid2 = UUIDUtil.getUUID();
							String fileMark = "";
							if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
							
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark,".tar.Z");
							
							
							//--------.tar.z包--End-------------------------------------------------------------
							
							String tarGzDir = str[i].substring(0,str[i].length()-6)+"/";
							//exec2(sftpFile.getSession(),"mkdir "+tarGzDir);
							createDir(tarGzDir,  sftpFile);
							//--------.tar.z包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, tarGzDir, "DIR", "NEW","");
							
							//--------.tar.z包目录--End-------------------------------------------------------------
						
							
							String targz = FileUtils.getDirectoryByFilePath(str[i],".tar.Z")+"/";
							//logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
						//	exec2(sftpFile.getSession(),"mkdir "+targz);
							createDir(targz,  sftpFile);
							//--------.tar.z包目录--Start-------------------------------------------------------------
							String uuid3 = UUIDUtil.getUUID();
							
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, targz, "DIR", "NEW","");
							
							//--------.tar.z包目录--End-------------------------------------------------------------
							
							 //解压tgz
							// exec(sftpFile.getSession(),"uncompress  "+str[i]+" > "+targz.substring(0,targz.length()-2));
							 logger.info(".tar.Z tar  -xzvf "+str[i]+" -C "+targz+"/");
							 exec2(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 
							 
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								List<String> fileList= getSftpFileNameListByPath( sftpFile, targz, fileSuffix, fileHeader);
								
								if(null != fileList && fileList.size()>=1){
								
									for(String fileName:fileList){
										String uuid4 = UUIDUtil.getUUID();
										String fileType ="";
										//目录
										if(isDir(sftpFile,fileName)){fileType = "DIR";}else{fileType = "FIL";}
										
										addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3, fileName, fileType, "NEW",FileUtils.fileSuffix(fileName));
										
									}
									
								}
	 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							 
							
						//	 unTarZSftpFileNameListByPath( sftpFile,tarGzDir, fileSuffix, fileHeader);
						}else if(str[i].endsWith(fileSuffix+".Z")){//可能是.del.Z 也可能是.csv.Z  也可能是.Z   直接解压
							if(isDir(sftpFile,str[i])){//目录
							//	 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader);	
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark,"");
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid2,sourceTargetDef);	
								//-----------------------目录记录---End-----------------------------------------------
								 continue;
							}
							
							String tar_directory = FileUtils.getDirectoryMoveSuffixByFilePath(str[i],  ".Z");
							//tar_directory= 
							if(isDirExist(tar_directory, sftpFile)){
								logger.info(str[i]+"已经解压跳过！");
								 continue;
							}
							//uncompress -c IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z >/root/yuw/sftp_s/S-999000_0409/BILING/ADD/20200101/bb/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
							
							//--------.Z包--Start-------------------------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark,".Z");
														
							//--------.Z包--End-------------------------------------------------------------
														
							String suffix = FileUtils.fileSuffix(str[i]);
							String tarGzDir = str[i].substring(0,str[i].length()-suffix.length())+"/";
							//exec2(sftpFile.getSession(),"mkdir "+tarGzDir);
							createDir(tarGzDir,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, tarGzDir, "DIR", "NEW","");
							
							//--------.tar包目录--End-------------------------------------------------------------
							String targz = FileUtils.getDirectoryByFilePath(str[i],fileSuffix+".Z")+"/";
							//logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							//exec2(sftpFile.getSession(),"mkdir "+targz);
							createDir(targz,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							String uuid3 = UUIDUtil.getUUID();
							
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, targz, "DIR", "NEW","");
							//--------.tar包目录--End-------------------------------------------------------------
							 //解压.del.Z
							String fileName = FileUtils.getTarGzName2(str[i]);
							
							String fileDelname = fileName.substring(0,fileName.length()-2);
							 logger.info(fileSuffix+"  .del.Z uncompress -c "+str[i]+" > "+targz+"/"+fileDelname);
							// logger.info(fileSuffix+".Z   tar  -xzvf "+str[i]+" -C "+targz+"/");
							//exec(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 exec2(sftpFile.getSession(),"uncompress -c "+str[i]+" > "+targz+"/"+fileDelname);
							 
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								
								String uuid4 = UUIDUtil.getUUID();
								
								String fileType ="";
								//目录
								if(isDir(sftpFile,targz+"/"+fileDelname)){fileType = "DIR";}else{fileType = "FIL";}

								addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3, targz+"/"+fileDelname, fileType, "NEW",FileUtils.fileSuffix(targz+"/"+fileDelname));
							
	 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							 
							// unTarZSftpFileNameListByPath( sftpFile,targz, fileSuffix, fileHeader);
						}else{
							logger.error(str[i]+"该类型文件暂不支持解压！");
						}
				}
				return fileNameList;
			}
			
			
			//-------------------------------文件没配置后缀-------------------------------------------------------------
			
			
			else{//---文件没配置后缀

				for (int i = 0; i < str.length; i++) {
					if(str[i] == null){
						continue;
					}
					//ODS_873000_20130807_ALL.tar   >> IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z  >> IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
						if(str[i].endsWith(".tar")){
							if(isDir(sftpFile,str[i])){//目录
								//-----------------------目录记录---Start-----------------------------------------------
								String fileMark = ""; if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								addSftpFile(UUIDUtil.getUUID(),sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark,"");
								//-----------------------目录记录---End-----------------------------------------------
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);	
								 continue;
							}
							String tar_directory = FileUtils.getDirectoryMoveSuffixByFilePath(str[i],  ".tar");
							//tar_directory= 
							if(isDirExist(tar_directory, sftpFile)){
								logger.info(str[i]+"已经解压跳过！");
								 continue;
							}
							
							
							//--------.tar包--Start-------------------------------------------------------------
							String fileMark = ""; if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
							addSftpFile(UUIDUtil.getUUID(),sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark,".tar");
							//--------.tar包--End-------------------------------------------------------------
							String tarDir = str[i].substring(0,str[i].length()-4)+"/";
							logger.info("  创建目录"+tarDir+">>将"+str[i]+"解压到 "+tarDir+"目录");
							//---------------------------解压过程----start---------------------------------------
							 //exec(sftpFile.getSession(),"mkdir /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							//exec2(sftpFile.getSession(),"mkdir "+tarDir);
							createDir(tarDir,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							String  uuid2 = UUIDUtil.getUUID();
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, tarDir, "DIR", "NEW","");
							String tarDir2 = tarDir+"/"+FileUtils.getEndFileName(str[i], str[i], "")+"/";
							//exec2(sftpFile.getSession(),"mkdir "+tarDir2);
							createDir(tarDir2,  sftpFile);
							String  uuid3 = UUIDUtil.getUUID();
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2, tarDir2, "DIR", "NEW","");
							//--------.tar包目录--End-------------------------------------------------------------
							//解压tar到上面的目录
							// exec(session,"tar  -xvf /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add.tar -C /root/yuw/sftp_s/S-999000/NFCP/ADD/20200311/file_add");
							 exec2(sftpFile.getSession(),"tar  -xvf "+str[i]+" -C "+tarDir2+"/");
							
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								List<String> fileList= getSftpFileNameListByPath( sftpFile, tarDir2, fileSuffix, fileHeader);
								if(null != fileList && fileList.size()>=1){
									for(String fileName:fileList){
										String uuid4 = UUIDUtil.getUUID();
										String fileType =""; if(isDir(sftpFile,fileName)){fileType = "DIR";}else{fileType = "FIL";}
										addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3, fileName, fileType, "NEW",FileUtils.fileSuffix(fileName));
									}
								}
								 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							//---------------------------解压过程----end---------------------------------------
							 unTarZSftpFileNameListByPath( sftpFile,tarDir2, fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);
						}else if(str[i].endsWith(".tar.Z")){  //直接解压del
							
							
							if(isDir(sftpFile,str[i])){//目录
								
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = "";
								if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "DIR", fileMark,"");
								//-----------------------目录记录---End-----------------------------------------------
								
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid,sourceTargetDef);	
								 continue;
							}
							
							String tar_directory = FileUtils.getDirectoryMoveSuffixByFilePath(str[i],  ".tar.Z");
							//tar_directory= 
							if(isDirExist(tar_directory, sftpFile)){
								logger.info(str[i]+"已经解压跳过！");
								 continue;
							}
							//CARD_873000_20130522_ADD.tar.Z  >>  CARD_CDTYSHZL_20130522_ADD_873.del
							//uncompress -c CARD_873000_20130522_ADD.tar.Z >/root/yuw/sftp_s/S-999000_0409/BILING/ADD/20200101/aa/CARD_873000_20130522_ADD.tar
							
							//--------.tar.z包--Start-------------------------------------------------------------
							String uuid2 = UUIDUtil.getUUID();
							
							String fileMark = "";
							if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid, str[i], "PAC", fileMark,".tar.Z");
							
							//--------.tar.z包--End-------------------------------------------------------------
							
							String tarGzDir = str[i].substring(0,str[i].length()-6)+"/";
							//exec2(sftpFile.getSession(),"mkdir "+tarGzDir);
							createDir(tarGzDir,  sftpFile);
							//--------.tar.z包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid,tarGzDir, "DIR", "NEW","");
							
							//--------.tar.z包目录--End-------------------------------------------------------------
						
							String targz = FileUtils.getDirectoryByFilePath(str[i],".tar.Z")+"/";
							//logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							//exec2(sftpFile.getSession(),"mkdir "+targz);
							createDir(targz,  sftpFile);
							
							//--------.tar.z包目录--Start-------------------------------------------------------------
							String uuid3 = UUIDUtil.getUUID();
							
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2,targz, "DIR", "NEW","");
							
							//--------.tar.z包目录--End-------------------------------------------------------------
							
							
							//解压tgz
							// exec(sftpFile.getSession(),"uncompress  "+str[i]+" > "+targz.substring(0,targz.length()-2));
							 logger.info(".tar.Z tar  -xzvf "+str[i]+" -C "+targz+"/");
							 exec2(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							
							 
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								List<String> fileList= getSftpFileNameListByPath( sftpFile, targz, fileSuffix, fileHeader);
								
								if(null != fileList && fileList.size()>=1){
								
									for(String fileName:fileList){
										String uuid4 = UUIDUtil.getUUID();
										String fileType ="";
										//目录
										if(isDir(sftpFile,fileName)){fileType = "DIR";}else{fileType = "FIL";}
										addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3,fileName, fileType, "NEW",FileUtils.fileSuffix(fileName));
									}
									
								}
								//-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							 
								
						//	 unTarZSftpFileNameListByPath( sftpFile,tarGzDir, fileSuffix, fileHeader);
						}else if(str[i].endsWith(".Z")){//可能是.del.Z 也可能是.csv.Z  也可能是.Z   直接解压
							if(isDir(sftpFile,str[i])){//目录
							//	 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader);	
								//-----------------------目录记录---Start-----------------------------------------------
								String uuid2 = UUIDUtil.getUUID();
								String fileMark = ""; if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid,str[i], "DIR", fileMark,"");								
								
								 unTarZSftpFileNameListByPath( sftpFile,str[i], fileSuffix, fileHeader,scanTask, task,users,uuid2,sourceTargetDef);	
								//-----------------------目录记录---End-----------------------------------------------
								continue;
							}
							//uncompress -c IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z >/root/yuw/sftp_s/S-999000_0409/BILING/ADD/20200101/bb/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
						
							String tar_directory = FileUtils.getDirectoryMoveSuffixByFilePath(str[i],  ".Z");
							//tar_directory= 
							if(isDirExist(tar_directory, sftpFile)){
								logger.info(str[i]+"已经解压跳过！");
								 continue;
							}
							
							//--------.Z包--Start-------------------------------------------------------------
							String uuid2 = UUIDUtil.getUUID();
							String fileMark = ""; if(uuid.equals("-1")){fileMark ="OLD";	}else{fileMark ="NEW";	}
								
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid,str[i], "PAC", fileMark,".Z");		
							
							//--------.Z包--End-------------------------------------------------------------
							String suffix = FileUtils.fileSuffix(str[i]);
							
							String tarGzDir = str[i].substring(0,str[i].length()-suffix.length())+"/";
							
							//exec2(sftpFile.getSession(),"mkdir "+tarGzDir);
							createDir(tarGzDir,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							 uuid2 = UUIDUtil.getUUID();
							
							addSftpFile(uuid2,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid,tarGzDir, "DIR", "NEW","");	
							
							//--------.tar包目录--End-------------------------------------------------------------
							
							String targz = FileUtils.getDirectoryByFilePath2(str[i],fileSuffix+".Z")+"/";
							//logger.info(">>>targz==:"+targz);
							logger.info("创建"+tarGzDir+"目录>>" +
									"在"+tarGzDir+"目录下 创建"+targz+"目录   >>" +
									"解压"+str[i]+" 到  "+targz+"目录 ");
							//exec2(sftpFile.getSession(),"mkdir "+targz);
							createDir(targz,  sftpFile);
							//--------.tar包目录--Start-------------------------------------------------------------
							String uuid3 = UUIDUtil.getUUID();
							
							addSftpFile(uuid3,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid2,targz, "DIR", "NEW","");	
							
							//--------.tar包目录--End-------------------------------------------------------------
							
							//解压.del.Z
							String fileName = FileUtils.getTarGzName2(str[i]);
							
							String fileDelname = fileName.substring(0,fileName.length()-2);
							 logger.info(fileSuffix+"  .del.Z uncompress -c "+str[i]+" > "+targz+"/"+fileDelname);
							 
							// logger.info(fileSuffix+".Z   tar  -xzvf "+str[i]+" -C "+targz+"/");
							//exec(sftpFile.getSession(),"tar  -xzvf "+str[i]+" -C "+targz+"/");
							 exec2(sftpFile.getSession(),"uncompress -c "+str[i]+" > "+targz+"/"+fileDelname);
					
							 //-------------------解压后新目录下的文件们----Strat--------------------------------------------------------------------
								String uuid4 = UUIDUtil.getUUID();
								String fileType ="";
								//目录
								if(isDir(sftpFile,targz+"/"+fileDelname)){fileType = "DIR";}else{fileType = "FIL";}
								
								addSftpFile(uuid4,sourceTargetDef.getSourceTargetId(), scantaskId, taskId, users.getUserId(), uuid3,targz+"/"+fileDelname, fileType, "NEW",FileUtils.fileSuffix(targz+"/"+fileDelname));	
							
	 //-------------------解压后新目录下的文件们----End--------------------------------------------------------------------
							 
							 //	 unTarZSftpFileNameListByPath( sftpFile,targz, fileSuffix, fileHeader);
						}else{
							logger.error(str[i]+"该类型文件暂不支持解压！");
						}
				}
				return fileNameList;
			
			}
			
			
		}
}
