package com.zhhr.service.imp;

import com.as400.utils.As400Broker;
import com.core.mask.bean.TaskMsg;
import com.core.scan.ScanTaskManager;
import com.core.scan.SyncScan;
import com.core.scan.SyncScanTaskManager;
import com.core.utils.*;
import com.greenplum.utils.GPUtils;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.service.SyncScanService;
import com.zhhr.util.*;
import com.zhhr.vo.*;
import net.sf.json.JSONObject;
import org.apache.log4j.Logger;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.context.annotation.PropertySource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import plugin.engines.FileScanThread;
import plugin.util.ComScanTask;

import javax.annotation.Resource;
import java.io.*;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service("syncScanService")
@PropertySource("classpath:./common.properties")
public class SyncScanServiceImpl implements SyncScanService {
    private static Logger logger = Logger.getLogger(SyncScanServiceImpl.class);
    @Resource
    private ScanSyncTaskMapper scanSyncTaskMapper;
    @Resource
    private SourceTargetDefMapper sourceTargetDefMapper;
    @Resource
    private ScanSyncResultsMapper scanSyncResultsMapper;
    @Resource
    private ScanResultsDetailMapper scanResultsDetailMapper;
    @Resource
    private ScanTemplateMapper scanTemplateMapper;
    @Resource
    private TaskMapper taskMapper;
    @Resource
    private OuRoleMapper ouRoleMapper;
    @Resource
    private SecurityRulesMapper securityRulesMapper;
    @Resource
    private TemplateRelationMapper templateRelationMapper;
    @Resource
    private ElementSearchDetailsMapper elementSearchDetailsMapper;
    @Resource
    private ScanColRelationalMapper scanColRelationalMapper;
    @Resource
    private ScanTaskErrorInfMapper scanTaskErrorInfMapper;
    @Resource
    private ScanTaskTablesMapper scanTaskTablesMapper;
    @Resource
    private HdFstableInfoMapper hdFstableInfoMapper;
    @Resource
    private TableTaskMapper tableTaskMapper;
    @Resource
    private SourceUserMapper sourceUserMapper;

    @Resource
    private UsersMapper usersMapper;
    /**
     * @param args
     */
    public static void main(String[] args) {

        System.out.println( getRealSysCode("ABC"));

        System.out.println( getRealSysCode("ABC1"));

        System.out.println( getRealSysCode("ABCs1"));

        System.out.println( getRealSysCode("ABCD_2"));

        System.out.println( getRealSysCode("ABC_1_1"));

		/*Resource cr = (Resource) new ClassPathResource("spring-mybatis.xml");
		BeanFactory bf=new XmlBeanFactory((org.springframework.core.io.Resource) cr);
		ScanTemplateMapper userDao = (ScanTemplateMapper)bf.getBean("ScanTemplateMapper");*/

        //FileSystemResource rs = new FileSystemResource("D:\\work\\hdm_new_20161209\\src\\spring-mybatis.xml");TiDBPretreat
        //	BeanFactory factory = new XmlBeanFactory(rs);
        //	ScanTemplateMapper userDao = (ScanTemplateMapper )factory.getBean("ScanTemplateMapper");

        String tablename ="aa.bb";

        System.out.println(tablename.split(".")[0]);

        int j=0;
        for(int i=0;i<10;i++){
            j++;
            System.out.println(j);
        }
    }

    /**
     * 获取任务信息
     * @param id
     * @return
     */
    public ScanSyncTask getScanTaskById(String id){
        return scanSyncTaskMapper.selectByPrimaryKey(id);
    }
    @Override
    public ScanSyncTask getScanTaskByScanTaskName(String scanTaskName) {
        return scanSyncTaskMapper.selectByScanTaskName(scanTaskName);
    }
    /**
     * 获取源数据信息
     * @param id
     * @return
     */
    public SourceTargetDef getSourceTargetDefById(String id){
        return sourceTargetDefMapper.selectByPrimaryKey(id);
    }

    /**
     * 去执行扫描
     */
    public Map<String,Object> goScan(String operate, Users user, String scanTaskId, String tag){
        Map<String,Object> retMap = new HashMap<String,Object>();
        logger.info("同步任务开始：：scanTaskId:::"+scanTaskId+"||操作：：operate=："+operate);
        ScanSyncTask scanTask = null;//任务信息
        SourceTargetDef sourceTargetDef =null;//源数据库信息信息
        scanTask = scanSyncTaskMapper.selectByPrimaryKey(scanTaskId);
        scanTask.setThreadCount(1);
        if(null==scanTask){
            logger.error("retCode=9991;retMessage=任务信息获取为空！！");
            retMap.put("retCode","9991");
            retMap.put("retMessage","任务信息获取为空");
            return retMap;
        }
        logger.debug("同步任务：源目标ID：scanTask.getSourceTargetId()=:"+scanTask.getSourceTargetId());
        sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
        if(null==sourceTargetDef){
            logger.error("retCode=9990;retMessage=源数据库信息获取为空！！");
            retMap.put("retCode","9990");
            retMap.put("retMessage","源数据库信息获取为空！！");
            return retMap;
        }
        String media_type = sourceTargetDef.getMediaType();//DB数据库；FILE文件
        String data_base = sourceTargetDef.getDataBase();//数据库类型:ORACLE；DB2；MYSQL；SERVERSQL；GBASE；
        if(null==media_type || media_type.trim().equals("")){
            logger.error("同步任务失败retCode=9990；retMessage=介质类型为空media_type=：["+media_type+"]");
            retMap.put("retCode","9990");
            retMap.put("retMessage","同步任务启动失败:介质类型为空");
            return retMap;
        }
        if(media_type.trim().equals("DB") && ( null==data_base || data_base.trim().equals("") )){
            logger.error("同步任务失败retCode=9989；retMessage=数据库类型为空data_base=：["+data_base+"]");
            retMap.put("retCode","9989");
            retMap.put("retMessage","同步任务启动失败");
            return retMap;
        }
        //-----------------------------------------------
        TaskMsg msg = new TaskMsg();
        try {//tag   scan   扫描 sync   同步
            msg =  SyncScanTaskManager.startTask(scanTask, user, sourceTargetDef,tag);
        } catch (Exception e1) {
            e1.printStackTrace();
        }
        if(!msg.isSuccess()){
            retMap.put("retCode", "8983");
            retMap.put("retMessage",msg.getMsg());
            return retMap;
        }
        logger.info("retCode=0000;retMessage=同步任务启动成功");
        retMap.put("retCode","0000");
        retMap.put("retMessage","同步任务启动成功");
        return 	retMap;
    }
    //加载表单数据
    @Override
    public List<ScanTaskBean> getScanConfList(String userId, ScanTaskBean scanTaskBean, String onSortColumn, String onOrderColumn) {
        Date end=scanTaskBean.getEndDate();
        if(end!=null){
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String endDate = formatter.format(end);
            String[] split = endDate.split(" ");
            ParsePosition pos = new ParsePosition(0);
            Date date = formatter.parse(split[0]+" 23:59:59", pos);
            scanTaskBean.setEndDate(date);
        }
        List<ScanTaskBean> list=scanSyncTaskMapper.getScanConfListSort(userId,scanTaskBean,onSortColumn,onOrderColumn);
        return list;
    }

    //加载数据源
    @Override
    public List<Map<String, String>> getSourceList(String userId) {
        List<Map<String, String>> lists=sourceTargetDefMapper.getSourceList(userId);
        return lists;
    }
    //zxs add
    /**
     * 查询出任务的所有相关信息
     * @return
     */
    public List<ScanTaskBean> queryAllTaskInfo(String userId){
        List<ScanTaskBean> list = scanSyncTaskMapper.queryManualScanConfigInfo(userId, null);
        return list;
    }
    /**
     * 删除任务同时删除任务详情表中的对应数据
     */
    @Transactional
    public int deleteByPrimaryKey(String scanTaskId){
        int count =0;
        try{
            scanSyncResultsMapper.deleteByTaskId(scanTaskId);
            count = scanSyncTaskMapper.deleteByPrimaryKey(scanTaskId);
        }catch(Exception e){
            e.printStackTrace();
        }

        return  count;
    }
    /**
     * 根据当前登陆的用户Id 获得源库的id 和 源库的name
     * @param userId
     * @return
     */
    @Override
    public List<Map<String, String>> getModel(String userId) {
        List<Map<String, String>> m = scanSyncTaskMapper.querySourceNameAndIdByUserId(userId);
        Map<String,String> map = new HashMap<String,String>();
        for(int i=0;i<m.size();i++){
            map.put(m.get(i).get("SOURCE_TARGET_ID"), m.get(i).get("NAME"));
        }
        //return map;
        return m;
    }
    /**
     * 查询任务详细
     */
    public List<ScanSyncResults> queryTaskDetails(String scanTaskId){
        return scanSyncResultsMapper.queryTaskDetails(scanTaskId);
    }
    /**
     * 手工配置任务新增保存
     */
    @Override
    @Transactional
    public int checkAndSaveTask(ScanTask scanTask,String scanResultsdata,String userId)
    {return 1;}
    /**
     * 检查手工配置任务名称的名字是否已经存在
     */
    public boolean check(String scanTaskName,String sourceAndTargetId){
        boolean isexit = false;
        List<Map<String,String>> taskNameAndSourceId = scanSyncTaskMapper.queryTaskName();
        for(Map<String,String> nameAndId : taskNameAndSourceId){
            if(scanTaskName.equals(nameAndId.get("scanTaskName"))&&sourceAndTargetId.equals(nameAndId.get("sourceTargetId"))){
                isexit =true;
            }
        }
		/*if(taskNameAndSourceId.contains(scanTaskName)){
			isexit =true;
		}*/
        return isexit;
    }

    /**校验名称和源是否存在
     *
     */
    public boolean checkSourceAndTarget(ScanSyncTask scanTask) {
        ScanSyncTask scan = scanSyncTaskMapper.selectByPrimaryKey(scanTask.getScanTaskId());
        if(scan.getSourceTargetId().equalsIgnoreCase(scanTask.getSourceTargetId())){//未改变源,直接修改
            return false;
        }
        boolean check = check(scanTask.getScanTaskName(), scanTask.getSourceTargetId());
        return check;
    }

    /**
     * 用于编辑页面数据回显
     */
    @Transactional
    public ScanTaskAllInfo queryTaskInfoByScanTaskId(String scanTaskId) {
        ScanTaskAllInfo scanTaskAllInfo = new ScanTaskAllInfo();
        ScanTaskBean scanTaskBean =scanSyncTaskMapper.queryTaskInfoByScanTaskId(scanTaskId);
        scanTaskAllInfo.setScanTaskBean(scanTaskBean);
       // scanTaskAllInfo.setScanResults(scanSyncResultsMapper.queryScanResultsInfo(scanTaskId));
        return scanTaskAllInfo;

    }
    @Override
    public int updateByPrimaryKeySelective(ScanSyncTask record) {
        return scanSyncTaskMapper.insertSelective(record);

    }
    public List<ScanTaskBean> indistinctQuery(String userId,String queryKey){
        return scanSyncTaskMapper.indistinctQuery(userId,queryKey);
    }
    //zxs add end



    //加载数据源(下拉菜单,添加扫描任务)
    @Override
    public List<Map<String, String>> getAddScanSourceList(String userId) {
        List<Map<String,String>> lists=sourceTargetDefMapper.getAddScanSourceList(userId);
        return lists;
    }

    //加载模板(下拉菜单)
    @Override
    public List<Map<String, String>> getTemplate() {
        List<Map<String,String>> lists=scanTemplateMapper.getTemplate();
        return lists;
    }


    //创建扫描任务
    @Override
    public int addScanConfig(ScanSyncTask scanTask,Users user, String columnNameAndElementIdStr) {
        try {
            //补全数据
            scanTask.setConfigWay(1);
            scanTask.setCreationDate(new Date());
            scanTask.setLastUpdateDate(new Date());
            scanTask.setCreatedBy(user.getUserId());
            scanTask.setStatus(0);
            ConnectionBroker connectionbroker=new ConnectionBroker();
            scanTask.setScanNo(connectionbroker.getSequence("HD_SCAN_SYNC_TASK", 0)+"");
            //获取是文件还是数据库
            SourceTargetDef sourceTarget = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
            if("FILE".equalsIgnoreCase(sourceTarget.getMediaType())){//判断是文件还是库
                scanTask.setScanType(2);//文件
                scanTask.setTabowners(sourceTarget.getFilePath());
            }else{
                scanTask.setScanType(1);//库
            }
            //zxs add end 2017-1-24
            int num=scanSyncTaskMapper.insertSelective(scanTask);
            return num;
        } catch (Exception e) {
            logger.error("添加扫描任务失败!"+e.getMessage());
            return -1;
        }
    }

    //编辑页面回显
    @Override
    public ScanSyncTask getScanTaskByScanId(String scanTaskId) {
        ScanSyncTask scanTask=scanSyncTaskMapper.selectByPrimaryKey(scanTaskId);
        return scanTask;
    }

    //查看名称是否存在
    @Override
    public int getScanConfigByName(String scanTaskName) {
        int num=scanSyncTaskMapper.getScanConfigByName(scanTaskName);
        return num;
    }

