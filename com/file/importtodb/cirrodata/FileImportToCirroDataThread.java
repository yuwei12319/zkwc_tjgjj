package com.file.importtodb.cirrodata;

import com.cirrodata.utils.CirroDataBroker;
import com.core.mask.TableTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.StringEncrypter;
import com.file.importtodb.FileImportToDbThread;
import com.hdfs.utils.HdfsBroker;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.service.TimingFileInDatabaseRecordService;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.vo.FileImportBean;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @author Tzl
 * 文件到库线程
 */

public class FileImportToCirroDataThread extends FileImportToDbThread implements Runnable {

    Logger logger = Logger.getLogger(FileImportToCirroDataThread.class);



    private String fileSeparator;//分隔符
    private String fileHeader;//有无头文件
    private String strFileCharacter;//字符集
    private String tableName;//表名
    private SourceTargetDef targetDef;//目标实体
    private File tableFile;//文件
    private FileImportBean fileImportBean;
    private String fileSuffix;//文件后缀
    private Task task;
    private TableTask table;

    public FileImportToCirroDataThread(String fileSeparator, String strFileCharacter, String tableName,
                                       SourceTargetDef targetDef, String fileHeader, FileImportBean fileImportBean, File tableFile, String fileSuffix) {
        if (fileSeparator.contains(" | ")) {
            this.fileSeparator = fileSeparator;
        } else if (fileSeparator.contains("|")) {
            this.fileSeparator = "|";
        } else {
            this.fileSeparator = fileSeparator;
        }
        this.fileHeader = fileHeader;
        this.strFileCharacter = strFileCharacter;
        this.tableName = tableName;
        this.targetDef = targetDef;
        this.tableFile = tableFile;
        this.fileImportBean = fileImportBean;
        this.fileSuffix = fileSuffix;
    }

    public FileImportToCirroDataThread(String fileSeparator, String strFileCharacter, String tableName,
                                       SourceTargetDef targetDef, String fileHeader, Task task, File tableFile, String fileSuffix, TableTask table) {
        if (fileSeparator.contains(" | ")) {
            this.fileSeparator = fileSeparator;
        } else if (fileSeparator.contains("|")) {
            this.fileSeparator = "|";
        } else {
            this.fileSeparator = fileSeparator;
        }
        this.fileHeader = fileHeader;
        this.strFileCharacter = strFileCharacter;
        this.tableName = tableName;
        this.targetDef = targetDef;
        this.tableFile = tableFile;
        this.task = task;
        this.fileSuffix = fileSuffix;
        this.table = table;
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

    @Override
    public void run() {
        //1.获取连接,定义变量,提取本次执行的前提条件
        Connection targetConn = getDbConnection(targetDef.getSourceTargetId());
        Map<String, String> colsMap = null;
        table.setStartDate(null);
        //2.获取目标表的所有列名及类型
        try {
            colsMap = super.getColsNewMap(targetConn, this.task.getAttribute4(), "CIRRODATA", tableName);
        } catch (SQLException e) {
            table.setEndDate(new Date());
            table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
            table.setRetmessage("获取目标列名错误! " + e.getMessage());
            TableTaskManager.updateTableTaskByTableTask(table);
            logger.error("获取目标列名错误! " + e.getMessage());
            TimingFileInDatabaseRecordService timingFileInDatabaseRecordService = (TimingFileInDatabaseRecordService)SpringUtil.getBean("timingFileInDatabaseRecordService");
            timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecordByInDatabase(task.getTimingId(), "0", null,
                    null, null, null, DateUtil.getCurrenDateTime(), "5", "获取目标列名错误! " + e.getMessage());

            e.printStackTrace();
            return;
        }

        if (null == colsMap || colsMap.size() == 0) {
            table.setEndDate(new Date());
            table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
            table.setRetmessage("目标表" + tableName + "不存在");
            TableTaskManager.updateTableTaskByTableTask(table);
            logger.error(tableName + "目标表不存在!");
            return;
        }

        //获取文件的所有列名
        logger.info("tableFile,fileHeader,fileSeparator,strFileCharacter,fileSuffix");
        logger.info(tableFile + "--" + fileHeader + "--" + fileSeparator + "--" + strFileCharacter + "--" + fileSuffix);
        List<String> cols = super.getColStr(tableFile, fileHeader, fileSeparator, strFileCharacter, fileSuffix);
        if (cols.size() <= 0) {
            super.writeSuccessFlag(tableFile);
            table.setEndDate(new Date());
            table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
            TableTaskManager.updateTableTaskByTableTask(table);
            return;
        }
        if (cols.size() != colsMap.size()) {
            table.setEndDate(new Date());
            table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
            table.setRetmessage("表" + tableName + "的列数量和头文件的列数量不一致!表列:" + colsMap.size() + "|文件列=:" + cols.size());
            TableTaskManager.updateTableTaskByTableTask(table);
            logger.error("表" + tableName + "的列数量和头文件的列数量不一致!表列:" + colsMap.size() + "|文件列=:" + cols.size());
            return;
        }
        ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");
        String ipAddress = parametersMapper.getValueByCode("TASK_HDFS_IP");
        String port = parametersMapper.getValueByCode("TASK_HDFS_PORT");
        String createHDFSPath = parametersMapper.getValueByCode("TASK_HDFS_PATH")+table.getTableOwner()+File.separator;


        HdfsBroker hdfsBroker = new HdfsBroker(ipAddress, port);
        hdfsBroker.connectHDFS();
        hdfsBroker.mkdirHDFSPath(createHDFSPath);

       // hdfsBroker.uploadHDFS(tableFile, createHDFSPath);

        hdfsBroker.uploadHDFS2(tableFile, createHDFSPath);
        List<String> listStr = new ArrayList<>();
        for (Map.Entry<String, String> str : colsMap.entrySet()) {
            listStr.add(str.getKey());
        }
        String join = StringUtils.join(listStr, ",");
        StringBuffer strI1 = new StringBuffer(join);
        //入库
        String strInsert = "INSERT INTO " + table.getTargetTableOwner() + "." + table.getTableName() +
                "(" + strI1.toString() + ")" +
                " 'HDFS:" + createHDFSPath + tableFile.getName() + "' ENCODE '" + strFileCharacter + "' SEPARATOR '" + fileSeparator + "' UNQUOTED";

        logger.info(">>strInsert==:" + strInsert);
        long startTime = System.currentTimeMillis();

        try {
            DBUtils.executeSql(strInsert, targetConn);
         //   table.setEndDate(new Date());
        //    table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
            TableTask tableTask=new TableTask();
            tableTask.setEndDate(new Date());
            tableTask.setTableId(table.getTableId());
            tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
            tableTask.setTargetCount(table.getSourceCount());
            tableTask.setRetmessage(tableName+"线程执行完成!");
            logger.info(tableName+"线程执行完成tableTask.getSourceCount()=:"+table.getSourceCount());
            TableTaskManager.updateTableTaskByTableTask(tableTask);
        } catch (SQLException throwables) {
            throwables.printStackTrace();
            TableTask tableTask=new TableTask();
            tableTask.setEndDate(new Date());
            tableTask.setTableId(table.getTableId());
            tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
            tableTask.setRetmessage(tableName+"线程异常:"+com.core.utils.StringUtils.getRetMessage(throwables.getMessage(), 300));
            TableTaskManager.updateTableTaskByTableTask(tableTask);
        }
        long endTime = System.currentTimeMillis();
        logger.info((endTime - startTime) / 1000 + "秒！  执行完成！");
    }
}
