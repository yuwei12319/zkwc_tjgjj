package com.file.importtodb.hive_xh.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import com.core.utils.FileUtils;



public class XhHiveFileUtils {
	
	private static Logger logger = Logger.getLogger(XhHiveFileUtils.class);  
	
	/**
	 * 通过目录获取文件
	 * @param filePath 目录
	 * @param fileHeader Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSuffix 文件后缀
	 * @return
	 * 
	 * 跳过了 .header .sql 文件
	 */
	public static List<String> getfilePartitionNameListByPath(String filePath,String fileHeader,String fileSuffix){
		//String pathString = "H:\\file\\";
		//获取路径下的所有文件名
		String str[] = FileUtils.batchImpData(filePath);
		if (null == str || str.length <= 0) {
			return null;
		}
		LinkedList<File> FileDirectoryList = new LinkedList<File>();
		List<String> fileNameList = new ArrayList<String>();
		File file = new File(filePath);
		if(file.exists()) {
			File[] files = file.listFiles();
			for(File file2 : files) {
				if (file2.isDirectory()) {
					FileDirectoryList.add(file2);
				}else if(file2.isFile()){
					 String tempfileName = file.getPath();
					 if(tempfileName.endsWith(".crc")){
                     	//跳过.crc校验文件
                     	continue;
                     }	 
                     if(tempfileName.endsWith(".header")){
                     	//跳过.crc校验文件
                     	continue;
                     }
                     if(tempfileName.endsWith(".sql")){
                     	//跳过.crc校验文件
                     	continue;
                     }
                     /*if(tempfileName.endsWith(".orc")){
                      	//跳过.crc校验文件
                      	continue;
                      }*/
					fileNameList.add(file2.getPath());
					
				}
			}
			File temp_file;
			 while (!FileDirectoryList.isEmpty()) {
				 temp_file = FileDirectoryList.removeFirst();
	             files = temp_file.listFiles();
	                for (File file2 : files) {
	                   if (file2.isDirectory()) {
	                        FileDirectoryList.add(file2);
	                    }else if(file2.isFile()){
	                    	String tempfileName = file.getPath();
	   					 if(tempfileName.endsWith(".crc")){
	                        	//跳过.crc校验文件
	                        	continue;
	                        }	 
	                        if(tempfileName.endsWith(".header")){
	                        	//跳过.crc校验文件
	                        	continue;
	                        }
	                        if(tempfileName.endsWith(".sql")){
	                        	//跳过.crc校验文件
	                        	continue;
	                        }
	                        /*if(tempfileName.endsWith(".orc")){
	                         	//跳过.crc校验文件
	                         	continue;
	                         }*/
	   					   fileNameList.add(file2.getPath());
	    				}
	                }
			 }
		}
		return fileNameList;
	}
	
