package com.zhhr.entity_http;

public class DatasourceTarget {
	//数据库ip
	private String ip;
	//数据库实例名
	private String dataname;
	//数据库类型
	private String datatype;
	//数据库用户名
	private String username;
	//数据库端口
	private String port;
	//Rac连接
	private String rac;
	
	public String getIp() {
		return ip;
	}
	public void setIp(String ip) {
		this.ip = ip;
	}
	public String getDataname() {
		return dataname;
	}
	public void setDataname(String dataname) {
		this.dataname = dataname;
	}
	public String getDatatype() {
		return datatype;
	}
	public void setDatatype(String datatype) {
		this.datatype = datatype;
	}
	public String getUsername() {
		return username;
	}
	public void setUsername(String username) {
		this.username = username;
	}
	public String getPort() {
		return port;
	}
	public void setPort(String port) {
		this.port = port;
	}
	public String getRac() {
		return rac;
	}
	public void setRac(String rac) {
		this.rac = rac;
	}
}
