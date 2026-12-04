package com.zhhr.service.imp;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;


import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import com.zhhr.controller.file.ExportFileController;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.dao.ZxFileMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.ZxFile;
import com.zhhr.service.ZxFileCompareService;

@Service("zxFileCompareService")
public class ZxFileCompareServiceImpl implements ZxFileCompareService {
	@Resource
	private TaskMapper taskMapper;
	@Resource
	private TableTaskMapper tableTaskMapper;
	@Resource
	private ZxFileMapper zxFileMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	@Resource
	private ZxBaseInfoMapper zxBaseInfoMapper;
	//获取文件任务
	public List<Map<String,String>> fileTask(){
		List<Map<String,String>> list = new ArrayList<Map<String,String>>();
		List<Task> fileList = taskMapper.fileTask();
		for(Task task:fileList){
			Map<String,String> map = new HashMap<String,String>();
			map.put("code", task.getId());
			map.put("value", task.getTaskName());
			list.add(map);
		}
		return list;
	};
	
	//中信银行获取文件名
	public List<TableTask> fileName(String taskId) {
		// TODO Auto-generated method stub
		List<TableTask> tableTaskList=tableTaskMapper.getDisableTableTaskByTaskId(taskId);
		return tableTaskList;
	}
	
	//中信银行文件比较
	public List<Map<String, List<LinkedHashMap <String, String>>>> zxFileCompare(
			String taskId,String sourceFileName) {
		// TODO Auto-generated method stub
		List<Map<String, List<LinkedHashMap <String, String>>>> compareList = 
				new ArrayList<Map<String,List<LinkedHashMap <String,String>>>>();//比较LIST
		
		List<LinkedHashMap <String, String>> sourceList = new ArrayList<LinkedHashMap <String,String>>();//脱敏源数据
		List<LinkedHashMap <String, String>> targetList = new ArrayList<LinkedHashMap <String,String>>();//脱敏后数据
		Map<String, List<LinkedHashMap <String, String>>> sourceMap = new HashMap<String, List<LinkedHashMap<String,String>>>();//脱敏数据源Map
		Map<String, List<LinkedHashMap <String, String>>> targetMap = new HashMap<String, List<LinkedHashMap<String,String>>>();//脱敏数据目标Map
		sourceMap.put("source", sourceList);
		targetMap.put("target", targetList);
		compareList.add(sourceMap);
		compareList.add(targetMap);
		FileInputStream fi =null;
		InputStreamReader is =null;
		LineNumberReader bufReader =null;
		String sb =null;
		try{
			//读取文件
			fi = new FileInputStream(sourceFileName);
			is = new InputStreamReader(fi,"cp936");
			bufReader = new LineNumberReader(is);
			sb = bufReader.readLine();	
			List<Map<String,String>> scanResultAtt1= taskMapper.getScanResAttrByTaskId(taskId);
			String fileId = scanResultAtt1.get(0).get("ATTRIBUTE1").split(",")[2];
			ZxFile zxFile= zxFileMapper.selectByFileId(fileId);
			int sourceCount = 0;
			//脱敏前数据
			while (sb != null) {
				if(sourceCount>100){
					break;
				}
				//文件分隔符
				String[] fields = sb.split("\\"+zxFile.getSeparator()+"",-1);
				LinkedHashMap<String, String> map= new LinkedHashMap<String, String>();
				for(int i=0;i<fields.length;i++){
					map.put("列"+(i+1), fields[i]);
				}
				sourceList.add(map);
				sb = bufReader.readLine();//继续下条
				sourceCount++;
			}
					
			//脱敏后数据
			String fileNameArr[] = sourceFileName.split("/");
			Task task = taskMapper.selectByPrimaryKey(taskId);
			SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			fi = new FileInputStream(sourceTargetDef.getFilePath()+fileNameArr[fileNameArr.length-1]);
			is = new InputStreamReader(fi,"cp936");
			bufReader = new LineNumberReader(is);
			sb = bufReader.readLine();				
			int targetCount = 0;
			while (sb != null) {
				if(targetCount>100){
					break;
				}
				//文件分隔符
				String[] fields = sb.split("\\"+zxFile.getSeparator()+"",-1);
				LinkedHashMap<String, String> map= new LinkedHashMap<String, String>();
				for(int i=0;i<fields.length;i++){
					map.put("列"+(i+1), fields[i]);
				}
				targetList.add(map);
				sb = bufReader.readLine();//继续下条
				targetCount++;
			}			
			
			
		}catch(Exception e){
			e.printStackTrace();
		}
		
		return compareList;
	}

	//获取脱敏列最多的前5个文件
	public List<Map<String,String>> fileNameMax5(String taskId){
		
		List<Map<String,String>> retList = new ArrayList<Map<String,String>>();
		List<TableTask> tableTaskList = tableTaskMapper.getTableTaskByTaskId(taskId);
		String conTableId="(";
		for(int i=0;i<tableTaskList.size();i++){
			if(i==tableTaskList.size()-1){
				conTableId+="'"+tableTaskList.get(i).getTableId()+"')";
			}else{
				conTableId+="'"+tableTaskList.get(i).getTableId()+"',";
			}
		}
		
		String sql1="select TABLE_ID,count(1) cunt from hd_table_columns_task "+
				"where BUSSINE_TYPE='MASKING' and TABLE_ID in"+ conTableId+
				"group by TABLE_ID order by cunt desc limit 5";
		List<Map<String,String>> tableIds= zxBaseInfoMapper.selectBySql(sql1);	
		
		for(int i=0;i<tableIds.size();i++){
			Map<String,String> map1 = new HashMap<String,String>();
			Map<String,String> map = tableIds.get(i);
			String tableId = map.get("TABLE_ID");
			TableTask tableTask= tableTaskMapper.selectByPrimaryKey(tableId);
			map1.put("code", tableTask.getTableName());
			String tableNameArr[] = tableTask.getTableName().split("/");
			map1.put("value", tableNameArr[tableNameArr.length-1]);	
			retList.add(map1);
		}
		
		
		return retList;
	};
}
