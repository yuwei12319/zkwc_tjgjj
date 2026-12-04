/**
 * 
 */
package com.greenplum.mask.dbtodb.output;

import java.io.PipedInputStream;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import com.greenplum.mask.dbtodb.PostgreSQLMaskThread;

/**
 * insert 方式脱敏线程。用BlockingQueue方式导出到导入(入库)线程。(BlockingQueue内存消耗较大, 可换为
 * PipedOutputStream, 也可以支持部分copyIn)。
 * @author Charles Young
 */
public class InsertMaskThread extends PostgreSQLMaskThread {

    // 阻塞队列
	private BlockingQueue<String> blockingQueue;

	// 是否插入结束
	private AtomicBoolean insertFinish;

	/**
	 * @param inputStream 数据库导出到脱敏线程管道流
	 * @param blockingQueue 脱敏线程导入到数据库阻塞队列
	 * @param databasecharacter 数据库字符集
	 * @throws Exception 
	 */
	public InsertMaskThread(PipedInputStream inputStream, BlockingQueue<String> blockingQueue, AtomicBoolean insertFinish,String databasecharacter) throws Exception {
		super(inputStream,databasecharacter);
		this.blockingQueue = blockingQueue;
		this.insertFinish = insertFinish;
	}

	/**
	 * 导入数据库
	 */
	@Override
	public void writetoPg(String line) {
		try {
			blockingQueue.put(line);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

    /**
     * 设置完成标记
     */
	@Override
	public void closeOutput() {
		// blockingQueue.clear();
		insertFinish.set(true);
	}

}
