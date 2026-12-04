package com.zhhr.entity;

import com.zhhr.util.HttpUtils;

import java.util.Date;

public class ElementSearchDetails {
    private String elementId;
    
//    private String SEARCH_JAVA_CLASS;
//
//    public String getSEARCH_JAVA_CLASS() {
//		return SEARCH_JAVA_CLASS;
//	}
//
//	public void setSEARCH_JAVA_CLASS(String sEARCHJAVACLASS) {
//		SEARCH_JAVA_CLASS = sEARCHJAVACLASS;
//	}

	private String elementName;

    private String dataSearchPatternValue;

    private String elementType;

    private String searchType;

    private String searchString;

    private String dataSearchPattern;

    private String valueDataType;

    private Integer searchSequence;

    private String description;

    private String createdBy;

    private Date creationDate;

    private String lastUpdatedBy;

    private Date lastUpdateDate;

    private String matchCriteria;

    private String dataSearchString;
    
    private String searchRuleClassName;
    private byte[] searchJavaClass;
    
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

    public String getElementId() {
        return elementId;
    }

    public void setElementId(String elementId) {
        this.elementId = elementId == null ? null : elementId.trim();
    }

    public String getElementName() {
        return elementName;
    }

    public void setElementName(String elementName) {
        this.elementName = elementName == null ? null : elementName.trim();
    }

    public String getDataSearchPatternValue() {
        return dataSearchPatternValue;
    }

    public void setDataSearchPatternValue(String dataSearchPatternValue) {
        this.dataSearchPatternValue = dataSearchPatternValue == null ? null : dataSearchPatternValue.trim();
    }

    public String getElementType() {
        return elementType;
    }

    public void setElementType(String elementType) {
        this.elementType = elementType == null ? null : elementType.trim();
    }

    public String getSearchType() {
        return searchType;
    }

    public void setSearchType(String searchType) {
        this.searchType = searchType == null ? null : searchType.trim();
    }

    public String getSearchString() {
        return searchString;
    }

    public void setSearchString(String searchString) {
        this.searchString = searchString == null ? null : searchString.trim();
    }

    public String getDataSearchPattern() {
        return dataSearchPattern;
    }

    public void setDataSearchPattern(String dataSearchPattern) {
        this.dataSearchPattern = dataSearchPattern == null ? null : dataSearchPattern.trim();
    }

    public String getValueDataType() {
        return valueDataType;
    }

    public void setValueDataType(String valueDataType) {
        this.valueDataType = valueDataType == null ? null : valueDataType.trim();
    }

    public Integer getSearchSequence() {
        return searchSequence;
    }

    public void setSearchSequence(Integer searchSequence) {
        this.searchSequence = searchSequence;
    }

    public String getDescription() {
        return HttpUtils.filterJSKeyword(description);
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy == null ? null : createdBy.trim();
    }

    public Date getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(Date creationDate) {
        this.creationDate = creationDate;
    }

    public String getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(String lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy == null ? null : lastUpdatedBy.trim();
    }

    public Date getLastUpdateDate() {
        return lastUpdateDate;
    }

    public void setLastUpdateDate(Date lastUpdateDate) {
        this.lastUpdateDate = lastUpdateDate;
    }

    public String getMatchCriteria() {
        return matchCriteria;
    }

    public void setMatchCriteria(String matchCriteria) {
        this.matchCriteria = matchCriteria == null ? null : matchCriteria.trim();
    }

    public String getDataSearchString() {
        return dataSearchString;
    }

    public void setDataSearchString(String dataSearchString) {
        this.dataSearchString = dataSearchString == null ? null : dataSearchString.trim();
    }

    public String getSearchRuleClassName() {
		return searchRuleClassName;
	}

	public void setSearchRuleClassName(String searchRuleClassName) {
		this.searchRuleClassName = searchRuleClassName;
	}

	public byte[] getSearchJavaClass() {
		return searchJavaClass;
	}

	public void setSearchJavaClass(byte[] searchJavaClass) {
		this.searchJavaClass = searchJavaClass;
	}

	public String getAttribute1() {
        return attribute1;
    }

    public void setAttribute1(String attribute1) {
        this.attribute1 = attribute1 == null ? null : attribute1.trim();
    }

    public String getAttribute2() {
        return attribute2;
    }

    public void setAttribute2(String attribute2) {
        this.attribute2 = attribute2 == null ? null : attribute2.trim();
    }

    public String getAttribute3() {
        return attribute3;
    }

    public void setAttribute3(String attribute3) {
        this.attribute3 = attribute3 == null ? null : attribute3.trim();
    }

    public String getAttribute4() {
        return attribute4;
    }

    public void setAttribute4(String attribute4) {
        this.attribute4 = attribute4 == null ? null : attribute4.trim();
    }

    public String getAttribute5() {
        return attribute5;
    }

    public void setAttribute5(String attribute5) {
        this.attribute5 = attribute5 == null ? null : attribute5.trim();
    }

    public String getAttribute6() {
        return attribute6;
    }

    public void setAttribute6(String attribute6) {
        this.attribute6 = attribute6 == null ? null : attribute6.trim();
    }

    public String getAttribute7() {
        return attribute7;
    }

    public void setAttribute7(String attribute7) {
        this.attribute7 = attribute7 == null ? null : attribute7.trim();
    }

    public String getAttribute8() {
        return attribute8;
    }

    public void setAttribute8(String attribute8) {
        this.attribute8 = attribute8 == null ? null : attribute8.trim();
    }

    public String getAttribute9() {
        return attribute9;
    }

    public void setAttribute9(String attribute9) {
        this.attribute9 = attribute9 == null ? null : attribute9.trim();
    }

    public String getAttribute10() {
        return attribute10;
    }

    public void setAttribute10(String attribute10) {
        this.attribute10 = attribute10 == null ? null : attribute10.trim();
    }
}