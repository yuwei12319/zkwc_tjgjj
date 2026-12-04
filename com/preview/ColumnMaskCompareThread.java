package com.preview;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import javax.servlet.ServletContext;

import org.apache.hadoop.hbase.Cell;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Result;
import org.apache.hadoop.hbase.client.ResultScanner;
import org.apache.hadoop.hbase.client.Scan;
import org.apache.hadoop.hbase.client.Table;
import org.apache.hadoop.hbase.filter.Filter;
import org.apache.hadoop.hbase.filter.FilterList;
import org.apache.hadoop.hbase.filter.PageFilter;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.log4j.Logger;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import beans.JavaClassReaderInterface;
import beans.PathFounder;

import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.hbase.utils.HbaseConnection;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SecurityRulesParameterMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.SecurityRulesInf;

public class ColumnMaskCompareThread {
	private static Logger logger = Logger.getLogger(ColumnMaskCompareThread.class);
	private String tableId;
	private String columnId;
	private List<Object> dataList = new LinkedList<Object>();
	
	public ColumnMaskCompareThread(String tableId,String columnId){
		this.tableId = tableId;
		this.columnId = columnId;
	}
	
	public void mask() {
		logger.info("获取基本信息");
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		//获取表任务
		TableTask tableTask = tm.selectByPrimaryKey(this.tableId);
		//获取列信息
		TableColumnsTaskMapper ttm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		TableColumnsTask columnsTask = ttm.selectByPrimaryKey(this.columnId);
		//获取源的信息
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceDef = stdm.selectByPrimaryKey(tableTask.getSourceId());
		
		
		
		logger.info("加载算法接口开始");
		// 1加载算法接口 生成算法接口文件（.class)
		WebApplicationContext webApplicationContext = ContextLoader.getCurrentWebApplicationContext();
		ServletContext servletContext = webApplicationContext.getServletContext();
		String realPath = servletContext.getRealPath("/").replace("\\", "/");
		// hdm系统中算法接口的路径
		String interfaceUrl = realPath + "/WEB-INF/classes/beans/";
		logger.info("算法接口路径为>>>>>>>>"+interfaceUrl);
		// 指定在宿主机中生成算法的路径
		String interfaceHostUrl = ParamUtil.getParamValue("LOG_FILE_PATH")+ "beans/";
		File temp = new File(interfaceHostUrl);
		temp.mkdirs();
		// 生成JavaClassReaderInterface.class文件
		String sourcePath = new StringBuilder().append(interfaceUrl).append("JavaClassReaderInterface.class").toString();
		String targetPath = new StringBuilder().append(interfaceHostUrl).append("JavaClassReaderInterface.class").toString();
		copyFile(sourcePath,targetPath);
		
		// 生成JavaClassReaderArrayInterface.class文件
		sourcePath = new StringBuilder().append(interfaceUrl).append("JavaClassReaderArrayInterface.class").toString();
		targetPath = new StringBuilder().append(interfaceHostUrl).append("JavaClassReaderArrayInterface.class").toString();
		copyFile(sourcePath,targetPath);
		
		try {
			PathFounder.addFile(ParamUtil.getParamValue("LOG_FILE_PATH"));
		} catch (IOException e1) {
			e1.printStackTrace();
		}
		logger.info("加载算法接口成功");
		logger.info("加载算法开始");
		String columnName = columnsTask.getColumnName();
		String securityRuleId = columnsTask.getSecurityRuleId();
		
		JavaClassReaderInterface[] clReader = new JavaClassReaderInterface[1];
		// 密钥脱敏偏移量
		ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");
		Parameters parameters = parametersMapper.selectParameterByCode("secretkey");
		// (算法参数)
		SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");// 表任务分页表mapper

		if (null !=securityRuleId) {
			String algorithmName = null;
				// 2 根据用户配置的算法 id 在指定的路径下生成算法文件(.class)
				algorithmName = getAlgorithmEntityAndCreateFileByAlgorithmId(securityRuleId);
				List<SecurityRulesParameter> securityRulesParameterList = securityRulesParameterMapper
						.getParameterBySRId(securityRuleId);
				if (null != algorithmName
						&& !"".equalsIgnoreCase(algorithmName)) {
					algorithmName = algorithmName.substring(0, algorithmName.lastIndexOf("."));
					Helper h = new Helper();
					clReader[0] = h.getObject(algorithmName);
					Map<String, String> objectMap = new HashMap<String, String>();
					objectMap.put("SECRETKEY16", parameters.getAttribute1());

					if (null != securityRulesParameterList
							&& securityRulesParameterList.size() >= 1) {
						for (int c = 0; c < securityRulesParameterList.size(); c++) {
							SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
							String type = SecurityRulesParameter.getType();// 1下拉；2文本
							if ("2".equals(type) || "1".equals(type)) {
								objectMap.put(SecurityRulesParameter.getParameterName(),
										SecurityRulesParameter.getParameterValue());
							}
						}
					}

					clReader[0].setParam(objectMap);
					logger.info("加载" + algorithmName + "算法成功");
				} else {
					logger.error("加载" + algorithmName + "算法失败");
				}
				//脱敏
				execute(sourceDef,tableTask,columnName, clReader);
		} else {
			logger.error("该列不是敏感列!");
		}

	}
		
