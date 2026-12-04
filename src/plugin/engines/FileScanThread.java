package plugin.engines;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.apache.log4j.Logger;

public class FileScanThread extends Thread {
	private Logger logger = Logger.getLogger(FileScanThread.class);
	private String fileList;
	
	private String filepath;
	private String encode;
	private String separate;
	private int count = 200;
	
	private Connection objConnection = null;
	private Statement statement = null;
	private ResultSet rs = null;
	private static Map<String,String> pattern = new HashMap<String,String>();
	private List<String> data = new ArrayList<String>();
	
	static{
		//姓名
//		pattern.put("NAME", "^[赵|钱|孙|李|吴|郑|王|冯|陈|楮|卫|蒋|沈|韩|杨|朱|秦|尤|许|何|吕|张|孔|曹|魏|刘|尹|马][\u4e00-\u9fa5]{1,2}$");
		pattern.put("NAME", "^[赵|钱|孙|李|吴|郑|王|冯|陈|楮|卫|蒋|沈|韩|杨|朱|秦|尤|许|何|吕|张|孔|曹|魏|刘|尹|马][\u4e00-\u9fa5]{1,2}");
		//身份证
//		pattern.put("IDNUMBER", "^[1-9]\\d{5}[1-2]\\d{3}((0\\d)|(1[0-2]))(([0|1|2]\\d)|3[0-1])\\d{3}([0-9]|X)$");
		pattern.put("IDNUMBER", "[1-9]\\d{5}[1-9]\\d{3}((0\\d)|(1[0-2]))(([0|1|2]\\d)|3[0-1])\\d{3}([0-9]|X|x)");
		//出生日期
		//pattern.put("DATE", "^[1-2]\\d{3}[-/] ((0\\d)|(1[0-2])) [-/] (([0|1|2]\\d)|3[0-1])$");
		pattern.put("DATE", "[12]\\d{3}(\\-|\\/|\\.)\\d{1,2}\\1\\d{1,2}|\\d{8}");
		//组织机构
//		pattern.put("ZZJG", "^[0-9A-Za-z]{8}-[0-9Xx]$");
		pattern.put("ZZJG", "[a-zA-Z\\d]{8}-[a-zA-Z\\d]");
		//固定电话
		pattern.put("TELEPHONE", "^(((0[1-9]\\d{1,2}[-/][2-8]\\d{6,7})|([2-8]\\d{6,7})))$");
		//手机
//		pattern.put("MOBILE", "^((((138)|(139)))\\d{8})$");
		pattern.put("MOBILE", "^((13[0-9])|(15[^4,\\D])|(18[0,5-9]))\\d{8}$");
		//地址
//		pattern.put("ADDRESS", "^(?=.*?[省市区县村街]).*(?<!公司|集团|支行|分行|总行)$");
		pattern.put("ADDRESS", ".*[省市区县村街].*|.*公司.*|.*集团.*|.*支行.*|.*分行.*|.*总行.*");
		//营业执照
//		pattern.put("YYZZ", "^[1-9]{1}\\d{14}$");
		pattern.put("YYZZ", "^\\d{15}$");
		//邮箱
//		pattern.put("EMAIL", "^[\\w\\.-]+@([\\w\\-]+\\.)+[A-Z]{2,4}$");
		pattern.put("EMAIL", "^[\\w\\.-]+@([\\w\\-]+\\.)+[A-Za-z]{2,4}$");
		//密码
		pattern.put("PASSWORD", "");
		//磁道信息
		pattern.put("CIDAO", "");
	}
	
	@Override
	public void run() {
		try {
			//System.out.println(pattern);
			logger.info("FileScanThread.java matchesArray() Pattern map is : " + pattern);
			
			this.separate = changeSeparatorToString(this.separate);
			int counter = 0;
			
			/*
			for(int i = 0;i < fileList.size();i++){
				String path = fileList.get(i);
				File file = new File(path);
				InputStreamReader isr = new InputStreamReader(new FileInputStream(file),encode);
				BufferedReader br = new BufferedReader(isr);
				String line = br.readLine();
				int c = 0;
				while(line != null && !"".equals(line)){
					if("-1".equals(this.separate) && c < 3){
						data.add(line);
					}
					if(c >= 3){
						break;
					}
				} 
			}
			*/
			
			String path = fileList;
			File file = new File(path);
			InputStreamReader isr = new InputStreamReader(new FileInputStream(file),encode);
			BufferedReader br = new BufferedReader(isr);
			String line = br.readLine();
			String[] values = null;
				
			while(line != null && !"".equals(line)){
				values = new StringBuffer(line).toString().split(separate);
				if(values == null || values.length <= 0){
					logger.info("FileScanThread.java run() line content is null or space." + values);
					return;
				}
				matchesArray(file,counter,values,pattern);
				line = br.readLine();
				counter++;
				if(counter >= count){
					break;
				}
			}
		} catch (Exception e) {
			logger.info("FileScanThread.java run() " + e.getMessage());
		}
	}
	
