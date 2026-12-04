package com.zhhr.controller.file;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;

import org.apache.hadoop.hdfs.server.namenode.status_jsp;
import org.apache.hadoop.hive.metastore.api.ThriftHiveMetastore.Processor.list_privileges;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import plugin.util.JsonUtil;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.TableTask;
import com.zhhr.service.ZxFileCompareService;
@Controller
@RequestMapping("/zx")
public class ZxFileCompareController extends BaseController{
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	@Resource
	private ZxFileCompareService zxFileCompareService;
	
	@RequestMapping("/fileTask")
	public void fileTask(){
		List<Map<String,String>> list = zxFileCompareService.fileTask();
		this.easyui_outJsonList(list);
	}
	@RequestMapping("/fileName")
	public void fileName(@RequestParam(required=true,defaultValue="")String taskId){
		
		List<Map<String,String>> listMap= zxFileCompareService.fileNameMax5(taskId);
		this.easyui_outJsonList(listMap);
	}
	

	/**
	 * 文件比较
	 * @return
	 * @throws IOException 
	 */
	@RequestMapping("/fileCompare")
	public void zxFileCompare(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true,defaultValue="10")String taskId,
			@RequestParam(required=true,defaultValue="10")String fileName,
			HttpServletResponse resp) throws IOException{
		
		List<Map<String, List<LinkedHashMap <String, String>>>> compareList = 
				zxFileCompareService.zxFileCompare(taskId,fileName);//比较list
		//this.easyui_outJsonByMsg(jsonstr(compareList));
		resp.getWriter().write(JsonUtil.toJson(compareList));
	}
}
