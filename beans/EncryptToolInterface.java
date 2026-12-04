package beans;

import java.io.UnsupportedEncodingException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;


/**
 * 鹿城农商行加解密工具类
 * @author lh
 *
 */
public abstract interface EncryptToolInterface {
	
	public abstract boolean isEmpty(String message);

	public abstract String getEncryptStr(String crypt, String timestamp)
			throws NoSuchAlgorithmException, UnsupportedEncodingException;

	public abstract String getDoubleUpperCaseMD5(String message) throws NoSuchAlgorithmException, UnsupportedEncodingException ;

	public abstract String byte2HexString(byte[] b);

	public abstract String encrypt(String content, String password)
			throws Exception ;

	public abstract String decrypt(String content, String password)
			throws Exception ;

	public abstract String parseByte2HexStr(byte[] buf) ;

	public abstract byte[] parseHexStr2Byte(String hexStr) ;

	public abstract String encryptPhone(String phone) ;

	public abstract String encryptIdCard(String idCard) ;

	public abstract String encryptName(String name) ;

	public abstract String encryptBankCard(String bankCard) ;

	public abstract String encryptMessageContent(String MessageCentent) ;

	public abstract String encryptTimeStamp(String TimeStamp) ;

	public abstract String encryptNewsTitle(String NewsTitle) ;
}
