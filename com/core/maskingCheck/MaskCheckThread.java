package com.core.maskingCheck;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import javax.servlet.ServletContext;

import org.apache.log4j.Logger;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import beans.JavaClassReaderInterface;
import beans.PathFounder;

import com.core.utils.ConnectionBroker;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.hive.utils.HiveHelper;
import com.hive_xh.utils.HiveXhHelper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SecurityRulesParameterMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.MaskCheck;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.SecurityRulesInf;

/**
 * 唯约校验 处理类
 */
public class MaskCheckThread {
	private static Logger logger = Logger.getLogger(MaskCheckThread.class);

	String sourceId;
	String schema;
	String tableName;
	String columnName;
	String algorithmId;
	String sourceType;

	Map<String, String> dataMap = new HashMap<String, String>();
	String[] titles = null;

	public MaskCheckThread(String sourceId, String schema, String tableName,
			String columnName, String algorithmId,String sourceType) {
		this.sourceId = sourceId;
		this.schema = schema;
		this.tableName = tableName;
		this.columnName = columnName;
		this.algorithmId = algorithmId;
		this.sourceType = sourceType;
	}

	public LinkedHashMap<Object, Object> mask() {

		MaskCheck maskCheck = new MaskCheck();
		maskCheck.setSourceId(sourceId);
		maskCheck.setSchema(schema);
		maskCheck.setTableName(tableName);
		maskCheck.setColumnName(columnName);
		maskCheck.setAlgorithmId(algorithmId);
		maskCheck.setSourceType(sourceType);
		
		LinkedHashMap<Object, Object> repetitionMap = null;
		if (maskCheck != null) {
			logger.info("加载算法接口开始");
			// 1加载算法接口 生成算法接口文件（.class)
			WebApplicationContext webApplicationContext = ContextLoader
					.getCurrentWebApplicationContext();
			ServletContext servletContext = webApplicationContext
					.getServletContext();
			String realPath = servletContext.getRealPath("/")
					.replace("\\", "/");
			String interfaceUrl = realPath + "/WEB-INF/classes/beans/";
			// 指定在宿主机中生成算法的路径
			String interfaceHostUrl = ParamUtil.getParamValue("LOG_FILE_PATH");
			File temp = new File(interfaceHostUrl);
			temp.mkdirs();
			String sourcePath = new StringBuilder().append(interfaceUrl)
					.append("JavaClassReaderInterface.class").toString();
			String targetPath = new StringBuilder().append(interfaceHostUrl)
					.append("JavaClassReaderInterface.class").toString();
			// 生成JavaClassReaderInterface.class文件
			copyFile(sourcePath, targetPath);

			sourcePath = new StringBuilder().append(interfaceUrl).append(
					"JavaClassReaderArrayInterface.class").toString();
			targetPath = new StringBuilder().append(interfaceHostUrl).append(
					"JavaClassReaderArrayInterface.class").toString();
			// 生成JavaClassReaderArrayInterface.class文件
			copyFile(sourcePath, targetPath);
			try {
				PathFounder.addFile(ParamUtil.getParamValue("LOG_FILE_PATH"));
			} catch (IOException e1) {
				e1.printStackTrace();
			}
			logger.info("加载算法接口成功");
			logger.info("加载算法开始");

			JavaClassReaderInterface[] clReader = new JavaClassReaderInterface[1];
			// 密钥脱敏偏移量
			ParametersMapper parametersMapper = (ParametersMapper) SpringUtil
					.getBean("parametersMapper");
			Parameters parameters = parametersMapper
					.selectParameterByCode("secretkey");
			// (算法参数)
			SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil
					.getBean("securityRulesParameterMapper");// 表任务分页表mapper

			String algorithmName = null;
			for (int i = 0; i < clReader.length; i++) {
				// 2 根据用户配置的算法 id 在指定的路径下生成算法文件(.class)
				algorithmName = getAlgorithmEntityAndCreateFileByAlgorithmId(algorithmId);
				List<SecurityRulesParameter> securityRulesParameterList = securityRulesParameterMapper
						.getParameterBySRId(algorithmId);
				if (null != algorithmName
						&& !"".equalsIgnoreCase(algorithmName)) {
					algorithmName = algorithmName.substring(0, algorithmName
							.lastIndexOf("."));

					Helper h = new Helper();
					clReader[i] = h.getObject(algorithmName);

					Map<String, String> objectMap = new HashMap<String, String>();

					objectMap.put("SECRETKEY16", parameters.getAttribute1());

					if (null != securityRulesParameterList
							&& securityRulesParameterList.size() >= 1) {
						for (int c = 0; c < securityRulesParameterList.size(); c++) {
							SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList
									.get(c);
							String type = SecurityRulesParameter.getType();// 1下拉；2文本

							if ("2".equals(type) || "1".equals(type)) {
								objectMap.put(SecurityRulesParameter
										.getParameterName(),
										SecurityRulesParameter
												.getParameterValue());
							}

						}
					}

					clReader[i].setParam(objectMap);
					logger.info("加载" + algorithmName + "算法成功");
				} else {
					logger.info("加载" + algorithmName + "算法失败");
				}
			}
			if(("FILE").equals(sourceType)) {
				repetitionMap = execute2(maskCheck, clReader);
			}else {
				repetitionMap = execute(maskCheck, clReader);
			}
		}
		return repetitionMap;
	}

