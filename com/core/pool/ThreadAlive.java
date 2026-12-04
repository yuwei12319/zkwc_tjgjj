package com.core.pool;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;



public class ThreadAlive extends Thread{
	
	public void run() {
	      for (int i = 0; i < 10; i++) {
	         printMsg();
	      }
	   }
	 
	   public void printMsg() {
	      Thread t = Thread.currentThread();
	      String name = t.getName();
	      System.out.println("name=" + name);
	   }
	 
	   public static void main(String[] args) {
//		   ThreadAlive tt = new ThreadAlive();
//	      tt.setName("Thread");
//	      System.out.println("before start(), tt.isAlive()=" + tt.isAlive());
//	      tt.start();
//	      System.out.println("just after start(), tt.isAlive()=" + tt.isAlive());
//	      for (int i = 0; i < 10; i++) {
//	         tt.printMsg();
//	      }
//	      System.out.println("The end of main(), tt.isAlive()=" + tt.isAlive());
		   //
//		   String name = ManagementFactory.getThreadMXBean();
//		   System.out.println(name); 
		   
		   
		   ThreadMXBean tmx = ManagementFactory.getThreadMXBean();
		   long [] all = tmx.getAllThreadIds();
		   for(int i=0;i<all.length;i++){
			   ThreadInfo info = tmx.getThreadInfo(all[i]);
			    System.out.println(i);
			    System.out.println(info.getThreadName()); 
		        System.out.println(info.getThreadState()); 
			    
		   }
//
		   String name = ManagementFactory.getRuntimeMXBean().getName();
		   // get pid  
		   String pid = name.split("@")[0];  
		   System.out.println("进程pid="+pid);  
		   
		   //
		   MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
		   MemoryUsage memoryUsage = memoryMXBean.getHeapMemoryUsage(); //椎内存使用情况
		   tmx.getThreadCount();
		   
		   long totalMemorySize = memoryUsage.getInit(); //初始的总内存
		   System.out.println("初始的总内存="+totalMemorySize);
		   long maxMemorySize = memoryUsage.getMax(); //最大可用内存
		   System.out.println("最大可用内存="+maxMemorySize);
		   long usedMemorySize = memoryUsage.getUsed(); //已使用的内存
		   System.out.println("已使用的内存="+usedMemorySize);
		   
		   
	   }

}
