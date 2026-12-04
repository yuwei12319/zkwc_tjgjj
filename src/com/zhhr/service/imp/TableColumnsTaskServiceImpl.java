package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.core.utils.ContantsUtils;
import com.zhhr.dao.MsTableColumnsTaskMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.service.TableColumnsTaskService;
import com.zhhr.vo.MsTableColumnTaskBean;
import com.zhhr.vo.TableColumnTaskBean;

@Service("tableColumnsTaskService")
public class TableColumnsTaskServiceImpl implements TableColumnsTaskService {

	@Resource
	private TableColumnsTaskMapper tableColumnsTaskMapper;
	
	@Resource
	private MsTableColumnsTaskMapper msTableColumnsTaskMapper;
	
	@Resource
	private TableTaskMapper tableTaskMapper;
	
	@Resource
	private TaskMapper taskMapper;
	
	@Override
	public List<TableColumnsTask> getTableColumnsTaskListByTableId(
			String tableId) {
		
		return tableColumnsTaskMapper.getTableColumnsTaskListByTableId(tableId);
	}
	/**
	 * 状态
	 */
	public int modColumnStatus(String columnId,String status){
		return tableColumnsTaskMapper.modColumnStatus(columnId,status);
	};
	/**
	 * 列任务查询
	 */
	public List<TableColumnTaskBean> getTableColumnsTaskBeanListByTableId(String tableId){
		 List<TableColumnTaskBean> tableColumnTaskList = tableColumnsTaskMapper.getTableColumnsTaskBeanListByTableId(tableId);
		 
		 return tableColumnTaskList;
	};	
	
	
	/**
	 * 列任务查询
	 */
	public List<TableColumnTaskBean> getXmlTableColumnsTaskBeanListByTableId(String tableId){
		 List<TableColumnTaskBean> tableColumnTaskList = tableColumnsTaskMapper.getTableColumnsTaskBeanListByTableId(tableId);
		 
		 
		 List<TableColumnTaskBean> tableColumnTaskList_new = new ArrayList<TableColumnTaskBean>();
		 
		 if(null != tableColumnTaskList && tableColumnTaskList.size()>=1){
			 
			 for(TableColumnTaskBean TableColumnTaskBean:tableColumnTaskList){
				 String columnName = TableColumnTaskBean.getColumnName();
				 
				 columnName =columnName.replace("xml☆☆","");
				 
				 columnName =columnName.replace("☆☆","(XML字段，其中").replace("☆","节点)").replace("=","");
					
				 
				 TableColumnTaskBean.setColumnName(columnName);
				 
				 tableColumnTaskList_new.add(TableColumnTaskBean);
				 
			 }
			 
		 }
		 
		 return tableColumnTaskList_new;
	};	
	
	
	public List<TableColumnTaskBean> getTableColumnsTaskBeanListMsByTableId(String tableId){
		List<TableColumnTaskBean> tableColumnTaskList = tableColumnsTaskMapper.getTableColumnsTaskBeanListByTableId(tableId);
		if(tableColumnTaskList==null||tableColumnTaskList.size()==0){
			List<MsTableColumnTaskBean> msTableColumnTaskList = msTableColumnsTaskMapper.getTableColumnsTaskBeanListMsByTableId(tableId);
			MsTableColumnTaskBean mtctb = null;
			TableColumnTaskBean tct = null;
			for(Iterator ti = msTableColumnTaskList.iterator();ti.hasNext();){
				mtctb = (MsTableColumnTaskBean)ti.next();
				tct = new TableColumnTaskBean();
				tct.setAttribute1(mtctb.getAttribute1());
				tct.setAttribute1(mtctb.getAttribute2());
				tct.setAttribute1(mtctb.getAttribute3());
				tct.setAttribute1(mtctb.getAttribute4());
				tct.setAttribute1(mtctb.getAttribute5());
				tct.setAttribute1(mtctb.getAttribute6());
				tct.setAttribute1(mtctb.getAttribute7());
				tct.setAttribute1(mtctb.getAttribute8());
				tct.setAttribute1(mtctb.getAttribute9());
				tct.setAttribute1(mtctb.getAttribute10());
				tct.setBussineType(mtctb.getBussineType());
				tct.setColumnId(mtctb.getColumnId());
				tct.setColumnName(mtctb.getColumnName());
				tct.setCreatedBy(mtctb.getCreatedBy());
				tct.setCreationDate(mtctb.getCreationDate());
				tct.setDataLength(mtctb.getDataLength());
				tct.setDataType(mtctb.getDataType());
				tct.setDescription(mtctb.getDescription());
				tct.setDisableStatus(mtctb.getDisableStatus());
				tct.setElementId(mtctb.getElementId());
				tct.setFkTag(mtctb.getFkTag());
				tct.setLastUpdateDate(mtctb.getLastUpdateDate());
				tct.setLastUpdatedBy(mtctb.getLastUpdatedBy());
				tct.setNullable(mtctb.getNullable());
				tct.setPkFlag(mtctb.getPkFlag());
				tct.setSecurityRuleId(mtctb.getSecurityRuleId());
				tct.setSecurityRuleName(mtctb.getSecurityRuleName());
				tct.setSeq(mtctb.getSeq());
				tct.setStatus(mtctb.getStatus());
				tct.setSynTag(mtctb.getSynTag());
				tct.setTableId(mtctb.getTableId());
				tct.setUniqueIndexFlag(mtctb.getUniqueIndexFlag());
				tableColumnTaskList.add(tct);
			}
		} 
		return tableColumnTaskList;
	};
	@Override
	public String checkCompare(String tableId) {
		TableTask tableTask = tableTaskMapper.selectByPrimaryKey(tableId);
		Task task = taskMapper.selectByPrimaryKey(tableTask.getTaskId());
		if(!ContantsUtils.MASKING_TYPE_DB_TO_DB.equalsIgnoreCase(task.getTaskType())
			&&	
		   !ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task.getTaskType())
			&&	
		   !ContantsUtils.MASKING_TYPE_FILE_TO_FILE.equalsIgnoreCase(task.getTaskType())
		   &&	
		   !ContantsUtils.MASKING_TYPE_FILE_TO_DB.equalsIgnoreCase(task.getTaskType())	
		){
			return "请选择库到库或库到文件或文件到文件或文件到库任务进行对比!";
		}
		//获取表任务状态
		if(4 != tableTask.getStatus() && 18!=tableTask.getStatus() 
				&& 25!=tableTask.getStatus()){
			return "请选择执行成功的任务进行对比!";
		}
		return null;
	}
}
