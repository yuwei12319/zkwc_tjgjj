package com.zhhr.service.imp;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.Map.Entry;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.FileCopyUtils;

import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.TemplateRelation;
import com.zhhr.entity.Users;
import com.zhhr.service.ElementSearchDetailsService;
import com.zhhr.service.SecurityRuleService;
import com.zhhr.service.Temple;
import com.zhhr.util.JdbcUtil;
import com.zhhr.util.UUIDUtil;

@Service("temple")
public class TempleImpl implements Temple {
	private static org.apache.log4j.Logger logger = org.apache.log4j.Logger.getLogger(TempleImpl.class); 
	@Resource
	ScanTemplateMapper scanTemplateMapper;
	@Resource
	ElementSearchDetailsMapper elementSearchDetailsMapper;
	@Resource
	SecurityRulesMapper  securityRulesMapper;
	@Resource
	TemplateRelationMapper templateRelationMapper;
	@Resource
	private SecurityRuleService securityRuleService;
	@Resource
	private ElementSearchDetailsService elementSearchDetailsService;
	/**
	 * 添加模板
	 * 根据读取配置文件key 和value
	 * 暂时大连银行定制使用导入模板
	 * 并在模板关系表下插入敏感匹配项和算法（一一对应）
	 */
	@Transactional
	public String creatTemplate(String userId) {
		logger.info("creatTemplate()方法开始");
		int count =0;
		//1
		ScanTemplate st = new ScanTemplate();
		
		//Date date = new Date();
		//SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
		//String d = sdf.format(date);
		
		st.setTemplateName("AUTO_TEMPLATE"+System.currentTimeMillis());//模板名称固定为AUTO_TEMPLATE+当前系统时间
		st.setProperty(1);//1内置；2自定义
		st.setTemplateId(UUIDUtil.getUUID());
		st.setCreatedBy(userId);
		st.setCreationDate(new Date());
		st.setDescription("OLD");
		//ScanTemplate 初始化结束
		
		//2
		Map<String,String>  map = null;
		try {
			map = getProperty();
		} catch (IOException e) {
			e.printStackTrace();
		}
		//配置文件中有则插入模板和模板关系
		if(map.size()>0){
			Set<Entry<String, String>>  s = map.entrySet();
				for(Entry<String, String> e:s){
					TemplateRelation templateRelation = new TemplateRelation();
					
					templateRelation.setId(UUIDUtil.getUUID());
					
					templateRelation.setTemplateId(st.getTemplateId());
					
					String SECURITY_RULE_ACTUAL_NAME = e.getKey().toString();//SECURITY_RULE_ACTUAL_NAME
					String securityRuleId = securityRulesMapper.querySecurityRulesIdByClassName(SECURITY_RULE_ACTUAL_NAME);
					if(null==securityRuleId||"".equals(securityRuleId)){
						logger.error("hd_security_rules表中无+"+SECURITY_RULE_ACTUAL_NAME+"算法记录") ;
					}else{
						templateRelation.setSecurityRuleId(securityRuleId);//根据算法的classname获得对应的id
						String ELEMENT_NAME =  e.getValue().toString();//ELEMENT_NAME
						templateRelation.setCreatedBy(userId);
						templateRelation.setCreationDate(new Date());
						String setElementId = elementSearchDetailsMapper.getElementIdByName(ELEMENT_NAME);
						if(null==setElementId||"".equals(setElementId)){
							logger.error("hd_element_search_details表中无+"+ELEMENT_NAME+"敏感匹配项记录");
						}else{
							templateRelation.setElementId(setElementId);//根据匹配项获得对应的id
							templateRelation.setDescription("OLD");
							templateRelationMapper.insertSelective(templateRelation);
							count++;
						}
						
					}
			}
			if(count>0){
				logger.info("成功插入"+count+"条记录到hd_template_relation表");
				scanTemplateMapper.insertSelective(st);
				logger.info("成功插入1个模板记录到hd_db_scan_template表");
			}else{
				logger.error("插入0条模板记录到hd_db_scan_template表，插入0条关系记录到hd_template_relation表");
			}
			
		}
		
		logger.info("creatTemplate()成功执行完毕");
		return st.getTemplateId();
	}
	
	
	/**
	 * 读取配置文件获得Map
	 * @param filePath
	 * @return
	 * @throws IOException
	 */
	public static  Map<String,String> getProperty()throws IOException{
		Map<String,String> m = new HashMap<String,String>();
		Properties p = new Properties();
		InputStream inputStream =  JdbcUtil.class.getClassLoader().getResourceAsStream("elementAndSecuritys.properties");
		p.load(inputStream);
		inputStream.close();
		Enumeration<?> e =  p.propertyNames();
		while(e.hasMoreElements()){
			String k = (String)e.nextElement();
			String v = (String)p.getProperty(k);
			m.put(k, v);
		}
		
		return m;
	}
	
