<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
pageContext.setAttribute("sourcePage","shougongpeizhi");
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>手工配置</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/jquery.ocupload-1.1.2.js"></script>
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script>	
	var taskStatusMap= getmap("scanRunStatus");
	var methodMap=getmap("method");
   		/*表格数据的显示*/
 		$.ajaxSettings.async = false;//设置为同步
		$(function(){
			$('#importExcel').linkbutton();
			funExcel();
			
			$("body").on('click',"#importExcel",function(){
				 funExcel();
			 });
			$('#dg').datagrid({
				url:'${pageContext.request.contextPath }/cong/manual/queryManualScanConfigInfo.do',    
				checkOnSelect: true,
				singleSelect: true,
				pageList: [10, 20, 50],
				fitColumns: true,
			    columns:[[    
			    	{field:'ck',checkbox:true,width:100},
					{field:'scanTaskId',title:'id',width:120,hidden:true},
					{field:'scanTaskName',title:'配置名称',width:180},
					{field:'sourceId',title:'源id',width:10,hidden:true},
					{field:'sourceName',title:'数据源',width:180},
					{field:'templateName',title:'模板',width:60},
					{field:'threadCount',title:'线程',width:40},
					{field:'scanNo',title:'任务编号',width:40},
					{field:'templateId',title:'模板id',width:10,hidden:true},
					{field:'tabowners',title:'扫描用户',formatter:usericon,width:90},
					{field:'createName',title:'操作员',width:90},
					{field:'status',title:'任务状态',width:40,formatter:function(value,row,index){return taskStatusMap.get(value)}},
				//	{field:'scanWay',title:'方式',width:40,formatter:function(value,row,index){return methodMap.get(value)}},
					{field:'startDate',title:'开始时间',width:160},
					{field:'endDate',title:'结束时间',width:160},
					//{field:'execuProgress',title:'执行进度',width:100},
					{field:'view',title:'查看结果',formatter:view,width:60},
					{field:'operate',title:'操作',formatter:operate,width:100}
					,
					{field:'impInfo',title:'导入信息',formatter:impInfo,width:60,align:'center'}
			    ]],    
				toolbar:"#tb"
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
						
		});
		/*添加操作图标*/
		function usericon(value, row, index){
			var tabowner=row.tabowners;
				var num;
				
				if(tabowner==null||''==tabowner){
					num=0;
				}else{
					num=tabowner.split(',').length;
				}
				return '<a title="扫描用户" href="javascript:void(0)" onclick="includeUser1(\''+row.scanTaskId+'\',\''+row.scanTaskName+'\')" class="operate-icon icon-userg"></a><span>('+num+')</span>';  
			}
		function view(value, row, index) {
			return '<a title="查看结果" href="${pageContext.request.contextPath}/jsp/conf/scan_conf_view.jsp?scanTaskId='+row.scanTaskId+'&sourceId='+row.sourceId+'&templateId='+row.templateId+'&manual=manual&type=manual" class="operate-icon icon-view"></a>';  
		    //return '<a href="javascript:void(0)" class="operate-icon icon-view"></a>';  
		} 
		
		function impInfo(value, row, index) {  
		    return '<a title="查看" href="${pageContext.request.contextPath}/jsp/conf/scan_imp_tabls_view.jsp?scanTaskId='+row.scanTaskId+'&sourceId='+row.sourceId+'&templateId='+row.templateId+'&type=scan'+'" class="operate-icon icon-view"></a>';  
		} 
		function operate(value, row, index) {  
		    return '<a title="编辑" href="javascript:void(0)" onclick="goToUupdateTaskInfo(\''+row.scanTaskId+'\')" class="operate-icon icon-edit"></a><a title="删除" href="javascript:void(0)" onclick="deleteTaskByPrimaryKey(\''+row.scanTaskId+'\',\''+row.scanTaskName+'\')" class="operate-icon icon-cancel"></a>';  
		} 
		/* 弹开新增窗口*/
		function openAddManualScanWindow(){
			$("#addManualScanIframe").attr("src", "${pageContext.request.contextPath}/cong/manual/goToAddManual.do");
				$('#addManualScan').window({title:"添加"});
		      	$('#addManualScan').window('open');
		      	$('#addManualScan').window('center');
		}
		/*弹开编辑窗口*/
		function goToUupdateTaskInfo(scanTaskId){
			$("#addManualScanIframe").attr("src", "${pageContext.request.contextPath}/cong/manual/goToUupdateTaskInfo.do?scanTaskId="+scanTaskId);
			$('#addManualScan').window({title:"编辑"});
			$('#addManualScan').window('open');
			$('#addManualScan').window('center');
		}
		/*删除一行记录页面重新加载*/
		function deleteTaskByPrimaryKey(scanTaskId,scanTaskName){
		//删除前判断是否此扫描在任务中;
		var flage=false;
			$.ajax({
				cache: true,
		        type: "POST",
		        url:"${pageContext.request.contextPath}/task/scan/getTaskByscanTaskId.do?scanTaskId="+scanTaskId,
		        dataType:"json",
		        success: function(data) {
		        	if(data.count!=0){
		        		flage=true;
		        		
		        	}
		        }
			});
			if(flage){
				$.messager.alert('失败', "任务已在脱敏任务中,不可删除", 'error');
        		return;
			}
			if(scanTaskId!=""){
				var str = scanTaskName+'任务将要删除';
				var titleStr = "提示";
				
				$.messager.confirm(titleStr,str,function(flag){
					if(flag){
						 $.ajax({
	                			cache: true,
	                			type: "POST",
	                			url:"${pageContext.request.contextPath}/cong/manual/batchDeleteScanTask.do?scanTaskIds="+scanTaskId,
	                			async: false,
	                			dataType:"json",
	                			success: function(data) {
	                				if(data.success){
									    $('#dg').datagrid('reload');
								    }
	                			}
		            	});
					}else{
						return;
					}
				});
			}else{
				//暂时不用
			}
		}
		/*查询*/
		function queryManualScanConfigInfo(){
			var url='${pageContext.request.contextPath}/cong/manual/queryManualScanConfigInfo.do?'+$("#myform").serialize();
			$('#dg').datagrid({url:url});	
		}
		/*查看任务要扫描的用户*/
		function includeUser1(scanTaskId,scanTaskName){
			$('#dg1').datagrid({
				url:'${pageContext.request.contextPath}/task/scan/getScanUsersByscanTaskId.do?scanTaskId='+scanTaskId,
				checkOnSelect: true,
				rownumbers: true,
				singleSelect: true,
				pageList: [10, 20, 50],
				fitColumns: true,
			    columns:[[    
					{field:'ck',title:'ck',hidden:true},
					{field:'name',title:'用户名',width:'90%'}
			    ]]    
			});
			$('#includeUser').window({title:scanTaskName});
		    $('#includeUser').show();
	        $('#includeUser').window('open');
	        $('#includeUser').window('center');
	
		}

	 //导入老系统配置
	function importConfigure(){
		$('#parentForm').form('reset');
	    $.ajax({
     		cache: true,
     		type: "POST",
     		url:'${pageContext.request.contextPath }/task/scan/getKB.do',
     		async: false,
     		dataType:"json",
     		success: function(data) {
     			data.unshift({kbId:'',kbName:'-请选择-'});
				$("#kb").combobox('loadData',data);
     		}
        });
		
		$('#sysConfig').window({    
		    width:800,    
		    height:400,
		    title:'系统配置',
		    inline:true,
		    constrain:true,
		    shadow:true,    
		    modal:true,
		    minimizable:false,
		    maximizable:false,
		    closable:true,
		    collapsible:false
		});
		$("#sysConfig").css("visibility","visible");   
		$('#sysConfig').show();
		$('#sysConfig').window('open');
		$('#sysConfig').window('center');
		
	}
	 //系统配置确定
	function submitForm(){
		 var sourceId = $("#source").combobox('getValue');
		 var kbIds = $("#kb").combobox('getValues');
		    $.ajax({
      			cache: true,
      			type: "POST",
      			url:"${pageContext.request.contextPath}/task/scan/addSysConfig.do?sourceId="+sourceId+'&kbId='+kbIds,
      			async: false,
      			dataType:"json",
      			success: function(data) {
					if(data.success){ 
						$.messager.alert('成功', data.message, 'info');
						$('#sysConfig').window('close');
					}else{
					     $.messager.alert('失败', data.message, 'error');
					}
      			}
	        });
	}	
	/********************李果文添加 加载提示信息*******************/
	function onloading(){  
	     $("<div class=\"datagrid-mask\"></div>").css({display:"block",width:"100%",height:$(window).height()}).appendTo("body");   
	     $("<div class=\"datagrid-mask-msg\"></div>").html("正在处理，请稍候。。。").appendTo("body").css({display:"block",left:($(document.body).outerWidth(true) - 190) / 2,top:($(window).height() - 45) / 2});   
	}  
	/********************李果文添加 移除提示信息*******************/
	function removeload(){  
	    $(".datagrid-mask").remove();  
	    $(".datagrid-mask-msg").remove();  
	}	
	function funExcel(){
		
		 //excel扫描配置导入
			$('#importExcel').upload({
				//action:'${pageContext.request.contextPath}/cong/manual/importExcel.do?_t='+new Date().getTime(),
				action:'${pageContext.request.contextPath}/cong/manual/importExceldsd.do?_t='+new Date().getTime(),
				name: 'uploadfile', //文件名
				autoSubmit: true,  // 选中文件提交表单 
				onSubmit: function() {
					onloading();
				},
				onComplete: function (data, self, element) { 
					removeload();
					var json = $.parseJSON(data);
	            	if(json.success){
	            		//导入成功，提示成功
	            		$.messager.alert('提示信息',json.message,'info');
	            		$('#dg').datagrid('reload');
	            	} else {
	            		//导入失败
	            		$.messager.alert('提示信息',json.message,'warning');
	            		//$('#dg').datagrid('reload');
	            	}
	            	$('.wrapFile').remove();
	            	var fileBtn=$('<a id="importExcel" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true">导入导数单</a>');
	            	$('#scanFloatwf').append(fileBtn);
	          		$('#importExcel').linkbutton();
	          		funExcel();
	           	
	            }  
			});
		 //	$('#importExcel').click();
		 	//$("#importBody #tb div input[name='uploadfile']").click();
	}
	
	function loadMaskTemplate(){  
	    $(".datagrid-mask").remove();  
	    $(".datagrid-mask-msg").remove();  
	}	
	</script>
</head>
<body class="easyui-layout" id="importBody">
	<div class="tmcpCenter" region="center" >
		<div id="dg"  style="height: 100%; width: 100%;" data-options="rownumbers:true,autoRowHeight:false,pagination:true,pageSize:10"></div>
		<div id="tb" class="clearfix" style="padding:5px;height:auto;display:none;">
			<form id="myform" method="post" enctype="application/x-www-form-urlencoded" style="width:100%;float:left;">
				<div class="widthSearchmanu">
					<span class="toolSpan">
						<span class="toolName">配置名称:</span>
						<input name="scanTaskName" type="text" style="border:1px solid #dadada;">	
					</span>
					<span class="toolSpan">
						<span class="toolName">数据源：</span>
						<input name="sourceId" class="easyui-combobox" style="width:100px"
						data-options="valueField:'sourceTargetId',textField:'DATA_BASE',
							url:'${pageContext.request.contextPath }/task/scan/getSourceList.do',
							loadFilter:function(data){data.unshift({sourceTargetId:'',DATA_BASE:'-请选择-'});return data;}"/>
					</span>		
					<!-- 				
					<span class="toolSpan">
						<span class="toolName">状态:</span>
						<input name="status" class="easyui-combobox" style="width:100px" data-options="valueField:'code',textField:'value',
							url:'${pageContext.request.contextPath }/sys/dict/getdictByParentCode.do?code=scanRunStatus',
							loadFilter:function(data){data.unshift({code:'',value:'-请选择-'});return data;}"/>
					</span>
					 -->	
					<span class="toolSpan">
						<span class="toolName">开始时间:</span>				
						<input name="startDate" class="easyui-datebox" data-options="sharedCalendar:'#cc'">
					</span>	
					<span class="toolSpan">
						<span class="toolName">结束时间：</span>			
						<input name="endDate" class="easyui-datebox" data-options="sharedCalendar:'#cc'">
					</span>
					<span class="toolSpan">
					<!-- 
						<span class="toolName">
							&nbsp;
						</span>	
						 -->
						<a id="search" href="javascript:void(0);" onclick="queryManualScanConfigInfo()"class="easyui-linkbutton">查&nbsp;询</a>		
					</span>
					<div id="cc" class="easyui-calendar"></div>
				</div>
			</form>	
			<div style="position:relative;" id="scanFloatwf">
				<a href="javascript:void(0)" id="openAddWindow" onclick="openAddManualScanWindow()" class="easyui-linkbutton" iconCls="icon-add" plain="true">创建手工配置</a>
				<%--<a id="load" href="${pageContext.request.contextPath }/cong/manual/download.do" onclick="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true">下载脱敏授权模板</a>
				<a id="importExcel" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true">导入脱敏授权</a>
			--%>
			<a id="load" href="${pageContext.request.contextPath }/cong/manual/downloaddsd.do" onclick="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true">下载导数单模板</a>
			<a id="importExcel" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true">导入导数单</a>
			<!-- 	<a id="import" href="javascript:void(0)" onclick="importConfigure()" class="easyui-linkbutton" iconCls="icon-enter" plain="true">导入老系统配置</a>  -->
			</div>
			<style>
				#import{position:absolute;left:340px;top:0;}
				#importBody #tb div input[name="uploadfile"]{margin-left:-50px!important;}
				#myform{float:none!important;}
				#scanFloatwf{height:30px;}
				#scanFloatwf>div{left:232px;top:-27px;cursor:pointer;width:102px!important;}
			</style>
			<!--  
			<div class="tbIcon" style="margin-bottom:5px;position:absolute;bottom:0;right:20px;">
				<a href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-play" plain="true"></a>
				<a href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-break" plain="true"></a>
				<a href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-off" plain="true"></a>
				<a href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-run" plain="true"></a>
			</div>
			-->
		</div>
	</div>
	<!-- 新增手工配置 -->
	<div id="addManualScan" class="easyui-window" title="新增手工扫描" data-options="modal:true,minimizable:false,maximizable:false,collapsible:false,resizable: false,closed:true,constrain:true,inline:true" style="width:750px;height:400px;overflow-x:hidden;display:none;">
     		<iframe id="addManualScanIframe" style="width:740px;height:770px;border:0px;overflow-x:hidden; overflow-y:hidden;" src=""></iframe>  
   	</div>
   	<!-- 查看任务下的数据库用户 -->
	<div id="includeUser" class="easyui-window" title="" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,inline:true,closable:true" style="width:340px;display:none;">		
		<div id="dg1">
		</div>
	</div>
		
	<!-- 系统配置 -->
	<div class="tmcpCenter">
		<!-- 老系统配置 -->
		<div id="sysConfig" class="easyui-window" title="老系统配置" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="width:410px;display:none;">
		<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
			<div class="tmcpLayout">	    	
			    <div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>源:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="source" name="source" data-options="valueField:'sourceTargetId',textField:'NAME',
								url:'${pageContext.request.contextPath }/task/scan/getOldSourceList.do',
									loadFilter:function(data){data.unshift({sourceTargetId:'',NAME:'-请选择-'});return data;},required:true">
			    			<span class="inputRequired">*</span>	
			    		</dd>
			    	</dl>
				    <dl class="clearfix parameterDl">
			    		<dt>KB:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="kb" name="kb" data-options="valueField:'kbId',textField:'kbName',multiple:true,required:true">
			    			<span class="inputRequired">*</span>	
			    		</dd>
			    	</dl>
			    </div>
		    </div>
		</form>
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
			</div>			
		</div>
	</div>	

</body>
</html>