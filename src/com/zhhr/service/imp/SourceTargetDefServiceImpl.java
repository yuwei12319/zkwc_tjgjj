package com.zhhr.service.imp;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

import com.core.utils.ConnectionBroker;
import com.core.utils.StringEncrypter;
import com.core.utils.StringUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hdfs.utils.HdfsBroker;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.SourceUserMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.SourceUser;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.DbLink;
import com.zhhr.vo.ScanSourceSumVo;
@Service("hdSourceTargetDefService")
public class SourceTargetDefServiceImpl implements SourceTargetDefService {

	private Logger logger = Logger.getLogger(SourceTargetDefServiceImpl.class);

	@Resource
	private SourceTargetDefMapper hdSourceTargetDefMapper;
	@Resource
	private SourceUserMapper sourceUserMapper;
	@Resource
	private TaskMapper taskMapper;
	@Resource ScanTaskMapper scanTaskMapper;

	/**
	 * 删除
	 */
	@Transactional
	public int deleteByPrimaryKey(String sourceTargetId) {
		// TODO Auto-generated method stub
		String sourceTargetIdArr [] = sourceTargetId.split(",");
		SourceTargetDef sourceTargetDef = hdSourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
		List<Task> task = taskMapper.selectTaskBySourceTargetId(sourceTargetId,sourceTargetDef.getBusinessType());
		List<ScanTask> scanTask =  scanTaskMapper.getScanTaskBySourceTargetId(sourceTargetId);
		if(task.size()!=0)return 0;
		if(scanTask.size()!=0)return 0;
		sourceUserMapper.deleteByPrimaryKey(sourceTargetId);
		return hdSourceTargetDefMapper.deleteByPrimaryKey(sourceTargetIdArr);
	}
	/**
	 * 分页DB源
	 */
	public List<SourceTargetDef> getSourceDbPage(String name,String userId) {
		name = name.trim();
		return hdSourceTargetDefMapper.getSourceDbPage(name,userId);
	}
	/**
	 * 分页文件源
	 */
	public List<SourceTargetDef> getSourceFilePage(String name,String userId) {
		name.trim();
		return hdSourceTargetDefMapper.getSourceFilePage(name,userId);
	}


	/**
	 * 分页文件源
	 */
	public List<SourceTargetDef> getSourceSftpFilePage(String name,String userId) {
		name.trim();
		return hdSourceTargetDefMapper.getSourceSftpFilePage(name,userId);
	}

	/**
	 * 分页HDFS源
	 */
	public List<SourceTargetDef> getSourceHdfsPage(String name,String userId) {
		name.trim();
		return hdSourceTargetDefMapper.getSourceHdfsPage(name,userId);
	}
	/**
	 * 分页DB目标
	 */
	public List<SourceTargetDef> getTargetDbPage(String name,String userId) {
		name.trim();
		return hdSourceTargetDefMapper.getTargetDbPage(name,userId);
	}
	/**
	 * 分页文件目标
	 */
	public List<SourceTargetDef> getTargetFilePage(String name,String userId) {
		// TODO Auto-generated method stub
		name.trim();
		return hdSourceTargetDefMapper.getTargetFilePage(name,userId);
	}

