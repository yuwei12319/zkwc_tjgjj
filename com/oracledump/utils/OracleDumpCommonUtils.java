package com.oracledump.utils;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.bind.DatatypeConverter;

import org.apache.commons.codec.binary.Hex;

import com.oracledump.bean.OracleDumpBean;
import com.oracledump.bean.OracleFieldType;
/**
 * 工具基础父类，定义exp 数据泵解析需要的公共方法。
 * 
 *
 * Title: OracleDumpCommonUtils
 *
 * Description: 
 *
 * @author Ethan
 *
 * @date 2020年4月28日
 *
 */
public abstract class OracleDumpCommonUtils {

	// 字段分隔符
	protected static final char LF = '\n';
	protected static final char HEXNULL = '\000';
	protected static final char SEPARATOR = '\001';

	/**
	 * 获取表信息和数据开始的位置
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
	public abstract Map<String, OracleDumpBean> geTableInfoAndDataStartIndex(File file) throws IOException;

	/**
	 * 获取前 frontLength 条数据
	 *
	 * Title: readRangeTableDatas
	 *
	 * Description:
	 * 
	 * @param raf
	 * @param columNameList
	 * @param fieldTypeList
	 * @param charsetName
	 * @param tableName
	 * @param dataStartIndex
	 * @param frontLength
	 * @return
	 *
	 */
	public abstract List<Map<String, String>> readRangeTableDatas(RandomAccessFile raf, List<String> columNameList,
			List<OracleFieldType> fieldTypeList, String charsetName, String tableName, long dataStartIndex,
			long frontLength);
	/**
	 * 解析dump 字段值
	 *
	 * Title: readDataValueBytes
	 *
	 * Description: 
	 * 
	 * @param raf
	 * @param pos
	 * @param bytes
	 * @param charsetName
	 * @param fieldType
	 * @return
	 * @throws IOException
	 *
	 */
	public abstract String readDataValueBytes(RandomAccessFile raf, long pos, byte[] bytes, String charsetName,OracleFieldType fieldType) throws IOException;
	/**
	 * 将dump文件中的二进制转换为10进制数字
	 *
	 * Title: parseBytesNumber
	 *
	 * Description:
	 * 
	 * @param bytes
	 * @return
	 *
	 */
	/***
	 * 字段长度解析 -2 ：所有数据读取完成 -1 ：一行数据读取完成 -3 feff NULL
	 * 
	 * @param raf
	 * @param pos
	 * @param bytes
	 * @return
	 * @throws IOException
	 */
	protected abstract Integer readDataLenBytes(RandomAccessFile raf, long pos, byte[] bytes) throws IOException ;
	protected String parseBytesNumber(byte[] bytes) {

		StringBuffer sb = new StringBuffer();
		if (bytes[0] < 0) {
			// double divisor = Math.pow(100, ((byte) 63 + bytes[0]) - ( bytes.length-2)/2);
			for (int i = 1; i < bytes.length; i++) {
				// sb.append(bytes[i] - 1);
				sb.append(String.format("%02d", (bytes[i] - (byte) 1)));
			}
			// 正数
			// double divisor = (bytes[0] == (byte) -61 ? 1 : Math.pow(100, ((byte) -63 -
			// bytes[0]) * 1));
			double divisor = Math.pow(100, ((byte) 63 + bytes[0]) - (sb.length() - 1) / 2);
			if (sb.length() > 0) {
				BigDecimal value = BigDecimal.valueOf(Long.valueOf(sb.toString()))
						.multiply(BigDecimal.valueOf(divisor));

				return value.stripTrailingZeros().toPlainString();
			} else {
				return "0";
			}

		} else {
			// 负数
			for (int i = 1; i < bytes.length - 1; i++) {
				sb.append(String.format("%02d", ((byte) 101 - bytes[i])));
				// sb.append( (byte)101 - bytes[i]);
			}
			double divisor = -Math.pow(100, ((byte) 62 - bytes[0]) - (sb.length() - 1) / 2);
			BigDecimal value = BigDecimal.valueOf(Long.valueOf(sb.toString())).multiply(BigDecimal.valueOf(divisor));
			return value.stripTrailingZeros().toPlainString();
		}

	};

