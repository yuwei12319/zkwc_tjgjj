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
			$('#dgExcel').datagrid({
				url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getMsTableTaskInfoPage.do',   
				checkOnSelect: true,
				singleSelect:true,
				remoteSort: true, 
    	        onSortColumn:alertColumn,
				pageList: [10, 20, 50],
				fitColumns:true,
			    columns:[[    
					{field:'tableId',title:'表ID',width:120,sortable:true,formatter:function(value,row,index){
						var tableId = value;
						return '<a class="taskLink" href="./excel_information_complex.jsp?tableId= '+tableId+' ">'+tableId+'</a>';}},
					{field:'tableName',title:'表名',width:120,sortable:true},
					{field:'tableOwner',title:'表所属用户',width:180,sortable:true},
					{field:'attribute1',title:'数据源名称',width:180,sortable:true},
					{field:'attribute2',title:'脱敏模板名称',width:180,sortable:true}
			    ]],    
				toolbar:"#tb",
				onLoadSuccess:function(){
					
				}
			});
			//加载级别
			$.ajax({
				//async:false,
				type:"POST",
		        url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getcolNameId.do',
		        dataType:"json",
		        success: function(data) {
		        	data.unshift({code:'',value:'--请选择--'});
		        	$('#colName').combobox('loadData',data);
		        	$('#signName').combobox({code:'',value:'--请选择--'});
		        }
			});
			//加载级别
			$.ajax({
				//async:false,
				type:"POST",
		        url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getallQuery.do',
		        dataType:"json",
		        success: function(data) {
		        	qmaps = data;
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
				var url="${pageContext.request.contextPath}/baseinfo/baseinfo/getMsTableTaskInfoPage.do?"+$("#myform").serialize();
				$('#dgExcel').datagrid({url:url});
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
		function checkandimpSure(){
			var checkandimpFile = $('#checkandimp').textbox('getValue');

			if(checkandimpFile==null||checkandimpFile==""){
				$('#checkandimpMessage').html("请选择文件！！");
				return false;
			}
		
	    	//上传方法
	    	$('#myform').form('submit',{ 
            	url:"${pageContext.request.contextPath}/baseinfo/baseinfo/checkandimpmstabletask.do", 
				onSubmit: function(){
		        	var isValid = $(this).form('validate');
					if (!isValid){
						$.messager.progress('close');
					}
					return isValid;	            
				},    
				success:function(data){
			        var json = $.parseJSON(data);
			        var messages = (json.message).split("~%huarui%~");
			        if(messages[1]==null||messages[1]==''){
			        	$("#logPathId").hide();
			        }else{
			        	$("#logPathId").show();
			        	$("#logPathId").val = messages[1];
			        	downLoadPath = messages[1];
			        	var newHref = "${pageContext.request.contextPath}/baseinfo/baseinfo/downloadonpath.do?path="+downLoadPath;
			        	$('#logPathId').attr("href",newHref );
			        }
	           		if(json.success){
	           			//导入成功，提示成功
	            	//	$.messager.alert('提示信息',json.message,'info');
	            		$('#checkandimpMessage').html(messages[0]);
	            	//	$('#dgExcel').datagrid('reload');
				//		$('#importDesWin').window('close');
					}
					else{
						$('#checkandimpMessage').html(messages[0]);
					  //   $.messager.alert('失败', json.message, 'error');
					}
	           		var url="${pageContext.request.contextPath}/baseinfo/baseinfo/getMsTableTaskInfoPage.do?"+$("#myform").serialize();
					$('#dgExcel').datagrid({url:url});
				}
	 		});
		}
		function addCon(){
			var tjcode = $('#colName').val()+"";
			var gxcode = $('#signName').val();
			var val = $('#tjval').val()+"";
			if(tjcode.trim()==''){
			    alert('请选择条件！');
				return ;
			}
			if(val.trim()==''){
			    alert('请填写条件值！');
				return ;
			}
			var dataType = 0;
			if(tjcode==11 || tjcode==23 || tjcode==26 ){
			 	dataType = 1;
		  		val = $('#startDate').val();
		  	}
			var disCon = "["+qmaps[tjcode]['DISP_NAME'] +"]  " +qmaps[gxcode]['DISP_NAME'] +"  [" +val+"]";
			if(tjcode==25)
		  	{
		  		var tmp = val==1?"归档":"下载";
		  	    disCon = "["+qmaps[tjcode]['DISP_NAME'] +"]  " +qmaps[gxcode]['DISP_NAME'] +"  [" +tmp+"]";
		  	}
			var con = qmaps[tjcode]['NAME'];
			if('eq'==qmaps[gxcode]['EXPRESSION']){
				if(1==dataType){
					con = "to_char("+con+",'yyyy/MM/dd')" +" = '"+val+"' ";
				}else{
					if(con=='TABLE_NAME'){
						con = " exists (select ID from ms_apply_table where table_name = '"+val+"' and T.apply_id=apply_id)";
						
					}else{
			    		con = con +" = '"+val+"'";
					}
				}
			}
			if('gt'==qmaps[gxcode]['EXPRESSION']){
			    con = "to_char("+con+",'yyyy/MM/dd')" +" > '"+val+"' ";
			}
			if('lt'==qmaps[gxcode]['EXPRESSION']){
			    //con = con +" < to_date('"+val+"','yyyy/MM/dd')";
			    con = "to_char("+con+",'yyyy/MM/dd')" +" < '"+val+"' ";
			}
			if('like'==qmaps[gxcode]['EXPRESSION']){
				if(con=='TABLE_NAME'){
					con = " exists (select ID from ms_apply_table where table_name like '%"+val +"%' and T.apply_id=apply_id)";
						
				}else{
			    	con = con +" like '%"+val +"%' ";
				}
			}
			var ra = 0;
			var tmp = disCon;
			var tmp2 = con;
			$('input:checkbox:checked').each(function(i,val){
				if('ra1'==val.id){
					tmp = "并且  " + disCon;
					tmp2 = " and " + con;
					ra = 1;
				}
				else if('ra2'==val.id){
					tmp = "或者 "+disCon;
					tmp2 = " or " + con;
					ra = 2;
				}
				if('kh2'==val.id){
					tmp = tmp + "  )";
					tmp2 =  tmp2 + "  )";
				}
				if('kh1'==val.id){
				    if(ra==1){
				    	tmp = " 并且 (   " + disCon ;
				    	tmp2 = " and (   " + con ;
				    }else if(ra==2){
						tmp = " 或者 (   " + disCon ;
						tmp2 =  " or (   " + con ;
				    }else{
				    	tmp = " (   " + disCon ;
						tmp2 =  " (   " + con ;
				    }
				}
			});
			disCon =  tmp;
			con = tmp2;
			condition[condition.length] = disCon;
			condition2[condition2.length] = con;
			var allCond = '';
			for(var i=0;i<condition.length;i++){
				allCond =allCond + condition[i] +"\n";
			}
			$('#allCond').val(allCond);
			$('input:checkbox:checked').attr('checked',false);
		}
		function delCon(){
			$('#allCond').val('');
			condition.length =0;
			condition2.length =0;
			$('input:checkbox:checked').attr('checked',false);
		}
	</script>
	<style>
	#tb input[name="uploadfile"]{width:210px!important;cursor:pointer;position:relative;z-index:-1;}
	#tb .wrapFile{display:inline-block;top:7px;height:26px!important;top:10px;}
	</style>
</head>
<body class="easyui-layout tmcpLayout">
	<div class="tmcpCenter" region="center">
		<div id="dgExcel" title="导入Excel"  style="height: 100%; width: 100%;"
		data-options="
				rownumbers:true,
		 		autoRowHeight:false,
				pagination:true,
				pageSize:10"></div>
		<div id="tb" class="clearfix" style="padding:5px;height:auto;display:none;">
			<form id="myform" method="post" enctype="multipart/form-data" style="width:100%;float:left;">
				<div class="importTbFir" >
					<span class="toolName" style="width:160px;">文件名称（带完整路径）：</span>	
					<input class="easyui-filebox" data-options="prompt:'',buttonText:'选择文件'" id="checkandimp" name="checkandimpFile" style="width:300px;height:36px;">
					<span class="toolSpan">
						<a href="javascript:void(0)" class="easyui-linkbutton" style="width:60px;" onclick="checkandimpSure();">确&nbsp;定</a>		
					</span>
					<input type="hidden" id="logPathName" name="logPathName">
					<span class="toolSpan">
						<a style="color:#ff4f4f;" id="checkandimpMessage" name="checkandimpMessage" ></a>
						<a href="#" style="color:#006FC7;" id="logPathId" hidden="true" >错误日志</a>
					</span>
				</div>
				<div style="width:880px;" class="toolSelSe">
						<span class="toolSpan">
							<label for="eventCode">
							数据源名称:
							</label>
							<input name="sourceName" class="easyui-validatebox" type="text"
								style="width: 150px;" />
						</span>
						<span class="toolSpan">
							<label for="status">
							表所属用户:
							</label>	
								<input  class="easyui-validatebox" name="tableOwner" id="tableOwner"
								 style="width: 200px;" type="text" />						
						</span>	
						<span class="toolSpan">
							<label for="status">
							表名:
							</label>	
								<input  class="easyui-validatebox" name="tableName" id="tableName"
								 style="width: 200px;" type="text" ></input>						
						</span>	
						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>
					</div>
				<div class="widthSearch" >
					<span class="toolSpan">
						<!--<span class="toolName">选择条件:</span>-->
						<!--<input name="sourceId" id="typeForm" class="easyui-combobox" style="width:100px"
							data-options="
							valueField:'sourceTargetId',
							textField:'NAME',
							url:'${pageContext.request.contextPath }/task/scan/getSourceList.do',
							loadFilter:function(data){data.unshift({sourceTargetId:'',NAME:'-请选择-'});
							return data;}
							"/>	 
						<input name="colName" id="colName" class="easyui-combobox" style="width:100px" 
						data-options="valueField:'code',textField:'value',panelHeight:'150',
						onChange:function(){
							var colNameStr = $('#colName').textbox('getValue');
							
							$.ajax({
								type:'POST',
		        				url:'${pageContext.request.contextPath}/baseinfo/baseinfo/getsignNameId.do?code='+colNameStr ,
		        				dataType:'json',
						        success: function(data) {
						        	data.unshift({code:'',value:'--请选择--'});
						        	$('#signName').combobox('loadData',data);
						        }
							});
						}
						" />
						<input name="signName" id="signName" class="easyui-combobox" style="width:100px" 
						data-options="valueField:'code',textField:'value',panelHeight:'150'" />
						<input name="tjval" id="tjval" type="text" style="border:1px solid #dadada;">-->
					</span>
					<span class="toolSpan radioExcel">
						<!--<label><input id="ra1" name="andOr" class="easyui-validatebox" type="checkbox"/>并且</label>
						<label><input id="ra2" name="andOr" class="easyui-validatebox" type="checkbox"/>或者</label>
						<label><input id="kh1" name="kh" class="easyui-validatebox" type="checkbox"/>左括号</label>
						<label><input id="kh2" name="kh" class="easyui-validatebox" type="checkbox"/>右括号</label>-->
					</span>				
					<span class="toolSpan">
						<!-- <span class="toolName">执行语句:</span>
						<textarea id="allCond" rows=5 name="allCond" style="width:380px;" class="textarea easyui-validatebox"> </textarea> -->
					</span>
					<span class="toolSpan">
						<!--<a href="javascript:void(0);" style="width:60px;" class="easyui-linkbutton" onclick="addCon();">加&nbsp;入</a>-->
					</span>
					<span class="toolSpan">
						<!--<a href="javascript:void(0);" style="width:60px;" class="easyui-linkbutton" onclick="delCon();">删&nbsp;除</a>-->
					</span>
					<span class="toolSpan">
						<!--<a id="search" href="javascript:void(0);" style="width:60px;" class="easyui-linkbutton" >查&nbsp;询</a>-->
					</span>
				</div>
			</form>
		</div>
	</div>
</body>
</html> 