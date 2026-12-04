package com.zhhr.controller_http;
import java.io.IOException;  
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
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
public class BJWebserviceCreateOrgs {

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
  private static String apiURL = "http://10.160.42.94:8080/idp/oauth2/getUserInfo?access_token=xxxxxx&client_id=xxxxxx"; 
  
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
    public BJWebserviceCreateOrgs(String url) {  
  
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
        logger.info("请求parameters:" + parameters);  
  
        if (method != null & parameters != null  
                && !"".equals(parameters.trim())) {  
            try {  
  
                // 建立一个NameValuePair数组，用于存储欲传送的参数  
              //  method.addHeader("Content-type","application/json; charset=utf-8");  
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
    	//apiURL.append("");
    	
    //	String apiURL =""
    	
    	
    	/**
    	 * {
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"bimRemoteUser": "BIMadmin",
		"bimRemotePwd": "password",
			"orgName": "集团信息中心",
		"dept_code": "001", 
		" orgId": "001001", 
		    ......
		}
		*
		*成功：
			{
				"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
				"orgId": "0000011",
				"resultCode": "0",
				"message": "success"
			}
			失败：
			{
				"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
				"resultCode": "500",
				"message": "报错信息自定义"
			}
    	 */
		
	//	apiURL = apiURL+"?username="+username+"&masking_key=" +masking_key+		"&timestamp="+timestamp+"&format=json&sign="+sign;
    	 StringBuffer sbf = new StringBuffer();
         sbf.append("{\"bimRequestId\": \"9e928d12ec8a4c1bb75283b8df71308d\",");
         sbf.append("\"bimRemotePwd\": \"password\",");
         sbf.append("\"bimRemoteUser\": \"MDSadmin\",");
         sbf.append("\"orgName\": \"开发部门2\",");
         sbf.append("\"orgId\": \"0110652\",");
         sbf.append("\"dept_code\": \"0110651\",");
         sbf.append("\"DESCRIPTION\": \"DESCRIPTION\",");
         sbf.append("\"ATTRIBUTE1\": \"ATTRIBUTE1\",");
         sbf.append("\"ATTRIBUTE2\": \"ATTRIBUTE2\"");
         sbf.append("}");
			
			System.out.println("http://10.160.112.63:8080/hdm/sys/users/OrgCreateService.do?entity="+sbf);
			
			//apiURL.append("http://10.160.112.63:8080/hdm/sys/users/OrgCreateService.do?entity="+URLEncoder.encode(sbf.toString(),"UTF-8"));
			apiURL.append("http://10.160.112.63:8080/hdm/sys/users/OrgCreateService.do");
		
		System.out.println(">>apiURL==:"+apiURL);
    	
        BJWebserviceCreateOrgs ac = new BJWebserviceCreateOrgs(apiURL.toString());  
        JsonArray arry = new JsonArray();  
        JsonObject j = new JsonObject();  
        
//        j.addProperty("maskingTaskId", "b5bbed68cff74a1f94f880911d3764c3,af6872471acd4c77b219e4fe1096873b,d48a185b4a874ad8a1aa506f93deb8c6"); 
    	 
         j.addProperty("bimRequestId", "d48a185b4a874ad8a1aa506f93deb8c6");
         j.addProperty("bimRemotePwd", "password");
         j.addProperty("bimRemoteUser", "MDSadmin");
         j.addProperty("orgName", "开发部门2");
         j.addProperty("orgId", "0110652");
         j.addProperty("dept_code", "0110652");
         j.addProperty("DESCRIPTION", "DESCRIPTION");
         j.addProperty("ATTRIBUTE1", "ATTRIBUTE1");
         j.addProperty("ATTRIBUTE2", "ATTRIBUTE1");
        arry.add(j);  
        System.out.println("组织机构查询!!");  
        System.out.println(ac.post(arry.toString())); 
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
