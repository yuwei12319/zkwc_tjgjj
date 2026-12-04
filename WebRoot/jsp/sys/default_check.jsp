<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
	<title>唯约校验</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<style>
	.defaultCheSear{width:auto;}
 	.toolSelSe .combo{width:450px!important;}  
	.toolSelSe input{width: 450px!important;}
	</style>
	<script type="text/javascript">
	$(function(){
			$(".datagrid").hide();
		})
	$.ajaxSettings.async = false;
	
	//前端分页代码，同时防止重复请求
	var isCache = true;
	var cache = null;
	function myLoader(param, success, error) {  
		    var that = $(this);  
		    var opts = that.datagrid("options");  
		    //console.log(opts.queryParams);
		    if (!opts.url) {  
		        return false;  
		    } 
		    var cache = that.data().datagrid.cache;
		    if(isCache==true) {
		    	if (cache==null) {
				    // alert("true无缓存请求");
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
			    	//alert("执行了true缓存"); 
			        success(bulidData(cache));  
			   } 
		    }else {
		         //alert("false请求");
		    	 $.ajax({  
			            type: opts.method,  
			            url: opts.url,  
			            data: param,  
			            dataType: "json",  
			            success: function (data) {  
			                that.data().datagrid['cache'] = data; 
			                isCache = true; 
			                success(bulidData(data));  
			            },  
			            error: function () {  
			                error.apply(this, arguments);  
			            }  
			     });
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
		

		var srType = "";
		function defaultCheckTb(){
		  //$('#lan').combobox({required:true,validType:['comboVry','']});
				var sourceId=$('#datasourceIdAndName').combobox('getValue'); 
				var schema=$('#schemas').combobox('getText');
				var schema2=$('#schemas').combobox('getValue');
				var tableName=$('#allDesenTb').combobox('getText');
				var columnName=$('#tableFields').combobox('getText');
				var algorithmId=$('#algorithms').combobox('getValue');
				var sourceType=srType;
			$('#defaultCheTb').datagrid({    
		    	url:'${pageContext.request.contextPath}/mask/check/executeMaskCheck.do', 
		    	queryParams: {
							sourceId: sourceId,
							schema: schema,
							tableName: tableName,
							columnName: columnName,
							algorithmId: algorithmId,
							sourceType: sourceType
							},
				pageList: [10, 20, 50],
				pageSize: 10,	
		    	pagination: true, 
		    	loader: myLoader,  
		   	    columns:[[
					{field:'sourceName',title:'唯约字段值',width:'48%'}, 
		        	{field:'targetName',title:'唯约结果 ',width:'48%'}     	
			    	]]
			   
			});
		}
		
		//参数不为空检查的方法
		function checkValues() {
			var sourceId=$('#datasourceIdAndName').combobox('getValue'); 
			var schema=$('#schemas').combobox('getText');
			var tableName=$('#allDesenTb').combobox('getText');
			var columnName=$('#tableFields').combobox('getText');
			var algorithmId=$('#algorithms').combobox('getValue');
			if(sourceId==null||sourceId==""||sourceId=="--请选择--"){
			   $.messager.alert('提示信息: ',"请选择源! ",'warning');
			   return false;
			}
			if($('#schemasspan').is(":visible")){
			   if(schema==null||schema==""||schema=="--请选择--") {
			      $.messager.alert('提示信息: ',"请选择用户! ",'warning');
			      return false;
			   }
			}   
		    if(tableName==null||tableName==""||tableName=="--请选择--") {
			   if($('#schemasspan').is(":visible")){
				   $.messager.alert('提示信息: ',"请选择表! ",'warning');
			   }else {
			   	   $.messager.alert('提示信息: ',"请选择文件! ",'warning');
			   }
			   return false;
			}
			if(columnName==null||columnName==""||columnName=="--请选择--") {
			   $.messager.alert('提示信息: ',"请选择字段! ",'warning');
			   return false;
			}
			if(algorithmId==null||algorithmId==""||algorithmId=="--请选择--") {
			   $.messager.alert('提示信息: ',"请选择算法! ",'warning');
			   return false;
			}	
			return true;
		}
		
$(function(){	
		
		//对应数据源的onchange事件,查询数据库用户名或者文件名
		$("#datasourceIdAndName").combobox({  
	        onChange:function(){
	       var tdata = [];
	       tdata.push({code:'',value:''});
	       $('#schemas').combobox('loadData', tdata);
	       $('#allDesenTb').combobox('loadData', tdata);
	       $('#tableFields').combobox('loadData', tdata); 
	       $('#schemas').combobox('clear');
	       $('#allDesenTb').combobox('clear');
	       $('#tableFields').combobox('clear');
	       
			var dataSourceId = $("#datasourceIdAndName").combobox("getValue"); 
			var dataSourcetype= "";
		    $("#checkResultCount").hide();
		    $(".datagrid").hide();   
			//根据id发请求判断是文件源还是数据库源
			var fileOrDB = isFileOrDataBase(dataSourceId);
		    srType = fileOrDB;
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
	     
	       //根据源id和shcemas查询用户下的表名
		$("#schemas").combobox({
	        onChange:function(){
	        $("#checkResultCount").hide();
		    $(".datagrid").hide();
		    var tdata = [];
	       tdata.push({code:'',value:''});
	       $('#allDesenTb').combobox('loadData', tdata);
	       $('#tableFields').combobox('loadData', tdata);
	       $('#allDesenTb').combobox('clear');
		   $('#tableFields').combobox('clear');
		  
			var dataSourceId = $("#datasourceIdAndName").combobox("getValue");
			var userName =$("#schemas").combobox('getText');
			var b1 = checkValue(dataSourceId);
			var b2 = checkValue(userName);
			
			if(b1==true&&b2==true) {
			   var flag =isFileOrDataBase(dataSourceId);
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
	       }  
	     
	     });
	     
	     //查询字段名
		$("#allDesenTb").combobox({	
	        onChange:function(){
			var dataSourceId = $("#datasourceIdAndName").combobox("getValue");
			$("#checkResultCount").hide();
		    $(".datagrid").hide();
	       var tdata = [];
	       tdata.push({code:'',value:''});
	       $('#tableFields').combobox('loadData', tdata);
		   $('#tableFields').combobox('clear');
	       
			var userName =$("#schemas").combobox('getText');
			var tableName=$("#allDesenTb").combobox('getText');
			var b1 = checkValue(dataSourceId);
			var b2 = checkValue(userName);
			var b3 = checkValue(tableName);
			var dataSourcetype=null;
			if(b2==false) {
				dataSourcetype =isFileOrDataBase(dataSourceId);
				if("FILE"==dataSourcetype) {
					b2=true;
				}
			}
			
		    if(b1==true&&b2==true&&b3==true) { 
		       if(dataSourcetype==null) {
		       		dataSourcetype =isFileOrDataBase(dataSourceId);
		       }
		      var url="${pageContext.request.contextPath}/cong/manual/queryAllColumnsCheck.do?dataSourceId="+dataSourceId+"&userName="+userName+"&tableName="+tableName+"&dataSourcetype="+dataSourcetype; 
		      
		    	$.ajax({
				  type:"get",
		          url:url, 
		          dataType:"json",
		          success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#tableFields').combobox('loadData',data);
		          }
			   });
		     }
	       }  
	     });
	     
	     $("#defaultBtn").click(function(){
			  if(checkValues() == true) {
			  	$('#defaultCheTb').datagrid('loadData', { total: 0, rows: [] });
			    if(isCache != null || isCache != undefined ) {
                    isCache = false;
                } 
                if( cache != undefined ) {
                    cache = null;
                } 
			  	defaultCheckTb();
				var data=$('#defaultCheTb').datagrid('getData').total;
			    $("#totalnum").html(data);
				$("#checkResultCount").show();
			  }
		});
})
		
		    
		function hideOrShow(flag){
			if("FILE"==flag){			
				$('#schemasspan').hide();			
			}else{
				$('#schemasspan').show();
			}
		}
	   	
		  //判断是数据库还是文件源(2)
		function isFileOrDataBase(dataSourceId){
			var fileOrDatabase ="";
			checkValue(dataSourceId);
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
		    checkValue(dataSourceId);
		    $(".inputRequired").hide();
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
			
		function getFileName(){
			var dataSourceId = $("#datasourceIdAndName").combobox("getValue");
			checkValue(dataSourceId);
			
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
		
		//判断参数是否为空
		function checkValue(value) {
			//alert("执行了验证"+value);
			if(value==null||value==""||value=="--请选择--"|| value == undefined) {
			//alert("执行了验证"+value);
				return false;
			}
			return true;
		}
		
		
		
		
	
	</script>
</head>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center">
		<div class="easyui-panel" style="height:100%">
			<div class="toolSelSe defaultCheSear">
				<span class="toolSpan">
					<label>
						源:
					</label>	
						<input id="datasourceIdAndName" class="easyui-combobox" data-options="valueField:'sourceTargetId',textField:'DATA_BASE',
						url:'${pageContext.request.contextPath }/task/scan/getSourceList.do',
						loadFilter:function(data){data.unshift({sourceTargetId:'',DATA_BASE:'--请选择--'});return data;}" />	
						<span class="inputRequired">*</span>					
				</span>
				
				<span class="toolSpan" id="schemasspan">
						<label>
							用户:
						</label>	
							<input id="schemas"  class="easyui-combobox easyui-validatebox" style="width: 200px;" data-options="valueField:'code',textField:'value',data:[{}] " />
							<span class="inputRequired">*</span>						
				</span>	
																							
				<span class="toolSpan">
					<label>
						表/文件:
					</label>
					<input id="allDesenTb" class="easyui-combobox" data-options="valueField:'code',textField:'value'," sytle="width:300px!important;"/>
					<span class="inputRequired" >&nbsp;</span>						
				</span>
				
				<span class="toolSpan">
					<label>
						字段:
					</label>
					<input  id="tableFields" class="easyui-combobox" data-options="valueField:'code',textField:'value'," />	
					<span class="inputRequired"  style="display:none;">*</span>					
				</span>
				
				<span class="toolSpan">
					<label>
						算法:
					</label>
					<input  id="algorithms" class="easyui-combobox" data-options="valueField:'code',textField:'value',url:'${pageContext.request.contextPath}/cong/manual/getAllAlgorithmIdAndName.do',loadFilter:function(data){data.unshift({code:'',value:'--请选择--'});return data;}" />						
			    	<span class="inputRequired"  >&nbsp;</span>
				</span>
				
				<span class="toolSpan">
					<label>&nbsp;</label>
					<a id="defaultBtn" class="easyui-linkbutton">唯约校验</a>
				</span>
				<span id="checkResultCount" class="toolSpan defaultNumSpan" style="display:none;">
					<label>
						&nbsp;
					</label>
					<span class="numDefault">唯约字段数量<em id="totalnum">0</em>个</span>						
				</span>
			</div>
			<div id="defaultCheTb" class="easyui-datagrid"  style="display:none;" data-options="rownumbers:true,autoRowHeight:false,pagination:true,pageSize:10"></div>
		</div>
	</div>
</body>	