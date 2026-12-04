package com.zhhr.dao;

import com.zhhr.entity.ABasSys;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ABasSysMapper {

    int  insertABasSys(ABasSys aBasSys);
    /**
     * 批量新增
     *
     * @param aBasSys
     * @return
     */
    int batchInsertABasSys(List<ABasSys> aBasSys);
    /**
     * 批量更新
     *
     * @param aBasSys
     * @return
     */
    int batchUpdateABasSys(List<ABasSys> aBasSys);

    /**
     * 批量删除
     *
     * @param aBasSys
     * @return
     */
    int batchDelABasSys(List<ABasSys> aBasSys);

    /**
     * 查询全部信息
     * @return
     */
    List<String> selectAbasSysAll();

    Integer queryMaxId();

    Integer updateMaxId(@Param("mmax") Integer mmax, @Param("max")Integer max);


}
