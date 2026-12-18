<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>用户管理列表</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<%@include file="/jsp/public/parameterUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script tpye="text/javascript">

		var checkPasswordTag = geParByCode('STRICT_CHECK_PASSWORD');

		var retMessage ='';

		if('Y' == checkPasswordTag){
			retMessage='密码最少由一个大写字母加一个小写字母加一个数字加一个特殊字符的8-20位组成！';
		}else{
			retMessage='密码不能有中文！';
		}

		$(function(){

	//	alert('-parName-'+parName);

			/*表格数据的显示*/
   		$('#dg').datagrid({
	    	url:'${pageContext.request.contextPath}/sys/users/list.do',
	    	checkOnSelect: true,
			singleSelect:true,
			fitColumns:true,
			pagination:true,
			pagePosition:"bottom",
			pageList: [10, 20, 50],
	    	columns:[[
				{field:'ck',checkbox:true },
	        	{field:'userId',title:'序号',width:'27%',hidden:true},
	        	{field:'userLogin',title:'用户名',width:'13%'},
	        	{field:'userName',title:'姓名',width:'13%'},
	        	{field:'userEmail',title:'邮箱',width:'23%'},
	        	//{field:'userPhone',title:'电话',width:'120'},
	        	{field:'customerName',title:'部门',width:'15%'},
	        	{field:'userGroupName',title:'用户组',width:'19%'},
				{field:'operate',title:'操作',width:'15%',formatter:operate}
	    	]],
	    	toolbar:"#tb"
		});

		})
		function operate(value, row, index) {
		   return '<a href="javascript:void(0)" title="修改用户/密码" onclick="goToEditUser(\''+row.userId+'\')" class="operate-icon icon-edit"></a>'
		        + '<a href="javascript:void(0)" title="用户授权" onclick="goToAuthOne(\''+row.userId+'\',\''+row.userLogin+'\')" class="operate-icon icon-auth"></a>';
		}
	</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" region="center" >
		<div id="dg"  style="height: 100%; width: 100%;" 	data-options="rownumbers:true,autoRowHeight:false,pagination:true,pageSize:10,scrollbarSize:0"></div>
		<div id="tb" class="clearfix" style="padding:5px;height:auto;display:none;">
			<div style="margin-bottom:5px">
				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addUserW()">增加</a>

				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="delUserW()">删除</a>

				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-auth" plain="true" onclick="copyAuthW()">复制授权</a>
			</div>
			<div class="searchBoxW">
				<input id="searchId" class="easyui-searchbox" >
			</div>
		</div>
	</div>
		<!-- 用户授权 -->
		<!-- fit:true, -->
		<div id="userAuth" class="easyui-window" title="用户授权" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,constrain:true,inline:true" style="width:820px;height:400px;display:none;">

				<div class="tmcpLayout" style="width:600px;margin:0 auto;">
				<form name="myform" id ="userAuthFrom">
				    <dl class="clearfix">
				    	<dt>用户:</dt>
				    	<dd id="currentAuthUserName"></dd>
				    	<!-- userId,String userLogin -->
				    </dl>
				    <dl class="clearfix">
				    	<dt class="marginTop">源：</dt>
				    	<dd>
								<table border="0">
									<tr><th>未授权的源</th><th></th><th>已授权的源</th></tr>
									<tr>
										<td>

											<select id="unauthorizedsourceName" class="choseSelect" multiple size="5" name="list1" ondblclick="moveOption(document.myform.list1, document.myform.list2,'city1')">

											</select>
										</td>
										<td>
											<input class="removeBtnLeft" type="button" value=" " onclick="moveOption(document.myform.list1, document.myform.list2,'city1')" name="B1"><br>
											<input class="removeBtnRight" type="button" value="" onclick="moveOption(document.myform.list2, document.myform.list1,'city1')" name="B2">
										</td>
										<td>
											<select id="authorizedSourceName" class="choseSelect" multiple size="5" name="list2" ondblclick="moveOption(document.myform.list2, document.myform.list1,'city1')">

											</select>
											<input type="hidden" name="city1" id="city1" value="">
										</td>
									</tr>
								</table>
				    	</dd>
				    </dl>
				    <dl class="clearfix">
				    	<dt class="marginTop">目标：</dt>
				    	<dd>
								<table border="0">
									<tr><th>未授权的目标</th><th></th><th>已授权的目标</th></tr>
									<tr>
										<td>
											<select id="unauthorizedTargetName" class="choseSelect" multiple size="5" name="list3" ondblclick="moveOption(document.myform.list3, document.myform.list4,'city2')">
											</select>
										</td>
										<td>
											<input class="removeBtnLeft" type="button" value=" " onclick="moveOption(document.myform.list3, document.myform.list4,'city2')" name="B1"><br>
											<input class="removeBtnRight" type="button" value="" onclick="moveOption(document.myform.list4, document.myform.list3,'city2')" name="B2">
										</td>
										<td>
											<select id="authorizedTargetName" class="choseSelect" multiple size="5" name="list4" ondblclick="moveOption(document.myform.list4, document.myform.list3,'city2')">

											</select>
											<input type="hidden" name="city2" id="city2" value="">
										</td>
									</tr>
								</table>
				    	</dd>
				    </dl>
				    <dl class="clearfix">
				    	<dt>描述:</dt>
				    	<dd><textarea name="message" style="width:454px;"></textarea></dd>
				    </dl>

			</form>
				    <div class="submitButton">
						<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearAuthForm()">重置</button>
						<button href="javascript:void(0)" class="easyui-linkbutton"  onclick="javascript:submitForm1()">确认</button>
					</div>
				</div>
		</div>
		<!-- 用户添加 -->
		<div id="userAdd" class="easyui-window" title="新增" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,constrain:true,inline:true" style="width:820px;height:400px;display:none;">
			<div class="tmcpLayout">
			<!-- 存数据 -->

			<input  type="text" id="parent_submit_mode" name="parent_submit_mode" style="display:none" />
			<form id="userAddForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
			<input  type="text" id="userId" name="userId" style="display:none" />
			<div class="paeameterBox clearfix">
				<div class="parametersSet clearfix">
				    <dl class="clearfix parameterDl">
			    		<dt>用户名:</dt>
			    		<dd>
			    			<input class="easyui-validatebox"  type="text" name="userLogin" data-options="required:true,validType:['length[2,30]','name']" onBlur="checkUserName()">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>密码:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" type="password" name="userPassword"  data-options="required:true,validType:'checkPassword'" ><!--   -->
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    </div>
			    <div class="parametersSet clearfix">
			    	<dl class="clearfix parameterDl">
			    		<dt>确认密码:</dt>
			    		<dd>
			    		<!--  -->
			    			<input class="easyui-validatebox" type="password" name="pwdconfig" onKeyup ="checkPasswordcRewrite()" data-options="required:true">
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>姓名:</dt>
			    		<dd><input class="easyui-validatebox" type="text" name="userName" data-options="required:true,validType:['length[2,30]','name']"><span class="inputRequired">*</span></dd>
			    	</dl>
			    </div>
			    <div class="parametersSet clearfix">
			    	<dl class="clearfix parameterDl">
			    		<dt>邮箱:</dt>

			    		<dd><input class="easyui-validatebox" type="text" name="userEmail" data-options="required:false,validType:['email','length[5,40]']">
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>部门:</dt>
			    		<dd><input class="easyui-validatebox" type="text" name="customerName" data-options="required:true,validType:['length[2,30]','name']"><span class="inputRequired">*</span></dd>
			    	</dl>
			    </div>
			    <div class="parametersSet clearfix">
			    	<dl class="clearfix parameterDl">
			    		<dt>用户组:</dt>
			    		<dd>
			    		<!-- class="easyui-combobox" -->
			    			<select  name="userGroupName" id="userGroupSelect"></select>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>是否允许运行时更改模板:</dt>
			    		<dd>
			    			<span class="marginRight">
			    				<input class="easyui-validatebox" type="radio" name="changetemplate" value="no"id="no">
			    				<label for="no">否</label>
			    			</span>
			    			<span class="marginRight">
			    				<input class="easyui-validatebox" type="radio" name="changetemplate" value="yes" id="yes">
			    				<label for="yes">是</label>
			    			</span>

			    		</dd>
			    	</dl>
			    </div>
		    	<dl class="clearfix">
		    		<dt>描述:</dt>
		    		<dd><textarea name="description" style="height:60px;width:583px; "></textarea></dd>
		    	</dl>
		    </div>
		    	</form>
		   <div id="changeUserAddwin" class="easyui-window" style="width:700px;height:300px;overflow-x:hidden;"
		        data-options="title:'添加初始信息',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}">
		    <form id="changeUserAddform" method="post"
				enctype="application/x-www-form-urlencoded" style="padding-top:72px;">
					<input id ="changeUserId" name="changeUserId" value="" type="hidden">
					<input id ="changeUserLogin" name="changeUserLogin" value="" type="hidden">
					<input id ="changeUserPassword" name="changeUserPassword" value="" type="hidden">

				</form>
		</div>
				<div class="submitButton">
					<button id ="clearUserFormButton" href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearUserForm()">重置</button>
					<button id ="saveUserButton" href="javascript:void(0)" class="easyui-linkbutton" onclick="saveUser()">确认</button>
				</div>
		    </div>
		</div>

		<!-- 用户-复制授权 -->
		<div id="copyAuth" class="easyui-window" title="复制授权" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,constrain:true,inline:true" style="width:487px;height:400px;display:none;">
			<div class="tmcpLayout">
			    <dl class="clearfix">
			    	<dt>授权来源:</dt>
			    	<dd id="currentUserName"></dd>
			    </dl>
			    <dl class="clearfix">
			    	<dt class="marginTop">源：</dt>
			    	<dd>
						<table border="0">
							<tr><th>源权限</th><th>目标权限</th></tr>
							<tr>
								<td>
									<div class="disableSelect marginRight" id="sourceNameAndId" multiple size="5" name="list1"></div>
								</td>
								<td>
									<div class="disableSelect" id="targetNameAndId" multiple size="5" name="list2"></div>
								</td>
							</tr>
						</table>
			    	</dd>
			    </dl>
			     <dl class="clearfix">
			    	<dt class="marginTop">授权到：</dt>
			    	<dd>
						<div class="containAuthBox" id="userIdAndName">
						<div>
			    	</dd>
			    </dl>
			    <div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearCopyAuthForm()">重置</button>
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="saveAuth()">确认</button>
				</div>
			</div>
		</div>

	<script type="text/javascript">
	//$.ajaxSettings.async = false;
	    var userIdNow ="";
		var currentUserNameNow ="";
		function addUserW(){

			$('#userGroupSelect').empty();
			     $('#userAddForm').form('reset');
			     //新增用户：恢复 name（上次编辑留空提交可能移除）、密码必填且可编辑
			     $("input[type='password']").eq(0).attr("name","userPassword");
			     $("input[type='password']").eq(1).attr("name","pwdconfig");
			     $("input[name='userPassword']").validatebox({required:true});
			     $("input[name='pwdconfig']").validatebox({required:true});
			     $("input[name='userPassword']").prop("disabled",false);
			     $("input[name='pwdconfig']").prop("disabled",false);
			     $('#parent_submit_mode').val("add");
			     $('#no').attr('checked',true);
			     $('#userAdd').window({ title:'新增用户'});
			   	  $.ajax({
					  async: false,
					  url:'${pageContext.request.contextPath}/sys/userGroup/queryGroupNameAndId.do',
					  type:'get',
					  dataType:'json',
					  success:function(data){
						$.each(data,function(){
							$('#userGroupSelect').append('<option value="'+this.code+'">'+this.value+'</option>');
						});

					  }

				  });

				var datasourceIdAndNameSeletced = $("#userGroupSelect").find("option");
		       		$(datasourceIdAndNameSeletced).each(function(){
		       			var b = $(this).val();
		       			if(b=="free"){
		       				$(this).attr("selected","selected");
		       			}
		       		});
		       	 $("select[name='userGroupName'],input[name='userLogin'],input[name='userPassword'],input[name='userName'],input[name='userEmail'],input[name='customerName'],textarea[name='description'],input[name='changetemplate'],#clearUserFormButton,#saveUserButton").css('background-color','#FFFFFF');
	       		 $("select[name='userGroupName'],input[name='userLogin'],input[name='userPassword'],input[name='userName'],input[name='userEmail'],input[name='customerName'],textarea[name='description'],input[name='changetemplate'],#clearUserFormButton,#saveUserButton").prop("disabled",false);

		       	 $("input[name='userLogin']").removeAttr("readonly");
		       	 $("input[name='userPassword']").removeAttr("readonly");
				 $('#userAdd').window('open');
		      	 $('#userAdd').window('center');
		}
		//170921 qsf
		function delUserW1(userId,userLogin){
				var  id= userId+",";
				var str = userLogin+'用户将要删除';
				var titleStr = "提示";
				$.messager.confirm(titleStr,str,function(f){
					if(f){
                    var url="${pageContext.request.contextPath}/sys/users/deleteByPrimaryKey.do?id="+id;
		            $.post(url,function(data){
		            	  		   if(data.success){
									    $('#dg').datagrid('reload');
									    $.messager.alert('提示', data.message , 'info');
								    }else{
								        $.messager.alert('提示', data.message , 'error');
								     }
		            		},'json');
					}
				});
		}
