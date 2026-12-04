package org.xli.dm.model;

public class Column {
	
	private String name;
	private String type;
	public String getName() {
		return name.toUpperCase();
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getType() {
		return type.toUpperCase();
	}
	public void setType(String type) {
		this.type = type;
	}
	@Override
	public String toString() {
		return "Column [name=" + ((name == null) ? name:name.toUpperCase()) + ", type=" +((type == null) ? type: type.toUpperCase())  + "]";
	}
	
	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((name == null) ? 0 : name.toUpperCase().hashCode());
		result = prime * result + ((type == null) ? 0 : type.toUpperCase().hashCode());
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
		Column other = (Column) obj;
		if (name == null) {
			if (other.name != null)
				return false;
		} else if (!name.toUpperCase().equals(((other.name == null) ? other.name : other.name.toUpperCase())))
			return false;
		if (type == null) {
			if (other.type != null)
				return false;
		} else if (!type.toUpperCase().equals(((other.type == null) ? other.type: other.type.toUpperCase())))
			return false;
		return true;
	}

}
