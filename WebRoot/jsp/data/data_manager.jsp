<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<title>数据管理-数据查看</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	
	
	var databaseTypeMap=getmap("databaseType");
	$(function(){
	
		//数据源
		$('#dataManager').datagrid({    
		   	url:'${pageContext.request.contextPath}/data/manager/getDataManager.do' ,
		   	checkOnSelect: true,
		   	singleSelect:true,
		   	pageList: [10, 20, 50],
		   	fitColumns:true,
		   	columns:[[
				{field:'sourceTargetId',title:'ID',hidden:true},
				{field:'name',title:'名称',width:'16%'
					,formatter:function(value, row, index){
						return view(value, row, index);
					}},
		       	{field:'dataSourceIp',title:'数据源',width:'18%'},
		       	{field:'dataType',title:'数据库类型',width:'20%',formatter:function(value,row,index){return databaseTypeMap.get(value);}},
		       	{field:'userCount',title:'用户数',width:'14%'},
		       	{field:'charSet',title:'字符集',width:'16%'},
		       	{field:'connStatus',title:'连接状态',width:'13%'},
		   	]],
		   	toolbar:'#tb'
		});
		/*用户组添加操作图标*/
		function view(value, row, index) {  
			return '<a href="data_user.jsp?sourceTargetId='+row.sourceTargetId+'">'+row.name+'</a>';
		} 
	});
	/*查询*/
	function search(value){ 
		var name = value;
        $('#dataManager').datagrid({ url:'${pageContext.request.contextPath}/data/manager/getDataManager.do?conditions='+name});
    } 
	</script>	
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" region="center"  >
		<div id="dataManager" style="height: 100%; width: 100%;"
				data-options="
										rownumbers:true,
           						 		autoRowHeight:false,
            							pagination:true,
            							pageSize:10">
		</div>
		<div id="tb" style="padding:5px;height:auto">
			<div style="height:32px;">
				
			</div>
			<div class="searchBox1">
				<input class="easyui-searchbox" data-options="searcher:search" >
			</div>
		</div>				
	</div>	
</body>
</html>