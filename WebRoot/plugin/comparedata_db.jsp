<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>脱敏对比</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<style>
		.toolSelSe input:hover{border:0;}
		.toolSelSe .combo {  width: 198px!important;  }
		
	</style>
	<script type="text/javascript">
	$.ajaxSettings.async = false;
	$(function(){
		var initData = [{'code':'','value':''}];
		$("#taskName").combobox({
			onChange: function(){
			var taskId = $("#taskName").combobox("getValue");
			if(taskId==''){
				$('#tabOwner').combobox('clear');
			    $('#tabName').combobox('clear');	
			    $('#tabOwner').combobox('loadData',initData);
			    $('#tabName').combobox('loadData',initData);
				$("#fileTaskWAfter,#fileTaskW").datagrid({
					fitColumns:true,
					columns:[]
				}).datagrid('loadData',{total:0,rows:[]});					
				return;
			}
			$.ajax({
				type:"post",
				url:"${pageContext.request.contextPath}/task/task/getOwners.do?taskId="+taskId, 
		        async: false,
				dataType:"json",
		        success:function(data){
			        
			        $('#tabOwner').combobox('clear');
			        $('#tabName').combobox('clear');
			        $('#fileTaskW,#fileTaskWAfter').datagrid({
			        	fitColumns:true,
			            columns : [] 
				       }).datagrid('loadData',{total:0,rows:[]});
					data.unshift({code:'',value:'--请选择--'});
		        	$('#tabOwner').combobox('loadData',data);
		        }
			});

		}
		});		

		$("#tabOwner").combobox({
			onChange: function(){
			var tableOwner = $("#tabOwner").combobox("getValue");
			var taskId = $("#taskName").combobox("getValue");
			if(taskId=='' || tableOwner==''){
			    $('#tabName').combobox('clear');	
			    $('#tabName').combobox('loadData',initData);
				$("#fileTaskWAfter,#fileTaskW").datagrid({
					fitColumns:true,
					columns:[]
				}).datagrid('loadData',{total:0,rows:[]});					
				return;
			}
			$.ajax({
				type:"post",
				url:"${pageContext.request.contextPath}/task/task/getTables.do?tableOwner="+tableOwner+"&taskId="+taskId, 
		        async: false,
				dataType:"json",
		        success:function(data){
			        $('#tabName').combobox('clear');
			        $('#fileTaskW,#fileTaskWAfter').datagrid({
			        	fitColumns:true,
			            columns : [] 
				       }).datagrid('loadData',{total:0,rows:[]});
					data.unshift({code:'',value:'--请选择--'});
		        	$('#tabName').combobox('loadData',data);
		        }
			});
		}
		});

		
		
		$('#fileTaskW,#fileTaskWAfter').datagrid({    
    
		});
		
		//竖向滚动条联动
			var contents = $('#leftContra div.datagrid-body');
			var contents4 = $('#rightContra div.datagrid-body');
			contents.scroll(function () {
				var localH=$('#leftContra div.datagrid-view2 div.datagrid-body').scrollTop();
				$('#rightContra div.datagrid-view2 div.datagrid-body').scrollTop(localH);
			});
			contents4.scroll(function () {
				var localH=$('#rightContra div.datagrid-view2 div.datagrid-body').scrollTop();
				$('#leftContra div.datagrid-view2 div.datagrid-body').scrollTop(localH);
			});

			//横向滚动条联动
			var contents1 = $('#leftContra div.datagrid-view2 div.datagrid-header');
			var contents2 = $('#rightContra div.datagrid-view2 div.datagrid-header');
			contents1.scroll(function () {
				var local=$('#leftContra div.datagrid-view2 div.datagrid-body').scrollLeft();
				$('#rightContra div.datagrid-view2 div.datagrid-body').scrollLeft(local);
			});
			contents2.scroll(function () {
				var local=$('#rightContra div.datagrid-view2 div.datagrid-body').scrollLeft();
				$('#leftContra div.datagrid-view2 div.datagrid-body').scrollLeft(local);
			});
	});

	function searchForm(){
		var tableName = $("#tabName").combobox("getValue");
		var taskId = $("#taskName").combobox("getValue");
		var tableOwner = $("#tabOwner").combobox("getValue");
		$.ajax({
			   cache: true,
				type: "POST",
				url:"${pageContext.request.contextPath}/task/task/getCompareData.do?" +
					"taskId="+taskId+"&tableOwner="+tableOwner+"&tableName="+tableName,
				async: false,
				dataType:"json",
				success: function(data) {
					
				        var columns = new Array(); //定义列集合 

				    	//脱敏前
				    	var before = data[0].before;
					    	
				        //根据首行数据创建columns配置  
				        $.each(before[0], function(i, v) {  
				                var column = {};  
				                column["title"] =  i;//我这里默认用键值做title，一般可以根据键值自定义  
				                column["width"] = '25%';  
				                column["field"] =  i;//数据的键值就是field  
				                column["align"] = "center";  
				                columns.push(column);//放入定义数组  
				        });  
				  
				        //实例化一个datagrid  
				        $('#fileTaskW').datagrid({  
				        	fitColumns:true,
				            columns : [columns]  
				        }).datagrid("loadData", before);//实例化之后立刻载入数据源 

				        //脱敏后
				        var after = data[0].after;
				        var columns1 = new Array(); //定义列集合 	
				        //根据首行数据创建columns配置  
				        $.each(after[0], function(i, v) {  
				                var column = {};  
				                column["title"] =  i;//我这里默认用键值做title，一般可以根据键值自定义  
				                column["width"] = '25%';  
				                column["field"] =  i;//数据的键值就是field  
				                column["align"] = "center";  
				                columns1.push(column);//放入定义数组  
				        });  
				  
				        //实例化一个datagrid  
				        $('#fileTaskWAfter').datagrid({  
				        	fitColumns:true,
				            columns : [columns1]  
				        }).datagrid("loadData", after);//实例化之后立刻载入数据源 
				 }
			});
	}

</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" data-options="region:'north'" style="width:100%;overflow:hidden;">
		<div class="toolSelSe">
			<span class="toolSpan" style="padding-bottom:6px;">
				<span class="toolName">任务名称：</span>
				<input name="taskName" class="easyui-combobox" id="taskName" 
					data-options="valueField:'code',textField:'value',
					url:'${pageContext.request.contextPath}/task/task/getTaskName.do',
					loadFilter:function(data){data.unshift({code:'',value:'--请选择--'});return data;}"/>
			</span>							
			<span class="toolSpan">
				<span class="toolName">表用户:</span>
				<input name="tabOwner" class="easyui-combobox" id="tabOwner"
					data-options="valueField:'code',textField:'value',panelHeight:'150'"
					/>
			</span>
			<span class="toolSpan">
				<span class="toolName">表:</span>
				<input name="tabName" class="easyui-combobox" id="tabName"
					data-options="valueField:'code',textField:'value',panelHeight:'150'"
					/>
			</span>
			<a href="#" class="easyui-linkbutton" data-options="iconCls:'icon-search'" onclick="searchForm()">查&nbsp;询</a>
		</div>
	</div>
	<div class="tmcpCenter" data-options="region:'center'" id="leftContra">
		<div id="fileTaskW" title="脱敏前" style="width:100%;height:100%" data-options="rownumbers:true,autoRowHeight:false"> 
	    </div>
	</div>
	<div class="tmcpCenter" data-options="region:'east'" style="width:50%;" id="rightContra">
		<div id="fileTaskWAfter" title="脱敏后" style="width:100%;height:100%" data-options="rownumbers:true,autoRowHeight:false"> 
	    </div>
	</div>
</body>
</html>