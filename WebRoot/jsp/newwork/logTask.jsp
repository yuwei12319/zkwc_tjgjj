<%@ page language="java" import="java.util.*" pageEncoding="UTF-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path;
%>
<!DOCTYPE html>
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
<link rel="stylesheet" type="text/css" href="<%=basePath%>/themes/mystyle.css">
<link rel="stylesheet" type="text/css" href="<%=basePath%>/themes/icon.css">
<style type="text/css">
.toolSpan {
  display: inline-block;
  margin-right: 5px;
  margin-bottom: 10px;
}

</style>
<script type="text/javascript">
var taskStatusMap = new Map();//获取数据字典参数对应的值
var pathh = null;
taskStatusMap.put("0","失败");
taskStatusMap.put("1","完成");
taskStatusMap.put("2","执行中");
taskStatusMap.put("3","等待执行");
$(document).ready(function(e) { 
  	//提交日志文件处理按钮
    $("#submitBtn").click(function(){
    	var taskName=$("#taskName").val();
    	var userName=$("#userName").val();
    	var path1=pathh;
    	var keyValues=$("#keyValues").val();
    	var files = [];
    	$("input:checkbox[name='fils']:checked").each(function (index, item) {
	        files.push($(this).val());
        });
    	if(files.length == 0){
    		$.messager.alert('提示','选择文件不能为空!','error');
    		return ;
    	}
    	if(taskName==""){
    		$.messager.alert('提示','任务名称不能为空!','error');
    		return ;
    	}
    	if(userName==""){
    		$.messager.alert('提示','操作用户不能为空!','error');
    		return ;
    	}
    	if(keyValues==""){
    		$.messager.alert('提示','处理格式不能为空!','error');
    		return ;
    	}
    	if(path1==""){
    		$.messager.alert('提示','处理路径不能为空!','error');
    		return ;
    	}
    	
    	$.post("<%=path%>/logAction.hr?method=doReplace",{taskName:taskName,userName:userName,path1:path1,keyValues:keyValues,files:files},function(data){
			if(data.state==1){
				$.messager.alert("提示", data.message, "info", function(){
					$('#addFileBox').window('close'); 
					listTask();	
				});  
			}else{
				$.messager.alert('提示','处理失败!','error');
			}
    		
		});
    });
  
  
    $("#search").click(function(){
		var url="<%=path%>/logAction.hr?method=logTaskPage&"+$("#myform").serialize();
		$('#fileTaskW').datagrid({ url:url});
	});
    $("#refresh").click(function(){
    	listTask();
	});
    

	$('#addSetTime,#exportTime').datebox({    
	    required:true   
	}); 
	
	//新建任务
	$("#createTask").click(function(){
		$('#addFileBox').window({    
		    width:550,  
		    height:470,
		    title:'创建日志文件处理任务',
		    inline:true,
		    shadow:true,    
		    modal:true,
		    constrain:true,
		    collapsible:false,
		    minimizable:false,
		    maximizable:false,
		});
		$('#addFileBox').window('open');
		//路径下所有。log文件展示
		var path1 = pathh;
		$("#files").empty();
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/sinohuarui/controller/queryAllFiles.do", 
			data:{path1:path1},
			async: false,
			dataType:"json",
			success:function(data){
					if(false==data.success){
		        		$.messager.alert('提示信息', data.message, 'error');
		        		return false;
		        	}
					$('#files').append('<label for="all"><a id="all" href="javascript:;">全选</a></label><br/>');
		        	$('#files').append('<label for="none"><a href="javascript:;" id="none">全不选</a></label><br/>');
		        	$('#all').click(function(){
		        		$("[name=fils]:checkbox").attr("checked", true);
		        	});
		        	$('#none').click(function(){
		        		$("[name=fils]:checkbox").attr("checked", false);
		        	});
		        	$(data).each(function(i,obj){
		        		$('#files').append('<label for="auth0'+i+'"><input name="fils" id="auth0'+i+'" value="'+obj+'" title="'+obj+'" type="checkbox"><a title="'+obj+'" style=\'text-decoration:none;\'>'+obj+'</a></label><br/>');
		        	});			
			}
		});
	});
	
	listTask();
	
	$.post("<%=path%>/logAction.hr?method=getPath",{},function(data){
		$("#path1").html(data.path);
		pathh = data.path;
		//$("#path1").textbox("setValue", data.path);
	});
	
	//展示路径下所有文件
	$("#showFileTask").click(function(){
		var path1 = pathh;
		if(path1==""){
    		$.messager.alert('提示','操作路径不能为空!','error');
    		return ;
    	}
		$("#files").empty();
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/sinohuarui/controller/queryAllFiles.do", 
			data:{path1:path1},
			async: false,
			dataType:"json",
			success:function(data){
					if(false==data.success){
		        		$.messager.alert('提示信息', data.message, 'error');
		        		return false;
		        	}
					$('#files').append('<label for="all"><a id="all" href="javascript:;">全选</a></label><br/>');
		        	$('#files').append('<label for="none"><a href="javascript:;" id="none">全不选</a></label><br/>');
		        	$('#all').click(function(){
		        		$("[name=fils]:checkbox").attr("checked", true);
		        	});
		        	$('#none').click(function(){
		        		$("[name=fils]:checkbox").attr("checked", false);
		        	});
		        	$(data).each(function(i,obj){
		        		$('#files').append('<label for="auth0'+i+'"><input name="fils" id="auth0'+i+'" value="'+obj+'" title="'+obj+'" type="checkbox"><a title="'+obj+'" style=\'text-decoration:none;\'>'+obj+'</a></label><br/>');
		        	});			
			}
		});
	});
	//展示所有符合要求字段
	$("#checkKeyTask").click(function(){
		
    	var path1=pathh;
    	var keyCheckValues=$("#keyCheckValues").val();
    	var files=[];
    	var strs= new Array(); //定义一数组 
    	$("input:checkbox[name='fils']:checked").each(function (index, item) {
	        files.push($(this).val());
        });
    	if(path1==""){
    		$.messager.alert('提示','操作路径不能为空!','error');
    		return ;
    	}
    	if(keyCheckValues==""){
    		$.messager.alert('提示','查询格式不能为空!','error');
    		return ;
    	}
    	if(files.length == 0){
    		$.messager.alert('提示','选择文件不能为空!','error');
    		return ;
    	}
    	strs=keyCheckValues.split("#!#"); 
    	if(strs.length!=2){
    		$.messager.alert('提示','查询格式不正确!','error');
    		return ;
    	}
    	if(strs[0]==null||strs[0]==''||strs[0]==undefined){
    		$.messager.alert('提示','名称不能为空!','error');
    		return ;
    	}
    	if(strs[1]==null||strs[1]==''||strs[1]==undefined){
    		$.messager.alert('提示','分隔符不能为空!','error');
    		return ;
    	}
		$("#tables").empty();
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/sinohuarui/controller/queryAllContents.do", 
			data:{path1:path1,keyCheckValues:keyCheckValues,files:files},
			async: false,
			dataType:"json",
			success:function(data){
					if(false==data.success){
		        		$.messager.alert('提示信息', data.message, 'error');
		        		return false;
		        	}
		        	
		        	$(data).each(function(i,obj){
		        		$('#tables').append('<label for="auth0'+i+'"><a title="'+obj+'" style=\'text-decoration:none;\'>'+obj+'</a></label>');
		        	});			
			}
		});
		
		
	});
	
	
	//将满足要求的查询格式添加到处理格式中
	$("#addKeyTask").click(function(){
		var keyCheckValues=$("#keyCheckValues").val();
		var keyValues=$("#keyValues").val();
		if(keyValues==""){
			keyValues=keyCheckValues;
		}else{
			keyValues=keyValues+"\n"+keyCheckValues;
		}
		
		$("#keyValues").textbox("setValue", keyValues);
	});
	
}); 

