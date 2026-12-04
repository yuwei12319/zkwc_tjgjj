package com.zhhr.dao;

import com.zhhr.entity.Ssh;
import com.zhhr.entity.SshExample;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface SshMapper {
    long countByExample(SshExample example);

    int deleteByExample(SshExample example);

    int deleteByPrimaryKey(String id);

    int insert(Ssh record);

    int insertSelective(Ssh record);

    List<Ssh> selectByExample(SshExample example);

    Ssh selectByPrimaryKey(String id);

    int updateByExampleSelective(@Param("record") Ssh record, @Param("example") SshExample example);

    int updateByExample(@Param("record") Ssh record, @Param("example") SshExample example);

    int updateByPrimaryKeySelective(Ssh record);

    int updateByPrimaryKey(Ssh record);
    
    List<Ssh> getSshPage(@Param("sshName")String sshName);
    
    Ssh selectBySshName(@Param("sshName") String sshName);
    
    List<Ssh> getSshPageByCreateBy(@Param("sshName")String sshName,@Param("createBy")String createBy);
}