    //修改扫描配置
    @Transactional
    @Override
    public int editScanConfig(ScanSyncTask scanTask,String columnNameAndElementIdStr) {
        scanTask.setConfigWay(1);
        scanTask.setLastUpdateDate(new Date());
        scanTask.setBusinessType(1);
        try {
            //用户编辑保存视为有效保存 将状态更改为初始化
            //scanTask.setStatus(0);
            int a = scanTask.getBusinessType();
            if(1==a){
                int scanNameWf = 1;//0全表  1数据量
                int mateNameWf = 1;//0匹配数  1匹配率
                //全表匹配数
                if(0==scanNameWf&&0==mateNameWf){
                    scanTask.setBusinessType(4);//4,全库匹配数;5,全库匹配率
                    scanTask.setScanCount(-1);
                    scanTask.setScanRate(-1);
                }else if(0==scanNameWf&&1==mateNameWf){//全表匹配率
                    scanTask.setBusinessType(5);
                    scanTask.setScanCount(-1);
                    scanTask.setScanNumber(-1);
                }else if(0==mateNameWf&&1==scanNameWf){
                    scanTask.setBusinessType(1);//数据量 与0匹配数  1匹配率  任意组合
                    scanTask.setScanRate(-1);

                }else if(1==mateNameWf&&1==scanNameWf){
                    scanTask.setBusinessType(6);//数据量 与0匹配数  1匹配率  任意组合
                    scanTask.setScanNumber(-1);

                }
            }else if(7 == a){
                int scanNameWf = 1;//0全表  1数据量
                int mateNameWf = 1;//0匹配数  1匹配率
                if(0==mateNameWf && 1==scanNameWf){//数据量 与0匹配数  组合
                    scanTask.setScanRate(-1);
                }else if(1==mateNameWf && 1==scanNameWf){
                    scanTask.setBusinessType(8);//数据量 与 1匹配率  组合
                    scanTask.setScanNumber(-1);
                }
            }
            int num = scanSyncTaskMapper.updateByPrimaryKeySelective(scanTask);
            try {
                if(a!=1 && 7 != a){
                    String[]  columnNameAndElementId = columnNameAndElementIdStr.substring(0,columnNameAndElementIdStr.lastIndexOf(",") ).split(",");
                    scanColRelationalMapper.deleteByTaskId(scanTask.getScanTaskId());
                    if(columnNameAndElementId.length>0){
                        for(int i=0;i<columnNameAndElementId.length;i++){
                            ScanColRelational scr = new ScanColRelational();
                            scr.setElementId(columnNameAndElementId[i].split("&")[0]);
                            scr.setColname(columnNameAndElementId[i].split("&")[1]);
                            scr.setId(UUIDUtil.getUUID());
                            scr.setCreationDate(new Date());
                            scr.setCreatedBy(scanTask.getLastUpdatedBy());
                            scr.setLastUpdateDate(new Date());
                            scr.setLastUpdatedBy(scanTask.getLastUpdatedBy());
                            scr.setScanTaskId(scanTask.getScanTaskId());
                            Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(scanTask.getTemplateId(),columnNameAndElementId[i].split("&")[0]);
                            String securityRuleId = map.get("securityRuleId");
                            scr.setSecurityRuleId(securityRuleId);
                            scanColRelationalMapper.insertSelective(scr);
                            scr = null;
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                return 0;
            }
            return num;
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("修改扫描任务失败"+e.getMessage());
            return -1;
        }
    }

    //删除扫描配置
    @Override
    @Transactional
    public int delScanConfig(String scanTaskId) {
        try {
            ScanSyncTask scanTask = scanSyncTaskMapper.selectByPrimaryKey(scanTaskId);
            if("2".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描,删除scanTaskId对应的所有表
                scanTaskTablesMapper.deleteByScanTaskId(scanTaskId);
            }
            scanSyncResultsMapper.deleteByTaskId(scanTaskId);
            int num = scanSyncTaskMapper.deleteByPrimaryKey(scanTaskId);
            return num;
        } catch (Exception e) {
            logger.error("删除扫描任务失败"+e.getMessage());
            return -1;
        }
    }

    //查看扫描用户
    @Override
    public List<Map<String, String>> getScanUsersByscanTaskId(String scanTaskId) {
        String scanUser=scanSyncTaskMapper.getScanUsersByscanTaskId(scanTaskId);
        if(scanUser==null||"".equals(scanUser)){
            return null;
        }
        String[] scanUsers = scanUser.split(",");
        List<Map<String, String>> list=new ArrayList<Map<String,String>>();
        for (String user : scanUsers) {
            Map<String,String> map=new HashMap<String, String>();
            map.put("name",user);
            list.add(map);
        }
        return list;
    }

    //扫描结果回显
    @Override
    public List<SyncScanResultsBean> getScanConfResult(String scanTaskId, ScanResultsBean scanResultsBean,String onSortColumn,String onOrderColumn) {
        Date end=scanResultsBean.getEndDate();
        if(end!=null){
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String endDate = formatter.format(end);
            String[] split = endDate.split(" ");
            ParsePosition pos = new ParsePosition(0);
            Date date = formatter.parse(split[0]+" 23:59:59", pos);
            scanResultsBean.setEndDate(date);
        }

      //  String sensitive = scanResultsBean.getSensitive();

        //sensitive = (sensitive==null || "".equals(sensitive.trim()))?"ALL":sensitive;

        //logger.info("扫描结果标识sensitive=："+sensitive);

        List<SyncScanResultsBean> lists=null;

         lists = scanSyncResultsMapper.getScanConfResultSort(scanTaskId,scanResultsBean,onSortColumn,onOrderColumn);

        return lists;
    }



    public List<Map<String,String>> querySecurityIdAndNameByTemplateId(String emplateId){
        List<SecurityRules> list =  securityRulesMapper.querySecurityIdAndNameByTemplateId(emplateId);
        if(list==null){
            return null;
        }
        List<Map<String,String>> listMap = new ArrayList<Map<String,String>>();
        for(SecurityRules s:list){
            Map<String,String> map=new HashMap<String,String>();
            map.put(s.getSecurityRuleId(),s.getSecurityRuleName());
            listMap.add(map);
            map=null;
        }
        return listMap;

    }
    public List<Map<String,String>> queryElementIdAndName(String templateId){
        List<ElementSearchDetails> list =  elementSearchDetailsMapper.queryElementIdAndName(templateId);
        if(list==null){
            return null;
        }
        List<Map<String,String>> listMap = new ArrayList<Map<String,String>>();
        for(ElementSearchDetails s:list){
            Map<String,String> map=new HashMap<String,String>();
            map.put(s.getElementId(),s.getElementName());
            listMap.add(map);
            map=null;
        }
        return listMap;
    }




    //删除及批量删除扫描结果
    @Override
    public int delScanResults(String ids) {
        try {
            String[] scanResultsIds = ids.split(",");
            int num=scanSyncResultsMapper.delScanResults(scanResultsIds);
            return num;
        } catch (Exception e) {
            logger.error("删除扫描结果错误"+e.getMessage());
            return -1;
        }
    }


    //根据模板id查询敏感信息id和敏感信息名称
    @Override
    public List<Map<String, String>> getElementsByTemplateId(String templateId) {
        List<Map<String,String>> lists=templateRelationMapper.getElementsByTemplateId(templateId);
        return lists;
    }

    //根据模板id,敏感信息id查询脱敏算法
    @Override
    public Map<String, String> getSecurityRuleIdByElementId(String templateId,
                                                            String elementId) {
        Map<String,String> map=templateRelationMapper.getSecurityRuleIdByElementId(templateId,elementId);
        return map;
    }

    /**
     * 更新扫描任务，更新扫描结果
     */
    @Transactional
    public int updateScanTaskAndResults(ScanTask scanTask,String scanTaskId,String scanResultsdata,String userId){
        int isSuccess = 1;
        scanTask.setScanTaskId(scanTaskId);
        scanTask.setScanWay(1);
        scanTask.setLastUpdateDate(new Date());
        List<Task> list = taskMapper.getTaskByScanTaskId(scanTaskId);
        if(list.size()!=0){
            return 2;
        }
        scanSyncResultsMapper.deleteByTaskId(scanTask.getScanTaskId());
        List<ScanResults> scanResultsList = new LinkedList<ScanResults>();
        if("".equals(scanResultsdata)||null==scanResultsdata){
            return 1;
        }
        String tabowners = "";
        String[] scanResultsdataArray = scanResultsdata.split(",");

        String sourceTargetId = scanTask.getSourceTargetId();

        //System.out.println(">>scanTask.getSourceTargetId()==:"+sourceTargetId);

        SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);

        String fileTableOwner = null;
        if(sourceTargetDef.getMediaType().equalsIgnoreCase("FILE")){
            fileTableOwner = sourceTargetDef.getFilePath();
        }

        for(int i=0;i<scanResultsdataArray.length;i++){
            ScanResults scanResults = new ScanResults();
            String[] scanResultsRow = scanResultsdataArray[i].split("&");

            //UUIDUtil生成的id
            scanResults.setScanResultsId(UUIDUtil.getUUID().toString());
            scanResults.setScanDate(new Date());
            scanResults.setCreationDate(new Date());
            //该方法传递进来的参数
            scanResults.setCreatedBy(userId);
            scanResults.setColumnName(scanResultsRow[2]);
            scanResults.setElementName(scanResultsRow[4]);
            scanResults.setElementId(scanResultsRow[3]);
            ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(scanResultsRow[3]);
            scanResults.setAttribute3(esd.getAttribute1());
            scanResults.setAttribute4(esd.getAttribute6());
            if(scanResultsRow[0].contains("\\")){
                scanResults.setTableName(scanResultsRow[0]+scanResultsRow[1].substring(scanResultsRow[1].lastIndexOf("\\")+1));
            }else if(scanResultsRow[0].contains("/")){
                scanResults.setTableName(scanResultsRow[0]+scanResultsRow[1].substring(scanResultsRow[1].lastIndexOf("/")+1));
            }else{
                scanResults.setTableName(scanResultsRow[1]);
            }
            //scanResults.setTableName(scanResultsRow[1]);
            scanResults.setTableOwner(null == fileTableOwner ? scanResultsRow[0]:fileTableOwner);
            if(!(tabowners.contains(scanResultsRow[0]))){
                tabowners += scanResultsRow[0]+",";
            }
            //要从前端获取
            Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(scanTask.getTemplateId(),scanResultsRow[3]);
            //if(map!=null){
            String securityRuleId = map.get("securityRuleId");
            //}
            scanResults.setSelectedAlgorithm(securityRuleId);
            scanResults.setMatchingType(1);


            //从扫描任务实体获得的属性
            scanResults.setScanTaskId(scanTask.getScanTaskId());
            scanResults.setScanWay(scanTask.getScanWay().toString());
            scanResults.setStatus(3);
            scanResultsList.add(scanResults);

        }
        scanTask.setTabowners(tabowners.substring(0, tabowners.lastIndexOf(",")));
        scanSyncTaskMapper.updateByPrimaryKeySelective(null);
        try{
          //  int count =scanSyncResultsMapper.batchAddScanResults(scanResultsList);
            int count = -1;
            if(count>0){
                isSuccess = 0;
            }

        }catch(Exception e){
            e.printStackTrace();
        }
        return isSuccess;
    }

    @Override
    /**
     * 批量删除成功返回true 否则false
     */
    @Transactional
    public boolean deleteScanTaskAndScanResults(String scanTaskIds) {
        boolean isSuccess = false;
        String[] scanTaskIdsArray= null;
        if(!scanTaskIds.contains(",")){
            scanTaskIdsArray =new String[]{scanTaskIds};
        }else{
            String subScanTaskIds = scanTaskIds.substring(0, scanTaskIds.lastIndexOf(","));
            scanTaskIdsArray = subScanTaskIds.split(",");
        }
        try{
            scanSyncTaskMapper.batchDeleteByScanTaskId(scanTaskIdsArray);
            scanSyncResultsMapper.batchDeleteByScanTaskIds(scanTaskIdsArray);
            isSuccess= true;
        }catch(Exception e){
            e.printStackTrace();
        }

        return isSuccess;
    }

    @Override
    public int updateScanResult(ScanResults scanResults) {
        return 0;
    }

    @Override
    public int updateScanResultBySample(ScanResults scanResults, String templateId) {
        return 0;
    }

    //更新扫描结果

    public int updateScanResult(ScanSyncResults scanResults) {
        try {
			/*ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(scanResults.getElementId());
			scanResults.setAttribute3(esd.getAttribute1());
			scanResults.setAttribute4(esd.getAttribute6());*/
            int num = scanSyncResultsMapper.updateByPrimaryKeySelective(scanResults);
            if(num==1){
                return num;
            }else{
                return 0;
            }
        } catch (Exception e) {
            logger.error("更新扫描结果失败"+e.getMessage());
            return -1;
        }
    }
    //通过样本更新扫描结果
    public int updateScanResultBySample(ScanSyncResults scanResults,String templateId)
    {return 1;}


    //表级样本获取列名
    @Override
    public String tableSampleView(String scanTaskId, String owner,
                                  String tableName)
    {return null;}


    //表级样本获取列名
    @Override
    public String tableSampleSensitiveView(String scanTaskId, String owner,
                                           String tableName) {
     //   List<String> list=scanSyncResultsMapper.tableSampleSensitiveView(scanTaskId,owner,tableName);
        List<String> list= null;
        if(null == list || list.size()<=0){
            return null;
        }
        String str = StringUtils.collectionToDelimitedString(list, ",");

        String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");

        if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
            str.replace("xml☆☆", "").replace("☆☆","");
        }


        return str;
    }


    /* (non-Javadoc)
     * @see com.zhhr.service.ScanService#selectByPrimaryKey(java.lang.String)
     */
    @Override
    public ScanSyncTask selectByPrimaryKey(String scanTaskId) {

        ScanSyncTask  scanTask = scanSyncTaskMapper.selectByPrimaryKey(scanTaskId);
        return scanTask;
    }

    //获取扫描结果
    @Override
    public List<ScanSyncResults> getScanResults(String scanTaskId) {
        List<ScanSyncResults> list=scanSyncResultsMapper.getScanResults(scanTaskId);
        return list;
    }

    @Override
    public JSONObject queryScanTaskAllInfo(String scanTaskId) {
        JSONObject jsonObject = new JSONObject();
        ScanSyncTask scanTask = scanSyncTaskMapper.selectByPrimaryKey(scanTaskId);
        //List<ScanResults> list = scanSyncResultsMapper.queryScanResultsInfo(scanTaskId);
        List<ScanResults> list = null;
        jsonObject.put("scanTask",scanTask);
        jsonObject.put("scanResultsList",list);
        return jsonObject;
    }

    @Override
    public int save(List<ScanResults> s) {

        return 0;
    }

    //通过taskId查询所有的扫描结果
    @Override
    public List<ScanResultsBean> getScanConfResultAll(String scanTaskId,String sensitive) {

        logger.info("导出数据标识sensitive=:"+sensitive);

       /* if("ALL".equals(sensitive)){
            return scanSyncResultsMapper.getScanConfResultAll(scanTaskId);
        }else{
            return scanSyncResultsMapper.getScanConfResultSensitive(scanTaskId);
        }*/
        return null;


    }

    //查询扫描结果(不分页)根据表拥有者,表名查询
    @Override
    public List<ScanResultsBean> getScanConfResultNoPage(String scanTaskId,
                                                         ScanResultsBean scanResultsBean) {
      //  List<ScanResultsBean> list=scanSyncResultsMapper.getScanConfResultNoPage(scanTaskId,scanResultsBean);
        List<ScanResultsBean> list=null;
        return list;
    }

    //更新扫描结果
    @Override
    public int saveTableSampleEdit(ScanResultsList scanResultsList, String templateId) {
        try {
            List<ScanResults> scanResults = scanResultsList.getScanResults();
            for (ScanResults scanResult : scanResults) {
                Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(templateId, scanResult.getElementId());
                String securityRuleId = map.get("securityRuleId");
                scanResult.setSelectedAlgorithm(securityRuleId);
            }
           // int num=scanSyncResultsMapper.saveTableSampleEdit(scanResults);
            int num=1;
            return num;
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("更新扫描结果失败"+e.getMessage());
            return -1;
        }

    }

    //列级样本查看
    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Override
    public DbLink getColumnSample(String scanTaskId, String sourceTargetId, String owner,
                                  String tableName, String colName) {
        DbLink dL=new DbLink();
        try {
            //根据sourceTargetId查看是文件还是数据库
            SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
            if(sourceTargetDef==null){
                dL.setCode("01");
                dL.setMessage("找不到对应的源");
                return dL;
            }
            Helper helper=new Helper();
            if("SFTP".equalsIgnoreCase(sourceTargetDef.getMediaType())){//文件
                //N无头文件有列名
                List<Map> list = helper.getSftpFileData(tableName, colName, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
                dL.setCode("00");
                dL.setList(list);
                return dL;
            }else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())&&"D".equals(sourceTargetDef.getFileHeader())){
                //Dump文件
                List<Map> list = helper.getDumpFileData( scanTaskId, sourceTargetDef,  owner,
                        tableName,  colName);
                dL.setCode("00");
                dL.setList(list);
                return dL;
            }else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())&&"J".equals(sourceTargetDef.getFileHeader())){
                //JSON文件
                //N无头文件有列名
                List<Map> list = helper.getJSONFileData(tableName, colName, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
                dL.setCode("00");
                dL.setList(list);
                return dL;
            }else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())){//文件
                //N无头文件有列名
                List<Map> list = helper.getFileData(tableName, colName, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
                dL.setCode("00");
                dL.setList(list);
                return dL;
            }else if("MongoDB".equalsIgnoreCase(sourceTargetDef.getDataBase())){//MongoDB 非关系型数据库，单独处理
                List<Map> list = helper.getMongoDBDataByTaskIdOwnerTabNameCol(scanTaskId,sourceTargetId,owner,tableName, colName, 10);
                dL.setCode("00");
                dL.setList(list);
                return dL;
            }else{//数据库
                String old_colName = colName;
                if(colName.indexOf("(XML字段，其中")>0){
                    //COL10（XML字段，其中Name节点）   xml☆☆COL10☆☆Name
                    colName = colName.replace("(XML字段，其中", "☆☆");
                    colName = colName.replace("节点)","");
                    colName = "xml☆☆"+colName;

                }

                // System.out.println(">>scanTaskId==:"+scanTaskId);
                List<Map> lists = helper.getDataByTaskIdOwnerTabNameCol(scanTaskId,sourceTargetId, owner, tableName, colName);

                List<Map> lists_new = new ArrayList<Map>();

                if(null != lists && lists.size()>=1){

                    for(Map map:lists){

                        //colName=colName.indexOf("☆☆")==-1?colName:("\""+colName.split("☆☆")[1]+"\"");

                        //System.out.println(colName+">>Map:"+ map.get(colName));

                        //COL10的敏感节点为fileloc

                        String xml = (null == map.get(colName)?"":(String)map.get(colName));

                        //if(colName.indexOf("xml☆☆")==0){
                        if(null != xml && xml.indexOf("<?xml")==0){
                            //	String xml_node = colName.split("☆☆")[2];

                            //System.out.println("xml==:"+xml);
                            //	System.out.println("xml_node==:"+xml_node);

                            //	System.out.println(colName+">>xml:"+ XmlUtils.getXmlNodeValue(xml,xml_node));

                            //	map.put(colName, XmlUtils.getXmlNodeValue(xml,xml_node));
                            //	map.put(colName, xml.replace("<","＜").replace(">","＞"));
                            //	map.put(colName, null!=xml?xml.replace("<","＜").replace(">","＞"):"");
                            //	map.put(old_colName, null!=xml?xml.replace("<","＜").replace(">","＞"):"");
                            //若字符串为xml进行格式化，页面美观展示
                            xml= XmlUtils.format(xml);
                            map.put(old_colName, null!=xml?xml.replace("<","&lt;").replace(">","&gt;"):"");
                        }
                        //	map.put(colName, XmlUtils.getXmlNodeValue((String)map.get(colName),colName));

                        lists_new.add(map);
                    }

                }


                dL.setCode("00");
                dL.setList(lists_new);
                //	dL.setList(lists);

                return dL;
            }
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("获取列级样本错误"+e.getMessage());
            dL.setCode("01");
            dL.setMessage("获取列级样本错误:"+e.getMessage());
            return dL;
        }
    }
    //获取样本(表级)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Override
    public DbLink getTableSample(String sourceTargetId, String owner,
                                 String tableName, String scanTaskId) {
        DbLink dL=new DbLink();

        String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");

        if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
            dL.setCode("01");
            dL.setMessage("数据库xml模式暂不支持表级样本,请点击列级样本查看!");
            return dL;

        }


        try {
            //获取列名
            //String columns = tableSampleView(scanTaskId,owner,tableName);
            String columns = tableSampleSensitiveView(scanTaskId,owner,tableName);

            if(null == columns){
                dL.setCode("01");//失败
                dL.setMessage("该表无敏感字段");
                return dL;
            }
            //根据sourceTargetId查看是文件还是数据库
            SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
            if(sourceTargetDef==null){
                dL.setCode("01");//失败
                dL.setMessage("找不到对应的源");
                return dL;
            }
            Helper helper=new Helper();
            if("SFTP".equalsIgnoreCase(sourceTargetDef.getMediaType())){//文件
                //N无头文件有列名
                List<Map> list = helper.getSftpFileData(tableName, columns, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
                dL.setCode("00");//成功
                dL.setList(list);
                return dL;
            }else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())&&sourceTargetDef.getFileHeader().equals("J")){
                //JSON文件
                List<Map> list = helper.getJSONFileData(tableName, columns, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
                dL.setCode("00");//成功
                dL.setList(list);
                return dL;
            }else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())){//文件
                //N无头文件有列名
                List<Map> list = helper.getFileData(tableName, columns, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
                dL.setCode("00");//成功
                dL.setList(list);
                return dL;
            }else if("MongoDB".equalsIgnoreCase(sourceTargetDef.getDataBase())){//MongoDB
                List<Map> list = helper.getMongoDBDataByTaskIdOwnerTabNameCol(scanTaskId,sourceTargetId,owner,tableName, columns, 10);
                dL.setCode("00");//成功
                dL.setList(list);
                return dL;
            }else{//数据库
                List<Map> lists = helper.getDataByOwnerTabNameCol(sourceTargetId, owner, tableName, columns,scanTaskId);
                String columnsArr []= columns.split(",");
                //没有数据放一个空列名
                if(lists.size()==0){
                    Map map = new HashMap();
                    for(int i=0;i<columnsArr.length;i++){
                        map.put(columnsArr[i], "");
                    }
                    lists.add(map);
                }
                dL.setCode("00");
                dL.setList(lists);
                return dL;
            }
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("获取表级样本错误"+e.getMessage());
            dL.setCode("01");
            dL.setMessage("获取表级样本错误:"+e.getMessage());
            return dL;
        }
    }
    /**
     * 所有查询列名
     * @param tableId
     * @return
     */
    private  String getColumns(String tableId){
        TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
        List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
        StringBuffer sb=new StringBuffer();
        sb.append("源/目标表,");
        String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
        for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {

            if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
                if(tableColumnsTask.getColumnName().indexOf("xml☆☆")==0){
                    continue;
                }
            }
            sb.append(tableColumnsTask.getColumnName()+",");
        }
        String columns = sb.toString();
        columns=columns.substring(0,columns.lastIndexOf(","));
        return columns;
    }
    //对比样本查看表级


    public JSONObject getTableContrastSample(String taskId, String tableId){
        JSONObject json = new JSONObject();
        //通过taskId 获取 scanTaskId
        Task task=taskMapper.selectByPrimaryKey(taskId);
        TableTask tableTask=tableTaskMapper.selectByPrimaryKey(tableId);
        //通过 scanTaskId,owner tableName 获取源的列名
        String columns =  getColumns(tableId);
        //通过 sourceTargetId 获取源的信息
        //根据sourceTargetId查看是文件还是数据库
        SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
        if(sourceTargetDef==null){
            //dL.setCode("01");//失败
            json.put("code",01);
            //dL.setMessage("获取表级对比样本找不到对应的源");
            json.put("message", "获取表级对比样本找不到对应的源");
            return json;
        }
        Helper helper=new Helper();
        // 判断文件还是数据库
        if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())){
            return json;
        }else{
            //数据库
            try {
                String columnsArr []= columns.split(",");
                String databaseType= DBUtils.getsourceTargeDefById(task.getSourceId()).getDataBase();
                String pkey=columnsArr[1];String unique_index="";String cols="";if(columns.contains(","))cols=columns.substring(columns.indexOf(",")+1);
                if(databaseType.equalsIgnoreCase("ORACLE")||databaseType.equalsIgnoreCase("MYSQL")||
                        databaseType.equalsIgnoreCase("SQLSERVER")||databaseType.equalsIgnoreCase("INFORMIX")||
                        databaseType.equalsIgnoreCase("SYBASE")||databaseType.equalsIgnoreCase("POSTGRESQL")){
                    pkey=tablePrimaryKeyExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
                    unique_index=tableUniqueIndexExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
                    //pkey unique_index重排
                    pkey=sortPkIndex(pkey,unique_index);
                }else if(databaseType.equalsIgnoreCase("DB2")){
                    pkey=tablePrimaryKeyExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
                    unique_index=tableUniqueIndexExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
                    if(unique_index.contains(",+"))unique_index=unique_index.replace(",+", ",");
                    if(unique_index.startsWith("+"))unique_index=unique_index.substring(1);
                    //pkey unique_index重排
                    pkey=sortPkIndex(pkey,unique_index);
                }
                //获取源的前三条语句
                List<LinkedHashMap<String,String>> sourceList = helper.getDataByOwnerTabNameColXML("source",task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId(),pkey,cols);
                //获取目标的前三条语句
                List<LinkedHashMap<String,String>> targetList = helper.getDataByOwnerTabNameColXML("target",task.getTargetId(), tableTask.getTargetTableOwner(),tableTask.getTargetTableName(),task.getScanTaskId(),pkey,cols);

                //拼结果数据
                LinkedHashMap<String,String> emptyRowMap=new LinkedHashMap<String,String>();
                for(String column:columnsArr){
                    emptyRowMap.put(column, "");
                }
                List<LinkedHashMap<String,String>> list =new ArrayList<LinkedHashMap<String,String>>();
                int tSize=targetList.size();
                for (int index = 0; index < sourceList.size(); index++) {

                    list.add(sourceList.get(index));
                    list.add(index<tSize?targetList.get(index):emptyRowMap);
                }
                // 构建title
                List<Map<String,String>> titleList=new ArrayList<Map<String,String>>();
                for(String column:columnsArr){
                    HashMap<String,String>  map=new HashMap<String,String>();

                    map.put("field", column.replace("\"", ""));
                    map.put("title", column.replace("\"", ""));
                    //map.put("formatter", "fDisplay");
                    titleList.add(map);
                }

                json.put("rows", list);
                json.put("title", titleList);
                json.put("total", list.size());
                return json;
            } catch (Exception e) {
                logger.error("获取表级对比样本错误"+e.getMessage());
                //dL.setCode("01");
                json.put("code", "01");
                //dL.setMessage("获取表级对比样本错误:"+e.getMessage());
                json.put("message", "获取表级对比样本错误");
                return json;
            }

        }
    }
    //根据扫描任务id查询是否存在脱敏任务
    @Override
    public Map<String,Integer> getTaskByscanTaskId(String scanTaskId) {
        int runningNum = scanSyncTaskMapper.getTaskByscanTaskIdAndStatus(scanTaskId);
        int num=taskMapper.getTaskByscanTaskId(scanTaskId);//查询存在脱敏任务中的数量
        Map<String,Integer> map=new HashMap<String, Integer>();
        map.put("count", num);
        map.put("runningNum", runningNum);
        return map;
    }

    //-------------------------------------------------- 2017-01-12 zxs add------------------------------------------------
    /**
     * zxs add 2017-01-12
     * @param userId
     * @param scanTaskBean
     * @return List<ScanTaskBean>
     * 查询手工配置的扫描任务的相关数据 用于初始化 manual_scan_configuration.jsp 的datagrid
     */

    public List<ScanTaskBean>  queryManualScanConfigInfo(String userId,ScanTaskBean scanTaskBean){
        Date end=scanTaskBean.getEndDate();
        if(end!=null){
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String endDate = formatter.format(end);
            String[] split = endDate.split(" ");
            ParsePosition pos = new ParsePosition(0);
            Date date = formatter.parse(split[0]+" 23:59:59", pos);
            scanTaskBean.setEndDate(date);
        }
        List<ScanTaskBean> scanTaskBeanList = scanSyncTaskMapper.queryManualScanConfigInfo(userId, scanTaskBean);
        return scanTaskBeanList;
    }
    public JSONObject loadDataBaseAndTemplate(String userId){
        JSONObject json = new JSONObject();
        json.put("template", scanTemplateMapper.getTemplate());
        json.put("dataBase", scanSyncTaskMapper.querySourceNameAndIdByUserId(userId));
        return json;
    }
    public JSONObject lookStatus(String scanTaskId){
        JSONObject json = new JSONObject();
        Map<String,String> map = scanSyncTaskMapper.lookStatus(scanTaskId);
        //$('#execeptionError').text(data.execeptionError);
        //$('#status').text(taskStatusMap.get(data.status));
        json.put("execeptionError", map.get("execeptionError"));
        json.put("status", map.get("statu"));
        //String a = map.get("progress");
        if(null==map.get("progress")){
            json.put("progress", "0");
        }else{
            json.put("progress", map.get("progress"));
        }

        return json;
    }
    //-----------------------------------------------zxs add end------------------------------------------------






    /*
     * 根据任务编号查询ScanTask
     */
    @Override
    public ScanSyncTask getScanTaskIdByScanNo(String scanNo) {

        return scanSyncTaskMapper.getScanTaskIdByScanNo(scanNo);
    }

    /*
     * 根据ScanTaskId获取模板ID
     */
    @Override
    public String getTemplateIdByTaskId(String scanTaskId) {

        return scanSyncTaskMapper.getTemplateIdByTaskId(scanTaskId);
    }

    @Override
    public JSONObject getScanedColumnAndTemplate(String scanTaskId,String templateId) {
        JSONObject json = new JSONObject();
        //data.elementIdAndName
        //data.columnsAndElementId
        //columnsAndElementId.column
        //columnsAndElementId.elementId
        json.put("elementIdAndName", templateRelationMapper.getElementsByTemplateId(templateId));
        json.put("columnsAndElementId", scanColRelationalMapper.getScanedColumnAndElementId(scanTaskId));
        return json;
    }

    //校验脱敏对象是否为空
    @Override
    public boolean checkTableOwner(ScanSyncTask scanTask) {
        SourceTargetDef sourceTarget = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
        if("HDFS".equalsIgnoreCase(sourceTarget.getMediaType()) ||"FILE".equalsIgnoreCase(sourceTarget.getMediaType()) || "SFTP".equalsIgnoreCase(sourceTarget.getMediaType())){//文件
            return false;
        }else{//库
            if(scanTask.getTabowners()==null){//未选择脱敏对象
                return true;
            }else{
                return false;
            }
        }
    }

    /**老项目转移到新项目
     * @param sourceId 源id
     * @param templateId 模板id
     * @param kb_id 老项目kb_id
     * @return true 插入数据成功 false 插入数据失败
     */
    @Transactional
    public boolean oldToNew(String sourceId,String templateId,String kb_id,String userId){
        //创建老项目链接
        Connection conn =null;
        Statement stat=null;
        ResultSet rs=null;
        try {
            if(kb_id.startsWith(",")){
                kb_id=kb_id.substring(1);
            }
            conn = JdbcUtil.getConnection();
            String getTableOwnersSql="SELECT distinct TABLE_OWNER FROM hd_SECURITY_RULE_ASSIGNMENT_CV "+
                    " WHERE kb_id in ("+kb_id+") and table_owner!='OS-FILE'";
            stat=conn.createStatement();
            logger.info(">>getTableOwnersSql==:"+getTableOwnersSql);

            rs = stat.executeQuery(getTableOwnersSql);
            String tableOwners="";
            while(rs.next()){
                tableOwners +=rs.getString("TABLE_OWNER")+",";
            }
            logger.info(">>tableOwners==:"+tableOwners);

            if(null == tableOwners || "".equals(tableOwners)){

            }else{
                tableOwners=tableOwners.substring(0, (tableOwners.length()-1));
            }

            //创建扫描任务对象
            ScanTask scanTask=new ScanTask();
            scanTask.setScanTaskId(UUIDUtil.getUUID());
            scanTask.setScanTaskName("AUTO_NAME_"+System.currentTimeMillis());
            scanTask.setSourceTargetId(sourceId);
            scanTask.setTemplateId(templateId);
            scanTask.setConfigWay(2);
            scanTask.setScanWay(1);
            scanTask.setScanType(1);
            scanTask.setBusinessType(1);
            scanTask.setThreadCount(1);
            scanTask.setCreatedBy(userId);
            scanTask.setCreationDate(new Date());
            scanTask.setStatus(3);
            scanTask.setStartDate(new Date());
            scanTask.setEndDate(new Date());
            scanTask.setSumTotal(1);
            scanTask.setCompleteTotal(1);
            scanTask.setTabowners(tableOwners);
            scanTask.setScanCount(100);
            scanTask.setScanNumber(40);
            ConnectionBroker connectionbroker=new ConnectionBroker();
            scanTask.setScanNo(connectionbroker.getSequence("HD_SCAN_TASK", 0)+"");
            scanTask.setScanRate(40);
            scanTask.setDescription("OLD");
            //插入扫描任务
            scanSyncTaskMapper.insertSelective(null);
            //创建扫描结果对象
            String getResultSql="SELECT distinct TABLE_OWNER,TABLE_NAME,COLUMN_NAME,SECURITY_RULE_ACTUAL_NAME FROM hd_SECURITY_RULE_ASSIGNMENT_CV "+
                    " WHERE kb_id in ("+kb_id+") and table_owner!='OS-FILE'";

            logger.info("获取旧系统脱敏授权信息getResultSql==:"+getResultSql);
            rs = stat.executeQuery(getResultSql);

            StringBuffer logger_sql = new StringBuffer();

            logger_sql.append("select ele.ELEMENT_ID ele_id,ele.ELEMENT_NAME ele_name from hd_template_relation tempRela ,hd_element_search_details ele");
            logger_sql.append("where tempRela.ELEMENT_ID=ele.ELEMENT_ID and tempRela.TEMPLATE_ID=#{templateId} and SECURITY_RULE_ID=#{securityRuleId} limit 1");

            logger.info("根据模板id和算法id查询敏感id  SQL==:"+logger_sql);

            while(rs.next()){
                ScanSyncResults scanResults = new ScanSyncResults();
                scanResults.setScanResultsId(UUIDUtil.getUUID());
                scanResults.setScanTaskId(scanTask.getScanTaskId());
                scanResults.setSchema(rs.getString("TABLE_OWNER"));
                scanResults.setTablename(rs.getString("TABLE_NAME"));
                scanResults.setColname(rs.getString("COLUMN_NAME"));
                //根据算法名称,查询算法id

                String SECURITY_RULE_ACTUAL_NAME = rs.getString("SECURITY_RULE_ACTUAL_NAME");
                logger.info("算法名称==:["+SECURITY_RULE_ACTUAL_NAME+"]");
                String securityRuleId = securityRulesMapper.querySecurityRulesIdByClassName(SECURITY_RULE_ACTUAL_NAME);
                logger.info("算法ID==:["+securityRuleId+"]");

                if(null==securityRuleId){
                    logger.error("根据算法名称,查询算法id结果为空直接跳过!!!!");
                    continue;
                }

               // scanResults.setSelectedAlgorithm(securityRuleId);

                logger.info("模板id_templateId=:"+templateId+"|算法id_securityRuleId=:"+securityRuleId);


                //根据模板id和算法id查询敏感id
                Map<String, String> map = templateRelationMapper.getElementinfoByElementIdAndSecurityId(templateId, securityRuleId);


                if(null==map){
                    logger.error("根据模板id和算法id查询敏感id结果为空直接跳过!!!!");
                    continue;
                }

                //	map
               // scanResults.setElementId(map.get("ele_id"));
               // scanResults.setElementName(map.get("ele_name"));
              //  scanResults.setScanDate(new Date());
              //  scanResults.setStatus(3);
             //   scanResults.setScanWay(1+"");
              //  scanResults.setMatchingType(1);
                scanResults.setCreatedBy(userId);
                scanResults.setCreationDate(new Date());
                scanResults.setDescription("OLD");
                scanSyncResultsMapper.insertSelective(scanResults);
            }
            return true;
        } catch (Exception e) {
            logger.error("插入扫描配置和扫描结果出错========="+e.getMessage());
            e.printStackTrace();
        }finally{
            try {
                if(null!=conn){
                    conn.close();
                    conn=null;
                }
                if(null!=stat){
                    stat.close();
                    stat=null;
                }
                if(null!=rs){
                    rs.close();
                    rs=null;
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return false;
    }



    /**
     * 获取源描述OLD
     * @return
     */
    public List<Map<String,String>> getOldSourceList(String userId){
        return sourceTargetDefMapper.getOldSourceList(userId);
    }

    /**
     * 获取KB
     * @return
     */
    public List<Map<String,String>> getKB(){
        List<Map<String,String>> list = new ArrayList<Map<String,String>>();
        try {
            Connection conn = JdbcUtil.getConnection();
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("select KB_ID,KB_NAME from HD_KB");
            while(rs.next()){
                Map<String,String> map= new HashMap<String,String>();
                String kbId = rs.getString(1);
                String kbName = rs.getString(2);
                map.put("kbId", kbId);
                map.put("kbName", kbName);
                list.add(map);
            }
        } catch (Exception e) {
            //handle exception
            e.printStackTrace();
        }
        return list;
    }

    @SuppressWarnings("rawtypes")
    @Override
    public Map restartTask(Users user, String scanTaskId,String realPath) {
        Map<String, Object> retMap = new HashMap<String, Object>();
        logger.info("扫描任务开始：：scanTaskId:::" + scanTaskId );

        ScanSyncTask scanTask = null;// 任务信息
        SourceTargetDef sourceTargetDef = null;// 源数据库信息信息

        scanTask = scanSyncTaskMapper.selectByPrimaryKey(scanTaskId);

        if (null == scanTask) {
            logger.error("retCode=9991;retMessage=任务信息获取为空！！");
            retMap.put("retCode", "9991");
            retMap.put("retMessage", "任务信息获取为空");
            return retMap;

        }
        logger.debug("扫描任务：源目标ID：scanTask.getSourceTargetId()=:"+ scanTask.getSourceTargetId());

        sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());

        if (null == sourceTargetDef) {
            logger.error("retCode=9990;retMessage=源数据库信息获取为空！！");
            retMap.put("retCode", "9990");
            retMap.put("retMessage", "源数据库信息获取为空！！");
            return retMap;

        }

        String media_type = sourceTargetDef.getMediaType();// DB数据库；FILE文件
        String data_base = sourceTargetDef.getDataBase();// 数据库类型:ORACLE；DB2；MYSQL；SERVERSQL；GBASE；

        if (null == media_type || media_type.trim().equals("")) {
            logger.error("扫描任务失败retCode=9990；retMessage=介质类型为空media_type=：["
                    + media_type + "]");
            retMap.put("retCode", "9990");
            retMap.put("retMessage", "扫描任务启动失败:介质类型为空");
            return retMap;
        }

        if (media_type.trim().equals("DB")
                && (null == data_base || data_base.trim().equals(""))) {
            logger.error("扫描任务失败retCode=9989；retMessage=数据库类型为空data_base=：["
                    + data_base + "]");
            retMap.put("retCode", "9989");
            retMap.put("retMessage", "扫描任务启动失败");
            return retMap;
        }
        @SuppressWarnings("unused")
        TaskMsg msg = new TaskMsg();
        try {
            msg = ScanTaskManager.restartTask(null, user, sourceTargetDef,realPath);
        } catch (Exception e1) {
            e1.printStackTrace();
        }

        logger.info("retCode=0000;retMessage=扫描任务启动成功");
        retMap.put("retCode", "0000");
        retMap.put("retMessage", "扫描任务启动成功");
        return retMap;
    }

    //校验文件夹下是否有文件
    @Override
    public boolean isFileExist(String sourceId) {
        SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceId);


        if("SFTP".equals(sourceTargetDef.getMediaType())){

        }else if("HDFS".equals(sourceTargetDef.getMediaType())){


        }else{
            Helper helper=new Helper();
            try{
                List<String> list = helper.getFiles(sourceTargetDef);
                if(null==list){
                    return false;
                }
            }catch(Exception e){
                e.printStackTrace();
                return false;
            }

        }


        return true;
    }

    /**
     * 读取MultipartFile内容
     * 获取模板名称，敏感信息
     * 校验二者二元库中是否存在
     * @param uploadfile
     * @return
     */
    @SuppressWarnings("rawtypes")
    private String checkSecurityRuleIdByElementIdAndTemplateId(Users user, MultipartFile uploadfile){
        StringBuilder errorElementName = new StringBuilder();
        try {
            Map<String, List<Map>> sheetMap = ExcelUtil.readExcel(uploadfile);
            //获取sheet页 (一个sheet页对应一个同一个源的数据)
            Set<String> keySet = sheetMap.keySet();
            for (String key : keySet) {
                //获取sheet页数据
                List<Map> list = sheetMap.get(key);
                //循环遍历list获取每一行数据
                String templateId = "";
                String templateName = "";
                int index = 0;
                for (Map map : list) {
                    index++;
                    templateName = (String) map.get("模板");
                    //根据模板名称查询模板ID
                    List<ScanTemplate> list2 = scanTemplateMapper.queryByTemplateName(templateName);
                    if(list2 != null && list2.size()>0){
                        ScanTemplate scanTemplate = list2.get(0);
                        templateId = scanTemplate.getTemplateId();
                    }else{
                        errorElementName.append("sheet '").append(key).append("' 中第 ").append(index).append(" 行模板  '").append(templateName).append("' 二元库中不存在;");
                    }
                    String sName = (String) map.get("源名称");
                    String tempName = (String) map.get("模板");
                    String colName = (String) map.get("列名");
                    String owner = (String) map.get("用户");
                    String tableName = (String) map.get("表名");
                    String elementName = (String) map.get("敏感信息");
                    if(sName != null && !"".equals(sName) &&tempName != null && !"".equals(tempName) && colName != null && !"".equals(colName) &&
                            owner != null && !"".equals(owner) &&tableName != null && !"".equals(tableName) &&elementName != null && !"".equals(elementName)){
                        String elementId = elementSearchDetailsMapper.getElementIdByName(elementName.trim());
                        if(elementId == null || "".equals(elementId)){
                            errorElementName.append("sheet '").append(key).append("' 中第 ").append(index).append(" 行敏感信息  '").append(elementName).append("' 二元库中不存在;");
                        }else{
                            Map<String, String> map2 = templateRelationMapper.getSecurityRuleIdByElementId(templateId, elementId);
                            if(map2 == null){
                                errorElementName.append("sheet '").append(key).append("' 中第 ").append(index).append(" 行敏感信息  '").append(elementName).append("' 模板中不存在;");
                            }
                        }
                    }
                }
            }
        }catch(Exception e){
            e.printStackTrace();
        }


        return errorElementName.toString();
    }
    /*
     * lgw
     * 导入脱敏授权
     */
    @SuppressWarnings("rawtypes")
    @Override
    public String importExcel(Users user, MultipartFile uploadfile)
    {return null;}

    /**
     * lgw
     * 导入脱敏授权失败后清除导入成功的数据
     */
    public void clearData(Map<String,String> mapSheet){

        Set<String> keySet2 = mapSheet.keySet();
        for(String key2:keySet2){
            String stId = mapSheet.get(key2);
            try {
                scanSyncResultsMapper.deleteByTaskId(stId);
                scanSyncTaskMapper.deleteByPrimaryKey(stId);
            } catch (Exception e) {
                logger.info("[ScanServiceImpl.java] importExcel() 导入文件异常,清除导入的数据");
                e.printStackTrace();
            }
        }
    }

    /**
     * lgw
     * Excel导入成功更新任务状态
     */
    @Override
    public void updateStatusByPrimaryKey(ScanSyncTask scanTask) {
        scanSyncTaskMapper.updateByPrimaryKeySelective(scanTask);
    }


    /**
     * 获得所有算法id和name
     */
    @Override
    public List<Map<String, String>> getAllAlgorithmIdAndName() {
        List<Map<String, String>> list = securityRulesMapper.getSecurityRuleIdAndName();
        return list;
    }

    /**
     * 查询源的类型（文件或数据库）
     * @param dataSourceId
     * @return
     */
    @Override
    public String isFileOrDataBase(String dataSourceId) {
        String  isFileOrDatabase = sourceTargetDefMapper.isFileOrDatabase(dataSourceId);
        return isFileOrDatabase;
    }

    @Override
    public List<ScanResultConfErrorInfBean> getScanConfErrorInfoResult(
            String scanTaskId,
            ScanResultConfErrorInfBean scanResultConfErrorInfBean,
            String onSortColumn,
            String onOrderColumn) {
        Date end=scanResultConfErrorInfBean.getLastUpdateDate();
        if(end!=null){
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String endDate = formatter.format(end);
            String[] split = endDate.split(" ");
            ParsePosition pos = new ParsePosition(0);
            Date date = formatter.parse(split[0]+" 23:59:59", pos);
            scanResultConfErrorInfBean.setLastUpdateDate(date);
        }
        List<ScanResultConfErrorInfBean> lists=scanTaskErrorInfMapper.getScanConfErrorInfResultSort(scanTaskId,scanResultConfErrorInfBean,onSortColumn,onOrderColumn);
        return lists;
    }

    /**
     * 针对按表扫描,插入要扫描的表
     */
    @Override
    public ScanSyncTask addScanTables(ScanSyncTask scanTask, String scanResultsdata) {
        if(null != scanResultsdata && !"".equalsIgnoreCase(scanResultsdata)){
            List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();
            String[] datas = scanResultsdata.split(",");
            //要扫描的表用户
            Set<String> owners = new HashSet<String>();
            for (String data : datas) {//要扫描的表和表用户
                ScanTaskTables scanTaskTable = new ScanTaskTables();
                scanTaskTable.setId(UUIDUtil.getUUID());
                scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
                String[] ownerAndName = data.split("&",-1);
                scanTaskTable.setTabowner(ownerAndName[0]);
                scanTaskTable.setTablename(ownerAndName[1]);
                owners.add(ownerAndName[0]);
                scanTaskTables.add(scanTaskTable);
            }
            scanTaskTablesMapper.insertTableOwners(scanTaskTables);
            //将表用户转换为String
            String owner = "";
            for (String tabOwner : owners) {
                owner +=tabOwner+ ",";
            }
            scanTask.setTabowners(owner.substring(0, owner.lastIndexOf(",")));
        }
        return scanTask;
    }

    /**
     * 查询要扫描的表
     */
    @Override
    public List<String> queryScanTables(String scanTaskId) {
        List<ScanTaskTables> scanTaskTables = scanTaskTablesMapper.queryScanTables(scanTaskId);
        List<String> tables = new ArrayList<String>();
        String table = "";
        for (ScanTaskTables scanTaskTable : scanTaskTables) {
            table = scanTaskTable.getTabowner()+"&"+scanTaskTable.getTablename();
            tables.add(table);
        }
        return tables;
    }

    /**
     * 修改扫描的表
     */
    @Override
    @Transactional
    public ScanSyncTask editScanTables(ScanSyncTask scanTask, String scanResultsdata) {
        //删除原扫描任务下的所有的表
        scanTaskTablesMapper.deleteByScanTaskId(scanTask.getScanTaskId());
        //插入新的要扫描的表
        if(null != scanResultsdata && !"".equalsIgnoreCase(scanResultsdata)){
            List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();
            String[] datas = scanResultsdata.split(",");
            //要扫描的表用户
            Set<String> owners = new HashSet<String>();
            for (String data : datas) {//要扫描的表和表用户
                ScanTaskTables scanTaskTable = new ScanTaskTables();
                scanTaskTable.setId(UUIDUtil.getUUID());
                scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
                String[] ownerAndName = data.split("&",-1);
                scanTaskTable.setTabowner(ownerAndName[0]);
                scanTaskTable.setTablename(ownerAndName[1]);
                owners.add(ownerAndName[0]);
                scanTaskTables.add(scanTaskTable);
            }
            scanTaskTablesMapper.insertTableOwners(scanTaskTables);
            //将表用户转换为String
            String owner = "";
            for (String tabOwner : owners) {
                owner +=tabOwner+ ",";
            }
            scanTask.setTabowners(owner.substring(0, owner.lastIndexOf(",")));
        }
        return scanTask;
    }

    /**checkTableOwner
     * 根据上传文件添加扫描信息
     */
    @Override
    public String addScanTablesByFile(ScanSyncTask scanTask, MultipartFile file) {
        InputStream is = null;
        Reader isr = null;
        BufferedReader reader = null;
        List<String> tables = new ArrayList<String>();
        if(null == file){
            return "导入文件不能为空!";
        }

        String fileName = file.getOriginalFilename();

        if(null == fileName || fileName.trim().equals("")){
            return "导入文件不能为空!";
        }

        try {
            if(fileName.endsWith(".xlsx")){//excel格式
                XSSFWorkbook xwb = new XSSFWorkbook(file.getInputStream());
                // 获取第一个sheet页
                XSSFSheet sheet = xwb.getSheetAt(0);
                // 获取最后一行行数
                int rowNum = sheet.getLastRowNum()+1;
                if(rowNum>1){
                    //获取模板里面所有的敏感名称
                    List<String> elementNames = elementSearchDetailsMapper.selectElementNameByTemplateId(scanTask.getTemplateId());
                    List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();
                    int cellTypeSheet = 0;
                    // excel表中第一列有为空的行,停止读取excel文件
                    String msg = "";
                    for (int i = 1; i < rowNum; i++) {
                        if(sheet.getRow(i).getCell(0).getCellType()== XSSFCell.CELL_TYPE_NUMERIC){

                        }else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
                                || sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {

                            break;
                        }
                        ScanTaskTables scanTaskTable = new ScanTaskTables();
                        scanTaskTable.setId(UUIDUtil.getUUID());
                        scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
                        scanTaskTable.setAttribute4("xml");
                        //获取XML标签名
                        String s0 = null;
                        cellTypeSheet = sheet.getRow(i).getCell(0).getCellType();
                        if (cellTypeSheet == XSSFCell.CELL_TYPE_STRING) {
                            s0 = sheet.getRow(i).getCell(0).getStringCellValue();
                            scanTaskTable.setAttribute2(s0);
                            scanTaskTable.setTabowner(s0);
                        } else if (cellTypeSheet == XSSFCell.CELL_TYPE_BLANK) {
                            msg +="第"+(i+1)+"行A列不能为空;";
                        } else {
                            msg +="第"+(i+1)+"行A列格式不正确;";
                        }

                        //获取敏感项名称
                        String s1 = null;
                        cellTypeSheet = sheet.getRow(i).getCell(1).getCellType();
                        if (cellTypeSheet == XSSFCell.CELL_TYPE_STRING) {
                            s1 = sheet.getRow(i).getCell(1).getStringCellValue();
                            if(!elementNames.contains(s1.trim())){
                                //模板不包含该敏感项
                                msg+="第"+(i+1)+"行B列敏感项不在该模板中;";
                            }else{
                                //获取敏感id和算法id
                                List<Map<String,String>> ids = templateRelationMapper.getSecurityIdAndEleId(scanTask.getTemplateId(),s1);
                                if(ids.size()>1){
                                    msg+="第"+(i+1)+"行B列敏感项名称不唯一;";
                                }else{
                                    scanTaskTable.setAttribute5(ids.get(0).get("eleId"));
                                    scanTaskTable.setAttribute6(ids.get(0).get("securityId"));
                                    scanTaskTable.setAttribute3(s1);
                                    scanTaskTable.setTablename(s1);
                                }

                            }
                        } else if (cellTypeSheet == XSSFCell.CELL_TYPE_BLANK) {
                            msg += "第"+(i+1)+"行B列不能为空;";
                        } else {
                            msg += "第"+(i+1)+"行B列格式不正确;";
                        }
                        scanTaskTables.add(scanTaskTable);
                    }

                    if("".equals(msg) || null == msg){//导入数据库
                        scanTaskTablesMapper.insertExcelDatas(scanTaskTables);
                        scanTask.setTabowners("");
                        return null;
                    }else{//前台提示错误
                        return msg;
                    }
                }else{
                    return "文件内容为空!";
                }
            }else{//文本格式
                is=file.getInputStream();
                isr = new InputStreamReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
                reader = new BufferedReader(isr);
                String line = null;
                List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();//装入要扫描的表信息
                Set<String> owners = new HashSet<String>();//装填要扫描的用户
                String separator = "\\|";
                Helper helper = new Helper();
                List<String> rOwners = helper.checkOwners(scanTask.getSourceTargetId());//获取当前源下的所有用户
                while((line = reader.readLine())!=null){
                    if(null != line && !"".equalsIgnoreCase(line)){
                        String[] datas = line.split(separator,-1);
                        String owner = datas[1];
                        if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
                            owner = owner.replace("\"", "");
                        }
                        if("".equals(owner)){
                            return "用户不能为空!";
                        }
                        if(!rOwners.contains(owner)){
                            return "源下无该用户 :"+owner;
                        }
                        String table = datas[2];
                        if(table.startsWith("\"") && table.endsWith("\"")){
                            table = table.replace("\"", "");
                        }
                        if("".equals(table)){
                            return "表名不能为空!";
                        }
                        //判断用户下是否存在该表
                        List<String> tabs = helper.getTabsByOwner(scanTask.getSourceTargetId(),owner);
                        if(!tabs.contains(table)){
                            return "用户下无该表:"+table;
                        }
                        if(tables.contains(owner+"."+table)){
                            return owner+"."+table+"表重复!";
                        }
                        tables.add(owner+"."+table);
                        //要扫描的表用户
                        ScanTaskTables scanTaskTable = new ScanTaskTables();
                        scanTaskTable.setId(UUIDUtil.getUUID());
                        scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
                        scanTaskTable.setTabowner(owner);
                        scanTaskTable.setTablename(table);
                        scanTaskTable.setAttribute4("txt");
                        owners.add(owner);
                        scanTaskTables.add(scanTaskTable);
                    }
                }


                //gp 返回分区表对应的主表，
                SourceTargetDef std = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
                if("GREENPLUM".equalsIgnoreCase(std.getDataBase())){
                    // GP 通过分区表得到主表
                    scanTaskTables = GPUtils.getMainTables(std,scanTaskTables);
                }

                scanTaskTablesMapper.insertTableOwners(scanTaskTables);
                //将表用户转换为String
                String owner = "";
                for (String tabOwner : owners) {
                    owner +=tabOwner+ ",";
                }
                scanTask.setTabowners(owner.substring(0, owner.lastIndexOf(",")));
                return null;
            }
        } catch (Exception e) {
            logger.error("文件读取失败:"+e.getMessage());
            e.printStackTrace();
            return "文件读取失败:"+com.core.utils.StringUtils.getRetMessage(e.getMessage(), 300);
        }finally{
            try {
                if(null != reader){
                    reader.close();
                    reader = null;
                }
                if(null != is){
                    is.close();
                    is = null;
                }
                if(null != isr){
                    isr.close();
                    isr = null;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 根据上传文件修改要扫描的文件信息
     * @param scanTask
     * @param file
     * @return
     */
    @Override
    @Transactional
    public String editScanTablesByFile(ScanSyncTask scanTask, MultipartFile file) {
        //删除原扫描任务下的所有的表

        InputStream is = null;
        Reader isr = null;
        BufferedReader reader = null;
        String fileName = file.getOriginalFilename();

        if(null == fileName || fileName.trim().equals("")){
            return "导入文件不能为空!";
        }

        if("".equals(fileName.trim())){
            scanTask.setTabowners(null);
            return null;
        }
        scanTaskTablesMapper.deleteByScanTaskId(scanTask.getScanTaskId());
        try {
            if(fileName.endsWith(".xlsx")){//excel格式
                XSSFWorkbook xwb = new XSSFWorkbook(file.getInputStream());
                // 获取第一个sheet页
                XSSFSheet sheet = xwb.getSheetAt(0);
                // 获取最后一行行数
                int rowNum = sheet.getLastRowNum()+1;
                if(rowNum>1){
                    //获取模板里面所有的敏感名称
                    List<String> elementNames = elementSearchDetailsMapper.selectElementNameByTemplateId(scanTask.getTemplateId());
                    List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();
                    int cellTypeSheet = 0;
                    // excel表中第一列有为空的行,停止读取excel文件
                    String msg = "";
                    for (int i = 1; i < rowNum; i++) {
                        if(sheet.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){

                        }else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
                                || sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {

                            break;
                        }
                        ScanTaskTables scanTaskTable = new ScanTaskTables();
                        scanTaskTable.setId(UUIDUtil.getUUID());
                        scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
                        scanTaskTable.setAttribute4("xml");
                        //获取XML标签名
                        String s0 = null;
                        cellTypeSheet = sheet.getRow(i).getCell(0).getCellType();
                        if (cellTypeSheet == XSSFCell.CELL_TYPE_STRING) {
                            s0 = sheet.getRow(i).getCell(0).getStringCellValue();
                            scanTaskTable.setAttribute2(s0);
                            scanTaskTable.setTabowner(s0);
                        } else if (cellTypeSheet == XSSFCell.CELL_TYPE_BLANK) {
                            msg +="第"+(i+1)+"行A列不能为空;";
                        } else {
                            msg +="第"+(i+1)+"行A列格式不正确;";
                        }

                        //获取敏感项名称
                        String s1 = null;
                        cellTypeSheet = sheet.getRow(i).getCell(1).getCellType();
                        if (cellTypeSheet == XSSFCell.CELL_TYPE_STRING) {
                            s1 = sheet.getRow(i).getCell(1).getStringCellValue();
                            if(!elementNames.contains(s1.trim())){
                                //模板不包含该敏感项
                                msg+="第"+(i+1)+"行B列敏感项不在该模板中;";
                            }else{
                                //获取敏感id和算法id
                                List<Map<String,String>> ids = templateRelationMapper.getSecurityIdAndEleId(scanTask.getTemplateId(),s1);
                                if(ids.size()>1){
                                    msg+="第"+(i+1)+"行B列敏感项名称不唯一;";
                                }else{
                                    scanTaskTable.setAttribute5(ids.get(0).get("eleId"));
                                    scanTaskTable.setAttribute6(ids.get(0).get("securityId"));
                                    scanTaskTable.setAttribute3(s1);
                                    scanTaskTable.setTablename(s1);
                                }

                            }
                        } else if (cellTypeSheet == XSSFCell.CELL_TYPE_BLANK) {
                            msg += "第"+(i+1)+"行B列不能为空;";
                        } else {
                            msg += "第"+(i+1)+"行B列格式不正确;";
                        }
                        scanTaskTables.add(scanTaskTable);
                    }

                    if("".equals(msg) || null == msg){//导入数据库
                        scanTaskTablesMapper.insertExcelDatas(scanTaskTables);
                        scanTask.setTabowners("");
                        return null;
                    }else{//前台提示错误
                        return msg;
                    }
                }else{
                    return "文件内容为空!";
                }
            }else{//文本格式
                is=file.getInputStream();
                isr = new InputStreamReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
                reader = new BufferedReader(isr);
                String line = null;
                List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();//装入要扫描的表信息
                Set<String> owners = new HashSet<String>();//装填要扫描的用户
                String separator = "\\|";
                Helper helper = new Helper();
                List<String> rOwners = helper.checkOwners(scanTask.getSourceTargetId());//获取当前源下的所有用户
                List<String> tables = new ArrayList<String>();
                //gp 返回分区表对应的主表，
                SourceTargetDef std = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
                while((line = reader.readLine())!=null){
                    if(null != line && !"".equalsIgnoreCase(line)){
                        String[] datas = line.split(separator,-1);
                        String owner = datas[1];
                        if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
                            owner = owner.replace("\"", "");
                        }
                        if("".equals(owner)){
                            return "用户不能为空!";
                        }
                        if(!rOwners.contains(owner)){
                            return "源下无该用户 :"+owner;
                        }
                        String table = datas[2];
                        if(table.startsWith("\"") && table.endsWith("\"")){
                            table = table.replace("\"", "");
                        }
                        if("".equals(table)){
                            return "表名不能为空!";
                        }
                        //判断用户下是否存在该表
                        List<String> tabs = helper.getTabsByOwner(scanTask.getSourceTargetId(),owner);
                        if(!tabs.contains(table)){
                            return "用户下无该表:"+table;
                        }
                        if(tables.contains(owner+"."+table)){
                            return owner+"."+table+"表重复!";
                        }
                        tables.add(owner+"."+table);
                        //要扫描的表用户
                        ScanTaskTables scanTaskTable = new ScanTaskTables();
                        scanTaskTable.setId(UUIDUtil.getUUID());
                        scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
                        scanTaskTable.setTabowner(owner);
                        scanTaskTable.setTablename(table);
                        owners.add(owner);
                        scanTaskTables.add(scanTaskTable);
                    }
                }
                if("GREENPLUM".equalsIgnoreCase(std.getDataBase())){
                    //GP 通过分区表得到主表
                    scanTaskTables = GPUtils.getMainTables(std,scanTaskTables);
                }
                scanTaskTablesMapper.insertTableOwners(scanTaskTables);
                //将表用户转换为String
                String owner = "";
                for (String tabOwner : owners) {
                    owner +=tabOwner+ ",";
                }
                scanTask.setTabowners(owner.substring(0, owner.lastIndexOf(",")));
                return null;
            }
        } catch (Exception e) {
            logger.error("文件读取失败:"+e.getMessage());
            e.printStackTrace();
            return "文件读取失败:"+com.core.utils.StringUtils.getRetMessage(e.getMessage(), 300);
        }finally{
            try {
                if(null != reader){
                    reader.close();
                    reader = null;
                }
                if(null != is){
                    is.close();
                    is = null;
                }
                if(null != isr){
                    isr.close();
                    isr = null;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    //根据扫描结果id得到敏感信息百分比
    public List<ScanResultsDetail> getPercentByScanResultsId(String scanResultsId)
    {
        ScanSyncResults scanResult = scanSyncResultsMapper.selectByPrimaryKey(scanResultsId);

        List<ScanResultsDetail> listDetail= scanResultsDetailMapper.getScanResultsDetailList(scanResult.getScanTaskId(),
                scanResult.getSchema(), scanResult.getTablename(),scanResult.getColname());

        return listDetail;
    }

    @Override
    public int updateScanStatusByScanTaskId(String scanTaskId, String status) {

        return scanSyncTaskMapper.updateScanStatusByScanTaskId(scanTaskId,status);
    }

    @Override
    public void addTimedTask(ScanTimedVo scanTimedVo) {
        scanSyncTaskMapper.addTimedTask(scanTimedVo);
    }

    @Override
    public void deleteTimedTask(String scanTaskId) {
        taskMapper.deleteTimedTaskByTaskId(scanTaskId);
    }

    @Override
    public int updateTimedTask(ScanTimedVo scanTimedVo) {
        ScanTimedVo stv = scanSyncTaskMapper.getScanTimedVoByScanTaskId(scanTimedVo.getScanTaskId());
        if(stv != null){
            return scanSyncTaskMapper.updateTimedTask(scanTimedVo);
        }else{
            scanTimedVo.setTimed_id(UUIDUtil.getUUID());
            return scanSyncTaskMapper.addTimedTask(scanTimedVo);
        }
    }

    @Override
    public ScanTimedVo getScanTimedVoByScanTaskId(String scanTaskId) {
        return scanSyncTaskMapper.getScanTimedVoByScanTaskId(scanTaskId);
    }

    @SuppressWarnings({ "rawtypes", "unused" })
    @Override
    @Transactional
    public String scanCombin(String scanTaskId, String combinName,String userId,String templateId) {
       /* String[] scanids = scanTaskId.split(",");
        List<String> scanTaskIds = Arrays.asList(scanids);
        //是否重名
        List<ScanTaskBean> nameList=scanSyncTaskMapper.getAllScanTaskName();
        boolean flag=new ComScanTask().isRepName(nameList,combinName);
        if(flag){
            return "22"+combinName;
        }
        //生成uuid
        String uuid = UUIDUtil.getUUID();
        List<ScanTaskBean>list=scanSyncTaskMapper.scanCombin(scanTaskIds,userId);
        String check=new ComScanTask().checkBySourceTemplateScanNoSopStatusMask(list);
        //1,源必须相同
        if(check.trim().length()>0){
            return "11"+check;
        }
        ScanTask scanTask=new ComScanTask().change(list,userId);
        scanTask.setScanTaskId(uuid);
        scanTask.setScanTaskName(combinName);
        //扫描模板
        //获取合并后新的模板
        List<String> ids = templateRelationMapper.getSecurityIdAndEleIdByTempId(templateId);
        //获取原模板(合并前的多个模板)
        String idCom = scanTask.getTemplateId();
        String[] idComs = idCom.split(",",-1);
        for (String id : idComs) {
            List<String> id_temp = templateRelationMapper.getSecurityIdAndEleIdByTempId(id.split("&")[0]);
            if(!ids.containsAll(id_temp)){
                return "11"+id.split("&")[1]+"的敏感项不在新模板中";
            }
        }
        scanTask.setTemplateId(templateId);
        //扫描编号
        scanTask.setScanNo(new ConnectionBroker().getSequence("HD_SCAN_TASK", 0)+"");
        int ic=scanSyncTaskMapper.insertSelective(scanTask);
        List<ScanResultsBean> lists=scanSyncResultsMapper.scanCombinResult(scanTaskIds);
        //TABLE_OWNER`,`TABLE_NAME`,`COLUMN_NAME`)
        //180208 copy lists
        lists=new ComScanTask().changeScanResultIdAndScanTaskId(lists,uuid);
        //去重 优先级 列名 精确匹配率
        List<String>repeatList=new ComScanTask().checkRepeat(lists);
        if(repeatList.size()>0){
            scanSyncResultsMapper.delScanResults((String[])repeatList.toArray(new String[repeatList.size()]));
        }
        //for (int i = 0; i < scanTaskIds.size(); i++) {
        //	int ii=scanSyncResultsMapper.saveOldScanTaskId(scanTaskIds.get(i));
        //	if(ii<0){System.out.println("copy atrribute2 failed!");}
        //}
//		int ri=scanSyncResultsMapper.updateByscanTaskIds(scanTaskIds,uuid);
        List<ScanResults> ScanResults=new ComScanTask().changeType(lists,userId);
        for (ScanResults scanresults : ScanResults) {

            List list1 = scanSyncResultsMapper.getScanResultsByOwnerTableColumnName(scanresults.getScanTaskId(),scanresults.getTableOwner(),scanresults.getTableName(),scanresults.getColumnName());


            if(null == list1 || list1.size()<=0){
                try{
                    int sc=scanSyncResultsMapper.insertSelective(scanresults);
                }catch(Exception e){
                    logger.error("ScanTaskId()=:"+scanresults.getScanTaskId()+"|TableOwner=:"+
                            scanresults.getTableOwner()+"|TableName=:"+scanresults.getTableName()+
                            "|ColumnName=:"+scanresults.getColumnName()+"|Error=:"+e.getMessage());
                }

            }

        }
        //父子表修改
        List<HdFstableInfo> fsTables = hdFstableInfoMapper.getFstableInfoByTaskIds(scanids);
        Set<HdFstableInfo> fsTableInfos = new HashSet<HdFstableInfo>(fsTables);
        for (HdFstableInfo fstableInfo : fsTableInfos) {
            fstableInfo.setId(UUIDUtil.getUUID());
            fstableInfo.setTaskid(scanTask.getScanTaskId());
        }
        if(null != fsTableInfos && fsTableInfos.size()>0){
            //插入结果
            hdFstableInfoMapper.insertHdFstables(fsTableInfos);
        }*/
        return "success";
    }
    @Override
    public Boolean checkCombin(String scanTaskId,String userId) {
        boolean flag=false;
        List<String>list=new ArrayList<String>();
        list.add(scanTaskId);
        List<ScanTaskBean> lists=scanSyncTaskMapper.scanCombin(list,userId);
        for (ScanTaskBean scanTaskBean : lists) {
            if(scanTaskBean.getAttribute3()!=null&&scanTaskBean.getAttribute3().trim().equals("MERGE")){
                flag=true;
            }
        }
        return flag;
    }

    @Override
    public List<Map<String, String>> getScanTask(String[] ids,String userId) {
        return scanSyncTaskMapper.getScanTask(ids,userId);
    }


    @Override
    @Transactional
    public String combinToSave(String scanTaskId, String[] taskIds,
                               String combinType) {
       /* try {
            //获取目标任务(保留的任务)
            ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
            //获取舍弃的任务(合并到保留的任务中)
            List<ScanTask> tempScanTasks = scanSyncTaskMapper.getTaskByScanIds(taskIds);
            //获取目标任务的敏感项
            List<String> ids = templateRelationMapper.getSecurityIdAndEleIdByTempId(scanTask.getTemplateId());
            //校验源必须相同,模板的敏感项必须包含
            for (ScanTask tempScanTask : tempScanTasks) {
                if(!scanTask.getSourceTargetId().equals(tempScanTask.getSourceTargetId())){
                    return tempScanTask.getScanTaskName()+"与任务的源不同!";
                }

                List<String> id_temp = templateRelationMapper.getSecurityIdAndEleIdByTempId(tempScanTask.getTemplateId());
                if(!ids.containsAll(id_temp)){
                    return tempScanTask.getScanTaskName()+"中模板的敏感项不在任务的模板中!";
                }
            }
            //更新扫描任务为合并
            scanTask.setAttribute3("MERGE");
            scanSyncTaskMapper.updateByPrimaryKey(scanTask);
            //==========合并扫描结果
            if("1".equalsIgnoreCase(combinType)){//追加
                //查询原任务和子任务的结果
                String[] taskIds_new = new String[taskIds.length+1];
                System.arraycopy(taskIds, 0, taskIds_new, 0, taskIds.length);
                taskIds_new[taskIds_new.length-1] = scanTaskId;
                List<ScanResults> scanResults = scanSyncResultsMapper.getScanResultsByScanTaskIds(taskIds_new);
                //删除原扫描结果
                scanSyncResultsMapper.deleteByTaskId(scanTaskId);
                //将扫描结果去重复
                Set<ScanResults> results = new HashSet<ScanResults>(scanResults);
                //插入到主任务中
                for (ScanResults result : results) {
                    result.setScanResultsId(UUIDUtil.getUUID());
                    result.setScanTaskId(scanTaskId);
                }
                if(null != results && results.size()>0){
                    scanSyncResultsMapper.insertAllDatas(results);
                }
                //插入新的父子表关系
                List<HdFstableInfo> hdFstableInfos = hdFstableInfoMapper.getFstableInfoByTaskIds(taskIds_new);
                //删除原父子表结果
                hdFstableInfoMapper.deleteHdFstableByTaskId(scanTaskId);
                //去重父子表关系
                Set<HdFstableInfo> hdFstables = new HashSet<HdFstableInfo>(hdFstableInfos);
                for (HdFstableInfo hdFstableInfo : hdFstables) {
                    hdFstableInfo.setId(UUIDUtil.getUUID());
                    hdFstableInfo.setTaskid(scanTaskId);
                }
                if(null != hdFstables && hdFstables.size()>0){
                    hdFstableInfoMapper.insertHdFstables(hdFstables);
                }
            }else{//覆盖
                //删除原扫描结果
                scanSyncResultsMapper.deleteByTaskId(scanTaskId);
                //删除原父子表结果
                hdFstableInfoMapper.deleteHdFstableByTaskId(scanTaskId);
                //插入新的扫描结果
                List<ScanResults> scanResults = scanSyncResultsMapper.getScanResultsByScanTaskIds(taskIds);
                //将扫描结果去重复
                Set<ScanResults> results = new HashSet<ScanResults>(scanResults);
                //插入到主任务中
                for (ScanResults result : results) {
                    result.setScanResultsId(UUIDUtil.getUUID());
                    result.setScanTaskId(scanTaskId);
                }
                if(null != results && results.size()>0){
                    scanSyncResultsMapper.insertAllDatas(results);
                }
                //插入新的父子表关系
                List<HdFstableInfo> hdFstableInfos = hdFstableInfoMapper.getFstableInfoByTaskIds(taskIds);
                Set<HdFstableInfo> hdFstables = new HashSet<HdFstableInfo>(hdFstableInfos);
                for (HdFstableInfo hdFstableInfo : hdFstables) {
                    hdFstableInfo.setId(UUIDUtil.getUUID());
                    hdFstableInfo.setTaskid(scanTaskId);
                }
                if(null != hdFstables && hdFstables.size()>0){
                    hdFstableInfoMapper.insertHdFstables(hdFstables);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }*/
        return null;
    }

    @Override
    public JSONObject getTableContrastSample(String taskId, String tableId, String sort, String order) {
        JSONObject json = new JSONObject();
        //通过taskId 获取 scanTaskId
        Task task=taskMapper.selectByPrimaryKey(taskId);
        TableTask tableTask=tableTaskMapper.selectByPrimaryKey(tableId);
        //通过 scanTaskId,owner tableName 获取源的列名
        String columns =  getColumns(tableId);
        //通过 sourceTargetId 获取源的信息
        //根据sourceTargetId查看是文件还是数据库
        SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
        SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
        if(sourceTargetDef==null){
            //dL.setCode("01");//失败
            json.put("code",01);
            //dL.setMessage("获取表级对比样本找不到对应的源");
            json.put("message", "获取表级对比样本找不到对应的源");
            return json;
        }else if(!"DB_TO_DB".equalsIgnoreCase(task.getTaskType())||targetDef==null){
            json.put("code", "01");
            json.put("message", task.getTaskType());
            return json;
        }else{
            //数据库
            try {
                Helper helper=new Helper();
                String columnsArr []= columns.split(",");
                //判断该表是否存在主键 oracle
                //1.有主键,且主键未脱敏2.无主键,但有唯一索引,且唯一索引未脱敏
                //3.有主键,有唯一索引.优先选择主键,其次选择唯一索引4.无主键,无索引无法查看
                Boolean pkFlag=false;
                String pkey=columnsArr[1];String cols="";if(columns.contains(","))cols=columns.substring(columns.indexOf(",")+1);
                String unique_index="";
                String pkey_index="";
                String  databaseType=DBUtils.getsourceTargeDefById(task.getSourceId()).getDataBase();
                if(databaseType.equalsIgnoreCase("ORACLE")||databaseType.equalsIgnoreCase("MYSQL")||databaseType.equalsIgnoreCase("SQLSERVER")
                        ||databaseType.equalsIgnoreCase("INFORMIX")||databaseType.equalsIgnoreCase("SYBASE")||databaseType.equalsIgnoreCase("POSTGRESQL")){
                    pkey=tablePrimaryKeyExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
                    unique_index=tableUniqueIndexExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
                    //pkey unique_index重排
                    pkey_index=sortPkIndex(pkey,unique_index);
                }else if(databaseType.equalsIgnoreCase("DB2")){
                    pkey=tablePrimaryKeyExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
                    unique_index=tableUniqueIndexExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
                    if(unique_index.contains(",+"))unique_index=unique_index.replace(",+", ",");
                    if(unique_index.startsWith("+"))unique_index=unique_index.substring(1);
                    //pkey unique_index重排
                    pkey_index=sortPkIndex(pkey,unique_index);
                }else {
                    json.put("code", "01");
                    json.put("message", databaseType+"不支持！");
                    return json;
                }
                if(sort.equals(order)&&sort.equals("pk")){
                    if(pkey.trim().length()<1&&unique_index.trim().length()<1){
                        json.put("code", "01");
                        json.put("message", tableTask.getTableName()+"无主键无唯一索引");
                        return json;
                    }
                    sort=pkey_index;order="asc";pkFlag=true;
                }
                //获取源的前三条语句
                List<LinkedHashMap<String,String>> sourceList = helper.getDataByOwnerTabNameColXML("source",task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId(),pkey_index,sort,order,cols);
                //获取目标的前三条语句
                List<LinkedHashMap<String,String>> targetList = helper.getDataByOwnerTabNameColXML("target",task.getTargetId(), tableTask.getTargetTableOwner(),tableTask.getTargetTableName(),task.getScanTaskId(),pkey_index,sort,order,cols);

                //拼结果数据
                LinkedHashMap<String,String> emptyRowMap=new LinkedHashMap<String,String>();
                for(String column:columnsArr){
                    emptyRowMap.put(column, "");
                }
                List<LinkedHashMap<String,String>> list =new ArrayList<LinkedHashMap<String,String>>();
                int tSize=targetList.size();
                for (int index = 0; index < sourceList.size(); index++) {
                    list.add(sourceList.get(index));
                    list.add(index<tSize?targetList.get(index):emptyRowMap);
                    if(sort.endsWith(",")){sort=sort.substring(0,sort.length()-1);}
                    String[] split = sort.split(",");
                    for (int i = 0; i < split.length; i++) {
                        String str1 = sourceList.get(index).get(split[i]);
                        String str2 = targetList.get(index).get(split[i]);
                        if(!str1.equals(str2)){
                            //主键有没有脱敏
                            if(pkFlag){
                                json.put("code", "01");
                                json.put("message", tableTask.getTableName()+"主键|唯一索引"+split[i]+"已脱敏");
                                return json;
                            }
                            json.put("code", "01");
                            json.put("message", split[i]+"脱敏后不排序");
                            return json;
                        }
                    }
                }
                if(pkFlag){
                    return json;
                }
                // 构建title
                List<Map<String,String>> titleList=new ArrayList<Map<String,String>>();
                for(String column:columnsArr){
                    HashMap<String,String>  map=new HashMap<String,String>();

                    map.put("field", column.replace("\"", ""));
                    map.put("title", column.replace("\"", ""));
                    //map.put("formatter", "fDisplay");
                    titleList.add(map);
                }

                json.put("rows", list);
                json.put("title", titleList);
                json.put("total", list.size());
                return json;
            } catch (Exception e) {
                logger.error("获取表级对比样本错误"+e.getMessage());
                //dL.setCode("01");
                json.put("code", "01");
                //dL.setMessage("获取表级对比样本错误:"+e.getMessage());
                json.put("message", "获取表级对比样本错误");
                return json;
            }
        }
    }

    private String sortPkIndex(String pkey, String unique_index) {
        String v="";
        if(pkey.trim().length()<1||unique_index.trim().length()<1){
            return pkey+unique_index;
        }
        Set<String>set=new TreeSet<String>();
        Set<String>set2=new TreeSet<String>();
        String[] split = pkey.split(",");
        for (int i = 0; i < split.length; i++) {
            set.add(split[i].trim());
        }
        for (String value:set) {
            v+=value+",";
        }
        String[] split2 = unique_index.split(",");
        for (int i = 0; i < split2.length; i++) {
            if(!set.contains(split2[i].trim())){
                set2.add(split2[i].trim());
            }
        }
        for (String value:set2) {
            v+=value+",";
        }
        return v;
    }

    private String tablePrimaryKeyExist(String sourceId, String tableOwner, String tableName, String scanTaskId) throws Exception {
        ConnectionBroker connectionBroker = new ConnectionBroker();
        Connection con = connectionBroker.makeConnection(sourceId, null);
        SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceId);
        String dataBaseType = sourceTargetDef.getDataBase();
        //基本sql
        StringBuffer sql=new StringBuffer();
        if(dataBaseType.trim().equalsIgnoreCase("ORACLE")){
            sql.append("select a.column_name,a.constraint_name from user_cons_columns a, user_constraints b ").
                    append("where a.constraint_name = b.constraint_name and b.constraint_type = 'P' ").
                    append("and a.table_name = '").
                    append(tableName).
                    append("'");
        }else if (dataBaseType.trim().equalsIgnoreCase("DB2")) {
            sql.append("select distinct  B.COLNAME ,A.TABNAME from syscat.tabconst A ,SYSCAT.KEYCOLUSE B WHERE A.CONSTNAME = B.CONSTNAME AND A.TYPE='P' ").
                    append("AND  A.TABSCHEMA='").
                    append(tableOwner).
                    append("' AND A.TABNAME='").
                    append(tableName).
                    append("'");
        }else if (dataBaseType.trim().equalsIgnoreCase("MYSQL")||dataBaseType.trim().equalsIgnoreCase("SQLSERVER")) {
            sql.append("SELECT DISTINCT c.COLUMN_NAME FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS AS t,INFORMATION_SCHEMA.KEY_COLUMN_USAGE AS c ").
                    append("WHERE t.TABLE_NAME = c.TABLE_NAME AND t.CONSTRAINT_TYPE ='PRIMARY KEY'  AND t.TABLE_SCHEMA = c.TABLE_SCHEMA AND t.CONSTRAINT_SCHEMA =c.CONSTRAINT_SCHEMA AND t.TABLE_SCHEMA = '").
                    append(tableOwner)
                    .append("' AND t.TABLE_NAME = '").
                    append(tableName)
                    .append("'");
        }else if (dataBaseType.trim().equalsIgnoreCase("INFORMIX")) {
            sql.append("select constrname from sysconstraints where constrtype='P' and ").
                    append("tabid= ( select tabid from systables where tabname = '").append(tableName).append("'");
        }else if (dataBaseType.trim().equalsIgnoreCase("SYBASE")) {
            sql.append("select i.column_name from sysindexes i,sysobjects o,sysusers u  where o.id=i.id and o.uid=u.uid and o.type='P' and u.name='").
                    append(tableOwner).append("' and o.name='").append(tableName).append("'");
        }else if (dataBaseType.trim().equalsIgnoreCase("POSTGRESQL")) {
            sql.append("SELECT e.attname AS colname FROM   pg_constraint t,pg_class s,pg_attribute e,pg_type p ,information_schema.tables tt ").
                    append(" WHERE  t.conrelid = s.oid AND e.attrelid = s.oid AND e.attnum = t.conkey [ 1 ] AND  p.oid = e.atttypid AND t.contype = 'p'").
                    append(" and s.relname =tt.table_name and  tt.table_schema='").append(tableOwner).append("'  and tt.table_name='").append(tableName).append("'");
        }
        //连接数据库
        logger.info("查询主键>>>>"+sql);
//		PreparedStatement pst = null;
        Statement pst = null;
        ResultSet rs = null;
        String value ="";
        try{
            pst= con.createStatement();
            rs = pst.executeQuery(sql.toString());
            while (rs!= null && rs.next()) {
                value += rs.getString(1)+",";
            }
        } catch (Exception e) {
            e.printStackTrace();
        }finally{
            if(rs!=null)rs.close();
            if(pst!=null)pst.close();
            if(con!=null)con.close();
        }
        return value;
    }
    private String tableUniqueIndexExist(String sourceId, String tableOwner, String tableName, String scanTaskId) throws Exception {
        ConnectionBroker connectionBroker = new ConnectionBroker();
        Connection con = connectionBroker.makeConnection(sourceId, null);
        SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceId);
        String dataBaseType = sourceTargetDef.getDataBase();
        //基本sql
        StringBuffer sql=new StringBuffer();
        if(dataBaseType.trim().equalsIgnoreCase("ORACLE")){
            sql.append("select t.column_name,i.index_type from user_ind_columns t,user_indexes i ").
                    append("where t.index_name = i.index_name and i.uniqueness='UNIQUE' and t.table_name='").append(tableName+"'");
        }else if (dataBaseType.trim().equalsIgnoreCase("DB2")) {
            sql.append("select distinct colnames, uniquerule from syscat.indexes where tabschema='").
                    append(tableOwner).append("' and tabname='").append(tableName).append("' and uniquerule in ('U', 'P')");
        }else if (dataBaseType.trim().equalsIgnoreCase("MYSQL")||dataBaseType.trim().equalsIgnoreCase("SQLSERVER")) {
            sql.append("SELECT  distinct c.COLUMN_NAME  ").
                    append("FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS AS t,INFORMATION_SCHEMA.KEY_COLUMN_USAGE AS c ").
                    append("WHERE t.TABLE_NAME = c.TABLE_NAME AND t.CONSTRAINT_TYPE ='UNIQUE'  AND t.TABLE_SCHEMA = c.TABLE_SCHEMA AND t.CONSTRAINT_SCHEMA =c.CONSTRAINT_SCHEMA").
                    append("  AND t.CONSTRAINT_SCHEMA = '").
                    append(tableOwner).
                    append("' AND t.TABLE_NAME = '").
                    append(tableName).
                    append("'");
        }else if (dataBaseType.equalsIgnoreCase("INFORMIX")) {
            sql.append("select constrname from sysconstraints where constrtype='U' and ").
                    append("tabid= ( select tabid from systables where tabname = '").append(tableName).append("'");
        }else if (dataBaseType.equalsIgnoreCase("SYBASE")) {
            sql.append("select i.column_name from sysindexes i,sysobjects o,sysusers u  where o.id=i.id and o.uid=u.uid and o.type='U' and u.name='").
                    append(tableOwner).append("' and o.name='").append(tableName).append("'");
        }else if (dataBaseType.trim().equalsIgnoreCase("POSTGRESQL")) {
            sql.append("SELECT e.attname AS colname FROM   pg_constraint t,pg_class s,pg_attribute e,pg_type p ,information_schema.tables tt ").
                    append(" WHERE  t.conrelid = s.oid AND e.attrelid = s.oid AND e.attnum = t.conkey [ 1 ] AND  p.oid = e.atttypid AND t.contype = 'u'").
                    append(" and s.relname =tt.table_name and  tt.table_schema='").append(tableOwner).append("'  and tt.table_name='").append(tableName).append("'");
        }
        //连接数据库
        logger.info("查询unique_index>>>>"+sql);
//		PreparedStatement pst = null;
        Statement pst = null;
        ResultSet rs = null;
        String value ="";
        try{
            pst= con.createStatement();
            rs = pst.executeQuery(sql.toString());
            while (rs!= null && rs.next()) {
                value += rs.getString(1)+",";
            }
        } catch (Exception e) {
            e.printStackTrace();
        }finally{
            if(rs!=null)rs.close();
            if(pst!=null)pst.close();
            if(con!=null)con.close();
        }
        return value;
    }


    //扫描结果回显
    @Override
    public List<ScanTaskTables> getScanImpTabs(String scanTaskId, ScanResultsBean scanResultsBean,String onSortColumn,String onOrderColumn) {

        return scanTaskTablesMapper.queryScanTables(scanTaskId);

    }

    //加载表单数据
    @Override
    public List<ScanTaskBean> getScanTaskList(String userId,ScanTaskBean scanTaskBean,String onSortColumn,String onOrderColumn) {
        Date end=scanTaskBean.getEndDate();
        if(end!=null){
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String endDate = formatter.format(end);
            String[] split = endDate.split(" ");
            ParsePosition pos = new ParsePosition(0);
            Date date = formatter.parse(split[0]+" 23:59:59", pos);
            scanTaskBean.setEndDate(date);
        }
        List<ScanTaskBean> list=scanSyncTaskMapper.getScanTaskListSort(userId,scanTaskBean,onSortColumn,onOrderColumn);
        return list;
    }


    /*
     * yw
     * 导入导数单
     */
    @SuppressWarnings("rawtypes")
    @Override
    public String importExceldsd(Users user, MultipartFile uploadfile)
    {return null;}


    /**导数单
     * 读取MultipartFile内容
     * 获取模板名称，敏感信息
     * 校验二者二元库中是否存在
     * @param uploadfile
     * @return
     */
    @SuppressWarnings("rawtypes")
    private String checkDsdSecurityRuleIdByElementIdAndTemplateId(Users user,MultipartFile uploadfile,boolean checkTag)
    {return null;}




    /*
     * yw
     * 导入导数单校验
     */
    @SuppressWarnings("rawtypes")
    @Override
    public String importCheckExceldsd(Users user, MultipartFile uploadfile)
    {return null;}




    /**
     *校验角色
     * @param systemId
     * @return
     */
    private String checkRole(String systemId){
        OuRole record = new OuRole();
        //运维  ADM_YW; 开发 ADP_KF;
        String errorMessage = "";
        record.setCode(systemId+"_YW");
        OuRole recordNew = ouRoleMapper.selectByRole(record);

        if(null == recordNew){
            errorMessage = systemId+"运维负责人不存在！";
        }else{
            if(null == recordNew.getCode() ) {
                errorMessage = systemId+"运维负责人不存在！";
            }else if(!recordNew.getCode().equals(systemId+"_YW")){
                errorMessage = systemId+"运维负责人不存在！";
            }
        }

        record.setCode(systemId+"_KF");
        recordNew = ouRoleMapper.selectByRole(record);
        if(null == recordNew){
            if("".equals(errorMessage)){
                errorMessage =systemId+"开发负责人不存在！";
            }else{
                errorMessage =errorMessage+";"+systemId+"开发负责人不存在！";
            }

        }else{
            if("".equals(errorMessage)){
                if(null == recordNew.getCode() ) {
                    errorMessage =systemId+"开发负责人不存在！";
                }else if(!recordNew.getCode().equals(systemId+"_KF")){
                    errorMessage =systemId+"开发负责人不存在！";
                }
            }else{
                if(null == recordNew.getCode() ) {
                    errorMessage =errorMessage+";"+systemId+"开发负责人不存在！";
                }else if(!recordNew.getCode().equals(systemId+"_KF")){
                    errorMessage =errorMessage+";"+systemId+"开发负责人不存在！";
                }
            }
        }
        if(!"".equals(errorMessage)){
            return errorMessage+"请联系系统管理员添加！";
        }else{
            return "0000";
        }

    }


    /**
     *
     * @param database
     * @param owner
     * @param list
     * @return
     */
    public static String checkOwner(String database,String owner,List<String> list){
        if(null != list && list.size()>=1){
            for(String owner1:list){

//				logger.info("database=:"+database+"|owner1="+owner1+"|owner=:"+owner);
                if("ORACLE".equals(database) ||"GREENPLUM".equals(database) || "CIRRODATA".equals(database)
                        || "AS400".equals(database) ||"TIDB".equals(database.toUpperCase()) || "SQLSERVER".equals(database)
                ){
//					logger.info("database=:"+database+"|owner1="+owner1+"|owner=:"+owner);
                    if(owner1.equalsIgnoreCase(owner)){
                        logger.info("database=:"+database+"|owner1="+owner1+"|owner=:"+owner);
                        return owner1;
                    }
                }else{
                    if(owner1.equals(owner)){
                        return owner1;
                    }
                }

            }

        }
        return null;
    }

    //@Override
    public String autoImportExceldsd(AutoDsdTask autoDsdTask, AutoDsdSourceTask autoDsdSourceTask,
                                     Users user, MultipartFile uploadfile, String scan_name, String scanTaskId)
    {return null;}
    /**
     * 返回真实的系统编号，最后一位是数字就截取掉！
     * @param sysCode
     * @return
     */
    private static String getRealSysCode(String sysCode){
        if(null !=sysCode && !sysCode.trim().equals("")){
            //String endStr =sysCode.substring(sysCode.length()-1,sysCode.length());
            //String endStr2 =sysCode.substring(sysCode.length()-2,sysCode.length());
            //System.out.println(">>endStr==:"+endStr+"===>"+endStr.matches("^[0-9]*$"));
            //System.out.println(">>endStr2==:"+endStr2+"===>"+endStr2.matches("^[0-9]*$"));
			/*if(endStr.matches("^[0-9]*$")){
				 if(endStr2.matches("^[0-9]*$")){
					 return sysCode.substring(0,sysCode.length()-2);
				 }else{
					 return sysCode.substring(0,sysCode.length()-1);
				 }
			}*/
            int tag =sysCode.indexOf("_");
            String endStr2 =sysCode.substring(sysCode.length()-2,sysCode.length());
            if(tag>=0){
                return sysCode.substring(0,tag);
            }else{
                return sysCode;
            }

        }else{
            return sysCode;
        }

    }
    /**导数单
     * 读取MultipartFile内容
     * 获取模板名称，敏感信息
     * 校验二者二元库中是否存在
     * @param uploadfile
     * @return
     */
    @SuppressWarnings("rawtypes")
    private String checkDsdAutoSecurityRuleIdByElementIdAndTemplateId(Users user,MultipartFile uploadfile,boolean checkTag)
    {return null;}

    private String checkDsdAutoSecurityRuleIdByElementIdAndTemplateId2(String realSysCode,Users user,MultipartFile uploadfile,boolean checkTag)
    {return null;}


    @javax.jdo.annotations.Transactional
    @Scheduled(cron="${jobs.runTime}")
    //@Scheduled(cron="0 0 22 ? * TUE")
    public void autoScanAndSync1() {

        Calendar c = Calendar.getInstance();
   //     SimpleDateFormat sdf = new SimpleDateFormat("EEEE",Locale.ENGLISH);
       // String week = sdf.format(c.getTime());
  //      SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
  //      String date = sdf1.format(new Date());
        SimpleDateFormat sdf2 = new SimpleDateFormat("HH:mm:ss");
        String date2 = sdf2.format(new Date());
        //logger.info("VP项目同步！week=:"+week+"|date="+date+"|date2="+date2);
        String vpdate = ParamUtil.getParamValue("SCANSYNCDATE");

      //  logger.info("定时元数据扫描和同步开始！"+date2+"|SCANSYNCDATE=:"+vpdate);

        //String vpDate1 = vpdate.split("\\|")[0];
       // String vpDate2 = vpdate.split("\\|")[1];
      //  if((week).equals(vpDate1) && date2.equals(vpDate2)){

        String[] date3 = date2.split(":");

        if((date3[0]+":"+date3[1]).equals(vpdate)){
            logger.info("定时元数据扫描和同步开始！！vpDate1=:"+vpdate);

            String scanSyncTasks = ParamUtil.getParamValue("scanSyncTasks");
            String scanSyncUserName = ParamUtil.getParamValue("scanSyncUserName");
            String[] scanSyncTask = scanSyncTasks.split(";");
            String scanSyncThreadCountStr =  ParamUtil.getParamValue("scanSyncThreadCount");
            int scanSyncThreadCount = (null==scanSyncThreadCountStr || "".equals(scanSyncThreadCountStr))?5:Integer.parseInt(scanSyncThreadCountStr);
            Users user = null;
            user = usersMapper.getUserByName(scanSyncUserName);
            String tag= "scanAndSync";
            //------------多线程并发扫描加同步-------start------------------------------------------
            ExecutorService service = Executors.newFixedThreadPool(scanSyncThreadCount);
            for (int i = 0; i < scanSyncTask.length; i++) {
                String scanSyncTaskName = scanSyncTask[i];
                logger.info("定时元数据扫描和同步任务["+scanSyncTaskName+"]开始！");
                ScanSyncTask scanSyncTaskNew = scanSyncTaskMapper.selectByScanTaskName(scanSyncTaskName);
                String sourceId = scanSyncTaskNew.getSourceTargetId();
                SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(sourceId);
                ScansyncThread fs = new ScansyncThread();
                fs.setSourceTargetDef(sourceDef);
                fs.setUser(user);
                fs.setTag("scanAndSync");
                fs.setTask(scanSyncTaskNew);
                service.execute(fs);
            }
            service.shutdown();
            //-----------多线程并发扫描加同步-------end--------------------------------------------------
        }else{
            return ;
        }

    }

    public void autoScanAndSync(boolean autoTag) {

        Calendar c = Calendar.getInstance();
        //     SimpleDateFormat sdf = new SimpleDateFormat("EEEE",Locale.ENGLISH);
        // String week = sdf.format(c.getTime());
        //      SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        //      String date = sdf1.format(new Date());
        SimpleDateFormat sdf2 = new SimpleDateFormat("HH:mm");
        String date2 = sdf2.format(new Date());
        //logger.info("VP项目同步！week=:"+week+"|date="+date+"|date2="+date2);
        String vpdate = ParamUtil.getParamValue("SCANSYNCDATE");

        logger.info("定时元数据扫描和同步开始！"+date2+"|SCANSYNCDATE=:"+vpdate);

        //String vpDate1 = vpdate.split("\\|")[0];
        // String vpDate2 = vpdate.split("\\|")[1];
        //  if((week).equals(vpDate1) && date2.equals(vpDate2)){
        if(autoTag ||date2.equals(vpdate)){


            String scanSyncTasks = ParamUtil.getParamValue("scanSyncTasks");
            String scanSyncUserName = ParamUtil.getParamValue("scanSyncUserName");
            String[] scanSyncTask = scanSyncTasks.split(";");
            String scanSyncThreadCountStr =  ParamUtil.getParamValue("scanSyncThreadCount");
            int scanSyncThreadCount = (null==scanSyncThreadCountStr || "".equals(scanSyncThreadCountStr))?5:Integer.parseInt(scanSyncThreadCountStr);

            logger.info("定时元数据扫描和同步开始！！vpDate1=:"+vpdate+"|scanSyncThreadCount=:"+scanSyncThreadCount);
            Users user = null;
            user = usersMapper.getUserByName(scanSyncUserName);
            String tag= "scanAndSync";
            //------------多线程并发扫描加同步-------start------------------------------------------
            ExecutorService service = Executors.newFixedThreadPool(scanSyncThreadCount);
            for (int i = 0; i < scanSyncTask.length; i++) {
                String scanSyncTaskName = scanSyncTask[i];
                logger.info("定时元数据扫描和同步任务["+scanSyncTaskName+"]开始！");
                ScanSyncTask scanSyncTaskNew = scanSyncTaskMapper.selectByScanTaskName(scanSyncTaskName);
                String sourceId = scanSyncTaskNew.getSourceTargetId();
                SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(sourceId);
                ScansyncThread fs = new ScansyncThread();
                fs.setSourceTargetDef(sourceDef);
                fs.setUser(user);
                fs.setTag("scanAndSync");
                fs.setTask(scanSyncTaskNew);
                service.execute(fs);
            }
            service.shutdown();
            while (true) {
                if (service.isTerminated()) {
                    break;
                }
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
            //-----------多线程并发扫描加同步-------end--------------------------------------------------
        }else{
            return ;
        }

    }


    class ScansyncThread extends Thread {

        // scanTask, user, sourceTargetDef,tag
        private ScanSyncTask task;
        private Users user;
        private SourceTargetDef sourceTargetDef;
        private String tag;
        public ScanSyncTask getTask() { return task; }
        public void setTask(ScanSyncTask task) { this.task = task;}
        public Users getUser() { return user; }
        public void setUser(Users user) { this.user = user; }
        public SourceTargetDef getSourceTargetDef() { return sourceTargetDef; }
        public void setSourceTargetDef(SourceTargetDef sourceTargetDef) { this.sourceTargetDef = sourceTargetDef; }
        public String getTag() { return tag; }
        public void setTag(String tag) { this.tag = tag; }

       //  SyncScanTaskManager.startTask(getTask(),getUser(),getSourceTargetDef(),getTag());

        @Override
        public void run() {
            logger.info("定时元数据扫描和同步任务["+task.getScanTaskName()+"]开始！"+this.tag);
            SyncScanTaskManager.startTask(this.task,this.user,this.sourceTargetDef,this.tag);
        }



    }


}
