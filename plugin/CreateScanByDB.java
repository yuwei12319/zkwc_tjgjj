/**
 * 
 */
package plugin;

import java.io.File;
import java.sql.Connection;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.log4j.Logger;

import plugin.bean.ConfigMigrationBean;

import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.dao.ZxDbRuleMapper;
import com.zhhr.dao.ZxDbSrcMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.ZxBaseInfo;
import com.zhhr.entity.ZxDbRule;
import com.zhhr.entity.ZxDbSrc;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

/**
 * 中信银行数据库生成扫描配置
 * @author lgw
 * @date 2017-4-10 上午09:57:13
 */
public class CreateScanByDB {
	
	Logger logger= Logger.getLogger(ConfigMigrationBean.class);
	
	private String taskId;
	private String userId;
	private String templateName = "开放平台模板";
	
	public CreateScanByDB(String taskId, String userId) {
		this.taskId = taskId;
		this.userId = userId;
	}
	
	public void createScanConfig() throws Exception{
		String templateId = "";
		Connection conn = null;
		try {
			Map<ZxDbSrc,List<ZxDbRule>> zxDbMap = new HashMap<ZxDbSrc,List<ZxDbRule>>();
			//通过模板名获取模板ID
			ScanTemplateMapper scanTemplateMapper = (ScanTemplateMapper) SpringUtil.getBean("scanTemplateMapper");
			List<ScanTemplate> list2 = scanTemplateMapper.queryByTemplateName(templateName);
			if(list2 != null && list2.size()>0){
				ScanTemplate scanTemplate = list2.get(0);
				templateId = scanTemplate.getTemplateId();
			}
			
			ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
			ZxDbSrcMapper zxDbSrcMapper = (ZxDbSrcMapper) SpringUtil.getBean("zxDbSrcMapper");
			//ZxDbRuleMapper zxDbRuleMapper = (ZxDbRuleMapper) SpringUtil.getBean("zxDbRuleMapper");
			ScanTaskMapper scanTaskMapper = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			
			ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(taskId);
			List<ZxDbSrc> zxDBScrList = zxDbSrcMapper.selectByTaskId(taskId);
			ConnectionBroker connectionBroker =new ConnectionBroker();
			if(zxDBScrList != null && zxDBScrList.size()>0){
				for (ZxDbSrc zxDbSrc : zxDBScrList) {
					String sourceId = zxDbSrc.getSourceId();
					try {
						conn = connectionBroker.makeConnection(sourceId, "");
					} catch (Exception e) {
						logger.error("数据库连接失败!");
					}
//					List<ZxDbRule> zxDbRuleList = zxDbRuleMapper.selectZxDbRuleBySrcId(zxDbSrc.getSrcId()); 
//					if(zxDbRuleList != null && zxDbRuleList.size()>0){
//						zxDbMap.put(zxDbSrc, zxDbRuleList);
//					}
				}
			}
			//Set<ZxDbSrc> keySet = zxDbMap.keySet();
			String tabowner="";
			for(ZxDbSrc zxDbSrc:zxDBScrList){
				
//				List<ZxDbRule> list = zxDbMap.get(zxDbSrc);
//				for (ZxDbRule zxDbRule : list) {
//					if(!(tabowner.contains(zxDbRule.getSchema().trim()))){
//						tabowner += zxDbRule.getSchema().trim()+",";
//					}
//				}
				
				tabowner = zxDbSrc.getSchms();
				if("".equals(tabowner) || tabowner == null){
					Helper helper  = new Helper();
					List<String> list = helper.getOwners(zxDbSrc.getSourceId());
					for (int i=0;i<list.size();i++) {
						if(i==list.size()-1){
							tabowner += list.get(i).trim();
							break;
						}
						tabowner += list.get(i).trim()+",";
					}
				}
				ScanTask scanTask = new ScanTask();
				scanTask.setScanTaskId(UUIDUtil.getUUID());
				SimpleDateFormat sdf= new SimpleDateFormat("yyyyMMddHHmm");
				scanTask.setScanTaskName(zxDbSrc.getTaskName()+"__"+sdf.format(new Date()));
				scanTask.setSourceTargetId(zxDbSrc.getSourceId());
				scanTask.setTemplateId(templateId);
				scanTask.setConfigWay(1);
				scanTask.setScanWay(1);
				scanTask.setScanType(1);
				scanTask.setScanNameWf(1);
				scanTask.setCreationDate(new Date());
				scanTask.setLastUpdateDate(new Date());
				scanTask.setCreatedBy(userId);
				scanTask.setStatus(3);
				scanTask.setExecuteCount(1);
				scanTask.setScanNumber(30);
				scanTask.setScanRate(-1);
				scanTask.setScanCount(1000);
				scanTask.setBusinessType(1);
				scanTask.setThreadCount(10);
				scanTask.setTabowners(tabowner);
				scanTask.setAttribute1(taskId);
				scanTask.setScanNo(connectionBroker.getSequence("HD_SCAN_TASK", 0)+"");
				scanTaskMapper.insert(scanTask);
			}
		} catch (Exception e) {
			throw new Exception(e);
		}finally{
			if(conn != null)
			  conn.close();
		}
	}
}
