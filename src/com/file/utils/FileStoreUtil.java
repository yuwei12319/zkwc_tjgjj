package com.file.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import org.apache.log4j.Logger;

/**
 * 文件存储工具类
 * @author Administrator
 *
 */
public class FileStoreUtil {
	

	public static Logger logger = Logger.getLogger(FileStoreUtil.class);
	
	public static void storeSuccessFile(String storePath,String prefix,String path, InputStream in) {
		storeFile(storePath, prefix, "succ", path, in);
	}
	
	/**
	 * 文件保存
	 * @param storePath 目标路径
	 * @param prefix 前缀
	 * @param suffix 后缀
	 * @param path 源文件路径
	 * @param in 文件输入流
	 */
	public static void storeFile(String storePath,String prefix,String suffix, String path, InputStream in) {
		storePath = storePath.endsWith(File.separator) ? storePath : storePath + File.separator;
		prefix = prefix.startsWith(File.separator)?prefix.substring(1):prefix;
		prefix = prefix.endsWith(File.separator)?prefix.substring(0, prefix.length()-1):prefix;
		prefix = prefix+"."+suffix + File.separator;
		path = path.startsWith(File.separator)?path.substring(1):path;
		String fullPath = storePath+prefix+path;
		if(!new File(fullPath).exists()) {
			new File(fullPath).getParentFile().mkdirs();
		}
		logger.info("fullPath = " + fullPath);
		OutputStream output = null;    
		try {
			output = new FileOutputStream(fullPath);        
			byte[] buf = new byte[1024];        
			int bytesRead;        
			while ((bytesRead = in.read(buf)) != -1) {
			    output.write(buf, 0, bytesRead);
			}
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	public static void main(String[] args) {		
		testStoreSuccessFile();
	}
	
	private static void testStoreSuccessFile() {
		String storePath = "d:/target";
		String prefix = "\\doc\\";
		String path = "abc/c/d/aa.txt";
		try {
			storeSuccessFile(storePath, prefix, path, new FileInputStream(new File("d:/doc/文本1.txt")));
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}
	}
	
	
}
