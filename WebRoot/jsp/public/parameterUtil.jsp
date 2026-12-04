<script type="text/javascript" src="${pageContext.request.contextPath}/jsp/public/map.js"></script>	
<script type="text/javascript">
function geParByCode(code){
	//加载系统字典参数
	//	alert(code);
	var parName='';//
	$.ajax({
		cache: true,
		type: "get",
		url:"${pageContext.request.contextPath}/sys/parameters/getParameterByCode.do?code="+code,
		async: false,
		dataType:"json",
		success: function(data) {
			if(data==null){
				return null;	
			}else{
				parName = data.value;	
			}
	    }
	});
	return parName;
}
</script>