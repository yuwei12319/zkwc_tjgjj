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
for (Map.Entry<String,String> entry : tmp.entrySet()) {  
    
    System.out.println("Key = " + entry.getKey() + ", Value = " + entry.getValue());  
  
}  

%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>密钥管理</title>
<%@include file="/jsframe/baseEasyui.jsp"%>
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath}/themes/mystyle.css">
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath }/themes/icon.css">
<%@include file="/jsp/public/dictUtil.jsp" %>
<style>
#newDataBase dt {
	width: 208px;
}
</style>
<script type="text/javascript">
	var mathtypeMap= getmap("mathtype");//获取数据字典参数对应的值
	$.extend($.fn.validatebox.defaults.rules, {
		maxLength: {
			validator: function(value, param){
				return  15 >= value.length;
			},
			message: '输入内容不能超过15个字符'
		}
	});
	
	//固定唯一输入数值验证用 
    $.extend($.fn.numberbox.defaults.rules, {
		numcheck: {
			validator: function(value){
	        if($('#fixedSubInputCustom').prop('checked')||$('#fixedSubInputCustom1').prop('checked')){
	  		  $("#fixedSubNum").show();
	  	      if(value<=0) {	  	       
	  	      	return false;
	  	      }else if(value>100){
	  	      	return false;
	  	      }
	  	      return true;
			 }else {
			 	return true;
			 }
			},
			message: '输入整数必须大于0,小于100!'
		},
		gdth: {
			validator: function(value){
	        if($('#fixedSubInputCustom2').prop('checked')){
	  	      if(value<0) {	  	       
	  	      	return false;
	  	      }else if(value>=20){
	  	      	return false;
	  	      }
	  	      return true;
			 }else {
			 	return true;
			 }
			},
			message: '输入整数必须大于等于0,小于20!'
		}
	});

	
	//验证固定唯一数字输入,切换后自动赋值
	function checkFix() {
	   if($('#fixedSubInputCustom').prop('checked')){
		   //alert("自定义");
	  	   $("#fixedSubNum").show();
	  	   $('#startInputID2').numberbox({min:0,max:20,precision:0});
	  	   $('#endInputID2').numberbox({min:0,max:100,precision:0});
	  	  $('#startInputID2').numberbox('setValue',0);
          $('#endInputID2').numberbox('setValue',0);
       }else {
           //alert("全部");  
      	   $("#fixedSubNum").hide();
      	   $('#startInputID2').numberbox({min:0,max:20,precision:0});
	  	   $('#endInputID2').numberbox({min:0,max:100,precision:0});
	  	   $('#startInputID2').numberbox('setValue',0);
           $('#endInputID2').numberbox('setValue',0);
      	     //$('.numberbox').numberbox('setValue',value);
       }
   }
    /**
    * 密钥管理页面---固定替换
    *自定义状态下  ---1.验证固定唯一数字输入,比较前后两个值大小 2. 验证脱敏的字符串长度等于结束值减去开始值
    **/
	function checkFixNum() {
	   if($("#fixedSub").is(":visible")){
	  	  if($("#fixedSubNum").is(":visible")){
	  	 	 var snum = $('#startInputID2').numberbox('getValue');
	  	     var dnum = $('#endInputID2').numberbox('getValue');
	  	     
	  	     if(parseInt(dnum) <= parseInt(snum)) {
	  	   	    checkFix();
	  	   	    $.messager.alert('提示信息',"结束值必须大于开始值!", 'warning'); 
	  	   	    return false;
	  	      }
	  	      var str = $('#replaceStrID2').textbox('getValue');
	  	      if(str.length>50){
	  	      	  $.messager.alert('脱敏字段提示信息',"脱敏替换的字符串过长!请勿超过50个字符！", 'warning'); 
	  	      	   return false;
	  	      }
	  	        //$.messager.alert('提示信息',"长度："+lengthNum+"---字符串："+str);
	  	      //var lengthNum = dnum-snum+1;
	  	      	//$.messager.alert('提示信息',"长度："+lengthNum+"---字符串："+str);
	  	     /** 暂时不需要
	  	     * if(str.length==lengthNum) {
	  	     * 	return true;
	  	     * } else {
	  	     *	$.messager.alert('提示信息',"脱敏字符串长度应该等于结束值减去开始值!", 'warning');
	  	     *	return false; 
	  	     * }
	  	     **/
	  	     
	  	   }else {
	  	 	 return true;
	  	   }
	    }else {
	  	   return true;
	    }
	   return true;
   }
	
	//$.ajaxSettings.async = false;//设置为同步 
	$(function(){
		$.ajax({
   			type: "POST",
   			url:"${pageContext.request.contextPath}/math/secretKey/getParam.do",
   			async: false,
   			dataType:"json",
   			success: function(data) {
   			//	alert(133);
   			//	alert(data.message);
				$('#secretId').val(data.message);
   			}
		});
		$('#dg').datagrid({	
	    	url:'${pageContext.request.contextPath}/math/secretKey/getSecretKeyPage.do', 
	    	checkOnSelect: true, //如果为true，当用户点击行的时候该复选框就会被选中或取消选中
	    	singleSelect:true,//如果为true，则只允许选择一行
	    	pageList: [10, 20, 50],
	    	columns:[[
				{field:'ck',checkbox:true },
				//{field:'securityRuleId',title:'序号',width:'31%'},  
	        	{field:'securityRuleName',title:'算法',width:'50%'},
	        	{field:'type',title:'类型',width:'10%',formatter:function(value,row,index){return mathtypeMap.get(value);}},
				{field:'parameter',title:'参数',width:'36%',formatter:parameter}
	    	]],
	    	toolbar:"#tb"
		});
		$("body").on("click","a.del",function(){
			$(this).closest("div").remove();
			$(".paeameterBox .icon-add").parent(".parameterBtn").css("top",0);
		});
    });

    /*设置参数窗口*/
	
	var srType = null;
	function addParameter(srId){
		srType = "";
		  $('#myform').form('reset');
		  $(".paeameterBox").empty();
     	  var url= "${pageContext.request.contextPath}/math/key_management/getParameterBySRId.do?securityRuleId="+srId;
		  // 设置加载完成后回调  
          $('#myform').form({onLoadSuccess:loadsucc});
      	  $('#myform').form('load',url);	
	}
	function addParameter2(srId,type){
		  srType = type;
		  // $.messager.alert('提示信息,执行了addParameter2---srType的值: ',srType);
		  $('#myform').form('reset');
		  $(".paeameterBox").empty();
     	  var url= "${pageContext.request.contextPath}/math/key_management/getParameterBySRId.do?securityRuleId="+srId;
		  // 设置加载完成后回调  
          $('#myform').form({onLoadSuccess:loadsucc2});
      	  $('#myform').form('load',url);	
	}
	/*回显参数*/
	var arr = new Array();
	function loadsucc(data){
		arr = [];
		$(".paeameterBox").empty();
		var dataArr = data.rows;
		if(dataArr.length==0){
			//$.messager.alert('提示信息',"未配置参数!", 'info');
			return;
		}
		$('#newDataBase').window({    
			    width:620,
			    height:350,    
			    title:'设置参数',
			    inline:true,
			    modal:true,
			    maximizable:false,
			    minimizable:false,
			    collapsible:false,
			    constrain:true
			});
		$("#newDataBase").css("visibility","visible");
		$("#fixedSub").hide();
		$('#replaceStrID2').textbox({ required: false });
		for(var i= 0;i<dataArr.length;i++){
			var paramName = dataArr[i].parameterName;
			var paramType = dataArr[i].type;
			alert('paramType=:'+paramType);
			var paramDescription = dataArr[i].description;
			var v = dataArr[i].parameterValue;
			var v1 = dataArr[i].attribute1;
			if(paramType=='1'){
				var boxddl = '<dl class="clearfix"><dt>'+paramName+':</dt><dd>'+
				 '<input name="parameterName" value="'+paramName+'"style="display:none;"/><input class="combox clearSelect" name="parameterValue" ></dd></dl>'
				$(".paeameterBox").append(boxddl);
				$('.combox').combobox({
			   		url:'${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=paramName',  
					method:'get',  
					valueField:'code',    
					textField:'value',
					editable:false,
					panelHeight:'auto',
					onLoadSuccess:function(){
			   			$(".combox").combobox("setValue",v);
					},
					loadFilter:function(data){
					data.unshift({code:'',value:'--请选择--'});
					return data;
					}
				});	
			}else{
				var textddl = '<dl class="clearfix"><dt>'+paramName+':</dt><dd>'+
					'<input name="parameterName" value="'+paramName+'" style="display:none;"/><input onmouseover="setMessage(this.id)" id=\"topMessage'+i+'\" class="topMessage mathValidate easyui-validatebox clearInput" type="text" name="parameterValue" value="'+v+'" data-options="required:false,validType:[\'maxLength\']"><span class="inputRequired">&nbsp*</span></dd></dl>'
				
				$(".paeameterBox").append(textddl);
				$('.mathValidate').validatebox({    
				    required: false      
				});  
				
				}
			arr.push(paramDescription);
		}
		
	}
	
	/*回显参数  身份证和固定唯一仿真  */
	var arr2 = new Array();
	var REPLACE_START = 0;
		var REPLACE_LENGTH = 0;
		var REPLACE_STR = "";
		var REPLACE_TYPE = "";
	function loadsucc2(data){
	    //$.messager.alert('执行到了--loadsucc2',srType);
		arr2 = [];
		$(".paeameterBox").empty();
		var dataArr = data.rows;
		if(dataArr.length==0){
			//$.messager.alert('提示信息',"未配置参数!", 'info');
			return;
		}
		$('#newDataBase').window({    
			    width:620,
			    height:350,    
			    title:'设置参数',
			    inline:true,
			    modal:true,
			    maximizable:false,
			    minimizable:false,
			    collapsible:false,
			    constrain:true
		});
		$("#newDataBase").css("visibility","visible");
	 	if(srType == "mathID") {
				$("#fixedSub").hide();
				$('#replaceStrID2').textbox({ required: false });
				var	 textddl0 = '<dl class="clearfix parameterDl"><dt>'+"区域"+':</dt><dd>'+
					'<input id="mathInput0" name="parameterName1" value="区域" style="display:none;"/>'+
					'<label><input id="mathSelect0" name="区域" ' +
					<% if(tmp.get("区域")!=null && tmp.get("区域").equals("Y")){ %>'checked'<%}else{%>' '<%}%> +
					' type="radio" value="Y" />脱敏</label> ' +
					'<input id="mathSelect0" name="区域" ' +
					<%if(tmp.get("区域")!=null && tmp.get("区域").equals("N")){ %>'checked'<%}else{%>' '<%}%> +
					' type="radio" value="N" />不脱敏 </label> ' +
					'<span class="inputRequired">&nbsp*</span></dd></dl>';
				var	 textddl1 = '<dl class="clearfix parameterDl"><dt>'+"派出所"+':</dt><dd>'+
					'<input id="mathInput1" name="parameterName1" value="派出所" style="display:none;"/>'+
					'<label><input id="mathSelect1" name="派出所" type="radio"  ' +
					<% if(tmp.get("派出所")!=null && tmp.get("派出所").equals("Y")){ %>'checked'<%}else{%>' '<%}%> +
					' value="Y" />脱敏</label> ' +
					'<input id="mathSelect1" name="派出所" type="radio"' +
					<% if(tmp.get("派出所")!=null && tmp.get("派出所").equals("N")){ %>'checked'<%}else{%>' '<%}%> +
					' value="N" />不脱敏 </label> ' +
					'<span class="inputRequired">&nbsp*</span></dd></dl>';
				var	 textddl2 = '<dl class="clearfix parameterDl"><dt>'+"生日"+':</dt><dd>'+
					'<input id="mathInput2" name="parameterName1" value="生日" style="display:none;"/>'+
					'<label><input id="mathSelect3" name="生日" type="radio" ' +
					<% if(tmp.get("生日")!=null && tmp.get("生日").equals("Y")){ %>'checked'<%}else{%>' '<%}%> +
					' value="Y" />脱敏</label> ' +
					'<input id="mathSelect3" name="生日" type="radio"' +
					<% if(tmp.get("生日")!=null && tmp.get("生日").equals("N")){ %>'checked'<%}else{%>' '<%}%> +
					' value="N" />不脱敏 </label> ' +
					'<span class="inputRequired">&nbsp*</span></dd></dl>';
				var	 textddl3 = '<dl class="clearfix parameterDl"><dt>'+"性别"+':</dt><dd>'+
					'<input id="mathInput3" name="parameterName1" value="性别" style="display:none;"/>'+
					'<label><input id="mathSelect4" name="性别" type="radio"' +
					<% if(tmp.get("性别")!=null && tmp.get("性别").equals("Y")){ %>'checked'<%}else{%>' '<%}%> +
					'  value="Y" />脱敏</label> ' +
					'<input id="mathSelect4" name="性别" type="radio" ' +
					<% if(tmp.get("性别")!=null && tmp.get("性别").equals("N")){ %>'checked'<%}else{%>' '<%}%> +
					' value="N" />不脱敏 </label> ' +
					'<span class="inputRequired">&nbsp*</span></dd></dl>';  		
				$(".paeameterBox").append(textddl0);
				$(".paeameterBox").append(textddl1);
				$(".paeameterBox").append(textddl2);
				$(".paeameterBox").append(textddl3);
				$('.mathValidate').validatebox({    
				    required: false      
				});
		}
		//$.messager.alert('执行到了固定唯一for 循环',srType);	
		for(var i= 0;i<dataArr.length;i++){
			var paramName = dataArr[i].parameterName;
			var paramType = dataArr[i].type;
			var paramDescription = dataArr[i].description;
			var v = dataArr[i].parameterValue;
			var v1 = dataArr[i].attribute1;
			
			if(srType == "mathID") {
				//$("#fixedSub").hide();
				//$('#replaceStrID2').textbox({ required: false });
				 //s$.messager.alert('textddl---mathID---',srType);
				var j=0;
				if(paramName=="区域") {
					j=0;
				}else if(paramName=="派出所") {
					j=1;
				}else if(paramName=="生日") {
					j=2;
				}else if(paramName=="性别") {
					j=3;
				} 
				/* var	 textddl = '<dl class="clearfix parameterDl"><dt>'+paramName+':</dt><dd>'+
					'<input id=\"mathInput'+j+'\"  name="parameterName" value="'+paramName+'" style="display:none;"/>'+
					'<select  id=\"mathSelect'+j+'\" name="parameterValue" class=" selected mathValidate  easyui-combobox checkedbox" type="text"  >'+
					'<option  id="1" value="Y" >脱敏</option>'+
					'<option  id="2" value="N" >不脱敏</option>'+
					'</select><span class="inputRequired">&nbsp*</span></dd></dl>'
			    		
				$(".paeameterBox").append(textddl);
				$('.mathValidate').validatebox({    
				    required: false      
				}); */
				if(v == "N" ) {
					$("#mathSelect"+j).find('option[value=N]').attr("selected",true);
				}else if(v == "Y") {
				   //$.messager.alert('执行option',i);
				   $("#mathSelect"+j).find('option[value=Y]').attr("selected",true);
				}
			}else {
				$("#fixedSub").show();
			   	//$.messager.alert('执行到了固定唯一',srType);		
			    if(paramName == "REPLACE_START") {
					REPLACE_START = v;
					$("#startInputID1").val(paramName);
				}else if(paramName == "REPLACE_LENGTH"){
					 REPLACE_LENGTH = v;
					$("#endInputID1").val(paramName);
					//$("input[id='enInputID']").setValue(v);		
				}else if(paramName == "REPLACE_STR") {
					 REPLACE_STR= v;
					 $("#replaceStrID1").val(paramName);
				}else if(paramName== "REPLACE_TYPE") {
					 REPLACE_TYPE=v;
					 $("#parameterType1").val(paramName);
				}
			}
			arr2.push(paramDescription);
		}
		if(srType== "char") {
			//$("#fixedSubNum").show();
		  $("#startInputID2").numberbox('setValue',REPLACE_START);
		  $("#endInputID2").numberbox('setValue',REPLACE_LENGTH);
		  $("#replaceStrID2").textbox('setValue',REPLACE_STR);
		  $("#parameterType2").val("3");
		  $('#replaceStrID2').textbox({ required: true }); 
		  if(REPLACE_LENGTH == 0) {
			  $("#fixedSubInputCustom").prop("checked",false);
			  $("#fixedSubInputAll").prop("checked",true);
			  $("#fixedSubNum").hide();
		  }else {
			  $("#fixedSubInputCustom").prop("checked",true);
			  $("#fixedSubInputAll").prop("checked",false);
			  $("#fixedSubNum").show();
		   }
		}	
		 $('.mathValidate').validatebox({    
				    required: false      
	    });
	}
	
	function setMessage(id){
		var index = id.substr(id.length-1,1);
		var str = arr[index];
		var newStr = insertEnter(str,20);
		$('.topMessage').tooltip(
			{position: 'right',    
			content: '<span style="color:#fff">'+newStr+'</span>', 
			onShow: function(){        
				$(this).tooltip('tip').css({            
					backgroundColor: '#666',            
					borderColor: '#666'        
					});    
				}
		});
	}

	function insertEnter(str,n){
		 var len = str.length;
		 var strTemp = '';
		 if(len > n){
		  strTemp = str.substring(0,n);
		  str = str.substring(n,len);
		  return strTemp+'<br />'+insertEnter(str,n);
		 }else{
		  return str;
		 }
	}
	/*查询*/
	function qq(value){
		var securityRuleName= value;
		var t=encodeURI(securityRuleName);//中文会导致乱码，可以在请求前，对这个值进行转化
		var URL='${pageContext.request.contextPath}/math/secretKey/getSecretKeyPage.do?securityRuleName='+t;
		//alert(URL)
        $('#dg').datagrid({ url:URL});
    } 
    
	/*生成随机密钥*/
	function secretkey(){
		$.ajax({
    			cache: true,
    			type: "POST",
    			url:"${pageContext.request.contextPath}/math/secretKey/createSecretKey.do",
    			async: false,
    			dataType:"text",
    			success: function(data) {
    				document.getElementById("secretId").value= data ;
    			}
       	});
	
	}

	/*保存密钥*/
	function saveSecretKey(){
		var secretKeys = document.getElementById("secretId").value;
		$.ajax({
           			cache: true,
           			type: "POST",
           			url:"${pageContext.request.contextPath}/math/secretKey/saveSecretKey.do?secretKeys="+secretKeys,
           			async: false,
           			dataType:"json",
           			success: function(data) {
           				if(data.success){ 
							$.messager.alert('提示信息',data.message, 'info');
					    }else{
					    	$.messager.alert('提示信息',data.message, 'error');
					    }
           			}
       	});
	}

	/*重置表单*/
    function clearForm(){
    	var row = $('#dg').datagrid('getSelected');
    	var srId = row.securityRuleId;
    	var type = row.type;
    	var name = row.securityRuleName;
    	
    	var url= "${pageContext.request.contextPath}/math/key_management/getParameterBySRId.do?securityRuleId="+srId;
    	if(type.toLowerCase() ==("mathID").toLowerCase()) {
			// 设置加载完成后回调  
            $('#myform').form({onLoadSuccess:loadsucc2});
     	    $('#myform').form('load',url);
		}else if(type=="char"&&name.indexOf("固定替换")>=0) {
		   // 设置加载完成后回调  
           $('#myform').form({onLoadSuccess:loadsucc2});
     	   $('#myform').form('load',url);
		}else {
			// 设置加载完成后回调  
           $('#myform').form({onLoadSuccess:loadsucc});
     	   $('#myform').form('load',url);
		}	
	}

    /*设置参数*/
	function submitForm(){
		var row = $('#dg').datagrid('getSelected');
		//	alert(1);
		//String[] parameterNames = request.getParameterValues("parameterName");
		//String[] parameterValues = request.getParameterValues("parameterValue");
		var i=0;
		
		var parameterName = [];
		var parameterValue = [];
		$("input[name='parameterName1']").each(
			
			
			function(){
				var name1 = $(this).val();
				//if(""==name1){
				//	break;
				//}
				var value1 = $("input[name='"+name1+"']:checked").val() ;
		//	alert(i+'name1=:'+name1+'|value1=:'+value1 );
			
			 parameterName[i] = name1;
		 parameterValue[i] = value1;
		//		alert('>>securityRuleId=:'+securityRuleId );

		//	_list["srpList["+i+"].securityRuleId"] = securityRuleId;
		//		_list["srpList["+i+"].parameterName"] = name1;
		//		_list["srpList["+i+"].parameterValue"] = value1  ;
		//		_list["srpList["+i+"].type"] = 1;
		//		_list["srpList["+i+"].description"] = name1;
			i++;
			
			if(i==4){
			//	alert(parameterName);
				document.getElementById("parameterName").value=parameterName;
				document.getElementById("parameterValue1").value=parameterValue;
				
				return false;
			}
			})
	//	return;
		
		//if($(".mathValidate").val() ==''){
		///	$.messager.alert('提示信息',"参数值不能为空!", 'warning');
		//	return false;
		//}
		if(checkFixNum()==false) {
			return false;
		}
		//var parameterName = [];  var parameterValue = [];
		
		$('#myform').form('submit', {    
	        url:'${pageContext.request.contextPath}/math/key_management/addSecurityParameter.do?',
	        onSubmit: function(param){
				param.securityRuleId = row.securityRuleId;
				var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}
				
				return isValid;	 
			},   
	        success:function(data){ 
				    
				var json = $.parseJSON(data);
                if(json.success){ 
                	   	$.messager.alert('提示信息', json.message, 'info');
                	   	
						$('#newDataBase').window('close');
						
						
					location.reload() ;
				}
				else{
				     $.messager.alert('提示信息', json.message, 'error');
				     $('#newDataBase').window('close');
				}  
	        }    
	    });
	}
    
    //姓名唯一仿真设置参数
	function addNameParameter(securityRuleId,type){
		$('#addParamsWin').window('open');
		$("#addParamsIf").attr("src","add_params.jsp?paramType=NAME&securityRuleId="+securityRuleId+"&type="+type);
	}
	
	//地址唯一仿真设置参数
	function addAddrParameter(securityRuleId,type){
		$('#addParamsWin').window('open');
		$("#addParamsIf").attr("src","add_params.jsp?paramType=ADDR&securityRuleId="+securityRuleId+"&type="+type);
	}
	
	function parameter(value, row, index) {  
		var param = row.paramList;
		var type = row.type;
		var name = row.securityRuleName;
		String.prototype.trim=function(){return this.replace(/(^\s*)|(\s*$)/g,"");}  //解决ie8下trim()不起作用
		name = name.trim();
		if(param != null && param != "") {
			if(type== "mathID"&&name.indexOf("证件")>=0) {
			 	//$.messager.alert('parameter-----执行了TYPE的值---:', type);
				return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="addParameter2(\''+row.securityRuleId+'\',\''+row.type+'\')" >设置参数</a>';  
			}else if(type=="char"&&name.indexOf("固定替换")>=0&&name.indexOf("固定替换新") == -1) {
			    return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="addParameter2(\''+row.securityRuleId+'\',\''+row.type+'\',\''+name+'\')" >设置参数</a>';
			}else if(type=="char"&&name.indexOf("固定替换新")>=0) {
			    return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="gdth(\''+row.securityRuleId+'\',\''+row.type+'\',\''+name+'\')" >设置参数</a>';
			}else if(type=="char"&&name=="字符替换") {
			    return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="addParameter3(\''+row.securityRuleId+'\',\''+row.type+'\')" >设置参数</a>';
			}else if(type=="mathName"&&name=="姓名唯一仿真") {
			    return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="addNameParameter(\''+row.securityRuleId+'\',\''+row.type+'\')" >设置参数</a>';
			}else if(type=="mathAddress"&&name=="地址唯一仿真") {
			    return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="addAddrParameter(\''+row.securityRuleId+'\',\''+row.type+'\')" >设置参数</a>';
			}else {
				return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="addParameter(\''+row.securityRuleId+'\')" >设置参数</a>';  
			}
		}else{
			if(type=="mathName"&&name=="姓名唯一仿真") {
			    return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="addNameParameter(\''+row.securityRuleId+'\',\''+row.type+'\')" >设置参数</a>';
			}else if(type=="mathAddress"&&name=="地址唯一仿真") {
			    return '<a href="javascript:void(0)" style="color:blue;text-decoration:underline" class="parameterBlack parameterLink" style="" onclick="addAddrParameter(\''+row.securityRuleId+'\',\''+row.type+'\')" >设置参数</a>';
			}else{
	       		return '<span style="color:black">设置参数</span>';
			}
		}
	}
	//历史密钥
	function historySecretKey(){
		$('#secretKeyHis').window({    
		    width:600,    
		    height:400,
		    title:'历史密钥',
		    inline:true,
		    constrain:true,
		    shadow:true,    
		    modal:true,
		    minimizable:false,
		    maximizable:false,
		    closable:true,
		    collapsible:false
		});	
		$('#secretKeyHis').show();
		$('#secretKeyHis').window('open');
		$('#secretKeyHis').window('center');	
		$('#secretKeyHisGrid').datagrid({    
	    	url:"${pageContext.request.contextPath}/math/secretKey/getSecretKeyHis.do",
	    	checkOnSelect: true,
	    	singleSelect:true,
	    	columns:[[
				{field:'secretKey',title:'密钥',width:'35%'},
				{field:'arithmeticKey',title:'ArithmeticKey',width:'35%'},
				{field:'createDate',title:'时间',width:'30%'}
	    	]]
    	});		
	}
