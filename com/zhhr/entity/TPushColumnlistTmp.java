package com.zhhr.entity;

import com.sinohuarui.utils.DateUtil;

import java.util.Date;

public class TPushColumnlistTmp {
    private String columnId;

    private String columnName;

    private String columnCode;

    private String classfierId;

    private String datamean;

    private String isKey;

    private String isForeign;

    private String isNull;

    private String initialValue;

    private String isUnique;

    private String isIncrement;

    private String dataType;

    private String length;

    private String dicimalPlace;

    private String dictGroupId;

    private String desenType;

    private String desenCertiType;

    private String columnOrder;

    private String annotation;

    private String tableViewCode;

    private String versionId;

    private String tableViewId;

    private String createTime = DateUtil.dateTimeFormatter(new Date());

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getColumnId() {
        return columnId;
    }

    public void setColumnId(String columnId) {
        this.columnId = columnId == null ? null : columnId.trim();
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName == null ? null : columnName.trim();
    }

    public String getColumnCode() {
        return columnCode;
    }

    public void setColumnCode(String columnCode) {
        this.columnCode = columnCode == null ? null : columnCode.trim();
    }

    public String getClassfierId() {
        return classfierId;
    }

    public void setClassfierId(String classfierId) {
        this.classfierId = classfierId == null ? null : classfierId.trim();
    }

    public String getDatamean() {
        return datamean;
    }

    public void setDatamean(String datamean) {
        this.datamean = datamean == null ? null : datamean.trim();
    }

    public String getIsKey() {
        return isKey;
    }

    public void setIsKey(String isKey) {
        this.isKey = isKey == null ? null : isKey.trim();
    }

    public String getIsForeign() {
        return isForeign;
    }

    public void setIsForeign(String isForeign) {
        this.isForeign = isForeign == null ? null : isForeign.trim();
    }

    public String getIsNull() {
        return isNull;
    }

    public void setIsNull(String isNull) {
        this.isNull = isNull == null ? null : isNull.trim();
    }

    public String getInitialValue() {
        return initialValue;
    }

    public void setInitialValue(String initialValue) {
        this.initialValue = initialValue == null ? null : initialValue.trim();
    }

    public String getIsUnique() {
        return isUnique;
    }

    public void setIsUnique(String isUnique) {
        this.isUnique = isUnique == null ? null : isUnique.trim();
    }

    public String getIsIncrement() {
        return isIncrement;
    }

    public void setIsIncrement(String isIncrement) {
        this.isIncrement = isIncrement == null ? null : isIncrement.trim();
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType == null ? null : dataType.trim();
    }

    public String getLength() {
        return length;
    }

    public void setLength(String length) {
        this.length = length == null ? null : length.trim();
    }

    public String getDicimalPlace() {
        return dicimalPlace;
    }

    public void setDicimalPlace(String dicimalPlace) {
        this.dicimalPlace = dicimalPlace == null ? null : dicimalPlace.trim();
    }

    public String getDictGroupId() {
        return dictGroupId;
    }

    public void setDictGroupId(String dictGroupId) {
        this.dictGroupId = dictGroupId == null ? null : dictGroupId.trim();
    }

    public String getDesenType() {
        return desenType;
    }

    public void setDesenType(String desenType) {
        this.desenType = desenType == null ? null : desenType.trim();
    }

    public String getDesenCertiType() {
        return desenCertiType;
    }

    public void setDesenCertiType(String desenCertiType) {
        this.desenCertiType = desenCertiType == null ? null : desenCertiType.trim();
    }

    public String getColumnOrder() {
        return columnOrder;
    }

    public void setColumnOrder(String columnOrder) {
        this.columnOrder = columnOrder == null ? null : columnOrder.trim();
    }

    public String getAnnotation() {
        return annotation;
    }

    public void setAnnotation(String annotation) {
        this.annotation = annotation == null ? null : annotation.trim();
    }

    public String getTableViewCode() {
        return tableViewCode;
    }

    public void setTableViewCode(String tableViewCode) {
        this.tableViewCode = tableViewCode == null ? null : tableViewCode.trim();
    }

    public String getVersionId() {
        return versionId;
    }

    public void setVersionId(String versionId) {
        this.versionId = versionId == null ? null : versionId.trim();
    }

    public String getTableViewId() {
        return tableViewId;
    }

    public void setTableViewId(String tableViewId) {
        this.tableViewId = tableViewId == null ? null : tableViewId.trim();
    }
}