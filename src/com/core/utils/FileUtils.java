package com.core.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.parser.Feature;
import com.file.utils.FileDiscernResult;
import com.file.utils.FileDiscernUtil;
import com.file.utils.FileParseUtil;
import com.file.utils.FileProcessConstants;
import com.jcraft.jsch.JSchException;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.zhhr.dao.DictionaryMapper;
import com.zhhr.dao.FileParseEntityMapper;
import com.zhhr.entity.Dictionary;
import com.zhhr.entity.*;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import org.apache.log4j.Logger;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.channels.FileChannel;
import java.sql.Connection;
import java.util.*;

/**
 * 文件工具类
 *
 * @author yuwei
 *
 *         2016-12-18 下午12:07:39
 */
@SuppressWarnings({"rawtypes","unchecked","unused"})
public class FileUtils {

	private static Logger logger = Logger.getLogger(FileUtils.class);
	private static int count = 500;




	/**
	 * 方法一：将char 强制转换为byte
	 * @param ch
	 * @return
	 */
	public static byte charToByteAscii(char ch){
		byte byteAscii = (byte)ch;

		return byteAscii;
	}
	/**
	 * 方法二：将char直接转化为int，其值就是字符的ascii
	 * @param ch
	 * @return
	 */
	public static byte charToByteAscii2(char ch){
		byte byteAscii = (byte)ch;

		return byteAscii;
	}
	/**
	 * 同理，ascii转换为char 直接int强制转换为char
	 * @param ascii
	 * @return
	 */
	public static char byteAsciiToChar(int ascii){
		char ch = (char)ascii;
		return ch;
	}
	/**
	 * 求出字符串的ASCII值和
	 * 注意，如果有中文的话，会把一个汉字用两个byte来表示，其值是负数
	 */
	public static int SumStrAscii(String str){
		byte[] bytestr = str.getBytes();
		int sum = 0;
		for(int i=0;i<bytestr.length;i++){
			sum += bytestr[i];
		}
		return sum;
	}

