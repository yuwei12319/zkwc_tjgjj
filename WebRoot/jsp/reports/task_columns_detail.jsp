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
	
	$('#columnList').datagrid({ 
    	url:'${pageContext.request.contextPath}/task/column/getTableColumnsTaskListByTableId.do?tableId='+tableId,
    	columns:[[
			{field:'columnId',title:'列id',hidden:'true'},
			{field:'seq',title:'列序号',width:'8%'},
			{field:'columnName',title:'列名',width:'25%'},  
        	{field:'dataType',title:'值类型',width:'20%'},
			{field:'bussineType',title:'业务类型',width:'10%',
				formatter:function(value,row,index){
					return value=='MOVE' ? '迁移':'脱敏';
			}},
			{field:'pkFlag',title:'是否主键',width:'8%'},   
        	{field:'securityRuleName',title:'脱敏策略',width:'20%'},
        	{field:'disableStatus',title:'禁用状态',width:'8%',
        		formatter:function(value,row,index){
						if(row.disableStatus=='1'){
								return '禁用'
							}
							if(row.disableStatus=='0'){
								return '启用'
							}}
        	}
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
			<div id="columnList" title="执行管理-详细进度-表详情显示" style="height: 100%; width: 100%;"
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