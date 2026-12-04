<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<html>
	<head>
	<title>文件水印查询</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
	<script type="text/javascript">
		$(function(){	
		$('#taskList').datagrid({    
    	columns:[[
			
				    {field:'id',width:100,hidden:true},
					{field:'fileName',title:'文件名',width:100,align:'center'},
					{field:'filePath',title:'文件路径',width:120,align:'center'},
					{field:'stubFileName',title:'存根文件名',width:100,align:'center'},					
					{field:'stubFilePath',title:'存根文件路径',width:120,align:'center'},
					{field:'fileLength',title:'文件大小(字节)',width:100,align:'center'},
					{field:'fileDept',title:'所属部门',width:100,align:'center'},
					{field:'fileCanread',title:'是否可读',width:80,align:'center'},
					{field:'fileCanwrite',title:'是否可写',width:80,align:'center'},
					{field:'fileIshidden',title:'是否隐藏',width:80,align:'center'},
					{field:'fileCreationDate',title:'创建时间',width:100,align:'center'},
					{field:'fileLastmodified',title:'最后修改时间',width:100,align:'center'}			
	    	]],
	    	'toolbar':"#tb",
	    	onSelect : function(index,row){
	    		initButton(index,row);
	    		toggleButton(index,row)
	    		
	    	}
		})
	
			
		$("#search").click(function(){
			    var startFileCreationDate = $("#startFileCreationDate").val();
	    		var endFileCreationDate = $("#endFileCreationDate").val();
	    
				if($('#startFileCreationDate').val().trim()==""){
					$.messager.alert('提示信息', "开始创建时间能为空!", 'error');
					return;  
					}
				if($('#endFileCreationDate').val().trim()==""){
					$.messager.alert('提示信息', "结束创建时间不能为空!", 'error');
					return;  
					}
			var url="${pageContext.request.contextPath}/file/watermark/getWatermarkFile.do?"+$("#myform").serialize();
			$('#taskList').datagrid({ url:url});
		})
	});
		           
	</script>
</head>
<body class="easyui-layout">
		<div class="tmcpCenter" data-options="region:'center'" >
			<div id="taskList" title="文件水印查询" style="width:100%;height:100%;"
												data-options="rownumbers:true,
    												checkOnSelect: true,
		                							singleSelect:true,
		               						 		autoRowHeight:false,
		                							pagination:true,
		                							pageSize:10">
           
		    </div>
		    <div id="tb" style="padding:5px;height:auto">
				<form id="myform" method="post"
				enctype="application/x-www-form-urlencoded">
					<div style="width:width:100%" class="toolSelSe">
					<span class="toolSpan">
					
							<label for="startDate" style="width: 150px">
						    <span class="inputRequired">*</span>开始创建时间:
							</label>
							<input id="startFileCreationDate" name="startFileCreationDate" type="text" class="easyui-datebox"/>
						</span>
						
						<span class="toolSpan">
							<label for="endDate" style="width: 150px">
						<span class="inputRequired">*</span>结束创建时间:
							</label>
							<input id="endFileCreationDate" name="endFileCreationDate" type="text" class="easyui-datebox" />
						</span>
						
						<span class="toolSpan">
							<label for="eventCode">
							文件名称:
							</label>
							<input name="fileName" class="easyui-validatebox" type="text"
								style="width: 100px;" />
						</span>
												<span class="toolSpan">
							<label for="createDate" style="width: 80px">
								创建时间:
							</label>
							<input name="fileCreationDate" type="text" class="easyui-datetimebox"/>
						</span>
						<span class="toolSpan">
							<label for="lastmodifiedDate" style="width: 150px">
								最后修改时间:
							</label>
							<input name="fileLastmodified" type="text" class="easyui-datetimebox" />
						</span>
						
						<span>
								<label for="eventCode" style="width: 150px">
							文件大小(字节):
							</label>
							<input name="fileLength" class="easyui-numberbox" min="0"   precision="0"
								style="width: 125px;"/>
						</span>
						<span class="toolSpan">
							<label for="eventCode" style="width: 90px">
							所属部门:
							</label>
							<input name="fileDept" class="easyui-validatebox" type="text"
								style="width: 100px;" />
						</span>

						<span class="toolSpan">
							<label>&nbsp;</label>
							<a id="search" class="easyui-linkbutton"
								data-options="iconCls:'icon-search'">查&nbsp;&nbsp;询&nbsp;&nbsp;</a>
						</span>
					</div>
				</form>
			</div>
		</div>
	</body>
</html>