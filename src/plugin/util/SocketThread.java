package plugin.util;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

  
public class SocketThread extends Thread {  
	private ServerSocket server = null; 
	public void run() {  
		
		System.out.println(">>>>>>>>>>>>startServerSocket>>>>>>>>>");
		try {
			int socketPort = Integer.parseInt(Messages.getString("sms.SocketServerPort"));
			System.out.println(">>>>>>>>>>>>Socket port>>>>>>>>>"+socketPort);
			server = new ServerSocket(socketPort);  
			MultiClient mc = new MultiClient();
			while (true) {
				System.out.println("accepting socket client...");
				Socket client = server.accept();
				DataInputStream dis = new DataInputStream(client.getInputStream());
				String reciver = dis.readUTF();
				if(reciver != null && !"".equals(reciver)){
					mc.createScrambleThread(reciver,client);
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		} finally{
			try {
				if(server != null)
					server.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}  
}  