</script>
</head>
<body class="easyui-layout">

	<div class="tmcpCenter" region="center">
		<div id="dg" title="密钥管理" style="height: 100%; width: 100%;"
			data-options="rownumbers:true,autoRowHeight:false,pagination:true,pageSize:10">
		</div>
		<div id="tb" style="padding:5px;height:auto">
			<div style="margin-bottom:5px">
				<span>密钥:</span> <input id="secretId" type="text"
					style="border:1px solid #dadada;width:300px!important" /> <a
					href="#" class="easyui-linkbutton" onclick="secretkey()">生成随机密钥</a>
				<a href="#" class="easyui-linkbutton" onclick="saveSecretKey()">确&nbsp;认</a>
				<a href="#" class="easyui-linkbutton" onclick="historySecretKey()">历史密钥</a>
			</div>
			<div class="searchBoxW">
				<input id="searchId" class="easyui-searchbox"
					data-options="searcher:qq">
			</div>
		</div>
	</div>
	<div id="newDataBase" style="visibility: hidden;">
		<div class="tmcpLayout dataBaseWidth">
			<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
				<div class="paeameterBox clearfix"></div>

				<div class="clearfix " id="fixedSub">
					<div class="userCheRadio">
						<label class="marginRight"
							onclick="$('.userDefinedNum').show();checkFix();"><input
							id="fixedSubInputCustom" class="userDefBtn" name="keyManCheck"
							type="radio" /> 自定义</label> <label
							onclick="$('.userDefinedNum').hide();checkFix();"> <input
							id="fixedSubInputAll" name="keyManCheck" type="radio" /> 全部 </label>
					</div>
					<div id=fixedSubNum class="userDefined userDefinedNum ">
						<span>第<input id="startInputID1" name="parameterName"
							style="display:none;" /><input id="startInputID2"
							name="parameterValue"
							class="mathValidate  easyui-numberbox easyui-validatebox clearInput"
							data-options="required:false,validType:'numcheck'" /><span
							class="inputRequired">*</span> 位</span> <span>至 </span> <span>第<input
							id="endInputID1" name="parameterName" style="display:none;" /><input
							id="endInputID2" name="parameterValue"
							class="mathValidate easyui-numberbox easyui-validatebox clearInput "
							data-options="required:false,validType:'numcheck'" /><span
							class="inputRequired">*</span> 位</span>
					</div>
					<div class="userDefined clearfix">
						<span>脱敏为:</span> <span><input id="replaceStrID1"
							name="parameterName" style="display:none;" /><input
							id="replaceStrID2" name="parameterValue"
							class=" mathValidate easyui-textbox clearInput" type="text"
							data-options="required:false,validType:'length[1,50]'">
							<span class="inputRequired">*</span> </span> <input id="parameterType1"
							name="parameterName" style="display:none;" /><input
							id="parameterType1" name="parameterValue" value="3"
							class="mathValidate easyui-validatebox clearInput " type="text"
							style="display:none;" />
					</div>

				</div>
