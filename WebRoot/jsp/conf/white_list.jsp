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
	<title>白名单</title>
    <%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/icon.css">
	<style type="text/css">
	
		.widthSearch {width:800px;}
		
	</style>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/jquery.ocupload-1.1.2.js"></script>
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
		$.ajaxSettings.async = false;//设置为同步
		var scanResultStatusMap=getmap("scanResultStatus");//获取数据字典参数对应的值
		var scanResultScanWayMap=getmap("method");//获取数据字典参数对应的值
		var scanTaskId='${param.scanTaskId}';//扫描任务主键
		var sourceId='${param.sourceId}';//源id
		var templateId='${param.templateId}';//模板id
		var type='${param.type}'
		var datas=[];//定义一个数组存放所有的结果信息(根据用户名表名去重后的)
		$(function(){
			//alert('${param.scanTaskId}');
			/*表格数据的显示*/
			$('#dg').datagrid({
				url:'${pageContext.request.contextPath}/whiteList/getScanConfResult.do',    
				checkOnSelect: true,
				//iconCls:'icon-edit',
				singleSelect:false,
				fitColumns:true,
				pageList: [10, 20, 50],
			    columns:[[    
			    	{field:"ck",checkbox:"true",width:100},
					{field:'scanResultsId',title:'id',width:100,hidden:true},
					{field:'attribute5',title:'库名',width:120},
					{field:'tableOwner',title:'用户',width:120},
					{field:'tableName',title:'表',width:150},
					{field:'columnName',title:'列',width:150},
					{field:'elementId',title:'eleId',width:120,hidden:true},
					{field:'elementName',title:'敏感信息',width:202},
					{field:'securityRuleName',title:'脱敏算法',width:120},
					{field:'scanDate',title:'扫描日期',width:210,hidden:true},
					{field:'status',title:'状态',width:80,
						formatter:function(value,row,index){
								return scanResultStatusMap.get(value);
						},
						editor:{
							type:'combobox',
							options:{
								url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=scanResultStatus',
								width:80,
								valueField:'code',
								textField:'value',
								editable:false,
								required:true
							}
						}
					},
					{field:'scanWay',title:'扫描方式',width:100,hidden:true,formatter:function(value,row,index){return scanResultScanWayMap.get(value);}},
					{field:'edit',title:'编辑',width:80,formatter:function(value,row,index){
							if (row.editing){
								var s = '<a href="javascript:void(0)" onclick="saverow(this)">保存</a> ';
								var c = '<a href="javascript:void(0)" onclick="cancelrow(this)">取消</a>';
								return s+c;
							} else {
								var e = '<a href="javascript:void(0)" onclick="editrow(this)">编辑</a> ';
								return e;
							}
						}
					},
					{field:'operate',title:'操作',formatter:operate,width:100}
			    ]],
			    toolbar:"#tb",
	            onEndEdit:function(index,row){
					var ed2=$(this).datagrid('getEditor',{
						index:index,
						field:'status'
					});
					
	            	var status=$(ed2.target).combobox('getValue');
	            	$.ajax({//保存改动
									url:"${pageContext.request.contextPath}/whiteList/updateScanResult.do?scanResultsId="+
									row.scanResultsId+"&status="+status,
									async: true,
									success:function(data){
									},
									error:function(){
							       		$.messager.alert('失败', json.message, 'error');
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
			
			  //excel导入
				$('#import').upload({
					action:'${pageContext.request.contextPath}/whiteListImp/importExcel.do',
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
		            }  
				});

			     
			//搜索
			$("#search").click(function(){
				var url='${pageContext.request.contextPath}/whiteList/getScanConfResult.do?aa='+scanTaskId+'&'+$("#myform").serialize();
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
					}
				});
				var selectedArray = $('#dg').datagrid('getSelections');
				if(selectedArray.length==0){
					tSampleView(datas,0);//从第一张表开始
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
				url:'${pageContext.request.contextPath}/task/scan/tableSampleView.do?sourceTargetId='+sourceId+'&owner='+owner+'&tableName='+tableName+'&scanTaskId='+scanTaskId,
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
			                }else{
			                	inputOBJ3[i] = "<input id='"+i+"3' name='scanResultsId' type='text' style='display:none;'>";
				                selectOBJ1[i] = "<select id='"+i+"1' name='elementId'>"+eles+"</select>";
				                selectOBJ2[i] = "<select id='"+i+"2' name='status'>"+stats+"</select>";
			                }
			        });  
			        if(data.rows.length>1){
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
					                }
			 						//alert(v.scanResultsId);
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
				if(v.indexOf('#')>=0){//包含#,替换
					//alert(v);
                	v=v.replace('#','');
                	//alert(v);
                }
				var id=$('#'+v+"3").val();//获取主键
				var eId=$('#'+v+"1").val();//获取elementId
				var status=$('#'+v+"2").val();//获取状态
				//alert(i+'=='+id+'=='+eId+'=='+status);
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
		        url:"${pageContext.request.contextPath}/whiteList/delScanResults.do?ids="+scanResultsId,
		        dataType:"json",
		        success: function(data) {
		        	if(data.success){ 
						//$.messager.alert('成功',data.message, 'info');
						$('#dg').datagrid('reload');
					}
		        }
		    });
		}
		
		
		//导出excel
		function exportExcel(){
			var database = $("#attribute5").val(); 
			if (database.replace(/(^s*)|(s*$)/g, "").length ==0) 
			{ 
				alert('请选择需要导出的库名！'); 
				return ;
			} 
			var url="${pageContext.request.contextPath}/whiteListExp/exportExcel.do?attribute5="+database
			+"&tableOwner="+$("#tableOwner").val()
			+"&tableName="+$("#tableName").val();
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
		    return '<a title="删除" href="javascript:void(0)" onclick="delResult(\''+row.scanResultsId+'\')" class="operate-icon icon-cancel"></a>';  
		} 
		
	
		function returnLevel(){
			if(type=='scan'){
				$("#returnlevel").attr("href","./scan_conf.jsp");
			}
			if(type=='manual'){
				$("#returnlevel").attr("href","./manual_scan_configuration.jsp");
			}
		}		
	
	</script>
</head>
<body class="easyui-layout" id="scanEditWid">
<input class="easyui-validatebox" id="scanId" type="text" name="scanResultsId" data-options="required:false" style="display:none;"/>
	<div class="tmcpCenter scanView checkAllBlock" region="center" >
		<div id="dg" title="白名单"  style="height: 100%; width: 100%;"
		data-options="rownumbers:true,
			 		autoRowHeight:false,
					pagination:true,
					pageSize:10"></div>
		
		<div id="tb" class="clearfix" style="padding:5px;height:auto;display:none;">
			<form id="myform" method="post" enctype="application/x-www-form-urlencoded" style="width:100%;float:left;">
				<div class="widthSearch">
					<span class="toolSpan">
						<span class="toolName">库名:</span>
						<input id='attribute5' name="attribute5" type="text" style="border:1px solid #dadada;">	
					</span>
					<span class="toolSpan">
						<span class="toolName">用户:</span>
						<input id='tableOwner' name="tableOwner" type="text" style="border:1px solid #dadada;">	
					</span>
					<span class="toolSpan">
						<span class="toolName">表：</span>
						<input id='tableName' name="tableName" type="text" style="border:1px solid #dadada;">
					</span>	
					<a id="search" href="javascript:void(0);" class="easyui-linkbutton">查&nbsp;询</a>	
						
					<!--<span class="toolSpan">
						<span class="toolName">扫描方式:</span>
						<input name="scanWay" class="easyui-combobox" style="width:100px"
							data-options="valueField:'code',textField:'value',
							url:'${pageContext.request.contextPath }/sys/dict/getdictByParentCode.do?code=method',
							loadFilter:function(data){data.unshift({code:'',value:'-请选择-'});return data;}"/>
					</span>
					<span class="toolSpan">
						<span class="toolName">扫描起始日期:</span>				
						<input name="startDate" class="easyui-datebox" data-options="sharedCalendar:'#cc'">
					</span>	
					<span class="toolSpan">
						<span class="toolName">扫描结束日期：</span>			
						<input name="endDate" class="easyui-datebox" data-options="sharedCalendar:'#cc'">
					</span>
					<span class="toolSpan">
						<span class="toolName">
							&nbsp;
						</span>	
						<a id="search" href="javascript:void(0);" class="easyui-linkbutton">查&nbsp;询</a>		
					</span> 
					<div id="cc" class="easyui-calendar"></div> -->
				</div>
			</form>
			<div>
				<a id="import" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-enter" plain="true">导入</a>
				<a id="export" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-out" plain="true" onclick="exportExcel()">导出</a>
				<a id="delResults" href="javascript:void(0)" class="easyui-linkbutton" iconCls="icon-cancel" plain="true">删除</a>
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
s			
</body>
</html>