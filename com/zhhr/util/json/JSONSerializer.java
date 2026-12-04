package com.zhhr.util.json;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.http.HttpServletRequest;

import net.sf.json.JSONObject;
import com.alibaba.fastjson.JSON;
import com.jcraft.jsch.Logger;

import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.entity_http.DatasourceTarget;
import com.zhhr.entity_http.InputTask;
import com.zhhr.entity_http.JsonBean;
import com.zhhr.entity_http.OutputTask;
import com.zhhr.entity_http.ResultData;
import com.zhhr.entity_http.Resultmsg;
import com.zhhr.service.imp.AutoMaskingTaskServiceImpl;

public class JSONSerializer {
	
	 private static final String DEFAULT_CHARSET_NAME = "UTF-8";

     public static <T> String serialize(T object) {
         return JSON.toJSONString(object);
     }

     public static <T> T deserialize(String string, Class<T> clz) {
         return JSON.parseObject(string, clz);
     }

     public static <T> T load(Path path, Class<T> clz) throws IOException {
         return deserialize(
                 new String(Files.readAllBytes(path), DEFAULT_CHARSET_NAME), clz);
     }

     public static <T> void save(Path path, T object) throws IOException {
         if (Files.notExists(path.getParent())) {
             Files.createDirectories(path.getParent());
         }
         Files.write(path,
                 serialize(object).getBytes(DEFAULT_CHARSET_NAME),
                 StandardOpenOption.WRITE,
                 StandardOpenOption.CREATE,
                 StandardOpenOption.TRUNCATE_EXISTING);
     }
     
     
					 	/**
					* {
					* 
					
					* "resultmsg": {"code": "0","msg": "成功"},
		"resultData": {
					 
					 
					  "stat": "0000","msg": "",
	"TaskList":[
	
	{" maskingTaskId ": "407473d433e871de861cf818aa1405a1","taskName": "oracle_HXsys","database": "oralce","startTime": "2017-04-07 23:35:25","endTime": "2017-04-07 23:59:13","excuteTime": "23分48秒"," taskstatus ": "1"," tasktype ": "1","mask_source": " 120_oracle_test1","mask_target": " 120_oracle_target_test1",
	Datasource:[{"ip": "192.168.1.203","dataname": "orcl","datatype": "oracle","username": "wyxt_1","port": "1521","rac": " "
			   }],
	Datatarget:[{"ip": "192.168.1.204","dataname": "orcl","datatype": "oracle","username": "wyxt_1","port": "1521","rac": " "
			   }]
					          },
					
	{" maskingTaskId ": "5c0b056deda646debeb48fc4e515b7f1","taskName": "oracle_HXsys","database": "oralce","startTime": "2017-04-07 23:35:25","endTime": "2017-04-07 23:59:13","excuteTime": "23分48秒"," taskstatus ": "1"," tasktype ": "1","mask_source": " 120_oracle_test1","mask_target": " 120_oracle_target_test1",
	Datasource:[{"ip": "192.168.1.203","dataname": "orcl","datatype": "oracle","username": "wyxt_1","port": "1521","rac": " "
			   }],
	Datatarget:[{"ip": "192.168.1.204","dataname": "orcl","datatype": "oracle","username": "wyxt_1","port": "1521","rac": " "
			   }]
					}
				
				]
				
				
					   }

					
					
					}
					*/
     public static void main(String[] args) {
       /*  Person person1 = new Person();
         person1.setAddress("address");
         person1.setAge(11);
         person1.setName("amao");
         
         
         List personList = new ArrayList(); 
         personList.add(person1);
         
         person1.setPersonList(personList);
         
         Person person2 = new Person();
         person2.setAddress("address");
         person2.setAge(11);
         person2.setName("amao");
         
         List<Person> lp = new ArrayList<Person>();
         lp.add(person1);
         lp.add(person2);
         System.out.println(serialize(lp));
         */
    	 
    	 System.out.println(serialize(getJsonBean()));
    	 
    	 //readObject();
     }
     
     
     public static JsonBean getJsonBean(){
    	 
    	 JsonBean jsonBean = new JsonBean();
    	 
    	 Resultmsg resultmsg = new Resultmsg();
    	 resultmsg.setCode("0");
    	 resultmsg.setMsg("成功");
    	 jsonBean.setResultmsg(resultmsg);
    	 //----------------------------------------
    	 ResultData resultData = new ResultData();
    	 resultData.setStat("0000");
    	 resultData.setMsg("");
    	 
    	 List<OutputTask> TaskList = new ArrayList<OutputTask>();
    	 OutputTask task = new OutputTask();
    	 task.setMaskingTaskId("407473d433e871de861cf818aa1405a1");
    	 
    	 task.setTaskName("oracle_HXsys");
    	 
    	 DatasourceTarget datasource = new DatasourceTarget();
    	 datasource.setIp("192.168.1.203");
    	 datasource.setDataname("orcl");
    	 datasource.setDatatype("oracle");
    	 DatasourceTarget datatarget = new DatasourceTarget();
    	 datatarget.setIp("192.168.1.204");
    	 datatarget.setDataname("orcl");
    	 datatarget.setDatatype("oracle");
    	 task.setDatasource(datasource);
    	 task.setDatatarget(datatarget);
    	 
    	 TaskList.add(task);
    	 
    	 task = new OutputTask();
    	 
    	 task.setMaskingTaskId("5c0b056deda646debeb48fc4e515b7f1");
    	 task.setTaskName("oracle_HXsys2");
    	 
    	  datasource = new DatasourceTarget();
    	 datasource.setIp("192.168.1.203");
    	 datasource.setDataname("orcl");
    	 datasource.setDatatype("oracle");
    	  datatarget = new DatasourceTarget();
    	 datatarget.setIp("192.168.1.204");
    	 datatarget.setDataname("orcl");
    	 datatarget.setDatatype("oracle");
    	 task.setDatasource(datasource);
    	 task.setDatatarget(datatarget);
    	 
    	 TaskList.add(task);
    	 
    	 resultData.setTaskList(TaskList);
    	 jsonBean.setResultData(resultData);
    	 //----------------------------------------------
    	 return jsonBean;
    	 
     }
     
     
     
