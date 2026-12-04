package plugin.bean;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import org.apache.log4j.Logger;
import org.springframework.transaction.annotation.Transactional;

import com.core.utils.ConnectionBroker;
import com.core.utils.StringEncrypter;
import com.db2.mask.DB2ExportDB2LocalThread;
import com.github.pagehelper.StringUtil;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.SourceUserMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.UserGroupRelationalMapper;
import com.zhhr.dao.UsersMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.dao.ZxDbRuleMapper;
import com.zhhr.dao.ZxDbSrcMapper;
import com.zhhr.dao.ZxFileMapper;
import com.zhhr.dao.ZxRuleMapper;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.SourceUser;
import com.zhhr.entity.ZxBaseInfo;
import com.zhhr.entity.ZxDbRule;
import com.zhhr.entity.ZxDbSrc;
import com.zhhr.entity.ZxFile;
import com.zhhr.entity.ZxRule;
import com.zhhr.util.JdbcUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;







import plugin.util.Constant;
import plugin.util.FileUtil;
import plugin.util.Messages;


public class ConfigMigrationBean {
	Logger logger= Logger.getLogger(ConfigMigrationBean.class);
	/*
	 * 检验file2file.xlsx
	 */
	// 中信下载(非数据库)
	public static String[] zx_fd = { "任务单号", "任务名称", "任务发起人", "执行时间", "脱敏类型",
			"短信联系人","任务来源" };	
	public boolean zxCheckExcel(List<String> rowList) {
		logger.info("check!");
		boolean checkResult = true;
		StringBuffer failureContent = new StringBuffer();
		try {
			String regex = "~huarui~";

			HashMap<String, String> baseMap = new HashMap<String, String>();
			String last = rowList.get(rowList.size() - 1);
			int sheetNo = Integer.parseInt(last.split(":")[1]);
			Object[] listArr = new Object[sheetNo + 1];
			int j = 0;
			List<String> li = new ArrayList<String>();
			String taskNo = "";
			for (int i = 0; i < rowList.size(); i++) {
				String val = rowList.get(i);
				if (i == 0) {
					taskNo = val.split(regex)[1].trim();
				}
				li.add(val);
				if (val.startsWith("sheetSplit")) {
					// System.out.println(i);
					listArr[j] = li;
					li = new ArrayList<String>();
					j++;
				}
			}

			// 校验
			String baseArr[] = { "任务单号", "任务名称", "任务发起人", "执行时间", "脱敏类型",
					"短信联系人", "任务来源" };
			List<String> baseList = (ArrayList<String>) listArr[0];
			for (int i = 0; i < baseList.size(); i++) {
				if (i == 0 || i == 1 || i == 5 || i==6) {
					String excelCotent = baseList.get(i).split(regex)[1];
					if (excelCotent.equals("null")) {
						failureContent.append(baseArr[i] + "不能为空！    \n ");
					}
				}
			}

			String sheet1Arr[] = { "任务名称", "脱敏文件路径", "脱敏前文件名称", "字段分隔符",
					"脱敏后文件路径", "文件编码格式" };
			List<String> sheetList1 = (ArrayList<String>) listArr[1];
			for (int i = 1; i < sheetList1.size() - 1; i++) {
				String sheet1ConentArr[] = sheetList1.get(i).split(regex);
				for (int m = 0; m < 6; m++) {
					if (sheet1ConentArr[0].equals("null")
							&& sheet1ConentArr[1].equals("null")
							&& sheet1ConentArr[2].equals("null")
							&& sheet1ConentArr[3].equals("null")
							&& sheet1ConentArr[4].equals("null")
							&& sheet1ConentArr[5].equals("null")
							) {
						continue;
					}
					if (sheet1ConentArr[m].equals("null") && m != 5) {
						failureContent.append("第" + (i + 1) + "行"
								+ sheet1Arr[m] + "不能为空！  \n ");
					}
				}
				 String filePath = FileUtil.sourceFile(sheet1ConentArr[1].trim(), sheet1ConentArr[2].trim());
				 sheet1ConentArr[1] = sheet1ConentArr[1].replace("\\", "/");
				if(sheet1ConentArr[1].endsWith("/")){
					filePath = sheet1ConentArr[1]+sheet1ConentArr[2];
				}else{
					filePath = sheet1ConentArr[1]+"/"+sheet1ConentArr[2];
				}
				 File f = new File(filePath);
				 if(!f.exists()){
					 failureContent.append("文件夹"+filePath+"下"+sheet1ConentArr[2]+"不存在!");
				 }					
			}

			String sheet2Arr[] = { "任务名称", "字段名", "字段类型", "字段位置", "脱敏类型" };
			List<String> sheetList2 = (ArrayList<String>) listArr[2];

			for (int m = 1; m < sheetList2.size() - 1; m++) {
				String sheet2ContentArr[] = sheetList2.get(m).split(regex);
				for (int i = 0; i < 5; i++) {
					if (sheet2ContentArr[0].equals("null")
							&& sheet2ContentArr[1].equals("null")
							&& sheet2ContentArr[2].equals("null")
							&& sheet2ContentArr[3].equals("null")
							&& sheet2ContentArr[4].equals("null")) {
						continue;
					}
					if (sheet2ContentArr[i].equals("null")) {
						failureContent.append("第" + (m + 1) + "行"
								+ sheet2Arr[i] + "不能为空！  \n");
					}
				}
			}

			String socketServerIp = Messages.getString("sms.SocketServerIp");
			String socketServerPort = Messages
					.getString("sms.SocketServerPort");
			if (!failureContent.toString().equals("")) {
				checkResult = false;
				logger.error(failureContent.toString());
				// SocketUtil.callSocketServer(socketServerIp,
				// Integer.parseInt(socketServerPort), "0");
			} else {
				logger.debug("ZxOds EXCEL非数据库校验成功!");
				// SocketUtil.callSocketServer(socketServerIp,
				// Integer.parseInt(socketServerPort), "1");
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		logger.info("校验结果："+checkResult+"  "+failureContent);
		return checkResult;
	}
	//连接DB2
	public boolean connectDb2(String source_url,String user,String pass){
		boolean ret=false;
		Connection conn =null;
		 try {
			try {
				Class.forName("com.ibm.db2.jcc.DB2Driver");
			} catch (ClassNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}//指定连接类型  
			conn = DriverManager.getConnection(source_url,user,pass);
			ret=true;
			logger.info("获取DB2数据库连接成功！！");	
		}  catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}finally{
			if(conn!=null)
				try {
					conn.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
		}
		return ret;
	}
	/**
	 * 检验db-ip.xlsx
	 */
	public boolean zxCheckExcel1(String taskNo,List<String> rowList) {
		boolean checkResult = true;
		try {
			// 校验
			StringBuffer failureContent = new StringBuffer();
			String dbIpSheetArr[] = { "ip", "port", "user", "passwd",
					"database","taskresource" };
			String regex = "~huarui~";

			for (int j = 1; j < rowList.size() - 1; j++) {
				String dbIpSheetData[] = rowList.get(j).split(regex);
				if (dbIpSheetData[0].equals("null")
						&& dbIpSheetData[1].equals("null")
						&& dbIpSheetData[2].equals("null")
						&& dbIpSheetData[3].equals("null")
						&& dbIpSheetData[4].equals("null")) {
					continue;
				}
				for (int i = 0; i < dbIpSheetData.length; i++) {
					if (dbIpSheetData[i].equals("null")) {
						failureContent.append("第" + (j + 1) + "行"
								+ dbIpSheetArr[i] + "不能为空！    \n");
					}
				}
				String url ="jdbc:db2://"+dbIpSheetData[0]+":"+dbIpSheetData[1]+"/"+dbIpSheetData[4];
				String user = dbIpSheetData[2];
				String pass = dbIpSheetData[3];
				boolean ret = connectDb2(url,user,pass);
				if(!ret){
					failureContent.append("url:"+url+" 用户名:"+user+"密码:"+pass+"连不上数据库!");
				}
			}
			if (!failureContent.toString().equals("")) {
				checkResult = false;
				logger.error(failureContent.toString());
				// SocketUtil.callSocketServer(socketServerIp,
				// Integer.parseInt(socketServerPort), "0");//校验失败
			} else {
				logger.debug("校验成功!");
				// SocketUtil.callSocketServer(socketServerIp,
				// Integer.parseInt(socketServerPort), "1");
			}
			if (!failureContent.toString().equals("")) {
				// m_logger.error(failureContent.toString());
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return checkResult;
	}
	/**
	 * 检验rules
	 */
	public boolean zxChecckExcel2(List<String> rowList) {
		boolean checkResult = true;
		try {
			String regex = "~huarui~";
			StringBuffer failureContent = new StringBuffer();
			String dbIpSheetArr[] = { "database", "schema", "table_name",
					"column_name" };

			String dbIpSheetData[] = rowList.get(1).split(regex);
			List<String> perList = new ArrayList<String>();
			for (int i = 0; i < rowList.size(); i++) {
				if (!rowList.get(i).startsWith("sheetSplit")) {
					perList.add(rowList.get(i));
				} else {
					for (int m = 0; m < perList.size(); m++) {
						if (m == 0) {
							if (perList.get(m).split(regex)[1].equals("null")) {
								failureContent.append("第1行" + dbIpSheetArr[0]
										+ "不能为空！     \n");
							}
						} else {
							if (dbIpSheetArr[1].equals("null")
									&& dbIpSheetArr[2].equals("null")
									&& dbIpSheetArr[3].equals("null")) {
								continue;
							}
							if (perList.get(m).split(regex)[0].equals("null")) {
								failureContent.append("第" + (m + 1) + "行"
										+ dbIpSheetArr[1] + "不能为空！     \n");
							}
							if (perList.get(m).split(regex)[1].equals("null")) {
								failureContent.append("第" + (m + 1) + "行"
										+ dbIpSheetArr[2] + "不能为空！    \n");
							}
							if (perList.get(m).split(regex)[2].equals("null")) {
								failureContent.append("第" + (m + 1) + "行"
										+ dbIpSheetArr[3] + "不能为空！    \n");
							}
						}
					}
					perList = new ArrayList<String>();
				}
			}

			if (!failureContent.toString().equals("")) {
				logger.error(failureContent.toString());
				checkResult = false;
				// SocketUtil.callSocketServer(socketServerIp,
				// Integer.parseInt(socketServerPort), "0");//校验失败
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return checkResult;
	}
	
	// 中信银行Excel非数据库导入
	@Transactional
	public void zxImpExcel(boolean checkResult, List<String> rowList) {

		String regex = "~huarui~";

		
		ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper)SpringUtil.getBean("zxBaseInfoMapper");
		ZxFileMapper zxFileMapper = (ZxFileMapper)SpringUtil.getBean("zxFileMapper");
		ZxRuleMapper zxRuleMapper = (ZxRuleMapper)SpringUtil.getBean("zxRuleMapper");
		try {

			HashMap<String, String> baseMap = new HashMap<String, String>();
			String last = rowList.get(rowList.size() - 1);
			int sheetNo = Integer.parseInt(last.split(":")[1]);
			Object[] listArr = new Object[sheetNo + 1];
			int j = 0;
			List<String> li = new ArrayList<String>();
			String taskNo = "";
			for (int i = 0; i < rowList.size(); i++) {
				String val = rowList.get(i);
				if (i == 0) {
					taskNo = val.split(regex)[1].trim();
				}
				li.add(val);
				if (val.startsWith("sheetSplit")) {
					// System.out.println(i);
					listArr[j] = li;
					li = new ArrayList<String>();
					j++;
				}
			}

			List<String> baseList = (List<String>) listArr[0];

			String errFile = UUID.randomUUID() + ".log";

			/*
			 * 删除Excel中的非业务数据。。。 如 “注：1.基本信息页可以根据实际需要增减信息项 2.先实现ods脱敏（脱敏类型是A的）
			 */
			List<String> bl = new ArrayList<String>();
			for (String row : baseList) {
				String vn = row.split(regex)[0].trim();
				for (int i = 0; i < zx_fd.length; i++) {
					if (zx_fd[i].equals(vn)) {
						bl.add(row);
						continue;
					}
				}
				if (vn.startsWith("sheetSplit")) {
					bl.add(row);
				}
			}
			listArr[0] = bl;
			baseList = bl;

			for (int i = 0; i < baseList.size() - 1; i++) {
				String val = baseList.get(i);
				baseMap.put(val.split(regex)[0].trim(),
						val.split(regex)[1].trim());
			}


			System.out.println(baseList);
			
			taskNo = baseMap.get(zx_fd[0]);
			Statement stmt = null;
			ResultSet rs = null;
			// EDMSUtils.logMessages(this.uLogger,
			// "ConfigMigrationBean.java:zxImpExcel() taskNo=" + taskNo);
			String sqlQuery = "select TASK_ID from ZX_BASE_INFO where Task_NO = '"
					+ taskNo + "' and TASK_TYPE = 'A'";
			
			List<Map<String,String>> listMap = zxBaseInfoMapper.selectBySql(sqlQuery);
		
			logger.info("删除存在的ODS任务!");
			for(int i=0;i<listMap.size();i++){
				String taskId= listMap.get(i).get("TASK_ID");
				
				zxBaseInfoMapper.deleteByTaskId(taskId);
				zxFileMapper.deleteByTaskId(taskId);
				zxRuleMapper.deleteByTaskId(taskId);
			
			}

			java.sql.Timestamp ti = null;

			//long taskID = conBr.getSequence("ZX_BASE_INFO", "Repository", 1L);
			ZxBaseInfo zxBaseInfo = new ZxBaseInfo();
			String taskID = UUIDUtil.getUUID();
			zxBaseInfo.setTaskId(taskID);
			zxBaseInfo.setTaskNo(baseMap.get(zx_fd[0]));
			zxBaseInfo.setTaskName(baseMap.get(zx_fd[1]));
			zxBaseInfo.setTaskInitiator(baseMap.get(zx_fd[2]));
			zxBaseInfo.setTaskType(baseMap.get(zx_fd[4]));
			zxBaseInfo.setMobile(baseMap.get(zx_fd[5]));
			zxBaseInfo.setResourceIndex(baseMap.get(zx_fd[6]));
			zxBaseInfo.setInsertDate(new Date());
			String time = baseMap.get(zx_fd[3]).toString().replaceAll("/", "-");
			ti = Timestamp.valueOf(time);
			zxBaseInfo.setExecDate(ti);
			if (checkResult) {
				zxBaseInfo.setIsOk("Y");
			} else {
				zxBaseInfo.setIsOk("N");
			}
			zxBaseInfoMapper.insertSelective(zxBaseInfo);
			
			logger.info("中信银行zx_base_info录入成功!");
			Map<String, List> map = new HashMap<String, List>();

			List<String> taskList = (List<String>) listArr[1];
			
			try{
				ParametersMapper parameter = (ParametersMapper)SpringUtil.getBean("parametersMapper");
				String zxFileDire = parameter.getValueByCode("zxFileLogDire");
				String dirs = zxFileDire+new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
				String target = dirs+"/FileToFile-"+new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date())+".log";
				File f = new File(target);
				File dirFile = new File(dirs);
				if(!dirFile.exists()){
					dirFile.mkdirs();
				}
				
				if(f.exists()){
					f.delete();
					f.createNewFile();
				}else{
					f.createNewFile();
				}
				BufferedWriter output = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(target,true),"UTF-8"));
				output.write("时间："+new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date())+" 任务："+taskNo+"\r\n");
				//output.flush();
				output.close();
			}catch(Exception e){
				logger.error(taskNo+"单号记录日志异常!!");
			}
			int flag = 0;
			boolean flag1 =true;
			String sourceId = "";
			String targetId = "";		
			Map<String,String> map1 = new HashMap<String,String>();
			for (int i = 1; i < taskList.size() - 1; i++) {
				
				List list = new ArrayList();
				String fileId = UUIDUtil.getUUID();
				String taskConent = taskList.get(i);
				String taskConentArr[] = taskConent.split(regex);
				if (taskConentArr[0].equals("null")
						&& taskConentArr[1].equals("null")
						&& taskConentArr[2].equals("null")
						&& taskConentArr[3].equals("null")
						&& taskConentArr[4].equals("null")
						&& taskConentArr[6].equals("null")) {
					continue;
				}
				String sourceName = FileUtil.sourceFile(taskConentArr[1].trim(), taskConentArr[2].trim());
				String sourceFile="";
				if(taskConentArr[1].trim().endsWith("/")){
					sourceFile =taskConentArr[1].trim()+sourceName;
				}else{
					sourceFile =taskConentArr[1].trim()+"/"+sourceName;
				}
				
				File file=new File(sourceFile);
				if(!file.exists()){//文件不存在
					String str = "文件到文件脱敏，文件不存在，["+sourceFile+"]\r\n";
					logger.info(str);
					flag++;
					continue;//如果文件不存在,则写出日志,并进行下一个循环
				}
				
				taskConentArr[4] = taskConentArr[4].replace("\\", "/");
				if(!taskConentArr[4].endsWith("/")){
					taskConentArr[4] = taskConentArr[4]+"/";
				}	
				taskConentArr[1] = taskConentArr[1].replace("\\", "/");
				if(!taskConentArr[1].endsWith("/") ){
					taskConentArr[1] = taskConentArr[1]+"/";
				}				
				//插入源
				if(flag1){
					String sqlQueryCreateBy = "select USER_ID from HD_USERS where USER_LOGIN='"+Constant.bindUser+"'";
					List<Map<String,String>> createByMap = zxBaseInfoMapper.selectBySql(sqlQueryCreateBy);	
					
					sourceId = UUIDUtil.getUUID();
					SourceTargetDefMapper sourceTargetMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
					SourceTargetDef sourceDef = new SourceTargetDef();
					sourceDef.setSourceTargetId(sourceId);
					
					
					sourceDef.setBusinessType("SOURCE");
					sourceDef.setMediaType("FILE");

					sourceDef.setFilePath(taskConentArr[1]);
					SimpleDateFormat sdf =  new SimpleDateFormat("yyyyMMddHHmmss");
					sourceDef.setName(""+taskConentArr[1].replace("/", "__").replace("-", "__")+""+sdf.format(new Date()));
					sourceDef.setFileCharset(taskConentArr[6]);	
					sourceDef.setType(1);
					sourceDef.setFileHeader("Z");
					sourceDef.setFileSeparator(taskConentArr[3]);
					sourceDef.setCreatedBy(createByMap.get(0).get("USER_ID"));
					sourceDef.setCreationDate(new Date());
					sourceDef.setAttribute1(taskID);
					sourceDef.setLastUpdateDate(new Date());
					sourceTargetMapper.insertSelective(sourceDef);
				
					//源授权
					SourceUserMapper sourceUserMapper = (SourceUserMapper) SpringUtil.getBean("sourceUserMapper");
					SourceUser souceUser = new SourceUser();
					souceUser.setSourceTargetId(sourceDef.getSourceTargetId());
					souceUser.setSourceUserId(UUIDUtil.getUUID());
					souceUser.setUserId(sourceDef.getCreatedBy());
					souceUser.setCreatedBy(sourceDef.getCreatedBy());
					souceUser.setCreationDate(sourceDef.getCreationDate());
					souceUser.setCopy("N");
					sourceUserMapper.insertSelective(souceUser);
					

					try{
						if(Constant.isZXYH){
							UserGroupRelationalMapper userGroupRelationalMapper =(UserGroupRelationalMapper)SpringUtil.getBean("userGroupRelationalMapper");
							String userId = souceUser.getUserId();
							Map<String,String> map2 = userGroupRelationalMapper.queryUserGroupIdByUserId(userId);
							String userGroupId = map2.get("userGroupId");
							List<Map<String,String>> list2 = userGroupRelationalMapper.getUsersByUserGroupId(userGroupId);
							for(int k=0;k<list2.size();k++){
								try{
									if(list2.get(k).get("userId").equals(sourceDef.getCreatedBy())){
										continue;
									}
								}catch(NullPointerException e){
									continue;
								}
								SourceUser souceUser1 = new SourceUser();
								souceUser1.setSourceTargetId(sourceDef.getSourceTargetId());
								souceUser1.setSourceUserId(UUIDUtil.getUUID());
								souceUser1.setUserId(list2.get(k).get("userId"));
								souceUser1.setCreatedBy(list2.get(k).get("userId"));
								souceUser1.setCreationDate(sourceDef.getCreationDate());
								souceUser1.setCopy("N");
								sourceUserMapper.insertSelective(souceUser1);					
							}
						}
					}catch(Exception e){
						e.printStackTrace();
					}						
					//插入目标
					SourceTargetDef targetDef = new SourceTargetDef();
					targetId = UUIDUtil.getUUID();
					targetDef.setSourceTargetId(targetId);
					
					targetDef.setBusinessType("TARGET");
					targetDef.setMediaType("FILE");

					targetDef.setFilePath(taskConentArr[4]);
					targetDef.setName(""+taskConentArr[4].replace("/", "__").replace("-", "__")+""+sdf.format(new Date()));
					
					targetDef.setFileCharset(taskConentArr[6]);	
					targetDef.setType(1);
					targetDef.setFileHeader("Z");
					targetDef.setCreatedBy(createByMap.get(0).get("USER_ID"));
					targetDef.setCreationDate(new Date());	
					targetDef.setAttribute1(taskID);
					targetDef.setFileSeparator(taskConentArr[3]);
					targetDef.setLastUpdateDate(new Date());
					sourceTargetMapper.insertSelective(targetDef);	
					
					
					//目标授权
					SourceUser targetUser = new SourceUser();
					targetUser.setSourceTargetId(targetDef.getSourceTargetId());
					targetUser.setSourceUserId(UUIDUtil.getUUID());
					targetUser.setUserId(targetDef.getCreatedBy());
					targetUser.setCreatedBy(targetDef.getCreatedBy());
					targetUser.setCreationDate(targetDef.getCreationDate());
					targetUser.setCopy("N");
					sourceUserMapper.insertSelective(targetUser);
					
					try{
						if(Constant.isZXYH){
							UserGroupRelationalMapper userGroupRelationalMapper =(UserGroupRelationalMapper)SpringUtil.getBean("userGroupRelationalMapper");
							String userId = targetUser.getUserId();
							Map<String,String> map3 = userGroupRelationalMapper.queryUserGroupIdByUserId(userId);
							String userGroupId = map3.get("userGroupId");
							List<Map<String,String>> list3 = userGroupRelationalMapper.getUsersByUserGroupId(userGroupId);
							for(int m=0;m<list3.size();m++){
								try{
									if(list3.get(m).get("userId").equals(targetDef.getCreatedBy())){
										continue;
									}
								}catch(NullPointerException e){
									continue;
								}
								SourceUser souceUser1 = new SourceUser();
								souceUser1.setSourceTargetId(targetDef.getSourceTargetId());
								souceUser1.setSourceUserId(UUIDUtil.getUUID());
								souceUser1.setUserId(list3.get(m).get("userId"));
								souceUser1.setCreatedBy(list3.get(m).get("userId"));
								souceUser1.setCreationDate(targetDef.getCreationDate());
								souceUser1.setCopy("N");
								sourceUserMapper.insertSelective(souceUser1);					
							}
						}
					}catch(Exception e){
						e.printStackTrace();
					}					
					flag1=false;
				}
				ZxFile zxFile = new ZxFile();
				zxFile.setFileId(fileId);
				zxFile.setTaskName(taskConentArr[0]);
				zxFile.setFileUrl(taskConentArr[1]);
				String fileName = FileUtil.sourceFile(taskConentArr[1], taskConentArr[2]);
				zxFile.setFileName(fileName);
				zxFile.setSeparator(taskConentArr[3]);
				zxFile.setFileUrl2(taskConentArr[4]);
				zxFile.setFileName2( taskConentArr[5].equals("null") ? ""
						: taskConentArr[5]);
				zxFile.setTaskId(taskID);
				zxFile.setEncode(taskConentArr[6]);
				zxFile.setSourceId(sourceId);
				zxFile.setTargetId(targetId);
				
				if(map1.get(fileName)==null){
					zxFileMapper.insertSelective(zxFile);
				}
				
				map1.put(fileName, fileName);
				list.add(taskConentArr[2]);
				list.add(fileId);
				map.put(taskConentArr[0], list);
			}
			
			Map<String,String> map2 = new HashMap<String,String>();
			List<String> ruleList = (List<String>) listArr[2];
			for (int i = 1; i < ruleList.size() - 1; i++) {
				//long RULE_ID = conBr.getSequence("ZX_RULE", "Repository", 1L);
				String ruleId = UUIDUtil.getUUID();
				String ruleConent = ruleList.get(i);
				String ruleConentArr[] = ruleConent.split(regex);
				if (ruleConentArr[0].equals("null")
						&& ruleConentArr[1].equals("null")
						&& ruleConentArr[2].equals("null")
						&& ruleConentArr[3].equals("null")
						&& ruleConentArr[4].equals("null")
						&& ruleConentArr[5].equals("null")) {
					continue;
				}
				if (!map.containsKey(ruleConentArr[0]))
					continue;
				ZxRule zxRule = new ZxRule();
				zxRule.setRuleId(ruleId);
				zxRule.setTaskId(taskID);
				String fileID = (String) map.get(ruleConentArr[0]).get(1);
				zxRule.setFileId(fileID);
				zxRule.setFileName((String) map.get(ruleConentArr[0]).get(0));
				zxRule.setDataName(ruleConentArr[1]);
				zxRule.setDataType(ruleConentArr[2]);
				zxRule.setDataIndex(ruleConentArr[3]);
				zxRule.setDataRule(ruleConentArr[4]);
				zxRule.setDataElse(ruleConentArr[5]);
				
				if(map2.get(ruleConentArr[0]+ruleConentArr[1])==null){
					zxRuleMapper.insertSelective(zxRule);
				}
				map2.put(ruleConentArr[0]+ruleConentArr[1], "1");
			}
			// EDMSUtils.logMessages(this.uLogger,
			// "ConfigMigrationBean.java:zxImpExcel() Excel导入成功！");
			/*if(flag > 0){
				setMessage("Excel导入成功！，但有部分文件不存在，详细请到"+dirs+"目录查看日志，请在监控中心查看具体执行信息！EDMSS");
				return;
			}*/
			logger.info("Excel导入成功！");
		} catch (Exception e) {
			logger.info("Excel导入失败！EDMSI");
			e.printStackTrace();
		}
	}

	// 中信银行数据库db-ip.xls导入
	@Transactional
	public void zxImpExcel1(String taskNo, List<String> rowList) {
		String regex = "~huarui~";
		boolean checkResult = true;

		ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper)SpringUtil.getBean("zxBaseInfoMapper");
		ZxDbSrcMapper zxDbSrcMapper = (ZxDbSrcMapper)SpringUtil.getBean("zxDbSrcMapper");
		ZxDbRuleMapper zxDbRuleMapper = (ZxDbRuleMapper)SpringUtil.getBean("zxDbRuleMapper");
		try {

			String socketServerIp = Messages.getString("sms.SocketServerIp");
			String socketServerPort = Messages
					.getString("sms.SocketServerPort");


			String sqlQuery = "select TASK_ID from ZX_BASE_INFO where Task_NO = '"
					+ taskNo + "' and Task_Type = 'C'";
			
			List<Map<String,String>> listMap = zxBaseInfoMapper.selectBySql(sqlQuery);
			
			
			for(int i=0;i<listMap.size();i++){
				
				String taskId = listMap.get(i).get("TASK_ID");
				zxBaseInfoMapper.deleteByTaskId(taskId);
				zxDbSrcMapper.deleteByTaskId(taskId);
				zxDbRuleMapper.deleteByTaskId(taskId);
			}

			java.sql.Timestamp ti = null;

			String taskID = UUIDUtil.getUUID();
			
			
			ZxBaseInfo zxBaseInfo = new ZxBaseInfo();
			zxBaseInfo.setTaskId(taskID);
			zxBaseInfo.setTaskNo(taskNo);
			zxBaseInfo.setTaskName("sys_" + taskNo);
			zxBaseInfo.setTaskType("C");
			zxBaseInfo.setInsertDate(new Date());
			zxBaseInfo.setExecDate(new Date());
			if (checkResult) {
				zxBaseInfo.setIsOk("Y");
			} else {
				zxBaseInfo.setIsOk("N");
			}
			String mobile =  Messages.getString("sms.mobile");
			zxBaseInfo.setMobile(mobile);
			zxBaseInfoMapper.insertSelective(zxBaseInfo);
			
			try{
				ParametersMapper parameter = (ParametersMapper)SpringUtil.getBean("parametersMapper");
				String zxFileDire = parameter.getValueByCode("zxFileLogDire");
				String dirs = zxFileDire+new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
				String target = dirs+"/DB2LOCAL-"+new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date())+".log";
				File f = new File(target);
				File dirFile = new File(dirs);
				if(!dirFile.exists()){
					dirFile.mkdirs();
				}
				
				if(f.exists()){
					f.delete();
					f.createNewFile();
				}else{
					f.createNewFile();
				}
				BufferedWriter output = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(target,true),"UTF-8"));
				output.write("时间："+new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date())+" 任务："+taskNo+"\r\n");
				//output.flush();
				output.close();
			}catch(Exception e){
				logger.error(taskNo+"单号记录日志异常!!");
			}			

			String rowTitle = "ip~huarui~port~huarui~user~huarui~passwd~huarui~database~huarui~schemas~huarui~taskresource";
			ConnectionBroker cb = new ConnectionBroker();
			SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
			for (int i = 1; i < rowList.size() - 1; i++) {
				if (rowList.get(i).contains(regex)
						&& !rowList.get(i).equals(rowTitle)) {
					String rowRecord[] = rowList.get(i).split(regex);
					if (rowRecord[0].equals("null")
							&& rowRecord[1].equals("null")
							&& rowRecord[2].equals("null")
							&& rowRecord[3].equals("null")
							&& rowRecord[4].equals("null")
							&& rowRecord[5].equals("null")
							&& rowRecord[6].equals("null")) {
						continue;
					}
					//数据库源
					String sourceId = "";
					String targetId = "";
					StringEncrypter stringEncrypter = new StringEncrypter("DESede");
					String sqlQueryCreateBy = "select USER_ID from HD_USERS where USER_LOGIN='"+Constant.bindUser+"'";
					List<Map<String,String>> createByMap = zxBaseInfoMapper.selectBySql(sqlQueryCreateBy);					
					
					SourceTargetDefMapper sourceTargetMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
					SourceTargetDef sourceDef = new SourceTargetDef();
					sourceId = UUIDUtil.getUUID();
					sourceDef.setSourceTargetId(sourceId);
					sourceDef.setName(rowRecord[4]+"__"+rowRecord[0].replace(".", "__")+"__"+rowRecord[5].replace(",", "__")+"__"+sdf.format(new Date()));
					sourceDef.setBusinessType("SOURCE");
					sourceDef.setDataBase("DB2");
					sourceDef.setMediaType("DB");
					sourceDef.setIpAddress(rowRecord[0]);
					sourceDef.setPortNumber(Integer.parseInt(rowRecord[1]));
					sourceDef.setDatabaseUser(rowRecord[2]);
					
					
					sourceDef.setDatabasePassword(stringEncrypter.encrypt(rowRecord[3]));
					sourceDef.setDatabaseName(rowRecord[4]);
					sourceDef.setCreatedBy(createByMap.get(0).get("USER_ID"));
					sourceDef.setCreationDate(new Date());	
					sourceDef.setAttribute1(taskID);
					sourceDef.setLastUpdateDate(new Date());
					sourceDef.setFileCharset("GBK");
					if(sourceDef.getDatabaseName().equalsIgnoreCase("eximdb")){
						sourceDef.setFileCharset("UTF-8");
					}
					try {
						cb.makeConnection(sourceDef, "");
						this.createCatalog(sourceDef);
					} catch (Exception e) {
						logger.info("ip:"+rowRecord[0]+"port:"+Integer.parseInt(rowRecord[1])+
								"user:"+rowRecord[2]+"pass:"+rowRecord[3]+"连不上数据库!");
						continue;
					}
					
					sourceTargetMapper.insertSelective(sourceDef);	
					
					
					//源授权
					SourceUserMapper sourceUserMapper = (SourceUserMapper) SpringUtil.getBean("sourceUserMapper");
					SourceUser souceUser = new SourceUser();
					souceUser.setSourceTargetId(sourceDef.getSourceTargetId());
					souceUser.setSourceUserId(UUIDUtil.getUUID());
					souceUser.setUserId(sourceDef.getCreatedBy());
					souceUser.setCreatedBy(sourceDef.getCreatedBy());
					souceUser.setCreationDate(sourceDef.getCreationDate());
					souceUser.setCopy("N");
					sourceUserMapper.insertSelective(souceUser);

					try{
						if(Constant.isZXYH){
							UserGroupRelationalMapper userGroupRelationalMapper =(UserGroupRelationalMapper)SpringUtil.getBean("userGroupRelationalMapper");
							String userId = souceUser.getUserId();
							Map<String,String> map = userGroupRelationalMapper.queryUserGroupIdByUserId(userId);
							String userGroupId = map.get("userGroupId");
							List<Map<String,String>> list = userGroupRelationalMapper.getUsersByUserGroupId(userGroupId);
							for(int k=0;k<list.size();k++){
								try{
									if(list.get(k).get("userId").equals(sourceDef.getCreatedBy())){
										continue;
									}
								}catch(NullPointerException e){
									continue;
								}
								SourceUser souceUser1 = new SourceUser();
								souceUser1.setSourceTargetId(sourceDef.getSourceTargetId());
								souceUser1.setSourceUserId(UUIDUtil.getUUID());
								souceUser1.setUserId(list.get(k).get("userId"));
								souceUser1.setCreatedBy(list.get(k).get("userId"));
								souceUser1.setCreationDate(sourceDef.getCreationDate());
								souceUser1.setCopy("N");
								sourceUserMapper.insertSelective(souceUser1);					
							}
						}
					}catch(Exception e){
						e.printStackTrace();
					}				
					
					//目标
//					SourceTargetDef targetDef = new SourceTargetDef();
//					targetId = UUIDUtil.getUUID();
//					targetDef.setSourceTargetId(targetId);
//					targetDef.setName("target_"+"sys_" + taskNo+System.currentTimeMillis());
//					targetDef.setBusinessType("TARGET");
//					targetDef.setMediaType("DB");
//					targetDef.setDataBase("DB2");
//					targetDef.setIpAddress(rowRecord[0]);
//					targetDef.setPortNumber(Integer.parseInt(rowRecord[1]));
//					targetDef.setDatabaseUser(rowRecord[2]);
//					targetDef.setFileCharset("GBK");
//					targetDef.setDatabasePassword(stringEncrypter.encrypt(rowRecord[3]));
//					targetDef.setDatabaseName(rowRecord[4]);
//					targetDef.setAttribute1(taskID);
//					targetDef.setCreatedBy(createByMap.get(0).get("USER_ID"));
//					targetDef.setCreationDate(new Date());	
//					targetDef.setLastUpdateDate(new Date());
//					
//					sourceTargetMapper.insertSelective(targetDef);	
					
					
//					//目标授权
//					SourceUser targetUser = new SourceUser();
//					targetUser.setSourceTargetId(targetDef.getSourceTargetId());
//					targetUser.setSourceUserId(UUIDUtil.getUUID());
//					targetUser.setUserId(targetDef.getCreatedBy());
//					targetUser.setCreatedBy(targetDef.getCreatedBy());
//					targetUser.setCreationDate(targetDef.getCreationDate());
//					targetUser.setCopy("N");
//					sourceUserMapper.insertSelective(targetUser);
					
					ZxDbSrc zxDbSrc= new ZxDbSrc();
					String srcID = UUIDUtil.getUUID();
					zxDbSrc.setSrcId(srcID);
					zxDbSrc.setTaskName(rowRecord[4]+"__"+rowRecord[0].replace(".", "__")+"__"+rowRecord[5].replace(",", "__")+"__"+sdf.format(new Date()));
					zxDbSrc.setTaskId(taskID);
					zxDbSrc.setIp(rowRecord[0]);
					zxDbSrc.setPort(rowRecord[1]);
					zxDbSrc.setUsername(rowRecord[2]);
					zxDbSrc.setPasswd(rowRecord[3]);
					zxDbSrc.setDbsid(rowRecord[4]);
					zxDbSrc.setSchms(rowRecord[5]);
					zxDbSrc.setResourceIndex(rowRecord[6]);
					zxDbSrc.setSourceId(sourceId);
					zxDbSrc.setTargetId(targetId);
					zxDbSrcMapper.insertSelective(zxDbSrc);
				}
			}


			logger.info("Excel导入成功！");
		} catch (Exception e) {
			logger.info("Excel导入失败！");
			e.printStackTrace();
		}
	}
	// 中信银行数据库msk-rule.xls导入
	@Transactional
	public void zxImpExcel2(String taskNo, List<String> rowList) {
		String regex = "~huarui~";
		boolean checkResult = true;

		ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper)SpringUtil.getBean("zxBaseInfoMapper");
		ZxDbRuleMapper zxDbRuleMapper = (ZxDbRuleMapper)SpringUtil.getBean("zxDbRuleMapper");
		try {

			String last = rowList.get(rowList.size() - 1);
			int sheetNo = Integer.parseInt(last.split(":")[1]);
			Object[] listArr = new Object[sheetNo + 1];
			int j = 0;
			List<String> li = new ArrayList<String>();
			for (int i = 0; i < rowList.size(); i++) {
				String val = rowList.get(i);
				li.add(val);
				if (val.startsWith("sheetSplit")) {
					// System.out.println(i);
					listArr[j] = li;
					li = new ArrayList<String>();
					j++;
				}
			}

			String socketServerIp = Messages.getString("sms.SocketServerIp");
			String socketServerPort = Messages
					.getString("sms.SocketServerPort");


			String sqlQuery1 = "select TASK_ID from ZX_BASE_INFO where Task_NO = '"
					+ taskNo + "' and Task_Type = 'C'";
			List<Map<String,String>> listMap = zxBaseInfoMapper.selectBySql(sqlQuery1);
			
			for(int i=0;i<listMap.size();i++){
				
				String taskId = listMap.get(i).get("TASK_ID");
				zxDbRuleMapper.deleteByTaskId(taskId);
			}
			
			for (int i = 0; i < listArr.length; i++) {
				List<String> list = (List<String>) listArr[i];// 每页集合
				String srcID = "";
				String taskID = "";
				String taskIdSQL = "select TASK_ID from zx_base_info where TASK_NO = "
						+ "'" + taskNo + "'";

				List<Map<String,String>> taskIdList = zxBaseInfoMapper.selectBySql(taskIdSQL);
				taskID = taskIdList.get(0).get("TASK_ID");
				
				String srcIdSQL = "select SRC_ID from zx_db_src where TASK_ID = "
					+ "'" + taskID + "' and DBSID ='"+list.get(0).split(regex)[1]+"'";

				List<Map<String,String>> srcIdList = zxBaseInfoMapper.selectBySql(srcIdSQL);				
				srcID = srcIdList.get(0).get("SRC_ID");
				for (int m = 2; m < list.size() - 1; m++) {
					if (StringUtil.isEmpty(srcID) || StringUtil.isEmpty(taskID)) {
						continue;
					}
					
					
					String ruleID = UUIDUtil.getUUID();
					
					if (list.get(m).split(regex)[0].equals("null")
							&& list.get(m).split(regex)[1].equals("null")
							&& list.get(m).split(regex)[2].equals("null")) {
						continue;
					}
					ZxDbRule zxDbRule = new ZxDbRule();
					zxDbRule.setRuleId(ruleID);
					zxDbRule.setSrcId(srcID);
					zxDbRule.setTaskId(taskID);
					zxDbRule.setDbsid(list.get(0).split(regex)[1]);
					zxDbRule.setSchema(list.get(m).split(regex)[0]);
					zxDbRule.setTableName(list.get(m).split(regex)[1]);
					zxDbRule.setColumnName(list.get(m).split(regex)[2]);
					
					zxDbRuleMapper.insertSelective(zxDbRule);
				}
			}


		} catch (Exception e) {
			// setMessage("Excel导入失败！EDMSS");
			e.printStackTrace();
		}
	}

	//创建catalog
	public void createCatalog(SourceTargetDef hdSourceTargetDef){
		try{
			if(Constant.isZXYH && hdSourceTargetDef.getDataBase().equalsIgnoreCase("DB2")){
				ParametersMapper parametersMapper = (ParametersMapper)SpringUtil.getBean("parametersMapper");
				String fileNameString = Constant.deployUrl+"zxshell/"+hdSourceTargetDef.getDatabaseName()+".sh";
				String strLineSp = "\n";
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				StringBuffer sb = new StringBuffer("db2 uncatalog db "+hdSourceTargetDef.getDatabaseName());
				sb.append(strLineSp);
				sb.append("db2 uncatalog node "+hdSourceTargetDef.getDatabaseName()+strLineSp);
				sb.append("db2 catalog tcpip node "+hdSourceTargetDef.getDatabaseName()+" remote "+hdSourceTargetDef.getIpAddress()+" server "+ hdSourceTargetDef.getPortNumber() +strLineSp);
				sb.append("db2 catalog db "+hdSourceTargetDef.getDatabaseName()+" at node "+hdSourceTargetDef.getDatabaseName() +strLineSp);
				sb.append("db2 terminate" +strLineSp);
				sb.append("db2set DB2CODEPAGE=1386" +strLineSp);
				sb.append("db2 terminate" +strLineSp);
				sb.append("db2 connect to "+hdSourceTargetDef.getDatabaseName()+" user "+hdSourceTargetDef.getDatabaseUser()+" using '" +stringEncrypter.decrypt(hdSourceTargetDef.getDatabasePassword())+"'");
				File file = new File(fileNameString);
				logger.info("---------文件路径--------"+fileNameString);
				if(file.exists()){
					file.delete();
					file.createNewFile();
					logger.info("删除原有shell脚本并重建shell脚本");
				}else{
					file.createNewFile();
					logger.info("新建shell脚本");
				}
				OutputStream os = new FileOutputStream(file);
				logger.info("----------脚本命令-------------"+sb.toString());
				os.write(sb.toString().getBytes());
				os.flush();
				os.close();
				String[] cmd = { "/bin/sh", "-c", "sh "+fileNameString  };
				// 执行Shell命令
			   Process process = Runtime.getRuntime().exec(cmd);
	           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
	           String line = ""; 
	           StringBuffer resultMessage = new StringBuffer();
	           while ((line = input.readLine()) != null) {  
	        	   resultMessage.append(line);
	           }  	           
	           logger.info("返回结果 : "+resultMessage.toString());
	           input.close(); 
	           
	           if(resultMessage.toString().contains("Character conversion from the source code page")){
					String fileNameString1 = Constant.deployUrl+"zxshell/"+hdSourceTargetDef.getDatabaseName()+".sh";
					StringEncrypter stringEncrypter1 = new StringEncrypter("DESede");
					StringBuffer sb1 = new StringBuffer("db2 uncatalog db "+hdSourceTargetDef.getDatabaseName());
					sb1.append(strLineSp);
					sb1.append("db2 uncatalog node "+hdSourceTargetDef.getDatabaseName()+strLineSp);
					sb1.append("db2 catalog tcpip node "+hdSourceTargetDef.getDatabaseName()+" remote "+hdSourceTargetDef.getIpAddress()+" server "+ hdSourceTargetDef.getPortNumber() +strLineSp);
					sb1.append("db2 catalog db "+hdSourceTargetDef.getDatabaseName()+" at node "+hdSourceTargetDef.getDatabaseName() +strLineSp);
					sb1.append("db2 terminate" +strLineSp);
					sb1.append("db2set DB2CODEPAGE=819" +strLineSp);
					sb1.append("db2 terminate" +strLineSp);
					sb1.append("db2 connect to "+hdSourceTargetDef.getDatabaseName()+" user "+hdSourceTargetDef.getDatabaseUser()+" using '" +stringEncrypter.decrypt(hdSourceTargetDef.getDatabasePassword())+"'");
					File file1 = new File(fileNameString1);
					logger.info("---------文件路径--------"+fileNameString1);
					if(file1.exists()){
						file1.delete();
						file1.createNewFile();
						logger.info("删除原有shell脚本并重建shell脚本");
					}else{
						file1.createNewFile();
						logger.info("新建shell脚本");
					}
					OutputStream os1 = new FileOutputStream(file);
					logger.info("----------脚本命令-------------"+sb1.toString());
					os1.write(sb1.toString().getBytes());
					os1.flush();
					os1.close();
					String[] cmd1 = { "/bin/sh", "-c", "sh "+fileNameString1  };
					// 执行Shell命令
				   Process process1 = Runtime.getRuntime().exec(cmd1);
		           BufferedReader input1 = new BufferedReader(new InputStreamReader(process1.getInputStream()));  
		           String line1 = ""; 
		           StringBuffer resultMessage1 = new StringBuffer();
		           while ((line1 = input1.readLine()) != null) {  
		        	   resultMessage1.append(line1);
		           }  
		           logger.info("返回结果 : "+resultMessage1.toString());
		           input.close();  
	           }
			}
		}catch(Exception e){
			e.printStackTrace();
		}		
	}	
}
