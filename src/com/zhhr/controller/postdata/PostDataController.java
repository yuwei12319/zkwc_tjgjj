package com.zhhr.controller.postdata;

import com.zhhr.controller.BaseController;
import com.zhhr.controller.sys.UsersController;
import com.zhhr.entity.*;
import com.zhhr.service.BJMateDataPushService;
import com.zhhr.service.DatabaseConfigService;
import com.zhhr.service.ParametersService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


/**
 * 元数据平台推送对接
 */
@RestController
@RequestMapping("/metedata")
public class PostDataController extends BaseController {
    private static org.apache.log4j.Logger logger = org.apache.log4j.Logger.getLogger(PostDataController.class);
    @Resource
    private BJMateDataPushService bjMateDataPushService;

    @Resource
    private ParametersService parametersService;
    @Resource
    private DatabaseConfigService databaseConfigService;


    /**
     * 握手
     *
     * @param requestJson
     * @return
     */
    @RequestMapping(value = "/handShake", method = RequestMethod.POST)
    public BJHandshakeResponse handShake(@RequestBody String requestJson, @RequestParam(required = false, defaultValue = "") String flag) {
        return bjMateDataPushService.Handshake(requestJson, flag);
    }


    /**
     * 数据推送接收
     *
     * @param requestJson
     * @return
     */
    @RequestMapping(value = "/postData", method = RequestMethod.POST)
    public BJPostingDataResponse postData(@RequestBody String requestJson, @RequestParam(required = false, defaultValue = "") String flag) {
        return bjMateDataPushService.PostingData(requestJson, flag);
    }

    /**
     * 数据推送接收
     *
     * @param requestJson
     * @return
     */
    @RequestMapping(value = "/postTable", method = RequestMethod.POST)
    public BJPosTableDataResponse postTable(@RequestBody String requestJson, @RequestParam(required = false, defaultValue = "") String flag) {
        return bjMateDataPushService.PostTableData(requestJson, flag);
    }

    /**
     * 系统和室组数据推送接收
     *
     * @param requestJson
     * @return
     */
    @RequestMapping(value = "/postSysAndRoomGroup", method = RequestMethod.POST)
    public BJPostingDataResponse postSysAndRoomGroup(@RequestBody String requestJson) {
        //String createdName = (((Users)session.getAttribute("user")).getUserName());
        return bjMateDataPushService.postSysAndRoomGroup(requestJson, null);
    }

    @RequestMapping(value = "/postDataBranch", method = RequestMethod.POST)
    public void postDataBranch(@RequestBody String requestJson) {
        try {
            String res = bjMateDataPushService.postDataBranch(requestJson);
            this.easyui_outJsonByMsg(res);
        } catch (Exception e){
            e.printStackTrace();
            this.outJsonByErrorMsg(null,e,e.getMessage());
        }

    }

    /**
     * 自动同步更新沙箱对应的配置任务中的字段及涉敏类型。只增加与更新，不做删除。
     * @param requestJson
     */
    @RequestMapping(value = "/auotSyncMetaSandBoxElementInfo", method = RequestMethod.GET)
    public void auotSyncMetaSandBoxElementInfo(@RequestBody String requestJson) {

        String getTabsSql = "";
        String getColElementSql = "";


        //@Resource
       // private  ParametersService parametersService;
        DatabaseActivitiesKey key = new DatabaseActivitiesKey();
        key.setActivity("GETSANDBOXTABS");key.setDataBase("MYSQL");
        DatabaseActivities data  = databaseConfigService.selectByPrimaryKey(key);
        getTabsSql = data.getSqlStatement();

        key.setActivity("GETSANDBOXCOLS");key.setDataBase("MYSQL");
         data  = databaseConfigService.selectByPrimaryKey(key);
        getColElementSql = data.getSqlStatement();
        try {
           List<Map> tables = parametersService.querySQL(getTabsSql);
            for(Map map:tables){
               String sysCode = (String) map.get("system_code");
               String dataBaseName = (String) map.get("database_code");
               String tableName = (String) map.get("table_view_code");

               logger.info("sysCode=:"+sysCode+"|dataBaseName=:"+dataBaseName+"|tableName=:"+tableName);
               List<Map> colList = new ArrayList<>();
                getColElementSql = getColElementSql.replace("$DATABASENAME",dataBaseName).replace("$SYSCODE",sysCode).replace("$TABLENAME",tableName);
                logger.info("getColElementSql=:"+getColElementSql);
                colList = parametersService.querySQL(getColElementSql);
                databaseConfigService.updateSandBoxTabCols(tableName,colList);
            }


            String res = bjMateDataPushService.postDataBranch(requestJson);
            this.easyui_outJsonByMsg(res);
        } catch (Exception e){
            e.printStackTrace();
            this.outJsonByErrorMsg(null,e,e.getMessage());
        }

    }




}
