<%@ page language="java" import="java.util.*" pageEncoding="utf-8"%>
<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
System.out.println(basePath);

// 容器经 web.xml error-page 分发时写入的错误信息
Object codeAttr = request.getAttribute("javax.servlet.error.status_code");
Object msgAttr  = request.getAttribute("javax.servlet.error.message");
Object uriAttr  = request.getAttribute("javax.servlet.error.request_uri");
Object exAttr   = request.getAttribute("javax.servlet.error.exception");

String errCode = (codeAttr == null) ? "ERR" : String.valueOf(codeAttr);
String errMsg  = "";
if (msgAttr != null && msgAttr.toString().trim().length() > 0) {
    errMsg = msgAttr.toString().trim();
} else if (exAttr instanceof Throwable) {
    Throwable ex = (Throwable) exAttr;
    errMsg = ex.getClass().getSimpleName();
    if (ex.getMessage() != null && ex.getMessage().trim().length() > 0) {
        errMsg += " - " + ex.getMessage().trim();
    }
} else if ("404".equals(errCode)) {
    errMsg = "请求的资源不存在";
} else if ("500".equals(errCode)) {
    errMsg = "服务器内部错误，数据执行失败";
} else {
    errMsg = "数据执行失败";
}
// HTML 转义，防止错误信息破坏页面结构
errMsg = errMsg.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
String errUri = (uriAttr == null) ? "" : uriAttr.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
%>
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<title>系统错误</title>
<meta http-equiv="pragma" content="no-cache">
<meta http-equiv="cache-control" content="no-cache">
<meta http-equiv="expires" content="0">
<style type="text/css">
*{margin:0;padding:0;box-sizing:border-box;}
html,body{width:100%;height:100%;}
body{
  font-family:"Consolas","Courier New","Microsoft YaHei",monospace;
  background:#04070f;
  color:#c8e6ff;
  overflow:hidden;
  position:relative;
}
/* 动态网格背景 */
.grid-bg{
  position:fixed;left:0;top:0;right:0;bottom:0;
  background-image:
    linear-gradient(rgba(0,229,255,.07) 1px,transparent 1px),
    linear-gradient(90deg,rgba(0,229,255,.07) 1px,transparent 1px);
  background-size:44px 44px;
  animation:gridMove 5s linear infinite;
}
@keyframes gridMove{from{background-position:0 0;}to{background-position:44px 44px;}}
/* 顶部辉光 */
body::before{
  content:"";position:fixed;left:0;top:0;right:0;bottom:0;pointer-events:none;
  background:radial-gradient(ellipse 60% 45% at 50% 38%,rgba(0,133,255,.20),transparent 70%);
}
/* 扫描线 */
body::after{
  content:"";position:fixed;left:0;top:0;right:0;bottom:0;pointer-events:none;z-index:9;
  background:repeating-linear-gradient(0deg,rgba(160,220,255,.025) 0 1px,transparent 1px 3px);
  animation:scan 9s linear infinite;
}
@keyframes scan{from{background-position:0 0;}to{background-position:0 120px;}}

.wrap{position:relative;z-index:2;width:100%;height:100%;display:flex;align-items:center;justify-content:center;padding:24px;}

