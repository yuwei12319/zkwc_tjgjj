<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@page import="com.zhhr.entity.Users"%>
<%@page import="com.zhhr.entity.UsersGroup"%>
<%@page import="java.util.*"%>
<%
	String id = request.getParameter("taskId");
	String taskType = request.getParameter("taskType");
	Users user = (Users) request.getSession().getAttribute("user");
	Map tablecolMap = (Map) user.getTableTaskColMap();
	request.setAttribute("tablecolMap",tablecolMap); 
	
	
	UsersGroup usersGroup = (UsersGroup) request.getSession().getAttribute("usersGroup");
	
	String  userGroupName= usersGroup.getUserGroupName();
	request.setAttribute("userGroupName",userGroupName);
	
	//System.out.println("taskType=:"+taskType);
%>
<%String dataBase =request.getParameter("dataBase");  %>
<html>
	<head>
	<title>详细进度</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
    <script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript">
	String.prototype.replaceAll = function(s1,s2){ 
		return this.replace(new RegExp(s1,"gm"),s2); 
	}
	
	$.ajaxSettings.async = false;
	var tableTaskStatus= getmap("tableTaskStatus");//任务状态
	var db2MaskWay= getmap("db2_maskWay");//db2执行方式
	var db2dpfMaskWay = getmap("db2dpf_maskWay");//db2分区库
	var oracleMaskWay= getmap("oracle_maskWay");//oracle执行方式
	var gpMaskWay=getmap("gp_maskWay");//gp执行方式
	var bmMaskWay=getmap("bm_maskWay");//db2大机执行方式
	var as400MaskWay=getmap("as400_maskWay");//as400执行方式
	var hiveMaskWay = getmap("hive_maskWay");//hive执行方式
	var hiveXhMaskWay = getmap("hive_xh_maskWay");//星环hive执行方式
	var postgresqlMaskWay = getmap("postgresql_maskWay");//pg执行方式
	var sqlServerMaskWay = getmap("sqlServer_maskWay");//sqlServer执行方式
	var informixMaskWay = getmap("informix_maskWay");//informix执行方式
	var mysqlMaskWay = getmap("mysql_maskWay");//mysql执行方式
	var sybaseMaskWay = getmap("sybase_maskWay");//mysql执行方式
	var gbaseMaskWay = getmap("gbase_maskWay");//mysql执行方式
	var teradataMaskWay = getmap("teradata_maskWay");//teradata执行方式
	var fileMaskWay = getmap("file_maskWay");//文件执行方式
	var dmMaskWay = getmap("dm_maskWay");//达梦执行方式
	var mongoDbMaskWay = getmap("mongodb_maskWay");//Mongodb执行方式
	var hbaseMaskWay = getmap("hbase_maskWay");//hbase执行方式
	
	var kingbaseMaskWay = getmap("kingbase_maskWay");//kingbase执行方式
	
	var cirrodataMaskWay = getmap("cirrodata_maskWay");//kingbase执行方式
	
