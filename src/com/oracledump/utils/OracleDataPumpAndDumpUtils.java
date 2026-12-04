package com.oracledump.utils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.List;
import java.util.Map;

import com.oracledump.bean.OracleDumpBean;
import com.oracledump.bean.OracleFieldType;

/***
 * 数据泵、exp 导出文件对外的工具类。
 *
 * Title: OracleDataPumpAndDumpUtils
 *
 * Description:
 *
 * @author wangmin
 *
 * @date 2020年4月27日
 *
 */
public class OracleDataPumpAndDumpUtils {
//exp 导出第一行数据标识
	private static final String EXPORT = "iEXPORT:";

	private boolean bExpDumpFile = false;

	private OracleDumpCommonUtils utils = null;
	public OracleDataPumpAndDumpUtils( ) {
		
	}
	public OracleDataPumpAndDumpUtils(File file) {
		bExpDumpFile = isExpDumpFile(file);
		if (bExpDumpFile) {
			// exp dump 文件
			utils = new OracleDumpUtils();

		} else {
			// 数据泵文件
			utils = new OracleDataPumpUtils();
		}
	}

	public boolean isbExpDumpFile() {
		return bExpDumpFile;
	}

	/**
	 * * 判断文件是数据泵导出文件、还是exp 导出的文件 true exp 导出文件 false 数据泵导出的文件
	 *
	 * Title: getFileType
	 *
	 * Description:
	 * 
	 * @param file
	 * @return
	 *
	 */
	private boolean isExpDumpFile(File file) {
		BufferedReader reader = null;
		try {
			reader = new BufferedReader(new FileReader(file));
			String line = reader.readLine();
			bExpDumpFile = line.indexOf(EXPORT) > -1 ? true : false;
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			if (reader != null) {
				try {
					reader.close();
				} catch (IOException e1) {
				}
			}
		}
		return bExpDumpFile;
	}

	/**
	 * 获取表信息和数据开始的位置
	 *
	 * Title: geTableInfoAndDataStartIndex
	 *
	 * Description:
	 * 
	 * @param fileName
	 * @return
	 * @throws IOException
	 *
	 */
	public Map<String, OracleDumpBean> geTableInfoAndDataStartIndex(File file) throws IOException {
		Map<String, OracleDumpBean> map = utils.geTableInfoAndDataStartIndex(file);
		;
		return map;
	}

	/**
	 * 获取前 frontLength 条数据
	 *
	 * Title: readRangeTableDatas
	 *
	 * Description:
	 * 
	 * @param raf
	 * @param columNameList
	 * @param fieldTypeList
	 * @param charsetName
	 * @param tableName
	 * @param dataStartIndex
	 * @param frontLength
	 * @return
	 *
	 */
	public List<Map<String, String>> readRangeTableDatas(RandomAccessFile raf, List<String> columNameList,
			List<OracleFieldType> fieldTypeList, String charsetName, String tableName, long dataStartIndex,
			long frontLength) {
		List<Map<String, String>> list = utils.readRangeTableDatas(raf, columNameList, fieldTypeList, charsetName,
				tableName, dataStartIndex, frontLength);
		return list;

	}

	/**
	 * copy dump 文件
	 *
	 * Title: copyOracleDumpFile
	 *
	 * Description:
	 * 
	 * @param sourceFile
	 * @param targetFile
	 * @return
	 *
	 */
	public boolean copyOracleDumpFile(String sourceFile, String targetFile) {
		boolean b = false;

		try {
			// 起作用的代码其实就下面这一行, 参数是linux中要执行的代码
			String shell = "cp  " + sourceFile + "  " + targetFile;
			Runtime.getRuntime().exec(shell).waitFor();
			b = true;
		} catch (IOException e) {
			e.printStackTrace();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}

		return b;
	}
	/**
	 * 通过建表语句，获取列名
	 *
	 * Title: getColumNames
	 *
	 * Description:
	 * 
	 * @param createSql
	 * @return
	 *
	 */
	public List<String> getColumNames(String createSql) {
		
		return utils.getColumNames(getWrapCreateSql(createSql));
	}	
	/**
	 * 根据create sql 语句，获取到字段
	 * 
	 * @param createSql
	 * @return 返回类型 字段
	 */
	public List<OracleFieldType> getColumTypes(String createSql) {
		return utils.getColumTypes(getWrapCreateSql(createSql));
	}
	/***
	 * 字段长度解析 -2 ：所有数据读取完成 -1 ：一行数据读取完成 -3 feff NULL
	 * 
	 * @param raf
	 * @param pos
	 * @param bytes
	 * @return
	 * @throws IOException
	 */
	public Integer readDataLenBytes(RandomAccessFile raf, long pos, byte[] bytes) throws IOException{
		return utils.readDataLenBytes( raf,  pos,  bytes);
	}
	public String readDataValueBytes(RandomAccessFile raf, long pos, byte[] bytes, String charsetName,
			OracleFieldType fieldType) throws IOException {
		return utils.readDataValueBytes( raf,  pos, bytes,  charsetName,fieldType);	
	}
	public byte[] paseDumpBytesNumber(String numberStr) {
		return utils.paseDumpBytesNumber(numberStr);
	}
	/**
	 * 根据create sql 语句，获取到字段类型
	 * 
	 * @param createSql
	 * @return 返回类型 <key:字段：value=字段类型
	 */
	public Map<String, String> getTableColumnNameAndType(String createSql) {
		
		return utils.getTableColumnNameAndType(getWrapCreateSql(createSql));
	}
	private String getWrapCreateSql(String createSql) {
		if (!bExpDumpFile) {
			//
			createSql+=") TABLESPACE";
		}
		return createSql;
	}
public static void main(String[] args) throws Exception {
	String path="D:\\usr\\datapump\\bjbank_expdp_custom.dmp";
	File file=new File(path);
	OracleDataPumpAndDumpUtils uitls=new OracleDataPumpAndDumpUtils(file);
	String createSql="CREATE TABLE CUSTOM ( NUM NUMBER (22)  NOT NULL , CHINESE_NAME VARCHAR2 (15)  , CHINESE_ID VARCHAR2 (18)  , ADDRESS VARCHAR2 (100)  , MAIL VARCHAR2 (100)  , MOBILE VARCHAR2 (11)  , COMPANY VARCHAR2 (100)  , CHINESE_NAME1 VARCHAR2 (15)  , CHINESE_ID1 VARCHAR2 (18)  , MAIL1 VARCHAR2 (100)  , MOBILE1 VARCHAR2 (11)  )";

	createSql+=") TABLESPACE";
	//	createSql = createSql.substring(createSql.indexOf("(") + 1,
//			createSql.indexOf(")  PCTFREE") == -1 ? createSql.indexOf(") TABLESPACE")
//					: createSql.indexOf(")  PCTFREE"))	
	
	System.out.println("-->"+(createSql.indexOf("(") + 1));
	System.out.println("-->"+(createSql.indexOf(")  PCTFREE") ));
	System.out.println("-->"+(createSql.indexOf(") TABLESPACE")) );
	//uitls.getTableColumnNameAndType(createSql);
	}
}
