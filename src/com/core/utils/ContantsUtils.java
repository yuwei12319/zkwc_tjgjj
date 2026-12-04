package com.core.utils;

public class ContantsUtils {

	public static int QUEUE_SIZE = 50;//排队大小
	
	public static String MASKING_TASK_START = "START"; // 启动
	public static String MASKING_TASK_PAUSE = "PAUSE"; // 暂停
	public static String MASKING_TASK_STOP = "STOP"; // 停止
	public static String MASKING_TASK_RESTART = "RESTART"; // 重新开始
	public static String MASKING_TASK_SET_POOLSIZE = "TASK_SET_POOLSIZE"; // 设置pool大小

	// 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；
	public static String MASKING_TYPE_DB_TO_DB = "DB_TO_DB";
	public static String MASKING_TYPE_DB_TO_FILE = "DB_TO_FILE";
	public static String MASKING_TYPE_FILE_TO_DB = "FILE_TO_DB";
	public static String MASKING_FILE_IMPORT_DB = "FILE_IMPORT_DB";
	public static String MASKING_TYPE_FILE_TO_FILE = "FILE_TO_FILE";
	public static String MASKING_TYPE_LOCALDB = "LOCALDB";
	public static String MASKING_TYPE_HDFS_TO_HDFS = "HDFS_TO_HDFS";
	public static String MASKING_TYPE_STRU_MIG = "DB_STRUCTRUE_MIGRATE";
	//业务类型变量
	public static String BUSINESS_MOVE ="MOVE";
	public static String BUSINESS_MASKING ="MASKING";
	public static boolean isDb2Client=false;//DB2客户端
	//脱敏方式
	/**
	 * 分页
	 */
	public static String MASK_WAY_PAGING = "1"; //分页
	/**
	 * 分区
	 */
	public static String MASK_WAY_PARTITION = "2"; //分区
	/**
	 * 分块
	 */
	public static String MASK_WAY_BLOCK= "3"; // 分块
	/**
	 * 分块_落地
	 */
	public static String MASK_WAY_BLOCK_LAND = "5"; // 分块落地
	
	/**
	 * shell工具
	 */
	public static String MASK_WAY_SHELL_TOOL = "4"; // shell工具
	/**
	 * 落文件到hdfs
	 */
	public static String MASK_WAY_LAND_HDFS = "6"; //落文件到hdfs
	
	/**
	 * DB2分区库专用脱敏方式
	 */
	public static String MASK_WAY_DB2DPF = "7";
	
	/**
	 * DB2专用update脱敏方式
	 */
	public static String MASK_WAY_DB2UPDATE = "8";
	
	/**
	 * Hload方式脱敏
	 */
	public static String MASK_WAY_HLOAD = "10";
	
	/**
	 * DBload方式脱敏
	 */
	public static String MASK_WAY_DBLOAD = "11";
	
	/**
	 * ORACLEupdate脱敏方式
	 */
	public static String MASK_WAY_ORACLEUPDATE = "5";
	
	/**
	 * DB2专用分块落地文件后Load
	 */
	public static String MASK_WAY_LAND_LOAD = "9";
	
	/**
	 * pg专用copy方式脱敏
	 */
	public static String MASK_WAY_PGCOPY = "2";
	/**
	 * 数据库类型oracle
	 */
	public static String ORACLE = "ORACLE";
	/**
	 * 数据库类型db2
	 */
	public static String DB2 = "DB2";
	
	/**
	 * 数据库类型GREENPLUM
	 */
	public static String GREENPLUM = "GREENPLUM";
	
	/**
	 * 数据库类型AS400
	 */
	public static String AS400 = "AS400";
	/**
	 * 数据库类型SYBASE
	 */
	public static String SYBASE = "SYBASE";
	/**
	 * 数据库类型SQLSERVER
	 */
	public static String SQLSERVER = "SQLSERVER";
	/**
	 * 数据库类型INFORMIX
	 */
	public static String INFORMIX = "INFORMIX";
	/**
	 * 数据库类型MYSQL
	 */
	public static String MYSQL = "MYSQL";
	/**
	 * 数据库类型POSTGRESQL
	 */
	public static String POSTGRESQL = "POSTGRESQL";
	/**
	 * 数据库类型BM
	 */
	public static String BM = "BM";
	
