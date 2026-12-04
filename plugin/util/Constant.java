package plugin.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class Constant {

	public static String templateName = "文件模板";
	public static String bindUser = "longteng";
	public static String deployUrl = "";
	public static boolean isZXYH = false; //默认不是中信银行
	public static Map<String,Integer> zxTmFileCount = new HashMap<String,Integer>();//脱敏文件数量
    public static String[] zxSfType= {"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O","P"};
    public static String[] zxSfName= {"MODELADDRESSMAPU90","MODELBUSINESSMAPU90","MODELIDNUMBERZXU90","MODELMAILBOXMAPU90","MODELNAMESMAPU90","NUMCHR90","MODELORGANIZATIONZXU90","MODELPHONEMAPZXU90","NOTHING1","NOTHING2","MMCYYYUDATE90","FIX90","NUMCHR90","SETNULL90","NUMCHR90","SET0"};
    public static String[] zxSfElementName = {"ChineseAddress","yingyezhizhao","ChineseID","Email","姓名","无具体规则数据脱敏","zuzhijigou","ChineseMobile","依赖脱敏1","依赖脱敏2","横线日期","固定替换","无具体规则数据脱敏","置空","无具体规则数据脱敏",""};
    
    public static String[] zxElseType={"101","113","201"};
    public static String[] zxElseClass={"MODELIDNUMBERZXU90","MODELIDNUMBERZXU90","MODELBUSINESSMAPU90"};
    
    public static List<String> zxSpecialTables = null;//特殊处理的表名
    public static String[] zxSpecialType = {"0","1","2","3","4","5","6","7","8"};//特殊处理的表脱敏类型
    public static String[] zxSpecialValue = {"MODELIDNUMBERZXU90","MODELIDNUMBERZXU90","MODELIDNUMBERZXU90","MODELIDNUMBERZXU90","MODELIDNUMBERZXU90","MODELIDNUMBERZXU90","MODELIDNUMBERZXU90","MODELIDNUMBERZXU90","MODELIDNUMBERZXU90"};//特殊处理的表脱敏算法类
    
    public static Map<String, String> reportTopic = new HashMap<String, String>();
    //public static boolean isClient=false;
    
    static{
    	//f_ci_ent_cust_base_info_s，f_ci_per_cust_base_info_s，f_ci_ent_cust_base_info_l，f_ci_drf_fd_loanapplyer
    	zxSpecialTables = new ArrayList<String>();
    	/*
    	zxSpecialTables.add("f_ci_ent_cust_base_info_s"); 
    	zxSpecialTables.add("f_ci_per_cust_base_info_s");
    	zxSpecialTables.add("f_ci_ent_cust_base_info_l");
    	*/
    	zxSpecialTables.add("f_ci_drf_fd_loanapplyer");
    	
    	reportTopic.put("1", "整批库脱敏");
    	reportTopic.put("2", "日常库脱敏");
    	reportTopic.put("3", "整批文件脱敏");
    	reportTopic.put("4", "日常文件脱敏");
    }
    
    
    public static int getZxIndex(String v){
    	for(int i=0 ;i<zxSfType.length ;i++){
    		if(zxSfType[i].equals(v))
    			return i;
    	}
    	return 100;
    }
    public static int getZxElseIndex(String v){
    	for(int i=0 ;i<zxElseType.length ;i++){
    		if(zxElseType[i].equals(v))
    			return i;
    	}
    	return 100;
    }
    
    public static int getZxSpecialTypeIndex(String v){
    	for(int i=0 ;i<zxSpecialType.length ;i++){
    		if(zxSpecialType[i].equals(v))
    			return i;
    	}
    	return 100;
    }
    
    public static String getElementName(int index){
    	return zxSfElementName[index];
    }
    
    public static String getZxSfName(int index){
    	return zxSfName[index];
    }
    public static void main(String[] args) {
    	int index  = getZxIndex("C");
    	System.out.println(getZxSfName(index));
	}
}