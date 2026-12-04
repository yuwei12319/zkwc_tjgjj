package com.zhhr.vo;

public class ScanSourceSumVo {
	
	//数据库敏感对象个数
	private long DBSum;
	
	//大数据库敏感对象个数
	private long BigDBSum;
	
	//文件敏感对象个数
	private long FileSum;
	//敏感数据总量
	private long MaskingSum;

	public long getDBSum() {
		return DBSum;
	}

	public void setDBSum(long dBSum) {
		DBSum = dBSum;
	}

	public long getBigDBSum() {
		return BigDBSum;
	}

	public void setBigDBSum(long bigDBSum) {
		BigDBSum = bigDBSum;
	}

	public long getFileSum() {
		return FileSum;
	}

	public void setFileSum(long fileSum) {
		FileSum = fileSum;
	}

	public long getMaskingSum() {
		return MaskingSum;
	}

	public void setMaskingSum(long maskingSum) {
		MaskingSum = maskingSum;
	}

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
