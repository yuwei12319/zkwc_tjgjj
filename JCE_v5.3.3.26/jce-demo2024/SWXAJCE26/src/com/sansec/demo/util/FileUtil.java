package com.sansec.demo.util;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 配置文件读写
 *
 * @author root
 */
public class FileUtil {
	static String Encode = "UTF-8";
	/**
	 * 设置配置项键值
	 *
	 * @param filePath 配置文件路径
	 * @param item     配置项
	 * @param key      键
	 * @param value    键对应的值
	 */
	public static void setValue(String filePath, String item, String key, String value) throws Exception {
		if (getValue(filePath, item, key) == null) {
			// 不存在修改啥
			return;
		}
		key = key.toLowerCase();
		StringBuffer buf = new StringBuffer();
		//item = "["+item+"]";
		try {
			BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(filePath), Encode));
			String line;
			String tmpLine;

			boolean findItemFlag = false;
			while ((line = br.readLine()) != null) {
				tmpLine = line.trim();
				//以#开始的一行为注释
				if (tmpLine.startsWith("#")) {
					buf.append(line + "\n");
					continue;
				}
				// find item
				if (tmpLine.equals("[" + item + "]")) {
					findItemFlag = true;
					buf.append(line + "\n");
					continue;
				}

				// find key
				if (findItemFlag && tmpLine.startsWith(key)) {
					buf.append(line.substring(0, line.indexOf("=") + 1));
					buf.append(" " + value + "\n");
					//                    break;
					findItemFlag = false;
				} else {
					buf.append(line + "\n");
				}
			}
			br.close();

			BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filePath), Encode));
			bw.write(buf.toString());
			bw.close();
		} catch (FileNotFoundException e) {
			throw new Exception("未找到文件:" + filePath);
		} catch (IOException e) {
			throw new Exception("设置配置项键值错误:" + filePath);
		}

	}

	/**
	 * 获取配置项键值
	 *
	 * @param filePath 配置文件路径
	 * @param item     配置项
	 * @param key      键
	 * @return
	 * @throws Exception 
	 */
	public static String getValue(String filePath, String item, String key) throws Exception  {
		String str = "";
		key = key.toLowerCase();
		try {
			BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(filePath), Encode));
			String line;
			String tmpLine;
			boolean findItemFlag = false;
			while ((line = br.readLine()) != null) {
				tmpLine = line.trim();
				if (tmpLine.startsWith("#")) {
					continue;
				}
				if (tmpLine.equalsIgnoreCase("[" + item + "]")) {
					findItemFlag = true;
					continue;
				}
				if (findItemFlag && tmpLine.startsWith(key)) {
					str = line.substring(line.indexOf("=") + 1);
					str = str.trim();
					break;
				} else if (findItemFlag && line.contains("[")) {
					break;
				}
			}
			br.close();
		} catch (FileNotFoundException e) {
			throw new Exception("未找到文件:" + filePath);
		} catch (IOException e) {
			throw new Exception("获取配置项键值错误:" + filePath);
		}
		if (str.length()==0) {
			throw new Exception("获取配置项键值错误:" + filePath);
		}
		return str;
	}

	/**
	 * 添加配置项键值
	 *
	 * @param filePath  配置文件路径
	 * @param item      配置项
	 * @param keyPrefix 键前缀
	 * @param keyIndex  键序号
	 * @param value     键对应的值
	 */
	public static void addValue(String filePath, String item, String keyPrefix, int keyIndex, String value) throws Exception {
		if (getValue(filePath, item, keyPrefix + keyIndex) != null) {
			setValue(filePath, item, keyPrefix + keyIndex, value);
			return;
		}

		StringBuffer str = new StringBuffer();
		String temp = "[" + item + "]";
		item = temp;
		try {
			BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(filePath), Encode));
			String line;

			boolean forInsert = false;
			while ((line = br.readLine()) != null) {
				//以#开始的一行为注释
				if (line.trim().startsWith("#")) {
					str.append(line + "\n");
					continue;
				}
				// find item
				String tmpLine = line.toLowerCase();
				if (tmpLine.contains(item.toLowerCase())) {
					forInsert = true;
					str.append(line + "\n");
					continue;
				}
				// ! find key
				if (forInsert && !tmpLine.contains(keyPrefix.toLowerCase())) {
					str.append(keyPrefix + keyIndex + " = " + value + "\n");
					forInsert = false;
				}

				str.append(line + "\n");
			}

			if (forInsert) {
				str.append(keyPrefix + keyIndex + " = " + value + "\n");
			}

			br.close();

			BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filePath), Encode));
			bw.write(str.toString());
			bw.close();
		} catch (FileNotFoundException e) {
			throw new Exception("未找到文件:" + filePath);
		} catch (IOException e) {
			throw new Exception("添加配置项键值错误:" + filePath);
		}
	}

	/**
	 * 删除配置项键值
	 *
	 * @param filePath  配置文件路径
	 * @param item      配置项
	 * @param keyPrefix 键前缀
	 * @param keyIndex  键序号
	 */
	public static void delValue(String filePath, String item, String keyPrefix, int keyIndex) throws Exception {
		String key = keyPrefix + keyIndex;
		StringBuffer str = new StringBuffer();
		item = "[" + item + "]";
		try {
			BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(filePath), Encode));
			String line;

			List<String[]> list = new ArrayList<String[]>();

			boolean findItemFlag = false;
			boolean listSaveFlag = false;
			while ((line = br.readLine()) != null) {
				//以#开始的一行为注释
				if (line.trim().startsWith("#")) {
					str.append(line + "\n");
					continue;
				}
				// find item
				String tmpLine = line.toLowerCase();
				if (tmpLine.contains(item.toLowerCase())) {
					findItemFlag = true;
					str.append(line + "\n");
				} else {
					if (findItemFlag) {
						if (!tmpLine.contains(keyPrefix.toLowerCase())) {
							//next item, so save
							findItemFlag = false;
							listSaveFlag = true;
							int index = 1;
							for (int i = 0; i < list.size(); i++) {
								String tmpKey = list.get(i)[0];
								if (tmpKey.equalsIgnoreCase(key)) {
									continue;
								} else {
									str.append(keyPrefix + (index++) + " = " + list.get(i)[1] + "\n");
								}
							}

							str.append(line + "\n");
						} else {
							//it's key, add to list
							String[] tmp = new String[2];
							tmp[0] = line.substring(0, line.indexOf("=")).trim();
							tmp[1] = line.substring(line.indexOf("=") + 1).trim();
							list.add(tmp);
						}
					} else {
						str.append(line + "\n");
					}
				}
			}

			if (!listSaveFlag) {
				int index = 1;
				for (int i = 0; i < list.size(); i++) {
					String tmpKey = list.get(i)[0];
					if (tmpKey.equalsIgnoreCase(key)) {
						continue;
					} else {
						str.append(keyPrefix + (index++) + " = " + list.get(i)[1] + "\n");
					}
				}
			}

			br.close();

			BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filePath), Encode));
			bw.write(str.toString());
			bw.close();
		} catch (FileNotFoundException e) {
			throw new Exception("未找到文件:" + filePath);
		} catch (IOException e) {
			throw new Exception("删除配置项键值错误:" + filePath);
		}
	}

	/**
	 * 复制单个文件
	 *
	 * @param oldPath String  原文件路径  如：c:/fqf.txt
	 * @param newPath String  复制后路径  如：f:/fqf.txt
	 * @return boolean
	 */
	public static void copyFile(String oldPath, String newPath) throws Exception {
		FileOutputStream fs = null;
		try {
			int byteread = 0;
			File oldfile = new File(oldPath);
			if (oldfile.exists()) {  //文件存在时
				InputStream inStream = new FileInputStream(oldPath);  //读入原文件
				fs = new FileOutputStream(newPath);
				byte[] buffer = new byte[1444];
				while ((byteread = inStream.read(buffer)) != -1) {
					fs.write(buffer, 0, byteread);
				}
				inStream.close();
			}
		} catch (IOException e) {
			throw new Exception("复制单个文件错误:" + oldPath + " to " + newPath);
		} finally {
			if(fs!=null){
				try {
					fs.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
	}
	/**
	 * 根据间隔符把字符串进行截取，输出字符串数组
	 * 
	 * @param inString String 全字符串
	 * @param symbols String 间隔符
	 * @return String[]
	 * @throws Exception 
	 * */
	public static String[] getStrsBySymbols(String inString,String symbols) throws Exception{
		String[] strings = null;
		List strList=new ArrayList();
		String inStrTemp = inString;
		String strTemp = "";
		int beginIndex = 0;
		int endIndex = 0;
		if (inStrTemp.indexOf(symbols)!=-1) {
			while(inStrTemp.indexOf(symbols)!=-1){
				beginIndex = endIndex;
				endIndex = inStrTemp.indexOf(symbols);
				strTemp = inStrTemp.substring(beginIndex, endIndex);
				if (endIndex!=0) {
					strList.add(strTemp);
				}
				inStrTemp=inStrTemp.substring(endIndex+symbols.length());
				endIndex = 0;
			}
			//最后一个
			if (inStrTemp.length()!=0) {
				strTemp = inStrTemp;
				strList.add(strTemp);
			}
			strings = new String[strList.size()];
			for (int i = 0; i < strList.size(); i++) {
				strings[i] = (String)strList.get(i);
			}
			return strings;
		}else {
			if (inStrTemp.length()>0) {
				strings = new String[1];
				strings[0] = inStrTemp;
				return strings;
			}else {
				throw new Exception("inString 长度错误：" + inStrTemp.length());
			}
		}
	}
	/**
	 * 将输入字符串与填充字符组合成指定长度的格式化字符串：在str1和str2中间填充空格符，使str1左对其，str2右对齐
	 * @param str1 String 左侧字符串
	 * @param str2 String 右侧字符串
	 * @param symbols String 待填充的字符
	 * @param contStr int 指定的总长度：左侧字符串+右侧字符+待填充的字符
	 * 
	 * */
	public static String strJoint(String str1,String str2,String symbols,int contStr){
		int padCount = contStr - str1.length() -str2.length();
		String padStr = "";
		for (int i = 0; i < padCount; i++) {
			padStr = padStr+symbols;
		}
		return str1 + padStr + str2;
	}

}
