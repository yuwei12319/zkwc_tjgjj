<%@ page language="java" import="java.util.*" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>

<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN">
<html>
  <head>
    <base href="<%=basePath%>">
    
    <title>AS400错误查询</title>
    
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
 	<base href="<%=basePath%>">
	<script type="text/javascript">
		$.ajaxSettings.async = false;

		$(function(){
			var sourceId = $("#sourceId").combobox('getValue');		
			$('#failreAs400').datagrid({    
			   	url:'${pageContext.request.contextPath}/zx/As400/filareAs400.do?sourceId='+sourceId,
				checkOnSelect: true,
				singleSelect:true,
				fitColumns:true,
			   	pageList: [10, 20, 50],
			   	columns:[[
					{field:'tmtz',title:'As400日志时间',width:'25%'},
					{field:'tminfo',title:'错误消息',width:'25%'}
			   	]],
			   	'toolbar':'#tb'
			});	
			$("#search").click(function(){
				var sourceId = $("#sourceId").combobox('getValue');		
				var url='${pageContext.request.contextPath}/zx/As400/filareAs400.do?sourceId='+sourceId;
				$('#failreAs400').datagrid({ url:url});
			});				
		});	
</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" data-options="region:'north'" style="width:100%;overflow:hidden;">
		<div id="tb" style="padding:5px;height:auto">
			<span class="toolSpan" style="padding-bottom:6px;">
				<span class="toolName">源：</span>
				<input id="sourceId" name="sourceId" class="easyui-combobox"
					data-options="valueField:'sourceTargetId',textField:'name',
					url:'${pageContext.request.contextPath }/task/task/getSource.do?mediaType=AS400LOCAL',
					loadFilter:function(data){data.unshift({sourceTargetId:'',name:'-请选择-'});return data;}"/>
			</span>							
			<span class="toolSpan">
				<label>&nbsp;</label>
					<a id="search" class="easyui-linkbutton"
						data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
			</span>
		</div>
	</div>
	<div class="tmcpCenter" data-options="region:'center'" id="leftContra">
		<div id="failreAs400"style="height: 100%; width: 100%;" data-options="
														rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							fitColumns:true"> 
	    </div>
	</div>
</body>
</html>