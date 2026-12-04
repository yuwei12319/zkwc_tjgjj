<%@ page language="java" import="java.util.*" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jstl/core_rt" prefix="c"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//System.out.println(basePath);
%>
<!DOCTYPE html>
<html lang="en">
<head>
<base href="<%=basePath%>">
	<meta charset="UTF-8">
	<title>脱敏管理系统</title>
	<link rel="stylesheet" type="text/css" href="themes/metro/myeasyui.css" id="swicth-style">
	<link rel="stylesheet" type="text/css" href="themes/icon.css">
	<script type="text/javascript" src="jquery.min.js"></script>
	<script type="text/javascript" src="jquery.easyui.min.js"></script>
	<style type="text/css">
		.window, .window .window-body {
		    border-color: #95b8e7;
		}
		.window .panel-title{border-bottom:1px solid  #95b8e7;line-height:30px;height:30px;}
		.window .window-header{padding:0;}
		#parentWin{background:#fff;}
		.window .panel-title {
		    color: #0194ea;
		    font-weight: normal;
		}
	</style>
	<script type="text/javascript">
		function addTab(title, url){
			if ($('#tabs').tabs('exists', title)){
				$('#tabs').tabs('select', title);//选中并刷新
				var currTab = $('#tabs').tabs('getSelected');
				var url = $(currTab.panel('options').content).attr('src');
				if(url != undefined && currTab.panel('options').title != 'Home') {
					$('#tabs').tabs('update',{
						tab:currTab,
						options:{
							content:createFrame(url)
						}
					})
				}
			} else {
				var content = createFrame(url);
				$('#tabs').tabs('add',{
					title:title,
					content:content,
					closable:true
				});
			}
			tabClose();
		}
		function createFrame(url) {
			var s = '<iframe scrolling="scroll" frameborder="0"  src="'+url+'" style="width:100%;height:100%;"></iframe>';
			return s;
		}
				
		function tabClose() {
			/*双击关闭TAB选项卡*/
			$(".tabs-inner").dblclick(function(){
				var subtitle = $(this).children(".tabs-closable").text();
				$('#tabs').tabs('close',subtitle);
			})
			/*为选项卡绑定右键*/
			$(".tabs-inner").bind('contextmenu',function(e){
				$('#mm').menu('show', {
					left: e.pageX,
					top: e.pageY
				});

				var subtitle =$(this).children(".tabs-closable").text();

				$('#mm').data("currtab",subtitle);
				$('#tabs').tabs('select',subtitle);
				return false;
			});
		}		
		//绑定右键菜单事件
		function tabCloseEven() {
			//刷新
			$('#mm-tabupdate').click(function(){
				var currTab = $('#tabs').tabs('getSelected');
				var url = $(currTab.panel('options').content).attr('src');
				if(url != undefined && currTab.panel('options').title != 'Home') {
					$('#tabs').tabs('update',{
						tab:currTab,
						options:{
							content:createFrame(url)
						}
					})
				}
			})
			//关闭当前
			$('#mm-tabclose').click(function(){
				var currtab_title = $('#mm').data("currtab");
				$('#tabs').tabs('close',currtab_title);
			})
			//全部关闭
			$('#mm-tabcloseall').click(function(){
				$('.tabs-inner span').each(function(i,n){
					var t = $(n).text();
					if(t != 'Home') {
						$('#tabs').tabs('close',t);
					}
				});
			});
			//关闭除当前之外的TAB
			$('#mm-tabcloseother').click(function(){
				var prevall = $('.tabs-selected').prevAll();
				var nextall = $('.tabs-selected').nextAll();		
				if(prevall.length>0){
					prevall.each(function(i,n){
						var t=$('a:eq(0) span',$(n)).text();
						if(t != 'Home') {
							$('#tabs').tabs('close',t);
						}
					});
				}
				if(nextall.length>0) {
					nextall.each(function(i,n){
						var t=$('a:eq(0) span',$(n)).text();
						if(t != 'Home') {
							$('#tabs').tabs('close',t);
						}
					});
				}
				return false;
			});
			//关闭当前右侧的TAB
			$('#mm-tabcloseright').click(function(){
				var nextall = $('.tabs-selected').nextAll();
				if(nextall.length==0){
					//msgShow('系统提示','后边没有啦~~','error');
					alert('后边没有啦~~');
					return false;
				}
				nextall.each(function(i,n){
					var t=$('a:eq(0) span',$(n)).text();
					$('#tabs').tabs('close',t);
				});
				return false;
			});
			//关闭当前左侧的TAB
			$('#mm-tabcloseleft').click(function(){
				var prevall = $('.tabs-selected').prevAll();
				if(prevall.length==0){
					alert('到头了，前边没有啦~~');
					return false;
				}
				prevall.each(function(i,n){
					var t=$('a:eq(0) span',$(n)).text();
					$('#tabs').tabs('close',t);
				});
				return false;
			});

			//退出
			$("#mm-exit").click(function(){
				$('#mm').menu('hide');
			})
		}

		$(function() {
			tabCloseEven();
			$('.cs-navi-tab').click(function() {
				var $this = $(this);
				var href = $this.attr('src');
				var title = $this.text();
				addTab(title, href);
			});
			var themes = {
				'gray' : 'themes/gray/easyui.css',
				'black' : 'themes/black/easyui.css',
				'bootstrap' : 'themes/bootstrap/easyui.css',
				'default' : 'themes/default/easyui.css',
				'metro' : 'themes/metro/easyui.css'
			};
			var skins = $('.li-skinitem span').click(function() {
				var $this = $(this);
				if($this.hasClass('cs-skin-on')) return;
				skins.removeClass('cs-skin-on');
				$this.addClass('cs-skin-on');
				var skin = $this.attr('rel');
				$('#swicth-style').attr('href', themes[skin]);
				setCookie('cs-skin', skin);
				skin == 'dark-hive' ? $('.cs-north-logo').css('color', '#FFFFFF') : $('.cs-north-logo').css('color', '#000000');
			});
			if(getCookie('cs-skin')) {
				var skin = getCookie('cs-skin');
				$('#swicth-style').attr('href', themes[skin]);
				$this = $('.li-skinitem span[rel='+skin+']');
				$this.addClass('cs-skin-on');
				skin == 'dark-hive' ? $('.cs-north-logo').css('color', '#FFFFFF') : $('.cs-north-logo').css('color', '#000000');
			}
		});
		function setCookie(name,value) {//两个参数，一个是cookie的名子，一个是值
		    var Days = 30; //此 cookie 将被保存 30 天
		    var exp = new Date();    //new Date("December 31, 9998");
		    exp.setTime(exp.getTime() + Days*24*60*60*1000);
		    document.cookie = name + "="+ escape (value) + ";expires=" + exp.toGMTString();
		}

		function getCookie(name) {//取cookies函数        
		    var arr = document.cookie.match(new RegExp("(^| )"+name+"=([^;]*)(;|$)"));
		     if(arr != null) return unescape(arr[2]); return null;
		}
		//根据登录名获取登陆的userid
		function modifyPwd(){
			var userLogin = $('#information').val(); 
			//alert(userLogin);
			  $.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/sys/users/updateMyself.do?userLogin="+userLogin,
				  type:'post',
				  dataType:'json',
				  success:function(data){
				  $('#userId').val(data.userId);
				   goToEditUser();		
				
				  },
				
				  
			  });
			$('#parentWin').window({    
		    width:700,  
		    height:300,
		    title:'修改密码',
		    inline:true,
		    shadow:true,    
		    modal:true,
		    constrain:true,
		    collapsible:false,
		    minimizable:false,
		    maximizable:false,
		  	
		});
           $('#parentWin').show();
	       $('#parentWin').window('open');
	       $('#parentWin').window('center');
		}
		
		
