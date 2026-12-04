package com.zhhr.controller.show;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.*;
import com.zhhr.service.ColumnPermissionService;
import com.zhhr.service.DatabaseShowService;
import com.zhhr.service.TaskService;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.vo.FirstDatabaseShowBean;
import com.zhhr.vo.SecondDatabaseShowBean;
import com.zhhr.vo.TaskBean;
import org.apache.tools.ant.types.resources.StringResource;
import org.json.JSONException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/show/databaseshow")
public class DataBaseShowController extends BaseController {
    @Resource
    private DatabaseShowService databaseShowService;

    @RequestMapping("/getFirstDatabasePage")
    public void getFirstDatabasePage(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String versionNum,
            @RequestParam(required = true, defaultValue = "") String versionDesc,
            @RequestParam(required = true, defaultValue = "") String versionTime,
            @RequestParam(required = true, defaultValue = "") String createTime,
            @RequestParam(required = true, defaultValue = "") String systemName,
            @RequestParam(required = true, defaultValue = "") String systemCode,
            @RequestParam(required = true, defaultValue = "") String systemParentName,
            @RequestParam(required = true, defaultValue = "") String systemParentCode,
            @RequestParam(required = true, defaultValue = "") String department,
            @RequestParam(required = true, defaultValue = "") String systemGroupName,
            @RequestParam(required = true, defaultValue = "") String systemOfficeName) {
        // 17-05-25 qsf 后台排序
        // //////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "SYSTEM_NAME"
                : request.getParameter("sort");
        if(sort.equals("versionNum")){
            sort = "VERSION_NUM";
        }else if(sort.equals("versionDesc")){
            sort = "VERSION_DESC";
        }else if(sort.equals("versionTime")){
            sort = "VERSION_TIME";
        }else if(sort.equals("createTime")){
            sort = "CREATE_TIME";
        }else if(sort.equals("systemName")){
            sort = "SYSTEM_NAME";
        }else if(sort.equals("systemCode")){
            sort = "SYSTEM_CODE";
        }else if(sort.equals("systemParentName")){
            sort = "SYSTEM_PARENT_NAME";
        }else if(sort.equals("systemParentCode")){
            sort = "SYSTEM_PARENT_CODE";
        }else if(sort.equals("department")){
            sort = "DEPARTMENT";
        }else if(sort.equals("systemGroupName")){
            sort = "SYSTEM_GROUP_NAME";
        }else if(sort.equals("systemOfficeName")){
            sort = "SYSTEM_OFFICE_NAME";
        }
        String order = (request.getParameter("order") == null) ? "DESC"
                : request.getParameter("order");
        // /////////////////////////////////////////////////
        PageHelper.startPage(page, rows);
        PageInfo<FirstDatabaseShowBean> pi = null;
        pi = databaseShowService.getFirstDatabasePage(versionNum,versionDesc,versionTime,createTime,systemName,systemCode,systemParentName,systemParentCode,department,systemGroupName,systemOfficeName,sort, order);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
                "yyyy-MM-dd HH:mm:ss");
    }

    @RequestMapping("/getSecondDatabasePage")
    public void getSecondDatabasePage(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String databaseCode,
            @RequestParam(required = true, defaultValue = "") String databaseName,
            @RequestParam(required = true, defaultValue = "") String systemCode,
            @RequestParam(required = true, defaultValue = "") String tableviewName,
            @RequestParam(required = true, defaultValue = "") String tableviewCode,
            @RequestParam(required = true, defaultValue = "") String tableviewdataMean,
            @RequestParam(required = true, defaultValue = "") String tableviewAnnotation,
            @RequestParam(required = true, defaultValue = "") String tableDesc) {
        // 17-05-25 qsf 后台排序
        // //////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "TABLE_VIEW_NAME"
                : request.getParameter("sort");
        if(sort.equals("databaseCode")){
            sort = "DATABASE_CODE";
        }else if(sort.equals("databaseName")){
            sort = "DATABASE_NAME";
        }else if(sort.equals("systemCode")) {
            sort = "SYSTEM_CODE";
        }else if(sort.equals("tableviewName")){
            sort = "TABLE_VIEW_NAME";
        }else if(sort.equals("tableviewCode")){
            sort = "TABLE_VIEW_CODE";
        }else if(sort.equals("tableviewdataMean")){
            sort = "TABLE_VIEW_DATA_MEAN";
        }else if(sort.equals("tableviewAnnotation")){
            sort = "TABLE_VIEW_ANNOTATION";
        }else if(sort.equals("tableDesc")){
            sort = "TABLE_DESC";
        }
        String order = (request.getParameter("order") == null) ? "DESC"
                : request.getParameter("order");
        // /////////////////////////////////////////////////
        String systemId = request.getParameter("systemId");
        PageHelper.startPage(page, rows);
        PageInfo<SecondDatabaseShowBean> pi = null;
        pi = databaseShowService.getSecondDatabasePage(databaseCode,databaseName,systemCode,tableviewName,tableviewCode,tableviewdataMean,tableviewAnnotation,tableDesc,systemId,sort,order);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
                "yyyy-MM-dd HH:mm:ss");
    }
    @RequestMapping("/getThirdDatabasePage")
    public void getThirdDatabasePage(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String columnName,
            @RequestParam(required = true, defaultValue = "") String columnCode,
            @RequestParam(required = true, defaultValue = "") String datamean,
            @RequestParam(required = true, defaultValue = "") String dataType,
            @RequestParam(required = true, defaultValue = "") String tableViewCode,
            @RequestParam(required = true, defaultValue = "") String desenType,
            @RequestParam(required = true, defaultValue = "") String createTime) {
        // 17-05-25 qsf 后台排序
        // //////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "COLUMN_NAME"
                : request.getParameter("sort");
        if(sort.equals("columnName")){
            sort = "COLUMN_NAME";
        }else if(sort.equals("columnCode")){
            sort = "COLUMN_CODE";
        }else if(sort.equals("datamean")) {
            sort = "DATAMEAN";
        }else if(sort.equals("dataType")){
            sort = "DATA_TYPE";
        }else if(sort.equals("tableViewCode")){
            sort = "TABLE_VIEW_CODE";
        }else if(sort.equals("createTime")){
            sort = "CREATE_TIME";
        }
        String order = (request.getParameter("order") == null) ? "DESC"
                : request.getParameter("order");
        // /////////////////////////////////////////////////
        String tableviewId = request.getParameter("tableviewId");
        String versionId = request.getParameter("versionId");
        PageHelper.startPage(page, rows);
        PageInfo<ThirdDatabaseShow> pi = null;
        pi = databaseShowService.getThirdDatabasePage(columnName,columnCode,datamean,dataType,tableViewCode,desenType,tableviewId,versionId,sort,order,createTime);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
                "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 通过systemId查询版本,系统,数据库,表，字段数据
     */
    @RequestMapping("/getBySystemId")
    public void getBySystemId(@RequestParam("systemId")String systemId){

        try {
            String result = databaseShowService.getBySystemId(systemId);
            if (result == "") {
                this.easyui_outJsonByMsg("分行同步失败");
            }else {
                org.json.JSONObject jsonObject = new org.json.JSONObject(result);
                String success = jsonObject.getString("success");
                String message = jsonObject.getString("message");
                if (success.equalsIgnoreCase("true")) {
                    this.easyui_outJsonByMsg(message);
                } else {
                    this.outJsonByErrorMsg(null,null,message);
                }
            }
        } catch (JSONException e) {
            e.printStackTrace();
            this.outJsonByErrorMsg(null,e,e.getMessage());
        }

    }


}
