package com.zhhr.controller.reports;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ZxTmDetail;
import com.zhhr.service.ZxReportsService;
@Controller 
@RequestMapping("/zx/reports")
public class ZxReportsController extends BaseController {
	@Resource 
	private ZxReportsService zxReportsService;
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	
	//测试整批换数脱敏
	@RequestMapping("/dgDeseDetail")
	public void dgDeseDetail(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows){
		
		PageHelper.startPage(page, rows);
		List<ZxTmDetail> list = zxReportsService.dgDeseDetail();
		PageInfo<ZxTmDetail> pi = new PageInfo<ZxTmDetail>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	//ODS季度脱敏
	@RequestMapping("/dg1DeseDetail")
	public void dg1DeseDetail(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows){
		
		PageHelper.startPage(page, rows);
		List<ZxTmDetail> list = zxReportsService.dg1DeseDetail();
		PageInfo<ZxTmDetail> pi = new PageInfo<ZxTmDetail>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	//日常申请
	@RequestMapping("/dg2DeseDetail")
	public void dg2DeseDetail(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows){
		
		PageHelper.startPage(page, rows);
		List<ZxTmDetail> list = zxReportsService.dg2DeseDetail();
		PageInfo<ZxTmDetail> pi = new PageInfo<ZxTmDetail>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	//汇总报表展现
	@RequestMapping("/dgCollectDetail")
	public void dgCollectDetail(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows){
		
		PageHelper.startPage(page, rows);
		List<ZxTmDetail> list = zxReportsService.dgCollectDetail();
		PageInfo<ZxTmDetail> pi = new PageInfo<ZxTmDetail>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}	
	
	//导出详细报表展现
	@RequestMapping("/exportDesc")
	public void exportDesc(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="1") Integer page1,
			@RequestParam(required=true,defaultValue="1") Integer page2,
			@RequestParam(required=true,defaultValue="10") Integer rows) throws IOException{
		
		response.setContentType("application/pdf");		
		ServletOutputStream sos = response.getOutputStream();
		
		ByteArrayOutputStream os = zxReportsService.exportDesc(page,page1,page2,rows);
		
		response.setHeader("Content-disposition", "attachment;filename=AuditReport.pdf");	
	    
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
	//导出汇总报表展现
	@RequestMapping("/exportCollect")	
	public void exportCollect(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows) throws IOException{
		
		response.setContentType("application/pdf");		
		ServletOutputStream sos = response.getOutputStream();
		
		ByteArrayOutputStream os = zxReportsService.exportCollect(page,rows);
		
		response.setHeader("Content-disposition", "attachment;filename=AuditReport.pdf");	
	    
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
	@RequestMapping("/statis")	
	public void statis(){
		List<ZxTmDetail> list = zxReportsService.dgCollectDetail();
		int dbCount = 0;
		int fileCount = 0;
		for(ZxTmDetail zxTmDetail:list){
			if(zxTmDetail.getTmType().equals("C")){
				 dbCount += Integer.parseInt(zxTmDetail.getDbcount());
			}
			if(zxTmDetail.getTmType().equals("A")){
				fileCount += Integer.parseInt(zxTmDetail.getFilecount());
			}			
		}
		Calendar a=Calendar.getInstance();
		String year = Integer.toString(a.get(Calendar.YEAR));
		String ret = year +"年处理脱敏申请：" +list.size()+"单 ，" +"脱敏整库：" +dbCount+"个  ，" +"脱敏文件：" +fileCount+"个";
		this.easyui_outJsonByMsg(ret);
	}
}
