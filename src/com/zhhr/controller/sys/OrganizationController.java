package com.zhhr.controller.sys;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Resource;
import net.sf.json.JSONObject;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Organization;
import com.zhhr.service.OrgService;

@Controller 
@RequestMapping("/sys/org")
public class OrganizationController  extends BaseController{

	private static Logger logger=Logger.getLogger(OrganizationController.class);
	private static final long serialVersionUID = -7511242142761719570L;
	@Resource
	private  OrgService orgService;
	
	//分页查询系统参数
	@RequestMapping("/getOrgPage")
	public void getParameterstPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String type,
			@RequestParam(required=false,defaultValue="") String search
	){	
		//分页回显
		PageHelper.startPage(page, rows);
		search = search==null?search:search.replace("_","\\_");
		List<Organization> list = orgService.getOrgPage(type, search.trim());
		PageInfo<Organization> pi = new PageInfo<Organization>(list);
		
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	
	//根据主键回显系统参数
	@RequestMapping("/getOrgByID")
	public void getParameterByPrimaryKey(@RequestParam(required=true,defaultValue="")String parameterId){
		/*Parameters parameter=orgService.(parameterId);
		if(parameter!=null){
			this.easyui_outJson(parameter);
		}else{
			this.easyui_outJsonByErrorMsg("没有该记录");
		}*/
	}
	
	    
		public static void main(String arg[]){
			String exname = "Jar";
			System.out.println(exname.equalsIgnoreCase("jar"));
			
		}
		
		
		
		//查询系统字典参数(表单替换版)
		@RequestMapping("/getParameterByCode")
		public void getParameterByCode(String code){
		//	reloadDict();
			//根据父节点code查询子节点数据
			
		//	Parameters par = parametersService.selectParameterByCode(code);
			
		//	Map<String, String> map = DictUtil.dicMap.get(code);
			
		//	this.easyui_outJson(par);
		}

	/**
	 * 通过传入的userId得到顶级分行父类
 	 * @param userId
	 */
	@RequestMapping("/getParentOrg")
	public void selectParentOrgByUserId(@RequestParam("userId") String userId) {
		Organization organization = orgService.selectParentOrgByUserId(userId);
		this.easyui_outJson(organization);
	}
		 
	
}


