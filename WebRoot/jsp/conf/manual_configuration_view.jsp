<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jstl/core_rt" prefix="c"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";

%>
<!DOCTYPE html>
<html>
	<head>
  	<base href="<%=basePath%>">
	<meta charset="UTF-8">	
	<title>手工配置-查看</title>
	 <%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/icon.css">	
	<script type="text/javascript">
		$(function(){
			$('#dg').datagrid({    
			   	url:'${pageContext.request.contextPath}/cong/manual/queryTaskDetails.do?scanTaskId=${scanTaskId}',
			   	checkOnSelect: true,
			   	singleSelect:false,
			   	fitColumns:true,
			   	pageSize:10,
				pagination:true,
				pagePosition:"bottom",
				pageList: [10, 20, 50],
			   	columns:[[
			   		{field:'ck',checkbox:true },
					{field:'scanResultsId',title:'ID',hidden:true},
					{field:'tableOwner',title:'用户',width:'16%'},
			       	{field:'tableName',title:'表',width:'16%'},
			       	{field:'columnName',title:'列',width:'14%'},
			       	{field:'elementName',title:'脱敏信息',width:'18%'},
			       	{field:'securityRuleName',title:'脱敏算法',width:'14%'},
			       	{field:'status',title:'状态', width:'18%'}
			   	]],
			   	toolbar:'#tb'
			});
		});
	</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter checkAllBlock" region="center" >
		<div class="comeBackFr"><a href="javascript:;" onclick="javascript:history.back(-1);">返回</a></div>
		<div id="dg" fit="true"  title="手工配置-查看" style="height:480px" data-options="rownumbers:true,singleSelect:true,method:'get',toolbar:toolbar,">	   
		</div>
		<div id="tb" style="padding:5px;height:auto">
				<div style="margin-bottom:5px">
					<a href="javascript:;" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="alert('add')">新增</a>
					<a href="javascript:;" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="alert('del')">删除</a>
				</div>
				<div class="searchBoxW">
					<input id="searchId" class="easyui-searchbox" data-options="" >
				</div>
			</div>
	</div>	
</body>
</html>