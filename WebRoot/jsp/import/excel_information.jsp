<%@ page contentType="text/html;charset=utf-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
String applyNo = request.getParameter("applyNo");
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
		var applyNoo = '<%=applyNo%>';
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
				url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getBaseInfo.do?applyNo='+applyNoo+'&applyTableId= ',   
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
					{field:'applyName',title:"配置名称",width:'100%'},
					{field:'applyNo',title:"申请工单号",width:'100%'},
					{field:'applyNo2',title:"唯一单号",width:'100%'},
					{field:'applyDate',title:"申请工单发起日期",width:'100%'},
					{field:'downloadDate',title:"数据下载操作日期",width:'100%'},
					{field:'reason',title:"申请原因",width:'100%'},
					{field:'applyUser',title:"数据申请人",width:'100%'},
					{field:'applyTel',title:"数据申请人联系方式",width:'100%'},
					{field:'applyDept',title:"数据申请人所属部门",width:'100%'},
					{field:'usedMan',title:"数据使用人",width:'100%'},
					{field:'usedTel',title:"数据使用人联系方式",width:'100%'},
					{field:'usedDept',title:"数据使用人所属部门",width:'100%'},
					{field:'usedTime',title:"数据使用期限",width:'100%'},
					{field:'destroyType',title:"到期后数据销毁方式",width:'100%'},
					{field:'dataSys',title:"数据所属系统",width:'100%'},
					{field:'dataSysUser',title:"数据所属系统运维负责人",width:'100%'},
					{field:'dataSysTel',title:"数据所属系统运维负责人联系方式",width:'100%'},
					{field:'dataSysDept',title:"数据所属系统运维负责人所属部门",width:'100%'},
					{field:'dataSysIp',title:"数据所在源服务器地址",width:'100%'},
					{field:'dbVendor',title:"数据所在源数据库类型",width:'100%'},
					{field:'dbPort',title:"数据所在源服务器端口",width:'100%'},
					{field:'dbUser',title:"数据所在源访问用户",width:'100%'},
					{field:'dbSid',title:"数据所在源数据库名称",width:'100%'},
					{field:'character',title:"数据所在源数据库字符集",width:'100%'},
					{field:'separator',title:"数据所在源数据库分隔符",width:'100%'},
					{field:'downloadUrl',title:"下载后数据存放目的完整路径",width:'100%'},
					{field:'absolutepath',title:"后处理脚本",width:'100%'}
					]]  
			});
			//关联表表格
			$('#dgExcelcont').datagrid({
				url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getApplyTablePage.do?applyNo='+applyNoo+'&applyTableId= ',   
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
                     {field:'applyTableId',title:"表ID",width:'30%'},
                     {field:'tableOwner',title:"表用户",width:'30%'},
                     {field:'tableName',title:"表名",width:'20%'}
					]],
				onClickRow:function(){
					var selectedExcel=$('#dgExcelcont').datagrid('getSelections');
					var applyTableIdCon = selectedExcel[0].applyTableId;
					$('#excelDetails').window({    
					    width:800,    
					    height:400,
					    title:'表明细',
					    inline:true,
					    constrain:true,
					    shadow:true,    
					    modal:true,
					    minimizable:false,
					    maximizable:false,
					    collapsible:false,
					});
					$('#excelDetailsTop').datagrid({
						view:transposedview,
						//参数不能重定位，只能继续用参数applyName传递值
						url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getApplyTable.do?applyNo='+applyNoo+'&applyTableId='+applyTableIdCon+' ',   
						checkOnSelect: true,
						singleSelect:true,
						remoteSort: true, 
		    	        onSortColumn:alertColumn,
						pageList: [10, 20, 50],
						fitColumns:true,
					    columns:[[    
							{field:'tableName',title:"完整表名",width:'100%'},
							{field:'downloadRange',title:"查询条件",width:'100%'},
			//				{field:'tableRules',title:"数据归档策略",width:'100%'},
							{field:'saveTime',title:"数据保存期限",width:'100%'},
			//				{field:'destroyType',title:"过期数据销毁方式",width:'100%'}
						]] 
					});
					$('#excelDetailsTb').datagrid({
						url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getApplyColAll.do?applyNo='+applyNoo+'&applyTableId='+applyTableIdCon+' ',   
						checkOnSelect: true,
						singleSelect:true,
						remoteSort: true, 
		    	        onSortColumn:alertColumn,
						pageList: [10, 20, 50],
						fitColumns:true,
					    columns:[[    
							{field:'code',title:"导入字段名",width:'20%'},
							{field:'dbCode',title:"源表字段名",width:'20%'},
							{field:'disName',title:"字段中文名",width:'20%'},
							{field:'dataType',title:'字段类型',width:'20%'},
							{field:'maskRule',title:'敏感类型',width:'20%'}
						]] 
					});
				}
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
		<a class="easyui-linkbutton"  plain="true" href="./import_excel.jsp" style="margin:4px 2px;">返回</a>
	</div>
	<div class="tmcpCenter" region="center" style="width:50%">
		<div id="dgExcel" title="基本信息"  style="height: 100%; width: 100%;"
		data-options="
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
	</div>
	<div class="tmcpCenter" region="east" style='width:48%'>
		<div id="dgExcelcont" title="关联表"  style="height: 100%; width: 100%;"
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