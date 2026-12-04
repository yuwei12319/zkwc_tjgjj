package com.zhhr.service.imp;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ScanColRelationalMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.dao.WhiteListMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.WhiteList;
import com.zhhr.service.WhiteListService;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;
import com.zhhr.vo.ScanTaskBean;

/**
 * @author yuwei
 *
 *2016-12-15 上午10:20:24
 */

@Service("whiteListService")
public class WhiteListServiceImpl implements WhiteListService {

	private static Logger logger = Logger.getLogger(WhiteListServiceImpl.class);
	
	@Resource
	private ScanTaskMapper scanTaskMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;

	@Resource
	private WhiteListMapper whiteListMapper;
	
	@Resource
	private ScanResultsMapper scanResultsMapper;

	@Resource
	private ScanTemplateMapper scanTemplateMapper;
	
	@Resource
	private TaskMapper taskMapper;
	@Resource
	private SecurityRulesMapper securityRulesMapper;

	@Resource
	private TemplateRelationMapper templateRelationMapper;
	@Resource
	private ElementSearchDetailsMapper elementSearchDetailsMapper;
	@Resource
	private ScanColRelationalMapper scanColRelationalMapper;

	
	//扫描结果回显
	@Override
	public List<ScanResultsBean> getScanConfResult( ScanResultsBean scanResultsBean) {
		Date end=scanResultsBean.getEndDate();
		if(end!=null){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endDate = formatter.format(end);
			String[] split = endDate.split(" ");
			ParsePosition pos = new ParsePosition(0);
			Date date = formatter.parse(split[0]+" 23:59:59", pos);
			scanResultsBean.setEndDate(date);
		}	
		List<ScanResultsBean> lists=whiteListMapper.getScanConfResult(scanResultsBean);
			return lists;
	}	
	
	//删除及批量删除扫描结果
	@Override
	public int delScanResults(String ids) {
		try {
			String[] scanResultsIds = ids.split(",");
			int num=whiteListMapper.delScanResults(scanResultsIds);
			return num;
		} catch (Exception e) {
			logger.error("删除扫描结果错误"+e.getMessage());
			return -1;
		}
	}
	
	//更新扫描结果
	@Override
	public int updateScanResult(WhiteList whiteList)
	{
		try {
			int num = whiteListMapper.updateByPrimaryKeySelective(whiteList);
			if(num==1){
				return num;
			}else{
				return 0;
			}
		} catch (Exception e) {
			logger.error("更新扫描结果失败"+e.getMessage());
			return -1;
		}
	}
	
	//同步到白名单
	public int synchronization(String scanTaskId){
		
		//插入扫描结果
		int num = -1;
		try {
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
			SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
			String databaseName = sourceTargetDef.getDatabaseName();
			String tableOwners = scanTask.getTabowners();
			String[] schemas = tableOwners.split(",");
			//查出全部扫描结果
			List<ScanResultsBean> listScanResult = scanResultsMapper.getScanConfResultAll(scanTaskId);
			
			//删除白名单中与扫描结果相同的项
			List<String> sameIds = new ArrayList<String>(); //需要删除的主键列表
			
			//根据库名，schema 查出白名单
			List<ScanResultsBean> listWhiteList=whiteListMapper.queryScanConfResult(databaseName, schemas);
			HashMap<String,String> hm = new HashMap<String,String>();
			HashMap<String,String> hm2 = new HashMap<String,String>();
			if(listWhiteList!=null && listWhiteList.size()>0){
				for(ScanResultsBean sr : listScanResult){
					String key = sr.getTableOwner()+"."+sr.getTableName()+"."+sr.getColumnName();
					hm.put(key, sr.getScanResultsId());
					
				}
				for(ScanResultsBean sr : listWhiteList){
					String key = sr.getTableOwner()+"."+sr.getTableName()+"."+sr.getColumnName();
					hm2.put(key, sr.getScanResultsId());
				}
				
				for (String key : hm.keySet()) {  
					  
				    if(hm2.get(key)!=null){
				    	sameIds.add(hm2.get(key));
				    }
				  
				}  
				
				if(sameIds.size()>0){//删除
					List<String> subList = null;
					String [] ids = new String[100];
					for(int i=0;i<sameIds.size();i+=100){
						if(i+100>sameIds.size()){
							subList = sameIds.subList(i, sameIds.size());
						}else{
							subList = sameIds.subList(i, i+100);
						}
						int num1=whiteListMapper.delScanResults(subList.toArray(ids));
						if(num1 < 0) return -1;
			       }   
				}
				
			}
			
			num = whiteListMapper.batchInsert(databaseName,scanTaskId);
		} catch (Exception e) {
			num = -1;
			e.printStackTrace();
		}
		return num;
	}
	
