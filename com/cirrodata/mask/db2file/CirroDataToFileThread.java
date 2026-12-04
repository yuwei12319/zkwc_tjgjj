package com.cirrodata.mask.db2file;

import beans.JavaClassReaderInterface;
import com.cirrodata.utils.CirroDataBroker;
import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.*;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * hive,insert脱敏线程
 *
 * @author lihuan
 */
@SuppressWarnings("unchecked")
public class CirroDataToFileThread extends DbtoFileThread implements Runnable {

    Logger logger = Logger.getLogger(CirroDataToFileThread.class);
    ThreadPool pool = null;
    String sourceId;
    String sourceOwner;
    String sourceTable;
    String targetId;
    String targetOwner;
    String targetTable;
    String thread_sql;
    Task task;
    TableTask tableTask;
    String tablePaging_id = null;
    boolean isTaskRun = false; //任务线程池
    String realPath = null;
    String databasecharacter = null;

    int pagingNumber = 0;
    int logFlag = 0;
    File file;
    String delimiter = null;//分隔字符
    List<String> writeToDeskList = new ArrayList<String>();

    boolean whetherCreateColumnName = false;
    BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");

    String DBCharset;


    //同表多次脱敏区别标识
    String configIdMs = null;

    public CirroDataToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask, String sourceId,
                                 String sourceOwner, String sourceTable, String targetId,
                                 String targetOwner, String targetTable, String thread_sql, String tablePaging_id, boolean isTaskRun,
                                 String realPath, String databasecharacter, File file, String delimiter, boolean whetherCreateColumnName, String DBCharset) {
        this.pagingNumber = pagingNumber;
        this.pool = pool;
        this.task = task;
        this.tableTask = tableTask;
        this.sourceId = sourceId;
        this.sourceOwner = sourceOwner;
        this.sourceTable = sourceTable;
        this.targetId = targetId;
        this.targetOwner = targetOwner;
        this.targetTable = targetTable;
        this.thread_sql = thread_sql;
        this.tablePaging_id = tablePaging_id;
        this.isTaskRun = isTaskRun;
        this.realPath = realPath;
        this.databasecharacter = databasecharacter;
        this.file = file;
        this.delimiter = delimiter;
        this.whetherCreateColumnName = whetherCreateColumnName;
        this.DBCharset = DBCharset;

    }

    public CirroDataToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask, String sourceId,
                                 String sourceOwner, String sourceTable, String targetId,
                                 String targetOwner, String targetTable, String thread_sql, String tablePaging_id, boolean isTaskRun,
                                 String realPath, String databasecharacter, File file, String delimiter, boolean whetherCreateColumnName, String dealModel, String configIdMs) {
        this.pagingNumber = pagingNumber;
        this.pool = pool;
        this.task = task;
        this.tableTask = tableTask;
        this.sourceId = sourceId;
        this.sourceOwner = sourceOwner;
        this.sourceTable = sourceTable;
        this.targetId = targetId;
        this.targetOwner = targetOwner;
        this.targetTable = targetTable;
        this.thread_sql = thread_sql;
        this.tablePaging_id = tablePaging_id;
        this.isTaskRun = isTaskRun;
        this.realPath = realPath;
        this.databasecharacter = databasecharacter;
        this.file = file;
        this.delimiter = delimiter;
        this.whetherCreateColumnName = whetherCreateColumnName;
        this.configIdMs = configIdMs;
    }

    public Connection getDbConnection(String sourceTargetId) {
        CirroDataBroker ob = new CirroDataBroker();
        Connection conn = ob.getCirroDataConnById(sourceTargetId);
        return conn;
    }

    @SuppressWarnings("unused")
    public void run() {
        Logger task_logger = Log4jUtil.getLogger("TASK_" + this.task.getId());
        this.delimiter = this.delimiter.replace("\\|", "|");
        //行云更新频率
        long cirroDataUpdateCount = (null == ParamUtil.getParamValue("CIRRODATAUPDATECOUNT")) ? 10000000 : Long.valueOf(ParamUtil.getParamValue("CIRRODATAUPDATECOUNT"));

        //-----------------------------------------------------------------------------------
        boolean exceedAutoCheckNumber = false;//未脱敏数据量超过未脱敏阈值。
        boolean autoCheck = false;//是否开启自动复核。
        long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT") ? 10 : Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
        autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK"))) ? true : false;
        //------------------------------------------------------------------------------------

        logger.info("数据库字符集==：" + this.DBCharset);

        //如果是无头文件有列名则在第一个文件中写入列明
        //if(this.pagingNumber == 0&&this.whetherCreateColumnName){
        if (this.whetherCreateColumnName) {
            super.writeHeaderColumnNameToFile(this.delimiter, this.tableTask, this.databasecharacter, this.file);
        }
        logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "启动!执行sql=:" + this.thread_sql);
        task_logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "启动!执行sql=:" + this.thread_sql);
        super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
        tableTask.setStatus(3);

        //列名中有的字段命名是数据库关键字的，对此字段名加前后加上单引号防止出错
        //this.thread_sql = DbHelper.sqlKeyWordsReplace(DbHelper.DB_CIRRO_KEY_WORD, this.thread_sql);
        logger.info("执行sql=: " + this.thread_sql);

        //1.获取连接,定义变量,提取本次执行的前提条件
        Connection sourceConn = getDbConnection(this.sourceId);

        //--------------------------start----------------------
      //  if (true) {
         //   TableColumnsTaskMapper tableColumnsTaskDm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
           // List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getColumnTask(this.tableTask.getTableId());

          //  TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");

