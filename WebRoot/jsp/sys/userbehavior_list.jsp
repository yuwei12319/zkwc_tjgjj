<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>用户行为日志查询</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript">
	//任务状态
   var tableTaskStatus= getmap("tableTaskStatus");
		$(function(){	
		$('#taskList').datagrid({    
    	columns:[[
					{field:'loginUser',title:'操作用户',width:80,align:'center'},
					{field:'ipAddr',title:'客户端 IP',width:100,align:'center'},
					{field:'operationTime',title:'操作时间',width:130,align:'center'}	,
					{field:'pageParentname',title:'父节点名称',width:80,align:'center'},
					{field:'pageName',title:'页面名称',width:250,align:'center',
						formatter: function(value,row,index){
        		       //return '操作'; 
        		       var taskId = row.id;
        		       var operation=row.pageName;
        		       if(row.attribute1!=""){
        		      //  operation+='<a style="cursor:pointer;" onclick=detailMessage(\''+row.id+'\')>详情</a>'
        	
        		         operation+="&nbsp;&nbsp;<a class='iconMiddle' href='javascript:;' title=\"详情\" onclick=detailMessage(\'"+row.attribute1+"\',\'"+row.attribute2+"\')>详情</a>";
        		       }
        		       return operation;
        		}
					
					},					
					{field:'operation',title:'页面行为',width:120,align:'center'},
					{field:'operationResult',title:'执行结果',width:300,align:'center'}		
	    	]],
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		//  initButton(index,row);
	    		// toggleButton(index,row)
	    		
	    	}
		});
			
		$("#search").click(function(){
			    var startOperationTime = $("#startOperationTime").val();
	    		var endOperationTime = $("#endOperationTime").val();
	   			var loginUser = $("#loginUser").val();
	   			
				if($('#startOperationTime').val().trim()==""){
					$.messager.alert('提示信息', "开始操作时间不能为空!", 'error');
					return;  
					}
				if($('#endOperationTime').val().trim()==""){
					$.messager.alert('提示信息', "结束操作时间不能为空!", 'error');
					return;  
					}
				if($('#loginUser').val().trim()==""){
					$.messager.alert('提示信息', "操作用户不能为空!", 'error');
					return;  
					}
			var url="${pageContext.request.contextPath}/sys/ublog/selectByPage.do?"+$("#myform").serialize();
			$('#taskList').datagrid({ url:url});
		});
		
		
		$("#tb").bind("keydown",function(e){
		　　// 兼容FF和IE和Opera
		　　var theEvent = e || window.event;
		　　var code = theEvent.keyCode || theEvent.which || theEvent.charCode;
		　　 if (code == 13) {
		　　//回车执行查询
		　　$("#search").click();
		
			event.keyCode=9;
		　　}
		});
		
	
	});
	//查看状态
	function detailMessage(id,tableName){
		$('#taskStatuswin').window('open');
		var url ='${pageContext.request.contextPath}/table/task/getTabTaskPageByContition.do?taskId='+id;
		if(tableName!="" ){
	     	url ='${pageContext.request.contextPath}/table/task/getTabTaskPageByContition.do?taskId='+id+"&tableName="+tableName;
		}
		$('#detailList').datagrid({
		url:url,
	    	singleSelect:false,
	    	fitColumns:true,
	    	remoteSort: true, 
	    	pagination:true,
	    	pageList: [10, 20, 50],    
    		columns:[[
					{field:'tableOwner',title:'源表所有者',width:100,align:'center'},
					{field:'tableName',title:'源表',width:120,align:'center'},
					{field:'targetTableOwner',title:'目标表所有者',width:100,align:'center'}	,
					{field:'tableName',title:'目标表',width:120,align:'center'}	,
					{field:'status',title:'任务状态',width:120,align:'center',
						formatter:function(value,row,index){
	        				//12创建临时表成功  14复制数据到临时表成功  16清空原表数据成功
	        				//以上3个状态都显示为执行中
	        				if(value == "12" || value == "14" || value == "16"){
	        					value = "3";
	        				}
	        		
	        				return tableTaskStatus.get(value);
	        				}
					}	
	    	]]
		})	
	}           
	</script>
</head>
<body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div id="taskList"  style="width:100%;height:100%;"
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
					<div style="width:width:100%" class="toolSelSe">
					<span class="toolSpan">
					
							<label for="startDate" style="width: 120px">
						    <span class="inputRequired">*</span>开始操作时间:
							</label>
							<input id="startOperationTime" name="startOperationTime" type="text" class="easyui-datebox"/>
						</span>
						
						<span class="toolSpan">
							<label for="endDate" style="width: 120px">
						<span class="inputRequired">*</span>结束操作时间:
							</label>
							<input id="endOperationTime" name="endOperationTime" type="text" class="easyui-datebox" />
						</span>
						
						<span class="toolSpan">
							<label for="eventCode" style="width: 120px">
							<span class="inputRequired">*</span>操作用户:
							</label>
							<input id="loginUser" name="loginUser" class="easyui-validatebox" type="text"
								style="width: 100px;" />
						</span>
						<span class="toolSpan">
							<label for="eventCode" style="width: 120px">
							客户端 IP:
							</label>
							<input id="ipAddr" name="ipAddr" class="easyui-validatebox" type="text"
								style="width: 100px;" />
						</span>
						<span class="toolSpan" >
							<label for="eventCode" style="width: 120px">
							父节点名称:
							</label>
							<input id="pageParentname" name="pageParentname" class="easyui-validatebox" type="text"
								style="width: 100px;" />
						</span>
						
						<span class="toolSpan">
							<label for="eventCode" style="width: 120px">
							页面名称:
							</label>
							<input id="pageName" name="pageName" class="easyui-validatebox" type="text"
								style="width: 100px;" />
						</span>
						
						<span class="toolSpan">
							<label for="eventCode" style="width: 120px">
							页面行为:
							</label>
							<input id="operation" name="operation" class="easyui-validatebox" type="text"
								style="width: 100px;" />
						</span>
							

						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton">查&nbsp;&nbsp;询</a>
						</span>
					</div>
				</form>
			</div>
		</div>
		
		<div id="taskStatuswin" class="easyui-window" style="width:650px;height:300px;overflow-x:hidden;"    
		        data-options="title:'详情',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){}"> 
		   <!-- <iframe id="taskStatusIf" style="width:700px;height:260px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>   --> 
		   <div id="detailList"  style="width:100%;height:100%;"
												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		    </div>   
		</div>
	</body>
</html>