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
		<title>脱敏任务分类统计</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
	</head>
	<body class="easyui-layout">
		<form action="<%=path%>/reports/exports/exportsPdf.do" id="exportForm" method="post">
			<input type="hidden" name="barImg" id="barImg" />
			<input type="hidden" name="pieImg" id="pieImg" />
			<input type="hidden" name="type" id="type" />
		</form>	
		<form id="myform" method="post" enctype="application/x-www-form-urlencoded">
			 <div id="dd" style="position:fixed;z-index:999;right:20px;">
		    	 <span class="toolSpan"><label for="startDate">开始时间</label><input id="startDate" name="startDate" type="text" class="easyui-datebox"/></span>
			 	 <span class="toolSpan"><label for="endDate">结束时间</label><input id="endDate" name="endDate" type="text" class="easyui-datebox" /></span>
			 	 <span class="toolSpan"><label>&nbsp;</label><a id="search" class="easyui-linkbutton" data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a></span>
			</div>
		</form>
 <script type="text/javascript">
 		
	
		$(function(){
			$('#tdg').treegrid({
    	    	url:'<%=path%>/reports/desens/getTableTaskDetailByUserId.do?'+(new Date().getTime()),
    	    	idField:'ID',
    	        treeField:'TASK_NAME',
    	        columns:[[{title:'表任务',colspan:7}],[
    	    		{title:'任务类型',field:'TASK_TYPE',width:'10%'},
    	    		{field:'TABLE_OWNER',title:'表所有者',width:'10%'},
    	    		{field:'TABLE_NAME',title:'表名',width:'15%'},
    	    		{field:'STATUS',title:'状态',width:'10%'},
    	    		{field:'START_DATE',title:'开始时间',width:'15%'},
    	    		{field:'END_DATE',title:'结束时间',width:'15%'},
    	    		{field:'CONSUMING',title:'耗时',width:'10%',formatter:function(value,row,index){return timeformation(value)}}
    	        ]],
    	        onLoadSuccess:function(rows,data){
    	        	$.each(data, function (i, val) { $('#tdg').treegrid('collapseAll', data[i].id)});
    	        	$('#tdg').treegrid('expand', data.rows[0].ID);
    	        }
    		});
			$("#search").click(function(){
            	var date="";
	            $.post('<%=path%>/reports/tasks/getTaskChooseDate.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),{name:'mikel'},function(data){
	               if(data.success){}else{$.messager.alert('提示', data.message , 'warm'); date="error";} },'json');
				if(date=="error"){date=""; return;}
				$.ajaxSettings.async = false;
				loadData();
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
	                 $.post('<%=path%>/reports/desens/getSuccessAndFailureDesensTable.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function (data) {
	                 	if(data.status){
							option.xAxis[0].data = data.lenged;
							option.series[0].data = data.successCnt;
							option.series[1].data = data.errorCnt;
						}
	                 },'json').error(function (msg) {console.log(msg);});
	                 $.post('<%=path%>/reports/desens/getDesensTableProp.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function (data) {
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
		});
		function loadData(){
				$.post('<%=path%>/reports/desens/getTableTaskDetailByUserId.do?'+$('#myform').serialize()+'&'+(new Date().getTime()),function(data){
					 $("#tdg").removeData("treegrid");
					$('#tdg').treegrid({
		    	    	idField:'ID',
		    	        treeField:'TASK_NAME',
		    	        columns:[[{title:'表任务',colspan:7}],[
		    	    		{title:'任务类型',field:'TASK_TYPE',width:'10%'},
		    	    		{field:'TABLE_OWNER',title:'表所有者',width:'10%'},
		    	    		{field:'TABLE_NAME',title:'表名',width:'15%'},
		    	    		{field:'STATUS',title:'状态',width:'10%'},
		    	    		{field:'START_DATE',title:'开始时间',width:'15%'},
		    	    		{field:'END_DATE',title:'结束时间',width:'15%'},
		    	    		{field:'CONSUMING',title:'耗时',width:'10%',formatter:function(value,row,index){return timeformation(value)}}
		    	        ]],
		    	        onLoadSuccess:function(rows,data){
		    	        	$.each(data, function (i, val) { $('#tdg').treegrid('collapseAll', data[i].id)});
		    	        	$('#tdg').treegrid('expand', data.rows[0].ID);
		    	        }
		    		});
		    		$('#tdg').treegrid('loadData',data);
				},'json');
			};
</script>		
		
		<div data-options="region:'center',title:'表脱敏详细统计'"
			style="padding: 5px; background: #eee;">
			<a href="javascript:void(0)" class="easyui-linkbutton" onclick="exportExcel()">导出</a>
			<div id="loginProp" style="height:300px;width:48%;float:left;"></div>
			<div id="loginCnt" style="height:300px;width:48%;float:right;"></div>
			<div style="clear:both;margin-bottom:20px;"></div>
			<table id="tdg" title="表任务执行详细情况" class="easyui-treegrid" style="height:350px"
				data-options="rownumbers: true,showFooter: true">
				<thead frozen="true">
					<tr>
						<th field="TASK_NAME" width="15%" frozen="true">任务名称</th>
					</tr>
				</thead>
				<thead>
				</thead>
			</table>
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
    	var myChart=null,myChart1=null;
    	function exportExcel(){
    		var barImg = myChart1.getDataURL();
    		var pieImg = myChart.getDataURL();
    		
    		$("#type").val('desensDetail');
    		$("#barImg").val(barImg);
    		$("#pieImg").val(pieImg);
    		
    		$("#exportForm").submit();
    	}
    	
    	var option = {
   			title : {
   		    	text: '任务详细脱敏量统计',
      		    subtext: ' ',
   		        x:'center'
   		    },
   		 	tooltip : {
		        trigger: 'item',
		        formatter: "{a} <br/>{b} : {c}次"
		    },
		    color:['#8EA8C3', '#406E8E', '#23395B', '#A78FB9', '#A1A7A3', 'B39DA3'],
   		    legend: {
   		        data:['成功','失败'],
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
   		            data : ['无数据']
   		        }
   		    ],
   		    yAxis : [
   		        {
   		            type : 'value'
   		        }
   		    ],
   		    series : [
   		        {
		            name:'成功',
		            type:'bar',
		            data:[0]
		        },
		        {
		            name:'失败',
		            type:'bar',
		            data:[0]
		        }
   		    ]
   		};
    	var option1 = {
		    title : {
		    	text: '表任务脱敏占比',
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
		    color:['#8EA8C3', '#406E8E', '#23395B', '#A78FB9', '#A1A7A3', 'B39DA3'],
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
	            url: "<%=path%>/reports/desens/getSuccessAndFailureDesensTable.do",
	            data: null,
	            async: false,
	            dataType: "json",
	            success: function (data) {
					if(data.status){
						option.xAxis[0].data = data.lenged;
						option.series[0].data = data.successCnt;
						option.series[1].data = data.errorCnt;
					}
	            },
	            error: function (msg) {
	                console.log(msg);
	            }
	        });
		    $.ajax({
	            type: "POST",
	            url: "<%=path%>/reports/desens/getDesensTableProp.do",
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