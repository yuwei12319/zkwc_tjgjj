package com.greenplum.advanced_copy;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PipedReader;
import java.io.PipedWriter;
import java.io.Writer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.log4j.Logger;
import org.postgresql.copy.CopyManager;
import org.postgresql.copy.CopyOut;
import org.postgresql.core.BaseConnection;
import org.postgresql.core.Encoding;


import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.greenplum.advanced_copy.disruptor.StringEvent;
import com.greenplum.advanced_copy.disruptor.StringEventFactory;
import com.greenplum.advanced_copy.disruptor.StringEventProducer;
import com.greenplum.advanced_copy.disruptor.WorkEventHandler;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.utils.GreenPlumHelper;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.YieldingWaitStrategy;
import com.lmax.disruptor.dsl.Disruptor;
import com.lmax.disruptor.dsl.ProducerType;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

/**
 * gp脱敏线程
 * @author tzl
 */
public class GpToFileThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(GpToFileThread.class);
	
	private PostgreSQLProfile profile;//脱敏所需的信息
	private PostgreSQLDatabase psqldb_source;//源库信息
	private PostgreSQLDatabase psqldb_target;//目标库信息
	private TableTask tableTask;//表任务
	private String databasecharacter;//数据库字符集
	private Task task;
	private TablePaging paging;
	private String gp_source_file_path;
	private ThreadPool copy_pool = null;
	private ThreadPool mask_pool = null;
	private Users users =null;
	private String interfaceUrl=null;
	private Encoding encoding;
	public GpToFileThread(ThreadPool copy_pool,ThreadPool mask_pool,Users users,PostgreSQLProfile profile, PostgreSQLDatabase psqldb_source,
			PostgreSQLDatabase psqldb_target,TableTask tableTask,String databasecharacter,Task task,TablePaging paging,String gp_source_file_path,String interfaceUrl) {
		this.copy_pool=copy_pool;
		this.mask_pool=mask_pool;
		this.users=users;
		this.profile=profile;//
		this.psqldb_source = psqldb_source;
		this.psqldb_target = psqldb_target;
		this.tableTask=tableTask;
		this.databasecharacter=databasecharacter;
		this.task = task;
		this.paging = paging;
		this.gp_source_file_path=gp_source_file_path;
		this.interfaceUrl=interfaceUrl;
	}
	private String getCopyCommand(String gp_escape) {
		StringBuilder contents = new StringBuilder(500);
		contents.append("COPY ");	
		contents.append("(");
		contents.append(profile.getLoadTableSql());
		contents.append(")");
		contents.append(" TO STDOUT WITH DELIMITER '");
		contents.append(profile.getDelimiter());
		//contents.append("'");
		contents.append("' ESCAPE '");
		contents.append(gp_escape);
		contents.append("'");
		return contents.toString();
	}
	
