package plugin.util;

import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

public class JavaShellUtil {
	// 基本路径
	private static  String basePath = "/tmp/";
	// 记录Shell执行状况的日志文件的位置(绝对路径)
	private static  String executeShellLogFile = basePath
			+ "executeShell.log";

	public void setBasePath(String basePath){
		this.basePath = basePath;
		this.executeShellLogFile = basePath	+ "executeShell.log";
	}
	public void setLogFile(String url){
		this.executeShellLogFile = url	+ "executeShell.log";
	}
	public int executeShell(String shellCommand) throws IOException {
		System.out.println("========shellCommand="+shellCommand);
		int success = 0;
		StringBuffer stringBuffer = new StringBuffer();
		BufferedReader bufferedReader = null;
		// 格式化日期时间，记录日志时使用
		DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:SS ");
		String strLineSp = " \n";
		try {
			stringBuffer.append(dateFormat.format(new Date())).append(
					"准备执行Shell命令 ").append(shellCommand).append(strLineSp);
			Process pid = null;
			String[] cmd = { "/bin/sh", "-c", shellCommand };
			// 执行Shell命令
			pid = Runtime.getRuntime().exec(cmd);
			if (pid != null) {
				stringBuffer.append("进程号：").append(pid.toString()).append(
						strLineSp);
				// bufferedReader用于读取Shell的输出内容 bufferedReader = new
				// BufferedReader(new InputStreamReader(pid.getInputStream()),
				// 1024);
				pid.waitFor();
			} else {
				stringBuffer.append("没有pid").append(strLineSp);
			}
			stringBuffer.append(dateFormat.format(new Date())).append(
					"Shell命令执行完毕").append(strLineSp).append("执行结果为：").append(strLineSp);
			String line = null;
			// 读取Shell的输出内容，并添加到stringBuffer中
			while (bufferedReader != null
					&& (line = bufferedReader.readLine()) != null) {
				stringBuffer.append(line).append(strLineSp);
			}
		} catch (Exception ioe) {
			stringBuffer.append("执行Shell命令时发生异常：").append(strLineSp).append(ioe.getMessage())
					.append(strLineSp);
		} finally {
			if (bufferedReader != null) {
				bufferedReader.close();
			}
			
			OutputStreamWriter outputStreamWriter = null;
			try {
				
				// 将Shell的执行情况输出到日志文件中
				OutputStream outputStream = new FileOutputStream(
						executeShellLogFile);
				outputStreamWriter = new OutputStreamWriter(outputStream,
						"UTF-8");
				outputStreamWriter.write(stringBuffer.toString());
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				outputStreamWriter.close();
			}
				
			success = 1;
		}
		return success;
	}
	
	public static void main(String[] args) throws IOException {
		JavaShellUtil javaShellUtil = new JavaShellUtil();
		//参数为要执行的Shell命令，即通过调用Shell脚本sendKondorFile.sh将/temp目录下的tmp.pdf文件发送到192.168.1.200上
		int success = javaShellUtil.executeShell("sh /tmp/sendKondorFile.sh /temp tmp.pdf");
	}
}
