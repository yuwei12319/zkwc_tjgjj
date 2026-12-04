/**
 * 
 */
package plugin;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;



import plugin.util.Constant;

import com.core.utils.ConnectionBroker;
import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.dao.ZxFileMapper;
import com.zhhr.dao.ZxRuleMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.ZxBaseInfo;
import com.zhhr.entity.ZxFile;
import com.zhhr.entity.ZxRule;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

/**
 * 中信银行文件生成手工配置
 * @author lgw
 * @date 2017-4-10 上午09:49:47
 */
public class CreateManualByFile {

	private String userId; //创建者
	private String taskId ; //任务ID
	private String templateName = "文件模板";
	
	public CreateManualByFile(String taskId,String userId) {
		this.taskId = taskId;
		this.userId = userId;
	}
	
	public void CreateManualConfig() throws Exception{
		
		String templateId = "";
		File file = null;
	    Map<ZxFile,List<ZxRule>> zxRuleMap = new HashMap<ZxFile,List<ZxRule>>();
		//通过模板名获取模板ID
		ScanTemplateMapper scanTemplateMapper = (ScanTemplateMapper) SpringUtil.getBean("scanTemplateMapper");
		List<ScanTemplate> list2 = scanTemplateMapper.queryByTemplateName(templateName);
		if(list2 != null && list2.size()>0){
			ScanTemplate scanTemplate = list2.get(0);
			templateId = scanTemplate.getTemplateId();
		}
		
		ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
		ZxFileMapper zxFileMapper = (ZxFileMapper) SpringUtil.getBean("zxFileMapper");
		ZxRuleMapper zxRuleMapper = (ZxRuleMapper) SpringUtil.getBean("zxRuleMapper");
		ElementSearchDetailsMapper elementSearchDetailsMapper  = (ElementSearchDetailsMapper) SpringUtil.getBean("elementSearchDetailsMapper");
		SecurityRulesMapper securityRulesMapper = (SecurityRulesMapper) SpringUtil.getBean("securityRulesMapper");
		ScanTaskMapper scanTaskMapper = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
		ScanResultsMapper scanResultsMapper = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		
		ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(taskId);
		List<ZxFile> zxFileList = zxFileMapper.selectByTaskId(taskId);
		
		if(zxFileList != null && zxFileList.size()>0){
			for (ZxFile zxFile : zxFileList) {
				String fileUrl = zxFile.getFileUrl();
				file = new File(fileUrl);
				if (!file.exists()){
					throw new Exception("连接文件路径异常!");
				}
				List<ZxRule> zxRuleList = zxRuleMapper.selectZxRuleByFileId(zxFile.getFileId());
				zxRuleMap.put(zxFile, zxRuleList);
			}
		}
		
		ConnectionBroker connectionBroker =new ConnectionBroker();
		String scanTaskId = UUIDUtil.getUUID(); //扫描任务ID
		//获取每个文件源下的数据
		Set<ZxFile> keySet = zxRuleMap.keySet();
		ScanTask scanTask = new ScanTask();
		String sourceId = "";
		String  tabowner ="";
		List<ScanResults> listResults = new ArrayList<ScanResults>();
		for (ZxFile zxFile : keySet) {
			sourceId = zxFile.getSourceId();
			if(sourceId != null && !"".equals(sourceId)){
				break;
			}
		}
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceId);
		tabowner = sourceTargetDef.getFilePath().trim();
		scanTask.setScanTaskId(scanTaskId);
		SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmm");
		scanTask.setScanTaskName(tabowner.replace("/", "__")+"__"+sdf.format(new Date()));
		scanTask.setSourceTargetId(sourceId);
		scanTask.setTemplateId(templateId);
		scanTask.setConfigWay(2);
		scanTask.setScanWay(1);
		scanTask.setCreationDate(new Date());
		scanTask.setCreatedBy(userId);
		scanTask.setStatus(0);
		scanTask.setScanNo(connectionBroker.getSequence("HD_SCAN_TASK", 0)+"");
		scanTask.setTabowners(tabowner);
		
		for (ZxFile zxFile : keySet) {
			List<ZxRule> list = zxRuleMap.get(zxFile);
			for (ZxRule zxRule : list) {
				ScanResults scanResults = new ScanResults();
				scanResults.setScanResultsId(UUIDUtil.getUUID()); //扫描ID
				scanResults.setTableOwner(tabowner); //文件路径
				scanResults.setTableName(zxFile.getFileName().trim()); //表名
				scanResults.setColumnName(zxRule.getDataName().trim()); //列名
				scanResults.setScanDate(new Date()); //扫描日期
				scanResults.setCreatedBy(userId); //创建者
				scanResults.setCreationDate(new Date()); //创建日期
				scanResults.setScanWay(1+""); //扫描方式
				scanResults.setStatus(3); // 状态
				scanResults.setScanTaskId(scanTaskId); //扫描任务ID
				int index = Constant.getZxIndex(zxRule.getDataRule());
				scanResults.setElementName(Constant.getElementName(index)); //敏感信息名称
				String elementId = elementSearchDetailsMapper.getElementIdByName(Constant.getElementName(index));
				scanResults.setElementId(elementId); //敏感信息ID
				scanResults.setMatchingType(1);
				String securityRuleId = securityRulesMapper.querySecurityRulesIdByClassName(Constant.getZxSfName(index)+".class");
				scanResults.setSelectedAlgorithm(securityRuleId);
				scanResults.setAttribute1(zxRule.getRuleId()+","+zxRule.getTaskId()+","+zxRule.getFileId());
				listResults.add(scanResults);
				scanResults = null;
			}
		}
			
			try {
				scanTaskMapper.insertSelective(scanTask);
				int num =scanResultsMapper.batchAddScanResults(listResults);
				if(num>0){
					ScanTask updateScanTask = new ScanTask();
					updateScanTask.setScanTaskId(scanTaskId);
					updateScanTask.setStatus(3);
					updateScanTask.setStartDate(new Date());
					updateScanTask.setEndDate(new Date());
					updateScanTask.setLastUpdateDate(new Date());
					scanTaskMapper.updateByPrimaryKeySelective(updateScanTask);
				}
			}catch(Exception e){
				throw new Exception(e);
			}
	}
}
