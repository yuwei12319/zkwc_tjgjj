package com.oracledump.utils;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.bind.DatatypeConverter;

import org.apache.commons.codec.binary.Hex;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.log4j.Logger;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;

//import com.oracledump.bean.OracleDataPumpColumnBean;
//import com.oracledump.bean.OracleDataPumpTableBean;
import com.oracledump.bean.OracleDumpBean;
import com.oracledump.bean.OracleFieldType;


public class OracleDataPumpUtils extends OracleDumpCommonUtils{
	private static Logger logger = Logger.getLogger(OracleDataPumpUtils.class);
	//数据信息开始标记
	private static final char LTCHAR='<';
	//表信息行开始标记
	private static final String TABLEINFOSTARTINDEX="<STRMTABLE_T>";
	//数据信息行开始标记
	private static final String TABLEDATESTART="</ROW></ROWSET>";
	//数据泵导出的最后一个为系统表信息，跳过，不用记录，例如： SYS_EXPORT_SCHEMA_01 、SYS_EXPORT_TABLE_01
	private static final String  SYSTABLE="SYS_EXPORT_";
	//存储字段类型和dump 数字的对应关系
	private  static   Map<Integer ,OracleFieldType> map =new  LinkedHashMap<Integer ,OracleFieldType>();
	
