/**
 * 
 */
package com.postgresql.mask.copy;

/**
 * 脱敏异常类(检测类异常)
 * @author Charles Young
 */
public class MaskMethodException extends Exception {

	public MaskMethodException() {

	}

	public MaskMethodException(String s) {
		super(s);
	}

	public MaskMethodException(Exception e) {
		super(e);
	}

	private static final long serialVersionUID = 9029393911543284642L;

}
