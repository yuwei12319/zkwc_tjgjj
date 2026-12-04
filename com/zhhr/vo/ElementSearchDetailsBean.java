package com.zhhr.vo;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;

public class ElementSearchDetailsBean {


	    private String elementType;

	    private String searchType;

	    private String searchString;



	    private String valueDataType;

	    private Integer searchSequence;




	    public String getElementType() {
			return elementType;
		}
		public void setElementType(String elementType) {
			this.elementType = elementType;
		}
		public String getSearchType() {
			return searchType;
		}
		public void setSearchType(String searchType) {
			this.searchType = searchType;
		}
		public String getSearchString() {
			return searchString;
		}
		public void setSearchString(String searchString) {
			this.searchString = searchString;
		}
		public String getValueDataType() {
			return valueDataType;
		}
		public void setValueDataType(String valueDataType) {
			this.valueDataType = valueDataType;
		}
		public Integer getSearchSequence() {
			return searchSequence;
		}
		public void setSearchSequence(Integer searchSequence) {
			this.searchSequence = searchSequence;
		}
		public String getLastUpdatedBy() {
			return lastUpdatedBy;
		}
		public void setLastUpdatedBy(String lastUpdatedBy) {
			this.lastUpdatedBy = lastUpdatedBy;
		}
		public String getDataSearchString() {
			return dataSearchString;
		}
		public void setDataSearchString(String dataSearchString) {
			this.dataSearchString = dataSearchString;
		}
		public String getAttribute1() {
			return attribute1;
		}
		public void setAttribute1(String attribute1) {
			this.attribute1 = attribute1;
		}
		public String getAttribute2() {
			return attribute2;
		}
		public void setAttribute2(String attribute2) {
			this.attribute2 = attribute2;
		}
		public String getAttribute3() {
			return attribute3;
		}
		public void setAttribute3(String attribute3) {
			this.attribute3 = attribute3;
		}
		public String getAttribute4() {
			return attribute4;
		}
		public void setAttribute4(String attribute4) {
			this.attribute4 = attribute4;
		}
		public String getAttribute5() {
			return attribute5;
		}
		public void setAttribute5(String attribute5) {
			this.attribute5 = attribute5;
		}
		public String getAttribute6() {
			return attribute6;
		}
		public void setAttribute6(String attribute6) {
			this.attribute6 = attribute6;
		}
		public String getAttribute7() {
			return attribute7;
		}
		public void setAttribute7(String attribute7) {
			this.attribute7 = attribute7;
		}
		public String getAttribute8() {
			return attribute8;
		}
		public void setAttribute8(String attribute8) {
			this.attribute8 = attribute8;
		}
		public String getAttribute9() {
			return attribute9;
		}
		public void setAttribute9(String attribute9) {
			this.attribute9 = attribute9;
		}
		public String getAttribute10() {
			return attribute10;
		}
		public void setAttribute10(String attribute10) {
			this.attribute10 = attribute10;
		}
		private String lastUpdatedBy;


	    private String dataSearchString;

	    private String attribute1;

	    private String attribute2;

	    private String attribute3;

	    private String attribute4;

	    private String attribute5;

	    private String attribute6;

	    private String attribute7;

	    private String attribute8;

	    private String attribute9;

	    private String attribute10;
	private String elementId;
	public String getElementId() {
		return elementId;
	}
	public void setElementId(String elementId) {
		this.elementId = elementId;
	}
	private String elementName;
	private String dataSearchPatternValue;
	private String dataSearchPattern;
	private String description;
	private String matchCriteria;
	 @DateTimeFormat(pattern="yyyy-MM-dd")
	private Date lastUpdateDate;

	public String getCreatedBy() {
		return createdBy;
	}
	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}
	public Date getLastUpdateDate() {
		return lastUpdateDate;
	}
	public void setLastUpdateDate(Date lastUpdateDate) {
		this.lastUpdateDate = lastUpdateDate;
	}
	public Date getCreationDate() {
		return creationDate;
	}
	public void setCreationDate(Date creationDate) {
		this.creationDate = creationDate;
	}
	@DateTimeFormat(pattern="yyyy-MM-dd")
	 private Date  creationDate;
	 private String createdBy;
	 
	public String getElementName() {
		return elementName;
	}
	public void setElementName(String elementName) {
		this.elementName = elementName;
	}
	public String getDataSearchPatternValue() {
		return dataSearchPatternValue;
	}
	public void setDataSearchPatternValue(String dataSearchPatternValue) {
		this.dataSearchPatternValue = dataSearchPatternValue;
	}
	public String getDataSearchPattern() {
		return dataSearchPattern;
	}
	public void setDataSearchPattern(String dataSearchPattern) {
		this.dataSearchPattern = dataSearchPattern;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public String getMatchCriteria() {
		return matchCriteria;
	}
	public void setMatchCriteria(String matchCriteria) {
		this.matchCriteria = matchCriteria;
	}

}
