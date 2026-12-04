package com.file.importtodb.hive_xh.out;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.text.ParseException;


public abstract class HdfsOuter{
	
	
	public abstract long writer(String line,long row)throws IOException,UnsupportedEncodingException,ParseException, ParseException;
	
	public abstract void flush()throws IOException;
	
	public abstract void close()throws IOException ;
	
}
