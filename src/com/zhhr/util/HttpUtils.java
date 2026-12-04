package com.zhhr.util; 

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import org.apache.commons.codec.binary.Base64;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.client.HttpClient;
import org.apache.log4j.Logger;

import java.io.InputStream;
import java.net.InetAddress;
import java.net.URLEncoder;
import java.net.UnknownHostException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.message.BasicHeader;
import org.apache.http.protocol.HTTP;

import com.zhhr.controller.BaseController;
import com.zhhr.entity_http.JsonBean;
import com.zhhr.entity_http.OutputTask;
import com.zhhr.entity_http.ResultData;
import com.zhhr.entity_http.Resultmsg;
import com.zhhr.util.json.JSONSerializer;
/**
 * 用于模拟HTTP请求中GET/POST方式 
 * @author landa
 *
 */
public class HttpUtils {
	private static Logger logger = Logger.getLogger(HttpUtils.class);  
	/** 
     * 发送GET请求 
     *  
     * @param url 
     *            目的地址 
     * @param parameters 
     *            请求参数，Map类型。 
     * @return 远程响应结果 
     */  
    public static String sendGet(String url, Map<String, String> parameters) { 
        String result="";
        BufferedReader in = null;// 读取响应输入流  
        StringBuffer sb = new StringBuffer();// 存储参数  
        String params = "";// 编码之后的参数
        try {
            // 编码请求参数  
            if(parameters.size()>=1){
                for (String name : parameters.keySet()) {  
                    sb.append(name).append("=").append(  
                            java.net.URLEncoder.encode(parameters.get(name),  
                                    "UTF-8")).append("&");  
                }  
                String temp_params = sb.toString();  
                params = temp_params.substring(0, temp_params.length() - 1);  
            }
            String full_url = url + "?" + params; 
            System.out.println(full_url); 
            // 创建URL对象  
            java.net.URL connURL = new java.net.URL(full_url);  
            // 打开URL连接  
            java.net.HttpURLConnection httpConn = (java.net.HttpURLConnection) connURL  
                    .openConnection();  
            // 设置通用属性  
            httpConn.setRequestProperty("Accept", "*/*");  
            httpConn.setRequestProperty("Connection", "Keep-Alive");  
            httpConn.setRequestProperty("User-Agent",  
                    "Mozilla/4.0 (compatible; MSIE 8.0; Windows NT 6.1)");  
            // 建立实际的连接  
            httpConn.connect();  
            // 响应头部获取  
            Map<String, List<String>> headers = httpConn.getHeaderFields();  
            // 遍历所有的响应头字段  
            for (String key : headers.keySet()) {  
                System.out.println(key + "\t：\t" + headers.get(key));  
            }  
            // 定义BufferedReader输入流来读取URL的响应,并设置编码方式  
            in = new BufferedReader(new InputStreamReader(httpConn  
                    .getInputStream(), "UTF-8"));  
            String line;  
            // 读取返回的内容  
            while ((line = in.readLine()) != null) {  
                result += line;  
            }  
        } catch (Exception e) {
            e.printStackTrace();
        }finally{
            try {  
                if (in != null) {  
                    in.close();  
                }  
            } catch (IOException ex) {  
                ex.printStackTrace();  
            }  
        }
        return result ;
    }  
  
