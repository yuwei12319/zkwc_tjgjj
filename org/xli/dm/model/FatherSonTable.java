package org.xli.dm.model;

import java.util.ArrayList;
import java.util.List;

import org.xli.dm.service.ATableNameAnalyzService;

public class FatherSonTable {
	
	private String fatherTableName;
	private String fatherTableLab;
	private List<String> sonTableName;
	private String defaultTableName;
	private List<ColumnInfo> columnInfos;
	//是否校验 如果没有校验则columnInfo=null
	private boolean isVerify = false;
	//默认子表是不是空表
	private boolean sonEmpty = true;
	//父子表规则
	private ATableNameAnalyzService aTableNameAnalyzService;
	
	public String getFatherTableName() {
		return fatherTableName;
	}

	public void setFatherTableName(String fatherTableName) {
		this.fatherTableName = fatherTableName;
	}

	public List<String> getSonTableName() {
		return sonTableName;
	}
	
	public void setSonTableName(List<String> sonTableName) {
		this.sonTableName = sonTableName;
	}

	public void addSonTableName(String sTableName) {
		if(sonTableName == null){
			sonTableName = new ArrayList<String>();
			defaultTableName = sTableName;
		}
		this.sonTableName.add(sTableName) ;
	}

	public String getDefaultTableName() {
		return defaultTableName;
	}

	public void setDefaultTableName(String defaultTableName) {
		this.defaultTableName = defaultTableName;
	}

	public List<ColumnInfo> getColumnInfos() {
		return columnInfos;
	}

	public void addColumnInfo(ColumnInfo columnInfo) {
		if(columnInfos == null){
			columnInfos = new ArrayList<ColumnInfo>();
			isVerify = true;
		}
		columnInfos.add(columnInfo);
	}

	public boolean isVerify() {
		return isVerify;
	}

	public void setVerify(boolean isVerify) {
		this.isVerify = isVerify;
	}

	public String getFatherTableLab() {
		return fatherTableLab;
	}

	public void setFatherTableLab(String fatherTableLab) {
		this.fatherTableLab = fatherTableLab;
	}

	public boolean isSonEmpty() {
		return sonEmpty;
	}

	public void setSonEmpty(boolean sonEmpty) {
		this.sonEmpty = sonEmpty;
	}

	public ATableNameAnalyzService getaTableNameAnalyzService() {
		return aTableNameAnalyzService;
	}

	public void setaTableNameAnalyzService(
			ATableNameAnalyzService aTableNameAnalyzService) {
		this.aTableNameAnalyzService = aTableNameAnalyzService;
	}

	@Override
	public String toString() {
		return "FatherSonTable [fatherTableName=" + fatherTableName
				+ ", fatherTableLab=" + fatherTableLab + ", sonTableName="
				+ sonTableName + ", defaultTableName=" + defaultTableName
				+ ", columnInfos=" + columnInfos + ", isVerify=" + isVerify
				+ ", sonEmpty=" + sonEmpty + ", aTableNameAnalyzService="
				+ aTableNameAnalyzService + "]";
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result
				+ ((fatherTableLab == null) ? 0 : fatherTableLab.hashCode());
		result = prime * result
				+ ((fatherTableName == null) ? 0 : fatherTableName.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		FatherSonTable other = (FatherSonTable) obj;
		if (fatherTableLab == null) {
			if (other.fatherTableLab != null)
				return false;
		} else if (!fatherTableLab.equals(other.fatherTableLab))
			return false;
		if (fatherTableName == null) {
			if (other.fatherTableName != null)
				return false;
		} else if (!fatherTableName.equals(other.fatherTableName))
			return false;
		return true;
	}

	public static class ColumnInfo{
		private String tableName;
		//相对于父表多余的字段
		private List<String> unnecessaryColumn = new ArrayList<String>();
		//相对于父表缺少的字段
		private List<String> lackColumn = new ArrayList<String>();
		//字段名称一样，但是类型不一样
		private List<String> diffColumn = new ArrayList<String>();
		public String getTableName() {
			return tableName;
		}
		public void setTableName(String tableName) {
			this.tableName = tableName;
		}
		public List<String> getUnnecessaryColumn() {
			return unnecessaryColumn;
		}
		public void addUnnecessaryColumn(String unnecessaryColumnName) {
			this.unnecessaryColumn.add(unnecessaryColumnName);
		}
		public List<String> getLackColumn() {
			return lackColumn;
		}
		public void addLackColumn(String lackColumnName) {
			this.lackColumn.add(lackColumnName);
		}
		public List<String> getDiffColumn() {
			return diffColumn;
		}
		public void addDiffColumn(String diffColumnName) {
			this.diffColumn.add(diffColumnName);
		}
		@Override
		public String toString() {
			return "ColumnInfo [tableName=" + tableName
					+ ", unnecessaryColumn=" + unnecessaryColumn
					+ ", diffColumn=" + diffColumn
					+ ", lackColumn=" + lackColumn + "]";
		}
	}
}
