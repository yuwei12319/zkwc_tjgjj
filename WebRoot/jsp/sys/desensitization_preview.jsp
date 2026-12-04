<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<title>脱敏预览</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript">
	$.ajaxSettings.async = false;	
	
	$(function(){
		//表字段算法设置表格
		function algorithmSet(){
			$(".algSettings").show();
			//zxs add 2017-4-21
			var dataSourceId = $("#datasourceIdAndName").combobox("getValue");
			var userName=$("#schemas").combobox('getText');
			var tablesNames=$("#allDesenTb").combobox('getText');
			var dataSourcetype=isFileOrDataBase(dataSourceId);
			//zxs add end 2017-4-21
			$('#previewTbCol').datagrid({   
		    	url:"${pageContext.request.contextPath}/cong/manual/queryAllColumnsPreview.do?dataSourceId="+dataSourceId+"&userName="+userName+"&tablesNames="+tablesNames+"&dataSourcetype="+dataSourcetype,
		    	columns:[[
		        	{field:'targetName',title:'字段',width:'38%'}, 
		        	{field: 'SysCode', title: '算法', width: '58%', align: 'left', 
		        		formatter:function(value,row,index)
		        		{return '<span class="toolSelSe"><input class="previewCombo" style="width:90%!important;"  class="easyui-combobox" data-options="valueField:\'code\',textField:\'value\',url:\'${pageContext.request.contextPath}/cong/manual/getAllAlgorithmIdAndName.do\',loadFilter:function(data){data.unshift({code:\'\',value:\'-请选择-\'});return data;}" /></span>';}
		        	}
			    	]],
			    height:234,
			    fitColumns:true,
			    rownumbers:true
			});
			$(".previewCombo").combobox();  
		}
		
		var index = 0;
		
			//自定义
			$("#addViewBtn").click(function(){
				var objPre=$('<div class="addListPre"><span>'+
								'<label>输入&nbsp;: </label>'+
								'<input class="easyui-validatebox" rel="aaa'+index+'" type="text">'+
							'</span>'+
							'<span>'+
								'<label> 算法&nbsp;: </label>'+
								'<input class="easyui-combobox" rel="bbb'+index+'" style="width: 120px;" ' +
								
								'data-options="valueField:\'code\',textField:\'value\',url:\'${pageContext.request.contextPath}/cong/manual/getAllAlgorithmIdAndName.do\',loadFilter:function(data){data.unshift({code:\'\',value:\'-请选择-\'});return data;}"'+
								
								
								' />'+	
							'</span>'+
							'<a class="del operate-icon icon-cancel" href="javascript:;"></a></div>')
							
				$(".addPreview").append(objPre);
				$('.easyui-combobox').combobox();
				$('.easyui-validatebox').validatebox();  
				$("body").on("click","a.del",function(){
					$(this).closest("div").remove();
				});
				index++;
			});
			
			$(".desenSetAll").click(function(){
				$("#userSetPreview").hide();
				$("#allPreview").show();
			});
			$(".desenSetUser").click(function(){
				$("#userSetPreview").show();
				$("#allPreview").hide();
			})
			$("#userSetPreview").hide();
			
		
		//zxs add 2017-04-21
		
		
		//判断是数据库还是文件源(2)
		function isFileOrDataBase(dataSourceId){
			var fileOrDatabase ="";
			$.ajax({
				type:"POST",
		        url:"${pageContext.request.contextPath}/cong/manual/isFileOrDataBase.do", 
				data: {dataSourceId:dataSourceId},
		        dataType:"json",
		        success: function(data) {
					fileOrDatabase =data.value;
		        }
			});
			return fileOrDatabase;
			
		}
		//根据选中的源id查询shcemas
		function getSchemas(dataSourceId,dataSourcetype){
			$.ajax({
				type:"POST",
		        url:"${pageContext.request.contextPath}/cong/manual/getScanedUsersPreview.do", 
				data: {dataSourceId:dataSourceId,dataSourcetype:dataSourcetype},
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#schemas').combobox('loadData',data);
		        }
			});
		}
		function hideOrShow(flag){
			if('FILE'==flag){
				
				$('#schemasspan').hide();
				
			}else{
				$('#schemasspan').show();
			}
			//$('#schemas').empty();
			//$('#allDesenTb').empty();
		}
		function getFileName(){
			var dataSourceId = $("#datasourceIdAndName").combobox("getValue");
			var url="${pageContext.request.contextPath}/cong/manual/getFileNamePreview.do?dataSourceId="+dataSourceId; 
			$.ajax({
				type:"get",
		        url:url, 
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#allDesenTb').combobox('loadData',data);
		        }
			});
		}
		//对应数据源的onchange事件
		$("#datasourceIdAndName").combobox({  
	        onChange:function(){
			var dataSourceId = $("#datasourceIdAndName").combobox("getValue"); 
			var dataSourcetype= "";
			//根据id发请求判断是文件源还是数据库源
			var fileOrDB = isFileOrDataBase(dataSourceId);
			if('FILE'==fileOrDB){
				//是文件隐藏用户input
				var flag="FILE";
				hideOrShow(flag);
				dataSourcetype=flag;
				//直接查询文件名
				getFileName();
			}else{
				
				//是数据库发请求查询用户
				var flag="DB";
				hideOrShow(flag);
				dataSourcetype=flag;
				getSchemas(dataSourceId,dataSourcetype);
			}
			
	       }  
	     }); 
		
		
		
		//根据源id和shcemas查询用户下的表名或文件名
		
		$("#schemas").combobox({
		
	        onChange:function(){
			var dataSourceId = $("#datasourceIdAndName").combobox("getValue");
			var flag =isFileOrDataBase(dataSourceId);
			//alert(dataSourceId);
			var userName =$("#schemas").combobox('getText');
			var dataSourceName= "";
			var url = "";
			if("DB"==flag){
				url="${pageContext.request.contextPath}/cong/manual/queryAllTablesNamesPreview.do?dataSourceId="+dataSourceId+"&userName="+userName; 
			}
			$.ajax({
				type:"get",
		        url:url, 
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#allDesenTb').combobox('loadData',data);
		        }
			});
	       }  
	     });
		
		$("#allDesenTb").combobox({
			onChange:function(){
				algorithmSet();
				
			}
			
		});
		//zxs add end 2017-04-21
	});
	</script>
	<!-- zxs add 2017-4-24 -->
	<script type="text/javascript">
		/**
		 * 通过遍历获得选中的算法和输入的字段(有效的)
		 */
		function getValueAndAndAlgorithm(){
			var  valueAndAndAlgorithm ="";
			//页面固定的
			var value = $('#existsDiv input:first').val();
			var algorithm =$('#existsDiv input:last').val();
			if(""!=value&&""!=algorithm){
				valueAndAndAlgorithm+=value+'<>'+algorithm+'^;^';
			}
			//js生成的
			var aarra = $("input[rel^='aaa']");
			var aarrb = $("input[rel^='bbb']");
			for(var i=0;i<aarra.length;i++){
				value = $(aarra[i]).val();
				algorithm = $(aarrb[i]).val();
				if(""!=value&&""!=algorithm&&null!=value&&null!=algorithm){
					valueAndAndAlgorithm+=value+'<>'+algorithm+'^;^';
				}
			}
			return valueAndAndAlgorithm;
		}
		
		
			
		/**
		 * 通过遍历获得选中的算法的字段名称和算法id(有效的)
		 */
		function getColumnNameAndAlgorithm(){
			//存在问题不影响使用 
			var tableTr = $('.datagrid-btable tr');
			var columnNameAndAlgorithmId ="";
			$(tableTr).each(function(i){
				var algorithmId =  $(tableTr[i]).find('input:first').val();
				if(""!=algorithmId&&null!=algorithmId){
					var columnName = $(tableTr[i]).find('td:first div').text();
					columnNameAndAlgorithmId+=columnName+'<>'+algorithmId+'^;^';
				}
			});
		//	alert(columnNameAndAlgorithmId);
			return columnNameAndAlgorithmId;
		}
		
		//判断是数据库还是文件源(2)
		function isFileOrDataBase(dataSourceId){
			var fileOrDatabase ="";
			$.ajax({
				type:"POST",
		        url:"${pageContext.request.contextPath}/cong/manual/isFileOrDataBase.do", 
				data: {dataSourceId:dataSourceId},
		        dataType:"json",
		        success: function(data) {
					fileOrDatabase =data.value;
		        }
			});
			return fileOrDatabase;
			
		}
		
		function desenALLTable(){
			
			var viewRadio = $('input[name="viewRadio"]:checked').val();
			var dataSourceId = "";
			var userName="";
			var tablesNames="";
			var dataSourcetype="";
			var columnNameAndAlgorithmId = "";
			
			
			//全部脱敏预览表格
			if(0==viewRadio){
				//获得有效的字段算法
				columnNameAndAlgorithmId = getColumnNameAndAlgorithm();
				dataSourceId = $("#datasourceIdAndName").combobox("getValue");
				userName=$("#schemas").combobox('getText');
				tablesNames=$("#allDesenTb").combobox('getText');
				dataSourcetype=isFileOrDataBase(dataSourceId);
				$.ajax({
					type:"POST",
			        url:"${pageContext.request.contextPath}/mask/preview/executeMaskPreview.do", 
					data: {columnNameAndAlgorithmId:columnNameAndAlgorithmId,sourceId: dataSourceId,schemas:userName,tableName:tablesNames,viewRadio:viewRadio},
			        dataType:"json",
			        success: function(data) {
						var colArr = [];
						var firstRowArr = [];
						var secondRowArr = [];
						$.each(data.titles,function(){
							var fieldName = this+"";
							firstRowArr.push({title:fieldName,"colspan":2});
							secondRowArr.push({field:fieldName+"Before",title:'脱敏前'});
							secondRowArr.push({field:fieldName+"After",title:'脱敏后'});
						});
						var dataArr = data.dataList;
						colArr.push(firstRowArr);
						colArr.push(secondRowArr);
						$("#previewTbdesen").datagrid({columns:colArr,data:dataArr,height:234});
			        }
			});
			//自定义	
			}else{
				//获得有效的字段算法
				columnNameAndAlgorithmId = getValueAndAndAlgorithm();
				$('#customPreview').datagrid({	
			    	url:"${pageContext.request.contextPath}/mask/preview/executeMaskPreview.do", 
			    	queryParams: {columnNameAndAlgorithmId:columnNameAndAlgorithmId,sourceId: dataSourceId,schemas:userName,tableName:tablesNames,viewRadio:viewRadio},
			    	checkOnSelect: true,
					singleSelect:true,
					fitColumns:true,
			    	columns:[[{field:'Before',title:'脱敏前',width:'50%'},{field:'After',title:'脱敏后',width:'50%'}]]
				});
			}
			
			
		
		}
		
	</script>
	<!-- zxs add end  2017-4-24 -->
