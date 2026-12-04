package plugin.engines;

import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import plugin.CreateManualByFile;
import plugin.CreateScanByDB;
import plugin.bean.ConfigMigrationBean;
import plugin.util.Constant;
import plugin.util.Messages;
import plugin.util.SocketUtil;

import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.SpringUtil;



public class ZxImpExcelNoScrambleThread extends Thread {
	Logger logger= Logger.getLogger(ZxImpExcelNoScrambleThread.class);
	private String url;
	private Socket client;

	public Socket getClient() {
		return client;
	}

	public void setClient(Socket client) {
		this.client = client;
	}


	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public void run() {
		PrintWriter out = null;
		OutputStream dos = null;
		try {
			dos = client.getOutputStream();
			out=new PrintWriter(dos);
			// ConfigMigrationBean bean =
			// (ConfigMigrationBean)factory.loadClassByName("beans.ConfigMigrationBean");
			ConfigMigrationBean bean = new ConfigMigrationBean();
			
			if (url.contains("|")) {
				System.out.println("URL======"+url);
				String urlArr[] = url.split("\\|");
				String taskNo = urlArr[2];
				String url ="";
				if(!urlArr[3].endsWith("/")){
					urlArr[3] = urlArr[3] + "/|" ;
				}else{
					urlArr[3] = urlArr[3] + "|";
				}				
				for(int i=4;i<urlArr.length;i++){
					if(i==4){
						url += urlArr[3]+urlArr[i];
					}else{
						url +=","+urlArr[i];
					}
				}
				 System.out.println("url========="+url);
				if (urlArr[1].equals("check")) {
//			ConfigMigrationBean bean = (ConfigMigrationBean) Class.forName(
//					"beans.ConfigMigrationBean").newInstance();
					List<String> fileNameList = new ArrayList<String>();
					String fileName = url.split("\\|")[1];
					String fileNmaeArr[] = fileName.split(",");

					for (int m = 0; m < fileNmaeArr.length; m++) {
						fileNameList.add(url.split("\\|")[0] + fileNmaeArr[m]);
					}

					if (fileName.contains(",")) {
						String fileNameArr[] = fileName.split(",");
						for (int i = 0; i < fileNameArr.length; i++) {
							String fileNameUrl = url.split("\\|")[0]
									+ fileNameArr[i].substring(2);
							File file = new File(fileNameUrl);
							if (!file.exists()) {
								logger.info(fileNameUrl+"  路径不存在!");
								out.print(taskNo + "|0");
								out.flush();
								return;
							}
						}
					} else {
						String fileNameUrl = url.split("\\|")[0]
								+ url.split("\\|")[1].substring(2);
						File file = new File(fileNameUrl);
						if (!file.exists()) {
							logger.info(fileNameUrl+"  路径不存在!");
							out.print(taskNo + "|0");
							out.flush();
							return;
						}
					}
					boolean checkResult1 = true;
					boolean checkResult2 = true;
					boolean checkResult3 = true;
					// 循环校验
					for (int j = 0; j < fileNameList.size(); j++) {
						String fileNameUrl = null;
						if (fileNameList.get(j).contains("1:")) {
							fileNameUrl = fileNameList.get(j).replace("1:", "");
						}
						if (fileNameList.get(j).contains("2:")) {
							fileNameUrl = fileNameList.get(j).replace("2:", "");
						}
						if (fileNameList.get(j).contains("3:")) {
							fileNameUrl = fileNameList.get(j).replace("3:", "");
						}
						List<String> rowList = ExcelUtil
								.readExcel2007_ZX(fileNameUrl);
						String smsContact = "";
						if (fileNameList.get(j).contains("1:")) {
							smsContact = rowList.get(5);
							if (taskNo != null && smsContact != null) {
								String smsContent = Messages
										.getString("sms.ZxFileToFileRev");// 接收任务短信
								smsContent = smsContent.replace("taskNo",
										taskNo);
								if (smsContact.split("~")[2].contains(",")) {
									String smsContactArr[] = smsContact
											.split("~")[2].split(",");
									for (int i = 0; i < smsContactArr.length; i++) {
										System.out.println("手机号："+smsContactArr[i]);
										//SocketUtil.sendSms(smsContactArr[i],
												//smsContent);
									}
								} else {
									 //SocketUtil.sendSms(smsContact.split("~")[2],smsContent);
								}
							}
						}else if(fileNameList.get(j).contains("2:")){
							smsContact =  Messages.getString("sms.mobile");
							
							String messageString = Messages.getString("sms.ZxFileToFileRev");
							messageString = messageString.replaceAll("taskNo", taskNo);
							
							if (smsContact.contains(",")) {
								String smsContactArr[] = smsContact.split(",");
								for (int i = 0; i < smsContactArr.length; i++) {
									System.out.println("手机号："+smsContactArr[i]);
									//SocketUtil.sendSms(smsContactArr[i], messageString);
								}
							}
						}
						if (fileNameList.get(j).contains("1:")) {
							checkResult1 = bean.zxCheckExcel(rowList);
						}
						if (fileNameList.get(j).contains("2:")) {
							checkResult2 = bean.zxCheckExcel1(taskNo,rowList);
						}
						if (fileNameList.get(j).contains("3:")) {
							checkResult3 = bean.zxChecckExcel2(rowList);
						}
					}

					if (checkResult1 == false || checkResult2 == false
							|| checkResult3 == false) {
						//dos.writeUTF(taskNo + "|0");//校验失败
						out.print(taskNo + "|0");
						out.flush();
					} else {
						//dos.writeUTF(taskNo + "|1");//校验成功
						out.print(taskNo + "|1");
						out.flush();
					}
					// 循环导入
					for (int j = 0; j < fileNameList.size(); j++) {
						String fileNameUrl = null;
						if (fileNameList.get(j).contains("1:")) {
							fileNameUrl = fileNameList.get(j).replace("1:", "");
						}
						if (fileNameList.get(j).contains("2:")) {
							fileNameUrl = fileNameList.get(j).replace("2:", "");
						}
						if (fileNameList.get(j).contains("3:")) {
							fileNameUrl = fileNameList.get(j).replace("3:", "");
						}
						List<String> rowList = ExcelUtil
								.readExcel2007_ZX(fileNameUrl);
						if (fileNameList.get(j).contains("1:")) {
							bean.zxImpExcel(checkResult1, rowList);
						}
						if (fileNameList.get(j).contains("2:")) {
							bean.zxImpExcel1(taskNo, rowList);
						}
						if (fileNameList.get(j).contains("3:")) {
							bean.zxImpExcel2(taskNo, rowList);
						}
					}
					
				} else if (urlArr[1].equals("run")) {
					
					ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper)SpringUtil.getBean("zxBaseInfoMapper");
					List<Map<String,String>> listMap = zxBaseInfoMapper.selectBySql("select TASK_ID,TASK_TYPE from zx_base_info where task_no='"+taskNo+"'");
					String sqlQueryCreateBy = "select USER_ID from HD_USERS where USER_LOGIN='"+Constant.bindUser+"'";
					List<Map<String,String>> createByMap = zxBaseInfoMapper.selectBySql(sqlQueryCreateBy);					
					if(listMap.get(0).get("TASK_TYPE").equals("A")){
							CreateManualByFile createManualByFile = new CreateManualByFile(listMap.get(0).get("TASK_ID"),createByMap.get(0).get("USER_ID"));
							createManualByFile.CreateManualConfig();
					}else{
							CreateScanByDB createScanByDb = new CreateScanByDB(listMap.get(0).get("TASK_ID"),createByMap.get(0).get("USER_ID"));
							createScanByDb.createScanConfig();
					}
					// 执行脱敏
				/*	String[] filenameArrStrings = url.split("\\|");
					String[] filenames = filenameArrStrings[1].split(",");
					for(int i = 0;i < filenames.length;i++){
						if(filenames[i].contains("1:")){
							bean.executeFileToFile(taskNo, url);
						}else{
							String smsContact = Messages.getString("sms.mobile");
							String smsContent = Messages.getString("sms.ZxFileToFileRun");
							smsContent = smsContent.replace("taskNo", taskNo);
							
							if(smsContact.contains(",")){
								String smsContactArr[] = smsContact.split(",");
								for(int j = 0;j < smsContactArr.length;j++){
									SocketUtil.sendSms(smsContactArr[j], smsContent);
								}
							}else{
								SocketUtil.sendSms(smsContact, smsContent);
							}
						}
					}*/
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			try{
				if(dos != null){
					dos.close();
				}
				if(out !=null){
					out.close();
				}
			}catch(Exception e){
				e.printStackTrace();
			}
		}
	}
}
