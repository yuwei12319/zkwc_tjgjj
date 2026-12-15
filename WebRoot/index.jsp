<%@ page language="java" import="java.util.*" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jstl/core_rt" prefix="c"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//System.out.println(user);


String randomUUID = java.util.UUID.randomUUID().toString();

String frontStr = randomUUID.substring(0,5);
String endStr = randomUUID.substring(randomUUID.length()-5,randomUUID.length());


System.out.println("|"+frontStr+"|"+endStr);
%>
<!DOCTYPE html>
<html lang="en">
<head>
<base href="<%=basePath%>">
<link rel="icon" type="image/svg+xml" href="themes/images/favicon.svg">
<link rel="shortcut icon" href="favicon.ico">
	<meta charset="UTF-8">
	<title>数据脱敏平台</title>

	<%@include file="/jsp/public/parameterUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="themes/metro/myeasyui.css" id="swicth-style">
	<link rel="stylesheet" type="text/css" href="themes/icon.css">
	<link rel="stylesheet" type="text/css" href="themes/ai-icon.css">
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

		/* ===== 左侧导航科技感样式（与首页一致） ===== */
		.layout-panel-west > .panel-body{
			background:#071d42 url(themes/images/side-tech-bg.svg) no-repeat center center !important;
			background-size:cover !important;
		}
		/* 折叠菜单头部 */
		.layout-panel-west .accordion .accordion-header{
			background:rgba(16,54,110,0.55) !important;
			border-bottom:1px solid rgba(90,160,255,0.22) !important;
		}
		.layout-panel-west .accordion .accordion-header-selected{
			background:rgba(30,96,180,0.6) !important;
		}
		.layout-panel-west .accordion .accordion-header .panel-title{
			color:#eaf5ff !important;
			font-weight:600 !important;
			text-shadow:0 0 10px rgba(90,180,255,0.55);
		}
		.layout-panel-west .accordion .accordion-header .panel-icon{
			opacity:1;
			width:22px;
			height:22px;
			top:50%;
			margin-top:-11px;
			transform:scale(1.15);
		}
		/* AI 科技感菜单图标 */
		.ai-ico-user{background:url(themes/images/ai-icon-user.svg) no-repeat center center !important;}
		.ai-ico-algorithm{background:url(themes/images/ai-icon-algorithm.svg) no-repeat center center !important;}
		.ai-ico-data{background:url(themes/images/ai-icon-data.svg) no-repeat center center !important;}
		.ai-ico-config{background:url(themes/images/ai-icon-config.svg) no-repeat center center !important;}
		.ai-ico-execute{background:url(themes/images/ai-icon-execute.svg) no-repeat center center !important;}
		.ai-ico-system{background:url(themes/images/ai-icon-system.svg) no-repeat center center !important;}
		.ai-ico-check{background:url(themes/images/ai-icon-check.svg) no-repeat center center !important;}
		.ai-ico-custom{background:url(themes/images/ai-icon-custom.svg) no-repeat center center !important;}
		.ai-ico-api{background:url(themes/images/ai-icon-api.svg) no-repeat center center !important;}
		/* 二级菜单项 */
		.tmcpSenNav a{
			color:#d6e6ff !important;
			text-shadow:0 0 6px rgba(90,180,255,0.35);
		}
		.tmcpSenNav li:hover a{
			color:#fff !important;
			text-shadow:0 0 10px rgba(120,200,255,0.8);
		}

		/* ===== 顶部导航栏科技感样式（与首页一致） ===== */
		.layout-panel-north{
			border-bottom:1px solid rgba(90,160,255,0.35) !important;
		}
		.layout-panel-north .panel-body,
		.cs-north,
		.cs-north .panel-body,
		.tmcpHead{
			background:#071d42 url(themes/images/top-tech-bg.svg) no-repeat center center !important;
			background-size:cover !important;
			border-bottom:0 !important;
		}
		/* 左侧 logo 黑字转白并发光 */
		.tmcpLogo{
			filter:brightness(0) invert(1) drop-shadow(0 0 8px rgba(120,200,255,0.75));
			-webkit-filter:brightness(0) invert(1) drop-shadow(0 0 8px rgba(120,200,255,0.75));
		}
		/* 右侧菜单文字 */
		.headRight p{
			color:#eaf5ff !important;
			font-weight:600;
			text-shadow:0 0 10px rgba(90,180,255,0.6);
			transition:color .2s, text-shadow .2s;
		}
		.headRight li:hover p{
			color:#fff !important;
			text-shadow:0 0 14px rgba(120,220,255,0.95);
		}
		.tmcpMessage{
			background:none !important;
		}
	</style>
	<script type="text/javascript">


	var checkPasswordTag = geParByCode('STRICT_CHECK_PASSWORD');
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
			$.messager.alert("提示","请输入新密码","info");return;
		}else if(oldpwd==''){
			$.messager.alert("提示","请输入旧密码","info");return;
		}else if(cofrim==''){
			$.messager.alert("提示","请输入确认密码","info");return;
		}else if(equeal!=oldpwd){
	  		$.messager.alert("提示","原密码不正确","info");return;
		}else{
				/* var reg =/^(?![a-zA-Z]+$)(?![Z0-9]+$)(?![A-Z\W_]+$)(?![a-z0-9]+$)(?![a-z\W_]+$)(?![0-9\W_]+$)[a-zA-Z0-9\W_]{6,}$/;
				 var boolean = cofrim.match(reg);
  	  			 if(boolean==null){
  	  	     		$.messager.alert("提示","密码不得少于六位，密码应同时包含大写字母、小写字母、数字及特殊符号的三种","info");
	        		return;
  	  			 }*/

  	  		//	 alert(checkPasswordTag);

  	  			 var testRes =  /^[^\u4E00-\u9FA5]+$/.test(newPwd);
  	  			 var testRes2 =  /^(?=.*?[A-Z])(?=.*?[a-z])(?=.*?[0-9])(?=.*?[^\w\s]).{8,20}$/.test(newPwd);

  	  			 //alert('pass='+newPwd);
  	  			 //alert('test1='+(!testRes));
  	  			 //alert('test2='+(!testRes2));
  	  			 //alert('Y' == checkPasswordTag);

		  	  	if('Y' == checkPasswordTag){
					retMessage='密码最少由一个大写字母加一个小写字母加一个数字加一个特殊字符的8-20位组成！';

					if(!testRes){
						$.messager.alert("提示",'密码不能有中文！',"info");return;
					}else if(!testRes2){
						$.messager.alert("提示",retMessage,"info");return;
					}

				}else{
					retMessage='密码不能有中文！';
					if(!testRes ){
						$.messager.alert("提示",retMessage,"info");return;
					}

				}


  	  				if(cofrim==newPwd) {
						var data = $("#AddForm").serialize();
			  			$.ajax({
				 			async: false,url:"${pageContext.request.contextPath}/sys/users/updateByPrimaryKeySelective.do",
				  			type:'post',data: data,dataType:'json',
				  			success:function(data){$.messager.alert("提示",data.message,"info");$('#parentWin').window('close');},
				  			error:function(response){alert("error");}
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


	<!-- 头 --start-->
	<div region="north" border="true" class="cs-north">
		<div  class="tmcpHead clearfix">
			<div class="headLeft">
				<h1><a href="" class="tmcpLogo"></a></h1>
			</div>


			<div class="headRight clearfix">
				<ul class="tmcpMessage clearfix">
					<li>

						<a href="<%=basePath%>">
							<p>首页</p>

						</a>

					</li>
					<c:if test="${not empty user.map['/jsp/reports/report_tab.jsp'] or not empty user.map['/jsp/reports/report_tab.jsp']}">
					<li style="display:${user.map['/jsp/reports/report_tab.jsp']==null?'none':'show'}">
					<a href="javascript:void(0);" src="jsp/reports/report_tab.jsp" class="cs-navi-tab">
							<p>综合报告</p>
						</a>

					</li>
						</c:if>
				</ul>
				<ul class="tmcpOut">
					<li>
					<input id ="information" name="information" value="${login_name}" type="hidden">
						<a href="javascript:void(0);" onclick="modifyPwd()">
							<p>${login_name}</p>

						</a>

					</li>
					<li>
						<a href="javascript:relogin();">
							<p>退出</p>
						</a>
					</li>
				</ul>
			</div>


		</div>
	</div>

	<!-- 头 --END-->

	<div region="west" border="true" split="true" class="cs-west">
		<div id="tmcpWrap">
		  <!--
		  	<div class="tmcpDash">
				<a href=""><i></i>Dashboard</a>
			</div>
		   -->

			<div id="aa" class="easyui-accordion" >
			<c:if test="${not empty user.map['/jsp/sys/user_management1.jsp'] or not empty user.map['/jsp/sys/user_group_management1.jsp']}">
			     <div title="用户配置" iconCls="ai-ico-user"  selected="false">
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/sys/user_group_management1.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/user_group_management1.jsp" class="cs-navi-tab">权限矩阵</a></li>
						<li style="display:${user.map['/jsp/sys/user_management1.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/user_management1.jsp" class="cs-navi-tab">用户管理</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/math/math_management.jsp'] or not empty user.map['/jsp/math/template.jsp'] or not empty user.map['/jsp/math/regex_management.jsp'] or not empty user.map['/jsp/math/key_management.jsp']}">
			     <div title="算法配置" iconCls="ai-ico-algorithm">
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/math/math_management.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/math_management.jsp" class="cs-navi-tab">算法管理</a></li>
						<li style="display:${user.map['/jsp/math/template.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/template.jsp" class="cs-navi-tab">模板管理</a></li>
						<li style="display:${user.map['/jsp/math/key_management.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/key_management.jsp" class="cs-navi-tab">密钥管理</a></li>
						<li style="display:${user.map['/jsp/math/regex_management.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="plugin/regex_list.jsp" class="cs-navi-tab">敏感信息</a></li>
						<li style="display:${user.map['/plugin/regex_group_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="plugin/regex_group_list.jsp" class="cs-navi-tab">敏感组合</a></li>
						<li style="display:${user.map['/plugin/relation_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="plugin/relation_list.jsp" class="cs-navi-tab">关系配置</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/data/source_list.jsp'] or not empty user.map['/jsp/data/target_list.jsp'] or not empty user.map['/jsp/data/data_manager.jsp']}">
			     <div title="数据配置" iconCls="ai-ico-data">
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/data/source_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/data/source_list.jsp" class="cs-navi-tab">数据源</a></li>
						<li style="display:${user.map['/jsp/data/target_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/data/target_list.jsp" class="cs-navi-tab">目标管理</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/conf/scan_conf.jsp'] or not empty user.map['/jsp/conf/manual_scan_configuration.jsp'] or not empty user.map['/jsp/conf/desensitize_task.jsp']}">
			     <div title="敏感配置" iconCls="ai-ico-config">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/conf/scan_conf.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/scan_conf.jsp?fristTag=1" class="cs-navi-tab">扫描策略</a></li>
						<li style="display:${user.map['/jsp/conf/desensitize_task.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/desensitize_task.jsp" class="cs-navi-tab">脱敏申请</a></li>
						<li style="display:${user.map['/jsp/conf/manual_scan_configuration.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/manual_scan_configuration.jsp" class="cs-navi-tab">手工配置</a></li>
						<li style="display:${user.map['/plugin/regex_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="plugin/regex_list.jsp" class="cs-navi-tab">敏感信息</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/task/task_list.jsp']}">
			     <div title="脱敏执行" iconCls="ai-ico-execute">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/task/task_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/task/task_list.jsp" class="cs-navi-tab">任务中心</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/check/desensitization_check.jsp']}">
			     <div title="脱敏校验" iconCls="ai-ico-check">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/sys/file_view.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/check/desensitization_check.jsp" class="cs-navi-tab">脱敏校验</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/sys/para_list.jsp'] or not empty user.map['/jsp/sys/dict_list.jsp']}">
			     <div title="系统配置" iconCls="ai-ico-system">
			     	<ul class="tmcpSenNav">

						<li style="display:${user.map['/jsp/sys/para_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/para_list.jsp" class="cs-navi-tab">系统参数</a></li>
						<li style="display:${user.map['/jsp/sys/dict_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/dict_list.jsp" class="cs-navi-tab">系统字典</a></li>
						<li style="display:${user.map['/jsp/sys/file_export.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_export.jsp" class="cs-navi-tab">文件导出</a></li>
						<li style="display:${user.map['/jsp/sys/file_import.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_import_list.jsp" class="cs-navi-tab">文件入库</a></li>
						<li style="display:${user.map['/jsp/sys/ftp_task_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/ftp_task_list.jsp" class="cs-navi-tab">上传下载</a></li>
						<li style="display:${user.map['/jsp/sys/ftp_task_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/auto_ftp_task_list.jsp" class="cs-navi-tab">定时上传下载</a></li>
						<li style="display:${user.map['/jsp/sys/desensitization_preview.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/desensitization_preview.jsp" class="cs-navi-tab">脱敏预览</a></li>
						<li style="display:${user.map['/jsp/sys/default_check.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/default_check.jsp" class="cs-navi-tab">唯约校验</a></li>
						<li style="display:${user.map['/jsp/sys/file_view.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_view.jsp" class="cs-navi-tab">文件查看</a></li>
						<li style="display:${user.map['/jsp/sys/file_watermark.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_watermark.jsp" class="cs-navi-tab">文件水印</a></li>
						<li style="display:${user.map['/jsp/sys/userbehavior_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/userbehavior_list.jsp" class="cs-navi-tab">用户行为日志</a></li>
						<li style="display:${user.map['/jsp/public/data_migration.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/public/data_migration.jsp" class="cs-navi-tab">上传执行脚本</a></li>
						<li style="display:${user.map['/jsp/conf/white_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/white_list.jsp" class="cs-navi-tab">白名单</a></li>
						<!-- <li style="display:${user.map['/clogin.jsp?src=note']==null?'none':'show'}"><a href="javascript:void(0);" src="http://10.51.241.24:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=note" class="cs-navi-tab">通知公告</a></li> -->
						<li style="display:${user.map['/clogin.jsp?src=note']==null?'none':'show'}"><a href="javascript:void(0);" src="http://10.51.237.134:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=note" class="cs-navi-tab">通知公告</a></li>
						<li style="display:${user.map['jsp/sys/execute_sql.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/execute_sql.jsp" class="cs-navi-tab">语句执行</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/newwork/dbTask.jsp'] or not empty user.map['/jsp/newwork/verification.jsp'] or not empty user.map['/jsp/newwork/logTask.jsp']}">
			     <div title="定制功能" iconCls="ai-ico-custom">
			     	<ul class="tmcpSenNav">
			     		<li style="display:${user.map['/jsp/newwork/dbTask.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/newwork/dbTask.jsp" class="cs-navi-tab">DMP文件处理</a></li>
						<li style="display:${user.map['/jsp/newwork/verification.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/newwork/verification.jsp" class="cs-navi-tab">DMP文件检验</a></li>
						<li style="display:${user.map['/jsp/newwork/logTask.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/newwork/logTask.jsp" class="cs-navi-tab">日志文件处理</a></li>
					</ul>
			     </div>
			</c:if>
			<c:if test="${not empty user.map['/jsp/port/import_port.jsp']}">
			     <div title="接口调用" iconCls="ai-ico-api">
			     	<ul class="tmcpSenNav">
			     		<li style="display:${user.map['/jsp/port/import_port.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/port/import_port.jsp" class="cs-navi-tab">工单管理</a></li>
					</ul>
			     </div>
			</c:if>


<!--
			<div title="导数单管理" iconCls="icon-undo">
			     	<ul class="tmcpSenNav">
<li ><a href="javascript:void(0);" src="http://ddp.bj.bob:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=daoshudan" class="cs-navi-tab">我的导数单</a></li>
<li ><a href="javascript:void(0);" src="http://ddp.bj.bob:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=daoshudandone" class="cs-navi-tab">我的已办</a></li>
<li ><a href="javascript:void(0);" src="http://ddp.bj.bob:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=flowadmin" class="cs-navi-tab">流程监控</a></li>
					</ul>
			     </div>

				 <div title="系统架构" iconCls="icon-undo">
			     	<ul class="tmcpSenNav">
<li ><a href="javascript:void(0);" src="http://ddp.bj.bob:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=xiangmu" class="cs-navi-tab">项目管理</a></li>
<li ><a href="javascript:void(0);" src="http://ddp.bj.bob:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=xitong" class="cs-navi-tab">系统管理</a></li>
<li ><a href="javascript:void(0);" src="http://ddp.bj.bob:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=shizu" class="cs-navi-tab">室组架构</a></li>

<li ><a href="javascript:void(0);" src="http://ddp.bj.bob:8081/clogin.jsp?userId=<%=frontStr%>${user.userId}<%=endStr%>&src=ourole" class="cs-navi-tab">角色管理</a></li>
					</ul>
			     </div>
-->


			</div>
			<!--
			<div title="系统工具" iconCls="icon-userList"  selected="false">
				<ul class="tmcpSenNav">
					<li><a href="javascript:void(0);" src="jsp/conf/desensitize_task.jsp" class="cs-navi-tab">脱敏申请</a></li>
				</ul>
			</div>

			<div title="导入Excel" iconCls="icon-userList"  selected="false">
				<ul class="tmcpSenNav">
				    <li><a href="javascript:void(0);" src="jsp/import/import_excel.jsp" class="cs-navi-tab">导入Excel</a></li>
				</ul>
			</div>
			-->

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
		    <iframe id="addTaskIf" style="width:658px;height:428px;overflow-x:hidden;overflow-y: hidden;border:0;border-top:1px solid #95B8E7;" src=""></iframe>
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
	 			<iframe id="mainIframe" name="mainIframe"
						 src="jsp/reports/scan_index.jsp"
						 frameborder="0" scrolling="auto"
						 style="display: block;width: 100%;height:100%;background:#eeee"></iframe>

				<!--<div class="welPicture">
						<img src="${pageContext.request.contextPath }/themes/metro/images/weltx.png" />
						<img src="${pageContext.request.contextPath }/themes/metro/images/wellogin.png" />
						<img src="${pageContext.request.contextPath }/themes/metro/images/welsys.png" />
					</div>
				-->
				</div>
			</div>
			<!--  2017-2-10end-->
        </div>
	</div>
	<div region="south" border="false" id="south">
		<p class="tmcpCopyright">

		</p>
		<a href="javascript:;" class="copyMessages">版本信息</a>
	</div>
	<script>
		$(".tmcpSenNav li").click(function(event) {
			var $current=$(this);
			$current.css({'background': 'rgba(246, 247, 252,0.46)'});
			$current.siblings('li').css({'background': 'none','opacity':1});

		});
		$(function(){
			$(".copyMessages").click(function(){
				$("#addTaskIf").attr("src","version.jsp");
				$('#winCopy').window('open');
			});
		})

	function relogin(){
	$.messager.confirm('请确认','您要退出系统？',function(r) {
		if(r){
			$.ajax({
				url : '<%=basePath%>sys/users/bjLogout.do',
				dataType:'text',
				success : function() {
				//	alert(1);

					window.opener = null;
					window.open('','_self');
					window.close();


				//var date = new Date();
				//date.setTime(date.getTime()-10000);
				//document.cookie ="cookiename" + = "=v;expire="+date.toGMTString()+";path=/";

				clearAllCookie();

				//window.location.href="about:blank";
				//window.close();
				}
			});
		}
	});
}


		//清除所有的cookie函数
		function clearAllCookie(){
			var keys = document.cookie.match(/[^ =;]+(?=\=)/g);
			if(keys){
				for(var i=keys.length;i--;){
					document.cookie = keys[i] + '=0;expires=' + new Date(0).toUTCString()
				}
			}

		}
	</script>
</body>
</html>