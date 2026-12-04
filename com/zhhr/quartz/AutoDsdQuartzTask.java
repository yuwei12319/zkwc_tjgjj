package com.zhhr.quartz;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Scanner;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Component;  

/**
 * 定时统计扫描信息任务
 * @author yuw
 *
 */
@Component("taskJob2")  
public class AutoDsdQuartzTask  {
	
	Logger logger=Logger.getLogger(AutoDsdQuartzTask.class);

	 public void job2() {  
		 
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
		 logger.info("自动脱敏！");
		 //Scanner sc = new Scanner(System.in);
		 Calendar c = Calendar.getInstance();
		 SimpleDateFormat sdf = new SimpleDateFormat("EEEE");
		 String week = sdf.format(c.getTime());
		//logger.info("自动脱敏！week=:"+week);
		
		SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
		String date = sdf1.format(new Date());
		
		//logger.info("自动脱敏！date="+date);
		
		SimpleDateFormat sdf2 = new SimpleDateFormat("hh:mm");
		String date2 = sdf2.format(new Date());
		
	//	logger.info("自动脱敏！date="+date2);
		
		
	    }  
	
	 
	 
}
