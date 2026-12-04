package com.db2.mask.db2tofile;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;


public class DB2ExpFileToFileThread implements Runnable {

	private static Logger logger = Logger.getLogger(DB2ExpFileToFileThread.class);
	private CountDownLatch downLatch;

	private String fileSuffix;// 文件后缀
	private String fileSeparator;// 文件分隔符
	private int thread_num;// 线程数
	private String sourceFilePath;// 源文件全路径
	private String strFileCharacter;
	private String fileName;
	private String cols;// 列信息
	private long submitRate = 10000L;// 提交数
	private int truncateTag;// 清空目标标识[清除目标：1清除；2不清除]
	private String rulesPath = null;// 算法路径
	private String interfaceUrl = null;// 接口类路径
	private String table_id = null;// 表id
	private TableTask tableTask = null;
	private String absolutePath;
	private boolean isMerge;
	private String genHeader;
	/**
	 * 
	 * @param thread_num
	 *            线程数
	 * @param sourceFilePath源文件全路径
	 * @param targetId目标ID
	 * @param selectSql查询sql
	 * @param insertSql插入sql
	 * @param fileHeader文件头文件Y
	 *            :有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSeparator文件分隔符
	 * @param strFileCharacter文件字符集
	 * @param fileName文件名称
	 * @param rulesPath
	 *            算法目录
	 * @param rulesMap
	 *            敏感信息-算法<敏感信息id,算法名称>
	 * @param maskColsList脱敏列list
	 */

	public DB2ExpFileToFileThread(int thread_num, String sourceFilePath,
			String fileName, String cols, Task task, String rulesPath,
			String interfaceUrl, String table_id, TableTask tableTask,
			CountDownLatch downLatch, String fileCharset,
			String fileSuffix, String separator,String absolutePath,boolean isMerge,String genHeader) {

		this.thread_num = thread_num;
		this.sourceFilePath = sourceFilePath;
		this.fileName = fileName;
		this.truncateTag = task.getTruncatetgtdata();
		this.cols = cols;
		this.rulesPath = rulesPath;
		this.interfaceUrl = interfaceUrl;
		this.table_id = table_id;
		this.tableTask = tableTask;
		this.submitRate = tableTask.getSubmitNumber();
		this.downLatch = downLatch;
		this.strFileCharacter = fileCharset;
		this.fileSeparator = separator;
		this.fileSuffix = fileSuffix;
		this.absolutePath = absolutePath;
		this.isMerge = isMerge;
		this.genHeader = genHeader;
	}

