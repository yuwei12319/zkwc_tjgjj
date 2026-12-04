package common_senior_new_d;


import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import beans.JavaClassReaderInterface;

/**
 * 生成唯一仿真电话号码
 * 	  电话号码仿真脱敏成唯一值
 * （1）、11位以及以上（空格之外的位数）： 前四位不变，后面按照数字脱数字，字母脱字母，其他不脱
 * （2）、其他：数字脱数字，字母脱字母，其他不脱。
 * --通用
 * @author Administrator
 *
 */
public class MR4PHONE implements JavaClassReaderInterface{

	private  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
	
	
	//电话号码中的数字
	private static final String phonenumber[] = {
		"2", "7", "0", "6", "4", "8", "3", "1", "9", "5"
	};
	//电话号码中的数字 排除0
		private static final String phoneEli0Number[] = {
			"2", "7", "6", "4", "8", "3", "1", "9", "5"
		};
	//大写字母数组
	private static final String[] CharB={
		"F", "G", "O", "B", "L", "Q", "U", "V", "H", "Y", "E", "C", "P", "A", "Z", "J", "K", "R",
		"S", "I", "X", "N", "M", "W", "D", "T"
	};
	//小写字母数组
	private static final String[] CharS={
		"f", "g", "o", "b", "l", "q", "u", "v", "h", "y", "e", "c", "p", "a", "z", "j", "k", "r",
		"s", "i", "x", "n", "m", "w", "d", "t"
	};
	//定义数字泛型
	private  static Map<String, String> PhoneNumberMap = new ConcurrentHashMap<String, String>();
	//定义数字泛型排除0
	private  static Map<String, String> PhoneEli0NumberMap = new ConcurrentHashMap<String, String>();

	//定义大写字母泛型
	private  static Map<String, String> CharBMap = new ConcurrentHashMap<String, String>();
	//定义小写字母泛型
	private  static Map<String, String> CharSMap = new ConcurrentHashMap<String, String>();
	
