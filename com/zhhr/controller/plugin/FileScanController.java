/**
 * 
 */
package com.zhhr.controller.plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.servlet.http.HttpServletRequest;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import plugin.engines.FileScanThread;

import com.zhhr.controller.BaseController;
import com.zhhr.controller.conf.ScanResultImportController;


/**
 * 中信银行 文件扫描
 * @author lgw
 * @date 2017-4-12 下午02:22:42
 */
@Controller
@RequestMapping("/plugin")
public class FileScanController extends BaseController{

	private List<String> fileList = new ArrayList<String>();
	private Logger logger = Logger.getLogger(FileScanController.class);
	
	@RequestMapping("/fileScan")
	public void fileScan(HttpServletRequest req){
		try {
			fileList.removeAll(fileList);
			String location = req.getParameter("location");
			String encoding = req.getParameter("encoding");
			String separate = req.getParameter("separate");
			String filePath = req.getParameter("filePath");
			
			String[] locs = null;
			if(location.contains(",")){
				locs = location.split(",");
				for(int i = 0;i < locs.length;i++){
					fileScanHandle(locs[i].trim());
				}
			}else{
				fileScanHandle(location.trim());
			}
			if(fileList.size() > 0){
				separate = changeSeparatorToString(separate);
				execScan(encoding,separate,filePath);
			}
			this.easyui_outJsonByMsg("文件扫描成功!");
		} catch (Exception e) {
			this.easyui_outJsonByErrorMsg("文件扫描失败!");
			logger.info("FileScanController.java 文件扫描失败!" + e.getMessage());
		}
	}
	
	/**
	 * 执行扫描
	 * @param encode
	 * @param separate
	 */
	private void execScan(String encoding, String separate,String filePath) {
		// TODO Auto-generated method stub
		ExecutorService service = Executors.newFixedThreadPool(10);
		for (int i = 0; i < fileList.size(); i++) {
			FileScanThread fs = new FileScanThread();
			fs.setEncode(encoding);
			fs.setSeparate(separate);
			fs.setFilepath(filePath);
			fs.setFileList(this.fileList.get(i));
			service.execute(fs);
		}
		service.shutdown();
	}
	
	/**
	 * 递归判断路径是否为目录
	 * @param location
	 */
	private void fileScanHandle(String location) {
		File dir = new File(location);
		if(!dir.exists()){
			logger.info("FileScanController.java fileScanHandle() directory is not found 目录不存在!" + location);
			return;
		}
		File[] files = dir.listFiles();
		if(files.length == 0){
			logger.info("FileScanController.java fileScanHandle() this directory's files counter is zero 目录中文件数为0!" + location);
			return;
		}
		for(int i = 0;i < files.length;i++){
			File file = files[i];
			if(file.isDirectory()){
				fileScanHandle(file.getAbsolutePath());
			}else{
				fileList.add(file.getAbsolutePath());
			}
		}
	}
	
	// 将16进制转为字符串
	private String changeSeparatorToString(String separator) {
		// 正则表达式验证是否是十六进制
		boolean b1 = separator.startsWith("0x");
		boolean b2 = separator.startsWith("0X");
		if (!(b1||b2)) {
			return separator;
		}
		separator = separator.substring(2);
		// 是16进制
		byte[] baKeyword = new byte[separator.length()/2];
		for(int i = 0; i < baKeyword.length; i++){
			try{
				baKeyword[i] = (byte)(0xff & Integer.parseInt(separator.substring(i*2, i*2+2),16));
			}catch(Exception e){
				e.printStackTrace();
			}
		}
  
		try{
			separator = new String(baKeyword, "utf-8");//UTF-16le:Not
		}catch (Exception e1){
			e1.printStackTrace();
		} 
		return separator;
	}
}
