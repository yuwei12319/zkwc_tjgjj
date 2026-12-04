/**
 * 
 */
package com.zhhr.service;

import com.zhhr.vo.ExportFIleBean;

/**
 * @author ibelieve
 * @date 2017-3-1 下午02:17:41
 */
public interface ExportFileService {

	/**
	 * 导出文件
	 * @author lgw
	 * @date 2017-3-1 下午02:20:58
	 * @param exportFileBean
	 * @return
	 * @int
	 */
	int exportFile(ExportFIleBean exportFileBean);

}
