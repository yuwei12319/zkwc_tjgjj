package com.zhhr.service;
import java.util.List;
import java.util.Map;

import net.sf.json.JSONArray;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.PortWoInfo;
import com.zhhr.entity.PortWoTask;
import com.zhhr.entity.Users;
import com.zhhr.vo.PortWoTaskBean;
import com.zhhr.vo.PortWoInfoBean;

public interface PortInfoService {
	/**
	 * 分页查询
	 * @param taskName
	 * @param sourceOrTargetName
	 * @param status
	 * @param enforceStartDate
	 * @param enforceEndDate
	 * @param sOrt
	 * @return
	 */
	public PageInfo<PortWoInfoBean> getImportBaseInfoPage(String condition2,String sort,String order,Users user) ;
	
	public PageInfo<PortWoInfoBean> getImportBaseInfoPage(String woNo,String woStatus,String applyPerson,String dataExpPerson,
			String dealPerson,String saveDate,String sendDate,String sort,String order,Users user) ;
	
	public PageInfo<PortWoInfoBean> getImportBaseInfo(String woNo) ;
	
	public PageInfo<PortWoTaskBean> getImportWoTaskPage(String woNo) ;
	
	public PageInfo<PortWoTaskBean> getImportApplyTable(String applyNo,String applyTableId) ;
	
	public List<PortWoTask> getImportWoTaskByNo(String woNo);
	
	public List<PortWoInfo> getImportWoInfoByNo(String woNo);
	
	public List<PortWoInfo> getImportWoInfoById(String woId);
	
//	public PageInfo<ApplyColBean> getImportApplyColAll(String applyNo,String applyTableId) ;
	
	public String checkAndImpPort(JSONArray jsona,Users user);
	
//	public int getLogList(String applyNo);
	public String inputWoTask(String[] ids,String woNo);
	
	public String delWoTask(String woNo);
	/**
	 * 同步工单信息
	 */
	public String copyWoMessage(Users user,String userLogin);
	/**
	 * 发送工单信息
	 * @param woId
	 */
	public String sendWoMessage(Users user,String woId);
	/**
	 * 确认工单信息
	 * @param woId
	 */
	public String makeSFWoMessage(PortWoInfo pwi,String flag);
	/**
	 * 获取所有用户列表
	 * @return
	 */
	public Map getUserMap();
	/**
	 * 获取所有状态信息
	 * @return
	 */
	public Map getWoStatusMap();
	/**
	 * 获取所有申请者
	 * @return
	 */
	public Map getApplyPersonMap();
	/**
	 * 获取所有数据导出者
	 * @return
	 */
	public Map getDataExpPersonMap();
	/**
	 * 获取所有处理者
	 * @return
	 */
	public Map getDealPersonMap();
}
