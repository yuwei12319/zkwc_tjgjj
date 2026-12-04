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
	
	<title>新增手工扫描</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script>
	$.ajaxSettings.async = false;//设置为同步
	var scanResultsdata = [];
	var MEDIA_TYPE_ARR =[];
	var dataSourcetype = "";
	var flag = false;
		//初始
		$(function(){
			$("body").on("dblclick","li.ot",function(){
				var otValArr = $(this).attr("ot").split("-");
				var owner = otValArr[0];
				var tableName = otValArr[1];
				var dsType = $("#datasourceIdAndName").find("option:selected").attr("type");
				var dataSourceId = $("#datasourceIdAndName").val();
				var html = "";
				$.ajax({
					type:"post",
					url:"${pageContext.request.contextPath}/cong/manual/queryAllColumns.do", 
					data:{dataSourceId:dataSourceId,userName:owner,tablesNames:tableName,dataSourcetype:dsType},
					async: false,
					dataType:"json",
					success:function(dataSource){
						var dsType = $("#datasourceIdAndName option:selected").attr("type");//数据源类型
						$.each(dataSource,function(){
							var tmpColumnName = this;
							html  = html + tmpColumnName;
							$(scanResultsdata).each(function(){
								var singleArr = this.split("&");
								if(dsType=='FILE'){
									var scanTaskId = "${scanTaskId}";
					            	//修改时调用
					            	if(scanTaskId!=null&&scanTaskId!=""){
						            	if(flag==true){
						            		var tab = singleArr[0]+singleArr[1];
	      						            if(otValArr[0]==singleArr[0] && otValArr[1]==tab){				
	      										if(tmpColumnName==singleArr[2]){
	      											html +=  "   <>   " + singleArr[4];
	      										}
	      									}
						            	}else{
						            		if(otValArr[0]==singleArr[0] && otValArr[1]==singleArr[1]){				
												if(tmpColumnName==singleArr[2]){
													html = html + "   <>   " + singleArr[4];
												}
						            		}
						            	}
					            	}else{//添加时调用
						            	var tab = singleArr[0]+singleArr[1];
					            		if(otValArr[0]==singleArr[0] && otValArr[1]==tab){				
											if(tmpColumnName==singleArr[2]){
												html = html + "   <>   " + singleArr[4];
											}
										}
						            }
								}else if(dsType=='DB'){
									if(otValArr[0]==singleArr[0] && otValArr[1]==singleArr[1]){				
										if(tmpColumnName==singleArr[2]){
											html = html + "   <>   " + singleArr[4];
										}
				            		}
								}
							
								
							});							
							html  = html +"<br/>";
						});
						
						}
				});
				$("#ownerShow").text(owner);
				$("#tabNameShow").text(tableName);		
				$("#columnsShow").html(html);
				//alert(JSON.stringify(scanResultsdata));
				$('#liDetail').window({    
				    width:450,
				    height:400,    
				    title:'列详情',
				    inline:true,
				    modal:true,
				    maximizable:false,
				    minimizable:false,
				    collapsible:false
				});
				$("#liDetail").css("visibility","visible");
			});
			//源
			$.ajax({
		               	type: "get",
						url:'${pageContext.request.contextPath}/cong/manual/querydataBaseUserName.do',  
		               	data: {},
		               	dataType:"json",
		               	success: function(datasource){
							
							var html='<option value="">--请选择--</option>';
							for(var i=0;i<datasource.length;i++){
								html+=  '<option type='+datasource[i].MEDIA_TYPE+' value="'+datasource[i].SOURCE_TARGET_ID+'">'+datasource[i].NAME+'</option>' ;
								MEDIA_TYPE_ARR.push(datasource[i].MEDIA_TYPE+"&"+datasource[i].SOURCE_TARGET_ID);
							}
							$("#datasourceIdAndName").append(html);
							selectDs();
					    }
		          });
			
			$("body").on("click","a.closeBtn",function(event) {
				var liObj = $(this).closest("li");
				$(this).closest("li").remove();
				var idInfo = $(liObj).attr("ot").split("-");
				var _index = parseInt(idInfo[1].lastIndexOf("\\"))+1;
				if(_index==0){
					_index = parseInt(idInfo[1].lastIndexOf("/"))+1;
				}
				var tabName = idInfo[1].substr(_index);
				var tmpArr = [];
				$.each(scanResultsdata,function(index,item){  
		            // index是索引值（即下标）   item是每次遍历得到的值；
		            var tmp = item.split("&");
		           // alert(tmp[0]+"|"+idInfo[0]+"   "+tmp[1]+"|"+tabName);
		            if(!(tmp[0]==idInfo[0] && tmp[1]==tabName)){
		            	tmpArr.push(item);
		            }
		     	});
				scanResultsdata=tmpArr;
			});
		
		});
		
		//联动查询出数据库用户
		function queryUsersName(){//对应数据源的onchange事件
			checkTaskName();
			var dsHiddenVal = $("#dsHidden").val();
			if(dsHiddenVal.length==0 || $("li.ot").length==0){
				doChange(true);				
			}else{
				$.messager.confirm('提示',"确定切换数据源吗?如切换则清空已配置的数据。",function(flag){
					if(flag){//如果选择不变更，则置回之前的选择						
						doChange(true);	
					}else{
						$("#datasourceIdAndName").val($("#dsHidden").val());
						return;
					}
				});
			}
		}
		
		function doChange(clearDataFlag){//入参，如果是true，则清数据，反之不清理 ，该方法在数据源onchange以及修改回显的时候调用
			var dataSourceId = $("#datasourceIdAndName").val();
			$("#dsHidden").val(dataSourceId);
			var dsType = $("#datasourceIdAndName").find("option:selected").attr("type");
			if(dsType=='DB'){
				$("#dbonly").show();
			}else{
				$("#dbonly").hide();
			}
			$.each(MEDIA_TYPE_ARR,function(i,madiaType){
				var tmp = madiaType.split("&");
				if(tmp[1]==dataSourceId){
					dataSourcetype=tmp[0];
					//return;
				}
			});
			if(clearDataFlag){
				$("ul.checkListBox").empty();
				scanResultsdata = [];
			}			
			if('DB'==dataSourcetype){
				$("#fileOrTableName").text('表');
				$("#userNames").empty();
				$("#queryAllTablesNames").empty(); 
				$("#listColumns").empty();
				
			$.ajax({
				type:"post",
				url:"${pageContext.request.contextPath}/cong/manual/getScanedUsers.do", 
				data: {dataSourceId:dataSourceId,dataSourcetype:dataSourcetype},
		        async: false,
				dataType:"json",
		        success:function(datasource){
							var html='<option value="">--请选择--</option>';
							$(datasource).each(function(i,obj){
		
								html+='<option value="'+i+'">'+obj+'</option>';
							});
							$("#userNames").append(html);
		        }
			});
			}else if('FILE'==dataSourcetype || 'SFTP'==dataSourcetype){
				$("#userNames").empty();
			    $("#queryAllTablesNames").empty(); 
			    $("#listColumns").empty();
				//$("#dataBaseUserDiv").attr("style", "display:block;");
				$("#fileOrTableName").text('文件');
				$.ajax({
				type:"post",
				url:"${pageContext.request.contextPath}/cong/manual/getFileName.do", 
				data: {dataSourceId:dataSourceId,dataSourcetype:dataSourcetype},
		        async: false,
				dataType:"json",
		        success:function(datasource){
					if(datasource==""||datasource==null){
						$.messager.alert('提示','源下无数据','info');
						return;
					}
					//alert(datasource);
					var html="";
					$(datasource).each(function(i,obj){
						
						html+='<option value="'+i+'" title="'+obj+'">'+obj+'</option>';
					});
					$("#queryAllTablesNames").append(html);
					//4-11 add search START
					//ie8浏览器处理方法
					$("#filterNameW").keyup(function(){
						if($.trim($("#filterNameW").val()).length == 0){
							if(isIE()){         
								$("#queryAllTablesNames").empty();
								$("#queryAllTablesNames").append(html);
						   }else{
								$("table #queryAllTablesNames option").show();
							}
						}else{
							if(isIE()){
								var $not=$("#queryAllTablesNames option").filter(":contains('"+($(this).val())+"')");
								 if($("#queryAllTablesNames").find('span').length>0){
	                                  $("#queryAllTablesNames span option").unwrap("<span></span>");
	                            }
	                            $("#queryAllTablesNames option").not($not).wrap("<span style='display:none'></span>");					
						   }else{
							//父级选中默认选项操作
						      $("table #queryAllTablesNames option").hide().filter(":contains('"+($(this).val())+"')").show();
						   }
						}
					}).keyup();
					function isIE(){ //ie?  
					    if (!!window.ActiveXObject || "ActiveXObject" in window)  
					        return true;  
					    else  
					        return false;  
					}	
					//4-11 add search END
		        }
			});
			}else{
				//有新的源继续添加
			}
		}

