package com.zhhr.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.Parameters;

/**
 * @author zhhr 系统参数工具
 */
public class ParamUtil {
	private ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");

	static Logger logger = Logger.getLogger(ParamUtil.class);
	
	//装载系统字典参数的map
	public static Map<String,String> paramMap = new LinkedHashMap<String, String>();
	
	//初始化系统参数
	public static void setParam(){
		paramMap.clear();
		ParamUtil paramUtil=new ParamUtil();
		List<Parameters> parameters = paramUtil.getParameters();
		for (Parameters parameter : parameters) {
			paramMap.put(parameter.getCode(), parameter.getValue());
		}
	}
	
	//获取所有系统参数
	private List<Parameters> getParameters(){
		List<Parameters> parameters = parametersMapper.getparameters();
		return parameters;
	}
	
	/**
	 * 通过code返回系统参照值
	 * @param code
	 * @return
	 */
	public static String getParamValue(String code){
		String value =paramMap.get(code);
		
		if(null==value){
//			logger.error("系统参数["+code+"]获取内容为空!重新加载数据..");
			paramMap.clear();
			ParamUtil paramUtil=new ParamUtil();
			List<Parameters> parameters = paramUtil.getParameters();
			for (Parameters parameter : parameters) {
				paramMap.put(parameter.getCode(), parameter.getValue());
			}
			
			value =paramMap.get(code);
		}
		
		if(null==value){
		//	logger.error("系统参数["+code+"]获取内容依然为空!从数据库中加载数据..");
				ParamUtil paramUtil=new ParamUtil();
				return paramUtil.getDBParamValue(code);
		}
		
		return value;
	}
	
	public static Parameters getParam(String code){
		ParamUtil paramUtil=new ParamUtil();
		return  paramUtil.parametersMapper.selectParameterByCode(code);
	}
	
	/**
	 * 通过code返回系统参照值
	 * @param code
	 * @return
	 */
	public String getDBParamValue(String code){

		
	return parametersMapper.getValueByCode(code);
	}
	
	
}
