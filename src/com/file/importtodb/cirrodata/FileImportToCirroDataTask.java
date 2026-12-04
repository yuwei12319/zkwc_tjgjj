package com.file.importtodb.cirrodata;

import com.cirrodata.utils.CirroDataBroker;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.*;
import com.core.utils.StringEncrypter.EncryptionException;
import com.file.importtodb.FileImportToDbTask;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.service.TimingFileInDatabaseRecordService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.TimingStepContants;
import com.zhhr.vo.FileImportBean;
import org.apache.log4j.Logger;

import java.io.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

/**
 * @author Tzl 文件到库任务
 */
public class FileImportToCirroDataTask extends FileImportToDbTask {
    Logger logger = Logger.getLogger(FileImportToCirroDataTask.class);

    private ThreadPool pool = null;
    private SourceTargetDef sourceDef = null;
    private SourceTargetDef targetDef = null;
    private FileImportBean fileImportBean = null;
    private Task task;
    private boolean isTaskRun, startFlag;

    public FileImportToCirroDataTask(SourceTargetDef sourceDef,
                                     SourceTargetDef targetDef, FileImportBean fileImportBean,
                                     ThreadPool pool) {
        this.pool = pool;
        this.sourceDef = sourceDef;
        this.targetDef = targetDef;
        this.fileImportBean = fileImportBean;
    }

    public FileImportToCirroDataTask(SourceTargetDef sourceDef,
                                     SourceTargetDef targetDef, Task task,
                                     ThreadPool pool, boolean isTaskRun, boolean startFlag) {
        this.pool = pool;
        this.sourceDef = sourceDef;
        this.targetDef = targetDef;
        this.task = task;
        this.isTaskRun = isTaskRun;
        this.startFlag = startFlag;
    }

    public Connection getDbConnection(String sourceTargetId) {
        CirroDataBroker ob = new CirroDataBroker();
        Connection conn = null;
        try {
            conn = ob.getConnectionBySourceTargetId(sourceTargetId);
        } catch (EncryptionException e) {
            e.printStackTrace();
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        } catch (SQLException throwables) {
            throwables.printStackTrace();
        }
        return conn;
    }


//	public Connection getDbConnection2(String sourceTargetId) {
//		HdfsBroker ob = new HdfsBroker();
//		Connection conn = null;
//		try {
//			conn = ob.testConnection(sourceTargetId);
//		} catch (EncryptionException e) {
//			e.printStackTrace();
//		} catch (ClassNotFoundException e) {
//			e.printStackTrace();
//		} catch (SQLException throwables) {
//			throwables.printStackTrace();
//		}
//		return conn;
//	}


    /**
     * 清空目标表数据
     *
     * @param targetConn
     * @throws SQLException
     */
    public void truncateTableData(Connection targetConn, String tableName)
            throws SQLException {
        // 清除目标：1清除；2不清除
        if (null != this.task.getTruncatetgtdata() && this.task.getTruncatetgtdata() == 1) {
            Statement target_create = targetConn.createStatement();
            //查询表是否存在，存在则执行清除，否则跳过
            String isTableExist = "SELECT COUNT(*) AMOUNT FROM ALL_TABLES WHERE UPPER(OWNER) = UPPER('" + this.task.getAttribute4() + "')  and TABLE_NAME ='" + tableName + "'";
            java.sql.ResultSet rs = target_create.executeQuery(isTableExist);
            if (rs != null && rs.next()) {
                int amount = rs.getInt(1);
                if (amount > 0) {
                    String trucate_table = "truncate table \""
                            + this.task.getAttribute4() + "\".\""
                            + tableName + "\"";
                    logger.info("trucate_table:" + trucate_table);
                    boolean flag = false;
                    flag = target_create.execute(trucate_table);
                    logger.debug(flag + ":" + flag);
                } else {
                    logger.info(this.task.getAttribute4() + "." + tableName + " 不存在");
                }
            }
            rs.close();
            target_create.close();
        }
    }

