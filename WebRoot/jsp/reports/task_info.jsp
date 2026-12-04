<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
//User user = (User) session.getAttribute(Constants.USER_INFO);
String userId = "1";
%>
<!DOCTYPE html>
<html>
	<head>
		<base href="<%=basePath%>">
		<title>用户管理</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">

	</head>
	<body>
		<table style="width:98%;height:auto;border-collapse:separate;border-spacing:20px 20px; background:#f1f8ff" class="reportTabGroup">
			<tr>
				<td colspan="2">
					<form action="<%=path%>/reports/exports/exportsPdf.do" id="exportForm" method="post">
						<input type="hidden" name="barImg" id="barImg" />
						<input type="hidden" name="pieImg" id="pieImg" />
						<input type="hidden" name="type" id="type" />
					</form>	
					<form id="myform" method="post" enctype="application/x-www-form-urlencoded">
						 <div id="dd">
					    	 <input id="startDate" name="startDate" type="text" class="easyui-datebox" data-options="prompt:'开始时间'"/>
					    	 ~
						 	 <input id="endDate" name="endDate" type="text" class="easyui-datebox" data-options="prompt:'结束时间'"/>
						 	 <span class="toolSpan"><label>&nbsp;</label><a id="search" class="easyui-linkbutton" >查&nbsp;&nbsp;询</a></span>
						</div>
					</form>
				</td>
			</tr>
			<tr>
				<td class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>任务执行占比</h4>
					<div id="loginProp" style="height:300px;width:92%;float:left"></div>
					<a href="javascript:void(0)" class="easyui-linkbutton" onclick="exportExcel()">导出</a>
				</td>
				<td class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>月度任务总量统计</h4>
					<div id="loginCnt" style="height:300px;width:98%;"></div>
				</td>
			</tr>
			<tr>
				<td colspan="2" class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>任务执行详细情况</h4>
					<table class="easyui-datagrid" style="height:auto;"
			data-options="rownumbers:true,checkOnSelect: true,singleSelect:true,autoRowHeight:false,scrollbarSize:0" id="dg">
						<thead>
							<tr>
								<th data-options="field:'itemid',width:80">序号</th>
								<th data-options="field:'productid',width:250">任务类型</th>
								<th data-options="field:'listprice',width:100">执行次数</th>
								<th data-options="field:'unitcost',width:100">总任务数</th>
								<th data-options="field:'attr1'">占比</th>
							</tr>
						</thead>
					</table>
				</td>
			</tr>
		</table>
		<script src="<%=path%>/jsframe/echarts/echarts.js" type="text/javascript"></script>
			<script src="<%=path%>/jsframe/echarts/common.js" type="text/javascript"></script>
			<script type="text/javascript">
				$(window).resize(function() {
					window.location.reload();
				});
			</script>
	    <script type="text/javascript">
	    	$.ajaxSettings.async = false;
	    	var xData = null,yData = null;
	    	var myChart = null,myChart1=null;
	    	function exportExcel(){
	    		var barImg = myChart1.getDataURL();
	    		var pieImg = myChart.getDataURL();
	    		
	    		$("#type").val('taskInfo');
	    		$("#barImg").val(barImg);
	    		$("#pieImg").val(pieImg);
	    		
	    		$("#exportForm").submit();
	    	}
	    	$(document).ready(function(){
	    		$('#dg').datagrid({    
	    	    	url:'<%=path%>/reports/tasks/getTaskExecDetail.do?'+(new Date().getTime()), 
	    	    	columns:[[
						{field:'username',title:'用户',width:'16%'},
	    				{field:'name',title:'任务类型',width:'24%'},
	    				{field:'value',title:'执行次数',width:'20%'},
	    				{field:'total',title:'总任务数',width:'20%'},
	    				{field:'prop',title:'占比',width:'20%'}
	    	    	]]
	    		});
	    		
			    
	    	});
	    	var option = {
	    		color:['#FFB7A8','#D0C5FA','#68EDD2','#A1E0EF','#FFE85A','#C2C8D5','#90D1F4','#B9E5FF','#FFB674','#BDEFDB','#5AD8A6','#BDD2FD','#80E0E2','#FFC47A','#FCBBCF','#9BE048'],
	   			title : {
	   		    	text: '月度任务总量统计',
	      		    subtext: ' ',
	   		        x:'center'
	   		    },
	   		 	tooltip : {
			        trigger: 'item',
			        formatter: "{a} <br/>{b}月: {c}次"
			    },
	   		    legend: {
	   		        data:['脱敏任务','扫描任务'],
	   		        x : 'center',
	   		        y : 'bottom',
	   		    },
				grid: { // 控制图的大小，调整下面这些值就可以，
					x: 40,
					x2: 100,
					y2: 100,// y2可以控制 X轴跟Zoom控件之间的间隔，避免以为倾斜后造成 label重叠到zoom上
				},
	   		    toolbox: {
	   		        show : true,
	   		        orient: 'vertical',
	   		        x: 'right',
	   		        y: 'top',
	   		        feature : {
	   		            saveAsImage : {show: true}
	   		        }
	   		    },
	   		    calculable : false,
	   		    xAxis : [
	   		        {
		   		        axisLabel:{
							interval:0,
							rotate:45,
							margin:2
		                },
	   		        	name : '月份',
	   		            type : 'category',
	   		            data : []
	   		        }
	   		    ],
	   		    yAxis : [
	   		        {
	   		        	name : '数量',
	   		            type : 'value'
	   		        }
	   		    ],
	   		    series : [
	   		        {
	   		            name:'脱敏任务',
	   		            type:'bar',
	   		            data:[]
	   		        },
	   		        {
	   		            name:'扫描任务',
	   		            type:'bar',
	   		            data:[]
	   		            
	   		        }
	   		    ]
	   		};
	    	var option1 = {
	    		color:['#FFB7A8','#D0C5FA','#68EDD2','#A1E0EF','#FFE85A','#C2C8D5','#90D1F4','#B9E5FF','#FFB674','#BDEFDB','#5AD8A6','#BDD2FD','#80E0E2','#FFC47A','#FCBBCF','#9BE048'],
			    title : {
			    	text: '任务执行占比',
	   		        subtext: ' ',
			        x:'center'
			    },
			    tooltip : {
			        trigger: 'item',
			        formatter: "{a} <br/>{b} : {c} ({d}%)"
			    },
			    legend: {
			        x : 'center',
			        y : 'bottom',
			        data:['无数据']
			    },
			    toolbox: {
			        show : true,
			        feature : {
			            saveAsImage : {show: true}
			        }
			    },
			    calculable : false,
			    series : [
			        {
			            type:'pie',
			            radius : '55%',
			            center: ['50%', '50%'],
			            itemStyle : {
			                normal : {
			                    label : {
			                        show : true
			                    },
			                    labelLine : {
			                        show : true
			                    }
			                },
			                emphasis : {
			                    label : {
			                        show : false
			                    },
			                    labelLine : {
			                        show : false
			                    }
			                }
			            },
			            data:[0]
			        }
			    ]
	        };
	     	// 使用
	        require(
	            [
	                'echarts',
	                'echarts/chart/bar', // 使用柱状图就加载bar模块，按需加载
	                'echarts/chart/pie' // 使用柱状图就加载bar模块，按需加载
	            ],
	            function (ec) {
	                // 基于准备好的dom，初始化echarts图表
	                myChart = ec.init(document.getElementById('loginCnt')); 
	                myChart1 = ec.init(document.getElementById('loginProp')); 
	                $.ajax({
		            type: "POST",
		            url: "<%=path%>/reports/tasks/getMonthlyTasks.do",
		            data: null,
		            async: false,
		            dataType: "json",
		            success: function (data) {
						if(data.status){
							option.xAxis[0].data = data.dates;
							option.series[0].data = data.taskCnt;
							option.series[1].data = data.scanCnt;
						}
		            },
		            error: function (msg) {
		                console.log(msg);
		            }
		        });

			    $.ajax({
		            type: "POST",
		            url: '<%=path%>/reports/tasks/getTaskExecProportion.do',
		            data: null,
		            async: false,
		            dataType: "json",
		            success: function (data) {
						if(data.status){
							option1.series[0].data = data.data;
							option1.legend.data = data.lenged;
						}
		            },
		            error: function (msg) {
		               console.log(msg);
		            }
		        });
	                // 为echarts对象加载数据 
	                myChart.setOption(option); 
	                myChart1.setOption(option1); 
	            }
	        );
	    </script>
	    <script type="text/javascript">
			$("#search").click(function(){
	             var date="";
	            $.post('<%=path%>/reports/tasks/getTaskChooseDate.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function(data){
	               if(data.success){}else{$.messager.alert('提示', data.message , 'warm'); date="error";} },'json');
				if(date=="error"){date=""; return;}
				$.ajaxSettings.async = false;
				 $('#dg').datagrid({    
	    	    	url:'<%=path%>/reports/tasks/getTaskExecDetail.do?'+$('#myform').serialize()+'&'+(new Date().getTime()), 
	    	    	columns:[[
						{field:'username',title:'用户',width:'10%'},
	    				{field:'name',title:'任务类型',width:'20%'},
	    				{field:'value',title:'执行次数',width:'20%'},
	    				{field:'total',title:'总任务数',width:'20%'},
	    				{field:'prop',title:'占比',width:'20%'}
	    	    	]]
	    		}); 
	        require(
	            [
	                'echarts',
	                'echarts/chart/bar', // 使用柱状图就加载bar模块，按需加载
	                'echarts/chart/pie' // 使用柱状图就加载bar模块，按需加载
	            ],
	            function (ec) {
	                // 基于准备好的dom，初始化echarts图表
	                myChart = ec.init(document.getElementById('loginCnt')); 
	                myChart1 = ec.init(document.getElementById('loginProp')); 
	                $.ajaxSettings.async = false;
			        $.post('<%=path%>/reports/tasks/getMonthlyTasks.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function(data){if(data.status){
							option.xAxis[0].data = data.dates;
							option.series[0].data = data.taskCnt;
							option.series[1].data = data.scanCnt;
						}},'json').error(function(msg){ console.log(msg);});
		      	    $.post('<%=path%>/reports/tasks/getTaskExecProportion.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function (data) {
						if(data.status){
							option1.series[0].data = data.data;
							option1.legend.data = data.lenged;
						}
		            },'json').error(function (msg) {console.log(msg);});
	               // alert(option1.legend.data)
	                // 为echarts对象加载数据
	                myChart.setOption(option); 
	                myChart1.setOption(option1); 
	            }
	        );
	      });	
		</script>
	</body>
</html>