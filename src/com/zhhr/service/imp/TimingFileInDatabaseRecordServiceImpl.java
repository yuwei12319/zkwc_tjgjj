package com.zhhr.service.imp;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.ABasProinfoMapper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.TimingFileInDatabaseRecordMapper;
import com.zhhr.entity.ABasProinfo;
import com.zhhr.entity.TimingFileInDatabaseRecord;
import com.zhhr.service.ABasProinfoService;
import com.zhhr.service.TimingFileInDatabaseRecordService;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TimingStepContants;
import com.zhhr.util.UUIDUtil;
import org.apache.log4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.jdo.annotations.Transactional;
import java.text.SimpleDateFormat;
import java.util.*;

@Service("timingFileInDatabaseRecordService")
public class TimingFileInDatabaseRecordServiceImpl implements TimingFileInDatabaseRecordService {


    @Resource
    private TimingFileInDatabaseRecordMapper timingFileInDatabaseRecordMapper;
    @Resource
    private ParametersMapper parametersMapper;

    @Override
    public TimingFileInDatabaseRecord selectByPrimaryKey(String id) {
        TimingFileInDatabaseRecord timingFileInDatabaseRecord = timingFileInDatabaseRecordMapper.selectByPrimaryKey(id);
        return timingFileInDatabaseRecord;
    }

    /**
     * 新增记录
     *
     * @return
     */
    @Override
    public int addTimingFileInDatabaseRecord(String fixName) {
        String beforeDay = "-" + parametersMapper.getValueByCode("BEFORE_DAY");
        String newDate = DateUtil.format(dateAddOne(new Date(), Integer.parseInt(beforeDay)));
        TimingFileInDatabaseRecord timingFileInDatabaseRecord = timingFileInDatabaseRecordMapper.selectByExecuteDate(newDate+fixName);
        if (timingFileInDatabaseRecord == null) {
            timingFileInDatabaseRecord = new TimingFileInDatabaseRecord();
            timingFileInDatabaseRecord.setId(UUIDUtil.getUUID());
            timingFileInDatabaseRecord.setExecuteDate(newDate);
            timingFileInDatabaseRecord.setCreateDate(new Date());
            timingFileInDatabaseRecord.setModifyDate(new Date());
            timingFileInDatabaseRecord.setStep(TimingStepContants.TASK_STATUS_INI);
            timingFileInDatabaseRecord.setNumber(0);
            timingFileInDatabaseRecord.setExecuteStatus("0");
            timingFileInDatabaseRecord.setAttribute1(newDate+fixName);
            return timingFileInDatabaseRecordMapper.insert(timingFileInDatabaseRecord);
        }
        return 0;
    }

    @Override
    public List<TimingFileInDatabaseRecord> selectExecuteTask() {
        Integer number = Integer.parseInt(parametersMapper.getValueByCode("FILE_CHECK_COUNT"));
        List<TimingFileInDatabaseRecord> timingFileInDatabaseRecords = timingFileInDatabaseRecordMapper.selectExecuteTask(number);
        System.out.println(timingFileInDatabaseRecords);
        return timingFileInDatabaseRecords;
    }

    @Override
    public TimingFileInDatabaseRecord selectByExecuteDate(String executeDate) {
        return timingFileInDatabaseRecordMapper.selectByExecuteDate(executeDate);
    }

    @Override
    public List<TimingFileInDatabaseRecord> selectExecuteTask(Integer number) {
        return timingFileInDatabaseRecordMapper.selectExecuteTask(number);
    }

    @Override
    @Transactional
    public int updateByPrimaryKey(TimingFileInDatabaseRecord record) {
        return timingFileInDatabaseRecordMapper.updateByPrimaryKey(record);
    }


    public static Date dateAddOne(Date date, int amount) {
        Calendar calendar = new GregorianCalendar();
        calendar.setTime(date);
        calendar.add(calendar.DATE, amount);
        Date newTime = calendar.getTime();
        return newTime;

    }


    @Transactional
    public int updateTimingFileInDatabaseRecord(String recordId, String executeStatus, Integer number
            , Integer step, String desensitizationPreTaskId, String desensitizationPreStartTime, String desensitizationPreEndTime,
                                                String desensitizationPreStatus, String desensitizationPreInfo) {
        TimingFileInDatabaseRecord timingFileInDatabaseRecord = new TimingFileInDatabaseRecord();
        timingFileInDatabaseRecord.setId(recordId);
        timingFileInDatabaseRecord.setNumber(number);
        timingFileInDatabaseRecord.setDesensitizationPreTaskId(desensitizationPreTaskId);
        timingFileInDatabaseRecord.setDesensitizationPreStartTime(desensitizationPreStartTime);
        timingFileInDatabaseRecord.setDesensitizationPreEndTime(desensitizationPreEndTime);
        timingFileInDatabaseRecord.setDesensitizationPreInfo(desensitizationPreInfo);
        timingFileInDatabaseRecord.setDesensitizationPreStatus(desensitizationPreStatus);
        timingFileInDatabaseRecord.setModifyDate(new Date());
        timingFileInDatabaseRecord.setExecuteStatus(executeStatus);
        timingFileInDatabaseRecord.setStep(step);
        return updateByPrimaryKey(timingFileInDatabaseRecord);
    }

