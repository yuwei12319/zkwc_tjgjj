package com.zhhr.service.imp;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.*;
import java.util.Map.Entry;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;

import org.apache.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.zhhr.dao.DictionaryMapper;
import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.Dictionary;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.Users;
import com.zhhr.service.ParametersService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ExcelUtil;
import com.zhhr.vo.ElementRulesRelationBean;
import com.zhhr.vo.ElementRulesRelationVo;
import com.zhhr.vo.ElementSearchDetailsBean;
import com.zhhr.vo.SecurityRegexRelationBean;


@Service("parametersService")
public class ParametersServiceImpl implements ParametersService{

	private static Logger logger = Logger.getLogger(ParametersServiceImpl.class);
	@Resource
	public ParametersMapper parametersMapper;
	@Resource
	private ElementSearchDetailsMapper elementSearchDetailsMapper;
	@Resource
	private DictionaryMapper dictionaryMapper;
	//分页展示数据
	public List<Parameters> getParameterstPage(String type,String search) {
		search = search.toUpperCase(); 		
		return parametersMapper.getParametersPage(type,search);
	}
	
	//根据参数名查询是否重复
	@Override
	public int selectCountByName(String name) {
		return parametersMapper.selectCountByName(name);
	}

	//根据参数标识查询是否重复
	@Override
	public int selectCountByCode(String parameterId,String code) {
		return parametersMapper.selectCountByCode(parameterId,code);
	}
	
	//保存系统参数
	@Override
	public int saveParameter(Parameters parameters) {
		return parametersMapper.insertSelective(parameters);
	}
	
	//根据主键回显参数
	@Override
	public Parameters getParameterByPrimaryKey(String parameterId) {
		return parametersMapper.selectByPrimaryKey(parameterId);
	}
	
	//更新系统参数
	@Override
	public int updateByPrimaryKeySelective(Parameters parameter) {
		return parametersMapper.updateByPrimaryKeySelective(parameter);
	}
	
	//删除系统参数
	@Override
	@Transactional
	public int delParameters(String ids) {
		String[] parameter_ids = ids.split(",");
		return parametersMapper.delParameters(parameter_ids);
	}

	/**
	 * 通过参数名更新
	 */
	@Override
	public int updateByName(Parameters parameter) {
		
		return parametersMapper.updateByName(parameter);
	}

	/**
	 * 根据参数名查询
	 */
	@Override
	public Parameters selectParameterByName(String secretKeyName) {
		
		return parametersMapper.selectParameterByName(secretKeyName);
	}
   //  elementSearchDetails  CRUD   QSF 170609
	@Override
	public List<ElementSearchDetailsBean> getRegexparaPage(String sort,String order,String search) {
		return elementSearchDetailsMapper.getRegexparaPage(sort,order,search);
	}
	@Override
	public int selectCountByElementName(String elementName) {		
		return elementSearchDetailsMapper.selectCountByElementName(elementName);
	}
	@Override
	public int saveRegexParameter(
			ElementSearchDetails elementSearchDetailsBean) {		
		return elementSearchDetailsMapper.saveRegexParameter(elementSearchDetailsBean);
	}
	@Override
	@Transactional
	public int delRegexParameters(String ids) {
		String[] split = ids.split(",");
		return elementSearchDetailsMapper.delRegexParameters(split);
	}
	@Override
	public int updateByElementId(ElementSearchDetails elementSearchDetails) {
		return elementSearchDetailsMapper.updateByPrimaryKeySelective(elementSearchDetails);
	}
	@Override
	public ElementSearchDetails getElementByPrimaryKey(String elementId) {		
		return elementSearchDetailsMapper.selectByPrimaryKey(elementId);
	}

	@Override
	public List<SecurityRegexRelationBean> getRegexSecurityRelationPage(
			String sort,
				String order,
				String search) {
		return elementSearchDetailsMapper.getRegexSecurityRelationPage(sort,order,search);
	}

	@Override
	public ElementRulesRelationBean getRegexSecurityRelationByPrimaryKey(
			String id) {
		return elementSearchDetailsMapper.getRegexSecurityRelationByPrimaryKey(id);
	}

	@Override
	public ElementRulesRelationBean selectCountByElementidAndSecurityruleid(
			String elementIds,
				String securityRuleIds) {
		return elementSearchDetailsMapper.selectCountByElementidAndSecurityruleid(elementIds,securityRuleIds);
	}

	@Override
	public int delRelationParameters(String id) {
		return elementSearchDetailsMapper.delRelationParameters(id);
	}

	@Override
	public int insertERR(ElementRulesRelationBean elementRulesRelationBean) {
		return elementSearchDetailsMapper.insertERR(elementRulesRelationBean);
	}

	@Override
	public ElementRulesRelationBean getERRByElementidAndSecurityruleid(
			String elementIds,
				String securityRuleIds) {
		
		return elementSearchDetailsMapper.getERRByElementidAndSecurityruleid(elementIds,securityRuleIds);
	}

	@Override
	public int updateERRById(String id) {
		
		return elementSearchDetailsMapper.updateERRById(id);
	}

	@Override
	public int deleteRelationByPrimaryKey(List<String> ids) {
/*		String[] arrIds = ids.split(",");
		try {
			//先查询两张表中是否用到
			for(String templateId:arrIds){
				List<Task> taskList = taskMapper.selectByTemplateId(templateId);
				List<ScanTask> scanTaskList = scanTaskMapper.selectByTemplate(templateId);
				if((taskList != null && taskList.size()>0)|| (scanTaskList != null && scanTaskList.size()>0)){
					return -1;
				}
			}
			int count = templateRelationMapper.deleteByTemId(arrIds);
			if(count>0){
				return scanTemplateMapper.deleteByPrimaryKey(arrIds);
			}else{
				return 0;
			}*/
		return elementSearchDetailsMapper.deleteRelationByPrimaryKey(ids);
	}

	@Override
	public List<ElementRulesRelationVo> getRelationByPrimaryKey(String templateId) {
		return elementSearchDetailsMapper.getRelationByPrimaryKey(templateId);
	}

	@Override
	public ElementRulesRelationBean getElementidByElementname(String elementIds) {
		
		return elementSearchDetailsMapper.getElementidByElementname(elementIds);
	}

	@Override
	public ElementRulesRelationBean getSecurityidBySecurity(String securityRuleIds) {
		
		return elementSearchDetailsMapper.getSecurityidBySecurity(securityRuleIds);
	}

	@Override
	public ElementRulesRelationBean getERRByPrimaryKey(String id) {
		
		return elementSearchDetailsMapper.getRegexSecurityRelationByPrimaryKey(id);
	}

	@Override
	public int updateElementRuleRelationById(
			ElementRulesRelationBean elementRulesRelationBean) {
		return elementSearchDetailsMapper.updateElementRuleRelationById(elementRulesRelationBean);
	}

