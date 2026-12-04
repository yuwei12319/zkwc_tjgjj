package com.zhhr.service.imp;

import com.zhhr.dao.DatabaseActivitiesMapper;
import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.entity.DatabaseActivities;
import com.zhhr.entity.DatabaseActivitiesKey;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.service.DatabaseConfigService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanElementVo;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 数据库配置
 * 2024-04-19
 */
@Service("DatabaseConfigService")
public class DatabaseConfigImpl implements DatabaseConfigService {
    private static Logger logger = Logger.getLogger(DatabaseConfigImpl.class);

    @Resource
    private DatabaseActivitiesMapper databaseActivitiesMapper;
    @Resource
    private ScanTaskMapper scanTaskMapper;
    @Resource
    private ScanResultsMapper scanResultsMapper;

    @Resource
    private ElementSearchDetailsMapper elementSearchDetailsMapper;

    @Override
    public List<DatabaseActivities> getActivitiesByDatabase(String database) {
        return databaseActivitiesMapper.getActivitiesByDatabase(database);
    }

    @Override
    public int addActivity(DatabaseActivities activity) {
        return databaseActivitiesMapper.insert(activity);
    }

    @Override
    public int updateByPrimaryKeySelective(DatabaseActivities activity) {
        return databaseActivitiesMapper.updateByPrimaryKeySelective(activity);
    }

    @Override
    public DatabaseActivities selectByPrimaryKey(DatabaseActivitiesKey activity) {
        return databaseActivitiesMapper.selectByPrimaryKey(activity);
    }

    public int deleteActivity(DatabaseActivitiesKey activity) {
        return databaseActivitiesMapper.deleteByPrimaryKey(activity);
    }

