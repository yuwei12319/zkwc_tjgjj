package com.file.utils;

/**
 * 文件识别结果
 * @author Administrator
 *
 */
public enum FileDiscernResult {
	
	NORMAL("1"),//直接支持的普通文件
	DECOMPRESSION_SUCCESS("2"),//解压成功
	DECOMPRESSION_FAILURE("3"),//解压失败
	NONSUPPORT("4");//不支持的文件
	
	
	
	private String value;
	public String getValue() {
		return value;
	}
	
	private FileDiscernResult(String value) {
		this.value=value;
	}

}
