<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>脱敏数据-文件对比</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<style>
    .datagrid-header-row td{background-color:#36C0DA;color:#fff}
</style>
	<script type="text/javascript">
	var taskType = '${param.taskType}';
	var tableId = '${param.tableId}';
	var dataBase = '${param.dataBase}';
	//type_id chinese_name english_name company_name chinese_id
	
		
	$(function(){
		function formatterStyler (value, row, index) {
            return 'color:#FF0000';
         }
		var columns = new Array();
		$.ajax({
			    // cache: true,
				type: "get",
		    	url:'${pageContext.request.contextPath}/table/task/getTableExamineTitle.do?tableId='+tableId+'&dataBase='+dataBase+'&taskType='+taskType, 
				async: false,
				dataType:"json",
				success: function(data) {
		       //  var columnNames = data.message.split(',');
			        //根据首行数据创建columns配置  
			             $.each(data, function(i, v) {  
			                var column = {};  
			                var title = i;
			                column["title"] = i;//我这里默认用键值做title，一般可以根据键值自定义  
			                column["width"] = '20%';  
			                column["field"] =  i;//数据的键值就是field  
			                column["align"] = "center";  
			               // alert((v=='MASK')+'--*****-'+v);
			                if(v=='MASK'){
								column["title"]="<font color='red'>"+i+"</font>" ;
			                	column["styler"]=formatterStyler ;
								}
			                columns.push(column);//放入定义数组  
			        });   
			     
				}
		});
		
		$('#tableExamine').datagrid({    
	    	url:'${pageContext.request.contextPath}/table/task/getTableExamine.do?tableId='+tableId+'&dataBase='+dataBase+'&taskType='+taskType, 
	    	singleSelect:false,
	    	fitColumns:true,
	    	//iconCls:'icon-edit',
	    	remoteSort: true, 
	    	pagination:true,
	    	pageList: [10, 20, 50],
	    	columns:[columns]
		});
		
	});
</script>
</head>
<body class="easyui-layout">
		<div class="comeBackFr">
		<a href="javascript:;" onclick="javascript:history.back(-1);">返回</a>
	</div>
	<div id="tableExamine" title="执行管理-执行进度-数据查看"   style="height:100%;width:100%;" data-options="rownumbers:true,">
</body>
</html>