	//从白名单取数
	public int getDataFromWhiteList(String scanTaskId){
		
		int num = -1;
		try {
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
			SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
			String databaseName = sourceTargetDef.getDatabaseName();
			String tableOwners = scanTask.getTabowners();
			String[] schemas = tableOwners.split(",");
			//删除扫描结果
			scanResultsMapper.deleteByTaskId(scanTaskId);
			//同步数据到扫描结果
			List<ScanResults> listResults = new ArrayList<ScanResults>();
			//根据库名，schema 查出白名单
			List<ScanResultsBean> listWhiteList=whiteListMapper.queryScanConfResult(databaseName, schemas);
			
			if(null == listWhiteList || listWhiteList.size()<=0){
				return -2;
			}
			
			Date date = new Date();
			for(ScanResultsBean srb : listWhiteList){
				
				ScanResults scanResults = new ScanResults();
				String id = UUIDUtil.getUUID();
				scanResults.setScanResultsId(id); //扫描结果ID
				scanResults.setScanTaskId(scanTaskId); //扫描任务ID
				scanResults.setTableOwner(srb.getTableOwner()); //用户
				scanResults.setTableName(srb.getTableName()); //表名
				scanResults.setColumnName(srb.getColumnName()); //列名
				scanResults.setElementName(srb.getElementName()); //敏感信息
				scanResults.setElementId(srb.getElementId()); //敏感信息ID
				scanResults.setSelectedAlgorithm(srb.getSelectedAlgorithm()); //脱敏算法ID
				scanResults.setScanDate(date); //扫描日期
				scanResults.setStatus(srb.getStatus()); // 状态
				scanResults.setScanWay(1+""); //扫描方式
				scanResults.setCreatedBy("system"); //创建的用户
				scanResults.setCreationDate(date); //创建时间
				scanResults.setMatchingType(1);
				
				//scanResults.setSourceType("1");
				//scanResults.setSearchedCriteria(1);
				//sourceType,jdbcType=VARCHAR}, #{item.searchedCriteria
				listResults.add(scanResults);
				
				//scanResultsMapper.insertSelective(scanResults);
				 //#{item.tableName,jdbcType=VARCHAR}, #{item.columnName,jdbcType=VARCHAR}, #{item.elementId,jdbcType=VARCHAR}, 
			     // #{item.elementName,jdbcType=VARCHAR}, #{item.selectedAlgorithm,jdbcType=VARCHAR}, #{item.scanDate,jdbcType=TIMESTAMP}, 
			     // #{item.status,jdbcType=INTEGER}, #{item.sourceType,jdbcType=VARCHAR}, #{item.searchedCriteria,jdbcType=INTEGER}, 
			      
			}
			num = scanResultsMapper.batchAddScanResults(listResults);
		} catch (DataAccessException e) {
			num = -1;
			e.printStackTrace();
		}
		return num;
	}
	
	
	public StringBuffer insertAllData(List<ScanResults> list) {
		StringBuffer sb = new StringBuffer();
		try {
			whiteListMapper.insertAllData(list);
		} catch (Exception e) {
			sb.append(e.getMessage());
			e.printStackTrace();
			return sb;
		}
		return null  ;
	}
	

}