	/**
	 * 获取用户信息
	 */
	public static String GET_DATA_USER = "GET_DATA_USER";
	/**
	 * 获取表信息通过表用户
	 */
	public static String GET_TABLE_BY_USER = "GET_TABLE_BY_USER";
	/**
	 * 获取数据通过表名
	 */
	public static String GET_DATA_BY_TAB = "GET_DATA_BY_TAB";
	/**
	 * 获取所有表用户
	 */
	public static String GET_ALL_OWNER = "GET_ALL_OWNER";
	/**
	 * 获取列信息通过表名
	 */
	public static String GET_COLS_BY_TAB = "GET_COLS_BY_TAB";
	/**
	 * 获取数据库字符集
	 */
	public static String GET_DATA_CHARSET = "GET_DATA_CHARSET";
	/**
	 * 获取表用户
	 */
	public static String GET_OWNER = "GET_OWNER";
	/**
	 * 获取当前用户所有表
	 */
	public static String GET_TABLE = "GET_TABLE";
	/**
	 * 获取表空间大小
	 */
	public static String GET_TABLESPACE_SIZE = "GET_TABLESPACE_SIZE";
	
	/**
	 *获取列信息
	 */
	public static String GET_TABLE_STRUCTURE = "GET_TABLE_STRUCTURE";
	/**
	 * 获取信息通过表用户
	 */
	public static String GET_TABS_BY_OWNER = "GET_TABS_BY_OWNER";
	/**
	 * 获取用户数量
	 */
	public static String GET_USER_COUNT = "GET_USER_COUNT";
	
	/**
	 * 表类型:有主表MAIN
	 */
	public static String YUNNAN_MOBILE_TABLETYPE_MAIN ="MAIN";
	/**
	 * 表类型:无主表SUB,普通表COMMON
	 */
	public static String YUNNAN_MOBILE_TABLETYPE_SUB="SUB";
	/**
	 * 表类型:普通表COMMON
	 */
	public static String YUNNAN_MOBILE_TABLETYPE_COMMON="COMMON";
	
	/**
	 * 脱敏服务器IP地址临时状态
	 */
	public static String SERVERIP_TEMPORARY_STATE="未分配";
	
	/**
	 * KINGBASEupdate脱敏方式
	 */
	public static String MASK_WAY_KINGBASE_UPDATE = "5";
	
	/**
	 * 用户主任务默认列名称s	 "id",
	 * 任务名称taskName,脱敏源sourceName,目标targetName,开始时间startDate,结束时间endDate,执行时长timeDiffent,任务状态status,
	 * 类型taskType,操作id2,错误信息taskerrorinfo
	 */
	public static String[] userTaskCols = {"ck","taskName","sourceName","targetName","startDate","endDate"
		,"taskerrorinfo","status","taskType","id2","timeDiffent"};
	
	/**
	 * 用户表任务默认列名称s
	 * 表名称,表所有者tableOwner,目标表所有者,优先级seqLevel,源行数sourceCount,目标行数targetCount,分区表partitionTable,分析日期lastAnalyzed,存储大小storeSize,
	 * 业务类型bussineType,脱敏方式maskWay,分页数splitNumber,线程数threadCount,提交数splitNumber,是否重建目标表rebuildTarget,是否清空目标表subcategory,
	 * 开始时间startDate,结束时间endDate,执行时长 timeDiffent,任务状态status,禁用状态 disableStatus,操作s1,错误信息errorinfo
	 */
	public static String[] userTableCols = {"ck","tableOwner","tableName","targetTableOwner","seqLevel","sourceCount","targetCount",
		"partitionTable","lastAnalyzed","storeSize","bussineType","maskWay","splitNumber","submitNumber","splitNumber",
			"threadCount","rebuildTarget","subcategory","startDate","endDate","timeDiffent","status","disableStatus","s1","errorinfo"};

}
