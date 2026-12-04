package com.zhhr.service;

import java.util.List;

import com.zhhr.entity.TableColumnsTask;
import com.zhhr.vo.TableColumnTaskBean;

public interface TableColumnsTaskService {
	
	public List<TableColumnsTask> getTableColumnsTaskListByTableId(String tableId);
	
	public int modColumnStatus(String columnId,String status);
	
	public List<TableColumnTaskBean> getTableColumnsTaskBeanListByTableId(String tableId);
	
	
	/**
	 * 列任务查询
	 */
	public List<TableColumnTaskBean> getXmlTableColumnsTaskBeanListByTableId(String tableId);

	public List<TableColumnTaskBean> getTableColumnsTaskBeanListMsByTableId(String tableId);
	/**
	 * 判断是否可以进行脱敏对比
	 * @param tableId
	 * @return
	 */
	public String checkCompare(String tableId);

}
