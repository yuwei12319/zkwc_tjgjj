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
	<title>算法管理</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	$.ajaxSettings.async = false;//设置为同步
	var typeMap = getmap("mathtype");//获取数据字典参数对应的值
	var levelMap = getmap("mathlevel");
	$.extend($.fn.validatebox.defaults.rules, {
		name: {
			validator: function (value, param) {
			return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
	    	},
	    	 message : '算法名称只允许汉字、英文字母、数字及下划线'
		},
		maxLength: {
			validator: function(value, param){
				return  30 >= value.length;
			},
			message: '输入内容不能超过30个字符'
		},
		textLength: {
			validator: function(value, param){
				return  20 >= value.length;
			},
			message: '输入内容不能超过20个字符'
		},
		description: {
			validator: function(value, param){
				return  300 >= value.length;
			},
			message: '输入内容不能超过300个字符'
		}
	});

	$(function(){
		$('#dg').datagrid({
	    	url:'${pageContext.request.contextPath}/math/management/mathRulePage.do',
	    	fitColumns:true,
			border : true,
			striped : true,
			pageList: [10, 20, 50],
	    	checkOnSelect: true, //如果为true，当用户点击行的时候该复选框就会被选中或取消选中
	    	singleSelect:false,//如果为true，则只允许选择一行
	    	columns:[[
				{field:'ck',checkbox:true,width:'8%' },
				{field:'securityRuleId',title:'序号',width:'',hidden:true},
				{field:'securityRuleName',title:'名称',width:'17%'},
				{field:'type',title:'类型',width:'17%',formatter:type},
				{field:'level',title:'级别',width:'16%',formatter:level},
				{field:'lastUpdatedDate',title:'时间',width:'17%'},
				{field:'common',title:'常用',width:'16%',formatter:common},
				{field:'operate',title:'操作',width:'16%',formatter:operate}
	    	]],
	    	toolbar:"#tb"
		});

		$("a.add").click(function(){
			var obj = "<dl class=\"clearfix\" ><dt>&nbsp;</dt>";
		    	obj=obj+"<dd class=\"mathInputSel\">";
		    	//obj=obj+"<input id=\"\" value = \"\" type=\"text\" name=\"parameterName\"><select name=\"parameterType\"><option value=\"1\">下拉框</option><option value=\"2\">文本</option></select><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>";
		    	//obj=obj+"<span>参数名称 :</span><input class=\"easyui-validatebox\" id=\"\" value = \"\" type=\"text\" name=\"parameterName\" data-options=\"required:true,validType:['textLength']\"><span>参数名称 :</span><input class=\"easyui-validatebox\" id=\"\" value = \"\" type=\"text\" name=\"parameterName\" data-options=\"required:true,validType:['textLength']\"><select name=\"parameterType\"><option value=\"2\">文本</option></select><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>";
		    	obj=obj+"<span>参数名称 : </span><input class=\"easyui-validatebox\" id=\"\" value = \"\" type=\"text\" name=\"parameterName\" data-options=\"required:true,validType:['textLength']\"><span>参数描述 : </span><input class=\"easyui-validatebox\" id=\"\" value = \"\" type=\"text\" name=\"desc\" data-options=\"required:true,validType:['description']\"><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>";
		    	obj=obj+"</dd>";
		    	obj=obj+"</dl>";
			$(".clearDIV").append(obj);
			$("input[name=parameterName]").validatebox();
			$("input[name=desc]").validatebox();
		});

		$("body").on("click","a.del",function(){
			$(this).closest("dl").remove();
		});
		//加载下拉框数据
		loadCombox();

		//------------

		$('#securityRuleName').keypress(function(e) {
            // 兼容FF和IE和Opera
        　　	var theEvent = e || window.event;
        　　	var code = theEvent.keyCode || theEvent.which || theEvent.charCode;
	        　　	if (code == 13) {
	            //回车查询
	        　　 	     searchForm();
	        　　	}
        });

		//------------


	});

	function loadCombox(){
		//加载级别
		$.ajax({
			//async:false,
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=mathlevel',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--请选择--'});
	        	$('#levelForm').combobox('loadData',data);
	        	//data.shift({code:'',value:'--全部--'});
	        	//data.unshift({code:'',value:'--请选择--'});
	        	$('#levelparentForm').combobox('loadData',data);
	        }
		});

		//加载类型
		$.ajax({
			//async:false,
			type:"POST",
	        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=mathtype',
	        dataType:"json",
	        success: function(data) {
	        	data.unshift({code:'',value:'--请选择--'});
	        	$('#typeForm').combobox('loadData',data);
	        	//data.shift({code:'',value:'--全部--'});
	        	//data.unshift({code:'',value:'--请选择--'});
	        	$('#typeparentForm').combobox('loadData',data);
	        }
		});
	}
	/*添加算法*/
	function addHandler(){
		$('#parentWin').window({
		    width:740,
		    height:400,
		    title:'添加算法',
		    inline:true,
		    shadow:true,
		    modal:true,
		    constrain:true,
		    collapsible:false,
		    minimizable:false,
		    maximizable:false,

		});

	  $('#parentForm').form('reset');
	  $("#parentForm .clearDIV").empty();
	  $("#parentForm #div1").empty();
	  $('#parent_submit_mode').val("add");
	  $('#securityId').validatebox('enable');
	 // $("#parentWin").css("visibility","visible");
	  $('#parentWin').show();
      $('#parentWin').window('open');
      $('#parentWin').window('center');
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
                   	ids.push(selectedArray[i].securityRuleId);
                   }
           		$.ajax({
                 			cache: true,
                 			type: "POST",
                 			url:"${pageContext.request.contextPath}/math/management/deleteByPrimaryKey.do?ids="+ids,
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
			$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息
		}
	}
	/*查询常用*/
	function searchHandler(){
		$('#dg').datagrid({ url:'${pageContext.request.contextPath}/math/management/queryIsCommon.do'});
	}

	/*修改算法*/
	function editHandler(srId){
		  $('#parentWin').window({
			    width:740,
			    height:400,
			    title:'修改算法',
			    inline:true,
			    shadow:true,
			    modal:true,
			    constrain:true,
			    collapsible:false,
		   		minimizable:false,
		   		maximizable:false,
			});
		  $('#parentForm').form('reset');
		  $("#parentForm .clearDIV,#parentForm #div1").empty();
	      $('#parent_submit_mode').val("update");
		  var url= "${pageContext.request.contextPath}/math/management/getSecurityRuleByPrimaryKey.do?securityRuleId="+srId;
		  $("#div1").show();
	      $('#securityId').validatebox('disable');
		  // 设置加载完成后回调
          $('#parentForm').form({onLoadSuccess:loadsucc});
		  $('#parentForm').form('load',url);
		  $("#parentWin").css("visibility","visible");
		  $('#parentWin').show();
	      $('#parentWin').window('open');
	      $('#parentWin').window('center');
	}

	/*回显设置参数*/
	function loadsucc(data){
		for(var i=0;i<data.paramList.length;i++){
			var bj = "<dl class=\"clearfix\" ><dt>&nbsp;</dt>";
	    	bj=bj+"<dd class=\"mathInputSel\">";
	    	if(data.paramList[i].type==2){
	    	bj=bj+"<span>参数名称 : </span><input class=\"easyui-validatebox\" id=\"\" value = \""+data.paramList[i].parameterName+"\" type=\"text\" name=\"parameterName\" data-options=\"required:true,validType:['textLength']\"><span>参数描述 : </span><input class=\"easyui-validatebox\" id=\"\" value = \""+data.paramList[i].description+"\" type=\"text\" name=\"desc\" data-options=\"required:true,validType:['description']\"><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>";
	    	//bj=bj+"<input class=\"easyui-validatebox\" id=\"\" value = \""+data.paramList[i].parameterName+"\" type=\"text\" name=\"parameterName\" data-options=\"required:true,validType:['textLength']\"><select name=\"parameterType\"><option value=\""+data.paramList[i].type+"\" selected>文本</option></select><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>";
	    	//bj=bj+"<input id=\"\" value = \""+data.paramList[i].parameterName+"\" type=\"text\" name=\"parameterName\"><select name=\"parameterType\"><option value=\"\">下拉框</option><option value=\""+data.paramList[i].type+"\" selected>文本</option></select><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>";
			}else{

	    	//bj=bj+"<input id=\"\" value = \""+data.paramList[i].parameterName+"\" type=\"text\" name=\"parameterName\"><select name=\"parameterType\"><option value=\""+data.paramList[i].type+"\" selected>下拉框</option><option value=\"\" >文本</option></select><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>";
			}
	    	bj=bj+"	</dd>";
	    	bj=bj+"</dl>";
			$("#div1").append(bj);
			$("input[name=parameterName]").validatebox();
			$("input[name=desc]").validatebox();
		}
		$('#uploadID').textbox('setValue',data.securityRuleActualName);
	}


	/*单个删除*/
	function deleteSingleHandler(srId){

		$.messager.confirm('提示信息',"确认要删除吗?",function(flag){
			if(flag){
				$.ajax({
		 			cache: true,
		 			type: "POST",
		 			url:"${pageContext.request.contextPath}/math/management/deleteByPrimaryKey.do?ids="+srId,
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

	/*条件查询*/
	function searchForm(){
		//var securityRuleName = $("#securityRuleName").textbox('getValue');
		//alert(securityRuleName);
		//securityRuleName = encodeURIComponent(encodeURIComponent(securityRuleName));

		$('#dg').datagrid({ url:'${pageContext.request.contextPath}/math/management/mathRulePage.do?'+
		encodeURI($("#myform").serialize())});
	}

	/*提交表单*/
	function submitForm(){
		var parent_submit_mode=$('#parent_submit_mode').val();
        var url="";
        if("add"==parent_submit_mode){
            url="${pageContext.request.contextPath}/math/management/addSecurityRule.do?"+$("#parentForm").serialize();
        }
        if("update"==parent_submit_mode){
        	url="${pageContext.request.contextPath}/math/management/updateSecurityRule.do?"+$("#parentForm").serialize();
        }
        $('#parentForm').form('submit', {
        	url:url,
            onSubmit: function(){
        	var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}
				var typeValid = $("#typeparentForm").combobox('getValue');
				if(typeValid==''){
					$.messager.alert('提示信息',"算法类型或算法级别未选择!", 'warning');
					return false;
				}
				var levelType = $("#levelparentForm").combobox('getValue');
				if(levelType==''){
					$.messager.alert('提示信息',"算法类型或算法级别未选择!", 'warning');
					return false;
				}
				var fileupload = $("#uploadID").filebox('getValue');
				if( "add"==parent_submit_mode && fileupload==''){
					$.messager.alert('提示信息',"算法程序未选择!", 'warning');
					return false;
				}

					return isValid;
	            },
            success:function(data){

	            	var json = $.parseJSON(data);

                    if(json.success){
                    	//$.messager.alert('提示信息', json.message, 'info');
						$('#parentWin').window('close');
						$('#dg').datagrid('reload');
					}
					else{
					     $.messager.alert('提示信息', json.message, 'error');
					}
            }
        });

	}
	/*重置表单*/
	function clearForm(){
	    var parent_submit_mode = $('#parent_submit_mode').val();
	    //alert(parent_submit_mode);
		if("add"==parent_submit_mode){
			$('#parentForm').form('reset');
			$("#parentForm .clearDIV,#parentForm #div1").empty();
			$('#parent_submit_mode').val("add");
		}else if("update"==parent_submit_mode){
			 var sId = $('#sId').val();
			 $('#parentForm').form('reset');

		     $("#parentForm .clearDIV,#parentForm #div1").empty();
			 var url= "${pageContext.request.contextPath}/math/management/getSecurityRuleByPrimaryKey.do?securityRuleId="+sId;
			 $("#div1").show();
			 $('#parent_submit_mode').val("update");
			 // 设置加载完成后回调
	         $('#parentForm').form({onLoadSuccess:loadsucc});
			 $('#parentForm').form('load',url);
		}

	}

	/*下拉框动态取值组合*/
	/*function change(){
		var i = $('#mathType').combobox('getText');
		var j = $('#levelwindow').combobox('getText');
		var result = "";
		result = i+"("+j+")";
		$("#securityId").val(result);
	}*/

	/*添加操作图标*/
	function operate(value, row, index) {
	    return '<a href="javascript:void(0)" title="修改" onclick="editHandler(\''+row.securityRuleId+'\')" class="operate-icon icon-edit"></a><a href="javascript:void(0)"  title="删除" onclick="deleteSingleHandler(\''+row.securityRuleId+'\')" class="operate-icon icon-cancel"></a>';
	}
	function common(value, row, index){
		if(value=='Y'){
			return "是";
		}else{
			return "否";
		}
	}
	function type(value,row,index){
		return typeMap.get(value);
	}
	function level(value,row,index){
		return levelMap.get(value);
	}
	</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter checkAllBlock" region="center"  >
		<div id="dg"  style="height: 100%; width: 100%;"
				data-options="striped:false,displayMsg:false,
										rownumbers:true,
           						 		autoRowHeight:false,
            							pagination:true,
            							pageSize:10">
		</div>
		<div id="tb" style="padding:5px;height:auto">
			<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
				<div style="margin-bottom:5px">
					<span>名称:</span>
					<input type="text" name="securityRuleName" id="securityRuleName" style="border:1px solid #dadada;" onkeyup="this.value=this.value.replace(/^ +| +$/g,'')">
					<span>类型：</span>
					<input  class="easyui-combobox" name="type" id="typeForm"
					 style="width: 200px;" data-options="valueField:'code',textField:'value',panelHeight:'150',
					"></input>
					<span>级别：</span>
					<input class="easyui-combobox" name="level" id="levelForm"
					 style="width: 200px;" data-options="valueField:'code',textField:'value',panelHeight:'150'
					 "></input>
					<span  class="toolSpan">
						<a id="search" href="#" class="easyui-linkbutton" onclick="searchForm()">查&nbsp;&nbsp;询</a>
					</span>
				</div>
			</form>
			<div>
				<a href="#" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addHandler()">新增</a>
				<a href="#" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="deleteHandler()">删除</a>
				<a href="#" class="easyui-linkbutton" iconCls="icon-search" plain="true" onclick="searchHandler()">查询常用</a>
			</div>
		</div>
	</div>

		<!--  算法管理-新增 -->
	<div id="parentWin" style="display:none;">
		<div class="tmcpLayout"  id="newAlgorithm">
			<form id="parentForm" method="post" enctype="multipart/form-data">
		    	 <input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="display:none;"/>
				 <input class="easyui-validatebox" type="text" id="sId" name="securityRuleId" data-options="required:false" style="display:none;"/>
		    	 <input class="easyui-validatebox" type="text" name="securityRuleActualName" data-options="required:false" style="display:none;"/>
		    	<div class="parametersSet clearfix">
				    <dl class="clearfix parameterDl">
			    		<dt>算法名称:</dt>
			    		<dd>
			    			<input class="easyui-validatebox" id="securityId" type="text" name="securityRuleName" data-options="required:true,validType:['name','maxLength']"/>
			    			<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>算法类型:</dt>
			    		<dd>
			    			<input  class="easyui-combobox" name="type" id="typeparentForm"
							 style="width: 200px;" data-options="required:true,valueField:'code',textField:'value',panelHeight:'150',
							"></input>
							<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
		    	</div>
		    	<div class="parametersSet clearfix">
			    	<dl class="clearfix parameterDl">
			    		<dt>算法级别:</dt>
			    		<dd>
			    			<input class="easyui-combobox" name="level" id="levelparentForm"
							 style="width: 200px;" data-options="required:true,valueField:'code',textField:'value',panelHeight:'150'
							 "></input>
							<span class="inputRequired">*</span>
			    		</dd>
			    	</dl>
			    	<dl class="clearfix parameterDl">
			    		<dt>算法程序:</dt>
			    		<dd>
							<input class="easyui-filebox" id="uploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:100%">
							<span class="inputRequired">*</span>
						</dd>
			    	</dl>
			    </div>
		    	<dl class="clearfix">
		    		<dt>是否设置为常用:</dt>
		    		<dd>
		    			<span class="marginRight">
		    				<input class="easyui-validatebox" type="radio" value="Y" name="common" id="yes" checked=>
		    				<label for="yes">是</label>
		    			</span>
		    			<span class="marginRight">
		    				<input class="easyui-validatebox" type="radio" value="N" name="common" id="no">
		    				<label for="no">否</label>
		    			</span>
		    		</dd>
		    	</dl>
		    	<dl class="clearfix" id="adddl">
		    		<dt>控制参数个数:</dt>
		    		<dd>
		    			<a class="add" href="javascript:;"><span class="operate-icon  icon-add"></span>新增</a>
		    		</dd>
		    	</dl>
		    	<div class="clearDIV"></div>
		    	<div class="clearfix mathInputSel" id="div1" >

		    	</div>
		    	<dl class="clearfix">
		    		<dt>描述:</dt>
		    		<dd><textarea class="easyui-validatebox" name="description" style="height:80px;width:532px;" data-options="validType:'description'"></textarea></dd>
		    	</dl>
		    </form>
			<div class="submitButton">
				<a class="easyui-linkbutton"
					style="margin-left: 50px; margin-top: 20px;"
					onclick="clearForm()">重置</a>
		   		<a class="easyui-linkbutton"
					style="margin-left: 150px; margin-top: 20px;"
					onclick="submitForm()">确认</a>
			</div>
		</div>
	</div>
</body>
</html>
