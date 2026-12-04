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
			var checkoutTaskId = '${param.checkoutTaskId}';
			$('#desenCheckList').datagrid({
				url:'${pageContext.request.contextPath}/check/check/selectAllTableTask.do?checkoutTaskId='+checkoutTaskId,     
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
			    	{field:"ck",checkbox:"true",width:"10%"},
			    	{field:'checkoutTableId','title':'ID',hidden:'true'},
			    	{field:'tableName',title:'表名',width:'16%',sortable:true,
						formatter:function(value,row,index){
							return '<a class="taskLink" href="./desensitization_check_detail.jsp?' +
		        				'checkoutTableId='+row.checkoutTableId+'&tableName='+row.tableName+'">'+value+'</a>' }},
					{field:'sourceOwner',title:'源系统用户',width:"14%",sortable:true},
					{field:'targetOwner',title:'目标用户',width:"12%",sortable:true,align:'center'},
					{field:'uniqueColName',title:'唯一约束字段',width:"12%",sortable:true,align:'center'},
					{field:'startDate',title:'开始时间',width:"16%",sortable:true},
					{field:'endDate',title:'结束时间',width:"16%",sortable:true},
					{field:'status',title:'结果',width:"10%",sortable:true,align:'center',
						formatter:function(value,row,index){
							if(value=="0"){
								return '<span class="taskLink" href="javascript:;" style="color:#0884ED">初始化</span>'
							}else if(value=="1"){
								return '<span class="taskLink" href="javascript:;" style="color:#0884ED">正常</span>'
							}else{
								return '<span class="taskLink" href="javascript:;" style="color:#ff4f4f">不正常</span>'
							}
						
						}
					}
			    ]],    
				toolbar:"#tb"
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
	
	//导出模板
	function downloadTmp(){
		var id = '${param.checkoutTaskId}';
		$("#taskID").val(id);
		$("#downloadForm").submit();
	}
	</script>
</head>
<body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div class="comeBackFr"><a id="returnlevel" href="#" onclick="window.location.href='./desensitization_check.jsp'">返回</a></div>
			<div id="desenCheckList" title="脱敏校验-详情" style="width:100%;height:100%;"
												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		    </div>
		    <form id="downloadForm" method="post" action="${pageContext.request.contextPath}/check/check/downloadTmp.do" enctype="application/x-www-form-urlencoded">
				<input type="hidden" name="taskID" id="taskID" value="" /> 
			</form>
		    <div id="tb" style="padding:5px;height:auto">
				<a href="javascript:void(0);" onclick="downloadTmp();" class="easyui-linkbutton" iconCls="icon-out" plain="true">导出</a>
			</div>
		</div>	
	</body>
</html>