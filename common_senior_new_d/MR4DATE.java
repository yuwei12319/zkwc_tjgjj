package common_senior_new_d;

import beans.JavaClassReaderInterface;

import java.sql.Timestamp;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/**
 * 按要求脱敏生日日期
 * --通用
 * 生日：（一期实现，不放在模板）
 * （1）、符合日期规则的：按照身份证的生日脱。
 * （2）、其他：0,1,2，9不脱，其他拖成3
 * （3）、满足字符串和日期字段类型。
 */
public class MR4DATE implements JavaClassReaderInterface {

	private  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
	private  int addnumber = 1;
	private  String secretkey16 = "5";
	//数字数组
	public static final String[] Number={
		"5", "3", "6", "8", "7", "4"
	};
	//数字数组
	public static final String[] Number2={
		 "1",  "2",  "9",  "0"
	};
	//大写字母数组
	public static final String[] CharB={
		"T", "D", "H", "G", "Y", "V", "Q", "X", "L", "A", "F", "N", "M", "P", "C", "B", "J", "O", "W", "U",
		"I", "R", "K", "E", "S", "Z"
	};
	//小写字母数组
	public static final String[] CharS={
		"t", "d", "h", "g", "y", "v", "q", "x", "l", "a", "f", "n", "m", "p", "c", "b", "j", "o", "w", "u",
		"i", "r", "k", "e", "s", "z"
	};
	/**
	 * 18位身份证号的正则表达式
	 */
	private String idBirthRegex = "^[0-9]{4}-(0[1-9]|1[0-2])-(0[1-9]|[1,2][0-9]|3[0-1])$";
	private String idBirthRegex1 = "^[0-9]{4}/(0[1-9]|1[0-2])/(0[1-9]|[1,2][0-9]|3[0-1])$";
	private String idBirthRegex2 = "^[0-9]{4}(0[1-9]|1[0-2])(0[1-9]|[1,2][0-9]|3[0-1])$";
	//定义数字数组泛型
	private  static Map<String, String> NumberMap = new ConcurrentHashMap<String, String>();

	private  static Map<String, String> ExcpNumberMap = new ConcurrentHashMap<String, String>();
	//定义大写字母泛型
	private  static Map<String, String> CharBMap = new ConcurrentHashMap<String, String>();
	//定义小写字母泛型
	private  static Map<String, String> CharSMap = new ConcurrentHashMap<String, String>();
	
	static{
		new MR4DATE().init();
	}
	private  void init(){
		int nbl = Number.length;
		int n2 = Number2.length;
		int cbl = CharB.length;
		int csl = CharS.length;
		for(int k=0;k<nbl;k++){
			NumberMap.put(Number[k], Number[(k+addnumber)%nbl]);
		}
		for(int j=0;j<cbl;j++){
			CharBMap.put(CharB[j], CharB[(j+addnumber)%cbl]);
		}
		for(int k=0;k<csl;k++){
			CharSMap.put(CharS[k], CharS[(k+addnumber)%csl]);
		}
		for(int i=0;i<n2;i++){
			ExcpNumberMap.put(Number2[i], Number2[i]);
		}
	}

