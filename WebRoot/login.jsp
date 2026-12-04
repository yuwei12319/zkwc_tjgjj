<%@ page language="java" import="java.util.*,com.zhhr.entity.Users" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
String bs = (String)request.getAttribute("bs");
String word = (String)request.getAttribute("password");


//增加随机数，解决 CSRF 漏洞
String uuid = UUID.randomUUID().toString().replaceAll("-", "");
request.getSession().setAttribute("randTxt",uuid);
//设置cookie只读
String sessionid = request.getSession().getId();
response.setHeader("SET-COOKIE", "JSESSIONID=" + sessionid + "; secure ; HttpOnly");


//System.out.println(basePath);
if(session.getAttribute("user")!=null){
	String  login_name = ((Users)session.getAttribute("user")).getUserLogin();
	request.setAttribute("login_name",login_name);
	request.getRequestDispatcher("/sys/users/login1.do").forward(request,response);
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
	<link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/themes/images/favicon.svg">
	<link rel="shortcut icon" href="${pageContext.request.contextPath}/favicon.ico">
	<link rel="apple-touch-icon" href="${pageContext.request.contextPath}/favicon.ico">
	<meta http-equiv="pragma" content="no-cache">
	<meta http-equiv="cache-control" content="no-cache">
	<meta http-equiv="expires" content="0">    
	<meta http-equiv="keywords" content="keyword1,keyword2,keyword3">
	<meta http-equiv="description" content="This is my page">
	<%@include file="/jsframe/baseEasyui.jsp"%>
	  <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/login.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/tech-login.css">
	<!-- <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/topsec.css"> -->
  </head>

  <body>
  	<div class="loginTMCP " style="width:100%;text-align:center;">
  		<!--<h1 class="loginHL"><a class="loginLogo" href="javascript:;"></a></h1>-->
		<h1 class="loginHL"><font style="font-size:36px">中科文昌脱敏系统</font></h1>
  		<div class="loginBox">
  		<form name="login_form"  method="post" action="${pageContext.request.contextPath}/sys/users/login.do">
  			<ul class="loginInfo">
  				<li class="loginList clearfix"><span class="loginAd"></span>
  				
  				<input type="hidden" name="randSesion"  value = "<%=request.getSession().getAttribute("randTxt")%>" />
  				<input placeholder="账号" id ="name" name ="login_name" type="text" class="easyui-validatebox loginInput"/></li>
  				<li class="loginList clearfix"><span class="loginPw"></span><input placeholder="密码" id = "password" name="pwd" type="password" class="easyui-validatebox loginInput"/></li>
  				<li><span id="errorVcode"><font face="微软雅黑" size="20" color="#FF0000">${errorVcode}</font></span></li>
  				<li style="height:25px;margin-bottom:10px;"></li>
  				<li><input class="loginBtn" type="submit" value="登录" ></li>
  			</ul>
  			</form>
  		</div>
	    <div class="loginCopy"></div>
	  </div>
	  <div id="upadtePasswordwin" class="easyui-window tmcpLayout" style="width:700px;height:300px;overflow-x:hidden;"    
		        data-options="title:'初始密码修改',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true"> 
		    <form id="upadtePasswordform" method="post"
				enctype="application/x-www-form-urlencoded" style="padding-top:72px;">
				<div class="parametersSet clearfix"> 
					
				    <dl class="clearfix parameterDl">	
			    		<dt>用户名:</dt>
			    		<dd>  
			    			<input id ="userId" name="userId" value="${user.userId}" type="hidden">                                                                           
			    			<input class="easyui-validatebox"  type="text" id = "userlogin" name="userLogin" data-options="required:true,validType:['length[2,30]','name']" value="<c:out value="${user.userLogin}"></c:out>" onBlur="checkUserName()">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<input id ="equalsPassword" name="equalsPassword" value="<%=word%>" type="hidden">
			    	<dl class="clearfix parameterDl">
			    		<dt>密码:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" type="password"  id = "oldpassword" name="oldPassword"  data-options="required:true,validType:'checkPassword'" value="">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    </div>
			    <div class="parametersSet clearfix"> 
			    	<dl class="clearfix parameterDl">
			    		<dt>新密码:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" type="password"  id = "newpassword"    name="userPassword"  data-options="required:true,validType:'checkPassword'" value=""><!--   -->
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>确认新密码:</dt>
			    		<dd>
			    		<!--  -->
			    			<input class="easyui-validatebox" type="password"  id = "comfrimpassword" name="pwdconfig"   data-options="required:true"	value="">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    </div>
			    <div class="btnBTN">			
			       	<span class="toolSpan">
							<label>
									&nbsp;
								</label>
							<a id="updateButton" class="easyui-linkbutton">保&nbsp;&nbsp;存&nbsp;&nbsp;</a>
					</span>
			    			   
				 </div>
				</form>
				 <div id="changeUserAddwin" class="easyui-window" style="width:700px;height:300px;overflow-x:hidden;"    
		        data-options="title:'添加初始信息',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}"> 
		    <form id="changeUserAddform" method="post"
				enctype="application/x-www-form-urlencoded" style="padding-top:72px;">
					<input id ="changeUserId" name="changeUserId" value="" type="hidden">
					<input id ="changeUserLogin" name="changeUserLogin" value="" type="hidden">
					<input id ="changeUserPassword" name="changeUserPassword" value="" type="hidden">
				
				</form>
		</div>
		</div>
    
  </body>
  <script type="text/javascript">
    //$(function(){
	//  	openUpdateWin()
	//	setTimeout(function(){
	//		$('#errorVcode').empty();
	//	}, 3000);
		
	//});
  
  	function reset(){
  		$("#name").val("");
  		$("#password").val("");
  		$("#name").focus();
  		  return;
  		
  	}
  	//初始密码错误 弹窗修改
  	function openUpdateWin(){

  	   var bs = "<%=bs%>";
  	   if(bs!=null){
  	   if(bs=='open'){
  	   $('#upadtePasswordwin').window('open');
  	   $('#oldpassword').val('');
  	   }
  	
  	}
  	}
  	//修改初始密码
  	$('#updateButton').click(function(){
  	  //获取输入密码的值加以判断
  	  var login  =	$.trim($('#userlogin').val());
  	  var oldPwd =  $.trim($('#oldpassword').val());
  	  var eqPwd  =   $.trim($('#equalsPassword').val());
  	  var uid  =   $.trim($('#userId').val());
  	 // alert(eqPwd);
  	  if(oldPwd==''){
  	  			$.messager.alert("提示","请输入原密码","info");
	        	return;
  	  }else{
  	  		var newpwd = $.trim($('#newpassword').val());
  	  		var confrim =$.trim($('#comfrimpassword').val());
  	  		if(newpwd==''){
  			$.messager.alert("提示","请输入新密码","info");
	        	return;  		
  	  		
  	  		}else{
				// var reg ="^[A-Za-z0-9`~!@#$%^&*\\_+<>?:\",.;'\[\]\{\}]{6,18}$";
				 var reg =/^(?![a-zA-Z]+$)(?![A-Z0-9]+$)(?![A-Z\W_]+$)(?![a-z0-9]+$)(?![a-z\W_]+$)(?![0-9\W_]+$)[a-zA-Z0-9\W_]{6,}$/;
				 var boolean = newpwd.match(reg); 
  	  			 if(boolean==null){
  	  	     		$.messager.alert("提示","密码不得少于六位，密码应同时包含大写字母、小写字母、数字及特殊符号的三种","info");
	        		return;  		
  	  			 
  	  			 }
  	  			 if(newpwd==login){
  	  			 	$.messager.alert("提示","密码和账号不能相同","info");
	        		return;  	
  	  			 }
				  	  		
  	  		}
  	  		
  	  		if(confrim==''){
  	  		$.messager.alert("提示","请输入确认新密码","info");
	        	return;
  	  		}
  	 
  	  		var a = $("input[name='userPassword']").val();
			var b = $("input[name='pwdconfig']").val();
			
					  	  
	        if(a!=b){
	        	$.messager.alert("提示","密码与确认密码不一致","info");
	        	return;
	        }	
  	  			if(oldPwd!=eqPwd){
  	  		   $.messager.alert("提示","原密码错误请重新输入","info");
	        	return;
  	  		}
  	 
			 if(a==b){
			   $('#changeUserId').val(uid);
			    alert($('#changeUserId').val());
				$('#changeUserLogin').val(login);
			    alert($('#changeUserLogin').val());
				$('#changeUserPassword').val(a);
				alert($('#changeUserPassword').val());
			 $.ajax({
			 	  cache: true,
				  async: false,
				  url:"${pageContext.request.contextPath}/sys/users/updateByPrimaryKey.do?"+$('#upadtePasswordform').serialize(),
				  type:'post',
				  dataType:'json',
				  success:function(data){
				 	
					$.messager.alert('提示','初始密码修改成功，请登录！', 'info'); 
												
			//初始密码成功后，同时添加在安全验证表里
			//判断用户添加成功 
			//alert(parent_submit_mode);				
		
	            
			  $.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/safe/change/addChangeUser.do?"+$("#changeUserAddform").serialize(),
				  type:'post',
				  dataType:'json',
				  success:function(data){
				  },
				  error:function(response){
						alert("error");
					}
				  
				  
			  });
			
			  
			 $("#upadtePasswordwin").window("close");
			 }
			 })
			 
			
			};	 
			 
	     };  	  
  	  
  	  });
  </script>
</html>
