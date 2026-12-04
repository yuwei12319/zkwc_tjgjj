<%@ page language="java" import="java.util.*" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
System.out.println(basePath);
String result = (String)request.getSession().getAttribute("result");

String genSsoUrl = request.getParameter("genSsoUrl");

result = (null!=result && !"".equals(result.trim()))?result:"";

%>

<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN">
<html>
  <head>
    <base href="<%=basePath%>">
    <title>错误</title>
	<meta http-equiv="pragma" content="no-cache">
	<meta http-equiv="cache-control" content="no-cache">
	<meta http-equiv="expires" content="0">    
	<meta http-equiv="keywords" content="keyword1,keyword2,keyword3">
	<meta http-equiv="description" content="This is my page">
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<style type="text/css">
		div,p,h1,a{padding:0;margin:0;}
		p{line-height:30px;}
		.backErrow,.freshError{color:#1387f3;margin-right:30px;;display:inline-block;line-height:30px;background:url("${pageContext.request.contextPath }/images/sx.png") no-repeat left center;padding-left:20px;}
		.backErrow{background:url("${pageContext.request.contextPath }/images/fh.png") no-repeat left center;}
		.errorCont,.errorCont p,.errorCont a{text-align:left;}
		
	</style>
  </head>
  
  <body class="easyui-layout" style="width:100%;height:100%;display:inline-block\9;text-align:center\9;">
  	<div class="errorWrap" style="width:720px;margin:120px auto 0;overflow:hidden;">
  		<div style="float:left;margin-right:20px;"><img src="${pageContext.request.contextPath }/images/wawa.png" /></div>
  		<div style="float:left;">
  			<h1 style="font-size:16px;padding:20px 0 10px;text-align:left;">系统错误  <%=result %></h1>
  			<div class="errorCont">
  				
  				<p><a href="javascript:void(0)" style="color:#1387f3">与管理员联系！或关闭浏览器重新登录</a></p>
  			</div>
  			<div class="errorCont" style="padding-top:10px;">
  				<a class="freshError" href="javascript:closePage();">关闭</a>
  				
  			</div>
  		</div>
  	</div>
  </body>
  
  <script>
  	function closePage1(){
  		alert('closePage!');
  		window.location.href="about:blank";
  		window.close();
  		
  	//	top.window.opener=top;
  	//	top.window.open('','_self','');
  	//	top.window.close();
  //	open(location,'_self').close();
  		
  		
  	}
  	
  	
  		function closePage(){
	
		
			$.ajax({
				url : '<%=basePath%>sys/users/bjLogout.do',
				dataType:'text',
				success : function() {
					//window.opener = null;
					//window.open('','_self');
					//window.close();
					alert('closePage!');
					window.location.href="about:blank";
  					window.close();
				}
			});
		

}
  </script>
  
</html>
