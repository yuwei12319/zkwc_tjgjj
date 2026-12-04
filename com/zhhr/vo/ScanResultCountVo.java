package com.zhhr.vo;

import java.util.List;

/**
 * 扫描数量量
 * @author yuw
 */
public class ScanResultCountVo {
	
	//今日新增敏感数据
	private long todaySum;
	//昨日新增敏感数据
	private long yesterdaySum;
	//本周新增敏感数据
	private long weekSum;
	//本月新增敏感数据
	private long monthSum;
	//备用数据量1
	private long count1;
	//备用数据量2
	private long count2;
	//备用数据量3
	private long count3;
	//备用数据量4
	private long count4;
	//备用数据量5
	private String count5;
	//备用数据量6
	private String count6;
	//备用数据量7
	private long count7;
	
	private double elementRate;
	
	private List<ScanResultCountVo> scanResultCountVos;

	public List<ScanResultCountVo> getScanResultCountVos() {
		return scanResultCountVos;
	}
	public void setScanResultCountVos(List<ScanResultCountVo> scanResultCountVos) {
		this.scanResultCountVos = scanResultCountVos;
	}
	public long getYesterdaySum() {
		return yesterdaySum;
	}
	public void setYesterdaySum(long yesterdaySum) {
		this.yesterdaySum = yesterdaySum;
	}
	public long getTodaySum() {
		return todaySum;
	}
	public void setTodaySum(long todaySum) {
		this.todaySum = todaySum;
	}
	public long getWeekSum() {
		return weekSum;
	}
	public void setWeekSum(long weekSum) {
		this.weekSum = weekSum;
	}
	public long getMonthSum() {
		return monthSum;
	}
	public void setMonthSum(long monthSum) {
		this.monthSum = monthSum;
	}
	public long getCount1() {
		return count1;
	}
	public void setCount1(long count1) {
		this.count1 = count1;
	}
	public long getCount2() {
		return count2;
	}
	public void setCount2(long count2) {
		this.count2 = count2;
	}
	public long getCount3() {
		return count3;
	}
	public void setCount3(long count3) {
		this.count3 = count3;
	}
	public long getCount4() {
		return count4;
	}
	public void setCount4(long count4) {
		this.count4 = count4;
	}


	public long getCount7() {
		return count7;
	}
	public void setCount7(long count7) {
		this.count7 = count7;
	}
	public String getCount5() {
		return count5;
	}
	public void setCount5(String count5) {
		this.count5 = count5;
	}
	public String getCount6() {
		return count6;
	}
	public void setCount6(String count6) {
		this.count6 = count6;
	}
	public double getElementRate() {
		return elementRate;
	}
	public void setElementRate(double elementRate) {
		this.elementRate = elementRate;
	}
	
}
