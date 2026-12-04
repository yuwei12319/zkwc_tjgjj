<%@ page language="java" import="java.util.*,com.zhhr.entity.Users" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//System.out.println(basePath);
if(session.getAttribute("user")!=null){
	String  login_name = ((Users)session.getAttribute("user")).getUserLogin();
	request.setAttribute("login_name",login_name);
	request.getRequestDispatcher("/sys/users/login3.do").forward(request,response);
	return;
}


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
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/login.css">
  </head>
  <body style="width:100%;text-align:center;">
  	<div class="loginContain">
  		<div class="loginHead"><h1 class="loginHeadIn"><a class="loginLogo logoinHeadLogo" href="javascript:;"></a></h1></div>
  		<div class="loginMidBox loginMidThree">
	  		<div class="loginMidIn clearfix">
		  		<form name="login_form">
			  		<div class="loginShadow">
			  			<ul class="loginInfoBox">
			  				<li class="loginBoxTitle">账号登录</li>
			  				<li class="loginList clearfix"><span class="loginAd"></span><input placeholder="账号" id ="name" name ="login_name" type="text" class="easyui-validatebox loginInput"/></li>
			  				<li class="loginList clearfix"><span class="loginPw"></span><input placeholder="密码" id = "password" name="pwd" type="password" class="easyui-validatebox loginInput"/></li>
			  				<li class="loginList"><input placeholder="请输入验证码" name="vcode" class="loginYzm" type="text/css" />
			  					<span class="yzmPic">
			  						<img src="${pageContext.request.contextPath }/sys/users/code.do"  onclick="this.src='${pageContext.request.contextPath }/sys/users/code.do?'+Math.random();"  class="cursor:pointer;" title="单击更换"/>
			  					</span>
			  				</li>
			  				<li style="height:25px;margin-bottom:10px;"><span id="errorVcode"><font face="微软雅黑" size="20" color="#FF0000">${errorVcode}</font></span></li>
			  				<li><input class="loginBtn" type="submit" value="登录" onclick=" javascript:login()"></li>
			  			</ul>
			  		</div>
		  		</form>
	  		</div>
  		</div>
	    <div class="loginCopyBott">Copyright © 2016-2026 &nbsp;南京数融信息技术有限公司 &nbsp;  版权所有</div>
	  </div>
    
  </body>
  <script type="text/javascript">
    $(function(){
	  	
		setTimeout(function(){
			$('#errorVcode').empty();
		}, 1000);
		
	});
  	function login(){
  		
  		var name = document.login_form.login_name.value;
  		var password = document.login_form.pwd.value;
  		var url="${pageContext.request.contextPath}/sys/users/login3.do";
  		
  		document.login_form.method = "POST"; 
  		document.login_form.action=url;
  		
  	}
  	function reset(){
  		$("#name").val("");
  		$("#password").val("");
  		$("#name").focus();
  		  return;
  		
  	}
  </script>
</html>