	private  int addnumber = 1;
	private  String secretkey16 = "5";
	static{
		new MR4PHONE().init();
	}
	private  void init() {
		int pbl = phonenumber.length;
		int pebl = phoneEli0Number.length;
		int cbl = CharB.length;
		int csl = CharS.length;
		for(int m=0;m<pbl;m++){
			PhoneNumberMap.put(phonenumber[m], phonenumber[(m+addnumber)%phonenumber.length]);
		}
		for(int m=0;m<pebl;m++){
			PhoneEli0NumberMap.put(phoneEli0Number[m], phoneEli0Number[(m+addnumber)%phoneEli0Number.length]);
		}
		for(int i=0;i<cbl;i++){
			CharBMap.put(CharB[i], CharB[(i+addnumber)%CharB.length]);
		}
		for(int i=0;i<csl;i++){
			CharSMap.put(CharS[i], CharS[(i+addnumber)%CharS.length]);
		}
	}
	public long encrypt(long data)throws Exception{
		String datas = String.valueOf(data);
		try{
			datas = encrypt(datas);
			data = Long.valueOf(datas);
		}catch(Exception e){
			return data;
		}
		return data;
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
				if(obj.get("SECRETKEY16")!=null){
					secretkey16 = (String)obj.get("SECRETKEY16");			
				}
			}
			if(countParam(secretkey16,weighty)!=null){
				this.addnumber = Integer.valueOf(countParam(secretkey16,weighty));
			}
			init();
		}catch(Exception e){
			this.addnumber = 1;
			init();
		}
	}
	
	public String countParam(String strings, int[] weighty) {
		if (null == strings || weighty == null) {
			return null;
		}
		
		int len = strings.length();
		int[] weight = new int[len];
        int wl = weighty.length;
		if(wl<len){
			for(int m=0;m<wl;m++){
				weight[m] = weighty[m];
			}
			int k=1;
			for(int n=wl;n<len;n++){
				weight[n] = k;
				k++;
			}
		}else{
			for(int m=0;m<len;m++){
				weight[m] = weighty[m];
			}
		}
		
		char[] strary = strings.toCharArray();
		int[] intstr = new int[len];
		for (int i = 0; i < len; i++) {
			if (strary[i] <= '9' && strary[i] >= '0') {
				intstr[i] = strary[i] - 48;
			} else if (strary[i] >= 'A' && strary[i] <= 'Z') {
				intstr[i] = strary[i] - 55;
			} else if (strary[i] >= 'a' && strary[i] <= 'z') {
				intstr[i] = strary[i] - 87;
			} else {
				return null;
			}
		}
		int cc, dn;
		int sb = 0 ;

		int e = 0;
		for (int i = 0; i < len; i++) {
			cc = (weight[i] * intstr[i]) % 100;
			dn = (cc / 10 + cc % 10) % 11;
			dn = (dn == 10 ? 0 : dn);
			e += dn;
		}
		sb = e;
		
		return String.valueOf(sb);
	}
	
	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
	}
	
	/**
	 * 电话号码仿真脱敏成唯一值
	 * （1）、11位以及以上（空格之外的位数）： 前四位不变，后面按照数字脱数字，字母脱字母，其他不脱
   	 * （2）、其他：数字脱数字，字母脱字母，其他不脱。
	 */
	public String encrypt(String paramStrings)throws Exception{
		//如果脱敏字符串去掉空格后为空，返回空格
		if(isEmpty(paramStrings)){
			return paramStrings;
		}
		
		String val = paramStrings.trim();
		int length = paramStrings.length();
		int trLength = val.length();
		
		//定义电话号码
		String value;
		
		try{
			//11位以及以上（空格之外的位数）： 前四位不变
			if(trLength > 10){
				value = val.substring(0,4) + encrypt_others(val.substring(4));
				
				if(length > trLength){
					value = paramStrings.replaceAll(val, value);
				}
			}else{
				value = encrypt_others(paramStrings);
			}
			
			if(value.length()>paramStrings.length()){
				value = value.substring(0, paramStrings.length());
			}
		}catch(Exception e){
			return paramStrings;
		}
		return value;
	} 
	
	/**
	 * 其他情况（只脱数字，大小写字母）
	 * @author zhanglq
	 * @date 2017-2-20
	 */
	public String encrypt_others(String val){
		int pl = val.length();
		String str = null;
		String value = null;
		StringBuffer sb = new StringBuffer();
		for(int i=0;i<pl;i++){
			str = val.substring(i,i+1);
			
			if(i==0) {
				value = PhoneEli0NumberMap.get(str);
			}else {
				value = PhoneNumberMap.get(str);	
			}
			if(!isEmpty(value)){
				sb.append(value);
			}else{
				value = CharBMap.get(str);
				if(!isEmpty(value)){
					sb.append(value);
				}else{
					value = CharSMap.get(str);
					if(!isEmpty(value)){
						sb.append(value);
					}else{
						sb.append(str);
					}
				}
			}
				
		}
		return sb.toString();
	}
	
	public static void main(String []args)throws Exception{
		int count = 1;
		long start = System.currentTimeMillis();
		MR4PHONE cs = new MR4PHONE();
		long end = System.currentTimeMillis();
		System.out.println("耗时：："+(end-start));
//		for(int i=0;i<count; i++){
//			System.out.println(cs.encrypt("031478787878aaaaa"));
//			System.out.println(cs.encrypt("014-78787878"));
//			System.out.println(cs.encrypt("14-78787878"));
//			System.out.println(cs.encrypt("0314-7878787878"));
//			System.out.println(cs.encrypt("0314-8787878"));
//			System.out.println(cs.encrypt("0314/78787878"));
//			System.out.println(cs.encrypt("031478787878 "));
//			System.out.println(cs.encrypt("314-78787878"));
//			
//		}
		System.out.println("1"+cs.encrypt("  ")+"2");
		
		String str="7787878";
		System.out.println(str+"=>"+Long.valueOf(cs.encrypt(str)));
		str="13522772193";
		System.out.println(str+"=>"+Long.valueOf(cs.encrypt(str)));
	}
}
