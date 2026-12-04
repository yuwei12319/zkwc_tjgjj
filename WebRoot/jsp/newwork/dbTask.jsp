<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path;
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<title>中恒华瑞数据管理系统</title>
<link rel="stylesheet" type="text/css" href="<%=basePath%>/jsframe/easyui/themes/default/easyui.css"> 
<link rel="stylesheet" type="text/css" href="<%=basePath%>/jsframe/easyui/themes/base.css"> 
<script type="text/javascript" src="<%=basePath%>/jsframe/jquery/jquery-1.8.0.min.js"></script>
<script type="text/javascript" src="<%=basePath%>/jsframe/easyui/jquery.easyui.min.js"></script>
<script type="text/javascript" src="<%=basePath%>/jsframe/easyui/locale/easyui-lang-zh_CN.js"></script>
<script type="text/javascript" src="<%=basePath%>/jsframe/jquery/ajaxfileupload.js"></script>
<script type="text/javascript" src="<%=basePath%>/jsframe/jquery/map.js"></script>	
<script type="text/javascript" src="<%=basePath%>/jsframe/jquery/tools.js"></script>
<link rel="stylesheet" type="text/css" href="<%=basePath%>/themes/mystyle.css">
<link rel="stylesheet" type="text/css" href="<%=basePath%>/themes/icon.css">
<script type="text/javascript">
var taskTypeMap =new Map();//获取数据字典参数对应的值
taskTypeMap.put("0","导出");
taskTypeMap.put("1","导入");
var taskStatusMap = new Map();//获取数据字典参数对应的值
taskStatusMap.put("0","失败");
taskStatusMap.put("1","完成");
taskStatusMap.put("2","执行中");
taskStatusMap.put("3","等待执行");
$(document).ready(function(e) { 
    //导入按钮
    $("#importBtn").click(function(){
    	var taskName=$("#taskNameI").val();
    	var ipI=$("#ipI").val();
    	var portI=$("#portI").val();
    	var serviceNameI=$("#serviceNameI").val();
    	var dbUser=$("#dbUserI").val();
    	var dbPassword=$("#dbPasswordI").val();
    	var toUser=$("#toUser").val();
    	var client=$("#clientI").val();
    	var fromUser=$("#fromUser").val();
    	var path=$("#fileToUpload").combotree("getValue");
    	if(taskName==""){
    		$.messager.alert('提示','任务名称不能为空!','error');
    		return ;
    	}
    	if(ipI==""){
    		$.messager.alert('提示','IP地址不能为空!','error');
    		return ;
    	}
    	if(portI==""){
    		$.messager.alert('提示','端口不能为空!','error');
    		return ;
    	}
    	if(serviceNameI==""){
    		$.messager.alert('提示','服务名不能为空!','error');
    		return ;
    	}
    	if(dbUser==""){
    		$.messager.alert('提示','用户名不能为空!','error');
    		return ;
    	}
    	if(dbPassword==""){
    		$.messager.alert('提示','密码不能为空!','error');
    		return ;
    	}
    	if(fromUser==""){
    		$.messager.alert('提示','从用户不能为空!','error');
    		return ;
    	}
    	if(toUser==""){
    		$.messager.alert('提示','到用户不能为空!','error');
    		return ;
    	}
    	if(client==""){
    		$.messager.alert('提示','ORACLE客户端不能为空!','error');
    		return ;
    	}
    	if(oracle_home_imp_select==""){
    		$.messager.alert('提示','ORACLE_HOME不能为空!','error');
    		return ;
    	}
    	if(path==""){
    		$.messager.alert('提示','DMP文件导出路径不能为空!','error');
    		return ;
    	}
    	$.post("<%=path%>/dbAction.hr?method=import",{dbUser:dbUser,dbPassword:dbPassword,fromUser:fromUser,toUser:toUser,
    		serviceName:$("#serviceNameI").val(),
    		taskName:$("#taskNameI").val(),ip:$("#ipI").val(),port:$("#portI").val(),client:$("#clientI").val(),
    		oracle_home_imp_select:$("#oracle_home_imp_select").val(),path:path},function(data){
    			$.messager.alert("提示", data.message, "info", function(){
    				$('#addFileBox').window('close'); 
    				listTask();
    			});  
		},"JSON");
    	
    });
    
  //导出按钮
    $("#exportBtn").click(function(){
    	var dbUser=$("#dbUserE").val();
    	var dbPassword=$("#dbPasswordE").val();
    	var appUser=$("#appUserE").val();
    	var client=$("#clientE").val();
    	var oracle_home_exp_select=$("#oracle_home_exp_select").val();
    	if(dbUser==""){
    		$.messager.alert('提示','用户名不能为空!','error');
    		return ;
    	}
    	if(dbPassword==""){
    		$.messager.alert('提示','密码不能为空!','error');
    		return ;
    	}
    	if(appUser==""){
    		$.messager.alert('提示','导出用户名不能为空!','error');
    		return ;
    	}
    	if(client==""){
    		$.messager.alert('提示','ORACLE客户端不能为空!','error');
    		return ;
    	}
    	if(oracle_home_exp_select==""){
    		$.messager.alert('提示','ORACLE_HOME不能为空!','error');
    		return ;
    	}
    	$.post("<%=path%>/dbAction.hr?method=export",{taskName:$("#taskNameE").val(),ip:$("#ipE").val(),port:$("#portE").val(),serviceName:$("#serviceNameE").val(),
    		dbUser:$("#dbUserE").val(),dbPassword:$("#dbPasswordE").val(),appUser:$("#appUserE").val(),client:$("#clientE").val(),
    		oracle_home_exp_select:$("#oracle_home_exp_select").val()},function(data){
			$.messager.alert("提示", data.message, "info", function(){
				$('#addFileBox').window('close'); 
				listTask();	
			});  
		});
    });
  
  
    $("#search").click(function(){
		var url="<%=path%>/dbAction.hr?method=dbTaskPage&"+$("#myform").serialize();
		$('#fileTaskW').datagrid({ url:url});
		
	});
    $("#refresh").click(function(){
    	listTask();
	});
    

	$('#addSetTime,#exportTime').datebox({    
	    required:true   
	}); 
	
    $(".importFileBtn").click(function(){
		$(".leadingIn").show();
		$(".leadingOut").hide();
	});
	$(".exportFileBtn").click(function(){
		$(".leadingIn").hide();
		$(".leadingOut").show();
	});
	
	//新建任务
	$("#createTask").click(function(){
		$("#dbUserI").val("");
    	$("#dbPasswordI").val("");
    	$("#dbUserE").val("");
    	$("#dbPasswordE").val("");
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/sinohuarui/controller/querySelectOption.do", 
			data:{},
			async: false,
			dataType:"json",
			success:function(data){
					if(false==data.success){
		        		$.messager.alert('提示信息', data.message, 'error');
		        		return false;
		        	}
					$("#oracle_home_exp_select").append();
		        	$(data).each(function(i,obj){
		        		$("#addFileBox").show();
		        		$("<option value='"+obj+"'>"+obj+"</option>").appendTo("#oracle_home_exp_select");
		        		$("<option value='"+obj+"'>"+obj+"</option>").appendTo("#oracle_home_imp_select");
		        	});			
			}
		});
		$('#addFileBox').window({    
		    width:780,  
		    height:400,
		    title:'创建任务',
		    inline:true,
		    shadow:true,    
		    modal:true,
		    constrain:true,
		    collapsible:false,
		    minimizable:false,
		    maximizable:false,
		    
		});
		$('#addFileBox').window('open');
		
	});
	
	listTask();
	
	$.post("<%=path%>/dbAction.hr?method=getPathDmpExp",{},function(data){
		$('#pathdmpexp1').html(data.pathdmpexp); 
	});
	
	$.post("<%=path%>/dbAction.hr?method=getPathLogExp",{},function(data){
		$('#pathlogexp1').html(data.pathlogexp); 
	});
	
	
}); 

