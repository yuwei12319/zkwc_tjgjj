package com.zhhr.controller_http;
import java.io.IOException;  
import java.nio.charset.Charset;  
import java.security.MessageDigest;
import java.util.Map;
  
import org.apache.commons.logging.Log;  
import org.apache.commons.logging.LogFactory;  
import org.apache.http.HttpResponse;  
import org.apache.http.HttpStatus;  
import org.apache.http.client.HttpClient;  
import org.apache.http.client.methods.HttpPost;  
import org.apache.http.entity.StringEntity;  
import org.apache.http.impl.client.DefaultHttpClient;  
import org.apache.http.util.EntityUtils;  
  
import com.google.gson.JsonArray;  
import com.google.gson.JsonObject;  
import com.zhhr.util.PropertyUtils;
public class APIHttpClient {

	private static String username="hengfeng_yuwei";
	private static String masking_key ="HFZHHRWDi7ZKmk6O";
	private static long timestamp = System.currentTimeMillis();
	private static String SESSIONKEY="HFZHHR9NFd2H8i9C";
	private static String format = "json";
	//username+masking_key+timestamp+format+SESSIONKEY
	private static String sign= Md5(username+masking_key+timestamp+format+SESSIONKEY);
	
	
    // 接口地址   1515638628708  sign=:1f0a5868fd3400c04a9dc91ef44b28c1
	//  private static String apiURL = "http://localhost:8080/hdm/maskingTask/search.do?username="+username+"&masking_key="+masking_key+"&timestamp="+timestamp+"&format=json&sign="+sign;
    ///任务执行
 private static String apiURL = 
"http://localhost:8080/hdm/maskingTask/taskExecute.do?username="+username+"&masking_key="+masking_key+"&timestamp="+timestamp+"&format=json&sign="+sign; 
    //任务状态查询
 // private static String apiURL = "http://localhost:8080/hdm/maskingTask/taskStatus.do?username="+username+"&masking_key=" +masking_key+
  //		"&timestamp="+timestamp+"&format=json&sign="+sign; 
  
//  http://ip:8080/hdm/maskingTask/search?username=11111& 
  //masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754
  //&timestamp=132099090989
  //&format=json
  //&sign=423010771B2D6ABFB05478B6FB2952EC
  //&data= {}
  
  
  //  
    private Log logger = LogFactory.getLog(this.getClass());  
    private static final String pattern = "yyyy-MM-dd HH:mm:ss:SSS";  
    private HttpClient httpClient = null;  
    private HttpPost method = null;  
    private long startTime = 0L;  
    private long endTime = 0L;  
    private int status = 0;  
  
    /** 
     * 接口地址 
     *  
     * @param url 
     */  
    public APIHttpClient(String url) {  
  
        if (url != null) {  
            this.apiURL = url;  
        }  
        if (apiURL != null) {  
            httpClient = new DefaultHttpClient();  
            method = new HttpPost(apiURL);  
  
        }  
    }  
  
