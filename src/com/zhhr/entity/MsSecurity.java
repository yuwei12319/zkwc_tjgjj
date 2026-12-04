package com.zhhr.entity;

import java.util.Date;

public class MsSecurity {
    private String id;

    private String dbuser;

    private String dbpass;

    private String applyNo;

    private String applyType;

    private String dataBaseUser;

    private String dataBasePassword;
    
    private String dataBaseName;
    
    private String dataBase;
    
    private String dbIpAddress;
    
    private String dbName;
    
    private String dbBase;
    
    private Integer loadPname;
    
    private Integer threadnumber;
    
    private String ipAddress;
    
    private String dataBasePortNumber;
    
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null ? null : id.trim();
    }

    public String getDbuser() {
        return dbuser;
    }

    public void setDbuser(String dbuser) {
        this.dbuser = dbuser == null ? null : dbuser.trim();
    }
    
    public String getDbpass() {
        return dbpass;
    }

    public void setDbpass(String dbpass) {
        this.dbpass = dbpass == null ? null : dbpass.trim();
    }

    public String getApplyNo() {
        return applyNo;
    }

    public void setApplyNo(String applyNo) {
        this.applyNo = applyNo == null ? null : applyNo;
    }

    public String getApplyType() {
        return applyType;
    }

    public void setApplyType(String applyType) {
        this.applyType = applyType == null ? null : applyType.trim();
    }

    public String getDataBaseUser() {
        return dataBaseUser;
    }

    public void setDataBaseUser(String dataBaseUser) {
        this.dataBaseUser = dataBaseUser == null ? null : dataBaseUser.trim();
    }

    public String getDataBasePassword() {
        return dataBasePassword;
    }

    public void setDataBasePassword(String dataBasePassword) {
        this.dataBasePassword = dataBasePassword;
    }

    public String getDataBaseName() {
        return dataBaseName;
    }

    public void setDataBaseName(String dataBaseName) {
        this.dataBaseName = dataBaseName;
    }

    public String getOrderby() {
        return dataBase;
    }

    public void setOrderby(String dataBase) {
        this.dataBase = dataBase;
    }
    
    public String getDbIpAddress() {
        return dbIpAddress;
    }

    public void setDbIpAddress(String dbIpAddress) {
        this.dbIpAddress = dbIpAddress;
    }
    
    public String getDbName() {
        return dbName;
    }

    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    public String getDbBase() {
        return dbBase;
    }

    public void setDbBase(String dbBase) {
        this.dbBase = dbBase;
    }
    
    public Integer getLoadPname() {
        return loadPname;
    }

    public void setLoadPname(Integer loadPname) {
        this.loadPname = loadPname;
    }
    
    public Integer getThreadnumber() {
        return threadnumber;
    }

    public void setThreadnumber(Integer threadnumber) {
        this.threadnumber = threadnumber;
    }
    
    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }
    
    public String getDataBasePortNumber() {
        return dataBasePortNumber;
    }

    public void setDataBasePortNumber(String dataBasePortNumber) {
        this.dataBasePortNumber = dataBasePortNumber;
    }
}