/* HUD 顶栏 */
.hud{
  position:fixed;left:0;top:0;right:0;height:34px;z-index:5;
  display:flex;justify-content:space-between;align-items:center;
  padding:0 18px;font-size:11px;letter-spacing:2px;color:rgba(0,229,255,.55);
  border-bottom:1px solid rgba(0,229,255,.15);
  background:linear-gradient(180deg,rgba(4,10,22,.9),rgba(4,10,22,0));
}
.hud .blink{display:inline-block;width:8px;height:12px;margin-right:8px;background:#00e5ff;vertical-align:-2px;animation:cursor 1.1s steps(1) infinite;}
@keyframes cursor{50%{opacity:0;}}

/* 故障终端卡片 */
.terminal{
  position:relative;width:640px;max-width:94vw;
  padding:46px 40px 38px;
  background:linear-gradient(160deg,rgba(8,18,36,.92),rgba(5,10,22,.96));
  border:1px solid rgba(0,229,255,.35);
  box-shadow:0 0 40px rgba(0,120,255,.18),inset 0 0 60px rgba(0,90,200,.06);
  text-align:center;
}
/* 四角括弧 */
.terminal::before,.terminal::after,
.cornerBR,.cornerBL{
  content:"";position:absolute;width:18px;height:18px;
  border-color:#00e5ff;border-style:solid;border-width:0;
}
.terminal::before{left:-1px;top:-1px;border-top-width:2px;border-left-width:2px;}
.terminal::after{right:-1px;top:-1px;border-top-width:2px;border-right-width:2px;}
.cornerBL{left:-1px;bottom:-1px;border-bottom-width:2px;border-left-width:2px;}
.cornerBR{right:-1px;bottom:-1px;border-bottom-width:2px;border-right-width:2px;}

.status-line{
  font-size:12px;letter-spacing:3px;color:#00e5ff;text-transform:uppercase;
  padding-bottom:14px;margin-bottom:26px;
  border-bottom:1px dashed rgba(0,229,255,.25);
}
/* 巨大错误码 + RGB 分离故障效果 */
.code{
  position:relative;display:inline-block;
  font-size:110px;font-weight:700;line-height:1;letter-spacing:6px;
  color:#eaf6ff;
  text-shadow:0 0 12px rgba(0,229,255,.85),0 0 42px rgba(0,133,255,.55);
  animation:flicker 3.2s infinite;
}
.code::before,.code::after{
  content:attr(data-text);position:absolute;left:0;top:0;width:100%;
  opacity:.75;
}
.code::before{color:#ff2e88;transform:translate(-2px,0);mix-blend-mode:screen;animation:glitchA 2.6s infinite;}
.code::after{color:#00e5ff;transform:translate(2px,0);mix-blend-mode:screen;animation:glitchB 2.6s infinite;}
@keyframes flicker{0%,100%{opacity:1;}92%{opacity:1;}93%{opacity:.6;}94%{opacity:1;}97%{opacity:.75;}98%{opacity:1;}}
@keyframes glitchA{0%,86%,100%{clip-path:inset(0 0 0 0);transform:translate(-2px,0);}87%{clip-path:inset(20% 0 55% 0);transform:translate(-5px,-2px);}90%{clip-path:inset(60% 0 10% 0);transform:translate(3px,1px);}93%{clip-path:inset(0 0 0 0);transform:translate(-2px,0);}}
@keyframes glitchB{0%,84%,100%{clip-path:inset(0 0 0 0);transform:translate(2px,0);}85%{clip-path:inset(55% 0 25% 0);transform:translate(5px,2px);}88%{clip-path:inset(10% 0 65% 0);transform:translate(-3px,-1px);}91%{clip-path:inset(0 0 0 0);transform:translate(2px,0);}}

.tagline{
  margin:22px 0 8px;font-size:14px;letter-spacing:8px;color:#8fb8d8;
}
.tagline b{color:#00e5ff;font-weight:400;}
.msg{
  font-size:14px;line-height:1.9;color:#b9d9f2;margin:14px auto 4px;
  max-width:440px;word-break:break-all;
}
.msg .arrow{color:#00e5ff;margin-right:6px;}
.uri{font-size:11px;color:rgba(120,170,210,.55);word-break:break-all;margin-top:6px;}
.hint{font-size:12px;color:rgba(140,180,215,.6);margin-top:14px;letter-spacing:1px;}

/* 霓虹按钮 */
.btns{margin-top:30px;display:flex;justify-content:center;gap:18px;}
.btn{
  display:inline-block;padding:11px 30px;font-size:13px;letter-spacing:3px;
  color:#00e5ff;cursor:pointer;text-decoration:none;
  border:1px solid rgba(0,229,255,.55);
  background:rgba(0,229,255,.05);
  transition:all .25s ease;
  font-family:inherit;
}
.btn:hover{
  background:rgba(0,229,255,.14);
  box-shadow:0 0 18px rgba(0,229,255,.45),inset 0 0 14px rgba(0,229,255,.12);
  color:#eaffff;
}
.btn:active{transform:translateY(1px);}

.footer{
  position:fixed;left:0;bottom:0;right:0;z-index:5;
  padding:8px 18px;font-size:10px;letter-spacing:2px;
  color:rgba(110,160,200,.45);
  border-top:1px solid rgba(0,229,255,.12);
  background:linear-gradient(0deg,rgba(4,10,22,.9),rgba(4,10,22,0));
  display:flex;justify-content:space-between;
}
@media (max-width:520px){
  .code{font-size:72px;letter-spacing:3px;}
  .terminal{padding:34px 22px 28px;}
}
</style>
</head>
<body>
<div class="grid-bg"></div>

<div class="hud">
  <div><span class="blink"></span>SYSTEM FAULT DETECTED</div>
  <div>SYS://<%= request.getServerName() %></div>
</div>

<div class="wrap">
  <div class="terminal">
    <span class="cornerBL"></span><span class="cornerBR"></span>
    <div class="status-line">// FAULT TERMINAL &nbsp; v1.0</div>
    <div class="code" data-text="<%= errCode %>"><%= errCode %></div>
    <div class="tagline">信号<b>·</b>中断</div>
    <div class="msg"><span class="arrow">&gt;</span><%= errMsg %></div>
    <% if (errUri.length() > 0) { %>
    <div class="uri">REQ <%= errUri %></div>
    <% } %>
    <div class="hint">请联系管理员处理，或重新执行操作</div>
    <div class="btns">
      <a class="btn" href="javascript:location.reload();">&#8634; 刷新</a>
      <a class="btn" href="javascript:history.back();">&#8592; 返回</a>
    </div>
  </div>
</div>

<div class="footer">
  <div>zkwc_tjgjj // SECURE DATA PLATFORM</div>
  <div><%= new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()) %></div>
</div>
</body>
</html>
