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
					<h4 class='taskLinkTitle'>用户月度操作统计</h4>
					<div id="loginProp" style="height:300px;width:92%;float:left"></div>
					<a href="javascript:void(0)" class="easyui-linkbutton" onclick="exportWay()">导出</a>
				</td>
				<td class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>用户登录次数占比图</h4>
					<div id="loginCnt" style="height:300px;width:98%;"></div>
				</td>
			</tr>
			<tr>
				<td colspan="2" class="scanTaskInfoTd">
					<h4 class='taskLinkTitle'>任务执行详细情况</h4>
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
    	    	url:'<%=path%>/reports/users/getTaskDetailByUserId.do?'+$('#myform').serialize()+'&'+(new Date().getTime()), 
    	    	columns:[[
    				{field:'USER_LOGIN',title:'用户',width:'10%'},
    				{field:'TASK_NAME',title:'任务名称',width:'20%'},
    				{field:'TASK_TYPE',title:'任务类型',width:'10%'},
    				{field:'START_DATE',title:'开始时间',width:'20%'},
    				{field:'END_DATE',title:'结束时间',width:'20%'},
    				{field:'CONSUMING',title:'耗时',width:'10%',formatter:function(value,row,index){return timeformation(value)}},
    				{field:'STATUS',title:'状态',width:'10%'}
    	    	]]
    		});
    	     var tt=(new Date().getMonth()+1)+'月份';
   		     var mm=$("#startDate").val();
		  if(mm.indexOf("-")!=-1){
		     tt= new Date($("#startDate").val()).getMonth()+1+'月份';
		   }	
    		option = {
   			title : {
   		    	text: '用户月度操作统计',
      		    subtext: ' ',
   		        x:'center'
   		    },
   		 	tooltip : {
		        trigger: 'item',
		        formatter: "{a} <br/>{b}日 : {c}次"
		    },
   		    legend: {
   		        data:['脱敏任务','扫描任务'],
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
   		        	name : tt,
   		            type : 'category',
   		            data : ['周一','周二','周三','周四','周五','周六','周日']
   		        }
   		    ],
   		    yAxis : [
   		        {
   		        	name : '次数',
   		            type : 'value'
   		        }
   		    ],
   		    series : [
   		        {
   		            name:'脱敏任务',
   		            type:'bar',
   		            data:[0]
   		        },
   		        {
   		            name:'扫描任务',
   		            type:'bar',
   		            data:[0]
   		            
   		        }
   		    ]
   		};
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
                 $.post('<%=path%>/reports/users/getUserOperation.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function (data) {
                 	if(data.status){
						option.xAxis[0].data = data.dates;
						option.series[0].data = data.taskCnt;
						option.series[1].data = data.scanCnt;
					}
                 },'json').error(function (msg) {console.log(msg);});
                 $.post('<%=path%>/reports/users/getloginProportion.do'+$('#myform').serialize()+'&'+(new Date().getTime()),function (data) {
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
    	var mybarcharts = null,mypiecharts = null,xData = null,yData = null;
    	function exportWay(){
    		$("#exportWay1").attr("checked",true);
    		$('#chooseWayDiv').window('open');
    	}
    	function exportExcel(){
    		var barImg = mybarcharts.getDataURL();
    		var pieImg = mypiecharts.getDataURL();
      		var options = $("#dg").datagrid('getPager').data("pagination").options;
    		var page = options.pageNumber;//当前页数 
    		$("#page").val(page);
    		var executeWay = $("input[name=exportWay]:checked").val();
    		if(executeWay=='All'){
    			$("#rows").val(10000000);
    		}
    		$("#type").val('userInfo');
    		$("#barImg").val(barImg);
    		$("#pieImg").val(pieImg);
    		
    		$("#exportForm").submit();
    		$('#chooseWayDiv').window('close');
    	}
    	$(document).ready(function(){
    		$('#dg').datagrid({    
    	    	url:'<%=path%>/reports/users/getTaskDetailByUserId.do?'+(new Date().getTime()), 
    	    	columns:[[
    				{field:'USER_LOGIN',title:'用户',width:'10%'},
    				{field:'TASK_NAME',title:'任务名称',width:'20%'},
    				{field:'TASK_TYPE',title:'任务类型',width:'10%'},
    				{field:'START_DATE',title:'开始时间',width:'20%'},
    				{field:'END_DATE',title:'结束时间',width:'20%'},
    				{field:'CONSUMING',title:'耗时',width:'10%',formatter:function(value,row,index){return timeformation(value)}},
    				{field:'STATUS',title:'状态',width:'10%'}
    	    	]]
    		});
		   
    	});
  
   		     
    	var option = {
    		color:['#FFB7A8','#D0C5FA','#68EDD2','#A1E0EF','#FFE85A','#C2C8D5','#90D1F4','#B9E5FF','#FFB674','#BDEFDB','#5AD8A6','#BDD2FD','#80E0E2','#FFC47A','#FCBBCF','#9BE048'],
   			title : {
   		    	text: '用户月度操作统计',
      		    subtext: ' ',
   		        x:'center'
   		    },
   		 	tooltip : {
		        trigger: 'item',
		        formatter: "{a} <br/>{b}日 : {c}次"
		    },
   		    legend: {
   		        data:['脱敏任务','扫描任务'],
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
   		        	name : (new Date().getMonth()+1)+'月份',
   		            type : 'category',
   		            data : ['周一','周二','周三','周四','周五','周六','周日']
   		        }
   		    ],
   		    yAxis : [
   		        {
   		        	name : '次数',
   		            type : 'value'
   		        }
   		    ],
   		    series : [
   		        {
   		            name:'脱敏任务',
   		            type:'bar',
   		            data:[0]
   		        },
   		        {
   		            name:'扫描任务',
   		            type:'bar',
   		            data:[0]
   		            
   		        }
   		    ]
   		};
    	var option1 = {
		    title : {
		    	text: '用户登录次数占比图',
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
		        data:['总数','登录数']
		    },
		    toolbox: {
		        show : true,
		        feature : {
		            saveAsImage : {show: true}
		        }
		    },
		    calculable : false,
		    color:['#FFB7A8','#D0C5FA','#68EDD2','#A1E0EF','#FFE85A','#C2C8D5','#90D1F4','#B9E5FF','#FFB674','#BDEFDB','#5AD8A6','#BDD2FD','#80E0E2','#FFC47A','#FCBBCF','#9BE048'],
		    series : [
		        {
		            name:'用户登录次数',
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
                mybarcharts = ec.init(document.getElementById('loginCnt')); 
                mypiecharts = ec.init(document.getElementById('loginProp')); 
                 $.ajax({
	            type: "POST",
	            url: "<%=path%>/reports/users/getUserOperation.do?"+(new Date().getTime()),
	            data: null,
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
	            url: "<%=path%>/reports/users/getloginProportion.do?"+(new Date().getTime()),
	            data: null,
	            dataType: "json",
	            success: function (data) {
					if(data.status){
						option1.series[0].data = data.data;
						option1.legend.data = data.lenged;
					}
	            },
	            error: function (msg) {
	            	alert(msg);
	            }
	        });
                // 为echarts对象加载数据 
                mybarcharts.setOption(option); 
                mypiecharts.setOption(option1); 
            }
        );
     	
        //秒转时间
    	function timeformation(value){
    		if(0==value)
    			return '0秒';
    		if(value == null || value == "undefined" || value==''){
    			return ''
    		}
    		var theTime = parseInt(value);// 秒
    		var theTime1 = 0;// 分
    		var theTime2 = 0;// 小时
    			if(theTime > 60) {
    				theTime1 = parseInt(theTime/60);
    				theTime = parseInt(theTime%60);
    				if(theTime1 > 60) {
    	            	theTime2 = parseInt(theTime1/60);
    	            	theTime1 = parseInt(theTime1%60);
    	            }
        		}
            var result = ""+parseInt(theTime)+"秒";
            if(theTime1 > 0) {
            	result = ""+parseInt(theTime1)+"分"+result;
            }
            if(theTime2 > 0) {
            	result = ""+parseInt(theTime2)+"小时"+result;
            }
        	return result;
    	}
    </script>
	</body>
</html>