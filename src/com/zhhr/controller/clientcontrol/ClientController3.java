package com.zhhr.controller.clientcontrol;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

//import cn.gov.csrc.cms.entity.UserEntity;
//import cn.gov.csrc.cms.service.UserService;
//import cn.gov.csrc.cms.util.GlobalConstants;
import org.apache.commons.codec.binary.Base64;
import org.apache.log4j.Logger;
/**
 * 客户端登录
 * @version 1.0  
 * @author zhaoxinguo  
 * @created 2014年10月17日
 */
@Controller
@RequestMapping("/controlport3")
public class ClientController3 {
	private static Logger logger = Logger
			.getLogger(ClientController3.class);
	
	private Integer flag;// 返回值(0失败，1成功)
	
//	@Autowired
//	private UserService userService;
	
	/**
	 * (接口登陆)
	 * @param model
	 * @param userName
	 * @param passWd
	 * @return   
	 * @version 1.0  
	 * @created 2014年10月17日
	 */
	@RequestMapping(
            value="/login",
            method = RequestMethod.POST
    )
	public void login(@RequestBody String requestBody,HttpServletRequest request,HttpServletResponse response){
		String string = base64Decrypt(requestBody);
		JSONArray jsona = JSONArray.fromObject(string);
		JSONObject json = (JSONObject)jsona.get(0);  
		logger.info(json); 
		String woNo = json.getString("ticketId");//工单ID
		String flag = json.getString("desenitization_success");//脱敏成功标识
		JSONObject json1 = new JSONObject();  
		JSONArray jsona1 = new JSONArray();
		//返回请求结果
		if(woNo!=null&&"0".equals(flag)){
			json1.put("statusCode", "00");
			json1.put("status", true);
			json1.put("content", "OK");
			jsona1.add(json1);
			json(response,jsona1,"utf-8");
		}else{
			json1.put("statusCode", "01");
			json1.put("status", false);
			json1.put("content", "OK");
			jsona1.add(json1);
			json(response,jsona1,"utf-8");
		}
	}
	
	/** 
	 * 返回JSON格式数据 
	 * @param response 
	 * @param data 待返回的Java对象 
	 * @param encoding 返回JSON字符串的编码格式 
	 */  
	public static void json(HttpServletResponse response, Object data, String encoding){ 
	    //设置编码格式 
	    response.setContentType("text/plain;charset=" + encoding); 
	    response.setCharacterEncoding(encoding); 
	      
	    PrintWriter out = null; 
	    try{ 
	      out = response.getWriter();  
	      String str = base64Encrypt(data.toString());
	      out.write(str); 
	      out.flush(); 
	    }catch(IOException e){ 
	      e.printStackTrace(); 
	    } 
	} 
	/**
     * base64编码
     * @param str
     * @return
     */
    public static String base64Encrypt(String text){
    	try{
    		final Base64 base64 = new Base64();
        	final byte[] textByte = text.getBytes("UTF-8");
        	//编码
        	final String encodedText = base64.encodeToString(textByte);
        	System.out.println(encodedText);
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

	public Integer getFlag() {
		return flag;
	}

	public void setFlag(Integer flag) {
		this.flag = flag;
	}

}
