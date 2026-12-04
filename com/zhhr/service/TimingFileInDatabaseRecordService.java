package com.zhhr.service;


import com.zhhr.entity.ABasProinfo;
import com.zhhr.entity.TimingFileInDatabaseRecord;

import java.util.List;

public interface TimingFileInDatabaseRecordService {

    /**
     * 查询任务列表
     */
    TimingFileInDatabaseRecord selectByPrimaryKey(String id);

    /**
     * 新增
     *
     * @param
     * @return
     */
    int addTimingFileInDatabaseRecord(String fixName);

    List<TimingFileInDatabaseRecord> selectExecuteTask();


    TimingFileInDatabaseRecord selectByExecuteDate(String executeDate);

    List<TimingFileInDatabaseRecord> selectExecuteTask(Integer number);


    int updateByPrimaryKey(TimingFileInDatabaseRecord record);

    void updateTimingFileInDatabaseRecordFileDownload(String id, String executeStatus, Integer number, Integer step,
                                                      String fileDownloadStartTime, String fileDownloadEndTime,
                                                      String fileDownloadTaskId, String fileDownloadStatus, String fileDownloadInfo);

    int updateTimingFileInDatabaseRecord(String recordId, String executeStatus, Integer number
            , Integer step, String desensitizationPreTaskId, String desensitizationPreStartTime, String desensitizationPreEndTime,
                                         String desensitizationPreStatus, String desensitizationPreInfo);

    int updateTimingFileInDatabaseRecordBydesensitizationTaskId(String recordId, String executeStatus, Integer number
            , Integer step, String desensitizationTaskId, String desensitizationStartTime, String desensitizationEndTime,
                                                                String desensitizationStatus, String desensitizationInfo);

    int updateTimingFileInDatabaseRecordByinDatabasePre(String recordId, String executeStatus, Integer number
            , Integer step, String inDatabasePreTaskId, String inDatabasePreStartTime, String inDatabasePreEndTime,
                                                        String inDatabasePreStatus, String inDatabasePreInfo);

    int updateTimingFileInDatabaseRecordByInDatabase(String recordId, String executeStatus, Integer number
            , Integer step, String inDatabaseTaskId, String inDatabaseStartTime, String inDatabaseEndTime,
                                                        String inDatabaseStatus, String inDatabaseInfo);


}
