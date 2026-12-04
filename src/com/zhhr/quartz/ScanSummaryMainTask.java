package com.zhhr.quartz;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Component;  
import com.zhhr.dao.SensitiveColRateSummaryMapper;
import com.zhhr.util.SpringUtil;

/**
 * 定时统计扫描信息任务
 * @author yuw
 *
 */

public class ScanSummaryMainTask  {
	
	Logger logger=Logger.getLogger(ScanSummaryMainTask.class);
	
	
	 public static final String url = "jdbc:mysql://172.16.1.204/zhubanben103312_yuw";  
	    public static final String name = "com.mysql.jdbc.Driver";  
	    public static final String user = "root";  
	    public static final String password = "p@ssword";  
	  
	    public static Connection conn = null;  
	    public static PreparedStatement pst = null;  
	    
	    public static Connection  getCon(){
	    	try {  
	            Class.forName(name);//指定连接类型  
	            conn = DriverManager.getConnection(url, user, password);//获取连接  
	            conn.setAutoCommit(false);
	            System.out.println("连接成功!");
	    	}catch(Exception e){
	    	e.printStackTrace();	
	    	}
	    	return conn;
	    }
	    
	   


	 public static void main(String[] arg) throws SQLException{
Connection conn = null; 
		 
		 conn = getCon();
		 ScanSummaryMainTask ScanSummaryMainTask = new ScanSummaryMainTask();
		 
		 
		 ScanSummaryMainTask.insertSensitiveColRateSummary(conn);//4.1	敏感字段占比统计
		 ScanSummaryMainTask.insertSensitiveTypeRateSummary(conn);//4.2	敏感类型占比统计   
		 ScanSummaryMainTask.insertSensitiveTypeTotalRateSummary(conn);//4.3	敏感类型总体占比统计
		 ScanSummaryMainTask.insertSensitiveItemRateSummary(conn);//4.4	敏感项匹配率统计
		 ScanSummaryMainTask.insertSensitiveItemTotalRateSummary(conn);//1.5敏感项总体匹配率统计表
		 ScanSummaryMainTask.insertScanSuccessRateSummary(conn);//1.6扫描成功率统计表
		 ScanSummaryMainTask.insertScanTaskRuntimeSummary(conn);// 1.7扫描任务执行时间统计
		 ScanSummaryMainTask.insertScanTaskItemTotalSummary(conn);//1.8扫描任务分类型总体统计表
	 }  
	 
	 /**
	  * 4.2	敏感类型占比统计   
	  *  数据源类型    数据源   表个数     字段总数    敏感项类型     敏感项个数   敏感项占比
	 * @throws SQLException 
	  */
	 public void insertSensitiveTypeRateSummary( Connection conn) throws SQLException{
		 String truncateDataSql = "truncate table hd_sensitive_type_rate_summary";
			 long startDate = System.currentTimeMillis();
			 executeSql(truncateDataSql,conn);
			 
			 logger.info("	敏感类型占比统计   hd_sensitive_type_rate_summary清除成功！");
			 StringBuffer queryInsertSql = new StringBuffer();
			 //select   media_type,data_base,source_name,count_table,sum_col,element_type,count_element_col,count_element,element_col_rate
			// from hd_sensitive_type_rate_summary
			 queryInsertSql.append("insert into hd_sensitive_type_rate_summary(media_type,data_base,source_name,count_table,sum_col,");
			 queryInsertSql.append("element_type,count_element_col,count_element,element_col_rate) ");
			 queryInsertSql.append("select ");
			 queryInsertSql.append(" max(scstv.media_type) media_type,max(data_base) data_base,max(source_name)");
			 queryInsertSql.append(",max(setv.count_element_tab) count_element_tab,max(sev.sum_col ) sum_col,secv.element_name");
			 queryInsertSql.append(",max(count_element_col) count_element_col,count(setv.element_name) count_element");
			 queryInsertSql.append(",(max(count_element_col)/max(sev.sum_col ))*100 as element_rate ");
			 queryInsertSql.append(" from scan_element_col_view secv,");
			 queryInsertSql.append("scan_element_table_view setv,");
			 queryInsertSql.append("scan_count_souce_type_view scstv,");
			 queryInsertSql.append("sum_element_view sev ");
			 queryInsertSql.append("where secv.scan_task_id = setv.scan_task_id and sev.scan_task_id=setv.scan_task_id ");
			 queryInsertSql.append("and setv.scan_task_id = scstv.scan_task_id");
			 queryInsertSql.append(" group by element_name,media_type,data_base");
			 
			 try{
				 executeSql(queryInsertSql.toString(),conn);
			 }catch(Exception e){
				 logger.error(" 4.2	敏感类型占比统计 数据导入异常！"+e.getMessage()+"||queryInsertSql=:"+queryInsertSql.toString());
				 e.printStackTrace();
			 }
			
			 
			 long endDate = System.currentTimeMillis();
			 
			 logger.info("敏感类型占比统计hd_sensitive_type_rate_summary复制试图数据成功！"+((endDate-startDate)/1000)+"秒！");
		 
	 }
	 
