package com.zhhr.controller.reports;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;

import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import sun.misc.BASE64Decoder;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.border.DashedBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.property.TextAlignment;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.service.ExportReportService;
import com.zhhr.util.ExcelUtil;


@Controller 
@RequestMapping("/reports/exports")
public class ExportReportController extends BaseController {
	
	@Resource
	private ExportReportService exportReportService;
	
	/**
	 * 模版使用占比
	 * @param startDate
	 * @param endDate
	 * @throws Exception 
	 */
	@RequestMapping("/exportsExcel")
	public void exportsExcel(@RequestParam(required=false) String page,
			@RequestParam(required=false,defaultValue="10") String rows,
			@RequestParam(required=true) String barImg,
			@RequestParam(required=true) String pieImg,
			@RequestParam(required=false) String startDate,
			@RequestParam(required=false) String endDate,
			@RequestParam(required=false) String type) throws Exception {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
		Map<String,Object> params = new HashMap<String,Object>();
		
		File[] f = new File[2];
		String path = request.getSession().getServletContext().getRealPath("/exports");
		
		Calendar calendar = Calendar.getInstance();   
		params.put("userId", user.getUserId());
		//如果没有时间则默认取当前月
		if(startDate == null || "".equals(startDate)){
			calendar.set(Calendar.DAY_OF_MONTH, 1);  
			params.put("startDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", startDate);
		}
		//如果没有时间则默认取当前月
		if(endDate == null || "".equals(endDate)){
			calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));  
			params.put("endDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", endDate);
		}
		barImg = barImg.replaceAll(" ", "+");
		pieImg = pieImg.replaceAll(" ", "+");
		Map<Integer, String> headers = new HashMap<Integer,String>();
		StringBuffer title = new StringBuffer();
		if(!type.equals("taskInfo")&&!type.equals("desensDetail")){
			PageHelper.startPage(Integer.parseInt(page), Integer.parseInt(rows));
		}
		PageInfo<Map<String, Object>> pageInfo = exportReportService.exportsExcel(title,headers, params, type);
		
		f[0] = decodeBase64(barImg,path);
		f[1] = decodeBase64(pieImg,path);
		ExcelUtil.exportImage2Excel(title.toString(), headers, pageInfo.getList(), f, UUID.randomUUID().toString()+".xls", response);
	}
	
	@RequestMapping("/exportsPdf")
	public void exportsPdf(@RequestParam(required=false) String page,
			@RequestParam(required=false,defaultValue="10") String rows,
			@RequestParam(required=true) String barImg,
			@RequestParam(required=true) String pieImg,
			@RequestParam(required=false) String startDate,
			@RequestParam(required=false) String endDate,
			@RequestParam(required=false) String type) throws Exception {
		Users user = (Users)session.getAttribute("user");
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd"); 
		Map<String,Object> params = new HashMap<String,Object>();
		
//		File[] f = new File[2];
//		String path = request.getSession().getServletContext().getRealPath("/pdf");
		Calendar calendar = Calendar.getInstance();   
		params.put("userId", user.getUserId());
		//如果没有时间则默认取当前月
		if(startDate == null || "".equals(startDate)){
			calendar.set(Calendar.DAY_OF_MONTH, 1);  
			params.put("startDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", startDate);
		}
		//如果没有时间则默认取当前月
		if(endDate == null || "".equals(endDate)){
			calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));  
			params.put("endDate", sdf.format(calendar.getTime()));
		}else{
			params.put("startDate", endDate);
		}
		barImg = barImg.replaceAll(" ", "+");
		pieImg = pieImg.replaceAll(" ", "+");
		
		Map<Integer, String> headers = new HashMap<Integer,String>();
		
		StringBuffer title = new StringBuffer();
		if(!type.equals("taskInfo")&&!type.equals("desensDetail")){
			PageHelper.startPage(Integer.parseInt(page), Integer.parseInt(rows));
		}
		List<String> headersName = new ArrayList<String>();
		List<String> headersCode = new ArrayList<String>();
		PageInfo<Map<String, Object>> pageInfo = exportReportService.exportsPdf(title,headers, params, type);
		if(type.equals("taskInfo")){
			List<Map<String,Object>> list = pageInfo.getList();
			for(Map<String,Object> map:list){
				map.put("username", user.getUserLogin());
			}
		}
		for(String s : headers.values()){
			headersName.add(s.split(":")[1]);
			headersCode.add(s.split(":")[0]);
		}
		response.setContentType("application/pdf");		
		ServletOutputStream sos = response.getOutputStream();
		
		response.setHeader("Content-disposition", "attachment;filename=AuditReport.pdf");	
		
	    PdfFont titleFont = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H", false);
	    PdfFont cnFont = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H", false);
	    
	    ByteArrayOutputStream os = new ByteArrayOutputStream();
		PdfDocument pdfDocument = new PdfDocument(new PdfWriter(os));
		Document document = new Document(pdfDocument, PageSize.A4.rotate());//
		
		Table imgTable = new Table(2);
		
		Image img1 = new Image(ImageDataFactory.create(parseImgBase64Data(barImg))).setTextAlignment(TextAlignment.CENTER);
		img1.setWidthPercent(100f);
		
		Image img2 = new Image(ImageDataFactory.create(parseImgBase64Data(pieImg))).setTextAlignment(TextAlignment.CENTER);
		img2.setWidthPercent(100f);
