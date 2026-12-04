package com.zhhr.service;

import java.util.List;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.FileParseEntity;

/**
 * 文件处理Service
 * @author Administrator
 *
 */
public interface FileProcessService {
	
	/**
	 * 文件处理，处理步骤如下：
	 * 	1：遍历给定路径下的所有文件，找出所有可处理的普通文本文件、可支持的压缩文件（并自动解压）、不支持的文件等
	 * 	2：对以上所有可直接处理的普通文本文件、解压后的文件做解析处理，识别出是否为格式化文件，为下一步脱敏做数据整理
	 * @param inputPath 待处理路径
	 * @param splitChars 分隔符
	 * @param compareLineCount 要比较的行数
	 * @return 任务ID
	 */
	public String fileProcess(String inputPath,List<String> splitChars, Integer compareLineCount);
	

	/**
	 * 查询文件解析结果
	 * @param parseResult 0：格式化文件 1：非格式化文件 空串：查询全部
	 * @param splitChar 分隔符
	 * @return
	 */
	List<FileParseEntity> queryFileParseEntity(String batchId ,String parseResult,String splitChar);
	
	/**
	 * 依据批次ID获取解析结果
	 * @param batchId
	 * @return
	 */
	List<FileParseEntity> queryFileParseEntityByBatchId(String batchId);
	
	
	/**
	 * 依据批次id将所有非格式化文件保存到指定目录
	 * @param batchId
	 * @param targetPath	目标路径
	 * @param prefix	路径前缀	(这个其实不需要)
	 */
	void storeAllNotRegularityFile(String batchId,String targetPath, String prefix);

	
	
}
