<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>FTP任务管理</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript">
	$.ajaxSettings.async = false;
	var ftpBusinessType = getmap("ftpBusinessType");//获取数据字典参数对应的值
	var taskStatusMap = getmap("ftpTaskStatus");//获取数据字典参数对应的值
	
	function addPlusTaskW(){
		$('#addTaskwin').window('open');
		$("#addTaskIf").attr("src","add_ftp_task.jsp");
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
						url:"${pageContext.request.contextPath}/sys/ftp/delete.do?id="+id,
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
	
	function taskExecuteW() {
		  var selectedArray = $('#taskList').datagrid('getSelections');
		  if(selectedArray.length==1){
	  	        var id = selectedArray[0].id;
	       		$.ajax({
				    cache: true,
					type: "POST",
					url:"${pageContext.request.contextPath}/sys/ftp/start.do?id="+id+"&startFlag=false&isTaskRun=true",
					async: false,
					dataType:"json",
					success: function(data) {
						console.log(data);
						if(data.retCode == "0000"){ 
							$.messager.alert('提示', data.retMessage , 'info'); 
							delayRefresh();
						}else{
							 $.messager.alert('提示', data.retMessage , 'error'); 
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
    	url:'${pageContext.request.contextPath}/sys/ftp/queryListByPage.do', 
    	remoteSort: true, 
    	onSortColumn:alertColumn,
    	columns:[[
			{field:'ck',checkbox:true },
			{field:'id','title':'ID',hidden:'true'},
			{field:'attribute1','title':'信息',hidden:'true'},
			{field:'amount','title':'全部',hidden:'true'},
			{field:'completedAmount','title':'成功',hidden:'true'},
        	{field:'taskName',title:'任务名称',width:'15%',sortable:true},
			{field:'businessType',title:'业务类型',width:'10%',formatter:function(value,row,index){return ftpBusinessType.get(value);}},  
        	{field:'way',title:'传输方式',width:'10%'},
        	{field:'startDate',title:'开始时间',width:'15%',sortable:true,align:'center'},
        	{field:'endDate',title:'结束时间',width:'15%',sortable:true,align:'center'},
        	{field:'timeDiffent',title:'执行时长',width:'10%',sortable:true,align:'center',formatter:function(value,row,index){return timeformation(value)}},
        	{field:'status',title:'任务状态',width:'10%',
        		formatter:function(value,row,index){
        			return "<a href='javascript:void(0);' onclick=showMessage(\'"+row.id+"\');>"+taskStatusMap.get(value)+"</a>";
        		}
        	},
        	{field:'id2',title:'操作',width:'7%',align:'center',
        		formatter: function(value,row,index){
       		       var taskId = row.id;
       		       var operation="<a class='iconMiddle' href='javascript:;' title=\"修改\" onclick=modTask(\'"+row.taskType+"\')><img src='${pageContext.request.contextPath}/themes/icons/pencil.png' /></a>";
       		       return operation;
        		}
        	}
        	]],
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		initButton(index,row);
	    	}
		});
		/*
		{field:'ip',title:'ip',width:'12%'},
        	{field:'serverPath',title:'远程路径',width:'14%'},  
			{field:'localPath',title:'本地路径',width:'14%'}, 
			
		*/
			
		//加载状态
		$.ajax({
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=ftpTaskStatus',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--全部--'});
	        	$('#status').combobox('loadData',data);
	        }
		});
		$("#search").click(function(){
			var url="${pageContext.request.contextPath}/sys/ftp/queryListByPage.do?"+$("#myform").serialize();
			$('#taskList').datagrid({ url:url});
		});
		
		
		$("#tb").bind("keydown",function(e){
		　　// 兼容FF和IE和Opera
		　　var theEvent = e || window.event;
		　　var code = theEvent.keyCode || theEvent.which || theEvent.charCode;
		　　 if (code == 13) {
		　　//回车执行查询
		　　$("#search").click();
		　　}
		});
	//	$("#w").window("close");
	});
	
	function showMessage(index){
		var rows = $('#taskList').datagrid('getRows');
		var total,success,message;
		var row = null;
		for(var i = 0;i < rows.length;i++){
			var id = rows[i].id;
			if(index == id){
				total = rows[i].amount;
				success = rows[i].completedAmount;
				message = rows[i].attribute1;
			}
		}
		$("#total").html(total == null ? "0" : total);
		$("#success").html(success == null ? "0" : success);
		$("#message").html(message == null ? "无" : message);
		$('#w').window({    
		    width:600,    
		    height:200,
		    title:'任务状态',
		    constrain:true,
		    inline:true,
		    shadow:true,    
		    modal:true,
		    closed:false
		});
		$("#w").window("open");
	}
	
	function modTask(taskType){
		$("#modTaskIf").height('500px');
		$('#modTaskwin').window('open');
		$("#modTaskIf").attr("src","mod_ftp_task.jsp");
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
	function reload(){
		$('#taskList').datagrid('reload');
		initButton('','');
	}
	
	
	function initButton(index,row){
		$("#resetRun").linkbutton("enable");
		$("#run").linkbutton("enable");
		$("#delTask").linkbutton("enable");
		$("#maskway").linkbutton("enable");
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

	function timeSort(a, b) {
		a = a.split('/');
		b = b.split('/');
		if (a[2] == b[2]) {
			if (a[0] == b[0]) {
				return (a[1] > b[1] ? 1 : -1);
			} else {
				return (a[0] > b[0] ? 1 : -1);
			}
		} else {
			return (a[2] > b[2] ? 1 : -1);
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
					<div style="width:880px;" class="toolSelSe">
						<span class="toolSpan">
							<label for="eventCode">
							任务名称:
							</label>
							<input name="taskName" class="easyui-validatebox" type="text"
								style="width: 150px;" />
						</span>
						<span class="toolSpan">
							<label for="status">
								状态:
							</label>	
								<input  class="easyui-combobox" name="status" id="status"
								 style="width: 200px;" data-options="valueField:'code',textField:'value'" />						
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
							<a id="search" class="easyui-linkbutton">查&nbsp;&nbsp;询</a>
						</span>
					</div>
					<div class="tbIcon" style="margin-bottom:5px;position:absolute;bottom:4px;right:20px;">
						<a href="javascript:void(0);" title="执行" id="run" class="easyui-linkbutton" iconCls="icon-play" plain="true"  onclick="taskExecuteW()"></a>
						<!-- 
						<a href="javascript:void(0);" title="暂停" id="pause" class="easyui-linkbutton" iconCls="icon-break" plain="true"  onclick="taskBreakW()"></a>
						<a href="javascript:void(0);" title="停止" id="cease" class="easyui-linkbutton" iconCls="icon-off" plain="true"  onclick="taskOffW()"></a>
						 -->
					</div>
				</form>
				<div>
					<a href="javascript:void(0);" id="createTask" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addPlusTaskW()">创建任务</a>
					<a href="javascript:void(0);" id="delTask" class="easyui-linkbutton" iconCls="icon-cancel" plain="true"  onclick="taskCancelW()">删除任务</a>
					<a href="javascript:void(0);"  class="easyui-linkbutton" iconCls="icon-reload" plain="true" onclick="reload()">刷新</a>
				</div>
			</div>
		</div>

		<div id="addTaskwin" class="easyui-window" style="width:920px;height:460px;overflow-x:hidden;"   
		        data-options="title:'创建任务',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="addTaskIf" style="width:910px;height:400px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>	

		<div id="modTaskwin" class="easyui-window" style="width:920px;height:460px;overflow-x:hidden;"   
		        data-options="title:'修改任务',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="modTaskIf" style="width:910px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>		
		
		<div id="taskStatuswin" class="easyui-window" style="width:700px;height:300px;overflow-x:hidden;"    
		        data-options="title:'任务状态',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}"> 
		    <iframe id="taskStatusIf" style="width:700px;height:260px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>
		
		<div id="w" class="easyui-window" title="传输信息" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="display:none;">
			<div id="parentWin" style="" >
			    <div style="margin-top:20px;">
			    	<table border="0px" width="100%" id="">
						<tr>
							<td class="keytd"><span>全部：</span></td>
							<td class="valtd" id="total"></td>
							<td class="keytd"><span>成功：</span></td>
							<td class="valtd" id="success"></td>
						</tr>
						<tr>
							<td class="keytd" colspan="4"><span>返回信息：</span></td>
						</tr>
						<tr>
							<td class="valtd" colspan="4" id="message"></td>
						</tr>
					</table>
				</div>
			</div>
		</div>
	</body>
</html>