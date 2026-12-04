<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>脱敏数据-文件对比</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<style>
		.toolSelSe input:hover{border:0;}
	</style>
	<script type="text/javascript">
		$.ajaxSettings.async = false;
	$(function(){	
		var initFileData = [{'code':'','value':'--请选择--'}];
		$('#fileName').combobox('loadData',initFileData);
		//切换任务名称
		$("#taskName").combobox({
			onChange:function(){
				var taskId = $("#taskName").combobox('getValue');
				if(taskId==''){
					$('#fileName').combobox('clear');	
					$('#fileName').combobox('loadData',initFileData);	
					$("#fileTaskWAfter,#fileTaskW").datagrid({
						fitColumns:true,
						columns:[]
					}).datagrid('loadData',{total:0,rows:[]});					
					return;
				}
				$.ajax({
					type:"POST",
				        url:'${pageContext.request.contextPath}/zx/fileName.do?taskId='+taskId,
				        dataType:"json",
				        success: function(data) {
				        	$('#fileName').combobox('clear');
							$("#fileTaskWAfter,#fileTaskW").datagrid({
								fitColumns:true,
								columns:[]
							}).datagrid('loadData',{total:0,rows:[]});					        	
				        	data.unshift({code:'',value:'--请选择--'});
				        	$('#fileName').combobox('loadData',data);
				        }					
				})
			}
		});
		
		$("#fileTaskWAfter,#fileTaskW").datagrid({
			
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
	
	//查询
	function query(){
		var taskId = $("#taskName").combobox('getValue');
		var fileName = $("#fileName").combobox('getValue');
		if(taskId=='' || fileName==''){
			return;
		}
		$.ajax({
			type:"POST",
		        url:'${pageContext.request.contextPath}/zx/fileCompare.do?taskId='+taskId+'&fileName='+fileName,
		        dataType:"json",
		        success: function(data) {
		        	alert(JSON.stringify(data));
		        	//脱敏前数据
		        	var sourceData = data[0].source;
		        	var columns = new Array();
			        var w=0;
			        $.each(sourceData[0], function(i, v) {  
		                var column = {};  
		                column["title"] =  i;//我这里默认用键值做title，一般可以根据键值自定义  
		                column["width"] = '15%';  
		                column["field"] =  i;//数据的键值就是field  
		                column["align"] = "center";  
		                columns.push(column);//放入定义数组  
			        });
			        //实例化一个datagrid  
			        $('#fileTaskW').datagrid({  
			        	fitColumns:true,
			            columns : [columns]  
			        }).datagrid("loadData", sourceData);//实例化之后立刻载入数据源 		
			        
			        
			        //脱敏后数据        	
		        	var targetData = data[0].target;
			        var columns1 = new Array();
			        var y=0;
			        $.each(targetData[0], function(p, v) {  
		                var column1 = {};  
		                column1["title"] =  p;
		                column1["width"] = '15%';  
		                column1["field"] =  p;
		                column1["align"] = "center";  
		                columns1.push(column1);
			        });
			        $('#fileTaskWAfter').datagrid({  
			        	fitColumns:true,
			            columns : [columns1]  
			        }).datagrid("loadData", targetData);		        	
		        }			
		})
	}	
</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" data-options="region:'north'" style="width:100%;overflow:hidden;">
		<div class="toolSelSe">
			<span class="toolSpan" style="padding-bottom:6px;">
				<span class="toolName">任务名称：</span>
				<input id="taskName" name="taskName" class="easyui-combobox"
					data-options="valueField:'code',textField:'value',
					url:'${pageContext.request.contextPath }/zx/fileTask.do',
					loadFilter:function(data){data.unshift({code:'',value:'-请选择-'});return data;}"/>
			</span>							
			  <span class="toolSpan">
				<span class="toolName">文件名:</span>
				<input name="fileName"id="fileName" class="easyui-combobox" 
					data-options="valueField:'code',textField:'value'" onChange="aa()"/>
			</span>
			<a id="searchQuery" href="javascript:void(0);" onclick="query()" class="easyui-linkbutton" iconCls="icon-search">查&nbsp;询</a>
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