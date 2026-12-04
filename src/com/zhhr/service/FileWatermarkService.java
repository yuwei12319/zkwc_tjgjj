package com.zhhr.service;

import java.io.File;
import java.util.List;

import com.zhhr.entity.WatermarkFileAttr;


public interface FileWatermarkService {

	public void playWatermark(File file,String fileType,String userId);
	
	public boolean isPlayWatermark(String scanPath);
	
	public List<WatermarkFileAttr>  getWatermarkFile(  String startFileCreationDate,String endFileCreationDate,String fileName,String fileCreationDate,String fileLastmodified,String fileLength, String fileDept) ;
}