/* 		function delUserW1(userId,userLogin){

			if(userId!=""){
				var  id= userId+",";
				var str = userLogin+'用户将要删除';
				var titleStr = "提示";
				$.messager.confirm(titleStr,str,function(flag){
					if(flag){
						 $.ajax({
	                			cache: true,
	                			type: "POST",
	                			url:"${pageContext.request.contextPath}/sys/users/deleteByPrimaryKey.do?id="+id,
	                			async: false,
	                			dataType:"json",
	                			success: function(data) {
	                				if(data.success){
									    $('#dg').datagrid('reload');
								    }
	                			}
		            	});
					}else{
						return;
					}
				});
			}else{
				//暂时不用
			}
		} */
		function delUserW(){
			  var selectedArray = $('#dg').datagrid('getSelections');
			  var ids ='';
			  $.each(selectedArray,function(){
				  ids += this.userId+','
			  });
			  if(selectedArray.length>=1){
			  	var str = selectedArray.length + '条数据将被删除,是否继续?';
			  	$.messager.confirm('提示',str,function(flag){
			    if(flag){
			    	var id =ids;
					$.ajax({
					         cache: true,
					         type: "POST",
					         url:"${pageContext.request.contextPath}/sys/users/deleteByPrimaryKey.do?id="+id,
					         async: false,
					         dataType:"json",
					         success: function(data) {
					                if(data.success){
											 $('#dg').datagrid('reload');
												    }
					             }
					         });
			               }
			  		    });
			  }
			  else{
					$.messager.alert('提示', '请选择一条记录!', 'info');
			  }
		}
		//弹开复制授权页面
		function copyAuthW(){
				$('input[name="unAnthUserId"]').click('lookChoose');
				 $("#sourceNameAndId").empty();
				 $("#targetNameAndId").empty();
				 $("#userIdAndName").empty();
				 $("#currentUserName").text("");
				  var selectedArray = $('#dg').datagrid('getSelections');
				  if(selectedArray.length==1){
					  var userId =selectedArray[0].userId;
					  var currentUserName =selectedArray[0].userLogin;
					  $.ajax({
						  url:'${pageContext.request.contextPath}/sys/users/goToUserAuthorization.do',
						  type:'get',
						  data:{userId:userId},
						  dataType:'json',
						  success:function(data){
							  $.each(data.SOURCE,function(){
								var sourceTargetId = this.sourceTargetId;
								var name = this.name;
								$("#sourceNameAndId").append('<p value="'+sourceTargetId+'">'+name+'</p>');
							  });
							   $.each(data.targetList,function(){
								var sourceTargetId = this.sourceTargetId;
								var name = this.name;
								$("#targetNameAndId").append('<p value="'+sourceTargetId+'">'+name+'</p>');
							  });
							   $('#userIdAndName').append('<label for="c"><input onClick="selectAllOrCancle()" name="selectAll" value="0" type="radio">全选</label><label for="c">' +
							  											 '<input onClick="selectAllOrCancle()" name="selectAll" value="1" type="radio">取消选中</label>');
							   $.each(data.map,function(i){
								var USER_ID = this.USER_ID;
								var USER_LOGIN = this.USER_LOGIN;
								$("#userIdAndName").append('<label for="'+i+'"><input name="unAnthUserId" onClick="lookChoose()" value="'+USER_ID+'" type="checkbox">'+USER_LOGIN+'</label>');
							  });
							  $("#currentUserName").text(currentUserName);
						  	}
				  	  });
				  	  $('#copyAuth').window('open');
		      	      $('#copyAuth').window('center');
				  }else{
					 $.messager.alert('提示', '请选择一条记录!', 'info');
			  	  }
			}
		/*在表格操作添加图标*/
		//function operate(value, row, index) {
		//    return '<a  onclick="goToEditUser(\''+row.userId+'\')" class="operate-icon icon-edit"></a><a onclick="goToAuthOne(\''+row.userId+'\',\''+row.userLogin+'\')" class="operate-icon icon-auth"></a>';
		//}
		function saveAuth(){

			var s= $("#sourceNameAndId").find('p');
			var t= $("#targetNameAndId").find('p');
			var currentUserName =$("#currentUserName").text();
			if((s.length<=0)&&(t.length<=0)){
				$.messager.alert('提示',currentUserName+'用户源和目标为空不能复制授权','info');
				return;
			}
			var selectedArray = $('#dg').datagrid('getSelections');
			var userId =selectedArray[0].userId;
			var selectedUserIds="";
			$('input[name="unAnthUserId"]:checked').each(function(){
				selectedUserIds += $(this).val()+",";
			});
			if(selectedUserIds==null||selectedUserIds==""){
				$.messager.alert('提示','请至少选择一个要授权的用户','info');
				 return;
			}
			//alert(selectedUserIds);
			$.ajax({
					  url:'${pageContext.request.contextPath}/sys/users/saveUserAuthorization.do',
					  type:'get',
					  data:{userIds:selectedUserIds,currentUserId:userId},
					  dataType:'json',
					  success:function(data){
						  $.messager.alert('提示信息',data.message, 'info');
						  $('#dg').datagrid('reload');
						  $('#copyAuth').window('close');
					  	}
				  });
		}
		/*重置复制用户授权div*/
		function clearCopyAuthForm(){
			$('input[name="unAnthUserId"]:checked').removeAttr("checked");
		}
		//进入编辑用户回显数据
		function goToEditUser(userId){
			  //恢复可能被上次留空提交移除的 name，保证后续提交正常
			  $("input[type='password']").eq(0).attr("name","userPassword");
			  $("input[type='password']").eq(1).attr("name","pwdconfig");
			  $('#userGroupSelect').empty();
			  $('textarea[name="description"]').val("");
			  var selectedGroupId ="";
		      $('#parent_submit_mode').val("update");
			  $('#userId').val(userId);
			  $.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/sys/users/selectUserById.do?id="+userId,
				  type:'get',
				  dataType:'json',
				  success:function(data){

					 $("input[name='userLogin']").val(data.userLogin);
					 $("input[name='userLogin']").attr("readonly","readonly");
					 //不回显密码（库里为密文）：留空表示不修改密码，填写才更新
					 $("input[name='userPassword']").val("");
					 $("input[name='userPassword']").validatebox({required:false});
					 $("input[name='pwdconfig']").val("");
					 $("input[name='pwdconfig']").validatebox({required:false});
					 $("input[name='userName']").val(data.userName);
					 $("input[name='userEmail']").val(data.userEmail);
					 $("input[name='customerName']").val(data.customerName);
					 $("textarea[name='description']").val(data.description);
					 if(data.changetemplate=="N"){
						 $('#no').attr('checked',true);
						 $('#yes').attr('checked',false);
					 }else{
						 $('#no').attr('checked',false);
						 $('#yes').attr('checked',true);
					 }
					 selectedGroupId = data.attribute1;
				  }

			  });
			   $.ajax({
				  async: false,
				  url:'${pageContext.request.contextPath}/sys/userGroup/queryGroupNameAndId.do',
				  type:'get',
				  dataType:'json',
				  success:function(data){
					$.each(data,function(){
						$('#userGroupSelect').append('<option value="'+this.code+'">'+this.value+'</option>');
					});

				  }

			  });

			var datasourceIdAndNameSeletced = $("#userGroupSelect").find("option");
	       		$(datasourceIdAndNameSeletced).each(function(){
	       			var b = $(this).val();
	       			if(b==selectedGroupId){
	       				$(this).attr("selected","selected");
	       			}
	       		});
	       		//#333
       		//$("select[name='userGroupName'],input[name='userLogin'],input[name='userPassword'],input[name='userName'],input[name='userEmail'],input[name='customerName'],textarea[name='description'],input[name='changetemplate'],#clearUserFormButton,#saveUserButton").css('background-color','#DDDDDD');
	       //	$("select[name='userGroupName'],input[name='userLogin'],input[name='userPassword'],input[name='userName'],input[name='userEmail'],input[name='customerName'],textarea[name='description'],input[name='changetemplate'],#clearUserFormButton,#saveUserButton").prop("disabled",true);
			$('#userAdd').window({ title:'修改用户'});
		    $('#userAdd').window('open');
		    $('#userAdd').window('center');

		}
		function saveUser(){

		    var ulg = $("input[name='userLogin']").val();
			var pwd = $("input[name='userPassword']").val();
			var b = $("input[name='pwdconfig']").val();
	        var parent_submit_mode=$('#parent_submit_mode').val();
	        if(b!=pwd){
	        	$.messager.alert("提示","密码与确认密码不一致","info");
	        	return;
	        }
	        //编辑模式且密码留空：不提交密码字段（留空=不修改密码）
	        if("update"==parent_submit_mode && pwd==""){
	        	$("input[name='userPassword']").removeAttr("name");
	        	$("input[name='pwdconfig']").removeAttr("name");
	        }else{
	        	$("input[name='userPassword']").attr("name","userPassword");
	        	$("input[name='pwdconfig']").attr("name","pwdconfig");
	        }
	        $('#changeUserLogin').val(ulg);
	        $('#changeUserPassword').val(pwd);
	        var url="";
	        if("add"==parent_submit_mode){
	           url="${pageContext.request.contextPath}/sys/users/addUser.do";
	        }
	        if("update"==parent_submit_mode){
	           url="${pageContext.request.contextPath}/sys/users/updateByPrimaryKeySelective.do";
	        }
	        $('#userAddForm').form('submit', {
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

										$('#dg').datagrid('reload');
										$('#userAdd').window('close');
										$.messager.alert('成功', json.message, 'info');


			//添加新用户成功后，同时添加在安全验证表里
			//判断用户添加成功
			//alert(parent_submit_mode);


			  $.ajax({
				  async: false,
				  url:"${pageContext.request.contextPath}/safe/change/addChangeUser.do?"+$("#changeUserAddform").serialize(),
				  type:'post',
				  dataType:'json',
				  success:function(data){
				  },
				  error:function(response){
						alert("error");
					}


			  });

								}
								else{
								     $.messager.alert('失败', json.message, 'error');
								}
			    }
			});



		}


		function goToAuthOne(userId,userLogin){
			 userIdNow =userId;
			 currentUserNameNow=userLogin;
			  loadSourceAndTarget (userId);
			  $('#currentAuthUserName').text(userLogin);
		  	  $('#userAuth').window('open');
		      $('#userAuth').window('center');
		}
		function moveOption(e1,e2,name){
		try{
			for(var i=0;i<e1.options.length;i++){
				if(e1.options[i].selected){
					var e = e1.options[i];
					e2.options.add(new Option(e.text, e.value));
					e1.remove(i);
					ii=i-1
				}
			}
			$("input[name='"+name+"']").val(getvalue(document.myform.list2));
		}
		catch(e){}
	}
	function getvalue(geto){
		var allvalue = "";
		for(var i=0;i<geto.options.length;i++){
			allvalue +=geto.options[i].value + ",";
		}
		return allvalue;
	}
	function changepos(obj,index){
		if(index==-1){
			if (obj.selectedIndex>0){
				obj.options(obj.selectedIndex).swapNode(obj.options(obj.selectedIndex-1))
			}
		}
		else if(index==1){
			if (obj.selectedIndex<obj.options.length-1){
				obj.options(obj.selectedIndex).swapNode(obj.options(obj.selectedIndex+1))
			}
		}
	}
	//保存用户授权
	function submitForm1(){
		var list2 = (getvalue(document.myform.list2));
		var list4 = (getvalue(document.myform.list4));
		var message = $('textarea[name="message"]').val();
		//alert(message);
		if(list2.length==0&&list4.length==0){
			$.messager.alert('提示','至少添加一个源或目标才能保存授权','info');
			return;
		}
		$.ajax({
         type: "post",
         url:'${pageContext.request.contextPath}/sys/sourceUser/insertSelective.do',
         //?list4='+getvalue(document.myform.list4)+'&list2='+getvalue(document.myform.list2)+'&userId='+userIdNow+'&userLogin='+currentUserNameNow
         data:{list4:list4,list2:list2,userId:userIdNow,userLogin:currentUserNameNow,message:message},
         async: false,
         dataType:"json",
         success: function(data) {
             	if(data.success){
					$('#userAuth').window('close');
					$('#dg').datagrid('reload');
					$.messager.alert('成功', data.message, 'info');
				}else{
				    $.messager.alert('失败', data.message, 'error');
				}
			}
         });
	}
	//查询
	$('#searchId').searchbox({
		searcher:function(value,name){
		var  url='${pageContext.request.contextPath}/sys/users/queryByLike.do?keyword='+value;
		$('#dg').datagrid({ url:url});
		}
	});
	//重置
	function clearAuthForm(){
		var userId = userIdNow;
		var userLogin = currentUserNameNow;
		//alert("暂时不能用");
		loadSourceAndTarget(userId);
	}
	//清空新增或者重新查询
	function clearUserForm(){
		var flag =$("#parent_submit_mode").val();
		if("add"==flag){
			$('#userAddForm').form('reset');
		}
		if("update"==flag){
			var userId =$("#userId").val();
			goToEditUser(userId);
		}
	}
	//加载用户授权数据库的数据 方法
	function loadSourceAndTarget (userId){
	    $('#unauthorizedsourceName').empty();
	    $('#authorizedSourceName').empty();
	    $('#unauthorizedTargetName').empty();
	    $('#authorizedTargetName').empty();
	    $('textarea[name="message"]').val('');
		$.ajax({
			type:'get',
			data:{userId:userId},
			dataType:'json',
			url:'${pageContext.request.contextPath}/sys/users/getDataBaseNameAndId.do',
			success: function(data){
				$('textarea[name="message"]').val(data.getDescrption);

				var unAuthSourceIdAndName = data.unAuthSourceIdAndName;
				$(unAuthSourceIdAndName).each(function(){
					$('#unauthorizedsourceName').append('<option value="'+this.code+'">'+this.value+'</option>');
				});
				var authSourceIdAndName = data.authSourceIdAndName;
				$(authSourceIdAndName).each(function(id,name){
					debugger;
					$('#authorizedSourceName').append('<option value="'+this.code+'">'+this.value+'</option>');
				});
				var unAuthTargetIdAndName = data.unAuthTargetIdAndName;
				$(unAuthTargetIdAndName).each(function(){
					$('#unauthorizedTargetName').append('<option value="'+this.code+'">'+this.value+'</option>');
				});
				var authTargetIdAndName = data.authTargeteIdAndName;
				$(authTargetIdAndName).each(function(){
					$('#authorizedTargetName').append('<option value="'+this.code+'">'+this.value+'</option>');
				});
			}
		});
	}

	/*校验用户名是否存在*/
	function checkUserName(){
		var flag = $('#parent_submit_mode').val();
		if(flag=='update'){
			return;
		}
		if(flag=='add'){
			check();
		}
	}
	function check(){
		var userName = $('input[name="userLogin"]').val();
		var url ='${pageContext.request.contextPath}/sys/users/checkUserName.do';
		$.ajax({
			type:'get',
			data:{userName:userName},
			dataType:'json',
			url:url,
			success:function(data){
				if(data.isExist=='NO'){
					return;

				}
				if(data.isExist=='YES'){
					$('input[name="userLogin"]').val('');
					$.messager.alert('提示',userName+'已经存在','error');
					return;
				}

			}
		});
	}
	/*非空校验*/
	function notNullCheck(){
		var checkKey = $("input[name='userPassword']").val();
		var userPassword = $.trim(checkKey);
		if(userPassword==''){
			$("input[name='userPassword']").val('');
			$("input[name='pwdconfig']").val("");
			//$.messager.alert('提示', '密码不能为空!', 'error');
			return;
		}
	}
	/*密码核对*/
	function checkPasswordc(){
		debugger;
		var flag = $('#parent_submit_mode').val();
		var a= $("input[name='userPassword']").val();
		var b = $("input[name='pwdconfig']").val();
		if(flag=="add"){
			if(a==b){
				return;
			}else{
				$("input[name='userPassword']").val("");
				$("input[name='pwdconfig']").val("");
				//$.messager.alert('提示', '两次密码不一致!', 'error');
				$("input[name='userPassword']").focus();
				return;
			}
		}else{
			if(a==b){
				$("input[name='userPassword']").removeAttr('readonly');
				$("input[name='userPassword']").focus();
			}else{
				$("input[name='pwdconfig']").val("");
				$.messager.alert('提示', '确认密码与原密码不一致!', 'error');
				//$("input[name='pwdconfig']").focus();
				return;
			}

		}
	}

	function checkPasswordcRewrite(){
		debugger;
		var flag = $('#parent_submit_mode').val();
		var a= $("input[name='userPassword']").val();
		var b = $("input[name='pwdconfig']").val();
		if(flag=="add"){
			if(a==b){
				return;
			}else{
				//$("input[name='userPassword']").val("");
				//$("input[name='pwdconfig']").val("");
				//$.messager.alert('提示', '两次密码不一致!', 'error');
				//$("input[name='userPassword']").focus();
				//return;
			}
		}else{
			if(a==b){
				$("select[name='userGroupName'],input[name='userLogin'],input[name='userPassword'],input[name='userName'],input[name='userEmail'],input[name='customerName'],textarea[name='description'],input[name='changetemplate'],#clearUserFormButton,#saveUserButton").prop("disabled",false);
				$("select[name='userGroupName'],input[name='userPassword'],input[name='userName'],input[name='userEmail'],input[name='customerName'],textarea[name='description'],input[name='changetemplate'],#clearUserFormButton,#saveUserButton").css("background-color","#FFFFFF");
				$("input[name='userLogin']").attr("readonly",true);
				//FFFFFF
			}else{
				//$("input[name='pwdconfig']").val("");
				//$.messager.alert('提示', '确认密码与原密码不一致!', 'error');
				//$("input[name='pwdconfig']").focus();
				return;
			}

		}
	}

	//校验邮箱
	$('input[name="userEmail"]').validatebox({
	    required: false,
	    validType: ['email','length[5,40]']

	});
	//校验姓名userName
	$.extend($.fn.validatebox.defaults.rules, {

			email:{validator:function(_4b2){
					return /^((([a-z]|\d|[!#\$%&'\*\+\-\/=\?\^_`{\|}~]|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])+(\.([a-z]|\d|[!#\$%&'\*\+\-\/=\?\^_`{\|}~]|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])+)*)|((\x22)((((\x20|\x09)*(\x0d\x0a))?(\x20|\x09)+)?(([\x01-\x08\x0b\x0c\x0e-\x1f\x7f]|\x21|[\x23-\x5b]|[\x5d-\x7e]|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])|(\\([\x01-\x09\x0b\x0c\x0d-\x7f]|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF]))))*(((\x20|\x09)*(\x0d\x0a))?(\x20|\x09)+)?(\x22)))@((([a-z]|\d|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])|(([a-z]|\d|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])([a-z]|\d|-|\.|_|~|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])*([a-z]|\d|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])))\.)+(([a-z]|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])|(([a-z]|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])([a-z]|\d|-|\.|_|~|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])*([a-z]|[\u00A0-\uD7FF\uF900-\uFDCF\uFDF0-\uFFEF])))\.?$/i.test(_4b2);
				  },
				  message: '请输入正确的邮箱格式'
			},
			length:{validator:function(_4b4,_4b5){
					var len=$.trim(_4b4).length;
					return len>=_4b5[0]&&len<=_4b5[1];
				  },
				  message: '请输入 {0}到  {1}个字符.'
			},
			name: {
				validator: function(value, param){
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
	//校验描述description
	$('textarea[name="description"]').validatebox({
	    required: false,
	    validType: ['length[1,100]']

	});


	//校验密码
	$.extend(

		$.fn.validatebox.defaults.rules, {

		    checkPassword: {
		        validator: function(value,param){



					var userPassword = $.trim(value);
					if(value != userPassword){
						return false;
					}
					if(userPassword==''){
						return false;
					}
					if(userPassword.length>=40){
						return false;
					}

						var testRes =  /^[^\u4E00-\u9FA5]+$/.test(value);
						//	alert(checkPasswordTag);
						//alert(value);
						//alert(testRes);

					if('Y' == checkPasswordTag){
						var testRes2 =  /^(?=.*?[A-Z])(?=.*?[a-z])(?=.*?[0-9])(?=.*?[^\w\s]).{8,20}$/.test(value);
						return (testRes && testRes2 );
					}else{
						return (testRes );
					}

		        },
		       // message: '密码最少由一个大写字母加一个小写字母加一个数字加一个特殊字符的8-20位组成！'
		        message: retMessage
		    }
	}
		);



	//全选,取消选中 当有checkbox不符合规则radio取消选中
	function lookChoose(){
		var index = $("input[name=selectAll]:checked").val();
		var a = $('input[name="unAnthUserId"]');
		if(index==0){
			var a1 = $('input[name="unAnthUserId"]:checked');
			if(a.length>a1.length){
				$("input[name=selectAll]:checked").removeAttr("checked");
			}
		};
		if(index==1){
			var a1 = $('input[name="unAnthUserId"]:checked');
			if(a1.length>0){
				$("input[name=selectAll]:checked").removeAttr("checked");
			}
		}
	}
	//全选， 取消选中
	function selectAllOrCancle(){
			var index = $("input[name=selectAll]:checked").val()

			//全选
			var a = $('input[name="unAnthUserId"]');

			if(index==0){
				$.each(a,function(i,v){
					$(this).attr('checked',true);
				});
			}
			//取消选中
			if(index==1){
				for(var i=0;i<a.length;i++){
					$(a[i]).removeAttr('checked');
					$(a[i]).attr('disabled');
				}
			}
	}

	</script>
</body>
</html>
