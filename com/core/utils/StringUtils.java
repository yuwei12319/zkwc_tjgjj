package com.core.utils;

import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.apache.log4j.Logger;

/**
 * @author yuwei
 *字符串工具类
 *2016-12-26 下午07:33:08
 */
public class StringUtils {
	static Logger logger = Logger.getLogger(StringUtils.class);
	
	
	/**
	 * 不区分大小的包含
	 * @param mainStr
	 * @param subStr
	 * @return
	 */
	public static boolean contains(String mainStr,String subStr){
		
		return mainStr.toLowerCase().contains(subStr.toLowerCase());
				
	}
	
	
	/**
	 * 通过列名获取插入语句
	 * @param cols  列名s
	 * @param tableName  表名
	 * @return
	 */
	public static String getInsertSqlByCols(String cols,String tableName){
		
		StringBuffer insertSql = new StringBuffer();
		
		insertSql.append("insert into ").append(tableName).append(" (").append(cols).append(") values(");
		
		long cols_length = cols.split(",").length;
		
		for(int i=0;i<cols_length;i++){
			insertSql.append("?").append(",");
		}
		
		insertSql.setLength(insertSql.length()-1);
		insertSql.append(")");
		
		
		return insertSql.toString();
				
	}
	
	/**
	 * 去掉两边的"
	 * @param str
	 * @return
	 */
	public static String getNewStr(String str){
		if(str.indexOf("\"")==0) str = str.substring(1,str.length());   //去掉第一个 "
		if(str.lastIndexOf("\"")==(str.length()-1)) str = str.substring(0,str.length()-1);  //去掉最后一个 "
		
		return str;
		
	}
	 
	/**
	 * 获取插入语句
	 * @param tableName
	 * @param colMap
	 * @return
	 */
	public static String  getInsertSqlByMap(String tableName,Map<String,String> colMap){
		
		//String tableName = "tableName";
		//Map<String,String> map = new LinkedHashMap<String,String>();
		
		StringBuffer insertSql = new StringBuffer();
		StringBuffer insertSql2 = new StringBuffer();
		
		
		 for (Map.Entry<String,String> entry : colMap.entrySet()) {  
		     
			 insertSql.append(entry.getKey()).append(",");
			 insertSql2.append("?").append(",");
			     
			   }  
		
		 insertSql.setLength(insertSql.length()-1);
		 insertSql2.setLength(insertSql2.length()-1);
		 
		 
		 return "insert into "+tableName+"("+insertSql+") values("+insertSql2+")";
		
		
	}
	
	/**
	 * 获取列名s
	 * @param colMap
	 * @return
	 */
	public static String getCols(Map<String,String> colMap){
		
		StringBuffer cols = new StringBuffer();
		
		for (Map.Entry<String,String> entry : colMap.entrySet()) {  
		     
			cols.append(entry.getKey()).append(",");
			     
			   }  
		
		cols.setLength(cols.length()-1);
		
		return cols.toString();
		
	}
	
	
	/**
	 * 验证文件中列名是否全部属于数据表列名
	 * @param colMap
	 * @param cols
	 * @return Map
	 */
	public static Map verifyCols(Map colMap,String[] cols){
		Map retMap = new HashMap();
		
		for(int i=0;i<cols.length;i++){
			if(colMap.get(cols[i])==null){
				retMap.put("retCode", "9999");
				retMap.put("retMessage", cols[i]);
				return retMap;
			}
		}
		retMap.put("retCode", "0000");
		return retMap;
		
	}
	
