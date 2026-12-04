package common_senior_new_d;


import java.sql.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import beans.JavaClassReaderInterface;

//180629 IP地址脱敏	随机IP地址
public class MR4IP implements JavaClassReaderInterface{
	//private  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };	
	private static final String number[] = {"2", "7", "0", "6", "4", "8", "3", "1", "9", "5"};
	private static final String[] CharB={"F", "G", "O", "B", "L", "Q", "U", "V", "H", "Y", "E", "C", "P", "A", "Z", "J", "K", "R","S", "I", "X", "N", "M", "W", "D", "T"};
	private static final String[] CharS={"f", "g", "o", "b", "l", "q", "u", "v", "h", "y", "e", "c", "p", "a", "z", "j", "k", "r","s", "i", "x", "n", "m", "w", "d", "t"};
	private  static Map<String, String> NumberMap = new ConcurrentHashMap<String, String>();
	private  static Map<String, String> CharBMap = new ConcurrentHashMap<String, String>();
	private  static Map<String, String> CharSMap = new ConcurrentHashMap<String, String>();
	//IP数字区
	//private static final String IPNumber[] = {"2", "7", "0", "6", "4", "8", "3", "1", "9", "5"};
	//定义数字泛型
	//private  static Map<String, String> IPNumberMap = new ConcurrentHashMap<String, String>();
	//IP原始区
	private static final String IPsource[] = {
		"88","121","79","239","108","248","246","234","150","19","110","247","180","178","52","184","62","3","84","116","134",
		"118","182","230","177","76","92","25","97","133","212","105","23","49","231","191","47","229","199","1","198",
		"130","55","99","202","77","109","35","51","15","228","113","122","187","173","156","98","253","80","142","140",
		"169","242","127","45","206","64","226","168","144","39","33","95","251","17","91","43","11","26","103","224",
		"217","60","0","221","128","72","161","159","227","73","164","6","186","195","29","171","170","38","222","183",
		"70","194","181","37","69","63","94","165","14","243","96","90","46","2","160","67","192","175","41","244",
		"167","154","138","241","149","235","27","28","126","85","21","211","162","166","102","53","30","151","54","83",
		"220","86","56","219","205","100","190","139","31","82","20","42","119","87","201","238","146","153","189","107",
		"18","24","179","89","48","163","218","196","135","203","16","101","210","232","236","104","4","214","215","147",
		"61","213","208","65","193","10","131","225","125","223","216","141","115","75","117","155","57","249","172","200",
		"148","237","8","93","254","22","252","111","32","59","68","71","250","40","7","78","120","233","158","185",
		"114","124","58","36","197","12","145","106","152","207","136","44","74","112","13","66","129","123","137","255",
		"81","174","245","209","50","176","143","204","34","157","240","9","5","132","188"
		};
	private  static Map<String, String> IPsourceMap =new ConcurrentHashMap<String, String>();
	private  int addnumber = 1;
	//private  String secretkey16 = "5";
	//xxx.xxx.xxx.xxx正则表达式
	private static final String IPregex="(?=(\\b|\\D))(((\\d{1})|([1-9]{1}\\d{1})|(1\\d{1,2})|(2[0-4]\\d)|(25[0-5]))\\.){3}((\\d{1})|([1-9]{1}\\d{1})|(1\\d{1,2})|(2[0-4]\\d)|(25[0-5]))(?=(\\b|\\D))";
	//private static final String IPregex1="(((\\d{1,2})|(1\\d{1,2})|(2[0-4]\\d)|(25[0-5]))\\.){3}((\\d{1,2})|(1\\d{1,2})|(2[0-4]\\d)|(25[0-5]))";
	//静态 初始化
	static{new MR4IP().init();}
	private  void init() {
		int pbl = IPsource.length;
		for(int m=0;m<pbl;m++){
			IPsourceMap.put(IPsource[m], IPsource[(m+addnumber)%IPsource.length]);
		}
		int nbl = number.length;
		for(int m=0;m<nbl;m++){
			NumberMap.put(number[m], number[(m+addnumber)%number.length]);
		}
		int cbl = CharB.length;
		for(int m=0;m<cbl;m++){
			CharBMap.put(CharB[m], CharB[(m+addnumber)%CharB.length]);
		}
		int sbl = CharS.length;
		for(int m=0;m<sbl;m++){
			CharSMap.put(CharS[m], CharS[(m+addnumber)%CharS.length]);
		}		
	}
	@Override
	public String encrypt(String paramStrings) throws Exception {
		//如果脱敏字符串去掉空格后为空，返回空格
		if(isEmpty(paramStrings)){return paramStrings;}		
		StringBuffer sr=new StringBuffer();		
		String val = paramStrings.trim();
	//	int be_length = paramStrings.length();
	//	int af_length = val.length();
		if(val.matches(IPregex)){
			try{
				String[] split = val.split("\\.");
				for (int i = 0; i < split.length; i++) {
					if(i==(split.length-1)){
						sr.append(IPsourceMap.get(split[i]));												
					}else {
						sr.append(IPsourceMap.get(split[i])).append(".");						
					}
				}
			}catch(Exception e){
				return paramStrings;
			}
		}else {
			//return paramStrings;
			//非IP脱敏
			return encrypt0_9a_zA_Z(paramStrings);
		}
		//两头空格
//		if(be_length!=af_length){
//			for (int i = 0; i <be_length-af_length; i++) {
//				sr.append(" ");
//			}
//		}
		return sr.toString();
	}
	//正则表达式
	//((25[0-5]|2[0-4]\d|((1\d{2})|([1-9]?\d)))\.){3}(25[0-5]|2[0-4]\d|((1\d{2})|([1-9]?\d)))
    //((25[0-5])|(2[0-4]\d)|(1\d\d)|([1-9]\d)|\d)(\.((25[0-5])|(2[0-4]\d)|(1\d\d)|([1-9]\d)|\d)){3} 	
	//0-255
	//((\d{1,2})|(1\d{1,2})|(2[0-4]\d)|(25[0-5]))
	//xxx.xxx.xxx.xxx
	//256.1.1.1--56.1.1.1无(((\d{1,2})|(1\d{1,2})|(2[0-4]\d)|(25[0-5]))\.){3}((\d{1,2})|(1\d{1,2})|(2[0-4]\d)|(25[0-5]))
	//边界匹配(?=(\b|\D))(((\d{1,2})|(1\d{1,2})|(2[0-4]\d)|(25[0-5]))\.){3}((\d{1,2})|(1\d{1,2})|(2[0-4]\d)|(25[0-5]))(?=(\b|\D))
	public static void main(String[] args) throws Exception {
		System.out.println("25.1.1.1".trim().matches(IPregex));
		System.out.println("256.1.1.1".trim().matches(IPregex));
		System.out.println("00.1.1.1".trim().matches(IPregex));
		System.out.println("2 5.1.1.1".trim().matches(IPregex));
       MR4IP mr4ip=new MR4IP();
      //String en= mr4ip.encrypt("222.2.22.122");
      //System.out.println(en);
       String test="22.22.22.22";
       String test1="   22.22.22.22";
       String test2="22.22.22.22  ";
       String test3="   22.22.22.22  ";
       System.out.println(mr4ip.encrypt(test));
       System.out.println(mr4ip.encrypt(test1));
       System.out.println(mr4ip.encrypt(test2));
       System.out.println(mr4ip.encrypt(test3));
	}
//////////////////////////////////////////////////////////////////////////////////////////////////////////////
	@Override
	public Date decrypt(Date paramDate) throws Exception {
		return paramDate;
	}
	@Override
	public long decrypt(long paramLong) throws Exception {
		return paramLong;
	}
	@Override
	public String decrypt(String paramString) throws Exception {
		return paramString;
	}
	@Override
	public Date encrypt(Date paramDate) throws Exception {
		return paramDate;
	}
	@Override
	public long encrypt(long data) throws Exception {
		return data;
	}
	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
	}	
	@Override
	public void setParam(Object paramObject) {	
	}
	//脱数字大小写字母
	public String encrypt0_9a_zA_Z(String val){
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
}
