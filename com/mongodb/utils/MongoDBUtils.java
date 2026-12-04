package com.mongodb.utils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.bson.Document;

import com.core.utils.ConnectionBroker;
import com.mongodb.BasicDBObject;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoIterable;

import beans.JavaClassReaderInterface;

public class MongoDBUtils {
	private static Logger logger = Logger.getLogger(MongoDBUtils.class);

	public static List<String> getMongoDbs(MongoDbConnection con) {
		MongoClient client = con.getMongoClient();
		List<String> list = new ArrayList<String>();
		MongoIterable<String> dbNames = client.listDatabaseNames();
		for (String dbName : dbNames) {
			list.add(dbName);
		}
		return list;

	}

	public static List<String> getMongoCols(MongoDbConnection con, String databaseName) {
		MongoClient client = con.getMongoClient();
		List<String> list = new ArrayList<String>();
		MongoDatabase mongoDatabase = client.getDatabase(databaseName);
		MongoIterable<String> cols = mongoDatabase.listCollectionNames();
		for (String col : cols) {
			list.add(col);
		}
		return list;

	}

	public static Long getMongoColCount(MongoDbConnection con, String databaseName, String col) {
		MongoClient client = con.getMongoClient();
		// List<String> list =new ArrayList<String>();
		MongoDatabase mongoDatabase = client.getDatabase(databaseName);
		MongoCollection<Document> document = mongoDatabase.getCollection(col);
		return document.countDocuments();

	}

	public static List<LinkedHashMap<String, String>> getMongoColData(MongoDbConnection con, String databaseName,
			String col, int scanCount) {
		MongoClient client = con.getMongoClient();
		List<LinkedHashMap<String, String>> list = new ArrayList<LinkedHashMap<String, String>>();
		MongoDatabase mongoDatabase = client.getDatabase(databaseName);
		MongoCollection<Document> collection = mongoDatabase.getCollection(col);
		FindIterable<Document> findIterable = collection.find().limit(scanCount);
		if (findIterable != null) {
			for (Document document : findIterable) {
				LinkedHashMap<String, String> map = new LinkedHashMap<String, String>();
				recursionDocument(document, map, "");
				list.add(map);
			}

		}
		return list;
	}

	public static LinkedHashMap<String, String> getMongoColFileds(MongoDbConnection con, String databaseName,
			String col) {
		MongoClient client = con.getMongoClient();
		// List<LinkedHashMap<String,String>> list =new
		// ArrayList<LinkedHashMap<String,String>>();
		LinkedHashMap<String, String> map = new LinkedHashMap<String, String>();
		MongoDatabase mongoDatabase = client.getDatabase(databaseName);
		MongoCollection<Document> document = mongoDatabase.getCollection(col);
		Document doc = document.find().first();
		if (doc != null) {
			for (String filed : doc.keySet()) {
				map.put(filed, "String");
			}
		}

		return map;

	}

	public static Long getMongoDbCount(MongoClient client, String databaseName, String col) {
		MongoDatabase mongoDatabase = client.getDatabase(databaseName);
		return mongoDatabase.getCollection(col).countDocuments();
	}

	public static List<String> getPagingTableSQL(MongoClient client, long splitNumber, long total) {
		List<String> list = new ArrayList<String>();

		if (total <= 0) {

		} else if (splitNumber >= total) {// 分页数量>=表的总量
			list.add(String.valueOf(0));
		} else {
			// 表需线程数
			long tableThreadNum = 0l;

			if ((total % splitNumber) == 0) {// 整除
				tableThreadNum = total / splitNumber;
			} else {// 有余+1
				tableThreadNum = (total / splitNumber) + 1;
			}
			for (int i = 0; i < tableThreadNum; i++) {
				list.add(String.valueOf((i * splitNumber)));
			}
		}
		return list;
	}

