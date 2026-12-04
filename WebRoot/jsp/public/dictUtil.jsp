<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/themes/ai-icon.css">
<script type="text/javascript" src="${pageContext.request.contextPath}/jsp/public/map.js"></script>	
<script type="text/javascript">
function getmap(taskType){
	//加载系统字典参数
	var map=new Map();//
	$.ajax({
		cache: true,
		type: "get",
		url:"${pageContext.request.contextPath}/sys/dict/getDict.do?code="+taskType,
		async: false,
		dataType:"json",
		success: function(data) {
			if(data==null)return null;
			$.each(data,function(key,value){
				map.put(key,value);
				//alert(key);
			});
	    }
	});
	return map;
}
</script>