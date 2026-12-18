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

		String bkid = Messages.getString("sms.bkid");
		String btype = Messages.getString("sms.btype");
		String spno = Messages.getString("sms.spno");

		sendSmsWithParams(phoneNo, msg, userName, password, ip, port, bkid,
				btype, spno);
	}

	/**
	 * 参数化短信发送：网关参数由调用方传入（如从系统参数读取），
	 * 协议与原有 sendSms 完全一致，不影响既有调用方。
	 *
	 * @param phoneNo  收件手机号
	 * @param msg      短信内容
	 * @param userName 网关登录用户名
	 * @param password 网关登录密码
	 * @param ip       网关IP
	 * @param port     网关端口
	 * @param bkid     业务类型 bkid
	 * @param btype    业务类型 btype
	 * @param spno     服务号 spno
	 */
	public static void sendSmsWithParams(String phoneNo, String msg,
			String userName, String password, String ip, int port,
			String bkid, String btype, String spno) throws IOException {

		Socket socket = new Socket();
		socket.connect(new InetSocketAddress(ip, port));
		// socket.connect(new InetSocketAddress("22.4.1.92",8848));
		DataOutputStream out = new DataOutputStream(socket.getOutputStream());
		DataInputStream input = new DataInputStream(socket.getInputStream());
		BufferedReader inputBuffer = new BufferedReader(new InputStreamReader(
				input));

		// 读取网关欢迎信息（6行）
		for (int i = 0; i < 6; i++) {
			inputBuffer.readLine();
		}
		out.write(userName.getBytes());
		out.write(SEND_END.getBytes());
		inputBuffer.readLine();
		out.write(password.getBytes());
		out.write(SEND_END.getBytes());
		inputBuffer.readLine();
		String content = bkid + "|" + btype + "|" + phoneNo + "|" + spno
				+ "| |" + msg + "|1";
		out.write(content.getBytes("gbk"));
		out.write(SEND_END.getBytes());
		inputBuffer.readLine();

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
