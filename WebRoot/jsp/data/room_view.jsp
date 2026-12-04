<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
String ccc = request.getParameter("manual");
//System.out.println(ccc);
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>表空间查看</title>
    <%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/icon.css">
	<script type="text/javascript">
		$.ajaxSettings.async = false;//设置为同步
		var sourceTargetId='${param.sourceTargetId}';//源id
		
		$(function(){ 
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
		
			$('#dg').datagrid({    
			   	url:'${pageContext.request.contextPath}/data/hdst/spaceView.do?sourceTargetId='+sourceTargetId, 
			   	checkOnSelect: true,
				pageSize: 10,	
			   	pagination: true,    
			   	loader: myLoader,
			   	singleSelect:true,
			   	fitColumns:true,
			   	columns:[[
					{field:'tsName',title:'表空间名称',width:'20%'},
					{field:'tsTotal',title:'表空间总存储量(MB)',width:'20%'},
					{field:'tsUsed',title:'已使用量(MB)',width:'20%'},
					{field:'tsFree',title:'剩余量(MB)', width:'20%'},
					{field:'tsRate',title:'使用百分比情况(%)', width:'20%'}
			   	]]
			});
		});
	</script>
</head>
<body class="easyui-layout" id="scanEditWid">
	<div class="comeBackFr"><a href="javascript:;" onclick="javascript:history.back(-1);">返回</a></div>
	<div region="center" class="tmcpCenter" >
		<div id="dg" title="源管理-查看表空间" style="height: 100%; width: 100%;" data-options="
   												rownumbers:true,
	                							singleSelect:true,
	               						 		autoRowHeight:false,
	                							pagination:true,
	                							pageSize:10"></div>	
	</div>	
</body>
</html>