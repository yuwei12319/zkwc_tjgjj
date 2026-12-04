package plugin.util;

import java.net.Socket;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import plugin.engines.ZxImpExcelNoScrambleThread;
  
public class MultiClient {  
	Log m_logger = LogFactory.getLog("MultiClient");
    public void createScrambleThread(String s,Socket client) {  
		try {  
		   m_logger.info("收到信息是：" + s);
		   if(s.startsWith("*#huarui#*")){
			   ZxImpExcelNoScrambleThread ziens = new ZxImpExcelNoScrambleThread();
			   ziens.setClient(client);
			   ziens.setUrl(s);
			   ziens.start();
		   }else{
			   m_logger.info("收到信息格式有误！！正确格式如:" +
			   		"*#huarui#*123456|/yjl/|1:file2file.xlsx,2:ipconfig.xlsx,3:rules.xlsx");	
		   }
		} catch (Exception ex) {  
			ex.printStackTrace();
		} finally { 
			
		}  
    }  
}  
