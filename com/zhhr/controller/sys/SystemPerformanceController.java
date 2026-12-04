package com.zhhr.controller.sys;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.DecimalFormat;
import java.util.Hashtable;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;
import org.hyperic.sigar.CpuInfo;
import org.hyperic.sigar.CpuPerc;
import org.hyperic.sigar.FileSystem;
import org.hyperic.sigar.FileSystemUsage;
import org.hyperic.sigar.Mem;
import org.hyperic.sigar.NetInterfaceStat;
import org.hyperic.sigar.Sigar;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.zhhr.controller.BaseController;

@Controller
@RequestMapping("/system/performance")
public class SystemPerformanceController extends BaseController {
	
	public static Logger logger = Logger.getLogger(SystemPerformanceController.class);

	private static final long serialVersionUID = 1L;
	private static  Hashtable<String, Long[]> ht = new Hashtable<String, Long[]>();
		
	/**
	 * 查询cpu使用率
	 * 
	 */
	@RequestMapping("/cpu") 
	@ResponseBody
	public Double[] cpu() {
		Double[] d = new Double[20];

    	try {
    		DecimalFormat df = new DecimalFormat("######0.00"); 
			Sigar sigar = new Sigar();
			CpuPerc cpuList[] = null;
			CpuInfo infos[] = sigar.getCpuInfoList();
			int n = infos.length;
			
			for(int j=0;j<d.length;j++){
				double dd = 0;
				sigar = new Sigar();
				cpuList = sigar.getCpuPercList();
				for (int i = 0; i < n; i++)
				{// 不管是单块CPU还是多CPU都适用
					dd +=cpuList[i].getCombined();
				}
				
				if(dd>0 && n>=1){
					d[j] = Double.parseDouble(df.format(dd/n*100));	
				}else{
					d[j] = 0.0;
				}
				
			}
		} catch (Exception e) {
			logger.error("查询cpu使用率异常："+e);
			e.printStackTrace();
		}
    
		return d;
	}	
	
	/**
	 * 查询内存使用率
	 * 
	 */
	@RequestMapping("/memory") 
	@ResponseBody
	public Double[] memory() {
		Double[] d = new Double[7];

    	try {
    		DecimalFormat df = new DecimalFormat("######0.00"); 
    		Sigar sigar = new Sigar();
    		Mem mem = sigar.getMem();
    		 // 内存总量
    		long total = mem.getTotal() / 1024L;
//    		System.out.println("内存总量:    " + mem.getTotal() / 1024L + "K av");
    		// 当前内存使用量
//    		System.out.println("当前内存使用量:    " + mem.getUsed() / 1024L + "G used");
			
			for(int j=0;j<d.length;j++){
				sigar = new Sigar();
				long use = sigar.getMem().getUsed() / 1024L;
				
				if(use>0 && total>=1){
					d[j] = Double.parseDouble(df.format(use * 1.0/total*100));
				}else{
					d[j] = 0.0;
				}
				
			}
		} catch (Exception e) {
			logger.error("查询内存使用率异常："+e);
			e.printStackTrace();
		}
    
		return d;
	}	
	
	
	@RequestMapping("/diskRead") 
	@ResponseBody
	public Double[] diskRead2(){
		Double[] d = new Double[10];
		DecimalFormat df = new DecimalFormat("######0.00"); 
		for(int i=0;i<d.length;i++){
			if(i>0){
				
				try {
					TimeUnit.MILLISECONDS.sleep(200);//200毫秒
				} catch (InterruptedException e) {
					logger.error(e);
				}  
			}
			try{
				String data = getIOData();
				data = data.split(":")[0];
				data = df.format(Double.parseDouble(data));
				d[i] = Double.parseDouble(data);	
			}catch(Exception e){
				logger.error("硬盘读取异常："+e);
				e.printStackTrace();
			}
			
		}
		return d;
	}
	/**
	 * 磁盘读出数据大小
	 * 该方法不再使用
	 */
	@RequestMapping("/diskRead2") 
	@ResponseBody
	public Long[] diskRead() {
		Long[] d = new Long[10];
		Long[] d2 = new Long[10];

    	try {
			Sigar sigar = new Sigar();
			FileSystem fslist[] = sigar.getFileSystemList();
			
			if(null != fslist && fslist.length>=1){
		        
			int n = fslist.length;
			
			for(int j=0;j<d.length;j++){
				long diskReads = 0;
				sigar = new Sigar();
				fslist = sigar.getFileSystemList();
				for (int i = 0; i < n; i++)
				{
					FileSystem fs = fslist[i];
					FileSystemUsage usage = null;
		            usage = sigar.getFileSystemUsage(fs.getDirName());
		            diskReads += usage.getDiskReads();
				}
				d[j] = diskReads;
			}
			TimeUnit.SECONDS.sleep(1);  
			
			for(int j=0;j<d.length;j++){
				long diskReads = 0;
				sigar = new Sigar();
				fslist = sigar.getFileSystemList();
				for (int i = 0; i < n; i++)
				{
					FileSystem fs = fslist[i];
					FileSystemUsage usage = null;
		            usage = sigar.getFileSystemUsage(fs.getDirName());
		            diskReads += usage.getDiskReads();
				}
				d2[j] = diskReads;
			}
	        for(int i=0;i<d.length;i++){
	        	d[i] = d[i] - d2[i];
	        }
	        
			}else{
				logger.error("fslist为空！");
				
			}
	        
		} catch (Exception e) {
			logger.error("磁盘读出数据异常："+e);
			e.printStackTrace();
		}
    
		return d;
	}	
	
