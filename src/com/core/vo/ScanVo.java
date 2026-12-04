package com.core.vo;

import java.util.List;
import java.util.Map;

public class ScanVo {
	
	long scan_count;
	
	String scan_value;
	
	Map unmatchMap;
	
	List<String> list;
	
	public Map getUnmatchMap() {
		return unmatchMap;
	}

	public void setUnmatchMap(Map unmatchMap) {
		this.unmatchMap = unmatchMap;
	}

	public long getScan_count() {
		return scan_count;
	}

	public void setScan_count(long scanCount) {
		scan_count = scanCount;
	}

	public String getScan_value() {
		return scan_value;
	}

	public void setScan_value(String scanValue) {
		scan_value = scanValue;
	}

	public List<String> getList() {
		return list;
	}

	public void setList(List<String> list) {
		this.list = list;
	}

	

}
