package plugin.mask;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;
import org.dom4j.Document;
import org.dom4j.Element;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.SAXReader;
import org.dom4j.io.XMLWriter;

import beans.JavaClassReaderInterface;

import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public class ZxXmlFileToFileThread implements Runnable {

	private static Logger logger = Logger.getLogger(ZxXmlFileToFileThread.class);
	private Task task = null;
	@SuppressWarnings("unused")
	private ThreadPool pool = null;
	@SuppressWarnings("unused")
	private Users users = null;// 用户信息
	@SuppressWarnings("unused")
	private SourceTargetDef sourceDef = null;// 源信息
	private SourceTargetDef targetDef = null;// 目标信息

	String fileHeader;// 文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名 X xml
	String target_fileHeader;//
	// String fileSuffix;//文件后缀
	String fileSeparator;// 文件分隔符
	int thread_num;// 线程数
	String sourceFilePath;// 源文件全路径
	String targetId;// 目标ID
	String strFileCharacter;
	String fileName;
	String cols;// 列信息
	long submitRate = 10000L;// 提交数
	int truncateTag;// 清空目标标识[清除目标：1清除；2不清除]
	String rulesPath = null;// 算法路径
	String interfaceUrl = null;// 接口类路径 \webapps\hdm/WEB-INF/classes/beans/
	String table_id = null;// 表id
	String target_fileSeparator = null;// 目标文件分隔符
	String fileSuffix = null;// 源文件后缀
	String target_fileSuffix = null;// 目标文件后缀
   
	TableTask tableTask = null;

	public ZxXmlFileToFileThread(int thread_num, String sourceFilePath, String fileName, String cols, SourceTargetDef sourceDef, SourceTargetDef targetDef,
			Users users, Task task, String rulesPath, String interfaceUrl, String table_id, ThreadPool pool, TableTask tableTask) {

		this.thread_num = thread_num;
		this.sourceFilePath = sourceFilePath;
		this.targetId = task.getTargetId();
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
		this.pool = pool;
		this.target_fileSuffix = targetDef.getFileSuffix();
		this.tableTask = tableTask;
		this.submitRate = tableTask.getSubmitNumber();
		this.target_fileHeader = targetDef.getFileHeader();
		
	}

	@Override
	public void run() {
		RetMsg retMsg = new RetMsg();// 返回信息
		Helper helper = new Helper();// 帮助类
		this.tableTask.setStartDate(null);
		String skipDirtyData = this.tableTask.getSkipDirtyData();// 是否跳过脏数据
		logger.info(this.sourceFilePath + "线程" + this.thread_num + "启动!脏数据是否开启::" + skipDirtyData);
		logger.info("算法rulesPath=:" + this.rulesPath + "||接口interfaceUrl=:" + this.interfaceUrl);
		this.fileSeparator = FileUtils.getFileSeparator(this.fileSeparator);// 获取源分隔符,特殊处理下.
		this.target_fileSeparator = FileUtils.getFileSeparator(this.target_fileSeparator);// 获取目标分割符,特殊处理下
		this.target_fileSeparator = this.target_fileSeparator.replace("\\|", "|");
		String target_file_path = StringUtils.getNewFilePath(this.targetDef.getFilePath());// 获取目标路径
		TableTaskManager.updateNullTableTaskEndDate(this.table_id);// 表任务结束时间设置称空!
		TableTaskManager.updateTableTaskStatus(this.table_id, 3);// 表任务状态设置称3执行中
		TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());// 表任务开始时间
		MaskingInfo maskingInfo = null;// 算法信息
		try {
			// 1,// 获取脱敏信息:算法及脱敏列s
			maskingInfo = helper.getRuleAssigns(this.rulesPath, this.interfaceUrl, this.table_id);// 获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e2.getMessage());
			logger.error(this.sourceFilePath + "线程" + this.thread_num + "retCode=9972;retMessage" + "获取算法信息异常:" + e2.getMessage());
			updateTableTaskStatus(retMsg, this.tableTask);// 更新表任务状态
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取算法信息异常:" + e2.getMessage());
			return;
		}
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		if (!"0000".equals(retCode)) {
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error(this.sourceFilePath + "线程" + this.thread_num + "获取算法异常:retCode=" + retCode + ";retMessage=" + retMessage);
			updateTableTaskStatus(retMsg, this.tableTask);// 更新表任务状态
			return;
		}
		@SuppressWarnings("rawtypes")
		List colNames = (List) maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();
		String cols = "";// 列信息
		long maskcount = 0L;
		try {
			cols = getLine(this.sourceFilePath, this.fileSuffix, this.strFileCharacter,this.fileSeparator);
//1,空文件
			if (null == cols || cols.trim().length() <= 0) {
				logger.info(this.sourceFilePath + "线程" + this.thread_num + "retCode=0001;retMessage=导入完成,文件内容为空!");
				File f = new File(target_file_path + this.fileName + this.target_fileSuffix);
				try {
					f.createNewFile();
				} catch (IOException e) {
					e.printStackTrace();
				}
				retMsg.setRetCode("0001");
				retMsg.setRetMessage("导入完成,文件内容为空!");
				//updateTableTaskStatus(retMsg, this.tableTask);// 更新表任务状态
				/////add  
				maskcount++;
				this.tableTask.setTargetCount(maskcount);
            	this.tableTask.setSourceCount(maskcount);
            	updateTableTaskStatus(retMsg, this.tableTask);// 更新表任务状态
            	// 更新表历史任务
            	updateTaleHis(tableTask, task);
            	logger.info(this.sourceFilePath + "线程" + this.thread_num + "结束!"); 
				return;
			}else {
//2，非空文件
				maskcount=maskXML(this.sourceFilePath, this.fileHeader, this.fileSuffix, this.strFileCharacter, this.fileSeparator, colNames,clReader,target_file_path+this.fileName+this.target_fileSuffix,maskcount);				
				if(maskcount!=0){
				retMsg.setRetCode("0000");
				retMsg.setRetMessage("脱敏完成");
				}
			}
			logger.debug(">>file>>:" + sourceFilePath+":"+colNames);
		} catch (Exception e) {
			logger.error(this.sourceFilePath + "线程" + this.thread_num + "retCode=9982;retMessage=获取元素信息异常:" + e.getMessage());
			retMsg.setRetCode("9982");
			retMsg.setRetMessage("获取元素信息异常:" + e.getMessage());
			updateTableTaskStatus(retMsg, this.tableTask);// 更新表任务状态
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取元素信息异常:" + e.getMessage());
			return;
		}
            if(maskcount!=0){
            	this.tableTask.setTargetCount(maskcount);
            	this.tableTask.setSourceCount(maskcount);
            	updateTableTaskStatus(retMsg, this.tableTask);// 更新表任务状态
            	// 更新表历史任务
            	updateTaleHis(tableTask, task);
            	logger.info(this.sourceFilePath + "线程" + this.thread_num + "结束!");            	
            }
		}
	// 更新表任务状态
	private void updateTableTaskStatus(RetMsg retMsg, TableTask tableTask) {
		Helper helper = new Helper();
		String retCode = retMsg.getRetCode();
		String retMessage = retMsg.getRetMessage();
		if (null != retCode && (retCode.equals("0000") || retCode.equals("0001"))) {
			tableTask.setStatus(4);
		} else {
			tableTask.setStatus(5);
		}
		logger.debug(tableTask.getTableName() + "|||tableTask.getStartDate()==:" + tableTask.getStartDate());
		tableTask.setRetmessage(retCode + ";" + retMessage);
		tableTask.setEndDate(new Date());
		helper.updateTableTask(tableTask);// 更新表状态
	}

	// 更新表任务的历史记录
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

	// singleXmlmaskBycolnames
	@SuppressWarnings({ "rawtypes", "unchecked" })
	private long maskXML(String filePath, String fileHeader, String fileSuffix, String fileCharacter, String fileSeparator, List colNames, JavaClassReaderInterface[] clReader, String targetFilePath, long maskcount) throws Exception{
		SAXReader saxReader = new SAXReader();
	//	try {
			// 读取文件 转换成Document
			Document document = saxReader.read(new File(filePath));
			// Document document = saxReader.read(new ByteArrayInputStream(str.getBytes("UTF-8")));
				for (int i = 0; i < colNames.size(); i++) {
					List<Element> listUserNam = document.selectNodes("//"+colNames.get(i));
					for (Element element : listUserNam) {						
						//System.out.println("====" + element.getText());
						//int iindex = colNames.indexOf(colName);
						String ele=clReader[i].encrypt(element.getText());
						element.setText(ele);
						//	element.setText("zlq11111");
					}
				}				

		//	writerDocumentToNewFile(document);
			// 输出格式
			OutputFormat format = OutputFormat.createPrettyPrint();
			// 设置编码
//			format.setEncoding("UTF-8");
			format.setEncoding(fileCharacter);
			// XMLWriter 指定输出文件以及格式
//			XMLWriter writer = new XMLWriter(new OutputStreamWriter(new FileOutputStream(new File(filePath)), "UTF-8"), format);
			XMLWriter writer = new XMLWriter(new OutputStreamWriter(new FileOutputStream(new File(targetFilePath)),fileCharacter), format);
			// 写入新文件
			writer.write(document);
			writer.flush();
			writer.close();
			maskcount++;
	//	} catch (DocumentException e) {
	//		logger.error(filePath + "线程 ;retCode=9982;retMessage=获取元素信息异常:" + e.getMessage());
			//e.printStackTrace();
	//		maskcount=7;
	//	}
		return maskcount;
	}
	private String getLine(String filePath, String source_fileSuffix, String source_fileCharset, String splitTag) throws Exception {
		BufferedReader reader = null;
		String line = null;
		String root = null;
		try {
			reader = new BufferedReader(new InputStreamReader(new FileInputStream(filePath), source_fileCharset));
			while ((line = reader.readLine()) != null) {
				if (line.trim().length() > 0 ) {
                    root=line;
				}
			}
		} catch (Exception e) {
             
		} finally {
			reader.close();
			line = null;
		}
		return root;
	}
}
