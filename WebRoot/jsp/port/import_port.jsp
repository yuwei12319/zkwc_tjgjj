<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<% 
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<title>导入Excel</title>
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/jquery.ocupload-1.1.2.js"></script>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<%@include file="/jsp/public/dictUtil.jsp" %>

	<script type="text/javascript">
		$.ajaxSettings.async = false;//设置为同步
		var taskStatusMap= getmap("scanRunStatus");//获取数据字典参数对应的值
		var methodMap=getmap("method");
		var scanResultsdata = [];
		var flag = false;
		var downLoadPath = null;
		
		var qmaps={};
		var condition=[];
		var condition2=[];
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
	
		$(function(){
			//加载类型
			$.ajax({
			    cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/portinfo/portinfo/getUserMap.do',
				async: false,
				dataType:"json",
				success: function(data) {
					if(data!=null){
						data.unshift({code:'',value:'--请选择--'});
						$("#users").combobox("loadData", data);
					}
				 }
			});
			//加载类型
			$.ajax({
			    cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/portinfo/portinfo/getWoStatusMap.do',
				async: false,
				dataType:"json",
				success: function(data) {
					if(data!=null){
						data.unshift({code:'',value:'--请选择--'});
						$("#woStatus").combobox("loadData", data);
					}
				 }
			});
			//加载类型
			$.ajax({
			    cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/portinfo/portinfo/getApplyPersonMap.do',
				async: false,
				dataType:"json",
				success: function(data) {
					if(data!=null){
						data.unshift({code:'',value:'--请选择--'});
						$("#applyPerson").combobox("loadData", data);
					}
				 }
			});
			//加载类型
			$.ajax({
			    cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/portinfo/portinfo/getDataExpPersonMap.do',
				async: false,
				dataType:"json",
				success: function(data) {
					if(data!=null){
						data.unshift({code:'',value:'--请选择--'});
						$("#dataExpPerson").combobox("loadData", data);
					}
				 }
			});
			//加载类型
			$.ajax({
			    cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/portinfo/portinfo/getDealPersonMap.do',
				async: false,
				dataType:"json",
				success: function(data) {
					if(data!=null){
						data.unshift({code:'',value:'--请选择--'});
						$("#dealPerson").combobox("loadData", data);
					}
				 }
			});
			$('#dgExcel').datagrid({
				url:'${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfoPage.do',   
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
			    	{field:"ck",checkbox:"true",width:'5'},
					{field:'woId',title:'id',width:'5',hidden:true},
					{field:'woNo',title:'工单ID',width:'10%',sortable:false,align:'center',formatter:function(value,row,index){
						var woNo = value;
						return '<a class="taskLink" href="./port_information.jsp?woNo= '+woNo+' ">'+woNo+'</a>';}},
					{field:'woParentNo',title:'父工单ID',width:'10%',sortable:false,align:'center'},
					{field:'woStatus',title:'工单状态',width:'10%',sortable:false,align:'center'},
					{field:'title',title:'标题',width:'10%',sortable:false,align:'center'},
					{field:'applyCompany',title:'申请者公司',width:'10%',sortable:false,align:'center'},
					{field:'applyPerson',title:'申请者',width:'10%',sortable:false,align:'center'},
					{field:'dataExpCompany',title:'数据导出者公司',width:'10%',sortable:false,align:'center'},
					{field:'dataExpGroup',title:'数据导出者组',width:'10%',sortable:false,align:'center'},
					{field:'dataExpPerson',title:'数据导出者',width:'10%',sortable:false,align:'center'},
					{field:'dealCompany',title:'处理者公司',width:'10%',sortable:false,align:'center'},
					{field:'dealGroup',title:'处理者组',width:'10%',sortable:false,align:'center'},
					{field:'dealPerson',title:'处理者',width:'10%',sortable:false,align:'center'},
					{field:'type',title:'类别',width:'10%',sortable:false,align:'center'},
					{field:'subType',title:'子类',width:'10%',sortable:false,align:'center'},
					{field:'project',title:'项目',width:'10%',sortable:false,align:'center'},
					{field:'explain',title:'说明',width:'10%',sortable:false,align:'center'},
					{field:'flagEncrypt',title:'是否脱敏',width:'10%',sortable:false,align:'center'},
					{field:'flagSuccessEncrypt',title:'是否脱敏成功',width:'10%',sortable:false,align:'center'},
					{field:'saveDate',title:'录入日期',width:'10%',sortable:false,align:'center'},
					{field:'attribute1',title:'信息确认结果',width:'10%',sortable:false,align:'center'},
					{field:'attribute2',title:'脱敏发送结果',width:'10%',sortable:false,align:'center'},
					{field:'sendDate',title:'发送日期',width:'10%',sortable:false,align:'center'},
					{field:'attribute3',title:'处理状态',width:'10%',sortable:false,align:'center'}
			    ]],    
				toolbar:"#tb",
				onLoadSuccess:function(){
					
				}
			});
			
			//复选框
			$(':checkbox[name="andOr"]').each(function(){
	            $(this).click(function(){
	                if($(this).attr('checked')){
	                    $(':checkbox[name="andOr"]').removeAttr('checked');
	                    $(this).attr('checked','checked');
	                }
	            });
	        });
			$(':checkbox[name="kh"]').each(function(){
	            $(this).click(function(){
	                if($(this).attr('checked')){
	                    $(':checkbox[name="kh"]').removeAttr('checked');
	                    $(this).attr('checked','checked');
	                }
	            });
	        });
	        
			//查询
			$("#search").click(function(){
			//	var url='${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfoPage.do?condition2='+encodeURIComponent(condition2,"utf-8")+'';
				var url="${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfoPage.do?"+$("#myform").serialize();
				$('#dgExcel').datagrid({url:url});
			});
			//同步用户工单信息
			$("#copyWoMessage").click(function(){
				alert("同步--暂停使用");
			});
			//发送系统工单信息
			$("#sendWoMessage").click(function(){
				alert("发送--暂停使用");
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
        	$("#tb").datagrid("reload");
    	} 
		function onloading(){  
	    //$("<div class=\"datagrid-mask\"></div>").css({display:"block",width:"100%",height:$(window).height()}).appendTo("body");   
	    //$("<div class=\"datagrid-mask-msg\"></div>").html("正在处理，请稍候。。。").appendTo("body").css({display:"block",left:($(document.body).outerWidth(true) - 190) / 2,top:($(window).height() - 45) / 2});   
		}  
		function removeload(){  
	    //$(".datagrid-mask").remove();  
	    //$(".datagrid-mask-msg").remove();  
		}
		
		
		function delCon(){
			$('#allCond').val('');
			condition.length =0;
			condition2.length =0;
			$('input:checkbox:checked').attr('checked',false);
		}
		
		function refash(){
			alert("刷新2");
			var url1='${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfoPage.do?condition2=';
	     	$('#dgExcel').datagrid({url:url1});
		}
		//同步工单信息
		function copyWoMessage(){
			var user = $("#users").combobox('getValue');
			if(user==''){
				alert("请选择同步用户");
			}else{
				var str = '是否确认同步用户'+user+'工单信息?';
				$.messager.confirm('提示',str,function(flag){
	  				if(flag){
		  				$.ajax({
						    cache: true,
							type: "POST",
							url:"${pageContext.request.contextPath}/portinfo/portinfo/copyWoMessage.do?condition2="+user,
								
							async: false,
							dataType:"json",
							success: function(data) {
								if(data.success){ 
									$.messager.alert('提示', data.message , 'info'); 
								}else{
									$.messager.alert('提示', data.message , 'error'); 
								}
								var url1 = '${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfoPage.do';
	     						$('#dgExcel').datagrid({url:url1});
							}
						});
	  				}
	  			});
			}
		}
		//发送工单完成情况信息
		function sendWoMessage(){
			var selectedArray = $('#dgExcel').datagrid('getSelections');
		  	if(selectedArray.length==1){
				var woNo =selectedArray[0].woNo;
				var str = '工单号为'+woNo+'的数据信息将被发送到semente系统,是否继续?';
				$.messager.confirm('提示',str,function(flag){
	  				if(flag){
	  					var woId =selectedArray[0].woId;
		  				$.ajax({
						    cache: true,
							type: "POST",
							url:"${pageContext.request.contextPath}/portinfo/portinfo/sendWoMessage.do?woId="+woId,
								
							async: false,
							dataType:"json",
							success: function(data) {
								if(data.success){ 
									$.messager.alert('提示', data.message , 'info'); 
								}else{
									$.messager.alert('提示', data.message , 'error'); 
								}
								var url1='${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfoPage.do';
	     						$('#dgExcel').datagrid({url:url1});
							}
						});
	  				}
	  			});
			}else{
		 		$.messager.alert('提示', '请选择一条记录!', 'info');
			}
		}
		
		//确认脱敏工单
		function makeSureWoMessage(){
			var selectedArray = $('#dgExcel').datagrid('getSelections');
		  	if(selectedArray.length==1){
				var woNo =selectedArray[0].woNo;
				var str = '工单号为'+woNo+'的数据信息将被发送到semente系统,是否继续?';
				$.messager.confirm('提示',str,function(flag){
	  				if(flag){
	  					var woId =selectedArray[0].woId;
		  				$.ajax({
						    cache: true,
							type: "POST",
							url:"${pageContext.request.contextPath}/portinfo/portinfo/makeSureWoMessage.do?woId="+woId,
								
							async: false,
							dataType:"json",
							success: function(data) {
								if(data.success){ 
									$.messager.alert('提示', data.message , 'info'); 
								}else{
									$.messager.alert('提示', data.message , 'error'); 
								}
								var url1='${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfoPage.do';
	     						$('#dgExcel').datagrid({url:url1});
							}
						});
	  				}
	  			});
			}else{
		 		$.messager.alert('提示', '请选择一条记录!', 'info');
			}
		}
		//确认脱敏工单
		function makeFalseWoMessage(){
			var selectedArray = $('#dgExcel').datagrid('getSelections');
		  	if(selectedArray.length==1){
				var woNo =selectedArray[0].woNo;
				var str = '工单号为'+woNo+'的数据信息将被发送到semente系统,是否继续?';
				$.messager.confirm('提示',str,function(flag){
	  				if(flag){
	  					var woId =selectedArray[0].woId;
		  				$.ajax({
						    cache: true,
							type: "POST",
							url:"${pageContext.request.contextPath}/portinfo/portinfo/makeFalseWoMessage.do?woId="+woId,
								
							async: false,
							dataType:"json",
							success: function(data) {
								if(data.success){ 
									$.messager.alert('提示', data.message , 'info'); 
								}else{
									$.messager.alert('提示', data.message , 'error'); 
								}
								var url1='${pageContext.request.contextPath}/portinfo/portinfo/getBaseInfoPage.do';
	     						$('#dgExcel').datagrid({url:url1});
							}
						});
	  				}
	  			});
			}else{
		 		$.messager.alert('提示', '请选择一条记录!', 'info');
			}
		}
		
	</script>
	<style>
	#tb input[name="uploadfile"]{width:210px!important;cursor:pointer;position:relative;z-index:-1;}
	#tb .wrapFile{display:inline-block;top:7px;height:26px!important;top:10px;}
	</style>
</head>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center">
		<div id="dgExcel" title="接口调用"  style="height: 100%; width: 100%;"
		data-options="
				rownumbers:true,
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
		<div id="tb" class="clearfix" style="padding:5px;height:auto;display:none;">
			<form id="myform" method="post" enctype="multipart/form-data" style="width:100%;float:left;">
				
				<div style="width:880px;" class="toolSelSe">
						<span class="toolSpan">
							<label for="woNo">
							工单ID:
							</label>
							<input name="woNo" id="woNo" class="easyui-validatebox" type="text"
								style="width: 150px;" />
						</span>
						
						<span class="toolSpan">
							<label for="woStatus">
								工单状态:
							</label>	
								<input  class="easyui-combobox" name="woStatus" id="woStatus"
								 style="width: 200px;" data-options="valueField:'code',textField:'value'" />						
						</span>	
						<span class="toolSpan">
							<label for="applyPerson">
								申请者:
							</label>	
								<input  class="easyui-combobox" name="applyPerson" id="applyPerson"
								 style="width: 200px;" data-options="valueField:'code',textField:'value'" />						
						</span>	
						<span class="toolSpan">
							<label for="dataExpPerson">
								数据导出者:
							</label>	
								<input  class="easyui-combobox" name="dataExpPerson" id="dataExpPerson"
								 style="width: 200px;" data-options="valueField:'code',textField:'value'" />						
						</span>
						<span class="toolSpan">
							<label for="dealPerson">
								处理者:
							</label>	
								<input  class="easyui-combobox" name="dealPerson" id="dealPerson"
								 style="width: 200px;" data-options="valueField:'code',textField:'value'" />						
						</span>
																	
						<span class="toolSpan">
							<label for="saveDate">
								录入时间:
							</label>
							<input name="saveDate" id="saveDate" type="text" class="easyui-datebox"/>
						</span>
						<span class="toolSpan">
							<label for="sendDate">
								发送时间:
							</label>
							<input name="sendDate" id="sendDate" type="text" class="easyui-datebox" />
						</span>
						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>
						<span class="toolSpan">
							<label for="users">
								同步用户:
							</label>	
								<input  class="easyui-combobox" name="users" id="users"
								 style="width: 200px;" data-options="valueField:'code',textField:'value'" />						
						</span> 
						<span class="toolSpan">
							<a style="width:150px;" class="easyui-linkbutton" onclick="copyWoMessage()">同步工单信息</a>
						</span>
						<span class="toolSpan">
							<a style="width:130px;" class="easyui-linkbutton" onclick="makeSureWoMessage()">发送确认信息-脱敏</a>
						</span>
						<span class="toolSpan">
							<a style="width:130px;" class="easyui-linkbutton" onclick="makeFalseWoMessage()">发送确认信息-不脱敏</a>
						</span>
						<span class="toolSpan">
							<a style="width:150px;" class="easyui-linkbutton" onclick="sendWoMessage()">发送工单完成状态信息</a>
						</span>
				</div>
			</form>
		</div>
	</div>
</body>
</html> 