<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>
<%
	String path = request.getContextPath();
	String basePath = request.getScheme() + "://"
			+ request.getServerName() + ":" + request.getServerPort()
			+ path + "/";
	//鹿城银行加解密标识                LCYHJJM		
	String LCYHJJM =  com.zhhr.util.ParamUtil.getParamValue("LCYHJJM");
			
	//User user = (User) session.getAttribute(Constants.USER_INFO);
%>
<!DOCTYPE html>
<html>
<head>
<base href="<%=basePath%>">
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>敏感信息</title>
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

	$(function() {
		/*表格数据的显示*/
		$('#dg').datagrid({
			url : '${pageContext.request.contextPath}/sys/parameters/getRegexparaPage.do',
			checkOnSelect : true,
			singleSelect : true,
			fitColumns : true,
			remoteSort : true,
			pageList : [ 10, 20, 50 ],
			columns : [ [
				{field : "ck",checkbox : "true"},
				{field : 'elementId',hidden : true},
				{field : 'elementName',title : '敏感信息',width : '12%',sortable : true},
				{field : 'searchType',title:'算法类别',width: '6%',sortable:true,formatter:
					function(value,row,index){return searchTypeMap.get(value);}},
				{field : 'attribute1',title:'敏感级别',width: '5%',sortable:true,formatter:
				function(value,row,index){return elementLevelMap.get(value);}},
				{field : 'attribute6',title:'敏感类别',width: '10%',sortable:true,formatter:
				function(value,row,index){return elementCategory.get(value);}},
				{field : 'attribute3',title : '注释信息',width : '14%',sortable : true},
				{field : 'dataSearchPatternValue',title : '正则表达式',width : '35%',sortable : true},
				{field : 'description',title : '描述',width : '5%',sortable : true},
				{field : 'lastUpdateDate',title : '修改日期',width : '10%',sortable : true,align : 'center'},
				{field : '  ',title : '校验',width : '8%',align : 'center',
					formatter : function(value, row, index) {
						return '<a   title="校验" onclick=valiregex(\''
								+ row.elementId
								+ '\') class="operate-icon icon-vali"></a>';
				}} ] ],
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
				var id = selectedArray[0].elementId;
				var url = "${pageContext.request.contextPath}/sys/parameters/getElementByPrimaryKey.do?elementId="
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
		
		//数据分析
		$('#analyze').bind('click',function() {
				$('#analyzeWin').window({
					width : 660,
					height : 360,
					title : '扫描预览',
					constrain : true,
					inline : true,
					shadow : true,
					collapsible : false,
					minimizable : false,
					maximizable : false,
					modal : true
				});
				//$('#parent_submit_mode').val("update");
				
				//清空
				$("#valicontext").empty(); 
				$('#attribute2').val("");
				$('#valiresult').val("");
				$("#valicontext").val("");
			//	$("#analyzeWin").css("visibility", "visible");
				$('#analyzeWin').show();
				$('#analyzeWin').window('open');
				$('#analyzeWin').window('center');
			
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
							ids.push(selectedArray[i].elementId);
						}
						$.ajax({
							cache : true,
							type : "POST",
							url : "${pageContext.request.contextPath}/sys/parameters/deleteRegexParameter.do?ids="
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
			url = "${pageContext.request.contextPath}/sys/parameters/addRegexParameter.do";
		}
		if ("update" == parent_submit_mode) {
			url = "${pageContext.request.contextPath}/sys/parameters/updateByElementId.do";
		}
		if($("#searchType").combobox('getValue')==2){
			$('#dataSearchPatternValue').validatebox({
				required : false
			});
		}else if($("#searchType").combobox('getValue')==1){
			$('#ruleUploadID').validatebox({
				required : false
			});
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
			url : "${pageContext.request.contextPath}/sys/parameters/getRegexparaPage.do?",
			queryParams : {
				search : $("#searchText").val()
			}
		});
	}
	function reload() {
	$("#searchText").val("");
		$('#dg').datagrid({
			url : '${pageContext.request.contextPath}/sys/parameters/getRegexparaPage.do'
		});
	}
	function valiregex(value) {
	//清空
	$("#valicontext").empty(); 
	$("#valicontext").val(""); 
	
	$("#valiresult").empty(); 
	//	alert(value)
		if (value.length >= 1) {
			$('#valiWin').window({
				width : 660,
				height : 360,
				title : '校验 ',
				constrain : true,
				inline : true,
				shadow : true,
				collapsible : false,
				minimizable : false,
				maximizable : false,
				modal : true
			});
			var url = "${pageContext.request.contextPath}/sys/parameters/getElementRegexByPrimaryKey.do?elementId="+ value;
			$('#valiForm').form('load', url);
			$('#valiname').validatebox({editable : false});
			$('#valiregex').validatebox({editable : false});
			$("#valiWin").css("visibility", "visible");
			$('#valiWin').show();
			$('#valiWin').window('open');
			$('#valiWin').window('center');
			$("#valicontext").empty(); 
	        $("#valiresult").empty(); 
		} else {
			$.messager.alert('提示', '请选择一条记录!', 'info');
		}
	}
	function vali(){
	$.ajaxSettings.async = false;//设置为同步	
	//清空
	 $("#valiresult").empty(); 
	 if(!$("#valiForm").form('validate')){return;}
	 //获取正则,context	
	 var elementId=document.getElementById("valielementid").value;  
	// alert(elementId);
	// return;
	 var regex=document.getElementById("valiregex").value;  
	// alert(regex);
	 var context=document.getElementById("valicontext").value;  
	 
	// alert(context);
	 //	 return;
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
		//alert(data.attribute2);
        	$("#valiresult").val(data.attribute2);
        },
        error: function(jqXHR, textStatus, errorMsg){
     	alert("请求失败：" + errorMsg);
	    }
	});
	//$('#valiForm').form('load', url);
      $("#valicontext").empty(); 
	}
	
	
		function analyze(){
	$.ajaxSettings.async = false;//设置为同步	
	//清空
	 $("#valiresult").empty(); 
	 if(!$("#analyzeForm").form('validate')){return;}
	 //获取正则,context	
	 var elementId=document.getElementById("analyzeementid").value;  
	 var regex=document.getElementById("valiregex").value;  
	 var context=document.getElementById("analyzecontext").value;  
	var url = "${pageContext.request.contextPath}/sys/parameters/analyzeData.do";
	var jsondata = {context:context, elementId:elementId};	
	$.ajax({
        dataType : "json",
		type : "POST",
        url:url,
        data:jsondata,
        success:function(data){
		//alert(errorMsg);
		//alert(data.attribute2);
        	$("#analyzeResult").val(data.attribute2);
        },
        error: function(jqXHR, textStatus, errorMsg){
     	alert("请求失败：" + errorMsg);
	    }
	});
      $("#valicontext").empty(); 
	}
	
	
	
	function valiclose() {	
		$('#valiForm').form('reset');
		$('#valiWin').window('close');
	}
	
	function analyzeclose() {	
		$('#analyzeForm').form('reset');
		$('#analyzeWin').window('close');
	}
	//qsf 180815 扫描规则exp
	function exportHandler(){
		var rows = $('#dg').datagrid('getSelections');
        if(rows.length==1){
			window.location.href="${pageContext.request.contextPath}/sys/parameters/exportCsv.do?elementId="+rows[0].elementId;
         }else{
            $.messager.alert('提示', '请选择一条记录!', 'info');
           }
		}
	function importHandler(){
			$('#importDesWin').window({    
			    width:400,    
			    height:200,
			    title:'导入扫描规则',
			    inline:true,
			    constrain:true,
			    shadow:true,    
			    modal:true,
			    minimizable:false,
			    maximizable:false,
			    collapsible:false  
			});
	} 
		function submitFormExcel(){
		$('#importMask').form('submit',{ 
	            url:"${pageContext.request.contextPath}/sys/parameters/uploadFile.do?_t="+new Date().getTime(), 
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
		$(function() { 	
		$('#searchType').combobox({
            onSelect: function (row) {
            	if (row != null){
            		 if (row.code==1) {
                     	$('#regular_div').show();
                     	$('#searchRule_div').hide(); 
                     }else if(row.code==2){
                     	$('#regular_div').hide();
                     	$('#searchRule_div').show(); 
                     }else{
                     //	$('#regular_div').show();
                     //	$('#searchRule_div').show(); 
                     }	
            	}
               
            }
        });
		});
		
		function queryElementIdAndName(){		
		var scanTaskTemplateId =$("#scanTaskTemplate").val();
		$("#templateHidden").val(scanTaskTemplateId);
		$.ajax({
				type:"post",
				url:"${pageContext.request.contextPath}/cong/manual/securityRulesNamesAndId.do", 
				data:{scanTaskTemplateId:scanTaskTemplateId},
				async: false,
				dataType:"json",
				success:function(dataSourceSecurity){
				html="";		
				$(dataSourceSecurity).each(function(i) {
				   var json = dataSourceSecurity[i];
				   $.each(json, function(key, value){
					   
				       html+=  '<option value="'+key+'">'+value+'</option>' ;
				       
				     });
				});
				$("#listColumns").find("select").each(function(){
					$(this).empty().append(html);
				});
				//其它select标签中不要用name="securityRulesNamesAndId"
				//$('select[name="securityRulesNamesAndId"]').append(html); 
						
				}
			});
			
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
					<a href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter"  plain="true" onclick="importHandler()">扫描规则导入</a>					
				    <a href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-out" plain="true" onclick="exportHandler()">扫描规则导出</a>
				    
				    <a id="analyze" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-edit" plain="true">扫描预览</a>
				    
			</div>
			<div class="searchBox1">
				<input id="searchText" class="easyui-searchbox"
					data-options="searcher:searchSource">
			</div>
		</div>
	</div>

	<!-- 添加/修改隐藏页面 -->
	<div id="parentWin" style="display:none;">
		<form id="parentForm" method="post"
			enctype="multipart/form-data">
			<input class="easyui-validatebox" type="text" id="parent_submit_mode"
				name="parent_submit_mode" data-options="required:false"
				style="display:none;" /> <input class="easyui-validatebox"
				type="text" name="elementId" data-options="required:false"
				style="display:none;" />
			<div class="paeameterBox clearfix">
				<div class="parametersSet clearfix">
					<div class="clearfix parameterDl">
						<label for="name">敏感信息:</label> <input class="easyui-validatebox" style="width:420px;"
							id="name" type="text" name="elementName"
							data-options="required:true,validType:['name','maxLength']" /> <span
							class="inputRequired">*</span>
					</div>
				</div>
				<div class="parametersSet clearfix">
				<div class="clearfix parameterDl">
				<label for=search_type>扫描算法类别</label>
				<input id="searchType" name="searchType" class="easyui-combobox" style="width:100px"
				            required="true" validType="selectValueRequired['searchType']"
							data-options="valueField:'code',textField:'value',
							url:'${pageContext.request.contextPath }/sys/dict/getdictByParentCode.do?code=SCAN_CATEGORY',
							loadFilter:function(data){data.unshift({code:'',value:'-请选择-'});return data;}"/>
							<span class="inputRequired">*</span>
				</div>
				</div>
				<div class="parametersSet clearfix" id='regular_div'>
					<div class="clearfix parameterDl" >
						<label for="value">正则表达式:</label> <textarea
							class="easyui-validatebox" type="text" style="height:60px;width:420px;"
							name="dataSearchPatternValue" id="dataSearchPatternValue"
							data-options="required:true,validType:'maxLength'" ></textarea>
						<span class="inputRequired">*</span>
						<span style="color: #ff4f4f;display:inline-block;width:90px;vertical-align:top">仅供记录匹配扫描使用</span> 
					</div>
				</div>
				<div class="parametersSet clearfix">
					<div class="clearfix parameterDl">
						<label for="value">注释信息:</label> <textarea
							class="easyui-validatebox" type="text" style="height:60px;width:420px;"
							name="attribute3"
							data-options="required:true,validType:'maxLength'" ></textarea>
						<span class="inputRequired">*</span>
						<span style="color: #ff4f4f;display:inline-block;width:90px;vertical-align:top;">(英文,分隔)仅供列名注释(不区分大小写)匹配扫描使用</span>
					</div>
				</div>
				
				<%
				if(null!=LCYHJJM && "Y".equals(LCYHJJM)){
				%>
				<div>
					<label for="value">是否预处理:</label>
					<select id="isPre" class="easyui-combobox" name=attribute4 style="width:200px;">   
					    <option value="Y">是</option>   
					    <option value="N">否</option>   
					</select>  
				</div>	
				
				<%} %>
				<div>
				<label for="element_level">敏感级别</label>
				<input name="attribute1" class="easyui-combobox" style="width:100px"
							data-options="valueField:'code',textField:'value',
							url:'${pageContext.request.contextPath }/sys/dict/getdictByParentCode.do?code=ELEMENT_LEVEL',
							loadFilter:function(data){data.unshift({code:'',value:'-请选择-'});return data;}"/>
				</div>
				<div>
				<label for="element_category">敏感类别</label>
				<input name="attribute6" class="easyui-combobox" style="width:100px"
							data-options="valueField:'code',textField:'value',
							url:'${pageContext.request.contextPath }/sys/dict/getdictByParentCode.do?code=ELEMENT_CATEGORY',
							loadFilter:function(data){data.unshift({code:'',value:'-请选择-'});return data;}"/>
				</div>
				<%
				if(null!=LCYHJJM && "Y".equals(LCYHJJM)){
				%>
				<div class="parametersSet clearfix">
					<div class="clearfix parameterDl">
							<label for="name">预处理算法名[密钥]:</label> <input class="easyui-validatebox" style="width:420px;"
								id="preSecurityName" type="text" name="attribute5"
								data-options="validType:['name','maxLength']" /> 
					</div>	
				</div>
				<%} %>
				<div class="parametersSet clearfix" id='searchRule_div'> 
			    	<div class="clearfix parameterDl">
			    		<label for="searchRuleClassName">算法程序:</label>
							<input class="easyui-filebox" id="ruleUploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:200px">
			    	<span class="inputRequired">*</span>
			    	</div>
			    	
			    </div>	
			    
			    <div class="parametersSet clearfix">
					<div class="clearfix parameterDl">
						<label for="name">精准黑名单:</label> <input class="easyui-validatebox" style="width:420px;"
							id="attribute7" type="text" name="attribute7"
							 /> 
							 <span style="color: #ff4f4f;display:inline-block;width:90px;vertical-align:top;">
							 多个使用;分割</span>
					</div>
				</div>
				
				 <div class="parametersSet clearfix">
					<div class="clearfix parameterDl">
						<label for="name">模糊黑名单:</label> <input class="easyui-validatebox" style="width:420px;"
							id="attribute8" type="text" name="attribute8"
							 /> 
							 <span style="color: #ff4f4f;display:inline-block;width:90px;vertical-align:top;">
							 多个使用;分割</span>
					</div>
				</div>
				
				<div class="parametersSet clearfix">
					<div class="clearfix parameterDl">
						<label for="name">白名单:</label> <input class="easyui-validatebox" style="width:420px;"
							id="attribute9" type="text" name="attribute9"
							 /> 
							 <span style="color: #ff4f4f;display:inline-block;width:90px;vertical-align:top;">
							 多个使用;分割</span>
					</div>
				</div>
				
				<div>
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
		<div id="analyzeWin" style="display:none;">
		<form id="analyzeForm" method="post"
			enctype="application/x-www-form-urlencoded; charset=utf-8" style="padding-top:10px;">
			<input class="easyui-validatebox" type="text" id="vali_submit_mode"
				name="vali_submit_mode" data-options="required:false"
				style="display:none;" /> <input class="easyui-validatebox" id="analyzeementid"
				type="text" name="analyzeementid"  data-options="required:false"
				style="display:none;" />
			<div class="paeameterBox clearfix">
				<div class="clearfix parameterDl">
					<label for="valicontext">分析内容:</label>
					<textarea class="easyui-validatebox" name="analyzecontext" id="analyzecontext"
						style="height:60px;width:420px;"
						data-options="required:true,validType:'description'"></textarea>
						<span class="inputRequired">*</span>
				</div>
				<div class="parametersSet clearfix">
					<div class="clearfix parameterDl" >
						
<input type="text" style="text-align:center; border-style: none; border-bottom-style: solid; 
border-bottom-color:white;height:30px;width:420px;"/>
					</div>
				</div><div class="clearfix parameterDl">
					<label for="valiresult">敏感信息:</label>
					<textarea class="easyui-validatebox" name="attribute2" id="analyzeResult"
						style="height:30px;width:420px;"
						data-options="validType:'attribute2'"></textarea>
				</div>
			</div>
			<div class="submitButton" >
				<a class="easyui-linkbutton"  id="valistart"
					style="align: center; margin-top: 20px;" onclick="analyze()">分析</a>
					<a class="easyui-linkbutton"
					style="margin-left: 60px; margin-top: 20px;"
					onclick="analyzeclose()">关闭</a>
			</div>
		</form>
	</div>
	<!-- 校验 -->
	<div id="valiWin" style="display:none;">
		<form id="valiForm" method="post"
			enctype="application/x-www-form-urlencoded; charset=utf-8" style="padding-top:10px;">
			<input class="easyui-validatebox" type="text" id="vali_submit_mode"
				name="vali_submit_mode" data-options="required:false"
				style="display:none;" /> <input class="easyui-validatebox" id="valielementid"
				type="text" name="elementId"  data-options="required:false"
				style="display:none;"  />
			<div class="paeameterBox clearfix">
				<div class="parametersSet clearfix">
					<div class="clearfix parameterDl">
						<label for="name">敏感信息:</label> <input class="easyui-validatebox" style="width:420px;"
							id="valiname" type="text" name="elementName"
							data-options="required:true,validType:['name','maxLength']" /> <span
							class="inputRequired">*</span>
					</div>
				</div>
				<div class="parametersSet clearfix">
					<div class="clearfix parameterDl" >
						<label for="value">正则表达式:</label> <textarea id="valiregex" style="height:60px;width:420px;"
							class="easyui-validatebox" type="text"
							name="dataSearchPatternValue"
							data-options="required:true,validType:'maxLength'" ></textarea>
						<span class="inputRequired">*</span>
					</div>
				</div>
				<div class="clearfix parameterDl">
					<label for="valicontext">校验内容:</label>
					<textarea class="easyui-validatebox" name="valicontext" id="valicontext"
						style="height:60px;width:420px;"
						data-options="required:true,validType:'description'"></textarea>
						<span class="inputRequired">*</span>
				</div>
				<div class="clearfix parameterDl">
					<label for="valiresult">校验结果:</label>
					<textarea class="easyui-validatebox" name="attribute2" id="valiresult"
						style="height:30px;width:420px;"
						data-options="validType:'attribute2'"></textarea>
				</div>
			</div>
			<div class="submitButton" >
				<a class="easyui-linkbutton"  id="valistart"
					style="align: center; margin-top: 20px;" onclick="vali()">校验</a>
					<a class="easyui-linkbutton"
					style="margin-left: 60px; margin-top: 20px;"
					onclick="valiclose()">关闭</a>
			</div>
		</form>
	</div>
		<!--  导入脱敏信息-->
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