	@Override
	public List<ElementRulesRelationBean> getERRByElementid(String id) {
		return elementSearchDetailsMapper.getERRByElementid(id);
	}
	@Override
	public String writetoexcel(String elementId,HttpServletResponse response) {
		ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(elementId);
		//	list.add(esd.getElementId()+",&,"+esd.getElementName()+",&,"+esd.getDataSearchPatternValue());
		String msg=writetoexcel(esd,response);
		return msg;
	}
	private File createNewFile() {
		// 读取模板，并赋值到新文件
		// 文件模板路径
		String string = ParametersServiceImpl.class.getResource("").getFile();
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//regexExport.xlsx");
		String realPath = string + "//moban";
		// 新的文件名
		String newFileName = "tempRegex" + System.currentTimeMillis() + ".xlsx";
		// 判断路径是否存在
		File dir = new File(realPath);
		if (!dir.exists()) {
			dir.mkdirs();
		}
		// 写入到新的excel
		File newFile = new File(realPath, newFileName);
		try {
			newFile.createNewFile();
			// 复制模板到新文件
			fileChannelCopy(file2, newFile);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return newFile;
	}
	private void fileChannelCopy(File s, File t) {
		try {
			InputStream in = null;
			OutputStream out = null;
			try {
				in = new BufferedInputStream(new FileInputStream(s), 1024);
				out = new BufferedOutputStream(new FileOutputStream(t), 1024);
				byte[] buffer = new byte[1024];
				int len;
				while ((len = in.read(buffer)) != -1) {
					out.write(buffer, 0, len);
				}
			} finally {
				if (null != in) {
					in.close();
				}
				if (null != out) {
					out.close();
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	private String writetoexcel(ElementSearchDetails esd,HttpServletResponse response) {
			String msg=null;
			File newFile = createNewFile();
			String newfile = newFile.getPath();
			ByteArrayOutputStream os = new ByteArrayOutputStream();
			// 1----写入excel模板 -------newFile
			String extName = ExcelUtil.getExtensionName(newfile).toUpperCase();
			if ("XLSX".equals(extName)) {
				InputStream is = null;
				XSSFWorkbook workbook = null;
				try {
					is = new FileInputStream(newFile);
				} catch (FileNotFoundException e1) {
					msg="读取模板文件导出失败!";
					logger.error(e1.toString());
					//e1.printStackTrace();
					return msg;
				}
				try {
					workbook = new XSSFWorkbook(is);
				} catch (IOException e1) {
					msg="创建XSSFWorkbook失败!";
					logger.error(e1.toString());
					//e1.printStackTrace();
					return msg;
				}
				XSSFSheet sheet = null;
				sheet = workbook.getSheetAt(0);
				// 创建单元格样式对象
				XSSFCellStyle borderStyle = (XSSFCellStyle) workbook.createCellStyle();
				borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
				borderStyle.setBorderTop(CellStyle.BORDER_THIN);
				borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
				borderStyle.setBorderRight(CellStyle.BORDER_THIN);
				try { 				
					if (sheet != null) {
						sheet.getRow(0).getCell(1).setCellValue(esd.getElementName());
						sheet.getRow(1).getCell(1).setCellValue(esd.getElementId());
						sheet.getRow(2).getCell(1).setCellValue(esd.getDataSearchPatternValue());
					}
					try {
						workbook.write(os);
					} catch (Exception e) {
						msg="Workbook写入失败!";
						logger.error(e.toString());
						//e.printStackTrace();
						return msg;
					}
				} catch (Exception e) {
					msg="解析XLSX格式文件失败!";
					logger.error(e.toString());
					//e.printStackTrace();
					return msg;
				}
			} else if ("XLS".equals(extName)) {
				InputStream is = null;
				HSSFWorkbook workbook = null;
				try {
					is = new FileInputStream(newFile);
				} catch (FileNotFoundException e1) {
					msg="读取模板文件失败!";
					logger.error(e1.toString());
					//e1.printStackTrace();
					return msg;
				}
				try {
					workbook = new HSSFWorkbook(is);
				} catch (IOException e1) {
					msg="创建HSSFWorkbook失败!";
					logger.error(e1.toString());
					//e1.printStackTrace();
					return msg;
				}
				HSSFSheet sheet = null;
				sheet = workbook.getSheetAt(0);
				HSSFCellStyle cellStyle = workbook.createCellStyle();
				cellStyle.setBorderBottom(CellStyle.BORDER_THIN);
				cellStyle.setBorderTop(CellStyle.BORDER_THIN);
				cellStyle.setBorderLeft(CellStyle.BORDER_THIN);
				cellStyle.setBorderRight(CellStyle.BORDER_THIN);

				try {
					if (sheet != null) {
						sheet.getRow(0).getCell(1).setCellValue(esd.getElementName());
						sheet.getRow(0).getCell(1).setCellValue(esd.getElementId());
						sheet.getRow(0).getCell(3).setCellValue(esd.getDataSearchPatternValue());
						try {
							workbook.write(os);
						} catch (Exception e) {
							msg="workbook 写入失败!";
							logger.error(e.toString());
							//e.printStackTrace();
							return msg;
						}
					}
				} catch (Exception e) {
					msg="解析XLS格式文件失败!";
					logger.error(e.toString());
					//e.printStackTrace();
					return msg;
				}

			}
			try {
				byte[] content = os.toByteArray();
				InputStream ins = new ByteArrayInputStream(content);
				// 设置response参数，可以打开下载页面
				response.reset();
				response.setContentType("application/vnd.ms-excel;charset=utf-8");
			//	String newName = URLEncoder.encode("exportxml" + System.currentTimeMillis() + ".xlsx", "UTF-8");
				String newName = URLEncoder.encode("tempRegexExport" + System.currentTimeMillis() + ".xlsx", "UTF-8");
				response.setHeader("Content-Disposition", "attachment;filename=\"" + newName + "\"");
				ServletOutputStream out = response.getOutputStream();
				response.flushBuffer();
				BufferedInputStream bis = null;
				BufferedOutputStream bos = null;
				try {
					bis = new BufferedInputStream(ins);
					bos = new BufferedOutputStream(out);
					byte[] buff = new byte[2048];
					int bytesRead;
					// Simple read/write loop.
					while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
						bos.write(buff, 0, bytesRead);
					}
					out.flush();
				} catch (Exception e) {
					msg=e.toString();
					logger.error(e.toString());
					//e.printStackTrace();
					return msg;
				} finally {
					if (bis != null)
						bis.close();
					if (bos != null)
						bos.close();
					if (os != null)
						os.close();
				}
			} catch (Exception e) {
			    msg="下载文件时异常!";
				//e.printStackTrace();
				logger.error(e.toString());
				//System.out.println(msg);
				return msg;
			}
			deleteFile(newFile);	
			return msg;
	}
	private void deleteFile(File... files) {
		for (File file : files) {
			if (file.exists()) {
				file.delete();
			}
		}
	}

	@Override
	public String getExcelData(String exName, MultipartFile uploadfile, Users user) {
		String msg="";
		String name=null;
		String id=null;
		String regex=null;
/////////////////////////////////////////////
		InputStream ins = null;
		XSSFWorkbook xwb =null;
		Workbook wb = null;
		try {
			ins = uploadfile.getInputStream();
		   if ("XLSX".equalsIgnoreCase(exName)) {
			   xwb = new XSSFWorkbook(ins); 					 
			}else if("XLS".equalsIgnoreCase(exName)){
                   wb = new HSSFWorkbook(ins);
			}
 if ("XLSX".equalsIgnoreCase(exName)) {
				try {					
					// 获取第一个sheet页
					XSSFSheet sheet = xwb.getSheetAt(0);		
					if(sheet.getRow(0).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(0).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(1).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(1).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(2).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(2).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					
					XSSFCell cellname= sheet.getRow(0).getCell(1);// 名称					
					XSSFCell cellid = sheet.getRow(1).getCell(1);// id					
					XSSFCell cellregex = sheet.getRow(2).getCell(1);// id					
					int cellnametype = cellname.getCellType();
					int cellidtype = cellid.getCellType();
					int cellregextype = cellregex.getCellType();
					//cellnametype
					if (cellnametype == XSSFCell.CELL_TYPE_STRING) {
						name = cellname.getStringCellValue();//名称
						if (name == null || "".equals(name)) {
							msg="敏感信息名称不能为空!";
							return msg;
						}
					} else if (cellnametype == XSSFCell.CELL_TYPE_BLANK) {
						msg="首行第2列输入敏感信息名称不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					///cellidtype
					if (cellidtype == XSSFCell.CELL_TYPE_STRING) {
						id = cellid.getStringCellValue();//名称
						if (id == null || "".equals(id)) {
							msg="敏感信息名称不能为空!";
							return msg;
						}
					} else if (cellidtype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第2行第2列输入敏感信息ID不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
				//输入name id 是否正确	
					ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(id);
					if(esd==null){
						return "请输入正确敏感信息ID";
					}else {
						if(!name.trim().equals(esd.getElementName().trim())){
							return "请输入正确敏感信息名称";
						}
					}
				//regex
					if (cellregextype == XSSFCell.CELL_TYPE_STRING) {
						regex = cellregex.getStringCellValue();//名称
						if (regex == null || "".equals(regex)) {
							msg="正则表达式不能为空!";
							return msg;
						}
					} else if (cellregextype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第3行第2列输入正则表达式不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
				} catch (Exception e) {
					//e.printStackTrace();
					logger.error(e.toString());
					msg="导入失败!";
					return msg;
				}finally{
					try {
						if (ins != null) {
							ins.close();
						}
					} catch (Exception e2) {
						logger.error(e2.toString());
						//e2.printStackTrace();
					}
				}
			}else if("XLS".equalsIgnoreCase(exName)){
				// 获取第一个sheet页
				HSSFSheet sheet = (HSSFSheet) wb.getSheetAt(0);
				if(sheet.getRow(0).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
					sheet.getRow(0).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
				}
				if(sheet.getRow(1).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
					sheet.getRow(1).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
				}
				if(sheet.getRow(2).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
					sheet.getRow(2).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
				}
				
				
				HSSFCell cell1 = sheet.getRow(0).getCell(1);// 模板名称					
				HSSFCell cell2 = sheet.getRow(1).getCell(1);// 模板名称					
				HSSFCell cell3 = sheet.getRow(2).getCell(1);// 模板名称					
				int type1 = cell1.getCellType();
				int type2 = cell2.getCellType();
				int type3 = cell3.getCellType();
				if (type1 == HSSFCell.CELL_TYPE_STRING) {
					name = cell1.getStringCellValue();//模板名称
					if (name == null || "".equals(name)) {
						msg="敏感信息名称不能为空!";
						return msg;
					}
				} else if (type1 == HSSFCell.CELL_TYPE_BLANK) {
					msg="首行第2列输入敏感信息名称不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				if (type2 == HSSFCell.CELL_TYPE_STRING) {
					id = cell2.getStringCellValue();//模板名称
					if (id == null || "".equals(id)) {
						msg="敏感信息ID不能为空!";
						return msg;
					}
				} else if (type2 == HSSFCell.CELL_TYPE_BLANK) {
					msg="第2行第2列输入敏感信息ID不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				//输入name id 是否正确	
				ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(id);
				if(esd==null){
					return "请输入正确敏感信息ID";
				}else {
					if(!name.trim().equals(esd.getElementName().trim())){
						return "请输入正确敏感信息名称";
					}
				}

				if (type3 == HSSFCell.CELL_TYPE_STRING) {
					regex = cell3.getStringCellValue();//模板名称
					if (regex == null || "".equals(regex)) {
						msg="正则表达式不能为空!";
						return msg;
					}
				} else if (type3 == HSSFCell.CELL_TYPE_BLANK) {
					msg="第3行第2列输入正则表达式不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
			}	
		///////////////////////////////////////////////////////////////	
			//开始import 
			ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(id);
			esd.setLastUpdatedBy(user.getUserId());
			esd.setLastUpdateDate(new Date());
			esd.setDataSearchPatternValue(regex);
			int i = elementSearchDetailsMapper.updateByPrimaryKey(esd);
			if(i<=0){
				return "update导入失败";
			}
	 ////批量导底部			
			} catch (Exception e) {
				//e.printStackTrace();
				logger.error(e.toString());
				msg="导入失败!";
				return msg;
			}finally{
				try {
					if (ins != null) {
						ins.close();
					}
				} catch (Exception e2) {
					logger.error(e2.toString());
					//e2.printStackTrace();
				}
			}	
		return msg;
	}

	@Override
	public String writeSysPara2excel(String parameterId, HttpServletResponse response) {
		Parameters selectByPrimaryKey = parametersMapper.selectByPrimaryKey(parameterId);
		String msg=writeSysPara2excel(selectByPrimaryKey,response);
		return msg;
	}

	private String writeSysPara2excel(Parameters para, HttpServletResponse response) {
		String msg=null;
		//File newFile = createNewFile();
		///////////////////////////////////////////////////////////////////////////////
		String string = ParametersServiceImpl.class.getResource("").getFile();
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//sysParaTemplate.xlsx");
		String realPath = string + "//moban";
		// 新的文件名
		String newFileName = "tempSysPara" + System.currentTimeMillis() + ".xlsx";
		// 判断路径是否存在
		File dir = new File(realPath);
		if (!dir.exists()) {
			dir.mkdirs();
		}
		// 写入到新的excel
		File newFile = new File(realPath, newFileName);
		try {
			newFile.createNewFile();
			// 复制模板到新文件
			fileChannelCopy(file2, newFile);
		} catch (Exception e) {
			logger.error("copyTemplateExcep:"+e.toString());
		}
		//////////////////////////////////////////////////////////////////////////
		Map<String, String> map =new HashMap<String, String>();
		try {
             map = DictUtil.dicMap.get("type");			
		} catch (Exception e) {
			
		}		
		////////////////////////////////////////////////////////////////////////
		String newfile = newFile.getPath();
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		// 1----写入excel模板 -------newFile
		String extName = ExcelUtil.getExtensionName(newfile).toUpperCase();
		if ("XLSX".equals(extName)) {
			InputStream is = null;
			XSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				msg="读取模板文件导出失败!";
				logger.error(e1.toString());
				return msg;
			}
			try {
				workbook = new XSSFWorkbook(is);
			} catch (IOException e1) {
				msg="创建XSSFWorkbook失败!";
				logger.error(e1.toString());
				return msg;
			}
			XSSFSheet sheet = null;
			sheet = workbook.getSheetAt(0);
			// 创建单元格样式对象
			XSSFCellStyle borderStyle = (XSSFCellStyle) workbook.createCellStyle();
			borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
			borderStyle.setBorderTop(CellStyle.BORDER_THIN);
			borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
			borderStyle.setBorderRight(CellStyle.BORDER_THIN);
			try { 				
				if (sheet != null) {
					sheet.getRow(0).getCell(1).setCellValue(para.getName());
					sheet.getRow(1).getCell(1).setCellValue(para.getParameterId());
					sheet.getRow(2).getCell(1).setCellValue(para.getCode());
					sheet.getRow(3).getCell(1).setCellValue(para.getValue());
					sheet.getRow(4).getCell(1).setCellValue(map==null?para.getType():map.get(para.getType()));
					sheet.getRow(5).getCell(1).setCellValue(para.getDescription());
				}
				try {
					workbook.write(os);
				} catch (Exception e) {
					msg="Workbook写入失败!";
					logger.error(e.toString());
					return msg;
				}
			} catch (Exception e) {
				msg="解析XLSX格式文件失败!";
				logger.error(e.toString());
				return msg;
			}
		} else if ("XLS".equals(extName)) {
			InputStream is = null;
			HSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				msg="读取模板文件失败!";
				logger.error(e1.toString());
				return msg;
			}
			try {
				workbook = new HSSFWorkbook(is);
			} catch (IOException e1) {
				msg="创建HSSFWorkbook失败!";
				logger.error(e1.toString());
				return msg;
			}
			HSSFSheet sheet = null;
			sheet = workbook.getSheetAt(0);
			HSSFCellStyle cellStyle = workbook.createCellStyle();
			cellStyle.setBorderBottom(CellStyle.BORDER_THIN);
			cellStyle.setBorderTop(CellStyle.BORDER_THIN);
			cellStyle.setBorderLeft(CellStyle.BORDER_THIN);
			cellStyle.setBorderRight(CellStyle.BORDER_THIN);
			try {
				if (sheet != null) {
					sheet.getRow(0).getCell(1).setCellValue(para.getName());
					sheet.getRow(1).getCell(1).setCellValue(para.getParameterId());
					sheet.getRow(2).getCell(1).setCellValue(para.getCode());
					sheet.getRow(3).getCell(1).setCellValue(para.getValue());
					sheet.getRow(4).getCell(1).setCellValue(map==null?para.getType():map.get(para.getType()));
					sheet.getRow(5).getCell(1).setCellValue(para.getDescription());
					try {
						workbook.write(os);
					} catch (Exception e) {
						msg="workbook 写入失败!";
						logger.error(e.toString());
						return msg;
					}
				}
			} catch (Exception e) {
				msg="解析XLS格式文件失败!";
				logger.error(e.toString());
				return msg;
			}

		}
		try {
			byte[] content = os.toByteArray();
			InputStream ins = new ByteArrayInputStream(content);
			// 设置response参数，可以打开下载页面
			response.reset();
			response.setContentType("application/vnd.ms-excel;charset=utf-8");
		//	String newName = URLEncoder.encode("exportxml" + System.currentTimeMillis() + ".xlsx", "UTF-8");
			String newName = URLEncoder.encode("tempSysParaExport" + System.currentTimeMillis() + ".xlsx", "UTF-8");
			response.setHeader("Content-Disposition", "attachment;filename=\"" + newName + "\"");
			ServletOutputStream out = response.getOutputStream();
			response.flushBuffer();
			BufferedInputStream bis = null;
			BufferedOutputStream bos = null;
			try {
				bis = new BufferedInputStream(ins);
				bos = new BufferedOutputStream(out);
				byte[] buff = new byte[2048];
				int bytesRead;
				// Simple read/write loop.
				while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
					bos.write(buff, 0, bytesRead);
				}
				out.flush();
			} catch (Exception e) {
				msg=e.toString();
				logger.error(e.toString());
				return msg;
			} finally {
				if (bis != null)
					bis.close();
				if (bos != null)
					bos.close();
				if (os != null)
					os.close();
			}
		} catch (Exception e) {
		    msg="下载文件时异常!";
			logger.error(e.toString());
			return msg;
		}
		deleteFile(newFile);	
		return msg;
	}

	@Override
	public String getSysParaByExcel(String exName, MultipartFile uploadfile, Users user) {
		String msg="";
		String name=null;
		String id=null;
		String code=null;
		String value=null;
		String type=null;
		String des=null;boolean add_update=false;
////////////////////////////////////////////////////
		Map<String, String> map =new HashMap<String, String>();
		Map<String, String> map_kv =new HashMap<String, String>();
		try {
             map = DictUtil.dicMap.get("type");	
            for(Entry<String, String> entry: map.entrySet()){
            	map_kv.put(entry.getValue(), entry.getKey());
            }
		} catch (Exception e) {
			
		}	
/////////////////////////////////////////////
		InputStream ins = null;
		XSSFWorkbook xwb =null;
		Workbook wb = null;
		try {
			ins = uploadfile.getInputStream();
		   if ("XLSX".equalsIgnoreCase(exName)) {
			   xwb = new XSSFWorkbook(ins); 					 
			}else if("XLS".equalsIgnoreCase(exName)){
                   wb = new HSSFWorkbook(ins);
			}
 if ("XLSX".equalsIgnoreCase(exName)) {
				try {					
					// 获取第一个sheet页
					XSSFSheet sheet = xwb.getSheetAt(0);		
					if(sheet.getRow(0).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(0).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(1).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(1).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(2).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(2).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(3).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(3).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(4).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(4).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(5).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(5).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}

//					系统参数名称
//					系统参数ID
//					系统参数标识
//					系统参数参数值
//					系统参数类型
//					备注
					XSSFCell cellname= sheet.getRow(0).getCell(1);//系统参数名称				
					XSSFCell cellid = sheet.getRow(1).getCell(1);//系统参数ID					
					XSSFCell cellcode = sheet.getRow(2).getCell(1);//系统参数标识					
					XSSFCell cellvalue = sheet.getRow(3).getCell(1);//系统参数参数值					
					XSSFCell celltype = sheet.getRow(4).getCell(1);//系统参数类型					
					XSSFCell celldes = sheet.getRow(5).getCell(1);//备注									
					int cellnametype = cellname.getCellType();
					int cellidtype = cellid.getCellType();
					int cellcodetype = cellcode.getCellType();
					int cellvaluetype = cellvalue.getCellType();
					int celltypetype = celltype.getCellType();
					int celldestype = celldes.getCellType();
					//cellnametype
					if (cellnametype == XSSFCell.CELL_TYPE_STRING) {
						name = cellname.getStringCellValue();//名称
						if (name == null || "".equals(name)) {
							msg="系统参数名称不能为空!";
							return msg;
						}
					} else if (cellnametype == XSSFCell.CELL_TYPE_BLANK) {
						msg="首行第2列输入系统参数名称不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					///cellidtype
					if (cellidtype == XSSFCell.CELL_TYPE_STRING) {
						id = cellid.getStringCellValue();//名称
						if (id == null || "".equals(id)) {
							msg="系统参数ID不能为空!";
							return msg;
						}
					} else if (cellidtype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第2行第2列输入系统参数ID不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
				//code
					if (cellcodetype == XSSFCell.CELL_TYPE_STRING) {
						code = cellcode.getStringCellValue();//标识
						if (code == null || "".equals(code)) {
							msg="标识不能为空!";
							return msg;
						}
					} else if (cellcodetype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第3行第2列输入系统参数标识不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					//输入id 是否正确	
					Parameters esd = parametersMapper.selectByPrimaryKey(id);
					if(esd==null){
							add_update=true;
					//	return "请输入正确系统参数ID";
					}
			//cellvalue
					if (cellvaluetype == XSSFCell.CELL_TYPE_STRING) {
						value = cellvalue.getStringCellValue();//参数值
						if (value == null || "".equals(value)) {
							msg="参数值不能为空!";
							return msg;
						}
					} else if (cellvaluetype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第4行第2列输入参数值不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}	
			//	celltype
					if (celltypetype == XSSFCell.CELL_TYPE_STRING) {
						type = celltype.getStringCellValue();//参数值
						if (type == null || "".equals(type)) {
							msg="类型不能为空!";
							return msg;
						}
					} else if (celltypetype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第5行第2列输入类型不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}	
			//celldes
				if(celldestype==XSSFCell.CELL_TYPE_STRING){
					des=celldes.getStringCellValue();
				}
				} catch (Exception e) {
					logger.error(e.toString());
					msg="导入失败!";
					return msg;
				}finally{
					try {
						if (ins != null) {
							ins.close();
						}
					} catch (Exception e2) {
						logger.error(e2.toString());
						//e2.printStackTrace();
					}
				}
			}else if("XLS".equalsIgnoreCase(exName)){
				// 获取第一个sheet页
				HSSFSheet sheet = (HSSFSheet) wb.getSheetAt(0);
				if(sheet.getRow(0).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
					sheet.getRow(0).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
				}
				if(sheet.getRow(1).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
					sheet.getRow(1).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
				}
				if(sheet.getRow(2).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
					sheet.getRow(2).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
				}
				
				
				HSSFCell cell1 = sheet.getRow(0).getCell(1);// 模板名称					
				HSSFCell cell2 = sheet.getRow(1).getCell(1);// 模板名称					
				HSSFCell cell3 = sheet.getRow(2).getCell(1);// 模板名称					
				HSSFCell cell4 = sheet.getRow(3).getCell(1);// 模板名称					
				HSSFCell cell5 = sheet.getRow(4).getCell(1);// 模板名称					
				HSSFCell cell6 = sheet.getRow(5).getCell(1);// 模板名称					
				int type1 = cell1.getCellType();
				int type2 = cell2.getCellType();
				int type3 = cell3.getCellType();
				int type4 = cell4.getCellType();
				int type5 = cell5.getCellType();
				int type6 = cell6.getCellType();
				if (type1 == HSSFCell.CELL_TYPE_STRING) {
					name = cell1.getStringCellValue();//模板名称
					if (name == null || "".equals(name)) {
						msg="系统参数名称不能为空!";
						return msg;
					}
				} else if (type1 == HSSFCell.CELL_TYPE_BLANK) {
					msg="首行第2列输入系统参数名称不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				if (type2 == HSSFCell.CELL_TYPE_STRING) {
					id = cell2.getStringCellValue();//模板名称
					if (id == null || "".equals(id)) {
						msg="ID不能为空!";
						return msg;
					}
				} else if (type2 == HSSFCell.CELL_TYPE_BLANK) {
					msg="第2行第2列输入ID不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				//输入id 是否正确	
//				Parameters esd = parametersMapper.selectByPrimaryKey(id);
//				if(esd==null){
//					return "请输入正确系统参数ID";
//				}

				if (type3 == HSSFCell.CELL_TYPE_STRING) {
					code = cell3.getStringCellValue();//模板名称
					if (code == null || "".equals(code)) {
						msg="标识不能为空!";
						return msg;
					}
				} else if (type3 == HSSFCell.CELL_TYPE_BLANK) {
					msg="第3行第2列输入标识不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				//输入id 是否正确	
				Parameters esd = parametersMapper.selectByPrimaryKey(id);
				if(esd==null){
						add_update=true;
				//	return "请输入正确系统参数ID";
				}
				if (type4 == HSSFCell.CELL_TYPE_STRING) {
					value = cell4.getStringCellValue();//模板名称
					if (value == null || "".equals(value)) {
						msg="参数值不能为空!";
						return msg;
					}
				} else if (type4 == HSSFCell.CELL_TYPE_BLANK) {
					msg="第4行第2列输入参数值不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				if (type5 == HSSFCell.CELL_TYPE_STRING) {
					type = cell5.getStringCellValue();//模板名称
					if (type == null || "".equals(type)) {
						msg="类型不能为空!";
						return msg;
					}
				} else if (type5 == HSSFCell.CELL_TYPE_BLANK) {
					msg="第5行第2列输入类型不能为空";
					return msg;
				} else {
					msg="请输入文本格式的基本信息";
					return msg;
				}
				if(type6 ==HSSFCell.CELL_TYPE_STRING){
					des=cell6.getStringCellValue();
				}
			}
		///////////////////////////////////////////////////////////////	
			//开始import 
			Parameters esd = new Parameters();
			if(add_update){
				esd.setParameterId(id);
				esd.setCreatedBy(user.getUserId());
				esd.setCreationDate(new Date());
				//参数名是否存在  参数标识是否存在
				//根据参数名查询是否有重复
				int count=parametersMapper.selectCountByName(name);
				if(count>0){
					return name+"参数名已存在,请重新输入";
				}
				esd.setName(name);
				//根据参数标识查询是否有重复
				int count2=parametersMapper.selectCountByCode(id,code);
				if(count2>0){
					return code+"参数标识已存在,请重新输入";
				}	
				esd.setCode(code);
			}else {
				esd = parametersMapper.selectByPrimaryKey(id);
				//参数名是否存在  参数标识是否存在
				//根据参数名查询是否有重复
				int count=parametersMapper.selectCountByName(name);
				if(count>0&&!esd.getName().equals(name)){
					return name+"参数名已存在,请重新输入";
				}
				esd.setName(name);
				//根据参数标识查询是否有重复
				int count2=parametersMapper.selectCountByCode(id,code);
				if(count2>0&&!esd.getCode().equals(code)){
					return code+"参数标识已存在,请重新输入";
				}	
				esd.setCode(code);
			}
			esd.setLastUpdatedBy(user.getUserId());
			esd.setLastUpdateDate(new Date());
			esd.setValue(value);
			if(map_kv!=null&&map_kv.get(type)!=null){
				esd.setType(map_kv.get(type));
			}else {
				msg="第5行第2列输入类型(字典)不符合 "+type;
				return msg;
			}
			esd.setDescription(des==null?"":des);
			if(add_update){
				  int i=parametersMapper.insertSelective(esd);
				  if(i<=0){
						return "insert导入失败";
					}	
			}else {
				int i = parametersMapper.updateByPrimaryKey(esd);
				if(i<=0){
					return "update导入失败";
				}				
			}
	 ////批量导底部			
			} catch (Exception e) {
				logger.error(e.toString());
				msg="导入失败!";
				return msg;
			}finally{
				try {
					if (ins != null) {
						ins.close();
					}
				} catch (Exception e2) {
					logger.error(e2.toString());
				}
			}	
		return msg;
	}

	@Override
	public String writeSysDic2excel(String id, HttpServletResponse response) {
		Dictionary selectByPrimaryKey = dictionaryMapper.selectByPrimaryKey(id);
		String msg=writeSysDic2excel(selectByPrimaryKey, response);
		return msg;
	}

	private String writeSysDic2excel(Dictionary dic, HttpServletResponse response) {
		String msg=null;
		//File newFile = createNewFile();
		//获取子项信息
		List<Dictionary> pageByParentId=new ArrayList<Dictionary>();
		try {
			String id = dic.getId();
			pageByParentId = dictionaryMapper.getPageByParentId(id);
		} catch (Exception e) {
			logger.error(e.toString());
			return "获取子项信息异常："+e.toString();
		}
		///////////////////////////////////////////////////////////////////////////////
		String string = ParametersServiceImpl.class.getResource("").getFile();
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
		File file2 = new File(string + "//moban//sysDicTemplate.xlsx");
		String realPath = string + "//moban";
		// 新的文件名
		String newFileName = "tempSysDic" + System.currentTimeMillis() + ".xlsx";
		// 判断路径是否存在
		File dir = new File(realPath);
		if (!dir.exists()) {
			dir.mkdirs();
		}
		// 写入到新的excel
		File newFile = new File(realPath, newFileName);
		try {
			newFile.createNewFile();
			// 复制模板到新文件
			fileChannelCopy(file2, newFile);
		} catch (Exception e) {
			logger.error("copyTemplateExcep:"+e.toString());
		}	
		////////////////////////////////////////////////////////////////////////
		String newfile = newFile.getPath();
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		// 1----写入excel模板 -------newFile
		String extName = ExcelUtil.getExtensionName(newfile).toUpperCase();
		if ("XLSX".equals(extName)) {
			InputStream is = null;
			XSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				msg="读取模板文件导出失败!";
				logger.error(e1.toString());
				return msg;
			}
			try {
				workbook = new XSSFWorkbook(is);
			} catch (IOException e1) {
				msg="创建XSSFWorkbook失败!";
				logger.error(e1.toString());
				return msg;
			}
			XSSFSheet sheet = null;
			XSSFSheet sheet1 = null;
			try {
				sheet = workbook.getSheetAt(0);
				sheet1 = workbook.getSheetAt(1);
			//	System.out.println(sheet.getSheetName());
			//	System.out.println(sheet1.getSheetName());
				if(!(sheet.getSheetName().equals("父项基本信息")||sheet1.getSheetName().equals("子项基本信息"))){
					logger.error("sheet名称异常");
					return "sheet名称异常";
				}
			} catch (Exception e) {
				logger.error("sheet名称异常"+e.toString());
				return "sheet名称异常"+e.toString();				
			}
		//	XSSFSheet sheet2 = workbook.getSheet("父项基本信息");
		//	XSSFSheet sheet3 = workbook.getSheet("子项基本信息");
		//	System.out.println(sheet2.getSheetName());
		//	System.out.println(sheet3.getSheetName());
			// 创建单元格样式对象
			XSSFCellStyle borderStyle = (XSSFCellStyle) workbook.createCellStyle();
			borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
			borderStyle.setBorderTop(CellStyle.BORDER_THIN);
			borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
			borderStyle.setBorderRight(CellStyle.BORDER_THIN);
			borderStyle.setFillPattern(XSSFCellStyle.SOLID_FOREGROUND);
			borderStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex()); 
			borderStyle.setWrapText(true);
			try { 				
				if (sheet != null) {
					sheet.getRow(0).getCell(1).setCellValue(dic.getId());
					sheet.getRow(1).getCell(1).setCellValue(dic.getName());
					sheet.getRow(2).getCell(1).setCellValue(dic.getCode());
					sheet.getRow(3).getCell(1).setCellValue(dic.getValue());
				//	sheet.getRow(4).getCell(1).setCellValue(map==null?para.getType():map.get(para.getType()));
					sheet.getRow(4).getCell(1).setCellValue(dic.getDescription());
				}
				if(sheet1!=null&&pageByParentId.size()>0){
					for (int j = 0; j < pageByParentId.size(); j++) {
						if(sheet1.getRow(j+1)==null){
							sheet1.createRow(j+1);
					//		sheet1.getRow(j+1).setHeight((short) 400);
					//			sheet1.getRow(j+1).setHeightInPoints(20);
						}
						if(sheet1.getRow(j+1).getCell(0)==null){
							sheet1.getRow(j+1).createCell(0);
						}
						sheet1.getRow(j+1).getCell(0).setCellStyle(borderStyle);
						if(sheet1.getRow(j+1).getCell(1)==null){
							sheet1.getRow(j+1).createCell(1);
						}
						if(sheet1.getRow(j+1).getCell(2)==null){
							sheet1.getRow(j+1).createCell(2);
							sheet1.getRow(j+1).getCell(2).setCellStyle(borderStyle);
						}
						sheet1.getRow(j+1).getCell(1).setCellStyle(borderStyle);
						if(sheet1.getRow(j+1).getCell(3)==null){
							sheet1.getRow(j+1).createCell(3);
						}
						sheet1.getRow(j+1).getCell(3).setCellStyle(borderStyle);
						if(sheet1.getRow(j+1).getCell(4)==null){
							sheet1.getRow(j+1).createCell(4);
						}
						sheet1.getRow(j+1).getCell(4).setCellStyle(borderStyle);
						if(sheet1.getRow(j+1).getCell(5)==null){
							sheet1.getRow(j+1).createCell(5);
						}
						sheet1.getRow(j+1).getCell(5).setCellStyle(borderStyle);
						if(sheet1.getRow(j+1).getCell(6)==null){
							sheet1.getRow(j+1).createCell(6);
						}
						sheet1.getRow(j+1).getCell(6).setCellStyle(borderStyle);
//						if(sheet1.getRow(j+1).getCell(7)==null){
//							sheet1.getRow(j+1).createCell(7);
//							sheet1.getRow(j+1).getCell(7).setCellStyle(borderStyle);
//						}
						sheet1.getRow(j+1).getCell(0).setCellValue(pageByParentId.get(j).getId());
	//					sheet1.getRow(j+1).getCell(1).setCellValue(pageByParentId.get(j).getParentId());
						sheet1.getRow(j+1).getCell(1).setCellValue(pageByParentId.get(j).getSeq());
						sheet1.getRow(j+1).getCell(2).setCellValue(pageByParentId.get(j).getName());
						sheet1.getRow(j+1).getCell(3).setCellValue(pageByParentId.get(j).getCode());
						sheet1.getRow(j+1).getCell(4).setCellValue(pageByParentId.get(j).getValue());
						sheet1.getRow(j+1).getCell(5).setCellValue(pageByParentId.get(j).getEnabledFlag().equals("0")?"启用":"失效");
						sheet1.getRow(j+1).getCell(6).setCellValue(pageByParentId.get(j).getDescription());
					}
				}
				try {
					workbook.write(os);
				} catch (Exception e) {
					msg="Workbook写入失败!";
					logger.error(e.toString());
					return msg;
				}
			} catch (Exception e) {
				msg="解析XLSX格式文件失败!";
				logger.error(e.toString());
				return msg;
			}
		} else if ("XLS".equals(extName)) {
			InputStream is = null;
			HSSFWorkbook workbook = null;
			try {
				is = new FileInputStream(newFile);
			} catch (FileNotFoundException e1) {
				msg="读取模板文件失败!";
				logger.error(e1.toString());
				return msg;
			}
			try {
				workbook = new HSSFWorkbook(is);
			} catch (IOException e1) {
				msg="创建HSSFWorkbook失败!";
				logger.error(e1.toString());
				return msg;
			}
			HSSFSheet sheet = null;
			HSSFSheet sheet1 = null;
			sheet = workbook.getSheetAt(0);
			sheet1 = workbook.getSheetAt(1);
			//	System.out.println(sheet.getSheetName());
			//	System.out.println(sheet1.getSheetName());
				if(!(sheet.getSheetName().equals("父项基本信息")||sheet1.getSheetName().equals("子项基本信息"))){
					logger.error("sheet名称异常");
					return "sheet名称异常";
				}
			HSSFCellStyle cellStyle = workbook.createCellStyle();
			cellStyle.setBorderBottom(CellStyle.BORDER_THIN);
			cellStyle.setBorderTop(CellStyle.BORDER_THIN);
			cellStyle.setBorderLeft(CellStyle.BORDER_THIN);
			cellStyle.setBorderRight(CellStyle.BORDER_THIN);
			cellStyle.setFillPattern(XSSFCellStyle.SOLID_FOREGROUND);
			cellStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex()); 
			cellStyle.setWrapText(true);
			try {
				if (sheet != null) {
					sheet.getRow(0).getCell(1).setCellValue(dic.getId());
					sheet.getRow(1).getCell(1).setCellValue(dic.getName());
					sheet.getRow(2).getCell(1).setCellValue(dic.getCode());
					sheet.getRow(3).getCell(1).setCellValue(dic.getValue());
				//	sheet.getRow(4).getCell(1).setCellValue(map==null?para.getType():map.get(para.getType()));
					sheet.getRow(4).getCell(1).setCellValue(dic.getDescription());
					if(sheet1!=null&&pageByParentId.size()>0){
						for (int j = 0; j < pageByParentId.size(); j++) {
							if(sheet1.getRow(j+1)==null){
								sheet1.createRow(j+1);
						//		sheet1.getRow(j+1).setHeight((short) 400);
							}
							if(sheet1.getRow(j+1).getCell(0)==null){
								sheet1.getRow(j+1).createCell(0);
							}
							sheet1.getRow(j+1).getCell(0).setCellStyle(cellStyle);
							if(sheet1.getRow(j+1).getCell(1)==null){
								sheet1.getRow(j+1).createCell(1);
							}
							sheet1.getRow(j+1).getCell(1).setCellStyle(cellStyle);
							if(sheet1.getRow(j+1).getCell(2)==null){
								sheet1.getRow(j+1).createCell(2);
							}
							sheet1.getRow(j+1).getCell(2).setCellStyle(cellStyle);
							if(sheet1.getRow(j+1).getCell(3)==null){
								sheet1.getRow(j+1).createCell(3);
							}
							sheet1.getRow(j+1).getCell(3).setCellStyle(cellStyle);
							if(sheet1.getRow(j+1).getCell(4)==null){
								sheet1.getRow(j+1).createCell(4);
							}
							sheet1.getRow(j+1).getCell(4).setCellStyle(cellStyle);
							if(sheet1.getRow(j+1).getCell(5)==null){
								sheet1.getRow(j+1).createCell(5);
							}
							sheet1.getRow(j+1).getCell(5).setCellStyle(cellStyle);
							if(sheet1.getRow(j+1).getCell(6)==null){
								sheet1.getRow(j+1).createCell(6);
							}
							sheet1.getRow(j+1).getCell(6).setCellStyle(cellStyle);
//							if(sheet1.getRow(j+1).getCell(7)==null){
//								sheet1.getRow(j+1).createCell(7);
//								sheet1.getRow(j+1).getCell(7).setCellStyle(cellStyle);
//							}
							sheet1.getRow(j+1).getCell(0).setCellValue(pageByParentId.get(j).getId());
		//					sheet1.getRow(j+1).getCell(1).setCellValue(pageByParentId.get(j).getParentId());
							sheet1.getRow(j+1).getCell(1).setCellValue(pageByParentId.get(j).getSeq());
							sheet1.getRow(j+1).getCell(2).setCellValue(pageByParentId.get(j).getName());
							sheet1.getRow(j+1).getCell(3).setCellValue(pageByParentId.get(j).getCode());
							sheet1.getRow(j+1).getCell(4).setCellValue(pageByParentId.get(j).getValue());
							sheet1.getRow(j+1).getCell(5).setCellValue(pageByParentId.get(j).getEnabledFlag().equals("0")?"启用":"失效");
							sheet1.getRow(j+1).getCell(6).setCellValue(pageByParentId.get(j).getDescription());
						}
					}	
					
					
					try {
						workbook.write(os);
					} catch (Exception e) {
						msg="workbook 写入失败!";
						logger.error(e.toString());
						return msg;
					}
				}
			} catch (Exception e) {
				msg="解析XLS格式文件失败!";
				logger.error(e.toString());
				return msg;
			}

		}
		try {
			byte[] content = os.toByteArray();
			InputStream ins = new ByteArrayInputStream(content);
			// 设置response参数，可以打开下载页面
			response.reset();
			response.setContentType("application/vnd.ms-excel;charset=utf-8");
		//	String newName = URLEncoder.encode("exportxml" + System.currentTimeMillis() + ".xlsx", "UTF-8");
			String newName = URLEncoder.encode("tempSysDicExport" + System.currentTimeMillis() + ".xlsx", "UTF-8");
			response.setHeader("Content-Disposition", "attachment;filename=\"" + newName + "\"");
			ServletOutputStream out = response.getOutputStream();
			response.flushBuffer();
			BufferedInputStream bis = null;
			BufferedOutputStream bos = null;
			try {
				bis = new BufferedInputStream(ins);
				bos = new BufferedOutputStream(out);
				byte[] buff = new byte[2048];
				int bytesRead;
				// Simple read/write loop.
				while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
					bos.write(buff, 0, bytesRead);
				}
				out.flush();
			} catch (Exception e) {
				msg=e.toString();
				logger.error(e.toString());
				return msg;
			} finally {
				if (bis != null)
					bis.close();
				if (bos != null)
					bos.close();
				if (os != null)
					os.close();
			}
		} catch (Exception e) {
		    msg="下载文件时异常!";
			logger.error(e.toString());
			return msg;
		}
		deleteFile(newFile);	
		return msg;
	}

	@Override
	public String getSysDicByExcel(String exName, MultipartFile uploadfile, Users user) {
		String msg="";
	//	String name=null;
		String id=null;
		String type=null;
		String code=null;
		String value=null;
		String des=null;Boolean add_update=false;
////////////////////////////////
		List<Dictionary>child=new ArrayList<Dictionary>();
/////////////////////////////////////////////
		InputStream ins = null;
		XSSFWorkbook xwb =null;
		Workbook wb = null;
		try {
			ins = uploadfile.getInputStream();
		   if ("XLSX".equalsIgnoreCase(exName)) {
			   xwb = new XSSFWorkbook(ins); 					 
			}else if("XLS".equalsIgnoreCase(exName)){
                   wb = new HSSFWorkbook(ins);
			}
 if ("XLSX".equalsIgnoreCase(exName)) {
				try {					
					// 获取第一个sheet页
					//XSSFSheet sheet = xwb.getSheetAt(0);	
					//获取父项基本信息
					XSSFSheet sheet = xwb.getSheet("父项基本信息");
					if(sheet.getRow(0).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(0).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(1).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(1).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(2).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(2).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(3).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(3).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(4).getCell(1).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(4).getCell(1).setCellType(XSSFCell.CELL_TYPE_STRING);
					}
					XSSFCell cellid = sheet.getRow(0).getCell(1);//ID					
					XSSFCell celltype= sheet.getRow(1).getCell(1);//字典值类型			
					XSSFCell cellcode = sheet.getRow(2).getCell(1);//代码					
					XSSFCell cellvalue = sheet.getRow(3).getCell(1);//含义				
					XSSFCell celldes = sheet.getRow(4).getCell(1);//描述				
					int cellidtype = cellid.getCellType();
					int celltypetype = celltype.getCellType();
					int cellcodetype = cellcode.getCellType();
					int cellvaluetype = cellvalue.getCellType();								
					int celldestype = celldes.getCellType();
					//cellidtype
					if (cellidtype == XSSFCell.CELL_TYPE_STRING) {
						id = cellid.getStringCellValue();//名称
						if (id == null || "".equals(id)) {
							msg="参数字典父项ID不能为空!";
							return msg;
						}
					} else if (cellidtype == XSSFCell.CELL_TYPE_BLANK) {
						msg="首行第2列输入参数字典父项ID不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					//输入id 是否正确	
					Dictionary dic = dictionaryMapper.selectByPrimaryKey(id);
					if(dic==null){
					//	return "请输入正确参数字典父项ID";
						add_update=true;
					}
					///celltype
					if (celltypetype == XSSFCell.CELL_TYPE_STRING) {
						type = celltype.getStringCellValue();//名称
						if (type == null || "".equals(type)) {
							msg="父项字典值类型不能为空!";
							return msg;
						}
					} else if (celltypetype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第2行第2列输入父项字典值类型不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
				//cellcodetype
					if (cellcodetype == XSSFCell.CELL_TYPE_STRING) {
						code = cellcode.getStringCellValue();
						if (code == null || "".equals(code)) {
							msg="父项代码不能为空!";
							return msg;
						}
					} else if (cellcodetype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第3行第2列输入父项代码不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
			//cellvaluetype
					if (cellvaluetype == XSSFCell.CELL_TYPE_STRING) {
						value = cellvalue.getStringCellValue();
						if (value == null || "".equals(value)) {
							msg="父项含义不能为空!";
							return msg;
						}
					} else if (cellvaluetype == XSSFCell.CELL_TYPE_BLANK) {
						msg="第4行第2列输入父项含义不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}	
			//celldestype
				if(celldestype==XSSFCell.CELL_TYPE_STRING){
					des=celldes.getStringCellValue();
				}
				///////////////////////////////////////////////////////////////////////////////////
				//获取子项基本信息
				XSSFSheet sheet1 = xwb.getSheet("子项基本信息");
				//读取行数
				//int coloumNum=sheet.getRow(0).getPhysicalNumberOfCells();
				//int rowNum=sheet.getLastRowNum();//获得总行数
				int  rowNum = sheet1.getLastRowNum();
				int  colNum = sheet1.getRow(0).getPhysicalNumberOfCells();
				if(rowNum<1||colNum<7){
					return "子项信息为空或列数不足col=7";
				}
				for (int i = 1; i <= rowNum; i++) {
					for (int j = 0; j < colNum; j++) {
						if(sheet1.getRow(i).getCell(j).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){	
							sheet1.getRow(i).getCell(j).setCellType(XSSFCell.CELL_TYPE_STRING);
						}											
					}
				}
//子项ID  不可重复    是否存在
				List<String>tmp=new ArrayList<String>();
				String childId="";
				for (int i = 1; i <= rowNum; i++) {
					Dictionary dictionary=new Dictionary();
					String zxh= null;
					String zlx =null;
					String zdm = null;
					String zhy = null;
					String zqd =null;
					String zms =null;
					XSSFCell cellId = sheet1.getRow(i).getCell(0);
					int cellIdType = cellId.getCellType();
					if (cellIdType == XSSFCell.CELL_TYPE_STRING) {
						childId = cellId.getStringCellValue();//名称
						if (childId == null || "".equals(childId)) {
							msg="子项"+(i+1)+"行ID不能为空!";
							return msg;
						}
					} else if (cellIdType == XSSFCell.CELL_TYPE_BLANK) {
						msg="子项第"+(i+1)+"行ID不能为空!";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					//重复
					if(tmp.contains(childId)){
						return "子项ID重复"+childId;
					}
					tmp.add(childId);
				/////////////////////////////////////////////////////	
					XSSFCell zseq = sheet1.getRow(i).getCell(1);
					XSSFCell zvaluetype = sheet1.getRow(i).getCell(2);
					XSSFCell zcode = sheet1.getRow(i).getCell(3);
					XSSFCell zvalue = sheet1.getRow(i).getCell(4);
					XSSFCell zstart = sheet1.getRow(i).getCell(5);
					XSSFCell zdes = sheet1.getRow(i).getCell(6);
					int z1 = zseq.getCellType();
					int z2 = zvaluetype.getCellType();
					int z3 = zcode.getCellType();
					int z4 = zvalue.getCellType();
					int z5 = zstart.getCellType();
					int z6 = zdes.getCellType();
					if(z1==XSSFCell.CELL_TYPE_STRING){
						zxh=zseq.getStringCellValue();
						if(zxh.endsWith(".0")){
							zxh=zxh.substring(0,zxh.lastIndexOf("."));
						}
						if(!zxh.matches("^[0-9]$")){
							return "子项第"+(i+1)+"行序号非数字!";
						}
						if(zxh==null||"".equals(zxh)){
							return "子项序号不能为空";
						}
					}else if(z1==XSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行序号不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z2==XSSFCell.CELL_TYPE_STRING){
						zlx=zvaluetype.getStringCellValue();
						if(zlx==null||"".equals(zlx)){
							return "子项字典值类型不能为空";
						}
					}else if(z1==XSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行字典值类型不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z3==XSSFCell.CELL_TYPE_STRING){
						zdm=zcode.getStringCellValue();
						if(zdm==null||"".equals(zdm)){
							return "子项代码不能为空";
						}
					}else if(z1==XSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行字代码不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z4==XSSFCell.CELL_TYPE_STRING){
						zhy=zvalue.getStringCellValue();
						if(zhy==null||"".equals(zhy)){
							return "子项含义不能为空";
						}
					}else if(z1==XSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行字含义不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z5==XSSFCell.CELL_TYPE_STRING){
						zqd=zstart.getStringCellValue();
						if(zqd==null||"".equals(zqd)){
							return "子项参数开启不能为空";
						}
					}else if(z1==XSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行字参数开启不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z6==XSSFCell.CELL_TYPE_STRING){
						zms=zdes.getStringCellValue();
					}
					//////////////////////////
					dictionary.setId(childId);
					dictionary.setSeq(Integer.valueOf(zxh));
					dictionary.setName(zlx);
					dictionary.setCode(zdm);
					dictionary.setValue(zhy);
					dictionary.setEnabledFlag((zqd.equals("启用")?"0":"1"));
					if(zms!=null){
						dictionary.setDescription(zms);
					}
					dictionary.setParentId(id);
					dictionary.setStartDateActive(new Date());
					dictionary.setCreatedBy(user.getUserId());
					dictionary.setCreationDate(new Date());
					child.add(dictionary);
				}
			
				} catch (Exception e) {
					logger.error(e.toString());
					msg="导入失败!"+e.toString();
					return msg;
				}finally{
					try {
						if (ins != null) {
							ins.close();
						}
					} catch (Exception e2) {
						logger.error(e2.toString());
						//e2.printStackTrace();
					}
				}
			}else if("XLS".equalsIgnoreCase(exName)){
				try {
					// 获取第一个sheet页
					//XSSFSheet sheet = xwb.getSheetAt(0);	
					//获取父项基本信息
					HSSFSheet sheet = (HSSFSheet) wb.getSheet("父项基本信息");
					if(sheet.getRow(0).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(0).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(1).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(1).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(2).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(2).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(3).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(3).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
					}
					if(sheet.getRow(4).getCell(1).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
						sheet.getRow(4).getCell(1).setCellType(HSSFCell.CELL_TYPE_STRING);
					}
					HSSFCell cellid = sheet.getRow(0).getCell(1);//ID					
					HSSFCell celltype= sheet.getRow(1).getCell(1);//字典值类型			
					HSSFCell cellcode = sheet.getRow(2).getCell(1);//代码					
					HSSFCell cellvalue = sheet.getRow(3).getCell(1);//含义				
					HSSFCell celldes = sheet.getRow(4).getCell(1);//描述				
					int cellidtype = cellid.getCellType();
					int celltypetype = celltype.getCellType();
					int cellcodetype = cellcode.getCellType();
					int cellvaluetype = cellvalue.getCellType();								
					int celldestype = celldes.getCellType();
					//cellidtype
					if (cellidtype == HSSFCell.CELL_TYPE_STRING) {
						id = cellid.getStringCellValue();//名称
						if (id == null || "".equals(id)) {
							msg="参数字典父项ID不能为空!";
							return msg;
						}
					} else if (cellidtype == HSSFCell.CELL_TYPE_BLANK) {
						msg="首行第2列输入参数字典父项ID不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					//输入id 是否正确	
					Dictionary dic = dictionaryMapper.selectByPrimaryKey(id);
					if(dic==null){
					//	return "请输入正确参数字典父项ID";
						add_update=true;
					}
					///celltype
					if (celltypetype == HSSFCell.CELL_TYPE_STRING) {
						type = celltype.getStringCellValue();//名称
						if (type == null || "".equals(type)) {
							msg="父项字典值类型不能为空!";
							return msg;
						}
					} else if (celltypetype == HSSFCell.CELL_TYPE_BLANK) {
						msg="第2行第2列输入父项字典值类型不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
				//cellcodetype
					if (cellcodetype == HSSFCell.CELL_TYPE_STRING) {
						code = cellcode.getStringCellValue();
						if (code == null || "".equals(code)) {
							msg="父项代码不能为空!";
							return msg;
						}
					} else if (cellcodetype == HSSFCell.CELL_TYPE_BLANK) {
						msg="第3行第2列输入父项代码不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
			//cellvaluetype
					if (cellvaluetype == HSSFCell.CELL_TYPE_STRING) {
						value = cellvalue.getStringCellValue();
						if (value == null || "".equals(value)) {
							msg="父项含义不能为空!";
							return msg;
						}
					} else if (cellvaluetype == HSSFCell.CELL_TYPE_BLANK) {
						msg="第4行第2列输入父项含义不能为空";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}	
			//celldestype
				if(celldestype==HSSFCell.CELL_TYPE_STRING){
					des=celldes.getStringCellValue();
				}
	///////////////////////////////////////////////////////
				//获取子项基本信息
				HSSFSheet sheet1 = (HSSFSheet) wb.getSheet("子项基本信息");
				int  rowNum = sheet1.getLastRowNum();
				int  colNum = sheet1.getRow(0).getPhysicalNumberOfCells();
				if(rowNum<1||colNum<7){
					return "子项信息为空或列数不足col=7";
				}
				for (int i = 1; i <= rowNum; i++) {
					for (int j = 0; j < colNum; j++) {
						if(sheet1.getRow(i).getCell(j).getCellType()==HSSFCell.CELL_TYPE_NUMERIC){	
							sheet1.getRow(i).getCell(j).setCellType(HSSFCell.CELL_TYPE_STRING);
						}											
					}
				}
//子项ID  不可重复    是否存在
				List<String>tmp=new ArrayList<String>();
				String childId="";
				for (int i = 1; i <= rowNum; i++) {
					Dictionary dictionary=new Dictionary();
					String zxh= null;
					String zlx =null;
					String zdm = null;
					String zhy = null;
					String zqd =null;
					String zms =null;
					HSSFCell cellId = sheet1.getRow(i).getCell(0);
					int cellIdType = cellId.getCellType();
					if (cellIdType == HSSFCell.CELL_TYPE_STRING) {
						childId = cellId.getStringCellValue();//名称
						if (childId == null || "".equals(childId)) {
							msg="子项"+(i+1)+"行ID不能为空!";
							return msg;
						}
					} else if (cellIdType == HSSFCell.CELL_TYPE_BLANK) {
						msg="子项第"+(i+1)+"行ID不能为空!";
						return msg;
					} else {
						msg="请输入文本格式的基本信息";
						return msg;
					}
					//重复
					if(tmp.contains(childId)){
						return "子项ID重复"+childId;
					}
					tmp.add(childId);
				/////////////////////////////////////////////////////	
					HSSFCell zseq = sheet1.getRow(i).getCell(1);
					HSSFCell zvaluetype = sheet1.getRow(i).getCell(2);
					HSSFCell zcode = sheet1.getRow(i).getCell(3);
					HSSFCell zvalue = sheet1.getRow(i).getCell(4);
					HSSFCell zstart = sheet1.getRow(i).getCell(5);
					HSSFCell zdes = sheet1.getRow(i).getCell(6);
					int z1 = zseq.getCellType();
					int z2 = zvaluetype.getCellType();
					int z3 = zcode.getCellType();
					int z4 = zvalue.getCellType();
					int z5 = zstart.getCellType();
					int z6 = zdes.getCellType();
					if(z1==HSSFCell.CELL_TYPE_STRING){
						zxh=zseq.getStringCellValue();
						if(zxh.endsWith(".0")){
							zxh=zxh.substring(0,zxh.lastIndexOf("."));
						}
						if(!zxh.matches("^[0-9]$")){
							return "子项第"+(i+1)+"行序号非数字!";
						}
						if(zxh==null||"".equals(zxh)){
							return "子项序号不能为空";
						}
					}else if(z1==HSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行序号不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z2==HSSFCell.CELL_TYPE_STRING){
						zlx=zvaluetype.getStringCellValue();
						if(zlx==null||"".equals(zlx)){
							return "子项字典值类型不能为空";
						}
					}else if(z1==HSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行字典值类型不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z3==HSSFCell.CELL_TYPE_STRING){
						zdm=zcode.getStringCellValue();
						if(zdm==null||"".equals(zdm)){
							return "子项代码不能为空";
						}
					}else if(z1==HSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行字代码不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z4==HSSFCell.CELL_TYPE_STRING){
						zhy=zvalue.getStringCellValue();
						if(zhy==null||"".equals(zhy)){
							return "子项含义不能为空";
						}
					}else if(z1==HSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行字含义不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z5==HSSFCell.CELL_TYPE_STRING){
						zqd=zstart.getStringCellValue();
						if(zqd==null||"".equals(zqd)){
							return "子项参数开启不能为空";
						}
					}else if(z1==HSSFCell.CELL_TYPE_BLANK){
						return "子项第"+(i+1)+"行字参数开启不能为空!";
					}else {
						return "请输入文本格式的基本信息";
					}
					if(z6==HSSFCell.CELL_TYPE_STRING){
						zms=zdes.getStringCellValue();
					}
					//////////////////////////
					dictionary.setId(childId);
					dictionary.setSeq(Integer.valueOf(zxh));
					dictionary.setName(zlx);
					dictionary.setCode(zdm);
					dictionary.setValue(zhy);
					dictionary.setEnabledFlag((zqd.equals("启用")?"0":"1"));
					if(zms!=null){
						dictionary.setDescription(zms);
					}
					dictionary.setParentId(id);
					dictionary.setStartDateActive(new Date());
					dictionary.setCreatedBy(user.getUserId());
					dictionary.setCreationDate(new Date());
					child.add(dictionary);
				}
			
				} catch (Exception e) {
					logger.error(e.toString());
					msg="导入失败!"+e.toString();
					return msg;
				}finally{
					try {
						if (ins != null) {
							ins.close();
						}
					} catch (Exception e2) {
						logger.error(e2.toString());
						//e2.printStackTrace();
					}
				}	
			}
		///////////////////////////////////////////////////////////////	
			//开始import 
            Dictionary esd =new Dictionary();
            if(add_update){
            	esd.setId(id);
            	esd.setStartDateActive(new Date());
            	esd.setCreatedBy(user.getUserId());
            	esd.setCreationDate(new Date());
            	//查看是否存在该含义的父节点
        		int num = dictionaryMapper.getParentValueNum(type);
        		if (num > 0) {        			
        			return type+"字典值类型已存在,请重新输入";
        		}
            	esd.setName(type);
            	//查看是否存在该代码的父节点
        		int num2=dictionaryMapper.getParentCodeNum(code);
        		if (num2 > 0) {       			
        			return code+"代码已存在,请重新输入";
        		}
            	esd.setCode(code);
            	int seq=dictionaryMapper.getSeqNum();
            	//SELECT max(SEQ) FROM `hd_dictionary`  ;+1
            	esd.setSeq(++seq);
            	//seq name code value des    
            }else {
            	esd = dictionaryMapper.selectByPrimaryKey(id);		
            	//查看是否存在该含义的父节点
        		int num = dictionaryMapper.getParentValueNum(type);
        		if (num > 0&&!esd.getName().equals(type)) {        			
        			return type+"字典值类型已存在,请重新输入";
        		}
            	esd.setName(type);
            	//查看是否存在该代码的父节点
        		int num2=dictionaryMapper.getParentCodeNum(code);
        		if (num2 > 0&&!esd.getCode().equals(code)) {       			
        			return code+"代码已存在,请重新输入";
        		}
            	esd.setCode(code);
			}
			esd.setLastUpdatedBy(user.getUserId());
			esd.setLastUpdateDate(new Date());
			esd.setValue(value);
			esd.setParentId("-1");
			esd.setDescription(des==null?"":des);
			if(add_update){
				int i=dictionaryMapper.insertSelective(esd);
				if(i<=0){
					return "inser导入失败";
				}
				for (int j = 0; j <child.size(); j++) {
					child.get(j).setParentId(esd.getId());
					//查看是否存在该含义的子节点
					int _num = dictionaryMapper.getNameNum(child.get(j).getParentId(),child.get(j).getName());
					if (_num > 0) {
						dictionaryMapper.deleteByParentId(child.get(j).getParentId());
						dictionaryMapper.deleteByPrimaryKey(child.get(j).getParentId());
						return child.get(j).getName()+"子项字典值类型重复,请重新输入";
					}
					//查看是否存在对应的子节点的代码
					int num=dictionaryMapper.getCodeNum(child.get(j).getParentId(),child.get(j).getCode());
					if(num>0){
						dictionaryMapper.deleteByParentId(child.get(j).getParentId());
						dictionaryMapper.deleteByPrimaryKey(child.get(j).getParentId());
						return child.get(j).getCode()+"子项代码重复,请重新输入!";
					}
					//查看是否存在对应的子节点的含义
					int num2=dictionaryMapper.getValueNum(child.get(j).getParentId(),child.get(j).getValue());
					if(num2>0){
						dictionaryMapper.deleteByParentId(child.get(j).getParentId());
						dictionaryMapper.deleteByPrimaryKey(child.get(j).getParentId());
						return child.get(j).getValue()+"子项含义重复,请重新输入";
					}

					int k=dictionaryMapper.insertSelective(child.get(j));
					if(k<=0){
						//删除父及相关子
						dictionaryMapper.deleteByParentId(child.get(j).getParentId());
						dictionaryMapper.deleteByPrimaryKey(child.get(j).getParentId());
						return "insert子项导入失败";
					}				
				}
			}else {
				int i = dictionaryMapper.updateByPrimaryKey(esd);
				if(i<=0){
					return "update导入失败";
				}				
				for (int j = 0; j <child.size(); j++) {
					Dictionary dic = dictionaryMapper.selectByPrimaryKey(child.get(j).getId());
					if(dic==null){
						//查看是否存在该含义的子节点
						int _num = dictionaryMapper.getNameNum(child.get(j).getParentId(),child.get(j).getName());
						if (_num > 0) {
							return child.get(j).getName()+"子项字典值类型重复,请重新输入";
						}
						//查看是否存在对应的子节点的代码
						int num=dictionaryMapper.getCodeNum(child.get(j).getParentId(),child.get(j).getCode());
						if(num>0){
							return child.get(j).getCode()+"子项代码重复,请重新输入!";
						}
						//查看是否存在对应的子节点的含义
						int num2=dictionaryMapper.getValueNum(child.get(j).getParentId(),child.get(j).getValue());
						if(num2>0){
							return child.get(j).getValue()+"子项含义重复,请重新输入";
						}
						int k=dictionaryMapper.insertSelective(child.get(j));
						if(k<=0){
							return "insert子项导入失败";
						}	
					}else {
						int k=dictionaryMapper.updateByPrimaryKey(child.get(j));
						if(k<=0){
							return "update子项导入失败";
						}
						//查看是否存在该含义的子节点
						int _num = dictionaryMapper.getNameNum(child.get(j).getParentId(),child.get(j).getName());
						if (_num ==2 ) {
							dictionaryMapper.deleteByPrimaryKey(child.get(j).getId());
							return child.get(j).getName()+"子项字典值类型重复,请重新输入";
						}
						//查看是否存在对应的子节点的代码
						int num=dictionaryMapper.getCodeNum(child.get(j).getParentId(),child.get(j).getCode());
						if(num==2){
							dictionaryMapper.deleteByPrimaryKey(child.get(j).getId());
							return child.get(j).getCode()+"子项代码重复,请重新输入!";
						}
						//查看是否存在对应的子节点的含义
						int num2=dictionaryMapper.getValueNum(child.get(j).getParentId(),child.get(j).getValue());
						if(num2==2){
							dictionaryMapper.deleteByPrimaryKey(child.get(j).getId());
							return child.get(j).getValue()+"子项含义重复,请重新输入";
						}
					}
				}
			}
	 ////批量导底部			
			} catch (Exception e) {
				logger.error(e.toString());
				msg="导入失败!";
				return msg+"-----------------"+e.toString();
			}finally{
				try {
					if (ins != null) {
						ins.close();
					}
				} catch (Exception e2) {
					logger.error(e2.toString());
				}
			}	
		//DictUtil.setList();
		return msg;
	}
	
	/**
	 * 根据参数名查询
	 */
	@Override
	public Parameters selectParameterByCode(String code) {
		
		return parametersMapper.selectParameterByCode(code);
	}
	
	/**
	 * 执行sql更新
	 * @param sql
	 * @return
	 */
	public int  executeSQL(String sql){
		return parametersMapper.executeSQL(sql);
	}
	 /**
		 * 执行sql查询
		 * @param sql
		 * @return
		 */
	public List<Map> querySQL(String sql){
		return parametersMapper.querySQL(sql);
	}

	/**
	 * 执行sql查询
	 * @param sql
	 * @return LinkedHashMap
	 */
	public List<LinkedHashMap<String, String>> queryBySQL(String sql){
		return parametersMapper.queryBySQL(sql);
	}
}
