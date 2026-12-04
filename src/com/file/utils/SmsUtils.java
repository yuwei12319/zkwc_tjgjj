package com.file.utils;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.ZxBaseInfo;
import com.zhhr.util.SpringUtil;
import plugin.util.Messages;
import plugin.util.SocketUtil;


public class SmsUtils {
	
	public static Logger logger = Logger.getLogger(SmsUtils.class);
	
	//--------------------------发送文件脱敏正在执行短信---------start--------
	//主任务发送文件脱敏正在执行短信
	public static void startTaskMaskFile(String smsContact,Task task){
		
		try {
			TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
			ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
			List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(task.getId());
			if(listMap.size()>0&&listMap.get(0) != null){
				
				String attribute1 = listMap.get(0).get("ATTRIBUTE1");
				ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
				String taskNo = zxBaseInfo.getTaskNo();
				if(smsContact != null && taskNo!=null){
					String smsContent = Messages.getString("sms.ZxFileToFileRun");
					smsContent = smsContent.replace("taskNo", taskNo);				
					String smsContactArr[] = smsContact.split(",");
					for(int i=0;i<smsContactArr.length;i++){
						SocketUtil.sendSms(smsContactArr[i], smsContent);
					}
				}
			}
		} catch (Exception e) {
			
			e.printStackTrace();
			logger.error("发送短信异常："+e.getMessage());
		}
	}
	
//-----------------发送文件脱敏正在执行短信---------end-------------------------------------
	
	
	//表任务发送文件脱敏正在执行短信
	
	public static void startTableMaskFile(String smsContact,TableTask tableTask){
		try {
			TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
			ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
			List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(tableTask.getTaskId());
			if(listMap.size()>0&&listMap.get(0) != null){
				
				String attribute1 = listMap.get(0).get("ATTRIBUTE1");
				ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
				String taskNo = zxBaseInfo.getTaskNo();
				if(smsContact != null && taskNo!=null){
					String smsContent = Messages.getString("sms.ZxFileToFileRun");
					smsContent = smsContent.replace("taskNo", taskNo);				
					String smsContactArr[] = smsContact.split(",");
					for(int i=0;i<smsContactArr.length;i++){
						SocketUtil.sendSms(smsContactArr[i], smsContent);
					}
				}
			}
		} catch (Exception e) {
			
			e.printStackTrace();
			
			logger.error("发送短信异常："+e.getMessage());
		}	
	}
	
	
	
	
	
	
	//脱敏主任务结束时发送短信
	public static void startingTaskMaskFile(String smsContact,Task task) throws IOException{
		
		TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
		ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
		Task task1= taskMapper.selectByPrimaryKey(task.getId());
		List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(task.getId());
		if(listMap.size()==0||null == listMap.get(0)){
			return ;
		}
		String attribute1 = listMap.get(0).get("ATTRIBUTE1");
		ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
		String taskNo = zxBaseInfo.getTaskNo();			
		if(taskNo!=null && smsContact!=null){ 
			String smsContent = Messages.getString("sms.ZxFileToFileEnd");
			long startTime = task1.getStartDate().getTime();
			long endTime = task1.getEndDate().getTime();
			smsContent = smsContent.replace("processTime", secToTime(endTime-startTime));
			smsContent = smsContent.replace("taskNo", taskNo);
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
			smsContent = smsContent.replace("endTime",sdf.format(task1.getEndDate()));
			System.out.println(smsContact);
			  String smsContactArr[] = smsContact.split(",");
			  for(int i=0;i<smsContactArr.length;i++){
					SocketUtil.sendSms(smsContactArr[i], smsContent);
			  }
			String serverIp = Messages.getString("sms.SocketServerIp");
			String serverPort = Messages.getString("sms.SocketServerPort");
			SocketUtil.callSocketServer(serverIp, Integer.parseInt(serverPort), "*#huarui#*|"+taskNo+"|1");//结束回调接口						
		}	
	
	}
	
	//脱敏表任务结束时发送短信
	public static void startingTableMaskFile(String smsContact,Task task,TableTask tableTask) throws IOException{
		

		TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
		ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
		Task task1= taskMapper.selectByPrimaryKey(tableTask.getTaskId());
		List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(task.getId());
		if(listMap.size()==0||null == listMap.get(0)){
			return ;
		}
		String attribute1 = listMap.get(0).get("ATTRIBUTE1");
		ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
		String taskNo = zxBaseInfo.getTaskNo();			
		if(taskNo!=null && smsContact!=null){ 
			String smsContent = Messages.getString("sms.ZxFileToFileEnd");
			long startTime = task1.getStartDate().getTime();
			long endTime = task1.getEndDate().getTime();
			smsContent = smsContent.replace("processTime", secToTime(endTime-startTime));
			smsContent = smsContent.replace("taskNo", taskNo);
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
			smsContent = smsContent.replace("endTime",sdf.format(task1.getEndDate()));
			System.out.println(smsContact);
			  String smsContactArr[] = smsContact.split(",");
			  for(int i=0;i<smsContactArr.length;i++){
					SocketUtil.sendSms(smsContactArr[i], smsContent);
			  }
			String serverIp = Messages.getString("sms.SocketServerIp");
			String serverPort = Messages.getString("sms.SocketServerPort");
			SocketUtil.callSocketServer(serverIp, Integer.parseInt(serverPort), "*#huarui#*|"+taskNo+"|1");//结束回调接口						
		}	
	
	}
	
	
	
	/* 
	 * 毫秒转化时分秒毫秒 
	 */  
	public static String secToTime(Long ms) {  
	    Integer ss = 1000;  
	    Integer mi = ss * 60;  
	    Integer hh = mi * 60;  
	    Integer dd = hh * 24;  
	  
	    Long day = ms / dd;  
	    Long hour = (ms - day * dd) / hh;  
	    Long minute = (ms - day * dd - hour * hh) / mi;  
	    Long second = (ms - day * dd - hour * hh - minute * mi) / ss;  
	    Long milliSecond = ms - day * dd - hour * hh - minute * mi - second * ss;  
	      
	    StringBuffer sb = new StringBuffer();  
	    if(day > 0) {  
	        sb.append(day+"天");  
	    }  
	    if(hour > 0) {  
	        sb.append(hour+"小时");  
	    }  
	    if(minute > 0) {  
	        sb.append(minute+"分");  
	    }  
	    if(second > 0) {  
	        sb.append(second+"秒");  
	    }  
	    if(milliSecond > 0) {  
	        sb.append(milliSecond+"毫秒");  
	    }  
	    return sb.toString();  
	}  	
	

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
