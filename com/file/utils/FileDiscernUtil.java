package com.file.utils;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.zhhr.entity.FileDiscernEntity;

public class FileDiscernUtil {
	
	/**
	 * 文件处理
	 * @param f 
	 * @param results
	 * @return
	 */
	public static Set<FileDiscernEntity> fileDiscern(File f,Set<FileDiscernEntity> results){
		if(f.exists()) {//只有给定的文件存在，才继续往下处理			
			if(results==null) {
				results = new HashSet<FileDiscernEntity>();
			}
			if(f.isDirectory()) {//如果是目录，则遍历并递归处理
				File[] files = f.listFiles();
				if(files!=null && files.length>0) {
					for(File tmp:files) {
						fileDiscern(tmp, results);
					}
				}
			}else {//如果是单个的文件
				FileDiscernEntity entity = new FileDiscernEntity();
				entity.setFullPath(f.getAbsolutePath());
				FileType fileType = getFileType(f);
				if(FileType.SUPPORT_COMPRESSED.getValue().equals(fileType.getValue())) {//可支持的压缩文件，则解压
					FileDecompressUtil decompressUtil = FileDecompressUtilFactory.getInstance(f);
					decompressUtil.decompress(f, results);
				}else if(FileType.NONSUPPORT.getValue().equals(fileType.getValue())) {//不支持的文件
					entity.setDiscernResult(FileDiscernResult.NONSUPPORT.getValue());
					entity.setMemo("不支持的问题件");
					results.add(entity);
				}else {//不是可支持的压缩文件，也不是不支持的文件，则都认为是可直接解析的文本文件
					entity.setDiscernResult(FileDiscernResult.NORMAL.getValue());
					results.add(entity);
				}
				
			}
		}
		return results;
	}
		
	/**
	 * 获取文件类型
	 * @param f
	 * @return
	 */
	private static FileType getFileType(File f) {
		String fileName = f.getName().toLowerCase();
		//第一步：先看看是否在不支持的文件列表中
		for(String suffix:FileProcessConstants.NonSupportFiles) {
			if(fileName.endsWith(suffix)) {
				return FileType.NONSUPPORT;
			}
		}
		//第二步：看看是否为支持的压缩文件
		for(String suffix:FileProcessConstants.SupportCompressFiles) {//
			if(fileName.endsWith(suffix)) {
				return FileType.SUPPORT_COMPRESSED;
			}
		}
		//第三步：上述都不满足，则标识为可直接解析的文本文件
		return FileType.NORMAL_TXT;
	}

	
	
}
