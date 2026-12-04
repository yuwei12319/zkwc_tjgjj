package com.hbase.mask;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.apache.hadoop.hbase.Cell;
import org.apache.hadoop.hbase.CellUtil;
import org.apache.hadoop.hbase.KeyValue;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.BufferedMutator;
import org.apache.hadoop.hbase.client.BufferedMutatorParams;
import org.apache.hadoop.hbase.client.Put;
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
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.hbase.utils.HbaseConnection;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

/**
 * oracle脱敏线程
 * @author zcy
 */
public class HbaseToHbaseThread extends DbToDbThread implements Runnable {

	
	Logger logger = Logger.getLogger(HbaseToHbaseThread.class);
	ThreadPool pool=null;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	String databasecharacter=null;
	int pagingNumber=0;
	int logFlag=0;
	
	public HbaseToHbaseThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, 
 String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter=databasecharacter;
	}

	public HbaseConnection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		HbaseConnection conn = null;
		try {
			conn = (HbaseConnection)cb.makeHbaseConnection(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return conn;
	}

	public void run() {
		
	   logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
			   
	   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
	   boolean no_skip_dirty_data = true; //不过过脏数据
	//   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
	   HbaseConnection  sourceClient= null;
		try {
			  logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接开始..!");
			  sourceClient =getDbConnection(task.getSourceId());
			  
		} catch (Exception e) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取源连接异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取源链接异常:"+e.getMessage());
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取源连接异常:"+e.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
			if (null != sourceClient ) {
					sourceClient.close();
			}
			
			return;
		}
		HbaseConnection targetClient  = null;
		try {
			 logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接开始..!");
			 targetClient = getDbConnection(task.getTargetId());
		} catch (Exception e ) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取目标连接异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取目标连接异常:"+e.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取目标链接异常:"+e.getMessage());
				if (null != targetClient) {
					targetClient.close();
				}
			return;
		}		
		//3.脱敏执行
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取脱敏信息开始..");
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取脱敏信息成功!");
		} catch (Exception e) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取脱敏信息出错:"+e.getMessage());
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		// 批量提交数
		Integer submitNum =Integer.valueOf(tableTask.getSubmitNumber().toString())==0?2000:Integer.valueOf(tableTask.getSubmitNumber().toString()); 
		long submit_batch = 1; // 提交批次
		long targetCount = 0L;
		String retMessage = "";//返回信息
		int index=-1;
		int num=0;
		//BufferedMutator targetMutator =null;
		try {
			Table sourceTable=	sourceClient.getHbaseConnection().getTable(TableName.valueOf(tableTask.getTableOwner()+":"+tableTask.getTableName()));
		//	BufferedMutatorParams params = new BufferedMutatorParams(TableName.valueOf(tableTask.getTargetTableOwner()+":"+tableTask.getTargetTableName()));
		   // params.writeBufferSize(10*1024*1024); // 可以自己设定阈值 5M 达到5M则提交一次
			Table targetTable=	targetClient.getHbaseConnection().getTable(TableName.valueOf(tableTask.getTargetTableOwner()+":"+tableTask.getTargetTableName()));
		//	targetMutator = targetClient.getHbaseConnection().getBufferedMutator(params);
			//ResultScanner scanner = fenye(sourceTable,Integer.parseInt(thread_sql), submitNum);
			 ResultScanner scanner = getPageData(sourceTable,Integer.parseInt(thread_sql),Integer.parseInt(String.valueOf(this.tableTask.getSplitNumber())));
	        Iterator<Result> iterator = scanner.iterator();
	        List<Put> list = new ArrayList<Put>(submitNum);
	        while(iterator.hasNext()){
	        	
	        	if(pool.IS_POOL_STOP){
					break;
				}
	            Result result = iterator.next();
	            Put put = new Put(result.getRow());
	            for (Cell kv : result.rawCells()) {
	            	String family = Bytes.toString(CellUtil.cloneFamily(kv));
	                String qualifire = Bytes.toString(CellUtil.cloneQualifier(kv));
	                String value = Bytes.toString(CellUtil.cloneValue(kv));
	            	index = colNames.indexOf(family+":"+qualifire);
	            	if(index>-1) {
	            		value=clReader[index].encrypt(value);
	            	}
	              //  put.addColumn(CellUtil.cloneFamily(kv),CellUtil.cloneQualifier(kv),value.getBytes());
	               // System.out.println("Row:" + Bytes.toString(result.getRow())+":"+family + ":" + qualifire + "\t" + value);
	            }
	            list.add(put);
	             if(num++>=submitNum) {
	          //  if(targetMutator.getWriteBufferSize()>8*1024*1024) {
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+(num++)+"成功!");
					//targetMutator.mutate(list);
					//targetMutator.flush();
					targetTable.put(list);
					list.clear();
            		num=0;
            	}
            	targetCount++;
	        }
	        
			   if(list.size()>0) {
				  // targetMutator.mutate(list);
				  // targetMutator.flush();
				   targetTable.put(list);
			   }
			   targetTable.close();
            //4_2.执行完分页线程更新状态 ：1执行中；2成功；3失败；
		//	super.updateTablePagingStatus(tablePaging_id, 2);
		}catch (Exception e) {
			no_skip_dirty_data =false;
			logFlag++;
			if(20>=logFlag){
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:"+e.getMessage());
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e.getMessage());
			}

		} finally {
            //线程结束后处理
				
				if(!no_skip_dirty_data ){  
					//false   //有一个提交批次失败！！！pulled_data_flag =false
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					super.updateTablePagingStatus(tablePaging_id, 3);
					super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
				}else{  //true
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					super.updateTablePagingStatus(tablePaging_id, 2);
				}
				
			super.superupdateTableTaskCount(this.tableTask.getTableId(),targetCount);
//			if (targetMutator != null) {
//				try {
//					targetMutator.close();
//				} catch (IOException e) {
//					e.printStackTrace();
//				}	
//			}
			if (sourceClient!=null)
					sourceClient.close();
			if (targetClient!=null)
					targetClient.close();
		}
		super.onThreadFinished(tableTask,task,null,null);
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!,跟新数量"+targetCount);
	}
	 //真正的转化方法
    public  String getStartRow(Table table,int index, int pagesize) throws IOException {
        String startrow="";
        for(int i=1;i<index;i++){
            ResultScanner fenye = paging(table,startrow,pagesize+1);//从第一页遍历，每次多取一个值----第二页的第一条数据
            String lastrow="";
            Iterator<Result> iterator = fenye.iterator();
            Result next=null;
            while(iterator.hasNext()){
                next = iterator.next();         //由于是迭代器，所有next得到的是最后一个值
            }
            lastrow = new String(next.getRow());
            startrow = lastrow;         //最后得到所在页码的第一条数据，将其赋值给startrow并返回
        }
        return startrow;
    }	

    //设置分页的显示的条件-------起始位置、每一页显示的数据条数
    public  ResultScanner paging(Table table,String startrow,int pagesize) throws IOException{
        //创建扫描对象
        Scan scan = new Scan();
        //设置起始行键
        if(!"".equals(startrow)&&startrow!=null){
            scan.setStartRow(startrow.getBytes());//如果输出的输入的不合法返回第一页数据
        }

        //设置分页过滤
        Filter f=new PageFilter(pagesize);
        scan.setFilter(f);
        ResultScanner scanner = table.getScanner(scan);//提交scan，将返回结果封装ResultScanner中
        return scanner;
    }
    
  //封装一个（页码与起始位置的方法）转换方法
    public  ResultScanner fenye(Table table,int index,int pagesize) throws IOException{
        String startrow=getStartRow(table,index,pagesize);            //起始位置与index的转发方法
        ResultScanner fenye = paging(table,startrow, pagesize);       //调用分页方法返回resultscanner对象
        return fenye;
    }
    
    
    /**
	 * 通过传入页码数和每一页的记录条数来获取当页的数据
	 * @param page
	 * @param pagesize
	 * @return
	 * @throws Exception 
	 */
	public ResultScanner getPageData(Table table,int page, int pagesize ) throws Exception{
		
		//如果每一页的记录数在少或者太多都设置为一个标准值 5
		//if(pagesize < 3 || pagesize > 15) pagesize = 5;
 
		String startRowkey = getStartRowKey(table,page,pagesize);
		ResultScanner pagedate = getDate(table,startRowkey,pagesize);
		return pagedate;
	}
	
	/**
	 * 获取指定页的startRowKey
	 * @param page
	 * @param pagesize
	 * @return
	 * @throws Exception 
	 */
	public String getStartRowKey(Table table,int page, int pagesize) throws Exception{
		
		//如果page不标准，比如是0 或者-1那么就按照第一页处理
		if(page <= 1){
			return null;
		} else{
			//解决思路 我们每页获取pagesize+1条记录
			//每次遍历记录下最后一条记录的rowkey，就是下一页的开始rowkey
			String startRowKey = null;
			
			for (int i = 1; i < page; i++) {
				
				ResultScanner date = getDate( table,startRowKey,pagesize+1);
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
	 * @param startRowKey
	 * @param pagesize
	 * @return
	 * @throws Exception
	 */
	public ResultScanner getDate(Table table,String startRowKey,int pagesize) throws Exception{
		
		Scan scan = new Scan();
		if(!org.apache.commons.lang.StringUtils.isBlank(startRowKey)){
			scan.setStartRow(startRowKey.getBytes());
		}
		
		Filter pageFilter = new PageFilter(pagesize);
		
		scan.setFilter(pageFilter);
		
		ResultScanner scanner = table.getScanner(scan);
		
		return scanner;
	}
	
	/**
	 *  打印结果集
	 */
	public static void printResultScanner(ResultScanner resultScann) {
		for (Result result : resultScann) {
			printResult(result);
		}
	}
	
	public static void printResult(Result result) {
		List<Cell> cells = result.listCells();
		for (int i = 0; i < cells.size(); i++) {
			Cell cell = cells.get(i);
			//printCell(cell);
		}
	}
	
	public static void printCell(Cell cell) {
		System.out.println(Bytes.toString(cell.getRow()) + "\t" + Bytes.toString(cell.getFamily()) + "\t" + Bytes.toString(cell.getQualifier())
				+ "\t" + Bytes.toString(cell.getValue()) + "\t" + cell.getTimestamp());
	}
	
	public static void printKeyValye(KeyValue kv) {
		System.out.println(Bytes.toString(kv.getRow()) + "\t" + Bytes.toString(kv.getFamily()) + "\t" + Bytes.toString(kv.getQualifier()) + "\t"
				+ Bytes.toString(kv.getValue()) + "\t" + kv.getTimestamp());
	}
}

