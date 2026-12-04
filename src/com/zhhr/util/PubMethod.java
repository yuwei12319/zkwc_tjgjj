package com.zhhr.util;

import java.util.List;
import java.util.Map;
import java.util.Set;


/** 
 *  
 *  
 */  
public class PubMethod  
{  
	/**
	 * 字符串的连接
	 * @param srcStr
	 * @param addStr
	 * @return
	 * @see [类、类#方法、类#成员]
	 */
	public static StringBuffer concat(StringBuffer srcStr,String addStr){
		if(!PubMethod.isEmpty(srcStr) && srcStr.length()>0 && !PubMethod.isEmpty(addStr)){
			srcStr.append(",").append(addStr);
		}else{
			srcStr.append(addStr);
		}
		return srcStr;
	}
	public static StringBuffer concat(StringBuffer srcStr,String addStr,String splitStr){
		if(PubMethod.isEmpty(addStr)){
			return srcStr;
		}
		if(!PubMethod.isEmpty(srcStr) && srcStr.length()>0 && !PubMethod.isEmpty(addStr)){
			srcStr.append(splitStr).append(addStr);
		}else{
			srcStr.append(addStr);
		}
		return srcStr;
	}
	
	// 判断是否为空。
	public static boolean isEmpty(String Value) {
		return (Value == null || Value.trim().equals(""));
	}

	/*
	 * @function:判空 @author:
	 */
	public static boolean isEmpty(List list) {
		if (list == null || list.size() == 0)
			return true;
		else
			return false;
	}

	/*
	 * @function:判空 @author:
	 */
	public static boolean isEmpty(Set set) {
		if (set == null || set.size() == 0)
			return true;
		else
			return false;
	}

	/*
	 * @function:判空 @author:
	 */
	public static boolean isEmpty(Map map) {
		if (map == null || map.size() == 0)
			return true;
		else
			return false;
	}

	// 判断是否为空。
	public static boolean isEmpty(Object Value) {
		if (Value == null)
			return true;
		else
			return false;
	}
	public static boolean isEmpty(StringBuffer value) {
        if (value == null||value.length()<=0)
            return true;
        else
            return false;
    }

	public static boolean isEmpty(Double value) {
		if (value == null || value.doubleValue() == 0.0)
			return true;
		else
			return false;
	}

	// 判断是否为空。
	public static boolean isEmpty(Long obj) {
		if (obj == null || obj.longValue() == 0)
			return true;
		else
			return false;
	}

	// 判断是否为空。
	public static boolean isEmpty(Object[] Value) {
		if (Value == null || Value.length == 0)
			return true;
		else
			return false;
	}
 
    
}