    public void run() {
        // 1.初始化资源
        Connection targetConn = getDbConnection(this.targetDef
                .getSourceTargetId());
        // 2.获取源文件对象
        String filePath = sourceDef.getFilePath();
        String fileHeader = sourceDef.getFileHeader();// 文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
        String fileSeparator = sourceDef.getFileSeparator();// 文件分隔符
        logger.info(">>fileSeparator=:"+fileSeparator);
        String fileSuffix = sourceDef.getFileSuffix();//文件后缀
        String isGenSql = this.task.getAttribute7();
        String isMergeFile = this.task.getAttribute6();
        //转义分隔符
        fileSeparator = FileUtils.getFileSeparator(fileSeparator);
        String strFileCharacter = sourceDef.getFileCharset();// 文件字符集

        String tableOwner = this.task.getAttribute4().trim();

        String database = targetDef.getDatabaseName();
        logger.info("database!!!!!!!!!!==:" + database);
        String user = targetDef.getDatabaseUser();
        String ipAddress = targetDef.getIpAddress();
        Integer portNumber = targetDef.getPortNumber();
        String mkFilePath = ParamUtil.getParamValue("LOG_FILE_PATH");
        StringEncrypter stringEncrypter = null;
        try {
            stringEncrypter = new StringEncrypter("DESede");
        } catch (EncryptionException e2) {
            e2.printStackTrace();
        }
        String pwd = targetDef.getDatabasePassword();
        try {
            pwd = stringEncrypter.decrypt(pwd);
        } catch (EncryptionException e2) {
            e2.printStackTrace();
        }


        //得到所有表任务
        List<TableTask> list = null;
        if (isTaskRun) {
            if (startFlag) {//重新执行
                list = super.getDisableTableTaskByTaskId(this.task.getId());
            } else {//执行(只执行失败的,但是第一次执行执行所有)
                list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
                if (null == list || list.size() == 0) {
                    logger.info("全部任务已经执行成功!不再执行!");
                    TaskManager.updateTaskStatus(this.task.getId(), 4);
                    this.pool.destroyPool();
                    TaskManager.taskMap.remove(this.task.getId());
                    TaskManager.taskMap.remove(this.task.getId() + "_1");
                    return;
                }
            }
        }

        TaskManager.updateNullTaskStartDate(this.task.getId());
        TaskManager.updateNullTaskEndDate(this.task.getId());
        TaskManager.updateTaskStartDate(this.task.getId(), new Date());
        TaskManager.updateTaskStatus(this.task.getId(), TaskStatusContants.TASK_STATUS_RUNNING);
        //遍历路径下所有文件夹
        File sourceFile = new File(filePath);

        for (int i = 0; i < list.size(); i++) {
            TableTask table = list.get(i);
            FileFitler fileFitler;
            if (isMergeFile != null && "Y".equals(isMergeFile)) {
                fileFitler = new FileFitler(table.getTableName() + fileSuffix);
            } else {
                fileFitler = new FileFitler(table.getTableName());
            }
            File[] file = sourceFile.listFiles(fileFitler);

            TableTaskManager.updateNullTableTaskStartDate(table.getTableId());
            TableTaskManager.updateNullTableTaskEndDate(table.getTableId());
            TableTaskManager.updateTableTaskStartDate(table.getTableId(), new Date());
            TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_RUNNING);
            //清空目标表
            TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
            tm.updateTableTargetCount(table.getTableId(), 0l);
            //目标表名
            String tableName = table.getTableName().toUpperCase();
            //目标表创建
            String tableStructureFileAbsolutepath = null;
            if (isGenSql != null && "Y".equals(isGenSql)) {
                try {
                    String schema = table.getTargetTableOwner();
                    tableStructureFileAbsolutepath = table.getCreateTableSql();
                    super.createTargetTable(this.targetDef, targetConn, schema, tableName, tableStructureFileAbsolutepath);
                } catch (IOException e1) {
                    TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
                    TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
                    logger.info(tableStructureFileAbsolutepath + "不存在");
                    e1.printStackTrace();
                    continue;
                } catch (SQLException e) {
                    TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
                    TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
                    logger.info(tableName + "创建失败");
                    e.printStackTrace();
                    continue;
                }
            }
            //清除目标表数据
            if (this.task.getTruncatetgtdata() == 1) {
                try {
                    truncateTableData(targetConn, tableName);
                } catch (SQLException e) {
                    TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
                    TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
                    logger.error(this.task.getAttribute4() + "." + tableName + "清除目标表异常!!" + e.getMessage());
                    continue;
                }
            }
            //获取当前文件夹下的所有文件(一张表的所有文件)
            File[] tableFilesList;
            if (isMergeFile != null && "Y".equals(isMergeFile)) {
                tableFilesList = file;
            } else {
                String tableFilesStr = file[0].getAbsolutePath() + File.separator;
                File tableFiles = new File(tableFilesStr);
                tableFilesList = tableFiles.listFiles();
            }
            int totalfiles = 0;
            for (File tableFile : tableFilesList) {
                String sourceTableName = table.getTableName();
                if (tableFile.isFile()) {//当前表的所有文件,中含有 "-_-"
                    //针对无后缀名的文件
                    if (tableFile.getName().endsWith(".header") || tableFile.getName().endsWith(".EOK") || tableFile.getName().endsWith(".sql")) {
                        continue;
                    }
                    File isImport = new File(tableFile + ".EOK");
                    if (isImport.exists() && !startFlag) {//导入成功后会写入一个.EOK文件,如果存在,且不是重新执行 跳过
                        TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
                        TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
                        logger.error("文件名：" + tableFile.getName() + "，EOK文件已存在，不再执行！");
                        continue;
                    } else if (!tableFile.getName().endsWith(fileSuffix)) {
                        TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
                        TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
                        logger.error("源配置后缀名：" + fileSuffix + "，文件名：" + tableFile.getName() + "，后缀名不匹配！");
                        continue;
                    } else {
                        if (isMergeFile == null || "N".equals(isMergeFile)) {//不是合并源
                            if (!tableFile.getName().contains("-_-")) {
                                TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
                                TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
                                continue;
                            }
                        }
                        totalfiles++;
                        //执行导入
                        int method = this.task.getExecuteType();
                        if (method == 3) {
                            FileImportToCirroDataThread fileImportToOracleThread = new FileImportToCirroDataThread(
                                    fileSeparator, strFileCharacter, tableName, targetDef, fileHeader, this.task, tableFile, fileSuffix, table);

                            while (true) {
                                try {
                                    Thread.sleep(1000);
                                } catch (InterruptedException e) {
                                    e.printStackTrace();
                                }
                                if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
                                    this.pool.addExecuteTask(fileImportToOracleThread);
                                    logger.info("导入文件到CirroData: " + tableName + "加入线程池..");
                                    break;
                                }
                            }
                        } else {
                            String str = getShStr(database, user, pwd, tableFile.getAbsolutePath(), tableOwner,
                                    sourceTableName, sourceDef.getFileSeparator(), ipAddress, portNumber);
                            logger.info("mkFilePath=:" + mkFilePath);
                            logger.info("load内容==:" + str);
                            mkShFile(str, mkFilePath, tableOwner + "_" + sourceTableName + ".sh");
                            String sh = "sh " + mkFilePath + "/" + tableOwner + "_"
                                    + sourceTableName + ".sh";
                            logger.info("LOAD数据 SH  命令=:" + sh + "::开始!");
                            String[] str2 = new String[]{sh};

                            List<String> proList = ShellUtils.exec(str2);
                            if (!proList.get(proList.size() - 1).startsWith("Commit point reached")) {
                                table.setEndDate(new Date());
                                table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
                                table.setRetmessage(tableName + "导入失败!");
                                TableTaskManager.updateTableTaskByTableTask(table);
                                continue;
                            }
                            long sourceCount = table.getSourceCount();
                            long targetCount = Long.parseLong(proList.get(proList.size() - 1).split("count")[1].trim());
                            table.setTargetCount(targetCount);
                            if (sourceCount != targetCount) {
                                table.setEndDate(new Date());
                                table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
                                TimingFileInDatabaseRecordService timingFileInDatabaseRecordService = (TimingFileInDatabaseRecordService)SpringUtil.getBean("timingFileInDatabaseRecordService");
                                timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecordByInDatabase(task.getTimingId(), "0", null,
                                        null, null, null, DateUtil.getCurrenDateTime(), "5", tableName + "load异常:源条数和目标条数不匹配，源条数：" + sourceCount + "，目标条数：" + targetCount);
                                table.setRetmessage(tableName + "load异常:源条数和目标条数不匹配，源条数：" + sourceCount + "，目标条数：" + targetCount);
                                TableTaskManager.updateTableTaskByTableTask(table);
                            } else {
                                TimingFileInDatabaseRecordService timingFileInDatabaseRecordService = (TimingFileInDatabaseRecordService)SpringUtil.getBean("timingFileInDatabaseRecordService");
                                timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecordByInDatabase(task.getTimingId(), "0", 0,
                                        5, null, null, DateUtil.getCurrenDateTime(), "4", this.task.getTaskName()+"入库完成!");
                                table.setEndDate(new Date());
                                table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
                                TableTaskManager.updateTableTaskByTableTask(table);
                            }
                            logger.info("LOAD数据 SH  命令=:" + sh + "::结束!");
                        }
                    }
                } else {//再有文件夹不再考虑
                    continue;
                }
            }
            if (totalfiles == 0) {
                TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
                TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
            }
        }
        // 检查线程池状态
        super.checkTaskState(this.pool, this.sourceDef.getSourceTargetId(), this.task.getId());


        // 回收资源
        try {


            if (null != targetConn && !targetConn.isClosed()) {
                targetConn.close();
                targetConn = null;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        this.pool.destroyPool();
    }

    /**
     * @param database
     * @param user
     * @param pwd
     * @param fileName
     * @param tableOwner
     * @param tableName
     * @return
     */
    public String getShStr(String database, String user, String pwd,
                           String fileName, String tableOwner, String tableName,
                           String fileSeparator, String ipAddress, Integer portNumber) {
        String filePath = fileName.substring(0, fileName.lastIndexOf("/"));
        String fi = filePath + File.separator + tableOwner + "." + tableName + "_sqlldr.ctl";
        logger.info("控制文件名称:" + fi);
        String cmd = "sqlldr " + user + "/" + pwd + "@"
                + ipAddress + ":" + portNumber
                + "/" + database + " control=" + fi;
        cmd += " log=" + filePath + File.separator + tableName + ".log ";
        logger.info("导入执行命令:" + cmd);
        return cmd;
    }

    /**
     * @param str
     * @param filePath
     * @param shName
     * @return
     */
    public boolean mkShFile(String str, String filePath, String shName) {
        Boolean bool = false;
        String filenameTemp = filePath + shName;// 文件路径+名称+文件类型
        File file = new File(filenameTemp);
        try {
            // 如果文件不存在，则创建新的文件
            if (!file.exists()) {
                file.createNewFile();
                bool = true;
                System.out.println("success create file,the file is "
                        + filenameTemp);
                // 创建文件成功后，写入内容到文件里
                writeFileContent(filenameTemp, str);
            } else {
                logger.info("删除文件::" + filenameTemp);
                file.delete();

                file.createNewFile();
                bool = true;
                System.out.println("success create file,the file is "
                        + filenameTemp);
                // 创建文件成功后，写入内容到文件里
                writeFileContent(filenameTemp, str);

            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return bool;

    }

    /**
     * 向文件中写入内容
     *
     * @param filepath 文件路径与名称
     * @param newstr   写入的内容
     * @return
     * @throws IOException
     */
    public static boolean writeFileContent(String filepath, String newstr) throws IOException {
        Boolean bool = false;
        String filein = newstr + "\r\n";//新写入的行，换行
        String temp = "";

        FileInputStream fis = null;
        InputStreamReader isr = null;
        BufferedReader br = null;
        FileOutputStream fos = null;
        PrintWriter pw = null;
        try {
            File file = new File(filepath);//文件路径(包括文件名称)
            //将文件读入输入流
            fis = new FileInputStream(file);
            isr = new InputStreamReader(fis);
            br = new BufferedReader(isr);
            StringBuffer buffer = new StringBuffer();

            //文件原有内容
            for (int i = 0; (temp = br.readLine()) != null; i++) {
                buffer.append(temp);
                // 行与行之间的分隔符 相当于“\n”
                buffer = buffer.append(System.getProperty("line.separator"));
            }
            buffer.append(filein);

            fos = new FileOutputStream(file);
            pw = new PrintWriter(fos);
            pw.write(buffer.toString().toCharArray());
            pw.flush();
            bool = true;
        } catch (Exception e) {
            // TODO: handle exception
            e.printStackTrace();
        } finally {
            //不要忘记关闭
            if (pw != null) {
                pw.close();
            }
            if (fos != null) {
                fos.close();
            }
            if (br != null) {
                br.close();
            }
            if (isr != null) {
                isr.close();
            }
            if (fis != null) {
                fis.close();
            }
        }
        return bool;
    }
}
