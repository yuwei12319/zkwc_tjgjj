<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
%>
<!DOCTYPE html>
<html>
<head>
	<base href="<%=basePath%>">
	<meta charset="UTF-8">
	<title>文件导出</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript">
	var MEDIA_TYPE_ARR =[];
	var dataSourcetype = "";
	$(function(){
		//根据当前登陆的用户Id 获得源库的id 和 源库的name
		$.ajax({
               	type: "get",
				url:'${pageContext.request.contextPath}/cong/manual/querydataBaseUserName.do',  
               	dataType:"json",
               	success: function(datasource){
				var html='<option value="">--请选择--</option>';
				for(var i=0;i<datasource.length;i++){
					if(datasource[i].MEDIA_TYPE == "FILE"){
						continue;
					}
					html+=  '<option type='+datasource[i].MEDIA_TYPE+' value="'+datasource[i].SOURCE_TARGET_ID+'">'+datasource[i].NAME+'</option>' ;
					MEDIA_TYPE_ARR.push(datasource[i].MEDIA_TYPE+"&"+datasource[i].SOURCE_TARGET_ID);
				}
				$("#datasourceIdAndName").append(html);
			    }
        });

		//分隔符
		$.ajax({
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=fileSeparators',
	        dataType:"json",
	        success: function(data) {
	        	var html='<option value="">--请选择--</option>';
	        	for(var i=0;i<data.length;i++){
					html+=  '<option value="'+data[i].code+'">'+data[i].value+'</option>' ;
	        	}
	        	$("#fileSeparator").append(html);
	        }
		});
		$("#filepathID").val(" ");
	});
	//联动查询出数据库用户
	function queryUsersName(){
		var dataSourceId = $("#datasourceIdAndName").val();
		//$("#filepathID").val(" ");
		$("#tables").empty();
		$("#userNames").empty();
		$("#secretno").attr("checked",true);
		$("#paicno").attr("checked",true);
			$.ajax({
				type:"post",
				url:"${pageContext.request.contextPath}/cong/manual/getScanedUsers2.do", 
				data: {dataSourceId:dataSourceId},
		        async: false,
				dataType:"json",
		        success:function(datasource){
		       		if(datasource == ""){
		       			$.messager.alert('提示信息',"数据库连接异常或源下无实例用户", 'info');
			       	}else{
			       		var html='<option value="">--请选择--</option>';
						$(datasource).each(function(i,obj){
							
							html+='<option value="'+obj+'">'+obj+'</option>';
						});
						$("#userNames").append(html);
				    }	
		        }
			});
	}
	//联动查询表名称
	function queryAllTablesNames2(){
		var dataSourceId = $("#datasourceIdAndName").val();
		var dataSourceName = $("#datasourceIdAndName  option:selected").text();
		var  userName = $("#userNames option:selected").text()
		$("#tables").empty();
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/cong/manual/queryAllTablesNames.do", 
			data:{dataSourceId:dataSourceId,dataSourceName:dataSourceName,userName:userName,dataSourcetype:dataSourcetype},
			async: false,
			dataType:"json",
			success:function(data){
					if(false==data.success){
		        		$.messager.alert('提示信息', data.message, 'error');
		        		return false;
		        	}
		        	$('#tables').append('<label for="all"><a id="all" href="javascript:;">全选</a></label>');
		        	$('#tables').append('<label for="none"><a href="javascript:;" id="none">全不选</a></label><br/>');
		        	$('#all').click(function(){
		        		$("[name=tabs]:checkbox").attr("checked", true);
		        	});
		        	$('#none').click(function(){
		        		$("[name=tabs]:checkbox").attr("checked", false);
		        	});
		        	$(data).each(function(i,obj){
		        		$('#tables').append('<label for="auth0'+i+'"><input name="tabs" id="auth0'+i+'" value="'+obj+'" title="'+obj+'" type="checkbox"><a title="'+obj+'" style=\'text-decoration:none;\'>'+obj+'</a></label>');
		        	});			
			}
		});
	}

	
	//提交表单
	function submitForm(){
				
		if($('#datasourceIdAndName').val()==""){
			$.messager.alert('提示信息', "数据源不能为空", 'error');
			return;
		}
		if($('#userNames').val()==""){
			$.messager.alert('提示信息', "表所有者不能为空", 'error');
			return;
		}
		if($('#filepathID').val().trim()==""){
			$.messager.alert('提示信息', "文件路径不能为空", 'error');
			return;  
		}
		if($('#fileSeparator').val().trim()==""){
			$.messager.alert('提示信息', '分隔符不能为空', 'error');
			return;  
		}
		var v = $("input:checkbox[name='tabs']:checked");
		if(v.length == 0){
			$.messager.alert('提示信息', '请选择所有者的表', 'error');
			return;
		}
		onloading();
        var url="${pageContext.request.contextPath}/sys/export/exportFile.do";
 		$('#exportFileForm').form('submit', { 
            url:url, 
			onSubmit: function(){
				return true;			
			},    
			success:function(data){
				removeload();
				var json = $.parseJSON(data);
				if(json.success){
					$.messager.alert('提示信息', json.message, 'info');
				}else{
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
</head>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center" >
		<div id="fileEportW" class="easyui-panel" style="height:100%;" title="数据文件导出配置" >
		<form id="exportFileForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
			<div class="parametersSet clearfix">   
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">数据源:</label> 
			       <select  id="datasourceIdAndName" name="sourceTargetId" onChange="queryUsersName()"
			    			    class="textbox-text validatebox-text">
			       </select>
			       <span class="inputRequired">*</span>   
			    </div>
			    <div class="clearfix parameterDl" id="dbonly">
			        <label class="leftNameW">表所有者:</label>   
			      	<select  id="userNames" name="userNames" onChange="queryAllTablesNames2()" 
			    			    class="textbox-text validatebox-text">
			        </select>
			       <span class="inputRequired">*</span>   
			    </div>
		    </div>
		    <div class="parametersSet clearfix">   
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">文件目录:</label> 
			       <input class="easyui-validatebox" id="filepathID" name="filePath"/>
			       <span class="inputRequired">*</span>   
			    </div>
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">分隔符:</label> 
			       <select  id="fileSeparator" name="fileSeparator"
			    			    class="textbox-text validatebox-text">
			       </select>
			       <span class="inputRequired">*</span>   
			    </div>
		    </div><%--
		    <div class="parametersSet clearfix">   
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">是否加密:</label> 
			       <span class="marginRight">
		   				<input type="radio" value="Y" name="issecret"  id="secretyes" >
		   				<label for="secretyes">是</label>
		   			</span>
		   			<span class="marginRight">
		   				<input type="radio" name="issecret" id="secretno" value="N" checked="checked">
		   				<label for="secretno">否</label>
		   			</span>  
			    </div>
			   
		    </div>
		    --%><div class="parametersSet clearfix"> 
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">是否排除已配置的脱敏表:</label> 
			       <span class="marginRight">
		   				<input type="radio" value="Y" name="ispaic"  id="paicyes">
		   				<label for="paicyes">是</label>
		   			</span>
		   			<span class="marginRight">
		   				<input type="radio" name="ispaic" id="paicno" value="N" checked="checked">
		   				<label for="paicno">否</label>
		   			</span>  
			    </div>
		    </div>
		    <div class="parametersSet clearfix"> 
		    	<label class="leftNameW" style="float:left;">所有者的表:</label>   
			    <div class="clearfix parameterDl allTabBox" id="tables">
			    </div>
		    </div>
		</form>
	    <div class="parametersSet clearfix">   
		    <div class="clearfix parameterDl">
		       <label class="leftNameW">&nbsp;</label> 
		       <a style="padding:4px 10px;" class="easyui-linkbutton" onclick="submitForm()">导出</a>
		    </div>
	    </div>
		</div>
	</div>		
</body>
</html>