	/**
	 * 数据库
	 * 
	 * @param maskCheck
	 * @param columnNameOrValueStr
	 * @param clReader
	 */
	public LinkedHashMap<Object, Object> execute(MaskCheck maskCheck,
			JavaClassReaderInterface[] clReader) {

		logger.info("脱敏开始执行");

		// 根据maskCheck查库类型
		String sourceId = maskCheck.getSourceId();
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper
				.selectByPrimaryKey(sourceId);
		String databaseName = sourceTargetDef.getDataBase();
		String columnName = maskCheck.getColumnName();

		// 建立连接
		ConnectionBroker cb = new ConnectionBroker();
		java.sql.Connection conn = null;
		java.sql.Statement stat = null;
		java.sql.ResultSet result = null;
		java.sql.ResultSetMetaData resultMetaData = null;
		HashMap<Object, Object> map = new HashMap<Object, Object>();
		LinkedHashMap<Object, Object> repetitionMap = new LinkedHashMap<Object, Object>();
		
		if ("ORACLE".equals(databaseName)) {
			schema =  "\""+schema+"\"";
			tableName =  "\""+tableName+"\"";
			columnName = "\""+columnName+"\"";
		}
		try {
			conn = cb.makeConnection(maskCheck.getSourceId(), "");
			stat = conn.createStatement();
			// 拼装查询sql
			// String querySql = "select " + columnName + " from " + schema +
			// "."+ tableName + " group by " + columnName;
			String querySql = "select " + columnName + " from " + schema + "."
					+ tableName;
			// Hive比较特殊，生产环境中会是用严格模式，在这种情况下查询必须加上分区条件 hive 不支持
			// result.getMetaData();
			if ("HIVE".equals(databaseName)) {
				if (HiveHelper.isPartition(conn, schema, tableName)) {
					List<String> partitionFields = HiveHelper
							.getPartitionFields(conn, schema, tableName);
					StringBuilder sb = new StringBuilder();
					sb.append(" where ");
					for (String partitionField : partitionFields) {
						sb.append(partitionField).append("  is not null and ");
					}
					querySql = "select " + columnName + " from " + schema + "."
							+ tableName
							+ sb.substring(0, sb.lastIndexOf("and"))
							+ " group by " + columnName;

				}
				logger.info("执行SQL:" + querySql);
				result = stat.executeQuery(querySql);
				while (result != null && result.next()) {
					String originalValue = result.getString(1);
					String maskingValue = clReader[0].encrypt(originalValue);
					Object value = map.get(maskingValue);
					if (value != null) {
						if(value==originalValue||value.equals(originalValue)) {
							continue;
						}
						if(repetitionMap.get(value)==null) {
							repetitionMap.put(value, maskingValue);
						}
						if(repetitionMap.get(originalValue)==null) {
							repetitionMap.put(originalValue, maskingValue);
						}
					} else {
						map.put(maskingValue, originalValue);
					}
				}

			} else if ("HIVE_XH".equals(databaseName)) {
				if (HiveXhHelper.isPartition(conn, schema, tableName)) {
					List<String> partitionFields = HiveXhHelper
							.getPartitionFields(conn, schema, tableName);
					StringBuilder sb = new StringBuilder();
					sb.append(" where ");
					for (String partitionField : partitionFields) {
						sb.append(partitionField).append("  is not null and ");
					}
					querySql = "select " + columnName + " from " + schema + "."
							+ tableName
							+ sb.substring(0, sb.lastIndexOf("and"))
							+ " group by " + columnName;

				}
				logger.info("执行SQL:" + querySql);
				result = stat.executeQuery(querySql);
				while (result != null && result.next()) {
					String originalValue = result.getString(1);
					String maskingValue = clReader[0].encrypt(originalValue);
					Object value = map.get(maskingValue);
					if (value != null) {
						if(value==originalValue||value.equals(originalValue)) {
							continue;
						}
						if(repetitionMap.get(value)==null) {
							repetitionMap.put(value, maskingValue);
						}
						if(repetitionMap.get(originalValue)==null) {
							repetitionMap.put(originalValue, maskingValue);
						}
					} else {
						map.put(maskingValue, originalValue);
					}
				}

			} else {
				// 其他关系行数据库
				logger.info("执行SQL:" + querySql);
				result = stat.executeQuery(querySql);
				resultMetaData = result.getMetaData();
				int serialNumber = resultMetaData.getColumnCount();
				int columnType = 0;
				String columnTypeName = "";

				while (result != null && result.next()) {
					Object maskingValue = null;
					Object originalValue = null;

					for (int i = 0; i < serialNumber; i++) {
						columnType = resultMetaData.getColumnType(i + 1);
						columnName = resultMetaData.getColumnName(i + 1);
						columnTypeName = resultMetaData
								.getColumnTypeName(i + 1);
						if (columnType == 12 || columnType == 1
								|| columnType == -15 || columnType == -16
								|| columnType == -1) {
							String value = result.getString(i + 1);
							maskingValue = clReader[i].encrypt(value);
							originalValue = value;
						} else if ((columnType == 2) || (columnType == 3)
								|| (columnType == 4) || (columnType == 5)
								|| (columnType == -5) || (columnType == -6)
								|| (columnType == 7) || (columnType == 6)
								|| (columnType == -7) || (columnType == 8)
								|| (columnType == 100) || (columnType == 101)) {
							BigDecimal value = result.getBigDecimal(i + 1);
							BigDecimal maskedValue = null;
							if (value != null) {
								long maskedValued = clReader[i].encrypt(value
										.longValue());
								maskedValue = BigDecimal.valueOf(maskedValued);
								maskingValue = maskedValue;
								originalValue = value;
							}

						} else if (columnType == 93) {
							Timestamp ob = result.getTimestamp(i + 1);
							if (ob != null) {
								maskingValue = result.getDate(i + 1).getTime();
								originalValue = ob;
							}

						} else if (columnType == 91) {
							java.sql.Date dateValue = result.getDate(i + 1);
							if (!result.wasNull()) {
								maskingValue = clReader[i].encrypt(dateValue);
								originalValue = dateValue;
							}
						} else if (columnType == -101) {
							Timestamp ob = result.getTimestamp(i + 1, Calendar
									.getInstance(TimeZone.getTimeZone("GMT")));
							if (ob != null) {
								Timestamp _ts_value = new Timestamp(clReader[i]
										.encrypt((Date) result.getDate(i + 1))
										.getTime());
								maskingValue = _ts_value;
								originalValue = ob;
							}
						} else if (columnType == -102) {
							Object ob = result
									.getTimestamp(i + 1, Calendar
											.getInstance(TimeZone.getDefault()));
							if (ob != null) {
								Timestamp _ts_value = new Timestamp(clReader[i]
										.encrypt((Date) result.getDate(i + 1))
										.getTime());
								maskingValue = _ts_value;
								originalValue = ob;
							}
						} else {
							logger.info(columnTypeName + " 类型不支持脱敏预览");
							continue;
						}
					}
				
					Object value = map.get(maskingValue);
					
					if (value != null) {
						//logger.info(originalValue.toString().length()+"--"+maskingValue.toString().length());
						//logger.info(originalValue+"---"+maskingValue);
						if(value==originalValue||value.equals(originalValue)) {
							continue;
						}
						if(repetitionMap.get(value)==null) {
							repetitionMap.put(value, maskingValue);
						}
						if(repetitionMap.get(originalValue)==null) {
							repetitionMap.put(originalValue, maskingValue);
						}
					} else {
						map.put(maskingValue, originalValue);
					}
				}
			}

		} catch (Exception e) {
			logger.info("与源库连接失败");
			e.printStackTrace();
		} finally {
			if (null != result) {
				try {
					result.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (null != stat) {
				try {
					stat.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (null != conn) {
				try {
					conn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}

		logger.info("脱敏执行结束");

		return repetitionMap;
	}

	/**
	 * 文件
	 * 
	 * @param maskCheck
	 * @param columnNameOrValueStr
	 * @param clReader
	 */
	public LinkedHashMap<Object, Object> execute2(MaskCheck maskCheck,
			JavaClassReaderInterface[] clReader) {

		logger.info("脱敏开始执行");

		// 根据maskCheck查库类型
		String sourceId = maskCheck.getSourceId();
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper
				.selectByPrimaryKey(sourceId);
	    String fileHeader = sourceTargetDef.getFileHeader();
		String fileCharacter = sourceTargetDef.getFileCharset(); // 字符集
		String splitTag = sourceTargetDef.getFileSeparator(); // 分隔符
		String fileName = maskCheck.getTableName();  // 文件的完整路径
		String columnName = maskCheck.getColumnName(); // 文件的列名

		HashMap<String, String> map = new HashMap<String, String>();
		LinkedHashMap<Object, Object> repetitionMap = new LinkedHashMap<Object, Object>();

		int columnNum = 1;

		InputStreamReader is = null;
		FileInputStream fi = null;
		LineNumberReader bufReader = null;
		try {
			Map<String, String> colMap = FileUtils.getFristMapByFile(fileName,
					fileCharacter, splitTag);
			for (Map.Entry<String, String> entry : colMap.entrySet()) {
				String value = entry.getValue();
				if (columnName.equals(value)) {
					String columnId = entry.getKey();
					columnNum = Integer.parseInt(columnId.substring(4));
					break;
				}
			}
			fi = new FileInputStream(fileName);
			is = new InputStreamReader(fi, fileCharacter);
			bufReader = new LineNumberReader(is);

			String sb = bufReader.readLine();
			int sbLength = 0;

			String[] str = null;
			
			boolean skipFirst = false;
		    if(fileHeader.equals("N")){// N:无头文件有列名
				skipFirst = true;
		    }
					 		
			
			while (sb != null) {
				++sbLength;
				if(sbLength==1&&skipFirst==true){
					sb = bufReader.readLine();
					continue;
				}
				str = sb.split(splitTag);
				String strr = null;
				if (null != str && str.length >= columnNum) {
					strr = str[columnNum-1];
					if (strr == null || "".equals(strr)
							|| "".equals(strr.trim())) {
						logger.error("异常信息："+fileName+"：文件第: " + sbLength + " 行,第："
								+ columnNum + " 列信息中有null或空格");
						return repetitionMap;
					}
					String maskingValue = clReader[0].encrypt(strr);
					String value = map.get(maskingValue);
					
					if (value != null) {
						if(value==strr||value.equals(strr)) {
							continue;
						}
						if(repetitionMap.get(value)==null) {
							repetitionMap.put(value, maskingValue);
						}
						if(repetitionMap.get(strr)==null) {
							repetitionMap.put(strr, maskingValue);
						}
					} else {
						map.put(maskingValue, strr);
					}
					
				} else {
					logger.error("异常信息：：文件第: " + sbLength + " 行,第：" + columnNum
							+ " 列信息为空!");
					return repetitionMap;
				}
				sb = bufReader.readLine();
			}

		} catch (Exception e) {
			// TODO Auto-generated catch block
			logger.error("异常信息：：" + e.getMessage());
			e.printStackTrace();
			// throw new Exception();
		} finally {
			try {
				fi.close();
				is.close();
				bufReader.close();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			fi = null;
			is = null;
			bufReader = null;
		}
		logger.info("脱敏执行结束");
		/**if(repetitionMap.size()==1) {
			repetitionMap=null;
		}
		**/
		return repetitionMap;
	}

	/**
	 * 根据参数（绝对路径名）创建算法接口文件（.class）
	 * 
	 * @param absolutePath
	 * @throws IOException
	 */
	public void copyFile(String sourceAbsolutePath, String targetAbsolutePath) {
		FileInputStream fis = null;
		FileOutputStream fos = null;
		File f = null;

		try {
			f = new File(sourceAbsolutePath);
			fis = new FileInputStream(f);
			byte[] b = new byte[fis.available()];
			fis.read(b);
			f = new File(targetAbsolutePath);
			if (f.exists()) {
				f.delete();
			}
			f.createNewFile();
			fos = new FileOutputStream(f);
			fos.write(b, 0, b.length);
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			if (fis != null) {
				try {
					fis.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			if (fos != null) {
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
	 * 
	 * @param algorithmId
	 */
	public String getAlgorithmEntityAndCreateFileByAlgorithmId(
			String algorithmId) {
		SecurityRulesMapper securityRulesMapper = (SecurityRulesMapper) SpringUtil
				.getBean("securityRulesMapper");
		SecurityRulesInf securityRules = securityRulesMapper
				.getSecurityRuleEntity(algorithmId);
		// host path 宿主机路径
		String algorithmHostPath = ParamUtil.getParamValue("LOG_FILE_PATH");
		// algorithm name 算法名称
		algorithmHostPath += securityRules.getSecurityRuleActualName();
		// create file 创建文件
		File file = new File(algorithmHostPath);
		FileOutputStream fos = null;
		if (file.exists()) {
			file.delete();
		}
		try {
			file.createNewFile();
			// 写算法到文件
			fos = new FileOutputStream(file);
			byte[] b = securityRules.getJavaClass();
			fos.write(b, 0, b.length);
			fos.flush();
		} catch (IOException e) {

			e.printStackTrace();
		} finally {
			if (fos != null) {
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
		return securityRules.getSecurityRuleActualName();
	}
	

}
