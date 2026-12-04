package com.zhhr.controller.data;

import java.util.LinkedHashMap;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.DataManagerService;
import com.zhhr.vo.DataManager;
import com.zhhr.vo.DataUserManager;
import com.zhhr.vo.TableStructure;
import com.zhhr.vo.TableUserManager;
@Controller
@RequestMapping("/data/manager")
public class DataManagerController extends BaseController{
	
	private static final long serialVersionUID = 1L;
	@Resource
	private  DataManagerService dataManagerService;
	/**
	 * 分页查询
	 */
	@RequestMapping("/getDataManager")
	public void getDataManager(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true,defaultValue="") String conditions){
		try{

			PageHelper.startPage(page, rows);
			
			Users user = super.getLoginUser();
			List<SourceTargetDef> stdList = dataManagerService.getDabaseSourceTarget(user.getUserId());
			PageInfo<SourceTargetDef> ps = new PageInfo<SourceTargetDef>(stdList);
			
		//	conditions = conditions==null?conditions:conditions.replace("_","\\_");
			
			List<DataManager> dataManagerList = dataManagerService.getDataManager(stdList,conditions);
			PageInfo<DataManager> pi = new PageInfo<DataManager>(dataManagerList);
			this.easyui_outPageJsonByMsg(pi.getList(), ps.getTotal(),"",null);			
		}catch(Exception e){
			e.printStackTrace();
		}
	}
	
	/**
	 * 获取用户表空间
	 */
	@RequestMapping("getDataUser")
	public void getDataUser(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true,defaultValue="")String sourceTargetId){
		
		List<DataUserManager> dataUserManagerList = dataManagerService.getDataUser(sourceTargetId);
		this.easyui_outPageJsonByMsg(dataUserManagerList, dataUserManagerList.size(),"",null);			
	}
	/**
	 * 数据表
	 * @param page
	 * @param rows
	 * @param sourceTargetId
	 * @param userName
	 */
	@RequestMapping("getDataTable")
	public void getDataTable(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true,defaultValue="")String sourceTargetId,
			@RequestParam(required=true,defaultValue="")String userName){
		
		List<TableUserManager> tableUserManager = dataManagerService.getDataTable(sourceTargetId,userName); 
		this.easyui_outPageJsonByMsg(tableUserManager, tableUserManager.size(),"",null);		
	}
	
	/**
	 * 表结构
	 * @param page
	 * @param rows
	 * @param sourceTargetId
	 * @param tableName
	 * @param tableUser
	 */
	@RequestMapping("getTableStructure")
	public void getTableStructure(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true,defaultValue="")String sourceTargetId,
			@RequestParam(required=true,defaultValue="")String tableName,
			@RequestParam(required=true,defaultValue="")String tableUser){
		
		List<TableStructure> tableStructureList = 
			dataManagerService.getTableStructure(sourceTargetId,tableName,tableUser);
		
		this.easyui_outPageJsonByMsg(tableStructureList, tableStructureList.size(),"",null);	
	}
	
	/**
	 * 样本
	 */
	@RequestMapping("getTableSample")
	public void getTableSample(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true,defaultValue="")String sourceTargetId,
			@RequestParam(required=true,defaultValue="")String tableName,
			@RequestParam(required=true,defaultValue="")String tableUser){
		
		List<LinkedHashMap<String, String>> tableSampleList = dataManagerService.getTableSample(sourceTargetId,tableName,tableUser);
		
		this.easyui_outPageJsonByMsg(tableSampleList, tableSampleList.size(),"",null);	
	}
}