	 /**
	  * 4.3	敏感类型总体占比统计
	  * 数据源个数   总表数  总字段数  敏感项类型   敏感项个数   敏感项占比
	 * @throws SQLException 
	  */
	 public void insertSensitiveTypeTotalRateSummary( Connection conn) throws SQLException{

		 String truncateDataSql = "truncate table hd_sensitive_type_total_rate_summary";
			 
			 long startDate = System.currentTimeMillis();
			 executeSql(truncateDataSql,conn);
			 
			 logger.info("敏感类型总体占比统计hd_sensitive_type_total_rate_summary清除成功！");
			 StringBuffer queryInsertSql = new StringBuffer();
			 
			 queryInsertSql.append("insert into hd_sensitive_type_total_rate_summary(count_source,count_table,element_type,count_element,sum_all_col,sum_col,element_col_rate)");
			 queryInsertSql.append(" select  count(source_name) count_source,sum(setv.count_element_tab) count_tab,");
			 queryInsertSql.append(" secv.element_name, count(setv.element_name) count_element  ,max(sev.sum_all_col) sum_all_col ");
			 queryInsertSql.append(",max(secv.sum_col) sum_col,  ((max(secv.sum_col))/max(sev.sum_all_col))*100 as element_rate");
			 queryInsertSql.append(" from sum_all_col_element_view secv, scan_element_table_view setv,");
			 queryInsertSql.append(" scan_count_souce_type_view scstv, sum_all_element_view sev ");
			 
			 queryInsertSql.append(" where secv.scan_task_id = setv.scan_task_id and setv.scan_task_id = scstv.scan_task_id ");
			 
			 queryInsertSql.append("  group by element_name");
			 
			 try{
				 executeSql(queryInsertSql.toString(),conn);
			 }catch(Exception e){
				 logger.error(" 4.3	敏感类型总体占比统计数据导入异常！"+e.getMessage()+"||queryInsertSql=:"+queryInsertSql.toString());
				 e.printStackTrace();
			 }
			 
			 long endDate = System.currentTimeMillis();
			 
			 logger.info("敏感类型总体占比统计hd_sensitive_type_total_rate_summary复制试图数据成功！"+((endDate-startDate)/1000)+"秒！");
		 
	 }
	/**
	 *  4.1	敏感字段占比统计
	 *  数据源类型   数据源   表格个数  字段总数  敏感类型个数  敏感字段数  敏感字段占比
	 * @param scrsMp
	 * @throws SQLException 
	 */
	 public void insertSensitiveColRateSummary( Connection conn) throws SQLException{
	 String truncateDataSql = "truncate table hd_sensitive_col_rate_summary";
		 long startDate = System.currentTimeMillis();
		 executeSql(truncateDataSql,conn);
		 logger.info("敏感字段占比统计hd_sensitive_col_rate_summary清除成功！");
		 StringBuffer queryInsertSql = new StringBuffer();
		 queryInsertSql.append("insert into hd_sensitive_col_rate_summary(media_type,data_base,source_name,count_table,count_col,count_element_type,");
		 queryInsertSql.append("count_element_col,element_col_rate) ");
		 queryInsertSql.append("select ");
		 queryInsertSql.append("media_type,data_base, data_base,sum(count_table) count_table,sum(count_col) count_col,sum(count_element ) count_element_type");
		 queryInsertSql.append(",sum(count_element_col) count_element_col,((sum(count_element_col)/sum(count_col))*100) as element_col_rate");
		 queryInsertSql.append(" from  ");
		 queryInsertSql.append("scan_count_souce_type_view st , ");
		 queryInsertSql.append("scan_count_element_colname_view elcol,");
		 queryInsertSql.append("scan_count_colname_view col,  ");
		 queryInsertSql.append("scan_count_element_view ele ");
		 queryInsertSql.append("where  st.scan_task_id =  elcol.scan_task_id and  ");
		 queryInsertSql.append(" st.scan_task_id = col.scan_task_id and  st.scan_task_id = ele.scan_task_id");
		 queryInsertSql.append(" group by media_type,data_base");
		 
		 try{
			 executeSql(queryInsertSql.toString(),conn);
		 }catch(Exception e){
			 logger.error(" 4.1	敏感字段占比统计数据导入异常！"+e.getMessage()+"||queryInsertSql=:"+queryInsertSql.toString());
			 e.printStackTrace();
		 }
		 long endDate = System.currentTimeMillis();
		 logger.info("敏感字段占比统计hd_sensitive_col_rate_summary复制试图数据成功！"+((endDate-startDate)/1000)+"秒！");
	 }

	 
	 
