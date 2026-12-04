/**
 * 
 */
package com.postgresql.mask.copy.output;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.Writer;

import com.postgresql.mask.copy.PostgreSQLMaskThread;


/**
 * CopyIn方式脱敏线程。用PipedOutputStream方式导出到导入(入库)线程。整体copyIn。
 * @author Charles Young
 */
public class CopyInMaskThread extends PostgreSQLMaskThread {

	private final BufferedWriter bufferedWriter;
	
	/**
	 * 构造函数
	 * @param pipedInputStream 数据库导出到脱敏线程管道流
	 * @param pipedOutputStream 脱敏线程导入到数据库管道流
	 * @throws Exception 
	 */
	public CopyInMaskThread(PipedInputStream pipedInputStream, PipedOutputStream pipedOutputStream,String databasecharacter,String delimiter) throws Exception {
		super(pipedInputStream,databasecharacter,delimiter);
		this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(pipedOutputStream,databasecharacter));
	}

	/**
	 * 构造函数
	 * @param pipedInputStream 数据库导出到脱敏线程管道流
	 * @param writer 脱敏线程导入到数据库Writer
	 * @throws Exception 
	 */
	public CopyInMaskThread(PipedInputStream pipedInputStream, Writer writer,String databasecharacter,String delimiter) throws Exception {
		super(pipedInputStream,databasecharacter,delimiter);
		this.bufferedWriter = new BufferedWriter(writer);
	}

	/**
	 * 导入数据库
	 */
	@Override
	public void writetoPg(String line) {
		try {
			bufferedWriter.write(line);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	/**
	 * 关闭数据库
	 */
	public void closeOutput() {
		try {
			bufferedWriter.close();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

}
