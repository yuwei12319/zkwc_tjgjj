package com.zhhr.service.imp;

import com.zhhr.dao.DatabaseExportMapper;

import com.zhhr.vo.DataBaseExportResultsBean;
import com.zhhr.service.DatabaseExportService;

import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service("databaseExportService")
public class DatabaseExportServiceImpl implements DatabaseExportService {

    @Resource
    private DatabaseExportMapper databaseExportMapper;

    public List<DataBaseExportResultsBean> getDatabaseExport(String[] cs){

        List<DataBaseExportResultsBean> list = databaseExportMapper.getDatabaseExport(cs);

        return list;
    }
    public List<DataBaseExportResultsBean> getDatabaseExportAll(){

        List<DataBaseExportResultsBean> list = databaseExportMapper.getDatabaseExportAll();

        return list;
    }
}
