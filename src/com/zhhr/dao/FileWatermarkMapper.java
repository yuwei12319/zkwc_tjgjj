package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;


import com.zhhr.entity.WatermarkFileAttr;


public interface FileWatermarkMapper {
	public	 int insertWatermarkFileAttrs(List<WatermarkFileAttr> fileAttrs);
	
	public	 int getCountByScanPath(String scanPath);
	
	public List<WatermarkFileAttr>  getWatermarkFile( 
			@Param("startFileCreationDate") String startFileCreationDate,@Param("endFileCreationDate")String endFileCreationDate,
			@Param("fileName")String fileName,@Param("fileCreationDate")String fileCreationDate,
			@Param("fileLastmodified")String fileLastmodified,@Param("fileLength")String fileLength, @Param("fileDept")String fileDept) ;
}
