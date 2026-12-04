<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%
  String taskId=request.getParameter("taskId");
  String tableId=request.getParameter("tableId");
%>
<html>
	<head>
		<title></title>
		<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
		<meta http-equiv="x-ua-compatible" content="ie=8" />
		<%@include file="/jsframe/baseEasyui.jsp"%>
		<link rel="stylesheet" type="text/css"href="${pageContext.request.contextPath }/themes/mystyle.css">
		<link rel="stylesheet" type="text/css"	href="${pageContext.request.contextPath }/themes/icon.css">
		<%@include file="/jsp/public/dictUtil.jsp"%>
		<script type="text/javascript">
	
	var taskId = "<%=taskId%>";
    var tableId = "<%=tableId%>";
    
    function fDisplay(value){
			return "<pre style='line-height:normal'>"+value+"</pre>";
		}
	$(function(){	
            $.ajax({
                url: '${pageContext.request.contextPath}/task/scan/tableContrastSample.do?tableId='+tableId+'&taskId='+ taskId,
                type: "post",
                dataType: "json",
                success: function (data) {
                     var columns=new Array();  
            $.each(data.title, function(i, v){  
                var column={};  
                column["title"]=v.title;  
                column["field"]=v.field;  
                column["formatter"]=fDisplay;
                column["width"]="auto";
                column["halign"]="center";
                 if(v.field!="源/目标表"){
	                column["sortable"]="true";
	                }
                columns.push(column); 
            }); 
                    $("#sampledg").datagrid({
                        singleSelect:false,
                        remoteSort:true, 
                        loadMsg: '正在加载中，请稍等... ',
                        onSortColumn:alertColumn,
                    //	checkOnSelect : false,		
						pagination : false,//分页
                  	    nowrap : false, //分行显示
                        fitColumns :true,
                        columns: [columns],
                      //  'toolbar':"#sampledg",
                    //columns: [data.title]  //动态取标题
                       //bind数据成功设置列宽度
                    //bind数据成功设置列宽度
             rowStyler: function(index,row){
                    if ((index % 2)==0){
                       // return 'background-color:#0000C6;color:#fff;font-weight:bold;';
                       // return 'background-color:#FFFFFF;color:#000000';
                    }
                else{
                     // return 'background-color:#009100;color:#fff;font-weight:bold;';
                        return 'background-color:#FFD2D2;color:#000000;';
                } 
                } ,      
            onLoadSuccess: function (data) {
                //datagrid头部 table 的第一个tr 的td们，即columns的集合
                var headerTds = $(".datagrid-header-inner table tr:first-child").children();
                //datagrid主体 table 的第一个tr 的td们，即第一个数据行
                var bodyTds = $(".datagrid-body table tr:first-child").children();
                var totalWidth = 0; //合计宽度，用来为datagrid头部和主体设置宽度
                //循环设置宽度
                bodyTds.each(function (i, obj) {
                    var headerTd = $(headerTds.get(i));
                    var bodyTd = $(bodyTds.get(i));
                    $("div:first-child", headerTds.get(i)).css("text-align", "center");
                    //获取第i个头部td的宽度
                    var headerTdWidth = headerTd.width(); 
                    //这里加5个像素 是因为数据主体我们取的是第一行数据，不能确保第一行数据宽度最宽，预留5个像素。也可以先判断最大的td宽度都在进行设置
                    var bodyTdWidth = bodyTd.width() + 5;
                    var width = 0;
                    //如果头部列名宽度比主体数据宽度宽，则它们的宽度都设为头部的宽度。反之亦然
                    if (headerTdWidth > bodyTdWidth) {
                        width = headerTdWidth;
                        bodyTd.width(width);
                        headerTd.width(width);
                        totalWidth += width;
                    } else {
                        width = bodyTdWidth;
                        headerTd.width(width);
                        bodyTd.width(width);
                        totalWidth += width;
                    }
                });
                var headerTable = $(".datagrid-header-inner table:first-child");
                var bodyTable = $(".datagrid-body table:first-child");
                //循环完毕即能得到总得宽度设置到头部table和数据主体table中
                headerTable.width(totalWidth);
                bodyTable.width(totalWidth);
                bodyTds.each(function (i, obj) {
                    var headerTd = $(headerTds.get(i));
                    var bodyTd = $(bodyTds.get(i));
                    var headerTdWidth = headerTd.width();
                    bodyTd.width(headerTdWidth);
                });
            }    
                       
                    });
                    $("#sampledg").datagrid("loadData", data.rows);  //动态取数据
                    $(".datagrid-body").css("overflow-x","scroll");
                },
                error:function(data){
					$.messager.alert('失败',data.message, 'error');
				}
            }); 

});
 function alertColumn(sort,order){ 
          var url="${pageContext.request.contextPath}/task/scan/tableContrastSampleSort.do?tableId="+tableId+"&taskId="+ taskId+"&sort="+ sort+"&order="+ order;
          $.post(url,function(data){
          		if(data.code==01){
          			 $.messager.alert('失败',data.message, 'error');
                     return;
          		}
          		var columns=new Array();                      
	            $.each(data.title, function(i, v){  
	                var column={};  
	                column["title"]=v.title;  
	                column["field"]=v.field;  
	                column["formatter"]=fDisplay;
	                column["width"]="auto";
	                column["halign"]="center";
	                if(v.field!="源/目标表"){
	                	column["sortable"]="true";
	                }
	                columns.push(column); 
	            });
	            $("#sampledg").datagrid({
                        singleSelect:false,
                        remoteSort:true, 
                        loadMsg: '正在加载中，请稍等... ',
                        onSortColumn:alertColumn,		
						pagination : false,//分页
                  	    nowrap : false, //分行显示
                        fitColumns :true,
                        columns: [columns],
             			rowStyler: function(index,row){
                    					if ((index % 2)!=0){
                        					return 'background-color:#FFD2D2;color:#000000;';
                    					}
                			} ,      
             			onLoadSuccess: loaddg()                        
                    });
                    $("#sampledg").datagrid("loadData", data.rows);  //动态取数据
                    $(".datagrid-body").css("overflow-x","scroll");
                    $.messager.alert('成功',' 成功 !','info');
          },"json");  

} 
function loaddg(){
 //datagrid头部 table 的第一个tr 的td们，即columns的集合
                var headerTds = $(".datagrid-header-inner table tr:first-child").children();
                //datagrid主体 table 的第一个tr 的td们，即第一个数据行
                var bodyTds = $(".datagrid-body table tr:first-child").children();
                var totalWidth = 0; //合计宽度，用来为datagrid头部和主体设置宽度
                //循环设置宽度
                bodyTds.each(function (i, obj) {
                    var headerTd = $(headerTds.get(i));
                    var bodyTd = $(bodyTds.get(i));
                    $("div:first-child", headerTds.get(i)).css("text-align", "center");
                    //获取第i个头部td的宽度
                    var headerTdWidth = headerTd.width(); 
                    //这里加5个像素 是因为数据主体我们取的是第一行数据，不能确保第一行数据宽度最宽，预留5个像素。也可以先判断最大的td宽度都在进行设置
                    var bodyTdWidth = bodyTd.width() + 5;
                    var width = 0;
                    //如果头部列名宽度比主体数据宽度宽，则它们的宽度都设为头部的宽度。反之亦然
                    if (headerTdWidth > bodyTdWidth) {
                        width = headerTdWidth;
                        bodyTd.width(width);
                        headerTd.width(width);
                        totalWidth += width;
                    } else {
                        width = bodyTdWidth;
                        headerTd.width(width);
                        bodyTd.width(width);
                        totalWidth += width;
                    }
                });
                var headerTable = $(".datagrid-header-inner table:first-child");
                var bodyTable = $(".datagrid-body table:first-child");
                //循环完毕即能得到总得宽度设置到头部table和数据主体table中
                headerTable.width(totalWidth);
                bodyTable.width(totalWidth);
                bodyTds.each(function (i, obj) {
                    var headerTd = $(headerTds.get(i));
                    var bodyTd = $(bodyTds.get(i));
                    var headerTdWidth = headerTd.width();
                    bodyTd.width(headerTdWidth);
                });
}
</script>
	</head>
	<body class="easyui-layout">

		<div class="tmcpCenter" data-options="region:'center'">
			<div class="comeBackFr">
				<a href="javascript:;" onclick="javascript:history.back(-1);">返回</a>
			</div>
			<div id="sampledg" title="执行管理-执行进度-样本查看"
				style="height: 100%; width: 100%;"
				data-options="
    												rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							fit:false
		                							">

			</div>
		</div>
	</body>
</html>