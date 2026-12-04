package com.zhhr.controller_cli;

import java.net.URL;
import java.util.Map;

import org.apache.log4j.Logger;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import com.zhhr.controller.BaseController;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.Users;
import com.zhhr.service.ScanService;

public class ShellStartScanController extends BaseController{
	
	private static Logger logger = Logger.getLogger(ShellStartScanController.class);  

	private static final long serialVersionUID = 1L;

	

	  

	  

	 /**
	 * shell 启动扫描
	 * @param scanTaskId
	 * @param operate
	 */
	@SuppressWarnings("unchecked")
	public void startScan(String scanTaskName,String operate,String realPath){
		  //TODO 扫描开始
		  logger.info("扫描开始！！");
		  /*
		   * 任务：：：
		   * SOURCE_TARGET_ID     varchar(64) not null comment '数据源ID',
		   TEMPLATE_ID          varchar(64) not null comment '模版ID',
		   CONFIG_WAY           int not null comment '配置方式：1自动扫描；2手动配置',
		   SCAN_WAY             int not null default 1 comment '扫描方式1:全量；2:增量。',
		   SCAN_TYPE            int not null comment '扫描类型：1:数据库；2:文件',
		    START_DATE           datetime comment '开始时间',
   			END_DATE             datetime comment '结束时间',
   		SUM_TOTAL            int comment '总的数量【表数量或文件数量】',
   		COMPLETE_TOTAL       int comment '完成的数量【表数量或文件数量】',
   		TABOWNERS            varchar(1024) comment '通过，分割',
   		SCAN_COUNT           int comment '扫描数',
   		SCAN_NUMBER          int comment '扫描匹配数--数据库数量大于扫描数的情况下使用。',
   		SCAN_NO              varchar(64) comment '扫描编号',
   		SCAN_RATE            int comment '扫描匹配率--只有在数据库数量小于扫描数的情况下使用。',
		   */
		ApplicationContext context = new ClassPathXmlApplicationContext(new String[]{"spring-mybatis.xml"});
		ShellUsersController usersController = new ShellUsersController();		
		Users user = usersController.login();
		  
		if(null == user){
			System.out.println("登陆失败请重新登陆!");
			return;
		}
		
		ScanService scanService = (ScanService) context.getBean("scanService");	
		
		ScanTask scanTask = scanService.getScanTaskByScanTaskName(scanTaskName);
		
		  Map  retMap = scanService.goScan(operate, user, scanTask.getScanTaskId(),realPath);
		  
		  String retCode = (String)retMap.get("retCode");
		  String retMessage = (String)retMap.get("retMessage");
		  
		  if(retCode.equals("0000")){
			  logger.info("扫描任务启动成功！！！"+("retCode="+retCode+"retMessage="+retMessage));
		  }else{
			  logger.info("扫描任务启动失败！！！"+("retCode="+retCode+"retMessage="+retMessage));
			  return;
		  }

		  
		 System.out.println("任务已启动");
		
	  }
	  




	  
	  public static void main(String[] args){
		  
			if (null==args || args.length != 1 || "".equalsIgnoreCase(args[0])) {
				System.out.println("参数格式不正确，正确格式: sh masker.sh startScan 扫描名称");
				return;
			}
			URL realUrl = ShellStartScanController.class.getResource("");
			String realPath = realUrl.getPath();

		  
		  ShellStartScanController ss = new ShellStartScanController();
		  //String scanTaskId = "4c29f1bbacff4e44bb107c02d6093708";
		  //String scanTaskName="gp_test";
		  String scanTaskName=args[0].toString();
		  String operate = "";
		  
		  ss.startScan(scanTaskName, operate,realPath);
		  
	  }

	  
	  
}
