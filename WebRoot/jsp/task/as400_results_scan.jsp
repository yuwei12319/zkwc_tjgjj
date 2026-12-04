<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<%String sourceTargetId = request.getParameter("sourceTargetId");%>
<!DOCTYPE html>
<html>
<html>
<head>
	<title>信息查看-数据用户</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript">
	$(function(){
		var toolbar = [{
			text:'查询',
			iconCls:'icon-search',
			handler:function(){alert('search')}
		}];
		
		function myLoader(param, success, error) {  
			var data = $("#myform").serialize();
		    var that = $(this);  
		    var opts = that.datagrid("options");  
		    if (!opts.url) {  
		        return false;  
		    }  
		  
		    $.ajax({  
	            type: opts.method,  
	            url: opts.url+"&"+data,  
	            data: param,  
	            dataType: "json",  
	            success: function (data) {  
	                //that.data().datagrid['cache'] = data;  
	                success(bulidData(data));  
	            },  
	            error: function () {  
	                error.apply(this, arguments);  
	            }  
	        }); 
		  
		    function bulidData(data) {  
		        var temp = $.extend({}, data);  
		        var tempRows = [];  
		        var start = (param.page - 1) * parseInt(param.rows);  
		        var end = start + parseInt(param.rows);  
		        var rows = data.rows;  
		        for (var i = start; i < end; i++) {  
		            if (rows[i]) {  
		                tempRows.push(rows[i]);  
		            } else {  
		                break;  
		            }  
		        }  
		  
		        temp.rows = tempRows;  
		        return temp;  
		    }  
		}  
		//数据用户
		$('#dataUserManager').datagrid({    
			url:'${pageContext.request.contextPath}/task/as400/getAs400MaskingResults.do?id=${param.taskId}',
			pageSize: 10,	
		   	pagination: true,    
		   	loader: myLoader,
		   	checkOnSelect: true,
		   	singleSelect:true,
		   	fitColumns:true,
		   	columns:[[
				{field:'JGFNAME',title:'文件名',width:'20%'},
				{field:'JGLNAME',title:'库名',width:'20%'},
				{field:'JGKSSJ',title:'处理开始时间',width:'25%'},
				{field:'JGJSSJ',title:'处理结束时间',width:'25%'},
				{field:'JGJLS2',title:'已处理记录数',width:'10%'}
		   	]],
			toolbar:"#tb"
		});
		
		//查询
		$("#search").click(function(){
			var url='${pageContext.request.contextPath}/task/as400/getAs400MaskingResults.do?id=${param.taskId}';
			$('#dataUserManager').datagrid({    
				url:url
			});
		});
		
		//检查
		$("#check").click(function(){
			onloading();
			var url='${pageContext.request.contextPath}/zx/As400/doCheck.do?id=${param.taskId}';
			$.ajax({  
	            type: "POST",  
	            url: url,  
	            data: null,  
	            dataType: "json",  
	            success: function (data) { 
	               $.messager.alert("成功",data.message,"info");
	               removeload();
	            },  
	            error: function (d) {  
	            	$.messager.alert("失败",data.message,"error");
	            	removeload();
	            }  
	        }); 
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
	</script>
	
</head>
<body class="easyui-layout">
	<div class="comeBackFr"><a href="./task_list.jsp">返回</a></div>
	<div region="center" class="tmcpCenter" >
		<div id="dataUserManager" title="AS400脱敏结果查看" style="height: 100%; width: 100%;"
				data-options="rownumbers:true,autoRowHeight:false,pagination:true,pageSize:10">
		</div>
		<div id="tb" class="clearfix" style="padding:5px;height:auto;display:none;">
			<form id="myform" method="post"  style="width:100%;float:left;">
				<div class="widthSearch" style="width:672px;position:relative;">
					<span class="toolSpan">
						<span class="toolName">文件名:</span>
						<input name="fileName" type="text" style="border:1px solid #dadada;">	
					</span>
					<span class="toolSpan">
						<span class="toolName">库名：</span>
						<input name="dbName" type="text" style="border:1px solid #dadada;">	
					</span>							
					<span class="toolSpan">
						<span class="toolName">开始时间:</span>				
						<input name="startDate" class="easyui-datebox" data-options="sharedCalendar:'#cc'">
					</span>	
					<span class="toolSpan">
						<span class="toolName">结束时间：</span>			
						<input name="endDate" class="easyui-datebox" data-options="sharedCalendar:'#cc'">
					</span>
					<span class="toolSpan" style="position:absolute;right:10px;bottom:0;width:130px;">
						<span class="toolName">
							&nbsp;
						</span>	
						<a id="search" href="javascript:void(0);" class="easyui-linkbutton">查&nbsp;询</a>		
						<a id="check" href="javascript:void(0);" class="easyui-linkbutton">校&nbsp;验</a>
					</span>
					<div id="cc" class="easyui-calendar"></div>
				</div>
			</form>
		</div>
	</div>	
</body>
</html>