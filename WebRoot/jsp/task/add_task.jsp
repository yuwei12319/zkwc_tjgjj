<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>新增执行</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	Array.prototype.insert = function (index, item) {
		this.splice(index, 0, item);
	};
	$.extend($.fn.validatebox.defaults.rules, {
		taskName: {
			validator: function(value, param){
				return /^[\u4E00-\u9FA5A-Za-z0-9_\-\\.]+$/.test(value);
			},
			message: '名称不能含有特殊字符'
		}
	});
		/*树形结构的数据*/
	$.ajaxSettings.async = false;
	var sourceId;
	var targetId;
	$(function(){
	
		$("#temTableSpace").hide();
		$("#isGenSql,#isMergeFile").hide();
		$("#attribute6").combobox({ disabled: true });
		$("#attribute7").combobox({ disabled: true });
		changeType();
		changeSource();
		changeTarget();
		changeScanTask();
		changeImportDBTarget();
		$('#parentForm').form('reset');
		//加载类型
		$.ajax({
		    cache: true,
			type: "GET",
			url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskType',
			async: false,
			dataType:"json",
			success: function(data) {
				data.unshift({code:'',value:'--请选择--'});
				$("#taskType").combobox("loadData", data);
			 }
		});
		
		$("input:radio[name='executeType']").click(function (){
			var val = $("input:radio[name='executeType']:checked").val();
			if(val=='2'){
				$('#allTabDL').hide();
				$('#allTab1').attr('checked','true');
			}else{
				$('#allTabDL').show();
			}
		});

	});
	//确定
	function submitForm(){
 		$('#parentForm').form({ 
           url:'${pageContext.request.contextPath}/task/task/addTask.do', 
 			onSubmit: function(param){
		        var parent_submit_mode=$('#parent_submit_mode').val();
		        var mediaType = $("#taskType").combobox('getValue'); 
        	    var sourceTableOwner;
        	    var targetTableOwner;
				  if(mediaType=='AS400LOCAL'){
					  return true;
				  }
        	    var $setCheck=$(".labelSetFrist").children("input[name='executeWay']");
	  				 if($setCheck.is(":checked")){
						var $reqVal=$(".weekCalInp").val();
						if($reqVal==""){
							parent.$.messager.alert('提示', '请输入日或周 !', 'info');
							return false;
						}
				    }
        	    if(eleIds.length>0){
	        	   	sourceTableOwner= eleIds.join(",");
			 		targetTableOwner = secIds.join(",");
		 		}
		        if(mediaType!='LOCALDB'){
					if(eleIds.length=='0'){
						parent.$.messager.alert('失败', '请添加源和目标关系 !', 'error');
						return false;
					}
					var scanTaskId = $("#scanTaskId").combobox('getValue'); 
					if(scanTaskId==''){
						parent.$.messager.alert('失败', '不能添加空扫描 !', 'error');
						return false;
					}
					var templateId = $("#templateId").combobox('getValue'); 
					if(templateId==''){
						parent.$.messager.alert('失败', '不能添加空模板 !', 'error');
						return false;
					}
					var threadCount = $("#threadCount").val();
					if(threadCount<1){
						parent.$.messager.alert('失败', '线程数需大于0 !', 'error');
						return false;
					}
		        }else{
		        	//$("#tgtTmpTableSpace1").combobox({disabled: true});
		        	if(eleIds.length=='0'){
						parent.$.messager.alert('失败', '请添加源 !', 'error');
						return false;
		        	}
					var threadCount = $("#threadCount").val();
					if(threadCount<1){
						parent.$.messager.alert('失败', '线程数需大于0 !', 'error');
						return false;
					}
		        }
        		  param.sourceTableOwner = sourceTableOwner;    
				  param.targetTableOwner = targetTableOwner;
		          var isValid = $(this).form('validate');
				  if (!isValid){
					 $.messager.progress('close');
				  }
				  
				  return isValid;	            
 			}, 
				success:function(data){
			        var json = $.parseJSON(data);
		               if(json.success){ 
		            	    parent.$('#addTaskwin').window('close');
							parent.$.messager.alert('成功', json.message, 'info');
							parent.$('#taskList').datagrid('reload');
							parent.refreshListener();
					}
					else{
					     $.messager.alert('失败', json.message, 'error');
					}
				}    
	 });
 		$('#parentForm').submit();
	}
	
	//清空	
	function clearForm(){
		//加载类型
		$.ajax({
		    cache: true,
			type: "GET",
			url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskType',
			async: false,
			dataType:"json",
			success: function(data) {
				$('#taskType').combobox('select', data[0].code);//默认选中第一行
				$("#taskType").combobox("loadData", data);
			 }
		});
		$("#tt").empty();
	 	eleIds = [];
	 	secIds = [];
	 	$("#taskName").val('');
	 	$("#description").val('');
	 	var mediaType = $("#taskType").combobox('getValue'); 
		$.ajax({
		    cache: true,
			type: "GET",
			url:'${pageContext.request.contextPath}/task/task/getSource.do?mediaType='+mediaType,//源  
			async: false,
			dataType:"json",
			success: function(data) {
					$('#sourceId').combobox('clear');
					if(data!=''){
						sourceId = data[0].sourceTargetId;
						$('#sourceId').combobox('select', data[0].sourceTargetId);//默认选中第一行
						$("#sourceId").combobox("loadData", data);
					}
			 }
		});
		
		//加载目标 
		var sourceId = $("#sourceId").combobox('getValue'); 
		var mediaType = $("#taskType").combobox('getValue'); 
		$.ajax({
		    cache: true,
			type: "GET",
			url:'${pageContext.request.contextPath}/task/task/getTarget.do?mediaType='+mediaType+'&sourceId='+sourceId,   
			async: false,
			dataType:"json",
			success: function(data) {
				$('#targetId').combobox('clear');
				if(data!=''){
					targetId = data[0].sourceTargetId;
					$('#targetId').combobox('select', data[0].sourceTargetId);//默认选中第一行
					$("#targetId").combobox("loadData", data);
				}
			 }
		});
		
		$("#rebuildTarget1").attr('checked','true');
		$("#truncatetgtdata2").attr('checked','true');
		$("#isSysCount2").attr('checked','true');
		$("#skipDirtyData1").attr('checked','true');
		$("#skipTmptab1").attr('checked','true');
		$("#no1").attr('checked','true');
		$("#yes2").attr('checked','true');
		$("#skipSucceed2").attr('checked','true');
	}
	//切换类型
	function changeType(){
									    		
			$("#taskType").combobox({
				onChange: function(){
					var mediaType = $("#taskType").combobox('getValue'); 
					if(mediaType=="LOCALDB"){
						$("#delTable").show();
						$("#allTab2").attr("checked",'checked');
					}else{
						$("#delTable").hide();
						$("#allTab1").attr("checked","checked");
					}
					//5-2add
					if(mediaType=='DB_TO_FILE'){
						$("#enterDBF").show();
						$("#isGenSql").show();
						$("#isMergeFile").show();
						$("#enterDBFRadioNo").attr("checked",true);
						$('#tgtTmpTableSpace1').combobox("clear");
						$('#temTableSpace').hide();
					}else{
						$("#enterDBF,#enterDBFInput,#targetSchemas,#isGenSql,#isMergeFile").hide();
						$("#attribute3").combobox({ disabled: true });
						$("#attribute4").combobox({ disabled: true });
						$("#attribute6").combobox({ disabled: true });
						$("#attribute7").combobox({ disabled: true });
					}
					if(mediaType == ""){
						var sourcedata = [{'sourceId':'','name':''}];
						$('#sourceId').combobox('select', sourcedata[0].sourceTargetId);
						$("#sourceId").combobox("loadData", sourcedata);
						
						var targetdata = [{'targetId':'','name':''}];
						$('#targetId').combobox('select', targetdata[0].targetId);
						$("#targetId").combobox("loadData", targetdata);
						
						var scantaskdata = [{'scanTaskId':'','scanTaskName':''}];
						$('#scanTaskId').combobox('select', scantaskdata[0].scanTaskId);
						$("#scanTaskId").combobox("loadData", scantaskdata);
						
						var templatedata = [{'templateId':'','templateName':''}];
						$('#templateId').combobox('select', templatedata[0].templateId);
						$("#templateId").combobox("loadData", templatedata);
						
						$('#treeSource').empty();
						$('#treeTarget').empty();
						return;
					}
					if(mediaType=='LOCALDB' || mediaType=='AS400LOCAL'){
						$("#tgtTmpTableSpace").attr('disabled',false);
						$("#tgtTmpTableDivId").css('display','block');
						$('#targetDivId').hide(); 
						$('#targetId').combobox('disable'); 
						//$('#targetDivId').attr("disabled",'disabled');
						$("#treeTarget").css("display","none"); 
					}else{
						$("#tgtTmpTableDivId").css('display','none');
						$('#targetDivId').show(); 
						$('#targetId').combobox('enable'); 
						//$('#targetDivId').attr("disabled",'disabled');
						$("#treeTarget").css("display","block");
					}
					
					
					if(mediaType=='LOCALDB' || mediaType=='AS400LOCAL'){
						$("#allTabDL").show();
						$("#delTemTab").hide();
						$("#tt3").hide();
					}else{
						$("#delTemTab").hide();
						$("#tt3").show();
					}
					if(mediaType=='DB_TO_FILE' || mediaType=='LOCALDB'){
						$("#tt2").hide();
						$("#fileToFileHide01,#fileToFileHide02,#fileToFileHide03").show();
						
					}else if(mediaType=='FILE_TO_FILE'){
						$("#tt2,#fileToFileHide01,#fileToFileHide02,#fileToFileHide03").hide();
					}else{
						$("#tt2,#fileToFileHide01,#fileToFileHide02,#fileToFileHide03").show();
					}
					if(mediaType=='FILE_TO_DB'){
						//$("#tt4").hide();
					}else{
						$("#tt4").show();
					}
					if(mediaType=='AS400LOCAL'){
						$("#treeSource").html('');
					}
					
					//加载源
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getSource.do?mediaType='+mediaType,//源  
						async: false,
						dataType:"json",
						success: function(data) {
							data.insert(0,{name:"--请选择--",sourceTargetId:""});
							$('#sourceId').combobox('clear');
							if(data!=''){
								sourceId = data[0].sourceTargetId;
								//$('#sourceId').combobox('select', data[0].sourceTargetId);//默认选中第一行
								$("#sourceId").combobox("loadData", data);
							}
						 }
					});
					
					//加载目标 
					var sourceId = $("#sourceId").combobox('getValue'); 
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getTarget.do?mediaType='+mediaType+'&sourceId='+sourceId,   
						async: false,
						dataType:"json",
						success: function(data) {
							$('#targetId').combobox('clear');
							if(data!=''){
								targetId = data[0].sourceTargetId;
								//$('#targetId').combobox('select', data[0].sourceTargetId);//默认选中第一行
								$("#targetId").combobox("loadData", data);
							}
						 }
					});
				}
			});
		}
		
		//源切换的联动
		function changeSource(){
			$("#sourceId").combobox({
				onChange: function(){
					var sourceId = $("#sourceId").combobox('getValue');
					var mediaType = $("#taskType").combobox('getValue'); 
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getTarget.do?mediaType='+mediaType+'&sourceId='+sourceId,   
						async: false,
						dataType:"json",
						success: function(data) {
							data.insert(0,{name:"--请选择--",sourceTargetId:""});
							$('#targetId').combobox('clear');
							if(data!=''){
								targetId = data[0].sourceTargetId;
								//$('#targetId').combobox('select', data[0].sourceTargetId);//默认选中第一行
								$("#targetId").combobox("loadData", data);
							}
						 }
					});
					if(sourceId==''){
						return;
					}
					var taskType = $("#taskType").combobox('getValue');
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getScann.do?sourceTargetId='+sourceId,    //脱敏配置扫描后
						async: false,
						dataType:"json",
						success: function(data) {
								$('#scanTaskId').combobox('clear');
							if(data!=''){	
								$("#scanTaskId").combobox('select', data[0].scanTaskId);//默认选中第一行
								$("#scanTaskId").combobox("loadData", data);
							}else{
								$("#scanTaskId").combobox("loadData", '');
							}							
						 }
					});
					
					
					var scanTaskId = $("#scanTaskId").combobox('getValue');
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getAlgorithmTemplate.do?scanTaskId='+scanTaskId+"&sourceId=" +sourceId,   //模板
						async: false,
						dataType:"json",
						success: function(data) {
								$('#templateId').combobox('clear');
							if(data!=''){
								$('#templateId').combobox('select', data[0].templateId);//默认选中第一行
								$("#templateId").combobox("loadData", data);
							}else{
								$("#templateId").combobox("loadData", '');
							}
						 }
					});
					
					if(taskType=='LOCALDB'){
						var sourceId = $("#sourceId").combobox('getValue');
						$('#temTableSpace').show();
						$("#tgtTmpTableSpace").attr('disabled',true);
						$.ajax({
						    cache: true,
							type: "GET",
							url:'${pageContext.request.contextPath}/task/task/getTemTableSpace.do?&targetId=' +sourceId,   //目标临时表空间
							async: false,
							dataType:"json",
							success: function(data) {
								if('otherDataBase'==data.message){
									$('#temTableSpace').css('display',"none");
								}else{
									$('#tgtTmpTableSpace1').combobox('select', data[0].code);//默认选中第一行
									$('#tgtTmpTableSpace1').combobox("loadData", data);
								}
							 }
						});			
					}
					if(taskType=='DB_TO_DB' || taskType=='DB_TO_FILE' || taskType=='LOCALDB'){
						$('#treeSource').tree({    
						    url:'${pageContext.request.contextPath}/task/task/getDbUser.do?sourceTargetId='+sourceId+'&type=SOURCE',
						    animate:true
						});
					}
					
					if(taskType=='FILE_TO_DB' || taskType=='FILE_TO_FILE' || taskType=='HDFS_TO_HDFS' || taskType=='HDFS_TO_FILE'){
						$('#treeSource').tree({    
						    url:'${pageContext.request.contextPath}/task/task/getFileUrl.do?sourceTargetId='+sourceId+'&type=SOURCE&taskType='+taskType,
						    animate:true
						});
					}
					//清空数据
					eleIds = new Array();
	 				secIds = new Array();
	 				$("#tt").empty();
				}
			})
		}
		//目标联动
		function changeImportDBTarget(){
			$("#attribute3").combobox({
				onChange: function(){
					var targetId = $("#attribute3").combobox('getValue');
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getDbUserList.do?sourceTargetId='+targetId+'&type=TARGET',   //目标临时表空间
						async: false,
						dataType:"json",
						success: function(data) {
							if(data != ""){
								$('#attribute4').combobox("loadData", data);
								$('#attribute4').combobox("select", data[0].valueField);
							}
						 }
					});	
				}
			});
		}
		//目标联动
		function changeTarget(){
			$("#targetId").combobox({
				onChange: function(){
					var taskType = $("#taskType").combobox('getValue');
					var targetId = $("#targetId").combobox('getValue'); 
					if(targetId==''){
						return;
					}
					if(taskType=='DB_TO_DB'){
						var targetId = $("#targetId").combobox('getValue');
						$('#temTableSpace').show();
						$("#tgtTmpTableSpace").attr('disabled',true);
						$.ajax({
						    cache: true,
							type: "GET",
							url:'${pageContext.request.contextPath}/task/task/getTemTableSpace.do?&targetId=' +targetId,   //目标临时表空间
							async: false,
							dataType:"json",
							success: function(data) {
								if('otherDataBase'==data.message){
									$('#temTableSpace').css('display',"none");
								}else if('DB2DPF'==data.message){
								//	alert(1);
								$('#tgtTmpTableSpace1').combobox("loadData", data);
								}else{
									$('#tgtTmpTableSpace1').combobox('select', data[0].code);//默认选中第一行
									$('#tgtTmpTableSpace1').combobox("loadData", data);
								}
							 }
						});					
					}else{
						$("#tgtTmpTableSpace").attr('disabled',false);
						$('#temTableSpace').hide();
					}	
					if(taskType=='FILE_TO_DB'  || taskType=='DB_TO_DB') {
						$('#treeTarget').tree({    
						    url:'${pageContext.request.contextPath}/task/task/getDbUser.do?sourceTargetId='+targetId+'&type=TARGET',
						    animate:true
						});
					}
					if(taskType=='DB_TO_FILE' || taskType=='FILE_TO_FILE' || taskType=='HDFS_TO_HDFS' || taskType=='HDFS_TO_FILE'){
						$('#treeTarget').tree({    
						    url:'${pageContext.request.contextPath}/task/task/getFileUrl.do?sourceTargetId='+targetId+'&type=TARGET',
						    animate:true
						});
					}
					//清空数据
					eleIds = new Array();
	 				secIds = new Array();
	 				$("#tt").empty();
				}
			});
		}
		
		//扫描联动
		function changeScanTask(){
			$("#scanTaskId").combobox({
				onChange: function(){
					var scanTaskId = $("#scanTaskId").combobox('getValue');
					var sourceId = $("#sourceId").combobox('getValue');
					if(sourceId==''){
						return;
					}					
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getAlgorithmTemplate.do?scanTaskId='+scanTaskId+"&sourceId=" +sourceId,   //模板
						async: false,
						dataType:"json",
						success: function(data) {
							$('#templateId').combobox('clear');
							if(data!=''){
								$('#templateId').combobox('select', data[0].templateId);//默认选中第一行
								$("#templateId").combobox("loadData", data);
							}else{
								$("#templateId").combobox("loadData", '');
							}
						 }
					});
				}
			})
		}
		


	 var index = 0;
	 var eleIds = [];
	 var secIds = [];
	 
	//删除任务关系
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
	
	//任务关系
	function addSourceTargetRelation(){
		var leftText = $('#treeSource').tree('getSelected');
		var rightText = $("#treeTarget").tree('getSelected');
		var retrue=false;
		var $table = $("#tt");
		var mediaType = $("#taskType").combobox('getValue'); 
		if(mediaType!='LOCALDB'){
			if(!leftText){
				$.messager.alert('提示信息', '请选择源用户', 'warning');
				return false;
				}
			if(!rightText){
				$.messager.alert('提示信息', '请选择目标用户', 'warning');
				return false;
			}
			if(leftText.whetherRoot){
				return;
			}
			if(rightText.whetherRoot){
				return;
			}
		    /*$table.find("tr").each(function(i){
				if($(this).find("td").eq(0).text()==leftText.text+"+"+rightText.text){
					$.messager.alert('提示信息', '不能重复添加', 'warning');
					retrue=true;
					return false;
				}
			});*/
		    $table.find("tr").each(function(i){
				if($(this).find("td").eq(0).text().split("+")[0]==leftText.text){
					$.messager.alert('提示信息', '不能重复添加', 'warning');
					retrue=true;
					return false;
				}
			});
		    if(!retrue){
			    eleIds[index] = leftText.text;
			    secIds[index] = rightText.text;
			    var tr;
			   /* if(mediaType=='FILE_TO_DB'){
			    	eleIds[index] = leftText.highCatalog+leftText.text+'/';
					tr = '<tr><td>'+leftText.highCatalog+leftText.text+'/+'+rightText.text+'</td><td valign="bottom" align="center">'+'<a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected').text+"|"+$("#treeTarget").tree('getSelected').text+'"></a>'+'</td></tr>';
				}else{*/
					tr = '<tr><td>'+leftText.text+'+'+rightText.text+'</td><td valign="bottom" align="center">'+'<a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected').text+"|"+$("#treeTarget").tree('getSelected').text+'"></a>'+'</td></tr>';	
				//}        
				$table.append(tr);
		        index =index+1;
	        }
		}else{
		    $table.find("tr").each(function(i){
				if($(this).find("td").eq(0).text()==leftText.text){
					$.messager.alert('提示信息', '不能重复添加', 'warning');
					retrue=true;
					return false;
				}
			});
			if(leftText.whetherRoot){
				return;
			}
		    if(!retrue){
		   		eleIds[index] = $("#treeSource").tree('getSelected').text;
		        var tr = '<tr><td valign="bottom">'+leftText.text+'</td><td >'+'<a href="javascript:;" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected').text+'">删除</a>'+'</td></tr>';
		        $table.append(tr);
		        index =index+1;
		    }
	    }
	}
	/**
	 * 获取算法模板
	 */
	function getTemplate(){
		var templateId = $("#templateId").combobox('getValue');
		var src = "${pageContext.request.contextPath}/jsp/task/template.jsp?templateId="+templateId;		
		var hrefs = "<iframe id='son' src='" + src + "' allowTransparency='true' style='border:0;width:99%;height:99%;padding-left:2px;' frameBorder='0'></iframe>";
	    $("#filewin").window({
	     	title:"模板",
	        content:hrefs
	    }).window("open");
	}
	
	</script>	
	<script>
		$(function(){				  			
			var arrWeek=[];
			var $jie=$('<span class="nameExecWf">日:</span>'+
		    	'<span>'+
	    			'<input class="weekCalInp" type="text" name="exec_time1" />'+
		    		'<a id="calendIcon"  href="javascript:void(0);" class="operate-icon icon-calendar"></a>'+
		    		'<div class="caledarBoxW" style="display:none;">'+
		    		'	<ul class="weekDayTask clearfix" id="dayValue">'+
		    				
		    		'	</ul>'+
		    		'	<div class="cusButton">'+
					'		<a id="confirmCaledar" href="javascript:void(0)">确认</a>'+
					'		<a id="closeCaledar" href="javascript:void(0)">关闭</a>'+
					'	</div>'+
		    		'</div>'+
	    		'</span>'+
	    		'<span class="inputRequired">*</span>')
			$("body").on('click',"#dayValue li",function(){
 				$(this).toggleClass('checkWeek');
 				$(this).siblings().removeClass("checkWeek")
 			});
			$("body").on('click',"#calendIcon",function(){
 				$(".caledarBoxW").toggle();
 			});
			$("body").on('click',"#closeCaledar",function(){
 				$(".caledarBoxW").hide();
 			});
			$("body").on('click',"#confirmCaledar",function(){
 				$(".caledarBoxW").hide();
 				var $val=$(".checkWeek").attr("val");
 				$(".weekCalInp").val($val);
 			});
			 $(".modeLabel").click(function(){
				var $index=$(this).index()
				 $(".calendarExec").css("left",$index*208);
				
				if($index==0){
					$(".everyTimeExec").append($jie);
					$(".timeExecWf").show();
					$(".workDayWf").hide();
					$("#dayValue").empty();
					$(".weekCalInp").val("");
					$(".nameExecWf").html("日：");
					for(var i=1;i<=31;i++){
				$("#dayValue").append("<li val='"+i+"'>"+i+"</li>");
			}
				}
				else if($index==1){
					$(".everyTimeExec").append($jie);
					$(".timeExecWf").show();
					$(".workDayWf").show();
					$("#dayValue").empty();
					$(".weekCalInp").val("");
					arrWeek=["一","二","三","四","五","六","日"];
					arrWeekVal=["MON","TUE","WED","THU","FRI","SAT","SUN"];
					$(".nameExecWf").html("周：");
			for(var i=0;i<arrWeek.length;i++){
				$("#dayValue").append("<li val='"+arrWeekVal[i]+"'>"+arrWeek[i]+"</li>");
			}										
				}
				else if($index==2){
					$(".calendarExec .everyTimeExec").empty();
					$(".timeExecWf").show();
					$(".workDayWf").hide();
				}
				
			 })
			 $(".labelSet").click(function(){
				 var $setCheck=$(".labelSetFrist").children("input[name='executeWay']")
				 if($setCheck.is(":checked")){
				//alert("true") 
		      $('.easyui-datebox').datebox({    
				    required:true   
				}); 
				var date=new Date();
				var y = date.getFullYear();
				var m = date.getMonth()+1;
				var d = date.getDate();
				var datestr=y+"-"+m+"-"+d;
		    	$('#todayDate').datebox('setValue', datestr); 
		  		$('#todayDate').datebox('setText', datestr); 
		  		//var $kk=$('#todayDate').datebox('getText'); 

				 $('.easyui-timespinner').timespinner({     
				    required: true,    
				});   
		    }else{	
		    	$('.easyui-datebox').datebox({    
				    required:false  
				});
		    	 $('.easyui-timespinner').timespinner({     
				    required: false    
				});
		    }
		})
					  			 
		//17-6-29模糊查询	
		$("#searchSourceUser").keyup(function(event){
			var value=$.trim($(this).val());		
			$("#treeSource ul li .tree-title").parent().parent('li').hide().filter(":contains('"+value+"')").show();
			
		});	
		$("#searchTargetUser").keyup(function(event){
			var value=$.trim($(this).val());		
			$("#treeTarget ul li .tree-title").parent().parent('li').hide().filter(":contains('"+value+"')").show();
			
		});	
	})
					  		
	function changeInputDB(typestr){
		if(typestr == "show"){
			$("#tt2").show();
			$("#targetSchemas").show();
			$('#enterDBFInput').show();
			$("#attribute3").combobox({ disabled: false });
			$("#attribute4").combobox({ disabled: false });
			
			$("#isGenSqlRadio").attr("checked","checked");
			$("#isMergeFileRadio").attr("checked","checked");
			//加载目标 
			var mediaType = $("#taskType").combobox('getValue'); 
			var sourceId = $("#sourceId").combobox('getValue'); 
			$.ajax({
				cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/task/task/getTarget.do?mediaType=DB_TO_DB&sourceId='+sourceId,   
				async: false,
				dataType:"json",
				success: function(data) {
					$('#attribute3').combobox('clear');
					if(data != ''){
						targetId = data[0].sourceTargetId;
						$('#attribute3').combobox('select', data[0].sourceTargetId);//默认选中第一行
						$("#attribute3").combobox("loadData", data);
					}
				}
			});
		}else{
			$("#isGenSqlRadioNo").attr("checked","checked");
			$("#isMergeFileRadioNo").attr("checked","checked");
			$("#tt2").hide();
			$('#enterDBFInput').hide();
			$("#targetSchemas").hide();
			$("#attribute3").combobox({ disabled: true });
			$("#attribute4").combobox({ disabled: true });
		}
	}
	
		//按工作日添加
		 function addWorkDay() {
			//$("input[name='mobile']").val()  
			//var exec_time1 = $("#exec_time1").val();
			var exec_time1 = $("input[name='exec_time1']").val();
			
			
			//alert(exec_time1);
			//alert(exec_time2);
			if(null == exec_time1 || '' == exec_time1){
					alert('周不能为空！');
					return;
			}
			
			var workDays =$("#workDays").val();
			
			var workDays1 =exec_time1;
			
			if(workDays.indexOf(workDays1)>=0){
				alert(workDays1+"已存在！");
			}else{
				$("#workDays").val( workDays+workDays1+";");
			}
			
			//alert(workDay+exec_time1+exec_time2);
	  	}
		//清除工作日
		 function clearWorkDay() {
			 $("#workDays").val("");
		 }
	