</head>
<body class="easyui-layout tmcpLayout">
	<div id="desenPreview" class="tmcpCenter" region="center">
		<div class="easyui-panel"  style="height:100%">	    	
			<div class="previewSelect">
				<label class="marginRight desenSetAll"><input value="0" type="radio" name="viewRadio" checked="checked"/>全部</label>
				<label class="desenSetUser"><input value="1"type="radio" name="viewRadio" />自定义</label>
			</div>
			<!-- 全部 -->
			<div id="allPreview">
				<div class="toolSelSe">
					<span class="toolSpan">
						<label>
							源:
						</label>	
							<input  id ="datasourceIdAndName" class="easyui-combobox" style="width: 120px;" 
							data-options="valueField:'sourceTargetId',textField:'DATA_BASE',
							url:'${pageContext.request.contextPath }/task/scan/getSourceList.do',
							loadFilter:function(data){data.unshift({sourceTargetId:'',DATA_BASE:'-请选择-'});return data;}" />						
					</span>	
					<span class="toolSpan" id="schemasspan">
						<label>
							用户:
						</label>	
							<input id="schemas"  class="easyui-combobox" style="width: 200px;" data-options="valueField:'code',textField:'value'" />						
					</span>											
					<span class="toolSpan">
						<label>
							表:
						</label>
						<!-- id="tableName" -->
						<input id="allDesenTb" class="easyui-combobox" style="width: 120px;" data-options="valueField:'code',textField:'value'" />						
					</span>
				</div>
				<div class="algSettings" style="display:none;">
					<div id="previewTbCol" style="width:98%;"></div>
					<div class="previewBtn">
						<button href="javascript:void(0)" class="easyui-linkbutton" onclick="desenALLTable()">预览</button>
					</div>
				</div>
				<div id="previewTbdesen" style="width:98%;">	
				</div>
			</div>
			<!-- 自定义 -->
			<div id="userSetPreview">
				<div class="userPreview">
					<div id="existsDiv"  style="margin-bottom:10px;">
						<span>
							<label>输入 : </label>
							<input class="easyui-validatebox" type="text">
						</span>
						<span>
							<label>算法 : </label>
							<input  class="easyui-combobox" style="width: 120px;" data-options="valueField:'code',textField:'value',url:'${pageContext.request.contextPath}/cong/manual/getAllAlgorithmIdAndName.do',loadFilter:function(data){data.unshift({code:'',value:'-请选择-'});return data;}"/>	
						</span>
						<a id="addViewBtn" href="#" class="operate-icon icon-add" plain="true" iconCls="icon-add" ></a>
					</div>
					<div id="after" class="addPreview"></div>
				</div>
				<div class="previewBtn">
					<button href="javascript:void(0)" class="easyui-linkbutton" onclick="desenALLTable()">预览</button>
				</div>
				<div id="customPreview" style="width:98%"></div>
			</div>
		</div>	
	</div>
</body>	