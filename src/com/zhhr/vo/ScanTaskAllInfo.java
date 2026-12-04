package com.zhhr.vo;

import java.util.List;

import com.zhhr.entity.ScanResults;
 
public class ScanTaskAllInfo {
	private ScanTaskBean scanTaskBean;
	private List<ScanResults> scanResults;
	
	public void setScanResults(List<ScanResults> scanResults) {
		this.scanResults = scanResults;
	}
	public List<ScanResults> getScanResults() {
		return scanResults;
	}
	public void setScanTaskBean(ScanTaskBean scanTaskBean) {
		this.scanTaskBean = scanTaskBean;
	}
	public ScanTaskBean getScanTaskBean() {
		return scanTaskBean;
	}
	
}
