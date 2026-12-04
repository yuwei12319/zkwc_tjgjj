package com.zhhr.service.imp;

import com.github.pagehelper.PageInfo;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.service.DatabaseShowService;
import com.zhhr.service.TaskService;
import com.zhhr.util.HttpUtils;
import com.zhhr.vo.FirstDatabaseShowBean;
import com.zhhr.vo.SecondDatabaseShowBean;
import com.zhhr.vo.TaskBean;
import org.apache.log4j.Logger;
import org.codehaus.jackson.map.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Future;

@Service("databaseShowService")
public class DatabaseShowServiceImpl implements DatabaseShowService {
    private static final Logger logger = Logger.getLogger(DatabaseShowServiceImpl.class);
    @Resource
    private DatabaseShowMapper databaseShowMapper;

    @Resource
    private TPushSystemlistTmpMapper tPushSystemlistTmpMapper;

    @Resource
    private TPushVersionlistTmpMapper tPushVersionlistTmpMapper;

    @Resource
    private TPushDatabaselistTmpMapper tPushDatabaselistTmpMapper;

    @Resource
    private TPushTableviewlistTmpMapper tPushTableviewlistTmpMapper;

    @Resource
    private TPushColumnlistTmpMapper tPushColumnlistTmpMapper;
    @Resource
    private DictionaryMapper dictionaryMapper;

    public PageInfo<FirstDatabaseShowBean> getFirstDatabasePage(String versionNum,String versionDesc,String versionTime,String createTime,String systemName,String systemCode,String systemParentName,String systemParentCode,String department,String systemGroupName,String systemOfficeName,String onSortColumn,String onOrderColumn) {
        List<FirstDatabaseShowBean> firstDatabaseList = databaseShowMapper.getFirstDatabasePage(versionNum,versionDesc,versionTime,createTime,systemName,systemCode,systemParentName,systemParentCode,department,systemGroupName,systemOfficeName,onSortColumn,onOrderColumn);
        PageInfo<FirstDatabaseShowBean> firstDatabaseShowpi = new PageInfo<FirstDatabaseShowBean>(firstDatabaseList);
        firstDatabaseShowpi.getTotal();

        return firstDatabaseShowpi;
    }

    public PageInfo<SecondDatabaseShowBean> getSecondDatabasePage( String databaseCode, String databaseName, String systemCode, String tableviewName, String tableviewCode, String tableviewdataMean, String tableviewAnnotation, String tableDesc, String systemId, String onSortColumn, String onOrderColumn) {
        List<SecondDatabaseShowBean> secondDatabaseList = databaseShowMapper.getSecondDatabasePage(databaseCode,databaseName,systemCode,tableviewName,tableviewCode,tableviewdataMean,tableviewAnnotation,tableDesc,systemId,onSortColumn,onOrderColumn);
        PageInfo<SecondDatabaseShowBean> secondDatabaseShowpi = new PageInfo<SecondDatabaseShowBean>(secondDatabaseList);
        secondDatabaseShowpi.getTotal();

        return secondDatabaseShowpi;
    }

    public PageInfo<ThirdDatabaseShow> getThirdDatabasePage(String columnName,String columnCode,String datamean,String dataType,String tableViewCode,String desenType,String tableviewId,String versionId,String onSortColumn,String onOrderColumn, String createTime) {
        List<ThirdDatabaseShow> thirdDatabaseList = databaseShowMapper.getThirdDatabasePage(columnName,columnCode,datamean,dataType,tableViewCode,desenType,tableviewId,versionId,onSortColumn,onOrderColumn,createTime);
        PageInfo<ThirdDatabaseShow> thirdDatabaseShowpi = new PageInfo<ThirdDatabaseShow>(thirdDatabaseList);
        thirdDatabaseShowpi.getTotal();

        return thirdDatabaseShowpi;
    }

