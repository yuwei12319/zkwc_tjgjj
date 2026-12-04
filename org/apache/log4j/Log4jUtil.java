package org.apache.log4j;

import java.util.concurrent.ConcurrentHashMap;

import com.zhhr.util.ParamUtil;

/**
 * Created by Administrator on 2017/12/10.
 */
public final class Log4jUtil {
    private final static ConcurrentHashMap<String,Logger> loggerMap = new ConcurrentHashMap<String, Logger>();
    public static Logger getLogger(String name) {
        Logger logger = loggerMap.get(name);
        if (null != logger) {
            return logger;
        }
        return createNewLogger(name);
    }
    private static Logger createNewLogger(String name) {
        Logger logger = Logger.getLogger(name);
        logger.removeAllAppenders();
        logger.setLevel(Level.DEBUG);
        logger.setAdditivity(false);
        RollingFileAppender appender = new RollingFileAppender();
        PatternLayout layout = new PatternLayout();
        String conversionPatten = "[%d] %p %t %c - %m%n";
        layout.setConversionPattern(conversionPatten);
        appender.setLayout(layout);
        
        String TASK_LOG_PATH = ParamUtil.getParamValue("TASK_LOG_PATH");
        TASK_LOG_PATH = (null==TASK_LOG_PATH || "".equals(TASK_LOG_PATH))?"/usr/tmp/":TASK_LOG_PATH;
        String TASK_LOG_MAXFILESIZE = ParamUtil.getParamValue("TASK_LOG_MAXFILESIZE");
        TASK_LOG_MAXFILESIZE = (null == TASK_LOG_MAXFILESIZE || "".equals(TASK_LOG_MAXFILESIZE))?"500M":TASK_LOG_MAXFILESIZE;
     //   String basePath = "/usr/tmp/logs/";
        String basePath = TASK_LOG_PATH;
        appender.setFile(basePath + name + ".log");
        appender.setEncoding("utf-8");
        appender.setMaxBackupIndex(10);
        appender.setMaxFileSize(TASK_LOG_MAXFILESIZE);
        appender.setAppend(true);
        appender.activateOptions();
        logger.addAppender(appender);
        loggerMap.put(name,logger);
        return logger;
    }
}
