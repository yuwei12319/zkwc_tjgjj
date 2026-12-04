package com.core.utils;

import java.io.BufferedReader;  
import java.io.IOException;  
import java.io.InputStream;  
import java.io.InputStreamReader;  
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;
  
import com.jcraft.jsch.Channel;  
import com.jcraft.jsch.ChannelExec;  
import com.jcraft.jsch.JSch;  
import com.jcraft.jsch.JSchException;  
import com.jcraft.jsch.Session;  
  
  
  
public class ShellUtils {  
	
	static Logger logger = Logger.getLogger(ShellUtils.class);
    private static JSch jsch;  
    private static Session session;  
  
      
    /** 
     * 连接到指定的IP z
     *  
     * @throws JSchException 
     */  
    public static void connect(String user, String passwd, String host) throws JSchException {  
        jsch = new JSch();  
        session = jsch.getSession(user, host, 22);  
        session.setPassword(passwd);  
          
        java.util.Properties config = new java.util.Properties();  
        config.put("StrictHostKeyChecking", "no");  
        session.setConfig(config);  
          
        session.connect();  
    }  
    public static void connect(String user, String passwd, String host,int port) throws JSchException {  
    	jsch = new JSch();  
    	session = jsch.getSession(user, host, port);  
    	session.setPassword(passwd);  
    	
    	java.util.Properties config = new java.util.Properties();  
    	config.put("StrictHostKeyChecking", "no");  
    	session.setConfig(config);  
    	session.connect();  
    }  
    
    public static Session getSession(String user, String passwd, String host) throws JSchException{
    	connect(user, passwd, host); 
    	return session;
    }
    public static Session getSession(String user, String passwd, String host,int port) throws JSchException{
    	connect(user, passwd, host,port); 
    	return session;
    }
  
    /** 
     * 执行相关的命令 
     * @throws JSchException  
     */  
    public static void execCmd(String command, String user, String passwd, String host) throws JSchException {  
        connect(user, passwd, host);  
          
        BufferedReader reader = null; 
        InputStream in = null;
        Channel channel = null;  
  
        try {  
           // while (command != null) {  
                channel = session.openChannel("exec");  
                ((ChannelExec) channel).setCommand(command);  
                  
                channel.setInputStream(null);  
               // ((ChannelExec) channel).setErrStream(System.err);  
  
                channel.connect();  
                in = channel.getInputStream();  
                reader = new BufferedReader(new InputStreamReader(in));  
                String buf = null;  
                while ((buf = reader.readLine()) != null) {  
                	logger.debug(">>>>>"+buf);  
                }  
               
            //}  
                return ;
        } catch (IOException e) {  
            e.printStackTrace();  
        } finally {  
            try {  
            	in.close();
                reader.close();  
            } catch (IOException e) {  
                e.printStackTrace();  
            }  
            channel.disconnect();  
            session.disconnect();  
        }  
    }  
    
    
    
    /** 
     * 执行相关的命令 
     * @throws JSchException  
     */  
    public static void execLocalCmd(String command) throws JSchException {  
          
        BufferedReader reader = null; 
        InputStream in = null;
        Channel channel = null;  
  
        try {  
           // while (command != null) {  
                channel = session.openChannel("exec");  
                ((ChannelExec) channel).setCommand(command);  
                  
                channel.setInputStream(null);  
                ((ChannelExec) channel).setErrStream(System.err);  
  
                channel.connect();  
                in = channel.getInputStream();  
                reader = new BufferedReader(new InputStreamReader(in));  
                String buf = null;  
                while ((buf = reader.readLine()) != null) {  
                    logger.debug(">>>>>"+buf);  
                }  
               
            //}  
                return ;
        } catch (IOException e) {  
            e.printStackTrace();  
        } finally {  
            try {  
            	in.close();
                reader.close();  
            } catch (IOException e) {  
                e.printStackTrace();  
            }  
            channel.disconnect();  
            session.disconnect();  
        }  
    }  
    
    
    public static void callShell(String shellString) {  
        try {  
            Process process = Runtime.getRuntime().exec(shellString);  
            int exitValue = process.waitFor();  
            if (0 != exitValue) {  
            	logger.error("call shell failed. error code is :" + exitValue);  
            }  
        } catch (Throwable e) {  
        	logger.error("call shell failed. " + e);  
        }  
    } 
    
    /**
     * 执行shell返回值
     * @param shellString
     * @return
     */
    public static String  callShellStr(String shellString) {  
        try {  
            Process process = Runtime.getRuntime().exec(shellString);
            int exitValue =0;
            try{
                exitValue = process.waitFor();
            }catch(Exception e){
                e.printStackTrace();;
            }


            if (0 != exitValue) {  
            	
            //	System.out.println(">>exitValue==:"+exitValue);
            	
            	logger.error("call shell failed. error code is :" + exitValue); 
            	return "call shell failed. error code is :" + exitValue;
            }  
            
            BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream()));  
            StringBuffer sb = new StringBuffer();  
            String line;  
            while ((line = br.readLine()) != null) {  
                sb.append(line).append("\n");  
            }  
            String result = sb.toString();
            logger.info(">>result==:"+result);
            return result;
            
        } catch (Throwable e) {  
        	logger.error("call shell failed. " + e);
            return "call shell failed. " + e;
        }
    }
    
    public static void main(String [] args) {
    	
    	
    	
    	String key1 = args[0];
    	
    	
    	ShellUtils shell = new ShellUtils(); 
    	try {
			//shell.execCmd("cd /root;sh test.sh ", "root", "123456", "192.168.59.128");
			shell.execLocalCmd(key1);
			
		} catch (JSchException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    	
    	
    	
    	
    	/* 
    	ShellUtils shell = new ShellUtils(); 
    	try {
			//shell.execCmd("cd /root;sh test.sh ", "root", "123456", "192.168.59.128");
			shell.execCmd("cd /home;sh myftp.sh 192.168.59.128 zhanglq 123456 data5 /root /home/zhanglq"
					, "root", "111111", "192.168.59.131");
			
		} catch (JSchException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
           
    */} 
    
	/**
	 * 执行分割任务
	 * 
	 * @param args
	 */
	public static List<String> exec(String args[]) {
		String execStr = "";
		if (args.length >= 1) {
			execStr = args[0];
		} else {
			System.out.println("参数为空!!!!");
			return null;
		}
		Process process = null;
		List<String> processList = new ArrayList<String>();
		try {
			process = Runtime.getRuntime().exec(execStr);
			BufferedReader input = new BufferedReader(new InputStreamReader(
					process.getInputStream()));
			String line = "";
			while ((line = input.readLine()) != null) {
				processList.add(line);
			}
			input.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		for (String line : processList) {
			System.out.println(line);
		}
		return processList;
	}
    
	
	 /**
	    * 执行分割任务
	    * @param args
	    */
	   public static List<String> list_exec(String args[]) {  

		 //  System.out.println("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return null;
			}
			
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       BufferedReader input = null;
		       try {  
		           process = Runtime.getRuntime().exec(execStr);  
		           input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
		           String line = "";  
		           while ((line = input.readLine()) != null) {  
		               processList.add(line);  
		           }  
		           
		           return processList;
		          
		       } catch (IOException e) {  
		           e.printStackTrace();  
		           return null;
		       }finally{
		    	   try {
					input.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}  
		       }  
	   }  
    
     
}  
