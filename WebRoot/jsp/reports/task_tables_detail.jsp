<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%
	String id = request.getParameter("taskId");
	String taskType = request.getParameter("taskType");
%>
<%String dataBase =request.getParameter("dataBase");  %>
<html>
	<head>
	<title>详细进度</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
    <script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript">
	$.ajaxSettings.async = false;
	var tableTaskStatus= getmap("tableTaskStatus");//任务状态
	var db2MaskWay= getmap("db2_maskWay");//db2执行方式
	var db2dpfMaskWay = getmap("db2dpf_maskWay");//db2分区库
	var oracleMaskWay= getmap("oracle_maskWay");//oracle执行方式
	var gpMaskWay=getmap("gp_maskWay");//gp执行方式
	var bmMaskWay=getmap("bm_maskWay");//db2大机执行方式
	var as400MaskWay=getmap("as400_maskWay");//as400执行方式
	var hiveMaskWay = getmap("hive_maskWay");//hive执行方式
	var hiveXhMaskWay = getmap("hive_xh_maskWay");//星环hive执行方式
	var postgresqlMaskWay = getmap("postgresql_maskWay");//pg执行方式
	var sqlServerMaskWay = getmap("sqlServer_maskWay");//sqlServer执行方式
	var informixMaskWay = getmap("informix_maskWay");//informix执行方式
	var mysqlMaskWay = getmap("mysql_maskWay");//mysql执行方式
	var sybaseMaskWay = getmap("sybase_maskWay");//mysql执行方式
	var gbaseMaskWay = getmap("gbase_maskWay");//mysql执行方式
	var teradataMaskWay = getmap("teradata_maskWay");//teradata执行方式
	var fileMaskWay = getmap("file_maskWay");//文件执行方式
	//获取执行条件信息
	function queryInfo(tableId){
 
		  $.ajax({
			  async: false,
			  url:"${pageContext.request.contextPath}/table/task/selectByPrimaryKey.do?id="+tableId,
			  type:'post',
			  dataType:'json',
			  success:function(data){
			
				 $("#executeCondition").val(data.executeCondition);
				 $("#ttId").val(data.tableId);
				 $("#bussty").val(data.bussineType);
				// alert(data.bussineType);
				
			  },
			  error:function(response){
					alert("error");
				}
			  
			  
		  });
	 	$("#taskCondtionwin").window("open");
	}
	$(function(){	
		var hiddenID = $("#taskId").val();
		var dataBase = $("#dataBase").val();
		var url;
		if(dataBase=='ORACLE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=oracle_maskWay';
		}else if(dataBase=='DB2'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=db2_maskWay';
		}else if(dataBase=='HIVE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=hive_maskWay';
		}else if(dataBase=='HIVE_XH'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=hive_xh_maskWay';
		}else if(dataBase=='AS400'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=as400_maskWay';
		}else if(dataBase=='GREENPLUM'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=gp_maskWay';
		}else if(dataBase=='BM'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=bm_maskWay';
		}else if(dataBase=='POSTGRESQL'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=postgresql_maskWay';
		}else if(dataBase=='SQLSERVER'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=sqlServer_maskWay';
		}else if(dataBase=='INFORMIX'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=informix_maskWay';
		}else if(dataBase=='MYSQL'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=mysql_maskWay';
		}else if(dataBase=='DB2DPF'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=db2dpf_maskWay';
		}else if(dataBase=='SYBASE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=sybase_maskWay';
		}else if(dataBase=='GBASE'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=gbase_maskWay';
		}else if(dataBase=='TERADATA'){
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=teradata_maskWay';
		}else{
			url='${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=file_maskWay';
		}
		$('#taskList').datagrid({    
	    	url:'${pageContext.request.contextPath}/table/task/getTabTaskPageByContition.do?taskId='+hiddenID, 
	    	singleSelect:true,
	    	fitColumns:true,
	    	pagination:true,
	    	pageList: [10, 20, 50],
	    	columns:[[
				{field:'tableId','title':'tableId',hidden:'true',nocheck:true},
				{field:'tableName',title:'表名称',width:'8%',
					formatter:function(value,row,index){return '<a href="task_columns_detail.jsp?tableId='+row.tableId+'">'+value+'</a>' }},
				{field:'tableOwner',title:'表所有者',width:'10%'},	
				{field:'targetTableOwner',title:'目标表所有者',width:'10%'},	
				{field:'sourceCount',title:'源行数',width:'6%',align:'center'},
				{field:'targetCount',title:'目标行数',width:'7%',align:'center'},
				{field:'bussineType',title:'业务类型',width:'6%',align:'center',
					formatter:function(value,row,index){
					if(value=='MOVE'){
					    return '迁移';
					}
					if(value=='ZMOVE'){
					    return '子集迁移';
					}
					if(value=='MASKING'){
					    return '脱敏';
					}
					if(value=='ZMASK'){
					    return '子集脱敏';
					}
				}},
	        	{field:'maskWay',title:'脱敏方式',width:'6%',align:'center',
					formatter:function(value,row,index){
						var dataBase = $("#dataBase").val();
						//alert(dataBase);
						if(dataBase=='ORACLE'){
							return oracleMaskWay.get(value);
						}
						if(dataBase=='DB2'){
							return db2MaskWay.get(value);
						}
						if(dataBase=='DB2DPF'){
							return db2dpfMaskWay.get(value);
						}
						if(dataBase=='GREENPLUM'){
							return gpMaskWay.get(value);
						}
						if(dataBase=='BM'){
							return bmMaskWay.get(value);
						}
						if(dataBase=='AS400'){
							return as400MaskWay.get(value);
						}
						if(dataBase=='HIVE'){
							return hiveMaskWay.get(value);
						}
						if(dataBase=='HIVE_XH'){
							return hiveXhMaskWay.get(value);
						}
						if(dataBase=='POSTGRESQL'){
							return postgresqlMaskWay.get(value);
						}
						if(dataBase=='SQLSERVER'){
							return sqlServerMaskWay.get(value);
						}
						if(dataBase=='INFORMIX'){
							return informixMaskWay.get(value);
						}
						if(dataBase=='MYSQL'){
							return mysqlMaskWay.get(value);
						}
						if(dataBase=='SYBASE'){
							return sybaseMaskWay.get(value);
						}
						if(dataBase=='GBASE'){
							return gbaseMaskWay.get(value);
						}
						if(dataBase=='TERADATA'){
							return teradataMaskWay.get(value);
						}
						return fileMaskWay.get(value);
						
					}},
	        	{field:'startDate',title:'开始时间',width:'12%',align:'center'},	
	        	{field:'endDate',title:'结束时间',width:'12%',align:'center'},
	        	{field:'timeDiffent',title:'执行时长',width:'9%',align:'center',
	        		formatter:function(value,row,index){
		        			return timeformation(value);
	        		}},
	        	{field:'status',title:'任务状态',width:'8%',align:'center',
	        			formatter:function(value,row,index){
	        				//12创建临时表成功  14复制数据到临时表成功  16清空原表数据成功
	        				//以上3个状态都显示为执行中
	        				if(value == "12" || value == "14" || value == "16"){
	        					value = "3";
	        				}
	        				return tableTaskStatus.get(value)},
	        	},
	        	{field:'s1',title:'条件查看',width:'6%',align:'center',					
	        		formatter:function(value,row,index){
									return '<a title="查看执行条件" href="javascript:void(0)" class="operate-icon icon-pencilred" onclick="queryInfo(\''+row.tableId+'\')"></a>';
							}}
	    	]],
	    	'toolbar':"#tb"
		}); 
	$("#search").click(function(){
		$('#taskList').datagrid({url:'${pageContext.request.contextPath}/table/task/getTabTaskPageByContition.do?'+$("#myform").serialize()});		
	});
 
});
	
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
	</script>