	/**
	 * 
	 * @param values
	 */
	private void matchesArray(File f,int rownum,String[] values,Map<String, String> pattern) {
		BufferedWriter bw = null;
		try {
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
			File dirFile = new File(filepath);
			if(!dirFile.exists()){
				dirFile.mkdirs();
			}
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filepath+"/"+f.getName(),true),"UTF-8"));
			
			for(int i = 0;i < values.length;i++){
				String value = values[i];
				if(value.startsWith("\"") || value.endsWith("\"")){
					value = value.replaceAll("\"", "");
				}
				value = value.trim();
				//System.out.println("第"+rownum+"行,第"+i+"列"+value);
				if(value.matches(pattern.get("NAME"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 中文姓名 ]字段,值:"+value+",扫描算法:"+pattern.get("NAME"));
					bw.append("\r\n");
				}else if(value.matches(pattern.get("ADDRESS"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 中文地址 ]字段,值:"+value+",扫描算法:"+pattern.get("ADDRESS"));
					bw.append("\r\n");
				}else if(value.matches(pattern.get("IDNUMBER"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 身份证 ]字段,值:"+value+",扫描算法:"+pattern.get("IDNUMBER"));
					bw.append("\r\n");
				}else if(value.matches(pattern.get("EMAIL"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 电子邮箱 ]字段,值:"+value+",扫描算法:"+pattern.get("EMAIL"));
					bw.append("\r\n");
				}else if(value.matches(pattern.get("DATE"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 出生日期 ]字段,值:"+value+",扫描算法:"+pattern.get("DATE"));
					bw.append("\r\n");
				}else if(value.matches(pattern.get("ZZJG"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 组织机构 ]字段,值:"+value+",扫描算法:"+pattern.get("ZZJG"));
					bw.append("\r\n");
				}else if(value.matches(pattern.get("TELEPHONE"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 固定电话 ]字段,值:"+value+",扫描算法:"+pattern.get("TELEPHONE"));
					bw.append("\r\n");
				}else if(value.matches(pattern.get("MOBILE"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 手机 ]字段,值:"+value+",扫描算法:"+pattern.get("MOBILE"));
					bw.append("\r\n");
				}else if(value.matches(pattern.get("YYZZ"))){
					bw.append("第"+rownum+"行,第"+i+"列,为[ 营业执照 ]字段,值:"+value+",扫描算法:"+pattern.get("YYZZ"));
					bw.append("\r\n");
				}
				bw.flush();
			}
		} catch (Exception e) {
			logger.info("FileScanThread.java matchesArray() Matches values is Exception " + e.getMessage());
		} finally{
			if(bw != null){
				try {
					bw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
	}
	
	/**
	 * 将16进制转为字符串
	 * @param separator
	 * @return
	 */
	private String changeSeparatorToString(String separator) {
		// 正则表达式验证是否是十六进制
		boolean b1 = separator.startsWith("0x");
		boolean b2 = separator.startsWith("0X");
		if (!(b1||b2)) {
			return separator;
		}
		separator = separator.substring(2);
		// 是16进制
		byte[] baKeyword = new byte[separator.length()/2];
		for(int i = 0; i < baKeyword.length; i++){
			try{
				baKeyword[i] = (byte)(0xff & Integer.parseInt(separator.substring(i*2, i*2+2),16));
			} catch(Exception e){
				e.printStackTrace();
			}
		}
		  
		try {
			separator = new String(baKeyword, "utf-8");//UTF-16le:Not
		} catch (Exception e1) {
			e1.printStackTrace();
		} 
		return separator;
	}

	public String getFilepath() {
		return filepath;
	}

	public void setFilepath(String filepath) {
		this.filepath = filepath;
	}

	public String getEncode() {
		return encode;
	}

	public void setEncode(String encode) {
		this.encode = encode;
	}

	public String getSeparate() {
		return separate;
	}

	public void setSeparate(String separate) {
		this.separate = separate;
	}

	public void setFileList(String fileList) {
		this.fileList = fileList;
	}

}
