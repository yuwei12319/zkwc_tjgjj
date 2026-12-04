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
	<script>		
	$(function(){
		var toolbar = [{
			text:'查询',
			iconCls:'icon-search',
			handler:function(){alert('search')}
		}];
		
		function myLoader(param, success, error) {  
		    var that = $(this);  
		    var opts = that.datagrid("options");  
		    if (!opts.url) {  
		        return false;  
		    }  
		  
		    var cache = that.data().datagrid.cache;  
		    if (!cache) {  
		        $.ajax({  
		            type: opts.method,  
		            url: opts.url,  
		            data: param,  
		            dataType: "json",  
		            success: function (data) {  
		                that.data().datagrid['cache'] = data;  
		                success(bulidData(data));  
		            },  
		            error: function () {  
		                error.apply(this, arguments);  
		            }  
		        });  
		    } else {  
		        success(bulidData(cache));  
		    }  
		  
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
		var sourceTargetId = $("#sourceTargetId").val();
		$('#dataUserManager').datagrid({    
		   	url:'${pageContext.request.contextPath}/data/manager/getDataUser.do?sourceTargetId='+sourceTargetId ,
			pageSize: 10,	
		   	pagination: true,    
		   	loader: myLoader,
		   	checkOnSelect: true,
		   	singleSelect:true,
		   	fitColumns:true,
		   	columns:[[
				{field:'sourceTargetId',title:'ID',hidden:true},
				{field:'dataUserName',title:'用户名',width:'18%'
					,formatter:function(value,row,index){
						return view(value,row,index);
					}},
		       	{field:'dataUserState',title:'用户状态',width:'16%'},
		        {field:'userTableSpace',title:'用户默认表空间',width:'14%'},
		        {field:'userTempTableSpace',title:'用户默认临时表空间',width:'16%'},
		        {field:'tableSpaceSize',title:'表空间大小(M)',width:'18%'}
		   	]]
		});
	/*用户组添加操作图标*/
	function view(value, row, index) {  
		return '<a href="data_table.jsp?sourceTargetId='+row.sourceTargetId+'&userName='+row.dataUserName+'">'+row.dataUserName+'</a>'
	} 
		
	});
	</script>	
</head>
<body class="easyui-layout">
	<div class="comeBackFr"><a href="./data_manager.jsp">返回</a></div>
	<input id ="sourceTargetId" name="sourceTargetId" value=<%=sourceTargetId%> type="hidden">
	<div region="center" class="tmcpCenter" >
		<div id="dataUserManager" title="信息查看-数据用户" style="height: 100%; width: 100%;"
				data-options="
										rownumbers:true,
           						 		autoRowHeight:false,
            							pagination:true,
            							pageSize:10">
		</div>	
	</div>	
</body>
</html>