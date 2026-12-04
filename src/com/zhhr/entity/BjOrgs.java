package com.zhhr.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class BjOrgs implements Serializable {
		//字段是否多值
		private boolean multivalued = false;//: false,
		//字段名称
		private String name = "";// "orgName",
		//字段是否为空
		private boolean required = true;//"": true,
		//字段类型
		private String type = "";//"": "String"
		public boolean isMultivalued() {
			return multivalued;
		}
		public void setMultivalued(boolean multivalued) {
			this.multivalued = multivalued;
		}
		public String getName() {
			return name;
		}
		public void setName(String name) {
			this.name = name;
		}
		public boolean isRequired() {
			return required;
		}
		public void setRequired(boolean required) {
			this.required = required;
		}
		public String getType() {
			return type;
		}
		public void setType(String type) {
			this.type = type;
		}


}