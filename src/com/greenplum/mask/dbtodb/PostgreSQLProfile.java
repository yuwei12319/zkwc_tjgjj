/**
 * 
 */
package com.greenplum.mask.dbtodb;

import java.util.Map;

import beans.JavaClassReaderInterface;

/**
 * 脱敏配置
 * @author Charles Young
 *
 */
public class PostgreSQLProfile {
	// optional: 脱敏线程数。不宜设置过大, 提升数目并无过大提升。默认线程数为1。
	private int threadNumber;
	// required: 源表
	private String loadTable;
	//源表copy sql
	private String loadTableSql;
	//是否分区脱敏
	private boolean isPartitionExecuted;
	// required: 目标表
	private String targetTable;
	// required: 脱敏字段和脱敏方法
	private Map<String, String> maskMethodPairs;
	// required: 脱敏实例池
	private Map<String, JavaClassReaderInterface[]> methodPool;

	// optional: 字段分隔符。默认为字符0x01。
	private String delimiter;
	
	// 3个参数为insert提交 专用参
	// optional: 是否分段提交。默认整体提交。true 为启用insert插入方式。
	private boolean sectionCommit = false;
	// optional: 当sectionCommit为true时生效, 分段提交每次插入的条数。默认10000条。
	private int sectionLineCount = 10000;
	// optional: 当sectionCommit为true时生效, 分段提交的线程数。默认1个线程。
	private int insertThreadNumber = 1;

	// optional: 只有copyIn方式有效。跳过错误最大数目。默认100。但错误不包括数据库约束, 数据库约束不能跳过。
	private int skipRowCount = 100;
	// optional: 只有copyIn方式有效。错误行记录表, 应该在目标数据库建立同名的表。如果这个字段为空
	//           或者""则不保存错误行, 默认值为null, 不记录。
	private String errorTable = null;

	//这3个参数暂无用  ：计划用来标识脱敏前是否清除目标表，此功能未实行
	public static final String LOAD_INSERT = "insert";
	public static final String LOAD_TRUNCATE = "truncate";
	// no use: 插入前是否truncate表。
	private String loadAction;
	
	private String  logFilePath;
	private String interfaceUrl;
	
	

	public String getLogFilePath() {
		return logFilePath;
	}

	public void setLogFilePath(String logFilePath) {
		this.logFilePath = logFilePath;
	}

	public String getInterfaceUrl() {
		return interfaceUrl;
	}

	public void setInterfaceUrl(String interfaceUrl) {
		this.interfaceUrl = interfaceUrl;
	}

	public int getThreadNumber() {
		return threadNumber;
	}

	public void setThreadNumber(int threadNumber) {
		this.threadNumber = threadNumber;
	}

	public String getLoadTable() {
		return loadTable;
	}

	public void setLoadTable(String loadTable) {
		this.loadTable = loadTable;
	}

	public String getTargetTable() {
		return targetTable;
	}

	public void setTargetTable(String targetTable) {
		this.targetTable = targetTable;
	}

	public String getDelimiter() {
		return delimiter;
	}

	public void setDelimiter(String delimiter) {
		this.delimiter = delimiter;
	}

	public String getLoadAction() {
		return loadAction;
	}

	public void setLoadAction(String loadAction) {
		this.loadAction = loadAction;
	}

	public boolean isSectionCommit() {
		return sectionCommit;
	}

	public void setSectionCommit(boolean sectionCommit) {
		this.sectionCommit = sectionCommit;
	}

	public int getSectionLineCount() {
		return sectionLineCount;
	}

	public void setSectionLineCount(int sectionLineCount) {
		this.sectionLineCount = sectionLineCount;
	}

	public int getInsertThreadNumber() {
		return this.insertThreadNumber;
	}

	public void setInsertThreadNumber(int insertThreadNumber) {
		this.insertThreadNumber = insertThreadNumber;
	}

	public int getSkipRowCount() {
		return skipRowCount;
	}

	public void setSkipRowCount(int skipRowCount) {
		this.skipRowCount = skipRowCount;
	}

	public Map<String, String> getMaskMethodPairs() {
		return maskMethodPairs;
	}

	public void setMaskMethodPairs(Map<String, String> maskMethodPairs) {
		this.maskMethodPairs = maskMethodPairs;
	}

	public PostgreSQLProfile() {
		this.delimiter = new String(new char[] {0x01});
		this.loadAction = LOAD_INSERT;
		this.threadNumber = 1;
	}

	/**
	 * @param methodPool
	 */
	public void setMethodPool(Map<String, JavaClassReaderInterface[]> methodPool) {
		this.methodPool = methodPool;
	}

	public Map<String, JavaClassReaderInterface[]> getMethodPool() {
		return this.methodPool;
	}

	public String getErrorTable() {
		return errorTable;
	}

	public void setErrorTable(String errorTable) {
		this.errorTable = errorTable;
	}

	public String getLoadTableSql() {
		return loadTableSql;
	}

	public void setLoadTableSql(String loadTableSql) {
		this.loadTableSql = loadTableSql;
	}

	public boolean isPartitionExecuted() {
		return isPartitionExecuted;
	}

	public void setPartitionExecuted(boolean isPartitionExecuted) {
		this.isPartitionExecuted = isPartitionExecuted;
	}

}
