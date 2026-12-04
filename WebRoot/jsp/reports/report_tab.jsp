<%@ page language="java" contentType="text/html; charset=utf-8" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>
<!DOCTYPE html>
<html>
<head>
		<base href="<%=basePath%>">
		<title>综合报告</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8,ie=9,ie='edge'" />
		<%@include file="/jsframe/baseEasyui.jsp"%>	
		<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	</head>
<body class="easyui-layout">
	<div class="tmcpCenter" region="center" >	
		<div id="tabs" class="easyui-tabs"  border="false" style="width:100%;height:100%" >
			<div  style="width:100%;height:100%"  title="任务执行详情" >
			 	 <iframe id="echartPic1" width="100%" height="100%" frameborder="0" src="jsp/reports/task_info.jsp"  ></iframe> 
			</div>
			<div  style="width:110%;height:100%"  title="任务详细脱敏数量" >
			  <iframe id="echartPic2" width="100%" height="100%" frameborder="0" src="" ></iframe>
			</div>
			<div  style="width:100%;height:100%"  title="模板算法使用统计" >
			  <iframe id="echartPic3" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>
			<!-- <div  style="width:100%;height:100%"  title="脱敏任务分类统计" >
			 <iframe id="echartPic4" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div> -->
			<div  style="width:100%;height:100%"  title="用户详情操作" >
			  <iframe id="echartPic5" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>
			
			<%--<div  style="width:100%;height:100%"  title="详细报表展现" >
			  <iframe id="echartPic6" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>	
			<div  style="width:100%;height:100%"  title="汇总报表展现" >
			  <iframe id="echartPic7" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>	
			--%>
			
			<div  style="width:100%;height:100%"  title="脱敏详情展现" >
			  <iframe id="echartPic8" width="100%" height="100%" frameborder="0" src="" ></iframe> 
			</div>					
		</div>
		<script>
			$('#tabs').tabs({
                  border:false,
                  fit:true,
                  onSelect:function(title,index){
                        var url = null;
                      //  alert(index);
                      if(index == 0){
                        $("#echartPic1").attr("src","./jsp/reports/task_info.jsp")
                      }
                      else if(index==1){
                    	 $("#echartPic2").attr("src","./jsp/reports/task_detail.jsp") 
                      }
                       else if(index==2){
                    	 $("#echartPic3").attr("src","./jsp/reports/method_detail.jsp") 
                      }
                       else if(index==3){
                    	   $("#echartPic5").attr("src","./jsp/reports/user_info.jsp") 
                    	// $("#echartPic4").attr("src","./jsp/reports/desens_detail.jsp") 
                      }
                       else if(index==4){
                    	   $("#echartPic8").attr("src","./jsp/reports/task_list_detail.jsp")
                    	// $("#echartPic5").attr("src","./jsp/reports/user_info.jsp") 
                      }
                       else if(index==5){
                    	   $("#echartPic8").attr("src","./jsp/reports/task_list_detail.jsp")
                      //	 $("#echartPic6").attr("src","./jsp/reports/zx_dese_detail.jsp") 
                       }
                        else if(index==6){
                      //   $("#echartPic7").attr("src","./jsp/reports/zx_collect_detail.jsp") 
                        }
                         else if(index==7){
                        	
                      //   $("#echartPic8").attr("src","./jsp/reports/task_list_detail.jsp") 
                        }
                     // var activeTab = $('#tab').tabs('getTab',index);
                    //  activeTab.panel('refresh',url);
                  }

            });
		</script>
	</div>
</body>
</html>