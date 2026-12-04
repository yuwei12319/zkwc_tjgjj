<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
%>
<% String templateId=request.getParameter("templateId");%>
<html>
	<head>
		<base href="<%=basePath%>">
		<title>模板管理</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<script type="text/javascript">
			$.ajaxSettings.async = false;
		$().ready(function(){
			
			    $.ajax({
         			cache: true,
         			type: "POST",
         			url:"${pageContext.request.contextPath}/math/elementSearchDetails/ajaxList.do",
         			async: false,
         			dataType:"json",
         			success: function(data) {
         				$("#left").empty();
         				var dataArr = data.rows;
         				for(var i=0;i<dataArr.length;i++){
							$("#left").append("<option value='"+dataArr[i].elementId+"'>"+dataArr[i].elementName+"</option>");
        				}
         			}
          		});
			    var templateId = $("#templateId").val();
				  var url= "${pageContext.request.contextPath}/math/template/getTemplateByPrimaryKey.do?templateId="+templateId;
				  // 设置加载完成后回调  
				  $('#parentForm').form('load',url);
			  $.ajax({
       			cache: true,
       			type: "POST",
       			url: "${pageContext.request.contextPath}/math/template/getTemplateByPrimaryKey.do?templateId="+templateId,
       			async: false,
       			dataType:"json",
       			success: function(data) {
       				for(var i=0;i<data.ruleList.length;i++){
       					var $table = $("#tbl");
					        var tr = "<tr><td>"+data.elementList[i].elementName+"+"+data.ruleList[i].securityRuleName+"</td></tr>";
					        $table.append(tr);
       				}
       			}
        	  });
			  
		$.ajax({
         	cache: true,
         	type: "POST",
         	url:"${pageContext.request.contextPath}/math/management/mathRulePage.do",
         	async: false,
         	dataType:"json",
         	success: function(data) {
	         	if(data.success){
					var dataArr = data.rows;
		            for(var i=0;i<dataArr.length;i++){
						$("#right").append("<option value='"+dataArr[i].securityRuleId+"'>"+dataArr[i].securityRuleName+"</option>");
		            }
				}
         	}
          	}); 
		});
	</script>
		<style type="text/css">
			
			.textbox{border-radius:0;border:1px solid #dadada;box-shadow:none;}
			.temname label{width:96px;margin-right:10px;text-align:right;display:block;float:left;font-size;14px;line-height:26px;}
			.temname input{width:360px!important;text-align:left;float:left;border:1px solid #dadada;line-height:30px;height:30px;color:#333;background:#fff;}
			.f_left select,.f_right select{border:1px solid #dadada;}
			.f_left{float:left;width:160px;margin-top:20px;}
			.f_center{float:left;width:40px;text-align:center;padding-top:80px;font-size:24px;font-weight:bold;}
			.f_right{float:left;width:160px;margin-top:20px;}
			.top_l{margin-bottom:5px;font-size:12px;}
			.top_r{margin-bottom:5px;font-size:12px;}
			.tmtip label{width:96px;margin-right:10px;text-align:right;float:left;display:block;margin-top:120px;font-size:12px;}
			.tmtip .f_l{width:360px;float:left;}
			.mlutip{margin-left:106px;width:400px;margin-top:20px;}
			.mlutip a{background:#fff;border:1px solid #dadada;width:360px;background:#f3f3f3;}
			.mlutip table{border:1px solid #dadada;margin-top:10px;width:360px;height:160px;}
			.mlutip table tr td{border:none;height:26px;line-height:26px;font-size:12px;}
			.distip{margin-top:20px;}
			.distip label{width:96px;display:block;text-align:right;float:left;margin-right:10px;}
			.distip textarea{width:360px;height:80px;float:left;}
			.mlutip .l-btn-text{backgound:#fff;}
			.distmpButton{margin-bottom:20px;}
			.distmpButton a{width:66px;height:24px;line-height:26px;}
			#selectId{vertical-align:middle;}
		
		</style>
	</head>
	<body class="easyui-layout">
		
			<div id="parentWin" style="" >
					<form id="parentForm" method="post" enctype="application/x-www-form-urlencoded" >
					    <input class="easyui-validatebox" value="<%=templateId%>" style="visibility: hidden;" id="templateId" type="text" name="templateId" data-options="required:false"/>   
					    <div class="temname">
					        <label for="templatename">模板名称:</label>   
					        <input id="templatename" class="easyui-textbox" type="text" name="templateName" data-options="required:true" readonly="readonly"/>   
					    </div>
					    <div>
					    	<table border="0px" width="500">
			
								<tr>
								<td>
									<div class="tmtip">
									  <label for="security">脱敏策略:</label>  
									  <div class="f_l"> 
											<div class="f_left">
												<div class="top_l">敏感信息</div>
												<select multiple="multiple" style="width: 160px;height: 200px;" id="left">
												</select>
											</div>
											<div class="f_center">+</div>
											<div class="f_right">
												<div class="top_r">
													<span>算法</span>
													<span style="float:right;"><input type="checkbox" name="" id="selectId" checked="checked" /><span for="selectId">显示全部</span></span>
												</div>
												<select multiple="multiple" style="width: 160px;height: 200px;" id="right">
												</select>
											</div>
										</div>
									</div>
								</td>
								</tr>
								
							</table>
					    </div>
					   
					    <div class="mlutip">
					    	<a class="easyui-linkbutton">添加组合策略</a>
					    	<table id="tbl" border="1px">
								<tr>
									
								</tr>
							</table>
			
					    </div>
					    <div class="distip">   
					        <label for="description">描述:</label>
					        <textarea id="desc" class="easyui-textbox" data-options="multiline:true" name="description" style="height:80px;width:360px"></textarea>
					    </div>  
				   </form>
				</div> 
	</body>
</html>