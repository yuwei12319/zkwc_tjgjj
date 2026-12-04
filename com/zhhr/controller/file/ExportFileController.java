/**
 * 
 */
package com.zhhr.controller.file;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import com.zhhr.controller.BaseController;
import com.zhhr.service.ExportFileService;
import com.zhhr.service.imp.ExportFileServiceImpl;
import com.zhhr.vo.ExportFIleBean;

/**
 * @author ibelieve
 * @date 2017-3-1 上午09:47:09
 */
@Controller
@RequestMapping("/sys/export")
public class ExportFileController extends BaseController{

	private Logger logger = Logger.getLogger(ExportFileController.class);
	@Resource
	private ExportFileService exportFileService;
	
	@RequestMapping("/exportFile")
	public void exportFile(ExportFIleBean exportFileBean){
		
		int num = exportFileService.exportFile(exportFileBean);
		if(num == 1){
			this.easyui_outJsonByMsg("文件导出成功!");
		}else if(num == -1){
			this.easyui_outJsonByErrorMsg("文件路径不存在!");
		}else{
			this.easyui_outJsonByErrorMsg("文件导出失败!");
		}
	}
}
