package com.zhhr.controller.conf;

import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.entity.WhiteList;
import com.zhhr.service.Temple;
import com.zhhr.service.WhiteListService;
import com.zhhr.service.imp.WhiteListServiceImpl;
import com.zhhr.vo.ScanResultsBean;

@Controller 
@RequestMapping("/whiteList")
public class WhiteListController extends BaseController{
	
	private static Logger logger = Logger.getLogger(WhiteListController.class);  

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	@Resource
	private WhiteListService whiteListService;
	@Resource
	private Temple temple;
	@Resource
	private WhiteListServiceImpl whiteListServiceImpl;

	 //查询扫描结果(分页)
	  @RequestMapping("/getScanConfResult")
	  public void getScanConfResult(
			  @RequestParam(required=true,defaultValue="1") Integer page,
			  @RequestParam(required=true,defaultValue="10") Integer rows,
			  @ModelAttribute("scanResultsBean")ScanResultsBean scanResultsBean){
		  PageHelper.startPage(page, rows);
		  List<ScanResultsBean> lists=whiteListService.getScanConfResult(scanResultsBean);
		  PageInfo<ScanResultsBean> pi=new PageInfo<ScanResultsBean>(lists);
		  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	  }
	  
	  //删除及批量删除扫描结果
	  @RequestMapping("/delScanResults")
	  public void delScanResults(@RequestParam(required=true)String ids){
		  int num=whiteListService.delScanResults(ids);
		  if(num>0){
			  this.easyui_outJsonByMsg("删除成功");
		  }else{
			  this.easyui_outJsonByErrorMsg("删除失败");
		  }
	  }
	  
	  //同步到白名单
	  @RequestMapping("/synchronization")
	  public void synchronization(@RequestParam(required=true)String scanTaskId){
		  int num=whiteListService.synchronization(scanTaskId);
		  if(num>0){
			  this.easyui_outJsonByMsg("同步成功");
		  }else{
			  this.easyui_outJsonByErrorMsg("同步失败");
		  }
	  }
	  
	  //从白名单取数
	  @RequestMapping("/getDataFromWhiteList")
	  public void getDataFromWhiteList(@RequestParam(required=true)String scanTaskId){
		  int num=whiteListService.getDataFromWhiteList(scanTaskId);
		  if(num>0){
			  this.easyui_outJsonByMsg("同步成功");
		  }else if(num==-2){
			  this.easyui_outJsonByErrorMsg("同步的数据量为空！请检查表用户是否在白名单中存在");
		  }else{
			  this.easyui_outJsonByErrorMsg("同步失败");
		  }
	  }
	  
	//保存编辑的扫描结果
	  @RequestMapping("updateScanResult")
	  public void updateScanResult(@ModelAttribute("whiteList")WhiteList whiteList){
		  Users user=(Users) this.session.getAttribute("user");
		  whiteList.setLastUpdateDate(new Date());
		  whiteList.setLastUpdatedBy(user.getUserId());
		  int num=whiteListService.updateScanResult(whiteList);
		  if(num==1){
			  this.easyui_outJsonByMsg("修改成功");
		  }else{
			  this.easyui_outJsonByErrorMsg("修改失败");
		  }
	  }
	
}
