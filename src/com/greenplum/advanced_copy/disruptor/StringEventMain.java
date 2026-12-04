package com.greenplum.advanced_copy.disruptor;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.YieldingWaitStrategy;
import com.lmax.disruptor.dsl.Disruptor;
import com.lmax.disruptor.dsl.ProducerType;

public class StringEventMain {

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		
		// Executor that will be used to construct new threads for consumers 
		ExecutorService executor = Executors.newCachedThreadPool();
        
        // The factory for the event 
        StringEventFactory factory = new StringEventFactory();
        
        // Specify the size of the ring buffer, must be power of 2.
        int ringBufferSize  = 2 * 1024 * 1024;
        
        // Construct the Disruptor 
        Disruptor<StringEvent> disruptor = new Disruptor<StringEvent>(factory,ringBufferSize ,executor,ProducerType.SINGLE,new YieldingWaitStrategy());
        
        
        // Connect the handler       
        // disruptor.handleEventsWith(new StringEventHandler(2));
        //StringEventHandler[] StringEventHandlers = {new StringEventHandler(1),new StringEventHandler(2)}; 
        // disruptor.handleEventsWith(StringEventHandlers);
       // String filePath="C:\\";
       disruptor.handleEventsWithWorkerPool(new WorkEventHandler("C:\\target1.txt"),new WorkEventHandler("C:\\target2.txt"));
        // Start the Disruptor, starts all threads running 
        disruptor.start();
        
        
        
        
        
        // Get the ring buffer from the Disruptor to be used for publishing. 
        RingBuffer<StringEvent> ringBuffer = disruptor.getRingBuffer(); 
 
        StringEventProducer producer = new StringEventProducer(ringBuffer); 
 
//        ByteBuffer bb = ByteBuffer.allocate(8);
//        for (long l = 0; true; l++) { 
//            bb.putLong(0, l); 
//            producer.onData(bb); 
//            //Thread.sleep(1000); 
//        } 
        long start = System.currentTimeMillis();
		try {
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(new File("c:\\resource.txt")));
			BufferedReader reader  = new BufferedReader(new InputStreamReader(bis, "UTF-8"), 20 * 1024 * 1024);//20M
			String line = "";
			int i=0;
			long test_start = System.currentTimeMillis();
			while((line = reader.readLine()) != null){
				 producer.onData(line); 
				 i++;
				 if(i==10000000){
					 long test_end = System.currentTimeMillis();
					 System.out.println("1kw耗时 ="+(test_end-test_start)/1000+"s");
				 }
			}
			
		} catch (Exception e) {
			e.printStackTrace();
		}
	
		disruptor.shutdown();
		//if(disruptor.)
		executor.shutdown();
        while(true){
        	if(executor.isShutdown()){
        		break;
        	}
        	try {
				Thread.sleep(100);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
        }
        long end = System.currentTimeMillis();
        System.out.println("time:"+((end-start)/1000));
        
    } 

}
