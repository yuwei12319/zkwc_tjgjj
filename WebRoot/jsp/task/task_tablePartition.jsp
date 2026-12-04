<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<% String taskId=request.getParameter("taskId");%>
<% String tableId=request.getParameter("tableId");%>
<% String sourceId=request.getParameter("sourceId");%>
<% String tableOwner=request.getParameter("tableOwner");%>
<% String tableName=request.getParameter("tableName");%>

<html>
	<head>
	<title>分区任务</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<meta http-equiv="x-ua-compatible" content="ie=8" />
	<%@include file="/jsframe/baseEasyui.jsp"%>
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/mystyle.css">
	<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
    <%@include file="/jsp/public/dictUtil.jsp" %>
	<script type="text/javascript">
	
var taskId = "<%=taskId%>";
var tableId = "<%=tableId%>";
var sourceId = "<%=sourceId%>";
var tableOwner = "<%=tableOwner%>";
var tableName = "<%=tableName%>";
var tJson = [{'typeId':"Y",'typeText':'覆盖'}, {'typeId':"N",'typeText':'追加'}];	

$(function(){

		$('#columnList').datagrid({    
	    	url:'${pageContext.request.contextPath}/task/tablePartition/getTablePartitionTaskList.do?',
	    	//singleSelect:true,
	    	fitColumns:true,
	    	checkOnSelect:true,
    		singleSelect:false,
    		pageList: [30, 50, 70],
	    	queryParams: {
	    	    tableId:tableId
			},
	    	columns:[[
				{field:'ck',checkbox:true},
				//{field:'taskId','title':'taskId',hidden:'true'},
				//{field:'tableName','title':'tableName',hidden:'true'},
				//{field:'partitionId','title':'partitionId',hidden:'true'},
				//{field:'status','title':'status',width:'5%',hidden:'true'},
				//{field:'seq','title':'分区序号',width:'5%'},
				{field:'partitionName',title:'分区名',width:'20%'}, 
				{field:'childStatement',title:'子条件',width:'20%',align:'center',
				   editor:{type:'textbox',
				           options:{autoRowHeight:'true'}
				         }
				}, 
	        	{field:'type',title:'业务类型',width:'8%',align:'center',
					formatter:function(value,row,index){
						if(value!="Y"&&value!="N"){
						   value="Y";
						}
						for(var i=0;i<tJson.length;i++) {
							if(tJson[i].typeId==value) {
								return tJson[i].typeText;
							}
						}
				    },
				    editor:{
							type:'combobox',
							options:{
								panelHeight:'auto',
								//required:true,  
						        editable:false,  
							    data: tJson,  
							    valueField:'typeId',  
							    textField:'typeText'
							}   
					}
				},
	        	{field:'description',title:'描述',width:'10%'},
	        	{field:'s1',title:'操作',width:'8%',align:'center',					
	        		formatter:function(value,row,index){
								if (row.editing){
									var s = '<a href="javascript:void(0)" onclick="saverow(this)">保存</a> ';
									var c = '<a href="javascript:void(0)" onclick="cancelrow(this)">取消</a>';
									return s+c;
								} else {
									var status = row.status;
									var e=
									'<a title="编辑" href="javascript:void(0)" class="operate-icon icon-edit" onclick="editrow(this)"></a>';						
									return e;
								}
							}}
	        		
	    	]],
	    	toolbar:"#tb",
	    	onLoadSuccess:function(data){ 
	    		 var size = data.rows.length;
	    		 //console.log(data);
		         if(size==0){
		        	 //alert("成功");
		        	 $.messager.show({
				           title:'提示',msg:'未获取到表:'+tableName+'的分区信息！',
				           showType:'fade',style:{right:'',bottom:''}
				     });
		         }else {
		        	 $.each(data.rows,function(index,item){
			    			if(item.status == 'Y'){
			    				$('#columnList').datagrid("checkRow",index);
			    			}
			    	 }); 
		         }	
	    	},
	    	onSelect:function(rowIndex, rowData){  
	            $('#columnList').datagrid('endEdit', rowIndex);
	        },
	        onEndEdit:function(index,row){
				var ed = $(this).datagrid('getEditor', {
					index: index,
					field: 'type'
				});
				//console.log(row);
				//console.log(ed);
				
				var typeStr =  $(ed.target).combobox('getText');
				if("覆盖"==typeStr) {
					row.type = 'Y';
				}else if("追加"==typeStr) {
					row.type = 'N';
				}
				$('#columnList').datagrid('refreshRow', index);
				$.ajax({
				    cache: true,
					type: "POST",
					url:'${pageContext.request.contextPath}/task/tablePartition/alterTablePartitionTask.do?',
					data : {row:JSON.stringify(row)},
					async: false,
					dataType:"json",
					success: function(data) {
						if(data.success){
							 $('#columnList').datagrid('refreshRow', index);   
						}else{
							 $.messager.alert('失败', json.message, 'error');
						}
					 }
				});
			},
			onBeforeEdit:function(index,row){
		        row.editing = true;  
		        $('#columnList').datagrid('refreshRow', index);  
		    },  
		    onAfterEdit:function(index,row){  
		        row.editing = false;  
		        $('#columnList').datagrid('refreshRow', index);  
		    },  
		    onCancelEdit:function(index,row){  
		        row.editing = false;  
		        $('#columnList').datagrid('refreshRow', index);  
		    } 
			
		}); 
		//$('#type').combobox('loadData',tJson);
		
});



