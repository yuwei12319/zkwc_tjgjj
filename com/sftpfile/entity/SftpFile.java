package com.sftpfile.entity;

import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.Session;

public class SftpFile {
	
	private  Session session = null;
	private  ChannelSftp channel = null;
	/**
	 * sftp 用户名
	 */
	private  String user = "";
	/**
	 * sftp ip地址
	 */
	private  String host = "";
	/**
	 * sftp 端口
	 */
	private  int port = 0;
	/**
	 * sftp文件目录
	 */
	private  String remotePath = "";
	
	/**
	 * 文件名
	 */
	private  String fileName = "";
	/**
	 * 字符集
	 */
	private String fileCharacter="";
	
	
	public String getFileCharacter() {
		return fileCharacter;
	}

	public void setFileCharacter(String fileCharacter) {
		this.fileCharacter = fileCharacter;
	}

	public  SftpFile(){};
	
	public  SftpFile(String user,String passwd,String host,int port){
		this.user = user;
		this.passwd = passwd;
		this.host = host;
		this.port = port;
	}
	
	public String getRemotePath() {
		return remotePath;
	}
	public void setRemotePath(String remotePath) {
		this.remotePath = remotePath;
	}
	public String getFileName() {
		return fileName;
	}
	public void setFileName(String fileName) {
		this.fileName = fileName;
	}
	public Session getSession() {
		return session;
	}
	public void setSession(Session session) {
		this.session = session;
	}
	public ChannelSftp getChannel() {
		return channel;
	}
	public void setChannel(ChannelSftp channel) {
		this.channel = channel;
	}
	public String getUser() {
		return user;
	}
	public void setUser(String user) {
		this.user = user;
	}
	public String getHost() {
		return host;
	}
	public void setHost(String host) {
		this.host = host;
	}
	public int getPort() {
		return port;
	}
	public void setPort(int port) {
		this.port = port;
	}
	public String getPasswd() {
		return passwd;
	}
	public void setPasswd(String passwd) {
		this.passwd = passwd;
	}
	private  String passwd = "";

}
