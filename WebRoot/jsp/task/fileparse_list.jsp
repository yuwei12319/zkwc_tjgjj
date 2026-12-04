<%@ page language="java" contentType="text/html; charset=utf-8"
	pageEncoding="utf-8"%>
<%
	String path = request.getContextPath();
	String basePath = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort()
			+ path + "/";
%>
<!DOCTYPE html>
<html>
<head>
<%@include file="/jsframe/baseEasyui.jsp"%>
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath }/themes/mystyle.css">
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath }/themes/icon.css">
<link rel="stylesheet" type="text/css"
	href="${pageContext.request.contextPath }/demo/demo.css">
<%@include file="/jsp/public/dictUtil.jsp"%>
<base href="<%=basePath%>">
<title>压缩文件扫描结果查询</title>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<meta http-equiv="x-ua-compatible" content="ie=8" />
<script type="text/javascript">
	//页面加载	 
	var testStatus = true;
	$.ajaxSettings.async = false;
	var batchId = '${param.scanTaskId}';//源id
	var data = [ {
		'text' : '全部',
		'value' : ''
	}, {
		'text' : '格式化文件',
		'value' : '0'
	}, {
		'text' : '非格式化文件',
		'value' : '1'
	} ];
	$(function() {

		$('#parseResult').combobox({
			textField : 'text',
			valueField : 'value',
			panelHeight : 'auto',
			data : data,
			onLoadSuccess : function() {
				$('#parseResult').combobox('setValue', '');
			}
		})
		//分隔符
		$.ajax({
					type : "POST",
					url : '${pageContext.request.contextPath}/sys/dict/getdictByParentCode.do?code=fileSeparators',
					dataType : "json",
					success : function(data) {
						data.unshift({
							code : '',
							value : '全部'
						});
						$('#splitChar').combobox('loadData', data);
					}
				});

		fillDg();

		$("#search").click(function() {
			fillDg();
		});
	});

	function fillDg() {
		$('#dg')
				.datagrid(
						{
							url : '${pageContext.request.contextPath}/data/fpc/queryFileParseResult.do?batchId='
									+ batchId,
							queryParams : {
								"parseResult" : $("#parseResult").val(),
								"splitChar" : $("#splitChar").val()
							},
							checkOnSelect : false,
							singleSelect : true,
							fitColumns : true,
							pagination : true,
							pagePosition : "bottom",
							pageList : [ 10, 20, 50 ],
							columns : [ [ {
								field : 'pk',
								checkbox : true
							}, {
								field : 'fullPath',
								title : '文件',
								width : 120
							}, {
								field : 'fileType',
								title : '文件类型',
								align:'center',
								formatter : function(value, row, index) {
									if (value == '0') {
										return "Excel"
									} else {
										return "普通文本文件"
									}
								}
							}, {
								field : 'splitChar',
								title : '分隔符'
							}, {
								field : 'parseResult',
								title : '是否格式化文件',
								align:'center',
								formatter : function(value, row, index) {
									if (value == "0") {
										return "是"
									} else {
										return "否"
									}
								}
							}, {
								field : 'memo',
								title : '说明',
								width :50
							} ] ],
							'toolbar' : '#tb'
						});
	}
</script>
</head>
<body class="easyui-layout">
	<div class="tmcpCenter" region="center">
	<div class="comeBackFr"><a href="javascript:history.back(-1)">返回</a></div>
				<div id="dg"  title="压缩文件扫描结果"  style="height: 100%; width: 100%;"
					data-options="rownumbers:true,
					singleSelect:true,
					autoRowHeight:false,
					pagination:true,
					pageSize:10,
					fitColumns:true">
				</div>
				<div id="tb" class="parametersSet clearfix" style="padding: 5px; height: auto; display: none;">
						<span class="toolSpan">
							<span class="toolName">文件类型:</span>
								<input class="easyui-combobox" id="parseResult"
									name="parseResult"
									data-options="valueField:'code',textField:'value'">
									</span>
									<span class="toolSpan">
								<span class="toolName">分隔符:</span>
								<input class="easyui-combobox" id="splitChar" name="splitChar"
									data-options="valueField:'code',textField:'value'">
							</span>
							<span class="toolSpan">
							<span class="toolName">
							&nbsp;
						</span>	
							<a id="search" href="javascript:void(0);"
							class="easyui-linkbutton">查&nbsp;询</a>
						</span>	
					</div>
				</div>
			</div>
	</div>

</body>
</html>