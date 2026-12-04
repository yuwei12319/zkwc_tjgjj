package com.zhhr.service.imp;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import com.file.utils.FileDiscernResult;
import com.file.utils.FileDiscernUtil;
import com.file.utils.FileParseUtil;
import com.file.utils.FileProcessConstants;
import com.file.utils.FileStoreUtil;
import com.google.gson.Gson;
import com.zhhr.dao.FileParseEntityMapper;
import com.zhhr.entity.FileDiscernEntity;
import com.zhhr.entity.FileParseEntity;
import com.zhhr.service.FileProcessService;
import com.zhhr.util.UUIDUtil;

@Service("fileProcessServiceImpl")
@Scope(value="prototype")
public class FileProcessServiceImpl implements FileProcessService {

	public Logger logger = Logger.getLogger(getClass());
	
	/*@Autowired
	private FileDiscernEntityMapper fileDiscernEntityMapper;*/
	
	@Autowired
	private FileParseEntityMapper fileParseEntityMapper;
	
	
	@Override
	public String fileProcess(String inputPath,List<String> splitChars, Integer compareLineCount) {
		String batchId = UUIDUtil.getUUID();
		Date now = new Date();
		String batchName = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(now)+"("+inputPath+")";
		File f = new File(inputPath);
		//第一步，文件识别及解压
		Set<FileDiscernEntity> discernList = FileDiscernUtil.fileDiscern(f, null);
		Set<String> fileSet = new HashSet<String>();
		if(!CollectionUtils.isEmpty(discernList)) {
			for(FileDiscernEntity discern:discernList) {
				discern.setBatchId(batchId);
				discern.setBatchName(batchName);
				discern.setInputPath(inputPath);
				discern.setId(UUIDUtil.getUUID());
				FileParseEntity parseEntity = null;
				if(fileSet.add(discern.getFullPath())) {
					if(FileDiscernResult.NORMAL.getValue().equals(discern.getDiscernResult())) {//普通文本文件，则加入成功列表，进一步区分是否为格式化文件
						parseEntity = FileParseUtil.fileParse(new File(discern.getFullPath()), splitChars, compareLineCount,null);
					}else {//其余文件，直接存储为不支持
						parseEntity = new FileParseEntity();
						parseEntity.setLength(new File(discern.getFullPath())==null?0:new File(discern.getFullPath()).length());
						parseEntity.setFullPath(discern.getFullPath());
						parseEntity.setFileType(FileProcessConstants.FileTypeNonSupport);//设置文件格式为不支持
						parseEntity.setParseResult(FileProcessConstants.ParseResultRandom);//解析结果记录为非格式化文件	
					}
				}  				
				parseEntity.setId(UUIDUtil.getUUID());
				parseEntity.setBatchId(batchId);
				parseEntity.setBatchName(batchName);
				parseEntity.setAttribute1(inputPath);//用attribute1存储源输入路径
				fileParseEntityMapper.insert(parseEntity);//保存解析结果到数据库
				//fileDiscernEntityMapper.insert(discern);//将识别结果保存到数据库,识别结果不再入库 modify 20190418
			}
		}
		storeAllNotRegularityFile(batchId, "d:/newtarget", null);
		return batchId;
	}
	
	@Override
	public List<FileParseEntity> queryFileParseEntity(String batchId,String parseResult, String splitChar) {
		HashMap<String, Object> paramMap = new HashMap<String, Object>();
		if(StringUtils.hasText(batchId)) {
			paramMap.put("batchId",batchId);
		}
		if(StringUtils.hasText(parseResult)) {
			paramMap.put("parseResult",parseResult);
		}
		if(StringUtils.hasText(splitChar)) {
			paramMap.put("splitChar",splitChar);
		}
		return fileParseEntityMapper.queryFileParseEntityByCondition(paramMap);
	}
	
	@Override
	public List<FileParseEntity> queryFileParseEntityByBatchId(String batchId) {
		HashMap<String, Object> paramMap = new HashMap<String, Object>();
		if(StringUtils.hasText(batchId)) {
			paramMap.put("batchId",batchId);
		}
		return fileParseEntityMapper.queryFileParseEntityByCondition(paramMap);
	}

	@Override
	public void storeAllNotRegularityFile(String batchId, String targetPath, String prefix) {
		List<FileParseEntity> list = this.queryFileParseEntityByBatchId(batchId);
		if(!CollectionUtils.isEmpty(list)) {
			for(FileParseEntity f:list) {
				if(FileProcessConstants.ParseResultRegularity.equals(f.getParseResult())){//如果是格式化文件，则不处理
					continue;
				}
				String fullPath = f.getFullPath();
				try {
					FileStoreUtil.storeFile(targetPath, f.getAttribute1().split(":")[1], "illegal", fullPath.substring(f.getAttribute1().length()), new FileInputStream(new File(f.getFullPath())));
				} catch (FileNotFoundException e) {
					e.printStackTrace();
				}
			}
		}		
	}
}