	/**
	 * 通过目录获取文件
	 * @param filePath 目录(配置的原始目录==source_filesPath)
	 * @param fileHeader Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSuffix 文件后缀
	 * @return
	 */
	public static List<String> getScanfilePartitionNameListByPath(String filePaths,String fileHeader,String fileSuffix){
		//String pathString = "H:\\file\\";
		
		//获取路径下的所有文件名
		String str[] = FileUtils.batchImpData(filePaths);
		if (null == str || str.length <= 0) {
			return null;
		}
		
		LinkedList<File> FileDirectoryList = new LinkedList<File>();
		List<String> fileNameList = new ArrayList<String>();
		File file = new File(filePaths);
		if(file.exists()) {
			File[] files = file.listFiles();
			for(File file2 : files) {
				if (file2.isDirectory()) {
					FileDirectoryList.add(file2);
				}else if(file2.isFile()){
					if(!StringUtils.contains(file.getPath(), ".header")||!StringUtils.contains(file.getPath(), ".SQL")||!StringUtils.contains(file.getPath(), ".sql")) {
						if(file2.length()>0) {
							fileNameList.add(file2.getPath());
						}
					}
				}
			}
			File temp_file;
			 while (!FileDirectoryList.isEmpty()) {
				 temp_file = FileDirectoryList.removeFirst();
	             files = temp_file.listFiles();
	                for (File file2 : files) {
	                   if (file2.isDirectory()) {
	                        FileDirectoryList.add(file2);
	                    }else if(file2.isFile()){
	    					if(!StringUtils.contains(file.getPath(), ".header")||!StringUtils.contains(file.getPath(), ".SQL")||!StringUtils.contains(file.getPath(), ".sql")) {
	    						if(file2.length()>0) {
	    							fileNameList.add(file2.getPath());
	    						}
	    					}
	    				}
	                }
			 }
		}
		
		String sourceFilesPath = filePaths;
		
		// 表 Map  表：分区Map
		Map<String, Map<String, String>> tableMap = new HashMap<String, Map<String, String>>();

		// 文件路径 list
		for (int i = 0; i < fileNameList.size(); i++) {
			String filePath = (String) fileNameList.get(i);// 文件全路径
			String fileTableName = ""; // 文件表名
			/*if ("".equals(fileTableOwner)) {
				// 库名
				fileTableOwner = StringUtils.substringBetween(filePath,source_filesPath, File.separator);
			}
			if (fileTableOwner == null || "".equals(fileTableOwner)) {
				continue;
			}*/
			// 文件 表名
			fileTableName = StringUtils.substringBetween(filePath,sourceFilesPath, "/");
			if (fileTableName == null || "".equals(fileTableName)) {
				continue;
			}
			String tablePath = sourceFilesPath + fileTableName+ "/";
			// 分区1/分区2/文件名  或者 文件名  
			String beleftString = StringUtils.substringAfter(filePath, tablePath);
			String tablePartitionName = null;
			int splitIndexNumber =  StringUtils.indexOfAny(beleftString, "/");
			if(splitIndexNumber>0) {
				// 分区名
				tablePartitionName = StringUtils.substringBeforeLast(beleftString, "/");
			}
			
			//表名未存入tableMap
			if (tableMap.get(fileTableName) == null) {
				Map<String, String> tmpPartitionMap1 = new HashMap<String, String>();
				// 是分区表
				if (tablePartitionName != null&& !"".equals(tablePartitionName)) {
					tmpPartitionMap1.put(tablePartitionName, tablePath+tablePartitionName+"/");
				}
				tableMap.put(fileTableName, tmpPartitionMap1);
			} else {
				Map<String, String> tmpPartitionMap2 = tableMap.get(fileTableName);
				// 是分区表
				if (tablePartitionName != null&& !"".equals(tablePartitionName)) {
					if(tmpPartitionMap2.get(tablePartitionName)==null) {
						tmpPartitionMap2.put(tablePartitionName, tablePath+tablePartitionName+"/");
						tableMap.put(fileTableName, tmpPartitionMap2);
					}		
				}
			}
		}
		
		return fileNameList;
	}
	
	
	/**
	 * 通过目录获取文件
	 * @param filePath 目录(配置的原始目录==source_filesPath)
	 * @param fileHeader Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSuffix 文件后缀
	 * @return
	 */
	public static Map<String,Map<String,String>> getScanfilePartitionNameMapByPath(String filePaths,String fileHeader,String fileSuffix){
		//String pathString = "H:\\file\\";
		
		//获取路径下的所有文件名
		String str[] = FileUtils.batchImpData(filePaths);
		if (null == str || str.length <= 0) {
			return null;
		}
		
		LinkedList<File> FileDirectoryList = new LinkedList<File>();
		List<String> fileNameList = new ArrayList<String>();
		File file = new File(filePaths);
		if(file.exists()) {
			File[] files = file.listFiles();
			for(File file2 : files) {
				if (file2.isDirectory()) {
					FileDirectoryList.add(file2);
				}else if(file2.isFile()){
					if(!StringUtils.contains(file.getPath(), ".header")||!StringUtils.contains(file.getPath(), ".SQL")||!StringUtils.contains(file.getPath(), ".sql")) {
						if(file2.length()>0) {
							fileNameList.add(file2.getPath());
						}
					}
				}
			}
			File temp_file;
			 while (!FileDirectoryList.isEmpty()) {
				 temp_file = FileDirectoryList.removeFirst();
	             files = temp_file.listFiles();
	                for (File file2 : files) {
	                   if (file2.isDirectory()) {
	                        FileDirectoryList.add(file2);
	                    }else if(file2.isFile()){
	    					if(!StringUtils.contains(file.getPath(), ".header")||!StringUtils.contains(file.getPath(), ".SQL")||!StringUtils.contains(file.getPath(), ".sql")) {
	    						if(file2.length()>0) {
	    							fileNameList.add(file2.getPath());
	    						}
	    					}
	    				}
	                }
			 }
		}
		
		String sourceFilesPath = filePaths;
		
		// 表 Map  表：分区Map
		Map<String, Map<String, String>> tableMap = new HashMap<String, Map<String, String>>();

		// 文件路径 list
		for (int i = 0; i < fileNameList.size(); i++) {
			String filePath = (String) fileNameList.get(i);// 文件全路径
			String fileTableName = ""; // 文件表名
			/*if ("".equals(fileTableOwner)) {
				// 库名
				fileTableOwner = StringUtils.substringBetween(filePath,source_filesPath, File.separator);
			}
			if (fileTableOwner == null || "".equals(fileTableOwner)) {
				continue;
			}*/
			// 文件 表名
			fileTableName = StringUtils.substringBetween(filePath,sourceFilesPath, "/");
			if (fileTableName == null || "".equals(fileTableName)) {
				continue;
			}
			String tablePath = sourceFilesPath + fileTableName+ "/";
			// 分区1/分区2/文件名  或者 文件名  
			String beleftString = StringUtils.substringAfter(filePath, tablePath);
			String tablePartitionName = null;
			int splitIndexNumber =  StringUtils.indexOfAny(beleftString, "/");
			if(splitIndexNumber>0) {
				// 分区名
				tablePartitionName = StringUtils.substringBeforeLast(beleftString, "/");
			}
			
			//表名未存入tableMap
			if (tableMap.get(fileTableName) == null) {
				Map<String, String> tmpPartitionMap1 = new HashMap<String, String>();
				// 是分区表
				if (tablePartitionName != null&& !"".equals(tablePartitionName)) {
					tmpPartitionMap1.put(tablePartitionName, tablePath+tablePartitionName+"/");
				}
				tableMap.put(fileTableName, tmpPartitionMap1);
			} else {
				Map<String, String> tmpPartitionMap2 = tableMap.get(fileTableName);
				// 是分区表
				if (tablePartitionName != null&& !"".equals(tablePartitionName)) {
					if(tmpPartitionMap2.get(tablePartitionName)==null) {
						tmpPartitionMap2.put(tablePartitionName, tablePath+tablePartitionName+"/");
						tableMap.put(fileTableName, tmpPartitionMap2);
					}		
				}
			}
		}			
		return tableMap;
	}
	
