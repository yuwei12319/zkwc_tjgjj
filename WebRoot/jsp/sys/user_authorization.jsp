<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<!DOCTYPE html>
<html>
<head>
	<meta charset="UTF-8">
	<meta http-equiv="Content-Type" content="text/html;charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/jsframe/easyui/themes/add/easyui.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/jsframe/easyui/themes/add/icon.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/jsframe/easyui/themes/add/demo.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/easyui/themes/add/jquery.min.js"></script>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/easyui/themes/add/jquery.easyui.min.js"></script>
 
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/easyui/themes/add/easyui-lang-zh_CN.js"></script>

		
</head>
<body>
		<!-- 用户授权 -->
		<div id="userAuth" class="easyui-window" title="用户授权" data-options="fit:true,modal:true,collapsible: false, minimizable: false, maximizable: false, resizable: false,closed:false" >
			<form  method="POST" name="myform">
				<div class="tmcpLayout" style="width:488px;margin:0 auto;">    
				    <dl class="clearfix">
				    	<dt>用户:</dt>
				    	<dd>${userLogin}</dd>
				    	<!-- userId,String userLogin -->
				    </dl>
				    <dl class="clearfix">
				    	<dt class="marginTop">源：</dt>
				    	<dd>		    		
								<table border="0">
									<tr><th>未授权的源</th><th></th><th>已授权的源</th></tr>
									<tr>
										<td>
								
											<select id="unauthorizedsourceName" class="choseSelect" multiple size="5" name="list1" ondblclick="moveOption(document.myform.list1, document.myform.list2,'city1')">
												
											</select>
										</td>
										<td>
											<input class="removeBtnLeft" type="button" value=" " onclick="moveOption(document.myform.list1, document.myform.list2,'city1')" name="B1"><br>
											<input class="removeBtnRight" type="button" value="" onclick="moveOption(document.myform.list2, document.myform.list1,'city1')" name="B2">
										</td>
										<td>
											<select id="authorizedSourceName" class="choseSelect" multiple size="5" name="list2" ondblclick="moveOption(document.myform.list2, document.myform.list1,'city1')">
												
											</select>
											<input type="hidden" name="city1" id="city1" value=""> 
										</td>
									</tr>
								</table>
				    	</dd>
				    </dl>
				     <dl class="clearfix">
				    	<dt class="marginTop">目标：</dt>
				    	<dd>		    		
								<table border="0">
									<tr><th>未授权的目标</th><th></th><th>已授权的目标</th></tr>
									<tr>
										<td>
											<select id="unauthorizedTargetName" class="choseSelect" multiple size="5" name="list3" ondblclick="moveOption(document.myform.list3, document.myform.list4,'city2')">
											</select>
										</td>
										<td>
											<input class="removeBtnLeft" type="button" value=" " onclick="moveOption(document.myform.list3, document.myform.list4,'city2')" name="B1"><br>
											<input class="removeBtnRight" type="button" value="" onclick="moveOption(document.myform.list4, document.myform.list3,'city2')" name="B2">
										</td>
										<td>
											<select id="authorizedTargetName" class="choseSelect" multiple size="5" name="list4" ondblclick="moveOption(document.myform.list4, document.myform.list3,'city2')">
												
											</select>
											<input type="hidden" name="city2" id="city2" value=""> 
										</td>
									</tr>
								</table>
				    	</dd>
				    </dl>
				    <dl class="clearfix">
				    	<dt>描述:</dt>
				    	<dd><textarea name="message" style="width:293px;"></textarea></dd>
				    </dl>
				    <div class="submitButton">
						<button href="javascript:void(0)" class="easyui-linkbutton linkbuttonFront" onclick="clearForm()">重置</button>
						<button href="javascript:void(0)"  onclick="javascript:submitForm1()">确认</button>
					</div>
				</div>
			</form>
	</div>
		<script type="text/javascript">
	  
		$(function(){
			//获得未授权到当前用户下的源数据库名称
			 setTimeout(function(){
				 $.ajax({
	               type: "get",
				   url:'${pageContext.request.contextPath}/sys/users/getUnauthorizedSourceName.do?',  
	               data: {type:"SOURCE",userId:"${userId}"},
	               dataType:"html",
	               success: function(datasource){
						var d1=[];
						if(datasource!="[]"){
							d1=eval('(' + datasource + ')');
						}
						var html="";
						for(var i=0;i<d1.length;i++){
							html+=  '<option value="'+d1[i].code+'">'+d1[i].value+'</option>' ;
							
						}
						$("#unauthorizedsourceName").append(html);
	                  }
	            });},1000)
				////获得未授权到当前用户下的目标数据库名称
				setTimeout(function(){
					$.ajax({
		               	type: "get",
						url:'${pageContext.request.contextPath}/sys/users/getUnauthorizedSourceName.do',  
		               	data: {type:"TARGET",userId:"${userId}"},
		               	dataType:"html",
		               	success: function(datasource){
							var d2=[];
							if(datasource!="[]"){
							d2=eval('(' + datasource + ')');
							}
							var html="";
							for(var i=0;i<d2.length;i++){
								html+=  '<option value="'+d2[i].code+'">'+d2[i].value+'</option>' ;
								
							}
							$("#unauthorizedTargetName").append(html);
				          }
		            });},2000)
				//获得以授权的源库
				setTimeout(function(){
					$.ajax({
		               type: "get",
					   url:'${pageContext.request.contextPath}/sys/users/getSourceName.do',  
		               data: {type:"SOURCE",userId:"${userId}"},
		               dataType:"html",
		               success: function(datasource){
						   var d3=[];
							if(datasource.length>0){
							d3=eval('(' + datasource + ')');
							}
							var html="";
							for(var i=0;i<d3.length;i++){
								html+=  '<option value="'+d3[i].code+'">'+d3[i].value+'</option>' ;
								
							}
							$("#authorizedSourceName").append(html);
				       }
		           });},3000)
				//获得已授权的目标库
				setTimeout(function(){
					$.ajax({
		               	type: "get",
						url:'${pageContext.request.contextPath}/sys/users/getSourceName.do',  
		               	data: {type:"TARGET",userId:"${userId}"},
		               	dataType:"html",
		               	success: function(datasource){
							var d4=[];
							if(datasource.length>0){
							d4=eval('(' + datasource + ')');
							}
							var html="";
							for(var i=0;i<d4.length;i++){
								html+=  '<option value="'+d4[i].code+'">'+d4[i].value+'</option>' ;
								
							}
							$("#authorizedTargetName").append(html);
					    }
		          });},4000)
	});
	function moveOption(e1,e2,name){ 
		try{ 
			for(var i=0;i<e1.options.length;i++){ 
				if(e1.options[i].selected){ 
					var e = e1.options[i]; 
					e2.options.add(new Option(e.text, e.value)); 
					e1.remove(i); 
					ii=i-1 
				} 
			} 
			$("input[name='"+name+"']").val(getvalue(document.myform.list2)); 
		} 
		catch(e){} 
	} 
	function getvalue(geto){ 
		var allvalue = ""; 
		for(var i=0;i<geto.options.length;i++){ 
			allvalue +=geto.options[i].value + ","; 
		} 
		return allvalue; 
	} 
	function changepos(obj,index){ 
		if(index==-1){ 
			if (obj.selectedIndex>0){ 
				obj.options(obj.selectedIndex).swapNode(obj.options(obj.selectedIndex-1)) 
			} 
		} 
		else if(index==1){ 
			if (obj.selectedIndex<obj.options.length-1){ 
				obj.options(obj.selectedIndex).swapNode(obj.options(obj.selectedIndex+1)) 
			} 
		} 
	} 
	function submitForm1(){
		
		alert(getvalue(document.myform.list4));
		alert(getvalue(document.myform.list2));
		alert('${userId}');
		document.myform.action='${pageContext.request.contextPath}/sys/sourceUser/insertSelective.do?list4='+getvalue(document.myform.list4)+'&list2='+getvalue(document.myform.list2)+'&userId=${userId}&userLogin=${userLogin}';
		
		document.myform.submit();
	}
	</script>	
</body>
</html>