/**
 * 任务列表
 */
function listTask(){
	$('#fileTaskW').datagrid({    
    	url:"<%=path%>/dbAction.hr?method=dbTaskPage", 
    	columns:[[
			{field:'ck',checkbox:true },
			{field:'id','title':'ID',hidden:'true'},
			{field:'taskId','title':'taskNo',hidden:'true'},
			{field:'taskName',title:'任务名称',width:'16%',formatter:function(value,row,index){return '<a class="taskLink" href="#">'+value+'</a>';}}, 
        	{field:'appUser',title:'用户',width:'10%'},
        	{field:'state',title:'状态',width:'7%',formatter:function(value,row,index){return taskStatusMap.get(value);}},
        	{field:'type',title:'类型',width:'7%',formatter:function(value,row,index){return taskTypeMap.get(value);}},
        	{field:'ip',title:'IP',width:'12%'},
        	{field:'startTime',title:'开始时间',width:'14%'},
        	{field:'endTime',title:'结束时间',width:'14%'},
        	{field:'timeDiffent',title:'执行时长',width:'10%',formatter:function(value,row,index){return timeformation(row);}},
        	{field:'id2',title:'操作',width:'10%',
        		formatter: function(value,row,index){
       		       //return '操作'; 
       		       var operation="<a class='iconMiddle' href='javascript:;' title=\"删除任务\" onclick=deleteTask("+row.id+")><img src='<%=basePath%>/themes/icons/cancel.png' /></a>&nbsp;&nbsp;&nbsp;"+
       		       "<a  charset='UTF-8' class='iconMiddle' onclick=showlog('"+row.logPath+"') title=\"浏览任务日志\" target='_blank'><img src='<%=basePath%>/themes/icons/view.png' /></a>";
       		       return operation;
        		}
        	}
	    	]],
	    	
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		//initButton(index,row);
	    		//toggleButton(index,row)
	    		
	    	}
    	
		});
	
}

