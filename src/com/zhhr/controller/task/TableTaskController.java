package com.zhhr.controller.task;

import java.io.ByteArrayOutputStream;
import java.io.UnsupportedEncodingException;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;

import com.cirrodata.utils.CirroDataBroker;
import com.core.utils.DBUtils;
import com.core.utils.StringEncrypter;
import com.file.importtodb.cirrodata.FileImportToCirroDataThread;
import com.hdfs.utils.HdfsBroker;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.*;
import com.zhhr.quartz.QuartzManager;
import com.zhhr.service.*;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.quartz.SchedulerException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;

import com.core.mask.TableTaskManager;
import com.core.mask.bean.TableTaskMsg;
import com.core.pretreatment.PreTableTaskManager;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.UbLogUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.TableTaskBean;
import com.zhhr.vo.TableTaskErrorinfoBean;

@Controller
@RequestMapping("/table/task")
public class TableTaskController extends BaseController {
    /**
     *
     */

    private static Logger logger = Logger.getLogger(TableTaskController.class);
    private static final long serialVersionUID = -6775607692072556480L;
    @Resource
    private TableTaskService tableTaskService;
    @Resource
    private TaskService taskService;

    @Resource
    private DesensitizeTaskService desensitizeTaskService;

    /**
     * 条件查询
     *
     * @param page
     * @param rows
     * @param tableTask
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @RequestMapping("getTabTaskPageByContition")
    public void getTabTaskPageByContition(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @ModelAttribute("tableTask") TableTaskBean tableTask) {
        //17-05-25 qsf  后台排序
        ////////////////////////////////////////////////////
        //DISABLE_STATUS,seq_level desc,bussine_type,TABLE_NAME
        String sort = (request.getParameter("sort") == null) ? "htt.DISABLE_STATUS,htt.seq_level desc,htt.bussine_type,htt.TABLE_NAME" : request.getParameter("sort");
        sort = LoginSecurityValiUtil.getXmlTableName(sort);
        String order = (request.getParameter("order") == null) ? "DESC" : request.getParameter("order");
        //////////////////////////////////////////

        PageHelper.startPage(page, rows);
        List<TableTask> tableTaskList = new ArrayList();
//		String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");
//		if("MSMODEL".equals(dealModel)){
//			tableTaskList = tableTaskService.getTabTaskPageByContitionMs(tableTask,sort,order);
//		}else{

        String table_name = tableTask.getTableName();
        table_name = (null == table_name ? null : table_name.replace("_", "\\_"));

        tableTask.setTableName(table_name);

        tableTaskList = tableTaskService.getTabTaskPageByContition(tableTask, sort, order);

        List<TableTask> tableTaskList2 = new ArrayList();
        for (TableTask task : tableTaskList) {
            if (task.getRetmessage() != null) {
                task.setRetmessage(task.getRetmessage().replace("<", "").replace(">", ""));
            }
            fillDetailCounts(task);
            tableTaskList2.add(task);
        }
        PageInfo<TableTask> pi = new PageInfo<TableTask>(tableTaskList);
        this.easyui_outPageJsonByMsg(tableTaskList2, pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");

    }

    /**
     * 任务详情行数统计：应脱行数=源表数据量，已脱行数=目标表数据量，
     * 失败行数仅在表任务状态为5（失败）时按“应脱-已脱”推导，其余状态记0。
     * 该推导不修改数据库字段，仅用于页面展示与报告导出。
     */
    private static void fillDetailCounts(TableTask tableTask) {
        long source = tableTask.getSourceCount() == null ? 0L : tableTask.getSourceCount();
        long target = tableTask.getTargetCount() == null ? 0L : tableTask.getTargetCount();
        Integer status = tableTask.getStatus();
        long failed = (status != null && status == 5) ? Math.max(source - target, 0L) : 0L;
        tableTask.setShouldCount(source);
        tableTask.setMaskedCount(target);
        tableTask.setFailedCount(failed);
    }