<input name="parameterNamess" id="parameterName" type="hidden" value=""/>

<input name="parameterValuess" id="parameterValue1" type="hidden" value=""/>


			</form>
			<div class="submitButton">
				<button href="javascript:void(0)"
					class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
				<button id="addButtonQr" href="javascript:void(0)"
					class="easyui-linkbutton" onclick="submitForm()">确认</button>
			</div>
		</div>
	</div>

	<div id="addParamsWin" class="easyui-window"
		style="width:600px;height:300px;overflow-x:hidden;"
		data-options="title:'设置参数',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true">
		<iframe id="addParamsIf"
			style="width:600px;height:250px;overflow-x:hidden;overflow-y: hidden;"
			src=""></iframe>
	</div>

	<div class="tmcpCenter">
		<!-- 历史密钥 -->
		<div id="secretKeyHis" class="easyui-window" title="历史密钥"
			data-options="collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:true"
			style="width:200px;display:none;">
			<div id="secretKeyHisGrid" style="height: 100%; width: 100%;"
				data-options="
		   												rownumbers:true,
			                							singleSelect:true,
			               						 		autoRowHeight:false,
			                							pagination:true,
			                							pageSize:10,fitColumns:true"></div>
		</div>
	</div>
	<div id="newCharBase" style="visibility: hidden;">
		<div class="tmcpLayout dataBaseWidth">
			<form id="myformnew" method="post"
				enctype="application/x-www-form-urlencoded">
				<div class="clearfix1 " id="fixedSubnew">
					<div id=fixedSubNumnew class="userDefined  ">
						<span>第<input id="startInputID3name" name="parameterName"
							style="display:none;" /><input id="startInputID3"
							name="parameterValue"
							class="mathValidate  easyui-numberbox easyui-validatebox clearInput"
							data-options="required:false,validType:'numcheck'" /><span
							class="inputRequired">*</span> 位</span> <span>至 </span> <span>第<input
							id="endInputID3name" name="parameterName" style="display:none;" /><input
							id="endInputID3" name="parameterValue"
							class="mathValidate easyui-numberbox easyui-validatebox clearInput "
							data-options="required:false,validType:'numcheck'" /><span
							class="inputRequired">*</span> 位</span>
					</div>
				</div>

			</form>
			<div class="submitButton">
				<button href="javascript:void(0)"
					class="easyui-linkbutton linkbuttonFront" onclick="checkFixnew()">重置</button>
				<button id="addButtonQr" href="javascript:void(0)"
					class="easyui-linkbutton" onclick="submitFormnew()">确认</button>
			</div>
		</div>
	</div>
   <!-- 180913 qsf    ////////////////////////////////////////////////////    -->
	<div id="gdth" style="visibility: hidden;">
		<div class="tmcpLayout dataBaseWidth">
			<form id="myformgdth" method="post"
				enctype="application/x-www-form-urlencoded">
				<div class="paeameterBox clearfix"></div>
				<div class="clearfix " id="fixedSub">
					<div class="userCheRadio">
						<label class="marginRight"
							onclick="$('#fixedSubNum1').show();$('#fixedSubNum2').hide();checkFixgdth();"><input
							id="fixedSubInputCustom1" class="userDefBtn" name="keyManCheck"
							type="radio" /> 自定义1</label> 
						<label class="marginRight"
							onclick="$('#fixedSubNum2').show();$('#fixedSubNum1').hide();checkFixgdth();"><input
							id="fixedSubInputCustom2" class="userDefBtn" name="keyManCheck"
							type="radio" /> 自定义2</label> 
							<label
							onclick="$('#fixedSubNum1').hide();$('#fixedSubNum2').hide();checkFixgdth();"> <input
							id="fixedSubInputAllgdth" name="keyManCheck" type="radio" checked="checked"/> 全部 </label>
					</div>
					<div id=fixedSubNum1 class="userDefined userDefinedNum ">
						<span>第<input id="replaceAllStart"
							name="parameterValue1"
							class="mathValidate  easyui-numberbox easyui-validatebox clearInput"
							data-options="required:false,validType:'numcheck'" /><span
							class="inputRequired">*</span> 位</span> <span>至 </span> <span>第<input
							id="replaceAllEnd" name="parameterValue1"
							class="mathValidate easyui-numberbox easyui-validatebox clearInput "
							data-options="required:false,validType:'numcheck'" /><span
							class="inputRequired">*</span> 位</span>
					</div>
					<div id=fixedSubNum2 class="userDefined userDefinedNum ">
						<span>前<input id="replaceAllBefore"
							name="parameterValue2"
							class= " mathValidate  easyui-numberbox easyui-validatebox clearInput"
							data-options="required:false,validType:'gdth'" /><span
							class="inputRequired">*</span> 位</span> <span>&nbsp;&nbsp;&nbsp;&nbsp; </span> <span>后
							<input
							id="replaceAllAfter" name="parameterValue2"
							class=" mathValidate easyui-numberbox easyui-validatebox clearInput "
							data-options="required:false,validType:'gdth'" /><span
							class="inputRequired">*</span> 位</span>
					</div>
					<div id="allnums" class="userDefined clearfix">
						<span>脱敏为:</span> <span><input
							id="replaceAllStr" name="parameterValue3"
							class="mathValidate easyui-textbox clearInput" type="text"
							data-options="required:false,validType:'length[1,50]'">
							<span class="inputRequired">*</span> </span>
					</div>
				</div>
			</form>
			<div class="submitButton">
				<button href="javascript:void(0)"
					class="easyui-linkbutton linkbuttonFront" onclick="clearFormgdth()">重置</button>
				<button id="addButtonQr" href="javascript:void(0)"
					class="easyui-linkbutton" onclick="submitFormgdth()">确认</button>
			</div>
		</div>
	</div>
