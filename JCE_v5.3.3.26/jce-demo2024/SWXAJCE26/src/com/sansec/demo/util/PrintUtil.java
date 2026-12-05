package com.sansec.demo.util;

public class PrintUtil {
	
	public  static String toHexString(byte[] data) {
		byte temp;
		int n;
		String str = "";
		for (int i = 1; i <= data.length; i++) {
			temp = data[i-1];
			n = (temp & 0xf0) >> 4;
			str += IntToHex(n);//？？？？？
			n = ((temp & 0x0f));
			str += IntToHex(n);
			str += " ";
			if (i % 16 == 0) {
				str += "\n";
			}
		}

		return str;
	}
	
	public  static void printWithHex(byte[] data) {
		System.out.println(toHexString(data));
	}

	public static String IntToHex(int n) {
		if (n > 15 || n < 0) {
			return "";
		} else if ((n >= 0) && (n <= 9)) {
			return "" + n;
		} else {
			switch (n) {
			case 10: {
				return "A";
			}
			case 11: {
				return "B";
			}
			case 12: {
				return "C";
			}
			case 13: {
				return "D";
			}
			case 14: {
				return "E";
			}
			case 15: {
				return "F";
			}
			default:
				return "";
			}
		}
	}
	/**
	 * 打印格式化的字符串：
	 * 		将输入字符串与填充字符组合成指定长度的格式化字符串：在str1和str2中间填充空格符，使str1左对其，str2右对齐
	 * @param str1 String 左侧字符串
	 * @param str2 String 右侧字符串
	 * @param symbols String 待填充的字符
	 * @param contStr int 指定的总长度：左侧字符串+右侧字符+待填充的字符
	 * 
	 * */
	public static void pStrJoint(String str1,String str2,String symbols,int contStr){
		System.out.println(FileUtil.strJoint(str1,str2,symbols,contStr));
	}
}
