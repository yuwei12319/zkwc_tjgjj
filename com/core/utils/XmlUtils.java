package com.core.utils;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.dom4j.Attribute;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.SAXReader;
import org.dom4j.io.XMLWriter;

import com.core.scan.ScanUtil;
//import com.jcraft.jsch.Logger;

import org.apache.log4j.Logger;

/**
 * xml工具类
 * @author yuw
 *
 */

public class XmlUtils {
	
	private static Logger logger = Logger.getLogger(XmlUtils.class);  
	
	
	public static void main(String[] arg) throws DocumentException{
		/**
		 * <?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.zhhr.dao.UsersMapper">
  <resultMap id="BaseResultMap" type="com.zhhr.entity.Users">
    <id column="USER_ID" jdbcType="VARCHAR" property="userId" />
    <result column="张三" jdbcType="北京市昌平区" property="13141088610" />
    <result column="李四" jdbcType="上海市红桥区" property="13391594346" />
    <result column="王五" jdbcType="吉林省吉林市" property="18898787678" />
    <result column="刘花湖" jdbcType="吉林省延吉市" property="15578989898" />
    <result column="张华换" jdbcType="安徽省合肥市" property="15687956789" />
    <result column="刘玉华" jdbcType="山东省青岛市" property="13843256870" />
    <result column="张媛媛" jdbcType="TIMESTAMP" property="13876787788" />
    <result column="刘晓华" jdbcType="VARCHAR" property="19989898787" />
    <result column="王欢" jdbcType="VARCHAR" property="13156787656" />
    <result column="李艾" jdbcType="TIMESTAMP" property="13098789876" />
    <result column="齐心" jdbcType="VARCHAR" property="13276765654" />
    <result column="周瑜与" jdbcType="TIMESTAMP" property="13567678987" />
    <result column="王单单" jdbcType="VARCHAR" property="18876765456" />
    <result column="刘丽" jdbcType="VARCHAR" property="18787676565" />
  </resultMap>
  <!-- Manual add -->
  <select id = "queryAllUsers" resultMap="BaseResultMap">
  	 select 
    <include refid="Base_Column_List" />
    from hd_users
  </select>
</mapper>
		 */
		

		
		
		
		
		//getMapByXml(xml.toString());
	}
	
	
	public static String getXmlNodeValue(String xml,String node) {
		
		if(null == xml || xml.trim().equals("")){
			return "";
		}
		
		Document document = null;
		try {
			document = DocumentHelper.parseText(xml);
		
			List<Element> listUserNam = document.selectNodes("//"+node);
		
			for(Element element:listUserNam){
				return element.getText();
			}
		} catch (DocumentException e) {
			// TODO Auto-generated catch block
			return "";
		}
		return null;
	
	}
	
	
	public static Map getMapByXml(String xml) throws DocumentException{
		
		
		xml = StringUtils.getXmlString(xml);//  xml.replaceAll("\r|\n","");
		
		//xml = xml.replace("\n","");
		
		//xml = xml.replace("\r","");
		
		//logger.info("xml:"+xml);
		
		Document document = DocumentHelper.parseText(xml);
		
		Element node=document.getRootElement();//获取根节点    
        Map map = new HashMap();
		
		 getNodes(node,map);//从根节点开始遍历所有节点    
		 
		 return map;
	}


	/**  
     * 递归遍历方法  
     *  
     * @param
     */   
  
    public static void getNodes(Element node,Map map){    
          
      //当前节点的名称、文本内容和属性    
     // node.setText("");  
      
    //  System.out.println(node.getName()+"||"+node.getText());
      
      map.put(node.getName(), node.getText());
      List<Attribute> listAttr=node.attributes();//当前节点的所有属性的list    
      for(Attribute attr:listAttr){//遍历当前节点的所有属性    
          attr.setText("");  
      }    
      //递归遍历当前节点所有的子节点    
      List<Element> listElement=node.elements();//所有一级子节点的list    
      for(Element e:listElement){//遍历所有一级子节点    
          getNodes(e,map);//递归    
      }    
    }   
    /***
     *  判断字符串是否为xml
     * @param
     * @return
     */
    public static boolean isXML(String xmlStr) {
		try {
			if (xmlStr == null) {
				return false;
			} else {
				DocumentHelper.parseText(xmlStr);
			}
		} catch (DocumentException e) {
			return false;
		}
		return true;
	} 
    /***
     *  格式化xml
     * @param xmlStr
     * @return
     * @throws Exception
     */
	  public static String format(String xmlStr) {
		if (isXML(xmlStr)) {
			SAXReader reader = new SAXReader();
			StringReader in = new StringReader(xmlStr);
			Document doc = null;
			try {
				doc = reader.read(in);
				OutputFormat formater = OutputFormat.createPrettyPrint();
				formater.setEncoding("UTF-8");
				formater.setNewLineAfterDeclaration(false);
				StringWriter out = new StringWriter();
				XMLWriter writer = new XMLWriter(out, formater);
				writer.write(doc);
				writer.close();
				return out.toString();
			} catch (DocumentException e) {
				return xmlStr;
			} catch (IOException e) {
				return xmlStr;
			}

		} else {
			return xmlStr;
		}
	}
	  
	  /**
	   * 
	   * @param xml
	   * @return false  校验失败
	   * false  校验成功!
	   */
	  public static boolean examineXml(String xml){
		  
			try {
				Document document = DocumentHelper.parseText(xml);
			} catch (DocumentException e) {
				logger.error("xml校验失败!失败原因:"+e.getMessage());
			//	e.printStackTrace();
				return false;
			
			}
			
			return true;
		
	  }
}