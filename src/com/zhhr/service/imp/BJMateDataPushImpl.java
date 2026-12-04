package com.zhhr.service.imp;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.entity.Dictionary;
import com.zhhr.service.BJMateDataPushService;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.util.WebservicePostUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.codehaus.jackson.map.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Service("bjMateDataPushService")
public class BJMateDataPushImpl implements BJMateDataPushService {
    private static final Logger logger = Logger.getLogger(BJMateDataPushImpl.class);

    private static final Map<String, String> HandshakeInfo = new ConcurrentHashMap();

    private static int sumCount = 0;

    @Resource
    private TPushSystemlistTmpMapper systemlistTmpMapper;

    @Resource
    private TPushDatabaselistTmpMapper databaselistTmpMapper;

    @Resource
    private TPushTableviewlistTmpMapper tableviewlistTmpMapper;

    @Resource
    private TPushColumnlistTmpMapper columnlistTmpMapper;

    @Resource
    private TPushVersionlistTmpMapper versionlistTmpMapper;

    @Resource
    private TPushManagerlistTmpMapper managerlistTmpMapper;

    @Resource
    private TPushDependencylistTmpMapper dependencylistTmpMapper;

    @Resource
    private TPushDictgrouplistTmpMapper dictgrouplistTmpMapper;

    @Resource
    private TPushDictgroupitemlistTmpMapper dictgroupitemlistTmpMapper;

    @Resource
    private TPushSubjectarealistTmpMapper subjectarealistTmpMapper;

    @Resource
    private TPushIndexlistTmpMapper indexlistTmpMapper;

    @Resource
    private ABasSysMapper aBasSysMapper;

    @Resource
    private DictionaryMapper dictionaryMapper;

    @Resource
    private ABasShiInfoMapper aBasShiInfoMapper;

    private final ExecutorService executor = Executors.newFixedThreadPool(10);


    /**
     * 握手接口
     *
     * @param requestJson {     "versionNum": "版本号",     "timestamp": "1606066780","total": 100     }
     *                    <p>
     *                    返回格式：
     *                    {     “result”: “Success”,     "versionNum": "版本号",     "timestamp ": "1606066780",     "total": 100     }
     * @return
     */
    @Override
    public BJHandshakeResponse Handshake(String requestJson, String flag) {
        logger.info("握手请求参数：" + requestJson);
        //解析请求报文，存储本次握手信息
        BJHandshakeRequest requestInfo = JSON.parseObject(requestJson, BJHandshakeRequest.class);
        //本机状态信息
        sumCount = 0;
        //记录本次握手版本号
        if (requestInfo.getVersionNum() != null ) {
            HandshakeInfo.put("versionId", requestInfo.getVersionNum());
        }

        //成功返回
        BJHandshakeResponse responseInfo = new BJHandshakeResponse();
        responseInfo.setResult("Success");
        responseInfo.setVersionNum(requestInfo.getVersionNum());
        responseInfo.setTimestamp(String.valueOf(System.currentTimeMillis()));
        responseInfo.setTotal(requestInfo.getTotal());
        logger.info("握手响应参数：" + JSON.toJSONString(responseInfo));

        handshakeBranch(requestJson);


        return responseInfo;
    }