    /** 
     * 发送POST请求 
     *  
     * @param url 
     *            目的地址 
     * @param parameters 
     *            请求参数，json类型。 
     * @return 远程响应结果  返回值 JSONArray
     */  
    public static JSONArray sendPost(String url, JSONArray jsona) {  
    	
    	HttpClient client = new DefaultHttpClient();
        HttpPost post = new HttpPost(url);
        logger.info(url);
        post.setHeader("Content-Type", "application/json");
        post.setHeader("tokenId","hhzhtFnamRXwv5eGYMErfy6tsGbRXfC4zU+U4ofXi7tDWFOkY9dPaIyoIV53MmAyzgaojk4JISv/4UPl1HO3yCSZuo/crxJ+HWfxCwXi7AT4+XrLg+c3JeVquHJuWP/AFBtVxaYHhOdlSBg0A0bnMBkJ6/vvveE6zzMX9h3iYso");
//        post.addHeader("Authorization", "Basic YWRtaW46");
        JSONArray jn = null;
        
        try {
        	logger.info(jsona.toString());
            StringEntity s = new StringEntity(base64Encrypt(jsona.toString()), "utf-8");
            s.setContentEncoding(new BasicHeader(HTTP.CONTENT_TYPE,
                    "application/json"));
            post.setEntity(s);

            // 发送请求
            HttpResponse httpResponse = client.execute(post);

            // 获取响应输入流
            InputStream inStream = httpResponse.getEntity().getContent();
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    inStream, "utf-8"));
            StringBuilder strber = new StringBuilder();
            String line = null;
            while ((line = reader.readLine()) != null)
                strber.append(line + "\n");
            inStream.close();
            String destr = base64Decrypt(strber.toString());
            jn =  JSONArray.fromObject(destr);
            logger.info(jn);
        } catch (Exception e) {
        	logger.error(e);
        	logger.error("请求异常，接口错误！");//1:请求异常，接口错误
            throw new RuntimeException("请求异常，接口错误！");
        }

        return jn;
    }

    /**
     * 发送Post请求
     * @param url
     * @return JSONObject
     */
    public static JSONObject sendPost(String url) {
        logger.info("Query url: " + url);
        HttpClient client = new DefaultHttpClient();
        HttpPost post = new HttpPost(url);
        JSONObject jn = null;
        try {
            // 发送请求
            HttpResponse httpResponse = client.execute(post);
            // 获取响应输入流
            InputStream inStream = httpResponse.getEntity().getContent();
            BufferedReader reader = new BufferedReader(new InputStreamReader(inStream, StandardCharsets.UTF_8));
            StringBuilder buffer = new StringBuilder();
            String line = null;
            while ((line = reader.readLine()) != null) {
                buffer.append(line).append("\n");
            }
            String str = buffer.toString();
            logger.info("Return json " + str);
            if(StringUtils.isNotBlank(str)) {
                jn = JSONObject.fromObject(str);
            }
            reader.close();
            inStream.close();
        } catch (Exception e) {
            logger.error("Post请求异常", e);
        }
        return jn;
    }

    /** 
     * 发送POST请求 
     *  
     * @param url 
     *            目的地址 
     * @param parameters 
     *            请求参数，json类型。 
     * @return 远程响应结果  返回值 无
     */  
    public static void sendPost1(String url, JSONArray jsona) {
    	
    	HttpClient client = new DefaultHttpClient();
        HttpPost post = new HttpPost(url);
        
        post.setHeader("Content-Type", "application/json");
//        post.addHeader("Authorization", "Basic YWRtaW46");
        try {

            StringEntity s = new StringEntity(base64Encrypt(jsona.toString()), "utf-8");
            s.setContentEncoding(new BasicHeader(HTTP.CONTENT_TYPE,
                    "application/json"));
            post.setEntity(s);

            // 发送请求
            HttpResponse httpResponse = client.execute(post);

            // 获取响应输入流
            InputStream inStream = httpResponse.getEntity().getContent();
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    inStream, "utf-8"));
            StringBuilder strber = new StringBuilder();
            String line = null;
            while ((line = reader.readLine()) != null)
                strber.append(line + "\n");
            inStream.close();
            logger.info(strber);
        } catch (Exception e) {
            logger.error("请求异常，接口错误！");
            logger.error(e);
            throw new RuntimeException(e);
        }
    }
    public static String sendPost2(String url, String json) {

        HttpClient client = new DefaultHttpClient();
        HttpPost post = new HttpPost(url);

        post.setHeader("Content-Type", "application/json");
//        post.addHeader("Authorization", "Basic YWRtaW46");
        StringBuilder strber = new StringBuilder();
        try {

            StringEntity s = new StringEntity(json, "utf-8");
            s.setContentEncoding(new BasicHeader(HTTP.CONTENT_TYPE,
                    "application/json"));
            post.setEntity(s);

            // 发送请求
            HttpResponse httpResponse = client.execute(post);

            // 获取响应输入流
            InputStream inStream = httpResponse.getEntity().getContent();
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    inStream, "utf-8"));

            String line = null;
            while ((line = reader.readLine()) != null)
                strber.append(line + "\n");
            inStream.close();
            logger.info(strber);
        } catch (Exception e) {
            logger.error("请求异常，接口错误！");
            logger.error(e);
            throw new RuntimeException(e);
        }
        return strber.toString();
    }
    /**
     * base64编码
     * @param str
     * @return
     */
    public static String base64Encrypt(String text){
    	try{
    		final Base64 base64 = new Base64();
//        	final String text = "字串文字";
        	final byte[] textByte = text.getBytes("UTF-8");
        	//编码
        	final String encodedText = base64.encodeToString(textByte);
        	//System.out.println(encodedText);
        	return encodedText;
    	}catch(Exception e){
    		return text;
    	}
    	
    }
    /**
     * base64解码
     * @param str
     * @return
     */
    public static String base64Decrypt(String encodedText){
    	try{
    		final Base64 base64 = new Base64();
        	//解码
        	String decodedText = new String(base64.decode(encodedText), "UTF-8");
        	System.out.println(new String(base64.decode(encodedText), "UTF-8"));
        	return decodedText;
    	}catch(Exception e){
    		return encodedText;
    	}
    	
    }
    /** 
     * 主函数，测试请求 
     *  
     * @param args 
     */  
    public static void main(String[] args) {  
    	
    	
    	System.out.println("啊啊	阿萨德sad	asd	".split("/t",-1).length);
    	
    	
//    	JSONObject jsobj = new JSONObject(); 
//    	jsobj.put("name", "sarin"); 
//    	JSONArray jsoba = new JSONArray(); 
//    	jsoba.add(jsobj);
//        String result =sendGet("http://localhost:8080/hdm/HelloWorld", base64Encrypt(jsoba)); 
//        JSONArray result =sendPost("http://172.27.4.15:8080/SN_InterFace_Lotter/page/task/json/com.task.lotter/ticket_quest", jsoba);
//        System.out.println(result); 
    	
    	String aa =URLEncoder.encode("{\"fullname\":\"测试1\",\"username\":\"000019\",\"userId\":\"000019\"}");
    	// String Url = 	"http://10.160.112.65:8080/hdm/sys/users/bj_main.do?code=123&entity="+aa;
    	
    	StringBuffer Url = new StringBuffer(); 	
    	Url.append("http://10.160.42.96:8083/bim-server/api/rest/management/ExtApiMgmtTargetAccountService/add?");
    	Url.append("token=D4E9917E-E2BB-4196-9D2F-2D653DAFEBC2&systemCode=DMS");
    	Url.append("&entity="+aa);
    	
    	// "&entity={\"fullname\":\"测试1\",\"username\":\"000019\",\"userId\":\"000019\"}";
   //	 "&entity={fullname:测试1,username:000019,userId:000019}";
   //	 "&entity={fullname：测试1,username：000019,userId：000019}";
   //	 "&entity={fullname测试1,username000019,userId000019}";
   //	 "&entity={fullname测试1username000019userId000019}";
   //   	 "&entity=fullname测试1username000019userId000019";
   //   	 "&entity=\{\}";
	   
	   //&entity={"fullname":"测试1","username":"000019","userId":"000019"}
   	   HttpUtils httpUtils = new HttpUtils();
   
   net.sf.json.JSONObject jsobj = new JSONObject();
   
   jsobj.put("fullname", "测试1");
   jsobj.put("username", "000019");
   jsobj.put("userId", "000019");
   
   JSONArray jsona = new JSONArray();
	jsona.add(jsobj);
	
//	jsobj.put("customer", user.getUserName());//申请者
//	jsobj.put("customer", "yzq001");
	//jsobj.put("customer", userLogin);
	
//	"fullname":"测试1","username":"000019","userId":"000019"
	
   httpUtils.sendbjPost(Url.toString(),jsona);
    	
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
    
    public static void retJsonObject(HttpServletResponse response,String dataMsg,List<OutputTask> taskList,
    		String stat,String code,String resultMsg){
    	try{
    		logger.info("retJsonObject()!!!!!!!!!!!!!");
    		ResultData resultData = new ResultData();
    		resultData.setMsg(dataMsg);
    		resultData.setTaskList(taskList);
    		resultData.setStat(stat);
    		Resultmsg resultmsg = new Resultmsg();
    		resultmsg.setCode(code);
    		resultmsg.setMsg(resultMsg);
    		JsonBean JsonBean = new JsonBean();
    		JsonBean.setResultData(resultData);
    		JsonBean.setResultmsg(resultmsg);
    		response.setContentType("text/html;charset=UTF-8");
    		BaseController BaseController = new BaseController();
    		BaseController.outString(JSONSerializer.serialize(JsonBean));
    	}catch(Exception e){
    		e.printStackTrace();
    	}
    	
    }
    /** 
     * 获取用户真实IP地址，不使用request.getRemoteAddr()的原因是有可能用户使用了代理软件方式避免真实IP地址, 
     * 可是，如果通过了多级反向代理的话，X-Forwarded-For的值并不止一个，而是一串IP值 
     *  
     * @return ip
     */
    public static String getIpAddr(HttpServletRequest request) {
        String ip = request.getHeader("x-forwarded-for"); 
        if (ip != null && ip.length() != 0 && !"unknown".equalsIgnoreCase(ip)) {  
            // 多次反向代理后会有多个ip值，第一个ip才是真实ip
            if( ip.indexOf(",")!=-1 ){
                ip = ip.split(",")[0];
            }
        }  
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {  
            ip = request.getHeader("Proxy-Client-IP");  
        }  
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {  
            ip = request.getHeader("WL-Proxy-Client-IP");  
        }  
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {  
            ip = request.getHeader("HTTP_CLIENT_IP");  
        }  
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {  
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");  
        }  
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {  
            ip = request.getHeader("X-Real-IP");  
        }  
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {  
            ip = request.getRemoteAddr();  
        } 
        return ip;  
    }
    
    /**
	 *    获取本机ip
	 * @return
	 */
	public static String getLocalIP() {
		//是否启用分布式脱敏 
		String ip = null;
			InetAddress address = null;
			try {
				address = InetAddress.getLocalHost();
				ip=address.getHostAddress();
			} catch (UnknownHostException e) {
				logger.error("获取本机ip地址失败！");
				e.printStackTrace();
			}
		return ip;
	}
	
	
	public static JSONObject getJson(){
		JSONObject EventTraceInput = new JSONObject();
		
		EventTraceInput.put("fullname","测试1");
		EventTraceInput.put("username","000019");
		EventTraceInput.put("userId","000019");
		
		JSONArray eventFile = new JSONArray();
		JSONObject file1 = new JSONObject();
		file1.put("userId","000019");
		eventFile.add(file1);
		//EventTraceInput.put("entity", eventFile);
		EventTraceInput.put("code", eventFile);
		
		
		return EventTraceInput;
		
	}
	
	 public static JSONArray sendbjPost(String url, JSONArray jsona) {  
	    	
	    	HttpClient client = new DefaultHttpClient();
	        HttpPost post = new HttpPost(url);
	        logger.info(url);
	        //Content-type= application/x-www-form-urlencoded
	        //post.setHeader("Content-Type", "application/x-www-form-urlencoded");
	        post.setHeader("Content-Type", "application/json");
	     //  post.setHeader("tokenId","hhzhtFnamRXwv5eGYMErfy6tsGbRXfC4zU+U4ofXi7tDWFOkY9dPaIyoIV53MmAyzgaojk4JISv/4UPl1HO3yCSZuo/crxJ+HWfxCwXi7AT4+XrLg+c3JeVquHJuWP/AFBtVxaYHhOdlSBg0A0bnMBkJ6/vvveE6zzMX9h3iYso");
//	        post.addHeader("Authorization", "Basic YWRtaW46");
	        JSONArray jn = null;
	        
	        try {
	        	logger.info(jsona.toString());
	        //    StringEntity s = new StringEntity(base64Encrypt(jsona.toString()), "utf-8");
	            //StringEntity s = new StringEntity(jsona.toString(), "UTF-8");
	            
	            
	            StringEntity s = new StringEntity(getJson().toString(), "UTF-8");
	            
	            
	            
	            //s.setContentEncoding(new BasicHeader(HTTP.CONTENT_TYPE,"application/x-www-form-urlencoded"));
	            s.setContentEncoding(new BasicHeader(HTTP.CONTENT_TYPE,"application/json"));
	          //  post.addHeader("entity", jsona.toString());
	            post.setEntity(s);

	          /*  org.apache.commons.httpclient.params.HttpParams params =  new rg.apache.commons.httpclient.params.HttpParams();
	            params.setParameter("entity", "{\"fullname\":\"测试1\",\"username\":\"000019\",\"userId\":\"000019\"}");
	            
	            post.setParams((org.apache.http.params.HttpParams) params);*/

	            
	            // 发送请求
	            HttpResponse httpResponse = client.execute(post);

	            // 获取响应输入流
	            InputStream inStream = httpResponse.getEntity().getContent();
	            BufferedReader reader = new BufferedReader(new InputStreamReader(
	                    inStream, "UTF-8"));
	            StringBuilder strber = new StringBuilder();
	            String line = null;
	            while ((line = reader.readLine()) != null)
	                strber.append(line + "\n");
	            inStream.close();
	           // String destr = base64Decrypt(strber.toString());
	          //  jn =  JSONArray.fromObject(destr);
	            logger.info(strber);
	        } catch (Exception e) {
	        	e.printStackTrace();
	        	logger.error(e);
	        	logger.error("请求异常，接口错误！");//1:请求异常，接口错误
	            throw new RuntimeException("请求异常，接口错误！");
	        }

	        return jn;
	    }

    /**
     * 发送POST请求
     *
     * @param url
     *            目的地址
     * @param parameters
     *            请求参数，json类型。
     * @return 远程响应结果  返回值 JSONArray
     */
    public static String sendPostVP(String url, JSONArray jsona,String token) {

        HttpClient client = new DefaultHttpClient();

        HttpPost post = new HttpPost(url);
        logger.info(url);
        post.setHeader("Content-Type", "application/json");
        post.setHeader("token",token);
//        post.addHeader("Authorization", "Basic YWRtaW46");
        JSONArray jn = null;
        StringBuffer strber = new StringBuffer();
        try {
           // logger.info(jsona.toString());
            StringBuffer json = new StringBuffer();
            json.append("{  \"head\": {    \"areaCode\": \"0000\",    \"consumerId\": \"BMS20230522\",");
            json.append("\"consumerSeqNo\": \"ABMS202684746182463\",    \"tranCode\": \"1\",    \"tranDate\": \"20230522\",    \"tranTimestamp\": \"050302\",");
            json.append("\"versionId\": \"001\"  },");
            json.append("\"body\": {    \"changeId\": \"\",    \"ticketId\": \"\",    \"status\": \"\"  } }");
         /*
{  "head": {    "areaCode": "0000",    "consumerId": "BMS20230522",
"consumerSeqNo": "ABMS202684746182463",    "tranCode": "1",    "tranDate": "20230522",    "tranTimestamp": "050302",
"versionId": "001"  },
"body": {    "changeId": "",    "ticketId": "",    "status": ""  } }

                */
System.out.println(json.toString());
          //  StringEntity s = new StringEntity(base64Encrypt(json.toString()), "utf-8");
            StringEntity s = new StringEntity(json.toString(), "utf-8");
            s.setContentEncoding(new BasicHeader(HTTP.CONTENT_TYPE,
                    "application/json"));
            post.setEntity(s);

            // 发送请求
            HttpResponse httpResponse = client.execute(post);

            // 获取响应输入流
            InputStream inStream = httpResponse.getEntity().getContent();
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    inStream, "utf-8"));

            String line = null;
            while ((line = reader.readLine()) != null)
                strber.append(line + "\n");
            inStream.close();
         //   System.out.println(strber.toString());
           // String destr = base64Decrypt(strber.toString());
           // System.out.println(destr);
            //  jn =  JSONArray.fromObject(destr);
//            logger.info(jn);
        } catch (Exception e) {
            e.printStackTrace();
            logger.error(e);
            logger.error("请求异常，接口错误！");//1:请求异常，接口错误
            throw new RuntimeException("请求异常，接口错误！");
        }

        return strber.toString();
    }


    public static String filterJSKeyword(String input) {
        if(input != null) {
            return input.replaceAll("alert", "").replaceAll("ALERT", "").
                    replaceAll("function", "").replaceAll("FUNCTION", "").
                    replaceAll("href", "").replaceAll("HREF", "").
                    replaceAll("iframe", "").replaceAll("IFRAME", "").
                    replaceAll("<script>", "").replaceAll("<SCRIPT>", "").
                    replaceAll("</script>", "").replaceAll("</SCRIPT>", "").
                    replaceAll(">", "&gt;").replaceAll("<", "&lt;");
        }
        return input;
    }
}
