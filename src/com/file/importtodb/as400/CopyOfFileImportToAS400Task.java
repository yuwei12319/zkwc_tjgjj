package com.file.importtodb.as400;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.FileUtils;
import com.db2.utils.Db2Broker;
import com.file.importtodb.FileImportToDbTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.vo.FileImportBean;

/**
 * 暂时不用
 * @author Tzl 文件到库任务
 * 
 */
public class CopyOfFileImportToAS400Task extends FileImportToDbTask {
	Logger logger = Logger.getLogger(CopyOfFileImportToAS400Task.class);

	private ThreadPool pool = null;
	private SourceTargetDef sourceDef = null;
	private SourceTargetDef targetDef = null;
	private FileImportBean fileImportBean = null;
	private Task task;
	private boolean isTaskRun,startFlag;

	public CopyOfFileImportToAS400Task(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, FileImportBean fileImportBean,
			ThreadPool pool) {
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.fileImportBean = fileImportBean;
	}

	public CopyOfFileImportToAS400Task(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, Task task,
			ThreadPool pool,boolean isTaskRun,boolean startFlag) {
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.task = task;
		this.isTaskRun = isTaskRun;
		this.startFlag = startFlag;
	}

	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob = new Db2Broker();
		Connection conn = ob.getDb2ConnById(sourceTargetId);
		return conn;
	}

	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void truncateTableData(Connection targetConn,String tableName,FileImportBean fileImportBean) 
			throws SQLException {
		// 清除目标：1清除；2不清除
		if (null != fileImportBean.getTruncatetgtdata() && "Y".equals(fileImportBean.getTruncatetgtdata())) {
			Statement target_create = targetConn.createStatement();
			/*String trucate_table = "truncate table \""
					+ fileImportBean.getDataBaseUser() + "\".\""
					+ tableName + "\"  IMMEDIATE";*/
			
			
			String trucate_table ="ALTER TABLE \""+fileImportBean.getDataBaseUser()+"\".\""+ tableName + "\"  ACTIVATE NOT LOGGED INITIALLY WITH EMPTY TABLE";
			
			logger.info("trucate_table:" + trucate_table);
			boolean flag = false;
			flag = target_create.execute(trucate_table);

			logger.debug(flag + ":" + flag);
			target_create.close();
		}
	}

	public void run() {
		// 1.初始化资源
		Connection targetConn = getDbConnection(this.targetDef
				.getSourceTargetId());
		// 2.获取源文件对象
		String filePath = sourceDef.getFilePath();
		String fileHeader = sourceDef.getFileHeader();// 文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileSeparator = sourceDef.getFileSeparator();// 文件分隔符
		String fileSuffix = sourceDef.getFileSuffix();//文件后缀
		//转义分隔符
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);
		String strFileCharacter = sourceDef.getFileCharset();// 文件字符集
		
		//禁用外键
		List<String> foreigeKeyList = null;
		try {
			foreigeKeyList = super.queryForeigeKeyAndDisable(targetConn,fileImportBean.getDataBaseUser(), "DB2");
		} catch (SQLException e1) {
			logger.error("禁用外键异常!!"+e1.getMessage());
			TaskManager.taskMap.remove(this.sourceDef.getSourceTargetId());
			return;
		}
		//遍历路径下所有文件夹
		File sourceFile = new File(filePath);
		
		File[] allTableFiles = sourceFile.listFiles();
		for (File file : allTableFiles) {
			if(file.isDirectory()){//每一张表的文件夹
				//目标表名
				String tableName = file.getName();
				//清除目标表数据
				try {
					truncateTableData(targetConn, tableName, fileImportBean);
				} catch (SQLException e) {
					logger.error(fileImportBean.getDataBaseUser()+"."+tableName+"清除目标表异常!!"+e.getMessage());
					continue;
				}
				//获取当前文件夹下的所有文件(一张表的所有文件)
				String tableFilesStr = file.getAbsolutePath()+File.separator;
				File tableFiles = new File(tableFilesStr);
				File[] tableFilesList = tableFiles.listFiles();
				for (File tableFile : tableFilesList) {
					//&&tableFile.getName().contains("-_-")
					if(tableFile.isFile()&&tableFile.getName().contains("-_-")){//当前表的所有文件,中含有 "-_-"
						//针对无后缀名的文件
						if("".equals(fileSuffix)){
							if(tableFile.getName().endsWith(".header") || tableFile.getName().endsWith(".EOK")){
								continue;
							}
						}
						File isImport = new File(tableFile+".EOK");
						if(isImport.exists()){//导入成功后会写入一个.EOK文件,如果存在,跳过
							continue;
						}else if(!tableFile.getName().endsWith(fileSuffix)){
							continue;
						}else{
							//执行导入
							FileImportToAS400Thread fileImportToDB2Thread = new FileImportToAS400Thread(
									fileSeparator, strFileCharacter,tableName,targetDef, fileHeader,fileImportBean,tableFile,fileSuffix);
							
							while (true) {
								try {
									Thread.sleep(1000);
								} catch (InterruptedException e) {
									e.printStackTrace();
								}
								if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
									this.pool.addExecuteTask(fileImportToDB2Thread);
									logger.info("导入文件到DB2: " + tableName + "加入线程池..");
									break;
								}
							}
						}
					}else{//再有文件夹不再考虑
						continue;
					}
				}
			}else{//目前不考虑
				continue;
			}
		}
		// 检查线程池状态
		super.checkTaskState(this.pool, this.sourceDef.getSourceTargetId(),this.task.getId());
		
		// 开启外键
		try {
			super.startUsingOracleForeigeKey(targetConn, foreigeKeyList, fileImportBean.getDataBaseUser(), "DB2");
		} catch (SQLException e1) {
			logger.error("开启外键失败!!"+e1.getMessage());
		}
		// 回收资源
		try {
			if (null != targetConn && !targetConn.isClosed()) {
				targetConn.close();
				targetConn = null;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		this.pool.destroyPool();
	}
}
