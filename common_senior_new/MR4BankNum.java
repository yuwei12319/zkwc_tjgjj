package common_senior_new;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import beans.JavaClassReaderInterface;

/**
 * 脱敏生成仿真唯一银行卡号(MAP方式脱敏结果唯一)
 * 满足银行卡号验证，否则大写字母脱敏成大写字母、小写字母脱敏成小写字母、数字脱敏成数字，其他字符不脱敏
 * --通用
 * 银行卡号（一期实现，不放在模板）
 * （1）、16-19位：前6位不脱，后面的数字脱敏，其他不脱。
 * （2）、其他：汉字不脱，数字和字母按照字符脱，其他不脱。
 * @author Administrator
 */
public class MR4BankNum implements JavaClassReaderInterface {

	private  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
	
	//数字数组
	private static final String[] NumberE={
		"1", "7", "4", "2", "9", "6", "5", "3", "8", "0"
	};
	//大写字母数组
	private static final String[] CharB={
		"R", "N", "Y", "G", "F", "O", "V", "Q", "X", "M", "C", "D", "S", "H", "K", "T", "B", "A", "J", "P",
		"W", "L", "I", "E", "U", "Z"
	};
	//小写字母数组
	private static final String[] CharS={
		"r", "n", "y", "g", "f", "o", "v", "q", "x", "m", "c", "d", "s", "h", "k", "t", "b", "a", "j", "p",
		"w", "l", "i", "e", "u", "z"
	};
	
	//定义数字数组泛型
	private  static Map<String, String> NumberEMap = new ConcurrentHashMap<String, String>();
	private  static Map<String, String> CharBMap = new ConcurrentHashMap<String, String>();
	private  static Map<String, String> CharSMap = new ConcurrentHashMap<String, String>();
	
	private static int addnumber = 1;
	private static String secretkey16 = "5";
	
	static{
		init();
	}
	
	private static void init(){
		int nel = NumberE.length;
        int cbl = CharB.length;
        int csl = CharS.length;
		
		for(int i=0;i<cbl;i++){
			CharBMap.put(CharB[i], CharB[(i+addnumber)%cbl]);
		}
		for(int j=0;j<csl;j++){
			CharSMap.put(CharS[j], CharS[(j+addnumber)%csl]);
		}
		for(int l=0;l<nel;l++){
			NumberEMap.put(NumberE[l], NumberE[(l+addnumber)%nel]);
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
	
	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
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
			
			value = NumberEMap.get(str);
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
	
	
	/**
	 * 脱敏生成唯一仿真银行卡号
	 * @return
	 * @throws Exception
	 */
	public String encrypt(String paramStrings)throws Exception{
		
		//如果传入空字符或空格字符串，返回空字符
		if(isEmpty(paramStrings)){
			return paramStrings;
		}
		
		String val = paramStrings.trim();
		int length = paramStrings.length();
		int trLength = val.length();
		
		String value;
		
		try{
			
			if(trLength > 15 && trLength < 20){
				value = val.substring(0,6) + encrypt_others(val.substring(6));
				
				if(length > trLength){
					value = paramStrings.replaceAll(val, value);
				}
			}else{
				value = encrypt_others(paramStrings);
			}
		}catch(Exception e){
			return paramStrings;
		}
		return value;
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
	public static void main(String []args)throws Exception{
//		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//		System.out.println(df.format(new java.util.Date()));
		MR4BankNum md = new MR4BankNum();
		int count = 1;
		boolean isPrint = true;
		for(int i=0;i<count;i++){
			String css = md.encrypt("　　　　　");
			if(isPrint){
				System.out.println(css);
			}
		}
		for(int i=0;i<count;i++){
			String css = md.encrypt("          ");
			if(isPrint){
				System.out.println(css);
			}
		}
		for(int i=0;i<count; i++){
			String css = md.encrypt("  asdfasdfasdf中华人民共和国  ");
			if(isPrint){
				System.out.println(css);
			}
		}
		for(int i=0; i<count; i++){
			String c = String.valueOf(i).toString();
			if(c.length()<6){
				for(int j=c.length();j<6;j++){
					c = "0"+c;
				}
			}
			String dd = md.encrypt(c+"999999999999");
//			if(isPrint){
//				System.out.println(c);
//			}
			System.out.println(md.encrypt("843360799747392598"));
			System.out.println(md.encrypt("62252120021240789"));
			System.out.println(md.encrypt("62252120021240780x"));
			System.out.println(md.encrypt("6225212002124078002334"));
			System.out.println(md.encrypt(Long.valueOf("6225")));
			System.out.println(md.encrypt("天津市23234北城ad区区ADF路楼   "));
			System.out.println(md.encrypt("   22021119880312152588  "));
		}
	}
}
