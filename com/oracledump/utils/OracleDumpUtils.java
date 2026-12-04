package com.oracledump.utils;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import javax.xml.bind.DatatypeConverter;

import org.apache.commons.codec.binary.Hex;
import org.apache.log4j.Logger;

import com.oracledump.bean.OracleDumpBean;
import com.oracledump.bean.OracleFieldType;

public class OracleDumpUtils  extends OracleDumpCommonUtils{

	private static Logger logger = Logger.getLogger(OracleDumpUtils.class);
	// CREATE TABLE 16进制
	private static final String HEXCREATETABLESTR = "435245415445205441424c45";
	// 获取建表语句分隔符
	private static final int LFINT = 10;
	//数据帧开始标识码 SFD
	private static final String SFD = String.valueOf(HEXNULL)+String.valueOf(HEXNULL)
	+String.valueOf(HEXNULL)+String.valueOf(HEXNULL)+String.valueOf(HEXNULL);
	public static void main(String args[]) throws Exception {

		String path = "D:\\usr\\dump\\INFO1.dmp";
		
		path = "D:\\usr\\dump\\F_PLO_CUSTOMER_INFO.dmp";
		path = "D:\\usr\\dump\\bjbank.dmp";
		//path = "D:\\usr\\dump\\bjbank-20200410.dmp";
		//path = "D:\\usr\\dump\\test_wm_3.dmp";
		OracleDumpUtils  dumpUtils = new  OracleDumpUtils(); 
		RandomAccessFile raf = new RandomAccessFile(path, "r");
		long start=System.currentTimeMillis();
		//Map<String, OracleDumpBean> map =dumpUtils.getCreateTableSqlAndDataStartIndex(raf); 
		Map<String, OracleDumpBean> map =dumpUtils.geTableInfoAndDataStartIndex(new File (path));
		System.out.print("解析耗时：：：："+(System.currentTimeMillis()-start)/1000.0);
		System.out.println();
		List<String> columNameList=null;
		List<OracleFieldType> fieldTypeList=null;
		String charsetName="GBK";
		 String tableName=null;
		 long dataStartIndex=0L;
		// long frontLength=1;
		 int i=0;
		for(Map.Entry<String, OracleDumpBean> entry:map.entrySet()) {
			
			entry.getKey();
			OracleDumpBean bean=entry.getValue();
			 columNameList=bean.getColumNames();
			fieldTypeList=bean.getFiledTypeList();
			tableName=bean.getTableName();
			 dataStartIndex=bean.getStartDataIndex();
			 System.out.println(tableName+"=="+dataStartIndex);
		dumpUtils.readRangeTableDatas(raf, columNameList, fieldTypeList, charsetName, tableName, dataStartIndex, 2);
		System.out.println(i+++"###############################################");	
		}
	
		raf.close();
			
		System.out.println("*****************************");
		}