	public static String getCols(String cols){
		String[] aas = cols.split(",");
		StringBuffer colNames = new StringBuffer();
		
		if(aas.length>=2){
			for(int i=0;i<aas.length;i++){
				
				colNames.append("\"").append(getWithoutAsteriskCol(aas[i])).append("\"").append(",");
				
			}
			colNames.setLength(colNames.length()-1);
		}else{
			colNames.append("\"").append(getWithoutAsteriskCol(aas[0])).append("\"");
		}
		return colNames.toString();
	}
	/***
	 *  获取列名
	 * @param column
	 * @return
	 */
	public static String getWithoutAsteriskCol(String column){
		return column.indexOf("☆☆")==-1?column:column.split("☆☆")[1];
	}
	/**
	 * @param
	 * @throws ParseException 
	 * @throws UnsupportedEncodingException 
	 * x-IBM1006
x-IBM1025
x-IBM1046
x-IBM1097
x-IBM1098
x-IBM1112
x-IBM1122
x-IBM1123
x-IBM1124
x-IBM1364
x-IBM1381
x-IBM1383
x-IBM300
x-IBM33722
x-IBM737
x-IBM833
x-IBM834
x-IBM856
x-IBM874
x-IBM875
x-IBM921
x-IBM922
x-IBM930
x-IBM933
x-IBM935
x-IBM937
x-IBM939
x-IBM942
x-IBM942C
x-IBM943
x-IBM943C
x-IBM948
x-IBM949
x-IBM949C
x-IBM950
x-IBM964
x-IBM970
	 */
	
	public static String getValueByElement(String xmlNodeStr,String element){
		
		try{
			
			
			if(xmlNodeStr.indexOf(element)>=0){
				String str1 = xmlNodeStr.split(element)[0];//aaadr
				String str2 = xmlNodeStr.split(element)[1];//\"地址\"asdfsdf IDNUM=\"身份证\"少的地方"
				String str2_end = str2.split("\"")[1];//地址
				//String replaceStr = element+"\""+str2_end+"\"";
				//aaadrasdfsdf IDNUM=\"身份证\"少的地方
				return str2_end;
			}else if(xmlNodeStr.indexOf(element.toLowerCase())>=0){
				String str1 = xmlNodeStr.split(element.toLowerCase())[0];//aaadr
				String str2 = xmlNodeStr.split(element.toLowerCase())[1];//\"地址\"asdfsdf IDNUM=\"身份证\"少的地方"
				String str2_end = str2.split("\"")[1];//地址
				//String replaceStr = element+"\""+str2_end+"\"";
				//aaadrasdfsdf IDNUM=\"身份证\"少的地方
				return str2_end;
			}else if(xmlNodeStr.indexOf(element.toUpperCase())>=0){
				String str1 = xmlNodeStr.split(element.toUpperCase())[0];//aaadr
				String str2 = xmlNodeStr.split(element.toUpperCase())[1];//\"地址\"asdfsdf IDNUM=\"身份证\"少的地方"
				String str2_end = str2.split("\"")[1];//地址
				//String replaceStr = element+"\""+str2_end+"\"";
				//aaadrasdfsdf IDNUM=\"身份证\"少的地方
				return str2_end;
			}else{
				logger.info("无匹配项原值返回xmlNodeStr==:"+xmlNodeStr+"||element==:"+element);
				return xmlNodeStr;
			}
			
		}catch(Exception e){
			e.printStackTrace();
			
			logger.error("xmlNodeStr==:"+xmlNodeStr+"||element==:"+element);
		}
		return xmlNodeStr;
		
	}
	
	/**
	 * 
	 * @param xmlNodeStr xml节点内容  
	 * @param element    节点内部 节点
	 * @return   去掉按节点内容后的内容
	 */
	public static String subStr(String xmlNodeStr,String element){
	
		String str1 = xmlNodeStr.split(element)[0];//aaadr
		String str2 = xmlNodeStr.split(element)[1];//\"地址\"asdfsdf IDNUM=\"身份证\"少的地方"
		
			String str2_end = str2.split("\"")[1];//地址
			
			String replaceStr = element+"\""+str2_end+"\"";	
		
		
		//aaadrasdfsdf IDNUM=\"身份证\"少的地方
		return xmlNodeStr.replace(replaceStr, "");
		
	}
	public static void main(String[] args) throws ParseException, UnsupportedEncodingException {
		
		
		System.out.println(ascii("asdfs1121只公布为（）水),sdf电费"));
		System.out.println("|"+rtrim("   asdfs1121只公布为（）水)  ,sdf电费   ")+"|");

		// grep 授权命令  -C catalina.out


	}
	