	/**
	 * 数据库
	 * @param maskPreview
	 * @param columnNameOrValueStr
	 * @param clReader
	 */
	public void execute(SourceTargetDef sourceDef,TableTask tableTask,String columnName,JavaClassReaderInterface[] clReader){
		logger.info("校验开始");
		//根据maskPreview查库类型

		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		
		SourceTargetDef targetDef = stdm.selectByPrimaryKey(tableTask.getTargetId());
		
		String executeCondition = tableTask.getExecuteCondition();
		
		
		
		String databaseName = sourceDef.getDataBase();
		String databasecharacter=sourceDef.getFileCharset();
		String querySql = (new Helper()).getSqlByActivityKey(databaseName, "GET_COLNAME_BY_PAGING_MORE");
		String tableOwner ="\""+ tableTask.getTableOwner()+"\"";
		String tableName = "\""+tableTask.getTableName()+"\"";
		
		String query_count = ParamUtil.getParamValue("PREVIEW_QUERY_COUNT");//扫描数据量
		
		query_count = (null==query_count || "".equals(query_count.trim()))?"100":query_count;
		if("MYSQL".equals(databaseName)){//如果是MYSQL，则将分隔符替换成"`"
			tableOwner = tableOwner.replaceAll("\"", "`");
			tableName = tableName.replaceAll("\"", "`");
		}else if("INFORMIX".equals(databaseName)){
			tableOwner = tableOwner.replaceAll("\"", "");
			tableName = tableName.replaceAll("\"", "");
		}else if("HBASE".equals(databaseName)){
			getColumnMaskCompare( sourceDef, clReader, tableTask, columnName,Long.valueOf(String.valueOf(query_count)));
		return ;
		}else if("HIVE".equals(databaseName)){
			tableOwner = tableOwner.replaceAll("\"", "");
			tableName = tableName.replaceAll("\"", "");
			TableColumnsTaskMapper columnMapper = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
			List<TableColumnsTask>	columnList=columnMapper.getTableColumnsTaskListByTableId(tableTask.getTableId());
			StringBuffer sb=new StringBuffer();
			if(columnList!=null) {
				
				for(TableColumnsTask column : columnList) {
					if("partition_key".equals(column.getDescription())) {
						sb.append(" and  ");
						sb.append(column.getColumnName()).append(" is not null ");
					}
				}
			}
			querySql= querySql.replace("$partitionName", sb.toString());
	
		
		}else if("ORACLE".equals(databaseName)){
			executeCondition = (null == executeCondition || "".equals(executeCondition.trim()))?"":executeCondition+" and ";
		//	'SELECT "$columnName" FROM (SELECT t.*,rownum rn FROM $tableOwner.$tableName t
		//	 WHERE 1 = 1 AND "$columnName" IS NOT NULL) b WHERE b.rn >= $startCount AND b.rn <= $endCount'
			querySql= "SELECT \"$columnName\" FROM $tableOwner.$tableName where "+executeCondition+" rownum<=$endCount";
		}else if("SYBASE".equals(databaseName)){
			querySql = "SELECT top $endCount $columnName FROM $tableOwner.$tableName where $columnName IS NOT NULL";
		}else if("CIRRODATA".equals(databaseName)){//如果是MYSQL，则将分隔符替换成"`"
			querySql = "select $columnName from $tableOwner.$tableName where 1 = 1 AND $columnName IS NOT NULL limit $endCount";
			
			tableOwner = tableOwner.replaceAll("\"", "");
			tableName = tableName.replaceAll("\"", "");
		} else if(
				(null == databaseName || "".equals(databaseName))
				&& "FILE".equalsIgnoreCase(sourceDef.getMediaType())
				
		){//文件
			
			Helper helper=new Helper();
			List<Map> list = null;
			
			if("FILE".equalsIgnoreCase(sourceDef.getMediaType())&&"J".equals(sourceDef.getFileHeader())){
				//JSON文件
				//N无头文件有列名
				try {
					 list = helper.getJSONFileData(tableName.replace("\"",""), columnName, sourceDef.getFileHeader().equals("N")?Integer.parseInt(query_count)+1:Integer.parseInt(query_count), sourceDef);
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}else if("FILE".equalsIgnoreCase(sourceDef.getMediaType())){//文件
				//N无头文件有列名
				try {
					 list = helper.getFileData(tableName.replace("\"",""), columnName, sourceDef.getFileHeader().equals("N")?Integer.parseInt(query_count)+1:Integer.parseInt(query_count), sourceDef);
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
			
			if(null!=list && list.size()>=1){
				
				Map<String, Object> map = new LinkedHashMap<String, Object>();
				
				for(Map map1 :list){
					String value = (String)map1.get(columnName);
					
					map.put("masking", value);
					try {
						map.put("masked", clReader[0].encrypt(value));
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					
					dataList.add(map);
				}
			}
			
			return;
		}
		
		querySql= querySql.replace("$columnName", columnName).replace("$tableOwner",tableOwner)
			.replace("$tableName", tableName).replace("$startCount",	"0").replace("$endCount", query_count);

		logger.info("querySql==:"+querySql);
		//SELECT "CHINESE_NAME" FROM "TEST"."TEST_TAB9" where rownum<=1000
		//建立连接
		ConnectionBroker cb = new ConnectionBroker();
		java.sql.Connection conn = null;
		java.sql.Statement stat = null;
		java.sql.ResultSet result = null;
		java.sql.ResultSetMetaData resultMetaData = null;
		try {
			conn = cb.makeConnection(sourceDef.getSourceTargetId(), "");
			stat = conn.createStatement();
			logger.info("SQL执行开始！！"+querySql);
			result = stat.executeQuery(querySql);
			logger.info("SQL执行结束！！");
			resultMetaData = result.getMetaData();
			int serialNumber = resultMetaData.getColumnCount();
			int  columnType = 0;
			String columnTypeName = "";
			
			while(result!=null&&result.next()){
				
				Map<String, Object> map = new LinkedHashMap<String, Object>();
				for(int i=0;i<serialNumber;i++){
					columnType = resultMetaData.getColumnType(i+1);
					columnName = resultMetaData.getColumnName(i+1);
					columnTypeName = resultMetaData.getColumnTypeName(i+1);
					if(columnType==12||columnType==1||columnType==-15||columnType==-16||columnType==-1){
						String value = result.getString(i+1);
						if(value!=null&&!"".equals(value.trim())){
							if("WE8ISO8859P1".equals(databasecharacter)){
								value = new String(value.getBytes("ISO-8859-1"),"GBK");
								String valueafter = clReader[i].encrypt(value);
								//valueafter ;
								
								if(null!=targetDef && null!=targetDef.getDataBase() && "ORACLE".equals(targetDef.getDataBase())){
								
									valueafter = new String(valueafter.getBytes("ISO-8859-1"),"GBK");
									map.put("masked", valueafter);
								}else{
									map.put("masked", valueafter);
								}
								
								map.put("masking", value);
							
							}else{
								map.put("masking", value);
								map.put("masked", clReader[i].encrypt(value));
							}
						}else{
							map.put("masking", "--");
							map.put("masked", "--");
						}
					}else if((columnType == 2) || (columnType == 3)|| (columnType == 4) || (columnType == 5)|| (columnType == -5) || (columnType == -6)|| (columnType == 7) || (columnType == 6)|| (columnType == -7) || (columnType == 8)|| (columnType == 100) || (columnType == 101)){
						BigDecimal value = result.getBigDecimal(i+1);
						BigDecimal maskedValue = null;
						if(value!=null){
							String maskedValued = clReader[i].encrypt(value.toString());
							maskedValue = new BigDecimal(maskedValued);
							map.put("masking", value);
							map.put("masked", maskedValue);
						}else{
							map.put("masking", "--");
							map.put("masked", "--");
						}
						
						
					}else if (columnType == 93){
						Timestamp ob = result.getTimestamp(i+1);
						if (ob == null) {
							map.put("masking", "--");
							map.put("masked", "--");
						}else{
							map.put("masking", ob);
							map.put("masked", new java.util.Date(clReader[i].encrypt((Date)result.getDate(i+1)).getTime()));
							
						}
					
					}else if(columnType == 91){
						Date dateValue = result.getDate(i+1);
						if (result.wasNull()) {
							map.put("masking", "--");
							map.put("masked", "--");
						} else {
							map.put("masking",new java.util.Date(dateValue.getTime()));
							map.put("masked",new java.util.Date(clReader[i].encrypt(dateValue).getTime()));	
							
						}
					}else if(columnType == -101){
						Timestamp ob = result.getTimestamp(i+1,Calendar.getInstance(TimeZone.getTimeZone("GMT")));
						if (ob == null) {
							map.put("masking", "--");
							map.put("masked", "--");
						}else{
							Timestamp _ts_value = new Timestamp(clReader[i].encrypt((Date)result.getDate(i+1)).getTime());
							map.put("masking", ob);
							map.put("masked",_ts_value);	
						}
					}else if(columnType == -102){
						Object ob = result.getTimestamp(i+1,Calendar.getInstance(TimeZone.getDefault()));
						if (ob == null) {
							map.put("masking", "--");
							map.put("masked", "--");
						}else{
							Timestamp _ts_value = new Timestamp(clReader[i].encrypt((Date)result.getDate(i+1)).getTime());
							map.put("masking", ob);
							map.put("masked",_ts_value);	
						}
					}
					else{
						logger.info(columnTypeName +" 类型不支持脱敏预览");
						continue;
					}
				}

				dataList.add(map);
				
			}
			
		} catch (Exception e) {
			logger.info("与源库连接失败");
			e.printStackTrace();
		}finally{
			if(null!=result){
				try {
					result.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if(null!=stat){
				try {
					stat.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if(null!=conn){
				try {
					conn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			
			
		}
		
		logger.info("脱敏校验结束");
	}
	
	/**
	 * 根据参数（绝对路径名）创建算法接口文件（.class）
	 * @param absolutePath
	 * @throws IOException 
	 */
	public void copyFile(String sourceAbsolutePath,String targetAbsolutePath) {
		FileInputStream  fis =null;
		FileOutputStream fos = null;
		File f= null;
		
		try{
			f=new File(sourceAbsolutePath);
			fis = new FileInputStream(f);
			byte[] b = new byte[fis.available()];
			fis.read(b);
			f=new File(targetAbsolutePath);
			if(f.exists()){
				f.delete();
			}
			f.createNewFile();
			fos = new FileOutputStream(f);
			fos.write(b, 0, b.length);
		}catch(IOException e){
		//	e.printStackTrace();
		}finally{
			if(fis!=null){
				try {
					fis.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			if(fos!=null){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
	}
	/**
	 * 生成算法文件
	 * @param algorithmId
	 */
	public String  getAlgorithmEntityAndCreateFileByAlgorithmId(String algorithmId){
		SecurityRulesMapper securityRulesMapper = (SecurityRulesMapper) SpringUtil.getBean("securityRulesMapper");
		SecurityRulesInf securityRules = securityRulesMapper.getSecurityRuleEntity(algorithmId);
		//host path 宿主机路径
		String algorithmHostPath = ParamUtil.getParamValue("LOG_FILE_PATH");
		// algorithm name 算法名称
		algorithmHostPath += securityRules.getSecurityRuleActualName();
		//create  file  创建文件
		File file = new File (algorithmHostPath);
		FileOutputStream fos =null;
		if(file.exists()){
			file.delete();
		}
		try {
			file.createNewFile();
			//写算法到文件
			fos = new FileOutputStream(file);
			byte [] b = securityRules.getJavaClass();
			fos.write(b, 0, b.length);
			fos.flush();
		} catch (IOException e) {
			
			e.printStackTrace();
		}finally{
			if(fos!=null){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
		return securityRules.getSecurityRuleActualName();
		
		
	}
	
	public List<?> getList(){
		return this.dataList;
	}
	
	private void getColumnMaskCompare(SourceTargetDef sourceDef,JavaClassReaderInterface[] clReader,TableTask tableTask,String columnName,Long pageSize) {
		ConnectionBroker cb = new ConnectionBroker();
		HbaseConnection	conn =null;
		try {
		conn = (HbaseConnection)cb.makeConnection(sourceDef.getSourceTargetId(), "");
		  Table table = conn.getHbaseConnection().getTable(TableName.valueOf(tableTask.getTableOwner()+":"+tableTask.getTableName()));
        	Filter filter = new PageFilter(pageSize);
    		FilterList filterList = new FilterList();
    		filterList.addFilter(filter);
            Scan scan = new Scan();
			scan.setFilter(filterList);
			ResultScanner results = table.getScanner(scan);
			for (Result result : results) {
				Map<String, String> rowMap = new LinkedHashMap<String, String>();
				for (Cell cell : result.rawCells()) {
					String family = Bytes.toString(cell.getFamilyArray(), cell.getFamilyOffset(),cell.getFamilyLength());
					String colName = Bytes.toString(cell.getQualifierArray(), cell.getQualifierOffset(),
							cell.getQualifierLength());
					String value = Bytes.toString(cell.getValueArray(), cell.getValueOffset(), cell.getValueLength());
					if((family+":"+colName).equals(columnName)&&value!=null&&!"".equals(value.trim())){
						rowMap.put("masking", value);
						rowMap.put("masked", clReader[0].encrypt(value));
                    }
						
				}
				dataList.add(rowMap);
			}
		
		
		} catch (Exception e) {
			e.printStackTrace();
		}finally {
			if(conn!=null) {
				conn.close();	
			}
		}
	
	}
}