	/***
	 * 通过SQL 获取到CLOB 类型的字段的位置
	 *
	 * Title: getCLOBColumnAndIndex
	 *
	 * Description:
	 * 
	 * @param createSql
	 * @return key :字段位置：value:字段名称
	 *
	 */
	private Map<Integer, String> getCLOBColumnAndIndex(String createSql) {
		Map<Integer, String> clobColmnMap = new LinkedHashMap<Integer, String>();
		Map<String, String> allColmnMap = getTableColumnNameAndType(createSql);
		int index = 0;
		for (Map.Entry<String, String> entry : allColmnMap.entrySet()) {

			if (OracleFieldType.CLOB.name().equals(entry.getValue())) {
				clobColmnMap.put(index, entry.getKey());
			}
			index++;
		}
		return clobColmnMap;
	}

	
	/**
	 * 获取建表语句，数据开始的index；支持CLOB
	 * 
	 * @param raf
	 * @param pos
	 * @return 返回map key:data 开始下标 ，value: 建表语句
	 * @throws IOException
	 */
	public Map<String, OracleDumpBean> getCreateTableSqlAndDataStartIndex2(RandomAccessFile raf) throws IOException {
		int intch = -1;
		long pos = 0;
		// dump 文件大小
		long size = raf.length();
		Map<String, OracleDumpBean> map = new LinkedHashMap<String, OracleDumpBean>();
		// 拼接sql
		StringBuilder sqlSb = new StringBuilder();
		sqlSb.append(HEXCREATETABLESTR);
		int ii = 0;
		// 建表语句开始下标标识
		boolean bStartCreateTableIndex = false;
		// 数据开始下标标识
		boolean bStartDataIndex = false;
		// 前一个数值
		int priorIntch = -1;
		//
		Queue<Integer> queue = new LinkedList<Integer>();

		while (true) {
			pos++;
			intch = raf.read();
		//	String xx = Integer.toHexString(intch);
			// 建表语句开始标识
			if (bStartCreateTableIndex) {
				if (intch == LF) {
					bStartCreateTableIndex = false;
					bStartDataIndex = true;
				} else {
					// sb.append(String.format("%02d", Integer.toHexString(intch)));
					sqlSb.append(Integer.toHexString(intch).length() == 1 ? "0" + Integer.toHexString(intch)
							: Integer.toHexString(intch));
				}
			}
			// 数据开始标识
			if (bStartDataIndex) {
				// 00 00 00 00 00”，五个“00”这样结构的位置处，在其之后便是真实的数据字段位置
				if (queue.size() == 4) {
					// 数据
					bStartDataIndex = false;
					// 制空
					priorIntch = -1;
					queue.clear();
					String createTableSql = new String(DatatypeConverter.parseHexBinary(sqlSb.toString()));
					logger.info("建表语句-->" + createTableSql);
					OracleDumpBean OracleDumpBean = new OracleDumpBean();
					OracleDumpBean.setCreateTableSql(createTableSql);
					OracleDumpBean.setStartDataIndex(pos - 1);
					OracleDumpBean.setTableOwner(getTableOwner(createTableSql));
					OracleDumpBean.setColumNames(getColumNames(createTableSql));
					OracleDumpBean.setFiledTypeList(getColumTypes(createTableSql));
					OracleDumpBean.setTableNameAndTypeMap(getTableColumnNameAndType(createTableSql));
					String tableName = getTableName(createTableSql);
					// map.put(pos-1, createSql);
					map.put(tableName, OracleDumpBean);

					// ---------------------------
//					// 处理数据
					// -----------------------
					sqlSb.setLength(0);
					sqlSb.append(HEXCREATETABLESTR);
					// logger.info("~~~~~~~~~~data~~~~~~~~~~~~~~~~" + pos);
					logger.info("开始解析dmp 文件》》》》》》" + ii++);
					// }

				} else if (intch == priorIntch && priorIntch == 0) {
					// logger.info("queue--queue》》》》》》"+ queue.size());
					queue.offer(priorIntch);
				} else {
					// queue.poll();
					queue.clear();
				}
				priorIntch = intch;
			}
			// 16机制 0a
			if (LFINT == intch && !bStartCreateTableIndex && !bStartDataIndex) {
				byte[] bytes = new byte[12];
				raf.read(bytes);
				// raf.seek(pos-10);
				if (HEXCREATETABLESTR.equals(Hex.encodeHexString(bytes))) {
					logger.info(ii++ + "获取到建表语句*************>" + pos);
					bStartCreateTableIndex = true;

				}
				pos = pos + 12;
			} else if (intch == -1) {
				break;
			}
			// 进度查看
			if (pos % 1000000 == 0) {
				logger.info("解析字节数：[" + pos + "],解析进度："
						+ new BigDecimal((float) pos / size * 100).setScale(3, BigDecimal.ROUND_HALF_UP).doubleValue()
						+ "%");
			}

		}
		logger.info("解析字节数：[" + pos + "],解析进度：100%");
		return map;
	}
	/**
	 * 获取建表语句，数据开始的index； 
	 * 优化后的，还可以再优化，过渡版本
	 * 
	 * @param raf
	 * @param pos
	 * @return 返回map key:data 开始下标 ，value: 建表语句
	 * @throws IOException
	 */
	 @Override
	public Map<String, OracleDumpBean> geTableInfoAndDataStartIndex(File file) throws IOException {
		//读取到的byte
		int intch = -1;
		//读取字节计数器
		long pos = 0L;
		//前一行读取字节计数器  
		long priorpos =0L;
		//暂存一行数据
		StringBuilder sb = new StringBuilder(10240);
		// dump 文件大小
		long size = file.length();
		BufferedInputStream buffered=null;
		Map<String, OracleDumpBean> map = new LinkedHashMap<String, OracleDumpBean>();
		// 数据开始下标标识
		boolean bStartDataIndex = false;
		// 前一个数值
		int priorIntch = -1;
		//用于记录数据开始的字节 数据开始的位置\000\000\000\000\000
		Queue<Integer> queue = new LinkedList<Integer>();
		try {
		buffered = new BufferedInputStream(new FileInputStream(file),2*1024);
		String createTableSql =null;
		while ((intch =buffered. read()) != -1) {
			pos++;
     	   if (intch == LF) {
     		   //建表语句
     			if(sb.indexOf("CREATE TABLE")>-1) {
             	createTableSql=sb.toString();
             	bStartDataIndex=true;
             	}else if(bStartDataIndex&&sb.indexOf(SFD)>-1) {
             		//数据开始的行号，数据开始的位置\000\000\000\000\000
             		for(int i=0;i<sb.length();i++) {
             			if (queue.size() == 4) {
             				//+1 是因为下一个字符为数据的开始位置
                     		OracleDumpBean OracleDumpBean = new OracleDumpBean();
        					OracleDumpBean.setCreateTableSql(createTableSql);
        					OracleDumpBean.setStartDataIndex(priorpos+i+1);
        					OracleDumpBean.setTableOwner(getTableOwner(createTableSql));
        					OracleDumpBean.setColumNames(getColumNames(createTableSql));
        					OracleDumpBean.setFiledTypeList(getColumTypes(createTableSql));
        					OracleDumpBean.setTableNameAndTypeMap(getTableColumnNameAndType(createTableSql));
        					String tableName = getTableName(createTableSql);
        					OracleDumpBean.setTableName(tableName);
        					map.put(tableName, OracleDumpBean);
        					//队列清空，方便再次标记
                     		queue.clear();
                     		break;
             			}else if(sb.charAt(i)==HEXNULL) {
             				priorIntch=sb.charAt(i);
             				queue.offer(priorIntch);
         				} else {
         					queue.clear();
         				}
             			priorIntch = sb.charAt(i);
             		}
             		bStartDataIndex=false;
             	}	
     			//清空数据
     		   sb.setLength(0);
     		   //记录前一行数据
     		  priorpos=pos;
     		  //不往sb中记录行分隔符
     		   continue;
				}
     	   sb.append((char) intch);
			// 进度查看
			if (pos % 500000000 == 0) {
//				DecimalFormat df = new DecimalFormat("0.00");//格式化小数  
//				String num = df.format((float)a/b);//返回的是String类型
				logger.info("解析字节数：[" + pos + "],解析进度："
						+ new BigDecimal((float) pos / size * 100).setScale(3, BigDecimal.ROUND_HALF_UP).doubleValue()
						+ "%");
			}	  

		}
		//清空数据
		sb.setLength(0);
		}finally {
			if(buffered!=null)
				buffered.close();
		}
		logger.info("解析字节数：[" + pos + "],解析进度：100%");
		return map;
	}
	/**
	 * 获取建表语句，数据开始的index；
	 * 优化前、效率低,
	 * 通过代码可以理解dump 的数据结构
	 * 
	 * @param raf
	 * @param pos
	 * @return 返回map key:data 开始下标 ，value: 建表语句
	 * @throws IOException
	 */
	public Map<String, OracleDumpBean> getCreateTableSqlAndDataStartIndexDeprecated(RandomAccessFile raf) throws IOException {
		int intch = -1;
		long pos = 0;
		// dump 文件大小
		long size = raf.length();
		Map<String, OracleDumpBean> map = new LinkedHashMap<String, OracleDumpBean>();
		// 拼接sql
		StringBuilder sqlSb = new StringBuilder();
		sqlSb.append(HEXCREATETABLESTR);
		int ii = 0;
		// 建表语句开始下标标识
		boolean bStartCreateTableIndex = false;
		// 数据开始下标标识
		boolean bStartDataIndex = false;
		// 前一个数值
		int priorIntch = -1;
		//
		Queue<Integer> queue = new LinkedList<Integer>();

		while (true) {
			pos++;
			intch = raf.read();
			//String xx = Integer.toHexString(intch);
			// 建表语句开始标识
			if (bStartCreateTableIndex) {
				if (intch == LF) {
					bStartCreateTableIndex = false;
					bStartDataIndex = true;
				} else {
					// sb.append(String.format("%02d", Integer.toHexString(intch)));
					sqlSb.append(Integer.toHexString(intch).length() == 1 ? "0" + Integer.toHexString(intch)
							: Integer.toHexString(intch));
				}
			}
			// 数据开始标识
			if (bStartDataIndex) {
				// 00 00 00 00 00”，五个“00”这样结构的位置处，在其之后便是真实的数据字段位置
				if (queue.size() == 4) {
					// create index
					// if() {
					// create index
					// }else {
					// 数据
					bStartDataIndex = false;
					// 制空
					priorIntch = -1;
					queue.clear();
					String createTableSql = new String(DatatypeConverter.parseHexBinary(sqlSb.toString()));
					logger.info("建表语句-->" + createTableSql);
					OracleDumpBean OracleDumpBean = new OracleDumpBean();
					OracleDumpBean.setCreateTableSql(createTableSql);
					OracleDumpBean.setStartDataIndex(pos - 1);
					OracleDumpBean.setTableOwner(getTableOwner(createTableSql));
					OracleDumpBean.setColumNames(getColumNames(createTableSql));
					OracleDumpBean.setFiledTypeList(getColumTypes(createTableSql));
					OracleDumpBean.setTableNameAndTypeMap(getTableColumnNameAndType(createTableSql));
					String tableName = getTableName(createTableSql);
					OracleDumpBean.setTableName(tableName);
					// map.put(pos-1, createSql);
					map.put(tableName, OracleDumpBean);

//					// 处理数据

					sqlSb.setLength(0);
					sqlSb.append(HEXCREATETABLESTR);
					// logger.info("~~~~~~~~~~data~~~~~~~~~~~~~~~~" + pos);
					logger.info("开始解析dmp 文件》》》》》》" + ii++);
					// }

				} else if (intch == priorIntch && priorIntch == 0) {
					// logger.info("queue--queue》》》》》》"+ queue.size());
					queue.offer(priorIntch);
				} else {
					// queue.poll();
					queue.clear();
				}
				priorIntch = intch;
			}
			// 16机制 0a
			if (LFINT == intch && !bStartCreateTableIndex && !bStartDataIndex) {
				byte[] bytes = new byte[12];
				raf.read(bytes);
				// raf.seek(pos-10);
				if (HEXCREATETABLESTR.equals(Hex.encodeHexString(bytes))) {
					logger.info(ii++ + "获取到建表语句*************>" + pos);
					bStartCreateTableIndex = true;

				}
				pos = pos + 12;
			} else if (intch == -1) {
				break;
			}
			// 进度查看
			if (pos % 5000000 == 0) {
//				DecimalFormat df = new DecimalFormat("0.00");//格式化小数  
//				String num = df.format((float)a/b);//返回的是String类型
				logger.info("解析字节数：[" + pos + "],解析进度："
						+ new BigDecimal((float) pos / size * 100).setScale(3, BigDecimal.ROUND_HALF_UP).doubleValue()
						+ "%");
			}

		}
		logger.info("解析字节数：[" + pos + "],解析进度：100%");
		return map;
	}