	/**
	 * 获取临时表
	 * @param tableOwner  表用户
	 * @param tableName   表名
	 * @param length      表名长度 oracle是30
	 * @return
	 */
	public static String getTmpTableName(String tableOwner,String tableName,int length){
		
		// 临时表名
		String tableTmp = "\""+tableOwner + "\".\"" + tableName+ "_hrtmp\"";
		if ((tableName+ "_hrtmp").length() > length) {// 临时表名过长,进行截取
			tableTmp ="\""+ tableOwner + "\".\""
					+ tableName.substring(6) + "_hrtmp\"";
		}
		
		return tableTmp;
	}
	
	/**
	 * 获取临时表
	 * @param tableOwner  表用户
	 * @param tableName   表名
	 * @param length      表名长度 oracle是30
	 * @return
	 */
	public static String getTmpTableNameOnly(String tableOwner,String tableName,int length){
		// 临时表名
		String tableTmp = tableName+ "_hrtmp";
		if ((tableName+ "_hrtmp").length() > length) {// 临时表名过长,进行截取
			tableTmp = tableName.substring(6) + "_hrtmp";
		}
		return tableTmp;
	}
	
	/**
	 * 获取临时表
	 * @param   表用户
	 * @param tableName   表名
	 * @param length      表名长度 oracle是30
	 * @return
	 */
	public static String getTmpTableNameOnlyDM(String tableName,int length){
		// 临时表名
		String tableTmp = "\""+tableName+ "_hrtmp\"";
		if ((tableName+ "_hrtmp").length() > length) {// 临时表名过长,进行截取
			tableTmp = "\""+tableName.substring(6) + "_hrtmp\"";
		}
		return tableTmp;
	}
	/**
	 * 获取临时表(不带引号)
	 * @param tableOwner  表用户
	 * @param tableName   表名
	 * @param length      表名长度 oracle是30
	 * 
	 * @return
	 */
	public static String getOtherDBTmpTableName(String dbtype,String tableOwner,String tableName,int length){
		// 临时表名
		String tableTmp = "";
		if("SYBASE".equals(dbtype)){
			tableTmp = "\""+tableOwner + "\".\"" + tableName+ "_hrtmp\"";
		}else if("SQLSERVER".equals(dbtype)){
			tableTmp = "\""+tableOwner + "\".[" + tableName+ "_hrtmp]";
		}else if("MYSQL".equals(dbtype)){//表名最长64位
			tableTmp = "`"+tableOwner + "`.`" + tableName+ "_hrtmp`";
		}else if("INFORMIX".equals(dbtype)){
			tableTmp =  tableName+ "_hrtmp";
		}else{
			tableTmp = tableOwner + "." + tableName+ "_hrtmp";
		}
		if ((tableName+ "_hrtmp").length() > length) {// 临时表名过长,进行截取
			
			if("MYSQL".equals(dbtype)){
				tableTmp ="`"+tableOwner + "`.`"
				+ tableName.substring(6) + "_hrtmp`";
			}else{
				tableTmp =tableOwner + "."
				+ tableName.substring(6) + "_hrtmp";
			}
			
			
		}
		return tableTmp;
	}
	
	/**获取临时表名(本地脱敏,分块所需要的名称)
	 * @param tableName
	 * @param length
	 * @return
	 */
	public static String getTmpTableName(String tableName,int length){
		
		// 临时表名
		String tableTmp =tableName+"_hrtmp";
		if (tableTmp.length() > length) {// 临时表名过长,进行截取
			tableTmp =tableName.substring(6) + "_hrtmp";
		}
		return tableTmp;
	}
	
