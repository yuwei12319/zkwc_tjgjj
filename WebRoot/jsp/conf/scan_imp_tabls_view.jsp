<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
String ccc = request.getParameter("manual");
//System.out.println(ccc);
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>扫描配置-导入信息</title>
    <%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/jquery.ocupload-1.1.2.js"></script>
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
		$.ajaxSettings.async = false;//设置为同步
		var scanResultStatusMap=getmap("scanResultStatus");//获取数据字典参数对应的值
		var scanResultScanWayMap=getmap("method");//获取数据字典参数对应的值
		var elementLevelMap=getmap("ELEMENT_LEVEL");//获取数据字典参数对应的值
		var elementCategory=getmap("ELEMENT_CATEGORY");//获取数据字典参数对应的值
		var auditStatesMap = getmap("auditStates");//获取数据字典参数对应的值
		var scanTaskId='${param.scanTaskId}';//扫描任务主键
		var sourceId='${param.sourceId}';//源id
		var templateId='${param.templateId}';//模板id
		var type='${param.type}'
		var datas=[];//定义一个数组存放所有的结果信息(根据用户名表名去重后的)
		$(function(){
			$('#import').linkbutton();
		    funcImport();
			$("body").on('click',"#import",function(){
				 funcImport();
			 });
			//alert('${param.scanTaskId}');
			/*表格数据的显示*/
			$('#dg').datagrid({
				url:'${pageContext.request.contextPath}/task/scan/getScanImpTabs.do?scanTaskId='+scanTaskId,    
				checkOnSelect: true,
				//iconCls:'icon-edit',
				singleSelect:false,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				fitColumns:true,
				pageList: [10, 20, 50],
			    columns:[[    
					{field:'scanResultsId',title:'id',width:50,hidden:true},
					{field:'tabowner',title:'用户',width:50,align:'center'},
					{field:'tablename',title:'表',width:50,align:'center'},
					{field:'description',title:'条件',width:400,align:'center'}
			    ]],
			    toolbar:"#tb",
	            onEndEdit:function(index,row){
	           		var ed = $(this).datagrid('getEditor', {
						index: index,
						field: 'elementName'
					});
					var ed2=$(this).datagrid('getEditor',{
						index:index,
						field:'status'
					});
					var ed3=$(this).datagrid('getEditor',{
						index:index,
						field:'attribute3'
					});
					var ed4=$(this).datagrid('getEditor',{
						index:index,
						field:'attribute4'
					});
					var ed5=$(this).datagrid('getEditor',{
						index:index,
						field:'attribute5'
					});
					//alert($(ed2.target).combobox('getValue'));
					//alert(row.scanResultsId);
					//alert($(ed.target).combobox('getText'));
					var eId;
					if(row.elementName==$(ed.target).combobox('getText')){
						eId=row.elementId;
					}else{
						row.elementName = $(ed.target).combobox('getText');
	            		eId=$(ed.target).combobox('getValue');
						row.elementId=eId;
					}
	            	var status=$(ed2.target).combobox('getValue');
	            	var attribute3 = $(ed3.target).combobox('getValue');//敏感级别
	            	var attribute4 = $(ed4.target).combobox('getValue');//敏感类别
	            	var attribute5 = $(ed5.target).combobox('getValue');//审核状态
	            	var securityRuleId;
	            	//改变脱敏算法
	            	$.ajax({
	            		url:"${pageContext.request.contextPath}/task/scan/getSecurityRuleIdByElementId.do?templateId="+templateId+
						"&elementId="+eId,
						dataType:"json",
						success: function(data) {
								securityRuleId=data.securityRuleId;
								row.securityRuleName=data.securityRuleName;
								$.ajax({//保存改动
									url:"${pageContext.request.contextPath}/task/scan/updateScanResult.do?scanResultsId="+
									row.scanResultsId+"&elementId="+eId+"&selectedAlgorithm="+securityRuleId+"&status="+status
									+"&attribute3="+attribute3+"&attribute4="+attribute4+"&attribute5="+attribute5,
									async: true,
									success:function(data){
										//$("#dg").datagrid('reload');
									},
									error:function(){
							       		$.messager.alert('失败', json.message, 'error');
							        }
								});
						}	
	            	});
	            	
        		},
			    onBeforeEdit:function(index,row){
			        row.editing = true;  
			        $('#dg').datagrid('refreshRow', index);  
			    },  
			    onAfterEdit:function(index,row){  
			        row.editing = false;  
			        $('#dg').datagrid('refreshRow', index);  
			    },  
			    onCancelEdit:function(index,row){  
			        row.editing = false;  
			        $('#dg').datagrid('refreshRow', index);  
			    } 
			});

			     
			//搜索
			$("#search").click(function(){
				var url='${pageContext.request.contextPath}/task/scan/getScanConfResult.do?scanTaskId='+scanTaskId+'&'+$("#myform").serialize();
				$('#dg').datagrid({url:url});
			});
			
				//显示全部
			$("#showAllData").click(function(){
				//	alert(2);
				//$('#sensitive').text("ALL");
				
				$('#sensitive').val('ALL');
				//$('#sensitive').text("ALL");
			//	alert($("#sensitive").val()) ;
				
			///	alert(2);
				var url='${pageContext.request.contextPath}/task/scan/getScanConfResult.do?scanTaskId='+scanTaskId+'&'+$("#myform").serialize();
				$('#dg').datagrid({url:url});
			});
				
				//隐藏未敏感
			$("#showSensitive").click(function(){
				//	alert(3);
					$('#sensitive').val('SENSITIVE');
			//	$('#sensitive').text("SENSITIVE");
				var url='${pageContext.request.contextPath}/task/scan/getScanConfResult.do?scanTaskId='+scanTaskId+'&'+$("#myform").serialize();
				$('#dg').datagrid({url:url});
			});
			
			//批量删除
			$('#delResults').click(function(){
				var selectedArray = $('#dg').datagrid('getSelections');
				if(selectedArray.length!=0){
					var str = selectedArray.length + '条数据将被删除,是否继续?';
					$.messager.confirm('提示',str,function(flag){
				        if(flag){
							var ids =[];
							for(var i=0;i<selectedArray.length;i++){
								ids.push(selectedArray[i].scanResultsId);
							}
							delScanResult(ids.join(','));
						}
			  		});
			  	}else{
					$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
			  	}
			});
			
			//表级样本
			$('#sample').click(function(){
				//查询所有表
				$.ajax({
	           		url:"${pageContext.request.contextPath}/task/scan/getScanConfResultByTaskId.do?scanTaskId="+scanTaskId,
					dataType:"json",
					success: function(data) {
						datas=data;
						//alert(datas);
						//alert(JSON.stringify(datas));  // 打印json
						//alert(data);
					}
				});
				var selectedArray = $('#dg').datagrid('getSelections');
				if(selectedArray.length==0){
					//tSampleView(datas,0);//从第一张表开始
					$.messager.alert('失败', "请选择一条记录!", 'error');
					return;
				}else if(selectedArray.length==1){
					//查询当前表的
					var tableName=selectedArray[0].tableName;
					var owner=selectedArray[0].tableOwner;
					$.each(datas,function(i,n){
						if(n.tableOwner==owner&&n.tableName==tableName){
							tSampleView(datas,i);
							return false;
						}
					});
				}else{
					var name=selectedArray[0].tableName;
					var owner=selectedArray[0].tableOwner; 
					//判断勾选多个的表名都一样
					for(var i=0;i<selectedArray.length;i++){
						if(owner!=selectedArray[i].tableOwner){
							$.messager.alert('失败', "不能勾选不同表!", 'error');
							return;
						}else{
							if(name!=selectedArray[i].tableName){
								$.messager.alert('失败', "不能勾选不同表!", 'error');
								return;
							}
						}
					}
					//勾选的同名表,查询当前表的
					$.each(datas,function(i,n){
						if(n.tableOwner==owner&&n.tableName==name){
							tSampleView(datas,i);
							return false;
						}
					});
				}				
			});
		});
		/********************李果文添加 加载提示信息*******************/
		function onloading(){  
		     $("<div class=\"datagrid-mask\"></div>").css({display:"block",width:"100%",height:$(window).height()}).appendTo("body");   
		     $("<div class=\"datagrid-mask-msg\"></div>").html("正在处理，请稍候。。。").appendTo("body").css({display:"block",left:($(document.body).outerWidth(true) - 190) / 2,top:($(window).height() - 45) / 2});   
		}  
		/********************李果文添加 移除提示信息*******************/
		function removeload(){  
		    $(".datagrid-mask").remove();  
		    $(".datagrid-mask-msg").remove();  
		}
		var tnum;//定义一个记录当前是第几页的数据
		//表级样本上一张表
		function tSampleViewBefore(){
			var num=tnum-1;
			if(num==-1){
				$.messager.alert('成功',"当前已是第一张表",'info');
			}else{
				tSampleView(datas,num);
			}
		}
		//表级样本下一张表
		function tSampleViewNext(){
			var num=tnum+1;
			if(datas.length==num){
				$.messager.alert('成功',"当前已是最后一张表",'info');
			}else{
				tSampleView(datas,num);
			}	
		}
		//表级样本查看抽取方法
		function tSampleView(datas,num){
			var owner;
			var tableName;
			var eles="";
			var stats="";
			$.each(datas,function(i,n){
				if(i==num){
					tnum=num;
					owner=n.tableOwner;
					tableName=n.tableName;
//					alert(encodeURIComponent(encodeURIComponent(tableName)));
					
					return false;
				}
			});
			//获取下拉菜单的值
			$.ajax({
				url:'${pageContext.request.contextPath}/task/scan/getElementsByTemplateId.do?templateId=${param.templateId}',
				method:'post',
				dataType:'json',
				success:function(data){
					$.each(data,function(i,v){
						//alert(v.elementId);
						eles+='<option value='+v.elementId+'>'+v.elementName+'</option>';
					});
				}
			});
			$.ajax({
				url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=scanResultStatus',
				method:'post',
				dataType:'json',
				success:function(data){
					$.each(data,function(i,v){
						stats+='<option value='+v.code+'>'+v.value+'</option>';
					});
				}
			});
			$.ajax({
				url:'${pageContext.request.contextPath}/task/scan/tableSampleView.do?sourceTargetId='+sourceId+'&owner='+encodeURIComponent(owner)+'&tableName='+encodeURIComponent(encodeURIComponent(tableName))+'&scanTaskId='+scanTaskId,
				method:'post',
				dataType:"json",
				success:function(data){
					if(data.rows==null){
						$.messager.alert('失败',data.message, 'error');
						return;					
					}
					//加载表格数据
					var columns = new Array(); //定义列集合  
					var colNames=[];//定义列名集合
			        var row = data.rows[0];        //获取首行数据  
			        //debugger;
			        //根据首行数据创建columns配置  
			        var selectOBJ1 = {};
			        var selectOBJ2 = {};
			        var inputOBJ3={};
			        $.each(row, function(i, v) { 
			        		//alert('i=:'+i);
			        		//alert(v);
			        		//alert(row);
			                var column = {};  
			                column["title"] =  i;//我这里默认用键值做title，一般可以根据键值自定义  
			                column["width"] = 100;  
			                column["field"] =  i;//数据的键值就是field  
			                column["align"] = "center";  			             
			                columns.push(column);//放入定义数组  
			                colNames.push(i);
			                if(i.indexOf('#')>=0){//包含#,替换
			                	var _i=i.replace('#','');
				                inputOBJ3[i] = "<input id='"+_i+"3' name='scanResultsId' type='text' style='display:none;'>";
				                selectOBJ1[i] = "<select id='"+_i+"1' name='elementId'>"+eles+"</select>";
				                selectOBJ2[i] = "<select id='"+_i+"2' name='status'>"+stats+"</select>";
			                }else if(i.indexOf(".")>0){
			                   	//newColumnName=newColumnName.replace(/\./g,'\\.');
			                	var _i=i.replace(/\./g,'');
				                inputOBJ3[i] = "<input id='"+_i+"3' name='scanResultsId' type='text' style='display:none;'>";
				                selectOBJ1[i] = "<select id='"+_i+"1' name='elementId'>"+eles+"</select>";
				                selectOBJ2[i] = "<select id='"+_i+"2' name='status'>"+stats+"</select>";
			             
			                }else{
			                	inputOBJ3[i] = "<input id='"+i+"3' name='scanResultsId' type='text' style='display:none;'>";
				                selectOBJ1[i] = "<select id='"+i+"1' name='elementId'>"+eles+"</select>";
				                selectOBJ2[i] = "<select id='"+i+"2' name='status'>"+stats+"</select>";
			                }
			        });  
			        if(data.rows.length>=1){
			        	data.rows.push(inputOBJ3);
			        }
			        data.rows.push(selectOBJ1);
			        data.rows.push(selectOBJ2);
			        //实例化一个datagrid  
			        $('#Tsampledg').datagrid({  
			            columns : [columns],
			            onLoadSuccess:function(){
			        		var len = $("div.datagrid-cell-rownumber").length;
			        		$("div.datagrid-cell-rownumber:gt("+(len-4)+")").html("");
			        		//$("#scanSampleTable tr").eq(len-3).hide();
			            }
			        }).datagrid("loadData", data);//实例化之后立刻载入数据源
			        //下拉菜单默认选中
			        $.ajax({
			        	url:'${pageContext.request.contextPath}/task/scan/getScanConfResultNoPage.do?scanTaskId='+scanTaskId+'&tableOwner='+owner+'&tableName='+tableName,
			        	method:'post',
			        	dataType:'json',
			 			success:function(data){
			 				$.each(data,function(i,v){
			 					var newColumnName=v.columnName;
			 					//alert(colNames+";;;;;"+newColumnName);
			 					//$.inArray(newColumnName, colNames)
			 					if($.inArray(newColumnName, colNames)>=0){//包含该列
			 						if(newColumnName.indexOf('#')>=0){//包含#,替换
					                	newColumnName=newColumnName.replace('#','');
					                }else if(newColumnName.indexOf(".")>0){
					                	//newColumnName=newColumnName.replace(/\./g,'\\.');
					                	newColumnName=newColumnName.replace(/\./g,'');
					                }
			 						$('#'+newColumnName+"1").val(v.elementId);
			 						$('#'+newColumnName+"2").val(v.status);
			 						$('#'+newColumnName+"3").val(v.scanResultsId);
			 					}
			 				});
			 			}
			        });
			        	
					$('#scanSampleTable').window({    
						    width:900,    
						    height:460,
						    title:'表:'+tableName,
						    constrain:true,
						    inline:true,
						    shadow:true,    
						   // modal:true,
						    closed:false
					});
			      	$('#scanSampleTable').window('open');
			      	$('#scanSampleTable').window('center');
				}
           	});
		}
		
		//表级样本保存修改
		function saveTableSample(){
			var opts = $('#Tsampledg').datagrid('getColumnFields');//获取列名
			var _list={};//拼装数据
			$.each(opts,function(i,v){
				
				//	alert(v);
					
				if(v.indexOf('#')>=0){//包含#,替换
					//alert(v);
                	v=v.replace('#','');
                	//alert(v);
                }else if(v.indexOf(".")>0){
                	v=v.replace(/\./g,'');
                }
				var id=$('#'+v+"3").val();//获取主键
				var eId=$('#'+v+"1").val();//获取elementId
				var status=$('#'+v+"2").val();//获取状态
				_list["scanResults["+i+"].scanResultsId"]=id;
				_list["scanResults["+i+"].elementId"]=eId;
				_list["scanResults["+i+"].status"]=status;
			});
			//保存
			$.ajax({
				url:'${pageContext.request.contextPath}/task/scan/saveTableSampleEdit.do?templateId='+templateId,
				data:_list,
				dataType:'json',
				type:'post',
				success:function(data){
					$('#dg').datagrid('reload');	
					$.messager.alert('成功',data.message,'info');
				},
				error:function(){
					$.messager.alert('失败',"更新失败", 'error');
				}
			});
		}
		
		//单个删除
		function delResult(scanResultsId){
			$.messager.confirm('提示','确认删除该数据?',function(flag){
				if(flag){
					delScanResult(scanResultsId);
				}
			});
		}
		
		//删除抽取的方法
		function delScanResult(scanResultsId){
			//alert(scanResultsId);
			$.ajax({
		    	cache: true,
		        type: "POST",
		        url:"${pageContext.request.contextPath}/task/scan/delScanResults.do?ids="+scanResultsId,
		        dataType:"json",
		        success: function(data) {
		        	if(data.success){ 
						//$.messager.alert('成功',data.message, 'info');
						$('#dg').datagrid('reload');
					}
		        }
		    });
		}
		
		//样本查看(列级)
		function sample(scanResultsId,tableOwner,tableName,columnName,status,elementId){
		//	alert(sourceId+"-"+tableOwner+"-"+tableName+"-"+columnName+"-"+templateId);
		
		// alert((columnName.indexOf("XML字段") != -1));
		
		if(columnName.indexOf("XML字段") != -1 ){
			columnName = columnName.split("(")[0];
		 
		// alert('>>'+columnName);
		 
		}
		// alert(columnName);
		
		
			//加载表单数据
		  	$('#scanID').val(scanResultsId);
		//	alert(scanResultsId);
			$('#containList').datagrid({
				url:'${pageContext.request.contextPath}/task/scan/sampleView.do?sourceTargetId='+sourceId+'&owner='+encodeURIComponent(tableOwner)+'&tableName='+encodeURIComponent(encodeURIComponent(tableName))+'&colName='+encodeURIComponent(encodeURIComponent(columnName))+'&scanTaskId='+scanTaskId,    
				checkOnSelect: true,
				singleSelect:false,
				fitColumns:true,
				pagination:false,
				nowrap:false, 
				//loader:myLoader,
				//pageList: [3, 5, 10],
			    columns:[[    
			    	//{field:"ck",width:100},
					{field:columnName,
					title:"列名:"+columnName,
					width:150,
					halign:'center',
				// formatter: function (value) {  return "<span title='" + value + "'>" + value + "</span>";  }
                   formatter: function (value) { return "<pre style='line-height:normal'>"+value+"</pre>"; }
					} ]]
			});
			$('#getElementId').combobox({
				onLoadSuccess:function(param){
					$(this).combobox('select',elementId);
				}
			});
			$('#getStatus').combobox({
				onLoadSuccess:function(param){
					$(this).combobox('select',status);
				}
			});
			
			$('#scanSample').window({    
				    width:860,    
				    height:400,
				    title:'样本查看',
				    constrain:true,
				    inline:true,
				    shadow:true,    
				    modal:true,
				    closed:false
			});
	      	$('#scanSample').window('open');
	      	$('#scanSample').window('center');
	      	
				  	$('#containList').datagrid({
		  		loadFilter:function(data){
		  			if(data.rows){
		  				return data;
		  			}else{
						$.messager.alert('失败',data.message, 'error');
		  			}
				}
		  	});
		}
		
		//查看样本表格分页
		function myLoader(param, success, error) {  
		    var that = $(this);  
		    var opts = that.datagrid("options");  
		    if (!opts.url) {  
		        return false;  
		    }  
		    var cache = that.data().datagrid.cache;  
		    if (!cache) {  
		        $.ajax({  
		            type: opts.method,  
		            url: opts.url,  
		            data: param,  
		            dataType: "json",  
		            success: function (data) {  
		                that.data().datagrid['cache'] = data;  
		                success(bulidData(data));  
		            },  
		            error: function () {  
		                error.apply(this, arguments);  
		            }  
		        });  
		    } else {  
		        success(bulidData(cache));  
		    }  
		    function bulidData(data) {  
		        var temp = $.extend({}, data);  
		        var tempRows = [];  
		        var start = (param.page - 1) * parseInt(param.rows);  
		        var end = start + parseInt(param.rows);  
		        var rows = data.rows;  
		        for (var i = start; i < end; i++) {  
		            if (rows[i]) {  
		                tempRows.push(rows[i]);  
		            } else {  
		                break;  
		            }  
		        }  
		        temp.rows = tempRows;  
		        return temp;  
		    }  
		}
		
		//保存样本编辑
		function submitForm(){
			//alert($('#scanId').val());
			$('#updateBySample').form('submit',{ 
	            url:'${pageContext.request.contextPath}/task/scan/updateScanResultBySample.do?templateId='+templateId, 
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
							$('#scanSample').window('close');
					}
					else{
					     $.messager.alert('失败', json.message, 'error');
					}
				}    
		 });
		}
		
		//导出excel
		function exportExcel(){
			// alert($("#sensitive").val()) ;
			 var sensitive = $("#sensitive").val()
			var url="${pageContext.request.contextPath}/task/scan/exportExcel.do?scanTaskId="+scanTaskId+"&sensitive="+sensitive;
			window.location.href = url;
		}
		
		//保存行编辑
		function saverow(target){
		    $('#dg').datagrid('endEdit', getRowIndex(target));
		}
		//取消行编辑
		function cancelrow(target){
		    $('#dg').datagrid('cancelEdit', getRowIndex(target));
		}
		//开启行编辑
		function editrow(target){
    		$('#dg').datagrid('beginEdit', getRowIndex(target));
		}
		//行编辑所需方法
		function getRowIndex(target){
		    var tr = $(target).closest('tr.datagrid-row');
		    return parseInt(tr.attr('datagrid-row-index'));
		}
		function operate(value, row, index) {
		    return '<a title="删除" href="javascript:void(0)" onclick="delResult(\''+row.scanResultsId+'\')" class="operate-icon icon-cancel"></a><a title="样本" href="javascript:void(0)" onclick="sample(\''+row.scanResultsId+'\',\''+row.tableOwner+'\',\''+row.tableName+'\',\''+row.columnName+'\',\''+row.status+'\',\''+row.elementId+'\')" class="operate-icon icon-sample"></a>';  
		} 
		
		$(function(){
			var a = $('#dg').attr('title');
			//alert(a);
			var cc= '<%=ccc%>';
			if('manual'==cc){
				$('.panel-title').text('手工配置-导入信息');
			}else{
				$('.panel-title').text('扫描配置-导入信息');
			}
			
		});
		function returnLevel(){
			if(type=='scan'){
				$("#returnlevel").attr("href","./scan_conf.jsp");
			}
			if(type=='manual'){
				$("#returnlevel").attr("href","./manual_scan_configuration.jsp");
			}
		}		
		function funcImport(){
			 //excel导入
				$('#import').upload({
					action:'${pageContext.request.contextPath}/task/scan/importExcel.do?scanTaskId='+scanTaskId+'&aa=aa',
					name: 'uploadfile', //文件名
					autoSubmit: true,  // 选中文件提交表单 
					onSubmit: function() {
						onloading();
					},
					onComplete: function (data, self, element) { 
						removeload();
						var json = $.parseJSON(data);
		            	if(json.success){
		            		//导入成功，提示成功
		            		$.messager.alert('提示信息',json.message,'info');
		            		$('#dg').datagrid('reload');
		            	} else {
		            		//导入失败
		            		$.messager.alert('提示信息',json.message,'warning');
		            	}
		            	$('.wrapFile').remove();
		            	var fileBtn=$('<a id="import" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true">导入</a>');
		            	$('.scanBUttonW').append(fileBtn);
		            	$('#import').linkbutton();
		            	funcImport();
		            }  
				});
			//  return  $(".scanView #tb div input[name='uploadfile']").click();
		}
			//17-5-25 qsf  排序
	 function alertColumn(sort,order){ 
     //  alert(sort+'-'+order);  
        $("#taskList").datagrid("reload");
     } 	
     
     function rataDetails(scanResultsId){
			$.ajax({
				type:"POST",
		        url:"${pageContext.request.contextPath}/task/scan/getPercentByScanResultsId.do?scanResultsId="+scanResultsId,
		        dataType:"json",
		        success: function(data) {
		        	console.log(data)
		        	var val='<div id="smallWin">' ;
		        	
		        	for(var i=0; i<data.length; i++){
									val += '<p class="rateDetails"><a href="javascript:;" elementId='+data[i].elementId
									+' scanResultsId='+scanResultsId
									+' selectedAlgorithm='+data[i].selectedAlgorithm
									+' attribute1='+data[i].attribute1+'><span>'+data[i].elementName+'</span><span> '+data[i].attribute1+' </span></a></p>'
								}
					//var jiedian = $(val + '</div>');
		        	$(".rataContent").empty();
		        	$(".rataContent").append($(val + '</div>'));
		        }
			});
			$('.rateDetails a').click(function(){
				var $this = $(this);
				var scanResultsId = $this.attr("scanResultsId"); 
				var eId = $this.attr("elementId");
				var securityRuleId = $this.attr("selectedAlgorithm");
				var attribute1 = $this.attr("attribute1");
				attribute1 = attribute1.replace("%","");
				//alert(attribute1);
			
				$.ajax({//保存改动
									url:"${pageContext.request.contextPath}/task/scan/updateScanResult.do?scanResultsId="+
									scanResultsId+"&elementId="+eId+"&attribute1="+attribute1+"&selectedAlgorithm="+securityRuleId,
									async: true,
									success:function(data){
										$("#dg").datagrid('reload');
										$("#rataDet").window('close');
									},
									error:function(){
							       		$.messager.alert('失败', json.message, 'error');
							        }
								});
			
				
			})
			$("#rataDet").window({
				width:300,
				height:200,
				title:'匹配率详情 ',
				modal:true,
				minimizable:false,
				maximizable:false,
				collapsible:false
			});
			$("#rateDet").css("display","block");
		}   
		
		
		$(function(){
			//同步到白名单
			$('#synchronization').click(function(){
				$.ajax({
		           		url:"${pageContext.request.contextPath}/data/hdst/selectSourceTargetById.do?id="+sourceId,
						dataType:"json",
						success: function(data) {
							if('FILE'==data.mediaType){
								$.messager.alert('提示', '文件不支持同步白名单!', 'info');  //提示信息 
								return;
							}else{
								$.ajax({
					           		url:"${pageContext.request.contextPath}/whiteList/synchronization.do?scanTaskId="+scanTaskId,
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
					
				
			});
			
		});
     
	</script>
</head>
<body class="easyui-layout" id="scanEditWid">
<input class="easyui-validatebox" id="scanId" type="text" name="scanResultsId" data-options="required:false" style="display:none;"/>
	<div class="tmcpCenter scanView checkAllBlock" region="center" >
		<div class="comeBackFr"><a id="returnlevel" href="#" onclick="returnLevel()">返回</a></div>
		<div id="dg" title="扫描配置-导入信息"  style="height: 100%; width: 100%;"
		data-options="rownumbers:true,
			 		autoRowHeight:false,
					pagination:true,
					pageSize:10"></div>
		
		<div id="tb" class="clearfix" style="padding:5px;height:auto;display:none;">
			
			<div class="scanBUttonW">
				

				
			</div>
		</div>
	</div>
	
	<div class="tmcpCenter">
		<!-- 扫描样本 (列级)-->
		<div id="scanSample" class="easyui-window" title="样本" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="width:280px;display:none;">		
			<div id="containList"
					data-options="rownumbers:true,
			 		autoRowHeight:false,
					pagination:true,
					pageSize:10"></div>
			<div id="tb" class="clearfix scanSample" style="padding:5px;height:auto">	
				<div>
				<form id="updateBySample" method="post" enctype="application/x-www-form-urlencoded; charset=utf-8">
					<input class="easyui-validatebox" id="scanID" type="text" name="scanResultsId" data-options="required:false" style="display:none;"/>
					<span class="toolSpan" style="margin-right:0">
						<input id="getElementId" name="elementId" class="easyui-combobox" style="width:388px"
		    				data-options="valueField:'elementId',textField:'elementName',
		    				url:'${pageContext.request.contextPath}/task/scan/getElementsByTemplateId.do?templateId=${param.templateId}'"/>
					</span>							
					<span class="toolSpan" style="margin-right:0">
						<input id="getStatus" name="status" class="easyui-combobox" style="width:388px"
		    				data-options="valueField:'code',textField:'value',
		    				url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=scanResultStatus'"/>
					</span>
				</form>
				</div>
				<div class="submitButton">
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
				</div>
			</div>
		</div>
	</div>
	<!-- 扫描样本(表级) -->
	<div class="tmcpCenter">
		<!-- 扫描样本 -->
		<div id="scanSampleTable" class="easyui-window" title="样本" data-options="modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true" style="width:280px;display:none;">		
			<div id="Tsampledg"
					data-options="rownumbers:true,
			 		autoRowHeight:false"></div>
			 <div class="clearfix">
				<div class="submitBTL" style="padding:5px;">
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="saveTableSample()">保存</button>
				</div>
				<div id="tsampleButton" class="clearfix" style="padding:5px;height:auto">		
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="tSampleViewBefore()">上一页</button>
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="tSampleViewNext()">下一页</button>
				</div>
			</div>
		</div>
	</div>
	
	<div id="rataDet" style="width:280px;display:none;">
		<div class="rataContent" style="padding:10px;"></div>
	</div>	
			
</body>
</html>