	 /**
	  * 1.4      敏感项匹配率统计
	 * @throws SQLException 
	  */
	 public void insertSensitiveItemRateSummary( Connection conn) throws SQLException{
		 String truncateDataSql = "truncate table hd_sensitive_item_rate_summary";
			 long startDate = System.currentTimeMillis();
			 executeSql(truncateDataSql,conn);
			 logger.info("1.4敏感项比配率统计表hd_sensitive_col_rate_summary清除成功！");
			 StringBuffer queryInsertSql = new StringBuffer();
			 queryInsertSql.append("insert into hd_sensitive_item_rate_summary(media_type,data_base,source_name,count_table,count_element,sum_col,less60sum,greater60sum,less60sum_rate) ");
			 queryInsertSql.append(" select seay.media_type,seay.data_base,max(seay.source_name),");
			 queryInsertSql.append("sum(seay.count_element_tab),sum(seay.count_element),sum(seay.sum_col)");
			 queryInsertSql.append(",ifnull(sum(lt6v.lessthanorequal60),0) less60sum");
			 queryInsertSql.append(",ifnull(sum(gte6v.greaterthanorequal60),0) greater60sum");
			 queryInsertSql.append(",(ifnull(sum(lt6v.lessthanorequal60),0)/(ifnull(sum(lt6v.lessthanorequal60),0) + ifnull(sum(gte6v.greaterthanorequal60),0)))*100 as less60sum_rate ");
			 queryInsertSql.append("from source_element_all_view seay left join LessThan60_view lt6v on  seay.scan_task_id=lt6v.scan_task_id ");
			 queryInsertSql.append("left join GreaterThanOrEqual60_view gte6v on seay.scan_task_id=gte6v.scan_task_id ");
			 queryInsertSql.append("group by seay.media_type,seay.data_base");
			 
			 try{
				 executeSql(queryInsertSql.toString(),conn);
			 }catch(Exception e){
				 
				 logger.error(" 1.4      敏感项匹配率统计数据导入异常！"+e.getMessage()+"||queryInsertSql=:"+queryInsertSql.toString());
				 e.printStackTrace();
			 }
			 long endDate = System.currentTimeMillis();
			 logger.info("1.4敏感项比配率统计表hd_sensitive_item_rate_summary复制试图数据成功！"+((endDate-startDate)/1000)+"秒！");
		 }
	 
	 
	 /**
	  *1.5敏感项总体匹配率统计表
	 * @throws SQLException 
	  */
	 public void insertSensitiveItemTotalRateSummary( Connection conn) throws SQLException{
		 String truncateDataSql = "truncate table hd_sensitive_item_total_rate_summary";
			 long startDate = System.currentTimeMillis();
			executeSql(truncateDataSql,conn);
			
			 logger.info("1.5敏感项总体匹配率统计表hd_sensitive_item_total_rate_summary清除成功！");
			 StringBuffer queryInsertSql = new StringBuffer();

			 queryInsertSql.append("insert into hd_sensitive_item_total_rate_summary(ATTRIBUTE1,data_base,count_source,count_table,ATTRIBUTE5,sum_col,less60sum,greater60sum,less60sum_rate)"); 
			 queryInsertSql.append("select max(media_type) media_type,'大数据' as data_base,");
			 queryInsertSql.append("ifnull(sum(count_source),0) count_source ,ifnull(sum(count_element_tab),0) count_element_tab,");
			 queryInsertSql.append("ifnull(sum(count_element),0) count_element,ifnull(sum(sum_col),0) sum_col,");
			 queryInsertSql.append("ifnull(sum(less60sum),0) less60sum,ifnull(sum(greater60sum),0) greater60sum,");
			 queryInsertSql.append("ifnull(sum(lessthanorequal60)/sum(lessthanorequal60andgreaterthanorequal60),0) less60sum_rate from ");
			 queryInsertSql.append("(select media_type,data_base,count(source_name) count_source,sum(count_element_tab) count_element_tab,sum(count_element) count_element,");
			 queryInsertSql.append("sum(sum_col) sum_col,sum(less60sum) less60sum,sum(greater60sum) greater60sum,sum(lessthanorequal60) lessthanorequal60,");
			 queryInsertSql.append("(sum(lessthanorequal60)+sum(greaterthanorequal60)) lessthanorequal60andgreaterthanorequal60 ");
			 queryInsertSql.append("from (select seay.media_type,seay.data_base,seay.source_name,seay.count_element_tab,seay.count_element,");
			 queryInsertSql.append("seay.sum_col,ifnull(lt6v.lessthanorequal60,0) less60sum,ifnull(gte6v.greaterthanorequal60,0) greater60sum,");
			 queryInsertSql.append("ifnull(lt6v.lessthanorequal60,0) lessthanorequal60,");
			 queryInsertSql.append("ifnull(gte6v.greaterthanorequal60,0)  greaterthanorequal60 ");
			 queryInsertSql.append("from source_element_all_view seay left join LessThan60_view lt6v on  seay.scan_task_id=lt6v.scan_task_id ");
			 queryInsertSql.append("left join GreaterThanOrEqual60_view gte6v on seay.scan_task_id=gte6v.scan_task_id where ( data_base='HIVE' or data_base='HBASE') or media_type='HDFS' ");
			 queryInsertSql.append(") aa group by media_type,data_base) ss ");
			 queryInsertSql.append("union all ");
			 queryInsertSql.append("select max(media_type) media_type,'文件' as data_base,");
			 queryInsertSql.append("ifnull(sum(count_source),0) count_source ,ifnull(sum(count_element_tab),0) count_element_tab,");
			 queryInsertSql.append("ifnull(sum(count_element),0) count_element,ifnull(sum(sum_col),0) sum_col,");
             queryInsertSql.append("ifnull(sum(less60sum),0) less60sum,ifnull(sum(greater60sum),0) greater60sum,");
             queryInsertSql.append("ifnull(sum(lessthanorequal60)/sum(lessthanorequal60andgreaterthanorequal60),0) less60sum_rate from "); 
             queryInsertSql.append("(select media_type,data_base,count(source_name) count_source,sum(count_element_tab) count_element_tab,sum(count_element) count_element,");
             queryInsertSql.append("sum(sum_col) sum_col,sum(less60sum) less60sum,sum(greater60sum) greater60sum,sum(lessthanorequal60) lessthanorequal60,");
             queryInsertSql.append("(sum(lessthanorequal60)+sum(greaterthanorequal60)) lessthanorequal60andgreaterthanorequal60 ");
             queryInsertSql.append("from (select seay.media_type,seay.data_base,seay.source_name,seay.count_element_tab,seay.count_element,");
             queryInsertSql.append("seay.sum_col,ifnull(lt6v.lessthanorequal60,0) less60sum,ifnull(gte6v.greaterthanorequal60,0) greater60sum,");
             queryInsertSql.append("ifnull(lt6v.lessthanorequal60,0) lessthanorequal60,ifnull(gte6v.greaterthanorequal60,0)  greaterthanorequal60 ");
             queryInsertSql.append(" from source_element_all_view seay left join LessThan60_view lt6v on  seay.scan_task_id=lt6v.scan_task_id ");
             queryInsertSql.append("left join GreaterThanOrEqual60_view gte6v on seay.scan_task_id=gte6v.scan_task_id where media_type in ('FILE','SFTP') ");
             queryInsertSql.append(") aa group by media_type,data_base) ss ");
             queryInsertSql.append("union all ");
             queryInsertSql.append("select max(media_type) media_type,'关系型数据库' as data_base,");
             queryInsertSql.append("ifnull(sum(count_source),0) count_source ,ifnull(sum(count_element_tab),0) count_element_tab,");
             queryInsertSql.append("ifnull(sum(count_element),0) count_element,ifnull(sum(sum_col),0) sum_col,");
             queryInsertSql.append("ifnull(sum(less60sum),0) less60sum,ifnull(sum(greater60sum),0) greater60sum,");
             queryInsertSql.append("ifnull(sum(lessthanorequal60)/sum(lessthanorequal60andgreaterthanorequal60),0) less60sum_rate from "); 
             queryInsertSql.append("(select media_type,data_base,count(source_name) count_source,sum(count_element_tab) count_element_tab,sum(count_element) count_element,");
             queryInsertSql.append("sum(sum_col) sum_col,sum(less60sum) less60sum,sum(greater60sum) greater60sum,sum(lessthanorequal60) lessthanorequal60,");
             queryInsertSql.append("(sum(lessthanorequal60)+sum(greaterthanorequal60)) lessthanorequal60andgreaterthanorequal60 ");
             queryInsertSql.append("from (select seay.media_type,seay.data_base,seay.source_name,seay.count_element_tab,seay.count_element,");
             queryInsertSql.append("seay.sum_col,ifnull(lt6v.lessthanorequal60,0) less60sum,ifnull(gte6v.greaterthanorequal60,0) greater60sum,");
             queryInsertSql.append("ifnull(lt6v.lessthanorequal60,0) lessthanorequal60,");
             queryInsertSql.append("ifnull(gte6v.greaterthanorequal60,0)  greaterthanorequal60 ");
             queryInsertSql.append(" from source_element_all_view seay left join LessThan60_view lt6v on  seay.scan_task_id=lt6v.scan_task_id ");
             queryInsertSql.append("left join GreaterThanOrEqual60_view gte6v on seay.scan_task_id=gte6v.scan_task_id where  media_type='DB' and data_base not in ('HIVE','HBASE') ");
             queryInsertSql.append(") aa group by media_type,data_base) ss ");
			 
             try{
            	 executeSql(queryInsertSql.toString(),conn);
			 }catch(Exception e){
				 
				 logger.error("1.5敏感项总体匹配率统计数据导入异常！"+e.getMessage()+"||queryInsertSql=:"+queryInsertSql.toString());
				 e.printStackTrace();
			 }
			 long endDate = System.currentTimeMillis();
			 logger.info("1.5敏感项总体匹配率统计表hd_sensitive_item_total_rate_summary复制试图数据成功！"+((endDate-startDate)/1000)+"秒！");
		 }
	 
