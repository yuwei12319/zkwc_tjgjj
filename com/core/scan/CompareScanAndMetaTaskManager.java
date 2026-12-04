package com.core.scan;

import com.core.mask.bean.TaskMsg;
import com.core.pool.PausableThreadPoolExecutor;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.zhhr.dao.ScanSyncTaskMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.entity.*;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.SpringUtil;
import org.apache.log4j.Logger;

import java.lang.reflect.Constructor;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

public class CompareScanAndMetaTaskManager {

    private static Logger logger = Logger.getLogger(CompareScanAndMetaTaskManager.class);


    public static Map<String, ThreadPool> compareScanTaskMap = new HashMap<String,ThreadPool>(); //scanTaskMap pool

    private static Boolean isRestart=false;
    /*
     * 启动扫描任务
     * @see java.util.concurrent.Callable#call()
     */
    @SuppressWarnings("unchecked")
    public synchronized static TaskMsg startTask(ScanTask scanTask, Users users, SourceTargetDef sourceDef, String realPath){
        TaskMsg msg = new TaskMsg();
        //1.检查参数
        ScanTaskMapper scanTaskDm=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
        //查询该任务是否正在执行中
        int count=-1;
        if(isRestart){
            count=0;
            isRestart=false;
        }else{
            count = scanTaskDm.getCompareTaskByscanTaskIdAndStatus(scanTask.getScanTaskId());
        }
        if(count>0){
            msg.setSuccess(false);
            msg.setMsg("任务正在执行中!,请勿重复点击!");
            return msg;
        }
        msg.setSuccess(true);
        msg.setMsg("启动任务成功");//传给前台的信息 赋予默认值和默认信息。
        ThreadPool scanThreadPool = null;
        if(null!=compareScanTaskMap.get(scanTask.getScanTaskId())){
            scanThreadPool = compareScanTaskMap.get(scanTask.getScanTaskId());
            PausableThreadPoolExecutor executor = scanThreadPool.pausableThreadPool;
            if(executor.getPauseState()){
                executor.resume();
                msg.setSuccess(true);
                msg.setMsg("任务开始继续执行");
                //2.修改任务状态
                String localIP = HttpUtils.getLocalIP();
                scanTask.setExecuteCondition(localIP);//执行条件字段  放ip
                logger.info("taskID=:" + scanTask.getScanTaskId() + "|localIP=:" + localIP);
                scanTask.setCompareStartDate(new Date());
                scanTask.setCompareStatus(1);
                scanTask.setCompareSumTotal(1);
                scanTask.setCompareCompleteTotal(0);
                scanTask.setCompareRetmessage(" ");
                scanTaskDm.updateByPrimaryKeySelective(scanTask);
                return msg;
            }
        }else{
            scanThreadPool = new ThreadPool(scanTask.getThreadCount());
            compareScanTaskMap.put(scanTask.getScanTaskId(), scanThreadPool);
        }
        //String sourceTargetId = scanTask.getSourceTargetId();
        //HD_SOURCE_TARGET_DEF
        //MEDIA_TYPE
        //介质类型：DB数据库；FILE文件
        String media_type = sourceDef.getMediaType();//DB数据库；FILE文件
        String data_base = sourceDef.getDataBase();//数据库类型:ORACLE；DB2；MYSQL；SERVERSQL；GBASE；
        //2.修改任务状态
        String localIP = HttpUtils.getLocalIP();
        scanTask.setExecuteCondition(localIP);//执行条件字段  放ip
        logger.info("taskID=:" + scanTask.getScanTaskId() + "|localIP=:" + localIP);
        scanTask.setCompareStartDate(new Date());
        scanTask.setCompareEndDate(null);
        scanTask.setCompareStatus(1);
        scanTask.setCompareSumTotal(1);
        scanTask.setCompareCompleteTotal(0);
        scanTask.setCompareRetmessage(" ");
        ConnectionBroker connectionbroker=new ConnectionBroker();
        //scanTask.setScanNo(connectionbroker.getSequence("HD_SCAN_SYNC_TASK", 0)+"");
        //scanTask.setAttribute10(realPath);
        scanTaskDm.updateByPrimaryKeySelective(scanTask);
        TaskHis taskHis = null;
        ScanTaskMapper tm = (ScanTaskMapper)SpringUtil.getBean("scanTaskMapper");
        //==============end===================
        //3.加载扫描驱动
        if(media_type.equals("DB")){//数据库扫描
            Class clazz =null;
            try {
              /*  if( data_base.equals("ORACLE")){//ORACLE
                    clazz = Class.forName("com.core.scan.SyncScan");
                }else if(data_base.equals("GREENPLUM")){
                    clazz = Class.forName("com.core.scan.SyncScan");
                }else if(data_base.equals("AS400")){
                    clazz = Class.forName("com.core.scan.SyncScan");
                } else if(data_base.equals("SQLSERVER")){
                    clazz = Class.forName("com.core.scan.SyncScan");
                }else if(data_base.equals("MYSQL")){
                    clazz = Class.forName("com.core.scan.SyncScan");
                }else if(data_base.equals("TiDB")){
                    clazz = Class.forName("com.core.scan.SyncScan");
                }else if(data_base.equals("POSTGRESQL")){
                    clazz = Class.forName("com.core.scan.SyncScan");
                }else if(data_base.equals("CIRRODATA")){
                    clazz = Class.forName("com.core.scan.SyncScan");
                }else if(data_base.equals("OBORACLE")){
                    clazz = Class.forName("com.core.scan.SyncScan");
                }else if(data_base.equals("OBMYSQL")){
                    clazz = Class.forName("com.core.scan.SyncScan");*/
               // if(data_base.equals("CIRRODATA")){
                    clazz = Class.forName("com.core.scan.CompareScanAndMeta");
              //  }else{
               //     logger.error("对比任务失败retCode=9999；retMessage=对比任务失败，暂不支持该数据库类型扫描data_base=["+data_base+"]");
              //      msg.setSuccess(false);
              //      msg.setMsg("暂不支持该数据库类型对比["+data_base+"]");
              //      return msg;
             //   }
                Constructor constructor = clazz.getConstructor(ThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class);
                AbstractScanTask scanTask1 = (AbstractScanTask) constructor.newInstance(scanThreadPool,scanTask,users,sourceDef);
                scanTask1.start();
            } catch (Exception e) {
                e.printStackTrace();
                msg.setSuccess(false);
                msg.setMsg("加载文件目标驱动出错!");
                return msg;
            }
            msg.setSuccess(true);
            msg.setMsg("扫描任务启动成功!");
        }else if(media_type.equals("HDFS")){
            logger.info("加载HDFS扫描程序");
            try {
                Class clazz = Class.forName("com.hdfs.scan.HdfsScan");
                Constructor constructor = clazz.getConstructor(ThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class);
                AbstractScanTask hdfsScan = (AbstractScanTask) constructor.newInstance(scanThreadPool,scanTask,users,sourceDef);
                hdfsScan.start();
            } catch (Exception e) {
                msg.setSuccess(false);
                msg.setMsg("加载HDFS驱动出错!");
                e.printStackTrace();
            }
            return msg;
        }
        return msg;
    }
    /**
     * 暂停任务
     * @param task
     * @return
     */
    public synchronized static TaskMsg pauseTask(ScanTask task){
        TaskMsg msg =new TaskMsg();

        ThreadPool pool = compareScanTaskMap.get(task.getScanTaskId());
        if (null != pool) {
            PausableThreadPoolExecutor executor = pool.pausableThreadPool;
            executor.pause();
            msg.setSuccess(true);
            msg.setMsg("暂停成功");
            ScanTaskMapper scanTaskMapper=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
            ScanTask scanTask=new ScanTask();
            scanTask.setCompareStatus(4);
            scanTask.setScanTaskId(task.getScanTaskId());
            scanTaskMapper.updateByPrimaryKeySelective(scanTask);
        }
        else{
            msg.setSuccess(false);
            msg.setMsg("暂停失败");
        }

        return msg;

    }
    /**停止任务
     * @param task
     * @return
     */
    public synchronized static TaskMsg stopTask(ScanTask task){
        TaskMsg msg = new TaskMsg();
        ThreadPool pool = compareScanTaskMap.get(task.getScanTaskId());
        if (null != pool) {
            ThreadPoolExecutor executor = pool.pausableThreadPool;
            if(null!=executor){
                executor.shutdownNow();
                pool.IS_POOL_STOP = true;//跳出正在运行的线程
                while(executor.isTerminated()){
                    compareScanTaskMap.remove(task.getScanTaskId());
                    pool.destroyPool();
                    break;
                }
            }

            //修改扫描任务状态
            ScanTaskMapper scanTaskMapper=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
            ScanTask scanTask=new ScanTask();
            scanTask.setCompareStatus(5);
            scanTask.setScanTaskId(task.getScanTaskId());
            scanTaskMapper.updateByPrimaryKeySelective(scanTask);
            compareScanTaskMap.remove(task.getScanTaskId());
            msg.setSuccess(true);
            msg.setMsg("停止成功");
        }
        else{
            msg.setSuccess(true);
            msg.setMsg("该任务已经停止");
        }

        return msg;
    }
    /**
     * 重新执行
     * @param task
     * @return
     */
    public synchronized static TaskMsg restartTask(ScanTask scanTask,Users users,SourceTargetDef sourceDef,String realPath){
        isRestart=true;
        stopTask(scanTask);
        startTask(scanTask, users, sourceDef,realPath);

        TaskMsg msg =new TaskMsg();
        msg.setSuccess(true);
        msg.setMsg("重新执行成功");
        return msg;
    }

    /**
     * 重新设置线程池大小
     * @param taskId
     * @return
     */
    public synchronized static TaskMsg resetThreadPoolSize(String taskId){
        TaskMsg msg =new TaskMsg();
        msg.setSuccess(true);
        msg.setMsg("设置线程池大小成功");
        ThreadPool pool = compareScanTaskMap.get(taskId);
        if (null != pool) {
            pool.pausableThreadPool.setMaximumPoolSize(20);
            msg.setSuccess(true);
            msg.setMsg("重新设置成功");
        } else {
            msg.setSuccess(true);
            msg.setMsg("重新设置失败");
        }
        return msg;
    }




}