</body>
<script type="text/javascript">
function addParameter3(srId,type){
		  $('#myformnew').form('reset');
     	  var url= "${pageContext.request.contextPath}/math/key_management/getParameterBySRId.do?securityRuleId="+srId; 
          $('#myformnew').form({onLoadSuccess:loadsucc3});
      	  $('#myformnew').form('load',url);	
	}
		var RECHAR_START=0;
		var RECHAR_END=0;
		//var arr3 = new Array();
		function loadsucc3(data){
  		//arr3 = [];
		var dataArr = data.rows;
		if(dataArr.length==0){
			//$.messager.alert('提示信息',"未配置参数!", 'info');
			return;
		}
		$('#newCharBase').window({    
			    width:620,
			    height:350,    
			    title:'设置参数',
			    inline:true,
			    modal:true,
			    maximizable:false,
			    minimizable:false,
			    collapsible:false,
			    constrain:true
		});
		$("#newCharBase").css("visibility","visible");
		for(var i= 0;i<dataArr.length;i++){
			var paramName = dataArr[i].parameterName;
			var paramType = dataArr[i].type;
			var v = dataArr[i].parameterValue;
			//alert( paramName+"   "+v);
			var v1 = dataArr[i].attribute1;	
			    if(paramName == "RECHAR_START") {
					$("#startInputID3name").val("RECHAR_START");
					 $('#startInputID3').numberbox('setValue',v);
					 RECHAR_START=v;
				}else if(paramName == "RECHAR_END"){
					$("#endInputID3name").val("RECHAR_END");
					$('#endInputID3').numberbox('setValue',v);	
					RECHAR_END=v;
				}
			 $("#fixedSubNumnew").show();	
		}
	}
		function submitFormnew(){
		var row = $('#dg').datagrid('getSelected');
		if($("#startInputID3").val() ==''){
			$.messager.alert('提示信息',"参数值不能为空!", 'warning');
			return false;
		}
		if($("#endInputID3").val() ==''){
			$.messager.alert('提示信息',"参数值不能为空!", 'warning');
			return false;
		}
		
		if(checkFixNumnew() == false ) {
			return false;
		}
		$('#myformnew').form('submit', {    
	        url:'${pageContext.request.contextPath}/math/key_management/addSecurityParameter.do?',
	        onSubmit: function(param){
				param.securityRuleId = row.securityRuleId;
				var isValid = $(this).form('validate');
				if (!isValid){
					$.messager.progress('close');
				}				
				return isValid;	 
			},   
	        success:function(data){ 
				    
				var json = $.parseJSON(data);
                if(json.success){ 
                	   	$.messager.alert('提示信息', json.message, 'info');
                	   	
						$('#newCharBase').window('close');
				}
				else{
				     $.messager.alert('提示信息', json.message, 'error');
				     $('#newCharBase').window('close');
				}  
	        }    
	    });
	}
		function checkFixNumnew() {
		  	 	 var snum = $('#startInputID3').numberbox('getValue');
		  	     var dnum = $('#endInputID3').numberbox('getValue');
                 var boo=dnum-snum;     
                 var info="自定义开始最小值为1结束值大于开始值!"+"\r\n全部开始值结束值均为0!";           
                if(snum<0){
                	 $.messager.alert('提示信息',info, 'warning'); 
		  	   	     return false;
                }                
		  	   if( snum < 1 ){
		  	   		if((boo+"")!="0"){	
		  	      		$.messager.alert('提示信息',info, 'warning'); 
		  	   	    	return false;
                  }
		  	   }else{
		  	       if((boo+"")=="0"){	
		  	      		$.messager.alert('提示信息',info, 'warning'); 
		  	   	   		return false;
                  }
		  	   }
		  	     if( boo < 0 ) {
		  	   	       // reValue();
		  	   	        $.messager.alert('提示信息',info, 'warning'); 
		  	   	        return false;
		  	      }
		       return true;
	   }
   	function checkFixnew() {
	  	   $("#fixedSubNumnew").show();
	  	   $('#startInputID3').numberbox({min:0,max:20,precision:0});
	  	   $('#endInputID3').numberbox({min:0,max:100,precision:0});
	  	   $('#startInputID3').numberbox('setValue',0);
           $('#endInputID3').numberbox('setValue',0);
  	 }
   	function reValue() {
	  	   $('#startInputID3').numberbox('setValue',RECHAR_START);
           $('#endInputID3').numberbox('setValue',RECHAR_END);
  	 }
