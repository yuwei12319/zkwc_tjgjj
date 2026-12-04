package com.zhhr.dao;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.Parameters;

public interface ParametersMapper {
    int deleteByPrimaryKey(String parameterId);

    int insert(Parameters record);

    int insertSelective(Parameters record);

    Parameters selectByPrimaryKey(String parameterId);

    int updateByPrimaryKeySelective(Parameters record);

    int updateByPrimaryKey(Parameters record);
    
    //分页展示数据
    List<Parameters> getParametersPage(@Param("type")String type,@Param("search")String search);
    
    //根据参数名和参数标识查询是否重复
	int selectCountByName(String name);
	
	//根据参数名和参数标识查询是否重复
	int selectCountByCode(@Param("parameterId")String parameterId,@Param("code")String code);
	
	//删除系统参数
	int delParameters(String[] parameter_ids);
	
	//查询所有系统参数
	List<Parameters> getparameters();
	
		//根据参数名更新
	int updateByName(Parameters parameter);

	//根据参数名查询
	Parameters selectParameterByName(String secretKeyName);
	
	//根据code 查询value
	String getValueByCode(@Param("code")String code);
	
	/**
	 * 查询系统参数,获取List<Map<String,String>>
	 * @author lgw
	 * @date 2017-3-1 下午06:39:56
	 * @return
	 * @Map
	 */
	List<Map<String,String>> selectParameter();
	
	//根据code查询对象
	Parameters selectParameterByCode(@Param("code")String code);
	
	/**
	 * 执行sql更新
	 * @param sql
	 * @return
	 */
	 int executeSQL(@Param("SQL")String sql);
	 /**
		 * 执行sql查询
		 * @param sql
		 * @return
		 */
	 List<Map> querySQL(@Param("SQL")String sql);

	/**
	 * 执行sql查询
	 * @param sql
	 * @return LinkedHashMap
	 */
	 List<LinkedHashMap<String, String>> queryBySQL(@Param("SQL")String sql);
	 
}