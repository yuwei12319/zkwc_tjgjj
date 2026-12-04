/**
 * 
 */
package com.postgresql.mask.copy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PipedInputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.utils.Helper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * 脱敏线程
 * @author Charles Young
 *
 */
public abstract class PostgreSQLMaskThread implements Runnable {
	
	Logger logger = Logger.getLogger(PostgreSQLMaskThread.class);
	// 模拟脱敏(不脱敏)
	public boolean isPseudo = false;

	// 控制脱敏结束
	private AtomicBoolean isFinish = new AtomicBoolean(false);

	// 读buffered
	private final BufferedReader bufferedReader;

	// 行分割符 '\n'
	private String lineSeparator;
	
	//分隔符
	private String delimiter;
	// 数据库字段名
	private String[] columns;

	// 数据库字段类型
	private int[] columnTypes;

	// 脱敏函数对应关系
	private Map<String, String> maskMethodPairs;

	// 脱敏实例池, 不应小于脱敏线程数
	private Map<String, JavaClassReaderInterface[]> maskPool;

	// 已使用脱敏实例位置
	private int maskPoolMark = 0;
	
	private Task task;
	
	private TableTask tableTask;
	
	
	public Task getTask() {
		return task;
	}

	public void setTask(Task task) {
		this.task = task;
	}

	public TableTask getTableTask() {
		return tableTask;
	}

	public void setTableTask(TableTask tableTask) {
		this.tableTask = tableTask;
	}

	{
		// postgresql \r\n, \n 都可以代表行结束。
		lineSeparator = "\n";
	}

	public void setColumns(String[] columns) {
		this.columns = columns;
	}

	public void setColumnTypes(int[] columnTypes) {
		this.columnTypes = columnTypes;
	}

	// 设置脱敏方法对
	public void setMaskMethodPairs(Map<String, String> maskMethodPairs) {
		this.maskMethodPairs = maskMethodPairs;
	}

	// 设置脱敏实例池
	public void setMaskPool(Map<String, JavaClassReaderInterface[]> methodPool) {
		this.maskPool = methodPool;
	}

	// 控制脱敏结束
	public void finish() {
		isFinish.set(true);
	}

	public PostgreSQLMaskThread(PipedInputStream in,String databasecharacter,String delimiter) throws Exception {
		this.bufferedReader = new BufferedReader(new InputStreamReader(in,databasecharacter));
		this.delimiter = delimiter;
	}

	public void run() {
		try {
			/* 因为多线程会增加并发，所以重新new一份rowMask */
			RowMasking rowMasking = new RowMasking(columns, columnTypes, getMaskMethodMap());

			int i = 0;
			Date dt = new Date();
			Date odt = dt;
			String line = null;
			// 当输入已经读完(即: bufferReader.readLine = null), 并且写入已经结束 (即: isFinish为True)
			while ((line = bufferedReader.readLine()) != null || !isFinish.get()) {
				if (line == null) {
					// 说明输入还没准备好，短暂等待
					Thread.sleep(1);
					continue;
				}
				// 是否模拟脱敏或者真实脱敏, isPseudo默认为false, 即真实脱敏
				if (isPseudo) {
					pseudo(line);
				} else {
				    // 脱敏
					line = rowMasking.mask(line,delimiter);
				}
				// 将脱敏结果写入postgreql
				writetoPg(line + lineSeparator);
				// 每隔100w 打印处理时间
				if (i++%1000000 == 1) {
					Date ndt = new Date();
					logger.info((i-2) + ": " + (ndt.getTime() - dt.getTime())
							+ " " + (ndt.getTime() - odt.getTime())/1000.0);
					dt = ndt;
				} else {
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
		} catch (InterruptedException e) {
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
		} finally {
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss.SSS");
			logger.info(">>>>>>>>>>>>>>>>>"+sdf.format(new Date()) + ": "
					+ Thread.currentThread().getName() + "<<<<<<<<<<<<<结束");
		}
	}

	/**
	 * 取一组脱敏实例，生成脱敏字段和脱敏方法map。
	 * @return
	 */
	public synchronized Map<String, JavaClassReaderInterface> getMaskMethodMap() {
		Map<String, JavaClassReaderInterface> maskMethodMap = new HashMap<String, JavaClassReaderInterface>();
		for (Entry<String, String> mmp : maskMethodPairs.entrySet()) {
			String field = mmp.getKey();
			String maskMethodName = mmp.getValue();
			JavaClassReaderInterface maskMethod = maskPool.get(maskMethodName)[maskPoolMark];
			maskMethodMap.put(field, maskMethod);
		}
		maskPoolMark ++;
		return maskMethodMap;
	}

	/**
	 * 伪脱敏
	 */
	public void pseudo(String line) throws InterruptedException {
		Thread.sleep(100);
//		System.out.println(line);
		
	}

	/**
	 * 获取输出对象类型 #废弃
	 * @return
	 */
//	public abstract int getOutputType();

	/**
	 * 设置输出对象 #废弃
	 */
//	public abstract void setOutputObject(Object o);

	/**
	 * 脱敏后数据传递
	 * @param line
	 */
	public abstract void writetoPg(String line);

	public abstract void closeOutput();

	public void close() {
		closeReader();
		closeWriter();
	}

	public void closeReader() {
		try {
			if (bufferedReader.read() != -1)
				throw new RuntimeException("not read finished.");
			bufferedReader.close();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public void closeWriter() {
		closeOutput();
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss.SSS");
		logger.info(sdf.format(new Date()) + ": 脱敏数据导入到数据库完成");
	}

}
