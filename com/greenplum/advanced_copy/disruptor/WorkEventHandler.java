package com.greenplum.advanced_copy.disruptor;

import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.UnsupportedEncodingException;
import java.io.Writer;

import com.lmax.disruptor.WorkHandler;

public class WorkEventHandler implements WorkHandler<StringEvent>{

	
	Writer writer = null;
	public WorkEventHandler(String file_path){
		try {
			this.writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file_path), "UTF-8"));
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		} 
	}
	public void onEvent(StringEvent event) throws Exception {
		//System.out.println("=============handle==============="+event.getValue());
		writer.write(event.getValue()+"\r\n");
		//writer.flush();
	}

}
