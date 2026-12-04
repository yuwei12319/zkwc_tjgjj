package com.zhhr.dao;

import java.util.List;

import com.zhhr.vo.PushColumnVo;
import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.Version;

public interface VersionMapper {
    int deleteByPrimaryKey(String id);

    int insert(Version record);

    int insertSelective(Version record);

    Version selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(Version record);

    int updateByPrimaryKey(Version record);

	/**
	 * @author lgw
	 * @date 2017-3-6 上午10:41:11
	 * @return
	 * @List<Version>
	 */
	List<Version> selectAll();

	/**
	 * 保存版本信息
	 * @author lgw
	 * @date 2017-3-23 下午01:45:25
	 * @param list
	 * @void
	 */
	void insertAll(List<Version> list);

	/**
	 * 编辑版本信息
	 * @author lgw
	 * @date 2017-3-23 下午03:37:54
	 * @param name
	 * @return
	 * @List<Version>
	 */
	List<Version> selectByName(@Param("name")String name);

	/**
	 * 根据版本名删除
	 * @author lgw
	 * @date 2017-3-23 下午04:04:26
	 * @param name
	 * @void
	 */
	void deleteByName(String name);

	List<PushColumnVo> getSchema(@Param("database_code")String database_code, @Param("system_code")String system_code);

	List<PushColumnVo> getSchemaTable(@Param("schema")String database_code, @Param("system_code")String system_code,@Param("table")String table);

	List<PushColumnVo> getSchemaTableCol(@Param("database_code")String database_code, @Param("system_code")String system_code,@Param("table_view_code")String table_view_code);

	List<PushColumnVo> getMetaSchemaTableCol(@Param("database_code")String database_code, @Param("system_code")String system_code);


}