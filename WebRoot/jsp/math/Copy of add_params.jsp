<%@ page language="java" import="java.util.*" pageEncoding="UTF-8"%>
<%@page import="com.zhhr.dao.SecurityRulesParameterMapper"%>
<%@page import="com.zhhr.util.SpringUtil"%>
<%
SecurityRulesParameterMapper ttm = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");

List<Map<String,String>> ruleParamterMap = ttm.getPrameterMap(null,null,null);

Map<String, String> tmp =new HashMap<String, String>();

for (Map<String, String> map : ruleParamterMap) {
	//	System.out.println(map.get("PARAMETER_NAME"));
	//	System.out.println(map.get("PARAMETER_VALUE"));
		tmp.put(map.get("parameter_name"), map.get("parameter_value"));
	}

request.setAttribute("tmp",tmp);

System.out.println(tmp);

%>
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
    		//alert(jsondata);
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
							var parameterName = obj.parameterName;
							var parameterValue = obj.parameterValue;
							
						//	alert(parameterName);
						//	alert(parameterValue);
							
							var tag = false;
							var tag1 = false;
							if('Y'==parameterValue){
								tag = 'checked';
								tag1 ='';
								//alert('Y');
							}else{
								tag1 ='checked';
								tag = '';
								//alert('N');
							}
							
						//	alert('tag=:'+tag);
						//	alert('tag1=:'+tag1);
							
							//alert(${tmp});
							//parameterName=:SURNAME   description=:姓
							
				//	var html =	obj.description+':<label><input id="mathSelect3" name="parameterValue3" checked="true" type="radio" value="Y" />脱敏</label> ' +
				//	'<input id="mathSelect3" name="parameterValue3" type="radio" value="N" />不脱敏 </label></br> ';
					
					var	 textddl2 = '<dl class="clearfix parameterDl"><dt>'+obj.description+':</dt><dd>'+
					'<input id="mathInput2" name="parameterName" value="'+parameterName+'" style="display:none;"/>'+
					'<label><input id="mathSelect3" name="'+parameterName+'" ' +
					tag+ 
					' type="radio" value="Y" />脱敏</label> ' +
					'<input id="mathSelect3" type="radio" name="'+parameterName+'" ' +
					tag1+
					' value="N" />不脱敏 </label> ' +
					'<span class="inputRequired">&nbsp*</span></dd></dl>';
					
						//	alert('parameterName=:'+obj.parameterName);
						//	alert('description=:'+obj.description);
						//	var html = "<div style='margin-bottom:5px;'>";
						//		html += "<span class='firstNameLabel'>"+obj.description+"：</span>";
						//		html += "<input id='"+obj.parameterName+"' class='easyui-combobox' name='"+obj.parameterName+"' namerel='"+obj.parameterName+"' labelrel='"+obj.description+"'";
						//		html += "data-options=\"valueField:'value',textField:'label',panelHeight:'auto'\" />";
						//		html += "</div>";
						//	alert(textddl2);
							$("#_INPUT_BOX").append(textddl2);
							//$("#"+obj.parameterName).combobox();
						//	$("#"+obj.parameterName).combobox("loadData",jsondata);
						//	$("#"+obj.parameterName).combobox("select",obj.parameterValue);
						}
					}else{
						$.messager.alert('提示', '获取算法参数失败！', 'info');
					}
				}
			});
    	}
    	
    	function submitForm(){
    		var showComboboxs = $("#_INPUT_BOX .easyui-combobox");
    		
    		
    		//alert($('input:radio:checked').val());
    	//	var aa = $("input[type='radio']:checked").val();
    		//alert(aa);
    		
    		
    		
    		var _list={};//拼装数据
    		
    		var i=0;
    		$("input[name='parameterName']").each(

			function(){
			
				var name1 = $(this).val();
		//	alert(name1);
			//$("input[name='rd']:checked").val();
			
				var value1 = $("input[name='"+name1+"']:checked").val() ;
		//	alert(value1 );
			
			//	alert('>>securityRuleId=:'+securityRuleId );

			_list["srpList["+i+"].securityRuleId"] = securityRuleId;
				_list["srpList["+i+"].parameterName"] = name1;
				_list["srpList["+i+"].parameterValue"] = value1  ;
				_list["srpList["+i+"].type"] = 1;
				_list["srpList["+i+"].description"] = name1;
			i++;
			})
			
    		//alert('11');
    	//	return;
    		
    		$.ajax({
				async: false,
				url:"${pageContext.request.contextPath}/math/key_management/addSecurityRulesParame.do?securityRuleId="+securityRuleId,
				data: _list,
				type:'POST',
				dataType:'json',
				success:function(data){
					if(data.success){
						$.messager.alert('提示', data.message, 'info'); 
					}else{
						$.messager.alert('失败', data.message, 'error');
					}
					parent.$('#addParamsWin').window('close');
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
