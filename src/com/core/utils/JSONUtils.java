package com.core.utils;

import beans.JavaClassReaderInterface;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import java.util.List;
import java.util.Map;

public class JSONUtils {
	/**
	 *  脱敏递归
	 * @param map
	 * @param colNames
	 * @param clReader
	 * @param parentKey
	 * @throws Exception
	 */
	public static void recursionJSON(Map<String, Object> map, List colNames, JavaClassReaderInterface[] clReader,
			String parentKey) throws Exception {
		parentKey = parentKey + ("".equals(parentKey) ? "" : ".");
		int index = -1;
		for (Map.Entry<String, Object> entry : map.entrySet()) {
			if ((entry.getValue() instanceof JSONObject)) {
				recursionJSON((JSONObject) entry.getValue(), colNames, clReader, parentKey + (String) entry.getKey());
			} else if ((entry.getValue() instanceof JSONArray)) {
				recursionJSONArray((JSONArray) entry.getValue(), colNames, clReader,
						parentKey + (String) entry.getKey());
			} else {
				index = colNames.indexOf(parentKey + (String) entry.getKey());
				if (index != -1) {
					entry.setValue(clReader[index].encrypt(String.valueOf(entry.getValue())));
				}
			}
		}
	}
	/**
	 *  脱敏递归
	 * @param map
	 * @param colNames
	 * @param clReader
	 * @param parentKey
	 * @throws Exception
	 */
	private static void recursionJSONArray(JSONArray jsonArray, List colNames, JavaClassReaderInterface[] clReader,
			String parentKey) throws Exception {
		for (Object obj : jsonArray) {
			recursionJSON((JSONObject) obj, colNames, clReader, parentKey);
		}
	}
	/**
	 *  扫描递归
	 * @param map
	 * @param colNames
	 * @param clReader
	 * @param parentKey
	 * @throws Exception
	 */
	public static void recursionJSON(Map<String, Object> map, Map<String, String> scanMap, String parentKey) {
		parentKey = parentKey + ("".equals(parentKey) ? "" : ".");
		for (Map.Entry<String, Object> entry : map.entrySet()) {
			if ((entry.getValue() instanceof JSONObject)) {
				recursionJSON((JSONObject) entry.getValue(), scanMap, parentKey + (String) entry.getKey());
			} else if ((entry.getValue() instanceof JSONArray)) {
				recursionJSONArray((JSONArray) entry.getValue(), scanMap, parentKey + (String) entry.getKey());
			} else {
				scanMap.put(parentKey + (String) entry.getKey(), String.valueOf(entry.getValue()));
			}
		}
	}
	/**
	 *  扫描递归
	 * @param map
	 * @param colNames
	 * @param clReader
	 * @param parentKey
	 * @throws Exception
	 */
	private static void recursionJSONArray(JSONArray jsonArray, Map<String, String> scanMap, String parentKey) {
		for (Object obj : jsonArray) {
			recursionJSON((JSONObject) obj, scanMap, parentKey);
		}
	}
	
/**
 * 判断字符串是否为json
 *
 * Title: isJSONValid
 *
 * Description: 
 * 
 * @param jsonStr
 * @return
 *
 */
	public final static boolean isJSONValid(String jsonStr) {
		if (jsonStr == null || "".equals(jsonStr.trim())) {
			return false;
		} else {

			try {
				JSONObject.parseObject(jsonStr);
			} catch (JSONException ex) {
				try {
					JSONObject.parseArray(jsonStr);
				} catch (JSONException ex1) {
					return false;
				}
			}
			return true;
		}

	}
}
