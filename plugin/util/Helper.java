package plugin.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;
import beans.PathFounder;

import com.core.utils.DBUtils;
import com.zhhr.dao.DictionaryMapper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SecurityRulesParameterMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.dao.ZxDbRuleMapper;
import com.zhhr.entity.Dictionary;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.ZxDbRule;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.SecurityRulesInf;

public class Helper {
	private static Logger logger = Logger.getLogger(Helper.class);

	/**
	 * 创建接口类
	 * 
	 * @param rulesPath
	 * @throws IOException
	 */
	void createJavaClassReaderInterface(String rulesPath, String interfaceUrl)
			throws IOException {

		File temp = new File(rulesPath + "beans/");
		temp.mkdirs();

		String entryPath = new StringBuilder().append(interfaceUrl).append(
				"JavaClassReaderInterface.class").toString();
		InputStream inputStream = null;
		InputStream inputStreamArr = null;
		try {
			inputStream = new FileInputStream(new File(entryPath));

			entryPath = new StringBuilder().append(interfaceUrl).append(
					"JavaClassReaderArrayInterface.class").toString();

			inputStreamArr = new FileInputStream(new File(entryPath));
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			logger.error("创建接口类异常::" + e.getMessage());
			e.printStackTrace();
		}

		OutputStream oStream = null;
		try {
			oStream = new FileOutputStream(new StringBuilder()
					.append(rulesPath).append(
							"beans/JavaClassReaderInterface.class").toString());
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		byte[] bytes = new byte[inputStream.available()];

		inputStream.read(bytes);
		oStream.write(bytes);
		oStream.close();
		inputStream.close();
		oStream = null;
		inputStream = null;
		oStream = new FileOutputStream(new StringBuilder().append(rulesPath)
				.append("beans/JavaClassReaderArrayInterface.class").toString());
		byte[] bytesArr = new byte[inputStreamArr.available()];

		inputStreamArr.read(bytesArr);
		oStream.write(bytesArr);
		oStream.close();
		inputStreamArr.close();
		oStream = null;
		inputStreamArr = null;

	}

	/**
	 * 获取算法
	 * 
	 * @param rulesPath
	 *            算法路径
	 * @param interfaceUrl接口类路径
	 * @param table_id表任务ID
	 * @param con
	 *            系统库连接
	 * @return MaskingInfo 用法: int index = colNames.indexOf(colName); orgstr =
	 *         clReader[index].encrypt(orgstr);
	 * @throws SQLException
	 * @throws IOException
	 */
	public Map<String, JavaClassReaderInterface> getRuleAssigns(
			String rulesPath, String interfaceUrl)
			throws IOException {

		
		 if(null == rulesPath || "".equals(rulesPath)){
			 logger.error("算法路径获取为空!!用默认的:/usr/tmp/");
			 rulesPath = "/usr/tmp/";
		 }
		
		Map<String, JavaClassReaderInterface> maskingInfo = new HashMap<String, JavaClassReaderInterface>();

		SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil
				.getBean("securityRulesParameterMapper");// 表任务分页表mapper
		ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");//系统参数mapper

		try {

			createJavaClassReaderInterface(rulesPath, interfaceUrl);
		} catch (IOException e2) {
			logger
					.error("retCode=9975;retMessage=算法接口类创建异常:"
							+ e2.getMessage());
			return null;
		}

		try {
			PathFounder.addFile(rulesPath);
		} catch (IOException e1) {
			logger.error("retCode=9974;retMessage=加载算法目录异常:" + e1.getMessage());
			return null;
		}

		String ruleClass = "";// 算法名
		String ruleNameClass = "";

		Map<String, SecurityRulesInf> rulesMap = null;
		try {
			rulesMap = this.getRuleMap(rulesPath);
		} catch (SQLException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}

		for (String key : rulesMap.keySet()) {
			
			ruleNameClass = key;
			SecurityRulesInf sr = rulesMap.get(key);
			Object obj = null;
			String securityRuleId = sr.getRuleId();
			String description = sr.getDescription();

			List<SecurityRulesParameter> securityRulesParameterList = securityRulesParameterMapper
					.getParameterBySRId(securityRuleId);

			try {
				ruleClass = ruleNameClass.split("\\.")[0];
				// logger.debug(">>>ruleClass===:"+ruleClass);
				obj = Class.forName(ruleClass).newInstance();

				JavaClassReaderInterface jc = (JavaClassReaderInterface) obj;

				if (null != description && "OLD".equals(description)) {
					// 老系统倒过来的算法不增加秘钥跟参数
				} else {

//					String secretkey = ParamUtil.getParamValue("secretkey");
					Parameters parameters = parametersMapper.selectParameterByCode("secretkey");

					Map objectMap = new HashMap();
					objectMap.put("SECRETKEY16", parameters.getAttribute1());

					if (null != securityRulesParameterList
							&& securityRulesParameterList.size() >= 1) {
						for (int c = 0; c < securityRulesParameterList.size(); c++) {
							SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList
									.get(c);
							String type = SecurityRulesParameter.getType();// 1下拉；2文本

							if ("2".equals(type) || "1".equals(type)) {
								objectMap.put(SecurityRulesParameter
										.getParameterName(),
										SecurityRulesParameter
												.getParameterValue());
							}

						}
					}

					jc.setParam(objectMap);

				}

				maskingInfo.put(ruleClass, jc);
			} catch (Exception e) {
				e.printStackTrace();
				logger.error(">>实例化算法异常===:" + rulesMap);
				return null;

			}

		}

		return maskingInfo;

	}
	
	
	public Map<String, JavaClassReaderInterface> getAS400RuleAssigns(String rulesPath, String interfaceUrl)	throws IOException {
		
		
		 
		 if(null == rulesPath || "".equals(rulesPath)){
			 logger.error("算法路径获取为空!!用默认的:/usr/tmp/");
			 rulesPath = "/usr/tmp/";
		 }
		
		Map<String, JavaClassReaderInterface> maskingInfo = new HashMap<String, JavaClassReaderInterface>();
		SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");// 表任务分页表mapper
		ScanTemplateMapper scanTemplateMapper = (ScanTemplateMapper) SpringUtil.getBean("scanTemplateMapper");
		ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");//系统参数mapper

		try {
			createJavaClassReaderInterface(rulesPath, interfaceUrl);
		} catch (IOException e2) {
			logger.error("retCode=9975;retMessage=算法接口类创建异常:" + e2.getMessage());
			return null;
		}

		try {
			PathFounder.addFile(rulesPath);
		} catch (IOException e1) {
			logger.error("retCode=9974;retMessage=加载算法目录异常:" + e1.getMessage());
			return null;
		}

		String ruleClass = "";// 算法名
		String ruleNameClass = "";

		Map<String, SecurityRulesInf> rulesMap = null;
		
		//获取业务字典
		DictionaryMapper dictManager = (DictionaryMapper)SpringUtil.getBean("dictionaryMapper");
		Dictionary dict = dictManager.getDictByCode("methodRules");
		List<Dictionary> list = dictManager.getdictByParentValue(dict.getCode());
		
		String[] instr = new String[list.size()];
		if(list != null && list.size() > 0){
			for(int i = 0;i < list.size();i++){
				instr[i] = list.get(i).getValue();
			}
		}
		
		List<SecurityRulesInf> ruleList = scanTemplateMapper.getSecurityRulesInfsByCondition(instr);
		if(ruleList != null && ruleList.size() > 0){
			rulesMap = new HashMap<String, SecurityRulesInf>();
			for(int i = 0;i < ruleList.size();i++){
				SecurityRulesInf sri = ruleList.get(i);
				rulesMap.put(sri.getSecurityRuleActualName(),sri);
			}
		}
		try {
			createRules(rulesPath, ruleList);
		} catch (SQLException e1) {
			e1.printStackTrace();
		}

		for (String key : rulesMap.keySet()) {
			ruleNameClass = key;
			SecurityRulesInf sr = rulesMap.get(key);
			Object obj = null;
			String securityRuleId = sr.getRuleId();
			String description = sr.getDescription();

			List<SecurityRulesParameter> securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
			try {
				ruleClass = ruleNameClass.split("\\.")[0];
				obj = Class.forName(ruleClass).newInstance();

				JavaClassReaderInterface jc = (JavaClassReaderInterface) obj;
				if (null != description && "OLD".equals(description)) {
					// 老系统倒过来的算法不增加秘钥跟参数
				} else {
					// String secretkey = ParamUtil.getParamValue("secretkey");
					Parameters parameters = parametersMapper.selectParameterByCode("secretkey");
					Map objectMap = new HashMap();
					objectMap.put("SECRETKEY16", parameters.getAttribute1());

					if (null != securityRulesParameterList
							&& securityRulesParameterList.size() >= 1) {
						for (int c = 0; c < securityRulesParameterList.size(); c++) {
							SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
							String type = SecurityRulesParameter.getType();// 1下拉；2文本

							if ("2".equals(type) || "1".equals(type)) {
								objectMap.put(SecurityRulesParameter.getParameterName(),SecurityRulesParameter.getParameterValue());
							}
						}
					}
					jc.setParam(objectMap);
				}
				maskingInfo.put(ruleClass, jc);
			} catch (Exception e) {
				e.printStackTrace();
				logger.error(">>实例化算法异常===:" + rulesMap);
				return null;
			}
		}

		return maskingInfo;

	}

	/**
	 * 获取高级模板， 创建算法class
	 */
	private Map<String, SecurityRulesInf> getRuleMap(String rulePath)
			throws SQLException, IOException {
		ScanTemplateMapper scanTemplateDm = (ScanTemplateMapper) SpringUtil
				.getBean("scanTemplateMapper");
		// 通过模板名获取模板ID
		ScanTemplateMapper scanTemplateMapper = (ScanTemplateMapper) SpringUtil
				.getBean("scanTemplateMapper");
		List<ScanTemplate> list = scanTemplateMapper
				.queryByTemplateName(Constant.templateName);
		String templateId = null;// 模版id
		if (list != null && list.size() > 0) {
			ScanTemplate scanTemplate = list.get(0);
			templateId = scanTemplate.getTemplateId();
		}

		String[] element_ids = null;
		Map ruleMap = null;
		element_ids = new String[30];
		for (int i = 0; i < element_ids.length; i++) {
			element_ids[i] = i + "";
		}

		List ruleList = scanTemplateDm.getSecurityRulesInfsByTemplateId(
				templateId, element_ids);

		if (null != ruleList && ruleList.size() >= 1) {
			ruleMap = new HashMap();

			for (int i = 0; i < ruleList.size(); i++) {

				SecurityRulesInf securityRulesInf = (SecurityRulesInf) ruleList
						.get(i);
				ruleMap.put(securityRulesInf.getSecurityRuleActualName(),
						securityRulesInf);
			}

		}

		createRules(rulePath, ruleList);

		return ruleMap;

	}

	/**
	 * 创建算法s
	 * 
	 * @param rulePath
	 *            算法地址
	 * @param list
	 *            算法信息s
	 * @throws SQLException
	 * @throws IOException
	 */
	private static void createRules(String rulePath, List<SecurityRulesInf> list)
			throws SQLException, IOException {
		File temp = new File(rulePath);
		temp.mkdirs();

		byte[] buffer = null;

		if (null != list && list.size() >= 1) {

			try {
				for (int i = 0; i < list.size(); i++) {
					SecurityRulesInf SecurityRulesInf = list.get(i);

					String filePath = rulePath
							+ SecurityRulesInf.getSecurityRuleActualName();

					logger.debug("算法实体生成::" + filePath);

					FileOutputStream fo = new FileOutputStream(filePath);

					File file = new File(filePath);

					FileOutputStream fos = new FileOutputStream(file);

					byte[] b = SecurityRulesInf.getJavaClass();

					fos.write(b);

					fos.close();
					fo.close();
				}
			} catch (Exception e) {
				e.printStackTrace();
			}

		}

	}
	
	public void updateScanstatus(ScanTask scanTask){
		
		String  taskId = scanTask.getAttribute1();
		String sourceTargetId = scanTask.getSourceTargetId();
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		ZxDbRuleMapper zxDbRuleMapper = (ZxDbRuleMapper) SpringUtil.getBean("zxDbRuleMapper");
		ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
		String databaseName = sourceTargetDef.getDatabaseName();
		List<ZxDbRule> zxDbRules = zxDbRuleMapper.selectZxRule(taskId,databaseName);
		StringBuffer sb = new StringBuffer();
		for(ZxDbRule zDbRule : zxDbRules){
			String schema = zDbRule.getSchema();
			String tabName = zDbRule.getTableName();
			String colName = zDbRule.getColumnName();
			sb.append("update  hd_scan_results set status ='4' where table_owner='").append(schema)
			.append("' and table_name='").append(tabName).append("' and column_name='").append(colName)
			.append("' and scan_task_id='").append(scanTask.getScanTaskId()).append("' "); 
			zxBaseInfoMapper.updateBySql(sb.toString());
			System.out.println("sb.SQL========"+sb.toString());
			sb = new StringBuffer();
		}
		
		
	}
	
	 /**
	    * DB2分块分页sql
	    * @param tabCount  表数据量
	    * @param tableOwner  表用户
	    * @param tableName   表名
	    * @param cols       列名s
	    * @param PartitionSize 分页数
	    * @param con        源库数据库连接
	    * @return
	    * @throws SQLException
	    */
	   public static List<String>  getBlockPagingSQL(String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con,long tabCount) throws SQLException{

		   List<String> list = new ArrayList<String>();//List(分页sql)
		   
		   String allTableName = "\""+tableOwner+"\".\""+tableName+"\"";
		   
		   
		   String min_querySql = "select COALESCE(min(rid("+allTableName+")),0) from "+allTableName;
		   
		   String max_querySql = "select COALESCE(max(rid("+allTableName+")),0) from "+allTableName;

		   
        long start_min_time = System.currentTimeMillis();
        logger.warn("min查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
		   long min_count = DBUtils.queryCount(min_querySql,con);
		   long end_min_time = System.currentTimeMillis();
		   logger.info("查询块最小时间"+(end_min_time-start_min_time)/1000+"s");
		   
		   long start_max_time = System.currentTimeMillis();
		   logger.warn("max查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
		   long max_count = DBUtils.queryCount(max_querySql,con);
		   long end_max_time = System.currentTimeMillis();
		   logger.info("查询块最大时间"+(end_max_time-start_max_time)/1000+"s");
		   
		   
		   long chunkCount =   max_count - min_count;//虚拟数量
		   if(0==chunkCount){
			   chunkCount =1;
		   }
		   logger.info(tableOwner+"\".\""+tableName+">>最小值::"+min_count+"|最大值::"+max_count+"虚拟数量::"+chunkCount);
		   
		 //  long splitCount = chunkCount/PartitionSize;//分页数
		   
		   String queryCountSql = "";
		 /*  if("Y".equals(isSysCount)){
			   queryCountSql = "SELECT card NUM_ROWS FROM SYSCAT.TABLES WHERE TABSCHEMA ='"+tableOwner+"' AND tabname='"+tableName+"'";
		   }else{
			   queryCountSql = "SELECT count(1) FROM \""+tableOwner+"\".\""+tableName+"\"";
		   }
		   
		   long tabCount = DBUtils.queryCount(queryCountSql, con);*/
		   
		   if(tabCount<=0){
			   
			   if("Y".equals(isSysCount)){
				   queryCountSql = "SELECT count(1) FROM \""+tableOwner+"\".\""+tableName+"\"";
				   tabCount = DBUtils.queryCount(queryCountSql, con);
			   }
			   
			   if(tabCount<=0){
				   logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
				   return null;
			   }
			  
		   }
		   
		   logger.debug(tableOwner+"\".\""+tableName+">>表数据量::"+tabCount+">>分页数量::"+PartitionSize);
		   
		   long newSplitCount =tabCount/PartitionSize;//新的分页块数
		   
		   logger.debug(tableOwner+"\".\""+tableName+">>newSplitCount::"+newSplitCount+">>chunkCount::"+chunkCount);
		   
		   if(newSplitCount==0){
			   newSplitCount = 1;
		   }
		   
		   if(newSplitCount>10 )newSplitCount=10;
		   long newPartitionSize = chunkCount/newSplitCount;//新的分页数
		   
		   
		   logger.debug("新的分页块数=:"+newSplitCount+"新的分页数=:"+newPartitionSize);
		   
		   long startSel = 0L;
		   long endSel = 0L;
		   
		   StringBuffer splitSql = new StringBuffer("");

		   if(newSplitCount>=1){
			   for( int i=0;i<=newSplitCount;i++){
				   startSel = (min_count-1)+(i*newPartitionSize);
				   endSel = startSel +newPartitionSize;
				   
				   splitSql.append("select "+cols+" from "+allTableName+" where ");
				//   splitSql.append("select count(1) from YUW_TEST_BIG where ");
				   splitSql.append(" rid("+allTableName+") >").append(startSel);
				   splitSql.append(" and rid("+allTableName+") <=").append(endSel);
				   
				   
				   list.add(splitSql.toString());
				   
				   splitSql.setLength(0);
				   
			   }
		   }else{
			   
			   list.add("select "+cols+" from "+allTableName);
			   
		   }
		  
			 return list;  
	   }
	   //catalog别名
	   public static String getAliasDataBaseName(String dataBaseName){
		   if(dataBaseName!=null && dataBaseName.length()<=7){
			   dataBaseName= dataBaseName+"9";
		   }else{
			   dataBaseName = dataBaseName.substring(0,7);
			   dataBaseName= dataBaseName+"9";
		   }
		   return dataBaseName;
	   } 
}