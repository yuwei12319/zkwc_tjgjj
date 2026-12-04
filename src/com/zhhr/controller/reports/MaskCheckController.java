package com.zhhr.controller.reports;


import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;


import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.core.maskingCheck.MaskCheckThread;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.vo.MaskingCheckBean;


/**
 * 唯约校验Controller
 * 2017/4/28
 * @author wangmin，lihuan
 *
 */
@Controller 
@RequestMapping("/mask/check")
public class MaskCheckController  extends BaseController{

	
	private static final long serialVersionUID = -3571992334411735619L;
	Logger logger = Logger.getLogger(MaskCheckController.class);

	
	/**
	 * 唯约校验的执行方法
	 * 
	 * @throws IOException 
	 */
	@RequestMapping("/executeMaskCheck")
	//@ResponseBody
	public void  executeMaskCheck(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,String sourceId,String schema,String tableName,String columnName,String algorithmId,String sourceType) {
		List<MaskingCheckBean> list=new LinkedList<MaskingCheckBean>();
		if((!"".equals(sourceId.trim()))&&(!"".equals(tableName.trim()))&&(!"".equals(columnName.trim()))&&(!"".equals(algorithmId.trim()))&&(!"".equals(sourceType.trim()))) {
			//logger.info("sourceId="+sourceId+" schema="+schema+" tableName="+tableName+" columnName="+columnName+" algorithmId="+algorithmId);
			MaskCheckThread maskCheckThread = new MaskCheckThread(sourceId.trim(),schema.trim(),tableName.trim(),columnName.trim(),algorithmId.trim(),sourceType.trim());
			LinkedHashMap<Object, Object> repetitionMap =maskCheckThread.mask();
			
			if(repetitionMap!=null&&repetitionMap.size()>0){
				 for (Map.Entry<Object, Object> entry : repetitionMap.entrySet()) {
					   MaskingCheckBean  bean=new MaskingCheckBean();
						bean.setSourceName(String.valueOf(entry.getKey()));
						bean.setTargetName(String.valueOf(entry.getValue()));
						list.add(bean);
				 }
			}	
		}	
		PageHelper.startPage(page, rows);
		PageInfo<MaskingCheckBean> pi = new PageInfo<MaskingCheckBean>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");	
	}
	

}

