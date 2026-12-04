package com.zhhr.util.json;

import java.util.ArrayList;
import java.util.List;
/**
 * 为返回结果生成JSON格式提供的工具类
 * @author Administrator
 *
 * @param <T>
 */
public class ListRange<T> {
	/** 调用是否成功*/
	boolean success;
	String message;
	
	/**查询结果总记录数*/
	long totalSize;
	
	/**返回结果集合*/
	List<T> list;
	
	//easyuid 输出的格式
	long total;
	List<T> rows;
	public ListRange() {
		this.totalSize = 0;
		this.list = new ArrayList<T>();
	}

	public long getTotalSize() {
		return totalSize;
	}

	public void setTotalSize(long totalSize) {
		this.totalSize = totalSize;
	}

	public List<T> getList() {
		return list;
	}

	public void setList(List<T> list) {
		this.list = list;
	}

	public boolean isSuccess() {
		return success;
	}

	public void setSuccess(boolean success) {
		this.success = success;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}
	
	
	public long getTotal() {
		return total;
	}

	public void setTotal(long total) {
		this.total = total;
	}

	public List<T> getRows() {
		return rows;
	}

	public void setRows(List<T> rows) {
		this.rows = rows;
	}
}