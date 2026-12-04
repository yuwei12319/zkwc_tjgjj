<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
 	<base href="<%=basePath%>">
	<title>源管理</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
<script>
//页面加载	
$.ajaxSettings.async = false;
var testStatus = false;
$.extend($.fn.validatebox.defaults.rules, {
	name: {
		validator: function(value, param){
			return /^[\u4E00-\u9FA5A-Za-z0-9_:.]+$/.test(value);
		},
		message: '名称不能含有特殊字符'
	},
	maxLengthName: {
		validator: function(value, param){
			return  60 >= value.length;
		},
		message: '输入内容不能超过60个字符'
	},
	description: {
		validator: function(value, param){
			return  300 >= value.length;
		},
		message: '输入内容不能超过300个字符'
	},
	fileSuffix: {
		validator: function(value,param){
			return /^\..*/.test(value);
		},
		message: '文件后缀需以点开头'
	},	
	filePath: {
		validator: function(value, param){
			return /\/$/.test(value);
		},	
		message: '路径格式需以/结尾'
	}
	/*filePath: {
		validator: function(value, param){
			return /^([\/]?([0-9a-zA-Z:]+))+\/$/.test(value);
		},
		message: 'linux路径格式不正确'
	}*/	
});

$(function(){
		//文件源
		$('#fileSourceGrid').datagrid({    
		   	url:'${pageContext.request.contextPath}/data/hdst/getSourceSftpFilePage.do',
		   	checkOnSelect: true,
		   	singleSelect:true,
		   	fitColumns:true,
		   	columns:[[
				{field:'pk',checkbox:true },
				{field:'sourceTargetId',title:'ID',hidden:true},
				{field:'name',title:'名称',width:'14%'},
		       	{field:'filePath',title:'路径',width:'14%'},
		       	{field:'fileCharset',title:'文件字符集',width:'14%'},
		       	{field:'creationDate',title:'时间',width:'14%'},
				{field:'isAutri',title:'授权用户', width:'12%',formatter:usericon},
				{field:'opertion',title:'操作', width:'12%',formatter:operate}
		   	]],
		   	'toolbar':'#tb'
		});
	
		$("#addSource").click(function(){
			$('#parentForm').form('reset');
				$('#newFile').window({    
				    width:800,    
				    height:400,
				    title:'添加',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    closable:true,
				    collapsible:false
				});
				$('#name').removeAttr('readonly');
				//add background
				  $('#name').css('background','#fff');
				$('#parent_submit_mode').val("add");
				$("#newFile").css("visibility","visible");   
				$('#newFile').show();
				$('#newFile').window('open');
				$('#newFile').window('center');
				getmode();
				getsepartor();
				getcharacter();
		});
		
	
});


		function delSource(sourceTargetId){
	  			var str =  '1条数据将被删除,是否继续?';
	  			$.messager.confirm('提示',str,function(flag){
	               if(flag){
						$.ajax({
	               			cache: true,
	               			type: "POST",
	               			url:"${pageContext.request.contextPath}/data/hdst/deleteByPrimaryKey.do?id="+sourceTargetId,
	               			async: false,
	               			dataType:"json",
	               			success: function(data) {
	               				if(data.success){ 
								    $('#fileSourceGrid').datagrid('reload');
							    }else{
							    	$.messager.alert('失败', data.message, 'error');
							    }
	               			}
		            	});
	               
	               }
	
	  		    });
		 }
			//setTimeout(getmode, 500);
		//文件方式
		function getmode(){
			$.ajax({
				type:"POST",
		        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=fileHeader',
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#fileHeader').combobox('loadData',data);
		        }
			});
		}
		
		//等待0.5秒
		//setTimeout(getsepartor, 500);
		function getsepartor(){
			//分隔符
			$.ajax({
				type:"POST",
		        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=fileSeparators',
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#fileSeparator').combobox('loadData',data);
		        }
			});
		}
		//setTimeout(getcharacter, 500);
		function getcharacter(){
			//文件字符集
			$.ajax({
				type:"POST",
		        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=fileCharset',
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#fileCharset').combobox('loadData',data);
		        }
			});
		}

		function modSource(sourceTargetId){
			$('#parentForm').form('reset');
			  $('#newFile').window({    
				    width:800,    
				    height:400,
				    title:'修改',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    closable:true,
				    collapsible:false
				});
			  $('#name').attr('readonly','readonly');
			  //add background
			  $('#name').css('background','#ebebe4');
		      $('#parent_submit_mode').val("update");
			  var url= "${pageContext.request.contextPath}/data/hdst/selectSourceTargetById.do?id="+sourceTargetId;
			  $('#parentForm').form('load',url); 
			  $("#newFile").css("visibility","visible");   
			  $('#newFile').show();
		      $('#newFile').window('open');
		      $('#newFile').window('center');
		      getmode();
			  getsepartor();
			  getcharacter();
		}
		
		/*授权用户*/
		function includeUser(sourceTargetId){
			$('#sourceContainsUser').window({    
			    width:320,    
			    height:400,
			    title:'权限',
			    inline:true,
			    constrain:true,
			    shadow:true,    
			    modal:true,
			    minimizable:false,
			    maximizable:false,
			    closable:true,
			    collapsible:false
			});
				$('#parent_submit_mode').val("add"); 
				$("#sourceContainsUser").css("visibility","visible");   
				$('#sourceContainsUser').show();
				$('#sourceContainsUser').window('open');
				$('#sourceContainsUser').window('center');
				
				$('#sourceContainsUserGrid').datagrid({    
			    	url:"${pageContext.request.contextPath}/data/hdst/selectWarrantUser.do?id="+sourceTargetId,
			    	checkOnSelect: true,
			    	singleSelect:true,
			    	columns:[[
						{field:'userLogin',title:'用户名',width:'90%'},
			    	]]
		    	});
		}

		/*授权用户图标*/
		function usericon(value, row, index){
			return '<a href="javascript:void(0)" title="授权用户" onclick="includeUser(\''+row.sourceTargetId+'\')" class="operate-icon icon-userg"></a>';  
		}
		/*目标管理添加操作图标*/
		function operate(value, row, index) {  
		    return '<a href="javascript:void(0)" title="修改" onclick="modSource(\''+row.sourceTargetId+'\')" class="operate-icon icon-edit"></a><a href="javascript:void(0)" title="删除" onclick="delSource(\''+row.sourceTargetId+'\')"  class="operate-icon icon-cancel"></a>';  
		} 
	//保存	
	function submitForm(){
	       var parent_submit_mode=$('#parent_submit_mode').val();
	       var url="";
	       if("add"==parent_submit_mode){
	          url="${pageContext.request.contextPath}/data/hdst/addSource.do";
	       }
	       if("update"==parent_submit_mode){
	       	url="${pageContext.request.contextPath}/data/hdst/updateSource.do";
	       }
	 		$('#parentForm').form({ 
	           url:url, 
			onSubmit: function(){
		        var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}
				var fileSeparator = $("#fileSeparator").combobox('getValue');
				if(fileSeparator==''){
					$.messager.alert('失败', '请选择分隔符!', 'error');
					return false;
				}
				var fileHeader = $("#fileHeader").combobox('getValue');
				if(fileHeader==''){
					$.messager.alert('失败', '请选择配置文件方式!', 'error');
					return false;
				}
				var fileCharset = $("#fileCharset").combobox('getValue');
				if(fileCharset==''){
					$.messager.alert('失败', '请选择文件字符集!', 'error');
					return false;
				}
				return isValid;	            
			},    
			success:function(data){
		        var json = $.parseJSON(data);
	               if(json.success){ 
					$.messager.alert('成功', json.message, 'info');
					$('#newFile').window('close');
					$('#fileSourceGrid').datagrid('reload');
				}
				else{
				     $.messager.alert('失败', json.message, 'error');
				}
			}    
		 });
	 		$('#parentForm').submit();	
	}
	//测试连接
	function testLink(){
		var url="${pageContext.request.contextPath}/data/hdst/linkFtpOrNas.do";
		$('#parentForm').form({ 
			url:url, 
			onSubmit: function(){
		        var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}
				var fileSeparator = $("#fileSeparator").combobox('getValue');
				if(fileSeparator==''){
					$.messager.alert('失败', '请选择分隔符!', 'error');
					return false;
				}
				var fileHeader = $("#fileHeader").combobox('getValue');
				if(fileHeader==''){
					$.messager.alert('失败', '请选择配置文件方式!', 'error');
					return false;
				}
				var fileCharset = $("#fileCharset").combobox('getValue');
				if(fileCharset==''){
					$.messager.alert('失败', '请选择文件字符集!', 'error');
					return false;
				}
				return isValid;	
			},    
			success:function(data){
		       var json = $.parseJSON(data);
		       if(json.code=='00'){
		     	  	$.messager.alert('成功', json.message, 'info');
		       }else{
		      	 	$.messager.alert('失败', json.message, 'error');
				}
			}    
		});
	}
	
	/*查询*/
	function searchSource(value){ 
		var name = value;
	       $('#fileSourceGrid').datagrid({ url:'${pageContext.request.contextPath}/data/hdst/getSourceSftpFilePage.do?name='+name});
	} 
	function clearForm(){
		var parent_submit_mode=$('#parent_submit_mode').val();
		if("add"==parent_submit_mode){
			$('#parentForm').form('reset');
			$('#parent_submit_mode').val('add');
		}else{
			var sourceTargetId = $("#sourceTargetId").val();
			var url= "${pageContext.request.contextPath}/data/hdst/selectSourceTargetById.do?id="+sourceTargetId;
			$('#parentForm').form('load',url); 
		}
	}
