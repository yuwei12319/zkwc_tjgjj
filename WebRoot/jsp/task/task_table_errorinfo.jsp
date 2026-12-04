<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<% String tableId=request.getParameter("tableId");%>
<html>
	<head>
	<title>列任务</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	var taskTypeMap= getmap("taskStatus");//获取数据字典参数对应的值
	var tableId = "<%=tableId%>";

	$(function(){	
	
	$('#errorList').datagrid({    
    //	url:'${pageContext.request.contextPath}/task/column/getTableColumnsTaskListByTableId.do?tableId='+tableId,
    	url:'${pageContext.request.contextPath}/table/task/getTabErrorinfoByTableId.do?tableId='+tableId, 
    	columns:[[
		{field:'tableId','title':'tableId',hidden:'true'},
				//{field:'exceptioninf',title:'返回信息',hidden:'true'},
				/* {field:'retmessage',title:'返回信息',hidden:'true'},	 */
				{field:'tablename',title:'表名称',width:'8%',align:'center'},
				{field:'tableowner',title:'表所有者',width:'6%',align:'center'},	
				{field:'tmptablename',title:'临时表名称',width:'6%',align:'center'},	  
				{field:'insertsql',title:'输入语句',width:'15%',align:'center'},
				{field:'querysql',title:'查询语句',width:'15%',align:'center'},
				{field:'threadcount',title:'线程数',width:'6%',align:'center'},
				{field:'submitcount',title:'提交数',width:'4%',align:'center'},
				{field:'submitbatch',title:'批量',width:'4%',align:'center'},
				{field:'exceptioninf',title:'原因',width:'22%',align:'center'},
				{field:'businessType',title:'类型',width:'3%',align:'center'},
	        	{field:'creationDate',title:'日期',width:'12%',align:'center'}
    	]]
	}); 
	
});

</script>
</head>
<body class="easyui-layout">	

		<div class="tmcpCenter" data-options="region:'center'">
			<div class="comeBackFr">
				<a href="javascript:;" onclick="javascript:history.back(-1);">返回</a>
			</div>
			<div id="errorList" title="执行管理-详细进度-错误信息" style="height: 100%; width: 100%;"
				data-options="
    												rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:false
		                							">

		    </div>
		</div>
</body>
</html>