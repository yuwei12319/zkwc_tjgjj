package com.zhhr.service.imp;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.dao.CheckoutNotMaskingContentMapper;
import com.zhhr.dao.CheckoutTableMapper;
import com.zhhr.dao.CheckoutTableMaskingColMapper;
import com.zhhr.dao.CheckoutTableUniqueColMapper;
import com.zhhr.dao.CheckoutTaskMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.CheckoutTable;
import com.zhhr.entity.CheckoutTableMaskingCol;
import com.zhhr.entity.CheckoutTableUniqueCol;
import com.zhhr.entity.CheckoutTask;
import com.zhhr.service.MaskCheckService;
import com.zhhr.util.UUIDUtil;

@Service("maskCheckService")
public class MaskCheckServiceImpl implements MaskCheckService {
	
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	
	@Resource
	private CheckoutTaskMapper checkoutTaskMapper;
	
	@Resource	
	private CheckoutTableMapper checkoutTableMapper;
	
	@Resource	
	private CheckoutTableMaskingColMapper checkoutTableMaskingColMapper;
	
	@Resource
	private CheckoutTableUniqueColMapper checkoutTableUniqueColMapper;
	
	@Resource
	private CheckoutNotMaskingContentMapper checkoutNotMaskingContentMapper;
	
	@Override
	public List<Map<String, String>> getTarget(String businessType,String userId) {
		List<Map<String, String>> lists=sourceTargetDefMapper.getTarget(businessType,userId);
		return lists;
	}
	
	//--------------------------------------------- zxs  add 2017-07-11--------------------------------------------------------------

	@Override
	public PageInfo<CheckoutTask> selectAllTask(String userId,Integer page,Integer rows) {
		
		PageHelper.startPage(page, rows);
		List<CheckoutTask> list = checkoutTaskMapper.selectAllTask(userId);
		PageInfo<CheckoutTask> pi = new PageInfo<CheckoutTask>(list);
		List<CheckoutTask> addList =  new ArrayList<CheckoutTask>();
		for(CheckoutTask checkoutTask: list){
			int executeResult = 0;
			List<Integer> statusList = checkoutTableMapper.selectTableStatusByTaskId(checkoutTask.getCheckoutTaskId());
			if(statusList.contains(0)){
				executeResult=0;
				checkoutTask.setExecuteResult(executeResult);
				addList.add(checkoutTask);
				continue;
			}
			if(statusList.contains(2)){
				executeResult=2;
				checkoutTask.setExecuteResult(executeResult);
				addList.add(checkoutTask);
				continue;
			}
			
			if(!statusList.contains(0)&&!statusList.contains(2)){
				executeResult=1;
				checkoutTask.setExecuteResult(executeResult);
				addList.add(checkoutTask);
				continue;
			}
		}
		pi.setList(addList);
		return pi;
	}
	@Override
	public PageInfo<CheckoutTable> selectAllTableTask(String checkoutTaskId,Integer page,Integer rows){
		PageHelper.startPage(page, rows);
		List<CheckoutTable> list = checkoutTableMapper.selectAllTableTask(checkoutTaskId);
		PageInfo<CheckoutTable> pi = new PageInfo<CheckoutTable>(list);
		List<CheckoutTable> addList =  new ArrayList<CheckoutTable>();
		for(CheckoutTable checkoutTable: list){
			StringBuilder  uniqueName =new StringBuilder();
			List<String> uniqueList = checkoutTableUniqueColMapper.selectByCheckoutTableId(checkoutTable.getCheckoutTableId());
			int a=0;
			for(String un :uniqueList){
				if(a>0){
					uniqueName.append(",");
				}
				uniqueName.append(un);
				a++;
			}
			checkoutTable.setUniqueColName(uniqueName.toString());
			addList.add(checkoutTable);
			
		}
		pi.setList(addList);
		return pi;
	}
	@Override
	public List<CheckoutTableMaskingCol> selectTableAllColumnsTask(String  checkoutTableId){
		
		return checkoutTableMaskingColMapper.selectTableAllColumnsTask(checkoutTableId);
	}
	@Override
	public List<HashMap> selectValueByMaskingColId(String  maskingColId){
		
		return checkoutNotMaskingContentMapper.selectValueByMaskingColId(maskingColId);
		
	}
	