    /**
     * 任务详情页顶部汇总条：按整个任务的所有表任务合计。
     */
    @RequestMapping("getTaskRowStat")
    public void getTaskRowStat(@RequestParam(required = true) String taskId) {
        try {
            List<TableTask> list = tableTaskService.getTableTaskByTaskId(taskId);
            long should = 0L, masked = 0L, failed = 0L;
            if (list != null) {
                for (TableTask task : list) {
                    fillDetailCounts(task);
                    should += task.getShouldCount();
                    masked += task.getMaskedCount();
                    failed += task.getFailedCount();
                }
            }
            Map<String, Object> result = new HashMap<String, Object>();
            result.put("success", true);
            result.put("shouldCount", should);
            result.put("maskedCount", masked);
            result.put("failedCount", failed);
            this.easyui_outJson(result);
        } catch (Exception e) {
            logger.error("getTaskRowStat error: " + e.toString());
            this.easyui_outJsonByErrorMsg("统计任务行数失败");
        }
    }

    /**
     * 一键导出任务详情报告（Excel）。报告包含任务概况与全部表任务明细。
     */
    @SuppressWarnings("deprecation")
    @RequestMapping("exportTaskDetailReport")
    public void exportTaskDetailReport(@RequestParam(required = true) String taskId,
                                       HttpServletResponse response) {
        try {
            Task task = taskService.selectByPrimaryKey(taskId);
            List<TableTask> tableTasks = tableTaskService.getTableTaskByTaskId(taskId);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            HSSFWorkbook wb = new HSSFWorkbook();

            HSSFSheet head = wb.createSheet("任务概况");
            String[][] headRows = {
                    {"项目", "内容"},
                    {"任务ID", task == null ? taskId : nullToEmpty(task.getId())},
                    {"任务名称", task == null ? "" : nullToEmpty(task.getTaskName())},
                    {"任务编号", task == null ? "" : nullToEmpty(task.getTaskNo())},
                    {"任务类型", task == null ? "" : taskTypeLabel(nullToEmpty(task.getTaskType()))},
                    {"创建人", task == null ? "" : nullToEmpty(task.getCreatedBy())},
                    {"创建时间", task == null || task.getCreationDate() == null ? "" : sdf.format(task.getCreationDate())},
                    {"开始时间", task == null || task.getStartDate() == null ? "" : sdf.format(task.getStartDate())},
                    {"结束时间", task == null || task.getEndDate() == null ? "" : sdf.format(task.getEndDate())},
                    {"任务状态", task == null || task.getStatus() == null ? "" : String.valueOf(task.getStatus())},
                    {"执行次数", task == null || task.getExecuteCount() == null ? "0" : String.valueOf(task.getExecuteCount())},
                    {"应脱行数合计", ""},
                    {"已脱行数合计", ""},
                    {"失败行数合计", ""},
                    {"执行结果说明", task == null ? "" : nullToEmpty(task.getRetmessage())},
                    {"备注信息", task == null ? "" : nullToEmpty(task.getDescription())}
            };
            for (int i = 0; i < headRows.length; i++) {
                HSSFRow row = head.createRow(i);
                for (int j = 0; j < 2; j++) {
                    row.createCell(j).setCellValue(headRows[i][j]);
                }
            }

            HSSFSheet detail = wb.createSheet("表任务明细");
            String[] titles = {"序号", "表名称", "表所有者", "目标表", "业务类型", "脱敏方式",
                    "执行次数", "应脱行数", "已脱行数", "失败行数", "状态", "开始时间", "结束时间", "返回信息"};
            HSSFRow titleRow = detail.createRow(0);
            for (int j = 0; j < titles.length; j++) {
                titleRow.createCell(j).setCellValue(titles[j]);
            }
            long should = 0L, masked = 0L, failed = 0L;
            if (tableTasks != null) {
                for (int i = 0; i < tableTasks.size(); i++) {
                    TableTask t = tableTasks.get(i);
                    fillDetailCounts(t);
                    should += t.getShouldCount();
                    masked += t.getMaskedCount();
                    failed += t.getFailedCount();
                    HSSFRow row = detail.createRow(i + 1);
                    String[] values = {
                            String.valueOf(i + 1),
                            nullToEmpty(t.getTableName()),
                            nullToEmpty(t.getTableOwner()),
                            nullToEmpty(t.getTargetTableName()),
                            nullToEmpty(t.getBussineType()),
                            nullToEmpty(t.getMaskWay()),
                            t.getExecuteCount() == null ? "0" : String.valueOf(t.getExecuteCount()),
                            String.valueOf(t.getShouldCount()),
                            String.valueOf(t.getMaskedCount()),
                            String.valueOf(t.getFailedCount()),
                            t.getStatus() == null ? "" : String.valueOf(t.getStatus()),
                            t.getStartDate() == null ? "" : sdf.format(t.getStartDate()),
                            t.getEndDate() == null ? "" : sdf.format(t.getEndDate()),
                            nullToEmpty(t.getRetmessage())
                    };
                    for (int j = 0; j < values.length; j++) {
                        HSSFCell cell = row.createCell(j);
                        if (j >= 6 && j <= 9 && values[j].matches("\\d+")) {
                            cell.setCellValue(Double.parseDouble(values[j]));
                        } else {
                            cell.setCellValue(values[j]);
                        }
                    }
                }
            }
            head.getRow(11).getCell(1).setCellValue(should);
            head.getRow(12).getCell(1).setCellValue(masked);
            head.getRow(13).getCell(1).setCellValue(failed);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            byte[] bytes = out.toByteArray();
            out.close();

            String fileName = "任务详情报告_" + taskId + ".xls";
            response.setContentType("application/vnd.ms-excel;charset=UTF-8");
            response.setHeader("Content-Disposition", "attachment;filename="
                    + new String(fileName.getBytes("UTF-8"), "ISO-8859-1"));
            response.setContentLength(bytes.length);
            response.getOutputStream().write(bytes);
            response.getOutputStream().flush();
        } catch (Exception e) {
            logger.error("exportTaskDetailReport error: " + e.toString());
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String taskTypeLabel(String taskType) {
        if ("DB_TO_DB".equals(taskType)) return "库到库";
        if ("DB_TO_FILE".equals(taskType)) return "库到文件";
        if ("FILE_TO_DB".equals(taskType)) return "文件到库";
        if ("FILE_TO_FILE".equals(taskType)) return "文件到文件";
        if ("LOCALDB".equals(taskType)) return "本地库";
        return taskType;
    }

    /**
     * 根据tableid查询个体
     *
     * @param id
     * @return
     */
    @RequestMapping("selectByPrimaryKey")
    public void selectByPrimaryKey(String id) {
        TableTask tableTask = null;
        String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");
        if ("MSMODEL".equals(dealModel)) {
            tableTask = tableTaskService.selectMsByPrimaryKey(id);
        } else {
            tableTask = tableTaskService.selectByPrimaryKey(id);
        }

        this.easyui_outJson(tableTask);
    }

    /**
     * 修改执行条件
     */

    @RequestMapping("updateByTableid")
    public void updateByPrimaryKeySelective(TableTask tableTask) {

        String executeCondition = tableTask.getExecuteCondition();

        String newExecuteCondition = null;
        try {
            if (null != executeCondition) {
                newExecuteCondition = java.net.URLDecoder.decode(executeCondition, "utf-8");
                tableTask.setExecuteCondition(newExecuteCondition);
            }
        } catch (UnsupportedEncodingException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

        int count = tableTaskService.updateByPrimaryKeySelective(tableTask);

        String message = "";
        if (count == 1) {
            message = "保存成功";
            this.easyui_Json(message);
        } else {
            message = "保存失败";
            this.easyui_Json(message);
            ;
        }
    }

    /*
     * 修改
     */
    @RequestMapping("modTableTask")
    public void modTableTask(@RequestParam(required = true, defaultValue = "") String tableId,
                             @RequestParam(required = true, defaultValue = "") String seqLevel,
                             @RequestParam(required = true, defaultValue = "") String maskWay,
                             @RequestParam(required = true, defaultValue = "") String splitNumber,
                             @RequestParam(required = true, defaultValue = "") String submitNumber,
                             @RequestParam(required = true, defaultValue = "") String rebuildTarget,
                             @RequestParam(required = true, defaultValue = "") String disableStatus,
                             @RequestParam(required = true, defaultValue = "") int threadCount,
                             @RequestParam(required = true, defaultValue = "") int tableTaskStatus,
                             @RequestParam(required = true, defaultValue = "") String delTable) {
        int flag = tableTaskService.modTableTask(tableId, seqLevel, maskWay, splitNumber, submitNumber,
                rebuildTarget, disableStatus, threadCount, tableTaskStatus, delTable);
        if (flag > 0) {
            this.easyui_outJsonByMsg("成功");
        } else {
            this.easyui_outJsonByErrorMsg("失败");
        }
    }


    /**
     * 启动表任务
     *
     * @param tableId
     */
    @RequestMapping("/startTableTask")
    public void startTableTask(@RequestParam(required = true, defaultValue = "") String tableId) {

        TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);

        UsersGroup usersGroup = (UsersGroup) session.getAttribute("usersGroup");
        //审核用户             普通用户

        if (usersGroup.getUserGroupName().equals("普通用户")) {

            DesensitizeTask desensitizeTask = new DesensitizeTask();

            boolean bl_tag = false;

            desensitizeTask.setFilePath(tableTask.getTaskId());

            List<DesensitizeTask> desensitizeTasks = desensitizeTaskService.getTaskListByMap(desensitizeTask);

            if (null != desensitizeTasks && desensitizeTasks.size() >= 1) {

                for (DesensitizeTask desensitizeTask_new : desensitizeTasks) {

                    /**
                     *1新建  2已申请   3不通过   4通过   5已处理   6已完成
                     */

                    if (desensitizeTask_new.getStatus() == 4) {
                        bl_tag = true;
                        break;
                    }
                }

            }

            if (bl_tag) {

            } else {
                this.easyui_outJsonByErrorMsg("未审核通过无法执行脱敏!");
                return;
            }

        } else {

            if (usersGroup.getUserGroupName().equals("审核用户")) {
                this.easyui_outJsonByErrorMsg("审核用户无法执行脱敏!");
                return;
            }

        }


        String realPath = request.getSession().getServletContext().getRealPath("");

        if (tableTask.getDisableStatus() == 1) {
            this.easyui_outJsonByMsg("禁用状态下任务不可执行 !");
            return;
        }
        Users user = (Users) session.getAttribute("user");
        if (null == user) {
            this.easyui_outJsonByMsg("用户会话过期，请重新登录");
            return;
        }
        //用户行为日志记录
        UbLogUtils.setUBlogToUser(user.getMap(), request);
        if (null != tableTask) {
            //校验表空间是否足够
            TableTaskMsg tableMsg = tableTaskService.checkTableSpace(tableTask);
            if (!tableMsg.isSuccess()) {
                this.easyui_outJsonByErrorMsg(tableMsg.getMsg());
                return;
            }
            TableTaskMsg msg = TableTaskManager.startTableTask(tableTask, user, realPath, false);
            if (msg.isSuccess()) {
                this.easyui_outJsonByMsg(msg.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(msg.getMsg());
            }

        }

    }

    /**
     * 停止任务
     *
     * @param tableId
     */
    @RequestMapping("/stopTableTask")
    public void stopTableTask(@RequestParam(required = true, defaultValue = "") String tableId) {

        TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);

        if (tableTask.getDisableStatus() == 1) {
            return;
        }
        if (null != tableTask) {
            TableTaskMsg msg = TableTaskManager.stopTableTask(tableTask);
            if (msg.isSuccess()) {
                this.easyui_outJsonByMsg(msg.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(msg.getMsg());
            }

        }

    }

    /**
     * 暂停任务
     *
     * @param tableId
     */
    @RequestMapping("/pauseTableTask")
    public void pauseTableTask(@RequestParam(required = true, defaultValue = "") String tableId) {

        TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);

        if (tableTask.getDisableStatus() == 1) {
            return;
        }

        if (null != tableTask) {
            TableTaskMsg msg = TableTaskManager.pauseTableTask(tableTask);
            if (msg.isSuccess()) {
                this.easyui_outJsonByMsg(msg.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(msg.getMsg());
            }

        }

    }

    /**
     * 重新执行
     *
     * @param tableId
     */
    @RequestMapping("/restartTableTask")
    public void restartTableTask(@RequestParam(required = true, defaultValue = "") String tableId) {

        TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);


        UsersGroup usersGroup = (UsersGroup) session.getAttribute("usersGroup");
        //审核用户             普通用户

        if (usersGroup.getUserGroupName().equals("普通用户")) {

            DesensitizeTask desensitizeTask = new DesensitizeTask();

            boolean bl_tag = false;

            desensitizeTask.setFilePath(tableTask.getTaskId());

            List<DesensitizeTask> desensitizeTasks = desensitizeTaskService.getTaskListByMap(desensitizeTask);

            if (null != desensitizeTasks && desensitizeTasks.size() >= 1) {

                for (DesensitizeTask desensitizeTask_new : desensitizeTasks) {

                    /**
                     *1新建  2已申请   3不通过   4通过   5已处理   6已完成
                     */

                    if (desensitizeTask_new.getStatus() == 4) {
                        bl_tag = true;
                        break;
                    }
                }

            }

            if (bl_tag) {

            } else {
                this.easyui_outJsonByErrorMsg("未审核通过无法执行脱敏!");
                return;
            }

        } else {


            if (usersGroup.getUserGroupName().equals("审核用户")) {
                this.easyui_outJsonByErrorMsg("审核用户无法执行脱敏!");
                return;
            }


        }


        Users user = (Users) session.getAttribute("user");
        //用户行为日志记录
        UbLogUtils.setUBlogToUser(user.getMap(), request);
        String realPath = request.getSession().getServletContext().getRealPath("");

        if (tableTask.getDisableStatus() == 1) {
            this.easyui_outJsonByMsg("禁用状态下任务不可重新执行 !");
            return;
        }
        if (null != tableTask) {
            TableTaskMsg msg = TableTaskManager.restartTableTask(tableTask, user, realPath, true);
            if (msg.isSuccess()) {
                this.easyui_outJsonByMsg(msg.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(msg.getMsg());
            }

        }

    }

    //状态置返
    @RequestMapping("/statusReset")
    public void statusReset(@RequestParam(required = true, defaultValue = "") String taskId) {
        tableTaskService.statusReset(taskId);
        this.easyui_outJsonByMsg("状态置返成功!");
    }

    //设置状态
    @RequestMapping("/setStatus")
    public void setStatus(@RequestParam(required = true, defaultValue = "") String taskId
            , @RequestParam(required = true, defaultValue = "") String disableStatus) {
        tableTaskService.setStatus(taskId, disableStatus);
        this.easyui_outJsonByMsg("状态置返成功!");
    }

    /*********************************李果文添加启用禁用外键********************************************/
    //设置外键状态
    @RequestMapping("/setForeignkey")
    public void setForeignkey(@RequestParam(required = true, defaultValue = "") String taskId,
                              @RequestParam(required = true, defaultValue = "") String taskType,
                              @RequestParam(required = true, defaultValue = "") String dataBase,
                              @RequestParam(required = true, defaultValue = "") String status) {
        Map<String, String> msgMap = new HashMap<String, String>();
        Users user = (Users) session.getAttribute("user");
        String userId = user.getUserId();
        Task task = taskService.selectByPrimaryKey(taskId);
        String rebuildTarget = task.getRebuildTarget(); //库到库是否重建目标表
        boolean flag = tableTaskService.setForeignkey(taskId, taskType, dataBase, status, userId, rebuildTarget, msgMap);
        if (flag == true) {
            if (status.equals("Y")) {
                this.easyui_outJsonByMsg("启用外键成功!");
            } else {
                this.easyui_outJsonByMsg("禁用外键成功!");
            }
        } else {
            if (status.equals("Y")) {
                if (taskType.equals("DB_TO_DB")) {
                    this.easyui_outJsonByErrorMsg("启用外键失败：" + msgMap.get("error"));
                } else {
                    this.easyui_outJsonByErrorMsg("启用外键失败：" + msgMap.get("error"));
                }
            } else {
                if (taskType.equals("DB_TO_DB")) {
                    this.easyui_outJsonByErrorMsg("禁用外键失败：" + msgMap.get("error"));
                } else {
                    this.easyui_outJsonByErrorMsg("禁用外键失败：" + msgMap.get("error"));
                }
            }
        }
    }

    /**
     * 修改执行条件
     */

    @RequestMapping("updateMaskWayByTaskId")
    public void updateMaskWayByTaskId(@RequestParam(required = true, defaultValue = "") String beforemaskWay,
                                      @RequestParam(required = true, defaultValue = "") String taskId, @RequestParam(required = true, defaultValue = "") String aftermaskWay) {

        int count = tableTaskService.updateMaskWayByTaskId(beforemaskWay, taskId, aftermaskWay);
        String message = "";
        if (count >= 0) {
            message = "修改成功!!";
            this.easyui_outJsonByMsg(message);
        } else {
            message = "修改失败!!";
            this.easyui_outJsonByErrorMsg(message);
        }
    }

    /**
     * 修改状态
     */

    @RequestMapping("updateStatusTaskId")
    public void updateStatusTaskId(@RequestParam(required = true, defaultValue = "") String beforeStatus,
                                      @RequestParam(required = true, defaultValue = "") String taskId, @RequestParam(required = true, defaultValue = "") String afterStatus) {

        int count = tableTaskService.updateStatusTaskId(beforeStatus, taskId, afterStatus);
        String message = "";
        if (count >= 0) {
            message = "修改成功!!";
            this.easyui_outJsonByMsg(message);
        } else {
            message = "修改失败!!";
            this.easyui_outJsonByErrorMsg(message);
        }
    }

    @RequestMapping("getTabErrorinfoByTableId")
    public void getTabErrorinfoByTableId(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam("tableId") String tableId
    ) {
        String sort = (request.getParameter("sort") == null) ? "CREATION_DATE" : request.getParameter("sort");
        String order = (request.getParameter("order") == null) ? "DESC" : request.getParameter("order");
        //根据tableiD查出rows
        Integer num = LoginSecurityValiUtil.getInteger(tableId);
        if (num > rows) {
            rows = num;
        }
        PageHelper.startPage(page, rows);
        List<TableTaskErrorinfoBean> tableTaskErrorinfoBeans = tableTaskService.getTabTaskErrorInfByTableId(tableId, sort, order);
        PageInfo<TableTaskErrorinfoBean> pi = new PageInfo<TableTaskErrorinfoBean>(tableTaskErrorinfoBeans);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");


    }

    /*
     * 修改
     */
    @RequestMapping("modTableTaskBack")
    public void modTableTaskBack(@RequestParam(required = true, defaultValue = "") String tableId,
                                 @RequestParam(required = true, defaultValue = "") String seqLevel,
                                 @RequestParam(required = true, defaultValue = "") String maskWay,
                                 @RequestParam(required = true, defaultValue = "") String splitNumber,
                                 @RequestParam(required = true, defaultValue = "") String submitNumber,
                                 @RequestParam(required = true, defaultValue = "") String rebuildTarget,
                                 @RequestParam(required = true, defaultValue = "") String disableStatus,
                                 @RequestParam(required = true, defaultValue = "") int threadCount,
                                 @RequestParam(required = true, defaultValue = "") int tableTaskStatus,
                                 @RequestParam(required = true, defaultValue = "") String dropTmp,
                                 @RequestParam(required = true, defaultValue = "") String isSysCount,
                                 @RequestParam(required = true, defaultValue = "") String skipDirtyData,
                                 @RequestParam(required = true, defaultValue = "") String subcategory
    ) {
        int flag = tableTaskService.modTableTaskBack(tableId, seqLevel, maskWay, splitNumber, submitNumber,
                rebuildTarget, disableStatus, threadCount, tableTaskStatus, dropTmp, isSysCount, skipDirtyData, subcategory);
        if (flag > 0) {
            this.easyui_outJsonByMsg("成功");
        } else {
            this.easyui_outJsonByErrorMsg("失败");
        }
    }

    /**
     * 预处理任务
     *
     * @param tableId
     */
    @RequestMapping("/preTask")
    public void preTask(
            @RequestParam(required = true, defaultValue = "") String tableId) {
        TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);
        if (null != tableTask) {
            PreMsg ps = PreTableTaskManager.startPretreatment(tableTask, super.getLoginUser());
            if (ps.isSuccess()) {
                this.easyui_outJsonByMsg(ps.getMsg());
            } else {
                this.easyui_outJsonByErrorMsg(ps.getMsg());
            }
        }

    }

    @RequestMapping("/setStatusByCondition")
    public void setStatusByCondition(
            @RequestParam(required = true, defaultValue = "") String taskIddisableStatus,
            @ModelAttribute("tableTask") TableTaskBean tableTask) {
        int i = tableTaskService.setStatusByCondition(taskIddisableStatus, tableTask);
        if (i > 0) {
            this.easyui_outJsonByMsg(" 成功  ! ");
        } else {
            this.easyui_outJsonByErrorMsg("  失败  !  ");
        }
    }

    //180112 qsf通过tableId设置disableStatus
    @RequestMapping("/setStatusBySelect")
    public void setStatusBySelect(
            @RequestParam(required = true, defaultValue = "") String tableId,
            @RequestParam(required = true, defaultValue = "") String disableStatus) {
        int i = tableTaskService.setStatusBySelect(tableId, disableStatus);
        if (i > 0) {
            this.easyui_outJsonByMsg(" 成功  ! ");
        } else {
            this.easyui_outJsonByErrorMsg("  失败  !  ");
        }
    }

    /**
     * 本地脱敏后文件查看
     *
     * @param tableId
     */
    @RequestMapping("/getTableExamine")
    public void getTableExamine(
            @RequestParam(required = true, defaultValue = "1") Integer page,
            @RequestParam(required = true, defaultValue = "10") Integer rows,
            @RequestParam(required = true, defaultValue = "") String tableId,
            @RequestParam(required = true, defaultValue = "") String dataBase,
            @RequestParam(required = true, defaultValue = "") String taskType
    ) {

        TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);
        //Task task=taskService.selectByPrimaryKey(tableTask.getTaskId());
        //page, rows,
        List<Map<String, Object>> maskdataList = tableTaskService.getTableExamine(page, rows, dataBase, taskType, tableTask);
        //String colNames=maskdataList.get(0).get("colNames").toString();
        //maskdataList.remove(0);
        PageHelper.startPage(page, rows);
        //List<TableTaskErrorinfoBean> tableTaskErrorinfoBeans = tableTaskService.getTabTaskErrorInfByTableId(tableId,sort,order);
        PageInfo<Map<String, Object>> pi = new PageInfo<Map<String, Object>>(maskdataList);
        this.easyui_outPageJsonByMsg(pi.getList(), tableTask.getTargetCount(), "", "yyyy-MM-dd HH:mm:ss");
    }

    @RequestMapping("/getTableExamineTitle")
    public void getTableExamineTitle(@RequestParam(required = true, defaultValue = "") String tableId,
                                     @RequestParam(required = true, defaultValue = "") String dataBase,
                                     @RequestParam(required = true, defaultValue = "") String taskType
    ) {
        TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);
        Map<String, String> title = tableTaskService.getTableExamineTitle(dataBase, taskType, tableTask);
        this.outJson(title);
    }

