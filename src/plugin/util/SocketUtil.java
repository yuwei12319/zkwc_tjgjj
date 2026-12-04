package plugin.util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class SocketUtil {
	private final static String SEND_END = "\r\n";

	static Socket server;

	public static void main(String[] args) throws IOException {
		// SocketUtil.sendSms("133","hr");
		// SocketUtil.startSocketServer();
	}

	public static void sendSms(String phoneNo, String msg) throws IOException {
		
		String userName = Messages.getString("sms.userName");
		String password = Messages.getString("sms.passWd");
		String ip = Messages.getString("sms.ip");
		int port = Integer.parseInt(Messages.getString("sms.port"));

		System.out.println("userName : " + userName);
		System.out.println("password : " + password);
		System.out.println("ip : " + ip);
		System.out.println("port : " + port);

		String bkid = Messages.getString("sms.bkid");
		String btype = Messages.getString("sms.btype");
		String spno = Messages.getString("sms.spno");
		System.out.println("bkid : " + bkid);
		System.out.println("btype : " + btype);
		System.out.println("spno : " + spno);

		Socket socket = new Socket();
		socket.connect(new InetSocketAddress(ip, port));
		// socket.connect(new InetSocketAddress("22.4.1.92",8848));
		DataOutputStream out = new DataOutputStream(socket.getOutputStream());
		DataInputStream input = new DataInputStream(socket.getInputStream());
		BufferedReader inputBuffer = new BufferedReader(new InputStreamReader(
				input));

		System.out.println(inputBuffer.readLine());
		System.out.println(inputBuffer.readLine());
		System.out.println(inputBuffer.readLine());
		System.out.println(inputBuffer.readLine());
		System.out.println(inputBuffer.readLine());
		System.out.println(inputBuffer.readLine());
		// String userName="zlcsjf";
		// String password="csjf1234";
		out.write(userName.getBytes());
		out.write(SEND_END.getBytes());
		System.out.println(inputBuffer.readLine());
		out.write(password.getBytes());
		out.write(SEND_END.getBytes());
		System.out.println(inputBuffer.readLine());
		// String phone="18613801308";
		// String info="test report";
		// String
		// content="711101|02010114|"+phone+"|9555816| |测试环境告警:"+info+"|1";
		String content = bkid + "|" + btype + "|" + phoneNo + "|" + spno
				+ "| |" + msg + "|1";
		System.out.println("content : " + content);
		out.write(content.getBytes("gbk"));
		out.write(SEND_END.getBytes());
		System.out.println(inputBuffer.readLine());

		socket.close();
	}

	public static void startSocketServer() throws IOException {
		System.out.println(">>>>>>>>>>>>>>>>>>startSocketServer>>>>>>>>>>>>>>>>");
		ServerSocket server = null;
		Socket client = null;
		DataOutputStream out = null;
		DataInputStream in = null;

		try {
			server = new ServerSocket(4331);
			client = server.accept();
			in = new DataInputStream(client.getInputStream());
			out = new DataOutputStream(client.getOutputStream());

			int m = 0;
			String s = in.readUTF();// .readInt();
			System.out.println("收到信息是：" + s);
			if (s.startsWith("*#huarui#*")) {
				out.writeUTF("has receive.... msg= " + s.substring(10));
			} else
				out.writeUTF("Auth Failed");
		} catch (IOException e2) {
			e2.printStackTrace();
		} finally {
			// client.close();
		}

	}

	/**
	 * 调服务端Socket
	 */
	public static void callSocketServer(String serverIp, int port,
			String inputContent) {

		DataOutputStream dos = null;
		InputStream inStream = null;
		try {

			server = new Socket(serverIp, port);
			dos = new DataOutputStream(server.getOutputStream());
			dos.writeUTF(inputContent);

			/*
			// 读取
			inStream = server.getInputStream();
			byte[] buffer = new byte[1024];
			int len = -1;
			while ((len = inStream.read(buffer)) != -1) {
				// outSteam.write(buffer, 0, len);
				String receive = new String(buffer, 0, len);
				System.out.println(receive);
			}
			*/
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			try {
				if (dos != null) {
					dos.close();
				}
				if (inStream != null) {
					inStream.close();
				}
				if (server != null) {
					server.close();
				}
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
	}
}