//////////////////////180913 qsf ////////////////////////////////////////////////////////////////////////////////////////
//    REPLACE_AFTER    后n位
//    REPLACE_BEFOR    前n位
//    REPLACE_LENGTH   截止位
//    REPLACE_START    起始位
//    REPLACE_STR      替换内容
//    REPLACE_TYPE     类型
var gdthId="";
var gdthtype="";
var gdthname="";
  	 	function gdth(srId,type,name){
  	 	//alert(name);
      	//  name=encodeURI(encodeURI(name));      	 
  	 	  gdthId=srId;
  	 	  gdthtype=type;
  	 	  gdthname=name;
      	  var nameurl="${pageContext.request.contextPath}/math/key_management/getPrameterValue.do?securityRuleId="+srId+"&type="+type+"&securityRuleName="+name;      	 
      	  $.post(nameurl,function(data){
		   	 if(data.success){
		      	     $('#gdth').window({    
					    width:620,
					    height:350,    
					    title:'设置参数',
					    inline:true,
					    modal:true,
					    maximizable:false,
					    minimizable:false,
					    collapsible:false,
					    constrain:true
				});
				$("#gdth").css("visibility","visible");
				$("#fixedSubNum1").hide();
				$("#fixedSubNum2").hide();
				$("#fixedSubInputAllgdth").prop("checked",true);//必须
				//var obj=data.message;
               // alert(obj.REPLACE_AFTER);
			    $("#replaceAllStr").textbox("setValue",data.message.REPLACE_STR);
				// $.messager.alert('提示', "成功!", 'info');
			  }else{
			     $.messager.alert('提示', "失败!", 'error');		  
			  }
      	  },"json");
	}
   function checkFixgdth() {
	   var nameurl="${pageContext.request.contextPath}/math/key_management/getPrameterValue.do?securityRuleId="+gdthId+"&type="+gdthtype+"&securityRuleName="+gdthname;
	   if($('#fixedSubInputCustom1').prop('checked')){
      	  $.post(nameurl,function(data){
      	     if(data.success){
      	     	 $("#replaceAllStart").numberbox('setValue',data.message.REPLACE_START);
      	         $("#replaceAllEnd").numberbox('setValue',data.message.REPLACE_LENGTH);
      	         $("#replaceAllStr").textbox("setValue",data.message.REPLACE_STR);
      	     	 $("#replaceAllStart").numberbox({min:0,max:20,precision:0});
      	         $("#replaceAllEnd").numberbox({min:0,max:100,precision:0});
      	     	// $.messager.alert('提示', "成功!", 'info');
      	     }else{
      	     	 $.messager.alert('提示', "失败!", 'error');	
      	     }
      	  },"json");
       }else if($('#fixedSubInputCustom2').prop('checked')){
      	  $.post(nameurl,function(data){
      	     if(data.success){
      	     	 $("#replaceAllBefore").numberbox('setValue',data.message.REPLACE_BEFOR);
      	         $("#replaceAllAfter").numberbox('setValue',data.message.REPLACE_AFTER);
      	         $("#replaceAllStr").textbox("setValue",data.message.REPLACE_STR);
      	     	 $("#replaceAllBefore").numberbox({min:0,max:20,precision:0});
      	         $("#replaceAllAfter").numberbox({min:0,max:20,precision:0});
      	     	// $.messager.alert('提示', "成功!", 'info');
      	     }else{
      	     	 $.messager.alert('提示', "失败!", 'error');	
      	     }
      	  },"json");
       }else {
      	  $.post(nameurl,function(data){
      	     if(data.success){
      	         $("#replaceAllStr").textbox("setValue",data.message.REPLACE_STR);
      	     	// $.messager.alert('提示', "成功!", 'info');
      	     }else{
      	     	 $.messager.alert('提示', "失败!", 'error');	
      	     }
      	  },"json");
       }
   }
      function clearFormgdth(){
       var nameurl="${pageContext.request.contextPath}/math/key_management/getPrameterValue.do?securityRuleId="+gdthId+"&type="+gdthtype+"&securityRuleName="+gdthname;
    	$.post(nameurl,function(data){
      	    if(data.success){
      	        $('#gdth').window({    
					    width:620,
					    height:350,    
					    title:'设置参数',
					    inline:true,
					    modal:true,
					    maximizable:false,
					    minimizable:false,
					    collapsible:false,
					    constrain:true
				}); 
				$("#gdth").css("visibility","visible");
				$("#fixedSubNum1").hide();
				$("#fixedSubNum2").hide();
				$("#fixedSubInputAllgdth").prop("checked",true);
			    $("#replaceAllStr").textbox("setValue",data.message.REPLACE_STR);
      	     }else{
      	     	 $.messager.alert('提示', "失败!", 'error');	
      	     }
      	  },"json");
	}
	function submitFormgdth(){
      var start=$.trim($("#replaceAllStart").val());
      var end=$.trim($("#replaceAllEnd").val());
      var before=$.trim($("#replaceAllBefore").val());
      var after=$.trim($("#replaceAllAfter").val());
      var str=$.trim($("#replaceAllStr").val());
      if(str.length == 0){
          $.messager.alert('提示', "替换不能为空!", 'warning');
          return;
      }
 //     alert("submit");
//        var nameurl="${pageContext.request.contextPath}/math/key_management/getPrameterValue.do?securityRuleId="+gdthId+"&type="+gdthtype+"&securityRuleName="+gdthname;
//        var nameurl="${pageContext.request.contextPath}/math/key_management/updateGDTHPrameterValue.do?securityRuleId="+gdthId+"&type="+gdthtype+"&securityRuleName="+gdthname;
        var nameurl="${pageContext.request.contextPath}/math/key_management/updateGDTHPrameterValue.do";
       if($('#fixedSubInputCustom1').prop('checked')){
          //  alert(1+start+end+str);
           if(!test(start)){
              $.messager.alert('提示', "必须数值!", 'warning');
              return;
           }
           if(!test(end)){
              $.messager.alert('提示', "必须数值!", 'warning');
              return;
           }
           if(!compare()){
           return;}
          // alert(nameurl);
           // nameurl+="&param=STARTEND"+"&str="+start+"g,g"+end+"g,g"+str;
           $.post(nameurl,{
           		securityRuleId:gdthId,
           		type:gdthtype,
           		securityRuleName:gdthname,
         //  		param:"STARTEND",
           		str:start+"&g&"+end+"&g&0&g&0&g&"+str
           },function(data){
      	     if(data.success){
      	     	reload();
      	        $.messager.alert('提示', "成功!", 'info');
      	     }else{
      	     	 $.messager.alert('提示', "失败!", 'error');	
      	     }
      	  },"json");
           
        }else if($('#fixedSubInputCustom2').prop('checked')){
         //  alert(2+before+after+str);
          //  nameurl+="&param=BEFOREAFTER"+"&str="+before+"g,g"+after+"g,g"+str;
             if(!test(before)){
              $.messager.alert('提示', "必须数值!", 'warning');
              return;
            }
             if(!test(after)){
              $.messager.alert('提示', "必须数值!", 'warning');
              return;
            }
           if(!compare2()){
           return;}
           $.post(nameurl,{
           		securityRuleId:gdthId,
           		type:gdthtype,
           		securityRuleName:gdthname,
       //    		param:"BEFOREAFTER",
           		str:"0&g&0&g&"+before+"&g&"+after+"&g&"+str
           },function(data){
      	     if(data.success){
      	       	 reload();
      	     	 $.messager.alert('提示', "成功!", 'info');
      	     }else{
      	     	 $.messager.alert('提示', "失败!", 'error');	
      	     }
      	  },"json");
        }else{
           // alert(3+str);
           // nameurl+="&param=REPLACE_STR"+"&str="+str;
           $.post(nameurl,{
           		securityRuleId:gdthId,
           		type:gdthtype,
           		securityRuleName:gdthname,
        //   		param:"REPLACE_STR",
           		str:"0&g&0&g&0&g&0&g&"+str
           },function(data){
      	     if(data.success){
				 reload();
      	     	 $.messager.alert('提示', "成功!", 'info');
      	     }else{
      	     	 $.messager.alert('提示', "失败!", 'error');	
      	     }
      	  },"json");
        }
	}
	function reload(){
	        gdthId="";
			gdthtype="";
			gdthname="";
      	    $("#fixedSubNum1").hide();
			$("#fixedSubNum2").hide();
			$("#fixedSubInputAllgdth").prop("checked",true);
      	    $('#gdth').window('close');
	}
	function test(value){
		 var reg = /^\d+$/g;
         return reg.test(value);
	}
	function compare(){
	   	  	 var snum = $('#replaceAllStart').numberbox('getValue');
	  	     var dnum = $('#replaceAllEnd').numberbox('getValue');	  	     
	  	     if(parseInt(dnum) <= parseInt(snum)) {
	  	   	    $.messager.alert('提示信息',"结束值必须大于开始值!", 'warning'); 
	  	   	    return false;
	  	      }
	  	     if(parseInt(snum) == 0) {
	  	   	    $.messager.alert('提示信息',"参数不能为0!", 'warning'); 
	  	   	    return false;
	  	      }
	  	      return true;
	}
	function compare2(){
	   	  	 var snum = $('#replaceAllBefore').numberbox('getValue');
	  	     var dnum = $('#replaceAllAfter').numberbox('getValue');	  	     
	  	     if(parseInt(dnum) >= 20 || parseInt(snum) >= 20) {
	  	   	    $.messager.alert('提示信息',"整数必须[0,20)!", 'warning'); 
	  	   	    return false;
	  	      }
	  	     if(parseInt(dnum) == 0 || parseInt(snum) == 0) {
	  	   	    $.messager.alert('提示信息',"同时为0!", 'warning'); 
	  	   	    return false;
	  	      }
	  	      return true;
	}
	///////////////////////////////////////////////////////////////////////////////////////////
</script>
</html>