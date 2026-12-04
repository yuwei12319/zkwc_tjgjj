/**
 * 
 */
package com.greenplum.mask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import beans.JavaClassReaderInterface;

/**
 * 按行脱敏。每个行脱敏对应一个 JavaClassReaderInterface 脱敏实例。
 * @author Charles Young
 */
public class RowMasking {

    // 行数据字段数组
	private String[] columns;

	// 行数据字段类型数组
	private int[] columnTypes;

	/**
	 * 脱敏实例和数据字段下标队列映射。
	 * 一个脱敏实例, 可能脱敏多个列。所以每个脱敏实例对应一个数据字段下标队列。数据字段下标队列
	 * 可能只包含一个下标。
	 */
	private Map<JavaClassReaderInterface, List<Integer>> maskMethodMap;

	/**
	 * 构造函数
	 */
	public RowMasking() {
	}

	/**
	 * 构造函数
	 * @param columns 行数据字段数组
	 * @param columnTypes 行数据字段类型数组
	 */
	public RowMasking(String[] columns, int[] columnTypes) {
		this.columns = columns;
		this.columnTypes = columnTypes;
	}

	/**
	 * 构造函数
	 * @param maskMethodPairs 脱敏字段和脱敏实例映射
	 */
	public RowMasking(Map<String, JavaClassReaderInterface> maskMethodPairs) {
		setMaskMethodPairs(maskMethodPairs);
	}

	/**
	 * 
	 * @param columns 行数据字段数组
     * @param columnTypes 行数据字段类型数组
	 * @param maskMethodPairs 脱敏字段和脱敏实例映射
	 */
	public RowMasking(String[] columns, int[] columnTypes, Map<String, JavaClassReaderInterface> maskMethodPairs) {
		this(columns, columnTypes);
		setMaskMethodPairs(maskMethodPairs);
	}

	public void setColumns(String[] columns) {
		this.columns = columns;
	}

	public void setColumnTypes(int[] columnTypes) {
		this.columnTypes = columnTypes;
	}

	/**
	 * 设置脱敏字段和脱敏实例映射。生成脱敏实例和数据字段下标队列映射。因为按脱敏字段遍历会比按字段遍历遍历次数少。
	 * @param maskMethodPairs 脱敏字段和脱敏实例映射
	 */
	public void setMaskMethodPairs(Map<String, JavaClassReaderInterface> maskMethodPairs) {
		maskMethodMap = new HashMap<JavaClassReaderInterface, List<Integer>>();
		if (maskMethodPairs == null)
			return;
		Map<String, Integer> columnIndexMap = new HashMap<String, Integer>();
		for (int i=0; i<columns.length; i++) {
			columnIndexMap.put(columns[i], i);
		}

		// 遍历脱敏字段和脱敏实例映射
		for (Entry<String, JavaClassReaderInterface> maskMethodPair : maskMethodPairs.entrySet()) {
			JavaClassReaderInterface maskMethod = maskMethodPair.getValue();
			String maskField = maskMethodPair.getKey();

			List<Integer> columnIndexs = null;

			int columnIndex = columnIndexMap.get(maskField);

			if ((columnIndexs = maskMethodMap.get(maskMethod)) != null) {
				columnIndexs.add(columnIndex);
			} else {
				columnIndexs = new ArrayList<Integer>();
				columnIndexs.add(columnIndex);
			}
			maskMethodMap.put(maskMethod, columnIndexs);
		}
	}

	/**
	 * 按行脱敏
	 * @param row 被脱敏的数据行
	 * @return 脱敏后的数据行
	 */
	public String mask(String row) {
	    // 使用分隔符(delimiter)拆分字段
		String[] rowValues = row.split(new String(new char[] {0x01}),-1);
		// 脱敏所有字段
		mask(rowValues);
		// 拼接脱敏后的值
		StringBuffer strBuf = new StringBuffer();
		boolean isFirst = true;
		for (String rowValue : rowValues) {
			if (isFirst) {
				isFirst = false;
			} else {
				strBuf.append(new String(new char[] {0x01}));
			}
			strBuf.append(rowValue);
		}
		return strBuf.toString();
	}

	/**
	 * 脱敏
	 * @param row 脱敏数据字段数组
	 */
	public void mask(String[] row) {
		for (Entry<JavaClassReaderInterface, List<Integer>> mme : maskMethodMap.entrySet()) {
			// 取得脱敏实例
		    JavaClassReaderInterface maskMethod = mme.getKey();
		    // 取得该脱敏方法实例下所有需要脱敏的字段的值
			for (int i : mme.getValue()) {
				String newValue = row[i];
				if("\\N".equals(newValue)){
					continue;
				}
				try {
				    // 脱敏一个值
					newValue = MaskMethod.mark(maskMethod, row[i], columnTypes[i]);
				} catch (MaskMethodException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				row[i] = newValue;
			}
		}
	}

}
