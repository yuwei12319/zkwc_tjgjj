<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";

//  media_type in ('DB') and data_base !='HIVE'

String type = request.getParameter("TYPE");

%>
<!DOCTYPE html>
<html>
<head>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
 	<base href="<%=basePath%>">
	<title>源管理</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<script type="text/javascript">
	//页面加载	 
	var testStatus = true;
	$.ajaxSettings.async = false;
	var sourceUrl;
	var databaseTypeMap=getmap("databaseType");
	$.extend($.fn.validatebox.defaults.rules, {
		number: {
			validator: function (value, param) {
				return /^[0-9]+$/.test(value);
			},
			message: '请输入数字'
		},
		name: {
			validator: function(value, param){
				return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
			},
			message: '名称不能含有特殊字符'
		},
		maxLengthName: {
			validator: function(value, param){
				return  60 >= value.length;
			},
			message: '输入内容不能超过60个字符'
		},
		description: {
			validator: function(value, param){
				return  300 >= value.length;
			},
			message: '输入内容不能超过300个字符'
		},
		maxLengthDespcrition: {
			validator: function(value, param){
				return  300 >= value.length;
			},
			message: '输入内容不能超过300个字符'
		},
		ip: {
			validator: function(value, param){
				return /^(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])$/.test(value);
			},
			message: 'ip格式不正确'
		},
		maxnumber: {
			validator: function (value, param) {
				return 10 >= value.length;
			},
			message: '该输入不能大于10位'
		}
		,
		hostname: {
			validator: function(value, param){
			if(value){
				return 1<=value.trim().length;
			}else{
			return true;
			}
			},
			message: '名称不能为空'
		}
	});
	
$(function(){

//数据源
$('#dataBaseSourceGrid').datagrid({    
   	
	//	url:'${pageContext.request.contextPath}/data/hdst/getSourceDbPage.do',
	url:'${pageContext.request.contextPath}/data/hdst/getSourceByTypePage.do?type=<%=type%>',
	//url:'${pageContext.request.contextPath}/data/hdst/getSourceDbPage.do',
   	checkOnSelect: true,
   	singleSelect:true,
   	fitColumns:true,
   	pageList: [10, 20, 50],
   	columns:[[
		{field:'pk',checkbox:true },
		{field:'url',title:'url',hidden:true},
		{field:'sourceTargetId',title:'ID',hidden:true},
		{field:'name',title:'名称',width:'12%',formatter:function(value,row,index){
					return '<a class="taskLink" href="./jsp/reports/scan/scan_result.jsp?' +
        				'sourceTargetId='+row.sourceTargetId+'">'+value+'</a>' }},
       	{field:'ipAddress',title:'IP',width:'10%'},
       	{field:'dataBase',title:'数据库类型',width:'14%',formatter:function(value,row,index){return databaseTypeMap.get(value);}}
   	]],
   	'toolbar':'#tb'
});

});

	</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" region="center" >		
		<div id="dataBaseDiv" class="easyui-tabs managementObj" border="false" style="width:100%;height:100%">
			<div  title="源管理" data-options="selected:true" >
				<div  id="dataBaseSourceGrid" style="height: 100%; width: 100%;" data-options="
		   												rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							pagination:true,
			                							pageSize:10,fitColumns:true">
			    </div>				
							
			</div>
			
					
		</div>
	</div>

	<div class="tmcpCenter">
		<!-- 源管理-数据库-包含用户 -->
		<div id="sourceContainsUser" class="easyui-window" title="授权用户" data-options="collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="width:200px;display:none;">		
				<div id="sourceContainsUserGrid" style="height: 100%; width: 100%;" data-options="
		   												rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							pagination:true,
			                							pageSize:10,fitColumns:true"></div>	
		</div>
	</div>
			
</body>
</html>