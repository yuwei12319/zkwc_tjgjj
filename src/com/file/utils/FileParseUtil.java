package com.file.utils;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.utils.FileUtils;
import com.zhhr.entity.FileParseEntity;

/**
 * 文件解析工具类
 * @author Administrator
 *
 */
public class FileParseUtil {
	
	private static Logger logger = Logger.getLogger(FileParseUtil.class);

	
	/**
	 * 文件解析，判断一个文件是否为格式化文件,返回空，则代表文件不存在或是目录
	 * @param f
	 * @param splitChars
	 * @param compareLineCount
	 * @return
	 */
	public static FileParseEntity fileParse(File f,List<String> splitChars,Integer compareLineCount,String charsetName){
		FileParseEntity entity = new FileParseEntity();
		entity.setFullPath(f.getAbsolutePath());
		if(!f.exists() || f.isDirectory()) {
			return null;
		}
		entity.setLength(f.length());//获取文件大小
		if(compareLineCount==null || compareLineCount<1) {
			compareLineCount = FileProcessConstants.DefaultCompareLineCount;
		}
		try {			
			if(isExcelFile(f)) {//excel文件的处理方式是判断
				entity.setFileType(FileProcessConstants.FileTypeExcel);
				entity.setParseResult(FileProcessConstants.ParseResultRegularity);//excel文件，默认就认为是格式化文件
				return entity;
			}else {				
				entity.setFileType(FileProcessConstants.FileTypeNormalTxt);
				List<String> contentList = FileReaderUtil.getNormalTxtContent(f, compareLineCount,charsetName);
				long lineNum = contentList==null?0:contentList.size();
				if(lineNum==0) {//文件行数为0，则返回错误
					entity.setParseResult(FileProcessConstants.ParseResultRandom);
					entity.setMemo("文件内容为空。");
					return entity;
				}
				if(lineNum<compareLineCount) {//如果文件行数少于指定比较行数，则只比较现有行数
					compareLineCount = (int)lineNum;
				}
				int maxLength = 0;
				String splitChar = null;
				for(String tmpSplitChar:splitChars) {
					int firstLineLength = 0;
					String currSplitChar = null;
					for(int i=1;i<=compareLineCount;i++) {
						String lineContent = contentList.get(i-1);
						 //tmpSplitChar=FileProcessConstants.MustEscapeChars.contains(tmpSplitChar)?("\\"+tmpSplitChar):tmpSplitChar;
						String arr[] = lineContent.split( FileUtils.getFileSeparator(tmpSplitChar),-1);
						logger.info(f.getAbsolutePath()+"  分隔符=["+tmpSplitChar + "] length=" + arr.length+" 行号="+i);						
						if(i==1) {//如果是第一行,则记录被分割后的分段数		
							firstLineLength = arr.length;		
							if(firstLineLength<2) {
								break;
							}
							currSplitChar = tmpSplitChar;
						}else {
							if(arr.length!=firstLineLength) {//后续任何一行分割后的段落数不等于第一行则跳出本次循环
								currSplitChar = null;
								break;
							}
						}						
					}
					if(currSplitChar!=null && firstLineLength>maxLength) {
						maxLength = firstLineLength;
						splitChar = currSplitChar;
					}
				}
				if(splitChar!=null) {
					//比较完指定行数，没有问题，则表示是格式化文件
					entity.setSplitChar(splitChar);
					entity.setParseResult(FileProcessConstants.ParseResultRegularity);
					return entity;
				}else {
					//比较完指定行数，没有问题，则表示是格式化文件
					entity.setSplitChar(splitChar);
					entity.setParseResult(FileProcessConstants.ParseResultRandom);
					return entity;
				}
				
				
			/*	if(lineNum>=compareLineCount) {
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
					
				}else {//失败,行数不够5行
					entity.setParseResult(ParseResultRandom);
					entity.setMemo("文件内容行数少于指定行数："+compareLineCount);
					return entity;
				}*/
			}
		} catch (IOException e) {
			entity.setParseResult(FileProcessConstants.ParseResultRandom);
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
		for(String suffix:FileProcessConstants.ExcelFiles) {
			if(fileName.endsWith(suffix)) {
				flag = true;
				break;
			}
		}		
		return flag;
	}
	
	public static void main(String[] args) {
		//System.out.println(new Gson().toJson(fileParse(new File("d:\\test\\2018_tar\\son\\SON_非格式化文件_1.txt"), Arrays.asList(",","|","$","#","&"), FileProcessConstants.DefaultCompareLineCount)));
		
	}

}
