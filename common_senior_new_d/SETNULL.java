package common_senior_new_d; 

import beans.JavaClassReaderInterface;

/**
 * map法脱敏数字串
 * @author admin
 * UTF-8
 */
public class SETNULL implements JavaClassReaderInterface {
	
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

	public static String setnull90(String paramString)throws Exception{
		SETNULL mmdate = new SETNULL();
		try{
			return mmdate.encrypt(paramString);
		}catch(Exception e){
			return paramString;
		}
	}
	/**
	 * 脱敏生成唯一数字串
	 * @return
	 * @throws Exception
	 */
	public String encrypt(String paramString)throws Exception{
		return null;
	}
	
	public java.sql.Date encrypt(java.sql.Date data)throws Exception{
		return data;
	}
	
	public String decrypt(String data)throws Exception{
		return data;
	}
	
	public java.sql.Date decrypt(java.sql.Date data)throws Exception{
		return data;
	}
	
	public long decrypt(long data)throws Exception{
		return data;
	}
	public void setParam(Object paramObject){
		
	}
	
	
	public static void main(String margs[])throws Exception{
		SETNULL se = new SETNULL();
		se.encrypt(123);
	}
}
