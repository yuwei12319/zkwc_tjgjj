package com.core.mask;

import java.io.File;
import java.sql.Connection;
import java.util.AbstractQueue;
import org.apache.log4j.Logger;
import com.core.pool.ThreadPool;
import com.core.utils.OSUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.util.SpringUtil;

public abstract class AutoDbToFileTask  extends Thread {
	public Logger logger = Logger.getLogger(AutoDbToFileTask.class);
	//获取一次线程解决的行数
	//public abstract int getThreadRowNum();
	//失败的任务
		protected  AbstractQueue<TableTask> failTableQueue =null;
		//IP地址初始值
		protected  static final String TEMPIPSTATE="未分配";
	 //获得连接
	public abstract Connection getDbConnection(String sourceTargetId) throws Exception;
	
	//监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	
	public File createPathAndFile(String path,TableTask tableTask,int orderNumber) throws Exception{
		
		try{
			String maskFilePath  = path;
			String maskFileName = tableTask.getTargetTableName().trim();//文件名称
			logger.info("生成文件目录："+maskFilePath+"/"+maskFileName);
			String targetId = tableTask.getTargetId();
			SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();
			File dirFile=new File(maskFilePath);
			if(!dirFile.exists()){
				logger.info(maskFilePath+"不存在，直接创建！");
				dirFile.mkdirs();
			}else{
				logger.info(maskFilePath+"存在，删除重新创建！");
				dirFile.delete();
				dirFile.mkdirs();
			}
			dirFile=new File(maskFilePath);
			if(!dirFile.exists()){
				logger.error(maskFilePath+"不存在，直接创建！还不存在！");
				//dirFile.mkdirs();
				throw new Exception(maskFilePath+"不存在，直接创建！还不存在！");
			}else{
				logger.error(maskFilePath+"存在，删除重新创建！还不存在！");
				//dirFile.delete();
				//dirFile.mkdirs();
				//throw new Exception(maskFilePath+"存在，删除重新创建！还不存在！");
			}
			
			File file  =null;
			if(null!=suffix){
				if(maskFileName.contains(".")){
					maskFileName= maskFileName.substring(0,maskFileName.lastIndexOf(".") );
					file  = new File(maskFilePath+File.separator+tableTask.getTableName().trim()+"-_-"+orderNumber+suffix);
				}else{
					file  = new File(maskFilePath+File.separator+tableTask.getTableName().trim()+"-_-"+orderNumber+suffix);
				}
			}else{
				file = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber);
			}
			boolean isExists = file.exists();
			if(isExists){//文件存在,删除
				logger.info(file+"已存在");
				file.delete();
			}
			file.createNewFile();//创建文件
			return file;
		}catch(Exception e){
			e.printStackTrace();
			return null;
		}
	}
	
	public static void main(String [] args){
		File file = new File("C:\\usr\\guest\\test_info2");
		File[] files = file.listFiles();
	
		/*if(files.length>0){
			for(File f : files){
				f.delete();
			}
		}*/
	}
	
	/**
	 * 分布式脱敏，采用从数据库取单个表放入到线程池中 1、判断cpu、mem 使用状况、若>80% ,(默认、系统参数可配置)休眠5分钟，再查询
	 * ，若<=80%(默认、系统参数可配置) 执行以下步骤 2、修改表任务的ip。 3、取出该ip表任务。 4、加入线程池 5、若任务下无表任务，就跳出循环
	 */
	protected TableTask getTableTask(TableTaskMapper tableTaskMapper, String localIP,Double cpuUsage,Double memoryUsage,String taskId,String tableId,boolean isTaskRun,boolean startFlag) {
		// 1、判断cpu、mem 使用状况、若>80% ,(默认、系统参数可配置)休眠5分钟，再查询 ，若<=80%(默认、系统参数可配置) 执行以下步骤
		TableTask tableTask = null;
		while (true) {
			 Double currentcpuUsage = OSUtils.cpuUsage();
			 Double currentmemoryUsage = OSUtils.memoryUsage();
		   logger.info("CPU 使用率："+currentcpuUsage+"% ， 内存使用率："+currentmemoryUsage+"%");
			if (currentcpuUsage <= cpuUsage && currentmemoryUsage <= memoryUsage) {
				// 首先从队列里取表任务：
				int rowCountResult = 0;
				// 任务
				if (isTaskRun) {
					if (failTableQueue == null || failTableQueue.isEmpty()) {
						//重新执行
						if (startFlag) {
							// 获取一个表任务
							tableId=tableTaskMapper.getlimitOneTableByTaskId(taskId,null);
						} else {
						  // 执行，执行所有未禁用的表、状态不是成功的。失败的表未考虑。
							tableId=tableTaskMapper.getlimitOneTableByTaskId(taskId,TEMPIPSTATE);
						}
						
						if (tableId!=null) {
							rowCountResult = tableTaskMapper.updateIPByTableId(tableId, localIP);
						}
						if (rowCountResult == 1) {
							tableTask = tableTaskMapper.selectByPrimaryKey(tableId);
						}else {
							//说明，发生了并发获取、获取任务下IP地址为未分配、状态为预处理的表任务个数。在重新获取一次
							int preNum=tableTaskMapper.getPreStateTableNumByTaskId(taskId);
						  if(preNum>1) {
						     logger.info("获取表任务失败，从新获取，剩余 "+preNum+" 表任务未加入线程池中！ ");
							  continue;
						  }else{
							  break;
						  }
						}

					} else {
						tableTask = failTableQueue.poll();
					}
				} else {
					// 表任务 ，在本机上执行
					// 先判断表任务是否有ip，若没有ip，重新分配ip，若有ip，直接在所在机器上执行脱敏

					tableTask = tableTaskMapper.selectByPrimaryKey(tableId);
					// 未分配 IP
					if (TEMPIPSTATE.equals(tableTask.getAttribute7()) || tableTask.getAttribute7() == null) {
						// 修改ip
						rowCountResult = tableTaskMapper.updateIPByTableId(tableId, localIP);
				} else {
						// 已经分配过ip
						if (!localIP.equals(tableTask.getAttribute7())) {
							tableTask = null;
						}
					}
				}
				
				logger.info("获取表名==：IP=:"+localIP+"_"+tableTask.getTableOwner()+""+tableTask.getTableName());
				break;
			} else {
				logger.info(String.format("CPU[%f],MEM[%f] 、使用率过大，休眠5分钟再加入线程池！", currentcpuUsage, currentmemoryUsage));
				// 休眠5分钟
				try {
					Thread.sleep(300000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		}
		if(tableTask==null) {
			logger.info("任务已全部加入脱敏服务器线程池上！");
	
		}else {
			logger.info(String.format("表[%s.%s],加入脱敏服务器[%s]线程池上脱敏！",tableTask==null?null: tableTask.getTableOwner(),tableTask==null?null:tableTask.getTableName(), localIP));
		}
		return tableTask;
	}			
	
	/**
	 * 检查线程池完成状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	public void checkPoolState(ThreadPool pool){
		while (true) {
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					break;
				}
			}
			try {
				Thread.sleep(500);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}
}