//根据userid获取用户组和用户相关联的信息	
	function goToEditUser(){
		var userId = $('#userId').val();
			  $.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/sys/users/selectUserById.do?id="+userId,
				  type:'get',
				  dataType:'json',
				  success:function(data){
				  $("input[name='eqPassword']").val(data.userPassword);
				  $("input[name='userLogin']").val(data.userLogin);
				  $("input[name='userLogin']").attr("readonly","readonly");
			    //$("input[name='userLogin']").css('background-color','#BFEFFF');
				  $("input[name='userName']").val(data.userName);
				  $("input[name='userEmail']").val(data.userEmail);
				  $("input[name='userGroupRelational']").val(data.userGroupName);
				  $("input[name='customerName']").val(data.customerName);
				  $("input[name='userGroupName']").attr("readonly","readonly");
				  $("input[name='customerName']").attr("readonly","readonly");
				  if((data.changetemplate)=='Y'){
				    
				  $("input[name='changetemplate']").val('yes');
				  
				  }
				  
				   if((data.changetemplate)=='N'){
				    
				  $("input[name='changetemplate']").val('no');
				  
				  }
				  
				
				  $("input[name='description']").val(data.description);
					 selectedGroupId = data.attribute1;
				  }
				  
			  });
			   $.ajax({
				  async: false,
				  url:'${pageContext.request.contextPath}/sys/userGroup/queryGroupNameAndId.do',
				  type:'get',
				  dataType:'json',
				  success:function(data){
					$.each(data,function(){
						$('#userGroupSelect').append('<option value="'+this.code+'">'+this.value+'</option>');
					});
					
				  }
				  
			  });
		    
			var datasourceIdAndNameSeletced = $("#userGroupSelect").find("option");
	       		$(datasourceIdAndNameSeletced).each(function(){
	       			var b = $(this).val();
	       			if(b==selectedGroupId){
	       				$(this).attr("selected","selected");
	       				$('#userGroupSelect').attr("disabled","disabled");
	       			}
	       	
	       		});
	       		
	       		  $("input[name='userPassword']").val('');
	       		  $("input[name='newPassword']").val('');
	       		  $("input[name='pwdconfig']").val('');
	       		//#333
       		//$("select[name='userGroupName'],input[name='userLogin'],input[name='userPassword'],input[name='userName'],input[name='userEmail'],input[name='customerName'],textarea[name='description'],input[name='changetemplate'],#clearUserFormButton,#saveUserButton").css('background-color','#DDDDDD');
	       //	$("select[name='userGroupName'],input[name='userLogin'],input[name='userPassword'],input[name='userName'],input[name='userEmail'],input[name='customerName'],textarea[name='description'],input[name='changetemplate'],#clearUserFormButton,#saveUserButton").prop("disabled",true);
			$('#userAdd').window({ title:'修改用户'});
		    $('#userAdd').window('open');
		    $('#userAdd').window('center');
		}
	function saveMyself(){
	var equeal =  $("input[name='eqPassword']").val();
	var oldpwd =  $("input[name='oldPassword']").val();
	var newPwd =  $("#userPassword").val();
	var cofrim =  $("input[name='pwdconfig']").val();

	
	if(newPwd==''){
	
	$.messager.alert("提示","请输入新密码","info");
	
	return;
	
	}else if(oldpwd==''){
	
		$.messager.alert("提示","请输入旧密码","info");
	
	return;
	}else if(cofrim==''){
	
		$.messager.alert("提示","请输入确认密码","info");
	
	return;
	}else if(equeal!=oldpwd){
	
	  $.messager.alert("提示","原密码不正确","info");
	  return;
	
	
	}else{
	/* var reg =/^(?![a-zA-Z]+$)(?![Z0-9]+$)(?![A-Z\W_]+$)(?![a-z0-9]+$)(?![a-z\W_]+$)(?![0-9\W_]+$)[a-zA-Z0-9\W_]{6,}$/;
				 var boolean = cofrim.match(reg); 
				 	  		
  	  			 if(boolean==null){
  	  	     		$.messager.alert("提示","密码不得少于六位，密码应同时包含大写字母、小写字母、数字及特殊符号的三种","info");
	        		return;  		
  	  			 }*/
  	  			if(cofrim==newPwd) {
  	  		
				var data = $("#AddForm").serialize();
			  $.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/sys/users/updateByPrimaryKeySelective.do",
				  type:'post',
				  data: data,
				  dataType:'json',
				  success:function(data){
			
				  $.messager.alert("提示",data.message,"info");
				  $('#parentWin').window('close');
				  },
				  error:function(response){
						alert("error");
					}
				  
				  
			  });
			  
	
	}else{
	
	  $.messager.alert("提示","新密码与确认密码不一致","info");
	  return;
	}	 
  	  			 
  	  }
  
	}	
	function clearAuthForm(){
	

 	$("input[name='oldPassword']").val('');
	$("#userPassword").val('');
    $("input[name='pwdconfig']").val('');
    $("input[name='userName']").val('');
    $("input[name='userEmail']").val('');

	
	}
	
