package com.greenplum.gpfdist;

import org.apache.log4j.Logger;
import com.core.mask.DbToDbThread;
import com.core.utils.Helper;
import com.greenplum.utils.JSchUtils;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * 文件到外部表
 * 
 * @author tzl
 */
public class FileToExtTableTransferTask extends DbToDbThread  {

	private static Logger logger = Logger.getLogger(FileToExtTableTransferTask.class);

	private TableTask tableTask;// 表任务
	private Task task;
	private TablePaging paging;
	private String gp_file_server_ip = null;
	private String gp_file_server_user_password = null;
	private String gp_file_server_user_name = null;
	private Integer gp_file_server_sftp_port = null;
	private TablePagingMapper tpMapper=null;
	public FileToExtTableTransferTask(
			TableTask tableTask, Task task, TablePaging paging,TablePagingMapper tpMapper,
			String gp_file_server_ip, String gp_file_server_user_password,
			String gp_file_server_user_name, Integer gp_file_server_sftp_port) {
		this.tableTask = tableTask;
		this.task = task;
		this.paging = paging;
		this.tpMapper=tpMapper;
		this.gp_file_server_ip = gp_file_server_ip;
		this.gp_file_server_user_password = gp_file_server_user_password;
		this.gp_file_server_user_name = gp_file_server_user_name;
		this.gp_file_server_sftp_port = gp_file_server_sftp_port;
	}

	@SuppressWarnings("unchecked")
	public void transfertoExtTable() {
		long start = System.currentTimeMillis();
		JSchUtils jSchUtils =null;
		try {
			logger.info(paging.getQuerysql() + " 开始文件迁移！");
			jSchUtils = new JSchUtils(gp_file_server_user_name,gp_file_server_user_password, gp_file_server_ip,gp_file_server_sftp_port);
			//Attribute4落下的文件名称
			jSchUtils.upload(paging.getAttribute3(), paging.getQuerysql());
			super.updateTablePagingStatus(paging.getId(), 2);// 2 状态成功
			tpMapper.updateUploadStatebyId("Y", paging.getId());
			long end = System.currentTimeMillis();
			logger.info(paging.getQuerysql() + " 文件迁移耗时：" + (end - start)/ 1000.0 + " s");
		} catch (Exception e) {
			super.updateTablePagingStatus(paging.getId(), 3);// 3 状态失败
			tpMapper.updateUploadStatebyId("N", paging.getId());
			Helper.insertTableErrorInf(task, tableTask, tableTask.getTableName(), "", "", 0, e.getMessage());
			e.printStackTrace();
		} finally{
			if(jSchUtils!=null)
			jSchUtils.close();
		}
	}

}