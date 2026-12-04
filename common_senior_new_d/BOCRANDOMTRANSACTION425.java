package common_senior_new_d;

import java.util.Random;

import beans.JavaClassReaderInterface;

/**
 * 生成唯一仿真邮编地址
 * 未通过验证不脱敏
 * 修改：邮编地址超出数组范围，返回原值
 * --通用
 */
public class BOCRANDOMTRANSACTION425 implements JavaClassReaderInterface {

	public  static int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
	//邮编地址数组
	public static final String PostalCode[] = {
		"支付宝", "特约", "微博", "某地址", "某人", "某公司", "微赢商城", "中国移动易充值", "中国银行ATM取现手续费", "中国银行柜台（柜台号）", 
		"中国银行柜台取现手续费", "转入", "转帐还款", "自动购汇转出", "自动还款失败，请检查帐户", "自动还款转出", "自助终端", 
		"自转", "充值"
		
	};

	Random random = new Random();
	private static int pcl = PostalCode.length;
	
	public long encrypt(long paramData)throws Exception{
		String datas = String.valueOf(paramData);
		try{
			datas = encrypt(datas);
			paramData = Long.valueOf(datas);
		}catch(Exception e){
			return paramData;
		}
		return paramData;
	}
	
	/**
	 * 生成随机邮编脱敏数据
	 */
	public String encrypt(String paramStrings)throws Exception{
		
		return PostalCode[random.nextInt(pcl)];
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
	public static void main(String[] args) {
		BOCRANDOMTRANSACTION425 arc = new BOCRANDOMTRANSACTION425();
		try{
			int ine = 999;
			for(int i=0;i<ine;i++){
				System.out.println(arc.encrypt(""));
			}
		}catch(Exception e){
			
		}
	}
}
