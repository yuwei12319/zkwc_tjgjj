package com.greenplum.gpfdist;

import java.io.IOException;
import java.io.PipedInputStream;
import com.core.mask.DbToDbThread;
import com.core.utils.Helper;
import com.greenplum.utils.JSchUtils;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * 文件到文件脱敏
 * 
 * @author tzl
 */
public class PipelineToExtTableMaskThread extends DbToDbThread implements Runnable {

	//private static Logger logger = Logger.getLogger(PipelineToExtTableMaskThread.class);

	private TableTask tableTask;// 表任务
	private Task task;
	private TablePaging paging;
	private String gp_file_server_ip = null;
	private String gp_file_server_user_password = null;
	private String gp_file_server_user_name = null;
	private Integer gp_file_server_sftp_port = null;
	private TablePagingMapper tpMapper=null;
	private PipedInputStream pis = null;

	public PipelineToExtTableMaskThread(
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
	public PipedInputStream getPipedInputStream() {
		pis = new PipedInputStream();
		return pis;
	}
	
	public void run() {
		JSchUtils jSchUtils=null;
		try {
			jSchUtils = new JSchUtils(gp_file_server_user_name,gp_file_server_user_password, gp_file_server_ip,gp_file_server_sftp_port);
			//Attribute4落下的文件名称
			jSchUtils.upload(pis, paging.getAttribute3(), paging.getAttribute4());
			super.updateTablePagingStatus(paging.getId(), 2);// 2 状态成功
			tpMapper.updateUploadStatebyId("Y", paging.getId());
		} catch (Exception e) {
			super.updateTablePagingStatus(paging.getId(), 3);// 3 状态失败
			tpMapper.updateUploadStatebyId("N", paging.getId());
			Helper.insertTableErrorInf(task, tableTask, tableTask.getTableName(), "", "", 0, e.getMessage());
			e.printStackTrace();
		} finally{
			try {
				pis.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
			if(jSchUtils!=null)
			jSchUtils.close();
		}
	}

}