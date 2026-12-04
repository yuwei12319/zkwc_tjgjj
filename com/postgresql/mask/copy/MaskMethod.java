/**
 * 
 */
package com.postgresql.mask.copy;

import java.sql.Date;
import java.sql.Types;

import beans.JavaClassReaderInterface;

/**
 * 包装脱敏过程
 * @author Charles Young
 */
public class MaskMethod {

	/**
	 * 使用 JavaClassReaderInterface 实例脱敏。
	 * @param maskInterface 脱敏
	 * @param s 脱敏内容
	 * @param type 脱敏字段类型
	 * @return 脱敏结果
	 * @throws MaskMethodException
	 */
	public static String mark(JavaClassReaderInterface maskInterface, String s, int type) throws MaskMethodException {
		String ret = null;
		try {
			switch (type) {
				case Types.DATE:
					Date date = Date.valueOf(s);
					Date retDate = maskInterface.encrypt(date);
					ret = retDate.toString();
					break;
				case Types.INTEGER:
				case Types.DOUBLE:
				case Types.DECIMAL:
					if(null==s){
						ret=s;
						break;
					}
					long lon = Long.parseLong(s);
					long retLong = maskInterface.encrypt(lon);
					ret = String.valueOf(retLong);
					break;
				default:
					ret = maskInterface.encrypt(s);
			}
			if (ret == null)
				throw new MaskMethodException("decrypt result null.");
		} catch (Exception e) {
			throw new MaskMethodException(e);
		}
		return ret;
	}

}
