package com.core.pretreatment;

import java.sql.Connection;
import java.util.Iterator;
import java.util.List;

import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.util.SpringUtil;


public abstract class DbToDbPretreat extends Thread{
	
	
	//得到源链接数据的owner(用户或库)
	@SuppressWarnings("unchecked")
	public abstract List getOwnerList(String taskId);

    //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	//注册channel
	public static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	//刷新页面
	public CometEngine engine = CometContext.getInstance().getEngine();
	//删除历史预处理（按taskId删除历史预处理表和列）
	@SuppressWarnings("unchecked")
	public boolean delHistoryPre(String taskId){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableTask>  list = ttm.getTableTaskByTaskId(taskId);
		for(Iterator it= list.iterator();it.hasNext();){
			TableTask table = (TableTask) it.next();
			tctm.deleteByTableId(table.getTableId());
		    ttm.deleteByPrimaryKey(table.getTableId());
		}
		return true;
		
	}




}
