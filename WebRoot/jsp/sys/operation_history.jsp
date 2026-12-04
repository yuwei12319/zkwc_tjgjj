<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>

<html>
  <head>
  		<title>操作历史记录</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
	    <%@include file="/jsp/public/dictUtil.jsp" %>
	    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
		<script type="text/javascript">
		
			var taskStatus= getmap("taskStatus");//脱敏任务状态
			var scanTaskStaus= getmap("scanRunStatus");//扫描任务状态
			var taskType = getmap("taskType");//任务类型
		$(function(){
			var type='${param.type}';
			$('#operationHistory').datagrid({    
		    	url:'${pageContext.request.contextPath}/sys/operation/getTaskHistoryByContition.do?pid=-1&taskId=${param.taskId}', 
		    	singleSelect:true,
		    	fitColumns:true,
		    	//iconCls:'icon-edit',
		    	pagination:true,
		    	pageList: [10, 20, 50],
		    	columns:[[
					{field:'ck',checkbox:true},
					{field:'id','title':'id',hidden:'true'},
					{field:'taskMode','title':'taskMode',hidden:'true'},
					{field:'taskName','title':'任务名称',width:'13%',
						formatter:function(value,row,index){
							if(type=='scan' || row.taskType=='PRETREATMENT'){	
								return value;
							}else{
								return '<a href=./operation_history1.jsp?' +
										'operationId='+row.id +'>' +value+ '</a>';
							}
						}},
					{field:'status','title':'任务状态',width:'13%',
						formatter:function(value,row,idnex){
							if(row.taskMode=='1'){return taskStatus.get(value);}
							if(row.taskMode=='2'){return scanTaskStaus.get(value);}
						}
					},
					{field:'taskType','title':'任务类型',width:'13%',
						formatter:function (value,row,index){
							if(value=='DB_STRUCTRUE_MIGRATE'){
								return '库结构迁移';
							}else if(value=='PRETREATMENT'){
								return '预处理';
							}else{
								return taskType.get(value);
							}
						}},
					{field:'startDate','title':'开始时间',width:'13%'},
					{field:'endDate','title':'结束时间',width:'13%'},
					{field:'sumTotal','title':'总数',width:'13%'},
					{field:'completeTotal','title':'完成数',width:'13%'}
				]],
				'toolbar':"#tb"
			});
            if(type=='scan'){
               $("#operationHistory").datagrid('hideColumn', 'taskType');
               $("#operationHistory").datagrid('hideColumn', 'sumTotal');
               $("#operationHistory").datagrid('hideColumn', 'completeTotal');
            }else{
                $("#operationHistory").datagrid('showColumn', 'taskType');
                $("#operationHistory").datagrid('showColumn', 'sumTotal');
                $("#operationHistory").datagrid('showColumn', 'completeTotal');
            }
			var url ='';//切换任务类型
		/*	$('#taskMode').combobox({
				onChange : function(){
					var taskMode = $('#taskMode').combobox('getValue');
					if(taskMode==''){
			        	var json = [{code:'',value:'--请选择--'}]
			        	$('#taskType').combobox('select',json[0].code);
			        	$('#taskType').combobox('loadData',json);
			        	return;
					}
					if(taskMode=='1'){
						url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskStatus';
					}
					if(taskMode=='2'){
						url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=scanRunStatus';
					}
					if(taskMode=='3'){
						
					}
					//任务状态
					$.ajax({
						type:"POST",
				        url:url,
				        dataType:"json",
				        success: function(data) {
				        	data.unshift({code:'',value:'--请选择--'});
				        	$('#taskType').combobox('loadData',data);
				        }
					});
				}
			})*/
			//任务类型
		/*	$.ajax({
				type:"POST",
		        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskMode',
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#taskMode').combobox('loadData',data);
		        	var json = [{code:'',value:'--请选择--'}];
		        	$('#taskType').combobox('loadData',json);
		        }
			});*/
 			//条件查询
			$('#search').click(function(){
				$('#operationHistory').datagrid({url:'${pageContext.request.contextPath}/sys/operation/getTaskHistoryByContition.do?'+$("#myform").serialize()});
			});
		});	
		function returnLevel(){
			var type ='${param.type}'
			if(type=='task'){
				$("#ret").attr("href","../task/task_list.jsp");
			}else{
				$("#ret").attr("href","../conf/scan_conf.jsp");
			}
		}
		</script>
  </head>
  <body class="easyui-layout">
	<div class="comeBackFr"><a id="ret" href="#" onclick="returnLevel()">返回</a></div>	
	<div class="tmcpCenter" region="center" >		
			<div id="operationHistory" title="历史记录" style="height: 100%; width: 100%;" data-options="
	   												rownumbers:true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10,fitColumns:true,">
		    </div>	
		    <div id="tb" style="padding:5px;height:auto">
				<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
					<input class="easyui-validatebox" type="text" id="taskId" name="taskId" style="display: none;" value=<%=request.getParameter("taskId")%>>
					<input class="easyui-validatebox" type="text" id="pid" name="pid" style="display: none;" value="-1">
					<div style="width:880px;" class="toolSelSe">
						<span class="toolSpan">
							<label for="eventCode">
							任务名称:
							</label>
							<input name="taskName" class="easyui-validatebox" type="text"
								style="width: 150px;" />
						</span>	
					<!--  	<span class="toolSpan">
							<label for="eventCode">
							任务类型:
							</label>
							<input name="taskMode" id="taskMode" class="easyui-combobox" type="text"
								data-options="valueField:'code',textField:'value',panelHeight:'auto'"  />
						</span>	
						<span class="toolSpan">
							<label for="eventCode">
							任务状态:
							</label>
							<input name="taskType" id="taskType" class="easyui-combobox" type="text"
								data-options="valueField:'code',textField:'value',panelHeight:'auto'"/>
						</span>		-->																					
						<span class="toolSpan">
							<label for="startDate">
								开始时间:
							</label>
							<input name="startDate" type="text" class="easyui-datebox"/>
						</span>
						<span class="toolSpan">
							<label for="endDate">
								结束时间:
							</label>
							<input name="endDate" type="text" class="easyui-datebox" />
						</span>					
						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>					
					</div>
				</form>		    
		    </div>			
	</div>  
  </body>
</html>
