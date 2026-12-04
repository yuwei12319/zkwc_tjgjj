<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<% String tableId=request.getParameter("tableId");%>
<html>
	<head>
	<title>列任务</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	var taskTypeMap= getmap("taskStatus");//获取数据字典参数对应的值
	var tableId = "<%=tableId%>";

	$(function(){	
	
	$('#columnList').datagrid({    
    	url:'${pageContext.request.contextPath}/task/column/getTableColumnsTaskListByTableId.do?tableId='+tableId,
    	columns:[[
			{field:'ck',checkbox:true },
			{field:'columnId',title:'列id',hidden:'true'},
			{field:'seq',title:'列序号',width:'6%'},
			{field:'columnName',title:'列名',width:'20%'},  
        	{field:'dataType',title:'值类型',width:'10%'},
			{field:'bussineType',title:'业务类型',width:'6%',
				formatter:function(value,row,index){
					return value=='MOVE' ? '迁移':'脱敏';
			}},
			{field:'pkFlag',title:'是否主键',width:'8%'},   
        	{field:'nullable',title:'是否允许为空',width:'8%'},
        	{field:'securityRuleName',title:'脱敏策略',width:'10%'},
        	{field:'description',title:'描述',width:'10%'},
        	{field:'disableStatus',title:'禁用状态',width:'8%',
        		formatter:function(value,row,index){
						if(row.disableStatus=='1'){
								return '禁用'
							}
							if(row.disableStatus=='0'){
								return '启用'
							}}
        	},
        	{field:'operate',title:'脱敏对比',width:'8%',align:'center',
        		formatter: function(value,row,index){
        			if('MOVE'==row.bussineType){
        				return null;
        			}else{
        			   var colId=row.columnId;
        		       var operation="<a class='iconMiddle' href='javascript:;' title=\"脱敏对比\" onclick=compareMask(\'"+colId+"\')><img src='${pageContext.request.contextPath}/themes/icons/contrast.png' /></a>";
        		       return operation;
        			}
        		}
        	}
    	]]
	}); 
	

	$("#search").click(function(){
		var url="${pageContext.request.contextPath}/table/task/getTabTaskPageByContition.do";
		$('#myform').form({ 
			url:url, 
			success:function(data){
				var jsonObj = $.parseJSON(data); 
				$("#columnList").datagrid('loadData',jsonObj); 								     
			}    
		});
	});

});
			function off(columnId){
				$.ajax({
				   cache: true,
					type: "POST",
					url:"${pageContext.request.contextPath}/task/column/modColumnStatus.do?columnId="+columnId+"&status=1",
					dataType:"json",
					success: function(data) {
						//$("#statusId").html('<a href="javascript:void(0)" onclick="on(\''+tableId+'\')">启用</a>');	
						$('#columnList').datagrid('reload');				
					 }
				});
		}
		
		
		function on(columnId){
			$.ajax({
			   cache: true,
				type: "POST",
				url:"${pageContext.request.contextPath}/task/column/modColumnStatus.do?columnId="+columnId+"&status=0",
				dataType:"json",
				success: function(data) {
					//$("#statusId").html('<a href="javascript:void(0)" onclick="off('+tableId+')">禁用</a>');	
					$('#columnList').datagrid('reload');
				 }
			});
		}
		
		function compareMask(columnId){
			$.ajax({
			    cache: true,
				type: "POST",
				url:"${pageContext.request.contextPath}/task/column/checkCompare.do?tableId="+tableId,
				dataType:"json",
				success: function(data) {
					if("ok"==data.message){
						$('#columnCompare').datagrid({    
					   		url:'${pageContext.request.contextPath}/task/column/compareCol.do?tableId='+tableId+'&columnId='+columnId,
							pageSize: 10,	
					   		pagination: true,    
					   		loader: myLoader,
					   		checkOnSelect: true,
					   		singleSelect:true,
					   		fitColumns:true,
					   		columns:[[
						        {field:'masking',title:'脱敏前',width:'50%'},
						        {field:'masked',title:'脱敏后',width:'50%'}
					   		]]
						});
						$('#compareCol').window('open');
				      	$('#compareCol').window('center');
					}else{
						$.messager.alert('失败', data.message, 'error');
					}
				}
			});
		}
		
		function myLoader(param, success, error) {  
		    var that = $(this);  
		    var opts = that.datagrid("options");  
		    if (!opts.url) {  
		        return false;  
		    }  
		  
		    var cache = false;  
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
</script>
</head>
<body class="easyui-layout">	

		<div class="tmcpCenter" data-options="region:'center'">
			<div class="comeBackFr">
				<a href="javascript:;" onclick="javascript:history.back(-1);">返回</a>
			</div>
			<div id="columnList" title="执行管理-详细进度-表详情显示" style="height: 100%; width: 100%;"
				data-options="
    												rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:false
		                							">

		    </div>
		</div>
		
		<div id="compareCol" region="center" class="easyui-window" style="width:700px;height:300px;overflow-x:hidden;display:none;"
			data-options="title:'脱敏对比',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true">
			<div id="columnCompare" style="height: 100%; width: 100%;"
					data-options="rownumbers:true,autoRowHeight:false,
	          							pagination:true,pageSize:10">
			</div>	
		</div>	
</body>
</html>