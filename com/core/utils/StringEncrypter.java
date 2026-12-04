package com.core.utils;

import java.io.UnsupportedEncodingException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.KeySpec;
import javax.crypto.Cipher;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.DESKeySpec;
import javax.crypto.spec.DESedeKeySpec;

import org.apache.log4j.Logger;

import com.zhhr.util.UUIDUtil;

import sun.misc.BASE64Decoder;
import sun.misc.BASE64Encoder;

/**
 * 数据加密
 * @author yuwei
 *
 *2016-12-9 下午3:36:46
 */
public class StringEncrypter
{

  private static Logger logger = Logger.getLogger(StringEncrypter.class);  
	
  public static final String DESDE_ENCRY_SCHME = "DESede";
  public static final String DES_ENCRY_SCHEME = "DES";
  public static final String DEFAULT_ENCRY_KEY = "This is a fairly long phrase used to encrypt";
  private static final String UNICODE_FORMAT = "UTF8";
  private KeySpec keySpec;
  private SecretKeyFactory keyFactory;
  private Cipher cipher;


  public StringEncrypter(String encryptionScheme)
    throws StringEncrypter.EncryptionException
  {
    this(encryptionScheme, "This is a fairly long phrase used to encrypt");
  }

  public StringEncrypter(String encryptionScheme, String encryptionKey)
    throws StringEncrypter.EncryptionException
  {

    if (encryptionKey == null) {
      throw new IllegalArgumentException("encryption key was null");
    }

    if (encryptionKey.trim().length() < 24) {
      throw new IllegalArgumentException("encryption key was less than 24 characters");
    }

    try
    {
      byte[] keyAsBytes = encryptionKey.getBytes("UTF8");

      if (encryptionScheme.equals("DESede"))
        this.keySpec = new DESedeKeySpec(keyAsBytes);
      else if (encryptionScheme.equals("DES"))
        this.keySpec = new DESKeySpec(keyAsBytes);
      else {
        throw new IllegalArgumentException("Encryption scheme not supported: " + encryptionScheme);
      }

      this.keyFactory = SecretKeyFactory.getInstance(encryptionScheme);
      this.cipher = Cipher.getInstance(encryptionScheme);
    } catch (InvalidKeyException e) {
    	
    	logger.error( e.toString());

      throw new EncryptionException(e);
    } catch (UnsupportedEncodingException e) {
    	logger.error( e.toString());
      throw new EncryptionException(e);
    } catch (NoSuchAlgorithmException e) {
    	logger.error( e.toString());
      throw new EncryptionException(e);
    } catch (NoSuchPaddingException e) {
    	logger.error( e.toString());

      throw new EncryptionException(e);
    }
  }

  private static String bytes2String(byte[] bytes)
  {
    StringBuilder stringBuffer = new StringBuilder();

    for (int i = 0; i < bytes.length; i++) {
      stringBuffer.append((char)bytes[i]);
    }

    return stringBuffer.toString();
  }

  /**
   * 解密
   * @param encryptedString
   * @return
   * @throws StringEncrypter.EncryptionException
   */
  public String decrypt(String encryptedString)
    throws StringEncrypter.EncryptionException
  {
    if ((encryptedString == null) || (encryptedString.trim().length() <= 0))
    {
      throw new IllegalArgumentException("encrypted string was null or empty");
    }

    try
    {
      SecretKey key = this.keyFactory.generateSecret(this.keySpec);
      this.cipher.init(2, key);

      BASE64Decoder base64decoder = new BASE64Decoder();
      byte[] cleartext = base64decoder.decodeBuffer(encryptedString);
      byte[] ciphertext = this.cipher.doFinal(cleartext);

      return bytes2String(ciphertext);
    } catch (Exception e) {
    	logger.error( e.toString());  
    	throw new EncryptionException(e);	
    }
    
  }