    @Override
    public int updateSandBoxTabCols(String tableName, List<Map> tableElementsMap) {

        logger.info("tableName=:"+tableName+"|cols=:"+tableElementsMap.toString());
        for(Map colMap :tableElementsMap){
            String colName =  (String) colMap.get("column_code");
            String desen_type =  (String) colMap.get("desen_type");
            logger.info("colName=:"+colName+"|desen_type=:"+desen_type);
        }
        logger.info("===============================================================");
        //北京银行导数单模板名称
        String DSDTEMPLATENAME = ParamUtil.getParamValue("DSDTEMPLATENAME");
        //北京银行导数单模板ID
        String DSDTEMPLATEID = ParamUtil.getParamValue("DSDTEMPLATEID");
        //数据湖库文件脱敏源名称
        String SJH_FILE_SOURCE_NAME = ParamUtil.getParamValue("SJH_FILE_SOURCE_NAME");
        String template_name =DSDTEMPLATENAME;
        List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList(template_name);
        Map<String,String> elementMap = new HashMap<String,String>();
        Map<String,String> ruleMap = new HashMap<String,String>();
        if(null!=elementList && elementList.size()>=1){
            for(ScanElementVo vo:elementList){
                elementMap.put(vo.getEleName(),vo.getElementId());
                ruleMap.put(vo.getEleName(),vo.getRuleId());
            }
        }

        ScanTask scanTask = scanTaskMapper.selectByScanTaskName("SJH_"+tableName);
        if(null == scanTask){return 0;}

        logger.info(scanTask.getScanTaskName()+"更新扫描任务开始");
        //清空扫描结果
        //scanResultsMapper.deleteByTaskId(scanTask.getScanTaskId());
        String owner2="",tableName2,colName2,elementName2,elementTye="",scandate2;
        String status="",scanType,scanrate2,shenheStatus;

        for(Map<String,String> map1 :tableElementsMap){
            //{database_code=WEXP, system_code=EDW, table_view_code=AG_AGT_PARTY_RELA_H, column_code=PARTY_ID, desen_type=NULL}
            owner2 = map1.get("用户");tableName2 = map1.get("表名");colName2 = map1.get("列名");elementName2 = map1.get("敏感信息");
            elementTye = map1.get("敏感级别");scandate2 = map1.get("扫描日期");status = map1.get("状态");
            scanType = map1.get("扫描方式");scanrate2 = map1.get("匹配率");shenheStatus = map1.get("审核状态");
            //---------------扫描结果-----start-----------------------------------------------------
            ScanResults scanResults = new ScanResults();

            scanResults.setScanTaskId(scanTask.getScanTaskId()); //扫描任务ID
            scanResults.setTableOwner(owner2.trim()); //用户
            scanResults.setTableName(tableName2); //表名
            scanResults.setColumnName(colName2.trim()); //列名

            ScanResults scanResultNew = scanResultsMapper.selectScanResultByScanResult(scanResults);
            if(null!=scanResultNew && !elementName2.equals(scanResultNew.getElementName())){
                scanResultsMapper.deleteByScanResult(scanResults);
            }

            String securityRuleId = ruleMap.get(elementName2.trim());
            String id = UUIDUtil.getUUID();
            scanResults.setScanResultsId(id); //扫描结果ID
            scanResults.setElementName(elementName2.trim()); //敏感信息
            scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
            scanResults.setScanDate(new Date()); //扫描日期
            String elementId = null;
            if(elementName2 != null && !"".equals(elementName2)) {//涉敏类型涉敏类型不能为空！
                elementId = elementMap.get(elementName2.trim());
            }
            if(null == elementId){
                scanResults.setStatus(5); // 状态    5非敏感
                scanResults.setElementId("-1"); //敏感信息ID
            }else{
                scanResults.setStatus(3); // 状态     3敏感
                scanResults.setElementId(elementId); //敏感信息ID
            }
            scanResults.setScanWay(1+""); //扫描方式
            scanResults.setCreatedBy("mk_test2"); //创建的用户
            scanResults.setCreationDate(new Date()); //创建时间
            scanResults.setMatchingType(1);
            //if(!"null".equals(colName.trim())){
            //	listResults.add(scanResults);}
            if(null==scanResultNew || (null!=scanResultNew && !elementName2.equals(scanResultNew.getElementName()))) {
                scanResultsMapper.insertSelective(scanResults);
            }
            //--------------扫描结果-----end-----------------------------------------------------------
        }
        scanTask.setStartDate(new Date());
        scanTask.setEndDate(new Date());
        scanTaskMapper.updateByPrimaryKeySelective(scanTask);
        logger.info(scanTask.getScanTaskName()+"更新扫描任务结束");



/**
        for(Map.Entry<String,List> entry: tableElementsMap.entrySet()){
//						logger.info(">>>>>>=:"+entry.getKey()+"==:"+entry.getValue());
            List<Map<String,String>> aa = entry.getValue();
            //logger.info("{" + key + "}用户=:" + owner2 + "|表名=:" + tableName2 + "|表名=:" + tableName + "|列名=:" + colName2 + "|敏感信息=:" + elementName2 + "|敏感级别=:" + elementTye
            //		+ "|扫描日期=:" + scandate2 + "|状态=:" + status + "|扫描方式=:" + scanType + "|匹配率=:" + scanrate2 + "|审核状态=:" + shenheStatus);
            String tableNameNew = entry.getKey();
            logger.info("tableNameNew=:"+tableNameNew+"|FilePath=:"+sourceDef.getFilePath()+"|FileSuffix=:"+sourceDef.getFileSuffix());
            String tableNameTaskName = 	tableNameNew.replace(sourceDef.getFilePath(),"").replace(sourceDef.getFileSuffix(),"");
            tableNameTaskName = "SJH_"+tableNameTaskName;
            //	logger.info(tableNameTaskName+"更新扫描任务开始");
            ScanTask scanTask = scanTaskMapper.selectByScanTaskName(tableNameTaskName);
            if(null!= scanTask){
                logger.info(scanTask.getScanTaskName()+"更新扫描任务开始"+aa);
                //清空扫描结果
                //scanResultsMapper.deleteByTaskId(scanTask.getScanTaskId());
                for(Map<String,String> map1 :aa){
                    owner2 = map1.get("用户");tableName2 = map1.get("表名");colName2 = map1.get("列名");elementName2 = map1.get("敏感信息");
                    elementTye = map1.get("敏感级别");scandate2 = map1.get("扫描日期");status = map1.get("状态");
                    scanType = map1.get("扫描方式");scanrate2 = map1.get("匹配率");shenheStatus = map1.get("审核状态");
                    //---------------扫描结果-----start-----------------------------------------------------
                    ScanResults scanResults = new ScanResults();

                    scanResults.setScanTaskId(scanTask.getScanTaskId()); //扫描任务ID
                    scanResults.setTableOwner(owner2.trim()); //用户
                    scanResults.setTableName(tableName2); //表名
                    scanResults.setColumnName(colName2.trim()); //列名

                    ScanResults scanResultNew = scanResultsMapper.selectScanResultByScanResult(scanResults);
                    if(null!=scanResultNew && !elementName2.equals(scanResultNew.getElementName())){
                        scanResultsMapper.deleteByScanResult(scanResults);
                    }

                    String securityRuleId = ruleMap.get(elementName2.trim());
                    String id = UUIDUtil.getUUID();
                    scanResults.setScanResultsId(id); //扫描结果ID
                    scanResults.setElementName(elementName2.trim()); //敏感信息
                    scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
                    scanResults.setScanDate(date); //扫描日期
                    String elementId = null;
                    if(elementName2 != null && !"".equals(elementName2)) {//涉敏类型涉敏类型不能为空！
                        elementId = elementMap.get(elementName2.trim());
                    }
                    if(null == elementId){
                        scanResults.setStatus(5); // 状态    5非敏感
                        scanResults.setElementId("-1"); //敏感信息ID
                    }else{
                        scanResults.setStatus(3); // 状态     3敏感
                        scanResults.setElementId(elementId); //敏感信息ID
                    }
                    scanResults.setScanWay(1+""); //扫描方式
                    scanResults.setCreatedBy(userId); //创建的用户
                    scanResults.setCreationDate(date); //创建时间
                    scanResults.setMatchingType(1);
                    //if(!"null".equals(colName.trim())){
                    //	listResults.add(scanResults);}
                    if(null==scanResultNew || (null!=scanResultNew && !elementName2.equals(scanResultNew.getElementName()))) {
                        scanResultsMapper.insertSelective(scanResults);
                    }
                    //--------------扫描结果-----end-----------------------------------------------------------
                }
                scanTask.setStartDate(new Date());
                scanTask.setEndDate(new Date());
                scanTaskMapper.updateByPrimaryKeySelective(scanTask);
                logger.info(scanTask.getScanTaskName()+"更新扫描任务结束");
            }else{
            }
//						logger.info("===================================================================");
        }

**/

        return 0;

    }
}
