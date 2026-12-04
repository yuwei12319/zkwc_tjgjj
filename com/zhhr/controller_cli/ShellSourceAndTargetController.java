package com.zhhr.controller_cli;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.beanutils.BeanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import plugin.util.Constant;
import plugin.util.Helper;

import com.core.utils.ContantsUtils;
import com.core.utils.StringEncrypter;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.DbLink;

/**
 * 使用Shell方式创建数据源和目标
 * 
 * @author wm 2017-12-15
 */
public class ShellSourceAndTargetController {

	private static Logger logger = Logger.getLogger(ShellSourceAndTargetController.class);

	private SourceTargetDefService hdSourceTargetDefService;

	/**
	 * map 转换为bean
	 * 
	 * @param map
	 * @param beanClass
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws InvocationTargetException
	 */
	private Object mapToObject(Map<String, String> map, Class<?> beanClass)
			throws InstantiationException, IllegalAccessException,
			InvocationTargetException {
		if (map == null) {
			return null;
		} else {
			Object obj = beanClass.newInstance();
			BeanUtils.populate(obj, map);
			return obj;
		}
	}

	/**
	 * 下划线格式字符串转换为驼峰格式字符串
	 * 
	 * @param param
	 * @return
	 */
	private String underlineToCamel(String param) {
		if (param == null || "".equals(param.trim())) {
			return "";
		}
		param = param.toLowerCase();
		StringBuilder sb = new StringBuilder(param);
		Matcher mc = Pattern.compile("_").matcher(param);
		int i = 0;
		while (mc.find()) {
			int position = mc.end() - (i++);
			sb.replace(position - 1, position + 1, sb.substring(position,
					position + 1).toUpperCase());
		}
		return sb.toString();
	}

	/**
	 * 读取taskInfo.properties 文件
	 * 
	 * @param arg
	 * @return
	 * @throws IOException
	 */
	private Map<String, String> readResults(String[] arg) throws IOException {
		Map<String, String> retMap = new HashMap<String, String>();
		if (arg != null && arg.length >= 1) {
			Properties localProperties = null;
			int j = 0;
			localProperties = new Properties();
			InputStream is = null;
			BufferedReader bf = null;
			for (String fileUrl : arg) {
				++j;
				try {
					if (j == 1) {
						is = new BufferedInputStream(new FileInputStream(
								fileUrl));
						// 解决读取properties文件中产生中文乱码的问题
						bf = new BufferedReader(new InputStreamReader(is,
								"UTF-8"));
						localProperties.load(bf);
					} else {
						logger.info(fileUrl + "<==>"+ localProperties.getProperty(fileUrl));
						retMap.put(underlineToCamel(fileUrl), localProperties
								.getProperty(fileUrl) == null ? null
								: localProperties.getProperty(fileUrl).trim());
					}
				} catch (IOException e) {
					throw new IOException("读取配置文件异常:" + e.getMessage());
				} finally {
					is.close();
					bf.close();
				}
			}

		}
		return retMap;
	}

