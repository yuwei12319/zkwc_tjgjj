<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
%>
<!DOCTYPE html>
<html>
<head>
	<base href="<%=basePath%>">
	<meta charset="UTF-8">
	<title>组织机构</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<style type="text/css">
		.combo-panel{height:auto!important;}
	</style>
	<script type="text/javascript">
		$.ajaxSettings.async = false;//设置为同步
		var paramType= getmap("type");//获取数据字典参数对应的值
		
		$.extend($.fn.validatebox.defaults.rules, {
			name: {
				validator: function(value, param){
					//return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
					return true;
				},
				message: '名称不能含有特殊字符'
			},
			maxLength: {
				validator: function(value, param){
					return  500 >= value.length;
				},
				message: '输入内容不能超过500个字符'
			},
			noChinese:{
				validator: function(value, param){
					return /^[^\u4E00-\u9FA5]+$/.test(value);
				},
				message: '不能输入中文'
			},
			description: {
				validator: function(value, param){
					return  300 >= value.length;
				},
				message: '输入内容不能超过300个字符'
			}
		});
		
		$(function(){ 
			/*表格数据的显示*/
			$('#dg').datagrid({
				url:'${pageContext.request.contextPath}/sys/org/getOrgPage.do',
				checkOnSelect: true,
				singleSelect:true,
				fitColumns:true,
				pageList: [10, 20, 50],
			    columns:[[    
			    	{field:"ck",checkbox:"true",width:100},
					{field:'ORG_ID',width:100,hidden:true},
					{field:'orgName',title:'组织机构名称',width:100},
					
					{field:'description',title:'备注',width:120}
			    ]],    
				toolbar:"#tb"
			});
			
			
			//查询
    		$("#search").click(function(){
    			//alert(123);
				$('#dg').datagrid({ url:'${pageContext.request.contextPath}/sys/org/getOrgPage.do?'+$("#myform").serialize()});
			});
    		
    		$("#tb").bind("keydown",function(e){
    		//	alert(1);
			　　// 兼容FF和IE和Opera
			　　var theEvent = e || window.event;
			　　var code = theEvent.keyCode || theEvent.which || theEvent.charCode;
			　　 if (code == 13) {
			　　//回车执行查询
			　　$("#search").click();
			　　}
			});
			
    		});
    		
    		
    		
    		
		
	function clearAndClose(){
	    $('#parentForm').form('reset');
	    $('#parentWin').window('close');
	}
	
	
	
	
	</script>
</head>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center" >
		<div id="dg" style="height: 100%; width: 100%;"
		data-options="
				rownumbers:true,
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
		<div id="tb" style="padding:5px;height:auto">
			<form id="myform" method="post" enctype="application/x-www-form-urlencoded">
				<div>
				<!-- 	所属类型：
					<input name="type" id="selectSource" class="easyui-combobox" style="width:100px"
							data-options="valueField:'code',textField:'value',
							url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=type',
							loadFilter:function(data){data.unshift({code:'',value:'全部'});return data;}"/>&nbsp; -->
					组织机构名称：<input name="search" class="easyui-textbox" type="text" style="width:98px;height:28px" />
					<a id="search" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-search" plain="true">查询</a>
				</div>
			</form>
			<div>
				<%--<a id="add" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true">新增</a>
				<a id="edit" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-edit" plain="true">修改</a>
				<a id="del" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true">删除</a>
				<a id="reLoad" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-undo" plain="true">重读配置</a>
				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="sysParaImport()" >系统参数导入</a>
				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-out" plain="true" onclick="sysParaExport()" >系统参数导出</a>
				
				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="licenseImport()" >License导入</a>
			--%>
			</div>
		</div>
	</div>	
		<!-- 添加/修改隐藏页面 -->
			<div id="parentWin" style="display:none;" >
				<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
				    <input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="display:none;"/>   
				    <input class="easyui-validatebox" type="text" name="parameterId" data-options="required:false" style="display:none;"/>   
		           <div class="paeameterBox clearfix">
						<div class="parametersSet clearfix">   
						    <div class="clearfix parameterDl">
						       <label for="name">参数名:</label> 
						       <input class="easyui-validatebox" id="name" type="text" name="name" data-options="required:true,validType:['name','maxLength']"/>
						       <span class="inputRequired">*</span>   
						    </div>
						    <div class="clearfix parameterDl">
						        <label for="code">参数标识:</label>   
						       <input class="easyui-validatebox" type="text" name="code" data-options="required:true,validType:['name','maxLength','noChinese']"  />
						       <span class="inputRequired">*</span>   
						    </div>
					    </div>
						<div class="parametersSet clearfix"> 
							 <div class="clearfix parameterDl">
						       <label for="value">参数值:</label>   
						        <input class="easyui-validatebox" type="text" name="value" data-options="required:true,validType:['maxLength']" />   
						    	<span class="inputRequired">*</span>
						    </div>
						    <div class="clearfix parameterDl">
						        <label for="type">类型:</label>     
							    <select class="easyui-combobox" id="type" name="type" style="width:100px;" data-options="panelHeight:'auto'">   
											</select>
						    </div>
					    </div>			    
					    <div>   
					        <label for="description">描述:</label>
					        <textarea class="easyui-validatebox" name="description" style="height:60px;width:510px;" data-options="validType:'description'"></textarea>  
					    </div>  
				    </div> 
				   
				</form>
		</div> 		
			<div id="importDesWin" style="display:none">
		</div>	
		
</body>
</html>