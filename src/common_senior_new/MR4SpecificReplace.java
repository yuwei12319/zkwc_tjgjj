package common_senior_new;

import java.util.HashMap;

import beans.JavaClassReaderInterface;

/**
 * 
 * 固定替换（一期实现，不放在模板）
 * （1）、字段类型为字符默认统一脱成“测试”
 * （2）、字段类型为数字的默认统一脱成“0”
 * （3）、支持参数，统一脱成参数值
 * --通用
 * @author Administrator
 *
 */
public class MR4SpecificReplace implements JavaClassReaderInterface{

	
	//类型： type=1 ,从左开始 type=2 从右开始, type=3  从start开始  ,默认type=0
	private static String type = "0";
	private static int start = 0;
	private static int length = 0 ;
	private static String replaceStr = "*";
	
	static{
		init();
	}
	private static void init() {
		
	}
	public long encrypt(long data)throws Exception{
		if("0".equals(type))
			return 0;
		else{
			String datas = String.valueOf(data);
			try{
				datas = encrypt(datas);
				data = Long.valueOf(datas);
			}catch(Exception e){
				return 0;
			}
			return data;
		}
	}
	public java.sql.Date encrypt(java.sql.Date data)throws Exception{
		return data;
	}
	public String decrypt(String data)throws Exception{
		String rdata="";
		return rdata;
	}
	public java.sql.Date decrypt(java.sql.Date data)throws Exception{
		return data;
	}
	public long decrypt(long data)throws Exception{
		return data;
	}
	public void setParam(Object paramObject){
		try{
			HashMap obj = (HashMap)paramObject;
			if(obj!=null){
				if(obj.get("REPLACE_TYPE")!=null){
					type = (String)obj.get("REPLACE_TYPE");			
				}
				if(obj.get("REPLACE_STR")!=null){
					replaceStr = (String)obj.get("REPLACE_STR");			
				}
				
				if(obj.get("REPLACE_LENGTH")!=null){
					try {
						length = Integer.parseInt(obj.get("REPLACE_LENGTH")+"");
					} catch (Exception e) {
						length = 0;
					}		
				}
				
				if(obj.get("REPLACE_START")!=null){
					try {
						start = Integer.parseInt(obj.get("REPLACE_START")+"");
					} catch (Exception e) {
						start = 0;
					}			
				}
			}

		}catch(Exception e){
			e.printStackTrace();
		}
		
//		System.out.println("type::" +type);
//		System.out.println("replaceStr::" +replaceStr);
//		System.out.println("length::" +length);
//		System.out.println("start::" +start);
	}
	
	
	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
	}
	
	/**
	 * 
	 */
	public String encrypt(String paramStrings)throws Exception{
//		System.out.println("type::" +type);
//		System.out.println("replaceStr::" +replaceStr);
//		System.out.println("length::" +length);
//		System.out.println("start::" +start);
		//如果脱敏字符串去掉空格后为空，返回空格
		if(isEmpty(paramStrings)){
			return paramStrings;
		}
		String val = paramStrings.trim();
		
		if("0".equals(type)){
			val = "测试" ;
		}
		else if("1".equals(type)){//从左开始 
			try {
				val = replaceStr + val.substring(length);
			} catch (Exception e) {
				val = replaceStr;
			}
		}
		else if("2".equals(type)){//从右开始
			try {
				val = val.substring(0,val.length() -length) +replaceStr ;
			} catch (Exception e) {
				val = replaceStr;
			}
		}
		else if("3".equals(type)){//从start开始
			try {
				val = val.substring(0,start) +replaceStr + val.substring(start +length);
			} catch (Exception e) {
				val = replaceStr;
			}
		}
		else{
			val = "测试" ;
		}
		
		return val;
	} 
	
	
	
	public static void main(String []args)throws Exception{
		int count = 1;
		MR4SpecificReplace cs = new MR4SpecificReplace();
		type = "3" ;
		length = 5;
		start = 3;
		replaceStr="###";
		for(int i=0;i<count; i++){
			System.out.println(cs.encrypt("031478787878aaaaa"));
			System.out.println(cs.encrypt("014-78787878"));
			System.out.println(cs.encrypt("14-78787878"));
			System.out.println(cs.encrypt("0314-7878787878"));
			System.out.println(cs.encrypt("0314-8787878"));
			System.out.println(cs.encrypt("0314/78787878"));
			System.out.println(cs.encrypt("031478787878 "));
			System.out.println(cs.encrypt("314-78787878"));
			
		}
	}
}