	@Override
	public void run() {
		try {
			RetMsg retMsg = new RetMsg();// 返回信息

			Helper helper = new Helper();// 帮助类
			String skipDirtyData = this.tableTask.getSkipDirtyData();// 是否跳过脏数据

			logger.info(this.sourceFilePath + "线程" + this.thread_num
					+ "启动!脏数据是否开启::" + skipDirtyData);
			logger.info("算法rulesPath=:" + this.rulesPath + "||接口interfaceUrl=:"
					+ this.interfaceUrl);

			MaskingInfo maskingInfo = null;// 算法信息

			try {
				maskingInfo = helper.getRuleAssigns(this.rulesPath,
						this.interfaceUrl, this.table_id);// 获取脱敏信息:算法及脱敏列s
			} catch (IOException e2) {
				retMsg.setRetCode("9972");
				retMsg.setRetMessage("获取算法信息异常:" + e2.getMessage());
				logger.error(this.sourceFilePath + "线程" + this.thread_num
						+ "retCode=9972;retMessage" + "获取算法信息异常:"
						+ e2.getMessage());
				return;
			}

			String retCode = maskingInfo.getRetCode();
			String retMessage = maskingInfo.getRetMessage();

			if (!"0000".equals(retCode)) {
				retMsg.setRetCode(retCode);
				retMsg.setRetMessage(retMessage);
				logger.error(this.sourceFilePath + "线程" + this.thread_num
						+ "获取算法异常:retCode=" + retCode + ";retMessage="
						+ retMessage);
				return;
			}

			List colNames = (List) maskingInfo.getMaskCols();
			JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo
					.getClReaders();

			String cols = this.cols;// 列信息
			String[] colnames = cols.split(",", -1);// 替换掉每行的回车符及分割字段
			if("N".equalsIgnoreCase(this.genHeader)){//无头有列
				cols = this.cols.replace(",", fileSeparator).replace("\"", "");
			}
			// =-=======================获取文件数据===========end===========
			BufferedInputStream bis = null;
			BufferedReader reader = null;
			InputStreamReader inputStreamReader = null;
			File f = null;
			if (!isMerge) {//拆分文件
				if (this.fileName.contains("_0000")) {
					f = new File(this.fileName.replace("_0000", "-_-0")+this.fileSuffix);
				} else if (this.fileName.contains("_000")) {
					f = new File(this.fileName.replace("_000", "-_-")+this.fileSuffix);
				} else if (this.fileName.contains("_00")) {
					f = new File(this.fileName.replace("_00", "-_-")+this.fileSuffix);
				} else if (this.fileName.contains("_0")) {
					f = new File(this.fileName.replace("_0", "-_-")+this.fileSuffix);
				}else if(this.fileName.contains("_")){
					f = new File(this.fileName.replace("_", "-_-")+this.fileSuffix);
				}else{
					logger.error("文件名为:"+this.fileName);
					throw new RuntimeException("无法找到文件!");
				}
			}else{//不拆分文件
				f = new File(this.absolutePath + this.fileSuffix);
			}
			try{
				if(f.exists()){
					f.delete();
				}
				f.createNewFile();
				logger.info("文件名称>>>>>>>>>>>>"+f.getAbsolutePath());
			}catch(Exception e){
				logger.error("创建文件异常:"+e.getMessage());
				e.printStackTrace();
				return;
			}
			OutputStreamWriter writer = null;
			BufferedWriter bw = null;

			int cacheSize = 0;
			String strCacheSize = ParamUtil.getParamValue("CACHESIZE");

			if (null != strCacheSize || "".equals(strCacheSize)) {
				cacheSize = 100;
			}
			cacheSize = Integer.parseInt(strCacheSize);
			//long kLength = 0L;
			long kLength=0L;
			try {
				bis = new BufferedInputStream(new FileInputStream(new File(
						this.fileName)));
				try {
					inputStreamReader = new InputStreamReader(bis,
							this.strFileCharacter);
					reader = new BufferedReader(inputStreamReader,
							cacheSize * 1024 * 1024);// 200M缓存
				} catch (Exception e) {
					e.printStackTrace();
				}

				OutputStream os = new FileOutputStream(f, true);
				writer = new OutputStreamWriter(os, strFileCharacter);

				bw = new BufferedWriter(writer);

				String line = "";

				int index = 0;//
				String colName = "";
				String tmpLine = "";
				if("N".equalsIgnoreCase(this.genHeader)){
					bw.write(cols);
					bw.newLine();
				}
				String separator = "";
				if(this.fileSeparator.indexOf("|")>=0){
					separator = "\\|";
		    	 }else{
		    		 separator = this.fileSeparator;
		    	 }
				while ((line = reader.readLine()) != null) {
					tmpLine += line;
					if (!line.endsWith("\"#HRhr#\"")) {
						continue;
					} else {
						line = tmpLine;// .substring(0,tmpLine.indexOf("#HRhr#"));
						tmpLine = "";
					}
					 ++kLength;
			    	 
			    	 //line = line.replaceAll("\n", "");
			    	 if( kLength!=1){
		        		 bw.newLine();
		        	 }
					String[] temp = line.split(separator, -1);
					if (colnames.length != temp.length - 1) {
						// 列s与内容s不一致!
						if ("Y".equals(skipDirtyData)) {// 跳过脏数据
							bw.write(line);
							logger.error("列与内容不一致!列的长度:"+colnames.length+"   文件行长度:"+temp.length);
							logger.error(line);
							continue;
						} else {
							logger.error("不跳过脏数据!!");
							throw new RuntimeException("数据截取异常!列数:"
									+ colnames.length + "实际列数:"
									+ (temp.length - 1));
						}
					}

					for (int j = 0; j < temp.length - 1; j++) {
						colName = colnames[j];
						colName = colName.replaceAll("\"", "");
						index = colNames.indexOf(colName);

						if (index >= 0) {
							// 脱敏
							try {
								if (StringUtils
										.isTagStartEndChar(temp[j], "\"")) {
									bw.write("\""
											+ clReader[index].encrypt(

											StringUtils.subFristAndEndChar(
													temp[j], "\"")) + "\"");

								} else {
									bw.write(clReader[index].encrypt(temp[j]));
								}

							} catch (Exception e) {
								e.printStackTrace();
							}
						} else {
							bw.write(temp[j]);
						}
						if (j != temp.length - 2) {
							bw.write(this.fileSeparator);
						}
					}
				}

				reader.close();
				bw.write("\n");
				bw.flush();
				retMsg.setRetCode("0000");
				retMsg.setRetMessage("脱敏完成");
			} catch (Exception e) {
				e.printStackTrace();
				logger.error(this.sourceFilePath + "线程" + this.thread_num
						+ "文件脱敏异常" + e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常" + e.getMessage());

			} finally {
				try {
					if (null != inputStreamReader) {
						inputStreamReader.close();
						inputStreamReader = null;
					}

					if (null != bis) {
						bis.close();
						bis = null;
					}
					if (null != reader) {
						reader.close();
						reader = null;
					}
					if (null != bw) {
						bw.close();
						bw = null;
					}

					if (null != writer) {
						writer.close();
						writer = null;
					}

				} catch (Exception e) {

				}
				logger.info(this.sourceFilePath + "线程" + this.thread_num
						+ "结束!");
				if ("0000".equals(retMsg.getRetCode())) {

					File sf = new File(this.fileName);
					if (sf.exists()) {
						sf.delete();// 删除源文件
					}
				}
			}
		} catch (NumberFormatException e) {
			e.printStackTrace();
		} finally {
			this.downLatch.countDown();
		}

	}

}
