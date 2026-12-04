<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<title>数据文件-导入配置</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript">
	$.ajaxSettings.async = false;	
	var taskObj;
	$(function(){
		var selectedArray = parent.$('#taskList').datagrid('getSelections');
		taskObj = selectedArray[0];
		var url= "${pageContext.request.contextPath}/task/task/getTaskByTaskId.do?taskId="+taskObj.id;
		$('#parentForm').form('load',url);
		//隐藏combobox
		$("#fileMethod").hide();
		//切换目标数据库
		$("#targetId").combobox({
			onChange: function(){
				//加载数据库用户
				var targetId = $("#targetId").combobox('getValue');
				$.ajax({
					type:"POST",
			        url:'${pageContext.request.contextPath}/file/import/getUser.do?targetId='+targetId,
			        dataType:"json",
			        success: function(data) {
			        	data.unshift({userId:'',userName:'--请选择--'});
			        	$('#dataBaseUser').combobox('loadData',data);
			        }
				});
				//文件导入方式
				$.ajax({
					type:"POST",
			        url:'${pageContext.request.contextPath}/file/import/getFileImpmethod.do?targetId='+targetId,
			        dataType:"json",
			        success: function(data) {
			        	if("noMethod"==data.message){
			        		return false;
			        	}else{
			        		$("#fileMethod").show();
			        		data.unshift({code:'',value:'--请选择--'});
			        		$('#executeType').combobox('loadData',data);
			        	}
			        }
				});
			}
		});
		
		//源文件
		$.ajax({
			type:"POST",
	        url:'${pageContext.request.contextPath}/file/import/getSourceFile.do',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({sourceId:'',sourceName:'--请选择--'});
	        	$('#sourceId').combobox('loadData',data);
	        	$('#sourceId').combobox('select',taskObj.sourceId);
	        }
		});
		
		//源文件
		$.ajax({
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=databaseType',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({value:'',code:'--请选择--'});
	        	$('#attribute10').combobox('loadData',data);
	        }
		});
		
		//目标数据库
		$.ajax({
			type:"POST",
	        url:'${pageContext.request.contextPath}/file/import/getTargetDataBase.do',
	        dataType:"json",
	        success: function(data) {
	        	console.log(data);
	        	data.unshift({targetId:'',targetName:'--请选择--'});
	        	$('#targetId').combobox('loadData',data);
	        	$('#targetId').combobox('select',taskObj.targetId);
	        }
		});
	});
	
	function onloading(){  
	     $("<div class=\"datagrid-mask\"></div>").css({display:"block",width:"100%",height:$(window).height()}).appendTo("body");   
	     $("<div class=\"datagrid-mask-msg\"></div>").html("正在处理，请稍候。。。").appendTo("body").css({display:"block",left:($(document.body).outerWidth(true) - 190) / 2,top:($(window).height() - 45) / 2});   
	}  
	function removeload(){  
	    $(".datagrid-mask").remove();  
	    $(".datagrid-mask-msg").remove();  
	}  

	//文件导入
	function submit(){
 		$('#parentForm').form({ 
            url:"${pageContext.request.contextPath}/file/import/modFileImport.do",
			onSubmit: function(param){
				var taskType = $("#taskType").combobox('getValue');
				if(taskType==''){
					$.messager.alert('失败', '请选择任务类型!', 'error');
					return false;
				}
				var taskName = $("#taskName").val();
				if(taskName==''){
					$.messager.alert('失败', '请填写任务名称!', 'error');
					return false;
				}
				var sourceId = $("#sourceId").combobox('getValue');
				if(sourceId==''){
					$.messager.alert('失败', '请选择文件源!', 'error');
					return false;
				}
				var targetId = $("#targetId").combobox('getValue');
				if(targetId==''){
					$.messager.alert('失败', '请选择目标数据库!', 'error');
					return false;
				}
				var dataBaseUser = $("#dataBaseUser").combobox('getValue');
				if(dataBaseUser==''){
					$.messager.alert('失败', '请选择数据库用户!', 'error');
					return false;
				}
				var threadCount = $("#threadCount").val();
				if(threadCount < 1){
					$.messager.alert('失败', '线程数量不能小于1!', 'error');
					return false;
				}
		        var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}
				if(isValid){
					onloading();
				}
				return isValid;	            
			},    
			success:function(data){
				removeload();
		        var json = $.parseJSON(data);
	               if(json.success){ 
	            	   parent.$('#modTaskwin').window('close');
						parent.$.messager.alert('成功', json.message, 'info');
						parent.$('#taskList').datagrid('reload');
				}
				else{
				     $.messager.alert('失败', json.message, 'error');
				}
			}   
		 });
 		
 		$('#parentForm').submit();
	}
	//重置
	function clearForm(){
		$('#parentForm').form('reset');
	}
	</script>
