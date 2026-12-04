<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jstl/core_rt" prefix="c"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";

%>
<!DOCTYPE html>
<html>
	<head>
  	<base href="<%=basePath%>">
	<meta charset="UTF-8">
	<meta http-equiv="X-UA-Compatible" content="IE=edge">
	<title>权限矩阵</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<style>
		/* ===== 角色配置 AI 科技感样式 ===== */
		/* 操作图标 */
		.operate-icon.ai-op-edit{
			background:url(${pageContext.request.contextPath}/themes/images/ai-op-edit.svg) no-repeat center center !important;
			background-size:18px 18px !important;
		}
		.operate-icon.ai-op-useradd{
			background:url(${pageContext.request.contextPath}/themes/images/ai-op-useradd.svg) no-repeat center center !important;
			background-size:18px 18px !important;
		}
		.operate-icon.ai-op-auth{
			background:url(${pageContext.request.contextPath}/themes/images/ai-op-auth.svg) no-repeat center center !important;
			background-size:18px 18px !important;
		}
		.operate-icon.ai-op-delete{
			background:url(${pageContext.request.contextPath}/themes/images/ai-op-delete.svg) no-repeat center center !important;
			background-size:18px 18px !important;
		}
		.operate-icon.ai-op-usergroup{
			background:url(${pageContext.request.contextPath}/themes/images/ai-op-usergroup.svg) no-repeat center center !important;
			background-size:18px 18px !important;
		}
		.operate-icon{transition:transform .15s;}
		.operate-icon:hover{transform:scale(1.25);}
		/* 表格头部科技感 */
		.datagrid-header,.datagrid-td-rownumber{
			background:linear-gradient(180deg,#0d3b78 0%,#0a2d63 100%) !important;
		}
		.datagrid-header .datagrid-cell,
		.datagrid-header-rownumber,
		.datagrid-header td,
		.datagrid-header td.datagrid-header-over{
			color:#eaf5ff !important;
			background:transparent !important;
			font-weight:600;
			text-shadow:0 0 6px rgba(90,180,255,0.5);
		}
		/* 表格行 */
		.datagrid-btable tr.datagrid-row-over td{
			background:rgba(30,144,255,0.12) !important;
		}
		.datagrid-btable tr.datagrid-row-selected td{
			background:rgba(0,212,255,0.18) !important;
		}
		.datagrid-view{border:1px solid rgba(90,160,255,0.3);}
		/* 面板标题 */
		.panel-title{color:#eaf5ff !important;text-shadow:0 0 8px rgba(90,180,255,0.5);}
	</style>
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script tpye="text/javascript">
		var paramType= getmap("auth");
	$.extend($.fn.validatebox.defaults.rules, {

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
	    	url:'${pageContext.request.contextPath}/sys/userGroup/queryAllUserGroup.do',
			//data: grid_data,
			loadFilter:function(data){
				if(data && data.rows){
					var hide = ['脱敏复核组','导数单审核组','数据需求组'];
					var list = [];
					for(var i=0;i<data.rows.length;i++){
						if(hide.indexOf(data.rows[i].userGroupName)<0){ list.push(data.rows[i]); }
					}
					data.rows = list;
					data.total = list.length;
				}
				return data;
			},
			pageSize:10,
			fitColumns:true,
			pagination:true,
			pagePosition:"bottom",
			pageList: [10, 20, 50],
	    	columns:[[
				{field:'ck',checkbox:true,width:40 },
	        	{field:'userGroupName',title:'用户组',width:'16%'},
	        	{field:'value',title:'包含用户',width:'16%',formatter:usericon,},
	        	{field:'authorizeStatus',title:'授权状态',width:'16%',formatter:function(value,row,index){return paramType.get(value);}},
	        	{field:'authorizeDate',title:'授权时间',width:'16%'},
				{field:'operate',title:'操作',width:'34%',formatter:operate}
	    	]],
	    	toolbar:"#tb"
		});
		})
		/*包含用户图标*/
			function usericon(value, row, index){
				return '<a href="javascript:void(0)" title="包含用户" onclick="includeUser(\''+row.userGroupId+'\',\''+row.userGroupName+'\')" class="operate-icon ai-op-usergroup"></a>';
			}
		/*用户组添加操作图标*/
		function operate(value, row, index) {
		    return '<a  href="javascript:void(0)" title="修改" onclick="openEditUserGroup(\''+row.userGroupId+'\')"  class="operate-icon ai-op-edit"></a><a href="javascript:void(0)" title="添加用户" onClick="showAddUserToGroup(\''+row.userGroupId+'\',\''+row.userGroupName+'\')" class="operate-icon ai-op-useradd"></a><a href="javascript:void(0)" title="菜单授权" onclick="editMenu(\''+row.userGroupId+'\',\''+row.userGroupName+'\')" class="operate-icon ai-op-auth"></a><a href="javascript:void(0)" title="删除" onclick="cancleGroup(\''+row.userGroupId+'\',\''+row.userGroupName+'\')" class="operate-icon ai-op-delete"></a>';
		}
	</script>