	 /**
	  *1.6扫描成功率统计表
	 * @throws SQLException 
	  */
	 public void insertScanSuccessRateSummary( Connection conn) throws SQLException{
		 String truncateDataSql = "truncate table hd_scan_success_rate_summary";
			 long startDate = System.currentTimeMillis();
			 executeSql(truncateDataSql,conn);
			 logger.info("1.6扫描成功率统计表hd_scan_success_rate_summary清除成功！");
			 StringBuffer queryInsertSql = new StringBuffer();

			 queryInsertSql.append("insert into hd_scan_success_rate_summary(sum_scan_task,sum_suc_scan_task,sum_fail_scan_task,sum_running_scan_task,fail_rate)");
			 queryInsertSql.append("select sum_scan_task,sum_suc_scan_task,sum_fail_scan_task,sum_running_scan_task,");
			 queryInsertSql.append("(sum_fail_scan_task/sum_scan_task)*100 as  fail_rate from ");
			 queryInsertSql.append("(    (select count(scan_task_id) sum_scan_task from hd_scan_task where status in (3,2,1)) as aa,");
			 queryInsertSql.append("(select count(scan_task_id) sum_suc_scan_task from hd_scan_task where status = 3) as bb, ");
			 queryInsertSql.append("(select count(scan_task_id) sum_fail_scan_task from hd_scan_task where status = 2) as cc,  ");
			 queryInsertSql.append("(select count(scan_task_id) sum_running_scan_task from hd_scan_task where status = 1) as dd   ) ");
					 
			 try{
				 executeSql(queryInsertSql.toString(),conn);
			 }catch(Exception e){
				 
				 logger.error("1.6扫描成功率统计数据导入异常！"+e.getMessage()+"||queryInsertSql=:"+queryInsertSql.toString());
				 e.printStackTrace();
			 }
			 long endDate = System.currentTimeMillis();
			 logger.info("1.6扫描成功率统计表hd_scan_success_rate_summary复制试图数据成功！"+((endDate-startDate)/1000)+"秒！");
	 }
	  
	 
	 /**
	  *1.7扫描任务执行时间统计
	 * @throws SQLException 
	  */
	 public void insertScanTaskRuntimeSummary( Connection conn) throws SQLException{
		 String truncateDataSql = "truncate table hd_scan_task_runtime_summary";
			 long startDate = System.currentTimeMillis();
			 executeSql(truncateDataSql,conn);
			 logger.info("1.7扫描任务执行时间统计hd_scan_task_runtime_summary清除成功！");
			 StringBuffer queryInsertSql = new StringBuffer();
			 
			 queryInsertSql.append("insert into hd_scan_task_runtime_summary(media_type,data_base,source_name,count_table,count_element,sum_col,count_more15minute,count_scan_task,more15_rate) "); 
			 queryInsertSql.append("select seay.media_type,seay.data_base,");
			 queryInsertSql.append("max(seay.source_name) source_name,");
			 queryInsertSql.append("sum(seay.count_element_tab) count_element_tab,");
			 queryInsertSql.append("sum(seay.count_element) count_element,");
			 queryInsertSql.append("sum(seay.sum_col) sum_col,");
			 queryInsertSql.append("ifnull(sum(m15mstv.count_more15minute),0) count_more15minute,");
			 queryInsertSql.append("sum(csstv.count_scan_task) count_scan_task,");
			 queryInsertSql.append("(ifnull(sum(m15mstv.count_more15minute),0)/sum(csstv.count_scan_task) )*100    more15_rate ");
			 queryInsertSql.append("from source_scan_task_all_view seay left join more15minute_scan_task_view  m15mstv on  seay.source_target_id=m15mstv.source_target_id "); 
			 queryInsertSql.append("left join count_source_scan_task_view  csstv on  seay.source_target_id=csstv.source_target_id ");
			 queryInsertSql.append("group by seay.media_type,seay.data_base");
			 
			 try{
				 executeSql(queryInsertSql.toString(),conn);
			 }catch(Exception e){
				 
				 logger.error("1.7扫描任务执行时间统计数据导入异常！"+e.getMessage()+"||queryInsertSql=:"+queryInsertSql.toString());
				 e.printStackTrace();
			 }
			 long endDate = System.currentTimeMillis();
			 logger.info("1.7扫描任务执行时间统计hd_scan_task_runtime_summary复制试图数据成功！"+((endDate-startDate)/1000)+"秒！");
	 }
	 
	 

