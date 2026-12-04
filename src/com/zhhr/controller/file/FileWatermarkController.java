package com.zhhr.controller.file;

import java.io.File;
import java.util.List;

import javax.annotation.Resource;


import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.entity.WatermarkFileAttr;
import com.zhhr.service.FileWatermarkService;

/***
 * 
 * @author wm
 * @since2018/
 *
 */
@Controller
@RequestMapping("file/watermark")
public class FileWatermarkController extends BaseController {

	private static final long serialVersionUID = 1L;

	private static Logger logger = Logger.getLogger(FileWatermarkController.class);  
	
	@Resource
	private FileWatermarkService fileWatermarkService;
	
	@RequestMapping("playWatermark")
	public  void playWatermark(String fileType,String filePath){

		File file = new File(filePath);  
		// 判断路径是否存在
		 if(file.exists()){
				//判断路径是否已经打过水印
			Boolean isPlayWatermark= fileWatermarkService.isPlayWatermark(filePath);
			
			 if(isPlayWatermark){
				 this.easyui_outJsonByErrorMsg(String.format("文件路径[%s]已经打过水印！"+filePath));  
				 logger.warn(String.format("文件路径[%s]已经打过水印！"+filePath));
			 }else{
					Users user = (Users) this.session.getAttribute("user");
					String userId=user.getUserId();
				 fileWatermarkService.playWatermark(file,fileType.trim(),userId) ;
			 }

		 }else{
			 this.easyui_outJsonByErrorMsg(String.format("[%s]文件路径不存在!"+filePath));
			 logger.warn(String.format("文件路径[%s]已经打过水印！"+filePath));
		 }    
	}
	/***
	 * 
	 * @param page
	 * @param rows
	 * @param scanPath
	 */
	@RequestMapping("/getWatermarkFile")
	public void getWatermarkFile(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true) String startFileCreationDate,
			@RequestParam(required=true) String endFileCreationDate,
			@RequestParam(required=false,defaultValue="") String fileName,
			@RequestParam(required=false,defaultValue="") String fileCreationDate,
			@RequestParam(required=false,defaultValue="") String fileLastmodified,
			@RequestParam(required=false,defaultValue="") String fileLength,
			@RequestParam(required=false,defaultValue="") String fileDept
	){	
		//分页回显
		PageHelper.startPage(page, rows);
		List<WatermarkFileAttr> list = fileWatermarkService.getWatermarkFile(startFileCreationDate,endFileCreationDate,fileName,fileCreationDate,fileLastmodified,fileLength,fileDept);
		PageInfo<WatermarkFileAttr> pi = new PageInfo<WatermarkFileAttr>(list);
		
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}

}