	static {
		//key 数字 是数据泵中定义的。
		map.put(1, OracleFieldType.VARCHAR2);
		map.put(2, OracleFieldType.NUMBER);
		map.put(12, OracleFieldType.DATE);
		map.put(96, OracleFieldType.NCHAR);
		map.put(180, OracleFieldType.TIMESTAMP);
		map.put(181, OracleFieldType.TIMESTAMP);
		map.put(231, OracleFieldType.TIMESTAMP);
	}
	public static void main(String[] args) throws Exception {
		
		String path="D:\\usr\\datapump\\test_wm_str.dmp";
		path="D:\\usr\\datapump\\test_wm_3.dmp";
		path="D:\\usr\\datapump\\A_ALL2.dmp";
		path="D:\\usr\\datapump\\bjbank_expdp_bjbank.dmp";
		//path="D:\\usr\\datapump\\bjbank_expdp_custom.dmp";
		
		File file=new File(path);
		OracleDataPumpUtils utils=new OracleDataPumpUtils();
		RandomAccessFile raf = new RandomAccessFile(path, "r");
		String charsetName="GBK";
		String hexString="c116";
		byte[] bytes=DatatypeConverter.parseHexBinary(hexString);
		String num=utils.parseBytesNumber( bytes);
		long  start=System.currentTimeMillis();
		Map<String, OracleDumpBean> tableInfoMap=utils.geTableInfoAndDataStartIndex(file);
		System.out.println("解析耗时："+(System.currentTimeMillis()-start)/1000.0);
		for( Map.Entry<String, OracleDumpBean> entry: tableInfoMap.entrySet()) {
			OracleDumpBean  bean=entry.getValue();
			List<OracleFieldType> fieldTypeList =	bean.getFiledTypeList();
			List<String> columNameList=bean.getColumNames();
			 String tableName=entry.getKey();
			 long dataStartIndex=bean.getStartDataIndex();
			 long frontLength=4;
			utils.readRangeTableDatas( raf, columNameList,fieldTypeList,charsetName,  tableName,  dataStartIndex,frontLength);			
		
		}
		
	}
	/**
	 * 获取表的信息和数据开始下标位置
	 *
	 * Title: geTableInfoAndDataStartIndex
	 *
	 * Description: 
	 * 
	 * @param file
	 * @return
	 * @throws IOException
	 *
	 */
	 @Override
	public Map<String, OracleDumpBean> geTableInfoAndDataStartIndex(File file) throws IOException {

		BufferedInputStream buffered = null;
		// 数据开始下标标识
		boolean bStartDataIndex = false;
		// 读取到的byte
		int intch = -1;
		// 前一个数值
		char priorIntch = '0';
		// 读取字节计数器
		long pos = 0L;
		// 前一行读取字节计数器
		long priorpos = 0L;
		// dump 文件大小
		long size = file.length();
		// 暂存一行数据
		StringBuilder sb = new StringBuilder(10240);
		// 用于记录数据开始的字节 数据开始的位置\000\000\000\000\000
		Map<String, OracleDumpBean> map = new LinkedHashMap<String, OracleDumpBean>();
		try {
			buffered = new BufferedInputStream(new FileInputStream(file), 4 * 1024);
			OracleDumpBean bean = null;
			while ((intch = buffered.read()) != -1) {
				// 字节计数
				pos++;
				if (intch == LF) {
					// 表信息 xml
					if (sb.indexOf(TABLEINFOSTARTINDEX) > -1) {
						bean = paseStrmtable_t(sb.toString());
						bStartDataIndex = true;
					} else if (bStartDataIndex && sb.indexOf(TABLEDATESTART) > -1) {
						// +5 是由于每行开头都是以3c 00 ** ** 开始
						for (int i = 0; i < sb.length(); i++) {
							if (priorIntch == HEXNULL && sb.charAt(i) == LTCHAR) {
								logger.info("表[" + bean.getTableName() + "],数据起点为：" + (priorpos + i + 4));
								bean.setStartDataIndex(priorpos + i + 4);
								map.put(bean.getTableName(), bean);
								break;
							}
							priorIntch = sb.charAt(i);
						}
						bStartDataIndex = false;
					}
					// 清空数据
					sb.setLength(0);
					// 记录前一行数据
					priorpos = pos;
					// 不往sb中记录行分隔符
					continue;
				}
				sb.append((char) intch);
				
				// 进度查看
				if (pos % 100000000 == 0) {
//					DecimalFormat df = new DecimalFormat("0.00");//格式化小数  
//					String num = df.format((float)a/b);//返回的是String类型
					logger.info("解析字节数：[" + pos + "],解析进度："
							+ new BigDecimal((float) pos / size * 100).setScale(3, BigDecimal.ROUND_HALF_UP).doubleValue()
							+ "%");
				}
			}
			logger.info(file.getAbsolutePath()+" 解析完成,扫描表["+map.size()+"]个表。");
		} finally {
			if (buffered != null) {
				try {
					buffered.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}

		return map;
	}

	/***
	 * 处理数据
	 * 
	 * @param raf
	 * @param columNameList
	 * @param fieldTypeList
	 * @param charsetName
	 * @param dataStartIndex
	 * @param frontLength
	 * @return
	 * @throws IOException
	 */
	 @Override
	public List<Map<String, String>> readRangeTableDatas(RandomAccessFile raf,List<String> columNameList,
			List<OracleFieldType> fieldTypeList,
		 String charsetName, String tableName, long dataStartIndex,
			long frontLength) {
		StringBuilder sb = new StringBuilder(1024);
		//
		long line = 0;
		// 字段下标
		int filedIndex = 0;
		//int index = 0;
		List<Map<String, String>> list = new ArrayList<Map<String, String>>((int) frontLength);
		Map<String, String> map = new LinkedHashMap<String, String>();
		Integer dataLen =-1;
		try {
			while (true && line < frontLength) {
				 dataLen = readDataLenBytes(raf, dataStartIndex, new byte[1]);
				// index++;
				// 一行数据 16进制：3C 10进制：60 
				if (dataLen == 60) {
				 //   logger.info(line + "-行数据：" + (sb.length() == 0 ? "空行。。。。。" : sb.substring(0, sb.length() - 1)));
					// +3 目前还不知道什么意思
				    dataStartIndex += 1+3;
					sb.setLength(0);
					filedIndex = 0;
					list.add(map);
					map = new LinkedHashMap<String, String>();
					line++;
					continue;
				} else if (dataLen == 0) {
					// 数据取完
					++line;
				   // logger.info(line + "-行数据：" + (sb.length() == 0 ? "空行。。。。。" : sb.substring(0, sb.length() - 1)));
				//	 logger.info("----------------数据取完：");
					filedIndex = 0;
					list.add(map);
					map = new LinkedHashMap<String, String>();
					break;
				} else if (dataLen == 255) {
					// 16进制：ff 为NULL
					sb.append("NULL" + SEPARATOR);
					map.put(columNameList.get(filedIndex), null);
					filedIndex++;
					dataStartIndex += 1;
					// logger.info("----------------null："+columNameList.get(filedIndex -1));
					continue;
				} else {
					// 一列
					dataStartIndex += 1;
					String dataValue = readDataValueBytes(raf, dataStartIndex, new byte[dataLen], charsetName,fieldTypeList.get(filedIndex));
					dataStartIndex += dataLen;
					sb.append(dataValue + SEPARATOR);
					map.put(columNameList.get(filedIndex), dataValue);
					//字段下标
					filedIndex++;
				}
			}
			logger.info("解析表["+tableName+"]前["+ frontLength+"]行完成。");
		} catch (Exception e) {
			logger.error(tableName + "，读取dump文件反生异常：" + e);
			e.printStackTrace();
		}
		// raf.close();
		return list;
	}
	

	/**
	 * 解析dump 字段值
	 * 
	 * @param raf
	 * @param pos
	 * @param bytes
	 * @param charsetName
	 * @param fieldType
	 * @return
	 * @throws IOException
	 */
	 @Override
	public String readDataValueBytes(RandomAccessFile raf, long pos, byte[] bytes, String charsetName,OracleFieldType fieldType) throws IOException  {
		raf.seek(pos);
		raf.read(bytes);
	//	String hexString = Hex.encodeHexString(bytes);
//		logger.info(fieldType+":["+hexString+"]");
		if(OracleFieldType.VARCHAR2.equals(fieldType)) {
			//字符类型
			//new String(DatatypeConverter.parseHexBinary(hexString), charsetName);
			return  new String(bytes, charsetName);
		}else if(OracleFieldType.NCHAR.equals(fieldType)) {
			//字符类型
			return new String(bytes, charsetName).replace(" ", "");
		}else if(OracleFieldType.NUMBER.equals(fieldType)) {
			//number
			return parseBytesNumber(bytes);
		}else if(OracleFieldType.DATE.equals(fieldType)) {
		//date	
			return parseBytesDate(bytes);
		}else if(OracleFieldType.TIMESTAMP.equals(fieldType)) {
		//datetime
			return parseBytesTimestamp(bytes);
		}else {
			logger.error("["+fieldType+"]不支持的数据类型");
			throw new UnsupportedEncodingException("["+fieldType+"]不支持的数据类型");
		}
	};	
	/**
	 * 解析dump数据中的STRMTABLE_T xml 
	 *
	 * Title: paseStrmtable_t
	 *
	 * Description: 
	 * 
	 * @param xmlStr
	 * @return
	 *
	 */
    private static OracleDumpBean paseStrmtable_t(String xmlStr) {
        Document doc = null; 
        OracleDumpBean tableBean=new OracleDumpBean();
       
        try {    
            doc = DocumentHelper.parseText(xmlStr); // 将字符串转为XML    
            Element rootElt = doc.getRootElement(); // 获取根节点    
         tableBean.setTableOwner(rootElt.elementText("OWNER_NAME"));
         tableBean.setTableName(rootElt.elementText("NAME"));
         //跳过系统表
         if(tableBean.getTableName().indexOf(SYSTABLE)==-1) {
         // 获取根节点下的子节点COL_LIST 
         Element colListEle = rootElt.element("COL_LIST");
      // 获取子节点COL_LIST下的子节点COL_LIST_ITEM  
         Iterator<?> colListItemIter = colListEle.elementIterator("COL_LIST_ITEM");   
        // 遍历COL_LIST_ITEM节点    
         List<OracleFieldType>  columnTypeList=new ArrayList<OracleFieldType>();
         List<String> columNameList=new ArrayList<String>();
         Map<String, String> tableNameAndTypeMap=new LinkedHashMap<String, String>();
         //拼接建表语句
         StringBuffer createSql=new StringBuffer();
         createSql.append("CREATE TABLE ")
     	.append(tableBean.getTableName()).append(" ( ");
            while (colListItemIter.hasNext()) {    
                Element element = (Element) colListItemIter.next(); 
                     columNameList.add(element.elementText("NAME"));
                	 //对应的字段类型
                     columnTypeList.add(map.get(NumberUtils.createInteger(element.elementText("TYPE_NUM"))));
                     //字段名
                     createSql.append(element.elementText("NAME"))
                     .append(" ")
                     //字段类型
                     .append(map.get(NumberUtils.createInteger(element.elementText("TYPE_NUM"))))
                     //字段长度
                     .append(" (")
                     .append(element.elementText("LENGTH"))
                     .append(") ")
                     //字符是否为NULL
                     .append(NumberUtils.createInteger(element.elementText("TYPE_NUM"))==2? " NOT NULL , ":" , ");
                     //PRIMARY KEY ("NUM")

                     tableNameAndTypeMap.put(element.elementText("NAME"), map.get(NumberUtils.createInteger(element.elementText("TYPE_NUM"))).name());
            }
            tableBean.setCreateTableSql(createSql.substring(0, createSql.lastIndexOf(","))+")");
            tableBean.setColumNames(columNameList);
            tableBean.setFiledTypeList(columnTypeList);
            tableBean.setTableNameAndTypeMap(tableNameAndTypeMap);
         }
        } catch (Exception e) {    
            e.printStackTrace(); 
            return null;
        }    
		return tableBean;
    }
   /**
    * 组装比较简单的sql .为了与exp 导出的文件。相匹配。
    
	/**
	 * 解析dump数据中的STRMTABLE_T xml  
	 * 解析不用，dump中数据结构
	 *
	 * Title: paseStrmtable_t
	 *
	 * Description: 
	 * 
	 * @param xmlStr
	 * @return
	 *
	 */
    
    /***

	 * 数据泵解析字段长度
	 * 
	 * @param raf
	 * @param pos
	 * @param bytes
	 * @return
	 * @throws IOException
	 */
    @Override
	public Integer readDataLenBytes(RandomAccessFile raf, long pos,byte[] bytes) throws IOException {
		raf.seek(pos);
		// 一个字节长度，代表一个字段数据的值的长度
		raf.read(bytes);
		//String hexString = Hex.encodeHexString(bytes);
//		logger.info(pos+"<--大小："+Integer.parseInt(hexString, 16)+"<<<<<<<readDataLenBytes--》hexString=>"+hexString);
		// Integer valueLen = Integer.parseInt(hexString, 16);
		return bytesToInt(bytes);
		//return valueLen;
	};
//    
//    private static OracleDataPumpTableBean paseStrmtable_t2(String xmlStr) {
//        Document doc = null; 
//        OracleDataPumpTableBean tableBean=new OracleDataPumpTableBean();
//        try {    
//            doc = DocumentHelper.parseText(xmlStr); // 将字符串转为XML    
//            Element rootElt = doc.getRootElement(); // 获取根节点    
//          //  System.out.println("根节点：" + rootElt.getName()); // 拿到根节点的名称    
////          
//         tableBean.setVers_major(NumberUtils.createInteger(rootElt.elementTextTrim("VERS_MAJOR")));
//         tableBean.setVers_minor(NumberUtils.createInteger(rootElt.elementTextTrim("VERS_MINOR")));
//         tableBean.setVers_dpapi(NumberUtils.createInteger(rootElt.elementTextTrim("VERS_DPAPI")));
//         tableBean.setEndianness(NumberUtils.createInteger(rootElt.elementTextTrim("ENDIANNESS")));
//         tableBean.setCharset(rootElt.elementText("CHARSET"));
//         tableBean.setNcharset(rootElt.elementText("NCHARSET"));
//         tableBean.setDbtimezone(rootElt.elementText("DBTIMEZONE"));
//         tableBean.setFdo(rootElt.elementText("FDO"));
//         tableBean.setObj_num(NumberUtils.createInteger(rootElt.elementText("OBJ_NUM")));
//         tableBean.setOwner_name(rootElt.elementText("OWNER_NAME"));
//         tableBean.setName(rootElt.elementText("NAME"));
//         tableBean.setProperty(NumberUtils.createInteger(rootElt.elementText("PROPERTY")));
//        // System.out.println(rootElt.getName()+" :" + rootElt.getTextTrim());    
// 
//         
//         // 获取根节点下的子节点COL_LIST 
//         Element colListEle = rootElt.element("COL_LIST");
//      // 获取子节点COL_LIST下的子节点COL_LIST_ITEM  
//         Iterator<?> colListItemIter = colListEle.elementIterator("COL_LIST_ITEM");   
//            // 遍历COL_LIST_ITEM节点    
//         List<OracleDataPumpColumnBean>  columnList=new ArrayList<OracleDataPumpColumnBean>();
//            while (colListItemIter.hasNext()) {    
//                Element element = (Element) colListItemIter.next(); 
//               // Iterator<?> colItemIter = colListItemEle.elementIterator(); 
//                 
//               // while(colItemIter.hasNext()) {
//                	// Element element = (Element) colItemIter.next();
//                	 OracleDataPumpColumnBean columnBean=new OracleDataPumpColumnBean();
//                	 columnBean.setObj_num(NumberUtils.createInteger(element.elementText("OBJ_NUM")));
//                	 columnBean.setCol_num(NumberUtils.createInteger(element.elementText("COL_NUM")));
//                	 columnBean.setIntcol_num(NumberUtils.createInteger(element.elementText("INTCOL_NUM")));
//                	 columnBean.setSegcol_num(NumberUtils.createInteger(element.elementText("SEGCOL_NUM")));
//                	 columnBean.setCol_sortkey(NumberUtils.createInteger(element.elementText("COL_SORTKEY")));
//                	 columnBean.setBase_intcol_num(NumberUtils.createInteger(element.elementText("BASE_INTCOL_NUM")));
//                	 columnBean.setBase_col_type(NumberUtils.createInteger(element.elementText("BASE_COL_TYPE")));
//                	 columnBean.setProperty(NumberUtils.createInteger(element.elementText("PROPERTY")));
//                	 columnBean.setName(element.elementText("NAME"));
//                	 columnBean.setType_num(NumberUtils.createInteger(element.elementText("TYPE_NUM")));
//                	 //System.out.println(element.elementText("NAME")+":"+NumberUtils.createInteger(element.elementText("TYPE_NUM")));
//    
//                	 //对应的字段类型
//                	 columnBean.setType(map.get(NumberUtils.createInteger(element.elementText("TYPE_NUM"))).name());
//                	 columnBean.setLength(NumberUtils.createInteger(element.elementText("LENGTH")));
//                	 columnBean.setNot_null(NumberUtils.createInteger(element.elementText("NOT_NULL")));
//                	 columnBean.setCharsetid(NumberUtils.createInteger(element.elementText("CHARSETID")));
//                	 columnBean.setCharsetform(NumberUtils.createInteger(element.elementText("CHARSETFORM")));
//                	 columnBean.setCharlength(NumberUtils.createInteger(element.elementText("CHARLENGTH")));
//                   // System.out.println(element.getName()+" :" + element.getTextTrim());    
//                    columnList.add(columnBean);
//               // }
//              //  System.out.println("########################");    
//            }
//            tableBean.setCol_list(columnList);
//        } catch (Exception e) {    
//            e.printStackTrace(); 
//            return null;
//        }    
//		return tableBean;
//    }

}
