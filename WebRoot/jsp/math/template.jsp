<%@ page language="java" import="java.util.*" pageEncoding="UTF-8"%>
<%@page import="com.zhhr.util.UUIDUtil"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8"> 
	<meta http-equiv="X-UA-Compatible" content="IE=edge">
	<title>模板管理</title> 
	<%@include file="/jsframe/baseEasyui.jsp"%>
     <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
     <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript">
	$.extend($.fn.validatebox.defaults.rules, {
		name: {
			validator: function (value, param) {
			     return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
	    	},
	    	 message : '模板名称只允许汉字、英文字母、数字及下划线'
			},
		maxLength: {
			validator: function(value, param){
				return  30 >= value.length;
			},
			message: '输入内容不能超过30个字符'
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
	    	url:'${pageContext.request.contextPath}/math/template/getTemplatePage.do',
	    	fit:true, 
	    	fitColumns:true,
			border : true,
			striped : true,
			pageList: [10, 20, 50],
	    	checkOnSelect: true, //如果为true，当用户点击行的时候该复选框就会被选中或取消选中
	    	singleSelect:false,//如果为true，则只允许选择一行
	    	columns:[[
   				{field:'ck',checkbox:true },
   				{field:'templateId',title:'序号',width:'',hidden:true},
   	        	{field:'templateName',title:'名称',width:'23%'},    
   				{field:'property',title:'属性',width:'23%',formatter:property},   
   				//{field:'description',title:'描述',width:'30%'},   
   	        	{field:'lastUpdatedDate',title:'时间',width:'26%'},
				{field:'operate',title:'操作',width:'26%',formatter:operate}
	    	]],
	    	toolbar:"#tb"
		});

		//var flag = [];
		$("#left").click(function(){
			
			var checkText=$("#left").find("option:selected").text();
			var elementId = $("#left").val();
			//var tru=false;
			//var index;
	       	/*$.each( flag, function(i, n){
	       		if(tru){
	      				return false;
	       		}
	       		
	       		$.each(flag[i],function(k,y){
	            	if(y==checkText){
	            		tru=true;
	            		index=i;
	            		return false
	            	}else{
	            		tru=false;
	            	}
	        	});
	        	
				
		});*/
		//if(!tru){
			$.ajax({
             		cache: true,
             		type: "POST",
             		url:"${pageContext.request.contextPath}/math/management/getSRuleNameByElementId.do?elementId="+elementId,
             		async: false,
             		dataType:"json",
             		success: function(data) {
             			if(data.success){ 
							var dataArr = data.rows;
							//var check=[];
							$("#selectId").attr("checked",false);
							$("#right").empty();
							//check.push(checkText);
              				for(var i=0;i<dataArr.length;i++){
              					//check.push(dataArr[i].securityRuleId); 
								$("#right").append("<option value='"+dataArr[i].securityRuleId+"'>"+dataArr[i].securityRuleName+"</option>");
             				}
             				//flag.push(check);
             				
				   		}else{
				   			// $.messager.alert('提示信息', data.message, 'info');
				   			$("#right").empty();
					    }
             		}
	           	});
				
		     
				/*}else{
					$.each(flag[index],function(k,y){
						for(var m=1;m<flag[index][k].length;m++){
							
	            			for(var s=0;s<$("#right").find("option").length;s++){
	            				if($("#right").find("option").eq(s).val()==flag[index][m]){
	            				   $("#right").empty();
	            					//$("#right").find("option").eq(s).remove();
	            				}
	            			}
	            		}	
	        		})
	        		flag.splice(index, 1);
					//console.log("删除")
				}*/
	       
		});		
	});
	/*添加模板*/
	function addHandler(){
			loadGroup ("-1");
		$("#selectId").attr("checked",false);
		$("#right").empty();
		$("#tbl").find("tbody").empty();
		$.ajax({
   			cache: true,
   			type: "POST",
   			url:"${pageContext.request.contextPath}/math/elementSearchDetails/ajaxList.do",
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
		$('#parentWin').window({    
		    width:700,    
		    height:400,
		    title:'添加模板',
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
	
	/*批量删除*/
	function deleteHandler(){
		var selectedArray = $('#dg').datagrid('getSelections');
		  if(selectedArray.length!=0){
	  			var str = selectedArray.length + '条数据将被删除,是否继续?';
	  			$.messager.confirm('提示',str,function(flag){
	               if(flag){
	            	   var ids =[];
	                   for(var i=0;i<selectedArray.length;i++){
	                   	ids.push(selectedArray[i].templateId);
	                   }
	          			$.ajax({
	               			cache: true,
	               			type: "POST",
	               			url:"${pageContext.request.contextPath}/math/template/deleteByPrimaryKey.do?ids="+ids,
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
	/*点击上升下降*/
	function moveTR(o, up) {
        var tr = $(o).closest('tr'), index = tr.index(), total = tr.closest('tbody').find('tr').length - 1;//去掉表头行
        if ((index == 0 && up) || (index == total && !up)) return false;
        var ttr = tr[up ? 'prev' : 'next']();
        up ? ttr.before(tr) : tr.before(ttr);
    }
	/*加载完成后回调函数*/
	function loadsucc(data){
		//alert(data);		
		$("#right").empty();
		var $table = $("#tbl");
		$table.find("tbody").empty();
		for(var i=0;i<data.ruleList.length;i++){
			
			var leftVal = data.elementList[i].elementId;
			var rightVal = data.ruleList[i].securityRuleId;
	        var tr = "<tr><td valign='bottom'>"+data.elementList[i].elementName+"+"+data.ruleList[i].securityRuleName+"</td><td align='center' valign='bottom'>"+'<a href="javascript:;" class="operate-icon icon-up" title="上升" onclick="moveTR(this,true)"></a><a href="javascript:;" class="operate-icon icon-down" title="下降" onclick="moveTR(this)"></a><a class="operate-icon icon-close" href="javascript:;" title="删除" onclick="deleteGroupStrategy(this)" val="'+leftVal+'|'+rightVal+'"></a>'+"</td></tr>";
	        $table.append(tr);
		}
		
	}
	/*修改模板*/
	function editHandler(temId){
		loadGroup (temId);
		  $('#parentWin').window({    
			    width:700,    
			    height:400,
			    title:'修改模板',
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
        			url:"${pageContext.request.contextPath}/math/elementSearchDetails/ajaxList.do",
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
		  //$('.f_right').empty();
	      $('#parent_submit_mode').val("update");
		  var url= "${pageContext.request.contextPath}/math/template/getTemplateByPrimaryKey.do?templateId="+temId;
		  // 设置加载完成后回调  
          $('#parentForm').form({onLoadSuccess:loadsucc});
		  $('#parentForm').form('load',url);
		  $('#temp').validatebox('disable');
		  //$("#parentWin").css("visibility","visible");  
		  $('#parentWin').show();
	      $('#parentWin').window('open');
	      $('#parentWin').window('center');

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
	
	/*提交表单*/
	function submitForm(){
			var list2 = (getvalue(document.parentForm.list2));
			
			 $('#configGroupIds').val(list2);
		//var elementIds = eleIds.join(",");
 		//var securityRuleIds = secIds.join(",");
 		var leftArr = [];
 		var rightArr = [];
 		$("#tbl").find("a.icon-close").each(function(){
 			var tmpArr = $(this).attr("val").split("|");
 			leftArr.push(tmpArr[0]);
 			rightArr.push(tmpArr[1]);
 		});
 		var elementIds = leftArr.join(",");
 		var securityRuleIds = rightArr.join(",");
        var parent_submit_mode=$('#parent_submit_mode').val();
        var url="";
        if("add"==parent_submit_mode){
            url="${pageContext.request.contextPath}/math/template/addTemplate.do?";
        }
        if("update"==parent_submit_mode){
        	url="${pageContext.request.contextPath}/math/template/updateTemplate.do?"; 
        }
        $('#parentForm').form('submit', {    
        	url:url, 
 			onSubmit: function(param){
        		  param.elementIds = elementIds;    
				  param.securityRuleIds = securityRuleIds;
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

	
	/*添加到组合策略*/
	 var index = 0;
	 var eleIds = [];
	 var secIds = [];
	 function addGroupStrategy() {
	 
		var retrue=false;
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
	    if(leftArr.length == 1 && rightArr.length == 1){
	    	
		    var $table = $("#tbl");
		    $table.find("tr").each(function(i){
				if($(this).find("td").eq(0).text().indexOf(leftText+"+")==0){
					$.messager.alert('提示信息', '不能重复添加', 'warning');
					retrue=true;
					return false;
				}
			});
		    if(!retrue){
		   		eleIds[index] = $("#left").val().join("");
				secIds[index] = $("#right").val().join("");
		        var tr = '<tr><td valign="bottom">'+leftText+'+'+rightText+'</td><td align="center" valign="bottom">'+'<a href="javascript:;" class="operate-icon icon-up" title="上升" onclick="moveTR(this,true)"></a><a href="javascript:;" class="operate-icon icon-down" title="下降" onclick="moveTR(this)"></a><a class="operate-icon icon-close" href="javascript:;" onclick="deleteGroupStrategy(this)" val="'+$("#left").val().join("")+"|"+$("#right").val().join("")+'"></a>'+'</td></tr>';
		        $table.append(tr);
		        index =index+1;
		    }
	    }else{
	    	$.messager.alert('提示信息', '敏感信息和算法只能一一对应!', 'warning');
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
			
			$("#right").empty();
			var $table = $("#tbl");
			$table.find("tbody").empty();
			$('#parent_submit_mode').val("add");
		}else if("update"==parent_submit_mode){
		  var tId = $('#temId').val();
		  var url= "${pageContext.request.contextPath}/math/template/getTemplateByPrimaryKey.do?templateId="+tId;
		  $('#parent_submit_mode').val("update");
		  
		  // 设置加载完成后回调  
	      $('#parentForm').form({onLoadSuccess:loadsucc});
		  $('#parentForm').form('load',url);
		}
		
	}
	
	/*添加操作图标*/
	function operate(value, row, index) {  
		
	    return '<a href="javascript:void(0)" title="修改" onclick="editHandler(\''+row.templateId+'\')" class="operate-icon icon-edit"></a><a href="javascript:void(0)"  title="删除" onclick="deleteSingleHandler(\''+row.templateId+'\')" class="operate-icon icon-cancel"></a>';  
	}

	function property(value, row, index){
		if(value=='1'){
			return "内置";
		}else{
			return "自定义";
		}
	}
	/*查询*/
	function qq(value){ 
		var templateName = value;
		var t=encodeURI(templateName);//中文会导致乱码，可以在请求前，对这个值进行转化
        $('#dg').datagrid({ url:'${pageContext.request.contextPath}/math/template/getTemplatePage.do?templateName='+t});
    }  
    //180129 qsf copy
    function copyHandler(){
        var ids = [];
		var rows = $('#dg').datagrid('getSelections');
		for(var i=0; i<rows.length; i++){
				ids.push(rows[i].templateId);
			}// alert(ids.join(''));
           if(rows.length==1){
			//alert(ids);
              $('#copyTemplate').window({    
				    width:300,    
				    height:150,
				    left:460,
				    top:150,
				    title:'复制名称',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    collapsible:false  
			});
           }else{
                 $.messager.alert('提示', '请选择一条记录!', 'info');
           }
	    }
	    function copySave(){
	    	var id= $('#dg').datagrid('getSelections');
	    	var name=$('#copyName').val();
	    	var ids=id[0].templateId;
	    	String.prototype.trim=function(){return this.replace(/(^\s*)|(\s*$)/g,'');}
	        if(name.trim().length==0){$.messager.alert('提示', '名称不能为空', 'error');return;}
	        $('#copyName').val('');   
	        $('#copyTemplate').window('close');
	        var url='${pageContext.request.contextPath}/math/template/copyTemplate.do?templateId='+ids+'&copyName='+encodeURI(encodeURI(name));
	        $.post(url,function(data){
	             	$('#dg').datagrid('reload');
	   			if(data.success){
	   				$.messager.alert('提示', data.message, 'info');
	   			}else{
	   		    	$.messager.alert('提示', data.message, 'error');
	   			}
	   		},'json'); 
	    }
	   //180508 导出excel   1,第一行：模板名称，模板id2,第二行：开始，敏感信息，算法信息
		function exportHandler(){
	    var ids = [];
		var rows = $('#dg').datagrid('getSelections');
		for(var i=0; i<rows.length; i++){
				ids.push(rows[i].templateId);
			}
           if(rows.length>=1){
			//alert(ids);
			var url="${pageContext.request.contextPath}/math/template/exportExcel.do?modeId="+ids;
			window.location.href = url;
           }else{
                 $.messager.alert('提示', '请至少选择一条记录!', 'info');
           }
		}
		function importHandler(){
			$('#importDesWin').window({    
			    width:400,    
			    height:200,
			    title:'导入模板信息',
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
//	            url:"${pageContext.request.contextPath}/task/task/uploadFile.do?_t="+new Date().getTime(), 
	            url:"${pageContext.request.contextPath}/math/template/uploadFile.do?_t="+new Date().getTime(), 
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
	function reload(){
		$('#dg').datagrid('reload');
		
	}
	
	
	
	function loadGroup (templateId){
	    $('#configTemplateGroupList').empty();
	    $('#unConfigTemplateGroupList').empty();
	 //   $('#unauthorizedTargetName').empty();
	 //   $('#authorizedTargetName').empty();
	 //   $('textarea[name="message"]').val('');
		$.ajax({
			type:'get',
			data:{templateId:templateId},
			dataType:'json',
			url:'${pageContext.request.contextPath}/plugin/ElementSearch/getElementGroupNameByTemplateId.do',
			success: function(data){
				$('textarea[name="message"]').val(data.getDescrption);
				
					var configGroupList = data.configTemplateGroupList;	
				$(configGroupList).each(function(){
					$('#configTemplateGroupList').append('<option value="'+this.code+'">'+this.value+'</option>');
				});
			
					var unConfigGroupList = data.unConfigTemplateGroupList;
				$(unConfigGroupList).each(function(id,name){
					//debugger;
					$('#unConfigTemplateGroupList').append('<option value="'+this.code+'">'+this.value+'</option>');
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
	
</script>
</head>
<body class="easyui-layout">
		
		<div class="tmcpCenter checkAllBlock" data-options="region:'center',">
			<div id="tb" style="padding:5px;height:auto">
				<div style="margin-bottom:5px">
					<a href="#" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addHandler()">新增</a>
					<a href="#" class="easyui-linkbutton" iconCls="icon-cancel" plain="true" onclick="deleteHandler()">删除</a>
					<a href="#" class="easyui-linkbutton" iconCls="icon-split" plain="true" onclick="copyHandler()">复制</a>
					<a href="#" class="easyui-linkbutton" iconCls="icon-enter"  plain="true" onclick="importHandler()">导入</a>					
				    <a href="#" class="easyui-linkbutton" iconCls="icon-out" plain="true" onclick="exportHandler()">导出</a>
				    <a href="#" class="easyui-linkbutton" iconCls="icon-reload" plain="true" onclick="reload()">刷新</a>
				</div>
				<div class="searchBoxW">
					<input id="searchId" class="easyui-searchbox" validType='equals' data-options="searcher:qq" >
				</div>
			</div>
			<div id="dg"  style="height: 100%; width: 100%;"
				data-options="
					rownumbers:true,
				 	autoRowHeight:false,
					pagination:true,
					pageSize:10"></div>
					
			<div id="parentWin" class="tmcpLayout" style="display:none;">
					<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded" name="parentForm">
					    <input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="visibility: hidden;"/>   
					    <input class="easyui-validatebox" id="temId" type="text" name="templateId" data-options="required:false" style="visibility: hidden;"/>
					    
					    
					    <input class="easyui-validatebox" id="configGroupIds" type="text" name="configGroupIds" data-options="required:false" style="visibility: hidden;"/>
					    
					       
					    <div class="temname">
					        <span for="templatename">模板名称:</span>   
					        <input id="temp" class="easyui-validatebox" type="text" name="templateName" data-options="required:true,validType:['name','maxLength']" />   
					    	<b class="inputRequired" style="margin-left:4px;">*</b>
					    </div>
					    <div>
					    	<table border="0px" width="500">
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
													<p style="float:right;" onclick="change()" ><label style="width:auto!important;" for="selectId"><input type="checkbox" name="" id="selectId"/>显示全部</label></p>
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
					    
					    <!-- 敏感信息组合 ----start -->
					    
					    	<div class="mlutip">
								<table border="0" >
									<tr>
									<th>未配置的敏感信息组合</th>
									<th></th>
									<th>已配置的敏感信息组合</th>
									</tr>
									<tr>
										<td style="width: 150px">
											<select style="width: 140px" id="unConfigTemplateGroupList" class="choseSelect" multiple="multiple"  size="5" name="list1" ondblclick="moveOption(document.parentForm.list1, document.parentForm.list2,'city1')">
											</select>
										</td>
										<td  style="width: 20px" >
											<input style="width: 20px" class="removeBtnLeft"  type="button" value=" " onclick="moveOption(document.parentForm.list1, document.parentForm.list2,'city1')" name="B1"><br>
											<input style="width: 20px" class="removeBtnRight"  type="button" value="" onclick="moveOption(document.parentForm.list2, document.parentForm.list1,'city1')" name="B2">
										</td>
										<td style="width: 150px">
											<select style="width: 140px" id="configTemplateGroupList" class="choseSelect" multiple="multiple"  size="5" name="list2" ondblclick="moveOption(document.parentForm.list2, document.parentForm.list1,'city1')">
											</select>
											<input type="hidden" name="city1" id="city1" value=""> 
										</td>
									</tr>
								</table>
							  </div>
					    
					     <!-- 敏感信息组合 ----end -->
					    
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
		</div>
		<!--copyTemplate-->
		<div id="copyTemplate" style="display:none" align="center" ><br>
		             复制名称:&nbsp;<input id="copyName" type="text" style="border:1px solid #dadada;width:160px;height:30px;">	
			<button href="javascript:void(0)" style="margin-top:20px;" class="easyui-linkbutton" onclick="copySave()">确认</button>	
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