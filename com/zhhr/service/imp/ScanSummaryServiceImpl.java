package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Resource;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import com.core.utils.DbHelper;
import com.zhhr.dao.SensitiveColRateSummaryMapper;
import com.zhhr.entity.ScanSuccessRateSummary;
import com.zhhr.entity.ScanTaskItemTotalSummary;
import com.zhhr.entity.ScanTaskRuntimeSummary;
import com.zhhr.entity.SensitiveColRateSummary;
import com.zhhr.entity.SensitiveItemRateSummary;
import com.zhhr.entity.SensitiveItemTotalRateSummary;
import com.zhhr.entity.SensitiveTypeRateSummary;
import com.zhhr.entity.SensitiveTypeTotalRateSummary;
import com.zhhr.service.ScanSummaryService;

/**
 * @author yuwei
 *2020-09-15 上午10:20:24
 */

@Service("scanSummaryService")
public class ScanSummaryServiceImpl implements ScanSummaryService {

	private static Logger logger = Logger.getLogger(ScanSummaryServiceImpl.class);
	
	@Resource
	private SensitiveColRateSummaryMapper sensitiveColRateSummaryMapper;

	//1.1       敏感字段占比统计
	@Override
	public List<SensitiveColRateSummary> getSensitiveColRateSummaryList(String userId) {
      StringBuffer sql = new StringBuffer();
		sql.append("select media_type, data_base,source_name, count_table, count_col,");
		sql.append("count_element_type, count_element_col, element_col_rate ");
		sql.append(" from hd_sensitive_col_rate_summary");
      List<SensitiveColRateSummary> list=sensitiveColRateSummaryMapper.getSensitiveColRateSummaryDetail(sql.toString());
      List<SensitiveColRateSummary> list_new = new ArrayList<SensitiveColRateSummary>();
      if(null != list && list.size()>=1){
    	  for(SensitiveColRateSummary obj: list){
    		  String mediaType = obj.getMediaType();
    		  String dataBase = obj.getDataBase();
    		  String dataType = DbHelper.getDataType(mediaType, dataBase);
    		  String sourceName = obj.getSourceName();
    		  if(null == sourceName){
    			  obj.setSourceName(mediaType);
    		  }
    		  obj.setDataBase(dataType);
    		  list_new.add(obj);
  		}  
      }
      
		return list_new;
	}
	

	
	//1.2       敏感类型占比统计
	@Override
	public List<SensitiveTypeRateSummary> getSensitiveTypeRateSummary(String userId) {

      StringBuffer sql = new StringBuffer();
		
		sql.append("select media_type, data_base,source_name, count_table, sum_col,");
		sql.append("element_type, count_element_col, element_col_rate from hd_sensitive_type_rate_summary  ");
      
      List<SensitiveTypeRateSummary> list=sensitiveColRateSummaryMapper.getSensitiveTypeRateSummary(sql.toString());
		
      List<SensitiveTypeRateSummary> list_new = new ArrayList<SensitiveTypeRateSummary>();
      if(null != list && list.size()>=1){
    	  for(SensitiveTypeRateSummary obj: list){
    		  String mediaType = obj.getMediaType();
    		  String dataBase = obj.getDataBase();
    		  String dataType = DbHelper.getDataType(mediaType, dataBase);
    		  obj.setDataBase(dataType);
    		  String sourceName = obj.getSourceName();
    		  if(null == sourceName){
    			  obj.setSourceName(mediaType);
    		  }
    		  list_new.add(obj);
  		}  
      }
      
		return list_new;
	}
	
	
	//1.4敏感项比配率统计表
	@Override
	public List<SensitiveItemRateSummary> getSensitiveItemRateSummary(String userId) {

      StringBuffer sql = new StringBuffer();
		
		sql.append("select media_type,data_base,source_name,count_table,count_element,sum_col,");
		sql.append("less60sum,greater60sum,less60sum_rate from hd_sensitive_item_rate_summary ");
      
      List<SensitiveItemRateSummary> list=sensitiveColRateSummaryMapper.getSensitiveItemRateSummary(sql.toString());
		
      List<SensitiveItemRateSummary> list_new = new ArrayList<SensitiveItemRateSummary>();
      if(null != list && list.size()>=1){
    	  for(SensitiveItemRateSummary obj: list){
    		  String mediaType = obj.getMediaType();
    		  String dataBase = obj.getDataBase();
    		  String dataType = DbHelper.getDataType(mediaType, dataBase);
    		  obj.setDataBase(dataType);
    		  list_new.add(obj);
  		}  
      }
      
		return list_new;
	}
	
	
	
	
	//1.5敏感项总体匹配率统计表
	@Override
	public List<SensitiveItemTotalRateSummary> getSensitiveItemTotalRateSummary(String userId) {

      StringBuffer sql = new StringBuffer();
		
		sql.append("select ATTRIBUTE1,data_base,count_source,count_table,ATTRIBUTE5,sum_col,less60sum,greater60sum,less60sum_rate ");
		sql.append(" from hd_sensitive_item_total_rate_summary");
      
      List<SensitiveItemTotalRateSummary> list=sensitiveColRateSummaryMapper.getSensitiveItemTotalRateSummary(sql.toString());
		
    /*  List<SensitiveItemTotalRateSummary> list_new = new ArrayList<SensitiveItemTotalRateSummary>();
      if(null != list && list.size()>=1){
    	  for(SensitiveItemTotalRateSummary obj: list){
    		//  String mediaType = obj.getMediaType();
    		  //String dataBase = obj.getDataBase();
    		  //String dataType = DbHelper.getDataType(mediaType, dataBase);
    		  //obj.setDataBase(dataType);
    		  list_new.add(obj);
  		}  
      }*/
      
		return list;
	}
	
	
	//1.6扫描成功率统计表
	@Override
	public List<ScanSuccessRateSummary> getScanSuccessRateSummary(String userId) {

      StringBuffer sql = new StringBuffer();
		
		sql.append("select sum_scan_task,sum_suc_scan_task,sum_fail_scan_task,sum_running_scan_task,fail_rate ");
		sql.append(" from hd_scan_success_rate_summary");
      
      List<ScanSuccessRateSummary> list=sensitiveColRateSummaryMapper.getScanSuccessRateSummary(sql.toString());
		
      /*List<ScanSuccessRateSummary> list_new = new ArrayList<ScanSuccessRateSummary>();
      if(null != list && list.size()>=1){
    	  for(ScanSuccessRateSummary obj: list){
    		  String mediaType = obj.getMediaType();
    		  String dataBase = obj.getDataBase();
    		  String dataType = DbHelper.getDataType(mediaType, dataBase);
    		  obj.setDataBase(dataType);
    		  list_new.add(obj);
  		}  
      }*/
      
		return list;
	}
	
	
	//1.7扫描任务执行时间统计
	@Override
	public List<ScanTaskRuntimeSummary> getScanTaskRuntimeSummary(String userId) {

      StringBuffer sql = new StringBuffer();
		
		sql.append("select media_type,data_base,source_name,count_table,count_element,sum_col,count_more15minute,count_scan_task,more15_rate ");
		sql.append(" from hd_scan_task_runtime_summary");
      
      List<ScanTaskRuntimeSummary> list=sensitiveColRateSummaryMapper.getScanTaskRuntimeSummary(sql.toString());
		
      List<ScanTaskRuntimeSummary> list_new = new ArrayList<ScanTaskRuntimeSummary>();
      if(null != list && list.size()>=1){
    	  for(ScanTaskRuntimeSummary obj: list){
    		  String mediaType = obj.getMediaType();
    		  String dataBase = obj.getDataBase();
    		  String dataType = DbHelper.getDataType(mediaType, dataBase);
    		  obj.setDataBase(dataType);
    		  list_new.add(obj);
  		}  
      }
      
		return list_new;
	}
	