	@RequestMapping("/diskWrite") 
	@ResponseBody
	public Double[] diskWrite2(){
		Double[] d = new Double[10];
		DecimalFormat df = new DecimalFormat("######0.00"); 
		for(int i=0;i<d.length;i++){
			if(i>0){
				
				try {
					TimeUnit.MILLISECONDS.sleep(200);//200毫秒
				} catch (InterruptedException e) {
					logger.info(e.getMessage());
				}  
			}
			try {
			String data = getIOData();
			data = data.split(":")[1];
			data = df.format(Double.parseDouble(data));
			d[i] = Double.parseDouble(data);
			}catch(Exception e){
				e.printStackTrace();
				logger.error("磁盘写入数据异常："+e);
			}
		}
		return d;
	}
	
	/**
	 * 磁盘写入数据大小
	 * 该方法不再使用
	 */
	@RequestMapping("/diskWrite2") 
	@ResponseBody
	public Long[] diskWrite() {
		Long[] d = new Long[10];

    	try {
			Sigar sigar = new Sigar();
			FileSystem fslist[] = sigar.getFileSystemList();
			if(null != fslist && fslist.length>=1){
			int n = fslist.length;
			
			for(int j=0;j<d.length;j++){
				long diskWrite = 0;
				sigar = new Sigar();
				fslist = sigar.getFileSystemList();
				for (int i = 0; i < n; i++)
				{
					FileSystem fs = fslist[i];
					FileSystemUsage usage = null;
		            usage = sigar.getFileSystemUsage(fs.getDirName());
		            diskWrite += usage.getDiskWrites();
				}
				d[j] = diskWrite;
			}
			}else{
				logger.error("fslist为空！");
			}
		} catch (Exception e) {
			logger.error("磁盘写入数据大小异常："+e);
			e.printStackTrace();
		}
    
		return d;
	}	
	
	/**
	 * 网络发送字节
	 * 
	 */
	@RequestMapping("/netSend") 
	@ResponseBody
	public Long[] netSend() {
		Long[] d = new Long[10];

    	try {
			Sigar sigar = new Sigar();
			String ifNames[] = sigar.getNetInterfaceList();
			if(null != ifNames && ifNames.length>=1){
			int n = ifNames.length;
			
			for(int j=0;j<d.length;j++){
				long txByte = 0;
				sigar = new Sigar();
				
				for (int i = 0; i < n; i++)
				{
					String name = ifNames[i];
		            NetInterfaceStat ifstat = sigar.getNetInterfaceStat(name);
		            txByte += ifstat.getTxBytes();
				}
				d[j] = txByte/1024L;
			}
			}else{
				logger.error("ifNames为空！");
			}
		} catch (Exception e) {
			logger.error("网络发送字节异常："+e);
			e.printStackTrace();
		}
    
		return d;
	}	
	
	/**
	 * 网络结收字节
	 * 
	 */
	@RequestMapping("/netRecive") 
	@ResponseBody
	public Long[] netRecive() {
		Long[] d = new Long[10];

    	try {
			Sigar sigar = new Sigar();
			String ifNames[] = sigar.getNetInterfaceList();
			if(null != ifNames && ifNames.length>=1){
			int n = ifNames.length;
			
			for(int j=0;j<d.length;j++){
				long rxByte = 0;
				sigar = new Sigar();
				
				for (int i = 0; i < n; i++)
				{
					String name = ifNames[i];
		            NetInterfaceStat ifstat = sigar.getNetInterfaceStat(name);
		            rxByte += ifstat.getRxBytes();
				}
				d[j] = rxByte/1024L;
			}
			}else{
				logger.error("ifNames为空！");
			}
		} catch (Exception e) {
			logger.error("网络结收字节异常："+e);
			e.printStackTrace();
		}
    
		return d;
	}	
	
	
	public static void main(String[] args) throws InterruptedException {
//		SystemPerformanceController sp = new SystemPerformanceController();
//		//sp.CountDown(30);
//		Double[] l=sp.diskRead2();
//		for(double ll :l)
//			System.out.println(ll);
		
		double dd  =0.0000000000001;
		
		int n =1;

		DecimalFormat df = new DecimalFormat("######0.00"); 
		String aa = df.format(dd/n*100);

		System.out.println(aa);
		
		 Double.parseDouble(aa);

		
	}
	
	 /**获取IO 数据
     * @return
     */
    public  String getIOData() {
    	String result = "";
    	Double rd=0d, wd=0d;
    	try {
			Process p = Runtime.getRuntime().exec("iostat -d -k ");
			BufferedReader input = new BufferedReader(new InputStreamReader(
			        p.getInputStream()));
			String line;
			int k = 0,i = 0;
			while ((line = input.readLine()) != null) {
				String []arry0 = line.split("\\s+");
				if("Device:".equalsIgnoreCase(arry0[0])){
					k = 1;
					continue;
				}
				if(k > 0 && arry0.length>3){
					rd += Double.parseDouble(arry0[2]);
					wd += Double.parseDouble(arry0[3]);
					i++;
				}
			}
			result = rd +":" +wd;
			input.close();
		} catch (IOException e) {
			
			logger.error("获取IO 数据异常："+e);
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return result;
	}
	  
	
}
