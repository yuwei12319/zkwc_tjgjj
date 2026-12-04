package com.greenplum.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.pool.ThreadPool;
import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

public class GreenplumToFilePretreat implements Runnable {

	Logger logger = Logger.getLogger(GreenplumToFilePretreat.class);
	Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;//目标链接配置
	Users users = null;//操作用户
	Helper helper = new Helper();
	
	/**
	 * 构造函数
	 */
	public GreenplumToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}
	
	/**
	 * run方法
	 * 根据 sourceDef 与源库建立连接
	 * 查询系统表 获得此次任务下要脱敏或迁移的用户下
	 * 的所有表信息存入到二元库中hd_table_task, 和
	 * hd_table_columns_task
	 */
	public void run() {
		logger.info("GP 库到文件预处理开始");
		Connection conn = getGPConnection(sourceDef);
		Statement statement  = null; 
		ResultSet rs = null;
		try {
			statement = conn.createStatement();
			
		} catch (SQLException e) {
			e.printStackTrace();
		}
		List<TaskTabownerRelation> tableOwnerList = getOwnerList(task.getId());
		for(TaskTabownerRelation tableOwner : tableOwnerList){
			String tabOwner = tableOwner.getSourceTabowner();
			String sql = helper.getSqlByActivityKey(this.sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
			sql = sql.replace("$OWNER", tabOwner);
			try {
				rs =statement.executeQuery(sql);
				while(rs.next()){
					TableTask tableTask = new TableTask();
					
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			
			
		}
	}
	
	/**
	 * 获得gp连接
	 * @param sourceDef
	 * @return Connection 实例
	 */
	public Connection getGPConnection(SourceTargetDef sourceTargetDef){
		Connection conn = null;
		PostgreSQLDatabase postgreSQLDatabase = new PostgreSQLDatabase(sourceTargetDef.getIpAddress(),sourceTargetDef.getPortNumber().toString(),sourceTargetDef.getDatabaseName(),sourceTargetDef.getDatabaseUser(),sourceTargetDef.getDatabasePassword());
		conn = postgreSQLDatabase.getConnection(); 
		return conn;
	}
	
	/**
	 * 获得本次任务（task对象)要脱敏的gp数据库用户
	 * @param taskId
	 * @return List<TaskTabownerRelation>
	 */
	public List<TaskTabownerRelation> getOwnerList(String taskId) {
		TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
		List<TaskTabownerRelation> list = ttrm.getTaskTabownerRelationByTaskId(taskId);
		return list;
	}
	
	

}
