package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;

public interface SourceTargetDefMapper {
	//模糊查DB源
	List<SourceTargetDef> getSourceDbPage(@Param("name")String name,@Param("userId")String userId);
	//模糊查FILE源
	List<SourceTargetDef> getSourceFilePage(@Param("name")String name,@Param("userId")String userId);
	
	//模糊查FILE源
	List<SourceTargetDef> getSourceSftpFilePage(@Param("name")String name,@Param("userId")String userId);
	
	//模糊文件目标
	List<SourceTargetDef> getTargetSftpFilePage(@Param("name")String name,@Param("userId")String userId);
	
	//模糊查HDFS源
	List<SourceTargetDef> getSourceHdfsPage(@Param("name")String name,@Param("userId")String userId);	
	//模糊DB目标
	List<SourceTargetDef> getTargetDbPage(@Param("name")String name,@Param("userId")String userId);
	//模糊文件目标
	List<SourceTargetDef> getTargetFilePage(@Param("name")String name,@Param("userId")String userId);
	//模糊查HDFS目标
	List<SourceTargetDef> getTargetHdfsPage(@Param("name")String name,@Param("userId")String userId);	
	//通过源和目标类型，介质类型得到 list
	List<SourceTargetDef> getSourceTargetDefList(@Param("businessType")String businessType,
			@Param("mediaType")String mediaType,@Param("userId")String userId,@Param("dataBase")String dataBase);	
	
	//通过源和目标类型，SFTP,FILE类型得到 list
	List<SourceTargetDef> getSftpFileSourceTargetDefList(@Param("businessType")String businessType,
			@Param("mediaType")String mediaType,@Param("userId")String userId,@Param("dataBase")String dataBase);	
	
	
	//通过IP、数据库名称、端口号和数据库用户检索源    民生模块使用得到list
	List<SourceTargetDef> selectByIpDatabasePortUser(@Param("ipAdress")String ipAdress,
			@Param("databaseName")String databaseName,@Param("portNumber")String portNumber,
			@Param("databaseUser")String databaseUser,@Param("userId")String userid);
	//通过IP、数据库名称、端口号和数据库用户检索源    民生模块使用得到list
	List<SourceTargetDef> selectByNameIpDatabasePortUser(
				@Param("name")String name,@Param("ipAdress")String ipAdress,
				@Param("databaseName")String databaseName,@Param("portNumber")String portNumber,
				@Param("databaseUser")String databaseUser,@Param("userId")String userid);
	/** 数据源同步：按 名称+IP+数据库类型 精确匹配本地数据源 */
	List<SourceTargetDef> selectForSync(@Param("name")String name, @Param("ipAddress")String ipAddress, @Param("dataBase")String dataBase);

	List<SourceTargetDef> selectTargetByName(@Param("name")String name);
	
	List<SourceTargetDef> selectTargetByNameAndUserId(@Param("name")String name,@Param("userId")String userid);
    int deleteByPrimaryKey(String []sourceTargetId);

    int insert(SourceTargetDef record);

    int insertSelective(SourceTargetDef record);

    SourceTargetDef selectByPrimaryKey(String sourceTargetId);

    int updateByPrimaryKeySelective(SourceTargetDef record);

    int updateByPrimaryKey(SourceTargetDef record);
    
    SourceTargetDef selectByName(@Param("name")String name,
    		@Param("businessType")String businessType,@Param("mediaType")String mediaType,@Param("sourceTargetId")String surceTargetId);  
   // 通过NAME、源和目标类型、介质类型检索源
    SourceTargetDef selectByNameBusinessMedia(@Param("name")String name,
    		@Param("mediaType")String mediaType,@Param("sourceTargetId")String surceTargetId);  
    
    // 通过NAME、源和目标类型、介质类型检索源
    SourceTargetDef selectByNameBusinessMedia1(@Param("name")String name,
    		@Param("mediaType")String mediaType,@Param("sourceTargetId")String surceTargetId);  
    
    //授权用户
    List<Users> selectWarrantUser(@Param("sourceTargetId")String sourceId);
    
    List<SourceTargetDef> getSourceTarget();
    //获取数据源(下拉菜单需要的map格式)
	List<Map<String, String>> getSourceList(String userId);
    //获取数据源(下拉菜单需要的map格式)
	List<Map<String, String>> getOldSourceList(String userId);	
	//加载数据源(下拉菜单,添加扫描任务)
	List<Map<String, String>> getAddScanSourceList(String userId);
	//ZXS ADD
	/**
	 * 根据用户id 查询源和目标的id和名称
	 */
	List<SourceTargetDef> querySourceAndTargetByUserId(String userId);
	//ZXS ADD END
	/**
	 * lgw
	 * 根据scanTaskId查询数据源与目标定义表中的数据
	 */
	SourceTargetDef getSourceTargetDefData(String scanTaskId);
	/**
	 * 根据源名称查询
	 * @author lgw
	 * @param source
	 * @return
	 * @SourceTargetDef
	 */
	SourceTargetDef selectSourceByName(String source);
	//临时
	String getSource1 (String sourceTargetId);
	
	//获取所有文件源
	List<SourceTargetDef> getFileSource(@Param("userId")String userId);
	
	String isFileOrDatabase(@Param("dataSourceId")String dataSourceId);
	
	/**
	 * 获取目标
	 * @param userId
	 * @return
	 */
	List<Map<String, String>> getTarget(@Param("businessType")String businessType,@Param("userId")String userId);
	
	/**
	 * 获取源目标
	 * @param user_id
	 * @param business_type
	 * @param NAME
	 * @param DATA_BASE
	 * @return
	 */
	  SourceTargetDef selectSourceTargetByName(@Param("user_id")String user_id,
	    		@Param("business_type")String business_type,@Param("NAME")String NAME,@Param("DATA_BASE")String DATA_BASE);  
	   
	//通过源和目标类型，介质类型得到 list
		List<SourceTargetDef> getSourceTargetDefFileList(@Param("businessType")String businessType,
				@Param("mediaType")String mediaType,@Param("userId")String userId,@Param("dataBase")String dataBase);	
	    
		
		//获取所有文件源
		List<SourceTargetDef> selectFileSourceDef();
		
		//获取所有数据库源
		List<SourceTargetDef> selectDBSourceDef();
		
		//获取所有大数据源
		List<SourceTargetDef> selectBigDBSourceDef();	
		
		
		//模糊查所有源
		List<SourceTargetDef> getSourcePage(@Param("name")String name,@Param("userId")String userId);
		
		
		int selectDBSourceDefCount(@Param("userId")String userId);
		
		int selectFileSourceDefCount(@Param("userId")String userId);
		
		int selectBigDBSourceDefCount(@Param("userId")String userId);
		
		
		/**
		 * yw
		 * 根据taskId查询数据源与目标定义表中的数据
		
		SourceTargetDef getSourceByTask(String scanTaskId);
		
		 */
		/*
		 * 通过系统三位简称查询源
		 */
	    SourceTargetDef selectBySystemIdAttribute2(String attribute2);
	    /*
		 * 通过系统三位简称查询源0916
		 */
	    SourceTargetDef selectBySystemIdName(String attribute2);
	    
	    
	    
	    SourceTargetDef selectBySystemIdAndPrimaryKey(@Param("systemId")String systemId,
	    		@Param("businessType")String businessType,@Param("mediaType")String mediaType,@Param("sourceTargetId")String surceTargetId);  
}