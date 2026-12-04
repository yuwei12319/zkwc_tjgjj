package com.zhhr.controller.file;

import java.util.Arrays;
import java.util.List;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.FileParseEntity;
import com.zhhr.service.FileProcessService;

@Controller
@RequestMapping("/data/fpc")
/**
 * 文件处理Controller
 * @author Administrator
 *
 */
public class FileProcessController extends BaseController {
	
	public Logger logger = Logger.getLogger(getClass());

	private static final long serialVersionUID = 1L;
	
	@Resource
	private FileProcessService fileProcessService;
	

	@RequestMapping("/fileProcess")
	/**
	 * 文件处理
	 * @param inputPath 要处理的文件路径
	 * @throws Exception
	 */
	public void fileProcess(@RequestParam(value="inputPath",required=false )String inputPath)throws Exception{
		logger.info("inputPath="+inputPath);
		//分隔符是不是应该定义在系统变量里面？暂时以一个局部变量能定义
		List<String> splitChars = Arrays.asList("&","#","$");
		Integer compareLineCount = 5;//默认比较5行		
		String batchId = fileProcessService.fileProcess(inputPath, splitChars, compareLineCount);
		logger.info("batchId="+batchId);
	}
	

	@RequestMapping("/queryFileParseResult")
	/**
	 * 文件处理结果查询
	 * @param batchId
	 * @param parseResult 处理结果 0：格式化文件 1：非格式化文件 空串：查询全部
	 * @param splitChar 分隔符，空串查询全部
	 * @param page 查询页码
	 * @param rows 每页记录数
	 */
	public void queryFileParseResult(String batchId,String parseResult,String splitChar,@RequestParam(required=true,defaultValue="1") Integer page,@RequestParam(required=true,defaultValue="10") Integer rows) {
		logger.info("parseResult="+parseResult + " , splitChar=" + splitChar + " , page=" + page + " , rows=" + rows);
		if(StringUtils.isEmpty(parseResult)) {
			parseResult = null;
		}
		if(StringUtils.isEmpty(splitChar)) {
			splitChar = null;
		}
		PageHelper.startPage(page, rows);
		List<FileParseEntity> list = fileProcessService.queryFileParseEntity(batchId,parseResult, splitChar);
		PageInfo<FileParseEntity> pi = new PageInfo<FileParseEntity>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	

}
