package org.xli.dm.service.impl;

import org.xli.dm.service.ATableNameAnalyzService;

public class TableNameAnalyz4YyyyMmDdHhMmExternal  extends ATableNameAnalyzService{

	@Override
	public String getReg() { 
		return "^.*(_\\d{12}_EXTERNAL)$";
	}

	@Override
	public String getReplace() {
		return "_YYYYMMDDHHMM_EXTERNAL";
	}

	@Override
	public String getCompareString(String matcherGroupString) {
		return matcherGroupString.replaceFirst("_EXTERNAL", "").replaceFirst("_", "");
	}
	
	@Override
	public String getFatherReg() {
		return "^.*(_YYYYMMDDHHMM_EXTERNAL)$";
	}
	
}