	/**
	 * 分页文件目标
	 */
	public List<SourceTargetDef> getTargetSftpFilePage(String name,String userId) {
		// TODO Auto-generated method stub
		name.trim();
		return hdSourceTargetDefMapper.getTargetSftpFilePage(name,userId);
	}
	/**
	 * 分页HDFS目标
	 */
	public List<SourceTargetDef> getTargetHdfsPage(String name,String userId) {
		name.trim();
		return hdSourceTargetDefMapper.getTargetHdfsPage(name,userId);
	}
	public int insert(SourceTargetDef record) {
		// TODO Auto-generated method stub
		return hdSourceTargetDefMapper.insert(record);
	}
	/**
	 * 修改
	 */
	@Transactional
	public int updateByPrimaryKeySelective(SourceTargetDef record) {
		// TODO Auto-generated method stub
		try {
			String sourceTargetId [] = {record.getSourceTargetId()};
			SourceTargetDef sourceTargetDef = hdSourceTargetDefMapper.selectByPrimaryKey(record.getSourceTargetId());
			/*if(!"FILE".equalsIgnoreCase(record.getMediaType())){
				List<Task> task = taskMapper.selectTaskBySourceTargetId(record.getSourceTargetId(),sourceTargetDef.getBusinessType());
				List<ScanTask> scanTask =  scanTaskMapper.getScanTaskBySourceTargetId(record.getSourceTargetId());
				if(task.size()!=0)return 0;
				if(scanTask.size()!=0)return 0;
			}*/
			hdSourceTargetDefMapper.deleteByPrimaryKey(sourceTargetId);
			if(null!=record.getFilePath()&&!"".equals(record.getFilePath())){
				String filePath = record.getFilePath();
				String endStr  =  filePath.substring(filePath.length()-1);
				if(endStr.equals("/")){

				}else{
					record.setFilePath(filePath+"/");
				}
				//if(record.getFilePath().length())
				record.setFilePath(record.getFilePath().replace("\\","/"));//碰到\直接转成/
			}
		}catch(Exception e){
			e.printStackTrace();
		}

		//如果是固定长度，自动生成扫描任务
		if("F".equalsIgnoreCase(record.getFileHeader()) && "SOURCE".equalsIgnoreCase(record.getBusinessType())){
			buildScanTask(record);
		}
		//如果是按位脱敏，自动生成扫描任务
		if("W".equalsIgnoreCase(record.getFileHeader()) && "SOURCE".equalsIgnoreCase(record.getBusinessType())){
			buildScanTask(record);
		}

		return hdSourceTargetDefMapper.insertSelective(record);
	}
	/**
	 * 添加
	 */
	@Transactional
	public int insertSelective(SourceTargetDef record) {
		// TODO Auto-generated method stub

		if(null!=record.getFilePath()&&!"".equals(record.getFilePath())){
			String filePath = record.getFilePath();
			String endStr  =  filePath.substring(filePath.length()-1);
			if(endStr.equals("/")){

			}else{
				record.setFilePath(filePath+"/");
			}
			//if(record.getFilePath().length())
			record.setFilePath(record.getFilePath().replace("\\","/"));//碰到\直接转成/
		}
		//record.setFilePath(record.getFilePath().replace("\\","/"));//碰到\直接转成/
		//如果是固定长度，自动生成扫描任务且是源的情况
		if("F".equalsIgnoreCase(record.getFileHeader()) && "SOURCE".equalsIgnoreCase(record.getBusinessType())){
			buildScanTask(record);
		}
		//如果是按位脱敏，自动生成扫描任务
		if("W".equalsIgnoreCase(record.getFileHeader()) && "SOURCE".equalsIgnoreCase(record.getBusinessType())){
			buildScanTask(record);
		}
			/*record.setSourceTargetId("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABAAAAAA"
					+"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
					+"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
					+"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
					+"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
					);*/
		int j=0;

		j = hdSourceTargetDefMapper.insertSelective(record);
		logger.info(record.getSourceTargetId()+"|filePath=:"+record.getFilePath()+"目标文件创建成功！j="+j);

		SourceUser souceUser = new SourceUser();
		//souceUser.setSourceUserId("bbb");
		souceUser.setSourceTargetId(record.getSourceTargetId());
		String uuid = UUIDUtil.getUUID();
		souceUser.setSourceUserId(uuid);
		souceUser.setUserId(record.getCreatedBy());
		souceUser.setCreatedBy(record.getCreatedBy());
		souceUser.setCreationDate(record.getCreationDate());
		souceUser.setCopy("N");
		int i= sourceUserMapper.insertSelective(souceUser);
		logger.info(uuid+"|目标文件权限创建成功！i="+i);
		return j;

	}

