package com.file.importtodb.hive_xh.out;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.text.ParseException;

import org.apache.hadoop.fs.FSDataOutputStream;



public class TextOuter  extends HdfsOuter {
	private FSDataOutputStream writer;
	public TextOuter(FSDataOutputStream writer){
		this.writer = writer;
	}
	
	@Override
	public void close() throws IOException {
		this.writer.close();
		
	}

	@Override
	public void flush() throws IOException {
		this.writer.flush();
		
	}

	@Override
	public long writer(String line, long row) throws IOException,
			UnsupportedEncodingException, ParseException, ParseException {
		String line_temp = line+ "\n";
		writer.write(line_temp.getBytes("UTF-8"));
		return row;
	}

}
