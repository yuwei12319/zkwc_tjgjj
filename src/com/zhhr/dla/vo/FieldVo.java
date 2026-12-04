package com.zhhr.dla.vo;

public class FieldVo {
    //字段名称                                                                
    private String fieldName;
    //字段备注
    private String fieldRemark;
    //字段类型
    private String fieldType;                                             
    //字段序号                                                                
    private String fieldSortNum;                                          
    //是否是主键                                                               
    private String isKey;                                                 
    //是否非空                                                                
    private String isNull;                                                
    //脱敏类型                                                                
    private String tuominType;

    private String sysName;

    private String ownerName;

    private String tableName;

    public String getSysName() {
        return sysName;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public void setSysName(String sysName) {
        this.sysName = sysName;
    }

    public String getFieldRemark() {
        return fieldRemark;
    }

    public void setFieldRemark(String fieldRemark) {
        this.fieldRemark = fieldRemark;
    }

    public String getFieldName() {
        return fieldName;                                                 
    }                                                                     
                                                                          
    public void setFieldName(String fieldName) {                          
        this.fieldName = fieldName;                                       
    }                                                                     
                                                                          
    public String getFieldType() {                                        
        return fieldType;                                                 
    }                                                                     
                                                                          
    public void setFieldType(String fieldType) {                          
        this.fieldType = fieldType;                                       
    }                                                                     
                                                                          
    public String getFieldSortNum() {                                     
        return fieldSortNum;                                              
    }                                                                     
                                                                          
    public void setFieldSortNum(String fieldSortNum) {                    
        this.fieldSortNum = fieldSortNum;                                 
    }                                                                     
                                                                          
    public String getIsKey() {                                            
        return isKey;                                                     
    }                                                                     
                                                                          
    public void setIsKey(String isKey) {                                  
        this.isKey = isKey;                                               
    }                                                                     
                                                                          
    public String getIsNull() {                                           
        return isNull;                                                    
    }                                                                     
                                                                          
    public void setIsNull(String isNull) {                                
        this.isNull = isNull;                                             
    }                                                                     
                                                                          
    public String getTuominType() {                                       
        return tuominType;                                                
    }                                                                     
                                                                          
    public void setTuominType(String tuominType) {                        
        this.tuominType = tuominType;                                     
    }                                                                     
}                                                                         