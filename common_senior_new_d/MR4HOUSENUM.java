package common_senior_new_d;


import java.sql.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import beans.JavaClassReaderInterface;

/**
 * 脱敏生成唯一仿真房产证号，
 * 不动产权证，
 * 不动产登记证
 * (MAP方式脱敏结果唯一)
 * 各省市简称脱敏。数字脱敏成数字、大写字母脱敏成大写字母、小写字母脱敏成小写字母，其他字符不妥敏
 * 数词18个脱敏【八", "二", "一", "三", "捌", "壹", "肆", "柒", "九", "六", "四", "叁", 
				"玖", "七", "十", "亿", "拾"】
 * --通用--高级
 * @author yuw
 *省市简称provinceForShort  ；地市后缀ExceptChar  ； 城市名称 cityAddr；
 * 量词secondnames6 ；数词secondnames7 ；大写字母 englishsb；小写字母englishss ；数字Number
 */
public class MR4HOUSENUM   implements JavaClassReaderInterface{

	private  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
	//省市简称
	private static final String[] provinceForShort ={
		"京","津","沪","渝","冀","豫","云","辽","黑","湘","皖","鲁","新","苏","浙","赣","鄂",
		"桂","甘","晋","蒙","陕","吉","闽","贵","粤","青","藏","川","宁","琼","台","港","澳"
	};
	/*//地市后缀
	private static final String[] exceptChar={
		"省","市","路","街","楼","区","县","乡","镇","村","组","号","座"
	};
	*/
	/*private static final String[] cityAddr={//全是两个字，不要重复,省放前，（北京，天津）市放后，省市中间放西藏
		 "信阳","上海","天津","北京",
		"丹东", "保山", "儋州", "莆田", "临沂", "河源", "济源", "伊春", "赣州", "南充", "烟台", "鄂州", "渭南", "天门",
		"怀化", "中卫", "焦作", "泉州", "亳州", "松原", "滨州", "重庆", "柳州", "鞍山", "海口", "广元", "绥化", "临汾", "仙桃",
		"吉安", "平凉", "邯郸", "白山", "商丘", "苏州", "三亚", "辽阳", "梅州", "福州", "常州", "淄博", "东营", "中山", "鸡西",
		"黄冈", "金昌", "广州", "唐山", "茂名", "承德", "荆州", "开封", "乐山", "太原", "深圳", "宿迁", "延安", "厦门", "南通",
		"商洛", "百色", "宝鸡", "阜阳", "郴州", "万宁", "银川", "南平", "惠州", "大庆", "贵阳", "蚌埠", "钦州", "黑河", "宁波",
		"达州", "黄山", "晋城", "广安", "金华", "淮南", "廊坊", "内江", "南阳", "鹤壁", "丽江", "琼海", "昭通", "白城", "十堰",
		"铜陵", "沧州", "湖州", "忻州", "咸宁", "威海",  "泸州", "株洲", "漳州", "邵阳", "吕梁", "温州", "淮北", "沈阳",
		"三明", "安阳", "青岛", "宁德", "宜昌", "阳泉", "崇左", "许昌", "娄底", "资阳", "泰州", "巢湖", "无锡", "南宁", "西安",
		"汕头", "榆林", "抚顺", "鹰潭", "滁州", "韶关", "宜春", "丽水", "曲靖", "芜湖", "汉中", "绵阳", "莱芜", "扬州", "嘉兴",
		"绍兴", "清远", "宿州", "揭阳", "永州", "东莞", "本溪", "杭州", "拉萨", "固原", "白银", "巴中", "常德", "朝阳", "遂宁",
		"六安", "包头", "长治", "新余", "临沧", "黄石", "安庆", "南昌", "聊城", "乌海", "肇庆", "宣城", "赤峰", "南京", "邢台",
		"安康", "漯河", "台州", "镇江", "郑州", "通辽", "河池", "运城", "济宁", "衡水", "庆阳", "酒泉", "大同", "大连", "梧州",
		"德阳", "营口", "徐州", "潍坊", "来宾", "佛山",  "湘潭", "枣庄", "济南", "北海", "益阳", "舟山", "铁岭", "桂林",
		"潮州", "衢州", "濮阳", "保定", "贵港", "贺州", "合肥", "兰州", "长春", "玉林", "湛江", "德州", "淮安", "自贡", "长沙",
		"九江", "衡阳", "玉溪", "雅安", "吴忠", "阜新", "泰安", "珠海", "天水", "铜川", "张掖", "盐城", "咸阳", "新乡", "锦州",
		"随州", "鹤岗", "萍乡", "洛阳", "日照", "襄樊", "池州", "安顺", "抚州", "江门", "西宁", "朔州", "阳江", "武汉", "盘锦",
		"成都", "周口", "荆门", "思茅", "通化", "陇南", "文昌", "武威", "四平", "定西", "晋中", "孝感", "岳阳", "汕尾", "辽源",
		"眉山", "龙岩", "宜宾", "潜江", "遵义", "昆明", "上饶", "云浮", "菏泽", "东方"
	};*/
	
/*	//量词41个
	private static final String[] secondnames6={
				"版", "把", "杯", "瓣", "磅", "镑", "倍", "辈", "本", "鞭", "遍", "柄", "部", "层",
				"茬", "刹", "场", "尺", "处", "串", "次", "袋", "嘀", "滴", "堆", "队", "吨", "盹",
				"顿", "垛", "番", "幅", "件", "斤", "只", "株", "幢", "组", "尊", "座", "桶"
	};*/
	//数词18个（贰、五、伍、陆在姓氏中）
	private static final String[] secondnames7={
				"八", "二", "一", "三", "捌", "壹", "肆", "柒", "九", "六", "四", "叁", 
				"玖", "七", "十", "亿", "拾"
	};
	
