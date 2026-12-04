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
	$.ajaxSettings.async = false;
		$.extend($.fn.validatebox.defaults.rules, {
			taskName: {
				validator: function(value, param){
					return /^[\u4E00-\u9FA5A-Za-z0-9_\\.]+$/.test(value);
				},
				message: '名称不能含有特殊字符'
			},
			number: {
				validator: function (value, param) {
					return /^\+?(0|[1-9][0-9]*)$/.test(value);
				},
				message: '请输入数字'
			}
		});
		$(function(){
			//根据请求是否带参数判断
			var checkoutTaskId ='${param.checkoutTaskId}';
			//添加初始化页面
			if(checkoutTaskId==''){
				$('#checkoutTaskId').val(checkoutTaskId);
				$.ajax({
					//创建扫描-数据源加载
					type:"POST",
			        url:"${pageContext.request.contextPath }/check/check/getTarget.do?businessType=SOURCE",
			        dataType:"json",
			        success: function(data) {
			        	data.unshift({sourceTargetId:'',NAME:'-请选择-'});
			        	$('#sourceId').combobox('loadData',data);
			        },
			});
			
			$.ajax({
				//创建扫描-目标加载
				type:"POST",
		        url:"${pageContext.request.contextPath }/check/check/getTarget.do?businessType=TARGET",
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({sourceTargetId:'',NAME:'-请选择-'});
		        	$('#targetId').combobox('loadData',data);
		        },
			});
			//编辑页面回显
			}else{
				$("#checkoutTaskName").attr("readonly","readonly");
				$('#checkoutTaskId').val(checkoutTaskId);
				var sourceId = "",targetId = "";
				var url='${pageContext.request.contextPath}/check/check/selectCheckOutTaskById.do?checkoutTaskId='+checkoutTaskId;
				$.ajax({
					type:"POST",
			        url:url,
			        dataType:"json",
			        success: function(data) {
						$('#parentForm').form('load',data);
			        	sourceId = data.sourceId;
			        	targetId = data.targetId;
			        }
				});
				$.ajax({
					//数据源加载
					type:"POST",
			        url:"${pageContext.request.contextPath }/check/check/getTarget.do?businessType=SOURCE",
			        dataType:"json",
			        success: function(data) {
						$('#sourceId').combobox("loadData", data);
			        	$('#sourceId').combobox('select',sourceId);
			        }
				});
				
				$.ajax({
					//目标加载
					type:"POST",
			        url:"${pageContext.request.contextPath }/check/check/getTarget.do?businessType=TARGET",
			        dataType:"json",
			        success: function(data) {
						$('#targetId').combobox("loadData", data);
			        	$('#targetId').combobox('select',targetId);
			        }
				});
			}
		
		});
		
		function submitForm(){
			var checkoutTaskId = $('#checkoutTaskId').val();
				
			
			if($('#sourceId').val()==""){
				$.messager.alert('失败', "数据源不能为空", 'error');
				return;
			}
			if($('#targetId').val()==""){
				$.messager.alert('失败', "目标不能为空", 'error');
				return;
			}
			var urlStr ='';
			if(checkoutTaskId==''){
				urlStr ='${pageContext.request.contextPath}/check/check/submitForm.do';
			}else{
				urlStr ='${pageContext.request.contextPath}/check/check/saveUpdate.do';
			}
			$('#parentForm').form('submit',{
	            url:urlStr, 
				onSubmit: function(){
			        var isValid = $(this).form('validate');
					if (!isValid){
						$.messager.progress('close');
					}
					return isValid;	            
				},    
				success:function(data){
					
			        var json = $.parseJSON(data);
	                if(json.success){ 
	            	    parent.$('#addTaskwin').window('close');
						parent.$.messager.alert('成功', json.message, 'info');
						parent.$('#taskList').datagrid('reload');
					}
					else{
					     $.messager.alert('失败', json.message, 'error');
					}
				}    
		 	});
		}
	</script>
</head>
<body class="easyui-layout">
	<div id="addExecutive" class="tmcpCenter tmcpLayout">
		<div  data-options="modal:true,collapsible:false, minimizable: false, maximizable: false, resizable: false,closed:false" style="width:808px;top:10px!important">
		<form id="parentForm" method="post" enctype="multipart/form-data">
			<input class="easyui-validatebox" type="text" id="checkoutTaskId" name="checkoutTaskId" data-options="required:false" style="display:none;"/>
			<div class="paeameterBox clearfix">
				<div class="parametersSet clearfix">     
				    <dl class="clearfix parameterDl">
				    	<dt>任务名:</dt>
				    	<dd>
			    			<input class="easyui-validatebox" type="text" id="checkoutTaskName" name="checkoutTaskName" data-options="required:true" validType="taskName">
			    			<span class="inputRequired">*</span>
			    		</dd>
				    </dl>
				    <dl class="clearfix parameterDl">
				    	<dt>数据内容校验条数:</dt>
				    	<dd>
			    			<input class="easyui-validatebox" type="text" id="checkoutCount" name="checkoutCount" value="100" data-options="required:true" validType="number">
			    			<span class="inputRequired">*</span>
			    		</dd>
				    </dl>
				 </div>
				 <div class="parametersSet clearfix">
				 	<dl class="clearfix parameterDl">
				    	<dt>源:</dt>
				    	<dd>
							<input id="sourceId" class="easyui-combobox" name="sourceId" 
								data-options="valueField:'sourceTargetId',textField:'NAME'"/> 
			    		</dd>
				    </dl> 
				     <dl class="clearfix parameterDl">
				    	<dt>目标:</dt>
				    	<dd>
								<input id="targetId" class="easyui-combobox" name="targetId" 
									data-options="valueField:'sourceTargetId',textField:'NAME'"/> 
			    		</dd>
				    </dl>
			 	</div>
			 	<div class="parametersSet clearfix"> 
				    <dl class="clearfix parameterDl">
				    	<dt>导入配置:</dt>
				    	<dd id="uploadDl">
			    			<input class="easyui-filebox" id="uploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:100%">
			    		</dd>
					 </dl>
					  <dl class="clearfix parameterDl">
					    	<dt>并行线程数:</dt>
					    	<dd style="margin-top:10px;">
				    			<input class="easyui-slider" name="threadCount" style="width:220px;	" data-options="min:1,max:100,step:1,showTip:true">
				    			<span class="inputRequired"></span>
				    		</dd>
					    </dl>
			 	</div>
			</div>
		</form>
	    <div class="submitButton">
			<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
			<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
		</div>		
		</div>
	</div> 
	<div id="filewin"  class="easyui-window" title="算法模板" style="width:600px;height:750px;top:10px;left:10px;overflow-x:hidden;overflow-y: hidden;" data-options="modal:true,closed:true"></div>
</body>
</html>