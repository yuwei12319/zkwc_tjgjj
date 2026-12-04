<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
String database = request.getParameter("database");
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>库结构迁移</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	$.ajaxSettings.async = false;	
	var dbStructure=getmap("dbStructure");	
	$.extend($.fn.validatebox.defaults.rules, {
		filePath: {
			validator: function(value, param){
				return /\/$/.test(value);
			},	
			message: '路径格式需以/结尾'
		}
		
	});
	var index=0;
	var eleIds = [];
	var secIds = [];
	var database = '<%=database%>';
		$(function(){
			//切换类型
			function libToLibHide(){
				var optType = $("#optType").combobox('getValue');
					if(optType=='DB_TO_DB'){
						$("#inputRequiredfilePath").html("");
						$("#inputRequiredfileName").html("");
						$('#filePath').validatebox({    
					    	required: false    
						});
						$('#fileName').validatebox({    
					    	required: false    
						});
						$(".libraryToHide").hide();
						$("#sourceAndtargetTablespacetree").show();
						$("#list1AndoptKind").show();
						$("#clearYesOrNo").show();
					}else if(optType=='DB_TO_DMP'||optType=='DMP_TO_DB'){
						$("#inputRequiredfilePath").html("*");
						$("#inputRequiredfileName").html("*");
						$('#filePath').validatebox({    
					    	required: true    
						});
						$('#fileName').validatebox({    
					    	required: true    
						});
						$(".expimpdmphide").hide();
						$("#sourceAndtargetTablespacetree").hide();
						$("#list1AndoptKind").hide();
						$("#clearYesOrNo").hide();
					}else{
						$("#inputRequiredfilePath").html("*");
						$("#inputRequiredfileName").html("*");
						$('#filePath').validatebox({    
					    	required: true    
						});
						$('#fileName').validatebox({    
					    	required: true    
						});
						$(".libraryToHide").show();
						$("#sourceAndtargetTablespacetree").show();
						$("#list1AndoptKind").show();
						$("#clearYesOrNo").show();
					};
			};
			libToLibHide();
			$("#optType").combobox({
				onChange:function(){
					libToLibHide();
				}
			});
			init();
		});
		var selectedArray = parent.$('#taskList').datagrid('getSelections');
		var taskObj = selectedArray[0];
		
		function cha(a, b) {
		    var res = [];
		    for(var i = 0, len = a.length; i < len; i++){
		        if (b.indexOf(a[i]) === -1){
		            res.push(a[i]);
		        }
		    }
		    for(var j = 0, len = b.length; j < len; j++){
		        if (a.indexOf(b[j]) === -1){
		            res.push(b[j]);
		        }
		    }
		    return res;
		}

		function init(){
			$("#id").val(taskObj.id);
			// 源数据库版本
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getVer.do?taskId='+taskObj.id+'&type=srcVer&database='+database,
         		async: false,
         		dataType:"json",
         		success: function(data) {
         			if(data[0]!=null){
						$('#srcVer').combobox('select',data[0].code);//默认选中第一行
						$("#srcVer").combobox("loadData", data);
					}
           		}
           	});
			
			// 目标数据库版本
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getVer.do?taskId='+taskObj.id+'&type=tgtVer&database='+database,
         		async: false,
         		dataType:"json",
         		success: function(data) {
         			if(data[0]!=null){
						$('#tgtVer').combobox('select',data[0].code);//默认选中第一行
						$("#tgtVer").combobox("loadData", data);
					}
           		}
           	});
			
			// 类型
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getOptType.do?taskId='+taskObj.id,
         		async: false,
         		dataType:"json",
         		success: function(data) {
					if(data[0]!=null){
						$('#optType').combobox('select',data[0].code);//默认选中第一行
						$("#optType").combobox("loadData", data);
					}
           		}
           	});
			//查询
			var alreadyadd;
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getFileMes.do?taskId='+taskObj.id,
         		async: false,
         		dataType:"json",
         		success: function(data) {
         			$("#filePath").val(data.filePath);
         			$("#fileName").val(data.fileName);
         			if(data.isDelete=='Y'){
         				$("#clearYes").attr("checked",true);
         			}else{
         				$("#clearNo").attr("checked",true);
         			}
         			var optKind = data.optKind;
         			
         			
         				var array = optKind.split(",");
         				alreadyadd = array;
         				var optKindhtml ='';
         			
         				for(var i=0;i<array.length;i++){
         					
         					if(array[i]!=null&&array[i].trim().length!=0){
    							optKindhtml += '<option value=' + array[i] + '>'
    								+ dbStructure.get(array[i]) + '</option>';
         					}
    					}
         				
         			
         			$("#optKind").append(optKindhtml);
					
           		}
           	});
			
			//源表空间树形
			$('#sourceTablespacetree').tree({    
			    url:'${pageContext.request.contextPath}/task/task/getTablespaceByTaskId.do?' +
			    	'taskId='+taskObj.id+'&type=SOURCE',
			    animate:true
			});
			//目标表空间树形
			$('#targetTablespacetree').tree({    
			    url:'${pageContext.request.contextPath}/task/task/getTablespaceByTaskId.do?' +
			    	'taskId='+taskObj.id+'&type=TARGET',
			    animate:true
			});
			
			
			var unAddStr='';
			$.ajax({
				type:"POST",
		        url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=dbStructure&database='+database,
		        dataType:"json",
				success : function(data) {
		        	var data1 = new Array();
		        	for(var i=0;i<data.length;i++){
		        		for(var j=0;j<alreadyadd.length;j++){
	        			
		        			if(alreadyadd[j]==data[i].code){
		        					data1.push(data[i]);
		        			}
		        		}
		        	}
		        	var data2 = cha(data1,data);
					for(var u=0;u<data2.length;u++){
						unAddStr += '<option value=' + data2[u].code + '>'
								+ data2[u].value + '</option>';
					}
					$("#list1").append(unAddStr);
				}
			});
			//查询关系
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getSourceTableSpaceRel.do?taskId='+taskObj.id,
         		async: false,
         		dataType:"json",
         		success: function(data) {
					var tr ='';
					for(var i=0;i<data.length;i++){
						
							eleIds[index] = data[i].sourceTabspace;
							secIds[index] = data[i].targetTabspace;
						if(eleIds[index]!=null&&secIds[index]!=null&&eleIds[index].trim().length!=0&&secIds[index].trim().length!=0){
							tr+='<tr><td>'+data[i].sourceTabspace+'+'+data[i].targetTabspace+'</td><td valign="bottom" align="center">'+'<a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+data[i].sourceTabspace+"|"+data[i].targetTabspace+'"></a>'+'</td></tr>';
							//tr+='<tr><td>'+data[i].sourceTabspace+'+'+data[i].targetTabspace+'</td><td><a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)"</a></td></tr>';
						}
						index++;
					}
			        $("#tt").append(tr);	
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
	//删除表空间关系
	function delSourceTargetRelation(obj){
		var tr=obj.parentNode.parentNode;
		var tbody=tr.parentNode;
		var sourceText=$(obj).attr("val").split("|");
		for(var i=0;i<eleIds.length;i++){
			if(eleIds[i]==sourceText[0]){
				eleIds.splice(i,1);
				break;
			}
		}
		for(var i=0;i<secIds.length;i++){
			if(eleIds[i]==sourceText[1]){
				eleIds.splice(i,1);
				break;
			}
		}
		tbody.removeChild(tr);
	}
	//添加表空间关系
	function addSourceTargetRelation(){
		var retrue=false;
		var leftText = $('#sourceTablespacetree').tree('getSelected');
		var rightText = $("#targetTablespacetree").tree('getSelected');
		var $table = $("#tt");
		if(!leftText){
			$.messager.alert('提示信息', '请选择源表空间', 'warning');
			return false;
			}
		if(!rightText){
			$.messager.alert('提示信息', '请选择目标表空间', 'warning');
			return false;
		}
	    $table.find("tr").each(function(i){
			if($(this).find("td").eq(0).text()==leftText.text+"+"+rightText.text){
				$.messager.alert('提示信息', '不能重复添加', 'warning');
				retrue=true;
				return false;
			}
		});
		if(leftText.whetherRoot){
			return;
		}
		if(rightText.whetherRoot){
			return;
		}
	    if(!retrue){
		    eleIds[index] = leftText.text;
		    secIds[index] = rightText.text;
			var tr = '<tr><td>'+leftText.text+'+'+rightText.text+'</td><td valign="bottom" align="center">'+'<a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+$("#sourceTablespacetree").tree('getSelected').text+"|"+$("#targetTablespacetree").tree('getSelected').text+'"></a>'+'</td></tr>';
			$table.append(tr);
		    index =index+1;
	    }
	}
	//保存
	function submit(){
	 		$('#parentForm').form({ 
	            url:'${pageContext.request.contextPath}/task/task/modDbStructureTask.do', 
	 			onSubmit: function(param){
	 				var optType = $("#optType").combobox('getValue');
	 				if(optType=='DB_TO_DMP'||optType=='DMP_TO_DB'){
	 					var parent_submit_mode=$('#parent_submit_mode').val();
		        	    var sourceTableOwner = "";
		        	    var targetTableOwner = "";
		        	    if(eleIds.length>0){
			        	   	sourceTableOwner = eleIds.join(",");
					 		targetTableOwner = secIds.join(",");
				 		}
			        	
			        	
			        	var srcVer = $("#srcVer").combobox('getValue');

			        	if(srcVer==''){
			        		parent.$.messager.alert('失败','请添加源数据库版本!','error');
			        		return false;
			        	}
			        	var tgtVer = $("#tgtVer").combobox('getValue');
			        	if(tgtVer==''){
			        		parent.$.messager.alert('失败','请添加目标数据库版本!','error');
			        		return false;
			        	}
			//			var array = new Array(); //定义数组   
			//			$("#optKind option").each(function() { //遍历所有option  
			//				var txt = $(this).val(); //获取option值   
			//				if (txt != '') {
			//					array.push(txt); //添加到数组中  
			//				}
			//			});
			//			if(array!='99'){
			//				parent.$.messager.alert('失败','目标库结构只能包含所有对象(dmp导出导入)!','error');
			//        		return false;	
			//			}
			//			if(array.length<=0){
			//				parent.$.messager.alert('失败','目标库结构不能为空!','error');
			//        		return false;	
			//			}
						
						param.optKind = array;
						param.sourceTableOwner = sourceTableOwner;    
						param.targetTableOwner = targetTableOwner;
						var isValid = $(this).form('validate');
						if (!isValid){
							$.messager.progress('close');
						}
						return isValid;
	 				}else{
	 					var parent_submit_mode=$('#parent_submit_mode').val();
	 	        	    var sourceTableOwner;
	 	        	    var targetTableOwner;
	 		  				
	 	        	    if(eleIds.length>0){
	 		        	   	sourceTableOwner= eleIds.join(",");
	 				 		targetTableOwner = secIds.join(",");
	 			 		}
	 	        	    if(taskObj.status=='3'){
	 	        	    	parent.$.messager.alert('失败','任务状态不能编辑!','error');
	 	        	    	return false;
	 	        	    }
	 		        	if(eleIds.length=='0'){
	 						parent.$.messager.alert('失败', '请添加源,目标表空间关系!', 'error');
	 						return false;
	 		        	}
	 		        	
	 		        	var srcVer = $("#srcVer").combobox('getValue');
	 		        	if(srcVer==''){
	 		        		parent.$.messager.alert('失败','请添加源数据库版本!','error');
	 		        		return false;
	 		        	}
	 		        	var tgtVer = $("#tgtVer").combobox('getValue');
	 		        	if(tgtVer==''){
	 		        		parent.$.messager.alert('失败','请添加目标数据库版本!','error');
	 		        		return false;
	 		        	}
	 					var array = new Array(); //定义数组   
	 					$("#optKind option").each(function() { //遍历所有option  
	 						var txt = $(this).val(); //获取option值   
	 						if (txt != '') {
	 							array.push(txt); //添加到数组中  
	 						}
	 					});
	 					if(array.length<=0){
	 						parent.$.messager.alert('失败','目标库结构不能为空!','error');
	 		        		return false;	
	 					}
	 					param.optKind = array;
	 					param.sourceTableOwner = sourceTableOwner;    
	 					param.targetTableOwner = targetTableOwner;
	 					var isValid = $(this).form('validate');
	 					if (!isValid){
	 						$.messager.progress('close');
	 					}
	 					return isValid;	      
	 				}
			             
	 			}, 
					success:function(data){
				        var json = $.parseJSON(data);
			               if(json.success){ 
			            	    parent.$('#modTaskwin').window('close');
								parent.$.messager.alert('成功', json.message, 'info');
								parent.$('#taskList').datagrid('reload');
						}
						else{
						     $.messager.alert('失败', json.message, 'error');
						}
					}    
		 });
	 	$('#parentForm').submit();
	}
	
	//重置	
	function reset(){
		$("#list1").empty();
		$("#tt").empty();
		$("#optKind").empty();
		init();
	}
	</script>
</head>
<body>
	<div id="tmcpCenterDiv">
			<!-- 库结构迁移数据库 -->
			<div id="migrationTask"  style="width:818px;top:10px!important">
				<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
				<input class="easyui-validatebox" type="text" id="id" name="id" style="display: none;" />
					<div class="tmcpLayout"> 
						<div class="paeameterBox clearfix">
							<div class="parametersSet clearfix">     
							    <dl class="clearfix parameterDl">
							    	<dt>源数据库版本:</dt>
							    	<dd>
										<input  class="easyui-combobox" name="srcVer"  id="srcVer" data-options="valueField:'code',textField:'value'" /> 
										<span class="inputRequired">*</span>
						    		</dd>
							    </dl>
							    <dl class="clearfix parameterDl">
							    	<dt>目标数据库版本:</dt>
							    	<dd>
						    			<input  class="easyui-combobox" name="tgtVer" id="tgtVer" data-options="valueField:'code',textField:'value'" /> 
						    			<span class="inputRequired">*</span>
						    		</dd>
							    </dl>
							  </div>
							  <div class="parametersSet clearfix">  
							    <dl class="clearfix parameterDl">
							    	<dt>类型:</dt>
							    	<dd>
										<input class="easyui-combobox" type="text" id="optType" 
											name="optType" data-options="valueField:'code',textField:'value'">
						    		</dd>
							    </dl>
							    <dl class="clearfix parameterDl libraryToHide">
						    		<dt>路径:</dt>
						    		<dd>
						    			<input class="easyui-validatebox" type="text" id="filePath" name="filePath" validType='filePath'>
						    			<span id="inputRequiredfilePath" class="inputRequired"></span>
						    		</dd>
						   		 </dl>
						   	</div>
						   	<div class="parametersSet clearfix libraryToHide">  	
							    <dl class="clearfix parameterDl">
						    		<dt>文件名:</dt>
						    		<dd>
						    			<input class="easyui-validatebox" type="text" id="fileName" name="fileName">
						    			<span id="inputRequiredfileName" class="inputRequired"></span>
						    		</dd>
						   		 </dl>							   		 							    							    
							 </div>
							 <div id="clearYesOrNo" class="parametersSet clearfix"> 
							    <dl class="clearfix parameterDl">
							    	<dt>是否清除目标库中的库对象:</dt>
							    	<dd>
										<span class="marginRight">
						    				<label for="clearYes"><input id="clearYes" type="radio" name="isDelete"  value="Y">是</label>					    				
						    			</span>
						    			<span class="marginRight">
						    				<label for="clearno"><input id="clearNo" type="radio" name="isDelete"  value="N">否</label>					    				
						    			</span> 
						    		</dd>
							    </dl>					  			    
							</div>
						    <div id="sourceAndtargetTablespacetree" class="parametersSet clearfix"> 
							    <dl class="clearfix">
							    	<dt>&nbsp;</dt>
							    	<dd style="width:594px;">	
										<div class="clearfix" style="overflow: hidden;">
											<table border="0">
												<tr>
													<td style="border:1px solid #dadada;margin-rigth:20px;">
														<ul id="sourceTablespacetree" style="height:300px;overflow:auto;width:292px"></ul>
													</td>
													<td style="border:1px solid #dadada;">
														<ul id="targetTablespacetree" style="height:300px;overflow:auto;width:292px"></ul>
													</td>
												</tr>
											
											</table>
										</div>
									    <div class="mlutipTaskW">
									    	<div class="btnwf"><a style="width:590px;" class="easyui-linkbutton" onclick="addSourceTargetRelation()">添加</a></div>
									    	<div style="width:588px;min-height: 60px;border:1px solid #dadada;margin-top:10px;">
									    		<table id="tt" width=100%>
									    			<tr>
										
													</tr>
												</table>
									    	</div>							
										 </div>						
							    	</dd>
							    </dl>
							</div>
						   <div id="list1AndoptKind" class="parametersSet clearfix"> 
							    <dl class="clearfix">
									<dt class="marginTop">
										&nbsp;
									</dt>
									<dd>
										<table border="0">
											<tr>
												<th>
													源库结构
												</th>
												<th></th>
												<th>
													目标库结构
												</th>
											</tr>
											<tr>
												<td>
													<select class="choseSelect" multiple size="5" id="list1" name="list1">
														
													</select>
												</td>
												<td>
													<input class="removeBtnLeft" type="button" value=""
																onclick="move(this.form.list1,this.form.optKind)" name="B1">
													<br>
													<input class="removeBtnRight" type="button" value=""
																onclick="move(this.form.optKind,this.form.list1)" name="B2">
												</td>
												<td>
													<select class="choseSelect" multiple size="5"
																name="optKind" id="optKind">
														
													</select>
												</td>
											</tr>
										</table>
									</dd>
								</dl>
						    </div>				
						</div>
					</div>
				</form>
			    <div class="submitButton">
			    	<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="reset()">重置</button>
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submit()">确认</button>
				</div>		
			</div>
	</div> 
</body>
</html>