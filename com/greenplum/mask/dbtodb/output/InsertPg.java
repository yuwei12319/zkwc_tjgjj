/**
 * 
 */
package com.greenplum.mask.dbtodb.output;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import org.postgresql.core.BaseConnection;

import com.greenplum.mask.dbtodb.PostgreSQLDatabase;

/**
 * insert 方式导入到数据库
 * @author Charles Young
 */
public class InsertPg implements Runnable {

    // 数据库连接信息
	private final PostgreSQLDatabase psqldb;

    // 数据库输入阻塞队列
	private final BlockingQueue<String> blockingQueue;

	// 完成
	private AtomicBoolean isFinish = new AtomicBoolean(false);

	// 表名
	private String tableName;

	// 分隔符
	private String delimiter;

	// 每次分段提交, 批量提交的行数
	private int sectionLineCount;

	// 字段数组
	private String[] columns;

	// 字段类型数组
	private int[] columnTypes;

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public void setSectionLineCount(int sectionLineCount) {
		this.sectionLineCount = sectionLineCount;
	}

	public void setColumns(String[] columns) {
		this.columns = columns;
	}

	public void setColumnTypes(int[] columnTypes) {
		this.columnTypes = columnTypes;
	}

	public void setDelimiter(String delimiter) {
		this.delimiter = delimiter;
	}

	public void finish() {
		isFinish.set(true);
	}

	/**
	 * 构造函数
	 * @param psqldb 导入数据库连接
	 * @param blockingQueue 导入阻塞队列
	 */
	public InsertPg(PostgreSQLDatabase psqldb, BlockingQueue<String> blockingQueue) {
		this.psqldb = psqldb;
		this.blockingQueue = blockingQueue;
	}

	/**
	 * 生成导入sql语句
	 * @return
	 */
	private String getInsertCommand() {
		StringBuilder contents = new StringBuilder(500);
		contents.append("INSERT INTO ");
		contents.append(tableName);
		contents.append("(");

		boolean isFirst = true;
		for (String column : columns) {
			if (isFirst) {
				isFirst = false;
			} else {
				contents.append(", ");
			}
			contents.append(column);
		}

		contents.append(") values (");

		isFirst = true;
		for (int i=0; i<columns.length; i++) {
			if (isFirst) {
				isFirst = false;
			} else {
				contents.append(", ");
			}
			contents.append("?");
		}

		contents.append(")");

		System.out.println(contents.toString());
		return contents.toString();
	}

    /**
     * 导入线程。
     */
	@Override
	public void run() {
		BaseConnection connection = null;
		PreparedStatement pstmt = null;
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss.SSS");
		System.out.println(sdf.format(new Date()) + ": begin copy in.");

		try {
            // 建立连接
			connection =  (BaseConnection) psqldb.getConnection();
			if (connection == null) {
				throw new RuntimeException("connect import database failed.");
			}
			connection.setAutoCommit(false);
			pstmt = connection.prepareStatement(getInsertCommand());
		} catch (SQLException e) {
		}

		try {
			long count = 0;
			int cln = 0; // current line number.
			long beginTime = System.currentTimeMillis();
			String line;
			// 每次读取一行数据
			while ((line = blockingQueue.take()) != null) {
				try {

		            // 插入一行数据
					insertOneLine(pstmt, line);

					// 当到达批量提交的数目, 则批量提交
					if (++cln == sectionLineCount) {
						cln = 0;
						long endTime = System.currentTimeMillis();
						System.out.println("pst+batch："+(endTime-beginTime)+"秒");
						beginTime = endTime;
						// 批量提交
						bulkCommit(connection, pstmt);
						count += sectionLineCount;
						System.out.println("commit: " + count);
					}

				} catch (SQLException e) {
				    // 断线重连
					if (psqldb.isDisconnection(connection)) {
						try {
							connection = (BaseConnection) psqldb.getConnection(3);
							if (connection == null)
								throw new RuntimeException("connect import database disconnection.");
							pstmt = connection.prepareStatement(getInsertCommand());
						} catch (SQLException e1) {
							throw new RuntimeException("connect import database disconnection.");
						}
					}
					// 错误数据丢弃
				}
			}

			// 最后提交
			try {
				if (cln != 0) {
					long endTime = System.currentTimeMillis();
					System.out.println("pst+batch："+(endTime-beginTime)+"秒");
					beginTime = endTime;
					bulkCommit(connection, pstmt);
					count += cln;
					System.out.println("commit: " + count);
				}
			} catch (SQLException e) {
				// 最后剩下的数据量不大，如果发生断线，不重连。
				// 数据错误丢弃
			}
			
		} catch (InterruptedException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
	}

	/**
	 * 批量commmit。
	 * @param conn 连接
	 * @param pstmt statement
	 * @return
	 * @throws SQLException
	 */
	private int bulkCommit(BaseConnection conn, PreparedStatement pstmt) throws SQLException {
		pstmt.executeBatch();
		pstmt.clearBatch();
		conn.commit();
		return 0;
	}

	/**
	 * 执行一条插入。
	 * @param pstmt
	 * @param line
	 * @throws SQLException
	 */
	private void insertOneLine(PreparedStatement pstmt, String line) throws SQLException {
		String[] values = line.split(delimiter);
		String val;
		for (int i=0; i<values.length; i++) {
			int columnType = columnTypes[i];
			val = values[i];
			if (i == 15)
				i = i+1-1;
			switch (columnType) {
				case Types.BIT:
	            {
	                if (val.equalsIgnoreCase("true") || val.equalsIgnoreCase("1") || val.equalsIgnoreCase("t")) {
	                	pstmt.setBoolean(i+1, true);
	                	break;
	                }
                	if (val.equalsIgnoreCase("false") || val.equalsIgnoreCase("0") || val.equalsIgnoreCase("f")) {
	                    pstmt.setBoolean(i+1, false);
	                    break;
                	}
                	throw new RuntimeException("error boolean type");
	            }
				case Types.VARCHAR:
	            case Types.LONGVARCHAR:
	            	pstmt.setString(i+1, val);
	            	break;
	            case Types.BIGINT:
	            	pstmt.setLong(i+1, Long.parseLong(val));
	            	break;
	            case Types.INTEGER:
	            	pstmt.setInt(i+1, Integer.parseInt(val));
	            	break;
	            case Types.SMALLINT:
	            case Types.TINYINT:
	            	pstmt.setShort(i+1, Short.parseShort(val));
	            	break;
	            case Types.FLOAT:
	            case Types.DOUBLE:
	            	pstmt.setDouble(i+1, Double.parseDouble(val));
	            	break;
	            case Types.REAL:
	            	pstmt.setFloat(i+1, Float.parseFloat(val));
	            	break;
	            case Types.NUMERIC:
	            case Types.DECIMAL:
	            	pstmt.setBigDecimal(i+1, new BigDecimal(val));
	            	break;
	            case Types.TIME:
	            	SimpleDateFormat sdf_time = new SimpleDateFormat("HH:mm:ss.SSS");
					try {
						pstmt.setTime(i+1, new java.sql.Time(sdf_time.parse(val).getTime()));
					} catch (ParseException e) {
						throw new RuntimeException("parse time: " + val + "error.", e);
					}
	            	break;
	            case Types.TIMESTAMP:
	            case Types.DATE:
	            	pstmt.setDate(i+1, java.sql.Date.valueOf(val));
	            	break;
	            default:
	            	pstmt.setString(i+1, val);
			}
		}
		pstmt.addBatch();
	}
}