    /**
     * 接收元数据平台推送数据
     *
     * @param requestJson
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BJPostingDataResponse PostingData(String requestJson, String f) {
        logger.info("<=================本次推送开始==================>：");
        String metaSyncData = ParamUtil.getParamValue("METASYNC");//接收元数据同步开关

        BJPostingDataResponse response = new BJPostingDataResponse();

        //校验Json格式
        if (!validJson(requestJson)) {
            response.setResult("Error");
            response.setVersionNum(HandshakeInfo.get("versionId"));
            response.setMessage("【数据格式错误】:" + requestJson);
            logger.info("数据推送响应参数：" + JSON.toJSONString(response));
            return response;
        }

        if(null!=metaSyncData && "CLOSE".equals(metaSyncData)){
            response.setResult("Error");
            response.setVersionNum(HandshakeInfo.get("versionId"));
            response.setMessage("同步功能已关闭！");
            logger.info("数据推送【响应】参数======>：" + JSON.toJSONString(response));
            return response;
        }
        logger.info("数据推送【请求】参数======>：" + requestJson);

        //解析
        BJPostingDataInfo postingDataInfo = JSON.parseObject(requestJson, BJPostingDataInfo.class);

        //处理
        if (Objects.nonNull(postingDataInfo)) {
            //版本
            List<TPushVersionlistTmp> versionList = postingDataInfo.getVersionList();
            if (Objects.nonNull(versionList)) {


                if(null!=versionList && versionList.size()>=1){
                List<TPushVersionlistTmp>  versionlist1 =  versionlistTmpMapper.selectByVersionId(versionList.get(0).getVersionId());

                    if(null !=versionlist1 && versionlist1.size()>=2){
                        String oldVersionNum = versionlist1.get(0).getVersionNum();
                        String syncVersionNum = versionList.get(0).getVersionNum();
                        if(null!=oldVersionNum && null!=syncVersionNum &&
                                oldVersionNum.trim().equals(syncVersionNum.trim())){
                            response.setResult("Error");
                            response.setVersionNum(HandshakeInfo.get("versionId"));
                            response.setMessage("版本号【"+HandshakeInfo.get("versionId")+"】已存在，禁止同步！");
                            logger.info("数据推送【响应】参数======>：" + JSON.toJSONString(response));
                            return response;
                        }


                    }
                    String[] parts = versionList.get(0).getVersionNum().split("_");
                    if (StringUtils.isEmpty(f) && parts.length >=4 ) {
                        postingDataBranch(versionList.get(0).getVersionNum(), requestJson);
                    }
                }


                versionlistTmpMapper.batchInsert(versionList);
            }
            //数据库
            List<TPushDatabaselistTmp> databaseList = postingDataInfo.getDatabaseList();
            if (Objects.nonNull(databaseList)) {
                databaselistTmpMapper.batchInsert(databaseList);
            }

            //数据库表
            List<TPushTableviewlistTmp> tableViewList = postingDataInfo.getTableViewList();
            if (Objects.nonNull(tableViewList)) {
                tableviewlistTmpMapper.batchInsert(tableViewList);
            }

            //数据库字段
            List<TPushColumnlistTmp> columnList = postingDataInfo.getColumnList();
            if (Objects.nonNull(columnList)) {
                columnlistTmpMapper.batchInsert(columnList);
            }

            //系统
            List<TPushSystemlistTmp> systemList = postingDataInfo.getSystemList();
            if (Objects.nonNull(systemList)) {
                //本次推送版本号
                String dataVersionNum = systemList.get(0).getVersionId();
                //系统英文名
                String systemCode = systemList.get(0).getSystemCode();
                HandshakeInfo.put("systemCode",systemCode);
                //存入数据库
                systemlistTmpMapper.batchInsert(systemList);
//                List<TPushSubjectarealistTmp> subjectAreaList = postingDataInfo.getSubjectAreaList();
//                List<TPushManagerlistTmp> managerList = postingDataInfo.getManagerList();
//                List<TPushIndexlistTmp> indexList = postingDataInfo.getIndexList();
//                List<TPushDictgrouplistTmp> dictGroupList = postingDataInfo.getDictGroupList();
//                List<TPushDictgroupitemlistTmp> dictGroupItemList = postingDataInfo.getDictGroupItemList();
//                List<TPushDependencylistTmp> dependencyList = postingDataInfo.getDependencyList();

//                subjectarealistTmpMapper.batchInsert(subjectAreaList);
//                managerlistTmpMapper.batchInsert(managerList);
//                indexlistTmpMapper.batchInsert(indexList);
//                dictgrouplistTmpMapper.batchInsert(dictGroupList);
//                dictgroupitemlistTmpMapper.batchInsert(dictGroupItemList);
//                dependencylistTmpMapper.batchInsert(dependencyList);
            }
        }
        String handshakeVersionId = HandshakeInfo.get("versionId");
        //删除同一个系统旧版本数据
        String systemCode = HandshakeInfo.get("systemCode");
        //计算计算本次推送条数
        int currentTotal = currentTotal(postingDataInfo);
        sumCount = sumCount + currentTotal;
        //根据overFlag 判断是否结束，内容为版本ID
        String[] overFlag = postingDataInfo.getOverFlag();
        //推送结束
        String flag = "false";
        if (Objects.nonNull(overFlag)) {
            logger.info("<=================开始进行旧版本数据删除==================>");
            currentTotal = sumCount;
            flag = "true";
            //存入成功，则删除同一个系统旧版本数据
            List<TPushSystemlistTmp> systemlistTmpList = systemlistTmpMapper.selectListBySystemCode(systemCode);
            if (Objects.nonNull(systemlistTmpList)) {
                //剔除本次版本号
                List<TPushSystemlistTmp> lastSystemList = systemlistTmpList.stream()
                        .filter(list -> !(list.getVersionId().equals(handshakeVersionId)))
                        .collect(Collectors.toList());
                logger.info("已入库系统表信息======>：系统英文名：" + HandshakeInfo.get("systemCode") + " ;信息："
                        + JSONObject.toJSONString(systemlistTmpList));
                //删除
                for (TPushSystemlistTmp systemInfo : lastSystemList) {
                    String versionId = systemInfo.getVersionId();
                    boolean deleteFlag = deteleRepeatData(versionId);
                    logger.info("删除旧数据版本号：" + versionId + ",删除结果标识：" + deleteFlag);
                }
            }
            //重置系统编号代码
            HandshakeInfo.remove("systemCode");
        }else{
            logger.error("postingDataInfo.getOverFlag() 为空！"+postingDataInfo.getOverFlag());
        }
        logger.info("推送信息======>系统英文名：{" + systemCode + "}, 版本号："
                + handshakeVersionId + ", 推送条数：" + currentTotal + "， 结束标示：" + flag);
        //成功推送
        response.setResult("Success");
        response.setVersionNum(handshakeVersionId);
        response.setSavedCount(currentTotal);
        logger.info("数据推送【响应】参数======>：" + JSON.toJSONString(response));
        //分行推送
        if (systemCode != null && systemCode.length() > 3 && StringUtils.isEmpty(f)) {
            postingDataBranch(systemCode, requestJson);
        }
        return response;
    }

    public void postingDataBranch(String systemCode, String requestJson) {
        List<Dictionary> dictionaryList = dictionaryMapper.getdictByParentValue("orgCode");
        for (Dictionary dictionary: dictionaryList) {
            String code = dictionary.getCode().substring(0, dictionary.getCode().length()-2) + "_";
            if (systemCode.contains(code)) {
                //向分行发送json
                List<Dictionary> branchAddress = dictionaryMapper.getdictByParentValue("branchAddress");
                Future future = executor.submit(new Runnable() {
                    @Override
                    public void run() {
                        for (Dictionary dict : branchAddress) {
                            if (dict.getName().equalsIgnoreCase(dictionary.getName())) {
                                String url = "http://" + dict.getCode()+"/hdm/metedata/postData.do?flag=true";
                                String jsonStr = HttpUtils.sendPost2(url, requestJson);
                                logger.info("分行数据推送【响应】参数======>：" + jsonStr);
                            }
                        }
                    }
                });
            }
        }

    }
    public void handshakeBranch(String requestJson) {
        //向分行发送json
        List<Dictionary> branchAddress = dictionaryMapper.getdictByParentValue("branchAddress");
        Future future = executor.submit(new Runnable() {
            @Override
            public void run() {
                for (Dictionary dict : branchAddress) {
                    String url = "http://" + dict.getCode()+"/hdm/metedata/handShake.do?flag=true";
                    String jsonStr = HttpUtils.sendPost2(url, requestJson);
                    logger.info("分行握手响应参数======>：" + jsonStr);

                }
            }
        });

    }

    public void PostTableDataBranch(String systemCode, String requestJson) {
        List<Dictionary> dictionaryList = dictionaryMapper.getdictByParentValue("orgCode");
        for (Dictionary dictionary: dictionaryList) {
            String code = dictionary.getCode().substring(0, dictionary.getCode().length()-2) + "_";
            if (systemCode.contains(code)) {
                //向分行发送json
                List<Dictionary> branchAddress = dictionaryMapper.getdictByParentValue("branchAddress");
                Future future = executor.submit(new Runnable() {
                    @Override
                    public void run() {
                        for (Dictionary dict : branchAddress) {
                            if (dict.getName().equalsIgnoreCase(dictionary.getName())) {
                                String url = "http://" + dict.getCode()+"/hdm/metedata/postTable.do?flag=true";
                                String jsonStr = HttpUtils.sendPost2(url, requestJson);
                                logger.info("分行数据推送【响应】参数======>：" + jsonStr);
                            }
                        }
                    }
                });
            }
        }
    }

   /* public void postingDataBranch(List<TPushVersionlistTmp> versionList, List<TPushDatabaselistTmp> databaseList, List<TPushTableviewlistTmp> tableViewList,
                                  List<TPushColumnlistTmp> columnList, List<TPushSystemlistTmp> systemList, String[] overFlag) {
        Map<String, List<TPushSystemlistTmp>> branchTPushSystemlistTmp = systemList.stream()
                .filter(tPushSystemlistTmp -> tPushSystemlistTmp.getSystemCode().length()>3)
                .collect(Collectors.groupingBy(TPushSystemlistTmp :: getSystemCode));
        List<TPushDatabaselistTmp> databaseListB = new ArrayList<>();
        List<TPushTableviewlistTmp> tableListB = new ArrayList<>();
        List<TPushColumnlistTmp> columnListB = new ArrayList<>();
        for (Map.Entry<String, List<TPushSystemlistTmp>> entry : branchTPushSystemlistTmp.entrySet()) {
            String key = entry.getKey();
            List<TPushSystemlistTmp> value = entry.getValue();
            for (TPushSystemlistTmp tPushSystemlistTmp: value) {
                for (TPushDatabaselistTmp tPushDatabaselistTmp: databaseList) {
                    if (tPushDatabaselistTmp.getSystemId().equalsIgnoreCase(tPushSystemlistTmp.getSystemId())){
                        databaseListB.add(tPushDatabaselistTmp);
                    }
                }
            }
            for (TPushDatabaselistTmp tPushDatabaselistTmp: databaseListB) {
                for (TPushTableviewlistTmp tPushTableviewlistTmp: tableViewList) {
                    if (tPushTableviewlistTmp.getDatabaseId().equalsIgnoreCase(tPushDatabaselistTmp.getDatabaseId())) {
                        tableListB.add(tPushTableviewlistTmp);
                    }
                }
            }
            for (TPushTableviewlistTmp tPushTableviewlistTmp :tableListB) {
                for (TPushColumnlistTmp tTPushColumnlistTmp: columnList) {
                    if (tTPushColumnlistTmp.getTableViewId().equalsIgnoreCase(tPushTableviewlistTmp.getTableViewId())) {
                        columnListB.add(tTPushColumnlistTmp);
                    }
                }
            }
            BJPostingDataInfo bJPostingDataInfo = new BJPostingDataInfo();

            bJPostingDataInfo.setVersionList(versionList);
            bJPostingDataInfo.setSystemList(systemList);
            ObjectMapper objectMapper = new ObjectMapper();
            String jsonStr = objectMapper.writeValueAsString(bJPostingDataInfo);
            List<Dictionary> dictionaryList = dictionaryMapper.getdictByParentValue("orgCode");
            for (Dictionary dictionary: dictionaryList) {
                if (key.contains(dictionary.getName())) {

                }
            }
        }

    }*/

