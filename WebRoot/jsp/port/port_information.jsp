<%@ page contentType="text/html;charset=utf-8" language="java"%>
 
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
String woNo = request.getParameter("woNo");
//String applyNo = new String(applyNo1.getBytes("ISO-8859-1"), "UTF-8");
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>基本信息</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/datagrid-transposedview.js"></script>

	<script type="text/javascript">
		$.ajaxSettings.async = false;//设置为同步
		var taskStatusMap= getmap("scanRunStatus");//获取数据字典参数对应的值
		var methodMap=getmap("method");
		var scanResultsdata = [];
		var flag = false;
		var woNoo = '<%=woNo%>';
		var taskTypeMap = getmap("taskType");//获取数据字典参数对应的值
		var taskStatusMap = getmap("taskStatus");//获取数据字典参数对应的值
		//校验
		$.extend($.fn.validatebox.defaults.rules, {
			number: {
				validator: function (value, param) {
					return /^\+?(0|[1-9][0-9]*)$/.test(value);
				},
				message: '请输入数字',
			},
			name: {
				validator: function(value, param){
					return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
				},
				message: '名称不能含有特殊字符',
			},
			maxLength: {
				validator: function(value, param){
					return  30 >= value.length;
				},
				message: '输入内容不能超过30个字符'
			},
			noChinese:{
				validator: function(value, param){
					return /^[^\u4E00-\u9FA5]+$/.test(value);
				},
				message: '不能输入中文'
			},
			description:{
				validator: function(value, param){
					return  300 >= value.length;
				},
				message: '输入内容不能超过300个字符'
			}
		});
		$(function(){
			//基本信息表格
			$('#dgExcel').datagrid({
				view:transposedview,
				url:'${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfo.do?woNo='+woNoo+'&woTaskId= ',   
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
					{field:'woNo',title:'工单ID',width:'100%',sortable:true,align:'center'},
					{field:'woParentNo',title:'父工单ID',width:'100%',sortable:true,align:'center'},
					{field:'woStatus',title:'工单状态',width:'100%',sortable:true,align:'center'},
					{field:'title',title:'标题',width:'100%',sortable:true,align:'center'},
					{field:'applyCompany',title:'申请者公司',width:'100%',sortable:true,align:'center'},
					{field:'applyPerson',title:'申请者',width:'100%',sortable:true,align:'center'},
					{field:'dataExpCompany',title:'数据导出者公司',width:'100%',sortable:true,align:'center'},
					{field:'dataExpGroup',title:'数据导出者组',width:'100%',sortable:true,align:'center'},
					{field:'dataExpPerson',title:'数据导出者',width:'100%',sortable:true,align:'center'},
					{field:'dealCompany',title:'处理者公司',width:'100%',sortable:true,align:'center'},
					{field:'dealGroup',title:'处理者组',width:'100%',sortable:true,align:'center'},
					{field:'dealPerson',title:'处理者',width:'100%',sortable:true,align:'center'},
					{field:'type',title:'类别',width:'100%',sortable:true,align:'center'},
					{field:'subType',title:'子类',width:'100%',sortable:true,align:'center'},
					{field:'project',title:'项目',width:'100%',sortable:true,align:'center'},
					{field:'explain',title:'说明',width:'100%',sortable:true,align:'center'},
					{field:'flagEncrypt',title:'是否脱敏',width:'100%',sortable:true,align:'center'},
					{field:'flagSuccessEncrypt',title:'是否脱敏成功',width:'10%',sortable:true,align:'center'},
					{field:'saveDate',title:'录入日期',width:'100%',sortable:true,align:'center'},
					{field:'attribute1',title:'信息确认结果',width:'100%',sortable:true,align:'center'},
					{field:'attribute2',title:'脱敏发送结果',width:'100%',sortable:true,align:'center'},
					{field:'sendDate',title:'发送日期',width:'100%',sortable:true,align:'center'},
					{field:'attribute3',title:'处理状态',width:'100%',sortable:true,align:'center'}
					]]  
			});
			//关联表表格
			$('#dgExcelcont').datagrid({
				url:'${pageContext.request.contextPath}/portinfo/portinfo/getWoTaskPage.do?woNo='+woNoo+'&taskId= ',   
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
                     {field:'taskId',title:'关联任务ID',width:'35%'},
                     {field:'taskName',title:'关联脱敏任务名称',width:'30%'},
                     {field:'taskType',title:'任务类型',width:'20%',formatter:function(value,row,index){
        				if(value=='DB_STRUCTRUE_MIGRATE'){
        					return '库结构迁移';
        				}
        				return taskTypeMap.get(value);
        			}},
        			{field:'attribute1',title:'任务状态',width:'15%',formatter:function(value,row,index)
        		{return taskStatusMap.get(value);}}
              //       {field:'操作',title:'操作',width:'20%',align:'center',
	          //           formatter: function(value,row,index){
	          		       //return '操作'; 
	          //		       var taskId = row.id;
	          //		       var operation="<a class='iconMiddle' href='javascript:;' title=\"删除\" onclick=modTask(\'"+row.taskType+"\',\'"+row.dataBase+"\')><img src='${pageContext.request.contextPath}/themes/icons/cancel.png' /></a>";
	          		      // operation+='<a href="${pageContext.request.contextPath}/jsp/sys/operation_history.jsp?taskId='+taskId+'&type=task">历史记录</a>';
	          //		       return operation;
	          //			 }
              //       }
					]],
				onClickRow:function(){
					var selectedExcel=$('#dgExcelcont').datagrid('getSelections');
					var applyTableIdCon = selectedExcel[0].applyTableId;
					$('#excelDetails').window({    
					    width:800,    
					    height:400,
					    title:'脱敏任务明细',
					    inline:true,
					    constrain:true,
					    shadow:true,    
					    modal:true,
					    minimizable:false,
					    maximizable:false,
					    collapsible:false,
					});
					$('#excelDetailsTop').datagrid({
						view:transposedview,
						//参数不能重定位，只能继续用参数applyName传递值
						url:'${pageContext.request.contextPath}/portinfo/portinfo/getApplyTable.do?applyNo='+applyNoo+'&applyTableId='+applyTableIdCon+' ',   
						checkOnSelect: true,
						singleSelect:true,
						remoteSort: true, 
		    	        onSortColumn:alertColumn,
						pageList: [10, 20, 50],
						fitColumns:true,
					    columns:[[    
							{field:'tableName',title:'任务名称',width:'100%' },
							{field:'tableOwner',title:'脱敏源',width:'100%'},
							{field:'applyTableId',title:'目标',width:'100%'},
							{field:'saveTime',title:'开始时间',width:'100%'},
							{field:' ',title:'结束时间',width:'100%'},
							{field:'  ',title:'任务状态',width:'100%'}
			//				{field:'destroyType',title:"过期数据销毁方式",width:'100%'}
						]] 
					});
					$('#excelDetailsTb').datagrid({
						url:'${pageContext.request.contextPath}/portinfo/portinfo/getApplyColAll.do?applyNo='+applyNoo+'&applyTableId='+applyTableIdCon+' ',   
						checkOnSelect: true,
						singleSelect:true,
						remoteSort: true, 
		    	        onSortColumn:alertColumn,
						pageList: [10, 20, 50],
						fitColumns:true,
					    columns:[[    
							{field:'code',title:'表名称',width:'20%'},
							{field:'dbCode',title:'表所有者',width:'20%'},
							{field:'disName',title:'目标表所有者',width:'20%'},
							{field:'dataType',title:'业务类型',width:'20%'},
							{field:'maskRule',title:'脱敏方式',width:'20%'}
						]] 
					});
				}
			});
			
		});
		//秒转时间
		function timeformation(value){
			if(value==''){
				return '';
			}
			var theTime = parseInt(value);// 秒
			var theTime1 = 0;// 分
			var theTime2 = 0;// 小时
				if(theTime > 60) {
					theTime1 = parseInt(theTime/60);
					theTime = parseInt(theTime%60);
					if(theTime1 > 60) {
		            	theTime2 = parseInt(theTime1/60);
		            	theTime1 = parseInt(theTime1%60);
		            }
	    		}
	        var result = ""+parseInt(theTime)+"秒";
	        if(theTime1 > 0) {
	        	result = ""+parseInt(theTime1)+"分"+result;
	        }
	        if(theTime2 > 0) {
	        	result = ""+parseInt(theTime2)+"小时"+result;
	        }
	    	return result;
		}
	function reload(){
		$('#dg').datagrid('reload');
		initButton('','');
	}
	
	//17-5-25 qsf  排序
	 function alertColumn(sort,order){ 
     //  alert(sort+'-'+order);  
        $("#taskList").datagrid("reload");
     } 
     
     function addWoTask(){ 
     //	if(confirm("重新增加关联任务将删除原关联任务，是否继续？")){
     		var url="./add_task_list.jsp?woNo="+woNoo;
			location.href = url;
     //	};
     }
     //清楚关联任务
     function delWoTask(){ 
     	var str = "删除原关联任务，是否继续？";
     		$.messager.confirm('提示',str,function(flag){
	  				if(flag){
		  				$.ajax({
						    cache: true,
							type: "POST",
							url:'${pageContext.request.contextPath}/portinfo/portinfo/delWoTask.do?woNo='+woNoo,
								
							async: false,
							dataType:"json",
							success: function(data) {
								if(data.success){ 
									$.messager.alert('提示', data.message , 'info'); 
								}else{
									$.messager.alert('提示', data.message , 'error'); 
								}
								location.href="port_information.jsp?woNo= "+woNoo;
							}
						});
	  				}
	  			});
     }
	</script>
</head>
<body class="easyui-layout tmcpLayout">
	<div region="north" style="height:36px;border-top:0;">
		<a class="easyui-linkbutton"  plain="true" href="./import_port.jsp?" style="margin:4px 2px;">返回</a>
		<a class="easyui-linkbutton"  plain="true" href="javascript:void(0)" onclick="delWoTask()" style="margin:4px 2px;">清除关联任务</a>
		<a class="easyui-linkbutton"  plain="true" href="javascript:void(0)" onclick="addWoTask()" style="margin:4px 2px;">增加关联任务</a>
	</div>
	<div class="tmcpCenter" region="center" style="width:50%">
		<div id="dgExcel" title="基本信息"  style="height: 100%; width: 100%;"
		data-options="
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
	</div>
	<div class="tmcpCenter" region="east" style='width:48%'>
		<div id="dgExcelcont" title="关联任务"  style="height: 100%; width: 100%;"
		data-options="
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
	</div>
	
</body>
</html>