package org.xli.dm;

import org.xli.dm.model.Parameter;

public class Constant {

	//数据库类型
	public static final String DBTYPE_DB2 = "DB2DPF";
	public static final String DBTYPE_HIVE = "HIVE";
	public static final String DBTYPE_GBASE = "GBASE";
	//
	public static final String TABLETYPE_MAIN = "MAIN";
	public static final String TABLETYPE_SUB = "SUB";
	public static final String TABLETYPE_COMMON = "COMMON"; 
	//系统参数
	private static final Parameter systemParameter = new Parameter();
	//检查数据量 true检查 false不检查
	public static final String PARAMETER_EXAMINE_COUNT = "PARAMETER_EXAMINE_COUNT";
	
	public static void setSystemParameter(Parameter parameter){
		systemParameter.updateParameter(parameter);
	}
	
	public static Parameter getSystemParameter(){
		return systemParameter;
	}

}
