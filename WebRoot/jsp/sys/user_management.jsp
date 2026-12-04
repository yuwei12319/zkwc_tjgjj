<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";

%>
<!DOCTYPE html>
<html>
	<head>
  		<base href="<%=basePath%>">
		<title>用户管理</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/default/easyui.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
		<script type="text/javascript">
		$(function(){	
	var TOOL_BAR = [{
		id : 'add',
		text : '增加',
		iconCls : 'icon-add',
		handler : function() {
		 $('#parentForm').form('reset');
				$('#parentWin').window({    
				    width:800,    
				    height:500,
				    title:'用户管理》用户管理》添加用户',
				    inline:false,
				    shadow:true,    
				    modal:true
				});
				
			  $('#parent_submit_mode').val("add"); 
			  $('#groupName').combobox({
				url:'${pageContext.request.contextPath}/sys/userGroup/queryGroupNameAndId.do',  
				method:'get',  
    			valueField:'code',
    			
    			textField:'value',
    			editable:false,
    			panelHeight:'auto'
			});
			    var data = $('#groupName').combobox('getData');
			   
				if (data.length > 0) {
	            $('#groupName').combobox('select', data[0].value);
              }
			  $("#parentWin").css("visibility","visible");   
			  $('#parentWin').show();
			  
		      $('#parentWin').window('open');
		      $('#parentWin').window('center');
		}
	}, {
		id : 'edit',
		text : '修改',
		iconCls : 'icon-edit',
		handler : function() {
			  var selectedArray = $('#userList').datagrid('getSelections');
			  if(selectedArray.length==1){
				  $('#parentWin').window({    
					  
					   width:800,    
				    height:500,
				    title:'用户管理》用户管理》添加用户',
				    inline:false,
				    shadow:true,    
				    modal:true

					});
			      $('#parent_submit_mode').val("update");
				  var id =selectedArray[0].userId;
				  var url= "${pageContext.request.contextPath}/sys/users/selectUserById.do?id="+id;
				  
				  $('#parentForm').form('load',url); 
				    $('#groupName').combobox({
				url:'${pageContext.request.contextPath}/sys/userGroup/queryGroupNameAndId.do',  
				method:'get',  
    			valueField:'code',
    			
    			textField:'value',
    			editable:false,
    			panelHeight:'auto'
			});
			    var data = $('#groupName').combobox('getData');
			   
				if (data.length > 0) {
	            $('#groupName').combobox('select', data[0].value);
              }
				  $("#parentWin").css("visibility","visible");   
				  $('#parentWin').show();
			      $('#parentWin').window('open');
			      $('#parentWin').window('center');

			  }
			  else{
					$.messager.alert('提示', '请选择一条记录!', 'info');
			  } 

		}
	}, {
		id : 'del',
		text : '删除',
		iconCls : 'icon-remove',
		handler : function() {
			  var selectedArray = $('#userList').datagrid('getSelections');
			  var ids ='';
			  $.each(selectedArray,function(){
				  ids +=this.userId+','
				  
			  });
			  
			  if(selectedArray.length>=1){
			  
			  			var str = selectedArray.length + '条数据将被删除,是否继续?';
			  			$.messager.confirm('提示',str,function(flag){
			  
			               if(flag){
			               			
						            var id =ids;
						            alert(id);
						            
									$.ajax({
					                			cache: true,
					                			type: "POST",
					                			url:"${pageContext.request.contextPath}/sys/users/deleteByPrimaryKey.do?id="+id,
					                			async: false,
					                			dataType:"json",
					                			success: function(data) {
					                				if(data.success){ 
													   // $.messager.alert('成功',data.message, 'info');
													    $('#userList').datagrid('reload');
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
	}, {
		id : 'edit',
		text : '修改',
		iconCls : 'icon-edit',
		handler : function() {}
		
	} ];
	

	$('#userList').datagrid({    
    	url:'${pageContext.request.contextPath}/sys/users/list.do',
    	checkOnSelect: true,
    	singleSelect:false,
    	columns:[[
			{field:'pk',checkbox:true },
			{field:'userId',title:'序号',width:'13%',hidden:true},
			{field:'userLogin',title:'用户名',width:'13%'},
        	{field:'userName',title:'姓名',width:'13%'},
        	{field:'userEmail',title:'邮箱',width:'13%'},
        	{field:'userPhone',title:'电话',width:'13%'},
        	{field:'customerName',title:'部门',width:'13%'},
        	{field:'userGroupName',title:'用户组',width:'13%'},
        	{field:'code',title:'操作',width:'18%',formatter:function(value,row,index){
        		if(value==null||value==""){
        			var btn = '<input type="button" value="授权" onclick="authorizationToUser(\''+row.userId+'\',\''+row.userLogin+'\')">';
        			return btn;
        		
        		}
        	}},
			
    	]],
    	'toolbar':TOOL_BAR
	});
	
			
	$("#search").click(function(){
			var url="${pageContext.request.contextPath}/sys/users/queryByLike.do?"+$("#myform").serialize();
			// alert(url);
			$('#userList').datagrid({ url:url});
		    //$('#dictParentList').datagrid('reload');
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
        	 
           url="${pageContext.request.contextPath}/sys/users/addUser.do";
        }
        if("update"==parent_submit_mode){
        	url="${pageContext.request.contextPath}/sys/users/updateByPrimaryKeySelective.do";
        }
  		$('#parentForm').form({ 
            url:url, 
			onSubmit: function(){
					        var isValid = $(this).form('validate');
					        alert(isValid);
							if (!isValid){
								$.messager.progress('close');
							}
							 
							return isValid;	            
			},    
			success:function(data){
					        var json = $.parseJSON(data);
                            if(json.success){ 
									$.messager.alert('成功', json.message, 'info');
									$('#userList').datagrid('reload');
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
</script>
<script type="text/javascript">
	function authorizationToUser (userId,userLogin){
		alert(userId+'.'+userLogin);
		$("#enforcePrimaryGroup").val(userId);
		var url="${pageContext.request.contextPath}/sys/users/goToAuthorization.do?userId="+userId+"&userLogin="+userLogin;
		$("#myform").attr("action", url).submit();
		
	}
	

</script>
  </head>
  <body class="easyui-layout">
  
    <div data-options="region:'north',title:'用户查询',split:true"
			style="height: 70px; padding: 8px 15px;">
			<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
				<div style="height: 30px;">
					
					<input id="enforcePrimaryGroup" class="easyui-combobox"
									name="keyword" style="width: 160px;"/>
					<a id="search" class="easyui-linkbutton"
						data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
				</div>
				 
			</form>
		</div>
		<div data-options="region:'center',title:'用户列表'" style="padding: 5px; background: #eee;">
			<div id="userList" style="height: 100%; width: 100%;" data-options="
    												rownumbers:true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10"></div>
				
		 <div id="parentWin" style="visibility: hidden;" >
		 
		 
		<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
		    <input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="visibility: hidden;"/>   
		    <input class="easyui-validatebox" type="text" name="userId" data-options="required:false" style="visibility: hidden;"/>   
            <br/>
		    <div>
		        &emsp;&emsp;&emsp;<label for="code">用户名:</label>   
		        &emsp;&emsp;<input class="easyui-validatebox" type="text" name="userLogin" data-options="required:true" />   
		    </div>
		    <br/>
		    <div>
		        &emsp;&emsp;&emsp;<label for="name">密码:</label>   
		        &emsp;&emsp;<input class="easyui-validatebox" type="password" name="userPassword" data-options="required:true" />   
		    </div>
		    
			<br/>
		    <div>
		        &emsp;&emsp;&emsp;<label for="enabledFlag">确认密码:</label>     
			    &emsp;&emsp;<input class="easyui-validatebox" type="password" name="pwdconfig" data-options="required:true" />  
			    
			    
			    <!--  <select class="easyui-combobox" name="enabledFlag" style="width:100px;" data-options="panelHeight:'auto'">   
							    <option value="0">生效</option>   
							    <option value="1">失效</option> 
							</select>
							-->
		    </div>
		    
		    <br/> 
		    <div>   
		        &emsp;&emsp;&emsp;<label for="seq">姓名:</label>
		        &emsp;&emsp;<input class="easyui-validatebox" type="text" name="userName" data-options="required:true" />   
		    </div> 
		     <div>   
		        &emsp;&emsp;&emsp;<label for="seq">电话:</label>
		        &emsp;&emsp;<input class="easyui-validatebox" type="text" name="userPhone" data-options="required:true" />   
		    </div>  
		    <div>   
		        &emsp;&emsp;&emsp;<label for="seq">部门:</label>
		        &emsp;&emsp;<input class="easyui-validatebox" type="text" name="customerName" data-options="required:true" />   
		    </div>
		    <div>   
		        &emsp;&emsp;&emsp;<label for="seq">邮箱:</label>
		        &emsp;&emsp;<input class="easyui-validatebox" type="text" name="userEmail" data-options="required:true" />   
		    </div> 
		      
		     <div>   
		        &emsp;&emsp;&emsp;<label for="seq">是否允许运行时更改模板:</label>
		        &emsp;&emsp;<input class="easyui-validatebox" type="checkbox" name="status" data-options="required:true" />   
		         &emsp;&emsp;<input class="easyui-validatebox" type="checkbox" name="status" data-options="required:true" /> 
		    </div>
		    <div>   
		        &emsp;&emsp;&emsp;<label for="seq">用户组:</label>
		        &emsp;&emsp;<select class="easyui-combobox" id="groupName" name="userGroupName" style="width:100px;" data-options="panelHeight:'auto'">   
										</select>
		    </div>
		     
		    <div>   
		        &emsp;&emsp;&emsp;<label for="seq">描述:</label>
		        &emsp;&emsp;<input class="easyui-validatebox" type="text" name="description" data-options="required:true" />   
		    </div>
		   
		    <a class="easyui-linkbutton" data-options="iconCls:'icon-ok'"
				style="margin-left: 60px; margin-top: 20px;"
				onclick="saveParent()">确定</a>
			<a class="easyui-linkbutton" data-options="iconCls:'icon-cancel'"
				style="margin-left: 60px; margin-top: 20px;"
				onclick="clearAndClose()">取消</a>
		</form>
	</div> 	
	
	 
	 
	 
	             							
  </body>
</html>
