package com.zhhr.util;

import Edms.StringEncrypter;
import org.apache.log4j.Logger;

public class EncryptPassword
{
  public static final String className = "EncryptPassword.java";
  public static final String DESDE_ENCRY_SCHME = "DESede";
  static Logger logger = Logger.getLogger(EncryptPassword.class);

  /**
   * 正则表达式验证昵称
   * @param nickName
   * @return
   */
  public static boolean rexCheckNickName(String nickName) {
      // 昵称格式：限16个字符，支持中英文、数字、减号或下划线
      String regStr = "^[\\u4e00-\\u9fa5_a-zA-Z0-9-]{1,16}$";
      return nickName.matches(regStr);
  }

  /**
   * 正则表达式验证密码
   * @param input
   * @return
   */
  public static boolean rexCheckPassword(String input) {
	// 6-20 位，字母、数字、字符
	  //长度必须为8（包括）个字符以上  ;至少包含一个大写字母;至少包含一个小写字母;至少包含一个数字;至少包含一个特殊字符
     // String regStr = "^([A-Z]|[a-z]|[0-9]|[`~!@#$%^&*()_+=|{}':;',\\\\[\\\\].<>/?~！@#￥%……&*（）——+|{}【】‘；：”“’。，、？]){8,20}$";
	  String regStr ="^(?=.*?[A-Z])(?=.*?[a-z])(?=.*?[0-9])(?=.*?[^\\w\\s]).{8,20}$";
      
      return input.matches(regStr);
  }
  
  public static void main(String[] paramArrayOfString)
  {
	  System.out.println("rexCheckPassword is： "+ rexCheckPassword("14`~!@#$%^&*(\\)+=|{}"));
	  System.out.println("rexCheckPassword is： "+ rexCheckPassword("1fs#1d_f"));
	  System.out.println("rexCheckPassword is： "+ rexCheckPassword("aaaaaaaa"));
	  System.out.println("rexCheckPassword is： "+ rexCheckPassword("aaaaaaa_"));
	  System.out.println("rexCheckPassword is： "+ rexCheckPassword("aaaaaaA_"));
	  System.out.println("rexCheckPassword is： "+ rexCheckPassword("aaaaa1A_"));
	  System.out.println("rexCheckPassword is： "+ rexCheckPassword("aa@aa1AB1111221122121"));
     // System.out.println("rexCheckNickName is： "+ rexCheckNickName("中英文-数字_减号或下划线"));
      //System.out.println("rexCheckNickName is： "+ rexCheckNickName("a12文、数字、@"));
    String str = null;
    try
    {
      if (paramArrayOfString.length < 1)
      {
        System.out.println("**************************************************************");
        System.out.println("Usage $ java -cp $CLASSPATH com.zhhr.util.EncryptPassword <<password>>");
        System.out.println("**************************************************************");
        System.exit(1);
      }
      try
      {
        StringEncrypter localStringEncrypter = new StringEncrypter("DESede");
        str = localStringEncrypter.encrypt(paramArrayOfString[0]);
        System.out.println(paramArrayOfString[0] + "加密后为:" + str);
      }
      catch (Exception localException1)
      {
        logger.error("密码加密异常::" + localException1.getMessage());
        System.out.println("密码加密异常::" + localException1.getMessage());

        throw new Exception("Invalid reconcilation value for config " + paramArrayOfString[0] + ", should be a numeric value between 0 and 100 " + localException1);
      }
    }
    catch (Exception localException2)
    {
      System.out.println(localException2);
      System.out.println("Please Verify Logs For Further Detailed Information ");
      System.exit(1);
    }
  }
  
  
}