package com.oracledump.mask;

import beans.JavaClassReaderInterface;
import com.core.mask.TableTaskManager;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.oracledump.bean.OracleFieldType;
import com.oracledump.mask.OracleDumpToOracleDumpThread;
import com.oracledump.utils.OracleDataPumpAndDumpUtils;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

public class OracleDumpToOracleDumpThread implements Runnable {
	private static Logger logger = Logger.getLogger(OracleDumpToOracleDumpThread.class);
	static Logger task_logger = null;
	private Task task;
	private Users users;
	private List<TableTask> tableTaskList;
	private SourceTargetDef sourceDef;
	private SourceTargetDef targetDef;

	public OracleDumpToOracleDumpThread(int thread_num, String sourceFilePath, List<TableTask> tableTaskList,
			SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users, Task task, String rulesPath,
			String interfaceUrl) {
		this.task = null;
		this.users = null;
		this.tableTaskList = null;
		this.sourceDef = null;
		this.targetDef = null;

		this.submitRate = 10000L;
		this.rulesPath = null;
		this.interfaceUrl = null;

		this.thread_num = thread_num;
		this.sourceFilePath = sourceFilePath;
		this.tableTaskList = tableTaskList;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.task = task;
		this.rulesPath = rulesPath;
		this.interfaceUrl = interfaceUrl;
		task_logger = Log4jUtil.getLogger("TASK_" + this.task.getId());
	}

	int thread_num;
	String sourceFilePath;
	long submitRate;
	String rulesPath;
	String interfaceUrl;

