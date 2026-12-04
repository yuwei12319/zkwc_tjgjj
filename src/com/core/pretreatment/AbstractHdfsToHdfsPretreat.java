package com.core.pretreatment;

import java.sql.Connection;
import java.util.Iterator;
import java.util.List;

import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.util.SpringUtil;


public abstract class AbstractHdfsToHdfsPretreat  extends Thread {
	
	//获取一次线程解决的行数
	public abstract int getThreadRowNum();
	
	 //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	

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