	//定义大写英文字母数组
	private static final String[] englishsb={
		"B", "Z", "V", "D", "Q", "E", "K", "P", "M", "J", "H", "U", "X", "R", "T", "Y",
		"F", "N", "G", "C", "W", "S", "L", "O", "A", "I"
	};
	//定义小写英文字母数组
	private static final String[] englishss={
		"b", "z", "v", "d", "q", "e", "k", "p", "m", "j", "h", "u", "x", "r", "t", "y",
		"f", "n", "g", "c", "w", "s", "l", "o", "a", "i"
	};
	//数字数组
	private static final String[] number={
		"2", "9", "7", "3", "0", "8", "6", "4", "5", "1"
	};
	
	 /**省市简称provinceForShort  ；地市后缀ExceptChar  ； 城市名称 cityAddr；
	 * 量词secondnames6 ；数词secondnames7 ；大写字母 englishsb；小写字母englishss ；数字number*/
	
	//定义省市简称泛型
	private  static Map<String, String> provinceForShortMap = new ConcurrentHashMap<String, String>();
	//定义地市后缀泛型
	private  static Map<String, String> exceptCharMap = new ConcurrentHashMap<String, String>();
	//定义城市名称泛型
	private  static Map<String, String> cityAddrMap = new ConcurrentHashMap<String, String>();
	//量词泛型
	private  static Map<String, String> secondnames6Map = new ConcurrentHashMap<String, String>();
	//数词泛型
	private  static Map<String, String> secondnames7Map = new ConcurrentHashMap<String, String>();
	//大写字母泛型
	private  static Map<String, String> englishsbMap = new ConcurrentHashMap<String, String>();
	//小写字母泛型
	private  static Map<String, String> englishssMap = new ConcurrentHashMap<String, String>();
	//数字泛型
	private  static Map<String, String> numberMap = new ConcurrentHashMap<String, String>();
	
