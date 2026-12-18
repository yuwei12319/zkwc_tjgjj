<%@ page language="java" import="java.util.*" pageEncoding="UTF-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
	<head>
		<meta charset="UTF-8">
		<meta http-equiv="X-UA-Compatible" content="IE=9; IE=8; IE=7; IE=EDGE">
		<title>脱敏任务</title>
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<link rel="stylesheet" type="text/css"
			href="${pageContext.request.contextPath }/themes/mystyle.css">
		<link rel="stylesheet" type="text/css"
			href="${pageContext.request.contextPath }/themes/icon.css">
		<%@include file="/jsp/public/dictUtil.jsp"%>
		<script type="text/javascript">
	$.ajaxSettings.async = false;//设置为同步
   
	$(function(){
		$('#dg').datagrid({	
	    	url:'${pageContext.request.contextPath}/desensitize/task/query.do', 
	    	fitColumns:true,
			border : true,
			striped : true,
			pageList: [10, 20, 50],
	    	checkOnSelect: true, //如果为true，当用户点击行的时候该复选框就会被选中或取消选中
	    	singleSelect:false,//如果为true，则只允许选择一行
	    	columns:[[
				{field:'ck',checkbox:true },
				{field:'desensitizeTaskId',title:'序号',width:'',align:'center', hidden:true},
				{field:'applyUserId',width:'',align:'center', hidden:true},
				{field:'name',title:'任务名',width:'20%',align:'center',formatter:function(value,row){
					return "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' class='handleDetailJs' style='color:#0e6eb8;text-decoration:underline;'>"+(value||'')+"</a>";
				}},
				{field:'status',title:'状态',width:'10%',align:'center',formatter:statusOpt},   
				{field:'applyName',title:'申请人',width:'20%' ,align:'center'},   
				{field:'auditName',title:'审批人',width:'20%',align:'center'},
				{field:'opName',title:'操作人',width:'10%'},
				//{field:'fileUrl',title:'查看申请内容',width:'15%',formatter:fileUrlOpt},
				{field:'handle',title:'操作',width:'20%',align:'center',formatter:handleOpt}
	    	]],
	    	toolbar:"#tb",
	    	onLoadSuccess: function(data){//加载完毕后获取所有的checkbox遍历
	            if (data.rows.length > 0) {
	                for (var i = 0; i < data.rows.length; i++) {			              
	                    if (data.rows[i].status != 1 && data.rows[i].status != 3) {//非新建或驳回状态，不让选
	                        $("input[type='checkbox']")[i + 1].disabled=true;
	                    
	                    }
	                }
	            }
	        },
	        onClickRow: function(rowIndex, rowData){
	            //加载完毕后获取所有的checkbox遍历
	            $("input[type='checkbox']").each(function(index, el){
	                //如果当前的复选框不可选，则不让其选中
	                if (el.disabled == true) {
	                	$("#dg").datagrid('unselectRow', index - 1);
	                }
	            })
	        },
	        onCheckAll:function(rows){
				for(var i=0;i<rows.length;i++){
					if(rows[i].status != 1 && rows[i].status != 3){
						$("#dg").datagrid('uncheckRow',i);
					}							
				}
	        }
		});
		$("body").on("click","a.handleJs",function(){
			var param = {};
			param.id = $(this).attr("tid");
			param.status = $(this).attr("targetStatus");
			var doAudit = function(remark){
				param.remark = remark || '';
				$.ajax({
					cache : true,
					data : param,
					type : "POST",
					url : "${pageContext.request.contextPath}/desensitize/task/update.do",
					async : false,
					dataType : "json",
					success : function(data) {
						if (data.success) {
							$('#dg').datagrid('reload');
						} else {
							$.messager.alert('提示信息', data.message, 'warning');
						}
					}
				});
			};
			// 提交申请、驳回均需填写备注信息
			if (param.status == 2 || param.status == 3) {
				var tip = param.status == 2 ? '提交申请' : '驳回申请';
				$.messager.prompt(tip, '请输入备注信息：', function(remark){
					if (remark == null) return; // 取消
					if (!$.trim(remark)) {
						$.messager.alert('提示信息', '必须填写备注信息。', 'warning');
						return;
					}
					doAudit(remark);
				});
			} else {
				doAudit('');
			}
		});
		
		$("body").on("click","a.handleEditJs",function(){
			editHandler($(this).attr("tid"));
		});
		$("body").on("click","a.handleDetailJs",function(){
			detailHandler($(this).attr("tid"));
		});
		$("body").on("click","a.handleDelJs",function(){
			delTask($(this).attr("tid"));
		});
		
		$("body").on("click","a.del",function(){
			$(this).closest("dl").remove();
		});
		//加载下拉框数据
		loadCombox();
		//加载审批人下拉（超级用户组用户）
		loadAuditorCombox();
	});

	function loadCombox(){
    	$('#statusForm').combobox('loadData',[{code:'',value:'全部'},{code:'1',value:'新建'},{code:'2',value:'已经提交'}
    	,{code:'3',value:'审核未通过'},{code:'4',value:'审核通过'},{code:'5',value:'已处理'},{code:'6',value:'已完成'}]);
	}

	//审批人下拉数据：超级用户组下的用户，默认 ADMIN
	var auditorData = [];
	function loadAuditorCombox(){
		$.ajax({
			type:'get',
			url:'${pageContext.request.contextPath}/desensitize/task/getAuditorList.do',
			dataType:'json',
			async:false,
			success:function(data){
				auditorData = data || [];
				$('#auditUserId').combobox('loadData', auditorData);
			}
		});
	}
	//从已加载的审批人数据中找出 ADMIN 对应的项
	function defaultAuditor(){
		for (var i = 0; i < auditorData.length; i++) {
			if (auditorData[i].userLogin == 'ADMIN') {
				return auditorData[i];
			}
		}
		return auditorData.length > 0 ? auditorData[0] : null;
	}

	function addHandler() {
		$('#parentWin').window({
			width : 740,
			height : 300,
			title : '新增任务',
			inline : true,
			shadow : true,
			modal : true,
			constrain : true,
			collapsible : false,
			minimizable : false,
			maximizable : false
		});
		$('#parentForm').form('reset');
		$('#parent_submit_mode').val("add");
		//默认审批人 ADMIN（超级用户组）
		var def = defaultAuditor();
		if (def) {
			$('#auditUserId').combobox('setValue', def.userId);
			$('#auditName').val(def.userName);
		}
		$('#parentWin').show();
		$('#parentWin').window('open');
		$('#parentWin').window('center');
	}

	/*批量删除*/
	function deleteHandler() {
		var selectedArray = $('#dg').datagrid('getSelections');
		if (selectedArray.length != 0) {
			var ids = [];
			for (var i = 0; i < selectedArray.length; i++) {
				ids.push(selectedArray[i].desensitizeTaskId);
			}
			delTask(ids.join(","));
		} else {
			$.messager.alert('提示', '请选择一条记录!', 'info'); //提示信息 
		}
	}
	
	

		/*日期字段兼容 json-lib 序列化格式*/
		function fmtDt(v) {
			if (!v) return '';
			if (typeof v == 'number') return new Date(v).toLocaleString();
			if (typeof v == 'object' && v.time) return new Date(v.time).toLocaleString();
			return v;
		}

		/*查看详情*/
		function detailHandler(taskId) {
			$('#detailWin').window({
				width: 620,
				height: 560,
				title: '任务详情',
				inline: true,
				shadow: true,
				modal: true,
				constrain: true,
				collapsible: false,
				minimizable: false,
				maximizable: false
			});
			// 重置详情字段
			$('#d_name').text('');
			$('#d_description').text('');
			$('#d_authSource').empty();
			$('#d_authTarget').empty();
			$.ajax({
				type: 'get',
				url: '${pageContext.request.contextPath}/desensitize/task/getTaskById.do',
				data: {taskId: taskId},
				dataType: 'json',
				success: function(data) {
					if (!data) return;
					$('#d_name').text(data.name || '');
					// 备注信息：展示驳回时填写的审核备注
					$('#d_description').text(data.auditRemark || '');
					$('#d_detailTaskId').val(data.desensitizeTaskId);
					// 已授权的源/目标：授权表 attribute1 存的是任务ID，必须按 taskId 查询
					var detailTaskId = data.desensitizeTaskId || taskId;
					if (detailTaskId) {
						$.ajax({
							type: 'get',
							url: '${pageContext.request.contextPath}/sys/applySourceUser/getDataBaseNameAndId.do',
							data: {userId: detailTaskId},
							dataType: 'json',
							success: function(auth) {
								if (!auth) return;
								var sHtml = '', tHtml = '';
								$.each(auth.authSourceIdAndName || [], function(i, o) {
									sHtml += '<option value="' + o.code + '">' + o.value + '</option>';
								});
								$.each(auth.authTargeteIdAndName || [], function(i, o) {
									tHtml += '<option value="' + o.code + '">' + o.value + '</option>';
								});
								$('#d_authSource').html(sHtml);
								$('#d_authTarget').html(tHtml);
							}
						});
					}
				}
			});
			$("#detailWin").css("visibility", "visible");
			$('#detailWin').show();
			$('#detailWin').window('open');
			$('#detailWin').window('center');
		}

		/*详情内审核：3=驳回 4=通过*/
		/*修改申请*/
		function editHandler(taskId) {
			$('#parentWin').window({
				width : 740,
				height : 300,
				title : '修改申请',
				inline : true,
				shadow : true,
				modal : true,
				constrain : true,
				collapsible : false,
				minimizable : false,
				maximizable : false,
			});
			$('#parentForm').form('reset');
			$('#parent_submit_mode').val("edit");
			var url = "${pageContext.request.contextPath}/desensitize/task/getTaskById.do?taskId="
					+ taskId;
			// 设置加载完成后回调  
			$('#parentForm').form({
				onLoadSuccess : loadsucc
			});
			$('#parentForm').form('load', url);
			$("#parentWin").css("visibility", "visible");
			$('#parentWin').show();
			$('#parentWin').window('open');
			$('#parentWin').window('center');
		}

		/*回显设置参数*/
		function loadsucc(data) {
			$("#tid").val(data.desensitizeTaskId);
			$("#taskName").val(data.name);
			if (data.auditUserId) {
				$('#auditUserId').combobox('setValue', data.auditUserId);
				$('#auditName').val(data.auditName || '');
			} else {
				var def = defaultAuditor();
				if (def) {
					$('#auditUserId').combobox('setValue', def.userId);
					$('#auditName').val(def.userName);
				}
			}
		}
		
		function delTask(ids){
			$.messager.confirm('提示信息',"确认要删除吗?",
			function(flag) {
				if (flag) {
					$.ajax({
						cache : true,
						type : "POST",
						url : "${pageContext.request.contextPath}/desensitize/task/delTaskByIds.do?ids="
								+ ids,
						async : false,
						dataType : "json",
						success : function(data) {
							if (data.success) {
								//$.messager.alert('提示信息',data.message, 'info');
								$('#dg').datagrid(
										'reload');
							} else {
								$.messager.alert(
										'提示信息',
										data.message,
										'warning');
							}
						}
					});
				}
			});
		}

		/*条件查询*/
		function searchForm() {
			$('#dg')
					.datagrid(
							{
								url : '${pageContext.request.contextPath}/desensitize/task/query.do?'
										+ $("#myform").serialize()
							});
		}
		function submitApply() {
			$("#taskStatus").val("submit");
			submitForm();
		}
		function saveApply() {
			$("#taskStatus").val("new");
			submitForm();
		}

		/*提交表单*/
		function submitForm() {
			var parent_submit_mode = $('#parent_submit_mode').val();
			var url = "";
			if ("add" == parent_submit_mode) {
				url = "${pageContext.request.contextPath}/desensitize/task/doAdd.do?"
						+ $("#parentForm").serialize();
			}
			if ("edit" == parent_submit_mode) {
				url = "${pageContext.request.contextPath}/desensitize/task/doEdit.do?"
						+ $("#parentForm").serialize();
			}
			$('#parentForm').form('submit', {
				url : url,
				onSubmit : function() {
					var isValid = $(this).form('validate');
					if (!isValid) {
						$.messager.progress('close');
					}
					return isValid;
				},
				success : function(data) {
					var json = $.parseJSON(data);
					if (json.success) {
						//$.messager.alert('提示信息', json.message, 'info');
						$('#parentWin').window('close');
						$('#dg').datagrid('reload');
					} else {
						$.messager.alert('提示信息', json.message, 'error');
					}
				}
			});
		}

		function statusOpt(value, row, index) {
			html = "";
			if (row.status == 1) {
				html = "新建";
			} else if (row.status == 2) {
				html = "已经提交";
			} else if (row.status == 3) {
				html = "审核未通过";
			} else if (row.status == 4) {
				html = "审核通过";
			} else if (row.status == 5) {
				html = "已处理";
			} else if (row.status == 6) {
				html = "已完成";
			}
			return html;
		}
		var usersGroupName = '${usersGroup.userGroupName}';
		//超级用户组：可查看详情并审核通过/驳回
		function isSuperUser(){
			return usersGroupName && usersGroupName.indexOf('超级用户') >= 0;
		}
		function handleOpt(value, row, index) {
			var html = "";
			// 详情已改为点击任务名打开；操作列不再显示详情链接
			if (isSuperUser()) {//超级用户组：新建状态可提交申请；审核入口常显（后端校验状态）
				if (row.status == 1) {
					html = html + "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' targetStatus='2' class='handleJs'>提交申请</a>";
					html = html + "&nbsp;";
				}
				html = html + "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' targetStatus='3' class='handleJs'>驳回申请</a>";
				html = html + "&nbsp;"
						+ "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' targetStatus='4' class='handleJs'>审核通过</a>";
			}
			//以下，只有非普通用户才有权限操作
			if (usersGroupName == "普通用户") {//审核人员
				if (row.status == 1 || row.status == 3) {//如果是新建或者被驳回的，可以删除，可以修改
					html = html
							+ "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' class='handleDelJs'>删除</a>";
					html = html + "&nbsp;"
					html = html
							+ "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' class='handleEditJs'>修改</a>";
				}
				if (row.status == 1) {
					html = html + "&nbsp;"
					html = html
							+ "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' targetStatus='2' class='handleJs'>提交申请</a>";
				}
			}
			if (usersGroupName == "审核用户") {//审核人员
				if (row.status == 2) {
					html = html
							+ "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' targetStatus='3' class='handleJs'>驳回申请</a>";
					html = html + "&nbsp;"
					html = html
							+ "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' targetStatus='4' class='handleJs'>审核通过</a>";
				}
			}
			if (usersGroupName == "操作用户") {//操作人员
				if (row.status == 4) {//如果已经审核通过,则可以处理
					html = html
							+ "<a href='javascript:;' tid='"+row.desensitizeTaskId+"' targetStatus='5' class='handleJs'>处理</a>";
				}
			}
			
			
			html = html
							+ "<a href='javascript:;' title='脱敏授权' tid='"+row.desensitizeTaskId+"' targetStatus='5' onclick='goToAuthOne(\""+row.desensitizeTaskId+"\",\""+row.applyUserId+"\",\""+row.applyName+"\")' class='operate-icon icon-auth'></a>";
			
			//html = html
			//				+ "
			//<a href="javascript:void(0)" title="用户授权1" onclick="goToAuthOne(\''+row.userId+'\',\''+row.userLogin+'\')" class="operate-icon icon-auth"></a>";
			//<a href="javascript:void(0)" title="用户授权1" onclick="goToAuthOne(1,1)" class="operate-icon icon-auth"></a>";
			
			return html;
		}

		function fileUrlOpt(value, row, index) {
			return '<a href="'+value+'" target="_blank">查看内容</a>';
		}
		
		function goToAuthOne(desensitizeTaskId,userId,userLogin){
		     desensitize_task_id=desensitizeTaskId;
			 userIdNow =userId;
			 currentUserNameNow=userLogin;
			//  loadSourceAndTarget (userId);
			  loadSourceAndTarget (desensitizeTaskId);
			  $('#currentAuthUserName').text(userLogin);
		  	  $('#userAuth').window('open');
		      $('#userAuth').window('center');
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
			url:'${pageContext.request.contextPath}/sys/applySourceUser/getDataBaseNameAndId.do',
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
         url:'${pageContext.request.contextPath}/sys/applySourceUser/insertSelective.do',
         //?list4='+getvalue(document.myform.list4)+'&list2='+getvalue(document.myform.list2)+'&userId='+userIdNow+'&userLogin='+currentUserNameNow
         data:{list4:list4,list2:list2,userId:userIdNow,userLogin:currentUserNameNow,message:message,desensitize_task_id:desensitize_task_id},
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
	</script>
	</head>
	<body class="easyui-layout">
		<div class="tmcpCenter checkAllBlock" region="center">
			<div id="dg" title='脱敏申请' style="height: 100%; width: 100%;"
				data-options="
										rownumbers:true,
           						 		autoRowHeight:false,
            							pagination:true,
            							pageSize:10">
			</div>
			<div id="tb" style="padding: 5px; height: auto">
				<form id="myform" method="post"
					enctype="application/x-www-form-urlencoded">
					<div style="margin-bottom: 5px">
						<span>名称:</span>
						<input type="text" name="taskName"
							style="border: 1px solid #dadada;"
							onkeyup="this.value=this.value.replace(/^ +| +$/g,'')">
						<span>状态：</span>
						<input class="easyui-combobox" name="status" id="statusForm"
							style="width: 200px;"
							data-options="valueField:'code',textField:'value',panelHeight:'150'
					 "></input>
						<a href="#" class="easyui-linkbutton"
							data-options="iconCls:'icon-search'" onclick="searchForm()">查&nbsp;询</a>
					</div>
				</form>
				<div>
					<a href="#" class="easyui-linkbutton" iconCls="icon-add"
						plain="true" onclick="addHandler()">新增</a>
					<a href="#" class="easyui-linkbutton" iconCls="icon-cancel"
						plain="true" onclick="deleteHandler()">删除</a>
				</div>
			</div>
		</div>

		<!-- 任务详情 -->
		<div id="detailWin" style="display: none;">
			<input type="hidden" id="d_detailTaskId" />
			<div class="tmcpLayout">
				<div class="parametersSet clearfix">
					<dl class="clearfix parameterDl" style="float:none;clear:both;margin-bottom:8px;"><dt>任务名称:</dt><dd id="d_name"></dd></dl>
					<dl class="clearfix parameterDl" style="float:none;clear:both;margin-bottom:8px;"><dt>备注信息:</dt><dd id="d_description" style="word-break:break-all;"></dd></dl>
				</div>
				<div style="display:flex;gap:20px;padding:10px 20px;">
					<div style="flex:1;">
						<div style="font-weight:bold;margin-bottom:4px;">已授权的源</div>
						<select id="d_authSource" class="choseSelect" multiple size="6" style="width:100%;"></select>
					</div>
					<div style="flex:1;">
						<div style="font-weight:bold;margin-bottom:4px;">已授权的目标</div>
						<select id="d_authTarget" class="choseSelect" multiple size="6" style="width:100%;"></select>
					 </div>
				</div>
			</div>
		</div>

		<!--  算法管理-新增 -->
		<div id="parentWin" style="display: none;">
			<div class="tmcpLayout" id="newAlgorithm">
				<form id="parentForm" method="post" enctype="multipart/form-data">
					<input class="easyui-validatebox" type="text"
						id="parent_submit_mode" name="parent_submit_mode" value="add"
						data-options="required:false" style="display: none;" />
					<input class="easyui-validatebox" type="text" name="status"
						id="taskStatus" value="new" data-options="required:false"
						style="display: none;" />
					<input class="easyui-validatebox" type="text" id="tid"
						name="desensitizeTaskId" data-options="required:false"
						style="display: none;" />
					<div class="parametersSet clearfix">
						<dl class="clearfix parameterDl">
							<dt>
								任务名称:
							</dt>
							<dd>
								<input class="easyui-validatebox" id="taskName" type="text"
									name="taskName"
									data-options="required:true,validType:['name','maxLength']">
								<span class="inputRequired">*</span>
							</dd>
						</dl>
						<dl class="clearfix parameterDl">
							<dt>
								审批人:
							</dt>
							<dd>
								<input class="easyui-combobox" id="auditUserId" name="auditUserId"
									style="width: 200px;"
									data-options="valueField:'userId',textField:'userName',editable:false,onSelect:function(row){$('#auditName').val(row.userName);}" />
								<input type="hidden" id="auditName" name="auditName" />
								<span class="inputRequired">*</span>
							</dd>
						</dl>
						<dl class="clearfix parameterDl">
							<!--<dt>
								任务文件:
							</dt>
							<dd>
								<input id="fb" name="file" class="easyui-filebox"
									style="width: 300px; height: 32px;"
									data-options="buttonText:'&nbsp;&nbsp;&nbsp;&nbsp;导入&nbsp;&nbsp;&nbsp;&nbsp;',prompt:'请选择要导入的文件...',accept:'application/pdf',required:true">
								<span class="inputRequired">*</span>
							</dd>
						--></dl>
					</div>
				</form>
				<div class="submitButton">
					<a class="easyui-linkbutton"
						style="margin-left: 50px; margin-top: 20px;" onclick="saveApply()">保存</a>
					<a class="easyui-linkbutton"
						style="margin-left: 150px; margin-top: 20px;"
						onclick="submitApply()">提交</a>
				</div>
			</div>
		</div>

		<!-- 用户授权 -->
		<!-- fit:true, -->
		<div id="userAuth" class="easyui-window" title="脱敏授权"
			data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,constrain:true,inline:true"
			style="width: 820px; height: 400px; display: none;">

			<div class="tmcpLayout" style="width: 600px; margin: 0 auto;">
				<form name="myform" id="userAuthFrom">
					<dl class="clearfix">
						<dt>
							用户:
						</dt>
						<dd id="currentAuthUserName"></dd>
						<!-- userId,String userLogin -->
					</dl>
					<dl class="clearfix">
						<dt class="marginTop">
							源：
						</dt>
						<dd>
							<table border="0">
								<tr>
									<th>
										未授权的源
									</th>
									<th></th>
									<th>
										已授权的源
									</th>
								</tr>
								<tr>
									<td>

										<select id="unauthorizedsourceName" class="choseSelect"
											multiple size="5" name="list1"
											ondblclick="moveOption(document.myform.list1, document.myform.list2,'city1')">

										</select>
									</td>
									<td>
										<input class="removeBtnLeft" type="button" value=" "
											onclick="moveOption(document.myform.list1, document.myform.list2,'city1')"
											name="B1">
										<br>
										<input class="removeBtnRight" type="button" value=""
											onclick="moveOption(document.myform.list2, document.myform.list1,'city1')"
											name="B2">
									</td>
									<td>
										<select id="authorizedSourceName" class="choseSelect" multiple
											size="5" name="list2"
											ondblclick="moveOption(document.myform.list2, document.myform.list1,'city1')">

										</select>
										<input type="hidden" name="city1" id="city1" value="">
									</td>
								</tr>
							</table>
						</dd>
					</dl>
					<dl class="clearfix">
						<dt class="marginTop">
							目标：
						</dt>
						<dd>
							<table border="0">
								<tr>
									<th>
										未授权的目标
									</th>
									<th></th>
									<th>
										已授权的目标
									</th>
								</tr>
								<tr>
									<td>
										<select id="unauthorizedTargetName" class="choseSelect"
											multiple size="5" name="list3"
											ondblclick="moveOption(document.myform.list3, document.myform.list4,'city2')">
										</select>
									</td>
									<td>
										<input class="removeBtnLeft" type="button" value=" "
											onclick="moveOption(document.myform.list3, document.myform.list4,'city2')"
											name="B1">
										<br>
										<input class="removeBtnRight" type="button" value=""
											onclick="moveOption(document.myform.list4, document.myform.list3,'city2')"
											name="B2">
									</td>
									<td>
										<select id="authorizedTargetName" class="choseSelect" multiple
											size="5" name="list4"
											ondblclick="moveOption(document.myform.list4, document.myform.list3,'city2')">

										</select>
										<input type="hidden" name="city2" id="city2" value="">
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
							<textarea name="message" style="width: 454px;"></textarea>
						</dd>
					</dl>

				</form>
				<div class="submitButton">
					<button href="javascript:void(0)"
						class="easyui-linkbutton linkbuttonFront"
						onclick="clearAuthForm()">
						重置
					</button>
					<button href="javascript:void(0)" class="easyui-linkbutton"
						onclick="javascript:submitForm1()">
						确认
					</button>
				</div>
			</div>
		</div>
	</body>
</html>