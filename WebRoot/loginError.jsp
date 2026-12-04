<%@ page language="java" import="java.util.*,com.zhhr.entity.Users" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
String bs = (String)request.getAttribute("bs");

String genSsoUrl =  (String)request.getParameter("genSsoUrl");
System.out.println(">loginError.jsp>genSsoUrl==:"+genSsoUrl);

//genSsoUrl = genSsoUrl.replace("ZHHR","&");



%>

<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN">
<html>
  <head>
    <base href="<%=basePath%>">
    <script language="JavaScript"> 
    if (window != top)top.location.href = location.href; //跳出iframe框架
    </script>
    <title>登录</title>
	<meta http-equiv="pragma" content="no-cache">
	<meta http-equiv="cache-control" content="no-cache">
	<meta http-equiv="expires" content="0">    
	<meta http-equiv="keywords" content="keyword1,keyword2,keyword3">
	<meta http-equiv="description" content="This is my page">
	<%@include file="/jsframe/baseEasyui.jsp"%>
	  <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/login.css">
	<!-- <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/topsec.css"> -->
  </head>

  <body onload="parent.location='${genSsoUrl}'">
  
  </body>
  
</html>
