package com.zhhr.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.log4j.Logger;

import com.zhhr.dao.DictionaryMapper;
import com.zhhr.entity.Dictionary;




/**
 * @author :ZCY
 * @version:V1.0
 * @date:2012-4-1 5:08:48 PM
 * @Description:
 */
@SuppressWarnings("unchecked")
public class DictUtil {
	private DictionaryMapper dictionaryMapper=(DictionaryMapper) SpringUtil.getBean("dictionaryMapper");
	
	static Logger logger = Logger.getLogger(DictUtil.class);
	
	//装载系统字典参数的map
	public static Map<String,Map<String,String>> dicMap = new LinkedHashMap<String, Map<String,String>>();
	
	//初始化系统字典参数
	public static void setList(){
		DictUtil dictUtil=new DictUtil();
		List<String> codes = dictUtil.getParentCodes();
		for (String code : codes) {
			Map<String,String> map=new LinkedHashMap<String, String>();
			//查询子节点数据
			List<Dictionary> dicts= dictUtil.getList(code);
			for (Dictionary dictionary : dicts) {
				map.put(dictionary.getCode(), dictionary.getValue());
			}
			dicMap.put(code, map);
		}
	}
		
	//根据父节点code查询子节点code和value
	private List<Dictionary> getList(String code){
		//查询字典表
		List<Dictionary> dicts=dictionaryMapper.getdictByParentValue(code);
		return dicts;
	}
	
	//获取父节点的所有code
	private List<String> getParentCodes(){
		List<String> codes=dictionaryMapper.getParentCodes();
		return codes;
	}
	
	//将map转换为easyui需要的格式
	public static List<Map<String,String>> mapToList(Map<String,String> map){
		List<Map<String,String>> list=new ArrayList<Map<String,String>>();
		for (Entry<String, String> entry : map.entrySet()) {
			Map<String,String> map2=new HashMap<String, String>();
			map2.put("code", entry.getKey());
			map2.put("value", entry.getValue());
			list.add(map2);
		}
		return list;
	}
	/**
	 * 通过父code跟子code获取具体的值
	 * @param parCode
	 * @param subCode
	 * @return
	 */
	public static Dictionary getDictValueByCode(String parCode,String subCode){
		DictUtil dictUtil = new DictUtil();
		List<Dictionary> dicts = dictUtil.getList(parCode);
		for(Dictionary dic:dicts){
			if(subCode.equals(dic.getCode())){
				return dic;
			}
		}
		return null;
	}

	/**
	 * 根据父节点code查询子节点详情
	 * @param parCode
	 * @return
	 */
	public static List<Dictionary> getdictDetailByParentCode(String parCode){
		DictUtil dictUtil = new DictUtil();
		List<Dictionary> dicts = dictUtil.getList(parCode);
		return dicts;
	}

	public static void main(String[] arg){
		System.out.println("自己哦苹果"+ System.getProperty("console.encoding"));


	}
	
}
