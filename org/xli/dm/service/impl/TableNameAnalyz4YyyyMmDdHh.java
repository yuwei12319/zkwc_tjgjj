package org.xli.dm.service.impl;

import org.xli.dm.service.ATableNameAnalyzService;

public class TableNameAnalyz4YyyyMmDdHh extends ATableNameAnalyzService {

	@Override
	public String getReg() { 
		return "^.*((_\\d{10})(BAK|_BAK|NODROP|_NODROP|NEW|_NEW|_TEST|_TEMP|_MI|_TLBAK|_MPP|_REPORT|_ZQWBAK|_PHOTO_BAK|_TEST_RELA|_TEST_RELA_TEST|_EX|_EX_TEST|_BAK_NODROP|_HIS|_TMP|_NODROP_BAK|_OLD|_NODROP_XDL)?)$";
	}

	@Override
	public String getReplace() {
		return "_YYYYMMDDHH";
	}

	@Override
	public String getCompareString(String matcherGroupString) {
		return matcherGroupString.replaceFirst("_", "");
	}
	
	@Override
	public String getFatherReg() {
		return "^.*(_YYYYMMDDHH)$";
	}
	
	@Override
	public int getSortNum(){
		return 2;
	}
	
	@Override
	public int getFatherNum(){
		return 1;
	}
}