	/**
	 * 检查任务模板是否合法
	 * 
	 * @param resultMap
	 * @param user
	 * @return
	 */
	private boolean checkModule(Map<String, String> resultMap, Users user) {
		// 介质类型：DB:数据库；FILE:文件
		String mediaType = resultMap.get("mediaType");
		if (StringUtils.isBlank(mediaType)
		// ||(!"DB".equals(mediaType.trim()))||(!"FILE".equals(mediaType.trim()))||(!"HDFS".equals(mediaType.trim()))
		) {
			logger.error(String.format("介质类型[%s]错误,值必须为DB,FILE,HDFS。 Info.properties MEDIA_TYPE的值错误",mediaType));
			return false;
		} else if ("DB".equals(mediaType.trim())) {
			return checkDBModule(resultMap, user);
		} else if ("FILE".equals(mediaType.trim())) {
			return checkFILEModule(resultMap, user);
		} else if ("HDFS".equals(mediaType.trim())) {
			return checkHDFSModule(resultMap, user);
		}
		return false;
	}
/***
 *  DB模板合法检验
 * @param resultMap
 * @param user
 * @return
 */
	private boolean checkDBModule(Map<String, String> resultMap, Users user) {

		// Ip地址
		String ipAddress = resultMap.get("ipAddress");
		if (StringUtils.isBlank(ipAddress)) {
			logger.error(String.format("IP地址[%s]错误,值不能为空。 Info.properties IP_ADDRESS的值错误",ipAddress));
			return false;
		} else {
			resultMap.put("ipAddress", ipAddress);
		}
		// 数据库实例名称
		String databaseName = resultMap.get("databaseName");
		if (StringUtils.isBlank(databaseName)) {
			logger.error(String.format("数据库实例名称[%s]错误,值不能为空。 Info.properties DATABASE_NAME的值错误",databaseName));
			return false;
		} else {
			resultMap.put("databaseName", databaseName);
		}
		// 数据库端口号
		String portNumber = resultMap.get("portNumber");
		if (StringUtils.isBlank(portNumber)) {
			logger.error(String.format("数据库端口号[%s]错误,值不能为空。 Info.properties PORT_NUMBER的值错误",portNumber));
			return false;
		} else {
			resultMap.put("portNumber", portNumber);
		}
		// 数据库用户
		String databaseUser = resultMap.get("databaseUser");
		if (StringUtils.isBlank(databaseUser)) {
			logger.error(String.format("数据库用户[%s]错误,值不能为空。 Info.properties DATABASE_USER的值错误",databaseUser));
			return false;
		} else {
			resultMap.put("databaseUser", databaseUser);
		}
		// 数据库用户密码
		String databasePassword = resultMap.get("databasePassword");
		if (StringUtils.isBlank(databasePassword)) {
			logger.error(String.format("数据库用户密码[%s]错误,值不能为空。 Info.properties DATABASE_PASSWORD的值错误",databasePassword));
			return false;
		} else {
			resultMap.put("databasePassword", databasePassword);
		}
		// 数据库类型
		String dataBase = resultMap.get("dataBase");
		if (StringUtils.isBlank(dataBase)) {
			logger.error(String.format("数据库类型[%s]错误,值必须为ORACLE,DB2,MYSQL,SERVERSQL,GBASE,GREENPLUM,AS400,INFORMIX,POSTGRESQL,HIVE Info.properties DATA_BASE的值错误",dataBase));
			return false;
		} else {
			resultMap.put("dataBase", dataBase);
		}
		return false;
	}
/***
 * FILE模板合法检验
 * @param resultMap
 * @param user
 * @return
 */
	private boolean checkFILEModule(Map<String, String> resultMap, Users user) {
		// 输入路径
		String filePath = resultMap.get("filePath");
		if (StringUtils.isBlank(filePath)) {
			logger.error(String.format("IP地址[%s]错误,值不能为空。 Info.properties FILE_PATH的值错误",filePath));
			return false;
		} else {
			resultMap.put("filePath", filePath);
		}
		// 分隔符
		String fileSeparator = resultMap.get("fileSeparator");
		if (StringUtils.isBlank(fileSeparator)) {
			logger.error(String.format("分隔符[%s]错误,值不能为空。 Info.properties FILE_SEPARATOR的值错误",fileSeparator));
			return false;
		} else {
			resultMap.put("fileSeparator", fileSeparator);
		}
		// 文件字符集
		String fileCharset = resultMap.get("fileCharset");
		if (StringUtils.isBlank(fileCharset)) {
			logger.error(String.format("数据库端口号[%s]错误,值不能为空。 Info.properties FILE_CHARSET的值错误",fileCharset));
			return false;
		} else {
			resultMap.put("fileCharset", fileCharset);
		}
		// 文件方式
		String fileHeader = resultMap.get("fileHeader");
		if (StringUtils.isBlank(fileHeader)) {
			logger.error(String.format("文件方式[%s]错误,值不能为空。 Info.properties FILE_HEADER的值错误",fileHeader));
			return false;
		} else {
			resultMap.put("fileHeader", fileHeader);
		}
		return false;
	}
	/***
	 * HDFS模板合法检验
	 * @param resultMap
	 * @param user
	 * @return
	 */
	private boolean checkHDFSModule(Map<String, String> resultMap, Users user) {

		// Ip地址
		String ipAddress = resultMap.get("ipAddress");
		if (StringUtils.isBlank(ipAddress)) {
			logger.error(String.format("IP地址[%s]错误,值不能为空。 Info.properties IP_ADDRESS的值错误",ipAddress));
			return false;
		} else {
			resultMap.put("ipAddress", ipAddress);
		}
		// 数据库端口号
		String portNumber = resultMap.get("portNumber");
		if (StringUtils.isBlank(portNumber)) {
			logger.error(String.format("数据库端口号[%s]错误,值不能为空。 Info.properties PORT_NUMBER的值错误",portNumber));
			return false;
		} else {
			resultMap.put("portNumber", portNumber);
		}

		// 输入路径
		String filePath = resultMap.get("filePath");
		if (StringUtils.isBlank(filePath)) {
			logger.error(String.format("IP地址[%s]错误,值不能为空。 Info.properties FILE_PATH的值错误",filePath));
			return false;
		} else {
			resultMap.put("filePath", filePath);
		}
		// 文件方式
		String fileHeader = resultMap.get("fileHeader");
		if (StringUtils.isBlank(fileHeader)) {
			logger.error(String.format("文件方式[%s]错误,值不能为空。 Info.properties FILE_HEADER的值错误",fileHeader));
			return false;
		} else {
			resultMap.put("fileHeader", fileHeader);
		}
		// 文件字符集
		String fileCharset = resultMap.get("fileCharset");
		if (StringUtils.isBlank(fileCharset)) {
			logger.error(String.format("数据库端口号[%s]错误,值不能为空。 Info.properties FILE_CHARSET的值错误",fileCharset));
			return false;
		} else {
			resultMap.put("fileCharset", fileCharset);
		}

		return false;
	}

/***
 *  根据参数获取源或目标的模板
 * @param businessType
 * @return
 */
	private String getProInfoPath(String businessType) {
		if ("SOURCE".equals(businessType)) {
			return "./properties/sourceInfo.properties";
		} else {
			return "./properties/targetInfo.properties";
		}
	}