	@Override
	public CheckoutTask selectCheckOutTaskById(String checkoutTaskId){
		
		return checkoutTaskMapper.selectByPrimaryKey(checkoutTaskId);
	}
	
	@Override
	@Transactional
	public int saveUpdate(CheckoutTask  checkoutTask,MultipartFile file,String userId){
		Date updateDate = new Date();
		checkoutTask.setLastUpdateDate(updateDate);
		if(file!=null){
			InputStream is = null;
			XSSFWorkbook xwb = null;
			String msg = "";
			try {
				//获取读取excel文件的输入流
				is = file.getInputStream();
				int ass = is.available();
				if(ass>0){
					xwb = new XSSFWorkbook(is);
					Set<CheckoutTable> tables = new HashSet<CheckoutTable>();//数据校验表级任务
					Set<CheckoutTableUniqueCol> uniqueCols= new HashSet<CheckoutTableUniqueCol>();//唯一约束字段
					List<CheckoutTableMaskingCol> maskingCols = new ArrayList<CheckoutTableMaskingCol>();// 数据校验脱敏字段
					Map<CheckoutTable,String> primaryKeys = new HashMap<CheckoutTable, String>();//存放实体和对应的tableID用来去重复
					// 获取当前Excel表中所有的sheet
					int sheetNum = xwb.getNumberOfSheets();
					for(int i = 0;i<sheetNum;i++){//遍历sheet
						//获取sheet对象
						Sheet sheet = xwb.getSheetAt(i);
						//获取总行数
						int rowCount = sheet.getLastRowNum();
						//遍历每一行
						for(int r = 0;r<=rowCount;r++){
							if(0==r){
								continue;//跳过首行
							}
							Row row = sheet.getRow(r);
							CheckoutTable checkoutTable = new CheckoutTable();//数据校验表级任务
							CheckoutTableUniqueCol checkoutTableUniqueCol = new CheckoutTableUniqueCol();//唯一约束字段
							CheckoutTableMaskingCol checkoutTableMaskingCol = new CheckoutTableMaskingCol();//数据校验脱敏字段
							//补全表任务的数据
							checkoutTable.setCheckoutTableId(UUIDUtil.getUUID());
							checkoutTable.setCheckoutTaskId(checkoutTask.getCheckoutTaskId());
							checkoutTable.setStatus(0);
							checkoutTable.setThreadCount(checkoutTask.getThreadCount());
							checkoutTable.setCreatedBy(userId);
							checkoutTable.setCreationDate(updateDate);
							//补全数据校验脱敏字段的数据
							checkoutTableMaskingCol.setMaskingColId(UUIDUtil.getUUID());
							checkoutTableMaskingCol.setCheckoutTableId(checkoutTable.getCheckoutTableId());
							checkoutTableMaskingCol.setCheckoutCount(checkoutTask.getCheckoutCount());
							checkoutTableMaskingCol.setThreadCount(checkoutTask.getThreadCount());
							checkoutTableMaskingCol.setCreatedBy(userId);
							checkoutTableMaskingCol.setCreationDate(updateDate);
							//补全唯一约束字段数据
							checkoutTableUniqueCol.setUniqueColId(UUIDUtil.getUUID());
							checkoutTableUniqueCol.setCheckoutTableId(checkoutTable.getCheckoutTableId());
							checkoutTableUniqueCol.setCreatedBy(userId);
							checkoutTableUniqueCol.setCreationDate(updateDate);
							//获取列的数量
							int count = row.getLastCellNum();
							//遍历列
							for (int c = 0; c < count; c++) {
								Cell cell = null;
								int cellType = -1;
								switch (c) {
									case 0:
										cell = row.getCell(0);//源用户
										if(null == cell){
											msg+="第"+(r+1)+"行A列不能为空;";
											continue;
										}
										cellType = cell.getCellType();
										if (cellType == XSSFCell.CELL_TYPE_STRING) {
											checkoutTable.setSourceOwner(cell.getStringCellValue());
											checkoutTableUniqueCol.setAttribute1(cell.getStringCellValue());
										} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
											msg+="第"+(r+1)+"行A列不能为空;";
										} else {
											msg+="第"+(r+1)+"行A列格式不正确;";
										}
										break;
									case 1:
										cell = row.getCell(1);//源表名
										if(null == cell){
											msg+="第"+(r+1)+"行B列不能为空;";
											continue;
										}
										cellType = cell.getCellType();
										if (cellType == XSSFCell.CELL_TYPE_STRING) {
											checkoutTable.setTableName(cell.getStringCellValue());
											checkoutTableUniqueCol.setAttribute2(cell.getStringCellValue());
										} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
											msg+="第"+(r+1)+"行B列不能为空;";
										} else {
											msg+="第"+(r+1)+"行B列格式不正确;";
										}
										break;
									case 2:
										cell = row.getCell(2);//源列名
										if(null == cell){
											msg+="第"+(r+1)+"行C列不能为空;";
											continue;
										}
										cellType = cell.getCellType();
										if (cellType == XSSFCell.CELL_TYPE_STRING) {
											checkoutTableMaskingCol.setMaskingColName(cell.getStringCellValue());
										} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
											msg+="第"+(r+1)+"行C列不能为空;";
										} else {
											msg+="第"+(r+1)+"行C列格式不正确;";
										}
										break;
									case 3:
										cell = row.getCell(3);//表唯一约束字段
										if(null == cell){
											break;
										}
										cellType = cell.getCellType();
										if (cellType == XSSFCell.CELL_TYPE_STRING) {
											checkoutTableUniqueCol.setUniqueColName(cell.getStringCellValue());
										} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
											break;
										} else {
											msg+="第"+(r+1)+"行D列格式不正确;";
										}
										break;
									case 4:
										cell = row.getCell(4);//目标用户
										if(null == cell){
											msg+="第"+(r+1)+"行E列不能为空;";
											continue;
										}
										cellType = cell.getCellType();
										if (cellType == XSSFCell.CELL_TYPE_STRING) {
											checkoutTable.setTargetOwner(cell.getStringCellValue());
											checkoutTableUniqueCol.setAttribute3(cell.getStringCellValue());
										} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
											msg+="第"+(r+1)+"行E列不能为空;";
										} else {
											msg+="第"+(r+1)+"行E列格式不正确;";
										}
										break;
									case 5:
										cell = row.getCell(5);//数据量校验
										if(null == cell){
											msg+="第"+(r+1)+"行F列不能为空;";
											continue;
										}
										cellType = cell.getCellType();
										if (cellType == XSSFCell.CELL_TYPE_STRING) {
											checkoutTableMaskingCol.setDataCountCheckout("校验".equalsIgnoreCase(cell.getStringCellValue())?"Y":"N");
										} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
											msg+="第"+(r+1)+"行F列不能为空;";
										} else {
											msg+="第"+(r+1)+"行F列格式不正确;";
										}
										break;
									case 6:
										cell = row.getCell(6);//去重数据量校验
										if(null == cell){
											msg+="第"+(r+1)+"行G列不能为空;";
											continue;
										}
										cellType = cell.getCellType();
										if (cellType == XSSFCell.CELL_TYPE_STRING) {
											checkoutTableMaskingCol.setDataDistinctCheckout("校验".equalsIgnoreCase(cell.getStringCellValue())?"Y":"N");
										} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
											msg+="第"+(r+1)+"行G列不能为空;";
										} else {
											msg+="第"+(r+1)+"行G列格式不正确;";
										}
										break;
									case 7:
										cell = row.getCell(7);//数据内容校验
										if(null == cell){
											msg+="第"+(r+1)+"行H列不能为空;";
											continue;
										}
										cellType = cell.getCellType();
										if (cellType == XSSFCell.CELL_TYPE_STRING) {
											checkoutTableMaskingCol.setDataContent("校验".equalsIgnoreCase(cell.getStringCellValue())?"Y":"N");
											if("Y".equalsIgnoreCase(checkoutTableMaskingCol.getDataContent())&&null == checkoutTableUniqueCol.getUniqueColName()){
												msg+="第"+(r+1)+"行数据内容校验时表唯一约束字段不能为空;";
												continue;
											}else if("N".equalsIgnoreCase(checkoutTableMaskingCol.getDataContent())&&null == checkoutTableUniqueCol.getUniqueColName()){
												checkoutTableUniqueCol=null;
											}
										} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
											msg+="第"+(r+1)+"行H列不能为空;";
										} else {
											msg+="第"+(r+1)+"行H列格式不正确;";
										}
										break;
								}
							}
							//判断Map中是否包含该表任务
							if(primaryKeys.containsKey(checkoutTable)){
								checkoutTableMaskingCol.setCheckoutTableId(primaryKeys.get(checkoutTable));
								if(null!=checkoutTableUniqueCol){
									checkoutTableUniqueCol.setCheckoutTableId(primaryKeys.get(checkoutTable));
								}
							}else{
								//放到Map中
								primaryKeys.put(checkoutTable, checkoutTable.getCheckoutTableId());
							}
							//添加到集合中
							if(!tables.contains(checkoutTable)){
								tables.add(checkoutTable);
							}
							if(null != checkoutTableUniqueCol){
								uniqueCols.add(checkoutTableUniqueCol);
							}
							maskingCols.add(checkoutTableMaskingCol);
						}
					}
					if(null!=msg && !"".equals(msg)){
						return 0;
					}
					//删除表任务，数据校验脱敏字段，唯一约束字段
					
					List<String> listTableID = checkoutTableMapper.selectTableIdByTaskId(checkoutTask.getCheckoutTaskId());
					for(String id :listTableID){
						checkoutTableMaskingColMapper.deleteByTaskId(id);
						checkoutTableUniqueColMapper.deleteByTaskId(id);
					}
					checkoutTableMapper.deleteByTaskId(checkoutTask.getCheckoutTaskId());
					//插入表任务
					checkoutTableMapper.insertTables(tables);
					//插入数据校验脱敏字段
					checkoutTableMaskingColMapper.insertMaskingCols(maskingCols);
					if(null!=uniqueCols && uniqueCols.size()>0){
						//插入唯一约束字段
						checkoutTableUniqueColMapper.insertUniqueCols(uniqueCols);
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}finally{
				if(is!=null){
					try {
						is.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
				}
			}
		}
		return checkoutTaskMapper.updateByPrimaryKeySelective(checkoutTask);
	}
	public int delete(String checkoutTaskId ){
		
		List<String> listTableID = checkoutTableMapper.selectTableIdByTaskId(checkoutTaskId);
		for(String id :listTableID){
			checkoutTableMaskingColMapper.deleteByTaskId(id);
			checkoutTableUniqueColMapper.deleteByTaskId(id);
		}
		checkoutTableMapper.deleteByTaskId(checkoutTaskId);
		int count =checkoutTaskMapper.deleteByPrimaryKey(checkoutTaskId);
		return count;
	}
	//--------------------------------------------- zxs  add end 2017-07-11--------------------------------------------------------------
	
	@Override
	@Transactional
	public String addCheckoutTask(CheckoutTask checkoutTask, MultipartFile file,String userId) {
		InputStream is = null;
		XSSFWorkbook xwb = null;
		String msg = "";
		try {
			Date createDate = new Date();
			//补全数据校验任务的数据
			checkoutTask.setCheckoutTaskId(UUIDUtil.getUUID());
			checkoutTask.setStatus(0);//状态:0初始化;1执行中;2成功;3失败
			checkoutTask.setCreatedBy(userId);//创建者id
			checkoutTask.setExecuteWay(1);//执行方式
			checkoutTask.setCreationDate(createDate);
			//获取读取excel文件的输入流
			is = file.getInputStream();
			xwb = new XSSFWorkbook(is);
			Set<CheckoutTable> tables = new HashSet<CheckoutTable>();//数据校验表级任务
			Set<CheckoutTableUniqueCol> uniqueCols= new HashSet<CheckoutTableUniqueCol>();//唯一约束字段
			List<CheckoutTableMaskingCol> maskingCols = new ArrayList<CheckoutTableMaskingCol>();// 数据校验脱敏字段
			Map<CheckoutTable,String> primaryKeys = new HashMap<CheckoutTable, String>();
			// 获取当前Excel表中所有的sheet
			int sheetNum = xwb.getNumberOfSheets();
			for(int i = 0;i<sheetNum;i++){//遍历sheet
				//获取sheet对象
				Sheet sheet = xwb.getSheetAt(i);
				//获取总行数
				int rowCount = sheet.getLastRowNum();
				//遍历每一行
				for(int r = 0;r<=rowCount;r++){
					if(0==r){
						continue;//跳过首行
					}
					Row row = sheet.getRow(r);
					if(null==row){
						continue;
					}else if(null != row && (null == row.getCell(0)||"".equals(row.getCell(0)))){
						continue;
					}
					
					CheckoutTable checkoutTable = new CheckoutTable();//数据校验表级任务
					CheckoutTableUniqueCol checkoutTableUniqueCol = new CheckoutTableUniqueCol();//唯一约束字段
					CheckoutTableMaskingCol checkoutTableMaskingCol = new CheckoutTableMaskingCol();//数据校验脱敏字段
					//补全表任务的数据
					checkoutTable.setCheckoutTableId(UUIDUtil.getUUID());
					checkoutTable.setCheckoutTaskId(checkoutTask.getCheckoutTaskId());
					checkoutTable.setStatus(0);
					checkoutTable.setThreadCount(checkoutTask.getThreadCount());
					checkoutTable.setCreatedBy(userId);
					checkoutTable.setCreationDate(createDate);
					//补全数据校验脱敏字段的数据
					checkoutTableMaskingCol.setMaskingColId(UUIDUtil.getUUID());
					checkoutTableMaskingCol.setCheckoutTableId(checkoutTable.getCheckoutTableId());
					checkoutTableMaskingCol.setCheckoutCount(checkoutTask.getCheckoutCount());
					checkoutTableMaskingCol.setThreadCount(checkoutTask.getThreadCount());
					checkoutTableMaskingCol.setCreatedBy(userId);
					checkoutTableMaskingCol.setCreationDate(createDate);
					//补全唯一约束字段数据
					checkoutTableUniqueCol.setUniqueColId(UUIDUtil.getUUID());
					checkoutTableUniqueCol.setCheckoutTableId(checkoutTable.getCheckoutTableId());
					checkoutTableUniqueCol.setCreatedBy(userId);
					checkoutTableUniqueCol.setCreationDate(createDate);
					//获取列的数量
					int count = row.getLastCellNum();
					//遍历列
					for (int c = 0; c < count; c++) {
						Cell cell = null;
						int cellType = -1;
						switch (c) {
							case 0:
								cell = row.getCell(0);//源用户
								if(null == cell){
									msg+="第"+(r+1)+"行A列不能为空;";
									continue;
								}
								cellType = cell.getCellType();
								if (cellType == XSSFCell.CELL_TYPE_STRING) {
									checkoutTable.setSourceOwner(cell.getStringCellValue());
									checkoutTableUniqueCol.setAttribute1(cell.getStringCellValue());
								} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
									msg+="第"+(r+1)+"行A列不能为空;";
								} else {
									msg+="第"+(r+1)+"行A列格式不正确;";
								}
								break;
							case 1:
								cell = row.getCell(1);//源表名
								if(null == cell){
									msg+="第"+(r+1)+"行B列不能为空;";
									continue;
								}
								cellType = cell.getCellType();
								if (cellType == XSSFCell.CELL_TYPE_STRING) {
									checkoutTable.setTableName(cell.getStringCellValue());
									checkoutTableUniqueCol.setAttribute2(cell.getStringCellValue());
								} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
									msg+="第"+(r+1)+"行B列不能为空;";
								} else {
									msg+="第"+(r+1)+"行B列格式不正确;";
								}
								break;
							case 2:
								cell = row.getCell(2);//源列名
								if(null == cell){
									msg+="第"+(r+1)+"行C列不能为空;";
									continue;
								}
								cellType = cell.getCellType();
								if (cellType == XSSFCell.CELL_TYPE_STRING) {
									checkoutTableMaskingCol.setMaskingColName(cell.getStringCellValue());
								} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
									msg+="第"+(r+1)+"行C列不能为空;";
								} else {
									msg+="第"+(r+1)+"行C列格式不正确;";
								}
								break;
							case 3:
								cell = row.getCell(3);//表唯一约束字段
								if(null == cell){
									break;
								}
								cellType = cell.getCellType();
								if (cellType == XSSFCell.CELL_TYPE_STRING) {
									checkoutTableUniqueCol.setUniqueColName(cell.getStringCellValue());
								} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
									break;
								} else {
									msg+="第"+(r+1)+"行D列格式不正确;";
								}
								break;
							case 4:
								cell = row.getCell(4);//目标用户
								if(null == cell){
									msg+="第"+(r+1)+"行E列不能为空;";
									continue;
								}
								cellType = cell.getCellType();
								if (cellType == XSSFCell.CELL_TYPE_STRING) {
									checkoutTable.setTargetOwner(cell.getStringCellValue());
									checkoutTableUniqueCol.setAttribute3(cell.getStringCellValue());
								} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
									msg+="第"+(r+1)+"行E列不能为空;";
								} else {
									msg+="第"+(r+1)+"行E列格式不正确;";
								}
								break;
							case 5:
								cell = row.getCell(5);//数据量校验
								if(null == cell){
									msg+="第"+(r+1)+"行F列不能为空;";
									continue;
								}
								cellType = cell.getCellType();
								if (cellType == XSSFCell.CELL_TYPE_STRING) {
									checkoutTableMaskingCol.setDataCountCheckout("校验".equalsIgnoreCase(cell.getStringCellValue())?"Y":"N");
								} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
									msg+="第"+(r+1)+"行F列不能为空;";
								} else {
									msg+="第"+(r+1)+"行F列格式不正确;";
								}
								break;
							case 6:
								cell = row.getCell(6);//去重数据量校验
								if(null == cell){
									msg+="第"+(r+1)+"行G列不能为空;";
									continue;
								}
								cellType = cell.getCellType();
								if (cellType == XSSFCell.CELL_TYPE_STRING) {
									checkoutTableMaskingCol.setDataDistinctCheckout("校验".equalsIgnoreCase(cell.getStringCellValue())?"Y":"N");
								} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
									msg+="第"+(r+1)+"行G列不能为空;";
								} else {
									msg+="第"+(r+1)+"行G列格式不正确;";
								}
								break;
							case 7:
								cell = row.getCell(7);//数据内容校验
								if(null == cell){
									msg+="第"+(r+1)+"行H列不能为空;";
									continue;
								}
								cellType = cell.getCellType();
								if (cellType == XSSFCell.CELL_TYPE_STRING) {
									checkoutTableMaskingCol.setDataContent("校验".equalsIgnoreCase(cell.getStringCellValue())?"Y":"N");
									if("Y".equalsIgnoreCase(checkoutTableMaskingCol.getDataContent())&&null == checkoutTableUniqueCol.getUniqueColName()){
										msg+="第"+(r+1)+"行数据内容校验时表唯一约束字段不能为空;";
										continue;
									}else if("N".equalsIgnoreCase(checkoutTableMaskingCol.getDataContent())&&null == checkoutTableUniqueCol.getUniqueColName()){
										checkoutTableUniqueCol=null;
									}
								} else if (cellType == XSSFCell.CELL_TYPE_BLANK) {
									msg+="第"+(r+1)+"行H列不能为空;";
								} else {
									msg+="第"+(r+1)+"行H列格式不正确;";
								}
								break;
						}
					}
					//判断Map中是否包含该表任务
					if(primaryKeys.containsKey(checkoutTable)){
						checkoutTableMaskingCol.setCheckoutTableId(primaryKeys.get(checkoutTable));
						if(null!=checkoutTableUniqueCol){
							checkoutTableUniqueCol.setCheckoutTableId(primaryKeys.get(checkoutTable));
						}
					}else{
						//放到Map中
						primaryKeys.put(checkoutTable, checkoutTable.getCheckoutTableId());
					}
					//添加到集合中
					if(!tables.contains(checkoutTable)){
						tables.add(checkoutTable);
					}
					if(null!=checkoutTableUniqueCol){
						uniqueCols.add(checkoutTableUniqueCol);
					}
					maskingCols.add(checkoutTableMaskingCol);
				}
			}
			if(null!=msg && !"".equals(msg)){
				return msg;
			}
			//插入表任务
			checkoutTableMapper.insertTables(tables);
			//插入数据校验脱敏字段
			checkoutTableMaskingColMapper.insertMaskingCols(maskingCols);
			if(null!=uniqueCols && uniqueCols.size()>0){
				//插入唯一约束字段
				checkoutTableUniqueColMapper.insertUniqueCols(uniqueCols);
			}
			//插入主任务
			checkoutTaskMapper.insertSelective(checkoutTask);
		} catch (Exception e) {
			e.printStackTrace();
			return "创建任务失败:"+e.getMessage();
		}finally{
			if(is!=null){
				try {
					is.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
		return null;
	}
	
	@Override
	public CheckoutTask selectByPrimaryKey(String id) {
		return checkoutTaskMapper.selectByPrimaryKey(id);
	}

	@Override
	public List<Map<String,Object>> downloadTmp(String taskID) {
		return checkoutTaskMapper.getDownLoadTmp(taskID);
	}
}
