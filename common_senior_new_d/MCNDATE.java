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

//import 中信UTF8_90.MMCYYYUDATE90;


/**
 * 按要求脱敏生日日期
 * --通用
 * 生日：（一期实现，不放在模板）
 * （1）、符合日期规则的：按照身份证的生日脱。
 * （2）、其他：不符合日期规则不脱敏
 * （3）、满足字符串和日期字段类型。
 */
public class MCNDATE implements JavaClassReaderInterface {

	// 日期正则表达式
		private static String idBirthRegex = "^[0-9]{4}-(0[1-9]|1[0-2])-(0[1-9]|[1,2][0-9]|3[0-1])$";
		private static String idBirthRegex1 = "^[0-9]{4}/(0[1-9]|1[0-2])/(0[1-9]|[1,2][0-9]|3[0-1])$";
		private static String idBirthRegex2 = "^[0-9]{4}(0[1-9]|1[0-2])(0[1-9]|[1,2][0-9]|3[0-1])$";
		private static String idBirthRegex3 = "^\\+[0-9]{4}(0[1-9]|1[0-2])(0[1-9]|[1,2][0-9]|3[0-1])\\.$";
		private static final int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
		
		private HashMap obj; //赋值参数
		private int addnumber = 1;//偏移变量
		private String secretkey16 = "5";//偏移参数
		static{
			new MCNDATE().init();
		}
		
		private void init(){

		}
		public long encrypt(long data) throws Exception {
			return data;
		}
		
		public String[] encrypt_s(String paramStrings){
			int psl = paramStrings.length();
			String paramString = paramStrings.trim();
			int pl = paramString.length();
			String[] es = new String[3];
			es[0] = "";
			es[1] = "";
			es[2] = "";
			if(psl==pl){
				es[1] = paramString;
			}else{
				int j=0;
				for(;j<psl;j++){
					String psls = paramStrings.substring(j,j+1);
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
		/**
		 * 证件号码
		 */
		public String encrypt(String paramStrings) {
			
			// 如果字符串为空，返回空格
			if ((paramStrings == null) || "".equals(paramStrings.trim())) {
				return paramStrings;
			}

			String id = "";
			String[] es = encrypt_s(paramStrings);
			String paramString = es[1];
			
			try{
				// 满足验证方法，为身份证编码 
				if (paramString.matches(idBirthRegex)) {//校验是否为日期格式
					SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
					format.setLenient(false);
					Date date = format.parse(paramString);
					Calendar c = Calendar.getInstance();
			    	c.setTime(date);
			    	c.add(Calendar.DATE, -(799+addnumber));
			    	id = format.format(c.getTime());
				}else if(paramString.matches(idBirthRegex1)){
					SimpleDateFormat format = new SimpleDateFormat("yyyy/MM/dd");
					format.setLenient(false);
					Date date = format.parse(paramString);
					Calendar c = Calendar.getInstance();
			    	c.setTime(date);
			    	c.add(Calendar.DATE, -(799+addnumber));
			    	id = format.format(c.getTime());
				}else if(paramString.matches(idBirthRegex2)){
					SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");
					format.setLenient(false);
					Date date = format.parse(paramString);
					Calendar c = Calendar.getInstance();
			    	c.setTime(date);
			    	c.add(Calendar.DATE, -(799+addnumber));
			    	id = format.format(c.getTime());
				}else if(paramString.matches(idBirthRegex3)){
					SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");
					format.setLenient(false);
					paramString = paramString.substring(1, paramString.length()-1);
					Date date = format.parse(paramString);
					Calendar c = Calendar.getInstance();
			    	c.setTime(date);
			    	c.add(Calendar.DATE, -(799+addnumber));
					id = "+"+format.format(c.getTime())+".";
				}else{
					return paramStrings;
				}	
			}catch(Exception e){
				return paramStrings;
			}
			String ids = es[0]+id+es[2];
			if(ids.length()>paramStrings.length()){
				ids = ids.substring(0, paramStrings.length());
			}
			return ids;
		}

		public java.sql.Date encrypt(java.sql.Date data) throws Exception {
			return java.sql.Date.valueOf(encrypt(String.valueOf(data)));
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

		public void setParam(Object paramObject){
			try{
				obj = (HashMap)paramObject;
				if(obj!=null){
					if(obj.get("SECRETKEY16")!=null){
						secretkey16 = (String)obj.get("SECRETKEY16");		
						if(countParam(secretkey16,weighty)!=null){
							addnumber = Integer.valueOf(countParam(secretkey16,weighty));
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

		public static void main(String[] args) {
			MCNDATE md = new MCNDATE();
			System.out.println(md.encrypt("20491131"));
			System.out.println(md.encrypt("20491201"));
		}
}