    /**
     * 根据版本号删除
     * @param versionId 版本号
     * @return
     */
    public boolean deteleRepeatData(String versionId) {
        //根据推送数据版本ID，删除该系统旧版本数据。 版本表不删除，保留推送版本记录
        try {
           systemlistTmpMapper.deleteByVersionId(versionId);
            databaselistTmpMapper.deleteByVersionId(versionId);
            tableviewlistTmpMapper.deleteByVersionId(versionId);
            columnlistTmpMapper.deleteByVersionId(versionId);
            subjectarealistTmpMapper.deleteByVersionId(versionId);
            managerlistTmpMapper.deleteByVersionId(versionId);
            indexlistTmpMapper.deleteByVersionId(versionId);
            dictgrouplistTmpMapper.deleteByVersionId(versionId);
            dictgroupitemlistTmpMapper.deleteByVersionId(versionId);
            dependencylistTmpMapper.deleteByVersionId(versionId);
            return true;
        } catch (RuntimeException e) {
            logger.error("数据推送删除旧版本数据失败！");
            throw new RuntimeException(e);
        }
    }

    /**
     * Json校验
     * @param requestJson
     * @return
     */
    private boolean validJson(String requestJson) {
        //校验JSON
        try {
            final ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.readTree(requestJson);
            return true;
        } catch (IOException e) {
            logger.error("【数据格式错误】：" + e.getMessage());
        }
        return false;
    }

