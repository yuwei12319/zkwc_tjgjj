<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>
<!DOCTYPE html>
<html>
	<head>
		<meta charset="UTF-8">
		<title>添加用户到组</title>
		<link rel="stylesheet" type="text/css"
			href="${pageContext.request.contextPath}/jsframe/easyui/themes/add/easyui.css">
		<link rel="stylesheet" type="text/css"
			href="${pageContext.request.contextPath}/jsframe/easyui/themes/add/icon.css">
		<link rel="stylesheet" type="text/css"
			href="${pageContext.request.contextPath}/jsframe/easyui/themes/add/demo.css">
		<script type="text/javascript"
			src="${pageContext.request.contextPath}/jsframe/easyui/themes/add/jquery.min.js">
</script>
		<script type="text/javascript"
			src="${pageContext.request.contextPath}/jsframe/easyui/themes/add/jquery.easyui.min.js">
</script>
		<script type="text/javascript"
			src="${pageContext.request.contextPath}/jsframe/easyui/themes/add/easyui-lang-zh_CN.js">
</script>
		<script type="text/javascript">
$.ajaxSettings.async = false;//设置为同步
$(function() {
	loadData();
});
function loadData() {
	//加载用户数据
	$
			.ajax( {
				url : '${pageContext.request.contextPath}/sys/UserGroupRelational/getUnAuthorityUser.do?userGroupId=${param.userGroupId}',
				method : 'post',
				dataType : 'json',
				success : function(data) {
					var unAddStr = '';
					$.each(data, function(i, v) {
						unAddStr += '<option value=' + v.USER_ID + '>'
								+ v.USER_LOGIN + '</option>';
					})
					$("#unAddUsers").append(unAddStr);
				}
			});
	//查询该用户组下的用户数据
	$
			.ajax( {
				url : '${pageContext.request.contextPath}/sys/UserGroupRelational/getUsersByUserGroupId.do?userGroupId=${param.userGroupId}',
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

//重置
function clearForm() {
	loadData();
}
//保存用户
function submitForm() {
	var array = new Array(); //定义数组   
	$("#addedUsers option").each(function() { //遍历所有option  
				var txt = $(this).val(); //获取option值   
				//alert(txt);
				if (txt != '') {
					array.push(txt); //添加到数组中  
				}
			});
	var desc = $('#desc').val();
	$
			.ajax( {
				url : '${pageContext.request.contextPath}/sys/UserGroupRelational/saveUsersToUserGroup.do?userGroupId=${param.userGroupId}&userIds='
						+ array + '&description=' + desc,
				method : 'post',
				dataType : 'json',
				success : function() {
					$.messager.alert('成功', json.message, 'info');
				},
				error : function() {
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
</script>
	</head>
	<body>
		<div class="tmcpCenter">
			<!-- 添加用户到组 -->
			<div id="addUserGroup" class="easyui-window" title="添加用户到组"
				data-options="modal:true,closed:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:false"
				style="width: 488px;">
				<div class="tmcpLayout">
					<dl class="clearfix">
						<dt>
							用户组:
						</dt>
						<dd>
							${param.userGroupName}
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
											未添加的用户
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
								<textarea id="desc" name="message" style="width: 293px;"></textarea>
							</dd>
						</dl>
						<div class="submitButton">
							<button href="javascript:void(0)"
								class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">
								重置
							</button>
							<button href="javascript:void(0)" class="easyui-linkbutton"
								onclick="submitForm()">
								确认
							</button>
						</div>
					</form>
				</div>
			</div>
		</div>
	</body>
</html>