//联动查询表名称
	function queryAllTablesNames2(){
		var dataSourceId = $("#datasourceIdAndName").val();
		var dataSourceName = $("#datasourceIdAndName  option:selected").text();
		var  userName = $("#userNames option:selected").text()
		$("#queryAllTablesNames").empty(); 
		$("#listColumns").empty();
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/cong/manual/queryAllTablesNames.do", 
			data:{dataSourceId:dataSourceId,dataSourceName:dataSourceName,userName:userName,dataSourcetype:dataSourcetype},
			async: false,
			dataType:"json",
			success:function(dataSource){
				var html="";
				$(dataSource).each(function(i,obj){
					html+='<option value="'+i+'" title="'+obj+'">'+obj+'</option>';
							});
				
				$("#queryAllTablesNames").append(html);
				//4-11 add search START
				//ie8浏览器处理方法
				$("#filterNameW").keyup(function(){
					if($.trim($("#filterNameW").val()).length == 0){
						if(isIE()){         
							$("#queryAllTablesNames").empty();
							$("#queryAllTablesNames").append(html);
					   }else{
							$("table #queryAllTablesNames option").show();
						}
					}else{
						if(isIE()){
							var $not=$("#queryAllTablesNames option").filter(":contains('"+($(this).val())+"')");
							 if($("#queryAllTablesNames").find('span').length>0){
                                  $("#queryAllTablesNames span option").unwrap("<span></span>");
                            }
                            $("#queryAllTablesNames option").not($not).wrap("<span style='display:none'></span>");
				
					   }else{
						//父级选中默认选项操作
					      $("table #queryAllTablesNames option").hide().filter(":contains('"+($(this).val())+"')").show();
					   }
					}
				}).keyup();
				function isIE(){ //ie?  
				    if (!!window.ActiveXObject || "ActiveXObject" in window)  
				        return true;  
				    else  
				        return false;  
				}	
				//4-11 add search END
			}
		});
	}