	// 创建catalog 拷贝web端代码
	private void createCatalog(SourceTargetDef hdSourceTargetDef) {
		try {
			String codepage = "";
			// String db2_environment_path = "";
			if (hdSourceTargetDef.getDataBase().equalsIgnoreCase("DB2")) {
				ParametersMapper parameterMapper = (ParametersMapper) SpringUtil
						.getBean("parametersMapper");
				String isZXYH = parameterMapper.getValueByCode("isZXYH");
				if (isZXYH != null && !isZXYH.equalsIgnoreCase("")) {
					if (isZXYH.equalsIgnoreCase("Y")) {
						// 中信银行
						Constant.isZXYH = true;
						codepage = parameterMapper
								.getValueByCode("DB2_CODEPAGE");
						// db2_environment_path =
						// parameterMapper.getValueByCode("db2_client_name");
					} else {
						Constant.isZXYH = false;
					}
				}

			}

			if (hdSourceTargetDef.getDataBase().equalsIgnoreCase("DB2")) {
				String zxshellPath = Class.class.getClass().getResource("/")
						.getPath().split("WEB-INF")[0]
						+ "zxshell/";

				// String fileNameString =
				// super.request.getSession().getServletContext().getRealPath("/")+"zxshell/"+hdSourceTargetDef.getDatabaseName()+".sh";
				String fileNameString = zxshellPath
						+ hdSourceTargetDef.getDatabaseName() + ".sh";
				String strLineSp = "\n";
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				StringBuffer sb = new StringBuffer();
				sb.append(". ~/.bash_profile").append(strLineSp);
				// sb.append("source "+db2_environment_path).append(strLineSp);
				String dataBaseNameAlias = Helper
						.getAliasDataBaseName(hdSourceTargetDef
								.getDatabaseName());
				if ("TARGET".equalsIgnoreCase(hdSourceTargetDef
						.getBusinessType())) {

					sb.append("db2 uncatalog db " + dataBaseNameAlias
							+ strLineSp);
					sb.append("db2 uncatalog node " + dataBaseNameAlias
							+ strLineSp);
					sb.append("db2 catalog tcpip node " + dataBaseNameAlias
							+ " remote " + hdSourceTargetDef.getIpAddress()
							+ " server " + hdSourceTargetDef.getPortNumber()
							+ strLineSp);
					sb.append("db2 catalog db "
							+ hdSourceTargetDef.getDatabaseName() + " as "
							+ dataBaseNameAlias + " at node "
							+ dataBaseNameAlias + strLineSp);

				} else {

					sb.append("db2 uncatalog db "
							+ hdSourceTargetDef.getDatabaseName() + strLineSp);
					sb.append("db2 uncatalog node "
							+ hdSourceTargetDef.getDatabaseName() + strLineSp);
					sb.append("db2 catalog tcpip node "
							+ hdSourceTargetDef.getDatabaseName() + " remote "
							+ hdSourceTargetDef.getIpAddress() + " server "
							+ hdSourceTargetDef.getPortNumber() + strLineSp);
					sb.append("db2 catalog db "
							+ hdSourceTargetDef.getDatabaseName() + " as "
							+ hdSourceTargetDef.getDatabaseName() + " at node "
							+ hdSourceTargetDef.getDatabaseName() + strLineSp);
				}

				sb.append("db2 terminate" + strLineSp);
				sb.append("db2 set DB2CODEPAGE="
						+ codepage.substring(codepage.indexOf("=") + 1)
						+ strLineSp);
				sb.append("db2 terminate" + strLineSp);
				sb.append("db2 connect to "
						+ hdSourceTargetDef.getDatabaseName()
						+ " user "
						+ hdSourceTargetDef.getDatabaseUser()
						+ " using '"
						+ stringEncrypter.decrypt(hdSourceTargetDef
								.getDatabasePassword()) + "'");
				File file = new File(fileNameString);
				logger.info("---------文件路径--------" + fileNameString);
				if (file.exists()) {
					file.delete();
					file.createNewFile();
					logger.info("删除原有shell脚本并重建shell脚本");
				} else {
					file.createNewFile();
					logger.info("新建shell脚本");
				}
				OutputStream os = new FileOutputStream(file);
				logger.info("----------脚本命令-------------"
						+ sb.toString().replace(
								stringEncrypter.decrypt(hdSourceTargetDef
										.getDatabasePassword()), "******"));
				os.write(sb.toString().getBytes());
				os.flush();
				os.close();
			//	String[] cmd = { "/bin/sh", "-c", "sh " + fileNameString };
				// 执行Shell命令
			//	Process process = Runtime.getRuntime().exec(cmd);   漏洞修复不再执行240821
				Process process = null;
						BufferedReader input = new BufferedReader(
						new InputStreamReader(process.getInputStream()));
				String line = "";
				StringBuffer resultMessage = new StringBuffer();
				while ((line = input.readLine()) != null) {
					resultMessage.append(line);
				}
				logger.info("返回结果 : " + resultMessage.toString());
				input.close();
				String result = resultMessage.toString();
				if (!ContantsUtils.isDb2Client) {
					if (result
							.contains("The CATALOG DATABASE command completed successfully")) {
						logger.info("db2 catalog成功!>>>>>>>"
								+ hdSourceTargetDef.getDatabaseName());
						ContantsUtils.isDb2Client = true;
					}
				}
				if (resultMessage.toString().contains(
						"Character conversion from the source code page")) {

					// String fileNameString1 =
					// super.request.getSession().getServletContext().getRealPath("/")+"zxshell/"+hdSourceTargetDef.getDatabaseName()+".sh";
					String fileNameString1 = zxshellPath
							+ hdSourceTargetDef.getDatabaseName() + ".sh";

					// StringEncrypter stringEncrypter1 = new
					// StringEncrypter("DESede");
					StringBuffer sb1 = new StringBuffer("db2 uncatalog db "
							+ hdSourceTargetDef.getDatabaseName());
					sb1.append(strLineSp);
					sb1.append("db2 uncatalog node "
							+ hdSourceTargetDef.getDatabaseName() + strLineSp);
					sb1.append("db2 catalog tcpip node "
							+ hdSourceTargetDef.getDatabaseName() + " remote "
							+ hdSourceTargetDef.getIpAddress() + " server "
							+ hdSourceTargetDef.getPortNumber() + strLineSp);
					sb1.append("db2 catalog db "
							+ hdSourceTargetDef.getDatabaseName() + " as "
							+ hdSourceTargetDef.getDatabaseName() + " at node "
							+ hdSourceTargetDef.getDatabaseName() + strLineSp);

					sb1.append("db2 terminate" + strLineSp);
					sb1.append("db2set DB2CODEPAGE=819" + strLineSp);
					sb1.append("db2 terminate" + strLineSp);
					sb1.append("db2 connect to "
							+ hdSourceTargetDef.getDatabaseName()
							+ " user "
							+ hdSourceTargetDef.getDatabaseUser()
							+ " using '"
							+ stringEncrypter.decrypt(hdSourceTargetDef
									.getDatabasePassword()) + "'");
					File file1 = new File(fileNameString1);
					logger.info("---------文件路径--------" + fileNameString1);
					if (file1.exists()) {
						file1.delete();
						file1.createNewFile();
						logger.info("删除原有shell脚本并重建shell脚本");
					} else {
						file1.createNewFile();
						logger.info("新建shell脚本");
					}
					OutputStream os1 = new FileOutputStream(file);
					logger.info("----------脚本命令-------------" + sb1.toString());
					os1.write(sb1.toString().getBytes());
					os1.flush();
					os1.close();
					//String[] cmd1 = { "/bin/sh", "-c", "sh " + fileNameString1 };
					// 执行Shell命令
					//Process process1 = Runtime.getRuntime().exec(cmd1);  漏洞修复不再执行240821
					Process process1 = null;
					BufferedReader input1 = new BufferedReader(
							new InputStreamReader(process1.getInputStream()));
					String line1 = "";
					StringBuffer resultMessage1 = new StringBuffer();
					while ((line1 = input1.readLine()) != null) {
						resultMessage1.append(line1);
					}
					logger.info("返回结果 : " + resultMessage1.toString());
					if (!ContantsUtils.isDb2Client) {
						if (result
								.contains("The CATALOG DATABASE command completed successfully")) {
							logger.info("db2 catalog成功!>>>>>>>"
									+ hdSourceTargetDef.getDatabaseName());
							ContantsUtils.isDb2Client = true;
						}
					}
					input.close();
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
/***
 *  增加源/目标到数据库
 * @param context
 * @param user
 * @param hdSourceTargetDef
 */
	private void addSourceAndTarget(ApplicationContext context, Users user,
			SourceTargetDef hdSourceTargetDef) {

		hdSourceTargetDefService = (SourceTargetDefService) context.getBean("hdSourceTargetDefService");
		try {
			// 测试连接DB
			if (hdSourceTargetDef.getMediaType().equals("DB")) {
				DbLink dbLink = hdSourceTargetDefService.linkDataPool(hdSourceTargetDef);
				if (null != dbLink.getCode() && !dbLink.getCode().equals("00")
						&& hdSourceTargetDef.getMediaType().equals("DB")) {
					logger.info(String.format("任务[%s]连接失败!", hdSourceTargetDef.getName()));
					return;
				}

				this.createCatalog(hdSourceTargetDef);
			}
			// 测试连接FILE
			if (hdSourceTargetDef.getMediaType().equals("FILE")) {
				DbLink dbLink = hdSourceTargetDefService.linkFtpOrNas(hdSourceTargetDef);
				if (null != dbLink.getCode() && !dbLink.getCode().equals("00")) {
					logger.info(String.format("任务[%s]连接失败!", hdSourceTargetDef
							.getName()));
					return;
				}
			}
			// 测试连接HDFS
			if (hdSourceTargetDef.getMediaType().equals("HDFS")) {
				DbLink dbLink = hdSourceTargetDefService.linkHdfs(hdSourceTargetDef);
				if (null != dbLink.getCode() && !dbLink.getCode().equals("00")) {
					logger.info(String.format("任务[%s]连接失败!", hdSourceTargetDef.getName()));
					return;
				}
			}
			hdSourceTargetDef.setSourceTargetId(UUIDUtil.getUUID());
			hdSourceTargetDef.setCreatedBy(user.getUserId());
			hdSourceTargetDef.setLastUpdatedBy(user.getUserId());
			Date date = new Date();
			hdSourceTargetDef.setCreationDate(date);
			hdSourceTargetDef.setLastUpdateDate(date);
			SourceTargetDef hstd = hdSourceTargetDefService
					.selectByNameBusinessMedia(hdSourceTargetDef.getName(),
							hdSourceTargetDef.getMediaType(), hdSourceTargetDef
									.getSourceTargetId());
			if (hstd != null) {
				logger.error(String.format("名称[%s]已经存在!", hdSourceTargetDef.getName()));
				return;
			}
			int flag = hdSourceTargetDefService.insertSelective(hdSourceTargetDef);
			if (1 == flag) {
				logger.info(String.format("名称[%s]增加成功!", hdSourceTargetDef.getName()));
				return;
			} else {
				logger.error(String.format("名称[%s]增加失败!", hdSourceTargetDef.getName()));
				return;

			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static void main(String[] arg) throws InstantiationException,
			IllegalAccessException, InvocationTargetException {

		if (null == arg || arg.length <= 1) {
			logger.error(String.format("创建[%s]缺少名称!", arg[0]));
			return;
		}
		ShellSourceAndTargetController controller = new ShellSourceAndTargetController();
		String path = controller.getProInfoPath(arg[0]);
		Map<String, String> sourceTargettMap = new HashMap<String, String>();
		String[] properyies = {
				path,
				// "NAME",
				"MEDIA_TYPE", "IP_ADDRESS", "DATABASE_NAME", "PORT_NUMBER",
				"DATABASE_USER", "DATABASE_PASSWORD", "DATA_BASE", "FILE_PATH",
				"FILE_SEPARATOR", "FILE_CHARSET", "FILE_HEADER","FILE_SUFFIX", "IS_ENCRYPT" };
		try {
			sourceTargettMap = controller.readResults(properyies);
		} catch (IOException e) {
			logger.error(String.format("读取配置文件[%s]异常!",path));
			e.printStackTrace();
			return;
		}

		ApplicationContext context = new ClassPathXmlApplicationContext(new String[] { "spring-mybatis.xml" });
		ShellUsersController usersController = new ShellUsersController();
		Users user = usersController.login();
		if (null == user) {
			System.out.println("登陆失败请重新登陆!");
			return;
		}
		for (Map.Entry<String, String> entry : sourceTargettMap.entrySet()) {
			logger.info(entry.getKey() + "=" + entry.getValue());
		}
		// 检查配置文件
		boolean isCheck = controller.checkModule(sourceTargettMap, user);
		if (isCheck) {
			return;
		}
		SourceTargetDef hdSourceTargetDef = (SourceTargetDef) controller.mapToObject(sourceTargettMap, SourceTargetDef.class);
		//设置业务类型和名称
		hdSourceTargetDef.setBusinessType(arg[0]);
		hdSourceTargetDef.setName(arg[1]);

		controller.addSourceAndTarget(context, user, hdSourceTargetDef);

	}
}
