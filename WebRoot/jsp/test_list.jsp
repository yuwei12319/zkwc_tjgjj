<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
%>
<html>
	<head>
		<base href="<%=basePath%>">
		<title>用户管理</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<script type="text/javascript">
	$(function(){	
	var TOOL_BAR = [{
		id : 'view',
		text : '查看',
		iconCls : 'icon-tip',
		handler : function() {
			shortMenuOpen_grid(null, {
				name : 'view'
			})
		}
	}, {
		id : 'add',
		text : '增加',
		iconCls : 'icon-add',
		handler : function() {
			shortMenuOpen_grid(null, {
				name : 'add'
			})
		}
	}, {
		id : 'edit',
		text : '修改',
		iconCls : 'icon-edit',
		handler : function() {
			shortMenuOpen_grid(null, {
				name : 'edit'
			})
		}
	}, {
		id : 'del',
		text : '删除',
		iconCls : 'icon-remove',
		handler : function() {
			shortMenuOpen_grid(null, {
				name : 'del'
			})
		}
	}, {
		id : 'start',
		text : '启动流程',
		iconCls : 'icon-undo',
		handler : function() {
			shortMenuOpen_grid(null, {
				name : 'start'
			})
		}
	} ];
	

	$('#eventList').datagrid({    
    	url:'http://localhost:83/zkwc/web/user/all.do?'+$("#myform").serialize(), 
    	checkOnSelect: true, //如果为true，当用户点击行的时候该复选框就会被选中或取消选中
    	singleSelect:true,//如果为true，则只允许选择一行
    	columns:[[
			{field:'ck',checkbox:true },
			{field:'userName',title:'userName',width:'10%'},  
        	{field:'eventResource',title:'事件来源',width:'7%',formatter: function(value,row,index){ return ''; }},    
			{field:'eventSign',title:'事件标记',width:'7%',formatter:function(value,row,index){ return ''; }},   
        	{field:'eventType',title:'事件类别 ',width:'18%',formatter: function(value,row,index){return '';}},
        	{field:'eventHappenPlace',title:'事发地点',width:'15%'},
        	{field:'handleState',title:'自处理情况',width:'8%',formatter:function(value,row,index){ return ''; }},
        	{field:'illegalType',title:'违法主体类型',width:'8%',formatter: function(value,row,index){return ''; }},
        	{field:'recordTime',title:'登记时间',width:'12%'}
    	]],
    	'toolbar':TOOL_BAR
	}); 
	
			
			$("#search").click(function(){
				$('#eventList').datagrid({ url:'http://localhost:83/zkwc/web/user/all.do?'+$("#myform").serialize()});
				//$('#eventList').datagrid('reload');
			});
			function shortMenuOpen_grid(rowIndex, menuItem){
				if (menuItem.name == 'add') {
					window.location.href = "<%=path%>/enforce/event/event_showEvent.action?isModify=true";
				}
				if (menuItem.name == 'del') {
					var selectedArray = $('#eventList').datagrid('getSelections');  //返回被选择的行 
					var ids;
					$(selectedArray).each(function(index,obj){
						if(index==0){
							ids = obj.id;
						}else{
							ids = ids + ',' + obj.id;
						}
					})
					if(selectedArray.length>0){
					
					   //判断是否允许删除 进入流程的事件不能被删除
					   var event_state =selectedArray[0].eventState;
					   if("1"==event_state){
						   $.messager.alert('提示', '不能删除已提交的事件!', 'info');  //提示信息
						   return false;
					   }
					
						var str = selectedArray.length + '条数据将被删除,是否继续?';
						$.messager.confirm('提示',str,function(flag){
							if(flag){
								$.ajax({
		                			cache: true,
		                			type: "POST",
		                			url:"<%=path%>/enforce/event/event_delEvent.action?ids="+ids,
		                			async: false,
		                			dataType:"json",
		                			success: function(data) {
		                				if(data.success){ 
										    $.messager.alert('成功', '删除成功!', 'info');
										    $('#eventList').datagrid('reload');
									    }
		                			}
		            			});
		            
							}
						})
					}else{
						$.messager.alert('提示', '请至少选择一条记录!', 'info');  //提示信息 
					}
				}
				if (menuItem.name == 'edit') {
					var selectedArray = $('#eventList').datagrid('getSelections');  //返回被选择的行 
					
					if(selectedArray.length==1){

					   var event_state =selectedArray[0].eventState;
						if("1"==event_state){
						   $.messager.alert('提示', '不能修改已提交的事件!', 'info');  //提示信息
						   return false;
					   }
						
						window.location.href = "<%=path%>/enforce/event/event_showEvent.action?isModify=true&ids="+selectedArray[0].id;
					}else{
						$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息
					}
				}
				if (menuItem.name == 'view') {
					var selectedArray = $('#eventList').datagrid('getSelections');  //返回被选择的行 
					if(selectedArray.length==1){
						window.location.href = "<%=path%>/enforce/event/event_showEvent.action?isModify=false&ids="+selectedArray[0].id;
					}else{
						$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息
					}
				}
				if (menuItem.name == 'start') {
					var selectedArray = $('#eventList').datagrid('getSelections');  //返回被选择的行 
					if(selectedArray.length==1){
					  //判断是否允许启动流程 处理情况为未处理 事件状态为未提交的事件才可以提交进入流程
					   var handle_state=selectedArray[0].handleState;
					   var event_state =selectedArray[0].eventState;
					   if("0"!=handle_state){
						   $.messager.alert('提示', '请选择(自处理情况)未处理的事件!', 'info');  //提示信息
						   return false;
					   }
					   if("0"!=event_state){
						   $.messager.alert('提示', '请选择(提交状态)未提交的事件!', 'info');  //提示信息
						   return false;
					   }

						//启动流程实例
						    $.ajax({  
						        type: "post", 
						        cache: false,  
						        url: "<%=path%>/pcs_StartProcess!callProcess2.action",  
						        data: {'eventId':selectedArray[0].id},  
						        dataType: "text",  
						        success: function (data) {  
						           alert(data);
						           $('#eventList').datagrid('reload');
						        }  
						    });  
					}else{
						$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息
					}
				}
			}
	});		
	</script>
	</head>
	<body class="easyui-layout">
		<div data-options="region:'north',title:'事件查询',split:true"
			style="height: 140px; padding: 8px 15px;">
			<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
				<input type="hidden" name="event.recordPerson" value="<%=userId %>" />
				<div style="height: 30px;">
					<label for="eventCode">
						事件编号:
					</label>
					<input name="eventCode" class="easyui-validatebox" type="text"
						style="width: 150px;" />
					&nbsp;&nbsp;
					<label for="startDate">
						登记日期:
					</label>
					<input name="enforceStartDate" type="text" class="easyui-datebox" />
					<label for="endDate">
						至:
					</label>
					<input name="enforceEndDate" type="text" class="easyui-datebox" />
					&nbsp;&nbsp;
					<label for="communityCode">
						所属社区:
					</label>
					<input id="communityCode" class="easyui-combobox" name="event.communityCode"
						style="width: 100px;"
						data-options="valueField:'code',textField:'name',url:'<%=path%>/enforce/pub/community_getListCommunity.action'" />
				</div>
				<div style="height: 30px;">
					<label for="eventResource">
						事件来源:
					</label>
					<input id="eventResource" class="easyui-combobox"
						name="event.eventResource"
						data-options="panelHeight:'auto',valueField:'dictValue',textField:'dictName',
				url:'${pageContext.request.contextPath}/enforce/pub/dictionary_getChildDictionaryByDictCode.action?dictCode=event_resource'" />
					&nbsp;&nbsp;&nbsp;
					<label for="eventSign">
						事件标记:
					</label>
					<input id="eventSign" class="easyui-combobox" name="eventSign"
						data-options="panelHeight:'auto',valueField:'dictValue',textField:'dictName',
				url:'${pageContext.request.contextPath}/enforce/pub/dictionary_getChildDictionaryByDictCode.action?dictCode=event_sign'" />
					&nbsp;&nbsp;&nbsp;
					<label for="handleState">
						自处理情况:
					</label>
					<input id="handleState" class="easyui-combobox" name="handleState"
						data-options="panelHeight:'auto',valueField:'dictValue',textField:'dictName',
				url:'${pageContext.request.contextPath}/enforce/pub/dictionary_getChildDictionaryByDictCode.action?dictCode=handle_state'" />
				</div>
				<div style="height: 30px;">
					<label for="eventType">
						事件类型:
					</label>
					<select id="eventType" name="event.eventType"
						class="easyui-combotree" style="width: 200px;"
						data-options="url:'${pageContext.request.contextPath}/enforce/eventType/eventType_getEventTypeTree.action'"></select>
					&nbsp;&nbsp;&nbsp;
					<label for="illegalType">
						主体类型:
					</label>
					<input id="illegalType" class="easyui-combobox" name="illegalType"
						data-options="panelHeight:'auto',valueField:'dictValue',textField:'dictName',
				url:'${pageContext.request.contextPath}/enforce/pub/dictionary_getChildDictionaryByDictCode.action?dictCode=illegal_type'" />
					&nbsp;&nbsp;&nbsp;
					<label for="enforcePrimaryGroup">
						主执法组
					</label>
					<input id="enforcePrimaryGroup" class="easyui-combobox"
									name="event.enforcePrimaryGroup" style="width: 160px;"
									data-options="panelHeight:'auto',valueField:'dictValue',textField:'dictName',url:'${pageContext.request.contextPath}/enforce/pub/dictionary_getChildDictionaryByDictCode.action?dictCode=enforce_group'"
									/>
					<a id="search" class="easyui-linkbutton"
						data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
				</div>
			</form>
		</div>
		<div data-options="region:'center',title:'我登记的事件'"
			style="padding: 5px; background: #eee;">
			<div id="eventList" style="height: 100%; width: 100%;"
				data-options="
    												rownumbers:true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10"></div>

		</div>
	</body>
</html>