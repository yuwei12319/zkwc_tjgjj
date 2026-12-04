package plugin.mask;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UnsupportedEncodingException;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Map.Entry;

import org.apache.log4j.Logger;

import plugin.util.Constant;
import plugin.util.FileUtil;

import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

import beans.JavaClassReaderInterface;

/**
 * @author yuwei
 *excle文件脱敏线程
 *Jan 2, 2017 3:44:59 PM
 */
@SuppressWarnings({"unused","rawtypes"})
public class ZxFileToFileThread implements Runnable{

	private static Logger logger = Logger.getLogger(ZxFileToFileThread.class);  
	
	private Task task = null;
	
	private ThreadPool pool =null;
	
	private Users users = null;//用户信息
	
	private SourceTargetDef sourceDef = null;//源信息
	
	private SourceTargetDef targetDef = null;//目标信息
	
	
	String fileHeader;//文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
//	String fileSuffix;//文件后缀
	String fileSeparator;//文件分隔符
	int thread_num;//线程数
	String sourceFilePath;//源文件全路径
	String targetId;//目标ID
//	String selectSql;//查询sql
//	String insertSql;//插入sql
	String strFileCharacter;
	String fileName;
	String cols;//列信息
	
	long submitRate = 10000L;//提交数
	
	int truncateTag;//清空目标标识[清除目标：1清除；2不清除]
	
	String rulesPath = null;//算法路径
	String interfaceUrl = null;//接口类路径
	
	String table_id = null;//表id
	
	String target_fileSeparator = null;//目标文件分隔符
	
	String fileSuffix = null;//源文件后缀
	String target_fileSuffix = null;//目标文件后缀
	
	TableTask tableTask =null;
	
	
	/**
	 * 
	 * @param thread_num 线程数
	 * @param sourceFilePath源文件全路径
	 * @param targetId目标ID
	 * @param selectSql查询sql
	 * @param insertSql插入sql
	 * @param fileHeader文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSeparator文件分隔符
	 * @param strFileCharacter文件字符集
	 * @param fileName文件名称
	 * @param rulesPath 算法目录
	 * @param rulesMap  敏感信息-算法<敏感信息id,算法名称>
	 * @param maskColsList脱敏列list
	 */	
	
	public ZxFileToFileThread(int thread_num,String sourceFilePath,
			String fileName,String cols,SourceTargetDef sourceDef,
			SourceTargetDef targetDef,Users users,Task task,
			String rulesPath,String interfaceUrl,
			String table_id,ThreadPool pool,TableTask tableTask
			){
		
		this.thread_num = thread_num;
		this.sourceFilePath  = sourceFilePath;
		this.targetId = task.getTargetId();
	//	this.selectSql = selectSql;
	//	this.insertSql = insertSql;
		this.fileHeader = sourceDef.getFileHeader();
		this.fileSeparator = sourceDef.getFileSeparator();
		this.fileSuffix = sourceDef.getFileSuffix();
		this.target_fileSeparator = targetDef.getFileSeparator();
		this.strFileCharacter = sourceDef.getFileCharset();
		this.fileName = fileName;
		this.truncateTag = task.getTruncatetgtdata();
		this.cols = cols;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.task = task;
		this.rulesPath = rulesPath;
		this.interfaceUrl = interfaceUrl;
		this.table_id = table_id;
		this.pool =  pool ;
		this.target_fileSuffix = targetDef.getFileSuffix();
		this.tableTask = tableTask;
		this.submitRate =tableTask.getSubmitNumber();
	}
	
