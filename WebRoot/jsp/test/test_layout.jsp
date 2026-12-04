<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
		<title>例子</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>

	</head>
	<body class="easyui-layout">
 
    <div data-options="region:'north',title:'',split:true" style="height:100px;"></div>   
 
    <div data-options="region:'west',title:'操作栏',split:true" style="width:100px;"></div>   
    <div data-options="region:'center',title:'center title'" style="padding:5px;background:#eee;"></div>   

	</body>
</html>