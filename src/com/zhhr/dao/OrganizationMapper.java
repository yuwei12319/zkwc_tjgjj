package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.Organization;
import com.zhhr.entity.Parameters;

public interface OrganizationMapper {
    int deleteByPrimaryKey(String orgId);

    int insert(Organization record);

    int insertSelective(Organization record);

    Organization selectByPrimaryKey(String orgId);

    int updateByPrimaryKeySelective(Organization record);

    int updateByPrimaryKey(Organization record);
    
    //分页展示数据
    List<Organization> getOrgPage(@Param("type")String type,@Param("search")String search);
    //查询出所有的信息
    List<Organization> selectAll();
    
    List<String> selectAllIds();

    //查询北京银行的某分行的信息
    List<Organization> selectByOrgName(@Param("orgName")String orgName);

    //查询北京银行下所有分行
    List<Organization> selectAllByOrgName();

    int insertBatch(List<Organization> orgList);

    int updateBatchByOrgId(List<Organization> orgList);
    
    
}