	/**
	 * 文件目录末尾不带/自动添加/
	 * @param filePathStr
	 * @return
	 */
	public static String getNewFilePath(String filePathStr){
		String end1file = filePathStr.substring(filePathStr.length() - 1,
				filePathStr.length());

		if ("/".equals(end1file)) {
			filePathStr = filePathStr;
	
		} else {
			filePathStr = filePathStr + "/";

		}
		return filePathStr;
	}
	
	
	public static String getSqlByList(List list,int Count ,String tableName){
		/*List list = new ArrayList();
		
		list.add("aa");
		list.add("aa");
		list.add("aa");
		list.add("aa");
		list.add("bb");*/
		//list.add("bb");
		StringBuffer sql = new StringBuffer();
		
		sql.append(" in (");
		if(null!=list && list.size()>=1){
			
			int list_size = list.size();
			int number=0;
			for(int i=0;i<list_size;i++){
				++number;
				
				sql.append("'").append(list.get(i)).append("',");
				
				if(number%Count==0){
					sql.setLength(sql.length()-1);
					//sql.append(") or ('1',");
					sql.append(") or "+tableName+" in ('1',");
				//	sql.setLength(sql.length()-1);
				//	sql.append(") or (");
					number =0;
					//sql_new1.setLength(0);
				}else{
				//	sql.append("'").append(list.get(i)).append("',");
				}
				
			}
			
			sql.setLength(sql.length()-1);
			sql.append(")");
			
			return sql.toString();
			
			//System.out.println(sql);
			
	}else{
		return " in ('1')";
	}
		
	}
	
	
	public static String getSqlByList(String tagTileName,String tagEndName,List list,int Count ,String tableName){
		/*List list = new ArrayList();
		
		list.add("aa");
		list.add("aa");
		list.add("aa");
		list.add("aa");
		list.add("bb");*/
		//list.add("bb");
		StringBuffer sql = new StringBuffer();
		
		sql.append(" in (");
		if(null!=list && list.size()>=1){
			
			int list_size = list.size();
			int number=0;
			for(int i=0;i<list_size;i++){
				++number;
				
				sql.append(tagTileName+"'").append(list.get(i)).append("'"+tagEndName+",");
				
				if(number%Count==0){
					sql.setLength(sql.length()-1);
					//sql.append(") or ('1',");
					sql.append(") or "+tableName+" in ('1',");
				//	sql.setLength(sql.length()-1);
				//	sql.append(") or (");
					number =0;
					//sql_new1.setLength(0);
				}else{
				//	sql.append("'").append(list.get(i)).append("',");
				}
				
			}
			
			sql.setLength(sql.length()-1);
			sql.append(")");
			
			return sql.toString();
			
			//System.out.println(sql);
			
	}else{
		return " in ('1')";
	}
		
	}
	
	
	public static List<String> getInSqlByList(List<String> list,int Count ,String tableName){
			List<String> inSqlList = new ArrayList<String>();
			StringBuffer sql = new StringBuffer();
			sql.append(tableName+" IN (");
			if(null!=list && list.size()>=1){
				int list_size = list.size();
				int number=0;
				for(int i=0;i<list_size;i++){
					++number;
					
					if(null!=list.get(i) && !list.get(i).trim().equals("")){
						sql.append("'").append(list.get(i)).append("',");
					}
					
					if(number%Count==0){
						sql.setLength(sql.length()-1);
						//sql.append(") or ('1',");
						sql.append(") ");
						inSqlList.add(sql.toString());
						sql.setLength(0);
						sql.append(tableName+" IN (");
						
						number =0;
					}else{
						
					}
					
					
				}
				
				
				if(null!=sql && sql.length()>(tableName+" IN (").length()){
					inSqlList.add(sql.substring(0, sql.length()-1)+")");
				}else{
					
				}
				
				/*if(null==inSqlList || inSqlList.size()<=0){
					
					
					
					
					
				}*/
				
				return inSqlList;
		}else{
			return inSqlList;
		}
	}
	
	
/**
 * 截取掉前后的字符
 * @param data
 * @return
 */
	public static String subFristAndEndChar(String data,String tag){
		 
		 if(data.length()>=2){
			// System.out.println(data.substring(0,1));
			if(data.substring(0,1).equals(tag)){
				data = data.substring(1,data.length());
			//	System.out.println(data);
			}
			
			if(data.substring(data.length()-1,data.length()).equals(tag)){
				data = data.substring(0,data.length()-1);
			//	System.out.println(data);
			}
		
		return data;
	}else{
		return data;
	}
		 
	}
	
	
	
