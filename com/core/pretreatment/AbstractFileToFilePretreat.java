package com.core.pretreatment;

import java.sql.Connection;

import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.util.SpringUtil;


public abstract class AbstractFileToFilePretreat  extends Thread {
	
	//获取一次线程解决的行数
	public abstract int getThreadRowNum();
	
	 //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	// 监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";

	//删除历史预处理（按taskId删除历史预处理表和列）
	@SuppressWarnings("unchecked")
	public boolean delHistoryPre(String taskId){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		ZxBaseInfoMapper zxBaseInfoMapper=(ZxBaseInfoMapper)SpringUtil.getBean("zxBaseInfoMapper");
		String delSqlString = "DELETE FROM hd_table_columns_task WHERE table_id IN(  SELECT table_id FROM hd_table_task WHERE task_id = '"+taskId+"')";
		zxBaseInfoMapper.deleteBySql(delSqlString);
		delSqlString = "DELETE FROM hd_table_task WHERE task_id = '"+taskId+"'";
		zxBaseInfoMapper.deleteBySql(delSqlString);
		
//		 DELETE FROM hd_table_task WHERE task_id = ''
//		DELETE FROM hd_table_columns_task WHERE table_id IN(  SELECT table_id FROM hd_table_task WHERE task_id = '')
//		List<TableTask>  list = ttm.getTableTaskByTaskId(taskId);
//		for(Iterator it= list.iterator();it.hasNext();){
//			TableTask table = (TableTask) it.next();
//			tctm.deleteByTableId(table.getTableId());
//		    ttm.deleteByPrimaryKey(table.getTableId());
//		}
		return true;
		
	}
	/***
	 * 注册监听器用于页面异步刷新
	 */
	public void asynRefreshPage(){
		CometEngine engine = CometContext.getInstance().getEngine();
		if(engine!=null){
			engine.sendToAll(ASYN_REFRESH_CHANNEL, true);	
		}
		
	}
}
