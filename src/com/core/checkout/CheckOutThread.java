package com.core.checkout;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.zhhr.dao.CheckoutNotMaskingContentMapper;
import com.zhhr.dao.CheckoutTableMapper;
import com.zhhr.dao.CheckoutTableMaskingColMapper;
import com.zhhr.dao.CheckoutTableUniqueColMapper;
import com.zhhr.entity.CheckoutNotMaskingContent;
import com.zhhr.entity.CheckoutTable;
import com.zhhr.entity.CheckoutTableMaskingCol;
import com.zhhr.entity.CheckoutTableUniqueCol;
import com.zhhr.util.SpringUtil;


public abstract class CheckOutThread {

	/**
	 * 更新开始时间
	 * @param tableTask
	 */
	public void updateStartDate(CheckoutTable tableTask) {
		CheckoutTableMapper ctm = (CheckoutTableMapper)SpringUtil.getBean("checkoutTableMapper");
		CheckoutTable table_start = new CheckoutTable();
		table_start.setCheckoutTableId(tableTask.getCheckoutTableId());
		table_start.setStartDate(new Date());
		ctm.updateByPrimaryKeySelective(table_start);
	}

	/**
	 * 根据校验表Id查询列的信息
	 * @param checkoutTableId
	 * @return
	 */
	public List<CheckoutTableMaskingCol> getMaskingColsByTableId(
			String checkoutTableId) {
		CheckoutTableMaskingColMapper ctmcm = (CheckoutTableMaskingColMapper)SpringUtil.getBean("checkoutTableMaskingColMapper");
		return ctmcm.getMaskingColsByTableId(checkoutTableId);
	}

	/**
	 * 根据校验表Id查询索引列的信息
	 * @param checkoutTableId
	 * @return
	 */
	public List<CheckoutTableUniqueCol> getUniqueColsByTableId(
			String checkoutTableId) {
		CheckoutTableUniqueColMapper ctucm = (CheckoutTableUniqueColMapper)SpringUtil.getBean("checkoutTableUniqueColMapper");
		return ctucm.getUniqueColsByTableId(checkoutTableId);
	}

	/**
	 * 拼接索引列
	 * @param uniqueCols
	 * @return
	 */
	public String getUniqueColsStr(List<CheckoutTableUniqueCol> uniqueCols) {
		String str = "";
		for (CheckoutTableUniqueCol checkoutTableUniqueCol : uniqueCols) {
			String unique_cols = checkoutTableUniqueCol.getUniqueColName();
			String[] split = unique_cols.split("，",-1);
			for (String col : split) {
				str +=col+",";
			}
		}
		return str;
	}

	/**
	 * 根据查询Map拼接查询目标sql
	 * @param map
	 * @param targetTableName
	 * @param maskingColName
	 * @param dateMap 
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getTargetQuerySql(Map map, String targetTableName,
			String maskingColName, Map<String, String> dateMap) {
		String sql = "select \""+maskingColName+"\" from "+targetTableName+" where 1=1";
		StringBuilder sql2= new StringBuilder();
		for (Object ob :  map.keySet()) {
			if(maskingColName.equalsIgnoreCase(ob.toString())){
				continue;
			}
			if(null!=dateMap && null!=dateMap.get(ob.toString())){
				sql2.append(" and ").append(ob).append("=to_date('").append(map.get(ob)).append("','yyyy-MM-dd')");
			}else{
				sql2.append(" and ").append(ob).append("='").append(map.get(ob)).append("'");
			}
		}
		return sql+sql2.toString();
	}

	/**
	 * 更新列任务
	 * @param maskCol
	 */
	public void updateMaskCol(CheckoutTableMaskingCol maskCol) {
		CheckoutTableMaskingColMapper ctmcm = (CheckoutTableMaskingColMapper)SpringUtil.getBean("checkoutTableMaskingColMapper");
		ctmcm.updateByPrimaryKeySelective(maskCol);
	}

	/**
	 * 插入错误信息
	 * @param notMaskingContent
	 */
	public void insertNotMaskingContent(
			CheckoutNotMaskingContent notMaskingContent) {
		CheckoutNotMaskingContentMapper cnmcm = (CheckoutNotMaskingContentMapper)SpringUtil.getBean("checkoutNotMaskingContentMapper");
		cnmcm.insertSelective(notMaskingContent);
	}

	/**
	 * 更新表任务时间和表结束状态
	 * @param tableTask 
	 * @param status
	 */
	public void updateTableStatusAndEndDate(CheckoutTable tableTask, int status) {
		CheckoutTableMapper ctm = (CheckoutTableMapper)SpringUtil.getBean("checkoutTableMapper");
		CheckoutTable table_end = new CheckoutTable();
		table_end.setCheckoutTableId(tableTask.getCheckoutTableId());
		table_end.setStatus(status);
		table_end.setEndDate(new Date());
		ctm.updateByPrimaryKeySelective(table_end);
	}
	
	
}
