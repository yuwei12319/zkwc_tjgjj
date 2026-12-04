/**
 * 
 */
package com.zhhr.controller.version;

import java.io.UnsupportedEncodingException;
import java.util.List;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.entity.Version;
import com.zhhr.service.VersionService;

/**
 * 版本信息
 * @author lgw
 * @date 2017-3-6 上午10:25:37
 */
@Controller
@RequestMapping("/version")
public class VersionController  extends BaseController{

	/** serialVersionUID*/
	private static final long serialVersionUID = 6660345609955936699L;
	@Resource
	private  VersionService versionService;
	/**
	 * 获取详细版本信息
	 * @author lgw
	 * @date 2017-3-6 上午10:35:52
	 * @void
	 */
	@RequestMapping("/getVersionMessage")
	public void getVersionMessage(){
		
		List<Version> versionList = versionService.getVersionMessage();
		if(versionList != null && versionList.size()>0){
			this.easyui_outJsonList(versionList);
		}
	}
	
	/**
	 * 保存版本信息
	 * @author lgw
	 * @date 2017-3-23 上午11:24:38
	 * @void
	 */
	@RequestMapping("/saveVersionMessage")
	public void saveVersionMessage(HttpServletRequest request){
		
		Users user = (Users) this.session.getAttribute("user");
		String userId = user.getUserId();
		boolean flag = versionService.saveVersionMessage(request,userId);
		if(flag==true){
			this.easyui_outJsonByMsg("保存成功!");
		}else{
			this.easyui_outJsonByErrorMsg("保存失败!");
		}
	}
	/**
	 * 编辑版本信息
	 * @author lgw
	 * @date 2017-3-23 下午03:25:11
	 * @void
	 */
	@RequestMapping("/getVersionMsgByName")
	public void getVersionMsgByName(String name){
		//170801 
		try {
			name = new String(name.getBytes("ISO8859-1"), "UTF-8");
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("编辑失败!");
		}
		//Users user = (Users) this.session.getAttribute("user");
		//String userId = user.getUserId();
		List<Version> versionList = versionService.getVersionMsgByName(name);
		if(versionList != null && versionList.size()>0){
			this.easyui_outJsonList(versionList);
		}
	}
}
