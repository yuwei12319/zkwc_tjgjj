package org.xli.dm.service.impl;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.xli.dm.service.ATableNameAnalyzService;

public class TableNameAnalyz4Yyyy extends ATableNameAnalyzService {

	@Override
	public String getReg() { 
//		return "^.*(_\\d{4})$";
		return "^.*((_\\d{4})(BAK|_BAK|NODROP|_NODROP|NEW|_NEW|_TEST|_TEMP|_MI|_TLBAK|_MPP|_REPORT|_ZQWBAK|_PHOTO_BAK|_TEST_RELA|_TEST_RELA_TEST|_EX|_EX_TEST|_BAK_NODROP|_HIS|_TMP|_NODROP_BAK|_OLD|_NODROP_XDL)?)$";
	}

	@Override
	public String getReplace() {
		return "_YYYY";
	}

	@Override
	public String getCompareString(String matcherGroupString) {
		return matcherGroupString.replaceFirst("_", "");
	}

	@Override
	public String getFatherReg() {
		return "^.*(_YYYY)$";
	}
	
	@Override
	public int getSortNum(){
		return 2;
	}
	
	@Override
	public int getFatherNum(){
		return 1;
	}
	
	public static void main(String[] args) throws Exception {
		TableNameAnalyz4Yyyy t = new TableNameAnalyz4Yyyy();
		String stName = "A24003_BI_INT_ITEM_2017_BAK";
		String ftName = "A24003_BI_INT_ITEM_YYYY";
		String regex="";
		Pattern p = null;
		Matcher matcher = null;
		//父表规则表达式
//		regex=".*\\((.*?)\\).*";
//		p = Pattern.compile(regex);
//		matcher = p.matcher(t.getReg());
//		matcher.find();
//		System.out.println(matcher.group());
//		System.out.println(matcher.group(0));
//		System.out.println(matcher.group(1));
//		System.out.println(t.getReg().replace(matcher.group(1), t.getReplace()));
//		String reg = t.getReg().replace(matcher.group(1), t.getReplace());
		//父表规则表达式测试
//		p =Pattern.compile(t.getFatherReg());
//		matcher= p.matcher(ftName);
//		System.out.println(matcher.find());
		//验证子表规则
		p = Pattern.compile(t.getReg());
		matcher = p.matcher(stName);
		System.out.println(matcher.find());
		System.out.println(matcher.groupCount());
		System.out.println(matcher.group(t.getFatherNum()));
		System.out.println(matcher.group(t.getSortNum()));
		System.out.println(matcher.group(3));
	}
}
