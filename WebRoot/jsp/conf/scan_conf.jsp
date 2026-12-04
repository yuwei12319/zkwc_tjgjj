<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";


String fristTag =  request.getParameter("fristTag");


fristTag = (null == fristTag?"1":fristTag);
System.out.println("fristTag=:"+fristTag);

%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>扫描策略</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript">
		$.ajaxSettings.async = false;//设置为同步
		var taskStatusMap= getmap("scanRunStatus");//获取数据字典参数对应的值
		var methodMap=getmap("method");
		var scanResultsdata = [];
		var flag = false;
		
		var busFlag = '';//add添加  update修改
		
		var fristTag1 = '';//1第一次进入，2第二次进去
		
		//fristTag = (null ==  fristTag ? "2" :fristTag);
		
		<% if(fristTag.equals("1")){%>
		   	fristTag1 = '1';
		 <%}else{%>
		   	fristTag1 = '2';				
		 <%}%>
		
		var temp = new Array(); 
		
		//校验
		$.extend($.fn.validatebox.defaults.rules, {
			number: {
				validator: function (value, param) {
					return /^\+?(0|[1-9][0-9]*)$/.test(value);
				},
				message: '请输入数字'
			},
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
			},
			description:{
				validator: function(value, param){
					return  300 >= value.length;
				},
				message: '输入内容不能超过300个字符'
			}
		});
	//初始化按钮
	function initButton(index,row){
		$("#pause").linkbutton("enable");
		$("#cease").linkbutton("enable");
		$("#resetRun").linkbutton("enable");
		$("#run").linkbutton("enable");
	}
	//任务状态按钮处理
	function toggleButton(index,row){
		if(row.status=='0'){//初始化
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
		}
		if(row.status=='1'){//执行中
		//	$("#pause").linkbutton("disable");
		//	$("#cease").linkbutton("disable");
			$("#resetRun").linkbutton("disable");
			$("#run").linkbutton("disable");
		}
		if(row.status=='2'){//失败
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			$("#run").linkbutton("disable");
		}
		if(row.status=='3'){//成功
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
			//$("#run").linkbutton("disable");
			
		}
		if(row.status=='4'){//暂停
			$("#pause").linkbutton("disable");
			$("#prement").linkbutton("disable");
		}
		if(row.status=='5'){//停止
			$("#pause").linkbutton("disable");
			$("#cease").linkbutton("disable");
		}		
	}
		$(function(){
			$("#filterNameWUserTb").keyup(function(event){
				var value=$.trim($(this).val());	
				$("#owers label").hide().filter(":contains('"+value+"')").show();
			});
			$("body").on("dblclick","li.ot",function(){
				var otValArr = $(this).attr("ot");
				var scanTaskId = $("#scanTaskId").val();
				var html = "";
				$(scanResultsdata).each(function(){
					var singleArr = this.split("&");
					if(otValArr==singleArr[0]){
						html  = html + singleArr[1];
						html  = html +"<br/>";
					}
				});
				$("#ownerShow").text(otValArr);
				$("#tabNameShow").html(html);		
				$('#liDetail').window({    
				    width:450,
				    height:400,    
				    title:'表详情',
				    inline:true,
				    modal:true,
				    maximizable:false,
				    minimizable:false,
				    collapsible:false
				});
				$("#liDetail").css("visibility","visible");
			});
			/*表格数据的显示*/
			$('#dg').datagrid({
				url:'${pageContext.request.contextPath }/task/scan/getScanConfList.do',    
				checkOnSelect: true,
				singleSelect:false,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
			    	{field:"ck",checkbox:"true",width:100},
					{field:'scanTaskId',title:'id',width:120,hidden:true},
					{field:'scanTaskName',title:'配置名称',width:180,sortable:true},
					{field:'sourceId',title:'源id',width:120,hidden:true},
					{field:'sourceName',title:'数据源',width:180,sortable:true},
					{field:'templateName',title:'模板',width:120,sortable:true},
					{field:'threadCount',title:'并行线程数',width:120,sortable:true,align:'center'},
					{field:'scanNo',title:'任务编号',width:120,sortable:true,align:'center'},
					{field:'templateId',title:'模板id',width:120,hidden:true},
					{field:'tabowners',title:'扫描用户',formatter:usericon,width:100,sortable:true,align:'center'},
					{field:'createName',title:'操作员',width:100,sortable:true,align:'center'},
					{field:'status',title:'任务状态',width:120,sortable:true,align:'center',formatter:function(value,row,index){return '<a style="cursor:pointer;" onclick=lookStatus(\''+row.scanTaskId+'\',\''+row.scanTaskName+'\')>'+taskStatusMap.get(value)+'</a>';}},
					{field:'scanWay',title:'方式',width:80,formatter:function(value,row,index){return methodMap.get(value);},sortable:true,align:'center'},
					{field:'startDate',title:'开始时间',width:210,sortable:true,align:'center'},
					{field:'endDate',title:'结束时间',width:210,sortable:true,align:'center'},
					{field:'execuProgress',title:'执行时长',width:100,formatter:function(value,row,index){return timeformation(value);},sortable:true,align:'center'},
					{field:'view',title:'查看结果',formatter:view,width:100,align:'center'},
					{field:'operate',title:'操作',formatter:operate,width:250,align:'center'},
					{field:'impInfo',title:'导入信息',formatter:impInfo,width:100,align:'center'},
					{field:'errorinfo',title:'错误信息',formatter:errorinfo,width:120,align:'center'}
			    ]],    
				toolbar:"#tb",
		    	onSelect : function(index,row){
		    		initButton(index,row);
		    		toggleButton(index,row)
		    		
		    	}
			});
			//加载'添加扫描'的下拉菜单
			loadCombos();
			//查询
			$("#search").click(function(){
				var url='${pageContext.request.contextPath}/task/scan/getScanConfList.do?'+$("#myform").serialize();
				$('#dg').datagrid({url:url});
			});
			//创建扫描
			$('#addScan').bind('click', function(){
				fristTag1='2';
				busFlag = 'add';
				$(".dataSize").hide();
				$(".dataSize2").hide();
				$('#addAutoScan').window({    
				    width:800,    
				    height:420,
				    title:'创建扫描',
				    constrain:true,
				    inline:true,
				    shadow:true,    
				    modal:true,
				    closed:false
				});
				$(".dataSize").show();
				$(".dataSize2").show();
				$('.matchNum02').hide();
				$(".startEndDataSize").hide();
				$(".matchNum01").show();
				$("#upload").hide();
				$("#no2").attr('checked',true);
				$('.modeExecution').slideUp();
				$(".calendarExec .everyTimeExec").empty();
				$("#dayValue").empty();
				$(".timeExecWf").hide();
				//zxs add 
				$('#matchCount,#part').attr('checked',true);
				$('#total,#matchProportion').attr('checked',false);
				//zxs add end
				$("[name=tabowners]:checkbox").parent().remove();
			  	$('#addAutoScanForm').form('reset');
			  	$(".clearDIV").empty();
			  	$('#tableOwers').show();
			  	$("#recordScan").show();
			  	$('#parent_submit_mode').val("add");
			  	$('#name').validatebox({readonly:false});//让名称可以编辑
			  	$("#addTemplate").combobox('readonly',false);
				$('#jilupipei,#wanquanpipei,#mohupipei').attr("disabled",false);
				$('#jilupipei').attr('checked',true);
				$("#tableHide").hide();
		      	$('#addAutoScan').window('open');
		      	$('#addAutoScan').window('center');
		      	//zxs 2017-1-19 add
		      	//新增弹开默认匹配字段窗口隐藏
		      	$('#matchingColnamesTextarea').val('');
				$('#matchingColnamesDiv').hide();
				$('textarea[name="matchingColnames"]').validatebox('disableValidation');
				//$('input[name="scanRate"]').attr('value','45');
				//zxs 2017-1-19 add end
			});
			
			//针对按表匹配的移除事件
			$("body").on("click","a.closeBtn",function(event) {
				var liObj = $(this).closest("li");
				$(this).closest("li").remove();
				var idInfo = $(liObj).attr("ot").split("-");
				var tmpArr = [];
				$.each(scanResultsdata,function(index,item){  
		            // index是索引值（即下标）   item是每次遍历得到的值；
		            var tmp = item.split("&");
		            if(!(tmp[0]==idInfo[0])){
		            	tmpArr.push(item);
		            }
		     	});
				scanResultsdata=tmpArr;
			});
			
			
			
			$("#tb").bind("keydown",function(e){
			　　// 兼容FF和IE和Opera
			　　var theEvent = e || window.event;
			　　var code = theEvent.keyCode || theEvent.which || theEvent.charCode;
			　　 if (code == 13) {
			　　//回车执行查询
			　　$("#search").click();
			　　}
			});
			
			
		});
		//提交表单
		function submitForm(){
			//debugger;
			//zxs 2017-1-24 add
			var matchType = $('input[name="businessType"]:checked').val();
			if(matchType==2||matchType==3){
				var flag = checkIsColumnMatching();
				if(flag==1){
					$.messager.alert('提示','字段名中不能包含"&或,"','info');
					return;
				}
				if(flag==2){
					$.messager.alert('提示','请至少输入一个字段','info');
					return;
				}
			}
			
			//zxs 2017-1-24 add end 
			if($('#addSource').val()==""){
				$.messager.alert('失败', "数据源不能为空", 'error');
				return;
			}
			if($('#addTemplate').val()==""){
				$.messager.alert('失败', "模板不能为空", 'error');
				return;
			}
			//180628判断记录匹配的前后数据量判断
			var checkafter=$("input[name='attribute4']:checked").val();
			//1前 ;2后 ;3随机 ;4选择
			if(checkafter==2){
			   var checksource=$('#addSource').val();
			   var url="${pageContext.request.contextPath}/task/scan/checkAfterConfig.do?sourceId="+checksource;
			   $.post(url,function(data){
			      if(data.success){
			      }else{
			         $.messager.alert('失败', data.message+"不支持最后查询", 'error');
			         return;
			      }
			   },"json");
			}
			var parent_submit_mode=$('#parent_submit_mode').val();
	        var url="";
	        $("#scanResultsdata").val(scanResultsdata);
	        if("add"==parent_submit_mode){
				url="${pageContext.request.contextPath}/task/scan/addScanConfig.do";
	        }
	        if("update"==parent_submit_mode){
	        	var flag=false;
	        	var errorMessage='';
				$.ajax({
					cache: true,
			        type: "POST",
			        url:"${pageContext.request.contextPath}/task/scan/getTaskByscanTaskId.do?scanTaskId="+$('#scanTaskId').val(),
			        dataType:"json",
			        success: function(data) {
			        	//if(data.count!=0){//有执行中或者已经脱敏的任务
			        	//	errorMessage="任务已在脱敏任务中,不可编辑";
			        	//	flag=true;
			        	//}
			        	if(data.runningNum !=0){
			        		errorMessage="任务正在执行中,不可编辑";
			        		flag=true;
			        	}
			        }
				});
				if(flag){
					$.messager.alert('失败', errorMessage, 'error');
					return false;
				}
	        	url="${pageContext.request.contextPath}/task/scan/editScanConfig.do";
	        }
			$('#addAutoScanForm').form('submit',{ 
	            url:url, 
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
							$('#dg').datagrid('reload');
							$('#addAutoScan').window('close');
					}
					else{
					     $.messager.alert('失败', json.message, 'error');
					}
				}    
		 });
		}
		//重置
		function clearForm(){
			if('update'==$('#parent_submit_mode').val()){
				edit($('#scanTaskId').val(),0);
			}else{
				$("[name=tabowners]:checkbox").parent().remove();
				$('#addAutoScanForm').form('reset');
			}
		}
		
		//编辑
		function edit(scanTaskId,status){
		//	alert(scanTaskId);
		
		fristTag1=1;
		busFlag = 'update';
			var templateId ;
			$('#addAutoScan').window({    
			    width:800,    
			    height:420,
			    title:'编辑',
			    constrain:true,
			    inline:true,
			    shadow:true,    
			    modal:true,
			    closed:false
			});
			$("#upload").hide();
			$("#recordScan").hide();
			$('#matchingColnamesDiv').hide();
			$("#addTemplate").combobox('readonly',false);
			$('#parent_submit_mode').val("update");
			$("#uploadID").filebox('clear');
			var url= "${pageContext.request.contextPath}/task/scan/getScanTaskByScanId.do?scanTaskId="+scanTaskId;
			$('#name').validatebox({readonly:true});//锁住名称,不允许修改
			$('#addAutoScan').window('open');
			$('#addAutoScan').window('center');
			$(".clearDIV").empty();
			
			
			
			$('#addAutoScanForm').form({
				onLoadSuccess:function(data){
					var owner=data.tabowners;
					var towners=owner.split(',');
					
				    for(var i=0;i<towners.length;i++){
				    	temp.push($.trim(towners[i]));
					} 
					var scanType=data.scanType;
					var status = data.status;
					var businessType = data.businessType;
					var scanWay = data.scanWay;
					var timeOrRun = data.attribute2;
					if(scanWay=='2'){
						$("#addTemplate").combobox('readonly',true);
						templateId = data.templateId;
					}else{
						$("#addTemplate").combobox('readonly',false);
						templateId = data.templateId;
					}
					/**
					 
					if(status == 0){
						//$("#addTemplate").combobox('readonly',false);
						$("#mohupipei").attr("disabled",false);
						$("#wanquanpipei").attr("disabled",false);
						$("#jilupipei").attr("disabled",false);
					}else{
						$("#addTemplate").combobox('readonly',true);
						
						if(businessType == 1){
							$("#wanquanpipei").attr("disabled",true);
							$("#mohupipei").attr("disabled",true);
						}else if(businessType == 2){
							$("#jilupipei").attr("disabled",true);
							$("#mohupipei").attr("disabled",true);
						}else if(businessType == 3){
							$("#wanquanpipei").attr("disabled",true);
							$("#jilupipei").attr("disabled",true);
						}
					}
					* */
					if(1==timeOrRun){//定时
						$('.modeExecution').slideDown();
						$.ajax({
			         		cache: true,
			         		type: "POST",
			         		url:'${pageContext.request.contextPath}/task/scan/getScanTimedVoByTaskId.do?Id='+scanTaskId,
			         		async: false,
			         		dataType:"json",
			         		success: function(data2) {
			         			if(data2[0]!=null){
									$("#todayDate").textbox("setText",data2[0].start_time);
									$("#todayDate").textbox("setValue",data2[0].start_time);
									$("#endTime").textbox("setText",data2[0].end_time);
									$("#endTime").textbox("setValue",data2[0].end_time);
									$($("input[name='exec_type']")[data2[0].exec_type-1]).attr("checked",true);
									$($(".modeLabel")[data2[0].exec_type-1]).click();
									if(data2[0].exec_type != 3){
										$("#exec_time1").val(data2[0].exec_time1);
										$("#exec_time2").textbox("setText",data2[0].exec_time2);
										$("#exec_time2").textbox("setValue",data2[0].exec_time2);
									}else{
										if(data2[0].exec_type == 2)
										$("#exec_time2").textbox("setText",data2[0].exec_time2);
										$("#exec_time2").textbox("setValue",data2[0].exec_time2);
									}
								}
			           		}
			           	});
					}else{
						$('.modeExecution').slideUp();
					}
					//zxs add 2017-1-19
					if(data.businessType==3||data.businessType==2){
						
						$('#matchingColnamesTextarea').val('');
						$("#tableHide").hide();
						$('#matchingColnamesDiv').show();
						$('#matchingColnamesTextarea').val(data.matchingColnames);
						$.ajax({
							type:"get",
					        url:"${pageContext.request.contextPath}/task/scan/getScanedColumnAndTemplate.do",
					        data:{scanTaskId:scanTaskId,templateId:data.templateId},
					        dataType:"json",
					        success: function(data) {
					        	//获取模板下的所有敏感匹配项和名称
					        		var html = "";
					        		$(data.elementIdAndName).each(function(){
								       html +=  '<option value="'+this.elementId+'">'+this.elementName+'</option>' ;
								    });
					        	//获得所有行	
							        $(data.columnsAndElementId).each(function(i,ce){
							        	var obj = "<dl class=\"clearfix\" ><dt>&nbsp;</dt><dd class=\"mathInputSel\">"
									    	+"<input id='in"+i+"' value = \"\" type=\"text\" name=\"parameterName\"><select id='se"+i+"' name=\"parameterType\"></select><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>"
									    	+"	</dd></dl>";
									    $(".clearDIV").append(obj);
									    $('#in'+i+'').val(ce.columnName);
									    $('#se'+i+'').append(html);
									    var template = $('#se'+i+'').find("option");
										$(template).each(function(){
											var t =$(this).val();
											if(t==ce.elementId){
												$(this).attr("selected","selected");
											}
										});
										
							        });
					        },
					        error:function(){
					       		$.messager.alert('失败', json.message, 'error');
					        }
						});
						
					}//'扫描业务类型:1部分数据匹配数;2通过列名全匹配扫描;3通过列名模糊匹配扫描;4,全表匹配数;5全表匹配率;6部分数据匹配率;7按字段注释信息匹配'
					if(data.businessType==1||data.businessType==4||data.businessType==5||data.businessType==6){
						$('#jilupipei').attr('checked',true);
						if(data.businessType==4){
							$('#total,#matchCount').attr('checked',true);
							$('#part,#matchProportion').attr('checked',false);
							$("#partValue").val("100");
							$('#matewf02Value').slider('setValue','40');
							$('.matchNum01').show();
							$('.matchNum02').hide();
							$('.dataSize').hide();
							$('.dataSize2').hide();
							$(".startEndDataSize").hide();
							
						}
						if(data.businessType==5){
							$('#total,#matchProportion').attr('checked',true);
							$('#part,#matchCount').attr('checked',false);
							$('#matchCountValue').val("40");
							$("#partValue").val("100");
							$('.matchNum01').hide();
							$('.matchNum02').show();
							$('.dataSize').hide();
							$('.dataSize2').hide();
							$(".startEndDataSize").hide();
						}
						if(data.businessType==1&&data.scanRate==-1){
							$('#part,#matchCount').attr('checked',true);
							$('#total,#matchProportion').attr('checked',false);
							$('#matewf02Value').slider('setValue','40');
							$('.matchNum01').show();
							$('.matchNum02').hide();
							$('.dataSize').show();
							$('.dataSize2').show();
						}
						
						if(data.businessType==6&&data.scanNumber==-1){
							$('#part,#matchProportion').attr('checked',true);
							$('#total,#matchCount').attr('checked',false);
							$('#matchCountValue').val("40");
							$('.dataSize').show();
							$('.dataSize2').show();
							$('.matchNum01').hide();
							$('.matchNum02').show();
						}
						$('#matchingColnamesTextarea').val('');
						$('#matchingColnamesDiv').hide();
						$("#recordScan").show();
						$("#tableHide").hide();
						
						
						if(data.attribute4==4){
							$('.dataSize2').hide();
							$('.startEndDataSize').show();
						}else{
							$('.dataSize2').show();
							$('.startEndDataSize').hide();
						}
						
						if(data.businessType==4 || data.businessType==5){
							$('.dataSize2').hide();
							}
						
					}
					if(data.businessType==7){
						$("#upload").hide();	
					}
					if(scanType==2){//如果是文件,隐藏表拥有者
	   					$("[name=tabowners]:checkbox").attr("checked", false);
						$('#tableOwers').hide();
						$("#recordScan").show();
	   					return;
	   				}
	   				var scanMethod=data.attribute1;
	   				if(1==scanMethod){//按用户扫描
	   					$("#filterNameWUserTb").val("");
						$('#tableOwers').show();//显示表拥有者
						//alert('显示表拥有者1');
		   				$.ajax({
		   					type:"POST",
					        url:"${pageContext.request.contextPath}/task/scan/getScanedUsers.do?sourceId="+data.sourceTargetId+1,
					        dataType:"json",
					        success: function(data) {
					        	$("[name=tabowners]:checkbox").parent().remove();
					        	for(var i=0;i<data.length;i++){
					        		$('#owers').append('<label for="auth0'+i+'"><input name="tabowners" id="auth0'+i+'" value="'+data[i]+'" title="'+data[i]+'" type="checkbox" /><a title="'+data[i]+'" style=\'text-decoration:none;\'>'+data[i]+'</a></label>');
					        		String.prototype.trim=function(){return this.replace(/(^\s*)|(\s*$)/g,"");}  //解决ie8下trim()不起作用
					        		if (!Array.prototype.indexOf)
										{
										  Array.prototype.indexOf = function(elt /*, from*/)
										  {
										    var len = this.length >>> 0;
										
										    var from = Number(arguments[1]) || 0;
										    from = (from < 0)
										         ? Math.ceil(from)
										         : Math.floor(from);
										    if (from < 0)
										      from += len;
										
										    for (; from < len; from++)
										    {
										      if (from in this &&
										          this[from] === elt)
										        return from;
										    }
										    return -1;
										  };
										}
					        		if(temp.indexOf($.trim(data[i]))!=-1){
										$('#auth0'+i).attr('checked',true);	
						        	}
							    }
					       },
					        error:function(){
					       		$.messager.alert('失败', json.message, 'error');
					        }
		   				});
	   				}else if(2 == scanMethod){//按表扫描
	   					$("#filterNameWUser").val("");
						$("#filterNameW").val("");
	   					scanResultsdata=[];
						
	   					//alert(123);
	   					$(".checkListBox").empty();
						$("[name=tabowners]:checkbox").attr("checked", false);
						$('#tableOwers').hide();
						$("#tableHide").show();
						$.ajax({
							type: "get",
							url:'${pageContext.request.contextPath}/task/scan/queryScanTables.do',  
							data: {scanTaskId:scanTaskId},
							dataType:"json",
							success: function(datasource){
							$.each(datasource,function(index,item){
								scanResultsdata.push(item);
							});
							var owners = owner.split(',');
							$.each(owners,function(index,item){
								$(".checkListBox").append("<li class='ot' ot='"+item+"'><span class='frontVal'>"+item+"</span>"
									+
									"<a href='javascript:void(0);' class='closeBtn operate-icon icon-close'></a></li>");
									$(".choseSelect option:selected").attr("selected",false);
							});
							}
						});
						//alert(666);
						//queryAllUsers(data.sourceTargetId);
	   				}else if(3==scanMethod){//文件上传扫描
						$("[name=tabowners]:checkbox").attr("checked", false);
						scanResultsdata=[];
						$(".checkListBox").empty();	
						$('#tableOwers').hide();
						$("#tableHide").hide();
						$("#upload").show();	   					
	   				}
			
				}
			});
			$('#addAutoScanForm').form('load',url);
			//切换扫面方式
			$("input:radio[name='scanWay']").click(function (){
				var val = $("input:radio[name='scanWay']:checked").val();
				if(val=='2'){
					$("#addTemplate").combobox('select',templateId);
					$("#addTemplate").combobox('readonly',true);
				}else{
					$("#addTemplate").combobox('readonly',false);
				}
			});
			
			fristTag1='2';
		}

		//秒转时间
		function timeformation(value){
			if(value==''){
				return ''
			}
			var theTime = parseInt(value);// 秒
			var theTime1 = 0;// 分
			var theTime2 = 0;// 小时
				if(theTime > 60) {
					theTime1 = parseInt(theTime/60);
					theTime = parseInt(theTime%60);
					if(theTime1 > 60) {
		            	theTime2 = parseInt(theTime1/60);
		            	theTime1 = parseInt(theTime1%60);
		            }
	    		}
	        var result = ""+parseInt(theTime)+"秒";
	        if(theTime1 > 0) {
	        	result = ""+parseInt(theTime1)+"分"+result;
	        }
	        if(theTime2 > 0) {
	        	result = ""+parseInt(theTime2)+"小时"+result;
	        }
	    	return result;
		}
		//删除扫描任务
		function delScan(scanTaskId){
			var flag=false;
			$.ajax({
				cache: true,
		        type: "POST",
		        url:"${pageContext.request.contextPath}/task/scan/getTaskByscanTaskId.do?scanTaskId="+scanTaskId,
		        dataType:"json",
		        success: function(data) {
		        	if(data.count!=0){
		        		flag=true;
		        	}
		        }
			});
			if(flag){
				$.messager.alert('失败', "任务已在脱敏任务中,不可删除", 'error');
        		return;
			}
			$.messager.confirm('提示',"确定删除该数据?",function(flag){
		        if(flag){
					$.ajax({
				    	cache: true,
				        type: "POST",
				        url:"${pageContext.request.contextPath}/task/scan/delScanConfig.do?scanTaskId="+scanTaskId,
				        dataType:"json",
				        success: function(data) {
				        	if(data.success){ 
								//$.messager.alert('成功',data.message, 'info');
								$('#dg').datagrid('reload');
							}
				        },
				        error:function(){
				       		$.messager.alert('失败', json.message, 'error');
				        }
				    });
				}
	  		});
		}
		
		//扫描用户
		function includeUser(scanTaskId){
			//alert(scanTaskId);
			
			$('#containList').datagrid({    
			    url:"${pageContext.request.contextPath}/task/scan/getScanUsersByscanTaskId.do?scanTaskId="+scanTaskId, 
			    rownumbers:true,
			    fitColumns:true,
			    columns:[[    
			        {field:'name',title:'用户名',width:100,formatter:scanUserView},       
			    ]]    
			});  		
			$('#scanTheUserView').window({
					width:300,    
			    	height:300,    
				    title:'扫描用户',
				    constrain:true,
				    inline:true,
				    shadow:true,    
				    modal:true,
				    closed:false
				});
      		$('#scanTheUserView').window('open');
	      	$('#scanTheUserView').window('center');
		}
		
		//执行
		function run(){
			var selectedArray = $('#dg').datagrid('getSelections');
			if(selectedArray.length==1 ){
			    //alert(selectedArray[0].scanTaskId);
			   if(checkCombin(selectedArray[0].scanTaskId)=='false'){
				//执行
				$.ajax({
			    	cache: true,
			        type: "POST",
			        url:"${pageContext.request.contextPath}/task/scan/scan.do?scanTaskId="+selectedArray[0].scanTaskId,
			        dataType:"json",
			        success: function(data) {
			        	if(data.success){ 
							$.messager.alert('成功',data.message, 'info');
							$('#dg').datagrid('reload');
						}
			        }
		    	});
		    		//注册监听器
					refreshListener();
				}
		  	}else {
				$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
		  	}
		}
		
		
		// 停止任务
		function stopTask(){
			var selectedArray = $('#dg').datagrid('getSelections');
			//alert(selectedArray[0].scanTaskId);
			if(selectedArray.length==1){
			    if(checkCombin(selectedArray[0].scanTaskId)=='false'){
				//执行
				$.ajax({
			    	cache: true,
			        type: "POST",
			        url:"${pageContext.request.contextPath}/task/scan/stopTask.do?scanTaskId="+selectedArray[0].scanTaskId,
			        dataType:"json",
			        success: function(data) {
			        	if(data.success){ 
							$.messager.alert('成功',data.message, 'info');
							$('#dg').datagrid('reload');
						}
			        }
		    	});
		      }
		  	}else{
				$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
		  	}
		}
		
		
		//暂停任务
		function pauseTask(){
			var selectedArray = $('#dg').datagrid('getSelections');
			//alert(selectedArray[0].scanTaskId);
			if(selectedArray.length==1){
			 if(checkCombin(selectedArray[0].scanTaskId)=='false'){
				//执行
				$.ajax({
			    	cache: true,
			        type: "POST",
			        url:"${pageContext.request.contextPath}/task/scan/pauseTask.do?scanTaskId="+selectedArray[0].scanTaskId,
			        dataType:"json",
			        success: function(data) {
			        	if(data.success){
							$.messager.alert('成功',data.message, 'info');
							$('#dg').datagrid('reload');
						}else{
							$.messager.alert('提示', '该任务可能执行完毕,请查看详情', 'info');
						}
			        }
		    	});
		    	}
		  	}else{
				$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
		  	}
		}
		
		//重新执行
		function restartTask(){
			var selectedArray = $('#dg').datagrid('getSelections');
			//alert(selectedArray[0].scanTaskId);
			if(selectedArray.length==1){
			    if(checkCombin(selectedArray[0].scanTaskId)=='false'){
				//执行
				$.ajax({
			    	cache: true,
			        type: "POST",
			        url:"${pageContext.request.contextPath}/task/scan/restartTask.do?scanTaskId="+selectedArray[0].scanTaskId,
			        dataType:"json",
			        success: function(data) {
			        	if(data.success){ 
							$.messager.alert('成功',data.message, 'info');
							$('#dg').datagrid('reload');
						}
			        }
		    	});
		    	refreshListener();
		    	}
		  	}else{
				$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
		  	}
		}
		
		//加载下拉菜单数据(添加扫描任务)
		function loadCombos(){
			
			$.ajax({
				//创建扫描-数据源加载
				type:"POST",
		        url:"${pageContext.request.contextPath }/task/scan/getAddScanSourceList.do",
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({sourceTargetId:'',NAME:'-请选择-'});
		        	$('#addSource').combobox('loadData',data);
		        },
		        error:function(){
		       		$.messager.alert('失败', json.message, 'error');
		        }
			});
			
			$.ajax({
				//创建扫描-模板加载
				type:"POST",
		        url:"${pageContext.request.contextPath }/task/scan/getTemplate.do",
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({templateID:'',templateName:'-请选择-'});
		        	$('#addTemplate').combobox('loadData',data);
		        	$('#comTemplate').combobox('loadData',data);
		        },
		        error:function(){
		       		$.messager.alert('失败', json.message, 'error');
		        }
			});
			
			$('#addSource').combobox({
   				onSelect:function(record){
			//	alert('addSource onSelect!');
   					scanResultsdata=[];
   					
   					
   					//var busFlag = '';//add添加  update修改
   					
   					if(busFlag=='add'){
   						$(".checkListBox").empty();	
   					}
					
   					$("[name=tabowners]:checkbox").parent().remove();
   					$("#all").parent().remove();
   					$("#none").parent().remove();
	   				var name=record.NAME;
	   				
	   				//alert(name);
	   				//临时
	   				var scanMethod = $('input[name="attribute1"]:checked').val();
	   				if(2 == scanMethod){//按表扫描
	   					queryAllUsers(record.sourceTargetId);
	   					return;
	   				}else if(3 == scanMethod){
	   					$("#upload").show();
	   					return;
	   				}
	   				//临时
	   				if(name.indexOf('文件')>0){//如果是文件,隐藏表拥有者
	   					
	   					$('#scan_type_random').hide();
	   					$('#scan_type_random1').hide();
	   					$('#scan_type_selected').hide();
	   					$('#scan_type_selected1').hide();
	   					$('#startEndDataSize').hide();
	   					
	   					$("[name=tabowners]:checkbox").attr("checked", false);
						$('#tableOwers').hide();
						//查看是否存在文件
						$.ajax({
		   					type:"POST",
					        url:"${pageContext.request.contextPath}/task/scan/isFileExist.do?sourceId="+record.sourceTargetId,
					        dataType:"json",
					        success: function(data) {
					        	if(false==data.success){
					        		$.messager.alert('失败', data.message, 'error');
					        		return false;
					        	}
					        }
				        });
	   					return;
	   				}else if(name.indexOf('请选择')>0){
	   					$("[name=tabowners]:checkbox").parent().remove();
	   					return;
	   				}
	   				if(name.indexOf('数据库')>0){//如果选择为数据库，则获取数据表所有者
	   					
	   					$('#scan_type_random').show();//随机
	   					$('#scan_type_random1').show();//随机
	   					$('#scan_type_selected').show();//选择
	   					$('#scan_type_selected1').show();//选择
	   					$('#startEndDataSize').show();//选择 从n到n1
	   					
	   					 var checksource=name.split("--")[0];
	   				//	alert(checksource);
	   					
	   					var url="${pageContext.request.contextPath}/task/scan/getDatabaseBysourceId.do?sourceId="+checksource;
			   $.post(url,function(data){
				//   alert(data.message);
			      if(data.message =="ORACLE" || data.message =="MYSQL" ){
			      }else{
			        // $.messager.alert('失败', data.message+"不支持尾部查询", 'error');
			         $('#scan_type_random').hide();
					$('#scan_type_random1').hide();
					
					$('#scan_type_selected').hide();
	   					$('#scan_type_selected1').hide();
	   					$('#startEndDataSize').hide();
			        // return;
			      }
		},"json");
	   					
	   				
			   
			   
		   				$('#tableOwers').show();//显示表拥有者
		   				//alert('显示表拥有者2');
		   				
		   				//-------------start1--------------
		   				//alert(fristTag1);
		   				if(fristTag1=='2'){
		   					$.ajax({
		   					type:"POST",
					        url:"${pageContext.request.contextPath}/task/scan/getScanedUsers.do?sourceId="+record.sourceTargetId,
					        dataType:"json",
					        success: function(data) {
					        //----------)))))))))))))start)))))))))))))))))))))	
					        	if(false==data.success){
					        		$.messager.alert('失败', data.message, 'error');
					        		return false;
					        	}
					        	$('#owers').append('<label for="all"><a id="all" href="javascript:;">全选</a></label>');
					        	$('#owers').append('<label for="none"><a href="javascript:;" id="none">全不选</a></label>');
					        	$('#all').click(function(){
					        		$("[name=tabowners]:checkbox").attr("checked", true);
					        	});
					        	$('#none').click(function(){
					        		$("[name=tabowners]:checkbox").attr("checked", false);
					        	});
					        	$(data).each(function(i,obj){
					        			$('#owers').append('<label for="auth0'+i+'"><input name="tabowners" id="auth0'+i+'" value="'+obj+'" title="'+obj+'" type="checkbox"><a title="'+obj+'" style=\'text-decoration:none;\'>'+obj+'</a></label>');
						        		if(busFlag == 'update'){//add添加  update修改
						        			if(temp.indexOf($.trim(data[i]))!=-1){
												$('#auth0'+i).attr('checked',true);	
							        		}
						        		}
					        	});
					        }
					        //----------)))))))))))))))end)))))))))))))))))))
					        //++++++++++++++++++++++
					        //++++++++++++++++++++++
		   				});
		   			
		   				}	
		   				//--------------end1-------------
		   				
	   				}
	   			}
			});
			
			
			
		}
		
		/*添加操作图标*/
		function usericon(value, row, index){
				var tabowner=row.tabowners;
				var num;
				if(tabowner==null||''==tabowner){
					num=0;
				}else{
					num=tabowner.split(',').length;
				}
				return '<a href="#" title="扫描用户" onclick="includeUser(\''+row.scanTaskId+'\')" class="operate-icon icon-userg"></a><span>('+num+')</span>';  
		}
		function view(value, row, index) {  
		    return '<a title="查看" href="${pageContext.request.contextPath}/jsp/conf/scan_conf_view.jsp?scanTaskId='+row.scanTaskId+'&sourceId='+row.sourceId+'&templateId='+row.templateId+'&type=scan'+'" class="operate-icon icon-view"></a>';  
		} 
		
		function impInfo(value, row, index) {  
		    return '<a title="查看" href="${pageContext.request.contextPath}/jsp/conf/scan_imp_tabls_view.jsp?scanTaskId='+row.scanTaskId+'&sourceId='+row.sourceId+'&templateId='+row.templateId+'&type=scan'+'" class="operate-icon icon-view"></a>';  
		} 
		
		function errorinfo(value, row, index) {  
		    return '<a title="查看" href="${pageContext.request.contextPath}/jsp/conf/scan_conf_errorinfo.jsp?scanTaskId='+row.scanTaskId+'&sourceId='+row.sourceId+'&templateId='+row.templateId+'&type=scan'+'" class="operate-icon icon-view"></a>';  
		} 
		function operate(value, row, index) { 
			var ret = '<a title="编辑" href="javascript:void(0)" onclick="edit(\''+row.scanTaskId+'\',\''+row.status+'\')" class="operate-icon icon-edit"></a><a title="删除" href="javascript:void(0)" onclick="delScan(\''+row.scanTaskId+'\')" class="operate-icon icon-cancel"></a>'
				+'<a href=${pageContext.request.contextPath}/jsp/sys/operation_history.jsp?taskId='+row.scanTaskId+'&type=scan>历史记录</a>'+" "
				//+'<a href=${pageContext.request.contextPath}/jsp/sys/operation_diff.jsp?taskId='+row.scanTaskId+'&type=scan>查看差异表</a>'
		    return ret;  
		} 
		if($("#addAutoScan").height()>$(window).height()-200){
			$("#addAutoScan").parent(".window").css("top",200);
		};
		function scanUserView(value,row,index)
		{
			return "<a class='turn-icon icon-userScan' style='padding-left:20px;' href='javascript:void(0)' target='_blank'>"+row.name+"</a>";
		}
		//隐藏或者显示匹配字段区域 zxs add 2017-1-20
		$(function(){
			$('#matchingColnamesDiv').hide();
			$(":radio[name='businessType']").click(function(){
			    var index = $(":radio[name='businessType']").index($(this));
			    if(index == 1||index == 2){
			    	$("#tableHide").hide();
			    	$("#tableOwers").show();
			    	$('#matchingColnamesTextarea').val('');
			    	$(".clearDiv").empty();
			    	$('#matchingColnamesDiv').show();
			    	$("#recordScan").hide();
			    	$(function(){
						$('textarea[name="matchingColnames"]').validatebox({    
						    required: true,    
						    validType: ['length[1,500]']
						});
						$('textarea[name="matchingColnames"]').validatebox('enableValidation');
					});
			    }else if(index == 3){
			    	$("#tableHide").hide();
			    	$("#recordScan").hide();
			    	$('#matchingColnamesTextarea').val('');
			    	$(".clearDiv").empty();
			    	$(function(){
						$('textarea[name="matchingColnames"]').validatebox('disableValidation');
					});
					$('#matchingColnamesTextarea').val('');
			    	$('#matchingColnamesDiv').hide();
			    }else{
			    	$("#tableHide").hide();
			    	$("#tableOwers").show();
			    	$(function(){
						$('textarea[name="matchingColnames"]').validatebox('disableValidation');
					});
			    	$('#matchingColnamesTextarea').val('');
			    	$('#matchingColnamesDiv').hide();
			    	$("#recordScan").show();
			    }
			    var scanMethod = $('input[name="attribute1"]:checked').val();
			    if(1 == scanMethod){//按用户扫描
			    	$('#tableOwers').show();
					$("#tableHide").hide();
			    }else if(2 == scanMethod){//按表扫描
			    	$("#tableOwers").hide();
			    	$("#tableHide").show();
			    	var sourceId = $("#addSource").val();
			    	if(""==sourceId || null == sourceId){
			    		$.messager.alert('失败','请选择要扫描的源', 'error');
			    		return;
			    	};
			    	//alert(1135);
			    	queryAllUsers(sourceId);
			    }else{//按导入扫描
			    	$('#tableOwers').hide();
					$("#tableHide").hide();
					$("#upload").show();
			    }
			});
			//扫描方式的点击事件
			$(":radio[name='attribute1']").click(function(){
		 		var index = $(":radio[name='attribute1']").index($(this));
				if(0==index){//按用户扫描
					$("#filterNameWUserTb").val("");
					$("[name=tabowners]:checkbox").parent().remove();
					$("#all").parent().remove();
   					$("#none").parent().remove();
					$('#tableOwers').show();
					$("#tableHide").hide();
					$("#upload").hide();
					$("#uploadID").filebox('clear');
					scanResultsdata=[];
					$(".checkListBox").empty();
					var sourceId = $("#addSource").val();
			    	if(""==sourceId || null == sourceId){
			    		$.messager.alert('失败','请选择要扫描的源', 'error');
			    		return;
			    	};
					$.ajax({
	   					type:"POST",
				        url:"${pageContext.request.contextPath}/task/scan/getScanedUsers.do?sourceId="+sourceId,
				        dataType:"json",
				        success: function(data) {
				        	if(false==data.success){
				        		$.messager.alert('失败', data.message, 'error');
				        		return false;
				        	}
				        	$('#owers').append('<label for="all"><a id="all" href="javascript:;">全选</a></label>');
				        	$('#owers').append('<label for="none"><a href="javascript:;" id="none">全不选</a></label>');
				        	$('#all').click(function(){
				        		$("[name=tabowners]:checkbox").attr("checked", true);
				        	});
				        	$('#none').click(function(){
				        		$("[name=tabowners]:checkbox").attr("checked", false);
				        	});
				        	$(data).each(function(i,obj){
				        		$('#owers').append('<label for="auth0'+i+'"><input name="tabowners" id="auth0'+i+'" value="'+obj+'" title="'+obj+'" type="checkbox"><a title="'+obj+'" style=\'text-decoration:none;\'>'+obj+'</a></label>');
				        	});
				        }
	   				});
				}else if(1==index){//按表扫描
					$("#filterNameWUser").val("");
					$("#filterNameW").val("");
					$("[name=tabowners]:checkbox").attr("checked", false);
			    	$("#tableOwers").hide();
			    	$("#upload").hide();
			    	$("#uploadID").filebox('clear');
			    	$("#tableHide").show();
			    	$("#queryAllTableOwners").empty();
			    	scanResultsdata=[];
					$(".checkListBox").empty();
			    	var sourceId = $("#addSource").val();
			    	if(""==sourceId || null == sourceId){
			    		$.messager.alert('失败','请选择要扫描的源', 'error');
			    		return;
			    	};
			    	//alert(1199);
			    	queryAllUsers(sourceId);
				}else{//按导入扫描
					$("[name=tabowners]:checkbox").attr("checked", false);
					scanResultsdata=[];
					$(".checkListBox").empty();	
					$('#tableOwers').hide();
					$("#tableHide").hide();
					$("#upload").show();
				}
			});
		
		});
		var lookscantaskid="";
		function lookStatus(scanTaskId,scanTaskName){
		    var currentStatus='';
		    lookscantaskid=scanTaskId;
			var url='${pageContext.request.contextPath }/task/scan/lookStatus.do';
			$.ajax({
				type:'get',
				data:{scanTaskId:scanTaskId},
				dataType:'json',
				url:url,
				success:function(data){
					$('#execeptionError').text(data.execeptionError);
					currentStatus=data.status;
					$('#status').text(taskStatusMap.get(data.status));
					if(null!=data.progress){
						$('#taskproing').progressbar('setValue', data.progress);
					}else{
						$('#taskproing').progressbar('setValue', 0);
					}
				}
			});
			////////171030 qsf
			var dicturl='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=scanRunStatus';
			$.get(dicturl, function(data) {
					var statusHtml=''
					statusHtml+='<option value='+currentStatus+'>'+taskStatusMap.get(currentStatus)+'</option>';
					for(var i=0;i<data.length;i++){
						if(data[i].code != currentStatus){
							statusHtml+='<option value='+data[i].code+'>'+data[i].value+'</option>';
						}
					}
					$("#modStatus").html(statusHtml);				
				},"json");
			///////////
			$('#taskName').text(scanTaskName);
			$('#scanTaskPreview').window('open');
	      	$('#scanTaskPreview').window('center');
		}
		function saveStatusw(){
			$('#execeptionError,#status,#taskName').text('');
			$('#scanTaskPreview').window('close');
		}

			function saveStatus(){
				var scantaskId =lookscantaskid;
				lookscantaskid="";
				var status = $("#modStatus").val();
				var url='${pageContext.request.contextPath}/task/scan/modStatus.do?scanTaskId='+scantaskId+'&status='+status;
				$.get(url, function(data) {
                        $('#dg').datagrid('reload');
						$('#scanTaskPreview').window('close');
						if(data.message.indexOf("成功") != -1){
					      $.messager.alert('成功', data.message, 'info');						
						}else{
					 	 $.messager.alert('失败', data.message, 'info');						
						}
					},"json"
				);
				
			}
		$(function(){
			var j =-1;
			$("a.add").click(function(){
				//var valueField = $('input[name="templateId"]').val();
				var valueField = $('#addTemplate').combobox('getValue');
				if(valueField==''||valueField==null){
					$.messager.alert('提示','请先选择模板','info');
					return;
				}
				
				var obj = "<dl class=\"clearfix\" ><dt>&nbsp;</dt><dd class=\"mathInputSel\">"
			    	+"<input id=\"\" value = \"\" type=\"text\" name=\"parameterName\"><select id='se"+j+"' name=\"parameterType\"></select><a class=\"del operate-icon icon-cancel\" href=\"javascript:;\"></a>"
			    	+"	</dd></dl>";
				$(".clearDIV").append(obj);
				var url = "${pageContext.request.contextPath}/cong/manual/securityRulesNamesAndId.do";
				$.ajax({
					type:"get",
					data:{scanTaskTemplateId:valueField},
			        url:url,
			        dataType:"json",
			        success: function(dataSourceSecurity){
						html="";		
						$(dataSourceSecurity).each(function(i) {
						   var json = dataSourceSecurity[i];
						   $.each(json, function(key, value){
						       html+=  '<option value="'+key+'">'+value+'</option>' ;
						     });
						});
						$('#se'+j+'').append(html);
					
			        }
				});
				j--;
			});
			$("body").on("click","a.del",function(){
				$(this).closest("dl").remove();
			});
		});
		/*zxs add  2017-1-24  初始字段匹配*/
		//换模板则清空
		$(function(){
			$('#addTemplate').combobox({
   				onSelect:function(){
					$(".clearDIV").empty();
	   			}
			});
		});
		/*zxs add  2017-1-24 遍历有效的字段*/
		//var columnNameAndElementIdStr ='';
		function checkIsColumnMatching(){
			var flag =0;
			$('#columnNameAndElementIdStr').val('');
			var columnNameAndElementId = '';
			var divInput = $('.clearDIV input');
			$(divInput).each(function(){
				var divInputValue =  $(this).val();
				var sear1=new RegExp(',');
				var sear2=new RegExp('&');
				var flag1 = sear1.test(divInputValue)
				var flag2 = sear2.test(divInputValue)
				if(!flag1&&!flag2){//不包含特殊
					if(""==$.trim(divInputValue)){
						//若有空跳过继续循环下一条
						return true;
					}else{
						//非空入值
						var divOptionSelectedValue = $(this).next().val();
						columnNameAndElementId += divOptionSelectedValue +'&'+ divInputValue+',';
					}
				}else{//包含特殊
					flag=1;//包含, 或&
					return false;
				}
			});
			if(flag==1){
				return flag;
			}
			if(''==columnNameAndElementId){
				flag=2;//全部为空
				return flag;
			}
			$('#columnNameAndElementIdStr').val(columnNameAndElementId);
			return flag;
		}
	function reload(){
		$('#dg').datagrid('reload');
		initButton('','');
	
	}
	function scanNumRate(){
		var $tbCheck=$("input.scanDataShow");
			if($tbCheck.is(":checked")){
				//alert("scanDataShow");
				
				
				var attribute4 = $('input[name="attribute4"]:checked').val(); 
				
				//alert("attribute4=:"+attribute4);
				
				$(".dataSize").show();
				if(attribute4==4){//选择从n -nn
					$(".startEndDataSize").show();	
				}else{//前，后，随机，
					
					$(".dataSize2").show();
				}
				
				$('.dataSize .easyui-datebox').datebox({    
			    required:true   
			});
			}else{
				$(".dataSize").hide();
				$(".dataSize2").hide();
				$(".startEndDataSize").hide();
				$('.dataSize .easyui-datebox').datebox({    
				    required:false   
				});
			}
			var $mateCheck01=$("input.matewf01");
			var $mateCheck02=$("input.matewf02");
			if($mateCheck01.is(":checked")){
				$(".matchNum01").show();
				$(".matchNum02").hide();
				$('.matchNum01 .easyui-datebox').datebox({    
				    required:true   
				});
			}
			else if($mateCheck02.is(":checked")){
				$(".matchNum01").hide();
				$(".matchNum02").show();
				$('.matchNum01 .easyui-datebox').datebox({    
				    required:false   
				});
			}
	}
	$(function(){
		$(".scanLabelTb").click(function(){
			scanNumRate();
		});
		$(".mateNum").click(function(){
			scanNumRate();
		});
		$("#checkAllBtn").bind("click", function (){
			$(this).attr("checked", true);
			$("#btnCheckReverse").attr("checked",false);
              $("table #listTables li:visible input:checkbox").attr("checked",true);
           });
		 $("#btnCheckReverse").bind("click", function () {
			$(this).attr("checked", true);
			$("#checkAllBtn").attr("checked",false);
            
            var $cks = $("#listTables li input:checkbox");  
	          for (var i = 0; i < $cks.length; i++) {  
	  
	             $cks.get(i).checked = !$cks.get(i).checked;  
	  
	          } 
             $("table #listTables li:hidden").show();
         });
		
	})
	//17-5-25 qsf  排序
	 function alertColumn(sort,order){ 
     //  alert(sort+'-'+order);  
        $("#taskList").datagrid("reload");
     } 
     
     //
     function queryAllUsers(dataSoureId){
     	var data = dataSoureId;
		$("#queryAllTableOwners").empty(); 
		$("#listTables").empty();
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/task/scan/getScanedUsers.do?sourceId="+data, 
			async: false,
			dataType:"json",
			success:function(dataSource){
				var html="";
				$(dataSource).each(function(i,obj){
					html+='<option value="'+i+'" title="'+obj+'">'+obj+'</option>';
				});
				$("#queryAllTableOwners").append(html);
				function isIE(){ //ie?  
				    if (!!window.ActiveXObject || "ActiveXObject" in window)  
				        return true;  
				    else  
				        return false;  
				}
				$("#filterNameWUser").keyup(function(event){
					var value=$.trim($(this).val());		
					if(isIE()){//ie下不认识option的hide和show，用外面包裹一个span来隐藏显示
						var selectValue=$("#queryAllTableOwners option").filter(":contains('"+value+"')");
						if($("#queryAllTableOwners").find('span').length>0){
							$("#queryAllTableOwners span option").unwrap("<span></span>");
						}
						$("#queryAllTableOwners option").not(selectValue).wrap("<span style='display:none;'></span>");
					}else{
						$("#queryAllTableOwners option").hide().filter(":contains('"+value+"')").show();
					}	
				});	
			}
		});
	}
     
     //查询用户下的所有表
     function queryAllTables(){
		$("#checkAllBtn,#btnCheckReverse").attr("checked",false);
		var dataSourceId = $("#addSource").val();
		var userName = $("#queryAllTableOwners  option:selected").text();
		$("#listTables").empty();
		$("#filterNameW").val("");
		$.ajax({
			type:"post",
			url:"${pageContext.request.contextPath}/cong/manual/queryAllTablesNames.do", 
			data:{dataSourceId:dataSourceId,userName:userName},
			async: false,
			dataType:"json",
			success:function(dataSource){
				var html="";
				$(dataSource).each(function(i,obj){
					var r = '<li><input type="checkbox">&nbsp;<span class="listName" title="'+obj+'">'+obj+'</span></li>';
					html+=r;		
				});
				$("#listTables").append(html);
				//搜索
				//4-11 add search START
				//添加全选反选功能11-3
				
				//ie8浏览器处理方法
				$("#filterNameW").keyup(function(){
					if($.trim($("#filterNameW").val()).length == 0){
						$("table #listTables li").show();
						
						 
					}else{
						$("#listTables li input:checkbox").attr("checked",false);
					     $("table #listTables li").hide().filter(":contains('"+($(this).val())+"')").show();
						 
						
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
		 
		//alert(tableColumns);	
	}	 
	 		//注册监听器
	function refreshListener() {
			try {
				JS.Engine.on({
					asynRefreshListener : function(result) {
					reload();
					}
				});
				//cometConn 为web.xml 设置的CometServlet url
				JS.Engine.start('cometConn');
				JS.Engine.on('start', function(cId, channelList, engine) {
				});
			} catch (err) {
				alert(err.message);
			}
	}
	</script>
		<script>
		$(function(){				  			
			var arrWeek=[];
			var $jie=$('<span class="nameExecWf">日:</span>'+
		    	'<span>'+
	    			'<input id="exec_time1" class="weekCalInp" type="text" name="exec_time1" />'+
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
				$("#exec_time2").textbox('clear');
				if($index==0){
					$(".everyTimeExec").append($jie);
					$(".timeExecWf").show();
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
				}
				
			 })
			 $(".labelSet").click(function(){
				 var $setCheck=$(".labelSetFrist").children("input[name='attribute2']")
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
	})
	 //扫描合并提示框
	function sacnCombin(){
        var ids = [];
		var rows = $('#dg').datagrid('getSelections');
		for(var i=0; i<rows.length; i++){
				ids.push(rows[i].scanTaskId);
			}// alert(ids.join(''));
           if(rows.length==0){
           		 $.messager.alert('提示', '请选择一条记录!', 'info');
           }else if(rows.length==1){
                 $.messager.alert('提示', '请选择至少二条记录!', 'info');
           }else{
           		$('#combinName').val('');
				$('#comTemplate').combobox('select','');    
				$('#ids').val(ids);       		
                $('#sacnCombin').window({    
				    width:320,    
				    height:200,
				    left:460,
				    top:150,
				    title:'扫描合并',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    collapsible:false  
			});
			 //$("#combinName").setVal('');
			 //   $("#combinName").textbox('setValue','');
           }
	}
	function saveCombin(){
	   var ids = $('#ids').val();
	   var name=$("#combinName").val();
	   String.prototype.trim=function(){return this.replace(/(^\s*)|(\s*$)/g,"");}
	   if(name.trim().length==0){
	   		 $.messager.alert('提示', "名称不能为空", 'error');
	   		 return;
	   }
	   //$('#combinName').val(''); 
	   //$('#sacnCombin').window('close'); 
	   var templateId = $('#comTemplate').val();
	   if(templateId ==''){
	    	$.messager.alert('提示', "模板不能为空", 'error');
	   		return;
	   }
	   var url="${pageContext.request.contextPath}/task/scan/scanCombin.do?scanTaskId="+ids+"&combinName="+encodeURI(encodeURI(name))+"&templateId="+templateId;
	   $.post(url,function(data){
	          $('#dg').datagrid('reload');
	   		if(data.success){
	   			$('#sacnCombin').window('close');
	   			$.messager.alert('提示', data.message, 'info');
	   		}else{
	   		    $.messager.alert('提示', data.message, 'error');
	   		}
	   },"json"); 

	}
	function checkCombin(scanTaskId){
	    //alert(scanTaskId);
	    var flag='false';
	    $.post("${pageContext.request.contextPath}/task/scan/checkCombin.do?scanTaskId="+scanTaskId,function(data){
    	      if(data.success){
	    	     $('#dg').datagrid('reload');
	    		 $.messager.alert('提示', data.message, 'error');
	    		 flag='true';
	    	}
	    },"json");
	    return flag;
	}
	
	//合并到
	function combinTo(){
		var ids = [];
		var rows = $('#dg').datagrid('getSelections');
		for(var i=0; i<rows.length; i++){
				ids.push(rows[i].scanTaskId);
		}
        if(rows.length==0){
        		 $.messager.alert('提示', '请选择一条记录!', 'info');
        }else{
				$.ajax({
					//加载任务列表
					type:"POST",
			        url:"${pageContext.request.contextPath}/task/scan/getScanList.do?ids="+ids,
			        dataType:"json",
			        success: function(data) {
			        	data.unshift({scanId:'',scanName:'-请选择-'});
			        	$('#scanTask').combobox('loadData',data);
			        },
			        error:function(){
			       		$.messager.alert('失败', json.message, 'error');
			        }
				});
				   
				$('#taskIds').val(ids);
				$('#addTo').prop("checked",true);  
				$('#scanTask').combobox('select','');    
                $('#combinTo').window({    
				    width:320,    
				    height:200,
				    left:460,
				    top:150,
				    title:'合并到',
				    inline:true,
				    constrain:true,
				    shadow:true,    
				    modal:true,
				    minimizable:false,
				    maximizable:false,
				    collapsible:false  
				});
        }
	}
	
	//合并到保存
	function combinToSave(){
	   var scanTaskId = $('#scanTask').val();
	   if(''==scanTaskId){
	   	 $.messager.alert('提示', "请选择要合并到的任务!", 'error');
	   	 return;
	   }
	   var taskIds = $('#taskIds').val();
	   var combinType =$('#combinMethod input[name="combinType"]:checked').val();
	   var url="${pageContext.request.contextPath}/task/scan/combinToSave.do?scanTaskId="+scanTaskId+"&taskIds="+taskIds+"&combinType="+combinType;
	   $.post(url,function(data){
            $('#dg').datagrid('reload');
	   		if(data.success){
	   			$('#combinTo').window('close');
	   			$.messager.alert('提示', data.message, 'info');
	   		}else{
	   		    $.messager.alert('提示', data.message, 'error');
	   		}
	   },"json"); 
	}
	
	
	//从白名单取数
	$(function(){
			$('#synchronization').click(function(){
			
				var selectedArray = $('#dg').datagrid('getSelections');
				if(selectedArray.length==0){
					
					$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
			  	}else{
			  		$.ajax({
		           		url:"${pageContext.request.contextPath}/data/hdst/selectSourceTargetById.do?id="+selectedArray[0].sourceId,
						dataType:"json",
						success: function(data) {
							if('FILE'==data.mediaType){
								$.messager.alert('提示', '请选择数据库扫描任务!', 'info');  //提示信息 
								return;
							}else{
								$.ajax({
					           		url:"${pageContext.request.contextPath}/whiteList/getDataFromWhiteList.do?scanTaskId="+selectedArray[0].scanTaskId,
									dataType:"json",
									success: function(data) {
										if(data.success){ 
											$.messager.alert('成功',data.message, 'info');
										//$('#dg').datagrid('reload');
										}else{
											$.messager.alert('失败',data.message, 'info');
										}
									}
								});
							}
						}
					});
			  	
			  		
			  	}
				
			});
		});
    function datatest(){
    	
    	//180628判断记录匹配的前后数据量判断
			var checkafter=$("input[name='attribute4']:checked").val();
			//1前 ;2后 ;3随机 ;4选择
			//alert(checkafter);
			if(checkafter==4){
		//		
				$(".dataSize2").hide();
				$(".startEndDataSize").show();
				
			}else{
				$(".dataSize2").show();
				$(".startEndDataSize").hide();
			}
			
     		var checksource=$('#addSource').val();
     		
     		//alert(checksource);
			var url="${pageContext.request.contextPath}/task/scan/checkAfterConfig.do?sourceId="+checksource;
			   $.post(url,function(data){
			      if(data.success){
			      }else{
			         $.messager.alert('失败', data.message+"不支持尾部查询", 'error');
			         return;
			      }
		},"json");
    }
</script> 
</head>
<body class="easyui-layout tmcpLayout" id="sssss">
	<div class="tmcpCenter" region="center" >
		<div id="dg"   style="height: 100%; width: 100%;"
		data-options="
				rownumbers:true,
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
		<div id="tb" class="clearfix" style="padding:5px;height:auto;display:none;">
			<form id="myform" method="post" enctype="application/x-www-form-urlencoded" style="width:100%;float:left;">
				<div class="widthSearch" >
					<span class="toolSpan">
						<span class="toolName">配置名称:</span>
						<input name="scanTaskName" type="text" style="border:1px solid #dadada;">	
					</span>
					<span class="toolSpan">
						<span class="toolName">数据源：</span>
						<input name="sourceId" class="easyui-combobox" style="width:100px"
							data-options="valueField:'sourceTargetId',textField:'DATA_BASE',
							url:'${pageContext.request.contextPath }/task/scan/getSourceList.do',
							loadFilter:function(data){data.unshift({sourceTargetId:'',DATA_BASE:'-请选择-'});return data;}"/>
					</span>							
					<span class="toolSpan">
						<span class="toolName">状态:</span>
						<input name="status" class="easyui-combobox" style="width:100px"
							data-options="valueField:'code',textField:'value',
							url:'${pageContext.request.contextPath }/sys/dict/getdictByParentCode.do?code=scanRunStatus',
							loadFilter:function(data){data.unshift({code:'',value:'-请选择-'});return data;}"/>
					</span>
					<span class="toolSpan">
						<span class="toolName">开始时间:</span>				
						<input name="startDate" class="easyui-datebox" data-options="sharedCalendar:'#cc'">
					</span>	
					<span class="toolSpan">
						<span class="toolName">结束时间：</span>			
						<input name="endDate" class="easyui-datebox" data-options="sharedCalendar:'#cc'">
					</span>
					<span class="toolSpan">
						<span class="toolName">
							&nbsp;
						</span>	
						<a id="search" href="javascript:void(0);" class="easyui-linkbutton">查&nbsp;询</a>		
					</span>
					<div id="cc" class="easyui-calendar"></div>
				</div>
			</form>
			<div id="scanFloatwf">
				<a id="addScan" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true">创建扫描</a>
				<a href="javascript:void(0);"  class="easyui-linkbutton" iconCls="icon-reload" plain="true" onclick="reload()">刷新</a>
				<%--<a href="javascript:void(0);"  class="easyui-linkbutton" iconCls="icon-split" plain="true"  onclick="sacnCombin()">扫描合并</a>
				<a href="javascript:void(0);"  class="easyui-linkbutton" iconCls="icon-split" plain="true"  onclick="combinTo()">合并到</a>
				<a id="synchronization" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-sample" plain="true">读取白名单</a>
			--%></div>
			<div class="tbIcon" style="margin-bottom:5px;position:absolute;bottom:0;right:20px;">
				<a href="javascript:void(0)" id="run" title="执行" onclick="run()" class="easyui-linkbutton" iconCls="icon-play" plain="true"></a>
				<%--<a href="javascript:void(0)" id="pause" title="暂停" onclick="pauseTask()"  class="easyui-linkbutton" iconCls="icon-break" plain="true"></a>
				--%><a href="javascript:void(0)" id="cease" title="停止" onclick="stopTask()"  class="easyui-linkbutton" iconCls="icon-off" plain="true"></a>
				<a href="javascript:void(0)" id="resetRun" title="重新执行" onclick="restartTask()"  class="easyui-linkbutton" iconCls="icon-run" plain="true"></a>
			</div>
		</div>
	</div>
	<!-- 新增扫描 -->
		<div id="tmcpCenter" class="tmcpCenter">
		<!-- 新增扫描 -->
		<div id="addAutoScan" class="easyui-window" title="新增扫描" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="display:none;width:800px;">
			<form id="addAutoScanForm" method="post" enctype="multipart/form-data">
			<input id ="scanResultsdata" type="text" style="display:none" name ="scanResultsdata">
			<input class="easyui-validatebox" type="text" id="parent_submit_mode" name="parent_submit_mode" data-options="required:false" style="display:none;"/>
			<input class="easyui-validatebox" type="text" id="scanTaskId" name="scanTaskId" data-options="required:false" style="display:none;"/>
			<input class="easyui-validatebox" type="text" id="columnNameAndElementIdStr" name="columnNameAndElementIdStr" data-options="required:false" style="display:none;"/>
			<div class="tmcpLayout"> 
				<div class="paeameterBox clearfix">
				<div class="parametersSet clearfix">   
				    <dl class="clearfix parameterDl">
				    	<dt>配置名称:</dt>
				    	<dd>
			    			<input id="name" class="easyui-validatebox" type="text" name="scanTaskName" data-options="required:true,validType:['name','maxLength']">
			    			<span class="inputRequired">*</span>
			    			
			    		</dd>
				    </dl>
			    	 <dl class="clearfix parameterDl">
				    	<dt>数据源:</dt>
				    	<dd>
			    			<input id="addSource" name="sourceTargetId" class="easyui-combobox" style="width:388px"
			    				data-options="valueField:'sourceTargetId',textField:'NAME'"/>
			    		</dd>
				    </dl>
			    </div>
			    <div class="parametersSet clearfix">
			     <dl class="clearfix parameterDl">
			    	<dt>模板:</dt>
			    	<dd>
		    			<input id="addTemplate" name="templateId" class="easyui-combobox" style="width:388px"
		    			data-options="valueField:'templateID',textField:'templateName'"/>
		    		</dd>
			    </dl>
			    <dl class="clearfix parameterDl">
			    	<dt>&nbsp;</dt>
			    	<dd>
		    			<span class="marginRight">
		    				<input type="radio" name="scanWay" checked="true" value="1" id="yes">
		    				<label for="yes">全量</label>
		    			</span>
		    			<span class="marginRight">
		    				<input type="radio" name="scanWay" value="2" id="no">
		    				<label for="no">增量</label>
		    			</span>
		    		</dd>
			    </dl>
			    </div>
			    <!-- zxs add 2017-1-12 添加按照列名称或类内容扫描的单选框 -->
			    <div class="parametersSet clearfix">
				    <dl class="clearfix parameterDl">
				    	<dt>&nbsp;匹配方式:</dt>
				    	<dd>
			    			<span class="marginRight">
			    				<input id="jilupipei" type="radio" name="businessType" checked="true" value="1" >
			    				<label for="jilupipei">记录匹配</label>
			    			</span>
			    			<span class="marginRight">
			    				<input id="wanquanpipei" type="radio" name="businessType" value="2" >
			    				<label for="wanquanpipei">列名精确匹配</label>
			    			</span>
			    			<span class="marginRight">
			    				<input id="mohupipei" type="radio" name="businessType" value="3" >
			    				<label for="mohupipei">列名模糊匹配</label>
			    			</span>
			    			<span class="marginRight">
			    				<input id="zhushixinxipipei" type="radio" name="businessType" value="7" >
			    				<label for="zhushixinxipipei">列名注释匹配</label>
			    			</span>
			    		</dd>
				    </dl>
			    </div>
			    <div class="parametersSet clearfix" id="matchingColnamesDiv">
				    <dl class="clearfix">
				    	<dt>匹配字段:</dt>
				    	<!-- <dd><textarea id="matchingColnamesTextarea" name="matchingColnames" style="width:530px;"></textarea></dd> -->
						<dd>	
							<a class="add" href="javascript:;"><span class="operate-icon  icon-add"></span>新增</a>
			    		</dd>
				    </dl>
				    <div class="clearDIV"></div>
			    	<div class="clearfix mathInputSel" id="div1" >
			    		
			    	</div>
			    </div>
			    <!-- zxs add end -->
			  <!--    点击完全匹配和模糊匹配后隐藏-->
			    <div id="recordScan">
				    <div class="parametersSet clearfix">
					    <dl class="clearfix parameterDl">
					    	<dt id = 'zxs0'>扫描数:</dt>
					    	
					    	<dd id ='zxs1'style="width:250px;">
					    		<label class="marginRight scanLabelTb"><input id="total" type="radio" name="scanNameWf" value ="0"/>全表</label>
					    		<div class="dataSize" style="display:none;" align="right">
		    			    		<input type="radio" name="attribute4"  value="1" onclick="datatest(this)" checked>前
		    			    		&nbsp;&nbsp;&nbsp;
		    						<input type="radio" name="attribute4" value="2"  onclick="datatest(this)">后
		    						&nbsp;&nbsp;&nbsp;
		    						<input id="scan_type_random" type="radio" name="attribute4" value="3"  onclick="datatest(this)">
		    						<span id="scan_type_random1">
		    						随机</span>
		    						&nbsp;&nbsp;&nbsp;
		    						<input id="scan_type_selected" type="radio" name="attribute4" value="4"  onclick="datatest(this)">
		    						<span id="scan_type_selected1">选择&nbsp;&nbsp;&nbsp;&nbsp;
		    						</span>
				    			</div>
				    		</dd>
				    		
				    		<dd id ='zxs2'>
				    			<label class="scanLabelTb"><input id ="part"  class="scanDataShow" type="radio" name="scanNameWf" value ="1"/>数据量</label>
				    			<div class="dataSize2" style="display:none;">
				    				<input id="partValue" class="easyui-validatebox" type="text" name="scanCount"  value="10000" data-options="required:true,validType:['number','length[0,6]']">
				    				<span class="inputRequired">*</span>
				    			</div>
				    			<div class="startEndDataSize" style="display:none;"><!-- style="display:none;" -->
				    			从：<input id="attribute5" class="easyui-validatebox" style="width:80px;" type="text" name="attribute5"  value="0" data-options="required:true,validType:['number','length[0,6]']">
				    			到：<input id="attribute6" class="easyui-validatebox" style="width:80px;" type="text" name="attribute6"  value="10" data-options="required:true,validType:['number','length[0,6]']">
				    			</div>
				    			
				    		</dd>
					    </dl>
					</div>
					<div class="parametersSet clearfix">
					    <dl class="clearfix parameterDl">
					    	<dt id ='zxs3'>匹配:</dt>
					    	<dd id ='zxs4' style="width:250px;">
					    		<label class="mateNum"><input id="matchCount" class="matewf01" type="radio" checked="true" name="mateNameWf" value="0"/>匹配数</label>					    		
				    			<div class="matchNum01">
				    				<input id ="matchCountValue"class="easyui-validatebox" type="text" name="scanNumber" value="1" data-options="required:true,validType:['number','length[0,6]']">
				    				<span class="inputRequired">*</span>
				    			</div>
				    		</dd>
				    		<dd id ='zxs5'>
				    			<label class="mateNum"><input id="matchProportion"class="matewf02" type="radio" name="mateNameWf" value="1" />匹配率</label>
				    			<div class="matchNum02" style="margin-top:8px;display:none;">
				    				<input id ="matewf02Value" class="easyui-slider" name="scanRate" style="width:200px;	" data-options="min:1,max:100,step:1,showTip:true,value:40">
				    				<span class="inputRequired"></span>
				    			</div>
				    		</dd>
					    </dl>
				    </div>
				    <div class="parametersSet clearfix">    
					    <dl class="clearfix parameterDl">
					    	<dt>并行线程数:</dt>
					    	<dd style="margin-top:10px;">
				    			<input class="easyui-slider" name="threadCount" style="width:200px;	" data-options="min:1,max:100,step:1,showTip:true">
				    			<span class="inputRequired"></span>
				    		</dd>
					    </dl>
				    </div>
				</div>
				<div class="parametersSet clearfix">
				    <dl class="clearfix parameterDl">
				    	<dt>&nbsp;扫描方式:</dt>
				    	<dd>
			    			<span class="marginRight">
			    				<input id="userScan" type="radio" name="attribute1" checked="true" value="1" >
			    				<label for="userScan">按用户扫描</label>
			    			</span>
			    			<span class="marginRight">
			    				<input id="tableScan" type="radio" name="attribute1" value="2" >
			    				<label for="tableScan">按表扫描</label>
			    			</span>
			    			<span class="marginRight">
			    				<input id="importScan" type="radio" name="attribute1" value="3" >
			    				<label for="importScan">按导入扫描</label>
			    			</span>
			    			</dd>
				    </dl>
			    </div>
			    <div class="parametersSet clearfix" id="upload" style="margin-bottom:10px;">
		    		<dt>导入文件:</dt>
		    		<dd>			
						<input class="easyui-filebox" id="uploadID" name="uploadFile" data-options="prompt:'',buttonText:'上传'" style="width:200px;height:30px;">
						<span class="inputRequired">*</span>
						<span style="color: #ff4f4f;"><a href="${pageContext.request.contextPath}/moban/maskingInfoTemplate.csv" >下载模板</a></span>
					</dd>
		    	</div>
			    <div class="parametersSet clearfix">
				  	<dl id="tableOwers" class="clearfix parameterDl">
				  		<dt>选择脱敏对象：</dt>
				  		<dd class="clearfix" style="border:1px solid #dadada;padding:6px;">
				  			<div class="clearfix"><input id="filterNameWUserTb" type="text" placeholder="请输入查询内容"/></div>	    		
							<div id="owers" class="containAuthBox" style="width:508px;">
							</div>
				  		</dd>
				  	</dl>
				  	<dl class="clearfix" id="tableHide" style="display:none;">
				    	<dt class="marginTop">&nbsp;</dt>
				    	<dd style="width:548px">
								<table id ="234" style="width: 100%;border: 0px;" >
									<tr><th width="30" align="left" style="position:relative;">用户<input id="filterNameWUser" type="text" placeholder="请输入查询内容"/></th><th  align="left" ><div id="fileOrTableName">表</div><div style="position:absolute;right:52px;top:2px;"><input id="filterNameW" type="text" placeholder="请输入查询内容"/><label><input id="checkAllBtn" type="checkbox"/>全选</label><label><input id="btnCheckReverse" type="checkbox"/>反选</label></div></th></tr>
									<tr>
										<td>
											<select class="choseSelect"  multiple size="5" id="queryAllTableOwners" name="queryAllTableOwners"  onChange="queryAllTables()" style="width:240px;margin-right:10px;">
												
											</select>
										</td>
										<td style="border:1px solid #dadada; height: 139px;">
											<ul id="listTables" style="height: 139px; overflow:scroll" ></ul>
										</td>
									</tr>
									<tr>
										<td colspan=2>
											<div href="javascript:void(0)" class="easyui-linkbutton linkbuttonWidth" >添加</div>
										</td>
									</tr>
									<tr>
										<td colspan=2>
											<ul class="checkListBox"></ul>
										</td>
										<script type="text/javascript">	
											var tableNameArr = [];
											$(".linkbuttonWidth").click(function(event) {
											     temp = new Array(); 
											    for(var i=0;i<scanResultsdata.length;i++){
											    	temp.push(scanResultsdata[i]);
											    }
												if($('#queryAllTableOwners option:selected').length==0){
													alert("请选择用户。");
													return false;
												}
												if($("#listTables").find(":checkbox:checked").length==0){
													alert("请选择表");
													return false;
												}
												String.prototype.trim=function(){return this.replace(/(^\s*)|(\s*$)/g,"");} //解决trim()在IE下报错  
												var owner = $("#queryAllTableOwners").find("option:selected").text().trim();
												var scanResult ="";
												$("#listTables").find("input:checked").each(function() {
													var tabName = $(this).next().text();
													scanResult = owner+"&"+tabName;
													//判断如果用户和表名相同则需要删除掉数组中有的重新添加
													$("li.ot").each(function(){
														if($(this).attr("ot")==owner){
															$(this).remove();
															var tmpArr = [];
															var index = 0;
															$.each(scanResultsdata,function(index,item){
													            // index是索引值（即下标）   item是每次遍历得到的值；
													            var tmp = item.split("&");
													        	if(tmp[0]!=owner){
																	tmpArr.push(item);
												            	}
													     	});
															scanResultsdata=tmpArr;
														}
													});			
													scanResultsdata.push(scanResult);
												});
												//
												if(owner!=""){
													$(".checkListBox").append("<li class='ot' ot='"+owner+"'><span class='frontVal'>"+owner+"</span>"
														+
														"<a href='javascript:void(0);' class='closeBtn operate-icon icon-close'></a></li>");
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
	 		  	<div class="parametersSet clearfix">  
			  		<dl class="clearfix">
				    	<dt>执行：</dt>
				    	<dd>						    	 			    							    			 
			    			<span class="marginRight">				    				
			    				<label class="labelSet labelSetLast" onclick="$('.modeExecution').slideUp()"  for="no2"><input type="radio" name="attribute2" checked="checked" id="no2" value="2">手工执行</label>
			    			</span>
			    			<span class="marginRight">					    				
			    				<label class="labelSet labelSetFrist" onclick="$('.modeExecution').slideDown()" for="yes2"><input type="radio" name="attribute2"  id="yes2" value="1">定时执行</label>
			    			</span>	
			    		</dd>	    		
					</dl>
					<ul class="modeExecution" style="display:none;">	
						<li>
							<span style="margin-right:40px;">开始时间：<input id="todayDate" class="easyui-datebox" type="text" name="start_time" />
								<span class="inputRequired">*</span>
							</span>
							<span>结束时间：<input id="endTime" class="easyui-datebox" type="text" name="end_time" />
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
						    			<input class="easyui-timespinner" name="exec_time2" id="exec_time2" data-options="showSeconds:true" style="width:140px!important;height:38px;"/>  
						    			<span class="inputRequired">*</span>
						    		</span>
						    	</li>
							</ul>
						</li>
					</ul>		
			  	</div>
				 <div class="parametersSet clearfix">
				    <dl class="clearfix parameterDl">
				    	<dt>描述:</dt>
				    	<dd><textarea name="description" class="easyui-validatebox" style="width:543px;" data-options="validType:['description']"></textarea></dd>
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
	<div id="liDetail" style="visibility: hidden;">
		<div class="tmcpLayout">	    	
			用户：<span id="ownerShow"></span><br/>
			表名：<span id="tabNameShow"></span><br/>
		</div>
	</div>
	<div class="tmcpCenter">
		<!-- 扫描用户查看 -->
		<div id="scanTheUserView" class="easyui-window" title="扫描用户查看" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="display:none;">		
			<div id="containList">
			    
			</div>
		</div>
	</div>	
	<!-- ,onClose:function(){reload()} -->
	<div id="scanTaskPreview" class="easyui-window" style="width:700px;height:300px;overflow-x:hidden;display:none;"    
		   data-options="title:'任务状态',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true" > 
		 <div style="margin-top:20px;">
		    	<table border="0px" width="600px;" id="">
		    	<tr hidden id="lookscantaskid"></tr>
					<tr>
						<td class="keytd" ><span>任务名称：</span></td>
						<td class="valtd" id="taskName"></td>
						
					</tr>
					<tr class="errorInfo">
					<td class="keytd"><span>进度：</span></td>
						<td class="valtd">
							<div id="taskproing" class="easyui-progressbar"  >
							</div>
						</td>
						<td class="keytd"><span>任务信息：</span></td>
						<td class="valtd" colspan="3" style="width: auto;" id="execeptionError"></td>
					</tr>
					<tr>
						<td class="keytd"><span>状态修改：</span></td>
						<td class="valtd">
							<select id="modStatus"></select>
						</td>
					</tr>
				</table>
		    </div>	
		   <div class="submitButton clearfix">
				<button href="javascript:void(0)" style="margin-right:50px;margin-top:20px;float:right;" class="easyui-linkbutton" onclick="saveStatus()">修改</button>
			</div>		    
	
	</div>	
	<!--扫描合并-->
		<div id="sacnCombin" style="display:none" align="center" >
			<input id ="ids" type="text" style="display:none" name ="scanResultsdata">
			<div class="clearfix" style="padding:10px 0;">
           		 <span style="float:left;width:60px;height:30px;line-height:28px;text-align:right;">合并名称:</span><input id="combinName" type="text" style="border:1px solid #dadada;width:200px;height:30px;">	
    	    </div>
    	    <div class="clearfix" style="padding-bottom:10px;">
            	<span style="float:left;width:60px;height:30px;line-height:28px;text-align:right;">模板:</span>
  				<input id="comTemplate" name="templateId" class="easyui-combobox" style="width:388px"
  				data-options="valueField:'templateID',textField:'templateName'"/>
  			</div>
			<button href="javascript:void(0)" style="margin-top:20px;" class="easyui-linkbutton" onclick="saveCombin()">确认</button>	
		</div>
		
		<!-- 合并到 -->
		<div id="combinTo" style="display:none" align="center" >
			<input id ="taskIds" type="text" style="display:none" name ="scanResultsdata">
			<div class="clearfix" style="padding:10px 0;">
           		 <span style="float:left;width:60px;height:30px;line-height:28px;text-align:right;">任务名称:</span>
           		 <input id="scanTask" name="scanId" class="easyui-combobox" style="width:388px"
  				data-options="valueField:'scanId',textField:'scanName'"/>
    	    </div>
    	    <div id="combinMethod" class="clearfix">
    	    	<span style="float:left;width:60px;height:30px;line-height:28px;text-align:right;">合并方式:</span>
    	    	<span style="float:left;height:30px;line-height:28px;padding-left:20px;">
    	    		<input id="addTo" type="radio" name="combinType" value="1"  checked>
	   				<label for="addTo">追加</label>
	   				<input id="cover" type="radio" name="combinType" value="2" >
	   				<label for="cover">覆盖</label>
    	    	</span>
    	    </div>
			<button href="javascript:void(0)" style="margin-top:20px;" class="easyui-linkbutton" onclick="combinToSave()">确认</button>	
		</div>
</body>
</html>