	@Override
	public void run() {
		
		
		RetMsg  retMsg = new RetMsg();//返回信息
		String tarFilePath = this.targetDef.getFilePath();
		String filePath = tableTask.getTableName();
		String fileName1=filePath.substring(filePath.lastIndexOf("/")+1);
		String tarUrl=tarFilePath+fileName1;
		logger.info("mubiaowenj:"+tarUrl);
		if(FileUtil.isSourceExist(tarUrl)){
			logger.info("目标文件已存在! 跳过此文件! tarUrl= "+tarUrl);
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("脱敏完成");
			
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			this.updateTaleHis(tableTask, task);
			logger.info(this.sourceFilePath+"线程"+this.thread_num+"结束!");
			return;
		}
		Helper helper = new Helper();//帮助类
		this.tableTask.setStartDate(null);
		
		String skipDirtyData = this.tableTask.getSkipDirtyData();//是否跳过脏数据
		
		logger.info(this.sourceFilePath+"线程"+this.thread_num+"启动!脏数据是否开启::"+skipDirtyData);
		logger.info("算法rulesPath=:"+this.rulesPath+"||接口interfaceUrl=:"+this.interfaceUrl);
		
		this.fileSeparator = FileUtils.getFileSeparator(this.fileSeparator);//获取源分隔符,特殊处理下.
		
		this.target_fileSeparator = FileUtils.getFileSeparator(this.target_fileSeparator);//获取目标分割符,特殊处理下
		
		String target_file_path = StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
		
		TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
		TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
		TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		
		MaskingInfo maskingInfo = null;//算法信息
		
		try {
			maskingInfo = helper.getRuleAssigns(this.rulesPath,this.interfaceUrl,this.table_id);//获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			this.updateTaleHis(tableTask, task);
			return ;
		}
		
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		
		if(!"0000".equals(retCode)){
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error(this.sourceFilePath+"线程"+this.thread_num+"获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			this.updateTaleHis(tableTask, task);
			return;
		}
		
		List colNames = (List)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		 String cols= "";//列信息
			
		//有列名   按文件中的列信息获取
		  try {
//			cols =  FileUtils.getfileColsByPath(this.sourceFilePath,this.fileHeader, this.fileSuffix, this.strFileCharacter, this.fileSeparator);
		
			  cols = colNames.toString();
			  cols = cols.replaceAll("\\[", "").replaceAll("\\]", "");
			  logger.debug(">>cols>>::"+cols);
		} catch (Exception e) {
			 logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
			 retMsg.setRetCode("9982");
			 retMsg.setRetMessage("获取列信息异常:"+e.getMessage());
			 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			 this.updateTaleHis(tableTask, task);
			return;
		}
		  
		  if(null==cols || cols.trim().length()<=0){
			  logger.info(this.sourceFilePath+"线程"+this.thread_num+"retCode=0001;retMessage=导入完成,文件内容为空!");
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				return;
		  }
			
		  plugin.util.Helper helper2 = new plugin.util.Helper();//帮助类
		  Map<String, JavaClassReaderInterface> jcm = null;
		  try {
			jcm = helper2.getRuleAssigns(this.rulesPath,this.interfaceUrl);
		  } catch (IOException e1) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e1.getMessage());
			logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9972;retMessage"+"获取算法信息异常:"+e1.getMessage());
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			this.updateTaleHis(tableTask, task);
			return ;
			
		}

		  //=-=======================获取文件数据===========end===========
		  int cacheSize = 0;
		  
		  String strCacheSize = ParamUtil.getParamValue("CACHESIZE");
		  
		  if(null!=strCacheSize || "".equals(strCacheSize)){
			  cacheSize=200;
		  }
		  
		  cacheSize = Integer.parseInt(strCacheSize);
		  long kLength=0L;
		 
