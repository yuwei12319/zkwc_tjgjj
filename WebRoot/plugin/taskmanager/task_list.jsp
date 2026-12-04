<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>任务管理</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript">
	$.ajaxSettings.async = false;//设置为同步	
	$.extend($.fn.validatebox.defaults.rules, {
		name : {
			validator : function(value, param) {
				//return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
				return true;
			},
			message : '名称不能含有特殊字符'
		},
		maxLength : {
			validator : function(value, param) {
				return 500 >= value.length;
			},
			message : '输入内容不能超过500个字符'
		},
		noChinese : {
			validator : function(value, param) {
				return /^[^\u4E00-\u9FA5]+$/.test(value);
			},
			message : '不能输入中文'
		},
		description : {
			validator : function(value, param) {
//				return /^[0-9]+$/.test(value);
				return /^[1-9]*[1-9][0-9]*$/.test(value);
			},
			message : '输入数字(正整数)'
		}
	});
	
	
	
	var taskTypeMap = getmap("taskType");//获取数据字典参数对应的值
		$.ajaxSettings.async = false;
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
		$("#taskMigrationIf").attr("src","add_migration.jsp");
	}
			
	function taskCancelW(){
		  var selectedArray = $('#taskList').datagrid('getSelections');
		  if(selectedArray.length==1){
			  	var str = selectedArray.length + '条数据将被删除,是否继续?';
	  			$.messager.confirm('提示',str,function(flag){
	  				if(flag){
			  	        var id =selectedArray[0].id;
			       		$.ajax({
						    cache: true,
							type: "POST",
							url:"${pageContext.request.contextPath}/task/task/delTask.do?id="+id,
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
						url:"${pageContext.request.contextPath}/task/task/stopTask.do?id="+id,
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
	
	$(function(){	
		$('#taskList').datagrid({    
  	url:'${pageContext.request.contextPath}/task/task/getTaskPage.do', 
    //	url:'${pageContext.request.contextPath}/parameterplugin/getSubTaskPage.do', 
    	remoteSort: true, 
    	onSortColumn:alertColumn,
    	columns:[[
			{field:'ck',checkbox:true },
			{field:'id','title':'ID',hidden:'true'},
			{field:'taskNo','title':'taskNo',hidden:'true'},
			{field:'creationDate','title':'creationDate',hidden:'true'},
			{field:'executeType','title':'executeType',hidden:'true'},
			{field:'threadCount','title':'threadCount',hidden:'true'},
			{field:'executeWay','title':'executeWay',hidden:'true'},
			{field:'truncatetgtdata','title':'truncatetgtdata',hidden:'true'},
			{field:'rebuildTarget','title':'rebuildTarget',hidden:'true'},
			{field:'isSysCount','title':'isSysCount',hidden:'true'},
			{field:'skipDirtyData','title':'skipDirtyData',hidden:'true'},
			{field:'skipTmptab','title':'skipTmptab',hidden:'true'},
			{field:'dropTmp','title':'dropTmp',hidden:'true'},
			{field:'tgtTmpTableSpace','title':'tgtTmpTableSpace',hidden:'true'},
			{field:'description','title':'description',hidden:'true'},
        	{field:'taskName',title:'任务名称',width:'10%',sortable:true,
				formatter:function(value,row,index){
					if(row.taskType=='DB_STRUCTRUE_MIGRATE'){
						return value;						
					}else if(row.taskType=='AS400LOCAL'){
						return '<a class="taskLink" href="./as400_results_scan.jsp?' +
        					'taskId='+row.id+'">'+value+'</a>'; 
					}else{return '<a class="taskLink" href="./task_tables.jsp?' +
        				'taskId='+row.id+'&taskType='+row.taskType+'&dataBase='+row.dataBase+'">'+value+'</a>' }}},
        	{field:'dataBase',title:'dataBase',width:'11%',hidden:'true'},
        	{field:'sourceId',title:'脱敏源',hidden:'true',width:'15%'},  
			{field:'sourceName',title:'脱敏源',width:'15%',sortable:true}, 
			{field:'targetId',title:'脱敏目标',hidden:'true',width:'12%'},  
        	{field:'targetName',title:'目标 ',width:'13%',sortable:true},
        	{field:'startDate',title:'开始时间',width:'13%',sortable:true,align:'center'},
        	{field:'endDate',title:'结束时间',width:'13%',sortable:true,align:'center'},
        	//{field:'nextTimeExecuteDate',title:'下次执行时间',width:'9%'},
        	{field:'timeDiffent',title:'执行时长',width:'7%',sortable:true,align:'center',formatter:function(value,row,index){return timeformation(value)}},
        	{field:'status',title:'任务状态',width:'7%',formatter:function(value,row,index)
        		{return '<a style="cursor:pointer;" onclick=lookStatus(\''+row.id+'\')>'+taskStatusMap.get(value)+'</a>';},sortable:true},
        	{field:'taskType',title:'类型',width:'7%',sortable:true,formatter:function(value,row,index){
        			if(value=='DB_STRUCTRUE_MIGRATE'){
        				return '库结构迁移'
        			}
        			return taskTypeMap.get(value);
        	}},
        	{field:'id2',title:'操作',width:'7%',align:'center',
        		formatter: function(value,row,index){
        		       //return '操作'; 
        		       var taskId = row.id;
        		       var operation="<a class='iconMiddle' href='javascript:;' title=\"修改\" onclick=modTask(\'"+row.taskType+"\')><img src='${pageContext.request.contextPath}/themes/icons/pencil.png' /></a>";
        		       operation+='<a href="${pageContext.request.contextPath}/jsp/sys/operation_history.jsp?taskId='+taskId+'&type=task">历史记录</a>'
        		       return operation;
        		}
        	},
        	{field:'pretreatmentLock',title:'预处理锁',width:'7%',hidden:'true'},
        	{field:'taskerrorinfo',title:'错误信息',formatter:taskerrorinfo,width:60,align:'center'}
	    	]],
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		initButton(index,row);
	    		toggleButton(index,row)
	    		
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
});
	function modTask(taskType){
		
		if(taskType!='DB_STRUCTRUE_MIGRATE'){
			$("#modTaskIf").height('1200px');
			$('#modTaskwin').window('open');
			$("#modTaskIf").attr("src","mod_task.jsp");
		}else{
			$("#modTaskIf").height('1000px');
			$('#modTaskwin').window('open');
			$("#modTaskIf").attr("src","mod_migration.jsp");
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
		if(row.dataBase=='AS400'){
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
			$("#run").linkbutton("disable");
			$("#prement").linkbutton("disable");
		}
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
		//170627 拆分任务	
	function splitTask() {

			var selectedArray = $('#taskList').datagrid('getSelections');
			//alert(JSON.stringify(selectedArray));
			if(selectedArray.length==1){
		/* 			var id =selectedArray[0].id;
					alert(id)
					var val;
					$.ajax({
						  async: false,
						  url:"${pageContext.request.contextPath}/parameterplugin/getTabledataByid.do?id="+id,
						  type:'post',
						  success:function(data){
						//alert(JSON.stringify(data));
						//alert(data[1])
						//  console.log(data);
					       // $('#tabledataid').val(data[1]);
					       	val=data[1];
						  }	  
					  }); */
				    $("#myTaskForm").form('reset');
					$('#parent_submit_mode').val('add');
					// $('#tabledataid').val(3);		  		
					//$('#tabledataid').validatebox({editable : false});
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
	</script>	
</head>
<body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div id="taskList" title="执行管理" style="width:100%;height:100%;"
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
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>
					</div>
					<div class="tbIcon" style="margin-bottom:5px;position:absolute;bottom:4px;right:20px;">
						<a href="javascript:void(0);" title="执行" id="run" class="easyui-linkbutton" iconCls="icon-play" plain="true"  onclick="taskExecuteW()"></a>
						<a href="javascript:void(0);" title="暂停" id="pause" class="easyui-linkbutton" iconCls="icon-break" plain="true"  onclick="taskBreakW()"></a>
						<a href="javascript:void(0);" title="停止" id="cease" class="easyui-linkbutton" iconCls="icon-off" plain="true"  onclick="taskOffW()"></a>
						<a href="javascript:void(0);" title="重新执行" id="resetRun" class="easyui-linkbutton" iconCls="icon-run" plain="true"  onclick="promptInformation()"></a>
					</div>
				</form>
				<div>
					<a href="javascript:void(0);" id="createTask" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addPlusTaskW()">创建任务</a>
					<a href="javascript:void(0);" id="delTask" class="easyui-linkbutton" iconCls="icon-cancel" plain="true"  onclick="taskCancelW()">删除任务</a>
					<a href="javascript:void(0);" id="prement" class="easyui-linkbutton" iconCls="icon-redo" plain="true"  onclick="taskPrepareW()">预处理</a>
					<a href="javascript:void(0);"  class="easyui-linkbutton" iconCls="icon-reload" plain="true" onclick="reload()">刷新</a>
					<a href="javascript:void(0);"  class="easyui-linkbutton" iconCls="icon-move" plain="true" onclick="addMigTaskW()">库结构迁移</a> 
				    <a href="javascript:void(0);" id="maskway" class="easyui-linkbutton" iconCls="icon-pencilall" plain="true"  onclick="openMaskway()">修改脱敏方式</a>
				    <a href="javascript:void(0);" id="updateTask" class="easyui-linkbutton" iconCls="icon-split" plain="true"  onclick="splitTask()">任务分组</a>
				    <a href="javascript:void(0);" id="updateTask" class="easyui-linkbutton" iconCls="icon-split" plain="true"  onclick="combinTask()">子任务合并</a>
				</div>
			</div>
		</div>

		<div id="addTaskwin" class="easyui-window" style="width:920px;height:460px;overflow-x:hidden;"   
		        data-options="title:'创建任务',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="addTaskIf" style="width:910px;height:1200px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>	

		<div id="modTaskwin" class="easyui-window" style="width:920px;height:460px;overflow-x:hidden;"   
		        data-options="title:'修改任务',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="modTaskIf" style="width:910px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>		
		
		<div id="taskStatuswin" class="easyui-window" style="width:700px;height:300px;overflow-x:hidden;"    
		        data-options="title:'任务状态',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}"> 
		    <iframe id="taskStatusIf" style="width:700px;height:260px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>
		<div id="taskMigrationwin" class="easyui-window" style="width:840px;height:460px;overflow-x:hidden;"    
		        data-options="title:'库结构迁移',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="taskMigrationIf" style="width:840px;height:910px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>
		<!-- 170517  脱敏方式 -->
			<div id="updateMaskWayDive" class="easyui-window" title="" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false, closed:true,constrain:true,inline:true" style="width:340px">		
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
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="updateMaskWay()">确认</button>
				</div>
			</div>
		</div>	
		<!-- 170627拆分任务 -->		
			<div id="myTask" class="easyui-window" title="" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false, closed:true,constrain:true,inline:true" style="width:340px">		
			<div class="tmcpLayout">
				<input  type="text" id="parent_submit_mode" name="parent_submit_mode" style="display:none" />
				<form id="myTaskForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">   
				<div class="parametersSet clearfix">
		<!-- 	<div class="clearfix parameterDl">
						<label for="name">表的数量:</label> 
	
				    		<input  class="easyui-validatebox" name="tabledata1" id="tabledataid" style="width: 200px;"  />	
				    		<span class="inputRequired">*</span>
				    </div> -->
				 
<div class="clearfix parameterDl">
<label for="nameid">分组参数:</label> 

				    		<input  class="easyui-validatebox" name="splitdata1" id="splitdataid" style="width: 200px;" data-options="required:true,validType:'description'" />	
				    		<span class="inputRequired">*</span>
	</div></div>
				    </form>
			    <div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="savesplitTask()">确认</button>
				</div>
			</div>
		</div>		
	</body>
</html>