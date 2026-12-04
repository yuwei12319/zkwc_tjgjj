package com.zhhr.vo;

public class Test {
	
	private String userName;
	
	public Test(){}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String userName) {
		this.userName = userName;
	}
	public static void main(String[] args) {
		String s = "吕 　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　　";//异常数据
		String s1 = "陈长令                                                                        ";//正常数据
		System.out.println(s.length()); //--异常数据---结果 40
		System.out.println(s.trim().length());//---异常数据trim-----结果40
		System.out.println(s1.length()); //--正常数据---结果 75
		System.out.println(s1.trim().length());//---正常数据trim-----结果3
		//---------数据库中是char(80)
		s=s.replaceAll("　", "");
		System.out.println(s.length());
		
		System.out.println(s.lastIndexOf("　"));
		
	}

}
