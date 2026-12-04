<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
%>
<!DOCTYPE html>
<html>
<head>

	<meta charset="UTF-8">
	<title>语句执行</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	Array.prototype.insert = function (index, item) {
		this.splice(index, 0, item);
	};
	var oldfilecontent = "";
	$(function(){
		$("#filePath").val("");
		$("#editButton").linkbutton("disable");
		var mediaType ='DB_TO_FILE';
		var sourceId;
		var targetId;
		//加载源
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getSource.do?mediaType='+mediaType,//源  
						async: false,
						dataType:"json",
						success: function(data) {
							//alert(data);
							data.insert(0,{name:"--请选择--",sourceTargetId:""});
							$('#sourceId').combobox('clear');
							if(data!=''){
								sourceId = data[0].sourceTargetId;
								//alert(sourceId);
								//$('#sourceId').combobox('select', data[0].sourceTargetId);//默认选中第一行
								$("#sourceId").combobox("loadData", data);
							}
						 }
					});
	});
		//查看文件
	function viewFile(){
		
		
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
	
	
	//保存	
function submitForm(tag){
		
      // var parent_submit_mode=$('#parent_submit_mode').val();
    //  alert(tag);
       var url="";
       if("query"==tag){//查询
          url="${pageContext.request.contextPath}/sys/parameters/querySQL.do";
       }
       if("execute"==tag){//执行
       	url="${pageContext.request.contextPath}/sys/parameters/executeSQL.do";
       }
	   if("export"==tag){//导出
	      url="${pageContext.request.contextPath}/sys/parameters/exportSQL.do";
	   }
      // if("querySource"==tag){//执行
    //	url="${pageContext.request.contextPath}/sys/parameters/querySourceSQL.do";
	//       }
 //alert(url);
 		$('#parentForm').form({ 
            url:url, 
			onSubmit: function(){
				//var dataBase = $("#description").combobox('getValue');
				//if(dataBase==''){
				//	$.messager.alert('失败', '执行语句不能为空！', 'error');
				//	return false;
			//	}
				//alert(1);
				
			//	return true;	            
			},    
			success:function(data){
			//	alert('data='+data);
		        var json = $.parseJSON(data);
		         if("query"==tag ){//查询
	              //alert(json.message);
		         // alert(data.message);
		       //  var data = data.replace("},","},^p"); 
		       //  alert(data);
		         $('#error').html(data+"</br></br>");
	           //$('#error').html(json.message+"</br></br>");
           	    }else{
            	    	if(json.success){ 
            				$('#error').html(json.message+"</br></br>");
            				//$.messager.alert('成功', json.message, 'info');    	
						}
						else{
							$('#error').html(json.message+"</br></br>");
						   //  $.messager.alert('失败', json.message, 'error');
						}
           	    }
	               
			}   
	 });
 	//$('#parentForm').submit();	
}
	</script>
</head>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center" >
		<div id="fileEportW" class="easyui-panel" style="height:100%;"  >
		<form id="parentForm" method="post" enctype="multipart/form-data">
		    
									<div class="parametersSet clearfix"> 
		    	<label class="leftNameW" style="float:left;">数据源:</label>   
			    <input id="sourceId" class="easyui-combobox" name="sourceId" 
									data-options="valueField:'sourceTargetId',textField:'name'" /> 
		    </div>
		    <div class="parametersSet clearfix"> 
		    	<label class="leftNameW" style="float:left;">执行语句:</label>   
			    <textarea id="sql" name="sql" class="easyui-validatebox" style="width:810px;height:250px;border:1px solid #dadada;" data-options="validType:['description']"></textarea> 
		    </div>
		     <div class="parametersSet clearfix">
		    <button href="javascript:void(0)" class="easyui-linkbutton" id="submit2" onclick="submitForm('query')">查询</button>
		    &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
		    <button href="javascript:void(0)" class="easyui-linkbutton" id="submit3" onclick="submitForm('execute')">执行</button>
				 &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
		    <button href="javascript:void(0)" class="easyui-linkbutton" id="submit4" onclick="submitForm('export')">导出</button>

			 </div>
		    
		</form>
		
		<div class="margin-left" style="height: 650px;width:90%;overflow-x:auto;overflow-y:auto;">
	<div style="position:relative;" id="error">
	</div>
	
	
	    
		</div>
		
		
	</div>
	</div>		
</body>
</html>