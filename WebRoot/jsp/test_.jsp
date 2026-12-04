<%@ page language="java" import="java.util.*" pageEncoding="UTF-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>

<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN">
<html>
  <head>
    <base href="<%=basePath%>">
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript">
		function aa(){
			var url = $("#url").val();
			$.ajax({
				type:"post",
				url:'${pageContext.request.contextPath}/test/testSocket.do?url='+url,
				dataType:"json",
				success: function(data){
					$.messager.alert('成功',data.message,'info');
				}
			})
		}
	</script>
  </head>
  
  <body>
   		<div style="position: absolute;top: 30%;left: 20%;">
   			<input  id="url" class="easyui-validatebox" type="text" style="width: 300px;">
   			<button onclick="aa()">确定</button>
   		</div>
  </body>
</html>
