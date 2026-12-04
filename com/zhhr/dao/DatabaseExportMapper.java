package com.zhhr.dao;

import com.zhhr.vo.DataBaseExportResultsBean;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface DatabaseExportMapper {

    List<DataBaseExportResultsBean> getDatabaseExport(@Param("cs")String[] cs);

    List<DataBaseExportResultsBean> getDatabaseExportAll();

}
