<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>脱敏校验</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript">
	var taskTypeMap = getmap("taskType");//获取数据字典参数对应的值
		$.ajaxSettings.async = false;
	var taskStatusMap = getmap("taskStatus");//获取数据字典参数对应的值
	function addPlusTaskW(){
		$('#addTaskwin').window({title:"添加"});
		$('#addTaskwin').window('open');
		$("#addTaskIf").attr("src","add_desensitization_check.jsp");
	}
	
	function taskExecuteW() {
		  var selectedArray = $('#taskList').datagrid('getSelections');
		  if(selectedArray.length==1){
	  	        var id = selectedArray[0].checkoutTaskId;
	       		$.ajax({
				    cache: true,
					type: "POST",
					url:"${pageContext.request.contextPath}/check/check/startTask.do?id="+id+"&startFlag=false&isTaskRun=true",
					async: false,
					dataType:"json",
					success: function(data) {
						if(data.success){ 
							$.messager.alert('提示', data.message , 'info'); 
							delayRefresh();
						}else{
							 $.messager.alert('提示', data.message , 'error'); 
						}
					 }
				});
				//注册监听器
				refreshListener();
		  }
		  else{
			  $.messager.alert('提示', '请选择一条记录!', 'info');
			}

		}

	
	$(function(){	
		$('#taskList').datagrid({    
    	url:'${pageContext.request.contextPath}/check/check/selectAllTask.do', 
    	remoteSort: true, 
    	onSortColumn:alertColumn,
    	columns:[[
			{field:'ck',checkbox:true },
			{field:'checkoutTaskId','title':'ID',hidden:'true'},
			{field:'taskNo','title':'taskNo',hidden:'true'},
        	{field:'checkoutTaskName',title:'任务名称',width:'15%',sortable:true,
				formatter:function(value,row,index){
					return '<a class="taskLink" href="./desensitization_check_list.jsp?' +
        				'checkoutTaskId='+row.checkoutTaskId+'">'+value+'</a>' }},
        	{field:'sourceId',title:'脱敏源',hidden:'true',width:'15%'},
			{field:'sourceName',title:'脱敏源',width:'15%',sortable:true}, 
			{field:'targetId',title:'脱敏目标',hidden:'true',width:'12%'},  
        	{field:'targetName',title:'目标 ',width:'11%',sortable:true},
        	{field:'checkoutCount',title:'数据内容校验条数',width:'10%',sortable:true},
        	{field:'startDate',title:'开始时间',width:'13%',sortable:true,align:'center'},
        	{field:'endDate',title:'结束时间',width:'13%',sortable:true,align:'center'},
        	{field:'executeResult',title:'执行结果 ',width:'7%',align:'center',formatter:function(value){
        		
        		
        		if(value==0){
        			return '初始化'
        		}else if(value==1){
        			return '<span class="taskLink" href="javascript:;" style="color:#0884ED">通过</span>'
        		}else if(value==2){
        			return '<span class="taskLink" href="javascript:;" style="color:#ff4f4f">不通过</span>'
        		}
        	}},
        	{field:'status',title:'任务状态',width:'7%',sortable:true,sorter:strSort,formatter:function(value){
        		if(value==0){
        			return '初始化'
        		}else if(value==1){
        			return '执行中'
        		}else if(value==2){
        			return '完成'
        		}
        	}},
        	{field:'id2',title:'操作',width:'7%',align:'center',
        		formatter: function(value,row,index){
        		       var operation="<a class='iconMiddle' href='javascript:;' title=\"修改\" onclick=modTask(\'"+row.checkoutTaskId+"\')><img src='${pageContext.request.contextPath}/themes/icons/pencil.png' /></a><a class='iconMiddle' href='javascript:;' title=\"删除\" onclick=dropTask(\'"+row.checkoutTaskId+"\')><img src='${pageContext.request.contextPath}/themes/icons/cancel.png' /></a>";
        		       return operation;
        		}
        	}]],
	    	'toolbar':"#tb",
		});
			
		$("#search").click(function(){
			var url="${pageContext.request.contextPath}/task/task/getImportTaskPage.do?"+$("#myform").serialize();
			$('#taskList').datagrid({ url:url});
		});
	});
	function modTask(checkoutTaskId){
		//alert(checkoutTaskId);
		
		$('#addTaskwin').window({title:"编辑"});
		$('#addTaskwin').window('open');
		$("#addTaskIf").attr("src","add_desensitization_check.jsp?checkoutTaskId="+checkoutTaskId);
	}
	function dropTask(checkoutTaskId){
		$.ajax({
					type: "POST",
					url:"${pageContext.request.contextPath}/check/check/delete.do?checkoutTaskId="+checkoutTaskId,
					async: false,
					dataType:"json",
					success: function(data) {
						if(data.success){ 
							$.messager.alert('提示', data.message , 'info'); 
							 $('#taskList').datagrid('reload');
						}else{
							 $.messager.alert('提示', data.message , 'error'); 
						}
					 }
				});
	}
	
	//17-5-23 qsf  页面排序 
	function alertColumn(sort, order) {
		//  alert(sort+'-'+order);  
		$("#taskList").datagrid("reload");
	}

	function strSort(a, b) {
		var a1 = parseInt(a);
		var b1 = parseInt(b);
		if (a1 > 0 && b1 > 0) {
			return a1 > b1 ? 1 : -1;
		}
		return (a + '').localeCompare(b + '') > 0 ? 1 : -1;
	}

	function numberSort(a, b) {
		if (a == "") {
			a = 0;
			if (b == 0) {
				return -1;
			}
		}
		if (b == "") {
			b = 0;
			if (a == 0) {
				return 1;
			}
		}
		var number1 = parseFloat(a);
		var number2 = parseFloat(b);
		return (number1 > number2 ? 1 : -1);
	}

	
 	//注册监听器
	function refreshListener() {
		try {
			JS.Engine.on({
				asynRefreshListener : function(result) {
				reload();
				}
			});
			//cometConn 为web.xml 设置的CometServlet url
			JS.Engine.start('cometConn');
			JS.Engine.on('start', function(cId, channelList, engine) {
			});
		} catch (err) {
			alert(err.message);
		}
	}				
	//延时三秒刷新	
	function delayRefresh(){
	        setTimeout("reload()","3000");
	}	      
	
	</script>