</head>
<body class="easyui-layout">	
		<input id ="dataBase" name="dataBase" value=<%=dataBase%> type="hidden">
		<div id="taskTableW" class="tmcpCenter" data-options="region:'center'">
			<div class="comeBackFr">
				<a  href="./task_list_detail.jsp">返回</a>
			</div>
			<div id="taskList" title="脱敏表展现"  style="height:100%;width:100%;" data-options="rownumbers:true,">

		    </div>
		    <div id="tb" style="padding:5px;height:auto">
				<form id="myform" method="post" enctype="application/x-www-form-urlencoded">
					<input id ="taskId" name="taskId" value=<%=id%> type="hidden">
						<span class="toolSpan">
							<label for="startDate">
								开始时间:
							</label>
							<input id="startDate" name="startDate" type="text" class="easyui-datebox" />
						</span>
						<span class="toolSpan">
							<label for="endDateStr">
								结束时间:
							</label>
							<input id="endDateStr" name="endDate" type="text" class="easyui-datebox" />
						</span>
						<span class="toolSpan">
							<label>
									&nbsp;
								</label>
							<a id="search" class="easyui-linkbutton"
							data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>
				</form>
			</div>
		</div>
		<div id="taskCondtionwin" class="easyui-window" style="width:90%;height:85%;overflow-x:hidden;"    
		        data-options="title:'执行条件',modal:true,minimizable: false,collapsible:false, maximizable: false,resizable: false,closed:true,constrain:true,inline:true,onClose:function(){reload()}"> 
				<label for="eventCode" style="display:inline-block;width:144px;text-align:right;">
				执行条件:
				</label>
				<textarea id="executeCondition" name="executeCondition" 
				style="width: 75%; height: 60%; margin-top:5px;"></textarea>
		</div>	
	</body>
</html>