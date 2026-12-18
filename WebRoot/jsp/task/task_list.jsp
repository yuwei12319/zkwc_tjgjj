<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@page import="com.zhhr.entity.UsersGroup"%>
<%@page import="com.zhhr.entity.Users"%>
<%@page import="java.util.*"%>
<%
UsersGroup usersGroup = (UsersGroup) request.getSession().getAttribute("usersGroup");
Users user = (Users) request.getSession().getAttribute("user");
Map colMap = (Map) user.getTaskColMap();
String  userGroupName= usersGroup.getUserGroupName();
//System.out.println("userGroupName==:"+userGroupName);
request.setAttribute("userGroupName",userGroupName); 
request.setAttribute("colMap",colMap); 
//Map colMap = new HashMap();
//colMap.put("taskName","taskName");
//colMap.put("sourceName","sourceName");
//colMap.put("targetName","targetName");
//colMap.put("taskType","taskType");
//colMap.put("startDate","startDate");
//Map colMap = (Map)request.getAttribute("colsMap"); 
//System.out.println(colMap);
//System.out.println("colMap=:"+colMap);
%>
<html>
	<head>
	<title>任务中心</title>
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
	//	 alert(userGroupName+"1");
	 var userGroupName = "${userGroupName}"; 
	// alert(userGroupName+"3");
	$.ajaxSettings.async = false;
		$.extend($.fn.validatebox.defaults.rules, {
		description : {
			validator : function(value, param) {
				return /^[1-9]*[1-9][0-9]*$/.test(value);
			},
			message : '输入数字(正整数)'
		}
	});
	var taskStatusMap = getmap("taskStatus");//获取数据字典参数对应的值
	function addPlusTaskW(){
		
			$('#addTaskwin').window('open');
			$("#addTaskIf").attr("src","add_task.jsp");

		}
	//添加库结构迁移17-3-9
	function addMigTaskW(){	
		var task = $('#taskList').datagrid('getSelections');
		if(task==''){
			$.messager.alert('失败','请选择库到库任务','error');
			return;
		}
		if(task[0].dataBase!='ORACLE'){
			$.messager.alert('失败','请选择ORACLE数据库源 !','error');		
			return;
		}
		
		if(task[0].taskType!='DB_TO_DB'){
			$.messager.alert('失败','请选择库到库任务','error');
			return;
		}
		$('#taskMigrationwin').window('open');
		$("#taskMigrationIf").attr("src","add_migration.jsp?database="+task[0].dataBase);
	}
			
	function taskCancelW(){
		  var selectedArray = $('#taskList').datagrid('getSelections');
		  if(selectedArray.length==1){
			  	var str = selectedArray.length + '条数据将被删除,是否继续?';
	  			$.messager.confirm('提示',str,function(flag){
	  				if(flag){
			  	        var id =selectedArray[0].id;
						//  alert(id);
			       		$.ajax({
						    cache: true,
							type: "POST",
							url:"${pageContext.request.contextPath}/task/task/delTask.do?ids="+id,
							async: false,
							dataType:"json",
							success: function(data) {
								if(data.success){ 
									$('#taskList').datagrid('reload');
								}else{
									 $.messager.alert('提示', data.message , 'error'); 
								}
							 }
						});
			       	}
		       	})
					//注册监听器
					refreshListener();
		  }
		  else{
			  $.messager.alert('提示', '请选择一条记录!', 'info');
			}
		}
	function taskPrepareW() {
				  var selectedArray = $('#taskList').datagrid('getSelections');
				  if(selectedArray.length==1){
					  var id =selectedArray[0].id;
				      $.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/task/task/preTask.do?id="+id,
						async: false,
						dataType:"json",
						success: function(data) {
							if(data.success){ 
								$.messager.alert('提示', data.message , 'info'); 
							//	$('#eventList').datagrid('reload');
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
		
		
	function taskExecuteW() { 
		  var selectedArray = $('#taskList').datagrid('getSelections');
		  if(selectedArray.length==1){
		  	        var id =selectedArray[0].id;
		       		$.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/task/task/startTask.do?id="+id,
						async: false,
						dataType:"json",
						success: function(data) {
							if(data.success){ 
								$.messager.alert('提示', data.message , 'info'); 
								//$('#eventList').datagrid('reload');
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
	function taskBreakW() {
				  var selectedArray = $('#taskList').datagrid('getSelections');
				  if(selectedArray.length==1){
				  	  var id =selectedArray[0].id;
				      $.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/task/task/pauseTask.do?id="+id,
						async: false,
						dataType:"json",
						success: function(data) {
							if(data.success){ 
								$.messager.alert('提示', data.message , 'info'); 
								//$('#eventList').datagrid('reload');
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
	function taskOffW(){
				  var selectedArray = $('#taskList').datagrid('getSelections');
				  if(selectedArray.length==1){
					  var id =selectedArray[0].id;
				      $.ajax({
					    cache: true,
						type: "POST",
						//url:"${pageContext.request.contextPath}/task/task/stopTask.do?id="+id,
                        url:"${pageContext.request.contextPath}/task/task/stopTask2.do?id="+id,
						async: false,
						dataType:"json",
						success: function(data) {
							if(data.success){ 
								$.messager.alert('提示', data.message , 'info'); 
								//$('#eventList').datagrid('reload');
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
	function taskStarW() {
				  var selectedArray = $('#taskList').datagrid('getSelections');
				  if(selectedArray.length==1){
					  var id =selectedArray[0].id;
				      $.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/task/task/restartTask.do?id="+id,
						async: false,
						dataType:"json",
						success: function(data) {
							if(data.success){ 
								$.messager.alert('提示', data.message , 'info'); 
							//	$('#eventList').datagrid('reload');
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
	/*
	 * zxs add 2017-05-15 添加 重新执行脱敏任务提示
	 */
	function promptInformation(){
		$.messager.confirm('提示',"重新执行不保留上一次的任务记录跟数据,确认是否继续执行? ",function(flag){
				if(flag){
					taskStarW();
				}else{
					return;
				}
			});
	}
	
	function submitForm(){
		$('#importMask').form('submit',{ 
	            url:"${pageContext.request.contextPath}/task/task/uploadFile.do?_t="+new Date().getTime(), 
				onSubmit: function(){
			        var isValid = $(this).form('validate');
					if (!isValid){
						$.messager.progress('close');
					}
					return isValid;	            
				},    
				success:function(data){
			        var json = $.parseJSON(data);
               		if(json.success){
               			//导入成功，提示成功
	            		$.messager.alert('提示信息',json.message,'info');
	            		$('#taskList').datagrid('reload');
						$('#importDesWin').window('close');
					}
					else{
					     $.messager.alert('失败', json.message, 'error');
					}
				}    
		 });
	}
	
	function onloading(){  
	     $("<div class=\"datagrid-mask\"></div>").css({display:"block",width:"100%",height:$(window).height()}).appendTo("body");   
	     $("<div class=\"datagrid-mask-msg\"></div>").html("正在处理，请稍候。。。").appendTo("body").css({display:"block",left:($(document.body).outerWidth(true) - 190) / 2,top:($(window).height() - 45) / 2});   
	}  
	
	function removeload(){  
	    $(".datagrid-mask").remove();  
	    $(".datagrid-mask-msg").remove();  
	}	
	
	//170622选择字段显示start
	function optionalField(){
			$("#editModule").empty(); 
			var positionMod=$(".tmcpCenter").width();
			var VariableWidth=$(".datagrid-view2 .datagrid-htable").width();
			var standWidth=positionMod-260;
			if(VariableWidth<standWidth){
				$("#editModuleWrap").css("left",VariableWidth+60);
			}else{
				$("#editModuleWrap").css("left",positionMod-210);
			}
			var grid=$("#taskList");
			var fields=$("#taskList").datagrid('getColumnFields');
			var tmenu=$("#editModule");
			for (var i = 0; i < fields.length; i++) {  
               var fildOption = grid.datagrid('getColumnOption', fields[i]);  
               if (!fildOption.hidden) { 
                   $('<input class="moduleSelection" type="checkbox" checked=checked /><div class="moduleText" field="' + fields[i] + '">'+fildOption.title+'</div>')  
                           .appendTo(tmenu);  
               }else if(fildOption.hidden&&!fildOption.nocheck){ //设置nochenck属性来判断
                   $('<input class="moduleSelection"  type="checkbox"/><div class="moduleText"  field="' + fields[i] + '">'+fildOption.title+'</div>')  
                           .appendTo(tmenu);  
               }  
	        };
			$("#editModuleWrap").show();
			$("body").find("#confirmModule").click(function(){  	
			
			var  colums = "";
			
				$("#editModule input:checked").each(function(){
					var checkField=$(this).next().attr("field");
			 		$("#taskList").datagrid('showColumn', checkField);
			 		colums = colums+";"+checkField;
			 		
				})
				
				
				
					$.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/task/task/saveColumPersion.do?ColumPersions="+colums+"&type=TASK",
						async: false,
						dataType:"json",
						success: function(data) {
							if(data.success){ 
								$.messager.alert('提示', data.message , 'info'); 
								//$('#eventList').datagrid('reload');
								//delayRefresh();
							}else{
								 $.messager.alert('提示', data.message , 'error'); 
							}
						 }
					});
				
				
				
				
				var unCheckedBoxs = $("#editModule input").not("input:checked");  
				unCheckedBoxs.each(function(){
					var checkField=$(this).next().attr("field");
					$("#taskList").datagrid('hideColumn', checkField);
				})
				$("#editModule").empty();
				$("#editModuleWrap").hide();
			});
			$("#CancelModule").click(function(){
				$("#editModuleWrap").hide();
			})
		}
		
	function exportCsv(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length==1){
			$('#exportSelect').window('close');
			$('#inorout').window('close');
			var taskId =selectedArray[0].id;
			var url="${pageContext.request.contextPath}/task/task/exportCsv.do?taskId="+taskId;
			reload();
			window.location.href = url;
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
	function exportExcel(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length==1){
			$('#exportSelect').window('close');
			$('#inorout').window('close');
			var taskId =selectedArray[0].id;
			var url="${pageContext.request.contextPath}/task/task/exportExcel.do?taskId="+taskId;
			reload();
			window.location.href = url;
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
	//170622选择字段显示end
	$(function(){	
		$('#taskList').datagrid({    
    	url:'${pageContext.request.contextPath}/task/task/getTaskPage.do', 
    	remoteSort: true, 
    	onSortColumn:alertColumn,
    	columns:[[
			 {field:'ck','title':'复选框',hidden:<c:if test="${not empty colMap['ck']}">''</c:if><c:if test="${null eq colMap['ck']}">'true'</c:if>,checkbox:true },
			{field:'id','title':'ID',hidden:<c:if test="${not empty colMap['id']}">''</c:if><c:if test="${null eq colMap['id']}">'true'</c:if>,nocheck:true},
			
			{field:'sourceType','title':'sourceType',hidden:'true',nocheck:true},
			{field:'targetType','title':'targetType',hidden:'true',nocheck:true},
			
			{field:'attribute9','title':'attribute9',hidden:<c:if test="${not empty colMap['attribute9']}">''</c:if><c:if test="${null eq colMap['attribute9']}">'true'</c:if>,nocheck:true},
			{field:'taskNo','title':'taskNo',hidden:<c:if test="${not empty colMap['taskNo']}">''</c:if><c:if test="${null eq colMap['taskNo']}">'true'</c:if>,nocheck:true},
			{field:'creationDate','title':'creationDate',hidden:<c:if test="${not empty colMap['creationDate']}">''</c:if><c:if test="${null eq colMap['creationDate']}">'true'</c:if>,nocheck:true},
			{field:'executeType','title':'executeType',hidden:<c:if test="${not empty colMap['executeType']}">''</c:if><c:if test="${null eq colMap['executeType']}">'true'</c:if>,nocheck:true},
			{field:'threadCount','title':'threadCount',hidden:<c:if test="${not empty colMap['threadCount']}">''</c:if><c:if test="${null eq colMap['threadCount']}">'true'</c:if>,nocheck:true},
			{field:'executeWay','title':'executeWay',hidden:<c:if test="${not empty colMap['executeWay']}">''</c:if><c:if test="${null eq colMap['executeWay']}">'true'</c:if>,nocheck:true},
			{field:'truncatetgtdata','title':'truncatetgtdata',hidden:<c:if test="${not empty colMap['truncatetgtdata']}">''</c:if><c:if test="${null eq colMap['truncatetgtdata']}">'true'</c:if>,nocheck:true},
			{field:'rebuildTarget','title':'rebuildTarget',hidden:<c:if test="${not empty colMap['rebuildTarget']}">''</c:if><c:if test="${null eq colMap['rebuildTarget']}">'true'</c:if>,nocheck:true},
			{field:'isSysCount','title':'isSysCount',hidden:<c:if test="${not empty colMap['isSysCount']}">''</c:if><c:if test="${null eq colMap['isSysCount']}">'true'</c:if>,nocheck:true},
			{field:'skipDirtyData','title':'skipDirtyData',hidden:<c:if test="${not empty colMap['skipDirtyData']}">''</c:if><c:if test="${null eq colMap['skipDirtyData']}">'true'</c:if>,nocheck:true},
			{field:'skipTmptab','title':'skipTmptab',hidden:<c:if test="${not empty colMap['skipTmptab']}">''</c:if><c:if test="${null eq colMap['skipTmptab']}">'true'</c:if>,nocheck:true},
			{field:'dropTmp','title':'dropTmp',hidden:<c:if test="${not empty colMap['dropTmp']}">''</c:if><c:if test="${null eq colMap['dropTmp']}">'true'</c:if>,nocheck:true},
			{field:'tgtTmpTableSpace','title':'tgtTmpTableSpace',hidden:<c:if test="${not empty colMap['tgtTmpTableSpace']}">''</c:if><c:if test="${null eq colMap['tgtTmpTableSpace']}">'true'</c:if>,nocheck:true},
			{field:'description','title':'description',hidden:<c:if test="${not empty colMap['description']}">''</c:if><c:if test="${null eq colMap['description']}">'true'</c:if>,nocheck:true},
        	{field:'taskName',title:'任务名称',width:'10%',sortable:true,hidden:<c:if test="${not empty colMap['taskName']}">''</c:if><c:if test="${null eq colMap['taskName']}">'true'</c:if>,formatter:function(value,row,index){
					if(row.taskType=='DB_STRUCTRUE_MIGRATE'){
						return value;						
					}else if(row.taskType=='AS400LOCAL'){
						return '<a class="taskLink" href="./as400_results_scan.jsp?' +
        					'taskId='+row.id+'">'+value+'</a>'; 
					}else{return '<a class="taskLink" href="./task_tables.jsp?' +
        				'taskId='+row.id+'&taskType='+row.taskType+'&dataBase='+row.dataBase+'">'+value+'</a>' }}},
        	{field:'dataBase',title:'dataBase',width:'11%',hidden:<c:if test="${not empty colMap['dataBase']}">''</c:if><c:if test="${null eq colMap['dataBase']}">'true'</c:if>},
        	{field:'sourceId',title:'脱敏源',hidden:<c:if test="${not empty colMap['sourceId']}">''</c:if><c:if test="${null eq colMap['sourceId']}">'true'</c:if>,width:'15%',nocheck:true},  
			{field:'sourceName',title:'脱敏源',width:'15%',hidden:<c:if test="${not empty colMap['sourceName']}">''</c:if><c:if test="${null eq colMap['sourceName']}">'true'</c:if>,sortable:true}, 
			{field:'targetId',title:'脱敏目标',hidden:<c:if test="${not empty colMap['targetId']}">''</c:if><c:if test="${null eq colMap['targetId']}">'true'</c:if>,width:'12%'},  
        	{field:'targetName',title:'目标 ',width:'13%',hidden:<c:if test="${not empty colMap['targetName']}">''</c:if><c:if test="${null eq colMap['targetName']}">'true'</c:if>,sortable:true},
        	{field:'executeCondition',title:'服务器',width:'13%',hidden:<c:if test="${not empty colMap['executeCondition']}">''</c:if><c:if test="${null eq colMap['executeCondition']}">'true'</c:if>,sortable:true,align:'center'},
        	{field:'startDate',title:'开始时间',width:'13%',hidden:<c:if test="${not empty colMap['startDate']}">''</c:if><c:if test="${null eq colMap['startDate']}">'true'</c:if>,sortable:true,align:'center'},
        	{field:'endDate',title:'结束时间',width:'13%',hidden:<c:if test="${not empty colMap['endDate']}">''</c:if><c:if test="${null eq colMap['endDate']}">'true'</c:if>,sortable:true,align:'center'},
        	//{field:'nextTimeExecuteDate',title:'下次执行时间',width:'9%'},
        	{field:'timeDiffent',title:'执行时长',width:'7%',hidden:<c:if test="${not empty colMap['timeDiffent']}">''</c:if><c:if test="${null eq colMap['timeDiffent']}">'true'</c:if>,sortable:true,align:'center',formatter:function(value,row,index){return timeformation(value)}},
        	{field:'status',title:'任务状态',width:'7%',hidden:<c:if test="${not empty colMap['status']}">''</c:if><c:if test="${null eq colMap['status']}">'true'</c:if>,formatter:function(value,row,index)
        		{return '<a style="cursor:pointer;" onclick=lookStatus(\''+row.id+'\')>'+taskStatusMap.get(value)+'</a>';},sortable:true,sorter:strSort},
        	{field:'shenheStatus',title:'审批状态',width:'9%',hidden:<c:if test="${not empty colMap['shenheStatus']}">''</c:if><c:if test="${null eq colMap['shenheStatus']}">'true'</c:if>,sortable:true,align:'center',formatter:function(v,row){
        		if(v=='已申请') return '<span style="color:#e67e22;">待审批人审批</span>';
        		if(v=='通过') return '<span style="color:#27ae60;">审批通过·可执行</span>';
        		if(v=='不通过') return '<span style="color:#c0392b;">审批驳回</span>';
        		return v || '';
        	}},
        	
        	{field:'taskType',title:'类型',width:'7%',hidden:<c:if test="${not empty colMap['taskType']}">''</c:if><c:if test="${null eq colMap['taskType']}">'true'</c:if>,sortable:true,formatter:function(value,row,index){
        			if(value=='DB_STRUCTRUE_MIGRATE'){
        				return '库结构迁移'
        			}
        			return taskTypeMap.get(value);
        	}},
        	{field:'id2',title:'操作',width:'18%',hidden:<c:if test="${not empty colMap['id2']}">''</c:if><c:if test="${null eq colMap['id2']}">'true'</c:if>,align:'center',
        		formatter: function(value,row,index){
        		       //return '操作'; 
        		       var taskId = row.id;
        		       var shenheStatus = row.shenheStatus;
        		        var sourceType = row.sourceType;
        		        var targetType = row.targetType;
        		     //   alert("S=:"+sourceType+"|T=:"+targetType);
		       // 二次审批：审批人(审核组/超管)与操作用户(操作组)按阶段审批；审计员只读监督
		       if(isAuditorGroup() || isSuperGroup()){
		        var operation ="<a style='cursor:pointer;' onclick=auditFlowDo(\'"+row.id+"\',2)>不通过</a>&nbsp;&nbsp;";
 						operation+="<a style='cursor:pointer;' onclick=auditFlowDo(\'"+row.id+"\',1)>通过</a>&nbsp;&nbsp;";
        		           operation+="<a class='iconMiddle' href='javascript:;' title=\"修改\" onclick=modTask(\'"+row.taskType+"\',\'"+row.dataBase+"\')><img src='${pageContext.request.contextPath}/themes/icons/pencil.png' /></a>&nbsp;&nbsp;";
        		      		 operation+='<a href="${pageContext.request.contextPath}/jsp/sys/operation_history.jsp?taskId='+taskId+'&type=task">历史记录</a>&nbsp;&nbsp;'
        		       }else if(isOperatorGroup()){
		        var operation ="<a style='cursor:pointer;' onclick=auditFlowDo(\'"+row.id+"\',4)>驳回</a>&nbsp;&nbsp;";
 						operation+="<a style='cursor:pointer;' onclick=auditFlowDo(\'"+row.id+"\',3)>审批通过</a>&nbsp;&nbsp;";
        		      		 operation+='<a href="${pageContext.request.contextPath}/jsp/sys/operation_history.jsp?taskId='+taskId+'&type=task">历史记录</a>&nbsp;&nbsp;'
        		       }else{
        		      var operation="";
        		      if(!isWatchGroup()){
        		          operation="<a class='iconMiddle' href='javascript:;' title=\"修改\" onclick=modTask(\'"+row.taskType+"\',\'"+row.dataBase+"\')><img src='${pageContext.request.contextPath}/themes/icons/pencil.png' /></a>";
        		      }
        		       operation+='<a href="${pageContext.request.contextPath}/jsp/sys/operation_history.jsp?taskId='+taskId+'&type=task">历史记录</a>'
        		       }
        		// operation+='&nbsp;&nbsp;&nbsp;&nbsp;<a  target="_blank" href="${pageContext.request.contextPath}/logs/TASK_'+taskId+'.log" >下载日志</a>';
        		
        		  if(
        			 (sourceType == 'DB2' && targetType == 'DB2') 
        		  || (sourceType == 'ORACLE' && targetType == 'ORACLE')
        		  || (sourceType == 'MYSQL' && targetType == 'MYSQL')
        		  || (sourceType == 'SQLSERVER' && targetType == 'SQLSERVER')
        		  || (sourceType == 'DB2DPF' && targetType == 'DB2DPF')
        		  || (sourceType == 'POSTGRESQL' && targetType == 'POSTGRESQL')
        		  || (sourceType == 'GREENPLUM' && targetType == 'GREENPLUM')
        				  ){
        		 operation+='&nbsp;&nbsp;&nbsp;&nbsp;<a href="${pageContext.request.contextPath}/jsp/task/task_d2d_compare_tab_info.jsp?taskId='+taskId+'&type=task" >对比结果</a>';
        		  }
        		         		 
        		// operation+='&nbsp;&nbsp;&nbsp;&nbsp;<a href="${pageContext.request.contextPath}/moban/complexEncrypt.xls" >下载日志</a>';
        		       return operation;
        		}
        	},
        	{field:'pretreatmentLock',title:'预处理锁',hidden:<c:if test="${not empty colMap['pretreatmentLock']}">''</c:if><c:if test="${null eq colMap['pretreatmentLock']}">'true'</c:if>,width:'7%'},
        	{field:'taskerrorinfo',title:'错误信息',hidden:<c:if test="${not empty colMap['taskerrorinfo']}">''</c:if><c:if test="${null eq colMap['taskerrorinfo']}">'true'</c:if>,formatter:taskerrorinfo,width:60,align:'center'}
	    	]],
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		initButton(index,row);
	    		toggleButton(index,row)
	    		
	    	},
	    	onLoadSuccess:function(){
	    		//170622选择字段显示
				$(".datagrid-view2 .datagrid-header-inner").append('<div id="moduleBtn" onclick="optionalField()"><img src="${pageContext.request.contextPath}/themes/icons/dropdown.png"/></div>')
	    	}
		});

		//加载状态
		$.ajax({
			
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskStatus',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--全部--'});
	        	$('#status').combobox('loadData',data);
	        }
		});
			
			
		//加载类型
		$.ajax({
			
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskType',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--全部--'});
	        	$('#taskType').combobox('loadData',data);
	        }
		});
			
		$("#search").click(function(){
			var url="${pageContext.request.contextPath}/task/task/getTaskPage.do?"+$("#myform").serialize();
			$('#taskList').datagrid({ url:url});
		});
       tuominApplyShenHe();
       
       
       $("#tb").bind("keydown",function(e){
			　　// 兼容FF和IE和Opera
			　　var theEvent = e || window.event;
			　　var code = theEvent.keyCode || theEvent.which || theEvent.charCode;
			　　 if (code == 13) {
			　　//回车执行查询
			　　$("#search").click();
			　　}
			});
       
});
	function modTask(taskType,database){
		if(taskType!='DB_STRUCTRUE_MIGRATE'){
			$("#modTaskIf").height('1200px');
			$('#modTaskwin').window('open');
			$("#modTaskIf").attr("src","mod_task.jsp");
		}else{
			$("#modTaskIf").height('1000px');
			$('#modTaskwin').window('open');
			$("#modTaskIf").attr("src","mod_migration.jsp?database="+database);
		}
	}
	
	//秒转时间
	function timeformation(value){
		if(value==''){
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

	//查看状态
	function lookStatus(taskId){
		//alert(taskId);
		$('#taskStatuswin').window('open');
		$("#taskStatusIf").attr("src","task_status.jsp?taskId="+taskId);
	}
	function reload(){
		$('#taskList').datagrid('reload');
		initButton('','');
	}
	
	
	function initButton(index,row){
		$("#pause").linkbutton("enable");
		$("#cease").linkbutton("enable");
		$("#resetRun").linkbutton("enable");
		$("#run").linkbutton("enable");
		$("#prement").linkbutton("enable");
		$("#delTask").linkbutton("enable");
		$("#maskway").linkbutton("enable");
	}
	//任务状态按钮处理
	function toggleButton(index,row){
	//	if(row.dataBase=='AS400'){
	//		$("#pause").linkbutton("disable");
	//		$("#cease").linkbutton("disable");
	//		$("#resetRun").linkbutton("disable");
	//		$("#run").linkbutton("disable");
	//		$("#prement").linkbutton("disable");
	//	}
		if(row.taskType=='DB_STRUCTRUE_MIGRATE'){
			$("#prement").linkbutton("disable");//库结构迁移禁用预处理按钮
		}
		if(row.taskType=='DB_STRUCTRUE_MIGRATE'){
			$("#prement").linkbutton("disable");//库结构迁移禁用预处理按钮
		}
		if(row.status=='0'){//初始化
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
		}
		if(row.status=='1'){//预处理中
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
			$("#run").linkbutton("disable");
			$("#prement").linkbutton("disable");
			$("#delTask").linkbutton("disable");
			$("#maskway").linkbutton("disable");			
		}
		if(row.status=='2'){//预处理完成
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
		}
		if(row.status=='3'){//执行中
			$("#run").linkbutton("disable");
			$("#delTask").linkbutton("disable");
			$("#prement").linkbutton("disable");
			$("#maskway").linkbutton("disable");
			
		}
		if(row.status=='4'){//成功
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#run").linkbutton("disable");		
		}
		if(row.status=='6'){//暂停
			$("#pause").linkbutton("disable");
			$("#prement").linkbutton("disable");
			$("#delTask").linkbutton("disable");
			$("#maskway").linkbutton("disable");
		}
		if(row.status=='7'){//停止
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
		}		
		if(row.status=='9'){//完成有失败
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
		}
		if(row.status=='10'){//预处理失败
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
			$("#run").linkbutton("disable");
		}		
	}		
	//17-5-17  脱敏方式
	function openMaskway() {
			var selectedArray = $('#taskList').datagrid('getSelections');
			if(selectedArray.length==1){
					//var id =selectedArray[0].id;
					var db=selectedArray[0].dataBase;
			       var status=selectedArray[0].status;
			     //  alert(status)
			       if(status==3){
			          alert("正在'执行中'\r\n禁改脱敏方式")
			          return;
			       }
					$.ajax({
						  async: false,
						  url:"${pageContext.request.contextPath}/sys/dict/getModeByDatabaseName.do?dataBaseName="+db,
						  type:'post',
						  dataType:'json',
						  success:function(data){
						  data.unshift({code:'',value:'--请选择--'});
						  console.log(data);
								$('#beforemaskWaySelect').combobox('loadData',data)
				                $('#aftermaskWaySelect').combobox('loadData',data);	
						  }	  
					  });
				    $("#updateMaskWayDiveForm").form('reset');
					$('#parent_submit_mode').val('add');			
					$('#updateMaskWayDive').window({ inline:false, title:'修改脱敏方式'});
					$("#updateMaskWayDive").css("visibility","visible"); 
					$('#updateMaskWayDive').show();
					$("#updateMaskWayDive").window("open");
					$("#updateMaskWayDive").window('center');
					$('#beforemaskWaySelect').combobox('loadData',data)
				    $('#aftermaskWaySelect').combobox('loadData',data);	
				  }
				  else{
							$.messager.alert('提示', '请选择一条记录!', 'info');
				 }
		}
		//17-7-17  脱敏方式
		function updateMaskWay(){
			var selectedArray = $('#taskList').datagrid('getSelections');
			var taskId =selectedArray[0].id;
			var beforemaskWayCode=$('#beforemaskWaySelect').combobox('getValue');
			var aftermaskWayCode=$('#aftermaskWaySelect').combobox('getValue');			
			//alert(taskId)
			//alert("修改前"+beforemaskWayCode)
			//alert("修改后"+aftermaskWayCode)		
			$.ajax({
						  async: false,
						  url:"${pageContext.request.contextPath}/table/task/updateMaskWayByTaskId.do?beforemaskWay="+beforemaskWayCode+"&taskId="+taskId+"&aftermaskWay="+aftermaskWayCode,
						  type:'get',
						  dataType:'json',
						  success:function(data){
							$.messager.alert('提示', data.message, 'info'); 
							
						  }				  
					  });
		    $("#updateMaskWayDive").window("close");
	}
	  //17-5-23 qsf  页面排序 
     function alertColumn(sort,order){ 
     //  alert(sort+'-'+order);  
        $("#taskList").datagrid("reload");
     } 
     function strSort(a, b){
        	var a1=parseInt(a);
        	var b1=parseInt(b);
        	if(a1>0&&b1>0){return a1>b1?1:-1;}
        	return (a + '').localeCompare(b + '')>0?1:-1;
        	}
     function numberSort(a,b){ 
             if(a==""){a=0;if(b==0){return -1; }}
             if(b==""){b=0;if(a==0){return 1;}}
             var number1 = parseFloat(a);  
             var number2 = parseFloat(b);       
             return (number1 > number2 ? 1 : -1);    
            }  
     function timeSort(a,b){  
				a = a.split('/');  b = b.split('/');  
				if (a[2] == b[2]){  
					if (a[0] == b[0]){  return (a[1]>b[1]?1:-1);  } else {  return (a[0]>b[0]?1:-1);  
					}  
				} else {  return (a[2]>b[2]?1:-1);  
				}  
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
	//170607--脱敏任务错误信息
	function taskerrorinfo(value, row, index) {  
		    return '<a title="查看" href="${pageContext.request.contextPath}/jsp/task/task_list_errorinfo.jsp?taskId='+row.id+'" class="operate-icon icon-view"></a>';  
		}
	//170713--任务分组 
	function splitTask() {
			var selectedArray = $('#taskList').datagrid('getSelections');
			if(selectedArray.length==1){
					$('#splitcombin').window('close');
				    $("#myTaskForm").form('reset');
					$('#parent_submit_mode').val('add');
					$('#myTask').window({ inline:false, title:'任务分组'});
					$("#myTask").css("visibility","visible"); 
					$('#myTask').show();
					$("#myTask").window("open");
					$("#myTask").window('center');
				  }
				  else{
							$.messager.alert('提示', '请选择一条记录!', 'info');
				 }
		}
	//170713--分组确认
	function savesplitTask(){		
		     var para=document.getElementById("splitdataid").value;
		     if(!/^[1-9]*[1-9][0-9]*$/.test(para)){
		       return;
		     }		   
			var selectedArray = $('#taskList').datagrid('getSelections');
			var taskId =selectedArray[0].id;
			$.ajax({
						  async: false,
						  url:'${pageContext.request.contextPath}/parameterplugin/getSubTaskPage.do?para='+para+"&taskId="+taskId, 
						  type:'post',
						  dataType:'json',
						  success:function(data){
							$.messager.alert('提示', data.message, 'info'); 
							$('#taskList').datagrid('reload');
						  }				  
					  });
		    $("#myTask").window("close");
	}	
	function combinTask() {
			var selectedArray = $('#taskList').datagrid('getSelections');
			//alert(JSON.stringify(selectedArray));
			if(selectedArray.length==1){
					$('#splitcombin').window('close');
					var id =selectedArray[0].id;
					//alert(id)
						$.ajax({
						  async: false,
						  url:'${pageContext.request.contextPath}/parameterplugin/getCombinTaskPageBysubsetid.do?taskId='+id, 
						  type:'post',
						  dataType:'json',
						  success:function(data){
							$.messager.alert('提示', data.message, 'info'); 
							$('#taskList').datagrid('reload');
						  }				  
					  });
				  }
				  else{
							$.messager.alert('提示', '请选择一条记录!', 'info');
				 }
		}
	
		
	//导入脱敏信息7-26
	function importDesenInfor(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length==1){
			$('#inorout').window('close');
			var id =selectedArray[0].id;
			var count = selectedArray[0].attribute9;
			$('#importMask').form('reset');
			$('#task_id').val(id);
			if(count){
				$('#no').attr('checked','checked');
				$('#upload').hide();
				$('#getNum').show();
				$('#count').val(count);
			}else{
				$('#yes').attr('checked','checked');
				$('#upload').show();
				$('#getNum').hide();
			}
			$('#importDesWin').window({    
			    width:400,    
			    height:200,
			    title:'导入脱敏信息',
			    inline:true,
			    constrain:true,
			    shadow:true,    
			    modal:true,
			    minimizable:false,
			    maximizable:false,
			    collapsible:false  
			});  
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}

	//导出数据校验模版
	function exportDT(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length==1){
			var taskType = selectedArray[0].taskType;
			if(taskType != "DB_TO_DB"){
				$.messager.alert('提示', '请选择库到库任务!', 'info');
				return;
			}
			$("#exportFormTaskID").val(selectedArray[0].id);
			$("#exportForm").submit();
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
	
	//弹出(导入/导出)提示框
	function inorout(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length==1){
			$('#inorout').window({    
				    width:200,    
				   // height:160,
				    left:540,
				    top:150,
				    title:'脱敏信息导入/导出',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    collapsible:false  
			});
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
	function exportSelect(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length==1){
			$('#exportSelect').window({    
				    width:200,    
				   // height:160,
				    left:540,
				    top:150,
				    title:'脱敏信息导出',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    collapsible:false  
			});
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
	//任务拆分合并提示框
	function splitcombin(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length==1){
			$('#splitcombin').window({    
				    width:200,    
				    //height:200,
				    left:460,
				    top:150,
				    title:'任务拆分/合并',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    collapsible:false  
			});
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
		//180625 脱敏申请
function tuominApplay(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		if(selectedArray.length==1){
		var id =selectedArray[0].id;
		//状态---预处理完成  代码2
		var url="${pageContext.request.contextPath}/task/task/tuominApplay.do?taskId="+id;
		$.post(url,function(data){
			if(data.success){ 
					//status = 2 
					$('#tuominApplay').window({    
				    width:220,    
				    height:300,
				    left:460,
				    top:150,
				    title:'审核用户组',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    collapsible:false  
			});
				}else{			
					 $.messager.alert('提示', data.message , 'error'); 
				}
		},"json");
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
		function shenheSubmit(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		var taskId =selectedArray[0].id;
		var treeText = $('#treeSource').tree('getSelected');
		//alert(treeText);
		//alert(treeText.id);
		//alert(taskId);
		if(treeText==null||treeText.id==1){
		    $.messager.alert('失败', '请选择一位审核员', 'error');
		    return;
		}
		//var url="${pageContext.request.contextPath}/task/task/submitApplay.do?taskId="+taskId+"&applayId="+treeText.id;
		
		var url="${pageContext.request.contextPath}/desensitize/task/doStatusAdd.do?taskId="+taskId+"&applayId="+treeText.id;
		
		
		$.post(url,function(data){
		   if(data.success){
	            		$.messager.alert('提示信息',data.message,'info');
					}else{
					     $.messager.alert('失败', data.message, 'error');
					}
		},"json");
		$('#tuominApplay').window('close');
        reload();
	}
	function tuominApplyShenHe(){
	    $('#treeSource').tree({    
			url:'${pageContext.request.contextPath}/task/task/getShenheUser.do?_t='+new Date().getTime(),
		    animate:true
		});
	};
	// ===== 二次审批流程 =====
	// 角色判断
	function isAuditorGroup(){ return userGroupName && userGroupName.indexOf('审核') >= 0; }
	function isOperatorGroup(){ return userGroupName && userGroupName.indexOf('操作') >= 0; }
	function isSuperGroup(){ return userGroupName && userGroupName.indexOf('超级用户') >= 0; }
	function isWatchGroup(){ return userGroupName == '审计员'; }
	// 审批操作:action 1=审批人通过 2=审批人驳回 3=操作用户通过 4=操作用户驳回
	function auditFlowDo(taskId, action){
		var doIt = function(remark){
			$.ajax({
			  type:'POST',
			  async:false,
			  dataType:'json',
			  data:{taskId:taskId, action:action, remark:remark || ''},
			  url:'${pageContext.request.contextPath}/desensitize/task/auditFlow.do',
			  success:function(data){
				$.messager.alert('提示', data.message, data.success ? 'info' : 'warning');
				$('#taskList').datagrid('reload');
			  }
			});
		};
		if(action == 2 || action == 4){
			$.messager.prompt('驳回申请','请输入驳回备注信息：',function(remark){
				if(remark == null) return;
				if(!$.trim(remark)){ $.messager.alert('提示','驳回必须填写备注信息。','warning'); return; }
				doIt(remark);
			});
		} else {
			$.messager.confirm('提示','确认审批通过？',function(f){ if(f) doIt(''); });
		}
	}
	//审批，通过、不通过
	function auditStatusEdit(id,status) {
						$.ajax({
						  async: false,
						  url:'${pageContext.request.contextPath}/desensitize/task/doStatusEdit.do?id='+id+'&status='+status, 
						  type:'post',
						  dataType:'json',
						  success:function(data){
							$.messager.alert('提示', data.message, 'info'); 
							$('#taskList').datagrid('reload');
						  }				  
					  });
		}	
	
	//对比表结构
		function compareTabStructure(){
		  var selectedArray = $('#taskList').datagrid('getSelections');
		  var id =selectedArray[0].id;
			  	       $.ajax({
						  async: false,
						  url:"${pageContext.request.contextPath}/task/task/compareTabStructure.do?id="+id,
						  type:'post',
						  dataType:'json',
						  success:function(data){
							$.messager.alert('提示', data.message, 'info'); 
							$('#taskList').datagrid('reload');
						  }				  
					  });
					//注册监听器
				//	refreshListener();
		}
</script>	
<style>
	#tb input[name="uploadfile"]{width:210px!important;cursor:pointer;position:relative;z-index:-1;}
	#tb .wrapFile{display:inline-block;top:7px;height:26px!important;top:10px;}
</style>
</head>
<body class="easyui-layout">
		<div id="taskItemBar" class="tmcpCenter" data-options="region:'center'" >
			<div id="editModuleWrap">
				<div id="editModule"></div>
				<div class="submitButton">
					<span id="confirmModule" class="easyui-linkbutton">确定</span>
					<span id="CancelModule" class="easyui-linkbutton">取消</span>
				</div>
			</div>
			<div id="taskList" style="width:100%;height:100%;"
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
							<label id="sourceCom">
								<select id="sOrt" class="easyui-combobox" name="sOrt" panelHeight="70px" style="width:70px;">  
								    <option value="source">源</option>
								    <option value="target">目标</option>   
								</select> 
							</label>
							<input id="sOrtName" name="sOrtName" style="width:70px;"/>	
						</span>
						<span class="toolSpan">
							<label for="status">
								状态:
							</label>	
								<input  class="easyui-combobox" name="status" id="status"
								 style="width: 200px;" data-options="valueField:'code',textField:'value'" />						
						</span>	
						<span class="toolSpan">
							<label for="status">
								类型:
							</label>	
								<input  class="easyui-combobox" name="taskType" id="taskType"
								 style="width: 200px;" data-options="valueField:'code',textField:'value',panelHeight:'auto'"></input>						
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
							<a id="search" class="easyui-linkbutton">查&nbsp;&nbsp;询</a>
						</span>
					</div>
					<c:if test="${userGroupName !='审核用户' && userGroupName!='脱敏复核组'}">
					<div class="tbIcon" style="margin-bottom:5px;position:absolute;bottom:4px;right:20px;">
						<a href="javascript:void(0);" title="执行" id="run" class="easyui-linkbutton" iconCls="icon-play" plain="true"  onclick="taskExecuteW()"></a>
						<!-- <a href="javascript:void(0);" title="暂停" id="pause" class="easyui-linkbutton" iconCls="icon-break" plain="true"  onclick="taskBreakW()"></a> -->
						<a href="javascript:void(0);" title="停止" id="cease" class="easyui-linkbutton" iconCls="icon-off" plain="true"  onclick="taskOffW()"></a>
						<a href="javascript:void(0);" title="重新执行" id="resetRun" class="easyui-linkbutton" iconCls="icon-run" plain="true"  onclick="promptInformation()"></a>
					</div>
					</c:if>
				</form>
				<c:if test="${userGroupName !='审核用户' && userGroupName!='脱敏复核组'}">
				<div id="scanFloatwf" class="clearfix crowdButton">
					<a href="javascript:void(0);" id="createTask" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addPlusTaskW()">创建任务</a>
					<a href="javascript:void(0);" id="delTask" class="easyui-linkbutton" iconCls="icon-cancel" plain="true"  onclick="taskCancelW()">删除任务</a>
					<a href="javascript:void(0);" id="prement" class="easyui-linkbutton" iconCls="icon-redo" plain="true"  onclick="taskPrepareW()">预处理</a>
					<a href="javascript:void(0);"  class="easyui-linkbutton" iconCls="icon-reload" plain="true" onclick="reload()">刷新</a>
					<!-- 
					<a href="javascript:void(0);"  class="easyui-linkbutton" iconCls="icon-move" plain="true" onclick="addMigTaskW()">库结构迁移</a> 
				    <a href="javascript:void(0);" id="maskway" class="easyui-linkbutton" iconCls="icon-pencilall" plain="true"  onclick="openMaskway()">修改脱敏方式</a>
					<a href="javascript:void(0);" id="updateTask" class="easyui-linkbutton" iconCls="icon-split" plain="true"  onclick="splitcombin()">任务拆分/合并</a>
					 -->
					<a href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="inorout()">敏感信息导入/导出</a>
				<!-- 
					<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="exportDT();">导出数据校验模版</a>
					<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="compareTabStructure();">表结构对比</a>
					-->
				<c:if test="${userGroupName =='普通用户'}">
					<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-auth" plain="true" onclick="tuominApplay();">脱敏申请</a>
				</c:if>
				</div>
				</c:if>
			</div>
		</div>
		
		<form action="${pageContext.request.contextPath }/task/export/exportDT.do" method="post" id="exportForm">
			<input type="hidden" name="taskID" id="exportFormTaskID" value="" />
		</form>

		<div id="addTaskwin" class="easyui-window" style="width:920px;height:460px;overflow-x:hidden;"   
		        data-options="title:'创建任务',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="addTaskIf" style="width:910px;height:1700px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>	

		<div id="modTaskwin" class="easyui-window" style="width:920px;height:460px;overflow-x:hidden;"   
		        data-options="title:'修改任务',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="modTaskIf" style="width:910px;height:1700px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>		
		
		<div id="taskStatuswin" class="easyui-window" style="width:700px;height:300px;overflow-x:hidden;"    
		        data-options="title:'任务状态',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}"> 
		    <iframe id="taskStatusIf" style="width:700px;height:260px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>
	<!-- 	<div id="taskMigrationwin" class="easyui-window" style="width:840px;height:460px;overflow-x:hidden;"    
		        data-options="title:'库结构迁移',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="taskMigrationIf" style="width:840px;height:910px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>
		
	 -->	
		<!-- 170517  脱敏方式 -->
<!-- 		<div id="updateMaskWayDive" class="easyui-window" title="" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false, closed:true,constrain:true,inline:true" style="width:340px">		
			<div class="tmcpLayout">
				<input  type="text" id="parent_submit_mode" name="parent_submit_mode" style="display:none" />
				<form id="updateMaskWayDiveForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">    
				    <dl class="clearfix">
				    	<dt> 修改前脱敏方式:</dt>
				    	<dd>
				    		<input  class="easyui-combobox" name="beforemaskWaySelect" id="beforemaskWaySelect" style="width: 200px;" data-options="valueField:'code',textField:'value'" />	
				    		<span class="inputRequired">*</span>
				    	</dd>
				    </dl>
				    <dl class="clearfix">
				    	<dt> 修改后脱敏方式:</dt>
				    	<dd>
				    		<input  class="easyui-combobox" name="aftermaskWaySelect" id="aftermaskWaySelect" style="width: 200px;" data-options="valueField:'code',textField:'value'" />	
				    		<span class="inputRequired">*</span>
				    	</dd>
				    </dl>
				    </form>
			    <div class="submitButton">
				<!-- 	<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearAddUserGroupForm()">重置</button> -->
				<!-- 	<button href="javascript:void(0)" class="easyui-linkbutton" onclick="updateMaskWay()">确认</button>-->
				</div>
			</div>
		</div>
		-->
		<!-- 170713任务分组 -->	
		<!-- 	
		<div id="myTask" class="easyui-window" title="" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false, closed:true,constrain:true,inline:true" style="width:340px">		
			<div class="tmcpLayout">
				<input  type="text" id="parent_submit_mode" name="parent_submit_mode" style="display:none" />
				<form id="myTaskForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">   
				<div class="parametersSet clearfix">			 
				<div class="clearfix parameterDl">
					<label for="nameid">分组参数:</label> 
				    		<input  class="easyui-validatebox" name="splitdata1" id="splitdataid" style="width: 200px;" data-options="required:true,validType:'description'" />	
				    		<span class="inputRequired">*</span>
					</div></div> </form>
			    <div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="savesplitTask()">确认</button>
				</div>
			</div>
		</div>
		-->
		<!-- 敏感信息导入/导出 -->
		<div id="inorout" style="display:none">
			<a id="fileUpload" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter"  onclick="importDesenInfor()">导入脱敏信息</a>
			<a id="export" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-out"  onclick="exportSelect()">导出脱敏信息</a>
		</div>
		<div id="exportSelect" style="display:none;padding:10px;text-align:center;">
			<a id="fileUpload" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-out"  onclick="exportExcel()" style="display:inline-block;margin:6px 0;">EXCEL</a><br>
			<a id="export" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-out"  onclick="exportCsv()" style="display:inline-block;margin:6px 0;">&nbsp;&nbsp;TXT&nbsp;&nbsp;</a>
		</div>
		<!-- 任务拆分/合并-->
		<--
		<div id="splitcombin" style="display:none">
			<a href="javascript:void(0);" id="updateTask" class="easyui-linkbutton" iconCls="icon-split"  onclick="splitTask()">任务分组</a>
			<a href="javascript:void(0);" id="updateTask" class="easyui-linkbutton" iconCls="icon-split"  onclick="combinTask()">子任务合并</a>
		</div>
		-->
		<!--  导入脱敏信息-->
		<div id="importDesWin" style="display:none">
			<form id="importMask" method="post" enctype="multipart/form-data">   
				<input id ="task_id" type="text" style="display:none" name ="taskId">
				<div class="clearfix">
			    	<div style="text-align:center;margin:20px 0;">
		    			<label class="marginRight" onclick="$('#upload').show();$('#getNum').hide();$('#count').val('')">
		    				<input type="radio" name="file" checked="true" value="1" id="yes">
		    				<label for="yes">文件导入</label>
		    			</label>
		    			<label class="marginRight" onclick="$('#getNum').show();$('#upload').hide();$('#uploadID').filebox('reset');">
		    				<input type="radio" name="file" value="2" id="no">
		    				<label for="no">数量抽取</label>
		    			</label>
		    		</div>
			    </div>
			    <div class="parametersSet clearfix" id="upload" style="margin-bottom:10px;text-align:center;">
		    		<span>导入文件:</span>
		    		<span>			
						<input class="easyui-filebox" id="uploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:160px;height:30px;">
						<span class="inputRequired">*</span>
						<span style="color: #ff4f4f;">(请上传文本类型文件)</span>
					</span>
		    	</div>
		    	<div id="getNum" style="text-align:center;">
		    		<span>抽取数量:</span>
		    		<span>
		    			<input id="count" class="easyui-validatebox" type="text" name="countData" data-options="validType:'description'">
		    		</span>
		    	</div>
			</form>
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
			</div>
		</div>	
				<div id="tuominApplay" style="display:none">
		<form id="shenheSubmit" method="post" enctype="multipart/form-data">   
				<input id ="task_id" type="text" style="display:none" name ="taskId">
                <div class="clearfix" style="overflow: hidden;">
				<table border="0">
											<tr>
												<td style="border:1px solid #dadada;margin-rigth:20px;">
													<ul id="treeSource" style="height:180px;overflow:auto;width:160px"></ul>
												</td>
											</tr>
										</table>
									</div>
			</form>
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="shenheSubmit()">确认</button>
			</div>
		</div>				
	</body>
</html>