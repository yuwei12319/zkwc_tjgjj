package com.zhhr.controller.reports;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.service.TaskDetailReportsService;
/**
 * @author Administrator
 *
 */
@Controller 
@RequestMapping("/task/detail")
public class TaskDetailReportsController extends BaseController{

	private static Logger logger = Logger.getLogger(TaskDetailReportsController.class);  
	
	private static final long serialVersionUID = -1865136073382067029L;
	
	@Resource
	private TaskDetailReportsService taskDetailReportsService;
	
	@RequestMapping("/getTaskPage")
	public void getTaskPage(
			@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String enforceStartDate,
			@RequestParam(required = true, defaultValue = "") String enforceEndDate
		) {
		PageHelper.startPage(page, rows);
		Users user = super.getLoginUser();
		PageInfo<Map<String,Object>> pi = taskDetailReportsService.getTaskPage(enforceStartDate, enforceEndDate,
				user.getUserId());
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "","yyyy-MM-dd HH:mm:ss");

	}
	
	//导出PDF
	@RequestMapping("/exportTaskDetailPdf")
	public void exportTaskDetailPdf(@RequestParam(required = true)String[] ids) throws IOException{
		response.setContentType("application/pdf");		
		ServletOutputStream sos = response.getOutputStream();
		
		ByteArrayOutputStream os = taskDetailReportsService.exportTaskDetailPdf(ids);
		response.setHeader("Content-disposition", "attachment;filename=TaskDetailReport.pdf");	
	    
		java.io.InputStream fis = null;
		byte[] buffer = new byte[1024*1024];		
		fis = new ByteArrayInputStream(os.toByteArray());
		int readBytes = -1;
		while((readBytes = fis.read(buffer, 0, 1024*1024)) != -1){
			sos.write(buffer, 0, 1024*1024);
		}
		response.setContentLength(fis.available());
		os.close();
		sos.close();
		fis.close();	    
	}
}
