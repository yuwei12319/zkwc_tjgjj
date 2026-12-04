package com.file.utils;

/**
 * 文件类型
 * @author Administrator
 *
 */
public enum FileType {
	
	NORMAL_TXT("1"),//普通文本文件
	SUPPORT_COMPRESSED("2"),//支持的压缩文件
	NONSUPPORT("3");//不支持的文件
	
	private String value;
	
	private FileType(String value) {
		this.value = value;
	}

	public String getValue() {
		return value;
	}

}
