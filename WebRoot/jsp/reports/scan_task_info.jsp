<%@ page contentType="text/html;charset=UTF-8" language="java"%>

<%@page import="com.zhhr.service.SourceTargetDefService"%>
<%@page import="com.zhhr.service.imp.SourceTargetDefServiceImpl"%>
<%@page import="com.zhhr.vo.ScanSourceSumVo"%>
<%@page import="com.zhhr.entity.Users"%>
<%@page import="java.util.*"%>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
Users user = (Users) session.getAttribute("user");
String userId = user.getUserId();

SourceTargetDefService sourceTargetDefService = new SourceTargetDefServiceImpl();

ScanSourceSumVo scanSourceSumVo = sourceTargetDefService.getScanSourceSumVo(userId);

//System.out.println(scanSourceSumVo);

//System.out.println("getBigDBSum==:"+scanSourceSumVo.getBigDBSum());

//数据库敏感对象个数
 long DBSum = (null != scanSourceSumVo? scanSourceSumVo.getDBSum():0L);

//大数据库敏感对象个数
long BigDBSum= (null != scanSourceSumVo? scanSourceSumVo.getBigDBSum():0L);

//文件敏感对象个数
 long FileSum= (null != scanSourceSumVo? scanSourceSumVo.getFileSum():0L);
//敏感数据总量
// long MaskingSum= (null != scanSourceSumVo? scanSourceSumVo.getMaskingSum():0L);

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
		<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/themes/icon.css">
		<link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath }/demo/demo.css">
		<script type="text/javascript" src="${pageContext.request.contextPath}/jsframe/comet4j/comet4j.js"/></script>
		<%@include file="/jsp/public/dictUtil.jsp" %>
		<style>

		@font-face { font-family:'LESLIE-Regular'; src: url("${pageContext.request.contextPath}/themes/default/LESLIE-Regular.ttf"); }
		td.num{font-size:46px;color:#407CC0;text-align:center;font-family: 'LESLIE-Regular';}
		th,td.desc{font-size:12px;line-height:30px;text-align:center;color:#555;}
		th.desc{font-weight:bolder;}
		.taskLink{
			font-size: 14px;
			font-weight: 500;
			color: #407CC0;
			text-decoration:none
		}
	    .taskLinkCard{
			float:left;
			height: 131px;
			background: #F1F8FF;
			border: 1px solid #53A3FE;
		}
		.taskLinkWrap{
			float:left;
			width:50%;
		}
		.dashboardRow{
			padding:14px 20px;
			height:102px;
		}
		.taskNumber{
			position:absolute;
			right:40%;
			color:#407CC0;
			margin-right:32px;
			margin-top:22px;
			text-align:right;
			font-size:45px;
			text-decoration:none;
			font-family: 'LESLIE-Regular';
		}
		.taskLinkContent{
			padding:14px 20px;
			min-height: 260px;
		}
		.iframeWrap{
			height:300px;
			overflow: hidden;
			border-bottom:1px solid #53A3FE;
			padding-bottom:20px;
			margin-top:40px;
		}
		.scanTaskInfoTd {
			background: #F1F8FF;
			border: 1px solid #53A3FE;
			width:25%;
			vertical-align: top;
			position:relative;
		}
		.scanColspan{
			margin-top:20px;
		}
		/* 科技感首页背景 */
		html,body{height:100%;margin:0;}
		body.homeTech{
		  background:#061633 url(${pageContext.request.contextPath}/themes/images/home-tech-bg.svg) no-repeat center center;
		  background-size:cover;
		  min-height:100vh;
		}
		.welcome-wrap{
		  min-height:100vh;
		  display:flex;
		  align-items:center;
		  justify-content:center;
		  box-sizing:border-box;
		  padding:40px;
		}
		.welcome-panel{
		  text-align:center;
		  padding:48px 72px;
		  border-radius:14px;
		  background:rgba(10,35,75,0.35);
          border:1px solid rgba(90,160,255,0.35);
          box-shadow:0 0 60px rgba(30,120,255,0.25), inset 0 0 40px rgba(30,120,255,0.12);
          backdrop-filter:blur(4px);
          -webkit-backdrop-filter:blur(4px);
		}
		.welcome-title{
		  font-size:40px;
		  font-weight:700;
		  color:#eaf5ff;
		  letter-spacing:5px;
		  text-shadow:0 0 24px rgba(90,180,255,0.75), 0 2px 6px rgba(0,0,0,0.4);
		  margin:0;
		  white-space:nowrap;
		}
		.welcome-line{
		  width:260px;
		  height:2px;
		  margin:26px auto 0;
		  background:linear-gradient(90deg, rgba(0,212,255,0), #5ab4ff, rgba(0,212,255,0));
		  box-shadow:0 0 12px rgba(90,180,255,0.8);
		}
		@media (max-width: 900px){
		  .welcome-title{font-size:26px;letter-spacing:2px;}
		  .welcome-panel{padding:36px 24px;}
		}
		</style>
	</head>
	<body class="homeTech">
		<div class="welcome-wrap">
			<div class="welcome-panel">
				<h1 class="welcome-title">欢迎使用中科文昌脱敏系统</h1>
				<div class="welcome-line"></div>
			</div>
		</div>
	</body>
</html>
