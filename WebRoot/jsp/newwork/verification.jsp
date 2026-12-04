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
<script type="text/javascript">
	$(document).ready(function(e) { 
		var taskStatusMap = new Map();//获取数据字典参数对应的值
		taskStatusMap.put("0","失败");
		taskStatusMap.put("1","完成");
		taskStatusMap.put("2","执行中");
		taskStatusMap.put("3","等待执行");
		$('#fileTaskW').datagrid({    
			url:'<%=path%>/dbAction.hr?method=dbTaskPage&taskType=0', 
			columns:[[
				{field:'taskId',title:'文件名',width:'26%'},  
				{field:'appUser',title:'导出用户',width:'10%'}, 
				{field:'dbUser',title:'数据库用户',width:'10%'},  
				{field:'autoRadomCode',title:'随机码',width:'19%'},  
				{field:'state',title:'状态',width:'10%',formatter:function(value,row,index){return taskStatusMap.get(value);}},
				{field:'verifyCode',title:'校验码',width:'25%'}
				]],
				'toolbar':"#tb",
				onSelect : function(index,row){
					//initButton(index,row);
					//toggleButton(index,row)
				}
		});
		
		
		//校验文件按钮
	    $("#verificationBtn").click(function(){
	    	 var f = document.getElementById("fileToUpload").files;  
	    	 if(f.length==0){
   	     		$.messager.alert('提示',"请您选择校验文件!",'error');
   	     		return false;
   	    	 }
	    	 
   	 		 var lastModifedDate=f[0].lastModifiedDate;//上次修改时间 
   	 		 var fileName=f[0].name;//名称
   	      	 // 判断文件类型
   	    	 var type=(fileName.substr(fileName.lastIndexOf("."))).toLowerCase();;//类型
   	    	 if(type!=".dmp"&&type!=".DMP"){
   	     		$.messager.alert('提示',"您上传图片的类型不符合(.dmp)!",'error');
   	     		return false;
   	    	 }
   	    
   	    	$.post("<%=path%>/dbAction.hr",{method:"verifyFile",fileName:fileName,lastModifyTime:lastModifedDate.getTime()},function(data){
   	    		if(data.state==0){
   	    			$("#verificWin").window({    
   		   	 		    width:300,  
   		   	 		    height:280,
   		   	 		    title:'校验',
   		   	 		    inline:true,
   		   	 		    shadow:true,    
   		   	 		    modal:true,
   		   	 		    constrain:true,
   		   	 		    collapsible:false,
   		   	 		    minimizable:false,
   		   	 		    maximizable:false
   		   	 		});
   	    			$(".mistakeMess").html(data.message);
   		   	 		$("#verificWin").window("open");
   	    		}else{
   	    			$.messager.alert("提示", "校验成功!", "info", function () {
   	    				$("#addFileBox").window({    
   	    				    width:700,  
   	    				    height:400,
   	    				    title:'任务详细信息',
   	    				    inline:true,
   	    				    shadow:true,    
   	    				    modal:true,
   	    				    constrain:true,
   	    				    collapsible:false,
   	    				    minimizable:false,
   	    				    maximizable:false,
   	    				    
   	    				});
   	    				$("#taskName").val(data.task.taskName);
   	    				$("#ip").val(data.task.ip);
   	    				$("#port").val(data.task.port);
   	    				$("#serviceName").val(data.task.serviceName);
   	    				$("#sid").val(data.task.sid);
   	    				$("#dbUser").val(data.task.dbUser);
   	    				$("#dbPassword").val(data.task.dbPassword);
   	    				$("#appUser").val(data.task.appUser);
   	    				
   	   		   	 		$("#addFileBox").window("open");
   	    	        });
   	    		}
   	    		
        	},"json");
   	    	 
	         return ;
	    });
	    
	}); 
	/**
	 * 关闭校验结果窗口
	 */
	function closeVerifiWin(id){
		$('#'+id).window('close');
	}
</script>
</head>
   <body class="easyui-layout" id="verificationTask">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div id="fileTaskW" title="文件任务" style="width:100%;height:100%"

												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		    </div>
		    <div id="tb" style="padding:10px 5px;height:auto">				
				<input id="fileToUpload" type="file" size="60" name="fileToUpload" style=" display: none"/>
				<a href="javascript:void(0);"  class="easyui-linkbutton"  plain="true"  onclick="$('#fileToUpload').click();">浏览</a>
				<a href="javascript:void(0);"  class="easyui-linkbutton"  plain="true" id="verificationBtn">校验</a>
			</div>
		</div>
		<div id="verificWin" style="display:none;">
			<p class="verificSuc">校验失败</p>
			<p class="mistakeMess">源文件可能发生改变，请查看</p>
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="closeVerifiWin('verificWin')">确认</button>
			</div>
		</div>
		
		<!-- 导出参数 -->
		<div id="addFileBox"  class="tmcpLayout" title="创建任务" style="display:none;">
			<!-- 导出参数 -->
			<div class="leadingOut">
				<div class="parametersSet clearfix">
					<dl class="clearfix parameterDl">
					    <dt>参数设置:</dt>
					   	<dd style="width:596px;">
				    		<div class="clearfix">
				    			<ul class="checkFileIn">
					    			<li><label><input id="compress" type="checkbox" value="y"/>压缩</label></li>
					    			<li><label><input id="direct" type="checkbox" value="y"/>兼容</label></li>
					    			<li><label><input id="constraints" type="checkbox" value="y"/>约束</label></li>
					    			<li><label><input id="grants" type="checkbox" value="y"/>授权</label></li>
					    			<li><label><input id="indexes" type="checkbox" value="y"/>索引</label></li>
					    			<li><label><input id="rows" type="checkbox" value="y"/>行数</label></li>
					    			<li><label><input id="triggers" type="checkbox" value="y"/>触发器</label></li>
					    		</ul>
					    		<div class="fileExportDl clearfix">
					    			<dl class="clearfix parameterDl">
									    <dt>任务名称:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="taskName" type="text" data-options="required:true" value="新导出数据任务"/>
								    		<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
					    			<dl class="clearfix parameterDl">
									    <dt>IP地址:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="ip" type="text" value="172.17.151.141"/>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>端口:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="port" type="text" value="1521"/>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>服务名:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="serviceName" type="text" value="orcl"/>
								    	</dd>
									 </dl>
									  
									  
									 <dl class="clearfix parameterDl">
									    <dt>实例名(SID):</dt>
									   	<dd class="clearfix">
								    		<select class="easyui-combobox" id="sid" panelHeight="auto" style="width:50px;">  
											    <option value="ORCL141">ORCL141</option>
											    <option value="201ORCL">201ORCL</option>   
											</select>
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 
					    			<dl class="clearfix parameterDl">
									    <dt>用户名:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="dbUser" type="text" data-options="required:true" />
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>密码:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="dbPassword" type="password" data-options="required:true" />
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
									 <dl class="clearfix parameterDl">
									    <dt>导出用户名:</dt>
									   	<dd class="clearfix">
								    		<input class="easyui-validatebox" id="appUser" type="text" data-options="required:true" />
						    				<span class="inputRequired">*</span>
								    	</dd>
									 </dl>
					    		</div>
				    		</div>
				    	</dd>
					</dl>	
				</div>
				<div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="closeVerifiWin('addFileBox')">取消</button>
				</div>	
			</div>
		</div>
	</body>
</html>