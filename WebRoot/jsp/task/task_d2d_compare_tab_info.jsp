<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>
<html>
  <head>
  		<title>表结构差异</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
	    <%@include file="/jsp/public/dictUtil.jsp" %>
	    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
		<script type="text/javascript">
		$.ajaxSettings.async = false;
			var taskStatus= getmap("taskStatus");//脱敏任务状态
			var scanTaskStaus= getmap("scanRunStatus");//扫描任务状态
			var taskType = getmap("taskType");//任务类型
		$(function(){
			var type='${param.type}';
			$('#differenceTableInfo').datagrid({    
		    	url:'${pageContext.request.contextPath}/task/task/getDifferenceTabInfo.do?pid=-1&taskId=${param.taskId}', 
		    	singleSelect:true,
		    	fitColumns:true,
		    	//iconCls:'icon-edit',
		    	pagination:true,
		    	pageList: [10, 20, 50],
		    	columns:[[
					{field:'ck',checkbox:true},
					{field:'id','title':'id',hidden:'true'},
					{field:'sourceTableOwner','title':'源表用户',width:'8%'},
					{field:'tableName','title':'源表名',width:'11%'},
					{field:'columnName','title':'源列名',width:'8%'},
					{field:'dataType','title':'源列类型',width:'5%'},
					{field:'dataLength','title':'源列长度',width:'6%',
						formatter:function(value,row,index){
						if(value==0){
							return '';
						}else{
							return value;
						}
					}},
					{field:'targetTableOwner','title':'目标表用户',width:'8%'},
					{field:'targetTableName','title':'目标表名',width:'11%'},
					{field:'targetColumnName','title':'目标列名',width:'8%'},
					{field:'targetDataType','title':'目标列类型',width:'5%'},
					{field:'targetDataLength','title':'目标列长度',width:'6%',
						formatter:function(value,row,index){
						if(value==0){
							return '';
						}else{
							return value;
						}
					}}
				]],
				'toolbar':"#tb"
			});
			
			var taskStatusMap = getmap("taskStatus");//获取数据字典参数对应的值
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getDifferenceInfoByTaskId.do?pid=-1&taskId=${param.taskId}',
         		async: false,
         		dataType:"json",
         		success: function(data) {
         			//alert(null == data);
         				if(null == data){
         				$("#status").text('对比任务未执行！');
         				return;
         				}
         			$("#sourceCount").text(data.sourceTabTotal);
         			$("#targetCount").text(data.targetTabTotal);
         			
         			$("#status").text(taskStatusMap.get(data.status));	
         			
           		}
           	});
            
			//var url ='';//切换任务类型
		
 			//条件查询
			//$('#search').click(function(){
		//		$('#operationHistory').datagrid({url:'${pageContext.request.contextPath}/sys/operation/getTaskHistoryByContition.do?'+$("#myform").serialize()});
		//	});
		});	
		function returnLevel(){
			var type ='${param.type}'
			if(type=='task'){
				$("#ret").attr("href","../task/task_list.jsp");
			}else{
				$("#ret").attr("href","../conf/scan_conf.jsp");
			}
		}
		</script>
  </head>
  <body class="easyui-layout">
	<div class="comeBackFr"><a id="ret" href="#" onclick="returnLevel()">返回</a></div>	
	<div class="tmcpCenter" region="center" >		
			<div id="differenceTableInfo" title="表结构差异" style="height: 100%; width: 100%;" data-options="
	   												rownumbers:true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10,fitColumns:true,">
		    </div>
		     <div id="tb" style="padding:5px;height:auto">
		     源表数：<label style="color: red;" id="sourceCount"></label>   目标表数：<label style="color: red;" id="targetCount"></label> 
		     状态：<label style="color: red;" id="status"></label>
		     </div>
		    <%--	
		    <div id="tb" style="padding:5px;height:auto">
				<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
					<input class="easyui-validatebox" type="text" id="taskId" name="taskId" style="display: none;" value=<%=request.getParameter("taskId")%>>
					<input class="easyui-validatebox" type="text" id="pid" name="pid" style="display: none;" value="-1">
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
							<input name="startDate" type="text" class="easyui-datebox"/>
						</span>
						<span class="toolSpan">
							<label for="endDate">
								结束时间:
							</label>
							<input name="endDate" type="text" class="easyui-datebox" />
						</span>					
						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>					
					</div>
				</form>		    
		    </div>			
	--%></div>  
  </body>
</html>
