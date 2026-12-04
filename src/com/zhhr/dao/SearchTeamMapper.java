package com.zhhr.dao;

import com.zhhr.entity.SecretHis;
import org.apache.ibatis.annotations.Param;

public interface SearchTeamMapper {
    String searchTeam(@Param("sysCode")String sysCode);
}