	public static MongoDbConnection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		MongoDbConnection conn = null;
		try {
			conn = (MongoDbConnection) cb.makeMongoDBConnection(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return conn;
	}

	public static MongoClient getMongoClient(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		MongoClient client = null;
		try {
			MongoDbConnection conn = (MongoDbConnection) cb.makeMongoDBConnection(sourceTargetId);
			client = conn.getMongoClient();
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return client;
	}

	public static LinkedHashMap<String, String> getMongoColFileds(MongoClient client, String databaseName, String col) {
		// MongoClient client = con.getMongoClient();
		// List<LinkedHashMap<String,String>> list =new
		// ArrayList<LinkedHashMap<String,String>>();
		LinkedHashMap<String, String> map = new LinkedHashMap<String, String>();
		MongoDatabase mongoDatabase = client.getDatabase(databaseName);
		MongoCollection<Document> collection = mongoDatabase.getCollection(col);
		Document document = collection.find().first();
		if (document != null) {
			recursionDocument(document, map, "");
		}
		for (String key : map.keySet()) {
			map.put(key, "String");
		}
		return map;

	}

	/**
	 * MongoDB 扫描递归
	 * 
	 * @param arrayList
	 * @param map
	 * @param parentKey
	 */
	private static void recursionDocumentArray(ArrayList<Document> arrayList, LinkedHashMap<String, String> map,
			String parentKey) {
		for (Document document : arrayList) {
			recursionDocument(document, map, parentKey);
		}

	}

	/**
	 * MongoDB 扫描递归
	 * 
	 * @param document
	 * @param map
	 * @param parentKey
	 */
	@SuppressWarnings("unchecked")
	private static void recursionDocument(Document document, LinkedHashMap<String, String> map, String parentKey) {
		parentKey += "".equals(parentKey) ? "" : ".";
		for (Map.Entry<String, Object> entry : document.entrySet()) {
			if (entry.getValue() instanceof ArrayList) {
				recursionDocumentArray((ArrayList<Document>) entry.getValue(), map, parentKey + entry.getKey());
			} else if (entry.getValue() instanceof Document) {
				recursionDocument((Document) entry.getValue(), map, parentKey + entry.getKey());
			} else {
				map.put(parentKey + entry.getKey(), String.valueOf(entry.getValue()));
			}
		}

	}

	/**
	 * MongoDB 脱敏递归
	 * 
	 * @param arrayList
	 * @param colNames
	 * @param clReader
	 * @param parentKey
	 * @throws Exception
	 */
	private static void recursionDocumentArray(ArrayList<Document> arrayList, List colNames,
			JavaClassReaderInterface[] clReader, String parentKey) throws Exception {
		for (Document document : arrayList) {
			recursionDocument(document, colNames, clReader, parentKey);
		}

	}

	/**
	 * MongoDB 脱敏递归
	 * 
	 * @param document
	 * @param colNames
	 * @param clReader
	 * @param parentKey
	 * @throws Exception
	 */
	@SuppressWarnings("unchecked")
	public static void recursionDocument(Document document, List colNames, JavaClassReaderInterface[] clReader,
			String parentKey) throws Exception {
		parentKey += "".equals(parentKey) ? "" : ".";
		for (Map.Entry<String, Object> entry : document.entrySet()) {
			if (entry.getValue() instanceof ArrayList) {
				recursionDocumentArray((ArrayList<Document>) entry.getValue(), colNames, clReader,
						parentKey + entry.getKey());
			} else if (entry.getValue() instanceof Document) {
				recursionDocument((Document) entry.getValue(), colNames, clReader, parentKey + entry.getKey());
			} else {
				int index = colNames.indexOf(parentKey + entry.getKey());
				document.append(entry.getKey(),
						index == -1 ? entry.getValue() : clReader[index].encrypt(String.valueOf(entry.getValue())));

			}
		}
	} 
/**
 *  获取Mongo 列样本数据
 * @param client
 * @param owner
 * @param tableName
 * @param colName
 * @param limit
 * @return
 */
	public static List<Map> getDataByTaskIdOwnerTabNameCol(MongoClient client, String owner, String tableName,
			String colNames, int limit) {
		MongoDatabase mongoDatabase = client.getDatabase(owner);
		BasicDBObject projection = new BasicDBObject();
		projection.append("_id", 0);
		if(colNames!=null) {
			for(String colName:colNames.split(",") ) {
				projection.append(colName, 1);
			}
		}
		FindIterable<Document> docs = mongoDatabase.getCollection(tableName).find().projection(projection).limit(limit);
		
		List<Map> dataList=new ArrayList<Map>();
	
		for (Document document : docs) {
			LinkedHashMap colMap = new LinkedHashMap<String, String>();
			for (Map.Entry<String, Object> entry : document.entrySet()) {
				//colMap.put(entry.getKey(), entry.getValue()==null?null:entry.getValue().toString());
				recursionDocument( document,  colMap, "");
			}
			if(colMap.size()>0) 
			dataList.add(colMap);
		}
		return dataList;
	}

	
}