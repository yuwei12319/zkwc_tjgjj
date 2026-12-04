package beans;

import java.io.UnsupportedEncodingException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * 鹿城农商行加解密工具类
 * @author lh
 *
 */
public class EncryptTool {
	
	public static boolean isEmpty(String message) {
	    return (message == null) || (message.length() == 0);
 }
	
	public static String getEncryptStr(String crypt, String timestamp)
			throws NoSuchAlgorithmException, UnsupportedEncodingException {
		String cryptMd5 = getDoubleUpperCaseMD5(crypt);
		String timeStampMd5 = getDoubleUpperCaseMD5(timestamp);
		StringBuilder sb = new StringBuilder();
		sb.append("{-");
		sb.append(timeStampMd5);
		sb.append("-},{_");
		sb.append(cryptMd5);
		sb.append("_}");
		return sb.toString();
	}

	protected static String getDoubleUpperCaseMD5(String message)
			throws NoSuchAlgorithmException, UnsupportedEncodingException {
		if (isEmpty(message)) {
			return null;
		}
		MessageDigest md = MessageDigest.getInstance("MD5");
		md.update(message.getBytes());
		String str = byte2HexString(md.digest());
		md.update(str.getBytes());
		return byte2HexString(md.digest());
	}

	private static String byte2HexString(byte[] b) {
		StringBuffer sb = new StringBuffer(16);
		for (int i = 0; i < b.length; i++) {
			String hexStr = Integer.toHexString(b[i] & 0xFF);
			if (hexStr.length() == 1)
				sb.append("0");
			sb.append(hexStr);
		}
		return sb.toString().toUpperCase();
	}

	public static String encrypt(String content, String password)
			throws Exception {
		if (isEmpty(content)) {
			return content;
		}
		KeyGenerator kgen = KeyGenerator.getInstance("AES");
		SecureRandom secureRandom = SecureRandom.getInstance("SHA1PRNG");
		secureRandom.setSeed(getDoubleUpperCaseMD5(password).getBytes());
		kgen.init(128, secureRandom);
		SecretKey secretKey = kgen.generateKey();
		byte[] enCodeFormat = secretKey.getEncoded();
		SecretKeySpec key = new SecretKeySpec(enCodeFormat, "AES");
		Cipher cipher = Cipher.getInstance("AES");
		byte[] byteContent = content.getBytes("utf-8");
		cipher.init(1, key);
		byte[] result = cipher.doFinal(byteContent);
		return parseByte2HexStr(result);
	}

	public static String decrypt(String content, String password)
			throws Exception {
		if (isEmpty(content)) {
			return content;
		}
		byte[] contentByte = parseHexStr2Byte(content);
		KeyGenerator kgen = KeyGenerator.getInstance("AES");
		SecureRandom secureRandom = SecureRandom.getInstance("SHA1PRNG");
		secureRandom.setSeed(getDoubleUpperCaseMD5(password).getBytes());
		kgen.init(128, secureRandom);
		SecretKey secretKey = kgen.generateKey();
		byte[] enCodeFormat = secretKey.getEncoded();
		SecretKeySpec key = new SecretKeySpec(enCodeFormat, "AES");
		Cipher cipher = Cipher.getInstance("AES");
		cipher.init(2, key);
		byte[] result = cipher.doFinal(contentByte);
		return new String(result, "utf-8");
	}

	public static String parseByte2HexStr(byte[] buf) {
		StringBuffer sb = new StringBuffer();
		for (int i = 0; i < buf.length; i++) {
			String hex = Integer.toHexString(buf[i] & 0xFF);
			if (hex.length() == 1) {
				hex = '0' + hex;
			}
			sb.append(hex.toUpperCase());
		}
		return sb.toString();
	}

	public static byte[] parseHexStr2Byte(String hexStr) {
		if (hexStr.length() < 1)
			return null;
		byte[] result = new byte[hexStr.length() / 2];
		for (int i = 0; i < hexStr.length() / 2; i++) {
			int high = Integer.parseInt(hexStr.substring(i * 2, i * 2 + 1), 16);
			int low = Integer.parseInt(hexStr.substring(i * 2 + 1, i * 2 + 2),
					16);
			result[i] = (byte) (high * 16 + low);
		}
		return result;
	}

	public static String encryptPhone(String phone) {
		if ((phone != null) && (phone.length() > 7)) {
			phone = phone
					.substring(0, 3)
					.concat("****")
					.concat(phone.substring(phone.length() - 4, phone.length()));
		}

		return phone;
	}

	public static String encryptIdCard(String idCard) {
		if ((idCard != null) && (idCard.length() > 4)) {
			idCard = "***********".concat(idCard.substring(idCard.length() - 4,
					idCard.length()));
		}

		return idCard;
	}

	public static String encryptName(String name) {
		if ((name != null) && (name.length() > 1)) {
			name = name.substring(0, 1).concat("**");
		}

		return name;
	}

	public static String encryptBankCard(String bankCard) {
		if ((!isEmpty(bankCard)) && (bankCard.length() > 4)) {
			bankCard = bankCard
					.substring(0, 4)
					.concat("***********")
					.concat(bankCard.substring(bankCard.length() - 4,
							bankCard.length()));
		}

		return bankCard;
	}

	public static String encryptMessageContent(String MessageCentent) {
		if ((!isEmpty(MessageCentent))
				&& (MessageCentent.length() > 29)) {
			MessageCentent = MessageCentent.substring(0, 29).concat("...");
		}

		return MessageCentent;
	}

	public static String encryptTimeStamp(String TimeStamp) {
		if ((!isEmpty(TimeStamp)) && (TimeStamp.length() > 19)) {
			TimeStamp = TimeStamp.substring(0, 19);
		}

		return TimeStamp;
	}

	public static String encryptNewsTitle(String NewsTitle) {
		if ((!isEmpty(NewsTitle)) && (NewsTitle.length() > 14)) {
			NewsTitle = NewsTitle.substring(0, 14).concat("...");
		}

		return NewsTitle;
	}
}