//通过源Id,用户,表名获取列名,对应出的模板及算法
	
	function queryAllColumns(){
	//alert(123);
		var dataSourceId = $("#datasourceIdAndName").val();
		var tablesNames = $("#queryAllTablesNames  option:selected").text();
		var  userName = $("#userNames option:selected").text()
		$("#listColumns").empty();
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/cong/manual/queryAllColumns.do", 
			data:{dataSourceId:dataSourceId,userName:userName,tablesNames:tablesNames,dataSourcetype:dataSourcetype},
			async: false,
			dataType:"json",
			success:function(dataSource){
				
				var html="";
				$(dataSource).each(function(i,obj){
					//tableColumns.push(obj);
					var r = '<li><input type="checkbox"><span class="listName">'+obj+'</span><select name="securityRulesNamesAndId" id="securityRulesNamesAndId" class="easyui-combobox" ></select></li>';
					html+=r;		});
				$("#listColumns").append(html);
				var scanTaskTemplateId =  $("#scanTaskTemplate").val();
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
					//其它select标签中不要用name="securityRulesNamesAndId"
					$('select[name="securityRulesNamesAndId"]').append(html); 
						
					}
				});
			}
		});
		//alert(tableColumns);	
	}
//保存任务
	function saveScanTask(){
		var desc=$("#description").val();
		if("OLD"==desc){
			$.messager.alert('失败',"该配置为老系统迁移配置,无法修改!", 'error');
			return false;
		}
		//获得用户配置的字段名称，选中的算法id，表名，用户一并传到后台
		var cc = $('input[name="scanTaskName"]').val();
		var t = /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(cc);
		//alert(t);
		if(cc.length>30||!t){
			$.extend($.fn.validatebox.defaults.rules, {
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
			$('input[name="scanTaskName"]').focus();
			return;
		}
		var aa = $('textarea[name="description"]').val();
		//alert(aa.length);
		if(aa.length>100){
			$('textarea[name="description"]').validatebox({
				required:false,
				validType: ['length[1,100]']
			});
			$('textarea[name="description"]').focus();
			return;
		}
		if($("#scanTaskName").val()==null||$("#scanTaskName").val()==""){
			alert("请输入配置名称");
			$("#scanTaskName").focus();
			return;
		}
		if($("#scanTaskTemplate").val()==null||$("#scanTaskTemplate").val()==""){
			alert("请选择模板");
			return;
		}
		if($("#datasourceIdAndName").val()==null||$("#datasourceIdAndName").val()==""){
			alert("请选择数据源");
			return;
		}
		//alert(scanResultsdata);
		if(scanResultsdata==null||scanResultsdata==""){
			
			alert("请勾选要扫描的字段");
			return;
		}
		
		var scanTaskId = "${scanTaskId}";
		var url="";
		if(scanTaskId!=null&&scanTaskId!=""){
			url="${pageContext.request.contextPath}/cong/manual/updateTaskAndGoToConfig.do";
			$("#scanTaskId").val(scanTaskId);
		}else{
			url="${pageContext.request.contextPath}/cong/manual/saveTaskAndGoToConfig.do";
		}
		
		$("#scanResultsdata").val(scanResultsdata);
		$("#scanTaskName,#scanTaskTemplate,#datasourceIdAndName").removeProp("disabled");
		//$("#taskInfo").attr("action", url).submit();
	    $('#taskInfo').form('submit', {    
			    url:url,    
			    onSubmit: function(){
						return true;	     
			    },    
			    success:function(data){  
						        var json = $.parseJSON(data);
	                            if(json.success){ 
										 parent.$('#dg').datagrid('reload');
										  parent.$('#addManualScan').window('close');
										  parent.$.messager.alert('成功', json.message, 'info');
										
								}
								else{
								     $.messager.alert('失败', json.message, 'error');
								}    
			    }    
			});  
		
	}	

	function clearBackGround(){
			$("#userNames").empty();
			$("#queryAllTablesNames").empty(); 
			$("#listColumns").empty();
			$(".checkListBox").empty();
			scanResultsdata=[];
			
	}
	
	function templateChange(){
		if($("li.ot").length==0){
			queryElementIdAndName();
		}else{
			$.messager.confirm('提示',"确定切换模板吗?如切换则清空已配置的数据。",function(flag){
				if(flag){//如果选择不变更，则置回之前的选择	
					$("ul.checkListBox").empty();
					scanResultsdata = [];
					queryElementIdAndName(true);	
				}else{
					$("#scanTaskTemplate").val($("#templateHidden").val());
					return;
				}
			});
		}
	}
	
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
	function queryColumnNameByGivien(userName,tablesNames){
		var dataSourceId = $("#datasourceIdAndName").val();
		//var tablesNames = $("#queryAllTablesNames  option:selected").text();
		//var  userName = $("#userNames option:selected").text();
		tableColumns = [];
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/cong/manual/queryAllColumns.do", 
			data:{dataSourceId:dataSourceId,userName:userName,tablesNames:tablesNames},
			async: false,
			dataType:"json",
			success:function(dataSource){
				$.each(dataSource,function(){
					tableColumns.push(this);
				});
				
				}
		});
	}
	
