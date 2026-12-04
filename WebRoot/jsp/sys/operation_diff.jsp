<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>
<html>
<head>
<title>任务查看差异表</title>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<meta http-equiv="x-ua-compatible" content="ie=8" />
<%@include file="/jsframe/baseEasyui.jsp"%>
<%@include file="/jsp/public/dictUtil.jsp"%>
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath}/themes/mystyle.css">
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath }/themes/icon.css">
<script type="text/javascript">
	$(function() {
		$('#operationDiff')
				.datagrid(
						{
							url : '${pageContext.request.contextPath}/sys/operation/getTaskDiffTable.do?taskId=${param.taskId}',
							singleSelect : true,
							fitColumns : true,
							pagination : true,
							pageList : [ 10, 20, 50 ],
							columns : [ [ {
								field : 'id',
								'title' : 'id',
								hidden : 'true'
							}
							, {
								field : 'user',
								'title' : '表用户',
								width : '25%'
							}
							, {
								field : 'ftable',
								'title' : '父表',
								width : '25%'
							}, {
								field : 'stable',
								'title' : '子表',
								width : '25%'
							}, {
								field : 'remark',
								'title' : '说明',
								width : '50%'
							} ] ],
							'toolbar' : "#tb"
						});
	});
	function returnLevel() {
		$("#ret").attr("href", "../conf/scan_conf.jsp");
	}
	function exportExcel(){
		window.location.href="${pageContext.request.contextPath}/sys/operation/exportTaskDiffTable.do?taskId=${param.taskId}";
	  }
    function checkExport(){
       var url="${pageContext.request.contextPath}/sys/operation/checkExport.do?taskId=${param.taskId}";
       $.post(url,function(data){
          if(data.success){
             exportExcel();
          }else{
            $.messager.alert('提示', data.message, 'info');
          }
       },"json");
    }
</script>
</head>
<body class="easyui-layout">
	<div class="comeBackFr">
	    <a id="export" href="#" onclick="checkExport()" >导出</a>  
	     &nbsp;&nbsp;
		<a id="ret" href="#" onclick="returnLevel()">返回</a>
	</div>
	<div class="tmcpCenter" region="center">
		<div id="operationDiff" title="差异表记录"
			style="height: 100%; width: 100%;"
			data-options="
	   												rownumbers:true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10,fitColumns:true,">
		</div>
	</div>
</body>
</html>