    /** 
     * 调用 API 
     *  
     * @param parameters 
     * @return 
     */  
    public String post(String parameters) {  
        String body = null;  
//        logger.info("parameters:" + parameters);
  
        if (method != null & parameters != null  
                && !"".equals(parameters.trim())) {  
            try {  
  
                // 建立一个NameValuePair数组，用于存储欲传送的参数  
                method.addHeader("Content-type","application/json; charset=utf-8");  
                method.setHeader("Accept", "application/json");  
                method.setEntity(new StringEntity(parameters, Charset.forName("UTF-8")));  
                startTime = System.currentTimeMillis();  
  
                HttpResponse response = httpClient.execute(method);  
                endTime = System.currentTimeMillis();  
                int statusCode = response.getStatusLine().getStatusCode();  
                  
                logger.info("statusCode:" + statusCode);  
                logger.info("调用API 花费时间(单位：毫秒)：" + (endTime - startTime));  
                if (statusCode != HttpStatus.SC_OK) {  
                    logger.error("Method failed:" + response.getStatusLine());  
                    status = 1;  
                }  
  
                // Read the response body  
                body = EntityUtils.toString(response.getEntity());  
  
            } catch (IOException e) {  
                // 网络错误  
                status = 3;  
            } finally {  
                logger.info("调用接口状态：" + status);  
            }  
  
        }  
        return body;  
    }
    /**
     * 调用 API
     *
     * @param parameters
     * @return
     */
    public String post(String parameters, Map<String, String> head) {
        String body = null;
//        logger.info("parameters:" + parameters);

        if (method != null & parameters != null
                && !"".equals(parameters.trim())) {
            try {

                // 建立一个NameValuePair数组，用于存储欲传送的参数
                method.addHeader("Content-type","application/json; charset=utf-8");
                method.setHeader("Accept", "application/json");
                for (Map.Entry<String, String> entry : head.entrySet()) {
                    method.addHeader(entry.getKey(),entry.getValue());
                }
                method.setEntity(new StringEntity(parameters, Charset.forName("UTF-8")));
                startTime = System.currentTimeMillis();

                HttpResponse response = httpClient.execute(method);
                endTime = System.currentTimeMillis();
                int statusCode = response.getStatusLine().getStatusCode();

                logger.info("statusCode:" + statusCode);
                logger.info("调用API 花费时间(单位：毫秒)：" + (endTime - startTime));
                if (statusCode != HttpStatus.SC_OK) {
                    logger.error("Method failed:" + response.getStatusLine());
                    status = 1;
                }

                // Read the response body
                body = EntityUtils.toString(response.getEntity());

            } catch (IOException e) {
                // 网络错误
                status = 3;
            } finally {
                logger.info("调用接口状态：" + status);
            }

        }
        return body;
    }
  