</head>
<body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div id="taskList" title="脱敏校验" style="width:100%;height:100%;"
												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		    </div>
		    <div id="tb" style="padding:5px;height:auto">
				<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
					<div style="width:880px;" class="toolSelSe">
						<span class="toolSpan">
							<label for="eventCode">
							任务名称:
							</label>
							<input name="taskName" class="easyui-validatebox" type="text"
								style="width: 150px;" />
						</span>
						<span class="toolSpan">
							<label for="startDate">
								开始时间:
							</label>
							<input name="enforceStartDate" type="text" class="easyui-datebox"/>
						</span>
						<span class="toolSpan">
							<label for="endDate">
								结束时间:
							</label>
							<input name="enforceEndDate" type="text" class="easyui-datebox" />
						</span>
						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>
					</div>
					<div class="tbIcon" style="margin-bottom:5px;position:absolute;bottom:4px;right:20px;">
						<a href="javascript:void(0);" title="执行" id="run" class="easyui-linkbutton" iconCls="icon-play" plain="true"  onclick="taskExecuteW()"></a>
					</div>
				</form>
				<div>
					<a href="javascript:void(0);" id="createTask" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addPlusTaskW()">添加</a>
					<a id="load" href="${pageContext.request.contextPath }/moban/masking_check_out_template.xlsx" onclick="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true">下载数据校验模板</a>
				</div>
			</div>
		</div>
		<div id="addTaskwin" class="easyui-window" style="width:920px;height:360px;overflow-x:hidden;"   
		        data-options="title:'添加',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="addTaskIf" style="width:910px;height:300px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>	
	</body>
</html>