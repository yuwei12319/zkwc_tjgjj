package com.core.mask;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import com.as400.utils.As400Broker;
import com.core.pool.ThreadPool;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import com.zhhr.util.TaskStatusContants;

public  abstract class DbToDbThread {
	
	private Logger logger = Logger.getLogger(DbToDbThread.class);
	/**
	 * 判断是否表任务分页线程全部执行完成
	 * @return
	 */
	public boolean isTablePagingExecuted(TableTask tableTask){
		
		String tableId = tableTask.getTableId();
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		int executed = tpm.getExecutedCountByTableId(tableId);
		int all = tpm.getAllByTableId(tableId);
		if(executed==all){
			//tableTask.setCreationDate(new Date(1));
			TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			
			int ret = tableTaskMapper.updateByCreateDate(tableTask);
			
			if(ret>=1){
				logger.info(">>>>>>>>>>>>>>表任务["+tableTask.getTableName()+"]完成标示："+ret);
				return true;
			}else{
				return false;
			}
			
		}
		else{
			return false;
		}
	}
	
	/**
	 * 判断是否表任务分页线程全部执行完成
	 * @return
	 */
	public boolean isTablePagingExecuted(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		int executed = tpm.getExecutedCountByTableId(tableId);
		int all = tpm.getAllByTableId(tableId);
		if(executed==all){
			
			//tableTask.setCreationDate(new Date(1));
			
				return true;
			
		}
		else{
			return false;
		}
	}
	
	/**
	 * 判断是否任务分页线程全部执行完成
	 * @return
	 */
	public boolean isTaskPagingExecuted(String taskId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		int executed = tpm.getExecutedCountByTaskId(taskId);
		int all = tpm.getAllByTaskId(taskId);
		if(executed==all){
			return true;
		}
		else
		   return false;
	}
	/**
	 * 判断是否表分页线程全部执行成功
	 * @return
	 */
	public boolean isSucessTablePagingExecuted(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		int executed = tpm.getCountByStatus(tableId, 2);
		int all = tpm.getAllByTableId(tableId);
		if(executed==all){
			return true;
		}
		else
		   return false;
	}
	
	/**
	 * 更新的表分页线程状态
	 * @return
	 */
	public int updateTablePagingStatus(String id,int status){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		TablePaging tp = new TablePaging();
		tp.setId(id);
		tp.setStatus(status);
		return tpm.updateByPrimaryKeySelective(tp);
	}
	