</head>
<body>
	<div class="tmcpCenter tmcpLayout">
		<div id="fileImportWf" style="width:100%;">	    	
			<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
				<input type="hidden" value="" name="id" />
				<div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>任务类型:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="taskType" readonly="true" name="taskType" data-options="required:true,valueField:'value',textField:'text',data:[{text:'--请选择--',value:''},{text:'文件导入到库',value:'FILE_IMPORT_DB'}]" validType="taskType">
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>
			   		 <dl class="clearfix parameterDl">
			    		<dt>任务名称:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" id="taskName" readonly="true" name="taskName" data-options="required:true" validType="taskName">
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>
			    </div>
	    		<div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>文件源:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="sourceId" name="sourceId" readonly="true" 
			    			data-options="valueField:'sourceId',textField:'sourceName'">
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>
			   		 <dl class="clearfix parameterDl">
			    		<dt>文件源数据库类型:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="attribute10" name="attribute10" 
			    			data-options="valueField:'value',textField:'code'">
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>
			    </div>
			    <div class="parametersSet clearfix">   
			    	<dl class="clearfix parameterDl">
			    		<dt>目标数据库:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="targetId" name="targetId" readonly="true" 
			    			data-options="valueField:'targetId',textField:'targetName'">
			    			<span class="inputRequired">*</span>	
			    		</dd>
			    	</dl>    
			    	<dl class="clearfix parameterDl">
			    		<dt>数据库用户:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="dataBaseUser" name="attribute4" 
			    			data-options="valueField:'userId',textField:'userName'">
			    			<span class="inputRequired">*</span>	
			    		</dd>
			    	</dl>
			    </div>
			    <div class="parametersSet clearfix"> 
			    	<dl class="clearfix parameterDl">
				    	<dt>是否需要解密:</dt>
				    	<dd>
			    			<span class="marginRight">
			    				<input type="radio" name="attribute5" checked="checked" value="N" id = "noNeed">
			    				<label for="noNeed">不需要</label>
			    			</span>
			    			<span class="marginRight">
			    				<input type="radio" name="attribute5" value="Y" id = "need">
			    				<label for="need">需要</label>
			    			</span>
			    		</dd>
				    </dl>    
			    	<dl class="clearfix parameterDl">
				    	<dt>源是否有建表语句:</dt>
				    	<dd>
			    			<span class="marginRight">
			    				<input type="radio" name="attribute7" checked="checked" value="Y" id="yes">
			    				<label for="yes">是</label>
			    			</span>
			    			<span class="marginRight">
			    				<input type="radio" name="attribute7" value="N" id="no">
			    				<label for="no">否</label>
			    			</span>
			    		</dd>
				    </dl>
				    <dl class="clearfix parameterDl">
				    	<dt>源是否为合并文件:</dt>
				    	<dd>
			    			<span class="marginRight">
			    				<input type="radio" name="attribute6" checked="checked" value="Y" id="yes">
			    				<label for="yes">是</label>
			    			</span>
			    			<span class="marginRight">
			    				<input type="radio" name="attribute6" value="N" id="no">
			    				<label for="no">否</label>
			    			</span>
			    		</dd>
				    </dl>   
				    <dl class="clearfix parameterDl">
				    	<dt>是否清除目标表数据:</dt>
				    	<dd>
			    			<span class="marginRight">
			    				<input type="radio" name="truncatetgtdata" checked="checked" value="1" id="yes">
			    				<label for="yes">是</label>
			    			</span>
			    			<span class="marginRight">
			    				<input type="radio" name="truncatetgtdata" value="2" id = "no">
			    				<label for="no">否</label>
			    			</span>
			    		</dd>
				    </dl>
				    <dl id ="fileMethod" class="clearfix parameterDl">
			    		<dt>导入文件方式:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="executeType" name="executeType" 
			    			data-options="valueField:'code',textField:'value'" >
			    			<!-- <span class="inputRequired">*</span>-->	
			    		</dd>
			    	</dl>	
				 </div>			    
			    <div class="parametersSet clearfix">     
				    <dl class="clearfix parameterDl">
				    	<dt>线程数量:</dt>
				    	<dd style="width:606px">
			    			<div style="margin:14px 0 40px;width:100% !important;">
			    				<input class="easyui-slider" name="threadCount" id="threadCount" style="width:592px;" data-options="min:0,max:100,step:1,showTip:true,rule: [1,10,20,30,40,50,60,70,80,90,100]">	    
			    			</div>		
				    	</dd>
				    </dl>				    	
				 </div>   	    	
			</form>
		
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submit()">确定</button>
			</div>	
		</div>	
	</div>
</body>	