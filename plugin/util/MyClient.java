package plugin.util;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;

public class MyClient {
	static Socket server;

	public static void main(String[] args) throws Exception {
		// String str =
		// "*#huarui#*|check|90932|/E:/document/wjn/|1:中信银行文件到文件脱敏.xlsx";
		//"*#huarui#*|check|GENL-ZH-161201-00017|d:\temp|1:1612071436143401635.xlsx,2:1612071436218742585.xlsx,3:1612071436262278042.xlsx"
		String str = "*#huarui#*|run|1113|D:/yjl/|2:ipconfig.xlsx,3:rules.xlsx";// wt.readLine();
		//String str = "*#huarui#*|check|1113|D:/yjl/|1:file2file.xlsx";// wt.readLine();
		SocketUtil.callSocketServer("127.0.0.1", 1262, str);
	}

	public static void test() {
		String s = null;
		Socket mysocket;
		DataOutputStream out = null;
		DataInputStream in = null;
		int i = 1;
		try {
			mysocket = new Socket("localhost", 5678);
			in = new DataInputStream(mysocket.getInputStream());
			out = new DataOutputStream(mysocket.getOutputStream());
			out.writeUTF("123456|/tmp/data/");
			// out.writeUTF("*#huarui#*123456|/tmp/data/");
			s = in.readUTF();
			System.out.println("收到消息：" + s);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}