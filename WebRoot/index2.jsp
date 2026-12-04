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
</script>
</head>
<body class="easyui-layout">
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
					<li>
						<a href="javascript:;" src="jsp/reports/report_tab.jsp" class="cs-navi-tab">
						
							<img src="images/report.png" alt="">
							<p>综合报告</p>
							
						</a>				
					</li>
				</ul>
				<ul class="tmcpOut">
					<li>
					<!-- 
						<a href="">
						 -->
							<img src="images/loginuser.png" alt="">
							<p>${login_name}</p><!-- 
						</a>
						 -->
					</li>
					<li>
						<a href="<%=basePath%>sys/users/logout2.do"> 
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
			     <div title="系统工具" iconCls="icon-userList"  selected="false">  
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/sys/user_group_management1.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="plugin/file_scan.jsp" class="cs-navi-tab">文件扫描</a></li>
					<%-- 	<li style="display:${user.map['/jsp/sys/user_management1.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="plugin/regex_list.jsp" class="cs-navi-tab">敏感信息</a></li> --%>
						<li style="display:${user.map['/jsp/sys/user_management1.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="plugin/taskmanager/task_list.jsp" class="cs-navi-tab">执行管理</a></li>
					<%-- 	<li style="display:${user.map['/jsp/sys/user_management1.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="plugin/relation_list.jsp" class="cs-navi-tab">关系配置</a></li> --%>
					</ul>
			     </div>
			</c:if> 
			 
			<!--<c:if test="${not empty user.map['/jsp/math/math_management.jsp'] or not empty user.map['/jsp/math/template.jsp'] or not empty user.map['/jsp/math/key_management.jsp']}">
			     <div title="算法管理" iconCls="icon-calculator">  
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/math/math_management.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/math_management.jsp" class="cs-navi-tab">算法管理</a></li>
						<li style="display:${user.map['/jsp/math/template.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/template.jsp" class="cs-navi-tab">模板管理</a></li>
						<li style="display:${user.map['/jsp/math/key_management.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/math/key_management.jsp" class="cs-navi-tab">密钥管理</a></li>
					</ul>
			     </div>
			</c:if>-->
			<!--<c:if test="${not empty user.map['/jsp/data/source_list.jsp'] or not empty user.map['/jsp/data/target_list.jsp'] or not empty user.map['/jsp/data/data_manager.jsp']}">  
			     <div title="数据管理" iconCls="icon-data">  
					<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/data/source_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/data/source_list.jsp" class="cs-navi-tab">源管理</a></li>
						<li style="display:${user.map['/jsp/data/target_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/data/target_list.jsp" class="cs-navi-tab">目标管理</a></li>
						<li style="display:${user.map['/jsp/data/data_manager.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/data/data_manager.jsp" class="cs-navi-tab">数据查看</a></li>
					</ul>
			     </div> 
			</c:if>-->
			<!--<c:if test="${not empty user.map['/jsp/conf/scan_conf.jsp'] or not empty user.map['/jsp/conf/manual_scan_configuration.jsp']}">
			     <div title="敏感配置" iconCls="icon-configure">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/conf/scan_conf.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/scan_conf.jsp" class="cs-navi-tab">扫描配置</a></li>
						如果新的套没有完成则用注释中的
						<li style="display:${user.map['/jsp/conf/scan_conf.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/manual_configuration.jsp" class="cs-navi-tab">手工配置</a></li>
						 
						 <li style="display:${user.map['/jsp/conf/manual_scan_configuration.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/conf/manual_scan_configuration.jsp" class="cs-navi-tab">手工配置</a></li>
					</ul>
			     </div>
			</c:if>--> 
			<!--<c:if test="${not empty user.map['/jsp/task/task_list.jsp']}">
			     <div title="脱敏执行" iconCls="icon-options">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/task/task_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/task/task_list.jsp" class="cs-navi-tab">执行管理</a></li>
					</ul>
			     </div>
			</c:if>-->
			     <div title="系统配置" iconCls="icon-system">
			     	<ul class="tmcpSenNav">
						<li style="display:${user.map['/jsp/sys/para_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/para_list.jsp" class="cs-navi-tab">系统参数</a></li>
						<li style="display:${user.map['/jsp/sys/dict_list.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/dict_list.jsp" class="cs-navi-tab">系统字典</a></li>
						<li style="display:${user.map['/jsp/sys/file_export.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_export.jsp" class="cs-navi-tab">文件导出</a></li>
						<li style="display:${user.map['/jsp/sys/file_export.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/file_import_list_back.jsp" class="cs-navi-tab">文件入库</a></li>
						<li ><a href="javascript:void(0);" src="jsp/sys/whitelist_insertion.jsp" class="cs-navi-tab">白名单插入</a></li>
						<!--<li style="display:${user.map['/jsp/sys/file_export.jsp']==null?'none':'show'}"><a href="javascript:void(0);" src="jsp/sys/operation_history.jsp" class="cs-navi-tab">操作历史记录</a></li>-->
					</ul>
			     </div>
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
		    <iframe id="addTaskIf" style="width:658px;height:458px;overflow-x:hidden;overflow-y: hidden;border:0;border-top:1px solid #95B8E7;" src=""></iframe>     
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
		<p class="tmcpCopyright">Copyright © 2016-2026 &nbsp;中恒华瑞 &nbsp;  版权所有</p>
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
				$("#addTaskIf").attr("src","${pageContext.request.contextPath }/plugin/version2.jsp");
				//$("#addTaskIf").attr("src","version.jsp");
				$('#winCopy').window('open');
			});
		})
	</script>
</body>
</html>