</script>
</head>
<body class="easyui-layout">
	<div id="parentWin"  style="display:none;">
				
			<!-- 存数据 -->
			
			<input  type="text" id="parent_submit_mode" name="parent_submit_mode" style="display:none" />
			<form id="AddForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
			<input  type="hidden" id="userId" name="userId"  value = "" />	   
			<div class="paeameterBox clearfix">
				    <dl class="clearfix parameterDl">	
			    		<dt>用户名:</dt>
			    		<dd>                                                                             
			    			<input class="easyui-validatebox"  type="text" name="userLogin" data-options="required:true,validType:['length[2,30]','name']" onBlur="checkUserName()">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>原密码:</dt>
			    		<dd>
			    		    	<input  type="hidden" id="eqPassword" name="eqPassword"  value = "" />	   
			    			<input class="easyui-validatebox" type="password" name="oldPassword"  data-options="required:true,validType:'checkPassword'" ><!--   -->
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    </div>
			    
			    <div class="parametersSet clearfix"> 
			    <dl class="clearfix parameterDl">
			    		<dt>新密码:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" type="password"  id = "userPassword"    name="userPassword"  data-options="required:true,validType:'checkPassword'" value=""><!--   -->
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>确认密码:</dt>
			    		<dd>
			    		<!--  -->
			    			<input class="easyui-validatebox" type="password" name="pwdconfig" data-options="required:true">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	</div>
			    	<div>
			    	<dl class="clearfix parameterDl">
			    		<dt>姓名:</dt>
			    		<dd><input class="easyui-validatebox" type="text" name="userName" data-options="required:true,validType:['length[2,30]','name']">
			    		<span class="inputRequired">*</span></dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>部门:</dt>
			    		<dd><input class="easyui-validatebox" type="text" name="customerName" data-options="required:true,validType:['length[2,30]','name']">
			    		<span class="inputRequired">*</span></dd>
			    	</dl>
			    </div>
			    <div class="parametersSet clearfix"> 
			    	<dl class="clearfix parameterDl">
			    		<dt>用户组:</dt>
			    		
			    	<dd><select  class="easyui-validatebox" name="userGroupName" id="userGroupSelect"></select>
			    	<span class="inputRequired">*</span></dd>
			    		
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>邮箱:</dt>
			    		 
			    		<dd><input class="easyui-validatebox" type="text" name="userEmail" data-options="required:false,validType:['email','length[5,40]']">
			    		<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    </div>
			    <input class="easyui-validatebox" type="hidden" name="changetemplate" value="">
			    <textarea name="description"  style="display:none"></textarea>
			  </form> 
			   <div class="submitButton">
						<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearAuthForm()">重置</button>
						<button href="javascript:void(0)" class="easyui-linkbutton"  onclick="javascript:saveMyself()">确认</button>
					</div>
			 </div>
	<div region="north" border="true" class="cs-north" style="height:80px!important;">
		<div  class="tmcpHead clearfix">
			<div class="headLeft">
				<h1><a href="" class="tmcpLogo"></a></h1>
			</div>
			<div class="headRight clearfix">
				<ul class="tmcpMessage clearfix">
					<li>
						 
						<a href="<%=basePath%>">
						 
							<img src="images/homedash.png" alt="">
							<p>首页</p>
							
						</a>
						
					</li>
					<%--<li>
						<!-- 
						<a href="">
						 -->
							<img src="images/message.png" alt="">
							<p>敏感信息</p>
							<!-- 
						</a>
						 -->
					</li>--%>
					<c:if test="${not empty user.map['/jsp/reports/report_tab.jsp'] or not empty user.map['/jsp/reports/report_tab.jsp']}">		
					<li style="display:${user.map['/jsp/reports/report_tab.jsp']==null?'none':'show'}">
					<a href="javascript:void(0);" src="jsp/reports/report_tab.jsp" class="cs-navi-tab">
							<img src="images/report.png" alt="">
							<p>综合报告</p>
						</a>	

					</li>
						</c:if>  
			
					
				</ul>
				<ul class="tmcpOut">	
					<li>
					<input id ="information" name="information" value="${login_name}" type="hidden">   
						<a href="javascript:void(0);" onclick="modifyPwd()">
							<img src="images/loginuser.png" alt="">
							<p>${login_name}</p>
							
						</a>

					</li>
					<li>
						<a href="<%=basePath%>sys/users/logout.do"> 
							<img src="images/exit.png" alt="">
							<p>退出</p>
						</a>
					</li>
				</ul>
			</div>
		</div>
	</div>
	<div region="west" border="true" split="true" class="cs-west">
		<div id="tmcpWrap">
		  <!-- 
		  	<div class="tmcpDash">
				<a href=""><i></i>Dashboard</a>
			</div>
		   -->
			
			<div id="aa" class="easyui-accordion" style="background:#374b5e" >
			<c:if test="${not empty user.map['/jsp/sys/user_management1.jsp'] or not empty user.map['/jsp/sys/user_group_management1.jsp']}"> 
			     <div title="用户管理" iconCls="icon-userList"  selected="false">  
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/sys/user_group_management1.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/user_group_management1.jsp" class="cs-navi-tab">用户组管理</a></li>
						<li style="display:${user.map['/jsp/sys/user_management1.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/user_management1.jsp" class="cs-navi-tab">用户管理</a></li>
					</ul>
			     </div>
			</c:if>  
			<c:if test="${not empty user.map['/jsp/math/math_management.jsp'] or not empty user.map['/jsp/math/template.jsp'] or not empty user.map['/jsp/math/key_management.jsp']}">
			     <div title="算法管理" iconCls="icon-calculator">  
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/math/math_management.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/math_management.jsp" class="cs-navi-tab">算法管理</a></li>
						<li style="display:${user.map['/jsp/math/template.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/template.jsp" class="cs-navi-tab">模板管理</a></li>
						<li style="display:${user.map['/jsp/math/key_management.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/key_management.jsp" class="cs-navi-tab">密钥管理</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/data/source_list.jsp'] or not empty user.map['/jsp/data/target_list.jsp'] or not empty user.map['/jsp/data/data_manager.jsp']}">  
			     <div title="数据管理" iconCls="icon-data">  
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/data/source_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/data/source_list.jsp" class="cs-navi-tab">源管理</a></li>
						<li style="display:${user.map['/jsp/data/target_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/data/target_list.jsp" class="cs-navi-tab">目标管理</a></li>
						<li style="display:${user.map['/jsp/data/data_manager.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/data/data_manager.jsp" class="cs-navi-tab">数据查看</a></li>
					</ul>
			     </div> 
			</c:if>
			<c:if test="${not empty user.map['/jsp/conf/scan_conf.jsp'] or not empty user.map['/jsp/conf/manual_scan_configuration.jsp'] or not empty user.map['/jsp/conf/desensitize_task.jsp']}">
			     <div title="敏感配置" iconCls="icon-configure">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/conf/scan_conf.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/scan_conf.jsp" class="cs-navi-tab">扫描配置</a></li>
						<li style="display:${user.map['/jsp/conf/desensitize_task.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/desensitize_task.jsp" class="cs-navi-tab">脱敏申请</a></li>
						<li style="display:${user.map['/jsp/conf/manual_scan_configuration.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/manual_scan_configuration.jsp" class="cs-navi-tab">手工配置</a></li>
					</ul>
			     </div>
			</c:if> 
			<c:if test="${not empty user.map['/jsp/task/task_list.jsp']}">
			     <div title="脱敏执行" iconCls="icon-options">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/task/task_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/task/task_list.jsp" class="cs-navi-tab">执行管理</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/check/desensitization_check.jsp']}">
			     <div title="脱敏校验" iconCls="icon-check">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/sys/file_view.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/check/desensitization_check.jsp" class="cs-navi-tab">脱敏校验</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/sys/para_list.jsp'] or not empty user.map['/jsp/sys/dict_list.jsp']
			 or not empty user.map['/jsp/sys/file_export.jsp']
			 or not empty user.map['/jsp/sys/desensitization_preview.jsp']
			 or not empty user.map['/jsp/sys/default_check.jsp']
			  }">
			     <div title="系统配置" iconCls="icon-system">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/sys/para_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/para_list.jsp" class="cs-navi-tab">系统参数</a></li>
						<li style="display:${user.map['/jsp/sys/dict_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/dict_list.jsp" class="cs-navi-tab">系统字典</a></li>
						<li style="display:${user.map['/jsp/sys/file_export.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_export.jsp" class="cs-navi-tab">文件导出</a></li>
						<li style="display:${user.map['/jsp/sys/file_import.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_import_list.jsp" class="cs-navi-tab">文件入库</a></li>
						<li style="display:${user.map['/jsp/sys/ftp_task_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/ftp_task_list.jsp" class="cs-navi-tab">上传下载</a></li>
						<li style="display:${user.map['/jsp/sys/desensitization_preview.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/desensitization_preview.jsp" class="cs-navi-tab">脱敏预览</a></li>
						<li style="display:${user.map['/jsp/sys/default_check.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/default_check.jsp" class="cs-navi-tab">唯约校验</a></li>
						<li style="display:${user.map['/jsp/sys/file_view.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_view.jsp" class="cs-navi-tab">文件查看</a></li>
						<!--<li style="display:${user.map['/jsp/sys/file_export.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/operation_history.jsp" class="cs-navi-tab">操作历史记录</a></li>-->
					</ul>
			     </div>
			</c:if>
			</div>  
			<!--  
			<div class="tmcpProgress">
				<p>内存利用率</p>
				<dl class="clearfix">
					<dt class="easyui-progressbar progressBar progressBar01" data-options="value:30"></dt>
					<dd>30%</dd>
				</dl>
				<p>cpu利用率</p>
				<dl class="clearfix">
					<dt class="easyui-progressbar progressBar progressBar02" data-options="value:40"></dt>
					<dd>40%</dd>
				</dl>
				<p>硬盘利用率</p>
				<dl class="clearfix">
					<dt class="easyui-progressbar progressBar progressBar03" data-options="value:80"></dt>
					<dd>80%</dd>
				</dl>				
				<p>硬盘I/O</p>
				<dl class="clearfix">
					<dt class="easyui-progressbar progressBar progressBar04" data-options="value:10"></dt>
					<dd>10%</dd>
				</dl>
			</div>
			-->
		</div>
	</div>
	<div id="mainPanle" region="center" border="true" border="false">
		<div id="winCopy" class="easyui-window"  style=""
		        data-options="title:'版本记录',minimizable:false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="addTaskIf" style="width:658px;height:400px;overflow-x:hidden;overflow-y: hidden;border:0;border-top:1px solid #95B8E7;" src=""></iframe>     
		</div>	
		 <div id="tabs" class="easyui-tabs"  fit="true" border="false" >
		 <!-- 2017-2-10 -->
            <div title="首页" class="homeWelcome" style="border:0px solid #fff;">
				<!-- <div class="cs-home-remark">
					<h1>jQuery EasyUI</h1> <br>
					<br>
					<a href="" >刷新</a><br>
				</div>
				<div class="tmcpProgress">
					<p>内存利用率</p>
					<dl class="clearfix">
						<dt class="easyui-progressbar progressBar progressBar01" data-options="value:30"></dt>
						<dd>30%</dd>
					</dl>
					<p>cpu利用率</p>
					<dl class="clearfix">
						<dt class="easyui-progressbar progressBar progressBar02" data-options="value:40"></dt>
						<dd>40%</dd>
					</dl>
					<p>硬盘利用率</p>
					<dl class="clearfix">
						<dt class="easyui-progressbar progressBar progressBar03" data-options="value:80"></dt>
						<dd>80%</dd>
					</dl>				
					<p>硬盘I/O</p>
					<dl class="clearfix">
						<dt class="easyui-progressbar progressBar progressBar04" data-options="value:10"></dt>
						<dd>10%</dd>
					</dl>
				</div> -->
				<div class="welInform">
					<div class="welPicture">
						<img src="${pageContext.request.contextPath }/themes/metro/images/weltx.png" />
						<img src="${pageContext.request.contextPath }/themes/metro/images/wellogin.png" />
						<img src="${pageContext.request.contextPath }/themes/metro/images/welsys.png" />
					</div>
				</div>
			</div>
			<!--  2017-2-10end-->
        </div>
	</div>
	<div region="south" border="false" id="south">
		<p class="tmcpCopyright">Copyright © 2016-2026 &nbsp;南京数融信息技术有限公司 &nbsp;  版权所有</p>
		<!--<a href="javascript:;" class="copyMessages">版本信息</a>
	--></div>
	<script>
		$(".tmcpSenNav li").click(function(event) {
			var $current=$(this);
			$current.children("a").css('color', '#0081c2');
			$current.siblings('li').children("a").css('color', '#777');;
		});
		$(function(){
			$(".copyMessages").click(function(){
				$("#addTaskIf").attr("src","version.jsp");
				$('#winCopy').window('open');
			});
		})
	</script>
</body>
</html>