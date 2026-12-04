package com.zhhr.enums;

public enum TaskStatus {
	/**
	 * 新建
	 */
	NEW(1),
	/**
	 * 已经提交
	 */
	SUBMIT(2),
	/**
	 * 审核未通过
	 */
	AUDIT_NOT_PASS(3),
	/**
	 * 审核通过
	 */
	AUDIT_PASS(4),
	/**
	 * 已处理
	 */
	PROCESSING(5),
	/**
	 * 已完成
	 */
	FINISH(6);
	
	
	
	private final int value;
	
	private TaskStatus(int value){
		this.value=value;
	}
	
	
    public int getValue() {
        return value;
    }

}
