package plugin.pretreatment; 

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.AbstractFileToFilePretreat;
import com.core.pretreatment.PreTaskHis;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

public class ZxFilePretreat extends AbstractFileToFilePretreat {
	
	Logger logger = Logger.getLogger(ZxFilePretreat.class);
	Task task = null;
	ThreadPool pool = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	List<ScanResultsBean> scanResList = null;
	
	public ZxFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.scanResList = scanResList;
	}
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unchecked")
	public void run(){
		
		Long startTime = System.currentTimeMillis();
		
		logger.info(this.task.getTaskName()+"预处理开始!");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		ScanResultsMapper scanResultsMapper = (ScanResultsMapper)SpringUtil.getBean("scanResultsMapper");
		
		
		String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
		
		//Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
		
		  /*this.task.setStartDate(new Date());
		  this.task.setEndDate(null);
		  tm.updateByPrimaryKeySelective(this.task);*/
		  
		  TaskManager.updateNullTaskEndDate(this.task.getId());
		  TaskManager.updateNullTaskStartDate(this.task.getId());
		//记录预处理开始时间
	    TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		  
		String source_fileCharset = this.sourceDef.getFileCharset();//字符集
		String source_fileHeader = this.sourceDef.getFileHeader();//文件头
		String zxTaskId = this.sourceDef.getAttribute1();//文件头
		String source_filesPath =  StringUtils.getNewFilePath(this.sourceDef.getFilePath());//文件路径
		String source_fileSeparator = this.sourceDef.getFileSeparator();//文件分割符
		source_fileSeparator = ",";
		String source_fileSuffix = this.sourceDef.getFileSuffix();//文件后缀
		
		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
		
	//	String target_fileCharset = this.targetDef.getFileCharset();//字符集
	//	String target_fileHeader = this.targetDef.getFileHeader();//文件头
		String target_filesPath = this.targetDef.getFilePath();//文件路径
	//	String target_fileSeparator = this.targetDef.getFileSeparator();//文件分割符
	//	String target_fileSuffix = this.targetDef.getFileSuffix();//文件后缀
//		logger.info(">>scanResList.size==:"+scanResList.size());
		String scanTaskIdString = scanResList.get(0).getScanTaskId();
		
//		logger.info(">>scanTaskIdString==:"+scanTaskIdString);
		
		List tempList = null;
		try{
			tempList = FileUtils.getfileNameListByPath(source_filesPath,source_fileHeader,source_fileSuffix);	
		}catch(Exception e){
			this.task.setRetmessage(StringUtils.getRetMessage(e.getMessage(), 50));
			 this.task.setStatus(10);
			  this.task.setEndDate(new Date());
			  tm.updateByPrimaryKeySelective(this.task);
			  return ;
		}
		
		if(null==tempList || tempList.size()<1){
			 this.task.setRetmessage("获取到的文件空,请检查源路径文件!");
			 this.task.setStatus(10);
			  this.task.setEndDate(new Date());
			  tm.updateByPrimaryKeySelective(this.task);
			  return ;
		}
		
		logger.info(">>tempList.size()==:"+tempList.size());
		
		
		String filePath = "";//文件全路径
		String fileName = "";//文件名
		long fileSize=0L;
		 String cols= "";//列信息
		 String[] colss= null;//列信息
		 String table_id=null;
		 
		 Helper helper = new Helper();
		 
		 delHistoryPre(this.task.getId());//清除预处理.
		 
		 PreTaskHis.insertPreHis(this.task);//插入操作历史记录
		 
		 	Map scanResultsColsMap = null;//扫描结果Map
		 	Map getTableScanResultsMap = null;//扫描表用户结果
		 	
		//	logger.debug(">>>querySql==:"+querySql);
			try {
				scanResultsColsMap =  helper.getScanResults(this.task.getScanTaskId(), "FILE");
				
				getTableScanResultsMap = helper.getTableScanResults(this.task.getScanTaskId(), "FILE");
			} catch (SQLException e1) {
				// TODO Auto-generated catch block
					 this.task.setRetmessage("获取到的文件空!");
					 this.task.setStatus(10);
					  this.task.setEndDate(new Date());
					  tm.updateByPrimaryKeySelective(this.task);
					  return ;
			}
			
			logger.debug(">>扫描结果>scanResultsColsMap==:"+scanResultsColsMap);
			
			String scanRus = "";
			String elementId = "";
			source_filesPath = source_filesPath.replaceAll("\\\\", "/");
			source_filesPath = source_filesPath.replaceAll("//", "/");
			  for (int i = 0; i < tempList.size(); i++) {
				  filePath = (String)tempList.get(i);//文件全路径
				  fileName = FileUtils.getFileName(source_filesPath,filePath,source_fileSuffix);//文件名去掉后缀
				  fileSize = FileUtils.getFileSize(filePath);
				  Date date = new Date();
				 
				  scanRus = source_filesPath+"^"+fileName.substring(fileName.lastIndexOf("/")+1);
				  logger.debug(">>scanRus==:"+scanRus);
				  
				  elementId =  (String)getTableScanResultsMap.get(scanRus);
				  TableTask table = new TableTask();
				  table.setTableId(UUIDUtil.getUUID());
					table.setTableNo(i+1+"");
					table.setTaskId(this.task.getId());
					table.setSourceId(this.sourceDef.getSourceTargetId());
					table.setTableName(filePath);
					table.setTableOwner(source_filesPath);
					table.setTargetTableOwner(target_filesPath);
					table.setTargetTableName(fileName);//目标表和源表名称一样
					table.setSourceId(this.task.getSourceId());
					table.setTargetId(this.task.getTargetId());
					table.setSubmitNumber(Long.parseLong(file_default_submit_num));
					table.setSkipDirtyData(this.task.getSkipDirtyData());
					table.setMaskWay("7");//文件脱敏
					
//					table.setBussineType(elementId ==null?"MOVE":"MASKING");
					table.setBussineType("MASKING");
					//0启用1禁用
					table.setDisableStatus(0);
					
				//	table.setSourceCount(num_rows);//num_rows
					table.setSeqLevel(5);
					table.setStatus(2);//0初s始化
					table.setCreatedBy(users.getUserId());
					table.setCreationDate(date);
					table.setThreadCount(this.task.getThreadCount());
					table.setThreadCount(1);
					table.setStoreSize(fileSize);
					ttm.insertSelective(table);
					
					//有列名   按文件中的列信息获取
						  try {
//							if(".xls".equalsIgnoreCase(source_fileSuffix)||".XLS".equalsIgnoreCase(source_fileSuffix)||
//									".xlsx".equalsIgnoreCase(source_fileSuffix)||".XLSX".equalsIgnoreCase(source_fileSuffix)){
//								cols = ExcelUtil.getFristMapByFileExcelToName(source_fileHeader,filePath,source_fileCharset,
//										source_fileSeparator,source_fileSuffix);
//							}else{
//								cols =  FileUtils.getfileColsByPath(filePath,source_fileHeader, source_fileSuffix, source_fileCharset, source_fileSeparator);
//							}
							
							cols = "";
							
							  HashMap<String,String> colMap = new HashMap<String,String> ();
							  String tabName= table.getTableName();
							  String tabOwner = table.getTableOwner();
							  tabName = tabName.substring(tabName.lastIndexOf("/")+1);
							  List<ScanResults> listS = scanResultsMapper.getScanResultsByTableName(scanTaskIdString, tabOwner, tabName);
//							  logger.info(">>listS.size==:"+listS.size());
//							  logger.info(">>scanTaskIdString==:"+scanTaskIdString);
//							  logger.info(">>TableOwner==:"+table.getTableOwner());
//							  logger.info(">>tabNameString==:"+ tabName);
							  for(int j = 0; j<listS.size();j++){
									ScanResults sr = listS.get(j);

									if(j!=0){
										cols += ",";
									}
									cols += sr.getColumnName();
									colMap.put(sr.getColumnName(), sr.getAttribute1());
									if(j==0){
										System.out.println("sr.getColumnName()="+sr.getColumnName());
									}
								
									
								}
							
							if(null == cols || cols.trim().equals("")){
								logger.debug("列信息为空!!");
								continue;
							}
							colss = cols.split(",");
							
							for(int j=0;j<colss.length;j++){
								String tn = table.getTableName();
								scanRus = tn.substring(tn.lastIndexOf("/")+1)+"^"+colss[j];
								
								logger.debug(">>scanRus==:"+scanRus);
								
								elementId =  (String)scanResultsColsMap.get(scanRus);
								
								TableColumnsTask column  = new TableColumnsTask();
								column.setColumnId(UUIDUtil.getUUID());
								column.setSeq(j);
								column.setTableId(table.getTableId());
								column.setColumnName(colss[j]);
								column.setDataType("");
								column.setPkFlag("");//是否为主键
								column.setDataLength(0);
								column.setNullable("");
								column.setElementId(elementId);
								column.setCreatedBy(users.getUserId());
								column.setCreationDate(date);
								column.setSynTag("N");
								column.setDisableStatus(0);
								column.setBussineType(elementId ==null?"MOVE":"MASKING");
								column.setAttribute1(colMap.get(column.getColumnName()));
								tctm.insertSelective(column);   
							}
							logger.info(filePath+">>cols>>::"+cols+"预处理完成!");
						  } catch (Exception e) {
							 logger.error("retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
							 //  updateResultDetails(retMsg,id,"9999",repConn,"0");
							//retMap.put("retCode","9982");
						//	retMap.put("retMessage", "获取列信息异常:"+e.getMessage());
							return;
						}
					
			  }
			  
			 TaskManager.updateTaskStatus(this.task.getId(), 2);
			  
			  Long endTime = System.currentTimeMillis();
			  //预处理结束时间
			  TaskManager.updateTaskEndDate(this.task.getId(), new Date());
			  PreTaskHis.updatePreHis(this.task);//修改历史记录
			  logger.info(this.task.getTaskName()+"预处理完成!用时:"+(endTime-startTime)/1000+"秒!");
		
	}
	/* (non-Javadoc)
	 * @see com.core.pretreatment.AbstractFileToFilePretreat#getThreadRowNum()
	 */
	@Override
	public int getThreadRowNum() {
		// TODO Auto-generated method stub
		return 0;
	}

	
	

	
	public static void main(String[] arg){
		
		String filePath = "H:/file/YUWEI_TEST";
		String source_fileHeader = "T";
		String source_fileCharset = "GBK";
		String source_fileSeparator = ",";
		
		try {
			String cols =  FileUtils.getfileColsByPath(filePath,source_fileHeader, null, source_fileCharset, source_fileSeparator);

		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}


}
