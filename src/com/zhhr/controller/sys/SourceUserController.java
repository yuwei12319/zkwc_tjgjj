package com.zhhr.controller.sys;



import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;


import com.zhhr.controller.BaseController;
import com.zhhr.service.SourceUserService;

@Controller
@RequestMapping("/sys/sourceUser")
public class SourceUserController extends BaseController {
	@Resource
	private SourceUserService sourceUserService;
	/**
	 * 用户源和目标授权，修改和新增用同一个insertSelective方法
	 * 插入数据到hd_source_user
	 */
	@RequestMapping("insertSelective")
	public void insertSelective(String list4,String list2,String userId,String userLogin,String message){
		//System.out.println(message);
		String idsStr =  list4+list2;
		String []  idsArry= null;
		if("".equals(idsStr)||null==idsStr){
			idsArry= null;
		}else{
			idsArry = idsStr.substring(0, idsStr.lastIndexOf(",")).split(",");
		}
		try{
			
			 sourceUserService.batchInsertSelective(idsArry, userId,message);
			 this.easyui_outJsonByMsg("授权成功");
		}catch(Exception e){
			e.printStackTrace();
			
		}
		
	}
}
