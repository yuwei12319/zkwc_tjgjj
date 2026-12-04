/**
 * 
 */
package com.zhhr.service.imp;

import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.service.ScanResultsService;
import com.zhhr.vo.ScanResultCountVo;

/**
 * @author lgw
 * @date 2017-1-3 下午08:33:00
 */
@Service("scanResultsService")
public class ScanResultsServiceImpl implements ScanResultsService {

	@Resource
	private ScanResultsMapper scanResultsMapper;

	@Override
	public ScanResults selectByPramary(String string) {
		// TODO Auto-generated method stub
		return scanResultsMapper.selectByPrimaryKey(string);
	}

	//批量插入数据
	@Transactional
	@Override
	public void insertAllData(List<ScanResults> list) throws Exception{
		// TODO Auto-generated method stub
		//try {
		
			scanResultsMapper.insertAllData(list);
	//	} catch (Exception e) {
	//		throw new Exception();
			
			//e.printStackTrace();
	//	}
		
	}

	/**
	 *  清空扫描任务结果
	 */
	public void clearScanResults(String scanTaskId) {

		//根据scanTaskId查询扫描结果
		List<ScanResults> scanResult = queryScanResult(scanTaskId);
		if(scanResult != null && scanResult.size()>0){
		//清空当前任务下扫描结果,根据任务Id先进行查询扫描任务结果,如果有,则清空
	 		scanResultsMapper.deleteByTaskId(scanTaskId);
		}
	}

	/**
	 *  根据任务ID查询扫描任务结果
	 */
	@Override
	public List<ScanResults> queryScanResult(String taskID){
		
		return scanResultsMapper.queryScanResultsInfo(taskID);
	}
	
	@Override
	public int updateStatus(String scanResultId,int status) {
		return scanResultsMapper.updateStatus(scanResultId,status+"");
	}

	
	@Override
	public ScanResultCountVo getScanResultCountVoDetail(String SQL){
		
		List<ScanResultCountVo> list = scanResultsMapper.getScanResultCountVoDetail(SQL);
		
		if(null != list && list.size()>=1){
			return list.get(0);
		}else{
			return null;
		}
		
		
	}
	
	@Override
	public List<ScanResultCountVo> getScanResultCountVoDetails(String SQL){
		
		return scanResultsMapper.getScanResultCountVoDetail(SQL);
		
	}
}