	/***
	 * 数字类型转换为dump文件格式的二进制
	 *
	 * Title: writeBytesNumber
	 *
	 * Description:
	 * 
	 * @param numberStr
	 * @return
	 *
	 */
	protected byte[] paseDumpBytesNumber(String numberStr) {
		BigDecimal number = new BigDecimal(numberStr);
		if (number.doubleValue() > 0) {
			// 正数
			// 1、计算符号位；193 16机制C1
			Integer symbols = 0;
			if (number.intValue() == 0) {
				// 小于1的整数
				symbols = 193 - number.precision();
				// 取小数部分
				// numberStr=Integer.valueOf(numberStr.split("\\.")[1]).toString();
			} else {
				// 大于1的整数
				symbols = 193 + (String.valueOf(number.longValue()).length() - 1) / 2;

			}
			StringBuilder sb = new StringBuilder();
			sb.append(Integer.toHexString(symbols));

			// 2.把数字切分为小数的整数部分和小数部分。长度补位偶数
			String integerPart = null;
			String decimalPart = null;
			if (numberStr.indexOf(".") > -1) {
				// 有小数部分
				String[] numberStrs = numberStr.split("\\.");
				if (number.intValue() > 0) {
					integerPart = numberStrs[0].length() % 2 == 0 ? numberStrs[0] : "0" + numberStrs[0];
					decimalPart = numberStrs[1].length() % 2 == 0 ? numberStrs[1] : numberStrs[1] + "0";
				} else {
					decimalPart = Integer.valueOf(numberStr.split("\\.")[1]) < 10
							? Integer.valueOf(numberStr.split("\\.")[1]) + "0"
							: Integer.valueOf(numberStr.split("\\.")[1]).toString();
				}

			} else {
				// 无小数部分
				integerPart = numberStr.length() % 2 == 0 ? numberStr : "0" + numberStr;
			}
			int endZeroNum = getEndZeroNum(integerPart);
			// 3、 数字转换为oracle dump 格式中的数字
			StringBuilder chatSb = new StringBuilder();
			if (integerPart != null) {
				int integerPartLen = integerPart.length();
				for (int i = 0; i < integerPartLen - endZeroNum; i++) {
					chatSb.append(integerPart.charAt(i));
					// 两位数字取16进制
					if (i % 2 > 0 || i == integerPartLen - 1) {
						// 10进制转为16进制
						if (Integer.valueOf(chatSb.toString()) < 15) {
							sb.append(0);
						}
						sb.append(Integer.toHexString(Integer.valueOf(chatSb.toString()) + 1));
						chatSb.setLength(0);
					}
				}
			}
			if (decimalPart != null) {
				chatSb.setLength(0);
				int decimalPartLen = decimalPart.length();
				for (int i = 0; i < decimalPartLen; i++) {
					chatSb.append(decimalPart.charAt(i));
					// 两位数字取16进制
					if (i % 2 > 0 || i == decimalPartLen - 1) {
						// 10进制转为16进制
						if (Integer.valueOf(chatSb.toString()) < 15) {
							sb.append(0);
						}
						sb.append(Integer.toHexString(Integer.valueOf(chatSb.toString()) + 1));
						chatSb.setLength(0);
					}
				}
			}
			return DatatypeConverter.parseHexBinary(sb.toString());

		} else if (number.doubleValue() < 0) {
			// 负数变整数
			numberStr = number.multiply(BigDecimal.valueOf(-1L)).toString();
			System.out.println(numberStr + " ，负数");
			// 1、计算符号位；193 16机制C1
			Integer symbols = 0;
			if (number.intValue() == 0) {
				// 小于1
				symbols = 62 + (numberStr.split("\\.")[1].length() - 1) / 2;
			} else {
				// 大于1
				symbols = 62 - (String.valueOf(number.longValue()).length() - 1) / 2;
			}
			StringBuilder sb = new StringBuilder();
			sb.append(Integer.toHexString(symbols));

			// 2.把数字切分为小数的整数部分和小数部分。长度补位偶数
			String integerPart = null;
			String decimalPart = null;
			if (numberStr.indexOf(".") > -1) {
				// 有小数部分
				String[] numberStrs = numberStr.split("\\.");
				if (number.intValue() > 0) {
					// 整数.小数
					integerPart = numberStrs[0].length() % 2 == 0 ? numberStrs[0] : "0" + numberStrs[0];
					// decimalPart=numberStrs[1].length()%2==0?numberStrs[1]:numberStrs[1]+"0";
				} else {
					// .小数
					// decimalPart=numberStrs[1].length()%2==0?numberStrs[1]:numberStrs[1]+"0";
				}
				decimalPart = numberStrs[1].length() % 2 == 0 ? numberStrs[1] : numberStrs[1] + "0";
			} else {
				// 无小数部分
				integerPart = numberStr.length() % 2 == 0 ? numberStr : "0" + numberStr;
			}
			// 3、 数字转换为oracle dump 格式中的数字
			StringBuilder chatSb = new StringBuilder();
			if (integerPart != null) {
				int integerPartLen = integerPart.length();
				for (int i = 0; i < integerPartLen; i++) {
					chatSb.append(integerPart.charAt(i));
					// 两位数字取16进制
					if (i % 2 > 0 || i == integerPartLen - 1) {
						// 10进制转为16进制
						int tempNum = 101 - Integer.valueOf(chatSb.toString());
						if (tempNum < 16) {
							sb.append(0);
						}
						sb.append(Integer.toHexString(tempNum));
						chatSb.setLength(0);
					}
				}
			}
			if (decimalPart != null) {
				chatSb.setLength(0);
				int decimalPartLen = decimalPart.length();
				for (int i = 0; i < decimalPartLen; i++) {
					chatSb.append(decimalPart.charAt(i));
					// 两位数字取16进制
					if (i % 2 > 0 || i == decimalPartLen - 1) {
						// 10进制转为16进制
						int tempNum = 101 - Integer.valueOf(chatSb.toString());
						if (tempNum < 16) {
							sb.append(0);
						}
						sb.append(Integer.toHexString(tempNum));
						chatSb.setLength(0);
					}
				}
			}
			sb.append("66");
			return DatatypeConverter.parseHexBinary(sb.toString());
		} else {
			// 零
			return DatatypeConverter.parseHexBinary("0x80");
		}
	}

