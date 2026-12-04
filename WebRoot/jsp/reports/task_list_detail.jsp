<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
System.out.println("脱敏详情展现..");
%>
<html>
	<head>
	<title>脱敏详情展现</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/jquery.ocupload-1.1.2.js"></script>
	<script type="text/javascript">
	var taskTypeMap = getmap("taskType");//获取数据字典参数对应的值
	var taskStatusMap = getmap("taskStatus");//获取数据字典参数对应的值
	
	$(function(){	
		$('#taskList').datagrid({  
			pageList: [10, 20, 50],  
    		url:'${pageContext.request.contextPath}/task/detail/getTaskPage.do', 
	    	columns:[[
	    		{field:'ck','title':'复选框',checkbox:true },
	    		{field:'dataBase',title:'dataBase',width:'11%',hidden:'true'},
				{field:'id','title':'ID',hidden:'true',nocheck:true},
				{field:'userLogin','title':'创建用户',width:'10%',align:'center'},
	        	{field:'taskName',title:'任务名称',width:'12%',formatter:function(value,row,index){
	        		return '<a class="taskLink" href="./task_tables_detail.jsp?' +
        				'taskId='+row.id+'&taskType='+row.taskType+'&dataBase='+row.dataBase+'">'+value+'</a>'}},
	        	{field:'sourceId',title:'脱敏源',hidden:'true',width:'15%'},  
				{field:'sourceName',title:'脱敏源',width:'15%'}, 
				{field:'targetId',title:'脱敏目标',hidden:'true',width:'12%'},  
	        	{field:'targetName',title:'目标 ',width:'13%'},
	        	{field:'startDate',title:'开始时间',width:'13%',align:'center'},
	        	{field:'endDate',title:'结束时间',width:'13%',align:'center'},
	        	{field:'timeDiffent',title:'执行时长',width:'7%',align:'center',formatter:function(value,row,index){return timeformation(value)}},
	        	{field:'status',title:'任务状态',width:'7%',formatter:function(value,row,index){return taskStatusMap.get(value)}},
	        	{field:'taskType',title:'类型',width:'8%',formatter:function(value,row,index){return taskTypeMap.get(value)}},
		    	]],
	    		'toolbar':"#tb"
		});

		$("#search").click(function(){
			var url="${pageContext.request.contextPath}/task/detail/getTaskPage.do?"+$("#myform").serialize();
			$('#taskList').datagrid({ url:url});
		});

});
	
	
	//秒转时间
	function timeformation(value){
		if(value===''){
			return ''
		}
		var theTime = parseInt(value);// 秒
		var theTime1 = 0;// 分
		var theTime2 = 0;// 小时
			if(theTime > 60) {
				theTime1 = parseInt(theTime/60);
				theTime = parseInt(theTime%60);
				if(theTime1 > 60) {
	            	theTime2 = parseInt(theTime1/60);
	            	theTime1 = parseInt(theTime1%60);
	            }
    		}
        var result = ""+parseInt(theTime)+"秒";
        if(theTime1 > 0) {
        	result = ""+parseInt(theTime1)+"分"+result;
        }
        if(theTime2 > 0) {
        	result = ""+parseInt(theTime2)+"小时"+result;
        }
    	return result;
	}
	
	//导出PDF
	function exportExcel(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length>=1){
			var ids=[];
			$.each(selectedArray,function(index,item){
					ids.push(item.id);
				}
			);
			$('#taskDetailId').val(ids);
			$("#exportTaskDetail").submit();
		}else{
			$.messager.alert('提示', '请选择至少一条记录!', 'info');
		}
	}
</script>	
</head>
<body>
	<div id="tb" style="padding:5px;height:auto">			
		<div id="scanFloatwf">
			<h4 class='taskLinkTitle' style="display: inline-block;margin-bottom:0">脱敏详情展现</h4>
			<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="exportExcel();">导出</a>
		</div>
	</div>
	<table style="width:98%;height:auto;border-collapse:separate;border-spacing:20px 20px; background:#f1f8ff" class="reportTabGroup">
			<tr>
				<td colspan="2">
					<form action="${pageContext.request.contextPath }/task/detail/exportTaskDetailPdf.do" method="post" id="exportTaskDetail">
						<input type="hidden" name="ids" id="taskDetailId" value="" />
					</form>
					<form id="myform" method="post" enctype="application/x-www-form-urlencoded">
						<div id="dd">
							<input name="enforceStartDate" type="text" class="easyui-datebox" data-options="prompt:'开始时间'"/>
							~
							<input name="enforceEndDate" type="text" class="easyui-datebox" data-options="prompt:'结束时间'"/>
							<span class="toolSpan">
								<a id="search" class="easyui-linkbutton">查&nbsp;&nbsp;询</a>
							</span>
						</div>
					</form>
				</td>
			</tr>
			<tr>
				<td colspan="2" class="scanTaskInfoTd">
					<div id="taskList" data-options="rownumbers:true,
    												checkOnSelect: true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		   			 </div>
				</td>
			</tr>
	</table>    
</body>
</html>