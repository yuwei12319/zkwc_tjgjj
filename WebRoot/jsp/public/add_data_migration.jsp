<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>新增执行</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript"> 
	var sshId='${param.sshId}';//主键
	//alert(sshId);
	if(sshId!=null && sshId!=""){
	
		getSshValue(sshId);
	}
	function getSshValue(sshId){
	 	//var url = "${pageContext.request.contextPath}/ssh/querySshById.do?sshId="+sshId;
	 	 $.ajax({
        type : "POST",
        url : "${pageContext.request.contextPath}/ssh/querySshById.do?sshId="+sshId,
        data : null,
        dataType : 'json',
        success : function(result) {
            $('#parentForm').form('load', { // 调用load方法把所选中的数据load到表单中,非常方便
		        id : result.id,
		        sshName : result.sshName,
		        remoteIp : result.remoteIp,
		        ftpUser : result.ftpUser,
		        ftpPass : result.ftpPass,
		        remoteUrl : result.remoteUrl
		    });
            
        }
    });
		//$('#parentForm').form('load',url);
		
		
	}
	Array.prototype.insert = function (index, item) {
		this.splice(index, 0, item);
	};
	$.extend($.fn.validatebox.defaults.rules, {
		sshName: {
			validator: function(value, param){
				return /^[\u4E00-\u9FA5A-Za-z0-9_\-\\.]+$/.test(value);
			},
			message: '名称不能含有特殊字符'
		},
		remoteIp: {
			validator: function(value, param){
				return /^(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])\.(\d{1,2}|1\d\d|2[0-4]\d|25[0-5])$/.test(value);
			},
			message: 'ip格式不正确'
		}
	});
	
	//确定
	function submitForm(){
		var url = '${pageContext.request.contextPath}/ssh/addSsh.do';
		if(sshId!=null && sshId!=""){
			url = '${pageContext.request.contextPath}/ssh/updateSsh.do';
		}
 		$('#parentForm').form({ 
           url: url, 
 			onSubmit: function(param){
		                  
 			}, 
				success:function(data){
			        var json = $.parseJSON(data);
		               if(json.success){ 
		            	    parent.$('#addTaskwin').window('close');
							parent.$.messager.alert('成功', json.message, 'info');
							parent.$('#dataMigration').datagrid('reload');
							parent.refreshListener();
					}
					else{
					     $.messager.alert('失败', json.message, 'error');
					}
				}    
	 });
 		$('#parentForm').submit();
	}
	
	//清空	
	function clearForm(){
	 	$('#parentForm').form('clear'); 
	}

	</script>	
</head>
<body>
	<div id="tmcpCenterDiv" class="tmcpCenter">
		<!-- 新增执行 -->
		<div id="addExecutive" data-options="modal:true,collapsible:false, minimizable: false, maximizable: false, resizable: false,closed:false" style="width:808px;top:10px!important">
			<form id="parentForm" method="post" enctype="multipart/form-data">
				<input type="hidden" name="id" value="" />
				<div class="tmcpLayout"> 
					<div class="paeameterBox clearfix">
						<div class="parametersSet clearfix">     
						    <dl class="clearfix parameterDl">
						    	<dt>Shell名称:</dt>
						    	<dd>
									<input class="easyui-validatebox" type="text" id="sshName" name="sshName" maxlength="64" data-options="required:true" validType="sshName">
					    			<span class="inputRequired">*</span> 
					    		</dd>
						    </dl>
						    <dl class="clearfix parameterDl">
						    	<dt>主机IP:</dt>
						    	<dd>
					    			<input class="easyui-validatebox" type="text" id="remoteIp" name="remoteIp"  data-options="required:true" validType="remoteIp">
					    			<span class="inputRequired">*</span>
					    		</dd>
						    </dl>
						</div>
						<div class="parametersSet clearfix"> 
						    <dl class="clearfix parameterDl">
						    	<dt>用户名:</dt>
						    	<dd>
									<input class="easyui-validatebox" type="text" id="ftpUser" name="ftpUser" maxlength="64" data-options="required:true" validType="ftpUser">
					    			<span class="inputRequired">*</span>
					    		</dd>
						    </dl>
						    <div id="targetDivId" class="parameterDl">
							     <dl class="clearfix">
							    	<dt>密码:</dt>
							    	<dd>
							    		<input class="easyui-validatebox" type="password" id="ftpPass" name="ftpPass" maxlength="20" data-options="required:true" validType="ftpPass">
					    				<span class="inputRequired">*</span>
						    		</dd>
							    </dl>
						 	</div>
						</div>
						<div class="parametersSet clearfix"> 
						    <dl class="clearfix parameterDl">
							    <dt>上传路径:</dt>
							    <dd>
									<input class="easyui-validatebox" type="text" id="remoteUrl" name="remoteUrl" maxlength="64" data-options="required:true" validType="remoteUrl">
					    			<span class="inputRequired">*</span>
					    		</dd>
							 </dl>
						     <dl class="clearfix parameterDl">
						    	<dt>上传脚本:</dt>
						    	<dd>
					    			<input class="easyui-filebox" id="uploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:222px;">
									<span class="inputRequired">*</span>	
					    		</dd>
							 </dl>
						</div>
					</div>
				</div>
			</form>
		    <div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
			</div>		
		</div>
	</div> 

</body>
</html>