	/**
	 * 判断内容前后是否包含字符
	 * @param data
	 * @return
	 */
		public static boolean isTagStartEndChar(String data,String tag){
			 
		 if(data.length()>=2){
				if(data.endsWith(tag) && data.startsWith(tag)) {//前后是否是tag
					return true;
				}else{
					return false;
				}
			}else{
				return false;
			}
		}
		
	
	/**
	 * 获取临时表
	 * @param tableOwner  表用户
	 * @param tableName   表名
	 * @param length      表名长度 oracle是30
	 * @return
	 */
	public static String getDB2TmpTableName(String tableOwner,String tableName,int length){
		
		// 临时表名
		String tableTmp = "\""+tableOwner + "\".\"" + tableName+ "_hrtmp\"";
		if ((tableName+ "_hrtmp").length() > length) {// 临时表名过长,进行截取
			tableTmp =tableOwner + "."
					+ tableName.substring(6) + "_hrtmp";
		}
		
		
		return tableTmp;
	}
	
	public static String getSqlByList(List list,int Count){
		/*List list = new ArrayList();
		
		list.add("aa");
		list.add("aa");
		list.add("aa");
		list.add("aa");
		list.add("bb");*/
		//list.add("bb");
		StringBuffer sql = new StringBuffer();
		
		sql.append(" in (");
		if(null!=list && list.size()>=1){
			
			int list_size = list.size();
			int number=0;
			for(int i=0;i<list_size;i++){
				++number;
				
				sql.append("'").append(list.get(i)).append("',");
				
				if(number%Count==0){
					sql.setLength(sql.length()-1);
					//sql.append(") or ('1',");
					sql.append(") or  ('1',");
				//	sql.setLength(sql.length()-1);
				//	sql.append(") or (");
					number =0;
					//sql_new1.setLength(0);
				}else{
				//	sql.append("'").append(list.get(i)).append("',");
				}
				
			}
			
			sql.setLength(sql.length()-1);
			sql.append(")");
			
			return sql.toString();
			
			//System.out.println(sql);
			
	}else{
		return " in ('1')";
	}
		
	}
	