/**
 *  copy 多个文件 1G分割
 * @param copyManager
 * @param sql
 * @param to
 * @param filePath
 * @param block
 * @return
 * @throws SQLException
 * @throws IOException
 */
	private long copyOut(CopyManager copyManager,final String sql, String filePath, int block) throws SQLException, IOException {
    	

		ExecutorService executor = Executors.newCachedThreadPool();
        StringEventFactory factory = new StringEventFactory();
        int ringBufferSize  = 2 * 1024 * 1024;// Specify the size of the ring buffer, must be power of 2.
        // Construct the Disruptor 
        //Disruptor<StringEvent> disruptor = new Disruptor<StringEvent>(factory, ringBufferSize , executor);
        Disruptor<StringEvent> disruptor = new Disruptor<StringEvent>(factory, ringBufferSize , executor,ProducerType.SINGLE,new YieldingWaitStrategy());
        
        // Connect the handler       
        // StringEventHandler[] StringEventHandlers = {new StringEventHandler(1),new StringEventHandler(2)}; 
        // disruptor.handleEventsWith(StringEventHandlers);
        
        //创建目录
        File file=new File(filePath);
        if(!file.exists()){
        	file.mkdirs();
        }
        
        disruptor.handleEventsWithWorkerPool(new WorkEventHandler(filePath+"tmp_"+1),new WorkEventHandler(filePath+"tmp_"+2));
        // Start the Disruptor, starts all threads running 
        disruptor.start();
        // Get the ring buffer from the Disruptor to be used for publishing. 
        RingBuffer<StringEvent> ringBuffer = disruptor.getRingBuffer(); 
        StringEventProducer producer = new StringEventProducer(ringBuffer); 
	 
	 
        byte[] buf;
        CopyOut cp = copyManager.copyOut(sql);
        
        try {
            long start = System.currentTimeMillis(); 
            
			int i=0;
			long test_start = System.currentTimeMillis();
            while( null != (buf = cp.readFromCopy()) ){
            	String temp = this.encoding.decode(buf);
            	//System.out.println("==================================="+temp);
				 producer.onData(temp); 
				 i++;
				 if(i==10000000){
					 long test_end = System.currentTimeMillis();
					 System.out.println("1kw耗时 ="+(test_end-test_start)/1000+"s");
				 }
			} 
            
            long end = System.currentTimeMillis(); 
            System.out.println("耗时："+(end-start)/1000+"s");
            
            
            
            
            return cp.getHandledRowCount();
        } 
        finally { // see to it that we do not leave the connection locked
            if (cp.isActive()) {
                cp.cancelCopy();
            }
        }
    }
	
  private void copyToLocal(Connection connection,TablePagingMapper tpm){
		CopyManager copyManager;
		//FileOutputStream fileOutputStream = null;
		Integer FILE_SIZE = Integer.valueOf(ParamUtil.getParamValue("GP_SOURCE_SPLIT_FILE_SIZE"));
		String  GP_ESCAPE=StringEscapeUtils.unescapeJava(ParamUtil.getParamValue("GP_ESCAPE"));
		String copySql = getCopyCommand(GP_ESCAPE);
		try {
			
		    // 建立数据库连接
			copyManager = new CopyManager((BaseConnection)connection);
			// copy to stdout
			logger.info("copyCommand="+copySql);
			copyOut(copyManager,copySql,gp_source_file_path,FILE_SIZE);
			// 线程上传文件完成后更新表线程完成的状态 成功为Y,失败为N ,默认为空
			tpm.updateUploadStatebyId("Y", paging.getId());
		} catch (SQLException e) {
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, copySql+" "+e.getMessage());
			tpm.updateUploadStatebyId("N", paging.getId());
			e.printStackTrace();
		} catch (IOException e) {
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, copySql+" "+ e.getMessage());
			tpm.updateUploadStatebyId("N", paging.getId());
			e.printStackTrace();
		}finally{
			try {
				connection.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
  }
	private List<String> readDirectory(String dirPath){
		List<String> list = new ArrayList<String>();
		
		File file = new File(dirPath);
        if (file.isDirectory()) {
                String[] filelist = file.list();
                for (int i = 0; i < filelist.length; i++) {
                	    String fileName = filelist[i].toString();
                        File readfile = new File(dirPath+"/" + fileName);
                      /*  if(fileName.indexOf(".crc")!=-1){
                        	//跳过.crc校验文件
                        	continue;
                        }*/
                        if (!readfile.isDirectory()) {
                           list.add(fileName);
                        } 
                }

        }
        
		return list;
		
	}
 private String[] getTableColums(Connection connection){
	 
			String[] columns = null;
			try {
				PreparedStatement stat = connection.prepareStatement("SELECT * FROM " + profile.getLoadTable() + " LIMIT 1");
				ResultSet rs = stat.executeQuery();
				ResultSetMetaData rsmd = rs.getMetaData();
				int count = rsmd.getColumnCount();
				columns = new String[count];
				for (int i=0; i<count; i++) {
					columns[i] = rsmd.getColumnName(i + 1);
				}
			} catch (SQLException e) {
				logger.error(">>>>>>>>>>>>>>>>>获取字段信息失败!<<<<<<<<<<<<<<<<"+e.getMessage());
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取字段信息异常:"+e.getMessage());
				e.printStackTrace();
			}finally{
				try {
					connection.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		  return columns;
 }
	public void run() {
        // 执行落文件前要再次检查空间 
		GreenPlumHelper gpHelper=	new GreenPlumHelper();
		gpHelper.checkDirectoryFreeSize();
		logger.info(tableTask.getTableOwner()+"."+paging.getAttribute1()+"开始落文件,落文件比较耗时...");
		long sql_start = System.currentTimeMillis();
		//更新表状态为执行中
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		//落文件到本地
		try {
			this.encoding = ((BaseConnection)psqldb_source.getConnection()).getEncoding();
		} catch (SQLException e2) {
			e2.printStackTrace();
		}
		copyToLocal(psqldb_source.getConnection(),tpm);
		long sql_end = System.currentTimeMillis();
		logger.info(tableTask.getTableOwner()+"."+paging.getAttribute1()+" 落文件耗时:" + ((sql_end - sql_start) / 1000.0) + "s");
		
		List list = this.readDirectory(gp_source_file_path);
		
		logger.info("表 "+tableTask.getTableOwner()+"."+paging.getAttribute1()+" 临时文件总共："+list.size()+" 个!");
		// 获取表的列
		 String[]  tableColums= getTableColums(psqldb_source.getConnection());
		//1.添加到分页表
		for (int i = 0; i < list.size(); i++) {
		/*	if (this.copy_pool.IS_POOL_STOP) {
				break ;
			}*/
			String file_name = gp_source_file_path+list.get(i).toString();
			
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(UUIDUtil.getUUID());
			tablePaging.setSeq(i + 1);
			tablePaging.setTableId(tableTask.getTableId());
			tablePaging.setTaskId(task.getId());
			tablePaging.setPagingType(2); //2=读取源文件
			tablePaging.setQuerysql(file_name);
			tablePaging.setCreatedBy(users.getCreatedBy());
			tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
			tablePaging.setCreationDate(new Date());
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setAttribute1(paging.getAttribute1());// copy源表
			tablePaging.setAttribute2(paging.getAttribute2());// copy目标表
			tpm.insert(tablePaging);
		}
		
		// 脱敏 加入线程池
		List<TablePaging> paging_list = tpm.getTablePagingListById(tableTask.getTaskId(),tableTask.getTableId(), paging.getAttribute1(),2);
		
		addTask:  for (int j = 0; j < paging_list.size(); j++) {
			
			FileToGpThread  fileToGPThread=new FileToGpThread(profile,psqldb_target,tableTask,task, paging_list.get(j), tableColums,interfaceUrl );
			PipedWriter pos=fileToGPThread.getPipedWriter();
			CopyToGpThread copToGpThread=new CopyToGpThread(profile,psqldb_target,tableTask,task, paging_list.get(j), tableColums,interfaceUrl);
			PipedReader pis=copToGpThread.getPipedReader();
			
			 try {
				  pos.connect(pis);
			} catch (IOException e1) {
				e1.printStackTrace();
			}
			while (true) {
				if (this.mask_pool.IS_POOL_STOP) {
					logger.info("脱敏任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);

				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.mask_pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.mask_pool.addExecuteTask(fileToGPThread);
					this.mask_pool.addExecuteTask(copToGpThread);
					logger.info("GP:" + tableTask.getTableOwner() + "."
									+ tableTask.getTableName() + "脱敏线程" +j
									+ "加入线程池..");
					break;
				}

			}
		}
		//
/*		if(list.size()==0){
			// 更新表状态
			TableTask tableTask_end = new TableTask();
			tableTask_end.setTableId(tableTask.getTableId());
			tableTask_end.setStatus(4);// 4=成功
			tableTask_end.setEndDate(new Date());
			TableTaskManager.updateTableTask(tableTask_end);
		}*/

	}

}