    @RequestMapping("/uploadingInDatabase")
    public void uploadingInDatabase(String taskId) {

    }


    public Connection getDbConnection(String sourceTargetId) {
        CirroDataBroker ob = new CirroDataBroker();
        Connection conn = null;
        try {
            conn = ob.getConnectionBySourceTargetId(sourceTargetId);
        } catch (StringEncrypter.EncryptionException e) {
            e.printStackTrace();
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        } catch (SQLException throwables) {
            throwables.printStackTrace();
        }
        return conn;
    }


    /**
     * 删除TASK
     *
     * @param ids
     */
    @RequestMapping("delTask")
    public void delTask(
            @RequestParam(required = true, defaultValue = "") String ids) {
        String[] idss = ids.split(",");
        boolean flag1 = false;
        StringBuffer retMesssage = new StringBuffer("");
        logger.info("要删除的表任务ID==："+ids);
        for (String id : idss) {
            TableTask task = tableTaskService.selectByPrimaryKey(id);

            //int flag = taskService.delTask(id);
            int flag = tableTaskService.deleteByTableid(id);
            if (flag >= 1) {
                retMesssage.append(task.getTableName()).append(";");
                flag1 = true;
            }

        }
        //int num=scanResultsMapper.delScanResults(scanResultsIds);
        if (flag1) {
            this.easyui_outJsonByMsg(retMesssage + "删除成功!");
        } else {
            this.easyui_outJsonByMsg(retMesssage + "删除失败!");
        }
    }
}


