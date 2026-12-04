package com.zhhr.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import plugin.util.Messages;
import plugin.util.SocketUtil;

@Controller
@RequestMapping("/test/")
public class SocketController extends BaseController {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	
	@RequestMapping("/testSocket")
	public void testSocket(@RequestParam(required=false,defaultValue="") String url){
		String rep="*#huarui#*|";
		url = url.replace(",", "|");
		//String input = Messages.getString("input");
		SocketUtil.callSocketServer("127.0.0.1", 1262, rep+url);
		this.easyui_outJsonByMsg("任务已经启动");
	}

}
