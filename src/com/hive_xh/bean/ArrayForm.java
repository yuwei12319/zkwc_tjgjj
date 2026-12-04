package com.hive_xh.bean;


public class ArrayForm {

	public String evaluate(String array){
        String temp=array;
        if(null!=array &&  !"".equals(array) && !"null".equals(array)){
            temp= getArrayFromString(array);
        }
        return temp;
    }
	public String getArrayFromString(String arrayString){

         //StringBuffer aa = new StringBuffer();
 
         String strValue = arrayString.substring(1, arrayString.length() -1);
         strValue = strValue.replace("\"", "").replace(",", ":");
//         String[] a = array_value.split(",");
// 
//         List<String> list = new ArrayList<String>();
//         for(int i=0; i<a.length; i++){
//             String b = a[i].trim();
//             aa.append(b);
//         }
          return strValue;
      }

	/**
	 * array复合数据类型
	 * @param args
	 */
	public static void main(String[] args) {
		String s = "[\"5182120008432515\",\"6282080000583797\"]";
		ArrayForm array = new ArrayForm();
		System.out.println(array.evaluate(s));
		

	}

}
