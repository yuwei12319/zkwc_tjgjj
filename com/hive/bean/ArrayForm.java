package com.hive.bean;


public class ArrayForm {

	public static String evaluate(String array,String itemsTerminated){
        String temp=array;
        if(null!=array &&  !"".equals(array) && !"null".equals(array)){
            temp= getArrayFromString(array,itemsTerminated);
        }
        return temp;
    }
	/**
	 * 
	 * @param arrayString
	 * @param itemsTerminated 分隔符
	 * @return
	 */
	public static String getArrayFromString(String arrayString,String itemsTerminated){
		
         String strValue = arrayString.substring(1, arrayString.length() -1);
         strValue = strValue.replace("\"", "").replace(",", itemsTerminated);

          return strValue;
      }

	/**
	 * array复合数据类型
	 * @param args
	 */
	public static void main(String[] args) {
		String s = "[\"5182120008432515\",\"6282080000583797\"]";
		ArrayForm array = new ArrayForm();
		//System.out.println(array.evaluate(s));
		

	}

}