    public static void main(String[] args) {  
    	
    	
    	
    	
    	
    //  private static String apiURL = "http://localhost:8080/hdm/maskingTask/search.do?username="+username+"&masking_key="+masking_key+"&timestamp="+timestamp+"&format=json&sign="+sign;
        ///任务执行
     //private static String apiURL = 
    //"http://localhost:8080/hdm/maskingTask/taskExecute.do?username="+username+"&masking_key="+masking_key+"&timestamp="+timestamp+"&format=json&sign="+sign; 
        //任务状态查询
     // private static String apiURL = "http://localhost:8080/hdm/maskingTask/taskStatus.do?username="+username+"&masking_key=" +masking_key+
      //		"&timestamp="+timestamp+"&format=json&sign="+sign; 
    	
    	
    	  //String[] properyies = {"./properties/test.properties","URL","USERNAME"};
    	String[] properyies = {"./properties/test.properties","URL","USERNAME"};
		  
    	  Map resultMap = null;
		  
		  try {
			  PropertyUtils propertyUtils = new PropertyUtils();
			  
			  resultMap =	propertyUtils.readResults(properyies);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			System.out.println("读取配置文件异常!!"+e.getMessage());
			e.printStackTrace();
			return;
		}
    	
		apiURL = (String)resultMap.get("URL");
		username = (String)resultMap.get("USERNAME");
		
		sign= Md5(username+masking_key+timestamp+format+SESSIONKEY);
		
		apiURL = apiURL+"?username="+username+"&masking_key=" +masking_key+		"&timestamp="+timestamp+"&format=json&sign="+sign;
		
		System.out.println(">>apiURL==:"+apiURL);
    	
       // APIHttpClient ac = new APIHttpClient(apiURL);  
		apiURL = "http://localhost:8080/hdm/autoTask/autoTask.do?dsdcode=程推";
		 APIHttpClient ac = new APIHttpClient(apiURL);
        JsonArray arry = new JsonArray();  
        JsonObject j = new JsonObject(); 
        if(true){
        	j.addProperty("maskingTaskId", "");
            j.addProperty("databasetype", "ORACLE");  
            j.addProperty("tasktype", "水电费"); 
            j.addProperty("taskstatus", ""); 
            j.addProperty("startTime", "2010-10-10"); 
            j.addProperty("endTime", ""); 
            arry.add(j);  
            System.out.println(ac.post(arry.toString())); 
        }else if(apiURL.contains("search")){   
//        j.addProperty("maskingTaskId", "b5bbed68cff74a1f94f880911d3764c3,af6872471acd4c77b219e4fe1096873b,d48a185b4a874ad8a1aa506f93deb8c6"); 
    	 
       //  j.addProperty("maskingTaskId", "d48a185b4a874ad8a1aa506f93deb8c6");
    	j.addProperty("maskingTaskId", "");
        j.addProperty("databasetype", "ORACLE");  
        j.addProperty("tasktype", ""); 
        j.addProperty("taskstatus", ""); 
        j.addProperty("startTime", "2010-10-10"); 
        j.addProperty("endTime", ""); 
        arry.add(j);  
        System.out.println(ac.post(arry.toString())); 
     }else if(apiURL.contains("Execute")){       
        /////taskExecute/////////////////
//        data={"maskingTaskId":"407473d433e871de861cf818aa1405a1","scameName":"user1,user2","tableName":"table1,table2","runType":"start",

        JsonObject datatarget = new JsonObject();  
        datatarget.addProperty("ip", "192.168.1.204");
        datatarget.addProperty("dataname", "orcl");
        datatarget.addProperty("datatype", "oracle");
        datatarget.addProperty("username", "wyxt_1");
        datatarget.addProperty("password", "wyxt_1");
        datatarget.addProperty("port", "1521");
        datatarget.addProperty("rac", " ");
        j.addProperty("datatarget",datatarget+""); 
///        j.addProperty("maskingTaskId", "c4e9987629874b088111c58e83e4456d");  
        j.addProperty("maskingTaskId", "de6b389e56b34bbdbebcfc3253666ead");  
        j.addProperty("scameName", "YUW_TEST32"); 
        j.addProperty("tableName", "YUW_GUIDANG_TEST4,YUW_GUIDANG_TEST3,TEST_NULL_DATE2"); 
       // j.addProperty("runType", "restart"); 
        j.addProperty("runType", "start"); 
        arry.add(j);  
        System.out.println(ac.post(arry.toString()));  
//        
     }else if(apiURL.contains("taskStatus")){       
        
     ///taskStatus/////////////////////////////
//        data={"maskingTaskId":"407473d433e871de861cf818aa1405a1", "scameName":"user1,user2","tableName":"table1,table2"}       

        j.addProperty("maskingTaskId", "4dd27eb4d6334c3b989a46f02f5ca731"); 
       // j.addProperty("scameName", "user1,user2");  
       // j.addProperty("tableName", "SC01_BK20120718,SC01_BK20120428"); 
        j.addProperty("scameName", "YUW_TEST32");  
        j.addProperty("tableName", "YUW_CLOB_TEST2");
        arry.add(j);  
        System.out.println(ac.post(arry.toString()));  
        
     }       
    }  
  
    /** 
     * 0.成功 1.执行方法失败 2.协议错误 3.网络错误 
     *  
     * @return the status 
     */  
    public int getStatus() {  
        return status;  
    }  
  
    /** 
     * @param status 
     *            the status to set 
     */  
    public void setStatus(int status) {  
        this.status = status;  
    }  
  
    /** 
     * @return the startTime 
     */  
    public long getStartTime() {  
        return startTime;  
    }  
  
    /** 
     * @return the endTime 
     */  
    public long getEndTime() {  
        return endTime;  
    }  
    
    

    private static String Md5(String str) {
		MessageDigest md5 = null;
		StringBuilder sb = new StringBuilder(40);
		try {
			str = java.net.URLEncoder.encode(str, "utf-8");
			md5 = MessageDigest.getInstance("MD5");
			byte[] bs = md5.digest(str.getBytes("UTF-8"));
			for (byte x : bs) {
				if ((x & 0xff) >> 4 == 0) {
					sb.append("0").append(Integer.toHexString(x & 0xff));
				} else {
					sb.append(Integer.toHexString(x & 0xff));
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return sb.toString();
	}
    
}
