package com.zhhr.util;
/**
 * 任务状态常量类[主任务,表任务,分页任务]
 * @author Administrator
 *
 */
public class TaskStatusContants {

	
	/**
	 * 主任务状态_初始化
	 */
	public static int  TASK_STATUS_INI = 0;
	
	/**
	 * 主任务状态1	预处理中
	 */
	public static int  TASK_STATUS_PRE_RUNNING = 1;
	
	/**
	 * 主任务状态2	预处理完成
	 */
	public static int  TASK_STATUS_PRE_COMPLETE = 2;
	/**
	 * 主任务状态10	预处理失败
	 */
	public static int  TASK_STATUS_PRE_FAILURE = 10;
	
	/**
	 * 主任务状态5	失败
	 */
	public static int  TASK_STATUS_FAILURE = 5;
	/**
	 * 主任务状态6	暂停
	 */
	public static int  TASK_STATUS_PAUSE = 6;
	/**
	 * 主任务状态7	停止
	 */
	public static int  TASK_STATUS_STOP = 7;
	/**
	 * 主任务状态3	执行中
	 */
	public static int  TASK_STATUS_RUNNING = 3;
	/**
	 * 主任务状态4	成功
	 */
	public static int  TASK_STATUS_SUCCEED = 4;
	/**
	 * 主任务状态9	完成有失败
	 */
	public static int  TASK_STATUS_FINISH_FAILURE = 9;
	
	
	
	/**
	 * 表任务状态2	预处理完成
	 */
	public static int  TABLE_TASK_STATUS_PRE_COMPLETE = 2;
	/**
	 * 表任务状态3	执行中
	 */
	public static int  TABLE_TASK_STATUS_RUNNING = 3;
	/**
	 * 表任务状态4	成功
	 */
	public static int  TABLE_TASK_STATUS_SUCCEED = 4;
	/**
	 * 表任务状态5	失败
	 */
	public static int  TABLE_TASK_STATUS_FAILURE = 5;
	/**
	 * 表任务状态6	暂停
	 */
	public static int  TABLE_TASK_STATUS_PAUSE = 6;
	/**
	 * 表任务状态7	停止
	 */
	public static int  TABLE_TASK_STATUS_STOP = 7;
	
	/**
	 * 表任务状态8	等待
	 */
	public static int  TABLE_TASK_STATUS_WAIT = 8;
	
	/**
	 * 表任务状态11	创建临时表失败
	 */
	public static int  TABLE_TASK_STATUS_CREATE_TMP_FAILURE = 11;
	/**
	 * 表任务状态12	创建临时表成功
	 */
	public static int  TABLE_TASK_STATUS_CREATE_TMP_SUCCEED = 12;
	/**
	 * 表任务状态13	复制数据到临时表失败
	 */
	public static int  TABLE_TASK_STATUS_COPY_DATA_TO_TMP_FAILURE = 13;
	
	/**
	 * 表任务状态14	复制数据到临时表成功
	 */
	public static int  TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED = 14;
	/**
	 * 表任务状态15	清空源表失败
	 */
	
	public static int  TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE = 15;
	/**
	 * 表任务状态16	清空源表成功
	 */
	public static int  TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED = 16;
	
	/**
	 * 表任务状态17	脱敏失败
	 */
	public static int  TABLE_TASK_STATUS_MASK_FAILURE = 17;
	
	/**
	 * 表任务状态18完成有失败
	 */
	public static int TABLE_TASK_STATUS_FINISH_FAILURE = 18;
	
	
	/**
	 * 表任务状态33删除临时表失败
	 */
	public static int TABLE_TASK_STATUS_DROPTMP_FAILURE = 33;
	
	/**
	 * 分页任务状态0初始化
	 */
	
	public static int  TABLE_PAGING_TASK_STATUS_INI = 0;
	
	/**
	 * 分页任务状态1执行中
	 */
	
	public static int  TABLE_PAGING_TASK_STATUS_RUNNING = 1;
	
	/**
	 * 分页任务状态2成功
	 */
	
	public static int  TABLE_PAGING_TASK_STATUS_SUCCEED = 2;
	
	/**
	 * 分页任务状态3失败
	 */
	public static int  TABLE_PAGING_TASK_STATUS_FAILURE = 3;
	
	/**
	 *31EXPORT导出完成 
	 */
	public static int  TABLE_TASK_STATUS_EXPORT_SUCCEED = 31;
	
	/**
	 * 32EXPORT导出失败
	 */
	public static int  TABLE_TASK_STATUS_EXPORT_FAILURE = 32;
	
}
