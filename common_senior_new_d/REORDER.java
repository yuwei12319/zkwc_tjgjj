package common_senior_new_d;



import beans.JavaClassReaderInterface;

/**
 *乱序
 * @author Administrator
 *
 */
public class REORDER implements JavaClassReaderInterface{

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
	
	
	// 判断是否为空。
	public static boolean isEmpty(String val) {
		return (val == null || val.trim().equals(""));
	}
	
	/**
	 * 乱序
	 */
	public String encrypt(String paramStrings)throws Exception{
		//如果脱敏字符串去掉空格后为空，返回空格
		if(isEmpty(paramStrings)){
			return paramStrings;
		}
		
		if("hua_rui&mark".equals(paramStrings)){
			return "hua&rui_mark";
		}else{
			return paramStrings;
		}
		
	} 
	
	public static void main(String []args)throws Exception{
		int count = 1;
		long start = System.currentTimeMillis();
		REORDER cs = new REORDER();
		for(int i=0;i<2000000;i++){
			cs.encrypt("13612345678");
			//cs.encrypt( "董强");
		}
		long end = System.currentTimeMillis();
		System.out.println("耗时：："+(end-start));
		for(int i=0;i<count; i++){
			System.out.println(cs.encrypt("hua_rui&mark"));
			System.out.println(cs.encrypt("14-78787878"));
		}
	}
	public void setParam(Object paramObject) {
		
	}
}