	/**
	 * 迁移老系统敏感信息
	 */
	@Override
	public int moveElementSearchDetails(HttpServletRequest request) {
		Connection conn = null;
    	PreparedStatement prepareStatement = null;
    	ResultSet rs = null;
		try {
			//删除上次迁入的老系统数据
			/*try {
				elementSearchDetailsService.deleteByDescription();
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}*/
			conn = JdbcUtil.getConnection();
			String sql = "SELECT distinct ELEMENT_NAME,ELEMENT_TYPE,SEARCH_TYPE,SEARCH_STRING,DATA_SEARCH_PATTERN,DATA_SEARCH_PATTERN_VALUE,DESCRIPTION FROM HD_DD_ELEMENT_SEARCH_DETAILS";
			prepareStatement = conn.prepareStatement(sql);
			rs = prepareStatement.executeQuery();
			int num = 0;
			while(rs != null && rs.next()){
				//用于封装实体
				ElementSearchDetails elementSearchDetails = new ElementSearchDetails();
				Users user = (Users) request.getSession().getAttribute("user");
				elementSearchDetails.setCreatedBy(user.getUserId());
				elementSearchDetails.setCreationDate(new Date());
				elementSearchDetails.setLastUpdateDate(new Date());
				elementSearchDetails.setElementId(UUIDUtil.getUUID());
				elementSearchDetails.setElementName(rs.getString("ELEMENT_NAME"));
				elementSearchDetails.setElementType("1");
				elementSearchDetails.setSearchType(rs.getString("SEARCH_TYPE"));
				elementSearchDetails.setSearchString(rs.getString("SEARCH_STRING"));
				elementSearchDetails.setDataSearchPattern(rs.getString("DATA_SEARCH_PATTERN"));
				String dataSearchPatternValue = rs.getString("DATA_SEARCH_PATTERN_VALUE");
				if(dataSearchPatternValue != null && !"".equals(dataSearchPatternValue)){
					elementSearchDetails.setDataSearchPatternValue(dataSearchPatternValue);
				}else{
					elementSearchDetails.setDataSearchPatternValue("");
				}
				elementSearchDetails.setDescription("OLD");
				elementSearchDetails.setSearchSequence(1);
				try{
					num += elementSearchDetailsService.saveElementSearchDetails(elementSearchDetails);
				}catch(Exception e){
					e.printStackTrace();
					logger.error("保存正则失败继续下一个"+e.getMessage());
					continue;
				}
			
			}
			return num;
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}finally{
			JdbcUtil.release(rs, prepareStatement, conn);
		}
	}
	


	/**
	 * 迁移老系统算法
	 */
	@Override
	public int moveSecurityRules(HttpServletRequest request) {
		Connection conn = null;
    	PreparedStatement prepareStatement = null;
    	ResultSet rs = null;
		try {
			//删除上次迁入的数据
			/*try {
				securityRuleService.deleteByDescription();
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}*/
			conn = JdbcUtil.getConnection();
			String sql = "SELECT SECURITY_RULE_NAME,TYPE,SECURITY_RULE_ACTUAL_NAME,DESCRIPTION,JAVA_CLASS FROM hd_security_rules WHERE SECURITY_RULE_ID IN(SELECT MAX(SECURITY_RULE_ID) FROM hd_security_rules GROUP BY SECURITY_RULE_NAME)";
			prepareStatement = conn.prepareStatement(sql);
			rs = prepareStatement.executeQuery();
			int num = 0;
			while(rs != null && rs.next()){
				//封装实体
				SecurityRules securityRules = new SecurityRules();
				Users user = (Users) request.getSession().getAttribute("user");
				securityRules.setSecurityRuleId(UUIDUtil.getUUID());
				securityRules.setCreationDate(new Date());
				securityRules.setLastUpdatedDate(new Date());
				securityRules.setCreatedBy(user.getUserId());
				securityRules.setSecurityRuleName(rs.getString("SECURITY_RULE_NAME"));
				securityRules.setType("char");
				securityRules.setSecurityRuleActualName(rs.getString("SECURITY_RULE_ACTUAL_NAME"));
				securityRules.setDescription("OLD");
				securityRules.setCommon("Y");
				securityRules.setLevel("HIGH");
				securityRules.setSeq(1);
				Blob blob = rs.getBlob("JAVA_CLASS");
				if(blob != null){
					InputStream ins = blob.getBinaryStream();
					byte[] bytes = FileCopyUtils.copyToByteArray(ins);
                    securityRules.setJavaClass(bytes);
				}else{
					securityRules.setJavaClass(new byte[0]);
				}
				try{
					num += securityRuleService.saveSecurityRules(securityRules,request);	
				}catch(Exception e){
					e.printStackTrace();
					logger.error("保存算法失败继续下一个"+e.getMessage());
					continue;
				}
				
			}
			return num;
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}finally{
			JdbcUtil.release(rs, prepareStatement, conn);
		}
	}

}
