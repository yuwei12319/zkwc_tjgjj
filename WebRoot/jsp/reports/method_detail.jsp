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
		<title>算法模版统计</title>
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
						<input type="hidden" name="page" id="page" />
						<input type="hidden" name="rows" id="rows" />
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
					<h4 class='taskLinkTitle'>模版使用情况统计TOP10</h4>
					<div id="loginProp" style="height:300px;width:92%;float:left"></div>
					<a href="javascript:void(0)" class="easyui-linkbutton" onclick="exportWay()">导出</a>
				</td>
				<td class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>使用情况统计TOP10</h4>
					<div id="loginCnt" style="height:300px;width:98%;"></div>
				</td>
			</tr>
			<tr>
				<td colspan="2" class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>算法使用详细情况</h4>
					<table class="easyui-datagrid" style="height:auto;"
			data-options="rownumbers:true,checkOnSelect: true,singleSelect:true,autoRowHeight:false,pagination:true,pageSize:10,scrollbarSize:0" id="dg">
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
 	<script type="text/javascript">
		$("#search").click(function(){
             var date="";
            $.post('<%=path%>/reports/tasks/getTaskChooseDate.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function(data){
               if(data.success){}else{$.messager.alert('提示', data.message , 'warm'); date="error";} },'json');
			if(date=="error"){date=""; return;}
			$.ajaxSettings.async = false;
					$('#dg').datagrid({
    	    	url:'<%=path%>/reports/method/getMethodUsedStatistics.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),
    	        columns:[[
    				{field:'NAME',title:'任务名称',width:'10%'},
    				{field:'db_name',title:'数据库',width:'20%'},
    				{field:'db_user',title:'所属用户',width:'10%'},
    				{field:'tbl_name',title:'表名',width:'20%'},
    				{field:'col_name',title:'列名',width:'20%'},
    				{field:'meth_name',title:'算法名',width:'10%'}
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
                 $.post('<%=path%>/reports/method/getMethodStatistics.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function (data) {
                 	if(data.status){
						option.xAxis[0].data = data.lenged;
						option.series[0].data = data.count;
					}
                 },'json').error(function (msg) {console.log(msg);});
                 $.post('<%=path%>/reports/method/getTemplateProportion.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function (data) {
                 	if(data.status){
						option1.series[0].data = data.data;
						option1.legend.data = data.lenged;
					}
                 },'json').error(function (msg) {console.log(msg);});		    
                // 为echarts对象加载数据 
                myChart.setOption(option); 
                myChart1.setOption(option1); 
            }
        );
              
      });	


