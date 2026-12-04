<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<title>文件扫描</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
</head>
<script type="text/javascript">
	$(function(){
		var data = [{targetId:'',targetName:'--请选择--'},{targetId:'UTF-8',targetName:'UTF-8'},{targetId:'GBK',targetName:'GBK'},{targetId:'CP936',targetName:'CP936'}];
		$('#encode').combobox('loadData',data);

		$.ajax({
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=zxFileSeparators',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--请选择--'});
	        	$("#delimiter").combobox('loadData',data);	        }			
		})
	});

	/*提交表单*/
	function submitForm(){
		 var url= '${pageContext.request.contextPath}/plugin/fileScan.do';
        $('#parentForm').form('submit', {    
        	url:url,    
            onSubmit: function(){
        	onloading();
        	var isValid = $(this).form('validate');
				if (!isValid){
					removeload();
					$.messager.progress('close');
				}
				
				if($("#locaId").val() == ''){
					removeload();
					$.messager.alert('提示信息',"文件路径不能为空!", 'warning');
					return false;
				}
					
				var encode = $("#encode").combobox('getValue');
				if(encode==''){
					removeload();
					$.messager.alert('提示信息',"文件编码不能为空!", 'warning');
					return false;
				}
				var delimiter = $("#delimiter").combobox('getValue');
				if(delimiter==''){
					removeload();
					$.messager.alert('提示信息',"文件分隔符不能为空!", 'warning');
					return false;
				}
					return isValid;	
	            },    
            success:function(data){  
	            	removeload();
	            	var json = $.parseJSON(data);
                    if(json.success){ 
                    	$.messager.alert('提示信息', json.message, 'info');
					}
					else{
					     $.messager.alert('提示信息', json.message, 'error');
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
</script>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center">
		<div id="fileScanW" class="easyui-panel" style="height:100%;" title="文件扫描配置">	    	
			<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
	    		<div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>位置:</dt>
			    		<dd>
			    			<textarea name="location" id="locaId"></textarea>
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>	
			    </div>
			    <div class="parametersSet clearfix">
			    	 <dl class="clearfix parameterDl">
			    		<dt>生成文件路径:</dt>
			    		<dd>
			    			<input name="filePath" id="filepathId" class="easyui-validatebox" data-options="required:true"></input>
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>
			    </div>
			    <div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>文件编码:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="encode" name="encoding" 
			    			data-options="valueField:'targetId',textField:'targetName'">
			    			<span class="inputRequired">*</span>	
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>分隔符:</dt>
			    		<dd class="firefoxInput">
			    			<input class="easyui-combobox"  id="delimiter" name="separate" data-options="valueField:'code',textField:'value'">	
			    			<span class="inputRequired">*</span>		    		
			    		</dd>
			    	</dl>	
			    </div>			    
			</form>
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">执行扫描</button>
			</div>	
		</div>	
	</div>
</body>	