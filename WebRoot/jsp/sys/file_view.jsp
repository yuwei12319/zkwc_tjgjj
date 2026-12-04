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
	var oldfilecontent = "";
	$(function(){
		$("#filePath").val("");
		$("#editButton").linkbutton("disable");
	});
		//查看文件
	function viewFile(){
		var filePath = $("#filePath").val();
		if($('#filePath').val().trim()==""){
			$.messager.alert('提示信息', "文件路径不能为空", 'error');
			return;  
		}
		var url = encodeURI(encodeURI("${pageContext.request.contextPath}/file/view/readFile.do?filePath="+filePath));
			$.ajax({
				type:"post",
				url:url, 
				//data: {filePath:filePath},
		        async: false,
				dataType:"json",
		        success:function(data){
					if(data.success){
					    var filecontent = data.filecontent;
						$("#fileContent").val(filecontent);
						oldfilecontent = $("#fileContent").val();
						$("#editButton").linkbutton("enable");
					}else{
					    $.messager.alert('提示信息', data.message, 'error');
					}
			    }
		   });
	}
	//修改文件
	function editFile(){
	    var filePath = $("#filePath").val();
	    var fileContent = $("#fileContent").val();
	    
		if($('#filePath').val().trim()==""){
				$.messager.alert('提示信息', "文件路径不能为空!", 'error');
				return;  
		}
		if(fileContent==oldfilecontent){
		      $.messager.alert('提示信息', "文件没有任何修改!", 'error');
				return;  
		}
		var eurl = encodeURI(encodeURI("${pageContext.request.contextPath}/file/view/writeFile.do?filePath="+filePath));
		$.messager.confirm('Confirm', '确定要修改此文件?', function(r){
			if (r){
				$.ajax({
					type:"post",
					url:eurl, 
					data: {filecontent:fileContent},
			        async: false,
					dataType:"json",
			        success:function(data){
						if(data.success){
						     $.messager.alert('提示信息', data.message, 'info');
						}else{
						    $.messager.alert('提示信息', data.message, 'error');
						}
					}
				});
			}
	    });
	}
	
	function changeFile() {
		$("#editButton").linkbutton("disable"); 
    }
	</script>
</head>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center" >
		<div id="fileEportW" class="easyui-panel" style="height:100%;"  >
		<form id="exportFileForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
		    <div class="parametersSet clearfix">   
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">文件目录:</label> 
			       <input class="easyui-validatebox" id="filePath" name="filePath"  style="width:810px;" onChange="changeFile()"/>
			       <span class="inputRequired">*</span>   
			    </div>
		    </div>
		    <div class="parametersSet clearfix"> 
		    	<label class="leftNameW" style="float:left;">文件内容:</label>   
			    <textarea id="fileContent" name="fileContent" class="easyui-validatebox" style="width:810px;height:250px;border:1px solid #dadada;" data-options="validType:['description']"></textarea> 
		    </div>
		</form>
	    <div class="parametersSet clearfix">   
		    <div class="clearfix parameterDl">
		       <label class="leftNameW">&nbsp;</label> 
		       <a style="padding:4px 10px;" class="easyui-linkbutton" onclick="viewFile()">查看</a>
		       <a style="padding:4px 10px;" class="easyui-linkbutton" id="editButton" name="editButton" onclick="editFile()">修改</a>
		    </div>
	    </div>
		</div>
	</div>		
</body>
</html>