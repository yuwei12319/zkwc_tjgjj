package com.zhhr;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class MemoryHog {

    private static final AtomicLong sequence = new AtomicLong(0);

    public static long getNextNumber() {
        return sequence.incrementAndGet(); // 每次调用都会生成一个新的唯一数字
    }

    public static void main(String[] args){

        ExecutorService executor = Executors.newFixedThreadPool(5); // 创建固定大小的线程池
        for (int i = 0; i < 10; i++) {
            executor.execute(new MyTask()); // 提交任务到线程池
        }
        executor.shutdown(); // 关闭线程池，不再接受新任务，等待已提交的任务完成后再关闭线程池中的所有线程。


        UUID uuid = UUID.randomUUID();
        long uniqueNumber = uuid.getLeastSignificantBits(); // 获取其中一个长整型唯一值
        System.out.println("Unique Number: " + uniqueNumber);

        System.out.println("**".length());
        System.out.println("---".length());


        Date now = new Date(); // 获取当前日期和时间
        long timestamp = now.getTime(); // 获取当前时间的毫秒表示
        System.out.println("当前时间的毫秒表示: " + timestamp);

        int n = 10000;  // 上限值
        int randomNumber = (int) (Math.random() * n);


       // int j = Integer.parseInt(args[0]);
        int j =100;
        List<byte[]> list = new ArrayList<>();
        int i=0;
        /* while(true){
             i++;
             byte[] b = new byte[1048576*100];//??η???100MB???
             list.add(b);
             try {
                 Thread.sleep(1*1000);
             } catch (InterruptedException e) {
                 e.printStackTrace();
             }
             System.out.println("--------i------"+i);
             if(i==j){
                 break;
             }
         }*/

         //System.out.println("--------adfadsf------");
    }

    static class MyTask implements Runnable {
        public void run() {
            // 在这里写你的线程任务
            System.out.println("Thread is running: " + Thread.currentThread().getName());
            // 获取指定范围内的随机整数
            int min = 1000;  // 最小值
            int max = 10000;  // 最大值
            int endRandomNumber = min + (int) (Math.random() * (max - min + 1));
            int n = 1000;  // 上限值
            int FrontRandomNumber = (int) (Math.random() * n);
            Date now = new Date(); // 获取当前日期和时间
            long timestamp = now.getTime(); // 获取当前时间的毫秒表示
            System.out.println(Thread.currentThread().getName()+"当前时间的毫秒表示: " +FrontRandomNumber+"|"+timestamp+"|"+endRandomNumber);
        }
    }
}
