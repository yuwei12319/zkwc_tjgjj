package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.bouncycastle.jcajce.provider.digest.GOST3411.HashMac;
import org.springframework.stereotype.Service;

import com.github.pagehelper.PageInfo;
import com.zhhr.dao.ParameterPluginMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.service.ParameterPluginService;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TaskBean;

@Service("parameterPluginService")
public class ParameterPluginServiceImpl implements ParameterPluginService {

	@Resource
	private ParameterPluginMapper parameterPluginMapper;
	@Resource
	private TaskMapper taskMapper;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	@Resource
	private TaskTabownerRelationMapper taskTabownerRelationMapper;
	private Logger logger = Logger.getLogger(ParameterPluginServiceImpl.class);

	@Override
	public PageInfo<TaskBean> getSubTaskPage(
			String taskName,
				String sourceOrTargetName,
				String status,
				String enforceStartDate,
				String enforceEndDate,
				String sOrt,
				String taskType,
				String userId,
				String onSortColumn,
				String onOrderColumn) {
		if (sOrt.equals("source")) {
			sOrt = "SOURCE_ID";// 源
		}
		if (sOrt.equals("target")) {
			sOrt = "TARGET_ID";// 目标
		}
		if (!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if (!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();

		// /拆分完后重新查询
		List<Task> taskList = parameterPluginMapper.getSubTaskPageSort(taskName, sourceOrTargetName, status, enforceStartDate, enforceEndDate, sOrt, taskType,
				userId, onSortColumn, onOrderColumn);
		PageInfo<Task> pi = new PageInfo<Task>(taskList);
		List<TaskBean> taskBeanList = new ArrayList<TaskBean>();
		for (Task task : taskList) {
			TaskBean taskBean = new TaskBean();
			taskBean.setId(task.getId());
			taskBean.setTaskNo(task.getTaskNo());
			taskBean.setTaskName(task.getTaskName());
			taskBean.setCreationDate(task.getCreationDate());
			taskBean.setScanTaskId(task.getScanTaskId());
			taskBean.setTemplateId(task.getTemplateId());
			SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
			if (sourceDef != null) {
				taskBean.setSourceName(sourceDef.getName());
				taskBean.setDataBase(sourceDef.getDataBase());
			}
			SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
			if (targetDef != null) {
				taskBean.setTargetName(targetDef.getName());
			}
			taskBean.setSourceId(task.getSourceId());
			taskBean.setRebuildTarget(task.getRebuildTarget());
			taskBean.setTargetId(task.getTargetId());
			taskBean.setStartDate(task.getStartDate());
			taskBean.setEndDate(task.getEndDate());
			taskBean.setTimeDiffent(task.getTimeDiffent());
			taskBean.setNextTimeExecuteDate(task.getNextTimeExecuteDate());
			taskBean.setStatus(task.getStatus());
			taskBean.setTaskType(task.getTaskType());
			taskBean.setExecuteType(task.getExecuteType().toString());
			taskBean.setExecuteWay(task.getExecuteWay().toString());
			taskBean.setThreadCount(task.getThreadCount().toString());
			taskBean.setTruncatetgtdata(task.getTruncatetgtdata().toString());
			taskBean.setPretreatmentLock(task.getPretreatmentLock());
			taskBean.setDataBase(sourceDef.getDataBase());
			taskBean.setIsSysCount(task.getIsSysCount());
			taskBean.setSkipDirtyData(task.getSkipDirtyData());
			taskBean.setSkipTmptab(task.getSkipTmptab());
			taskBean.setDropTmp(task.getDropTmp());
			taskBean.setTgtTmpTableSpace(task.getTgtTmpTableSpace());
			taskBean.setDescription(task.getDescription());
			taskBean.setAttribute1(task.getAttribute1());
			taskBean.setAttribute2(task.getAttribute2());
			taskBean.setAttribute3(task.getAttribute3());
			taskBean.setAttribute4(task.getAttribute4());
			taskBean.setAttribute5(task.getAttribute5());
			taskBean.setAttribute6(task.getAttribute6());
			taskBean.setAttribute7(task.getAttribute7());
			taskBean.setAttribute8(task.getAttribute8());
			taskBean.setAttribute9(task.getAttribute9());
			taskBean.setAttribute10(task.getAttribute10());
			taskBeanList.add(taskBean);
		}
		PageInfo<TaskBean> taskbeanpi = new PageInfo<TaskBean>(taskBeanList);
		taskbeanpi.setTotal(pi.getTotal());

		return taskbeanpi;
	}

	@Override
	public int addOrUpdate(
			String taskName,
				String sourceOrTargetName,
				String status,
				String enforceStartDate,
				String enforceEndDate,
				String sOrt,
				String taskType,
				String userId,
				String onSortColumn,
				String onOrderColumn,
				String para,
				String taskId) {
		if (sOrt.equals("source")) {
			sOrt = "SOURCE_ID";// 源
		}
		if (sOrt.equals("target")) {
			sOrt = "TARGET_ID";// 目标
		}
		if (!enforceStartDate.equals(""))
			enforceStartDate += " 00:00:00";
		if (!enforceEndDate.equals(""))
			enforceEndDate += " 23:59:59";
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();
		// ///////////////////////////////////////////////////
		try {
			// List<Task> taskListcheck =
			// parameterPluginMapper.getSubTaskPageSort(taskName,sourceOrTargetName,status,enforceStartDate,enforceEndDate,sOrt,taskType,userId,onSortColumn,onOrderColumn);
			// for(Task task:taskListcheck){
			// 根据任务id 查询有table
			int paradata = Integer.valueOf(para);
			Task task = taskMapper.selectByPrimaryKey(taskId);
			List<TableTask> tableList = parameterPluginMapper.getTableByTaskId(taskId);
			// 如果 size <= para 分为 1表1组 else size/para 分组
			if (tableList.size() == 1) {
				return 2;
			} else if (tableList.size() < 1) {
				return 3;
				// 每个tableid一组
			} else if (tableList != null && tableList.size() <= paradata) {
				int name = 1;
				int clob = 1;
				List<String> listtableid = new ArrayList<String>();
				List<TaskTabownerRelation> taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
				String oldId = taskId;
				String oldname = task.getTaskName();
				// 拆分主任务
				for (int i = 0; i < tableList.size(); i++) {
					listtableid.add(tableList.get(i).getTableId());
					String taskid = UUIDUtil.getUUID();
					parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
					int ii = parameterPluginMapper.getTableidDatatypeBy(tableList.get(i).getTableId());
					task.setAttribute8(oldId);
					task.setId(taskid);
					task.setTaskNo(taskid);
					if (ii > 0) {
						task.setTaskName(oldname + "_" + clob + "CLOB|BLOB");
						clob++;
					} else {
						task.setTaskName(oldname + "_" + name);
						name++;
					}
					parameterPluginMapper.insertTask(task);
					listtableid = new ArrayList<String>();
					// oldID
					taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
					if (taskTabownerRelationByTaskId.size() > 0) {
						for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
							TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
							taskTabownerRelation.setId(UUIDUtil.getUUID());
							taskTabownerRelation.setTaskId(taskid);
							taskTabownerRelation.setAttribute8(oldId);
							int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
							if (k != 1) {

							}
						}
					}
					taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
				}
				// 删除原主任务
				parameterPluginMapper.deleteTaskById(oldId);
				return 11;
			} else if (tableList != null && tableList.size() > paradata) {
				// 每组个数
				// 分组前查询clob blob
				// List<TableTask>tableList
				List<TableTask> clobblob = parameterPluginMapper.getClobTableIdListByTaskid(taskId);
				List<TableTask> non_clobblob = new ArrayList<TableTask>();
				for (int i = 0; i < tableList.size(); i++) {
					int sum = 0;
					for (int j = 0; j < clobblob.size(); j++) {
						if (tableList.get(i).getTableId().equals(clobblob.get(j).getTableId())) {
							sum++;
						}
					}
					if (sum == 0) {
						non_clobblob.add(tableList.get(i));
					}
				}

				if (clobblob.size() > 0 && clobblob.size() != tableList.size()) {
					List<String> listtableidsize = new ArrayList<String>();
					for (int i = 0; i < clobblob.size(); i++) {
						listtableidsize.add(clobblob.get(i).getTableId());
					}
					List<TaskTabownerRelation> taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
					String oldId = taskId;
					String oldname = task.getTaskName();
					// 分CLOB
					String taskid = UUIDUtil.getUUID();
					// 更改tableID--taskid
					parameterPluginMapper.updateTabletaskidByTaskid(listtableidsize, taskid, oldId);
					task.setAttribute8(oldId);
					task.setId(taskid);
					task.setTaskNo(taskid);
					task.setTaskName(oldname + "_" + "CLOB|BLOB");
					parameterPluginMapper.insertTask(task);
					taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
					if (taskTabownerRelationByTaskId.size() > 0) {
						for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
							TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
							taskTabownerRelation.setId(UUIDUtil.getUUID());
							taskTabownerRelation.setTaskId(taskid);
							taskTabownerRelation.setAttribute8(oldId);
							int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
							if (k != 1) {

							}
						}
					}
					taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
					listtableidsize = new ArrayList<String>();
					for (int i = 0; i < non_clobblob.size(); i++) {
						listtableidsize.add(non_clobblob.get(i).getTableId());
					}
					// 处理 non_clobblob
					paradata -= 1;
					if (paradata == 1) {
						taskid = UUIDUtil.getUUID();
						// 更改tableID--taskid
						parameterPluginMapper.updateTabletaskidByTaskid(listtableidsize, taskid, oldId);
						task.setAttribute8(oldId);
						task.setId(taskid);
						task.setTaskNo(taskid);
						task.setTaskName(oldname + "_" + "1");
						parameterPluginMapper.insertTask(task);
						taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
						if (taskTabownerRelationByTaskId.size() > 0) {
							for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
								TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
								taskTabownerRelation.setId(UUIDUtil.getUUID());
								taskTabownerRelation.setTaskId(taskid);
								taskTabownerRelation.setAttribute8(oldId);
								int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
								if (k != 1) {

								}
							}
						}
						taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
						// 删除原主任务
						parameterPluginMapper.deleteTaskById(oldId);
						return 1;
					} else {
						// 确定 分为 paradata
						// 组//////////////////////////////////////////////////////////
						int everydata = non_clobblob.size() / paradata;
						if (non_clobblob.size() % paradata != 0) {
							int name = 1;
							// 余数----
							int modnum = non_clobblob.size() % paradata;
							int count = 0;
							List<String> listtableid = new ArrayList<String>();
							// 拆分主任务
							for (int i = 0; i < non_clobblob.size(); i++) {
								listtableid.add(non_clobblob.get(i).getTableId());
								if (listtableid.size() == (everydata + 1) && count < modnum) {
									taskid = UUIDUtil.getUUID();
									parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
									task.setAttribute8(oldId);
									task.setId(taskid);
									task.setTaskNo(taskid);
									task.setTaskName(oldname + "_" + name);
									name++;
									parameterPluginMapper.insertTask(task);
									listtableid = new ArrayList<String>();
									count++;
									// oldID
									taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
									if (taskTabownerRelationByTaskId.size() > 0) {
										for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
											TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
											taskTabownerRelation.setId(UUIDUtil.getUUID());
											taskTabownerRelation.setTaskId(taskid);
											taskTabownerRelation.setAttribute8(oldId);
											int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
											if (k != 1) {

											}
										}
									}
									taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
								} else if (listtableid.size() == everydata && count >= modnum) {
									taskid = UUIDUtil.getUUID();
									parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
									task.setAttribute8(oldId);
									task.setId(taskid);
									task.setTaskNo(taskid);
									task.setTaskName(oldname + "_" + name);
									name++;
									parameterPluginMapper.insertTask(task);
									listtableid = new ArrayList<String>();
									// oldID
									taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
									if (taskTabownerRelationByTaskId.size() > 0) {
										for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
											TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
											taskTabownerRelation.setId(UUIDUtil.getUUID());
											taskTabownerRelation.setTaskId(taskid);
											taskTabownerRelation.setAttribute8(oldId);
											int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
											if (k != 1) {

											}
										}
									}
									taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
								} else if (i == (non_clobblob.size() - 1) && (i + 1) % everydata != 0) {
									taskid = UUIDUtil.getUUID();
									parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
									task.setAttribute8(oldId);
									task.setId(taskid);
									task.setTaskNo(taskid);
									task.setTaskName(oldname + "_" + name);
									name++;
									parameterPluginMapper.insertTask(task);
									// oldID
									taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
									if (taskTabownerRelationByTaskId.size() > 0) {
										for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
											TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
											taskTabownerRelation.setId(UUIDUtil.getUUID());
											taskTabownerRelation.setTaskId(taskid);
											taskTabownerRelation.setAttribute8(oldId);
											int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
											if (k != 1) {

											}
										}
									}
									taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
								}
							}
							// 删除原主任务
							parameterPluginMapper.deleteTaskById(oldId);
							// 删除原关系
							// taskTabownerRelationMapper.deleteByTaskId((oldId+",").split(","));
							return 1;
						} else {
							// 10%5==0////////////////////////////////////////////////////
							int name = 1;
							List<String> listtableid = new ArrayList<String>();

							// 拆分主任务
							for (int i = 0; i < non_clobblob.size(); i++) {
								listtableid.add(non_clobblob.get(i).getTableId());
								if (listtableid.size() == everydata) {
									taskid = UUIDUtil.getUUID();
									parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
									task.setAttribute8(oldId);
									task.setId(taskid);
									task.setTaskNo(taskid);
									task.setTaskName(oldname + "_" + name);
									name++;
									parameterPluginMapper.insertTask(task);
									listtableid = new ArrayList<String>();
									// oldID
									taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
									if (taskTabownerRelationByTaskId.size() > 0) {
										for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
											TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
											taskTabownerRelation.setId(UUIDUtil.getUUID());
											taskTabownerRelation.setTaskId(taskid);
											taskTabownerRelation.setAttribute8(oldId);
											int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
											if (k != 1) {

											}
										}
									}
									taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
								} else if (i == (non_clobblob.size() - 1) && (i + 1) % everydata != 0) {
									taskid = UUIDUtil.getUUID();
									parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
									task.setAttribute8(oldId);
									task.setId(taskid);
									task.setTaskNo(taskid);
									task.setTaskName(oldname + "_" + name);
									name++;
									parameterPluginMapper.insertTask(task);
									// oldID
									taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
									if (taskTabownerRelationByTaskId.size() > 0) {
										for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
											TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
											taskTabownerRelation.setId(UUIDUtil.getUUID());
											taskTabownerRelation.setTaskId(taskid);
											taskTabownerRelation.setAttribute8(oldId);
											int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
											if (k != 1) {

											}
										}
									}
									taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
								}
							}
							// 删除原主任务
							parameterPluginMapper.deleteTaskById(oldId);
							// 删除原关系
							// taskTabownerRelationMapper.deleteByTaskId((oldId+",").split(","));
							return 1;
						}
					}
				} else {
					// 确定 分为 paradata
					// 组////////////////////clobblob.size()==tableList.size()//////////////////////////////////////
					int everydata = tableList.size() / paradata;
					if (tableList.size() % paradata != 0) {
						int name = 1;
						// 余数----
						int modnum = tableList.size() % paradata;
						int count = 0;
						List<String> listtableid = new ArrayList<String>();
						List<TaskTabownerRelation> taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
						String oldId = taskId;
						String oldname = task.getTaskName();
						// 拆分主任务
						for (int i = 0; i < tableList.size(); i++) {
							listtableid.add(tableList.get(i).getTableId());
							if (listtableid.size() == (everydata + 1) && count < modnum) {
								String taskid = UUIDUtil.getUUID();
								parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
								task.setAttribute8(oldId);
								task.setId(taskid);
								task.setTaskNo(taskid);
								if (clobblob.size() == tableList.size()) {
									task.setTaskName(oldname + "_" + name + "CLOB|BLOB");
								} else {
									task.setTaskName(oldname + "_" + name);
								}
								name++;
								parameterPluginMapper.insertTask(task);
								listtableid = new ArrayList<String>();
								count++;
								// oldID
								taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
								if (taskTabownerRelationByTaskId.size() > 0) {
									for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
										TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
										taskTabownerRelation.setId(UUIDUtil.getUUID());
										taskTabownerRelation.setTaskId(taskid);
										taskTabownerRelation.setAttribute8(oldId);
										int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
										if (k != 1) {

										}
									}
								}
								taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
							} else if (listtableid.size() == everydata && count >= modnum) {
								String taskid = UUIDUtil.getUUID();
								parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
								task.setAttribute8(oldId);
								task.setId(taskid);
								task.setTaskNo(taskid);
								if (clobblob.size() == tableList.size()) {
									task.setTaskName(oldname + "_" + name + "CLOB|BLOB");
								} else {
									task.setTaskName(oldname + "_" + name);
								}
								// task.setTaskName(oldname+"_"+name);
								name++;
								parameterPluginMapper.insertTask(task);
								listtableid = new ArrayList<String>();
								// oldID
								taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
								if (taskTabownerRelationByTaskId.size() > 0) {
									for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
										TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
										taskTabownerRelation.setId(UUIDUtil.getUUID());
										taskTabownerRelation.setTaskId(taskid);
										taskTabownerRelation.setAttribute8(oldId);
										int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
										if (k != 1) {

										}
									}
								}
								taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
							} else if (i == (tableList.size() - 1) && (i + 1) % everydata != 0) {
								String taskid = UUIDUtil.getUUID();
								parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
								task.setAttribute8(oldId);
								task.setId(taskid);
								task.setTaskNo(taskid);
								if (clobblob.size() == tableList.size()) {
									task.setTaskName(oldname + "_" + name + "CLOB|BLOB");
								} else {
									task.setTaskName(oldname + "_" + name);
								}
								// task.setTaskName(oldname+"_"+name);
								name++;
								parameterPluginMapper.insertTask(task);
								// oldID
								taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
								if (taskTabownerRelationByTaskId.size() > 0) {
									for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
										TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
										taskTabownerRelation.setId(UUIDUtil.getUUID());
										taskTabownerRelation.setTaskId(taskid);
										taskTabownerRelation.setAttribute8(oldId);
										int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
										if (k != 1) {

										}
									}
								}
								taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
							}
						}
						// 删除原主任务
						parameterPluginMapper.deleteTaskById(oldId);
						// 删除原关系
						// taskTabownerRelationMapper.deleteByTaskId((oldId+",").split(","));
						return 1;
					} else {
						// 10%5==0////////////////////////////////////////////////////
						int name = 1;
						List<String> listtableid = new ArrayList<String>();
						List<TaskTabownerRelation> taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
						String oldId = taskId;
						String oldname = task.getTaskName();
						// 拆分主任务
						for (int i = 0; i < tableList.size(); i++) {
							listtableid.add(tableList.get(i).getTableId());
							if (listtableid.size() == everydata) {
								String taskid = UUIDUtil.getUUID();
								parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
								task.setAttribute8(oldId);
								task.setId(taskid);
								task.setTaskNo(taskid);
								if (clobblob.size() == tableList.size()) {
									task.setTaskName(oldname + "_" + name + "CLOB|BLOB");
								} else {
									task.setTaskName(oldname + "_" + name);
								}
								// task.setTaskName(oldname+"_"+name);
								name++;
								parameterPluginMapper.insertTask(task);
								listtableid = new ArrayList<String>();
								// oldID
								taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
								if (taskTabownerRelationByTaskId.size() > 0) {
									for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
										TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
										taskTabownerRelation.setId(UUIDUtil.getUUID());
										taskTabownerRelation.setTaskId(taskid);
										taskTabownerRelation.setAttribute8(oldId);
										int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
										if (k != 1) {

										}
									}
								}
								taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
							} else if (i == (tableList.size() - 1) && (i + 1) % everydata != 0) {
								String taskid = UUIDUtil.getUUID();
								parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, oldId);
								task.setAttribute8(oldId);
								task.setId(taskid);
								task.setTaskNo(taskid);
								if (clobblob.size() == tableList.size()) {
									task.setTaskName(oldname + "_" + name + "CLOB|BLOB");
								} else {
									task.setTaskName(oldname + "_" + name);
								}
								// task.setTaskName(oldname+"_"+name);
								name++;
								parameterPluginMapper.insertTask(task);
								// oldID
								taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(oldId);
								if (taskTabownerRelationByTaskId.size() > 0) {
									for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
										TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
										taskTabownerRelation.setId(UUIDUtil.getUUID());
										taskTabownerRelation.setTaskId(taskid);
										taskTabownerRelation.setAttribute8(oldId);
										int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
										if (k != 1) {

										}
									}
								}
								taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
							}
						}
						// 删除原主任务
						parameterPluginMapper.deleteTaskById(oldId);
						// 删除原关系
						// taskTabownerRelationMapper.deleteByTaskId((oldId+",").split(","));
						return 1;
					}
				}
			}

			// }
		} catch (Exception e) {
			e.printStackTrace();
			logger.error(e.toString());
		}
		return 0;
	}

	@Override
	public int getTabledataByid(String id) {

		return parameterPluginMapper.getTabledataByid(id);
	}

	@Override
	public boolean isParentTaskid(String taskId) {
		return parameterPluginMapper.isParentTaskid(taskId);
	}

	@Override
	public boolean isSubsetTaskid(String taskId) {
		return parameterPluginMapper.isParentTaskid(taskId);
	}

	@Override
	public String getParentId(String taskId) {
		return parameterPluginMapper.getParentId(taskId);
	}

	@Override
	public int isRunningBytaskid(String taskId) {
		return parameterPluginMapper.isRunningBytaskid(taskId);
	}

	@Override
	public List<String> getSubsetTaskid(String taskId) {
		return parameterPluginMapper.getSubsetTaskid(taskId);
	}

	@Override
	public List<String> getTableTaskid(String taskId) {
		return parameterPluginMapper.getTableTaskid(taskId);
	}

	@Override
	public Task selectByPrimaryKey(String taskId) {
		return taskMapper.selectByPrimaryKey(taskId);
	}

	@Override
	public int insertTask(Task task) {
		return parameterPluginMapper.insertTask(task);
	}

	@Override
	public int deleteTaskById(String string) {
		return parameterPluginMapper.deleteTaskById(string);

	}

	@Override
	public int updateTabletaskidByTaskid(String parentid, List<String> tableTaskid, String userid) {
		String att = null;
		return parameterPluginMapper.updateTabletaskidByTaskid1(parentid, tableTaskid, userid, att);
	}

	@Override
	public List<TaskTabownerRelation> getTaskTabownerRelationByTaskId(String taskId) {
		return taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(taskId);
	}

	@Override
	public int insert(TaskTabownerRelation taskTabownerRelation) {

		return taskTabownerRelationMapper.insert(taskTabownerRelation);
	}

	@Override
	public int deletetasktabownerrealation(String id) {

		return taskTabownerRelationMapper.deletetasktabownerrealation(id);
	}

	@Override
	public List<Integer> checkBytaskid(String parentid) {

		return parameterPluginMapper.checkBytaskid(parentid);
	}

	@Override
	public List<TaskTabownerRelation> getTaskTabownerRelationByTaskIds(String taskId) {
		return taskTabownerRelationMapper.getTaskTabownerRelationByTaskIds(taskId);
	}

	// 170915 按大小排序分组
	/*
	 * 1,抽取方法 2,查询 order by store size 3,分组 hashmap 4,for 5,偶行反转
	 */
	@Override
	public int _addOrUpdate(
			String taskName,
				String sourceOrTargetName,
				String status,
				String enforceStartDate,
				String enforceEndDate,
				String sOrt,
				String taskType,
				String userId,
				String onSortColumn,
				String onOrderColumn,
				String para,
				String taskId) {
		if (sOrt.equals("source")) {
			sOrt = "SOURCE_ID";// 源
		}
		if (sOrt.equals("target")) {
			sOrt = "TARGET_ID";// 目标
		}
		if (!enforceStartDate.equals("")) {
			enforceStartDate += " 00:00:00";
		}
		if (!enforceEndDate.equals("")) {
			enforceEndDate += " 23:59:59";
		}
		taskName = taskName.trim();
		sourceOrTargetName = sourceOrTargetName.trim();
		// ///////////////////////////////////////////////////
/*		
 * if(sum==11){this.easyui_outJsonByMsg("每组一个表,任务分组完毕!");
		} else if(sum==1){this.easyui_outJsonByMsg("任务分组完毕!");
		}else if(sum==2){this.easyui_outJsonByErrorMsg("只有一个表不分组！");
		}else if(sum==3){this.easyui_outJsonByErrorMsg("任务中表不存在！");			
		}	*/
         Map<String, Integer>statusMap=new HashMap<String, Integer>();
		try {
			// 1,SELECT * FROM `hd_table_task` where
			// TASK_ID='f81f235078864e76bc3c13b071ab0831' ORDER BY STORE_SIZE desc,TABLE_NAME
			int paradata = Integer.valueOf(para);
			Task task = taskMapper.selectByPrimaryKey(taskId);
			List<TableTask> tableList = parameterPluginMapper.getTableByTaskIds(taskId);
			//表状态   任务状态
			statusMap.put("taskid", task.getStatus());
			for (int i = 0; i < tableList.size(); i++) {
				statusMap.put(tableList.get(i).getTableId(), tableList.get(i).getStatus());
			}
			String oldId = taskId;
			List<List<TableTask>> grouplist = getListGroup(tableList, paradata);			
			//if(sum==3){this.easyui_outJsonByErrorMsg("任务中表不存在！");	
			if(tableList.size()<1){
				return 3;
			}
			//if(sum==2){this.easyui_outJsonByErrorMsg("只有一个表不分组！");
			if(tableList.size()==1){
				return 2;
			}
	        //if(sum==11){this.easyui_outJsonByMsg("每组一个表,任务分组完毕!");
			if(tableList.size()<=paradata){
				for(int i=0;i<grouplist.size();i++){
					assignTask(task, i+1, grouplist.get(i),statusMap);
				}			
				// 删除原主任务
				parameterPluginMapper.deleteTaskById(oldId);
				return 11;
			}else {
				//if(sum==1){this.easyui_outJsonByMsg("任务分组完毕!");
				for(int i=0;i<grouplist.size();i++){
					assignTask(task, i+1, grouplist.get(i),statusMap);
				}			
				// 删除原主任务
				parameterPluginMapper.deleteTaskById(oldId);
				return 1;
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error(e.toString());
		}
		return 0;
	}

	private void assignTask(Task task, int name, List<TableTask> listtable,Map<String, Integer>statusMap) {

		if(listtable.size()==0) return;
		List<TaskTabownerRelation> taskTabownerRelationByTaskId=new ArrayList<TaskTabownerRelation>();
		List<String>listtableid=new ArrayList<String>();
		String taskid = UUIDUtil.getUUID();
		for (int i = 0; i < listtable.size(); i++) {
			listtableid.add(listtable.get(i).getTableId());
			//System.out.println(listtable.get(i).getTableName()+"     ==========================================        "+task.getTaskName() + "_" + name);
		}
		parameterPluginMapper.updateTabletaskidByTaskid(listtableid, taskid, task.getId());
		Task taskNew = new Task();
		cloneTask(task,taskNew);
		taskNew.setId(taskid);
		taskNew.setTaskNo(taskid);
		taskNew.setAttribute8( task.getId());
		if(statusMap.get("taskid")==9){
		taskNew.setStatus(newStatus(statusMap,listtableid));}
		taskNew.setTaskName(task.getTaskName() + "_" + name);
		name++;
		parameterPluginMapper.insertTask(taskNew);
		// oldID
		taskTabownerRelationByTaskId = taskTabownerRelationMapper.getTaskTabownerRelationByTaskId(task.getId());
		if (taskTabownerRelationByTaskId.size() > 0) {
			for (int j = 0; j < taskTabownerRelationByTaskId.size(); j++) {
				TaskTabownerRelation taskTabownerRelation = taskTabownerRelationByTaskId.get(j);
				taskTabownerRelation.setId(UUIDUtil.getUUID());
				taskTabownerRelation.setTaskId(taskid);
				taskTabownerRelation.setAttribute8(task.getId());
				int k = taskTabownerRelationMapper.insert(taskTabownerRelation);
				if (k != 1) {

				}
			}
		}
		//taskTabownerRelationByTaskId = new ArrayList<TaskTabownerRelation>();
//		return name;
	}


	private Integer newStatus(Map<String, Integer> statusMap, List<String> listtableid) {
		Set<Integer> set=new HashSet<Integer>();
		for (int i = 0; i < listtableid.size(); i++) {
			set.add(statusMap.get(listtableid.get(i)));
		}
		if(set.size()>1){
			return 9;
		}else {
			return (Integer) set.toArray()[0];
		}
	}

	private void cloneTask(Task task, Task taskNew) {
		//-------------------------------------------
		taskNew.setAllTab(task.getAllTab()              );                   
		taskNew.setAttribute10(task.getAttribute10()         );              
		taskNew.setAttribute1(task.getAttribute1()          );               
		taskNew.setAttribute2(task.getAttribute2()          );               
		taskNew.setAttribute3(task.getAttribute3()          );               
		taskNew.setAttribute4(task.getAttribute4()          );               
		taskNew.setAttribute5(task.getAttribute5()          );               
		taskNew.setAttribute6(task.getAttribute6()          );               
		taskNew.setAttribute7(task.getAttribute7()          );               
		taskNew.setAttribute8(task.getAttribute8()          );               
		taskNew.setAttribute9(task.getAttribute9()          );               
		taskNew.setCompleteTotal(task.getCompleteTotal()       );            
		taskNew.setCreatedBy(task.getCreatedBy()           );                
		taskNew.setCreationDate(task.getCreationDate()        );             
		taskNew.setDescription(task.getDescription()         );              
		taskNew.setDropTmp(task.getDropTmp()             );                  
		taskNew.setEndDate(task.getEndDate()             );                  
		taskNew.setExecuteCondition(task.getExecuteCondition()    );         
		taskNew.setExecuteCount(task.getExecuteCount()        );             
		taskNew.setExecuteType(task.getExecuteType()         );              
		taskNew.setExecuteWay(task.getExecuteWay()          );               
		taskNew.setId(task.getId()                  );                       
		taskNew.setInterfaceUrl(task.getInterfaceUrl()        );             
		taskNew.setIsResume(task.getIsResume()            );                 
		taskNew.setIsSysCount(task.getIsSysCount()          );               
		taskNew.setLastUpdateDate(task.getLastUpdateDate()      );           
		taskNew.setLastUpdatedBy(task.getLastUpdatedBy()       );            
		taskNew.setNextTimeExecuteDate(task.getNextTimeExecuteDate() );      
		taskNew.setPretreatmentCount(task.getPretreatmentCount()   );        
		taskNew.setPretreatmentLock(task.getPretreatmentLock()    );         
		taskNew.setRebuildTarget(task.getRebuildTarget()       );            
		taskNew.setRetmessage(task.getRetmessage()          );               
		taskNew.setRulesPath(task.getRulesPath()           );                
		taskNew.setRunMode(task.getRunMode()             );                  
		taskNew.setScanTaskId(task.getScanTaskId()          );               
		taskNew.setSkipDirtyData(task.getSkipDirtyData()       );            
		taskNew.setSkipSucceed(task.getSkipSucceed()         );              
		taskNew.setSkipTmptab(task.getSkipTmptab()          );               
		taskNew.setSourceId(task.getSourceId()            );                 
		taskNew.setSplitNumber(task.getSplitNumber()         );              
		taskNew.setStartDate(task.getStartDate()           );                
		taskNew.setStatus(task.getStatus()              );                   
		taskNew.setSubmitNumber(task.getSubmitNumber()        );             
		taskNew.setSumTotal(task.getSumTotal()            );                 
		taskNew.setSynTag(task.getSynTag()              );                   
		taskNew.setTargetId(task.getTargetId()            );                 
		taskNew.setTaskHisId(task.getTaskHisId()           );                
		taskNew.setTaskName(task.getTaskName()            );                 
		taskNew.setTaskNo(task.getTaskNo()              );                   
		taskNew.setTaskType(task.getTaskType()            );                 
		taskNew.setTemplateId(task.getTemplateId()          );               
		taskNew.setTgtTmpTableSpace(task.getTgtTmpTableSpace()    );         
		taskNew.setThreadCount(task.getThreadCount()         );              
		taskNew.setTimeDiffent(task.getTimeDiffent()         );              
		taskNew.setTruncatetgtdata(task.getTruncatetgtdata()     );          
		                                                                     
	}

	public static List<List<TableTask>> getListGroup(List<TableTask>list,int data){
	   List<List<TableTask>> relist = new ArrayList<List<TableTask>>();
	   int num=data;
		for(int i=0;i<num;i++){
			List<TableTask> tbList = new ArrayList<TableTask>();
			relist.add(tbList);
		}
		int m = 0;
		// 0,1,2,3,4,5,6,7,8,9data
		for (int i = 0; i < list.size(); i++) {
			if(i/num%2==1){//偶数行
				m = num - i % num -1;
			}else{
				m = i % num ;

			}
			List<TableTask> tbList = relist.get(m);
			tbList.add(list.get(i));
		//	hMap.get(m).add(list.get(i));
			System.out.println(i+list.get(i).toString());
		}
		return relist;
   }
	
}
