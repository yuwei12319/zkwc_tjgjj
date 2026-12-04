<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";

%>
<!DOCTYPE html>
<html>
	<head>
  		<base href="<%=basePath%>">
		<title>用户组管理</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<script type="text/javascript">
	$(function(){	
	var TOOL_BAR = [{
		id : 'add',
		text : '增加',
		iconCls : 'icon-add',
		handler : function() {
				$('#parentWin').window({    
				    title:'用户管理》用户组管理》添加用户组', 
				     width:800,    
				    height:500,
				    inline:false,
				    shadow:true,    
				    modal:true
				});
			  $('#parentForm').form('reset');
			  $('#parent_submit_mode').val("add"); 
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
			  var selectedArray = $('#userGroupList').datagrid('getSelections');
			  if(selectedArray.length==1){
				  $('#parentWin').window({ 
					    title:'用户管理》用户管理》修改用户组',
					  	 width:800,    
				    height:500,
				    inline:false,
				    shadow:true,    
				    modal:true
					});
			      $('#parent_submit_mode').val("update");
				  var id =selectedArray[0].userGroupId;
				  var url= "${pageContext.request.contextPath}/sys/userGroup/selectByPrimaryKey.do?userGroupId="+id;
				  $('#parentForm').form('load',url); 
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
		//获得list中选中的对象
			  var selectedArray = $('#userGroupList').datagrid('getSelections');
		//声明变量用于存储各个对象中userGroupId属性值
			  var ids ='';
		//遍历对象获取值
			  $.each(selectedArray,function(){
				  ids +=this.userGroupId+','
				  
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
					                			url:"${pageContext.request.contextPath}/sys/userGroup/batchDelete.do?userGroupId="+id,
					                			async: false,
					                			dataType:"json",
					                			success: function(data) {
					                				if(data.success){ 
													   // $.messager.alert('成功',data.message, 'info');
													    $('#userGroupList').datagrid('reload');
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
	} 
	 ];
	
	
	$('#userGroupList').datagrid({    
    	url:'${pageContext.request.contextPath}/sys/userGroup/queryAllUserGroup.do',
    	checkOnSelect: true,
    	singleSelect:false,
    	columns:[[
			{field:'pk',checkbox:true },
			{field:'userGroupId',title:'序号',width:'13%',hidden:true},
			{field:'userGroupName',title:'用户组',width:'20%'},
			{field:'asdf',title:'包含用户',width:'20%',formatter:function(value,row,index){
					 var btn = '<a id="lookOver" onclick="lookOver(\''+row.userGroupId+'\')" href="javascript:void(0)">查看用户</a>';
					 return btn;
				}},
			{field:'authorizeStatus',title:'授权状态',width:'10%',formatter:function(value,row,index){
					if(value==0){
						value='未授权';
						return value;
					}
					if(value==1){
						value='已授权';
						return value;
					}
				}},
			{field:'authorizeDate',title:'授权时间',width:'30%'},
			{field:'operate',title:'操作',width:'20%',
				formatter:function(value,row,index){//菜单授权
					 var btn = '<a id="editcls" onclick="editMenu(\''+row.userGroupId+'\',\''+row.userGroupName+'\')" href="javascript:void(0)">菜单授权</a>'+
'&nbsp;<a id="addUser" href="${pageContext.request.contextPath}/jsp/sys/add_user_to_group.jsp?userGroupId='+row.userGroupId+'&userGroupName='+row.userGroupName+'">添加用户</a>'
					 return btn;
				}
			}
    	]],
    	'toolbar':TOOL_BAR
	});
	
			
	$("#search").click(function(){
			var url="${pageContext.request.contextPath}/sys/userGroup/queryByLike.do?"+$("#myform").serialize();
			// alert(url);
			$('#userGroupList').datagrid({ url:url});
		    //$('#dictParentList').datagrid('reload');
	});

			
			
			
});
	function lookOver(relationalId){
		$('#showUserList').window({
				width:600,    
			    height:400,    
			    modal:true,
			    title:'用户列表'
		
		
		});
		$('#showUserList').datagrid({    
    	url:"${pageContext.request.contextPath}/sys/UserGroupRelational/queryAllUsersByUserGroupIds.do?userGroupIds="+relationalId,
    	checkOnSelect: true,
    	singleSelect:false,
    
    	columns:[[
			{field:'pk',checkbox:true },
			{field:'userId',title:'序号',width:'13%',hidden:true},
			{field:'userLogin',title:'用户名',width:'13%'},
			{field:'us',title:'操作',width:'13%',formatter:function(value,row,index){
				var btn = '<a id="removeFromGroup" href="javascript:void(0)" onclick="removeFromGroup(\''+ row.userId +'\',\''+row.userLogin+'\')" >移除用户</a>';
					 return btn;
				}}
			
    	]]
    	});
	}
	function removeFromGroup(userId,userLogin){
		var str  = userLogin+'用户将从组中移除？';
		$.messager.confirm('提示',str,function(flag){
			if(flag){
				$.ajax({
					cache: true,
					type: "POST",
					url:"${pageContext.request.contextPath}/sys/UserGroupRelational/deleteByUserID.do?userID="+userId,
					async: false,
					dataType:"json",
					success: function(data) {
					if(data.success){ 
									// $.messager.alert('成功',data.message, 'info');
									$('#showUserList').datagrid('reload');
												    }
					                			}
					
				});
			}
		});
		
	}
//用户组菜单授权界面回显
function editMenu(id,name){
		$('#menuDes').val("");//清空描述
		$('#userGroupId').val(id);//给隐藏域设置值
		$('#tt').tree({    
		    url:"${pageContext.request.contextPath}/sys/menu/getMenu.do",
		    checkbox:true,
		    onLoadSuccess:function(){
		    	$.ajax({//获取被选中的
					 url:"${pageContext.request.contextPath}/sys/menu/getMenuByUserGroupId.do?userGroupId="+id,
		             dataType:"json",
		             cache:false,
		             async:false,
		             success:function(data){
		             	var flag=0;
						$(data).each(function(i,obj){
							if(flag==0){
								$('#menuDes').val(obj.description);//给描述设置值
								flag++;
							}
		              		var n = $("#tt").tree('find',obj.menuId);
							//alert(obj.menuId+"===="+n.id);
							if(n){
								$("#tt").tree('check',n.target);
							}
						});
		             },
		             error:function(){alert("请求数据错误");}
				});
		    }
		});
		
		$('#name').val(name);
		$('#editMenu').window({    
				    width:800,    
				    height:500,
				    title:'用户管理》授权管理',
				    inline:false,
				    shadow:true,    
				    modal:true,
				});
	    //$('#editMenu').form('reset');
	    $("#editMenu").css("visibility","visible"); 
	    $('#editMenu').show();
        $('#editMenu').window('open');
        $('#editMenu').window('center');
}
function clearAndClose(){
          $('#parentForm').form('reset');
          $('#parentWin').window('close');
}
function saveParent(){
        var parent_submit_mode=$('#parent_submit_mode').val();
        var url="";
        if("add"==parent_submit_mode){
        	 
           url="${pageContext.request.contextPath}/sys/userGroup/addUserGroup.do";
        }
        if("update"==parent_submit_mode){
        	url="${pageContext.request.contextPath}/sys/userGroup/updateByPrimaryKeySelective.do";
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
									$('#userGroupList').datagrid('reload');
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

//重置树形弹窗
function clearMenu(){
	$('#tt').tree("reload");
	$('#menuDes').val("");
}

//保存用户组菜单授权
function saveMenu(){
	var menuId=[];
	var nodes = $('#tt').tree('getChecked');
	if(nodes==""){
		$.messager.alert('提示',"请选择菜单!","info");
		return;
	}
	$(nodes).each(function(i,obj){
		//alert(obj.id);
		menuId.push(obj.id);
	});
	$.ajax({
		cache: true,
		type: "get",
		url:"${pageContext.request.contextPath}/sys/menu/updataUserMenuPermission.do?menuId="+menuId+"&"+$("#editMenuForm").serialize(),
		async: false,
		dataType:"json",
		success: function(data) {
			if(data.success){
				$.messager.alert('成功', data.message, 'info');
				$('#userGroupList').datagrid('reload');
				$('#editMenu').window('close');
			}
		},
		error:function(){alert("发送请求失败");}
    });
}	
</script>
		
  </head>
  <body class="easyui-layout">
    
    <div data-options="region:'north',title:'用户组查询',split:true"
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
		<!-- 用于显示用户列表的div -->
		<div id="showUserList"></div>
		<!-- 用户分配到用户组 -->
		<div id ="addUserToGroup" style="visibility: hidden;" >
			
		</div>
		<div data-options="region:'center',title:'用户组列表'" style="padding: 5px; background: #eee;">
			<div id="userGroupList" style="height: 100%; width: 100%;" data-options="
    												rownumbers:true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10"></div>
		   
		 <div id="parentWin" style="visibility: hidden;" >
		 
		<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
		    <input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="visibility: hidden;"/>   
		    <input class="easyui-validatebox" type="text" name="userGroupId" data-options="required:false" style="visibility: hidden;"/>   
            <br/>
		    <div>
		        &emsp;&emsp;&emsp;<label for="code">用户组:</label>   
		        &emsp;&emsp;<input class="easyui-validatebox" type="text" name="userGroupName" data-options="required:true" />   
		    </div>
		    <br/>
		    <div>
		        &emsp;&emsp;&emsp;<label for="name">描述:</label>   
		        &emsp;&emsp;<textarea id="" rows=5 name="description"  class="textarea easyui-validatebox" ></textarea>   
		    </div>
		    
			
		    <a class="easyui-linkbutton" data-options="iconCls:'icon-ok'"
				style="margin-left: 60px; margin-top: 20px;"
				onclick="saveParent()">确定</a>
			<a class="easyui-linkbutton" data-options="iconCls:'icon-cancel'"
				style="margin-left: 60px; margin-top: 20px;"
				onclick="clearAndClose()">取消</a>
		</form>
	</div> 
	
	 <div id="editMenu" style="visibility: hidden;" >
		 
		<form id="editMenuForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
		    <input class="easyui-validatebox" type="text" id="userGroupId" name="userGroupId" data-options="required:false" style="visibility: hidden;"/>   
            <br/>
		    <div>
		        &emsp;&emsp;&emsp;<label for="code">组名:</label>   
		        &emsp;&emsp;<input id="name" class="easyui-validatebox" type="text" name="userGroupName" data-options="required:true" disabled="disabled"/>   
		    </div>
		    <br/>
		    <div>
		        &emsp;&emsp;&emsp;<label for="name">菜单:</label>
		    	&emsp;&emsp;<ul id="tt"></ul>
		    </div>
		    <br/>
		    <div>
		        &emsp;&emsp;&emsp;<label for="name">描述:</label>   
		        &emsp;&emsp;<input id="menuDes" class="easyui-validatebox" type="text" name="description" data-options="required:true" />   
		    </div>
		    
			
		    <a class="easyui-linkbutton" data-options="iconCls:'icon-ok'"
				style="margin-left: 60px; margin-top: 20px;"
				onclick="saveMenu()">确定</a>
			<a class="easyui-linkbutton" data-options="iconCls:'icon-cancel'"
				style="margin-left: 60px; margin-top: 20px;"
				onclick="clearMenu()">重置</a>
		</form>
	</div> 			
  </body>
</html>