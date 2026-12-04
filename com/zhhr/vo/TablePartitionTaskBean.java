package com.zhhr.vo;


public class TablePartitionTaskBean {
    
    private String partitionName;

    private Integer status;

    private Integer seq;
    
    private String sql_statement;

    private String type;
   
    private String description;

  
    public String getPartitionName() {
        return partitionName;
    }

    public void setPartitionName(String partitionName) {
        this.partitionName = partitionName == null ? null : partitionName.trim();
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }
    
    public String getSql_statement() {
		return sql_statement;
	}

	public void setSql_statement(String sql_statement) {
		this.sql_statement = sql_statement ==null ? null : sql_statement.trim();
	}

	public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type == null ? null : type.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }
}