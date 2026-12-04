package com.zhhr.controller.task;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.preview.ColumnMaskCompareThread;
import com.zhhr.controller.BaseController;
import com.zhhr.service.TableColumnsTaskService;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.TableColumnTaskBean;
@Controller 
@RequestMapping("/task/column")
public class TableColumnsTaskController  extends BaseController{

	private static final long serialVersionUID = 3011648767447624050L;
	@Resource
	private TableColumnsTaskService tableColumnsTaskService;
	
	@RequestMapping("getTableColumnsTaskListByTableId")
	public void getTableColumnsTaskListByTableId(@RequestParam(required=true,defaultValue="") String tableId){
		
		List<TableColumnTaskBean> list = new ArrayList();
	  
		String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");
		if("MSMODEL".equals(dealModel)){
			list = tableColumnsTaskService.getTableColumnsTaskBeanListMsByTableId(tableId);
		}else{
			
			String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");

			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				list = tableColumnsTaskService.getXmlTableColumnsTaskBeanListByTableId(tableId);
			}else{
				list = tableColumnsTaskService.getTableColumnsTaskBeanListByTableId(tableId);
			}
			
			
			
		}
		this.easyui_outJsonList(list);
	}
	
	@RequestMapping("modColumnStatus")
	public void modColumnStatus(@RequestParam(required=true,defaultValue="") String columnId,
			@RequestParam(required=true,defaultValue="") String status){
		
	  int flag = tableColumnsTaskService.modColumnStatus(columnId,status);
	}
	
	@RequestMapping("compareCol")
	public void compareCol(@RequestParam(required=true)String tableId,@RequestParam(required=true)String columnId){
		try {
			ColumnMaskCompareThread compareThread = new ColumnMaskCompareThread(tableId,columnId);
			compareThread.mask();
			List<?> list = compareThread.getList();
			this.easyui_outPageJsonByMsg(list, list.size(),"","yyyy-MM-dd HH:mm:ss");
		} catch (Exception e) {
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("获取列信息错误!");
		}
	}
	
	@RequestMapping("checkCompare")
	public void checkCompare(@RequestParam(required=true)String tableId){
		String msg = tableColumnsTaskService.checkCompare(tableId);
		if(null==msg){
			this.easyui_outJsonByMsg("ok");
		}else{
			this.easyui_outJsonByErrorMsg(msg);
		}
	}
}
