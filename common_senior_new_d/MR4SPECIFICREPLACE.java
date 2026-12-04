package common_senior_new_d;

import java.util.HashMap;

import beans.JavaClassReaderInterface;

/**
 * 
 * 固定替换（一期实现，不放在模板） （1）、字段类型为字符默认统一脱成“测试” （2）、支持参数，统一脱成参数值 --通用
 * 
 * @author Administrator
 * 
 */
public class MR4SPECIFICREPLACE implements JavaClassReaderInterface {

	// 类型： type=1 ,从左开始 type=2 从右开始, type=3 从start开始 ,默认type=3
	private String type = "1";
	private int start = 0;
	private int end = 0;
	// private int length = 0 ;
	private String replaceStr = "";

	static {
		new MR4SPECIFICREPLACE().init();
	}

	private void init() {

	}

	public long encrypt(long data) throws Exception {
		if ("0".equals(type))
			return 0;
		else {
			String datas = String.valueOf(data);
			try {
				datas = encrypt(datas);
				data = Long.valueOf(datas);
			} catch (Exception e) {
				return 0;
			}
			return data;
		}
	}

	public java.sql.Date encrypt(java.sql.Date data) throws Exception {
		return data;
	}

	public String decrypt(String data) throws Exception {
		String rdata = "";
		return rdata;
	}

	public java.sql.Date decrypt(java.sql.Date data) throws Exception {
		return data;
	}

	public long decrypt(long data) throws Exception {
		return data;
	}

	public void setParam(Object paramObject) {
		try {
			HashMap obj = (HashMap) paramObject;
			if (obj != null) {
				if (obj.get("REPLACE_TYPE") != null) {
					type = (String) obj.get("REPLACE_TYPE");
				}
				if (obj.get("REPLACE_STR") != null) {
					replaceStr = (String) obj.get("REPLACE_STR");
				}

				if (obj.get("REPLACE_LENGTH") != null) {
					try {
						end = Integer.parseInt(obj.get("REPLACE_LENGTH") + "");
					} catch (Exception e) {
						end = 0;
					}
				}

				if (obj.get("REPLACE_START") != null) {
					try {
						start = Integer.parseInt(obj.get("REPLACE_START") + "") - 1;
					} catch (Exception e) {
						start = 0;
					}
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
	}

	/**
	 * 
	 */
	public String encrypt(String paramStrings) throws Exception {
		
		
		//System.out.println(">>>>>>>>>>>>>>FFFFFFFFFFFFFFFFF!!!!!!!!!!!!!!");
		// 如果脱敏字符串去掉空格后为空，返回空格
		
		if(null==paramStrings){
			return null;
		}
		
		if (isEmpty(paramStrings)) {
			return paramStrings;
		}
		String val = paramStrings.trim();

		if ("0".equals(type)) {
			val = paramStrings.trim();
		} else if ("1".equals(type)) {// 从左开始
			try {
				val = replaceStr + val.substring(end);
			} catch (Exception e) {
				val = replaceStr;
			}
		} else if ("2".equals(type)) {// 从右开始
			try {
				val = val.substring(0, val.length() - end) + replaceStr;
			} catch (Exception e) {
				val = replaceStr;
			}
		} else if ("3".equals(type)) {// 从start开始
			try {
				
				// System.out.println("paramStrings.length() - 1==:"+(paramStrings.length() - 1));
				// System.out.println("start==:"+start);
				// System.out.println("end==:"+end);
				if (start >= 0 && end > 0 && start <= end
						//&& start < paramStrings.length() - 1) {
						&& start < paramStrings.length()) {
					// 自定义
					if (end < paramStrings.length()) {
						val = val.substring(0, start) + replaceStr
								+ val.substring(end, val.length());
					} else {
						val = val.substring(0, start) + replaceStr;
					}
				} else if (start == -1 && end == 0) {
					// 全部
					val = replaceStr;
				}
			} catch (Exception e) {
				val = paramStrings.trim();
				;
			}
		} else {
			val = paramStrings.trim();
		}
		if (val.length() > paramStrings.length() && start != 1 && end != 0) {
			val = val.substring(0, paramStrings.length());
		}
		/*
		 * System.out.println("start***************"+start);
		 * System.out.println("end***************"+end);
		 * System.out.println("替换字符串***************="+replaceStr);
		 * System.out.println("脱敏前***************="+paramStrings);
		 * System.out.println("脱敏后***************="+val);
		 */
		return val;
	}

	public static void main(String[] args) throws Exception {
		int count = 1;
		MR4SPECIFICREPLACE cs = new MR4SPECIFICREPLACE();
		HashMap obj = new HashMap();
		
		
		/*obj.put("REPLACE_STR", "*");
		obj.put("REPLACE_TYPE", "3");
		obj.put("REPLACE_LENGTH", 1);
		obj.put("REPLACE_START", 0);*/
		
		/*REPLACE_LENGTH      5
		REPLACE_START       3
		REPLACE_STR         @@@
		REPLACE_TYPE        3*/
		obj.put("REPLACE_LENGTH", 5);
		obj.put("REPLACE_START", 3);
		obj.put("REPLACE_STR", "@");
		obj.put("REPLACE_TYPE", "3");// 类型： type=1 ,从左开始 type=2 从右开始, type=3 从start开始 ,默认type=3
		cs.setParam(obj);
		for (int i = 0; i < count; i++) {
			//String str = "1234";
			String str = "11";
			String str1 = cs.encrypt(str);
			System.out.println(str + "----->" + str1);
			
		}
	}
}