			try {
				
				kLength = processOdsFileEncrypt(cacheSize,jcm);
				System.out.println("目标数量："+kLength);
			  retMsg.setRetCode("0000");
			  retMsg.setRetMessage("脱敏完成");
			  
			   Integer zxFileCount = Constant.zxTmFileCount.get(this.task.getId());
			  if(zxFileCount!=null){
				  Constant.zxTmFileCount.put(this.task.getId(), (zxFileCount+1));
			  }else{
				  Constant.zxTmFileCount.put(this.task.getId(), 1);
			  }
			} catch (Exception e) {
				e.printStackTrace();
				logger.error(this.sourceFilePath+"线程"+this.thread_num+"文件脱敏异常"+e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  
			}finally{
				
				this.tableTask.setTargetCount(kLength);
				this.tableTask.setSourceCount(kLength);
				TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
				TableTask tableTask = tableTaskMapper.selectByPrimaryKey(this.tableTask.getTableId());
				this.tableTask.setTableHisId(tableTask.getTableHisId());
				updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				this.updateTaleHis(tableTask, task);
				logger.info(this.sourceFilePath+"线程"+this.thread_num+"结束!");
				
			}
		
	}
	
	
	private int processOdsFileEncrypt(int cacheSize,Map<String, JavaClassReaderInterface> jcm) throws Exception {
			int kLength = 0;
			// 查询脱敏任务所需数据
			String sqlstring = "";
			//判断文件名字是否全名,返回文件全名
			String fileUrl = this.sourceFilePath.substring(0,this.sourceFilePath.lastIndexOf("/"));
			this.fileName=FileUtil.sourceFile(fileUrl,this.fileName);
			String sourceUrl=fileUrl+"/"+this.fileName;
			
			if(!FileUtil.isSourceExist(sourceUrl)){
				logger.error("ZxFileToFileThread.java:run() 文件不存在======="+sourceUrl);
				return 0;
			}
			
			logger.info("ZxFileToFileThread.java:run() 要脱敏的原文件名是===:"+sourceUrl);
			//this.fileSeparator = FileUtils.getFileSeparator(this.fileSeparator);//获取源分隔符,特殊处理下.
			
			//this.target_fileSeparator = FileUtils.getFileSeparator(this.target_fileSeparator);//获取目标分割符,特殊处理下
			
			String target_file_path = StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
			String targetFileName = null;
			if(targetFileName==null||"null".equalsIgnoreCase(targetFileName)){//如果脱敏后文件名为空,则为原文件名
				targetFileName=this.fileName;
			}
			String separator = this.fileSeparator;

			// 判断目标路径是否存在,不存在则创建
			String target = isTargetUrlExist(target_file_path, targetFileName);
			
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
			List<TableColumnsTask> list = tctm.getColumnTask(this.table_id);
			String attr = "";
			for(int i=0;i< list.size();i++){
				TableColumnsTask columnsTask = list.get(i);
				if("MASKING".equalsIgnoreCase(columnsTask.getBussineType())){
					
					 attr = columnsTask.getAttribute1();
					 break ;
				}
			}
			
			String fileId = attr.split(",")[2];
			// 读取要脱敏的列及脱敏规则
			sqlstring = "select DATA_INDEX,DATA_RULE FROM ZX_RULE WHERE FILE_ID='"
					+ fileId + "' AND DATA_RULE IS NOT NULL ORDER BY DATA_RULE";
			
			ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper)SpringUtil.getBean("zxBaseInfoMapper");
			List<Map<String,String>> listMap = zxBaseInfoMapper.selectBySql(sqlstring);
	
			Map<String, String> map = new LinkedHashMap<String, String>();
			for(int i=0;i<listMap.size();i++){
				String dataIndex= listMap.get(i).get("DATA_INDEX");
				String dataRule= listMap.get(i).get("DATA_RULE");
				int index = Constant.getZxIndex(dataRule.trim());
				map.put(dataIndex, Constant.zxSfName[index]);
			
			}
			logger.info("ZxFileToFileThread.java:run() 读取脱敏列及脱敏规则已完成 ");
			//读取要脱敏的列和脱敏依赖字段
			sqlstring = "select DATA_INDEX,DATA_ELSE FROM ZX_RULE WHERE FILE_ID='"
				+ fileId + "' AND DATA_ELSE IS NOT NULL";
			listMap = zxBaseInfoMapper.selectBySql(sqlstring);
			Map<String, String> dataElseMap= new HashMap<String, String>();
			for(int i=0;i<listMap.size();i++){
				String dataIndex= listMap.get(i).get("DATA_INDEX");
				String dataElse= listMap.get(i).get("DATA_ELSE");
				dataElseMap.put(dataIndex, dataElse);
			
			}
			logger.info("ZxFileToFileThread.java:run() 读取要脱敏的列和脱敏依赖字段已完成,开始执行脱敏 ");
			
			//this.strFileCharacter = "UTF-8";
			
			// 读取文件
			int bufferSize = cacheSize * 1024 * 1024;// 设读取文件的缓存为20MB

			long count;
			FileInputStream fileInputStream = new FileInputStream(new File(sourceUrl));
			BufferedInputStream bufferedInputStream = new BufferedInputStream(
					fileInputStream);
			InputStreamReader inputStreamReader = new InputStreamReader(
					bufferedInputStream, this.strFileCharacter);
			BufferedReader input = new BufferedReader(inputStreamReader,
					bufferSize);
			
			
			
