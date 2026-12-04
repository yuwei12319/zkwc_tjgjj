package com.greenplum.advanced_copy.disruptor;



import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.UnsupportedEncodingException;
import java.io.Writer;

import com.lmax.disruptor.EventHandler;



/**
 * @author Administrator
 */
public class StringEventHandler implements EventHandler<StringEvent>{

	Writer writer = null;
	
	public StringEventHandler(int i){
		try {
			String file_name = "c:\\target"+i+".txt";
			this.writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file_name), "UTF-8"));
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} 
	}
	//MNUMCHRD09 MNUMCHRD09 = new MNUMCHRD09();
	String splitChar=",";
	public void onEvent(StringEvent event, long sequence, boolean endOfBatch)
			throws Exception {
		String line = event.getValue();
    	String[] temp = line.split(splitChar);
    	
    	for(int j=0;j<temp.length;j++){
    		if(j==0){
    			//
    			try {
    				//writer.write(MNUMCHRD09.encrypt(temp[j]));
    				
				} catch (Exception e) {
					e.printStackTrace();
				}
    		}
    		else{
    			//fw.append(temp[j]);
    			writer.write(temp[j]);
    		}
    		if(j!=temp.length-1){
    			//fw.append(splitChar);
    			writer.write(splitChar);
    		}
    		
    	}
    	//writer.write(line);
    	writer.append("\r\n");
		//writer.write(event.getValue()+"\r\n");
		//System.out.println("value="+event.getValue());
    	//writer.flush();
	}

}
