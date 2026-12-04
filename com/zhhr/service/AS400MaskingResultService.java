package com.zhhr.service;

import java.util.List;
import java.util.Map;

public interface AS400MaskingResultService {
	
	/**查询AS400脱敏结果
	 * @return
	 */
	List<Map<String, String>> getResults(Map<String,String> params);
	
}
