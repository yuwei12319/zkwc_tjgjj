package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

public interface ParameterPluginMapper {

	List<Task> getSubTaskPageSort(@Param("taskName")String taskName,@Param("sourceOrTargetName")String sourceOrTargetName,
    		@Param("status")String status,@Param("enforceStartDate")String enforceStartDate,@Param("enforceEndDate")String enforceEndDate,
    		@Param("sOrt")String sOrt,@Param("taskType")String taskType,@Param("userId")String userId
    		,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);

	      List<TableTask> getTableByTaskId(@Param("taskId")String taskId);
          //update tasktable
		void updateTabletaskidByTaskid(@Param("listtableid")List<String> listtableid, @Param("taskid")String taskid,@Param("oldId")String oldId);
          //insert newtask
		int insertTask(Task task);
         //del元任务
		int deleteTaskById(@Param("oldId")String oldId);
         //获取任务table数
		int getTabledataByid(@Param("id")String id);
         //查父id
		boolean isParentTaskid(@Param("taskId")String taskId);
         //获父id
		String getParentId(@Param("taskId")String taskId);
         //是否执行中---3
		int isRunningBytaskid(@Param("taskId")String taskId);
         //获取所有子id
		List<String> getSubsetTaskid(@Param("taskId")String taskId);
          //获取所有table-taskid
		List<String> getTableTaskid(@Param("taskId")String taskId);

		int insertTask1(@Param("task")Task task);

		int updateTabletaskidByTaskid1(@Param("parentid")String parentid, @Param("tableTaskid")List<String> tableTaskid, @Param("userid")String userid,@Param("att")String att);
         //判断状态
		List<Integer> checkBytaskid(@Param("parentid")String parentid);

		List<TableTask> getClobTableIdListByTaskid(@Param("taskId")String taskId);

		int getTableidDatatypeBy(@Param("tableId")String tableId);
        //170915  order by store_size
		List<TableTask> getTableByTaskIds(@Param("taskId")String taskId);

}
