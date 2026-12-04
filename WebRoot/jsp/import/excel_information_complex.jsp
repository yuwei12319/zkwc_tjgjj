<%@ page contentType="text/html;charset=utf-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
String tableId = request.getParameter("tableId");
//String applyNo = new String(applyNo1.getBytes("ISO-8859-1"), "UTF-8");
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>基本信息</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/datagrid-transposedview.js"></script>

	<script type="text/javascript">
		$.ajaxSettings.async = false;//设置为同步
		var taskStatusMap= getmap("scanRunStatus");//获取数据字典参数对应的值
		var methodMap=getmap("method");
		var scanResultsdata = [];
		var flag = false;
		var tableIdd = '<%=tableId%>';
		//校验
		$.extend($.fn.validatebox.defaults.rules, {
			number: {
				validator: function (value, param) {
					return /^\+?(0|[1-9][0-9]*)$/.test(value);
				},
				message: '请输入数字',
			},
			name: {
				validator: function(value, param){
					return /^[\u4E00-\u9FA5A-Za-z0-9_]+$/.test(value);
				},
				message: '名称不能含有特殊字符',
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
	
		$(function(){
			//基本信息表格
			$('#dgExcel').datagrid({
				view:transposedview,
				url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getMsTableTask.do?tableId='+tableIdd+'',   
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
					{field:'tableName',title:'表名',width:120,sortable:true},
					{field:'tableOwner',title:'表所属用户',width:'100%',sortable:true},
					{field:'attribute1',title:'数据源名称',width:'100%',sortable:true},
					{field:'executeCondition',title:'数据下载范围',width:'100%',sortable:true}
					]]  
			});
			//关联表表格
			$('#dgExcelcont').datagrid({
				url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getMsTableColumnTask.do?tableId='+tableIdd+' ',   
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
                     {field:'columnName',title:'字段名',width:'40%'},
 					{field:'attribute1',title:'敏感信息',width:'40%'}
					]]
			});
			
		});
		//秒转时间
		function timeformation(value){
			if(value==''){
				return '';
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
	function reload(){
		$('#dg').datagrid('reload');
		initButton('','');
	}
	
	//17-5-25 qsf  排序
	 function alertColumn(sort,order){ 
     //  alert(sort+'-'+order);  
        $("#taskList").datagrid("reload");
     } 
	</script>
</head>
<body class="easyui-layout tmcpLayout">
	<div region="north" style="height:36px;border-top:0;">
		<a class="easyui-linkbutton"  plain="true" href="./import_excel_complex.jsp" style="margin:4px 2px;">返回</a>
	</div>
	<div class="tmcpCenter" region="center" style="width:40%">
		<div id="dgExcel" title="基本信息"  style="height: 100%; width: 100%;"
		data-options="
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
	</div>
	<div class="tmcpCenter" region="east" style='width:58%'>
		<div id="dgExcelcont" title="表字段"  style="height: 100%; width: 100%;"
		data-options="
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
	</div>
	<div id="excelDetails">
		<div id="excelDetailsTop"></div>
		<div id="excelDetailsTb"></div>
	</div>
</body>
</html>