    @Transactional
    public int updateTimingFileInDatabaseRecordBydesensitizationTaskId(String recordId, String executeStatus, Integer number
            , Integer step, String desensitizationTaskId, String desensitizationStartTime, String desensitizationEndTime,
                                                String desensitizationStatus, String desensitizationInfo) {
        TimingFileInDatabaseRecord timingFileInDatabaseRecord = new TimingFileInDatabaseRecord();
        timingFileInDatabaseRecord.setId(recordId);
        timingFileInDatabaseRecord.setNumber(number);
        timingFileInDatabaseRecord.setDesensitizationTaskId(desensitizationTaskId);
        timingFileInDatabaseRecord.setDesensitizationStartTime(desensitizationStartTime);
        timingFileInDatabaseRecord.setDesensitizationEndTime(desensitizationEndTime);
        timingFileInDatabaseRecord.setDesensitizationInfo(desensitizationInfo);
        timingFileInDatabaseRecord.setDesensitizationStatus(desensitizationStatus);
        timingFileInDatabaseRecord.setModifyDate(new Date());
        timingFileInDatabaseRecord.setExecuteStatus(executeStatus);
        timingFileInDatabaseRecord.setStep(step);
        return updateByPrimaryKey(timingFileInDatabaseRecord);
    }

    @Override
    public int updateTimingFileInDatabaseRecordByinDatabasePre(String recordId, String executeStatus,
                                                               Integer number, Integer step, String inDatabasePreTaskId,
                                                               String inDatabasePreStartTime, String inDatabasePreEndTime,
                                                               String inDatabasePreStatus, String inDatabasePreInfo) {
        TimingFileInDatabaseRecord timingFileInDatabaseRecord = new TimingFileInDatabaseRecord();
        timingFileInDatabaseRecord.setId(recordId);
        timingFileInDatabaseRecord.setNumber(number);
        timingFileInDatabaseRecord.setInDatabasePreTaskId(inDatabasePreTaskId);
        timingFileInDatabaseRecord.setInDatabasePreStartTime(inDatabasePreStartTime);
        timingFileInDatabaseRecord.setInDatabasePreEndTime(inDatabasePreEndTime);
        timingFileInDatabaseRecord.setInDatabasePreInfo(inDatabasePreInfo);
        timingFileInDatabaseRecord.setInDatabasePreStatus(inDatabasePreStatus);
        timingFileInDatabaseRecord.setModifyDate(new Date());
        timingFileInDatabaseRecord.setExecuteStatus(executeStatus);
        timingFileInDatabaseRecord.setStep(step);
        return updateByPrimaryKey(timingFileInDatabaseRecord);
    }

    @Override
    public int updateTimingFileInDatabaseRecordByInDatabase(String recordId, String executeStatus, Integer number, Integer step, String inDatabaseTaskId, String inDatabaseStartTime, String inDatabaseEndTime, String inDatabaseStatus, String inDatabaseInfo) {
        TimingFileInDatabaseRecord timingFileInDatabaseRecord = new TimingFileInDatabaseRecord();
        timingFileInDatabaseRecord.setId(recordId);
        timingFileInDatabaseRecord.setNumber(number);
        timingFileInDatabaseRecord.setInDatabaseTaskId(inDatabaseTaskId);
        timingFileInDatabaseRecord.setInDatabaseStartTime(inDatabaseStartTime);
        timingFileInDatabaseRecord.setInDatabaseEndTime(inDatabaseEndTime);
        timingFileInDatabaseRecord.setInDatabaseInfo(inDatabaseInfo);
        timingFileInDatabaseRecord.setInDatabaseStatus(inDatabaseStatus);
        timingFileInDatabaseRecord.setModifyDate(new Date());
        timingFileInDatabaseRecord.setExecuteStatus(executeStatus);
        timingFileInDatabaseRecord.setStep(step);
        return updateByPrimaryKey(timingFileInDatabaseRecord);
    }


    @Override
    public void updateTimingFileInDatabaseRecordFileDownload(String id,String executeStatus,Integer number,Integer step,String fileDownloadStartTime,String fileDownloadEndTime,String fileDownloadTaskId,String fileDownloadStatus,String fileDownloadInfo) {
        TimingFileInDatabaseRecord record = timingFileInDatabaseRecordMapper.selectByPrimaryKey(id);
        if(number!=0) {
            number=  record.getNumber() + 1;
        }
        TimingFileInDatabaseRecord timingFileInDatabaseRecord=new TimingFileInDatabaseRecord();
        timingFileInDatabaseRecord.setId(record.getId());
        timingFileInDatabaseRecord.setNumber(number);
        timingFileInDatabaseRecord.setFileDownloadStartTime(fileDownloadStartTime);
        timingFileInDatabaseRecord.setFileDownloadEndTime(fileDownloadEndTime);
        timingFileInDatabaseRecord.setFileDownloadStatus(fileDownloadStatus);
        timingFileInDatabaseRecord.setFileDownloadInfo(fileDownloadInfo);
        timingFileInDatabaseRecord.setFileDownloadTaskId(fileDownloadTaskId);
        timingFileInDatabaseRecord.setModifyDate(new Date());
        timingFileInDatabaseRecord.setExecuteStatus(executeStatus);
        timingFileInDatabaseRecord.setStep(step);
        timingFileInDatabaseRecordMapper.updateByPrimaryKey(timingFileInDatabaseRecord);
    }

}