/**
 * 任务列表
 */
function listTask(){
	$('#fileTaskW').datagrid({    
    	url:"<%=path%>/logAction.hr?method=logTaskPage", 
    	columns:[[
			{field:'id','title':'ID',hidden:'true'},
			{field:'taskId','title':'taskNo',hidden:'true'},
			{field:'taskName',title:'任务名称',width:'20%',formatter:function(value,row,index){return '<a class="taskLink" href="#">'+value+'</a>';}},
			{field:'userName',title:'操作用户',width:'10%'},
			{field:'path',title:'目录',width:'15%'},
			{field:'filesName',title:'文件名',width:'20%'},
			{field:'keyValues',title:'处理格式',width:'20%'},
        	{field:'state',title:'状态',width:'7%',formatter:function(value,row,index){return taskStatusMap.get(value);}},
        	{field:'startTime',title:'开始时间',width:'12%'},
        	{field:'endTime',title:'结束时间',width:'12%'},
        	{field:'timeDiffent',title:'执行时长',width:'8%',formatter:function(value,row,index){return timeformation(row);}},
        	{field:'id2',title:'操作',width:'10%',
        		formatter: function(value,row,index){
       		       //return '操作'; 
       		       var operation="<a class='iconMiddle' href='javascript:;' title=\"删除任务\" onclick=deleteLogTask("+row.id+")><img src='themes/icons/cancel.png' /></a>";
       		       return operation;
        		}
        	}
	    	]],
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		//toggleButton(index,row)
	    	}
		});
}

