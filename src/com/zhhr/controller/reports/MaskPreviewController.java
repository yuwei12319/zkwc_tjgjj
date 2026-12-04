package com.zhhr.controller.reports;



import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import com.preview.MaskPreviewThread;
import com.zhhr.controller.BaseController;
/**
 * 脱敏预览Controller
 * 2017/4/20
 * @author zhangxiaoshan
 *
 */
@Controller 
@RequestMapping("/mask/preview")

public class MaskPreviewController  extends BaseController  {

	/**
	 * 
	 */
	private static final long serialVersionUID = -5312267939907069389L;
	Logger logger = Logger.getLogger(MaskPreviewController.class);
	
	
	/**
	 * 脱敏预览的执行方法
	 * 封装LikedHashMap
	 * @throws IOException 
	 */
	@RequestMapping("/executeMaskPreview")
	public void toExecuteMaskPreview(String columnNameAndAlgorithmId,String sourceId,String schemas,String tableName,String viewRadio) {
		MaskPreviewThread maskPreviewThread = new MaskPreviewThread(columnNameAndAlgorithmId,sourceId,schemas,tableName,viewRadio);
		maskPreviewThread.mask();
		
		int flag = maskPreviewThread.getFlag();
		
		if(1==flag){
			this.easyui_outJsonList(maskPreviewThread.getList());
		}else{
			JSONObject json = maskPreviewThread.getJson();
			this.easyui_outJson(json);
		}
		
		
	}
	
}
