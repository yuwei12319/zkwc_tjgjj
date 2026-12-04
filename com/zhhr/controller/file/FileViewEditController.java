package com.zhhr.controller.file;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.URLDecoder;

import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import com.zhhr.controller.BaseController;
@Controller
@RequestMapping("file/view")
public class FileViewEditController extends BaseController {
	private static final long serialVersionUID = 1L;
	private static Logger logger = Logger.getLogger(FileViewEditController.class);  
	public String encoding="";
	/**
	 * 文件查看
	 * @since1.0 2017/5/23
	 * @author liujj
	 * @param filePath
	 */
	@RequestMapping("readFile")
	public  void readFile(String filePath){
		 StringBuffer strBuffer = new StringBuffer();
		 File file=null;
		 InputStreamReader read = null;
		try {
			filePath = URLDecoder.decode(filePath,"UTF-8");
			file=new File(filePath);
			encoding=this.codeString(filePath);
			if("GBK".equals(encoding)){
				String os = System.getProperty("os.name");  
				if(os.toLowerCase().startsWith("win")){ 
					encoding="GBK";
				}else if(os != null && os.toLowerCase().indexOf("linux") > -1){
					encoding="utf-8";
				}
			}
			
            if(file.isFile() && file.exists()){ //判断文件是否存在
                read = new InputStreamReader(new FileInputStream(file),encoding);//考虑到编码格式
                BufferedReader bufferedReader = new BufferedReader(read);
                String lineTxt = null;
                int i = 0;
                while((lineTxt = bufferedReader.readLine()) != null){
                	if(i==0){
                		i++;
                	}else{
                		strBuffer.append("\r\n");
                	}
                    strBuffer.append(lineTxt);
                }
                JSONObject json=new JSONObject();
        		json.accumulate("success", "true");
        		json.accumulate("filecontent",strBuffer.toString());
        	    this.outJson(json);
		    }else{
		    	this.easyui_outJsonByErrorMsg("文件路径不存在!");
		    }
	    } catch (Exception e) {
	        this.easyui_outJsonByErrorMsg("读取文件内容出错!");
	        logger.info("读取文件内容出错!"+e.getMessage());
	        e.printStackTrace();
	    }finally {                                                     
            // 关闭流                                                   
            if (read != null) {                                           
                try {                                                   
                	read.close();                                        
                } catch (IOException e) {     
                	logger.info("关闭读文件流出错!"+e.getMessage());
                	read = null;                                          
                }                                                       
            }                                                           
        }   
	}
	/**
	 * 文件修改保存
	 * @since1.0 2017/5/24
	 * @author liujj
	 * @param filePath
	 * @param filecontent
	 */
	@RequestMapping("writeFile")
	public  void writeFile(String filePath,String filecontent){
		BufferedWriter writer = null;  
	        try {        
	        	filePath = URLDecoder.decode(filePath,"UTF-8");
	            writer = new BufferedWriter(  
				        new OutputStreamWriter(  
				                new FileOutputStream(filePath),encoding));  //考虑到编码格式
				writer.write(filecontent);  
        	    this.outJsonByMsg("修改文件内容成功!");
	        } catch (Exception e) { 
	        	this.easyui_outJsonByErrorMsg("修改文件内容出错!");
	        	logger.info("修改文件内容出错!"+e.getMessage());
	        	e.printStackTrace();
	        } finally {                                                     
	            // 关闭流                                                   
	            if (writer != null) {                                           
	                try {                                                   
	                	writer.flush();  
	    				writer.close();                                        
	                } catch (IOException e) {  
	                	logger.info("关闭写文件流出错!"+e.getMessage());
	                	writer = null;                                          
	                }                                                       
	            }                                                           
	        }                                                               
	}
	/**
	 * 文件编码确定
	 * @since1.0 2017/5/25
	 * @author liujj
	 * @param filePath
	 */
	public String codeString(String filePath) throws Exception {
        BufferedInputStream bin = new BufferedInputStream(new FileInputStream(filePath));
        int p = (bin.read() << 8) + bin.read();
        bin.close();
        String code = null;
 
        switch (p) {
        case 0xefbb:
            code = "UTF-8";
            break;
        case 0xfffe:
            code = "Unicode";
            break;
        case 0xfeff:
            code = "UTF-16BE";
            break;
        default:
            code = "GBK";
        }
 
        return code;
    }
}