</head>
<body class="easyui-layout">
		<div class="tmcpCenter" region="center" >
			<!-- 用户组管理列表 -->
			<div id="dg" fit="true"  style="height:480px"
					data-options="singleSelect:true,scrollbarSize:0,
											rownumbers:true,
	           						 		autoRowHeight:false,
	            							pagination:true,
	            							pageSize:10">
			</div>
			<div id="tb" style="padding:5px;height:auto;display:none;">
				<div style="margin-bottom:5px">
					<a href="javascript:;" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="openNewUserGroup()">新增</a>
				</div>
				<div class="searchBoxW">
					<input id="searchId">
				</div>
			</div>
		</div>
		<!-- 菜单授权 -->
		<div id="editMenu" style="display:none;width:380px;" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,constrain:true,inline:true">
			<input class="easyui-validatebox" type="text" id="userGroupId" name="userGroupId" style="display: none;"/>
			<form id="editMenuForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
	            <br/>
			    <div>
			       <label for="code">组名:</label><input id="name" type="text" name="userGroupName" data-options="required:true" disabled="disabled"/>
			    </div>
			    <br/>
			    <div>
			        <label for="name" class="menuLabel">菜单:</label>
			    	<ul id="tt" style="display:inline-block;border:1px solid #dadada;width:200px;padding:10px;"></ul>
			    </div>
			    <br/>
			    <div>
			       <label for="name">描述:</label>
			       <textarea id="menuDes"  type="textarea" name="description"  style="height:90px;width:220px;border:1px solid #dadada;" > </textarea>
			    </div>

			</form>
			 <div class="submitButton">
					<button class="easyui-linkbutton"
					style="margin-left: 60px; margin-top: 20px;"
					onclick="clearMenu()">重置</button>
					<button class="easyui-linkbutton"
					style="margin-left: 60px; margin-top: 20px;"
					onclick="saveMenu()">确定</button>
				</div>
		</div>
		<div id="addUserToGroup" class="easyui-window" title="添加用户到组"
					data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,constrain:true,inline:true"
					style="width: 688px;height:400px;display:none;">
			<div class="tmcpLayout">
				<dl class="clearfix">
					<dt>
						用户组:
					</dt>
					<dd id="userGroupNameTranked">
					</dd>
				</dl>
				<form id="parentForm" method="post"
							enctype="application/x-www-form-urlencoded; charset=utf-8">
					<dl class="clearfix">
						<dt class="marginTop">
							源：
						</dt>
						<dd>
							<table border="0">
								<tr>
									<th>
										未分配组的用户
									</th>
									<th></th>
									<th>
										已添加的用户
									</th>
								</tr>
								<tr>
									<td>
										<select id="unAddUsers" class="choseSelect" multiple size="5"
													name="list1">
										</select>
									</td>
									<td>
										<input class="removeBtnLeft" type="button" value=" "
													onclick="move(this.form.list1,this.form.list2)" name="B1">
										<br>
										<input class="removeBtnRight" type="button" value=""
													onclick="move(this.form.list2,this.form.list1)" name="B2">
									</td>
									<td>
										<select id="addedUsers" class="choseSelect" multiple size="5"
													name="list2">
										</select>
									</td>
								</tr>
							</table>
						</dd>
					</dl>
					<dl class="clearfix">
						<dt>
							描述:
						</dt>
						<dd>
						<textarea class="easyui-validatebox" id="addUserDescription" name="description" style="height:60px;width:457px;"
							data-options="validType:'description'"></textarea>
						</dd>
					</dl>

				</form>
				<div class="submitButton">
						<button href="javascript:void(0)"
							class="easyui-linkbutton linkbuttonFront" onclick="clearUserToGroupForm()">
							重置
						</button>
						<button href="javascript:void(0)" class="easyui-linkbutton"
									onclick="submitForm()">
							确认
						</button>
					</div>
			</div>
		</div>
	<!-- 用户组管理新增提示 -->
		<div id="userGroupAddSuccess" class="easyui-window" title="提示信息" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false, closed:true,constrain:true,inline:true" style="width:250px;display:none;">
			<div class="tmcpLayout">
			  <p class="textCenter"><img src="${pageContext.request.contextPath }/images/tips.png" alt=""></p>
			  <p class="textCenter sucessTips" id="sucessTips"></p>
			  <p class="textCenter"><button class="sucessButton" onclick="hidenTip()">确认</button></p>
			</div>
		</div>
		<!-- 包含用户 -->
		<div id="includeUser" class="easyui-window" title="" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,constrain:true,inline:true" style="width:340px;height:400px;display:none;">
			<table id="containList" class="easyui-datagrid"  data-options="rownumbers:true,singleSelect:true,method:'get',sortable:true,data:containList,fitColumns:true,striped:false,">
			    <thead>
					<tr>
						<th field="ck" checkbox="true"></th>
						<th data-options="field:'userId',sortable:true,width:200,hidden:true">用户ID</th>
						<th data-options="field:'userLogin',sortable:true,width:200">用户名</th>
						<th data-options="field:'operate',formatter:cancel,width:100">操作</th>
					</tr>
			    </thead>
			    <tbody>
				</tbody>
			</table>
		</div>
		<!-- 用户组新增 -->
		<div id="userGroupAdd" class="easyui-window" title="" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false, closed:true,constrain:true,inline:true" style="width:340px;display:none;">

			<div class="tmcpLayout">
				<input  type="text" id="parent_submit_mode" name="parent_submit_mode" style="display:none" />
				<form id="userGroupAddForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
			    <input class="easyui-validatebox" type="text" id="userGroupId1" name="userGroupId" style="display:none" />
				    <dl class="clearfix">
				    	<dt>名称:</dt>
				    	<dd>
				    		<input class="easyui-validatebox" type="text" name="userGroupName" id="userGroupNameAddForm" data-options="required:true,validType:['length[2,30]','name']" >
				    		<span class="inputRequired">*</span>
				    	</dd>
				    </dl>
				    <dl class="clearfix">
				    	<dt>描述:</dt>
				    	<dd><textarea name="description" id="descriptionAddForm"	style="height:60px;"></textarea></dd>
				    </dl>
				    </form>
			    <div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearAddUserGroupForm()">重置</button>
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="saveUserGroup()">确认</button>
				</div>
			</div>
		</div>
	<script type="text/javascript">
	//tUserGroupId 为临时存储数据，用完清掉，或者用之前在清楚重新存储从新取
	var tUserGroupId="";
	var tUserGroupName="";
	$.ajaxSettings.async = false;//设置为同步

		//新建用户组打开窗口
		function openNewUserGroup(){
			$("#userGroupAddForm").form('reset');
			$('#parent_submit_mode').val('add');
			$('#userGroupNameAddForm').attr('readonly',false);

			$('#userGroupAdd').window({ inline:false, title:'新增用户组'});
			$("#userGroupAdd").css("visibility","visible");
			$('#userGroupAdd').show();
			$("#userGroupAdd").window("open");
			$("#userGroupAdd").window('center');
		}
		//修改用户组打开窗口
		function openEditUserGroup(userGroupId){
			$("#userGroupAddForm").form('reset');
			$("#userGroupNameAddForm").attr('readonly','readonly');
			$('#parent_submit_mode').val('update');
			//var selectedArray = $('#dg').datagrid('getSelections');
			//if(selectedArray.length==1){
				  $('#userGroupAdd').window({ inline:false, title:'修改用户组'});
			      $('#parent_submit_mode').val("update");
				  //var id =selectedArray[0].userGroupId;
				  var url= "${pageContext.request.contextPath}/sys/userGroup/selectByPrimaryKey.do?userGroupId="+userGroupId;
				  $('#userGroupAddForm').form('load',url);
				  $("#userGroupAdd").css("visibility","visible");
				  $('#userGroupAdd').show();
			      $('#userGroupAdd').window('open');
			      $('#userGroupAdd').window('center');
			//  }
			//  else{
					//$.messager.alert('提示', '请选择一条记录!', 'info');
			//  }
		}
		//更新或者新增的保存
		function saveUserGroup(){
			var isUpdateOrNew = $('#parent_submit_mode').val();
			var url ="";
			if('add'==isUpdateOrNew){
				 url="${pageContext.request.contextPath}/sys/userGroup/addUserGroup.do";
			}
			if("update"==isUpdateOrNew){
        		url="${pageContext.request.contextPath}/sys/userGroup/updateByPrimaryKeySelective.do";
        	}
			$('#userGroupAddForm').form('submit',{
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
										$('#userGroupAdd').window('close');
										if('add'==isUpdateOrNew){
											$('#sucessTips').text("添加用户组成功！");
											//var a = $('.textCenter sucessTips');
											//alert(a);
										}else{
											$('#sucessTips').text("修改用户组成功！");
										}
										$('#userGroupAddSuccess').window('open');
										setTimeout(function(){
								    		$("#userGroupAddSuccess").window('close');
										}, 1000);
										$('#dg').datagrid('reload');
								}
								else{
								     $.messager.alert('失败', json.message, 'error');
								}
				}
		  });
	    }

		//查看用户组下的用户
		function includeUser(userGroupId,userGroupName){
			//alert(userGroupId);
			$('#includeUser').window({title:userGroupName});
			$('#containList').datagrid({
	    	url:"${pageContext.request.contextPath}/sys/UserGroupRelational/queryAllUsersByUserGroupIds.do?userGroupIds="+userGroupId,
	    	checkOnSelect: true,
	    	singleSelect:false,
	    	});
			$("#includeUser").css("visibility","visible");
				  $('#includeUser').show();
			      $('#includeUser').window('open');
			      $('#includeUser').window('center');

		}
		/*包含用户弹框操作图标*/
		function cancel(value, row, index){
			return '<a href="javascript:void(0)" onclick="cancelUserFromGroup(\''+ row.userId +'\',\''+row.userLogin+'\')" class="operate-icon icon-cancel"></a>';
		}
		//删除用户组下的用户
			function cancelUserFromGroup(userId,userLogin){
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
						                $('#containList').datagrid('reload');
									    $.messager.alert('提示', data.message , 'info');
								    }else{
								        $.messager.alert('提示', data.message , 'error');
								     }
						}
					});
				}
			});
		}
		//关闭提示按钮
		function hidenTip(){
			$('#userGroupAddSuccess').window('close');
			$('#dg').datagrid('reload');
		}
		//删除用户组
		function cancleGroup(userGroupId,userGroupName){
			var str  = userGroupName+'用户组删除？';
			$.messager.confirm('提示',str,function(flag){
				if(flag){
					$.ajax({
						cache: true,
						type: "POST",
						url:"${pageContext.request.contextPath}/sys/userGroup/deleteuserGroupAndRemoveUsers.do?userGroupId="+userGroupId,
						async: false,
						dataType:"json",
						success: function(data) {
							 if(data.success){
									    $('#dg').datagrid('reload');
							            $.messager.alert('成功', "已将"+userGroupName+"删除同时解除该组下"+data.message.split(",")[1]+"个用户", 'info');
								    }else{
								        $.messager.alert('提示', data.message , 'error');
								     }
						}
					});
				}
			});
		}
		//打开分配用户到组窗口并回显
		function showAddUserToGroup(userGroupId,userGroupName){
			tUserGroupId= "";
			tUserGroupId= userGroupId;
			loadData2(userGroupId,userGroupName);
			$("#addUserToGroup").window('open');
			$('#addUserToGroup').window('center');
		}
		//打开 菜单授权并回显树图
		function editMenu(id,name){
		$('#userGroupId').val(id);//设置用户组ID
		$('#menuDes').val("");//清空描述
		//$('#userGroupId').val(id);//给隐藏域设置值
		tUserGroupId= "";
		tUserGroupId= id;
		//alert(tUserGroupId);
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
				    width:420,
				    height:400,
				    title:'权限矩阵-授权管理',
				    inline:false,
				    shadow:true,
				    modal:true,
				});
	    //$('#editMenu').form('reset');
	    $("#editMenu").css("visibility","visible");
	    $('#editMenu').show();
        $('#editMenu').window('open');
        $('#editMenu').window('center');
}		//重置树
		function clearMenu(){
			var id = $('#userGroupId').val();
			$('#tt').tree("reload");
	    	$.ajax({//获取被选中的
				 url:"${pageContext.request.contextPath}/sys/menu/getMenuByUserGroupId.do?userGroupId="+id,
	             dataType:"json",
	             cache:false,
	             async:false,
	             success:function(data){
					if(data.length>0){
						$('#menuDes').val(data[0].description);//给描述设置值
					}else{
						$('#menuDes').val('');
					}
	             }
			});
		}
		//初始用户组分配用户的数据
		function loadData2(userGroupId,userGroupName){
			$("#unAddUsers,#addedUsers").empty();
			$("#addUserDescription").val('');
			tUserGroupName = userGroupName;
			$.ajax( {
				url : '${pageContext.request.contextPath}/sys/UserGroupRelational/getUserAndGroupInfo.do?userGroupId='+userGroupId,
				method : 'post',
				dataType : 'json',
				success : function(data) {
					$("#userGroupNameTranked").text(userGroupName);
					var unAddStr = '';
					$.each(data.notInUserGroupsOfUsers, function(i, v) {
						unAddStr += '<option value=' + v.userId + '>'+ v.userName + '</option>';
					});
					$("#unAddUsers").append(unAddStr);
					var addStr = '';
					$.each(data.userGroupsOfUsers, function(i, v) {
						addStr += '<option value=' + v.userId + '>'+ v.userName + '</option>';
					})
					$("#addedUsers").append(addStr);
					$("#addUserDescription").val(data.userGroup.description1);
				}
			});
		}
		function loadData(userGroupId,userGroupName) {
			$("#unAddUsers,#addedUsers").empty();
			tUserGroupName = userGroupName;
			//$("#userNames").empty();
			//查询没有分配到组的用户数据
			$.ajax( {
						url : '${pageContext.request.contextPath}/sys/UserGroupRelational/getUnAuthorityUser.do?userGroupId='+userGroupId,
						method : 'post',
						dataType : 'json',
						success : function(data) {
							$("#userGroupNameTranked").text(userGroupName);
							var unAddStr = '';
							$.each(data, function(i, v) {
								unAddStr += '<option value=' + v.USER_ID + '>'
										+ v.USER_LOGIN + '</option>';
							})
							$("#unAddUsers").append(unAddStr);
							$.each(data, function(i, v) {
								if (i == 0) {
									desc = v.description;
								}
								addStr += '<option value=' + v.userId + '>'
										+ v.userName + '</option>';
							})
							$("#addedUsers").append(addStr);
							$("#desc").val(desc);
						}
					});
			//查询该用户组下的用户数据
			$.ajax( {
						url : '${pageContext.request.contextPath}/sys/UserGroupRelational/getUsersByUserGroupId.do?userGroupId='+userGroupId,
						method : 'post',
						dataType : 'json',
						success : function(data) {
							var addStr = '';
							var desc = '';
							$.each(data, function(i, v) {
								if (i == 0) {
									desc = v.description;
								}
								addStr += '<option value=' + v.userId + '>'
										+ v.userName + '</option>';
							})
							$("#addedUsers").append(addStr);
							$("#desc").val(desc);
						}
					});
		}
		//保存树
		function saveMenu(){
			//alert(tUserGroupId);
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
				data:{userGroupId:tUserGroupId},
				async: false,
				dataType:"json",
				success: function(data) {
					if(data.success){
						$.messager.alert('成功', data.message, 'info');
						$('#dg').datagrid('reload');
						$('#editMenu').window('close');
					}
				},
				error:function(){alert("发送请求失败");}
		    });
		}
		function clearAndClose(){
          $('#parentForm').form('reset');
          $('#parentWin').window('close');
}
	</script>
	<script type="text/javascript">
		//保存用户到组
		function submitForm() {
			var addUserDescpription = $("#addUserDescription").val();
			if(addUserDescpription.length>300){
				return;
			};
			var array = ''; //定义数组
			$("#addedUsers option").each(function() { //遍历所有option
						var txt = $(this).val(); //获取option值
						if (txt != '') {
							array+=txt+','; //添加到数组中
						}
					});
			var desc = $('#addUserDescription').val();
			//alert(array);
			$.ajax( {
						url : '${pageContext.request.contextPath}/sys/UserGroupRelational/saveUsersToUserGroup.do',

						type : 'post',
						data : {userGroupId:tUserGroupId,userIds:array,description:desc},
						dataType : 'json',
						success : function(data) {

							$('#addUserToGroup').window('close');
							$('#dg').datagrid('reload');
							$.messager.alert('成功', data.message, 'info');
						},
						error : function(xhr) {
							alert(xhr.responseText)
							$.messager.alert('失败', "添加用户失败", 'error');
						}
					});
		}

		// 左右互推功能
		sortitems = 1; // Automatically sort items within lists? (1 or 0)
		function move(fbox, tbox) {
			for ( var i = 0; i < fbox.options.length; i++) {
				if (fbox.options[i].selected && fbox.options[i].value != "") {
					var no = new Option();
					no.value = fbox.options[i].value;
					no.text = fbox.options[i].text;
					tbox.options[tbox.options.length] = no;
					fbox.options[i].value = "";
					fbox.options[i].text = "";
					fbox.options[i].selected=false;
				}
			}
			BumpUp(fbox);
			if (sortitems)
				SortD(tbox);
		}
		function BumpUp(box) {
			for ( var i = 0; i < box.options.length; i++) {
				if (box.options[i].value == "") {
					for ( var j = i; j < box.options.length - 1; j++) {
						box.options[j].value = box.options[j + 1].value;
						box.options[j].text = box.options[j + 1].text;
					}
					var ln = i;
					break;
				}
			}
			if (ln < box.options.length) {
				box.options.length -= 1;
				BumpUp(box);
			}
		}

		function SortD(box) {
			var temp_opts = new Array();
			var temp = new Object();
			for ( var i = 0; i < box.options.length; i++) {
				temp_opts[i] = box.options[i];
			}
			for ( var x = 0; x < temp_opts.length - 1; x++) {
				for ( var y = (x + 1); y < temp_opts.length; y++) {
					if (temp_opts[x].text > temp_opts[y].text) {
						temp = temp_opts[x].text;
						temp_opts[x].text = temp_opts[y].text;
						temp_opts[y].text = temp;
						temp = temp_opts[x].value;
						temp_opts[x].value = temp_opts[y].value;
						temp_opts[y].value = temp;
					}
				}
			}
			for ( var i = 0; i < box.options.length; i++) {
				box.options[i].value = temp_opts[i].value;
				box.options[i].text = temp_opts[i].text;
			}
		}
		//查询
	$('#searchId').searchbox({
		searcher:function(value,name){
		//alert(value);
		if(""==$.trim(value)){
			var url = '${pageContext.request.contextPath}/sys/userGroup/queryAllUserGroup.do';
			$('#dg').datagrid({ url:url});
			//$.messager.alert("提示","请不要输入空格进行查询","info");
			return;
		}
		var  url='${pageContext.request.contextPath}/sys/userGroup/queryByLike.do?keyword='+value;
		$('#dg').datagrid({ url:url});
		}
	});
	/*重置用户组新增和修改*/
	function clearAddUserGroupForm(){
		var isUpdateOrNew = $('#parent_submit_mode').val();
		if('add'==isUpdateOrNew){
			$('#userGroupNameAddForm').val('');
			$('#descriptionAddForm').val('');
		}
		if("update"==isUpdateOrNew){
			$('#parent_submit_mode').val("update");
			var userGroupId = $('#userGroupId1').val();
		    var url= "${pageContext.request.contextPath}/sys/userGroup/selectByPrimaryKey.do?userGroupId="+userGroupId;
		    $('#userGroupAddForm').form('load',url);
       	}
	}
	/*重置分配用户到组的表单*/
	function  clearUserToGroupForm(){
		var userGroupId = tUserGroupId;
		var	userGroupName = tUserGroupName;
		$("#userGroupNameTranked").text(userGroupName);
		loadData2(userGroupId,userGroupName);
	}
	//用户组名称校验userGroupName
	//校验姓名userName
	$.extend($.fn.validatebox.defaults.rules, {
			name: {
				validator: function(value, param){
		// /^[\u4E00-\u9FA5A-Za-z0-9_]+$/
		// /^[\u0391-\uFFE5\w]+$/中文下的特殊字符可以通过
					return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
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
			}
		});
	$('#descriptionAddForm').validatebox({
		required:false,
		validType: ['length[2,100]']
	});
	$('#userGroupNameAddForm').bind('blur',function(){
		if($('#parent_submit_mode').val()=='add'){
		var groupName= $('#userGroupNameAddForm').val();
		var url = '${pageContext.request.contextPath}/sys/userGroup/checkGroupName.do';
		//alert(url);
		$.ajax({
			type:'get',
			url:url,
			data:{groupName:groupName},
			dataType:'json',
			success:function(data){
				//alert(data.isExist);
				if(data.isExist=='YES'){
					$('#userGroupNameAddForm').val('');
					$.messager.alert('提示','用户组名称已存在','error');
				}
				if(data.isExist=='NO'){
					return;
				}
			}
		});
		}
	});

</script>












</body>
</html>
