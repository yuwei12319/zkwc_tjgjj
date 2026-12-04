package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.TableTaskErrorInfo;
import com.zhhr.vo.TableTaskErrorinfoBean;

public interface TableTaskErrorInfoMapper {
    int deleteByPrimaryKey(String id);

    int insert(TableTaskErrorInfo record);

    int insertSelective(TableTaskErrorInfo record);

    TableTaskErrorInfo selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TableTaskErrorInfo record);

    int updateByPrimaryKey(TableTaskErrorInfo record);
    //获取错误信息
    List<TableTaskErrorInfo> getErrorList (String taskId);
    //获取但各表的错误信息
	List<TableTaskErrorinfoBean> getTabTaskErrorInfByTableId(
			@Param("tableId")String tableId,
				@Param("sort")String sort,
				@Param("order")String order);
     //获取任务内信息
	List<TableTaskErrorinfoBean> getTabTaskErrorInfByTaskId(
			@Param("tableIdList")List<String> tableIdList,
			@Param("sort")String sort,
				@Param("order")String order);
}