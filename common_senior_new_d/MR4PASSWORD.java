package common_senior_new_d;



import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import beans.JavaClassReaderInterface;

/**
 *  密码脱敏 （一期实现，不放在模板）
 *  md5加密的16位或者32位数字字母的组合
 * （1）、数字脱数字，字母脱字母（大小写区分），其他不脱。
 * --通用
 * @author Administrator
 *
 */
public class MR4PASSWORD implements JavaClassReaderInterface{

	private  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
	
	
	private int ss=0;
	
	//电话号码中的数字
	private static final String number[] = {
		"2", "7", "0", "6", "4", "8", "3", "1", "9", "5"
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
	private  static Map<String, String> NumberMap = new ConcurrentHashMap<String, String>();
	//定义大写字母泛型
	private  static Map<String, String> CharBMap = new ConcurrentHashMap<String, String>();
	//定义小写字母泛型
	private  static Map<String, String> CharSMap = new ConcurrentHashMap<String, String>();
	
	private  int addnumber = 1;
	private  String secretkey16 = "5";
	static{
		new MR4PASSWORD().init();
	}
	private  void init() {
		int pbl = number.length;
		int cbl = CharB.length;
		int csl = CharS.length;
		for(int m=0;m<pbl;m++){
			NumberMap.put(number[m], number[(m+addnumber)%number.length]);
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
	private   int start = 0;
	private  int end = 0;
	public void setParam(Object paramObject){
		try {
			HashMap obj = (HashMap) paramObject;
			if (obj != null) {
				if (obj.get("RECHAR_END") != null) {
					try {
						end = Integer.parseInt(obj.get("RECHAR_END") + "");
					} catch (Exception e) {
						end = 0;
					}
				}

				if (obj.get("RECHAR_START") != null) {
					try {
						start = Integer.parseInt(obj.get("RECHAR_START") + "");
					} catch (Exception e) {
						start = 0;
					}
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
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
	 * 
	 */
	public String encrypt(String paramStrings)throws Exception{
		//如果脱敏字符串去掉空格后为空，返回空格
		if(isEmpty(paramStrings)){
			return paramStrings;
		}
		
		String value;
		try{
			//171020  qsf 字符定位脱敏  start min=1  end min=1 
			if(start>=1&&end>=start){
				if(end>paramStrings.trim().length()){
					end=paramStrings.trim().length();
				}
				return encrypt_position(paramStrings.trim());
			}else {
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
    
	// start---end 
	private String encrypt_position(String paramStrings) {
		String str = null;
		String value = null;
		StringBuffer sb = new StringBuffer();
		if(start>=1&&start<=end){
			for(int i=0;i<paramStrings.substring(start-1,end).length();i++){
				str=paramStrings.substring(start-1,end).substring(i,i+1);
				value=encrypt_others(str);
				sb.append(value);
			}
			return paramStrings.substring(0,start-1)+sb+paramStrings.substring(end);
		}else {
			return paramStrings;
		}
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
			
			value = NumberMap.get(str);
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
		MR4PASSWORD cs = new MR4PASSWORD();
		Map<String,Integer>map=new HashMap<String, Integer>();
	//	map.put("RECHAR_START", 2);
	//	map.put("RECHAR_END", 3);
		cs.setParam(map);
		//md5加密的16位或者32位数字字母的组合
		for(int i=0;i<count; i++){
			System.out.println(cs.encrypt("031478787878aaaaa321212442323212这样"));
			System.out.println(cs.encrypt("031478787878aaaaa321212442323212"));
			System.out.println(cs.encrypt("031478787878aaaa"));
			System.out.println(cs.encrypt("\"031478787878aaaaa321212442323212\""));
			System.out.println(cs.encrypt("\"031478787878aaaa\""));
			System.out.println(cs.encrypt("\"   031478787878aaaaa321212442323212   \""));
			System.out.println(cs.encrypt("\"   031478787878aaaa   \""));
		}
	}
}