/**
 * 删除任务
 */
function deleteTask(id){	
	$.messager.confirm('确认提示窗口', '确定删除此数据?', function(r){
        if (r){
        	$.post("<%=path%>/dbAction.hr",{method:"deleteTask",id:id},function(data){
        		listTask();
        	});
        };
    });
	
}
/**
 * 关闭创建窗口
 */
function closeCreateWin(){
	$('#addFileBox').window('close');
}

function showlog(path){
	window.open("<%=path%>/dbAction.hr?method=logContentShow&path="+path);
}

</script>
</head>
   <body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div id="fileTaskW" title="文件任务" style="width:100%;height:100%"

												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		    </div>
		    <div id="tb" style="padding:5px;height:auto">
				<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
					<div style="width:800px;" class="toolSelSe">
						<span class="toolSpan">
							<label for="taskName">
							任务名称:
							</label>
							<input name="taskName" class="easyui-validatebox" type="text"
								style="width: 150px;" />
						</span>
						<span class="toolSpan">
							<label for="status">
								类型:
							</label>
								<select class="easyui-combobox" name="taskType" style="width:50px;">  
								    <option value="">全部</option>
								    <option value="1">导入</option>
								    <option value="0">导出</option>   
								</select> 
						</span>
						<span class="toolSpan">
							<label for="status">
								状态:
							</label>	
								<select class="easyui-combobox" name="taskState" style="width:50px;">  
								    <option value="">全部</option>
								    <option value="1">完成</option>
								    <option value="2">执行中</option>
								    <option value="3">等待执行</option>
								</select>					
						</span>												
						<span class="toolSpan">
							<label for="startTime">
								开始时间:
							</label>
							<input name="startTime" type="text" class="easyui-datebox"/>
						</span>
						<span class="toolSpan">
							<label for="endTime">
								结束时间:
							</label>
							<input name="endTime" type="text" class="easyui-datebox" />
						</span>
						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>
					</div>
				</form>
				<div>
					<a href="javascript:void(0);" id="createTask" class="easyui-linkbutton" iconCls="icon-add" plain="true">新增</a>
					<a href="javascript:void(0);" id="refresh" class="easyui-linkbutton" iconCls="icon-reload" plain="true">刷新</a>
				</div>
			</div>
		</div>
		
		<!-- 创建文件任务3-15 -->
		<div id="addFileBox"  class="tmcpLayout" title="创建任务" style="display:none;">
			<div class="parametersSet clearfix">
				 <dl class="clearfix parameterDl">
				    <dt>执行方式:</dt>
				   	<dd>
			    		<label class="marginRight importFileBtn"><input name="addFileStyle" type="radio" />导入</label>
			    		<label class="exportFileBtn"><input name="addFileStyle" type="radio" />导出</label>
			    	</dd>
				 </dl>	 	
			</div>
			<!-- 导入参数 -->
			<div class="leadingIn"  style="display:none;">
				<div class="parametersSet clearfix">
					<dl class="clearfix parameterDl">
					    <dt></dt>
					   	<dd style="width:596px;">
				    		<div class="clearfix">
				    			
					    		<div class="fileExportDl clearfix">
					    			<dl class="clearfix parameterDl">
									    <dt>任务名称:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="taskNameI" type="text" data-options="required:true" value="新导入数据任务"/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
					    			<dl class="clearfix parameterDl">
									    <dt>IP地址:例如 172.20.13.44</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="ipI" type="text" value=""/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>端口:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="portI" type="text" value="1521"/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>服务名:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="serviceNameI" type="text" value="orc10"/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
					    			<dl class="clearfix parameterDl">
									    <dt>用户名:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="dbUserI" type="text" data-options="required:true" value=""/>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>密码:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="dbPasswordI" type="password" data-options="required:true" value=""/>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
		<!-- 							 <dl class="clearfix parameterDl">
									    <dt>ORACLE客户端:</dt>
									   	<dd class="clearfix">
								    		<select class="easyui-validatebox" id="clientI" data-options="required:true">
											    <option value="ORACLE10">ORACLE10</option>
											    <option value="ORACLE11">ORACLE11</option>
											</select>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>ORACLE_HOME:</dt>
									   	<dd class="clearfix">
								    		<select class="easyui-validatebox" id="oracle_home_imp_select" data-options="required:true">
											</select>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl> -->
									 <dl class="clearfix parameterDl">
									    <dt>从用户:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="fromUser" data-options="required:true" type="text" value=""/>
								    	</dd>
									 </dl>
									 
									 <dl class="clearfix parameterDl">
									    <dt>到用户:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="toUser" type="text" data-options="required:true" value=""/>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>导入文件:</dt>
									   	<dd class="clearfix">
								    		<input id="fileToUpload" class="easyui-combotree" data-options="url:'<%=path%>/dbAction.hr?method=fileTree'" style="width:100%">
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
					    		</div>
				    		</div>
				    	</dd>
					</dl>	
				</div>
				<div class="submitButton">
					<button href="javascript:void(0);" class="easyui-linkbutton linkbuttonFront" id="importBtn">导入</button>
					<button href="javascript:void(0);" class="easyui-linkbutton" onclick="closeCreateWin()">取消</button>
				</div>	
			</div>
			<!-- 导出参数 -->
			<div class="leadingOut"  style="display:none;">
				<div class="parametersSet clearfix">
					<dl class="clearfix parameterDl">
					    <dt></dt>
					   	<dd style="width:596px;">
				    		<div class="clearfix">
				    			
					    		<div class="fileExportDl clearfix">
					    			<dl class="clearfix parameterDl">
									    <dt>任务名称:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="taskNameE" type="text" data-options="required:true" value="新导出数据任务"/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
					    			<dl class="clearfix parameterDl">
									    <dt>IP地址:例如 172.20.13.44</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="ipE" type="text" value=""/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>端口:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="portE" type="text" value="1521"/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>服务名:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="serviceNameE" type="text" value="orc10"/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									  
					    			<dl class="clearfix parameterDl">
									    <dt>用户名:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="dbUserE" type="text" data-options="required:true" value=""/>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>密码:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="dbPasswordE" type="password" data-options="required:true" value=""/>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>导出用户名:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="appUserE" type="text" data-options="required:true" value=""/>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
			<!-- 						 <dl class="clearfix parameterDl">
									    <dt>ORACLE客户端:</dt>
									   	<dd class="clearfix">
								    		<select class="easyui-validatebox" id="clientE" data-options="required:true">
											    <option value="ORACLE10">ORACLE10</option>
											    <option value="ORACLE11">ORACLE11</option>
											</select>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>ORACLE_HOME:</dt>
									   	<dd class="clearfix">
								    		<select class="easyui-validatebox" id="oracle_home_exp_select" data-options="required:true">
											</select>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl> -->
									 <dl class="clearfix parameterDl" style="width:100%;">
									    <dt>DMP导出路径:</dt>
									   	<dd class="clearfix">
								    		<span id="pathdmpexp1"></span>
								    		<!-- <input class="easyui-validatebox" id="pathdmpexp" type="text" value="/"/>
						    				<span class="inputRequired">*</span> -->
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl"  style="width:100%;">
									    <dt>LOG导出路径:</dt>
									    <dd class="clearfix">
									    	<span id="pathlogexp1"></span>
								    	</dd> 
									 </dl>
					    		</div>
				    		</div>
				    	</dd>
					</dl>	
				</div>
				<div class="submitButton">
					<button href="javascript:void(0);" class="easyui-linkbutton linkbuttonFront" id="exportBtn">导出</button>
					<button href="javascript:void(0);" class="easyui-linkbutton" onclick="closeCreateWin()">取消</button>
				</div>	
			</div>
		</div>
</body>
</html>