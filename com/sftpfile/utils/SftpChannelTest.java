package com.sftpfile.utils;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Properties;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;
public class SftpChannelTest {
	public static Session session = null;
	public static ChannelSftp channel = null;
	private static String user = "root";
	private static String host = "172.16.1.201";
	private static int port = 22;
	private static String passwd = "huarui901";
	
	public static ChannelSftp getChannel() throws JSchException{
		System.out.println("获取连接开始........");
		JSch jsch = new JSch();// 创建JSch对象
		session = jsch.getSession(user, host, port);// 根据用户名、主机ip、端口号获取一个Session对象
		session.setPassword(passwd);// 设置密码
		Properties config = new Properties();
		config.put("StrictHostKeyChecking", "no");
		session.setConfig(config);// 为Session对象设置properties
		session.setTimeout(6000000);// 设置超时
		session.connect();// 通过Session建立连接
		channel = (ChannelSftp) session.openChannel("sftp");
		channel.connect();
		
		System.out.println("连接成功........");
		return channel;
	}
	
	
	public static void closeChannel() throws JSchException{
		// 关闭
		System.out.println("关闭 channel开始....");
		channel.disconnect();
		session.disconnect();
		System.out.println("关闭 channel 成功!session---->");
	}
	
	
	
	
	public static void readFile(String remotePath_fileName) throws JSchException, SftpException, IOException{
		InputStream is = channel.get(remotePath_fileName);
		BufferedReader reader = new BufferedReader(new InputStreamReader(is));
		char[] buffer = new char[1024];
		int a;
		while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
			String s = new String(buffer, 0, a);
			System.out.println(s);
		}
	}
	
	
	public static void writeFile(String remotePath,String fileName,String str) throws JSchException, SftpException{
		System.out.println("获取 channel---->");
		// 读取远程文件
		

		InputStream inputStream = new ByteArrayInputStream(str.getBytes());
		channel.cd(remotePath);
		channel.put(inputStream, fileName);
	}
	
	public static void main(String[] args) throws JSchException, SftpException, IOException {
		 getChannel();//获取channel
		String remotePath_fileName="/root/yuw/03.txt";
		 String remotePath = "/root/yuw/";
			String fileName = "04.txt";
			String str = "张三1,郑州,13522772193\r\n" + "张三2,北京,13522772193\r\n" + "张三3,郑州,13522772193\r\n"
					+ "张三4,上海,13522772193\r\n" + "张三5,郑州,13522772193\r\n" + "张三6,深圳,13522772193\r\n"
					+ "张三7,郑州,13522772193\r\n" + "张三8,河北,13522772193";
		
		// writeFile(remotePath,fileName,str);
		 readFile(remotePath_fileName);
		 closeChannel();//关闭channel
	}
}
