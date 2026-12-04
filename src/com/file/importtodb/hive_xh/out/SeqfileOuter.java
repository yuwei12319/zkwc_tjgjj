package com.file.importtodb.hive_xh.out;

import java.io.IOException;

import org.apache.hadoop.io.IOUtils;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.io.SequenceFile.Writer;

/**
 *  写Seqfile格式的文件
 *  目前仅支持 基本类型，map,array,和map与array 的嵌套类型
 * @author wm
 * @date  2017-06-13
 */
public class SeqfileOuter extends HdfsOuter {
	private Writer writer;
	private LongWritable key;
	private Text value;

	public SeqfileOuter(Writer writer,LongWritable key,Text value) {
		 this.writer  =writer;
		 this.key = key;
		 this.value =value;
	}

	@Override
	public long writer(String line, long row) throws IOException {
		key.set(row);
		value.set(line);
		writer.append(key, value);
		
		return row;

	}

	@Override
	public void close() throws IOException {

		IOUtils.closeStream(writer);
	}

	@Override
	public void flush() throws IOException {

		writer.hflush();
	}
}