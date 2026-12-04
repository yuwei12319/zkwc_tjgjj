package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.SftpPackageFile;

public interface SftpPackageFileMapper {
    int deleteByPrimaryKey(String fileId);

    int insert(SftpPackageFile record);

    int insertSelective(SftpPackageFile record);

    SftpPackageFile selectByPrimaryKey(String fileId);
    
    List<SftpPackageFile> selectByscanTaskId(String scanTaskId);
    
    List<SftpPackageFile> selectBymaskingTaskId(String maskingTaskId);
    
    int updateByPrimaryKeySelective(SftpPackageFile record);

    int updateByPrimaryKey(SftpPackageFile record);
    
    int deleteByscanTaskId(String scanTaskId);
    
    int deleteBymaskingTaskId(String maskingTaskId);
    
    int deleteBySourceId(String sourceId);
    
    
    List<SftpPackageFile> selectBysftpPackageFile(SftpPackageFile sftpPackageFile);
}