    /**
     * 计算推送条数
     *
     * @param postingDataInfo
     * @return
     */
    private int currentTotal(BJPostingDataInfo postingDataInfo) {
        int total = 0;
        if (Objects.nonNull(postingDataInfo)) {
            List<TPushSystemlistTmp> systemList = postingDataInfo.getSystemList();
            List<TPushDatabaselistTmp> databaseList = postingDataInfo.getDatabaseList();
            List<TPushTableviewlistTmp> tableViewList = postingDataInfo.getTableViewList();
            List<TPushColumnlistTmp> columnList = postingDataInfo.getColumnList();
            List<TPushManagerlistTmp> managerList = postingDataInfo.getManagerList();
            List<TPushIndexlistTmp> indexList = postingDataInfo.getIndexList();
            List<TPushSubjectarealistTmp> subjectAreaList = postingDataInfo.getSubjectAreaList();
            List<TPushDictgrouplistTmp> dictGroupList = postingDataInfo.getDictGroupList();
            List<TPushDictgroupitemlistTmp> dictGroupItemList = postingDataInfo.getDictGroupItemList();
            List<TPushDependencylistTmp> dependencyList = postingDataInfo.getDependencyList();
            List<TPushVersionlistTmp> versionList = postingDataInfo.getVersionList();
            if (Objects.nonNull(systemList)) {
                total = total + systemList.size();
            }
            if (Objects.nonNull(databaseList)) {
                total = total + databaseList.size();
            }
            if (Objects.nonNull(tableViewList)) {
                total = total + tableViewList.size();
            }
            if (Objects.nonNull(columnList)) {
                total = total + columnList.size();
            }
            if (Objects.nonNull(managerList)) {
                total = total + managerList.size();
            }
            if (Objects.nonNull(indexList)) {
                total = total + indexList.size();
            }
            if (Objects.nonNull(subjectAreaList)) {
                total = total + subjectAreaList.size();
            }
            if (Objects.nonNull(dictGroupItemList)) {
                total = total + dictGroupItemList.size();
            }
            if (Objects.nonNull(dictGroupList)) {
                total = total + dictGroupList.size();
            }
            if (Objects.nonNull(dependencyList)) {
                total = total + dependencyList.size();
            }
            if (Objects.nonNull(versionList)) {
                total = total + versionList.size();
            }
        }
        return total;

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BJPosTableDataResponse PostTableData(String requestJson, String flag) {
        logger.info("<=================本次推送开始==================>：");
        BJPosTableDataResponse response = new BJPosTableDataResponse();
        /**
         * “body”:{“result”: “Success”,“message”:”连接成功”,“data” : {“acceptId”:”本次需求的唯一ID”          }}
         * “head”:{"adminUserId": "","agentBranchId": "",
         * ------------------------------------------------
         * “body”:{“result”: “Error”,“message”: “概略错误信息”,“data”: {“ acceptId”:”本次需求的唯一ID”}}
         * “head”:{"adminUserId": "","agentBranchId": "",
         * 只把必填的填一下就行 consumerId  retCode 和 consumerSeqNo  如果是异常返回的话可以再加一个retMsg
         * */
        //校验Json格式
        RetMetaBody retBody = new  RetMetaBody();
        RetMetaBodyData retData = new RetMetaBodyData();
        RetMetaHead retHead = new RetMetaHead();
        if (!validJson(requestJson)) {
            retHead.setConsumerId("");retHead.setRetCode("");retHead.setConsumerSeqNo("");retHead.setRetMsg("");
            retData.setAcceptId("");retBody.setData(retData);retBody.setResult("Error");
            retBody.setMessage("【数据格式错误】:" + requestJson);response.setBody(retBody);response.setHead(retHead);
            logger.info("数据推送响应参数：" + JSON.toJSONString(response));
            return response;
        }
    //    logger.info("数据推送【请求】参数======>：" + requestJson);

        //解析
        BJPostingTableDataInfo postingDataInfo = JSON.parseObject(requestJson, BJPostingTableDataInfo.class);

        //处理
        if (Objects.nonNull(postingDataInfo)) {
            //版本
            MetaBoby body =   postingDataInfo.getBody();
            MetaHead head = postingDataInfo.getHead();
            String acceptId = body.getAcceptId();
            List<MetaColumnInfo>  metaColumnInfos = body.getColumnList();
            logger.info(body.getAcceptId());
            logger.info(head.getConsumerId());
            String version_id = head.getVersionId();
            List<TPushColumnlistTmp> columnlist = new ArrayList<>();
            String systemId="",systemCode="",schemaId="",schemaCode="";
            String tableId="",tableCode="",columnId="",columnCode="",columnName="";
            String desenType="";
            if(null!=metaColumnInfos && metaColumnInfos.size()>=1){
              /*  “systemId”: “系统ID”,“systemCode”: “系统英文名”,“schemaId”: “库ID”,“schemaCode”: “库名”,“tableId”: “表ID”,
                “tableCode”: “表英文名”,“columnId”：”字段ID”,“columnCode”: “字段英文名”,“columnName”: “字段中文名”,“desenType”: “涉敏类型”*/
                for(MetaColumnInfo mc:metaColumnInfos){
                     systemId=mc.getSystemId();systemCode=mc.getSystemCode();schemaId=mc.getSchemaId();schemaCode=mc.getSchemaCode();
                     tableId=mc.getTableId();tableCode=mc.getTableCode();columnId=mc.getColumnId();columnCode=mc.getColumnCode();
                     desenType=mc.getDesenType();columnName=mc.getColumnName();
                    TPushColumnlistTmp TPC = new TPushColumnlistTmp();
                    TPC.setTableViewCode(tableCode);TPC.setColumnCode(columnCode);TPC.setColumnId(columnId);TPC.setVersionId(version_id);
                    TPC.setDesenType(desenType);TPC.setTableViewId(tableId);TPC.setColumnName(columnName);
                    columnlist.add(TPC);
                    //根据table_view_id 删掉数据，再insert进去
                }
                try {
                //    logger.info("getColumnId=:" + metaColumnInfos.get(0).getColumnId());
                    List<TPushTableviewlistTmp> tableList = tableviewlistTmpMapper.selectByTableViewId(tableId);
                    if (null == tableList || tableList.size() == 0) {//表不存在！
                        TPushTableviewlistTmp tb = new TPushTableviewlistTmp();
                        tb.setTableViewCode(tableCode);
                        tb.setTableViewId(tableId);
                        tb.setDatabaseCode(schemaCode);
                        tb.setDatabaseId(schemaId);
                        tb.setVersionId(version_id);
                        tableviewlistTmpMapper.insert(tb);
                        List<TPushDatabaselistTmp> databaseList = databaselistTmpMapper.selectByDatabaseId(schemaId);
                        if (null == databaseList || databaseList.size() == 0) {//库不存在！
                            TPushDatabaselistTmp db = new TPushDatabaselistTmp();
                            db.setVersionId(version_id);
                            db.setDatabaseCode(schemaCode);
                            db.setDatabaseId(schemaId);
                            db.setSystemCode(systemCode);
                            db.setSystemId(systemId);
                            databaselistTmpMapper.insert(db);
                            List<TPushSystemlistTmp> sysList = systemlistTmpMapper.selectBySystemId(systemId);
                            if (null == sysList || sysList.size() == 0) {//系统不存在！
                                TPushSystemlistTmp sy = new TPushSystemlistTmp();
                                sy.setSystemCode(systemCode);
                                sy.setVersionId(version_id);
                                sy.setSystemId(systemId);
                                systemlistTmpMapper.insert(sy);
                            }
                        }
                    }
                    columnlistTmpMapper.deleteByTableViewId(tableId);
                    columnlistTmpMapper.batchInsert(columnlist);
                }catch(Exception e){
                    retHead.setConsumerId(head.getConsumerId());retHead.setRetCode("9999");retHead.setConsumerSeqNo(head.getConsumerSeqNo());
                    retHead.setRetMsg("同步表异常：tableId="+tableId+"|versionId="+version_id+"|"+e.getMessage());
                    retData.setAcceptId("");retBody.setData(retData);retBody.setResult("Error");
                    retBody.setMessage("同步表异常：tableId="+tableId+"|versionId="+version_id+"|"+e.getMessage());response.setBody(retBody);response.setHead(retHead);
                    logger.info("数据推送响应参数：" + JSON.toJSONString(response));
                    return response;
                }
            }else{
                logger.info("MetaColumnInfos 为空！");
            }
            retHead.setConsumerId(head.getConsumerId());retHead.setRetCode("0000");retHead.setConsumerSeqNo(head.getConsumerSeqNo());
            retHead.setRetMsg("成功！");
            retData.setAcceptId(acceptId);retBody.setData(retData);retBody.setResult("Success");
            retBody.setMessage("成功！");response.setBody(retBody);response.setHead(retHead);
            logger.info("数据推送响应参数：" + JSON.toJSONString(response));
            if (systemCode != null && systemCode.length() > 3 && StringUtils.isEmpty(flag)) {
                PostTableDataBranch(systemCode, requestJson);
            }
        }else{
            retHead.setConsumerId("");retHead.setRetCode("9999");retHead.setConsumerSeqNo("");
            retHead.setRetMsg("数据获取为空！");
            retData.setAcceptId("");retBody.setData(retData);retBody.setResult("Error");
            retBody.setMessage("数据获取为空！");response.setBody(retBody);response.setHead(retHead);
            logger.info("数据推送响应参数：" + JSON.toJSONString(response));
            return response;
        }

        /*这是统一报文的规格，只把必填的填一下就行 consumerId  retCode 和 consumerSeqNo  如果是异常返回的话可以再加一个retMsg*/

        return response;
    }



  /*  private void deleteColInsertCol(String tableViewId,List<TPushColumnlistTmp> columnlist) throws Exception {
        try{
            columnlistTmpMapper.deleteByTableViewId(tableViewId);
            columnlistTmpMapper.batchInsert(columnlist);
        }catch (Exception e){
            throw new Exception(e.getMessage());
        }

    }

    public void deleteColInsertCol2(String tableViewId,List<TPushColumnlistTmp> columnlist)   {
            columnlistTmpMapper.deleteByTableViewId(tableViewId);
            columnlistTmpMapper.batchInsert(columnlist);

    }*/

    public static void main(String[] args) {
        String  aa = "qer'1212";
        aa = aa.replace("'","");
        System.out.println(aa);
    }


//    public static String postData(BJMateDataPushImpl main) {
//        String result = main.PostingData(postMessage);
//        return result;
//    }

    @Transactional
    public BJPostingDataResponse postSysAndRoomGroup(String requestJson, String createdName) {
        BJPostingDataResponse response = new BJPostingDataResponse();
        logger.info("请求参数list：" + requestJson);
        //校验Json格式
        if (!validJson(requestJson)) {
            response.setResult("Error");
            response.setVersionNum(HandshakeInfo.get("versionId"));
            response.setMessage("【数据格式错误】:" + requestJson);
            logger.info("数据推送响应参数：" + JSON.toJSONString(response));
            return response;
        }

        JSONObject json = JSONObject.parseObject(requestJson);

        String systemList = json.getString("systemList");
        ArrayList<JSONObject> objectList=JSON.parseObject(systemList, ArrayList.class);
        ArrayList<ABasSys> createABasSys = new ArrayList<>();
        ArrayList<ABasSys> updateABasSys = new ArrayList<>();
        ArrayList<ABasSys> delABasSys = new ArrayList<>();

        try {
            for (JSONObject jsonObject : objectList) {
                logger.info("请求参数object：" + jsonObject);
                ABasSys aBasSys = new ABasSys();

                aBasSys.setSysName(jsonObject.getString("systemName"));
                aBasSys.setYdCode(jsonObject.getString("systemCode"));
                aBasSys.setOperType(jsonObject.getString("operType"));
                aBasSys.setCreateName("mk_test2");
                Date date = new Date();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                String formattedDate = sdf.format(date);
                aBasSys.setCreateTime(formattedDate);
                // 系统所属科室
                String systemLevel = jsonObject.getString("systemLevel");
                List<ABasShiInfo> aBasShiInfoList = aBasShiInfoMapper.selectAbasShiInfoAll();
                for (ABasShiInfo aBasShiInfo : aBasShiInfoList) {
                    if (systemLevel.equalsIgnoreCase(aBasShiInfo.getShiName())) {
                        aBasSys.setBelonggkeshi(aBasShiInfo.getShiCode());
                    }
                }
                // 给ORGTAG赋值
                if (aBasSys.getYdCode().length() > 3) {
                    List<Dictionary> dictionaryList = dictionaryMapper.getdictByParentValue("orgCode");
                    for (Dictionary dictionary: dictionaryList) {
                        if (aBasSys.getSysName().contains(dictionary.getName())) {
                            aBasSys.setOrgTag(dictionary.getCode());
                        }
                    }
                } else {
                    aBasSys.setOrgTag("ZHJG");
                }

                List<String> ydCodeList = aBasSysMapper.selectAbasSysAll();
                if (aBasSys.getOperType().equalsIgnoreCase("0")) {
                    if (ydCodeList.contains(aBasSys.getYdCode())) {
                        updateABasSys.add(aBasSys);
                    } else {
                        Integer max = aBasSysMapper.queryMaxId();
                        Integer mmax = max + 1;
                        aBasSysMapper.updateMaxId(mmax, max);
                        aBasSys.setId(mmax.toString());
                        createABasSys.add(aBasSys);
                    }
                }

                if (aBasSys.getOperType().equalsIgnoreCase("1")) {
                    aBasSys.setRemarks("DEL");
                    delABasSys.add(aBasSys);
                }

                if (aBasSys.getOperType().equalsIgnoreCase("2")) {
                    updateABasSys.add(aBasSys);
                }
            }

            if (createABasSys.size() > 0) {
               /* for (ABasSys aBasSys : createABasSys) {
                    aBasSysMapper.insertABasSys(aBasSys);
                }*/
                aBasSysMapper.batchInsertABasSys(createABasSys);
            }

            if (delABasSys.size() > 0) {
                aBasSysMapper.batchDelABasSys(delABasSys);
            }

            if (updateABasSys.size() > 0) {
                aBasSysMapper.batchUpdateABasSys(updateABasSys);
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.setResult("Error");
            response.setVersionNum(HandshakeInfo.get("versionId"));
            response.setMessage("【解析错误】:" + e.getMessage());
            logger.info("数据推送响应参数：" + JSON.toJSONString(response));
            return response;
        }
        //成功推送
        int total = createABasSys.size() + updateABasSys.size() + delABasSys.size();
        response.setResult("Success");
        response.setVersionNum(HandshakeInfo.get("versionId"));
        response.setSavedCount(total);
        logger.info("数据推送【响应】参数======>：" + JSON.toJSONString(response));

        return response;
    }

    /**
     * 总行通过systemid查到版本系统数据库表字段数据同步给分行
     * @param requestJson
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String postDataBranch(String requestJson) {

        logger.info("请求参数list：" + requestJson);
        BJPostingDataInfo postingDataInfo = JSON.parseObject(requestJson, BJPostingDataInfo.class);
        if (Objects.nonNull(postingDataInfo)) {
            //版本
            List<TPushVersionlistTmp> versionList = postingDataInfo.getVersionList();
            String versionId = "";
            if (!versionList.isEmpty()) {
                versionId = versionList.get(0).getVersionId();
                versionlistTmpMapper.deleteByVersionId(versionList.get(0).getVersionId());
                versionlistTmpMapper.batchInsert(versionList);
            }
            List<TPushSystemlistTmp> systemList = postingDataInfo.getSystemList();
            if (!systemList.isEmpty()) {
                systemlistTmpMapper.deleteByVersionId(versionId);
                //存入数据库
                systemlistTmpMapper.batchInsert(systemList);
            }
            //数据库
            List<TPushDatabaselistTmp> databaseList = postingDataInfo.getDatabaseList();
            if (!databaseList.isEmpty()) {
                databaselistTmpMapper.deleteByVersionId(versionId);
                databaselistTmpMapper.batchInsert(databaseList);
            }

            //数据库表
            List<TPushTableviewlistTmp> tableViewList = postingDataInfo.getTableViewList();
            if (!tableViewList.isEmpty()) {
                tableviewlistTmpMapper.deleteByVersionId(versionId);
                tableviewlistTmpMapper.batchInsert(tableViewList);
            }

            //数据库字段
            List<TPushColumnlistTmp> columnList = postingDataInfo.getColumnList();
            if (!columnList.isEmpty()) {
                columnlistTmpMapper.deleteByVersionId(versionId);
                if (!tableViewList.isEmpty()) {
                    for (TPushTableviewlistTmp tPushTableviewlistTmp: tableViewList) {
                        columnlistTmpMapper.deleteByTableViewId(tPushTableviewlistTmp.getTableViewId());
                    }
                }
                columnlistTmpMapper.batchInsert(columnList);
            }

        }
        return "分行同步成功";
    }

}