	public void run() {
		RetMsg retMsg = new RetMsg();
		Helper helper = new Helper();
		//OracleDumpUtils oracleDumpUtils = new OracleDumpUtils();
		//文件名
		String path = String.valueOf(this.targetDef.getFilePath())+ (new File(this.sourceFilePath)).getName();
		
		OracleDataPumpAndDumpUtils utils = new OracleDataPumpAndDumpUtils(new File(path));
		
		//字段长度  数据泵字段长度为1字节。exp 文件长度为2字节
		
		int fileLen=utils.isbExpDumpFile()?2:1;
		int lineEnd=utils.isbExpDumpFile()?-1:60;
		int dataEnd=utils.isbExpDumpFile()?-2:0;
		int dataNull=utils.isbExpDumpFile()?-3:255;
		int fileSkipLen=utils.isbExpDumpFile()?0:3;
		
		String charsetName = this.sourceDef.getFileCharset();
	//	logger.info(path+"utils.isbExpDumpFile()------->" + utils.isbExpDumpFile());

		for (TableTask tableTask : this.tableTaskList) {

			if("MASKING".equals(tableTask.getBussineType())) {
			if (this.sourceFilePath.equals(tableTask.getAttribute2())) {
				TableTaskManager.updateNullTableTaskEndDate(tableTask.getTableId());
				TableTaskManager.updateTableTaskStatus(tableTask.getTableId(), 3);
				TableTaskManager.updateTableTaskStartDate(tableTask.getTableId(), new Date());
				TableTaskManager.updateNullTableTaskRetMessage(tableTask.getTableId());
				//logger.info("算法rulesPath=:" + this.rulesPath + "||接口interfaceUrl=:" + this.interfaceUrl);
				//task_logger.info("算法rulesPath=:" + this.rulesPath + "||接口interfaceUrl=:" + this.interfaceUrl);

				MaskingInfo maskingInfo = null;
				try {
					maskingInfo = helper.getRuleAssigns(this.rulesPath, this.interfaceUrl, tableTask.getTableId());
				} catch (IOException e2) {
					retMsg.setRetCode("9972");
					retMsg.setRetMessage("获取算法信息异常:" + e2.getMessage());
					logger.error(String.valueOf(this.sourceFilePath) + "线程" + this.thread_num
							+ "retCode=9972;retMessage" + "获取算法信息异常:", e2);
					task_logger.error(String.valueOf(this.sourceFilePath) + "线程" + this.thread_num
							+ "retCode=9972;retMessage" + "获取算法信息异常:", e2);
					updateTableTaskStatus(retMsg, tableTask);
					Helper.insertTableErrorInf(this.task, tableTask, "", "", "", 0, "获取算法信息异常:" + e2.getMessage());

					return;
				}
				String retCode = maskingInfo.getRetCode();
				String retMessage = maskingInfo.getRetMessage();

				if (!"0000".equals(retCode)) {
					retMsg.setRetCode(retCode);
					retMsg.setRetMessage(retMessage);
					logger.error(String.valueOf(this.sourceFilePath) + "线程" + this.thread_num + "获取算法异常:retCode="
							+ retCode + ";retMessage=" + retMessage);
					task_logger.error(String.valueOf(this.sourceFilePath) + "线程" + this.thread_num + "获取算法异常:retCode="
							+ retCode + ";retMessage=" + retMessage);
					updateTableTaskStatus(retMsg, tableTask);

					return;
				}
				List colNames = maskingInfo.getMaskCols();
				JavaClassReaderInterface[] clReader = maskingInfo.getClReaders();

				Long dataStartIndex = Long.valueOf(Long.parseLong(tableTask.getAttribute1()));

				String tableName = tableTask.getTableName();
				String createTableSql = tableTask.getCreateTableSql();
				List<String> columNameList = utils.getColumNames(createTableSql);
				List<OracleFieldType> fieldTypeList = utils.getColumTypes(createTableSql);

				long line = 1L;
				long dumpSize = 0L;

				int filedIndex = 0;

				int algIndex = -1;
				double percentage=0;
				RandomAccessFile raf = null;

				try {
					raf = new RandomAccessFile(path, "rw");
					dumpSize = raf.length();
					while (true) {
						Integer dataLen = utils.readDataLenBytes(raf, dataStartIndex.longValue(),
								new byte[fileLen]);

						if (dataLen.intValue() == lineEnd) {
							// 一行数据
							if (++line % 500000L == 0L) {
								percentage=new BigDecimal(
										((float) dataStartIndex.longValue() / (float) dumpSize * 100.0F))
								.setScale(3, BigDecimal.ROUND_HALF_DOWN).doubleValue();
								logger.info(path+",表[" + tableName + "]正在脱敏，数据量：" + line + "行数据, 总处理进度"+ percentage+ "%");
							
							if(percentage>100) {
								logger.error("raf.length()="+dumpSize+"[dataStartIndex]="+dataStartIndex+"表[" + tableName + "]脱敏出现异常。");
								throw new RuntimeException("表[" + tableName + "]脱敏出现异常。");
								//break;
							}
							}
							
							dataStartIndex = Long.valueOf(dataStartIndex.longValue() + fileLen+fileSkipLen);

							filedIndex = 0;
							continue;
						}else if (dataLen.intValue() == dataEnd) {
//一行数据脱敏完成
							logger.info("表[" + tableName + "]脱敏完成，数据量：" + line + "行数据, 总处理进度"
									+ (new BigDecimal(
											((float) dataStartIndex.longValue() / (float) dumpSize * 100.0F)))
													.setScale(3, BigDecimal.ROUND_HALF_DOWN).doubleValue()
									+ "%");
							++line;
							filedIndex = 0;
							break;
						}else if (dataLen.intValue() == dataNull) {
							// NULL
							filedIndex++;
							dataStartIndex = Long.valueOf(dataStartIndex.longValue() + fileLen);
							//logger.info(line+"---》"+filedIndex+">>dataLen.intValue()");
							continue;
						}else {
					//logger.info(line+"---》"+filedIndex+"--->"+dataLen.intValue());
						dataStartIndex = Long.valueOf(dataStartIndex.longValue() + fileLen);
						algIndex = colNames.indexOf(columNameList.get(filedIndex));

						if (algIndex > -1) {
							String maskVaule = utils.readDataValueBytes(raf, dataStartIndex.longValue(),
									new byte[dataLen.intValue()], charsetName,
									(OracleFieldType) fieldTypeList.get(filedIndex));
							//String maskVaule=dataValue;
							dataStartIndex = Long.valueOf(dataStartIndex.longValue() + dataLen.intValue());
						//	String dataValue = String.format("%" + maskVaule.length() + "s",new Object[] { clReader[algIndex].encrypt(maskVaule) });
							String nonsensitiveValue= clReader[algIndex].encrypt(maskVaule);
							//logger.info("=====》脱敏后行--》"+maskVaule+"dataValue--->"+nonsensitiveValue);
							if((OracleFieldType.NUMBER.equals( fieldTypeList.get(filedIndex)) &&maskVaule.endsWith("0"))
									||(OracleFieldType.NUMBER.equals( fieldTypeList.get(filedIndex))  &&nonsensitiveValue.endsWith("0"))
									){
								//raf.seek(dataStartIndex.longValue() - dataLen.intValue());
							}else {
						
								//long ponit = raf.getFilePointer();
								raf.seek(dataStartIndex.longValue() - dataLen.intValue());
								//数字转换为dump格式
								//logger.info(line+"---》脱敏前行--》"+columNameList.get(filedIndex)+"[dataLen=]{"+dataLen+"]dataValue--->["+maskVaule+"]");
								//logger.info(line+"---》脱敏后行--》"+columNameList.get(filedIndex)+"[dataLen=]{"+dataLen+"]nonsensitiveValue--->["+nonsensitiveValue+"]");
								if(OracleFieldType.NUMBER.equals( fieldTypeList.get(filedIndex)) ){
									// logger.info(line+"=====》脱敏后行--》"+maskVaule+"dataValue--->"+dataValue);
									raf.write(utils.paseDumpBytesNumber(nonsensitiveValue));
								}else {
									if(maskVaule.getBytes(charsetName).length!=nonsensitiveValue.getBytes(charsetName).length) {
										byte[] maskByte=maskVaule.getBytes(charsetName);
										byte[] valueByte=nonsensitiveValue.getBytes(charsetName);
										byte[] newByte=new byte[maskByte.length];
										System.arraycopy(valueByte, 0, newByte, 0, valueByte.length);
										raf.write(newByte);	
									}else {
										raf.write(nonsensitiveValue.getBytes(charsetName));	
									}
									
									
								}	
							}
							
						} else {
							dataStartIndex = Long.valueOf(dataStartIndex.longValue() + dataLen.intValue());
						}

						filedIndex++;
					}
					}
					retMsg.setRetCode("0000");
				} catch (Exception e) {
					retMsg.setRetCode("0003");
					retMsg.setRetMessage("解析dump文件异常:"+e.getMessage());
					logger.error(String.valueOf(tableName) + "，读取dump文件发生异常：" + e);
					e.printStackTrace();
				} finally {
					try {
						if (raf != null) {
							raf.close();
						}
					}

					catch (IOException e) {
						e.printStackTrace();
					}
				}
				try {
					if (raf != null)
						raf.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				//retMsg.setRetCode("0000");
				tableTask.setTargetCount(Long.valueOf(line));
				tableTask.setSourceCount(Long.valueOf(line));

				tableTask.setStatus(Integer.valueOf(4));
				updateTableTaskStatus(retMsg, tableTask);
				updateTaleHis(tableTask, this.task);
				logger.info(String.valueOf(this.sourceFilePath) + "线程" + this.thread_num + "结束!");
				task_logger.info(String.valueOf(this.sourceFilePath) + "线程" + this.thread_num + "结束!");
				logger.info("表[" + tableName + "]脱敏完成，数据量：" + line + "行数据, 总处理进度"
						+ (new BigDecimal(((float) dataStartIndex.longValue() / (float) dumpSize * 100.0F)))
								.setScale(3, 4).doubleValue()
						+ "%");
			}
			}else {
				tableTask.setStatus(Integer.valueOf(4));
				updateTableTaskStatus(retMsg, tableTask);
				updateTaleHis(tableTask, this.task);	
			}
			//logger.info(String.valueOf(this.sourceFilePath) + "，dump文件脱敏完成，数据量");
		}
	}

	private void updateTableTaskStatus(RetMsg retMsg, TableTask tableTask) {
		Helper helper = new Helper();
		String retCode = retMsg.getRetCode();
		String retMessage = retMsg.getRetMessage();
		if (retCode != null && (retCode.equals("0000") || retCode.equals("0001"))) {
			tableTask.setStatus(Integer.valueOf(4));
		} else {
			tableTask.setStatus(Integer.valueOf(5));
		}
		logger.debug(
				String.valueOf(tableTask.getTableName()) + "|||tableTask.getStartDate()==:" + tableTask.getStartDate());
		task_logger.debug(
				String.valueOf(tableTask.getTableName()) + "|||tableTask.getStartDate()==:" + tableTask.getStartDate());
		tableTask.setRetmessage(String.valueOf(retCode) + ";" + retMessage);
		tableTask.setEndDate(new Date());

		helper.updateTableTask(tableTask);
	}

	public void updateTaleHis(TableTask tableTask, Task task) {
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
		TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
}