  /**
   * 加密
   * @param unencryptedString
   * @return
   * @throws StringEncrypter.EncryptionException
   */
  public String encrypt(String unencryptedString)
    throws StringEncrypter.EncryptionException
  {
    unencryptedString.trim();

    if ((unencryptedString == null) || (unencryptedString.length() == 0)) {
      throw new IllegalArgumentException("unencrypted string was null or empty");
    }

    try
    {
      SecretKey key = this.keyFactory.generateSecret(this.keySpec);
      this.cipher.init(1, key);

      byte[] cleartext = unencryptedString.getBytes("UTF8");
      byte[] ciphertext = this.cipher.doFinal(cleartext);

      BASE64Encoder base64encoder = new BASE64Encoder();

      return base64encoder.encode(ciphertext);
    } catch (Exception e) {
    	logger.error( e.toString());  
    	throw new EncryptionException(e);
    }
   
  }


  public static class EncryptionException extends Exception {
    public EncryptionException(Throwable tthrow) {
      super();
    }
  }
  
  /**
   * 测试算法密钥是否能通过
   * @param key
   * @return
   */
  public static boolean arithmeticKey (String key){
	  long numbern = 10;//数字数组长度；
	  long charn = 26;//字母数组长度；
	  long numberAll = Long.valueOf(countParam(key));//算法中获取的偏移值
	  if(numberAll%numbern==0){
		  logger.info("密钥值不符合要求，请重新输入密钥");
		  return false;//如果偏移值是数字长度的整数倍，数字脱敏结果会返回原值
	  }else if(numberAll%charn==0){
		  logger.info("密钥值不符合要求，请重新输入密钥");
		  return false;//如果偏移值是字母长度的整数倍，字母脱敏结果会返回原值
	  }
	  return true;
  }
  /**
   * 计算算法中的偏移值
   * @param strings
   * @return
   */
  	public static String countParam(String strings) {
	  	if (null == strings ) {
	        return null;
		}
		int[] weighty = { 2, 7, 5, 6, 1, 1, 5, 4, 3, 1, 9, 6, 8, 1, 2, 2, 3, 5 };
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
  
  
  	 /**
     * 测试算法密钥是否能通过通过返回原值,否则返回+1
     * @param key
     * @return
     */
    public static String arithmeticKeyStr(String key){
  	  long numbern = 10;//数字数组长度；
  	  long charn = 26;//字母数组长度；
  	  long numberAll = Long.valueOf(countParam(key));//算法中获取的偏移值
	  if(numberAll%numbern==0 || numberAll%charn==0){
		  numberAll=numberAll+1;
		  while(numberAll%numbern==0 || numberAll%charn==0){
			  logger.info("密钥值不符合要求，密钥+1");
			  numberAll=numberAll+1;
			  //  return false;//如果偏移值是数字长度的整数倍，数字脱敏结果会返回原值
		  }
		  return String.valueOf(numberAll);
	  }else {
		  logger.info("密钥值符合要求，原值返回");
		  return key;
		  //  return false;//如果偏移值是字母长度的整数倍，字母脱敏结果会返回原值
	  }
    }
    
    public static String arithmeticKeyStr1(String key){
    //	System.out.println("-------------------------------------------start----");
    //	System.out.println("》》》》》》》原值==:"+key);
    	while( !arithmeticKey (key)){
    		
    	//	System.out.println("/////////key==:"+key+"|"+!arithmeticKey (key));
    		
    		
    		
    		key = arithmeticKeyStr(key);
    	}
 
    	//System.out.println("》》》》》》》最终值==:"+key);
    	
    //	System.out.println("-------------------------------------------end----");
    	 
    	return key;
    }
    
  	
  public static void main(String[] arg) throws EncryptionException{

	  long numbern = 10;//数字数组长度；
  	  long charn = 26;//字母数组长度；
  	  
  	long   new2  = Long.valueOf(countParam("71"));
		
	  if(new2%numbern==0 || new2%charn==0){
		  System.out.println(">>i==:"+new2);
	  }
	  
	  
/*	 // for(int i=0;i<1000*10000;i++){
  	 for(int i=0;i<1000*10000;i++){
  		 
  		 String key = UUIDUtil.getUUID();

  		String new1 = arithmeticKeyStr1(key);
  		
  		long   new2  = Long.valueOf(countParam(new1));
  		
  	  if(new2%numbern==0 || new2%charn==0){
  		  System.out.println(">>i==:"+i+"key=:"+key+"||new1=:"+new1+"||new2=:"+new2);
  	  }
	
	  }*/
  	 
  	 
  	 }
  
  
}