</script>
</head>
<body>
		<!-- 新增手工扫描 -->
		<div id="addScan" class="tmcpLayout">
		<!-- target="_parent" -->
			<form id="taskInfo" name="taskInfo" method="post"   enctype="application/x-www-form-urlencoded; charset=utf-8">
			<!-- 用于存放表单提交的数据 -->
				<input id ="scanResultsdata" type="text" style="display:none" name ="scanResultsdata">
				<input id ="scanTaskId" type="text" style="display:none" name ="scanTaskId">
				<div class="parametersSet clearfix">
				    <dl class="clearfix parameterDl">
				    	<dt>配置名称:</dt>
				    	<dd>
				    	<!-- onblur="checkTaskName()" -->
			    			<input id ="scanTaskName" type="text" name="scanTaskName" 
			    				class="easyui-validatebox validatebox-text validatebox-invalid" data-options="required:true,validType:['length[2,30]','name']">
			    			<span class="inputRequired">*</span>
			    		</dd>
				    </dl>
				   	 <dl class="clearfix parameterDl">
				    	<dt>模板:</dt>
				    	<dd>
				    		<select id ="scanTaskTemplate" name="templateId" onChange="templateChange()"
				    		    class="textbox-text validatebox-text">
				    		<option value="">--请选择--</option>
				    		<c:forEach items="${modellist}" var ="node">
				    			<option value="${node.templateID}">${node.templateName}</option>
				    		
				    		</c:forEach>
				    		 
				    		</select>
			    			<input type="hidden" id="templateHidden" />
			    		</dd>
				    </dl>
				 </div>   
				 <div class="parametersSet clearfix">
			    	 <dl class="clearfix parameterDl">
				    	<dt>数据源:</dt>
				    	<dd>
			    			<select  id="datasourceIdAndName" name="sourceTargetId" onChange="queryUsersName()"
			    			    class="textbox-text validatebox-text">
			    				
			    			</select>
			    			<input type="hidden" style="border: 1px solid #red;" id="dsHidden" value="" />
			    		</dd>
				    </dl>
				  
				     <dl class="clearfix parameterDl" id="dbonly">
			    		<dt>用户:</dt>
			    		<dd>
			    			<select  id="userNames" name="userNames" onChange="queryAllTablesNames2()" 
			    			    class="textbox-text validatebox-text">
			    				
			    			</select>
			    		</dd>
			    	</dl>
			    	
		    	</div>		    
		    	<!--  
			    <div class="clearfix" style="float:left;width: 90%">
				    <dl class="clearfix">
				    	<dt>&nbsp;</dt>
				    	<dd>
			    			<span class="marginRight">
			    				<input class="easyui-validatebox" type="radio" name="scanWay" value="1" id="yes" checked="checked">
			    				<label for="yes">全量</label>
			    			</span>
			    			<span class="marginRight">
			    				<input class="easyui-validatebox" type="radio" name="scanWay" value="2" id="no">
			    				<label for="no">增量</label>
			    			</span>
			    		</dd>
				    </dl>
			  	</div>
			  	-->
			  	<div class="clearfix">
				    <dl class="clearfix">
				    	<dt class="marginTop">&nbsp;</dt>
				    	<dd style="width:548px">
								<table id ="234" style="width: 100%;border: 0px;" >
									<tr><th width="30" align="left" style="position:relative;"><div id="fileOrTableName"></div><div style="position:absolute;right:52px;top:2px;"><input id="filterNameW" type="text" placeholder="请输入查询内容"/></div></th><th align="left">列</th></tr>
									<tr>
										<td>
											<select class="choseSelect"  multiple size="5" id="queryAllTablesNames" name="queryAllTablesNames"  onChange="queryAllColumns()" style="width:240px;margin-right:10px;">
												
											</select>
										</td>
										<td style="border:1px solid #dadada; height: 139px;">
											<ul id="listColumns" style="height: 139px; overflow:scroll" ></ul>
										</td>
									</tr>
									<tr>
										<td colspan=2>
											<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonWidth" >添加</button>
										</td>
									</tr>
									<tr>
										<td colspan=2>
											<ul class="checkListBox"></ul>
										</td>
										<script type="text/javascript">	
											var tableNameArr = [];
											$(".linkbuttonWidth").click(function(event) {
												
											    //var temp = scanResultsdata.splice(0);
											    var temp = new Array(); 
											    for(var i=0;i<scanResultsdata.length;i++){
											    	temp.push(scanResultsdata[i]);
											    }
												var tFlag = $("#scanTaskTemplate").val();
												if(tFlag==null||tFlag==""){
													alert("请选择模板。");
													return false;
												}
												if($('#queryAllTablesNames option:selected').length==0){
													alert("请选择表。");
													return false;
												}
												if($("#listColumns").find(":checkbox:checked").length==0){
													alert("请选择表或者请勾选字段。");
													return false;
												}
												
												var owner = "";
												var tabName = "";												
												var dsType = $("#datasourceIdAndName option:selected").attr("type");//数据源类型
												var owenr_tableName = "";
												if(dsType=='DB'){
													owner = $("#userNames").find("option:selected").text();
													tabName = $("#queryAllTablesNames").find("option:selected").text();
													var owenr_tableName = owner+"-"+tabName;
												}else if(dsType=='FILE'){
													var tmpTableName = $("#queryAllTablesNames").find("option:selected").text();
													var _index = parseInt(tmpTableName.lastIndexOf("\\"))+1;
													if(_index==0){
														_index = parseInt(tmpTableName.lastIndexOf("/"))+1;
													}
													owner =  tmpTableName.substr(0,_index);												
													tabName = tmpTableName.substr(_index);
													var owenr_tableName = owner+"-"+owner+tabName;
												}else if(dsType=='SFTP'){
													var tmpTableName = $("#queryAllTablesNames").find("option:selected").text();
													var _index = parseInt(tmpTableName.lastIndexOf("\\"))+1;
													if(_index==0){
														_index = parseInt(tmpTableName.lastIndexOf("/"))+1;
													}
													owner =  tmpTableName.substr(0,_index);												
													tabName = tmpTableName.substr(_index);
													var owenr_tableName = owner+"-"+owner+tabName;
												}
												var scanResult ="";
												
												//var owenr_tableName = owner+"-"+tabName;
												$("#listColumns").find("input:checked").each(function() {
													var columnName = $(this).next().text();
													var element = $(this).siblings().find("option:selected");
													var elementId = element.val();
													var elementName = element.text();
													scanResult = owner+"&"+tabName+"&"+columnName+"&"+elementId+"&"+elementName;
													//判断如果用户和表名相同则需要删除掉数组中有的重新添加
													//加代码				
													$("li.ot").each(function(){
														if($(this).attr("ot")==owenr_tableName){
															$(this).remove();
															var tmpArr = [];
															var index = 0;
															$.each(scanResultsdata,function(index,item){
													            // index是索引值（即下标）   item是每次遍历得到的值；
													            var tmp = item.split("&");
													            if (dsType=='FILE'){
													            	var scanTaskId = "${scanTaskId}";
													            	//修改时调用
													            	if(scanTaskId!=null&&scanTaskId!=""){
													            		var tt = owner+tabName;
														            	/*if(flag == true){
																			tt = tabName;
														            	}*/
																		if(!(tmp[0]==owner && (tmp[1]==tt || tmp[1]==tabName))){
																			tmpArr.push(item);
														            	}
													            	}else{//添加时调用
													            	//	alert(tmp[0]+":"+owner+"    "+tmp[1]+":"+tabName)
																		if(!(tmp[0]==owner && tmp[1]==tabName)){
																			tmpArr.push(item);
														            	}
													            	}
														        }else{
														        	if(!(tmp[0]==owner && tmp[1]==tabName)){
																		tmpArr.push(item);
													            	}
															    }
													            
													     	});
															scanResultsdata=tmpArr;
														}
													});
													scanResultsdata.push(scanResult);
												});
												//
												if(owner!==""&tabName!==""){
													$(".checkListBox").append("<li class='ot' ot='"+owenr_tableName+"'><span class='frontVal'>"+owner+"</span>"
														+"<span>+</span>"+
														"<span class='backVal' name='"+tabName+"'>"+tabName+"</span><a href='javascript:void(0);' class='closeBtn operate-icon icon-close'></a></li>");
													$(".choseSelect option:selected").attr("selected",false);
	
												}
												flag = true;
												return false;
											});

										</script>
									</tr>
								</table>
							
				    	</dd>
				    </dl>
				</div>
				<div class="clearfix">
				    <dl class="clearfix">
				    	<dt>描述:</dt>
				    	<dd><textarea name="description" id="description" style="width:548px;"></textarea></dd>
				    </dl>
			     </div>
			</form>
		    <div class="submitButton">
				<button  class="easyui-linkbutton linkbuttonFront" onclick="reset()">重置</button>
				<button  class="easyui-linkbutton" onclick="saveScanTask()">确认</button>
			</div>
			</div>
			<div id="liDetail" style="visibility: hidden;">
				<div class="tmcpLayout">	    	
					用户：<span id="ownerShow"></span><br/>
					表名：<span id="tabNameShow"></span><br/>
					列：<span id="columnsShow"></span><br/>
				</div>
			</div>
	<script>
	
	//调整窗体大小，防止遮盖
		if($("#addScan").height()>$(window).height()){
			$("#addScan").css("top",10)
		}
	function selectDs(){
	var scanTaskId ="${scanTaskId}";
	
	if(scanTaskId!=null&&scanTaskId!=""){
		//$("#scanTaskName,#scanTaskTemplate,#datasourceIdAndName").prop("disabled",true);
		$("#scanTaskName,#datasourceIdAndName").prop("disabled",true);
		//确认修改 则发请求加载数据
		$.ajax({
			 	type: "get",
				url:'${pageContext.request.contextPath}/cong/manual/queryScanTaskAllInfo.do',  
		       	data: {scanTaskId:scanTaskId},
		      	dataType:"json",
		        success: function(datasource){
			        var v = datasource.scanTask.status;
			        if(v == 0){
			        	$("#scanTaskTemplate").prop("disabled",false);
			        }else{
			        	$("#scanTaskTemplate").prop("disabled",true);
			        }
		       		$("#scanTaskName").val(datasource.scanTask.scanTaskName);
		       		$("#description").val(datasource.scanTask.description);
		       		var scanTaskTemplateSeleted = datasource.scanTask.templateId;
		       		var templateOptions = $("#scanTaskTemplate option")
		       		$(templateOptions).each(function(){
		       			var b = $(this).val();
		       			if(b==scanTaskTemplateSeleted){
		       				$(this).attr("selected","selected");
		       			}
		       		});
		       		var  sourceTargetIdSeleted =datasource.scanTask.sourceTargetId;
		       		var datasourceIdAndNameSeletced = $("#datasourceIdAndName").find("option");
		       		$(datasourceIdAndNameSeletced).each(function(){
		       			
		       			var b = $(this).val();
		       			if(b==sourceTargetIdSeleted){
		       				$(this).attr("selected","selected");
		       			}
		       		});
		       		var tableOwnerSeleted="";
		       		var scanResultsList = datasource.scanResultsList;
		       		var scanResult ="";
		       		$.each(scanResultsList,function(i){
		       			//全部取出来存到input
		       			tableOwnerSeleted = this.tableOwner;
		       			var securityRuleName =  this.securityRuleName;
		       			var tableOwner =  this.tableOwner;
		       			var tableName = this.tableName;
		       			var elementId = this.elementId;
		       			var elementName =this.elementName;
		       			var columnName =  this.columnName;
		       			//alert(tableOwner+"--"+tableName);
		       			//scanResult = s+"&"+e+"&"+columnName+"&"+elementId+"&"+elementName;
		       			//alert(tableOwner+"=="+tableName);
		       			var flag = true;
		       			$.each(scanResultsdata,function(index,item){  
				            // index是索引值（即下标）   item是每次遍历得到的值；
				            var tmp = item.split("&");
				            if(tmp[0]==tableOwner && tmp[1]==tableName){				            
				            	flag = false;
				            }
				     	});
		       			//遍历拼装数组，先不填充
		       			if(flag){
		       				$(".checkListBox").append("<li class='ot' ot='"+tableOwner+"-"+tableName+"'><span class='frontVal'>"+tableOwner+"</span>"
													+"<span>+</span>"+
													"<span class='backVal'>"+tableName+"</span><a href='javascript:void(0);' class='closeBtn operate-icon icon-close'></a></li>");
		       			}
		       			scanResult= tableOwner+"&"+tableName+"&"+columnName+"&"+elementId+"&"+elementName
		       			scanResultsdata.push(scanResult);			       								
		       		});
		       		
		       		//
		       		doChange(false);//借用数据源onchange事件的处理方法
				},
		       	error:function(jqXHR, textStatus,  errorThrown){    
		           // alert(jqXHR.responseText);
		            //alert(jqXHR.status);
		           // alert(jqXHR.readyState);
		           // alert(jqXHR.statusText);
		           // alert(textStatus);
		           // alert(errorThrown);
		       	}
		     });
	}
	}
	/*核对任务名称*/
	
	function checkTaskName(){
		var taskName = $('#scanTaskName').val();
		var datasourceIdAndName = $('#datasourceIdAndName').val();
		var datasourceIdAndNameVal = $('#datasourceIdAndName').find("option:selected").text();
		//alert(datasourceIdAndName+":"+datasourceIdAndNameVal);
		var url='${pageContext.request.contextPath}/cong/manual/checkTaskName.do';
		$.ajax({
			type:'get',
			data:{taskName:taskName,sourceAndTargetId:datasourceIdAndName},
			dataType:'json',
			url:url,
			success:function(data){
				if(data.isExist=='NO'){
					return;
				}else{
					$('#scanTaskName').val("");
					$('#scanTaskName').focus();
					$.messager.alert('提示',datasourceIdAndNameVal+'数据源下已有'+taskName+'任务名称，请更换任务名称','error');
					
				}
			}
		});
	}
	/* 新增或者修改任务的重置*/
	function reset(){
		
		//debugger;
		var scanTaskId ="${scanTaskId}";
		if(scanTaskId==null||scanTaskId==''){
			//alert("1");
			$('#scanTaskName').val('');
			//$('#scanTaskTemplate').empty();
			var template = $('#scanTaskTemplate').find("option");
			$(template).each(function(){
				var t =$(this).val();
				if(t==""){
					$(this).attr("selected","selected");
				}
			});
			var datasourceIdAndNameSeletced = $("#datasourceIdAndName").find("option");
       		$(datasourceIdAndNameSeletced).each(function(){
       			var b = $(this).val();
       			if(b==""){
       				$(this).attr("selected","selected");
       			}
       		});
       		var userNamesSeletced = $("#userNames").find("option");
       		$(userNamesSeletced).each(function(){
       			var b = $(this).val();
       			if(b==""){
       				$(this).attr("selected","selected");
       			}
       		});
       		$('#queryAllTablesNames').empty();
       		$('#listColumns').empty();
       		$(".checkListBox").empty();
       		$("#description").val('');
		}else{
			scanResultsdata = [];
			$(".checkListBox").empty();
			selectDs();
		}
		
	}
	
	$.extend($.fn.validatebox.defaults.rules, {
			name: {
				validator: function(value, param){
		// /^[\u4E00-\u9FA5A-Za-z0-9_]+$/
		// /^[\u0391-\uFFE5\w]+$/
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
	//描述长度校验checkLengthTextarea
	$('textarea[name="description"]').validatebox({
		required:false,
		validType: ['length[1,100]']
	});
	</script>
	
</body>
</html>