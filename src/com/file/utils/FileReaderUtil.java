package com.file.utils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import com.google.gson.Gson;

public class FileReaderUtil {

	
	/**
	 * 获取一个普通文本文件的总行数
	 * @param f
	 * @return
	 * @throws IOException
	 */
	public static long getNormalTxtTotalLine(File f) throws IOException {
		long line = 0;
		if(f.exists() && !f.isDirectory()) {
			LineNumberReader reader = new LineNumberReader(new FileReader(f));
			String s = null;
			while((s=reader.readLine())!=null) {
				line = line + 1;
			}
			reader.close();
		}		
		return line;
	}
	
	/**
	 * 读取特定行数的内容
	 * @param f
	 * @param lineCount
	 * @return
	 * @throws IOException
	 */
	public static List<String> getNormalTxtContent(File f, int lineCount, String charsetName)throws IOException{
		List<String> contentList = null;
		if(f.exists() && !f.isDirectory()) {
			InputStreamReader isr = new InputStreamReader(new FileInputStream(f), charsetName);
			BufferedReader reader = new BufferedReader(isr);		
			long line = 0;
			String s = null;
			while((s=reader.readLine())!=null) {
				line = line + 1;
				if(line>lineCount) {
					break;
				}
				if(contentList==null) {
					contentList = new ArrayList<String>();
				}
				contentList.add(s);
			}
			reader.close();
		}		
		return contentList;
	}
	
	/**
	 * 获取一个普通文本文件指定行号的内容
	 * @param f
	 * @param lineNum
	 * @return
	 * @throws IOException 
	 */
	public static String readNormalTxtFile(File f,int lineNum) throws IOException {
		String s = null;
		if(f.exists() && !f.isDirectory()) {
			BufferedReader reader = new BufferedReader(new FileReader(f));		
			long line = 0;
			while((s=reader.readLine())!=null) {
				line = line + 1;
				if(line==lineNum) {
					break;
				}
			}
			reader.close();
		}		
		return s;
	}
	
	
	public static long getExcelTotalSheet(File f) {
		int sheetCount = 0;
		if(f!=null && f.exists()) {
			Workbook wb = null;
			try {
				wb = WorkbookFactory.create(new FileInputStream(f));
				if(wb!=null) {
					sheetCount = wb.getNumberOfSheets();
				}
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		return sheetCount;
	}
	
	
	public static long getExcelTotalRow(File f , int sheetNum) {
		int rowCount = 0;
		if(f!=null && f.exists()) {
			Workbook wb = null;
			try {
				wb = WorkbookFactory.create(new FileInputStream(f));
				org.apache.poi.ss.usermodel.Sheet sheet = wb.getSheetAt(sheetNum-1);
		        if(sheet!=null) {
		        	rowCount = sheet.getLastRowNum()+1;//因为getLastRowNum返回的是最后一个行的行号，不是总的行数
		        }
			} catch (Exception e) {
				e.printStackTrace();
			}
		}		
		return rowCount;
	}
	
	
	public static long getExcelTotalCellNum(File f,int sheetNum, int rowNum) {
		int cellNumCount = 0;
		if(f!=null && f.exists()) {
			Workbook wb = null;
			try {
				wb = WorkbookFactory.create(new FileInputStream(f));
				org.apache.poi.ss.usermodel.Sheet sheet = wb.getSheetAt(sheetNum-1);
		        if(sheet!=null) {
		        	Row row = sheet.getRow(rowNum-1);
		        	cellNumCount = row.getLastCellNum();
		        }
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		
		return cellNumCount;
	}
	
	
	public static void main(String[] args) throws Exception{
		
	}
	
	
}