</script>	
</head>
<body class="easyui-layout" id="targetComW">
	<div class="tmcpCenter" region="center" >		
		<div id="dataBaseDiv" border="false" style="width:100%;height:100%">
				<div id="fileSourceGrid" style="height: 100%; width: 100%;" data-options="
		   												rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							pagination:true,
			                							pageSize:10,fitColumns:true"></div>				
				<div id="tb" style="padding:5px;height:auto">
					<div style="margin-bottom:5px">
						<a id="addSource" class="easyui-linkbutton" iconCls="icon-add" plain="true">新增</a>
					</div>
					<div class="searchBox1">
						<input class="easyui-searchbox" data-options="searcher:searchSource" >
					</div>
				</div>				
		</div>
	</div>
	  <div class="tmcpCenter" >
		<!-- 新增文件源 -->
			<div id="newFile" class="easyui-window" title="新增文件源" data-options="collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="width:410px;">
				<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
					<input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="display: none;"/>
					<input class="easyui-validatebox" type="text" id="mediaType" name="mediaType" style="display: none;" value="SFTP"/>	
					<input class="easyui-validatebox" type="text" id="sourceTargetId" name="sourceTargetId" style="display: none;"/>			
				<div class="tmcpLayout">	    	
			    	<div class="parametersSet clearfix">   
					    <dl class="clearfix parameterDl">
				    		<dt>名称:</dt>
				    		<dd>
				    			<input class="easyui-validatebox" type="text" name="name" id="name" data-options="required:true,validType:['name','maxLengthName']">
				    			<span class="inputRequired">*</span>
				    		</dd>
				    	</dl>
				    	<dl class="clearfix parameterDl">
				    		<dt>分隔符:</dt>
				    		<dd class="firefoxInput">
				    			<input class="easyui-combobox" id="fileSeparator" name="fileSeparator" data-options="valueField:'code',textField:'value'">	
				    			<span class="inputRequired">*</span>		    		
				    		</dd>
				    	</dl>
				    </div>
				    <div class="parametersSet clearfix">   
				    	<dl class="clearfix parameterDl">
				    		<dt>文件字符集:</dt>
				    		<dd class="firefoxInput"><input class="easyui-combobox" type="text" name="fileCharset" id="fileCharset" data-options="valueField:'code',textField:'value'" >
				    			<span class="inputRequired">*</span>
				    		</dd>
				    	</dl>
				    	<dl class="clearfix parameterDl">
				    		<dt>文件名后缀:</dt>
				    		<dd><input class="easyui-validatebox" type="text" id="fileSuffix" name="fileSuffix"  validType='fileSuffix'></dd>
				    	</dl>				    	
				    </div>	
				    
				     <div class="parametersSet clearfix">   
				   <dl class="clearfix parameterDl">
			    		<dt>IP:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" type="text" id="ipAddress" name="ipAddress" data-options="required:true">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>端口:</dt>
			    		<dd><input class="easyui-validatebox" type="text" id="portNumber" name="portNumber" data-options="required:true,validType:['number','maxnumber']">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    		
			    	</dl>
			    </div>
			    
				    <div class="parametersSet clearfix">   
			    	<dl class="clearfix parameterDl">
			    		<dt>用户名:</dt>
			    		<dd><input class="easyui-validatebox" type="text" id="databaseUser" name="databaseUser" data-options="required:true">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>			    
				    <dl class="clearfix parameterDl">
			    		<dt>密码:</dt>
			    		<dd><input class="easyui-validatebox" type="password" id="databasePassword" name="databasePassword" data-options="required:true">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
				 </div>
				  
			    	<div class="parametersSet clearfix">   
					    <dl class="clearfix parameterDl">
				    		<dt>文件方式:</dt>
				    		<dd class="firefoxInput"><input class="easyui-combobox" id="fileHeader" name="fileHeader" data-options="valueField:'code',textField:'value'" 
				    				data-options="required:true">
				    				<span class="inputRequired">*</span>
				    	</dl>	
				    	<dl class="clearfix parameterDl">
				    		<dt>源文件夹路径:</dt>
				    		<dd><input class="easyui-validatebox" type="text" name="filePath" data-options="required:true" validType='filePath'>
				    			<span class="inputRequired">*</span>
				    		</dd>
				    	</dl>				    	
				    </div>	
			<!-- 	    <div class="parametersSet clearfix">  
					    <dl class="clearfix parameterDl">
					    	<dt>文件是否加密：</dt>
					    	<dd>
				    			<span class="marginRight">
				    				<input class="easyui-validatebox" type="radio" name="isEncrypt" id="isEncrypt" value="Y">
				    				<label for="yes">是</label>
				    			</span>
				    			<span class="marginRight">
				    				<input class="easyui-validatebox" type="radio" checked="checked" name="isEncrypt" id="isEncrypt" value="N">
				    				<label for="no">否</label>
				    			</span>
				    		</dd>
					    </dl>				    	
				    </div>	 -->			    			    				    			    				    				    				    	
				    <dl class="clearfix">
				    	<dt>描述:</dt>
				    	<dd><textarea class="easyui-validatebox" style="height:60px;width:532px;" name="description" data-options="validType:'description'"></textarea></dd>
				    </dl>  
			    	<dl class="clearfix">
			    		<dt>&nbsp;</dt>
			    		<dd>
			    			<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="testLink()">测试连接</button>
			    		</dd>
			    	</dl>
			    </div>
			</form>		
				<div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
				</div>				    
		</div>
	</div>


	<div class="tmcpCenter">
		<!-- 源管理-FILE-包含用户 -->
		<div id="sourceContainsUser" class="easyui-window" title="授权用户" data-options="collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="width:200px;">		
				<div id="sourceContainsUserGrid" style="height: 100%; width: 100%;" data-options="
		   												rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							pagination:true,
			                							pageSize:10,fitColumns:true"></div>	
		</div>
	</div>			
</body>
</html>