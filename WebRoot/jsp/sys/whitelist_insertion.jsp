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
	<title>白名单插入</title>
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

		//字段名 
		$.ajax({
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/tempClientInfo/getDescTable.do',
	        dataType:"json",
	        success: function(data) {
	        	var html='<option value="">--请选择--</option>';
	        	var whiteField="";
	        	for(var i=0;i<data.length;i++){
	        		if(data[i]=="ATTRIBUTE10"){
	        			whiteField="白名单十 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE9"){
	        			whiteField="白名单九 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE8"){
	        			whiteField="白名单八 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE7"){
	        			whiteField="白名单七 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE6"){
	        			whiteField="白名单六 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE5"){
	        			whiteField="白名单五 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE4"){
	        			whiteField="白名单四 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE3"){
	        			whiteField="白名单三 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE2"){
	        			whiteField="白名单二 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else if(data[i]=="ATTRIBUTE1"){
	        			whiteField="白名单一 ";
	        			html+=  '<option value="'+data[i]+'">'+whiteField+'</option>' ;
	        		}else{
	        			whiteField=data[i];
	        			html+=  '<option value="'+data[i]+'">'+data[i]+'</option>' ;
	        		}
	        	}
	        	$("#fieldName").append(html);
	        }
		});
		$("#filepathID").val(" ");
	});
	
	//提交表单
	function submitForm(){
				
		if($('#datasourceIdAndName').val()==""){
			$.messager.alert('提示信息', "数据源不能为空", 'error');
			return;
		}
		if($('#fieldName').val().trim()==""){
			$.messager.alert('提示信息', '字段名不能为空', 'error');
			return;  
		}
        var url="${pageContext.request.contextPath}/sys/tempClientInfo/insertTemp.do";
 		$('#whitelistInser').form('submit', { 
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
	
    //清空数据
	function truncateTable(){
        var url="${pageContext.request.contextPath}/sys/tempClientInfo/truncateTable.do";
 		$('#whitelistInser').form('submit', { 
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
		<div id="fileEportW" class="easyui-panel whitelistIn" style="height:100%;" title="白名单插入" >
		<form id="whitelistInser" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
			<div class="parametersSet clearfix">   
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">数据源:</label> 
			       <select  id="datasourceIdAndName" name="datasourceIdAndName" onChange="queryUsersName()"
			    			    class="textbox-text validatebox-text">
			       </select>
			       <span class="inputRequired">*</span>   
			    </div>
		    </div>
		    <div class="parametersSet clearfix"> 
		    	<label class="leftNameW" style="float:left;">SQL:</label>
		    	 <textarea name="sql" class="clearfix parameterDl allTabBox" id="sql"></textarea>   
		    </div>
		    <div class="parametersSet clearfix">   
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">表名:</label> 
			       <input class="easyui-validatebox" id="tableName" name="tableName" value="temp_client_info" />
			       <span class="inputRequired"></span>   
			    </div>
			    <div class="clearfix parameterDl">
			       <label class="leftNameW">字段名:</label> 
			       <select  id="fieldName" name="fieldName"
			    			    class="textbox-text validatebox-text">
			       </select>
			       <span class="inputRequired">*</span>   
			    </div>
		    </div>
		</form>
	    <div class="parametersSet clearfix">   
		    <div class="clearfix parameterDl">
		       <label class="leftNameW">&nbsp;</label> 
		       <a style="padding:4px 10px;" class="easyui-linkbutton" onclick="submitForm()">插入</a>
		       &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
		       <a style="padding:4px 10px;" class="easyui-linkbutton" onclick="truncateTable()">清空表数据</a>
		    </div>
	    </div>
		</div>
	</div>		
</body>
</html>