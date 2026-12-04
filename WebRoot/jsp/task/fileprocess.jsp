<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<%String sourceTargetId = request.getParameter("sourceTargetId");%>
<%String userName = request.getParameter("userName");%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>数据管理-数据查看-查看</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script>
	$(function(){
		var toolbar = [{
			text:'查询',
			iconCls:'icon-search',
			handler:function(){alert('search')}
		}];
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
 			//数据源
 			var sourceTargetId = $("#sourceTargetId").val();
 			var userName = $("#userName").val();
			$('#dataManager').datagrid({    
			   	url:'${pageContext.request.contextPath}/data/manager/getDataTable.do?' +
			   			'sourceTargetId='+sourceTargetId+'&userName='+userName, 
			   	checkOnSelect: true,
				pageSize: 10,	
			   	pagination: true,    
			   	loader: myLoader,
			   	singleSelect:true,
			   	fitColumns:true,
			   	columns:[[
					{field:'sourceTargetId',title:'ID',hidden:true},
					{field:'tableName',title:'表名称',width:'30%'},
					{field:'tableUser',title:'表所属用户',width:'28%'},
					{field:'opertionStructure',title:'查看表结构', width:'20%',formatter:view},
					{field:'opertionSample',title:'查看样本', width:'20%',formatter:view1}
			   	]]
			});
		/*查看表结构操作图标*/
		function view(value, row, index) {  
			var sourceTargetId = row.sourceTargetId;
			var tableName = row.tableName;
			var tableUser = row.tableUser;
			return '<a class="operate-icon icon-view" d="getTableStructure" onclick="getTableStructure(\''+sourceTargetId+'\',\''+tableName+'\',\''+tableUser+'\')" href="javascript:void(0)"></a>';
		}
		/*查看样本操作图标*/
		function view1(value, row, index) { 
			var sourceTargetId = row.sourceTargetId;
			var tableName = row.tableName;
			var tableUser = row.tableUser;
		    return '<a class="operate-icon icon-view" id="getTableSample" onclick="getTableSample(\''+sourceTargetId+'\',\''+tableName+'\',\''+tableUser+'\')" href="javascript:void(0)"></a>'; 
		} 
	});
	
		
		function getTableStructure(sourceTargetId,tableName,tableUser){
				  
				
			$('#showTableStructGrid').window({
					width:800,    
				    height:400,    
				    modal:true,
				    title:'表结构',
				    minimizable:false,
					maximizable:false,
					resizable:false,
					closable:true,
					collapsible:false,
			});
			$('#showTableStructGrid').datagrid({    
				url:"${pageContext.request.contextPath}/data/manager/getTableStructure.do?" +
					"sourceTargetId="+sourceTargetId+"&tableName="+tableName+"&tableUser="+tableUser,
	    		checkOnSelect: true,
	    		singleSelect:false,
	    		fitColumns:true,
	    		columns:[[
					{field:'columnName',title:'列名',width:'48%'},
					{field:'columnType',title:'值类型',width:'48%'}
	    		]]
	    	});
		}
	function getTableSample(sourceTargetId,tableName,tableUser){

		
				
				$.ajax({
				   cache: true,
					type: "POST",
					url:"${pageContext.request.contextPath}/data/manager/getTableSample.do?" +
						"sourceTargetId="+sourceTargetId+"&tableName="+tableName+"&tableUser="+tableUser,
					async: false,
					dataType:"json",
					success: function(data) {
					    var columns = new Array(); //定义列集合 
					    	if(data.rows.length<=0){
					    		$('#showTableSampleGrid').datagrid({  
							        	fitColumns:true,
							            columns : [columns]  
							    }).datagrid('loadData', { total: 0, rows: [] }); 
					    		$.messager.alert('提示信息', "表为空", 'warning');
						    }else{ 
						    	
						        var row = data.rows[0];        //获取首行数据  
						        //根据首行数据创建columns配置  
						        $.each(row, function(i, v) {  
						                var column = {};  
						                column["title"] =  i;//我这里默认用键值做title，一般可以根据键值自定义  
						                column["width"] = '10%';  
						                column["field"] =  i;//数据的键值就是field  
						                column["align"] = "center";  
						                columns.push(column);//放入定义数组  
						        });  
						  
						        //实例化一个datagrid  
						        $('#showTableSampleGrid').datagrid({  
						        	fitColumns:true,
						            columns : [columns]  
						        }).datagrid("loadData", data);//实例化之后立刻载入数据源 
						        $('#showTableSampleWindow').window({    
								    width:800,    
								    height:400,
								    title:'样本',
								    inline:false,
								    shadow:true,    
								    modal:true,
								    minimizable:false,
								    maximizable:false,
								    resizable:false,
								    closable:true,
								    collapsible:false,
							   });
						    }
					    	 
					 }
				});
		
	}	
	  
	</script>	
</head>
<body class="easyui-layout">
	<div class="comeBackFr"><a href="javascript:;" onclick="javascript:history.back(-1);">返回</a></div>
	<%-- <input id ="sourceTargetId" name="sourceTargetId" value=<%=sourceTargetId%> type="hidden">
  
	<input id ="userName" name="userName" value=<%=userName%> type="hidden">
	<div region="center" class="tmcpCenter" >
		<div id="dataManager" title="信息查看-数据用户-数据表" style="height: 100%; width: 100%;" data-options="
   												rownumbers:true,
	                							singleSelect:true,
	               						 		autoRowHeight:false,
	                							pagination:true,
	                							pageSize:10"></div>	
	</div>	 --%>
	
	<!-- 用于显示表结构的div -->
	<!-- <div id="showTableStructGrid"  style="display: none" >
	</div>  
	
	用于显示表样本的div
	<div id="showTableSampleWindow" style="display: none">
		<div id="showTableSampleGrid" style="height: 100%;"></div>
	</div>	 -->	
	<br/>
	<form action="${pageContext.request.contextPath }/data/fpc/fileProcess.do">
		路径：<input type="text" name="inputPath" value="d:/doc" ><input type="submit" />
	
	</form>
	
</body>
</html>