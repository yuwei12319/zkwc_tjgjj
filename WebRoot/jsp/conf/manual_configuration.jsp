<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";

%>
<!DOCTYPE html>
<html>
	<head>
  	<base href="<%=basePath%>">
	<meta charset="UTF-8">
	<title>手工配置</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript">
		$(function(){
			$('#dg').datagrid({    
			   	url:'${pageContext.request.contextPath}/cong/manual/taskList.do',
			   	checkOnSelect: true,
			   	singleSelect:false,
			   	fitColumns:true,
			   	pageSize:10,
				pagination:true,
				pagePosition:"bottom",
				pageList: [10, 20, 50],
			   	columns:[[
			   		{field:'ck',checkbox:true },
					{field:'scanTaskId',title:'ID',hidden:true},
					{field:'scanTaskName',title:'配置名称',width:'16%'},
			       	{field:'sourceName',title:'数据源',width:'16%'},
			       	{field:'templateName',title:'模板',width:'14%'},
			       	{field:'creationDate',title:'时间',width:'18%'},
			       
			       	{field:'view',title:'查看结果',width:'14%',formatter:view},
			       	{field:'operate',title:'操作', width:'18%',formatter:operate}
			       		
			   	]],
			   	toolbar:'#tb'
			});
		});
				/*添加操作图标*/
			function view(value, row, index) {  
			    return '<a href="javascript:void(0)" class="operate-icon icon-view" onclick="queryTaskDetails(\''+row.scanTaskId+'\')" ></a>';  
			} 
			function operate(value, row, index) {  
			    return '<a href="javascript:void(0)" onclick="goToUupdateTaskInfo(\''+row.scanTaskId+'\')"class="operate-icon icon-edit"></a><a href="javascript:void(0)" onclick="deleteTaskByPrimaryKey(\''+row.scanTaskId+'\')" class="operate-icon icon-cancel"></a>';  
			} 
	</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" region="center" >
		<div id="dg" fit="true" title="手工配置" style="height:480px" data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
		</div>
		<div id="tb" class="clearfix" style="padding:5px;height:auto">
			<div style="margin-bottom:5px">
				<a id="addManCon" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true">新增</a>
				<a id="cancelManCon" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true">删除</a>
			</div>
			<div class="searchBoxW">
				<input id="searchScanTaskId" class="easyui-searchbox" data-options="" >
			</div>
		</div>
	</div>
	<div id="addManualScan" class="easyui-window" title="新增手工扫描" data-options="iconCls:'icon-add',
        modal:true,resizable: false,closed:true" style="width:780px;height:500px;">
      <iframe id="addManualScanIframe" style="width:740px;height:700px;border:0px;overflow-x:hidden; overflow-y:hidden;" src=""></iframe>  
    </div>
    <div id="scanTaskPreview" class="easyui-window" title="" data-options="iconCls:'icon-add',modal:true,resizable: false,closed:true" style="width:780px;height:500px;">
      <iframe id="scanTaskPreviewIframe" style="width:740px;height:700px;border:0px;overflow-x:hidden; overflow-y:hidden;" src=""></iframe>  
    </div>

	<script>
		$("#addManCon").click(function(){
			$("#addManualScanIframe").attr("src", "${pageContext.request.contextPath}/cong/manual/goToAddManual.do");
				$('#addManualScan').window({title:"新增手工扫描"});
		      	$('#addManualScan').window('open');
		      	$('#addManualScan').window('center');
                // window.location.href="${pageContext.request.contextPath}/cong/manual/goToAddManual.do";
		});
		$("#cancelManCon").click(function(){
			 var selectedArray = $('#dg').datagrid('getSelections');
				 var scanTaskIds="";
				 $.each(selectedArray,function(){
					 scanTaskIds += this.scanTaskId + ',';
				 });
				 if(scanTaskIds.length>0){
			  			var str = selectedArray.length + '条数据将被删除,是否继续?';
			  			$.messager.confirm('提示',str,function(flag){
			               if(flag){
			            	   var id =scanTaskIds;
						      // alert(id);
						       $.ajax({
					                			cache: true,
					                			type: "POST",
					                			url:"${pageContext.request.contextPath}/cong/manual/batchDeleteScanTask.do?scanTaskIds="+id,
					                			async: false,
					                			dataType:"json",
					                			success: function(data) {
					                				if(data.success){
													    $('#dg').datagrid('reload');
												    }
					                			}
					            	});
			               
			               }

			  		    });
			  
			  
			  
				 }else{
					 $.messager.alert('提示', '请选择一条记录!', 'info');
				 }
		})	

	</script>
	<script>
	//通过主键删除
		function deleteTaskByPrimaryKey(scanTaskId){
			//window.location.href="${pageContext.request.contextPath}/cong/manual/deleteByPrimaryKey.do?scanTaskId="+scanTaskId;
			
				$.ajax({
					     cache: true,
					    type: "POST",
					     url:"${pageContext.request.contextPath}/cong/manual/deleteByPrimaryKey.do?scanTaskId="+scanTaskId,
					     async: false,
					     dataType:"json",
					     success: function(data) {
					              if(data.success){ 
									$('#dg').datagrid('reload');
								  }
					             }
					     
				});
		
		}
		
	//查看任务详情
	function queryTaskDetails(scanTaskId){
			
			 window.location.href="${pageContext.request.contextPath}/cong/manual/goToqueryTaskDetails.do?scanTaskId="+scanTaskId;
			
	}
	//修改任务信息
	function goToUupdateTaskInfo(scanTaskId){
		$("#addManualScanIframe").attr("src", "${pageContext.request.contextPath}/cong/manual/goToUupdateTaskInfo.do?scanTaskId="+scanTaskId);
		$('#addManualScan').window({title:"修改手工扫描"});
		$('#addManualScan').window('open');
		$('#addManualScan').window('center');
		//$("#addManualScan").attr("title","修改手工配置");
		//window.location.href="${pageContext.request.contextPath}/cong/manual/goToUupdateTaskInfo.do?scanTaskId="+scanTaskId;
	}
	
	
		//查询
	$('#searchScanTaskId').searchbox({ 
		searcher:function(value,name){ 
		var  url='${pageContext.request.contextPath}/cong/manual/indistinctQuery.do?queryKey='+value;
		$('#dg').datagrid({ url:url});
		}	
	}); 
	
	
	//模糊查询	
	function indistinctQuery(){
		var queryKey = $("#searchScanTaskId").val();
		$.ajax({
			type:"get",
			url:"${pageContext.request.contextPath}/cong/manual/indistinctQuery.do",
			data:{queryKey:queryKey},
			async: true,
			dataType:"json",
			success: function(data) {
								$("#dg").datagrid('reload');
					             },
			error:function(jqXHR, textStatus,  errorThrown){    
		            alert(jqXHR.responseText);
		            alert(jqXHR.status);
		            alert(jqXHR.readyState);
		            alert(jqXHR.statusText);
		            alert(textStatus);
		            alert(errorThrown);
		       	}
		});
	}	 
	</script>
	
</body>
</html>