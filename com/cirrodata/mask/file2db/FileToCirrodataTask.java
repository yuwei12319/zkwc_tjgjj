package com.cirrodata.mask.file2db;

import com.cirrodata.utils.CirroDataBroker;
import com.core.mask.FileToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.*;
import com.file.importtodb.cirrodata.FileImportToCirroDataThread;
import com.mysql.mask.file2db.FileToMysqlTask;
import com.zhhr.entity.*;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import java.io.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;

/**
 * @author Tzl
 * 文件到库任务
 */
public class FileToCirrodataTask extends FileToDbTask {
    Logger logger= Logger.getLogger(FileToMysqlTask.class);
    Logger task_logger = null;
    Task task = null;
    TableTask tableTask = null;
    ThreadPool pool = null;
    Users users = null;

    boolean isTaskRun = false; // 任务线程池
    boolean isTableTaskRun = false; // 表任务线程池
    String realPath = null;

    boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的

    public FileToCirrodataTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag){
        this.pool = pool;
        this.task = task;
        this.users = users;
        this.isTaskRun = true;
        this.realPath = realPath;
        this.startFlag=flag;
        task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
    }

    public FileToCirrodataTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
        this.pool = pool;
        this.task = task;
        this.tableTask = tableTask;
        this.users = users;
        this.isTableTaskRun = true;
        this.realPath = realPath;
        task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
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


    public void run() {
        TaskHis taskHis = null;
        // 1.初始化资源
        Connection targetConn = getDbConnection(this.task.getTargetId());
        //获取源文件对象
        SourceTargetDef sourceDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
        SourceTargetDef targetDef = DBUtils.getsourceTargeDefById(this.task.getTargetId());
        // 2.获取源文件对象
        String fileHeader = sourceDef.getFileHeader();// 文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
        String fileSeparator = sourceDef.getFileSeparator();// 文件分隔符
        String fileSuffix = sourceDef.getFileSuffix();//文件后缀
        String strFileCharacter = sourceDef.getFileCharset();// 文件字符集
        //转义分隔符
        fileSeparator = FileUtils.getFileSeparator(fileSeparator);


        // 2.得到脱敏或迁移表
        List<TableTask> list = null;
        if (isTaskRun) {
            if(startFlag){//重新执行
                list = super.getDisableTableTaskByTaskId(this.task.getId());
            }else{//执行(只执行失败的,但是第一次执行执行所有)
                list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
                if(null==list || list.size()==0){
                    logger.info("全部任务已经执行成功!不再执行!");
                    task_logger.info("全部任务已经执行成功!不再执行!");
                    TaskManager.updateTaskStatus(this.task.getId(), 4);

                    this.pool.destroyPool();
                    TaskManager.taskMap.remove(this.task.getId());
                    return;
                }
            }
        } else if(isTableTaskRun){
            list = super.getTableTaskByTableId(this.tableTask.getTableId());
        }
        // 3.设置状态及开始时间,结束时间
        if (isTaskRun) {
            TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
            logger.info("<"+this.task.getTaskName()+"> 开始执行");
            task_logger.info("<"+this.task.getTaskName()+"> 开始执行");
            TaskManager.updateTaskStartDate(this.task.getId(), new Date());
            TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
            taskHis = super.insertMainHis(this.task);//插入主任务历史记录

        } else if(isTableTaskRun) {
            TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中
            taskHis = super.insertMainHis(this.task);//插入主任务历史记录
            logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
            task_logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
        }

        String table_id = "" ;
        int i = 1;
        for (TableTask table : list) {
            i++;
            super.insertBranchHis(taskHis, table);//插入表任务
            table_id = table.getTableId();
            //d.更新表任务状态，开始时间,清空结束时间
            TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
            TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间

            TableTask table_tem = new TableTask();
            table_tem.setStartDate(new Date());
            table_tem.setTableId(table_id);
            table_tem.setStatus(3);//3执行中
            TableTaskManager.updateTableTask(table_tem);
            String filepath = sourceDef.getFilePath()+File.separator+table.getTableName()+sourceDef.getFileSuffix();
            //目标表名
            String tableName = table.getTableName().toUpperCase();
            long size = FileUtils.getFileSizeByNIO(filepath);
            if(size == 0){
                TableTask table_temp = new TableTask();
                table_temp.setTableId(table_id);
                table_temp.setStartDate(new Date());
                table_temp.setEndDate(new Date());
                table_temp.setRetmessage("文件大小为空");
                table_temp.setStatus(4);//如果文件为空，则成功
                TableTaskManager.updateTableTask(table_temp);
                continue;
            }
            File  tableFile=new File(filepath);
            //执行主体
            FileImportToCirroDataThread fileImportToOracleThread = new FileImportToCirroDataThread(
                    fileSeparator, strFileCharacter, tableName, targetDef, fileHeader, this.task, tableFile, fileSuffix, table);

            while(true){
                if(this.pool.IS_POOL_STOP){
                    logger.info("任务终止，添加线程终止...");
                    task_logger.info("任务终止，添加线程终止...");
                    break;
                }
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
                    this.pool.addExecuteTask(fileImportToOracleThread);
                    logger.info("文件到行云: "+ table.getTableName()+"脱敏线程"+i+"加入线程池..");
                    task_logger.info("文件到行云: "+ table.getTableName()+"脱敏线程"+i+"加入线程池..");
                    break;
                }
            }
        }

        // 4.检查线程池状态
        super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
        //用户行为日志记录
        UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
        super.updateHis(this.task,list);//结束时更新
        // 5.回收资源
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
