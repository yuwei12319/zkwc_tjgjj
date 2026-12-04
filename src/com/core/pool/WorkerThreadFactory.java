package com.core.pool;

import java.util.concurrent.ThreadFactory;

public class WorkerThreadFactory implements ThreadFactory{

	private String pool_name;
	
	public WorkerThreadFactory(String pool_name){
		this.setPool_name(pool_name);
	}
	
	@Override
	public Thread newThread(Runnable r) {
		Thread t = new Thread(r);  
	    //t.setPriority(Thread.MAX_PRIORITY);//优先级
		t.setName(this.pool_name);
	    return t;  
	}


	public String getPool_name() {
		return pool_name;
	}


	public void setPool_name(String pool_name) {
		this.pool_name = pool_name;
	}

}