			BufferedWriter output = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(target,true),this.strFileCharacter));
			count = 0L;
			long perSplitLines = 10000;// 定义一个行数,每到这个行数写出
			String line = null;
			JavaClassReaderInterface model = null;// (JavaClassReaderInterface)factory.loadClassByName2("MODELNAMESMAP");
			StringBuffer sb = new StringBuffer();
			try {
				while (true) {
					
					// 逐行读取，逐行输出
					for (long lineCounter = 0; lineCounter < perSplitLines
							&& (line = input.readLine()) != null; ++lineCounter) {
						
						if(!line.contains(separator)){
							//System.out.println(sourceUrl+":第"+count+"行:"+line+":"+"分隔符不存在,无法进行脱敏");
							//EDMSUtils.logMessages(this.uLogger,"[ZxFileToFile.java]: 分隔符不存在,无法进行脱敏");
							sb.append(line);
							sb.append("\r\n");
							output.append(sb.toString());
							sb.delete(0, sb.length());// 清空stringbuffer
							continue;
							//throw new RuntimeException("分隔符不存在,无法进行脱敏");//只校验第一行分隔符是否存在
						}
						kLength++;
						count++;
						String[] split = (line+" ").split(separator);
						// 要脱敏的字段
						for (int i = 0; i < split.length; i++) {// 根据索引查找要脱敏的字段
							if(i==split.length-1){
								split[i]=split[i].substring(0, split[i].length()-1);
							}
							for (Entry<String, String> entry : map.entrySet()) {// 遍历带有索引和脱敏算法的map
								if ((i + 1 + "").equals(entry.getKey())) {// 要脱敏的字段
									String className = entry.getValue();
									String dataElse=dataElseMap.get(entry.getKey());
									
									if(Constant.zxSfName[8].equals(className)||Constant.zxSfName[9].equals(className)){//判断是否为依赖脱敏
										if("null".equalsIgnoreCase(dataElse)||null==dataElse){
											logger.error("ZxFileToFileThread.java:run() 进行依赖脱敏,没有对应的表达式. ");
											continue;//如果没有依赖字段,不进行脱敏.
										}else{
											//处理dataElse
											String[] dataElses = dataElse.split("#");
											
											if(Constant.zxSfName[8].equals(className)){//4#{01:21}#
												if(split.length < Integer.parseInt(dataElses[0])){
													sb.append(split[i]);
													continue;
												}
												//根据依赖字段更改算法
												className=changeClass(split,dataElses,this.fileName);
												if(className==null){
													continue;
												}
											}else if(Constant.zxSfName[9].equals(className)){//2:3#{01}#
												//logger.debug("2:3#{101}#格式依赖脱敏执行");
												//直接截取已经脱敏的数据
												String data=subData(dataElses,split);
												if(data!=null)split[i]=data;
												continue;
											}
										}
										
									}
									className = className.split("\\.")[0];
									model = jcm.get(className);
									if (null == model) {
										System.out.println("加载["+className+"]算法失败");
										logger.info("ZxFileToFileThread.java:run() 加载算法失败 ");
									}
									//System.out.println(split[i]+"==="+model.encrypt(split[i]));
									split[i] = model.encrypt(split[i]);
								}
							}
							sb.append(split[i]).append(separator);
						}
						sb.deleteCharAt(sb.length()-1);
						sb.append("\r\n");
						output.append(sb.toString());
						sb.delete(0, sb.length());// 清空stringbuffer
					}
					output.flush();
					if (line==null)
						break;
				}
			} catch (Exception e) {
				System.out.println("******************:"+line.replaceAll(separator, changeSeparatorToString("0x7F5E")));
				e.printStackTrace();
				throw new RuntimeException("分隔符不存在,无法进行脱敏");
			} finally {
				input.close();
				input = null;
				inputStreamReader.close();
				inputStreamReader=null;
				bufferedInputStream.close();
				bufferedInputStream=null;
				fileInputStream.close();
				fileInputStream=null;
				output.close();
				output = null;
			}
		return kLength;
	}

	/**
	 * 更新表任务状态
	 * @param retMsg
	 */
	private void updateTableTaskStatus(RetMsg retMsg,TableTask tableTask){
		Helper helper = new Helper();
		 String retCode = retMsg.getRetCode();
		 String retMessage = retMsg.getRetMessage();
		 if(null!= retCode && (retCode.equals("0000") || retCode.equals("0001"))){
				tableTask.setStatus(4);
		 }else{
			 tableTask.setStatus(5);
		 }
		 logger.debug(tableTask.getTableName()+"|||tableTask.getStartDate()==:"+tableTask.getStartDate());
	  	tableTask.setRetmessage(retCode+";"+retMessage);
	  	tableTask.setEndDate(new Date());
		
		helper.updateTableTask(tableTask);//更新表状态
	}
	
	
	// 判断目标文件是否存在,不存在则创建
	private String isTargetUrlExist(String targetUrl, String targetFileName) {
		try {
			String target = targetUrl + "/" + targetFileName;
			File url = new File(targetUrl);
			File file = new File(target);
			// 文件存在,删除原文件,生成新文件准备脱敏
			if (file.exists()) {
				boolean result = file.delete();// 判断是否删除完毕
				if (!result) {

					System.gc();// 系统进行资源强制回收

					file.delete();

				}
			}
			// 路径不存在
			if (!url.exists()) {
				url.mkdirs();
			}
			file.createNewFile();
			return target;
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return null;
	}
	
	/**直接截取已经脱敏的数据(目前只针对身份证)
	 * @param dataElses 依赖脱敏的数组
	 * @param split 每行数据
	 * @return
	 */
	private String subData(String[] dataElses, String[] split) {
		String[] data = dataElses[0].split(":");
		String type = split[Integer.parseInt(data[0])-1];
		//System.out.println(type);
		String value=split[Integer.parseInt(data[1])-1];
		if(type.equals(Constant.zxElseType[0]) || type.equals(Constant.zxSpecialType[0])){
			//logger.debug(MsConstant.zxElseType[0]);
			if(value.length()==18){
				value = value.substring(6,14);//18位身份证
				//logger.debug(value);
				return value;
			}else{
				value=value.substring(6,12);//15位身份证
				value="19"+value;
				return value;
			}
		}
		return null;
	}
	
	
	/**依赖脱敏修改算法
	 * @param split 每行数据
	 * @param dataElses 依赖脱敏的字段的数组
	 * @param tablename 特殊处理的表名
	 * @return 算法文件名称
	 */
	private String changeClass(String[] split, String[] dataElses,String tablename) {
		//4#{01:21}#   -----dataElses
			int index2 = Integer.parseInt(dataElses[0]);
			String arg = split[index2-1]; //202或者101
			arg = arg.trim();
			int flag = 100;
			String className = "";
			//System.out.println("================="+tablename+"================================");
			if(Constant.zxSpecialTables.contains(tablename)){
				flag = Constant.getZxSpecialTypeIndex(arg);//arg=10
			}else{
				/*********************依赖脱敏获取messages.properties算法*************************/
				try {		
					Properties pps = new Properties();
					pps.load(this.getClass().getResourceAsStream("/plugin/util/messages.properties"));
					String Elsesf = pps.getProperty("sf");
					String[] split2 = Elsesf.split("#");
					for(int i=0;i<split2.length;i++){
						String numAndsf = split2[i];
						String[] split3 = numAndsf.split(",");
						if(arg.equals(split3[0])){
							className = split3[1];
							break;
						}else{
							className = "NUMCHR90";
						}
					}
				} catch (IOException e) {
					logger.info("ZxFileToFileThread.java 读取message.properties异常!");
					e.printStackTrace();
				}
				//flag = Constant.getZxElseIndex(arg);
				return className;
			}
			String data = dataElses[1].replace("{", "");
			data=data.replace("}", "");
			String[] datas = data.split(":");
			for (int i = 0; i < datas.length; i++) {
				if(flag!=100 && arg.equals(datas[i])){
					//获取对应的算法
					//String className;
					if(Constant.zxSpecialTables.contains(tablename)){
						className = Constant.zxSpecialValue[flag];
						return className;
					}
					//className = Constant.zxElseClass[flag];
					return className;
				}else if(flag==100){//等于100则是没有对应的算法
					return null;
				}
			}
			return null;
	}
	
	// 将16进制转为字符串
	private String changeSeparatorToString(String separator) {
		// 正则表达式验证是否是十六进制
		boolean b1 = separator.startsWith("0x");
		boolean b2 = separator.startsWith("0X");
		if (!(b1||b2)) {
			return separator;
		}
		separator = separator.substring(2);
		// 是16进制
		byte[] baKeyword = new byte[separator.length()/2];
		  for(int i = 0; i < baKeyword.length; i++)
		  {
		   try
		   {
		   	baKeyword[i] = (byte)(0xff & Integer.parseInt(separator.substring(i*2, i*2+2),16));
		   }
		   catch(Exception e)
		   {
		   	e.printStackTrace();
		   }
		  }
		  
		 try 
		 {
			 separator = new String(baKeyword, "utf-8");//UTF-16le:Not
		 } 
		 catch (Exception e1) 
		 {
		 	e1.printStackTrace();
		 } 
		 return separator;
	}

	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(TableTask tableTask, Task task){
		try{
			TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
			TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			Task ts = tm.selectByPrimaryKey(task.getId());
			TaskHis th = new TaskHis();
			th.setId(ts.getTaskHisId());
			TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
			TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
			sth.setId(tt.getTableHisId());
			TaskHisUtil.update(sth);
		}catch(Exception e){
			e.printStackTrace();
		}
	}	
}
