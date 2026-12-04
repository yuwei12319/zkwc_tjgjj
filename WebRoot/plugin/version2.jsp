<%@ page language="java" import="java.util.*,com.zhhr.entity.Users" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//System.out.println(basePath);
String  login_name = ((Users)session.getAttribute("user")).getUserLogin();
%>
<!DOCTYPE html>
<html lang="en">
<head>
<base href="<%=basePath%>">
	<meta charset="UTF-8">
	<title>脱敏管理系统</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
<script type="text/javascript">
    var v;
    var index = 1;
	$(function(){
	       var url='${pageContext.request.contextPath}/version/getVersionMessage.do';
	     
		
		$.ajax({
			//async:false,
			type:"get",
			url:url,
	        dataType:"json",
	        success: function(data) {
		        for(var i=0;i<data.length;i++){
			        var tmp;
			        if(i==0){
		        	    v = data[i].name;
		        	    tmp = v;
				        var count = data[i].lastUpdateDate.time;
			        	var date = new Date(count);
			       		var myDate = formatDate(date);
			        	$("#versionId").append("<h1 class=\"updateV\">"+data[i].name+"（版本"+myDate+"更新）"+"<a href='javascript:void(0)' title='编辑' onclick='editForm(\""+tmp+"\")'style='color:blue;text-decoration:underline' class='editBtn' >编辑</a>"+"</h1>");
//			        	$("#versionId").append("<h1 class=\"updateV\">"+data[i].name+"（版本"+myDate+"更新）"+"</h1>");
			        	$("#versionId").append("<div>");
			        	$("#versionId").append("<h3 class=\"characterTit\">产品功能</h3>");
			        	$("#versionId").append("<ul class=\"characterCont\">");
					}
			        if(v != data[i].name){
				        v = data[i].name;
				        tmp = v;
				        index = 1;
			        	var count = data[i].lastUpdateDate.time;
			        	var date = new Date(count);
			       		var myDate = formatDate(date);
			       		$("#versionId").append("<hr>");
			        	$("#versionId").append("<h1 class=\"updateV\">"+data[i].name+"（版本"+myDate+"更新）"+"<a href='javascript:void(0)' title='编辑' onclick='editForm(\""+tmp+"\")' style='color:blue;text-decoration:underline' class='editBtn'>编辑</a>"+"</h1>");
//			        	$("#versionId").append("<h1 class=\"updateV\">"+data[i].name+"（版本"+myDate+"更新）"+"</h1>");
			        	$("#versionId").append("<div>");
			        	$("#versionId").append("<h3 class=\"characterTit\">产品功能</h3>");
			        	$("#versionId").append("<ul class=\"characterCont\">");
				    }
			        $("#versionId").append("<li>"+(index++)+". "+data[i].functional+":  "+data[i].description+"；</li>");
						tmp = "";
				    }
		        $("#versionId").append("</ul></div>");
	        }
		});
		 function formatDate(now) { 
				var year=now.getFullYear(); 
				var month=now.getMonth()+1; 
				var date=now.getDate(); 
				var hour=now.getHours(); 
				var minute=now.getMinutes(); 
				var second=now.getSeconds(); 
				return year+"/"+month+"/"+date; 
	     }
		//继续添加按钮
		 $("#addVBtn").click(function(){
			 
			  var versionObj=$('<div class="doubleDes"><dl class="clearfix parameterDl">'+
			    		'<dt>产品功能:</dt>'+
			    		'<dd>'+
			    			'<input class="easyui-validatebox versionInput" type="text" name="functional"  data-options="required:true"/>  '+
			    			'<span class="inputRequired">*</span>'+
			    		'</dd> '+
			    	'</dl> '+
			    	'<dl class="clearfix parameterDl"> '+
			    		'<dt>功能描述:</dt> '+
			    		'<dd> '+
			    			'<input class="easyui-validatebox versionInput" type="text" name="description" data-options="required:true"/>  '+
			    			'<span class="inputRequired">*</span>'+
			    		'</dd> '+
			    		'<dd><a href="javascript:;" title="删除" class="operate-icon icon-cancel cancelBtn"></a></dd>'+
			    	'</dl></div>');
			 $("#versionBox").append(versionObj);
			 $(".versionInput").validatebox({required: true});
		 });
		//添加版本信息 
		 $("#addVerMess").click(function(){
			 var login = $("#loginName").val();
			 if(login!="ADMIN"){
				 $.messager.alert('提示信息', "权限不够,请联系管理员!", 'info');
				 return;
			 }
			 var hideInput=$('<dl class="clearfix parameterDl">'+
			    		'<dt>产品功能:</dt>'+
			    		'<dd>'+
			    			'<input class="easyui-validatebox versionInput" type="text" name="functional" data-options="required:true"/> '+
			    			'<span class="inputRequired">*</span> '+
			    		'</dd>'+
			    	'</dl>'+
			    	'<dl class="clearfix parameterDl">'+
			    		'<dt>功能描述:</dt>'+
			    		'<dd>'+
			    			'<input class="easyui-validatebox versionInput" type="text" name="description" data-options="required:true"/> '+
			    			'<span class="inputRequired">*</span>'+
			    		'</dd>'+
			    	'</dl>');
		      //版本号清空 ，为必填项 
			 $("#versionName").val("");
			 $("#versionName").validatebox({required: true});
			 //固定两个清除后添加 ，皆为必填项 
		     $(".basicInput").empty();
			 $(".basicInput").append(hideInput);
			 $(".basicInput .versionInput").validatebox({required: true});
			 $("#addConent").toggle();
			 //继续添加想清空 
			 $("#versionBox").empty();
			// $("#addConent input.versionInput").val("");
		 });
		 $("body").on("click","a.cancelBtn",function(){
			$(this).closest(".doubleDes").remove();
		});
	});

	/*提交表单*/
	function submitForm(){
        var url= '${pageContext.request.contextPath}/version/saveVersionMessage.do';
        $('#versionForm').form('submit', {    
        	url:url,    
            onSubmit: function(){    
        	var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}
					return isValid;	  
	            },    
            success:function(data){
	            	var json = $.parseJSON(data);  
                    if(json.success){ 
                    	 $("#addConent").hide();
						 $("#versionBox").empty();
						 $("#addConent input.versionInput").val("");
                    	 //$.messager.alert('提示信息', json.message, 'info');
                    	 document.location.reload();
					}
					else{
					     $.messager.alert('提示信息', json.message, 'error');
						 $("#addConent").hide();
						 $("#versionBox").empty();
						 $("#addConent input.versionInput").val("");
					}  
            }    
        }); 
  		
	}
	/* 编辑功能 */
	function editForm(temp){
	// alert(JSON.stringify(temp));
	//console.log(temp);
		var login = $("#loginName").val();
		 if(login!="ADMIN"){
			 $.messager.alert('提示信息', "权限不够,请联系管理员!", 'info');
			 return;
		 }
		//$(".basicInput .versionInput").validatebox({required: false});
	    $(document).scrollTop(0);
	    var url="${pageContext.request.contextPath}/version/getVersionMsgByName.do?name="+encodeURIComponent(temp);
	    //   alert(JSON.stringify(url));
		$.ajax({
			//async:false,
			type:"post",
	//		contentType : "application/json; charset=utf-8",
		    contentType : "application/x-www-form-urlencoded; charset=utf-8",
	        url:url,
	        dataType:"json",
	        success: function(data) {
	     //  alert(JSON.stringify(data));
	        	$(".basicInput").empty();
				$("#versionBox").empty();
		        $("#versionName").val(temp);
	        	for(var i=0;i<data.length;i++){
	        		  var versionObj=$('<div class="doubleDes"><dl class="clearfix parameterDl">'+
	  			    		'<dt>产品功能:</dt>'+
	  			    		'<dd>'+
	  			    			'<input class="easyui-validatebox versionInput" type="text" name="functional"  value="'+data[i].functional+'" data-options="required:true"/> '+
	  			    			'<span class="inputRequired">*</span>'+
	  			    		'</dd> '+
	  			    	'</dl> '+
	  			    	'<dl class="clearfix parameterDl"> '+
	  			    		'<dt>功能描述:</dt> '+
	  			    		'<dd> '+
	  			    			'<input class="easyui-validatebox versionInput" type="text" name="description" value="'+data[i].description+'" data-options="required:true"/>  '+
	  			    			'<span class="inputRequired">*</span>'+
	  			    		'</dd> '+
	  			    		'<dd><a href="javascript:;" title="删除" class="operate-icon icon-cancel cancelBtn"></a></dd>'+
	  			    	'</dl></div>');
	  			 $("#versionBox").append(versionObj);
	  			 $(".versionInput").validatebox({required: true});
	        	};
	        	$("#addConent").show();
	        }
		});
	}
