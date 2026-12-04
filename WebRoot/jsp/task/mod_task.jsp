<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>修改执行</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	 function dde(obj){
		 $setCheck = $(obj);
				  if($setCheck.is(":checked")){
					   $(".modeExecution").show();
			      $('.easyui-datebox').datebox({    
					    required:true   
					}); 
			     
				 $('.easyui-timespinner').timespinner({     
					    required: true    
					});   
			    }else{	
			    	  $(".modeExecution").hide();
			    	$('.easyui-datebox').datebox({    
					    required:false  
					});
			    	 $('.easyui-timespinner').timespinner({     
					    required: false    
					});
			    	 
			    }
  			 }
	
	$(function(){
			
			var arrWeek=[];
			var $jie=$('<span class="nameExecWf">日:</span>'+
			    	'<span>'+
		    			'<input class="weekCalInp" type="text" name="exec_time1" id="exec_time1" />'+
			    		'<a id="calendIcon"  href="javascript:void(0);" class="operate-icon icon-calendar"></a>'+
			    		'<div class="caledarBoxW" style="display:none;">'+
			    		'<ul class="weekDayTask clearfix" id="dayValue">'+	
			    		'</ul>'+
			    		'<div class="cusButton">'+
						'<a id="confirmCaledar" href="javascript:void(0)">确认</a>'+
						'<a id="closeCaledar" href="javascript:void(0)">关闭</a>'+
						'</div>'+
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
					$(".workDayWf").hide();
					$(".timeExecWf").show();
				}
				
			 })
			 $(".labelSet").click(function(){
  				 var $setCheck=$(".labelSetFrist").children("input[name='executeWay']")
  				
  				dde($setCheck);
  			 })
  			 var $setCheck=$(".labelSetFrist").children("input[name='executeWay']")
  				
  				dde($setCheck);
		})
	//页面加载	
	$.ajaxSettings.async = false;
	var taskObj;
	
	 var index = 0;
	 var eleIds = [];//源关系
	 var secIds = [];//目标关系
	$(function(){
			
			$("#parentForm").form('reset');
		
			changeTarget();		
			changeImportDBTarget();
			var selectedArray = parent.$('#taskList').datagrid('getSelections');
			taskObj = selectedArray[0];
			$("#id").val(taskObj.id);
			$("#tgtTmpTableSpace").val(taskObj.tgtTmpTableSpace);			
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskType',
         		async: false,
         		dataType:"json",
         		success: function(data) {
					$('#taskType').combobox('select',taskObj.taskType);//默认选中第一行
					$("#taskType").combobox("loadData", data);
           		}
           	});			
			//加载类型
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskType',
         		async: false,
         		dataType:"json",
         		success: function(data) {
					$('#taskType').combobox('select',taskObj.taskType);//默认选中第一行
					$("#taskType").combobox("loadData", data);
           		}
           	});
			
			if(taskObj.executeType=='2'){
				$('#allTabDL').hide();
				$('#allTab1').attr('checked','true');
			}else{
				$('#allTabDL').show();
			}
			
			if(taskObj.taskType=='LOCALDB'){
				$("#allTabDL").show();
				$("#delTemTab").hide();
				$("#tt3").hide();
				$("#temTableSpace").hide();
				//$('#tgtTmpTableSpace1').combobox('disable');
				//$("#tgtTmpTableSpace1").attr('disabled',true);
			//	$("#tgtTmpTableSpace").attr('disabled',true);
				$("#delTable").show();
				
			}else{
				$("#delTemTab").hide();
				$("#tt3").show();
			}
			if(taskObj.taskType=='DB_TO_FILE' || taskObj.taskType=='LOCALDB'){
				$("#tt2").hide();
				$("#allTabDL").show();
				$("#fileToFileHide01,#fileToFileHide02,#fileToFileHide03").show();
				
			}else if(taskObj.taskType=='FILE_TO_FILE'){
				$("#tt2,#fileToFileHide01,#fileToFileHide02,#fileToFileHide03").hide();
			}else{
				$("#tt2,#fileToFileHide01,#fileToFileHide02,#fileToFileHide03").show();
			}
			if(taskObj.taskType=='FILE_TO_DB'){
				//$("#tt4").hide();
			}else{
				$("#tt4").show();
			}
			//5-2add
			if(taskObj.taskType=='DB_TO_FILE'){
				$("#enterDBF").show();
				$("#isGenSql").show();
				$("#isMergeFile").show();
			}else{
				$("#enterDBF,#enterDBFInput,#targetSchemas,#isGenSql,#isMergeFile").hide();
				$("#attribute3").combobox({ disabled: true });
				$("#attribute4").combobox({ disabled: true });
				$("#attribute6").combobox({ disabled: true });
				$("#attribute7").combobox({ disabled: true });
			}
			
			if(taskObj.attribute2 == "Y"){
				$("#tt2").show();
				$("#targetSchemas").show();
				$('#enterDBFInput').show();
				$("#attribute3").combobox({ disabled: false });
				$("#attribute4").combobox({ disabled: false });
				//加载目标 
				var mediaType = $("#taskType").combobox('getValue'); 
				var sourceId = taskObj.sourceId; 
				$.ajax({
					cache: true,
					type: "GET",
					url:'${pageContext.request.contextPath}/task/task/getTarget.do?mediaType=DB_TO_DB&sourceId='+sourceId,   
					async: false,
					dataType:"json",
					success: function(data) {
						//console.log(data);
						$('#attribute3').combobox('clear');
						if(data!=''){
							targetId = data[0].sourceTargetId;
							$('#attribute3').combobox('select', data[0].sourceTargetId);//默认选中第一行
							$("#attribute3").combobox("loadData", data);
						}
					}
				});
			}
			
			//源
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getSourceTargetById.do?Id='+taskObj.sourceId,
         		async: false,
         		dataType:"json",
         		success: function(data) {
					$('#sourceId').combobox('select',data[0].sourceTargetId);//默认选中第一行
					$("#sourceId").combobox("loadData", data);
					//脱敏扫描后
					$.ajax({
		         		cache: true,
		         		type: "POST",
		         		url:'${pageContext.request.contextPath}/task/task/getScanTask.do?scanTaskId='+taskObj.scanTaskId,
		         		async: false,
		         		dataType:"json",
		         		success: function(data) {
							$('#scanTaskId').combobox('select',data[0].scanTaskId);//默认选中第一行
							$("#scanTaskId").combobox("loadData", data);
		           		}
		           	});
					//算法模板
					var scanTaskId = $("#scanTaskId").combobox('getValue');
					$.ajax({
					    cache: true,
						type: "GET",
						url:'${pageContext.request.contextPath}/task/task/getAlgorithmTemplate.do?scanTaskId='+scanTaskId+"&sourceId=" +taskObj.sourceId,   //模板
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
					//目标
					$.ajax({
		         		cache: true,
		         		type: "POST",
		         		url:'${pageContext.request.contextPath}/task/task/getSourceTargetById.do?Id='+taskObj.targetId+'&mediaType='+taskObj.taskType,
		         		async: false,
		         		dataType:"json",
		         		success: function(data) {
		         			if(data[0]!=null){
								$('#targetId').combobox('select',data[0].sourceTargetId);//默认选中第一行
								$("#targetId").combobox("loadData", data);
							}
		           		}
		           	});
					//console.log(taskObj);
					//获取定时任务
					$("input[name=executeWay]:checked").bind("click",changeExecute);
					//切换脱敏类型
					$("input:radio[name='executeType']").click(function (){
						var val = $("input:radio[name='executeType']:checked").val();
						if(val=='2'){
							$('#allTabDL').hide();
							$('#allTab1').attr('checked','true');
						}else{
							$('#allTabDL').show();
						}
					});
					
					
					var executeWay = $("input[name=executeWay]:checked").val();
					if(executeWay == 1){
						$('.modeExecution').slideDown();
						$.ajax({
			         		cache: true,
			         		type: "POST",
			         		url:'${pageContext.request.contextPath}/task/task/getTimedTaskByTaskId.do?Id='+taskObj.id,
			         		async: false,
			         		dataType:"json",
			         		success: function(data) {
			         			if(data[0]!=null){
									$("#start_time").textbox("setText",data[0].start_time);
									$("#start_time").textbox("setValue",data[0].start_time);
									$("#end_time").textbox("setText",data[0].end_time);
									$("#end_time").textbox("setValue",data[0].end_time);
									$($("input[name='exec_type']")[data[0].exec_type-1]).attr("checked",true);
									$($(".modeLabel")[data[0].exec_type-1]).click();
									if(data[0].exec_type != 3){
										
										if(data[0].exec_time1.indexOf(';')>=0){
											
											$("#workDays").val(data[0].exec_time1);	
											
										}else{
											$("#exec_time1").val(data[0].exec_time1);
										}
										
										$("#exec_time2").textbox("setText",data[0].exec_time2);
										$("#exec_time2").textbox("setValue",data[0].exec_time2);
									}else{
										if(data[0].exec_type == 2)
										$("#exec_time2").textbox("setText",data[0].exec_time2);
										$("#exec_time2").textbox("setValue",data[0].exec_time2);
									}
								}
			           		}
			           	});
					}else{
						$('.modeExecution').slideUp();
					}
						
           		}
           	});
           	
           	if(taskObj.taskType=='LOCALDB'){
				var sourceId = taskObj.sourceId;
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
			//本地脱敏   
			if(taskObj.taskType=='LOCALDB'){
				$('#targetDivId').hide(); 
				$('#tgtTmpTableDivId').css('display','block');//目标或临时表空间名称
				$('#targetId').combobox('disable'); 
				//$('#targetDivId').attr("disabled",'disabled');
				$("#treeTarget").css("display","none");//目标树隐藏 
			}else{
				$('#tgtTmpTableDivId').css('display','none');
				$('#targetDivId').show(); 
				$('#targetId').combobox('enable'); 
				//$('#targetDivId').attr("disabled",'disabled');
				$("#treeTarget").css("display","block");
			}
			//源用户
			if(taskObj.taskType=='DB_TO_DB' || taskObj.taskType=='DB_TO_FILE' || taskObj.taskType=='LOCALDB'){
					$('#treeSource').tree({    
					    url:'${pageContext.request.contextPath}/task/task/getmodSourceUser.do?taskId='+taskObj.id+'&type=SOURCE',
					    animate:true
					});
			}
			//文件源
			if(taskObj.taskType=='FILE_TO_DB' || taskObj.taskType=='FILE_TO_FILE'){
				$('#treeSource').tree({    
				    url:'${pageContext.request.contextPath}/task/task/getmodSourceUser.do?taskId='+taskObj.id+'&type=SOURCE',
				    animate:true
				});
			}
			//目标用户
			if(taskObj.taskType=='FILE_TO_DB'  || taskObj.taskType=='DB_TO_DB') {
				$('#treeTarget').tree({    
				    url:'${pageContext.request.contextPath}/task/task/getDbUser.do?sourceTargetId='+taskObj.targetId+'&type=TARGET',
				    animate:true
				});
			}
			//目标用户
			if(taskObj.taskType=='DB_TO_FILE' || taskObj.taskType=='FILE_TO_FILE'){
				$('#treeTarget').tree({    
				    url:'${pageContext.request.contextPath}/task/task/getFileUrl.do?sourceTargetId='+taskObj.targetId+'&type=TARGET',
				    animate:true
				});
			}
			  var url= "${pageContext.request.contextPath}/task/task/getTaskByTaskId.do?taskId="+taskObj.id;
			  $('#parentForm').form('load',url); 	
			  var executeWay = $("input[name=executeWay]:checked").val();
			  if(executeWay == 2){
				  var $setCheck=$(".labelSetFrist").children("input[name='executeWay']")
	  				dde($setCheck);
			  }
			//用户关系
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getTaskTabOwnerReltion.do?taskId='+taskObj.id,
         		async: false,
         		dataType:"json",
         		success: function(data) {
         			//console.log("data="+data);
         			var targetId = $("#targetId").combobox('getValue');
					var tr =''
					for(var i=0;i<data.length;i++){
						eleIds[index] = data[i].sourceTabowner;
						secIds[index] = data[i].targetTabowner;
						if(taskObj.taskType!='LOCALDB'){
							tr+='<tr class="trlist" targetDbId="'+targetId+'"><td>'+data[i].sourceTabowner+'+'+data[i].targetTabowner+'</td><td><a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected')+"|"+$("#treeTarget").tree('getSelected')+'"></a></td></tr>';
						}else{
							tr+='<tr class="trlist" targetDbId="'+targetId+'"><td>'+data[i].sourceTabowner+'</td><td><a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected')+"|"+$("#treeTarget").tree('getSelected')+'"></a></td></tr>';
						}
						index++;
					}
					dispTrList(targetId);
			        $("#tt").append(tr);	
			        //console.log("回显目标ID="+targetId);		        
           		}
           	});
			//17-6-29模糊查询	
		$("#searchSourceUser").keyup(function(event){
			var value=$.trim($(this).val());		
			$("#treeSource ul li .tree-title").parent().parent('li').hide().filter(":contains('"+value+"')").show();
			
		});	
		$("#searchTargetUser").keyup(function(event){
			var value=$.trim($(this).val());		
			$("#treeTarget ul li .tree-title").parent().parent('li').hide().filter(":contains('"+value+"')").show();
			
		});	
	});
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
						$('#attribute4').combobox("loadData", data);
						$('#attribute4').combobox("select", data[0].valueField);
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
					dispTrList(targetId);										
									
					if(taskObj.taskType=='FILE_TO_DB'  || taskObj.taskType=='DB_TO_DB') {
						$('#treeTarget').tree({    
						    url:'${pageContext.request.contextPath}/task/task/getDbUser.do?sourceTargetId='+targetId+'&type=TARGET',
						    animate:true
						});
					}
					if(taskObj.taskType=='DB_TO_FILE' || taskObj.taskType=='FILE_TO_FILE'){
						$('#treeTarget').tree({    
						    url:'${pageContext.request.contextPath}/task/task/getFileUrl.do?sourceTargetId='+targetId+'&type=TARGET',
						    animate:true
						});
					}
				}
			});
		}
	
	function dispTrList(targetIdVal){
		//console.log("targetIdVal="+targetIdVal);
		//把当前目标的展示出来,非当前目标的隐藏掉
		$(".trlist").hide();//先隐藏全部
		
		$(".trlist[targetDbId="+targetIdVal+"]").show();//然后把当前目标的展示出来
	}
	
		