</script>

		<!-- 导出方式 -->
		<div id="chooseWayDiv" style="width:500px;height:200px;" class="easyui-window" data-options="title:'导出方式', minimizable: false,
			collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true">
			    <div style="margin-top:20px;">
			    	<table border="0px" id="">
						<tr>
							<td class="keytd"><input type="radio" checked="checked" name="exportWay" id="exportWay1" value="currPage">
											<label for="yes">当前页</label>
							</td>
							<td class="valtd"><input type="radio"  name="exportWay" id="exportWay2" value="All">
											<label for="yes">全部</label>
							</td>
						</tr>
					</table>
			    </div>	
			   <div class="submitButton clearfix">
					<button href="javascript:void(0)" style="margin-right:50px;margin-top:20px;float:right;" class="easyui-linkbutton" onclick="exportExcel()">确认</button>
				</div>				    
		</div>			
		<script src="<%=path%>/jsframe/echarts/echarts.js"></script>
		<script src="<%=path%>/jsframe/echarts/common.js"></script>
		<script type="text/javascript">
			$(window).resize(function() {
				window.location.reload();
			});
		</script>
   		<script type="text/javascript">
    	$.ajaxSettings.async = false;
    	var xData = null,yData = null;
    	var myChart = null,myChart1 = null;
    	function exportWay(){
    		$("#exportWay1").attr("checked",true);
    		$('#chooseWayDiv').window('open');
    	}
    	function exportExcel(){
    		var barImg = myChart1.getDataURL();
    		var pieImg = myChart.getDataURL();
    		
    		$("#type").val('methodDetail');
      		var options = $("#dg").datagrid('getPager').data("pagination").options;
    		var page = options.pageNumber;//当前页数 
    		$("#page").val(page);
    		var executeWay = $("input[name=exportWay]:checked").val();
    		if(executeWay=='All'){
    			$("#rows").val(10000000);
    		}
    		//$("#type").val('userInfo');
    		$("#barImg").val(barImg);
    		$("#pieImg").val(pieImg);
    		
    		$("#exportForm").submit();
    		$('#chooseWayDiv').window('close');
    	}
    	$(document).ready(function(){
    		$('#dg').datagrid({
    	    	url:'<%=path%>/reports/method/getMethodUsedStatistics.do?'+(new Date().getTime()),
    	        columns:[[
    				{field:'NAME',title:'任务名称',width:'10%'},
    				{field:'db_name',title:'数据库',width:'20%'},
    				{field:'db_user',title:'所属用户',width:'10%'},
    				{field:'tbl_name',title:'表名',width:'20%'},
    				{field:'col_name',title:'列名',width:'20%'},
    				{field:'meth_name',title:'算法名',width:'10%'}
    	    	]]
    		});
    		
    		
		    
    	});
    	var option = {
    		color:['#FFB7A8','#D0C5FA','#68EDD2','#A1E0EF','#FFE85A','#C2C8D5','#90D1F4','#B9E5FF','#FFB674','#BDEFDB','#5AD8A6','#BDD2FD','#80E0E2','#FFC47A','#FCBBCF','#9BE048'],
   			title : {
   		    	text: '算法使用情况统计TOP10',
      		    subtext: ' ',
   		        x:'center'
   		    },
   		 	tooltip : {
		        trigger: 'item',
		        formatter: "{b}{a} : {c}次"
		    },
   		    legend: {
   		        data:['算法'],
   		        x : 'center',
   		        y : 'bottom',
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
   		            type : 'category',
	   		        axisLabel:{
						interval:0,
						rotate:45,
						margin:2,
						textStyle:{
						    color:"#000000"
						}
	                },
   		            data : ['无数据']
   		        }
   		    ],
			grid: { // 控制图的大小，调整下面这些值就可以，
				x: 40,
				x2: 100,
				y2: 100,// y2可以控制 X轴跟Zoom控件之间的间隔，避免以为倾斜后造成 label重叠到zoom上
			},
   		    yAxis : [
   		        {
   		            type : 'value'
   		        }
   		    ],
   		    series : [
   		        {
		            name:'算法',
		            type:'bar',
		            data:[0]
		        }
   		    ]
   		};
    	var option1 = {
    		color:['#FFB7A8','#D0C5FA','#68EDD2','#A1E0EF','#FFE85A','#C2C8D5','#90D1F4','#B9E5FF','#FFB674','#BDEFDB','#5AD8A6','#BDD2FD','#80E0E2','#FFC47A','#FCBBCF','#9BE048'],
		    title : {
		    	text: '模版使用情况统计TOP10',
   		        subtext: ' ',
		        x:'center'
		    },
		    tooltip : {
		        trigger: 'item',
		        formatter: "{b} : {c} ({d}%)"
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
		            data:[
		               0
		            ]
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
	            url: "<%=path%>/reports/method/getMethodStatistics.do",
	            data: null,
	            async: false,
	            dataType: "json",
	            success: function (data) {
					if(data.status){
						option.xAxis[0].data = data.lenged;
						option.series[0].data = data.count;
					}
	            },
	            error: function (msg) {
	                console.log(msg);
	            }
	        });
		    $.ajax({
	            type: "POST",
	            url: "<%=path%>/reports/method/getTemplateProportion.do",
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
	</body>
</html>