	/**
	 * 文件后缀
	 * @param fileSuffix
	 * @return
	 */
	public static String getFileSuffix(String fileSuffix){
		
		if(null!=fileSuffix && fileSuffix.length()>=1){
			
			if(fileSuffix.startsWith(".")){
				return fileSuffix;
			}else{
				return "."+fileSuffix;
			}
		}else{
			return "";
		}
	}
	/**
	 * 获取返回信息
	 * @param retMessage
	 * @param length
	 * @return
	 */
	public static  String getRetMessage(String retMessage,int length){
		
		if(null!=retMessage && retMessage.length()>=length){
			return retMessage.substring(0,length);
		}else{
			return retMessage;
		}
	}
	/**
	 * 
	 * @param end     结束时间
	 * @param begin   开始时间
	 * @return
	 */
	public static String compareDate(Date end,Date begin){

		// SimpleDateFormat dfs = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");  
		  // java.util.Date begin=dfs.parse("2004-01-02 11:30:24");  
		  // java.util.Date end = dfs.parse("2004-01-02 12:30:24");  
		
		if(end == null || begin == null){
			return null;
		}
		
		   long between=(end.getTime()-begin.getTime())/1000;//除以1000是为了转换成秒  
		   long day1=between/(24*3600);  
		   long hour1=between%(24*3600)/3600;  
		   long minute1=between%3600/60;  
		   long second1=between%60;  
		   if(day1!=0){
			   System.out.println(day1+"天"+hour1+"小时"+minute1+"分"+second1+"秒");
			   return day1+"天"+hour1+"小时"+minute1+"分"+second1+"秒";
		   }else if(day1==0 && hour1!=0){
			   System.out.println(hour1+"小时"+minute1+"分"+second1+"秒");  
			   return hour1+"小时"+minute1+"分"+second1+"秒";
		   }else if(day1==0 && hour1==0 && minute1!=0){
			   System.out.println(minute1+"分"+second1+"秒");
			   return minute1+"分"+second1+"秒";
		   }else if(day1==0 && hour1==0 && minute1==0 ){
			   System.out.println(second1+"秒");
			   return second1+"秒";
		   }else{
			   return null;
		   }
		 //  System.out.println(""+day1+"天"+hour1+"小时"+minute1+"分"+second1+"秒");  
	
	}
	
	
	/**
	 * 	//数值脱敏：要在0至30%的范围内随机取一个百分比脱敏。
		//如数字100，随机取到的范围是+20%，就脱成120。取到的范围是-10%，就脱敏90。不取0
	 */
	public static BigDecimal raseData(String paramStrings)throws Exception{
		//如果脱敏字符串去掉空格后为空，返回空格
		if(paramStrings == null || "".equals(paramStrings.trim())){
			return null;
		}
		
		String val = paramStrings.trim();
		DecimalFormat df= new DecimalFormat("######0.00");   
		double valued = 0;
		
		try{
			valued  = Double.valueOf(val);
			Random rand = new Random();
		
			int r = rand.nextInt(31); //生成[-30,30]之间的整数
			if(r==0) r=10;
			double percent = (100.0 + r)/100 ;
			valued = valued * percent;
		}catch(Exception e){
			return null;
		}
		return new BigDecimal(df.format(valued));
	} 
	
	
	/**
	 * 	//数值脱敏：要在-30%至0的范围内随机取一个百分比脱敏。
		//如数字100，随机取到的范围是+20%，就脱成120。取到的范围是-10%，就脱敏90。不取0
	 */
	public static BigDecimal reduceData(String paramStrings)throws Exception{
		//如果脱敏字符串去掉空格后为空，返回空格
		if(paramStrings == null || "".equals(paramStrings.trim())){
			return null;
		}
		String val = paramStrings.trim();
		DecimalFormat df= new DecimalFormat("######0.00");   
		double valued = 0;
		
		try{
			valued  = Double.valueOf(val);
			Random rand = new Random();
		
			int r = 0-rand.nextInt(31); //生成[-30,30]之间的整数
			if(r==0) r=-10;
			double percent = (100.0 + r)/100 ;
			valued = valued * percent;
		}catch(Exception e){
			return null;
		}
		return new BigDecimal(df.format(valued));
	} 
	
	
	
	
	/**
     * 判断字符是否为中文
     * @param c
     * @return
     */
    public static  boolean isChinese(char c){
        String sb = String.valueOf(c); //将字字符转化成字符串的形式
        return sb.getBytes().length == 1 ? false : true;
    }
    /**
     * 截取字符串
     * @param str 字符串
     * @param len 要截取的字节数
     * @return 截取的字符串
     */
    public static String interceptStr(String str, int len){
        if(len==0 || str==null || str.equals("")){
            return "";
        }else if(len<0){
            System.out.println("参数len输入非法");
        }
        char[] chars = str.toCharArray(); //将字符串转换成字符数组，中文占用两个字符，英文占用一个字符
        StringBuilder sb = new StringBuilder();
        int count = 0; //用来截取当前截取的字符串的长度
        int  char_length=0;
        String bak_str ="A";
        Map<Integer,String> charMap = new HashMap<Integer,String>();
        for(char cc:chars){
        	char_length ++;
        	charMap.put(char_length, String.valueOf(cc));
            if(count < len){
                if(isChinese(cc)){
                    //如果要求截取的字符串长度只差一，但是接下来是中文字符
                    //则截取子串中不包括这个中文字符
                 //   if(count+1 == len){
                //        return sb.toString();
                //    }else{
                    	if(!isChinese(
                    			charMap.get(char_length-1) == null?bak_str.charAt(0):
                    				charMap.get(char_length-1).charAt(0))
                    	){//上一个字符是中文就+2不是中文就+4
                    	//	System.out.println("@@@@@@@>>"+charMap.get(char_length-1));
                    		 count = count+4;
                    	}else{
                    	//	System.out.println("@@@@@@@@@>中文>"+charMap.get(char_length-1));
                    		count = count+2;
                    	}
                    	if(count<=len){
                     		sb.append(cc);	
                     	}
                   // }
               // }else{
                 //   count = count+1;
               //     sb.append(cc);
                }else{
                	count = count+1;
                	 sb.append(cc);
                }
            }else{
                break;
            }
        }
        return sb.toString();
    }
    //去掉右侧空格，保留左侧空格
    public static  String  rtrim(String str){
    	if (str == null || str.equals("")) {
    		   return str;
    		  } else {
    		   return str.replaceAll("[　 ]+$", "");
    		  }
    }
    
