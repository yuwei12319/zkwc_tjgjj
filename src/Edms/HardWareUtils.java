package Edms;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.util.ArrayList;
import java.util.List;

 
public class HardWareUtils {
	
	//主板id
	public static String getMotherboardSN = "";
	
	//cpuid
	public static String getCPUSN = "";
 
    /**
     * 获取主板序列号
     * 
     * @return
     */
    public static String getMotherboardSN() {
    	if(!isWin()){
    		
    		if(HardWareUtils.getMotherboardSN.equals("")){
    			System.out.println("getMotherboardSN为空去去获取!");
    			return getMotherboardSN_Linux();	
    		}else{
    			System.out.println("getMotherboardSN不为空直接返回!");
    			return getMotherboardSN;
    		}
    		
    		
    	}
        String result = "";
        try {
            File file = File.createTempFile("realhowto", ".vbs");
            file.deleteOnExit();
            FileWriter fw = new java.io.FileWriter(file);
 
            String vbs = "Set objWMIService = GetObject(\"winmgmts:\\\\.\\root\\cimv2\")\n"
                    + "Set colItems = objWMIService.ExecQuery _ \n"
                    + "   (\"Select * from Win32_BaseBoard\") \n"
                    + "For Each objItem in colItems \n"
                    + "    Wscript.Echo objItem.SerialNumber \n"
                    + "    exit for  ' do the first cpu only! \n" + "Next \n";
 
            fw.write(vbs);
            fw.close();
            Process p = Runtime.getRuntime().exec(
                    "cscript //NoLogo " + file.getPath());
            BufferedReader input = new BufferedReader(new InputStreamReader(
                    p.getInputStream()));
            String line;
            while ((line = input.readLine()) != null) {
                result += line;
            }
            input.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result.trim();
    }
 
    /**获取linux主板序列号
     * @return
     */
    public static String getMotherboardSN_Linux() {
    	
    	System.out.println("getMotherboardSN_Linux()");
    	
    	
    	
    	if(HardWareUtils.getMotherboardSN.equals("")){
			System.out.println("getMotherboardSN为空去去获取!");
		
		}else{
			System.out.println("getMotherboardSN不为空直接返回!");
			return HardWareUtils.getMotherboardSN;
		}
    	
    	
    	String result = "";
    	Process p = null;
    	BufferedReader input = null;
    	try {
    		String shellPath = getAbsolutePathByClass()+"/shell/Edms";
    		
    		//if (!file.exists()) {//文件不存在，先解压
    			try {
    				
    				System.out.println(getAbsolutePathByClass()+"shell/Edms  删除开始!getMotherboardSN_Linux");
    				File file1 = new File(getAbsolutePathByClass()+"shell/Edms");
					file1.delete();
					System.out.println(getAbsolutePathByClass()+"shell/Edms  删除完成!getMotherboardSN_Linux");
					
					
					System.out.println(getAbsolutePathByClass()+"shell/META-INF  删除开始!getMotherboardSN_Linux");
    				
					file1 = new File(getAbsolutePathByClass()+"shell/META-INF");
					file1.delete();
					
					System.out.println(getAbsolutePathByClass()+"shell/META-INF  删除完成!getMotherboardSN_Linux");
    				
					System.out.println("unzip "+getLibDir()+"Edms.jar -d "+getAbsolutePathByClass()+"/shell/");
					
					Process p1 =Runtime.getRuntime().exec("unzip "+getLibDir()+"Edms.jar -d "+getAbsolutePathByClass()+"/shell/");
				
					System.out.println("unzip "+getLibDir()+"Edms.jar -d "+getAbsolutePathByClass()+"/shell/结束!getMotherboardSN_Linux");
					
					//p1.waitFor();
//					p1 = Runtime.getRuntime().exec("rm -rf "+shellPath+"/*.class");
//					p1.waitFor();
					 file1 = new File(getAbsolutePathByClass()+"/CheckIp.class");
					file1.delete();
					file1 = new File(getAbsolutePathByClass()+"/CheckIp$Invalid.class");
					file1.delete();
					
					System.out.println(getAbsolutePathByClass()+"/CheckIp$Invalid.class 删除完成!getMotherboardSN_Linux");
					
				} catch (Exception e) {
					e.printStackTrace();
				}
    	//	}
				File file = new File(shellPath+"/getSysBoardSn.sh");
				
    		if (!file.exists()) {//文件不存在，先解压
    			System.out.println("解压Edms失败！");
    			return "";
    		}
    		
    		System.out.println("sh "+shellPath+"/getSysBoardSn.sh");
    		
			p = Runtime.getRuntime().exec("sh "+shellPath+"/getSysBoardSn.sh");
			input = new BufferedReader(new InputStreamReader(
			        p.getInputStream()));
			String line;
			while ((line = input.readLine()) != null) {
//				if (line.indexOf("Serial Number:") > 0) {
//                    line = line.substring(line.indexOf(":")+2);
//                }
				
				System.out.println("line=:"+line);
				
			    result += line;
			}
			
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}finally{
			p = null;
			try {
				input.close();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		
		printUser();
		System.out.println("主板SysBoardSn = " +result);
		HardWareUtils.getMotherboardSN = result;
		return result;
	}
    
    
    private static void printUser(){
    	//查询执行用户
    	String result = "";
		try {
			Process p = Runtime.getRuntime().exec("whoami");
			BufferedReader input = new BufferedReader(new InputStreamReader(
			        p.getInputStream()));
			String line;
			while ((line = input.readLine()) != null) {
				
				System.out.println("printUser()=line=:"+ line);
			    result += line;
			}
			input.close();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		System.out.println("当前执行user: "+ result);
    }

	/**
     * 获取硬盘序列号
     * 
     * @param drive
     *            盘符
     * @return
     */
    public static String getHardDiskSN(String drive) {
        String result = "";
        try {
            File file = File.createTempFile("realhowto", ".vbs");
            file.deleteOnExit();
            FileWriter fw = new java.io.FileWriter(file);
 
            String vbs = "Set objFSO = CreateObject(\"Scripting.FileSystemObject\")\n"
                    + "Set colDrives = objFSO.Drives\n"
                    + "Set objDrive = colDrives.item(\""
                    + drive
                    + "\")\n"
                    + "Wscript.Echo objDrive.SerialNumber"; // see note
            fw.write(vbs);
            fw.close();
            Process p = Runtime.getRuntime().exec(
                    "cscript //NoLogo " + file.getPath());
            BufferedReader input = new BufferedReader(new InputStreamReader(
                    p.getInputStream()));
            String line;
            while ((line = input.readLine()) != null) {
                result += line;
            }
            input.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result.trim();
    }
 
    /**
     * 获取CPU序列号
     * 
     * @return
     */
    public static String getCPUSerial() {
    	
    	if(!isWin()){
    		
    		
    		if(getCPUSN.equals("")){
    			System.out.println("getCPUSN为空去去获取!");
    			return getCPUSerial_Linux();
    		}else{
    			System.out.println("getCPUSN不为空直接返回!");
    			return getCPUSN;
    		}
    		
    		
    	}
        String result = "";
        try {
            File file = File.createTempFile("tmp", ".vbs");
            file.deleteOnExit();
            FileWriter fw = new java.io.FileWriter(file);
            String vbs = "Set objWMIService = GetObject(\"winmgmts:\\\\.\\root\\cimv2\")\n"
                    + "Set colItems = objWMIService.ExecQuery _ \n"
                    + "   (\"Select * from Win32_Processor\") \n"
                    + "For Each objItem in colItems \n"
                    + "    Wscript.Echo objItem.ProcessorId \n"
                    + "    exit for  ' do the first cpu only! \n" + "Next \n";
 
            // + "    exit for  \r\n" + "Next";
            fw.write(vbs);
            fw.close();
            Process p = Runtime.getRuntime().exec(
                    "cscript //NoLogo " + file.getPath());
            BufferedReader input = new BufferedReader(new InputStreamReader(
                    p.getInputStream()));
            String line;
            while ((line = input.readLine()) != null) {
                result += line;
            }
            input.close();
            file.delete();
        } catch (Exception e) {
            e.fillInStackTrace();
        }
        if (result.trim().length() < 1 || result == null) {
            result = "无CPU_ID被读取";
        }
        return result.trim();
    }
 
    /**获取Linux系统  CPU序列号
     * @return
     */
    public static String getCPUSerial_Linux() {
    	
    	System.out.println("getCPUSerial_Linux()");
    	
    	if(HardWareUtils.getCPUSN.equals("")){
			System.out.println("getCPUSN为空去去获取!");
		}else{
			System.out.println("getCPUSN不为空直接返回!");
			return HardWareUtils.getCPUSN;
		}
    	
    	
    	
    	String result = "";
    	try {
    		String shellPath = getAbsolutePathByClass()+"/shell/Edms";
    	//	if (!file.exists()) {//文件不存在，先解压
    			try {
    				
    				
    				System.out.println(getAbsolutePathByClass()+"shell/Edms  删除开始!getCPUSerial_Linux");
    				
    				File file1 = new File(getAbsolutePathByClass()+"shell/Edms");
					file1.delete();
					
					System.out.println(getAbsolutePathByClass()+"shell/Edms  删除完成!getCPUSerial_Linux");
					
					
					System.out.println(getAbsolutePathByClass()+"shell/META-INF  删除开始!getCPUSerial_Linux");
					
					file1 = new File(getAbsolutePathByClass()+"shell/META-INF");
					file1.delete();
    				
					System.out.println(getAbsolutePathByClass()+"shell/META-INF  删除完成!getCPUSerial_Linux");
    				
    				String command = "unzip "+getLibDir()+"Edms.jar -d "+getAbsolutePathByClass()+"shell/";
    				System.out.println(command+"getCPUSerial_Linux");
					Process p1 =Runtime.getRuntime().exec(command);
					
					System.out.println(command+"结束!getCPUSerial_Linux");
					
					//p1.waitFor();
					 file1 = new File(getAbsolutePathByClass()+"/CheckIp.class");
					file1.delete();
					file1 = new File(getAbsolutePathByClass()+"/CheckIp$Invalid.class");
					file1.delete();
					
					
					System.out.println(getAbsolutePathByClass()+"/CheckIp$Invalid.class"+"结束!getCPUSerial_Linux");
					
//					command = "rm -rf "+shellPath+"/*.class";
////					System.out.println(command);
//					p1 = Runtime.getRuntime().exec(command);
//					p1.waitFor();
				} catch (Exception e) {
					e.printStackTrace();
				}
    	//	}
				File file = new File(shellPath+"/getCPUSN.sh");
    		if (!file.exists()) {//文件不存在，先解压
    			System.out.println("解压Edms失败！");
    			return "";
    		}
    		
    		System.out.println("sh "+shellPath+"/getCPUSN.sh");
    		
			Process p = Runtime.getRuntime().exec("sh "+shellPath+"/getCPUSN.sh");
			BufferedReader input = new BufferedReader(new InputStreamReader(
			        p.getInputStream()));
			String line;
			while ((line = input.readLine()) != null) {
				
				System.out.println("line==:"+line);
				
				  if (line.indexOf("ID:") > 0) {
	                    line = line.substring(line.indexOf(":")+2);
	                }
			    result += line;
			}
			input.close();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		printUser();
		System.out.println("CPU_SN = " +result);
		
		//System.out.println("CPU_SN2 = " +getCpu());
		//result = getCpu();
		HardWareUtils.getCPUSN = result;
		return result;
	}

	/**
     * 获取MAC地址
     */
    public static String getMac() {
        String result = "";
        try {
 
            Process process = Runtime.getRuntime().exec("ipconfig /all");
 
            InputStreamReader ir = new InputStreamReader(
                    process.getInputStream());
 
            LineNumberReader input = new LineNumberReader(ir);
 
            String line;
 
            while ((line = input.readLine()) != null)
 
                if (line.indexOf("Physical Address") > 0) {
 
                    String MACAddr = line.substring(line.indexOf("-") - 2);
 
                    result = MACAddr;
 
                }
 
        } catch (java.io.IOException e) {
 
            System.err.println("IOException " + e.getMessage());
 
        }
        return result;
    }
    public static boolean isWin(){
    	boolean isWin = false;
    	String os = System.getProperty("os.name");  
    	if(os.toLowerCase().startsWith("win")){  
    	  isWin = true;
    	}
    	return isWin;
    }
    
    public static String getAbsolutePathByClass(){
	    String webPath = new HardWareUtils().getClass().getResource("/").getPath().replaceAll("^\\/", "");

	    String fix = File.separator + "WEB-INF" + File.separator + "classes" + File.separator;
	    //webPath = webPath.substring(0, webPath.length() - fix.length());

	    webPath = webPath.replaceAll("%20", " ");

	    webPath = File.separator + webPath ;//+ File.separator;

	    return webPath;
	  }
    public static String getLibDir(){
	    String webPath = new HardWareUtils().getClass().getResource("/").getPath().replaceAll("^\\/", "");

	    String fix = File.separator + "WEB-INF" + File.separator + "classes" + File.separator;
	    webPath = webPath.substring(0, webPath.length() - fix.length());

	    webPath = webPath.replaceAll("%20", " ");

	    webPath = File.separator + webPath + File.separator + "WEB-INF" + File.separator
	    	+"lib"+ File.separator ;

	    return webPath;
	  }
 
 
    public static String getCpu(){
    	Process process = null;  
        List<String> processList = new ArrayList<String>();
        System.out.println("获取cpu序列号开始!");
        
        try {  
        	System.out.println("执行获取cpu序列号shell命令开始!");
        	process = Runtime.getRuntime().exec("sudo dmidecode -t processor | grep 'ID' | head -n 1");  
        	System.out.println("执行获取cpu序列号shell命令结束!");
            BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
            String line = "";  
            while ((line = input.readLine()) != null) {  
            	System.out.println("获取cpu序列号line=:"+line);
                processList.add(line);  
            }  
            input.close();  
        } catch (IOException e) {  
            e.printStackTrace();  
        }  
  
       if(null!=processList && processList.size()>=1){
    	   return processList.get(0);
       }else{
    	   System.out.println("获取cpu序列号为空!");
    	   return null;   
       }
        
    }
    
    public static String getSysBoard(){
    	Process process = null;  
        List<String> processList = new ArrayList<String>();  
        System.out.println("获取主板序列号开始!");
        try {  
        	System.out.println("执行获取主板序列号shell命令开始!");
            process = Runtime.getRuntime().exec("sudo dmidecode -s baseboard-serial-number|tail -n 1");  
        	System.out.println("执行获取主板序列号shell命令结束!");
            BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
            String line = "";  
            while ((line = input.readLine()) != null) {  
            	System.out.println("获取主板序列号line=:"+line);
                processList.add(line);  
            }  
            input.close();  
        } catch (IOException e) {  
            e.printStackTrace();  
        }  
  
       if(null!=processList && processList.size()>=1){
    	   return processList.get(0);
       }else{
    		System.out.println("获取主板序列号为空!");
    	   return null;   
       }
        
    }
    
    
    
    
    
    
    public static void main(String[] args) {
    	
        System.out.println("CPU  SN:" + HardWareUtils.getCPUSerial());
        System.out.println("主板  SN:" + HardWareUtils.getMotherboardSN());
        System.out.println("C盘   SN:" + HardWareUtils.getHardDiskSN("c"));
        System.out.println("MAC  SN:" + HardWareUtils.getMac());
    }
 
}
