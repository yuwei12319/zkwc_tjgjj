<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>cpu和内存使用率</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/jquery.ocupload-1.1.2.js"></script>
	<script src="${pageContext.request.contextPath}/jsframe/echarts/echarts.min.js" type="text/javascript"></script>
</head>
<body>
		<table id="taskItemBar" style="width:98%;height:auto;border-collapse:separate;border-spacing:20px 20px; background:#f1f8ff">
			<tr>
				<td class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>CPU使用率(%)</h4>
					<div id="mainWest" style="height:300px;width:100%;"></div>
				</td>
				<td class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>内存使用率(%)</h4>
					<div id="mainEast" style="height:300px;width:100%;"></div>
				</td>
			</tr>
			<tr>
				<td><div id="data1"></div></td>
			</tr>
		</table>

		<script type="text/javascript">
        // 基于准备好的dom，初始化echarts实例
        var myChartWest = echarts.init(document.getElementById('mainWest'));
        var myChartEast = echarts.init(document.getElementById('mainEast'));

        // 指定图表的配置项和数据
		var intv1;
		var intv2;	
		var	option = {
		    xAxis: {
		        type: 'category',
		        data: []
		    },
		    yAxis: {
		        type: 'value'
		    },
		    series: [{
		        data: [0,0,0,0],
		        type: 'line'
		    }]
		};
			var option1 = {
			    xAxis: {
		        type: 'category',
		        data: []
		    },
		    yAxis: {
		        type: 'value'
		    },
		    series: [{
		        data: [0,0,0,0],
		        type: 'line'
		    }]
			};
			intv1 = setInterval(function () {
			 $.ajax({
		        type : "POST",
		        url : "${pageContext.request.contextPath}/system/performance/memory.do",
		        data : null,
		        dataType : 'json',
		        success : function(result) {
		            myChartEast.setOption({
			        series: [{
			            data: result
			        }]
			    });
		            
		        }
		    });
			    
			}, 2000);
			intv2 = setInterval(function () {
			   $.ajax({
		        type : "POST",
		        url : "${pageContext.request.contextPath}/system/performance/cpu.do",
		        data : null,
		        dataType : 'json',
		        success : function(result) {
		            myChartWest.setOption({
			        series: [{
			            data: result
			        }]
			    });
		           // var jsonStr = JSON.stringify(result);
		           // alert(jsonStr);
		        }
		    });
			}, 2000);

        // 使用刚指定的配置项和数据显示图表。
        myChartWest.setOption(option);
        myChartEast.setOption(option1);
        
        
        function stopIntv(){
        	window.clearInterval(intv1);
        	window.clearInterval(intv2);
        }
    </script>
	</body>
</html>