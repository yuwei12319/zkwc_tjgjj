package com.zhhr.service.imp;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.BaseFont;
import com.zhhr.dao.ZxTmDetailMapper;
import com.zhhr.entity.ZxTmDetail;
import com.zhhr.service.ZxReportsService;
@Service("zxReportsService")
public class ZxReportsServiceImpl implements ZxReportsService{
	@Resource
	private ZxTmDetailMapper zxTmDetailMapper;
	//测试整批换数脱敏
	public List<ZxTmDetail> dgDeseDetail() {
		return zxTmDetailMapper.selectDbG();
	}
	//ODS季度脱敏
	public List<ZxTmDetail> dg1DeseDetail() {
		// TODO Auto-generated method stub
		return zxTmDetailMapper.selectFileG();
	}
	//日常申请
	public List<ZxTmDetail> dg2DeseDetail() {
		// TODO Auto-generated method stub
		return zxTmDetailMapper.selectD();
	}	
	//汇总报表展现
	public List<ZxTmDetail> dgCollectDetail(){
		Calendar ca = Calendar.getInstance();
		String SQL=" select count(TM_TYPE) dbcount,TM_RESOURCE_INDEX tmResourceIndex,TM_TYPE tmType,sum(TM_TABLE) as filecount, case when TM_RESOURCE_INDEX='G' AND TM_TYPE='A' THEN 'ODS季度脱敏' "+
			"WHEN TM_RESOURCE_INDEX='G' AND TM_TYPE='C' THEN '测试整批换数' ELSE '日常开发测试' END tmeme,TM_STARTDATE applyTime,APPNO appno "+ 
			"FROM zx_tm_detail WHERE zx_tm_detail.TM_STARTDATE LIKE '%"+ ca.get(Calendar.YEAR) +"%' GROUP BY APPNO,TM_TYPE,TM_RESOURCE_INDEX,tmeme,TM_STARTDATE";
		List<ZxTmDetail> list = zxTmDetailMapper.dgCollectDetail(SQL);
		return list;
	};
	
