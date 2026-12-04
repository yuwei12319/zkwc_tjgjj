package com.zhhr.service.imp;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.FileWatermarkMapper;
import com.zhhr.entity.WatermarkFileAttr;
import com.zhhr.service.FileWatermarkService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;

@Service("fileWatermarkService")
public class FileWatermarkServiceImpl implements FileWatermarkService {
	@Resource
	private FileWatermarkMapper fileWatermarkMapper;

	@Override
	public void playWatermark(File file, String fileType,String userId) {
		// 递归遍历文件夹 获取文件夹的属性 存放到数据库中
		List<WatermarkFileAttr> fileAttrs = new ArrayList<WatermarkFileAttr>();
		String scanPath=file.getAbsolutePath();
		setFileAttributes(file, fileAttrs, fileType,scanPath,userId);
		fileWatermarkMapper.insertWatermarkFileAttrs(fileAttrs);
		// 递归遍历文件夹提取文件前100行记录到新的文件里
		//打水印后文件生成的路径
		String filePath=ParamUtil.getParamValue("WATERMASK_FILE_PATH");
		//打水印后生成文件的后缀名
		String prefixName=ParamUtil.getParamValue("WATERMASK_FILE_PREFIXNAME");
		//打水印后生成文件的前缀名
		String suffixName=ParamUtil.getParamValue("WATERMASK_FILE_SUFFIXNAME");
		//打水印后生成文件的前N行。默认是100行
		int fileNum=Integer.parseInt(ParamUtil.getParamValue("WATERMASK_FILE_NUM"));
		recursiveWriteFile(file,fileType,filePath,prefixName,suffixName,fileNum,file.getPath().length());
	}
   /**
    *  递归获取文件属性
    * @param file
    * @return
    */
	private void setFileAttributes(File file,List<WatermarkFileAttr> fileAttrs,String fileType,String scanPath,String userId) {
		File[] files = file.listFiles();
		for (File fs : files) {
			if (fs.isDirectory()) {
				setFileAttributes(fs,fileAttrs,fileType,scanPath,userId);
			} else {
				if (fs.getName().endsWith(fileType)) {
					WatermarkFileAttr fileAttr = setWatermarkFileAttrVO(fs,scanPath,userId);
					fileAttrs.add(fileAttr);
				}
			}
		}
	}
    /***
     *  递归写文件
     * @param file
     */
	private void recursiveWriteFile(File file,String fileType,String filePath,String prefixName,String suffixName,int fileNum,int scanPathlength) {
		File[] files = file.listFiles();
		for (File fs : files) {
			if (fs.isDirectory()) {
				recursiveWriteFile(fs,fileType,filePath,prefixName,suffixName,fileNum,scanPathlength);
			} else {
				//txt 文件
				if (fs.getName().endsWith(fileType)) {
					String watermaskPath=filePath+fs.getParent().substring(scanPathlength);
					File watermaskFile=new File(watermaskPath);
					 if(!watermaskFile.exists()){
						 watermaskFile.mkdirs();
					 }
					String watermaskPathName=watermaskPath+File.separator+fs.getName().substring(0, fs.getName().lastIndexOf("."))+prefixName+"."+suffixName;
					writeFile(fs.getAbsolutePath(), watermaskPathName,fileNum);
				}
			}
		}

	}
 /***
  *  文件属性写到VO中
  * @param file
  * @return
  */
	private WatermarkFileAttr setWatermarkFileAttrVO(File file,String scanPath,String userId) {
		WatermarkFileAttr fileAttr = new WatermarkFileAttr();
		fileAttr.setId(UUIDUtil.getUUID());
		fileAttr.setScanPath(scanPath);
		//文件所属部门 这个属性从配置文件里取。待定
		fileAttr.setFileDept(null);
		fileAttr.setFileName(file.getName());
		fileAttr.setFilePath(file.getParent());
		fileAttr.setFileCanread(file.canRead() ? "是" : "否");
		fileAttr.setFileCanwrite(file.canWrite() ? "是" : "否");
		fileAttr.setFileIshidden(file.isHidden() ? "是" : "否");
		fileAttr.setFileCreationDate(getCreateTime(file.getAbsolutePath()));
		fileAttr.setFileLastmodified(new Date(file.lastModified()));
		fileAttr.setFileLength(file.length());
		fileAttr.setCreatedBy(userId);
		fileAttr.setCreationDate(new Date());
		return fileAttr;
	}
/***
 *  获取文件创建时间
 * @param fullFileName
 * @return
 */
	private  Date getCreateTime(String fullFileName){  
		   Path path=Paths.get(fullFileName);    
		   BasicFileAttributeView basicview=Files.getFileAttributeView(path, BasicFileAttributeView.class,LinkOption.NOFOLLOW_LINKS );  
		   BasicFileAttributes attr;  
		   try {  
		       attr = basicview.readAttributes();  
		       Date createDate = new Date(attr.creationTime().toMillis());  
		       return createDate;  
		   } catch (Exception e) {  
		      e.printStackTrace();  
		   }  
		  Calendar cal = Calendar.getInstance();  
		  cal.set(1970, 0, 1, 0, 0, 0);  
		  return cal.getTime();  
		} 
	/***
	 * 写文件前N行
	 * 
	 * @param inputFile
	 * @param outputFile
	 */
	private void writeFile(String inputFile, String outputFile,int fileNum) {
		try {
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(new File(inputFile)));
			BufferedReader reader = new BufferedReader(new InputStreamReader(bis, "utf-8"), 1 * 1024 * 1024);
			FileWriter fw = new FileWriter(outputFile);
			int n = 0;
			String line = "";
			while ((line = reader.readLine()) != null) {
				n++;
				if (n <= fileNum) {
					fw.append(line + "\r");
				}
			}
			reader.close();
			fw.flush();
			fw.close();
		} catch (IOException ex) {
			ex.printStackTrace();
		}
	}
	
	@Override
	public boolean isPlayWatermark(String scanPath) {
		
		int num=fileWatermarkMapper.getCountByScanPath(scanPath);
		if(num>0){
			return true;
		}else{
			return false;	
		}
	}
	
	@Override
	public List<WatermarkFileAttr>  getWatermarkFile(  String startFileCreationDate,String endFileCreationDate,String fileName,String fileCreationDate,String fileLastmodified,String fileLength, String fileDept) {

		
		return fileWatermarkMapper.getWatermarkFile(startFileCreationDate,endFileCreationDate,fileName,fileCreationDate,fileLastmodified,fileLength,fileDept);
	}
}
