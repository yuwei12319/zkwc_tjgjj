<%@ page language="java" import="java.util.*" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>

<!DOCTYPE HTML PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN">
<html>
  <head>
		<base href="<%=basePath%>">
		<title>报表详细展现</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<script type="text/javascript">
			$(document).ready(function(){
			var startTime;
			var endTime;
				$("#dg").datagrid({
					url:'${pageContext.request.contextPath}/zx/reports/dgDeseDetail.do',
				   	checkOnSelect: true,
				   	singleSelect:true,
				   	fitColumns:true,
				   	pageList: [10, 20, 50],
	    	    	columns:[[
	    				{field:'database',title:'库',width:'12%'},
	    				{field:'sensitiveType',title:'敏感字段类别数量',width:'12%'},
	    				{field:'sensitiveField',title:'敏感字段数量',width:'12%'},
	    				{field:'tmTable',title:'脱敏表数量',width:'12%'},
	    				{field:'tmStartdate',title:'开始时间',width:'12%'},
	    				{field:'tmEnddate',title:'结束时间',width:'12%'},
	    				{field:'time',title:'总共用时',width:'12%',formatter:function(value,row,index){
	    					var startTime = new Date(row.tmStartdate).getTime();
	    					var endTime = new Date(row.tmEnddate).getTime();
	    					return timeformation((endTime-startTime)/1000);	    	
	    				}},
	    				{field:'appno',title:'申请单号',width:'12%'}
	    	    	]]					
				});
				
				startTime = new Date().getTime();
				while(true){
					endTime = new Date().getTime();
					if(endTime - startTime>500){
						break;
					}
				}				
				
				$("#dg1").datagrid({
					url:'${pageContext.request.contextPath}/zx/reports/dg1DeseDetail.do',
					checkOnSelect: true,
				   	singleSelect:true,
				   	fitColumns:true,
				   	pageList: [10, 20, 50],
	    	    	columns:[[
	    				{field:'database',title:'季度',width:'12%'},
	    				{field:'sensitiveType',title:'敏感字段类别数量',width:'12%'},
	    				{field:'sensitiveField',title:'敏感字段数量',width:'12%'},
	    				{field:'tmTable',title:'脱敏文件数量',width:'12%'},
	    				{field:'tmStartdate',title:'开始时间',width:'12%'},
	    				{field:'tmEnddate',title:'结束时间',width:'12%'},
	    				{field:'time',title:'总共用时',width:'12%',formatter:function(value,row,index){
	    					var startTime = new Date(row.tmStartdate).getTime();
	    					var endTime = new Date(row.tmEnddate).getTime();
	    					return timeformation((endTime-startTime)/1000);	    					
	    				}},
	    				{field:'appno',title:'申请单号',width:'12%'}
	    	    	]]					
				});	
				

				startTime = new Date().getTime();
				while(true){
					endTime = new Date().getTime();
					if(endTime - startTime>500){
						break;
					}
				}
								
				$("#dg2").datagrid({
					url:'${pageContext.request.contextPath}/zx/reports/dg2DeseDetail.do',
					checkOnSelect: true,
				   	singleSelect:true,
				   	fitColumns:true,
				   	pageList: [10, 20, 50],
	    	    	columns:[[
	    				{field:'database',title:'脱敏类别',width:'12%'},
	    				{field:'sensitiveType',title:'敏感字段类别数量',width:'12%'},
	    				{field:'sensitiveField',title:'敏感字段数量',width:'12%'},
	    				{field:'tmTable',title:'脱敏表/文件数量',width:'12%'},
	    				{field:'tmStartdate',title:'开始时间',width:'12%'},
	    				{field:'tmEnddate',title:'结束时间',width:'12%'},
	    				{field:'time',title:'总共用时',width:'12%',formatter:function(value,row,index){
	    					var startTime = new Date(row.tmStartdate).getTime();
	    					var endTime = new Date(row.tmEnddate).getTime();
	    					return timeformation((endTime-startTime)/1000);	    	    					
	    				}},
	    				{field:'appno',title:'申请单号',width:'12%'}
	    	    	]]					
				});					
			});
	//秒转时间
	function timeformation(value){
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
   	function exportExcel(){
      		var options = $("#dg").datagrid('getPager').data("pagination").options;
    		var page = options.pageNumber;//当前页数 
    		$("#page").val(page);
    		
      		var options1 = $("#dg1").datagrid('getPager').data("pagination").options;
    		var page1 = options1.pageNumber;//当前页数 
    		$("#page1").val(page1);  
    		
      		var options2 = $("#dg2").datagrid('getPager').data("pagination").options;
    		var page2 = options2.pageNumber;//当前页数 
    		$("#page2").val(page2); 
    		    		  		
    		var executeWay = $("input[name=exportWay]:checked").val();
    		if(executeWay=='All'){
    			$("#rows").val(10000000);
    		}
    		$("#exportForm").submit();
    		$('#chooseWayDiv').window('close');
    	}
    	function exportWay(){
    		$("#exportWay1").attr("checked",true);
    		$('#chooseWayDiv').window('open').window('resize',{
    			top:'30%',
    			left:'30%'
    		});
    	}			
		</script>
  </head>
  
  <body style="background:#eee;">
  
		<form action="<%=path%>/zx/reports/exportDesc.do" id="exportForm" method="post">
			<input type="hidden" name="page" id="page" />
			<input type="hidden" name="page1" id="page1" />
			<input type="hidden" name="page2" id="page2" />
			<input type="hidden" name="rows" id="rows" />
		</form>  
  	<a href="javascript:void(0)" class="easyui-linkbutton" onclick="exportWay()">导出</a>
	<div id="dg" class="easyui-datagrid" title="测试整批换数脱敏" style="height:300px; width:100%;padding: 5px; "
		data-options="region:'center',rownumbers:true,checkOnSelect: true,singleSelect:true,autoRowHeight:false,pagination:true,pageSize:10">
	</div>
	<div id="dg1" class="easyui-datagrid" title="ODS季度脱敏" style="height:300px; width:100%;padding: 5px;"
		data-options="region:'center',rownumbers:true,checkOnSelect: true,singleSelect:true,autoRowHeight:false,pagination:true,pageSize:10">
	</div>	
	<div id="dg2" class="easyui-datagrid" title="日常申请" style="height:300px; width:100%;padding: 5px; "
		data-options="region:'center',rownumbers:true,checkOnSelect: true,singleSelect:true,autoRowHeight:false,pagination:true,pageSize:10">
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