	//导出详细报表展现
	public ByteArrayOutputStream exportDesc(Integer page,Integer page1,Integer page2,Integer rows) {
			ByteArrayOutputStream os = new ByteArrayOutputStream();
		try{
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			List<Map<Integer, String>> headers = new ArrayList<Map<Integer,String>>();
		    PdfFont titleFont = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H", false);
		    PdfFont cnFont = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H", false);	
		    
			Map<Integer, String> map = new HashMap<Integer, String>();//测试整批换数脱敏标头集合
			Map<Integer, String> map1 = new HashMap<Integer, String>();//ODS季度脱敏标头集合
			Map<Integer, String> map2 = new HashMap<Integer, String>();//日常申请标头集合
			map.put(0, "database:库");
			map.put(1, "sensitiveType:敏感字段类别数量");
			map.put(2, "sensitiveField:敏感字段数量");
			map.put(3, "tmTable:脱敏表数量");
			map.put(4, "tmStartdate:开始时间");
			map.put(5, "tmEnddate:结束时间");
			map.put(6, "time:总共用时");	
			map.put(7, "appno:申请单号");
			
			map1.put(0, "database:季度");
			map1.put(1, "sensitiveType:敏感字段类别数量");
			map1.put(2, "sensitiveField:敏感字段数量");
			map1.put(3, "tmTable:脱敏表数量");
			map1.put(4, "tmStartdate:开始时间");
			map1.put(5, "tmEnddate:结束时间");
			map1.put(6, "time:总共用时");	
			map1.put(7, "appno:申请单号");	
		
			map2.put(0, "database:脱敏类别");
			map2.put(1, "sensitiveType:敏感字段类别数量");
			map2.put(2, "sensitiveField:敏感字段数量");
			map2.put(3, "tmTable:脱敏表数量");
			map2.put(4, "tmStartdate:开始时间");
			map2.put(5, "tmEnddate:结束时间");
			map2.put(6, "time:总共用时");	
			map2.put(7, "appno:申请单号");	
				
			headers.add(map);	
			headers.add(map1);
			headers.add(map2);
			
			List<Map<String,String>> listMap = new ArrayList<Map<String,String>>();
			PageHelper.startPage(page, rows);
			List<ZxTmDetail> list = zxTmDetailMapper.selectDbG();			
			for(ZxTmDetail zxTmDetail:list){
				Map<String,String> datamap = new HashMap<String,String>();
				datamap.put("database", zxTmDetail.getDatabase());
				datamap.put("sensitiveType", Integer.toString(zxTmDetail.getSensitiveType()));
				datamap.put("sensitiveField",Integer.toString(zxTmDetail.getSensitiveField()));
				datamap.put("tmType", zxTmDetail.getTmType());
				datamap.put("tmTable", Integer.toString(zxTmDetail.getTmTable()));
				datamap.put("tmResourceIndex", zxTmDetail.getTmResourceIndex());
				datamap.put("tmStartdate", sdf.format(zxTmDetail.getTmStartdate()));
				datamap.put("tmEnddate", sdf.format(zxTmDetail.getTmEnddate()));
				datamap.put("appno", zxTmDetail.getAppno());
				datamap.put("time", Long.toString(zxTmDetail.getTmEnddate().getTime()-zxTmDetail.getTmStartdate().getTime()));
				listMap.add(datamap);
			}
			//测试整批换数脱敏
			PageInfo<Map<String,String>> pi = new PageInfo<Map<String,String>>(listMap);	
			
			
			
			PageHelper.startPage(page1, rows);
			List<ZxTmDetail> list1 = zxTmDetailMapper.selectFileG();
			List<Map<String,String>> listMap1 = new ArrayList<Map<String,String>>();
			for(ZxTmDetail zxTmDetail:list1){
				Map<String,String> datamap = new HashMap<String,String>();
				datamap.put("database", zxTmDetail.getDatabase());
				datamap.put("sensitiveType", Integer.toString(zxTmDetail.getSensitiveType()));
				datamap.put("sensitiveField",Integer.toString(zxTmDetail.getSensitiveField()));
				datamap.put("tmTable", Integer.toString(zxTmDetail.getTmTable()));
				datamap.put("tmType", zxTmDetail.getTmType());
				datamap.put("tmResourceIndex", zxTmDetail.getTmResourceIndex());
				datamap.put("tmStartdate", sdf.format(zxTmDetail.getTmStartdate()));
				datamap.put("tmEnddate", sdf.format(zxTmDetail.getTmEnddate()));
				datamap.put("appno", zxTmDetail.getAppno());
				datamap.put("time", Long.toString(zxTmDetail.getTmEnddate().getTime()-zxTmDetail.getTmStartdate().getTime()));
				listMap1.add(datamap);
			}		
			//ODS季度脱敏
			PageInfo<Map<String,String>> pi1 = new PageInfo<Map<String,String>>(listMap1);
			
			
			PageHelper.startPage(page2, rows);
			List<ZxTmDetail> list2 = zxTmDetailMapper.selectD();
			List<Map<String,String>> listMap2 = new ArrayList<Map<String,String>>();
			for(ZxTmDetail zxTmDetail:list2){
				Map<String,String> datamap = new HashMap<String,String>();
				datamap.put("database", zxTmDetail.getDatabase());
				datamap.put("sensitiveType", Integer.toString(zxTmDetail.getSensitiveType()));
				datamap.put("sensitiveField",Integer.toString(zxTmDetail.getSensitiveField()));
				datamap.put("tmTable", Integer.toString(zxTmDetail.getTmTable()));
				datamap.put("tmType", zxTmDetail.getTmType());
				datamap.put("tmResourceIndex", zxTmDetail.getTmResourceIndex());
				datamap.put("tmStartdate",  sdf.format(zxTmDetail.getTmStartdate()));
				datamap.put("tmEnddate", sdf.format(zxTmDetail.getTmEnddate()));
				datamap.put("appno", zxTmDetail.getAppno());
				datamap.put("time", Long.toString(zxTmDetail.getTmEnddate().getTime()-zxTmDetail.getTmStartdate().getTime()));
				listMap2.add(datamap);
			}		
			//日常申请
			PageInfo<Map<String,String>> pi2 = new PageInfo<Map<String,String>>(listMap2);
			
			
			
			PdfDocument pdfDocument = new PdfDocument(new PdfWriter(os));
			Document document = new Document(pdfDocument, PageSize.A4.rotate());//
			
			
			
			
			//测试整批换数脱敏PDF
			List<String> headersName = new ArrayList<String>();
			List<String> headersCode = new ArrayList<String>();			
			for(String s : headers.get(0).values()){
				headersName.add(s.split(":")[1]);
				headersCode.add(s.split(":")[0]);
			}		
			
			List<Map<String, String>> resultMap = pi.getList();
			if(resultMap!=null&&resultMap.size()>0){
				Table table = new Table(headers.get(0).size());
				for(String headerName:headersName){
					table.addHeaderCell(new Cell().add(new Paragraph(headerName).setFont(titleFont)));
				}
				
				try {
					for(Map<String, String> lineMap:resultMap){
						for(String key:headersCode){
							
							Object obj = lineMap.get(key);
							String val = obj==null?"":obj.toString();
							if(key.equals("time")){
								val = timeFormat(val);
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
			
			document.add(new Paragraph("\r\n"));
			
			//ODS季度脱敏PDF
			List<String> headersName1 = new ArrayList<String>();
			List<String> headersCode1 = new ArrayList<String>();			
			for(String s : headers.get(1).values()){
				headersName1.add(s.split(":")[1]);
				headersCode1.add(s.split(":")[0]);
			}		
			
			List<Map<String, String>> resultMap1 = pi1.getList();
			if(resultMap1!=null&&resultMap1.size()>0){
				Table table = new Table(headers.get(1).size());
				for(String headerName:headersName1){
					table.addHeaderCell(new Cell().add(new Paragraph(headerName).setFont(titleFont)));
				}
				
				try {
					for(Map<String, String> lineMap:resultMap1){
						for(String key:headersCode){
							
							Object obj = lineMap.get(key);
							String val = obj==null?"":obj.toString();
							if(key.equals("time")){
								val = timeFormat(val);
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
			
			
			document.add(new Paragraph("\r\n"));
			
			//日常申请PDF
			List<String> headersName2 = new ArrayList<String>();
			List<String> headersCode2 = new ArrayList<String>();			
			for(String s : headers.get(2).values()){
				headersName2.add(s.split(":")[1]);
				headersCode2.add(s.split(":")[0]);
			}		
			
			List<Map<String, String>> resultMap2 = pi2.getList();
			if(resultMap2!=null&&resultMap2.size()>0){
				Table table = new Table(headers.get(2).size());
				for(String headerName:headersName2){
					table.addHeaderCell(new Cell().add(new Paragraph(headerName).setFont(titleFont)));
				}
				
				try {
					for(Map<String, String> lineMap:resultMap2){
						for(String key:headersCode){
							
							Object obj = lineMap.get(key);
							String val = obj==null?"":obj.toString();
							if(key.equals("time")){
								val = timeFormat(val);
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
		}catch(Exception e){
			e.printStackTrace();
		}
		return os;
	};
	//导出脱敏汇总
	public ByteArrayOutputStream exportCollect(Integer page, Integer rows) {
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		try{
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			List<Map<Integer, String>> headers = new ArrayList<Map<Integer,String>>();
		    PdfFont titleFont = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H", false);
		    PdfFont cnFont = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H", false);	
		    Map<Integer, String> map = new HashMap<Integer, String>();//测试整批换数脱敏标头集合
		    map.put(0, "appno:申请单号");
		    map.put(1, "tmeme:脱敏主题");
		    map.put(2, "dbcount:整库数量");
		    map.put(3, "filecount:文件数量");
		    map.put(4, "applyTime:申请时间");
		    headers.add(map);
		    PageHelper.startPage(page, rows);
		    List<ZxTmDetail> list = this.dgCollectDetail(); 
			int dbCount = 0;
			int fileCount = 0;
			List<Map<String,String>> dataMap = new ArrayList<Map<String,String>>();
			for(ZxTmDetail zxTmDetail:list){
				Map<String,String> lineMap = new HashMap<String,String>();
				if(zxTmDetail.getTmType().equals("C")){
					 zxTmDetail.setFilecount("");
					 dbCount += Integer.parseInt(zxTmDetail.getDbcount());
				}
				if(zxTmDetail.getTmType().equals("A")){
					zxTmDetail.setDbcount("");
					fileCount += Integer.parseInt(zxTmDetail.getFilecount());
				}		
				lineMap.put("appno", zxTmDetail.getAppno());
				lineMap.put("tmeme", zxTmDetail.getTmeme());
				lineMap.put("dbcount", zxTmDetail.getDbcount());
				lineMap.put("filecount", zxTmDetail.getFilecount());
				String applyTime = zxTmDetail.getApplyTime().substring(0, zxTmDetail.getApplyTime().length()-2);
				lineMap.put("applyTime", applyTime);
				dataMap.add(lineMap);
			}
			PageInfo<Map<String,String>> pi = new PageInfo<Map<String,String>>(dataMap);
			
			
			PdfDocument pdfDocument = new PdfDocument(new PdfWriter(os));
			Document document = new Document(pdfDocument, PageSize.A4.rotate());//
			
			List<String> headersName = new ArrayList<String>();
			List<String> headersCode = new ArrayList<String>();			
			for(String s : headers.get(0).values()){
				headersName.add(s.split(":")[1]);
				headersCode.add(s.split(":")[0]);
			}		
			
			List<Map<String, String>> resultMap = pi.getList();
			if(resultMap!=null&&resultMap.size()>0){
				Table table = new Table(headers.get(0).size());
				for(String headerName:headersName){
					table.addHeaderCell(new Cell().add(new Paragraph(headerName).setFont(titleFont)));
				}
				
				try {
					for(Map<String, String> lineMap:resultMap){
						for(String key:headersCode){
							
							Object obj = lineMap.get(key);
							String val = obj==null?"":obj.toString();
							table.addCell(new Cell().add(new Paragraph(val).setFont(cnFont)));
						}
					}
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				document.add(table);
			}	
			document.add(new Paragraph("\r\n"));	
			Calendar a=Calendar.getInstance();
			String year = Integer.toString(a.get(Calendar.YEAR));
			String ret = "统计: "+ year +"年处理脱敏申请" +list.size()+"单 , " +"脱敏 :" +dbCount+"个整库" +"脱敏" +fileCount+"个文件";
			document.add(new Paragraph(ret).setFont(cnFont)); 			
			
			document.close();
		}catch(Exception e){
			e.printStackTrace();
		}
		return os;
	}	
	private String timeFormat(String time){
		if(time != null && !"".equals(time)){
			long secTime = Long.parseLong(time); //秒
			secTime = secTime/1000;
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
