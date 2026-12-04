<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>

<html>
  <head>
  		<title>操作历史记录2</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
	    <%@include file="/jsp/public/dictUtil.jsp" %>
	    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
		<script type="text/javascript">
		
		
		$(function(){
			
			$('#operationHistory').datagrid({    
		    	url:'${pageContext.request.contextPath}/sys/operation/getTaskHistoryByContition.do?pid='+${param.operationId}, 
		    	singleSelect:true,
		    	fitColumns:true,
		    	//iconCls:'icon-edit',
		    	pagination:true,
		    	pageList: [10, 20, 50],
		    	columns:[[
					{field:'ck',checkbox:true },
					{field:'id','title':'id',hidden:'true'},
					{field:'taskName','title':'任务名称',width:'13%'},
					{field:'startDate','title':'开始时间',width:'13%'},
					{field:'endDate','title':'结束时间',width:'13%'},
					{field:'sumTotal','title':'总数',width:'13%'},
					{field:'completeTotal','title':'完成数',width:'13%'}
				]],
				'toolbar':"#tb"
			});
			
		});	
		</script>
  </head>
  <body class="easyui-layout">
	<div class="tmcpCenter" region="center" >		
			<div id="operationHistory" style="height: 100%; width: 100%;" data-options="
	   												rownumbers:true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10,fitColumns:true,">
		    </div>	
		    <div id="tb" style="padding:5px;height:auto">
				<div class="comeBackFr">
						<a  href="javascript:history.back(-1);">返回</a>
				</div>		    
				<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
					<input class="easyui-validatebox" type="text" id="pid" name="pid" style="display: none;"/>
					<div style="width:680px;" class="toolSelSe">
						<span class="toolSpan">
							<label for="eventCode">
							任务名称:
							</label>
							<input name="taskName" class="easyui-validatebox" type="text" style="width: 150px;" />
						</span>	
						<span class="toolSpan">
							<label for="startDate">
								开始时间:
							</label>
							<input name="startDate" type="text" class="easyui-datebox"/>
						</span>
						<span class="toolSpan">
							<label for="endDate">
								结束时间:
							</label>
							<input name="endDate" type="text" class="easyui-datebox" />
						</span>					
						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>					
					</div>
				</form>		    
		    </div>			
	</div>  
  </body>
</html>
