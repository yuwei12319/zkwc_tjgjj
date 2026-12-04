/**
 * 
 */
package com.greenplum.mask.dbtodb.output;

import java.io.CharArrayReader;
import java.io.CharArrayWriter;
import java.io.IOException;
import java.io.Reader;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;

import com.greenplum.mask.dbtodb.PostgreSQLDatabase;

/**
 * 分批 copy from stdin 方式导入到数据库
 * @author Charles Young
 */
public class PartCopyInPg implements Runnable {

    // 数据库连接
	private final PostgreSQLDatabase psqldb;

	// 导入阻塞队列, 建议替换为PipedInputStream, 减少内存消耗
	private final BlockingQueue<String> blockingQueue;

	// 标记脱敏完成
	private AtomicBoolean maskFinish = new AtomicBoolean(false);

	// 表格名
	private String tableName;

	// 分隔符
	private String delimiter;

	// 每次小批量跳过的错误数
	private int skipRowCount = 10;

	// 每次分段提交, 批量提交的数目
	private int sectionLineCount;

	// 分段提交的缓存buffer大小, 用于创建输入输出流
	private int sectionBufferSize;

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public void setDelimiter(String delimiter) {
		this.delimiter = delimiter;
	}

	public void setSkipRowCount(int skip) {
		this.skipRowCount = skip;
	}

	public void setSectionLineCount(int sectionLineCount) {
		this.sectionLineCount = sectionLineCount;
	}

	public void setSectionBufferSize(int sectionBufferSize) {
		this.sectionBufferSize = sectionBufferSize;
	}

	/**
	 * 分段copy from stdin
	 * @param psqldb 数据库连接
	 * @param blockingQueue 阻塞队列
	 * @param maskFinish 记录标记完成
	 */
	public PartCopyInPg(PostgreSQLDatabase psqldb, BlockingQueue<String> blockingQueue, AtomicBoolean maskFinish) {
		this.psqldb = psqldb;
		this.blockingQueue = blockingQueue;
		this.maskFinish = maskFinish;
	}

	/**
	 * 生成sql语句
	 * @return
	 */
	private String getCopyCommand() {
		StringBuilder contents = new StringBuilder(500);
		contents.append("COPY ");
		contents.append(tableName);
		contents.append(" FROM STDIN WITH DELIMITER '");
		contents.append(delimiter);
		contents.append("'");
		contents.append(" LOG ERRORS INTO err_yuw ");
		contents.append("SEGMENT REJECT LIMIT ");
		contents.append(skipRowCount);
		contents.append(" ROWS");
//		System.out.println(contents.toString());
		return contents.toString();
	}

	/**
	 * 小批量copy from stdin
	 * @param copyManager
	 * @param reader
	 * @return
	 */
	private long partCopyIn(CopyManager copyManager, Reader reader) {
		long count = 0;
		try {
			count = copyManager.copyIn(getCopyCommand(), reader, 65536);
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} finally {
			try {
				reader.close();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		return count;
	}

	/**
	 * 导入线程。
	 */
	@Override
	public void run() {
		CopyManager copyManager = null;
		BaseConnection connection = null;

		SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss.SSS");
		System.out.println(sdf.format(new Date()) + ": begin copy in.");

		// 新建一个临时的Writer, 或者InputStream缓存数据。
		CharArrayWriter arrayWriter = new CharArrayWriter(sectionBufferSize);
		try {
			connection =  (BaseConnection) psqldb.getConnection();
			copyManager = new CopyManager(connection);
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		int cln = 0; // current line number.
		int clc = 0; // copy line count.
		try {
			String line;
			CharArrayReader arrayReader;
			while (!maskFinish.get()) {
				line =  blockingQueue.take();
				arrayWriter.write(line);
				// 当到达批量提交的数目, 则批量提交
				if (++cln == sectionLineCount) {
					cln = 0;
//					System.out.println(arrayWriter.size());
					System.out.println(sdf.format(new Date()) + ": prepare cp in: " + cln);
					arrayReader = new CharArrayReader(arrayWriter.toCharArray());
					// 批量提交Writer或者InputStream里面当数据。
					clc += partCopyIn(copyManager, arrayReader);
					System.out.println(sdf.format(new Date()) + ": copyed: " + clc);
//					arrayWriter.close();
					arrayWriter.reset();
					System.out.println(arrayWriter.size());
				}
			}
	
			if (cln != 0) {
				arrayReader = new CharArrayReader(arrayWriter.toCharArray());
				clc += partCopyIn(copyManager, arrayReader);
			}
				
			System.out.println(sdf.format(new Date()) + ": copy in pg: " + clc);
		} catch (InterruptedException e) {
			// TODO: handle exception
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

	}
}
