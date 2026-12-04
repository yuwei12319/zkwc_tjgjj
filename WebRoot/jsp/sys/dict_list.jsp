<%@ page language="java" pageEncoding="UTF-8"%>
<html>
<head>
	<title>字典管理</title>
	<meta http-equiv="Content-Type" content="text/html;charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript">
		//校验
		$.extend($.fn.validatebox.defaults.rules, {
			number: {
				validator: function (value, param) {
					return /^\+?(0|[1-9][0-9]*)$/.test(value);
				},
				message: '请输入数字'
			},
			name: {
				validator: function(value, param){
					//return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
					return true;
				},
				message: '名称不能含有特殊字符'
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
		function dictAddW() {
				$('#parentWin').window({    
				    width:660,    
				    height:400,
				    title:'字典项',
				    constrain:true,
				    inline:true,
				    shadow:true,    
				    modal:true,
				    collapsible:false,
				    minimizable:false,
				    maximizable:false,
				});
		     // alert(1);
			  //$('#companyId').val('');
			  $('#parentForm').form('reset'); 
			  $('#parent_submit_mode').val("add");
			  $('#parentName').validatebox({editable:true}); 
			  $("#parentWin").css("visibility","visible");   
			  $('#parentWin').show();
		      $('#parentWin').window('open');
		      $('#parentWin').window('center');
		}
	function dictEditW() {
			  var selectedArray = $('#dictParentList').datagrid('getSelections');
			  if(selectedArray.length==1){
				  $('#parentWin').window({    
					    width:660,    
					    height:320,
					    title:'字典项',
					    constrain:true,
					    inline:true,
					    shadow:true,
					    modal:true,
					     collapsible:false,
				    minimizable:false,
				    maximizable:false,
					});
			      $('#parent_submit_mode').val("update");
				  var id =selectedArray[0].id;
				  var url= "${pageContext.request.contextPath}/sys/dict/selectParentById.do?id="+id;
				  $('#parentForm').form('load',url); 
				  $('#parentName').validatebox({editable:false});
				  $("#parentWin").css("visibility","visible");   
				  $('#parentWin').show();
			      $('#parentWin').window('open');
			      $('#parentWin').window('center');

			  }
			  else{
					$.messager.alert('提示', '请选择一条记录!', 'info');
			  } 

		}
	function dictDelW() {
			  var selectedArray = $('#dictParentList').datagrid('getSelections');
			  
			  if(selectedArray.length!=0){
			  			
			  			var str = selectedArray.length + '条数据将被删除,是否继续?';
			  			$.messager.confirm('提示',str,function(flag){
			  
			               if(flag){
			               			
						            var ids =[];
						            for(var i=0;i<selectedArray.length;i++){
						            	ids.push(selectedArray[i].id);
						            }
						            //alert(ids);
									$.ajax({
					                			cache: true,
					                			type: "POST",
					                			url:"${pageContext.request.contextPath}/sys/dict/deleteByPrimaryKey.do?ids="+ids,
					                			async: false,
					                			dataType:"json",
					                			success: function(data) {
					                				//alert(data.success);
					                				if(data.success){ 
													    //$.messager.alert('成功',data.message, 'info');
													    $('#dictParentList').datagrid('reload');
													    $('#dictList').datagrid('loadData',{total:0,rows:[]});
												    }
					                			}
					            	});
			               
			               }

			  		    });
			  
			  
			  

			  }
			  else{
					$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
			  } 
		}
	function dictStartW() {
			$.ajax({
				url:"${pageContext.request.contextPath}/sys/dict/reloadDict.do",
				success:function(data){
					var json=$.parseJSON(data);
					$.messager.alert('成功',json.message, 'info')
				}
			});
		}
	function addSecDictW() {
				$('#dictWin').window({    
				    width:660,    
				    height:320,
				    title:'子项',
				    constrain:true,
				    inline:true,
				    shadow:true,    
				    modal:true,
				     collapsible:false,
				    minimizable:false,
				    maximizable:false,
				});
			  $('#dictForm').form('reset'); 
			  $('#dict_submit_mode').val("add"); 
			  $('#name').validatebox({editable:true});
			  $("#dictWin").css("visibility","visible");   
			  $('#dictWin').show();
		      $('#dictWin').window('open');
		      $('#dictWin').window('center');
		}
	function editSecDictW() {
			  var selectedArray = $('#dictList').datagrid('getSelections');
			  if(selectedArray.length==1){
				  $('#dictWin').window({    
					    width:660,    
					    height:320,
					    title:'子项',
					    constrain:true,
					    inline:true,
					    shadow:true,
					    modal:true,
					     collapsible:false,
				    minimizable:false,
				    maximizable:false,
					});
			      $('#dict_submit_mode').val("update");
				  var id =selectedArray[0].id;
				  var url= "${pageContext.request.contextPath}/sys/dict/selectParentById.do?id="+id;
				  $('#dictForm').form('load',url); 
				  $('#name').validatebox({editable:false});
				  $("#dictWin").css("visibility","visible");   
				  $('#dictWin').show();
			      $('#dictWin').window('open');
			      $('#dictWin').window('center');

			  }
			  else{
					$.messager.alert('提示', '请选择一条记录!', 'info');
			  } 

		}
	function delSecDictW() {
			  var selectedArray = $('#dictList').datagrid('getSelections');
			  
			  if(selectedArray.length!=0){
			  			
			  			var str = selectedArray.length + '条数据将被删除,是否继续?';
			  			$.messager.confirm('提示',str,function(flag){
			  
			               if(flag){
			               			
						            var ids =[];
						            for(var i=0;i<selectedArray.length;i++){
						            	ids.push(selectedArray[i].id);
						            }
						            //alert(ids);
									$.ajax({
					                			cache: true,
					                			type: "POST",
					                			url:"${pageContext.request.contextPath}/sys/dict/deleteDictByPrimaryKey.do?ids="+ids,
					                			async: false,
					                			dataType:"json",
					                			success: function(data) {
					                				if(data.success){ 
													    //$.messager.alert('成功',data.message, 'info');
													    $('#dictList').datagrid('reload');
												    }
					                			}
					            	});
			               
			               }

			  		    });
			  
			  
			  

			  }
			  else{
					$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
			  } 
		}
	$(function(){
		//$('#cc').layout('collapse','east'); 
	//父项表单
	$('#dictParentList').datagrid({
		onClickRow:function(index,row){
	    	//子项表单
	    	$('#cc').layout('expand','east'); 
			$('#dictList').datagrid({    
	    	url:'${pageContext.request.contextPath}/sys/dict/getPageByParentId.do?parentId='+row.id,
	    	checkOnSelect: true,
	    	singleSelect:false,
	    	pageList: [10, 20, 50],
	    	columns:[[
				{field:'pk',checkbox:true },
				{field:'id',title:'ID',hidden:true},
				{field:'parentId',title:'parentId',hidden:true},
				{field:'seq',title:'序号',width:'12%'},
				{field:'name',title:'字典值类型',width:'14%'},
	        	{field:'code',title:'代码',width:'20%'},
	        	{field:'value',title:'含义',width:'18%'},
				{field:'enabledFlag',title:'字典参数开启',width:'12%',formatter:function(value,row,index){ return value=='0' ? '启用' : '失效' ; }},
	        	{field:'description',title:'描述',width:'20%'}
	    	]],
	    	'toolbar':"#tbdict"
			});
	    }, 
    	url:'${pageContext.request.contextPath}/sys/dict/getParentPage.do',
    	checkOnSelect: true,
    	singleSelect:true,
    	pageList: [10, 20, 50],
    	columns:[[
			{field:'pk',checkbox:true },
			{field:'id',title:'ID',width:'20%',hidden:true},
			//{field:'seq',title:'序号',width:'10%'},
			{field:'name',title:'字典值类型',width:'20%'},
        	{field:'code',title:'代码',width:'20%'},
        	{field:'value',title:'含义',width:'20%'},
        	{field:'description',title:'描述',width:'30%'}
    	]],
    	'toolbar':"#tb"
	});
			
});
	
	
function search(value){
	
	value = encodeURIComponent(encodeURIComponent(value));
	
	var url="${pageContext.request.contextPath}/sys/dict/getParentPage.do?search="+value;
	$('#dictParentList').datagrid({ url:url});
	
}	
function clearAndClose(){
          $('#parentForm').form('reset');
          $('#parentWin').window('close');
}
function saveParent(){
        var parent_submit_mode=$('#parent_submit_mode').val();
        var url="";
        if("add"==parent_submit_mode){
           url="${pageContext.request.contextPath}/sys/dict/addParent.do";
        }
        if("update"==parent_submit_mode){
        	url="${pageContext.request.contextPath}/sys/dict/updateByPrimaryKeySelective.do";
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
					        var json = $.parseJSON(data);
                            if(json.success){ 
									//$.messager.alert('成功', json.message, 'info');
									$('#dictParentList').datagrid('reload');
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

//子项关闭	
function clearAndCloseDict(){
          $('#dictForm').form('reset');
          $('#dictWin').window('close');
}
//子项添加/修改
function saveDict(){
        var dict_submit_mode=$('#dict_submit_mode').val();
        var url="";
        if("add"==dict_submit_mode){
        	$("#dictForm [name='parentId']").val($('#dictParentList').datagrid('getSelections')[0].id);
           url="${pageContext.request.contextPath}/sys/dict/addDict.do";
        }
        if("update"==dict_submit_mode){
        	url="${pageContext.request.contextPath}/sys/dict/updateByPrimaryKeySelective.do";
        }
  		$('#dictForm').form({ 
            url:url, 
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
									//$.messager.alert('成功', json.message, 'info');
									$('#dictList').datagrid('reload');
									$('#dictWin').window('close');
							}
							else{
							     $.messager.alert('失败', json.message, 'error');
							}
						     
			}    
		 });    
		// submit the form    
		$('#dictForm').submit(); 
}	
	//181121 qsf
	function sysDicImport(){
			$('#importDesWin').window({    
			    width:400,    
			    height:200,
			    title:'导入系统字典',
			    inline:true,
			    constrain:true,
			    shadow:true,    
			    modal:true,
			    minimizable:false,
			    maximizable:false,
			    collapsible:false  
			});
	}
	function sysDicExport(){
		var rows = $('#dictParentList').datagrid('getSelections');
        if(rows.length==1){
			window.location.href="${pageContext.request.contextPath}/sys/parameters/exportDicPara.do?id="+rows[0].id;
         }else{
            $.messager.alert('提示', '请选择一条记录!', 'info');
         }
	}
	function submitFormExcel(){
		$('#importMask').form('submit',{ 
	            url:"${pageContext.request.contextPath}/sys/parameters/uploadSysDicFile.do?_t="+new Date().getTime(), 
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
						$('#importDesWin').window('close');
	            		$('#dictParentList').datagrid('reload');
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
<div id="cc" class="easyui-layout" style="width:100%;height:100%;">   
		<div class="checkAllBlock"  data-options="region:'east',split:true,collapsed:true" title="子项" style="width:40%;" id="dict">
			<div id="dictList" style="height:100%; width:100%;" data-options="
    					rownumbers:true,
		                singleSelect:true,
		               	autoRowHeight:false,
		                pagination:true,
		                pageSize:10">
		    </div>
		    <div id="tbdict"  style="padding:5px;height:auto">
				<div style="margin-bottom:5px">
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addSecDictW()">新增</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-edit" plain="true" onclick="editSecDictW()">修改</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="delSecDictW()">删除</a>
				</div>
			</div>
		</div>
		<div data-options="region:'center'"  >
			<div id="dictParentList" style="height:100%; width:100%;" data-options="
    					rownumbers:true,
		                singleSelect:true,
		               	autoRowHeight:false,
		                pagination:true,
		                pageSize:10"
		                >
		    </div>
		    <div id="tb" style="padding:5px;height:auto">
				<div style="margin-bottom:5px">
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="dictAddW()">新增</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-edit" plain="true" onclick="dictEditW()">修改</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="dictDelW()">删除</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-enter" plain="true" onclick="sysDicImport()" >系统字典导入</a>
				    <a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-out"   plain="true" onclick="sysDicExport()" >系统字典导出</a>
					
					<!--  
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-undo" plain="true" onclick="dictStartW()">重读配置</a>
					-->
				</div>
				<div class="searchBoxW">
						<input id="searchId" class="easyui-searchbox" data-options="searcher:search" >
					
				</div>
			</div>
		</div>
	
	<!--  <div data-options="region:'east',split:true," style="width:40%;padding:5px;" id="dict">
		   <div title="子项" id="dictList" style="height:100%; width:100%;" data-options="
    					rownumbers:true,
		                singleSelect:true,
		               	autoRowHeight:false,
		                pagination:true,
		                pageSize:10">
		    </div>
		    <div id="tbdict"  style="padding:5px;height:auto">
				<div style="margin-bottom:5px">
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addSecDictW()">新增</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-edit" plain="true" onclick="editSecDictW()">修改</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="delSecDictW()">删除</a>
				</div>
			</div>
		</div>
		<div data-options="region:'center'" style="padding: 5px;">
			<div id="dictParentList" title='字典项' style="height:100%; width:100%;" data-options="
    					rownumbers:true,
		                singleSelect:true,
		               	autoRowHeight:false,
		                pagination:true,
		                pageSize:10"
		                >
		    </div>
		    <div id="tb" style="padding:5px;height:auto">
				<div style="margin-bottom:5px">
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="dictAddW()">新增</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-edit" plain="true" onclick="dictEditW()">修改</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="dictDelW()">删除</a>
					<a  href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-undo" plain="true" onclick="dictStartW()">重读配置</a>
				</div>
				<div class="searchBoxW">
						<input id="searchId" class="easyui-searchbox" data-options="searcher:search" >
					
				</div>
			</div>
		</div>	-->	
	<div id="parentWin" style="display:none;" >
		<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
		    <input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="visibility: hidden;"/>   
		    <input class="easyui-validatebox" type="text" name="id" data-options="required:false" style="visibility: hidden;"/>   
	  		<div class="parametersSet clearfix"> 
	             <div class="clearfix parameterDl">
			       <label for="seq">序号:</label>   
			       <input class="easyui-validatebox" type="text" name="seq" data-options="required:true,validType:['number','length[0,6]']" />   
			   		<span class="inputRequired">*</span>
			   	 </div>	   
			    <div class="clearfix parameterDl">
			       <label for="name">字典值类型:</label>   
			       <input id="parentName" class="easyui-validatebox" type="text" name="name" data-options="required:true,validType:['name','maxLength']" />   
			    	<span class="inputRequired">*</span>
			    </div>
			</div>  
			<div class="parametersSet clearfix"> 
			    <div class="clearfix parameterDl">
			       <label for="code">代码:</label>   
			       <input class="easyui-validatebox" type="text" name="code" data-options="required:true,validType:['name','maxLength','noChinese']" />   
			       <span class="inputRequired">*</span>
			    </div>
			    <div class="clearfix parameterDl">
			       <label for="value">含义:</label>   
			       <input class="easyui-validatebox" type="text" name="value" data-options="required:true,validType:['name','maxLength']" />   
			   	   <span class="inputRequired">*</span>
			    </div>
		 	</div>
		    <div>   
		        <label for="description">描述:</label>
		        <textarea name="description" class="easyui-validatebox" style="width:502px;height:120px;border:1px solid #dadada;" data-options="validType:['description']"></textarea>
		    </div> 
		    <div class="submitButton">  
			    <a class="easyui-linkbutton" 
					style="margin-left: 70px; margin-top: 20px;"
					onclick="saveParent()">确定</a>
				<a class="easyui-linkbutton" 
					style="margin-left: 70px; margin-top: 20px;"
					onclick="clearAndClose()">取消</a>
			</div>
		</form>
	</div> 	
	
	
	<!-- 子项增加/修改 -->
	<div id="dictWin" style="display:none" >
		<form id="dictForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
		    <input class="easyui-validatebox" type="text" id="dict_submit_mode" name="parent_submit_mode" data-options="required:false" style="visibility: hidden;"/>   
		    <input class="easyui-validatebox" type="text" name="id" data-options="required:false" style="visibility: hidden;"/>   
		    <input class="easyui-validatebox" type="text" name="parentId" data-options="required:false" style="visibility: hidden;"/>   
            <div class="parametersSet clearfix"> 
	            <div class="clearfix parameterDl">
			       <label for="seq">序号:</label>   
			        <input class="easyui-validatebox" type="text" name="seq" data-options="required:true,validType:['number','length[0,6]']" />   
			    	<span class="inputRequired">*</span>
			    </div>  
			    <div class="clearfix parameterDl">
			        <label for="name">字典值类型:</label>   
			        <input id="name" class="easyui-validatebox" type="text" name="name" data-options="required:true,validType:['maxLength']" />   
			    	<span class="inputRequired">*</span>
			    </div>
		   </div>
		   <div class="parametersSet clearfix"> 
			    <div class="clearfix parameterDl">
			       <label for="code">代码:</label>   
			        <input class="easyui-validatebox" type="text" name="code" data-options="required:true,validType:['name','maxLength']" />   
			    	<span class="inputRequired">*</span>
			    </div>
			    <div class="clearfix parameterDl">
			        <label for="value">含义:</label>   
			        <input class="easyui-validatebox" type="text" name="value" data-options="required:true,validType:['maxLength']" />   
			        <span class="inputRequired">*</span>
			    </div>
		  </div>
		  <div class="parametersSet clearfix"> 
			    <div class="clearfix parameterDl">
			        <label for="enabledFlag">开启:</label>     
				    <select class="easyui-combobox" name="enabledFlag" style="width:100px;" data-options="panelHeight:'auto'">   
								    <option value="0">生效</option>   
								    <option value="1">失效</option> 
								</select>
			    </div>
			    <div class="clearfix parameterDl">   
			        <label for="description">描述:</label>
			        <textarea name="description" class="easyui-validatebox" style="width:496px;height:120px;border:1px solid #dadada;" data-options="validType:['description']"></textarea>   
			    </div>
			</div>   
			<div class="submitButton">
			    <a class="easyui-linkbutton" 
					style="margin-left: 70px; margin-top: 20px;"
					onclick="saveDict()">确定</a>
				<a class="easyui-linkbutton" 
					style="margin-left: 70px; margin-top: 20px;"
					onclick="clearAndCloseDict()">取消</a>
			</div>
		</form>
	</div> 		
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
</body>
</html>