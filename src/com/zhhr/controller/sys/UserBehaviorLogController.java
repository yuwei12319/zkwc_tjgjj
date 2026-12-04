package com.zhhr.controller.sys;

import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.UserbehaviorLog;
import com.zhhr.service.UserbehaviorService;

/***
 *  用户行为日志查询
 * @author wm
 * @since2018/
 *
 */
@Controller
@RequestMapping("sys/ublog")
public class UserBehaviorLogController extends BaseController {

	private static final long serialVersionUID = 1L;

	@Resource
	private UserbehaviorService userbehaviorService;
	

	/***
	 * 
	 * @param page
	 * @param rows
	 * @param scanPath
	 */
	@RequestMapping("/selectByPage")
	public void selectByPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true) String startOperationTime,
			@RequestParam(required=true) String endOperationTime,
			@RequestParam(required=true) String loginUser,
			@RequestParam(required=false, defaultValue="") String ipAddr,
			@RequestParam(required=false, defaultValue="") String pageParentname,
			@RequestParam(required=false, defaultValue="") String pageName,
			@RequestParam(required=false, defaultValue="") String operation
	){	
		//分页回显
		PageHelper.startPage(page, rows);
		if(!startOperationTime.equals("")){
			startOperationTime += " 00:00:00";
		}
		if(!endOperationTime.equals("")){
			endOperationTime += " 23:59:59";			
		}
		List<UserbehaviorLog> list = userbehaviorService.selectByPage(startOperationTime,endOperationTime,loginUser,ipAddr,pageParentname,pageName,operation);
		PageInfo<UserbehaviorLog> pi = new PageInfo<UserbehaviorLog>(list);
		
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}

}