	private void buildScanTask(SourceTargetDef record) {
		ScanTask scanTask = new ScanTask();
		scanTask.setScanTaskId(UUIDUtil.getUUID());
		scanTask.setScanTaskName("FixLength_"+System.currentTimeMillis());
		scanTask.setSourceTargetId(record.getSourceTargetId());
		ScanTemplateMapper scanTemplateMapper = (ScanTemplateMapper)SpringUtil.getBean("scanTemplateMapper");
		List<Map<String, String>> ls = scanTemplateMapper.getTemplate();
		Map<String, String> map = ls.get(0);
		String tmpId = "";
		for (String key : map.keySet()) {
			tmpId = map.get(key);
			break ;
		}
		scanTask.setTemplateId(tmpId);
		scanTask.setConfigWay(1);
		scanTask.setScanWay(1);
		scanTask.setScanType(2);
		scanTask.setCreationDate(new Date());
		scanTask.setLastUpdateDate(new Date());
		scanTask.setCreatedBy(record.getCreatedBy());
		scanTask.setStatus(3);
		scanTask.setExecuteCount(1);
		scanTask.setScanNumber(40);
		scanTask.setScanRate(40);
		scanTask.setScanCount(100);
		scanTask.setBusinessType(1);
		scanTask.setThreadCount(1);
		scanTaskMapper.insert(scanTask);
	}
	/**
	 * 通过NAME查询
	 * @param sourceTargetId
	 * @return
	 */
	public SourceTargetDef selectByName(String name,String businessType,String mediaType,String sourceTargetId){
		return hdSourceTargetDefMapper.selectByName(name,businessType,mediaType,sourceTargetId);
	};
	/**
	 * 通过NAME、源和目标类型、介质类型查询
	 * @param sourceTargetId
	 * @return
	 */
	public SourceTargetDef selectByNameBusinessMedia(String name,String mediaType,String sourceTargetId){
		return hdSourceTargetDefMapper.selectByNameBusinessMedia(name,mediaType,sourceTargetId);
	};
	/**
	 * 通过ID查询
	 */
	public SourceTargetDef selectByPrimaryKey(String sourceTargetId) {
		// TODO Auto-generated method stub
		SourceTargetDef sourceTargetDef = hdSourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
		try {
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			if(null!=sourceTargetDef){
				if(sourceTargetDef.getDatabasePassword()!=null && !sourceTargetDef.getDatabasePassword().isEmpty()){
					sourceTargetDef.setDatabasePassword(stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword()));
				}
			}else{
				return null;
			}

		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return sourceTargetDef;
	}
	/**
	 * 检索授权用户
	 */
	public List<Users> selectWarrantUser(String sourceId) {
		// TODO Auto-generated method stub
		return hdSourceTargetDefMapper.selectWarrantUser(sourceId);
	}

	/**
	 * 测试连接
	 */
	public DbLink linkDataPool(SourceTargetDef hdSouceTargetDef) {
		DbLink  dbLink = new  DbLink();
		Connection conn=null;
		ConnectionBroker connectionBroker =new ConnectionBroker();
		try{
			// TODO Auto-generated method stub
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			hdSouceTargetDef.setDatabasePassword(stringEncrypter.encrypt(hdSouceTargetDef.getDatabasePassword()));
			conn = connectionBroker.makeConnection(hdSouceTargetDef, "");
			if(conn==null){
				dbLink.setCode("01");
				dbLink.setMessage("暂不支持该数据库连接!");
			}else{
				dbLink.setCode("00");
				dbLink.setMessage("连接成功!");
			}
		}catch(Exception e){
			logger.error("连接异常:"+e.getMessage());
			e.printStackTrace();
			dbLink.setCode("01");
			dbLink.setMessage("连接失败: "+e.getMessage().replace("<","").replace(">",""));
		}finally{
			connectionBroker.dropConnection(conn);
		}
		return dbLink;
	}

