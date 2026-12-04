package com.zhhr.service;


import com.zhhr.vo.DataBaseExportResultsBean;


import java.util.List;

public interface DatabaseExportService {

    public List<DataBaseExportResultsBean> getDatabaseExport(String[] cs);

    public List<DataBaseExportResultsBean> getDatabaseExportAll();

}
