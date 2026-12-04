package com.file.utils;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.springframework.util.StringUtils;

import com.zhhr.entity.FileParseEntity;

/**
 * 文件解析工具类
 * @author Administrator
 *
 */
public class FileParseUtil2 {
	
	private static List<String> excelFiles = Arrays.asList("xlsx","xls");
	
	private final static String FileTypeExcel = "0";//excel文件
	private final static String FileTypeNormalTxt="1";//普通文本文件
	private final static String ParseResultRegularity = "0";//有规则的、格式化文件
	private final static String ParseResultRandom="1";//无规则的，非格式化文件
	private final static Integer DefaultCompareLineCount = 5;//默认比较行数
	
	/**
	 * 文件解析，判断一个文件是否为格式化文件,返回空，则代表文件不存在或是目录
	 * @param f
	 * @param splitChars
	 * @param compareLineCount
	 * @return
	 */
	public static FileParseEntity fileParse(File f,List<String> splitChars,Integer compareLineCount){
		FileParseEntity entity = new FileParseEntity();
		entity.setFullPath(f.getAbsolutePath());
		if(!f.exists() || f.isDirectory()) {
			return null;
		}
		long size = f.length();//获取文件大小
		if(compareLineCount==null || compareLineCount<1) {
			compareLineCount = DefaultCompareLineCount;
		}
		try {			
			if(isExcelFile(f)) {//excel文件的处理方式是判断
				entity.setFileType(FileTypeExcel);
				entity.setParseResult(ParseResultRegularity);//excel文件，默认就认为是格式化文件
				return entity;
			}else {
				entity.setFileType(FileTypeNormalTxt);
				long lineNum = FileReaderUtil.getNormalTxtTotalLine(f);
				if(lineNum>=compareLineCount) {
					String splitChar = null;
					int splitArrLength = 0;
					for(int i=1;i<=compareLineCount;i++) {
						String lineContent = FileReaderUtil.readNormalTxtFile(f,i);
						if(!StringUtils.isEmpty(lineContent)) {
							if(i==1) {//第一行，先确定分隔符及第一行分割后的信息段数
								for(String tmpSplitChar:splitChars) {
									String arr[] = lineContent.split(tmpSplitChar);
									if(arr.length>1) {//只有分割后至少有两段及以上才认为是格式化文件
										splitArrLength = arr.length;
										splitChar = tmpSplitChar;
										break;
									}
								}
								if(splitChar==null) {//如果
									//失败，不能被所有分割符分割
									entity.setParseResult(ParseResultRandom);
									entity.setMemo("第1行不能被给定的分隔符分割成两个及以上信息段");
									return entity;
								}
							}else {//第二行起，先判断分隔符是否为空，如果为空，则代表不是格式化文件
								//每一行分割后的段落数和第一行的不一致，则认为不是格式化文件
								if(lineContent.split(splitChar).length!=splitArrLength) {
									entity.setParseResult(ParseResultRandom);
									entity.setMemo("第"+i+"行分割后长度与第一行不一致");
									return entity;
								}
							}							
						}else {
							entity.setParseResult(ParseResultRandom);
							entity.setMemo("第"+i+"行内容为空");
							return entity;
						}
					}
					//比较完指定行数，没有问题，则表示是格式化文件
					entity.setSplitChar(splitChar);
					entity.setParseResult(ParseResultRegularity);
					return entity;
				}else {//失败,行数不够5行
					entity.setParseResult(ParseResultRandom);
					entity.setMemo("文件内容行数少于指定行数："+compareLineCount);
					return entity;
				}
			}
		} catch (IOException e) {
			entity.setParseResult(ParseResultRandom);
			entity.setMemo("文件读取异常:"+e.getMessage());
			return entity;
		}
	}
	
	
	/**
	 * 判断给定文件是否为Excel文件
	 * @param f
	 * @return
	 */
	private static boolean isExcelFile(File f) {
		boolean flag = false;
		String fileName = f.getName().toLowerCase();
		for(String suffix:excelFiles) {
			if(fileName.endsWith(suffix)) {
				flag = true;
				break;
			}
		}		
		return flag;
	}

}
