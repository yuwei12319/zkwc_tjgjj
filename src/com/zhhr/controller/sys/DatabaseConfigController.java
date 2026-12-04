package com.zhhr.controller.sys;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.DatabaseActivities;
import com.zhhr.entity.DatabaseActivitiesKey;
import com.zhhr.entity.Dictionary;
import com.zhhr.entity.Users;
import com.zhhr.service.DatabaseConfigService;
import com.zhhr.service.DictionaryService;
import com.zhhr.util.UUIDUtil;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * 数据库配置
 * 2024-04-19
 */
@Controller
@RequestMapping("/sys/db-config")
public class DatabaseConfigController extends BaseController {
    private static Logger logger = Logger.getLogger(DatabaseConfigController.class);

    private static final String TYPE_DB = "databaseType";

    @Resource
    private DictionaryService dictionaryService;

    @Resource
    private DatabaseConfigService databaseConfigService;

    /**
     * 查数据库
     */
    @RequestMapping("/getDatabase")
    public void getDatabase(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = false, defaultValue = "") String search) throws Exception {

        String parentId = "";
        Dictionary dbDict = dictionaryService.getDictByCode(TYPE_DB);
        if(dbDict != null) {
            parentId = dbDict.getId();
        }
        PageHelper.startPage(page, rows);
        search = search == null ? search : search.replace("_","\\_");
        List<Dictionary> dictList = dictionaryService.getByParentIdSearch(parentId, search);
        PageInfo<Dictionary> pi = new PageInfo<Dictionary>(dictList);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "","yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 查活动名称和执行SQL
     */
    @RequestMapping("/getActivities")
    public void getActivities(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String database) throws Exception {
        PageHelper.startPage(page, rows);
        List<DatabaseActivities> activitiesList = databaseConfigService.getActivitiesByDatabase(database);
        PageInfo<DatabaseActivities> pi = new PageInfo<DatabaseActivities>(activitiesList);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "","yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 添加活动名称和执行SQL
     * @param activity
     */
    @RequestMapping("/addActivity")
    public void addActivity(DatabaseActivities activity){
        if(getByDataBaseActivity(activity.getDataBase(), activity.getActivity()) != null) {
            this.easyui_outJsonByErrorMsg("数据库" + activity.getDataBase() + "活动名称" + activity.getActivity().toUpperCase() + "已存在, 请重新输入");
            return;
        }
        logger.info("Add dataBase: " + activity.getDataBase() + ", activity: " + activity.getActivity().toUpperCase() +
                ", sql: " + activity.getSqlStatement());
        activity.setActivity(activity.getActivity().toUpperCase().trim());
        //从session获取用户
        Users user = (Users) this.session.getAttribute("user");
        Date date = new Date();
        activity.setCreatedBy(user.getUserLogin());
        activity.setCreationDate(date);
        activity.setLastUpdatedBy(user.getUserLogin());
        activity.setLastUpdateDate(date);
        //添加活动
        int count = databaseConfigService.addActivity(activity);
        if(count == 1){
            this.easyui_outJsonByMsg("添加成功");
        }else{
            this.easyui_outJsonByErrorMsg("添加失败");
        }
    }

    /**
     * 根据数据库名和活动名称查
     * @param dataBase
     * @param activity
     * @return
     */
    private DatabaseActivities getByDataBaseActivity(String dataBase, String activity) {
        DatabaseActivitiesKey dak = new DatabaseActivitiesKey();
        dak.setActivity(activity + "");
        dak.setDataBase(dataBase + "");
        return databaseConfigService.selectByPrimaryKey(dak);
    }


    /**
     * 回显活动名称和执行SQL
     */
    @RequestMapping("/getActivity")
    public void getActivity(@RequestParam(required = true) String db, @RequestParam(required = true) String activity) {
        DatabaseActivities da = getByDataBaseActivity(db, activity);
        this.easyui_outJson(da);
    }

    /**
     * 活动名称和执行SQL
     * @param activity
     */
    @RequestMapping("/updateActivity")
    public void updateActivity(DatabaseActivities activity){
        logger.info("Update dataBase: " + activity.getDataBase() + ", activity: " + activity.getActivity().toUpperCase() +
                ", sql: " + activity.getSqlStatement());
        //从session获取用户
        Users user = (Users) this.session.getAttribute("user");
        Date date = new Date();
        activity.setLastUpdatedBy(user.getUserLogin());
        activity.setLastUpdateDate(date);
        //添加活动
        int count = databaseConfigService.updateByPrimaryKeySelective(activity);
        if(count == 1){
            this.easyui_outJsonByMsg("更新成功");
        }else {
            this.easyui_outJsonByErrorMsg("更新失败");
        }
    }

    // 删除活动名称和执行SQL
    @RequestMapping("/deleteActivity")
    public void deleteByPrimaryKey(@RequestParam(required = true) String db , @RequestParam(required = true) String[] activities) {
        logger.info("Update activities " + Arrays.toString(activities) + ", dataBase:" + db);
        int flag = 0;
        for (String activity : activities) {
            DatabaseActivitiesKey dak = new DatabaseActivitiesKey();
            dak.setActivity(activity);
            dak.setDataBase(db);
            flag = databaseConfigService.deleteActivity(dak);
            if(flag < 1) {
                this.easyui_outJsonByErrorMsg("删除失败");
                return;
            }
        }
        this.easyui_outJsonByMsg("删除成功");
    }
}