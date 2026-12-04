package com.zhhr.dao;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.TableColumnsTask;
import com.zhhr.vo.MaskCol;
import com.zhhr.vo.TableColumnTaskBean;

public interface TableColumnsTaskMapper {
    int deleteByPrimaryKey(String columnId);

    int insert(TableColumnsTask record);

    int insertSelective(TableColumnsTask record);

    TableColumnsTask selectByPrimaryKey(String columnId);

    int updateByPrimaryKeySelective(TableColumnsTask record);

    int updateByPrimaryKey(TableColumnsTask record);
    
    List<TableColumnsTask> getColumnTask(@Param("tableId")String tableId);
    
    //按表id查找列list
    List<TableColumnsTask> getTableColumnsTaskListByTableId(@Param("tableId")String tableId);

    //按表id查找列list
    List<TableColumnsTask> getDsdTableColumnsTaskListByTableId(@Param("tableId")String tableId);

    //按表id查找列list
    List<TableColumnsTask> getLikeXmlTableColumnsTaskListByTableId(@Param("tableId")String tableId,@Param("colName")String colName);
    
    
    //按表id查找列list
    List<TableColumnsTask> getTableColumnsTaskListByTableIdOnlyDisable(@Param("tableId")String tableId);
    //按表id查找列list
    List<TableColumnTaskBean> getTableColumnsTaskBeanListByTableId(@Param("tableId")String tableId);    
    //按表id批量删除
    int deleteByTableId(String tableId);
    //修改表状态
    int modColumnStatus(@Param("columnId")String columnId,@Param("status")String status);
    //修改表描述
    int modifyColumnDescription(@Param("tableId")String tableId,@Param("columnName")String columnName,@Param("description")String description);
    
    //通过表任务id获取脱敏列
    List<MaskCol> getMaskCols(@Param("table_id")String tableId);
    
    //通过表任务id获取脱敏列(固定长度文件脱敏使用)
    List<MaskCol> getMaskColsFl(@Param("table_id")String tableId);
    
    //通过表任务id获取脱敏列和算法名称
    List<Map<String,String>> getMaskColsAndRuleName(@Param("tableId")String tableId);
    
    //通过表任务id获取列名
    List<String> getColsListByTableId(String tableId);
    
    //通过表任务id获取脱敏列名
    List<String> getMaskColsByTableId(String tableId);

    //根据表任务id和敏感项名称获取列名
	List<String> getColsByTableIdAndElementname(@Param("tableId")String tableId,@Param("elementNames")String[] elementNames);
	
	//根据表任务id获取除text,image,ntext的类型
	List<String> getColsByid(String tableId);
	
	//根据表任务id获取除text,image,ntext的类型主键
    List<String> getKeyColsByid(String tableId);
}