	 /**
	  *1.8扫描任务分类型总体统计表
	 * @throws SQLException 
	  */
	 public void insertScanTaskItemTotalSummary( Connection conn) throws SQLException{
		 String truncateDataSql = "truncate table hd_scan_task_item_total_summary";
			 long startDate = System.currentTimeMillis();
			 executeSql(truncateDataSql,conn);
			 logger.info("1.8扫描任务分类型总体统计表hd_scan_task_item_total_summary清除成功！");
			 StringBuffer queryInsertSql = new StringBuffer();

			 queryInsertSql.append("insert into hd_scan_task_item_total_summary(media_type,task_type,count_all_table,count_col,count_element_col,col_element_rate,");
			 queryInsertSql.append("lessthanorequal60,less60element_rate)");
			 queryInsertSql.append("select  max(media_type) media_type,'大数据' as data_base,ifnull(sum(count_all_table),0) count_all_table,ifnull(sum(count_col),0) count_col,");
			 queryInsertSql.append("ifnull(sum(count_element_col),0) count_element_col,ifnull(((sum(count_element_col)/sum(count_col))*100),0) as col_element_rate ");
			 queryInsertSql.append(",ifnull(sum(lessthanorequal60),0) lessthanorequal60,ifnull(((sum(lessthanorequal60)/sum(count_element_col))*100),0) as less60element_rate from "); 
			 queryInsertSql.append("(select media_type,data_base,count(satv.table_name) count_all_table,max(count_col) count_col,max(count_element_col) count_element_col ");
			 queryInsertSql.append(",((max(count_element_col)/max(count_col))*100) as col_element_rate,max(lt60v.lessthanorequal60) lessthanorequal60 ");
			 queryInsertSql.append(",((max(lessthanorequal60)/max(count_element_col))*100) as less60element_rate ");
			 queryInsertSql.append("from  scan_count_souce_type_view st , scan_count_element_colname_view elcol,scan_count_colname_view col,  scan_count_element_view ele,"); 
			 queryInsertSql.append("source_all_table_view satv,LessThan60_view lt60v where  st.scan_task_id =  elcol.scan_task_id and  ");
			 queryInsertSql.append("satv.source_target_id = st.source_target_id  and st.scan_task_id = col.scan_task_id and  st.scan_task_id = ele.scan_task_id ");
			 queryInsertSql.append("and lt60v.scan_task_id =  st.scan_task_id  and ( st.data_base='HIVE' or st.data_base='HBASE') or st.media_type='HDFS' ");
			 queryInsertSql.append("group by media_type,data_base ) aa ");
			 queryInsertSql.append("union all  ");
			 queryInsertSql.append("select  max(media_type) media_type,'关系型数据库'  as data_base,ifnull(sum(count_all_table),0) count_all_table,ifnull(sum(count_col),0) count_col, ");
			 queryInsertSql.append("ifnull(sum(count_element_col),0) count_element_col,ifnull(((sum(count_element_col)/sum(count_col))*100),0) as col_element_rate ");
			 queryInsertSql.append(",ifnull(sum(lessthanorequal60),0) lessthanorequal60,ifnull(((sum(lessthanorequal60)/sum(count_element_col))*100),0) as less60element_rate from "); 
			 queryInsertSql.append("(select media_type,data_base,count(satv.table_name) count_all_table,max(count_col) count_col,");
			 queryInsertSql.append("max(count_element_col) count_element_col ,((max(count_element_col)/max(count_col))*100) as col_element_rate ");
			 queryInsertSql.append(",max(lt60v.lessthanorequal60) lessthanorequal60,((max(lessthanorequal60)/max(count_element_col))*100) as less60element_rate ");
			 queryInsertSql.append("from  scan_count_souce_type_view st , scan_count_element_colname_view elcol,scan_count_colname_view col,  ");
			 queryInsertSql.append("scan_count_element_view ele, source_all_table_view satv,LessThan60_view lt60v ");
			 queryInsertSql.append("where  st.scan_task_id =  elcol.scan_task_id and  satv.source_target_id = st.source_target_id  and "); 
			 queryInsertSql.append("st.scan_task_id = col.scan_task_id and  st.scan_task_id = ele.scan_task_id and lt60v.scan_task_id =  st.scan_task_id  and "); 
			 queryInsertSql.append("st.media_type='DB' and st.data_base not in ('HIVE','HBASE') group by media_type,data_base ) aa ");
			 queryInsertSql.append("union all ");
			 queryInsertSql.append("select  max(media_type) media_type,'文件' as data_base,ifnull(sum(count_all_table),0) count_all_table,ifnull(sum(count_col),0) count_col,");
			 queryInsertSql.append("ifnull(sum(count_element_col),0) count_element_col,ifnull(((sum(count_element_col)/sum(count_col))*100),0) as col_element_rate ");
			 queryInsertSql.append(",ifnull(sum(lessthanorequal60),0) lessthanorequal60,ifnull(((sum(lessthanorequal60)/sum(count_element_col))*100),0) as less60element_rate from "); 
			 queryInsertSql.append("(select media_type,data_base,count(satv.table_name) count_all_table,max(count_col) count_col, ");
			 queryInsertSql.append("max(count_element_col) count_element_col ,((max(count_element_col)/max(count_col))*100) as col_element_rate ");
			 queryInsertSql.append(",max(lt60v.lessthanorequal60) lessthanorequal60,((max(lessthanorequal60)/max(count_element_col))*100) as less60element_rate ");
			 queryInsertSql.append("from  scan_count_souce_type_view st , scan_count_element_colname_view elcol,scan_count_colname_view col,  ");
			 queryInsertSql.append("scan_count_element_view ele, source_all_table_view satv,LessThan60_view lt60v where  st.scan_task_id =  elcol.scan_task_id and ");  
			 queryInsertSql.append("satv.source_target_id = st.source_target_id  and st.scan_task_id = col.scan_task_id and  st.scan_task_id = ele.scan_task_id ");
			 queryInsertSql.append("and lt60v.scan_task_id =  st.scan_task_id  and st.media_type in ('FILE','SFTP') ");
			 queryInsertSql.append("group by media_type,data_base ) aa ");
			 
			 try{
				 executeSql(queryInsertSql.toString(),conn);
			 }catch(Exception e){
				 
				 logger.error("1.8扫描任务分类型总体统计数据导入异常！"+e.getMessage()+"||queryInsertSql=:"+queryInsertSql.toString());
				 e.printStackTrace();
			 }
			 long endDate = System.currentTimeMillis();
			 logger.info("1.8扫描任务分类型总体统计表hd_scan_task_item_total_summary复制试图数据成功！"+((endDate-startDate)/1000)+"秒！");
	 }
	 
		public static boolean executeSql(String strInsert, Connection objConnection) throws SQLException
		  {
			 Statement statement = null;
			 try{
		   
		      statement = objConnection.createStatement();
		       statement.execute(strInsert);
		      // statement.close();
		       
		       return true;

			    }catch (SQLException e) {
			    	System.out.println("异常信息："+e.getMessage()+"执行sql=："+strInsert);
			    	throw new  SQLException(e);
			    	
			    }finally{
			      try
			      {
			        
			        if (statement != null) {
			          statement.close();
			        }
			        statement = null;
			      } catch (Exception e) {
			    	  System.out.println("执行SQL==："+strInsert+"|异常信息：："+e.getMessage());
			      }
			    }
			 
		  }
	 
	 
}