     public static void readObject(){
    	 StringBuffer jsonData = new StringBuffer();
    	 
    	 jsonData.append("{\"maskingTaskId\":\"407473d433e871de861cf818aa1405a1,5c0b056deda646debeb48fc4e515b7f1\",");
    	 jsonData.append("\"databasetype\":\"oracle\",\"tasktype\":\"1\",\"taskstatus\":\"1\",\"startTime\":\"0\",\"endTime\":\"0\",");
    	 jsonData.append("}");

    	 System.out.println(jsonData);
    	 
    	 JSONSerializer jSONSerializer = new JSONSerializer();
    	 
    	 InputTask task =  jSONSerializer.JSON2Object(jsonData.toString());
    	 
    	 System.out.println("task.getDatabase()==:"+task.getDatabasetype());
    	 System.out.println("task.getTaskName()==:"+task.getDatatarget());
    	 System.out.println("task.getMaskingTaskId()==:"+task.getMaskingTaskId());
    	 
     }
     

     
   //将json字符串转换为java对象  
     public static InputTask JSON2Object(String jsonStr){  
         //接收{}对象，此处接收数组对象会有异常  
         if(jsonStr.indexOf("[") != -1){  
             jsonStr = jsonStr.replace("[", "");  
         }  
         if(jsonStr.indexOf("]") != -1){  
             jsonStr = jsonStr.replace("]", "");  
         }  
         JSONObject obj = new JSONObject().fromObject(jsonStr);//将json字符串转换为json对象  
         InputTask jb = (InputTask)JSONObject.toBean(obj,InputTask.class);//将建json对象转换为Task对象  
         return jb;//返回一个Task对象  
     }
     
   //将json字符串转换为java对象  
     public static  List<AutoDsdSourceTask> JSON2AutoTask(String jsonStr){  
         //接收{}对象，此处接收数组对象会有异常  
        // if(jsonStr.indexOf("[") != -1){  
         //    jsonStr = jsonStr.replace("[", "");  
         //}  
         //if(jsonStr.indexOf("]") != -1){  
          //   jsonStr = jsonStr.replace("]", "");  
         //}  
         
         //com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(jsonStr);
         com.alibaba.fastjson.JSONObject json =  new com.alibaba.fastjson.JSONObject();
         List<AutoDsdSourceTask> list = json.parseArray(jsonStr, AutoDsdSourceTask.class);
         
         
       //  for(AutoDsdSourceTask autoTask: list){
       // 	 System.out.println("autoTask.getDatabasetype()=:"+autoTask.getAttribute1());
        // }
         
        
         return list;//返回一个Task对象  
     }

	public static String getJsonByReq(HttpServletRequest request) {
    		// 读取请求内容  
 	    BufferedReader br;
 	    String jsonStr = null;
 		try {
 			br = new BufferedReader(new InputStreamReader(request.getInputStream()));
 			 String line = null;  
 			    StringBuilder sb = new StringBuilder();  
 			    while((line = br.readLine())!=null){  
 			    	  System.out.println( "line=:"+line); 
 			        sb.append(line);  
 			    }  
 			  
 			    // 将资料解码  
 			    String reqBody = sb.toString();  
 			    
 			     jsonStr =  URLDecoder.decode(reqBody, "UTF-8");
 			    
 			    System.out.println( "jsonStr=UTF-8=:"+jsonStr);  
 			    System.out.println( "jsonStr=GBK=:"+(URLDecoder.decode(reqBody, "GBK")));  
 			    
 			    return URLDecoder.decode(reqBody, "UTF-8");
 			    
 			    
 		} catch (Exception e) {
 			// TODO Auto-generated catch block
 			e.printStackTrace();
 		}  
 		return null;
     }  
     
     
}
