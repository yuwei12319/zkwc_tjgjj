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
public class HttpgetCode {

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
 //private static String apiURL = 
//"http://localhost:8080/hdm/maskingTask/taskExecute.do?username="+username+"&masking_key="+masking_key+"&timestamp="+timestamp+"&format=json&sign="+sign; 
    //任务状态查询
  private static String apiURL = "http://10.160.42.96:8083/bim-server/api/rest/management/ExtApiMgmtAuthService/login?loginId=bim&secretKey=P@ssw0rd";
  
  //apiURL.append("http://10.160.42.94:8080/idp/oauth2/getToken?client_id=oauthdemo&");
	//apiURL.append("client_secret=474efcb35eae46eea85d5b09f006a2ec&code=63f59e13a9154bbbb31038f23553c5ce&grant_type=authorization_code");
  
  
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
    public HttpgetCode(String url) {  
  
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
      //  logger.info("parameters:" + parameters);  
  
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
                  
             //   logger.info("statusCode:" + statusCode);  
              //  logger.info("调用API 花费时间(单位：毫秒)：" + (endTime - startTime));  
                System.out.println("调用API 花费时间(单位：毫秒)：" + (endTime - startTime));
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
              //  logger.info("调用接口状态：" + status);  
            }  
  
        }  
        return body;  
    }  
  
    public static void main(String[] args) {  
    	
    	System.out.println("执行http请求!!");
    	
    	
    	/**
    	 * 
    	 * 可通过WebService接口调用工具。请求模式为POST请求模式。
1)	接口地址：http://10.160.42.94:8080/idp/oauth2/getToken

2)	测试应用信息：
client_id=oauthdemo
client_secret=474efcb35eae46eea85d5b09f006a2ec
3)	示例url：
http://10.160.42.94:8080/idp/oauth2/getToken?client_id=oauthdemo&client_secret=474efcb35eae46eea85d5b09f006a2ec&code=63f59e13a9154bbbb31038f23553c5ce&grant_type=authorization_code
    	 * 
    	 */
    	StringBuffer apiURL = new StringBuffer();
    //	apiURL.append("http://10.160.42.94:8080/idp/oauth2/authorize?client_id=oauthdemo&");
    //	apiURL.append("redirect_uri=http://www.baidu.com&response_type=code&state=123");
    	
    	apiURL.append("http://10.160.42.94:8080/idp/oauth2/getToken");
    	apiURL.append("?client_id=oauthdemo&client_secret=474efcb35eae46eea85d5b09f006a2ec");
    	apiURL.append("&code=ese3edf4d5f4d24g55634dfe&grant_type=authorization_code");
    	
    //	String apiURL =""
    	
    	
    	  //String[] properyies = {"./properties/test.properties","URL","USERNAME"}
    	String[] properyies = {"./properties/http_test.properties",
    			"URL","USERNAME","taskStatus_maskingTaskId",
    			"taskExecute_maskingTaskId","search_maskingTaskId",
    			"databasetype","tasktype","taskstatus","startTime","endTime",
    			"taskStatus_scameName","taskStatus_tableName","runType","rac","port","password","username",
    			"datatype","dataname","ip","taskExecute_scameName","taskExecute_tableName"};
    	//  Map resultMap = null;
		  /*try {
			  PropertyUtils propertyUtils = new PropertyUtils();
			  resultMap =	propertyUtils.readResults(properyies);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			System.out.println("读取配置文件异常!!"+e.getMessage());
			e.printStackTrace();
			return;
		}*/
		//apiURL = (String)resultMap.get("URL");
		
	//	apiURL = apiURL+"?username="+username+"&masking_key=" +masking_key+		"&timestamp="+timestamp+"&format=json&sign="+sign;
		
		System.out.println(">>apiURL==:"+apiURL);
    	
        HttpgetCode ac = new HttpgetCode(apiURL.toString());  
        JsonArray arry = new JsonArray();  
        JsonObject j = new JsonObject();  
        
      /*  "client_id":"oauthdemo",
        "client_secret":"474efcb35eae46eea85d5b09f006a2ec",
        "code":"ese3edf4d5f4d24g55634dfe",
        "grant_type":"authorization_code"*/
        
       j.addProperty("client_id", "oauthdemo");
        j.addProperty("client_secret", "474efcb35eae46eea85d5b09f006a2ec");
         j.addProperty("code", "ese3edf4d5f4d24g55634dfe");
        j.addProperty("grant_type", "authorization_code");
        
        
//        j.addProperty("maskingTaskId", "b5bbed68cff74a1f94f880911d3764c3,af6872471acd4c77b219e4fe1096873b,d48a185b4a874ad8a1aa506f93deb8c6"); 
    	 
       //  j.addProperty("maskingTaskId", "d48a185b4a874ad8a1aa506f93deb8c6");
        arry.add(j);  
        //System.out.println("任务列表查询!!");  
        System.out.println("返回信息："+ac.post(arry.toString())); 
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
