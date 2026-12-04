package common_senior_new_d;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import beans.JavaClassReaderInterface;

/**
 * 脱敏生成仿真唯一组织机构代码
 *   组织机构代码：
 *	（1）、校验符合组织机构代码规则的：前8位按照字符脱，最后一位计算
 *  （2）、其他：汉字不脱，数字和字母按照字符脱，其他不脱。
 * --通用
 * @author Administrator
 *
 */
public class MR4ORGANIZATION implements JavaClassReaderInterface {

	private static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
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
	//数字数组
	private static final String[] Number={
		"4","0","6","1","5","2","7","3","8","9"
	};
	
	//定义大写字母泛型
	private  static Map<String, String> CharBMap = new ConcurrentHashMap<String, String>();
	//定义小写字母泛型
	private  static Map<String, String> CharSMap = new ConcurrentHashMap<String, String>();
	//定义数字数组泛型
	private  static Map<String, String> NumberMap = new ConcurrentHashMap<String, String>();
	//判断组织结构正则表达式
	private  static String regEx2 = "^[0-9A-Za-z]{8}-?[0-9Xx]$";
	private  int addnumber = 1;
	private  String secretkey16 = "5";
	
	static{
		new MR4ORGANIZATION().init();
	}
	private  void init(){
		int cbl = CharB.length;
		int csl = CharS.length;
		int nbl = Number.length;
		for(int i=0;i<cbl;i++){
			CharBMap.put(CharB[i], CharB[(i+addnumber)%CharB.length]);
		}
		for(int i=0;i<csl;i++){
			CharSMap.put(CharS[i], CharS[(i+addnumber)%CharS.length]);
		}
		for(int i=0;i<nbl;i++){
			NumberMap.put(Number[i], Number[(i+addnumber)%Number.length]);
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
	static int ascNum;
	/**
	 * 获取ASCII码--组织机构末位验证码
	 * @param st
	 * @return
	 */
	public static int getAsc(String st) {
		byte[] gc = st.getBytes();
		ascNum = (int) gc[0] - 55;
		return ascNum;
	}
	/**
	 * 生成末位校验码--组织机构末位验证码
	 * @param sd
	 * @return
	 */
	public String proving(String sd) {
		String yz = "";
		sd = sd.toUpperCase();
		int[] in = { 3, 7, 9, 10, 5, 8, 4, 2 };
		int a = 0;
		int inl = in.length;
		String str;
		int chr;
		for (int i = 0; i < inl; i++) {
			str = sd.substring(i, i + 1);
			chr = str.charAt(0);
			if (chr>=65&&chr<=90) {
				a += in[i] * getAsc(str);
			}else{
				a += in[i] * Integer.parseInt(str);
			}
		}
		int c9 = 11 - a % 11;
		if (c9 == 10) {
			yz = "X";
		} else if (c9 == 11) {
			yz = "0";
		} else {
			yz = c9 + "";
		}
		return yz;
	}
	/**
	 * 验证组织机构代码方法
	 * @param str
	 * @return
	 */
	//验证验证码是否正确
    final static String[] codeNo = { "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "A", "B",   
            "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S",   
            "T", "U", "V", "W", "X", "Y", "Z" };   
    final static String[] staVal = { "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11",   
            "12","13","14","15","16","17","18","19","20","21","22","23","24","25","26","27","28", 
            "29","30","31","32","33","34","35" };   
    final static int[] wi = { 3, 7, 9, 10, 5, 8, 4, 2 };  
	/**
	 * 脱敏生成唯一仿真组织机构代码
	 * @return
	 * @throws Exception
	 */
	public String encrypt_org(String paramString,int pl){
		StringBuilder paramData = new StringBuilder();
		String str = null;
//		int chr = 0;
		String value;
		for(int i=0;i<pl-1;i++){
			str = paramString.substring(i,i+1);
			value = NumberMap.get(str);
			if(value!=null&&!"".equals(value)){
				paramData.append(value);
			}else{
				value = CharSMap.get(str);
				if(value!=null&&!"".equals(value)){
					paramData.append(value);
				}else{
					value = CharBMap.get(str);
					if(value!=null&&!"".equals(value)){
						paramData.append(value);
					}else{
						paramData.append(str);
					}
				}
			}	
		}
		paramData.append(proving(paramData.substring(0,8).toString()));
		return paramData.toString();
	}
	
	
	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
	}
	
	/**
	 * 脱敏入口
	 * 组织机构代码：
   	 *	（1）、校验符合组织机构代码规则的：前8位按照字符脱，最后一位计算
   	 *  （2）、其他：汉字不脱，数字和字母按照字符脱，其他不脱。
	 */
	public String encrypt(String paramStrings)throws Exception{
		
		String paramData = paramStrings;
		try{
			//如果脱敏字符串去掉空格后为空，返回空格
			if(isEmpty(paramStrings)){
				return paramStrings;
			}
			int length = paramStrings.length();
			String val = paramStrings.trim();
			int trLength = val.length();
			boolean isOrg = false;
			
			//Z20221366
			if(9 == trLength || 10 == trLength){//可能是
				
				//判断是否为组织机构代码
				if(val.matches(regEx2)&&(val.substring(trLength-1,trLength)).equals(proving(val.substring(0, 8)))){
					paramData = encrypt_org(val,trLength);
					isOrg = true;
				//非组织机构代码，直接脱敏数字和字母
				}else{
					paramData = encrypt_others(paramStrings);
					trLength = paramData.length();
					if (paramData.matches(regEx2)&&(paramData.substring(trLength-1,trLength)).equals(proving(paramData.substring(0, 8)))) {
						paramData = encrypt_others(paramData);
						// 非组织机构代码
					}
				}
				
				if(isOrg && length>trLength){//保留空格
					paramData = paramStrings.replaceAll(val, paramData);
				}
			}else{//不是
				paramData = encrypt_others(paramStrings);
			}
			
			
			if(paramData.length()>paramStrings.length()){
				paramData = paramData.substring(0, paramStrings.length());
			}
			return paramData;
		}catch(Exception e){
			return paramStrings;
		}
	}
	
	/**
	 * 非身份证号证件脱敏（只脱数字，大小写字母）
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

		if(weighty.length<len){
			for(int m=0;m<weighty.length;m++){
				weight[m] = weighty[m];
			}
			int k=1;
			for(int n=weighty.length;n<len;n++){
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
	public static void main(String []args)throws Exception{
		/*SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		System.out.println(df.format(new java.util.Date()));
		int count = 1;
		boolean isPrint = true;

		for(int i=0;i<count;i++){
			MR4ORGANIZATION md = new MR4ORGANIZATION();
			String css = md.encrypt("天津市23234北城ad区区ADF路楼   ");
			if(isPrint){
				System.out.println(css);
			}
		}
		for(int i=0;i<count; i++){
			MR4ORGANIZATION md = new MR4ORGANIZATION();
			String dd = md.encrypt("863045044");
			String dd1 = md.encrypt("   ");
			String dds = md.proving("69661571-5");
			if(isPrint){
				System.out.println(dd);
				System.out.println(dd1);
				System.out.println(dds);
			}
		}*/
		
		
		
		MR4ORGANIZATION md = new MR4ORGANIZATION();
		
	 	System.out.println("Z20221366==:"+md.encrypt("Z20221366"));
	 	
	 	System.out.println("Z20221382=="+md.encrypt("Z20221382"));
	 	
	 	
	  	//md.proving(sd);1927890214166546
	  	System.out.println("19253091  计算最后一位得到："+md.proving("19253091"));
	  	System.out.println("19278902  计算最后一位得到："+md.proving("19278902"));
	  	System.out.println("14166546  计算最后一位得到："+md.proving("14166546"));
	  	System.out.println("99665212-0 脱敏后得到："+md.encrypt("99665212-0"));
	  	System.out.println(md.encrypt("19253091-0"));
	  	System.out.println(md.encrypt("19253091-1"));
	  	System.out.println(md.encrypt("19253091-2"));
	  	System.out.println(md.encrypt("19253091-3"));
	  	System.out.println(md.encrypt("19253091-4"));
	  	System.out.println(md.encrypt("19253091-5"));
	  	System.out.println(md.encrypt("19253091-6"));
	  	System.out.println(md.encrypt("19253091-7"));
	  	System.out.println(md.encrypt("19253091-8"));
	  	System.out.println(md.encrypt("19253091-9"));
	  	
	}
}
