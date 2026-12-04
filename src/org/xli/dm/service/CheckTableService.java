package org.xli.dm.service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.xli.dm.model.FatherSonTable;
import org.xli.dm.service.impl.TableNameAnalyz4YyyyMmDdHh;

public class CheckTableService {
	
	/**
	 * 子表排序
	 * @param fatherSonTable
	 * @return
	 */
	public static FatherSonTable sort4Son(FatherSonTable fatherSonTable){
		if(fatherSonTable.getSonTableName() != null && fatherSonTable.getSonTableName().size() > 0){
			List<String> sonTableNames = new ArrayList<String>();
			fatherSonTable.getSonTableName();
			//直接插入排序
			for(String sonTableName:fatherSonTable.getSonTableName()){
				sonTableNames = insertSort(sonTableNames,0,sonTableNames.size()-1,sonTableName,fatherSonTable.getaTableNameAnalyzService());
			}
			
			fatherSonTable.setSonTableName(sonTableNames);
		}
		return fatherSonTable;
	}
	
	/**
	 * 直接插入排序
	 * @param data
	 * @param start
	 * @param end
	 * @param value
	 * @param aTableNameAnalyzService
	 * @return
	 */
	private static List<String> insertSort(List<String> data,int start, int end,String value,ATableNameAnalyzService aTableNameAnalyzService){
		if(start < end){//如果start<end
			String str = data.get(start+(end-start)/2);
			int compareFlag = compare(str,value, aTableNameAnalyzService);
			if(compareFlag == 1){
				insertSort(data, start+(end-start)/2+1, end, value, aTableNameAnalyzService);
			}else if(compareFlag ==0){
				data.add(start+(end-start)/2,value);
			}else if(compareFlag == -1){
				insertSort(data, start, start+(end-start)/2-1, value, aTableNameAnalyzService);
			}
		}else if(start == end){//如果start == end
			String str = data.get(start);
			int compareFlag = compare(str,value, aTableNameAnalyzService);
			if(compareFlag == 1){//str
				data.add(start+1, value);
			}else if(compareFlag ==0){
				data.add(start, value);
			}else if(compareFlag == -1){
				data.add(start, value);
			}
		}else{//如果start>end 
			data.add(start, value);
		}
		return data;
	}
	
	/**
	 * 比较表名中数字大小，
	 * 1 tableName1大
	 * 0 一样大
	 * -1 tableName2大
	 * @param tableName1
	 * @param tableName2
	 * @param aTableNameAnalyzService
	 * @return
	 */
	private static int compare(String tableName1,String tableName2,ATableNameAnalyzService aTableNameAnalyzService){
		if(tableName1 == null){
			return -1;
		}
		if(tableName2 == null){
			return 1;
		}
		if(tableName1.equals(tableName2)){
			return 0;
		}
		
		String regex=aTableNameAnalyzService.getReg();
		Pattern p =Pattern.compile(regex);
		Matcher matcher= p.matcher(tableName1.toUpperCase());
		matcher.find();
		String compareStr1 =aTableNameAnalyzService. getCompareString(matcher.group(aTableNameAnalyzService.getSortNum()));
		
		matcher= p.matcher(tableName2.toUpperCase());
		matcher.find();
		String compareStr2 = aTableNameAnalyzService.getCompareString(matcher.group(aTableNameAnalyzService.getSortNum()));
		
		if(Long.parseLong(compareStr1)>Long.parseLong(compareStr2)){
			return 1;
		}else{
			return -1;
		}
	}
	
	
	public static void main(String[] args){
		FatherSonTable fatherSonTable = new FatherSonTable ();
		fatherSonTable.setaTableNameAnalyzService(new TableNameAnalyz4YyyyMmDdHh());
		fatherSonTable.addSonTableName("YUWTEST1_2018011911");
		fatherSonTable.addSonTableName("YUWTEST1_2018011722");
//		fatherSonTable.setaTableNameAnalyzService(new TableNameAnalyz4YyyyMmDd());
//		fatherSonTable.addSonTableName("TEST_20171222");
//		fatherSonTable.addSonTableName("TEST_20171223");
//		fatherSonTable.addSonTableName("TEST_20171224");
//		fatherSonTable.addSonTableName("TEST_20171225");
//		fatherSonTable.addSonTableName("TEST_20171226");
//		fatherSonTable.addSonTableName("TEST_20171230");
//		fatherSonTable.addSonTableName("TEST_20171231");
//		fatherSonTable.addSonTableName("TEST_20171227");
//		fatherSonTable.addSonTableName("TEST_20171228");
//		fatherSonTable.addSonTableName("TEST_20171230");
//		fatherSonTable.addSonTableName("TEST_20171229");
//		fatherSonTable.addSonTableName("TEST_20180101");
		System.out.println(sort4Son( fatherSonTable).getSonTableName());
	}

}
