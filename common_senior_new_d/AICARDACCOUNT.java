package common_senior_new_d;
import java.sql.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import beans.JavaClassReaderInterface;
//20180712百信卡号账号脱敏算法
//算法名称：卡号账号脱敏
//功能：脱敏卡号账号数据;其他：全部位数脱敏，数字脱敏为数字，字母脱敏为字母

/**
 * 生成规则：卡号、账号脱敏为保持原格式的唯一卡号、账号
 * 1）15位数字银行卡号：前8位保留，后7位脱敏
 * 2）16位数字银行卡号：前8位保留，后8位脱敏
 * 3）19位数字银行卡号：前11位保留，后8位脱敏
 * 4) 22位数字客户账号：前12位保留，后10位脱敏
 * 5) 22位数字内部账号：前16位保留，后6位脱敏
 * 判断内部账号、客户卡号：若13、14位数是90，则是内部账号，若是其他则为客户账号。
 */
public class AICARDACCOUNT implements JavaClassReaderInterface{
	//权
	private  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
	//定义大写英文字母数组
	private static final String[] englishsb={"B", "Z", "V", "D", "Q", "E", "K", "P", "M", "J", "H", "U", "X", "R", "T", "Y","F", "N", "G", "C", "W", "S", "L", "O", "A", "I"};
	//定义小写英文字母数组
	private static final String[] englishss={"b", "z", "v", "d", "q", "e", "k", "p", "m", "j", "h", "u", "x", "r", "t", "y","f", "n", "g", "c", "w", "s", "l", "o", "a", "i"};
	//定义数字数组
	private static final String[] Number={"2", "9", "7", "3", "0", "8", "6", "4", "5", "1"};	
	//定义大写英文字母泛型 
	private static Map<String, String> EBcodeMap = new ConcurrentHashMap<String, String>();
	//定义小写英文字母泛型 
	private static Map<String, String> EScodeMap = new ConcurrentHashMap<String, String>();
	//定义数字泛型 
	private static Map<String, String> NcodeMap = new ConcurrentHashMap<String, String>();	
	private int addnumber = 1;
	private String secretkey16 = "5";
	@SuppressWarnings({ "rawtypes" })
	private HashMap obj; //赋值参数
	private StringBuilder sb;//名称	
//	**15位卡号正则表达式： ^\\d{15}$
//	**16位卡号正则表达式： ^\\d{16}$
//	**19位卡号正则表达式： ^\\d{19}$
//	**22位内部账号正则表达式： ^\\d{22}$
//	**22位客户账号正则表达式： ^\\d{22}$
	private static String Card15regEx = "^\\d{15}$";
	private static String Card16regEx = "^\\d{16}$";
	private static String Card19regEx = "^\\d{19}$";
	private static String Account22_inregEx = "^\\d{12}90\\d{8}$";
	private static String Account22regEx = "^\\d{22}$";
	static{
		new AICARDACCOUNT().init();
	}	
	private void init(){
		int ebl = englishsb.length;
		int esl = englishss.length;
		int nbl = Number.length;
		for(int m=0;m<ebl;m++){
			EBcodeMap.put(englishsb[m], englishsb[(m+addnumber)%ebl]);
		}
		for(int n=0;n<esl;n++){
			EScodeMap.put(englishss[n], englishss[(n+addnumber)%esl]);
		}
		for(int o=0;o<nbl;o++){
			NcodeMap.put(Number[o], Number[(o+addnumber)%nbl]);
		}
	}
	public Date decrypt(Date paramDate)throws Exception{
		Date paramData = paramDate;
		return paramData;
	};
	public long decrypt(long paramLong)throws Exception{
	    long paramData = paramLong;
	    return paramData;
	};
	public String decrypt(String paramString)throws Exception{
		String paramData = paramString;
		return paramData;
	};
	public Date encrypt(Date paramDate)throws Exception{
		Date paramData = paramDate ;
		return paramData;
	};
	public long encrypt(long paramLong)throws Exception{
		String datas = String.valueOf(paramLong);
		try{
			datas = encrypt(datas);
			paramLong = Long.valueOf(datas);
		}catch(Exception e){
			return paramLong;
		}
		return paramLong;
	};
	//脱敏唯一仿真卡号账号
	public  String encrypt(String paramStrings)throws Exception{
		//如果脱敏字符串去掉空格后为空，返回空格
		if(isEmpty(paramStrings)){return paramStrings;}
		//保留两边空格
		String[] es = encrypt_s(paramStrings);
		String val = es[1];
		//String val = paramStrings.trim();
		String str;
		String value;
		int ll=val.length();
		sb = new StringBuilder();
		try{
//			 * 1）15位数字银行卡号：前8位保留，后7位脱敏
//			 * 2）16位数字银行卡号：前8位保留，后8位脱敏
            if(val.matches(Card15regEx)||val.matches(Card16regEx)){
            	sb.append(val.substring(0, 8));
            	for (int i = 8; i < ll; i++) {
					str=val.substring(i,i+1);
					value=NcodeMap.get(str);
					sb.append(value);
				}
            }else if (val.matches(Card19regEx)) {
            	//19位数字银行卡号：前11位保留，后8位脱敏
            	sb.append(val.substring(0, 11));
            	for (int i = 11; i < ll; i++) {
					str=val.substring(i,i+1);
					value=NcodeMap.get(str);
					sb.append(value);
				}
			}else if (val.matches(Account22regEx)) {
				//22位数字内部账号：前16位保留，后6位脱敏
				if(val.matches(Account22_inregEx)){
					sb.append(val.substring(0, 16));
	            	for (int i = 16; i < ll; i++) {
						str=val.substring(i,i+1);
						value=NcodeMap.get(str);
						sb.append(value);
					}
				}else {
					//22位数字客户账号：前12位保留，后10位脱敏
					sb.append(val.substring(0, 12));
	            	for (int i = 12; i < ll; i++) {
						str=val.substring(i,i+1);
						value=NcodeMap.get(str);
						sb.append(value);
					}
				}
			}else {
				for (int i = 0; i < ll; i++) {
					str=val.substring(i,i+1);
					value=NcodeMap.get(str);
					if(!isEmpty(value)){
						sb.append(value);
					}else {
						value = EBcodeMap.get(str);//大写
						if(!isEmpty(value)){
							sb.append(value);
						}else{
							value = EScodeMap.get(str);//小写
							if(!isEmpty(value)){
								sb.append(value);
							}else{
								sb.append(str);//![0-9a-zA-Z]原值返回
							}
						}
					}
				}
			}
		}catch(Exception e){
			return paramStrings;
		}	
		if(paramStrings.length()>ll){
			String s[] = encrypt_s(paramStrings);
			return s[0]+sb.toString()+s[2];
		}else {
			return sb.toString();
		}		
	}
    // 判断是否为空。
    public static boolean isEmpty(String val) {return (val == null || val.trim().equals(""));}	
     // 保留字段两边空格
	public String[] encrypt_s(String paramStrings){
		int psl = paramStrings.length();
		String paramString = paramStrings.trim();
		int pl = paramString.length();
		String[] es = {"","",""};
		String psls;
		if(psl==pl){
			es[1] = paramString;
		}else{
			int j=0;
			for(;j<psl;j++){
				psls = paramStrings.substring(j,j+1);
				if(!psls.equals(" ")){
					break;
				}
			}
			if(j>0){
				for(int k=0;k<j;k++){
					es[0] = es[0] + " ";
				}
			}
			es[1] = paramString;
			if((psl-pl)>j){
				int m = psl-pl-j;
				for(int n=0;n<m;n++){
					es[2] = es[2] + " ";
				}
			}
		}
		return es;
	}
	@SuppressWarnings("rawtypes")
	public void setParam(Object paramObject){
		try{
			obj = (HashMap)paramObject;
			if(obj!=null){
				if(obj.get("SECRETKEY16")!=null){
					secretkey16 = (String)obj.get("SECRETKEY16");	
					String add_name = countParam(secretkey16,weighty);
					if(add_name!=null){
						addnumber = Integer.valueOf(add_name);
					}
					try{
						init();
					}catch(Exception e){
						addnumber = 1;
						init();
					}					
				}
			}
		}catch(Exception e){
		}
	}	
	public String countParam(String strings, int[] weighty) {
		if (null == strings || weighty == null) {
			return null;
		}
		
		int len = strings.length();
		int wl = weighty.length;
		int[] weight = new int[len];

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
		AICARDACCOUNT cs = new AICARDACCOUNT();
		System.out.println(cs.encrypt( "刘琨"));
		System.out.println(cs.encrypt( " 刘琨"));
		System.out.println(cs.encrypt( "夏玮 "));
		System.out.println(cs.encrypt( " 夏玮 ")+"-");
		System.out.println(cs.encrypt(11111));
		System.out.println("123456789012345"+"\n"+cs.encrypt( "123456789012345"));
		System.out.println(" 123456789012345 ".length()+"-----"+cs.encrypt( " 123456789012345 ").length());
		System.out.println("1234567890123456"+"\n"+cs.encrypt( "1234567890123456"));
		System.out.println("1234567890123456789"+"\n"+cs.encrypt( "1234567890123456789"));
		System.out.println("1234567890123456789012"+"\n"+cs.encrypt( "1234567890123456789012"));
		System.out.println("1234567890129056789012"+"\n"+cs.encrypt( "1234567890129056789012"));
		System.out.println("  1234567890123456789012"+"\n"+cs.encrypt( "  1234567890123456789012"));
		System.out.println("  1234567890123456789012 "+"\n"+cs.encrypt( "  1234567890123456789012 ")+"--");
	}
}
