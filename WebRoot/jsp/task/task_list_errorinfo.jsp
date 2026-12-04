<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<% String taskId=request.getParameter("taskId");%>
<html>
	<head>
	<title>任务管理</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript">
	var taskIds = "<%=taskId%>";
	var taskTypeMap = getmap("taskType");//获取数据字典参数对应的值
		$.ajaxSettings.async = false;
	var taskStatusMap = getmap("taskStatus");//获取数据字典参数对应的值
	$(function(){	
		$('#taskList').datagrid({    
    ///	url:'${pageContext.request.contextPath}/task/task/getTaskPage.do', 
    	url:'${pageContext.request.contextPath}/task/task/getTaskErrorinfoByTaskId.do?taskId='+taskIds, 
    	remoteSort: true, 
    	onSortColumn:alertColumn,
    	columns:[[
        			{field:'tablename',title:'表名称',width:'8%',align:'center',sortable:true},
				{field:'tableowner',title:'表所有者',width:'6%',align:'center',sortable:true},	
				{field:'tmptablename',title:'临时表名称',width:'6%',align:'center',sortable:true},	  
				{field:'insertsql',title:'输入语句',width:'15%',align:'center',sortable:true},
				{field:'querysql',title:'查询语句',width:'15%',align:'center',sortable:true},
				{field:'threadcount',title:'线程数',width:'6%',align:'center',sortable:true},
				{field:'submitcount',title:'提交数',width:'4%',align:'center',sortable:true},
				{field:'submitbatch',title:'批量',width:'4%',align:'center',sortable:true},
				{field:'exceptioninf',title:'原因',width:'22%',align:'center',sortable:true},
				{field:'businessType',title:'类型',width:'3%',align:'center',sortable:true},
	        	{field:'creationDate',title:'日期',width:'12%',align:'center',sortable:true}
	    	]],
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		initButton(index,row);
	    		toggleButton(index,row)
	    		
	    	}
		});
		//加载状态
		$.ajax({			
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskStatus',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--全部--'});
	        	$('#status').combobox('loadData',data);
	        }
		});		
		//加载类型
		$.ajax({	
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskType',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--全部--'});
	        	$('#taskType').combobox('loadData',data);
	        }
		});
			
		$("#search").click(function(){
			var url="${pageContext.request.contextPath}/task/task/getTaskPage.do?"+$("#myform").serialize();
			$('#taskList').datagrid({ url:url});
		});

	
	

});
	function initButton(index,row){
		$("#pause").linkbutton("enable");
		$("#cease").linkbutton("enable");
		$("#resetRun").linkbutton("enable");
		$("#run").linkbutton("enable");
		$("#prement").linkbutton("enable");
		$("#delTask").linkbutton("enable");
		$("#maskway").linkbutton("enable");
	}
	//任务状态按钮处理
	function toggleButton(index,row){
		if(row.dataBase=='AS400'){
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
			$("#run").linkbutton("disable");
			$("#prement").linkbutton("disable");
		}
		if(row.taskType=='DB_STRUCTRUE_MIGRATE'){
			$("#prement").linkbutton("disable");//库结构迁移禁用预处理按钮
		}
		if(row.taskType=='DB_STRUCTRUE_MIGRATE'){
			$("#prement").linkbutton("disable");//库结构迁移禁用预处理按钮
		}
		if(row.status=='0'){//初始化
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
		}
		if(row.status=='1'){//预处理中
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
			$("#run").linkbutton("disable");
			$("#prement").linkbutton("disable");
			$("#delTask").linkbutton("disable");
			$("#maskway").linkbutton("disable");			
		}
		if(row.status=='2'){//预处理完成
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
		}
		if(row.status=='3'){//执行中
			$("#run").linkbutton("disable");
			$("#delTask").linkbutton("disable");
			$("#prement").linkbutton("disable");
			$("#maskway").linkbutton("disable");
			
		}
		if(row.status=='4'){//成功
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#run").linkbutton("disable");		
		}
		if(row.status=='6'){//暂停
			$("#pause").linkbutton("disable");
			$("#prement").linkbutton("disable");
			$("#delTask").linkbutton("disable");
			$("#maskway").linkbutton("disable");
		}
		if(row.status=='7'){//停止
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
		}		
		if(row.status=='9'){//完成有失败
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
		}
		if(row.status=='10'){//预处理失败
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
			$("#run").linkbutton("disable");
		}		
	}		
	  //17-5-23 qsf  页面排序 
     function alertColumn(sort,order){ 
     //  alert(sort+'-'+order);  
        $("#taskList").datagrid("reload");
     }  				
	//170607--脱敏任务错误信息
	function taskerrorinfo(value, row, index) {  
		    return '<a title="查看" href="${pageContext.request.contextPath}/jsp/task/task_list_errorinfo.jsp?taskId='+row.id+'" class="operate-icon icon-view"></a>';  
		} 		           
	</script>	
</head>
<body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
		<div class="comeBackFr">
				<a href="javascript:;" onclick="javascript:history.back(-1);">返回</a>
			</div>
			<div id="taskList" title="执行管理-任务进度-错误信息" style="width:100%;height:100%;"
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