	/***
	 * 处理数据、支持CLOB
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
	public List<Map<String, String>> readRangeTableDatas2(RandomAccessFile raf, List<String> columNameList,
			Map<Integer, String> clobColumnMap, List<OracleFieldType> fieldTypeList, String charsetName,
			String tableName, long dataStartIndex, long frontLength) {
		// String charsetName = "GBK";
		StringBuilder sb = new StringBuilder(1024);
		//
		long line = 0;
		// 字段下标
		int filedIndex = 0;
		//int index = 0;
		int filedNum = fieldTypeList.size();
		List<Map<String, String>> list = new ArrayList<Map<String, String>>((int) frontLength);
		Map<String, String> map = new LinkedHashMap<String, String>();

		boolean bFrontClob = clobColumnMap.isEmpty();
		boolean bRearClob = clobColumnMap.isEmpty();
		int clobNum = clobColumnMap.size();
		int clobCount = 0;
		try {
			// -----------CLOB----------------
			if (!clobColumnMap.isEmpty()) {
				while (true && line < frontLength) {
					// 处理 前clob
					if (!bFrontClob && clobCount < clobNum) {
						Integer dataLen = readDataLenBytes(raf, dataStartIndex, new byte[2]);
						// 4 :00 00 00 00
						dataStartIndex += 2 + dataLen + 4;

						clobCount++;
						continue;
					} else if (!bFrontClob && clobCount == clobNum) {
						dataStartIndex += 1;
						bFrontClob = true;
						clobCount = 0;
						continue;
					}

					// ---end
					// ---- 数据处理
					Integer dataLen = readDataLenBytes(raf, dataStartIndex, new byte[2]);

					// 一行数据
					if (dataLen == -1) {
						//logger.info(++line + "-行 <" + tableName + ">数据："
						//		+ (sb.length() == 0 ? "空行。。。。。" : sb.substring(0, sb.length() - 1)));
						dataStartIndex += 2;
						sb.setLength(0);
						filedIndex = 0;
						list.add(map);
						map = new LinkedHashMap<String, String>();
						continue;
					} else if (dataLen == -2) {
						// 数据取完
						//logger.info(++line + "-行数据：<" + tableName + ">数据取完-->"
						//		+ (sb.length() == 0 ? "没有数据，空表》》》》》》" : sb.substring(0, sb.length() - 1)));
						//logger.info("----------------数据取完：");
						filedIndex = 0;
						list.add(map);
						map = new LinkedHashMap<String, String>();
						break;
					} else if (dataLen == -3) {
						// NULL
						sb.append("NULL" + SEPARATOR);
						filedIndex++;
						map.put(columNameList.get(filedIndex - 1), null);
						dataStartIndex += 2;
						// logger.info("----------------null："+columNameList.get(filedIndex -1));
						continue;
					} else {
						dataStartIndex += 2;
						if (filedIndex < filedNum) {
							// 一列
							// dataStartIndex += 2;
							String dataValue = readDataValueBytes(raf, dataStartIndex, new byte[dataLen], charsetName,
									fieldTypeList.get(filedIndex));
							// logger.info("列："+columNameList.size()+"-->"+filedIndex+"<-第"+line+"，列名："+columNameList.get(filedIndex)
							// +"<-dataLen="+dataLen+"|||||dataValue---->"+dataValue);

							// 字段下标递增
							filedIndex++;
							// dump文件下标增加数据长度
							dataStartIndex += dataLen;
							sb.append(dataValue + SEPARATOR);
							map.put(columNameList.get(filedIndex - 1), dataValue);
						} else if (filedIndex == filedNum) {
							// 处理 后 CLOB 类型

							if (!bRearClob && clobCount < clobNum) {
								// Integer dataLen = readDataLenBytes(raf, dataStartIndex, new byte[2]);
								// 4 :00 00 00 00
								if (clobCount == 0) {
									dataLen = readDataLenBytes(raf, dataStartIndex, new byte[dataLen]);
									dataStartIndex += 2;
								}

								String dataValue = readCLOBDataValueBytes(raf, dataStartIndex, new byte[dataLen],
										charsetName);
								sb.append(dataValue + SEPARATOR);
								map.put(columNameList.get(clobCount), dataValue);
								// logger.info("CLOB-行数据：" +dataValue );
								dataStartIndex += dataLen;
								clobCount++;
								// continue;
								if (clobCount == clobNum) {
									// 一行 数据
								//	logger.info(++line + "-行<CLOB" + tableName + ">数据："
								//			+ (sb.length() == 0 ? "空行。。。。。" : sb.substring(0, sb.length() - 1)));
									// dataStartIndex += 2;
									sb.setLength(0);
									filedIndex = 0;
									list.add(map);
									map = new LinkedHashMap<String, String>();
									// 制状态
									clobCount = 0;
									// bRearClob=true;
								}

							}

							// break;
						}
						// end
					}
				}

			} else {
				while (true && line < frontLength) {
					Integer dataLen = readDataLenBytes(raf, dataStartIndex, new byte[2]);
					// index++;
					// 一行数据
					if (dataLen == -1) {
						//logger.info(
						//		++line + "-行数据：" + (sb.length() == 0 ? "空行。。。。。" : sb.substring(0, sb.length() - 1)));
						dataStartIndex += 2;
						sb.setLength(0);
						filedIndex = 0;
						list.add(map);
						map = new LinkedHashMap<String, String>();
						continue;
					} else if (dataLen == -2) {
						// 数据取完
						// logger.info(++line + "-行数据：数据取完-->"
						// + (sb.length() == 0 ? "没有数据，空表》》》》》》" : sb.substring(0, sb.length() - 1)));
						// logger.info("----------------数据取完：");
						filedIndex = 0;
						list.add(map);
						map = new LinkedHashMap<String, String>();
						break;
					} else if (dataLen == -3) {
						// NULL
						sb.append("NULL" + SEPARATOR);
						filedIndex++;
						map.put(columNameList.get(filedIndex - 1), null);
						dataStartIndex += 2;
						// logger.info("----------------null："+columNameList.get(filedIndex -1));
						continue;
					} else {
						// 一列

//					 logger.info("列："+columNameList.size()+"-->"+filedIndex+"<-第"+line+"，列名："+columNameList.get(filedIndex) +"<-dataLen="+dataLen);
						dataStartIndex += 2;
						String dataValue = readDataValueBytes(raf, dataStartIndex, new byte[dataLen], charsetName,
								fieldTypeList.get(filedIndex++));
						dataStartIndex += dataLen;
						sb.append(dataValue + SEPARATOR);
						map.put(columNameList.get(filedIndex - 1), dataValue);
					}
				}
			}

			// -----------------------------

		} catch (Exception e) {
			logger.error(tableName + "，读取dump文件反生异常：" + e);
			e.printStackTrace();
		}
		// raf.close();
		return list;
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
	public List<Map<String, String>> readRangeTableDatas(RandomAccessFile raf, List<String> columNameList,
			List<OracleFieldType> fieldTypeList, String charsetName, String tableName, long dataStartIndex,
			long frontLength) {
		// String charsetName = "GBK";
		StringBuilder sb = new StringBuilder(1024);
		//
		long line = 0;
		// 字段下标
		int filedIndex = 0;
		//int index = 0;
		List<Map<String, String>> list = new ArrayList<Map<String, String>>((int) frontLength);
		Map<String, String> map = new LinkedHashMap<String, String>();
		try {
			while (true && line < frontLength) {
				Integer dataLen = readDataLenBytes(raf, dataStartIndex, new byte[2]);
				// index++;
				// 一行数据
				if (dataLen == -1) {
				//	logger.info(line + "-行数据：" + (sb.length() == 0 ? "空行。。。。。" : sb.substring(0, sb.length() - 1)));
					dataStartIndex += 2;
					sb.setLength(0);
					filedIndex = 0;
					list.add(map);
					map = new LinkedHashMap<String, String>();
					line++;
					continue;
				} else if (dataLen == -2) {
					// 数据取完
					++line;
					// logger.info(++line + "-行数据：数据取完-->"
					// + (sb.length() == 0 ? "没有数据，空表》》》》》》" : sb.substring(0, sb.length() - 1)));
					// logger.info("----------------数据取完：");
					filedIndex = 0;
					list.add(map);
					map = new LinkedHashMap<String, String>();
					break;
				} else if (dataLen == -3) {
					// NULL
					sb.append("NULL" + SEPARATOR);
					filedIndex++;
					map.put(columNameList.get(filedIndex - 1), null);
					dataStartIndex += 2;
					// logger.info("----------------null："+columNameList.get(filedIndex -1));
					continue;
				} else {
					// 一列
				//	logger.info("<---列："+columNameList.size()+"-->"+filedIndex+"<-第"+line+"，列名："+columNameList.get(filedIndex) +"<-dataLen="+dataLen);
					dataStartIndex += 2;
					String dataValue = readDataValueBytes(raf, dataStartIndex, new byte[dataLen], charsetName,
							fieldTypeList.get(filedIndex++));
					//logger.info(columNameList.get(filedIndex-1)+"-->："+dataValue);

					dataStartIndex += dataLen;
					sb.append(dataValue + SEPARATOR);
					map.put(columNameList.get(filedIndex - 1), dataValue);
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
	public String readCLOBDataValueBytes(RandomAccessFile raf, long pos, byte[] bytes, String charsetName)
			throws IOException {
		raf.seek(pos);
		raf.read(bytes);
		String hexString = Hex.encodeHexString(bytes);
		//logger.info("CLOB--hexString-->" + hexString);
		hexString = hexString.replace("00", "");
		//logger.info("CLOB---- replace  ---hexString-->" + hexString);
		String data = new String(DatatypeConverter.parseHexBinary(hexString), charsetName);
		return data;
	};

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
	public String readDataValueBytes(RandomAccessFile raf, long pos, byte[] bytes, String charsetName,
			OracleFieldType fieldType) throws IOException {
		raf.seek(pos);
		raf.read(bytes);
		String hexString = Hex.encodeHexString(bytes);
//		logger.info(fieldType+"<--数据长度--》hexString-->"+hexString);
		String data = null;
		switch (fieldType) {
		case VARCHAR2:
			//data = new String(DatatypeConverter.parseHexBinary(hexString), charsetName);
			data = new String(bytes, charsetName);
			break;
		case CHAR:
			//data = new String(DatatypeConverter.parseHexBinary(hexString), charsetName);
			data = new String(bytes, charsetName);
			break;
		case NCHAR:
			//data = new String(DatatypeConverter.parseHexBinary(hexString), charsetName);
			data = new String(bytes, charsetName);
			break;
		case DATE:
			data = parseBytesDate(bytes);
			break;
		case TIMESTAMP:
			data = parseBytesTimestamp(bytes);
			break;
		case NUMBER:
			data = parseBytesNumber(bytes);
			break;
		case FLOAT:
			data = parseBytesNumber(bytes);
			break;
		default:
			logger.error("<--不支持的数据类型-->" + fieldType);
			break;
		}
		// logger.info(hexString+"<--16进制数据::gbk数据-->"+data);
		// logger.info(fieldType+"<--hexString-->"+hexString+"--->"+data);
//		logger.info(fieldType+"<--hexString-->"+hexString+"--->");
		return data;
	};

	

	/**
	 * 处理时间戳 TIMESTAMP(6)、TIMESTAMP(6) WITH LOCAL TIME ZONE、TIMESTAMP(6) WITH TIME
	 * ZONE
	 * 
	 * @param bytes
	 * @return
	 */
//	private String readBytesTimestamp(byte[] bytes) {
//		StringBuffer sb = new StringBuffer();
//		if (bytes.length == 6) {
//			sb.append(byteToInt(bytes[0]) - 100).append(byteToInt(bytes[1]) - 100).append("-")
//					.append(String.format("%02d", bytes[2])).append("-")
//					.append(String.format("%02d", byteToInt(bytes[3]))).append(" ")
//					.append(String.format("%02d", byteToInt(bytes[4]) - 1)).append(":")
//					.append(String.format("%02d", byteToInt(bytes[5]) - 1)).append(":")
//					.append(String.format("%02d", byteToInt(bytes[6]) - 1));
//		} else {
//			sb.append(".")
//					.append(String.format("%09d", Integer.parseInt(Hex.encodeHexString(bytes).substring(14), 16)));
//		}
//		return sb.toString();
//	};
//
//	private int byteToInt(byte b) {
//
//		return b & 0xff;
//	}
//
//	private String readBytesNumber(byte[] bytes) {
//
//		StringBuffer sb = new StringBuffer();
//		if (bytes[0] < 0) {
//			// double divisor = Math.pow(100, ((byte) 63 + bytes[0]) - ( bytes.length-2)/2);
//			for (int i = 1; i < bytes.length; i++) {
//				// sb.append(bytes[i] - 1);
//				sb.append(String.format("%02d", (bytes[i] - (byte) 1)));
//			}
//			// 正数
//			// double divisor = (bytes[0] == (byte) -61 ? 1 : Math.pow(100, ((byte) -63 -
//			// bytes[0]) * 1));
//			double divisor = Math.pow(100, ((byte) 63 + bytes[0]) - (sb.length() - 1) / 2);
//			// logger.info("bytes[0]="+bytes[0]+"<---divisor="+divisor+"Hex-正数->" +
//			// Hex.encodeHexString(bytes) + "|||==" + sb.toString());
//			if (sb.length() > 0) {
//				BigDecimal value = BigDecimal.valueOf(Long.valueOf(sb.toString()))
//						.multiply(BigDecimal.valueOf(divisor));
//
//				return value.stripTrailingZeros().toPlainString();
//			} else {
//				return "0";
//			}
//
//		} else {
//			// 负数
//			for (int i = 1; i < bytes.length - 1; i++) {
//				sb.append(String.format("%02d", ((byte) 101 - bytes[i])));
//				// sb.append( (byte)101 - bytes[i]);
//			}
//			double divisor = -Math.pow(100, ((byte) 62 - bytes[0]) - (sb.length() - 1) / 2);
//			//logger.info("bytes[0]="+bytes[0]+"<---divisor="+divisor+"Hex-负数->" +
//		//	 Hex.encodeHexString(bytes) + "|||==" + sb.toString());
//			BigDecimal value = BigDecimal.valueOf(Long.valueOf(sb.toString())).multiply(BigDecimal.valueOf(divisor));
//			return value.stripTrailingZeros().toPlainString();
//		}
//
//	};

