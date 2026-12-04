package com.file.utils;

import java.util.Arrays;
import java.util.List;

public class FileProcessConstants {
	
	/**支持的压缩文件列表**/
	public static final List<String> SupportCompressFiles = Arrays.asList(".zip",".tar",".tar.gz");	
	/**不支持的文件列表**/
	public static final List<String> NonSupportFiles = Arrays.asList(".7z",".rar",".tar.xz");	
	/**Excel文件列表**/
	public static List<String> ExcelFiles = Arrays.asList("xlsx","xls");
	/**excel文件类型**/
	public final static String FileTypeExcel = "0";//excel文件类型
	/**普通文本文件**/
	public final static String FileTypeNormalTxt="1";//普通文本文件
	/**不支持的文件，例如解压失败的，或者本身就不支持的7z、exe等格式**/
	public final static String FileTypeNonSupport = "2";//不支持的文件，例如解压失败的，或者本身就不支持的7z、exe等格式
	/**有规则的、格式化文件**/
	public final static String ParseResultRegularity = "0";//有规则的、格式化文件
	/**无规则的，非格式化文件**/
	public final static String ParseResultRandom="1";//无规则的，非格式化文件
	/**默认比较行数**/
	public final static Integer DefaultCompareLineCount = 5;//默认比较行数
	/**需要转义的字符**/
	public final static List<String> MustEscapeChars = Arrays.asList("|","*",".","+");

}
