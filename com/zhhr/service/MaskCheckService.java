package com.zhhr.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.CheckoutTable;
import com.zhhr.entity.CheckoutTableMaskingCol;
import com.zhhr.entity.CheckoutTask;

public interface MaskCheckService {

	/**
	 * 获取目标
	 * 
	 * @param userId
	 * @return
	 */
	List<Map<String, String>> getTarget(String businessType,String userId);

	// --------------------------------------------- zxs add
	// 2017-07-11--------------------------------------------------------------
	/**
	 * 查询所有脱敏任务
	 * 
	 * @return
	 */
	PageInfo<CheckoutTask> selectAllTask(String userId,Integer page,Integer rows);

	/**
	 * 根据checkoutTaskId查询所有表任务
	 * 
	 * @return
	 */
	PageInfo<CheckoutTable> selectAllTableTask(String checkoutTaskId,Integer page,Integer rows);

	/**
	 * 根据checkoutTableId查询所指定表的所有列信息
	 * 
	 * @return
	 */
	List<CheckoutTableMaskingCol> selectTableAllColumnsTask(
			String checkoutTableId);

	/**
	 * 根据maskingColId查询列的未脱敏内容
	 * 
	 * @return
	 */
	List<HashMap> selectValueByMaskingColId(String maskingColId);
	
	/**
	 * 根据脱敏校验任务id查询脱敏校验对象回显
	 * @param checkoutTaskId
	 * @return
	 */
	
	CheckoutTask selectCheckOutTaskById(String checkoutTaskId);
	
	int saveUpdate(CheckoutTask  checkoutTask,MultipartFile file,String userId);
	int delete(String checkoutTaskId );

	// --------------------------------------------- zxs add end
	// 2017-07-11--------------------------------------------------------------
	/**
	 * 创建脱敏校验任务
	 * 
	 * @param checkoutTask
	 * @param file
	 * @param userId
	 * @return
	 */
	String addCheckoutTask(CheckoutTask checkoutTask, MultipartFile file,
			String userId);

	/**
	 * 获取任务信息
	 * 
	 * @param id
	 * @return
	 */
	CheckoutTask selectByPrimaryKey(String id);

	List<Map<String,Object>> downloadTmp(String taskID);

}