//保存行编辑
		function saverow(target){
		    $('#columnList').datagrid('endEdit', getRowIndex(target));
		}
		//取消行编辑
		function cancelrow(target){
		    $('#columnList').datagrid('cancelEdit', getRowIndex(target));
		}
		//开启行编辑
		function editrow(target){
    		$('#columnList').datagrid('beginEdit', getRowIndex(target));
    		
		}
		//行编辑所需方法
		function getRowIndex(target){
		    var tr = $(target).closest('tr.datagrid-row');
		    return parseInt(tr.attr('datagrid-row-index'));
		}

// 保存用户自定义的分区信息
function save() {
   var rows = $('#columnList').datagrid('getRows');  
   var selectRows = $('#columnList').datagrid('getSelections');
   //console.log(rows);
     //console.log(selectRows);
   for(var i=0; i<rows.length; i++){
      rows[i].status="N";
    /*   if(rows[i].type=="追加") {
      	 rows[i].type=2;
      }else if(rows[i].type=="覆盖") {
      	 rows[i].type=1;
      } */
       for(var j=0;j<selectRows.length;j++){
       		if(selectRows[j].partitionName==rows[i].partitionName) {
       			rows[i].status="Y";
       		}
       }
   }
  /*  var dataTotal=$('#columnList').datagrid('getData').total;
   if(dataTotal==0) {
	   $.messager.show({
           title:'提示',msg:'保存失败!',
           showType:'fade',style:{right:'',bottom:''}
       });
	   return true;
   } */  
	$.ajax({
        async: true,
        type: "POST",
        url:'${pageContext.request.contextPath}/task/tablePartition/saveTablePartitionTaskList.do?',
        data : {rows:JSON.stringify(rows),taskId:taskId,tableOwner: tableOwner,tableName: tableName},
        success : function(data) {
           data=JSON.parse(data);
	       if(data.retCode == "true"){		
		        /* $.messager.confirm('保存成功','是否刷新列表？',
		          function(r){
		             if (r){
		               $('#columnList').datagrid('reload');
		             }
		           });  */
		       $.messager.alert('提示', '保存成功!', 'info');
		       $('#columnList').datagrid('reload');
		   }else{
		         $.messager.show({
		           title:'提示',msg:'保存失败!',
		           showType:'fade',style:{right:'',bottom:''}
		         });
		   }
	   }
      });
}	

function updateActions(index){
	$('#columnList').datagrid('updateRow',{
		index: index,
		row:{}
	});
}
 
</script>
<style>
	.datagrid-editable-input{height:auto!important;}
</style>
</head>
<body class="easyui-layout">	
		<div class="tmcpCenter checkAllBlock" data-options="region:'center'">
			<div class="comeBackFr">
			    <a href="javascript:;" onclick="save();">保存</a>
				<a href="javascript:;" onclick="javascript:history.back(-1);">返回</a>
			</div>
			<div id="columnList"  class="easyui-datagrid" title="执行管理-详细进度-表分区详情显示" style="height: 100%; width: 100%;"
				data-options="
									rownumbers:true,
									checkOnSelect: false,
									selectOnCheck: true,
           							singleSelect:false,
          						    autoRowHeight:false,
           							pagination:true,
           							pageSize:50
           							">

		    </div>
		</div>
</body>
</html>