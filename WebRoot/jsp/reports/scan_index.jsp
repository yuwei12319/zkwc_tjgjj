<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
		<base href="<%=basePath%>">
		<title>首页</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8,ie=9,ie='edge'" />
		<%@include file="/jsframe/baseEasyui.jsp"%>	
		<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	</head>
<body class="easyui-layout">
	
	<table>
		<tr>
			<!--<td><img src ="<%=basePath %>/themes/icons/check.png" /></td><td>大数据敏感对象（个）</td>-->
		<!--	<td><img src ="<%=basePath %>/themes/icons/check.png" /></td><td>数据库敏感对象（个）</td>-->
			<!--<td><img src ="<%=basePath %>/themes/icons/check.png" /></td><td>文件敏感对象（个）</td>-->
			<!-- <td><img src ="<%=basePath %>/themes/icons/check.png" /></td><td>敏感信息（条）</td> -->
			<!-- <td><img src ="<%=basePath %>/themes/icons/check.png" /></td><td>新增敏感信息（条）</td> -->
		</tr>
		<tr></tr>
	</table>
	
	<div class="tmcpCenter" region="center" >	
		<div id="tabs" class="easyui-tabs"  border="false" style="width:100%;height:100%">
			
			 	   <iframe id="echartPic1" width="100%" height="100%" frameborder="0" src="jsp/reports/scan_task_info.jsp"  ></iframe> 
			 	
			<%--
			<div  style="width:100%;height:100%"  title="模板算法使用统计" >
			  <iframe id="echartPic3" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>
			<div  style="width:100%;height:100%"  title="用户详情操作" >
			  <iframe id="echartPic5" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>
			<div  style="width:100%;height:100%"  title="详细报表展现" >
			  <iframe id="echartPic6" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>	
			<div  style="width:100%;height:100%"  title="汇总报表展现" >
			  <iframe id="echartPic7" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>
		--%></div>
		
	</div>
	
</body>
</html>