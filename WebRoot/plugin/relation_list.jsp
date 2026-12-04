<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>
<%
	String path = request.getContextPath();
	String basePath = request.getScheme() + "://"
			+ request.getServerName() + ":" + request.getServerPort()
			+ path + "/";
%>
<!DOCTYPE html>
<html>
<head>
<base href="<%=basePath%>">
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>系统参数</title>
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
				return 500 >= value.length;
			},
			message : '输入内容不能超过500个字符'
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
		}
	});

	$(function() {
		/*表格数据的显示*/
		$('#dg')
				.datagrid(
						{
							url : '${pageContext.request.contextPath}/sys/parameters/getRegexSecurityRelationPage.do',
							checkOnSelect : true,//如果为true，当用户点击行的时候该复选框就会被选中或取消选中
							singleSelect : false,//true  只允许选择一行  
							fitColumns : true,
							remoteSort : true,
							pageList : [ 10, 20, 50 ],
							columns : [ [
									{
										field : "ck",
										checkbox : "true"
									},
									{
										field : 'id',
										hidden : true
									},
							
										{
										field : 'element_name',
										title : '敏感信息',
										width : '35%',
										sortable : true
									},
										
								/* 	{
										field : 'security_rule_name',
										title : '算法',
										width : '28%',
										sortable : true
									}, */
									{
										field : 'description',
										title : '描述',
										width : '35%',
										sortable : true
									},
									{
										field : 'LAST_UPDATE_DATE',
										title : '修改日期',
										width : '30%',
										sortable : true,
										align : 'center'
									}
									/* {field:'operate',title:'操作',width:'6%',formatter:operate} */
						 ] ],
							toolbar : "#tb"
						});
/* 		$("#left").click(function(){			
			var checkText=$("#left").find("option:selected").text();
			var elementId = $("#left").val();
			$.ajax({
             		cache: true,
             		type: "POST",
             		url:"${pageContext.request.contextPath}/math/management/getSRuleNameByElementId.do?elementId="+elementId,
             		async: false,
             		dataType:"json",
             		success: function(data) {
             			if(data.success){ 
							var dataArr = data.rows;
							$("#selectId").attr("checked",false);
							$("#right").empty();
              				for(var i=0;i<dataArr.length;i++){
								$("#right").append("<option value='"+dataArr[i].securityRuleId+"'>"+dataArr[i].securityRuleName+"</option>");
             				}
				   		}else{
					    }
             		}
	           	});
	       
		}); */
		//校验描述description
		$('textarea[name="description"]').validatebox({
			required : false,
			validType : [ 'length[1,100]' ]

		});
		//添加   
		$('#add')
				.bind(
						'click',
						function() {
							$('#parentForm').form('reset');
							//弹窗的类型加载
							$("#type")
									.combobox(
											{
												url : '${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=type',
												method : 'get',
												valueField : 'code',
												textField : 'value',
												//editable:false,
												panelHeight : 'auto',
												onLoadSuccess : function() { //默认选中第一条数据
													var data = $(this)
															.combobox('getData');
													if (data.length > 0) {
														$('#type').combobox(
																'select',
																data[0].code);//默认选中第一行
													}
												}
											});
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
		$('#edit')
				.bind(
						'click',
						function() {
							//弹窗的类型加载
							$("#type")
									.combobox(
											{
												url : '${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=type',
												method : 'get',
												valueField : 'code',
												textField : 'value',
												//editable:false,
												panelHeight : 'auto'
											});
							var selectedArray = $('#dg').datagrid(
									'getSelections');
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
								var id = selectedArray[0].id;
								var url = "${pageContext.request.contextPath}/sys/parameters/getRegexSecurityRelationByPrimaryKey.do?id="
										+ id;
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

		//删除
		$('#del')
				.bind(
						'click',
						function() {
							var selectedArray = $('#dg').datagrid(
									'getSelections');
							if (selectedArray.length != 0) {
								var str = selectedArray.length
										+ '条数据将被删除,是否继续?';
								$.messager
										.confirm(
												'提示',
												str,
												function(flag) {
													if (flag) {
														var ids = [];
														for ( var i = 0; i < selectedArray.length; i++) {
															ids
																	.push(selectedArray[i].elementId);
														}
														$
																.ajax({
																	cache : true,
																	type : "POST",
																	url : "${pageContext.request.contextPath}/sys/parameters/deleteRegexParameter.do?ids="
																			+ ids,
																	async : false,
																	dataType : "json",
																	success : function(
																			data) {
																		//$.messager.alert('成功',data.message, 'info');
																		$('#dg')
																				.datagrid(
																						'reload');
																	},
																	error : function() {
																		$.messager
																				.alert(
																						'失败',
																						"删除失败",
																						'error');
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
				debugger;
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
		$('#dg')
				.datagrid(
						{
							contentType : "application/json; charset=utf-8",
							type : "post",
							url : "${pageContext.request.contextPath}/sys/parameters/getRegexSecurityRelationPage.do",
							queryParams : {
								search : $("#searchText").val()
							}
						}

				);
	}
	function reload() {
		$('#dg')
				.datagrid(
						{
							url : '${pageContext.request.contextPath}/sys/parameters/getRegexparaPage.do?'
						});
	}
	//////////////////////
		/*添加模板*/
	function addHandler(){		
		$("#selectId").attr("checked",false);
		$("#right").empty();
		$("#tbl").find("tbody").empty();
		$.ajax({
   			cache: true,
   			type: "POST",
   		//	url:"${pageContext.request.contextPath}/math/elementSearchDetails/ajaxList.do",
   			url:"${pageContext.request.contextPath}/math/elementSearchDetails/unConfigList.do",
   			async: false,
   			dataType:"json",
   			success: function(data) {
   				$("#left").empty();
   				var dataArr = data.rows;
   				for(var i=0;i<dataArr.length;i++){
						$("#left").append("<option value='"+dataArr[i].elementId+"'>"+dataArr[i].elementName+"</option>");
  				}
   			}
    	});
			$.ajax({
          			cache: true,
          			type: "POST",
          			url:"${pageContext.request.contextPath}/math/template/getSecurityNameAll.do",
          			async: false,
          			dataType:"json",
          			success: function(data) {
              			for(var i=0;i<data.length;i++){
              				$("#right").append("<option value='"+data[i].securityRuleId+"'>"+data[i].securityRuleName+"</option>");
                  		}
          			}
           	}); 

		$('#parentWin').window({    
		    width:600,    
		    height:'100%',
		    title:'添加配置',
		    inline:true,
		    shadow:true,    
		    modal:true,
		    constrain:true,
		    collapsible:false,
		   	minimizable:false,
		    maximizable:false,
		});
		
		  $('#parentForm').form('reset');
		  $('#parent_submit_mode').val("add"); 
		  $('#temp').validatebox('enable'); 
		  $("#parentWin").css("visibility","visible");
		  $('#parentWin').show();
		  $('#parentWin').window('open');
		  $('#parentWin').window('center');
	}	
			/*修改*/
	function editHandler(){
	var selectedArray = $('#dg').datagrid('getSelections');
	if (selectedArray.length ==1) {

		var temId=selectedArray[0].id;
		  $('#parentWin').window({    
			    width:600,    
			    height:'100%',
			    title:'修改',
			    inline:true,
			    shadow:true,
			    modal:true,
			    constrain:true,
			    collapsible:false,
		   		minimizable:false,
		   		maximizable:false,
			});
		  
		    $.ajax({
        			cache: true,
        			type: "POST",
        			//保留选择项
        			//url:"${pageContext.request.contextPath}/math/elementSearchDetails/ajaxList.do",
        			url:"${pageContext.request.contextPath}/math/elementSearchDetails/getSelectById.do?id="+temId,
        			
        			async: false,
        			dataType:"json",
        			success: function(data) {
        			//	alert(JSON.stringify(data));
        				$("#left").empty();
        				var dataArr = data.rows;
        				for(var i=0;i<dataArr.length;i++){
						$("#left").append("<option value='"+dataArr[i].elementId+"'>"+dataArr[i].elementName+"</option>");
       				}
        			}
         		});
         		
         	$.ajax({
          			cache: true,
          			type: "POST",
          			url:"${pageContext.request.contextPath}/math/template/getSecurityNameAll.do",
          			async: false,
          			dataType:"json",
          			success: function(data) {
              			for(var i=0;i<data.length;i++){
              				$("#right").append("<option value='"+data[i].securityRuleId+"'>"+data[i].securityRuleName+"</option>");
                  		}
          			}
           	}); 
		  //$('.f_right').empty();
	      $('#parent_submit_mode').val("update");
		  var url= "${pageContext.request.contextPath}/math/template/getRelationByPrimaryKey.do?templateId="+temId;
		  // 设置加载完成后回调  
         $('#parentForm').form({onLoadSuccess:loadsuccedit});
		  $('#parentForm').form('load',url);
		  $('#temp').validatebox('disable');
		  //$("#parentWin").css("visibility","visible");  
		  $('#parentWin').show();
	      $('#parentWin').window('open');
	      $('#parentWin').window('center');
}else{$.messager.alert('提示', '请选择一条记录!', 'info');}
	}
 function editHandlerrow(temId){
	var selectedArray = $('#dg').datagrid('getSelections');
//	if (selectedArray.length !=0) {
		var temId=selectedArray[0].id;
	alert(temId)
		  $('#parentWin').window({    
			    width:600,    
			    height:'100%',
			    title:'修改',
			    inline:true,
			    shadow:true,
			    modal:true,
			    constrain:true,
			    collapsible:false,
		   		minimizable:false,
		   		maximizable:false,
			});
		  
		    $.ajax({
        			cache: true,
        			type: "POST",
        			//保留选择项
        			//url:"${pageContext.request.contextPath}/math/elementSearchDetails/ajaxList.do",
        			url:"${pageContext.request.contextPath}/math/elementSearchDetails/getSelectById.do?id="+temId,
        			
        			async: false,
        			dataType:"json",
        			success: function(data) {
        				//alert(JSON.stringify(data));
        				$("#left").empty();
        				var dataArr = data.rows;
        				for(var i=0;i<dataArr.length;i++){
						$("#left").append("<option value='"+dataArr[i].elementId+"'>"+dataArr[i].elementName+"</option>");
       				}
        			}
         		});
         		
         	$.ajax({
          			cache: true,
          			type: "POST",
          			url:"${pageContext.request.contextPath}/math/template/getSecurityNameAll.do",
          			async: false,
          			dataType:"json",
          			success: function(data) {
              			for(var i=0;i<data.length;i++){
              				$("#right").append("<option value='"+data[i].securityRuleId+"'>"+data[i].securityRuleName+"</option>");
                  		}
          			}
           	}); 
		  //$('.f_right').empty();
	      $('#parent_submit_mode').val("update");
		  var url= "${pageContext.request.contextPath}/math/template/getRelationByPrimaryKey.do?templateId="+temId;
		  // 设置加载完成后回调  
         $('#parentForm').form({onLoadSuccess:loadsuccedit});
		  $('#parentForm').form('load',url);
		  $('#temp').validatebox('disable');
		  //$("#parentWin").css("visibility","visible");  
		  $('#parentWin').show();
	      $('#parentWin').window('open');
	      $('#parentWin').window('center');
//}else{$.messager.alert('提示', '请选择一条记录!', 'info');}
	}
		function change(){
		//var flags = $("#selectId").prop("checked");
		var flags = $("#selectId").is(':checked');
		if(!flags){
			$("#right").empty();
		}else{ 
			$("#right").empty();
			$.ajax({
          			cache: true,
          			type: "POST",
          			url:"${pageContext.request.contextPath}/math/template/getSecurityNameAll.do",
          			async: false,
          			dataType:"json",
          			success: function(data) {
              			for(var i=0;i<data.length;i++){
              				$("#right").append("<option value='"+data[i].securityRuleId+"'>"+data[i].securityRuleName+"</option>");
                  		}
          			}
           	}); 
		}
		
	}
		/*重置表单*/
	function clearForm(){
		$("#selectId").attr("checked",false);
		var parent_submit_mode=$('#parent_submit_mode').val();
		if("add"==parent_submit_mode){
			$('#parentForm').form('reset');
			
			///$("#right").empty();
			var $table = $("#tbl");
			$table.find("tbody").empty();
			$('#parent_submit_mode').val("add");
		}else if("update"==parent_submit_mode){
		  var tId = $('#temId').val();
		  var url= "${pageContext.request.contextPath}/math/template/getRelationByPrimaryKey.do?templateId="+tId;
		  $('#parent_submit_mode').val("update");
		  $("#desc").empty(); 
	      $("#desc").val(""); 
		  // 设置加载完成后回调  
	      $('#parentForm').form({onLoadSuccess:loadsucc});
		  $('#parentForm').form('load',url);
		}
		
	}
		function loadsucc(data){
		//console.log(data)
		//$("#right").empty();
		var $table = $("#tbl");
		$table.find("tbody").empty();
		//alert(JSON.stringify(data));
		var leftVal = data.elementid;
		var rightVal = data.securityruleid;
		if(leftVal.length>0){
	    var tr = "<tr><td valign='bottom'>"+data.elementname.trim()+"+"+data.securityrulename.trim()+"</td><td align='center' valign='bottom'>"+'<a class="operate-icon icon-close" href="javascript:;" onclick="deleteGroupStrategy(this)" val="'+leftVal+'|'+rightVal+'"></a>'+"</td></tr>";
	    // alert(tr)
	       $("#desc").val(data.description);
	        $table.append(tr);
	        }
	}
		/*从组合策略中删除*/
	function deleteGroupStrategy(obj){
		var tr=obj.parentNode.parentNode;
		var tbody=tr.parentNode;
		var sourceText=$(obj).attr("val").split("|");
		for(var i=0;i<eleIds.length;i++){
			if(eleIds[i]==sourceText[0][0]){
				eleIds.splice(i,1);
				break;
			}
		}
		for(var i=0;i<secIds.length;i++){
			if(eleIds[i]==sourceText[1][0]){
				eleIds.splice(i,1);
				break;
			}
		}
		tbody.removeChild(tr);
	}

		/*添加到组合策略*/
	 var index = 0;
	 var eleIds = [];
	 var secIds = [];
	 function addGroupStrategy() {
	 //////修改//////////////////////////////
	 if( $('#parent_submit_mode').val()=="update1"){
	// alert($('#parent_submit_mode').val())
	    		var retrue=false;
		var leftText=$("#left").find("option:selected").text();
		var rightText=$("#right").find("option:selected").text();
	//	alert(leftText)
	//	alert(rightText)
		if(!leftText){
			$.messager.alert('提示信息', '请选择左侧敏感信息', 'warning');
			return false;
		}
		if(!rightText){
			$.messager.alert('提示信息', '请选择右侧算法', 'warning');
			return false;
		}
	    var leftString = $("#left").val().join(",");
	    var leftArr = leftString.split(",");
	    var rightString = $("#right").val().join(",");
	    var rightArr = rightString.split(",");
	 //    alert(leftString)
	 // alert(rightString)
	 //   alert(leftArr)
	 //   alert(rightArr)
	    if(leftArr.length == 1 && rightArr.length == 1){
		    var $table = $("#tbl");
	/* 	    $table.find("tr").each(function(i){
		    //alert(leftText+"+"+rightText)
				if($(this).find("td").text()==(leftText+"+"+rightText)){
					$.messager.alert('提示信息', '不能重复添加', 'warning');
					retrue=true;
					
					return false;
				}
			}); */
		    if(!retrue&&index==0){
		   		eleIds[index] = $("#left").val().join("");
				secIds[index] = $("#right").val().join("");
		        var tr = '<tr><td valign="bottom">'+leftText+'+'+rightText+'</td><td align="center" valign="bottom">'+'<a class="operate-icon icon-close" href="javascript:;" onclick="deleteGroupStrategyedit(this)" val="'+$("#left").val().join(",")+"|"+$("#right").val().join(",")+'"></a>'+'</td></tr>';
		       // alert(tr)
		       //alert(index)
		        $table.append(tr);
		        index =index+1;
		    }else{
		      $.messager.alert('提示信息', '只能添加一组!', 'warning');
		      return false;
		    }
	    }else{
	    	$.messager.alert('提示信息', '修改一对一!', 'warning');
		}
	 }else{
	 ///////////添加/////////////////////
		var retrue=false;
		//var s1=$("#right").val();
		//var s2= $("#right").get(0).selectedindex;
		//alert(s1)
		//alert(s2)
		//var acc = $("#right option:selected").text();
	
		var leftText=$("#left").find("option:selected").text();
		var rightText=$("#right").find("option:selected").text();
		if(!leftText){
			$.messager.alert('提示信息', '请选择左侧敏感信息', 'warning');
			return false;
		}
		if(!rightText){
			$.messager.alert('提示信息', '请选择右侧算法', 'warning');
			return false;
		}
	    var leftString = $("#left").val().join(",");
	    var leftArr = leftString.split(",");
	    var rightString = $("#right").val().join(",");
	    var rightArr = rightString.split(",");
	   // alert(leftString)
	 //  alert(rightString)
	 //   alert(leftArr)
	 //   alert(rightArr)
	    if(leftArr.length == 1 && rightArr.length == 1){
	  //  if(leftArr.length == 1 ){
	    	
		    var $table = $("#tbl");
		    $table.find("tr").each(function(i){
		   // alert($(this).find("td").text())
		   // alert(leftText+"+"+rightText)
				if($(this).find("td").text()==(leftText+"+"+rightText)){
					$.messager.alert('提示信息', '不能重复添加', 'warning');
					retrue=true;
					return false;
				}
			});
		    if(!retrue){
		   		eleIds[index] = $("#left").val().join("");
				secIds[index] = $("#right").val().join("");
		        var tr = '<tr><td valign="bottom">'+leftText+'+'+rightText+'</td><td align="center" valign="bottom">'+'<a class="operate-icon icon-close" href="javascript:;" onclick="deleteGroupStrategy(this)" val="'+$("#left").val().join(",")+"|"+$("#right").val().join(",")+'"></a>'+'</td></tr>';
		       // alert(tr)
		        $table.append(tr);
		        index =index+1;
		    }
	    }else{
	    	$.messager.alert('提示信息', '一对一组合添加!', 'warning');
		}}
	  }
	  	function deleteGroupStrategyedit(obj){
		var tr=obj.parentNode.parentNode;
		var tbody=tr.parentNode;
		var sourceText=$(obj).attr("val").split("|");
		for(var i=0;i<eleIds.length;i++){
			if(eleIds[i]==sourceText[0][0]){
				eleIds.splice(i,1);
				break;
			}
		}
		for(var i=0;i<secIds.length;i++){
			if(eleIds[i]==sourceText[1][0]){
				eleIds.splice(i,1);
				break;
			}
		}
		tbody.removeChild(tr);
		index=0;
	}
	  	/*提交表单*/
	function submitForm(){
		
		//var elementIds = eleIds.join(",");
 		//var securityRuleIds = secIds.join(",");
 		var leftArr = [];
 		var rightArr = [];
 		$("#tbl").find("a").each(function(){
 			var tmpArr = $(this).attr("val").split("|");
 			leftArr.push(tmpArr[0]);
 			rightArr.push(tmpArr[1]);
 		});
 		var elementIds = leftArr.join(",");
 		var securityRuleIds = rightArr.join(",");
 		var desc=document.getElementById("desc").value; 
 		
 		//alert(desc)
        var parent_submit_mode=$('#parent_submit_mode').val();
        var url="";
        if("add"==parent_submit_mode){
            url="${pageContext.request.contextPath}/math/template/addRecurityRegex.do?";
        }
        if("update"==parent_submit_mode){
 	    var selectedArray = $('#dg').datagrid('getSelections');
		var id=selectedArray[0].id;
		//alert(id)
        	url="${pageContext.request.contextPath}/math/template/updateRecurityRegexRelation.do?id="+id; 
        	//alert(parent_submit_mode)
        }
        $('#parentForm').form('submit', {    
        	url:url, 
 			onSubmit: function(param){
        		  param.elementIds = elementIds;    
				  param.securityRuleIds = securityRuleIds;
				  param.desc=desc;
		          var isValid = $(this).form('validate');
		          if(elementIds=="" || securityRuleIds==""){
		        	  	$.messager.alert('提示信息', "未添加敏感信息和算法 !", 'error');
						return false;
		          }
				  if (!isValid){
					 $.messager.progress('close');
				  }
				  return isValid;	            
 			},    
 			success:function(data){
			        var json = $.parseJSON(data);
	                if(json.success){  
						//$.messager.alert('提示信息', json.message, 'info');
						$('#dg').datagrid('reload');
						$('#parentWin').window('close');
					}
					else{
					     $.messager.alert('提示信息', json.message, 'error');
					}
 			}
 			    
        }); 
  		
	}
		/*批量删除*/
	function deleteHandler(){
		var selectedArray = $('#dg').datagrid('getSelections');
		  
		  if(selectedArray.length!=0){
	  			var str = selectedArray.length + '条数据将被删除,是否继续?';
	  			$.messager.confirm('提示',str,function(flag){
	               if(flag){
	            	   var ids =[];
	                   for(var i=0;i<selectedArray.length;i++){
	                   	ids.push(selectedArray[i].id);
	                   }
	                 //  alert(ids)
	          			$.ajax({
	               			cache: true,
	               			type: "POST",
	               			url:"${pageContext.request.contextPath}/math/template/deleteRelationByPrimaryKey.do?ids="+ids,
	               			async: false,
	               			dataType:"json",
	               			success: function(data) {
	               				if(data.success){ 
	          						    //$.messager.alert('提示信息',data.message, 'info');
	          						    $('#dg').datagrid('reload');
	          					    }else{
	          					    	$.messager.alert('提示信息',data.message, 'warning');
	          						}
	               			}
	               		});
	               }
	  		    });
		  }
		  else{
				$.messager.alert('提示信息', '请选择一条记录!', 'info');  //提示信息 
		  }
	}  
		/*单个删除*/
	function deleteSingleHandler(temId){
		$.messager.confirm('提示信息',"确认要删除吗?",function(flag){
			if(flag){
				$.ajax({
		 			cache: true,
		 			type: "POST",
		 			url:"${pageContext.request.contextPath}/math/template/deleteByPrimaryKey.do?ids="+temId,
		 			async: false,
		 			dataType:"json",
		 			success: function(data) {
		 				if(data.success){ 
						    //$.messager.alert('提示信息',data.message, 'info');
						    $('#dg').datagrid('reload');
					    }else{
					    	$.messager.alert('提示信息',data.message, 'warning');
						}
		 			}
		 		});
			}
		});
		
	}
		/*添加操作图标*/
	function operate(value, row, index) {  
		
	    return '<a href="javascript:void(0)" title="修改" onclick="editHandlerrow(\''+row.templateId+'\')" class="operate-icon icon-edit"></a><a href="javascript:void(0)"  title="删除" onclick="deleteSingleHandler(\''+row.templateId+'\')" class="operate-icon icon-cancel"></a>';  
	}
		function loadsuccedit(data){
		//console.log(data)
		//alert(data.length)
		//$("#right").empty();
		var $table = $("#tbl");
		$table.find("tbody").empty();
		//alert(JSON.stringify(data));
		for(var i=0;i<data.length;i++){
		var leftVal = data[i].elementid;
		var rightVal = data[i].securityruleid;
		if(leftVal.length>0){
	    var tr = "<tr><td valign='bottom'>"+data[i].elementname.trim()+"+"+data[i].securityrulename.trim()+"</td><td align='center' valign='bottom'>"+'<a class="operate-icon icon-close" href="javascript:;" onclick="deleteGroupStrategyedit(this)" val="'+leftVal+'|'+rightVal+'"></a>'+"</td></tr>";
	  //   alert(tr)
	       $("#desc").val(data[i].description);
	        $table.append(tr);
	        }
	        index=index+1;
	}}
		function loadsucceditlist(data){
		//alert(data);		
		//$("#right").empty();
		var $table = $("#tbl");
		$table.find("tbody").empty();
		for(var i=0;i<data.length;i++){
			//console.log(data);
			var leftVal = data.elementList[i].elementId;
			var rightVal = data.ruleList[i].securityRuleId;
	        var tr = "<tr><td valign='bottom'>"+data.elementList[i].elementName+"+"+data.ruleList[i].securityRuleName+"</td><td align='center' valign='bottom'>"+'<a class="operate-icon icon-close" href="javascript:;" onclick="deleteGroupStrategy(this)" val="'+leftVal+'|'+rightVal+'"></a>'+"</td></tr>";
	        $table.append(tr);
		}
	}
</script>
</head>
<body class="easyui-layout tmcpLayout">
	<!-- <div class="tmcpCenter" region="center"> -->
	<div class="tmcpCenter checkAllBlock" region="center">
		<div id="dg" style="height: 100%; width: 100%;" 
			data-options="
			   singleSelect:true,
				rownumbers:true,
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
		<div id="tb" style="padding:5px;height:auto">
			<div>
					<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addHandler()">新增</a>
					<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-edit" plain="true" onclick="editHandler()">修改</a>
				
				<!-- <a id="del" href="javascript:void(0);" class="easyui-linkbutton"  iconCls="icon-cancel" plain="true">删除</a> -->
				<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="deleteHandler()">删除</a>
			</div>
			<div class="searchBox1">
				<input id="searchText" class="easyui-searchbox"
					data-options="searcher:searchSource">
			</div>
		</div>
	</div>

	<!-- 添加/修改隐藏页面 -->
	<div id="parentWin" class="tmcpLayout" style="display:none;">
					<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded" >
					    <input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="visibility: hidden;"/>   
					    <input class="easyui-validatebox" id="temId" type="text" name="templateId" data-options="required:false" style="visibility: hidden;"/>   

					    <div>
					    	<table border="0px" width="500" >
			
								<tr>
								<td>
									<div class="tmtip">
									  <span for="security">脱敏策略:</span>  
									  <div class="f_l"> 
											<div class="f_left">
												<div class="top_l">敏感信息</div>
												<select multiple="multiple" style="width: 160px;height: 200px;" id="left">
												</select>
											</div>
											<div class="f_center">+</div>
											<div class="f_right">
												<div class="top_r">
													<font>算法</font>
													<!-- 2-24ie8bug wf -->
													<!-- <p style="float:right;" onclick="change()" ><label style="width:auto!important;" for="selectId"><input type="checkbox" name="" id="selectId"/>显示全部</label></p> -->
												</div>
												<select multiple="multiple" style="width: 160px;height: 200px;" id="right">
												</select>
											</div>
										</div>
									</div>
								</td>
								</tr>
								
							</table>
					    </div>
					   
					    <div class="mlutip">
					    	<a class="easyui-linkbutton" onclick="addGroupStrategy()">添加组合策略</a>
					    	<div style="min-height: 60px;border:1px solid #dadada;margin-top:10px;">
					    		<table id="tbl" >
									<tr>
										
									</tr>
								</table>
					    	</div>		
					    </div>
					    <div class="distip">   
					        <span for="description">描述:</span>
					        <textarea id="desc"  class="easyui-validatebox" data-options="validType:'description'" name="description" style="height:80px;width:362px!important;float:none;"></textarea>
					    </div>  
				   </form>
				   <div class="distmpButton">
						<a class="easyui-linkbutton"
							style="margin-left: 150px; margin-top: 20px;"
							onclick="clearForm()">重置</a>
				   		<a class="easyui-linkbutton" 
						style="margin-left: 150px; margin-top: 20px;"
						onclick="submitForm()">确认</a>
				   </div>
				</div> 
</body>
</html>