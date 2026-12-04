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
		var checkoutTableId = '${param.checkoutTableId}';
		var tableName='${param.tableName}';
		$('#desenCheckList').datagrid({
			title:tableName,
			url:'${pageContext.request.contextPath }/check/check/selectTableAllColumnsTask.do?checkoutTableId='+checkoutTableId,       
			checkOnSelect: true,
			singleSelect:true,
			remoteSort: true, 
   	        onSortColumn:alertColumn,
			pageList: [10, 20, 50],
			fitColumns:true,
		    columns:[[    
		    	{field:"ck",checkbox:"true",width:'6%'},
		    	{field:"maskingColId",title:"maskingColId",hidden:'true'},
				{field:'maskingColName',title:'列名',width:'10%',sortable:true},
				{field:'dataCountCheckout',title:'数据量校验',width:'10%'},
				{field:'dataDistinctCheckout',title:'去重数据量校验',width:'8%'},
				{field:'dataContent',title:'数据内容校验',width:'10%'},
				{field:'sourceCount',title:'源数据量',width:'10%',formatter:function(value){
					return value==-1?'--':value}},
				{field:'targetCount',title:'目标数据量',width:'10%',sortable:true,formatter:function(value){
						return value==-1?'--':value}},
				{field:'distinctColSourceCount',title:'源去重后数据量',width:'11%',sortable:true,formatter:function(value){return value==-1?'--':value}},
				{field:'distinctColTargetCount',title:'目标去重后数据量',width:'10%',sortable:true,align:'center',formatter:function(value){return value==-1?'--':value}},
				{field:'notMask',title:'未脱敏',width:'10%',sortable:true,align:'center',
					formatter:function(value,row,index){
							return '<a class="taskLink" href="javascript:;" onclick="fieldError('+value+',\''+row.maskingColId+'\')">'+value+'</a>'
					}
				}
		    ]], 
			toolbar:"#tb"
		});
	})
	function fieldError(value,maskingColId){
		if(value==0){
			return false;
		}else{
			$('#errorFieldWin').window({    
				    width:460,    
				    height:400,
				    title:'未脱敏内容 ',
				    constrain:true,
				    minimizable:false,
					maximizable:false,
					collapsible:false,
				    inline:true,
				    shadow:true,    
				    modal:true,
				    closed:false
			});
	      	$("#errorFieldWin").window('open');
	      	$('#errorFieldWin').window('center');
			$("#errorFieldTb").datagrid({
					//title:,
					url:'${pageContext.request.contextPath }/check/check/selectValueBymaskingColId.do?maskingColId='+maskingColId,    
					checkOnSelect: true,
					singleSelect:true,
					remoteSort: true, 
	    	    	fitColumns:true,
				    columns:[[    
				    	{field:"ck",checkbox:"true",width:100,hidden:true},
						{field:'colContent',title:'内容',width:180},
				    ]] 
			});
		}
	}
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
		<div class="comeBackFr"><a id="returnlevel" href="#" onclick="javascript:history.back(-1);">返回</a></div>
		<div id="desenCheckList" title="执行结果-详情" style="width:100%;height:100%;"
											data-options="rownumbers:true,
   												checkOnSelect: true,
	                							singleSelect:true,
	               						 		autoRowHeight:false,
	                							pagination:true,
	                							pageSize:10">
          
	    </div>
	</div>
	<div id="errorFieldWin">
		<div id="errorFieldTb" style="height: 100%; width: 100%;" data-options="
		   												rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							pagination:true,
			                							pageSize:10,fitColumns:true">
		</div>
	</div>	
</body>
</html>