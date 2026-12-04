package com.zhhr.controller_cli;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Properties;

import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.service.ScanService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TableTaskService;
import com.zhhr.service.TaskService;
/***
 *  获取命令行返回的结果
 * @author wm
 * @date 2018-06-07
 *
 */
public class ShellResultController {
   /***
    * 加载spring 环境
    */
	private static ApplicationContext context = null;
	private static final String  SUCCESS="成功";
	private static final String  FAILURE="失败";
	private static HashMap<Integer, String> MASK_STATUS = new HashMap<Integer, String>() {
		/**
		 * 脱敏状态
		 */
		private static final long serialVersionUID = 1L;
		{
			put(0, "初始化");
			put(1, "预处理中");
			put(2, "预处理完成");
			put(3, "执行中");
			put(4, "成功");
			put(5, "失败");
			put(6, "暂停");
			put(7, "停止");
			put(8, "等待");
			put(9, "完成有失败");
			put(10, "预处理失败");
		}
	};
	private static HashMap<Integer, String> SCAN_STATUS = new HashMap<Integer, String>() {
		/**
		 * 扫描状态
		 */
		private static final long serialVersionUID = 1L;
		// 状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用
		{
			put(0, "初始化");
			put(1, "执行中");
			put(2, "失败");
			put(3, "成功");
			put(4, "暂停");
			put(5, "停止");
			put(6, "禁用");
		}
	};
	
	public static void main(String[] args) {
		String result = "";
		if (args.length ==2||args.length ==3) {
			context = new ClassPathXmlApplicationContext(new String[] { "spring-mybatis.xml" });
			
			ShellResultController sellController = new ShellResultController();

			if ("EXECUTE_SCAN".equals(args[0])) {
				result = sellController.getScanResult(args[1]);
			} else if ("EXCUTE_MASKING".equals(args[0])) {
				result = sellController.getTaskResult(args);
			} else if ("CREATE_SCAN".equals(args[0])) {
				result = sellController.getScanResult(args[1]);
			} else if ("CREATE_MASKING".equals(args[0])) {
				result = sellController.getCreatTaskResult(args[1]);
			} else if ("CREATE_SOURCE".equals(args[0])) {
				result = sellController.getCreateSourceTargetResult(args[0],args[1]);
			} else if ("CREATE_TARGET".equals(args[0])) {
				result = sellController.getCreateSourceTargetResult(args[0],args[1]);
			}
		} else {
			result = "执行EDMS.sh格式不正确，执行失败";

		}
		System.out.println(result);
	}

	/**
	 * 获取扫描结果
	 * 
	 * @param scanTaskName
	 */
	public String getScanResult(String scanTaskName) {
		ScanService scanService = (ScanService) context.getBean("scanService");
		ScanTask scanTask = scanService.getScanTaskByScanTaskName(scanTaskName);
		return scanTask==null?FAILURE:SCAN_STATUS.get(scanTask.getStatus());
	}

	/**
	 * 获取脱敏结果
	 * 
	 * @param taskName
	 */
	public String getTaskResult(String[] shellParams ) {
		// 1.执行任务 2.执行单表任务 ,执行多表任务 有一个失败就记为失败
		//sh EDMS.sh EXCUTE_MASKING 任务名称 表名1 表名2 表名3
		TaskService taskService = (TaskService) context.getBean("taskService");
		Task task = taskService.selectByTaskName(shellParams[1]);
		if(shellParams.length==2){
			// 1.执行任务
			return task==null?FAILURE:MASK_STATUS.get(task.getStatus());
		}else {
			//2.执行单表任务 ,执行多表任务 有一个失败就记为失败
			
			TableTaskService tableTaskService = (TableTaskService) context.getBean("tableTaskService");	
			String[] tables =  shellParams[2].split(",");
			Boolean bResultSucess=true;
			loop:
			for(int i=0;i<tables.length;i++){
				String table = tables[i].trim();
				
				List<String> tableIds = tableTaskService.getTableIdsByTaskIdAndTableName(task.getId(),table);
				if(tableIds== null){
					return FAILURE;
				}
				for(String tableId : tableIds){
					TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);	
					//4：成功
					if(tableTask.getStatus()!=4){
						bResultSucess=false;
						break loop;
					}
				}
			
			}	
			return  bResultSucess?SUCCESS:FAILURE;
		
		}
		

	}
	/**
	 * 获取脱敏结果
	 * 
	 * @param taskName
	 */
	public String getCreatTaskResult(String taskName) {
		TaskService taskService = (TaskService) context.getBean("taskService");
		Task task = taskService.selectByTaskName(taskName);
		return task==null?FAILURE:MASK_STATUS.get(task.getStatus());

	}
	/**
	 * 获取脱敏结果
	 * 
	 * @param scanTaskName
	 */
	public String getCreateSourceTargetResult(String businessType, String name) {
		SourceTargetDefService stService = (SourceTargetDefService) context.getBean("hdSourceTargetDefService");
		String mediaType = getProperties(businessType, "MEDIA_TYPE");
		SourceTargetDef stDef = stService.selectByNameBusinessMedia(name,mediaType, "");
		if (stDef == null) {
			return FAILURE;
		} else {
			return SUCCESS;
		}
	}
	
	/***
	 *  根据参数获取源或目标的模板
	 * @param businessType
	 * @return
	 */
		private String getProInfoPath(String businessType) {
			if ("CREATE_SOURCE".equals(businessType)) {
				return "./properties/sourceInfo.properties";
			//	return "D:/myeclipsWrok2015/hdm2017/WebRoot/WEB-INF/classes/properties/sourceInfo.properties";
			} else if ("CREATE_TARGET".equals(businessType)){
				return "./properties/targetInfo.properties";
				//return "D:/myeclipsWrok2015/hdm2017/WebRoot/WEB-INF/classes/properties/targetInfo.properties";
			}else{
				return null;
			}
		}
		
		private  String getProperties(String businessType,String mediaTypeKey){
	         Properties prop = new Properties();
	         String value = null;
	             // 通过输入缓冲流进行读取配置文件
	             InputStream InputStream=null;
				try {
					String filePath= getProInfoPath(businessType);
					InputStream = new BufferedInputStream(new FileInputStream(new File(filePath)));
		             prop.load(InputStream);
		             value = prop.getProperty(mediaTypeKey);
				} catch (FileNotFoundException e) {
					e.printStackTrace();
				} catch (IOException e) {
					e.printStackTrace();
				}finally{
					if(InputStream!=null){
						try {
							InputStream.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
					}
					
				}
	         return value;
	     }
}
