package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.vo.DbLink;
import com.zhhr.vo.ScanSourceSumVo;

public interface SourceTargetDefService {
	/**
	 * 分页DB查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getSourceDbPage(String name,String userId);
	
	
	/** 
	 * 分页File查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getSourceFilePage(String name,String userId);	
	

	/** 
	 * 分页File查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getSourceSftpFilePage(String name,String userId);	
	
	/**
	 * 分页Hdfs查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getSourceHdfsPage(String name,String userId);		
	/**
	 * 分页查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getTargetDbPage(String name,String userId);	
	/**
	 * 分页查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getTargetFilePage(String name,String userId);
	
	/**
	 * 分页查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getTargetSftpFilePage(String name,String userId);
	/**
	 * 分页查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getTargetHdfsPage(String name,String userId);		
	/**
	 * 删除
	 * @param sourceTargetId
	 * @return
	 */
    public int deleteByPrimaryKey(String sourceTargetId);

    public int insert(SourceTargetDef record);
    /**
     * 添加
     * @param record
     * @return
     */
    public int insertSelective(SourceTargetDef record);
    /**
     * 通过ID查询
     * @param sourceTargetId
     * @return
     */
    public SourceTargetDef selectByPrimaryKey(String sourceTargetId);
    /**
     * 通过NAME查询
     * @param sourceTargetId
     * @return
     */
    public SourceTargetDef selectByName(String name,String businessType,String mediaType,String sourceTargetId);    
    
    /**
     * 通过NAME、源和目标类型、介质类型查询
     * @param sourceTargetId
     * @return
     */
    public SourceTargetDef selectByNameBusinessMedia(String name,String mediaType,String sourceTargetId);    
    /**
     * 修改
     */
    public int updateByPrimaryKeySelective(SourceTargetDef record);

    //public int updateByPrimaryKey(HdSourceTargetDef record);	
    /**
     * 查询授权用户
     */
    public List<Users> selectWarrantUser(String sourceId);
    /**
     * 测试连接
     * @return
     */
    public DbLink linkDataPool(SourceTargetDef hdSouceTargetDef);
    /**
     * 测试连接文件
     * @return
     */
    public  DbLink linkFtpOrNas(SourceTargetDef hdSouceTargetDef);
    /**
     * 测试连接HDFS
     * @return
     */
    public DbLink linkHdfs(SourceTargetDef hdSouceTargetDef);    
    
    /**
     * 源目标
     * @return
     */
    public List<SourceTargetDef> getSourceTarget();
    
    /**
	 * @author lgw
	 * @param scanTaskId
	 * @return
	 * @List<SourceTargetDef>
	 */
	public SourceTargetDef getSourceTargetDefData(String scanTaskId);
	
    /**
     * 获取描述为OLD源
     * @param userId
     * @return
     */
	public List<Map<String, String>> getOldSourceList(String userId);
	
	/**
	 * 获取所有文件源
	 * @return
	 */
	public List<SourceTargetDef> getFileSource(String userId);


	/**
	 * 查看用户表空间
	 * @param sourceTargetId
	 * @return
	 */
	public List<Map<String, Object>> spaceView(String sourceTargetId);
	
	
	public ScanSourceSumVo  getScanSourceSumVo(String userId);
	
	/**
	 * 分页所有源查询
	 * @param name
	 * @return
	 */
	public List<SourceTargetDef> getSourcePage(String name,String userId);
	/**
	 *通过系统三位简称查询
	 * @param systemId
	 * @param businessType
	 * @param mediaType
	 * @param sourceTargetId
	 * @return
	 */
	 public SourceTargetDef selectBySystemId(String systemId,String businessType,String mediaType,String sourceTargetId);
	
	
/*	*//**
	 * 通过任务ID查询源信息	
	 *//*
	public SourceTargetDef getSourceByTaskId(String taskId);*/
	 public String autoAddFileTarget(AutoDsdSourceTask dsdSourceTask,AutoDsdTask AutoDsdTask
	    		,Users user,String targetName,String sourceTargetId);
	
}
