package com.zhhr.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.log4j.Logger;

import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.entity.MsQuery;
/**
 * @author :ZCY
 * @version:V1.0
 * @date:2012-4-1 5:08:48 PM
 * @Description:
 */
@SuppressWarnings("unchecked")
public class MsQueryUtil {
	private BaseInfoMapper baseInfoMapper=(BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	
	static Logger logger = Logger.getLogger(MsQueryUtil.class);
	
	//装载系统字典参数的map
	public static Map<String,Map<String,String>> dicMap = new LinkedHashMap<String, Map<String,String>>();
	//
	public static Map<String,Map<String,String>> dicParentMap = new LinkedHashMap<String, Map<String,String>>();
	//
//	public static Map<String,Map<String,String>> dicAllMap = new LinkedHashMap<String, Map<String,String>>();
	
	//初始化系统字典参数
	public static void setList(){
		MsQueryUtil dictUtil=new MsQueryUtil();
		List<MsQuery> querylist = dictUtil.getParentQuery();
		String code = null;
		for(MsQuery mq : querylist){
			Map<String,String> parentmap=new LinkedHashMap<String, String>();
			//查询父节点数据
			parentmap.put(mq.getCode(), mq.getDispName());
			code = mq.getCode();
			dicParentMap.put(code, parentmap);
//			dicAllMap.put(code, parentmap);
			Map<String,String> map=new LinkedHashMap<String, String>();
			//查询子节点数据
			List<MsQuery> querys= dictUtil.getList(code);
			for (MsQuery query : querys) {
				map.put(query.getCode(), query.getDispName());
//				dicAllMap.put(query.getCode(), map);
			}
			dicMap.put(code, map);
		}
	}
		
	//根据父节点code查询子节点code和value
	private List<MsQuery> getParentQuery(){
		//查询字典表
		List<MsQuery> querys=baseInfoMapper.getParentQuerys();
		return querys;
	}
	
	private List<MsQuery> getList(String code){
		//查询字典表
		List<MsQuery> querys=baseInfoMapper.getQueryByParentValue(code);
		return querys;
	}
	
	//获取父节点的所有code
	public List<String> getParentCodes(){
		List<String> codes=baseInfoMapper.getParentCodes();
		return codes;
	}
	
	public List<MsQuery> getMsQuery(){
		List<MsQuery> codes=baseInfoMapper.getAllQuerys();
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
	
}