    /**
     * 库到库时使用
     * 非 ascii1-127位和中文替换掉.
     * @param s
     * @return
     */
    public static  String ascii(String s){
    	
    	//return s.replaceAll("[^\\p{ASCII}\\（\\）\\u4e00-\\u9fa5]", "");
		return s;
    }
    
    public static  String newString(String s){
    	
    	return s.replaceAll("^[\u4e00-\u9fa5_a-zA-Z0-9]+$", "");
    }


    
    
    /**
     * AS400本地脱敏时使用
     * @param s
     * @return
     */
    public static  String ascii2(String s){
    	return s.replaceAll("[^\\p{ASCII}\\u4e00-\\u9fa5]", "");
    }
    
    /**
     * 去掉xml头尾的脏数据
     * @param xmlStr
     * @return
     */
    public static String getXmlString(String xmlStr){
    	
    //	xml = xml.replaceAll("\r|\n", "");
    	xmlStr=xmlStr.substring(xmlStr.indexOf("<?xml"),xmlStr.lastIndexOf(">")+1);
    	return xmlStr;
    }
    /**
     * 获取xml头前面的脏数据
     * @param xmlStr
     * @param tagStr
     * @return
     */
    public static String getStartString(String xmlStr,String tagStr){
	
    	String startStr = "";
    	startStr = xmlStr.substring(0,xmlStr.indexOf(tagStr));
		return startStr;
	
    }
    /**
     * 获取xml尾后面的脏数据
     * @param xmlStr
     * @param tagStr
     * @return
     */
    public static String getEndString(String xmlStr,String tagStr){
		String endStr = "";
		endStr = xmlStr.substring(xmlStr.lastIndexOf(tagStr)+1,xmlStr.length());
		
		return endStr;
    }
    
     /**
     * 
     * @param roles
     * @return
     */
    public static List<String> getRoleList(String roles){
    //	roles = "[\"001\",\"002\",\"003\"]";
    	
    	if(null == roles ||roles.length()<=0){
    		
    		return null;
    	}
    	
    	roles = roles.replace("[", "").replace("]","").replace("\"","");
    	
    	System.out.println(roles);
    	
    	if(null == roles ||roles.length()<=0){
    		
    		return null;
    	}
    	
    	String[] roless = roles.split(",");
    	
    	List<String> list = new ArrayList<String>();
    	for(String role:roless){
    		list.add(role);
    	}
    	
    	System.out.println(list);
    	
    	
    	return list;
    }
    
    /**
     * list 转 数组
     * @param lists
     * @return
     */
    public static String[] list2Srings(List<String> lists){
    	String[] strs = new String[lists.size()];
		lists.toArray(strs);
		return strs;
    }
    /**
     * 数组转字符串
     */
    public static String strs2Sring(String[] strs){
    	
		return Arrays.toString(strs);
    }
    /**
     * list 转 string
     * @param lists
     * @return
     */
    public static String list2Str(List<String> lists){
    	String[] strs = list2Srings(lists);
    	return strs2Sring(strs);
    }
    
    public static String newIp(String IP){
StringBuffer newIp = new StringBuffer();

	if(null == IP){
		return ""; 
	}
			
		int ip_size = IP.length();
		
		
		for(int i =0 ;i<ip_size;i++){
			if(i ==ip_size-1 ){
				newIp.append(IP.substring(ip_size-1,ip_size));
			}else if(i ==ip_size-2 ){
				newIp.append(IP.substring(ip_size-2,ip_size-1));
			}else if(i == 0 ){
				newIp.append(IP.substring(0,1));
			}else if(i == 1 ){
				newIp.append(IP.substring(1,2));
			}else{
				newIp.append("*");	
			}
		}
		
		//System.out.println("newIp==:"+newIp.toString());
		return newIp.toString();
	
    }
}
