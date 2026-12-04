package org.xli.dm.model;

public class Parameter {
	
	public void updateParameter(Parameter parameter){
		this.examineCount = parameter.isExamineCount();
	}

	/**
	 * 检查数据量
	 * true检查
	 * false不检查
	 */
	private boolean examineCount;
	
	public boolean isExamineCount() {
		return examineCount;
	}

	public void setExamineCount(boolean examineCount) {
		this.examineCount = examineCount;
	}
	
	/**
	 * 检查hive view
	 * true检查
	 * false不检查
	 */
	private boolean checkHiveView;

	public boolean isCheckHiveView() {
		return checkHiveView;
	}

	public void setCheckHiveView(boolean checkHiveView) {
		this.checkHiveView = checkHiveView;
	}
}