	/**
	 * 通过目录获取文件们
	 * @param filePath
	 * @return
	 */
	public static List<String> getfileNameListByPath(String filePath){
		//String pathString = "H:\\file\\";
		String str[] = batchImpData(filePath);

		List fileNameList = new ArrayList();

		if (null != str && str.length >= 1) {
			for (int i = 0; i < str.length; i++) {

				if(isFile(filePath+str[i])){
					fileNameList.add(filePath+str[i]);
				}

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
	 */
	public static List<String> getSftpfileNameListByPath(SourceTargetDef sourceTargetDef,String filePath,String fileHeader,String fileSuffix){
		//String pathString = "H:\\file\\";
		//	String str[] = batchImpData(filePath);

		SftpFile sftpFile = new SftpFile();
		List tempList = null;
		try {
			sftpFile.setHost(sourceTargetDef.getIpAddress());
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			sftpFile.setPasswd(stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword()));
			sftpFile.setPort(sourceTargetDef.getPortNumber());
			sftpFile.setUser(sourceTargetDef.getDatabaseUser());

			sftpFile = SftpFileUtil.getSftpFile(sftpFile);//获取channel

			sftpFile.setFileCharacter(sourceTargetDef.getFileCharset());
			String  source_filesPath = sourceTargetDef.getFilePath();

			tempList = SftpFileUtil.getSftpFileNameListByPath(sftpFile, source_filesPath, sourceTargetDef.getFileSuffix(),sourceTargetDef.getFileHeader());

			return tempList;

		}catch(Exception e){
			e.printStackTrace();
		}finally{

			// TODO Auto-generated catch block
			try {
				SftpFileUtil.closeChannel(sftpFile);
			} catch (JSchException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}

			/* this.task.setRetmessage("获取到的文件空,请检查源路径文件!");
			 this.task.setStatus(10);
			  this.task.setEndDate(new Date());
			  tm.updateByPrimaryKeySelective(this.task);
			  return ;*/
		}

		String str[] = batchImpDatas(filePath);

		List fileNameList = new ArrayList();
		if (null == str || str.length <= 0) {
			return null;
		}
		if(null!=fileSuffix && !fileSuffix.trim().equals("")){

			for (int i = 0; i < str.length; i++) {
//				logger.info("str[i]>>"+str[i]);
//				logger.info("filePath>>"+filePath+str[i]);
				if(isFile(filePath+str[i])){
					if(str[i].endsWith(fileSuffix)){
						//	logger.debug("str[i]>>"+str[i]);
						fileNameList.add(filePath+str[i]);
					}
				}
			}
			return fileNameList;
		}

		if(null!=fileHeader && fileHeader.equals("Y")){

			for (int i = 0; i < str.length; i++) {

				if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
					continue;
				}
				if(isFile(filePath+str[i])){
					File file= new File(filePath+str[i]+".header");
					if(!StringUtils.contains(str[i], ".header") && file.exists()){
						fileNameList.add(filePath+str[i]);
					}
				}

			}

		}else{
			for (int i = 0; i < str.length; i++) {

				if(isFile(filePath+str[i])){

					if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
						continue;
					}

					fileNameList.add(filePath+str[i]);
				}

			}

		}

		return fileNameList;

	}
	public static String[] getJSONfileColsByPath(String filePath, String strFileCharacter)
			throws Exception
	{
		BufferedReader in = null;
		Set<String> set = null;
		try
		{
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(filePath));
			in = new BufferedReader(new InputStreamReader(bis, strFileCharacter), 307200);
			if (in.ready())
			{
				Map<String, Object> jsonMap = JSON.parseObject(in.readLine());
				//	  Map<String, Object> jsonMap = null;
				set = jsonMap.keySet();
			}
			return set == null ? null : (String[])set.toArray(new String[0]);
		}
		finally
		{
			in.close();
		}
	}
	/**
	 * 通过目录获取文件们
	 * @param filePath 目录
	 * @param fileHeader Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSuffix 文件后缀
	 * @return
	 * @throws Exception
	 */
	public static List<String> getfileNameListByPath(String filePath,String fileHeader,String fileSuffix) throws Exception{
		//String pathString = "H:\\file\\";
		//	String str[] = batchImpData(filePath);
		String str[] = batchImpDatas(filePath);
		List fileNameList = new ArrayList();
		if (null == str || str.length <= 0) {
			return null;
		}
		if(null!=fileSuffix && !fileSuffix.trim().equals("")){

			for (int i = 0; i < str.length; i++) {
//				logger.info("str[i]>>"+str[i]);
//				logger.info("filePath>>"+filePath+str[i]);
				if(isFile(filePath+str[i])){
					if(str[i].endsWith(fileSuffix)){
						//	logger.debug("str[i]>>"+str[i]);
						fileNameList.add(filePath+str[i]);
					}
				}
			}
			return fileNameList;
		}

		if(null!=fileHeader && fileHeader.equals("Y")){

			for (int i = 0; i < str.length; i++) {

				if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
					continue;
				}
				if(isFile(filePath+str[i])){
					File file= new File(filePath+str[i]+".header");
					if(!StringUtils.contains(str[i], ".header") ){

						if(file.exists()){
							fileNameList.add(filePath+str[i]);
						}else{
							throw new Exception(filePath+str[i]+".header 不存在!");
						}

					}
				}

			}

		}else{
			for (int i = 0; i < str.length; i++) {

				if(isFile(filePath+str[i])){

					if(str[i].endsWith(".SQL") || str[i].endsWith(".sql")){
						continue;
					}

					fileNameList.add(filePath+str[i]);
				}

			}

		}

		return fileNameList;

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
	public static String getfileColsByPath(String filePath,String fileHeader,String fileSuffix,String strFileCharacter,String splitTag) throws Exception{

		Map<String,String> fristMap = null;
		StringBuffer cols = new StringBuffer();

		if(fileHeader.equalsIgnoreCase("Y")){//Y:有头文件

			fristMap = getFristMapByFile(filePath+".header",strFileCharacter,splitTag);

		}else{
			fristMap = getFristMapByFile(filePath,strFileCharacter,splitTag);

		}

		splitTag = splitTag.replace("\\|","|");

		if(fileHeader.equalsIgnoreCase("T")){//T无头文件无列名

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

	}







	public static String getfileColsLengthByPath(String filePath,String fileHeader,String fileSuffix,String strFileCharacter,String splitTag) throws Exception{

		Map<String,String> fristMap = null;
		StringBuffer cols = new StringBuffer();

		fristMap = getSecondMapByFile(filePath+".header",strFileCharacter,splitTag);

		for (Map.Entry<String,String> entry : fristMap.entrySet()) {

			cols.append(entry.getValue()).append(splitTag);

		}


		if(null !=cols && cols.length()>=1){
			cols.setLength(cols.length()-1);
		}

		return cols.toString();

	}


	/**
	 *  获取文件的前n条数据放到list里
	 * @param filePath  文件路径
	 * @param fileFrontLength   前n条
	 * @param strFileCharacter  字符集
	 * @return
	 */
	public static List<String> getListByFile(String filePath,long fileFrontLength,String strFileCharacter)throws Exception{
		InputStreamReader is =null;
		FileInputStream fi=null;
		LineNumberReader   bufReader =null;
		List fileList = new ArrayList();
		try {
			fi = new FileInputStream(filePath);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);

			String sb = bufReader.readLine();

			int sbLength =0;

			while (sb != null) {
				++sbLength;

				fileList.add(sb);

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
			fi.close();
			is.close();
			bufReader.close();
			fi = null;
			is = null;
			bufReader = null;
		}

		return fileList;
	}


	/**
	 *  获取文件的前n条数据放到list里
	 * @param filePath  文件路径
	 * @param fileFrontLength   前n条
	 * @param strFileCharacter  字符集
	 * @return
	 */
	public static List<Map> getListMapByFile(String filePath,long fileFrontLength,String strFileCharacter,String splitTag)throws Exception{
		InputStreamReader is = null;
		FileInputStream fi = null;
		LineNumberReader   bufReader = null;
		List fileList = new ArrayList();
		try {
			fi = new FileInputStream(filePath);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);
			String sb = bufReader.readLine();
			int sbLength =0;
			String[] str = null;
			Map colsMap = new LinkedHashMap();
			while (sb != null) {
				++sbLength;

				str = sb.split(splitTag);
				if(null!=str && str.length>=1){
					for(int j=0;j<str.length;j++){
						colsMap.put("NAME"+(j+1), str[j]);
					}
				}
				fileList.add(colsMap);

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
			fi.close();
			is.close();
			bufReader.close();
			fi = null;
			is = null;
			bufReader = null;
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
	public static List<Map> getListMapByFile(String filePath,long fileFrontLength,String strFileCharacter
			,String splitTag,String fileHeader,String fileSuffix
	)throws Exception{

		if(fileSuffix.toLowerCase().equals("xls")||fileSuffix.toLowerCase().equals(".xls")||
				fileSuffix.toLowerCase().equals("xlsx")||fileSuffix.toLowerCase().equals(".xlsx")){//判断是否excel
			List<Map> mapList = null;
			mapList=getListMapByexcel(filePath,fileFrontLength,strFileCharacter,fileHeader,fileSuffix,splitTag);
			return mapList;
		}


		//splitTag = splitTag.replace("|","\\|");

		InputStreamReader is =null;
		FileInputStream fi=null;
		LineNumberReader   bufReader =null;
		List fileList = new ArrayList();
		try {
			fi = new FileInputStream(filePath);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);

			String sb = bufReader.readLine();

			int sbLength =0;

			String[] str = null;
			Map colsMap = null;

			//fileHeader  是否有头文件    Y:有头文件，N无头文件有列名，T无头文件无列名

			if(fileHeader.equals("Y")){// Y:有头文件
				Map colMap = getFristMapByFile(filePath+".header",strFileCharacter,splitTag);
				logger.debug(">>colMap==:"+colMap);

				while (sb != null) {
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
			}else if(fileHeader.equals("N")){

				int sbLengths=0;
				// N:无头文件有列名
				Map colMap = getFristMapByFile(filePath,strFileCharacter,splitTag);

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
			}else if(fileHeader.equals("T")|| fileHeader.equals("C")){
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
			}else if (fileHeader.equals("J"))
			{
				while (sb != null)
				{
					sbLength++;
					   Map<String, Object> jsonMap = JSON.parseObject(sb, new Feature[] { Feature.OrderedField });
					//Map<String, Object> jsonMap = null;
					colsMap = new LinkedHashMap();
					JSONUtils.recursionJSON(jsonMap, colsMap, "");
					fileList.add(colsMap);
					sb = bufReader.readLine();
					if (sbLength == fileFrontLength) {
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
			throw new IOException(e.getMessage());
		}finally{

			if(null!=fi){
				fi.close();
				fi = null;
			}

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





	/**excel读取文件
	 * @param filePath 文件路径
	 * @param fileFrontLength 前n条
	 * @param strFileCharacter 文件字符集
	 * @param fileHeader 是否有头文件    Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param (fileSuffix 文件后缀
	 * @return
	 */
	private static List<Map> getListMapByexcel(String filePath,
											   long fileFrontLength, String strFileCharacter,
											   String fileHeader, String fileSuffix,String splitTag) {
		try {
			InputStream is=null;
			//判断文件是否存在
			File file=new File(filePath);
			if(!file.exists()){
				logger.error("文件不存在======"+filePath);
				return null;
			}
			String fileName=file.getName();
			String fileEnd=fileName.substring(fileName.lastIndexOf("."));

			if(!fileSuffix.toLowerCase().equals(fileEnd.toLowerCase())){
				logger.error("文件后缀与源后缀不符======"+filePath);
				return null;
			}
//				List<Map> list=readExcel(filePath,fileFrontLength,strFileCharacter,fileHeader,fileSuffix,splitTag);
			List<Map> list=new ArrayList<Map>();//定义一个装载数据的集合
			if("Y".equals(fileHeader)){//有文件头
				//获取文件头信息
				Map colMap = getFristMapByFile(filePath+".header",strFileCharacter,splitTag);

				//读取excel文件信息
				if(fileSuffix.toLowerCase().equals("xls")||fileSuffix.toLowerCase().equals(".xls")){
					list = ExcelUtil.readExcel2003Y(filePath, fileFrontLength,
							strFileCharacter, fileHeader,fileSuffix,splitTag);
				}else if(fileSuffix.toLowerCase().equals("xlsx")||fileSuffix.toLowerCase().equals(".xlsx")){
					list = ExcelUtil.readExcel2007Y(filePath, fileFrontLength,
							strFileCharacter, fileHeader,fileSuffix,splitTag);
				}

			}else if("N".equals(fileHeader)){//无文件头,有列名
				//读取excel文件信息
				if(fileSuffix.toLowerCase().equals("xls")||fileSuffix.toLowerCase().equals(".xls")){
					list = ExcelUtil.readExcel2003N(filePath, fileFrontLength,
							strFileCharacter, fileHeader,fileSuffix,splitTag);
				}else if(fileSuffix.toLowerCase().equals("xlsx")||fileSuffix.toLowerCase().equals(".xlsx")){
					list = ExcelUtil.readExcel2007N(filePath, fileFrontLength,
							strFileCharacter, fileHeader,fileSuffix,splitTag);
				}
			}else{//T无头文件无列名
				//读取excel文件信息
				if(fileSuffix.toLowerCase().equals("xls")||fileSuffix.toLowerCase().equals(".xls")){
					list = ExcelUtil.readExcel2003T(filePath, fileFrontLength,
							strFileCharacter, fileHeader,fileSuffix,splitTag);
				}else if(fileSuffix.toLowerCase().equals("xlsx")||fileSuffix.toLowerCase().equals(".xlsx")){
					list = ExcelUtil.readExcel2007T(filePath, fileFrontLength,
							strFileCharacter, fileHeader,fileSuffix,splitTag);
				}
			}
			return list;
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("FileUtils.getListMapByexcel方法读取EXCEL文件异常信息==："+e.toString());
		}
		return null;
	}


	/**
	 * 获取第一行数据
	 * @param filePath 文件路径
	 * @param strFileCharacter字符集
	 * @param splitTag分割符号
	 * @return
	 * @throws Exception
	 */
	public static Map<String,String> getFristMapByFile(String filePath,String strFileCharacter
			,String splitTag)throws Exception{
		long fileFrontLength =1;
		InputStreamReader is =null;
		FileInputStream fi=null;
		LineNumberReader   bufReader =null;
		Map colsMap = new LinkedHashMap();
		try {
			fi = new FileInputStream(filePath);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);

			String sb = bufReader.readLine();

			int sbLength =0;

			String[] str = null;

			while (sb != null) {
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
			fi.close();
			is.close();
			bufReader.close();
			fi = null;
			is = null;
			bufReader = null;
		}

		return colsMap;
	}



	/**
	 * 获取第二行数据
	 * @param filePath 文件路径
	 * @param strFileCharacter字符集
	 * @param splitTag分割符号
	 * @return
	 * @throws Exception
	 */
	public static Map<String,String> getSecondMapByFile(String filePath,String strFileCharacter
			,String splitTag)throws Exception{
		long fileFrontLength =2;
		InputStreamReader is =null;
		FileInputStream fi=null;
		LineNumberReader   bufReader =null;
		Map colsMap = new LinkedHashMap();
		try {
			fi = new FileInputStream(filePath);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);

			String sb = bufReader.readLine();
			sb = bufReader.readLine();

			int sbLength =1;

			String[] str = null;

			while (sb != null) {
				++sbLength;
				str = sb.split(splitTag);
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
			fi.close();
			is.close();
			bufReader.close();
			fi = null;
			is = null;
			bufReader = null;
		}

		return colsMap;
	}
	/**
	 * 头文件获取第一行数据作为列名
	 * @param filePath 文件路径
	 * @param strFileCharacter字符集
	 * @param splitTag分割符号
	 * @return
	 * @throws Exception
	 */
	public static Map<String,String> getExcelColNamMapByFile(String filePath,String strFileCharacter
			,String splitTag)throws Exception{
		long fileFrontLength =1;
		InputStreamReader is =null;
		FileInputStream fi=null;
		LineNumberReader   bufReader =null;
		Map colsMap = new LinkedHashMap();
		try {
			fi = new FileInputStream(filePath);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);

			String sb = bufReader.readLine();

			int sbLength =0;

			String[] str = null;

			while (sb != null) {
				++sbLength;
				str = sb.split(splitTag);
				String strr = null;
				if(null!=str && str.length>=1){
					for(int j=0;j<str.length;j++){
						strr = str[j];
						if(strr == null||"".equals(strr)||"".equals(strr.trim())){
							logger.error("异常信息：：头文件首行列名信息中有null或空格");
							return null;
						}
						colsMap.put("NAME"+(j+1), strr);
					}
				}else{
					logger.error("异常信息：：头文件首行列名信息为空");
					return null;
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
			fi.close();
			is.close();
			bufReader.close();
			fi = null;
			is = null;
			bufReader = null;
		}

		return colsMap;
	}


	/**
	 * 路径获取文件名
	 */
	public static String[] batchImpData(String pathString) {
		logger.info(" 路径获取文件名");
		File file = new File(pathString);// 获取某个目录下的所有文件名
		String[] pathfiles = file.list();

		return pathfiles;
	}



	/**
	 * 路径递归方式获取文件名
	 */
	public static String[] batchImpDatas(String pathString) {
		logger.info(" 路径获取文件名"+pathString);
		File file = new File(pathString);// 获取某个目录下的所有文件名

		List<String> files = new ArrayList();

		files = getFile(files,file,pathString);

		String[] toBeStored = new String[files.size()];
		files.toArray(toBeStored);


		return toBeStored;
	}


	public static List<String> getFile(List<String> files,File file,String pathString){
		File[] listFiles = file.listFiles();
		for (File fa : listFiles) {
			if(fa.isFile()){
				logger.info("fa.getAbsolutePath()=:"+fa.getAbsolutePath());
				files.add(fa.getAbsolutePath().substring(pathString.length()));
			}else{
				getFile(files,fa,pathString);

			}
		}
		return files;
	}



	/**
	 * 路径获取文件名此方法目前没用.为了解决linux下获取中文名称的文件名
	 */
	public static String[] batchImpData2(String pathString) {
		logger.info(" 路径获取文件名");
		//获取系统编码
		String encoding = System.getProperty("file.encoding");

		File file = new File(pathString);// 获取某个目录下的所有文件名

		File[] files = file.listFiles();

//		String[] pathfiles = file.listFiles();

		String[] pathfiles = new String[files.length];

		int i=0;

		for (File f : files) {

			System.out.println(">>f.getName()==:"+f.getName());
			try {
				pathfiles[i]=new String (f.getName().getBytes(encoding),"UTF-8").replace("\\","/");
				System.out.println(">||>pathfiles["+i+"]==:"+pathfiles[i]);
			} catch (UnsupportedEncodingException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			++i;
		}

		//	File file1 = new File(pathString);// 获取某个目录下的所有文件名
		//	String[] pathfiles1 = file.list();
		//	System.out.println(">>pathfiles["+0+"]==:"+pathfiles1[0]);
		return pathfiles;
	}





	/**
	 * 判断文件是否存在，不存在创建文件
	 * @param filePath
	 */
	public static void existFile(String filePath) {
		File file = new File(filePath);
		if (!file.exists()) {
			try {
				file.createNewFile();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}

	}

	/**
	 * 判断文件夹是否存在，不存在创建文件夹
	 * @param FileDirectory
	 */
	public static void existFileDirectory(String FileDirectory) {

		File file = new File(FileDirectory);
		// 如果文件夹不存在则创建
		if (!file.exists() && !file.isDirectory()) {
			logger.debug("//不存在");
			file.mkdir();
		} else {
			logger.debug("//目录存在");
		}

	}


	/**
	 * 是否是一个标准文件
	 * @param file
	 * @return
	 */
	public static boolean isFile(String file) {

		File newFile = new File(file);
		return newFile.isFile();

	}



	/**
	 * 是否是一个目录
	 * @param directory
	 * true是,false否
	 * @return
	 */
	public static boolean isDirectory(String directory) {

		File newFile = new File(directory);
		return newFile.isDirectory();

	}

	/**
	 * 获取去掉后缀的文件名
	 * @param filesPath
	 * @param filePath
	 * @param fileSuffix
	 * @return
	 */
	public static String getFileName(String filesPath,String filePath,String fileSuffix) {

		if(null == fileSuffix || fileSuffix.trim().equals("")){

			return filePath.replace(filesPath, "");
		}else{

			if(filePath.indexOf(".")>=0 && fileSuffix.indexOf(".")<0){
				return filePath.replace(filesPath, "").replace("."+fileSuffix, "");
			}else{
				return filePath.replace(filesPath, "").replace(fileSuffix, "");
			}

		}

	}


	/**
	 * 获取去掉后缀的最终文件名[文件目录是多级,]
	 * @param filesPath
	 * @param filePath
	 * @param fileSuffix
	 * @return
	 */
	public static String getEndFileName(String filesPath,String filePath,String fileSuffix) {

		String endFileName="";
		filePath = filePath.replace("\\","/");
		String[] filePaths =  null;
		if(filePath.indexOf("/")>=0){
			filePaths = filePath.split("/");
		}

		if(null != filePaths && filePaths.length>=1){
			endFileName = filePaths[filePaths.length-1];
		}else{
			endFileName =  filePath;
		}

		if(null == fileSuffix || fileSuffix.trim().equals("")){

			return endFileName;

		}else{

			if(filePath.indexOf(".")>=0 && fileSuffix.indexOf(".")<0){
				return endFileName.replace("."+fileSuffix, "");
			}else{
				return endFileName.replace(fileSuffix, "");
			}

		}

	}

	public static void mkdirFile(List list,String realPath,String shPath,Connection con,long kb_id,String tableOwner1){

		logger.info(" 生成执行文件开始 开始::");


		Helper helper = new Helper();
		String DbBaseName = "";
  		/*try {
  			DbBaseName = helper.getDbBaseName(con,"SOURCE",kb_id);
		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
  		*/
		FileOutputStream fo = null;
		OutputStreamWriter outStream = null;
		try {

			Map map = new HashMap();

			StringBuffer exportStr = new StringBuffer();

			//exportStr.append("su - db2inst1\n");
			//exportStr.append("db2 connect to "+DbBaseName+"\n");
			exportStr.append("db2 \" Export to "+shPath+"$tableName.del of del select * from $tableOwner.$tableName\"\n");
			//exportStr.append("su - db2inst1\n");


			//String exportStr = "Export to "+shPath+"$tableName.txt of del select * from $tableName\n";
			if(null!=list && list.size()>=1){
				String tableName="";
				String tableOwner="";
				for(int i=0;i<list.size();i++){
					map = (Map)list.get(i);
					//	Export to yuw_test_110.txt of del select * from yuw_test_110
					tableName = (String)map.get("resultValue1");
					tableOwner  = (String)map.get("resultValue2");
					fo = new  FileOutputStream (realPath+"export_"+tableName+".sh");
					outStream = new OutputStreamWriter(fo,"gbk");

					outStream.write(exportStr.toString().replace("$tableName", tableName).replace("$tableOwner", tableOwner1));
					outStream.flush();//释放IO写入硬盘
				}
			}
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}finally{
			try {
				fo.close();
				outStream.close();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

		}
		logger.info(" 生成执行文件开始 结束::");

	}



	/**
	 * 获取分隔符
	 * 特殊分割符处理[控制字符]
	 * @param fileSeparator
	 * @return
	 */
	public static String getFileSeparator(String fileSeparator){

		if(null==fileSeparator || fileSeparator.equals("")){
			return "";
		}
		//fileSeparator = fileSeparator;
		if(fileSeparator.indexOf("0x01")>=0){
			fileSeparator = fileSeparator.replace("0x01",new String(new char[] {0x01}));
		}
		if(fileSeparator.indexOf("0x02")>=0){
			fileSeparator = fileSeparator.replace("0x02",new String(new char[] {0x02}));
		}
		if(fileSeparator.indexOf("0x03")>=0){
			fileSeparator = fileSeparator.replace("0x03",new String(new char[] {0x03}));
		}
		//if("0x04".equals(fileSeparator)){
		if(fileSeparator.indexOf("0x04")>=0){
			fileSeparator = fileSeparator.replace("0x04",new String(new char[] {0x04}));
		}
		//if("0x05".equals(fileSeparator)){
		if(fileSeparator.indexOf("0x05")>=0){
			fileSeparator = fileSeparator.replace("0x05",new String(new char[] {0x05}));
		}
		if(fileSeparator.indexOf("0x06")>=0){
			fileSeparator = fileSeparator.replace("0x06",new String(new char[] {0x06}));
		}
		if(fileSeparator.indexOf("0x07")>=0){
			fileSeparator = fileSeparator.replace("0x07",new String(new char[] {0x07}));
		}
		if(fileSeparator.indexOf("0x08")>=0){
			fileSeparator = fileSeparator.replace("0x08",new String(new char[] {0x08}));
		}
		if(fileSeparator.indexOf("0x09")>=0){
			fileSeparator = fileSeparator.replace("0x09",new String(new char[] {0x09}));
		}
		if(fileSeparator.indexOf("0x0A")>=0){
			fileSeparator = fileSeparator.replace("0x0A",new String(new char[] {0x0A}));
		}
		if(fileSeparator.indexOf("0x0B")>=0){
			fileSeparator = fileSeparator.replace("0x0B",new String(new char[] {0x0B}));
		}
		if(fileSeparator.indexOf("0x0C")>=0){
			fileSeparator = fileSeparator.replace("0x0C",new String(new char[] {0x0C}));
		}
		if(fileSeparator.indexOf("0x0D")>=0){
			fileSeparator = fileSeparator.replace("0x0D",new String(new char[] {0x0D}));
		}
		if(fileSeparator.indexOf("0x0E")>=0){
			fileSeparator = fileSeparator.replace("0x0E",new String(new char[] {0x0E}));
		}
		if(fileSeparator.indexOf("0x10")>=0){
			fileSeparator = fileSeparator.replace("0x10",new String(new char[] {0x10}));
		}
		if(fileSeparator.indexOf("0x11")>=0){
			fileSeparator = fileSeparator.replace("0x11",new String(new char[] {0x11}));
		}
		if(fileSeparator.indexOf("0x12")>=0){
			fileSeparator = fileSeparator.replace("0x12",new String(new char[] {0x12}));
		}
		if(fileSeparator.indexOf("0x13")>=0){
			fileSeparator = fileSeparator.replace("0x13",new String(new char[] {0x13}));
		}
		if(fileSeparator.indexOf("0x14")>=0){
			fileSeparator = fileSeparator.replace("0x14",new String(new char[] {0x14}));
		}
		if(fileSeparator.indexOf("0x15")>=0){
			fileSeparator = fileSeparator.replace("0x15",new String(new char[] {0x15}));
		}
		if(fileSeparator.indexOf("0x16")>=0){
			fileSeparator = fileSeparator.replace("0x16",new String(new char[] {0x16}));
		}
		if(fileSeparator.indexOf("0x17")>=0){
			fileSeparator = fileSeparator.replace("0x17",new String(new char[] {0x17}));
		}
		if(fileSeparator.indexOf("0x18")>=0){
			fileSeparator = fileSeparator.replace("0x18",new String(new char[] {0x18}));
		}
		if(fileSeparator.indexOf("0x19")>=0){
			fileSeparator = fileSeparator.replace("0x19",new String(new char[] {0x19}));
		}
		if(fileSeparator.indexOf("0x1A")>=0){
			fileSeparator = fileSeparator.replace("0x1A",new String(new char[] {0x1A}));
		}
		if(fileSeparator.indexOf("0x0F")>=0){
			fileSeparator = fileSeparator.replace("0x0F",new String(new char[] {0x0F}));
		}
		if(fileSeparator.indexOf("0x29")>=0){
			fileSeparator = fileSeparator.replace("0x29",new String(new char[] {0x29}));
		}
		if(fileSeparator.indexOf("0x27")>=0){
			fileSeparator = fileSeparator.replace("0x27",new String(new char[] {0x27}));
		}

		if(fileSeparator.indexOf("|")>=0){
			fileSeparator = fileSeparator.replace("|","\\|");
		}

		if(fileSeparator.indexOf("\\t")>=0){
			fileSeparator = fileSeparator.replace("\\t","\t");
		}

		if (fileSeparator.indexOf("0x", 0) >= 0)
		{
			fileSeparator = fileSeparator.replace("0x28", new String(new char[] { '\034' }));
			fileSeparator = fileSeparator.replace("0x27", new String(new char[] { '\033' }));
			fileSeparator = fileSeparator.replace("0x29", new String(new char[] { '\035' }));
			fileSeparator = fileSeparator.replace("0x30", new String(new char[] { '\036' }));
			return fileSeparator;
		}

		logger.info("分割符==:["+fileSeparator+"]");
		return fileSeparator;
	}


	/**
	 * 获取控制字符分隔符
	 * 特殊分割符处理[控制字符]
	 * @param fileSeparator
	 * @return
	 */
	public static String getControlCharacterFileSeparator(String fileSeparator){

		if(null==fileSeparator || fileSeparator.equals("")){
			return "";
		}

		//fileSeparator = fileSeparator;

	/*	if("0x01".equals(fileSeparator)){
			return new String(new char[] {0x01});
		}else if("0x02".equals(fileSeparator)){
			return new String(new char[] {0x02});
		}else if("0x03".equals(fileSeparator)){
			return new String(new char[] {0x03});
		}else if("0x04".equals(fileSeparator)){
			return new String(new char[] {0x04});
		}else if("0x05".equals(fileSeparator)){
			return new String(new char[] {0x05});
		}else if("0x06".equals(fileSeparator)){
			return new String(new char[] {0x06});
		}else if("0x07".equals(fileSeparator)){
			return new String(new char[] {0x07});
		}else if("0x08".equals(fileSeparator)){
			return new String(new char[] {0x08});
		}else if("0x09".equals(fileSeparator)){
			return new String(new char[] {0x09});
		}else if("0x0A".equals(fileSeparator)){
			return new String(new char[] {0x0A});
		}else if("0x0B".equals(fileSeparator)){
			return new String(new char[] {0x0B});
		}else if("0x0C".equals(fileSeparator)){
			return new String(new char[] {0x0C});
		}else if("0x0D".equals(fileSeparator)){
			return new String(new char[] {0x0D});
		}else if("0x0E".equals(fileSeparator)){
			return new String(new char[] {0x0E});
		}else if("0x10".equals(fileSeparator)){
			return new String(new char[] {0x10});
		}else if("0x11".equals(fileSeparator)){
			return new String(new char[] {0x11});
		}else if("0x12".equals(fileSeparator)){
			return new String(new char[] {0x12});
		}else if("0x13".equals(fileSeparator)){
			return new String(new char[] {0x13});
		}else if("0x14".equals(fileSeparator)){
			return new String(new char[] {0x14});
		}else if("0x15".equals(fileSeparator)){
			return new String(new char[] {0x15});
		}else if("0x16".equals(fileSeparator)){
			return new String(new char[] {0x16});
		}else if("0x17".equals(fileSeparator)){
			return new String(new char[] {0x17});
		}else if("0x18".equals(fileSeparator)){
			return new String(new char[] {0x18});
		}else if("0x19".equals(fileSeparator)){
			return new String(new char[] {0x19});
		}else if("0x1A".equals(fileSeparator)){
			return new String(new char[] {0x1A});
		}else if("0x0F".equals(fileSeparator)){
			return new String(new char[] {0x0F});
		}else if("0x29".equals(fileSeparator)){
			return new String(new char[] {29});
		}else if("0x27".equals(fileSeparator)){
			return new String(new char[] {27});
		}*/


		if(fileSeparator.indexOf("0x01")>=0){
			fileSeparator = fileSeparator.replace("0x01",new String(new char[] {0x01}));
		}
		if(fileSeparator.indexOf("0x02")>=0){
			fileSeparator = fileSeparator.replace("0x02",new String(new char[] {0x02}));
		}
		if(fileSeparator.indexOf("0x03")>=0){
			fileSeparator = fileSeparator.replace("0x03",new String(new char[] {0x03}));
		}
		//if("0x04".equals(fileSeparator)){
		if(fileSeparator.indexOf("0x04")>=0){
			fileSeparator = fileSeparator.replace("0x04",new String(new char[] {0x04}));
		}
		//if("0x05".equals(fileSeparator)){
		if(fileSeparator.indexOf("0x05")>=0){
			fileSeparator = fileSeparator.replace("0x05",new String(new char[] {0x05}));
		}
		if(fileSeparator.indexOf("0x06")>=0){
			fileSeparator = fileSeparator.replace("0x06",new String(new char[] {0x06}));
		}
		if(fileSeparator.indexOf("0x07")>=0){
			fileSeparator = fileSeparator.replace("0x07",new String(new char[] {0x07}));
		}
		if(fileSeparator.indexOf("0x08")>=0){
			fileSeparator = fileSeparator.replace("0x08",new String(new char[] {0x08}));
		}
		if(fileSeparator.indexOf("0x09")>=0){
			fileSeparator = fileSeparator.replace("0x09",new String(new char[] {0x09}));
		}
		if(fileSeparator.indexOf("0x0A")>=0){
			fileSeparator = fileSeparator.replace("0x0A",new String(new char[] {0x0A}));
		}
		if(fileSeparator.indexOf("0x0B")>=0){
			fileSeparator = fileSeparator.replace("0x0B",new String(new char[] {0x0B}));
		}
		if(fileSeparator.indexOf("0x0C")>=0){
			fileSeparator = fileSeparator.replace("0x0C",new String(new char[] {0x0C}));
		}
		if(fileSeparator.indexOf("0x0D")>=0){
			fileSeparator = fileSeparator.replace("0x0D",new String(new char[] {0x0D}));
		}
		if(fileSeparator.indexOf("0x0E")>=0){
			fileSeparator = fileSeparator.replace("0x0E",new String(new char[] {0x0E}));
		}
		if(fileSeparator.indexOf("0x10")>=0){
			fileSeparator = fileSeparator.replace("0x10",new String(new char[] {0x10}));
		}
		if(fileSeparator.indexOf("0x11")>=0){
			fileSeparator = fileSeparator.replace("0x11",new String(new char[] {0x11}));
		}
		if(fileSeparator.indexOf("0x12")>=0){
			fileSeparator = fileSeparator.replace("0x12",new String(new char[] {0x12}));
		}
		if(fileSeparator.indexOf("0x13")>=0){
			fileSeparator = fileSeparator.replace("0x13",new String(new char[] {0x13}));
		}
		if(fileSeparator.indexOf("0x14")>=0){
			fileSeparator = fileSeparator.replace("0x14",new String(new char[] {0x14}));
		}
		if(fileSeparator.indexOf("0x15")>=0){
			fileSeparator = fileSeparator.replace("0x15",new String(new char[] {0x15}));
		}
		if(fileSeparator.indexOf("0x16")>=0){
			fileSeparator = fileSeparator.replace("0x16",new String(new char[] {0x16}));
		}
		if(fileSeparator.indexOf("0x17")>=0){
			fileSeparator = fileSeparator.replace("0x17",new String(new char[] {0x17}));
		}
		if(fileSeparator.indexOf("0x18")>=0){
			fileSeparator = fileSeparator.replace("0x18",new String(new char[] {0x18}));
		}
		if(fileSeparator.indexOf("0x19")>=0){
			fileSeparator = fileSeparator.replace("0x19",new String(new char[] {0x19}));
		}
		if(fileSeparator.indexOf("0x1A")>=0){
			fileSeparator = fileSeparator.replace("0x1A",new String(new char[] {0x1A}));
		}
		if(fileSeparator.indexOf("0x0F")>=0){
			fileSeparator = fileSeparator.replace("0x0F",new String(new char[] {0x0F}));
		}
		if(fileSeparator.indexOf("0x29")>=0){
			fileSeparator = fileSeparator.replace("0x29",new String(new char[] {0x29}));
		}
		if(fileSeparator.indexOf("0x27")>=0){
			fileSeparator = fileSeparator.replace("0x27",new String(new char[] {0x27}));
		}

		if (fileSeparator.indexOf("0x", 0) >= 0)
		{
			fileSeparator = fileSeparator.replace("0x28", new String(new char[] { '\034' }));
			fileSeparator = fileSeparator.replace("0x27", new String(new char[] { '\033' }));
			fileSeparator = fileSeparator.replace("0x29", new String(new char[] { '\035' }));
			fileSeparator = fileSeparator.replace("0x30", new String(new char[] { '\036' }));
			return fileSeparator;
		}

		logger.info("分割符==:["+fileSeparator+"]");
		return fileSeparator;
	}


	/**
	 * 获取文件大小（M）
	 * @param filePath文件全路径
	 * @return
	 */
	public static long getFileSize(String filePath) {

		//字节B  /1024/1204  M
		File f= new File(filePath);
		if (f.exists() && f.isFile()){
			return f.length();///1024/1204;
		}else{
			return 0;
		}


	}

	/**判断文件是否存在,不存在则创建
	 * @param path
	 */
	public static void mkDir(String path){
		File file=new File(path);
		if(!file.exists()){
			file.mkdirs();
		}
	}

	/**判断文件是否存在,不存在则创建,存在删除再创建
	 * @param path
	 */
	public static void mkDirDel(String path){
		File file=new File(path);
		if(!file.exists()){
			file.mkdirs();
		}else{
			delDir(file);
			file.mkdirs();
		}
	}




	/**判断文件是否存在,不存在就创建
	 * @param file
	 * @throws IOException
	 */
	public static void mkFile(String filePath) throws IOException{
		File file=new File(filePath);
		if(!file.exists()){
			file.createNewFile();
		}
	}

	/**
	 * 通过目录获取文件们(固定长度文件)
	 * @param filePath 目录
	 * @param fileSuffix 文件后缀
	 * @return
	 */
	public static List<String> getfileNameListByPath_FL(String filePath,String fileSuffix){
		String str[] = batchImpData(filePath);

		List fileNameList = new ArrayList();

		if (null == str || str.length <= 0) {
			return null;
		}
		if(null!=fileSuffix && !fileSuffix.trim().equals("")){

			for (int i = 0; i < str.length; i++) {

				if(isFile(filePath+str[i])){
					if(str[i].indexOf(fileSuffix)>=(str[i].length()-1-fileSuffix.length())){
						logger.debug("str[i]>>"+str[i]);
						fileNameList.add(filePath+str[i]);
					}

				}

			}

			return fileNameList;
		}



		for (int i = 0; i < str.length; i++) {
			if(str[i].endsWith(".xlsx")||str[i].endsWith(".xls"))
				continue;
			if(isFile(filePath+str[i])){
				fileNameList.add(filePath+str[i]);
			}

		}


		return fileNameList;

	}

	/**
	 * 获取列名s(固定长度文件)
	 * @param filePath   文件路径
	 * @param fileSuffix 文件后缀
	 * @param strFileCharacter 文件字符集
	 * @param splitTag   分割符
	 * @return
	 * @throws Exception
	 */
	public static String getfileColsByPath_FL(String filePath,String strFileCharacter,String splitTag) throws Exception{

		Map<String,String> fristMap = null;
		StringBuffer cols = new StringBuffer();

		List<String> list = getListByFile(filePath, 10, strFileCharacter);
		int fieldCount = Integer.parseInt(list.get(9));
		list = getListByFile(filePath, 10+fieldCount, strFileCharacter);

		for(int i=0 ;i<fieldCount ;i++){
			String colName = list.get(10 + i) + "";
			cols.append(colName.trim()).append(splitTag);
		}


		if(null !=cols && cols.length()>=1){
			cols.setLength(cols.length()-1);
		}

		return cols.toString();

	}
	/**
	 * 将传入的List不加密后写入文件
	 * @param rss
	 * @param writeFile
	 * @throws Exception
	 */
	public void enListAndWriteFileUnEncrypt(List rss,String writeFile){
		try{
			Iterator it = rss.iterator();
			StringBuffer theText = new StringBuffer("");
			String its = "";
			File wFile = new File(writeFile);
			if(!wFile.exists()){
				wFile.createNewFile();
			}
			PrintWriter pr = new PrintWriter(new FileOutputStream(wFile,true),true);
			int i = 1;
			while(it.hasNext()){
				its = (String)it.next();
				theText.append(its).append("#||#");
				if(i==count){
					//内容加密
//	         		String zuStr =ZipStrUtil.gzip(theText.toString());
					//写入指定文件
					pr.write(theText.toString()+"\r\n"+"$zyhr$"+"\r\n");
					theText.delete(0, theText.length());
					i=1;
				}else{
					++i;
				}
			}
			if(i>1){
//				 String zuStr =ZipStrUtil.gzip(theText.toString());
				pr.write(theText.toString()+"\r\n"+"$zyhr$");

			}
			pr.flush();
			pr.close();
		}catch(Exception e){
			e.printStackTrace();
		}
	}
	/**
	 * 读取文件，生成LIST（未加密）
	 * @param readFile
	 * @return
	 */
	public List deListAndReadFile(String readFile,String strFileCharacter)throws Exception{
		File fin = new File(readFile);
		List rss = new ArrayList();
//		try{
		FileInputStream fis = new FileInputStream(fin);
		BufferedReader in = new BufferedReader(new InputStreamReader(fis,strFileCharacter));
//			BufferedReader in = new BufferedReader(new InputStreamReader(fis));
		StringBuffer theText = new StringBuffer("");

		String temp;

		while ((temp = in.readLine()) != null){
			//结尾字符串
			if("$zyhr$".equals(temp)){
				//内容解密
//	            	String zuStr =ZipStrUtil.gunzip(theText.toString());
				String[] rssZu = (theText.toString()).split("\\#\\|\\|\\#");
				if(rssZu.length>0){
					for(int i=0;i<rssZu.length;i++){
						String rssZuS = (String)rssZu[i].toString();
						rss.add(rssZuS);
					}
				}
				theText.delete(0, theText.length());
			}else{
				theText.append(temp+"\n");
			}
		}
		in.close();
//		}catch(Exception e){
//			e.printStackTrace();
//		}
		return rss;
	}

	/**
	 * 根据路径和内容生成文件
	 * @param path
	 * @param data
	 */
	public static void saveFile(String path,String data){
		try {
			File file = new File(path);
			File director = new File(file.getParent());
			if(!director.exists()){
				director.mkdirs();
			}
			if(!file.exists()){
				file.createNewFile();
			}
			FileWriter fw = new FileWriter(file);
			BufferedWriter bw = new BufferedWriter(fw);
			bw.write(data);
			bw.flush();
			bw.close();
			fw.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public static String getFileContent(String string) {
		//File file = new File(string);
		BufferedReader reader = null;
		StringBuffer str = new StringBuffer();
		try {
		//	System.out.println("以行为单位读取文件内容，一次读一整行：");
			//reader = new BufferedReader(new FileReader(file));
			reader = new BufferedReader(new InputStreamReader(new FileInputStream(string),"UTF-8"));
			String tempString = null;
			int line = 1;
			// 一次读入一行，直到读入null为文件结束
			while ((tempString = reader.readLine()) != null) {
				// 显示行号
			//	System.out.println("line " + line + ": " + tempString);
				str.append(tempString);
				line++;
			}
			reader.close();
			return str.toString();
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			if (reader != null) {
				try {
					reader.close();
				} catch (IOException e1) {
				}
			}
		}
		return str.toString();
	}


	public static long getFileCount(String string) {
		//File file = new File(string);
		BufferedReader reader = null;
		StringBuffer str = new StringBuffer();
		try {
			//  System.out.println("以行为单位读取文件内容，一次读一整行：");
			//reader = new BufferedReader(new FileReader(file));
			reader = new BufferedReader(new InputStreamReader(new FileInputStream(string),"UTF-8"));
			String tempString = null;
			long line = 0;
			// 一次读入一行，直到读入null为文件结束
			while ((tempString = reader.readLine()) != null) {
				// 显示行号
				// System.out.println("line " + line + ": " + tempString);
				//  str.append(tempString);
				line++;
			}
			reader.close();
			return line;
		} catch (IOException e) {
			e.printStackTrace();
			return -1;
		} finally {
			if (reader != null) {
				try {
					reader.close();
				} catch (IOException e1) {
				}
			}
		}
	}



	public static String getSeparator(String speator){
		if("0x01".equals(speator)){
			return "coldel"+speator;
		}else if("0x02".equals(speator)){
			return "coldel"+speator;
		}else if("0x03".equals(speator)){
			return "coldel"+speator;
		}else if("0x04".equals(speator)){
			return "coldel"+speator;
		}else{
			return speator;
		}
	}


	/**
	 * 文件复制
	 * @param file1  源
	 * @param file2 目标
	 * @throws IOException
	 */
	public static void copyFile(String file1,String file2)throws IOException{
		FileInputStream fis=new FileInputStream(file1);
		FileOutputStream fos=new FileOutputStream(file2);
		int temp;
		while((temp=fis.read())!=-1){
			fos.write(temp);
		}
		fis.close();
		fos.close();
		logger.info("从"+file1+"到"+file2);
	}

	/**
	 * 文件名称修改
	 * @param file1  源
	 * @param file2 目标
	 */
	public static void cutRename(String file1,String file2)throws Exception{

		copyFile(file1, file2);//复制
		File f=new File(file1);
		f.delete();//删除源文件，达到重命名的目的
		logger.info("文件名称修改成功"+file2);
		logger.info(file1);
	}


	/**
	 * 删除文件
	 * @param file1
	 * @throws Exception
	 */
	public static void deleteFile(String file1)throws Exception{

		File csv_file = new File(file1);

		if(csv_file.exists()){//表内容存在
			logger.info(csv_file.getPath()+"存在!删除!");
			csv_file.delete();
		}

	}

	/*	 public  static void mkFile(String destFileName){

			  File file = new File(destFileName);

			  if(!file.exists()) {
		            //如果目标文件所在的目录不存在，则创建父目录
		            System.out.println("目标文件所在目录不存在，准备创建它！");
		            if(!file.mkdirs()) {
		                System.out.println("创建目标文件所在目录失败！");
		            }
		        }else{
		        	System.out.println(destFileName+"已经存在");

		        }
		 }
		*/

	/**
	 * 获取文件的大小
	 * @param filepath
	 * @return
	 */
	public static long getFileSizeByNIO(String filepath){
		FileChannel fc= null;
		long size = 0l;
		try {
			File f= new File(filepath);
			if (f.exists() && f.isFile()){
				FileInputStream fis= new FileInputStream(f);
				fc= fis.getChannel();
				size = fc.size();
				logger.info(filepath+"的大小为："+fc.size());
			}else{
				logger.info(filepath+"文件不存在！");
			}
		} catch (FileNotFoundException e) {
			logger.error(e);
		} catch (IOException e) {
			logger.error(e);
		} finally {
			if (null!=fc){
				try{
					fc.close();
				}catch(IOException e){
					logger.error(e);
				}
			}
		}
		return size;
	}

	/**
	 *
	 * @param str
	 * @param filePath
	 * @param shName
	 * @return
	 */
	public static boolean mkShFile(String str, String filePath, String shName) {
		Boolean bool = false;
		String filenameTemp = filePath + shName;// 文件路径+名称+文件类型
		File file = new File(filenameTemp);
		try {
			// 如果文件不存在，则创建新的文件
			if(!file.exists()){
				file.createNewFile();
				bool = true;
				System.out.println("success create file,the file is " + filenameTemp);
			}else{
				file.delete();
				file.createNewFile();
			}
			// 创建文件成功后，写入内容到文件里
			writeFileContent(filenameTemp, str);
		} catch (Exception e) {
			e.printStackTrace();
		}

		return bool;

	}

	/**
	 * 向文件中写入内容
	 *
	 * @param filepath
	 *            文件路径与名称
	 * @param newstr
	 *            写入的内容
	 * @return
	 * @throws IOException
	 */
	public static boolean writeFileContent(String filepath, String newstr)
			throws IOException {
		Boolean bool = false;
		String filein = newstr + "";// 新写入的行，换行
		String temp = "";
		FileInputStream fis = null;
		InputStreamReader isr = null;
		BufferedReader br = null;
		FileOutputStream fos = null;
		PrintWriter pw = null;
		try {
			File file = new File(filepath);// 文件路径(包括文件名称)
			// 将文件读入输入流
			fis = new FileInputStream(file);
			isr = new InputStreamReader(fis);
			br = new BufferedReader(isr);
			StringBuffer buffer = new StringBuffer();

			// 文件原有内容
			for (int i = 0; (temp = br.readLine()) != null; i++) {
				buffer.append(temp);
				// 行与行之间的分隔符 相当于“\n”
				//	buffer = buffer.append(System.getProperty("line.separator"));
			}
			buffer.append(filein);

			fos = new FileOutputStream(file);
			pw = new PrintWriter(fos);
			pw.write(buffer.toString().toCharArray());
			pw.flush();
			bool = true;
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		} finally {
			// 不要忘记关闭
			if (pw != null) {
				pw.close();
			}
			if (fos != null) {
				fos.close();
			}
			if (br != null) {
				br.close();
			}
			if (isr != null) {
				isr.close();
			}
			if (fis != null) {
				fis.close();
			}
		}
		return bool;
	}

	/**
	 * 写出脏数据
	 * @param dirtyDatas 脏数据
	 * @param fileName 带着路径的文件名称
	 */
	public static void writeDirtyData(List<String> dirtyDatas,String fileName){
		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(fileName,true);
			osw = new OutputStreamWriter(fos,"UTF-8");
			bw = new BufferedWriter(osw);
			for (String data : dirtyDatas) {
				bw.write(data);
				bw.newLine();
			}
			bw.flush();
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			try {
				if(null!= bw){
					bw.close();
					bw = null;
				}
				if(null != osw){
					osw.close();
					osw = null;
				}
				if(null != fos){
					fos.close();
					fos = null;
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}



	//新建文件
	public static void createNewFile(String path) {

		logger.info("创建文件成功：start："+path);
		path = path.replace("/","\\");
		try {
			String[] lists=path.split("\\.");
			int lastLength=lists[0].lastIndexOf("\\");
			//得到文件夹目录
			String dir=lists[0].substring(0, lastLength);
			//得到文件名称
			String fileName=lists[0].substring(lastLength);
			//得到路径e:\a\b之后,先创建文件夹

			dir = dir.replace("\\","/");

			if(CreateMultilayerFile(dir)==true)
			{
				path = path.replace("\\","/");
				File filePath = new File(path);
				if (!filePath.exists()) {
					filePath.createNewFile();
				}
			}
			logger.info("创建文件成功：end："+path);
		} catch (Exception e) {
			logger.error("新建文件操作出错: "+e.getMessage());
			e.printStackTrace();
		}

	}

	//创建文件夹--多层
	private static boolean CreateMultilayerFile(String dir)
	{
		try {
			File dirPath = new File(dir);
			if (!dirPath.exists()) {
				dirPath.mkdirs();
			}
		} catch (Exception e) {
			logger.error("创建多层目录操作出错: "+e.getMessage());
			e.printStackTrace();
			return false;
		}
		return true;
	}

	/**
	 *
	 * @param sourceFile 源文件
	 * @param targetFile 目标文件
	 * @throws IOException
	 */
	static void moveFile(String sourceFile,String targetFile) throws IOException{

		InputStream inputStream = null ;
		InputStream inputStreamArr = null;
		OutputStream oStream = null;
		try{
			File file = new File(targetFile);

			if (file.exists()) {
				logger.info(targetFile+"已经存在,无需创建!");
			}else{
				inputStream = new FileInputStream(new File(sourceFile));
				oStream = new FileOutputStream(targetFile);
				byte[] bytes = new byte[inputStream.available()];
				inputStream.read(bytes);
				oStream.write(bytes);
				oStream.flush();
			}
		}catch(IOException e){
			e.printStackTrace();
			logger.error(targetFile+"创建异常!"+e.getMessage());
			throw new IOException(e);
		}finally{
			if(null!= oStream ){
				oStream.close();
				oStream = null;
			}
			if(null!= inputStream ){
				inputStream.close();
				inputStream = null;
			}

		}

	}



	/**
	 * 获取文件数据
	 * @param filePath 文件路径
	 * @param strFileCharacter字符集
	 * @param splitTag分割符号
	 * @return
	 * @throws Exception
	 */
	public static List<Map<String,String>> getMapByFile(String filePath,String strFileCharacter
			,String splitTag)throws Exception{

		List<Map<String,String>> list_map = new ArrayList<Map<String,String>>();

		long fileFrontLength =1;
		InputStreamReader is =null;
		FileInputStream fi=null;
		LineNumberReader   bufReader =null;
		Map colsMap = new LinkedHashMap();
		try {
			fi = new FileInputStream(filePath);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);

			String sb = bufReader.readLine();

			int sbLength =0;

			String[] str = null;

			while (sb != null) {
				++sbLength;
				str = sb.split(splitTag,-1);
				if(null!=str && str.length>=1){
					for(int j=0;j<str.length;j++){
						colsMap.put("NAME"+(j+1), str[j]);
					}
				}
				sb = bufReader.readLine();

				list_map.add(colsMap);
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
			fi.close();
			is.close();
			bufReader.close();
			fi = null;
			is = null;
			bufReader = null;
		}

		return list_map;
	}


	public static boolean delDir(File dir){
		if (dir.isDirectory()){
			String[] children = dir.list();
			for (int i=0; i<children.length;i++) {
				boolean success = delDir(new File(dir, children[i]));
				if (!success)
					return false;
			}

		}
		if (dir.delete()){
			logger.info(dir.getAbsolutePath()+"目录已删除！！！");
			return true;
		}else {
			logger.info(dir.getAbsolutePath()+"目录删除失败！！！！！");
		}
		return false;
	}


	public static boolean delDir(String dir2){
		File dir = new File(dir2);
		if (dir.isDirectory()){
			String[] children = dir.list();
			for (int i=0; i<children.length;i++) {
				boolean success = delDir(new File(dir, children[i]));
				if (!success)
					return false;
			}

		}
		if (dir.delete()){
			logger.info(dir.getAbsolutePath()+"目录已删除！！！");
			return true;
		}else {
			logger.info(dir.getAbsolutePath()+"目录删除失败！！！！！");
		}
		return false;
	}


	/**
	 * 通过全路径文件名获取到文件名
	 *
	 * @param sourceFile
	 * @return
	 */
	public static String getFileNameByPath(String sourceFile) {
		// D:/FILE/09_file/zx/test1 - 副本.txt

		if (sourceFile.indexOf("/") >= 0) {
			sourceFile = sourceFile.substring(sourceFile.lastIndexOf("/") + 1, sourceFile.length());
		}
		return sourceFile;

	}

	public static boolean fileProcess(String scanTaskId, String inputPath, List<String> splitChars,
									  Integer compareLineCount,String charsetName) {
		FileParseEntityMapper fileParseEntityMapper = (FileParseEntityMapper) SpringUtil
				.getBean("fileParseEntityMapper");
		// String batchId = UUIDUtil.getUUID();
		Date now = new Date();
		// String batchName = new SimpleDateFormat("yyyy-MM-dd
		// HH:mm:ss").format(now)+"("+inputPath+")";
		File f = new File(inputPath);
		// 第一步，文件识别及解压
		Set<FileDiscernEntity> discernList = FileDiscernUtil.fileDiscern(f, null);
		// 去重
		Set<String> fileSet = new HashSet<String>();
		if (!CollectionUtils.isEmpty(discernList)) {
			for (FileDiscernEntity discern : discernList) {
				discern.setBatchId(scanTaskId);
				discern.setBatchName(inputPath);
				discern.setInputPath(inputPath);
				discern.setId(UUIDUtil.getUUID());
				FileParseEntity parseEntity = null;
				if (fileSet.add(discern.getFullPath())) {
					// 普通文本文件，则加入成功列表，进一步区分是否为格式化文件
					if (FileDiscernResult.NORMAL.getValue().equals(discern.getDiscernResult())) {
						parseEntity = FileParseUtil.fileParse(new File(discern.getFullPath()), splitChars,
								compareLineCount,charsetName);
					} else {
						// 其余文件，直接存储为不支持
						parseEntity = new FileParseEntity();
						parseEntity.setLength(
								new File(discern.getFullPath()) == null ? 0 : new File(discern.getFullPath()).length());
						parseEntity.setFullPath(discern.getFullPath());
						parseEntity.setFileType(FileProcessConstants.FileTypeNonSupport);// 设置文件格式为不支持
						parseEntity.setParseResult(FileProcessConstants.ParseResultRandom);// 解析结果记录为非格式化文件
					}
				}
				if (parseEntity == null) {
					continue;
				} else {
					parseEntity.setId(UUIDUtil.getUUID());
					parseEntity.setBatchId(scanTaskId);
					parseEntity.setBatchName(inputPath);
					// parseEntity.setAttribute1(inputPath);//用attribute1存储源输入路径
					fileParseEntityMapper.insert(parseEntity);// 保存解析结果到数据库
					// fileDiscernEntityMapper.insert(discern);//将识别结果保存到数据库,识别结果不再入库 modify
					// 20190418
				}

			}
		}
		// storeAllNotRegularityFile(batchId, "d:/newtarget", null);
		return true;

	}


	/**
	 * 获取分隔符 特殊分割符处理[控制字符]
	 *
	 * @param fileSeparator
	 * @return
	 */
	public static String getTargetFileSeparator(String fileSeparator) {

		if (null == fileSeparator || fileSeparator.equals("")) {
			return "";
		}

		// fileSeparator = fileSeparator;

		if ("0x00".equals(fileSeparator)) {
			return new String(new char[] { 0x00 });
		} else if ("0x01".equals(fileSeparator)) {
			return new String(new char[] { 0x01 });
		} else if ("0x02".equals(fileSeparator)) {
			return new String(new char[] { 0x02 });
		} else if ("0x03".equals(fileSeparator)) {
			return new String(new char[] { 0x03 });
		} else if ("0x04".equals(fileSeparator)) {
			return new String(new char[] { 0x04 });
		} else if ("0x05".equals(fileSeparator)) {
			return new String(new char[] { 0x05 });
		} else if ("0x06".equals(fileSeparator)) {
			return new String(new char[] { 0x06 });
		} else if ("0x07".equals(fileSeparator)) {
			return new String(new char[] { 0x07 });
		} else if ("0x08".equals(fileSeparator)) {
			return new String(new char[] { 0x08 });
		} else if ("0x09".equals(fileSeparator)) {
			return new String(new char[] { 0x09 });
		} else if ("0x0A".equals(fileSeparator)) {
			return new String(new char[] { 0x0A });
		} else if ("0x0B".equals(fileSeparator)) {
			return new String(new char[] { 0x0B });
		} else if ("0x0C".equals(fileSeparator)) {
			return new String(new char[] { 0x0C });
		} else if ("0x0D".equals(fileSeparator)) {
			return new String(new char[] { 0x0D });
		} else if ("0x0E".equals(fileSeparator)) {
			return new String(new char[] { 0x0E });
		} else if ("0x10".equals(fileSeparator)) {
			return new String(new char[] { 0x10 });
		} else if ("0x11".equals(fileSeparator)) {
			return new String(new char[] { 0x11 });
		} else if ("0x12".equals(fileSeparator)) {
			return new String(new char[] { 0x12 });
		} else if ("0x13".equals(fileSeparator)) {
			return new String(new char[] { 0x13 });
		} else if ("0x14".equals(fileSeparator)) {
			return new String(new char[] { 0x14 });
		} else if ("0x15".equals(fileSeparator)) {
			return new String(new char[] { 0x15 });
		} else if ("0x16".equals(fileSeparator)) {
			return new String(new char[] { 0x16 });
		} else if ("0x17".equals(fileSeparator)) {
			return new String(new char[] { 0x17 });
		} else if ("0x18".equals(fileSeparator)) {
			return new String(new char[] { 0x18 });
		} else if ("0x19".equals(fileSeparator)) {
			return new String(new char[] { 0x19 });
		} else if ("0x1A".equals(fileSeparator)) {
			return new String(new char[] { 0x1A });
		} else if ("0x0F".equals(fileSeparator)) {
			return new String(new char[] { 0x0F });
		} else if (fileSeparator.indexOf("0x", 0) >= 0) {

			// return (new String(new char[] {0x28})+new String(new char[] {0x29}));

			fileSeparator = fileSeparator.replace("0x28", new String(new char[] { 28 }));
			fileSeparator = fileSeparator.replace("0x27", new String(new char[] { 27 }));
			fileSeparator = fileSeparator.replace("0x29", new String(new char[] { 29 }));
			fileSeparator = fileSeparator.replace("0x30", new String(new char[] { 30 }));
			return fileSeparator;
		}

		logger.info("分割符==:[" + fileSeparator + "]");
		return fileSeparator;
	}



	/**
	 * 获取列名s
	 *
	 * @param filePath         文件路径
	 * @param fileHeader       文件头文件 Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSuffix       文件后缀
	 * @param strFileCharacter 文件字符集
	 * @param splitTag         分割符
	 * @return
	 * @throws Exception
	 */
	public static String getfileColsByPath(String filePath, String fileHeader, String fileSuffix,
										   String strFileCharacter, String splitTag, String splitStr) throws Exception {

		Map<String, String> fristMap = null;
		StringBuffer cols = new StringBuffer();

		if (fileHeader.equalsIgnoreCase("Y")) {// Y:有头文件

			fristMap = getFristMapByFile(filePath + ".header", strFileCharacter, splitTag);

		} else {
			fristMap = getFristMapByFile(filePath, strFileCharacter, splitTag);

		}

		// splitTag = splitTag.replace("\\|","|");

		if (fileHeader.equalsIgnoreCase("T")||fileHeader.equalsIgnoreCase("C")) {// T无头文件无列名

			for (Map.Entry<String, String> entry : fristMap.entrySet()) {

				// logger.info(">>>entry.getKey()>>>"+entry.getKey());

				cols.append(entry.getKey()).append(splitStr);

			}
		} else {
			for (Map.Entry<String, String> entry : fristMap.entrySet()) {

				cols.append(entry.getValue()).append(splitStr);

			}
		}

		if (null != cols && cols.length() >= 1 && splitStr != null) {
			cols.setLength(cols.length() - splitStr.length());
		}

		return cols.toString();

	}

	public static Map<String,String> getTarScanFiles(ScanTask scanTask,SourceTargetDef  sourceTargetDef,String filePath,String fileHeader,String fileSuffix) throws Exception {
		//文件分隔符
		Map<String,String> fileNameMap=new LinkedHashMap<String,String>();
		// 压缩文件从表中获取需要脱敏的文件
		List<String> splitChars=new ArrayList<String>();

		FileParseEntityMapper  fileParseEntityMapper= (FileParseEntityMapper)SpringUtil.getBean("fileParseEntityMapper");

		DictionaryMapper dictionaryMapper=(DictionaryMapper)SpringUtil.getBean("dictionaryMapper");
		// 19414c8f9e064aeb98c8aaed18e6bee8 为文件分隔符id
		List<Dictionary> dictionarys=dictionaryMapper.getEnabledPageByParentId("19414c8f9e064aeb98c8aaed18e6bee8");
		for(Dictionary dictionary:dictionarys) {
			splitChars.add(dictionary.getCode());
		}

		// 删除数据库解压记录
		fileParseEntityMapper.deleteByBathId(scanTask.getScanTaskId());
		// 解压、识别格式化文件
		FileUtils.fileProcess(scanTask.getScanTaskId(),filePath, splitChars, scanTask.getScanNumber(),sourceTargetDef.getFileCharset());
		HashMap<String, Object> paramMap=new  HashMap<String, Object> ();
		//0:格式化文件 1： 非格式化文件
		paramMap.put("parseResult", "0");
		paramMap.put("batchId", scanTask.getScanTaskId());
		List<FileParseEntity>   fileEntitys=fileParseEntityMapper.queryFileParseEntityByCondition(paramMap);
		for(FileParseEntity fileEntity:fileEntitys) {
			fileNameMap.put(fileEntity.getFullPath(),fileEntity.getSplitChar());
		}
		return  fileNameMap;
	}




	/**
	 * /user/tmp/asdf.tgz
	 * 转换成
	 * /user/tmp/asdf/asdf.tgz
	 * @param filePath
	 * @return
	 */
	public static String getDirectoryByFilePath(String filePath,String suffix){

		///root/yuw/sftp_s/S-999000_0402//BILING2/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
		int lastIndexOf = filePath.lastIndexOf("/");
		int suffixLength = suffix.length();
		String file1Name = filePath.substring(lastIndexOf+1,filePath.length());
		return filePath.substring(0,filePath.length()-suffixLength)+"/"+file1Name;
	}

	/**
	 * /BILING2/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
	 * 转换成
	 * /BILING2/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
	 * @param filePath
	 * @return
	 */
	public static String getDirectoryByFilePath2(String filePath,String suffix){

		///root/yuw/sftp_s/S-999000_0402//BILING2/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
		int lastIndexOf = filePath.lastIndexOf("/");
		//int suffixLength = suffix.length();

		String file1Name = filePath.substring(lastIndexOf+1,filePath.length());

		int suffixPlace = file1Name.indexOf(".");

		int suffixLength = file1Name.substring(suffixPlace,file1Name.length()).length();

		return filePath.substring(0,filePath.length()-suffixLength)+"/"+file1Name;
	}


	/**
	 * 	/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT/LAAGENT_ADD_4.del
	 /S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT
	 * @param filePath
	 * @param suffix
	 * @return
	 */
	public static String getLastDirectoryByFilePath(String filePath,String suffix){

		//	String filePath = "/root/yuw/sftp_s/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT/LAAGENT_ADD_4.del";

		int lastIndexLength = filePath.lastIndexOf("/");

		return filePath.substring(0,lastIndexLength);


	}
	/**
	 * 	/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT/LAAGENT_ADD_4.del
	 /S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz
	 * @param filePath
	 * @param suffix
	 * @return
	 */
	public static String getLast2DirectoryByFilePath(String filePath,String suffix){


		int lastIndexLength = filePath.lastIndexOf("/");

		int lastIndexLength2 = filePath.lastIndexOf("/", lastIndexLength-1);

		return filePath.substring(0,lastIndexLength2);
	}
	/**
	 * 	/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT/LAAGENT_ADD_4.del
	 /S-999000//NFCP/ADD/20200311/file_add/LAAGENT
	 * @param filePath
	 * @param suffix
	 * @return
	 */
	public static String getLast3DirectoryByFilePath(String filePath,String suffix){


		int lastIndexLength = filePath.lastIndexOf("/");

		int lastIndexLength2 = filePath.lastIndexOf("/", lastIndexLength-1);

		int lastIndexLength3 = filePath.lastIndexOf("/", lastIndexLength2-1);

		return filePath.substring(0,lastIndexLength3);
	}


	/**
	 * 	/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT/LAAGENT_ADD_4.del
	 /S-999000//NFCP/ADD/20200311/file_add
	 * @param filePath
	 * @param suffix
	 * @return
	 */
	public static String getLast4DirectoryByFilePath(String filePath,String suffix){

		int lastIndexLength = filePath.lastIndexOf("/");

		int lastIndexLength2 = filePath.lastIndexOf("/", lastIndexLength-1);

		int lastIndexLength3 = filePath.lastIndexOf("/", lastIndexLength2-1);
		int lastIndexLength4 = filePath.lastIndexOf("/", lastIndexLength3-1);

		return filePath.substring(0,lastIndexLength4);
	}


	/**
	 * 	/S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT/LAAGENT_ADD_4.del
	 /S-999000//NFCP/ADD/20200311/
	 * @param filePath
	 * @param suffix
	 * @return
	 */
	public static String getLast5DirectoryByFilePath(String filePath,String suffix){

		int lastIndexLength = filePath.lastIndexOf("/");

		int lastIndexLength2 = filePath.lastIndexOf("/", lastIndexLength-1);

		int lastIndexLength3 = filePath.lastIndexOf("/", lastIndexLength2-1);
		int lastIndexLength4 = filePath.lastIndexOf("/", lastIndexLength3-1);

		int lastIndexLength5 = filePath.lastIndexOf("/", lastIndexLength4-1);

		return filePath.substring(0,lastIndexLength5);
	}

	/**
	 * /S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT/LAAGENT_ADD_4.del
	 * LAAGENT.tar.gz
	 * @param targetFilePath
	 * @return
	 */
	public static String getTarGz(String targetFilePath){

		String tarGz = getLast2DirectoryByFilePath(targetFilePath,"");
		int tagGzLastIndexOfLength = tarGz.lastIndexOf("/");

		return tarGz.substring(tagGzLastIndexOfLength+1,tarGz.length());
	}

	/**
	 * /S-999000//NFCP/ADD/20200311/file_add/LAAGENT/LAAGENT.tar.gz/LAAGENT/LAAGENT_ADD_4.del
	 * LAAGENT
	 * @param targetFilePath
	 * @return
	 */
	public String getTarGzName(String targetFilePath){

		String tarGz =getTarGz(targetFilePath);

		int indexOfLength = tarGz.indexOf(".");

		return tarGz.substring(0,indexOfLength);
	}

	/**
	 * root/yuw/sftp_t/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz
	 * DBHTXX_DZYXX.tgz
	 * @param targetFilePath
	 * @return
	 */
	public static String getTarGzName2(String targetFilePath){

		int tagGzLastIndexOfLength = targetFilePath.lastIndexOf("/");


		return targetFilePath.substring(tagGzLastIndexOfLength+1,targetFilePath.length());
	}

	/**
	 * /root/yuw/sftp_s/S-999000_0402//BILING2/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
	 * IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
	 * @param targetFilePath
	 * @return
	 */
	public static String getLastName(String targetFilePath){

		int tagGzLastIndexOfLength = targetFilePath.lastIndexOf("/");


		return targetFilePath.substring(tagGzLastIndexOfLength+1,targetFilePath.length());
	}

	/**
	 * 获取文件后缀
	 * @param fileNamePath
	 * @return
	 */
	public static String fileSuffix(String fileNamePath){

		int lastPointLength = fileNamePath.lastIndexOf(".");

		//System.out.println(lastPointLength);

		if(lastPointLength>=0){

			String newFile = fileNamePath.substring(0,lastPointLength);

			int lastPointLength2 = newFile.lastIndexOf(".");

			if(lastPointLength2>=0){

				String suffixName = fileNamePath.substring(lastPointLength2,fileNamePath.length());

				if(suffixName.indexOf("/")>=0){
					return fileNamePath.substring(lastPointLength,fileNamePath.length());
				}else{
					return suffixName;
				}

			}else{
				return fileNamePath.substring(lastPointLength,fileNamePath.length());
			}

		}else{
			return "";
		}
	}

	public static String getEndDir(String dir){

		if(dir.endsWith("\\/")){
			String[] dirs = dir.split("\\/");

			return dir.split("\\/")[dirs.length-1];
		}else{
			String[] dirs = dir.split("\\/");

			return dir.split("\\/")[dirs.length-1];
		}



	}
	/**
	 * @param args
	 * @throws Exception
	 */
	public static void main(String[] args) throws Exception{
		String dir = "/test/app/test1";

		System.out.println(getEndDir(dir));

		/*String meta = "F:\\svndemo\\上线\\2024\\0109\\meta.txt";
		String sql = "F:\\svndemo\\上线\\2024\\0109\\sql.txt";
		File fin = new File(meta);
		File fin1 = new File(sql);
		List rss = new ArrayList();
//		try{
		FileInputStream fis = new FileInputStream(fin);
		BufferedReader in = new BufferedReader(new InputStreamReader(fis,"UTF-8"));
//			BufferedReader in = new BufferedReader(new InputStreamReader(fis));

		FileInputStream fis1 = new FileInputStream(fin1);
		BufferedReader in1 = new BufferedReader(new InputStreamReader(fis1,"GBK"));
//			BufferedReader in = new BufferedReader(new InputStreamReader(fis));

		StringBuffer theText = new StringBuffer("");

		String temp;
		Map<String,String> map = new HashMap<String,String>();

		while ((temp = in.readLine()) != null){
			String aa = temp.split("\\:",-1)[3];
			String aa1 = temp.split("\\:",-1)[2];
		//	System.out.println(aa1);//"CRD","version_id"
			String syscode = aa1.replace("\"","").replace("version_id","").replace(",","");
			String bb = aa.replace("\"","").replace("},","");
			map.put(syscode,bb);
			System.out.println(bb+"|"+syscode);
		}

		while ((temp = in1.readLine()) != null){
			//System.out.println(temp);
			for(Map.Entry<String,String> entry:map.entrySet()){
				String key = entry.getKey();
				String value = entry.getValue();
				if(temp.indexOf(value)>=0){
					System.out.println("delete  from t_push_systemlist_tmp where system_code='"+key+"' and version_id='"+value+"';");
					System.out.println(temp);
				}

			}

		}*/
	}



	public static List<String> getColStr(File tableFile, String fileHeader, String fileSeparator, String strFileCharacter,String fileSuffix) {
		fileSeparator = new String(new char[] {0x01});
		InputStreamReader is =null;
		FileInputStream fi=null;
		LineNumberReader bufReader =null;
		List<String> cols=new ArrayList<String>();
		try {
			String tempString = null;
			fi = new FileInputStream(tableFile);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);
			while((tempString = bufReader.readLine()) != null){
				//logger.info("fileSeparator=:"+fileSeparator.replace("\r","").replace("\n","")+"|tempString=:"+tempString);
				System.out.println("fileSeparator=:"+fileSeparator.replace("\r","").replace("\n","")+"|tempString=:"+tempString);
				//	String[] fields = tempString.split("\\"+fileSeparator,-1);
				String[] fields = tempString.split(fileSeparator,-1);
				for (int i= 0;i<fields.length;i++) {
					System.out.println("NAME_"+i);
					cols.add("NAME_"+i);
				}
				break;
			}
		} catch (Exception e) {
			e.printStackTrace();
			cols = null;
		}finally{
			try {
				if(null!=is){
					is.close();
				}
				if(null!=fi){
					fi.close();
				}
				if(null != bufReader){
					bufReader.close();
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		return cols;
	}




	/**
	 * /root/yuw/sftp_s/S-999000_0402/ODS/ALL/20200101/IBS_PB_CSTINF_20130807_ALL.tar
	 * 转
	 * /root/yuw/sftp_s/S-999000_0402/ODS/ALL/20200101/IBS_PB_CSTINF_20130807_ALL
	 * @param filePath
	 * @param suffix
	 * @return
	 */
	public static String getDirectoryMoveSuffixByFilePath(String filePath,String suffix){

		///root/yuw/sftp_s/S-999000_0402//BILING2/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
		int lastIndexOf = filePath.lastIndexOf("/");
		int suffixLength = suffix.length();
		return filePath.substring(0,filePath.length()-suffixLength);
	}

	/**
	 * 获取exp load 特殊分割符处理[控制字符]
	 *
	 * @param fileSeparator
	 * @return
	 */
	public static String getExpLoadFileSeparator(String fileSeparator) {

		if (null == fileSeparator || fileSeparator.equals("")) {
			return "";
		}

		// fileSeparator = fileSeparator;

		if (fileSeparator.indexOf("0x00")>=0) {

			fileSeparator = fileSeparator.replace("0x00", new String(new char[] { 0x00 }));
		}
		if (fileSeparator.indexOf("0x01")>=0) {
			fileSeparator = fileSeparator.replace("0x01", new String(new char[] { 0x01 }));
		}
		if (fileSeparator.indexOf("0x02")>=0) {
			fileSeparator = fileSeparator.replace("0x02", new String(new char[] { 0x02 }));
		}
		if (fileSeparator.indexOf("0x03")>=0) {
			fileSeparator = fileSeparator.replace("0x03", new String(new char[] { 0x03 }));
		}
		if (fileSeparator.indexOf("0x04")>=0) {
			fileSeparator = fileSeparator.replace("0x04", new String(new char[] { 0x04 }));
		}
		if (fileSeparator.indexOf("0x05")>=0) {
			fileSeparator = fileSeparator.replace("0x05", new String(new char[] { 0x05 }));
		}
		if (fileSeparator.indexOf("0x06")>=0) {
			fileSeparator = fileSeparator.replace("0x06", new String(new char[] { 0x06 }));
		}
		if (fileSeparator.indexOf("0x07")>=0) {
			fileSeparator = fileSeparator.replace("0x07", new String(new char[] { 0x07 }));
		}
		if (fileSeparator.indexOf("0x08")>=0) {
			fileSeparator = fileSeparator.replace("0x08", new String(new char[] { 0x08 }));
		}
		if (fileSeparator.indexOf("0x09")>=0) {
			fileSeparator = fileSeparator.replace("0x09", new String(new char[] { 0x09 }));
		}
		if (fileSeparator.indexOf("0x0A")>=0) {
			fileSeparator = fileSeparator.replace("0x0A", new String(new char[] { 0x0A }));
		}
		if (fileSeparator.indexOf("0x0B")>=0) {
			fileSeparator = fileSeparator.replace("0x0B", new String(new char[] { 0x0B }));
		}
		if (fileSeparator.indexOf("0x0C")>=0) {
			fileSeparator = fileSeparator.replace("0x0C", new String(new char[] { 0x0C }));
		}
		if (fileSeparator.indexOf("0x0D")>=0) {
			fileSeparator = fileSeparator.replace("0x0D", new String(new char[] { 0x0D }));
		}
		if (fileSeparator.indexOf("0x0E")>=0) {
			fileSeparator = fileSeparator.replace("0x0E", new String(new char[] { 0x0E }));
		}
		if (fileSeparator.indexOf("0x10")>=0) {
			fileSeparator = fileSeparator.replace("0x10", new String(new char[] { 0x10 }));
		}
		if (fileSeparator.indexOf("0x11")>=0) {
			fileSeparator = fileSeparator.replace("0x11", new String(new char[] { 0x11 }));
		}
		if (fileSeparator.indexOf("0x12")>=0) {
			fileSeparator = fileSeparator.replace("0x12", new String(new char[] { 0x12 }));
		}
		if (fileSeparator.indexOf("0x13")>=0) {
			fileSeparator = fileSeparator.replace("0x13", new String(new char[] { 0x13 }));
		}
		if (fileSeparator.indexOf("0x14")>=0) {
			fileSeparator = fileSeparator.replace("0x14", new String(new char[] { 0x14 }));
		}
		if (fileSeparator.indexOf("0x15")>=0) {
			fileSeparator = fileSeparator.replace("0x15", new String(new char[] { 0x15 }));
		}
		if (fileSeparator.indexOf("0x16")>=0) {
			fileSeparator = fileSeparator.replace("0x16", new String(new char[] { 0x16 }));
		}
		if (fileSeparator.indexOf("0x17")>=0) {
			fileSeparator = fileSeparator.replace("0x17", new String(new char[] { 0x17 }));
		}
		if (fileSeparator.indexOf("0x18")>=0) {
			fileSeparator = fileSeparator.replace("0x18", new String(new char[] { 0x18 }));
		}
		if (fileSeparator.indexOf("0x19")>=0) {
			fileSeparator = fileSeparator.replace("0x19", new String(new char[] { 0x19 }));
		}
		if (fileSeparator.indexOf("0x1A")>=0) {
			fileSeparator = fileSeparator.replace("0x1A", new String(new char[] { 0x1A }));
		}
		if (fileSeparator.indexOf("0x0F")>=0) {
			fileSeparator = fileSeparator.replace("0x0F", new String(new char[] { 0x0F }));
		}
		if (fileSeparator.indexOf("0x", 0) >= 0) {

			// return (new String(new char[] {0x28})+new String(new char[] {0x29}));

			fileSeparator = fileSeparator.replace("0x28", new String(new char[] { 28 }));
			fileSeparator = fileSeparator.replace("0x27", new String(new char[] { 27 }));
			fileSeparator = fileSeparator.replace("0x29", new String(new char[] { 29 }));
			fileSeparator = fileSeparator.replace("0x30", new String(new char[] { 30 }));
		}

		if (fileSeparator.indexOf("|") >= 0) {
			fileSeparator = fileSeparator.replace("|", "\\|");
		}
		if (fileSeparator.indexOf("*") >= 0) {
			fileSeparator = fileSeparator.replace("*", "\\*");
		}
		if (fileSeparator.indexOf("(") >= 0) {
			fileSeparator = fileSeparator.replace("(", "\\(");
		}
		if (fileSeparator.indexOf("[") >= 0) {
			fileSeparator = fileSeparator.replace("[", "\\[");
		}
		if (fileSeparator.indexOf("{") >= 0) {
			fileSeparator = fileSeparator.replace("{", "\\{");
		}
		if (fileSeparator.indexOf("/") >= 0) {
			fileSeparator = fileSeparator.replace("/", "\\/");
		}
		if (fileSeparator.indexOf("^") >= 0) {
			fileSeparator = fileSeparator.replace("^", "\\^");
		}
		if (fileSeparator.indexOf("-") >= 0) {
			fileSeparator = fileSeparator.replace("-", "\\-");
		}
		if (fileSeparator.indexOf("$") >= 0) {
			fileSeparator = fileSeparator.replace("$", "\\$");
		}
		if (fileSeparator.indexOf("¦") >= 0) {
			fileSeparator = fileSeparator.replace("¦", "\\¦");
		}
		if (fileSeparator.indexOf("}") >= 0) {
			fileSeparator = fileSeparator.replace("}", "\\}");
		}
		if (fileSeparator.indexOf("]") >= 0) {
			fileSeparator = fileSeparator.replace("]", "\\]");
		}
		if (fileSeparator.indexOf(")") >= 0) {
			fileSeparator = fileSeparator.replace(")", "\\)");
		}
		if (fileSeparator.indexOf("?") >= 0) {
			fileSeparator = fileSeparator.replace("?", "\\?");
		}
		if (fileSeparator.indexOf("+") >= 0) {
			fileSeparator = fileSeparator.replace("+", "\\+");
		}
		if (fileSeparator.indexOf(".") >= 0) {
			fileSeparator = fileSeparator.replace(".", "\\.");
		}

		// return fileSeparator;
		//
		logger.info("分割符==:[" + fileSeparator + "]");
		return fileSeparator;
	}
	/**
	 * path 转 			MultipartFile
	 * @param path
	 * @return
	 */
	public static MultipartFile getMultipartFile(String path){

		File file = new File(path);
		FileInputStream input = null;
		try {
			input = new FileInputStream(file);
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		try {
			MultipartFile multipartFile = new MockMultipartFile(file.getName(),input);
			return multipartFile;
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		return null;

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
	public static String getSJHfileColsByPath(String filePath,String fileHeader,String fileSuffix,String strFileCharacter,String splitTag) throws Exception{
		Map<String,String> fristMap = null;
		StringBuffer cols = new StringBuffer();
		if(fileHeader.equalsIgnoreCase("Y")){//Y:有头文件
			fristMap = getFristMapByFile(filePath+".header",strFileCharacter,splitTag);
		}else{
			fristMap = getFristMapByFile(filePath,strFileCharacter,splitTag);
		}
		splitTag = splitTag.replace("\\|","|");
		if(fileHeader.equalsIgnoreCase("T")){//T无头文件无列名
			for (Map.Entry<String,String> entry : fristMap.entrySet()) {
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
	}

}
