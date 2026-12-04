package com.zhhr.quartz;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Component;  

import com.zhhr.dao.SensitiveColRateSummaryMapper;
import com.zhhr.service.ABasProinfoService;
import com.zhhr.util.SpringUtil;

/**
 * 定时统计扫描信息任务
 * @author yuw
 *
 */
@Component("taskVPJob")  
public class VPQuartzTask  {
	
	Logger logger=Logger.getLogger(VPQuartzTask.class);

	
	ABasProinfoService ABasProinfoService = (ABasProinfoService) SpringUtil.getBean("ABasProinfoService");
	 
	 
	 public void taskVPJob() {  
		 
		 /**
		  * select id,dsd_code,executeUserid from  hd_auto_task_dsd 

select count(1) 	from hd_auto_sub_task_dsd

desc hd_auto_sub_task_dsd 

select * from hd_auto_task_dsd where id='2e6f5036523f4dc38d64a51323020ddd'

select id,dsd_code,creation_date from hd_auto_task_dsd order by creation_date desc 

select * from hd_auto_sub_task_dsd where hd_auto_task_dsd_id='2e6f5036523f4dc38d64a51323020ddd'

select * from hd_task  where id in ('99bdc325d4df48319f6d337a961e5255','6578df124f244340bc5ce3955812029b')

delete from hd_task where id ='99bdc325d4df48319f6d337a961e5255'

select t.id t_id,t.status t_status,std.executeUserId from 
(select * from hd_auto_sub_task_dsd where hd_auto_task_dsd_id='2e6f5036523f4dc38d64a51323020ddd')
 std left join hd_task t on std.task_id=t.id
  and std.hd_auto_task_dsd_id='2e6f5036523f4dc38d64a51323020ddd'

		  * 
		  */
		logger.info("VP同步！"); 
		ABasProinfoService.batchUpdateABasProinfo();
		
	    }  
	
	 
	 
}
