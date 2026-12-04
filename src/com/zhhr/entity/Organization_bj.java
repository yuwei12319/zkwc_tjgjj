package com.zhhr.entity;

public class Organization_bj {
	
	/*:{"dept_code":"1",
	"orgName":"总行_办公室综合室",
	"bimRequestId":"0c21cd80ef2049e2851ba5cf413a9f62",
	"bimRemotePwd":"password",
	"__NAME__":"20210304160051721-000B-AFFDBF992",
	"orgId":"67001","bimRemoteUser":"MDSadmin"}*/

	 
       
	 private String orgId;

	    private String orgName;

	    private String dept_code;
	    
	    
	    private String DESCRIPTION="DESCRIPTION";
	    private String ATTRIBUTE1="ATTRIBUTE1"; 
	    private String ATTRIBUTE2="ATTRIBUTE2";
				

		public String getDESCRIPTION() {
			return DESCRIPTION;
		}

		public void setDESCRIPTION(String dESCRIPTION) {
			DESCRIPTION = dESCRIPTION;
		}

		public String getATTRIBUTE1() {
			return ATTRIBUTE1;
		}

		public void setATTRIBUTE1(String aTTRIBUTE1) {
			ATTRIBUTE1 = aTTRIBUTE1;
		}

		public String getATTRIBUTE2() {
			return ATTRIBUTE2;
		}

		public void setATTRIBUTE2(String aTTRIBUTE2) {
			ATTRIBUTE2 = aTTRIBUTE2;
		}

		public String getOrgId() {
			return orgId;
		}

		public void setOrgId(String orgId) {
			this.orgId = orgId;
		}

		public String getOrgName() {
			return orgName;
		}

		public void setOrgName(String orgName) {
			this.orgName = orgName;
		}

		public String getDept_code() {
			return dept_code;
		}

		public void setDept_code(String deptCode) {
			dept_code = deptCode;
		}

		
	    
}
