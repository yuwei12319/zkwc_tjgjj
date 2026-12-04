<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>非结构化数据迁移</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
	<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/jquery/jquery.ocupload-1.1.2.js"></script>
	<script type="text/javascript">
	var taskTypeMap = getmap("taskType");//获取数据字典参数对应的值
	$.ajaxSettings.async = false;
		$.extend($.fn.validatebox.defaults.rules, {
		description : {
			validator : function(value, param) {
				return /^[1-9]*[1-9][0-9]*$/.test(value);
			},
			message : '输入数字(正整数)'
		}
	});
	var taskStatusMap = getmap("taskStatus");//获取数据字典参数对应的值
	function addPlusTaskW(){
		
			$('#addTaskwin').window('open');
			$("#addTaskIf").attr("src","add_data_migration.jsp");

		}

	function onloading(){  
	     $("<div class=\"datagrid-mask\"></div>").css({display:"block",width:"100%",height:$(window).height()}).appendTo("body");   
	     $("<div class=\"datagrid-mask-msg\"></div>").html("正在处理，请稍候。。。").appendTo("body").css({display:"block",left:($(document.body).outerWidth(true) - 190) / 2,top:($(window).height() - 45) / 2});   
	}  
	
	function removeload(){  
	    $(".datagrid-mask").remove();  
	    $(".datagrid-mask-msg").remove();  
	}	
	
	//170622选择字段显示end
	$(function(){	
		$('#dataMigration').datagrid({    
    	url:'${pageContext.request.contextPath}/ssh/getSshPage.do', 
    	remoteSort: true, 
    	onSortColumn:alertColumn,
    	columns:[[
			{field:'ck','title':'复选框',checkbox:true },
			{field:'id','title':'ID',hidden:'true',nocheck:true},
        	{field:'sshName',title:'Shell名称',width:'16%',sortable:true}, 
			{field:'remoteIp',title:'主机IP',width:'22%',sortable:true}, 
        	{field:'remoteUrl',title:'上传路径',width:'20%',sortable:true,align:'center'},
        	{field:'ftpUser',title:'用户名',width:'18%',sortable:true},
        	{field:'modifyDate',title:'修改时间',width:'16%',sortable:true,align:'center'},
        	{field:'opertion',title:'操作', width:'12%',formatter:operate}
	    	]],
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		initButton(index,row);
	    		toggleButton(index,row)
	    		
	    	}
		});	
		
		
		//上传
	$('#uploadScript').click(function(){
			var selectedArray = $('#dataMigration').datagrid('getSelections');
				if(selectedArray.length!=0){
					if(selectedArray.length>1){
						$.messager.alert('提示', '请选择一条记录，不要多选！', 'info');  //提示信息 
					}else {
						var id = selectedArray[0].id;
						upload(id);
					}
					
			  	}else{
					$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
			  	}
			});
			
	
	$('#execScript').click(function(){
			var selectedArray = $('#dataMigration').datagrid('getSelections');
				if(selectedArray.length!=0){
					if(selectedArray.length>1){
						$.messager.alert('提示', '请选择一条记录，不要多选！', 'info');  //提示信息 
					}else {
						var id = selectedArray[0].id;
						execShell(id);
					}
					
			  	}else{
					$.messager.alert('提示', '请选择一条记录!', 'info');  //提示信息 
			  	}
			});
		
});
	
		/*目标管理添加操作图标*/
	function operate(value, row, index) {  
		    return '<a href="javascript:void(0)" title="修改" id="modIcon" onclick="modSsh(\''+row.id+'\')" class="operate-icon icon-edit"></a><a href="javascript:void(0)" title="删除" id="delIcon" onclick="delSsh(\''+row.id+'\')" class="operate-icon icon-cancel"></a>';  
	} 	
	function modSsh(id){
		$('#addTaskwin').window('open');
			$("#addTaskIf").attr("src","add_data_migration.jsp?sshId="+id);
	}
	function delSsh(id){
	  			var str = '1条数据将被删除,是否继续?';
	  			$.messager.confirm('提示',str,function(flag){
	               if(flag){
						$.ajax({
	               			cache: true,
	               			type: "POST",
	               			url:"${pageContext.request.contextPath}/ssh/delByPrimaryKey.do?id="+id,
	               			async: false,
	               			dataType:"json",
	               			success: function(data) {
	               				if(data.success){ 
								    $('#dataMigration').datagrid('reload');
							    }else{
							    	$.messager.alert('失败', data.message, 'error');
							    }
	               			}
		            	});
	               
	               }
	
	  		    });
		}
	
	//秒转时间
	function timeformation(value){
		if(value==''){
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

	
	  //17-5-23 qsf  页面排序 
     function alertColumn(sort,order){ 
     //  alert(sort+'-'+order);  
        $("#dataMigration").datagrid("reload");
     } 
     function strSort(a, b){
        	var a1=parseInt(a);
        	var b1=parseInt(b);
        	if(a1>0&&b1>0){return a1>b1?1:-1;}
        	return (a + '').localeCompare(b + '')>0?1:-1;
        	}
     function numberSort(a,b){ 
             if(a==""){a=0;if(b==0){return -1; }}
             if(b==""){b=0;if(a==0){return 1;}}
             var number1 = parseFloat(a);  
             var number2 = parseFloat(b);       
             return (number1 > number2 ? 1 : -1);    
            }  
     function timeSort(a,b){  
				a = a.split('/');  b = b.split('/');  
				if (a[2] == b[2]){  
					if (a[0] == b[0]){  return (a[1]>b[1]?1:-1);  } else {  return (a[0]>b[0]?1:-1);  
					}  
				} else {  return (a[2]>b[2]?1:-1);  
				}  
			}  
 
	//延时三秒刷新	
	function delayRefresh(){
	        setTimeout("reload()","3000");
	}
	
	
			
	//上传
		function upload(id){
			//alert(scanResultsId);
			$.ajax({
		    	cache: true,
		        type: "POST",
		        url:"${pageContext.request.contextPath}/ssh/upload.do?id="+id,
		        dataType:"json",
		        success: function(data) {
		        	if(data.success){ 
						$.messager.alert('操作成功',data.message, 'info');
						//$('#dataMigration').datagrid('reload');
					}
		        }
		    });
		}
		
		//上传
		function execShell(id){
			//alert(scanResultsId);
			$.ajax({
		    	cache: true,
		        type: "POST",
		        url:"${pageContext.request.contextPath}/ssh/execShell.do?id="+id,
		        dataType:"json",
		        success: function(data) {
		        	//if(data.success){ 
						$.messager.alert('操作成功',data.message, 'info');
						//$('#dataMigration').datagrid('reload');
					//}
		        }
		    });
		}
		
</script>	
</head>
<body class="easyui-layout">
		<div id="taskItemBar" class="tmcpCenter" data-options="region:'center'" >
			<div id="dataMigration" title="非结构化数据迁移" style="width:100%;height:100%;"
												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		    </div>
		    <div id="tb" style="padding:5px;height:auto">
				<div id="scanFloatwf" class="clearfix crowdButton">
					<a href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-add" plain="true" onclick="addPlusTaskW()">新增</a>
					<a id="uploadScript" href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-upload" plain="true" onclick="">上传脚本</a>
					<a id="execScript"href="javascript:void(0);" class="easyui-linkbutton" iconCls="icon-execution" plain="true" onclick="">执行脚本</a>
				</div>
			</div>
		</div>
		<div id="addTaskwin" class="easyui-window" style="width:920px;height:360px;overflow-x:hidden;"   
		        data-options="title:'新增',minimizable: false,collapsible:false, maximizable: false,modal:true,resizable: false,closed:true,constrain:true,inline:true"> 
		    <iframe id="addTaskIf" style="width:910px;height:400px;overflow-x:hidden;overflow-y: hidden;" src=""></iframe>     
		</div>	
	</body>
</html>