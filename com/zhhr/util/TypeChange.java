package com.zhhr.util;

import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
/**
 * 数据类型转换
 * @author Administrator
 *
 */
public class TypeChange {
  public TypeChange() {
  }
   
//  string->byte
//
//　　Byte static byte parseByte(String s)
  
//change the string type to the byte type
  public static byte stringToByte(String s)
  {
	Byte bytee;
	bytee = Byte.valueOf(s);
    return bytee.byteValue();
  }
// 
//　　byte->string
// 
//　　Byte static String toString(byte b)
  
//change byte type to the string type
  public static String byteToString(byte b)
  {
	Byte bytee = new Byte(b);
    return bytee.toString();
  }
// 
//　　char->string
// 
//　　Character static String to String (char c)
  
  public static String charToString(char c)
  {
	Character character = new Character(c);
    return character.toString();
  }
// 
//　　string->Short
// 
//　　Short static Short parseShort(String s)
  
  public static short stringToShort(String s)
  {
	Short shorte;
	shorte = Short.valueOf(s);
    return shorte.shortValue();
  }
// 
//　　Short->String
// 
//　　Short static String toString(Short s)
// 
  public static String shortToString(short s)
  {
	  Short shorte = new Short(s);
    return shorte.toString();
  }
//　　String->Integer
// 
//　　Integer static int parseInt(String s)
  //change the string type to the int type
  public static  int stringToInt(String intstr)
  {
    Integer integer;
    integer = Integer.valueOf(intstr);
    return integer.intValue();
  }
// 
//　　Integer->String
// 
//　　Integer static String tostring(int i)
  
//change int type to the string type
  public static String intToString(int value)
  {
    Integer integer = new Integer(value);
    return integer.toString();
  }
// 
//　　String->Long
// 
//　　Long static long parseLong(String s)
  
//change the string type to the float type
  public static  float stringToLong(String longstr)
  {
	Long longe;
	longe = Long.valueOf(longstr);
    return longe.longValue();
  }
// 
//　　Long->String
// 
//　　Long static String toString(Long i)
  
  //change the long type to the string type
  public static String longToString(long value)
  {
	 Long longe = new Long(value);
    return longe.toString();
  }
// 
//　　String->Float
// 
//　　Float static float parseFloat(String s)
  
//change the string type to the float type
  public static  float stringToFloat(String floatstr)
  {
    Float floatee;
    floatee = Float.valueOf(floatstr);
    return floatee.floatValue();
  }
// 
//　　Float->String
// 
//　　Float static String toString(float f)
  
//change the float type to the string type
  public static String floatToString(float value)
  {
    Float floatee = new Float(value);
    return floatee.toString();
  }
// 
//　　String->Double
// 
//　　Double static double parseDouble(String s)
  
  public static  double stringToDouble(String s)
  {
	Double doublee;
	doublee = Double.valueOf(s);
    return doublee.doubleValue();
  }
// 
//　　Double->String
// 
//　　Double static String toString(Double d) 
  
  public static String doubleToString(double d)
  {
	Double doublee = new Double(d);
    return doublee.toString();
  } 
  
//
//String->BigDecimal
//
public static  BigDecimal stringToBigDecimal(String s)
{
	BigDecimal bigdecimal=new BigDecimal(s);
  return bigdecimal;
}
//
//BigDecimal->String
//
public static String bigDecimalToString(BigDecimal d)
{
  return d.toString();
} 
  //change the string type to the sqlDate type
  public static java.sql.Date stringToDate(String dateStr)
  {
	  
    return  java.sql.Date.valueOf(dateStr);
  }
  //
  public static java.sql.Timestamp stringToTimestamp(String dateStr){
	  return java.sql.Timestamp.valueOf(dateStr);
  }
  //change the sqlDate type to the string type
  public static String dateToString(java.sql.Date datee)
  {
    return datee.toString();
  }
 
	//change the string to the sqlDate type
	public static  Date stringToDate(String pattern, String p_date_s) 
			throws ParseException {
		if (p_date_s == null || "".equals(p_date_s)){
			return null;
		}
		SimpleDateFormat sdf = new SimpleDateFormat(pattern);
		return sdf.parse(p_date_s);
	}
	
