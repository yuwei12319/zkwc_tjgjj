package org.xli.dm.service.impl;

import org.xli.dm.service.ATableNameAnalyzService;

public class TableNameAnalyz4YyyyExternal extends ATableNameAnalyzService {

	@Override
	public String getReg() {
		return "^.*(_\\d{4}_EXTERNAL)$";
	}

	@Override
	public String getReplace() {
		return "_YYYY_EXTERNAL";
	}

	@Override
	public String getCompareString(String matcherGroupString) {
		return matcherGroupString.replaceFirst("_EXTERNAL", "").replaceFirst("_", "");
	}
	
	@Override
	public String getFatherReg() {
		return "^.*(_YYYY_EXTERNAL)$";
	}
}
