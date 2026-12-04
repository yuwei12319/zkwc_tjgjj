package com.zhhr.controller.sys;

import java.io.DataInput;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Dictionary;
import com.zhhr.entity.Users;
import com.zhhr.service.DictionaryService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.UUIDUtil;

@Controller
@RequestMapping("/sys/dict")
public class DictionaryController extends BaseController {
	private static Logger logger = Logger.getLogger(DictionaryController.class);  
	private static final long serialVersionUID = -2090933477835870700L;
	@Resource
	private DictionaryService dictionaryService;

	// 分页查询父节点系统字典参数
	@RequestMapping("/getParentPage")
	public void getParentPage(
			@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = false,defaultValue="") String search)
			throws IOException {
		reloadDict();
		PageHelper.startPage(page, rows);
		
		  try {
			  search = java.net.URLDecoder.decode(search,"UTF-8");
			//	logger.info(">.colName=:"+colName);
			} catch (UnsupportedEncodingException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				 this.easyui_outJsonByErrorMsg("样本查询异常！");
				  return;
			}
			
			
		search = search==null?search:search.replace("_","\\_");
		List<Dictionary> list = dictionaryService.getParentPage(search.trim());
		PageInfo<Dictionary> pi = new PageInfo<Dictionary>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}

	// 添加父节点系统字典参数
	@RequestMapping("/addParent")
	public void addParent(Dictionary dict) {
		//查看是否存在该含义的父节点
		int num = dictionaryService.getParentValueNum(dict.getName());
		if (num > 0) {
			this.easyui_outJsonByErrorMsg("字典值类型已存在,请重新输入");
			return;
		}
		//查看是否存在该代码的父节点
		int num2=dictionaryService.getParentCodeNum(dict.getCode());
		if (num2 > 0) {
			this.easyui_outJsonByErrorMsg("代码已存在,请重新输入");
			return;
		}
		//从session获取用户
		Users user = (Users) this.session.getAttribute("user");
		dict.setEnabledFlag("0");
		dict.setId(UUIDUtil.getUUID());
		dict.setParentId("-1");
		dict.setStartDateActive(new Date());
		dict.setCreatedBy(user.getUserId());// 创建人
		dict.setCreationDate(new Date());
		dict.setLastUpdateDate(new Date());
		int flag = dictionaryService.saveDictionary(dict);
		if (1 == flag) {
			this.easyui_outJsonByMsg("添加成功");
		} else {
			this.easyui_outJsonByErrorMsg("添加失败");

		}
		reloadDict();
	}

	// 回显父节点系统参数
	@RequestMapping("/selectParentById")
	public void selectParentById(
			@RequestParam(required = true, defaultValue = "") String id) {
		Dictionary dict = dictionaryService.selectByPrimaryKey(id);
		this.easyui_outJson(dict);

	}

	// 修改子/父节点系统参数
	@RequestMapping("/updateByPrimaryKeySelective")
	public void updateByPrimaryKeySelective(Dictionary dict) {
		//从session获取用户
		Users user = (Users) this.session.getAttribute("user");
		dict.setLastUpdateDate(new Date());
		dict.setLastUpdatedBy(user.getUserId());
		int flag = dictionaryService.updateByPrimaryKeySelective(dict);
		if(flag==1){
			this.easyui_outJsonByMsg("更新成功");
		}else{
			this.easyui_outJsonByErrorMsg("更新失败");
		}
		reloadDict();
	}

	// 删除
	@RequestMapping("/deleteByPrimaryKey")
	public void deleteByPrimaryKey(
			@RequestParam(required = true) String ids) {
		//删除对应子节点数据
		dictionaryService.deleteByParentId(ids);
		//删除父节点数据
		int flag = dictionaryService.deleteByPrimaryKey(ids);
		if(flag>0){
			this.easyui_outJsonByMsg("删除成功");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败");
		}
		reloadDict();
	}
	
	//子项字典参数查询
	@RequestMapping("/getPageByParentId")
	public void getPageByParentId(
			@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required=true)String parentId){
		reloadDict();
		PageHelper.startPage(page,rows);
		List<Dictionary> dicts=dictionaryService.getPageByParentId(parentId);
		PageInfo<Dictionary> pi=new PageInfo<Dictionary>(dicts);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", null);
	}

	//子项字典参数添加
	@RequestMapping("/addDict")
	public void addDict(Dictionary dict){
		//查看是否存在该含义的子节点
		int _num = dictionaryService.getNameNum(dict.getParentId(),dict.getName());
		if (_num > 0) {
			this.easyui_outJsonByErrorMsg("字典值类型已存在,请重新输入");
			return;
		}
		//查看是否存在对应的子节点的代码
		int num=dictionaryService.getCodeNum(dict.getParentId(),dict.getCode());
		if(num>0){
			this.easyui_outJsonByErrorMsg("已存在该代码,请重新输入!");
			return;
		}
		//查看是否存在对应的子节点的含义
		int num2=dictionaryService.getValueNum(dict.getParentId(),dict.getValue());
		if(num2>0){
			this.easyui_outJsonByErrorMsg("已存在该含义,请重新输入");
			return;
		}
		//从session获取用户
		Users user = (Users) this.session.getAttribute("user");
		dict.setId(UUIDUtil.getUUID());
		dict.setCreatedBy(user.getUserId());
		dict.setCreationDate(new Date());
		dict.setStartDateActive(new Date());
		//添加
		int count = dictionaryService.saveDictionary(dict);
		if(count==1){
			this.easyui_outJsonByMsg("添加成功");
		}else{
			this.easyui_outJsonByErrorMsg("添加失败");
		}
		reloadDict();
	}
	
	//子项删除
	@RequestMapping("/deleteDictByPrimaryKey")
	public void deleteDictByPrimaryKey(@RequestParam(required=true)String ids){
		int num=dictionaryService.deleteDictByPrimaryKey(ids);
		if(num>0){
			this.easyui_outJsonByMsg("删除成功");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败");
		}
		reloadDict();
	}
	
	//查询系统字典参数(下拉菜单版)
	@RequestMapping("/getdictByParentCode")
	public void getdictByParentCode(String code){
	//	reloadDict();
		//根据父节点code查询子节点数据
		
		//logger.info("code=:"+code);
		
		//logger.info("DictUtil.dicMap=:"+DictUtil.dicMap.toString());
		
		Map<String, String> map = DictUtil.dicMap.get(code);
		if(null == map){
			logger.error("code=:"+code+"数据字典为空！");
			//响应到客户端
			this.easyui_outJsonList(null);
		}else{
			List<Map<String, String>> list = DictUtil.mapToList(map);
			//响应到客户端
			this.easyui_outJsonList(list);
		}
		
	}
	
	//查询系统字典参数(表单替换版)
	@RequestMapping("/getDict")
	public void getDict(String code){
	//	reloadDict();
		//根据父节点code查询子节点数据
		Map<String, String> map = DictUtil.dicMap.get(code);
		this.easyui_outJson(map);
	}
	
	//重读配置
	@RequestMapping("/reloadDict")
	public void reloadDict(){
		try {
			DictUtil.setList();
			//this.easyui_outJsonByMsg("重读配置成功");
		} catch (Exception e) {	
			//this.easyui_outJsonByErrorMsg("重读配置失败");
			e.printStackTrace();
		}
	}
	//子项字典参数查询  0517 qsf
	@RequestMapping("/getModeByDatabaseName")
	public void getModeByDatabaseName(@RequestParam(required=true)String dataBaseName){
		String code = LoginSecurityValiUtil.getParentId(dataBaseName);
		Map<String, String> map = DictUtil.dicMap.get(code);
		List<Map<String, String>> list = DictUtil.mapToList(map);
		this.easyui_outJsonList(list);
	}

	/**
	 * 根据父节点code查询子节点详情
	 * @param code
	 */
	@RequestMapping("/getdictDetailByParentCode")
	public void getdictDetailByParentCode(String code){
		List<Dictionary> dicts = DictUtil.getdictDetailByParentCode(code);
		this.easyui_outJsonList(dicts);
	}
}