	//1.8扫描任务分类型总体统计表
	@Override
	public List<ScanTaskItemTotalSummary> getScanTaskItemTotalSummary(String userId) {

      StringBuffer sql = new StringBuffer();
		
		sql.append("select media_type,task_type,count_all_table,count_col,count_element_col,col_element_rate,lessthanorequal60,less60element_rate ");
		sql.append(" from hd_scan_task_item_total_summary");
      
      List<ScanTaskItemTotalSummary> list=sensitiveColRateSummaryMapper.getScanTaskItemTotalSummary(sql.toString());
		
      List<ScanTaskItemTotalSummary> list_new = new ArrayList<ScanTaskItemTotalSummary>();
      if(null != list && list.size()>=1){
    	  for(ScanTaskItemTotalSummary obj: list){
    		  String mediaType = obj.getMediaType();
    		  String dataBase = obj.getDataBase();
    		  String dataType = DbHelper.getDataType(mediaType, dataBase);
    		  obj.setDataBase(dataType);
    		  list_new.add(obj);
  		}  
      }
      
		return list_new;
	}
	
	
	//1.3      敏感类型总体占比统计
	@Override
	public List<SensitiveTypeTotalRateSummary> getSensitiveTypeTotalRateSummary(String userId) {

      StringBuffer sql = new StringBuffer();
		
		sql.append("select media_type,data_base,count_source,count_table,sum_col,sum_all_col,element_type,count_element_col,count_element,element_col_rate");
		sql.append(" from hd_sensitive_type_total_rate_summary");
      
      List<SensitiveTypeTotalRateSummary> list=sensitiveColRateSummaryMapper.getSensitiveTypeTotalRateSummary(sql.toString());
		
      List<SensitiveTypeTotalRateSummary> list_new = new ArrayList<SensitiveTypeTotalRateSummary>();
      if(null != list && list.size()>=1){
    	  for(SensitiveTypeTotalRateSummary obj: list){
    		  String mediaType = obj.getMediaType();
    		  String dataBase = obj.getDataBase();
    		  String dataType = DbHelper.getDataType(mediaType, dataBase);
    		  obj.setDataBase(dataType);
    		  list_new.add(obj);
  		}  
      }
      
		return list_new;
	}
	
	
	

}