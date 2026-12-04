package com.hbase.utils;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.hadoop.hbase.Cell;
import org.apache.hadoop.hbase.CellUtil;
import org.apache.hadoop.hbase.HColumnDescriptor;
import org.apache.hadoop.hbase.HTableDescriptor;
import org.apache.hadoop.hbase.NamespaceDescriptor;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Admin;
import org.apache.hadoop.hbase.client.Result;
import org.apache.hadoop.hbase.client.ResultScanner;
import org.apache.hadoop.hbase.client.Scan;
import org.apache.hadoop.hbase.client.Table;
import org.apache.hadoop.hbase.client.coprocessor.AggregationClient;
import org.apache.hadoop.hbase.client.coprocessor.LongColumnInterpreter;
import org.apache.hadoop.hbase.filter.Filter;
import org.apache.hadoop.hbase.filter.FilterList;
import org.apache.hadoop.hbase.filter.PageFilter;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.log4j.Logger;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.parser.Feature;
import com.core.utils.ConnectionBroker;
import com.core.utils.JSONUtils;

public class HbaseUtils {
	private static Logger logger = Logger.getLogger(HbaseUtils.class);

	/**
	 * 查询name space
	 * 
	 * @param connection
	 * @return
	 */
	public static List<String> getNamespaces(HbaseConnection connection) {
		List<String> list = new ArrayList<String>();
		try {
			NamespaceDescriptor[] namespaceDescriptors = connection.getHbaseConnection().getAdmin()
					.listNamespaceDescriptors();
			for (NamespaceDescriptor namespaceDescriptor : namespaceDescriptors) {
				list.add(namespaceDescriptor.getName());
			}
		} catch (IOException e) {
			logger.error("获取HBASE namespace 发生异常！");
			e.printStackTrace();
		} finally {
			connection.close();
		}
		return list;
	}
	public static HbaseConnection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		HbaseConnection conn = null;
		try {
			conn = (HbaseConnection) cb.makeHbaseConnection(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return conn;
	}

	// 查看已有表
	public static List<String> getTables(HbaseConnection connection,String namespace) {
		List<String> list = new ArrayList<String>();
		try {
			HTableDescriptor[] tableDess = connection.getHbaseConnection().getAdmin().listTableDescriptorsByNamespace(namespace);
			for (HTableDescriptor tableDes : tableDess) {
				list.add(tableDes.getTableName().getQualifierAsString());
			}
		} catch (IOException e) {
			logger.error("获取HBASE tableName 发生异常！");
			e.printStackTrace();
		} finally {
			// connection.close();
		}
		return list;
	}
	public static ArrayList<String> getColnames(HbaseConnection connection,String namespace,String tableName)   {
		ArrayList<String> list=new ArrayList<String>();
		list.add("ROW");
		Filter filter = new PageFilter(1);
		FilterList filterList = new FilterList();
		filterList.addFilter(filter);
		Table table = null;
		 Map<String, Object> jsonMap =null;
			LinkedHashMap<String, String> rowMap = new LinkedHashMap<String, String>();
			try {
				table = connection.getHbaseConnection().getTable(TableName.valueOf(namespace+":"+tableName));
				Scan scan = new Scan();
				scan.setFilter(filterList);
				ResultScanner results = table.getScanner(scan);
				for (Result result : results) {
					for (Cell cell : result.rawCells()) {
						String family = Bytes.toString(cell.getFamilyArray(),cell.getFamilyOffset(),cell.getFamilyLength());
						String colName = Bytes.toString(cell.getQualifierArray(), cell.getQualifierOffset(),cell.getQualifierLength());
						//判断value 是否为json 数据
						String value = Bytes.toString(CellUtil.cloneValue(cell));
						boolean b=JSONUtils.isJSONValid(value);
						if(b) {
							 jsonMap = JSON.parseObject(value, new Feature[] { Feature.OrderedField });
							 JSONUtils.recursionJSON(jsonMap, rowMap,family + ":" + colName); 
							 list.addAll(rowMap.keySet());
							 rowMap.clear();
						}else {
							list.add(family+":"+colName);
						}
					}
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		return list;
	}
	public static HTableDescriptor[] getHTableDescriptors(HbaseConnection connection,String namespace) throws IOException {
			HTableDescriptor[] tableDess = connection.getHbaseConnection().getAdmin().listTableDescriptorsByNamespace(namespace);
			return tableDess;
	}
	public static String getCreateSQL(HbaseConnection connection, String sourceTable, String targetNamespace)
			throws IOException {
		StringBuffer sbSql = new StringBuffer();
		sbSql.append("create '").append(targetNamespace).append(":")
				.append(sourceTable.indexOf(":") > 0 ? sourceTable.split(":")[1] : sourceTable).append("' ,");
		HTableDescriptor tableDes = connection.getHbaseConnection().getAdmin()
				.getTableDescriptor(TableName.valueOf(sourceTable));
		HColumnDescriptor[] colDess = tableDes.getColumnFamilies();

		for (HColumnDescriptor colDes : colDess) {
			// 创建列族
			sbSql.append("{NAME=>'").append(colDes.getNameAsString()).append("' ");
			// 创建版本
			sbSql.append(",VERSIONS=>").append(colDes.getValue("VERSIONS"));
			// 创建布隆过滤器
			sbSql.append(",BLOOMFILTER=>'").append(colDes.getValue("BLOOMFILTER")).append("' ");
			// 创建数据压缩方式
			sbSql.append(",COMPRESSION=>'").append(colDes.getValue("COMPRESSION")).append("' ");
			// 创建数据过期时间
			sbSql.append(",TTL=>'").append(colDes.getValue("TTL")).append("' ");
			// 创建数据是否常驻内存，默认为false
			sbSql.append(",IN_MEMORY=>").append(colDes.getValue("IN_MEMORY"));
			// 创建是否开启block cache缓存，默认开启。
			sbSql.append(",BLOCKCACHE=>").append(colDes.getValue("BLOCKCACHE")).append("},");
		}
		return sbSql.substring(0, sbSql.lastIndexOf(","));
	}

	/**
	 * 分页
	 * 
	 * @param con
	 * @param tableName
	 * @param pageSize
	 * @return
	 */
	public static List<LinkedHashMap<String, String>> getHbaseDataByPageSize(HbaseConnection con, String tableName,
			int pageSize) {
		List<LinkedHashMap<String, String>> list = new ArrayList<LinkedHashMap<String, String>>();
		Filter filter = new PageFilter(pageSize);
		FilterList filterList = new FilterList();
		filterList.addFilter(filter);
		Table table = null;
		try {
			table = con.getHbaseConnection().getTable(TableName.valueOf(tableName));
			Scan scan = new Scan();
			scan.setFilter(filterList);
			// scan..withStartRow(Bytes.toBytes(NEXTROWKEY)).setFilter(filter);
			// scan= new Scan(Bytes.toBytes(NEXTROWKEY),filter);
			ResultScanner results = table.getScanner(scan);
			for (Result result : results) {
				LinkedHashMap<String, String> rowMap = new LinkedHashMap<String, String>();
				for (Cell cell : result.rawCells()) {
					// String row = Bytes.toString(cell.getRowArray(), cell.getRowOffset(),
					// cell.getRowLength());
					String family = Bytes.toString(cell.getFamilyArray(), cell.getFamilyOffset(),
							cell.getFamilyLength());
					String colName = Bytes.toString(cell.getQualifierArray(), cell.getQualifierOffset(),
							cell.getQualifierLength());
					String value = Bytes.toString(cell.getValueArray(), cell.getValueOffset(), cell.getValueLength());
					//判断value 是否为json 数据
					boolean b=JSONUtils.isJSONValid(value);
					if(b) {
				       Map<String, Object> jsonMap = JSON.parseObject(value, new Feature[] { Feature.OrderedField });
					   JSONUtils.recursionJSON(jsonMap, rowMap,family + ":" + colName); 	
					}else {
						rowMap.put(family + ":" + colName, value);
					}
					
					
				}
				list.add(rowMap);
			}
		} catch (IOException e) {
			logger.error("获取HBAE数据异常！");
			e.printStackTrace();
		}

		return list;
	}
	
	  public  static Long rowCountByCoprocessor(HbaseConnection conn,String tablename){
		  long num=0L;
	        try {
	            //提前创建connection和conf
	            Admin admin = conn.getHbaseConnection().getAdmin();
	            TableName name=TableName.valueOf(tablename);
	            //先disable表，添加协处理器后再enable表
	            admin.disableTable(name);
	            HTableDescriptor descriptor = admin.getTableDescriptor(name);
	            String coprocessorClass = "org.apache.hadoop.hbase.coprocessor.AggregateImplementation";
	            if (! descriptor.hasCoprocessor(coprocessorClass)) {
	                descriptor.addCoprocessor(coprocessorClass);
	            }
	            admin.modifyTable(name, descriptor);
	            admin.enableTable(name);

	            //计时
	           long start=System.currentTimeMillis();
	            Scan scan = new Scan();
	            AggregationClient aggregationClient = new AggregationClient(admin.getConfiguration());
	              num=aggregationClient.rowCount(name, new LongColumnInterpreter(), scan);
	           logger.info("统计表：["+tablename+"]数量["+num+"]统计耗时：" +(System.currentTimeMillis()-start)/1000.0+"秒");
	        } catch (Throwable e) {
	            e.printStackTrace();
	        }
			return num;
	    }
	public static void main(String[] args) throws Exception {

	}
	
	/**
	 * 获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public  static List<Long> getPagingTableSQL(
			String tableOwner, String tableName, 
			long splitNumber, long total){
		List<Long> list = new ArrayList<Long>();
		if (total <= 0) {
		 logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				list.add(1L);
		}else if(splitNumber >= total){//分页数量>=表的总量
			list.add(1L);
			return list;
		}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		for (long i = 1; i <= tableThreadNum; i++) {
			list.add(i);
}

		return list;
	}
	
	
}
