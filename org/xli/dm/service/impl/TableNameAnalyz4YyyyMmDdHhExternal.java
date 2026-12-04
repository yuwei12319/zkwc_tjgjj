package org.xli.dm.service.impl;

import org.xli.dm.service.ATableNameAnalyzService;

public class TableNameAnalyz4YyyyMmDdHhExternal extends ATableNameAnalyzService {

	@Override
	public String getReg() {
		return "^.*(_\\d{10}_EXTERNAL)$";
	}

	@Override
	public String getReplace() {
		return "_YYYYMMDDHH_EXTERNAL";
	}

	@Override
	public String getCompareString(String matcherGroupString) {
		return matcherGroupString.replaceFirst("_EXTERNAL", "").replaceFirst("_", "");
	}
	
	@Override
	public String getFatherReg() {
		return "^.*(_YYYYMMDDHH_EXTERNAL)$";
	}
}
