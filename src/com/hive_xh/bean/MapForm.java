package com.hive_xh.bean;

import java.util.List;
import java.util.Map;

import org.codehaus.jackson.map.ObjectMapper;



public class MapForm {
	public String evaluate(String json) {
        String temp=json;
        if(null!=json   && !"".equals(json) &&!"".equals(json)){
				temp = getMapFromJson(json);
			
        }
        return temp;
    }
	
	private static ObjectMapper objectMapper = new ObjectMapper();
     @SuppressWarnings("unchecked")
     public static String getMapFromJson(String jsonString){
	       // System.out.println(jsonString);
	            Map<String, List<String>> maps = null;
				try {
					maps = objectMapper.readValue(jsonString, Map.class);
				} catch (Exception e) {
					e.printStackTrace();
				} 
	            //System.out.println(maps.size());
	            StringBuilder sb = new StringBuilder();
	            String key;
	            Object values;
	            for (Map.Entry<String, List<String>> entry : maps.entrySet()) {
	                key = entry.getKey();
	                values = entry.getValue();
	                sb.append(key);
	                if (values instanceof List) {
	                    sb.append("\003");
	                    if (((List) values).size() > 0) {
	                        for (String value : (List<String>) values) {
	                            sb.append(value).append("\004");
	                        }
	                        sb.replace(sb.lastIndexOf("\004"), sb.length(), "");
	                    }
	                    sb.append("\002");
	                } else {
	                	 if (values == null&&"".equals(key)) {
		                        sb.append("\002");
		                    }else if(values == null&&(!"".equals(key))){
		                        sb.append("\003").append("\\N").append("\002");
		                    }else if(values != null){
		                    	 sb.append("\003").append(values).append("\002");
		                    }   
	                }
	            }
	            if(sb.toString().endsWith("\002")){
	                sb.replace(sb.lastIndexOf("\002"), sb.length(), "");
	            }
	            return sb.toString();
	}

}
