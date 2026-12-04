package org.xli.dm.service;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.xli.dm.factory.DataServiceFactory;
import org.xli.dm.model.FatherSonTable;


public abstract class ATableNameAnalyzService {

	//本次非子表信息（父表已被移除）
	private Map<String,String> noSonTable = new HashMap<String,String>();
	//本次子表信息（包括父表）
	private List<FatherSonTable> sonTable = new ArrayList<FatherSonTable>();
	//此次所有表信息
	private List<FatherSonTable> fstList  ;
	//
	private Map<String,FatherSonTable> fstMap = new HashMap<String,FatherSonTable>();
	//规则表达，用于匹配表名是否符合该表达式
	public abstract String getReg();
	//替换规则，获取表达式可获取的内容，并以此字符串进行替换
	public abstract String getReplace();
	//将规则表达式获取来的字符串进行处理，以用于比较
	public abstract String getCompareString(String matcherGroupString);
	//获取父表规则表达式
	public abstract String getFatherReg();
	//获取比较数字的group序号 matcher.group(sortNum)
	public int getSortNum(){
		return 1;
	}
	//获取该表达式中替换成父表的groupNummatcher.group(fatherNum)
	public int getFatherNum(){
		return 1;
	}

	//获取本次所有表信息
	public List<FatherSonTable> getFatherSonTableName() {
		fstList = new ArrayList<FatherSonTable>( fstMap.values());
		return fstList;
	}
	
	//获取本次非关联表名（本次查询出的子表和父表已剔除）
	public List<String> getNoSonTable(){
		return new ArrayList<String>(noSonTable.values());
	}
	
	//获取本次关联表信息（本次查询出的子表和父表）
	public List<FatherSonTable> getSonTableInfo(){
		return sonTable;
	}

	/**
	 * 
	 * @param dataTable
	 * @param conn
	 * @param dbType
	 */
	public void execute(List<String> dataTable,Connection conn,String user,String dbType) {
		if(dataTable == null){
			throw new java.lang.RuntimeException("tableName must not null !");
		}
		String regex=getReg();
		Pattern p =Pattern.compile(regex);
		for(String str:dataTable){
			Matcher matcher= p.matcher(str.toUpperCase());
			FatherSonTable fst = null;
			if(matcher.find()){
				//获取父类名称
				String changeStr = matcher.group(getFatherNum());//样例 _20170612
				String key = str.toUpperCase().replace(changeStr, getReplace());
				fst = fstMap.get(key);
				if(fst == null){
					fst = new  FatherSonTable();
					fstMap.put(key, fst);
				}else{
					noSonTable.remove(key);
				}
				fst.addSonTableName(str);
				//第一次记录子表信息
				if(fst.getSonTableName().size()==1){
					fst.setFatherTableLab(key);
					sonTable.add(fst);
				}
				fst.setaTableNameAnalyzService(this);
			}else{
				fst = fstMap.get(str.toUpperCase());
				//首次创建对象 需要在noSonTable中记录，并记录在fstMap中
				if(fst == null){
					fst = new  FatherSonTable();
					fstMap.put(str.toUpperCase(), fst);
					noSonTable.put(str.toUpperCase(),str);
				}
				fst.setFatherTableName(str);
			}
		}
	}
	
	/**
	 * 满足此规则则返回FatherSonTable对象，不满足则返回空
	 * @param sonTableName
	 * @param conn
	 * @param dbType
	 * @return
	 */
	public FatherSonTable getFatherTableName(String user,String sonTableName,Connection conn,String dbType){
		sonTableName = sonTableName.toUpperCase();
		FatherSonTable fst = null;
		String regex=getReg();
		Pattern p =Pattern.compile(regex);
		Matcher matcher= p.matcher(sonTableName);
		boolean exist = matcher.find();
		if(exist){//证明符合规则
			fst = new FatherSonTable();
			String changeStr = matcher.group(getFatherNum());//样例 _20170612
			String key = sonTableName.replace(changeStr, getReplace());
			String faTabName = DataServiceFactory.getIDataService(dbType).getFatherTableName(user, conn, key);
			fst.addSonTableName(sonTableName);
			fst.setDefaultTableName(sonTableName);
			if(faTabName != null){//有父
				fst.setFatherTableName(faTabName);
			}else{//无父
				fst.setFatherTableLab(key);
			}
		}
		return fst;
	}
	
	/**
	 * 获取规则表达替换成替换规则的表达式
	 * @return
	 */
//	public String getFatherReg(){
//		String regex=".*\\((.*?)\\).*";
//		Pattern p =Pattern.compile(regex);
//		Matcher matcher= p.matcher(getReg());
//		matcher.find();
//		String reg = getReg().replace(matcher.group(1), getReplace());
//		return reg;
//	}
	
	/**
	 * 获取父类的关键字
	 * @param tableName
	 * @return
	 */
	public String getFatherTableNamePrefix(String tableName){
		String regex=getFatherReg();
		Pattern p =Pattern.compile(regex);
		Matcher matcher= p.matcher(tableName);
		if(matcher.find()){
			return tableName.replace(getReplace(), "");
		}
		return null;
	}
	
	/**
	 * 根据父类名称分析tableName
	 * @param tableName
	 * @param dataTable
	 * @return
	 */
	public List<FatherSonTable> analyzTableNameByFather(String tableName,List<String> dataTable){
		tableName = tableName.toUpperCase();
		List<FatherSonTable> list = null;
		String regex = getFatherReg();
		Pattern p = Pattern.compile(regex);
		Matcher matcher = p.matcher(tableName);
		if(matcher.find()){
			regex = getReg();
			p = Pattern.compile(regex);
			list = new ArrayList<FatherSonTable>();
			for(String tabName:dataTable){
				matcher = p.matcher(tabName);
				if(matcher.find()){
					FatherSonTable fatherSonTable = new FatherSonTable();
					fatherSonTable.setFatherTableName(tableName);
					fatherSonTable.addSonTableName(tabName);
					fatherSonTable.setDefaultTableName(tabName);
					list.add(fatherSonTable);
				}
			}
		}
		return list;
	}
}