	/**
	 * 获取数字末尾的0的个数
	 *
	 * Title: getIndex
	 *
	 * Description:
	 * 
	 * @return
	 *
	 */
	private static int getEndZeroNum(String numStr) {
		int endZeroNum = 0;
		for (int i = numStr.length() - 1; i >= 0; i--) {
			if (numStr.charAt(i) == '0') {
				endZeroNum++;
			} else {
				break;
			}
		}
		return endZeroNum / 2 + 1;
	}
	/**
	 * 处理日期
	 * 
	 * @param bytes
	 * @return
	 */
	public String parseBytesDate(byte[] bytes) {
		StringBuffer sb = new StringBuffer();
		sb.append(byteToInt(bytes[0]) - 100).append(byteToInt(bytes[1]) - 100).append("-")
				.append(String.format("%02d", bytes[2])).append("-").append(String.format("%02d", byteToInt(bytes[3])))
				.append(" ").append(String.format("%02d", byteToInt(bytes[4]) - 1)).append(":")
				.append(String.format("%02d", byteToInt(bytes[5]) - 1)).append(":")
				.append(String.format("%02d", byteToInt(bytes[6]) - 1));
		return sb.toString();
	};

	/**
	 * 处理时间戳 TIMESTAMP(6)、TIMESTAMP(6) WITH LOCAL TIME ZONE、TIMESTAMP(6) WITH TIME
	 * ZONE 时间戳，有可能是7位、11位、12位
	 * 
	 * @param bytes
	 * @return
	 */
	protected String parseBytesTimestamp(byte[] bytes) {
		StringBuffer sb = new StringBuffer();
		// 前6位
		sb.append(byteToInt(bytes[0]) - 100).append(byteToInt(bytes[1]) - 100).append("-")
				.append(String.format("%02d", bytes[2])).append("-").append(String.format("%02d", byteToInt(bytes[3])))
				.append(" ").append(String.format("%02d", byteToInt(bytes[4]) - 1)).append(":")
				.append(String.format("%02d", byteToInt(bytes[5]) - 1)).append(":")
				.append(String.format("%02d", byteToInt(bytes[6]) - 1));
		;
		if (bytes.length == 7) {
			sb.append(".").append(String.format("%09d", 0));
		} else if (bytes.length == 11) {
			sb.append(".")
					.append(String.format("%09d", Integer.parseInt(Hex.encodeHexString(bytes).substring(14), 16)));

		} else if (bytes.length == 12) {
			// 待验证
			sb.append(".")
					.append(String.format("%09d", Integer.parseInt(Hex.encodeHexString(bytes).substring(14), 17)));
		}

		return sb.toString();
	};

