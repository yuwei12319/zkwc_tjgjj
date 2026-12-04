<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
		<base href="<%=basePath%>">
		<title>使用情况报告</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8,ie=9,ie='edge'" />
		<%@include file="/jsframe/baseEasyui.jsp"%>	
		<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	</head>
<body class="easyui-layout">
	<div class="tmcpCenter" region="center" >	
		<div id="tabs" class="easyui-tabs"  border="false" style="width:100%;height:100%;">
			<div  style="width:100%;height:100%"  title="cup和内存使用率" >
			 	 <iframe id="echartPic1" width="100%" height="100%" frameborder="0" src="jsp/public/usage_rate.jsp"  ></iframe> 
			</div>
			<div  style="width:110%;height:100%"  title="磁盘读写速率" >
			  <iframe id="echartPic2" width="100%" height="100%" frameborder="0" src="" ></iframe>
			</div>
			<div  style="width:110%;height:100%"  title="网络吞吐量" >
			  <iframe id="echartPic3" width="100%" height="100%" frameborder="0" src="" ></iframe>
			</div>
		</div>
		<script>
			$('#tabs').tabs({
                  border:false,
                  fit:true,
                  onSelect:function(title,index){
                        var url = null;
                      if(index == 0){
                        $("#echartPic1").attr("src","./jsp/public/usage_rate.jsp")
                         document.getElementById('echartPic2').contentWindow.stopIntv();
                         document.getElementById('echartPic3').contentWindow.stopIntv();
                      }
                      else if(index==1){
                    	 $("#echartPic2").attr("src","./jsp/public/disk_rate.jsp") 
                    	  document.getElementById('echartPic1').contentWindow.stopIntv();
                         document.getElementById('echartPic3').contentWindow.stopIntv();
                      }
                      else if(index==2){
                    	 $("#echartPic3").attr("src","./jsp/public/network_throughput.jsp") 
                    	  document.getElementById('echartPic2').contentWindow.stopIntv();
                         document.getElementById('echartPic1').contentWindow.stopIntv();
                      }
                     // var activeTab = $('#tab').tabs('getTab',index);
                    //  activeTab.panel('refresh',url);
                  }

            });
		</script>
	</div>
</body>
</html>