//            TableTask tableTask1 = new TableTask();
            //实现这个方法getUpdateSql
         //   getUpdateSql(sourceConn, ttm, this.tableTask.getTableOwner(), this.tableTask.getTableName());

//			tableTask1.setAttribute2(updateSql);
//			tableTask1.setTableId(this.tableTask.getTableId());
//			ttm.updateByPrimaryKeySelective(tableTask1);
       //     return;


//        } else {
            //---------------------------end---------------------


            Statement source_st = null;
            ResultSet source_rs = null;
            ResultSetMetaData rsmd = null;
            try {
                source_st = sourceConn.createStatement();
                source_rs = source_st.executeQuery(this.thread_sql);
                rsmd = source_rs.getMetaData();
            } catch (SQLException e2) {
                logger.error(">>>>>>>>>>>>>前提条件出错:", e2);
                task_logger.error(">>>>>>>>>>>>>前提条件出错:", e2);
                super.updateTablePagingStatus(tablePaging_id, 3);
                Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "前提条件异常:" + e2.getMessage());
                super.updateTableTaskRetMessage(this.tableTask.getTableId(), StringUtils.getRetMessage(e2.getMessage(), 300));
                logger.info(tableTask.getTableName() + ":分页" + pagingNumber + " 执行完成!");
                boolean onThreadFinished = super.onThreadFinished(tableTask, task, sourceConn);
                logger.debug(onThreadFinished);
                try {
                    if (null != sourceConn && !sourceConn.isClosed()) {
                        sourceConn.close();
                    }
                } catch (SQLException e) {
                    e.printStackTrace();
                }
                if (null != source_rs) {
                    try {
                        source_rs.close();
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                }
                if (null != source_st) {
                    try {
                        source_st.close();
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                }
                return;
            }

            String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";//set算法接口的路径
            String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");

            //3.脱敏执行
            //获取所有的脱敏列
            MaskingInfo maskingInfo = null;
            Helper helper = new Helper();
            try {
                maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl, tableTask.getTableId());

                if (!"0000".equals(maskingInfo.getRetCode())) {
                    Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, maskingInfo.getRetMessage());
                    return;
                }
            } catch (IOException e) {
                e.printStackTrace();
                RetMsg retMsg = new RetMsg();
                retMsg.setRetCode("9972");
                retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
                super.updateTablePagingStatus(tablePaging_id, 3);
                Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:" + e.getMessage());
                super.updateTableTaskRetMessage(this.tableTask.getTableId(), StringUtils.getRetMessage(e.getMessage(), 300));
                return;
            }
            List<?> colNames = (List<?>) maskingInfo.getMaskCols();
            JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();

            //List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());


            long submit_num = tableTask.getSubmitNumber(); // 批量提交数
            long submit_batch = 1; // 提交批次
            long sourceCount = 0L;
            String retMessage = "";//返回信息

            String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
            try {
                long data_length = 0L;
                int noOfColumns = rsmd.getColumnCount();//列的数量
                String column = "";
                int dataType = 0;
                String columnTypeName = "";
                char[] charBuffer = new char[1024000];

                OK:
                while ((source_rs != null) && (source_rs.next())) {
                    data_length++;
                    ++sourceCount;
                    if (pool.IS_POOL_STOP) {
                        break;
                    }
                    int index = -1;
                    String maskedString = "";//脱敏后的字符串
                    for (int count = 1; count <= noOfColumns; count++) {
                        column = rsmd.getColumnName(count);
                        dataType = rsmd.getColumnType(count);
                        columnTypeName = rsmd.getColumnTypeName(count);
                        index = colNames.indexOf(column);
                        //TIMESTAMP   93
                        try {
                            if ((dataType == 12) || (dataType == 1)
                                    || (dataType == -15)
                                    || (dataType == -16)
                                    || (dataType == -9)
                                    || (dataType == -1)) {
                                String strValue = "";
                                if (dataType == -1) {
                                    try {
                                        strValue = source_rs.getString(count);
                                    } catch (Exception e) {
                                        logFlag++;
                                        if (20 >= logFlag) {
                                            logger.error(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "第" + count + "列异常:", e);
                                            task_logger.error(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "第" + count + "列异常:", e);
                                        }
                                        strValue = "";

                                    }

                                } else {
                                    strValue = source_rs.getString(count);
                                }

                                if (null == strValue) {
                                    maskedString += delimiter;
                                    continue;
                                }


                                if (this.DBCharset.equalsIgnoreCase("ISO8859-1")
                                        || this.DBCharset.equalsIgnoreCase("WE8ISO8859P1")
                                        || this.DBCharset.equalsIgnoreCase("US7ASCII")) {
                                    //	if("WE8ISO8859P1".equals(this.databasecharacter)){

                                    if (null != strValue && !strValue.trim().equals("")) {
                                        strValue = new String(strValue.getBytes("ISO-8859-1"), DB_CHARACTER);
                                        //logger.info("列"+column+"count=:"+count+"脱敏,原值=:"+strValue);
                                    }

                                }
                                String strValue2 = "";
                                if (index >= 0) {

                                    long notMaskingCount = 0L;

                                    try {
                                        if ("".equals(strValue.trim())) {
                                            strValue2 = " ";
                                        } else {

                                        }
                                        strValue2 = clReader[index].encrypt(strValue);

                                        notMaskingCount = Helper.autoStringCheckMasking(autoCheck, strValue, strValue2, column, this.task.getTaskName(),
                                                tableTask, clReader[index]);
                                        //	logger.info("列"+column+"count=:"+count+"脱敏,脱敏后值=:"+strValue);
                                    } catch (Exception e) {
                                        logger.error("列" + column + "count=:" + count + "脱敏异常！" + e);
                                        notMaskingCount = Helper.autoStringCheckMasking(autoCheck, "a", "a", column, this.task.getTaskName(),
                                                tableTask, clReader[index]);
                                        continue OK;
                                    }


                                    if (notMaskingCount >= 0 && notMaskingCount < noMaskingCount) {
                                        sourceCount = sourceCount - 1;
                                        //	targetCount = targetCount-1;
                                        continue OK;
                                    }

                                    if (notMaskingCount >= noMaskingCount) {
                                        sourceCount = sourceCount - 1;
                                        //	targetCount = targetCount-1;
                                        exceedAutoCheckNumber = true;
                                        continue OK;
                                    } else {
                                        //maskedString += "\""+ strValue2+"\""+delimiter;
                                        maskedString += strValue2 + delimiter;
                                    }

                                } else {
                                    //maskedString += "\""+ strValue+"\""+delimiter;
                                    maskedString += strValue + delimiter;
                                }


                            } else if ((dataType == 2) || (dataType == 3)
                                    || (dataType == 4) || (dataType == 5)
                                    || (dataType == -5) || (dataType == -6)
                                    || (dataType == 7) || (dataType == 6)
                                    || (dataType == -7) || (dataType == 8)
                                    || (dataType == 100) || (dataType == 101)) {

                                BigDecimal tempLV = source_rs.getBigDecimal(count);
                                if (tempLV == null) {
                                    maskedString += delimiter;
                                } else {
                                    if (index >= 0) {
                                        String temp = "0";
                                        try {
                                            temp = clReader[index].encrypt(tempLV.toString());
                                            tempLV = new BigDecimal(temp);

                                            //	String aa ="11";
                                            //	aa = aa.split(",")[3];
                                        } catch (Exception e1) {
                                            tempLV = new BigDecimal("0");
                                            logger.error("tempLV=:" + tempLV + "temp==:" + temp + "转换异常！设置成0！");
                                        }

                                    }
                                    maskedString += tempLV + delimiter;
                                }
                            } else if ((dataType == 91) || (dataType == -101) || (dataType == -102)) {


                                Object ob = source_rs.getObject(count);

                                if (null == ob) {
                                    maskedString += delimiter;
                                } else {
                                    if (index >= 0) {
                                        String _ts_value = clReader[index].encrypt(ob.toString());
                                        maskedString += _ts_value + delimiter;
                                    } else {
                                        maskedString += ob.toString() + delimiter;
                                    }

                                }

                            } else if (dataType == 93) {


                                Timestamp ob = source_rs.getTimestamp(count);
                                //String ob =  source_rs.getString(count);

                                //	System.out.println("getString=:"+source_rs.getString(count));
                                //	System.out.println("getObject=:"+source_rs.getObject(count));
                                //	Calendar cal = Calendar.getInstance();

                                //	System.out.println("Calendar==:"+source_rs.getTimestamp(count, cal));

                                if (null == ob) {
                                    maskedString += delimiter;
                                } else {
                                    if (index >= 0) {
                                        String _ts_value = clReader[index].encrypt(ob.toString());
                                        maskedString += _ts_value + delimiter;
                                    } else {
                                        maskedString += ob.toString() + delimiter;
                                    }

                                }
                            } else {
                                if ((dataType == 2004) || (dataType == -2)) {

                                    Blob blob = source_rs.getBlob(count);
                                    if (null != blob) {
                                        String t = new String(blob.getBytes(1L, (int) blob.length()), DB_CHARACTER);
                                        maskedString += t + delimiter;
                                    } else {
                                        maskedString += delimiter;
                                    }
                                } else if (dataType == 2005) {


                                    Clob clob = source_rs.getClob(count);
                                    if (clob != null) {
                                        int readLen = 0;
                                        Reader is = clob.getCharacterStream();
                                        StringBuffer sbTemp = new StringBuffer();
                                        while ((readLen = is.read(charBuffer)) != -1) {
                                            sbTemp.append(charBuffer, 0, readLen);
                                        }
                                        maskedString += sbTemp.toString().replace("\n", "").replace("\r", "") + delimiter;
                                        is.close();
                                    } else {
                                        maskedString += delimiter;
                                    }
								/*
								Clob clob = source_rs.getClob(count);
								if(null != clob){
									String strNR = null;
									strNR = clob.getSubString((long) 1,(int) clob.length());
									if(null != strNR){
										maskedString +=strNR.replace("\n","").replace("\r","")+delimiter;
									}else{
										maskedString += delimiter;
									}
								}else{
									maskedString += delimiter;
								}
								
							*/
								

								/*InputStream is = null;
								try {
									is = source_rs.getBinaryStream(count);
									if (null != is) {
										String t = OracleHelper.getStringByIs(is);
										maskedString += t+delimiter;
									} else {
										maskedString += delimiter;
									}
								} catch (Exception e) {
									e.printStackTrace();
								}*/

                                } else if (dataType == -4) {
                                    InputStream is = null;
                                    try {
                                        is = source_rs.getBinaryStream(count);
                                        if (null != is) {
                                            String t = OracleHelper.getStringByIs(is);
                                            maskedString += t + delimiter;
                                        } else {
                                            maskedString += delimiter;
                                        }
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }
                                } else if (dataType == -3) {
                                    InputStream inputStream = source_rs.getBinaryStream(count);

                                    if (null != inputStream) {
                                        maskedString += "" + delimiter;
                                    } else {
                                        maskedString += delimiter;
                                    }

                                } else {
                                    String strValue = source_rs.getString(count);
                                    String strValue2 = "";
                                    if (index >= 0) {
                                        if ("".equals(strValue.trim())) {
                                            strValue = " ";
                                        } else {
                                            strValue2 = clReader[index].encrypt(strValue);
                                        }
                                        if (strValue.length() < 1) {
                                            strValue = " ";
                                        }

                                        long notMaskingCount = 0L;
                                        notMaskingCount = Helper.autoStringCheckMasking(autoCheck, strValue, strValue2, column, this.task.getTaskName(),
                                                tableTask, clReader[index]);

                                        if (notMaskingCount >= 0 && notMaskingCount < noMaskingCount) {
                                            sourceCount = sourceCount - 1;
                                            //	targetCount = targetCount-1;
                                            continue OK;
                                        }

                                        if (notMaskingCount >= noMaskingCount) {
                                            sourceCount = sourceCount - 1;
                                            //	targetCount = targetCount-1;
                                            exceedAutoCheckNumber = true;
                                            continue OK;
                                        } else {
                                            //maskedString += "\""+ strValue2+"\""+delimiter;
                                            maskedString += strValue2 + delimiter;
                                        }

                                    } else {
                                        maskedString += strValue + delimiter;
                                    }

                                }
                            }
                        } catch (Exception e) {
                            retMessage = e.getMessage();
                            logFlag++;
                            if (20 >= logFlag) {
                                logger.error("第" + count + "列" + column + ";" + dataType + "类型异常:", e);
                                task_logger.error("第" + count + "列" + column + ";" + dataType + "类型异常:", e);
                                e.printStackTrace();
                            }

                        }
                    }
                    //结果集中一行数据拼接的字符串添加到数组
                    maskedString = maskedString.replace("\n", "").replace("\r", "");
                    maskedString = maskedString.substring(0, maskedString.lastIndexOf(delimiter));

                    writeToDeskList.add(maskedString);
                    maskedString = null;
                    if (data_length == (submit_num * submit_batch)) {//  5w*1  /  5w*2   /5w*3

                        logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "总数=:" + data_length + "提交" + submit_num);
                        task_logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "总数=:" + data_length + "提交" + submit_num);

                        submit_batch++;
                        writeStringListToDisk(writeToDeskList, databasecharacter, this.file);

                     //   super.superupdateTableTaskCount(this.tableTask.getTableId(),submit_num);

                        writeToDeskList.clear();
                    }

                    if (data_length%cirroDataUpdateCount==0) {//被整除
                        try{
                            super.superupdateTableTaskCount(this.tableTask.getTableId(), cirroDataUpdateCount);
                        }catch(Exception e){
                            super.updateTableTaskRetMessage(this.tableTask.getTableId(), StringUtils.getRetMessage(e.getMessage(), 300));
                        }

                    }
                }
                if (writeToDeskList.size() > 0 && writeToDeskList.size() < submit_num) {
                    logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "|this.file=:" + this.file + "|writeToDeskList.size()=:" + writeToDeskList.size());
                    task_logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "writeToDeskList.size()=:" + writeToDeskList.size());
                    writeStringListToDisk(writeToDeskList, databasecharacter, this.file);
                   // super.superupdateTableTaskCount(this.tableTask.getTableId(),writeToDeskList.size());
                    writeToDeskList.clear();
                    writeToDeskList = null;
                }
                super.updateTablePagingStatus(tablePaging_id, 2);

            } catch (SQLException e) {
                retMessage = e.getMessage();
                logFlag++;
                if (20 >= logFlag) {
                    Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int) submit_batch, e.getMessage());
                    e.printStackTrace();
                    logger.error(this.targetOwner + this.targetTable, e);
                    task_logger.error(this.targetOwner + this.targetTable, e);
                }
                //4_2.执行完分页线程更新状态
                super.updateTablePagingStatus(tablePaging_id, 3);

            } finally {
                //线程结束后处理
                logger.info(tableTask.getTableName() + ":分页" + pagingNumber + " 执行完成!");
                task_logger.info(tableTask.getTableName() + ":分页" + pagingNumber + " 执行完成!");
                super.updateTableTaskTargetCount(this.tableTask.getTableId(), sourceCount);
              //  super.superupdateTableTaskCount(this.tableTask.getTableId(), sourceCount);
                boolean onThreadFinished = false;
                onThreadFinished = super.onThreadFinished(tableTask, task, sourceConn);
                logger.info(onThreadFinished);
                task_logger.info(onThreadFinished);
                try {
                    if (null != source_rs) {
                        source_rs.close();
                        source_rs = null;
                    }
                    if (null != source_st) {
                        source_st.close();
                        source_st = null;
                    }

                    if (null != sourceConn && !sourceConn.isClosed()) {
                        sourceConn.close();
                        sourceConn = null;
                    }

                } catch (SQLException e) {
                    e.printStackTrace();
                }

            }
        //}
        logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "结束!");
        task_logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber + "结束!");
    }


    /**
     * 查找任务下表的字段校验，生成对应的字段sql语句
     * @param con
     * @param tableTaskMapper
     * @param tableOwner
     * @param tableName
     */
    private void getUpdateSql(Connection con, TableTaskMapper tableTaskMapper, String tableOwner, String tableName) {
    	//return null;
    	/*
        //记录任务名称
        List<String> listStr = new ArrayList<>();
        listStr.add(tableName);
        Map<String, String> createTableSqlMap = new HashMap<>();
        Map<String, String> tableIdMap = new HashMap<>();
        List<String> tableNames = new ArrayList<>();
        //查询任务下的所有表信息
        String strArrayWh = "('" + org.apache.commons.lang3.StringUtils.join(listStr, "','") + "')";
        List<TableTask> taskTableInfos = tableTaskMapper.findTaskTableInfo(strArrayWh);
        for (TableTask tableTask : taskTableInfos) {
            if (org.apache.commons.lang3.StringUtils.isNotBlank(tableTask.getCreateTableSql()) && tableTask.getCreateTableSql().toUpperCase().contains("CREATE")) {
                tableNames.add(tableTask.getTableName());
                createTableSqlMap.put(tableTask.getTableName(), tableTask.getCreateTableSql());
                tableIdMap.put(tableTask.getTableName(), tableTask.getTableId());
            }
        }
        String join = org.apache.commons.lang3.StringUtils.join(tableNames, "','");

        *//**
         * 查询所有表的字段
         *//*
        List<TableInfo> cirrodateList = findCirrodateList(join, con,tableOwner);
        Map<String, String> alterMap = new HashMap<>();
        String sqlStr = "";
        for (TableInfo tableInfo : cirrodateList) {
            String columnTypeStr = "";
            String columnName=tableInfo.getColumnName();
            String createTableSql = createTableSqlMap.get(tableInfo.getTableName());
            //全部变成大写
            createTableSql=createTableSql.toUpperCase();
            if (tableInfo.getDataType().equals("VARCHAR")) {
                columnTypeStr = tableInfo.getColumnName() + " " + tableInfo.getDataType() + "(" + tableInfo.getDataSize() + ")";
            } else {
                columnTypeStr = tableInfo.getColumnName() + " " + tableInfo.getDataType();
            }

            if(org.apache.commons.lang3.StringUtils.isNotBlank(tableOwner)){
                tableOwner=tableOwner+".";
            }
            //拼接表字段新增
            if (!createTableSql.contains(columnTypeStr.toUpperCase())) {//拼接完成看是否存在存在就说嘛该字段已经有了并且格式正确
                if(!createTableSql.contains(columnName.toUpperCase()+" ")) {//校验字段是否存在
                    sqlStr += "alter table " + tableOwner+tableInfo.getTableName() + " add (" + columnTypeStr + ");";
                }else{
                    sqlStr += "alter table " + tableOwner+tableInfo.getTableName() + " modify " + columnTypeStr + ";";
                }
                alterMap.put(tableInfo.getTableName(), sqlStr);
            }
        }
        List<TableTask> tableTasks = new ArrayList<>();
        for (Map.Entry<String, String> map : alterMap.entrySet()) {
            String tableId = tableIdMap.get(map.getKey());
            if (org.apache.commons.lang3.StringUtils.isNotBlank(tableId)) {
                TableTask tableTask = new TableTask();
                tableTask.setTableId(tableId);
                tableTask.setAttribute8(map.getValue());
                tableTasks.add(tableTask);
            }
        }
        if (!tableTasks.isEmpty()) {
            tableTaskMapper.batchUpdateHdTableTask(tableTasks);
        }
    */}


    public List<TableInfo> findCirrodateList(String join, Connection conn, String tableOwner) {
        List<TableInfo> cirrodateList = new ArrayList<TableInfo>();
        String sql = "select * from V$USER_TAB_COLUMNS where SCHEMA_name='"+tableOwner+"' and table_name in ('" + join + "')";
        try {
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                TableInfo tableInfo = new TableInfo();
                tableInfo.setTableName(rs.getString("TABLE_NAME"));
                tableInfo.setColumnName(rs.getString("COLUMN_NAME"));
                tableInfo.setDataType(rs.getString("DATA_TYPE"));
                tableInfo.setDataSize(rs.getString("DATA_SIZE"));
                cirrodateList.add(tableInfo);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return cirrodateList;
    }

}

class TableInfo {
    private String tableName;
    private String columnName;
    private String dataType;
    private String dataSize;


    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public String getDataSize() {
        return dataSize;
    }

    public void setDataSize(String dataSize) {
        this.dataSize = dataSize;
    }
}