//		String st = title.toString();
//		String barTitle = st.split(":")[0];
//		String pieTitle = st.split(":")[1];
		//imgTable.addHeaderCell(new Cell().add(new Paragraph(barTitle)).setFont(titleFont).setTextAlignment(TextAlignment.LEFT).setBorder(new DashedBorder(com.itextpdf.kernel.color.Color.GRAY,0.1f)));
		//imgTable.addHeaderCell(new Cell().add(new Paragraph(pieTitle)).setFont(titleFont).setTextAlignment(TextAlignment.LEFT).setBorder(new DashedBorder(com.itextpdf.kernel.color.Color.GRAY,0.1f)));
		imgTable.addCell(new Cell().add(img1).setBorder(new DashedBorder(com.itextpdf.kernel.color.Color.GRAY,0.1f)));
		imgTable.addCell(new Cell().add(img2).setBorder(new DashedBorder(com.itextpdf.kernel.color.Color.GRAY,0.1f)));

		document.add(imgTable);
		document.add(new Paragraph("\r\n"));
		SimpleDateFormat sf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		List<Map<String, Object>> resultMap = pageInfo.getList();
		if(resultMap!=null&&resultMap.size()>0){
			Table table = new Table(headersName.size());
			for(String headerName:headersName){
				table.addHeaderCell(new Cell().add(new Paragraph(headerName).setFont(cnFont)));
			}
			
			try {
				for(Map<String, Object> lineMap:resultMap){
					for(String key:headersCode){
						
						Object obj = lineMap.get(key);
						String val = obj==null?"":obj.toString();
						if(key.equals("CONSUMING")){
							val = timeFormat(val);
						}else if((key.equals("START_DATE") || key.equals("END_DATE")) && !"".equals(val)){
							Date date = sf.parse(val);
							val = sf.format(date);
						}
						table.addCell(new Cell().add(new Paragraph(val).setFont(cnFont)));
					}
				}
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			document.add(table);
		}
		
		
		document.close();
		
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
	
	/**
	 * 解析图片编码
	 * @param base64Data
	 * @return
	 * @throws IOException
	 */
	private byte[] parseImgBase64Data(String base64Data) throws IOException{
		if(StringUtils.isEmpty(base64Data)){
			return null;
		}
		base64Data = base64Data.split(",")[1];
		BASE64Decoder decoder = new BASE64Decoder();
		byte[] b = decoder.decodeBuffer(base64Data);
		// 处理数据
		for (int i = 0; i < b.length; ++i) {
			if (b[i] < 0) {
				b[i] += 256;
			}
		}
		return b;
	}
	
	/** 
	 * 解析base64，返回图片所在路径 
	 * @param base64Info 
	 * @return 
	 */  
	private File decodeBase64(String base64Info, String filePath){  
	    if(StringUtils.isEmpty(base64Info)){  
	        return null;  
	    }  
	    BASE64Decoder decoder = new BASE64Decoder();  
	    String[] arr = base64Info.split("base64,");           
	    // 数据中：data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAABI4AAAEsCAYAAAClh/jbAAA ...  在"base64,"之后的才是图片信息  
	    File dir = new File(filePath);
	    if(!dir.exists()){
	    	dir.mkdirs();
	    }
	    String picPath = filePath+ "/"+ UUID.randomUUID().toString() +".png";  
	    File f = new File(picPath);
	    try {  
	        byte[] buffer = decoder.decodeBuffer(arr[1]);  
	        OutputStream os = new FileOutputStream(f);  
	        os.write(buffer);  
	        os.close();  
	    } catch (IOException e) {  
	        throw new RuntimeException();  
	    }  
	      
	    return f;  
	}  
	
	/**
	 * 李果文添加
	 * 秒转时间
	 */
	private String timeFormat(String time){
		if(time != null && !"".equals(time)){
			long secTime = Long.parseLong(time); //秒
			long minTime = 0L; //分
			long hrTime = 0L; //小时
			if( secTime> 60) {
				minTime = (secTime/60);
				secTime = (secTime%60);
				if(minTime > 60) {
					hrTime = minTime/60;
					minTime = minTime%60;
	            }
			}
	        String result = Long.toString(secTime)+"秒";
	        if(minTime > 0) {
	        	result = Long.toString(minTime)+"分"+result;
	        }
	        if(hrTime > 0) {
	        	result = Long.toString(hrTime)+"小时"+result;
	        }
	        return result;
		}else{
			return "";
		}
	}
}