    @Transactional
    public String getBySystemId(String systemId) {
        List<TPushSystemlistTmp> tPushSystemlistTmpList = tPushSystemlistTmpMapper.selectBySystemId(systemId);
        // 系统
        TPushSystemlistTmp tPushSystemlistTmp = new TPushSystemlistTmp();
        if (Objects.nonNull(tPushSystemlistTmpList)) {
            tPushSystemlistTmp = tPushSystemlistTmpList.get(0);
        }
        String systemCode = tPushSystemlistTmp.getSystemCode();
        List<TPushVersionlistTmp> tPushVersionlistTmpList = tPushVersionlistTmpMapper.selectByVersionId(tPushSystemlistTmp.getVersionId());
        // 版本
        TPushVersionlistTmp tPushVersionlistTmp = new TPushVersionlistTmp();
        if (Objects.nonNull(tPushVersionlistTmpList)) {
            tPushVersionlistTmp = tPushVersionlistTmpList.get(0);
        }
        //数据库
        List<TPushDatabaselistTmp> tPushDatabaselistTmpList = tPushDatabaselistTmpMapper.selectBySystemId(systemId);
        // 表
        List<TPushTableviewlistTmp> tPushTableviewlistTmpList = new ArrayList<>();
        if (Objects.nonNull(tPushDatabaselistTmpList)) {
            for (TPushDatabaselistTmp tPushDatabaselistTmp: tPushDatabaselistTmpList) {
                tPushTableviewlistTmpList.addAll(tPushTableviewlistTmpMapper.selectByDataBaseId(tPushDatabaselistTmp.getDatabaseId()));

            }
        }
        // 字段
        List<TPushColumnlistTmp> tPushColumnlistTmptList = new ArrayList<>();
        if (Objects.nonNull(tPushTableviewlistTmpList)) {
            for (TPushTableviewlistTmp tPushTableviewlistTmp: tPushTableviewlistTmpList) {
                tPushColumnlistTmptList.addAll(tPushColumnlistTmpMapper.selectByTableViewId(tPushTableviewlistTmp.getTableViewId()));
            }
        }
        BJPostingDataInfo bJPostingDataInfo = new BJPostingDataInfo();

        bJPostingDataInfo.setSystemList(tPushSystemlistTmpList);
        bJPostingDataInfo.setVersionList(tPushVersionlistTmpList);
        bJPostingDataInfo.setDatabaseList(tPushDatabaselistTmpList);
        bJPostingDataInfo.setTableViewList(tPushTableviewlistTmpList);
        bJPostingDataInfo.setColumnList(tPushColumnlistTmptList);
        ObjectMapper mapper = new ObjectMapper();
        String requestJson = null;
        String jsonStr = "";
        try {
            requestJson = mapper.writeValueAsString(bJPostingDataInfo);
            // 同步
            List<Dictionary> dictionaryList = dictionaryMapper.getdictByParentValue("orgCode");
            for (Dictionary dictionary: dictionaryList) {
                String code = dictionary.getCode().substring(0, dictionary.getCode().length()-2) + "_";
                if (systemCode.contains(code)) {
                    //向分行发送json
                    List<Dictionary> branchAddress = dictionaryMapper.getdictByParentValue("branchAddress");
                    for (Dictionary dict : branchAddress) {
                        if (dict.getName().equalsIgnoreCase(dictionary.getName())) {
                            String url = "http://" + dict.getCode()+"/hdm/metedata/postDataBranch.do";
                            jsonStr = HttpUtils.sendPost2(url, requestJson);
                            logger.info("分行数据推送【响应】参数======>：" + jsonStr);
                        }
                    }

                }
            }
           /* String url = "http://localhost:8080/hdm/metedata/postDataBranch.do";
            jsonStr = HttpUtils.sendPost2(url, requestJson);
            logger.info("分行数据推送【响应】参数======>：" + jsonStr);*/
        } catch (IOException e) {
            jsonStr = "同步失败";
            e.printStackTrace();
        }

        return jsonStr;
    }
}