	private int byteToInt(byte b) {

		return b & 0xff;
	}

	/**
	 * 根据create sql 语句，获取到字段类型
	 * 
	 * @param createSql
	 * @return 返回类型 <key:字段：value=字段类型
	 */
	public Map<String, String> getTableColumnNameAndType(String createSql) {
		createSql = createSql.substring(createSql.indexOf("(") + 1,
				createSql.indexOf(")  PCTFREE") == -1 ? createSql.indexOf(") TABLESPACE")
						: createSql.indexOf(")  PCTFREE"))
				.trim();
		createSql = createSql.replace("\"", "");
		String[] captureCreateSqls = createSql.split(",");
		Map<String, String> map = new LinkedHashMap<String, String>();
		String priorColName = null;
		String[] nameTypes = null;
		for (String captureCreateSql : captureCreateSqls) {
			captureCreateSql = captureCreateSql.trim();
			if (captureCreateSql.indexOf(")") > 0 && captureCreateSql.indexOf("(") == -1) {
				map.put(priorColName, map.get(priorColName) + " , " + captureCreateSql.trim());
			} else {
				nameTypes = captureCreateSql.split(" ");
				map.put(nameTypes[0].trim(), nameTypes[1].trim());
				priorColName = nameTypes[0].trim();
			}
		}

		return map;
	}

	public String getTableName(String createSql) {
		createSql = createSql.substring("CREATE TABLE".length(), createSql.indexOf("("));
		createSql = createSql.replace("\"", "").trim();

		return createSql;
	}

	/**
	 * 根据create sql 语句，获取到字段
	 * 
	 * @param createSql
	 * @return 返回类型 字段
	 */
	public List<OracleFieldType> getColumTypes(String createSql) {
		Map<String, String> map = getTableColumnNameAndType(createSql);
		List<OracleFieldType> columTypeList = new ArrayList<OracleFieldType>();
		for (String columType : map.values()) {
			columTypeList.add(
					columType.indexOf("(") > 0 ? OracleFieldType.valueOf(columType.substring(0, columType.indexOf("(")))
							: OracleFieldType.valueOf(columType));
		}
		return columTypeList;
	}

	/**
	 * 通过建表语句，获取列名
	 *
	 * Title: getColumNames
	 *
	 * Description:
	 * 
	 * @param createSql
	 * @return
	 *
	 */
	public List<String> getColumNames(String createSql) {
		Map<String, String> map = getTableColumnNameAndType(createSql);
		List<String> columNameList = new ArrayList<String>();
		for (String columName : map.keySet()) {
			columNameList.add(columName);
		}
		return columNameList;
	}

	public String getTableOwner(String createSql) {
		int tableSpaceIndex = createSql.indexOf("TABLESPACE");
		if (tableSpaceIndex == -1) {
			return null;
		} else {
			String tableOwner = createSql.substring(tableSpaceIndex + "TABLESPACE".length()).trim();
			tableOwner = tableOwner.split("\\s+")[0];
			tableOwner = tableOwner.replace("\"", "").trim();
			return tableOwner;
		}

	}
	// byte数组长度为4, bytes[3]为高8位
	public  int bytesToInt(byte[] bytes){
		return Integer.parseInt(Hex.encodeHexString(bytes), 16);
	}
}
