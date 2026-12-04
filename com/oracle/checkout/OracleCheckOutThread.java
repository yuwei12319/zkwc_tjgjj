package com.oracle.checkout;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.checkout.CheckOutThread;
import com.core.pool.ThreadPool;
import com.core.utils.DBUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.CheckoutTableMapper;
import com.zhhr.entity.CheckoutNotMaskingContent;
import com.zhhr.entity.CheckoutTable;
import com.zhhr.entity.CheckoutTableMaskingCol;
import com.zhhr.entity.CheckoutTableUniqueCol;
import com.zhhr.entity.CheckoutTask;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

/**
 * oracle数据校验线程
 * @author yuw
 */
public class OracleCheckOutThread extends CheckOutThread implements Runnable {

	Logger logger = Logger.getLogger(OracleCheckOutThread.class);
	ThreadPool pool=null;
	CheckoutTask task;
	CheckoutTable tableTask;
	
	public OracleCheckOutThread(ThreadPool pool,CheckoutTask task,CheckoutTable tableTask) {
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
	}

	public Connection getDbConnection(String sourceTargetId) throws Exception {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId,null);
		return conn;
	}

	public void run() {
		//更新表任务的开始时间
		super.updateStartDate(this.tableTask);
		logger.info(this.tableTask.getSourceOwner() + "."+ this.tableTask.getTableName() + "线程启动!");
		CheckoutTableMapper ctm = (CheckoutTableMapper)SpringUtil.getBean("checkoutTableMapper");
		
		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = null;
		Connection targetConn = null;
		boolean flag = false;
		try {
			sourceConn = getDbConnection(this.task.getSourceId());
			logger.info(this.tableTask.getSourceOwner() + "."+ this.tableTask.getTableName() + "线程获取源连接成功!");
			targetConn = getDbConnection(this.task.getTargetId());
			logger.info(this.tableTask.getSourceOwner() + "."+ this.tableTask.getTableName() + "线程获取目标连接成功!");
		} catch (Exception e) {
			logger.error(this.tableTask.getSourceOwner() + "."+ this.tableTask.getTableName() + "线程获取连接异常:" + e.getMessage());
			CheckoutTable table_file = new CheckoutTable();
			table_file.setCheckoutTableId(this.tableTask.getCheckoutTableId());
			table_file.setStatus(2);//不正常
			table_file.setRetmessage("获取链接失败!"+e.getMessage());
			table_file.setEndDate(new Date());
			ctm.updateByPrimaryKey(table_file);
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
					targetConn = null;
				}
			} catch (SQLException e1) {
				e1.printStackTrace();
			}
			return;
		}
		
		try {
			//获取当前表对应的要校验的列
			List<CheckoutTableMaskingCol> maskingCols = super.getMaskingColsByTableId(this.tableTask.getCheckoutTableId());
			//获取当前表对应的唯一索引列
			List<CheckoutTableUniqueCol> uniqueCols = super.getUniqueColsByTableId(this.tableTask.getCheckoutTableId());
			
			//原表名
			String tableName = "\""+tableTask.getSourceOwner()+"\".\""+tableTask.getTableName()+"\"";
			//目标表名
			String targetTableName = "\""+tableTask.getTargetOwner()+"\".\""+tableTask.getTableName()+"\"";
			//定义所需要的变量
			String querySql = "";
			Long sourceCount = null;//源的数量
			Long targetCount = null;//目标的数量
			Long distSourceCount = null;//去重的源数量
			Long distTargetCount = null;//去重的目标数量
			for (CheckoutTableMaskingCol maskCol : maskingCols) {//遍历列
				String retMessage = "";
				//每次循环初始化变量
				sourceCount = null;
				targetCount = null;
				distSourceCount = null;
				distTargetCount = null;
				try {
					if("Y".equalsIgnoreCase(maskCol.getDataCountCheckout())){//数据量校验
						//查询原表数据量
						querySql = "select count(*) from "+tableName;
						sourceCount = DBUtils.queryCount(querySql, sourceConn);
						//查询目标表数据量
						querySql = "select count(*) from "+targetTableName;
						targetCount = DBUtils.queryCount(querySql, targetConn);
						maskCol.setSourceCount(sourceCount);
						maskCol.setTargetCount(targetCount);
						if(!sourceCount.equals(targetCount)){
							flag = true;
							//数据量不同
							retMessage += "源表数据量与目标表数据不同;";
						}
					}
				} catch (Exception e) {
					logger.error(this.tableTask.getSourceOwner() + "."+ this.tableTask.getTableName()+
							maskCol.getMaskingColName()+"数据量校验异常!!");
					retMessage +="数据量校验异常;";
					e.printStackTrace();
					flag = true;
				}
				
				try {
					if("Y".equalsIgnoreCase(maskCol.getDataDistinctCheckout())){//去重数据量校验
						//查询去重原表数据量
						querySql = "select count(distinct \""+maskCol.getMaskingColName()+"\") from "+tableName;
						distSourceCount = DBUtils.queryCount(querySql, sourceConn);
						//查询去重目标表数据量
						querySql = "select count(distinct \""+maskCol.getMaskingColName()+"\") from "+targetTableName;
						distTargetCount = DBUtils.queryCount(querySql, targetConn);
						maskCol.setDistinctColSourceCount(distSourceCount);
						maskCol.setDistinctColTargetCount(distTargetCount);
						if(!distSourceCount.equals(distTargetCount)){
							flag = true;
							//数据量不同
							retMessage += "去重源表数据量与去重目标表数据不同;";
						}
					}
				} catch (Exception e) {
					logger.error(this.tableTask.getSourceOwner() + "."+ this.tableTask.getTableName()+
							maskCol.getMaskingColName()+"去重数据量校验异常!!");
					retMessage +="去重数据量校验异常;";
					e.printStackTrace();
					flag = true;
				}
				
				try {
					if("Y".equalsIgnoreCase(maskCol.getDataContent())){//数据内容校验
						if(null == uniqueCols || uniqueCols.size()==0){
							flag=true;
							logger.error("数据内容校验下唯一索引列不能为空;");
							throw new RuntimeException();
						}
						//拼接唯一索引列
						String uniqueColsStr= super.getUniqueColsStr(uniqueCols);
						querySql = "select "+uniqueColsStr+"\""+maskCol.getMaskingColName()+"\" from "+
							tableName+" where rownum <=" +this.task.getCheckoutCount();
						List<HashMap<String,String>> listMap = DBUtils.getListMap(querySql, sourceConn);
						Map<String,String> dateMap= DBUtils.getDateMap(querySql,sourceConn);
						long record = listMap.size();
						for (HashMap<String, String> map : listMap){
							if(null==map){
								logger.info("当前列为空!");
								continue;
							}
							//查询目标表数据
							querySql = super.getTargetQuerySql(map,targetTableName,maskCol.getMaskingColName(),dateMap);
							logger.debug("内容校验的查询目标sql>>>>"+querySql);
							String colValue = DBUtils.getColStr(querySql, targetConn);
							if(colValue!=null && colValue.equalsIgnoreCase((String) map.get(maskCol.getMaskingColName()))){
								flag=true;
								--record;
								CheckoutNotMaskingContent notMaskingContent = new CheckoutNotMaskingContent();
								notMaskingContent.setMaskingColContentId(UUIDUtil.getUUID());
								notMaskingContent.setCheckoutTableId(tableTask.getCheckoutTableId());
								notMaskingContent.setMaskingColId(maskCol.getMaskingColId());
								notMaskingContent.setColName(maskCol.getMaskingColName());
								notMaskingContent.setColContent(colValue);
								notMaskingContent.setCreationDate(new Date());
								notMaskingContent.setCreatedBy(maskCol.getCreatedBy());
								super.insertNotMaskingContent(notMaskingContent);
							}else if(null == colValue && null !=map.get(maskCol.getMaskingColName())){
								flag=true;
								--record;
								CheckoutNotMaskingContent notMaskingContent = new CheckoutNotMaskingContent();
								notMaskingContent.setMaskingColContentId(UUIDUtil.getUUID());
								notMaskingContent.setCheckoutTableId(tableTask.getCheckoutTableId());
								notMaskingContent.setMaskingColId(maskCol.getMaskingColId());
								notMaskingContent.setColName(maskCol.getMaskingColName());
								notMaskingContent.setColContent("null");
								notMaskingContent.setCreationDate(new Date());
								notMaskingContent.setCreatedBy(maskCol.getCreatedBy());
								super.insertNotMaskingContent(notMaskingContent);
							}
						}
						maskCol.setMaskingColSourceCount((long)listMap.size());
						maskCol.setMaskingColTargetCount(record);
					}
				} catch (Exception e) {
					logger.error(this.tableTask.getSourceOwner() + "."+ this.tableTask.getTableName()+
							maskCol.getMaskingColName()+"数据内容校验异常!!");
					retMessage +="数据内容校验异常;";					
					e.printStackTrace();
					flag = true;
				}
				//更新列任务
				maskCol.setRetmessage(retMessage);
				super.updateMaskCol(maskCol);
			}
			if(flag){//有错误的列,修改表任务
				super.updateTableStatusAndEndDate(this.tableTask,2);//不正常
			}else{//没有错误的列,更新表任务
				super.updateTableStatusAndEndDate(this.tableTask,1);//正常
			}
		} catch (Exception e) {
			CheckoutTable table_file = new CheckoutTable();
			table_file.setCheckoutTableId(this.tableTask.getCheckoutTableId());
			table_file.setStatus(2);//不正常
			table_file.setRetmessage("脱敏校验失败!"+e.getMessage());
			table_file.setEndDate(new Date());
			ctm.updateByPrimaryKey(table_file);
			e.printStackTrace();
		}finally{
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
					targetConn = null;
				}
			} catch (SQLException e1) {
				e1.printStackTrace();
				logger.error(this.tableTask.getSourceOwner() + "."+ this.tableTask.getTableName()+"关闭链接异常!!");
			}
		}
		
		logger.info(this.tableTask.getSourceOwner() + "." + this.tableTask.getTableName() + "线程结束!");
	}

}