	/***
	 * 字段长度解析 -2 ：所有数据读取完成 -1 ：一行数据读取完成 -3 feff NULL
	 * 
	 * @param raf
	 * @param pos
	 * @param bytes
	 * @return
	 * @throws IOException
	 */
	@Override
	public Integer readDataLenBytes(RandomAccessFile raf, long pos, byte[] bytes) throws IOException {
		raf.seek(pos);
		raf.read(bytes);
		String hexString = Hex.encodeHexString(bytes);
//		 logger.info(pos+"<--大小："+Integer.parseInt(hexString, 16)+"<<<<<<<readDataLenBytes--》hexString=>"+hexString);
		Integer valueLen = -1;
		if ("0000".equals(hexString)) {
			byte[] endbytes = new byte[3];
			raf.read(endbytes);
			hexString = Hex.encodeHexString(endbytes);
			if ("ffff0a".equals(hexString)) {
				// 所有数据读取完成
				valueLen = -2;
				// logger.info(hexString+"<--所有数据读取完成。。。。。");
			} else {
				// 一行数据读取完成
				valueLen = -1;
				// logger.info(hexString+"<--一行数据读取完成。。。。。");
			}
		} else if (hexString.endsWith("ffff")) {
			valueLen = -2;
			// } else if (hexString.endsWith("00")) {
			// 修改为
		//} else if (hexString.indexOf("00") > -1) {
		} else if (hexString.endsWith("00")) {
			//
			valueLen = Integer.parseInt(hexString.replace("00", ""), 16);
		} else if (hexString.equalsIgnoreCase("feff")) {
			// NULL
			valueLen = -3;
		} else {
			// 数组反转
			valueLen = Integer.parseInt(Hex.encodeHexString(reversalBytes(bytes)), 16);
		}
//		 logger.info(hexString+"<--16进制数据::gbk数据-->"+valueLen);
		return valueLen;
	};

	/**
	 * 字符反转
	 *
	 * Title: reversalBytes
	 *
	 * Description:
	 * 
	 * @param bytes
	 * @return
	 *
	 */
	private byte[] reversalBytes(byte[] bytes) {
		byte[] reversalBytes = new byte[bytes.length];

		for (int i = bytes.length - 1, j = 0; i >= 0; i--, j++) {
			reversalBytes[j] = bytes[i];
		}

		return reversalBytes;
	}


}
