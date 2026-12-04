<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
String sourcePage=request.getParameter("sourcePage");
%>
<% String taskId=request.getParameter("taskId");%>
<html>
	<head>
		<base href="<%=basePath%>">
		<title>任务状态</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<%@include file="/jsp/public/dictUtil.jsp" %>
    	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
   	    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
		<script type="text/javascript">
		var taskStatusMap = getmap("taskStatus");//获取数据字典参数对应的值
		
		$().ready(function(){
			
			var currentStatus='';
			$.ajax({
			    cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/task/task/lookTaskStatus1.do?taskId=${param.taskId}',
				async: false,
				dataType:"json",
				success: function(data) {
					$("#taskName").html(data.taskName);
					$("#totalCount").html(data.totalCount);
					currentStatus=data.status;
					$("#status").html(taskStatusMap.get(data.status));
					$('#taskproing').progressbar('setValue', data.taskProing);
					$("#completeCount").html(data.completeCount);
					$("#completeNumber").html(data.countNum);
					$("#filareCount").html(data.filareCount);
					$("#execeptionError").html(data.execeptionError);
					$("#runtime").html(data.runtime);
					//$("#tmptime").html(data.tmptime);
					//$("#readonlystatus").html(taskStatusMap.get(data.status));
				}
			});
			
			$.ajax({
			    cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=taskStatus',
				async: false,
				dataType:"json",
				success: function(data) {
					var statusHtml=''
					statusHtml+='<option value='+currentStatus+'>'+taskStatusMap.get(currentStatus)+'</option>';
					for(var i=0;i<data.length;i++){
						if(data[i].code != currentStatus){
							statusHtml+='<option value='+data[i].code+'>'+data[i].value+'</option>';
						}
					}
					$("#modStatus").html(statusHtml);
					
				}
			});
			
		});
			/**
			 * 切换状态
			 */
	 		function saveStatus(){
				var taskId = $("#taskId").val();
				var status = $("#modStatus").val();
				$.ajax({
				    cache: true,
					type: "GET",
					url:'${pageContext.request.contextPath}/task/task/modStatus.do?taskId='+taskId+'&status='+status+'&sourcePage=${param.sourcePage}',
					async: false,
					dataType:"json",
					success: function(data) {
						parent.$('#taskStatuswin').window('close');
						//parent.$.messager.alert('成功', data.message, 'info');
					}
				});
				
			} 
			/* //queren 关闭
			function saveStatus(){
				parent.$('#taskStatuswin').window('close');
			} */
	</script>
	</head>
	<body class="easyui-layout">
		<input class="easyui-validatebox" value=<%=taskId%> id="taskId" name="taskId" style="display: none;"/>
			<div id="parentWin" style="" >
					    <div style="margin-top:20px;">
					    	<table border="0px" width="600px;" id="">
								<tr>
									<td class="keytd"><span>任务名称：</span></td>
									<td class="valtd" id="taskName"></td>
									<td class="keytd"><span>脱敏表（文件）总数量：</span></td>
									<td class="valtd" id="totalCount"></td>
								</tr>
								<tr>
									<td class="keytd"><span>状态：</span></td>
									<td class="valtd" id="status"></td>
									<td class="keytd" ><span>失败数量：</span></td>
									<td class="valtd" id="filareCount"></td>
								</tr>
								<tr>
									<td class="keytd"><span>进度：</span></td>
									<td class="valtd">
										<div id="taskproing" class="easyui-progressbar"  >
										</div>
									</td>
									<td class="keytd"><span>状态修改：</span></td>
									<td class="valtd" id="readonlystatus"></td>
									<!--170725 前台不修改状态  -->
						 			<td class="valtd" >
										<select id="modStatus">
											
										</select>
									</td> 
								</tr>
								<tr>
									<td class="keytd"><span>完成数量：</span></td>
									<td class="valtd" colspan="1" style="width: auto;" id="completeCount"></td>
									<td class="keytd"><span>完成条数：</span></td>
									<td class="valtd" colspan="2" style="width: auto;" id="completeNumber"></td>
								</tr>
								<tr class="errorInfo">
									<td class="keytd"><span>返回信息：</span></td>
									<td class="valtd" colspan="1" style="width: auto;" id="execeptionError"></td>
									<td class="keytd"><span >运行时间：</span></td>
									<td class="valtd" colspan="2" style="width: auto;" id="runtime"></td>
								</tr>
							</table>
					    </div>	
					   <div class="submitButton clearfix">
							<button href="javascript:void(0)" style="margin-right:50px;margin-top:20px;float:right;" class="easyui-linkbutton" onclick="saveStatus()">确认</button>
						</div>		    
				</div> 
	</body>
</html>