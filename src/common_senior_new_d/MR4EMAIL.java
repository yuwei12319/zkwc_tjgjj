package common_senior_new_d;


import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import beans.JavaClassReaderInterface;

/**
 * 脱敏生成仿真唯一邮箱地址(MAP方式脱敏结果唯一)
 * 邮箱：按照字符脱，@后面不变，数字脱数字，字母脱字母，其他不脱（一期实现，并且放在模板）
 * --通用
 * @author Administrator
 *
 */
public class MR4EMAIL implements JavaClassReaderInterface {
	
//	String param;
	
	private  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
	//
	private static final String[] CharB={
		"Z", "O", "B", "A", "F", "K", "T", "N", "R", "M", "Y", "P", "J", "X", "G", "I", "V", "S", "U", "L", "C", "E", "D", "Q", "H", "W"
	};
	//
	private static final String[] CharS={
		"z", "o", "b", "a", "f", "k", "t", "n", "r", "m", "y", "p", "j", "x", "g", "i", "v", "s", "u", "l", "c", "e", "d", "q", "h", "w"
	};
	//
	private static final String[] Number={
		"4", "6", "3", "1", "0", "7", "9", "2", "5", "8"
	};
	//定义手机前3位泛型
	private  static Map<String, String> CharBMap = new ConcurrentHashMap<String, String>();
	//定义手机前3位泛型
	private  static Map<String, String> CharSMap = new ConcurrentHashMap<String, String>();
	//定义手机前3位泛型
	private  static Map<String, String> NumberMap = new ConcurrentHashMap<String, String>();
	
	private  int addnumber = 1;
	private  String secretkey16 = "5";
	static{
		new MR4EMAIL().init();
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
			
			value = NumberMap.get(str);
			if(value!=null&&!"".equals(value)){//判断是否为数字
				sb.append(value);
			}else{
				value = CharBMap.get(str);
				if(value!=null&&!"".equals(value)){//判断是否为大写字母
					sb.append(value);
				}else{
					value = CharSMap.get(str);
					if(value!=null&&!"".equals(value)){//判断是否为小写字母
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
	 * 脱敏生成唯一仿真邮箱地址
	 * @return
	 * @throws Exception
	 */
	public String encrypt(String paramString)throws Exception{
		
		//如果传入空字符或空格字符串，返回空字符
		if(isEmpty(paramString)){
			return paramString;
		}
		
		int m = paramString.indexOf("@");
		String value;
		StringBuffer sb = new StringBuffer();
		try{
			if(m>0){
				value = sb.append(encrypt_others(paramString.substring(0,m)))
				.append(paramString.substring(m)).toString() ;
			}else{
				value = encrypt_others(paramString);
			}
			
			if(value.length()>paramString.length()){
				value = value.substring(0, paramString.length());
			}
		}catch(Exception e){
			return paramString;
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
//		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//		System.out.println(df.format(new java.util.Date()));
		
		long start = System.currentTimeMillis();
		MR4EMAIL md = new MR4EMAIL();
		for(int i=0;i<2000000;i++){
			md.encrypt( "  zhanglianqi@163.com");
		}
		long end = System.currentTimeMillis();
		System.out.println("耗时：："+(end-start));
		
		int count = 1;
		boolean isPrint = true;
//		for(int i=0;i<count;i++){
//			String css = md.encrypt("　　　　　");
//			if(isPrint){
//				System.out.println(css);
//			}
//		}
//		System.out.println(df.format(new java.util.Date()));
		for(int i=0;i<count;i++){
			long css = md.encrypt(Long.valueOf("678675656456456"));
			if(isPrint){
				System.out.println(css);
			}
		}
//		System.out.println(df.format(new java.util.Date()));
		for(int i=0;i<count; i++){
			String dd = md.encrypt("Slftscflk453456456@163.com");
			if(isPrint){
				System.out.println(dd);
			}
		}
		for(int i=0;i<count; i++){
			String dd = md.encrypt("     ");
			if(isPrint){
				System.out.println(dd);
			}
		}
//		List list = Arrays.asList(Number);
//		Collections.shuffle(list);
//		for(int i=0;i<list.size();i++){
//			System.out.println("'"+list.get(i)+"',");
//		}
//		System.out.println(df.format(new java.util.Date()));
	}
	
}