	/**
	 * 测试连接文件
	 * @return
	 */
	public  DbLink linkFtpOrNas(SourceTargetDef hdSouceTargetDef){
		DbLink  dbLink = new  DbLink();
		try{

			if("FILE".equals(hdSouceTargetDef.getMediaType())){
				File file = new File(hdSouceTargetDef.getFilePath());
				if(!file.exists()){
					dbLink.setCode("01");
					dbLink.setMessage("连接失败： 路径错误!"+hdSouceTargetDef.getFilePath());
				}else{
					dbLink.setCode("00");
					dbLink.setMessage("连接成功!");
				}
			} else if ("SFTP".equals(hdSouceTargetDef.getMediaType())) {

				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				hdSouceTargetDef.setDatabasePassword(stringEncrypter.encrypt(hdSouceTargetDef.getDatabasePassword()));
				SftpFile sftpFile = new SftpFile();
				try {

					sftpFile.setHost(hdSouceTargetDef.getIpAddress());
					// pass = stringEncrypter.decrypt(pass);
					sftpFile.setPasswd(stringEncrypter.decrypt(hdSouceTargetDef.getDatabasePassword()));
					sftpFile.setPort(hdSouceTargetDef.getPortNumber());
					sftpFile.setUser(hdSouceTargetDef.getDatabaseUser());

					sftpFile = SftpFileUtil.getSftpFile(sftpFile);// 获取channel
					sftpFile.getChannel().cd(hdSouceTargetDef.getFilePath());
					dbLink.setCode("00");
					dbLink.setMessage("连接成功!");
				} catch (Exception e) {
					logger.error("sftp链接异常：host:"+hdSouceTargetDef.getIpAddress()+",port:"+hdSouceTargetDef.getPortNumber()
							+",user:"+hdSouceTargetDef.getDatabaseUser()+",passwd:"+stringEncrypter.decrypt(hdSouceTargetDef.getDatabasePassword()));
					e.printStackTrace();
					dbLink.setCode("01");
					dbLink.setMessage("连接失败: " + e.getMessage());
				} finally {
					SftpFileUtil.closeChannel(sftpFile);
				}

			}


		}catch(Exception e){
			e.printStackTrace();
			dbLink.setCode("01");
			dbLink.setMessage("连接失败: "+e.getMessage());
		}
		return dbLink;
	};

	/**
	 * 测试连接HDFS
	 */
	public DbLink linkHdfs(SourceTargetDef hdSouceTargetDef) {
		DbLink  dbLink = new  DbLink();
		try{
			HdfsBroker hdfsBroker = new HdfsBroker();
//			boolean flag = hdfsBroker.testConnection(hdSouceTargetDef.getIpAddress(), hdSouceTargetDef.getPortNumber().toString(), hdSouceTargetDef.getFilePath());
			String flag = hdfsBroker.testConnection(hdSouceTargetDef.getIpAddress(), hdSouceTargetDef.getPortNumber().toString(), hdSouceTargetDef.getFilePath());
			if(flag.trim().length()==0){
				dbLink.setCode("00");
				dbLink.setMessage("连接成功");
			}else {
				dbLink.setCode("01");
				dbLink.setMessage("连接失败: "+flag);
			}
		}catch(Exception e){
			dbLink.setCode("01");
			dbLink.setMessage("连接失败: "+e.getMessage());
		}
		return dbLink;
	}


	public List<SourceTargetDef> getSourceTarget() {
		// TODO Auto-generated method stub
		return hdSourceTargetDefMapper.getSourceTarget();
	}

	/**
	 * 获取描述为OLD源
	 * @param userId
	 * @return
	 */
	public List<Map<String, String>> getOldSourceList(String userId){
		return hdSourceTargetDefMapper.getOldSourceList(userId);
	};
	/*
	 * lgw
	 * 根据scanTaskId查询数据源与目标定义表中的数据
	 */
	@Override
	public SourceTargetDef getSourceTargetDefData(String scanTaskId) {

		return hdSourceTargetDefMapper.getSourceTargetDefData(scanTaskId);
	}

	//获取所有文件源
	@Override
	public List<SourceTargetDef> getFileSource(String userId) {
		return hdSourceTargetDefMapper.getFileSource(userId);
	}


