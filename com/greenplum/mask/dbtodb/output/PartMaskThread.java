/**
 * 
 */
package com.greenplum.mask.dbtodb.output;

import java.io.PipedInputStream;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import com.greenplum.mask.dbtodb.PostgreSQLMaskThread;

/**
 * 分段 copy from stdin 方式脱敏线程。用BlockingQueue方式导出到导入(入库)线程。(BlockingQueue内存消耗较大, 可换为
 * 建议替换为 PipedOutputStream)。
 * @author Charles Young
 */
public class PartMaskThread extends PostgreSQLMaskThread {

    // 阻塞队列
	private BlockingQueue<String> blockingQueue;

	// 插入完成
	private AtomicBoolean insertFinish;

	/**
	 * @param in 数据库导出到脱敏线程管道流
     * @param blockingQueue 脱敏线程导入到数据库阻塞队列
	 * @throws Exception 
	 */
	public PartMaskThread(PipedInputStream in, BlockingQueue<String> blockingQueue, AtomicBoolean insertFinish,String databasecharacter) throws Exception {
		super(in,databasecharacter);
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
		insertFinish.set(true);
	}

}
