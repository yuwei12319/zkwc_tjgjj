<%@ page language="java" import="java.util.*" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
  <head>
	<meta charset="UTF-8">
  	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
    <title>设置参数</title>
    <script type="text/javascript">
    	var paramType = '<%=request.getParameter("paramType")%>';
    	var securityRuleId = '<%=request.getParameter("securityRuleId")%>';
    	var type = '<%=request.getParameter("type")%>';
    	
    	window.onload = function(){
    		var jsondata = [{label: "--请选择--",value: ""},{label: "脱敏",value: "Y"},{label: "不脱敏", value: "N"}];
    		
			$.ajax({
				async: false,
				url:"${pageContext.request.contextPath}/math/key_management/getParameterBySRId.do?securityRuleId="+securityRuleId,
				type:'get',
				dataType:'json',
				success:function(data){
					if(data.success){
						var arr = data.rows;
						for(var i = 0;i < arr.length;i++){
							var obj = arr[i];
							var html = "<div style='margin-bottom:5px;'>";
								html += "<span class='firstNameLabel'>"+obj.description+"：</span>";
								html += "<input id='"+obj.parameterName+"' class='easyui-combobox' name='"+obj.parameterName+"' namerel='"+obj.parameterName+"' labelrel='"+obj.description+"'";
								html += "data-options=\"valueField:'value',textField:'label',panelHeight:'auto'\" />";
								html += "</div>";
							$("#_INPUT_BOX").append(html);
							$("#"+obj.parameterName).combobox();
							$("#"+obj.parameterName).combobox("loadData",jsondata);
							$("#"+obj.parameterName).combobox("select",obj.parameterValue);
						}
					}else{
						$.messager.alert('提示', '获取算法参数失败！', 'info');
					}
				}
			});
    	}
    	
    	function submitForm(){
    		var showComboboxs = $("#_INPUT_BOX .easyui-combobox");
    		
    		var _list={};//拼装数据
    		var srp = new Array();
    		for(var i = 0;i < showComboboxs.length;i++){
    			var parameterName = $(showComboboxs[i]).attr("namerel");
    			var parameterValue = $(showComboboxs[i]).combobox("getValue");
    			if(parameterValue == ""){
    				parent.$.messager.alert('失败', '参数不能为空，请检查参数选项 !', 'error');
    				return;
    			}
    			_list["srpList["+i+"].securityRuleId"] = securityRuleId;
				_list["srpList["+i+"].parameterName"] = parameterName;
				_list["srpList["+i+"].parameterValue"] = parameterValue;
				_list["srpList["+i+"].type"] = 1;
				_list["srpList["+i+"].description"] = parameterName;
    			//srp.push({securityRuleId:securityRuleId,parameterName:parameterName,parameterValue:parameterValue,type:1,description:parameterName});
    		}
    		
    		$.ajax({
				async: false,
				url:"${pageContext.request.contextPath}/math/key_management/addSecurityRulesParame.do?securityRuleId="+securityRuleId,
				data: _list,
				type:'POST',
				dataType:'json',
				success:function(data){
					
					if(data.success){
						$.messager.alert('提示', data.message, 'info'); 
						setTimeout(function () {//停顿1秒
							parent.$('#addParamsWin').window('close');
					}, 1000);
						
					}else{
						$.messager.alert('失败', data.message, 'error');
					}
			
				}
			});
    	}
    </script>
  </head>
  
  <body>
	<div id="newDataBase">
		<div class="tmcpLayout dataBaseWidth">
			<form id="myform" method="post" enctype="application/x-www-form-urlencoded">
				<div class="paeameterBox clearfix"></div>
			   	<div class="clearfix " id="fixedSub" >
					<div id="_INPUT_BOX" class="userDefinedNum">
						
					</div>
				</div>
			</form>
			<div class="submitButton">
				<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
				<button id="addButtonQr" href="javascript:void(0)" class="easyui-linkbutton" onclick="submitForm()">确认</button>
			</div>
		</div>
	</div>
  </body>
</html>