	private  int addnumber = 1;//偏移量
	private  String secretkey16 = "5";
	static{
		new MR4HOUSENUM().init();
	}

	
	private  void init(){
		int pfsl = provinceForShort.length;
		//int ecl = exceptChar.length;
		//int cal = cityAddr.length;
		//int sn6l = secondnames6.length;
		int sn7l = secondnames7.length;
		int esbl = englishsb.length;
		int essl = englishss.length;
		int nl = number.length;
		
		for(int i=0;i<pfsl;i++){
			provinceForShortMap.put(provinceForShort[i], provinceForShort[(i+addnumber)%pfsl]);
		}
		/*for(int j=0;j<ecl;j++){
			exceptCharMap.put(exceptChar[j], exceptChar[(j+addnumber)%ecl]);
		}
		for(int k=0;k<cal;k++){
			cityAddrMap.put(cityAddr[k], cityAddr[(k+addnumber)%cal]);
		}
		for(int m=0;m<sn6l;m++){
			secondnames6Map.put(secondnames6[m],secondnames6[(m+addnumber)%sn6l]);
		}*/
		for(int n=0;n<sn7l;n++){
			secondnames7Map.put(secondnames7[n],secondnames7[(n+addnumber)%sn7l]);
		}
		
		for(int n=0;n<esbl;n++){
			englishsbMap.put(englishsb[n],englishsb[(n+addnumber)%esbl]);
		}
		
		for(int n=0;n<essl;n++){
			englishssMap.put(englishss[n],englishss[(n+addnumber)%essl]);
		}
		
		for(int n=0;n<nl;n++){
			numberMap.put(number[n],number[(n+addnumber)%nl]);
		}
		
	}
	@Override
	public Date decrypt(Date paramDate) throws Exception {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public long decrypt(long paramLong) throws Exception {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public String decrypt(String paramString) throws Exception {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Date encrypt(Date paramDate) throws Exception {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public long encrypt(long paramLong) throws Exception {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public String encrypt(String vals) throws Exception {
		//如果字符串为空，返回空格
		if(vals == null || vals.trim().equals("")){
			return vals;
		}
		
		String val = vals.trim();
		int vall = val.length();
		int valsl = vals.length();
		
		String value;
		if(false){//验证合法性，目前无规则
		
		}else{//按字符串脱敏
			value = encrypt_others(vals);
		}
		
		
		return value;
	}

	@Override
	public void setParam(Object paramObject) {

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

	public String encrypt_others(String paramStrings){
		StringBuilder sb = new StringBuilder();
		
		int pl = paramStrings.length();
		String str = null;
		String value = null;
		for(int i=0;i<pl;i++){
			str = paramStrings.substring(i,i+1);
			
			value = provinceForShortMap.get(str);
			
			if(!isEmpty(value)){
				sb.append(value);
			}else{
				value = exceptCharMap.get(str);
				if(!isEmpty(value)){
					sb.append(value);
				}else{
					value = secondnames6Map.get(str);
					if(!isEmpty(value)){
						sb.append(value);
					}else{
						value = secondnames7Map.get(str);
						if(!isEmpty(value)){
							sb.append(value);
						}else{
							value = englishsbMap.get(str);
							if(!isEmpty(value)){
								sb.append(value);
							}else{
								value = englishssMap.get(str);
								if(!isEmpty(value)){
									sb.append(value);
								}else{
									value = numberMap.get(str);
									if(!isEmpty(value)){
										sb.append(value);
									}else{
										sb.append(str);
									}
								}
							}
						}
					}
				}
			}
			
		}
		
		String mask_after = sb.toString();
		if(mask_after.length()>paramStrings.length()){
			mask_after = mask_after.substring(0, paramStrings.length());
		}
		
		
		return mask_after;
	}
	
	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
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
	
	/**
	 * @param args
	 * @throws Exception 
	 */
	public static void main(String[] args) throws Exception {
		// TODO Auto-generated method stub

		MR4HOUSENUM MR4HOUSENUM = new MR4HOUSENUM();
		//运城市
		
		System.out.println("京（2016） 濮阳 杯 捌  限 不动产权第 0010634========:"+MR4HOUSENUM.encrypt("京（2016） 濮阳 杯 捌  限 不动产权第 0010634"));
		
		System.out.println("京（2016） 延庆区 不动产权第 0010634========:"+MR4HOUSENUM.encrypt("京（2016） 延庆区 不动产权第 0010634"));
		
		
		System.out.println("\"京（2016） 延庆区 不动产权第 0010634\"========:"+MR4HOUSENUM.encrypt("\"京（2016） 延庆区 不动产权第 0010634\""));
		
		
		System.out.println("11000000001========:"+MR4HOUSENUM.encrypt("11000000001"));
		
		
		System.out.println("\"11000000001\"========:"+MR4HOUSENUM.encrypt("\"11000000001\""));
		
		
		System.out.println("36000238119========:"+MR4HOUSENUM.encrypt("36000238119"));
		
		
		System.out.println("\"36000238119\"========:"+MR4HOUSENUM.encrypt("\"36000238119\""));
		
		System.out.println(MR4HOUSENUM.encrypt("031478787878aaaaa321212"));
		System.out.println(MR4HOUSENUM.encrypt("031478787878a"));
		System.out.println(MR4HOUSENUM.encrypt("\"031478787878aaaaa321212\""));
		System.out.println(MR4HOUSENUM.encrypt("\"031478787878a\""));
		System.out.println(MR4HOUSENUM.encrypt("\"   031478787878aaaaa321212   \""));
		System.out.println(MR4HOUSENUM.encrypt("\"   031478787878a   \""));
		
		
	}
}
