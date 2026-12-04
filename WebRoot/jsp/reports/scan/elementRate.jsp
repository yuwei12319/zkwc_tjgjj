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
		<title>敏感信息占比</title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
	</head>
	<body class="easyui-layout">

	   <script type="text/javascript" src="<%=path%>/jsframe/incubator-echarts-4.2.1/baidu/echarts.min.js"></script>
       <script type="text/javascript" src="<%=path%>/jsframe/incubator-echarts-4.2.1/baidu/echarts-gl.min.js"></script>
       <script type="text/javascript" src="<%=path%>/jsframe/incubator-echarts-4.2.1/baidu/ecStat.min.js"></script>
       <script type="text/javascript" src="<%=path%>/jsframe/incubator-echarts-4.2.1/baidu/dataTool.min.js"></script>
       <script type="text/javascript" src="<%=path%>/jsframe/incubator-echarts-4.2.1/baidu/china.js"></script>
       <script type="text/javascript" src="<%=path%>/jsframe/incubator-echarts-4.2.1/baidu/world.js"></script>
       <script type="text/javascript" src="<%=path%>/jsframe/incubator-echarts-4.2.1/baidu/simplex.js"></script>
		<div id="container" style="height: 260%;width: 120%" ></div>

		 <script type="text/javascript">
			var dom = document.getElementById("container");
			var myChart = echarts.init(dom);
			var app = {};
			option = null;
			app.title = '环形图';

			var colums;
			var json1={};
			var jsonStr='';
	//------------------敏感信息占比-------start-----------------------
				/*表格数据的显示*/
			//		{field:'count5',title:'敏感信息',width:'20%'},
			//       	{field:'count6',title:'占比',width:'20%'}
		$.ajax({
			    cache: true,
				type: "GET",
				url:'${pageContext.request.contextPath}/task/scan/elementRateList2.do',
				async: false,
				dataType:"json",
				success: function(data) {
					json1 = data;
				//	alert(JSON.stringify(data));
					//alert(JSON.stringify(json1));
					colums = new Array(data.length);
					datas = new  Array();
					for(var i = 0; i < data.length; i++){
						colums[i] =data[i].name;
					}
				}
			});

			//----------------敏感信息占比----------end--------------------------

option = {
    color:['#f86e52','#68EDD2','#a1fa58','#49bc37','#08a5fb','#FFE85A','#D0C5FA','#C2C8D5','#a82f43','#32576d','#f89943','#25d0e9','#fab4c1','#949d11','#9e6481','#11a9ba','#32f9b4','#07817d','#FCBBCF','#9BE048','#7ff871','#32f9b4',],
    tooltip: {
        trigger: 'item',
        formatter: "{a} <br/>{b}: {c} ({d}%)"
    },
    legend: {
    	itemWidth:9,
    	itemHeight:9,
    	itemGap:10,
    	icon:'circle',
        orient: 'vertical',
        x: 'left',
        top:10,
        textStyle:{fontSize:12,color:'#555'},
      //  data:['姓名','身份证','手机号','地址','邮箱']
    	data:colums
    },
    series: [
        {
            name:'',
            type:'pie',
            radius: ['100%', '60%'],
            avoidLabelOverlap: false,
            label: {
                normal: {
                    show: false,
                    position: 'center'
                },
                emphasis: {
                    show: true,
                    textStyle: {
                        fontSize: '15',
                        fontWeight: 'bold'
                    }
                }
            },
            labelLine: {
                normal: {
                    show: true
                }
            },
            //data: [ {value:335, name:'姓名'},{value:310, name:'身份证'},{value:234, name:'手机号'},{value:135, name:'地址'},{value:1548, name:'邮箱'}]
            data:json1
        }
    ]
};
;
if (option && typeof option === "object") {
    myChart.setOption(option, true);
}

       </script>

	</body>
</html>
