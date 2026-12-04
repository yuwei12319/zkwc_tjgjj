<%@ page language="java" import="java.util.*" pageEncoding="UTF-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>

<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN">
<html>
  <head>
		<title>报表详细展现</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<script type="text/javascript">
			$(function(){
				$("#dg3").datagrid({
					url:'${pageContext.request.contextPath}/zx/reports/dgCollectDetail.do',
				   	checkOnSelect: true,
				   	singleSelect:true,
				   	pageList: [10, 20, 50],
	    	    	columns:[[
						{field:'tmResourceIndex',title:'来源',width:'20%',hidden:true},
						{field:'tmType',title:'类型',width:'20%',hidden:true},
	    				{field:'appno',title:'申请单号',width:'20%'},
	    				{field:'tmeme',title:'脱敏主题',width:'20%'},
	    				{field:'dbcount',title:'整库数量',width:'20%',formatter:function(value,row,index){
	    					if(row.tmeme=='ODS季度脱敏'){
	    						return ''
	    					}
	    					if(row.tmType=='A' && row.tmResourceIndex=='D'){
	    						return ''
	    					}
	    					return value;
	    				}},
	    				{field:'filecount',title:'文件数量',width:'20%',formatter:function(value,row,index){
	    					if(row.tmeme=='测试整批换数'){
	    						return ''
	    					}
	    					if(row.tmType=='C' && row.tmResourceIndex=='D'){
	    						return ''
	    					}	    					
	    					return value;
	    				}},
	    				{field:'applyTime',title:'申请时间',width:'20%',formatter:function(value,row,index){
	    					return value.substring(0,value.length-2);
	    				}}
	    	    	]]					
				});	
				
				var startTime;
				var endTime;
				startTime = new Date().getTime();
				while(true){
					endTime = new Date().getTime();
					if(endTime - startTime>500){
						break;
					}
				}
				
				$.ajax({
					type:"POST",
			        url:'${pageContext.request.contextPath}/zx/reports/statis.do',
			        dataType:"json",
			        success: function(data) {
			        	$("#spanId").html(data.message);
			        }
				});	
			});
	    	function exportWay(){
	    		$("#exportWay1").attr("checked",true);
	    		$('#chooseWayDiv').window('open');
	    	}
	       	function exportExcel(){
	      		var options = $("#dg3").datagrid('getPager').data("pagination").options;
	    		var page = options.pageNumber;//当前页数 
	    		$("#page").val(page);
	    		
	    		var executeWay = $("input[name=exportWay]:checked").val();
	    		if(executeWay=='All'){
	    			$("#rows").val(10000000);
	    		}
	    		$("#exportForm").submit();
	    		$('#chooseWayDiv').window('close');
	    	}	    	
		</script>
  </head>
  
  <body style="background:#eee;">
    <a href="javascript:void(0)" class="easyui-linkbutton" onclick="exportWay()">导出</a>
	<form action="<%=path%>/zx/reports/exportCollect.do" id="exportForm" method="post">
		<input type="hidden" name="page" id="page" />
		<input type="hidden" name="rows" id="rows" />
	</form>      
	<div id="dg3" class="easyui-datagrid" title="脱敏汇总" style="width:100%;height:65%;   padding: 5px; "
		data-options="region:'center',rownumbers:true,checkOnSelect: true,singleSelect:true,autoRowHeight:false,pagination:true,pageSize:10">
	</div> 
	
	<div style="width: 100%;height: 150px;background:#ECFFFF;">
		<span style="position: absolute;left: 250px;padding-top: 60px;"> 
			<b style="font-size:20px;！important">统计 : </b>
			<span id="spanId" style="font-size:20px;！important"></span>
		</span>
	</div>
	<!-- 导出方式 -->
	<div id="chooseWayDiv" style="width:500px;height:200px;" class="easyui-window" data-options="title:'导出方式', minimizable: false,
		collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true">
		    <div style="margin-top:20px;">
		    	<table border="0px" id="">
					<tr>
						<td class="keytd"><input type="radio" checked="checked" name="exportWay" id="exportWay1" value="currPage">
										<label for="yes">当前页</label>
						</td>
						<td class="valtd"><input type="radio"  name="exportWay" id="exportWay2" value="All">
										<label for="yes">全部</label>
						</td>
					</tr>
				</table>
		    </div>	
		   <div class="submitButton clearfix">
				<button href="javascript:void(0)" style="margin-right:50px;margin-top:20px;float:right;" class="easyui-linkbutton" onclick="exportExcel()">确认</button>
			</div>				    
	</div> 	 
  </body>
</html>