	@Override
	public List<Map<String, Object>> spaceView(String sourceTargetId) {
		Connection conn = null;
		Statement st = null;
		ResultSet rs = null;
		try{
			ConnectionBroker cb = new ConnectionBroker();
			conn = cb.makeOracleConnection(sourceTargetId);
			StringBuffer sb = new StringBuffer();
			sb.append("select a.tablespace_name TBSNAME,a.bytes/1024/1024 TOTALSIZE,");
			sb.append("(a.bytes-b.bytes)/1024/1024 USEDSIZE,b.bytes/1024/1024 FREESIZE from ");
			sb.append("(select tablespace_name,sum(bytes) bytes from dba_data_files group by tablespace_name) a,");
			sb.append("(select tablespace_name,sum(bytes) bytes,max (bytes) largest from dba_free_space group by tablespace_name)b ");
			sb.append("where a.tablespace_name=b.tablespace_name and a.tablespace_name in (select TABLESPACE_NAME from dba_tablespaces   where contents !='TEMPORARY' and status='ONLINE' and contents !='UNDO') ");
			sb.append("order by ((a.bytes-b.bytes)/a.bytes) desc");
			List<Map<String,Object>> list = new ArrayList<Map<String,Object>>();
			st=conn.createStatement();
			rs=st.executeQuery(sb.toString());
			DecimalFormat df= new DecimalFormat("######0.00");
			while(rs.next()){
				Map<String,Object> map = new HashMap<String, Object>();
				String tsTotal = rs.getString("TOTALSIZE");
				String tsUsed = rs.getString("USEDSIZE");
				String tsFree = rs.getString("FREESIZE");
				String rate = (Long.parseLong(tsUsed.split("\\.")[0])*100.0/Long.parseLong(tsTotal.split("\\.")[0]))+"";
				tsFree = df.format(Double.parseDouble(tsFree)).toString();
				tsUsed = df.format(Double.parseDouble(tsUsed)).toString();
				tsTotal = df.format(Double.parseDouble(tsTotal)).toString();
				rate = df.format(Double.parseDouble(rate)).toString();
				map.put("tsName", rs.getString("TBSNAME"));
				map.put("tsTotal", tsTotal);
				map.put("tsUsed", tsUsed);
				map.put("tsFree", tsFree);
				map.put("tsRate", rate);
				list.add(map);
			}
			return list;
		}catch (Exception e) {
			e.printStackTrace();
			return null;
		}finally{
			try {
				if(null!=rs){
					rs.close();
					rs=null;
				}
				if(null!=st){
					st.close();
					st=null;
				}
				if(null!=conn){
					conn.close();
					conn=null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public ScanSourceSumVo  getScanSourceSumVo(String userId){

		ScanSourceSumVo scanSourceSumVo = new ScanSourceSumVo();

		long startTime = System.currentTimeMillis();
		System.out.println("统计开始------");

		SourceTargetDefMapper hdSourceTargetDefMapper=(SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");

		//List<SourceTargetDef> DBSourceDefList = hdSourceTargetDefMapper.selectDBSourceDef();

		//List<SourceTargetDef> FileSourceDefList = hdSourceTargetDefMapper.selectFileSourceDef();

		//List<SourceTargetDef> BigDBSourceDefList = hdSourceTargetDefMapper.selectBigDBSourceDef();

		int dbCount = hdSourceTargetDefMapper.selectDBSourceDefCount(userId);

		int fileCount = hdSourceTargetDefMapper.selectFileSourceDefCount(userId);

		int bigdbCount = hdSourceTargetDefMapper.selectBigDBSourceDefCount(userId);

		/**
		 *  select media_type,data_base from hd_source_target_def
		 *  DB     HIVE      大数据
		 *  HDFS   null      大数据
		 *  DB     DB2                   数据库
		 *  FILE   null      文件
		 *  SFTP   null      文件
		 */
		scanSourceSumVo.setBigDBSum(bigdbCount);
		scanSourceSumVo.setDBSum(dbCount);
		scanSourceSumVo.setFileSum(fileCount);
		// scanSourceSumVo.setMaskingSum(40);

		long endTime = System.currentTimeMillis();
		System.out.println("统计结束------"+(endTime-startTime)/1000+"秒！");
		return scanSourceSumVo;

	}


	public List<SourceTargetDef> getSourcePage(String name,String userId){
		name = name.trim();

		List<SourceTargetDef> sourceList = hdSourceTargetDefMapper.getSourcePage(name,userId);

		List sourceListNew = new ArrayList<SourceTargetDef>();

		if(null != sourceList && sourceList.size()>=1){

			for(SourceTargetDef SourceTargetDef : sourceList){
				String ipAddress = SourceTargetDef.getIpAddress();
				if(null == ipAddress || "".equals(ipAddress.trim())){
					SourceTargetDef.setIpAddress("12*****.1");
				}else{
					String newIpAddress = StringUtils.newIp(ipAddress);
					SourceTargetDef.setIpAddress(newIpAddress);
				}

				sourceListNew.add(SourceTargetDef);
			}
		}

		return sourceListNew;
	}


	/**
	 * 通过系统三位简称查询
	 * @param systemId
	 * @return
	 */
	public SourceTargetDef selectBySystemId(String systemId,String businessType,String mediaType,String sourceTargetId){
		return hdSourceTargetDefMapper.selectBySystemIdAndPrimaryKey(systemId, businessType, mediaType, sourceTargetId);

	};

	/*
	 *//**
	 * 通过任务ID查询源信息
	 *//*
public SourceTargetDef getSourceByTaskId(String taskId) {

		return hdSourceTargetDefMapper.getsource
	}*/

	public String autoAddFileTarget(AutoDsdSourceTask dsdSourceTask,AutoDsdTask AutoDsdTask
			,Users user,String targetName,String sourceTargetId){
		SourceTargetDef hdSourceTargetDef = new SourceTargetDef();
		hdSourceTargetDef.setName(targetName);
		hdSourceTargetDef.setFileCharset(dsdSourceTask.getFileCharset());
		hdSourceTargetDef.setMediaType("FILE");
		hdSourceTargetDef.setBusinessType("TARGET");
		hdSourceTargetDef.setFileHeader("T");
		hdSourceTargetDef.setIsEncrypt("N");
		hdSourceTargetDef.setFilePath(dsdSourceTask.getFilePath());
		hdSourceTargetDef.setFileSeparator(dsdSourceTask.getFileSeparator());
		hdSourceTargetDef.setFileSuffix(dsdSourceTask.getFileSuffix());
		hdSourceTargetDef.setDescription(AutoDsdTask.getDsdCode()+"_"+dsdSourceTask.getSysCode());
		//测试连接FILE
		DbLink dbLink = linkFtpOrNas(hdSourceTargetDef);
		if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
			//return dbLink.toString();
			return dbLink.getMessage();
			//throw new Exception(dbLink.getMessage());
		}
		hdSourceTargetDef.setSourceTargetId(sourceTargetId);
		hdSourceTargetDef.setCreatedBy(user.getUserId());
		hdSourceTargetDef.setLastUpdatedBy(user.getUserId());
		Date date = new Date();
		hdSourceTargetDef.setCreationDate(date);
		hdSourceTargetDef.setLastUpdateDate(date);

		SourceTargetDef hstd = selectByNameBusinessMedia(hdSourceTargetDef.getName(),
				hdSourceTargetDef.getMediaType(),hdSourceTargetDef.getSourceTargetId());
		if(hstd!=null){
			logger.info("TargetDefName=:"+hdSourceTargetDef.getName()+"SourceTargetId=:"+hdSourceTargetDef.getSourceTargetId()+"名称已经存在！");
			return "名称已经存在！";
		}
		int flag = insertSelective(hdSourceTargetDef);
		if(1==flag){
			logger.info("TargetDefName=:"+hdSourceTargetDef.getName()+"SourceTargetId=:"+hdSourceTargetDef.getSourceTargetId()+"增加成功！");
			return "增加成功";
		}
		else{
			logger.error("TargetDefName=:"+hdSourceTargetDef.getName()+"SourceTargetId=:"+hdSourceTargetDef.getSourceTargetId()+"增加失败！");
			return "增加失败";

		}

	}


}