</script>  
</head>
<body>
	<div id="tmcpCenterDiv" class="tmcpCenter">
		<!-- 新增执行 -->
		<div id="addExecutive" data-options="modal:true,collapsible:false, minimizable: false, maximizable: false, resizable: false,closed:false" style="width:808px;top:10px!important">
			<form id="parentForm" method="post" enctype="multipart/form-data">
				<div class="tmcpLayout"> 
					<div class="paeameterBox clearfix">
						<div class="parametersSet clearfix">     
						    <dl class="clearfix parameterDl">
						    	<dt>类型:</dt>
						    	<dd>
									<input id="taskType" class="easyui-combobox" name="taskType"
									    data-options="valueField:'code',textField:'value'" /> 
					    		</dd>
						    </dl>
						    <dl class="clearfix parameterDl">
						    	<dt>任务名:</dt>
						    	<dd>
					    			<input class="easyui-validatebox" type="text" id="taskName" name="taskName" data-options="required:true" validType="taskName">
					    			<span class="inputRequired">*</span>
					    		</dd>
						    </dl>
						</div>
						<div class="parametersSet clearfix"> 
						    <dl class="clearfix parameterDl">
						    	<dt>源:</dt>
						    	<dd>
									<input id="sourceId" class="easyui-combobox" name="sourceId" 
										data-options="valueField:'sourceTargetId',textField:'name'"/> 
					    		</dd>
						    </dl>
						    <div id="targetDivId" class="parameterDl">
							     <dl class="clearfix">
							    	<dt>目标:</dt>
							    	<dd>
							    		
											<input id="targetId" class="easyui-combobox" name="targetId" 
												data-options="valueField:'sourceTargetId',textField:'name'"/> 
						    		</dd>
							    </dl>
						 	</div>
						    <div id="tgtTmpTableDivId" class="parameterDl" style="display: none">
							    <dl class="clearfix parameterDl">
							    	<dt>目标或临时表空间名称:</dt>
							    	<dd>
						    			<input class="easyui-validatebox" type="text" id="tgtTmpTableSpace" name="tgtTmpTableSpace">
						    			<span class="inputRequired"></span>
						    		</dd>
							    </dl>
						    </div>					    
						</div>
						<div class="parametersSet clearfix"> 
						    <dl class="clearfix parameterDl">
							    <dt>脱敏配置（扫描后）:</dt>
							    <dd>
									<input id="scanTaskId" class="easyui-combobox" name="scanTaskId" 
											data-options="valueField:'scanTaskId',textField:'scanTaskName'"/> 
									<span class="inputRequired">*</span>
					    		</dd>
							 </dl>
						     <dl class="clearfix parameterDl">
						    	<dt>算法模板:</dt>
						    	<dd>
					    			<input class="easyui-combobox" type="text" id="templateId" name="templateId"
					    				data-options="valueField:'templateId',textField:'templateName'"/> 
					    				&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
					    				<span class="operate-icon icon-file" onclick="getTemplate()"></span>	
					    		</dd>
						    		
							 </dl>
						</div>
						<div class="parametersSet clearfix"> 
							<dl class="clearfix parameterDl" id="temTableSpace">
							    <dt>目标表空间:</dt>
							    <dd>
						    		<input class="easyui-combobox" type="text"  id="tgtTmpTableSpace1" name="tgtTmpTableSpace"
						    				data-options="valueField:'code',textField:'value'"/> 
						    				&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
						    	</dd>
							 </dl>						    
						</div>
						<div class="parametersSet clearfix"> 
							<dl class="clearfix">
							    <dt>&nbsp</dt>
							    <dd style="width:606px">
									<div class="clearfix" style="overflow: hidden;">
										<table border="0">
											<tr>
												<td><input id="searchSourceUser"  class="easyui-validatebox" type="text" placeholder="请输入查询内容"/></td>
												<td><input id="searchTargetUser"  class="easyui-validatebox" type="text" placeholder="请输入查询内容"/></td>
											</tr>
											<tr>
												<td style="border:1px solid #dadada;margin-rigth:20px;">
													<ul id="treeSource" style="height:300px;overflow:auto;width:278px"></ul>
												</td>
												<td style="border:1px solid #dadada;">
													<ul id="treeTarget" style="height:300px;overflow:auto;width:278px"></ul>
												</td>
											</tr>
										</table>
									</div>
									<div class="mlutipTaskW">
										<div class="btnwf"><a class="easyui-linkbutton" onclick="addSourceTargetRelation()">添加</a></div>
										<div style="width:604px;min-height: 60px;border:1px solid #dadada;margin-top:10px;">
									    	<table id="tt" width=100%>
									    		<tr>
												</tr>
											</table>
										 </div>
									</div>						
							    </dd>
							</dl>
						</div>
						<div id="tt1" >
							<div id="tt2" class="parametersSet clearfix"> 
							    <dl id="tt4" class="clearfix parameterDl">
							    	<dt>是否重建目标表：</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input type="radio" name="rebuildTarget" id="rebuildTarget1" value="Y">
						    				<label for="yes">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio" checked="checked" name="rebuildTarget" id="rebuildTarget2" value="N">
						    				<label for="no">否</label>
						    			</span>
						    		</dd>
							    </dl>
							    <dl class="clearfix parameterDl">
							    	<dt>是否清除目标表数据：</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input type="radio"  name="truncatetgtdata" id="truncatetgtdata1" value="1">
						    				<label for="yes">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio" checked="checked" name="truncatetgtdata" id="truncatetgtdata2" value="2">
						    				<label for="no">否</label>
						    			</span>
						    		</dd>
							    </dl>						    	
							</div>
							<div class="parametersSet clearfix"> 
							  <!--    <dl class="clearfix parameterDl">
							    	<dt>是否跳过成功的：</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input  type="radio" name="skipSucceed" id="skipSucceed1" value="Y">
						    				<label for="yes">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio" checked="checked" name="skipSucceed" id="skipSucceed2" value="N">
						    				<label for="no">否</label>
						    			</span>
						    		</dd>
							    </dl>		-->					    
							    <dl class="clearfix parameterDl">
							    	<dt>是否跳过脏数据：</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input type="radio" checked="checked" name="skipDirtyData" id="skipDirtyData1" value="Y">
						    				<label for="yes">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio" name="skipDirtyData" id="skipDirtyData2" value="N">
						    				<label for="no">否</label>
						    			</span>
						    		</dd>
							    </dl>	
							    <dl class="clearfix parameterDl" id="fileToFileHide03">
							    	<dt>表数据量是否取自系统表:</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input  type="radio" name="isSysCount" id="isSysCount1" value="Y">
						    				<label for="yes">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio"  checked="checked" name="isSysCount" id="isSysCount2" value="N">
						    				<label for="no">否</label>
						    			</span>
						    		</dd>
							    </dl>  
							    <div id="fileToFileHide02">
		   							 <dl id="tt3" class="clearfix parameterDl">
								    	<dt>只执行脱敏：</dt>
								    	<dd style="width:240px;">
							    			<span class="marginRight">
							    				<input type="radio" name="executeType" id="yes1" value="1">
							    				<label for="yes1">是</label>
							    			</span>
							    			<span class="marginRight">
							    				<input type="radio" name="executeType" checked="checked" id="no1" value="2">
							    				<label for="no1">否</label>
							    			</span>
							    		</dd>
								   	</dl>						    	
		  							<dl class="clearfix parameterDl" id="allTabDL" >
								    	<dt>是否抓全部表：</dt>
								    	<dd style="width:240px;">
							    			<span class="marginRight">
							    				<input type="radio" name="allTab" checked="checked" id="allTab1" value="Y">
							    				<label for="yes1">是</label>
							    			</span>
							    			<span class="marginRight">
							    				<input type="radio" name="allTab"  id="allTab2" value="N">
							    				<label for="no2">否</label>
							    			</span>
							    		</dd>
								    </dl>	
							    <!-- <dl id="delTemTab" class="clearfix parameterDl"> -->
							       	<dl class="clearfix parameterDl"  id="delTable" style="display:none;" >
							    		<dt>删除临时表：</dt>
							    		<dd style="width:240px;">
						    				<span class="marginRight">
						    					<input type="radio" checked="checked" name="dropTmp" id="dropTmp1" value="Y">
						    					<label for="yes1">是</label>
						    				</span>
						    				<span class="marginRight">
						    					<input type="radio" name="dropTmp" id="dropTmp2" value="N">
						    					<label for="no1">否</label>
						    				</span>
						    			</dd>
							   		 </dl>
							    <!-- 库到文件入库 -->
								    <dl class="clearfix parameterDl" id="enterDBF">
								    	<dt>是否入库：</dt>
								    	<dd style="width:240px;">
							    			<span class="marginRight">
							    				<label for="enterDBFRadio" onclick="changeInputDB('show');"><input id="enterDBFRadio" type="radio" name="attribute2" value="Y" />
							    				是</label>
							    			</span>
							    			<span class="marginRight">
							    				<label for="enterDBFRadioNo" onclick="changeInputDB('hide');"><input id="enterDBFRadioNo"  type="radio" name="attribute2" value="N" checked="checked" />
							    				否</label>
							    			</span>
							    		</dd>
								    </dl>	
								    <!-- 是否生成建表语句 -->
								    <dl class="clearfix parameterDl" id="isGenSql">
								    	<dt>是否生成建表语句：</dt>
								    	<dd style="width:240px;">
							    			<span class="marginRight">
							    				<label for="isGenSqlRadio"><input id="isGenSqlRadio" type="radio" name="attribute7" value="Y" />
							    				是</label>
							    			</span>
							    			<span class="marginRight">
							    				<label for="isGenSqlRadioNo"><input id="isGenSqlRadioNo"  type="radio" name="attribute7" value="N" checked="checked" />
							    				否</label>
							    			</span>
							    		</dd>
								    </dl>
								    <!-- 目标文件是否合并 -->
								    <dl class="clearfix parameterDl" id="isMergeFile">
								    	<dt>是否合并目标文件：</dt>
								    	<dd style="width:240px;">
							    			<span class="marginRight">
							    				<label for="isMergeFileRadio"><input id="isMergeFileRadio" type="radio" name="attribute6" value="Y" checked="checked"/>
							    				是</label>
							    			</span>
							    			<span class="marginRight">
							    				<label for="isMergeFileRadioNo"><input id="isMergeFileRadioNo"  type="radio" name="attribute6" value="N"  />
							    				否</label>
							    			</span>
							    		</dd>
								    </dl>
							 	</div>
							    <div class="parametersSet clearfix" id="fileToFileHide01">
							  		<dl class="clearfix parameterDl" style="display:none;" id="enterDBFInput">
							    		<dt>目标库：</dt>
							    		<dd style="width:240px;">
						    				<input id="attribute3" class="easyui-combobox" name="attribute3" 
												data-options="valueField:'sourceTargetId',textField:'name'"/> 
						    			</dd>
							    	</dl>
							     	<dl class="clearfix parameterDl" style="display:none;" id="targetSchemas">
							    		<dt>目标库Schema：</dt>
							    		<dd style="width:240px;">
						    				<input id="attribute4" class="easyui-combobox" name="attribute4" 
												data-options="valueField:'valueField',textField:'textField'"/> 
						    			</dd>
							    	</dl>
							  	</div>
							</div>	
							  <!-- 2017-6-2 -->
					<!-- 	 	 <div class="parametersSet clearfix"> 
							   <dl class="clearfix parameterDl"  id="tmpTable" style="display:none;" >
							    	<dt>是否跳过临时表：</dt>
							    	<dd>
						    			<span class="marginRight">
						    				<input type="radio" checked="checked" name="skipTmptab" id="skipTmptab1" value="Y">
						    				<label for="yes">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input  type="radio" name="skipTmptab" id="skipTmptab2" value="N">
						    				<label for="no">否</label>
						    			</span>
						    		</dd>
							    </dl>	
							  </div> -->	
							  	<!-- 是否使用集群跑 -->
	<dl class="clearfix parameterDl">
						    		<dt>脱敏模式：</dt>
								    	<dd style="width:200px;">
							    			<%--<span class="marginRight">
							    				<label for="runModeRadio"><input id="clustermask" type="radio" name="runMode" value="Y" />
							    				集群</label>
							    			</span>
							    			--%><span class="marginRight">
							    				<label for="runModeRadio"><input id="standalonemask"  type="radio" name="runMode" value="N" checked="checked" />
							    				单机</label>
							    			</span>
							    		</dd> 
										</dl>	
						  <!-- 2017-2-10 -->
						  	<div class="parametersSet clearfix">  
						  		<dl class="clearfix">
							    	<dt>执行：</dt>
							    	<dd>						    	 			    							    			 
						    			<span class="marginRight">				    				
						    				<label class="labelSet labelSetLast" onclick="$('.modeExecution').slideUp()"  for="no2"><input type="radio" name="executeWay" checked="checked" id="no2" value="2">手工执行</label>
						    			</span>
						    			<span class="marginRight">					    				
						    				<label class="labelSet labelSetFrist" onclick="$('.modeExecution').slideDown()" for="yes2"><input type="radio" name="executeWay"  id="yes2" value="1">定时执行</label>
						    			</span>	
						    		</dd>	    		
								</dl>
								<ul class="modeExecution" style="display:none;">	
									<li>
										<span style="margin-right:40px;">开始时间：<input id="todayDate" class="easyui-datebox" type="text" name="start_time" />
											<span class="inputRequired">*</span>
										</span>
										<span>结束时间：<input class="easyui-datebox" type="text" name="end_time" />
											<span class="inputRequired">*</span>
										</span>
									</li>
									<li>
										<label class="modeLabel" for="mouthDay" ><input id="mouthDay" type="radio" name="exec_type" value="1" />按月日执行</label>
										<label class="modeLabel" for="mouthWeek" ><input id="mouthWeek" type="radio" name="exec_type" value="2" />按月周执行</label>
										<label class="modeLabel" for="mouthTime" ><input id="mouthTime" type="radio" name="exec_type" value="3" />按时间段执行</label>
										<ul class="calendarExec">
											<li class="everyTimeExec">
										    	
									    	</li>
									    	<li  class="timeExecWf" style="display:none;">
										   		<span class="timeWf">时: </span>
										    	<span>
									    			<input class="easyui-timespinner" name="exec_time2" data-options="showSeconds:true" style="width:140px!important;height:38px;"/>  
									    			<span class="inputRequired">*</span>
									    		</span>
									    	</li>
									    	<li class="workDayWf" style="display:none;">
									    		<input name="" type="button" onclick="addWorkDay()" value="添加"/>
									    		<input name="workDays" readonly="readonly" id="workDays" type="text" value=""/>
									    		<input name="" type="button" onclick="clearWorkDay()" value="清除"/>
									    	</li>
										</ul>
										
										
										
									</li>
								</ul>		
						  	</div>	
						    <dl class="clearfix">
						    	<dt>线程数量:</dt>
						    	<dd style="width:606px">
					    			<div style="margin:14px 0 40px;width:590px!important;">
					    				<!-- <input class="easyui-slider" name="threadCount" id="threadCount" style="width:598px;" data-options="min:0,max:100,step:1,showTip:true,rule: [1,10,20,30,40,50,60,70,80,90,100]"> -->
					    				<input class="easyui-slider" name="threadCount" id="threadCount" style="width:598px;" data-options="min:1,max:15,step:1,showTip:true,rule: [1,5,10,15]">	    
					    			</div>		
						    	</dd>
						    </dl>
						    <div class="parametersSet clearfix" id="upload" style="margin-bottom:10px;">
					    		<dt>导入文件:</dt>
					    		<dd>			
									<input class="easyui-filebox" id="uploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:200px;height:30px;">
									<span style="color: #ff4f4f;"><a href="${pageContext.request.contextPath}/moban/task_template.csv" >下载模板</a></span>
								</dd>
					    	</div>
						  <!-- 2017-2-10 end-->
						    <dl class="clearfix">
						    	<dt>描述:</dt>
						    	<dd><textarea name="description" id="description" style="width:598px;"></textarea></dd>
						    </dl>
						</div>
					</div>
				</div>
			</form>
		    <div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
			</div>		
		</div>
	</div> 
	<div id="filewin"  class="easyui-window" title="算法模板" style="width:600px;height:750px;top:10px;left:10px;overflow-x:hidden;overflow-y: hidden;" data-options="modal:true,closed:true"></div>
</body>
</html>