	public static List<Map> getListMapByFile(String tableName,String tableFilePath,String partitionPath,boolean isPartitionTableFile,long fileFrontLength,String strFileCharacter
			,String splitTag,String fileHeader,String fileSuffix
			)throws Exception{
			
		InputStreamReader is =null;
		FileInputStream fi=null;
		LineNumberReader   bufReader =null;
		List fileList = new ArrayList();
		List<String> fileNameList = null;
		String filePath = tableFilePath;
		
		//是否是分区表的文件
		if(isPartitionTableFile) {
			filePath = partitionPath;	
		}
		fileNameList =readDirectory(filePath);
		//目录下的文件名
		String fileName ="";
		for(int i=0;i<fileNameList.size();i++) {
			fileName = fileNameList.get(i);
			if(!"".equals(fileName)) {
				break;
			}
		}
		String fileNamePath = filePath+fileName;
		
		try {
			
			fi = new FileInputStream(fileNamePath);
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);
			  
			String sb = bufReader.readLine();		
		    
			int sbLength =0;
		      
		    String[] str = null;
			Map colsMap = null;
			  
			  //fileHeader  是否有头文件    Y:有头文件，N无头文件有列名，T无头文件无列名
			  
			if(fileHeader.equals("Y")){// Y:有头文件
				Map colMap = FileUtils.getFristMapByFile(tableFilePath+tableName+".header",strFileCharacter,splitTag);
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
				// N:无头文件有列名
				  Map colMap = FileUtils.getFristMapByFile(fileNamePath,strFileCharacter,splitTag);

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
			  }else if(fileHeader.equals("T")){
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
	 * hive 库到文件  获取目录下的数据文件名称
	 * @param dirPath
	 * @return
	 */
	public static List<String> readDirectory(String dirPath) {
		List<String> list = new ArrayList<String>();

		File file = new File(dirPath);
		if (file.isDirectory()) {
			String[] filelist = file.list();
			for (int i = 0; i < filelist.length; i++) {
				String fileName = filelist[i].toString();
				File readfile = new File(dirPath + "/" + fileName);
				if (fileName.indexOf(".crc") != -1) {
					// 跳过.crc校验文件
					continue;
				}
				if (fileName.indexOf(".execl") != -1) {
					// 跳过.crc校验文件
					continue;
				}
				if (fileName.indexOf(".header") != -1) {
					// 跳过.crc校验文件
					continue;
				}
				if (fileName.toLowerCase().indexOf(".sql") != -1) {
					// 跳过.crc校验文件
					continue;
				}
				if (!readfile.isDirectory()) {
					if(readfile.length()>0){
						list.add(fileName);
					}
				}
			}
		}
		return list;
	}

	
}