	public static String tranStr(String oldstr) {
		String newstr = "";
		try {
			newstr = oldstr;
		} catch (Exception e) {
		    e.printStackTrace();
		}
		return newstr;
	}
	
	public static String tranStr(String oldstr,String CRLF) {
		String newstr = "";
		try {
			if(""!=CRLF){
				newstr =oldstr.replaceAll(CRLF, "\n");
			}else{
				newstr = oldstr;
			}
			
		} catch (Exception e) {
		    e.printStackTrace();
		}
		return newstr;
	}
	
	public static String tranStrToGBK(String oldstr) {
		String newstr = "";
		try {
			newstr = new String(oldstr.getBytes("ISO-8859-1"), "GBK");
		} catch (UnsupportedEncodingException e) {
		    e.printStackTrace();
		}
		return newstr;
	}
  public static void main(String[] args)
  {
    java.sql.Date day ;
    day = TypeChange.stringToDate("2003-11-3");
    String strday = TypeChange.dateToString(day);
    System.out.println(strday);
  }
 
  
  /**
	 * 
	 * @param paramString 字符串
	 * @param misregistration 偏移量
	 * @param vss 是否取整标识 0 否 1 是
	 * @return
	 * @throws Exception
	 */
//	public Date stringToDate(String paramString)throws Exception{
//		
//		Date returndate = null;
//		
//		long misregistrationl = 0;
//		//如果传入空字符或空格字符串，返传入字符串
//		if((null==paramString||"".equals(paramString.trim()))||paramString.matches("^[\\u0020\\u3000]*$")){
//			return returndate;
//		}
//			paramString = paramString.trim();
//			
//			SimpleDateFormat df = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
//			SimpleDateFormat df1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");  
//			SimpleDateFormat df2 = new SimpleDateFormat("yyyyMMdd HH:mm:ss");  
//			SimpleDateFormat df3 = new SimpleDateFormat("yyyyMMdd HHmmss");  
//			SimpleDateFormat df4 = new SimpleDateFormat("yyyyMMddHHmmss");  
//			SimpleDateFormat df5 = new SimpleDateFormat("yyyyMMddHH:mm:ss");  
//			Date newDate = null; 
//			if(isValidDate(paramString)) {	
//				try {  
//					newDate = (Date) df.parse(paramString); 
//				} catch (ParseException e){  
//					e.printStackTrace();  
//					return newDate;
//				}  
//			}else if(isValidDate1(paramString)) {
//				try {  
//					newDate = (Date) df1.parse(paramString);
//				} catch (ParseException e) {  
//					e.printStackTrace();  
//					return newDate;
//				}
//			}else if(isValidDate2(paramString)){ 
//				try {  
//					newDate = (Date) df2.parse(paramString);
//				} catch (ParseException e) {  
//					e.printStackTrace();  
//					return newDate;
//				}  
//			}else if(isValidDate3(paramString)){
//				try {  
//					newDate = (Date) df3.parse(paramString);
//				} catch (ParseException e) {  
//					e.printStackTrace();  
//					return newDate;
//				}  
//			}else if(isValidDate4(paramString)){
//				try {  
//					newDate = (Date) df4.parse(paramString);
//				} catch (ParseException e) {  
//					e.printStackTrace(); 
//					return newDate;
//				}  
//			}else if(isValidDate5(paramString)){
//				try {  
//					newDate = (Date) df5.parse(paramString);
//				} catch (ParseException e) {  
//					e.printStackTrace(); 
//					return newDate;
//				}  
//			}
//			return newDate;
//			
//		}
	
