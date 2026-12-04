/**
 * 
 */
package com.zhhr.controller.math;

import java.util.List;
import javax.annotation.Resource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.service.ElementSearchDetailsService;
/**
 * @author lgw
 * @date 2016-12-23 下午02:39:00
 */
@Controller
@RequestMapping("/math/elementSearchDetails")
public class ElementSearchDetailsController extends BaseController {

	/** serialVersionUID*/
	private static final long serialVersionUID = -4590597924624527242L;
	@Resource
	private ElementSearchDetailsService elementSearchDetailsService;
	/**
	 * 查询敏感信息
	 */
	@RequestMapping("/ajaxList")
	public void ajaxList(){
		List<ElementSearchDetails> list = elementSearchDetailsService.ajaxList();
		PageInfo<ElementSearchDetails> pi = new PageInfo<ElementSearchDetails>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"",null);
	}
	//查询未配置敏感信息
	@RequestMapping("/unConfigList")
	public void unConfigList(){
		List<ElementSearchDetails> list = elementSearchDetailsService.unConfigList();
		PageInfo<ElementSearchDetails> pi = new PageInfo<ElementSearchDetails>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"",null);
	}
	@RequestMapping("/getSelectById")
	public void getSelectById(@RequestParam(required=true,defaultValue="") String id){
		List<ElementSearchDetails> list = elementSearchDetailsService.getSelectById(id);
		PageInfo<ElementSearchDetails> pi = new PageInfo<ElementSearchDetails>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"",null);
	}
}