	public long encrypt(long data) throws Exception {
		String datas = String.valueOf(data);
		try{
			datas = encrypt(datas);
			data = Long.valueOf(datas);
		}catch(Exception e){
			return data;
		}
		return data;
	}
	/**
	 * 生日脱敏
	 */
	public String birthDay(String birthdaystr,SimpleDateFormat format)throws Exception{
		String birthday = "";
		format.setLenient(false);
		try {
			Date date = format.parse(birthdaystr);
		    Calendar c = Calendar.getInstance();
		    c.setTime(date);
		    c.add(Calendar.DATE, -(799+this.addnumber));
		    birthday = format.format(c.getTime());
		} catch (Exception e) {
		    birthday = birthdaystr;
		}
	    return birthday;
	}

	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
	}

	public String encrypt_other(String paramString){
		StringBuilder sb = new StringBuilder();
		String str = null;
		String value = null;
		int pl = paramString.length();
		for(int i=0;i<pl;i++){
			str = paramString.substring(i, i+1);
			value = NumberMap.get(str);//如果为数字
			if(!isEmpty(value)){
				value = ExcpNumberMap.get(str);
				if(isEmpty(value)){//是数字，不是0,1,2,9
					sb.append("3");
				}else{
					sb.append(str);
				}
				
			}else{
				value = CharBMap.get(str);//大写字母
				if(value!=null&&!"".equals(value)){
					sb.append(value);
				}else{
					value = CharSMap.get(str);
					if(value!=null&&!"".equals(value)){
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
	 * 证件号码生日
	 */
	public String encrypt(String paramStrings) throws Exception {

		// 如果字符串为空，返回空格
		if(isEmpty(paramStrings)){
			return paramStrings;
		}
		String dt = paramStrings;
		try{
			
			String paramString = paramStrings.trim();
			int length = paramStrings.length();
			int trLen = paramString.length();
			
			
			// 满足验证方法，为身份证编码 
			if (paramString.matches(idBirthRegex)) {//校验是否为日期格式
				SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
				dt = birthDay(paramString,format);
			}else if(paramString.matches(idBirthRegex1)){
				SimpleDateFormat format = new SimpleDateFormat("yyyy/MM/dd");
				dt = birthDay(paramString,format);
			}else if(paramString.matches(idBirthRegex2)){
				SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");
				dt = birthDay(paramString,format);
			} else{
				dt = encrypt_other(paramString);
			}	
			
			if(length > trLen){
				dt = paramStrings.replaceAll(paramString, dt);
			}

			if(dt.length()>paramStrings.length()){
				dt = dt.substring(0, paramStrings.length());
			}
			
			return dt;
		}catch(Exception e){
			return paramStrings;
		}
		
	}

	public java.sql.Date encrypt(java.sql.Date data) throws Exception {
		java.sql.Date date = data;
		
		try {
	        Calendar c = Calendar.getInstance();
	    	c.setTime(data);
	    	c.add(Calendar.DATE, -(799+this.addnumber));
	    	date = new java.sql.Date(c.getTime().getTime());
		} catch (Exception e) {
	    	return data;
	    }
		return date;
	}
	public Date encrypt(Date data) throws Exception {
		Date date = data;
//		DateFormat df2 = DateFormat.getDateTimeInstance();//可以精确到时分秒
		//data=df2.format(date);
		try {
			Calendar c = Calendar.getInstance();

			c.setTime(data);
			c.add(Calendar.DATE, -(799+this.addnumber));
//			c.add(Calendar.MILLISECOND, -10000000);
			date = new Date(c.getTime().getTime());
			
			
		} catch (Exception e) {
			return  data;
		}
		return  date;
	}
	public Timestamp encrypt(Timestamp data) throws Exception {
		Timestamp date  = data;
		DateFormat df2 = DateFormat.getDateTimeInstance();//可以精确到时分秒
		//data=df2.format(date);
		try {
			Calendar c = Calendar.getInstance();
			
			c.setTime(data);
			c.add(Calendar.DATE, -(799+this.addnumber));
//			c.add(Calendar.MILLISECOND, -10000000);
			date = new Timestamp(c.getTime().getTime());
			
			
		} catch (Exception e) {
			return  data;
		}
		return  date;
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

	public String decrypt(String data) throws Exception {
		return data;
	}

	public java.sql.Date decrypt(java.sql.Date data) throws Exception {
		return data;
	}

	public long decrypt(long data) throws Exception {
		return data;
	}

	
	public static void main(String[] args) {
		try {
			MR4DATE cre = new MR4DATE();
			int count = 1;
			HashMap hm = new HashMap();
			hm.put("SECRETKEY16", "5");
			cre.setParam(hm);
//			 SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");  
			DateFormat df2 = DateFormat.getDateTimeInstance();//可以精确到时分秒
	        Date date=new Date();
	        Timestamp D3=new Timestamp(System.currentTimeMillis());
			for (int i = 0; i < count; i++) {

		/*		java.sql.Date date1 = new java.sql.Date(System.currentTimeMillis());
				System.out.println(df2.format(date));
//				System.out.println(sdf.format("1000-01-01"));
//				System.out.println(cre.encrypt(sdf.format("1000-01-01")));
				System.out.println(date1);
				System.out.println("d3==="+D3);
			System.out.println(cre.encrypt(date));
			System.out.println(cre.encrypt(date1));
			System.out.println(cre.encrypt(D3));*/
				System.out.println(cre.encrypt("快速a健康2010来b说简单快abefghigklmnopqrstuvwxyz看对方深刻的缴费卡上的               "));
				System.out.println(cre.encrypt("2010/49/09"));
				System.out.println(cre.encrypt(201009091));
				System.out.println(cre.encrypt("1992-09-15"));
				System.out.println(cre.encrypt("2010-09-09 17:17:17"));
				System.out.println(cre.encrypt(date));
				System.out.println(cre.encrypt("  \"13080219800629061156        \""));
				System.out.println(cre.encrypt("19891204"));

//				java.sql.Date date1 = new java.sql.Date(System.currentTimeMillis());
//				System.out.println(df2.format(date));
////				System.out.println(sdf.format("1000-01-01"));
////				System.out.println(cre.encrypt(sdf.format("1000-01-01")));
//				System.out.println(date1);
//				System.out.println("d3==="+D3);
//			System.out.println(cre.encrypt(date));
//			System.out.println(cre.encrypt(date1));
//			System.out.println(cre.encrypt(D3));
//				System.out.println(cre.encrypt("快速a健康来b说简单快abefghigklmnopqrstuvwxyz看对方深刻的缴费卡上的               "));
//				System.out.println(cre.encrypt("2010/49/09"));
				System.out.println("10001166---------"+cre.encrypt(10001166));
				/*System.out.println("10001165---------"+cre.encrypt(10001165));
				System.out.println("10001177---------"+cre.encrypt(10001177));
				System.out.println("10001175---------"+cre.encrypt(10001175));
				System.out.println("10001147---------"+cre.encrypt(10001147));
				System.out.println("10001131---------"+cre.encrypt(10001131));
				System.out.println("10001141---------"+cre.encrypt(10001141));
				System.out.println("10000973---------"+cre.encrypt(10000973));
				System.out.println("10000986---------"+cre.encrypt(10000986));*/

//				System.out.println(cre.encrypt("1992-09-15"));
//				System.out.println(cre.encrypt("2010-09-09 17:17:17"));
//				System.out.println(cre.encrypt(date));
//				System.out.println(cre.encrypt("  \"13080219800629061156        \""));
//				System.out.println(cre.encrypt("      "));

			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
