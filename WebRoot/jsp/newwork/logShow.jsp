<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path;
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<title>中恒华瑞数据管理系统</title>
<link rel="stylesheet" type="text/css" href="<%=basePath%>/jsframe/easyui/themes/default/easyui.css">     
<link rel="stylesheet" type="text/css" href="<%=basePath%>/jsframe/easyui/themes/base.css"> 
<script type="text/javascript" src="<%=basePath%>/jsframe/jquery/jquery-1.8.0.min.js"></script>
<script type="text/javascript" src="<%=basePath%>/jsframe/easyui/jquery.easyui.min.js"></script>
<script type="text/javascript" src="<%=basePath%>/jsframe/easyui/locale/easyui-lang-zh_CN.js"></script>
<script type="text/javascript" src="<%=basePath%>/jsframe/jquery/ajaxfileupload.js"></script>
<script type="text/javascript" src="<%=basePath%>/jsframe/jquery/map.js"></script>	
<link rel="stylesheet" type="text/css" href="<%=basePath%>/themes/mystyle.css">
<link rel="stylesheet" type="text/css" href="<%=basePath%>/themes/icon.css">
<style type="text/css">
.toolSpan {
  display: inline-block;
  margin-right: 5px;
  margin-bottom: 10px;
}
</style>
<script type="text/javascript">


/**
 * 任务列表
 */
alter("111111111111111111");
/**
 * 删除任务
 */

//秒转时间

</script>
</head>
   <body>
		<div class="tmcpCenter" data-options="region:'center'" >
			<div id="fileTaskW" title="日志文件展示" style="width:100%;height:100%"

												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
          		 日志文件展示
		    </div>
		    
		</div>
		
		<!-- 创建文件任务3-15 -->
		<div align="left">
		
									   	<%=request.getAttribute("logView")%>
     	</div>
</body>
</html>