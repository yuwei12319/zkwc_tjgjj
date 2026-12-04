<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>脱敏校验</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script>
	$(function(){
		/*表格数据的显示*/
			$('#desenCheckList').datagrid({
				url:'${pageContext.request.contextPath }/check/check/selectTableAllColumnsTask.do?checkoutTableId='+checkoutTableId,    
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
			    	{field:"ck",checkbox:"true",width:100},
					{field:'scanTaskName',title:'列名',width:180,sortable:true,formatter:function(value,row,index){
					return '<a class="taskLink" href="./desensitization_check_detail.jsp?' +
        				'taskId='+row.id+'&taskType='+row.taskType+'&dataBase='+row.dataBase+'">'+value+'</a>' }},
					{field:'sourceId',title:'源表用户',width:120},
					{field:'sourceName',title:'开始时间',width:180,sortable:true},
					{field:'templateName',title:'结束时间',width:120,sortable:true},
					{field:'threadCount',title:'结果',width:120,sortable:true,align:'center'}
			    ]],    
				toolbar:"#tb",
		    	onSelect : function(index,row){
		    		initButton(index,row);
		    		toggleButton(index,row)
		    		
		    	}
			});
	})
		//17-5-23 qsf  页面排序 
	function alertColumn(sort, order) {
		//  alert(sort+'-'+order);  
		$("#taskList").datagrid("reload");
	}

	function strSort(a, b) {
		var a1 = parseInt(a);
		var b1 = parseInt(b);
		if (a1 > 0 && b1 > 0) {
			return a1 > b1 ? 1 : -1;
		}
		return (a + '').localeCompare(b + '') > 0 ? 1 : -1;
	}

	function numberSort(a, b) {
		if (a == "") {
			a = 0;
			if (b == 0) {
				return -1;
			}
		}
		if (b == "") {
			b = 0;
			if (a == 0) {
				return 1;
			}
		}
		var number1 = parseFloat(a);
		var number2 = parseFloat(b);
		return (number1 > number2 ? 1 : -1);
	}

	function timeSort(a, b) {
		a = a.split('/');
		b = b.split('/');
		if (a[2] == b[2]) {
			if (a[0] == b[0]) {
				return (a[1] > b[1] ? 1 : -1);
			} else {
				return (a[0] > b[0] ? 1 : -1);
			}
		} else {
			return (a[2] > b[2] ? 1 : -1);
		}
	}
	</script>
</head>
<body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div class="comeBackFr"><a id="returnlevel" href="#" onclick="window.location.href='./desensitization_check.jsp'">返回</a></div>
			<div id="desenCheckList" title="执行结果" style="width:100%;height:100%;"
												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		    </div>
		</div>	
	</body>
</html>