package com.zhhr.util;
/**
 * 任务状态常量类[步骤数,表任务,分页任务]
 * @author Administrator
 *
 */
public class TimingStepContants {

	
	/**
	 * 步骤数状态_初始化记录数据
	 */
	public static int  TASK_STATUS_INI = 0;
	
	/**
	 * 步骤数状态1	文件下载完成
	 */
	public static int  FILE_DOWNLOAD_STATUS_SUCCESS = 1;
	
	/**
	 * 步骤数状态2	数据脱敏预处理完成
	 */
	public static int  DESENSITIZATION_PRE_STATUS_SUCCESS = 2;
	/**
	 * 步骤数状态3	数据脱敏完成
	 */
	public static int  DESENSITIZATION_STATUS_SUCCESS = 3;
	/**
	 * 步骤数状态4	数据入库预处理完成
	 */
	public static int  IN_DATABASE_PRE_STATUS_SUCCESS = 4;
	
	/**
	 * 步骤数状态5	数据入库完成
	 */
	public static int  IN_DATABASE_STATUS_SUCCESS = 5;
	/**
	 * 步骤数状态6	特殊处理完毕
	 */
	public static int  SEPCIAL_STATUS_SUCCESS = 6;
}