	/**
	 * 
	 * @param str
	 * @return
	 */
	public static boolean isValidDate(String str) {
	      boolean convertSuccess=true;
	      // 指定日期格式为四位年/两位月份/两位日期，注意yyyy/MM/dd区分大小写
	       SimpleDateFormat format = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
	       try {
	    	  // 设置lenient为false. 否则SimpleDateFormat会比较宽松地验证日期，比如2007/02/29会被接受，并转换成2007/03/01
	          format.setLenient(false);
	          format.parse(str);
	       } catch (ParseException e) {
	          // e.printStackTrace();
	// 如果throw java.text.ParseException或者NullPointerException，就说明格式不对
	           convertSuccess=false;
	       } 
	       return convertSuccess;
	}
	/**
	 * 
	 * @param str
	 * @return
	 */
	public static boolean isValidDate1(String str) {
	      boolean convertSuccess=true;
	      // 指定日期格式为四位年/两位月份/两位日期，注意yyyy/MM/dd区分大小写
	       SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
	       try {
	    	  // 设置lenient为false. 否则SimpleDateFormat会比较宽松地验证日期，比如2007/02/29会被接受，并转换成2007/03/01
	          format.setLenient(false);
	          format.parse(str);
	       } catch (ParseException e) {
	          // e.printStackTrace();
	// 如果throw java.text.ParseException或者NullPointerException，就说明格式不对
	           convertSuccess=false;
	       } 
	       return convertSuccess;
	}
	/**
	 * 
	 * @param str
	 * @return
	 */
	public static boolean isValidDate2(String str) {
	      boolean convertSuccess=true;
	      // 指定日期格式为四位年/两位月份/两位日期，注意yyyy/MM/dd区分大小写
	       SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd HH:mm:ss");
	       try {
	    	  // 设置lenient为false. 否则SimpleDateFormat会比较宽松地验证日期，比如2007/02/29会被接受，并转换成2007/03/01
	          format.setLenient(false);
	          format.parse(str);
	       } catch (ParseException e) {
	          // e.printStackTrace();
	// 如果throw java.text.ParseException或者NullPointerException，就说明格式不对
	           convertSuccess=false;
	       } 
	       return convertSuccess;
	}
	/**
	 * 
	 * @param str
	 * @return
	 */
	public static boolean isValidDate3(String str) {
	      boolean convertSuccess=true;
	      // 指定日期格式为四位年/两位月份/两位日期，注意yyyy/MM/dd区分大小写
	       SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd HHmmss");
	       try {
	    	  // 设置lenient为false. 否则SimpleDateFormat会比较宽松地验证日期，比如2007/02/29会被接受，并转换成2007/03/01
	          format.setLenient(false);
	          format.parse(str);
	       } catch (ParseException e) {
	          // e.printStackTrace();
	// 如果throw java.text.ParseException或者NullPointerException，就说明格式不对
	           convertSuccess=false;
	       } 
	       return convertSuccess;
	}
	/**
	 * 
	 * @param str
	 * @return
	 */
	public static boolean isValidDate4(String str) {
	      boolean convertSuccess=true;
	      // 指定日期格式为四位年/两位月份/两位日期，注意yyyy/MM/dd区分大小写
	       SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHHmmss");
	       try {
	    	  // 设置lenient为false. 否则SimpleDateFormat会比较宽松地验证日期，比如2007/02/29会被接受，并转换成2007/03/01
	          format.setLenient(false);
	          format.parse(str);
	       } catch (ParseException e) {
	          // e.printStackTrace();
	// 如果throw java.text.ParseException或者NullPointerException，就说明格式不对
	    	   convertSuccess=false;
	       } 
	       return convertSuccess;
	}
	
	/**
	 * 
	 * @param str
	 * @return
	 */
	public static boolean isValidDate5(String str) {
	      boolean convertSuccess=true;
	      // 指定日期格式为四位年/两位月份/两位日期，注意yyyy/MM/dd区分大小写
	       SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHH:mm:ss");
	       try {
	    	  // 设置lenient为false. 否则SimpleDateFormat会比较宽松地验证日期，比如2007/02/29会被接受，并转换成2007/03/01
	          format.setLenient(false);
	          format.parse(str);
	       } catch (ParseException e) {
	          // e.printStackTrace();
	// 如果throw java.text.ParseException或者NullPointerException，就说明格式不对
	    	   convertSuccess=false;
	       } 
	       return convertSuccess;
	}
 
 
	   public static String dateToString2(Date date) {  
		   String str = null;  
		   if(null!=date){
			 
		        DateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");  
		        
		            // 2007-1-18  
		           // format = DateFormat.getDateInstance(DateFormat.MEDIUM);  
		            str = format.format(date);  
		   }
		   
	        return str;  
	    }  
}
