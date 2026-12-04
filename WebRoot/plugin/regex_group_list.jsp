<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>
<%
	String path = request.getContextPath();
	String basePath = request.getScheme() + "://"
			+ request.getServerName() + ":" + request.getServerPort()
			+ path + "/";
	//User user = (User) session.getAttribute(Constants.USER_INFO);
%>
<!DOCTYPE html>
<html>
<head>
<base href="<%=basePath%>">
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>敏感组合</title>
<%@include file="/jsframe/baseEasyui.jsp"%>
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath }/themes/mystyle.css">
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath }/themes/icon.css">
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath }/demo/demo.css">
<%@include file="/jsp/public/dictUtil.jsp"%>
<style type="text/css">
.combo-panel {
	height: auto !important;
}
</style>
<script type="text/javascript">

 	var elementGroupIdNow ="";
	$.ajaxSettings.async = false;//设置为同步	
	var elementLevelMap=getmap("ELEMENT_LEVEL");//获取数据字典参数对应的值
	var elementCategory=getmap("ELEMENT_CATEGORY");//获取数据字典参数对应的值
	var searchTypeMap=getmap("SCAN_CATEGORY");//获取数据字典参数对应的值
	$.extend($.fn.validatebox.defaults.rules, {
		name : {
			validator : function(value, param) {
				//return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
				return true;
			},
			message : '名称不能含有特殊字符'
		},
		maxLength : {
			validator : function(value, param) {
				return 1000 >= value.length;
			},
			message : '输入内容不能超过1000个字符'
		},
		noChinese : {
			validator : function(value, param) {
				return /^[^\u4E00-\u9FA5]+$/.test(value);
			},
			message : '不能输入中文'
		},
		description : {
			validator : function(value, param) {
				return 300 >= value.length;
			},
			message : '输入内容不能超过300个字符'
		},
		selectValueRequired: {
            validator: function(value,param){
                return value=='-请选择-'?false:true;
            },
            message: '该输入项为必输项'
        }
	});

	
	function operate(value, row, index) { 
			//class="operate-icon icon-cancel"
		   return '<a href="javascript:void(0)" title="敏感配置" onclick="goToAuthOne(\''+row.elementGroupId+'\')" class="operate-icon icon-auth"></a>';  
		}
	
	$(function() {
		/*表格数据的显示*/
		$('#dg').datagrid({
			url : '${pageContext.request.contextPath}/plugin/ElementSearch/getGroupPage.do',
			checkOnSelect : true,
			singleSelect : true,
			fitColumns : true,
			remoteSort : true,
			pageList : [ 10, 20, 50 ],
			columns : [ [
				{field : "ck",checkbox : "true"},
				{field : 'elementGroupId',hidden : true},
				{field : 'elementGroupName',title : '敏感组合名称',width : '20%',sortable : true},
				{field : 'description',title : '描述',width : '65%',sortable : true},
				{field:'operate',title:'操作',width:'15%',formatter:operate}
				] ],
				toolbar : "#tb"
		});

		//校验描述description
		$('textarea[name="description"]').validatebox({
			required : false,
			validType : [ 'length[1,100]' ]

		});
		//添加   
		$('#add').bind('click',function() {
			$('#parentForm').form('reset');
			$('#parentWin').window({
				width : 660,
				height : 360,
				title : '添加',
				constrain : true,
				inline : true,
				shadow : true,
				collapsible : false,
				minimizable : false,
				maximizable : false,
				modal : true
			});
			$('#parent_submit_mode').val("add");
			$('#name').validatebox({
				editable : true
			});
			$("#parentWin").css("visibility", "visible");
			$('#parentWin').show();
			$('#parentWin').window('open');
			$('#parentWin').window('center');
		});
		//修改
		$('#edit').bind('click',function() {
			var selectedArray = $('#dg').datagrid('getSelections');
			if (selectedArray.length == 1) {
				$('#parentWin').window({
					width : 660,
					height : 360,
					title : '修改',
					constrain : true,
					inline : true,
					shadow : true,
					collapsible : false,
					minimizable : false,
					maximizable : false,
					modal : true
				});
				$('#parent_submit_mode').val("update");
				var id = selectedArray[0].elementGroupId;
				var url = "${pageContext.request.contextPath}/plugin/ElementSearch/getElementGroupByPrimaryKey.do?elementGroupId="
						+ id;
				   $('#parentForm').form({onLoadSuccess:loadsucc});
				$('#parentForm').form('load', url);
				$('#name').validatebox({
					editable : false
				});
				$("#parentWin").css("visibility", "visible");
				$('#parentWin').show();
				$('#parentWin').window('open');
				$('#parentWin').window('center');
			} else {
				$.messager.alert('提示', '请选择一条记录!', 'info');
			}
		});
		
		/*回显设置参数*/
		function loadsucc(data){
			var prefix='com.huarui.scanrules';
			$('#ruleUploadID').textbox('setValue',data.searchRuleClassName.substring(prefix.length));
		}
		//删除
		$('#del').bind('click',function() {
			var selectedArray = $('#dg').datagrid('getSelections');
			if (selectedArray.length != 0) {
				var str = selectedArray.length+ '条数据将被删除,是否继续?';
				$.messager.confirm('提示',str,function(flag) {
					if (flag) {
						var ids = [];
						for ( var i = 0; i < selectedArray.length; i++) {
							ids.push(selectedArray[i].elementGroupId);
						}
						$.ajax({
							cache : true,
							type : "POST",
							url : "${pageContext.request.contextPath}/plugin/ElementSearch/deleteElementGroup.do?ids="
									+ ids,
							async : false,
							dataType : "json",
							success : function(data) {
								$.messager.alert('提示', data.message, 'info'); 
								$('#dg').datagrid('reload');
							},
							error : function() {
								//alert(2);
								//$.messager.alert('提示', data.message, 'info'); 
								$.messager.alert('失败',"删除失败",'error');
							}
						});
					}
				});
			} else {
				$.messager.alert('提示', '请选择一条记录!', 'info'); //提示信息 
			}
		});
	});
	function clearAndClose() {
		$('#parentForm').form('reset');
		$('#parentWin').window('close');
	}
	function saveParent() {
		var parent_submit_mode = $('#parent_submit_mode').val();
		var url = "";
		if ("add" == parent_submit_mode) {
			url = "${pageContext.request.contextPath}/plugin/ElementSearch/addElementGroup.do";
		}
		if ("update" == parent_submit_mode) {
			url = "${pageContext.request.contextPath}/plugin/ElementSearch/updateByElementGroupId.do";
		}
		
		$('#parentForm').form({
			url : url,
			onSubmit : function() {
				var isValid = $(this).form('validate');
				if (!isValid) {
					$.messager.progress('close');
				}
				return isValid;
			},
			success : function(data) {
				//debugger;
				var json = $.parseJSON(data);
				if (json.success) {
					//$.messager.alert('成功', json.message, 'info');
					$('#dg').datagrid('reload');
					$('#parentWin').window('close');
				} else {
					$.messager.alert('失败', json.message, 'error');
				}

			}
		});
		// submit the form    
		$('#parentForm').submit();
	}
	function searchSource(value) {
		//	alert(value);
		var search = value;
		$('#dg').datagrid({
			contentType : "application/json; charset=utf-8",
			type : "post",
			url : "${pageContext.request.contextPath}/plugin/ElementSearch/getGroupPage.do",
			queryParams : {
				search : $("#searchText").val()
			}
		});
	}
	function reload() {
	$("#searchText").val("");
		$('#dg').datagrid({
			url : '${pageContext.request.contextPath}/plugin/ElementSearch/getGroupPage.do'
		});
	}

	function vali(){
	$.ajaxSettings.async = false;//设置为同步	
	//清空
	 $("#valiresult").empty(); 
	 if(!$("#valiForm").form('validate')){return;}
	 //获取正则,context	
	 var elementId=document.getElementById("valielementid").value;  
	 var regex=document.getElementById("valiregex").value;  
	 var context=document.getElementById("valicontext").value;  
	// alert(elementId)
	//alert(context)
/* 	var aa=encodeURI(context);
	var bb=encodeURI(elementId);
	//var url = "${pageContext.request.contextPath}/sys/parameters/getRegexByPrimaryKey.do?context="+ context+"&elementId="+elementId;
	$.ajax({
	              contentType : "application/json; charset=utf-8",
				  type : "POST",
	              url:"${pageContext.request.contextPath}/sys/parameters/getRegexByPrimaryKey.do?context="+ aa +"&elementId="+bb      	
		}); */
		
	var url = "${pageContext.request.contextPath}/sys/parameters/getRegexByPrimaryKey.do";
	var jsondata = {context:context, elementId:elementId};	
	$.ajax({
        dataType : "json",
		type : "POST",
        url:url,
        data:jsondata,
        success:function(data){
        	$("#valiresult").val(data.attribute2);
        },
        error: function(jqXHR, textStatus, errorMsg){
     	alert("请求失败：" + errorMsg);
	    }
	});
	//$('#valiForm').form('load', url);
      $("#valicontext").empty(); 
	}
	
	function valiclose() {	
		$('#valiForm').form('reset');
		$('#valiWin').window('close');
	}
	
		//加载用户授权数据库的数据 方法
		
	function loadElement (elementGroupId){
	    $('#configGroupList').empty();
	    $('#unConfigGroupList').empty();
	 //   $('#unauthorizedTargetName').empty();
	 //   $('#authorizedTargetName').empty();
	 //   $('textarea[name="message"]').val('');
		$.ajax({
			type:'get',
			data:{elementGroupId:elementGroupId},
			dataType:'json',
			url:'${pageContext.request.contextPath}/plugin/ElementSearch/getElementNameByGroupId.do',
			success: function(data){
				$('textarea[name="message"]').val(data.getDescrption);
				
				var unConfigGroupList = data.unConfigGroupList;
				$(unConfigGroupList).each(function(){
					$('#unConfigGroupList').append('<option value="'+this.code+'">'+this.value+'</option>');
				});
				var configGroupList = data.configGroupList;
				$(configGroupList).each(function(id,name){
					//debugger;
					$('#configGroupList').append('<option value="'+this.code+'">'+this.value+'</option>');
				});
				
			}
		});
	}
		
		function goToAuthOne(elementGroupId){
		  loadElement (elementGroupId);
		  
		   elementGroupIdNow = elementGroupId;
		   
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
		
			//保存敏感信息配置
	function submitForm1(){
		var list2 = (getvalue(document.myform.list2));
		var message = $('textarea[name="message"]').val(); 
		if(list2.length==0){
			$.messager.alert('提示','至少添加一个源或目标才能保存授权','info');
			return;
		}
		$.ajax({
         type: "post",
         url:'${pageContext.request.contextPath}/plugin/ElementSearch/insertSelective.do',
         //?list4='+getvalue(document.myform.list4)+'&list2='+getvalue(document.myform.list2)+'&userId='+userIdNow+'&userLogin='+currentUserNameNow
         data:{list2:list2,elementGroupId:elementGroupIdNow,message:message},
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
			
	function getvalue(geto){ 
		var allvalue = ""; 
		for(var i=0;i<geto.options.length;i++){ 
			allvalue +=geto.options[i].value + ","; 
		} 
		return allvalue; 
	} 
</script>
</head>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center">
		<div id="dg" style="height: 100%; width: 100%;"
			data-options="
				rownumbers:true,
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
		<div id="tb" style="padding:5px;height:auto">
			<div>
				<a id="add" href="javascript:void(0);" class="easyui-linkbutton"
					iconCls="icon-add" plain="true">新增</a> <a id="edit"
					href="javascript:void(0);" class="easyui-linkbutton"
					iconCls="icon-edit" plain="true">修改</a>
					 <a id="del"
					href="javascript:void(0);" class="easyui-linkbutton"
					iconCls="icon-cancel" plain="true">删除</a>
			</div>
			
			<div class="searchBoxW">
				<input id="searchText" class="easyui-searchbox"
					data-options="searcher:searchSource">
			</div>
			
			
		</div>
	</div>



<!-- 添加/修改隐藏页面 -->
	<div id="parentWin" style="display:none;">
		<form id="parentForm" method="post">
			<input class="easyui-validatebox" type="text" id="parent_submit_mode"
				name="parent_submit_mode" data-options="required:false"
				style="display:none;" /> <input class="easyui-validatebox"
				type="text" name="elementGroupId" data-options="required:false"
				style="display:none;" />
			<div class="paeameterBox clearfix">
				<div class="parametersSet clearfix">
					<div class="clearfix parameterDl regexGroupList">
						<label for="name">敏感信息组合名称:</label> <input class="easyui-validatebox" style="width:420px;"
							id="name" type="text" name="elementGroupName"
							data-options="required:true,validType:['name','maxLength']" /> <span
							class="inputRequired">*</span>
					</div>
				</div>

				<div class="regexGroupList">
					<label for="description">描述:</label>
					<textarea class="easyui-validatebox" name="description"
						style="height:60px;width:420px;"
						data-options="validType:'description'"></textarea>
				</div>
			</div>
			<div class="submitButton">
				<a class="easyui-linkbutton"
					style="align: center; margin-top: 20px;" onclick="saveParent()">确定</a>
				<a class="easyui-linkbutton"
					style="margin-left: 60px; margin-top: 20px;"
					onclick="clearAndClose()">取消</a>
			</div>
		</form>
	</div>
	
	<!-- 添加/修改隐藏页面 -->
	<!-- 用户授权 -->
		<!-- fit:true, -->
		<div id="userAuth" class="easyui-window" title="敏感信息配置" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true,constrain:true,inline:true" style="width:820px;height:400px;display:none;">
			
				<div class="tmcpLayout" style="width:600px;margin:0 auto;">    
				<form name="myform" id ="userAuthFrom">
				    <dl class="clearfix">
				    	<dt class="marginTop"></dt>
				    	<dd>		    		
								<table border="0">
									<tr><th>未配置的敏感信息</th><th></th><th>已配置的敏感信息</th></tr>
									<tr>
										<td>
											<select id="unConfigGroupList" class="choseSelect" multiple size="5" name="list1" ondblclick="moveOption(document.myform.list1, document.myform.list2,'city1')">
												
											</select>
										</td>
										<td>
											<input class="removeBtnLeft" type="button" value=" " onclick="moveOption(document.myform.list1, document.myform.list2,'city1')" name="B1"><br>
											<input class="removeBtnRight" type="button" value="" onclick="moveOption(document.myform.list2, document.myform.list1,'city1')" name="B2">
										</td>
										<td>
											<select id="configGroupList" class="choseSelect" multiple size="5" name="list2" ondblclick="moveOption(document.myform.list2, document.myform.list1,'city1')">
												
											</select>
											<input type="hidden" name="city1" id="city1" value=""> 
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
	
</body>
</html>