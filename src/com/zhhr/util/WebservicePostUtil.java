package com.zhhr.util;
import java.io.IOException;  
import java.net.HttpURLConnection;
import java.net.HttpURLConnection;
import java.net.URL;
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
import org.apache.log4j.Logger;
  
import com.alibaba.fastjson.JSONObject;
import com.google.gson.JsonArray;  
import com.google.gson.JsonObject;  
import com.zhhr.entity.Users;
import com.zhhr.util.PropertyUtils;
public class WebservicePostUtil {
	private static Logger logger = Logger.getLogger(WebservicePostUtil.class);  

	private static String username="hengfeng_yuwei";
	private static String masking_key ="HFZHHRWDi7ZKmk6O";
	private static String format = "json";
	
    ///任务执行
    //任务状态查询
  private static String apiURL = "http://10.160.42.94:8080/idp/oauth2/getToken?client_id=oauthdemo&"+
  		"client_secret=474efcb35eae46eea85d5b09f006a2ec&code=876cb2336abd0621957e95da14c372fd&grant_type=authorization_code"; 
  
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
    public WebservicePostUtil(String url) {  
  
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
        System.out.println("json_data=:"+parameters);
        logger.info("parameters:" + parameters);  
  
        if (method != null & parameters != null  
                && !"".equals(parameters.trim())) {  
            try {  
  
                // 建立一个NameValuePair数组，用于存储欲传送的参数  
             //   method.addHeader("Content-type","application/json; charset=utf-8");  
            	   method.addHeader("Content-type","application/x-www-form-urlencoded");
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
            	System.out.println("ERROR网络错误 :"+e.getMessage());
                // 网络错误  
                status = 3;  
            } finally {  
            	System.out.println("INFO调用接口状态：" + status);
                logger.info("调用接口状态：" + status);  
            }  
  
        }  
        return body;  
    }  
  
    
    
