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
	<title>全局参数</title>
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
				url:'${pageContext.request.contextPath}/sys/parameters/getParameterstPage.do',
				checkOnSelect: true,
				singleSelect:true,
				fitColumns:true,
				pageList: [10, 20, 50],
			    columns:[[    
			    	{field:"ck",checkbox:"true",width:100},
					{field:'parameterId',width:100,hidden:true},
					{field:'name',title:'参数名',width:100},
					{field:'code',title:'参数标识',width:120},
					{field:'value',title:'参数值',width:120},
					{field:'type',title:'参数类型',width:120,formatter:function(value,row,index){return paramType.get(value);}},
					{field:'description',title:'备注',width:120}
			    ]],    
				toolbar:"#tb"
			});
			
			//校验描述description
			$('textarea[name="description"]').validatebox({    
			    required: false,    
			    validType: ['length[1,100]']
			    
			});
			//添加   
    		$('#add').bind('click', function(){
    			$('#parentForm').form('reset');
    			//弹窗的类型加载
				$("#type").combobox({
					url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=type',  
					method:'get',  
	    			valueField:'code',    
	    			textField:'value',
	    			//editable:false,
	    			panelHeight:'auto',
    			  	onLoadSuccess:function(){ //默认选中第一条数据
						var data = $(this).combobox('getData');
		              	if (data.length > 0) {
			            	$('#type').combobox('select', data[0].code);//默认选中第一行
		              	}       
    			  	}
				});        
		    	$('#parentWin').window({    
				    width:660,    
				    height:360,
				    title:'添加',
				    constrain:true,
				    inline:true,
				    shadow:true, 
				    collapsible:false,
					minimizable:false,
					maximizable:false,
				    modal:true
				});
			  	$('#parent_submit_mode').val("add"); 
			  	$('#name').validatebox({editable:true});
			 	$("#parentWin").css("visibility","visible");
			  	$('#parentWin').show();
		      	$('#parentWin').window('open');
		      	$('#parentWin').window('center');
		    });
		    //修改
		    $('#edit').bind('click', function(){ 
		    	//弹窗的类型加载
				$("#type").combobox({
					url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=type',  
					method:'get',  
	    			valueField:'code',    
	    			textField:'value',
	    			//editable:false,
	    			panelHeight:'auto'
				});        
				var selectedArray = $('#dg').datagrid('getSelections');
			  	if(selectedArray.length==1){
					$('#parentWin').window({    
					    width:660,    
					    height:360,
					    title:'修改',
					    constrain:true,
					    inline:true,
					    shadow:true,
					    collapsible:false,
					    minimizable:false,
					    maximizable:false,
					    modal:true
					});
					$('#parent_submit_mode').val("update");
					var id =selectedArray[0].parameterId;
					var url= "${pageContext.request.contextPath}/sys/parameters/getParameterByPrimaryKey.do?parameterId="+id;
					$('#parentForm').form('load',url); 
					$('#name').validatebox({editable:false}); 
					$("#parentWin").css("visibility","visible");   
					$('#parentWin').show();
					$('#parentWin').window('open');
					$('#parentWin').window('center');
			  }
			  else{
					$.messager.alert('提示', '请选择一条记录!', 'info');
			  } 
    		});
    		//删除
    		$('#del').bind('click', function(){    
    			var selectedArray = $('#dg').datagrid('getSelections');
			  	if(selectedArray.length!=0){
			  		var str = selectedArray.length + '条数据将被删除,是否继续?';
			  		$.messager.confirm('提示',str,function(flag){
				        if(flag){
							var ids =[];
							for(var i=0;i<selectedArray.length;i++){
								ids.push(selectedArray[i].parameterId);
							}
							$.ajax({
						    	cache: true,
						        type: "POST",
						        url:"${pageContext.request.contextPath}/sys/parameters/deleteParameter.do?ids="+ids,
						        async: false,
						        dataType:"json",
						        success: function(data) {
									//$.messager.alert('成功',data.message, 'info');
									$('#dg').datagrid('reload');
						        },
						        error:function(){
						        	 $.messager.alert('失败', "删除失败", 'error');
						        }
						    });
						}
			  		});
		  		}
			  	else{
					$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
			  	}
    		});
    		//重读配置
    		$('#reLoad').bind('click', function(){
    			$.ajax({
				url:"${pageContext.request.contextPath}/sys/parameters/reloadParam.do",
				success:function(data){
					var json=$.parseJSON(data);
					$.messager.alert('成功',json.message, 'info')
				}
				});
    		});
    		//查询
    		$("#search").click(function(){
				$('#dg').datagrid({ url:'${pageContext.request.contextPath}/sys/parameters/getParameterstPage.do?'+$("#myform").serialize()});
			});
    		
    		$("#tb").bind("keydown",function(e){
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
	function saveParent(){
        var parent_submit_mode=$('#parent_submit_mode').val();
        var url="";
        if("add"==parent_submit_mode){
           url="${pageContext.request.contextPath}/sys/parameters/addParameter.do";
        }
        if("update"==parent_submit_mode){
        	url="${pageContext.request.contextPath}/sys/parameters/updateByPrimaryKeySelective.do";
        }
  		$('#parentForm').form({ 
            url:url, 
			onSubmit: function(){
					        var isValid = $(this).form('validate');
							if (!isValid){
								$.messager.progress('close');
							}
							return isValid;	            
			},    
			success:function(data){
							debugger;
					        var json = $.parseJSON(data);
                            if(json.success){ 
									//$.messager.alert('成功', json.message, 'info');
									$('#dg').datagrid('reload');
									$('#parentWin').window('close');
							}
							else{
							     $.messager.alert('失败', json.message, 'error');
							}
						     
			}    
		 });    
		// submit the form    
		$('#parentForm').submit(); 
	}
	//181121 qsf
	function sysParaImport(){
			$('#importDesWin').window({    
			    width:400,    
			    height:200,
			    title:'导入全局参数',
			    inline:true,
			    constrain:true,
			    shadow:true,    
			    modal:true,
			    minimizable:false,
			    maximizable:false,
			    collapsible:false  
			});
	}
	
	
	function licenseImport(){
			$('#importLicenseWin').window({    
			    width:400,    
			    height:200,
			    title:'导入License',
			    inline:true,
			    constrain:true,
			    shadow:true,    
			    modal:true,
			    minimizable:false,
			    maximizable:false,
			    collapsible:false  
			});
	}
	function sysParaExport(){
		var rows = $('#dg').datagrid('getSelections');
        if(rows.length==1){
			window.location.href="${pageContext.request.contextPath}/sys/parameters/exportSysPara.do?parameterId="+rows[0].parameterId;
         }else{
            $.messager.alert('提示', '请选择一条记录!', 'info');
         }
	}
	function submitFormExcel(){
		$('#importMask').form('submit',{ 
	            url:"${pageContext.request.contextPath}/sys/parameters/uploadSysParaFile.do?_t="+new Date().getTime(), 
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
               			//导入成功，提示成功
	            		$.messager.alert('提示信息',json.message,'info');
	            		$('#dg').datagrid('reload');
						$('#importDesWin').window('close');
					}
					else{
					     $.messager.alert('失败', json.message, 'error');
					}
				}    
		 });
	}	
	
	
		function submitFormLicense(){
		$('#importLicense').form('submit',{ 
	            url:"${pageContext.request.contextPath}/sys/parameters/uploadLicenseFile.do?_t="+new Date().getTime(), 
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
               			//导入成功，提示成功
	            		$.messager.alert('提示信息',json.message,'info');
	            		//$('#dg').datagrid('reload');
						$('#importLicenseWin').window('close');
					}
					else{
					     $.messager.alert('失败', json.message, 'error');
					}
				}    
		 });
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
				<div class="toolSpan">
					所属类型：
					<input name="type" id="selectSource" class="easyui-combobox" style="width:100px"
							data-options="valueField:'code',textField:'value',
							url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=type',
							loadFilter:function(data){data.unshift({code:'',value:'全部'});return data;}"/>&nbsp;
					<input name="search" class="easyui-textbox" type="text" style="width:98px;height:28px" />
					<a id="search" href="javascript:void(0);" class="easyui-linkbutton" plain="true">查&nbsp;&nbsp;询</a>
				</div>
			</form>
			<div>
				<a id="add" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true">新增</a>
				<a id="edit" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-edit" plain="true">修改</a>
				<a id="del" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true">删除</a>
				<a id="reLoad" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-undo" plain="true">重读配置</a>
				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="sysParaImport()" >全局参数导入</a>
				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-out" plain="true" onclick="sysParaExport()" >全局参数导出</a>
				
				<%--<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="licenseImport()" >License导入</a>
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
				    <div class="submitButton">
					    <a class="easyui-linkbutton" 
							style="margin-left: 60px; margin-top: 20px;"
							onclick="saveParent()">确定</a>
						<a class="easyui-linkbutton" 
							style="margin-left: 60px; margin-top: 20px;"
							onclick="clearAndClose()">取消</a>
					</div>
				</form>
		</div> 		
			<div id="importDesWin" style="display:none">
			<form id="importMask" method="post" enctype="multipart/form-data">   
				<input id ="task_id" type="text" style="display:none" name ="taskId">
			    <div class="parametersSet clearfix" id="upload" style="margin-top:40px;margin-bottom:10px;text-align:center;">
		    		<span>导入文件:</span>
		    		<span>			
						<input class="easyui-filebox" id="uploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:160px;height:30px;">
						<span class="inputRequired">*</span>
						<span style="color: #ff4f4f;">(请上传文本类型文件)</span>
					</span>
		    	</div>
			</form>
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitFormExcel()">确认</button>
			</div>
		</div>	
		
		<div id="importLicenseWin" style="display:none">
			<form id="importLicense" method="post" enctype="multipart/form-data">   
			    <div class="parametersSet clearfix" id="upload" style="margin-top:40px;margin-bottom:10px;text-align:center;">
		    		<span>导入License文件:</span>
		    		<span>			
						<input class="easyui-filebox" id="uploadLicID" name="uploadLicFile" data-options="prompt:'',buttonText:'上传'" style="width:160px;height:30px;">
						<span class="inputRequired">*</span>
						<span style="color: #ff4f4f;">(请上传.jar文件)</span>
					</span>
		    	</div>
			</form>
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitFormLicense()">确认</button>
			</div>
		</div>	
</body>
</html>