//保存	
function submitForm(){

		$("input[name='rebuildTarget']").attr("disabled", false);
		$("input[name='truncatetgtdata']").attr("disabled",false);
		$("input[name='executeType']").attr("disabled",false);
		var source = $("#treeSource").tree('getRoot').children;
		var releationLength=0;
		var releationArr =[];
		$(".trlist:visible").find("td:eq(0)").each(function(){
			releationArr[releationLength] = $(this).text();
			releationLength++;
		});
		//源被删除时,
		if(source.length!=releationLength){
			var sourceName='';
			for(var i=0;i<source.length;i++){
				var sourceName = source[i].text;
				var exit ='noexit';
				for(var j=0;j<releationArr.length;j++){
					if(source[i].text==releationArr[j].split("+")[0]){
						exit='yesexit';
					}
				}
				if(exit=='noexit'){
					var message = '请添加源'+sourceName;
					parent.$.messager.alert('失败', message, 'error');
					return false
				}
			}
		}
        var parent_submit_mode=$('#parent_submit_mode').val();
	 		$('#parentForm').form({ 
	           url:'${pageContext.request.contextPath}/task/task/updateByPrimaryKeySelective.do', 
	 			onSubmit: function(param){
	 				$(".trlist:hidden").remove();
	 				var arr = [];
	 				$(".trlist:visible").find("td:eq(0)").each(function(){
	 					arr.push($(this).text());
	 				});
	 				if(taskObj.status=='1' || taskObj.status=='6' || taskObj.status=='3'){
	 					parent.$.messager.alert('失败', '该状态不能修改 !', 'error');
	 					return false;
	 				}
	 				var mediaType = $("#taskType").combobox('getValue'); 
			        if(mediaType!='LOCALDB'){
						if(arr.length==0){
							parent.$.messager.alert('失败', '请添加源和目标关系 !', 'error');
							return false;
						}
						if(threadCount<1){
							parent.$.messager.alert('失败', '线程数需大于0 !', 'error');
							return false;
						}
						param.releation = arr;
			        }else{
			        	if(arr.length==0){
							parent.$.messager.alert('失败', '请添加源 !', 'error');
							return false;
			        	}
						var threadCount = $("#threadCount").val();
						if(threadCount<2){
							parent.$.messager.alert('失败', '线程数需大于1 !', 'error');
							return false;
						}
						param.releation = arr;
			        }
					var isValid = $(this).form('validate');
					if (!isValid){
						$.messager.progress('close');
					}
					return isValid;
					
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
//切换执行方式
function changeExecute(){
	var executeWay = $("input[name=executeWay]:checked").val();
	if(executeWay == 1){
		$('.modeExecution').slideDown('fast',function(){
			$.ajax({
         		cache: true,
         		type: "POST",
         		url:'${pageContext.request.contextPath}/task/task/getTimedTaskByTaskId.do?Id='+taskObj.id,
         		async: false,
         		dataType:"json",
         		success: function(data) {
         			if(data[0]!=null){
						$("#start_time").textbox("setText",data[0].start_time);
						$("#start_time").textbox("setValue",data[0].start_time);
						$("#end_time").textbox("setText",data[0].end_time);
						$("#end_time").textbox("setValue",data[0].end_time);
						$($("input[name='exec_type']")[data[0].exec_type-1]).attr("checked",true);
						$($(".modeLabel")[data[0].exec_type-1]).click();
						if(data[0].exec_type != 3){
							$("#exec_time1").val(data[0].exec_time1);
							$("#exec_time2").textbox("setText",data[0].exec_time2);
							$("#exec_time2").textbox("setValue",data[0].exec_time2);
						}else{
							if(data[0].exec_type == 2)
							$("#exec_time2").textbox("setText",data[0].exec_time2);
							$("#exec_time2").textbox("setValue",data[0].exec_time2);
						}
					}
           		}
           	});
		});
	}else{
		$('.modeExecution').slideUp();
	}
	
}
	//删除任务关系
	function delSourceTargetRelation(obj){
		var mediaType = $("#taskType").combobox('getValue'); 
		
		var tr=obj.parentNode.parentNode;
		var tbody=tr.parentNode;
		var sourceText=$(obj).attr("val").split("|");
		for(var i=0;i<eleIds.length;i++){
			if(eleIds[i]==sourceText[0][0]){
				eleIds.splice(i,1);
				break;
			}
		}
		if(mediaType!='LOCALDB'){//排除本地脱敏
			for(var i=0;i<secIds.length;i++){
				if(eleIds[i]==sourceText[1][0]){
					eleIds.splice(i,1);
					break;
				}
			}
		}
		tbody.removeChild(tr);
	}
	
function clearForm(){

	  var url= "${pageContext.request.contextPath}/task/task/getTaskByTaskId.do?taskId="+taskObj.id;
	  $('#parentForm').form('load',url); 
	//目标
	$.ajax({
     	cache: true,
     	type: "POST",
     	url:'${pageContext.request.contextPath}/task/task/getSourceTargetById.do?Id='+taskObj.targetId+'&mediaType='+taskObj.taskType,
     	async: false,
     	dataType:"json",
     	success: function(data) {
     		if(data[0]!=null){
				$('#targetId').combobox('select',data[0].sourceTargetId);//默认选中第一行
				$("#targetId").combobox("loadData", data);
			}
       	}
     });
	$("#tt").empty();
	//用户关系
	$.ajax({
       		cache: true,
       		type: "POST",
       		url:'${pageContext.request.contextPath}/task/task/getTaskTabOwnerReltion.do?taskId='+taskObj.id,
       		async: false,
       		dataType:"json",
       		success: function(data) {
       			//console.log("data="+data);
       			var targetId = $("#targetId").combobox('getValue');
			var tr =''
			for(var i=0;i<data.length;i++){
				eleIds[index] = data[i].sourceTabowner;
				secIds[index] = data[i].targetTabowner;
				if(taskObj.taskType!='LOCALDB'){
					tr+='<tr class="trlist" targetDbId="'+targetId+'"><td>'+data[i].sourceTabowner+'+'+data[i].targetTabowner+'</td><td valign="bottom" align="center"><a class="operate-icon icon-close" href="javascript:;" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected')+"|"+$("#treeTarget").tree('getSelected')+'"></a></td></tr>';
				}else{
					tr+='<tr class="trlist" targetDbId="'+targetId+'"><td>'+data[i].sourceTabowner+'</td><td valign="bottom" align="center"><a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected')+"|"+$("#treeTarget").tree('getSelected')+'"></a></td></tr>';
				}
				index++;
			}
	        $("#tt").append(tr);	
	        //console.log("回显目标ID="+targetId);		        
			dispTrList(targetId);	
         		}
         	});
}
	//任务关系
	function addSourceTargetRelation(){
		var leftText = $('#treeSource').tree('getSelected');
		var rightText = $("#treeTarget").tree('getSelected');
		var $table = $("#tt");
		//获取目标ID
		var targetId = $("#targetId").combobox('getValue');
		var retrue=false;
		var mediaType = $("#taskType").combobox('getValue'); 
		if(mediaType!='LOCALDB'){//判断脱敏类型
			if(!leftText){
				$.messager.alert('提示信息', '请选择源用户', 'warning');
				return false;
				}
			if(!rightText){
				$.messager.alert('提示信息', '请选择目标用户', 'warning');
				return false;
			}
			
			if(leftText.whetherRoot){//树形是根节点
				return;
			}
			if(rightText.whetherRoot){
				return;
			}
		    $table.find(".trlist:visible").each(function(i){
				if($(this).find("td").eq(0).text().split("+")[0]==leftText.text){
					$.messager.alert('提示信息', '不能重复添加', 'warning');
					retrue=true;
					return false;
				}
			});
		    if(!retrue){
			    eleIds[index] = leftText.text;
			    secIds[index] = rightText.text;
				var tr = '<tr class="trlist" targetDbId="'+targetId+'"><td>'+leftText.text+'+'+rightText.text+'</td><td valign="bottom" align="center">'+'<a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected').text+"|"+$("#treeTarget").tree('getSelected').text+'"></a>'+'</td></tr>';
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
		        var tr = '<tr class="trlist" targetDbId="'+targetId+'"><td>'+leftText.text+'</td><td valign="bottom" align="center">'+'<a href="javascript:;" class="operate-icon icon-close" onclick="delSourceTargetRelation(this)" val="'+$("#treeSource").tree('getSelected').text+'"></a>'+'</td></tr>';
		        $table.append(tr);
		        index =index+1;
		    }
	    }
	}
	
	function changeInputDB(typestr){
		if(typestr == "show"){
			$("#tt2").show();
			$("#targetSchemas").show();
			$('#enterDBFInput').show();
			$("#attribute3").combobox({ disabled: false });
			$("#attribute4").combobox({ disabled: false });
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
					if(data!=''){
						targetId = data[0].sourceTargetId;
						$('#attribute3').combobox('select', data[0].sourceTargetId);//默认选中第一行
						$("#attribute3").combobox("loadData", data);
					}
				}
			});
		}else{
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
			//var exec_time2 =$("#exec_time2").val();
			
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
		<div id="addExecutive" data-options="modal:true,closed:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:false" >
		<form id="parentForm" method="post" enctype="multipart/form-data">
		<input class="easyui-validatebox" type="text" name="id" id="id" style="display: none;"/>	
			<div class="tmcpLayout">    
			    <div class="paeameterBox clearfix">
					<div class="parametersSet clearfix">     
					    <dl class="clearfix parameterDl">
					    	<dt>类型:</dt>
					    	<dd>
								<input id="taskType" name="taskType" class="easyui-combobox"
								 	data-options="valueField:'code',textField:'value'" readonly="readonly" /> 
				    		</dd>
					    </dl>
					    <dl class="clearfix parameterDl">
					    	<dt>任务名:</dt>
					    	<dd>
				    			<input class="easyui-validatebox" type="text" readonly="readonly"   id="taskName" name="taskName" data-options="required:true" >
				    			<span class="inputRequired">*</span>
				    		</dd>
					    </dl>
					</div>
					<div class="parametersSet clearfix">
					    <dl class="clearfix parameterDl">
					    	<dt>源:</dt>
					    	<dd>
								<input id="sourceId" class="easyui-combobox" name="sourceId" 
									data-options="valueField:'sourceTargetId',textField:'name'" readonly="readonly"/> 
				    		</dd>
					    </dl>
					    <div id="targetDivId" class="parameterDl">
					     <dl class="clearfix">
					    	<dt>目标:</dt>
					    	<dd>
								<input id="targetId" class="easyui-combobox targetComboxSelect" name="targetId" 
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
									data-options="valueField:'scanTaskId',textField:'scanTaskName'" readonly="readonly"/> 
								<span class="inputRequired">*</span>
			    			</dd>
					    </dl>
					     <dl class="clearfix parameterDl">
					    	<dt>算法模板:</dt>
					    	<dd>
				    			<input class="easyui-combobox" type="text" id="templateId" name="templateId"
				    				data-options="valueField:'templateId',textField:'templateName'" /> 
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
					    				data-options="valueField:'code',textField:'value'"  /> 
					    				&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
					    		</dd>
					    		
						    </dl>						    
					    </div>
					  <div class="parametersSet clearfix">
						    <dl class="clearfix">
						    	<dt>&nbsp</dt>
						    	<dd style="width:606px">
									<div class="clearfix">
										<table border="0">
											<tr>
												<td><input id="searchSourceUser"  class="easyui-validatebox" type="text" placeholder="请输入查询内容"/></td>
												<td><input id="searchTargetUser"  class="easyui-validatebox" type="text" placeholder="请输入查询内容"/></td>
											</tr>
											<tr>
												<td style="border:1px solid #dadada;margin-rigth:20px;">
													<ul id="treeSource" style="height:300px;overflow:auto;width:278px;"></ul>
												</td>
												<td style="border:1px solid #dadada">
													<ul id="treeTarget" style="height:300px;overflow:auto;width:278px;"></ul>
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
					    				<input type="radio" id="rebuildTarget1" name="rebuildTarget" id="yes" value="Y">
					    				<label for="yes">是</label>
					    			</span>
					    			<span class="marginRight">
					    				<input type="radio" id="rebuildTarget2" name="rebuildTarget" id="no" value="N">
					    				<label for="no">否</label>
					    			</span>
					    		</dd>
						    </dl>
						    <dl class="clearfix parameterDl">
						    	<dt>是否清除目标表数据：</dt>
						    	<dd style="width:240px;">
					    			<span class="marginRight">
					    				<input type="radio" name="truncatetgtdata" id="truncatetgtdata1" value="1">
					    				<label for="yes">是</label>
					    			</span>
					    			<span class="marginRight">
					    				<input type="radio" name="truncatetgtdata" id="truncatetgtdata2" value="2">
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
							    </dl>	-->						    
							    <dl class="clearfix parameterDl">
							    	<dt>是否跳过脏数据：</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input type="radio"  name="skipDirtyData" id="skipDirtyData1" value="Y">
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
						    				<input type="radio"  name="isSysCount" id="isSysCount1" value="Y">
						    				<label for="yes">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio" name="isSysCount" id="isSysCount2" value="N">
						    				<label for="no">否</label>
						    			</span>
						    		</dd>
							    </dl>
							     <div id="fileToFileHide02">
							     <dl id="tt3" class="clearfix parameterDl">
							    	<dt>只执行脱敏：</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input type="radio" name="executeType" id="executeType1" value="1">
						    				<label for="yes1">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio" name="executeType" id="executeType2" value="2">
						    				<label for="no1">否</label>
						    			</span>
						    		</dd>
							    </dl>							    
	  							 <dl class="clearfix parameterDl" id="allTabDL">
							    	<dt>是否抓全部表：</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input type="radio" name="allTab" id="allTab1" value="Y">
						    				<label for="yes1">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio" name="allTab" id="allTab2" value="N">
						    				<label for="no1">否</label>
						    			</span>
						    		</dd>
							    </dl>							    								    
							   <!--  <dl id="delTemTab" class="clearfix parameterDl"> -->
							      <dl class="clearfix parameterDl"  id="delTable" style="display:none;" >
							    	<dt>删除临时表：</dt>
							    	<dd style="width:240px;">
						    			<span class="marginRight">
						    				<input type="radio" name="dropTmp" id="dropTmp1" value="Y">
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
					    				<label for="enterDBFRadio"><input id="isGenSqlRadio" type="radio" name="attribute7" value="Y" />
					    				是</label>
					    			</span>
					    			<span class="marginRight">
					    				<label for="enterDBFRadioNo"><input id="isGenSqlRadioNo"  type="radio" name="attribute7" value="N" checked="checked" />
					    				否</label>
					    			</span>
					    		</dd>
						    </dl>
						    <!-- 目标文件是否合并 -->
						    <dl class="clearfix parameterDl" id="isMergeFile">
						    	<dt>是否合并目标文件：</dt>
						    	<dd style="width:240px;">
					    			<span class="marginRight">
					    				<label for="isMergeFileRadio"><input id="isGenSqlRadio" type="radio" name="attribute6" value="Y" />
					    				是</label>
					    			</span>
					    			<span class="marginRight">
					    				<label for="isMergeFileRadioNo"><input id="isGenSqlRadioNo"  type="radio" name="attribute6" value="N" checked="checked" />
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
						  </div>						  
						 <!--  <div class="parametersSet clearfix">		
							    <dl class="clearfix parameterDl">
							    	<dt>是否跳过临时表：</dt>
							    	<dd>
						    			<span class="marginRight">
						    				<input type="radio" name="skipTmptab" id="skipTmptab1" value="Y">
						    				<label for="yes">是</label>
						    			</span>
						    			<span class="marginRight">
						    				<input type="radio" name="skipTmptab" id="skipTmptab2" value="N">
						    				<label for="no">否</label>
						    			</span>
						    		</dd>
							    </dl>					      
							</div>-->	
							<!-- 2017-2-10 -->
					  	<div class="parametersSet clearfix">  
					  		<dl class="clearfix">
					  			<dt>脱敏模式：</dt>
								    	<dd >
							    			<%--<span class="marginRight">
							    				<label for="runModeRadio"><input id="clustermask" type="radio" name="runMode" value="Y" />
							    				集群</label>
							    			</span>
							    			--%><span class="marginRight">
							    				<label for="runModeRadio"><input id="standalonemask"  type="radio" name="runMode" value="N" checked="checked" />
							    				单机</label>
							    			</span>
							    		</dd> 
						    	<dt>执行：</dt>
						    	<dd>
						    		<span class="marginRight">
					    				
					    				<label class="labelSet labelSetLast"  for="no2"><input type="radio" name="executeWay" id="no2" value="2">手工执行</label>
					    			</span>
					    			 <span class="marginRight">
					    				
					    				<label class="labelSet labelSetFrist" for="yes2"><input type="radio" name="executeWay" checked="checked" id="yes2" value="1">定时执行</label>
					    			</span>
					    			
					    		</dd>	    		
							</dl>
						 	<ul class="modeExecution" style="display:none;">	
								<li>
									<span style="margin-right:40px;">开始时间：<input class="easyui-datebox" type="text" id="start_time" name="start_time" />
										<span class="inputRequired">*</span>
									</span>
									<span>结束时间：<input class="easyui-datebox" type="text" name="end_time" id="end_time"  />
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
								    			<input class="easyui-timespinner" id="exec_time2" name="exec_time2" data-options="showSeconds:true" style="width:140px!important;height:38px"/>  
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
					  <!-- 2017-2-10 end-->
						    <dl class="clearfix">
						    	<dt>线程数量:</dt>
						    	<dd style="width:606px">
					    			<div style="margin:14px 0 40px;width:590px!important;">
					    				<!-- <input class="easyui-slider" name="threadCount" id="threadCount" style="width:598px;" data-options="min:0,max:100,step:1,showTip:true,rule: [1,10,20,30,40,50,60,70,80,90,100]"> -->
					    				<input class="easyui-slider" name="threadCount" id="threadCount" style="width:598px;" data-options="min:1,max:15,step:1,showTip:true,rule: [1,5,1015]">	    
					    			</div>		
						    	</dd>
						    </dl>			
						     <div class="parametersSet clearfix" id="upload" style="margin-bottom:10px;">
					    		<dt>导入文件:</dt>
					    		<dd>			
									<input class="easyui-filebox" id="uploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:200px;height:30px;">
									<span style="color: #ff4f4f;">(请上传文本类型文件)</span>
								</dd>
					    	</div>				
						    <dl class="clearfix">
						    	<dt>描述:</dt>
						    	<dd><textarea name="description" id="description" style="width:598px;"></textarea></dd>
						    </dl>
						</div>
				</form>
			</div>
		    <div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
				<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
			</div>		
		</div>
	<div id="filewin"  class="easyui-window" title="算法模板" style="width:600px;height:750px;top:10px;left:10px;overflow-x:hidden;overflow-y: hidden;" data-options="modal:true,closed:true"></div>	
</body>
</html>