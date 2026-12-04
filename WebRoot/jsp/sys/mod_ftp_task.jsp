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
	$(function(){
		var businessType = [{text:'上传',value:'UPLOAD'},{text:'下载',value:'DOWNLOAD'}];
		var way = [{text:'SFTP',value:'SFTP'}];
		
		$('#businessType').combobox('loadData',businessType);
		$('#businessType').combobox('select',businessType[0].value);
		
		$('#way').combobox('loadData',way);
		$('#way').combobox('select',way[0].value);
		//切换目标数据库
		var selectedArray = parent.$('#taskList').datagrid('getSelections');
		taskObj = selectedArray[0];
		var url= "${pageContext.request.contextPath}/sys/ftp/getTaskById.do?id="+taskObj.id;
		$('#parentForm').form('load',url);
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
            url:"${pageContext.request.contextPath}/sys/ftp/update.do",
			onSubmit: function(param){
				var taskName = $("#taskName").val();
				if(taskName==''){
					$.messager.alert('失败', '请填写任务名称!', 'error');
					return false;
				}
				var ip = $("#ip").val();
				if(ip==''){
					$.messager.alert('失败', '请填写IP地址!', 'error');
					return false;
				}
				var username = $("#username").val();
				if(username==''){
					$.messager.alert('失败', '请填写用户名称!', 'error');
					return false;
				}
				var password = $("#password").val();
				if(password==''){
					$.messager.alert('失败', '请填写密码!', 'error');
					return false;
				}
				var port = $("#port").val();
				if(port==''){
					$.messager.alert('失败', '请填写端口!', 'error');
					return false;
				}
				var serverPath = $("#serverPath").val();
				if(serverPath == ''){
					$.messager.alert('失败', '请填写服务端路径!', 'error');
					return false;
				}
				var localPath = $("#localPath").val();
				if(localPath == ''){
					$.messager.alert('失败', '请填写本地端路径!', 'error');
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
			    		<dt>任务名称:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" readonly="true" id="taskName" name="taskName" data-options="required:true,valueField:'value',textField:'text',data:[{text:'--请选择--',value:''},{text:'文件导入到库',value:'FILE_IMPORT_DB'}]" validType="taskType">
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>
			   		 <dl class="clearfix parameterDl">
			    		<dt>IP地址:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" id="ip" name="ip" data-options="required:true" validType="taskName">
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>
			    </div>
	    		<div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>用户名:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" id="username" name="username" data-options="required:true" validType="username">
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>
			   		 <dl class="clearfix parameterDl">
			    		<dt>密码:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" type="password" id="password" name="password" >
			    			<span class="inputRequired">*</span>	
			    		</dd>
			    	</dl>	
			    </div>
			    <div class="parametersSet clearfix">       
			    	<dl class="clearfix parameterDl">
			    		<dt>端口:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" id="port" name="port" >
			    			<span class="inputRequired">*</span>	
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
				    	<dt>服务端路径:</dt>
				    	<dd>
			    			<input class="easyui-validatebox" id="serverPath" name="serverPath" >
			    			<span class="inputRequired">*</span>	
			    		</dd>
				    </dl>
			    </div>
			    <div class="parametersSet clearfix">     
				    <dl class="clearfix parameterDl">
				    	<dt>本地端路径:</dt>
				    	<dd>
			    			<input class="easyui-validatebox" id="localPath" name="localPath" >
			    			<span class="inputRequired">*</span>	
			    		</dd>
				    </dl>
				    <dl class="clearfix parameterDl">
			    		<dt>上传方式:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="way" name="way" 
			    			data-options="valueField:'value',textField:'text',data:[{text:'SFTP',value:'SFTP'}]" >
			    		</dd>
			    	</dl>	
				 </div>			    
			    <div class="parametersSet clearfix">     
				    <dl class="clearfix parameterDl">
				    	<dt>业务类型:</dt>
				    	<dd>
			    			<input class="easyui-combobox" id="businessType" name="businessType" data-options="valueField:'value',textField:'text'">
			    			<span class="inputRequired">*</span>		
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