  public static void main(String[] args) {  
    	
    	System.out.println("执行http请求!!");
    	
    	StringBuffer apiURL = new StringBuffer();
    	apiURL.append("http://10.160.42.94:8080/idp/oauth2/getToken?client_id=DMS&");
    	apiURL.append("client_secret=c3665b045de94e2bb6bf94385213d4ae&code=d4a2a19e7730001a8a8eff8f7b7a2fa6&grant_type=authorization_code");
		
		System.out.println(">>apiURL==:"+apiURL);
    	
        WebservicePostUtil ac = new WebservicePostUtil(apiURL.toString());  
        JsonArray arry = new JsonArray();  
        JsonObject j = new JsonObject();  
        
        arry.add(j);  
        System.out.println("任务列表查询!!");  
        String jsonStr = ac.post(arry.toString());
        System.out.println(jsonStr); 
        
        
        com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(jsonStr);
        String access_token =  json.getString("access_token");
        String errcode = json.getString("errcode");
        String msg = json.getString("msg");
        String refresh_token = json.getString("refresh_token");
        String uid = json.getString("uid");
        String expires_in = json.getString("expires_in");
        
        System.out.println("access_token=:"+access_token+"|errcode=:"+errcode+"|");
        System.out.println("msg=:"+msg+"|refresh_token=:"+refresh_token+"|");
        System.out.println("uid=:"+uid+"|expires_in=:"+expires_in+"|");
     }
    
    
    public static JSONObject  sendWebService(String apiURL) {  
    	
    	System.out.println("执行http请求!!");
    	logger.info(">>apiURL==:"+apiURL);
    	
		System.out.println(">>apiURL==:"+apiURL);
    	
        WebservicePostUtil ac = new WebservicePostUtil(apiURL.toString());  
        JsonArray arry = new JsonArray();  
        JsonObject j = new JsonObject();  
        
        arry.add(j);  
       // System.out.println("任务列表查询!!");  
        String jsonStr = ac.post(arry.toString());
        logger.info(">>jsonStr==:" + jsonStr);

        if (jsonStr == null || jsonStr.trim().length() == 0) {
            com.alibaba.fastjson.JSONObject error = new com.alibaba.fastjson.JSONObject();
            error.put("resultCode", "9999");
            error.put("message", "调用接口无响应，HTTP状态：" + ac.getStatus());
            logger.error(error.getString("message"));
            return error;
        }

        com.alibaba.fastjson.JSONObject json;
        try {
            json = com.alibaba.fastjson.JSONObject.parseObject(jsonStr);
        } catch (Exception e) {
            logger.error("解析接口响应失败：" + e.getMessage() + "，响应：" + jsonStr);
            com.alibaba.fastjson.JSONObject error = new com.alibaba.fastjson.JSONObject();
            error.put("resultCode", "9999");
            error.put("message", "接口响应格式错误：" + e.getMessage());
            return error;
        }
        if (json == null) {
            json = new com.alibaba.fastjson.JSONObject();
            json.put("resultCode", "9999");
            json.put("message", "接口响应为空");
        }
        String access_token =  json.getString("access_token");
        String errcode = json.getString("errcode");
        String msg = json.getString("msg");
        String refresh_token = json.getString("refresh_token");
        String uid = json.getString("uid");
        String expires_in = json.getString("expires_in");
        
        System.out.println("access_token=:"+access_token+"|errcode=:"+errcode+"|");
        System.out.println("msg=:"+msg+"|refresh_token=:"+refresh_token+"|");
        System.out.println("uid=:"+uid+"|expires_in=:"+expires_in+"|");
        
        return json;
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
    
    
    /** 
     * 调用 API 
     *  
     * @param parameters 
     * @return 
     */  
    public String get(String parameters) {  
        String body = null;  
        System.out.println("json_data=:"+parameters);
        logger.info("parameters:" + parameters);  
  
        if (method != null & parameters != null  
                && !"".equals(parameters.trim())) {  
            try {  
  
                // 建立一个NameValuePair数组，用于存储欲传送的参数  
             //   method.addHeader("Content-type","application/json; charset=utf-8");  
            	   method.addHeader("Content-type","application/x-www-form-urlencoded");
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
            	System.out.println("ERROR网络错误 :"+e.getMessage());
                // 网络错误  
                status = 3;  
            } finally {  
            	System.out.println("INFO调用接口状态：" + status);
                logger.info("调用接口状态：" + status);  
            }  
  
        }  
        return body;  
    }  
    
    
  public static JSONObject  sendWebService(String apiURL,Map<String,String> map) throws Exception{  
    	
    	System.out.println("执行http请求!!");
    	logger.info(">>apiURL==:"+apiURL);
    	
		System.out.println(">>apiURL==:"+apiURL);
    	
        WebservicePostUtil ac = new WebservicePostUtil(apiURL.toString());  
        JsonArray arry = new JsonArray();  
        JsonObject j = new JsonObject();  
        
        StringBuffer entityStr = new StringBuffer();
        
        entityStr.append("{");
        
        if(null!=map){
        	
        	for(Map.Entry<String,String> entry:map.entrySet()){
        		
        		// j.addProperty(entry.getKey(),entry.getValue());
        		
        		entityStr.append("\"").append(entry.getKey()).append("\"");
        		entityStr.append(":").append(entry.getValue()).append("\"");
        		entityStr.append(",");
        		
        	}
        	
        }
        
        entityStr.setLength(entityStr.length()-1);
        entityStr.append("}");
      //  arry.
        arry.add(j);  
     //   j.add(property, value)
        
       // System.out.println("任务列表查询!!");  
        String jsonStr = ac.post(arry.toString());
        System.out.println(jsonStr); 
        logger.info(">>jsonStr==:"+jsonStr);
        
        com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(jsonStr);
        String access_token =  json.getString("access_token");
        String errcode = json.getString("errcode");
        String msg = json.getString("msg");
        String refresh_token = json.getString("refresh_token");
        String uid = json.getString("uid");
        String expires_in = json.getString("expires_in");
        
     //   System.out.println("access_token=:"+access_token+"|errcode=:"+errcode+"|");
     //   System.out.println("msg=:"+msg+"|refresh_token=:"+refresh_token+"|");
      //  System.out.println("uid=:"+uid+"|expires_in=:"+expires_in+"|");
        
        return json;
     }
  
  
  
  
  public static String post(String strURL,String params){
	  try{
		  
		  URL url = new URL(strURL);//创建连接
		  
		  HttpURLConnection connection = (HttpURLConnection)url.openConnection();
		//  connection.se
		  
		  
	  }catch(Exception e){
		  
	  }
	  
	  
	  return null;
  }
    
}
