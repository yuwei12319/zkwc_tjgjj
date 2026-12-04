package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.MsTableColumnsTask;
import com.zhhr.vo.MaskCol;
import com.zhhr.vo.MsTableColumnTaskBean;
import com.zhhr.vo.TableColumnTaskBean;

public interface MsTableColumnsTaskMapper {
    int deleteByPrimaryKey(String columnId);

    int insert(MsTableColumnsTask record);

    int insertSelective(MsTableColumnsTask record);

    MsTableColumnsTask selectByPrimaryKey(String columnId);

    int updateByPrimaryKeySelective(MsTableColumnsTask record);

    int updateByPrimaryKey(MsTableColumnsTask record);
    
    List<MsTableColumnsTask> getColumnTask(@Param("tableId")String tableId);
    
    //按表id查找列list
    List<MsTableColumnsTask> getTableColumnsTaskListByTableId(@Param("tableId")String tableId);
  //按表id查找列list
    List<MsTableColumnsTask> getTableColumnsTaskListByTableIdOnlyDisable(@Param("tableId")String tableId);
    //按表id查找列list
    List<MsTableColumnTaskBean> getTableColumnsTaskBeanListMsByTableId(@Param("tableId")String tableId);    
    //按表id批量删除
    int deleteByTableId(String tableId);
    //修改表状态
    int modColumnStatus(@Param("columnId")String columnId,@Param("status")String status);
    //修改表描述
    int modifyColumnDescription(@Param("tableId")String tableId,@Param("columnName")String columnName,@Param("description")String description);
    
    //通过表任务id获取脱敏列
    List<MaskCol> getMaskCols(@Param("table_id")String tableId,@Param("ms_table_id")String msTableId);
    
    //通过表任务id获取脱敏列(固定长度文件脱敏使用)
    List<MaskCol> getMaskColsFl(@Param("table_id")String tableId);
    
    //通过表任务id获取脱敏列和算法名称
    List<Map<String,String>> getMaskColsAndRuleName(@Param("tableId")String tableId);
    
    //通过表任务id获取列名
    List<String> getColsListByTableId(String tableId);
    
    //通过表任务id获取脱敏列名
    List<String> getMaskColsByTableId(String tableId);
}