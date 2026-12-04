package plugin.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.ByteBuffer;
import java.sql.Timestamp;
import java.util.Arrays;


/**
 * 
 * @author yuw 脱敏异常信息记录
 * 
 */
public class FileUtil {

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		writeLog("123", "d:/usr/");

	}

	public static final int BUFSIZE = 1024 * 8;
	
	
	public static void mergeFiles(String outFile,String[] files){
		FileChannel outChannel = null;
		System.out.println("Merge "+Arrays.toString(files) + " into " + outFile);
		
		try {
			outChannel = new FileOutputStream(outFile).getChannel();
			for(String f : files){
				FileChannel fc = new FileInputStream(f).getChannel();
				ByteBuffer bb = ByteBuffer.allocate(BUFSIZE);
				while(fc.read(bb) != -1){
					bb.flip();
					outChannel.write(bb);
					bb.clear();
				}
				fc.close();
			}
			System.out.println("Merged!!");
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			try {if(outChannel != null){outChannel.close();}}catch(IOException ignore){}
			
		}
		
	}
	/**
	 * 
	 * @param paramString
	 *            信息内容
	 * @param path
	 *            文件生成路径
	 */
	private static void writeLog(String paramString, String path) {
		// String path = "d:/usr/";
		// String path = "/home/db2inst1/";
		// DB2StructConstant.print(path);
		// DB2StructConstant.print(System.getProperty("user.dir"));
		mkdirFolder(path);
		String fileName = path + "hr_dirty_record.log";
		StringBuffer sb = new StringBuffer();
		sb.append("[sf:modelorganizationzxu30,val:" + paramString + ",time:"
				+ new Timestamp(System.currentTimeMillis()) + "] \r\n");
		appendMethodB(fileName, sb);
	}
	
	public static void test(String paramString) {
		 String path = "d:/usr/";
		// String path = "/home/db2inst1/";
		// DB2StructConstant.print(path);
		// DB2StructConstant.print(System.getProperty("user.dir"));
		mkdirFolder(path);
		String fileName = path + "test_record.log";
		StringBuffer sb = new StringBuffer();
		sb.append( paramString + ",time:"
				+ new Timestamp(System.currentTimeMillis()) + "] \r\n");
		appendMethodB(fileName, sb);
	}

	public static boolean mkdirFolder(String strFilePath) {
		boolean bFlag = false;
		try {
			File file = new File(strFilePath.toString());
			if (!file.exists()) {
				bFlag = file.mkdirs();
			}
		} catch (Exception e) {
		}
		return bFlag;
	}

	public static void appendMethodB(String fileName, StringBuffer sb) {
		try {
			// 打开一个写文件器，构造函数中的第二个参数true表示以追加形式写文件
			FileWriter writer = new FileWriter(fileName, true);
			writer.write(sb.toString());
			writer.close();
		} catch (IOException e) {
		}
	}

	// 判断路径是否存在
	public static boolean isSourceExist(String url) {
		File file = new File(url.toString());
		if (!file.exists()) {
			return false;
		}
		return true;
	}

	/**
	 * 模糊查询文件夹下文件,返回文件路径
	 * 
	 * @param sourceUrl
	 *            文件源路径
	 * @param sourceName
	 *            文件名
	 */
	public static String sourceFile(String sourceUrl, String sourceName) {
		String source = "";
		File file = new File(sourceUrl);
		if(!file.exists()){
			return sourceName;
		}
		File[] files = file.listFiles();
		for (int i = 0; i < files.length; i++) {
			if (files[i].getName().startsWith(sourceName)) {// 是否文件开头
				source = files[i].getName();
				return source;
			}
		}
		return sourceName;
	}
	
	public static boolean isExists(String path){
		if(path != null && !"".equals(path)){
			File f = new File(path);
			if(f.exists()){
				return true;
			}else{
				return false;
			}
		}
		return false;
	}
}
