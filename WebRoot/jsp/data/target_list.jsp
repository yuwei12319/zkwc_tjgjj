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
	<%@include file="/jsp/public/dictUtil.jsp" %>
 	<base href="<%=basePath%>">
	<title>目标管理</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<script type="text/javascript">
	//页面加载	
	var testStatus = false;	
	var sourceUrl;
	$.ajaxSettings.async = false;
	var databaseTypeMap=getmap("databaseType");
	$.extend($.fn.validatebox.defaults.rules, {
		number: {
			validator: function (value, param) {
				return /^[0-9]+$/.test(value);
			},
			message: '请输入数字'
		},
		name: {
			validator: function(value, param){
				return /^[\u4E00-\u9FA5A-Za-z0-9_\\.]+$/.test(value);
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
		maxLengthDespcrition: {
			validator: function(value, param){
				return  300 >= value.length;
			},
			message: '输入内容不能超过300个字符'
		},
		ip: {
			validator: function(value, param){
				return /^(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])$/.test(value);
			},
			message: 'ip格式不正确'
		},
		maxnumber: {
			validator: function (value, param) {
				return 10 >= value.length;
			},
			message: '该输入不能大于10位'
		}
	});
$(function(){

	
//数据目标
$('#dataBaseTargetGrid').datagrid({    
   	url:'${pageContext.request.contextPath}/data/hdst/getTargetDbPage.do',
   	checkOnSelect: true,
   	singleSelect:true,
   	fitColumns:true,
   	pageList: [10, 20, 50],
   	columns:[[
		{field:'pk',checkbox:true },
		{field:'sourceTargetId',title:'ID',hidden:true},
		{field:'url',title:'url',hidden:true},
		{field:'name',title:'名称',width:'12%'},
       	{field:'ipAddress',title:'IP',width:'10%'},
       	{field:'dataBase',title:'数据库类型',width:'14%',formatter:function(value,row,index){return databaseTypeMap.get(value);}},
       	{field:'portNumber',title:'端口',width:'12%'},
       	{field:'databaseUser',title:'用户',width:'10%'},
       	{field:'creationDate',title:'时间',width:'16%'},
		{field:'isAutri',title:'授权用户', width:'10%',formatter:usericon},
		{field:'opertion',title:'操作', width:'12%',formatter:operate}
   	]],
   	'toolbar':'#tb'
});


	var flag=0;//设置开关
	$("#addTarget").click(function(){
			$('#parentForm').form('reset');
			$('#newDataBase').window({    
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
			
			$('#parent_submit_mode').val("add"); 
			$("#newDataBase").css("visibility","visible");   
			$('#newDataBase').show();
			$('#newDataBase').window('open');
			$('#newDataBase').window('center');

			$("#no").attr('checked','true');
			$("#urldl").css('visibility','hidden');
			$('#url').validatebox('disable','none');
			$('#name').removeAttr('readonly');
			//add background
			  $('#name').css('background','#fff');
			$('input:radio[name="raceniv"]').click(function(){
				var val=$('input:radio[name="raceniv"]:checked').val();
				if(val=='1'){
					$("#urldl").css('visibility','visible');
					$('#url').validatebox('enable','none');
				}
				if(val=='2'){
					$("#urldl").css('visibility','hidden');
					$('#url').validatebox('disable','none');
				  	$('#url').validatebox({required: false});
				}
			});
		       $('#ipAddress').removeAttr('readonly');
		       $('#ipAddress').removeAttr('style');
	});
	
			//加载数据库类型
			$.ajax({
				type:"POST",
		        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=databaseType',
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#dataBase').combobox('loadData',data);
		        }
			});
			//数据库字符集
			$.ajax({
				type:"POST",
		        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=dataCharset',
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#fileCharset').combobox('loadData',data);
		        }
			});
			//当数据库类型为INFORMIX时，主机名不显示
			$("#dataBase").combobox({  
		         onChange:function(){  
		            var $key=$("#dataBase").combobox('getValue');
						if($key=="INFORMIX" ||$key=="SYBASE"){
							$("#hostName").show();
						}else{
							$("#hostName").hide();
						}
		         }  
		     }); 
});

	function modTarget(sourceTargetId,url){
			sourceUrl=url;
			if(url!=''){
				$("#yes").attr('checked','true');
				$("#urldl").css('visibility','visible');
				$("#url").removeAttr("disabled");
			}else{
				$("#no").attr('checked','true');
				$("#urldl").css('visibility','hidden');
				$("#url").attr('disabled','disabled');
			  	$('#url').validatebox({required: false});
			}
			  $('#newDataBase').window({    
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
			  testStatus = false;
 			  
			  $('#name').attr('readonly','readonly');
			  $('#ipAddress').attr('readonly','readonly');
			  //add background
			  $('#name').css('background','#ebebe4');
			  $('#ipAddress').css('background','#ebebe4');
		      $('#parent_submit_mode').val("update");
			  var url= "${pageContext.request.contextPath}/data/hdst/selectSourceTargetById.do?id="+sourceTargetId;
			  $('#parentForm').form('load',url); 
			  $("#newDataBase").css("visibility","visible");   
			  $('#newDataBase').show();
		      $('#newDataBase').window('open');
		      $('#newDataBase').window('center');
			$('input:radio[name="raceniv"]').click(function(){
				var val=$('input:radio[name="raceniv"]:checked').val();
				if(val=='1'){
					$("#urldl").css('visibility','visible');
					$('#url').validatebox('enable','none');
				}
				if(val=='2'){
					$("#urldl").css('visibility','hidden');
					$('#url').validatebox('disable','none');
				  	$('#url').validatebox({required: false});
				}
			});
	}
	
	
	function delTarget(sourceTargetId){
	  			var str =  '1条数据将被删除,是否继续?';
	  			$.messager.confirm('提示',str,function(flag){
	               if(flag){
			            var ids =[];
						$.ajax({
	               			cache: true,
	               			type: "POST",
	               			url:"${pageContext.request.contextPath}/data/hdst/deleteByPrimaryKey.do?id="+sourceTargetId,
	               			async: false,
	               			dataType:"json",
	               			success: function(data) {
	               				if(data.success){ 
								    $('#dataBaseTargetGrid').datagrid('reload');
							    }else{
							    	$.messager.alert('失败', data.message, 'error');
							    }
	               			}
		            	});
	               
	               }
	
	  		    });
	}
//保存	
function submitForm(){
       var parent_submit_mode=$('#parent_submit_mode').val();
       var url="";
       if("add"==parent_submit_mode){
          url="${pageContext.request.contextPath}/data/hdst/addTarget.do";
       }
       if("update"==parent_submit_mode){
       	url="${pageContext.request.contextPath}/data/hdst/updateTarget.do";
       }
 		$('#parentForm').form({ 
           url:url, 
		onSubmit: function(){
				var dataBase = $("#dataBase").combobox('getValue');
				if(dataBase==''){
					$.messager.alert('失败', '请选择数据库类型!', 'error');
					return false;
				}
				var fileCharset = $("#fileCharset").combobox('getValue');
				if(fileCharset==''){
					$.messager.alert('失败', '请选择数据库字符集!', 'error');
					return false;
				}
			    var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}
				return isValid;	          
		},    
		success:function(data){
	        var json = $.parseJSON(data);
               if(json.success){ 
				$.messager.alert('成功', json.message, 'info');
				$('#newDataBase').window('close');
				$('#dataBaseTargetGrid').datagrid('reload');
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
	$("#submit").attr('disabled',true);
	var url="${pageContext.request.contextPath}/data/hdst/linkDataPool.do";
	
		$('#parentForm').form({ 
			url:url, 
			onSubmit: function(){
				var dataBase = $("#dataBase").combobox('getValue');
				if(dataBase==''){
					$.messager.alert('失败', '请选择数据库类型!', 'error');
					return false;
				}
				var fileCharset = $("#fileCharset").combobox('getValue');
				if(fileCharset==''){
					$.messager.alert('失败', '请选择数据库字符集!', 'error');
					return false;
				}
			    var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}
				return isValid;	          
			},    
			success:function(data){
				$("#submit").attr('disabled',false);
		       var json = $.parseJSON(data);
		       if(json.code=='00'){
		     	  	$.messager.alert('成功', json.message, 'info');
		     	  	testStatus = true;
		       }else{
		      	 	$.messager.alert('失败', json.message, 'error');
				}
			}    
		});
}
	/*查询*/
	function searchTarget(value){ 
		var name = value;
        $('#dataBaseTargetGrid').datagrid({ url:'${pageContext.request.contextPath}/data/hdst/getTargetDbPage.do?name='+name});
    } 
	
	/*授权用户图标*/
	function usericon(value, row, index){
		return '<a href="javascript:void(0)" title="授权用户" onclick="includeUser(\''+row.sourceTargetId+'\')" class="operate-icon icon-userg"></a>';  
	}
	/*目标管理添加操作图标*/
	function operate(value, row, index) {  
		if('ORACLE'==row.dataBase){
		    return '<a href="javascript:void(0)" title="修改" onclick="modTarget(\''+row.sourceTargetId+'\',\''+row.url+'\')" class="operate-icon icon-edit"></a><a href="javascript:void(0)" title="删除" onclick="delTarget(\''+row.sourceTargetId+'\')" class="operate-icon icon-cancel"></a>'+
		    '<a href="${pageContext.request.contextPath}/jsp/data/room_view.jsp?sourceTargetId='+row.sourceTargetId+'" title="查看表空间" class="operate-icon icon-view"></a>';  
		}else{
	    	return '<a href="javascript:void(0)" title="修改" onclick="modTarget(\''+row.sourceTargetId+'\',\''+row.url+'\')" class="operate-icon icon-edit"></a><a href="javascript:void(0)" title="删除" onclick="delTarget(\''+row.sourceTargetId+'\')" class="operate-icon icon-cancel"></a>';  
		}
	} 
	function clearForm(){
		var parent_submit_mode=$('#parent_submit_mode').val();
		if(parent_submit_mode=='add'){
			$('#parentForm').form('reset');
			$("#urldl").css('visibility','hidden');
			$('#parent_submit_mode').val('add');
		}else{
			var sourceTargetId = $("#sourceTargetId").val();  
			modTarget(sourceTargetId,sourceUrl);
		}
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
			$("#sourceContainsUser").css("visibility","visible");   
			$('#sourceContainsUser').show();
			$('#sourceContainsUser').window('open');
			$('#sourceContainsUser').window('center');
			
			$('#sourceContainsUserGrid').datagrid({    
		    	url:"${pageContext.request.contextPath}/data/hdst/selectWarrantUser.do?id="+sourceTargetId,
		    	checkOnSelect: true,
		    	singleSelect:true,
		    	fitColumns:true,
		    	columns:[[
					{field:'userLogin',title:'用户名',width:'90%'},
		    	]]
	    	});
	}
	function scanUserView(value,row,index)
	{
		return "<a class='turn-icon icon-userScan' style='padding-left:20px;' href='javascript:void(0)' target='_blank'>"+row.name+"</a>";
	}

	</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" region="center" >		
		<div id="dataBaseDiv" class="easyui-tabs managementObj" border="false" style="width:100%;height:100%">
			<div title="数据库目标" data-options="selected:true" >
				<div id="dataBaseTargetGrid" style="height: 100%; width: 100%;" data-options="
		   												rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							pagination:true,
			                							pageSize:10"></div>				
				<div id="tb" style="padding:5px;height:auto;display:none;">
					<div style="margin-bottom:5px">
						<a id="addTarget" class="easyui-linkbutton" iconCls="icon-add" plain="true">新增</a>
					</div>
					<div class="searchBox1">
						<input class="easyui-searchbox" data-options="searcher:searchTarget" >
					</div>
				</div>				
			</div>
			<div title="文件目标">
				<iframe width="100%" height="99%" frameborder="0"  src="./jsp/data/target_list_file.jsp"></iframe>
			</div>
			
			<div title="SFTP文件目标">
				<iframe width="100%" height="99%" frameborder="0"  src="./jsp/data/target_list_sftp_file.jsp"></iframe>
			</div>
			  
			<div title="HDFS目标">
				<iframe width="100%" height="99%" frameborder="0"  src="./jsp/data/target_list_hdfs.jsp"></iframe>
			</div>	
					
		</div>
	</div>

	
	<div class="tmcpCenter">
		<!-- 新增数据库目标 -->
		<div id="newDataBase" class="easyui-window" title="新增数据库目标 " data-options="collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="width:410px;display:none;display:none\9;">
		<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
			<input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" style="display: none;"/>
			<input class="easyui-validatebox" type="text" id="sourceTargetId" name="sourceTargetId" style="display: none;"/>
			<input class="easyui-validatebox" type="text" id="mediaType" name="mediaType" style="display: none;" value="DB"/>
			<div class="tmcpLayout">	    	
	    		<div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>名称:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" type="text" id="name" name="name" data-options="required:true,validType:['name','maxLengthName']">
			    			<span class="inputRequired">*</span>
			    		</dd>
			   		 </dl>		    	
		    		<dl class="clearfix parameterDl">
			    		<dt>IP:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" type="text" id="ipAddress" name="ipAddress" data-options="required:true" validType='ip'>
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    </div>
			    <div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>数据库类型:</dt>
			    		<dd>
			    			<input class="easyui-combobox" id="dataBase" name="dataBase" data-options="valueField:'code',textField:'value'" 
			    				data-options="required:true">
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
			    		<dt>实例名:</dt>
			    		<dd><input class="easyui-validatebox" type="text" id="databaseName" name="databaseName" data-options="required:true" validType='databaseName'>
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
				    <dl class="clearfix parameterDl">
			    		<dt>数据库字符集:</dt>
			    		<dd>
			    			<input class="easyui-combobox" type="text" id="fileCharset" name="fileCharset" data-options="valueField:'code',textField:'value'" >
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
			   		<dl class="clearfix parameterDl" id="hostName" style="display:none;">
			    		<dt>数据库服务名:</dt>
			    		<dd><input class="easyui-validatebox" type="text" id="machineName" name="machineName" >
			    		</dd>
			    	</dl>	 
				    <dl class="clearfix parameterDl" id="racdl">
				    	<dt>RAC环境:</dt>
				    	<dd style="width:240px;">
			    			<span class="marginRight">
			    				<input class="easyui-validatebox" type="radio" checked="checked" name="raceniv" id="yes" value="1">
			    				<label for="yes">是</label>
			    			</span>
			    			<span class="marginRight">
			    				<input class="easyui-validatebox" type="radio" name="raceniv" id="no" value="2">
			    				<label for="no">否</label>
			    			</span>
			    		</dd>
				    </dl>
				  </div>				  
			    	<dl class="clearfix" id='urldl'>
			    		<dt>URL:</dt>
			    		<dd><input style="width:530px!important" class="easyui-validatebox" type="text" id="url" name="url" data-options="required:true">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>				    	
			    	<dl class="clearfix">
			    		<dt>描述:</dt>
			    		<dd><textarea class="easyui-validatebox" name="description" style="height:60px;width:532px;" data-options="validType:'description'"></textarea></dd>
			    	</dl>
			    	<dl class="clearfix">
			    		<dt>&nbsp;</dt>
			    		<dd>
			    			<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="testLink()">测试连接</button>
			    			<span id="linkSuccess" class="linkSuccess"></span>
			    		</dd>
			    	</dl>
		    	
		    </div>
		</form>
		<div class="submitButton">
			<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
			<button href="javascript:void(0)" class="easyui-linkbutton" id="submit" onclick="submitForm()">确认</button>
		</div>		
		</div>
	</div>

	<div class="tmcpCenter">
		<!-- 目标管理-数据库-包含用户 -->
		<div id="sourceContainsUser" class="easyui-window" title="授权用户" data-options="collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="width:200px;display:none;display:none\9;">		
				<div id="sourceContainsUserGrid" style="height: 100%; width: 100%;" data-options="
		   												rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							pagination:true,
			                							pageSize:10"></div>	
		</div>
	</div>
			
</body>
</html>