	/**
	 * 删除表分页线程记录
	 * @return
	 */
	public int deleteTablePagingByTableId(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		return tpm.deleteByTableId(tableId);
	}
	/**
	 * 删除任务分页线程记录
	 * @return
	 */
	public int deleteTablePagingByTaskId(String taskId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		return tpm.deleteByTaskId(taskId);
	}
	
	
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getPretreatSql(String targetOwner,String targetTable,List<TableColumnsTask> list){
		
		String pre_sql="insert into \"" + targetOwner + "\".\"" + targetTable +"\" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			target_insert_coulumn.append("\""+column.getColumnName() + "\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getPretreatSql1(String targetOwner,String targetTable,List<String> cols){
		
		String pre_sql="insert into \"" + targetOwner + "\".\"" + targetTable +"\" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = cols.iterator(); it.hasNext();) {
			String column = (String) it.next();
			target_insert_coulumn.append("\""+column+ "\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getLocalPretreatSql(String tableName,List<TableColumnsTask> list){
		
		String pre_sql="insert into " + tableName +" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			target_insert_coulumn.append("\""+column.getColumnName() + "\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		//logger.debug(pre_sql);
		return pre_sql;		
	}
	
	public String getInforLocalPretreatSql(String tableName,List<TableColumnsTask> list){
		
		String pre_sql="insert into " + tableName +" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			target_insert_coulumn.append(column.getColumnName() + ",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		//logger.debug(pre_sql);
		return pre_sql;		
	}
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * 根据不同数据库，处理INSERT语句
	 * @param dbType 
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getLocalPretreatSql(String dbType, String tableName,List<TableColumnsTask> list){
		String delimiter = "\"";//定界符
		if("MYSQL".equals(dbType)){
			delimiter = "`";
		}else if("INFORMIX".equals(dbType)){
			delimiter = "";
		}
		String pre_sql="insert into " + tableName +" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			target_insert_coulumn.append(delimiter+column.getColumnName() + delimiter+",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		//logger.debug(pre_sql);
		return pre_sql;		
	}
	
	/**
	 * 线程结束（设置表状态）
	 * @param targetTable 
	 * @param targetOwner 
	 * @param targetConn 
	 * @param sourceTable 
	 * @param sourceOwner 
	 * @param sourceConn 
	 * @return
	 */
	public boolean onThreadFinished(TableTask tableTask, Task task ,Connection targetConn, Connection sourceConn){
		
		String tableId = tableTask.getTableId();
		
		String skipDirtyData = tableTask.getSkipDirtyData();
		
		boolean autoCheck = false;//是否开启自动复核。
		long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
		autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
		
		
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableTask)){
			
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			TableTask table = new TableTask();
			
			TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(tableTask.getTableId());
			long sourceTotal=0L;//原表数据量
			long notMaskingTotal =_tableTask.getExecuteCount();//未脱敏的数据量
			if(null!=_tableTask.getSourceCount()){//原表数据量
				sourceTotal = _tableTask.getSourceCount();
			}
			
			long tableTotal = 0L;
			if(null!=_tableTask.getTargetCount()){//脱敏的数据量
				tableTotal = _tableTask.getTargetCount();
			}
			
			table.setTableId(tableId);
			table.setEndDate(new Date());
			//分页表状态：1执行中；2成功；3失败；
			if("Y".equals(skipDirtyData)){//跳过脏数据
				//创建跳过脏数据文件
				if(task.getIsSysCount().equals("Y")){//数据量来源于系统表
					table.setSourceCount(tableTotal);
				}else{
					if((sourceTotal-tableTotal)>0){//产生脏数据,写入到文件
						writeDirtyInfo(task,tableTask,sourceTotal,tableTotal);
					}	
				}
				
				int succ_executed = tpm.getCountByStatus(tableId, 2);//成功数量
				if(succ_executed>=1){//有一条成功就算成功！！！
					if((sourceTotal >=0 && tableTotal > 0 ) || sourceTotal==0){
						if(sourceTotal<=tableTotal){
							table.setStatus(4);
						}else{
							table.setStatus(22);//22成功有脏数据	
						}
						
						if((autoCheck && notMaskingTotal>=noMaskingCount)){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
							table.setStatus(5);
						}
						TableTaskManager.updateTableTask(table);
						logger.info("<"+tableTask.getTableName()+">脱敏成功");
					}
					
					if(sourceTotal > 0 && tableTotal <= 0){//失败
						table.setStatus(5);
						
						if(autoCheck){
							if( notMaskingTotal>=noMaskingCount){
								table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
							}else{
								table.setRetmessage("自动复核不通过的数据丢掉，丢掉的数据量小于未脱敏数据量阈值算成功！");
								table.setStatus(4);
							}
						}else{
							table.setRetmessage("目标表数据量为0！");
						}
						
						TableTaskManager.updateTableTask(table);
						logger.info("<"+tableTask.getTableName()+">脱敏失败");
					}
					//TableTaskManager.updateTableTaskStatus(tableId, 4);
				}else{
					//TableTaskManager.updateTableTaskStatus(tableId, 5);
					
					if(0 == sourceTotal){//源表数据量为0时成功!
						table.setStatus(4);
						logger.info("<"+tableTask.getTableName()+">脱敏成功");
					}else{
						table.setStatus(5);
						
						if((autoCheck && notMaskingTotal>=noMaskingCount)){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
						}
						//table.setRetmessage("跳过脏数据,一个批次的成功提交都没有!");
						logger.error("<"+tableTask.getTableName()+">脱敏失败");
					}
					
					TableTaskManager.updateTableTask(table);
					
				}
				
			}else{//不跳过脏数据
				if(0 == sourceTotal){//源表数据量为0时成功!
					table.setStatus(4);
					TableTaskManager.updateTableTask(table);
					logger.info("<"+tableTask.getTableName()+">脱敏成功");
				}else{
					int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
					if(fail_executed>=1){//有一条失败就算失败！！！
						table.setStatus(5);
						if((autoCheck && notMaskingTotal>=noMaskingCount)){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
						}
						//table.setRetmessage("不跳过脏数据,至少有一个批次的失败提交!");
						TableTaskManager.updateTableTask(table);
						logger.error("<"+tableTask.getTableName()+">脱敏失败");
					}else{
						if((autoCheck && notMaskingTotal>=noMaskingCount)){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
							table.setStatus(5);
						}else{
							table.setStatus(4);	
						}
						TableTaskManager.updateTableTask(table);
						logger.info("<"+tableTask.getTableName()+">脱敏成功");
					}	
				}
			}
			//更新表历史任务状态
			updateTaleHis(tableTask, task);
		}
		return true;
	}
	
	
	/**
	 * 线程结束（设置表状态）
	 * @param targetTable 
	 * @param targetOwner 
	 * @param targetConn 
	 * @param sourceTable 
	 * @param sourceOwner 
	 * @param sourceConn 
	 * @return
	 */
	public boolean onThreadFinished(TableTask tableTask, Task task ,Connection targetConn, Connection sourceConn,long tempClientInfo){
		
		String tableId = tableTask.getTableId();
		
		String skipDirtyData = tableTask.getSkipDirtyData();
		
		boolean autoCheck = false;//是否开启自动复核。
		long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
		autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
		
		
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableTask)){
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			TableTask table = new TableTask();
			
			TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(tableTask.getTableId());
			long sourceTotal=0L;//原表数据量
			long notMaskingTotal =_tableTask.getExecuteCount();//未脱敏的数据量
			if(null!=_tableTask.getSourceCount()){//原表数据量
				sourceTotal = _tableTask.getSourceCount();
			}
			
			long tableTotal = 0L;
			if(null!=_tableTask.getTargetCount()){//脱敏的数据量
				tableTotal = _tableTask.getTargetCount();
			}
			
			table.setTableId(tableId);
			table.setEndDate(new Date());
			//分页表状态：1执行中；2成功；3失败；
			if("Y".equals(skipDirtyData)){//跳过脏数据
				//创建跳过脏数据文件
				if(task.getIsSysCount().equals("Y")){//数据量来源于系统表
					table.setSourceCount(tableTotal);
				}else{
					if((sourceTotal-tableTotal)>0){//产生脏数据,写入到文件
						writeDirtyInfo(task,tableTask,sourceTotal,tableTotal);
					}	
				}
				
				int succ_executed = tpm.getCountByStatus(tableId, 2);//成功数量
				if(succ_executed>=1){//有一条成功就算成功！！！
					if(sourceTotal >=0 && tableTotal > 0){
						if(sourceTotal<=tableTotal){
							table.setStatus(4);
						}else{
							table.setStatus(22);
						}
						if(autoCheck && notMaskingTotal>=noMaskingCount){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
							table.setStatus(5);
						}
						TableTaskManager.updateTableTask(table);
						logger.info("<"+tableTask.getTableName()+">脱敏成功");
					}
					
					if(sourceTotal > 0 && tableTotal <= 0){//失败
						table.setStatus(5);
						if((autoCheck && notMaskingTotal>=noMaskingCount)){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
						}
						TableTaskManager.updateTableTask(table);
						logger.info("<"+tableTask.getTableName()+">脱敏失败");
					}
					//TableTaskManager.updateTableTaskStatus(tableId, 4);
				}else{
					//TableTaskManager.updateTableTaskStatus(tableId, 5);
					
					if(0 == sourceTotal){//源表数据量为0时成功!
						table.setStatus(4);
						logger.info("<"+tableTask.getTableName()+">脱敏成功");
					}else{
						table.setStatus(5);
						if((autoCheck && notMaskingTotal>=noMaskingCount)){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
						}
						//table.setRetmessage("跳过脏数据,一个批次的成功提交都没有!");
						logger.error("<"+tableTask.getTableName()+">脱敏失败");
					}
					
					TableTaskManager.updateTableTask(table);
					
				}
				
			}else{//不跳过脏数据
				if(0 == sourceTotal){//源表数据量为0时成功!
					table.setStatus(4);
					TableTaskManager.updateTableTask(table);
					logger.info("<"+tableTask.getTableName()+">脱敏成功");
				}else{
					int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
					if(fail_executed>=1){//有一条失败就算失败！！！
						table.setStatus(5);
						if((autoCheck && notMaskingTotal>=noMaskingCount)){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
						}
						//table.setRetmessage("不跳过脏数据,至少有一个批次的失败提交!");
						TableTaskManager.updateTableTask(table);
						logger.error("<"+tableTask.getTableName()+">脱敏失败");
					}else{
						if((autoCheck && notMaskingTotal>=noMaskingCount)){
							table.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
							table.setStatus(5);
						}else{
							table.setStatus(4);	
						}
						
						TableTaskManager.updateTableTask(table);
						logger.info("<"+tableTask.getTableName()+">脱敏成功");
					}	
				}
			}
			
			
			if(tempClientInfo==0){
				table.setStatus(4);
				TableTaskManager.updateTableTask(table);
				logger.info("<"+tableTask.getTableName()+">脱敏成功");
			}
			
			//更新表历史任务状态
			updateTaleHis(tableTask, task);
		}
		return true;
	}
	
	/**
	 * 线程结束（设置表状态）
	 * @param tableTmp 
	 * @param sourceConn 
	 * @param tableName 
	 * @return
	 */
	public boolean onLocalThreadFinished(Task task,TableTask tableTask, String tableTmp, Connection sourceConn, String tableName){
		
		
		
		logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!线程结束（设置表状态）开始....");
		Statement st=null;
		String tableId = tableTask.getTableId();
		String skipDirtyData = tableTask.getSkipDirtyData();//是否跳过脏数据
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableTask)){
			logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!线程全部执行完成!!!");
			
			
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			TableTask table = new TableTask();
			//查询脱敏后的完成数量
			TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(tableTask.getTableId());
			long tableTotal=_tableTask.getSourceCount();//原表数据量
			long tableTmpTotal =_tableTask.getTargetCount();//脱敏的数据量
		
			table.setTableId(tableId);
			table.setEndDate(new Date());
			if("Y".equals(skipDirtyData)){//跳过脏数据
				
				//创建跳过脏数据文件
				if((tableTotal-tableTmpTotal)>0){//脱敏后的数量少于原表数量,写入到文件
					logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!跳过脏数据!!!脱敏后的数量少于原表数量!!!");
					writeDirtyInfo(task,tableTask,tableTotal,tableTmpTotal);
				}
			}
			//分页表状态：1执行中；2成功；3失败；
			int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
			if(fail_executed>=1){//有一条失败就算失败！！！
				//TableTaskManager.updateTableTaskStatus(tableId, 5);
				logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!有一条失败就算失败！！！");
				
				if(task.getTaskType().equalsIgnoreCase("LOCALDB")){
					table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE);
					
				}else{
					table.setStatus(5);
				}
				
				
				TableTaskManager.updateTableTask(table);
				
				
				
			}else{
				//TableTaskManager.updateTableTaskStatus(tableId, 4);
				//判断是否删除临时表
				
				SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
				SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(tableTask.getSourceId());
				String dropSql="";
				try {
					String dropTmp = tableTask.getDropTmp();
					if("Y".equalsIgnoreCase(dropTmp)){//删除临时表
						logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!删除临时表开始！！！");
						if(tableTotal==tableTmpTotal){
						
							if("AS400".equalsIgnoreCase(sourceTargetDef.getDataBase())){
								logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!AS400删除临时表开始！！！");
								//从数据库中获取语句
								Helper helper=new Helper();
								dropSql=helper.getSqlByActivityKey(sourceTargetDef.getDataBase().toUpperCase(), "DROP_TABLETMP");
								dropSql=dropSql.replace("$TABLENAME", tableTmp);
							}else{
								
								dropSql="drop table "+tableTmp;
								logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!删除临时表dropSql=:"+dropSql);
							}
							st=sourceConn.createStatement();
							//8为UPDATE方式
							if(_tableTask.getMaskWay() != null && !"8".equals(_tableTask.getMaskWay())){
								st.execute(dropSql);
								logger.info("删除临时表："+dropSql);
								logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!删除临时表成功!");
							}else{
								logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!UPDATE方式脱敏无需删除临时表!");
							}
							if(!"AS400".equalsIgnoreCase(sourceTargetDef.getDataBase())
								&&!"INFORMIX".equalsIgnoreCase(sourceTargetDef.getDataBase())
								&&!"MYSQL".equalsIgnoreCase(sourceTargetDef.getDataBase())
							){
								sourceConn.commit();
								logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!非AS400,INFORMIX,MYSQL连接提交!!");
							}
							table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
						}else{
							
							logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|源表临时表数据量不一致:源表:"+tableTotal+"临时表:"+tableTmpTotal);
							
							table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE);
						}
					}else{
						//不删除临时表
						logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!不删除临时表开始！！！");
						if(tableTotal==tableTmpTotal){
						
							table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
						}else{
							logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|源表临时表数据量不一致:源表:"+tableTotal+"临时表:"+tableTmpTotal);
							
							table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE);
						}
					}
					
					TableTaskManager.updateTableTask(table);
				} catch (SQLException e) {
					logger.error(tableTask.getTableOwner()+"."+tableTask.getTableName()+"|END!删除临时表异常=:"+e.getMessage());
					if("AS400".equalsIgnoreCase(sourceTargetDef.getDataBase())){
						logger.error("AS400本地脱敏删除临时表"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"失败异常:["+e.getMessage()+"]END!继续删除!!");
						try {
							if (null != sourceConn && !sourceConn.isClosed()) {
								// sourceConn.commit();
								sourceConn.close();
							}
						} catch (SQLException e1) {
							// TODO Auto-generated catch block
							e1.printStackTrace();
						}
						
						try {
							As400Broker ob = new As400Broker();
							Connection conn = ob.getAs400ConnById(task.getSourceId());
							
							DBUtils.executeSql(dropSql, conn);
							logger.info("AS400本地脱敏继续删除临时表"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"END!成功!!");
							table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
							TableTaskManager.updateTableTask(table);
							
						} catch (SQLException e1) {
							
							
							if(task.getTaskType().equalsIgnoreCase("LOCALDB")){
								table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_DROPTMP_FAILURE);
							}else{
								table.setStatus(5);
							}
								
							
							table.setRetmessage("AS400本地脱敏继续删除临时表["+tableTmp+"]END!失败!!");
							TableTaskManager.updateTableTask(table);
							
							logger.error(tableTask.getTableName()+"AS400本地脱敏继续删除临时表["+tableTmp+"]END!失败!!");
							
							e1.printStackTrace();
						}
						
					}else{
						
						if(task.getTaskType().equalsIgnoreCase("LOCALDB")){
							table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE);
						}else{
							table.setStatus(5);
						}
						
						table.setRetmessage("删除临时表["+tableTmp+"]END!失败!!");
						TableTaskManager.updateTableTask(table);
						
						logger.error(tableTask.getTableName()+"删除临时表["+tableTmp+"]END!失败!!");
						
						e.printStackTrace();
					}
					
				}finally{
					try {
						if(null!=st){
							st.close();
						}
					} catch (SQLException e) {
						e.printStackTrace();
					}
				}
			}
			//更新表历史任务状态
			updateTaleHis(tableTask, task);
		}
		return true;
	}
	
	/**
	 * 更新表状态
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatus(String  tableId,String retMessage,int status){
        if(null!=retMessage && retMessage.length()>=500){//截取retMessage长度，防止太长，数据库出错
        	retMessage = retMessage.substring(0, 500);
        }
		
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setEndDate(new Date());
		table.setStatus(status);
		table.setRetmessage(retMessage.replace("\"","＂"));
		TableTaskManager.updateTableTask(table);
		
	}
	
	/**
	 * 更新表状态，不含时间
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatusByTableID(String  tableId,String retMessage,int status){
        if(null!=retMessage && retMessage.length()>=500){//截取retMessage长度，防止太长，数据库出错
        	retMessage = retMessage.substring(0, 500);
        }
		
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setStatus(status);
		table.setRetmessage(retMessage.replace("\"","＂"));
		TableTaskManager.updateTableTask(table);
	}
	
	
	/**
	 * 更新表状态，含开始时间
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatusAndStartDateByTableID(String  tableId,int status){
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setStartDate(new Date());
		table.setStatus(status);
		TableTaskManager.updateTableTask(table);
	}
	/**
	 * 更新表状态
	 * @param tableId
	 * @param old_status
	 * @param new_status
	 */
	public void updateTableTaskStatus(String  tableId,int old_status,int new_status){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
		table.setStartDate(new Date());
		table.setStatus(new_status);
		
		TableTaskManager.updateStatusTableTask(table,old_status);
		
	}
	
	
	/**将跳过脏数据的脱敏任务信息写入到文件
	 * @param tableTask 表任务
	 * @param tableTotal 目标表数量
	 * @param sourceTotal 源表数量
	 */
	public void writeDirtyInfo(Task task,TableTask tableTask, long sourceTotal, long tableTotal){
		String logFilePath = ParamUtil.getParamValue("LOG_FILE_PATH")+"dirtyData";
		FileUtils.mkDir(logFilePath);
		Date date=new Date();
    	SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMdd");
    	String format = formatter.format(date);
		String fileName=logFilePath+"/"+task.getTaskName()+"_"+format;
		try {
			FileUtils.mkFile(fileName);
		} catch (IOException e) {
			logger.error("创建跳过脏数据文件出错!");
			e.printStackTrace();
		}
		//写入文件
		BufferedWriter writer=null;
		try {
			writer=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(fileName,true)));
			writer.write("表名: "+tableTask.getTableOwner()+"."+tableTask.getTableName()+"   跳过数量 : "+(sourceTotal-tableTotal));
			writer.newLine();
			writer.flush();
		} catch (Exception e) {
			logger.error("跳过脏数据信息写入到文件错误!");
		}finally{
			if(null!=writer){
				try {
					writer.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				writer=null;
			}
		}
	}
	
	
	/**
	 * 更新表数据量
	 * @param tableId
	 * @param status
	 */
	public void superupdateTableTaskCount(String  tableId,long sourceCount){
		
		TableTaskManager.updateTableTaskCount(tableId,sourceCount);
		
	}
	
	public static void updateTableTargetCount(String tableID, long l) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		tm.updateSourceCount(tableID,l);
	}
	
	
	/**
	 * 更新表状态不更新启动结束时间
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatusRetMessage(String  tableId,String retMessage,int status){
		
        if(null!=retMessage && retMessage.length()>=500){//截取retMessage长度，防止太长，数据库出错
        	retMessage = retMessage.substring(0, 500);
        }
        
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
	//	table.setEndDate(new Date());
		
		table.setStatus(status);
		table.setRetmessage(retMessage);
		TableTaskManager.updateTableTask(table);
		
	}
	
	/**
	 * informix从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getInformixPretreatSql(String targetOwner,String targetTable,List<TableColumnsTask> list){
		String pre_sql="insert into " + targetOwner + "." + targetTable +" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			target_insert_coulumn.append(column.getColumnName() + ",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getOraclePretreatSql(String targetOwner,String targetTable,List<TableColumnsTask> list){
		
		String pre_sql="insert into \"" + targetOwner + "\".\"" + targetTable +"\" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			
			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				if(column.getColumnName().indexOf("xml☆☆")==0){
					continue;
				}
			}
			
			target_insert_coulumn.append("\""+column.getColumnName() + "\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getKingBasePretreatSql(String targetOwner,String targetTable,List<TableColumnsTask> list){
		
		String pre_sql="insert into \"" + targetOwner + "\".\"" + targetTable +"\" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			
			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				if(column.getColumnName().indexOf("xml☆☆")==0){
					continue;
				}
			}
			
			target_insert_coulumn.append("\""+column.getColumnName() + "\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	public void turnOffIdentityInsert(Connection conn ,TableTask tableTask){
		if(null!=conn&&tableTask!=null){
			String sqlIdentity = "select is_identity from sys.columns where object_id =(select object_id from sys.tables where name ='TABLENAME' and schema_id = (select schema_id from sys.schemas where name ='OWNER')) ";
			sqlIdentity = sqlIdentity.replace("TABLENAME",tableTask.getTableName()).replace("OWNER", tableTask.getTableOwner());
			String sql = "SET IDENTITY_INSERT "+tableTask.getTableOwner()+"."+tableTask.getTableName() +" ON";
			Statement st =null;
			ResultSet rs  =null;
			try {
				st = conn.createStatement();
			} catch (SQLException e1) {
				e1.printStackTrace();
			}
			try {
				rs = st.executeQuery(sqlIdentity);
				while(null!=rs&&rs.next()){
					if(true ==rs.getBoolean(1)){
						st.execute(sql);
						return;
					}
				}
				
			} catch (SQLException e) {
				e.printStackTrace();
			}finally{
				if(st!=null){
					try {
						st.close();
						st = null;
					} catch (SQLException e) {
						e.printStackTrace();
					}
				}
				if(rs!=null){
					try {
						rs.close();
						rs = null;
					} catch (SQLException e) {
						e.printStackTrace();
					}
				}
				sqlIdentity =null;
				sql = null;
			}
		}
		else{
			throw new NullPointerException(" 连接或表任务为空");
		}
	}
	
	
	/**
	 * 更新目标表数量
	 * @param tableId
	 * @param old_status
	 * @param new_status
	 */
	public void updateTableTaskTargetCount(String  tableId,long targetCount){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
		table.setTargetCount(targetCount);
		
		TableTaskManager.updateTableTaskByTableTask(table);
		
	}
	
	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(TableTask tableTask, Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
		TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
	
	
	/**
	 * 检查Sql异常,如果是配置的异常比如空间不足等,就终止线程池整个任务结束!
	 * @param errorCode
	 * @param task_id
	 * @param pool
	 */
	public void examineSqlException(int errorCode,String task_id,ThreadPool pool){
		/*try {
			Thread.sleep(30000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}*/
		//errorCode = 8888;
		logger.error(">>>错误码===:"+errorCode);
		Map STOP_POOL_ERROR_CODE_MAP = DictUtil.dicMap.get("STOP_POOL_ERROR_CODE");
		
		if(null != STOP_POOL_ERROR_CODE_MAP && STOP_POOL_ERROR_CODE_MAP.get(String.valueOf(errorCode)) != null){
			logger.error(STOP_POOL_ERROR_CODE_MAP.get(errorCode)+";任务异常结束!");
			if(null!= pool){
				pool.IS_POOL_STOP=true;	
			}
			
			TaskManager.updateTaskMessage(task_id,(String)STOP_POOL_ERROR_CODE_MAP.get(String.valueOf(errorCode)),TaskStatusContants.TASK_STATUS_FAILURE);
			
				/*if (null != pool) {
					TaskManager.updateTaskMessage(task_id,(String)STOP_POOL_ERROR_CODE_MAP.get(String.valueOf(errorCode)),5);
					TaskManager.taskMap.remove(task_id);
					pool.destroyPool();
					ThreadPoolExecutor executor = pool.pausableThreadPool;
					if(null!=pool.pausableThreadPool){
						pool.pausableThreadPool.shutdown();
						// 销毁任务释放资源
						executor.shutdownNow();
					}
					pool.IS_POOL_STOP = true;
					while (true) {
						if (executor.isTerminated()) {
							TaskManager.taskMap.remove(task_id);
							break;
						}
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
					}
				
				}*/
			
		}
		
	}
	
	/**
	 * 检查Sql异常,如果是配置的异常比如空间不足等,就终止线程池整个任务结束!
	 * @param errorCode
	 * @param task_id
	 * @param pool
	 */
	public void examineSqlException(int errorCode,String task_id,ThreadPool copyPool,ThreadPool maskingPool){
		/*try {
			Thread.sleep(30000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}*/
		//errorCode = 8888;
		Map STOP_POOL_ERROR_CODE_MAP = DictUtil.dicMap.get("STOP_POOL_ERROR_CODE");
		
		if(null != STOP_POOL_ERROR_CODE_MAP && STOP_POOL_ERROR_CODE_MAP.get(String.valueOf(errorCode)) != null){
				logger.error(STOP_POOL_ERROR_CODE_MAP.get(errorCode)+";任务异常结束!");
				if(null!= copyPool){
					copyPool.IS_POOL_STOP=true;	
				}
				
				if(null!= maskingPool){
					maskingPool.IS_POOL_STOP=true;	
				}
				
			TaskManager.updateTaskMessage(task_id,(String)STOP_POOL_ERROR_CODE_MAP.get(String.valueOf(errorCode)),5);
				
			
		}else{
			if(errorCode == 9999){

				if(null!= copyPool){
					copyPool.IS_POOL_STOP=true;	
				}
				
				if(null!= maskingPool){
					maskingPool.IS_POOL_STOP=true;	
				}
				
			TaskManager.updateTaskMessage(task_id,"数据库连接异常!",5);
				
			}
		}
		
	}
	
	/**
	 * 
	 * zxs  2017-07-29
	 *根据id 获得源或者目标的对象
	 * @param sourceOrTargetID
	 * @return
	 */
	public SourceTargetDef  getSourceOrTargetDef(String sourceOrTargetID){
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef  =  sourceTargetDefMapper.selectByPrimaryKey(sourceOrTargetID);
		return sourceTargetDef;
	}
	
	
	
	public String getColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			stringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
		}	
		String columns = stringBuffer.toString();
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}
	
	/**
	 * 对于无头文件无列名的情况,查询目标表的列
	 * @param targetConn
	 * @param targetTableOwner
	 * @param string
	 * @param tarTableName
	 * @return
	 * @throws SQLException 
	 */
	public List<String> getTargetColStr(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException {
		List<String> list = new ArrayList<String>();
		Helper helper=new Helper();
		String get_col_map = null;
		if(sourceDataBaseType.equals("ORACLE")){
			get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_COL_F2D_MAP");
		}else{
			get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_COL_MAP");
		}
		get_col_map=get_col_map.replace("$OWNER", tableOwner);
		get_col_map=get_col_map.replace("$TABLENAME", tarTableName);
		
		Statement st = targetConn.createStatement();
		
		logger.info("get_col_map==:"+get_col_map);
		ResultSet rs = st.executeQuery(get_col_map);
		
		while(rs.next()){
			list.add(rs.getString(1));
		}
		
		if(null!=st){
			st.close();
		}
		if(null!=rs){
			rs.close();
		}
		return list;
	}
	
	
	
	
	
	/**
	 * 获取表任务
	 * @param tableId
	 */
	public TableTask getTableTaskByID(String  tableId){
		
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		
		
		TableTask tableTask = ttm.selectByPrimaryKey(tableId); 
		
		return tableTask;
		
		
	}
	
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getCirroPretreatSql(String targetOwner,String targetTable,List<TableColumnsTask> list){
		
		String pre_sql="insert into \"" + targetOwner + "\".\"" + targetTable +"\" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			
			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				if(column.getColumnName().indexOf("xml☆☆")==0){
					continue;
				}
			}
			
			target_insert_coulumn.append("\""+column.getColumnName() + "\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}

	
}