/**
 * 删除任务
 */
function deleteLogTask(id){	
	$.messager.confirm('确认提示窗口', '确定删除此数据?', function(r){
        if (r){
        	$.post("<%=path%>/logAction.hr",{method:"deleteLogTask",id:id},function(data){
        		listTask();
        	});
        }
    });
	
}
/**
 * 关闭创建窗口
 */
function closeCreateWin(){
	$('#addFileBox').window('close');
}
//秒转时间
function timeformation(row){
	if(row.startTime==null||row.endTime==null){
		return '';
	}
	var begintime_ms =Date.parse(new Date(row.startTime.replace(/-/g, "/")));
	var endtime_ms = Date.parse(new Date(row.endTime.replace(/-/g, "/"))); 
	var theTime = parseInt(endtime_ms-begintime_ms)/1000;// 秒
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


function initTableGMAL() {
    $("#dg_gmal").datagrid({
        url: "/Manager/PublishManager/ashx/MALOP.ashx?action=search",
        idField: 'MAL_ID', fit: false, fitColumns: true, singleSelect: true,
        width: 637, height: 280,
        rownumbers: true, nowrap: true, pagination: false,
        checkOnSelect: false, selectOnCheck: false,
        columns: [[

            { field: 'MAL_ZHName', title: '属性', width: 200, align: 'center' }
            ,
            { field: 'op1', title: ' 明细中显示：', width: 70, align: 'right' },
            {
                field: 'op11', title: '<input id=\"detailcheckbox\" type=\"checkbox\"  >', width: 30,
                formatter: function (value, rec, rowIndex) {
                    return "<input type=\"checkbox\"  name=\"PD\" value=\"" + rec.MAL_ID + "\" >";
                }
            },

            { field: 'op2', title: '列表中显示：', width: 70, align: 'right' },
            {
                field: 'op22', title: '<input id=\"listcheckbox\" type=\"checkbox\"  >', width: 30,
                formatter: function (value, rec, rowIndex) {
                    return "<input type=\"checkbox\"  name=\"PL\"   value=\"" + rec.MAL_ID + "\" >";
                }


            }
        ]],
        onLoadSuccess: function () {

            $("#detailcheckbox").unbind();
            $("#listcheckbox").unbind();
           
            $("input[name='PL']").unbind().bind("click", function () {
                //总记录数
                var totolrows = $("input[name='PL']").length;
                //选中的记录数
                var checkrows = $("input[name='PL']:checked").length;
                //全选
                if (checkrows == totolrows) {
                    $("#listcheckbox").attr("checked", 'checked');
                }
                else {
                    $("#listcheckbox").removeAttr("checked");
                }
                  
                
                $("#pllist").val("");
                var items = $("input[name='PL']:checked");
                var result = "";
                $.each(items, function (index, item) {

                    result = result + "|" + item.value;

                });
                $("#pllist").val(result);


            });
            $("input[name='PD']").unbind().bind("click", function () {

                //总记录数
                var totolrows = $("input[name='PD']").length;
                //选中的记录数
                var checkrows = $("input[name='PD']:checked").length;

                if (checkrows == totolrows) {
                    $("#detailcheckbox").attr("checked", 'checked');
                }
                else {
                    $("#detailcheckbox").removeAttr("checked");
                }

                $("#pdlist").val("");
                var items = $("input[name='PD']:checked");
                var result = "";
                $.each(items, function (index, item) {

                    result = result + "|" + item.value;

                });
                $("#pdlist").val(result);

            });

            //全选
            $("#detailcheckbox").click(function () {
                if ($(this).attr('checked') == 'checked') {
                    $("input[name='PD']").attr("checked", 'checked');
                } else {
                    $("input[name='PD']").removeAttr("checked");
                }

                $("#pdlist").val("");
                var items = $("input[name='PD']:checked");
                var result = "";
                $.each(items, function (index, item) {

                    result = result + "|" + item.value;

                });
                $("#pdlist").val(result);
            });
            $("#listcheckbox").click(function () {
                if ($(this).attr('checked') == 'checked') {
                    $("input[name='PL']").attr("checked", 'checked');
                } else {
                    $("input[name='PL']").removeAttr("checked");
                }

                $("#pllist").val("");
                var items = $("input[name='PL']:checked");
                var result = "";
                $.each(items, function (index, item) {

                    result = result + "|" + item.value;

                });
                $("#pllist").val(result);
            });

        }
    });
}
</script>
</head>
   <body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div id="fileTaskW" title="日志文件任务" style="width:100%;height:100%"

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
					<div style="width:1024px;" class="toolSelSe">
						<span class="toolSpan">
							<label for="taskName">
							任务名称:
							</label>
							<input name="taskName" class="easyui-validatebox" type="text"
								style="width: 150px;" />
						</span>
						<span class="toolSpan">
							<label for="status">
								状态:
							</label>	
								<select class="easyui-combobox" panelHeight="auto" name="taskState" style="width:50px;">  
								    <option value="">全部</option>
								    <option value="0">失败</option>   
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
					<a href="javascript:void(0);" id="createTask" class="easyui-linkbutton" iconCls="icon-add"  plain="true">新增</a>
					<a href="javascript:void(0);" id="refresh" class="easyui-linkbutton" iconCls="icon-reload" plain="true">刷新</a>
				</div>
			</div>
		</div>
		
		<!-- 创建文件任务3-15 -->
		<div id="addFileBox"  class="tmcpLayout" title="创建任务" style="display:none;">
			<div class="leadingIn">
				<div class="parametersSet clearfix">
					<dl class="clearfix parameterDl">
					   	<dd style="width:320px;">
				    		<div class="clearfix">
					    		<div class="fileExportDl clearfix">
					    			<dl class="clearfix parameterDl">
									    <dt>任务名称:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="taskName" type="text" data-options="required:true" value="新建日志文件处理任务"/>
						    				<span class="inputRequired">*</span>
								    	</dd>
									</dl>
									<dl class="clearfix parameterDl">
									    <dt>操作用户:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="userName" type="text" data-options="required:true" value="管理员"/>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 
									    <dt>文件目录:</dt>
									   	<dd class="clearfix" style="float: left;">
								    		<span id="path1"></span>
								    		<!-- <input class="easyui-validatebox" id="path" type="text" value="/"/>
						    				<span class="inputRequired">*</span> -->
								    	</dd>
								     </dl>
									 <dl class="clearfix parameterDl">
								    	<dt>路径操作:</dt>
								    	<dd>
								    		<a href="javascript:void(0);" id="showFileTask" class="easyui-linkbutton" plain="true" >根据路径查询</a>
										</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									 	<dt>文件选择:</dt>
									 	<div class="clearfix parameterDl allTabBox" id="files" style="width:317px;">
		   								</div>
		   								<span class="inputRequired">*</span>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>查询格式:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-textbox" id="keyCheckValues" multiline="true" style="width:320px;height:60px" value="名称#!#分隔符#&#">
						    				<span class="inputRequired">*</span>
								    	</dd>
								     
								    	<dt>格式说明:</dt>
								    	<dd class="clearfix" style="float: right;">名称#!#;#&# 表示按行查询“名称”开始到分隔符“;”之间的字符串.</dd>
								     </dl>
									 
								     <dl class="clearfix parameterDl">
								    	<dt>执行方式:</dt>
								    	<dd>
								    		<a href="javascript:void(0);" id="checkKeyTask" class="easyui-linkbutton" plain="true" >根据格式查询</a>
								    		<a href="javascript:void(0);" id="addKeyTask" class="easyui-linkbutton" plain="true" >添加处理格式</a>
										</dd>
									 </dl>
									 
									 <dl class="clearfix parameterDl">
									 	<dt>数据展示:</dt>
									 	<div class="clearfix parameterDl allTabBox" id="tables" style="width:317px;">
		   								</div>
									 </dl>
									 
									 <dl class="clearfix parameterDl">
									    <dt>处理格式:</dt>
									   	<dd class="clearfix">
								    		 <input class="easyui-textbox" id="keyValues" multiline="true" style="width:320px;height:60px" >
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
					    		</div>
				    		</div>
				    	</dd>
					</dl>	
				</div>
				<div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" id="submitBtn">提交</button>
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="closeCreateWin()">取消</button>
				</div>	
			</div>
		</div>
</body>
</html>