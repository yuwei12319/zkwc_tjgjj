package com.hbase.mask;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.hadoop.hbase.Cell;
import org.apache.hadoop.hbase.CellUtil;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Result;
import org.apache.hadoop.hbase.client.ResultScanner;
import org.apache.hadoop.hbase.client.Scan;
import org.apache.hadoop.hbase.client.Table;
import org.apache.hadoop.hbase.filter.Filter;
import org.apache.hadoop.hbase.filter.PageFilter;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.parser.Feature;
import com.core.mask.DbtoFileThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.JSONUtils;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.hbase.utils.HbaseConnection;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

public class HbaseToFileThread extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(HbaseToFileThread.class);
	ThreadPool pool = null;
	String sourceId;
	// String sourceOwner;
	// String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; // 任务线程池
	String realPath = null;
	String databasecharacter = null;
	private SourceTargetDef targetDef = null;
	int pagingNumber = 0;
	int logFlag = 0;
	File file;
	String delimiter = null;// 分隔字符
	// List<String> writeToDeskList = new ArrayList<String>();
	String retMessage;

	private boolean whetherCreateColumnName;

	public HbaseToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId, String targetOwner, String targetTable,
			String thread_sql, String tablePaging_id, boolean isTaskRun, String realPath, String databasecharacter,
			File file, String delimiter) {
		this.pagingNumber = pagingNumber;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		// this.sourceOwner = sourceOwner;
		// this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
		this.file = file;
		this.delimiter = delimiter;

	}

	public HbaseToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId, String targetOwner, String targetTable,
			String thread_sql, String tablePaging_id, boolean isTaskRun, String realPath, String databasecharacter,
			File file, String delimiter, boolean whetherCreateColumnName, String dealModel, String configIdMs) {
		this.pagingNumber = pagingNumber;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		// this.sourceOwner = sourceOwner;
		// this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
	}

	public HbaseToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask,
			SourceTargetDef targetDef, String sourceId, String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql, String tablePaging_id, boolean isTaskRun,
			String realPath, String databasecharacter, File file, String delimiter, boolean whetherCreateColumnName) {
		this.pagingNumber = pagingNumber;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.targetDef = targetDef;
		this.sourceId = sourceId;
		// this.sourceOwner = sourceOwner;
		// this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;

	}

	public HbaseConnection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		HbaseConnection conn = null;
		try {
			conn = (HbaseConnection) cb.makeHbaseConnection(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return conn;
	}

	/**
	 * 通过传入页码数和每一页的记录条数来获取当页的数据
	 * 
	 * @param page
	 * @param pagesize
	 * @return
	 * @throws Exception
	 */
	public ResultScanner getPageData(Table table, int page, int pagesize) throws Exception {

		// 如果每一页的记录数在少或者太多都设置为一个标准值 5
		// if(pagesize < 3 || pagesize > 15) pagesize = 5;

		String startRowkey = getStartRowKey(table, page, pagesize);
		ResultScanner pagedate = getDate(table, startRowkey, pagesize);
		return pagedate;
	}

	/**
	 * 获取指定页的startRowKey
	 * 
	 * @param page
	 * @param pagesize
	 * @return
	 * @throws Exception
	 */
	public String getStartRowKey(Table table, int page, int pagesize) throws Exception {

		// 如果page不标准，比如是0 或者-1那么就按照第一页处理
		if (page <= 1) {
			return null;
		} else {
			// 解决思路 我们每页获取pagesize+1条记录
			// 每次遍历记录下最后一条记录的rowkey，就是下一页的开始rowkey
			String startRowKey = null;

			for (int i = 1; i < page; i++) {

				ResultScanner date = getDate(table, startRowKey, pagesize + 1);
				Iterator<Result> iterator = date.iterator();
				Result next = null;
				while (iterator.hasNext()) {
					next = iterator.next();
				}

				startRowKey = Bytes.toString(next.getRow());
			}

			return startRowKey;
		}
	}

	/**
	 * 通过pageFilter获取指定页的数据
	 * 
	 * @param startRowKey
	 * @param pagesize
	 * @return
	 * @throws Exception
	 */
	public ResultScanner getDate(Table table, String startRowKey, int pagesize) throws Exception {

		Scan scan = new Scan();
		if (!org.apache.commons.lang.StringUtils.isBlank(startRowKey)) {
			scan.setStartRow(startRowKey.getBytes());
		}

		Filter pageFilter = new PageFilter(pagesize);

		scan.setFilter(pageFilter);

		ResultScanner scanner = table.getScanner(scan);

		return scanner;
	}

	public void run() {
		Logger task_logger = Log4jUtil.getLogger("TASK_" + this.task.getId());
		this.delimiter = this.delimiter.replace("\\|", "|");
		if (this.whetherCreateColumnName) {
			super.writeHeaderColumnNameToFile(this.delimiter, this.tableTask, this.databasecharacter, this.file);
		}

		logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!执行sql=:" + this.thread_sql);
		task_logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!执行sql=:" + this.thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		// boolean issftpWrite=targetDef.getIpAddress()==null?false:true;
		// 1.获取连接,定义变量,提取本次执行的前提条件
		// 1.获取连接,定义变量,提取本次执行的前提条件
		HbaseConnection sourceClient = null;
		try {
			logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber
					+ "获取源连接开始..!");
			sourceClient = getDbConnection(task.getSourceId());

		} catch (Exception e) {
			logger.error(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber
					+ ">>获取源连接异常:" + e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取源链接异常:" + e.getMessage());
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取源连接异常:" + e.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
			if (null != sourceClient) {
				sourceClient.close();
			}

			return;
		}

		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");

		// 3.脱敏执行
		// 获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl, tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:" + e.getMessage());
			return;
		}
		List<?> colNames = (List<?>) maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();
		long submit_batch = 1; // 提交批次
		// long sourceCount = 0L;
		retMessage = "";
		int index = -1;
		int num = 0;
		long targetCount = 0L;
		String line = "";
		// 批量提交数
		Integer submitNum = Integer.valueOf(tableTask.getSubmitNumber().toString()) == 0 ? 100000
				: Integer.valueOf(tableTask.getSubmitNumber().toString());
		BufferedWriter bw = null;
		try {
			Table sourceTable = sourceClient.getHbaseConnection()
					.getTable(TableName.valueOf(tableTask.getTableOwner() + ":" + tableTask.getTableName()));
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), databasecharacter));
			long start=System.currentTimeMillis();
			ResultScanner scanner = getPageData(sourceTable, Integer.parseInt(thread_sql),
					Integer.parseInt(String.valueOf(this.tableTask.getSplitNumber())));
			Iterator<Result> iterator = scanner.iterator();
			logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + " 查询 ["
					+ thread_sql + "]，耗时："+(System.currentTimeMillis()-start)/1000.0);
			 start=System.currentTimeMillis();
			StringBuffer sb = new StringBuffer();
			LinkedHashMap<String, String> rowMap = new LinkedHashMap<String, String>();
			 Map<String, Object> jsonMap =null;
			while (iterator.hasNext()) {

				if (pool.IS_POOL_STOP) {
					break;
				}
				Result result = iterator.next();
				//Put put = new Put(result.getRow());
				for (Cell kv : result.rawCells()) {
					String family = Bytes.toString(CellUtil.cloneFamily(kv));
					String qualifire = Bytes.toString(CellUtil.cloneQualifier(kv));
					String value = Bytes.toString(CellUtil.cloneValue(kv));
					//判断value 是否为json 数据
					boolean b=JSONUtils.isJSONValid(value);
					if(b) {
				       jsonMap = JSON.parseObject(value, new Feature[] { Feature.OrderedField });
				       JSONUtils.recursionJSON(jsonMap,colNames,clReader,family + ":" + qualifire);
				       value=JSON.toJSONString(jsonMap);
					   rowMap.clear();
					}else {
						index = colNames.indexOf(family + ":" + qualifire);
						if (index > -1) {
							value = clReader[index].encrypt(value);
						}	
					}
					
					sb.append(value).append(delimiter);
					// put.addColumn(CellUtil.cloneFamily(kv),CellUtil.cloneQualifier(kv),value.getBytes());
				}
				line = sb.substring(0, sb.lastIndexOf(delimiter));
				sb.setLength(0);
				bw.write(line + "\n");
				if (num++ >= submitNum) {
					logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + " 线程 ["
							+ this.pagingNumber + "],写入文件" + targetCount + "成功，耗时："+(System.currentTimeMillis()-start)/1000.0);
					bw.flush();
					num = 0;
				}
				targetCount++;
			}
			bw.flush();
			super.updateTablePagingStatus(tablePaging_id, 2);
			logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + " 线程 ["
					+ this.pagingNumber + "],写入文件" + targetCount + "成功，耗时："+(System.currentTimeMillis()-start)/1000.0);
		
		} catch (Exception e) {
			e.printStackTrace();
			retMessage = e.getMessage();
			logFlag++;
			if (20 >= logFlag) {
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int) submit_batch,
						e.getMessage());
				logger.error(this.targetOwner + this.targetTable, e);
				task_logger.error(this.targetOwner + this.targetTable, e);
			}
			// 4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);

		} finally {
			// 线程结束后处理

			logger.info(tableTask.getTableName() + ":分页" + pagingNumber + " 执行完成!");
			task_logger.info(tableTask.getTableName() + ":分页" + pagingNumber + " 执行完成!");

			super.superupdateTableTaskCount(this.tableTask.getTableId(), targetCount);
			boolean onThreadFinished = false;
			onThreadFinished = super.onThreadFinished(tableTask, task, null);

			logger.info(onThreadFinished);
			if (null != sourceClient) {
				sourceClient.close();
			}
			if (null != bw) {
				try {
					bw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			
			logger.info(onThreadFinished+":" + this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程"
					+ this.pagingNumber + "结束!");
			task_logger.info(onThreadFinished+":"+this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程"
					+ this.pagingNumber + "结束!");

		}
	}
}