//	alert(kingbaseMaskWay);
	
	 function addTaskW() {
		  var selectedArray = $('#taskList').datagrid('getSelections');
		  if(selectedArray.length==1){
		        
		       	 var tableId =selectedArray[0].tableId;
		       		$.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/table/task/startTableTask.do?tableId="+tableId,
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
				  	  var tableId =selectedArray[0].tableId;
				      $.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/table/task/pauseTableTask.do?tableId="+tableId,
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
	 function taskOffW() {
				  var selectedArray = $('#taskList').datagrid('getSelections');
				  if(selectedArray.length==1){
					  var tableId =selectedArray[0].tableId;
				      $.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/table/task/stopTableTask.do?tableId="+tableId,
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
	 
	 /*
	 * zxs add 2017-05-15 添加 重新执行脱敏任务提示
	 */
	function promptInformation(){
		$.messager.confirm('提示',"重新执行不保留上一次的任务记录跟数据,确认是否继续执行? ",function(flag){
				if(flag){
					taskRunW();
				}else{
					return;
				}
			});
	}
	 
	 
	 function taskRunW() {
				  var selectedArray = $('#taskList').datagrid('getSelections');
				  if(selectedArray.length==1){
				  	  var tableId =selectedArray[0].tableId;
				      $.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/table/task/restartTableTask.do?tableId="+tableId,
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
	//获取执行条件信息
		function queryInfo(tableId){
	 
			  $.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/table/task/selectByPrimaryKey.do?id="+tableId,
				  type:'post',
				  dataType:'json',
				  success:function(data){
				
					 $("#executeCondition").val(data.executeCondition);
					 $("#ttId").val(data.tableId);
					 $("#bussty").val(data.bussineType);
					// alert(data.bussineType);
					
				  },
				  error:function(response){
						alert("error");
					}
				  
				  
			  });
		 $("#taskCondtionwin").window("open");
		
		}
		
	//获取建表语句	
		function getCreateTableSql(tableId){

	
   	   $.ajax({
   	  
   	      async: false,
   	      url  : "${pageContext.request.contextPath}/table/task/selectByPrimaryKey.do?id="+tableId,
   	      type : 'post',
          dateType: 'json',   
   	      success : function(data){
   	          var tk = $.parseJSON(data);
   	        
   	     
   	      	//  alert(tk.createTableSql);
  
   	          $("#createTableSql").val(tk.createTableSql);
			  $("#sqlId").val(tk.tableId); 
			//  $("#createTableSql" ).val(data.);  
   	      		
	    	    $("#createTableSqlwin").window("open");
   	      
   	      }     
   	   });
	}	
		function fDisplay(value){
			return "<pre>"+value+"</pre>";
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
						url:"${pageContext.request.contextPath}/task/task/saveColumPersion.do?ColumPersions="+colums+"&type=TABLE",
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
	//170622选择字段显示end

	$(function(){
		//alert(db2dpfMaskWay);
		loadRowStat();
		var hiddenID = $("#taskId").val();
		var dataBase = $("#dataBase").val();
		var url;
		if(dataBase=='ORACLE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=oracle_maskWay';
		}else if(dataBase=='DB2'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=db2_maskWay';
		}else if(dataBase=='HIVE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=hive_maskWay';
		}else if(dataBase=='HIVE_XH'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=hive_xh_maskWay';
		}else if(dataBase=='AS400'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=as400_maskWay';
		}else if(dataBase=='GREENPLUM'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=gp_maskWay';
		}else if(dataBase=='BM'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=bm_maskWay';
		}else if(dataBase=='POSTGRESQL'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=postgresql_maskWay';
		}else if(dataBase=='SQLSERVER'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=sqlServer_maskWay';
		}else if(dataBase=='INFORMIX'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=informix_maskWay';
		}else if(dataBase=='MYSQL'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=mysql_maskWay';
		}else if(dataBase=='DB2DPF'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=db2dpf_maskWay';
		}else if(dataBase=='SYBASE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=sybase_maskWay';
		}else if(dataBase=='GBASE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=gbase_maskWay';
		}else if(dataBase=='TERADATA'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=teradata_maskWay';
		}else if(dataBase=='DM'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=dm_maskWay';
		}else if(dataBase=='KINGBASE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=kingbase_maskWay';
		}else if(dataBase=='CIRRODATA'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=cirrodata_maskWay';
		}else{
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=file_maskWay';
		}
		var ueditr;
		var taskType = '${param.taskType}';
		if(taskType=='FILE_TO_FILE'){
				ueditr={}
		}else{
				ueditr={
					type:'combobox',
					options:{
						url:url,
						valueField:'code',
						textField:'value',
						required:true
					}
				}
		}
		$('#taskList').datagrid({    
	    	url:'${pageContext.request.contextPath}/table/task/getTabTaskPageByContition.do?taskId='+hiddenID, 
	    	singleSelect:false,
	    	fitColumns:true,
	    	//iconCls:'icon-edit',
	    	remoteSort: true, 
    	    onSortColumn:alertColumn,
	    	pagination:true,
	    	pageList: [10, 20, 50],
	    	columns:[[
	    		
				{field:'ck','title':'复选框',hidden:<c:if test="${not empty tablecolMap['ck']}">''</c:if><c:if test="${null eq tablecolMap['ck']}">'true'</c:if>,checkbox:true },
				{field:'sourceId','title':'sourceId',hidden:<c:if test="${not empty tablecolMap['sourceId']}">''</c:if><c:if test="${null eq tablecolMap['sourceId']}">'true'</c:if>,nocheck:true},
				{field:'tableId','title':'tableId',hidden:<c:if test="${not empty tablecolMap['tableId']}">''</c:if><c:if test="${null eq tablecolMap['tableId']}">'true'</c:if>,nocheck:true},
				//{field:'exceptioninf',title:'返回信息',hidden:'true'},
				{field:'retmessage',title:'返回信息',hidden:<c:if test="${not empty tablecolMap['retmessage']}">''</c:if><c:if test="${null eq tablecolMap['retmessage']}">'true'</c:if>},	
				{field:'tableName',title:'表名称',width:'8%',sortable:true,
					hidden:<c:if test="${not empty tablecolMap['tableName']}">''</c:if><c:if test="${null eq tablecolMap['tableName']}">'true'</c:if>,
					formatter:function(value,row,index){return '<a href="task_columns.jsp?tableId='+row.tableId+'">'+value+'</a>' }},
				{field:'tableOwner',title:'表所有者',width:'5%',hidden:<c:if test="${not empty tablecolMap['tableOwner']}">''</c:if><c:if test="${null eq tablecolMap['tableOwner']}">'true'</c:if>,sortable:true},	
				{field:'targetTableOwner',title:'目标表所有者',width:'5%',hidden:<c:if test="${not empty tablecolMap['targetTableOwner']}">''</c:if><c:if test="${null eq tablecolMap['targetTableOwner']}">'true'</c:if>,sortable:true},	
	        	{field:'seqLevel',title:'优先级',width:'4%',	sortable:true,align:'center',hidden:<c:if test="${not empty tablecolMap['seqLevel']}">''</c:if><c:if test="${null eq tablecolMap['seqLevel']}">'true'</c:if>,
								editor:{
									type:'combobox',
									options:{
										url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=prior',
										valueField:'code',
										textField:'value',
										required:true
									}
								}},    
				{field:'sourceCount',title:'源行数',width:'6%',hidden:<c:if test="${not empty tablecolMap['sourceCount']}">''</c:if><c:if test="${null eq tablecolMap['sourceCount']}">'true'</c:if>,sortable:true,align:'center'},
				{field:'targetCount',title:'目标行数',width:'7%',hidden:<c:if test="${not empty tablecolMap['targetCount']}">''</c:if><c:if test="${null eq tablecolMap['targetCount']}">'true'</c:if>,sortable:true,align:'center'},
				{field:'shouldCount',title:'应脱行数',width:'6%',sortable:true,align:'center'},
				{field:'maskedCount',title:'已脱行数',width:'6%',sortable:true,align:'center'},
				{field:'failedCount',title:'失败行数',width:'6%',sortable:true,align:'center',
					formatter:function(value,row,index){return value>0?'<font color="#ff0000">'+value+'</font>':value;}},
				
				
				{field:'partitionTable',title:'分区表',width:'4%',sortable:true,hidden:<c:if test="${not empty tablecolMap['partitionTable']}">''</c:if><c:if test="${null eq tablecolMap['partitionTable']}">'true'</c:if>,
					formatter:function(value,row,index){
						var fontStr = "是";
						if(row.partitionTable=='Y'){
						    if(row.attribute5=='Y') {
							   	fontStr = '<font color="#ff0000">是</font>';
						    }
							return '<a href="task_tablePartition.jsp?taskId='+hiddenID+'&tableId='+row.tableId+'&sourceId='+row.sourceId+'&tableOwner='+row.tableOwner+'&tableName='+row.tableName+'">'+fontStr+'</a>'
						}else{
							return '否'
						}
					}
				},
				{field:'lastAnalyzed',title:'分析日期',width:'7%',sortable:true,hidden:<c:if test="${not empty tablecolMap['lastAnalyzed']}">''</c:if><c:if test="${null eq tablecolMap['lastAnalyzed']}">'true'</c:if>,align:'center'},
				{field:'storeSize',title:'存储大小(M)',width:'6%',sortable:true,hidden:<c:if test="${not empty tablecolMap['storeSize']}">''</c:if><c:if test="${null eq tablecolMap['storeSize']}">'true'</c:if>,align:'center',
					formatter:function(value,row,index){
						var storeSize = value/1024/1024;
						return storeSize.toFixed(2);
					}},
				{field:'bussineType',title:'业务类型',width:'6%',hidden:<c:if test="${not empty tablecolMap['bussineType']}">''</c:if><c:if test="${null eq tablecolMap['bussineType']}">'true'</c:if>,sortable:true,align:'center',
					formatter:function(value,row,index){
					if(value=='MOVE'){
					    return '迁移';
					}
					if(value=='ZMOVE'){
					    return '子集迁移';
					}
					if(value=='MASKING'){
					    return '脱敏';
					}
					if(value=='ZMASK'){
					    return '子集脱敏';
					}
				}},
	        	{field:'maskWay',title:'脱敏方式',width:'6%',hidden:<c:if test="${not empty tablecolMap['maskWay']}">''</c:if><c:if test="${null eq tablecolMap['maskWay']}">'true'</c:if>,sortable:true,align:'center',
					formatter:function(value,row,index){
						var dataBase = $("#dataBase").val();
						//alert(dataBase);
						//alert(value);
						if(dataBase=='ORACLE'){
						//	alert(oracleMaskWay.get(value));
							return oracleMaskWay.get(value);
						}
						if(dataBase=='DB2'){
							return db2MaskWay.get(value);
						}
						if(dataBase=='DB2DPF'){
							return db2dpfMaskWay.get(value);
						}
						if(dataBase=='GREENPLUM'){
							return gpMaskWay.get(value);
						}
						if(dataBase=='BM'){
							return bmMaskWay.get(value);
						}
						if(dataBase=='AS400'){
							return as400MaskWay.get(value);
						}
						if(dataBase=='HIVE'){
							return hiveMaskWay.get(value);
						}
						if(dataBase=='HIVE_XH'){
							return hiveXhMaskWay.get(value);
						}
						if(dataBase=='POSTGRESQL'){
							return postgresqlMaskWay.get(value);
						}
						if(dataBase=='SQLSERVER'){
							return sqlServerMaskWay.get(value);
						}
						if(dataBase=='INFORMIX'){
							return informixMaskWay.get(value);
						}
						if(dataBase=='MYSQL'){
							return mysqlMaskWay.get(value);
						}
						if(dataBase=='SYBASE'){
							return sybaseMaskWay.get(value);
						}
						if(dataBase=='GBASE'){
							return gbaseMaskWay.get(value);
						}
						if(dataBase=='TERADATA'){
							return teradataMaskWay.get(value);
						}
						if(dataBase == 'DM'){
							return dmMaskWay.get(value);
						}if(dataBase == 'MongoDB'){
							return mongoDbMaskWay.get(value);
						}if(dataBase == 'HBASE'){
							return hbaseMaskWay.get(value);
						}
						//	alert(value);
						if(dataBase == 'KINGBASE'){
						//	alert(kingbaseMaskWay.get(value));
							return kingbaseMaskWay.get(value);
						}
						if(dataBase == 'CIRRODATA'){
						//	alert(kingbaseMaskWay.get(value));
							return cirrodataMaskWay.get(value);
						}
						
						
						return fileMaskWay.get(value);
						
					},editor:ueditr},
	        	{field:'splitNumber',title:'分页数',width:'4%',hidden:<c:if test="${not empty tablecolMap['splitNumber']}">''</c:if><c:if test="${null eq tablecolMap['splitNumber']}">'true'</c:if>,editor:'numberbox',sortable:true,align:'center'},
	        	
				{field:'threadCount',title:'线程数',width:'5%',hidden:<c:if test="${not empty tablecolMap['threadCount']}">''</c:if><c:if test="${null eq tablecolMap['threadCount']}">'true'</c:if>,editor:'numberbox',sortable:true,align:'center'},
	        	
	        	{field:'submitNumber',title:'提交数',width:'4%',hidden:<c:if test="${not empty tablecolMap['submitNumber']}">''</c:if><c:if test="${null eq tablecolMap['submitNumber']}">'true'</c:if>,editor:'numberbox',sortable:true,sorter:strSort,align:'center'},
	        	
	        	{field:'rebuildTarget',title:'是否重建目标表',width:'6%',hidden:<c:if test="${not empty tablecolMap['rebuildTarget']}">''</c:if><c:if test="${null eq tablecolMap['rebuildTarget']}">'true'</c:if>,sortable:true,align:'center',
	        		formatter:function(value,row,index){if(row.rebuildTarget=='Y'){return '重建'}else{return '不重建'}},
							editor:{
									type:'combobox',
									options:{
										url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=rebuildTarget',
										valueField:'code',
										textField:'value',
										required:true
									}
								}
	        		},
	        	{field:'subcategory',title:'是否清空目标表',width:'9%',hidden:<c:if test="${not empty tablecolMap['subcategory']}">''</c:if><c:if test="${null eq tablecolMap['subcategory']}">'true'</c:if>,sortable:true,align:'center',
	        		formatter:function(value,row,index){if(row.subcategory=='Y'){return '清除'}else{return '不清除'}},
						editor:{
							type:'combobox',
							options:{
								valueField:'code',
								textField:'value',
								data:[{code:'Y',value:'清除'},
									  {code:'N',value:'不清除'}],
						}
						}	        		
	        		},	
	        	{field:'attribute7',title:'脱敏服务器',width:'9%',sortable:true,align:'center',
	        	formatter:function(value,row,index){
	        		if(value=='未分配'){
	        			return ''
	        			}else{
	        				return value
	        			}
	        	}
	        	},	
	        	{field:'startDate',title:'开始时间',width:'9%',hidden:<c:if test="${not empty tablecolMap['startDate']}">''</c:if><c:if test="${null eq tablecolMap['startDate']}">'true'</c:if>,sortable:true,align:'center'},	
	        	{field:'endDate',title:'结束时间',width:'9%',hidden:<c:if test="${not empty tablecolMap['endDate']}">''</c:if><c:if test="${null eq tablecolMap['endDate']}">'true'</c:if>,sortable:true,align:'center'},
	        	{field:'timeDiffent',title:'执行时长',width:'9%',hidden:<c:if test="${not empty tablecolMap['timeDiffent']}">''</c:if><c:if test="${null eq tablecolMap['timeDiffent']}">'true'</c:if>,sortable:true,align:'center',
	        		formatter:function(value,row,index){
		        			return timeformation(value);
	        		}},
	        	{field:'status',title:'任务状态',width:'8%',hidden:<c:if test="${not empty tablecolMap['status']}">''</c:if><c:if test="${null eq tablecolMap['status']}">'true'</c:if>,sortable:true,align:'center',
	        			formatter:function(value,row,index){
	        				//12创建临时表成功  14复制数据到临时表成功  16清空原表数据成功
	        				//以上3个状态都显示为执行中
	        				if(  (row.taskStatus==3) && (value == "12" || value == "14" || value == "16")){
	        					value = "3"; 
	        				}
	        				var str = row.retmessage;
	        				str = str.replaceAll('\"','”');
	        				str = str.replaceAll('\'','”');
	        				str = str.replaceAll('\r','');
	        				str = str.replaceAll('\n','');
	        				return '<a onclick="lookRetMessage(\''+str+'\')">'+tableTaskStatus.get(value)+'</a>'},
	   					editor:{
									type:'combobox',
									options:{
										url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=tableTaskStatus',
										valueField:'code',
										textField:'value',
										required:true
									}
								}
	        	},
	        	{field:'disableStatus',title:'禁用状态',width:'5%',hidden:<c:if test="${not empty tablecolMap['disableStatus']}">''</c:if><c:if test="${null eq tablecolMap['disableStatus']}">'true'</c:if>,sortable:true,align:'center',
								 formatter:function(value,row,index){
								return value=='0'?'启用':'禁用'},
								editor:{
									type:'combobox',
									options:{
										url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=disabledStatus',
										valueField:'code',
										textField:'value',
										required:true
									}
								}},
	        	{field:'s1',title:'操作',width:'12%',hidden:<c:if test="${not empty tablecolMap['s1']}">''</c:if><c:if test="${null eq tablecolMap['s1']}">'true'</c:if>,align:'center',					
	        		formatter:function(value,row,index){
								if (row.editing){
									var s = '<a href="javascript:void(0)" onclick="saverow(this)">保存</a> ';
									var c = '<a href="javascript:void(0)" onclick="cancelrow(this)">取消</a>';
									return s+c;
								} else {
									var status = row.status;
									var e=
									'<a title="编辑" href="javascript:void(0)" class="operate-icon icon-edit" onclick="editrow(this)"></a>'+'<a title="编辑执行条件" href="javascript:void(0)" class="operate-icon icon-pencilred" onclick="queryInfo(\''+row.tableId+'\')"></a>'
		                           +'<a title="编辑建表语句" href="javascript:void(0)" class="operate-icon icon-pencilblue" onclick="getCreateTableSql(\''+row.tableId+'\')"></a>'
		                           +'<a title="查看" href="javascript:void(0)" class="operate-icon icon-view" onclick="dataExamine(\''+row.tableId+'\',\''+status+'\')"></a>';
		                           //     +'<a title="样本查看" href="${pageContext.request.contextPath}/jsp/task/task_table_sampleinfo.jsp?tableId='+row.tableId+'&status='+row.status+'&taskId='+"<%=id%>"+'" class="operate-icon icon-sample"></a>';  
									return e;
								}
							}},
							{field:'errorinfo',title:'错误信息',hidden:<c:if test="${not empty tablecolMap['errorinfo']}">''</c:if><c:if test="${null eq tablecolMap['errorinfo']}">'true'</c:if>,formatter:errorinfo,width:50,align:'center'}
	    		
	    		
	    		
	    		
	    	]],
	    	'toolbar':"#tb",
			onSelect : function(index,row){
				initButton(index,row);
				toggleButton(index,row)
			},    	
	         onEndEdit:function(index,row){
				var ed = $(this).datagrid('getEditor', {
					index: index,
					field: 'seqLevel'
				});
				row.seqLevel = $(ed.target).combobox('getText');
				
	       		$.ajax({
				    cache: true,
					type: "POST",
					url:"${pageContext.request.contextPath}/table/task/modTableTask.do?" +
						"tableId="+row.tableId+"&seqLevel="+row.seqLevel+
						"&maskWay="+row.maskWay+"&splitNumber="+row.splitNumber+"&threadCount=" +row.threadCount+
						"&submitNumber="+row.submitNumber+"&rebuildTarget="+row.rebuildTarget+"&disableStatus="+
							row.disableStatus+"&tableTaskStatus="+row.status+"&delTable="+row.subcategory,
					async: false,
					dataType:"json",
					success: function(data) {
						if(data.success){ 
						}else{
							 $.messager.alert('失败', json.message, 'error');
						}
					 }
				});
	    	 },
		    onBeforeEdit:function(index,row){
		        row.editing = true;  
		        $('#taskList').datagrid('refreshRow', index);  
		    },  
		    onAfterEdit:function(index,row){  
		        row.editing = false;  
		        $('#taskList').datagrid('refreshRow', index);  
		    },  
		    onCancelEdit:function(index,row){  
		        row.editing = false;  
		        $('#taskList').datagrid('refreshRow', index);  
		    },
		    onLoadSuccess:function(){
	    		//170622选择字段显示
				$(".datagrid-view2 .datagrid-header-inner").append('<div id="moduleBtn" onclick="optionalField()"><img src="${pageContext.request.contextPath}/themes/icons/dropdown.png"/></div>')
	    	}
		}); 
	
		//加载状态
		$.ajax({
			
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=tableTaskStatus',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--全部--'});
	        	$('#status').combobox('loadData',data);
	        }
		});
		//加载优先级
		$.ajax({
			
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=prior',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--全部--'});
	        	$('#seqLevel').combobox('loadData',data);
	        }
		});
		//禁用状态
		$.ajax({
			
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=disabledStatus',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--全部--'});
	        	$('#disableStatus').combobox('loadData',data);
	        }
		});
	//加载分区表		
		var fq = [{"code":"","value":"--全部--","selected":true},{"code":"Y","value":"是"},{"code":"N","value":"否"}];
		 	$('#partitionTable').combobox('loadData',fq);
    
    //加载业务类型
        var yw = [{"code":"","value":"--全部--","selected":true},{"code":"MOVE","value":"迁移"},{"code":"ZMOVE","value":"子集迁移"},{"code":"MASKING","value":"脱敏"},{"code":"ZMASK","value":"子集脱敏"}];
			$('#bussineType').combobox('loadData',yw);
			
	//加载脱敏方式	
		 var tm =[{"code":"","value":"--全部--","selected":true},{"code":"1","value":"分页"},{"code":"2","value":"分区"},
		 
		 		   {"code":"3","value":"分块"},{"code":"4","value":"shell工具/export_load"},{"code":"6","value":"落文件/管道"},
		 		  
		 		   {"code":"7","value":"文件脱敏/分区库/ktr方式"},{"code":"8","value":"源表更新"}
		 
		 ];
		 $('#maskWay').combobox('loadData',tm);
			
	//保存编辑执行条件的内容
	$("#button").click(function(){
         	
		
		//document.getElementsByName("executeCondition").
	//alert(aa);
		
		// encodeURI(encodeURI($("#ttform").serialize()))
		 
	  $.ajax({
				  async: false,
				  type:"POST",
				 // url:"${pageContext.request.contextPath}/table/task/updateByTableid.do?"+ encodeURI(encodeURI($("#ttform").serialize())),
				  url:"${pageContext.request.contextPath}/table/task/updateByTableid.do?"+ encodeURI($("#ttform").serialize()),
				  dataType:'json',
				  success:function(data){
					 //$("#executeCondition").val(data.executeCondition);
					$.messager.alert('提示', data.message, 'info'); 
					
				  }
				  
			  });
			 $("#taskCondtionwin").window("close");
			
		//执行条件改动后，后将业务类型改动
		var boolean = $.trim($("#executeCondition").val());
		
	if(	boolean!=""){
		
		if(	 $("#bussty").val()	=='MOVE' || $("#bussty").val() == 'ZMOVE'){
		     
		 $("#bussty").val('ZMOVE');
			$.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/table/task/updateByTableid.do?"+encodeURI($("#ttform").serialize()),
				  type:'get',
				  dataType:'json',
				  success:function(data){
					 $('#taskList').datagrid('reload');
				  }
				 
			  });
		}else{
			 $("#bussty").val('ZMASK');
			$.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/table/task/updateByTableid.do?"+encodeURI($("#ttform").serialize()),
				  type:'get',
				  dataType:'json',
				  success:function(data){
					 $('#taskList').datagrid('reload');
				  }
			  });
		
		
		}
		}else{ 
		    	if(	$("#bussty").val()	=='ZMOVE'){
		     
		 $("#bussty").val('MOVE');
			$.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/table/task/updateByTableid.do?"+encodeURI($("#ttform").serialize()),
				  type:'get',
				  dataType:'json',
				  success:function(data){
					 $('#taskList').datagrid('reload');
				  }
				 
			  });
		}else if( $("#bussty").val()=='ZMASK'){
			 $("#bussty").val('MASKING');
			$.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/table/task/updateByTableid.do?"+encodeURI($("#ttform").serialize()),
				  type:'get',
				  dataType:'json',
				  success:function(data){
					 $('#taskList').datagrid('reload');
				  }
			  });
		
		
		}
		
		}
			    
	});
	
	//保存编辑好的建表语句
	$('#sqlButton').click(function(){
	         
	         $('#sqlform').form({    
    			url:"${pageContext.request.contextPath}/table/task/updateByTableid.do",    
			    success:function(data){    
			        $.messager.alert('提示', data, 'info');    
			    }    
			});    
    
			 $('#sqlform').submit();  
			 $("#createTableSqlwin").window("close");
	
	})
	
	
					
	$("#search").click(function(){
		$('#taskList').datagrid({url:'${pageContext.request.contextPath}/table/task/getTabTaskPageByContition.do?'+$("#myform").serialize()});		
	});
 
   function operate(operate, id){
		$.ajax({
		   cache: true,
			type: "POST",
			url:"${pageContext.request.contextPath}/task/task/operateTask.do?id="+id+"&operate="+operate,
			async: false,
			dataType:"json",
			success: function(data) {
				if(data.success){ 
					$.messager.alert('提示', '操作成功!', 'info'); 
					$('#eventList').datagrid('reload');
				}else{
					 $.messager.alert('提示', '操作失败!', 'error'); 
				}
			 }
		});
	}
});
	
	
	function initButton(index,row){
		$("#run").linkbutton("enable");
		$("#pause").linkbutton("enable");
		$("#cease").linkbutton("enable");
		$("#resetRun").linkbutton("enable");
	}
	//任务状态按钮处理
	function toggleButton(index,row){
		if(row.status=='2'){//初始化
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
		}
		if(row.status=='3'){//执行中
			$("#run").linkbutton("disable");
		}
		if(row.status=='4'){//成功
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");			
		}
		if(row.status=='5'){//失败
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");			
		}	
		if(row.status=='6'){//暂停
			$("#pause").linkbutton("disable");
		}		
		if(row.status=='7'){//停止
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");			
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
	//返回信息
	function lookRetMessage(message){
		$('#taskRetMessagewin').window('open');
		$("#execeptionError").html(message);
	}
	function off(tableId){
		$.ajax({
		   cache: true,
			type: "POST",
			url:"${pageContext.request.contextPath}/task/task/modDisableStatus.do?tableId="+tableId+"&status=1",
			dataType:"json",
			success: function(data) {
				//$("#statusId").html('<a href="javascript:void(0)" onclick="on(\''+tableId+'\')">启用</a>');	
				$('#taskList').datagrid('reload');				
			 }
		});
	}
		
		
		function on(tableId){
			$.ajax({
			   cache: true,
				type: "POST",
				url:"${pageContext.request.contextPath}/task/task/modDisableStatus.do?tableId="+tableId+"&status=0",
				dataType:"json",
				success: function(data) {
					//$("#statusId").html('<a href="javascript:void(0)" onclick="off('+tableId+')">禁用</a>');	
					$('#taskList').datagrid('reload');
				 }
			});
		}
	
		//保存行编辑
		function saverow(target){
		    $('#taskList').datagrid('endEdit', getRowIndex(target));
		}
		//取消行编辑
		function cancelrow(target){
		    $('#taskList').datagrid('cancelEdit', getRowIndex(target));
		}
		//开启行编辑
		function editrow(target){
    		$('#taskList').datagrid('beginEdit', getRowIndex(target));
    		
		}
		//行编辑所需方法
		function getRowIndex(target){
		    var tr = $(target).closest('tr.datagrid-row');
		    return parseInt(tr.attr('datagrid-row-index'));
		}
	    function reload(){
		   $('#taskList').datagrid('reload');
		   loadRowStat();
	    }
	    //加载整个任务的应脱/已脱/失败行数合计
	    function loadRowStat(){
			var taskId = $("#taskId").val();
			$.ajax({
				type:"POST",
				url:"${pageContext.request.contextPath}/table/task/getTaskRowStat.do?taskId="+taskId,
				dataType:"json",
				success:function(data){
					if(data && data.success){
						$("#shouldCountTotal").text(data.shouldCount);
						$("#maskedCountTotal").text(data.maskedCount);
						$("#failedCountTotal").text(data.failedCount);
					}
				}
			});
		}
		//一键导出任务详情报告
		function exportTaskDetailReport(){
			var taskId = $("#taskId").val();
			window.location.href = "${pageContext.request.contextPath}/table/task/exportTaskDetailReport.do?taskId="+taskId;
		}
	    function back(){
	       self.location='task_list.jsp'; 
	    }
	    //状态置返
	    function statusReset(){
	    	var taskId = $("#taskId").val();
			$.ajax({
			   cache: true,
				type: "POST",
				url:"${pageContext.request.contextPath}/table/task/statusReset.do?taskId="+taskId,
				dataType:"json",
				success: function(data) {
					$('#taskList').datagrid('reload');
				 }
			});
	    }
	    //设置状态
	    function setStatus(status){
	    	var taskId = $("#taskId").val();
	    	var start=$.trim($("#startDate").val());
	    	var end=$.trim($("#endDateStr").val());
	    	var reg=/^\1|2\d{3}-\d{1,2}-\d{1,2}$/;
	    	if(start.length > 0){
	    	    if(! reg.test(start)){
	    	          $.messager.alert('提示'," 失败  ", 'error'); 
	    	          return;   	    
	    	    }
	    	}
	    	if(end.length > 0){
	    	    if(! reg.test(end)){	
	    	          $.messager.alert('提示'," 失败 ", 'error'); 
	    	          return;   	    
	    	    }
	    	}
			$.ajax({
			    cache: true,
				type: "POST",
				//180109 qsf url:"${pageContext.request.contextPath}/table/task/setStatus.do?taskId="+taskId+"&disableStatus="+status,
				data:{"taskIddisableStatus":taskId+","+status},
				url:"${pageContext.request.contextPath}/table/task/setStatusByCondition.do?"+$("#myform").serialize(),
				dataType:"json",
				success: function(data) {
					$('#taskList').datagrid('reload');
				    if(data.success){
				       $.messager.alert('提示', data.message, 'info'); 				    
				    }else{
				       $.messager.alert('提示', data.message, 'error');
				    }
				 }
			});
	    }
		// lgw 添加
		function setForeignkey(status){
			var taskId = $("#taskId").val();
			var taskType = '${param.taskType}';
			var dataBase = $("#dataBase").val();
			$.ajax({
				type: "GET",
				dataType: "json",
				data:{taskId:taskId,taskType:taskType,dataBase:dataBase,status:status},
				url:"${pageContext.request.contextPath}/table/task/setForeignkey.do",
				success: function(data){
					if(data.success){
						$.messager.alert('提示信息', data.message, 'info'); 
					}else{
						$.messager.alert('提示信息', data.message, 'error'); 
					}
				}
			});
		}
  //17-5-23 qsf
     function alertColumn(sort,order){  // alert(sort+'-'+order);  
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
	//延时八秒刷新	
	function delayRefresh(){
	        setTimeout("reload()","8000");
	}

	function errorinfo(value, row, index) {  
	    return '<a title="查看" href="${pageContext.request.contextPath}/jsp/task/task_table_errorinfo.jsp?tableId='+row.tableId+'" class="operate-icon icon-view"></a>';  
	} 
	function sample(tableId,status) {  
		var taskId="<%=id%>";
		if(status==4){
		   var url="${pageContext.request.contextPath}/task/scan/tableSampleSort.do?tableId="+tableId+"&taskId="+taskId;
		   $.post(url,function(data){
		    if(data.success){
		        window.location.href="${pageContext.request.contextPath}/jsp/task/task_table_sampleinfo.jsp?tableId="+tableId+"&taskId="+taskId
		     }else{
///		        $.messager.alert('提示', '表没主键或主键已脱敏!', 'info');		    		     
		        $.messager.alert('提示', data.message, 'info');		    		     
		        $("#taskList").datagrid("reload");
		     }
		   },"json");
		}else{
		  $.messager.alert('提示', '表未脱敏，不能查看样本!', 'info');
		}
	} 
	
	
	function dataExamine(tableId,status,dataBase) {  
			var dataBase="<%=dataBase%>";
		//alert(dataBase);
		if(dataBase=='ORACLE' || dataBase=='INFORMIX' ){
		
		}else{
		$.messager.alert('提示', '该数据库暂不支持!', 'info');	
		return;
		}
		 
		 
		 
		var taskId="<%=id%>";
		var taskType="<%=taskType%>";
	
		if(status==4){
		         window.location.href="${pageContext.request.contextPath}/jsp/task/table_examine.jsp?tableId="+tableId+"&taskType="+taskType+"&dataBase="+dataBase
		}else if(status!=4){
		  $.messager.alert('提示', '表未脱敏，不能查看脱敏后数据!', 'info');
		}
	} 
	//导出数据校验模版
	function exportDT(){
		var selectedArray = $('#taskList').datagrid('getSelections');
		var taskType = '<%=taskType%>';
		if(selectedArray.length==1){
			var taskDisable = selectedArray[0].disableStatus;
			var bussineType = selectedArray[0].bussineType;
			if(taskType != "DB_TO_DB"){
				$.messager.alert('提示', '请选择库到库任务!', 'info');
				return;
			}
			
			if(bussineType == "MOVE" || bussineType == "ZMOVE"){
				$.messager.alert('提示', '请选择脱敏的表任务进行导出!', 'info');
				return;
			}
			
			if(taskDisable == 1){
				$.messager.alert('提示', '请选择启用的表任务进行导出!', 'info');
				return;
			}
			$("#exportFormTaskID").val(selectedArray[0].tableId);
			$("#exportForm").submit();
		}else{
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
	
	//单表预处理
	function taskPrepareW() {
				  var selectedArray = $('#taskList').datagrid('getSelections');
				  if(selectedArray.length==1){
					  var id =selectedArray[0].tableId;
				      $.ajax({
					    cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/table/task/preTask.do?tableId="+id,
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
	 //180112禁用启用byselect
	  function setStatusBySelect(status){
		    	var ids = [];
				var rows = $('#taskList').datagrid('getSelections');
				for(var i=0; i<rows.length; i++){
						ids.push(rows[i].tableId);
					}
       //          alert(ids.join(''));
           if(rows.length==0){
           		 $.messager.alert('提示', '请选择一条记录!', 'info');
           }else{
                var url="${pageContext.request.contextPath}/table/task/setStatusBySelect.do?tableId="+ids+"&disableStatus="+status;
                $.post(url,function(data){
                	$('#taskList').datagrid('reload');
                	 if(data.success){
				       $.messager.alert('提示', data.message, 'info'); 				    
				    }else{
				       $.messager.alert('提示', data.message, 'error');
				    }
                },"json");
           }
	    }
	</script>
</head>
<body class="easyui-layout">	
		<input id ="dataBase" name="dataBase" value=<%=dataBase%> type="hidden">
		<div id="taskTableW" class="tmcpCenter" data-options="region:'center'">
			<div class="comeBackFr">
				<a  href="./task_list.jsp">返回</a>
			</div>
			<div id="rowStatBar" style="margin:4px 8px;padding:6px 10px;background:#f4f8fb;border:1px solid #cfe3f5;">
				<span>应脱行数合计：<b id="shouldCountTotal">-</b></span>
				<span style="margin-left:18px;">已脱行数合计：<b id="maskedCountTotal">-</b></span>
				<span style="margin-left:18px;">失败行数合计：<b id="failedCountTotal" style="color:#ff0000;">-</b></span>
				<span style="margin-left:18px;color:#666;">失败行数仅统计状态为“失败”的表任务，按源表与目标表行数差计算。</span>
			</div>
			<div id="editModuleWrap">
				<div id="editModule"></div>
				<div class="submitButton">
					<span id="confirmModule" class="easyui-linkbutton">确定</span>
					<span id="CancelModule" class="easyui-linkbutton">取消</span>
				</div>
			</div>
			<div id="taskList" title="执行管理-执行进度"   style="height:100%;width:100%;" data-options="rownumbers:true,">

		    </div>
		    <div id="tb" style="padding:5px;height:auto">
				<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
				
					<input id ="taskId" name="taskId" value=<%=id%> type="hidden">
					<div class="taskFormBox" style="width:925px;">
						<span class="toolSpan">
							<label for="eventCode">
								表(文件名):
							</label>
							<input id="tableName" name="tableName" class="easyui-validatebox" type="text"
								style="width: 250x;" />
						</span>
						<span class="toolSpan">
							<label for="tableOwner">
								表所有者:
							</label>	
							<input id="tableOwner" name="tableOwner" class="easyui-validatebox" type="text"
								style="width: 250px;" />
<!-- 							<input  class="easyui-combobox" name="tableOwner" id="tableOwner"
									 style="width: 200px;" data-options="valueField:'code',textField:'value',
									" />	 -->
						</span>
						<span class="toolSpan">
							<label for="status">
								状态:
							</label>	
							<input  class="easyui-combobox" name="status" id="status"
									 style="width: 200px;" data-options="valueField:'code',textField:'value',
									" />	
						</span>
						<span class="toolSpan">
							<label for="seqLevel">
								优先级:
							</label>								
							<input  class="easyui-combobox" name="seqLevel" id="seqLevel"
									 style="width: 200px;" data-options="valueField:'code',textField:'value',
									" />
						</span>
						<span class="toolSpan">
							<label for="status">
								禁用状态:
							</label>	
								<input  class="easyui-combobox" name="disableStatus" id="disableStatus"
									 style="width: 200px;" data-options="valueField:'code',textField:'value',
									" />	
						</span>	
						<span class="toolSpan">
							<label for="partitionTable">
								分区表:
							</label>	
							<input  class="easyui-combobox" name="partitionTable" id="partitionTable"
									 style="width: 200px;" data-options="valueField:'code',textField:'value',
									" />	
						</span>
						<span class="toolSpan">
							<label for="bussineType">
								业务类型:
							</label>								
							<input  class="easyui-combobox" name="bussineType" id="bussineType"
									 style="width: 200px;" data-options="valueField:'code',textField:'value',
									" />
						</span>
						<span class="toolSpan">
							<label for="maskWay">
								脱敏方式:
							</label>	
								<input  class="easyui-combobox" name="maskWay" id="maskWay"
									 style="width: 200px;" data-options="valueField:'code',textField:'value',
									" />	
						</span>						
						
											
						<span class="toolSpan">
							<label for="startDate">
								开始时间:
							</label>
							<input id="startDate" name="startDate" type="text" class="easyui-datebox" />
						</span>
						<span class="toolSpan">
							<label for="endDateStr">
								结束时间:
							</label>
							<input id="endDateStr" name="endDate" type="text" class="easyui-datebox" />
						</span>
						<span class="toolSpan">
							<label>
									&nbsp;
								</label>
							<a id="search" class="easyui-linkbutton"
							data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>
					</div>
				</form>
				<c:if test="${ userGroupName!='脱敏复核组'}">
				<div style="margin-bottom:5px">
				    <a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-reload" plain="true"  onclick="reload()">刷新</a>
				    <a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="exportTaskDetailReport();">一键导出任务详情报告</a>
				    <%--<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="exportDT();">导出数据校验模版</a>
				    --%><a href="javascript:void(0);" id="prement" class="easyui-linkbutton" iconCls="icon-redo" plain="true"  onclick="taskPrepareW()">预处理</a>
				    <!--<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-undo"   plain="true"  onclick="back();">返回</a>-->
				</div>

				<div class="tbIcon" style="margin-bottom:5px;position:absolute;bottom:4px;right:20px;">
					<a href="javascript:void(0);" id="run" title="执行" class="easyui-linkbutton" iconCls="icon-play"   plain="true"  onclick="addTaskW()"></a>
					<%--<a href="javascript:void(0);" id="pause" title="暂停"  class="easyui-linkbutton" iconCls="icon-break"  plain="true"  onclick="taskBreakW()"></a>
					--%><a href="javascript:void(0);" id="cease" title="停止" class="easyui-linkbutton" iconCls="icon-off"    plain="true"  onclick="taskOffW()"></a>
					<a href="javascript:void(0);" id="resetRun" title="重新执行" class="easyui-linkbutton" iconCls="icon-run"    plain="true"  onclick="promptInformation()"></a>
					<div style="position:fixed;left:8px;bottom:7px;">
						<a href="javascript:void(0);" id="status" title="启用" class="easyui-linkbutton" iconCls="icon-turnon" plain="true"  onclick="setStatusBySelect('0')">启用</a>
						<a href="javascript:void(0);" id="status" title="禁用" class="easyui-linkbutton" iconCls="icon-prohibit" plain="true"  onclick="setStatusBySelect('1')">禁用</a>
						<a href="javascript:void(0);" id="status" title="状态置反" class="easyui-linkbutton" iconCls="icon-reverse" plain="true"  onclick="statusReset()">状态置反</a>
						<a href="javascript:void(0);" id="status" title="全部启用" class="easyui-linkbutton" iconCls="icon-starUse" plain="true"  onclick="setStatus('0')">全部启用</a>
						<a href="javascript:void(0);" id="status" title="全部禁用" class="easyui-linkbutton" iconCls="icon-forbidden" plain="true"  onclick="setStatus('1')">全部禁用</a>
						<%--<a href="javascript:void(0);" id="status" title="启用外键" class="easyui-linkbutton" iconCls="icon-enablekey" plain="true"  onclick="setForeignkey('Y')">启用外键</a>
						<a href="javascript:void(0);" id="status" title="禁用外键" class="easyui-linkbutton" iconCls="icon-disablekey" plain="true"  onclick="setForeignkey('N')">禁用外键</a>
					--%></div>
				</div>
				</c:if>
			</div>
		</div>
		
		<form action="${pageContext.request.contextPath }/task/export/exportDTByTableId.do" method="post" id="exportForm">
			<input type="hidden" name="tableID" id="exportFormTaskID" value="" />
		</form>
	
		<!-- 返回信息 -->
		<div id="taskRetMessagewin" style="width:500px;height:200px;" class="easyui-window" data-options="title:'返回信息', minimizable: false,
			collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true">
			    <div style="margin-top:20px;">
			    	<table border="0px" id="">
						<tr class="errorInfo">
							<td class="keytd"><span>返回信息：</span></td>
							<td class="valtd" colspan="3" style="width: auto;" id="execeptionError"></td>
						</tr>
					</table>
			    </div>	
		</div> 
		<div id="taskCondtionwin" class="easyui-window" style="width:90%;height:85%;overflow-x:hidden;"    
		        data-options="title:'执行条件',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}"> 
		    <form id="ttform" method="post"
				enctype="application/x-www-form-urlencoded" style="padding-top:72px;">
				
					<input id ="ttId" name="tableId" value="" type="hidden">
					<input id ="bussty" name="bussineType" value="" type="hidden">
							<label for="eventCode" style="display:inline-block;width:144px;text-align:right;">
							执行条件:
							</label>
							<textarea id="executeCondition" name="executeCondition" 
							style="width: 75%; height: 60%; margin-top:5px;"></textarea>
						
						<span class="toolSpan">
							<label>
									&nbsp;
								</label>
						</span>
				</form>
				<div align="center">&nbsp;&nbsp;&nbsp;&nbsp;</div>
				<div align="center"><a id="button" class="easyui-linkbutton" >&nbsp;&nbsp;保&nbsp;&nbsp;存&nbsp;&nbsp;</a></div>
					
		</div>	
		<div id="createTableSqlwin" class="easyui-window" style="width:90%;height:85%;overflow-x:hidden;"    
		        data-options="title:'建表语句',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}"> 
		    <form id="sqlform" method="post"
				enctype="application/x-www-form-urlencoded" style="padding-top:72px;">
				
					<input id ="sqlId" name="tableId" value="" type="hidden">
				
							<label for="eventCode" style="display:inline-block;width:144px;text-align:right;">
							建表语句:
							</label>
							<textarea id="createTableSql" name="createTableSql" 
							style="width: 75%; height: 60%; margin-top:5px;"></textarea>
						
						<span class="toolSpan">
							<label>
									&nbsp;
								</label>
						</span>
				</form>
				<div align="center">&nbsp;&nbsp;&nbsp;&nbsp;</div>
				<div align="center"><a id="sqlButton" class="easyui-linkbutton" >&nbsp;&nbsp;保&nbsp;&nbsp;存&nbsp;&nbsp;</a></div>
					
		</div>
		  
		<div id="samplewin" class="easyui-window" style="width:90%;height:85%;overflow-x:hidden;"    
		        data-options="title:'样本查看',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}"> 
						<div id="sampledg"
					data-options="rownumbers:true,
			 		autoRowHeight:false"></div>
		</div>
	</body>
</html>