</script>
</head>
<body>
	<div class="visionUpdate">  
		  <div>
		  	<div class="addMessDiv"><a id="addVerMess" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-add" plain="true">添加版本信息</a></div>
		  	<div id="addConent" class="tmcpLayout" style="background:#f2f2f2;">	    	
			    <form id="versionForm" method="post" enctype="application/x-www-form-urlencoded">
			     <input class="easyui-validatebox" type="text" id="loginName" name="loginName" value="<%=login_name %>"data-options="required:false" style="display:none;"/>   
			    <div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
			    		<dt>版本号:</dt>
			    		<dd>
			    			<input class="easyui-validatebox " style="width:400px;" id="versionName" type="text" name="name" data-options="required:true"/> 
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    </div>
			    <div class="parametersSet clearfix">   
				    <div class="basicInput">
				    	
				    </div>
			    	<div id="versionBox"></div>
			    </div>
			    <div class="addVersionBtn"><a id="addVBtn" href="javascript:;">继续添加</a></div>
			    </form>
			    <div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">保存</button>
				<!-- 	<button href="javascript:void(0)" class="easyui-linkbutton" onclick="cancelForm()">取消</button> -->
				</div>
		    </div>
		  </div> 
    	  <div class="versionNum"  id="versionId">
    	  	
    	  </div> 
    	  <!--  
    	  <div class="versionNum">
    	  	 <h1 class="updateV">V10.2版本（2017/02/14更新）</h1>
    	  	 <div>
    	  	 	<h3 class="characterTit">产品功能</h3>
    	  	 	<ul class="characterCont">
    	  	 		<li>1. 用户管理：用户组管理、用户管理；</li>
    	  	 		<li>2. 算法管理：算法管理、模板管理、密钥管理</li>
    	  	 	</ul>
    	  	 </div>
    	  </div> 	
    	 -->	 
	</div>    
</body>
</html>